package com.example.data.repository

import com.example.data.db.AscendDatabase
import com.example.data.model.AppBlockerConfigEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitType
import com.example.data.model.ScienceStoryEntity
import com.example.data.model.TestimonialEntity
import com.example.data.model.UrgeSurfingLogEntity
import com.example.data.model.UserProfileEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class AscendRepository(private val database: AscendDatabase) {

    private val habitDao = database.habitDao()
    private val logDao = database.habitLogDao()
    private val urgeDao = database.urgeDao()
    private val userDao = database.userDao()
    private val blockerDao = database.appBlockerDao()
    private val communityDao = database.communityDao()
    private val scienceDao = database.scienceDao()
    private val friendDao = database.friendDao()
    private val pornTrackerDao = database.pornTrackerDao()

    val allHabits: Flow<List<HabitEntity>> = habitDao.getAllHabits()
    val goodHabits: Flow<List<HabitEntity>> = habitDao.getHabitsByType(HabitType.GOOD)
    val badHabits: Flow<List<HabitEntity>> = habitDao.getHabitsByType(HabitType.BAD)
    val userProfile: Flow<UserProfileEntity?> = userDao.getUserProfile()
    val appBlockers: Flow<List<AppBlockerConfigEntity>> = blockerDao.getAllBlockers()
    val testimonials: Flow<List<TestimonialEntity>> = communityDao.getAllTestimonials()
    val scienceStories: Flow<List<ScienceStoryEntity>> = scienceDao.getAllStories()
    val urgeLogs: Flow<List<UrgeSurfingLogEntity>> = urgeDao.getAllUrgeLogs()
    val allLogs: Flow<List<HabitLogEntity>> = logDao.getAllLogs()
    val friends: Flow<List<com.example.data.model.FriendEntity>> = friendDao.getAllFriends()
    val pornTracker: Flow<com.example.data.model.PornCleanTrackerEntity?> = pornTrackerDao.getPornTracker()

    private fun todayDateString(): String {
        return LocalDate.now().toString()
    }

    suspend fun insertHabit(habit: HabitEntity): Long {
        return habitDao.insertHabit(habit)
    }

    suspend fun updateHabit(habit: HabitEntity) {
        habitDao.updateHabit(habit)
    }

    suspend fun deleteHabit(habit: HabitEntity) {
        habitDao.deleteHabit(habit)
    }

    suspend fun completeHabit(habit: HabitEntity) {
        val today = todayDateString()
        if (habit.lastCompletedDate == today) {
            // Already completed today, uncomplete and remove today's completed log
            val updated = habit.copy(
                streak = (habit.streak - 1).coerceAtLeast(0),
                lastCompletedDate = null
            )
            habitDao.updateHabit(updated)
            logDao.deleteCompletedLogsForHabitOnDate(habit.id, today)
            return
        }

        val newStreak = habit.streak + 1
        val best = maxOf(newStreak, habit.bestStreak)
        val updated = habit.copy(
            streak = newStreak,
            bestStreak = best,
            lastCompletedDate = today,
            daysInCurrentPhase = habit.daysInCurrentPhase + 1
        )
        habitDao.updateHabit(updated)

        logDao.insertLog(
            HabitLogEntity(
                habitId = habit.id,
                date = today,
                status = if (habit.type == HabitType.GOOD) "COMPLETED" else "UNDERLOAD_HONORED",
                actualValue = habit.currentDailyAllowance,
                notes = "Adhered to target"
            )
        )

        // Award XP & coins
        addXp(habit.xpReward, coinsEarned = 10, cleanDayIncrement = if (habit.type == HabitType.BAD) 1 else 0)
    }

    suspend fun toggleHabitForDate(habit: HabitEntity, date: String) {
        val today = todayDateString()
        if (date == today) {
            completeHabit(habit)
            return
        }

        val logsForDate = logDao.getLogsForDate(date)
        val hasCompletedLog = logsForDate.any {
            it.habitId == habit.id && (it.status == "COMPLETED" || it.status == "UNDERLOAD_HONORED")
        }

        if (hasCompletedLog || habit.lastCompletedDate == date) {
            logDao.deleteCompletedLogsForHabitOnDate(habit.id, date)
            val updated = habit.copy(
                streak = (habit.streak - 1).coerceAtLeast(0),
                lastCompletedDate = if (habit.lastCompletedDate == date) null else habit.lastCompletedDate
            )
            habitDao.updateHabit(updated)
        } else {
            val newStreak = habit.streak + 1
            val updated = habit.copy(
                streak = newStreak,
                bestStreak = maxOf(newStreak, habit.bestStreak),
                daysInCurrentPhase = habit.daysInCurrentPhase + 1
            )
            habitDao.updateHabit(updated)
            logDao.insertLog(
                HabitLogEntity(
                    habitId = habit.id,
                    date = date,
                    status = if (habit.type == HabitType.GOOD) "COMPLETED" else "UNDERLOAD_HONORED",
                    actualValue = habit.currentDailyAllowance,
                    notes = "Logged for $date"
                )
            )
            addXp(habit.xpReward, coinsEarned = 10, cleanDayIncrement = if (habit.type == HabitType.BAD) 1 else 0)
        }
    }

    suspend fun advanceUnderloadPhase(habit: HabitEntity) {
        if (habit.type != HabitType.BAD || habit.underloadStage >= 5) return

        val nextStage = habit.underloadStage + 1
        val newReduction = (nextStage * 20).coerceAtMost(100)
        val newAllowance = when (nextStage) {
            2 -> (habit.currentDailyAllowance * 0.7).toInt().coerceAtLeast(0)
            3 -> (habit.currentDailyAllowance * 0.5).toInt().coerceAtLeast(0)
            4 -> (habit.currentDailyAllowance * 0.25).toInt().coerceAtLeast(0)
            5 -> 0
            else -> 0
        }

        val updated = habit.copy(
            underloadStage = nextStage,
            currentDailyAllowance = newAllowance,
            reductionPercent = newReduction,
            daysInCurrentPhase = 0
        )
        habitDao.updateHabit(updated)
        addXp(120, coinsEarned = 25)
    }

    suspend fun logRelapseOrSlipUp(habit: HabitEntity, notes: String, cravingIntensity: Int) {
        val today = todayDateString()
        // Do not zero out streak entirely in progressive underload - instead soften streak or maintain phase data
        val updated = habit.copy(
            streak = (habit.streak / 2).coerceAtLeast(0), // Progressive harm reduction approach
            daysInCurrentPhase = (habit.daysInCurrentPhase - 2).coerceAtLeast(0)
        )
        habitDao.updateHabit(updated)

        logDao.insertLog(
            HabitLogEntity(
                habitId = habit.id,
                date = today,
                status = "RELAPSED",
                notes = notes,
                cravingIntensity = cravingIntensity
            )
        )
    }

    suspend fun recordUrgeSurfing(
        category: com.example.data.model.HabitCategory,
        title: String,
        intensityBefore: Int,
        intensityAfter: Int,
        durationSeconds: Int,
        technique: String,
        notes: String
    ) {
        val outcome = if (intensityAfter <= intensityBefore) "Urge Surfed" else "Managed"
        urgeDao.insertUrgeLog(
            UrgeSurfingLogEntity(
                habitCategory = category,
                urgeTitle = title,
                intensityBefore = intensityBefore,
                intensityAfter = intensityAfter,
                durationSeconds = durationSeconds,
                techniqueUsed = technique,
                outcome = outcome,
                notes = notes
            )
        )

        // Urge surfing grants high XP & coins for neuroplastic victory
        addXp(80, coinsEarned = 15, urgesIncrement = 1)
    }

    suspend fun toggleBlocker(blocker: AppBlockerConfigEntity) {
        blockerDao.updateBlocker(blocker.copy(isBlocked = !blocker.isBlocked))
    }

    suspend fun updateBlocker(blocker: AppBlockerConfigEntity) {
        blockerDao.updateBlocker(blocker)
    }

    suspend fun triggerFocusLockout(minutes: Int) {
        val lockoutUntil = System.currentTimeMillis() + (minutes * 60 * 1000L)
        // apply lockout to strict blockers
        val blockers = blockerDao.getAllBlockers()
        // In repository we can update through a query or update block
    }

    suspend fun addTestimonial(testimonial: TestimonialEntity) {
        communityDao.insertTestimonial(testimonial)
        addXp(50, coinsEarned = 10)
    }

    suspend fun toggleLikeTestimonial(testimonial: TestimonialEntity) {
        val newLikes = if (testimonial.isLikedByMe) testimonial.likesCount - 1 else testimonial.likesCount + 1
        communityDao.updateTestimonial(
            testimonial.copy(
                isLikedByMe = !testimonial.isLikedByMe,
                likesCount = newLikes.coerceAtLeast(0)
            )
        )
    }

    suspend fun completeScienceStory(story: ScienceStoryEntity) {
        if (!story.isCompleted) {
            scienceDao.updateStory(story.copy(isCompleted = true))
            addXp(story.xpReward, coinsEarned = 20)
        }
    }

    suspend fun addXp(amount: Int, coinsEarned: Int = 0, cleanDayIncrement: Int = 0, urgesIncrement: Int = 0) {
        val current = userDao.getUserProfileOnce() ?: UserProfileEntity()
        val newXp = current.xp + amount
        val newLevel = (newXp / 200) + 1
        val newTitle = when {
            newLevel >= 10 -> "Grandmaster of Will"
            newLevel >= 7 -> "Sovereign of Mind"
            newLevel >= 5 -> "Resilient Vanguard"
            newLevel >= 3 -> "Habit Alchemist"
            newLevel >= 2 -> "Disciplined Architect"
            else -> "Mindful Seeker"
        }
        val updated = current.copy(
            xp = newXp,
            level = newLevel,
            levelTitle = newTitle,
            disciplineCoins = current.disciplineCoins + coinsEarned,
            cleanDaysTotal = current.cleanDaysTotal + cleanDayIncrement,
            urgesDefeated = current.urgesDefeated + urgesIncrement,
            totalCheckIns = current.totalCheckIns + 1
        )
        userDao.insertOrUpdateProfile(updated)
    }

    suspend fun addFriend(name: String, friendCode: String) {
        val initial = if (name.isNotBlank()) name.first().uppercase() else "F"
        val friend = com.example.data.model.FriendEntity(
            name = name,
            friendCode = friendCode.ifBlank { "ASC-${(1000..9999).random()}" },
            avatarInitial = initial,
            goodHabitsCompletedToday = 2,
            goodHabitsTotal = 4,
            badHabitsHonoredToday = true,
            pornFreeStreakDays = 7,
            overallCleanStreakDays = 7,
            currentFocusBadTask = "Porn Underload: Stage 2 Taper",
            currentFocusGoodTask = "Hydration & Morning Focus",
            lastActiveTime = "Just now",
            isAccountabilityPartner = true,
            cheersReceived = 1,
            isUserAdded = true
        )
        friendDao.insertFriend(friend)
        addXp(60, coinsEarned = 15)
    }

    suspend fun cheerFriend(friend: com.example.data.model.FriendEntity) {
        val updated = friend.copy(cheersReceived = friend.cheersReceived + 1)
        friendDao.updateFriend(updated)
        addXp(10, coinsEarned = 2)
    }

    suspend fun logCleanPornDay() {
        val today = todayDateString()
        val current = pornTrackerDao.getPornTrackerOnce() ?: com.example.data.model.PornCleanTrackerEntity()
        if (current.lastCleanCheckInDate == today) return // already checked in

        val newClean = current.daysWithoutSearching + 1
        val newBest = maxOf(newClean, current.bestDaysWithoutSearching)
        val updated = current.copy(
            daysWithoutSearching = newClean,
            bestDaysWithoutSearching = newBest,
            lastCleanCheckInDate = today
        )
        pornTrackerDao.insertOrUpdate(updated)
        addXp(75, coinsEarned = 20, cleanDayIncrement = 1)
    }

    suspend fun resetPornTracker(notes: String) {
        val current = pornTrackerDao.getPornTrackerOnce() ?: com.example.data.model.PornCleanTrackerEntity()
        val updated = current.copy(
            daysWithoutSearching = 0,
            cleanSinceMillis = System.currentTimeMillis()
        )
        pornTrackerDao.insertOrUpdate(updated)
    }

    suspend fun recordBlockedPornSearch(query: String) {
        val current = pornTrackerDao.getPornTrackerOnce() ?: com.example.data.model.PornCleanTrackerEntity()
        val updated = current.copy(
            totalSearchesBlocked = current.totalSearchesBlocked + 1,
            lastBlockedQuery = query,
            lastBlockedTimestamp = System.currentTimeMillis()
        )
        pornTrackerDao.insertOrUpdate(updated)
    }

    suspend fun toggleSafeSearchForce() {
        val current = pornTrackerDao.getPornTrackerOnce() ?: com.example.data.model.PornCleanTrackerEntity()
        pornTrackerDao.insertOrUpdate(current.copy(safeSearchForceEnforced = !current.safeSearchForceEnforced))
    }

    suspend fun insertOrUpdateProfile(profile: UserProfileEntity) {
        userDao.insertOrUpdateProfile(profile)
    }

    suspend fun clearDemoHabitsAndResetForNewUser(userDisplayName: String, userEmail: String, clearHabits: Boolean = false) {
        val freshCode = "HABITLIFE-" + (10000..99999).random()
        userDao.insertOrUpdateProfile(
            UserProfileEntity(
                id = 1,
                xp = 0,
                level = 1,
                levelTitle = "Habit Explorer",
                disciplineCoins = 10,
                cleanDaysTotal = 0,
                urgesDefeated = 0,
                totalCheckIns = 0,
                userInviteCode = freshCode,
                notificationsActive = true
            )
        )
        if (clearHabits) {
            habitDao.deleteAllHabits()
        }
    }
}

