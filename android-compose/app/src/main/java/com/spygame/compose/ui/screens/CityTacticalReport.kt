package com.spygame.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spygame.compose.data.model.ScenarioConfigJson
import com.spygame.compose.data.model.ScenarioNode
import com.spygame.compose.engine.Agent
import com.spygame.compose.engine.Drone
import com.spygame.compose.engine.GameState
import com.spygame.compose.engine.TacticalTeam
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

enum class SheetHeightMode {
    PEEK,
    HALF,
    FULL
}

private enum class ReportSubTab {
    AGENTS,
    DRONES,
    RESOURCES
}

private data class BuildOption(
    val id: String,
    val label: String,
    val costLabel: String,
    val costAmount: Long,
    val alreadyBuilt: Boolean = false
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CityTacticalReport(
    node: ScenarioNode,
    scenario: ScenarioConfigJson,
    gameState: GameState,
    pendingAgentTasks: Map<Int, String>,
    pendingAgentMoves: Map<Int, String>,
    pendingTeamMoves: Map<Int, String>,
    pendingDroneOps: Map<Int, Pair<String, String>>,
    pendingDroneMoves: Map<Int, String>,
    pendingSafehouseBuilds: List<String>,
    pendingDroneBaseBuilds: List<String>,
    pendingTechTypes: List<String>,
    onSetAgentTask: (Int, String) -> Unit,
    onQueueAgentMove: (Int, String) -> Unit,
    onQueueTeamMove: (Int, String) -> Unit,
    onQueueRaid: (String) -> Unit,
    onQueueCovertAction: (String, String) -> Unit,
    onQueueDroneOp: (Int, String, String) -> Unit,
    onQueueDroneMove: (Int, String) -> Unit,
    onQueueSafehouse: () -> Unit,
    onQueueDroneBase: () -> Unit,
    onQueueTech: (String) -> Unit,
    onSelectConnectedCity: (String) -> Unit,
    onClose: () -> Unit,
    sheetMode: SheetHeightMode = SheetHeightMode.HALF,
    onSheetModeChange: (SheetHeightMode) -> Unit = {},
    forcedSubTabName: String? = null
) {
    val isHostile = node.territory == "HOSTILE_TERRITORY"
    val nodeMap = remember(scenario) { scenario.nodes.associateBy { it.id } }
    val isFriendlyBorder = remember(node.id, nodeMap) {
        !isHostile && node.connections.any { nodeMap[it]?.territory == "HOSTILE_TERRITORY" }
    }

    val stationedAgents = gameState.agents.filter { it.currentCity == node.id }
    val stationedTeams = gameState.tacticalTeams.filter { it.currentCity == node.id }
    val agentsAndTeamsCount = stationedAgents.size + stationedTeams.size

    val isDroneBase = node.id in gameState.droneBases || node.id in pendingDroneBaseBuilds
    val stationedDrones = gameState.drones.filter { it.currentCity == node.id && it.status != "SHOT_DOWN" }
    val installedTech = gameState.espionageResources.filter { it.cityNode == node.id }
    val resourcesCount = installedTech.size + (if (isDroneBase) 1 else 0)

    var activeSubTab by remember(node.id) {
        mutableStateOf(
            when {
                agentsAndTeamsCount > 0 -> ReportSubTab.AGENTS
                isDroneBase || stationedDrones.isNotEmpty() -> ReportSubTab.DRONES
                else -> ReportSubTab.RESOURCES
            }
        )
    }

    androidx.compose.runtime.LaunchedEffect(forcedSubTabName) {
        when (forcedSubTabName) {
            "AGENTS" -> activeSubTab = ReportSubTab.AGENTS
            "DRONES" -> activeSubTab = ReportSubTab.DRONES
            "RESOURCES" -> activeSubTab = ReportSubTab.RESOURCES
        }
    }

    val friendlyShs = gameState.safehouses.filter { it.cityNode == node.id && it.ownerFaction == "DEFENDER" }
    val enemyShs = gameState.safehouses.filter { it.cityNode == node.id && it.ownerFaction == "HOSTILE" && it.uncovered }
    val heat = gameState.cityHeat[node.id] ?: 0

    // Lifted Drone & Resource selection state so the CTA button can be pinned at the bottom of the sheet
    var expandedDroneId by remember(node.id) { mutableIntStateOf(stationedDrones.firstOrNull()?.id ?: -1) }
    var selectedDroneMode by remember(node.id) { mutableStateOf("RECON") }
    var selectedDroneTarget by remember(node.id) { mutableStateOf<String?>(null) }

    val resActiveTypes = remember(installedTech, pendingTechTypes) {
        (installedTech.map { it.type } + pendingTechTypes).toSet()
    }
    val resShCostLabel = if (isHostile) "$40K" else "$20K"
    val resShCostAmt = if (isHostile) 40_000L else 20_000L
    val buildOptions = remember(node.id, isHostile, isFriendlyBorder, isDroneBase, resActiveTypes) {
        listOfNotNull(
            BuildOption("SAFEHOUSE", "Safehouse", resShCostLabel, resShCostAmt),
            if ("CCTV" !in resActiveTypes) BuildOption("CCTV", "CCTV", "$30K", 30_000L) else null,
            if ("WIRE_TAP" !in resActiveTypes) BuildOption("WIRE_TAP", "Wire tap", "$20K", 20_000L) else null,
            if ("PHONE_TAP" !in resActiveTypes) BuildOption("PHONE_TAP", "Phone tap", "$20K", 20_000L) else null,
            if ("SATELLITE" !in resActiveTypes) BuildOption("SATELLITE", "Satellite", "$50K", 50_000L) else null,
            if (!isHostile && "FINANCE_MONITOR" !in resActiveTypes) BuildOption("FINANCE_MONITOR", "Finance monitor", "$50K", 50_000L) else null,
            if (!isHostile && "BIOMETRIC_SCAN" !in resActiveTypes) BuildOption("BIOMETRIC_SCAN", "Biometric scan", "$35K", 35_000L) else null,
            if (!isHostile && "SIGNAL_JAMMER" !in resActiveTypes) BuildOption("SIGNAL_JAMMER", "Signal jammer", "$25K", 25_000L) else null,
            if (isFriendlyBorder && "BORDER_GUARD" !in resActiveTypes) BuildOption("BORDER_GUARD", "Border guard", "$40K", 40_000L) else null,
            if (!isHostile && !isDroneBase) BuildOption("DRONE_BASE", "Drone base", "$200K", 200_000L) else null
        )
    }
    var selectedBuildOptionId by remember(node.id, buildOptions) {
        mutableStateOf(buildOptions.firstOrNull()?.id ?: "SAFEHOUSE")
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        color = BgPrimary,
        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Drag Handle + Compact Header (always visible in Peek, Half, Full)
            var dragAccum by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(sheetMode) {
                        detectVerticalDragGestures(
                            onDragStart = { dragAccum = 0f },
                            onVerticalDrag = { _, dragAmount -> dragAccum += dragAmount },
                            onDragEnd = {
                                when {
                                    dragAccum < -60f -> {
                                        val next = when (sheetMode) {
                                            SheetHeightMode.PEEK -> SheetHeightMode.HALF
                                            SheetHeightMode.HALF -> SheetHeightMode.FULL
                                            SheetHeightMode.FULL -> SheetHeightMode.FULL
                                        }
                                        onSheetModeChange(next)
                                    }
                                    dragAccum > 60f -> {
                                        val next = when (sheetMode) {
                                            SheetHeightMode.FULL -> SheetHeightMode.HALF
                                            SheetHeightMode.HALF -> SheetHeightMode.PEEK
                                            SheetHeightMode.PEEK -> SheetHeightMode.PEEK
                                        }
                                        onSheetModeChange(next)
                                    }
                                }
                            }
                        )
                    }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Drag pill (tap cycles Half -> Full -> Peek -> Half)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val next = when (sheetMode) {
                                SheetHeightMode.HALF -> SheetHeightMode.FULL
                                SheetHeightMode.FULL -> SheetHeightMode.PEEK
                                SheetHeightMode.PEEK -> SheetHeightMode.HALF
                            }
                            onSheetModeChange(next)
                        }
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .background(BorderSubtle, RoundedCornerShape(2.dp))
                    )
                }

                // Header Row: Tactical report + City Name + Hostile/Friendly pill + Close X
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tactical report",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                        Text(
                            text = cleanCityTitle(node.name),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val badgeColor = if (isHostile) RedAccent else CyanAccent
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = badgeColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = if (isHostile) "Hostile" else "Friendly",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            modifier = Modifier
                                .size(32.dp)
                                .clickable { onClose() },
                            shape = RoundedCornerShape(6.dp),
                            color = BgSurface,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close report",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (sheetMode != SheetHeightMode.PEEK) {
                // Sub-Tabs: Agents | Drones | Resources (always visible in Half & Full)
                Column {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        SubTabHeader(
                            label = "Agents",
                            count = agentsAndTeamsCount,
                            selected = activeSubTab == ReportSubTab.AGENTS,
                            modifier = Modifier.weight(1f),
                            onClick = { activeSubTab = ReportSubTab.AGENTS }
                        )
                        if (isDroneBase || stationedDrones.isNotEmpty()) {
                            SubTabHeader(
                                label = "Drones",
                                count = stationedDrones.size,
                                selected = activeSubTab == ReportSubTab.DRONES,
                                modifier = Modifier.weight(1f),
                                onClick = { activeSubTab = ReportSubTab.DRONES }
                            )
                        }
                        SubTabHeader(
                            label = "Resources",
                            count = resourcesCount,
                            selected = activeSubTab == ReportSubTab.RESOURCES,
                            modifier = Modifier.weight(1f),
                            onClick = { activeSubTab = ReportSubTab.RESOURCES }
                        )
                    }
                    HorizontalDivider(color = BorderSubtle)
                }

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Detection Heat Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Detection heat",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                        LinearProgressIndicator(
                            progress = { (heat / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = if (heat >= 50) RedAccent else AmberAccent,
                            trackColor = BorderSubtle
                        )
                        Text(
                            text = "$heat%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    // Friendly Safehouse & Enemy Safehouse 2-Column Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            color = BgSurface,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Friendly safehouse",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                                if (friendlyShs.isEmpty() && node.id !in pendingSafehouseBuilds) {
                                    Text(
                                        text = "None established",
                                        fontSize = 12.sp,
                                        color = TextMuted.copy(alpha = 0.7f)
                                    )
                                } else {
                                    friendlyShs.forEach { sh ->
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = CyanAccent.copy(alpha = 0.10f),
                                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Home, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(13.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "#${sh.safehouseCode} · ${sh.subLocality}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    color = CyanAccent
                                                )
                                            }
                                        }
                                    }
                                    if (node.id in pendingSafehouseBuilds) {
                                        Text("Queued for build", fontSize = 11.sp, color = GreenAccent)
                                    }
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(6.dp),
                            color = BgSurface,
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Enemy safehouse",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                                if (enemyShs.isEmpty()) {
                                    Text(
                                        text = "None revealed",
                                        fontSize = 12.sp,
                                        color = TextMuted.copy(alpha = 0.7f)
                                    )
                                } else {
                                    enemyShs.forEach { sh ->
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = RedAccent.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, RedAccent.copy(alpha = 0.65f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onQueueRaid(sh.safehouseCode) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "#${sh.safehouseCode} · ${sh.subLocality}",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 11.sp,
                                                    color = RedAccent,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "RAID",
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RedAccent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Sub-Tab Body
                    when (activeSubTab) {
                        ReportSubTab.AGENTS -> AgentsSubTabContent(
                            node = node,
                            nodeMap = nodeMap,
                            isFriendly = !isHostile,
                            isFriendlyBorder = isFriendlyBorder,
                            agents = stationedAgents,
                            teams = stationedTeams,
                            enemySafehouses = enemyShs,
                            pendingAgentTasks = pendingAgentTasks,
                            pendingAgentMoves = pendingAgentMoves,
                            pendingTeamMoves = pendingTeamMoves,
                            onSetAgentTask = onSetAgentTask,
                            onQueueAgentMove = onQueueAgentMove,
                            onQueueTeamMove = onQueueTeamMove,
                            onQueueRaid = onQueueRaid,
                            onQueueCovertAction = onQueueCovertAction
                        )
                        ReportSubTab.DRONES -> DronesSubTabContent(
                            node = node,
                            gameState = gameState,
                            nodeMap = nodeMap,
                            drones = stationedDrones,
                            expandedDroneId = expandedDroneId,
                            onExpandDrone = { expandedDroneId = it },
                            selectedMode = selectedDroneMode,
                            onSelectMode = {
                                selectedDroneMode = it
                                selectedDroneTarget = null
                            },
                            selectedTargetCity = selectedDroneTarget,
                            onSelectTargetCity = { selectedDroneTarget = it },
                            pendingDroneOps = pendingDroneOps,
                            pendingDroneMoves = pendingDroneMoves
                        )
                        ReportSubTab.RESOURCES -> ResourcesSubTabContent(
                            isDroneBase = isDroneBase,
                            installedTech = installedTech,
                            pendingSafehouse = node.id in pendingSafehouseBuilds,
                            pendingTechTypes = pendingTechTypes,
                            options = buildOptions,
                            selectedOptionId = selectedBuildOptionId,
                            onSelectOption = { selectedBuildOptionId = it }
                        )
                    }

                    // Connected Cities Footer
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Connected cities",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            node.connections.forEach { connId ->
                                val connNode = nodeMap[connId] ?: return@forEach
                                Surface(
                                    modifier = Modifier.clickable { onSelectConnectedCity(connId) },
                                    shape = RoundedCornerShape(4.dp),
                                    color = BgSurface,
                                    border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = CyanAccent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = cleanCityTitle(connNode.name),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            color = CyanAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pinned Bottom Confirm CTA (stays visible while list scrolls!)
                if (activeSubTab == ReportSubTab.DRONES && stationedDrones.any { it.id == expandedDroneId }) {
                    val drone = stationedDrones.first { it.id == expandedDroneId }
                    val droneName = if (drone.id == 1) "Alpha" else if (drone.id == 2) "Theta" else "#${drone.id}"
                    val opCostLabel = when (selectedDroneMode) {
                        "ATTACK" -> "$50K"
                        "MOVE" -> "No cost"
                        else -> "$20K"
                    }
                    val chosenTarget = selectedDroneTarget
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = BgSurface,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Button(
                            onClick = {
                                if (chosenTarget != null) {
                                    if (selectedDroneMode == "MOVE") {
                                        onQueueDroneMove(drone.id, chosenTarget)
                                    } else {
                                        onQueueDroneOp(drone.id, selectedDroneMode, chosenTarget)
                                    }
                                }
                            },
                            enabled = chosenTarget != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .height(46.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanAccent,
                                contentColor = BgPrimary,
                                disabledContainerColor = BgCard,
                                disabledContentColor = TextMuted
                            )
                        ) {
                            val btnText = if (chosenTarget == null) {
                                "Select a target"
                            } else {
                                val targetName = cleanCityTitle(nodeMap[chosenTarget]?.name ?: chosenTarget)
                                when (selectedDroneMode) {
                                    "MOVE" -> "Move $droneName to $targetName"
                                    "ATTACK" -> "$droneName to Attack $targetName - $opCostLabel"
                                    else -> "$droneName to Recon $targetName - $opCostLabel"
                                }
                            }
                            Text(text = btnText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                } else if (activeSubTab == ReportSubTab.RESOURCES && buildOptions.isNotEmpty()) {
                    val activeOpt = buildOptions.firstOrNull { it.id == selectedBuildOptionId } ?: buildOptions.first()
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = BgSurface,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Button(
                            onClick = {
                                when (activeOpt.id) {
                                    "SAFEHOUSE" -> onQueueSafehouse()
                                    "DRONE_BASE" -> onQueueDroneBase()
                                    else -> onQueueTech(activeOpt.id)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .height(46.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
                        ) {
                            Text(
                                text = "Build ${activeOpt.label.lowercase()} · ${activeOpt.costLabel}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubTabHeader(
    label: String,
    count: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable { onClick() }
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) CyanAccent else TextMuted
            )
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        color = if (selected) CyanAccent else Color.Transparent,
                        shape = androidx.compose.foundation.shape.CircleShape
                    )
                    .then(
                        if (!selected) {
                            Modifier.border(
                                width = 1.dp,
                                color = BorderSubtle,
                                shape = androidx.compose.foundation.shape.CircleShape
                            )
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$count",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) BgPrimary else TextMuted,
                    style = androidx.compose.ui.text.TextStyle(
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
                    )
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(if (selected) CyanAccent else Color.Transparent)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgentsSubTabContent(
    node: ScenarioNode,
    nodeMap: Map<String, ScenarioNode>,
    isFriendly: Boolean,
    isFriendlyBorder: Boolean,
    agents: List<Agent>,
    teams: List<TacticalTeam>,
    enemySafehouses: List<com.spygame.compose.engine.Safehouse>,
    pendingAgentTasks: Map<Int, String>,
    pendingAgentMoves: Map<Int, String>,
    pendingTeamMoves: Map<Int, String>,
    onSetAgentTask: (Int, String) -> Unit,
    onQueueAgentMove: (Int, String) -> Unit,
    onQueueTeamMove: (Int, String) -> Unit,
    onQueueRaid: (String) -> Unit,
    onQueueCovertAction: (String, String) -> Unit
) {
    var expandedAgentId by remember(node.id) { mutableIntStateOf(agents.firstOrNull()?.id ?: -1) }
    var expandedTeamId by remember(node.id) { mutableIntStateOf(-1) }

    if (agents.isEmpty() && teams.isEmpty()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = BgCard,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Text(
                text = "No Agents or Combat Teams currently stationed in ${cleanCityTitle(node.name)}.",
                fontSize = 12.sp,
                color = TextMuted,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    val tasks = listOf(
        "FIND_SUSPECT" to "Gather intelligence",
        "UNCOVER_SAFEHOUSE" to "Uncover safehouse"
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        agents.forEach { ag ->
            val isExpanded = expandedAgentId == ag.id
            val activeTask = pendingAgentTasks[ag.id] ?: ag.activeTask
            val queuedDest = pendingAgentMoves[ag.id]

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = BgCard,
                border = BorderStroke(1.dp, if (isExpanded) CyanAccent.copy(alpha = 0.6f) else BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedAgentId = if (isExpanded) -1 else ag.id },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BgSurface,
                                border = BorderStroke(1.dp, BorderSubtle),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Agent: ${ag.codename}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Field intel force",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = queuedDest?.let { "${ag.codename} to Move ${cleanCityTitle(nodeMap[it]?.name ?: it)}" }
                                ?: tasks.firstOrNull { it.first == activeTask }?.second
                                ?: activeTask,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = CyanAccent,
                            textAlign = androidx.compose.ui.text.style.TextAlign.End,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    if (isExpanded) {
                        Text("Task", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tasks.forEach { (taskCode, taskLabel) ->
                                val selected = activeTask == taskCode
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSetAgentTask(ag.id, taskCode) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selected) CyanAccent.copy(alpha = 0.12f) else BgSurface,
                                    border = BorderStroke(1.dp, if (selected) CyanAccent else BorderSubtle)
                                ) {
                                    Text(
                                        text = taskLabel,
                                        fontSize = 12.sp,
                                        color = if (selected) CyanAccent else TextPrimary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }

                        Text("Move to connecting center", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            node.connections.forEach { connId ->
                                val conn = nodeMap[connId] ?: return@forEach
                                val selected = queuedDest == connId
                                Surface(
                                    modifier = Modifier.clickable { onQueueAgentMove(ag.id, connId) },
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (selected) CyanAccent.copy(alpha = 0.15f) else BgSurface,
                                    border = BorderStroke(1.dp, if (selected) CyanAccent else BorderSubtle)
                                ) {
                                    Text(
                                        text = "→ ${cleanCityTitle(conn.name)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = if (selected) CyanAccent else TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        teams.forEach { team ->
            val isExpanded = expandedTeamId == team.id
            val queuedDest = pendingTeamMoves[team.id]
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = BgCard,
                border = BorderStroke(1.dp, if (isExpanded) RedAccent.copy(alpha = 0.6f) else BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedTeamId = if (isExpanded) -1 else team.id },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BgSurface,
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.4f)),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Security, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = team.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Combat force",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                        }

                        Text(
                            text = queuedDest?.let { "${team.name} to Move ${cleanCityTitle(nodeMap[it]?.name ?: it)}" } ?: "Combat ready",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = GreenAccent
                        )
                    }

                    if (isExpanded) {
                        val teamCovertOps = buildList {
                            if (enemySafehouses.isNotEmpty()) {
                                add(Triple("RAID_${enemySafehouses.first().safehouseCode}", "Launch combat raid", "Free"))
                            }
                            if (isFriendly) {
                                add(Triple("TRANSIT_CHECKPOINT", "Transit checkpoint", "$80K"))
                                add(Triple("CITY_GRID_LOCKDOWN", "City grid lockdown", "$100K"))
                            }
                            if (isFriendlyBorder) {
                                add(Triple("STOP_INFILTRATION", "Stop infiltration", "$35K"))
                                add(Triple("STOP_EXFILTRATION", "Stop exfiltration", "$40K"))
                            }
                        }
                        if (teamCovertOps.isNotEmpty()) {
                            Text("Combat directives", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                teamCovertOps.forEach { (opCode, opLabel, opCost) ->
                                    val isRaid = opCode.startsWith("RAID_")
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (isRaid) onQueueRaid(opCode.removePrefix("RAID_"))
                                                else onQueueCovertAction(opCode, node.id)
                                            },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isRaid) RedAccent.copy(alpha = 0.14f) else BgSurface,
                                        border = BorderStroke(1.dp, if (isRaid) RedAccent else BorderSubtle)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = opLabel,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isRaid) RedAccent else TextPrimary
                                            )
                                            Text(
                                                text = opCost,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = if (isRaid) RedAccent else AmberAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Text("Move to connecting center", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            node.connections.forEach { connId ->
                                val conn = nodeMap[connId] ?: return@forEach
                                val selected = queuedDest == connId
                                Surface(
                                    modifier = Modifier.clickable { onQueueTeamMove(team.id, connId) },
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (selected) RedAccent.copy(alpha = 0.15f) else BgSurface,
                                    border = BorderStroke(1.dp, if (selected) RedAccent else BorderSubtle)
                                ) {
                                    Text(
                                        text = "→ ${cleanCityTitle(conn.name)}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        color = if (selected) RedAccent else TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DronesSubTabContent(
    node: ScenarioNode,
    gameState: GameState,
    nodeMap: Map<String, ScenarioNode>,
    drones: List<Drone>,
    expandedDroneId: Int,
    onExpandDrone: (Int) -> Unit,
    selectedMode: String,
    onSelectMode: (String) -> Unit,
    selectedTargetCity: String?,
    onSelectTargetCity: (String) -> Unit,
    pendingDroneOps: Map<Int, Pair<String, String>>,
    pendingDroneMoves: Map<Int, String>
) {

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Drone Base Status Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = BgCard,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Drone base", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text("Operational", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = GreenAccent)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Squadron", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                    Text(
                        text = "${drones.size} / 2 ${if (drones.size >= 2) "full" else "ready"}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (drones.size >= 2) RedAccent else GreenAccent
                    )
                }
            }
        }

        drones.forEach { drone ->
            val isExpanded = expandedDroneId == drone.id
            val droneName = if (drone.id == 1) "Alpha" else if (drone.id == 2) "Theta" else "#${drone.id}"
            val opCostLabel = when (selectedMode) {
                "ATTACK" -> "$50K"
                "MOVE" -> "No cost"
                else -> "$20K"
            }
            val queuedOp = pendingDroneOps[drone.id]
            val queuedMove = pendingDroneMoves[drone.id]
            val targetOptions = remember(node.id, drone.maxHops, selectedMode, gameState.droneBases) {
                if (selectedMode == "MOVE") {
                    gameState.droneBases.filter { it != node.id }
                } else {
                    bfsReachableCities(node.id, drone.maxHops, nodeMap)
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = BgCard,
                border = BorderStroke(1.dp, if (isExpanded) CyanAccent.copy(alpha = 0.6f) else BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onExpandDrone(if (isExpanded) -1 else drone.id) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Drone: $droneName",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Range · ${drone.maxHops} hop${if (drone.maxHops > 1) "s" else ""}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                        Text(
                            text = queuedMove?.let { "MOVE → ${cleanCityTitle(nodeMap[it]?.name ?: it)}" }
                                ?: queuedOp?.let { "${it.first} → ${cleanCityTitle(nodeMap[it.second]?.name ?: it.second)}" }
                                ?: "Ready",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = GreenAccent
                        )
                    }

                    if (isExpanded) {
                        Text("1 Choose action", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val actions = listOf(
                                Triple("RECON", "Recon", "$20K") to Icons.Default.Radar,
                                Triple("ATTACK", "Attack", "$50K") to Icons.Default.GpsFixed,
                                Triple("MOVE", "Move", "No cost") to Icons.Default.SwapHoriz
                            )
                            actions.forEach { (actionTriple, actionIcon) ->
                                val (modeKey, modeLabel, costText) = actionTriple
                                val selected = selectedMode == modeKey
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectMode(modeKey) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selected) CyanAccent.copy(alpha = 0.12f) else BgSurface,
                                    border = BorderStroke(1.dp, if (selected) CyanAccent else BorderSubtle)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = actionIcon,
                                            contentDescription = modeLabel,
                                            tint = if (selected) CyanAccent else TextPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = modeLabel,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) CyanAccent else TextPrimary
                                        )
                                        Text(
                                            text = costText,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 10.sp,
                                            color = if (modeKey == "MOVE") TextMuted else AmberAccent
                                        )
                                    }
                                }
                            }
                        }

                        Text("2 Choose target", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                        Text(
                            text = if (selectedMode == "MOVE") {
                                "Operational drone bases"
                            } else {
                                "Connected cities within ${drone.maxHops} hop${if (drone.maxHops > 1) "s" else ""}"
                            },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = TextMuted
                        )

                        if (targetOptions.isEmpty()) {
                            Text(
                                text = "No other drone bases available.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                targetOptions.forEach { targetId ->
                                    val targetNode = nodeMap[targetId] ?: return@forEach
                                    val selected = selectedTargetCity == targetId
                                    val isTargetHostile = targetNode.territory == "HOSTILE_TERRITORY"
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectTargetCity(targetId) },
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selected) CyanAccent.copy(alpha = 0.12f) else BgSurface,
                                        border = BorderStroke(1.dp, if (selected) CyanAccent else BorderSubtle)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = cleanCityTitle(targetNode.name),
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (selected) CyanAccent else TextPrimary
                                                )
                                                if (targetId == node.id) {
                                                    Text("(base city)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TextMuted)
                                                } else if (isTargetHostile && selectedMode != "MOVE") {
                                                    Text("10% risk", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = AmberAccent)
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = if (selectedMode == "MOVE") BgCard else AmberAccent.copy(alpha = 0.12f),
                                                border = BorderStroke(1.dp, if (selectedMode == "MOVE") BorderSubtle else AmberAccent.copy(alpha = 0.6f))
                                            ) {
                                                Text(
                                                    text = opCostLabel,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp,
                                                    color = if (selectedMode == "MOVE") TextMuted else AmberAccent,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourcesSubTabContent(
    isDroneBase: Boolean,
    installedTech: List<com.spygame.compose.engine.ActiveResource>,
    pendingSafehouse: Boolean,
    pendingTechTypes: List<String>,
    options: List<BuildOption>,
    selectedOptionId: String,
    onSelectOption: (String) -> Unit
) {

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Installed here card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = BgCard,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Installed here", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                if (!isDroneBase && installedTech.isEmpty() && !pendingSafehouse && pendingTechTypes.isEmpty()) {
                    Text("No surveillance resources deployed yet.", fontSize = 12.sp, color = TextMuted)
                } else {
                    if (isDroneBase) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.FlightTakeoff, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Drone base", fontSize = 13.sp, color = TextPrimary)
                            }
                            Text("Operational", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = GreenAccent)
                        }
                    }
                    installedTech.forEach { res ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Sensors, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(formatResourceName(res.type), fontSize = 13.sp, color = TextPrimary)
                            }
                            Text("${res.cooldownRemaining}t left", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = CyanAccent)
                        }
                    }
                    pendingTechTypes.forEach { pendingType ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Sensors, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(formatResourceName(pendingType), fontSize = 13.sp, color = TextPrimary)
                            }
                            Text("Queued", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = AmberAccent)
                        }
                    }
                }
            }
        }

        // Build card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = BgCard,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Build", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text("Choose a resource", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)

                options.forEach { opt ->
                    val selected = selectedOptionId == opt.id && !opt.alreadyBuilt
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !opt.alreadyBuilt) { onSelectOption(opt.id) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (selected) CyanAccent.copy(alpha = 0.12f) else BgSurface,
                        border = BorderStroke(1.dp, if (selected) CyanAccent else BorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = opt.label,
                                fontSize = 13.sp,
                                color = if (opt.alreadyBuilt) TextMuted else if (selected) CyanAccent else TextPrimary
                            )
                            if (opt.alreadyBuilt) {
                                Text(
                                    text = if (isDroneBase && opt.id == "DRONE_BASE") "Built" else "Home only",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = if (isDroneBase && opt.id == "DRONE_BASE") GreenAccent else TextMuted
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = AmberAccent.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, AmberAccent.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = opt.costLabel,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = AmberAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun bfsReachableCities(
    start: String,
    maxHops: Int,
    nodeMap: Map<String, ScenarioNode>
): List<String> {
    val visited = linkedSetOf(start)
    val queue = ArrayDeque<Pair<String, Int>>()
    queue.add(start to 0)
    while (queue.isNotEmpty()) {
        val (cur, d) = queue.removeFirst()
        if (d >= maxHops) continue
        nodeMap[cur]?.connections?.forEach { next ->
            if (visited.add(next)) {
                queue.add(next to d + 1)
            }
        }
    }
    return visited.toList()
}

private fun formatResourceName(type: String): String = when (type) {
    "CCTV" -> "CCTV"
    "WIRE_TAP" -> "Wire tap"
    "PHONE_TAP" -> "Phone tap"
    "SATELLITE" -> "Satellite"
    "FINANCE_MONITOR" -> "Finance monitor"
    "BIOMETRIC_SCAN" -> "Biometric scan"
    "BORDER_GUARD" -> "Border guard"
    "SIGNAL_JAMMER" -> "Signal jammer"
    "TRANSIT_CHECKPOINT" -> "Transit checkpoint"
    else -> type.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
}

private fun cleanCityTitle(rawName: String): String {
    val suffixes = setOf(
        "outpost", "centre", "center", "station", "sector", "corridor", "post",
        "hub", "port", "node", "hq", "district", "capital", "frontier", "enclave",
        "base", "terminal", "zone", "city", "harbor", "harbour"
    )
    val words = rawName.trim().split(Regex("\\s+")).toMutableList()
    while (words.size > 1 && words.last().lowercase() in suffixes) {
        words.removeAt(words.lastIndex)
    }
    return words.joinToString(" ")
}
