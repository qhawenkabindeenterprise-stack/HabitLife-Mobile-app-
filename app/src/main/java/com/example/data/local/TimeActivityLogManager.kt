package com.example.data.local

import android.content.Context
import com.example.data.model.HabitCategory
import com.example.data.model.HabitEntity
import com.example.data.model.HabitType
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

enum class TimeLogCategory(val displayName: String) {
    PRODUCTIVE("Productive Time"),
    RELAX("Relax Time"),
    IDLE("Idle Time"),
    SLEEP("Sleep Time")
}

data class TimeActivityLog(
    val id: String,
    val category: TimeLogCategory,
    val durationSeconds: Int,
    val loggedAtMillis: Long,
    val note: String = ""
)

object TimerDurationConfig {
    const val MAX_HOURS = 24
    const val MAX_MINUTES = 60
    const val MAX_SECONDS = 60

    fun clampHours(hours: Int): Int = hours.coerceIn(0, MAX_HOURS)
    fun clampMinutes(minutes: Int): Int = minutes.coerceIn(0, MAX_MINUTES)
    fun clampSeconds(seconds: Int): Int = seconds.coerceIn(0, MAX_SECONDS)

    fun toTotalSeconds(hours: Int, minutes: Int, seconds: Int): Int {
        val h = clampHours(hours)
        val m = clampMinutes(minutes)
        val s = clampSeconds(seconds)
        return (h * 3600) + (m * 60) + s
    }

    fun formatHms(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    }

    fun formatDurationReadable(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return buildList {
            if (hrs > 0) add("${hrs}h")
            if (mins > 0) add("${mins}m")
            if (secs > 0 || isEmpty()) add("${secs}s")
        }.joinToString(" ")
    }
}

object TaskListClassifier {
    fun isWorkTask(habit: HabitEntity): Boolean {
        if (habit.type != HabitType.GOOD) return false
        return habit.category == HabitCategory.PRODUCTIVITY ||
            habit.description.contains("Work", ignoreCase = true) ||
            habit.description.contains("Signal", ignoreCase = true)
    }

    fun isHomeTask(habit: HabitEntity): Boolean {
        if (habit.type != HabitType.GOOD) return false
        if (habit.description.contains("Home Task", ignoreCase = true) ||
            habit.description.contains("Life reminder", ignoreCase = true) ||
            habit.description.contains("Life organizer", ignoreCase = true) ||
            habit.description.contains("Fitness routine", ignoreCase = true)
        ) {
            return true
        }
        return !isWorkTask(habit) && habit.category in setOf(
            HabitCategory.HEALTH,
            HabitCategory.MINDFULNESS,
            HabitCategory.FITNESS
        )
    }
}

object TimeActivityLogManager {
    private const val PREFS_NAME = "habit_life_time_activity_logs"
    private const val KEY_LOGS_JSON = "time_logs_json"
    private const val MAX_STORED_LOGS = 60

    fun getLogs(context: Context): List<TimeActivityLog> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LOGS_JSON, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return parseJson(raw)
    }

    fun addLog(
        context: Context,
        category: TimeLogCategory,
        durationSeconds: Int,
        note: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): List<TimeActivityLog> {
        val safeSeconds = durationSeconds.coerceAtLeast(1)
        val current = getLogs(context).toMutableList()
        current.add(
            0,
            TimeActivityLog(
                id = UUID.randomUUID().toString(),
                category = category,
                durationSeconds = safeSeconds,
                loggedAtMillis = nowMillis,
                note = note.trim()
            )
        )
        val trimmed = current.take(MAX_STORED_LOGS)
        saveLogs(context, trimmed)
        return trimmed
    }

    fun deleteLog(context: Context, id: String): List<TimeActivityLog> {
        val updated = getLogs(context).filterNot { it.id == id }
        saveLogs(context, updated)
        return updated
    }

    fun totalSecondsByCategory(logs: List<TimeActivityLog>): Map<TimeLogCategory, Int> {
        return TimeLogCategory.entries.associateWith { cat ->
            logs.filter { it.category == cat }.sumOf { it.durationSeconds }
        }
    }

    private fun saveLogs(context: Context, logs: List<TimeActivityLog>) {
        val arr = JSONArray()
        logs.forEach { entry ->
            val obj = JSONObject().apply {
                put("id", entry.id)
                put("category", entry.category.name)
                put("durationSeconds", entry.durationSeconds)
                put("loggedAtMillis", entry.loggedAtMillis)
                put("note", entry.note)
            }
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LOGS_JSON, arr.toString())
            .apply()
    }

    private fun parseJson(raw: String): List<TimeActivityLog> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val catName = obj.optString("category")
                    val cat = TimeLogCategory.entries.firstOrNull { it.name == catName } ?: continue
                    val secs = obj.optInt("durationSeconds", 0)
                    if (secs <= 0) continue
                    add(
                        TimeActivityLog(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            category = cat,
                            durationSeconds = secs,
                            loggedAtMillis = obj.optLong("loggedAtMillis", 0L),
                            note = obj.optString("note", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
