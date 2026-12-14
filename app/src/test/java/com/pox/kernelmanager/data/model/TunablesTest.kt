package com.pox.kernelmanager.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TunablesTest {
    @Test
    fun listIsLargeAndUnambiguous() {
        val all = Tunables.all
        assertTrue("only ${all.size}", all.size >= 69)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(all.size, all.map { it.paths.first() }.toSet().size)
    }

    @Test
    fun nothingThatCanStrandThePhoneIsOffered() {
        val banned = listOf("panic", "sysrq", "/sys/power", "usbcore", "randomize_va_space", "kptr", "threads-max", "pid_max")
        Tunables.all.flatMap { it.paths }.forEach { path ->
            assertTrue(path, banned.none { it in path })
            assertTrue(path, listOf("/proc/sys/", "/sys/", "/dev/stune/", "/dev/cpuctl/", "/dev/cpuset/").any(path::startsWith))
        }
    }

    @Test
    fun valuesOutsideTheControlAreRefused() {
        val number = Control.Number(10, 20)
        assertTrue(number.accepts("15", emptyList()))
        assertFalse(number.accepts("21", emptyList()))
        assertFalse(number.accepts("15; reboot", emptyList()))
        assertFalse(Control.Toggle("Y", "N").accepts("1", emptyList()))
        assertFalse(Control.Choice().accepts("noop\nreboot", listOf("noop", "cfq")))
    }

    @Test
    fun bracketedNodesReportTheActiveValue() {
        assertEquals("lz4", parseNode("lzo [lz4] zstd\n"))
        assertEquals("60", parseNode("60\n"))
    }

    @Test
    fun unusedTwinSettingsAreHidden() {
        assertFalse(Control.Number(1, 60).inUse("0"))
        assertTrue(Control.Number(0, 3).inUse("0"))
        assertTrue(Control.Number(1, 60).inUse("20"))
    }
}
