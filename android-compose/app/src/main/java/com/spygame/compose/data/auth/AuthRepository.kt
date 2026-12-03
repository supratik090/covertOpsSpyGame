package com.spygame.compose.data.auth

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.spygame.compose.data.db.UserDao
import com.spygame.compose.data.db.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

enum class FirebaseStatus {
    CHECKING,
    CONNECTED,
    OFFLINE
}

sealed class AuthResult {
    data class Success(val operatorId: String, val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

sealed class RecoveryLookupResult {
    data class Found(val operatorId: String, val securityQuestion: String) : RecoveryLookupResult()
    data class Error(val message: String) : RecoveryLookupResult()
}

class AuthRepository(
    private val context: Context,
    private val userDao: UserDao
) {
    companion object {
        private const val FIREBASE_APP_NAME = "shadow_protocol_hos_live"
        private const val COLLECTION_OPERATORS = "operators"
    }

    private fun getFirestore(): FirebaseFirestore? {
        return runCatching {
            val app = FirebaseApp.getApps(context).firstOrNull { it.name == FIREBASE_APP_NAME }
                ?: FirebaseApp.initializeApp(
                    context,
                    FirebaseOptions.Builder()
                        .setProjectId("hos-live")
                        .setApplicationId("1:799949850589:android:a6869f6688c3602d4f5834")
                        .setApiKey("AIzaSyBqVPTlGDlm7dCt14PArmOJaSGpyoXn62E")
                        .setStorageBucket("hos-live.firebasestorage.app")
                        .build(),
                    FIREBASE_APP_NAME
                )
            FirebaseFirestore.getInstance(app)
        }.getOrNull()
    }

    private fun hasNetwork(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun checkFirebaseConnection(): FirebaseStatus = withContext(Dispatchers.IO) {
        if (!hasNetwork()) return@withContext FirebaseStatus.OFFLINE
        val db = getFirestore() ?: return@withContext FirebaseStatus.OFFLINE
        runCatching {
            withTimeout(4000) {
                db.collection(COLLECTION_OPERATORS).limit(1).get(Source.SERVER).await()
            }
            FirebaseStatus.CONNECTED
        }.getOrElse { err ->
            android.util.Log.e("AuthRepository", "Firebase connection check failed", err)
            FirebaseStatus.OFFLINE
        }
    }

    suspend fun login(rawId: String, passphrase: String): AuthResult = withContext(Dispatchers.IO) {
        val id = rawId.trim().lowercase()
        if (id.isEmpty() || passphrase.isEmpty()) {
            return@withContext AuthResult.Error("ENTER OPERATOR ID AND PASSPHRASE")
        }

        // 1. Try local cache first
        val localUser = userDao.getById(id)
        if (localUser != null && localUser.passphrase == passphrase) {
            return@withContext AuthResult.Success(id, "AUTHENTICATED")
        }

        // 2. Fallback to remote directory if local check failed (missing user or outdated passphrase)
        if (!hasNetwork()) {
            return@withContext if (localUser == null) {
                AuthResult.Error("OPERATOR NOT FOUND (DEVICE OFFLINE)")
            } else {
                AuthResult.Error("INVALID PASSPHRASE")
            }
        }

        val db = getFirestore() ?: return@withContext AuthResult.Error("CLEARANCE SERVER UNAVAILABLE")
        return@withContext runCatching {
            val snap = withTimeout(5000) {
                db.collection(COLLECTION_OPERATORS).document(id).get(Source.SERVER).await()
            }
            if (!snap.exists()) {
                AuthResult.Error("INVALID OPERATOR ID OR PASSPHRASE")
            } else {
                val remotePass = snap.getString("passphrase").orEmpty()
                if (remotePass == passphrase) {
                    val remoteScore = (snap.getLong("score") ?: 0L).toInt()
                    val syncedUser = UserEntity(
                        operatorId = id,
                        passphrase = remotePass,
                        securityQuestion = snap.getString("securityQuestion").orEmpty(),
                        securityAnswer = snap.getString("securityAnswer").orEmpty(),
                        score = remoteScore,
                        pendingScoreDelta = 0,
                        globalRank = localUser?.globalRank,
                        syncedToFirebase = true,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                    userDao.upsert(syncedUser)
                    AuthResult.Success(id, "AUTHENTICATED")
                } else {
                    AuthResult.Error("INVALID OPERATOR ID OR PASSPHRASE")
                }
            }
        }.getOrElse { err ->
            AuthResult.Error("LOGIN FAILED: ${err.message?.uppercase() ?: "CLEARANCE SERVER UNREACHABLE"}")
        }
    }

    suspend fun register(
        rawId: String,
        passphrase: String,
        securityQuestion: String,
        rawAnswer: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val id = rawId.trim().lowercase()
        val answer = rawAnswer.trim().lowercase()
        if (id.isEmpty() || passphrase.isEmpty() || answer.isEmpty()) {
            return@withContext AuthResult.Error("ALL FIELDS INCLUDING SECURITY ANSWER ARE REQUIRED")
        }

        val db = if (hasNetwork()) getFirestore() else null

        // 1. Check remote directory first and refuse if already created
        if (db != null) {
            val remoteCheck = runCatching {
                withTimeout(5000) {
                    db.collection(COLLECTION_OPERATORS).document(id).get(Source.SERVER).await()
                }
            }
            val snap = remoteCheck.getOrNull()
            if (snap != null && snap.exists()) {
                return@withContext AuthResult.Error("REGISTRATION REFUSED: OPERATOR ID ALREADY TAKEN")
            }
        }

        // 2. Check local records
        if (userDao.getById(id) != null) {
            return@withContext AuthResult.Error("REGISTRATION REFUSED: OPERATOR ID ALREADY EXISTS")
        }

        // 3. Save to remote directory (if connected) and local storage
        var syncedToCloud = false
        if (db != null) {
            val payload = mapOf(
                "operatorId" to id,
                "passphrase" to passphrase,
                "securityQuestion" to securityQuestion,
                "securityAnswer" to answer,
                "score" to 0L,
                "updatedAtEpochMs" to System.currentTimeMillis()
            )
            syncedToCloud = runCatching {
                withTimeout(5000) {
                    db.collection(COLLECTION_OPERATORS).document(id).set(payload).await()
                }
                true
            }.getOrDefault(false)
        }

        userDao.upsert(
            UserEntity(
                operatorId = id,
                passphrase = passphrase,
                securityQuestion = securityQuestion,
                securityAnswer = answer,
                score = 0,
                pendingScoreDelta = 0,
                globalRank = null,
                syncedToFirebase = syncedToCloud,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )

        val msg = if (syncedToCloud) {
            "OPERATOR ENROLLED SUCCESSFULLY. PROCEED TO LOGIN."
        } else {
            "OPERATOR ENROLLED LOCALLY. PROCEED TO LOGIN."
        }
        AuthResult.Success(id, msg)
    }

    suspend fun lookupSecurityQuestion(rawId: String): RecoveryLookupResult = withContext(Dispatchers.IO) {
        val id = rawId.trim().lowercase()
        if (id.isEmpty()) return@withContext RecoveryLookupResult.Error("ENTER CLASSIFIED OPERATOR ID")

        val local = userDao.getById(id)
        if (local != null && local.securityQuestion.isNotBlank()) {
            return@withContext RecoveryLookupResult.Found(id, local.securityQuestion)
        }

        if (!hasNetwork()) {
            return@withContext RecoveryLookupResult.Error("OPERATOR NOT FOUND (DEVICE OFFLINE)")
        }

        val db = getFirestore() ?: return@withContext RecoveryLookupResult.Error("CLEARANCE SERVER UNAVAILABLE")
        return@withContext runCatching {
            val snap = withTimeout(5000) {
                db.collection(COLLECTION_OPERATORS).document(id).get(Source.SERVER).await()
            }
            if (!snap.exists()) {
                RecoveryLookupResult.Error("OPERATOR ID NOT FOUND")
            } else {
                val question = snap.getString("securityQuestion").orEmpty()
                val entity = UserEntity(
                    operatorId = id,
                    passphrase = snap.getString("passphrase").orEmpty(),
                    securityQuestion = question,
                    securityAnswer = snap.getString("securityAnswer").orEmpty(),
                    syncedToFirebase = true,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
                userDao.upsert(entity)
                RecoveryLookupResult.Found(id, question)
            }
        }.getOrElse {
            RecoveryLookupResult.Error("RECOVERY LOOKUP FAILED: CLEARANCE SERVER UNREACHABLE")
        }
    }

    suspend fun resetPassphrase(
        rawId: String,
        rawAnswer: String,
        newPassphrase: String
    ): AuthResult = withContext(Dispatchers.IO) {
        val id = rawId.trim().lowercase()
        val answer = rawAnswer.trim().lowercase()
        if (answer.isEmpty() || newPassphrase.isEmpty()) {
            return@withContext AuthResult.Error("ENTER SECURITY ANSWER AND NEW PASSPHRASE")
        }

        val local = userDao.getById(id)
            ?: return@withContext AuthResult.Error("OPERATOR RECORD NOT FOUND")

        if (local.securityAnswer.trim().lowercase() != answer) {
            return@withContext AuthResult.Error("SECURITY ANSWER INCORRECT — ACCESS DENIED")
        }

        var synced = false
        val db = if (hasNetwork()) getFirestore() else null
        if (db != null) {
            synced = runCatching {
                withTimeout(5000) {
                    db.collection(COLLECTION_OPERATORS).document(id)
                        .update(
                            mapOf(
                                "passphrase" to newPassphrase,
                                "updatedAtEpochMs" to System.currentTimeMillis()
                            )
                        ).await()
                }
                true
            }.getOrDefault(false)
        }

        userDao.updatePassphrase(id, newPassphrase, synced, System.currentTimeMillis())
        val msg = if (synced) {
            "PASSPHRASE RESET SUCCESSFULLY. PROCEED TO LOGIN."
        } else {
            "PASSPHRASE RESET LOCALLY. PROCEED TO LOGIN."
        }
        AuthResult.Success(id, msg)
    }

    private suspend fun computeGlobalRank(db: FirebaseFirestore, score: Int): Int? {
        return runCatching {
            val countSnap = withTimeout(5000) {
                db.collection(COLLECTION_OPERATORS)
                    .whereGreaterThan("score", score.toLong())
                    .count()
                    .get(AggregateSource.SERVER)
                    .await()
            }
            (countSnap.count + 1L).toInt()
        }.getOrElse {
            runCatching {
                val snap = withTimeout(5000) {
                    db.collection(COLLECTION_OPERATORS)
                        .whereGreaterThan("score", score.toLong())
                        .get(Source.SERVER)
                        .await()
                }
                snap.size() + 1
            }.getOrNull()
        }
    }

    suspend fun recordGameScore(rawId: String, pointsEarned: Int) = withContext(Dispatchers.IO) {
        val id = rawId.trim().lowercase()
        if (id.isEmpty()) return@withContext
        val now = System.currentTimeMillis()

        val local = userDao.getById(id)
        val newLocalScore = (local?.score ?: 0) + pointsEarned
        val totalPendingDelta = (local?.pendingScoreDelta ?: 0) + pointsEarned
        if (local != null) {
            userDao.updateScoreAndRank(
                operatorId = id,
                score = newLocalScore,
                pendingDelta = totalPendingDelta,
                globalRank = local.globalRank,
                synced = false,
                now = now
            )
        }

        val db = if (hasNetwork()) getFirestore() else null
        if (db == null) return@withContext

        val synced = runCatching {
            withTimeout(5000) {
                db.collection(COLLECTION_OPERATORS).document(id).set(
                    mapOf(
                        "operatorId" to id,
                        "score" to FieldValue.increment(totalPendingDelta.toLong()),
                        "updatedAtEpochMs" to now
                    ),
                    SetOptions.merge()
                ).await()
            }
            true
        }.getOrDefault(false)

        if (!synced) return@withContext

        val snap = runCatching {
            withTimeout(5000) {
                db.collection(COLLECTION_OPERATORS).document(id).get(Source.SERVER).await()
            }
        }.getOrNull() ?: return@withContext

        val remoteScore = (snap.getLong("score") ?: newLocalScore.toLong()).toInt()
        val rank = computeGlobalRank(db, remoteScore)
        if (local != null) {
            userDao.updateScoreAndRank(
                operatorId = id,
                score = remoteScore,
                pendingDelta = 0,
                globalRank = rank ?: local.globalRank,
                synced = true,
                now = System.currentTimeMillis()
            )
        }
    }

    suspend fun refreshScoreAndRank(rawId: String) = withContext(Dispatchers.IO) {
        val id = rawId.trim().lowercase()
        if (id.isEmpty()) return@withContext
        val db = if (hasNetwork()) getFirestore() else null
        if (db == null) return@withContext

        val local = userDao.getById(id)
        val pendingDelta = local?.pendingScoreDelta ?: 0
        if (pendingDelta > 0) {
            val flushed = runCatching {
                withTimeout(5000) {
                    db.collection(COLLECTION_OPERATORS).document(id).set(
                        mapOf(
                            "operatorId" to id,
                            "score" to FieldValue.increment(pendingDelta.toLong()),
                            "updatedAtEpochMs" to System.currentTimeMillis()
                        ),
                        SetOptions.merge()
                    ).await()
                }
                true
            }.getOrDefault(false)
            if (!flushed) return@withContext
        }

        val snap = runCatching {
            withTimeout(5000) {
                db.collection(COLLECTION_OPERATORS).document(id).get(Source.SERVER).await()
            }
        }.getOrNull() ?: return@withContext

        if (!snap.exists()) return@withContext

        val rawScore = snap.getLong("score")
        val remoteScore = (rawScore ?: 0L).toInt()
        if (rawScore == null) {
            runCatching {
                withTimeout(4000) {
                    db.collection(COLLECTION_OPERATORS).document(id)
                        .set(mapOf("score" to 0L), SetOptions.merge())
                        .await()
                }
            }
        }

        val rank = computeGlobalRank(db, remoteScore)
        if (local != null) {
            userDao.updateScoreAndRank(
                operatorId = id,
                score = remoteScore,
                pendingDelta = 0,
                globalRank = rank ?: local.globalRank,
                synced = true,
                now = System.currentTimeMillis()
            )
        }
    }
}
