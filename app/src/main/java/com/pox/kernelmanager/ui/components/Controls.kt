package com.pox.kernelmanager.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.ui.liquid.LiquidSlider
import com.pox.kernelmanager.ui.liquid.LiquidToggle
import com.pox.kernelmanager.ui.liquid.LocalWallpaper
import com.pox.kernelmanager.ui.theme.ControlStyle
import kotlin.math.roundToInt
import com.pox.kernelmanager.ui.theme.LocalThemeSpec

/** The app's only switch, drawn the way the theme asks. */
@Composable
fun PoxSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val style = LocalThemeSpec.current.controls
    val scheme = MaterialTheme.colorScheme
    val wallpaper = LocalWallpaper.current.takeIf { style == ControlStyle.LIQUID }
    if (wallpaper != null) {
        LiquidToggle(
            selected = { checked },
            onSelect = { onCheckedChange?.invoke(it) },
            backdrop = wallpaper,
            modifier = modifier.alpha(if (enabled) 1f else 0.4f)
                .then(if (onCheckedChange != null) Modifier.minimumInteractiveComponentSize() else Modifier),
            interactive = enabled && onCheckedChange != null
        )
        return
    }
    if (style == ControlStyle.MATERIAL) {
        Switch(
            checked, onCheckedChange, modifier, enabled = enabled,
            thumbContent = if (checked) {
                { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(SwitchDefaults.IconSize)) }
            } else null
        )
        return
    }

    // width, height, thumb width, thumb height, gap
    val size = when (style) {
        ControlStyle.LIQUID -> listOf(62.dp, 30.dp, 36.dp, 26.dp, 2.dp)
        ControlStyle.HYPEROS -> listOf(52.dp, 30.dp, 22.dp, 22.dp, 4.dp)
        else -> listOf(54.dp, 30.dp, 22.dp, 22.dp, 4.dp)
    }
    val (width, height, thumbWidth, thumbHeight, gap) = size
    val off = scheme.surfaceContainerHighest
    val track by animateColorAsState(
        when {
            !checked -> if (style == ControlStyle.LIQUID) scheme.onSurface.copy(alpha = 0.22f) else off
            else -> scheme.primary
        },
        label = "track"
    )
    val thumb = when {
        style == ControlStyle.POX -> if (checked) scheme.onPrimary else scheme.onSurfaceVariant
        else -> Color.White
    }
    val x by animateDpAsState(if (checked) width - thumbWidth - gap else gap, label = "thumb")
    val toggle = if (onCheckedChange != null) {
        Modifier.minimumInteractiveComponentSize().clip(CircleShape)
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    } else Modifier
    Box(modifier.then(toggle).alpha(if (enabled) 1f else 0.4f)) {
        Box(Modifier.size(width, height).clip(CircleShape).background(track)) {
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = x).size(thumbWidth, thumbHeight)
                    .shadow(if (style == ControlStyle.LIQUID) 3.dp else 1.dp, CircleShape)
                    .background(thumb, CircleShape)
            )
        }
    }
}

/** The app's only slider. Every style keeps Material's dragging and accessibility. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoxSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors = SliderDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val style = LocalThemeSpec.current.controls
    if (style == ControlStyle.MATERIAL) {
        Slider(
            value = value, onValueChange = onValueChange, modifier = modifier, enabled = enabled,
            valueRange = valueRange, steps = steps, onValueChangeFinished = onValueChangeFinished,
            colors = colors, interactionSource = interactionSource
        )
        return
    }
    val scheme = MaterialTheme.colorScheme
    val wallpaper = LocalWallpaper.current.takeIf { style == ControlStyle.LIQUID }
    if (wallpaper != null && enabled) {
        val step = if (steps > 0) (valueRange.endInclusive - valueRange.start) / (steps + 1) else 0f
        LiquidSlider(
            value = { value.coerceIn(valueRange) },
            onValueChange = {
                onValueChange(
                    if (step > 0f) valueRange.start + ((it - valueRange.start) / step).roundToInt() * step else it
                )
            },
            valueRange = valueRange,
            visibilityThreshold = 0.001f,
            backdrop = wallpaper,
            // The thumb is taller than the track; leave it a full touch target.
            modifier = modifier.padding(vertical = 12.dp),
            onValueChangeFinished = onValueChangeFinished
        )
        return
    }
    val span = valueRange.endInclusive - valueRange.start
    val fraction = if (span > 0f) ((value - valueRange.start) / span).coerceIn(0f, 1f) else 0f
    val height = when (style) {
        ControlStyle.HYPEROS -> 28.dp
        ControlStyle.LIQUID -> 6.dp
        else -> 10.dp
    }
    // Custom thumbs and tracks are only offered on the state form of the slider.
    val state = remember(steps, valueRange) { SliderState(value, steps, valueRange) }
    state.value = value
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier.alpha(if (enabled) 1f else 0.4f),
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interactionSource,
        thumb = {
            when (style) {
                // HyperOS: a dot riding inside the thick bar.
                ControlStyle.HYPEROS -> Box(Modifier.size(28.dp).padding(5.dp).background(Color.White, CircleShape))
                ControlStyle.LIQUID -> Box(
                    Modifier.size(38.dp, 24.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape)
                )
                else -> Box(
                    Modifier.size(22.dp).background(scheme.primary, CircleShape).padding(5.dp)
                        .background(scheme.onPrimary, CircleShape)
                )
            }
        },
        track = {
            Box(Modifier.fillMaxWidth().height(height).clip(CircleShape).background(scheme.surfaceContainerHighest)) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(scheme.primary))
            }
        }
    )
}
