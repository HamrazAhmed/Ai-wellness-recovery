package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WellnessSettings
import com.example.data.repository.WellnessRepository
import com.example.domain.calc.StreakCalculator
import com.example.ui.components.LogExerciseSheet
import com.example.ui.components.LogSleepSheet
import com.example.ui.components.MetricCard
import com.example.ui.components.QuickActionButton
import com.example.ui.components.QuickPushupSheet
import com.example.ui.components.QuickWaterSheet
import com.example.ui.components.RecoveryCheckinSheet
import com.example.ui.components.ScoreExplanationDialog
import com.example.ui.components.ScoreHeroCard
import com.example.ui.theme.AIWellnessTheme
import com.example.ui.theme.LocalWellnessColors
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    repository: WellnessRepository,
    onNavigateToSettings: () -> Unit,
    onNavigateToTrack: () -> Unit,
    onNavigateToInsights: () -> Unit,
    onNavigateToSleepDetail: () -> Unit,
    onNavigateToWaterDetail: () -> Unit,
    onNavigateToExerciseDetail: () -> Unit,
    onNavigateToPushupDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val wellnessColors = LocalWellnessColors.current

    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val settings by repository.getSettings(userId).collectAsState(initial = WellnessSettings(userId = userId))
    val currentSettings = settings ?: WellnessSettings(userId = userId)

    val todayDate = remember { repository.getTodayDate() }
    val todaySummary by repository.getSummary(userId, todayDate).collectAsState(initial = null)
    val recentSummaries by repository.getRecentSummaries(userId, 14).collectAsState(initial = emptyList())

    val todayWaterTotal by repository.getTodayWaterTotal(userId, todayDate).collectAsState(initial = 0)
    val todaySleepList by repository.getTodaySleep(userId, todayDate).collectAsState(initial = emptyList())
    val todayExerciseList by repository.getTodayExercise(userId, todayDate).collectAsState(initial = emptyList())
    val todayPushupsTotal by repository.getTodayPushupsTotal(userId, todayDate).collectAsState(initial = 0)
    val todayRecovery by repository.getTodayRecovery(userId, todayDate).collectAsState(initial = null)

    // Modal sheets visibility
    var showWaterSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showExerciseSheet by remember { mutableStateOf(false) }
    var showPushupSheet by remember { mutableStateOf(false) }
    var showRecoverySheet by remember { mutableStateOf(false) }
    var showScoreDialog by remember { mutableStateOf(false) }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }
    }

    val name = user?.displayName?.split(" ")?.firstOrNull() ?: "Friend"

    val (overallStreak, hydrationStreak) = remember(recentSummaries, currentSettings) {
        StreakCalculator.calculateStreaks(
            summaries = recentSummaries,
            waterGoalMl = currentSettings.waterGoalMl,
            exerciseGoalMin = currentSettings.exerciseGoalMin,
            pushupGoal = currentSettings.pushupGoal
        )
    }

    // Calculate week-over-week delta percent if enough historical scores exist
    val deltaPercent = remember(todaySummary, recentSummaries, todayDate) {
        val todayScore = todaySummary?.wellnessScore
        val priorScores = recentSummaries
            .filter { it.localDate != todayDate }
            .mapNotNull { it.wellnessScore }
        if (todayScore != null && priorScores.size >= 3) {
            val avg = priorScores.average()
            if (avg > 0.0) (((todayScore - avg) / avg) * 100.0).roundToInt() else null
        } else {
            null
        }
    }

    val activeDaysCount = remember(recentSummaries) {
        recentSummaries.count {
            it.waterMl > 0 || it.sleepMin > 0 || it.exerciseMin > 0 || it.pushups > 0
        }
    }

    val mainSleep = todaySleepList.firstOrNull { !it.isNap } ?: todaySleepList.firstOrNull()
    val sleepMinutes = mainSleep?.durationMin ?: 0
    val sleepQuality = mainSleep?.quality
    val exMinutes = todayExerciseList.sumOf { it.durationMin }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.statusBars,
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                // Top Bar: Greeting + Profile avatar button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$greeting, $name",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Here is your wellness rhythm for today",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Surface(
                        onClick = onNavigateToSettings,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(48.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("profile_avatar_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = name.take(1).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Wellness Score Hero Card
                ScoreHeroCard(
                    score = todaySummary?.wellnessScore,
                    deltaPercent = deltaPercent,
                    daysLogged = activeDaysCount,
                    neededDays = 3,
                    onInfoClick = { showScoreDialog = true },
                    onLogQuickAction = { showWaterSheet = true },
                    modifier = Modifier.testTag("score_hero_card")
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Quick Actions Row
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionButton(
                        icon = Icons.Default.WaterDrop,
                        label = "+ Water",
                        onClick = { showWaterSheet = true },
                        containerColor = wellnessColors.water.copy(alpha = 0.14f),
                        contentColor = wellnessColors.water,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_water_button")
                    )
                    QuickActionButton(
                        icon = Icons.Default.Bedtime,
                        label = "Log Sleep",
                        onClick = { showSleepSheet = true },
                        containerColor = wellnessColors.sleep.copy(alpha = 0.14f),
                        contentColor = wellnessColors.sleep,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_log_sleep_button")
                    )
                    QuickActionButton(
                        icon = Icons.Default.FitnessCenter,
                        label = "+ Exercise",
                        onClick = { showExerciseSheet = true },
                        containerColor = wellnessColors.exercise.copy(alpha = 0.14f),
                        contentColor = wellnessColors.exercise,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_exercise_button")
                    )
                    QuickActionButton(
                        icon = Icons.Default.LocalFireDepartment,
                        label = "+ Pushups",
                        onClick = { showPushupSheet = true },
                        containerColor = wellnessColors.pushups.copy(alpha = 0.14f),
                        contentColor = wellnessColors.pushups,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_add_pushups_button")
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Today's Summary Section Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Today's Summary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onNavigateToTrack() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Adaptive Summary Cards Grid for Hydration, Sleep, Exercise, Recovery, and Pushups
                DashboardSummarySection(
                    waterMl = todayWaterTotal,
                    waterGoalMl = currentSettings.waterGoalMl,
                    sleepMin = sleepMinutes,
                    sleepGoalMin = currentSettings.sleepGoalMin,
                    sleepQuality = sleepQuality,
                    exerciseMin = exMinutes,
                    exerciseGoalMin = currentSettings.exerciseGoalMin,
                    exerciseSessions = todayExerciseList.size,
                    pushupsTotal = todayPushupsTotal,
                    pushupGoal = currentSettings.pushupGoal,
                    recoveryLevel = todayRecovery?.calculatedLevel,
                    recoveryRecorded = todayRecovery != null,
                    isImperial = currentSettings.units == "imperial",
                    onWaterClick = onNavigateToWaterDetail,
                    onSleepClick = onNavigateToSleepDetail,
                    onExerciseClick = onNavigateToExerciseDetail,
                    onRecoveryClick = { showRecoverySheet = true },
                    onPushupsClick = onNavigateToPushupDetail
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Streaks Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "🔥", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "$overallStreak-Day Streak",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Overall consistency",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "💧", fontSize = 20.sp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "$hydrationStreak-Day Streak",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Hydration target",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // AI Insight Teaser Card
                Card(
                    onClick = onNavigateToInsights,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("insights_teaser_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Insight",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Weekly Wellness Insights",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Explore personalized trends & smart routine suggestions",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Disclaimer Footer
                Text(
                    text = "App-generated wellness indicators. Not medical measurements or medical advice.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )
            }
        }
    }

    // Modal Sheets
    if (showWaterSheet) {
        QuickWaterSheet(
            onDismiss = { showWaterSheet = false },
            onAddWater = { amount ->
                coroutineScope.launch {
                    val entry = repository.addWater(userId, amount)
                    val result = snackbarHostState.showSnackbar(
                        message = "+$amount ml added",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        repository.deleteWaterEntry(entry.id, userId)
                    }
                }
            }
        )
    }

    if (showSleepSheet) {
        LogSleepSheet(
            onDismiss = { showSleepSheet = false },
            onSaveSleep = { durationHours, quality, notes ->
                coroutineScope.launch {
                    val now = System.currentTimeMillis()
                    val wakeEpoch = now
                    val bedtimeEpoch = now - (durationHours * 3600 * 1000).toLong()
                    val entry = repository.logSleep(
                        userId = userId,
                        bedtimeEpoch = bedtimeEpoch,
                        wakeEpoch = wakeEpoch,
                        quality = quality,
                        notes = notes
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = "Sleep logged (${String.format(Locale.getDefault(), "%.1f", durationHours)}h)",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        repository.deleteSleepEntry(entry.id, userId)
                    }
                }
            }
        )
    }

    if (showExerciseSheet) {
        LogExerciseSheet(
            onDismiss = { showExerciseSheet = false },
            onSaveExercise = { type, durationMin, sets, reps, notes ->
                coroutineScope.launch {
                    val entry = repository.addExercise(
                        userId = userId,
                        exerciseType = type,
                        durationMin = durationMin,
                        sets = sets,
                        reps = reps,
                        notes = notes
                    )
                    val result = snackbarHostState.showSnackbar(
                        message = "$type ($durationMin min) logged",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        repository.deleteExerciseEntry(entry.id, userId)
                    }
                }
            }
        )
    }

    if (showPushupSheet) {
        QuickPushupSheet(
            onDismiss = { showPushupSheet = false },
            onAddPushups = { reps ->
                coroutineScope.launch {
                    val entry = repository.addPushups(userId, reps)
                    val result = snackbarHostState.showSnackbar(
                        message = "+$reps pushups logged",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        repository.deletePushupEntry(entry.id, userId)
                    }
                }
            }
        )
    }

    if (showRecoverySheet) {
        RecoveryCheckinSheet(
            onDismiss = { showRecoverySheet = false },
            onSaveRecovery = { energy, soreness, feeling ->
                coroutineScope.launch {
                    repository.recordRecovery(userId, energy, soreness, feeling)
                    snackbarHostState.showSnackbar("Recovery check-in recorded")
                }
            }
        )
    }

    if (showScoreDialog) {
        ScoreExplanationDialog(onDismiss = { showScoreDialog = false })
    }
}

@Composable
fun DashboardSummarySection(
    waterMl: Int,
    waterGoalMl: Int,
    sleepMin: Int,
    sleepGoalMin: Int,
    sleepQuality: String?,
    exerciseMin: Int,
    exerciseGoalMin: Int,
    exerciseSessions: Int,
    pushupsTotal: Int,
    pushupGoal: Int,
    recoveryLevel: String?,
    recoveryRecorded: Boolean,
    isImperial: Boolean,
    onWaterClick: () -> Unit,
    onSleepClick: () -> Unit,
    onExerciseClick: () -> Unit,
    onRecoveryClick: () -> Unit,
    onPushupsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val wellnessColors = LocalWellnessColors.current
    val locale = Locale.getDefault()

    // Hydration formatted values
    val waterFraction = if (waterGoalMl > 0) (waterMl.toFloat() / waterGoalMl.toFloat()) else 0f
    val waterPctInt = (waterFraction * 100).roundToInt()
    val waterValueText = if (isImperial) {
        val oz = (waterMl / 29.5735f).roundToInt()
        val goalOz = (waterGoalMl / 29.5735f).roundToInt()
        "$oz / $goalOz fl oz"
    } else {
        val liters = String.format(locale, "%.1f", waterMl / 1000f)
        val goalLiters = String.format(locale, "%.1f", waterGoalMl / 1000f)
        "$liters / $goalLiters L"
    }
    val remainingWaterText = if (waterMl >= waterGoalMl && waterGoalMl > 0) {
        "Daily hydration goal met"
    } else if (isImperial) {
        val leftOz = ((waterGoalMl - waterMl).coerceAtLeast(0) / 29.5735f).roundToInt()
        "$leftOz fl oz remaining"
    } else {
        val leftMl = (waterGoalMl - waterMl).coerceAtLeast(0)
        "$leftMl ml remaining"
    }

    // Sleep formatted values
    val hasSleep = sleepMin > 0
    val sleepHours = sleepMin / 60
    val sleepMinsRem = sleepMin % 60
    val sleepGoalHours = sleepGoalMin / 60
    val sleepFraction = if (hasSleep && sleepGoalMin > 0) (sleepMin.toFloat() / sleepGoalMin.toFloat()) else null
    val sleepValueText = if (hasSleep) "${sleepHours}h ${sleepMinsRem}m" else "—"
    val sleepSupporting = if (hasSleep) {
        "Quality: ${sleepQuality ?: "Good"} • Goal ${sleepGoalHours}h"
    } else {
        "Goal ${sleepGoalHours}h • Tap to log sleep"
    }

    // Exercise formatted values
    val exFraction = if (exerciseGoalMin > 0) (exerciseMin.toFloat() / exerciseGoalMin.toFloat()) else 0f
    val exPctInt = (exFraction * 100).roundToInt()
    val exValueText = "${exerciseMin}m / ${exerciseGoalMin}m"
    val exSupporting = when (exerciseSessions) {
        0 -> "No sessions yet • Tap to log"
        1 -> "1 session recorded today"
        else -> "$exerciseSessions sessions recorded today"
    }

    // Pushups formatted values
    val pushupFraction = if (pushupGoal > 0) (pushupsTotal.toFloat() / pushupGoal.toFloat()) else 0f
    val pushupPctInt = (pushupFraction * 100).roundToInt()

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 560.dp

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isWide) {
                // Wide layout: Primary 3 core metrics (Hydration, Sleep, Exercise) side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Hydration",
                        value = waterValueText,
                        supportingText = remainingWaterText,
                        icon = Icons.Default.WaterDrop,
                        iconColor = wellnessColors.water,
                        onClick = onWaterClick,
                        progressFraction = waterFraction,
                        badgeText = "$waterPctInt%",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hydration_summary_card")
                    )

                    MetricCard(
                        title = "Sleep",
                        value = sleepValueText,
                        supportingText = sleepSupporting,
                        icon = Icons.Default.Bedtime,
                        iconColor = wellnessColors.sleep,
                        onClick = onSleepClick,
                        progressFraction = sleepFraction,
                        badgeText = sleepQuality,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_summary_card")
                    )

                    MetricCard(
                        title = "Exercise",
                        value = exValueText,
                        supportingText = exSupporting,
                        icon = Icons.Default.FitnessCenter,
                        iconColor = wellnessColors.exercise,
                        onClick = onExerciseClick,
                        progressFraction = exFraction,
                        badgeText = "$exPctInt%",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exercise_summary_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Recovery",
                        value = recoveryLevel ?: "Good",
                        supportingText = if (recoveryRecorded) "Check-in recorded" else "Estimated • Tap to check in",
                        icon = Icons.Default.Favorite,
                        iconColor = wellnessColors.recovery,
                        onClick = onRecoveryClick,
                        badgeText = if (recoveryRecorded) "Checked" else "Est.",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recovery_summary_card")
                    )

                    MetricCard(
                        title = "Pushups",
                        value = "$pushupsTotal reps",
                        supportingText = "Daily goal: $pushupGoal reps",
                        icon = Icons.Default.LocalFireDepartment,
                        iconColor = wellnessColors.pushups,
                        onClick = onPushupsClick,
                        progressFraction = pushupFraction,
                        badgeText = "$pushupPctInt%",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pushups_summary_card")
                    )
                }
            } else {
                // Compact layout:
                // Featured Hydration summary card + Sleep & Exercise 2-col row + Recovery & Pushups row
                MetricCard(
                    title = "Hydration",
                    value = waterValueText,
                    supportingText = remainingWaterText,
                    icon = Icons.Default.WaterDrop,
                    iconColor = wellnessColors.water,
                    onClick = onWaterClick,
                    progressFraction = waterFraction,
                    badgeText = "$waterPctInt%",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hydration_summary_card")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Sleep",
                        value = sleepValueText,
                        supportingText = sleepSupporting,
                        icon = Icons.Default.Bedtime,
                        iconColor = wellnessColors.sleep,
                        onClick = onSleepClick,
                        progressFraction = sleepFraction,
                        badgeText = sleepQuality,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_summary_card")
                    )

                    MetricCard(
                        title = "Exercise",
                        value = exValueText,
                        supportingText = exSupporting,
                        icon = Icons.Default.FitnessCenter,
                        iconColor = wellnessColors.exercise,
                        onClick = onExerciseClick,
                        progressFraction = exFraction,
                        badgeText = "$exPctInt%",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("exercise_summary_card")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricCard(
                        title = "Recovery",
                        value = recoveryLevel ?: "Good",
                        supportingText = if (recoveryRecorded) "Check-in recorded" else "Estimated • Check in",
                        icon = Icons.Default.Favorite,
                        iconColor = wellnessColors.recovery,
                        onClick = onRecoveryClick,
                        badgeText = if (recoveryRecorded) "Checked" else "Est.",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("recovery_summary_card")
                    )

                    MetricCard(
                        title = "Pushups",
                        value = "$pushupsTotal reps",
                        supportingText = "Goal: $pushupGoal reps",
                        icon = Icons.Default.LocalFireDepartment,
                        iconColor = wellnessColors.pushups,
                        onClick = onPushupsClick,
                        progressFraction = pushupFraction,
                        badgeText = "$pushupPctInt%",
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pushups_summary_card")
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardSummaryPreviewLight() {
    AIWellnessTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            DashboardSummarySection(
                waterMl = 1900,
                waterGoalMl = 2500,
                sleepMin = 462,
                sleepGoalMin = 480,
                sleepQuality = "Good",
                exerciseMin = 32,
                exerciseGoalMin = 45,
                exerciseSessions = 2,
                pushupsTotal = 65,
                pushupGoal = 100,
                recoveryLevel = "Good",
                recoveryRecorded = true,
                isImperial = false,
                onWaterClick = {},
                onSleepClick = {},
                onExerciseClick = {},
                onRecoveryClick = {},
                onPushupsClick = {}
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardSummaryPreviewDark() {
    AIWellnessTheme(darkTheme = true) {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            DashboardSummarySection(
                waterMl = 1900,
                waterGoalMl = 2500,
                sleepMin = 462,
                sleepGoalMin = 480,
                sleepQuality = "Good",
                exerciseMin = 32,
                exerciseGoalMin = 45,
                exerciseSessions = 2,
                pushupsTotal = 65,
                pushupGoal = 100,
                recoveryLevel = "Good",
                recoveryRecorded = false,
                isImperial = false,
                onWaterClick = {},
                onSleepClick = {},
                onExerciseClick = {},
                onRecoveryClick = {},
                onPushupsClick = {}
            )
        }
    }
}
