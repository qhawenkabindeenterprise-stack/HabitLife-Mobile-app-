package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed class AuthResult {
    data class Success(val user: FirebaseUser, val isNewUser: Boolean = false) : AuthResult()
    data class Error(val message: String) : AuthResult()
    object Cancelled : AuthResult()
}

object FirebaseAuthService {

    private const val TAG = "Auth"

    val auth: FirebaseAuth
        get() = Firebase.auth

    val currentUser: FirebaseUser?
        get() = auth.currentUser

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private fun getFirestore(context: Context): FirebaseFirestore {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(dbId)
    }

    /**
     * Silent auto sign-in on startup using previously authorized Google credentials.
     * Uses a single GetGoogleIdOption per GetCredentialRequest for API 36 compatibility.
     */
    suspend fun attemptAutoSignIn(context: Context): AuthResult? = withContext(Dispatchers.IO) {
        val existingUser = auth.currentUser
        if (existingUser != null) {
            val resolvedName = existingUser.displayName?.ifBlank { null }
                ?: existingUser.email?.substringBefore("@")
                ?: "Habit Explorer"
            val resolvedEmail = existingUser.email?.trim().orEmpty()
            AuthSessionManager.saveLoginSession(
                context = context,
                uid = existingUser.uid,
                email = resolvedEmail,
                displayName = resolvedName,
                authProvider = "google.com"
            )
            return@withContext AuthResult.Success(existingUser, isNewUser = false)
        }

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            Log.w(TAG, "default_web_client_id missing for auto sign-in", e)
            return@withContext null
        }

        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return@withContext try {
            val response = credentialManager.getCredential(context, request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                val authResult = auth.signInWithCredential(authCredential).await()
                val user = authResult.user ?: return@withContext null
                val resolvedName = user.displayName?.ifBlank { null }
                    ?: user.email?.substringBefore("@")
                    ?: "Habit Explorer"
                val resolvedEmail = user.email?.trim().orEmpty()

                saveUserProfileToFirestore(
                    context = context,
                    userId = user.uid,
                    email = resolvedEmail,
                    displayName = resolvedName,
                    authProvider = "google.com"
                )
                AuthSessionManager.saveLoginSession(
                    context = context,
                    uid = user.uid,
                    email = resolvedEmail,
                    displayName = resolvedName,
                    authProvider = "google.com"
                )
                AuthResult.Success(user, isNewUser = authResult.additionalUserInfo?.isNewUser == true)
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent Google auto sign-in cancelled or dismissed: ${e.message}", e)
            null
        } catch (e: Exception) {
            Log.d(TAG, "Silent Google auto sign-in skipped: ${e.message}")
            null
        }
    }

    /**
     * Interactive Google Sign-In via Jetpack CredentialManager (GetSignInWithGoogleOption),
     * linked to Firebase Authentication and Cloud Firestore.
     */
    suspend fun signInWithGoogle(
        context: Context,
        activity: Activity? = null,
        preferredDisplayName: String? = null
    ): AuthResult {
        val resolvedActivity = activity ?: context.findActivity()
            ?: return AuthResult.Error("Unable to open Google Sign-In prompt from this screen.")

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            Log.e(TAG, "default_web_client_id missing in generated Google Services resources", e)
            return AuthResult.Error("Google Sign-In configuration missing: default_web_client_id not found.")
        }

        val credentialManager = CredentialManager.create(resolvedActivity)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(resolvedActivity, request)
            val credential = response.credential

            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                val authResult = auth.signInWithCredential(authCredential).await()
                val user = authResult.user ?: return AuthResult.Error("Google authentication failed.")
                val isNew = authResult.additionalUserInfo?.isNewUser == true

                val cleanPreferred = preferredDisplayName?.trim().orEmpty()
                if (cleanPreferred.isNotEmpty() && user.displayName != cleanPreferred) {
                    try {
                        user.updateProfile(
                            userProfileChangeRequest { displayName = cleanPreferred }
                        ).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Could not update Firebase display name: ${e.message}")
                    }
                }

                val resolvedName = cleanPreferred.ifBlank {
                    user.displayName?.ifBlank { null }
                        ?: user.email?.substringBefore("@")
                        ?: "Habit Explorer"
                }
                val resolvedEmail = user.email?.trim().orEmpty()

                saveUserProfileToFirestore(
                    context = context,
                    userId = user.uid,
                    email = resolvedEmail,
                    displayName = resolvedName,
                    authProvider = "google.com"
                )

                AuthSessionManager.saveLoginSession(
                    context = context,
                    uid = user.uid,
                    email = resolvedEmail,
                    displayName = resolvedName,
                    authProvider = "google.com"
                )

                AuthResult.Success(user, isNewUser = isNew)
            } else {
                AuthResult.Error("Unexpected credential type received from Google Sign-In.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            AuthResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google account available on device: ${e.message}", e)
            AuthResult.Error("No Google account found on this device. Please add a Google account in device Settings and try again.")
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed", e)
            AuthResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    /**
     * Persists or updates user account details to Cloud Firestore under /users/{userId}.
     */
    suspend fun saveUserProfileToFirestore(
        context: Context,
        userId: String,
        email: String,
        displayName: String,
        authProvider: String
    ) = withContext(Dispatchers.IO) {
        if (userId.isBlank()) return@withContext
        val safeEmail = email.trim().let { if (it.length >= 3) it else "${userId.take(24)}@users.habitlife.app" }
        val safeName = displayName.trim().take(100).ifBlank { "Habit Explorer" }
        val safeProvider = authProvider.trim().take(50).ifBlank { "google.com" }

        try {
            val db = getFirestore(context)
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to userId,
                    "email" to safeEmail,
                    "displayName" to safeName,
                    "authProvider" to safeProvider,
                    "level" to 1,
                    "levelTitle" to "Mindful Initiate",
                    "xp" to 0,
                    "disciplineCoins" to 50,
                    "cleanDaysTotal" to 0,
                    "urgesDefeated" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "authProvider" to safeProvider,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not sync user profile to Cloud Firestore: ${e.message}")
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            try {
                val credentialManager = CredentialManager.create(context)
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                AuthSessionManager.clearActiveSession(context, wipeRememberedEmail = false)
                auth.signOut()
            }
        }
    }

    /**
     * Deletes the user account and associated cloud data in compliance with
     * Google Play Developer Program Account Deletion Policy.
     */
    suspend fun deleteAccount(context: Context): AuthResult {
        return try {
            val user = auth.currentUser ?: return AuthResult.Error("No active user session to delete.")
            val userId = user.uid
            try {
                val db = getFirestore(context)
                db.collection("users").document(userId).delete().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Error removing Firestore record during account deletion: ${e.message}")
            }
            user.delete().await()
            AuthSessionManager.clearActiveSession(context, wipeRememberedEmail = true)
            signOut(context)
            AuthResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Account deletion failed: ${e.message}", e)
            AuthResult.Error(e.localizedMessage ?: "Account deletion failed. Please re-sign in with Google and try again.")
        }
    }
}
