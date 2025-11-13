package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.AiInsightCache
import com.example.data.model.DailySummary
import com.example.data.model.ExerciseEntry
import com.example.data.model.PushupEntry
import com.example.data.model.RecoveryEntry
import com.example.data.model.SleepEntry
import com.example.data.model.User
import com.example.data.model.WaterEntry
import com.example.data.model.WellnessSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users LIMIT 1")
    fun getUser(): Flow<User?>

    @Query("SELECT * FROM users LIMIT 1")
    suspend fun getUserSync(): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Update
    suspend fun updateUser(user: User)

    @Query("DELETE FROM users")
    suspend fun clearAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM wellness_settings WHERE userId = :userId LIMIT 1")
    fun getSettings(userId: String): Flow<WellnessSettings?>

    @Query("SELECT * FROM wellness_settings WHERE userId = :userId LIMIT 1")
    suspend fun getSettingsSync(userId: String): WellnessSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSettings(settings: WellnessSettings)

    @Query("DELETE FROM wellness_settings")
    suspend fun clearAll()
}

@Dao
interface SleepDao {
    @Query("SELECT * FROM sleep_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY wakeEpoch DESC")
    fun getSleepForDate(userId: String, date: String): Flow<List<SleepEntry>>

    @Query("SELECT * FROM sleep_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY wakeEpoch DESC")
    suspend fun getSleepForDateSync(userId: String, date: String): List<SleepEntry>

    @Query("SELECT * FROM sleep_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY localDate ASC")
    fun getSleepBetweenDates(userId: String, startDate: String, endDate: String): Flow<List<SleepEntry>>

    @Query("SELECT * FROM sleep_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY localDate ASC")
    suspend fun getSleepBetweenDatesSync(userId: String, startDate: String, endDate: String): List<SleepEntry>

    @Query("SELECT * FROM sleep_entries WHERE userId = :userId AND deletedAt IS NULL ORDER BY wakeEpoch DESC")
    fun getAllSleep(userId: String): Flow<List<SleepEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSleep(entry: SleepEntry)

    @Update
    suspend fun updateSleep(entry: SleepEntry)

    @Query("UPDATE sleep_entries SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE sleep_entries SET deletedAt = NULL WHERE id = :id")
    suspend fun undoDelete(id: String)

    @Query("DELETE FROM sleep_entries")
    suspend fun clearAll()
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY epoch DESC")
    fun getWaterForDate(userId: String, date: String): Flow<List<WaterEntry>>

    @Query("SELECT * FROM water_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY epoch DESC")
    suspend fun getWaterForDateSync(userId: String, date: String): List<WaterEntry>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL")
    fun getWaterTotalForDate(userId: String, date: String): Flow<Int>

    @Query("SELECT * FROM water_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY epoch ASC")
    fun getWaterBetweenDates(userId: String, startDate: String, endDate: String): Flow<List<WaterEntry>>

    @Query("SELECT * FROM water_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY epoch ASC")
    suspend fun getWaterBetweenDatesSync(userId: String, startDate: String, endDate: String): List<WaterEntry>

    @Query("SELECT * FROM water_entries WHERE userId = :userId AND deletedAt IS NULL ORDER BY epoch DESC")
    fun getAllWater(userId: String): Flow<List<WaterEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWater(entry: WaterEntry)

    @Query("UPDATE water_entries SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE water_entries SET deletedAt = NULL WHERE id = :id")
    suspend fun undoDelete(id: String)

    @Query("DELETE FROM water_entries")
    suspend fun clearAll()
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY epoch DESC")
    fun getExerciseForDate(userId: String, date: String): Flow<List<ExerciseEntry>>

    @Query("SELECT * FROM exercise_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY epoch DESC")
    suspend fun getExerciseForDateSync(userId: String, date: String): List<ExerciseEntry>

    @Query("SELECT COALESCE(SUM(durationMin), 0) FROM exercise_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL")
    fun getExerciseMinutesForDate(userId: String, date: String): Flow<Int>

    @Query("SELECT * FROM exercise_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY epoch ASC")
    fun getExerciseBetweenDates(userId: String, startDate: String, endDate: String): Flow<List<ExerciseEntry>>

    @Query("SELECT * FROM exercise_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY epoch ASC")
    suspend fun getExerciseBetweenDatesSync(userId: String, startDate: String, endDate: String): List<ExerciseEntry>

    @Query("SELECT * FROM exercise_entries WHERE userId = :userId AND deletedAt IS NULL ORDER BY epoch DESC")
    fun getAllExercise(userId: String): Flow<List<ExerciseEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercise(entry: ExerciseEntry)

    @Update
    suspend fun updateExercise(entry: ExerciseEntry)

    @Query("UPDATE exercise_entries SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE exercise_entries SET deletedAt = NULL WHERE id = :id")
    suspend fun undoDelete(id: String)

    @Query("DELETE FROM exercise_entries")
    suspend fun clearAll()
}

@Dao
interface PushupDao {
    @Query("SELECT * FROM pushup_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY epoch DESC")
    fun getPushupsForDate(userId: String, date: String): Flow<List<PushupEntry>>

    @Query("SELECT * FROM pushup_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL ORDER BY epoch DESC")
    suspend fun getPushupsForDateSync(userId: String, date: String): List<PushupEntry>

    @Query("SELECT COALESCE(SUM(repetitions), 0) FROM pushup_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL")
    fun getPushupsTotalForDate(userId: String, date: String): Flow<Int>

    @Query("SELECT COALESCE(MAX(dayTotal), 0) FROM (SELECT SUM(repetitions) AS dayTotal FROM pushup_entries WHERE userId = :userId AND deletedAt IS NULL GROUP BY localDate)")
    fun getPersonalRecord(userId: String): Flow<Int>

    @Query("SELECT * FROM pushup_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY epoch ASC")
    fun getPushupsBetweenDates(userId: String, startDate: String, endDate: String): Flow<List<PushupEntry>>

    @Query("SELECT * FROM pushup_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY epoch ASC")
    suspend fun getPushupsBetweenDatesSync(userId: String, startDate: String, endDate: String): List<PushupEntry>

    @Query("SELECT * FROM pushup_entries WHERE userId = :userId AND deletedAt IS NULL ORDER BY epoch DESC")
    fun getAllPushups(userId: String): Flow<List<PushupEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPushups(entry: PushupEntry)

    @Query("UPDATE pushup_entries SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE pushup_entries SET deletedAt = NULL WHERE id = :id")
    suspend fun undoDelete(id: String)

    @Query("DELETE FROM pushup_entries")
    suspend fun clearAll()
}

@Dao
interface RecoveryDao {
    @Query("SELECT * FROM recovery_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL LIMIT 1")
    fun getRecoveryForDate(userId: String, date: String): Flow<RecoveryEntry?>

    @Query("SELECT * FROM recovery_entries WHERE userId = :userId AND localDate = :date AND deletedAt IS NULL LIMIT 1")
    suspend fun getRecoveryForDateSync(userId: String, date: String): RecoveryEntry?

    @Query("SELECT * FROM recovery_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY localDate ASC")
    fun getRecoveryBetweenDates(userId: String, startDate: String, endDate: String): Flow<List<RecoveryEntry>>

    @Query("SELECT * FROM recovery_entries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate AND deletedAt IS NULL ORDER BY localDate ASC")
    suspend fun getRecoveryBetweenDatesSync(userId: String, startDate: String, endDate: String): List<RecoveryEntry>

    @Query("SELECT * FROM recovery_entries WHERE userId = :userId AND deletedAt IS NULL ORDER BY localDate DESC")
    fun getAllRecovery(userId: String): Flow<List<RecoveryEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecovery(entry: RecoveryEntry)

    @Query("UPDATE recovery_entries SET deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE recovery_entries SET deletedAt = NULL WHERE id = :id")
    suspend fun undoDelete(id: String)

    @Query("DELETE FROM recovery_entries")
    suspend fun clearAll()
}

@Dao
interface DailySummaryDao {
    @Query("SELECT * FROM daily_summaries WHERE userId = :userId AND localDate = :date LIMIT 1")
    fun getSummary(userId: String, date: String): Flow<DailySummary?>

    @Query("SELECT * FROM daily_summaries WHERE userId = :userId AND localDate = :date LIMIT 1")
    suspend fun getSummarySync(userId: String, date: String): DailySummary?

    @Query("SELECT * FROM daily_summaries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate ORDER BY localDate ASC")
    fun getSummariesBetween(userId: String, startDate: String, endDate: String): Flow<List<DailySummary>>

    @Query("SELECT * FROM daily_summaries WHERE userId = :userId AND localDate BETWEEN :startDate AND :endDate ORDER BY localDate ASC")
    suspend fun getSummariesBetweenSync(userId: String, startDate: String, endDate: String): List<DailySummary>

    @Query("SELECT * FROM daily_summaries WHERE userId = :userId ORDER BY localDate DESC LIMIT :limit")
    fun getRecentSummaries(userId: String, limit: Int = 30): Flow<List<DailySummary>>

    @Query("SELECT * FROM daily_summaries WHERE userId = :userId ORDER BY localDate DESC LIMIT :limit")
    suspend fun getRecentSummariesSync(userId: String, limit: Int = 30): List<DailySummary>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSummary(summary: DailySummary)

    @Query("DELETE FROM daily_summaries")
    suspend fun clearAll()
}

@Dao
interface AiInsightDao {
    @Query("SELECT * FROM ai_insight_cache WHERE userId = :userId AND weekKey = :weekKey AND dataHash = :dataHash LIMIT 1")
    suspend fun getCachedInsight(userId: String, weekKey: String, dataHash: String): AiInsightCache?

    @Query("SELECT * FROM ai_insight_cache WHERE userId = :userId ORDER BY createdAt DESC LIMIT 1")
    fun getLatestInsight(userId: String): Flow<AiInsightCache?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun cacheInsight(insight: AiInsightCache)

    @Query("DELETE FROM ai_insight_cache")
    suspend fun clearAll()
}
