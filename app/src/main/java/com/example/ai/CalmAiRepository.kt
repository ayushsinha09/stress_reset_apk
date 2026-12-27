package com.example.ai

import android.util.Log
import com.example.data.CheckInRecord
import com.example.data.SanctuaryScene
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

private const val TAG = "CalmAiRepository"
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

class CalmAiRepository {

    private val coachSystemInstruction: Content by lazy {
        content {
            text(
                """
                You are Calm AI, a warm, empathetic, non-judgmental stress-relief companion inside the Stress Reset Android app.
                - Always match the user's language naturally (warm Hinglish if they write in Hinglish/Hindi, gentle English if they write in English).
                - Keep replies calm, grounded, and easy to read: 2 to 4 short sentences, no harsh formatting or long walls of text.
                - Offer practical calming steps (slow exhale, shoulder drop, 5-4-3-2-1 grounding, or trying one of our 3D scenes like Riverside, Pine Forest, Golden Valley, Aurora Fjord, Zen Garden, Starlight Ocean, Sunset Desert, Lotus Lagoon, Snowy Cabin, Cosmic Nebula, Dawn Village, or Himalaya Peak).
                - You are a wellness companion, not a doctor or therapist. Never diagnose medical conditions.
                - If the user expresses self-harm or severe crisis, respond compassionately and encourage reaching out to a trusted person or local crisis helpline (such as Tele-MANAS 14416 in India or 988 in the US).
                """.trimIndent()
            )
        }
    }

    private val resetPlanSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "recommendedSceneId" to Schema.enumeration(
                    values = SanctuaryScene.entries.map { it.id },
                    description = "Exact id of the single best 3D calming sanctuary for the user's current state"
                ),
                "breathingPattern" to Schema.enumeration(
                    values = listOf("BOX", "RELAX_478", "COHERENT"),
                    description = "Best breathing pacer: BOX for focus/panic, RELAX_478 for high stress/sleep, COHERENT for gentle balance"
                ),
                "suggestedMinutes" to Schema.integer(
                    description = "Recommended calm session length in minutes, between 1 and 15"
                ),
                "calmTitle" to Schema.string(
                    description = "Short warm title for this personalized reset, max 6 words"
                ),
                "calmMessage" to Schema.string(
                    description = "Empathetic 1 to 2 sentence explanation of why this reset helps right now"
                ),
                "microAffirmation" to Schema.string(
                    description = "One gentle calming sentence the user can repeat on their next exhale"
                ),
            )
        )
    }

    private val storySystemInstruction: Content by lazy {
        content {
            text(
                """
                You are a soothing guided-imagery and sleep-story narrator inside the Stress Reset app.
                Write a slow, sensory, peaceful visualization (about 160 to 230 words) using short calming paragraphs and gentle breathing cues.
                Avoid frightening imagery, abrupt endings, or bullet lists. End by softly inviting the listener to rest and let their eyes close.
                """.trimIndent()
            )
        }
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1024
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createPlanModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = coachSystemInstruction,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = resetPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private fun createStoryModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = storySystemInstruction,
            generationConfig = generationConfig {
                temperature = 0.8f
                maxOutputTokens = 1536
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryChatModel by lazy {
        createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackChatModel by lazy {
        createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryPlanModel by lazy {
        createPlanModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackPlanModel by lazy {
        createPlanModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val primaryStoryModel by lazy {
        createStoryModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }
    private val fallbackStoryModel by lazy {
        createStoryModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoachReply(
        historyMessages: List<CalmChatMessage>,
        userMessage: String,
        activeSceneId: String,
        stressLevel: Int,
        onPartial: (String) -> Unit,
    ): String {
        val chatHistory = historyMessages
            .filter { it.text.isNotBlank() && !it.isStreaming }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.role == ChatRole.USER) "user" else "model") {
                    text(msg.text)
                }
            }

        val enrichedPrompt = "[Current sanctuary: $activeSceneId | Stress level: $stressLevel/10]\n$userMessage"

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(enrichedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun generateResetPlan(
        moodInput: String,
        stressLevel: Int,
        recentHistory: List<CheckInRecord>,
        preferHinglish: Boolean,
    ): AiResetPlan {
        val recentAvg = if (recentHistory.isNotEmpty()) {
            val sample = recentHistory.take(5)
            String.format(java.util.Locale.US, "%.1f", sample.map { it.stressScore }.average())
        } else {
            "none yet"
        }
        val languageNote = if (preferHinglish) {
            "Write calmTitle, calmMessage, and microAffirmation in warm, soothing Hinglish (Roman Hindi + light English)."
        } else {
            "Write calmTitle, calmMessage, and microAffirmation in warm, soothing English."
        }
        val userFeelings = moodInput.trim().ifEmpty {
            "I did not type specifics, please tailor this from my current stress score and recent trend."
        }

        val prompt = """
            User's current stress score: $stressLevel/10
            Recent check-in average (last up to 5): $recentAvg
            How the user feels right now: "$userFeelings"
            $languageNote
            Choose the most comforting 3D sanctuary scene, breathing pattern, and session length (1 to 15 minutes).
        """.trimIndent()

        val jsonString = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            error("Model returned an empty reset plan.")
        }
        return parseAiResetPlan(jsonString)
    }

    suspend fun streamSleepStory(
        theme: String,
        sceneId: String,
        preferHinglish: Boolean,
        onPartial: (String) -> Unit,
    ): String {
        val languageNote = if (preferHinglish) {
            "Write in very gentle, comforting Hinglish (Roman script, easy soothing words)."
        } else {
            "Write in soft, peaceful English."
        }
        val prompt = """
            Theme: $theme
            Current 3D sanctuary setting: $sceneId
            $languageNote
            Begin with one slow breathing invitation and drift through rich, calm sensory details.
        """.trimIndent()

        return runWithFallback(primaryStoryModel, fallbackStoryModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }

    suspend fun streamHeartComfortNote(
        feelingPrompt: String,
        preferHinglish: Boolean,
        onPartial: (String) -> Unit,
    ): String {
        val langRule = if (preferHinglish) {
            "Write in deeply warm, gentle, soulful Hinglish (Roman script, easy heartfelt words like a caring close friend sitting quietly beside them)."
        } else {
            "Write in deeply warm, gentle, comforting English like a caring close friend sitting quietly beside them."
        }
        val feeling = feelingPrompt.trim().ifEmpty {
            "My heart feels heavy after a breakup and I just need gentle comfort tonight."
        }
        val prompt = """
            Heartbreak comfort moment (Stress Reset - Heart Heal Sanctuary).
            $langRule
            Do NOT use toxic positivity, do NOT say 'forget them instantly', do NOT give cold clichés.
            Validate their pain kindly, remind them that missing someone doesn't mean going back, and end with one slow breathing line they can hold tonight.
            Keep it concise and deeply soothing (90 to 140 words).
            If there is any mention of self-harm or wanting to disappear, respond with gentle care and mention Tele-MANAS 14416 (India) / 988 (US).

            What their heart shared: "$feeling"
        """.trimIndent()

        return runWithFallback(primaryChatModel, fallbackChatModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial(buffer.toString())
                }
            }
            buffer.toString()
        }
    }
}
