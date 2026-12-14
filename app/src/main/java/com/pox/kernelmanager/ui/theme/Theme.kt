package com.pox.kernelmanager.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/** Shapes for every component size, derived from the card corner setting. */
fun themeShapes(corner: Float, kind: CardShape = CardShape.ROUND): Shapes = Shapes(
    extraSmall = cornerShape(kind, (corner * 0.3f).dp) as CornerBasedShape,
    small = cornerShape(kind, (corner * 0.5f).dp) as CornerBasedShape,
    medium = cornerShape(kind, (corner * 0.7f).dp) as CornerBasedShape,
    large = cornerShape(kind, corner.dp) as CornerBasedShape,
    extraLarge = cornerShape(kind, (corner * 1.25f).dp) as CornerBasedShape
)

@Composable
fun isDarkTheme(): Boolean = when (ThemeManager.mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
}

/** Meters and bars: the accent, or the live colour of a theme whose accent is neutral. */
@Composable
fun liveColor(): Color =
    if (LocalThemeSpec.current.palette == PaletteKind.SUZUKU) MaterialTheme.colorScheme.tertiary
    else MaterialTheme.colorScheme.primary

@Composable
fun PoxTheme(content: @Composable () -> Unit) {
    val spec = ThemeManager.spec
    val dark = isDarkTheme()
    val context = LocalContext.current
    val colors = if (spec.systemColors && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
        remember(spec, dark) { Palette.scheme(spec, dark) }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insets = WindowCompat.getInsetsController(window, view)
            insets.isAppearanceLightStatusBars = !dark
            insets.isAppearanceLightNavigationBars = !dark
        }
    }

    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density * spec.scale.factor, density.fontScale),
        LocalThemeSpec provides spec
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = remember(spec) { poxTypography(spec) },
            shapes = remember(spec.corner, spec.cardShape) { themeShapes(spec.corner, spec.cardShape) }
        ) {
            AppBackgroundContainer(content = content)
        }
    }
}
