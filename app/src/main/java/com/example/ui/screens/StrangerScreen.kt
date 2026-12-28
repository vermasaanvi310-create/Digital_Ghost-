package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ActionPriority
import com.example.model.FootprintAssessment
import com.example.ui.components.CyberPillBadge
import com.example.ui.components.CyberPrimaryButton
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassPanel
import com.example.ui.components.HeuristicNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskSafe
import com.example.ui.theme.RiskWarning
import com.example.ui.theme.VoidBlack

@Composable
fun StrangerScreen(
    assessment: FootprintAssessment?,
    onStartScan: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(1) } // Default to "Inferable" signature tab!

    if (assessment == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassPanel(
                accentGlow = ElectricViolet,
                contentPadding = PaddingValues(24.dp),
                modifier = Modifier.widthIn(max = 560.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(40.dp))
                    Text("Stranger Simulator", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Discover what a hypothetical stranger could piece together strictly from your submitted posts — with clear separation of facts, inferences, and unknowns.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CyberPrimaryButton(text = "Start Footprint Scan", onClick = onStartScan, icon = Icons.Filled.Radar, modifier = Modifier.fillMaxWidth())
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
                    eyebrow = "Attacker Perspective Simulator",
                    title = stringResource(R.string.stranger_headline)
                )

                // Hero prism banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(21f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(VoidBlack)
                ) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_stranger_lens_1798317115359)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_stranger_lens_1798317115359,
                        contentDescription = stringResource(R.string.cd_stranger_visual),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, VoidBlack.copy(alpha = 0.85f))
                                )
                            )
                    )
                    Text(
                        text = "Simulates defensive inference strictly from your submitted sample. No stalking, doxxing, or external lookups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp)
                    )
                }

                if (assessment.isDemoData) {
                    DemoModeBanner()
                }

                // 3-Lens Tab Switcher
                val tabs = listOf(
                    "Visible (${assessment.directEvidence.size})",
                    "Inferable (${assessment.inferences.size})",
                    "Unknown (${assessment.unknowns.size})"
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MidnightNavy.copy(alpha = 0.85f),
                    contentColor = ElectricCyan,
                    indicator = { positions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                            color = when (selectedTab) {
                                0 -> ElectricCyan
                                1 -> ElectricViolet
                                else -> RiskSafe
                            }
                        )
                    },
                    modifier = Modifier.clip(RoundedCornerShape(10.dp))
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            },
                            modifier = Modifier.testTag("stranger_tab_$idx")
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                itemsIndexed(assessment.directEvidence, key = { idx, it -> "ev_${idx}_${it.id}" }) { _, ev ->
                    GlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 800.dp),
                        accentGlow = ElectricCyan,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CyberPillBadge(text = ev.category.label, color = ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "SOURCE: ${ev.sourceSnippet.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Text(
                                text = ev.value,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = ev.riskNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            1 -> {
                itemsIndexed(assessment.inferences, key = { idx, it -> "inf_${idx}_${it.id}" }) { _, inf ->
                    GlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 800.dp),
                        accentGlow = ElectricViolet,
                        contentPadding = PaddingValues(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CyberPillBadge(
                                    text = "AI INFERENCE",
                                    color = ElectricViolet,
                                    icon = Icons.Filled.Psychology
                                )
                                Text(
                                    text = "${inf.confidence}% CONFIDENCE",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (inf.confidence >= 75) RiskWarning else ElectricViolet
                                )
                            }

                            Text(
                                text = inf.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = inf.inference,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f)
                            )

                            LinearProgressIndicator(
                                progress = { inf.confidence / 100f },
                                color = ElectricViolet,
                                trackColor = GlassBorderSubtle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )

                            Surface(
                                color = MidnightNavy.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, GlassBorderSubtle)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "CONTRIBUTING DETAILS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan
                                    )
                                    inf.contributingEvidence.forEach { detail ->
                                        Text(
                                            text = "• $detail",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "WHY POSSIBLE: ${inf.whyPossible}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "STILL REQUIRED: ${inf.additionalInfoRequired}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RiskSafe
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                items(assessment.unknowns) { item ->
                    GlassPanel(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 800.dp),
                        accentGlow = RiskSafe,
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.HelpOutline,
                                contentDescription = null,
                                tint = RiskSafe,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = item.topic,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = item.reasonUnknown,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Combined Risk Prediction Engine Section
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 800.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(
                    eyebrow = "Privacy Risk Prediction Engine",
                    title = "High-Risk Detail Combinations"
                )
            }
        }

        itemsIndexed(assessment.riskCombinations, key = { idx, it -> "rc_${idx}_${it.id}" }) { _, combo ->
            val sevColor = when (combo.severity) {
                ActionPriority.CRITICAL -> RiskCritical
                ActionPriority.HIGH -> RiskWarning
                ActionPriority.MEDIUM -> ElectricViolet
                ActionPriority.LOW -> RiskSafe
            }
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 800.dp),
                accentGlow = sevColor,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CyberPillBadge(
                            text = "${combo.severity.label} COMBO",
                            color = sevColor,
                            icon = Icons.Filled.Warning
                        )
                    }
                    Text(
                        text = combo.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = combo.elementsCombined.joinToString("  +  "),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan
                    )
                    Text(
                        text = combo.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Fix: ${combo.protectiveAdvice}",
                        style = MaterialTheme.typography.bodySmall,
                        color = RiskSafe
                    )
                }
            }
        }

        item {
            Box(modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp)) {
                HeuristicNoticeCard()
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
