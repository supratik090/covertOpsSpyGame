package com.spygame.compose.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scenarios")
data class ScenarioEntity(
    @PrimaryKey val scenarioId: String,
    val title: String,
    val attackingCountry: String,
    val defendingCountry: String,
    val briefing: String,
    val attackerBriefing: String,
    val targetCity: String,
    val targetVip: String,
    val attackForm: String,
    val maxTurns: Int,
    val startingBudget: Long,
    val mapBackground: String,
    val nodesJson: String,
    val rawConfigJson: String
)

@Entity(tableName = "game_sessions")
data class GameSessionEntity(
    @PrimaryKey val sessionId: String,
    val operatorId: String = "",
    val scenarioId: String,
    val scenarioTitle: String,
    val playerRole: String, // "DEFENDER" or "ATTACKER"
    val currentTurn: Int,
    val maxTurns: Int,
    val budget: Long,
    val status: String, // "ACTIVE", "VICTORY", "DEFEAT", "ABANDONED"
    val stateJson: String, // Serialized full turn/unit/safehouse/suspect state
    val updatedAtEpochMs: Long
)

@Entity(tableName = "clues")
data class ClueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val turnDiscovered: Int,
    val cityId: String,
    val suspectId: String?,
    val description: String,
    val assessment: String // "PENDING", "ACCEPT", "REJECT"
)

@Entity(tableName = "player_scores")
data class PlayerScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val scenarioId: String,
    val points: Int,
    val outcome: String,
    val turnsUsed: Int,
    val recordedAtEpochMs: Long
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val operatorId: String,
    val passphrase: String,
    val securityQuestion: String,
    val securityAnswer: String,
    val score: Int = 0,
    val pendingScoreDelta: Int = 0,
    val globalRank: Int? = null,
    val syncedToFirebase: Boolean = false,
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)
