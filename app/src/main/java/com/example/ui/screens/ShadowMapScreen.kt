package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.EvidenceOrigin
import com.example.model.FootprintAssessment
import com.example.model.NodeCategory
import com.example.model.ShadowEdge
import com.example.model.ShadowNode
import com.example.ui.components.CyberPillBadge
import com.example.ui.components.CyberPrimaryButton
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.GlassPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderGlow
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.NodeInference
import com.example.ui.theme.NodeLocation
import com.example.ui.theme.NodeOrg
import com.example.ui.theme.NodePii
import com.example.ui.theme.NodeRelationship
import com.example.ui.theme.NodeRoutine
import com.example.ui.theme.NodeSensitive
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private fun colorForCategory(category: NodeCategory): Color = when (category) {
    NodeCategory.PII -> NodePii
    NodeCategory.LOCATION -> NodeLocation
    NodeCategory.ROUTINE -> NodeRoutine
    NodeCategory.WORK_EDU -> NodeOrg
    NodeCategory.RELATIONSHIP -> NodeRelationship
    NodeCategory.SENSITIVE -> NodeSensitive
    NodeCategory.INFERENCE -> NodeInference
}

@Composable
fun ShadowMapScreen(
    assessment: FootprintAssessment?,
    selectedNodeId: String?,
    selectedFilter: NodeCategory?,
    onSelectNode: (String?) -> Unit,
    onSelectFilter: (NodeCategory?) -> Unit,
    onStartScan: () -> Unit,
    onLoadDemo: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (assessment == null || assessment.nodes.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            GlassPanel(
                accentGlow = ElectricCyan,
                contentPadding = PaddingValues(24.dp),
                modifier = Modifier.widthIn(max = 560.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Hub, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(40.dp))
                    Text("No Shadow Map Yet", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text(
                        "Run a scan or load our fictional demo to visualize how seemingly separate clues connect into inferred profiles.",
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
                        Text("Load Demo Graph")
                    }
                }
            }
        }
        return
    }

    val filteredNodes = remember(assessment.nodes, selectedFilter) {
        if (selectedFilter == null) assessment.nodes
        else assessment.nodes.filter { it.category == selectedFilter || it.origin == EvidenceOrigin.INFERRED }
    }
    val activeNodeIds = remember(filteredNodes) { filteredNodes.map { it.id }.toSet() }
    val filteredEdges = remember(assessment.edges, activeNodeIds) {
        assessment.edges.filter { it.sourceId in activeNodeIds && it.targetId in activeNodeIds }
    }
    val selectedNode = remember(assessment.nodes, selectedNodeId) {
        assessment.nodes.find { it.id == selectedNodeId } ?: assessment.nodes.firstOrNull()
    }
    val connectedEdges = remember(assessment.edges, selectedNode) {
        if (selectedNode == null) emptyList()
        else assessment.edges.filter { it.sourceId == selectedNode.id || it.targetId == selectedNode.id }
    }

    var panOffset by remember(assessment.id) { mutableStateOf(Offset.Zero) }
    var zoomScale by remember(assessment.id) { mutableFloatStateOf(1f) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionHeader(
                eyebrow = "Interactive Network Graph",
                title = "Digital Shadow Map",
                trailing = {
                    IconButton(
                        onClick = {
                            panOffset = Offset.Zero
                            zoomScale = 1f
                        },
                        modifier = Modifier.testTag("shadow_map_reset_zoom")
                    ) {
                        Icon(
                            Icons.Filled.CenterFocusStrong,
                            contentDescription = "Reset graph view",
                            tint = ElectricCyan
                        )
                    }
                }
            )

            if (assessment.isDemoData) {
                DemoModeBanner(detail = "Tap any node to inspect why each fictional connection exists.")
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { onSelectFilter(null) },
                    label = { Text("All (${assessment.nodes.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricCyan.copy(alpha = 0.2f),
                        selectedLabelColor = ElectricCyan
                    ),
                    modifier = Modifier.testTag("map_filter_all")
                )
                val presentCategories = remember(assessment.nodes) {
                    assessment.nodes.map { it.category }.distinct()
                }
                presentCategories.forEach { cat ->
                    val catColor = colorForCategory(cat)
                    FilterChip(
                        selected = selectedFilter == cat,
                        onClick = { onSelectFilter(if (selectedFilter == cat) null else cat) },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = catColor.copy(alpha = 0.22f),
                            selectedLabelColor = catColor
                        )
                    )
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InteractiveGraphCanvas(
                        nodes = filteredNodes,
                        edges = filteredEdges,
                        selectedNodeId = selectedNode?.id,
                        panOffset = panOffset,
                        zoomScale = zoomScale,
                        onTransform = { pan, zoom ->
                            panOffset += pan
                            zoomScale = (zoomScale * zoom).coerceIn(0.65f, 2.2f)
                        },
                        onSelectNode = onSelectNode,
                        modifier = Modifier
                            .weight(1.4f)
                            .fillMaxSize()
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        NodeInspectorPanel(
                            node = selectedNode,
                            edges = connectedEdges,
                            allNodes = assessment.nodes,
                            onSelectNode = onSelectNode
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InteractiveGraphCanvas(
                        nodes = filteredNodes,
                        edges = filteredEdges,
                        selectedNodeId = selectedNode?.id,
                        panOffset = panOffset,
                        zoomScale = zoomScale,
                        onTransform = { pan, zoom ->
                            panOffset += pan
                            zoomScale = (zoomScale * zoom).coerceIn(0.65f, 2.2f)
                        },
                        onSelectNode = onSelectNode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    )

                    NodeInspectorPanel(
                        node = selectedNode,
                        edges = connectedEdges,
                        allNodes = assessment.nodes,
                        onSelectNode = onSelectNode
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun InteractiveGraphCanvas(
    nodes: List<ShadowNode>,
    edges: List<ShadowEdge>,
    selectedNodeId: String?,
    panOffset: Offset,
    zoomScale: Float,
    onTransform: (pan: Offset, zoom: Float) -> Unit,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val pulseTransition = rememberInfiniteTransition(label = "graph_pulse")
    val flowPhase by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "edge_flow"
    )

    // Precompute deterministic radial layout: direct nodes inner/outer ring, inferred nodes outer violet ring
    val normalizedPositions = remember(nodes) {
        val direct = nodes.filter { it.origin == EvidenceOrigin.DIRECT }
        val inferred = nodes.filter { it.origin == EvidenceOrigin.INFERRED }
        val map = mutableMapOf<String, Offset>()

        direct.forEachIndexed { idx, node ->
            if (idx == 0 && direct.size > 3) {
                map[node.id] = Offset(0f, 0f)
            } else {
                val ringIndex = if (direct.size > 3) idx - 1 else idx
                val ringCount = if (direct.size > 3) direct.size - 1 else direct.size
                val angle = (2.0 * PI * ringIndex / ringCount.coerceAtLeast(1)) - PI / 2.0
                val radius = 0.56f
                map[node.id] = Offset((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
            }
        }

        inferred.forEachIndexed { idx, node ->
            val angle = (2.0 * PI * idx / inferred.size.coerceAtLeast(1)) - PI / 4.0
            val radius = 0.86f
            map[node.id] = Offset((cos(angle) * radius).toFloat(), (sin(angle) * radius).toFloat())
        }
        map
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(VoidBlack)
            .pointerInput(nodes, zoomScale, panOffset) {
                detectTapGestures { tapPos ->
                    val center = Offset(size.width / 2f, size.height / 2f) + panOffset
                    val scaleRadius = (minOf(size.width, size.height) * 0.44f) * zoomScale
                    val hit = nodes.minByOrNull { node ->
                        val norm = normalizedPositions[node.id] ?: Offset.Zero
                        val pt = Offset(center.x + norm.x * scaleRadius, center.y + norm.y * scaleRadius)
                        hypot(tapPos.x - pt.x, tapPos.y - pt.y)
                    }
                    if (hit != null) {
                        val norm = normalizedPositions[hit.id] ?: Offset.Zero
                        val pt = Offset(center.x + norm.x * scaleRadius, center.y + norm.y * scaleRadius)
                        if (hypot(tapPos.x - pt.x, tapPos.y - pt.y) <= 44.dp.toPx()) {
                            onSelectNode(hit.id)
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(pan, zoom)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f) + panOffset
            val scaleRadius = (minOf(size.width, size.height) * 0.44f) * zoomScale

            // Concentric radar backdrop rings
            listOf(0.56f, 0.86f).forEachIndexed { idx, frac ->
                drawCircle(
                    color = if (idx == 0) ElectricCyan.copy(alpha = 0.08f) else ElectricViolet.copy(alpha = 0.10f),
                    radius = scaleRadius * frac,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Draw edges with animated signal pulse dots
            edges.forEach { edge ->
                val aNorm = normalizedPositions[edge.sourceId] ?: return@forEach
                val bNorm = normalizedPositions[edge.targetId] ?: return@forEach
                val a = Offset(center.x + aNorm.x * scaleRadius, center.y + aNorm.y * scaleRadius)
                val b = Offset(center.x + bNorm.x * scaleRadius, center.y + bNorm.y * scaleRadius)

                val isHighlighted = edge.sourceId == selectedNodeId || edge.targetId == selectedNodeId
                val edgeColor = if (edge.isInferenceLink) ElectricViolet else ElectricCyan
                val strokeAlpha = if (isHighlighted) 0.85f else 0.28f

                drawLine(
                    color = edgeColor.copy(alpha = strokeAlpha),
                    start = a,
                    end = b,
                    strokeWidth = if (isHighlighted) 2.2.dp.toPx() else 1.2.dp.toPx(),
                    pathEffect = if (edge.isInferenceLink) {
                        PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    } else null
                )

                if (isHighlighted) {
                    val pulsePt = Offset(
                        a.x + (b.x - a.x) * flowPhase,
                        a.y + (b.y - a.y) * flowPhase
                    )
                    drawCircle(
                        color = edgeColor,
                        radius = 3.2.dp.toPx(),
                        center = pulsePt
                    )
                }
            }

            // Draw nodes & crisp labels
            nodes.forEach { node ->
                val norm = normalizedPositions[node.id] ?: Offset.Zero
                val pt = Offset(center.x + norm.x * scaleRadius, center.y + norm.y * scaleRadius)
                val nodeColor = colorForCategory(node.category)
                val isSelected = node.id == selectedNodeId
                val baseR = if (isSelected) 17.dp.toPx() else if (node.origin == EvidenceOrigin.INFERRED) 13.dp.toPx() else 11.dp.toPx()

                // Halo glow
                drawCircle(
                    color = nodeColor.copy(alpha = if (isSelected) 0.34f else 0.16f),
                    radius = baseR + 7.dp.toPx(),
                    center = pt
                )
                // Core fill
                drawCircle(
                    color = MidnightNavy,
                    radius = baseR,
                    center = pt
                )
                drawCircle(
                    color = nodeColor,
                    radius = baseR,
                    center = pt,
                    style = Stroke(width = if (isSelected) 3.dp.toPx() else 2.dp.toPx())
                )
                drawCircle(
                    color = nodeColor.copy(alpha = 0.85f),
                    radius = baseR * 0.42f,
                    center = pt
                )

                val measured = textMeasurer.measure(
                    text = node.label,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp,
                        color = TextPrimary
                    )
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(pt.x - measured.size.width / 2f, pt.y + baseR + 5.dp.toPx())
                )
            }
        }

        // Legend overlay
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MidnightNavy.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ElectricCyan))
                Text("Direct", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(ElectricViolet))
                Text("Inferred (dashed)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(
            text = "Pinch/drag · Tap node",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NodeInspectorPanel(
    node: ShadowNode?,
    edges: List<ShadowEdge>,
    allNodes: List<ShadowNode>,
    onSelectNode: (String) -> Unit
) {
    if (node == null) return
    val color = colorForCategory(node.category)

    GlassPanel(accentGlow = color, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CyberPillBadge(text = node.category.label, color = color)
                    CyberPillBadge(
                        text = if (node.origin == EvidenceOrigin.DIRECT) "DIRECT EVIDENCE" else "AI INFERENCE",
                        color = if (node.origin == EvidenceOrigin.DIRECT) ElectricCyan else ElectricViolet
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${node.confidence}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }

            Text(
                text = node.label,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            if (node.snippet.isNotBlank()) {
                Surface(
                    color = MidnightNavy.copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GlassBorderSubtle)
                ) {
                    Text(
                        text = "Evidence: ${node.snippet}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Text(
                text = node.reasoning,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (node.origin == EvidenceOrigin.INFERRED) {
                Text(
                    text = "Uncertain inference — derived by combining submitted details, not verified fact.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricViolet
                )
            }

            if (edges.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "CONNECTED SIGNALS (${edges.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    edges.forEach { edge ->
                        val otherId = if (edge.sourceId == node.id) edge.targetId else edge.sourceId
                        val otherNode = allNodes.find { it.id == otherId } ?: return@forEach
                        val edgeAccent = if (edge.isInferenceLink) ElectricViolet else ElectricCyan
                        Surface(
                            color = MidnightNavy.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GlassBorderGlow.copy(alpha = 0.6f)),
                            onClick = { onSelectNode(otherNode.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${edge.relationship} → ${otherNode.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${edge.confidence}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = edgeAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
