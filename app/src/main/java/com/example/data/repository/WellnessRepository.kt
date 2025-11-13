package com.example.data.repository

import android.content.Context
import com.example.data.crypto.CryptoUtils
import com.example.data.drive.GoogleDriveSyncManager
import com.example.data.db.WellnessDatabase
import com.example.data.model.DailySummary
import com.example.data.model.ExerciseEntry
import com.example.data.model.PushupEntry
import com.example.data.model.RecoveryEntry
import com.example.data.model.SleepEntry
import com.example.data.model.User
import com.example.data.model.WaterEntry
import com.example.data.model.WellnessSettings
import com.example.domain.calc.WellnessScoreCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class WellnessRepository(private val db: WellnessDatabase) {

    private val scope = CoroutineScope(Dispatchers.IO)

    fun getTodayDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        return sdf.format(Date())
    }

    private fun getCurrentZoneId(): String {
        return TimeZone.getDefault().id
    }

    fun getUser(): Flow<User?> = db.userDao().getUser()

    suspend fun getOrCreateDefaultUser(): User {
        val existing = db.userDao().getUserSync()
        if (existing != null) return existing

        val defaultUser = User(
            displayName = "Wellness Explorer",
            isLocalProfile = true
        )
        db.userDao().insertUser(defaultUser)

        val defaultSettings = WellnessSettings(
            userId = defaultUser.id,
            sleepGoalMin = 480,
            waterGoalMl = 2500,
            exerciseGoalMin = 30,
            pushupGoal = 50
        )
        db.settingsDao().saveSettings(defaultSettings)
        return defaultUser
    }

    suspend fun saveUser(user: User) {
        db.userDao().insertUser(user)
    }

    fun getSettings(userId: String): Flow<WellnessSettings?> = db.settingsDao().getSettings(userId)

    suspend fun saveSettings(settings: WellnessSettings) {
        db.settingsDao().saveSettings(settings)
    }

    // --- WATER ---
    fun getTodayWaterEntries(userId: String, date: String = getTodayDate()): Flow<List<WaterEntry>> =
        db.waterDao().getWaterForDate(userId, date)

    fun getTodayWaterTotal(userId: String, date: String = getTodayDate()): Flow<Int> =
        db.waterDao().getWaterTotalForDate(userId, date)

    suspend fun addWater(userId: String, amountMl: Int, date: String = getTodayDate()): WaterEntry {
        val entry = WaterEntry(
            userId = userId,
            amountMl = amountMl,
            localDate = date,
            zoneId = getCurrentZoneId()
        )
        db.waterDao().insertWater(entry)
        recomputeSummary(userId, date)
        return entry
    }

    suspend fun deleteWaterEntry(id: String, userId: String, date: String = getTodayDate()) {
        db.waterDao().softDelete(id)
        recomputeSummary(userId, date)
    }

    suspend fun undoWaterDelete(id: String, userId: String, date: String = getTodayDate()) {
        db.waterDao().undoDelete(id)
        recomputeSummary(userId, date)
    }

    // --- SLEEP ---
    fun getTodaySleep(userId: String, date: String = getTodayDate()): Flow<List<SleepEntry>> =
        db.sleepDao().getSleepForDate(userId, date)

    suspend fun logSleep(
        userId: String,
        bedtimeEpoch: Long,
        wakeEpoch: Long,
        quality: String,
        notes: String? = null,
        isNap: Boolean = false,
        wakeDate: String = getTodayDate()
    ): SleepEntry {
        val durationMin = ((wakeEpoch - bedtimeEpoch) / 60000).toInt().coerceIn(60, 960)
        val entry = SleepEntry(
            userId = userId,
            localDate = wakeDate,
            bedtimeEpoch = bedtimeEpoch,
            wakeEpoch = wakeEpoch,
            zoneId = getCurrentZoneId(),
            durationMin = durationMin,
            quality = quality,
            isNap = isNap,
            notes = notes
        )
        db.sleepDao().insertSleep(entry)
        recomputeSummary(userId, wakeDate)
        return entry
    }

    suspend fun deleteSleepEntry(id: String, userId: String, date: String = getTodayDate()) {
        db.sleepDao().softDelete(id)
        recomputeSummary(userId, date)
    }

    suspend fun undoSleepDelete(id: String, userId: String, date: String = getTodayDate()) {
        db.sleepDao().undoDelete(id)
        recomputeSummary(userId, date)
    }

    // --- EXERCISE ---
    fun getTodayExercise(userId: String, date: String = getTodayDate()): Flow<List<ExerciseEntry>> =
        db.exerciseDao().getExerciseForDate(userId, date)

    fun getTodayExerciseMinutes(userId: String, date: String = getTodayDate()): Flow<Int> =
        db.exerciseDao().getExerciseMinutesForDate(userId, date)

    suspend fun addExercise(
        userId: String,
        exerciseType: String,
        durationMin: Int,
        sets: Int? = null,
        reps: Int? = null,
        calories: Int? = null,
        notes: String? = null,
        customName: String? = null,
        date: String = getTodayDate()
    ): ExerciseEntry {
        val entry = ExerciseEntry(
            userId = userId,
            localDate = date,
            zoneId = getCurrentZoneId(),
            exerciseType = exerciseType,
            customName = customName,
            durationMin = durationMin.coerceIn(1, 600),
            sets = sets,
            repetitions = reps,
            caloriesManual = calories,
            notes = notes
        )
        db.exerciseDao().insertExercise(entry)
        recomputeSummary(userId, date)
        return entry
    }

    suspend fun deleteExerciseEntry(id: String, userId: String, date: String = getTodayDate()) {
        db.exerciseDao().softDelete(id)
        recomputeSummary(userId, date)
    }

    suspend fun undoExerciseDelete(id: String, userId: String, date: String = getTodayDate()) {
        db.exerciseDao().undoDelete(id)
        recomputeSummary(userId, date)
    }

    // --- PUSHUPS ---
    fun getTodayPushupsTotal(userId: String, date: String = getTodayDate()): Flow<Int> =
        db.pushupDao().getPushupsTotalForDate(userId, date)

    fun getPushupsForDate(userId: String, date: String = getTodayDate()): Flow<List<PushupEntry>> =
        db.pushupDao().getPushupsForDate(userId, date)

    fun getPersonalRecord(userId: String): Flow<Int> = db.pushupDao().getPersonalRecord(userId)

    suspend fun addPushups(userId: String, reps: Int, date: String = getTodayDate()): PushupEntry {
        val entry = PushupEntry(
            userId = userId,
            localDate = date,
            zoneId = getCurrentZoneId(),
            repetitions = reps.coerceIn(1, 1000)
        )
        db.pushupDao().insertPushups(entry)
        recomputeSummary(userId, date)
        return entry
    }

    suspend fun deletePushupEntry(id: String, userId: String, date: String = getTodayDate()) {
        db.pushupDao().softDelete(id)
        recomputeSummary(userId, date)
    }

    suspend fun undoPushupDelete(id: String, userId: String, date: String = getTodayDate()) {
        db.pushupDao().undoDelete(id)
        recomputeSummary(userId, date)
    }

    // --- RECOVERY ---
    fun getTodayRecovery(userId: String, date: String = getTodayDate()): Flow<RecoveryEntry?> =
        db.recoveryDao().getRecoveryForDate(userId, date)

    suspend fun recordRecovery(
        userId: String,
        energy: Int,
        soreness: Int,
        feeling: String,
        date: String = getTodayDate()
    ): RecoveryEntry {
        val settings = db.settingsDao().getSettingsSync(userId) ?: WellnessSettings(userId = userId)
        val todaySleep = db.sleepDao().getSleepForDateSync(userId, date).firstOrNull()
        val sleepScore = if (todaySleep != null) {
            WellnessScoreCalculator.calculateSleepScore(todaySleep.durationMin, settings.sleepGoalMin, todaySleep.quality)
        } else 70

        val (calcScore, calcLevel) = WellnessScoreCalculator.calculateRecoveryScore(
            sleepScore = sleepScore,
            consistencyScore = 70,
            recoveryCheckIn = null
        )

        val entry = RecoveryEntry(
            userId = userId,
            localDate = date,
            zoneId = getCurrentZoneId(),
            energy = energy.coerceIn(1, 5),
            soreness = soreness.coerceIn(1, 5),
            feeling = feeling,
            calculatedLevel = calcLevel,
            calculatedScore = calcScore
        )
        db.recoveryDao().insertRecovery(entry)
        recomputeSummary(userId, date)
        return entry
    }

    // --- DAILY SUMMARY & WELLNESS SCORE ---
    fun getSummary(userId: String, date: String = getTodayDate()): Flow<DailySummary?> =
        db.dailySummaryDao().getSummary(userId, date)

    fun getRecentSummaries(userId: String, limit: Int = 30): Flow<List<DailySummary>> =
        db.dailySummaryDao().getRecentSummaries(userId, limit)

    suspend fun recomputeSummary(userId: String, date: String) {
        val settings = db.settingsDao().getSettingsSync(userId) ?: WellnessSettings(userId = userId)
        val sleepEntries = db.sleepDao().getSleepForDateSync(userId, date)
        val mainSleep = sleepEntries.firstOrNull { !it.isNap } ?: sleepEntries.firstOrNull()
        val totalWater = db.waterDao().getWaterForDateSync(userId, date).sumOf { it.amountMl }
        val totalExercise = db.exerciseDao().getExerciseForDateSync(userId, date).sumOf { it.durationMin }
        val totalPushups = db.pushupDao().getPushupsForDateSync(userId, date).sumOf { it.repetitions }
        val recovery = db.recoveryDao().getRecoveryForDateSync(userId, date)

        val recentSummaries = db.dailySummaryDao().getRecentSummariesSync(userId, 7)
        val activeDaysCount = recentSummaries.count { it.waterMl > 0 || it.sleepMin > 0 || it.exerciseMin > 0 || it.pushups > 0 }.coerceAtLeast(1)

        val breakdown = WellnessScoreCalculator.calculateFullDayScore(
            settings = settings,
            todaySleep = mainSleep,
            todayWaterMl = totalWater,
            todayExerciseMin = totalExercise,
            todayPushups = totalPushups,
            todayRecovery = recovery,
            activeDaysLast7 = activeDaysCount,
            pastWeekSummaries = recentSummaries
        )

        val summary = DailySummary(
            userId = userId,
            localDate = date,
            wellnessScore = breakdown.score,
            sleepScore = breakdown.sleepScore,
            hydrationScore = breakdown.hydrationScore,
            activityScore = breakdown.activityScore,
            recoveryScore = breakdown.recoveryScore,
            consistencyScore = breakdown.consistencyScore,
            waterMl = totalWater,
            sleepMin = mainSleep?.durationMin ?: 0,
            exerciseMin = totalExercise,
            pushups = totalPushups,
            recoveryLevel = breakdown.recoveryLevel,
            recoveryEstimated = breakdown.isRecoveryEstimated,
            computedAt = System.currentTimeMillis()
        )
        db.dailySummaryDao().saveSummary(summary)
    }

    // --- EXPORT & BACKUP DATA ---
    suspend fun exportJson(userId: String): String {
        val user = db.userDao().getUserSync()
        val settings = db.settingsDao().getSettingsSync(userId)
        val sleep = db.sleepDao().getAllSleep(userId).firstOrNull() ?: emptyList()
        val water = db.waterDao().getAllWater(userId).firstOrNull() ?: emptyList()
        val exercise = db.exerciseDao().getAllExercise(userId).firstOrNull() ?: emptyList()
        val pushups = db.pushupDao().getAllPushups(userId).firstOrNull() ?: emptyList()
        val recovery = db.recoveryDao().getAllRecovery(userId).firstOrNull() ?: emptyList()
        val summaries = db.dailySummaryDao().getRecentSummariesSync(userId, 100)

        val root = JSONObject().apply {
            put("app", "AI Wellness & Recovery")
            put("version", "1.0")
            put("exportedAt", System.currentTimeMillis())

            put("user", JSONObject().apply {
                put("displayName", user?.displayName ?: "")
                put("email", user?.email ?: "")
                put("ageRange", user?.ageRange ?: "")
            })

            put("settings", JSONObject().apply {
                put("sleepGoalMin", settings?.sleepGoalMin ?: 480)
                put("waterGoalMl", settings?.waterGoalMl ?: 2500)
                put("exerciseGoalMin", settings?.exerciseGoalMin ?: 30)
                put("pushupGoal", settings?.pushupGoal ?: 50)
                put("units", settings?.units ?: "metric")
            })

            put("water", JSONArray().apply {
                water.forEach {
                    put(JSONObject().apply {
                        put("date", it.localDate)
                        put("amountMl", it.amountMl)
                        put("epoch", it.epoch)
                    })
                }
            })

            put("sleep", JSONArray().apply {
                sleep.forEach {
                    put(JSONObject().apply {
                        put("date", it.localDate)
                        put("durationMin", it.durationMin)
                        put("quality", it.quality)
                        put("bedtimeEpoch", it.bedtimeEpoch)
                        put("wakeEpoch", it.wakeEpoch)
                        put("notes", it.notes ?: "")
                    })
                }
            })

            put("exercise", JSONArray().apply {
                exercise.forEach {
                    put(JSONObject().apply {
                        put("date", it.localDate)
                        put("type", it.exerciseType)
                        put("durationMin", it.durationMin)
                        put("sets", it.sets ?: 0)
                        put("repetitions", it.repetitions ?: 0)
                    })
                }
            })

            put("pushups", JSONArray().apply {
                pushups.forEach {
                    put(JSONObject().apply {
                        put("date", it.localDate)
                        put("repetitions", it.repetitions)
                        put("epoch", it.epoch)
                    })
                }
            })

            put("recovery", JSONArray().apply {
                recovery.forEach {
                    put(JSONObject().apply {
                        put("date", it.localDate)
                        put("energy", it.energy)
                        put("soreness", it.soreness)
                        put("feeling", it.feeling)
                        put("level", it.calculatedLevel)
                    })
                }
            })
        }
        return root.toString(2)
    }

    suspend fun exportCsv(userId: String): String {
        val water = db.waterDao().getAllWater(userId).firstOrNull() ?: emptyList()
        val sleep = db.sleepDao().getAllSleep(userId).firstOrNull() ?: emptyList()
        val pushups = db.pushupDao().getAllPushups(userId).firstOrNull() ?: emptyList()

        val sb = StringBuilder()
        sb.append("Type,Date,Metric,Unit,Details\n")
        water.forEach {
            sb.append("Water,${it.localDate},${it.amountMl},ml,\n")
        }
        sleep.forEach {
            sb.append("Sleep,${it.localDate},${it.durationMin},minutes,Quality: ${it.quality}\n")
        }
        pushups.forEach {
            sb.append("Pushups,${it.localDate},${it.repetitions},reps,\n")
        }
        return sb.toString()
    }

    suspend fun restoreFromJson(userId: String, jsonStr: String): Boolean {
        try {
            val root = JSONObject(jsonStr)
            val waterArr = root.optJSONArray("water")
            if (waterArr != null) {
                for (i in 0 until waterArr.length()) {
                    val obj = waterArr.getJSONObject(i)
                    val date = obj.getString("date")
                    val ml = obj.getInt("amountMl")
                    val epoch = obj.optLong("epoch", System.currentTimeMillis())
                    db.waterDao().insertWater(
                        WaterEntry(
                            userId = userId,
                            amountMl = ml,
                            localDate = date,
                            epoch = epoch,
                            zoneId = getCurrentZoneId()
                        )
                    )
                }
            }

            val pushupArr = root.optJSONArray("pushups")
            if (pushupArr != null) {
                for (i in 0 until pushupArr.length()) {
                    val obj = pushupArr.getJSONObject(i)
                    val date = obj.getString("date")
                    val reps = obj.getInt("repetitions")
                    val epoch = obj.optLong("epoch", System.currentTimeMillis())
                    db.pushupDao().insertPushups(
                        PushupEntry(
                            userId = userId,
                            repetitions = reps,
                            localDate = date,
                            epoch = epoch,
                            zoneId = getCurrentZoneId()
                        )
                    )
                }
            }

            recomputeSummary(userId, getTodayDate())
            return true
        } catch (e: Exception) {
            return false
        }
    }

    suspend fun pushBackupToGoogleDrive(
        userId: String,
        passphrase: String,
        accessToken: String?,
        context: Context
    ): Result<String> {
        return try {
            val json = exportJson(userId)
            val encryptedBytes = CryptoUtils.encryptBackup(json, passphrase)
            val base64Payload = android.util.Base64.encodeToString(encryptedBytes, android.util.Base64.NO_WRAP)
            val driveManager = GoogleDriveSyncManager(context)
            driveManager.uploadToGoogleDrive(base64Payload, accessToken)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun restoreBackupFromGoogleDrive(
        userId: String,
        passphrase: String,
        accessToken: String?,
        context: Context
    ): Result<Boolean> {
        val driveManager = GoogleDriveSyncManager(context)
        val downloadResult = driveManager.downloadFromGoogleDrive(accessToken)
        if (downloadResult.isFailure) {
            return Result.failure(downloadResult.exceptionOrNull() ?: Exception("Failed to download from Drive"))
        }
        val payload = downloadResult.getOrThrow()
        return try {
            val bytes = android.util.Base64.decode(payload.trim(), android.util.Base64.NO_WRAP)
            val decryptedJson = CryptoUtils.decryptBackup(bytes, passphrase)
            val success = restoreFromJson(userId, decryptedJson)
            if (success) Result.success(true) else Result.failure(Exception("Incompatible or corrupted backup payload"))
        } catch (e: Exception) {
            Result.failure(Exception("Decryption failed. Incorrect passphrase or corrupted backup file.", e))
        }
    }

    suspend fun deleteAllData() {
        db.userDao().clearAll()
        db.settingsDao().clearAll()
        db.sleepDao().clearAll()
        db.waterDao().clearAll()
        db.exerciseDao().clearAll()
        db.pushupDao().clearAll()
        db.recoveryDao().clearAll()
        db.dailySummaryDao().clearAll()
        db.aiInsightDao().clearAll()
    }
}
