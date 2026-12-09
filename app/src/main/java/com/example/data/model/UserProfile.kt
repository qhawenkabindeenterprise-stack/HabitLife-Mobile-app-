package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val authProvider: String = "password",
    val level: Int = 1,
    val levelTitle: String = "Mindful Initiate",
    val xp: Int = 0,
    val disciplineCoins: Int = 50,
    val cleanDaysTotal: Int = 0,
    val urgesDefeated: Int = 0,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null
)
