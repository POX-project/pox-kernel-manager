package com.pox.kernelmanager.ui.theme

import kotlin.math.roundToInt

enum class KnobGroup(val label: String) {
    COLOR("Colour"), CARDS("Cards"), TEXT("Text"), BACKDROP("Backdrop"),
    NAV("Navigation bar"), HEADER("Top bar"), HOME("Home screen"), MOTION("Motion")
}

/** One editable property of a [ThemeSpec]; the editor screen is generated from these. */
sealed class ThemeKnob(val id: String, val group: KnobGroup, val label: String) {
    class Slide(
        id: String, group: KnobGroup, label: String,
        val range: ClosedFloatingPointRange<Float>,
        val get: (ThemeSpec) -> Float,
        val set: (ThemeSpec, Float) -> ThemeSpec,
        val format: (Float) -> String
    ) : ThemeKnob(id, group, label)

    class Flip(
        id: String, group: KnobGroup, label: String,
        val get: (ThemeSpec) -> Boolean,
        val set: (ThemeSpec, Boolean) -> ThemeSpec
    ) : ThemeKnob(id, group, label)

    class Pick(
        id: String, group: KnobGroup, label: String,
        val options: List<String>,
        val get: (ThemeSpec) -> Int,
        val set: (ThemeSpec, Int) -> ThemeSpec
    ) : ThemeKnob(id, group, label)
}

object ThemeKnobs {
    private val dp: (Float) -> String = { "${it.roundToInt()} dp" }
    private val sp: (Float) -> String = { "%.1f sp".format(it) }
    private val thin: (Float) -> String = { "%.1f dp".format(it) }
    private val deg: (Float) -> String = { "${it.roundToInt()}°" }
    private val pct: (Float) -> String = { "${(it * 100).roundToInt()}%" }
    private val times: (Float) -> String = { "%.2f×".format(it) }
    private val int: (Float) -> String = { it.roundToInt().toString() }

    val all: List<ThemeKnob> by lazy { build() }

    private fun build(): List<ThemeKnob> {
        val out = mutableListOf<ThemeKnob>()
        var group = KnobGroup.COLOR
        fun slide(
            id: String, label: String, range: ClosedFloatingPointRange<Float>, format: (Float) -> String,
            get: (ThemeSpec) -> Float, set: ThemeSpec.(Float) -> ThemeSpec
        ) {
            out += ThemeKnob.Slide(id, group, label, range, get, { s, v -> s.set(v) }, format)
        }
        fun flip(id: String, label: String, get: (ThemeSpec) -> Boolean, set: ThemeSpec.(Boolean) -> ThemeSpec) {
            out += ThemeKnob.Flip(id, group, label, get, { s, v -> s.set(v) })
        }
        fun <E : Enum<E>> pick(
            id: String, label: String, values: List<E>, name: (E) -> String,
            get: (ThemeSpec) -> E, set: ThemeSpec.(E) -> ThemeSpec
        ) {
            out += ThemeKnob.Pick(id, group, label, values.map(name), { get(it).ordinal }, { s, i -> s.set(values[i]) })
        }

        group = KnobGroup.COLOR
        pick("palette", "Palette", PaletteKind.entries, { it.label }, { it.palette }) { copy(palette = it) }
        flip("systemColors", "Use system wallpaper colours", { it.systemColors }) { copy(systemColors = it) }
        slide("hue", "Accent colour", 0f..359f, deg, { it.hue }) { copy(hue = it) }
        slide("chroma", "Vividness", 0f..ThemeSpec.MAX_CHROMA, { "${(it / ThemeSpec.MAX_CHROMA * 100).roundToInt()}%" }, { it.chroma }) { copy(chroma = it) }
        slide("tint", "Background tint", 0f..ThemeSpec.MAX_TINT, { "${(it / ThemeSpec.MAX_TINT * 100).roundToInt()}%" }, { it.tint }) { copy(tint = it) }
        slide("secondaryShift", "Secondary hue offset", 0f..180f, deg, { it.secondaryShift }) { copy(secondaryShift = it) }
        slide("secondaryStrength", "Secondary strength", 0f..1.5f, pct, { it.secondaryStrength }) { copy(secondaryStrength = it) }
        slide("tertiaryShift", "Third colour offset", 0f..359f, deg, { it.tertiaryShift }) { copy(tertiaryShift = it) }
        slide("tertiaryStrength", "Third colour strength", 0f..1.5f, pct, { it.tertiaryStrength }) { copy(tertiaryStrength = it) }
        slide("errorHue", "Warning hue", 0f..60f, deg, { it.errorHue }) { copy(errorHue = it) }
        slide("contrast", "Extra contrast", 0f..1f, pct, { it.contrast }) { copy(contrast = it) }
        slide("neutralShift", "Background hue offset", -90f..90f, deg, { it.neutralShift }) { copy(neutralShift = it) }
        slide("darkLevel", "Dark mode background", 3f..10f, int, { it.darkLevel }) { copy(darkLevel = it) }
        slide("lightLevel", "Light mode background", 90f..99f, int, { it.lightLevel }) { copy(lightLevel = it) }
        slide("cardLift", "Card lift from background", 0.5f..1.5f, times, { it.cardLift }) { copy(cardLift = it) }
        slide("outlineStrength", "Outline strength", 0f..1f, pct, { it.outlineStrength }) { copy(outlineStrength = it) }
        flip("trueBlack", "Pure black in dark mode", { it.trueBlack }) { copy(trueBlack = it) }

        group = KnobGroup.CARDS
        pick("surface", "Style", SurfaceStyle.entries, { it.label }, { it.surface }) { copy(surface = it) }
        pick("cardShape", "Corner shape", CardShape.entries, { it.label }, { it.cardShape }) { copy(cardShape = it) }
        slide("corner", "Corner size", 0f..ThemeSpec.MAX_CORNER, dp, { it.corner }) { copy(corner = it) }
        slide("border", "Border width", 0f..ThemeSpec.MAX_BORDER, thin, { it.border }) { copy(border = it) }
        flip("accentBorder", "Accent coloured border", { it.accentBorder }) { copy(accentBorder = it) }
        slide("cardOpacity", "Opacity", 0.35f..1f, pct, { it.cardOpacity }) { copy(cardOpacity = it) }
        slide("elevation", "Soft shadow", 0f..12f, dp, { it.elevation }) { copy(elevation = it) }
        slide("hardShadow", "Offset shadow", 0f..8f, dp, { it.hardShadow }) { copy(hardShadow = it) }
        slide("accentEdge", "Side stripe", 0f..8f, dp, { it.accentEdge }) { copy(accentEdge = it) }
        slide("cardAccent", "Accent wash", 0f..0.25f, pct, { it.cardAccent }) { copy(cardAccent = it) }
        slide("sheen", "Top highlight", 0f..0.3f, pct, { it.sheen }) { copy(sheen = it) }
        slide("cardInset", "Extra side margin", 0f..16f, dp, { it.cardInset }) { copy(cardInset = it) }
        slide("cardSpacing", "Extra card gap", 0f..12f, dp, { it.cardSpacing }) { copy(cardSpacing = it) }
        slide("chipCorner", "Option chip corner", 0f..16f, dp, { it.chipCorner }) { copy(chipCorner = it) }

        slide("glassRim", "Glass rim light", 0f..1f, pct, { it.glassRim }) { copy(glassRim = it) }
        slide("glassBlur", "Liquid glass blur", 0f..24f, dp, { it.glassBlur }) { copy(glassBlur = it) }
        pick("controls", "Switches and sliders", ControlStyle.entries, { it.label }, { it.controls }) { copy(controls = it) }

        group = KnobGroup.TEXT
        pick("font", "Body font", FontChoice.entries, { it.label }, { it.font }) { copy(font = it) }
        pick("headingFont", "Heading font", FontChoice.entries, { it.label }, { it.headingFont }) { copy(headingFont = it) }
        pick("scale", "Interface size", UiScale.entries, { it.label }, { it.scale }) { copy(scale = it) }
        slide("textSize", "Text size", 0.85f..1.2f, times, { it.textSize }) { copy(textSize = it) }
        slide("headingSize", "Heading size", 0.8f..1.3f, times, { it.headingSize }) { copy(headingSize = it) }
        slide("headingWeight", "Heading weight", 300f..900f, int, { it.headingWeight }) { copy(headingWeight = it) }
        slide("bodyWeight", "Body weight", 300f..700f, int, { it.bodyWeight }) { copy(bodyWeight = it) }
        slide("letterSpacing", "Letter spacing", -0.3f..1.5f, sp, { it.letterSpacing }) { copy(letterSpacing = it) }
        slide("headingSpacing", "Heading spacing", -1f..3f, sp, { it.headingSpacing }) { copy(headingSpacing = it) }
        slide("lineHeight", "Line height", 0.9f..1.4f, times, { it.lineHeight }) { copy(lineHeight = it) }
        flip("italicHeadings", "Italic headings", { it.italicHeadings }) { copy(italicHeadings = it) }
        flip("capsSections", "Capital section titles", { it.capsSections }) { copy(capsSections = it) }

        group = KnobGroup.BACKDROP
        pick("backdrop", "Type", Backdrop.entries, { it.label }, { it.backdrop }) { copy(backdrop = it) }
        slide("gradientAngle", "Gradient direction", 0f..359f, deg, { it.gradientAngle }) { copy(gradientAngle = it) }
        slide("gradientStrength", "Gradient strength", 0f..0.8f, pct, { it.gradientStrength }) { copy(gradientStrength = it) }
        slide("gradientShift", "Gradient colour offset", 0f..359f, deg, { it.gradientShift }) { copy(gradientShift = it) }
        slide("glow", "Corner glow", 0f..0.8f, pct, { it.glow }) { copy(glow = it) }
        pick("pattern", "Pattern", Pattern.entries, { it.label }, { it.pattern }) { copy(pattern = it) }
        slide("patternOpacity", "Pattern opacity", 0.02f..0.4f, pct, { it.patternOpacity }) { copy(patternOpacity = it) }
        slide("patternSpacing", "Pattern spacing", 8f..48f, dp, { it.patternSpacing }) { copy(patternSpacing = it) }
        slide("patternWeight", "Pattern weight", 0.5f..4f, sp, { it.patternWeight }) { copy(patternWeight = it) }
        slide("vignette", "Edge darkening", 0f..0.8f, pct, { it.vignette }) { copy(vignette = it) }
        slide("wallpaperDim", "Wallpaper dimming", 0.1f..0.95f, pct, { it.wallpaperDim }) { copy(wallpaperDim = it) }
        slide("wallpaperBlur", "Wallpaper blur", 0f..35f, dp, { it.wallpaperBlur }) { copy(wallpaperBlur = it) }

        group = KnobGroup.NAV
        flip("navFloating", "Floating", { it.navFloating }) { copy(navFloating = it) }
        pick("navShape", "Shape", NavShape.entries, { it.label }, { it.navShape }) { copy(navShape = it) }
        slide("navHeight", "Height", 52f..84f, dp, { it.navHeight }) { copy(navHeight = it) }
        slide("navSideMargin", "Side margin", 0f..48f, dp, { it.navSideMargin }) { copy(navSideMargin = it) }
        slide("navBottomMargin", "Bottom margin", 0f..32f, dp, { it.navBottomMargin }) { copy(navBottomMargin = it) }
        slide("navOpacity", "Opacity", 0.4f..1f, pct, { it.navOpacity }) { copy(navOpacity = it) }
        slide("navElevation", "Shadow", 0f..16f, dp, { it.navElevation }) { copy(navElevation = it) }
        slide("navBorder", "Border width", 0f..3f, thin, { it.navBorder }) { copy(navBorder = it) }
        pick("navLabels", "Labels", NavLabels.entries, { it.label }, { it.navLabels }) { copy(navLabels = it) }
        slide("navIconSize", "Icon size", 18f..32f, dp, { it.navIconSize }) { copy(navIconSize = it) }
        pick("navIndicator", "Active marker", NavIndicator.entries, { it.label }, { it.navIndicator }) { copy(navIndicator = it) }
        flip("navAccent", "Accent coloured bar", { it.navAccent }) { copy(navAccent = it) }
        flip("navCompact", "Shrink to fit icons", { it.navCompact }) { copy(navCompact = it) }
        flip("navAutoHide", "Hide while scrolling down", { it.navAutoHide }) { copy(navAutoHide = it) }
        slide("navSpacing", "Item spacing", 0f..16f, dp, { it.navSpacing }) { copy(navSpacing = it) }

        group = KnobGroup.HEADER
        slide("titleSize", "Title size", 16f..34f, sp, { it.titleSize }) { copy(titleSize = it) }
        flip("topBarFilled", "Filled background", { it.topBarFilled }) { copy(topBarFilled = it) }
        slide("topBarHeight", "Height", 48f..96f, dp, { it.topBarHeight }) { copy(topBarHeight = it) }
        flip("titleAccent", "Accent coloured title", { it.titleAccent }) { copy(titleAccent = it) }
        flip("showFlag", "Flag next to title", { it.showFlag }) { copy(showFlag = it) }

        group = KnobGroup.HOME
        flip("showStatus", "Kernel status card", { it.showStatus }) { copy(showStatus = it) }
        flip("showProfile", "Profile switch", { it.showProfile }) { copy(showProfile = it) }
        flip("showLive", "Live readings", { it.showLive }) { copy(showLive = it) }
        flip("showBattery", "Battery card", { it.showBattery }) { copy(showBattery = it) }
        slide("tileColumns", "Tiles per row", 1f..2f, int, { it.tileColumns }) { copy(tileColumns = it.roundToInt().toFloat()) }
        flip("tileIcons", "Tile icons", { it.tileIcons }) { copy(tileIcons = it) }
        pick("iconShape", "Icon badge shape", IconShape.entries, { it.label }, { it.iconShape }) { copy(iconShape = it) }
        flip("tileBars", "Tile level bars", { it.tileBars }) { copy(tileBars = it) }
        slide("barThickness", "Bar thickness", 2f..12f, dp, { it.barThickness }) { copy(barThickness = it) }
        slide("valueSize", "Reading size", 16f..34f, sp, { it.valueSize }) { copy(valueSize = it) }
        flip("centerTiles", "Centre tile contents", { it.centerTiles }) { copy(centerTiles = it) }

        group = KnobGroup.MOTION
        flip("motion", "Animate screen changes", { it.motion }) { copy(motion = it) }
        pick("transition", "Transition", Transition.entries, { it.label }, { it.transition }) { copy(transition = it) }
        slide("duration", "Duration", 60f..600f, { "${it.roundToInt()} ms" }, { it.duration }) { copy(duration = it) }
        flip("haptics", "Vibrate on tab change", { it.haptics }) { copy(haptics = it) }
        return out
    }
}
