package com.pox.kernelmanager.data.model

import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** The unrooted kernel accepts exactly these settings, so its table must match the app's list. */
class KernelTableTest {
    private val header = File("../../pox-begonia-kernel/drivers/misc/mediatek/performance/pox_tune_table.h")

    private fun quote(s: String) = "\"$s\""

    private fun table(): String = buildString {
        appendLine("/* Generated from pox-kernel-manager's Tunables.kt by KernelTableTest. */")
        appendLine("/* id, type, min, max, allowed words, nodes[, limit node, cluster] */")
        Tunables.all.forEach { t ->
            val (type, min, max, words) = when (val c = t.control) {
                is Control.Toggle -> Row("POX_WORD", 0, 0, "${c.on} ${c.off}")
                is Control.Number -> Row("POX_INT", c.min, c.max, "")
                // Lists the kernel offers itself: clocks are bounded numbers, governors fixed words.
                is Control.Choice -> when {
                    c.options.isNotEmpty() -> Row("POX_WORD", 0, 0, c.options.joinToString(" "))
                    c.optionsPath!!.endsWith("governors") -> Row("POX_WORD", 0, 0, "ondemand userspace powersave performance schedutil")
                    // 2.133 GHz is the overclock step; the kernel clamps to what is switched on.
                    else -> Row("POX_INT", 300000, 2500000, "")
                }
            }
            val nodes = (t.paths.map(::quote) + List(3 - t.paths.size) { "NULL" }).joinToString(", ")
            val options = (t.control as? Control.Choice)?.optionsPath?.let(::quote) ?: "NULL"
            val limit = t.limit?.let { ", ${quote(it.node)}, ${it.cluster}" }.orEmpty()
            appendLine("{ ${quote(t.id)}, $type, $min, $max, ${quote(words)}, $options, { $nodes }$limit },")
        }
    }

    private data class Row(val type: String, val min: Long, val max: Long, val words: String)

    @Test
    fun kernelTableMatches() {
        assumeTrue("kernel tree not next to the app", header.parentFile.isDirectory)
        if (System.getenv("POX_WRITE_TABLE") != null) header.writeText(table())
        assertEquals("run tests with POX_WRITE_TABLE=1 and rebuild the kernel", table(), header.readText())
    }
}
