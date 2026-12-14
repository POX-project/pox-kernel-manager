package com.pox.kernelmanager.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
import com.kyant.backdrop.Backdrop
import com.pox.kernelmanager.ui.liquid.InteractiveHighlight
import com.pox.kernelmanager.ui.liquid.glassPane
import com.pox.kernelmanager.ui.liquid.GlassImage
import com.pox.kernelmanager.ui.liquid.LocalGlassImage
import com.pox.kernelmanager.ui.theme.SurfaceStyle
import com.pox.kernelmanager.ui.liquid.LocalWallpaper
import com.kyant.backdrop.effects.blur
import androidx.compose.ui.draw.clip
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.drawBackdrop
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.border
import androidx.compose.ui.unit.sp
import com.pox.kernelmanager.ui.theme.LocalThemeSpec

/** A shortcut shown as its own circle beside the title. */
class HeaderAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

@Composable
fun PoxTopAppBar(
    title: String,
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    start: HeaderAction? = null,
    end: HeaderAction? = null
) {
    val spec = LocalThemeSpec.current
    val scheme = MaterialTheme.colorScheme
    val picture = LocalGlassImage.current
    val wallpaper = LocalWallpaper.current.takeIf { picture == null && spec.surface == SurfaceStyle.LIQUID }
    val fill = if (spec.topBarFilled) scheme.surfaceContainerHigh
        else scheme.surfaceContainer.copy(alpha = if (spec.surface == SurfaceStyle.LIQUID) 0.5f else 0.94f)
    // The page scrolls underneath and fades out, instead of being cut off.
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to scheme.background.copy(alpha = 0.95f),
                    0.6f to scheme.background.copy(alpha = 0.7f),
                    1f to scheme.background.copy(alpha = 0f)
                )
            )
            .statusBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp)
    ) {
        val height = (spec.topBarHeight - 8f).coerceIn(48f, 64f).dp
        // One circle at most on each side: back (or refresh) leads, the other action trails.
        val refreshLeads = onBack == null && start == null && onRefresh != null
        val sides = onBack != null || onRefresh != null || onShare != null || start != null || end != null
        val refresh: @Composable () -> Unit = {
            HeaderCircle(height, wallpaper, picture, fill, enabled = !isRefreshing, onClick = { onRefresh?.invoke() }) { taps ->
                val turn by animateFloatAsState(taps * 360f, spring(0.55f, 90f), label = "Refresh spin")
                if (isRefreshing) {
                    CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.5.dp)
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = scheme.onSurface,
                        modifier = Modifier.graphicsLayer { rotationZ = turn })
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            // Both slots are kept whenever either is used, so the title stays dead centre.
            if (sides) Box(Modifier.size(height)) {
                if (onBack != null) {
                    HeaderCircle(height, wallpaper, picture, fill, onClick = onBack) { taps ->
                        val nudge by animateFloatAsState(if (taps % 2 == 1) -6f else 0f, spring(0.3f, 500f), label = "Back nudge")
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate back",
                            modifier = Modifier.graphicsLayer { translationX = nudge.dp.toPx() })
                    }
                } else if (start != null) {
                    ShortcutCircle(start, height, wallpaper, picture, fill)
                } else if (refreshLeads) {
                    refresh()
                }
            }
            Box(
                Modifier.weight(1f).height(height).headerSurface(wallpaper, picture, fill).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Long titles step down rather than lose their end.
                val size = if (sides && title.length > 12) spec.titleSize * 0.72f else spec.titleSize
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = size.sp, lineHeight = (size * 1.25f).sp),
                        color = if (spec.titleAccent) scheme.primary else scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (spec.showFlag) {
                        Text(text = " 🇵🇸", style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
            if (sides) Box(Modifier.size(height)) {
                if (onShare != null) {
                    HeaderCircle(height, wallpaper, picture, fill, onClick = onShare) { taps ->
                        val pop = remember { Animatable(1f) }
                        LaunchedEffect(taps) {
                            if (taps > 0) {
                                pop.animateTo(1.35f, tween(100))
                                pop.animateTo(1f, spring(0.3f, 400f))
                            }
                        }
                        Icon(Icons.Default.Share, contentDescription = "Share to Telegram",
                            modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value })
                    }
                } else if (onRefresh != null && !refreshLeads) {
                    refresh()
                } else if (end != null) {
                    ShortcutCircle(end, height, wallpaper, picture, fill)
                }
            }
        }
    }
}

@Composable
private fun ShortcutCircle(action: HeaderAction, size: Dp, wallpaper: Backdrop?, picture: GlassImage?, fill: Color) {
    HeaderCircle(size, wallpaper, picture, fill, onClick = action.onClick) { taps ->
        val tilt = remember { Animatable(0f) }
        LaunchedEffect(taps) {
            if (taps > 0) {
                tilt.animateTo(18f, tween(80))
                tilt.animateTo(0f, spring(0.25f, 600f))
            }
        }
        Icon(action.icon, contentDescription = action.label, modifier = Modifier.graphicsLayer { rotationZ = tilt.value })
    }
}

/** The look shared by the title box and the circles beside it. */
@Composable
private fun Modifier.headerSurface(wallpaper: Backdrop?, picture: GlassImage?, fill: Color): Modifier {
    val spec = LocalThemeSpec.current
    val scheme = MaterialTheme.colorScheme
    return when {
        picture != null -> glassPane(picture, CircleShape, fill)
        wallpaper != null -> drawBackdrop(
            backdrop = wallpaper,
            shape = { CircleShape },
            effects = {
                if (spec.glassBlur > 0f) blur(spec.glassBlur.dp.toPx())
                lens(16.dp.toPx(), 32.dp.toPx())
            },
            highlight = { Highlight.Default },
            shadow = null,
            onDrawSurface = { drawRect(fill) }
        )
        else -> clip(CircleShape)
            .background(fill)
            .border(1.dp, scheme.outlineVariant.copy(alpha = 0.7f), CircleShape)
    }
}

/** A header action as its own circle: squashes, bounces and lights up under the finger. */
@Composable
private fun HeaderCircle(
    size: Dp,
    wallpaper: Backdrop?,
    picture: GlassImage?,
    fill: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable (taps: Int) -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    val glow = remember(scope) { InteractiveHighlight(scope) }
    val haptics = LocalHapticFeedback.current
    val spec = LocalThemeSpec.current
    var taps by remember { mutableIntStateOf(0) }
    Box(
        Modifier
            .size(size)
            .springPress(source, 0.16f)
            .headerSurface(wallpaper, picture, fill)
            .clip(CircleShape)
            .then(glow.modifier)
            .hoverable(source)
            .clickable(interactionSource = source, indication = ripple(color = MaterialTheme.colorScheme.primary),
                enabled = enabled, role = Role.Button) {
                taps++
                if (spec.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
            .then(glow.gestureModifier),
        contentAlignment = Alignment.Center
    ) { content(taps) }
}
