package com.pox.kernelmanager.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Builds a full Material color scheme from a [ThemeSpec].
 *
 * Every role gets a fixed CIE L* tone, so contrast between a surface and its
 * content depends only on the tones and holds for any hue the user picks.
 */
object Palette {

    /** [tone] is CIE L*, 0 (black) to 100 (white). */
    fun tone(hue: Float, chroma: Float, tone: Int): Color {
        if (tone <= 0) return Color.Black
        if (tone >= 100) return Color.White
        val target = if (tone > 8) ((tone + 16) / 116.0).pow(3) else tone / 903.3
        val radians = Math.toRadians(hue.toDouble())
        var low = 0.0
        var high = 1.0
        var rgb = doubleArrayOf(0.0, 0.0, 0.0)
        repeat(28) {
            val lightness = (low + high) / 2
            rgb = inGamut(lightness, chroma.toDouble(), radians)
            val luminance = 0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]
            if (luminance < target) low = lightness else high = lightness
        }
        return Color(encode(rgb[0]), encode(rgb[1]), encode(rgb[2]))
    }

    fun scheme(spec: ThemeSpec, dark: Boolean): ColorScheme {
        if (spec.palette == PaletteKind.POX) return pox(dark)
        if (spec.palette == PaletteKind.SUZUKU) return suzuku(dark)
        val hue = spec.hue
        val accent = spec.chroma
        val muted = accent * spec.secondaryStrength
        val second = (hue + spec.secondaryShift) % 360f
        val third = (hue + spec.tertiaryShift) % 360f
        val neutral = (hue + spec.neutralShift + 360f) % 360f
        fun p(t: Int) = tone(hue, accent, t)
        fun s(t: Int) = tone(second, muted, t)
        fun a(t: Int) = tone(third, accent * spec.tertiaryStrength, t)
        fun e(t: Int) = tone(spec.errorHue, 0.18f, t)
        fun n(t: Int) = tone(neutral, spec.tint, t)
        fun v(t: Int) = tone(neutral, spec.tint * 1.8f, t)
        // Extra contrast only ever pushes text and accents further from their surfaces.
        fun up(t: Int, by: Int) = t + (by * spec.contrast).roundToInt()
        fun down(t: Int, by: Int) = t - (by * spec.contrast).roundToInt()
        // 0.5 is the default outline; lower fades it into the surface, higher strengthens it.
        val edge = ((spec.outlineStrength - 0.5f) * 40f).roundToInt()

        if (dark) {
            val black = spec.trueBlack
            val base = if (black) 0 else spec.darkLevel.roundToInt()
            fun lift(step: Int) = n(base + (step * spec.cardLift).roundToInt())
            return darkColorScheme(
                primary = p(up(80, 10)), onPrimary = p(20), primaryContainer = p(30), onPrimaryContainer = p(up(90, 8)),
                inversePrimary = p(40),
                secondary = s(up(80, 10)), onSecondary = s(20), secondaryContainer = s(30), onSecondaryContainer = s(up(90, 8)),
                tertiary = a(up(80, 10)), onTertiary = a(20), tertiaryContainer = a(30), onTertiaryContainer = a(up(90, 8)),
                error = e(80), onError = e(20), errorContainer = e(30), onErrorContainer = e(90),
                background = n(base), onBackground = n(up(90, 8)),
                surface = n(base), onSurface = n(up(90, 8)),
                surfaceVariant = v(30), onSurfaceVariant = v(up(82, 10)),
                surfaceTint = p(80),
                inverseSurface = n(90), inverseOnSurface = n(20),
                outline = v(60 + edge), outlineVariant = v(32 + edge / 2),
                surfaceBright = lift(18), surfaceDim = n(base),
                surfaceContainerLowest = n(if (black) 0 else (base - 2).coerceAtLeast(1)),
                surfaceContainerLow = lift(4),
                surfaceContainer = lift(if (black) 7 else 6),
                surfaceContainerHigh = lift(11),
                surfaceContainerHighest = lift(16)
            )
        }
        val base = spec.lightLevel.roundToInt()
        val press = ((spec.cardLift - 1f) * 8f).roundToInt()
        return lightColorScheme(
            primary = p(down(40, 12)), onPrimary = p(100), primaryContainer = p(90), onPrimaryContainer = p(down(10, 8)),
            inversePrimary = p(80),
            secondary = s(down(40, 12)), onSecondary = s(100), secondaryContainer = s(90), onSecondaryContainer = s(down(10, 8)),
            tertiary = a(down(40, 12)), onTertiary = a(100), tertiaryContainer = a(90), onTertiaryContainer = a(down(10, 8)),
            error = e(40), onError = e(100), errorContainer = e(90), onErrorContainer = e(10),
            background = n(base), onBackground = n(down(10, 8)),
            surface = n(base), onSurface = n(down(10, 8)),
            surfaceVariant = v(90), onSurfaceVariant = v(down(30, 12)),
            surfaceTint = p(40),
            inverseSurface = n(20), inverseOnSurface = n(95),
            outline = v(50 - edge), outlineVariant = v(80 - edge / 2),
            surfaceBright = n(98), surfaceDim = n(87),
            surfaceContainerLowest = n(100),
            surfaceContainerLow = n(99),
            surfaceContainer = n(100),
            surfaceContainerHigh = n(92 - press / 2),
            surfaceContainerHighest = n(90 - press)
        )
    }

    private val Navy = Color(0xFF030164)
    private val Ink = Color(0xFFF5F7FD)
    private val Mint = Color(0xFF00E599)
    private val Coral = Color(0xFFFF4B3E)

    /**
     * poxproject.netlify.app: mint and coral on navy, or on near-white. The
     * site's coral is too pale for small text on white, so light mode deepens it.
     */
    private fun pox(dark: Boolean): ColorScheme {
        if (dark) {
            return darkColorScheme(
                primary = Mint, onPrimary = Navy, primaryContainer = Color(0xFF00573C), onPrimaryContainer = Color(0xFFC9FFE9),
                inversePrimary = Color(0xFF006C47),
                secondary = Ink, onSecondary = Navy, secondaryContainer = Color(0xFF2B2A8C), onSecondaryContainer = Ink,
                tertiary = Color(0xFFFF8A80), onTertiary = Navy, tertiaryContainer = Color(0xFF8E1B12), onTertiaryContainer = Color(0xFFFFE1DD),
                error = Color(0xFFFF8A80), onError = Navy, errorContainer = Color(0xFF8E1B12), onErrorContainer = Color(0xFFFFE1DD),
                background = Navy, onBackground = Ink, surface = Navy, onSurface = Ink,
                surfaceVariant = Color(0xFF26248A), onSurfaceVariant = Color(0xFFC6C8F0), surfaceTint = Mint,
                inverseSurface = Ink, inverseOnSurface = Navy,
                outline = Color(0xFF8588D6), outlineVariant = Color(0xFF34329A),
                surfaceBright = Color(0xFF222080), surfaceDim = Navy,
                surfaceContainerLowest = Color(0xFF020148), surfaceContainerLow = Color(0xFF0B0970),
                surfaceContainer = Color(0xFF100E78), surfaceContainerHigh = Color(0xFF191782),
                surfaceContainerHighest = Color(0xFF22208C)
            )
        }
        val deepCoral = Color(0xFFB8261C)
        return lightColorScheme(
            primary = deepCoral, onPrimary = Color.White, primaryContainer = Color(0xFFFFDAD6), onPrimaryContainer = Color(0xFF410002),
            inversePrimary = Coral,
            secondary = Navy, onSecondary = Color.White, secondaryContainer = Color(0xFFDFE0FF), onSecondaryContainer = Navy,
            tertiary = Color(0xFF006C47), onTertiary = Color.White, tertiaryContainer = Color(0xFFB7F5D9), onTertiaryContainer = Color(0xFF002114),
            error = deepCoral, onError = Color.White, errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
            background = Ink, onBackground = Navy, surface = Ink, onSurface = Navy,
            surfaceVariant = Color(0xFFE1E3F5), onSurfaceVariant = Color(0xFF3D3D78), surfaceTint = deepCoral,
            inverseSurface = Navy, inverseOnSurface = Ink,
            outline = Color(0xFF6B6CA8), outlineVariant = Color(0xFFC9CBE8),
            surfaceBright = Color.White, surfaceDim = Color(0xFFDCDFEE),
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFBFCFF),
            surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFEBEDF9),
            surfaceContainerHighest = Color(0xFFE4E6F5)
        )
    }

    /**
     * Indigo night with a near-white selected pill and mint for anything live.
     * The light variant swaps the pill for deep indigo on lavender white.
     */
    private fun suzuku(dark: Boolean): ColorScheme {
        val night = Color(0xFF0B0A1F)
        val dusk = Color(0xFF141230)
        val snow = Color(0xFFF2F0FF)
        if (dark) {
            val mint = Color(0xFF19E3A6)
            val onMint = Color(0xFF04231A)
            val rose = Color(0xFFFF7A90)
            return darkColorScheme(
                primary = snow, onPrimary = night, primaryContainer = Color(0xFF2E2960), onPrimaryContainer = snow,
                inversePrimary = Color(0xFF3B3472),
                secondary = mint, onSecondary = onMint, secondaryContainer = Color(0xFF282350), onSecondaryContainer = snow,
                tertiary = mint, onTertiary = onMint, tertiaryContainer = Color(0xFF0F4D3B), onTertiaryContainer = Color(0xFFC6FFE9),
                error = rose, onError = night, errorContainer = Color(0xFF5A1426), onErrorContainer = Color(0xFFFFD9DF),
                background = night, onBackground = snow, surface = night, onSurface = snow,
                surfaceVariant = Color(0xFF2A2650), onSurfaceVariant = Color(0xFFB3AFD6), surfaceTint = Color(0xFF8D89B3),
                inverseSurface = snow, inverseOnSurface = dusk,
                outline = Color(0xFF8D89B3), outlineVariant = Color(0xFF2C2850),
                surfaceBright = Color(0xFF2A2658), surfaceDim = night,
                surfaceContainerLowest = Color(0xFF080718), surfaceContainerLow = dusk,
                surfaceContainer = Color(0xFF181536), surfaceContainerHigh = Color(0xFF1F1B42),
                surfaceContainerHighest = Color(0xFF27234F)
            )
        }
        val indigo = Color(0xFF1B1740)
        val deepMint = Color(0xFF00684A)
        val deepRose = Color(0xFFB3123A)
        return lightColorScheme(
            primary = indigo, onPrimary = Color.White, primaryContainer = Color(0xFFE2DEFF), onPrimaryContainer = dusk,
            inversePrimary = Color(0xFFC9C3FF),
            secondary = deepMint, onSecondary = Color.White, secondaryContainer = Color(0xFFE4E1FA), onSecondaryContainer = dusk,
            tertiary = deepMint, onTertiary = Color.White, tertiaryContainer = Color(0xFFBDF5DF), onTertiaryContainer = Color(0xFF002115),
            error = deepRose, onError = Color.White, errorContainer = Color(0xFFFFD9DF), onErrorContainer = Color(0xFF40000F),
            background = snow, onBackground = dusk, surface = snow, onSurface = dusk,
            surfaceVariant = Color(0xFFE5E2F7), onSurfaceVariant = Color(0xFF4A4670), surfaceTint = Color(0xFF6E6A95),
            inverseSurface = dusk, inverseOnSurface = snow,
            outline = Color(0xFF6E6A95), outlineVariant = Color(0xFFCFCBE8),
            surfaceBright = Color.White, surfaceDim = Color(0xFFDCD9F0),
            surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFCFBFF),
            surfaceContainer = Color.White, surfaceContainerHigh = Color(0xFFECEAFA),
            surfaceContainerHighest = Color(0xFFE6E3F8)
        )
    }

    /** Linear sRGB for an OKLCH color, lowering chroma until it is displayable. */
    private fun inGamut(lightness: Double, chroma: Double, hue: Double): DoubleArray {
        var c = chroma
        repeat(24) {
            val rgb = oklabToLinear(lightness, c * cos(hue), c * sin(hue))
            if (rgb.all { it in -0.0005..1.0005 }) return clip(rgb)
            c *= 0.88
        }
        return clip(oklabToLinear(lightness, 0.0, 0.0))
    }

    private fun oklabToLinear(l: Double, a: Double, b: Double): DoubleArray {
        val x = (l + 0.3963377774 * a + 0.2158037573 * b).pow(3)
        val y = (l - 0.1055613458 * a - 0.0638541728 * b).pow(3)
        val z = (l - 0.0894841775 * a - 1.2914855480 * b).pow(3)
        return doubleArrayOf(
            4.0767416621 * x - 3.3077115913 * y + 0.2309699292 * z,
            -1.2684380046 * x + 2.6097574011 * y - 0.3413193965 * z,
            -0.0041960863 * x - 0.7034186147 * y + 1.7076147010 * z
        )
    }

    private fun clip(rgb: DoubleArray) = DoubleArray(3) { rgb[it].coerceIn(0.0, 1.0) }

    private fun encode(linear: Double): Float =
        if (linear <= 0.0031308) (12.92 * linear).toFloat()
        else (1.055 * linear.pow(1 / 2.4) - 0.055).toFloat()
}
