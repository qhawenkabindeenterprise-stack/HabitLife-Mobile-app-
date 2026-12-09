package com.example.shield

import android.content.Context
import androidx.core.content.edit
import java.net.URI
import java.util.Locale

/**
 * Manages the user's custom Website Blocklist locally and evaluates whether any URL
 * matches an active blocklist rule. Access to a blocked URL is only permitted once
 * the domain/URL is removed from this blocklist inside the app.
 */
object WebsiteBlocklistManager {

    private const val PREFS_NAME = "habit_life_website_blocklist"
    private const val KEY_BLOCKED_DOMAINS = "blocked_domains_csv"
    const val KICKOUT_COUNTDOWN_SECONDS = 20

    private val HOST_VALID_REGEX = Regex("^[a-z0-9.-]+\\.[a-z]{2,}$")

    fun normalizeDomainInput(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.contains(" ")) return null

        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val extractedHost = try {
            URI(withScheme).host
        } catch (_: Exception) {
            null
        } ?: trimmed
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore("#")
            .substringBefore(":")

        val cleanHost = extractedHost
            .trim()
            .lowercase(Locale.ROOT)
            .removePrefix("www.")
            .trimEnd('.')

        return cleanHost.takeIf { HOST_VALID_REGEX.matches(it) }
    }

    fun normalizeNavigableUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.contains(" ")) return null
        val candidate = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return if (normalizeDomainInput(candidate) != null) candidate else null
    }

    fun findMatchingBlockedDomain(
        urlOrDomain: String,
        blockedDomains: List<String>
    ): String? {
        val host = normalizeDomainInput(urlOrDomain) ?: return null
        for (rule in blockedDomains) {
            val cleanRule = normalizeDomainInput(rule) ?: continue
            if (host == cleanRule || host.endsWith(".$cleanRule")) {
                return cleanRule
            }
        }
        return null
    }

    fun getBlockedWebsites(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_BLOCKED_DOMAINS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split(",")
            .mapNotNull { normalizeDomainInput(it) }
            .distinct()
    }

    fun addBlockedWebsite(context: Context, rawInput: String): List<String> {
        val normalized = normalizeDomainInput(rawInput) ?: return getBlockedWebsites(context)
        val current = getBlockedWebsites(context).toMutableList()
        if (!current.contains(normalized)) {
            current.add(0, normalized)
            saveList(context, current)
        }
        return current
    }

    fun removeBlockedWebsite(context: Context, domain: String): List<String> {
        val target = normalizeDomainInput(domain) ?: domain.trim().lowercase(Locale.ROOT)
        val updated = getBlockedWebsites(context).filterNot { it == target }
        saveList(context, updated)
        return updated
    }

    private fun saveList(context: Context, domains: List<String>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit(commit = true) {
            putString(KEY_BLOCKED_DOMAINS, domains.joinToString(","))
        }
    }
}
