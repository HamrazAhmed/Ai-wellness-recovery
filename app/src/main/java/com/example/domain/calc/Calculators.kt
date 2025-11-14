package com.example.domain.calc

import com.example.data.model.DailySummary
import com.example.data.model.ExerciseEntry
import com.example.data.model.PushupEntry
import com.example.data.model.RecoveryEntry
import com.example.data.model.SleepEntry
import com.example.data.model.WaterEntry
import com.example.data.model.WellnessSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ScoreBreakdown(
    val score: Int?,
    val isEnoughData: Boolean,
    val daysLoggedCount: Int,
    val neededDays: Int = 3,
    val sleepScore: Int?,
    val hydrationScore: Int?,
    val activityScore: Int?,
    val recoveryScore: Int?,
    val consistencyScore: Int,
    val recoveryLevel: String,
    val isRecoveryEstimated: Boolean,
    val deltaPercent: Int?
)

object WellnessScoreCalculator {

    fun calculateSleepScore(sleepDurationMin: Int, goalMin: Int, quality: String): Int {
        if (goalMin <= 0) return 0
        val durationRatio = min(sleepDurationMin.toDouble() / goalMin.toDouble(), 1.0)
        val qualityFactor = when (quality.uppercase()) {
            "EXCELLENT" -> 1.00
            "GOOD" -> 0.80
            "FAIR" -> 0.50
            "POOR" -> 0.25
            else -> 0.70
        }
        return (100.0 * (0.80 * durationRatio + 0.20 * qualityFactor)).roundToInt().coerceIn(0, 100)
    }

    fun calculateHydrationScore(waterMl: Int, goalMl: Int): Int {
        if (goalMl <= 0) return 0
        return (100.0 * min(waterMl.toDouble() / goalMl.toDouble(), 1.0)).roundToInt().coerceIn(0, 100)
    }

    fun calculateActivityScore(
        exerciseMinutes: Int,
        exerciseGoalMin: Int,
        pushupsToday: Int,
        pushupGoal: Int
    ): Int {
        val exerciseRatio = if (exerciseGoalMin > 0) {
            min(exerciseMinutes.toDouble() / exerciseGoalMin.toDouble(), 1.0)
        } else 0.0

        val pushupRatio = if (pushupGoal > 0) {
            min(pushupsToday.toDouble() / pushupGoal.toDouble(), 1.0)
        } else 0.0

        val scoreRatio = if (pushupGoal > 0 && pushupsToday > 0) {
            max(exerciseRatio, 0.5 * exerciseRatio + 0.5 * pushupRatio)
        } else {
            exerciseRatio
        }
        return (100.0 * scoreRatio).roundToInt().coerceIn(0, 100)
    }

    fun calculateRecoveryScore(
        sleepScore: Int,
        consistencyScore: Int,
        recoveryCheckIn: RecoveryEntry?,
        hardExerciseYesterday: Boolean = false
    ): Pair<Int, String> {
        val (score, level) = if (recoveryCheckIn != null) {
            val energyN = (recoveryCheckIn.energy - 1).toDouble() / 4.0
            val sorenessN = (5 - recoveryCheckIn.soreness).toDouble() / 4.0
            val feelingN = when (recoveryCheckIn.feeling.uppercase()) {
                "EXCELLENT" -> 1.0
                "GOOD" -> 0.75
                "OKAY" -> 0.50
                "LOW" -> 0.25
                "POOR" -> 0.0
                else -> 0.5
            }
            val raw = 100.0 * (
                0.35 * (sleepScore / 100.0) +
                0.25 * energyN +
                0.15 * sorenessN +
                0.15 * feelingN +
                0.10 * (consistencyScore / 100.0)
            )
            val computedScore = raw.roundToInt().coerceIn(0, 100)
            var computedLevel = when {
                computedScore >= 80 -> "Excellent"
                computedScore >= 60 -> "Good"
                computedScore >= 40 -> "Fair"
                else -> "Low"
            }
            if (hardExerciseYesterday && recoveryCheckIn.soreness >= 4 && computedScore >= 60) {
                computedLevel = "Fair"
            }
            Pair(computedScore, computedLevel)
        } else {
            // Estimated from sleep and consistency
            val raw = 100.0 * (0.75 * (sleepScore / 100.0) + 0.25 * (consistencyScore / 100.0))
            val computedScore = raw.roundToInt().coerceIn(0, 100)
            val computedLevel = when {
                computedScore >= 80 -> "Excellent"
                computedScore >= 60 -> "Good"
                computedScore >= 40 -> "Fair"
                else -> "Low"
            }
            Pair(computedScore, computedLevel)
        }
        return Pair(score, level)
    }

    fun calculateFullDayScore(
        settings: WellnessSettings,
        todaySleep: SleepEntry?,
        todayWaterMl: Int,
        todayExerciseMin: Int,
        todayPushups: Int,
        todayRecovery: RecoveryEntry?,
        activeDaysLast7: Int,
        pastWeekSummaries: List<DailySummary>,
        hardExerciseYesterday: Boolean = false
    ): ScoreBreakdown {
        val consistencyScore = ((activeDaysLast7.toDouble() / 7.0) * 100.0).roundToInt().coerceIn(0, 100)

        val hasSleep = todaySleep != null
        val hasWater = todayWaterMl > 0
        val hasActivity = todayExerciseMin > 0 || todayPushups > 0
        val hasRecovery = todayRecovery != null

        val sleepScore = if (hasSleep) {
            calculateSleepScore(todaySleep!!.durationMin, settings.sleepGoalMin, todaySleep.quality)
        } else null

        val hydrationScore = if (hasWater) {
            calculateHydrationScore(todayWaterMl, settings.waterGoalMl)
        } else null

        val activityScore = if (hasActivity) {
            calculateActivityScore(todayExerciseMin, settings.exerciseGoalMin, todayPushups, settings.pushupGoal)
        } else null

        val baseSleepForRecovery = sleepScore ?: 70
        val (recoveryScore, recoveryLevel) = calculateRecoveryScore(
            sleepScore = baseSleepForRecovery,
            consistencyScore = consistencyScore,
            recoveryCheckIn = todayRecovery,
            hardExerciseYesterday = hardExerciseYesterday
        )

        // Count components with data today
        var loggedComponentsToday = 0
        if (hasSleep) loggedComponentsToday++
        if (hasWater) loggedComponentsToday++
        if (hasActivity) loggedComponentsToday++
        if (hasRecovery) loggedComponentsToday++

        // Insufficient data rule:
        // Need >= 3 distinct active days in last 7 days AND today has data for >= 2 components
        val isEnoughData = (activeDaysLast7 >= 3) && (loggedComponentsToday >= 2)

        val overallScore: Int? = if (isEnoughData) {
            var weightedSum = 0.0
            var weightSum = 0.0

            if (sleepScore != null) {
                weightedSum += 0.30 * sleepScore
                weightSum += 0.30
            }
            // recovery
            weightedSum += 0.25 * recoveryScore
            weightSum += 0.25

            if (hydrationScore != null) {
                weightedSum += 0.20 * hydrationScore
                weightSum += 0.20
            }
            if (activityScore != null) {
                weightedSum += 0.15 * activityScore
                weightSum += 0.15
            }
            // consistency always available
            weightedSum += 0.10 * consistencyScore
            weightSum += 0.10

            if (weightSum > 0) {
                (weightedSum / weightSum).roundToInt().coerceIn(0, 100)
            } else null
        } else null

        // Delta percent calculation:
        // Week over week change: delta% = (avg7 - prevAvg7) / prevAvg7 * 100
        val validScores = pastWeekSummaries.mapNotNull { it.wellnessScore }
        val deltaPercent: Int? = if (validScores.size >= 3 && overallScore != null) {
            val avg = validScores.average()
            if (avg > 0) {
                val delta = ((overallScore - avg) / avg * 100.0).roundToInt()
                delta
            } else null
        } else null

        return ScoreBreakdown(
            score = overallScore,
            isEnoughData = isEnoughData,
            daysLoggedCount = activeDaysLast7,
            sleepScore = sleepScore,
            hydrationScore = hydrationScore,
            activityScore = activityScore,
            recoveryScore = recoveryScore,
            consistencyScore = consistencyScore,
            recoveryLevel = recoveryLevel,
            isRecoveryEstimated = todayRecovery == null,
            deltaPercent = deltaPercent
        )
    }
}

object StreakCalculator {

    fun calculateStreaks(
        summaries: List<DailySummary>,
        waterGoalMl: Int,
        exerciseGoalMin: Int,
        pushupGoal: Int
    ): Pair<Int, Int> { // Overall streak, Hydration streak
        if (summaries.isEmpty()) return Pair(0, 0)

        // Sort descending by date (most recent first)
        val sorted = summaries.sortedByDescending { it.localDate }

        var hydrationStreak = 0
        var hydGraceUsed = false
        var daysSinceHydGrace = 99

        for (summary in sorted) {
            val metHydration = summary.waterMl >= waterGoalMl
            if (metHydration) {
                hydrationStreak++
                daysSinceHydGrace++
            } else {
                if (!hydGraceUsed && daysSinceHydGrace > 6) {
                    hydGraceUsed = true
                    daysSinceHydGrace = 0
                    // Grace day: continue streak
                } else {
                    break
                }
            }
        }

        var overallStreak = 0
        var overallGraceUsed = false
        var daysSinceOverallGrace = 99

        for (summary in sorted) {
            var conditionsMet = 0
            if (summary.waterMl >= waterGoalMl) conditionsMet++
            if (summary.sleepMin > 0) conditionsMet++
            if (summary.exerciseMin >= (exerciseGoalMin / 2) || summary.pushups >= (pushupGoal / 2)) conditionsMet++
            if (summary.recoveryLevel != null && !summary.recoveryEstimated) conditionsMet++

            if (conditionsMet >= 3) {
                overallStreak++
                daysSinceOverallGrace++
            } else {
                if (!overallGraceUsed && daysSinceOverallGrace > 6) {
                    overallGraceUsed = true
                    daysSinceOverallGrace = 0
                } else {
                    break
                }
            }
        }

        return Pair(max(overallStreak, 1), max(hydrationStreak, 1))
    }
}

object TrendCalculator {

    fun generateLocalTrends(
        thisWeekSleepAvgMin: Int,
        prevWeekSleepAvgMin: Int,
        waterGoalMetDays: Int,
        thisWeekPushups: Int,
        prevWeekPushups: Int
    ): List<String> {
        val trends = mutableListOf<String>()

        if (thisWeekSleepAvgMin > 0 && prevWeekSleepAvgMin > 0) {
            val diff = thisWeekSleepAvgMin - prevWeekSleepAvgMin
            if (diff > 5) {
                trends.add("Your average sleep increased by $diff minutes this week.")
            } else if (diff < -5) {
                trends.add("Your average sleep was ${-diff} minutes lower this week.")
            } else {
                trends.add("Your sleep schedule stayed very consistent this week.")
            }
        }

        trends.add("Hydration goal met on $waterGoalMetDays of 7 days.")

        if (thisWeekPushups > 0) {
            if (prevWeekPushups > 0) {
                val pct = (((thisWeekPushups - prevWeekPushups).toDouble() / prevWeekPushups) * 100).roundToInt()
                if (pct > 0) {
                    trends.add("Pushup volume up $pct% vs last week.")
                } else if (pct < 0) {
                    trends.add("Pushup volume was ${-pct}% compared with last week.")
                } else {
                    trends.add("Pushup volume matched last week ($thisWeekPushups reps).")
                }
            } else {
                trends.add("Completed $thisWeekPushups pushups this week!")
            }
        }

        return trends
    }
}
