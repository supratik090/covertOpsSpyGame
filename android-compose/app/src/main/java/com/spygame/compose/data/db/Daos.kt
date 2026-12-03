package com.spygame.compose.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScenarioDao {
    @Query("SELECT * FROM scenarios ORDER BY title ASC")
    fun observeAll(): Flow<List<ScenarioEntity>>

    @Query("SELECT COUNT(*) FROM scenarios")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(scenarios: List<ScenarioEntity>)

    @Query("SELECT * FROM scenarios WHERE scenarioId = :id LIMIT 1")
    suspend fun getById(id: String): ScenarioEntity?
}

@Dao
interface GameSessionDao {
    @Query("SELECT * FROM game_sessions WHERE status = 'ACTIVE' AND operatorId = :operatorId ORDER BY updatedAtEpochMs DESC")
    fun observeActiveSessions(operatorId: String): Flow<List<GameSessionEntity>>

    @Query("SELECT * FROM game_sessions WHERE sessionId = :id LIMIT 1")
    fun observeSession(id: String): Flow<GameSessionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: GameSessionEntity)

    @Query("UPDATE game_sessions SET status = 'ABANDONED', updatedAtEpochMs = :now WHERE sessionId = :id")
    suspend fun abandon(id: String, now: Long)
}

@Dao
interface ClueDao {
    @Query("SELECT * FROM clues WHERE sessionId = :sessionId ORDER BY turnDiscovered DESC, id DESC")
    fun observeForSession(sessionId: String): Flow<List<ClueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(clues: List<ClueEntity>)

    @Query("UPDATE clues SET assessment = :assessment WHERE id = :clueId")
    suspend fun updateAssessment(clueId: Long, assessment: String)
}

@Dao
interface PlayerScoreDao {
    @Query("SELECT COALESCE(SUM(points), 0) FROM player_scores")
    fun observeTotalScore(): Flow<Int>

    @Insert
    suspend fun insert(score: PlayerScoreEntity)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE operatorId = :operatorId LIMIT 1")
    suspend fun getById(operatorId: String): UserEntity?

    @Query("SELECT * FROM users WHERE operatorId = :operatorId LIMIT 1")
    fun observeById(operatorId: String): Flow<UserEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)

    @Query("UPDATE users SET passphrase = :newPassphrase, syncedToFirebase = :synced, updatedAtEpochMs = :now WHERE operatorId = :operatorId")
    suspend fun updatePassphrase(operatorId: String, newPassphrase: String, synced: Boolean, now: Long)

    @Query("UPDATE users SET score = :score, pendingScoreDelta = :pendingDelta, globalRank = :globalRank, syncedToFirebase = :synced, updatedAtEpochMs = :now WHERE operatorId = :operatorId")
    suspend fun updateScoreAndRank(
        operatorId: String,
        score: Int,
        pendingDelta: Int,
        globalRank: Int?,
        synced: Boolean,
        now: Long
    )
}
