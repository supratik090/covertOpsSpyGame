package com.spygame.compose.engine

import com.spygame.compose.data.model.ScenarioConfigJson
import com.spygame.compose.data.model.ScenarioNode
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object GameEngine {

    private val DEFAULT_ATTACKERS = listOf("Tariq Mahmood", "Zubair Khan", "Faisal Shah")
    private val AGENT_CODENAMES = listOf("PSHYCO", "CIRCUS", "SPECTRE", "CIPHER", "VIPER", "FALCON")
    private val TEAM_NAMES = listOf("Vanguard Unit", "Ghost Patrol", "Apex Strike", "Shadow Squad")

    private val TECH_COSTS = mapOf(
        "CCTV" to 30_000L,
        "WIRE_TAP" to 20_000L,
        "PHONE_TAP" to 20_000L,
        "SATELLITE" to 50_000L,
        "FINANCE_MONITOR" to 50_000L,
        "BIOMETRIC_SCAN" to 35_000L,
        "BORDER_GUARD" to 40_000L,
        "SIGNAL_JAMMER" to 25_000L
    )

    fun createInitialState(config: ScenarioConfigJson): GameState {
        val hostileNodes = config.nodes.filter { it.territory == "HOSTILE_TERRITORY" }
        val homeNodes = config.nodes.filter { it.territory == "HOME_TERRITORY" }
        val fallbackHome = homeNodes.firstOrNull()?.id ?: config.nodes.firstOrNull()?.id ?: "home"
        val targetNode = homeNodes.firstOrNull { it.id == config.targetCity }?.id ?: fallbackHome

        val attackers = DEFAULT_ATTACKERS.mapIndexed { idx, name ->
            val startLoc = if (hostileNodes.isNotEmpty()) hostileNodes[idx % hostileNodes.size].id else fallbackHome
            AIAttacker(
                name = name,
                state = "Initial decoy",
                currentLocation = startLoc,
                budget = 300_000
            )
        }

        // Initial hostile safehouses for attackers
        val hostileSafehouses = attackers.mapIndexed { idx, att ->
            val node = config.nodes.firstOrNull { it.id == att.currentLocation }
            val locality = node?.places?.firstOrNull() ?: "Sector ${idx + 1}"
            Safehouse(
                cityNode = att.currentLocation,
                ownerFaction = "HOSTILE",
                origin = "DEFAULT",
                uncovered = false,
                safehouseCode = (100 + Random.nextInt(900)).toString(),
                subLocality = locality,
                attackerName = att.name,
                secure = false
            )
        }

        // Initial defender safehouses (target + first 2 home cities)
        val initialHomeCities = (listOf(targetNode) + homeNodes.map { it.id }).distinct().take(3)
        val defenderSafehouses = initialHomeCities.mapIndexed { idx, cityId ->
            val node = config.nodes.firstOrNull { it.id == cityId }
            val locality = node?.places?.firstOrNull() ?: "HQ Sector ${idx + 1}"
            Safehouse(
                cityNode = cityId,
                ownerFaction = "DEFENDER",
                origin = "DEFAULT",
                uncovered = true,
                safehouseCode = (100 + Random.nextInt(900)).toString(),
                subLocality = locality,
                secure = false
            )
        }

        val initialAgents = (0 until 4).map { idx ->
            val city = initialHomeCities[idx % initialHomeCities.size]
            Agent(
                id = idx + 1,
                name = "Agent ${AGENT_CODENAMES[idx]}",
                codename = AGENT_CODENAMES[idx],
                currentCity = city,
                activeTask = if (idx % 2 == 0) "UNCOVER_SAFEHOUSE" else "FIND_SUSPECT",
                skills = mapOf(
                    "humint" to (75 + Random.nextInt(20)),
                    "sigint" to (75 + Random.nextInt(20)),
                    "infiltration" to (65 + Random.nextInt(20))
                )
            )
        }

        val initialTeams = (0 until 3).map { idx ->
            val city = initialHomeCities[idx % initialHomeCities.size]
            TacticalTeam(
                id = idx + 1,
                name = TEAM_NAMES[idx],
                operatingCountry = "HOME_TERRITORY",
                currentCity = city,
                skills = mapOf("combat" to 80, "stealth" to 80, "mobility" to 80)
            )
        }

        val droneBaseCity = homeNodes.firstOrNull { it.id != targetNode }?.id ?: fallbackHome
        val initialDrones = listOf(
            Drone(id = 1, currentCity = droneBaseCity, status = "ACTIVE", type = "1-HOP", maxHops = 1),
            Drone(id = 2, currentCity = droneBaseCity, status = "ACTIVE", type = "2-HOP", maxHops = 2)
        )

        return GameState(
            scenarioId = config.scenarioId,
            playerRole = "DEFENDER",
            status = "ACTIVE",
            currentTurn = 1,
            maxTurns = config.maxTurns,
            budget = config.startingBudget,
            attackerBudget = config.startingBudget,
            aiAttackers = attackers,
            agents = initialAgents,
            tacticalTeams = initialTeams,
            safehouses = hostileSafehouses + defenderSafehouses,
            droneBases = listOf(droneBaseCity),
            drones = initialDrones,
            cityHeat = config.nodes.associate { it.id to 0 }
        )
    }

    fun processEndTurn(
        state: GameState,
        config: ScenarioConfigJson,
        cmd: EndTurnCommand
    ): EndTurnResult {
        if (state.status != "ACTIVE") return EndTurnResult(state, emptyList())

        val animEvents = mutableListOf<TurnAnimEvent>()
        val nodeMap = config.nodes.associateBy { it.id }

        var budget = state.budget
        var attackerBudget = state.attackerBudget
        var suspectEscapedBefore = state.suspectEscapedBefore
        val attackers = state.aiAttackers.toMutableList()
        val agents = state.agents.toMutableList()
        val teams = state.tacticalTeams.toMutableList()
        val safehouses = state.safehouses.toMutableList()
        val resources = state.espionageResources.toMutableList()
        val clues = state.discoveredClues.toMutableList()
        val uncoveredFinance = state.uncoveredFinanceCities.toMutableSet()
        val uncoveredLogistics = state.uncoveredLogisticsCities.toMutableSet()
        val droneBases = state.droneBases.toMutableList()
        val drones = state.drones.toMutableList()
        val droneBaseCooldowns = state.droneBaseCooldowns.toMutableMap()
        val cityHeat = state.cityHeat.toMutableMap()
        val sweepCooldowns = state.sweepCooldownCities.toMutableMap()
        val activeDecoys = state.activeDecoys.toMutableList()
        val secureShTurns = state.secureSafehouseTurns.toMutableMap()
        var maintenanceBase = state.nextTurnMaintenanceDroneBase
        var nextMaintenanceBase: String? = null
        var activeDroneDefenseCity: String? = null
        var status = state.status

        // 1. AI Attacker Turn
        runAiAttackerTurn(
            turn = state.currentTurn,
            maxTurns = state.maxTurns,
            config = config,
            nodeMap = nodeMap,
            attackers = attackers,
            agents = agents,
            teams = teams,
            safehouses = safehouses,
            resources = resources,
            drones = drones,
            droneBases = droneBases,
            droneBaseCooldowns = droneBaseCooldowns,
            hostilePatrols = state.hostilePatrolCities,
            surprisePatrols = state.surprisePatrolCities,
            cityHeat = cityHeat,
            secureShTurns = secureShTurns,
            clues = clues,
            animEvents = animEvents,
            attackerBudgetRef = { attackerBudget },
            setAttackerBudget = { attackerBudget = it },
            onCompromised = { status = "COMPROMISED" },
            onAnyEliminatedCheck = {
                if (attackers.all { it.eliminated }) {
                    status = applyDefenderVictoryStatus(clues)
                }
            }
        )

        // 2. Apply Defender Actions
        // 2a. Safehouse builds
        cmd.safehouseBuilds.forEach { cityId ->
            val node = nodeMap[cityId] ?: return@forEach
            val cost = if (node.territory == "HOSTILE_TERRITORY") 40_000L else 20_000L
            if (budget >= cost) {
                budget -= cost
                val locality = node.places.randomOrNull() ?: "Sector ${safehouses.size + 1}"
                safehouses.add(
                    Safehouse(
                        cityNode = cityId,
                        ownerFaction = "DEFENDER",
                        origin = "PURCHASED",
                        uncovered = true,
                        safehouseCode = (100 + Random.nextInt(900)).toString(),
                        subLocality = locality
                    )
                )
                animEvents.add(TurnAnimEvent("BUILD_SAFEHOUSE", toCity = cityId, label = "SAFEHOUSE BUILT"))
            }
        }

        // 2b. Drone base builds ($200K, HOME_TERRITORY only)
        cmd.droneBasesToBuild.forEach { cityId ->
            val node = nodeMap[cityId]
            if (node?.territory == "HOME_TERRITORY" && !droneBases.contains(cityId) && budget >= 200_000L) {
                budget -= 200_000L
                droneBases.add(cityId)
                animEvents.add(TurnAnimEvent("BUILD_SAFEHOUSE", toCity = cityId, label = "DRONE BASE BUILT"))
            }
        }

        // 2c. Buy drones ($200K 1-HOP, $400K 2-HOP, max 2 active per base)
        cmd.dronesToBuy.forEach { purchase ->
            val cost = if (purchase.type == "2-HOP") 400_000L else 200_000L
            val countAtBase = drones.count { it.currentCity == purchase.cityNode && it.status != "SHOT_DOWN" }
            if (droneBases.contains(purchase.cityNode) && countAtBase < 2 && budget >= cost) {
                budget -= cost
                val nextId = (drones.maxOfOrNull { it.id } ?: 0) + 1
                drones.add(
                    Drone(
                        id = nextId,
                        currentCity = purchase.cityNode,
                        status = "ACTIVE",
                        type = purchase.type,
                        maxHops = if (purchase.type == "2-HOP") 2 else 1
                    )
                )
            }
        }

        // 2d. Drone deployments & operations & servicing
        cmd.droneDeployments.forEach { (droneId, targetBase) ->
            val idx = drones.indexOfFirst { it.id == droneId }
            val countAtBase = drones.count { it.currentCity == targetBase && it.status != "SHOT_DOWN" }
            if (idx >= 0 && droneBases.contains(targetBase) && countAtBase < 2) {
                drones[idx] = drones[idx].copy(
                    currentCity = targetBase,
                    status = if (drones[idx].status == "RESERVE") "ACTIVE" else drones[idx].status,
                    assignedActionType = null,
                    assignedTargetCity = null
                )
            }
        }

        val opMap = cmd.droneOperations.associateBy { it.droneId }
        for (i in drones.indices) {
            val d = drones[i]
            if (d.status == "ACTIVE") {
                val op = opMap[d.id]
                drones[i] = d.copy(
                    assignedActionType = op?.actionType,
                    assignedTargetCity = op?.targetCity
                )
            }
        }

        cmd.servicedDroneIds.forEach { droneId ->
            val idx = drones.indexOfFirst { it.id == droneId && it.status == "DAMAGED" }
            if (idx >= 0 && budget >= 10_000L) {
                budget -= 10_000L
                drones[idx] = drones[idx].copy(status = "SERVICING", serviceCooldown = 2)
            }
        }

        // 2e. Tech deployments
        cmd.techDeployments.forEach { tech ->
            val node = nodeMap[tech.cityNode] ?: return@forEach
            val cost = TECH_COSTS[tech.type] ?: 30_000L
            val homeOnly = tech.type in setOf("BIOMETRIC_SCAN", "FINANCE_MONITOR", "SIGNAL_JAMMER", "BORDER_GUARD")
            if (homeOnly && node.territory != "HOME_TERRITORY") return@forEach
            if (budget >= cost) {
                budget -= cost
                val duration = if (tech.type == "BORDER_GUARD") 5 else 10
                resources.add(ActiveResource(type = tech.type, cityNode = tech.cityNode, cooldownRemaining = duration))
            }
        }

        // 2f. Agent relocations
        cmd.agentRelocations.forEach { (agentId, targetCity) ->
            val idx = agents.indexOfFirst { it.id == agentId }
            if (idx < 0) return@forEach
            val agent = agents[idx]
            val hasDefSafehouse = safehouses.any { it.cityNode == targetCity && it.ownerFaction == "DEFENDER" }
            if (agent.cooldownRemaining == 0 && hasDefSafehouse && agent.currentCity != targetCity) {
                val fromCity = agent.currentCity
                val targetNode = nodeMap[targetCity]
                val oldNode = fromCity?.let { nodeMap[it] }
                val crossTerritory = oldNode != null && targetNode != null && oldNode.territory != targetNode.territory
                if (targetNode?.territory == "HOSTILE_TERRITORY") {
                    cityHeat[targetCity] = (cityHeat[targetCity] ?: 0) + 20
                    if (Random.nextInt(100) < 20) {
                        clues.add(
                            Clue(
                                turnDiscovered = state.currentTurn,
                                source = "AGENT_LOST",
                                clueText = "Agent ${agent.codename} compromised entering $targetCity.",
                                assessment = "ACCEPT",
                                cityName = targetCity
                            )
                        )
                        agents.removeAt(idx)
                        animEvents.add(TurnAnimEvent("LOSS", toCity = targetCity, label = "${agent.codename} LOST"))
                        return@forEach
                    }
                }
                agents[idx] = agent.copy(
                    currentCity = targetCity,
                    cooldownRemaining = if (crossTerritory) 2 else 1
                )
                animEvents.add(TurnAnimEvent("UNIT_MOVE", fromCity = fromCity, toCity = targetCity, outcome = "AGENT_MOVE"))
            }
        }

        // 2g. Team relocations
        cmd.teamRelocations.forEach { (teamId, targetCity) ->
            val idx = teams.indexOfFirst { it.id == teamId }
            if (idx < 0) return@forEach
            val team = teams[idx]
            val hasDefSafehouse = safehouses.any { it.cityNode == targetCity && it.ownerFaction == "DEFENDER" }
            if (hasDefSafehouse && team.currentCity != targetCity) {
                val fromCity = team.currentCity
                val targetNode = nodeMap[targetCity]
                if (targetNode?.territory == "HOSTILE_TERRITORY") {
                    cityHeat[targetCity] = (cityHeat[targetCity] ?: 0) + 20
                    if (Random.nextInt(100) < 20) {
                        clues.add(
                            Clue(
                                turnDiscovered = state.currentTurn,
                                source = "TACTICAL_FORCE",
                                clueText = "${team.name} captured infiltrating $targetCity.",
                                assessment = "ACCEPT",
                                cityName = targetCity
                            )
                        )
                        teams.removeAt(idx)
                        animEvents.add(TurnAnimEvent("LOSS", toCity = targetCity, label = "${team.name} LOST"))
                        return@forEach
                    }
                }
                teams[idx] = team.copy(currentCity = targetCity, cooldownRemaining = 1)
                animEvents.add(TurnAnimEvent("UNIT_MOVE", fromCity = fromCity, toCity = targetCity, outcome = "TEAM_MOVE"))
            }
        }

        // 2h. Agent tasks & clue assessments
        cmd.agentTasks.forEach { (agentId, task) ->
            val idx = agents.indexOfFirst { it.id == agentId }
            if (idx >= 0 && agents[idx].cooldownRemaining == 0) {
                agents[idx] = agents[idx].copy(activeTask = task)
            }
        }
        cmd.clueAssessments.forEach { (clueIdx, assessment) ->
            if (clueIdx in clues.indices) {
                clues[clueIdx] = clues[clueIdx].copy(assessment = assessment)
            }
        }

        // 3. Record PlanStep
        val step = PlanStep(
            turn = state.currentTurn,
            phase = attackers.firstOrNull { !it.eliminated }?.state ?: "RESOLVED",
            suspectLocation = attackers.firstOrNull { !it.eliminated }?.currentLocation ?: "",
            attackerHistories = attackers.map {
                AttackerHistory(it.name, it.currentLocation, it.state, it.eliminated)
            }
        )
        val updatedPlan = state.primaryPlan.filterNot { it.turn == state.currentTurn } + step

        // 4. Resolve Covert Actions (Raids, Roadblocks, etc.)
        cmd.covertActions.forEach { action ->
            val node = nodeMap[action.targetCity] ?: return@forEach
            val isHostile = node.territory == "HOSTILE_TERRITORY"
            when (action.actionType) {
                "RAID_SAFEHOUSE" -> {
                    val cost = if (isHostile) 150_000L else 80_000L
                    if (budget < cost) return@forEach
                    budget -= cost
                    val targetSh = safehouses.firstOrNull {
                        it.cityNode == action.targetCity && it.ownerFaction == "HOSTILE" &&
                            (action.targetSafehouseCode.isBlank() || it.safehouseCode == action.targetSafehouseCode)
                    }
                    if (targetSh == null) {
                        cityHeat[action.targetCity] = (cityHeat[action.targetCity] ?: 0) + 20
                        animEvents.add(TurnAnimEvent("COMBAT", toCity = action.targetCity, outcome = "RAID_EMPTY"))
                        return@forEach
                    }
                    safehouses.remove(targetSh)
                    val presentAttackers = attackers.filter { !it.eliminated && it.currentLocation == action.targetCity }
                    if (presentAttackers.isEmpty()) {
                        clues.add(
                            Clue(
                                turnDiscovered = state.currentTurn,
                                source = "TACTICAL_FORCE",
                                clueText = "Hostile safehouse #${targetSh.safehouseCode} in ${node.name} destroyed (unoccupied).",
                                assessment = "ACCEPT",
                                cityName = action.targetCity
                            )
                        )
                        animEvents.add(TurnAnimEvent("COMBAT", toCity = action.targetCity, outcome = "SAFEHOUSE_RAIDED"))
                    } else {
                        val team = teams.firstOrNull { it.currentCity == action.targetCity }
                        val combatSkill = team?.skills?.get("combat") ?: 50
                        val raidSuccess = if (targetSh.secure) {
                            Random.nextInt(100) < 50
                        } else {
                            Random.nextInt(100) <= combatSkill || suspectEscapedBefore
                        }
                        if (raidSuccess) {
                            val killCount = when (presentAttackers.size) {
                                1 -> if (Random.nextInt(100) < 80) 1 else 0
                                2 -> when (Random.nextInt(100)) {
                                    in 0..79 -> 1
                                    in 80..89 -> 0
                                    else -> 2
                                }
                                else -> 2
                            }
                            var killed = 0
                            presentAttackers.forEach { att ->
                                val aIdx = attackers.indexOfFirst { it.name == att.name }
                                if (aIdx < 0) return@forEach
                                if (killed < killCount) {
                                    attackers[aIdx] = attackers[aIdx].copy(eliminated = true, state = "Eliminated")
                                    killed++
                                } else {
                                    val escapeCity = relocateSurvivingAttacker(att.currentLocation, nodeMap, safehouses)
                                    attackers[aIdx] = attackers[aIdx].copy(
                                        currentLocation = escapeCity,
                                        state = "Healing",
                                        healingTurnsRemaining = 5,
                                        financeCollected = false,
                                        logisticsCollected = false,
                                        handoverCompleted = false,
                                        permissionToCrossBorderApproved = false,
                                        permissionToEngageApproved = false
                                    )
                                    suspectEscapedBefore = true
                                }
                            }
                            val outcome = if (killed == presentAttackers.size) "COMBAT_VICTORY" else "COMBAT_PARTIAL"
                            clues.add(
                                Clue(
                                    turnDiscovered = state.currentTurn,
                                    source = "TACTICAL_FORCE",
                                    clueText = "Raid on #${targetSh.safehouseCode} in ${node.name}: $killed neutralized.",
                                    assessment = "ACCEPT",
                                    cityName = action.targetCity
                                )
                            )
                            animEvents.add(TurnAnimEvent("COMBAT", toCity = action.targetCity, outcome = outcome))
                            if (attackers.all { it.eliminated }) {
                                status = applyDefenderVictoryStatus(clues)
                            }
                        } else {
                            presentAttackers.forEach { att ->
                                val aIdx = attackers.indexOfFirst { it.name == att.name }
                                if (aIdx >= 0) {
                                    val escapeCity = relocateSurvivingAttacker(att.currentLocation, nodeMap, safehouses)
                                    attackers[aIdx] = attackers[aIdx].copy(currentLocation = escapeCity)
                                }
                            }
                            suspectEscapedBefore = true
                            animEvents.add(TurnAnimEvent("COMBAT", toCity = action.targetCity, outcome = "COMBAT_PARTIAL"))
                        }
                        if (isHostile) {
                            cityHeat[action.targetCity] = (cityHeat[action.targetCity] ?: 0) + 40
                        }
                    }
                }
                "TRANSIT_CHECKPOINT" -> {
                    if (!isHostile && budget >= 80_000L) {
                        budget -= 80_000L
                        resources.add(ActiveResource("TRANSIT_CHECKPOINT", action.targetCity, 10))
                    }
                }
                "CITY_GRID_LOCKDOWN" -> {
                    if (!isHostile && budget >= 100_000L) {
                        budget -= 100_000L
                        resources.add(ActiveResource("CITY_GRID_LOCKDOWN", action.targetCity, 3))
                    }
                }
                "STOP_INFILTRATION" -> {
                    if (!isHostile && budget >= 35_000L) {
                        budget -= 35_000L
                        resources.add(ActiveResource("STOP_INFILTRATION", action.targetCity, 3))
                    }
                }
                "STOP_EXFILTRATION" -> {
                    if (!isHostile && budget >= 40_000L) {
                        budget -= 40_000L
                        resources.add(ActiveResource("STOP_EXFILTRATION", action.targetCity, 3))
                    }
                }
            }
        }

        // 5. Drone Base Maintenance & Air Defense
        if (state.currentTurn % 7 == 0 && droneBases.isNotEmpty()) {
            nextMaintenanceBase = droneBases.filter { it != maintenanceBase }.randomOrNull() ?: droneBases.first()
            clues.add(
                Clue(
                    turnDiscovered = state.currentTurn,
                    source = "ADVANCE_WARNING",
                    clueText = "Drone Base $nextMaintenanceBase scheduled for maintenance next turn.",
                    assessment = "ACCEPT",
                    cityName = nextMaintenanceBase
                )
            )
        }
        if (state.currentTurn % 7 == 3) {
            val hostileNodes = config.nodes.filter { it.territory == "HOSTILE_TERRITORY" }.map { it.id }
            val highHeat = hostileNodes.filter { (cityHeat[it] ?: 0) > 30 }
            activeDroneDefenseCity = (highHeat.ifEmpty { hostileNodes }).randomOrNull()
            activeDroneDefenseCity?.let { city ->
                clues.add(
                    Clue(
                        turnDiscovered = state.currentTurn,
                        source = "DRONE_DEFENSE_ACTIVATED",
                        clueText = "Hostile air defense active over $city this turn.",
                        assessment = "ACCEPT",
                        cityName = city
                    )
                )
            }
        }

        // 6. Drone Servicing & Operations
        for (i in drones.indices) {
            val d = drones[i]
            if (d.status == "SERVICING") {
                val rem = d.serviceCooldown - 1
                if (rem <= 0) {
                    drones[i] = d.copy(status = "ACTIVE", serviceCooldown = 0)
                    clues.add(
                        Clue(
                            turnDiscovered = state.currentTurn,
                            source = "DRONE_SERVICED",
                            clueText = "Drone #${d.id} repairs complete at ${d.currentCity}.",
                            assessment = "ACCEPT",
                            cityName = d.currentCity
                        )
                    )
                } else {
                    drones[i] = d.copy(serviceCooldown = rem)
                }
            }
        }

        for (i in drones.indices) {
            val d = drones[i]
            val opType = d.assignedActionType
            val targetCity = d.assignedTargetCity
            if (d.status == "ACTIVE" && opType != null && targetCity != null) {
                val cost = if (opType == "ATTACK") 50_000L else 20_000L
                val baseBlocked = d.currentCity == maintenanceBase || (droneBaseCooldowns[d.currentCity] ?: 0) > 0
                val hops = shortestDistance(d.currentCity, targetCity, nodeMap)
                if (!baseBlocked && hops <= d.maxHops && budget >= cost) {
                    budget -= cost
                    val targetNode = nodeMap[targetCity]
                    val isHostile = targetNode?.territory == "HOSTILE_TERRITORY"
                    var intercepted = false
                    if (isHostile) {
                        val isSweep = targetCity in state.hostilePatrolCities || targetCity in state.surprisePatrolCities
                        val isAirDef = targetCity == activeDroneDefenseCity
                        val shotChance = when {
                            isAirDef || isSweep -> 10
                            else -> 5
                        }
                        val dmgChance = when {
                            isAirDef -> 15
                            isSweep -> 10
                            else -> 5
                        }
                        val roll = Random.nextInt(100)
                        if (roll < shotChance) {
                            drones[i] = d.copy(status = "SHOT_DOWN", assignedActionType = null, assignedTargetCity = null)
                            animEvents.add(TurnAnimEvent("DRONE_OP", d.currentCity, targetCity, "SHOT_DOWN"))
                            intercepted = true
                        } else if (roll < shotChance + dmgChance) {
                            drones[i] = d.copy(status = "DAMAGED", assignedActionType = null, assignedTargetCity = null)
                            if (isAirDef) cityHeat[targetCity] = (cityHeat[targetCity] ?: 0) + 25
                            animEvents.add(TurnAnimEvent("DRONE_OP", d.currentCity, targetCity, "DAMAGED"))
                            intercepted = true
                        }
                    }

                    if (!intercepted) {
                        val enhanced = resources.any { it.type == "SATELLITE" && it.cityNode == targetCity } ||
                            agents.any { it.currentCity == targetCity }
                        if (opType == "RECON") {
                            val hidden = safehouses.filter {
                                it.cityNode == targetCity && it.ownerFaction == "HOSTILE" && !it.uncovered &&
                                    (enhanced || !it.secure)
                            }
                            val maxExpose = if (enhanced) 2 + Random.nextInt(3) else Random.nextInt(4)
                            var exposedCount = 0
                            hidden.take(maxExpose).forEach { sh ->
                                val shIdx = safehouses.indexOf(sh)
                                if (shIdx >= 0) {
                                    safehouses[shIdx] = sh.copy(uncovered = true)
                                    exposedCount++
                                }
                            }
                            val outcome = if (exposedCount > 0) "RECON_SUCCESS" else "RECON_NO_ENEMY"
                            if (exposedCount > 0) {
                                animEvents.add(TurnAnimEvent("EXPOSE_SAFEHOUSE", toCity = targetCity))
                            }
                            animEvents.add(TurnAnimEvent("DRONE_OP", d.currentCity, targetCity, outcome))
                        } else if (opType == "ATTACK") {
                            val exposedShs = safehouses.filter {
                                it.cityNode == targetCity && it.ownerFaction == "HOSTILE" && it.uncovered
                            }
                            var killedAny = false
                            exposedShs.forEach { sh ->
                                safehouses.remove(sh)
                                val present = attackers.filter { !it.eliminated && it.currentLocation == targetCity }
                                if (present.isNotEmpty()) {
                                    val hitChance = when {
                                        enhanced -> 90
                                        sh.secure -> 50
                                        suspectEscapedBefore -> 100
                                        else -> 50
                                    }
                                    if (Random.nextInt(100) < hitChance) {
                                        val idxA = attackers.indexOfFirst { it.name == present.first().name }
                                        if (idxA >= 0) {
                                            attackers[idxA] = attackers[idxA].copy(eliminated = true, state = "Eliminated")
                                            killedAny = true
                                        }
                                    }
                                }
                            }
                            if (attackers.all { it.eliminated }) {
                                status = applyDefenderVictoryStatus(clues)
                            }
                            val outcome = if (killedAny) "ATTACK_SUCCESS" else "ATTACK_NO_ENEMY"
                            animEvents.add(TurnAnimEvent("DRONE_OP", d.currentCity, targetCity, outcome))
                        }
                        drones[i] = d.copy(assignedActionType = null, assignedTargetCity = null)
                    }
                } else {
                    drones[i] = d.copy(assignedActionType = null, assignedTargetCity = null)
                }
            }
        }

        if (status != "ACTIVE") {
            val finalState = state.copy(
                status = status,
                budget = budget,
                attackerBudget = attackerBudget,
                suspectEscapedBefore = suspectEscapedBefore,
                aiAttackers = attackers,
                primaryPlan = updatedPlan,
                agents = agents,
                tacticalTeams = teams,
                safehouses = safehouses,
                espionageResources = resources,
                discoveredClues = clues,
                drones = drones
            )
            val tickerEvents = buildTickerEvents(state, finalState, animEvents)
            val finalWithTicker = finalState.copy(lastTurnTickerEvents = tickerEvents)
            val score = calculateScore(finalWithTicker, config.startingBudget)
            val report = buildEndTurnReport(state, finalWithTicker, animEvents)
            return EndTurnResult(finalWithTicker, animEvents, report, score)
        }

        // 7. Clue Generation & Safehouse Uncovers
        generateTurnClues(state.currentTurn, config, updatedPlan, attackers, agents, resources, clues)
        for (i in safehouses.indices) {
            val sh = safehouses[i]
            if (sh.ownerFaction == "HOSTILE" && !sh.uncovered) {
                val uncoveringAgents = agents.count {
                    it.currentCity == sh.cityNode && it.activeTask == "UNCOVER_SAFEHOUSE" && it.cooldownRemaining <= 0
                }
                val uncoveredNow = if (sh.secure) uncoveringAgents >= 2 else (uncoveringAgents >= 1 && Random.nextInt(100) < 80)
                if (uncoveredNow) {
                    safehouses[i] = sh.copy(uncovered = true)
                    animEvents.add(TurnAnimEvent("EXPOSE_SAFEHOUSE", toCity = sh.cityNode))
                }
            }
        }
        agents.forEach { ag ->
            if (ag.cooldownRemaining <= 0 && ag.currentCity != null) {
                val city = ag.currentCity
                if (ag.activeTask == "FIND_SUSPECT") {
                    val present = attackers.filter { !it.eliminated && it.currentLocation == city }
                    present.forEach { att ->
                        if (att.requestedFinanceCity == city && !att.financeCollected) {
                            uncoveredFinance.add(city)
                        }
                        if (att.requestedLogisticsCity == city && !att.logisticsCollected) {
                            uncoveredLogistics.add(city)
                        }
                    }
                } else {
                    if (ag.activeTask == "MONITOR_FINANCE") uncoveredFinance.add(city)
                    if (ag.activeTask == "MONITOR_LOGISTICS") uncoveredLogistics.add(city)
                }
            }
        }

        // 8. Tech duration tick
        val resIter = resources.iterator()
        while (resIter.hasNext()) {
            val r = resIter.next()
            val idx = resources.indexOf(r)
            if (r.cooldownRemaining - 1 <= 0) {
                resIter.remove()
                clues.add(
                    Clue(
                        turnDiscovered = state.currentTurn,
                        source = "MATRIX_LOGS",
                        clueText = "${r.type} in ${r.cityNode} expired.",
                        assessment = "ACCEPT",
                        cityName = r.cityNode
                    )
                )
            } else if (idx >= 0) {
                resources[idx] = r.copy(cooldownRemaining = r.cooldownRemaining - 1)
            }
        }

        // 9. Security Sweeps, Cooldowns, Heat & Turn Advance
        state.hostilePatrolCities.forEach { sweptCity ->
            agents.removeAll { it.currentCity == sweptCity }
            teams.removeAll { it.currentCity == sweptCity }
            safehouses.removeAll { it.cityNode == sweptCity && it.ownerFaction == "DEFENDER" }
            sweepCooldowns[sweptCity] = 3
            animEvents.add(TurnAnimEvent("LOSS", toCity = sweptCity, label = "SWEEP LOSS"))
        }
        state.surprisePatrolCities.forEach { sweptCity ->
            agents.removeAll { it.currentCity == sweptCity && Random.nextInt(100) < 50 }
            teams.removeAll { it.currentCity == sweptCity && Random.nextInt(100) < 50 }
            safehouses.removeAll { it.cityNode == sweptCity && it.ownerFaction == "DEFENDER" && Random.nextInt(100) < 70 }
            sweepCooldowns[sweptCity] = 3
        }

        for (i in agents.indices) {
            val a = agents[i]
            if (a.cooldownRemaining > 0) {
                val rem = a.cooldownRemaining - 1
                agents[i] = a.copy(
                    cooldownRemaining = rem,
                    activeTask = if (rem == 0 && a.activeTask == "TRAINING") "FIND_SUSPECT" else a.activeTask
                )
            }
        }
        for (i in teams.indices) {
            val t = teams[i]
            if (t.cooldownRemaining > 0) teams[i] = t.copy(cooldownRemaining = t.cooldownRemaining - 1)
        }
        droneBaseCooldowns.keys.toList().forEach { k ->
            val v = (droneBaseCooldowns[k] ?: 0) - 1
            if (v <= 0) droneBaseCooldowns.remove(k) else droneBaseCooldowns[k] = v
        }
        sweepCooldowns.keys.toList().forEach { k ->
            val v = (sweepCooldowns[k] ?: 0) - 1
            if (v <= 0) sweepCooldowns.remove(k) else sweepCooldowns[k] = v
        }

        // Update city heat & global heat
        config.nodes.forEach { n ->
            if (n.territory == "HOME_TERRITORY") {
                cityHeat[n.id] = 0
            } else {
                var h = max(0, (cityHeat[n.id] ?: 0) - 10)
                val teamCount = teams.count { it.currentCity == n.id }
                val agentCount = agents.count { it.currentCity == n.id }
                h += teamCount * 10
                if (agentCount >= 2) h += 15 * (agentCount - 1)
                cityHeat[n.id] = min(100, h)
            }
        }
        val maxCityHeat = cityHeat.values.maxOrNull() ?: 0
        val globalHeat = min(100, 15 + (if (suspectEscapedBefore) 15 else 0) + maxCityHeat / 2)
        val cobraLevel = when {
            globalHeat >= 85 -> "COBRA_1_SEVERE"
            globalHeat >= 65 -> "COBRA_2_HIGH"
            globalHeat >= 45 -> "COBRA_3_ELEVATED"
            globalHeat >= 25 -> "COBRA_4_MODERATE"
            else -> "COBRA_5_LOW"
        }

        // Tick milestones
        tickAttackerMilestones(attackers, activeDecoys, secureShTurns)

        val nextTurn = state.currentTurn + 1
        if (nextTurn > state.maxTurns && status == "ACTIVE") {
            status = applyDefenderVictoryStatus(clues)
        }

        // Roll next turn patrols
        val (nextWarned, nextSurprise) = if (state.hostilePatrolCities.isNotEmpty() || state.surprisePatrolCities.isNotEmpty()) {
            emptyList<String>() to emptyList()
        } else {
            rollPatrols(state.currentTurn, config.nodes, cityHeat, sweepCooldowns)
        }

        val finalState = state.copy(
            status = status,
            currentTurn = min(nextTurn, state.maxTurns),
            budget = budget,
            attackerBudget = attackerBudget,
            suspectEscapedBefore = suspectEscapedBefore,
            heatPercentage = globalHeat,
            cobraAlertLevel = cobraLevel,
            aiAttackers = attackers,
            primaryPlan = updatedPlan,
            agents = agents,
            tacticalTeams = teams,
            safehouses = safehouses,
            espionageResources = resources,
            discoveredClues = clues,
            uncoveredFinanceCities = uncoveredFinance.toList(),
            uncoveredLogisticsCities = uncoveredLogistics.toList(),
            droneBases = droneBases,
            drones = drones,
            droneBaseCooldowns = droneBaseCooldowns,
            maintenanceDroneBase = maintenanceBase,
            nextTurnMaintenanceDroneBase = nextMaintenanceBase,
            activeDroneDefenseCity = activeDroneDefenseCity,
            hostilePatrolCities = nextWarned,
            surprisePatrolCities = nextSurprise,
            cityHeat = cityHeat,
            sweepCooldownCities = sweepCooldowns,
            activeDecoys = activeDecoys,
            secureSafehouseTurns = secureShTurns
        )
        val tickerEvents = buildTickerEvents(state, finalState, animEvents)
        val finalWithTicker = finalState.copy(lastTurnTickerEvents = tickerEvents)
        val score = if (status == "SUCCESS" || status == "PARTIAL_DEFENDER_VICTORY") {
            calculateScore(finalWithTicker, config.startingBudget)
        } else null
        val report = buildEndTurnReport(state, finalWithTicker, animEvents)
        return EndTurnResult(finalWithTicker, animEvents, report, score)
    }

    private fun buildEndTurnReport(
        prev: GameState,
        next: GameState,
        animEvents: List<TurnAnimEvent>
    ): EndTurnReportData? {
        val newClues = next.discoveredClues.drop(prev.discoveredClues.size)

        val strikeEvents = newClues
            .filter { it.source == "STRIKE_EXECUTED" || "TARGET STRIKE EXECUTED" in it.clueText }
            .map { ReportItem("Critical espionage impact", it.clueText, it.cityName.uppercase()) }

        val combatOps = newClues
            .filter { it.source in setOf("TACTICAL_FORCE", "BORDER_INCIDENT", "BORDER_GUARD", "SAFEHOUSE_ATTACK", "DRONE_RECON", "DRONE_ATTACK") }
            .map { ReportItem("Combat operations", it.clueText, it.cityName.uppercase()) } +
            animEvents.filter { it.kind == "DRONE_OP" && it.outcome !in setOf("SHOT_DOWN", "DAMAGED") }
                .map { ReportItem("Combat operations", "Drone ${it.outcome.replace('_', ' ').lowercase()} at ${it.toCity.uppercase()}", it.toCity.uppercase()) }

        val sweepAlerts = next.hostilePatrolCities
            .filter { it !in prev.hostilePatrolCities }
            .map { ReportItem("Security sweep warnings", "Hostile sweep detected in ${it.uppercase()}", it.uppercase()) }

        val droneDefenseAlerts = newClues
            .filter { it.source == "DRONE_DEFENSE_ACTIVATED" }
            .map { ReportItem("Drone defense activated", it.clueText, it.cityName.uppercase()) }

        val droneInterdictionAlerts = animEvents
            .filter { it.kind == "DRONE_OP" && it.outcome in setOf("SHOT_DOWN", "DAMAGED") }
            .map {
                val msg = if (it.outcome == "SHOT_DOWN") "Drone shot down over ${it.toCity.uppercase()}" else "Drone damaged over ${it.toCity.uppercase()}"
                ReportItem("Drone interdiction and damage", msg, it.toCity.uppercase())
            }

        val droneMaintenanceAlerts = newClues
            .filter { it.source in setOf("DRONE_MAINTENANCE", "ADVANCE_WARNING") }
            .map { ReportItem("Drone base maintenance advisory", it.clueText, it.cityName.uppercase()) }

        val droneServicedAlerts = newClues
            .filter { it.source == "DRONE_SERVICED" }
            .map { ReportItem("Drone servicing complete", it.clueText, it.cityName.uppercase()) }

        val sweepLosses = newClues
            .filter { it.source == "SECURITY_SWEEP_LOSS" }
            .map { ReportItem("Casualty report", it.clueText, it.cityName.uppercase()) }

        val prevAgentIds = next.agents.map { it.id }.toSet()
        val lostAgents = prev.agents
            .filter { it.id !in prevAgentIds }
            .map { ReportItem("Agents disavowed", "Agent ${it.codename}", it.currentCity?.uppercase() ?: "UNKNOWN") }

        val nextTeamIds = next.tacticalTeams.map { it.id }.toSet()
        val lostTeams = prev.tacticalTeams
            .filter { it.id !in nextTeamIds }
            .map { ReportItem("Tactical teams neutralized", it.name, it.currentCity?.uppercase() ?: "UNKNOWN") }

        val prevExposed = prev.safehouses.filter { it.ownerFaction == "HOSTILE" && it.uncovered }.map { it.safehouseCode }.toSet()
        val newExposedHostileSH = next.safehouses
            .filter { it.ownerFaction == "HOSTILE" && it.uncovered && it.safehouseCode !in prevExposed }
            .map { ReportItem("Enemy safehouses exposed", "#${it.safehouseCode} · ${it.subLocality}", "${it.cityNode.uppercase()} · Ready for raid") }

        val nextDefShCodes = next.safehouses.filter { it.ownerFaction == "DEFENDER" }.map { it.safehouseCode }.toSet()
        val lostSafehouses = prev.safehouses
            .filter { it.ownerFaction == "DEFENDER" && it.safehouseCode !in nextDefShCodes }
            .map { ReportItem("Safehouses compromised", "#${it.safehouseCode} · ${it.subLocality}", "${it.cityNode.uppercase()} · destroyed") }

        val newFinance = next.uncoveredFinanceCities.filter { it !in prev.uncoveredFinanceCities }
        val newLogistics = next.uncoveredLogisticsCities.filter { it !in prev.uncoveredLogisticsCities }
        val hotspotDiscoveries = newFinance.map {
            ReportItem("Enemy hotspots uncovered", "Financial rail hotspot detected", it.uppercase())
        } + newLogistics.map {
            ReportItem("Enemy hotspots uncovered", "Logistics pipeline hotspot detected", it.uppercase())
        }

        val prevDefShCodes = prev.safehouses.filter { it.ownerFaction == "DEFENDER" }.map { it.safehouseCode }.toSet()
        val newSafehouses = next.safehouses
            .filter { it.ownerFaction == "DEFENDER" && it.safehouseCode !in prevDefShCodes }
            .map { ReportItem("New operational safehouse", "#${it.safehouseCode} · ${it.subLocality}", it.cityNode.uppercase()) }

        val prevTechKeys = prev.espionageResources.map { "${it.type}:${it.cityNode}" }.toSet()
        val newTech = next.espionageResources
            .filter { "${it.type}:${it.cityNode}" !in prevTechKeys }
            .map { ReportItem("Tactical equipment online", "${it.type.replace('_', ' ')} active", it.cityNode.uppercase()) }

        val surveillanceAlerts = newClues
            .filter { it.source in setOf("CCTV_SCAN", "SATELLITE_SCAN", "PHONE_TAP_SCAN") }
            .map {
                val sensor = it.source.removeSuffix("_SCAN").replace('_', ' ')
                ReportItem("Surveillance detections", "Suspect ${it.attackerName ?: "target"} spotted on $sensor in ${it.cityName.uppercase()}", it.cityName.uppercase())
            }

        val permissionAlerts = newClues
            .filter { it.source in setOf("BORDER_PERMISSION", "BORDER_CROSSING", "ATTACK_REQUESTED", "ATTACK_APPROVED") }
            .map { ReportItem("Operational and progression events", it.clueText, it.cityName.uppercase()) }

        val handoverAlerts = newClues
            .filter { it.source in setOf("HANDOVER_UNLOCKED", "HANDOVER_COMPLETED") }
            .map { ReportItem("Handover target allocated", it.clueText, it.cityName.uppercase()) }

        val report = EndTurnReportData(
            resolvedTurn = prev.currentTurn,
            strikeEvents = strikeEvents,
            combatOps = combatOps,
            sweepAlerts = sweepAlerts,
            droneDefenseAlerts = droneDefenseAlerts,
            droneInterdictionAlerts = droneInterdictionAlerts,
            droneMaintenanceAlerts = droneMaintenanceAlerts,
            droneServicedAlerts = droneServicedAlerts,
            sweepLosses = sweepLosses,
            lostAgents = lostAgents,
            lostTeams = lostTeams,
            newExposedHostileSH = newExposedHostileSH,
            lostSafehouses = lostSafehouses,
            hotspotDiscoveries = hotspotDiscoveries,
            newSafehouses = newSafehouses,
            newTech = newTech,
            surveillanceAlerts = surveillanceAlerts,
            permissionAlerts = permissionAlerts,
            handoverAlerts = handoverAlerts
        )
        return if (report.hasContent) report else null
    }

    private fun buildTickerEvents(
        prev: GameState,
        next: GameState,
        animEvents: List<TurnAnimEvent>
    ): List<TickerEvent> {
        val turn = prev.currentTurn
        val newClues = next.discoveredClues.drop(prev.discoveredClues.size)
        val events = mutableListOf<TickerEvent>()
        var seq = 0
        fun add(severity: String, message: String, cityId: String? = null) {
            events.add(
                TickerEvent(
                    id = "t${turn}_${seq++}",
                    turn = turn,
                    severity = severity,
                    message = message,
                    cityId = cityId
                )
            )
        }

        // 1. CRITICAL: Strikes, losses, border-crossing milestones
        newClues.filter { it.source == "STRIKE_EXECUTED" || "TARGET STRIKE EXECUTED" in it.clueText }
            .forEach { add("CRITICAL", "Target strike executed in ${it.cityName}", it.cityName) }

        val prevAttByName = prev.aiAttackers.associateBy { it.name }
        next.aiAttackers.forEach { att ->
            val old = prevAttByName[att.name] ?: return@forEach
            if (!old.permissionToCrossBorderApproved && att.permissionToCrossBorderApproved) {
                add("CRITICAL", "Suspect ${att.name} ready to cross border", att.currentLocation)
            }
            if (old.state != "Border crossed" && att.state == "Border crossed") {
                add("CRITICAL", "Suspect ${att.name} crossed border into ${att.currentLocation}", att.currentLocation)
            }
            if (!old.permissionToEngageApproved && att.permissionToEngageApproved) {
                add("CRITICAL", "Suspect ${att.name} authorized for strike", att.currentLocation)
            }
        }

        val nextAgentIds = next.agents.map { it.id }.toSet()
        prev.agents.filter { it.id !in nextAgentIds }
            .forEach { add("CRITICAL", "Agent ${it.codename} disavowed", it.currentCity) }

        val nextTeamIds = next.tacticalTeams.map { it.id }.toSet()
        prev.tacticalTeams.filter { it.id !in nextTeamIds }
            .forEach { add("CRITICAL", "Tactical team ${it.name} neutralized", it.currentCity) }

        val nextDefSh = next.safehouses.filter { it.ownerFaction == "DEFENDER" }.map { it.safehouseCode }.toSet()
        prev.safehouses.filter { it.ownerFaction == "DEFENDER" && it.safehouseCode !in nextDefSh }
            .forEach { add("CRITICAL", "Safehouse #${it.safehouseCode} compromised", it.cityNode) }

        // 2. WARNING: Hostile sweeps, drone maintenance ahead, drone defense/interdiction, suspect milestones
        next.hostilePatrolCities.filter { it !in prev.hostilePatrolCities }
            .forEach { add("WARNING", "Hostile sweep announced in $it", it) }

        newClues.filter { it.source in setOf("DRONE_MAINTENANCE", "ADVANCE_WARNING") }
            .forEach { add("WARNING", it.clueText, it.cityName.ifBlank { null }) }

        newClues.filter { it.source == "DRONE_DEFENSE_ACTIVATED" }
            .forEach { add("WARNING", it.clueText, it.cityName.ifBlank { null }) }

        animEvents.filter { it.kind == "DRONE_OP" && it.outcome in setOf("SHOT_DOWN", "DAMAGED") }
            .forEach {
                val msg = if (it.outcome == "SHOT_DOWN") "Drone shot down over ${it.toCity}" else "Drone damaged over ${it.toCity}"
                add("WARNING", msg, it.toCity.ifBlank { null })
            }

        animEvents.filter { it.kind == "COMBAT" && it.outcome == "BORDER_INTERCEPTED" }
            .forEach { add("WARNING", "Border patrol intercepted suspect at ${it.toCity}", it.toCity.ifBlank { null }) }

        next.aiAttackers.forEach { att ->
            val old = prevAttByName[att.name] ?: return@forEach
            if ((!old.financeCollected && att.financeCollected) || (!old.logisticsCollected && att.logisticsCollected)) {
                add("WARNING", "Suspect ${att.name} has collected resources", null)
            }
            if (!old.handoverCompleted && att.handoverCompleted) {
                add("WARNING", "Suspect ${att.name} completed handover", null)
            }
        }

        // 3. INTEL: CCTV / Satellite / Phone tap sightings, exposed safehouses, hotspots
        newClues.filter { it.source in setOf("CCTV_SCAN", "SATELLITE_SCAN", "PHONE_TAP_SCAN") }
            .forEach {
                val sensor = when (it.source) {
                    "CCTV_SCAN" -> "CCTV"
                    "SATELLITE_SCAN" -> "Satellite"
                    else -> "Phone Tap"
                }
                add("INTEL", "Suspect ${it.attackerName ?: "target"} spotted on $sensor in ${it.cityName}", it.cityName)
            }

        val prevExposed = prev.safehouses.filter { it.ownerFaction == "HOSTILE" && it.uncovered }.map { it.safehouseCode }.toSet()
        next.safehouses.filter { it.ownerFaction == "HOSTILE" && it.uncovered && it.safehouseCode !in prevExposed }
            .forEach { add("INTEL", "Hostile safehouse #${it.safehouseCode} exposed in ${it.cityNode}", it.cityNode) }

        next.uncoveredFinanceCities.filter { it !in prev.uncoveredFinanceCities }
            .forEach { add("INTEL", "Enemy finance hotspot detected in $it", it) }
        next.uncoveredLogisticsCities.filter { it !in prev.uncoveredLogisticsCities }
            .forEach { add("INTEL", "Enemy logistics hotspot detected in $it", it) }

        // 4. FRIENDLY: Drone serviced, combat victories, drone recon/attack
        newClues.filter { it.source == "DRONE_SERVICED" }
            .forEach { add("FRIENDLY", it.clueText, it.cityName.ifBlank { null }) }

        animEvents.filter { it.kind == "COMBAT" && it.outcome in setOf("COMBAT_VICTORY", "COMBAT_PARTIAL", "SAFEHOUSE_RAIDED") }
            .forEach {
                val label = when (it.outcome) {
                    "COMBAT_VICTORY" -> "Combat team neutralized threat in ${it.toCity}"
                    "COMBAT_PARTIAL" -> "Combat team engaged threat in ${it.toCity}"
                    else -> "Hostile safehouse raided in ${it.toCity}"
                }
                add("FRIENDLY", label, it.toCity.ifBlank { null })
            }

        return events
    }

    private fun runAiAttackerTurn(
        turn: Int,
        maxTurns: Int,
        config: ScenarioConfigJson,
        nodeMap: Map<String, ScenarioNode>,
        attackers: MutableList<AIAttacker>,
        agents: MutableList<Agent>,
        teams: MutableList<TacticalTeam>,
        safehouses: MutableList<Safehouse>,
        resources: MutableList<ActiveResource>,
        drones: MutableList<Drone>,
        droneBases: MutableList<String>,
        droneBaseCooldowns: MutableMap<String, Int>,
        hostilePatrols: List<String>,
        surprisePatrols: List<String>,
        cityHeat: MutableMap<String, Int>,
        secureShTurns: MutableMap<String, Int>,
        clues: MutableList<Clue>,
        animEvents: MutableList<TurnAnimEvent>,
        attackerBudgetRef: () -> Long,
        setAttackerBudget: (Long) -> Unit,
        onCompromised: () -> Unit,
        onAnyEliminatedCheck: () -> Unit
    ) {
        val hostileNodes = config.nodes.filter { it.territory == "HOSTILE_TERRITORY" }.map { it.id }
        val turnsRemaining = max(1, maxTurns - turn)

        for (i in attackers.indices) {
            var att = attackers[i]
            if (att.eliminated) continue
            val isLateStage = att.state in setOf(
                "Permission to cross border", "Clearance approved", "Border crossed",
                "Permission to engage", "Attack initiated", "Exfiltration"
            )

            // Opportunistic safehouse raid
            if (turn > 4 && !isLateStage && att.currentLocation !in hostilePatrols && Random.nextInt(100) < 15) {
                val defSh = safehouses.firstOrNull { it.cityNode == att.currentLocation && it.ownerFaction == "DEFENDER" }
                if (defSh != null) {
                    val hasDrone = drones.any { it.status == "ACTIVE" && it.currentCity == att.currentLocation }
                    val hasTeam = teams.any { it.currentCity == att.currentLocation }
                    val hasAgent = agents.any { it.currentCity == att.currentLocation }
                    when {
                        hasDrone -> {
                            if (Random.nextInt(100) < 10) att = att.copy(eliminated = true, state = "Eliminated")
                            animEvents.add(TurnAnimEvent("COMBAT", toCity = att.currentLocation, outcome = "SAFEHOUSE_DEFENDED"))
                        }
                        hasTeam -> {
                            if (Random.nextInt(100) < 50) att = att.copy(eliminated = true, state = "Eliminated")
                            animEvents.add(TurnAnimEvent("COMBAT", toCity = att.currentLocation, outcome = "SAFEHOUSE_DEFENDED"))
                        }
                        hasAgent -> {
                            if (Random.nextInt(100) < 50) {
                                safehouses.remove(defSh)
                                agents.removeAll { it.currentCity == att.currentLocation }
                                animEvents.add(TurnAnimEvent("LOSS", toCity = att.currentLocation, label = "SAFEHOUSE LOST"))
                            } else {
                                animEvents.add(TurnAnimEvent("COMBAT", toCity = att.currentLocation, outcome = "SAFEHOUSE_DEFENDED"))
                            }
                        }
                        else -> {
                            safehouses.remove(defSh)
                            animEvents.add(TurnAnimEvent("LOSS", toCity = att.currentLocation, label = "SAFEHOUSE LOST"))
                        }
                    }
                    attackers[i] = att
                    onAnyEliminatedCheck()
                    if (att.eliminated) continue
                }
            }

            // Build hostile safehouse if needed
            val shInLoc = safehouses.count { it.cityNode == att.currentLocation && it.ownerFaction == "HOSTILE" }
            val homeShCount = safehouses.count {
                it.ownerFaction == "HOSTILE" && nodeMap[it.cityNode]?.territory == "HOME_TERRITORY"
            }
            val inHome = nodeMap[att.currentLocation]?.territory == "HOME_TERRITORY"
            val shCost = if ("mumbai" in att.currentLocation || "delhi" in att.currentLocation) 150_000L else 50_000L
            if ((shInLoc == 0 || (shInLoc < 4 && attackerBudgetRef() >= 2 * shCost && Random.nextInt(100) < 40)) &&
                (!inHome || homeShCount < 6) && attackerBudgetRef() >= shCost
            ) {
                val secure = attackerBudgetRef() >= 2 * shCost && Random.nextInt(100) < 50
                setAttackerBudget(attackerBudgetRef() - if (secure) 2 * shCost else shCost)
                val locality = nodeMap[att.currentLocation]?.places?.randomOrNull() ?: "Sector ${Random.nextInt(9) + 1}"
                safehouses.add(
                    Safehouse(
                        cityNode = att.currentLocation,
                        ownerFaction = "HOSTILE",
                        origin = "DEPLOYED",
                        uncovered = false,
                        safehouseCode = (100 + Random.nextInt(900)).toString(),
                        subLocality = locality,
                        attackerName = att.name,
                        secure = secure
                    )
                )
                if (secure) secureShTurns[att.currentLocation] = 5
            }

            // State machine progression (if not healing)
            var skipMove = false
            if (att.healingTurnsRemaining <= 0) {
                val urgent = att.state == "Healing_Recovered" || turn >= 10
                att = when (att.state) {
                    "Initial decoy", "Healing_Recovered" -> {
                        val finCity = if (urgent && att.currentLocation in hostileNodes) att.currentLocation
                        else hostileNodes.filter { it != att.currentLocation }.randomOrNull() ?: att.currentLocation
                        att.copy(
                            requestedFinanceCity = finCity,
                            financeCollectionTurnsRemaining = if (urgent) 1 else 2,
                            state = "Request Finance"
                        )
                    }
                    "Request Finance" -> {
                        if (att.currentLocation == att.requestedFinanceCity && att.financeCollectionTurnsRemaining <= 0) {
                            att.copy(financeCollected = true, state = "Request Logistic")
                        } else att
                    }
                    "Request Logistic" -> {
                        val logCity = hostileNodes.randomOrNull() ?: att.currentLocation
                        att.copy(
                            requestedLogisticsCity = logCity,
                            logisticsCollectionTurnsRemaining = if (urgent) 1 else 3,
                            state = "Requesting Sourcing"
                        )
                    }
                    "Requesting Sourcing" -> {
                        if (att.currentLocation == att.requestedLogisticsCity && att.logisticsCollectionTurnsRemaining <= 0) {
                            val hoCity = if (urgent && att.currentLocation in hostileNodes) att.currentLocation
                            else hostileNodes.randomOrNull() ?: att.currentLocation
                            att.copy(
                                logisticsCollected = true,
                                handoverCity = hoCity,
                                handoverTurnsRemaining = if (urgent) 1 else 2,
                                state = "Handover pending"
                            )
                        } else att
                    }
                    "Handover pending" -> {
                        if (att.currentLocation == att.handoverCity) {
                            skipMove = true
                            if (att.handoverTurnsRemaining <= 0) {
                                att.copy(handoverCompleted = true, state = "Permission to cross border")
                            } else att
                        } else att
                    }
                    "Permission to cross border" -> {
                        val approvedCount = attackers.count { it.permissionToCrossBorderApproved }
                        if (approvedCount < 2) {
                            clues.add(
                                Clue(
                                    turnDiscovered = turn + 1,
                                    source = "BORDER_PERMISSION",
                                    clueText = "Intercepted border-crossing clearance for ${att.name}.",
                                    assessment = "ACCEPT",
                                    cityName = att.currentLocation,
                                    attackerName = att.name
                                )
                            )
                            att.copy(permissionToCrossBorderApproved = true, state = "Clearance approved")
                        } else att
                    }
                    "Clearance approved", "Border crossed" -> {
                        if (att.currentLocation == config.targetCity) {
                            att.copy(state = "Permission to engage")
                        } else att
                    }
                    "Permission to engage" -> {
                        if (attackers.none { it.permissionToEngageApproved }) {
                            att.copy(permissionToEngageApproved = true, state = "Attack initiated")
                        } else att
                    }
                    "Attack initiated" -> {
                        if (att.currentLocation == config.targetCity) {
                            clues.add(
                                Clue(
                                    turnDiscovered = turn,
                                    source = "STRIKE_EXECUTED",
                                    clueText = "TARGET STRIKE EXECUTED at ${config.targetCity}!",
                                    assessment = "ACCEPT",
                                    cityName = config.targetCity,
                                    attackerName = att.name
                                )
                            )
                            att.copy(state = "Exfiltration")
                        } else att
                    }
                    else -> att
                }
            }

            // Pathfinding & Movement
            if (!skipMove && att.healingTurnsRemaining <= 0) {
                val dest = when {
                    att.state == "Exfiltration" -> hostileNodes.firstOrNull() ?: att.currentLocation
                    !att.financeCollected && att.requestedFinanceCity != null -> att.requestedFinanceCity!!
                    !att.logisticsCollected && att.requestedLogisticsCity != null -> att.requestedLogisticsCity!!
                    !att.handoverCompleted && att.handoverCity != null -> att.handoverCity!!
                    else -> config.targetCity.ifBlank { att.currentLocation }
                }

                if (dest != att.currentLocation) {
                    val nextCity = findOptimalNextNode(
                        from = att.currentLocation,
                        dest = dest,
                        canCrossBorder = att.permissionToCrossBorderApproved,
                        turnsRemaining = turnsRemaining,
                        nodeMap = nodeMap,
                        hostilePatrols = hostilePatrols,
                        surprisePatrols = surprisePatrols,
                        resources = resources,
                        cityHeat = cityHeat
                    )
                    if (nextCity != null && nextCity != att.currentLocation) {
                        val destHasSh = safehouses.any { it.cityNode == nextCity && it.ownerFaction == "HOSTILE" }
                        if (!destHasSh) {
                            // Pre-build safehouse at next step if allowed
                            val nextHome = nodeMap[nextCity]?.territory == "HOME_TERRITORY"
                            val curHomeSh = safehouses.count {
                                it.ownerFaction == "HOSTILE" && nodeMap[it.cityNode]?.territory == "HOME_TERRITORY"
                            }
                            if ((!nextHome || curHomeSh < 6) && attackerBudgetRef() >= 50_000L) {
                                setAttackerBudget(attackerBudgetRef() - 50_000L)
                                safehouses.add(
                                    Safehouse(
                                        cityNode = nextCity,
                                        ownerFaction = "HOSTILE",
                                        origin = "DEPLOYED",
                                        safehouseCode = (100 + Random.nextInt(900)).toString(),
                                        subLocality = nodeMap[nextCity]?.places?.randomOrNull() ?: "Forward Post",
                                        attackerName = att.name
                                    )
                                )
                            }
                        } else {
                            val crossingBorder = nodeMap[att.currentLocation]?.territory != nodeMap[nextCity]?.territory
                            var blocked = false
                            if (crossingBorder) {
                                val hasCheckpoint = resources.any { it.type == "TRANSIT_CHECKPOINT" && it.cityNode == nextCity }
                                if (hasCheckpoint && Random.nextInt(100) < 80) {
                                    att = att.copy(eliminated = true, state = "Eliminated")
                                    clues.add(
                                        Clue(
                                            turnDiscovered = turn,
                                            source = "BORDER_INCIDENT",
                                            clueText = "Operative neutralized at transit checkpoint in $nextCity!",
                                            assessment = "ACCEPT",
                                            cityName = nextCity
                                        )
                                    )
                                    animEvents.add(TurnAnimEvent("COMBAT", toCity = nextCity, outcome = "COMBAT_VICTORY"))
                                    blocked = true
                                } else {
                                    val hasGuard = resources.any { it.type == "BORDER_GUARD" && it.cityNode == nextCity }
                                    if (hasGuard) {
                                        val hasSat = resources.any { it.type == "SATELLITE" && it.cityNode == nextCity }
                                        val hasDrone = drones.any { it.status == "ACTIVE" && it.currentCity == nextCity }
                                        val blockChance = when {
                                            hasDrone -> 60
                                            hasSat -> 50
                                            else -> 40
                                        }
                                        if (Random.nextInt(100) < blockChance) {
                                            blocked = true
                                            animEvents.add(TurnAnimEvent("COMBAT", toCity = nextCity, outcome = "BORDER_INTERCEPTED"))
                                        }
                                    }
                                }
                            }
                            if (!blocked) {
                                val newState = if (crossingBorder && att.state == "Clearance approved") "Border crossed" else att.state
                                att = att.copy(currentLocation = nextCity, state = newState)
                                clues.add(
                                    Clue(
                                        turnDiscovered = turn + 5,
                                        turnOccurred = turn,
                                        source = "SUSPECT_RELOCATION",
                                        clueText = "Intelligence indicates ${att.name} moved through $nextCity on Turn $turn.",
                                        assessment = "ACCEPT",
                                        cityName = nextCity,
                                        attackerName = att.name
                                    )
                                )
                                if (att.state == "Exfiltration" && nextCity in hostileNodes) {
                                    onCompromised()
                                }
                            }
                        }
                    }
                }
            }

            attackers[i] = att
            onAnyEliminatedCheck()
        }
    }

    private fun findOptimalNextNode(
        from: String,
        dest: String,
        canCrossBorder: Boolean,
        turnsRemaining: Int,
        nodeMap: Map<String, ScenarioNode>,
        hostilePatrols: List<String>,
        surprisePatrols: List<String>,
        resources: List<ActiveResource>,
        cityHeat: Map<String, Int>
    ): String? {
        val current = nodeMap[from] ?: return null
        val fromTerritory = current.territory
        val candidates = current.connections.filter { connId ->
            val connNode = nodeMap[connId] ?: return@filter false
            canCrossBorder || connNode.territory == fromTerritory
        }
        if (candidates.isEmpty()) return null

        return candidates.minByOrNull { cand ->
            val dist = shortestDistance(cand, dest, nodeMap)
            if (turnsRemaining <= 5) {
                dist.toDouble()
            } else {
                var penalty = dist * 50.0
                if (cand in hostilePatrols) penalty += 1500.0
                if (cand in surprisePatrols) penalty += 600.0
                if (resources.any { it.cityNode == cand }) penalty += 150.0
                penalty += (cityHeat[cand] ?: 0) * 2.0
                penalty
            }
        }
    }

    private fun shortestDistance(start: String, target: String, nodeMap: Map<String, ScenarioNode>): Int {
        if (start == target) return 0
        val visited = mutableSetOf(start)
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(start to 0)
        while (queue.isNotEmpty()) {
            val (cur, d) = queue.removeFirst()
            for (next in nodeMap[cur]?.connections.orEmpty()) {
                if (next == target) return d + 1
                if (visited.add(next)) queue.add(next to d + 1)
            }
        }
        return 99
    }

    private fun relocateSurvivingAttacker(
        fromCity: String,
        nodeMap: Map<String, ScenarioNode>,
        safehouses: List<Safehouse>
    ): String {
        val hasAnotherSh = safehouses.any { it.cityNode == fromCity && it.ownerFaction == "HOSTILE" }
        if (hasAnotherSh) return fromCity
        val neighbors = nodeMap[fromCity]?.connections.orEmpty()
        return neighbors.firstOrNull { c ->
            safehouses.any { it.cityNode == c && it.ownerFaction == "HOSTILE" }
        } ?: neighbors.randomOrNull() ?: fromCity
    }

    private fun generateTurnClues(
        turn: Int,
        config: ScenarioConfigJson,
        plan: List<PlanStep>,
        attackers: List<AIAttacker>,
        agents: List<Agent>,
        resources: List<ActiveResource>,
        clues: MutableList<Clue>
    ) {
        if (turn >= 7) {
            val oldStep = plan.firstOrNull { it.turn == turn - 6 }
            oldStep?.attackerHistories?.filter { !it.eliminated }?.forEach { hist ->
                clues.add(
                    Clue(
                        turnDiscovered = turn,
                        turnOccurred = turn - 6,
                        source = "HISTORICAL_INTEL",
                        clueText = "CONFIRMED FOOTPRINT: ${hist.name} sighted in ${hist.location} on Turn ${turn - 6}.",
                        assessment = "ACCEPT",
                        cityName = hist.location,
                        attackerName = hist.name
                    )
                )
            }
        }

        val activeByCity = attackers.filter { !it.eliminated }.groupBy { it.currentLocation }
        val activeCities = activeByCity.keys
        agents.filter { it.cooldownRemaining <= 0 && it.currentCity != null }.forEach { ag ->
            val city = ag.currentCity!!
            if (ag.activeTask == "FIND_SUSPECT") {
                val present = activeByCity[city].orEmpty()
                present.forEach { att ->
                    clues.add(
                        Clue(
                            turnDiscovered = turn,
                            turnOccurred = turn,
                            source = "FIELD_AGENT_${ag.codename}",
                            clueText = "${ag.codename} confirmed ${att.name} presence in ${city.uppercase()}.",
                            assessment = "ACCEPT",
                            cityName = city,
                            discoveredByAgent = ag.codename,
                            attackerName = att.name
                        )
                    )
                    if (att.requestedFinanceCity == city && !att.financeCollected) {
                        clues.add(
                            Clue(
                                turnDiscovered = turn,
                                turnOccurred = turn,
                                source = "CONFIRMED_FINANCE",
                                clueText = "${ag.codename} uncovered financial sourcing by ${att.name} in ${city.uppercase()}.",
                                assessment = "ACCEPT",
                                cityName = city,
                                discoveredByAgent = ag.codename,
                                attackerName = att.name
                            )
                        )
                    }
                    if (att.requestedLogisticsCity == city && !att.logisticsCollected) {
                        clues.add(
                            Clue(
                                turnDiscovered = turn,
                                turnOccurred = turn,
                                source = "CONFIRMED_LOGISTICS",
                                clueText = "${ag.codename} uncovered logistics sourcing by ${att.name} in ${city.uppercase()}.",
                                assessment = "ACCEPT",
                                cityName = city,
                                discoveredByAgent = ag.codename,
                                attackerName = att.name
                            )
                        )
                    }
                }
            } else if (ag.activeTask == "UNCOVER_SAFEHOUSE") {
                val matchedAttacker = activeByCity[city]?.firstOrNull()
                if (matchedAttacker != null) {
                    clues.add(
                        Clue(
                            turnDiscovered = turn,
                            turnOccurred = turn,
                            source = "FIELD_AGENT_${ag.codename}",
                            clueText = "Chatter & movement detected in ${city.uppercase()} by ${ag.codename}.",
                            assessment = "UNASSESSED",
                            cityName = city,
                            discoveredByAgent = ag.codename,
                            attackerName = matchedAttacker.name
                        )
                    )
                }
            }
        }

        resources.forEach { res ->
            val matchedAttacker = activeByCity[res.cityNode]?.firstOrNull()
            if (matchedAttacker != null && res.type in setOf("CCTV", "SATELLITE", "PHONE_TAP")) {
                clues.add(
                    Clue(
                        turnDiscovered = turn,
                        turnOccurred = turn,
                        source = "${res.type}_SCAN",
                        clueText = "Visual match confirmed for target ${matchedAttacker.name} in ${res.cityNode.uppercase()} ${res.type.lowercase()} logs.",
                        assessment = "ACCEPT",
                        cityName = res.cityNode,
                        attackerName = matchedAttacker.name
                    )
                )
            }
        }
    }

    private fun tickAttackerMilestones(
        attackers: MutableList<AIAttacker>,
        activeDecoys: MutableList<ActiveDecoy>,
        secureShTurns: MutableMap<String, Int>
    ) {
        for (i in attackers.indices) {
            var a = attackers[i]
            if (a.eliminated) continue
            if (a.financeCollectionTurnsRemaining > 0) a = a.copy(financeCollectionTurnsRemaining = a.financeCollectionTurnsRemaining - 1)
            if (a.logisticsCollectionTurnsRemaining > 0) a = a.copy(logisticsCollectionTurnsRemaining = a.logisticsCollectionTurnsRemaining - 1)
            if (a.handoverTurnsRemaining > 0 && a.currentLocation == a.handoverCity) {
                a = a.copy(handoverTurnsRemaining = a.handoverTurnsRemaining - 1)
            }
            if (a.healingTurnsRemaining > 0) {
                val rem = a.healingTurnsRemaining - 1
                a = if (rem <= 0) {
                    a.copy(healingTurnsRemaining = 0, state = "Healing_Recovered")
                } else {
                    a.copy(healingTurnsRemaining = rem)
                }
            }
            attackers[i] = a
        }

        val decIter = activeDecoys.iterator()
        while (decIter.hasNext()) {
            val d = decIter.next()
            val idx = activeDecoys.indexOf(d)
            if (d.turnsRemaining - 1 <= 0) decIter.remove()
            else if (idx >= 0) activeDecoys[idx] = d.copy(turnsRemaining = d.turnsRemaining - 1)
        }
        secureShTurns.keys.toList().forEach { k ->
            val v = (secureShTurns[k] ?: 0) - 1
            if (v <= 0) secureShTurns.remove(k) else secureShTurns[k] = v
        }
    }

    private fun rollPatrols(
        turn: Int,
        nodes: List<ScenarioNode>,
        cityHeat: Map<String, Int>,
        sweepCooldowns: Map<String, Int>
    ): Pair<List<String>, List<String>> {
        val eligible = nodes.filter { it.territory == "HOSTILE_TERRITORY" && (sweepCooldowns[it.id] ?: 0) <= 0 }
        val highHeat = eligible.filter { (cityHeat[it.id] ?: 0) > 50 }.map { it.id }
        val warned = if (highHeat.isNotEmpty()) {
            highHeat.take(2)
        } else {
            val chance = when {
                turn <= 8 -> 20
                turn <= 16 -> 40
                else -> 60
            }
            if (Random.nextInt(100) < chance) eligible.shuffled().take(1).map { it.id } else emptyList()
        }
        val surpriseChance = when {
            turn <= 8 -> 15
            turn <= 16 -> 30
            else -> 45
        }
        val surprise = if (Random.nextInt(100) < surpriseChance) {
            eligible.filter { it.id !in warned }.shuffled().take(1).map { it.id }
        } else emptyList()
        return warned to surprise
    }

    private fun applyDefenderVictoryStatus(clues: List<Clue>): String {
        val strikeHappened = clues.any { it.source == "STRIKE_EXECUTED" || "TARGET STRIKE EXECUTED" in it.clueText }
        return if (strikeHappened) "PARTIAL_DEFENDER_VICTORY" else "SUCCESS"
    }

    fun calculateScoreBreakdown(state: GameState, startingBudget: Long): ScoreBreakdown {
        val turnScore = (30.0 * max(0, state.maxTurns - state.currentTurn) / max(1, state.maxTurns)).roundToInt()
        val personnelScore = (35.0 * min(1.0, (state.agents.size * 2.0 + state.tacticalTeams.size) / 11.0)).roundToInt()
        val budgetScore = (25.0 * min(1.0, max(0L, state.budget).toDouble() / max(1L, startingBudget))).roundToInt()
        val qualityScore = if (state.status == "SUCCESS") 10 else 5
        val total = min(100, turnScore + personnelScore + budgetScore + qualityScore)
        val agentsLost = max(0, 4 - state.agents.size)
        return ScoreBreakdown(
            totalScore = total,
            turnScore = turnScore,
            personnelScore = personnelScore,
            budgetScore = budgetScore,
            victoryQualityScore = qualityScore,
            turnsUsed = state.currentTurn,
            maxTurns = state.maxTurns,
            agentsLost = agentsLost,
            budgetRemaining = state.budget,
            outcome = state.status
        )
    }

    fun calculateScore(state: GameState, startingBudget: Long): Int =
        calculateScoreBreakdown(state, startingBudget).totalScore

    fun generateHints(state: GameState): List<TacticalHint> {
        val hints = mutableListOf<TacticalHint>()
        if (state.hostilePatrolCities.isNotEmpty()) {
            hints.add(
                TacticalHint(
                    category = "SECURITY SWEEP",
                    title = "EVACUATE WARNED SECTORS",
                    body = "Hostile sweeps imminent in ${state.hostilePatrolCities.joinToString(", ") { it.uppercase() }}. Relocate agents and teams immediately.",
                    priority = 0
                )
            )
        }
        if (state.agents.any { it.activeTask == "FIND_SUSPECT" }) {
            hints.add(
                TacticalHint(
                    category = "EARLY GAME",
                    title = "STATION FIELD AGENTS FOR INTEL",
                    body = "Keep Field Agents stationed at safehouse cities with UNCOVER_SAFEHOUSE or FIND_SUSPECT to expose hostile cells.",
                    priority = 1
                )
            )
        }
        hints.add(
            TacticalHint(
                category = "TACTICAL COMBAT COVER",
                title = "POSITION TACTICAL TEAMS",
                body = "Position Tactical Teams at friendly safehouses to repel AI Attacker raids with ambush efficiency.",
                priority = 2
            )
        )
        hints.add(
            TacticalHint(
                category = "BUDGET",
                title = "WATCH YOUR BUDGET",
                body = "Prioritise one hostile safehouse ($40K) and one CCTV ($30K) or Drone Recon ($15K) early.",
                priority = 2
            )
        )
        return hints.sortedBy { it.priority }
    }
}
