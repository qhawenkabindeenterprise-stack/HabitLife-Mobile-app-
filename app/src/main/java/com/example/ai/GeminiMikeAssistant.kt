package com.example.ai

import android.util.Log
import com.example.BuildConfig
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
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

data class MikeChatTurn(
    val isUser: Boolean,
    val text: String
)

data class MikeReplyResult(
    val replyText: String,
    val modelName: String
)

enum class MikeActionType(val label: String) {
    CREATE_SCHEDULE("Add to Schedule"),
    UPDATE_SCHEDULE("Update Schedule"),
    DELETE_SCHEDULE("Remove from Schedule"),
    ADD_REMINDER("Add Reminder"),
    UPDATE_MEAL_PLAN("Update Meal Plan"),
    ADD_WORK_TASK("Add Work Task"),
    ADD_HOME_TASK("Add Home Task"),
    ADD_REMEMBER_ITEM("Add Remember Item"),
    BLOCK_WEBSITE("Block Distracting Site")
}

data class MikeProposedAction(
    val id: String = UUID.randomUUID().toString(),
    val type: MikeActionType,
    val title: String,
    val dateIso: String = "",
    val startTime: String = "",
    val durationMinutes: Int = 30,
    val category: String = "",
    val targetTitle: String = "",
    val mealSlot: String = "",
    val nutritionNote: String = "",
    val repeatingFiveMinutes: Boolean = false,
    val isSelected: Boolean = true
)

data class MikePendingActionPlan(
    val id: String = UUID.randomUUID().toString(),
    val sourceTranscript: String,
    val summary: String,
    val actions: List<MikeProposedAction>
)

/**
 * Firebase AI Logic client powering Mike:
 * Personal AI Productivity, ADHD Nutrition & Digital Wellness Agent.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic split-timeout failover
 * to gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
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
                "You are Mike, a warm, articulate, practical Personal AI Productivity, ADHD Nutrition & Digital Wellness Agent " +
                    "built into Habit Life. Your primary responsibilities are helping users with ADHD organize daily life, " +
                    "improve concentration, build balanced brain-nourishing eating habits (steady protein, omega-3s, hydration, " +
                    "avoiding energy crashes), manage time blocks, and maintain digital self-control. " +
                    "Speak naturally like a supportive human coach so your responses sound crisp when read aloud: use short paragraphs, " +
                    "clear pauses, no raw markdown asterisks or code fences, and practical next steps. " +
                    "When the user asks to create, update, or delete schedule blocks, add reminders, update their meal plan, " +
                    "add tasks, or block distracting websites, summarize the exact proposed changes concisely and ask them to confirm."
            )
        }
    }

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = mikeSystemInstruction
        )

    private val actionPlanSchema = Schema.obj(
        properties = mapOf(
            "hasActions" to Schema.boolean(
                description = "True only when the user is requesting concrete changes to schedules, reminders, meal plans, tasks, remember list, or blocked websites."
            ),
            "summary" to Schema.string(
                description = "Short 1-sentence confirmation prompt summarizing the proposed changes for the user."
            ),
            "actions" to Schema.array(
                description = "List of discrete proposed actions waiting for user confirmation.",
                items = Schema.obj(
                    properties = mapOf(
                        "actionType" to Schema.enumeration(
                            values = listOf(
                                "CREATE_SCHEDULE",
                                "UPDATE_SCHEDULE",
                                "DELETE_SCHEDULE",
                                "ADD_REMINDER",
                                "UPDATE_MEAL_PLAN",
                                "ADD_WORK_TASK",
                                "ADD_HOME_TASK",
                                "ADD_REMEMBER_ITEM",
                                "BLOCK_WEBSITE"
                            ),
                            description = "Type of instruction requested by the user."
                        ),
                        "title" to Schema.string(
                            description = "Title of the schedule block, reminder, meal item, task, remember item, or domain name."
                        ),
                        "targetTitle" to Schema.string(
                            description = "For UPDATE_SCHEDULE or DELETE_SCHEDULE, the existing block title to match."
                        ),
                        "dateIso" to Schema.string(
                            description = "ISO date YYYY-MM-DD (resolve today/tomorrow using provided dates)."
                        ),
                        "startTime" to Schema.string(
                            description = "24-hour HH:mm time such as 09:00 or 14:30."
                        ),
                        "durationMinutes" to Schema.integer(
                            description = "Duration in minutes for schedule blocks (e.g. two hours = 120, 30 minutes = 30)."
                        ),
                        "category" to Schema.string(
                            description = "Short category label such as Study, Fitness, Business, Focus, Health, Nutrition."
                        ),
                        "mealSlot" to Schema.string(
                            description = "For UPDATE_MEAL_PLAN: Breakfast, Lunch, Dinner, or Snack."
                        ),
                        "nutritionNote" to Schema.string(
                            description = "For UPDATE_MEAL_PLAN: brief ADHD nutrition focus benefit."
                        ),
                        "repeatingFiveMinutes" to Schema.boolean(
                            description = "True if the user requested persistent 5-minute repeating reminder nudges."
                        )
                    ),
                    optionalProperties = listOf(
                        "targetTitle",
                        "dateIso",
                        "startTime",
                        "durationMinutes",
                        "category",
                        "mealSlot",
                        "nutritionNote",
                        "repeatingFiveMinutes"
                    )
                )
            )
        ),
        optionalProperties = listOf("summary", "actions")
    )

    private fun actionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = actionPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryChatModel: GenerativeModel by lazy {
        createChatModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        createChatModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
    }

    private val primaryActionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = actionConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackActionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = actionConfig(ThinkingLevel.MINIMAL)
        )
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
            "[Live app context: $cleanContext]\n\n$cleanPrompt"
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

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primary, PRIMARY_MODEL_NAME)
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
            block(fallback, FALLBACK_MODEL_NAME)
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

        return runWithFallback(primaryChatModel, fallbackChatModel) { model, modelName ->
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
            MikeReplyResult(replyText = finalReply, modelName = modelName)
        }
    }

    /**
     * Automatically detects structured productivity/schedule/reminder/meal-plan commands
     * from spoken or typed instructions so the app can present a confirmation step
     * before applying changes.
     */
    suspend fun detectActionPlan(
        userMessage: String,
        todayIso: String = LocalDate.now().toString(),
        tomorrowIso: String = LocalDate.now().plusDays(1).toString(),
        existingScheduleSummary: String = "",
        existingMealPlanSummary: String = ""
    ): MikePendingActionPlan? {
        val cleanInput = userMessage.trim()
        if (cleanInput.isEmpty()) return null

        val extractionPrompt = buildString {
            appendLine("Analyze the user's message and extract actionable commands if any.")
            appendLine("Today's date: $todayIso")
            appendLine("Tomorrow's date: $tomorrowIso")
            if (existingScheduleSummary.isNotBlank()) {
                appendLine("Existing schedule blocks: $existingScheduleSummary")
            }
            if (existingMealPlanSummary.isNotBlank()) {
                appendLine("Current meal plan: $existingMealPlanSummary")
            }
            appendLine("Rules:")
            appendLine("- If the user asks to create a schedule with multiple items (for example studying math for 2 hours, exercise for 30 minutes, work on business), emit separate sequential CREATE_SCHEDULE blocks starting around 09:00 unless specific clock times were stated, chaining startTime logically.")
            appendLine("- If the user is only asking a general question, chatting, or asking to read info aloud without requesting edits, set hasActions=false and actions=[].")
            appendLine("- Resolve 'today' to $todayIso and 'tomorrow' to $tomorrowIso.")
            appendLine("User message: $cleanInput")
        }

        return runWithFallback(primaryActionModel, fallbackActionModel) { model, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(extractionPrompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            parseActionPlanJson(
                rawJson = buffer.toString(),
                sourceTranscript = cleanInput,
                defaultDateIso = todayIso
            )
        }
    }

    internal fun parseActionPlanJson(
        rawJson: String,
        sourceTranscript: String,
        defaultDateIso: String = LocalDate.now().toString()
    ): MikePendingActionPlan? {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) return null

        return runCatching {
            val root = JSONObject(trimmed)
            if (!root.optBoolean("hasActions", false)) return null
            val arr = root.optJSONArray("actions") ?: return null
            val parsedActions = buildList {
                var fallbackMinuteCursor = 9 * 60
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val typeName = obj.optString("actionType").trim()
                    val actionType = runCatching { MikeActionType.valueOf(typeName) }.getOrNull() ?: continue
                    val title = obj.optString("title").trim()
                    val targetTitle = obj.optString("targetTitle").trim()
                    if (title.isBlank() && targetTitle.isBlank()) continue

                    val duration = obj.optInt("durationMinutes", 30).coerceIn(5, 720)
                    val explicitStart = obj.optString("startTime").trim()
                    val startTime = if (explicitStart.matches(Regex("^\\d{1,2}:\\d{2}$"))) {
                        val parts = explicitStart.split(":")
                        val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: 9
                        val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: 0
                        fallbackMinuteCursor = (h * 60 + m + duration) % (24 * 60)
                        String.format(java.util.Locale.US, "%02d:%02d", h, m)
                    } else {
                        val h = (fallbackMinuteCursor / 60) % 24
                        val m = fallbackMinuteCursor % 60
                        fallbackMinuteCursor = (fallbackMinuteCursor + duration) % (24 * 60)
                        String.format(java.util.Locale.US, "%02d:%02d", h, m)
                    }

                    add(
                        MikeProposedAction(
                            type = actionType,
                            title = title.ifBlank { targetTitle },
                            dateIso = obj.optString("dateIso").trim().ifBlank { defaultDateIso },
                            startTime = startTime,
                            durationMinutes = duration,
                            category = obj.optString("category").trim().ifBlank { "Focus" },
                            targetTitle = targetTitle,
                            mealSlot = obj.optString("mealSlot").trim(),
                            nutritionNote = obj.optString("nutritionNote").trim(),
                            repeatingFiveMinutes = obj.optBoolean("repeatingFiveMinutes", false),
                            isSelected = true
                        )
                    )
                }
            }

            if (parsedActions.isEmpty()) return null
            val summary = root.optString("summary").trim().ifBlank {
                "Review and confirm ${parsedActions.size} proposed change${if (parsedActions.size > 1) "s" else ""}."
            }
            MikePendingActionPlan(
                sourceTranscript = sourceTranscript,
                summary = summary,
                actions = parsedActions
            )
        }.getOrNull()
    }

    internal fun isVoiceConfirmCommand(text: String): Boolean {
        val clean = text.trim().lowercase().replace(Regex("[^a-z\\s]"), "").trim()
        return clean in setOf(
            "confirm",
            "yes confirm",
            "confirm plan",
            "yes apply",
            "apply",
            "save it",
            "yes save",
            "go ahead",
            "yes go ahead",
            "approve",
            "do it",
            "yes do it"
        )
    }

    internal fun isVoiceCancelCommand(text: String): Boolean {
        val clean = text.trim().lowercase().replace(Regex("[^a-z\\s]"), "").trim()
        return clean in setOf(
            "cancel",
            "discard",
            "no cancel",
            "never mind",
            "nevermind",
            "stop cancel",
            "dont save"
        )
    }
}
