package com.example

import com.example.data.crypto.CryptoUtils
import com.example.data.model.DailySummary
import com.example.data.model.SleepEntry
import com.example.data.model.WellnessSettings
import com.example.domain.calc.StreakCalculator
import com.example.domain.calc.WellnessScoreCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testSleepScoreCalculation() {
        // 8 hours sleep with goal 8 hours, quality Good (0.80)
        // Score = 100 * (0.80 * 1.0 + 0.20 * 0.80) = 100 * (0.80 + 0.16) = 96
        val score = WellnessScoreCalculator.calculateSleepScore(
            sleepDurationMin = 480,
            goalMin = 480,
            quality = "Good"
        )
        assertEquals(96, score)

        // 4 hours sleep with goal 8 hours, quality Fair (0.50)
        // Duration ratio = 0.5. 0.8 * 0.5 = 0.40. Quality = 0.20 * 0.5 = 0.10. Score = 50
        val halfScore = WellnessScoreCalculator.calculateSleepScore(
            sleepDurationMin = 240,
            goalMin = 480,
            quality = "Fair"
        )
        assertEquals(50, halfScore)
    }

    @Test
    fun testHydrationScoreCalculation() {
        val score100 = WellnessScoreCalculator.calculateHydrationScore(2500, 2500)
        assertEquals(100, score100)

        val score50 = WellnessScoreCalculator.calculateHydrationScore(1250, 2500)
        assertEquals(50, score50)

        // Capped at 100
        val scoreCapped = WellnessScoreCalculator.calculateHydrationScore(3500, 2500)
        assertEquals(100, scoreCapped)
    }

    @Test
    fun testActivityScoreCalculation() {
        // Met 30 min exercise out of 30 min goal
        val score = WellnessScoreCalculator.calculateActivityScore(
            exerciseMinutes = 30,
            exerciseGoalMin = 30,
            pushupsToday = 50,
            pushupGoal = 50
        )
        assertEquals(100, score)
    }

    @Test
    fun testInsufficientDataRule() {
        val settings = WellnessSettings(userId = "user1")
        // Only 1 day logged
        val breakdown = WellnessScoreCalculator.calculateFullDayScore(
            settings = settings,
            todaySleep = null,
            todayWaterMl = 500,
            todayExerciseMin = 0,
            todayPushups = 0,
            todayRecovery = null,
            activeDaysLast7 = 1,
            pastWeekSummaries = emptyList()
        )
        assertFalse(breakdown.isEnoughData)
        assertNull(breakdown.score)
    }

    @Test
    fun testSufficientDataScore() {
        val settings = WellnessSettings(userId = "user1")
        val sleep = SleepEntry(
            userId = "user1",
            localDate = "2026-10-08",
            bedtimeEpoch = 1000L,
            wakeEpoch = 28801000L,
            zoneId = "UTC",
            durationMin = 480,
            quality = "Good"
        )
        val breakdown = WellnessScoreCalculator.calculateFullDayScore(
            settings = settings,
            todaySleep = sleep,
            todayWaterMl = 2500,
            todayExerciseMin = 30,
            todayPushups = 50,
            todayRecovery = null,
            activeDaysLast7 = 4,
            pastWeekSummaries = emptyList()
        )
        assertTrue(breakdown.isEnoughData)
        assertNotNull(breakdown.score)
        assertTrue(breakdown.score!! > 75)
    }

    @Test
    fun testCryptoPinHashing() {
        val pin = "1234"
        val salt = CryptoUtils.generateSalt()
        val hash = CryptoUtils.hashPin(pin, salt)

        assertTrue(CryptoUtils.verifyPin(pin, hash, salt))
        assertFalse(CryptoUtils.verifyPin("9999", hash, salt))
    }

    @Test
    fun testBackupEncryptDecryptRoundTrip() {
        val sampleJson = """{"water":[{"amountMl":500,"date":"2026-10-08"}]}"""
        val passphrase = "SecretPassphrase123"

        val encrypted = CryptoUtils.encryptBackup(sampleJson, passphrase)
        assertNotNull(encrypted)
        assertTrue(encrypted.isNotEmpty())

        val decrypted = CryptoUtils.decryptBackup(encrypted, passphrase)
        assertEquals(sampleJson, decrypted)
    }

    @Test
    fun testStreakWithGraceDay() {
        val summaries = listOf(
            DailySummary(userId = "u", localDate = "2026-10-08", wellnessScore = 80, sleepScore = 80, hydrationScore = 100, activityScore = 80, recoveryScore = 80, consistencyScore = 100, waterMl = 2500),
            DailySummary(userId = "u", localDate = "2026-10-07", wellnessScore = 80, sleepScore = 80, hydrationScore = 0, activityScore = 80, recoveryScore = 80, consistencyScore = 100, waterMl = 500), // Grace day
            DailySummary(userId = "u", localDate = "2026-10-06", wellnessScore = 80, sleepScore = 80, hydrationScore = 100, activityScore = 80, recoveryScore = 80, consistencyScore = 100, waterMl = 2500)
        )
        val (overall, hydration) = StreakCalculator.calculateStreaks(summaries, waterGoalMl = 2500, exerciseGoalMin = 30, pushupGoal = 50)
        assertTrue(hydration >= 2)
    }
}
