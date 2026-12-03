package com.spygame.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.spygame.compose.data.model.ScenarioConfigJson
import com.spygame.compose.engine.EndTurnReportData
import com.spygame.compose.engine.GameEngine
import com.spygame.compose.engine.GameState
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
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GameOverModal(
    scenario: ScenarioConfigJson,
    gameState: GameState,
    lastTurnReport: EndTurnReportData?,
    onExtendOperation: () -> Unit,
    onConfirmAndReturn: () -> Unit
) {
    val isFullSuccess = gameState.status == "SUCCESS"
    val isPartialSuccess = gameState.status == "PARTIAL_DEFENDER_VICTORY"
    val isDefenderWin = isFullSuccess || isPartialSuccess

    val titleColor = when {
        isFullSuccess -> GreenAccent
        isPartialSuccess -> AmberAccent
        else -> RedAccent
    }
    val titleText = when {
        isFullSuccess -> "FULL DEFENDER VICTORY"
        isPartialSuccess -> "PARTIAL DEFENDER VICTORY"
        else -> "OPERATION COMPROMISED"
    }

    val allNeutralized = gameState.aiAttackers.isNotEmpty() && gameState.aiAttackers.all { it.eliminated }
    val subtitleText = when {
        isFullSuccess && allNeutralized ->
            "All threat agents neutralized prior to any target strike. Target cell fully dismantled and national security preserved."
        isFullSuccess ->
            "Operation successfully defended. Threat cell failed to execute target strike prior to turn deadline. Sector secured."
        isPartialSuccess ->
            "Target strike was executed in friendly territory, but all hostile threat agents were subsequently neutralized by Defender forces."
        else ->
            "The target attack was executed and hostile operatives exfiltrated. Intelligence gaps allowed the cell to complete their mission."
    }

    val scoreBreakdown = remember(gameState, scenario.startingBudget) {
        if (isDefenderWin) GameEngine.calculateScoreBreakdown(gameState, scenario.startingBudget) else null
    }

    val finalItems = remember(lastTurnReport) {
        lastTurnReport?.let { r -> r.strikeEvents + r.combatOps + r.newExposedHostileSH }.orEmpty()
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f))
                .padding(horizontal = 18.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = BgSurface,
                border = BorderStroke(1.5.dp, if (isDefenderWin) CyanAccent.copy(alpha = 0.5f) else RedAccent.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Top accent bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, titleColor, Color.Transparent)
                                )
                            )
                    )

                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Hero Icon Circle
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(titleColor.copy(alpha = 0.12f))
                                .border(2.dp, titleColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isDefenderWin) Icons.Default.Shield else Icons.Default.Warning,
                                contentDescription = null,
                                tint = titleColor,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Debrief Header & Title
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "OPERATION DEBRIEF · ${scenario.scenarioId.replace('_', ' ').uppercase()}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                letterSpacing = 1.5.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = titleText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = titleColor,
                                textAlign = TextAlign.Center
                            )
                        }

                        Text(
                            text = subtitleText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )

                        // 100-Point Performance Score Breakdown
                        if (scoreBreakdown != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = CyanAccent.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "PERFORMANCE RATING",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = CyanAccent
                                            )
                                        }
                                        Text(
                                            text = "${scoreBreakdown.totalScore} / 100 PTS",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = GreenAccent
                                        )
                                    }

                                    HorizontalDivider(color = CyanAccent.copy(alpha = 0.2f))

                                    ScoreRow("TURN EFFICIENCY (${scoreBreakdown.turnsUsed}/${scoreBreakdown.maxTurns})", "+${scoreBreakdown.turnScore} / 30")
                                    ScoreRow("PERSONNEL (${scoreBreakdown.agentsLost} agents lost)", "+${scoreBreakdown.personnelScore} / 35")
                                    val formattedBudget = NumberFormat.getNumberInstance(Locale.US).format(scoreBreakdown.budgetRemaining)
                                    ScoreRow("BUDGET ($$formattedBudget)", "+${scoreBreakdown.budgetScore} / 25")
                                    ScoreRow(
                                        "VICTORY QUALITY (${if (scoreBreakdown.outcome == "SUCCESS") "FULL" else "PARTIAL"})",
                                        "+${scoreBreakdown.victoryQualityScore} / 10"
                                    )
                                }
                            }
                        }

                        // Final Turn Combat & Resolution Summary
                        if (finalItems.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = BgCard,
                                border = BorderStroke(1.dp, if (isDefenderWin) CyanAccent.copy(alpha = 0.35f) else RedAccent.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "FINAL TURN RESOLUTION (TURN ${gameState.currentTurn})",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDefenderWin) CyanAccent else RedAccent
                                    )
                                    finalItems.take(5).forEach { item ->
                                        Text(
                                            text = "• ${item.message}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = TextPrimary,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Hostile Cell Status
                        if (gameState.aiAttackers.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = BgCard,
                                border = BorderStroke(1.dp, BorderSubtle)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "HOSTILE CELL STATUS",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        color = TextMuted
                                    )
                                    gameState.aiAttackers.forEach { att ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = att.name,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = if (att.eliminated) "NEUTRALIZED" else "ACTIVE / ESCAPED",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (att.eliminated) GreenAccent else RedAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Action Buttons
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isFullSuccess) {
                                OutlinedButton(
                                    onClick = onExtendOperation,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, GreenAccent),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenAccent)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "EXTEND OPERATION (+10 TURNS & $1M)",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Button(
                                onClick = onConfirmAndReturn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDefenderWin) CyanAccent else RedAccent,
                                    contentColor = if (isDefenderWin) BgPrimary else Color.White
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isFullSuccess) "END OPERATION & RETURN" else "RETURN TO COMMAND DESK",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
        Text(text = value, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyanAccent)
    }
}
