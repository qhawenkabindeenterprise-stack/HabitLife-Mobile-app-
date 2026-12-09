package com.example.data.local

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class RememberItem(
    val id: String,
    val text: String,
    val isDone: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

object RememberItemsManager {
    private const val PREFS_NAME = "habit_life_remember_items"
    private const val KEY_ITEMS_JSON = "remember_items_json"

    fun getItems(context: Context): List<RememberItem> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS_JSON, null)
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return parseJson(raw)
    }

    fun addItem(context: Context, text: String): List<RememberItem> {
        val clean = text.trim()
        if (clean.isBlank()) return getItems(context)
        val current = getItems(context).toMutableList()
        current.add(
            0,
            RememberItem(
                id = UUID.randomUUID().toString(),
                text = clean,
                isDone = false,
                createdAtMillis = System.currentTimeMillis()
            )
        )
        saveItems(context, current)
        return current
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

    private fun saveItems(context: Context, items: List<RememberItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("text", item.text)
                put("isDone", item.isDone)
                put("createdAtMillis", item.createdAtMillis)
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
                    add(
                        RememberItem(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            text = text,
                            isDone = obj.optBoolean("isDone", false),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
