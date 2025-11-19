package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.crypto.CryptoUtils
import com.example.data.model.User
import com.example.data.model.WellnessSettings
import com.example.data.repository.WellnessRepository
import com.example.ui.components.ScoreExplanationDialog
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsRootScreen(
    repository: WellnessRepository,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val settings by repository.getSettings(userId).collectAsState(initial = WellnessSettings(userId = userId))
    val currentSettings = settings ?: WellnessSettings(userId = userId)

    var showGoalsDialog by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var showRestoreDialog by remember { mutableStateOf(false) }
    var showDriveDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showScoreExplainDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Account Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (user?.displayName ?: "U").take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.displayName ?: "Local Profile",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (user?.isLocalProfile == true) "Local Profile (On-Device Storage)" else (user?.email ?: "Signed in with Google"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(onClick = onSignOut) {
                        Text("Sign Out")
                    }
                }
            }

            // Section: Preferences
            Text(
                text = "Personalization",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            SettingsItemRow(
                icon = Icons.Default.Flag,
                title = "Daily Goals",
                subtitle = "Sleep ${currentSettings.sleepGoalMin / 60}h, Water ${String.format("%.1f", currentSettings.waterGoalMl / 1000f)}L, Exercise ${currentSettings.exerciseGoalMin}m",
                onClick = { showGoalsDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.Lock,
                title = "App Lock (PIN Protection)",
                subtitle = if (currentSettings.appLockEnabled) "Enabled • Tap to modify" else "Disabled • Off",
                onClick = { showAppLockDialog = true }
            )

            // Section: Backup & Data
            Text(
                text = "Backup & Storage",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            SettingsItemRow(
                icon = Icons.Default.CloudUpload,
                title = "Google Drive Cloud Backup",
                subtitle = "AES-256 encrypted sync directly linked to Google Drive",
                onClick = { showDriveDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.CloudUpload,
                title = "Encrypted Backup",
                subtitle = "Export or create encrypted backup with passphrase",
                onClick = { showBackupDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.Download,
                title = "Restore from Backup",
                subtitle = "Decrypt and restore your verified wellness logs",
                onClick = { showRestoreDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.Upload,
                title = "Export Data (JSON / CSV)",
                subtitle = "Export unencrypted file for personal analysis",
                onClick = { showExportDialog = true }
            )

            // Section: About
            Text(
                text = "About & Transparency",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            SettingsItemRow(
                icon = Icons.Default.Info,
                title = "How Scores Work",
                subtitle = "View formula weights and non-medical guidelines",
                onClick = { showScoreExplainDialog = true }
            )

            SettingsItemRow(
                icon = Icons.Default.Security,
                title = "Privacy & Safety Standards",
                subtitle = "Zero ads, local-first database, non-medical assurance",
                onClick = {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Your health data remains local on your device.")
                    }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Delete All Local Data
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDeleteConfirmDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Delete All Local Data",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Irreversibly erase database entries and preferences",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Dialogs: Goals
    if (showGoalsDialog) {
        var sleepGoalHours by remember { mutableIntStateOf(currentSettings.sleepGoalMin / 60) }
        var waterGoalLiters by remember { mutableFloatStateOf(currentSettings.waterGoalMl / 1000f) }
        var exerciseGoalMin by remember { mutableIntStateOf(currentSettings.exerciseGoalMin) }
        var pushupGoal by remember { mutableIntStateOf(currentSettings.pushupGoal) }

        AlertDialog(
            onDismissRequest = { showGoalsDialog = false },
            title = { Text("Edit Daily Goals", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Sleep Target: ${sleepGoalHours}h")
                        Row {
                            OutlinedButton(onClick = { if (sleepGoalHours > 4) sleepGoalHours-- }) { Text("-") }
                            Spacer(modifier = Modifier.width(4.dp))
                            OutlinedButton(onClick = { if (sleepGoalHours < 12) sleepGoalHours++ }) { Text("+") }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Water Target: ${String.format("%.1f", waterGoalLiters)} L")
                        Row {
                            OutlinedButton(onClick = { if (waterGoalLiters > 1.0f) waterGoalLiters -= 0.5f }) { Text("-") }
                            Spacer(modifier = Modifier.width(4.dp))
                            OutlinedButton(onClick = { if (waterGoalLiters < 6.0f) waterGoalLiters += 0.5f }) { Text("+") }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Exercise: ${exerciseGoalMin} min")
                        Row {
                            OutlinedButton(onClick = { if (exerciseGoalMin > 10) exerciseGoalMin -= 5 }) { Text("-") }
                            Spacer(modifier = Modifier.width(4.dp))
                            OutlinedButton(onClick = { if (exerciseGoalMin < 180) exerciseGoalMin += 5 }) { Text("+") }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pushups: $pushupGoal reps")
                        Row {
                            OutlinedButton(onClick = { if (pushupGoal > 10) pushupGoal -= 10 }) { Text("-") }
                            Spacer(modifier = Modifier.width(4.dp))
                            OutlinedButton(onClick = { if (pushupGoal < 300) pushupGoal += 10 }) { Text("+") }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val updated = currentSettings.copy(
                                sleepGoalMin = sleepGoalHours * 60,
                                waterGoalMl = (waterGoalLiters * 1000).toInt(),
                                exerciseGoalMin = exerciseGoalMin,
                                pushupGoal = pushupGoal
                            )
                            repository.saveSettings(updated)
                            showGoalsDialog = false
                            snackbarHostState.showSnackbar("Goals updated")
                        }
                    }
                ) {
                    Text("Save Goals")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGoalsDialog = false }) { Text("Cancel") }
            }
        )
    }

    // App Lock Dialog
    if (showAppLockDialog) {
        var pinInput by remember { mutableStateOf("") }
        var confirmPinInput by remember { mutableStateOf("") }
        var isToggleEnabled by remember { mutableStateOf(currentSettings.appLockEnabled) }

        AlertDialog(
            onDismissRequest = { showAppLockDialog = false },
            title = { Text("App Lock Settings", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable PIN Lock")
                        Switch(
                            checked = isToggleEnabled,
                            onCheckedChange = { isToggleEnabled = it }
                        )
                    }

                    if (isToggleEnabled) {
                        Text(
                            text = "Create a 4–6 digit security PIN:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinInput = it },
                            label = { Text("Enter PIN (4-6 digits)") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirmPinInput,
                            onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) confirmPinInput = it },
                            label = { Text("Confirm PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            if (!isToggleEnabled) {
                                val updated = currentSettings.copy(appLockEnabled = false, pinHash = null, pinSalt = null)
                                repository.saveSettings(updated)
                                showAppLockDialog = false
                                snackbarHostState.showSnackbar("App Lock disabled")
                            } else {
                                if (pinInput.length in 4..6 && pinInput == confirmPinInput) {
                                    val salt = CryptoUtils.generateSalt()
                                    val hash = CryptoUtils.hashPin(pinInput, salt)
                                    val updated = currentSettings.copy(
                                        appLockEnabled = true,
                                        pinHash = hash,
                                        pinSalt = salt
                                    )
                                    repository.saveSettings(updated)
                                    showAppLockDialog = false
                                    snackbarHostState.showSnackbar("App Lock PIN activated")
                                } else {
                                    snackbarHostState.showSnackbar("PINs must match and be 4-6 digits")
                                }
                            }
                        }
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAppLockDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Encrypted Backup Dialog
    if (showBackupDialog) {
        var passphrase by remember { mutableStateOf("") }
        var encryptedResultText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Create Encrypted Backup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your data will be encrypted using AES-256-GCM before export. Remember your passphrase! It cannot be recovered.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Backup Passphrase (min 8 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (encryptedResultText != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Encrypted backup created successfully! Base64 package copied to clipboard.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (passphrase.length >= 8) {
                            coroutineScope.launch {
                                val json = repository.exportJson(userId)
                                val encryptedBytes = CryptoUtils.encryptBackup(json, passphrase)
                                val base64 = android.util.Base64.encodeToString(encryptedBytes, android.util.Base64.NO_WRAP)
                                encryptedResultText = base64

                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Wellness Backup", base64))
                                snackbarHostState.showSnackbar("Encrypted backup copied to clipboard")
                            }
                        }
                    }
                ) {
                    Text("Encrypt & Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) { Text("Close") }
            }
        )
    }

    // Google Drive Cloud Backup Dialog
    if (showDriveDialog) {
        var passphrase by remember { mutableStateOf("") }
        var driveToken by remember { mutableStateOf("") }
        var isWorking by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isWorking) showDriveDialog = false },
            title = { Text("Google Drive Cloud Sync", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Store or retrieve an AES-256-GCM encrypted snapshot directly linked with Google Drive (file: Wellness_Encrypted_Backup.pvault).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Master Passphrase (min 8 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = driveToken,
                        onValueChange = { driveToken = it },
                        label = { Text("Google OAuth Token (optional for local snapshot)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !isWorking && passphrase.length >= 8,
                        onClick = {
                            isWorking = true
                            coroutineScope.launch {
                                try {
                                    val token = driveToken.trim().ifEmpty { null }
                                    val result = repository.pushBackupToGoogleDrive(userId, passphrase, token, context)
                                    if (result.isSuccess) {
                                        showDriveDialog = false
                                        snackbarHostState.showSnackbar("Drive Sync: ${result.getOrNull() ?: "Backup uploaded"}")
                                    } else {
                                        snackbarHostState.showSnackbar("Drive Sync Failed: ${result.exceptionOrNull()?.message}")
                                    }
                                } finally {
                                    isWorking = false
                                }
                            }
                        }
                    ) {
                        Text("Push to Drive")
                    }
                    OutlinedButton(
                        enabled = !isWorking && passphrase.length >= 8,
                        onClick = {
                            isWorking = true
                            coroutineScope.launch {
                                try {
                                    val token = driveToken.trim().ifEmpty { null }
                                    val result = repository.restoreBackupFromGoogleDrive(userId, passphrase, token, context)
                                    if (result.isSuccess) {
                                        showDriveDialog = false
                                        snackbarHostState.showSnackbar("Restored wellness data from Drive!")
                                    } else {
                                        snackbarHostState.showSnackbar("Restore Failed: ${result.exceptionOrNull()?.message}")
                                    }
                                } finally {
                                    isWorking = false
                                }
                            }
                        }
                    ) {
                        Text("Restore")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isWorking,
                    onClick = { showDriveDialog = false }
                ) {
                    Text("Close")
                }
            }
        )
    }

    // Restore Backup Dialog
    if (showRestoreDialog) {
        var passphrase by remember { mutableStateOf("") }
        var base64Input by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showRestoreDialog = false },
            title = { Text("Restore Encrypted Backup", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste your .wrbak Base64 string and enter the backup passphrase:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = base64Input,
                        onValueChange = { base64Input = it },
                        label = { Text("Backup Payload") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text("Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        coroutineScope.launch {
                            try {
                                val bytes = android.util.Base64.decode(base64Input.trim(), android.util.Base64.NO_WRAP)
                                val decryptedJson = CryptoUtils.decryptBackup(bytes, passphrase)
                                val success = repository.restoreFromJson(userId, decryptedJson)
                                if (success) {
                                    showRestoreDialog = false
                                    snackbarHostState.showSnackbar("Backup restored successfully!")
                                } else {
                                    snackbarHostState.showSnackbar("This backup couldn't be verified or is incompatible.")
                                }
                            } catch (e: Exception) {
                                snackbarHostState.showSnackbar("Incorrect passphrase or corrupted backup.")
                            }
                        }
                    }
                ) {
                    Text("Decrypt & Restore")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Export Dialog (JSON / CSV)
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Export Your Data", fontWeight = FontWeight.Bold) },
            text = {
                Text("Export all your wellness records to clipboard as structured JSON or CSV:")
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val json = repository.exportJson(userId)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Wellness Export JSON", json))
                                showExportDialog = false
                                snackbarHostState.showSnackbar("JSON data copied to clipboard")
                            }
                        }
                    ) {
                        Text("Copy JSON")
                    }
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                val csv = repository.exportCsv(userId)
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Wellness Export CSV", csv))
                                showExportDialog = false
                                snackbarHostState.showSnackbar("CSV data copied to clipboard")
                            }
                        }
                    ) {
                        Text("Copy CSV")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) { Text("Close") }
            }
        )
    }

    // Delete confirmation dialog
    if (showDeleteConfirmDialog) {
        var typedWord by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = { Text("Delete All Local Data?", color = MaterialTheme.colorScheme.error) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This permanently deletes all wellness data on this device. This cannot be undone.")
                    Text("Type DELETE to confirm:", fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = typedWord,
                        onValueChange = { typedWord = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (typedWord == "DELETE") {
                            coroutineScope.launch {
                                repository.deleteAllData()
                                showDeleteConfirmDialog = false
                                snackbarHostState.showSnackbar("All local data erased.")
                                onSignOut()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    enabled = typedWord == "DELETE"
                ) {
                    Text("Erase Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showScoreExplainDialog) {
        ScoreExplanationDialog(onDismiss = { showScoreExplainDialog = false })
    }
}

@Composable
fun SettingsItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
