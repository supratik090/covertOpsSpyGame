package com.spygame.compose.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spygame.compose.engine.EndTurnReportData
import com.spygame.compose.engine.ReportItem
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

private val IndigoAccent = Color(0xFF818CF8)

private data class ReportGroup(
    val key: String,
    val title: String,
    val accent: Color,
    val icon: ImageVector,
    val items: List<ReportItem>,
    val defaultExpanded: Boolean
)

@Composable
fun EndTurnReportView(
    report: EndTurnReportData,
    onConfirmReceipt: () -> Unit
) {
    val groups = remember(report) {
        listOf(
            ReportGroup(
                key = "critical",
                title = "Critical",
                accent = RedAccent,
                icon = Icons.Default.Dangerous,
                items = report.strikeEvents,
                defaultExpanded = true
            ),
            ReportGroup(
                key = "losses",
                title = "Losses",
                accent = RedAccent,
                icon = Icons.Default.Dangerous,
                items = report.sweepLosses + report.lostAgents + report.lostTeams + report.lostSafehouses,
                defaultExpanded = true
            ),
            ReportGroup(
                key = "warnings",
                title = "Warnings",
                accent = AmberAccent,
                icon = Icons.Default.Warning,
                items = report.sweepAlerts + report.droneDefenseAlerts + report.droneMaintenanceAlerts,
                defaultExpanded = true
            ),
            ReportGroup(
                key = "operations",
                title = "Operations",
                accent = IndigoAccent,
                icon = Icons.Default.GpsFixed,
                items = report.combatOps + report.droneInterdictionAlerts + report.droneServicedAlerts,
                defaultExpanded = false
            ),
            ReportGroup(
                key = "intel",
                title = "Intel",
                accent = CyanAccent,
                icon = Icons.Default.Search,
                items = report.surveillanceAlerts + report.newExposedHostileSH + report.hotspotDiscoveries + report.newSafehouses,
                defaultExpanded = false
            ),
            ReportGroup(
                key = "progress",
                title = "Progress",
                accent = GreenAccent,
                icon = Icons.Default.TrendingUp,
                items = report.newTech + report.permissionAlerts + report.handoverAlerts,
                defaultExpanded = false
            )
        ).filter { it.items.isNotEmpty() }
    }

    val expandedMap = remember(report) {
        mutableStateMapOf<String, Boolean>().apply {
            groups.forEach { put(it.key, it.defaultExpanded) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Tactical resolution report",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = TextMuted
                )
                Text(
                    text = "Turn ${report.resolvedTurn} resolved",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = CyanAccent
                )
            }

            Surface(
                modifier = Modifier
                    .size(34.dp)
                    .clickable { onConfirmReceipt() },
                shape = RoundedCornerShape(6.dp),
                color = BgSurface,
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Scrollable Accordion Groups
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            groups.forEach { group ->
                val isExpanded = expandedMap[group.key] ?: group.defaultExpanded
                val sectionSummary = group.items.map { it.sectionTitle }.distinct().joinToString(" · ")

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Group Header Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedMap[group.key] = !isExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = group.icon,
                                contentDescription = null,
                                tint = group.accent,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = group.title,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(group.accent, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${group.items.size}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BgPrimary
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (!isExpanded) {
                        Text(
                            text = sectionSummary,
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            group.items.forEach { item ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = group.accent.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, group.accent.copy(alpha = 0.35f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = group.icon,
                                                contentDescription = null,
                                                tint = group.accent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = item.sectionTitle,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = group.accent
                                            )
                                        }
                                        Text(
                                            text = item.message,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextPrimary
                                        )
                                        if (item.detail.isNotBlank()) {
                                            Text(
                                                text = item.detail,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.sp,
                                                color = TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = BorderSubtle.copy(alpha = 0.6f))
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Confirm Receipt CTA
        Button(
            onClick = onConfirmReceipt,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(6.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = BgPrimary)
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Confirm receipt",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}
