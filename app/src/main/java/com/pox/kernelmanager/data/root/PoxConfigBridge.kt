package com.pox.kernelmanager.data.root

import kotlinx.coroutines.Dispatchers
import android.os.SystemClock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Shared access to the kernel's aggregate configuration readout. */
object PoxConfigBridge {
    const val POX_CONFIG_PROC = "/proc/perfmgr/pox_config"
    const val POX_CONFIG_SYS = "/sys/kernel/pox_config"
    const val POX_CONFIG_PERSIST = "/data/adb/pox/pox_config.conf"

    private data class Snapshot(val values: Map<String, String>, val readAt: Long)

    private val readMutex = Mutex()
    private val generation = java.util.concurrent.atomic.AtomicLong()
    @Volatile private var snapshot: Snapshot? = null

    suspend fun readConfig(forceRefresh: Boolean = false): Map<String, String> = withContext(Dispatchers.IO) {
        readMutex.withLock {
            val now = SystemClock.elapsedRealtime()
            val current = snapshot
            if (!forceRefresh && current != null && now - current.readAt < 1_500L) {
                return@withLock current.values
            }

            val readGeneration = generation.get()
            val paths = listOf(POX_CONFIG_PROC, POX_CONFIG_SYS)
            val direct = paths.firstNotNullOfOrNull { path ->
                runCatching { File(path).readText().takeIf(String::isNotBlank) }.getOrNull()
            }
            val raw = direct ?: ShellUtils.batchRead(paths).let { values ->
                paths.firstNotNullOfOrNull { values[it]?.takeIf(String::isNotBlank) }
            }
            val values = raw?.let(::parseConfig).orEmpty()
            if (generation.get() == readGeneration) {
                snapshot = Snapshot(values, SystemClock.elapsedRealtime())
            }
            values
        }
    }

    /**
     * Parse key=value or key: value format lines
     */
    fun parseConfig(content: String): Map<String, String> {
        val map = HashMap<String, String>()
        content.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val sepIdx = trimmed.indexOfFirst { it == '=' || it == ':' }
            if (sepIdx > 0) {
                val key = trimmed.substring(0, sepIdx).trim()
                val value = trimmed.substring(sepIdx + 1).trim()
                if (key.isNotEmpty() && value.isNotEmpty()) {
                    map[key] = value
                }
            }
        }
        return map
    }

    /**
     * Write a single configuration key=value to the unified kernel config node.
     */
    suspend fun writeConfig(key: String, value: String): Boolean = withContext(Dispatchers.IO) {
        val payload = "$key=$value\n"
        writeRaw(payload).also { if (it) invalidateCache() }
    }

    /**
     * Send several configuration keys in a single write call.
     * Eliminates dozens of subshell invocations when applying profiles or batches.
     */
    suspend fun writeBatch(entries: Map<String, String>): Boolean = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext true
        val payload = buildString {
            for ((k, v) in entries) {
                append(k).append('=').append(v).append('\n')
            }
        }
        writeRaw(payload).also { if (it) invalidateCache() }
    }

    private suspend fun writeRaw(payload: String): Boolean {
        // 1. Try direct userspace write (mode 0666)
        try {
            val procFile = File(POX_CONFIG_PROC)
            if (procFile.exists() && procFile.canWrite()) {
                procFile.writeText(payload)
                return true
            }
        } catch (_: Exception) { }

        // 2. Try sysfs alias
        try {
            val sysFile = File(POX_CONFIG_SYS)
            if (sysFile.exists() && sysFile.canWrite()) {
                sysFile.writeText(payload)
                return true
            }
        } catch (_: Exception) { }

        // 3. Fallback to ShellUtils fastWrite
        if (ShellUtils.isRootAvailable()) {
            val res = ShellUtils.fastWrite(POX_CONFIG_PROC, payload)
            if (res) return true
            return ShellUtils.fastWrite(POX_CONFIG_SYS, payload)
        }

        return false
    }

    /**
     * Checks if the unified configuration node is supported on the active kernel.
     */
    suspend fun isSupported(): Boolean = withContext(Dispatchers.IO) {
        try {
            if (File(POX_CONFIG_PROC).exists() || File(POX_CONFIG_SYS).exists()) return@withContext true
        } catch (_: Exception) { }
        ShellUtils.fastRead(POX_CONFIG_PROC) != null || ShellUtils.fastRead(POX_CONFIG_SYS) != null
    }

    /**
     * Invalidate internal cache on demand
     */
    fun invalidateCache() {
        generation.incrementAndGet()
        snapshot = null
    }
}
