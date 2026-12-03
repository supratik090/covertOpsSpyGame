package com.spygame.compose.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.spygame.compose.ui.theme.BgPrimary
import com.spygame.compose.ui.theme.BgSurface
import com.spygame.compose.ui.theme.BorderSubtle
import com.spygame.compose.ui.theme.CyanAccent
import com.spygame.compose.ui.theme.TextMuted
import com.spygame.compose.ui.theme.TextPrimary

private data class TutorialStep(
    val title: String,
    val bullets: List<String>
)

private val TUTORIAL_STEPS = listOf(
    TutorialStep(
        title = "1. Command Navigation",
        bullets = listOf(
            "TACTICAL: Real-time sector map & asset deployment.",
            "OBJECTIVES: Mission brief, target suspects, and win conditions.",
            "HINTS: Dynamic tactical advisories for your current turn.",
            "AGENTS: Roster of active field agents, combat teams, and drones.",
            "DOSSIER: Suspect threat stages and confirmed movement timelines."
        )
    ),
    TutorialStep(
        title = "2. Sector Intelligence",
        bullets = listOf(
            "Tap any city node on the map to open its Tactical Report.",
            "Check whether the sector is Friendly (Home) or Hostile (Enemy).",
            "Monitor Detection Heat % — hostile forces sweep hot sectors!",
            "Inspect Friendly and exposed Enemy safehouses on top."
        )
    ),
    TutorialStep(
        title = "3. Agent Directives & Movement",
        bullets = listOf(
            "Tap an Agent card to expand their tactical controls.",
            "Gather intelligence: Detects attacker presence, finance, and logistics in the same city.",
            "Move to connecting center: Relocate agents across adjacent routes."
        )
    ),
    TutorialStep(
        title = "4. Uncover Safehouses First!",
        bullets = listOf(
            "You cannot raid what you cannot see — enemy safehouses start hidden.",
            "Assign an agent to Uncover safehouse in suspect sectors.",
            "Once revealed (#Code), your Combat Teams can launch a raid!"
        )
    ),
    TutorialStep(
        title = "5. Detection Heat & Sweeps",
        bullets = listOf(
            "Hostile forces run security sweeps against operatives in hot sectors.",
            "Build a Safehouse ($20K friendly / $40K hostile) to shield units.",
            "Deploy CCTV, Wire tap, Phone tap, Satellite, or Border guard in Resources."
        )
    ),
    TutorialStep(
        title = "6. Drone Recon & Strike",
        bullets = listOf(
            "Drone bases project power 1–2 hops away without risking field agents.",
            "Recon ($20K): Scans sectors to expose hidden hostile safehouses.",
            "Attack ($50K): Strikes revealed hostile safehouses.",
            "Move (No cost): Relocate drones between friendly drone bases."
        )
    ),
    TutorialStep(
        title = "7. Combat Teams & Border Control",
        bullets = listOf(
            "In Friendly cities: Deploy Transit checkpoints ($80K) or City grid lockdown ($100K).",
            "In Border cities: Deploy Stop infiltration ($35K), Stop exfiltration ($40K), or Border guard ($40K).",
            "When an enemy safehouse is exposed, launch a Combat Raid!"
        )
    ),
    TutorialStep(
        title = "8. Committing Operations (End Turn)",
        bullets = listOf(
            "All moves, builds, drone flights, and raids are staged for the turn.",
            "Press End turn in the top bar to execute all orders simultaneously.",
            "Review the Turn Resolution Report and tap Confirm receipt."
        )
    )
)

@Composable
fun TutorialDialog(onDismiss: () -> Unit) {
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = TUTORIAL_STEPS[stepIndex]

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = BgSurface,
            border = BorderStroke(1.5.dp, CyanAccent.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.School, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "FIELD BRIEFING · ${stepIndex + 1} / ${TUTORIAL_STEPS.size}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                }

                // Step progress dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TUTORIAL_STEPS.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(if (idx <= stepIndex) CyanAccent else BorderSubtle)
                        )
                    }
                }

                Text(
                    text = step.title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    step.bullets.forEach { bullet ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text("•", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = bullet,
                                fontSize = 13.sp,
                                color = TextMuted,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    OutlinedButton(
                        onClick = { if (stepIndex > 0) stepIndex-- else onDismiss() },
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                    ) {
                        if (stepIndex > 0) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Prev", fontSize = 12.sp)
                        } else {
                            Text("Skip", fontSize = 12.sp)
                        }
                    }

                    Button(
                        onClick = {
                            if (stepIndex < TUTORIAL_STEPS.lastIndex) stepIndex++ else onDismiss()
                        },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
                    ) {
                        Text(
                            text = if (stepIndex < TUTORIAL_STEPS.lastIndex) "Next" else "Got it",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        if (stepIndex < TUTORIAL_STEPS.lastIndex) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
    }
}
