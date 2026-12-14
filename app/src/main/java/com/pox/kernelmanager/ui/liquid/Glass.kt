package com.pox.kernelmanager.ui.liquid

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * A picture background prepared once for glass panes. Panes draw their piece of
 * it directly, so no pane runs a blur or a lens shader per frame.
 */
class GlassImage(val frosted: ImageBitmap, val sharp: ImageBitmap, val dim: Color) {
    /** Size of the background on screen; panes need it to line the picture up. */
    var screen by mutableStateOf(IntSize.Zero)
}

val LocalGlassImage = staticCompositionLocalOf<GlassImage?> { null }

/**
 * Draws [glass] as a pane: frosted in the middle, and along the rim the sharp
 * picture slightly magnified, which reads as light bending through an edge.
 */
@Composable
fun Modifier.glassPane(glass: GlassImage, shape: Shape, tint: Color): Modifier {
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionInRoot() }
        .drawWithCache {
            fun outline(inset: Float) = Path().apply {
                val inside = Size((size.width - inset * 2).coerceAtLeast(0f), (size.height - inset * 2).coerceAtLeast(0f))
                addOutline(shape.createOutline(inside, layoutDirection, this@drawWithCache))
                translate(Offset(inset, inset))
            }
            val outer = outline(0f)
            // Three strokes laid just inside the edge, widest first, each adding a
            // little of the sharp picture, so the refraction fades inwards.
            val bands = listOf(7.dp, 4.5.dp, 2.5.dp).map { depth ->
                val width = depth.toPx()
                outline(width / 2) to Stroke(width)
            }
            val light = Brush.linearGradient(
                0f to Color.White.copy(alpha = 0.6f), 0.35f to Color.White.copy(alpha = 0.08f),
                0.7f to Color.White.copy(alpha = 0.04f), 1f to Color.White.copy(alpha = 0.35f)
            )
            val line = Stroke(1.2.dp.toPx())
            // The picture is painted straight into the shape: no clipping per frame.
            val frosted = PictureBrush(glass.frosted)
            val sharp = PictureBrush(glass.sharp)
            onDrawBehind {
                if (glass.screen.width == 0) return@onDrawBehind
                frosted.align(glass.screen, origin, size, 1f)
                sharp.align(glass.screen, origin, size, 1.06f)
                drawPath(outer, frosted.brush)
                bands.forEach { (path, stroke) -> drawPath(path, sharp.brush, alpha = 0.34f, style = stroke) }
                drawPath(outer, glass.dim)
                drawPath(outer, tint)
                drawPath(outer, light, style = line)
            }
        }
}

/** The screen-filling picture as a brush, positioned as it appears behind a pane. */
private class PictureBrush(private val image: ImageBitmap) {
    private val shader = BitmapShader(image.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val matrix = Matrix()
    val brush = ShaderBrush(shader)

    /** Same crop as the background, magnified about the pane's centre by [zoom]. */
    fun align(screen: IntSize, origin: Offset, pane: Size, zoom: Float) {
        val scale = max(screen.width.toFloat() / image.width, screen.height.toFloat() / image.height)
        val left = (screen.width - image.width * scale) / 2 - origin.x
        val top = (screen.height - image.height * scale) / 2 - origin.y
        matrix.setScale(scale * zoom, scale * zoom)
        matrix.postTranslate(
            pane.width / 2 + (left - pane.width / 2) * zoom,
            pane.height / 2 + (top - pane.height / 2) * zoom
        )
        shader.setLocalMatrix(matrix)
    }
}
