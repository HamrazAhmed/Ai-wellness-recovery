package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WellnessSettings
import com.example.data.repository.WellnessRepository
import com.example.domain.ai.AiInsightResult
import com.example.domain.ai.AiInsightsService
import com.example.domain.calc.TrendCalculator
import com.example.ui.theme.MetricColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    repository: WellnessRepository,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""

    val settings by repository.getSettings(userId).collectAsState(initial = WellnessSettings(userId = userId))
    val currentSettings = settings ?: WellnessSettings(userId = userId)

    val recentSummaries by repository.getRecentSummaries(userId, 14).collectAsState(initial = emptyList())

    val thisWeekSummaries = recentSummaries.take(7)
    val prevWeekSummaries = recentSummaries.drop(7).take(7)

    val daysWithDataCount = thisWeekSummaries.count {
        it.sleepMin > 0 || it.waterMl > 0 || it.exerciseMin > 0 || it.pushups > 0
    }

    var isLoadingAi by remember { mutableStateOf(false) }
    var aiInsight by remember { mutableStateOf<AiInsightResult?>(null) }
    var aiError by remember { mutableStateOf<String?>(null) }

    // Aggregate overview stats
    val avgSleepMin = if (thisWeekSummaries.isNotEmpty()) {
        val valid = thisWeekSummaries.map { it.sleepMin }.filter { it > 0 }
        if (valid.isNotEmpty()) valid.average().toInt() else 0
    } else 0

    val avgWaterMl = if (thisWeekSummaries.isNotEmpty()) {
        val valid = thisWeekSummaries.map { it.waterMl }.filter { it > 0 }
        if (valid.isNotEmpty()) valid.average().toInt() else 0
    } else 0
    val waterGoalPct = if (currentSettings.waterGoalMl > 0) ((avgWaterMl.toFloat() / currentSettings.waterGoalMl) * 100).toInt() else 0

    val totalExerciseMin = thisWeekSummaries.sumOf { it.exerciseMin }
    val totalPushups = thisWeekSummaries.sumOf { it.pushups }

    // Local deterministic trends
    val prevAvgSleepMin = if (prevWeekSummaries.isNotEmpty()) {
        val valid = prevWeekSummaries.map { it.sleepMin }.filter { it > 0 }
        if (valid.isNotEmpty()) valid.average().toInt() else 0
    } else 0
    val waterGoalMetDays = thisWeekSummaries.count { it.waterMl >= currentSettings.waterGoalMl }
    val prevWeekPushups = prevWeekSummaries.sumOf { it.pushups }

    val localTrends = remember(thisWeekSummaries, prevWeekSummaries, currentSettings) {
        TrendCalculator.generateLocalTrends(
            thisWeekSleepAvgMin = avgSleepMin,
            prevWeekSleepAvgMin = prevAvgSleepMin,
            waterGoalMetDays = waterGoalMetDays,
            thisWeekPushups = totalPushups,
            prevWeekPushups = prevWeekPushups
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Wellness Insights",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            // Weekly Overview Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "This Week's Overview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OverviewItem(
                            label = "Sleep Avg",
                            value = if (avgSleepMin > 0) "${avgSleepMin / 60}h ${avgSleepMin % 60}m" else "—",
                            color = MetricColors.sleepLight
                        )
                        OverviewItem(
                            label = "Hydration",
                            value = "$waterGoalPct%",
                            color = MetricColors.waterLight
                        )
                        OverviewItem(
                            label = "Exercise",
                            value = "${totalExerciseMin}m",
                            color = MetricColors.exerciseLight
                        )
                        OverviewItem(
                            label = "Pushups",
                            value = "$totalPushups",
                            color = MetricColors.pushupsLight
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Calculated Trends Section
            Text(
                text = "Habit Trends",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (localTrends.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(20.dp)) {
                        Text("Log habits for 3+ days to see weekly trends.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                localTrends.forEach { trendText ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = trendText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // AI Wellness Insight Section
            Text(
                text = "AI Wellness Coach",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Smart Weekly Summary",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        if (!isLoadingAi && daysWithDataCount >= 2) {
                            Button(
                                onClick = {
                                    coroutineScope.launch {
                                        isLoadingAi = true
                                        aiError = null
                                        try {
                                            val metrics = AiInsightsService.aggregateFromSummaries(
                                                summaries = thisWeekSummaries,
                                                sleepGoalMin = currentSettings.sleepGoalMin,
                                                waterGoalMl = currentSettings.waterGoalMl
                                            )
                                            aiInsight = AiInsightsService.generateInsight(metrics)
                                        } catch (e: Exception) {
                                            aiError = "We couldn't analyze this right now. Please try again."
                                        } finally {
                                            isLoadingAi = false
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Analyze", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isLoadingAi) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Analyzing your weekly rhythm…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    } else if (daysWithDataCount < 2) {
                        // Insufficient data empty state (PRD §44)
                        Text(
                            text = "We need a little more data before we can provide useful insights. Track your sleep, water, and exercise for at least 2 to 3 days.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else if (aiInsight != null) {
                        SelectionContainer {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = aiInsight!!.summary,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )

                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "💡", fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = aiInsight!!.keyInsight,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Text(
                                    text = "Actionable Routine Suggestions:",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )

                                aiInsight!!.suggestions.forEach { tip ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tip,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                if (aiInsight!!.safetyNote.isNotBlank()) {
                                    Text(
                                        text = aiInsight!!.safetyNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    } else {
                        // Ready to generate prompt
                        Text(
                            text = "Generate a weekly wellness summary based on your aggregated sleep, hydration, and activity numbers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    isLoadingAi = true
                                    try {
                                        val metrics = AiInsightsService.aggregateFromSummaries(
                                            summaries = thisWeekSummaries,
                                            sleepGoalMin = currentSettings.sleepGoalMin,
                                            waterGoalMl = currentSettings.waterGoalMl
                                        )
                                        aiInsight = AiInsightsService.generateInsight(metrics)
                                    } catch (e: Exception) {
                                        aiError = "We couldn't analyze this right now. Please try again."
                                    } finally {
                                        isLoadingAi = false
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Generate Wellness Insight", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    if (aiError != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = aiError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "AI-generated wellness suggestions. Not medical advice.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun OverviewItem(
    label: String,
    value: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
