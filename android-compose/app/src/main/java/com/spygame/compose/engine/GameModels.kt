package com.spygame.compose.engine

import kotlinx.serialization.Serializable

@Serializable
data class Agent(
    val id: Int,
    val name: String,
    val codename: String,
    val currentCity: String? = null,
    val activeTask: String = "FIND_SUSPECT",
    val skills: Map<String, Int> = mapOf("humint" to 80, "sigint" to 85, "infiltration" to 70),
    val cooldownRemaining: Int = 0
)

@Serializable
data class TacticalTeam(
    val id: Int,
    val name: String,
    val operatingCountry: String, // "HOME_TERRITORY" | "HOSTILE_TERRITORY"
    val currentCity: String? = null,
    val skills: Map<String, Int> = mapOf("combat" to 80, "stealth" to 80, "mobility" to 80),
    val cooldownRemaining: Int = 0
)

@Serializable
data class Safehouse(
    val cityNode: String,
    val ownerFaction: String, // "DEFENDER" | "HOSTILE"
    val origin: String = "DEPLOYED", // "DEFAULT" | "PURCHASED" | "DEPLOYED"
    val uncovered: Boolean = false,
    val safehouseCode: String = "",
    val subLocality: String = "",
    val attackerName: String? = null,
    val secure: Boolean = false
)

@Serializable
data class Drone(
    val id: Int,
    val currentCity: String,
    val status: String = "ACTIVE", // "ACTIVE" | "DAMAGED" | "SERVICING" | "SHOT_DOWN" | "RESERVE"
    val cooldown: Int = 0,
    val type: String = if (id == 2) "2-HOP" else "1-HOP",
    val maxHops: Int = if (id == 2) 2 else 1,
    val assignedActionType: String? = null, // "RECON" | "ATTACK"
    val assignedTargetCity: String? = null,
    val serviceCooldown: Int = 0
)

@Serializable
data class AIAttacker(
    val name: String,
    val state: String = "Initial decoy",
    val currentLocation: String,
    val eliminated: Boolean = false,
    val budget: Int = 300_000,
    val requestedFinanceCity: String? = null,
    val financeCollectionTurnsRemaining: Int = -1,
    val financeCollected: Boolean = false,
    val requestedLogisticsCity: String? = null,
    val logisticsCollectionTurnsRemaining: Int = -1,
    val logisticsCollected: Boolean = false,
    val handoverCity: String? = null,
    val handoverTurnsRemaining: Int = -1,
    val handoverCompleted: Boolean = false,
    val permissionToCrossBorderRequested: Boolean = false,
    val permissionToCrossBorderApproved: Boolean = false,
    val permissionToEngageRequested: Boolean = false,
    val permissionToEngageApproved: Boolean = false,
    val healingTurnsRemaining: Int = 0
)

@Serializable
data class Clue(
    val turnDiscovered: Int,
    val turnOccurred: Int? = null,
    val source: String,
    val clueText: String,
    val assessment: String = "UNASSESSED", // "UNASSESSED" | "ACCEPT" | "REJECT" | "DOUBT"
    val cityName: String = "",
    val discoveredByAgent: String = "",
    val attackerName: String? = null
)

@Serializable
data class ActiveResource(
    val type: String, // "CCTV" | "SATELLITE" | "WIRE_TAP" | "PHONE_TAP" | "FINANCE_MONITOR" | "BIOMETRIC_SCAN" | "BORDER_GUARD" | "SIGNAL_JAMMER" | "TRANSIT_CHECKPOINT"
    val cityNode: String,
    val cooldownRemaining: Int = 10
)

@Serializable
data class ActiveDecoy(
    val type: String,
    val cityNode: String,
    val turnsRemaining: Int = 10
)

@Serializable
data class AttackerHistory(
    val name: String,
    val location: String,
    val state: String,
    val eliminated: Boolean
)

@Serializable
data class PlanStep(
    val turn: Int,
    val phase: String = "",
    val suspectLocation: String = "",
    val attackerHistories: List<AttackerHistory> = emptyList()
)

@Serializable
data class TickerEvent(
    val id: String,
    val turn: Int,
    val severity: String, // "CRITICAL", "WARNING", "INTEL", "FRIENDLY"
    val message: String,
    val cityId: String? = null
)

@Serializable
data class GameState(
    val scenarioId: String,
    val playerRole: String = "DEFENDER",
    val status: String = "ACTIVE", // "ACTIVE" | "SUCCESS" | "PARTIAL_DEFENDER_VICTORY" | "COMPROMISED"
    val currentTurn: Int = 1,
    val maxTurns: Int = 25,
    val budget: Long = 5_000_000L,
    val attackerBudget: Long = 5_000_000L,
    val suspectEscapedBefore: Boolean = false,
    val heatPercentage: Int = 15,
    val cobraAlertLevel: String = "COBRA_5_LOW",
    val aiAttackers: List<AIAttacker> = emptyList(),
    val primaryPlan: List<PlanStep> = emptyList(),
    val agents: List<Agent> = emptyList(),
    val tacticalTeams: List<TacticalTeam> = emptyList(),
    val safehouses: List<Safehouse> = emptyList(),
    val espionageResources: List<ActiveResource> = emptyList(),
    val discoveredClues: List<Clue> = emptyList(),
    val uncoveredFinanceCities: List<String> = emptyList(),
    val uncoveredLogisticsCities: List<String> = emptyList(),
    val droneBases: List<String> = emptyList(),
    val drones: List<Drone> = emptyList(),
    val droneBaseCooldowns: Map<String, Int> = emptyMap(),
    val maintenanceDroneBase: String? = null,
    val nextTurnMaintenanceDroneBase: String? = null,
    val activeDroneDefenseCity: String? = null,
    val hostilePatrolCities: List<String> = emptyList(),
    val surprisePatrolCities: List<String> = emptyList(),
    val cityHeat: Map<String, Int> = emptyMap(),
    val sweepCooldownCities: Map<String, Int> = emptyMap(),
    val activeDecoys: List<ActiveDecoy> = emptyList(),
    val secureSafehouseTurns: Map<String, Int> = emptyMap(),
    val lastTurnTickerEvents: List<TickerEvent> = emptyList()
)

data class CovertActionCommand(
    val actionType: String,
    val targetCity: String,
    val targetSafehouseCode: String = ""
)

data class TechDeploymentCommand(
    val type: String,
    val cityNode: String
)

data class DroneOperationCommand(
    val droneId: Int,
    val actionType: String, // "RECON" | "ATTACK"
    val targetCity: String
)

data class DronePurchaseCommand(
    val cityNode: String,
    val type: String // "1-HOP" | "2-HOP"
)

data class EndTurnCommand(
    val covertActions: List<CovertActionCommand> = emptyList(),
    val agentRelocations: Map<Int, String> = emptyMap(),
    val teamRelocations: Map<Int, String> = emptyMap(),
    val agentTasks: Map<Int, String> = emptyMap(),
    val safehouseBuilds: List<String> = emptyList(),
    val techDeployments: List<TechDeploymentCommand> = emptyList(),
    val droneBasesToBuild: List<String> = emptyList(),
    val droneDeployments: Map<Int, String> = emptyMap(),
    val droneOperations: List<DroneOperationCommand> = emptyList(),
    val dronesToBuy: List<DronePurchaseCommand> = emptyList(),
    val servicedDroneIds: List<Int> = emptyList(),
    val clueAssessments: Map<Int, String> = emptyMap()
)

data class TurnAnimEvent(
    val kind: String, // "DRONE_OP", "UNIT_MOVE", "BUILD_SAFEHOUSE", "EXPOSE_SAFEHOUSE", "COMBAT", "LOSS", "ENEMY_LOSS"
    val fromCity: String? = null,
    val toCity: String,
    val outcome: String = "", // e.g. "RECON_SUCCESS", "ATTACK_SUCCESS", "SHOT_DOWN", "DAMAGED", "COMBAT_VICTORY", "COMBAT_PARTIAL", "SAFEHOUSE_RAIDED", "RAID_EMPTY", "AGENT_MOVE", "TEAM_MOVE"
    val label: String = ""
)

data class ReportItem(
    val sectionTitle: String,
    val message: String,
    val detail: String = ""
)

data class EndTurnReportData(
    val resolvedTurn: Int,
    val strikeEvents: List<ReportItem> = emptyList(),
    val combatOps: List<ReportItem> = emptyList(),
    val sweepAlerts: List<ReportItem> = emptyList(),
    val droneDefenseAlerts: List<ReportItem> = emptyList(),
    val droneInterdictionAlerts: List<ReportItem> = emptyList(),
    val droneMaintenanceAlerts: List<ReportItem> = emptyList(),
    val droneServicedAlerts: List<ReportItem> = emptyList(),
    val sweepLosses: List<ReportItem> = emptyList(),
    val lostAgents: List<ReportItem> = emptyList(),
    val lostTeams: List<ReportItem> = emptyList(),
    val newExposedHostileSH: List<ReportItem> = emptyList(),
    val lostSafehouses: List<ReportItem> = emptyList(),
    val hotspotDiscoveries: List<ReportItem> = emptyList(),
    val newSafehouses: List<ReportItem> = emptyList(),
    val newTech: List<ReportItem> = emptyList(),
    val surveillanceAlerts: List<ReportItem> = emptyList(),
    val permissionAlerts: List<ReportItem> = emptyList(),
    val handoverAlerts: List<ReportItem> = emptyList()
) {
    val hasContent: Boolean
        get() = listOf(
            strikeEvents, combatOps, sweepAlerts, droneDefenseAlerts, droneInterdictionAlerts,
            droneMaintenanceAlerts, droneServicedAlerts, sweepLosses, lostAgents, lostTeams,
            newExposedHostileSH, lostSafehouses, hotspotDiscoveries, newSafehouses, newTech,
            surveillanceAlerts, permissionAlerts, handoverAlerts
        ).any { it.isNotEmpty() }
}

data class ScoreBreakdown(
    val totalScore: Int,
    val turnScore: Int,
    val personnelScore: Int,
    val budgetScore: Int,
    val victoryQualityScore: Int,
    val turnsUsed: Int,
    val maxTurns: Int,
    val agentsLost: Int,
    val budgetRemaining: Long,
    val outcome: String
)

data class EndTurnResult(
    val updatedState: GameState,
    val animEvents: List<TurnAnimEvent>,
    val report: EndTurnReportData? = null,
    val scoreAwarded: Int? = null
)

data class TacticalHint(
    val category: String,
    val title: String,
    val body: String,
    val priority: Int
)
