package com.pox.kernelmanager.ui.theme

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.pox.kernelmanager.ui.liquid.GlassImage
import com.pox.kernelmanager.ui.liquid.LocalGlassImage
import androidx.compose.ui.layout.onSizeChanged
import com.pox.kernelmanager.ui.liquid.LocalWallpaper
import androidx.compose.ui.graphics.asAndroidBitmap

@Composable
fun AppBackgroundContainer(
    content: @Composable () -> Unit
) {
    val backdrop = LocalThemeSpec.current.backdrop
    val customUri = ThemeManager.wallpaperUri
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val targetWidth = with(density) { configuration.screenWidthDp.dp.roundToPx() }.coerceAtLeast(1)
    val targetHeight = with(density) { configuration.screenHeightDp.dp.roundToPx() }.coerceAtLeast(1)
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        null, backdrop, customUri, targetWidth, targetHeight
    ) {
        value = null
        if (backdrop == Backdrop.IMAGE) {
            value = withContext(Dispatchers.IO) {
                val custom = customUri?.let { uri ->
                    decodeWallpaper(targetWidth, targetHeight) {
                        context.contentResolver.openInputStream(Uri.parse(uri))
                    }
                }
                (custom ?: decodeWallpaper(targetWidth, targetHeight) {
                    context.resources.openRawResource(R.drawable.bg_pox_default)
                })?.asImageBitmap()
            }
        }
    }

    val scheme = MaterialTheme.colorScheme
    val spec = LocalThemeSpec.current
    val second = remember(spec, scheme) { Palette.tone((spec.hue + spec.gradientShift) % 360f, spec.chroma, if (scheme.background.luminance() < 0.5f) 45 else 80) }
    Surface(modifier = Modifier.fillMaxSize(), color = scheme.background) {
        // Liquid glass looks through this layer; other themes skip the recording.
        val liquid = spec.controls == ControlStyle.LIQUID || spec.surface == SurfaceStyle.LIQUID
        val wallpaper = rememberLayerBackdrop()
        val frostRadius = with(density) { spec.glassBlur.dp.toPx() }
        val glassImage by produceState<GlassImage?>(null, bitmap, frostRadius, liquid, scheme.background, spec.wallpaperDim) {
            val source = bitmap
            val dim = scheme.background.copy(alpha = spec.wallpaperDim)
            value = if (!liquid || source == null) null else withContext(Dispatchers.Default) {
                val soft = if (frostRadius < 1f) source else frost(source.asAndroidBitmap(), frostRadius).asImageBitmap()
                GlassImage(soft, source, dim)
            }
        }
        var screen by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
        val measured = screen
        SideEffect { glassImage?.screen = measured }
        Box(modifier = Modifier.fillMaxSize().onSizeChanged { screen = it }) {
            Box(Modifier.fillMaxSize().then(if (liquid) Modifier.layerBackdrop(wallpaper) else Modifier)
                .background(scheme.background)) {
            when (backdrop) {
                Backdrop.SOLID -> Unit
                Backdrop.GRADIENT -> Canvas(Modifier.fillMaxSize()) {
                    val angle = Math.toRadians(spec.gradientAngle.toDouble())
                    val reach = Offset(cos(angle).toFloat() * size.width / 2, sin(angle).toFloat() * size.height / 2)
                    drawRect(Brush.linearGradient(
                        listOf(Color.Transparent, second.copy(alpha = spec.gradientStrength)),
                        start = center - reach, end = center + reach
                    ))
                    if (spec.glow > 0f) {
                        drawRect(Brush.radialGradient(
                            listOf(scheme.primary.copy(alpha = spec.glow), Color.Transparent),
                            center = Offset.Zero, radius = size.maxDimension * 0.6f
                        ))
                    }
                }
                Backdrop.AURORA -> Canvas(Modifier.fillMaxSize()) {
                    // Soft colour fields for glass to sit on.
                    val third = scheme.tertiary
                    listOf(
                        Triple(scheme.primary, Offset(size.width * 0.1f, size.height * 0.12f), 0.75f),
                        Triple(second, Offset(size.width * 0.95f, size.height * 0.4f), 0.65f),
                        Triple(third, Offset(size.width * 0.2f, size.height * 0.82f), 0.7f)
                    ).forEach { (color, at, reach) ->
                        drawRect(Brush.radialGradient(
                            listOf(color.copy(alpha = spec.gradientStrength), Color.Transparent),
                            center = at, radius = size.width * reach
                        ))
                    }
                }
                Backdrop.ORBS -> Canvas(Modifier.fillMaxSize()) {
                    // Hard-edged shapes: glass can only be seen to bend what has an edge.
                    val colors = listOf(scheme.primary, second, scheme.tertiary)
                    listOf(
                        Triple(0.18f, 0.16f, 0.30f), Triple(0.92f, 0.30f, 0.22f), Triple(0.34f, 0.46f, 0.16f),
                        Triple(0.78f, 0.62f, 0.34f), Triple(0.08f, 0.74f, 0.20f), Triple(0.52f, 0.92f, 0.26f)
                    ).forEachIndexed { index, (x, y, r) ->
                        val at = Offset(size.width * x, size.height * y)
                        val radius = size.width * r
                        drawCircle(
                            Brush.linearGradient(
                                listOf(colors[index % 3], colors[(index + 1) % 3]),
                                start = at - Offset(radius, radius), end = at + Offset(radius, radius)
                            ),
                            radius = radius, center = at, alpha = spec.gradientStrength
                        )
                    }
                }
                Backdrop.IMAGE -> {
                    val radius = spec.wallpaperBlur
                    bitmap?.let {
                        Image(
                            it, contentDescription = null, contentScale = ContentScale.Crop,
                            modifier = if (radius > 0.5f) Modifier.fillMaxSize().blur(radius.dp)
                            else Modifier.fillMaxSize()
                        )
                    }
                    Box(Modifier.fillMaxSize().background(scheme.background.copy(alpha = spec.wallpaperDim)))
                }
            }
            if (spec.pattern != Pattern.NONE || spec.vignette > 0f) {
                Canvas(Modifier.fillMaxSize()) {
                    if (spec.pattern != Pattern.NONE) drawPattern(spec, scheme.onBackground.copy(alpha = spec.patternOpacity))
                    if (spec.vignette > 0f) {
                        drawRect(Brush.radialGradient(
                            0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = spec.vignette),
                            center = center, radius = size.maxDimension * 0.7f
                        ))
                    }
                }
            }
            }
            CompositionLocalProvider(
                LocalWallpaper provides wallpaper.takeIf { liquid },
                LocalGlassImage provides glassImage.takeIf { spec.surface == SurfaceStyle.LIQUID }
            ) {
                content()
            }
        }
    }
}

private fun DrawScope.drawPattern(spec: ThemeSpec, color: Color) {
    val step = spec.patternSpacing.dp.toPx()
    val weight = spec.patternWeight.dp.toPx()
    fun steps(limit: Float) = generateSequence(step / 2) { it + step }.takeWhile { it < limit }
    when (spec.pattern) {
        Pattern.NONE -> Unit
        Pattern.DOTS -> {
            val points = steps(size.width).flatMap { x -> steps(size.height).map { y -> Offset(x, y) } }.toList()
            drawPoints(points, PointMode.Points, color, weight * 2, StrokeCap.Round)
        }
        Pattern.GRID -> {
            steps(size.width).forEach { drawLine(color, Offset(it, 0f), Offset(it, size.height), weight) }
            steps(size.height).forEach { drawLine(color, Offset(0f, it), Offset(size.width, it), weight) }
        }
        Pattern.LINES -> steps(size.height).forEach { drawLine(color, Offset(0f, it), Offset(size.width, it), weight) }
        Pattern.DIAGONAL -> steps(size.width + size.height).forEach {
            drawLine(color, Offset(it, 0f), Offset(it - size.height, size.height), weight)
        }
    }
}

/**
 * One-off frosting: shrink by halves (which averages), box blur the small copy,
 * and let bilinear filtering stretch it back over the screen.
 */
private fun frost(source: android.graphics.Bitmap, radiusPx: Float): android.graphics.Bitmap {
    val factor = (radiusPx / 4f).coerceIn(2f, 12f)
    val width = (source.width / factor).toInt().coerceAtLeast(8)
    val height = (source.height / factor).toInt().coerceAtLeast(8)
    var small = source
    while (small.width / 2 > width) {
        small = android.graphics.Bitmap.createScaledBitmap(small, small.width / 2, small.height / 2, true)
    }
    small = android.graphics.Bitmap.createScaledBitmap(small, width, height, true)
    val pixels = IntArray(width * height).also { small.getPixels(it, 0, width, 0, 0, width, height) }
    val other = IntArray(pixels.size)
    fun pass(from: IntArray, to: IntArray, lines: Int, length: Int, step: Int, stride: Int) {
        for (line in 0 until lines) for (i in 0 until length) {
            var r = 0
            var g = 0
            var b = 0
            for (o in -2..2) {
                val c = from[line * stride + (i + o).coerceIn(0, length - 1) * step]
                r += c shr 16 and 255
                g += c shr 8 and 255
                b += c and 255
            }
            to[line * stride + i * step] = (255 shl 24) or (r / 5 shl 16) or (g / 5 shl 8) or (b / 5)
        }
    }
    repeat(2) {
        pass(pixels, other, height, width, 1, width)
        pass(other, pixels, width, height, width, 1)
    }
    return android.graphics.Bitmap.createBitmap(pixels, width, height, android.graphics.Bitmap.Config.ARGB_8888)
}

private fun decodeWallpaper(
    width: Int,
    height: Int,
    open: () -> java.io.InputStream?
): android.graphics.Bitmap? = runCatching {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    open()?.use { BitmapFactory.decodeStream(it, null, options) }
    if (options.outWidth <= 0 || options.outHeight <= 0) return@runCatching null

    var sample = 1
    while (options.outWidth / (sample * 2) >= width &&
        options.outHeight / (sample * 2) >= height) {
        sample *= 2
    }
    options.inJustDecodeBounds = false
    options.inSampleSize = sample
    open()?.use { BitmapFactory.decodeStream(it, null, options) }
}.getOrNull()

