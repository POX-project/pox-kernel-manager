package com.pox.kernelmanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonColors
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.ui.theme.LocalThemeSpec
import com.pox.kernelmanager.ui.theme.PaletteKind

/** A solid pill in a sunken track, without outlines, where the theme asks for it. */
@Composable
private fun sunken(): Boolean = LocalThemeSpec.current.palette == PaletteKind.SUZUKU

@Composable
fun Modifier.segmentTrack(): Modifier =
    if (sunken()) background(MaterialTheme.colorScheme.surfaceDim, RoundedCornerShape(14.dp)).padding(4.dp) else this

@Composable
fun segmentShape(index: Int, count: Int): Shape =
    if (sunken()) RoundedCornerShape(10.dp) else SegmentedButtonDefaults.itemShape(index, count)

@Composable
fun segmentColors(): SegmentedButtonColors {
    if (!sunken()) return SegmentedButtonDefaults.colors()
    val scheme = MaterialTheme.colorScheme
    return SegmentedButtonDefaults.colors(
        activeContainerColor = scheme.primary, activeContentColor = scheme.onPrimary,
        activeBorderColor = Color.Transparent, inactiveContainerColor = Color.Transparent,
        inactiveContentColor = scheme.onSurfaceVariant, inactiveBorderColor = Color.Transparent
    )
}
