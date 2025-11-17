package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.WellnessSettings
import com.example.data.repository.WellnessRepository
import com.example.ui.components.LogExerciseSheet
import com.example.ui.components.LogSleepSheet
import com.example.ui.components.ProgressRing
import com.example.ui.components.QuickPushupSheet
import com.example.ui.components.QuickWaterSheet
import com.example.ui.components.RecoveryCheckinSheet
import com.example.ui.components.SimpleBarChart
import com.example.ui.theme.MetricColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackHubScreen(
    repository: WellnessRepository,
    onNavigateToSleep: () -> Unit,
    onNavigateToWater: () -> Unit,
    onNavigateToExercise: () -> Unit,
    onNavigateToPushups: () -> Unit,
    modifier: Modifier = Modifier
) {
    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val todayDate = remember { repository.getTodayDate() }

    val todayWater by repository.getTodayWaterTotal(userId, todayDate).collectAsState(initial = 0)
    val todaySleep by repository.getTodaySleep(userId, todayDate).collectAsState(initial = emptyList())
    val todayExercise by repository.getTodayExercise(userId, todayDate).collectAsState(initial = emptyList())
    val todayPushups by repository.getTodayPushupsTotal(userId, todayDate).collectAsState(initial = 0)
    val todayRecovery by repository.getTodayRecovery(userId, todayDate).collectAsState(initial = null)

    var showWaterSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }
    var showExerciseSheet by remember { mutableStateOf(false) }
    var showPushupSheet by remember { mutableStateOf(false) }
    var showRecoverySheet by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Track Habits",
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
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "What would you like to record today?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Sleep
            val mainSleep = todaySleep.firstOrNull { !it.isNap } ?: todaySleep.firstOrNull()
            val sleepStatus = if (mainSleep != null) "${mainSleep.durationMin / 60}h ${mainSleep.durationMin % 60}m logged" else "Not logged yet"
            TrackHubRow(
                title = "Sleep",
                status = sleepStatus,
                icon = Icons.Default.Bedtime,
                iconColor = MetricColors.sleepLight,
                actionLabel = "Log Sleep",
                onRowClick = onNavigateToSleep,
                onActionClick = { showSleepSheet = true }
            )

            // Water
            val waterStatus = "${String.format("%.1f", todayWater / 1000f)} L logged today"
            TrackHubRow(
                title = "Water",
                status = waterStatus,
                icon = Icons.Default.WaterDrop,
                iconColor = MetricColors.waterLight,
                actionLabel = "+ 250 ml",
                onRowClick = onNavigateToWater,
                onActionClick = {
                    coroutineScope.launch {
                        repository.addWater(userId, 250)
                    }
                }
            )

            // Exercise
            val exMinutes = todayExercise.sumOf { it.durationMin }
            val exStatus = if (exMinutes > 0) "$exMinutes min across ${todayExercise.size} sessions" else "Not logged yet"
            TrackHubRow(
                title = "Exercise",
                status = exStatus,
                icon = Icons.Default.FitnessCenter,
                iconColor = MetricColors.exerciseLight,
                actionLabel = "+ Add",
                onRowClick = onNavigateToExercise,
                onActionClick = { showExerciseSheet = true }
            )

            // Pushups
            val pushStatus = "$todayPushups reps completed today"
            TrackHubRow(
                title = "Pushups",
                status = pushStatus,
                icon = Icons.Default.LocalFireDepartment,
                iconColor = MetricColors.pushupsLight,
                actionLabel = "+ 10",
                onRowClick = onNavigateToPushups,
                onActionClick = {
                    coroutineScope.launch {
                        repository.addPushups(userId, 10)
                    }
                }
            )

            // Recovery Check-in
            val recStatus = if (todayRecovery != null) "Recorded: ${todayRecovery?.calculatedLevel} (${todayRecovery?.energy}/5 energy)" else "Not checked in yet"
            TrackHubRow(
                title = "Recovery Check-in",
                status = recStatus,
                icon = Icons.Default.Favorite,
                iconColor = MetricColors.recoveryLight,
                actionLabel = "Check In",
                onRowClick = { showRecoverySheet = true },
                onActionClick = { showRecoverySheet = true }
            )
        }
    }

    if (showWaterSheet) {
        QuickWaterSheet(
            onDismiss = { showWaterSheet = false },
            onAddWater = { amount ->
                coroutineScope.launch { repository.addWater(userId, amount) }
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
                    repository.logSleep(
                        userId = userId,
                        bedtimeEpoch = bedtimeEpoch,
                        wakeEpoch = wakeEpoch,
                        quality = quality,
                        notes = notes
                    )
                }
            }
        )
    }

    if (showExerciseSheet) {
        LogExerciseSheet(
            onDismiss = { showExerciseSheet = false },
            onSaveExercise = { type, durationMin, sets, reps, notes ->
                coroutineScope.launch {
                    repository.addExercise(
                        userId = userId,
                        exerciseType = type,
                        durationMin = durationMin,
                        sets = sets,
                        reps = reps,
                        notes = notes
                    )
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
                }
            }
        )
    }
}

@Composable
fun TrackHubRow(
    title: String,
    status: String,
    icon: ImageVector,
    iconColor: Color,
    actionLabel: String,
    onRowClick: () -> Unit,
    onActionClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onRowClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(24.dp))
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(text = status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = iconColor.copy(alpha = 0.12f),
                    contentColor = iconColor
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Text(text = actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.width(6.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

// -------------------------------------------------------------------
// WATER DETAIL SCREEN
// -------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterDetailScreen(
    repository: WellnessRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val todayDate = remember { repository.getTodayDate() }

    val settings by repository.getSettings(userId).collectAsState(initial = WellnessSettings(userId = userId))
    val currentSettings = settings ?: WellnessSettings(userId = userId)

    val todayTotal by repository.getTodayWaterTotal(userId, todayDate).collectAsState(initial = 0)
    val entries by repository.getTodayWaterEntries(userId, todayDate).collectAsState(initial = emptyList())
    val recentSummaries by repository.getRecentSummaries(userId, 7).collectAsState(initial = emptyList())

    var showQuickSheet by remember { mutableStateOf(false) }

    val progress = if (currentSettings.waterGoalMl > 0) {
        (todayTotal.toFloat() / currentSettings.waterGoalMl.toFloat())
    } else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Water Tracker", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Big Circular Progress Ring
            ProgressRing(
                progress = progress,
                color = MetricColors.waterLight,
                strokeWidth = 16.dp,
                modifier = Modifier.size(200.dp),
                contentDescriptionText = "Water: $todayTotal of ${currentSettings.waterGoalMl} ml"
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MetricColors.waterLight
                    )
                    Text(
                        text = "${String.format("%.1f", todayTotal / 1000f)} L of ${String.format("%.1f", currentSettings.waterGoalMl / 1000f)} L",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick increment buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(250, 350, 500).forEach { amount ->
                    Button(
                        onClick = {
                            coroutineScope.launch { repository.addWater(userId, amount) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MetricColors.waterLight.copy(alpha = 0.14f),
                            contentColor = MetricColors.waterLight
                        )
                    ) {
                        Text("+$amount ml", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = { showQuickSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Custom Amount…")
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 7-day mini bar chart
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Past 7 Days",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val chartData = recentSummaries.take(7).reversed().map { (it.waterMl / 1000f) }
                    val labels = recentSummaries.take(7).reversed().map { it.localDate.takeLast(2) }

                    if (chartData.isNotEmpty()) {
                        SimpleBarChart(
                            data = chartData,
                            labels = labels,
                            goalValue = (currentSettings.waterGoalMl / 1000f),
                            barColor = MetricColors.waterLight
                        )
                    } else {
                        Text("No past week data recorded yet.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Today's entries
            Text(
                text = "Today's Intake Log",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (entries.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No water logged yet today. Tap +250 ml to begin!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
                entries.forEach { entry ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "+${entry.amountMl} ml",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MetricColors.waterLight
                                )
                                Text(
                                    text = timeFormat.format(Date(entry.epoch)),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        repository.deleteWaterEntry(entry.id, userId)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickSheet) {
        QuickWaterSheet(
            onDismiss = { showQuickSheet = false },
            onAddWater = { amount ->
                coroutineScope.launch { repository.addWater(userId, amount) }
            }
        )
    }
}

// -------------------------------------------------------------------
// SLEEP DETAIL SCREEN
// -------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepDetailScreen(
    repository: WellnessRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val todayDate = remember { repository.getTodayDate() }

    val settings by repository.getSettings(userId).collectAsState(initial = WellnessSettings(userId = userId))
    val currentSettings = settings ?: WellnessSettings(userId = userId)

    val todaySleepList by repository.getTodaySleep(userId, todayDate).collectAsState(initial = emptyList())
    val recentSummaries by repository.getRecentSummaries(userId, 7).collectAsState(initial = emptyList())

    var showSleepSheet by remember { mutableStateOf(false) }

    val mainSleep = todaySleepList.firstOrNull { !it.isNap } ?: todaySleepList.firstOrNull()
    val sleepHours = if (mainSleep != null) mainSleep.durationMin / 60 else 0
    val sleepMins = if (mainSleep != null) mainSleep.durationMin % 60 else 0

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sleep Tracker", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showSleepSheet = true },
                containerColor = MetricColors.sleepLight,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Log Sleep")
            }
        },
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Last Night Hero Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Last Night's Sleep",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (mainSleep != null) "${sleepHours}h ${sleepMins}m" else "No Sleep Logged",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MetricColors.sleepLight
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (mainSleep != null) {
                        val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                        Text(
                            text = "Bedtime: ${timeFormat.format(Date(mainSleep.bedtimeEpoch))}  •  Wake: ${timeFormat.format(Date(mainSleep.wakeEpoch))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Quality: ${mainSleep.quality}  •  Goal: ${currentSettings.sleepGoalMin / 60}h",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Track your sleep to unlock your recovery indicator and wellness trends.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 7-Day Chart
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "7-Day Sleep Duration",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val chartData = recentSummaries.take(7).reversed().map { (it.sleepMin / 60f) }
                    val labels = recentSummaries.take(7).reversed().map { it.localDate.takeLast(2) }

                    if (chartData.isNotEmpty()) {
                        SimpleBarChart(
                            data = chartData,
                            labels = labels,
                            goalValue = (currentSettings.sleepGoalMin / 60f),
                            barColor = MetricColors.sleepLight
                        )
                    } else {
                        Text("No sleep history yet.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Entries
            Text(
                text = "Recent Sleep Entries",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (todaySleepList.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No sleep entries recorded for today.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                todaySleepList.forEach { entry ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${entry.durationMin / 60}h ${entry.durationMin % 60}m",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MetricColors.sleepLight
                                )
                                Text(
                                    text = "Quality: ${entry.quality}${if (entry.isNap) " (Nap)" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        repository.deleteSleepEntry(entry.id, userId)
                                    }
                                }
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSleepSheet) {
        LogSleepSheet(
            onDismiss = { showSleepSheet = false },
            onSaveSleep = { durationHours, quality, notes ->
                coroutineScope.launch {
                    val now = System.currentTimeMillis()
                    val wakeEpoch = now
                    val bedtimeEpoch = now - (durationHours * 3600 * 1000).toLong()
                    repository.logSleep(
                        userId = userId,
                        bedtimeEpoch = bedtimeEpoch,
                        wakeEpoch = wakeEpoch,
                        quality = quality,
                        notes = notes
                    )
                }
            }
        )
    }
}

// -------------------------------------------------------------------
// PUSHUP DETAIL SCREEN
// -------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PushupDetailScreen(
    repository: WellnessRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val todayDate = remember { repository.getTodayDate() }

    val settings by repository.getSettings(userId).collectAsState(initial = WellnessSettings(userId = userId))
    val currentSettings = settings ?: WellnessSettings(userId = userId)

    val todayTotal by repository.getTodayPushupsTotal(userId, todayDate).collectAsState(initial = 0)
    val entries by repository.getPushupsForDate(userId, todayDate).collectAsState(initial = emptyList())
    val personalRecord by repository.getPersonalRecord(userId).collectAsState(initial = 0)
    val recentSummaries by repository.getRecentSummaries(userId, 7).collectAsState(initial = emptyList())

    var showPushupSheet by remember { mutableStateOf(false) }

    val progress = if (currentSettings.pushupGoal > 0) {
        (todayTotal.toFloat() / currentSettings.pushupGoal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pushup Tracker", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Big Display Number
            Text(
                text = "Today's Pushups",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "$todayTotal",
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                fontWeight = FontWeight.Bold,
                color = MetricColors.pushupsLight
            )

            Text(
                text = "Goal: ${currentSettings.pushupGoal} reps (${(progress * 100).toInt()}%)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = MetricColors.pushupsLight,
                trackColor = MetricColors.pushupsLight.copy(alpha = 0.15f)
            )

            if (todayTotal >= currentSettings.pushupGoal && currentSettings.pushupGoal > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = Color(0xFFFFF3E0),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MetricColors.pushupsLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Goal reached — nice work!", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MetricColors.pushupsLight)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Big Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(10, 20).forEach { reps ->
                    Button(
                        onClick = {
                            coroutineScope.launch { repository.addPushups(userId, reps) }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MetricColors.pushupsLight,
                            contentColor = Color.White
                        )
                    ) {
                        Text("+$reps", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = { showPushupSheet = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("Custom", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Stats row (Today, Week, Personal Best)
            val thisWeekTotal = recentSummaries.sumOf { it.pushups }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("This Week", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$thisWeekTotal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Personal Best", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$personalRecord", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MetricColors.pushupsLight)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Entries List
            Text(
                text = "Today's Sets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (entries.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No pushups logged yet today.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                entries.forEach { entry ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "+${entry.repetitions} reps",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MetricColors.pushupsLight
                            )
                            IconButton(
                                onClick = {
                                    coroutineScope.launch { repository.deletePushupEntry(entry.id, userId) }
                                }
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPushupSheet) {
        QuickPushupSheet(
            onDismiss = { showPushupSheet = false },
            onAddPushups = { reps ->
                coroutineScope.launch { repository.addPushups(userId, reps) }
            }
        )
    }
}

// -------------------------------------------------------------------
// EXERCISE DETAIL SCREEN
// -------------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    repository: WellnessRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val todayDate = remember { repository.getTodayDate() }

    val settings by repository.getSettings(userId).collectAsState(initial = WellnessSettings(userId = userId))
    val currentSettings = settings ?: WellnessSettings(userId = userId)

    val todayEntries by repository.getTodayExercise(userId, todayDate).collectAsState(initial = emptyList())
    val todayMinutes by repository.getTodayExerciseMinutes(userId, todayDate).collectAsState(initial = 0)

    var showExerciseSheet by remember { mutableStateOf(false) }

    val progress = if (currentSettings.exerciseGoalMin > 0) {
        (todayMinutes.toFloat() / currentSettings.exerciseGoalMin.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Exercise Tracker", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showExerciseSheet = true },
                containerColor = MetricColors.exerciseLight,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Exercise")
            }
        },
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ProgressRing(
                progress = progress,
                color = MetricColors.exerciseLight,
                strokeWidth = 16.dp,
                modifier = Modifier.size(190.dp),
                contentDescriptionText = "Exercise: $todayMinutes of ${currentSettings.exerciseGoalMin} min"
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${todayMinutes}m",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = MetricColors.exerciseLight
                    )
                    Text(
                        text = "Goal ${currentSettings.exerciseGoalMin} min",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Today's Workouts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.Start)
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (todayEntries.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                        Text("No workouts recorded today. Tap + to log exercise!", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                todayEntries.forEach { entry ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = entry.exerciseType,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${entry.durationMin} minutes${if (entry.repetitions != null) " • ${entry.repetitions} reps" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    coroutineScope.launch { repository.deleteExerciseEntry(entry.id, userId) }
                                }
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExerciseSheet) {
        LogExerciseSheet(
            onDismiss = { showExerciseSheet = false },
            onSaveExercise = { type, durationMin, sets, reps, notes ->
                coroutineScope.launch {
                    repository.addExercise(
                        userId = userId,
                        exerciseType = type,
                        durationMin = durationMin,
                        sets = sets,
                        reps = reps,
                        notes = notes
                    )
                }
            }
        )
    }
}
