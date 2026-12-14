package com.pox.kernelmanager.ui.theme

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** How cards sit on the backdrop. */
@Serializable
enum class SurfaceStyle(val label: String) { FILLED("Filled"), OUTLINED("Outlined"), GLASS("Frosted glass"), LIQUID("Liquid glass") }

@Serializable
enum class CardShape(val label: String) { ROUND("Round"), CUT("Cut"), LEAF("Leaf") }

@Serializable
enum class FontChoice(val label: String) { SANS("Sans"), SERIF("Serif"), MONO("Mono"), CURSIVE("Script"), KODE("Kode") }

/** Where the colours come from: the accent settings, or a fixed brand palette. */
@Serializable
enum class PaletteKind(val label: String) { ACCENT("From accent"), POX("Pox website"), SUZUKU("PoxaSuzuku") }

/** How switches and sliders are drawn. */
@Serializable
enum class ControlStyle(val label: String) { MATERIAL("Material"), HYPEROS("HyperOS"), LIQUID("Liquid"), POX("Pox") }

/** Scales text and spacing together. */
@Serializable
enum class UiScale(val label: String, val factor: Float) {
    COMPACT("Compact", 0.9f), DEFAULT("Default", 1.0f), LARGE("Large", 1.1f)
}

@Serializable
enum class Backdrop(val label: String) { SOLID("Solid"), GRADIENT("Gradient"), IMAGE("Wallpaper"), AURORA("Aurora"), ORBS("Orbs") }

@Serializable
enum class Pattern(val label: String) { NONE("None"), DOTS("Dots"), GRID("Grid"), LINES("Lines"), DIAGONAL("Diagonal") }

@Serializable
enum class NavShape(val label: String) { PILL("Pill"), ROUND("Round"), SQUARE("Square"), CUT("Cut") }

@Serializable
enum class NavLabels(val label: String) { ALWAYS("All"), SELECTED("Active"), NEVER("None") }

@Serializable
enum class NavIndicator(val label: String) { PILL("Pill"), CIRCLE("Circle"), LINE("Line"), DOT("Dot"), BLOCK("Block"), NONE("None"), TONAL("Tonal"), WIDE("Wide pill") }

@Serializable
enum class IconShape(val label: String) { CIRCLE("Circle"), SQUARE("Square"), SOFT("Soft") }

@Serializable
enum class Transition(val label: String) { FADE("Fade"), SLIDE("Slide"), ZOOM("Zoom"), NONE("None") }

/**
 * Everything that makes one look differ from another. Each field is exposed as
 * a [ThemeKnob] and read by the drawing code, so none of it is decorative.
 */
@Serializable
data class ThemeSpec(
    val id: String = "custom",
    val name: String = "My theme",

    // Colour (OKLCH hues in degrees; chroma 0 is grey, 0.2 is neon)
    val hue: Float = 165f,
    val chroma: Float = 0.12f,
    val tint: Float = 0.008f,
    val secondaryShift: Float = 0f,
    val secondaryStrength: Float = 0.4f,
    val tertiaryShift: Float = 60f,
    val tertiaryStrength: Float = 0.8f,
    val errorHue: Float = 27f,
    val contrast: Float = 0f,
    val neutralShift: Float = 0f,
    val darkLevel: Float = 6f,
    val lightLevel: Float = 96f,
    val cardLift: Float = 1f,
    val outlineStrength: Float = 0.5f,
    val trueBlack: Boolean = false,
    val palette: PaletteKind = PaletteKind.ACCENT,
    /** Take colors from the system wallpaper (Android 12+). */
    val systemColors: Boolean = false,

    // Cards
    val surface: SurfaceStyle = SurfaceStyle.FILLED,
    val cardShape: CardShape = CardShape.ROUND,
    val corner: Float = 20f,
    val border: Float = 0f,
    val accentBorder: Boolean = false,
    val cardOpacity: Float = 1f,
    val elevation: Float = 0f,
    val hardShadow: Float = 0f,
    val accentEdge: Float = 0f,
    val cardAccent: Float = 0f,
    val sheen: Float = 0f,
    val cardInset: Float = 0f,
    val cardSpacing: Float = 0f,
    val chipCorner: Float = 8f,
    val glassRim: Float = 0f,
    /** Frosting on liquid glass; 0 keeps it a clear lens. */
    val glassBlur: Float = 0f,
    val controls: ControlStyle = ControlStyle.MATERIAL,

    // Text
    val font: FontChoice = FontChoice.SANS,
    val headingFont: FontChoice = FontChoice.SANS,
    val scale: UiScale = UiScale.DEFAULT,
    val textSize: Float = 1f,
    val headingSize: Float = 1f,
    val headingWeight: Float = 600f,
    val bodyWeight: Float = 400f,
    val letterSpacing: Float = 0f,
    val headingSpacing: Float = 0f,
    val lineHeight: Float = 1f,
    val italicHeadings: Boolean = false,
    val capsSections: Boolean = false,

    // Backdrop
    val backdrop: Backdrop = Backdrop.SOLID,
    val gradientAngle: Float = 90f,
    val gradientStrength: Float = 0.35f,
    val gradientShift: Float = 60f,
    val glow: Float = 0.45f,
    val pattern: Pattern = Pattern.NONE,
    val patternOpacity: Float = 0.12f,
    val patternSpacing: Float = 22f,
    val patternWeight: Float = 1f,
    val vignette: Float = 0f,
    val wallpaperDim: Float = 0.6f,
    val wallpaperBlur: Float = 10f,

    // Navigation bar
    val navFloating: Boolean = true,
    val navShape: NavShape = NavShape.PILL,
    val navHeight: Float = 64f,
    val navSideMargin: Float = 16f,
    val navBottomMargin: Float = 10f,
    val navOpacity: Float = 1f,
    val navElevation: Float = 8f,
    val navBorder: Float = 0f,
    val navLabels: NavLabels = NavLabels.SELECTED,
    val navIconSize: Float = 24f,
    val navIndicator: NavIndicator = NavIndicator.PILL,
    val navAccent: Boolean = false,
    val navCompact: Boolean = false,
    val navAutoHide: Boolean = false,
    val navSpacing: Float = 4f,

    // Top bar
    val titleSize: Float = 22f,
    val topBarFilled: Boolean = false,
    val topBarHeight: Float = 64f,
    val titleAccent: Boolean = false,
    val showFlag: Boolean = true,

    // Home screen
    val showStatus: Boolean = true,
    val showProfile: Boolean = true,
    val showLive: Boolean = true,
    val showBattery: Boolean = true,
    val tileColumns: Float = 2f,
    val tileIcons: Boolean = true,
    val iconShape: IconShape = IconShape.CIRCLE,
    val tileBars: Boolean = true,
    val barThickness: Float = 4f,
    val valueSize: Float = 22f,
    val centerTiles: Boolean = false,

    // Motion
    val motion: Boolean = true,
    val transition: Transition = Transition.FADE,
    val duration: Float = 180f,
    val haptics: Boolean = false
) {
    /** Keeps imported or hand-edited values inside what the UI can render. */
    fun sanitized(): ThemeSpec {
        var spec = copy(
            id = id.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(48).ifEmpty { "custom" },
            name = name.trim().take(32).ifEmpty { "My theme" },
            hue = if (hue.isFinite()) hue.mod(360f) else 165f
        )
        val defaults = ThemeSpec()
        ThemeKnobs.all.filterIsInstance<ThemeKnob.Slide>().filter { it.id != "hue" }.forEach { knob ->
            val value = knob.get(spec).takeIf { it.isFinite() } ?: knob.get(defaults)
            spec = knob.set(spec, value.coerceIn(knob.range.start, knob.range.endInclusive))
        }
        return spec
    }

    fun toJson(): String = json.encodeToString(this)

    companion object {
        const val MAX_CHROMA = 0.22f
        const val MAX_TINT = 0.04f
        const val MAX_CORNER = 32f
        const val MAX_BORDER = 4f

        private val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            encodeDefaults = true
            prettyPrint = true
        }

        fun fromJson(text: String): Result<ThemeSpec> = runCatching {
            require(text.length <= 10_000) { "Theme text is too long" }
            json.decodeFromString<ThemeSpec>(text.trim()).sanitized()
        }
    }
}

object ThemePresets {
    val Emerald = ThemeSpec(id = "emerald", name = "Emerald")

    val all: List<ThemeSpec> = listOf(
        Emerald,
        ThemeSpec(
            id = "terminal", name = "Terminal", hue = 145f, chroma = 0.19f, tint = 0.012f, trueBlack = true,
            surface = SurfaceStyle.OUTLINED, corner = 0f, border = 1f, accentBorder = true, chipCorner = 0f,
            font = FontChoice.MONO, headingFont = FontChoice.MONO, scale = UiScale.COMPACT, capsSections = true,
            pattern = Pattern.LINES, patternOpacity = 0.07f, patternSpacing = 8f,
            navShape = NavShape.SQUARE, navSideMargin = 12f, navBottomMargin = 8f,
            navElevation = 0f, navBorder = 1f, navIndicator = NavIndicator.LINE, navLabels = NavLabels.ALWAYS,
            tileIcons = false, barThickness = 8f, transition = Transition.NONE
        ),
        ThemeSpec(
            id = "brutalist", name = "Brutalist", hue = 95f, chroma = 0.17f, tint = 0.004f,
            surface = SurfaceStyle.OUTLINED, corner = 4f, border = 3f, hardShadow = 5f, cardInset = 2f,
            cardSpacing = 4f, chipCorner = 2f, headingWeight = 900f, capsSections = true, headingSpacing = 1f,
            navShape = NavShape.SQUARE, navBorder = 3f, navElevation = 0f, navAccent = true,
            navIndicator = NavIndicator.BLOCK, navLabels = NavLabels.ALWAYS, navOpacity = 1f,
            iconShape = IconShape.SQUARE, barThickness = 10f, valueSize = 28f, titleSize = 30f,
            transition = Transition.SLIDE, duration = 120f
        ),
        ThemeSpec(
            id = "glass", name = "Glass", hue = 265f, chroma = 0.14f, tint = 0.02f,
            surface = SurfaceStyle.GLASS, corner = 28f, border = 1f, cardOpacity = 0.55f, sheen = 0.1f,
            backdrop = Backdrop.GRADIENT, glow = 0.6f, gradientShift = 70f,
            navOpacity = 0.97f, navBorder = 1f, navElevation = 0f, navCompact = true,
            navIndicator = NavIndicator.CIRCLE, navLabels = NavLabels.NEVER, navSpacing = 10f,
            transition = Transition.ZOOM
        ),
        ThemeSpec(
            id = "paper", name = "Paper", hue = 55f, chroma = 0.09f, tint = 0.022f,
            corner = 10f, elevation = 2f, accentEdge = 4f, font = FontChoice.SERIF, headingFont = FontChoice.SERIF,
            italicHeadings = true, lineHeight = 1.15f, pattern = Pattern.DOTS, patternOpacity = 0.09f,
            navShape = NavShape.ROUND, navIndicator = NavIndicator.DOT, navLabels = NavLabels.ALWAYS,
            navSideMargin = 24f, titleSize = 28f
        ),
        ThemeSpec(
            id = "sunset", name = "Sunset", hue = 35f, chroma = 0.14f, tint = 0.015f,
            surface = SurfaceStyle.GLASS, corner = 24f, border = 1f, cardShape = CardShape.LEAF,
            cardOpacity = 0.66f, backdrop = Backdrop.IMAGE, vignette = 0.4f,
            navAccent = true, navAutoHide = true, transition = Transition.SLIDE
        ),
        ThemeSpec(
            id = "neon", name = "Neon", hue = 330f, chroma = 0.22f, tint = 0.02f, trueBlack = true,
            surface = SurfaceStyle.OUTLINED, cardShape = CardShape.CUT, corner = 18f, border = 2f,
            accentBorder = true, tertiaryShift = 220f, pattern = Pattern.GRID, patternOpacity = 0.14f,
            patternSpacing = 34f, headingSpacing = 2f, capsSections = true, navShape = NavShape.CUT,
            navBorder = 2f, navCompact = true, navIndicator = NavIndicator.LINE, titleAccent = true
        ),
        ThemeSpec(
            id = "material3", name = "Material 3", hue = 300f, chroma = 0.13f, tint = 0.014f,
            corner = 28f, chipCorner = 8f, headingWeight = 400f, titleSize = 28f, topBarHeight = 76f,
            navIndicator = NavIndicator.TONAL, navLabels = NavLabels.ALWAYS, navHeight = 76f, navElevation = 4f,
            iconShape = IconShape.SOFT, barThickness = 6f, transition = Transition.ZOOM, duration = 220f
        ),
        ThemeSpec(
            id = "liquid", name = "Liquid Glass", hue = 245f, chroma = 0.15f, tint = 0.018f,
            surface = SurfaceStyle.LIQUID, corner = 32f, chipCorner = 16f, cardOpacity = 0.35f,
            controls = ControlStyle.LIQUID, backdrop = Backdrop.IMAGE, gradientStrength = 0.8f,
            gradientShift = 90f, glassBlur = 8f, wallpaperDim = 0.3f, wallpaperBlur = 0f, headingWeight = 700f, titleSize = 32f, topBarHeight = 84f,
            navCompact = true, navOpacity = 0.97f, navElevation = 0f, navIndicator = NavIndicator.TONAL,
            navLabels = NavLabels.NEVER, navSpacing = 8f, navIconSize = 26f, transition = Transition.ZOOM
        ),
        ThemeSpec(
            id = "hyperos", name = "HyperOS", hue = 258f, chroma = 0.18f, tint = 0f, trueBlack = true,
            corner = 22f, chipCorner = 12f, controls = ControlStyle.HYPEROS, cardSpacing = 4f,
            headingWeight = 500f, titleSize = 34f, topBarHeight = 92f, lightLevel = 96f, showFlag = true,
            navSideMargin = 20f, navElevation = 12f, navIndicator = NavIndicator.NONE,
            navLabels = NavLabels.ALWAYS, navIconSize = 26f, iconShape = IconShape.SOFT,
            barThickness = 8f, transition = Transition.SLIDE, duration = 240f
        ),
        ThemeSpec(
            id = "pox", name = "Pox", palette = PaletteKind.POX, hue = 163f, chroma = 0.18f,
            corner = 28f, chipCorner = 16f, controls = ControlStyle.POX, font = FontChoice.KODE,
            headingFont = FontChoice.KODE, headingWeight = 700f, headingSpacing = -0.5f, capsSections = true,
            navBorder = 1f, navLabels = NavLabels.ALWAYS, navAccent = false, barThickness = 8f,
            topBarHeight = 72f, titleSize = 26f, titleAccent = true, transition = Transition.SLIDE
        ),
        ThemeSpec(
            id = "suzuku", name = "PoxaSuzuku", palette = PaletteKind.SUZUKU, hue = 290f, chroma = 0.12f,
            corner = 22f, chipCorner = 14f, controls = ControlStyle.POX, font = FontChoice.MONO,
            headingFont = FontChoice.MONO, headingWeight = 700f, pattern = Pattern.GRID,
            patternSpacing = 24f, patternOpacity = 0.05f, elevation = 6f, cardSpacing = 2f,
            navHeight = 68f, navSideMargin = 10f, navElevation = 14f, navLabels = NavLabels.ALWAYS,
            navIndicator = NavIndicator.WIDE, navIconSize = 18f,
            barThickness = 8f, topBarHeight = 72f, titleSize = 24f, transition = Transition.SLIDE
        ),
        ThemeSpec(id = "system", name = "Material You", systemColors = true, corner = 24f)
    )
}
