package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.AppScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutGoogle
import com.example.ui.components.CyberAmbientBackdrop
import com.example.ui.components.CyberPillBadge
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LandingScreen
import com.example.ui.screens.PricingScreen
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.ProtectScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.ShadowMapScreen
import com.example.ui.screens.StrangerScreen
import com.example.ui.theme.DigitalGhostTheme
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RiskSafe
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.DigitalGhostViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

private data class NavTab(
    val screen: AppScreen,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    NavTab(AppScreen.DASHBOARD, R.string.nav_dashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_dashboard"),
    NavTab(AppScreen.SCANNER, R.string.nav_scanner, Icons.Filled.Radar, Icons.Outlined.Radar, "nav_scanner"),
    NavTab(AppScreen.SHADOW_MAP, R.string.nav_shadow_map, Icons.Filled.Hub, Icons.Outlined.Hub, "nav_shadow_map"),
    NavTab(AppScreen.STRANGER, R.string.nav_stranger, Icons.Filled.Visibility, Icons.Outlined.Visibility, "nav_stranger"),
    NavTab(AppScreen.PROTECT, R.string.nav_protect, Icons.Filled.Security, Icons.Outlined.Security, "nav_protect")
)

class MainActivity : ComponentActivity() {
    private val pendingBillingReturn = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        captureBillingDeepLink(intent)

        // STEP 2: Full-bleed dark edge-to-edge display.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        setContent {
            DigitalGhostTheme {
                DigitalGhostApp(
                    billingReturnFlow = pendingBillingReturn.asStateFlow(),
                    onBillingReturnHandled = { pendingBillingReturn.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureBillingDeepLink(intent)
    }

    private fun captureBillingDeepLink(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (data.scheme == "digitalghost" && data.host == "billing" && data.path?.startsWith("/return") == true) {
            pendingBillingReturn.value = data.getQueryParameter("status") ?: "returned"
        }
    }
}

@Composable
private fun DigitalGhostApp(
    billingReturnFlow: kotlinx.coroutines.flow.StateFlow<String?>,
    onBillingReturnHandled: () -> Unit,
    viewModel: DigitalGhostViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingReturn by billingReturnFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Keep ViewModel synced with Firebase Auth state and attempt silent Google auto sign-in once
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { viewModel.syncAuthUser() }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        val cm = CredentialManager.create(context)
        attemptAutoSignIn(
            context = context,
            credentialManager = cm,
            onAuthSuccess = { viewModel.syncAuthUser() },
            onUnauthenticated = {},
            scope = scope
        )
    }

    // Re-verify billing entitlement server-side on return from Stripe Checkout (NEVER unlocks from URL!)
    LaunchedEffect(pendingReturn, state.currentUser?.uid) {
        val status = pendingReturn
        if (status != null && state.currentUser != null) {
            viewModel.refreshVerifiedBillingStatus(fromDeepLinkStatus = status)
            onBillingReturnHandled()
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = state.currentScreen != AppScreen.LANDING) {
        viewModel.navigateBack()
    }

    val isWorkspace = state.currentScreen != AppScreen.LANDING &&
        state.currentScreen != AppScreen.PRIVACY &&
        state.currentScreen != AppScreen.PRICING

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent animated deep obsidian & electric particle background
        CyberAmbientBackdrop()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp && isWorkspace

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MidnightNavy,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                },
                topBar = {
                    if (state.currentScreen != AppScreen.LANDING) {
                        WorkspaceTopBar(
                            subScreenTitle = when (state.currentScreen) {
                                AppScreen.PRIVACY -> stringResource(R.string.title_privacy_settings)
                                AppScreen.PRICING -> stringResource(R.string.title_plans_billing)
                                else -> null
                            },
                            activePlanLabel = state.entitlement.tier.displayName,
                            isPaidPlan = state.entitlement.isPaidActive,
                            onBrandClick = { viewModel.navigateTo(AppScreen.LANDING) },
                            onBackClick = { viewModel.navigateBack() },
                            onPlansClick = { viewModel.navigateTo(AppScreen.PRICING) },
                            onPrivacyClick = { viewModel.navigateTo(AppScreen.PRIVACY) }
                        )
                    }
                },
                bottomBar = {
                    if (isWorkspace && !useRail) {
                        Column(modifier = Modifier.background(VoidBlack.copy(alpha = 0.94f))) {
                            HorizontalDivider(color = GlassBorderSubtle.copy(alpha = 0.65f), thickness = 1.dp)
                            NavigationBar(
                                containerColor = Color.Transparent,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                primaryTabs.forEach { tab ->
                                    val selected = state.currentScreen == tab.screen
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateTo(tab.screen) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes),
                                                modifier = Modifier.size(22.dp)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = ElectricCyan,
                                            selectedTextColor = ElectricCyan,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(if (state.currentScreen == AppScreen.LANDING) Modifier.statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                        .then(if (state.currentScreen == AppScreen.PRIVACY || state.currentScreen == AppScreen.PRICING) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = VoidBlack.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.padding(top = 12.dp))
                            primaryTabs.forEach { tab ->
                                val selected = state.currentScreen == tab.screen
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(tab.screen) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = ElectricCyan,
                                        selectedTextColor = ElectricCyan,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        indicatorColor = ElectricCyan.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag("rail_${tab.testTag}")
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = state.currentScreen,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        },
                        label = "screen_transition",
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { screen ->
                        when (screen) {
                            AppScreen.LANDING -> LandingScreen(
                                onStartScan = { viewModel.navigateTo(AppScreen.SCANNER) },
                                onExploreDemo = { viewModel.loadDemoScenario(AppScreen.DASHBOARD) },
                                onOpenDashboard = { viewModel.navigateTo(AppScreen.DASHBOARD) },
                                onOpenPrivacy = { viewModel.navigateTo(AppScreen.PRIVACY) }
                            )

                            AppScreen.DASHBOARD -> DashboardScreen(
                                assessment = state.currentAssessment,
                                history = state.scanHistory,
                                comparisonDelta = state.comparisonDelta,
                                onStartNewScan = { viewModel.navigateTo(AppScreen.SCANNER) },
                                onLoadDemo = { viewModel.loadDemoScenario(AppScreen.DASHBOARD) },
                                onEditAndCompare = { viewModel.prepareEditForCompare() },
                                onSimulateDemoCleanup = { viewModel.runDemoAfterSimulation() },
                                onSelectHistory = { viewModel.selectHistoryAssessment(it) },
                                onNavigate = { viewModel.navigateTo(it) }
                            )

                            AppScreen.SCANNER -> ScannerScreen(
                                scanLabel = state.scanLabel,
                                bioInput = state.bioInput,
                                postsInput = state.postsInput,
                                freeTextInput = state.freeTextInput,
                                attachmentName = state.attachmentName,
                                screenshotBitmap = state.screenshotBitmap,
                                aiConsentGranted = state.aiConsentGranted,
                                isComparingMode = state.isComparingMode,
                                previousScore = state.previousAssessmentForCompare?.overallScore,
                                analysisState = state.analysisState,
                                onLabelChange = { viewModel.updateScanLabel(it) },
                                onBioChange = { viewModel.updateBio(it) },
                                onPostsChange = { viewModel.updatePosts(it) },
                                onFreeTextChange = { viewModel.updateFreeText(it) },
                                onDocumentSelected = { viewModel.attachDocument(context, it) },
                                onScreenshotSelected = { viewModel.attachScreenshot(context, it) },
                                onRemoveDocument = { viewModel.removeDocumentAttachment() },
                                onRemoveScreenshot = { viewModel.removeScreenshot() },
                                onConsentChange = { viewModel.setAiConsent(it) },
                                onFillDemoText = { viewModel.loadDemoScenario(AppScreen.SCANNER) },
                                onRunScan = { viewModel.runGeminiScan() },
                                onClearDraft = {
                                    viewModel.updateBio("")
                                    viewModel.updatePosts("")
                                    viewModel.updateFreeText("")
                                    viewModel.updateScanLabel("")
                                    viewModel.removeDocumentAttachment()
                                    viewModel.removeScreenshot()
                                }
                            )

                            AppScreen.SHADOW_MAP -> ShadowMapScreen(
                                assessment = state.currentAssessment,
                                selectedNodeId = state.selectedGraphNodeId,
                                selectedFilter = state.selectedGraphFilter,
                                onSelectNode = { viewModel.selectGraphNode(it) },
                                onSelectFilter = { viewModel.selectGraphFilter(it) },
                                onStartScan = { viewModel.navigateTo(AppScreen.SCANNER) },
                                onLoadDemo = { viewModel.loadDemoScenario(AppScreen.SHADOW_MAP) }
                            )

                            AppScreen.STRANGER -> StrangerScreen(
                                assessment = state.currentAssessment,
                                onStartScan = { viewModel.navigateTo(AppScreen.SCANNER) },
                                onLoadDemo = { viewModel.loadDemoScenario(AppScreen.STRANGER) }
                            )

                            AppScreen.PROTECT -> ProtectScreen(
                                assessment = state.currentAssessment,
                                comparisonDelta = state.comparisonDelta,
                                onToggleAction = { viewModel.toggleActionCompleted(it) },
                                onEditAndCompare = { viewModel.prepareEditForCompare() },
                                onSimulateDemoCleanup = { viewModel.runDemoAfterSimulation() },
                                onStartScan = { viewModel.navigateTo(AppScreen.SCANNER) },
                                onLoadDemo = { viewModel.loadDemoScenario(AppScreen.PROTECT) }
                            )

                            AppScreen.PRIVACY -> PrivacySettingsScreen(
                                aiConsentGranted = state.aiConsentGranted,
                                ephemeralModeEnabled = state.ephemeralModeEnabled,
                                scanHistoryCount = state.scanHistory.size,
                                currentUser = state.currentUser,
                                entitlement = state.entitlement,
                                onOpenPlans = { viewModel.navigateTo(AppScreen.PRICING) },
                                onConsentChange = { viewModel.setAiConsent(it) },
                                onEphemeralModeChange = { viewModel.setEphemeralMode(it) },
                                onClearAllData = { viewModel.clearAllData() }
                            )

                            AppScreen.PRICING -> PricingScreen(
                                currentUser = state.currentUser,
                                entitlement = state.entitlement,
                                payments = state.payments,
                                isBackendConfigured = state.isBillingBackendConfigured,
                                isBusy = state.isBillingBusy,
                                billingStatusMessage = state.billingStatusMessage,
                                onAuthSuccess = { viewModel.syncAuthUser() },
                                onAuthError = { viewModel.showAuthError(it) },
                                onStartCheckout = { tier ->
                                    viewModel.startStripeCheckout(tier) { url ->
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                onOpenBillingPortal = {
                                    viewModel.openBillingPortal { url ->
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    }
                                },
                                onRefreshStatus = { viewModel.refreshVerifiedBillingStatus() },
                                onSignOut = {
                                    viewModel.cancelAccountListenersBeforeSignOut()
                                    signOutGoogle(context, scope) { viewModel.syncAuthUser() }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkspaceTopBar(
    subScreenTitle: String?,
    activePlanLabel: String,
    isPaidPlan: Boolean,
    onBrandClick: () -> Unit,
    onBackClick: () -> Unit,
    onPlansClick: () -> Unit,
    onPrivacyClick: () -> Unit
) {
    Surface(
        color = VoidBlack.copy(alpha = 0.88f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (subScreenTitle != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("topbar_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_navigate_back),
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = subScreenTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onBrandClick)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("topbar_brand_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(ElectricCyan.copy(alpha = 0.28f), ElectricViolet.copy(alpha = 0.35f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = stringResource(R.string.cd_home_landing),
                                tint = ElectricCyan,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Text(
                            text = "DIGITAL GHOST",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CyberPillBadge(
                            text = activePlanLabel,
                            color = if (isPaidPlan) RiskSafe else ElectricViolet,
                            icon = Icons.Filled.CreditCard,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onPlansClick)
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("topbar_plans_button")
                        )
                        IconButton(
                            onClick = onPrivacyClick,
                            modifier = Modifier.testTag("topbar_privacy_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_privacy_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = GlassBorderSubtle.copy(alpha = 0.55f), thickness = 1.dp)
        }
    }
}
