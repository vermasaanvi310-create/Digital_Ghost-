package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.ActionDifficulty
import com.example.model.ActionPriority
import com.example.model.CategoryScore
import com.example.model.DirectEvidenceItem
import com.example.model.EvidenceOrigin
import com.example.model.FootprintAssessment
import com.example.model.NodeCategory
import com.example.model.ProtectionAction
import com.example.model.RiskCombination
import com.example.model.ShadowEdge
import com.example.model.ShadowNode
import com.example.model.StrangerInference
import com.example.model.UnknownGapItem
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private const val TAG = "DigitalGhostAI"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val SYSTEM_INSTRUCTION_TEXT = """
You are Digital Ghost, a defensive, ethical cybersecurity privacy-education engine.
Analyze ONLY the text and optional screenshot submitted by the user.
STRICT ETHICAL GUARDRAILS:
1. NEVER invent breached credentials, dark web records, leaked passwords, unsubmitted accounts, or real-world facts.
2. NEVER provide instructions for stalking, doxxing, harassment, social engineering attacks, or account compromise.
3. CLEARLY distinguish DIRECTLY DISCLOSED evidence from uncertain AI-GENERATED inferences. Assign realistic confidence percentages (20-95).
4. Explain that the exposure score (0-100) is a heuristic assessment based solely on the submitted sample.
5. Keep labels short and punchy for interactive graph visualization (2-4 words per node label).
6. Ensure every edge sourceId and targetId matches an exact node id in the nodes array.
7. Return valid JSON matching the requested schema strictly.
"""

class DigitalGhostAiRepository {

    private val responseSchema: Schema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall heuristic exposure score from 0 to 100"),
            "executiveSummary" to Schema.string(description = "Concise 2-3 sentence summary explaining what the submitted data exposes"),
            "categories" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "key" to Schema.enumeration(listOf("pii", "location", "behavior", "crossref", "sensitive")),
                        "label" to Schema.string(),
                        "score" to Schema.integer(description = "0 to 100"),
                        "explanation" to Schema.string()
                    )
                ),
                description = "Exactly 5 categories: pii, location, behavior, crossref, sensitive"
            ),
            "directEvidence" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "category" to Schema.enumeration(listOf("PII", "LOCATION", "ROUTINE", "WORK_EDU", "RELATIONSHIP", "SENSITIVE")),
                        "value" to Schema.string(),
                        "sourceSnippet" to Schema.string(),
                        "riskNote" to Schema.string()
                    )
                ),
                description = "Items directly stated in the submitted material"
            ),
            "inferences" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "title" to Schema.string(),
                        "inference" to Schema.string(),
                        "confidence" to Schema.integer(description = "Confidence percentage 10 to 95"),
                        "contributingEvidence" to Schema.array(items = Schema.string()),
                        "whyPossible" to Schema.string(),
                        "additionalInfoRequired" to Schema.string()
                    )
                ),
                description = "Potential inferences a stranger could make by combining submitted details"
            ),
            "unknowns" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "topic" to Schema.string(),
                        "reasonUnknown" to Schema.string()
                    )
                ),
                description = "Important details that remain unknown or unsupported by the submitted data"
            ),
            "riskCombinations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "title" to Schema.string(),
                        "severity" to Schema.enumeration(listOf("CRITICAL", "HIGH", "MEDIUM", "LOW")),
                        "elementsCombined" to Schema.array(items = Schema.string()),
                        "explanation" to Schema.string(),
                        "protectiveAdvice" to Schema.string()
                    )
                )
            ),
            "nodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "label" to Schema.string(description = "Short 2-3 word label"),
                        "category" to Schema.enumeration(listOf("PII", "LOCATION", "ROUTINE", "WORK_EDU", "RELATIONSHIP", "SENSITIVE", "INFERENCE")),
                        "origin" to Schema.enumeration(listOf("DIRECT", "INFERRED")),
                        "confidence" to Schema.integer(description = "0 to 100"),
                        "snippet" to Schema.string(),
                        "reasoning" to Schema.string()
                    )
                ),
                description = "5 to 12 graph nodes showing evidence and AI inferences"
            ),
            "edges" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sourceId" to Schema.string(),
                        "targetId" to Schema.string(),
                        "relationship" to Schema.string(description = "Short verb phrase like implies route"),
                        "confidence" to Schema.integer(),
                        "isInferenceLink" to Schema.boolean()
                    )
                )
            ),
            "protectionActions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(),
                        "title" to Schema.string(),
                        "description" to Schema.string(),
                        "priority" to Schema.enumeration(listOf("CRITICAL", "HIGH", "MEDIUM", "LOW")),
                        "difficulty" to Schema.enumeration(listOf("EASY", "MODERATE", "ADVANCED")),
                        "estimatedReduction" to Schema.integer(description = "Estimated score drop 2 to 25"),
                        "categoryLabel" to Schema.string()
                    )
                )
            )
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = responseSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(SYSTEM_INSTRUCTION_TEXT) }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen rejects ThinkingLevel.MINIMAL with HTTP 400; LOW minimizes latency safely.
        buildModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun analyzeFootprint(
        label: String,
        bioText: String,
        postsText: String,
        freeText: String,
        screenshot: Bitmap?,
        attachmentName: String?,
        onProgress: (stage: String, progress: Float) -> Unit
    ): FootprintAssessment {
        val combinedSubmission = buildString {
            if (bioText.isNotBlank()) {
                appendLine("=== PUBLIC BIO / PROFILE ===")
                appendLine(bioText.trim())
                appendLine()
            }
            if (postsText.isNotBlank()) {
                appendLine("=== SAMPLE POSTS / CAPTIONS ===")
                appendLine(postsText.trim())
                appendLine()
            }
            if (freeText.isNotBlank()) {
                appendLine("=== ADDITIONAL TEXT / DOCUMENT ===")
                if (!attachmentName.isNullOrBlank()) {
                    appendLine("(Uploaded file: $attachmentName)")
                }
                appendLine(freeText.trim())
            }
        }.trim()

        val promptText = buildString {
            appendLine("Analyze this user-submitted digital footprint sample for potential privacy exposure.")
            if (screenshot != null) {
                appendLine("An optional screenshot image is also attached; inspect visible text, badges, street signs, usernames, or metadata clues strictly visible inside the image.")
            }
            appendLine("Clearly separate directly visible facts from inferred patterns, and explain what remains unknown.")
            appendLine()
            appendLine(combinedSubmission.ifBlank { "(Image-only submission)" })
        }

        val inputContent = content {
            if (screenshot != null) {
                image(screenshot)
            }
            text(promptText)
        }

        onProgress("Initializing encrypted analysis channel…", 0.14f)

        var usedModel = PRIMARY_MODEL
        val rawJson = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                streamJson(primaryModel, inputContent, onProgress)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL", e)
            usedModel = FALLBACK_MODEL
            onProgress("Switching to high-speed failover engine…", 0.25f)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamJson(fallbackModel, inputContent, onProgress)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; failing over to $FALLBACK_MODEL", e)
            usedModel = FALLBACK_MODEL
            onProgress("Switching to high-speed failover engine…", 0.25f)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamJson(fallbackModel, inputContent, onProgress)
            }
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty analysis response.")
        }

        onProgress("Building Shadow Map & Risk Matrix…", 0.92f)
        return parseAssessmentJson(
            rawJson = rawJson,
            label = label,
            sourceText = combinedSubmission,
            bioText = bioText,
            postsText = postsText,
            attachmentName = attachmentName,
            hasScreenshot = screenshot != null,
            modelUsed = usedModel
        )
    }

    private suspend fun streamJson(
        model: GenerativeModel,
        input: com.google.firebase.ai.type.Content,
        onProgress: (stage: String, progress: Float) -> Unit
    ): String {
        val buffer = StringBuilder()
        var chunkCount = 0
        model.generateContentStream(input).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                chunkCount++
                val pct = (0.22f + (chunkCount * 0.045f)).coerceAtMost(0.88f)
                val stage = when {
                    pct < 0.38f -> "Extracting direct identifiers & locations…"
                    pct < 0.56f -> "Cross-referencing routine & org signals…"
                    pct < 0.72f -> "Simulating stranger inference paths…"
                    else -> "Drafting prioritized protection plan…"
                }
                onProgress(stage, pct)
            }
        }
        return buffer.toString()
    }

    private fun parseAssessmentJson(
        rawJson: String,
        label: String,
        sourceText: String,
        bioText: String,
        postsText: String,
        attachmentName: String?,
        hasScreenshot: Boolean,
        modelUsed: String
    ): FootprintAssessment {
        // Direct parse without regex or fence stripping per Firebase AI Logic structured output contract.
        val root = JSONObject(rawJson)

        val overallScore = root.optInt("overallScore", 0).coerceIn(0, 100)
        val summary = root.optString("executiveSummary", "Analysis completed.")

        val categories = root.optJSONArray("categories").mapObjects { obj ->
            CategoryScore(
                key = obj.optString("key", "pii"),
                label = obj.optString("label", "Category"),
                score = obj.optInt("score", 0).coerceIn(0, 100),
                explanation = obj.optString("explanation", "")
            )
        }.ifEmpty {
            listOf(
                CategoryScore("pii", "PII & Identifiers", overallScore, "Derived from overall heuristic assessment.")
            )
        }

        val directEvidence = root.optJSONArray("directEvidence").mapObjectsIndexed { i, obj ->
            DirectEvidenceItem(
                id = obj.optString("id", "ev_$i"),
                category = parseCategory(obj.optString("category")),
                value = obj.optString("value", ""),
                sourceSnippet = obj.optString("sourceSnippet", "Submitted text"),
                riskNote = obj.optString("riskNote", "")
            )
        }.filter { it.value.isNotBlank() }

        val inferences = root.optJSONArray("inferences").mapObjectsIndexed { i, obj ->
            StrangerInference(
                id = obj.optString("id", "inf_$i"),
                title = obj.optString("title", "Potential Inference"),
                inference = obj.optString("inference", ""),
                confidence = obj.optInt("confidence", 50).coerceIn(0, 100),
                contributingEvidence = obj.optJSONArray("contributingEvidence").mapStrings(),
                whyPossible = obj.optString("whyPossible", ""),
                additionalInfoRequired = obj.optString("additionalInfoRequired", "Additional external context required.")
            )
        }

        val unknowns = root.optJSONArray("unknowns").mapObjects { obj ->
            UnknownGapItem(
                topic = obj.optString("topic", ""),
                reasonUnknown = obj.optString("reasonUnknown", "")
            )
        }.filter { it.topic.isNotBlank() }

        val riskCombinations = root.optJSONArray("riskCombinations").mapObjectsIndexed { i, obj ->
            RiskCombination(
                id = obj.optString("id", "rc_$i"),
                title = obj.optString("title", "Combined Risk"),
                severity = parsePriority(obj.optString("severity")),
                elementsCombined = obj.optJSONArray("elementsCombined").mapStrings(),
                explanation = obj.optString("explanation", ""),
                protectiveAdvice = obj.optString("protectiveAdvice", "")
            )
        }

        val rawNodes = root.optJSONArray("nodes").mapObjectsIndexed { i, obj ->
            val cat = parseCategory(obj.optString("category"))
            val orig = if (obj.optString("origin").equals("INFERRED", ignoreCase = true) || cat == NodeCategory.INFERENCE) {
                EvidenceOrigin.INFERRED
            } else {
                EvidenceOrigin.DIRECT
            }
            ShadowNode(
                id = obj.optString("id", "n_$i"),
                label = obj.optString("label", "Signal ${i + 1}"),
                category = cat,
                origin = orig,
                confidence = obj.optInt("confidence", if (orig == EvidenceOrigin.DIRECT) 95 else 65).coerceIn(0, 100),
                snippet = obj.optString("snippet", ""),
                reasoning = obj.optString("reasoning", "")
            )
        }

        val validNodeIds = rawNodes.map { it.id }.toSet()
        val edges = root.optJSONArray("edges").mapObjects { obj ->
            ShadowEdge(
                sourceId = obj.optString("sourceId", ""),
                targetId = obj.optString("targetId", ""),
                relationship = obj.optString("relationship", "connects to"),
                confidence = obj.optInt("confidence", 70).coerceIn(0, 100),
                isInferenceLink = obj.optBoolean("isInferenceLink", false)
            )
        }.filter { it.sourceId in validNodeIds && it.targetId in validNodeIds && it.sourceId != it.targetId }

        val protectionActions = root.optJSONArray("protectionActions").mapObjectsIndexed { i, obj ->
            ProtectionAction(
                id = obj.optString("id", "act_$i"),
                title = obj.optString("title", "Review privacy setting"),
                description = obj.optString("description", ""),
                priority = parsePriority(obj.optString("priority")),
                difficulty = parseDifficulty(obj.optString("difficulty")),
                estimatedReduction = obj.optInt("estimatedReduction", 5).coerceIn(1, 30),
                categoryLabel = obj.optString("categoryLabel", "Privacy")
            )
        }

        return FootprintAssessment(
            id = UUID.randomUUID().toString(),
            timestampMs = System.currentTimeMillis(),
            label = label.ifBlank { "Scan ${System.currentTimeMillis() % 1000}" },
            overallScore = overallScore,
            executiveSummary = summary,
            categories = categories,
            directEvidence = directEvidence,
            inferences = inferences,
            unknowns = unknowns,
            riskCombinations = riskCombinations,
            nodes = rawNodes,
            edges = edges,
            protectionActions = protectionActions,
            sourceText = sourceText,
            bioText = bioText,
            postsText = postsText,
            attachmentName = attachmentName,
            hasScreenshot = hasScreenshot,
            isDemoData = false,
            modelUsed = modelUsed
        )
    }

    private fun parseCategory(value: String): NodeCategory = when (value.uppercase()) {
        "PII" -> NodeCategory.PII
        "LOCATION" -> NodeCategory.LOCATION
        "ROUTINE" -> NodeCategory.ROUTINE
        "WORK_EDU" -> NodeCategory.WORK_EDU
        "RELATIONSHIP" -> NodeCategory.RELATIONSHIP
        "SENSITIVE" -> NodeCategory.SENSITIVE
        else -> NodeCategory.INFERENCE
    }

    private fun parsePriority(value: String): ActionPriority = when (value.uppercase()) {
        "CRITICAL" -> ActionPriority.CRITICAL
        "HIGH" -> ActionPriority.HIGH
        "LOW" -> ActionPriority.LOW
        else -> ActionPriority.MEDIUM
    }

    private fun parseDifficulty(value: String): ActionDifficulty = when (value.uppercase()) {
        "EASY" -> ActionDifficulty.EASY
        "ADVANCED" -> ActionDifficulty.ADVANCED
        else -> ActionDifficulty.MODERATE
    }
}

private inline fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { idx ->
        optJSONObject(idx)?.let(transform)
    }
}

private inline fun <T> JSONArray?.mapObjectsIndexed(transform: (Int, JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { idx ->
        optJSONObject(idx)?.let { transform(idx, it) }
    }
}

private fun JSONArray?.mapStrings(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).map { optString(it, "") }.filter { it.isNotBlank() }
}
