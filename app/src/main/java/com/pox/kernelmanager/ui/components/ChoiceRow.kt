package com.pox.kernelmanager.ui.components

import com.pox.kernelmanager.ui.theme.cornerShape
import com.pox.kernelmanager.ui.theme.LocalThemeSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Single-choice options that wrap onto new lines instead of squeezing their labels. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoiceRow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
fun Choice(
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    label: @Composable () -> Unit
) {
    val spec = LocalThemeSpec.current
    val source = remember { MutableInteractionSource() }
    FilterChip(
        selected = selected, onClick = onClick, enabled = enabled, label = label,
        modifier = Modifier.springPress(source), interactionSource = source,
        shape = cornerShape(spec.cardShape, spec.chipCorner.dp)
    )
}
