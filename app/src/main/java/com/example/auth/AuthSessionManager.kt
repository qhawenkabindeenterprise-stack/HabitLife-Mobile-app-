package com.example.auth

import android.content.Context
import androidx.core.content.edit

data class SavedLoginSession(
    val isLoggedIn: Boolean = false,
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val authProvider: String = "",
    val lastLoginAt: Long = 0L
)

/**
 * Persists authenticated user login session data locally so the user remains logged in
 * across app restarts and has their account email remembered on sign-in.
 */
object AuthSessionManager {

    private const val PREFS_NAME = "habit_life_auth_session"
    private const val KEY_IS_LOGGED_IN = "is_logged_in"
    private const val KEY_UID = "user_uid"
    private const val KEY_EMAIL = "user_email"
    private const val KEY_SAVED_EMAIL = "remembered_email"
    private const val KEY_DISPLAY_NAME = "user_display_name"
    private const val KEY_AUTH_PROVIDER = "auth_provider"
    private const val KEY_LAST_LOGIN_AT = "last_login_at"

    fun saveLoginSession(
        context: Context,
        uid: String,
        email: String,
        displayName: String,
        authProvider: String
    ) {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@").ifBlank { "Habit Explorer" } }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit(commit = true) {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putString(KEY_UID, uid)
            putString(KEY_EMAIL, cleanEmail)
            if (cleanEmail.isNotBlank()) {
                putString(KEY_SAVED_EMAIL, cleanEmail)
            }
            putString(KEY_DISPLAY_NAME, cleanName)
            putString(KEY_AUTH_PROVIDER, authProvider)
            putLong(KEY_LAST_LOGIN_AT, System.currentTimeMillis())
        }
    }

    fun getSavedLoginSession(context: Context): SavedLoginSession {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return SavedLoginSession(
            isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false),
            uid = prefs.getString(KEY_UID, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
            displayName = prefs.getString(KEY_DISPLAY_NAME, "").orEmpty(),
            authProvider = prefs.getString(KEY_AUTH_PROVIDER, "").orEmpty(),
            lastLoginAt = prefs.getLong(KEY_LAST_LOGIN_AT, 0L)
        )
    }

    fun getRememberedEmail(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SAVED_EMAIL, "").orEmpty()
    }

    fun clearActiveSession(context: Context, wipeRememberedEmail: Boolean = false) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit(commit = true) {
            putBoolean(KEY_IS_LOGGED_IN, false)
            remove(KEY_UID)
            remove(KEY_EMAIL)
            remove(KEY_DISPLAY_NAME)
            remove(KEY_AUTH_PROVIDER)
            remove(KEY_LAST_LOGIN_AT)
            if (wipeRememberedEmail) {
                remove(KEY_SAVED_EMAIL)
            }
        }
    }
}
