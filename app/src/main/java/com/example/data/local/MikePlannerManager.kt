package com.example.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

data class MikeScheduleBlock(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val dateIso: String,
    val startTime: String = "09:00",
    val durationMinutes: Int = 30,
    val category: String = "Focus",
    val isCompleted: Boolean = false
)

data class AdhdMealPlanEntry(
    val id: String = UUID.randomUUID().toString(),
    val mealSlot: String,
    val title: String,
    val nutritionNote: String,
    val suggestedTime: String = "08:00"
)

object MikePlannerManager {
    private const val PREFS_NAME = "habit_life_mike_planner"
    private const val KEY_SCHEDULES_JSON = "mike_schedules_json"
    private const val KEY_MEAL_PLAN_JSON = "mike_meal_plan_json"
    private const val KEY_VOICE_RESPONSES_ENABLED = "mike_voice_responses_enabled"

    fun isVoiceResponsesEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_VOICE_RESPONSES_ENABLED, true)
    }

    fun setVoiceResponsesEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_VOICE_RESPONSES_ENABLED, enabled)
            .apply()
    }

    fun getScheduleBlocks(context: Context): List<MikeScheduleBlock> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULES_JSON, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return parseSchedulesJson(raw)
    }

    fun addScheduleBlocks(context: Context, newBlocks: List<MikeScheduleBlock>): List<MikeScheduleBlock> {
        val current = getScheduleBlocks(context).toMutableList()
        newBlocks.forEach { block ->
            if (block.title.isNotBlank()) {
                current.add(block)
            }
        }
        val sorted = current.sortedWith(compareBy<MikeScheduleBlock> { it.dateIso }.thenBy { it.startTime })
        saveSchedules(context, sorted)
        return sorted
    }

    fun updateScheduleBlock(
        context: Context,
        targetIdOrTitle: String,
        newTitle: String? = null,
        newDateIso: String? = null,
        newStartTime: String? = null,
        newDurationMinutes: Int? = null
    ): List<MikeScheduleBlock> {
        val needle = targetIdOrTitle.trim().lowercase()
        val updated = getScheduleBlocks(context).map { block ->
            val matches = block.id == targetIdOrTitle ||
                (needle.isNotBlank() && block.title.lowercase().contains(needle)) ||
                needle.contains(block.title.lowercase())
            if (matches) {
                block.copy(
                    title = newTitle?.takeIf { it.isNotBlank() } ?: block.title,
                    dateIso = newDateIso?.takeIf { it.isNotBlank() } ?: block.dateIso,
                    startTime = newStartTime?.takeIf { it.isNotBlank() } ?: block.startTime,
                    durationMinutes = newDurationMinutes?.takeIf { it > 0 } ?: block.durationMinutes
                )
            } else {
                block
            }
        }.sortedWith(compareBy<MikeScheduleBlock> { it.dateIso }.thenBy { it.startTime })
        saveSchedules(context, updated)
        return updated
    }

    fun toggleScheduleCompleted(context: Context, blockId: String): List<MikeScheduleBlock> {
        val updated = getScheduleBlocks(context).map { block ->
            if (block.id == blockId) block.copy(isCompleted = !block.isCompleted) else block
        }
        saveSchedules(context, updated)
        return updated
    }

    fun deleteScheduleBlock(
        context: Context,
        idOrTitle: String,
        dateIso: String? = null
    ): List<MikeScheduleBlock> {
        val needle = idOrTitle.trim().lowercase()
        val updated = getScheduleBlocks(context).filterNot { block ->
            val dateMatches = dateIso.isNullOrBlank() || block.dateIso == dateIso
            val nameMatches = block.id == idOrTitle ||
                (needle.isNotBlank() && block.title.lowercase().contains(needle))
            dateMatches && nameMatches
        }
        saveSchedules(context, updated)
        return updated
    }

    fun getMealPlan(context: Context): List<AdhdMealPlanEntry> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_MEAL_PLAN_JSON, null)
            .orEmpty()
        if (raw.isBlank()) {
            val defaults = defaultAdhdMealPlan()
            saveMealPlan(context, defaults)
            return defaults
        }
        val parsed = parseMealPlanJson(raw)
        return if (parsed.isEmpty()) {
            val defaults = defaultAdhdMealPlan()
            saveMealPlan(context, defaults)
            defaults
        } else {
            parsed
        }
    }

    fun upsertMealSlot(
        context: Context,
        mealSlot: String,
        title: String,
        nutritionNote: String,
        suggestedTime: String? = null
    ): List<AdhdMealPlanEntry> {
        val cleanSlot = normalizeMealSlot(mealSlot)
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return getMealPlan(context)

        val current = getMealPlan(context).toMutableList()
        val existingIdx = current.indexOfFirst { it.mealSlot.equals(cleanSlot, ignoreCase = true) }
        val resolvedTime = suggestedTime?.takeIf { it.isNotBlank() }
            ?: current.getOrNull(existingIdx)?.suggestedTime
            ?: defaultTimeForSlot(cleanSlot)

        val entry = AdhdMealPlanEntry(
            id = current.getOrNull(existingIdx)?.id ?: UUID.randomUUID().toString(),
            mealSlot = cleanSlot,
            title = cleanTitle,
            nutritionNote = nutritionNote.trim().ifBlank { "Steady protein and nutrients for sustained focus." },
            suggestedTime = resolvedTime
        )
        if (existingIdx >= 0) {
            current[existingIdx] = entry
        } else {
            current.add(entry)
        }
        saveMealPlan(context, current)
        return current
    }

    fun deleteMealSlot(context: Context, mealSlot: String): List<AdhdMealPlanEntry> {
        val updated = getMealPlan(context).filterNot { it.mealSlot.equals(mealSlot.trim(), ignoreCase = true) }
        saveMealPlan(context, updated)
        return updated
    }

    fun buildSpokenScheduleSummary(
        blocks: List<MikeScheduleBlock>,
        todayIso: String = LocalDate.now().toString(),
        tomorrowIso: String = LocalDate.now().plusDays(1).toString()
    ): String {
        val active = blocks.filterNot { it.isCompleted }
        if (active.isEmpty()) {
            return "You have no open schedule blocks right now. Tap the microphone and tell me what you want to schedule for today or tomorrow."
        }
        val todayBlocks = active.filter { it.dateIso == todayIso }
        val tomorrowBlocks = active.filter { it.dateIso == tomorrowIso }
        val parts = mutableListOf<String>()
        if (todayBlocks.isNotEmpty()) {
            val items = todayBlocks.joinToString(", ") {
                "at ${it.startTime}, ${it.title} for ${formatDurationWords(it.durationMinutes)}"
            }
            parts.add("Today's schedule: $items.")
        }
        if (tomorrowBlocks.isNotEmpty()) {
            val items = tomorrowBlocks.joinToString(", ") {
                "at ${it.startTime}, ${it.title} for ${formatDurationWords(it.durationMinutes)}"
            }
            parts.add("Tomorrow's schedule: $items.")
        }
        val otherBlocks = active.filter { it.dateIso != todayIso && it.dateIso != tomorrowIso }
        if (otherBlocks.isNotEmpty()) {
            val items = otherBlocks.take(4).joinToString(", ") {
                "on ${it.dateIso} at ${it.startTime}, ${it.title}"
            }
            parts.add("Upcoming blocks: $items.")
        }
        return parts.joinToString(" ")
    }

    fun buildSpokenMealPlanSummary(meals: List<AdhdMealPlanEntry>): String {
        if (meals.isEmpty()) {
            return "Your meal plan is currently empty. Tell me what foods you prefer and I will organize a steady nutrition plan."
        }
        val items = meals.joinToString(". ") { meal ->
            "${meal.mealSlot} at ${meal.suggestedTime}: ${meal.title}. ${meal.nutritionNote}"
        }
        return "Here is your ADHD nutrition meal plan. $items"
    }

    private fun formatDurationWords(minutes: Int): String {
        val hrs = minutes / 60
        val mins = minutes % 60
        return when {
            hrs > 0 && mins > 0 -> "$hrs hour${if (hrs > 1) "s" else ""} and $mins minutes"
            hrs > 0 -> "$hrs hour${if (hrs > 1) "s" else ""}"
            else -> "$mins minutes"
        }
    }

    internal fun normalizeMealSlot(slot: String): String {
        val lower = slot.trim().lowercase()
        return when {
            "break" in lower || "morn" in lower -> "Breakfast"
            "lunch" in lower || "noon" in lower -> "Lunch"
            "din" in lower || "supper" in lower || "even" in lower -> "Dinner"
            else -> "Snack"
        }
    }

    private fun defaultTimeForSlot(slot: String): String = when (slot) {
        "Breakfast" -> "08:00"
        "Lunch" -> "13:00"
        "Dinner" -> "18:30"
        else -> "15:30"
    }

    fun defaultAdhdMealPlan(): List<AdhdMealPlanEntry> = listOf(
        AdhdMealPlanEntry(
            id = "meal_breakfast",
            mealSlot = "Breakfast",
            title = "Protein-rich breakfast bowl",
            nutritionNote = "High protein breakfast supports morning alertness and steady energy.",
            suggestedTime = "08:00"
        ),
        AdhdMealPlanEntry(
            id = "meal_lunch",
            mealSlot = "Lunch",
            title = "Omega-3 fish, greens, and whole grains",
            nutritionNote = "Healthy fats and slow-release carbohydrates help sustain concentration.",
            suggestedTime = "13:00"
        ),
        AdhdMealPlanEntry(
            id = "meal_snack",
            mealSlot = "Snack",
            title = "Plain yogurt, nuts, and berries with water",
            nutritionNote = "Hydration and crunch curb afternoon energy drops.",
            suggestedTime = "15:30"
        ),
        AdhdMealPlanEntry(
            id = "meal_dinner",
            mealSlot = "Dinner",
            title = "Lean poultry, roasted root vegetables, and greens",
            nutritionNote = "Balanced evening minerals help settle the body before sleep.",
            suggestedTime = "18:30"
        )
    )

    private fun saveSchedules(context: Context, blocks: List<MikeScheduleBlock>) {
        val arr = JSONArray()
        blocks.forEach { block ->
            arr.put(
                JSONObject().apply {
                    put("id", block.id)
                    put("title", block.title)
                    put("dateIso", block.dateIso)
                    put("startTime", block.startTime)
                    put("durationMinutes", block.durationMinutes)
                    put("category", block.category)
                    put("isCompleted", block.isCompleted)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SCHEDULES_JSON, arr.toString())
            .apply()
    }

    internal fun parseSchedulesJson(raw: String): List<MikeScheduleBlock> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    add(
                        MikeScheduleBlock(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            title = title,
                            dateIso = obj.optString("dateIso").ifBlank { LocalDate.now().toString() },
                            startTime = obj.optString("startTime").ifBlank { "09:00" },
                            durationMinutes = obj.optInt("durationMinutes", 30).coerceAtLeast(5),
                            category = obj.optString("category").ifBlank { "Focus" },
                            isCompleted = obj.optBoolean("isCompleted", false)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveMealPlan(context: Context, meals: List<AdhdMealPlanEntry>) {
        val arr = JSONArray()
        meals.forEach { meal ->
            arr.put(
                JSONObject().apply {
                    put("id", meal.id)
                    put("mealSlot", meal.mealSlot)
                    put("title", meal.title)
                    put("nutritionNote", meal.nutritionNote)
                    put("suggestedTime", meal.suggestedTime)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MEAL_PLAN_JSON, arr.toString())
            .apply()
    }

    internal fun parseMealPlanJson(raw: String): List<AdhdMealPlanEntry> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    add(
                        AdhdMealPlanEntry(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            mealSlot = obj.optString("mealSlot").ifBlank { "Meal" },
                            title = title,
                            nutritionNote = obj.optString("nutritionNote"),
                            suggestedTime = obj.optString("suggestedTime").ifBlank { "12:00" }
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
