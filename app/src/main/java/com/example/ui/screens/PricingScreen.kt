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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AuthUserInfo
import com.example.model.EntitlementRecord
import com.example.model.PaymentRecord
import com.example.model.PlanTier
import com.example.ui.auth.GoogleSignInPromptCard
import com.example.ui.components.CyberPillBadge
import com.example.ui.components.CyberPrimaryButton
import com.example.ui.components.GlassPanel
import com.example.ui.components.SectionHeader
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderGlow
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RiskSafe
import com.example.ui.theme.RiskWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PlanSpec(
    val tier: PlanTier,
    val accent: Color,
    val tagline: String,
    val features: List<String>
)

private val planSpecs = listOf(
    PlanSpec(
        tier = PlanTier.FREE,
        accent = ElectricCyan,
        tagline = "Core footprint scanning & fictional demo walkthrough.",
        features = listOf(
            "Heuristic exposure score & category meters",
            "Fictional Maya Lin demo scenario",
            "Local ephemeral privacy mode"
        )
    ),
    PlanSpec(
        tier = PlanTier.PRO,
        accent = ElectricViolet,
        tagline = "Saved scan summaries, expanded analysis & compare history.",
        features = listOf(
            "Everything in Free",
            "Cloud-saved scan summary history",
            "Priority multimodal screenshot analysis",
            "Full Before & After comparison tracking"
        )
    ),
    PlanSpec(
        tier = PlanTier.PREMIUM,
        accent = RiskSafe,
        tagline = "Full commercial identity intelligence & deep cross-reference maps.",
        features = listOf(
            "Everything in Pro",
            "Deep cross-reference Shadow Map insights",
            "Executive risk-combination reports",
            "Priority access to upcoming compliance tools"
        )
    )
)

@Composable
fun PricingScreen(
    currentUser: AuthUserInfo?,
    entitlement: EntitlementRecord,
    payments: List<PaymentRecord>,
    isBackendConfigured: Boolean,
    isBusy: Boolean,
    billingStatusMessage: String?,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onStartCheckout: (PlanTier) -> Unit,
    onOpenBillingPortal: () -> Unit,
    onRefreshStatus: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    .widthIn(max = 820.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SectionHeader(
                    eyebrow = "Stripe Checkout · Web / Direct Distribution",
                    title = stringResource(R.string.title_plans_billing)
                )

                // Test Mode Banner
                Surface(
                    color = ElectricViolet.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.CreditCard, contentDescription = null, tint = ElectricViolet, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.billing_test_mode_banner),
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricViolet
                        )
                    }
                }

                if (!isBackendConfigured) {
                    Surface(
                        color = RiskWarning.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RiskWarning.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = RiskWarning, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Deploy the standalone stripe-backend/ service and set BILLING_BACKEND_URL in AI Studio Secrets to launch Stripe-hosted Checkout. No Stripe secret keys are ever stored in this app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                if (currentUser == null) {
                    GoogleSignInPromptCard(
                        title = "Sign in to link your subscription",
                        subtitle = "Subscriptions are securely bound to your Google account and verified server-side via Stripe webhooks.",
                        onAuthSuccess = onAuthSuccess,
                        onAuthError = onAuthError
                    )
                } else {
                    // Verified Current Entitlement Card
                    val activeAccent = if (entitlement.isPaidActive) RiskSafe else ElectricCyan
                    GlassPanel(accentGlow = activeAccent, contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, tint = activeAccent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "VERIFIED ENTITLEMENT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = activeAccent
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                CyberPillBadge(
                                    text = "${entitlement.tier.displayName} · ${entitlement.subscriptionStatus}",
                                    color = activeAccent
                                )
                            }

                            Text(
                                text = "${currentUser.displayName}${currentUser.email?.let { " · $it" }.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            val periodEnd = entitlement.currentPeriodEnd?.toDate()
                            if (periodEnd != null) {
                                val fmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                                Text(
                                    text = if (entitlement.cancelAtPeriodEnd) {
                                        "Cancels on ${fmt.format(periodEnd)}"
                                    } else {
                                        "Current period ends ${fmt.format(periodEnd)}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (entitlement.cancelAtPeriodEnd) RiskWarning else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onRefreshStatus,
                                    enabled = !isBusy && isBackendConfigured,
                                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("billing_refresh_status_button")
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                    } else {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Verify Status", maxLines = 1)
                                    }
                                }
                                if (entitlement.isPaidActive) {
                                    OutlinedButton(
                                        onClick = onOpenBillingPortal,
                                        enabled = !isBusy && isBackendConfigured,
                                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.55f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricViolet),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("billing_portal_button")
                                    ) {
                                        Icon(Icons.Filled.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Manage", maxLines = 1)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = onSignOut,
                                border = BorderStroke(1.dp, GlassBorderGlow),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("billing_sign_out_button")
                            ) {
                                Text(stringResource(R.string.cta_sign_out))
                            }
                        }
                    }
                }

                if (!billingStatusMessage.isNullOrBlank()) {
                    Surface(
                        color = MidnightNavy.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = billingStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ElectricCyan,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Plan Cards (Free, Pro, Premium)
        items(planSpecs, key = { it.tier.name }) { spec ->
            val isCurrent = entitlement.tier == spec.tier && (spec.tier == PlanTier.FREE || entitlement.isPaidActive)
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .testTag("plan_card_${spec.tier.name.lowercase()}"),
                accentGlow = if (isCurrent) spec.accent else spec.accent.copy(alpha = 0.65f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = spec.tier.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isCurrent) {
                                CyberPillBadge(text = "ACTIVE", color = RiskSafe)
                            }
                            Text(
                                text = spec.tier.monthlyLabel,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = spec.accent
                            )
                        }
                    }

                    Text(
                        text = spec.tagline,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        spec.features.forEach { feat ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = spec.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = feat,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }

                    if (spec.tier != PlanTier.FREE) {
                        CyberPrimaryButton(
                            text = if (isCurrent) "Active (${spec.tier.displayName})" else "Upgrade to ${spec.tier.displayName} (Stripe)",
                            onClick = { onStartCheckout(spec.tier) },
                            enabled = !isCurrent && !isBusy && currentUser != null && isBackendConfigured,
                            icon = Icons.Filled.OpenInBrowser,
                            testTag = "plan_checkout_${spec.tier.name.lowercase()}",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Read-only verified Payment History
        if (currentUser != null && payments.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 820.dp)
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "VERIFIED PAYMENT EVENTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
            items(payments, key = { it.id }) { pay ->
                val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
                val dollars = String.format(Locale.US, "$%.2f", pay.amountTotal / 100.0)
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 820.dp),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${pay.plan} · ${pay.status.uppercase()}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${pay.eventType} · ${pay.createdAt?.toDate()?.let { fmt.format(it) }.orEmpty()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = dollars,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = RiskSafe
                        )
                    }
                }
            }
        }

        // Security Guarantee Footer
        item {
            GlassPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp),
                accentGlow = RiskSafe,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = RiskSafe, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Paid plans are unlocked strictly by server-verified Stripe webhooks written to Firestore. Visiting a success URL never grants access on its own, and client apps cannot edit entitlements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
