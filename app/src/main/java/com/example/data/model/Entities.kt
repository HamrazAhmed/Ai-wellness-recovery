package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "users")
data class User(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val googleAccountId: String? = null,
    val displayName: String,
    val email: String? = null,
    val profileImageUrl: String? = null,
    val ageRange: String? = null,
    val weightKg: Float? = null,
    val heightCm: Float? = null,
    val activityLevel: String? = null,
    val isLocalProfile: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "wellness_settings")
data class WellnessSettings(
    @PrimaryKey val userId: String,
    val sleepGoalMin: Int = 480, // 8 hours
    val waterGoalMl: Int = 2500, // 2.5 L
    val exerciseGoalMin: Int = 30, // 30 mins
    val pushupGoal: Int = 50, // 50 reps
    val units: String = "metric", // "metric" or "imperial"
    val theme: String = "system", // "system", "light", "dark"
    val hideInRecents: Boolean = true,
    val appLockEnabled: Boolean = false,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val lockoutUntil: Long = 0L,
    val failedAttempts: Int = 0,
    val autoLockTimeout: String = "immediately", // "immediately", "30s", "1m", "5m"
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sleep_entries",
    indices = [Index(value = ["userId", "localDate"])]
)
data class SleepEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val localDate: String, // Wake date: yyyy-MM-dd
    val bedtimeEpoch: Long,
    val wakeEpoch: Long,
    val zoneId: String,
    val durationMin: Int,
    val quality: String, // "POOR", "FAIR", "GOOD", "EXCELLENT"
    val isNap: Boolean = false,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "water_entries",
    indices = [Index(value = ["userId", "localDate"])]
)
data class WaterEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val epoch: Long = System.currentTimeMillis(),
    val zoneId: String,
    val localDate: String,
    val amountMl: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "exercise_entries",
    indices = [Index(value = ["userId", "localDate"])]
)
data class ExerciseEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val epoch: Long = System.currentTimeMillis(),
    val zoneId: String,
    val localDate: String,
    val exerciseType: String,
    val customName: String? = null,
    val durationMin: Int,
    val sets: Int? = null,
    val repetitions: Int? = null,
    val caloriesManual: Int? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "pushup_entries",
    indices = [Index(value = ["userId", "localDate"])]
)
data class PushupEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val epoch: Long = System.currentTimeMillis(),
    val zoneId: String,
    val localDate: String,
    val repetitions: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "recovery_entries",
    indices = [Index(value = ["userId", "localDate"], unique = true)]
)
data class RecoveryEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val localDate: String,
    val zoneId: String,
    val energy: Int, // 1-5
    val soreness: Int, // 1-5
    val feeling: String, // "POOR", "LOW", "OKAY", "GOOD", "EXCELLENT"
    val calculatedLevel: String, // "Low", "Fair", "Good", "Excellent"
    val calculatedScore: Int,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deletedAt: Long? = null
)

@Entity(
    tableName = "daily_summaries",
    primaryKeys = ["userId", "localDate"]
)
data class DailySummary(
    val userId: String,
    val localDate: String,
    val wellnessScore: Int?,
    val sleepScore: Int?,
    val hydrationScore: Int?,
    val activityScore: Int?,
    val recoveryScore: Int?,
    val consistencyScore: Int?,
    val waterMl: Int = 0,
    val sleepMin: Int = 0,
    val exerciseMin: Int = 0,
    val pushups: Int = 0,
    val recoveryLevel: String? = null,
    val recoveryEstimated: Boolean = true,
    val computedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_insight_cache",
    indices = [Index(value = ["userId", "weekKey", "dataHash"], unique = true)]
)
data class AiInsightCache(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val weekKey: String,
    val dataHash: String,
    val summary: String,
    val keyInsight: String,
    val suggestionsJson: String,
    val safetyNote: String,
    val createdAt: Long = System.currentTimeMillis()
)
