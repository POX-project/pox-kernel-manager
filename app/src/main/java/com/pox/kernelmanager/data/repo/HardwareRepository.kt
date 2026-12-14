package com.pox.kernelmanager.data.repo

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.pox.kernelmanager.data.model.BuildChannel
import com.pox.kernelmanager.PoxApplication
import com.pox.kernelmanager.data.model.CpuCoreStat
import com.pox.kernelmanager.data.model.DeviceInfo
import com.pox.kernelmanager.data.model.HardwareStats
import com.pox.kernelmanager.data.root.KernelNodes
import com.pox.kernelmanager.data.root.PoxConfigBridge
import com.pox.kernelmanager.data.root.ShellUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

object HardwareRepository {

    suspend fun getDeviceInfo(): DeviceInfo = withContext(Dispatchers.IO) {
        val versionPath = "/proc/version"
        val releasePath = "/proc/sys/kernel/osrelease"
        val versions = ShellUtils.batchRead(listOf(versionPath, releasePath, KernelNodes.POX_BUILD_PROC))
        val procVersion = versions[versionPath]?.takeIf { it.isNotBlank() }
            ?: readDirect(versionPath) ?: System.getProperty("os.version").orEmpty()
        val utsRelease = versions[releasePath]?.takeIf { it.isNotBlank() }
            ?: readDirect(releasePath) ?: System.getProperty("os.version").orEmpty()

        val isPox = utsRelease.contains("Pox", ignoreCase = true) || procVersion.contains("Pox", ignoreCase = true)

        // Pox kernels expose variant/commit separately because UTS_RELEASE is
        // intentionally variant-free (always 4.14.357-Pox). Older builds did
        // encode the edition and commit in utsRelease, so keep that as a
        // fallback for devices that have not updated yet.
        val poxBuild = (versions[KernelNodes.POX_BUILD_PROC]?.takeIf { it.isNotBlank() }
            ?: readDirect(KernelNodes.POX_BUILD_PROC))
            ?.lineSequence()
            ?.mapNotNull { line ->
                val separator = line.indexOf('=')
                if (separator > 0) {
                    line.substring(0, separator) to line.substring(separator + 1).trim()
                } else {
                    null
                }
            }
            ?.toMap()
            .orEmpty()

        val legacyEdition = when {
            utsRelease.contains("Onyx-Sultan-APatch", true) -> "Onyx-Sultan-APatch"
            utsRelease.contains("Onyx-Sultan", true) -> "Onyx-Sultan"
            utsRelease.contains("Onyx-KSU-Next", true) -> "Onyx-KSU-Next"
            utsRelease.contains("Onyx-APatch", true) -> "Onyx-APatch"
            utsRelease.contains("Onyx", true) -> "Onyx"
            utsRelease.contains("Granite", true) -> "Granite"
            utsRelease.contains("Obsidian", true) -> "Obsidian"
            else -> if (isPox) "Pox Custom" else "Stock / Other"
        }

        val commitRegex = Regex("([a-f0-9]{7,12})")
        val edition = poxBuild["variant"].orEmpty().ifBlank { legacyEdition }
        val commit = poxBuild["commit"].orEmpty().ifBlank {
            commitRegex.find(utsRelease)?.value ?: ""
        }

        // One probe for the whole root state: provider, version and grant status come
// from the same snapshot instead of three independent round-trips.
        val rootEnv = ShellUtils.environment()
        val selinux = ShellUtils.detectSELinux()
        val noMount = ShellUtils.detectNoMount()

        val model = android.os.Build.MODEL ?: ""
        val deviceModel = if (model.isNotBlank()) model else "Redmi Note 8 Pro"
        val codename = (android.os.Build.DEVICE ?: "begonia").lowercase()
        val socName = "MediaTek MT6785 (Helio G90T)"
        val linuxVersion = parseLinuxVersion(procVersion, utsRelease)

        DeviceInfo(
            deviceModel = deviceModel,
            codename = codename,
            socName = socName,
            kernelRelease = utsRelease.ifEmpty { procVersion.take(40) },
            linuxVersion = linuxVersion,
            kernelEdition = edition,
            commitHash = commit,
            buildChannel = if (isPox) BuildChannel.kernelBadge(utsRelease, poxBuild["channel"]) else null,
            isPoxKernel = isPox,
            rootProvider = rootEnv.provider,
            rootProviderVersion = rootEnv.version,
            rootGranted = rootEnv.granted,
            selinuxStatus = selinux,
            noMountActive = noMount
        )
    }

    data class CpuTicks(val total: Long, val idle: Long) {
        fun usageSince(previous: CpuTicks): Int? {
            val elapsed = total - previous.total
            val idleElapsed = idle - previous.idle
            if (elapsed <= 0 || idleElapsed !in 0..elapsed) return null
            return ((elapsed - idleElapsed) * 100.0 / elapsed).toInt()
        }
    }

    internal fun parseCpuTicks(content: String?): CpuTicks? {
        val fields = content?.lineSequence()?.firstOrNull { it.startsWith("cpu ") }
            ?.trim()?.split(Regex("\\s+"))?.drop(1)?.take(8) ?: return null
        val values = fields.map { it.toLongOrNull() ?: return null }
        if (values.size < 4 || values.any { it < 0 }) return null
        return CpuTicks(values.sum(), values[3] + (values.getOrNull(4) ?: 0))
    }

    suspend fun getHardwareStats(
        onCpuTicks: (CpuTicks?) -> Int? = { null }
    ): HardwareStats = withContext(Dispatchers.IO) {
        // Collect telemetry using zero-overhead direct File reads; only unreadable nodes fallback to shell
        val statNodes = listOf(
            "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu1/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu2/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu3/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu4/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu5/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu6/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu7/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor",
            "/sys/kernel/ged/hal/current_freqency",
            "/sys/kernel/ged/hal/gpu_utilization",
            "/proc/meminfo",
            "/proc/stat",
            "/proc/pressure/memory",
            "/sys/devices/system/cpu/cpufreq/policy0/cpuinfo_min_freq",
            "/sys/devices/system/cpu/cpufreq/policy0/cpuinfo_max_freq",
            "/sys/devices/system/cpu/cpufreq/policy6/cpuinfo_min_freq",
            "/sys/devices/system/cpu/cpufreq/policy6/cpuinfo_max_freq",
            "/sys/block/zram0/mm_stat",
            "/sys/block/zram0/disksize"
        )
        val batch = HashMap<String, String>()
        val unreadable = mutableListOf<String>()

        for (node in statNodes) {
            val content = readDirect(node)
            if (content != null) {
                batch[node] = content
            } else {
                unreadable.add(node)
            }
        }

        if (unreadable.isNotEmpty() && ShellUtils.isRootAvailable()) {
            val shellBatch = ShellUtils.batchRead(unreadable)
            batch.putAll(shellBatch)
        }

        // 1. CPU Cores stats (Helio G90T Octa-Core: 0-5 Little A55, 6-7 Big A76)
        val cores = mutableListOf<CpuCoreStat>()
        for (i in 0 until 8) {
            val freqPath = "/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq"
            val curFreq = batch[freqPath]?.toIntOrNull()?.div(1000) ?: continue
            val policy = "/sys/devices/system/cpu/cpufreq/policy${if (i >= 6) 6 else 0}"
            val minFreq = batch["$policy/cpuinfo_min_freq"]?.toIntOrNull()?.div(1000) ?: 0
            val maxFreq = batch["$policy/cpuinfo_max_freq"]?.toIntOrNull()?.div(1000) ?: 0

            cores.add(
                CpuCoreStat(
                    coreId = i,
                    currentFreqMhz = curFreq,
                    minFreqMhz = minFreq,
                    maxFreqMhz = maxFreq,
                    isBigCore = (i >= 6)
                )
            )
        }

        val governor = batch["/sys/devices/system/cpu/cpu0/cpufreq/scaling_governor"] ?: "Unavailable"

        // 2. GPU Frequency & Load (MediaTek Mali-G76 MC4)
        val gpuFreqKhz = batch["/sys/kernel/ged/hal/current_freqency"]
            ?.trim()?.split(Regex("\\s+"))?.getOrNull(1)?.toLongOrNull()
        val gpuFreq = if (gpuFreqKhz != null) {
            (gpuFreqKhz / (if (gpuFreqKhz > 10000) 1000 else 1)).toInt()
        } else {
            0
        }

        val gpuLoadVal = batch["/sys/kernel/ged/hal/gpu_utilization"]
            ?.trim()?.split(Regex("\\s+"))?.firstOrNull()?.toIntOrNull()
        val gpuLoad = gpuLoadVal?.takeIf { it in 0..100 } ?: -1

        // 3. RAM & ZRAM (from /proc/meminfo)
        val meminfo = batch["/proc/meminfo"] ?: ""
        var ramTotal = 0L
        var ramFree = 0L
        var ramAvailable = 0L

        meminfo.lines().forEach { line ->
            when {
                line.startsWith("MemTotal:") -> ramTotal = parseKb(line)
                line.startsWith("MemFree:") -> ramFree = parseKb(line)
                line.startsWith("MemAvailable:") -> ramAvailable = parseKb(line)
            }
        }
        val ramUsed = if (ramAvailable > 0) ramTotal - ramAvailable else ramTotal - ramFree

        val mmStat = batch["/sys/block/zram0/mm_stat"]
            ?.trim()
            ?.split(Regex("\\s+"))
            .orEmpty()

        val zramDisksize = (batch["/sys/block/zram0/disksize"]?.toLongOrNull() ?: 0L) / (1024 * 1024)
        val zramOrig = mmStat.getOrNull(0)?.toLongOrNull() ?: 0L
        val zramUsed = mmStat.getOrNull(2)?.toLongOrNull() ?: 0L
        val zramRatio = if (zramUsed > 0) zramOrig.toFloat() / zramUsed.toFloat() else 1.0f
        val zramOrigMb = zramOrig / (1024 * 1024)
        val zramUsedMb = zramUsed / (1024 * 1024)

        // 4. Battery & Power Telemetry (Accurate Android BatteryManager + Intent + sysfs)
        var batCapacity = 78
        var batVoltageMv = 4148
        var batTempC = 25.0f
        var batStatus = "Charging (USB)"
        var batCurrentMa = 450

        // Single config query from kernel to eliminate polling lag
        val poxConfig = PoxConfigBridge.readConfig()

        try {
            val context = PoxApplication.instance
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val ifilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            val bIntent = context.registerReceiver(null, ifilter)

            // Real Battery Capacity
            val capacityFromBm = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            val levelFromIntent = bIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = bIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100

            batCapacity = when {
                capacityFromBm in 1..100 -> capacityFromBm
                levelFromIntent >= 0 && scale > 0 -> (levelFromIntent * 100) / scale
                else -> readDirect("/sys/class/power_supply/battery/capacity")?.toIntOrNull()
                    ?: ShellUtils.fastRead("/sys/class/power_supply/battery/capacity")?.toIntOrNull() ?: 78
            }

            // Real Battery Voltage
            val vExtra = bIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
            batVoltageMv = if (vExtra > 0) vExtra else {
                val rawV = readDirect("/sys/class/power_supply/battery/voltage_now")?.toIntOrNull()
                    ?: ShellUtils.fastRead("/sys/class/power_supply/battery/voltage_now")?.toIntOrNull() ?: 4148000
                if (rawV > 100000) rawV / 1000 else rawV
            }

            // Real Temperature
            val tExtra = bIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            batTempC = if (tExtra > 0) (tExtra / 10.0f) else {
                val rawT = readDirect("/sys/class/power_supply/battery/temp")?.toIntOrNull()
                    ?: ShellUtils.fastRead("/sys/class/power_supply/battery/temp")?.toIntOrNull() ?: 248
                rawT / 10.0f
            }

            // Real Charging Status & Source
            val statusInt = bIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val pluggedInt = bIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val isCharging = statusInt == BatteryManager.BATTERY_STATUS_CHARGING ||
                    statusInt == BatteryManager.BATTERY_STATUS_FULL

            // Health & Technology
            val healthInt = bIntent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN) ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
            val batHealth = when (healthInt) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
                else -> readDirect("/sys/class/power_supply/battery/health")
                    ?: ShellUtils.fastRead("/sys/class/power_supply/battery/health") ?: "Good"
            }

            val batTech = bIntent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
                ?: readDirect("/sys/class/power_supply/battery/technology")
                ?: ShellUtils.fastRead("/sys/class/power_supply/battery/technology")
                ?: "Li-poly"

            val fastChargeNode = poxConfig["fast_charge"]
                ?: readDirect(KernelNodes.FAST_CHARGE_PROC)
                ?: ShellUtils.fastRead(KernelNodes.FAST_CHARGE_PROC)
            val isFastCharge = fastChargeNode == "1" || (pluggedInt == BatteryManager.BATTERY_PLUGGED_AC && fastChargeNode != "0")

            val chargerSource = when {
                pluggedInt == BatteryManager.BATTERY_PLUGGED_AC -> if (isFastCharge) "AC · Fast charge enabled" else "AC charging"
                pluggedInt == BatteryManager.BATTERY_PLUGGED_USB -> "USB charging"
                pluggedInt == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Charging"
                isCharging -> "Charger Connected"
                else -> "Battery (Discharging)"
            }

            batStatus = when {
                statusInt == BatteryManager.BATTERY_STATUS_FULL -> "Full (100%)"
                isCharging -> chargerSource
                else -> "Discharging"
            }

            // Current & Wattage
            val currentUa = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: 0
            val effectiveUa = if (currentUa in -9_999_999..9_999_999 && currentUa != 0) {
                currentUa
            } else {
                readDirect("/sys/class/power_supply/battery/current_now")?.toIntOrNull()
                    ?: ShellUtils.fastRead("/sys/class/power_supply/battery/current_now")?.toIntOrNull() ?: 0
            }
            val rawMa = if (effectiveUa != 0 && abs(effectiveUa) < 10000000) {
                effectiveUa / 1000
            } else {
                if (isCharging) (if (isFastCharge) 2400 else 500) else -350
            }
            // Normalize sign: positive when charging, negative when discharging
            batCurrentMa = if (isCharging) abs(rawMa) else -abs(rawMa)
        } catch (_: Exception) { }

        val wattage = (batVoltageMv * abs(batCurrentMa)) / 1000000f
        val bypassMode = (poxConfig["battery_bypass"] == "1") ||
            (readDirect(KernelNodes.BATTERY_BYPASS_PROC) == "1") ||
            (readDirect(KernelNodes.BATTERY_BYPASS_SYS) == "1")

        val kernelBatStatus = readDirect(KernelNodes.BATTERY_STATUS_PROC)
            ?: readDirect(KernelNodes.BATTERY_STATUS_SYS)
            ?: (if (bypassMode) "BYPASS" else null)
        val finalBatStatus = if (!kernelBatStatus.isNullOrBlank()) {
            when {
                kernelBatStatus.contains("BYPASS", true) -> "Direct Bypass (Idle on Charger)"
                kernelBatStatus.contains("LIMIT", true) -> "Charge Limit Cap Reached"
                kernelBatStatus.contains("THERMAL", true) -> "Thermal Guard Active"
                else -> batStatus
            }
        } else batStatus

        val chargeLimitCap = poxConfig["battery_limit"]?.toIntOrNull()
            ?: readDirect(KernelNodes.BATTERY_LIMIT_PROC)?.toIntOrNull()
            ?: readDirect(KernelNodes.BATTERY_LIMIT_SYS)?.toIntOrNull()
            ?: 100

        val designCapacity = (readDirect("/sys/class/power_supply/battery/charge_full_design")?.toIntOrNull()
            ?: 4500000) / 1000
        val estimatedCapacity = (readDirect("/sys/class/power_supply/battery/charge_full")?.toIntOrNull()
            ?: 4385000) / 1000

        HardwareStats(
            cpuCores = cores,
            cpuGovernor = governor,
            gpuFreqMhz = gpuFreq,
            gpuLoadPercent = gpuLoad,
            cpuUsagePercent = onCpuTicks(parseCpuTicks(batch["/proc/stat"])),
            memoryPressurePercent = batch["/proc/pressure/memory"]?.lineSequence()
                ?.firstOrNull { it.startsWith("some ") }?.substringAfter("avg10=", "")
                ?.substringBefore(' ')?.toFloatOrNull(),
            ramTotalMb = ramTotal / 1024,
            ramUsedMb = ramUsed / 1024,
            ramFreeMb = ramAvailable / 1024,
            zramTotalMb = zramDisksize,
            zramUsedMb = zramUsedMb,
            zramCompRatio = zramRatio,
            batteryLevel = batCapacity,
            batteryVoltageMv = batVoltageMv,
            batteryCurrentMa = batCurrentMa,
            batteryWattageW = wattage,
            batteryTempC = batTempC,
            batteryStatus = finalBatStatus,
            isBypassActive = bypassMode,
            chargerSource = if (batStatus.contains("Discharging")) "Battery" else batStatus,
            isCharging = batCurrentMa > 0 || batStatus.contains("Charging", true) || batStatus.contains("Full", true),
            isFastCharging = batStatus.contains("Fast", true),
            batteryHealth = "Good",
            batteryTechnology = "Li-poly",
            chargeLimitPercent = chargeLimitCap,
            designCapacityMah = designCapacity,
            estimatedCapacityMah = estimatedCapacity,
            chargeRateMaPerHr = abs(batCurrentMa)
        )
    }

    internal fun parseLinuxVersion(procVersion: String, utsRelease: String): String {
        val version = Regex("Linux version (\\d+\\.\\d+\\.\\d+)").find(procVersion)?.groupValues?.get(1)
            ?: Regex("^(\\d+\\.\\d+\\.\\d+)").find(procVersion.trim())?.groupValues?.get(1)
            ?: Regex("^(\\d+\\.\\d+\\.\\d+)").find(utsRelease.trim())?.groupValues?.get(1)
            ?: "4.14.357"
        return "Linux $version"
    }

    private fun parseKb(line: String): Long {
        val parts = line.split("\\s+".toRegex())
        return parts.getOrNull(1)?.toLongOrNull() ?: 0L
    }

    private fun readDirect(path: String): String? {
        return try {
            val file = File(path)
            if (file.exists() && file.canRead()) {
                file.readText().trim()
            } else null
        } catch (_: Exception) {
            null
        }
    }
}
