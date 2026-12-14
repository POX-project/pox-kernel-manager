package com.pox.kernelmanager.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.pox.kernelmanager.R
import kotlin.math.roundToInt

fun FontChoice.family(): FontFamily = when (this) {
    FontChoice.SANS -> FontFamily.SansSerif
    FontChoice.SERIF -> FontFamily.Serif
    FontChoice.MONO -> FontFamily.Monospace
    FontChoice.CURSIVE -> FontFamily.Cursive
    FontChoice.KODE -> FontFamily(Font(R.font.kode_mono))
}

/** All fifteen Material text styles, built from the theme's text settings. */
fun poxTypography(spec: ThemeSpec): Typography {
    val base = Typography()
    fun TextStyle.heading() = copy(
        fontFamily = spec.headingFont.family(),
        fontWeight = FontWeight(spec.headingWeight.roundToInt()),
        fontStyle = if (spec.italicHeadings) FontStyle.Italic else FontStyle.Normal,
        fontSize = fontSize * (spec.textSize * spec.headingSize),
        lineHeight = lineHeight * (spec.textSize * spec.headingSize * spec.lineHeight),
        letterSpacing = (letterSpacing.value + spec.headingSpacing).sp
    )
    fun TextStyle.body(label: Boolean = false) = copy(
        fontFamily = spec.font.family(),
        // Labels stay a step heavier than body text.
        fontWeight = FontWeight((spec.bodyWeight.roundToInt() + if (label) 100 else 0).coerceAtMost(900)),
        fontSize = fontSize * spec.textSize,
        lineHeight = lineHeight * (spec.textSize * spec.lineHeight),
        letterSpacing = (letterSpacing.value + spec.letterSpacing).sp
    )
    return Typography(
        displayLarge = base.displayLarge.heading(),
        displayMedium = base.displayMedium.heading(),
        displaySmall = base.displaySmall.heading(),
        headlineLarge = base.headlineLarge.heading(),
        headlineMedium = base.headlineMedium.heading(),
        headlineSmall = base.headlineSmall.heading(),
        titleLarge = base.titleLarge.heading(),
        titleMedium = base.titleMedium.heading(),
        titleSmall = base.titleSmall.heading(),
        bodyLarge = base.bodyLarge.body(),
        bodyMedium = base.bodyMedium.body(),
        bodySmall = base.bodySmall.body(),
        labelLarge = base.labelLarge.body(label = true),
        labelMedium = base.labelMedium.body(label = true),
        labelSmall = base.labelSmall.body(label = true)
    )
}
