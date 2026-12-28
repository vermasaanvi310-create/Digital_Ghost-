package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AuthUserInfo
import com.example.model.EntitlementRecord
import com.example.ui.components.CyberPillBadge
import com.example.ui.components.GlassPanel
import com.example.ui.components.HeuristicNoticeCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RiskCritical
import com.example.ui.theme.RiskSafe

@Composable
fun PrivacySettingsScreen(
    aiConsentGranted: Boolean,
    ephemeralModeEnabled: Boolean,
    scanHistoryCount: Int,
    currentUser: AuthUserInfo?,
    entitlement: EntitlementRecord,
    onOpenPlans: () -> Unit,
    onConsentChange: (Boolean) -> Unit,
    onEphemeralModeChange: (Boolean) -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showConfirmClear by remember { mutableStateOf(false) }

    if (showConfirmClear) {
        AlertDialog(
            onDismissRequest = { showConfirmClear = false },
            containerColor = MidnightNavy,
            title = {
                Text("Clear All Session Data?", color = MaterialTheme.colorScheme.onBackground)
            },
            text = {
                Text(
                    "This immediately deletes all scan history ($scanHistoryCount record(s)), input drafts, uploaded document text, and screenshot attachments from memory.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClear = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RiskCritical),
                    modifier = Modifier.testTag("confirm_clear_data_button")
                ) {
                    Text("Clear Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClear = false }) {
                    Text("Cancel", color = ElectricCyan)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
                eyebrow = "Trust & Controls",
                title = "Privacy Settings"
            )

            // Account & Subscription Card
            GlassPanel(accentGlow = ElectricViolet) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(20.dp))
                            Text(
                                text = currentUser?.displayName ?: "Guest Session",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        CyberPillBadge(
                            text = entitlement.tier.displayName,
                            color = if (entitlement.isPaidActive) RiskSafe else ElectricCyan
                        )
                    }
                    Text(
                        text = currentUser?.email ?: "Sign in with Google on Plans & Billing to link verified Stripe subscriptions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenPlans,
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ElectricViolet.copy(alpha = 0.10f),
                            contentColor = ElectricViolet
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("privacy_open_plans_button")
                    ) {
                        Icon(Icons.Filled.CreditCard, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Plans & Billing")
                    }
                }
            }

            // Consent Toggle Card
            GlassPanel(accentGlow = if (aiConsentGranted) RiskSafe else ElectricViolet) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Gemini AI Analysis Consent",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Required before sending submitted text or screenshots for cloud inference via Firebase AI Logic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = aiConsentGranted,
                        onCheckedChange = onConsentChange,
                        colors = SwitchDefaults.colors(checkedTrackColor = RiskSafe),
                        modifier = Modifier.testTag("privacy_consent_switch")
                    )
                }
            }

            // Ephemeral Mode Toggle Card
            GlassPanel(accentGlow = ElectricCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Ephemeral Memory-Only Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Submissions and scan results are never written to disk or cloud databases. Closing the app resets session data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = ephemeralModeEnabled,
                        onCheckedChange = onEphemeralModeChange,
                        colors = SwitchDefaults.colors(checkedTrackColor = ElectricCyan),
                        modifier = Modifier.testTag("privacy_ephemeral_switch")
                    )
                }
            }

            // Data Clearing Control
            GlassPanel(accentGlow = RiskCritical) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = RiskCritical, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Session Data Control",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = "Currently holding $scanHistoryCount scan snapshot(s) in volatile memory. Clear all drafts, screenshots, and scan records anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { showConfirmClear = true },
                        border = BorderStroke(1.dp, RiskCritical.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = RiskCritical.copy(alpha = 0.10f),
                            contentColor = RiskCritical
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("privacy_clear_data_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Clear All Scan Data")
                    }
                }
            }

            // How Data Is Processed
            GlassPanel {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Text(
                            text = "HOW YOUR DATA IS PROCESSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                    Text(
                        text = "1. Local Drafting: Text, uploaded files (via Android Storage Access Framework), and optional screenshots (via zero-permission Photo Picker) are read directly into device memory.\n\n" +
                            "2. Explicit Inference: Only after you grant consent and tap Scan is the sample transmitted to Gemini AI via Firebase AI Logic with App Check attestation.\n\n" +
                            "3. No Retention of Scan Inputs: Submitted text and screenshots stay in local session memory only. Optional Google Sign-In stores only basic profile info and server-verified subscription status in Firestore.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Ethical Guardrails
            GlassPanel(accentGlow = RiskSafe) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.GppGood, contentDescription = null, tint = RiskSafe, modifier = Modifier.size(18.dp))
                        Text(
                            text = "ETHICAL & SAFETY COMMITMENTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = RiskSafe
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CyberPillBadge(text = "No Passwords", color = RiskSafe)
                        CyberPillBadge(text = "No Dark Web", color = ElectricCyan)
                        CyberPillBadge(text = "No Doxxing", color = ElectricViolet)
                    }
                    Text(
                        text = "• Never requests or stores passwords, tokens, or payment numbers.\n" +
                            "• Never claims to search breached databases or dark web dumps.\n" +
                            "• Never looks up third parties or generates instructions to target real individuals.\n" +
                            "• Clearly labels fictional demo scenarios and uncertain AI inferences.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HeuristicNoticeCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
