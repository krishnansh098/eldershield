package com.eldershield.ai.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Read in any composable to know whether Elder Mode is active. */
val LocalElderMode = compositionLocalOf { true }

/** Typography scale applied on top of the base scale when Elder Mode is on. */
private const val ELDER_MODE_SCALE = 1.18f

private val LightColors = lightColorScheme(
    primary = GuardianTeal,
    onPrimary = NeutralSurface,
    primaryContainer = GuardianTealLight,
    onPrimaryContainer = GuardianTealDark,
    secondary = WarmAmber,
    onSecondary = NeutralOnSurface,
    secondaryContainer = WarmAmberLight,
    onSecondaryContainer = WarmAmberDark,
    error = DangerRed,
    onError = NeutralSurface,
    errorContainer = DangerRedLight,
    onErrorContainer = DangerRedDark,
    background = NeutralBackground,
    onBackground = NeutralOnSurface,
    surface = NeutralSurface,
    onSurface = NeutralOnSurface,
    surfaceVariant = GuardianTealLight,
    onSurfaceVariant = NeutralOnSurfaceMuted,
)

private val DarkColors = darkColorScheme(
    primary = GuardianTealLight,
    onPrimary = GuardianTealDark,
    primaryContainer = GuardianTealDark,
    onPrimaryContainer = GuardianTealLight,
    secondary = WarmAmberLight,
    onSecondary = WarmAmberDark,
    secondaryContainer = WarmAmberDark,
    onSecondaryContainer = WarmAmberLight,
    error = DangerRedLight,
    onError = DangerRedDark,
    errorContainer = DangerRedDark,
    onErrorContainer = DangerRedLight,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkOnSurfaceMuted,
)

@Composable
fun EldershieldTheme(
    elderMode: Boolean = true,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val typography = if (elderMode) {
        EldershieldTypography.scaledBy(ELDER_MODE_SCALE)
    } else {
        EldershieldTypography
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalElderMode provides elderMode) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            content = content,
        )
    }
}
