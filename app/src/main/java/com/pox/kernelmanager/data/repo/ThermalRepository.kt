package com.pox.kernelmanager.data.repo

import com.pox.kernelmanager.data.root.ShellUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The kernel's thermal throttling switch. It is off again after every restart. */
object ThermalRepository {
    private const val node = "/sys/kernel/pox_thermal_off"
    private const val config = "/proc/perfmgr/pox_config"

    /** True when throttling is off; null when this kernel has no switch. */
    suspend fun read(): Boolean? {
        parse(ShellUtils.fastRead(node))?.let { return it }
        VanillaControls.register()
        return withContext(Dispatchers.IO) {
            val line = runCatching { File(config).readLines() }.getOrDefault(emptyList())
                .firstOrNull { it.startsWith("thermal_off=") }
            parse(line?.substringAfter('='))
        }
    }

    suspend fun write(off: Boolean): Boolean {
        val value = if (off) "1" else "0"
        val sent = ShellUtils.fastWrite(node, value) ||
            withContext(Dispatchers.IO) { runCatching { File(config).writeText("thermal_off=$value\n") }.isSuccess }
        return sent && read() == off
    }

    internal fun parse(raw: String?): Boolean? = when (raw?.trim()) {
        "0" -> false
        "1" -> true
        else -> null
    }
}
