package com.pox.kernelmanager.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.ui.motion.pressScale

data class ThemeVisualTokens(
    val cardShape: Shape,
    val cardBackground: Color,
    val cardBorder: BorderStroke?,
    val pillShape: Shape,
    val topBarBackground: Color,
    val navBarBackground: Color,
    val heroGradient: Brush,
    val accentBrush: Brush,
    val badgeBackground: Color,
    val isGlass: Boolean,
    val themeAccent: Color
)

/**
 * Website rules: flat fills, one hairline border, pill geometry, no elevation.
 * The site's cards are essentially invisible until hover, so in-app surfaces
 * stay close to the field colour and rely on the 1dp outline for separation.
 */
@Composable
internal fun poxTokens(colorScheme: ColorScheme) = ThemeVisualTokens(
    cardShape = RoundedCornerShape(20.dp),
    cardBackground = colorScheme.surfaceContainer,
    cardBorder = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
    pillShape = RoundedCornerShape(999.dp),
    topBarBackground = colorScheme.background,
    navBarBackground = colorScheme.background,
    heroGradient = Brush.verticalGradient(
        listOf(colorScheme.background, colorScheme.surfaceContainerLow)
    ),
    accentBrush = Brush.horizontalGradient(
        listOf(colorScheme.primary, colorScheme.secondary)
    ),
    badgeBackground = colorScheme.secondaryContainer,
    isGlass = false,
    themeAccent = colorScheme.primary
)

val material3Tokens: ThemeVisualTokens
    @Composable
    get() = LocalThemeTokens.current

// Backward-compatibility aliases from the previous multi-theme era.
val material3ExpressiveTokens: ThemeVisualTokens @Composable get() = material3Tokens
val appleLiquidGlassTokens: ThemeVisualTokens @Composable get() = material3Tokens
val miuiTokens: ThemeVisualTokens @Composable get() = material3Tokens
val hyperosTokens: ThemeVisualTokens @Composable get() = material3Tokens

val LocalThemeTokens = staticCompositionLocalOf {
    ThemeVisualTokens(
        cardShape = RoundedCornerShape(20.dp),
        cardBackground = Color(0xFF0A0978),
        cardBorder = BorderStroke(1.dp, Color(0xFF2A2A85)),
        pillShape = RoundedCornerShape(999.dp),
        topBarBackground = PoxNavy,
        navBarBackground = PoxNavy,
        heroGradient = Brush.verticalGradient(listOf(PoxNavy, Color(0xFF0A0978))),
        accentBrush = Brush.horizontalGradient(listOf(PoxMint, PoxCoral)),
        badgeBackground = Color(0xFF221F86),
        isGlass = false,
        themeAccent = PoxMint
    )
}

@Composable
fun PoxCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(20.dp),
    border: BorderStroke? = null,
    containerColor: Color? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isWallpaper = ThemeManager.backgroundModeState != BackgroundMode.PURE_SURFACE
    val defaultColor = if (isWallpaper) {
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val defaultBorder = border ?: BorderStroke(
        1.dp,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isWallpaper) 0.55f else 0.40f)
    )

    val effectiveColor = containerColor ?: defaultColor

    if (onClick != null) {
        val source = interactionSource ?: remember { MutableInteractionSource() }
        Card(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            border = defaultBorder,
            colors = CardDefaults.cardColors(containerColor = effectiveColor),
            interactionSource = source,
            modifier = modifier.pressScale(source, enabled = enabled),
            content = content
        )
    } else {
        Card(
            shape = shape,
            border = defaultBorder,
            colors = CardDefaults.cardColors(containerColor = effectiveColor),
            modifier = modifier,
            content = content
        )
    }
}
