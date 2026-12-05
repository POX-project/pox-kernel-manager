package com.pox.kernelmanager.ui.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Shared motion vocabulary. Every animated surface in the app pulls its timing
 * from here so the whole UI breathes at one tempo instead of each screen
 * inventing its own curve.
 */
object PoxMotion {
    const val ENTER_MILLIS = 320
    const val ENTER_STAGGER_MILLIS = 42
    const val TAP_SCALE = 0.972f
    const val PAGE_MILLIS = 260

    val enterEasing = FastOutSlowInEasing

    val tapSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val settleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )
}

/**
 * Press feedback for anything tappable: a short scale-down while the finger is
 * held, released on a light spring so it feels physical without wobbling.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
    scale: Float = PoxMotion.TAP_SCALE
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val factor by animateFloatAsState(
        targetValue = if (pressed && enabled) scale else 1f,
        animationSpec = PoxMotion.tapSpring,
        label = "pressScale"
    )
    return graphicsLayer {
        scaleX = factor
        scaleY = factor
    }
}

/**
 * Staggered entrance for list and section content. [index] drives the delay so
 * a screen assembles top-down instead of popping in all at once.
 */
@Composable
fun Modifier.poxEnter(
    index: Int = 0,
    fromY: Dp = 14.dp,
    staggerMillis: Int = PoxMotion.ENTER_STAGGER_MILLIS
): Modifier {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(index) {
        delay(index.toLong() * staggerMillis)
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(PoxMotion.ENTER_MILLIS, easing = PoxMotion.enterEasing),
        label = "enterAlpha"
    )
    val offset by animateFloatAsState(
        targetValue = if (visible) 0f else fromY.value,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "enterOffset"
    )
    return graphicsLayer {
        this.alpha = alpha
        translationY = offset.dp.toPx()
    }
}

/**
 * A 2dp rule that grows to its value instead of jumping. The site uses a hairline
 * rather than a rounded bar, so this keeps the geometry and animates the length.
 */
@Composable
fun AnimatedMeter(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    fillColor: Color = MaterialTheme.colorScheme.primary,
    height: Dp = 2.dp,
    shape: Shape = androidx.compose.foundation.shape.RoundedCornerShape(height / 2)
) {
    val clamped = progress.coerceIn(0f, 1f)
    val fraction by animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(560, easing = PoxMotion.enterEasing),
        label = "meterFill"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .then(Modifier.background(trackColor, shape))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(height)
                .background(fillColor, shape)
        )
    }
}

/**
 * Value swap that slides in the direction of travel (up for a rising number,
 * down for a falling one) instead of a hard text replacement.
 */
@Composable
fun AnimatedValue(
    value: String,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            val rising = targetState.compareNumeric(initialState) >= 0
            (
                slideInVertically(tween(PoxMotion.ENTER_MILLIS, easing = PoxMotion.enterEasing)) { h ->
                    if (rising) h / 3 else -h / 3
                } + fadeIn(tween(180))
            ).togetherWith(
                slideOutVertically(tween(160)) { h ->
                    if (rising) -h / 3 else h / 3
                } + fadeOut(tween(120))
            ).using(SizeTransform(clip = false))
        },
        label = "valueSwap",
        modifier = modifier
    ) { state -> content(state) }
}

/**
 * Text that arrives one character at a time, top-down with the rest of the
 * screen. The full string is laid out invisibly underneath so the block never
 * reflows while the caret is still travelling.
 */
@Composable
fun TypewriterText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    charMillis: Int = 12,
    startDelayMillis: Int = 0,
    showCaret: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    caret: String = "▌"
) {
    if (text.isEmpty()) return

    val duration = (text.length * charMillis).coerceIn(110, 900)
    val progress = remember(text) { Animatable(0f) }

    LaunchedEffect(text) {
        progress.snapTo(0f)
        if (startDelayMillis > 0) delay(startDelayMillis.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = LinearEasing)
        )
    }

    val visible = (text.length * progress.value).toInt().coerceIn(0, text.length)
    val typing = visible < text.length
    val shown = text.take(visible) + if (showCaret && typing) caret else ""

    Box(modifier) {
        Text(
            text = if (showCaret) text + caret else text,
            style = style,
            color = if (color == Color.Unspecified) Color.Unspecified else color.copy(alpha = 0f),
            maxLines = maxLines
        )
        Text(
            text = shown,
            style = style,
            color = color,
            maxLines = maxLines
        )
    }
}

private fun String.compareNumeric(other: String): Int {
    val a = leadingNumber()
    val b = other.leadingNumber()
    return when {
        a != null && b != null -> a.compareTo(b)
        else -> compareTo(other)
    }
}

private fun String.leadingNumber(): Double? =
    Regex("""-?\d+(?:\.\d+)?""").find(this)?.value?.toDoubleOrNull()
