package com.spygame.compose.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Coordinates(
    val x: Double = 0.0,
    val y: Double = 0.0,
    val lat: Double = 0.0,
    val lng: Double = 0.0
)

@Serializable
data class ScenarioNode(
    val id: String,
    val name: String,
    val territory: String,
    val coordinates: Coordinates = Coordinates(),
    val connections: List<String> = emptyList(),
    val availableFinance: List<String> = emptyList(),
    val availableLogistics: List<String> = emptyList(),
    val places: List<String> = emptyList(),
    val defenses: String? = null,
    val counterEspionage: String? = null
)

@Serializable
data class ScenarioConfigJson(
    val scenarioId: String,
    val attackingCountry: String = "",
    val defendingCountry: String = "",
    val title: String,
    val briefing: String = "",
    val attackerBriefing: String = "",
    val targetCity: String = "",
    val targetVip: String = "",
    val attackForm: String = "",
    val maxTurns: Int = 25,
    val startingBudget: Long = 5_000_000L,
    val mapBackground: String = "satellite",
    val nodes: List<ScenarioNode> = emptyList()
)
