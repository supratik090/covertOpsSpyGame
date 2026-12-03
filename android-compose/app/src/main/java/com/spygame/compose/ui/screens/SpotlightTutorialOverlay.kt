package com.spygame.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spygame.compose.ui.theme.AmberAccent
import com.spygame.compose.ui.theme.BgCard
import com.spygame.compose.ui.theme.BgPrimary
import com.spygame.compose.ui.theme.BgSurface
import com.spygame.compose.ui.theme.BorderSubtle
import com.spygame.compose.ui.theme.CyanAccent
import com.spygame.compose.ui.theme.RedAccent
import com.spygame.compose.ui.theme.TextMuted
import com.spygame.compose.ui.theme.TextPrimary

const val TOTAL_TUTORIAL_STEPS = 10

@Composable
fun SpotlightTutorialOverlay(
    stepIndex: Int,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onSkip: () -> Unit
) {
    val cardAlignment = when (stepIndex) {
        2, 5 -> Alignment.TopCenter // Step 3 (Resources) & Step 6 (Drones) keep bottom target area visible
        4 -> Alignment.BottomCenter // Step 5 (Sweep warning) shows warning banner above
        7, 8 -> Alignment.BottomCenter // Step 8 (Dossier) & Step 9 (Hints) sit near bottom tab bar
        else -> Alignment.Center
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { /* consume background taps while tutorial is open */ }
            .padding(horizontal = 18.dp, vertical = 74.dp)
    ) {
        Surface(
            modifier = Modifier
                .align(cardAlignment)
                .fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = BgSurface,
            border = BorderStroke(1.5.dp, CyanAccent)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Segmented 10-step progress bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    repeat(TOTAL_TUTORIAL_STEPS) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (idx <= stepIndex) CyanAccent else BorderSubtle)
                        )
                    }
                }

                Text(
                    text = "Step ${stepIndex + 1} of $TOTAL_TUTORIAL_STEPS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = CyanAccent
                )

                when (stepIndex) {
                    0 -> {
                        Text("Your mission", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "Enemy attackers are heading for your capital. Find where they hide, neutralize them, and stop each one before it strikes.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                        Text("Each attacker moves through four stages", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = TextMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StagePill("Gather\nresources", TextMuted, BorderSubtle, Modifier.weight(1f))
                            Text("›", color = TextMuted, fontSize = 14.sp)
                            StagePill("Border\npermit", AmberAccent, AmberAccent.copy(alpha = 0.6f), Modifier.weight(1f))
                            Text("›", color = TextMuted, fontSize = 14.sp)
                            StagePill("Cross\nborder", AmberAccent, AmberAccent.copy(alpha = 0.6f), Modifier.weight(1f))
                            Text("›", color = TextMuted, fontSize = 14.sp)
                            StagePill("Strike", RedAccent, RedAccent.copy(alpha = 0.6f), Modifier.weight(1f))
                        }
                    }

                    1 -> {
                        Text("Inspect any city", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "Tap any city node on the Tactical map to open its Tactical Report. Red diamonds are hostile, cyan circles are friendly, and the amber triangle is your target.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                    }

                    2 -> {
                        Text("Find the enemy", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "Three ways to locate enemy attackers:\n• Resources tab: Build surveillance like CCTV ($30K), Wire tap ($20K), Phone tap ($20K), or Satellite ($50K).\n• Agents tab: Assign an Agent to Gather intelligence to detect attackers, finance, and logistics in that city.\n• Dossier tab: Check confirmed enemy intel and movement timelines.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                        HighlightBox {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Surveillance · Gather Intel · Dossier", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = CyanAccent)
                                Text("$20K–$50K", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = AmberAccent)
                            }
                        }
                    }

                    3 -> {
                        Text("Uncover safehouses", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "You need to reveal hidden enemy safehouses (#Code) before you can attack them:\n• Agents tab: Assign an Agent to Uncover safehouse (Gather intelligence does not uncover safehouses).\n• Drones tab: Dispatch a Drone on Recon ($20K) to scan sectors 1–2 hops away and expose safehouses safely.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                    }

                    4 -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(6.dp),
                            color = AmberAccent.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, CyanAccent)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("Hostile sweep warning", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = AmberAccent)
                                    Text("Move agents out before turn ends", fontSize = 11.sp, color = TextPrimary)
                                }
                            }
                        }
                        Text("Sweep warning", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "When a hostile sweep is announced for a city, move all your agents out via Move to connecting center before the turn ends or they will be captured.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                    }

                    5 -> {
                        Text("Attack Option 1: Drone Strike", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "Open a Drone Base city's Drones tab:\n1. Choose Action: Tap Recon ($20K) to expose safehouses, or Attack ($50K) to strike.\n2. Choose Target: Pick any city within 1–2 hops and tap Confirm.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                        HighlightBox {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.GpsFixed, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                Text("Drones → Attack ($50K) → Select Target", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = CyanAccent)
                            }
                        }
                    }

                    6 -> {
                        Text("Attack Option 2: Combat Team", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "Open a city's Agents tab and expand a Combat Team:\n• When an enemy safehouse is exposed, tap Launch combat raid (Free) to neutralize attackers.\n• In Friendly/Border cities, deploy Transit checkpoints ($80K), Lockdown ($100K), or Stop infiltration ($35K).",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                        HighlightBox {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = RedAccent, modifier = Modifier.size(16.dp))
                                Text("Agents → Combat Team → Launch combat raid", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = RedAccent)
                            }
                        }
                    }

                    7 -> {
                        Text("Check the dossier", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "The Dossier tab tracks every attacker's 4-stage progress, live status, last seen city, and turn-by-turn movement timeline.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                    }

                    8 -> {
                        Text("Objectives & Hints", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "Use Objectives to review your target VIP and briefing, and check Hints each turn for prioritized tactical advisories.",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                    }

                    else -> {
                        Text("Commit with End turn", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Text(
                            "All moves, builds, drone flights, and raids are staged until you tap End turn in the top bar. Watch the tactical animations and review the Turn Resolution Report!",
                            fontSize = 13.sp, color = TextPrimary, lineHeight = 19.sp
                        )
                    }
                }

                // Footer Buttons: Skip | Back | Start/Next/Finish
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Skip",
                        fontSize = 13.sp,
                        color = TextMuted,
                        modifier = Modifier
                            .clickable { onSkip() }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (stepIndex > 0) {
                            OutlinedButton(
                                onClick = onBack,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, BorderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                            ) {
                                Text("Back", fontSize = 13.sp)
                            }
                        }

                        Button(
                            onClick = onNext,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
                        ) {
                            val label = when (stepIndex) {
                                0 -> "Start"
                                TOTAL_TUTORIAL_STEPS - 1 -> "Finish"
                                else -> "Next"
                            }
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StagePill(
    text: String,
    textColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = BgCard,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun HighlightBox(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = CyanAccent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, CyanAccent)
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            content()
        }
    }
}
