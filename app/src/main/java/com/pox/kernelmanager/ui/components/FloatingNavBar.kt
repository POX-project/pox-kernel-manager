package com.pox.kernelmanager.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.material3.ripple
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.pox.kernelmanager.ui.liquid.LiquidBottomTab
import com.pox.kernelmanager.ui.liquid.LiquidBottomTabs
import com.pox.kernelmanager.ui.theme.LocalThemeSpec
import com.pox.kernelmanager.ui.theme.NavIndicator
import com.pox.kernelmanager.ui.theme.NavLabels
import com.pox.kernelmanager.ui.theme.NavShape

data class NavItem(val title: String, val icon: ImageVector)

/** The app's navigation bar: floating above the content or docked, as the theme says. */
@Composable
fun FloatingNavBar(
    items: List<NavItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    /** What the bar sits on top of, for liquid glass to look through. */
    behind: Backdrop? = null
) {
    val spec = LocalThemeSpec.current
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current

    val base: Shape = when (spec.navShape) {
        NavShape.PILL -> CircleShape
        NavShape.ROUND -> RoundedCornerShape(22.dp)
        NavShape.SQUARE -> RectangleShape
        NavShape.CUT -> CutCornerShape(16.dp)
    }
    // A docked bar meets the screen edge, so only its top corners are shaped.
    val shape = if (spec.navFloating) base else when (spec.navShape) {
        NavShape.PILL, NavShape.ROUND -> RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        NavShape.SQUARE -> RectangleShape
        NavShape.CUT -> CutCornerShape(topStart = 20.dp, topEnd = 20.dp)
    }
    val container = (if (spec.navAccent) scheme.primaryContainer else scheme.surfaceContainerHigh)
        .copy(alpha = spec.navOpacity)
    val content = if (spec.navAccent) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    val outer = if (spec.navFloating) {
        Modifier.navigationBarsPadding().padding(
            start = spec.navSideMargin.dp, end = spec.navSideMargin.dp, bottom = spec.navBottomMargin.dp
        )
    } else Modifier

    if (behind != null) {
        Box(
            modifier.fillMaxWidth().then(if (spec.navFloating) outer else Modifier.navigationBarsPadding().padding(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            LiquidBottomTabs(
                selectedTabIndex = { selected },
                onTabSelected = {
                    if (spec.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect(it)
                },
                backdrop = behind,
                tabsCount = items.size,
                modifier = if (spec.navCompact) Modifier.width((items.size * 72 + 8).dp) else Modifier.fillMaxWidth()
            ) {
                items.forEachIndexed { index, item ->
                    val labelled = spec.navLabels == NavLabels.ALWAYS ||
                        (spec.navLabels == NavLabels.SELECTED && index == selected)
                    LiquidBottomTab(
                        selected = index == selected,
                        onClick = { onSelect(index) },
                        modifier = if (labelled) Modifier else Modifier.semantics { contentDescription = item.title }
                    ) {
                        Icon(item.icon, contentDescription = null, tint = scheme.onSurface,
                            modifier = Modifier.size(spec.navIconSize.dp))
                        if (labelled) {
                            Text(item.title, style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        return
    }

    Box(modifier.fillMaxWidth().then(outer), contentAlignment = Alignment.Center) {
        Surface(
            modifier = if (spec.navCompact) Modifier else Modifier.fillMaxWidth(),
            shape = shape,
            color = container,
            contentColor = content,
            shadowElevation = if (spec.navOpacity >= 0.95f) spec.navElevation.dp else 0.dp,
            border = when {
                spec.glassRim > 0f -> BorderStroke(1.dp, Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = spec.glassRim * 0.7f), Color.White.copy(alpha = spec.glassRim * 0.1f))
                ))
                spec.navBorder > 0f -> BorderStroke(spec.navBorder.dp, scheme.outline)
                else -> null
            }
        ) {
            Row(
                (if (spec.navFloating) Modifier else Modifier.navigationBarsPadding())
                    .height(spec.navHeight.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(spec.navSpacing.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val active = index == selected
                    val labelled = spec.navLabels == NavLabels.ALWAYS || (spec.navLabels == NavLabels.SELECTED && active)
                    val marker = spec.navIndicator
                    val block = active && marker == NavIndicator.BLOCK
                    val iconColor = when {
                        block -> scheme.onPrimary
                        active && marker == NavIndicator.TONAL -> scheme.onSecondaryContainer
                        active && (marker == NavIndicator.PILL || marker == NavIndicator.CIRCLE) -> scheme.onPrimary
                        active -> scheme.primary
                        else -> content
                    }
                    if (marker == NavIndicator.WIDE) {
                        // Icon and label side by side, both inside the pill.
                        val source = remember { MutableInteractionSource() }
                        val ink = if (active) scheme.onPrimary else content
                        Row(
                            (if (spec.navCompact) Modifier.width(92.dp) else Modifier.weight(1f))
                                .springPress(source, 0.14f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(if (active) scheme.primary else Color.Transparent)
                                .selectable(selected = active, interactionSource = source, indication = ripple(), role = Role.Tab) {
                                    if (spec.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
                        return@forEachIndexed
                    }
                    val source = remember { MutableInteractionSource() }
                    val swell by animateFloatAsState(if (active) 1.12f else 1f, spring(0.35f, 350f), label = "Active tab")
                    Column(
                        (if (spec.navCompact) Modifier.width(68.dp) else Modifier.weight(1f))
                            .springPress(source, 0.14f)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .clip(if (block) shape else RoundedCornerShape(16.dp))
                            .background(if (block) scheme.primary else Color.Transparent)
                            .selectable(selected = active, interactionSource = source, indication = ripple(), role = Role.Tab) {
                                if (spec.haptics) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelect(index)
                            }
                            .then(if (labelled) Modifier else Modifier.semantics { contentDescription = item.title }),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (marker == NavIndicator.LINE) {
                            Box(Modifier.size(22.dp, 3.dp).background(if (active) scheme.primary else Color.Transparent))
                            Spacer(Modifier.height(3.dp))
                        }
                        val badge = when {
                            !active -> Modifier
                            marker == NavIndicator.PILL -> Modifier.background(scheme.primary, CircleShape)
                                .padding(horizontal = 14.dp, vertical = 2.dp)
                            marker == NavIndicator.CIRCLE -> Modifier.background(scheme.primary, CircleShape).padding(8.dp)
                            marker == NavIndicator.TONAL -> Modifier.background(scheme.secondaryContainer, CircleShape)
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                            else -> Modifier
                        }
                        Box(Modifier.graphicsLayer { scaleX = swell; scaleY = swell }.then(badge)) {
                            Icon(item.icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(spec.navIconSize.dp))
                        }
                        if (labelled) {
                            Text(
                                item.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (block) scheme.onPrimary else if (active) scheme.onSurface else content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (marker == NavIndicator.DOT) {
                            Spacer(Modifier.height(2.dp))
                            Box(Modifier.size(5.dp).background(if (active) scheme.primary else Color.Transparent, CircleShape))
                        }
                    }
                }
            }
        }
    }
}
