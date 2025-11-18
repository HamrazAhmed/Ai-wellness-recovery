package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.User
import com.example.data.model.WellnessSettings
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.ExerciseDetailScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PushupDetailScreen
import com.example.ui.screens.SettingsRootScreen
import com.example.ui.screens.SleepDetailScreen
import com.example.ui.screens.TrackHubScreen
import com.example.ui.screens.WaterDetailScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.AIWellnessTheme
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AIWellnessTheme {
                WellnessMainApp(activity = this)
            }
        }
    }

    fun updateFlagSecure(hideInRecents: Boolean) {
        if (hideInRecents) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

sealed class Screen(val route: String, val title: String) {
    object Welcome : Screen("welcome", "Welcome")
    object Onboarding : Screen("onboarding", "Onboarding")
    object AppLock : Screen("app_lock", "Unlock")
    object Home : Screen("home", "Home")
    object Track : Screen("track", "Track")
    object Insights : Screen("insights", "Insights")
    object History : Screen("history", "History")
    object WaterDetail : Screen("water_detail", "Water")
    object SleepDetail : Screen("sleep_detail", "Sleep")
    object PushupDetail : Screen("pushup_detail", "Pushups")
    object ExerciseDetail : Screen("exercise_detail", "Exercise")
    object Settings : Screen("settings", "Settings")
}

@Composable
fun WellnessMainApp(activity: MainActivity) {
    val repository = remember { WellnessApp.instance.repository }
    val navController = rememberNavController()
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val user by repository.getUser().collectAsState(initial = null)
    val userId = user?.id ?: ""
    val settings by repository.getSettings(userId).collectAsState(initial = null)

    var isAppUnlocked by remember { mutableStateOf(false) }
    var isInitialized by remember { mutableStateOf(false) }

    // Update FLAG_SECURE according to user setting
    LaunchedEffect(settings?.hideInRecents) {
        activity.updateFlagSecure(settings?.hideInRecents ?: true)
    }

    // Determine initial routing
    LaunchedEffect(user, settings) {
        if (!isInitialized) {
            if (user == null) {
                navController.navigate(Screen.Welcome.route) {
                    popUpTo(0)
                }
            } else if (settings?.appLockEnabled == true && !isAppUnlocked && settings?.pinHash != null) {
                navController.navigate(Screen.AppLock.route) {
                    popUpTo(0)
                }
            } else {
                navController.navigate(Screen.Home.route) {
                    popUpTo(0)
                }
            }
            isInitialized = true
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isTopLevelDestination = currentRoute in listOf(
        Screen.Home.route,
        Screen.Track.route,
        Screen.Insights.route,
        Screen.History.route
    )

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        bottomBar = {
            AnimatedVisibility(
                visible = isTopLevelDestination,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                NavigationBar {
                    // Home
                    NavigationBarItem(
                        selected = currentRoute == Screen.Home.route,
                        onClick = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.Home.route) Icons.Filled.Home else Icons.Outlined.Home,
                                contentDescription = "Home"
                            )
                        },
                        label = { Text("Home") }
                    )

                    // Track
                    NavigationBarItem(
                        selected = currentRoute == Screen.Track.route,
                        onClick = {
                            navController.navigate(Screen.Track.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.Track.route) Icons.Filled.AddCircle else Icons.Outlined.AddCircleOutline,
                                contentDescription = "Track"
                            )
                        },
                        label = { Text("Track") }
                    )

                    // Insights
                    NavigationBarItem(
                        selected = currentRoute == Screen.Insights.route,
                        onClick = {
                            navController.navigate(Screen.Insights.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.Insights.route) Icons.Filled.Insights else Icons.Outlined.Insights,
                                contentDescription = "Insights"
                            )
                        },
                        label = { Text("Insights") }
                    )

                    // History
                    NavigationBarItem(
                        selected = currentRoute == Screen.History.route,
                        onClick = {
                            navController.navigate(Screen.History.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = if (currentRoute == Screen.History.route) Icons.Filled.History else Icons.Outlined.History,
                                contentDescription = "History"
                            )
                        },
                        label = { Text("History") }
                    )
                }
            }
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Welcome.route) {
                WelcomeScreen(
                    onContinueWithGoogle = {
                        coroutineScope.launch {
                            try {
                                val credentialManager = CredentialManager.create(context)
                                val googleIdOption = GetSignInWithGoogleOption.Builder("default-web-client-id")
                                    .build()
                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleIdOption)
                                    .build()

                                val result = credentialManager.getCredential(context, request)
                                val credential = result.credential
                                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data)

                                val createdUser = User(
                                    displayName = googleIdToken.displayName ?: "Explorer",
                                    email = googleIdToken.id,
                                    profileImageUrl = googleIdToken.profilePictureUri?.toString(),
                                    isLocalProfile = false
                                )
                                repository.saveUser(createdUser)
                                repository.saveSettings(WellnessSettings(userId = createdUser.id))
                                navController.navigate(Screen.Onboarding.route) {
                                    popUpTo(Screen.Welcome.route) { inclusive = true }
                                }
                            } catch (e: Exception) {
                                // If Google Identity fails (e.g. EMUI 12 without GMS or cancelled), fall back seamlessly to local profile
                                val localUser = repository.getOrCreateDefaultUser()
                                navController.navigate(Screen.Onboarding.route) {
                                    popUpTo(Screen.Welcome.route) { inclusive = true }
                                }
                            }
                        }
                    },
                    onContinueWithLocalProfile = {
                        coroutineScope.launch {
                            repository.getOrCreateDefaultUser()
                            navController.navigate(Screen.Onboarding.route) {
                                popUpTo(Screen.Welcome.route) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    initialName = user?.displayName ?: "Explorer",
                    onComplete = { name, ageRange, sleepH, waterL, exMin, pushGoal ->
                        coroutineScope.launch {
                            val activeUser = repository.getOrCreateDefaultUser()
                            val updatedUser = activeUser.copy(displayName = name, ageRange = ageRange)
                            repository.saveUser(updatedUser)

                            val updatedSettings = WellnessSettings(
                                userId = activeUser.id,
                                sleepGoalMin = sleepH * 60,
                                waterGoalMl = (waterL * 1000).toInt(),
                                exerciseGoalMin = exMin,
                                pushupGoal = pushGoal
                            )
                            repository.saveSettings(updatedSettings)

                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Onboarding.route) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(Screen.AppLock.route) {
                val correctHash = settings?.pinHash ?: ""
                val salt = settings?.pinSalt ?: ""
                AppLockScreen(
                    correctPinHash = correctHash,
                    saltBase64 = salt,
                    onUnlocked = {
                        isAppUnlocked = true
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.AppLock.route) { inclusive = true }
                        }
                    },
                    onForgotPinReset = {
                        coroutineScope.launch {
                            repository.deleteAllData()
                            navController.navigate(Screen.Welcome.route) {
                                popUpTo(0)
                            }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    repository = repository,
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToTrack = { navController.navigate(Screen.Track.route) },
                    onNavigateToInsights = { navController.navigate(Screen.Insights.route) },
                    onNavigateToSleepDetail = { navController.navigate(Screen.SleepDetail.route) },
                    onNavigateToWaterDetail = { navController.navigate(Screen.WaterDetail.route) },
                    onNavigateToExerciseDetail = { navController.navigate(Screen.ExerciseDetail.route) },
                    onNavigateToPushupDetail = { navController.navigate(Screen.PushupDetail.route) }
                )
            }

            composable(Screen.Track.route) {
                TrackHubScreen(
                    repository = repository,
                    onNavigateToSleep = { navController.navigate(Screen.SleepDetail.route) },
                    onNavigateToWater = { navController.navigate(Screen.WaterDetail.route) },
                    onNavigateToExercise = { navController.navigate(Screen.ExerciseDetail.route) },
                    onNavigateToPushups = { navController.navigate(Screen.PushupDetail.route) }
                )
            }

            composable(Screen.Insights.route) {
                InsightsScreen(repository = repository)
            }

            composable(Screen.History.route) {
                HistoryScreen(repository = repository)
            }

            composable(Screen.WaterDetail.route) {
                WaterDetailScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.SleepDetail.route) {
                SleepDetailScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.PushupDetail.route) {
                PushupDetailScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.ExerciseDetail.route) {
                ExerciseDetailScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Settings.route) {
                SettingsRootScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onSignOut = {
                        coroutineScope.launch {
                            repository.deleteAllData()
                            navController.navigate(Screen.Welcome.route) {
                                popUpTo(0)
                            }
                        }
                    }
                )
            }
        }
    }
}
