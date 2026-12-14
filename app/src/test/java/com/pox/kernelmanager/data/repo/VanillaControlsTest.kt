package com.pox.kernelmanager.data.repo

import org.junit.Assert.assertEquals
import org.junit.Test

class VanillaControlsTest {
    @Test
    fun keepsOnlySingleNumberValues() {
        val text = "gaming_mode=-1\nkprofiles_custom=500 20000\ncharge_watt=18\n\nnoise"
        assertEquals(mapOf("gaming_mode" to -1, "charge_watt" to 18), VanillaControls.parse(text))
    }
}
