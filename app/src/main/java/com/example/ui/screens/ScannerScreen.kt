package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AnalysisUiState
import com.example.ui.components.CyberPillBadge
import com.example.ui.components.CyberPrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderGlow
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskSafe
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ScannerScreen(
    scanLabel: String,
    bioInput: String,
    postsInput: String,
    freeTextInput: String,
    attachmentName: String?,
    screenshotBitmap: Bitmap?,
    aiConsentGranted: Boolean,
    isComparingMode: Boolean,
    previousScore: Int?,
    analysisState: AnalysisUiState,
    onLabelChange: (String) -> Unit,
    onBioChange: (String) -> Unit,
    onPostsChange: (String) -> Unit,
    onFreeTextChange: (String) -> Unit,
    onDocumentSelected: (android.net.Uri) -> Unit,
    onScreenshotSelected: (android.net.Uri) -> Unit,
    onRemoveDocument: () -> Unit,
    onRemoveScreenshot: () -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onFillDemoText: () -> Unit,
    onRunScan: () -> Unit,
    onClearDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onDocumentSelected(uri)
    }

    // Zero-permission Android Photo Picker per Google Play policy
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onScreenshotSelected(uri)
    }

    val isScanning = analysisState is AnalysisUiState.Scanning
    val hasInput = bioInput.isNotBlank() || postsInput.isNotBlank() || freeTextInput.isNotBlank() || screenshotBitmap != null

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                eyebrow = "Footprint Scanner",
                title = if (isComparingMode) "Edit & Re-Scan" else "Analyze Your Exposure",
                trailing = {
                    OutlinedButton(
                        onClick = onFillDemoText,
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ElectricViolet.copy(alpha = 0.10f),
                            contentColor = ElectricViolet
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("scanner_fill_demo_button")
                    ) {
                        Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Load Demo", style = MaterialTheme.typography.labelMedium)
                    }
                }
            )

            // Active Compare Mode Banner
            AnimatedVisibility(visible = isComparingMode && previousScore != null) {
                Surface(
                    color = ElectricCyan.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Comparison active against previous score $previousScore/100. Edit or remove identifiers below, then re-scan to measure reduction.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            // Live Processing Animation Card
            AnimatedVisibility(visible = isScanning) {
                val scanningState = analysisState as? AnalysisUiState.Scanning
                if (scanningState != null) {
                    ScanningTelemetryCard(
                        stage = scanningState.stage,
                        progress = scanningState.progress
                    )
                }
            }

            // Real Error Surface (Never hides failures with mock data)
            AnimatedVisibility(visible = analysisState is AnalysisUiState.Error) {
                val errState = analysisState as? AnalysisUiState.Error
                if (errState != null) {
                    Surface(
                        color = RiskCritical.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RiskCritical.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RiskCritical, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "AI ANALYSIS FAILED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RiskCritical
                                )
                                Text(
                                    text = errState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }

            // Form Inputs in Glass Panel
            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ElectricCyan,
                unfocusedBorderColor = GlassBorderSubtle,
                focusedContainerColor = MidnightNavy.copy(alpha = 0.85f),
                unfocusedContainerColor = MidnightNavy.copy(alpha = 0.65f),
                focusedLabelColor = ElectricCyan,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                cursorColor = ElectricCyan,
                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                unfocusedTextColor = MaterialTheme.colorScheme.onBackground
            )

            GlassPanel(contentPadding = PaddingValues(16.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = scanLabel,
                        onValueChange = onLabelChange,
                        label = { Text("Scan Label (Optional)") },
                        placeholder = { Text("e.g. Public Bio Check") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_label_input")
                    )

                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = onBioChange,
                        label = { Text("Social Media Bio / Profile Header") },
                        placeholder = { Text("Paste a public bio, job title, city, or contact lines…") },
                        minLines = 2,
                        maxLines = 5,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_bio_input")
                    )

                    OutlinedTextField(
                        value = postsInput,
                        onValueChange = onPostsChange,
                        label = { Text("Sample Posts, Captions & Comments") },
                        placeholder = { Text("Paste 1–5 public posts mentioning routines, venues, events, or travel…") },
                        minLines = 3,
                        maxLines = 7,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_posts_input")
                    )

                    OutlinedTextField(
                        value = freeTextInput,
                        onValueChange = onFreeTextChange,
                        label = { Text("Additional Text / Uploaded Document Content") },
                        placeholder = { Text("Optional notes, resume excerpt, or uploaded file text…") },
                        minLines = 3,
                        maxLines = 8,
                        colors = fieldColors,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scanner_freetext_input")
                    )

                    Text(
                        text = "Do not enter passwords, private financial numbers, or third-party private records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Document & Screenshot Attachment Controls
            GlassPanel(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "OPTIONAL ATTACHMENTS (PROCESSED LOCALLY FOR AI ANALYSIS)",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                docPickerLauncher.launch(
                                    arrayOf("text/plain", "text/markdown", "text/csv", "application/json")
                                )
                            },
                            border = BorderStroke(1.dp, GlassBorderGlow),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MidnightNavy.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_upload_doc_button")
                        ) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload Text", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, GlassBorderGlow),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MidnightNavy.copy(alpha = 0.7f),
                                contentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scanner_upload_image_button")
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Screenshot", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    if (!attachmentName.isNullOrBlank()) {
                        Surface(
                            color = ElectricCyan.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = attachmentName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = onRemoveDocument) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_remove_attachment),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (screenshotBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MidnightNavy)
                        ) {
                            Image(
                                bitmap = screenshotBitmap.asImageBitmap(),
                                contentDescription = "Attached screenshot preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = MidnightNavy.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                IconButton(onClick = onRemoveScreenshot) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = stringResource(R.string.cd_remove_attachment),
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            CyberPillBadge(
                                text = "VISION INPUT READY",
                                color = RiskSafe,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp)
                            )
                        }
                    }
                }
            }

            // Explicit Consent Gate
            GlassPanel(
                accentGlow = if (aiConsentGranted) RiskSafe else ElectricViolet,
                contentPadding = PaddingValues(12.dp),
                onClick = { onConsentChange(!aiConsentGranted) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(
                        checked = aiConsentGranted,
                        onCheckedChange = onConsentChange,
                        colors = CheckboxDefaults.colors(
                            checkedColor = RiskSafe,
                            uncheckedColor = ElectricViolet
                        ),
                        modifier = Modifier.testTag("scanner_consent_checkbox")
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = if (aiConsentGranted) RiskSafe else ElectricViolet, modifier = Modifier.size(14.dp))
                            Text(
                                text = "AI Analysis Consent",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "I consent to sending this sample to Gemini AI (via Firebase AI Logic) solely to compute this exposure simulation. It is not retained by Digital Ghost.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Action Buttons
            CyberPrimaryButton(
                text = when {
                    isScanning -> "Analyzing Footprint…"
                    isComparingMode -> "Re-Scan & Compare"
                    else -> "Run AI Exposure Scan"
                },
                onClick = onRunScan,
                enabled = !isScanning && hasInput && aiConsentGranted,
                icon = Icons.Filled.Radar,
                testTag = "scanner_run_button",
                modifier = Modifier.fillMaxWidth()
            )

            if (hasInput && !isScanning) {
                OutlinedButton(
                    onClick = onClearDraft,
                    border = BorderStroke(1.dp, GlassBorderSubtle),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scanner_clear_draft_button")
                ) {
                    Text("Clear Input Fields")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ScanningTelemetryCard(
    stage: String,
    progress: Float
) {
    val transition = rememberInfiniteTransition(label = "scan_pulse")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "scan_angle"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scan_pulse_alpha"
    )

    GlassPanel(accentGlow = ElectricCyan, contentPadding = PaddingValues(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 4.dp.toPx()
                        drawCircle(ElectricCyan.copy(alpha = 0.25f), r, c, style = Stroke(2.dp.toPx()))
                        drawArc(
                            brush = Brush.sweepGradient(listOf(Color.Transparent, ElectricCyan, ElectricViolet)),
                            startAngle = angle,
                            sweepAngle = 120f,
                            useCenter = false,
                            style = Stroke(3.dp.toPx())
                        )
                        val rad = angle * PI / 180.0
                        drawCircle(
                            ElectricCyan.copy(alpha = pulse),
                            radius = 3.dp.toPx(),
                            center = Offset(c.x + (cos(rad) * r).toFloat(), c.y + (sin(rad) * r).toFloat())
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "GEMINI AI ANALYSIS ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Text(
                        text = stage,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "${(progress * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = ElectricCyan
                )
            }

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                color = ElectricCyan,
                trackColor = GlassBorderSubtle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}
