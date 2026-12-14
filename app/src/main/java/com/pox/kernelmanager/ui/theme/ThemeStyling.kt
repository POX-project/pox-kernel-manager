package com.pox.kernelmanager.ui.theme

import androidx.compose.foundation.shape.CornerBasedShape
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.pox.kernelmanager.ui.liquid.LocalGlassImage
import com.pox.kernelmanager.ui.liquid.glassPane
import com.pox.kernelmanager.ui.components.springPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import com.pox.kernelmanager.ui.liquid.LocalWallpaper
import com.kyant.backdrop.effects.blur
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The theme being drawn, for the settings MaterialTheme has no slot for. */
val LocalThemeSpec = staticCompositionLocalOf { ThemeSpec() }

/** Space the floating navigation bar covers at the bottom of the screen. */
val LocalNavInset = staticCompositionLocalOf { 0.dp }

/** A shape of the theme's corner family at the given size. */
fun cornerShape(kind: CardShape, corner: Dp): Shape = when (kind) {
    CardShape.ROUND -> RoundedCornerShape(corner)
    CardShape.CUT -> CutCornerShape(corner)
    CardShape.LEAF -> RoundedCornerShape(topStart = corner, topEnd = corner * 0.15f, bottomEnd = corner, bottomStart = corner * 0.15f)
}

/** Fill for an ordinary panel under the current surface style. */
@Composable
fun panelColor(): Color {
    val scheme = MaterialTheme.colorScheme
    val spec = LocalThemeSpec.current
    val base = when (spec.surface) {
        SurfaceStyle.FILLED -> scheme.surfaceContainer
        SurfaceStyle.OUTLINED -> scheme.background
        SurfaceStyle.GLASS, SurfaceStyle.LIQUID -> scheme.surfaceContainerHigh
    }
    return lerp(base, scheme.primary, spec.cardAccent).copy(alpha = spec.cardOpacity)
}

@Composable
fun panelBorder(): BorderStroke? {
    val spec = LocalThemeSpec.current
    val scheme = MaterialTheme.colorScheme
    val width = spec.border.dp
    val color = when {
        spec.accentBorder -> scheme.primary
        spec.surface == SurfaceStyle.OUTLINED -> scheme.outline
        spec.surface == SurfaceStyle.GLASS -> scheme.onSurface.copy(alpha = 0.18f)
        else -> scheme.outlineVariant
    }
    return when {
        spec.surface == SurfaceStyle.FILLED && !spec.accentBorder ->
            if (width > 0.dp) BorderStroke(width, color) else null
        else -> BorderStroke(width.coerceAtLeast(1.dp), color)
    }
}

/**
 * The only card the app draws. Neutral panels follow the theme's surface
 * style; cards given a meaningful color (errors, highlights) keep it.
 */
@Composable
fun PoxCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.large,
    border: BorderStroke? = null,
    colors: CardColors? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val spec = LocalThemeSpec.current
    val neutral = colors == null || colors.containerColor in listOf(
        scheme.surface, scheme.surfaceContainerLow, scheme.surfaceContainer,
        scheme.surfaceContainerHigh, scheme.surfaceContainerHighest
    )
    val container = if (neutral) panelColor() else colors!!.containerColor
    val effective = CardDefaults.cardColors(
        containerColor = container,
        contentColor = if (neutral) scheme.onSurface else contentColorFor(colors!!.containerColor),
        disabledContainerColor = container,
        disabledContentColor = scheme.onSurface
    )
    // Light catching the rim of a pane: bright top left, a fainter echo bottom right.
    val edge = border ?: when {
        !neutral -> null
        spec.glassRim > 0f -> BorderStroke(
            spec.border.coerceAtLeast(1f).dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = spec.glassRim * 0.75f), Color.White.copy(alpha = spec.glassRim * 0.08f),
                    Color.White.copy(alpha = spec.glassRim * 0.04f), scheme.primary.copy(alpha = spec.glassRim * 0.55f)
                )
            )
        )
        else -> panelBorder()
    }
    // A shadow under a see-through card would show through it, so only opaque cards get one.
    val soft = if (spec.cardOpacity >= 0.99f) spec.elevation.dp else 0.dp
    val elevation = CardDefaults.cardElevation(defaultElevation = soft, disabledElevation = soft)

    var decorated = Modifier
        .padding(horizontal = spec.cardInset.dp, vertical = (spec.cardSpacing / 2).dp)
        .then(modifier)
    if (spec.hardShadow > 0f) {
        val shadow = if (spec.accentBorder) scheme.primary else scheme.outline
        decorated = decorated.drawBehind {
            val offset = spec.hardShadow.dp.toPx()
            val outline = shape.createOutline(size, layoutDirection, this)
            // Only the part that sticks out: the card itself may be transparent.
            val card = Path().apply { addOutline(outline) }
            clipPath(card, androidx.compose.ui.graphics.ClipOp.Difference) {
                translate(offset, offset) { drawOutline(outline, shadow) }
            }
        }
    }
    if (spec.accentEdge > 0f || spec.sheen > 0f) {
        val stripe = scheme.primary
        val light = scheme.onSurface
        decorated = decorated.drawWithContent {
            drawContent()
            val outline = shape.createOutline(size, layoutDirection, this)
            clipPath(Path().apply { addOutline(outline) }) {
                if (spec.sheen > 0f) {
                    drawRect(
                        Brush.verticalGradient(listOf(light.copy(alpha = spec.sheen), Color.Transparent), endY = 56.dp.toPx())
                    )
                }
                if (spec.accentEdge > 0f) {
                    drawRect(stripe, Offset.Zero, Size(spec.accentEdge.dp.toPx(), size.height))
                }
            }
        }
    }

    // Liquid glass is a lens, not a frosted pane: what is behind the card stays
    // sharp in the middle and bends where the edge curves.
    val picture = LocalGlassImage.current?.takeIf { neutral }
    val wallpaper = LocalWallpaper.current.takeIf { picture == null && spec.surface == SurfaceStyle.LIQUID && neutral }
    var face = effective
    var rim = edge
    var lift = elevation
    if (picture != null || wallpaper != null) {
        if (picture != null) {
            decorated = decorated.glassPane(picture, shape, container)
        } else decorated = decorated.drawBackdrop(
            backdrop = wallpaper!!,
            shape = { shape },
            // Only what makes it glass: a soft shadow and a blur on every card
            // cost more than the lens does and hardly show.
            effects = {
                if (spec.glassBlur > 0f) blur(spec.glassBlur.dp.toPx())
                if (shape is CornerBasedShape) lens(20.dp.toPx(), 40.dp.toPx())
            },
            highlight = { Highlight.Default },
            shadow = null,
            onDrawSurface = { drawRect(container) }
        )
        face = CardDefaults.cardColors(
            containerColor = Color.Transparent,
            contentColor = scheme.onSurface,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = scheme.onSurface
        )
        rim = border
        lift = CardDefaults.cardElevation(defaultElevation = 0.dp, disabledElevation = 0.dp)
    }

    if (onClick != null) {
        val source = remember { MutableInteractionSource() }
        Card(onClick, Modifier.springPress(source, 0.05f).then(decorated), enabled, shape, face, lift, rim, source, content)
    } else {
        Card(decorated, shape, face, lift, rim, content = content)
    }
}
