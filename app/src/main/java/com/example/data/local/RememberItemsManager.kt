package com.example.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import java.util.UUID

data class RememberItem(
    val id: String,
    val text: String,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val reminderEnabled: Boolean = false,
    val reminderTime: String? = null // "HH:mm"
)

object RememberItemsManager {
    private const val PREFS_NAME = "habit_life_remember_items"
    private const val KEY_ITEMS_JSON = "remember_items_json"
    private const val KEY_TWO_MIN_NOTIFY_ENABLED = "remember_two_min_notify_enabled"

    fun isTwoMinuteNotifyEnabled(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TWO_MIN_NOTIFY_ENABLED, false)
    }

    fun setTwoMinuteNotifyEnabled(context: Context, enabled: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TWO_MIN_NOTIFY_ENABLED, enabled)
            .apply()
    }

    fun getItems(context: Context): List<RememberItem> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS_JSON, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return parseJson(raw)
    }

    fun addItem(
        context: Context,
        text: String,
        reminderEnabled: Boolean = false,
        reminderTime: String? = null
    ): List<RememberItem> {
        val clean = text.trim()
        if (clean.isBlank()) return getItems(context)
        val validTime = parseTimePair(reminderTime)?.let { (h, m) -> normalizeTimeString(h, m) }
        val activeReminder = reminderEnabled && validTime != null
        val current = getItems(context).toMutableList()
        current.add(
            0,
            RememberItem(
                id = UUID.randomUUID().toString(),
                text = clean,
                isDone = false,
                createdAtMillis = System.currentTimeMillis(),
                reminderEnabled = activeReminder,
                reminderTime = validTime
            )
        )
        saveItems(context, current)
        return current
    }

    fun setItemReminder(
        context: Context,
        id: String,
        enabled: Boolean,
        reminderTime: String?
    ): List<RememberItem> {
        val validTime = parseTimePair(reminderTime)?.let { (h, m) -> normalizeTimeString(h, m) }
        val updated = getItems(context).map { item ->
            if (item.id == id) {
                val resolvedTime = validTime ?: item.reminderTime
                item.copy(
                    reminderEnabled = enabled && resolvedTime != null,
                    reminderTime = resolvedTime
                )
            } else {
                item
            }
        }
        saveItems(context, updated)
        return updated
    }

    fun toggleItem(context: Context, id: String): List<RememberItem> {
        val updated = getItems(context).map { item ->
            if (item.id == id) item.copy(isDone = !item.isDone) else item
        }
        saveItems(context, updated)
        return updated
    }

    fun deleteItem(context: Context, id: String): List<RememberItem> {
        val updated = getItems(context).filterNot { it.id == id }
        saveItems(context, updated)
        return updated
    }

    fun normalizeTimeString(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun parseTimePair(timeString: String?): Pair<Int, Int>? {
        val parts = timeString?.trim()?.split(":") ?: return null
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    fun formatTimeDisplay(timeString: String?): String {
        val (h, m) = parseTimePair(timeString) ?: return "Set Time"
        val amPm = if (h < 12) "AM" else "PM"
        val hour12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, m, amPm)
    }

    fun defaultCustomTimeFromNow(offsetMinutes: Int = 30, nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.MINUTE, offsetMinutes)
        }
        return normalizeTimeString(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    private fun saveItems(context: Context, items: List<RememberItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("isDone", item.isDone)
                put("createdAtMillis", item.createdAtMillis)
                put("reminderEnabled", item.reminderEnabled)
                if (!item.reminderTime.isNullOrBlank()) {
                    put("reminderTime", item.reminderTime)
                }
            }
            arr.put(obj)
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS_JSON, arr.toString())
            .apply()
    }

    internal fun parseJson(raw: String): List<RememberItem> {
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text").trim()
                    if (text.isBlank()) continue
                    val timeRaw = obj.optString("reminderTime").trim().ifBlank { null }
                    val validTime = parseTimePair(timeRaw)?.let { (h, m) -> normalizeTimeString(h, m) }
                    add(
                        RememberItem(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            text = text,
                            isDone = obj.optBoolean("isDone", false),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L),
                            reminderEnabled = obj.optBoolean("reminderEnabled", false) && validTime != null,
                            reminderTime = validTime
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
