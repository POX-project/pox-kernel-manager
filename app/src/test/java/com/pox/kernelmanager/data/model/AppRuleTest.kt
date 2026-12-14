package com.pox.kernelmanager.data.model

import com.pox.kernelmanager.ui.components.wearText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppRuleTest {
    @Test
    fun switchesRoundTripAsTheKernelPrintsThem() {
        val set = SensorSwitches(camera = true, motion = true, proximity = SensorSwitches.PROXIMITY_NEAR)
        assertEquals("camera=1 mic=0 motion=1 light=0 proximity=2", set.format())
        assertEquals(set, SensorSwitches.parse(set.format() + "\n"))
        assertNull(SensorSwitches.parse("camera=1 mic=0"))
        assertNull(SensorSwitches.parse(""))
        assertNull(SensorSwitches.parse(null))
    }

    @Test
    fun aRuleOnlyAddsBlocks() {
        val global = SensorSwitches(mic = true, proximity = SensorSwitches.PROXIMITY_FAR)
        val merged = global.with(AppRule("a.b", "A", blockCamera = true))
        assertTrue(merged.mic)
        assertTrue(merged.camera)
        assertEquals(SensorSwitches.PROXIMITY_FAR, merged.proximity)
    }

    @Test
    fun rulesSurviveSavingAndKeepUnsetValuesUnset() {
        val rules = listOf(
            AppRule("a.b", "Game", profile = 3, gpuKhz = 850_000, blockMotion = true),
            AppRule("c.d", "Chat", proximity = 0, blockMic = true)
        )
        assertEquals(rules, AppRule.listFromJson(AppRule.listToJson(rules)))
        assertEquals(emptyList<AppRule>(), AppRule.listFromJson("not json"))
        assertTrue(AppRule("e.f", "Empty").isEmpty)
    }

    @Test
    fun storageWearReadsTheChipsSteps() {
        assertEquals("40–50% used", wearText("0x05\n"))
        assertEquals("0–10% used", wearText("0x01"))
        assertEquals("Past rated life", wearText("0x0b"))
        assertNull(wearText("0x00"))
        assertNull(wearText(null))
    }
}
