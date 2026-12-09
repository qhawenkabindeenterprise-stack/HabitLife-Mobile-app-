package com.example.ai

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

data class MikeChatTurn(
    val isUser: Boolean,
    val text: String
)

data class MikeReplyResult(
    val replyText: String,
    val modelName: String
)

/**
 * Firebase AI Logic client powering Mike, the Habit Life AI coach.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover
 * to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) on transient failures.
 */
object GeminiMikeAssistant {

    private const val TAG = "GeminiMikeAssistant"
    const val ASSISTANT_NAME = "Mike"
    const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
    const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"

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
        "deadline exceeded"
    )

    private val mikeSystemInstruction: Content by lazy {
        content {
            text(
                "You are Mike, the calm, practical, encouraging AI habit coach inside the Habit Life app. " +
                    "You help users stay consistent with daily habits, Home Tasks, Work Tasks, focus timers, " +
                    "digital shield discipline, and Marlatt urge surfing. Keep replies focused, actionable, " +
                    "warm, and concise (2-5 short sentences or a clear bulleted micro-plan unless asked for more)."
            )
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = mikeSystemInstruction
        )

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        createModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
    }

    internal fun isTransientAiFailure(e: Exception): Boolean {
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

    internal fun buildContextualUserMessage(
        userPrompt: String,
        habitContextSummary: String
    ): String {
        val cleanPrompt = userPrompt.trim()
        val cleanContext = habitContextSummary.trim()
        return if (cleanContext.isBlank()) {
            cleanPrompt
        } else {
            "[User progress context: $cleanContext]\n\n$cleanPrompt"
        }
    }

    private fun buildHistoryContent(history: List<MikeChatTurn>): List<Content> =
        history.mapNotNull { turn ->
            val trimmed = turn.text.trim()
            if (trimmed.isEmpty()) return@mapNotNull null
            content(role = if (turn.isUser) "user" else "model") {
                text(trimmed)
            }
        }

    suspend fun streamChatReply(
        history: List<MikeChatTurn>,
        prompt: String,
        habitContextSummary: String,
        onPartialText: (String) -> Unit
    ): MikeReplyResult {
        val chatHistory = buildHistoryContent(history)
        val contextualMessage = buildContextualUserMessage(prompt, habitContextSummary)

        suspend fun executeOnModel(model: GenerativeModel, modelName: String): MikeReplyResult {
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(contextualMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            val finalReply = accumulated.toString().trim()
            if (finalReply.isEmpty()) {
                throw IllegalStateException("Mike received an empty response from $modelName.")
            }
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Mike reply completed via $modelName (${finalReply.length} chars)")
            }
            return MikeReplyResult(replyText = finalReply, modelName = modelName)
        }

        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                executeOnModel(primaryModel, PRIMARY_MODEL_NAME)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model $PRIMARY_MODEL_NAME timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Primary model $PRIMARY_MODEL_NAME failed with non-transient error", e)
                throw e
            }
            Log.w(TAG, "Primary model $PRIMARY_MODEL_NAME hit transient error; falling back", e)
        }

        return withTimeout(FALLBACK_TIMEOUT_MS) {
            executeOnModel(fallbackModel, FALLBACK_MODEL_NAME)
        }
    }
}
