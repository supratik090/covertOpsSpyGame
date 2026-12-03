package com.spygame.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spygame.compose.data.model.ScenarioConfigJson
import com.spygame.compose.engine.AIAttacker
import com.spygame.compose.engine.Clue
import com.spygame.compose.engine.GameState
import com.spygame.compose.ui.theme.BgCard
import com.spygame.compose.ui.theme.BgPrimary
import com.spygame.compose.ui.theme.BgSurface
import com.spygame.compose.ui.theme.BorderSubtle
import com.spygame.compose.ui.theme.CyanAccent
import com.spygame.compose.ui.theme.GreenAccent
import com.spygame.compose.ui.theme.RedAccent
import com.spygame.compose.ui.theme.TextMuted
import com.spygame.compose.ui.theme.TextPrimary

private val THREAT_STAGES = listOf(
    "Resources\ngathering",
    "Permit to\ncross\nborder",
    "Cross\nborder",
    "Strike"
)

@Composable
fun DossierView(
    scenario: ScenarioConfigJson,
    gameState: GameState
) {
    val nodeMap = remember(scenario) { scenario.nodes.associateBy { it.id } }
    val visibleClues = remember(gameState.discoveredClues, gameState.currentTurn) {
        gameState.discoveredClues.filter { it.turnDiscovered <= gameState.currentTurn }
    }

    var selectedAttackerName by remember(gameState.aiAttackers) {
        mutableStateOf(gameState.aiAttackers.firstOrNull()?.name.orEmpty())
    }

    fun cluesForAttacker(att: AIAttacker): List<Clue> {
        return visibleClues.filter { clue ->
            clue.attackerName == att.name ||
                (clue.attackerName == null && (att.name in clue.clueText || clue.cityName == att.currentLocation))
        }
    }

    val selectedAttacker = gameState.aiAttackers.firstOrNull { it.name == selectedAttackerName }
        ?: gameState.aiAttackers.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Column {
            Text(
                text = "Dossier",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = CyanAccent
            )
            Text(
                text = "Tap a suspect to see their details below.",
                fontSize = 12.sp,
                color = TextMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Compact Horizontal Suspect Pill Cards
        if (gameState.aiAttackers.size <= 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                gameState.aiAttackers.forEachIndexed { idx, attacker ->
                    SuspectPillCard(
                        attacker = attacker,
                        clueCount = cluesForAttacker(attacker).size,
                        isSelected = attacker.name == selectedAttacker?.name,
                        variantIndex = idx,
                        onClick = { selectedAttackerName = attacker.name },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(gameState.aiAttackers) { attacker ->
                    val idx = gameState.aiAttackers.indexOf(attacker)
                    SuspectPillCard(
                        attacker = attacker,
                        clueCount = cluesForAttacker(attacker).size,
                        isSelected = attacker.name == selectedAttacker?.name,
                        variantIndex = idx,
                        onClick = { selectedAttackerName = attacker.name },
                        modifier = Modifier.width(114.dp)
                    )
                }
            }
        }

        // Selected Subject of Investigation Detail Card
        if (selectedAttacker != null) {
            val attClues = cluesForAttacker(selectedAttacker)
            val (stageIdx, stageLabel) = resolveThreatStage(selectedAttacker.state, selectedAttacker.eliminated)
            val stageColor = if (selectedAttacker.eliminated) GreenAccent else RedAccent
            val lastSeenRaw = attClues.maxByOrNull { it.turnOccurred ?: it.turnDiscovered }?.cityName
            val lastSeenLabel = lastSeenRaw?.let { cityId ->
                cleanDossierCity(nodeMap[cityId]?.name ?: cityId)
            } ?: "Unknown"

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = stageColor.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, stageColor.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Subject header
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SuspectPortraitBox(
                            variantIndex = gameState.aiAttackers.indexOfFirst { it.name == selectedAttacker.name }.coerceAtLeast(0),
                            showDot = !selectedAttacker.eliminated,
                            dotColor = stageColor,
                            borderColor = stageColor.copy(alpha = 0.7f),
                            size = 48.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Subject of investigation",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                            Text(
                                text = selectedAttacker.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                    }

                    // Threat stage + 4-segment progress bar
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Threat stage", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                            Text(stageLabel, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = stageColor)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            THREAT_STAGES.forEachIndexed { idx, label ->
                                val active = idx <= stageIdx
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(if (active) stageColor else BorderSubtle)
                                    )
                                    Text(
                                        text = label,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        lineHeight = 11.sp,
                                        color = if (active) stageColor else TextMuted
                                    )
                                }
                            }
                        }
                    }

                    // Status & Last seen rows
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text("Status: ", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextMuted)
                            Text(selectedAttacker.state, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextPrimary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row {
                                Text("Last seen: ", fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextMuted)
                                Text(lastSeenLabel, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = TextPrimary)
                            }
                            Text(
                                text = "${attClues.size} intel ${if (attClues.size == 1) "entry" else "entries"}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            // Movement Timeline
            Text(
                text = "Movement timeline",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.padding(top = 4.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                for (turn in gameState.currentTurn downTo 1) {
                    val turnClues = attClues.filter { (it.turnOccurred ?: it.turnDiscovered) == turn }
                    if (turnClues.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .border(1.dp, BorderSubtle, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("$turn", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = TextMuted)
                            }
                            Text(
                                text = "Turn $turn · no intel",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    } else {
                        turnClues.forEach { clue ->
                            val cityLabel = cleanDossierCity(nodeMap[clue.cityName]?.name ?: clue.cityName)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .border(1.5.dp, RedAccent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("$turn", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RedAccent)
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Turn $turn",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextPrimary
                                        )
                                        if (cityLabel.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = GreenAccent.copy(alpha = 0.10f),
                                                border = BorderStroke(1.dp, GreenAccent.copy(alpha = 0.6f))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = GreenAccent, modifier = Modifier.size(11.dp))
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(cityLabel, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = GreenAccent)
                                                }
                                            }
                                        }
                                    }

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(6.dp),
                                        color = BgCard,
                                        border = BorderStroke(1.dp, BorderSubtle)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = clue.source.replace('_', ' '),
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                color = RedAccent
                                            )
                                            Text(
                                                text = clue.clueText,
                                                fontSize = 13.sp,
                                                color = TextPrimary,
                                                lineHeight = 18.sp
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

@Composable
private fun SuspectPillCard(
    attacker: AIAttacker,
    clueCount: Int,
    isSelected: Boolean,
    variantIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = when {
        attacker.eliminated -> GreenAccent
        isSelected -> RedAccent
        clueCount > 0 -> RedAccent
        else -> TextMuted
    }
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) RedAccent.copy(alpha = 0.08f) else BgCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) RedAccent.copy(alpha = 0.85f) else BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            SuspectPortraitBox(
                variantIndex = variantIndex,
                showDot = !attacker.eliminated,
                dotColor = if (attacker.eliminated) GreenAccent else RedAccent,
                borderColor = if (isSelected) RedAccent.copy(alpha = 0.7f) else BorderSubtle,
                size = 44.dp
            )
            Text(
                text = attackerInitials(attacker.name),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    attacker.eliminated -> GreenAccent
                    isSelected -> RedAccent
                    else -> TextPrimary
                }
            )
            Text(
                text = if (attacker.eliminated) "Neutralized" else attacker.state,
                fontSize = 10.sp,
                color = if (isSelected) RedAccent else TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = if (clueCount > 0) accentColor.copy(alpha = 0.1f) else BgSurface,
                border = BorderStroke(1.dp, if (clueCount > 0) accentColor.copy(alpha = 0.7f) else BorderSubtle)
            ) {
                Text(
                    text = "$clueCount intel",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = if (clueCount > 0) accentColor else TextMuted,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun SuspectPortraitBox(
    variantIndex: Int,
    showDot: Boolean,
    dotColor: Color,
    borderColor: Color,
    size: androidx.compose.ui.unit.Dp = 44.dp
) {
    val bgTint = when (variantIndex % 3) {
        0 -> Color(0xFF2B181A)
        1 -> Color(0xFF2A1D17)
        else -> Color(0xFF261E14)
    }
    Box(modifier = Modifier.size(size)) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(8.dp))
                .background(bgTint)
                .border(1.dp, borderColor, RoundedCornerShape(8.dp))
        ) {
            val w = this.size.width
            val h = this.size.height
            // Shoulders
            drawOval(
                color = Color(0xFF141E28),
                topLeft = Offset(w * 0.18f, h * 0.60f),
                size = Size(w * 0.64f, h * 0.50f)
            )
            // Hair / cap
            drawCircle(
                color = if (variantIndex % 2 == 0) Color(0xFF2C221E) else Color(0xFF1C232D),
                radius = w * 0.19f,
                center = Offset(w * 0.50f, h * 0.36f)
            )
            // Face
            drawCircle(
                color = Color(0xFFD5A982),
                radius = w * 0.16f,
                center = Offset(w * 0.50f, h * 0.40f)
            )
            // Mask / visor for operatives 0 and 2
            if (variantIndex % 2 == 0) {
                drawRoundRect(
                    color = Color(0xFF161D26),
                    topLeft = Offset(w * 0.34f, h * 0.35f),
                    size = Size(w * 0.32f, h * 0.085f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

@Composable
private fun InitialsBox(
    initials: String,
    showDot: Boolean,
    dotColor: Color,
    size: androidx.compose.ui.unit.Dp = 38.dp
) {
    Box(modifier = Modifier.size(size)) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(6.dp),
            color = BgSurface,
            border = BorderStroke(1.dp, BorderSubtle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    fontFamily = FontFamily.Monospace,
                    fontSize = if (size > 40.dp) 15.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }
        }
        if (showDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
    }
}

private fun attackerInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
        parts.size == 1 -> parts.first().take(2).uppercase()
        else -> "??"
    }
}

private fun resolveThreatStage(state: String, eliminated: Boolean): Pair<Int, String> {
    if (eliminated) return 3 to "Eliminated"
    return when (state) {
        "Permission to cross border", "Clearance approved" -> 1 to "Permit to cross border"
        "Border crossed" -> 2 to "Cross border"
        "Permission to engage", "Attack initiated", "Exfiltration" -> 3 to "Strike"
        else -> 0 to "Resources gathering"
    }
}

private fun cleanDossierCity(rawName: String): String {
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
