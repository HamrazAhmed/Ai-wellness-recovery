package com.example.domain.ai

import com.example.BuildConfig
import com.example.data.model.DailySummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class AggregatedWellnessMetrics(
    val sleepAverageHours: Float,
    val sleepGoalHours: Float,
    val sleepTrend: String,
    val hydrationAveragePercent: Int,
    val exerciseMinutesTotal: Int,
    val exerciseSessions: Int,
    val pushupsThisWeek: Int,
    val pushupTrend: String,
    val recoveryAverageLevel: String,
    val daysLogged: Int
)

data class AiInsightResult(
    val summary: String,
    val keyInsight: String,
    val suggestions: List<String>,
    val safetyNote: String,
    val isAiGenerated: Boolean = true
)

object AiInsightsService {

    private val blockedPhrases = listOf(
        "diagnos", "disease", "disorder", "prescrib", "medication",
        "cure", "treatment", "you have", "symptom of", "clinical"
    )

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    fun aggregateFromSummaries(
        summaries: List<DailySummary>,
        sleepGoalMin: Int,
        waterGoalMl: Int
    ): AggregatedWellnessMetrics {
        val daysWithLogs = summaries.filter { it.sleepMin > 0 || it.waterMl > 0 || it.exerciseMin > 0 || it.pushups > 0 }
        val count = daysWithLogs.size.coerceAtLeast(1)

        val totalSleepMin = daysWithLogs.map { it.sleepMin }.filter { it > 0 }
        val avgSleepMin = if (totalSleepMin.isNotEmpty()) totalSleepMin.average().toFloat() else 420f
        val avgSleepHours = (avgSleepMin / 60f)

        val totalWater = daysWithLogs.map { it.waterMl }
        val avgWater = if (totalWater.isNotEmpty()) totalWater.average().toFloat() else 0f
        val hydrationPct = if (waterGoalMl > 0) ((avgWater / waterGoalMl) * 100).toInt() else 0

        val totalExMin = summaries.sumOf { it.exerciseMin }
        val exSessions = summaries.count { it.exerciseMin > 0 }

        val totalPushups = summaries.sumOf { it.pushups }

        val recoveryLevels = summaries.mapNotNull { it.recoveryLevel }
        val avgRecovery = recoveryLevels.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: "Good"

        return AggregatedWellnessMetrics(
            sleepAverageHours = String.format("%.1f", avgSleepHours).toFloat(),
            sleepGoalHours = (sleepGoalMin / 60f),
            sleepTrend = if (avgSleepHours >= (sleepGoalMin / 60f) * 0.9) "stable" else "below_goal",
            hydrationAveragePercent = hydrationPct,
            exerciseMinutesTotal = totalExMin,
            exerciseSessions = exSessions,
            pushupsThisWeek = totalPushups,
            pushupTrend = if (totalPushups > 100) "active" else "building",
            recoveryAverageLevel = avgRecovery,
            daysLogged = count
        )
    }

    suspend fun generateInsight(metrics: AggregatedWellnessMetrics): AiInsightResult = withContext(Dispatchers.IO) {
        val apiKey = try {
            val field = BuildConfig::class.java.getField("GEMINI_API_KEY")
            field.get(null) as? String ?: ""
        } catch (_: Exception) {
            ""
        }

        // If API key is available and valid, attempt Gemini generation
        if (apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY") {
            try {
                val remoteResult = callGeminiApi(apiKey, metrics)
                if (isValidAiResponse(remoteResult)) {
                    return@withContext remoteResult
                }
            } catch (_: Exception) {
                // Graceful fallback to deterministic local coach below
            }
        }

        // Deterministic local smart insight fallback
        generateLocalInsight(metrics)
    }

    private fun callGeminiApi(apiKey: String, metrics: AggregatedWellnessMetrics): AiInsightResult {
        val prompt = """
            You are a calm, supportive personal wellness companion analyzing weekly habits for an Android wellness app.
            Never provide medical diagnoses, treatment, or prescribe anything. Focus strictly on encouraging routine consistency.
            
            Weekly Metrics:
            - Average Sleep: ${metrics.sleepAverageHours} hrs (Goal: ${metrics.sleepGoalHours} hrs)
            - Hydration: ${metrics.hydrationAveragePercent}% of daily goal
            - Total Exercise: ${metrics.exerciseMinutesTotal} min across ${metrics.exerciseSessions} sessions
            - Pushups this week: ${metrics.pushupsThisWeek}
            - Recovery feel: ${metrics.recoveryAverageLevel}
            - Days active: ${metrics.daysLogged} of 7
            
            Respond with pure JSON conforming to this structure:
            {
              "summary": "1 to 2 encouraging sentences on overall routine progress.",
              "keyInsight": "One specific habit observation (max 120 chars).",
              "suggestions": ["Short actionable habit tip 1", "Short actionable habit tip 2"],
              "safetyNote": "Remember to listen to your body and rest when fatigued."
            }
        """.trimIndent()

        val jsonBody = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.3)
                put("maxOutputTokens", 400)
            })
        }

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey")
            .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val response = okHttpClient.newCall(request).execute()
        if (!response.isSuccessful) {
            throw IllegalStateException("API error: ${response.code}")
        }

        val responseStr = response.body?.string() ?: throw IllegalStateException("Empty body")
        val json = JSONObject(responseStr)
        val text = json.getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")

        val resultJson = JSONObject(text)
        val summary = resultJson.optString("summary", "Great consistency logged this week across your daily habits.")
        val keyInsight = resultJson.optString("keyInsight", "Consistency in hydration and sleep reinforces daily energy.")
        val suggestionsList = mutableListOf<String>()
        val sugArray = resultJson.optJSONArray("suggestions")
        if (sugArray != null) {
            for (i in 0 until sugArray.length()) {
                suggestionsList.add(sugArray.getString(i))
            }
        }
        if (suggestionsList.isEmpty()) {
            suggestionsList.add("Keep a steady evening wind-down routine.")
            suggestionsList.add("Drink a glass of water first thing in the morning.")
        }
        val safety = resultJson.optString("safetyNote", "Keep listening to your body and adjust rest as needed.")

        return AiInsightResult(
            summary = summary,
            keyInsight = keyInsight,
            suggestions = suggestionsList,
            safetyNote = safety,
            isAiGenerated = true
        )
    }

    private fun isValidAiResponse(result: AiInsightResult): Boolean {
        val combined = "${result.summary} ${result.keyInsight} ${result.suggestions.joinToString(" ")}".lowercase()
        for (phrase in blockedPhrases) {
            if (combined.contains(phrase)) return false
        }
        return result.summary.isNotBlank() && result.suggestions.isNotEmpty()
    }

    fun generateLocalInsight(metrics: AggregatedWellnessMetrics): AiInsightResult {
        val summary = when {
            metrics.sleepAverageHours >= metrics.sleepGoalHours && metrics.hydrationAveragePercent >= 80 ->
                "Outstanding balance this week! Your sleep and hydration habits are both right on target."
            metrics.sleepAverageHours < metrics.sleepGoalHours * 0.85 ->
                "Your biggest growth opportunity this week is sleep consistency. Increasing your sleep duration will boost recovery."
            metrics.hydrationAveragePercent < 70 ->
                "You\'ve maintained solid movement, but staying hydrated will help elevate your overall energy levels."
            else ->
                "Solid consistency across ${metrics.daysLogged} days this week. Small daily habits create lasting vitality."
        }

        val keyInsight = when {
            metrics.sleepAverageHours < metrics.sleepGoalHours ->
                "Average sleep is ${(metrics.sleepGoalHours - metrics.sleepAverageHours).let { String.format("%.1f", it) }}h below your daily target."
            metrics.pushupsThisWeek > 150 ->
                "Great upper-body endurance with ${metrics.pushupsThisWeek} total pushups recorded!"
            metrics.hydrationAveragePercent >= 90 ->
                "Hydration was a standout strength throughout the week."
            else ->
                "Movement routines are steady; focus on regular recovery intervals."
        }

        val suggestions = mutableListOf<String>()
        if (metrics.sleepAverageHours < metrics.sleepGoalHours) {
            suggestions.add("Aim for a consistent bedtime within a 30-minute window each night.")
        }
        if (metrics.hydrationAveragePercent < 85) {
            suggestions.add("Keep a water bottle nearby during morning hours to hit your hydration goal early.")
        }
        if (metrics.exerciseMinutesTotal > 0) {
            suggestions.add("Include light post-workout stretches to support muscle recovery.")
        } else {
            suggestions.add("Consider a brisk 15-minute walk to jumpstart your daily activity score.")
        }

        return AiInsightResult(
            summary = summary,
            keyInsight = keyInsight,
            suggestions = suggestions.take(3),
            safetyNote = "Always adjust pace according to your energy and well-being.",
            isAiGenerated = false
        )
    }
}
