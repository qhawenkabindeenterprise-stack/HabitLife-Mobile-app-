package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AppBlockerConfigEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.HabitType
import com.example.data.model.ScienceStoryEntity
import com.example.data.model.TestimonialEntity
import com.example.data.model.UrgeSurfingLogEntity
import com.example.data.model.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getAllHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE type = :type AND isArchived = 0 ORDER BY streak DESC, createdAt DESC")
    fun getHabitsByType(type: HabitType): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabitById(id: Long): HabitEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun getHabitCount(): Int

    @Query("DELETE FROM habits")
    suspend fun deleteAllHabits()
}

@Dao
interface HabitLogDao {
    @Query("SELECT * FROM habit_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY timestamp DESC")
    fun getLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE date = :date")
    suspend fun getLogsForDate(date: String): List<HabitLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND date = :date AND status IN ('COMPLETED', 'UNDERLOAD_HONORED')")
    suspend fun deleteCompletedLogsForHabitOnDate(habitId: Long, date: String)
}

@Dao
interface UrgeDao {
    @Query("SELECT * FROM urge_surfing_logs ORDER BY timestamp DESC")
    fun getAllUrgeLogs(): Flow<List<UrgeSurfingLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUrgeLog(log: UrgeSurfingLogEntity): Long

    @Query("SELECT COUNT(*) FROM urge_surfing_logs WHERE outcome = 'Defeated' OR outcome = 'Urge Surfed'")
    suspend fun getDefeatedCount(): Int
}

@Dao
interface UserDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUserProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfileEntity)
}

@Dao
interface AppBlockerDao {
    @Query("SELECT * FROM app_blocker_configs ORDER BY appName ASC")
    fun getAllBlockers(): Flow<List<AppBlockerConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBlocker(blocker: AppBlockerConfigEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blockers: List<AppBlockerConfigEntity>)

    @Update
    suspend fun updateBlocker(blocker: AppBlockerConfigEntity)

    @Query("SELECT COUNT(*) FROM app_blocker_configs")
    suspend fun getBlockerCount(): Int
}

@Dao
interface CommunityDao {
    @Query("SELECT * FROM community_testimonials ORDER BY id DESC")
    fun getAllTestimonials(): Flow<List<TestimonialEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTestimonial(testimonial: TestimonialEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(testimonials: List<TestimonialEntity>)

    @Update
    suspend fun updateTestimonial(testimonial: TestimonialEntity)

    @Query("SELECT COUNT(*) FROM community_testimonials")
    suspend fun getCount(): Int
}

@Dao
interface ScienceDao {
    @Query("SELECT * FROM science_stories ORDER BY id ASC")
    fun getAllStories(): Flow<List<ScienceStoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStory(story: ScienceStoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(stories: List<ScienceStoryEntity>)

    @Update
    suspend fun updateStory(story: ScienceStoryEntity)

    @Query("SELECT COUNT(*) FROM science_stories")
    suspend fun getCount(): Int
}

@Dao
interface FriendDao {
    @Query("SELECT * FROM friends ORDER BY isAccountabilityPartner DESC, id ASC")
    fun getAllFriends(): Flow<List<com.example.data.model.FriendEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFriend(friend: com.example.data.model.FriendEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(friends: List<com.example.data.model.FriendEntity>)

    @Update
    suspend fun updateFriend(friend: com.example.data.model.FriendEntity)

    @Delete
    suspend fun deleteFriend(friend: com.example.data.model.FriendEntity)

    @Query("SELECT COUNT(*) FROM friends")
    suspend fun getCount(): Int

    @Query("DELETE FROM friends WHERE isUserAdded = 0")
    suspend fun deleteDemoFriends()
}

@Dao
interface PornTrackerDao {
    @Query("SELECT * FROM porn_clean_tracker WHERE id = 1")
    fun getPornTracker(): Flow<com.example.data.model.PornCleanTrackerEntity?>

    @Query("SELECT * FROM porn_clean_tracker WHERE id = 1")
    suspend fun getPornTrackerOnce(): com.example.data.model.PornCleanTrackerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(tracker: com.example.data.model.PornCleanTrackerEntity)
}

