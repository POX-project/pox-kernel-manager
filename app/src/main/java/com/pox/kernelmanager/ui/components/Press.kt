package com.pox.kernelmanager.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import com.pox.kernelmanager.ui.theme.LocalThemeSpec
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Sinks like a weighted key: quick to start, long to arrive. */
private val Sink = tween<Float>(280, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))

/** Comes back with mass and barely overshoots. */
private val Settle = spring<Float>(dampingRatio = 0.78f, stiffness = 110f)

/**
 * The only press feedback in the app: the control itself moves. Nothing is
 * painted over it. A quick tap still travels most of the way down before it
 * returns, and a pointer resting on the control lifts it slightly.
 */
private suspend fun Animatable<Float, *>.follow(source: InteractionSource, depth: Float, onFrame: () -> Unit = {}) {
    var hovered = false
    source.interactions.collectLatest { event ->
        val rest = { if (hovered) 1f + depth * 0.25f else 1f }
        when (event) {
            is HoverInteraction.Enter -> { hovered = true; animateTo(rest(), Settle) { onFrame() } }
            is HoverInteraction.Exit -> { hovered = false; animateTo(rest(), Settle) { onFrame() } }
            is PressInteraction.Press -> animateTo(1f - depth, Sink) { onFrame() }
            is PressInteraction.Release, is PressInteraction.Cancel -> {
                if (value > 1f - depth * 0.6f) animateTo(1f - depth * 0.7f, tween(140)) { onFrame() }
                animateTo(rest(), Settle) { onFrame() }
            }
        }
    }
}

@Composable
fun Modifier.springPress(source: InteractionSource, depth: Float = 0.05f): Modifier {
    if (!LocalThemeSpec.current.motion) return this
    val scale = remember { Animatable(1f) }
    LaunchedEffect(source, depth) { scale.follow(source, depth) }
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** The same motion for every plain clickable, in place of the highlight box. */
class PressIndication(private val depth: Float = 0.03f) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource, depth)

    override fun equals(other: Any?) = other is PressIndication && other.depth == depth

    override fun hashCode() = depth.hashCode()

    private class Node(private val source: InteractionSource, private val depth: Float) :
        Modifier.Node(), DrawModifierNode {
        private val amount = Animatable(1f)

        override fun onAttach() {
            coroutineScope.launch { amount.follow(source, depth) { invalidateDraw() } }
        }

        override fun ContentDrawScope.draw() {
            scale(amount.value) { this@draw.drawContent() }
        }
    }
}
