package com.pox.kernelmanager.data.repo

import com.pox.kernelmanager.data.root.ShellUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class OverclockLimits(val littleKhz: Int = 0, val bigKhz: Int = 0, val gpuKhz: Int = 0)

data class ClusterClocks(
    val choicesKhz: List<Int>,
    val effectiveKhz: Int?,
    val currentKhz: Int?
)

data class OverclockStatus(
    val requested: OverclockLimits,
    val little: ClusterClocks,
    val big: ClusterClocks,
    /** False on an older kernel, which takes CPU ceilings only. */
    val hasGpu: Boolean = false
) {
    /** GPU ceilings this kernel takes, 0 meaning stock. */
    val gpuChoicesKhz: List<Int>
        get() = if (hasGpu) listOf(0) + OverclockRepository.GPU_CHOICES_KHZ else listOf(0)

    /** The fastest point the kernel offers on each part. */
    val maxProfile: OverclockLimits
        get() = OverclockLimits(
            little.choicesKhz.lastOrNull() ?: 0,
            big.choicesKhz.lastOrNull() ?: 0,
            gpuChoicesKhz.last()
        )
}

object OverclockRepository {
    private const val node = "/sys/kernel/pox_overclock"
    /** Where an unrooted kernel takes the same request from this app alone. */
    private const val config = "/proc/perfmgr/pox_config"
    /** Steps of the kernel's GPU ladder; 900 MHz is MediaTek's own G95 point. */
    val GPU_CHOICES_KHZ = listOf(900_000, 950_000, 1_000_000, 1_050_000, 1_100_000)
    private const val littleStock = 2_000_000
    private const val bigStock = 2_050_000
    private const val cpuPath = "/sys/devices/system/cpu"

    suspend fun read(): OverclockStatus? {
        val fields = listOf("scaling_available_frequencies", "scaling_max_freq", "scaling_cur_freq", "cpuinfo_cur_freq")
        val paths = listOf(0, 6).flatMap { cpu -> fields.map { "$cpuPath/cpu$cpu/cpufreq/$it" } }
        var values = ShellUtils.batchRead(listOf(node) + paths)
        var raw = values[node]
        var requested = parseLimits(raw)
        if (requested == null) {
            VanillaControls.register()
            values = withContext(Dispatchers.IO) {
                (listOf(config) + paths).associateWith { runCatching { File(it).readText().trim() }.getOrDefault("") }
            }
            requested = parseConfig(values[config]) ?: return null
            raw = configLine(values[config])
        }
        fun cluster(cpu: Int, stockKhz: Int): ClusterClocks {
            val prefix = "$cpuPath/cpu$cpu/cpufreq"
            return ClusterClocks(
                choicesKhz = listOf(0) + values["$prefix/${fields[0]}"].orEmpty()
                    .split(Regex("\\s+")).mapNotNull(String::toIntOrNull)
                    .filter { it > stockKhz }.distinct().sorted(),
                effectiveKhz = values["$prefix/${fields[1]}"]?.toIntOrNull(),
                currentKhz = values["$prefix/${fields[3]}"]?.toIntOrNull()
                    ?: values["$prefix/${fields[2]}"]?.toIntOrNull()
            )
        }
        val hasGpu = raw?.trim()?.split(Regex("\\s+"))?.size == 3
        return OverclockStatus(requested, cluster(0, littleStock), cluster(6, bigStock), hasGpu)
    }

    internal fun parseLimits(raw: String?): OverclockLimits? {
        val parts = raw?.trim()?.split(Regex("\\s+")) ?: return null
        if (parts.size !in 2..3) return null
        val little = parts[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
        val big = parts[1].toIntOrNull()?.takeIf { it >= 0 } ?: return null
        val gpu = parts.getOrNull(2)?.let { it.toIntOrNull()?.takeIf { v -> v >= 0 } ?: return null } ?: 0
        return OverclockLimits(little, big, gpu)
    }

    private fun configLine(raw: String?): String? =
        raw?.lineSequence()?.firstOrNull { it.startsWith("overclock=") }?.substringAfter('=')

    internal fun parseConfig(raw: String?): OverclockLimits? = parseLimits(configLine(raw))

    private suspend fun write(limits: OverclockLimits, hasGpu: Boolean): Boolean {
        val value = "${limits.littleKhz} ${limits.bigKhz}" + if (hasGpu) " ${limits.gpuKhz}" else ""
        return ShellUtils.fastWrite(node, value) || withContext(Dispatchers.IO) {
            runCatching { File(config).writeText("overclock=$value\n") }.isSuccess
        }
    }

    suspend fun apply(limits: OverclockLimits): TuningApplyResult {
        val before = read() ?: return TuningApplyResult(false, "Overclock control is unavailable")
        if (limits.littleKhz !in before.little.choicesKhz || limits.bigKhz !in before.big.choicesKhz ||
            limits.gpuKhz !in before.gpuChoicesKhz
        ) {
            return TuningApplyResult(false, "The kernel does not expose those operating points")
        }
        if (!write(limits, before.hasGpu)) {
            return TuningApplyResult(false, "Kernel rejected the overclock profile")
        }
        val after = read()
        if (after?.requested != limits) {
            return TuningApplyResult(false, "Could not confirm the requested ceilings")
        }
        val capped = listOf(
            limits.littleKhz to after.little.effectiveKhz,
            limits.bigKhz to after.big.effectiveKhz
        ).any { (requested, effective) -> requested > 0 && effective != null && effective < requested }
        val message = when {
            limits == OverclockLimits() -> "Stock clocks restored"
            capped -> "Overclock is on. Heat or power saving is holding clocks lower right now."
            else -> "Overclock is on"
        }
        return TuningApplyResult(true, message)
    }
}
