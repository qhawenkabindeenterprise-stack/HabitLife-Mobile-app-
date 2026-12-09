package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AppBlockerConfigEntity
import com.example.data.model.FriendEntity
import com.example.data.model.HabitEntity
import com.example.data.model.HabitLogEntity
import com.example.data.model.PornCleanTrackerEntity
import com.example.data.model.ScienceStoryEntity
import com.example.data.model.TestimonialEntity
import com.example.data.model.UrgeSurfingLogEntity
import com.example.data.model.UserProfileEntity

@Database(
    entities = [
        HabitEntity::class,
        HabitLogEntity::class,
        UrgeSurfingLogEntity::class,
        UserProfileEntity::class,
        AppBlockerConfigEntity::class,
        TestimonialEntity::class,
        ScienceStoryEntity::class,
        FriendEntity::class,
        PornCleanTrackerEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AscendDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitLogDao(): HabitLogDao
    abstract fun urgeDao(): UrgeDao
    abstract fun userDao(): UserDao
    abstract fun appBlockerDao(): AppBlockerDao
    abstract fun communityDao(): CommunityDao
    abstract fun scienceDao(): ScienceDao
    abstract fun friendDao(): FriendDao
    abstract fun pornTrackerDao(): PornTrackerDao

    companion object {
        @Volatile
        private var INSTANCE: AscendDatabase? = null

        fun getDatabase(context: Context): AscendDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AscendDatabase::class.java,
                    "ascend_habits.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
