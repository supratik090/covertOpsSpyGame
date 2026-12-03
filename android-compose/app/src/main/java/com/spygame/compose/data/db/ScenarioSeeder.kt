package com.spygame.compose.data.db

import android.content.Context
import com.spygame.compose.data.model.ScenarioConfigJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object ScenarioSeeder {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun seedIfEmpty(context: Context, db: ShadowProtocolDatabase) = withContext(Dispatchers.IO) {
        val dao = db.scenarioDao()
        if (dao.count() > 0) return@withContext

        val files = context.assets.list("scenarios").orEmpty().filter { it.endsWith(".json") }
        val entities = files.mapNotNull { fileName ->
            runCatching {
                val raw = context.assets.open("scenarios/$fileName").bufferedReader().use { it.readText() }
                val parsed = json.decodeFromString<ScenarioConfigJson>(raw)
                ScenarioEntity(
                    scenarioId = parsed.scenarioId,
                    title = parsed.title.replace(Regex("\\s+"), " ").trim(),
                    attackingCountry = parsed.attackingCountry,
                    defendingCountry = parsed.defendingCountry,
                    briefing = parsed.briefing,
                    attackerBriefing = parsed.attackerBriefing,
                    targetCity = parsed.targetCity,
                    targetVip = parsed.targetVip,
                    attackForm = parsed.attackForm,
                    maxTurns = parsed.maxTurns,
                    startingBudget = parsed.startingBudget,
                    mapBackground = parsed.mapBackground,
                    nodesJson = json.encodeToString(parsed.nodes),
                    rawConfigJson = raw
                )
            }.getOrNull()
        }
        if (entities.isNotEmpty()) {
            dao.insertAll(entities)
        }
    }
}
