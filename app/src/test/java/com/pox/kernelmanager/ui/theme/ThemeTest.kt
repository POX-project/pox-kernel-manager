package com.pox.kernelmanager.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + 0.05f) / (lo + 0.05f)
    }

    private fun pairs(s: ColorScheme) = mapOf(
        "primary" to (s.primary to s.onPrimary),
        "primaryContainer" to (s.primaryContainer to s.onPrimaryContainer),
        "secondaryContainer" to (s.secondaryContainer to s.onSecondaryContainer),
        "tertiaryContainer" to (s.tertiaryContainer to s.onTertiaryContainer),
        "errorContainer" to (s.errorContainer to s.onErrorContainer),
        "background" to (s.background to s.onBackground),
        "card" to (s.surfaceContainer to s.onSurface),
        "cardSecondaryText" to (s.surfaceContainerHighest to s.onSurfaceVariant),
        "accentText" to (s.surfaceContainer to s.primary)
    )

    @Test
    fun textStaysReadableForEveryHueAndPreset() {
        val hues = (0 until 360 step 15).map { ThemeSpec(hue = it.toFloat(), chroma = 0.22f, tint = 0.04f) }
        (hues + ThemePresets.all).forEach { spec ->
            listOf(true, false).forEach { dark ->
                pairs(Palette.scheme(spec, dark)).forEach { (name, pair) ->
                    val ratio = contrast(pair.first, pair.second)
                    assertTrue("${spec.name} hue=${spec.hue} dark=$dark $name $ratio", ratio >= 4.5f)
                }
            }
        }
    }

    @Test
    fun presetsAreDistinctThemes() {
        val fixed = ThemePresets.all.filterNot { it.systemColors }
        assertEquals(fixed.size, fixed.map { it.id }.toSet().size)
        assertEquals(fixed.size, fixed.map { Palette.scheme(it, true).primary }.toSet().size)
        assertNotEquals(Palette.scheme(fixed[0], true).background, Palette.scheme(fixed[0], false).background)
    }

    @Test
    fun exportedThemeImportsUnchanged() {
        ThemePresets.all.forEach { assertEquals(it, ThemeSpec.fromJson(it.toJson()).getOrThrow()) }
    }

    @Test
    fun hostileValuesAreClamped() {
        val spec = ThemeSpec.fromJson(
            """{"id":"../../x","name":"","hue":-30,"chroma":9,"corner":500,"border":-1,"surface":"NEON"}"""
        ).getOrThrow()
        assertEquals("x", spec.id)
        assertEquals(330f, spec.hue)
        assertEquals(ThemeSpec.MAX_CHROMA, spec.chroma)
        assertEquals(ThemeSpec.MAX_CORNER, spec.corner)
        assertEquals(0f, spec.border, 0f)
        assertEquals(SurfaceStyle.FILLED, spec.surface)
        assertTrue(ThemeSpec.fromJson("not a theme").isFailure)
    }

    /** The other end of a knob's range from where [spec] is. */
    private fun changed(knob: ThemeKnob, spec: ThemeSpec): ThemeSpec = when (knob) {
        is ThemeKnob.Slide -> knob.set(
            spec, if (knob.get(spec) < knob.range.endInclusive) knob.range.endInclusive else knob.range.start
        )
        is ThemeKnob.Flip -> knob.set(spec, !knob.get(spec))
        is ThemeKnob.Pick -> knob.set(spec, (knob.get(spec) + 1) % knob.options.size)
    }

    @Test
    fun everySettingIsIndependentAndSurvivesExport() {
        val knobs = ThemeKnobs.all
        assertTrue("only ${knobs.size}", knobs.size >= 69)
        assertEquals(knobs.size, knobs.map { it.id }.toSet().size)
        val base = ThemeSpec()
        val results = knobs.map { knob ->
            val next = changed(knob, base)
            assertNotEquals(knob.id, base, next)
            assertEquals(knob.id, next, ThemeSpec.fromJson(next.toJson()).getOrThrow())
            next
        }
        assertEquals(knobs.size, results.toSet().size)
    }

    @Test
    fun textStaysReadableAtEveryColourExtreme() {
        val colour = ThemeKnobs.all.filter { it.group == KnobGroup.COLOR && it.id != "systemColors" }
            .filterIsInstance<ThemeKnob.Slide>()
        listOf(0f, 40f, 90f, 150f, 260f).forEach { hue ->
            colour.forEach { knob ->
                listOf(knob.range.start, knob.range.endInclusive).forEach { value ->
                    val spec = knob.set(ThemeSpec(hue = hue, chroma = 0.22f, tint = 0.04f), value)
                    listOf(true, false).forEach { dark ->
                        pairs(Palette.scheme(spec, dark)).forEach { (name, pair) ->
                            val ratio = contrast(pair.first, pair.second)
                            assertTrue("${knob.id}=$value hue=$hue dark=$dark $name $ratio", ratio >= 4.5f)
                        }
                    }
                }
            }
        }
    }
}
