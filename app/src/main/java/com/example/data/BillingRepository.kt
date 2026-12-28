package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.model.EntitlementRecord
import com.example.model.FootprintAssessment
import com.example.model.PaymentRecord
import com.example.model.PlanTier
import com.example.model.SavedScanSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "BillingRepository"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

data class VerifiedStatusResponse(
    val plan: PlanTier,
    val subscriptionStatus: String,
    val cancelAtPeriodEnd: Boolean,
    val currentPeriodEndMillis: Long?
)

class BillingRepository(context: Context) {
    // Always target the provisioned named Firestore database (never parameterless Firebase.firestore)
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    private val auth = Firebase.auth

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val backendBaseUrl: String
        get() = BuildConfig.BILLING_BACKEND_URL.trim().trimEnd('/')

    val isBackendConfigured: Boolean
        get() = backendBaseUrl.startsWith("https://") || backendBaseUrl.startsWith("http://")

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access account billing.")
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val cleanName = (user.displayName?.takeIf { it.isNotBlank() } ?: "Digital Ghost User").take(100)
            val emailVal = user.email?.take(254)
            val photoVal = user.photoUrl?.toString()?.take(500)

            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to emailVal,
                    "photoUrl" to photoVal,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updateMap = mapOf(
                    "displayName" to cleanName,
                    "email" to emailVal,
                    "photoUrl" to photoVal,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Read-only realtime listener for server-verified entitlements
    fun observeEntitlement(uid: String): Flow<EntitlementRecord> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "entitlements/$uid"
        emitAll(
            db.collection("entitlements").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        EntitlementRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: EntitlementRecord(
                        id = uid,
                        userId = uid,
                        plan = "FREE",
                        subscriptionStatus = "none",
                        cancelAtPeriodEnd = false
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    // Read-only realtime listener for verified Stripe payment metadata
    fun observePayments(uid: String): Flow<List<PaymentRecord>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/payments"
        emitAll(
            db.collection("users").document(uid).collection("payments")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        PaymentRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSavedScans(uid: String): Flow<List<SavedScanSummary>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/scans"
        emitAll(
            db.collection("users").document(uid).collection("scans")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SavedScanSummary::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveScanSummary(assessment: FootprintAssessment): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("scans").document()
            docPath = ref.path
            val payload = mapOf(
                "userId" to uid,
                "label" to assessment.label.ifBlank { "Exposure Scan" }.take(120),
                "overallScore" to assessment.overallScore.coerceIn(0, 100),
                "executiveSummary" to assessment.executiveSummary.take(1000),
                "directCount" to assessment.directEvidence.size.coerceIn(0, 200),
                "inferredCount" to assessment.inferences.size.coerceIn(0, 200),
                "demoFlag" to assessment.isDemoData,
                "modelUsed" to assessment.modelUsed.ifBlank { "gemini-4-hydrogen" }.take(64),
                "createdAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSavedScan(scanId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/scans/$scanId"
        return try {
            val uid = requireUserId()
            require(scanId.isNotBlank()) { "Scan ID required" }
            val ref = db.collection("users").document(uid).collection("scans").document(scanId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun getFirebaseIdToken(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google first.")
        return user.getIdToken(false).await().token
            ?: throw IllegalStateException("Unable to retrieve Firebase ID token.")
    }

    suspend fun createCheckoutSession(plan: PlanTier): Result<String> {
        if (plan == PlanTier.FREE) {
            return Result.failure(IllegalArgumentException("Free plan does not require checkout."))
        }
        if (!isBackendConfigured) {
            return Result.failure(
                IllegalStateException(
                    "BILLING_BACKEND_URL is not configured yet. Deploy stripe-backend/ and set BILLING_BACKEND_URL in Secrets."
                )
            )
        }
        return try {
            val idToken = getFirebaseIdToken()
            val bodyJson = JSONObject().put("plan", plan.name.lowercase()).toString()
            val request = Request.Builder()
                .url("$backendBaseUrl/api/stripe/create-checkout-session")
                .header("Authorization", "Bearer $idToken")
                .post(bodyJson.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val responseBody = withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = try {
                            JSONObject(raw).optString("error").ifBlank { "HTTP ${resp.code}" }
                        } catch (_: Exception) {
                            "Checkout request failed (HTTP ${resp.code})."
                        }
                        throw IllegalStateException(msg)
                    }
                    raw
                }
            }
            val checkoutUrl = JSONObject(responseBody).optString("checkoutUrl")
            if (checkoutUrl.startsWith("https://")) {
                Result.success(checkoutUrl)
            } else {
                Result.failure(IllegalStateException("Backend returned an invalid Checkout URL."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createCheckoutSession failed", e)
            Result.failure(e)
        }
    }

    suspend fun createBillingPortalSession(): Result<String> {
        if (!isBackendConfigured) {
            return Result.failure(
                IllegalStateException("BILLING_BACKEND_URL is not configured yet.")
            )
        }
        return try {
            val idToken = getFirebaseIdToken()
            val request = Request.Builder()
                .url("$backendBaseUrl/api/stripe/create-portal-session")
                .header("Authorization", "Bearer $idToken")
                .post("{}".toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val raw = withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = try {
                            JSONObject(text).optString("error").ifBlank { "HTTP ${resp.code}" }
                        } catch (_: Exception) {
                            "Portal request failed (HTTP ${resp.code})."
                        }
                        throw IllegalStateException(msg)
                    }
                    text
                }
            }
            val portalUrl = JSONObject(raw).optString("portalUrl")
            if (portalUrl.startsWith("https://")) {
                Result.success(portalUrl)
            } else {
                Result.failure(IllegalStateException("Backend returned an invalid portal URL."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createBillingPortalSession failed", e)
            Result.failure(e)
        }
    }

    suspend fun verifyBillingStatusFromServer(syncWithStripe: Boolean = true): Result<VerifiedStatusResponse> {
        if (!isBackendConfigured) {
            return Result.failure(IllegalStateException("BILLING_BACKEND_URL is not configured yet."))
        }
        return try {
            val idToken = getFirebaseIdToken()
            val url = "$backendBaseUrl/api/billing/status" + if (syncWithStripe) "?sync=true" else ""
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $idToken")
                .get()
                .build()

            val raw = withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { resp ->
                    val text = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Status check failed (HTTP ${resp.code}).")
                    }
                    text
                }
            }
            val json = JSONObject(raw)
            val periodEnd = if (json.isNull("currentPeriodEndMillis")) null else json.optLong("currentPeriodEndMillis")
            Result.success(
                VerifiedStatusResponse(
                    plan = PlanTier.fromRaw(json.optString("plan")),
                    subscriptionStatus = json.optString("subscriptionStatus", "none"),
                    cancelAtPeriodEnd = json.optBoolean("cancelAtPeriodEnd", false),
                    currentPeriodEndMillis = periodEnd
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "verifyBillingStatusFromServer failed", e)
            Result.failure(e)
        }
    }
}
