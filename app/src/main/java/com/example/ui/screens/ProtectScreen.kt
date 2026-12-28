package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActionPriority
import com.example.model.ComparisonDelta
import com.example.model.FootprintAssessment
import com.example.ui.components.CyberPillBadge
import com.example.ui.components.CyberPrimaryButton
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassPanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.riskColorForScore
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskSafe
import com.example.ui.theme.RiskWarning

@Composable
fun ProtectScreen(
    assessment: FootprintAssessment?,
    comparisonDelta: ComparisonDelta?,
    onToggleAction: (String) -> Unit,
    onEditAndCompare: () -> Unit,
    onSimulateDemoCleanup: () -> Unit,
    onStartScan: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (assessment == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassPanel(
                accentGlow = RiskSafe,
                contentPadding = PaddingValues(24.dp),
                modifier = Modifier.widthIn(max = 560.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = RiskSafe, modifier = Modifier.size(40.dp))
                    Text("Protection Center", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Complete a footprint scan to unlock your prioritized remediation checklist and Before vs. After exposure simulator.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CyberPrimaryButton(text = "Start Scan", onClick = onStartScan, icon = Icons.Filled.Radar, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(
                        onClick = onLoadDemo,
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricViolet),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Load Demo Case")
                    }
                }
            }
        }
        return
    }

    val completedCount = assessment.protectionActions.count { it.isCompleted }
    val totalCount = assessment.protectionActions.size.coerceAtLeast(1)
    val projectedDrop = assessment.protectionActions.filter { it.isCompleted }.sumOf { it.estimatedReduction }
    val projectedScore = (assessment.overallScore - projectedDrop).coerceAtLeast(5)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 800.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(
                    eyebrow = "Protection Center & Simulator",
                    title = "Action Plan & Cleanup Diff"
                )

                if (assessment.isDemoData) {
                    DemoModeBanner()
                }

                // Before & After Simulator Card
                if (comparisonDelta != null) {
                    val delta = comparisonDelta.scoreDelta
                    val improved = delta < 0
                    val accent = if (improved) RiskSafe else RiskCritical
                    GlassPanel(accentGlow = accent, contentPadding = PaddingValues(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CyberPillBadge(
                                    text = "BEFORE vs AFTER SIMULATION",
                                    color = accent,
                                    icon = Icons.Filled.CompareArrows
                                )
                                Text(
                                    text = if (delta > 0) "+$delta pts" else "$delta pts",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MidnightNavy.copy(alpha = 0.85f))
                                    .padding(vertical = 14.dp, horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("PREVIOUS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "${comparisonDelta.previous.overallScore}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 32.sp,
                                        color = riskColorForScore(comparisonDelta.previous.overallScore)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("NEW SCORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = "${comparisonDelta.current.overallScore}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 32.sp,
                                        color = riskColorForScore(comparisonDelta.current.overallScore)
                                    )
                                }
                            }

                            if (comparisonDelta.improvedCategories.isNotEmpty()) {
                                Text(
                                    text = "IMPROVED RISK CATEGORIES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RiskSafe
                                )
                                comparisonDelta.improvedCategories.forEach { (catName, oldS, newS) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(catName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                                        Text(
                                            "$oldS → $newS",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RiskSafe
                                        )
                                    }
                                }
                            }

                            if (comparisonDelta.removedEvidence.isNotEmpty()) {
                                Text(
                                    text = "REMOVED EXPOSED ITEMS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricCyan
                                )
                                comparisonDelta.removedEvidence.take(5).forEach { removed ->
                                    Text(
                                        text = "✓ $removed",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Text(
                                text = "Remaining High/Critical Combos: ${comparisonDelta.remainingCriticalCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (comparisonDelta.remainingCriticalCount == 0) RiskSafe else RiskWarning
                            )
                        }
                    }
                } else {
                    GlassPanel(accentGlow = ElectricViolet, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "BEFORE & AFTER SIMULATOR",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricViolet
                            )
                            Text(
                                text = "Remove sensitive lines, locations, or contact details and run the assessment again to compare your score reduction side-by-side.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onEditAndCompare,
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("protect_edit_rescan_button")
                                ) {
                                    Text("Edit & Re-Scan")
                                }
                                if (assessment.isDemoData && assessment.id == "demo_before_maya_lin") {
                                    OutlinedButton(
                                        onClick = onSimulateDemoCleanup,
                                        border = BorderStroke(1.dp, RiskSafe.copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = RiskSafe.copy(alpha = 0.12f),
                                            contentColor = RiskSafe
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("protect_demo_cleanup_button")
                                    ) {
                                        Text("Run Demo Cleanup")
                                    }
                                }
                            }
                        }
                    }
                }

                // Checklist Progress Summary
                GlassPanel(accentGlow = RiskSafe, contentPadding = PaddingValues(16.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "PERSONALIZED CHECKLIST PROGRESS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RiskSafe
                                )
                                Text(
                                    text = "$completedCount of ${assessment.protectionActions.size} completed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("EST. SCORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${assessment.overallScore} → $projectedScore",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = RiskSafe
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { completedCount.toFloat() / totalCount.toFloat() },
                            color = RiskSafe,
                            trackColor = GlassBorderSubtle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }

        itemsIndexed(assessment.protectionActions, key = { idx, it -> "act_${idx}_${it.id}" }) { _, action ->
            val pColor = when (action.priority) {
                ActionPriority.CRITICAL -> RiskCritical
                ActionPriority.HIGH -> RiskWarning
                ActionPriority.MEDIUM -> ElectricViolet
                ActionPriority.LOW -> RiskSafe
            }
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 800.dp)
                    .testTag("protect_action_${action.id}"),
                accentGlow = if (action.isCompleted) RiskSafe else pColor,
                contentPadding = PaddingValues(12.dp),
                onClick = { onToggleAction(action.id) }
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = action.isCompleted,
                        onCheckedChange = { onToggleAction(action.id) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = RiskSafe,
                            uncheckedColor = pColor
                        )
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CyberPillBadge(text = action.priority.label, color = pColor)
                            CyberPillBadge(text = action.difficulty.label, color = ElectricCyan)
                            Text(
                                text = "-${action.estimatedReduction} pts",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = RiskSafe
                            )
                        }
                        Text(
                            text = action.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                textDecoration = if (action.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (action.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = action.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (action.isCompleted) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Completed",
                            tint = RiskSafe,
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .size(20.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
