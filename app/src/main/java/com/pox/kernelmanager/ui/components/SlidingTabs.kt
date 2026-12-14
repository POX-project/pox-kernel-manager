package com.pox.kernelmanager.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.ui.theme.NavLabels
import com.pox.kernelmanager.ui.theme.ThemeSpec

/**
 * Icon and label side by side over one solid pill that travels to the chosen
 * tab. The pill never fades or appears; it only moves.
 */
@Composable
internal fun SlidingTabs(
    items: List<NavItem>,
    selected: Int,
    spec: ThemeSpec,
    content: Color,
    onSelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    BoxWithConstraints(
        (if (spec.navFloating) Modifier else Modifier.navigationBarsPadding())
            .height(spec.navHeight.dp)
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val gap = spec.navSpacing.dp
        val width = (maxWidth - gap * (items.size - 1)) / items.size
        val travel by animateDpAsState(
            (width + gap) * selected,
            if (spec.motion) spring(dampingRatio = 0.82f, stiffness = 120f) else snap(),
            label = "Tab pill"
        )
        Box(Modifier.offset(x = travel).size(width, 48.dp).background(scheme.primary, CircleShape))
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            items.forEachIndexed { index, item ->
                val active = index == selected
                val labelled = spec.navLabels == NavLabels.ALWAYS || (spec.navLabels == NavLabels.SELECTED && active)
                val source = remember { MutableInteractionSource() }
                val ink by animateColorAsState(
                    if (active) scheme.onPrimary else content,
                    if (spec.motion) tween(420) else snap(),
                    label = "Tab ink"
                )
                Row(
                    Modifier.size(width, 48.dp)
                        .springPress(source, 0.07f)
                        .selectable(selected = active, interactionSource = source, indication = null, role = Role.Tab) {
                            onSelect(index)
                        }
                        .then(if (labelled) Modifier else Modifier.semantics { contentDescription = item.title }),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.icon, contentDescription = null, tint = ink, modifier = Modifier.size(spec.navIconSize.dp))
                    if (labelled) {
                        Text(item.title, style = MaterialTheme.typography.labelSmall, color = ink,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
