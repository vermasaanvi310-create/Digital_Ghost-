package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppScreen {
    LANDING,
    DASHBOARD,
    SCANNER,
    SHADOW_MAP,
    STRANGER,
    PROTECT,
    PRIVACY,
    PRICING
}

enum class PlanTier(val displayName: String, val monthlyLabel: String, val rank: Int) {
    FREE("Free", "$0 / mo", 0),
    PRO("Pro", "$12 / mo", 1),
    PREMIUM("Premium", "$29 / mo", 2);

    companion object {
        fun fromRaw(raw: String?): PlanTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE
    }
}

data class AuthUserInfo(
    val uid: String,
    val displayName: String,
    val email: String?,
    val photoUrl: String?
)

@Keep
@IgnoreExtraProperties
data class EntitlementRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plan: String = "FREE",
    val subscriptionStatus: String = "none",
    val cancelAtPeriodEnd: Boolean = false,
    val currentPeriodEnd: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val tier: PlanTier get() = PlanTier.fromRaw(plan)
    val isPaidActive: Boolean
        get() = tier != PlanTier.FREE &&
            (subscriptionStatus.equals("active", ignoreCase = true) ||
                subscriptionStatus.equals("trialing", ignoreCase = true))
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val eventType: String = "",
    val plan: String = "FREE",
    val amountTotal: Long = 0L,
    val currency: String = "usd",
    val status: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedScanSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "",
    val overallScore: Long = 0L,
    val executiveSummary: String = "",
    val directCount: Long = 0L,
    val inferredCount: Long = 0L,
    val demoFlag: Boolean = false,
    val modelUsed: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class NodeCategory(val label: String) {
    PII("PII / Identifier"),
    LOCATION("Location"),
    ROUTINE("Daily Routine"),
    WORK_EDU("Work / Education"),
    RELATIONSHIP("Relationship"),
    SENSITIVE("Sensitive"),
    INFERENCE("AI Inference")
}

enum class EvidenceOrigin(val label: String) {
    DIRECT("Directly Disclosed"),
    INFERRED("AI Inference")
}

enum class ActionPriority(val label: String) {
    CRITICAL("Critical"),
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low")
}

enum class ActionDifficulty(val label: String) {
    EASY("Quick Win"),
    MODERATE("Moderate"),
    ADVANCED("Advanced")
}

data class CategoryScore(
    val key: String,
    val label: String,
    val score: Int,
    val explanation: String
)

data class ShadowNode(
    val id: String,
    val label: String,
    val category: NodeCategory,
    val origin: EvidenceOrigin,
    val confidence: Int, // 0..100
    val snippet: String,
    val reasoning: String
)

data class ShadowEdge(
    val sourceId: String,
    val targetId: String,
    val relationship: String,
    val confidence: Int,
    val isInferenceLink: Boolean
)

data class DirectEvidenceItem(
    val id: String,
    val category: NodeCategory,
    val value: String,
    val sourceSnippet: String,
    val riskNote: String
)

data class StrangerInference(
    val id: String,
    val title: String,
    val inference: String,
    val confidence: Int,
    val contributingEvidence: List<String>,
    val whyPossible: String,
    val additionalInfoRequired: String
)

data class UnknownGapItem(
    val topic: String,
    val reasonUnknown: String
)

data class RiskCombination(
    val id: String,
    val title: String,
    val severity: ActionPriority,
    val elementsCombined: List<String>,
    val explanation: String,
    val protectiveAdvice: String
)

data class ProtectionAction(
    val id: String,
    val title: String,
    val description: String,
    val priority: ActionPriority,
    val difficulty: ActionDifficulty,
    val estimatedReduction: Int,
    val categoryLabel: String,
    val isCompleted: Boolean = false
)

data class FootprintAssessment(
    val id: String,
    val timestampMs: Long,
    val label: String,
    val overallScore: Int,
    val executiveSummary: String,
    val categories: List<CategoryScore>,
    val directEvidence: List<DirectEvidenceItem>,
    val inferences: List<StrangerInference>,
    val unknowns: List<UnknownGapItem>,
    val riskCombinations: List<RiskCombination>,
    val nodes: List<ShadowNode>,
    val edges: List<ShadowEdge>,
    val protectionActions: List<ProtectionAction>,
    val sourceText: String,
    val bioText: String = "",
    val postsText: String = "",
    val attachmentName: String? = null,
    val hasScreenshot: Boolean = false,
    val isDemoData: Boolean = false,
    val modelUsed: String = "gemini-4-hydrogen"
)

data class ComparisonDelta(
    val previous: FootprintAssessment,
    val current: FootprintAssessment
) {
    val scoreDelta: Int get() = current.overallScore - previous.overallScore
    val improvedCategories: List<Triple<String, Int, Int>>
        get() = current.categories.mapNotNull { curr ->
            val prev = previous.categories.find { it.key == curr.key }
            if (prev != null && curr.score < prev.score) {
                Triple(curr.label, prev.score, curr.score)
            } else null
        }
    val removedEvidence: List<String>
        get() {
            val currSet = current.directEvidence.map { it.value.lowercase().trim() }.toSet()
            return previous.directEvidence
                .map { it.value }
                .filter { it.lowercase().trim() !in currSet }
        }
    val remainingCriticalCount: Int
        get() = current.riskCombinations.count {
            it.severity == ActionPriority.CRITICAL || it.severity == ActionPriority.HIGH
        }
}

sealed interface AnalysisUiState {
    data object Idle : AnalysisUiState
    data class Scanning(val stage: String, val progress: Float) : AnalysisUiState
    data class Success(val assessment: FootprintAssessment) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}
