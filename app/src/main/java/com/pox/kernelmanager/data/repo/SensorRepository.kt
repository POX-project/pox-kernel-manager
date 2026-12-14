package com.pox.kernelmanager.data.repo

import com.pox.kernelmanager.data.model.SensorSwitches
import com.pox.kernelmanager.data.root.ShellUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** The kernel's sensor switches, through root or through the unrooted config node. */
object SensorRepository {
    private const val node = "/sys/kernel/pox_sensors"
    private const val config = "/proc/perfmgr/pox_config"

    /** Null when this kernel has no sensor switches. */
    suspend fun read(): SensorSwitches? {
        SensorSwitches.parse(ShellUtils.fastRead(node))?.let { return it }
        VanillaControls.register()
        return withContext(Dispatchers.IO) {
            val line = runCatching { File(config).readLines() }.getOrDefault(emptyList())
                .firstOrNull { it.startsWith("sensors=") }
            SensorSwitches.parse(line?.substringAfter('='))
        }
    }

    suspend fun write(switches: SensorSwitches): Boolean {
        val value = switches.format()
        val sent = ShellUtils.fastWrite(node, value) { SensorSwitches.parse(it) == switches } ||
            withContext(Dispatchers.IO) { runCatching { File(config).writeText("sensors=$value\n") }.isSuccess }
        return sent && read() == switches
    }
}
