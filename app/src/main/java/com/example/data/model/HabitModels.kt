package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class HabitType {
    GOOD,
    BAD // Underload Tapering
}

enum class HabitCategory(val displayName: String, val iconName: String) {
    MINDFULNESS("Mindfulness & Calm", "SelfImprovement"),
    FITNESS("Fitness & Body", "FitnessCenter"),
    HEALTH("Health & Hydration", "WaterDrop"),
    PRODUCTIVITY("Deep Work & Focus", "Bolt"),
    DRUGS_SUBSTANCE("Nicotine / Drugs / Substance", "SmokingRooms"),
    PORN_ADULT("Porn & Adult Content", "Shield"),
    SOCIAL_MEDIA("Social Media & Doomscrolling", "PhoneAndroid"),
    JUNK_FOOD("Junk Food & Sugar Binging", "Fastfood"),
    PROCRASTINATION("Procrastination & Avoidance", "HourglassEmpty"),
    OVERSLEEPING("Oversleeping & Sleep Inertia", "Bedtime"),
    GAMING("Compulsive & Toxic Gaming", "SportsEsports")
}

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String,
    val type: HabitType,
    val category: HabitCategory,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastCompletedDate: String? = null, // YYYY-MM-DD
    val reminderTime: String? = "09:00", // "HH:mm"
    val reminderEnabled: Boolean = true,
    // Bad Habit Progressive Underload fields:
    val underloadStage: Int = 1, // 1 to 5
    val currentDailyAllowance: Int = 30, // e.g. 30 mins or 3 times
    val targetDailyAllowance: Int = 0, // e.g. 0 mins / 0 times
    val underloadUnit: String = "mins", // "mins", "episodes", "cigarettes", "snacks"
    val reductionPercent: Int = 20, // 20%, 40%, 60%, 80%, 100%
    val nextPhaseUnlockedAtDays: Int = 7, // days adhered to advance
    val daysInCurrentPhase: Int = 0,
    val replacementHabit: String = "10 deep breaths or 15 pushups",
    val triggerCue: String = "Boredom or stress late at night",
    val xpReward: Int = 50,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_logs")
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val habitId: Long,
    val date: String, // YYYY-MM-DD
    val status: String, // "COMPLETED", "UNDERLOAD_HONORED", "RELAPSED", "SKIPPED"
    val actualValue: Int = 0,
    val notes: String = "",
    val cravingIntensity: Int = 0, // 0 to 10
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "urge_surfing_logs")
data class UrgeSurfingLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val habitCategory: HabitCategory,
    val urgeTitle: String,
    val intensityBefore: Int, // 1-10
    val intensityAfter: Int, // 1-10
    val durationSeconds: Int,
    val techniqueUsed: String, // "3-Min Marlatt Wave", "Sensory 5-4-3-2-1", "Cold Splash", "Box Breathing"
    val outcome: String, // "Defeated", "Managed", "Urge Surfed"
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = 1,
    val xp: Int = 0,
    val level: Int = 1,
    val levelTitle: String = "Habit Explorer",
    val disciplineCoins: Int = 10,
    val cleanDaysTotal: Int = 0,
    val urgesDefeated: Int = 0,
    val totalCheckIns: Int = 0,
    val userInviteCode: String = "HABITLIFE-7X9K2",
    val notificationsActive: Boolean = true
)

@Entity(tableName = "app_blocker_configs")
data class AppBlockerConfigEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val packageName: String,
    val appName: String,
    val category: String, // "Social Media", "Adult & Browser", "Gaming", "Video"
    val isBlocked: Boolean = true,
    val dailyLimitMinutes: Int = 20,
    val usedTodayMinutes: Int = 0,
    val strictLockActive: Boolean = false,
    val lockoutUntilMillis: Long = 0L,
    val iconIdentifier: String = "default"
)

@Entity(tableName = "community_testimonials")
data class TestimonialEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val authorName: String,
    val avatarInitial: String,
    val streakBadge: String, // "90 Days Clean", "45 Days Tapered"
    val category: HabitCategory,
    val title: String,
    val story: String,
    val practicalTip: String,
    val likesCount: Int = 14,
    val isLikedByMe: Boolean = false,
    val datePosted: String,
    val isUserCreated: Boolean = false
)

@Entity(tableName = "science_stories")
data class ScienceStoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val category: String, // "Neuroscience", "Urge Biology", "Sleep Architecture", "Habit Psychology"
    val researchers: String,
    val readTimeMinutes: Int = 3,
    val summary: String,
    val content: String, // Narrative text with evidence & steps
    val actionableStrategy: String,
    val xpReward: Int = 100,
    val isCompleted: Boolean = false
)

// Friends & Accountability Tracking Entities
@Entity(tableName = "friends")
data class FriendEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val friendCode: String,
    val avatarInitial: String,
    val goodHabitsCompletedToday: Int = 3,
    val goodHabitsTotal: Int = 4,
    val badHabitsHonoredToday: Boolean = true,
    val pornFreeStreakDays: Int = 18,
    val overallCleanStreakDays: Int = 14,
    val currentFocusBadTask: String = "Porn Underload: Stage 3 Taper",
    val currentFocusGoodTask: String = "Daily 30m Training & Sunlight",
    val lastActiveTime: String = "15m ago",
    val isAccountabilityPartner: Boolean = true,
    val cheersReceived: Int = 6,
    val isUserAdded: Boolean = false
)

// Dedicated Adult / Sexual Content Day Tracker Entity
@Entity(tableName = "porn_clean_tracker")
data class PornCleanTrackerEntity(
    @PrimaryKey
    val id: Int = 1,
    val cleanSinceMillis: Long = System.currentTimeMillis() - (18L * 24 * 60 * 60 * 1000), // e.g. 18 days clean by default
    val daysWithoutSearching: Int = 18,
    val bestDaysWithoutSearching: Int = 24,
    val lastCleanCheckInDate: String? = null,
    val totalSearchesBlocked: Int = 14,
    val lastBlockedQuery: String? = "adult video stream",
    val lastBlockedTimestamp: Long? = null,
    val safeSearchForceEnforced: Boolean = true,
    val panicLockdownActive: Boolean = false
)

data class BadgeItem(
    val id: String,
    val title: String,
    val description: String,
    val iconName: String,
    val isUnlocked: Boolean,
    val progress: Float = 1f
)
