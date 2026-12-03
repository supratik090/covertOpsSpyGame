package com.spygame.compose

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.spygame.compose.data.auth.AuthRepository
import com.spygame.compose.data.db.GameSessionEntity
import com.spygame.compose.data.db.PlayerScoreEntity
import com.spygame.compose.data.db.ScenarioSeeder
import com.spygame.compose.data.db.ShadowProtocolDatabase
import com.spygame.compose.data.model.ScenarioConfigJson
import com.spygame.compose.engine.EndTurnReportData
import com.spygame.compose.engine.GameEngine
import com.spygame.compose.engine.GameState
import com.spygame.compose.engine.TurnAnimEvent
import com.spygame.compose.ui.screens.CommandDeskScreen
import com.spygame.compose.ui.screens.HomeScreen
import com.spygame.compose.ui.screens.LoginScreen
import com.spygame.compose.ui.screens.TacticalScreen
import com.spygame.compose.ui.theme.ShadowProtocolTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class MainActivity : ComponentActivity() {
    companion object {
        private const val PREFS_NAME = "shadow_protocol_prefs"
        private const val KEY_ACTIVE_OPERATOR = "active_operator_id"
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedOperator = prefs.getString(KEY_ACTIVE_OPERATOR, null)

        val db = ShadowProtocolDatabase.getInstance(applicationContext)
        val authRepository = AuthRepository(applicationContext, db.userDao())

        setContent {
            ShadowProtocolTheme {
                LaunchedEffect(Unit) {
                    ScenarioSeeder.seedIfEmpty(applicationContext, db)
                }

                val scope = rememberCoroutineScope()
                val scenarios by db.scenarioDao().observeAll().collectAsState(initial = emptyList())
                var activeOperator by remember { mutableStateOf(savedOperator) }
                val activeSessionsFlow = remember(activeOperator) {
                    activeOperator?.let { db.gameSessionDao().observeActiveSessions(it) }
                }
                val activeSessions by (activeSessionsFlow?.collectAsState(initial = emptyList())
                    ?: remember { mutableStateOf(emptyList()) })
                val activeUserFlow = remember(activeOperator) {
                    activeOperator?.let { db.userDao().observeById(it) }
                }
                val activeUser by (activeUserFlow?.collectAsState(initial = null)
                    ?: remember { mutableStateOf(null) })
                val startDestination = remember(savedOperator) {
                    if (savedOperator != null) "command_desk" else "home"
                }
                val navController = rememberNavController()

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavHost(navController = navController, startDestination = startDestination) {
                        composable("home") {
                            HomeScreen(
                                scenarioCount = scenarios.size,
                                onInitiateOperation = {
                                    navController.navigate("login")
                                }
                            )
                        }
                        composable("login") {
                            LoginScreen(
                                authRepository = authRepository,
                                onBack = { navController.popBackStack() },
                                onLoginSuccess = { operatorId ->
                                    prefs.edit().putString(KEY_ACTIVE_OPERATOR, operatorId).apply()
                                    activeOperator = operatorId
                                    navController.navigate("command_desk") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable("command_desk") {
                            LaunchedEffect(activeOperator) {
                                activeOperator?.let { opId ->
                                    authRepository.refreshScoreAndRank(opId)
                                }
                            }
                            CommandDeskScreen(
                                scenarios = scenarios,
                                activeSessions = activeSessions,
                                totalScore = activeUser?.score ?: 0,
                                globalRank = activeUser?.globalRank,
                                onStartCampaign = { scenario ->
                                    scope.launch {
                                        val config = json.decodeFromString<ScenarioConfigJson>(scenario.rawConfigJson)
                                        val initialState = GameEngine.createInitialState(config)
                                        val sessionId = UUID.randomUUID().toString()
                                        val newSession = GameSessionEntity(
                                            sessionId = sessionId,
                                            operatorId = activeOperator.orEmpty(),
                                            scenarioId = scenario.scenarioId,
                                            scenarioTitle = scenario.title,
                                            playerRole = "DEFENDER",
                                            currentTurn = initialState.currentTurn,
                                            maxTurns = initialState.maxTurns,
                                            budget = initialState.budget,
                                            status = initialState.status,
                                            stateJson = json.encodeToString(initialState),
                                            updatedAtEpochMs = System.currentTimeMillis()
                                        )
                                        db.gameSessionDao().upsert(newSession)
                                        navController.navigate("game/$sessionId")
                                    }
                                },
                                onResumeCampaign = { session ->
                                    navController.navigate("game/${session.sessionId}")
                                },
                                onAbandonCampaign = { session ->
                                    scope.launch {
                                        db.gameSessionDao().abandon(session.sessionId, System.currentTimeMillis())
                                    }
                                },
                                onStartTutorial = {
                                    scope.launch {
                                        val existing = activeSessions.firstOrNull()
                                        if (existing != null) {
                                            navController.navigate("game/${existing.sessionId}?tutorial=true")
                                        } else if (scenarios.isNotEmpty()) {
                                            val first = scenarios.first()
                                            val config = json.decodeFromString<ScenarioConfigJson>(first.rawConfigJson)
                                            val initialState = GameEngine.createInitialState(config)
                                            val sessionId = UUID.randomUUID().toString()
                                            val newSession = GameSessionEntity(
                                                sessionId = sessionId,
                                                operatorId = activeOperator.orEmpty(),
                                                scenarioId = first.scenarioId,
                                                scenarioTitle = first.title,
                                                playerRole = "DEFENDER",
                                                currentTurn = initialState.currentTurn,
                                                maxTurns = initialState.maxTurns,
                                                budget = initialState.budget,
                                                status = initialState.status,
                                                stateJson = json.encodeToString(initialState),
                                                updatedAtEpochMs = System.currentTimeMillis()
                                            )
                                            db.gameSessionDao().upsert(newSession)
                                            navController.navigate("game/$sessionId?tutorial=true")
                                        }
                                    }
                                },
                                onLogout = {
                                    prefs.edit().remove(KEY_ACTIVE_OPERATOR).apply()
                                    activeOperator = null
                                    navController.navigate("home") {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                        composable(
                            route = "game/{sessionId}?tutorial={tutorial}",
                            arguments = listOf(
                                navArgument("sessionId") { type = NavType.StringType },
                                navArgument("tutorial") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { backStackEntry ->
                            val sessionId = backStackEntry.arguments?.getString("sessionId").orEmpty()
                            val startWithTutorial = backStackEntry.arguments?.getBoolean("tutorial") ?: false
                            val session by db.gameSessionDao().observeSession(sessionId).collectAsState(initial = null)
                            var pendingAnimEvents by remember { mutableStateOf<List<TurnAnimEvent>>(emptyList()) }
                            var pendingReport by remember { mutableStateOf<EndTurnReportData?>(null) }
                            var isResolvingTurn by remember { mutableStateOf(false) }

                            val currentSession = session
                            val scenarioEntity = currentSession?.let { s ->
                                scenarios.firstOrNull { it.scenarioId == s.scenarioId }
                            }

                            if (currentSession != null && scenarioEntity != null) {
                                val config = remember(scenarioEntity.scenarioId) {
                                    json.decodeFromString<ScenarioConfigJson>(scenarioEntity.rawConfigJson)
                                }
                                val gameState = remember(currentSession.stateJson) {
                                    runCatching { json.decodeFromString<GameState>(currentSession.stateJson) }
                                        .getOrElse { GameEngine.createInitialState(config) }
                                }

                                TacticalScreen(
                                    scenario = config,
                                    gameState = gameState,
                                    isResolvingTurn = isResolvingTurn,
                                    pendingAnimEvents = pendingAnimEvents,
                                    pendingReport = pendingReport,
                                    onAnimEventsConsumed = { pendingAnimEvents = emptyList() },
                                    onDismissReport = { pendingReport = null },
                                    onEndTurn = { cmd ->
                                        if (isResolvingTurn) return@TacticalScreen
                                        scope.launch {
                                            isResolvingTurn = true
                                            try {
                                                val (result, encodedJson) = withContext(Dispatchers.Default) {
                                                    val res = GameEngine.processEndTurn(gameState, config, cmd)
                                                    res to json.encodeToString(res.updatedState)
                                                }
                                                val updated = result.updatedState
                                                db.gameSessionDao().upsert(
                                                    currentSession.copy(
                                                        currentTurn = updated.currentTurn,
                                                        budget = updated.budget,
                                                        status = updated.status,
                                                        stateJson = encodedJson,
                                                        updatedAtEpochMs = System.currentTimeMillis()
                                                    )
                                                )
                                                result.scoreAwarded?.let { pts ->
                                                    db.playerScoreDao().insert(
                                                        PlayerScoreEntity(
                                                            sessionId = currentSession.sessionId,
                                                            scenarioId = currentSession.scenarioId,
                                                            points = pts,
                                                            outcome = updated.status,
                                                            turnsUsed = updated.currentTurn,
                                                            recordedAtEpochMs = System.currentTimeMillis()
                                                        )
                                                    )
                                                }
                                                if (updated.status != "ACTIVE") {
                                                    activeOperator?.let { opId ->
                                                        scope.launch(Dispatchers.IO) {
                                                            authRepository.recordGameScore(
                                                                rawId = opId,
                                                                pointsEarned = result.scoreAwarded ?: 0
                                                            )
                                                        }
                                                    }
                                                }
                                                pendingAnimEvents = result.animEvents
                                                pendingReport = result.report
                                            } finally {
                                                isResolvingTurn = false
                                            }
                                        }
                                    },
                                    onExtendOperation = {
                                        scope.launch {
                                            val extended = gameState.copy(
                                                status = "ACTIVE",
                                                maxTurns = gameState.maxTurns + 10,
                                                budget = gameState.budget + 1_000_000L
                                            )
                                            db.gameSessionDao().upsert(
                                                currentSession.copy(
                                                    status = "ACTIVE",
                                                    maxTurns = extended.maxTurns,
                                                    budget = extended.budget,
                                                    stateJson = json.encodeToString(extended),
                                                    updatedAtEpochMs = System.currentTimeMillis()
                                                )
                                            )
                                        }
                                    },
                                    onBackToDesk = {
                                        navController.popBackStack()
                                    },
                                    startWithTutorial = startWithTutorial
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
