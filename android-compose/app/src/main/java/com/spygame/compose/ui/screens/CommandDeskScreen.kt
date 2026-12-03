package com.spygame.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spygame.compose.data.db.GameSessionEntity
import com.spygame.compose.data.db.ScenarioEntity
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
import java.util.Locale

@Composable
fun CommandDeskScreen(
    scenarios: List<ScenarioEntity>,
    activeSessions: List<GameSessionEntity>,
    totalScore: Int,
    globalRank: Int? = null,
    onStartCampaign: (ScenarioEntity) -> Unit,
    onResumeCampaign: (GameSessionEntity) -> Unit,
    onAbandonCampaign: (GameSessionEntity) -> Unit,
    onStartTutorial: () -> Unit,
    onLogout: () -> Unit
) {
    var selectedScenarioId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(scenarios) {
        if (selectedScenarioId == null && scenarios.isNotEmpty()) {
            selectedScenarioId = scenarios.first().scenarioId
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        // Subtle tactical grid background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 40.dp.toPx()
            val gridColor = CyanAccent.copy(alpha = 0.035f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shadow Protocol",
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        color = CyanAccent
                    )
                    Text(
                        text = "Command desk · Operations center",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onStartTutorial() },
                        shape = RoundedCornerShape(8.dp),
                        color = BgSurface,
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.HelpOutline,
                                contentDescription = "Tutorial",
                                tint = TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { onLogout() },
                        shape = RoundedCornerShape(8.dp),
                        color = BgSurface,
                        border = BorderStroke(1.dp, RedAccent.copy(alpha = 0.55f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Logout",
                                tint = RedAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Global rank & Career score split card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp),
                shape = RoundedCornerShape(8.dp),
                color = BgSurface,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Global rank",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                        Text(
                            text = if (globalRank != null) "#$globalRank" else "--",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(),
                        thickness = 1.dp,
                        color = BorderSubtle
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Career score",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = AmberAccent,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 26.sp
                                    )
                                ) {
                                    append("$totalScore")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = AmberAccent.copy(alpha = 0.85f),
                                        fontSize = 13.sp
                                    )
                                ) {
                                    append("  pts")
                                }
                            },
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tutorial Banner Card (matching mockup)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = CyanAccent.copy(alpha = 0.06f),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "New here? Learn the basics",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "A 2 minute walkthrough of your first turn.",
                                fontSize = 11.sp,
                                color = TextMuted,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Button(
                        onClick = { onStartTutorial() },
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
                    ) {
                        Text("Start", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Scrollable list of Active Campaigns + Available Campaigns
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (activeSessions.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Active campaigns",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GreenAccent
                            )
                            Text(
                                text = "${activeSessions.size} in progress",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }

                    items(activeSessions, key = { it.sessionId }) { session ->
                        ActiveCampaignCard(
                            session = session,
                            onResume = { onResumeCampaign(session) },
                            onAbandon = { onAbandonCampaign(session) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Choose a campaign",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "${scenarios.size} available",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }

                items(scenarios, key = { it.scenarioId }) { scenario ->
                    val isSelected = scenario.scenarioId == selectedScenarioId
                    val existingSession = activeSessions.firstOrNull { it.scenarioId == scenario.scenarioId }
                    CampaignCard(
                        scenario = scenario,
                        isSelected = isSelected,
                        existingSession = existingSession,
                        onSelect = { selectedScenarioId = scenario.scenarioId },
                        onStart = { onStartCampaign(scenario) },
                        onResume = { existingSession?.let(onResumeCampaign) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveCampaignCard(
    session: GameSessionEntity,
    onResume: () -> Unit,
    onAbandon: () -> Unit
) {
    BracketCard(
        bracketColor = GreenAccent,
        borderColor = GreenAccent.copy(alpha = 0.45f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = session.scenarioTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "TURN ${session.currentTurn}/${session.maxTurns}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GreenAccent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Role: ${session.playerRole}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = TextMuted
                )
                Text(
                    text = formatBudgetShort(session.budget),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GreenAccent,
                        contentColor = BgPrimary
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Resume", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                OutlinedButton(
                    onClick = onAbandon,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, RedAccent.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RedAccent)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Abandon", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun CampaignCard(
    scenario: ScenarioEntity,
    isSelected: Boolean,
    existingSession: GameSessionEntity?,
    onSelect: () -> Unit,
    onStart: () -> Unit,
    onResume: () -> Unit
) {
    BracketCard(
        bracketColor = if (isSelected) CyanAccent else TextMuted.copy(alpha = 0.6f),
        borderColor = if (isSelected) CyanAccent.copy(alpha = 0.55f) else BorderSubtle,
        modifier = Modifier.clickable { onSelect() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = scenario.title,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Attacking vs Defending row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Attacking",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                    Text(
                        text = scenario.attackingCountry.ifBlank { "Unknown" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AmberAccent,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Icon(
                    imageVector = Icons.Default.CompareArrows,
                    contentDescription = "vs",
                    tint = TextMuted,
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .size(18.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Defending",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                    Text(
                        text = scenario.defendingCountry.ifBlank { "Unknown" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = CyanAccent,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BorderSubtle, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Budget row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budget",
                    fontSize = 12.sp,
                    color = TextMuted
                )
                Text(
                    text = formatBudgetShort(scenario.startingBudget),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            if (isSelected) {
                Spacer(modifier = Modifier.height(14.dp))
                if (existingSession != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onResume,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GreenAccent,
                                contentColor = BgPrimary
                            )
                        ) {
                            Text(
                                text = "Resume (T${existingSession.currentTurn})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                        OutlinedButton(
                            onClick = onStart,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, CyanAccent),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CyanAccent)
                        ) {
                            Text(
                                text = "New campaign",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanAccent,
                            contentColor = BgPrimary
                        )
                    ) {
                        Text(
                            text = "Start campaign",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BracketCard(
    bracketColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(BgCard, RoundedCornerShape(4.dp))
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(4.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor)
        ) {
            content()
        }
        // L-shaped corner brackets
        Canvas(modifier = Modifier.matchParentSize()) {
            val len = 10.dp.toPx()
            val stroke = 2.dp.toPx()
            // Top-left
            drawLine(bracketColor, Offset(0f, 0f), Offset(len, 0f), stroke)
            drawLine(bracketColor, Offset(0f, 0f), Offset(0f, len), stroke)
            // Top-right
            drawLine(bracketColor, Offset(size.width - len, 0f), Offset(size.width, 0f), stroke)
            drawLine(bracketColor, Offset(size.width, 0f), Offset(size.width, len), stroke)
            // Bottom-left
            drawLine(bracketColor, Offset(0f, size.height), Offset(len, size.height), stroke)
            drawLine(bracketColor, Offset(0f, size.height - len), Offset(0f, size.height), stroke)
            // Bottom-right
            drawLine(bracketColor, Offset(size.width - len, size.height), Offset(size.width, size.height), stroke)
            drawLine(bracketColor, Offset(size.width, size.height - len), Offset(size.width, size.height), stroke)
        }
    }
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
