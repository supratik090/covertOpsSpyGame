package com.spygame.compose.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spygame.compose.data.model.ScenarioConfigJson
import com.spygame.compose.data.model.ScenarioNode
import com.spygame.compose.engine.CovertActionCommand
import com.spygame.compose.engine.DroneOperationCommand
import com.spygame.compose.engine.EndTurnCommand
import com.spygame.compose.engine.EndTurnReportData
import com.spygame.compose.engine.GameEngine
import com.spygame.compose.engine.GameState
import com.spygame.compose.engine.TechDeploymentCommand
import com.spygame.compose.engine.TickerEvent
import com.spygame.compose.engine.TurnAnimEvent
import com.spygame.compose.ui.theme.AmberAccent
import com.spygame.compose.ui.theme.BgCard
import com.spygame.compose.ui.theme.BgPrimary
import com.spygame.compose.ui.theme.BgSurface
import com.spygame.compose.ui.theme.BorderSubtle
import com.spygame.compose.ui.theme.CyanAccent
import com.spygame.compose.ui.theme.GreenAccent
import com.spygame.compose.ui.theme.RedAccent
import com.spygame.compose.ui.theme.TextMuted
import com.spygame.compose.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class GameTab(val label: String, val icon: ImageVector) {
    TACTICAL("Tactical", Icons.Default.Shield),
    OBJECTIVES("Objectives", Icons.Default.MenuBook),
    HINTS("Hints", Icons.Default.Lightbulb),
    AGENTS("Agents", Icons.Default.Groups),
    DOSSIER("Dossier", Icons.Default.Folder)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TacticalScreen(
    scenario: ScenarioConfigJson,
    gameState: GameState,
    isResolvingTurn: Boolean = false,
    pendingAnimEvents: List<TurnAnimEvent>,
    pendingReport: EndTurnReportData?,
    onAnimEventsConsumed: () -> Unit,
    onDismissReport: () -> Unit,
    onEndTurn: (EndTurnCommand) -> Unit,
    onExtendOperation: () -> Unit,
    onBackToDesk: () -> Unit,
    startWithTutorial: Boolean = false
) {
    var activeTab by remember { mutableStateOf(GameTab.TACTICAL) }
    var selectedCityId by remember { mutableStateOf<String?>(null) }
    var sheetMode by remember { mutableStateOf(SheetHeightMode.HALF) }
    var tickerExpanded by remember { mutableStateOf(false) }
    var showTutorial by remember(startWithTutorial) { mutableStateOf(startWithTutorial) }
    var tutorialStep by remember { mutableIntStateOf(0) }
    var forcedSubTabName by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showTutorial, tutorialStep) {
        if (!showTutorial) {
            forcedSubTabName = null
            return@LaunchedEffect
        }
        val demoCityId = gameState.droneBases.firstOrNull()
            ?: gameState.agents.firstOrNull()?.currentCity
            ?: scenario.nodes.firstOrNull()?.id
        when (tutorialStep) {
            0, 1, 9 -> {
                activeTab = GameTab.TACTICAL
                selectedCityId = null
                forcedSubTabName = null
            }
            2 -> {
                activeTab = GameTab.TACTICAL
                selectedCityId = demoCityId
                forcedSubTabName = "RESOURCES"
            }
            3, 4, 6 -> {
                activeTab = GameTab.TACTICAL
                selectedCityId = demoCityId
                forcedSubTabName = "AGENTS"
            }
            5 -> {
                activeTab = GameTab.TACTICAL
                selectedCityId = demoCityId
                forcedSubTabName = "DRONES"
            }
            7 -> {
                activeTab = GameTab.DOSSIER
                selectedCityId = null
                forcedSubTabName = null
            }
            8 -> {
                activeTab = GameTab.HINTS
                selectedCityId = null
                forcedSubTabName = null
            }
        }
    }

    // Buffered turn commands
    val pendingSafehouseBuilds = remember { mutableStateListOf<String>() }
    val pendingDroneBaseBuilds = remember { mutableStateListOf<String>() }
    val pendingTechDeploys = remember { mutableStateListOf<TechDeploymentCommand>() }
    val pendingCovertActions = remember { mutableStateListOf<CovertActionCommand>() }
    val pendingDroneOps = remember { mutableStateListOf<DroneOperationCommand>() }
    val pendingDroneMoves = remember { mutableStateMapOf<Int, String>() }
    val pendingAgentTasks = remember { mutableStateMapOf<Int, String>() }
    val pendingAgentMoves = remember { mutableStateMapOf<Int, String>() }
    val pendingTeamMoves = remember { mutableStateMapOf<Int, String>() }

    // Active animation sequencer state
    var currentAnimEvent by remember { mutableStateOf<TurnAnimEvent?>(null) }
    val animProgress = remember { Animatable(0f) }
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(pendingAnimEvents) {
        if (pendingAnimEvents.isNotEmpty()) {
            for (ev in pendingAnimEvents) {
                currentAnimEvent = ev
                animProgress.snapTo(0f)
                val dur = when (ev.kind) {
                    "COMBAT" -> 800
                    "DRONE_OP" -> 750
                    "LOSS", "ENEMY_LOSS" -> 700
                    else -> 500
                }
                if (ev.kind == "COMBAT" || ev.kind == "LOSS") {
                    shakeOffset.snapTo(1f)
                    shakeOffset.animateTo(0f, tween(450))
                }
                animProgress.animateTo(1f, tween(dur, easing = LinearEasing))
                delay(80)
            }
            currentAnimEvent = null
            onAnimEventsConsumed()
        }
    }

    val hints = remember(gameState) { GameEngine.generateHints(gameState) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top HUD Header (matching mockup)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BgSurface,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Budget
                Column {
                    Text(
                        text = "Budget",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                    Text(
                        text = formatBudgetShort(gameState.budget),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                // Turn progress
                Column(
                    modifier = Modifier.width(108.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = "Turn ${gameState.currentTurn} / ${gameState.maxTurns}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        maxLines = 1,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (gameState.currentTurn.toFloat() / gameState.maxTurns.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = CyanAccent,
                        trackColor = BorderSubtle
                    )
                }

                // End Turn CTA
                Button(
                    onClick = {
                        val cmd = EndTurnCommand(
                            covertActions = pendingCovertActions.toList(),
                            agentRelocations = pendingAgentMoves.toMap(),
                            teamRelocations = pendingTeamMoves.toMap(),
                            agentTasks = pendingAgentTasks.toMap(),
                            safehouseBuilds = pendingSafehouseBuilds.toList(),
                            techDeployments = pendingTechDeploys.toList(),
                            droneBasesToBuild = pendingDroneBaseBuilds.toList(),
                            droneDeployments = pendingDroneMoves.toMap(),
                            droneOperations = pendingDroneOps.toList()
                        )
                        pendingSafehouseBuilds.clear()
                        pendingDroneBaseBuilds.clear()
                        pendingTechDeploys.clear()
                        pendingCovertActions.clear()
                        pendingDroneOps.clear()
                        pendingDroneMoves.clear()
                        pendingAgentTasks.clear()
                        pendingAgentMoves.clear()
                        pendingTeamMoves.clear()
                        selectedCityId = null
                        onEndTurn(cmd)
                    },
                    enabled = !isResolvingTurn && gameState.status == "ACTIVE" && currentAnimEvent == null,
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = BgPrimary,
                        disabledContainerColor = BgCard,
                        disabledContentColor = TextMuted
                    )
                ) {
                    val busy = isResolvingTurn || currentAnimEvent != null
                    if (!busy) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (busy) "Resolving..." else "End turn",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                // Tutorial ? button & Back / Desk button
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable {
                            tutorialStep = 0
                            showTutorial = true
                        },
                        shape = RoundedCornerShape(6.dp),
                        color = BgCard,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.HelpOutline,
                                contentDescription = "Tutorial",
                                tint = CyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(38.dp)
                            .clickable { onBackToDesk() },
                        shape = RoundedCornerShape(6.dp),
                        color = BgCard,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Command Desk",
                                tint = TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Main Content Area
        Box(modifier = Modifier.weight(1f)) {
            val selectedNode = selectedCityId?.let { id -> scenario.nodes.firstOrNull { it.id == id } }
            when (activeTab) {
                GameTab.TACTICAL -> {
                    if (pendingReport != null && currentAnimEvent == null) {
                        EndTurnReportView(
                            report = pendingReport,
                            onConfirmReceipt = onDismissReport
                        )
                    } else {
                        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val totalH = maxHeight
                            val targetSheetHeight = when {
                                selectedNode == null -> 0.dp
                                sheetMode == SheetHeightMode.PEEK -> 104.dp
                                sheetMode == SheetHeightMode.HALF -> 310.dp.coerceAtMost(totalH * 0.56f)
                                else -> totalH
                            }
                            val animatedSheetHeight by animateDpAsState(
                                targetValue = targetSheetHeight,
                                animationSpec = tween(250),
                                label = "sheet_height"
                            )
                            val obscuredDp = if (selectedNode != null && sheetMode != SheetHeightMode.FULL) targetSheetHeight else 0.dp

                            TacticalMapView(
                                scenario = scenario,
                                gameState = gameState,
                                selectedCityId = selectedCityId,
                                bottomObscuredDp = obscuredDp,
                                currentAnimEvent = currentAnimEvent,
                                animProgress = animProgress.value,
                                shakeStrength = shakeOffset.value,
                                onSelectCity = { cityId ->
                                    tickerExpanded = false
                                    forcedSubTabName = null
                                    selectedCityId = cityId
                                    sheetMode = SheetHeightMode.HALF
                                }
                            )

                            val tickerEvents = remember(gameState.lastTurnTickerEvents, gameState.currentTurn) {
                                gameState.lastTurnTickerEvents.ifEmpty {
                                    if (gameState.currentTurn <= 1) {
                                        listOf(
                                            TickerEvent(
                                                id = "t1_init",
                                                turn = 1,
                                                severity = "INTEL",
                                                message = "Operation live — end turn 1 to receive tactical feed"
                                            )
                                        )
                                    } else {
                                        listOf(
                                            TickerEvent(
                                                id = "t${gameState.currentTurn - 1}_quiet",
                                                turn = gameState.currentTurn - 1,
                                                severity = "FRIENDLY",
                                                message = "No major alerts recorded on Turn ${gameState.currentTurn - 1}"
                                            )
                                        )
                                    }
                                }
                            }
                            LastTurnTickerOverlay(
                                events = tickerEvents,
                                expanded = tickerExpanded,
                                onToggleExpand = { tickerExpanded = !tickerExpanded },
                                onJumpToCity = { cityId ->
                                    tickerExpanded = false
                                    selectedCityId = cityId
                                    sheetMode = SheetHeightMode.HALF
                                },
                                modifier = Modifier.align(Alignment.TopCenter)
                            )

                            if (selectedNode != null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(animatedSheetHeight)
                                ) {
                                    CityTacticalReport(
                                        node = selectedNode,
                                        scenario = scenario,
                                        gameState = gameState,
                                        pendingAgentTasks = pendingAgentTasks,
                                        pendingAgentMoves = pendingAgentMoves,
                                        pendingTeamMoves = pendingTeamMoves,
                                        pendingDroneOps = pendingDroneOps.associate { it.droneId to (it.actionType to it.targetCity) },
                                        pendingDroneMoves = pendingDroneMoves,
                                        pendingSafehouseBuilds = pendingSafehouseBuilds,
                                        pendingDroneBaseBuilds = pendingDroneBaseBuilds,
                                        pendingTechTypes = pendingTechDeploys.filter { it.cityNode == selectedNode.id }.map { it.type },
                                        onSetAgentTask = { id, task -> pendingAgentTasks[id] = task },
                                        onQueueAgentMove = { id, dest -> pendingAgentMoves[id] = dest },
                                        onQueueTeamMove = { id, dest -> pendingTeamMoves[id] = dest },
                                        onQueueRaid = { code ->
                                            pendingCovertActions.add(CovertActionCommand("RAID_SAFEHOUSE", selectedNode.id, code))
                                            selectedCityId = null
                                        },
                                        onQueueCovertAction = { actionType, targetCity ->
                                            pendingCovertActions.add(CovertActionCommand(actionType, targetCity))
                                            selectedCityId = null
                                        },
                                        onQueueDroneOp = { droneId, opType, targetCity ->
                                            pendingDroneMoves.remove(droneId)
                                            pendingDroneOps.removeAll { it.droneId == droneId }
                                            pendingDroneOps.add(DroneOperationCommand(droneId, opType, targetCity))
                                        },
                                        onQueueDroneMove = { droneId, targetBase ->
                                            pendingDroneOps.removeAll { it.droneId == droneId }
                                            pendingDroneMoves[droneId] = targetBase
                                        },
                                        onQueueSafehouse = {
                                            if (selectedNode.id !in pendingSafehouseBuilds) pendingSafehouseBuilds.add(selectedNode.id)
                                        },
                                        onQueueDroneBase = {
                                            if (selectedNode.id !in pendingDroneBaseBuilds) pendingDroneBaseBuilds.add(selectedNode.id)
                                        },
                                        onQueueTech = { type ->
                                            pendingTechDeploys.add(TechDeploymentCommand(type, selectedNode.id))
                                        },
                                        onSelectConnectedCity = { nextId ->
                                            selectedCityId = nextId
                                        },
                                        onClose = { selectedCityId = null },
                                        sheetMode = sheetMode,
                                        onSheetModeChange = { sheetMode = it },
                                        forcedSubTabName = forcedSubTabName
                                    )
                                }
                            }
                        }
                    }
                }
                GameTab.OBJECTIVES -> ObjectivesTabView(scenario, gameState)
                GameTab.HINTS -> HintsTabView(hints, gameState.currentTurn)
                GameTab.AGENTS -> AgentsTabView(
                    state = gameState,
                    onSelectUnitLocation = { cityId, subTab ->
                        selectedCityId = cityId
                        sheetMode = SheetHeightMode.HALF
                        forcedSubTabName = subTab
                        activeTab = GameTab.TACTICAL
                    }
                )
                GameTab.DOSSIER -> DossierView(scenario, gameState)
            }

            // Game Over Debrief Modal
            if (gameState.status != "ACTIVE" && currentAnimEvent == null) {
                GameOverModal(
                    scenario = scenario,
                    gameState = gameState,
                    lastTurnReport = pendingReport,
                    onExtendOperation = {
                        onDismissReport()
                        onExtendOperation()
                    },
                    onConfirmAndReturn = {
                        onDismissReport()
                        onBackToDesk()
                    }
                )
            }

            if (isResolvingTurn) {
                ResolvingTurnOverlay(turn = gameState.currentTurn)
            }
        }

        // Bottom 5-Tab Bar (matching mockup)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BgSurface,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
            ) {
                GameTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { activeTab = tab },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(CyanAccent)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) CyanAccent else TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                                val visibleCluesCount = gameState.discoveredClues.count { it.turnDiscovered <= gameState.currentTurn }
                                val badgeCount = when (tab) {
                                    GameTab.HINTS -> hints.size
                                    GameTab.DOSSIER -> visibleCluesCount
                                    else -> 0
                                }
                                if (badgeCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 6.dp, y = (-4).dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(RedAccent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$badgeCount",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tab.label,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) CyanAccent else TextMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTutorial) {
        SpotlightTutorialOverlay(
            stepIndex = tutorialStep,
            onNext = {
                if (tutorialStep < TOTAL_TUTORIAL_STEPS - 1) {
                    tutorialStep++
                } else {
                    showTutorial = false
                    activeTab = GameTab.TACTICAL
                    selectedCityId = null
                }
            },
            onBack = { if (tutorialStep > 0) tutorialStep-- },
            onSkip = {
                showTutorial = false
                activeTab = GameTab.TACTICAL
                selectedCityId = null
            }
        )
    }
}

@Composable
private fun TacticalMapView(
    scenario: ScenarioConfigJson,
    gameState: GameState,
    selectedCityId: String?,
    bottomObscuredDp: androidx.compose.ui.unit.Dp,
    currentAnimEvent: TurnAnimEvent?,
    animProgress: Float,
    shakeStrength: Float,
    onSelectCity: (String) -> Unit
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val infiniteTransition = rememberInfiniteTransition(label = "tactical_hud")
    val scanBeamProgress by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "scan_beam"
    )
    val radarAngle by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
        label = "radar_sweep"
    )
    val compassCw by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(25000, easing = LinearEasing), RepeatMode.Restart),
        label = "compass_cw"
    )
    val compassCcw by infiniteTransition.animateFloat(
        initialValue = 360f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(30000, easing = LinearEasing), RepeatMode.Restart),
        label = "compass_ccw"
    )
    val pulseFactor by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse),
        label = "node_pulse"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart),
        label = "drone_orbit"
    )

    val nodeMap = remember(scenario) { scenario.nodes.associateBy { it.id } }

    Column(modifier = Modifier.fillMaxSize()) {
        // Legend strip (matching mockup)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = BgPrimary.copy(alpha = 0.95f),
            border = BorderStroke(1.dp, BorderSubtle.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem("Hostile", RedAccent, "DIAMOND")
                LegendItem("Friendly", CyanAccent, "CIRCLE")
                LegendItem("Target", AmberAccent, "TRIANGLE")
            }
        }

        // Interactive Canvas Area
        val shakeX = if (shakeStrength > 0f) sin(shakeStrength * 40f) * 6f * shakeStrength else 0f
        val shakeY = if (shakeStrength > 0f) cos(shakeStrength * 35f) * 5f * shakeStrength else 0f
        val density = LocalDensity.current

        androidx.compose.foundation.layout.BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .background(BgPrimary)
                .graphicsLayer {
                    translationX = shakeX
                    translationY = shakeY
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        zoomScale = (zoomScale * zoom).coerceIn(0.5f, 3.0f)
                        panOffset += pan
                    }
                }
        ) {
            val canvasW = constraints.maxWidth.toFloat()
            val canvasH = constraints.maxHeight.toFloat()
            val basePositions = remember(scenario.scenarioId, canvasW, canvasH) {
                computeBalancedNodePositions(scenario.nodes, canvasW, canvasH, density)
            }
            val obscuredPx = with(density) { bottomObscuredDp.toPx() }
            val connectedNeighborIds = remember(selectedCityId, nodeMap) {
                selectedCityId?.let { nodeMap[it]?.connections?.toSet() }.orEmpty()
            }

            // Re-frame map smoothly around selected city + neighbours in the visible area above the sheet
            LaunchedEffect(selectedCityId, obscuredPx, basePositions) {
                if (selectedCityId == null) {
                    zoomScale = 1f
                    panOffset = Offset.Zero
                } else {
                    val clusterIds = listOf(selectedCityId) + connectedNeighborIds
                    val pts = clusterIds.mapNotNull { basePositions[it] }
                    if (pts.isNotEmpty() && canvasW > 0f && canvasH > 0f) {
                        val minX = pts.minOf { it.x }
                        val maxX = pts.maxOf { it.x }
                        val minY = pts.minOf { it.y }
                        val maxY = pts.maxOf { it.y }
                        val visibleH = (canvasH - obscuredPx).coerceAtLeast(160f)
                        val pad = with(density) { 56.dp.toPx() }
                        val spanX = (maxX - minX).coerceAtLeast(120f)
                        val spanY = (maxY - minY).coerceAtLeast(120f)
                        val fitZoom = minOf(
                            (canvasW - 2f * pad) / spanX,
                            (visibleH - 2f * pad) / spanY
                        ).coerceIn(0.65f, 1.35f)
                        val clusterCx = (minX + maxX) / 2f
                        val clusterCy = (minY + maxY) / 2f
                        val targetScreenCx = canvasW / 2f
                        val targetScreenCy = visibleH / 2f
                        zoomScale = fitZoom
                        panOffset = Offset(
                            x = targetScreenCx - (canvasW / 2f + (clusterCx - canvasW / 2f) * fitZoom),
                            y = targetScreenCy - (canvasH / 2f + (clusterCy - canvasH / 2f) * fitZoom)
                        )
                    }
                }
            }

            fun posFor(nodeId: String): Offset {
                val base = basePositions[nodeId] ?: Offset(canvasW / 2f, canvasH / 2f)
                val cx = canvasW / 2f
                val cy = canvasH / 2f
                return Offset(
                    x = cx + (base.x - cx) * zoomScale + panOffset.x,
                    y = cy + (base.y - cy) * zoomScale + panOffset.y
                )
            }

            // Tap detection using balanced positions
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(scenario.nodes, zoomScale, panOffset, basePositions) {
                        detectTapGestures { tap ->
                            val hit = scenario.nodes.minByOrNull { node ->
                                val pos = posFor(node.id)
                                hypot(pos.x - tap.x, pos.y - tap.y)
                            }
                            if (hit != null) {
                                val pos = posFor(hit.id)
                                if (hypot(pos.x - tap.x, pos.y - tap.y) <= 44.dp.toPx()) {
                                    onSelectCity(hit.id)
                                }
                            }
                        }
                    }
            ) {
                // 1. Background Grid, Radar Sweep, Compass Rings, Connections, Nodes & Turn Animations
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Dual-scale blueprint grid
                    val minorStep = 24.dp.toPx()
                    val majorStep = 120.dp.toPx()
                    var gx = 0f
                    while (gx < w) {
                        drawLine(CyanAccent.copy(alpha = 0.04f), Offset(gx, 0f), Offset(gx, h), 1f)
                        gx += minorStep
                    }
                    var gy = 0f
                    while (gy < h) {
                        drawLine(CyanAccent.copy(alpha = 0.04f), Offset(0f, gy), Offset(w, gy), 1f)
                        gy += minorStep
                    }
                    gx = 0f
                    while (gx < w) {
                        drawLine(CyanAccent.copy(alpha = 0.11f), Offset(gx, 0f), Offset(gx, h), 1.2f)
                        gx += majorStep
                    }
                    gy = 0f
                    while (gy < h) {
                        drawLine(CyanAccent.copy(alpha = 0.11f), Offset(0f, gy), Offset(w, gy), 1.2f)
                        gy += majorStep
                    }

                    // Sweeping vertical HUD scan beam
                    val beamY = scanBeamProgress * h
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, CyanAccent.copy(alpha = 0.06f)),
                            startY = (beamY - 80.dp.toPx()).coerceAtLeast(0f),
                            endY = beamY
                        ),
                        topLeft = Offset(0f, (beamY - 80.dp.toPx()).coerceAtLeast(0f)),
                        size = Size(w, 80.dp.toPx())
                    )

                    // Rotating Radar Sweep (centered with pan/zoom)
                    val radarCenter = Offset(w / 2f + panOffset.x, h / 2f + panOffset.y)
                    rotate(degrees = radarAngle, pivot = radarCenter) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                0.0f to CyanAccent.copy(alpha = 0.14f),
                                0.25f to Color.Transparent,
                                1.0f to Color.Transparent,
                                center = radarCenter
                            ),
                            radius = 240.dp.toPx() * zoomScale,
                            center = radarCenter
                        )
                    }

                    // Concentric HUD Compass Rings (Top-Left & Bottom-Right)
                    drawCompassRings(Offset(54.dp.toPx(), 64.dp.toPx()), 34.dp.toPx(), compassCw, compassCcw)
                    drawCompassRings(Offset(w - 54.dp.toPx(), h - 64.dp.toPx()), 34.dp.toPx(), compassCw, compassCcw)

                    // Dashed Connection Lines
                    val drawnEdges = mutableSetOf<String>()
                    scenario.nodes.forEach { node ->
                        val p1 = posFor(node.id)
                        node.connections.forEach { targetId ->
                            val edgeKey = listOf(node.id, targetId).sorted().joinToString("-")
                            if (drawnEdges.add(edgeKey)) {
                                val target = nodeMap[targetId] ?: return@forEach
                                val p2 = posFor(target.id)
                                val crossBorder = node.territory != target.territory
                                drawLine(
                                    color = if (crossBorder) RedAccent.copy(alpha = 0.35f) else CyanAccent.copy(alpha = 0.24f),
                                    start = p1,
                                    end = p2,
                                    strokeWidth = 1.3.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f), 0f)
                                )
                            }
                        }
                    }

                    // City Nodes + Rings + Orbiting Drones
                    scenario.nodes.forEach { node ->
                        val pos = posFor(node.id)
                        val isTarget = node.id == scenario.targetCity
                        val isHostile = node.territory == "HOSTILE_TERRITORY"
                        val isSelected = node.id == selectedCityId
                        val isSwept = node.id in gameState.hostilePatrolCities || node.id in gameState.surprisePatrolCities
                        val isAirDefense = node.id == gameState.activeDroneDefenseCity
                        val hasDroneBase = node.id in gameState.droneBases

                        val coreColor = when {
                            isTarget -> AmberAccent
                            isHostile -> RedAccent
                            else -> CyanAccent
                        }

                        if (isSwept) {
                            rotate(compassCw * 2f, pivot = pos) {
                                drawCircle(
                                    color = RedAccent.copy(alpha = 0.65f),
                                    radius = 24.dp.toPx(),
                                    center = pos,
                                    style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                                )
                            }
                        }

                        if (isAirDefense) {
                            rotate(compassCcw * 1.5f, pivot = pos) {
                                drawCircle(
                                    color = AmberAccent.copy(alpha = 0.7f),
                                    radius = 26.dp.toPx(),
                                    center = pos,
                                    style = Stroke(width = 1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f)))
                                )
                            }
                        }

                        if (hasDroneBase) {
                            val orbitR = 22.dp.toPx()
                            drawCircle(
                                color = GreenAccent.copy(alpha = 0.28f),
                                radius = orbitR,
                                center = pos,
                                style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)))
                            )
                            val rad = (orbitAngle * PI / 180.0)
                            val dx = pos.x + (orbitR * cos(rad)).toFloat()
                            val dy = pos.y + (orbitR * sin(rad)).toFloat()
                            drawCircle(color = GreenAccent, radius = 3.dp.toPx(), center = Offset(dx, dy))
                        }

                        if (isSelected || node.id in connectedNeighborIds) {
                            val ringR = (17.dp.toPx()) * (1f + (if (isSelected) 0.16f * pulseFactor else 0f))
                            drawCircle(
                                color = (if (isSelected) coreColor else CyanAccent).copy(
                                    alpha = if (isSelected) 0.85f - 0.5f * pulseFactor else 0.55f
                                ),
                                radius = ringR,
                                center = pos,
                                style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f)))
                            )
                        }

                        val shapeSize = 11.dp.toPx()
                        when {
                            isTarget -> drawTriangleShape(pos, shapeSize, AmberAccent)
                            isHostile -> drawDiamondShape(pos, shapeSize, RedAccent)
                            else -> drawCircle(
                                color = CyanAccent,
                                radius = shapeSize * 0.88f,
                                center = pos,
                                style = Stroke(width = 2.4.dp.toPx())
                            )
                        }
                    }

                    // Active Turn Animation Event Overlay
                    currentAnimEvent?.let { ev ->
                        val toPos = posFor(ev.toCity)
                        val fromPos = ev.fromCity?.let { posFor(it) }
                        drawTurnAnimation(ev, animProgress, fromPos, toPos)
                    }
                }

                // 2. Crisp Compose Text Labels & Asset Chips per City Node
                scenario.nodes.forEach { node ->
                    val pos = posFor(node.id)
                    val agentCount = gameState.agents.count { it.currentCity == node.id }
                    val teamCount = gameState.tacticalTeams.count { it.currentCity == node.id }
                    val defShCount = gameState.safehouses.count { it.cityNode == node.id && it.ownerFaction == "DEFENDER" }
                    val hostShCount = gameState.safehouses.count { it.cityNode == node.id && it.ownerFaction == "HOSTILE" && it.uncovered }
                    val droneCount = gameState.drones.count { it.currentCity == node.id && it.status == "ACTIVE" }

                    if (agentCount + teamCount + defShCount + hostShCount + droneCount > 0) {
                        Row(
                            modifier = Modifier
                                .offset { IntOffset((pos.x - 42.dp.toPx()).roundToInt(), (pos.y - 38.dp.toPx()).roundToInt()) },
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (agentCount > 0) MiniChip("$agentCount", CyanAccent, Icons.Default.Person)
                            if (defShCount > 0) MiniChip("$defShCount", CyanAccent, Icons.Default.Home)
                            if (teamCount > 0) MiniChip("$teamCount", RedAccent, Icons.Default.Security)
                            if (hostShCount > 0) MiniChip("$hostShCount", RedAccent, Icons.Default.Home)
                            if (droneCount > 0) MiniChip("$droneCount", GreenAccent, Icons.Default.GpsFixed)
                        }
                    }

                    val shortLabel = cleanMapCityLabel(node.name)
                    Text(
                        text = shortLabel,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .width(110.dp)
                            .offset {
                                IntOffset((pos.x - 55.dp.toPx()).roundToInt(), (pos.y + 15.dp.toPx()).roundToInt())
                            }
                    )
                }

                // Active Animation Banner
                currentAnimEvent?.let { ev ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = BgSurface.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, CyanAccent)
                    ) {
                        Text(
                            text = ev.label.ifBlank { "${ev.kind} · ${ev.outcome.ifBlank { ev.toCity.uppercase() }}" },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Floating Zoom Controls (Bottom-Right)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ZoomBtn(Icons.Default.Add) { zoomScale = (zoomScale + 0.2f).coerceAtMost(3f) }
                    ZoomBtn(Icons.Default.Remove) { zoomScale = (zoomScale - 0.2f).coerceAtLeast(0.5f) }
                    ZoomBtn(Icons.Default.CenterFocusStrong) {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendItem(label: String, color: Color, shape: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(modifier = Modifier.size(10.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            when (shape) {
                "DIAMOND" -> drawDiamondShape(c, r, color)
                "TRIANGLE" -> drawTriangleShape(c, r, color)
                else -> drawCircle(color, r, c, style = Stroke(width = 1.6.dp.toPx()))
            }
        }
        Text(text = label, fontSize = 11.sp, color = TextMuted)
    }
}

@Composable
private fun MiniChip(count: String, color: Color, icon: ImageVector) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = BgSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(10.dp))
            Text(text = count, fontSize = 9.sp, fontFamily = FontFamily.Monospace, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ZoomBtn(icon: ImageVector, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .size(34.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(6.dp),
        color = BgSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun CityActionDrawerContent(
    node: ScenarioNode,
    gameState: GameState,
    onQueueSafehouse: () -> Unit,
    onQueueTech: (String) -> Unit,
    onQueueRaid: (String) -> Unit,
    onQueueDroneOp: (Int, String) -> Unit,
    onMoveFirstAgentHere: () -> Unit,
    onMoveFirstTeamHere: () -> Unit,
    onClose: () -> Unit
) {
    val isHostile = node.territory == "HOSTILE_TERRITORY"
    val shCost = if (isHostile) "$40K" else "$20K"
    val raidCost = if (isHostile) "$150K" else "$80K"
    val friendlyShs = gameState.safehouses.filter { it.cityNode == node.id && it.ownerFaction == "DEFENDER" }
    val hostileShs = gameState.safehouses.filter { it.cityNode == node.id && it.ownerFaction == "HOSTILE" && it.uncovered }
    val stationedAgents = gameState.agents.filter { it.currentCity == node.id }
    val stationedTeams = gameState.tacticalTeams.filter { it.currentCity == node.id }
    val activeDrone = gameState.drones.firstOrNull { it.status == "ACTIVE" }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "TACTICAL REPORT · ${node.name.uppercase()}",
            fontFamily = FontFamily.Monospace,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = CyanAccent
        )
        Text(
            text = "Zone: ${if (isHostile) "HOSTILE" else "FRIENDLY"} · Heat: ${gameState.cityHeat[node.id] ?: 0}%",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            color = TextMuted
        )

        HorizontalDivider(color = BorderSubtle)

        Text(
            text = "Friendly Safehouses: ${friendlyShs.size} · Exposed Hostile: ${hostileShs.size}",
            fontSize = 12.sp,
            color = TextPrimary
        )
        Text(
            text = "Agents: ${stationedAgents.joinToString { it.codename }.ifBlank { "None" }} · Teams: ${stationedTeams.joinToString { it.name }.ifBlank { "None" }}",
            fontSize = 12.sp,
            color = TextMuted
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { onQueueSafehouse(); onClose() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
            ) {
                Text("Build SH ($shCost)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onQueueTech("CCTV"); onClose() },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, CyanAccent)
            ) {
                Text("CCTV ($30K)", fontSize = 12.sp, color = CyanAccent)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onMoveFirstAgentHere(); onClose() },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text("Move Agent", fontSize = 12.sp, color = TextPrimary)
            }
            OutlinedButton(
                onClick = { onMoveFirstTeamHere(); onClose() },
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Text("Move Team", fontSize = 12.sp, color = TextPrimary)
            }
        }

        if (activeDrone != null) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onQueueDroneOp(activeDrone.id, "RECON"); onClose() },
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, GreenAccent)
                ) {
                    Text("Drone Recon ($15K)", fontSize = 12.sp, color = GreenAccent)
                }
                if (hostileShs.isNotEmpty()) {
                    Button(
                        onClick = { onQueueRaid(hostileShs.first().safehouseCode); onClose() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = RedAccent, contentColor = Color.White)
                    ) {
                        Text("Raid SH ($raidCost)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ObjectivesTabView(scenario: ScenarioConfigJson, state: GameState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("TACTICAL OPERATIONS BOARD", fontFamily = FontFamily.Monospace, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
        }
        item {
            Surface(shape = RoundedCornerShape(10.dp), color = BgCard, border = BorderStroke(1.dp, BorderSubtle)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(scenario.title.uppercase(), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Target: ${scenario.targetVip.ifBlank { scenario.targetCity }} · Attack: ${scenario.attackForm}", fontSize = 12.sp, color = AmberAccent)
                    Text(scenario.briefing, fontSize = 13.sp, color = TextMuted, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun HintsTabView(hints: List<com.spygame.compose.engine.TacticalHint>, turn: Int) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("TACTICAL ADVISORIES · TURN $turn", fontFamily = FontFamily.Monospace, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
        }
        items(hints) { hint ->
            Surface(shape = RoundedCornerShape(10.dp), color = BgCard, border = BorderStroke(1.dp, BorderSubtle)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(hint.title, fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
                    Text(hint.body, fontSize = 13.sp, color = TextPrimary, lineHeight = 18.sp)
                }
            }
        }
    }
}

@Composable
private fun AgentsTabView(
    state: GameState,
    onSelectUnitLocation: (cityId: String, subTabName: String) -> Unit
) {
    val droneNames = listOf("Alpha", "Bravo", "Charlie", "Delta")
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "FIELD AGENTS",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CyanAccent,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        items(state.agents) { ag ->
            val cityLabel = ag.currentCity?.let {
                cleanMapCityLabel(it.replace("_", " "))
            } ?: "Unassigned"
            val taskLabel = formatTaskPlainEnglish(ag.activeTask)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .let { m ->
                        val city = ag.currentCity
                        if (city != null) m.clickable { onSelectUnitLocation(city, "AGENTS") } else m
                    },
                shape = RoundedCornerShape(10.dp),
                color = BgCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactUnitAvatar(
                        variantIndex = ag.id,
                        borderColor = CyanAccent.copy(alpha = 0.35f),
                        bgTint = Color(0xFF15252D),
                        isAgent = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ag.codename,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = cityLabel,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CyanAccent.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = taskLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = CyanAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "TACTICAL TEAMS",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = RedAccent,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
            )
        }
        items(state.tacticalTeams) { team ->
            val stationLabel = team.currentCity?.let {
                cleanMapCityLabel(it.replace("_", " "))
            } ?: "Unassigned"
            val combatScore = team.skills["combat"] ?: 80
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .let { m ->
                        val city = team.currentCity
                        if (city != null) m.clickable { onSelectUnitLocation(city, "AGENTS") } else m
                    },
                shape = RoundedCornerShape(10.dp),
                color = BgCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactUnitAvatar(
                        variantIndex = team.id + 1,
                        borderColor = RedAccent.copy(alpha = 0.65f),
                        bgTint = Color(0xFF2B181A),
                        isAgent = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = team.name,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = stationLabel,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BgSurface,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Text(
                            text = "Combat $combatScore",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "DRONES",
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = GreenAccent,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
            )
        }
        items(state.drones) { drone ->
            val baseLabel = cleanMapCityLabel(drone.currentCity.replace("_", " "))
            val droneCallsign = droneNames.getOrNull(drone.id - 1) ?: "#${drone.id}"
            val (statusLabel, statusColor) = when (drone.status) {
                "ACTIVE" -> "Ready" to GreenAccent
                "SERVICING" -> "Servicing" to AmberAccent
                "DAMAGED" -> "Damaged" to AmberAccent
                "SHOT_DOWN" -> "Shot down" to RedAccent
                else -> drone.status.lowercase().replaceFirstChar { it.uppercase() } to TextMuted
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectUnitLocation(drone.currentCity, "DRONES") },
                shape = RoundedCornerShape(10.dp),
                color = BgCard,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.1f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.GpsFixed,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Drone $droneCallsign",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = "$baseLabel · ${drone.type}",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = statusLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactUnitAvatar(
    variantIndex: Int,
    borderColor: Color,
    bgTint: Color,
    isAgent: Boolean
) {
    Canvas(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgTint)
            .border(1.dp, borderColor, RoundedCornerShape(8.dp))
    ) {
        val w = size.width
        val h = size.height
        // Shoulders
        drawOval(
            color = Color(0xFF141E28),
            topLeft = Offset(w * 0.18f, h * 0.60f),
            size = Size(w * 0.64f, h * 0.50f)
        )
        // Hair / helmet
        drawCircle(
            color = if (variantIndex % 2 == 0) Color(0xFF1E2630) else Color(0xFF423127),
            radius = w * 0.19f,
            center = Offset(w * 0.50f, h * 0.36f)
        )
        // Face
        drawCircle(
            color = if (variantIndex % 3 == 0) Color(0xFFE0B48D) else Color(0xFFC59670),
            radius = w * 0.155f,
            center = Offset(w * 0.50f, h * 0.40f)
        )
        // Visor / glasses
        if (isAgent || variantIndex % 2 == 0) {
            drawRoundRect(
                color = Color(0xFF161D26),
                topLeft = Offset(w * 0.34f, h * 0.355f),
                size = Size(w * 0.32f, h * 0.08f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
            )
        }
    }
}

private fun formatTaskPlainEnglish(task: String): String = when (task) {
    "FIND_SUSPECT" -> "Gather intelligence"
    "MONITOR_FINANCE" -> "Investigate finance"
    "MONITOR_LOGISTICS" -> "Investigate logistics"
    "UNCOVER_SAFEHOUSE" -> "Uncover safehouse"
    "TRAINING" -> "Training"
    else -> task.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
}

@Composable
private fun DossierTabView(state: GameState) {
    val visibleClues = state.discoveredClues.filter { it.turnDiscovered <= state.currentTurn }.reversed()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("CASE FILE & INTELLIGENCE LOG", fontFamily = FontFamily.Monospace, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
        }
        if (visibleClues.isEmpty()) {
            item {
                Text(
                    text = "No confirmed intelligence in dossier yet. End turns or run recon to gather clues.",
                    fontSize = 13.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
                )
            }
        } else {
            items(visibleClues) { clue ->
                Surface(shape = RoundedCornerShape(8.dp), color = BgCard, border = BorderStroke(1.dp, BorderSubtle)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("TURN ${clue.turnDiscovered} · ${clue.source}", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = CyanAccent)
                        Text(clue.clueText, fontSize = 13.sp, color = TextPrimary, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

private fun computeBalancedNodePositions(
    nodes: List<ScenarioNode>,
    w: Float,
    h: Float,
    density: Density
): Map<String, Offset> {
    if (nodes.isEmpty() || w <= 0f || h <= 0f) return emptyMap()

    val padLeft = with(density) { 64.dp.toPx() }
    val padRight = with(density) { 64.dp.toPx() }
    val padTop = with(density) { 74.dp.toPx() }
    val padBottom = with(density) { 58.dp.toPx() }
    val usableW = (w - padLeft - padRight).coerceAtLeast(100f)
    val usableH = (h - padTop - padBottom).coerceAtLeast(100f)

    val minX = nodes.minOf { it.coordinates.x }.toFloat()
    val maxX = nodes.maxOf { it.coordinates.x }.toFloat()
    val minY = nodes.minOf { it.coordinates.y }.toFloat()
    val maxY = nodes.maxOf { it.coordinates.y }.toFloat()
    val spanX = (maxX - minX).coerceAtLeast(1f)
    val spanY = (maxY - minY).coerceAtLeast(1f)

    // 1. Normalize nodes to fill most of the usable screen while preserving relative direction
    val pts = nodes.map { node ->
        val nx = (node.coordinates.x.toFloat() - minX) / spanX
        val ny = (node.coordinates.y.toFloat() - minY) / spanY
        floatArrayOf(padLeft + nx * usableW, padTop + ny * usableH)
    }.toMutableList()

    // 2. Iterative elliptical repulsion (+10% spacing) so no city shapes, labels, or chips overlap
    val minDx = with(density) { 108.dp.toPx() }
    val minDy = with(density) { 90.dp.toPx() }

    repeat(50) {
        for (i in pts.indices) {
            for (j in i + 1 until pts.size) {
                var dx = pts[j][0] - pts[i][0]
                var dy = pts[j][1] - pts[i][1]
                if (dx == 0f && dy == 0f) {
                    dx = 1f
                    dy = 1f
                }
                val ox = minDx - kotlin.math.abs(dx)
                val oy = minDy - kotlin.math.abs(dy)
                if (ox > 0f && oy > 0f) {
                    // Push apart along the axis needing less displacement (or both smoothly)
                    if (ox / minDx < oy / minDy) {
                        val push = ox * 0.52f * if (dx >= 0f) 1f else -1f
                        pts[i][0] -= push
                        pts[j][0] += push
                    } else {
                        val push = oy * 0.52f * if (dy >= 0f) 1f else -1f
                        pts[i][1] -= push
                        pts[j][1] += push
                    }
                }
            }
        }
        // Clamp inside screen bounds
        for (i in pts.indices) {
            pts[i][0] = pts[i][0].coerceIn(padLeft, w - padRight)
            pts[i][1] = pts[i][1].coerceIn(padTop, h - padBottom)
        }
    }

    return nodes.mapIndexed { index, node ->
        node.id to Offset(pts[index][0], pts[index][1])
    }.toMap()
}

private fun DrawScope.drawDiamondShape(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r, center.y)
        close()
    }
    drawPath(path, color, style = Stroke(width = 2.4.dp.toPx()))
}

private fun DrawScope.drawTriangleShape(center: Offset, r: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r, center.y + r * 0.85f)
        lineTo(center.x - r, center.y + r * 0.85f)
        close()
    }
    drawPath(path, color, style = Stroke(width = 2.4.dp.toPx()))
}

private fun DrawScope.drawCompassRings(center: Offset, radius: Float, cw: Float, ccw: Float) {
    rotate(cw, pivot = center) {
        drawCircle(
            color = CyanAccent.copy(alpha = 0.14f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 16f)))
        )
    }
    rotate(ccw, pivot = center) {
        drawCircle(
            color = CyanAccent.copy(alpha = 0.10f),
            radius = radius * 0.72f,
            center = center,
            style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 8f)))
        )
    }
}

private fun DrawScope.drawTurnAnimation(
    ev: TurnAnimEvent,
    p: Float,
    fromPos: Offset?,
    toPos: Offset
) {
    when (ev.kind) {
        "DRONE_OP", "UNIT_MOVE" -> {
            if (fromPos != null) {
                val color = if (ev.kind == "DRONE_OP") GreenAccent else if (ev.outcome == "TEAM_MOVE") RedAccent else CyanAccent
                drawLine(
                    color = color.copy(alpha = 0.35f),
                    start = fromPos,
                    end = toPos,
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                )
                val cur = Offset(
                    fromPos.x + (toPos.x - fromPos.x) * p,
                    fromPos.y + (toPos.y - fromPos.y) * p
                )
                drawLine(color = color, start = fromPos, end = cur, strokeWidth = 2.5.dp.toPx())
                drawCircle(color = color, radius = 5.dp.toPx(), center = cur)
                drawCircle(color = color.copy(alpha = 1f - p), radius = (10f + 22f * p).dp.toPx(), center = cur, style = Stroke(2f))
            }
        }
        "BUILD_SAFEHOUSE" -> {
            val r = (28f - 14f * p).dp.toPx()
            rotate(p * 360f, pivot = toPos) {
                drawCircle(CyanAccent, r, toPos, style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
            }
        }
        "EXPOSE_SAFEHOUSE" -> {
            val r = (12f + 28f * p).dp.toPx()
            drawCircle(AmberAccent.copy(alpha = 1f - p), r, toPos, style = Stroke(2.2.dp.toPx()))
        }
        "COMBAT" -> {
            val color = if (ev.outcome == "COMBAT_VICTORY") AmberAccent else RedAccent
            val r = (10f + 34f * p).dp.toPx()
            drawCircle(color.copy(alpha = 1f - p), r, toPos, style = Stroke(3.dp.toPx()))
            for (k in 0 until 8) {
                val ang = (k * 45.0) * PI / 180.0
                val pEnd = Offset(toPos.x + (r * cos(ang)).toFloat(), toPos.y + (r * sin(ang)).toFloat())
                drawLine(color.copy(alpha = 1f - p), toPos, pEnd, strokeWidth = 2.dp.toPx())
            }
        }
        "LOSS" -> {
            val r = (34f * (1f - p)).dp.toPx()
            drawCircle(RedAccent.copy(alpha = 1f - p * 0.5f), r, toPos, style = Stroke(2.5.dp.toPx()))
        }
    }
}

private val CITY_SUFFIXES = setOf(
    "outpost", "centre", "center", "station", "sector", "corridor", "post",
    "hub", "port", "node", "hq", "district", "capital", "frontier", "enclave",
    "base", "terminal", "zone", "city", "harbor", "harbour"
)

private fun cleanMapCityLabel(rawName: String): String {
    val words = rawName.trim().split(Regex("\\s+")).toMutableList()
    while (words.size > 1 && words.last().lowercase() in CITY_SUFFIXES) {
        words.removeAt(words.lastIndex)
    }
    return words.joinToString(" ")
}

private fun formatBudgetShort(budget: Long): String {
    return if (budget >= 1_000_000L) {
        String.format(Locale.US, "$%.1fM", budget / 1_000_000.0)
    } else if (budget >= 1_000L) {
        String.format(Locale.US, "$%.0fK", budget / 1_000.0)
    } else {
        "$$budget"
    }
}

private fun tickerSeverityColor(severity: String): Color = when (severity) {
    "CRITICAL" -> RedAccent
    "WARNING" -> AmberAccent
    "INTEL" -> CyanAccent
    else -> GreenAccent
}

private fun tickerSeverityIcon(severity: String) = when (severity) {
    "CRITICAL" -> Icons.Default.Dangerous
    "WARNING" -> Icons.Default.Warning
    "INTEL" -> Icons.Default.Search
    else -> Icons.Default.CheckCircle
}

@Composable
private fun LastTurnTickerOverlay(
    events: List<TickerEvent>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onJumpToCity: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val turnNumber = events.firstOrNull()?.turn ?: 1
    val badgeDotColor = when {
        events.any { it.severity == "CRITICAL" } -> RedAccent
        events.any { it.severity == "WARNING" } -> AmberAccent
        else -> CyanAccent
    }
    val pulseTransition = rememberInfiniteTransition(label = "ticker_dot_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_alpha"
    )

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        // Running Marquee Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clickable { onToggleExpand() },
            color = BgSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left turn badge with status dot
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(badgeDotColor.copy(alpha = dotAlpha))
                    )
                    Text(
                        text = "T$turnNumber",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(BorderSubtle)
                )

                // Marquee items
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            velocity = 42.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    events.forEachIndexed { idx, ev ->
                        val color = tickerSeverityColor(ev.severity)
                        Icon(
                            imageVector = tickerSeverityIcon(ev.severity),
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = ev.message,
                            fontSize = 12.sp,
                            color = if (ev.severity == "CRITICAL") RedAccent else TextPrimary,
                            maxLines = 1
                        )
                        if (idx < events.lastIndex) {
                            Text(
                                text = "   |   ",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }

                // Expand / Collapse square button
                Surface(
                    modifier = Modifier
                        .size(26.dp)
                        .clickable { onToggleExpand() },
                    shape = RoundedCornerShape(4.dp),
                    color = BgCard,
                    border = BorderStroke(1.dp, if (expanded) CyanAccent else BorderSubtle)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (expanded) "Collapse feed" else "Expand feed",
                            tint = if (expanded) CyanAccent else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Expanded Event Feed
        AnimatedVisibility(visible = expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = BgPrimary.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "This turn",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "${events.size} event${if (events.size == 1) "" else "s"}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }

                    HorizontalDivider(color = BorderSubtle)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        events.forEachIndexed { idx, ev ->
                            val color = tickerSeverityColor(ev.severity)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(26.dp),
                                    shape = RoundedCornerShape(4.dp),
                                    color = color.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = tickerSeverityIcon(ev.severity),
                                            contentDescription = null,
                                            tint = color,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = ev.message,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = if (ev.severity == "CRITICAL") RedAccent else TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )

                                if (!ev.cityId.isNullOrBlank()) {
                                    Surface(
                                        modifier = Modifier.clickable { onJumpToCity(ev.cityId) },
                                        shape = RoundedCornerShape(4.dp),
                                        color = CyanAccent.copy(alpha = 0.08f),
                                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = ev.cityId.replaceFirstChar { it.uppercase() },
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                color = CyanAccent
                                            )
                                            Icon(
                                                imageVector = Icons.Default.NorthEast,
                                                contentDescription = "Jump to city",
                                                tint = CyanAccent,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = BgCard,
                                        border = BorderStroke(1.dp, BorderSubtle)
                                    ) {
                                        Text(
                                            text = "Unknown",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = TextMuted,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (idx < events.lastIndex) {
                                HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                            }
                        }
                    }

                    HorizontalDivider(color = BorderSubtle)

                    Text(
                        text = "Tap a city to jump to it on the map",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ResolvingTurnOverlay(turn: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "radar_sweep")
    val sweepAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sweep_angle"
    )
    var phaseIdx by remember { mutableIntStateOf(0) }
    val phases = remember {
        listOf(
            "Moving enemy operatives...",
            "Processing surveillance & intel...",
            "Evaluating combat & drones...",
            "Compiling tactical report..."
        )
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(550)
            phaseIdx = (phaseIdx + 1) % phases.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            shape = RoundedCornerShape(6.dp),
            color = BgPrimary.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Animated Radar Sweep
                Canvas(modifier = Modifier.size(124.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 4.dp.toPx()

                    // Outer fill
                    drawCircle(
                        color = CyanAccent.copy(alpha = 0.04f),
                        radius = radius,
                        center = center
                    )

                    // Concentric radar rings
                    listOf(1f, 0.66f, 0.33f).forEach { frac ->
                        drawCircle(
                            color = CyanAccent.copy(alpha = 0.22f),
                            radius = radius * frac,
                            center = center,
                            style = Stroke(1.dp.toPx())
                        )
                    }

                    // Crosshair lines
                    drawLine(
                        color = CyanAccent.copy(alpha = 0.16f),
                        start = Offset(center.x - radius, center.y),
                        end = Offset(center.x + radius, center.y),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = CyanAccent.copy(alpha = 0.16f),
                        start = Offset(center.x, center.y - radius),
                        end = Offset(center.x, center.y + radius),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Trailing sweep wedge
                    drawArc(
                        color = CyanAccent.copy(alpha = 0.18f),
                        startAngle = sweepAngle - 48f,
                        sweepAngle = 48f,
                        useCenter = true,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f)
                    )

                    // Leading sweep beam
                    val rad = Math.toRadians(sweepAngle.toDouble())
                    val beamEnd = Offset(
                        center.x + (radius * cos(rad)).toFloat(),
                        center.y + (radius * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = CyanAccent,
                        start = center,
                        end = beamEnd,
                        strokeWidth = 2.dp.toPx()
                    )

                    // Subtle threat blips
                    drawCircle(
                        color = RedAccent.copy(alpha = 0.45f),
                        radius = 3.5.dp.toPx(),
                        center = Offset(center.x + radius * 0.35f, center.y - radius * 0.42f)
                    )
                    drawCircle(
                        color = RedAccent.copy(alpha = 0.35f),
                        radius = 3.dp.toPx(),
                        center = Offset(center.x + radius * 0.22f, center.y + radius * 0.34f)
                    )

                    // Center dot
                    drawCircle(
                        color = CyanAccent,
                        radius = 4.dp.toPx(),
                        center = center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Turn $turn",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Resolving turn",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = phases[phaseIdx],
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = CyanAccent
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 4-segment progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .background(
                                    if (idx <= phaseIdx) CyanAccent else CyanAccent.copy(alpha = 0.22f),
                                    RoundedCornerShape(2.dp)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Please keep the app open",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
        }
    }
}
