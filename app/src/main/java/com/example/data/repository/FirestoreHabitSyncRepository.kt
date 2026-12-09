package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.HabitEntity
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreHabitSyncRepository(private val context: Context) {

    private val db: FirebaseFirestore by lazy {
        val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(databaseId)
    }

    private val auth by lazy { Firebase.auth }

    val currentUserId: String?
        get() = auth.currentUser?.uid?.takeIf { it.isNotBlank() }

    /**
     * Saves or syncs a habit to Google Cloud Firestore under users/{userId}/habits/{habitId}.
     */
    suspend fun syncHabitToCloud(habit: HabitEntity) {
        val uid = currentUserId ?: return
        try {
            val docId = if (habit.id > 0) "habit_${habit.id}" else "habit_${System.currentTimeMillis()}"
            val docRef = db.collection("users").document(uid).collection("habits").document(docId)

            val payload = mapOf(
                "userId" to uid,
                "title" to habit.title.take(150),
                "description" to habit.description.take(500),
                "type" to habit.type.name,
                "category" to habit.category.name.take(50),
                "timeOfDay" to (habit.reminderTime ?: "09:00").take(50),
                "streak" to habit.streak.coerceAtLeast(0),
                "bestStreak" to habit.bestStreak.coerceAtLeast(0),
                "underloadStage" to habit.underloadStage.coerceAtLeast(1),
                "currentDailyAllowance" to habit.currentDailyAllowance.coerceAtLeast(0),
                "unit" to habit.underloadUnit.take(30),
                "isCompletedToday" to (habit.lastCompletedDate != null),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            docRef.set(payload).await()
            Log.d("FirestoreSync", "Synced habit to Google Cloud: ${habit.title}")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to sync habit to Cloud: ${e.message}")
        }
    }

    /**
     * Deletes a habit from Google Cloud Firestore.
     */
    suspend fun deleteHabitFromCloud(habitId: Long) {
        val uid = currentUserId ?: return
        try {
            val docId = "habit_$habitId"
            db.collection("users").document(uid).collection("habits").document(docId).delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("FirestoreSync", "Failed to delete habit from Cloud: ${e.message}")
        }
    }

    /**
     * Observes user profile data from Google Cloud Firestore with ESTIMATE server timestamps
     * and cancellation-safe error handling.
     */
    fun observeUserProfile(): Flow<UserProfile?> {
        val uid = currentUserId ?: return emptyFlow()
        return db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    Log.w("FirestoreSync", "Profile stream error: ${(firestoreError ?: error).message}")
                }
                emit(null)
            }
    }
}
