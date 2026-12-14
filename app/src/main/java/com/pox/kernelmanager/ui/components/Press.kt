package com.pox.kernelmanager.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.flow.collectLatest

/**
 * Squash under the finger and bounce back. A quick tap still plays the whole
 * dip before springing, and a mouse pointer resting on it lifts it slightly.
 */
@Composable
fun Modifier.springPress(source: InteractionSource, depth: Float = 0.1f): Modifier {
    val scale = remember { Animatable(1f) }
    val hovered by source.collectIsHoveredAsState()
    LaunchedEffect(source, hovered) {
        val rest = if (hovered) 1f + depth * 0.4f else 1f
        val bounce = spring<Float>(dampingRatio = 0.32f, stiffness = Spring.StiffnessMediumLow)
        scale.animateTo(rest, bounce)
        source.interactions.collectLatest { event ->
            when (event) {
                is PressInteraction.Press -> scale.animateTo(1f - depth, tween(90))
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    if (scale.value > 1f - depth * 0.7f) scale.animateTo(1f - depth, tween(70))
                    scale.animateTo(rest, bounce)
                }
            }
        }
    }
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}
