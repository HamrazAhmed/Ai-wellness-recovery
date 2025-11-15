package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Immutable
data class WellnessColors(
    val sleep: Color,
    val recovery: Color,
    val water: Color,
    val exercise: Color,
    val pushups: Color,
    val scoreGradientStart: Color,
    val scoreGradientEnd: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color
)

private val LightWellnessColors = WellnessColors(
    sleep = MetricColors.sleepLight,
    recovery = MetricColors.recoveryLight,
    water = MetricColors.waterLight,
    exercise = MetricColors.exerciseLight,
    pushups = MetricColors.pushupsLight,
    scoreGradientStart = MetricColors.scoreGradientStart,
    scoreGradientEnd = MetricColors.scoreGradientEnd,
    success = SuccessGreenLight,
    successContainer = SuccessGreenLight.copy(alpha = 0.12f),
    warning = WarningAmberLight,
    warningContainer = WarningAmberLight.copy(alpha = 0.12f)
)

private val DarkWellnessColors = WellnessColors(
    sleep = MetricColors.sleepDark,
    recovery = MetricColors.recoveryDark,
    water = MetricColors.waterDark,
    exercise = MetricColors.exerciseDark,
    pushups = MetricColors.pushupsDark,
    scoreGradientStart = MetricColors.scoreGradientStartDark,
    scoreGradientEnd = MetricColors.scoreGradientEndDark,
    success = SuccessGreenDark,
    successContainer = SuccessGreenDark.copy(alpha = 0.16f),
    warning = WarningAmberDark,
    warningContainer = WarningAmberDark.copy(alpha = 0.16f)
)

val LocalWellnessColors = staticCompositionLocalOf { LightWellnessColors }

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryTealDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    background = BackgroundDark,
    onBackground = OnSurfaceDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    outline = OutlineDark,
    error = ErrorDark
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryTeal,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    background = BackgroundLight,
    onBackground = OnSurfaceLight,
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceVariantLight,
    outline = OutlineLight,
    error = ErrorLight
)

@Composable
fun AIWellnessTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep false by default per PRD/UI/UX spec for brand consistency
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val wellnessColors = if (darkTheme) DarkWellnessColors else LightWellnessColors

    CompositionLocalProvider(LocalWellnessColors provides wellnessColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
