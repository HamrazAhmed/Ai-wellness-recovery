package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AiInsightCache
import com.example.data.model.DailySummary
import com.example.data.model.ExerciseEntry
import com.example.data.model.PushupEntry
import com.example.data.model.RecoveryEntry
import com.example.data.model.SleepEntry
import com.example.data.model.User
import com.example.data.model.WaterEntry
import com.example.data.model.WellnessSettings

@Database(
    entities = [
        User::class,
        WellnessSettings::class,
        SleepEntry::class,
        WaterEntry::class,
        ExerciseEntry::class,
        PushupEntry::class,
        RecoveryEntry::class,
        DailySummary::class,
        AiInsightCache::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WellnessDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun settingsDao(): SettingsDao
    abstract fun sleepDao(): SleepDao
    abstract fun waterDao(): WaterDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun pushupDao(): PushupDao
    abstract fun recoveryDao(): RecoveryDao
    abstract fun dailySummaryDao(): DailySummaryDao
    abstract fun aiInsightDao(): AiInsightDao

    companion object {
        @Volatile
        private var INSTANCE: WellnessDatabase? = null

        fun getInstance(context: Context): WellnessDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    WellnessDatabase::class.java,
                    "wellness_database.db"
                )
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
