package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppScreen
import com.example.model.ComparisonDelta
import com.example.model.FootprintAssessment
import com.example.ui.components.CategoryMeterRow
import com.example.ui.components.CyberPillBadge
import com.example.ui.components.CyberPrimaryButton
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.ExposureGauge
import com.example.ui.components.GlassPanel
import com.example.ui.components.HeuristicNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.riskColorForScore
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskSafe
import com.example.ui.theme.RiskWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    assessment: FootprintAssessment?,
    history: List<FootprintAssessment>,
    comparisonDelta: ComparisonDelta?,
    onStartNewScan: () -> Unit,
    onLoadDemo: () -> Unit,
    onEditAndCompare: () -> Unit,
    onSimulateDemoCleanup: () -> Unit,
    onSelectHistory: (FootprintAssessment) -> Unit,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (assessment == null) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SectionHeader(
                        eyebrow = "Intelligence Dashboard",
                        title = "No Active Exposure Scan"
                    )

                    GlassPanel(
                        accentGlow = ElectricCyan,
                        contentPadding = PaddingValues(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = ElectricCyan.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Radar,
                                        contentDescription = null,
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Ready to Map Your Digital Shadow",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Submit a bio, sample posts, or uploaded file for real Gemini AI exposure analysis — or explore our clearly labeled fictional Maya Lin demo case to see how seemingly harmless snippets connect.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            CyberPrimaryButton(
                                text = "Start Footprint Scan",
                                onClick = onStartNewScan,
                                icon = Icons.Filled.Radar,
                                testTag = "dashboard_empty_scan_button",
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = onLoadDemo,
                                border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ElectricViolet.copy(alpha = 0.10f),
                                    contentColor = ElectricViolet
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("dashboard_empty_demo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Load Fictional Demo Case")
                            }
                        }
                    }

                    HeuristicNoticeCard()
                }
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 820.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SectionHeader(
                        eyebrow = "Intelligence Dashboard",
                        title = assessment.label,
                        trailing = {
                            CyberPillBadge(
                                text = if (assessment.isDemoData) "DEMO" else assessment.modelUsed,
                                color = if (assessment.isDemoData) ElectricViolet else ElectricCyan
                            )
                        }
                    )

                    if (assessment.isDemoData) {
                        DemoModeBanner()
                    }

                    // Exposure Gauge Hero Panel
                    GlassPanel(
                        accentGlow = riskColorForScore(assessment.overallScore),
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExposureGauge(
                                score = assessment.overallScore,
                                size = 186.dp
                            )

                            if (comparisonDelta != null) {
                                val delta = comparisonDelta.scoreDelta
                                val deltaColor = if (delta <= 0) RiskSafe else RiskCritical
                                val sign = if (delta > 0) "+" else ""
                                CyberPillBadge(
                                    text = "vs previous: ${comparisonDelta.previous.overallScore} → ${assessment.overallScore} ($sign$delta pts)",
                                    color = deltaColor,
                                    icon = Icons.Filled.CompareArrows
                                )
                            }

                            Text(
                                text = assessment.executiveSummary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
                            )

                            // Compact KPI strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatMiniTile(
                                    label = "DIRECT",
                                    value = "${assessment.directEvidence.size}",
                                    color = ElectricCyan,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniTile(
                                    label = "INFERRED",
                                    value = "${assessment.inferences.size}",
                                    color = ElectricViolet,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniTile(
                                    label = "COMBOS",
                                    value = "${assessment.riskCombinations.size}",
                                    color = RiskWarning,
                                    modifier = Modifier.weight(1f)
                                )
                                StatMiniTile(
                                    label = "ACTIONS",
                                    value = "${assessment.protectionActions.count { !it.isCompleted }}",
                                    color = RiskSafe,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Quick Action Navigation Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickJumpCard(
                            icon = Icons.Filled.Hub,
                            title = "Shadow Map",
                            subtitle = "${assessment.nodes.size} nodes · ${assessment.edges.size} links",
                            accent = ElectricCyan,
                            onClick = { onNavigate(AppScreen.SHADOW_MAP) },
                            testTag = "dash_jump_shadow_map",
                            modifier = Modifier.weight(1f)
                        )
                        QuickJumpCard(
                            icon = Icons.Filled.Visibility,
                            title = "Stranger View",
                            subtitle = "${assessment.inferences.size} inferences",
                            accent = ElectricViolet,
                            onClick = { onNavigate(AppScreen.STRANGER) },
                            testTag = "dash_jump_stranger",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Edit / Compare / Demo Cleanup Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onEditAndCompare,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ElectricCyan.copy(alpha = 0.08f),
                                contentColor = ElectricCyan
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_edit_compare_button")
                        ) {
                            Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit & Re-Scan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        if (assessment.isDemoData && assessment.id == "demo_before_maya_lin") {
                            OutlinedButton(
                                onClick = onSimulateDemoCleanup,
                                border = BorderStroke(1.dp, RiskSafe.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = RiskSafe.copy(alpha = 0.12f),
                                    contentColor = RiskSafe
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_simulate_cleanup_button")
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Demo Cleanup", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onNavigate(AppScreen.PROTECT) },
                                border = BorderStroke(1.dp, RiskSafe.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = RiskSafe.copy(alpha = 0.08f),
                                    contentColor = RiskSafe
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("dashboard_protect_plan_button")
                            ) {
                                Icon(Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Protect Plan", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }

                    // Category-wise Risk Distribution
                    GlassPanel(contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "CATEGORY EXPOSURE BREAKDOWN",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            assessment.categories.forEach { cat ->
                                CategoryMeterRow(
                                    title = cat.label,
                                    score = cat.score,
                                    detail = cat.explanation
                                )
                            }
                        }
                    }

                    // Session Scan History header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = ElectricViolet,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "SESSION SCAN HISTORY (${history.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricViolet
                        )
                    }
                }
            }

            items(history, key = { it.id }) { item ->
                val isSelected = item.id == assessment.id
                val fmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 820.dp)
                        .testTag("history_item_${item.id}"),
                    accentGlow = if (isSelected) ElectricCyan else null,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onSelectHistory(item) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.isDemoData) {
                                    CyberPillBadge(text = "DEMO", color = ElectricViolet)
                                }
                            }
                            Text(
                                text = "${fmt.format(Date(item.timestampMs))} · ${item.directEvidence.size} direct · ${item.inferences.size} inferred",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${item.overallScore}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = riskColorForScore(item.overallScore)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 820.dp)
                ) {
                    HeuristicNoticeCard()
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StatMiniTile(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 9.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickJumpCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    GlassPanel(
        modifier = modifier.testTag(testTag),
        accentGlow = accent,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
