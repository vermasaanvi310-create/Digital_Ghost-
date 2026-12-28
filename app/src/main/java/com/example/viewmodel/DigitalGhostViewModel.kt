package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.DigitalGhostAiRepository
import com.example.data.BillingRepository
import com.example.data.DemoScenario
import com.example.data.PrivacyPreferences
import com.example.model.AnalysisUiState
import com.example.model.AppScreen
import com.example.model.AuthUserInfo
import com.example.model.ComparisonDelta
import com.example.model.EntitlementRecord
import com.example.model.FootprintAssessment
import com.example.model.NodeCategory
import com.example.model.PaymentRecord
import com.example.model.PlanTier
import com.example.model.SavedScanSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.max

private const val TAG = "DigitalGhostVM"
private const val MAX_DOCUMENT_CHARS = 12_000
private const val MAX_IMAGE_EDGE_PX = 1024

data class DigitalGhostUiState(
    val currentScreen: AppScreen = AppScreen.LANDING,
    val previousScreen: AppScreen = AppScreen.DASHBOARD,
    val scanLabel: String = "",
    val bioInput: String = "",
    val postsInput: String = "",
    val freeTextInput: String = "",
    val attachmentName: String? = null,
    val screenshotUri: Uri? = null,
    val screenshotBitmap: Bitmap? = null,
    val aiConsentGranted: Boolean = false,
    val ephemeralModeEnabled: Boolean = true,
    val analysisState: AnalysisUiState = AnalysisUiState.Idle,
    val currentAssessment: FootprintAssessment? = null,
    val previousAssessmentForCompare: FootprintAssessment? = null,
    val scanHistory: List<FootprintAssessment> = emptyList(),
    val selectedGraphNodeId: String? = null,
    val selectedGraphFilter: NodeCategory? = null,
    val snackbarMessage: String? = null,
    val isComparingMode: Boolean = false,
    val currentUser: AuthUserInfo? = null,
    val entitlement: EntitlementRecord = EntitlementRecord(),
    val payments: List<PaymentRecord> = emptyList(),
    val savedScans: List<SavedScanSummary> = emptyList(),
    val isBillingBusy: Boolean = false,
    val billingStatusMessage: String? = null,
    val isBillingBackendConfigured: Boolean = false
) {
    val comparisonDelta: ComparisonDelta?
        get() {
            val prev = previousAssessmentForCompare
            val curr = currentAssessment
            return if (prev != null && curr != null && prev.id != curr.id) {
                ComparisonDelta(previous = prev, current = curr)
            } else null
        }

    val hasAnyInput: Boolean
        get() = bioInput.isNotBlank() ||
            postsInput.isNotBlank() ||
            freeTextInput.isNotBlank() ||
            screenshotBitmap != null
}

class DigitalGhostViewModel(application: Application) : AndroidViewModel(application) {
    private val aiRepository = DigitalGhostAiRepository()
    private val privacyPrefs = PrivacyPreferences(application.applicationContext)
    private val billingRepository = BillingRepository(application.applicationContext)
    private var accountListenersJob: Job? = null

    private val _uiState = MutableStateFlow(
        DigitalGhostUiState(isBillingBackendConfigured = billingRepository.isBackendConfigured)
    )
    val uiState: StateFlow<DigitalGhostUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            privacyPrefs.aiConsentFlow.collect { consent ->
                _uiState.update { it.copy(aiConsentGranted = consent) }
            }
        }
        viewModelScope.launch {
            privacyPrefs.ephemeralModeFlow.collect { ephemeral ->
                _uiState.update { it.copy(ephemeralModeEnabled = ephemeral) }
            }
        }
        syncAuthUser()
    }

    fun syncAuthUser() {
        val fbUser = Firebase.auth.currentUser
        if (fbUser == null || fbUser.uid.isBlank()) {
            accountListenersJob?.cancel()
            accountListenersJob = null
            _uiState.update {
                it.copy(
                    currentUser = null,
                    entitlement = EntitlementRecord(),
                    payments = emptyList(),
                    savedScans = emptyList(),
                    billingStatusMessage = null
                )
            }
            return
        }

        val info = AuthUserInfo(
            uid = fbUser.uid,
            displayName = fbUser.displayName?.takeIf { it.isNotBlank() } ?: "Digital Ghost User",
            email = fbUser.email,
            photoUrl = fbUser.photoUrl?.toString()
        )
        val sameUid = _uiState.value.currentUser?.uid == info.uid
        _uiState.update { it.copy(currentUser = info) }
        if (sameUid && accountListenersJob?.isActive == true) return

        accountListenersJob?.cancel()
        accountListenersJob = viewModelScope.launch {
            billingRepository.ensureUserProfile()

            launch {
                billingRepository.observeEntitlement(info.uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                        _uiState.update {
                            it.copy(billingStatusMessage = (fsErr ?: error).localizedMessage ?: "Failed to load entitlement.")
                        }
                    }
                    .collect { ent ->
                        _uiState.update { it.copy(entitlement = ent) }
                    }
            }

            launch {
                billingRepository.observePayments(info.uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { payList ->
                        _uiState.update { it.copy(payments = payList) }
                    }
            }

            launch {
                billingRepository.observeSavedScans(info.uid)
                    .catch { error ->
                        val fsErr = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsErr == null && error is CancellationException) throw error
                    }
                    .collect { saved ->
                        _uiState.update { it.copy(savedScans = saved) }
                    }
            }
        }
    }

    fun startStripeCheckout(plan: PlanTier, onOpenUrl: (String) -> Unit) {
        if (_uiState.value.currentUser == null) {
            _uiState.update { it.copy(snackbarMessage = "Sign in with Google first to upgrade.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBillingBusy = true, billingStatusMessage = "Creating secure Stripe Checkout session…") }
            val result = billingRepository.createCheckoutSession(plan)
            result.onSuccess { url ->
                _uiState.update {
                    it.copy(
                        isBillingBusy = false,
                        billingStatusMessage = "Opening Stripe-hosted Checkout (Test Mode). Access unlocks after server webhook verification."
                    )
                }
                onOpenUrl(url)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBillingBusy = false,
                        billingStatusMessage = err.localizedMessage ?: "Could not start Checkout.",
                        snackbarMessage = err.localizedMessage ?: "Could not start Checkout."
                    )
                }
            }
        }
    }

    fun openBillingPortal(onOpenUrl: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBillingBusy = true, billingStatusMessage = "Opening Stripe Billing Portal…") }
            val result = billingRepository.createBillingPortalSession()
            result.onSuccess { url ->
                _uiState.update { it.copy(isBillingBusy = false, billingStatusMessage = null) }
                onOpenUrl(url)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBillingBusy = false,
                        billingStatusMessage = err.localizedMessage ?: "Could not open portal."
                    )
                }
            }
        }
    }

    fun refreshVerifiedBillingStatus(fromDeepLinkStatus: String? = null) {
        if (_uiState.value.currentUser == null) return
        if (fromDeepLinkStatus == "cancelled") {
            _uiState.update {
                it.copy(
                    currentScreen = AppScreen.PRICING,
                    billingStatusMessage = "Checkout cancelled. Your verified plan remains unchanged.",
                    snackbarMessage = "Checkout cancelled."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBillingBusy = true,
                    currentScreen = if (fromDeepLinkStatus != null) AppScreen.PRICING else it.currentScreen,
                    billingStatusMessage = "Verifying subscription status with server…"
                )
            }
            val result = billingRepository.verifyBillingStatusFromServer(syncWithStripe = true)
            result.onSuccess { verified ->
                _uiState.update {
                    it.copy(
                        isBillingBusy = false,
                        billingStatusMessage = "Server verified: ${verified.plan.displayName} (${verified.subscriptionStatus}).",
                        snackbarMessage = "Verified plan: ${verified.plan.displayName}"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBillingBusy = false,
                        billingStatusMessage = err.localizedMessage ?: "Could not verify status with backend."
                    )
                }
            }
        }
    }

    fun saveCurrentScanSummary() {
        val assessment = _uiState.value.currentAssessment ?: return
        if (_uiState.value.currentUser == null) {
            _uiState.update { it.copy(snackbarMessage = "Sign in with Google to save scan summaries.") }
            return
        }
        viewModelScope.launch {
            val res = billingRepository.saveScanSummary(assessment)
            res.onSuccess {
                _uiState.update { it.copy(snackbarMessage = "Saved scan summary to your private Firestore vault.") }
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to save summary.") }
            }
        }
    }

    fun cancelAccountListenersBeforeSignOut() {
        accountListenersJob?.cancel()
        accountListenersJob = null
    }

    fun showAuthError(message: String) {
        _uiState.update { it.copy(snackbarMessage = message, billingStatusMessage = message) }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { state ->
            if (state.currentScreen == screen) state
            else state.copy(
                previousScreen = state.currentScreen,
                currentScreen = screen
            )
        }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value.currentScreen
        if (current == AppScreen.LANDING) return false
        val target = when (current) {
            AppScreen.PRIVACY, AppScreen.PRICING -> _uiState.value.previousScreen
                .takeIf { it != AppScreen.PRIVACY && it != AppScreen.PRICING } ?: AppScreen.DASHBOARD
            AppScreen.DASHBOARD -> AppScreen.LANDING
            else -> AppScreen.DASHBOARD
        }
        _uiState.update { it.copy(currentScreen = target) }
        return true
    }

    fun updateBio(value: String) = _uiState.update { it.copy(bioInput = value) }
    fun updatePosts(value: String) = _uiState.update { it.copy(postsInput = value) }
    fun updateFreeText(value: String) = _uiState.update { it.copy(freeTextInput = value) }
    fun updateScanLabel(value: String) = _uiState.update { it.copy(scanLabel = value) }

    fun setAiConsent(granted: Boolean) {
        viewModelScope.launch {
            privacyPrefs.setAiConsent(granted)
        }
    }

    fun setEphemeralMode(enabled: Boolean) {
        viewModelScope.launch {
            privacyPrefs.setEphemeralMode(enabled)
        }
    }

    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }

    fun selectGraphNode(nodeId: String?) = _uiState.update { it.copy(selectedGraphNodeId = nodeId) }
    fun selectGraphFilter(category: NodeCategory?) = _uiState.update { it.copy(selectedGraphFilter = category, selectedGraphNodeId = null) }

    fun attachDocument(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val (fileName, text) = withContext(Dispatchers.IO) {
                    val name = queryFileName(context, uri) ?: "uploaded_document.txt"
                    val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                        BufferedReader(InputStreamReader(stream)).use { reader ->
                            val sb = StringBuilder()
                            val buffer = CharArray(2048)
                            var read: Int
                            while (reader.read(buffer).also { read = it } != -1 && sb.length < MAX_DOCUMENT_CHARS) {
                                sb.append(buffer, 0, read)
                            }
                            sb.toString()
                        }
                    } ?: ""
                    name to content
                }
                if (text.isBlank()) {
                    _uiState.update { it.copy(snackbarMessage = "Could not extract text from $fileName.") }
                } else {
                    _uiState.update { state ->
                        val appended = if (state.freeTextInput.isBlank()) text
                        else "${state.freeTextInput.trim()}\n\n$text"
                        state.copy(
                            attachmentName = fileName,
                            freeTextInput = appended.take(MAX_DOCUMENT_CHARS),
                            snackbarMessage = "Loaded $fileName (${text.length} chars) locally."
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read document URI", e)
                _uiState.update { it.copy(snackbarMessage = "Unsupported file or read error.") }
            }
        }
    }

    fun attachScreenshot(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val bitmap = withContext(Dispatchers.IO) {
                    decodeScaledBitmap(context, uri)
                }
                if (bitmap != null) {
                    _uiState.update {
                        it.copy(
                            screenshotUri = uri,
                            screenshotBitmap = bitmap,
                            snackbarMessage = "Screenshot attached locally (${bitmap.width}×${bitmap.height})."
                        )
                    }
                } else {
                    _uiState.update { it.copy(snackbarMessage = "Could not decode selected image.") }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to decode screenshot", e)
                _uiState.update { it.copy(snackbarMessage = "Image load failed.") }
            }
        }
    }

    fun removeScreenshot() {
        _uiState.update { it.copy(screenshotUri = null, screenshotBitmap = null) }
    }

    fun removeDocumentAttachment() {
        _uiState.update { it.copy(attachmentName = null) }
    }

    fun prepareEditForCompare() {
        val current = _uiState.value.currentAssessment ?: return
        _uiState.update {
            it.copy(
                previousAssessmentForCompare = current,
                isComparingMode = true,
                bioInput = current.bioText.ifBlank { it.bioInput },
                postsInput = current.postsText.ifBlank { it.postsInput },
                freeTextInput = if (current.bioText.isBlank() && current.postsText.isBlank()) current.sourceText else it.freeTextInput,
                scanLabel = "${current.label} (Edited)",
                currentScreen = AppScreen.SCANNER,
                snackbarMessage = "Edit or remove details below, then re-scan to compare."
            )
        }
    }

    fun loadDemoScenario(openScreen: AppScreen = AppScreen.DASHBOARD) {
        val beforeDemo = DemoScenario.buildBeforeDemoAssessment()
        _uiState.update { state ->
            val updatedHistory = listOf(beforeDemo) + state.scanHistory.filterNot { it.id == beforeDemo.id }
            state.copy(
                bioInput = DemoScenario.BEFORE_BIO,
                postsInput = DemoScenario.BEFORE_POSTS,
                freeTextInput = DemoScenario.BEFORE_NOTES,
                scanLabel = "Demo · Maya Lin (Initial)",
                attachmentName = null,
                screenshotBitmap = null,
                screenshotUri = null,
                currentAssessment = beforeDemo,
                previousAssessmentForCompare = null,
                scanHistory = updatedHistory,
                analysisState = AnalysisUiState.Success(beforeDemo),
                selectedGraphNodeId = beforeDemo.nodes.firstOrNull { it.id == "i_commute" }?.id,
                selectedGraphFilter = null,
                isComparingMode = false,
                currentScreen = openScreen,
                snackbarMessage = "Loaded fictional Maya Lin demo scenario."
            )
        }
    }

    fun runDemoAfterSimulation() {
        val before = _uiState.value.currentAssessment
            ?.takeIf { it.isDemoData && it.id == "demo_before_maya_lin" }
            ?: DemoScenario.buildBeforeDemoAssessment()
        val after = DemoScenario.buildAfterDemoAssessment()
        _uiState.update { state ->
            val filtered = state.scanHistory.filterNot { it.id == after.id || it.id == before.id }
            state.copy(
                bioInput = DemoScenario.AFTER_BIO,
                postsInput = DemoScenario.AFTER_POSTS,
                freeTextInput = DemoScenario.AFTER_NOTES,
                scanLabel = "Demo · Maya Lin (Protected)",
                previousAssessmentForCompare = before,
                currentAssessment = after,
                scanHistory = listOf(after, before) + filtered,
                analysisState = AnalysisUiState.Success(after),
                selectedGraphNodeId = after.nodes.firstOrNull()?.id,
                isComparingMode = true,
                currentScreen = AppScreen.PROTECT,
                snackbarMessage = "Simulated cleanup complete: Score dropped ${before.overallScore} → ${after.overallScore}."
            )
        }
    }

    fun runGeminiScan() {
        val state = _uiState.value
        if (!state.aiConsentGranted) {
            _uiState.update {
                it.copy(snackbarMessage = "Please confirm analysis consent before running AI scan.")
            }
            return
        }
        if (!state.hasAnyInput) {
            _uiState.update {
                it.copy(snackbarMessage = "Enter text, upload a document, or attach a screenshot first.")
            }
            return
        }

        val previous = if (state.isComparingMode && state.previousAssessmentForCompare != null) {
            state.previousAssessmentForCompare
        } else {
            state.currentAssessment
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(analysisState = AnalysisUiState.Scanning("Preparing submission…", 0.08f))
            }
            try {
                val label = state.scanLabel.ifBlank {
                    "Live Scan #${state.scanHistory.size + 1}"
                }
                val result = aiRepository.analyzeFootprint(
                    label = label,
                    bioText = state.bioInput,
                    postsText = state.postsInput,
                    freeText = state.freeTextInput,
                    screenshot = state.screenshotBitmap,
                    attachmentName = state.attachmentName,
                    onProgress = { stage, pct ->
                        _uiState.update {
                            it.copy(analysisState = AnalysisUiState.Scanning(stage, pct))
                        }
                    }
                )

                _uiState.update { curr ->
                    curr.copy(
                        analysisState = AnalysisUiState.Success(result),
                        previousAssessmentForCompare = previous,
                        currentAssessment = result,
                        scanHistory = listOf(result) + curr.scanHistory,
                        selectedGraphNodeId = result.nodes.firstOrNull { it.origin.name == "INFERRED" }?.id
                            ?: result.nodes.firstOrNull()?.id,
                        selectedGraphFilter = null,
                        isComparingMode = previous != null,
                        currentScreen = AppScreen.DASHBOARD,
                        snackbarMessage = if (previous != null) {
                            val diff = result.overallScore - previous.overallScore
                            val sign = if (diff > 0) "+" else ""
                            "Scan complete · Score ${result.overallScore}/100 ($sign$diff vs previous)"
                        } else {
                            "AI footprint analysis complete · Score ${result.overallScore}/100"
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out after failover", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            "Analysis timed out after switching engines. Check connection or shorten input and try again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini analysis failed", e)
                _uiState.update {
                    it.copy(
                        analysisState = AnalysisUiState.Error(
                            e.localizedMessage ?: "AI analysis failed. Please check your connection and try again."
                        )
                    )
                }
            }
        }
    }

    fun selectHistoryAssessment(assessment: FootprintAssessment) {
        _uiState.update {
            it.copy(
                currentAssessment = assessment,
                selectedGraphNodeId = assessment.nodes.firstOrNull()?.id,
                selectedGraphFilter = null,
                analysisState = AnalysisUiState.Success(assessment),
                currentScreen = AppScreen.DASHBOARD
            )
        }
    }

    fun toggleActionCompleted(actionId: String) {
        _uiState.update { state ->
            val current = state.currentAssessment ?: return@update state
            val updatedActions = current.protectionActions.map { act ->
                if (act.id == actionId) act.copy(isCompleted = !act.isCompleted) else act
            }
            val updatedAssessment = current.copy(protectionActions = updatedActions)
            val updatedHistory = state.scanHistory.map {
                if (it.id == updatedAssessment.id) updatedAssessment else it
            }
            state.copy(
                currentAssessment = updatedAssessment,
                scanHistory = updatedHistory
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            if (!_uiState.value.ephemeralModeEnabled) {
                privacyPrefs.resetAllPreferences()
            }
            _uiState.update { state ->
                DigitalGhostUiState(
                    currentScreen = AppScreen.DASHBOARD,
                    aiConsentGranted = state.aiConsentGranted,
                    ephemeralModeEnabled = state.ephemeralModeEnabled,
                    currentUser = state.currentUser,
                    entitlement = state.entitlement,
                    payments = state.payments,
                    savedScans = state.savedScans,
                    isBillingBackendConfigured = state.isBillingBackendConfigured,
                    snackbarMessage = "All scan submissions, history, and attachments cleared."
                )
            }
        }
    }

    private fun queryFileName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val maxSide = max(boundsOpts.outWidth, boundsOpts.outHeight)
        var sampleSize = 1
        while (maxSide / sampleSize > MAX_IMAGE_EDGE_PX * 2) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val largest = max(raw.width, raw.height)
        return if (largest > MAX_IMAGE_EDGE_PX) {
            val scale = MAX_IMAGE_EDGE_PX.toFloat() / largest.toFloat()
            Bitmap.createScaledBitmap(
                raw,
                (raw.width * scale).toInt().coerceAtLeast(1),
                (raw.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            raw
        }
    }
}
