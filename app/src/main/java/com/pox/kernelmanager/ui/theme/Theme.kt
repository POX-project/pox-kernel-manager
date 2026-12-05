package com.pox.kernelmanager.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun PoxTheme(
    content: @Composable () -> Unit
) {
    val themeMode = ThemeManager.themeModeState
    val isSystemDark = isSystemInDarkTheme()

    val context = LocalContext.current
    // Material You dynamic colour is retained as an opt-in escape hatch, but the
    // POX palette is the default so the app keeps the site's fixed identity.
    val dynamicColor = ThemeManager.dynamicColorState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val colorScheme: ColorScheme = when {
        dynamicColor && isSystemDark -> dynamicDarkColorScheme(context)
        dynamicColor && !isSystemDark -> dynamicLightColorScheme(context)
        else -> poxSchemeFor(themeMode, isSystemDark)
    }

    val isLightField = colorScheme.background.luminance() > 0.5f
    val view = LocalView.current
    if (!view.isInEditMode) {
        val barColor = colorScheme.background
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.statusBarColor = barColor.toArgb()
            window.navigationBarColor = barColor.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = isLightField
            insetsController.isAppearanceLightNavigationBars = isLightField
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalThemeTokens provides poxTokens(colorScheme)
        ) {
            AppBackgroundContainer(content = content)
        }
    }
}

/** Perceptual luminance, used only to flip the system bar icon contrast. */
private fun androidx.compose.ui.graphics.Color.luminance(): Float =
    (0.2126f * red + 0.7152f * green + 0.0722f * blue)
