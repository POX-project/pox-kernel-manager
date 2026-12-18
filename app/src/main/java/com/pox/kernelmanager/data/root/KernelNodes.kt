package com.pox.kernelmanager.data.root

import android.os.SystemClock
import com.pox.kernelmanager.data.model.TuningFeature
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Tuning node map for `POX-project/pox-begonia-kernel`, read from the source at
 * 8ca0974 (defconfigs `begonia_user_defconfig` and `begonia_apatch_defconfig`).
 *
 * None of the tuning paths this app originally shipped exist in this kernel.
 * A full-tree grep across `drivers/` and `include/` (41,650 files) returns zero
 * hits for `gaming_mode`, `battery_protection`, `xswapd`, `dyn_fsync`,
 * `true_tone`, `vibrator_strength`, `nomount` or `double_click`, so every write
 * to them was guaranteed to be rejected.
 *
 * What the kernel does export is MediaTek's perfmgr. It is built
 * unconditionally — `drivers/misc/mediatek/performance/Makefile` uses
 * `obj-y += perfmgr_main.o`, there is no `CONFIG_MTK_PERFMGR` symbol at all —
 * and `perfmgr_main.c:104-107` calls `init_tchbst()`, `init_boostctrl()` and
 * `syslimiter_init()` under `CONFIG_MTK_BASE_POWER`, which the defconfig sets to
 * `y`. So `/proc/perfmgr` and its children are real.
 *
 * The one exception is kernel touch boost: both defconfigs carry
 * `# CONFIG_MTK_PERFMGR_TOUCH_BOOST is not set`, and `tchbst_main.c` only calls
 * `init_ktch()` under that config. `/proc/perfmgr/tchbst/kernel/tb_enable` is
 * therefore **not** built. Touch boost must go through the FPSGO user node
 * instead, which is present because `CONFIG_MTK_FPSGO_V3=y`.
 */
object KernelNodes {

    // ---- perfmgr: boost control (eas_ctrl.c, clamp -100..100) ----

    /** Foreground EAS boost. Read/write, signed int, clamped by the kernel. */
    const val BOOST_FG = "/proc/perfmgr/boost_ctrl/eas_ctrl/perfserv_fg_boost"

    /** Background EAS boost. */
    const val BOOST_BG = "/proc/perfmgr/boost_ctrl/eas_ctrl/perfserv_bg_boost"

    /** Top-app EAS boost. */
    const val BOOST_TA = "/proc/perfmgr/boost_ctrl/eas_ctrl/perfserv_ta_boost"

    /** Currently applied foreground boost (read-only). */
    const val CURRENT_BOOST_FG = "/proc/perfmgr/boost_ctrl/eas_ctrl/current_fg_boost"

    /** Pre-emptively clamp the big cluster. 0-100. */
    const val BOOT_BOOST = "/proc/perfmgr/boost_ctrl/eas_ctrl/boot_boost"

    /** Highest OPP to raise to on touch, 0-15 (utch.c validates this range). */
    const val UCLAMP_MIN_FG = "/proc/perfmgr/boost_ctrl/eas_ctrl/perfserv_uclamp_min"

    // ---- perfmgr: FPSGO v3 user touch (utch.c, mode 0664) ----

    /**
     * Command interface: `"<cmd> <arg1> [arg2]"`.
     *
     * Valid commands are `enable`, `eas_boost`, `touch_opp`, `cluster_opp`,
     * `duration`, `active_time`, `time_to_last_touch` and `deboost_when_render`.
     * Reading it back returns a status dump, not the value, so writes must supply
     * their own verification predicate.
     */
    const val USRTCH = "/proc/perfmgr/tchbst/user/usrtch"

    /** Human-readable dump of the above; read-only. */
    const val USRTCH_DEBUG = "/proc/perfmgr/tchbst/user/usrdebug"

    // ---- perfmgr: FPS cap (syslimiter.c, MHz) ----

    const val FPS_60 = "/proc/perfmgr/syslimiter/syslimiter_fps_60"
    const val FPS_90 = "/proc/perfmgr/syslimiter/syslimiter_fps_90"
    const val FPS_120 = "/proc/perfmgr/syslimiter/syslimiter_fps_120"
    const val FPS_144 = "/proc/perfmgr/syslimiter/syslimiter_fps_144"

    /** Set non-zero to bypass the limiter entirely. */
    const val FPS_FORCE_DISABLE = "/proc/perfmgr/syslimiter/syslimiter_force_disable"

    /** Percent of frames allowed to exceed the limit. */
    const val FPS_TOLERANCE = "/proc/perfmgr/syslimiter/syslimiter_tolerance_percent"

    // ---- perfmgr: ioctl surfaces (perf_ioctl.c, mode 0664) ----

    const val PERF_IOCTL = "/proc/perfmgr/perf_ioctl"
    const val EARA_IOCTL = "/proc/perfmgr/eara_ioctl"

    const val GAMING_MODE_PROC = "/proc/perfmgr/gaming_mode"
    const val GAMING_MODE_SYS = "/sys/kernel/gaming_mode"
    /** Variant/commit metadata; UTS_RELEASE is always 4.14.357-Pox. */
    const val POX_BUILD_PROC = "/proc/perfmgr/pox_build"
    const val KPROFILES_MODE = "/sys/kernel/kprofiles/kp_mode"
    const val KPROFILES_AUTO = "/sys/kernel/kprofiles/auto_kp"
    const val KPROFILES_CUSTOM_SYS = "/sys/kernel/kprofiles/custom_params"
    const val KPROFILES_CUSTOM_PROC = "/proc/perfmgr/kprofiles_custom"

    const val HEALTH_CALIBRATION_PROC = "/proc/perfmgr/health_calibration"
    const val HEALTH_CALIBRATION_SYS = "/sys/kernel/health_calibration"
    const val OPP_VOLTAGE_GUARD_PROC = "/proc/perfmgr/opp_voltage_guard"
    const val OPP_VOLTAGE_GUARD_SYS = "/sys/kernel/opp_voltage_guard"
    const val HEALTH_STATUS_PROC = "/proc/perfmgr/health_status"
    const val BATTERY_ESR_PROC = "/proc/perfmgr/battery_esr_mohm"
    const val BATTERY_ESR_SYS = "/sys/kernel/battery_esr_mohm"
    const val OPP_SAG_CEILING_PROC = "/proc/perfmgr/opp_sag_ceiling"
    const val OPP_SAG_CEILING_SYS = "/sys/kernel/opp_sag_ceiling"
    const val THERMAL_GRADIENT_PROC = "/proc/perfmgr/thermal_gradient"
    const val THERMAL_GRADIENT_SYS = "/sys/kernel/thermal_gradient"

    const val SCHED_BORE_PROC = "/proc/perfmgr/sched_bore"
    const val SCHED_BORE_SYS = "/sys/kernel/sched_bore"
    const val SCHED_BURST_PENALTY_SCALE = "/sys/kernel/sched_burst_penalty_scale"
    const val SCHED_BURST_PENALTY_OFFSET = "/sys/kernel/sched_burst_penalty_offset"
    const val SCHED_BURST_INHERIT_TYPE = "/sys/kernel/sched_burst_inherit_type"
    const val SCHED_BURST_CACHE_LIFETIME = "/sys/kernel/sched_burst_cache_lifetime"

    const val FAST_CHARGE_PROC = "/proc/perfmgr/fast_charge"
    const val CHARGE_WATT_PROC = "/proc/perfmgr/charge_watt"
    const val PD_MIN_WATT_PROC = "/proc/perfmgr/pd_min_watt"
    const val PD_MAX_WATT_PROC = "/proc/perfmgr/pd_max_watt"
    const val CHARGE_MODE_PROC = "/proc/perfmgr/charge_mode"
    const val FIXED_AICR_MA_PROC = "/proc/perfmgr/fixed_aicr_ma"
    const val FIXED_ICHG_MA_PROC = "/proc/perfmgr/fixed_ichg_ma"
    const val BATTERY_BYPASS_PROC = "/proc/perfmgr/battery_bypass"
    const val BATTERY_BYPASS_SYS = "/sys/kernel/battery_protection/bypass_mode"

    const val BATTERY_LIMIT_PROC = "/proc/perfmgr/battery_limit"
    const val BATTERY_LIMIT_SYS = "/sys/kernel/battery_protection/charge_limit"
    const val BATTERY_STATUS_PROC = "/proc/perfmgr/battery_status"
    const val BATTERY_STATUS_SYS = "/sys/kernel/battery_protection/status"

    const val THERMAL_GUARD_SYS = "/sys/kernel/battery_protection/thermal_guard"
    const val TEMP_LIMIT_SYS = "/sys/kernel/battery_protection/temp_limit"

    const val TOUCH_GAME_MODE_PROC = "/proc/perfmgr/touch_game_mode"
    const val TOUCH_SENSITIVITY_PROC = "/proc/perfmgr/touch_sensitivity"

    const val HEADPHONE_GAIN_PROC = "/proc/perfmgr/headphone_gain"
    const val MIC_GAIN_PROC = "/proc/perfmgr/mic_gain"
    const val ACTIVE_MIC_PROC = "/proc/perfmgr/active_mic"
    const val ACTIVE_MIC_SYS = "/sys/kernel/sound_control/active_mic"

    const val WAKELOCK_BLOCKER_PROC = "/proc/perfmgr/wakelock_blocker"
    const val DT2W_PROC = "/proc/perfmgr/dt2w"
    const val DT2W_ANDROID_TOUCH = "/sys/android_touch/doubletap2wake"
    const val TRUE_TONE_PROC = "/proc/perfmgr/true_tone"
    const val TRUE_TONE_SYS = "/sys/kernel/true_tone"
    const val COLOR_REFERENCE_PROC = "/proc/perfmgr/color_reference"
    const val COLOR_REFERENCE_SYS = "/sys/kernel/color_reference"
    const val COLOR_MODE_PROC = "/proc/perfmgr/color_mode"
    const val COLOR_MODE_SYS = "/sys/kernel/color_mode"
    const val COLOR_CUSTOM_PROC = "/proc/perfmgr/color_custom"
    const val COLOR_CUSTOM_SYS = "/sys/kernel/color_custom"
    const val HBM_MODE_PROC = "/proc/perfmgr/hbm_mode"
    const val TORCH_BRIGHTNESS_PROC = "/proc/perfmgr/torch_brightness"
    const val TORCH_BRIGHTNESS_SYS = "/sys/kernel/torch_brightness"
    const val POX_CONFIG_PROC = "/proc/perfmgr/pox_config"
    const val POX_CONFIG_SYS = "/sys/kernel/pox_config"

    const val CAMERA_4K60_PROC = "/proc/perfmgr/camera_4k60"
    const val CAMERA_4K60_SYS = "/sys/kernel/camera_4k60"
    const val CAMERA_SLOG3_PROC = "/proc/perfmgr/slog3"
    const val CAMERA_SLOG3_SYS = "/sys/kernel/slog3"
    const val CAMERA_LOG_PROC = "/proc/perfmgr/camera_log"
    const val CAMERA_LOG_SYS = "/sys/kernel/camera_log"

    const val WQ_POWER_EFFICIENT = "/sys/module/workqueue/parameters/power_efficient"

    const val TCP_CONGESTION_CONTROL = "/proc/sys/net/ipv4/tcp_congestion_control"
    const val TCP_AVAILABLE_CONGESTION = "/proc/sys/net/ipv4/tcp_available_congestion_control"

    const val SCHED_WALT_CPU_UTIL = "/proc/sys/kernel/sched_use_walt_cpu_util"
    const val SCHED_WALT_TASK_UTIL = "/proc/sys/kernel/sched_use_walt_task_util"
    const val SCHED_CSTATE_AWARE = "/proc/sys/kernel/sched_cstate_aware"

    const val VM_SWAPPINESS = "/proc/sys/vm/swappiness"
    const val VM_VFS_CACHE_PRESSURE = "/proc/sys/vm/vfs_cache_pressure"

    const val VIBRATOR_STRENGTH_PROC = "/proc/perfmgr/vibrator_strength"
    const val VIBRATOR_VMAX = "/sys/devices/platform/odm/odm:vibrator@0/leds/vibrator/vmax"

    const val DYNAMIC_FSYNC_PROC = "/proc/perfmgr/dynamic_fsync"
    const val DRIVEDROID_CDROM_PROC = "/proc/perfmgr/usb_cdrom"
    const val DRIVEDROID_CDROM_SYS = "/sys/kernel/usb_cdrom"
    const val DRIVEDROID_LUN0_SYS = "/sys/devices/platform/mt_usb/gadget/lun0/cdrom"
    const val PROFILE_PROC = "/proc/perfmgr/profile"

    /**
     * Stock zram statistics.
     *
     * `drivers/block/zram/zram_drv.c` exposes `mm_stat`, not the vendor
     * `mem_used_total` / `orig_data_size` files this app was reading. Fields are
     * space separated, in order: orig_data_size, compr_data_size,
     * mem_used_total, mem_limit, max_used_pages, same_pages, pages_compacted,
     * huge_pages — all in bytes.
     */
    const val ZRAM_MM_STAT = "/sys/block/zram0/mm_stat"

    const val ZRAM_DISKSIZE = "/sys/block/zram0/disksize"
    const val ZRAM_COMP_ALGORITHM = "/sys/block/zram0/comp_algorithm"

    /** Generic block queue attributes; the queue name must be discovered. */
    const val SYS_BLOCK = "/sys/block"

    /** Standard cpufreq attributes; the cpu index must be discovered. */
    const val CPUFREQ = "/sys/devices/system/cpu"

    // ---- Runtime discovery helpers ----

    /**
     * Block queues that exist, e.g. `["/sys/block/sda", "/sys/block/zram0"]`.
     *
     * begonia is UFS, so the queue is `sda` — but the name is read back rather
     * than assumed, because a different storage layout would break every
     * hardcoded path the app used to carry.
     */
    suspend fun blockDevices(): List<String> {
        val result = ShellUtils.runCommand("ls /sys/block 2>/dev/null")
        if (!result.isSuccess) return emptyList()
        return result.output.map { it.trim() }.filter { it.isNotEmpty() }.map { "/sys/block/$it" }
    }

    /** CPUs that expose a cpufreq policy, e.g. `["cpu0", "cpu6", ...]`. */
    suspend fun cpufreqPolicies(): List<String> {
        val result = ShellUtils.runCommand(
            "ls /sys/devices/system/cpu/cpu[0-9]*/cpufreq 2>/dev/null"
        )
        if (!result.isSuccess) return emptyList()
        return result.output
            .map { it.trim() }
            .filter { it.endsWith("/cpufreq") }
            .map { it.removeSuffix("/cpufreq") }
    }

    /**
     * Parse a sysfs scheduler or governor list.
     *
     * `queue/scheduler` reads `[deadline] kyber none` and `scaling_governor` reads
     * `schedutil`, so both go through the bracket-aware parser.
     */
    fun parseSelection(raw: String): Pair<String, List<String>> {
        val options = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val active = options.firstOrNull { it.startsWith("[") && it.endsWith("]") }
            ?.removePrefix("[")?.removeSuffix("]")
        return (active ?: "") to options.map { it.trim('[', ']') }.distinct()
    }

    /**
     * Extract `key: <int>` from a multi-line proc status dump.
     *
     * several perfmgr nodes (gaming_mode, color_mode, hbm_mode) print
     * `key: value` plus extra status lines, so `trim().toIntOrNull()` on the
     * whole dump never parses. Match the labelled line instead.
     */
    fun parseKeyedInt(raw: String, key: String): Int? {
        if (raw.isBlank()) return null
        return Regex("(?m)^\\s*${Regex.escape(key)}:\\s*(-?\\d+)\\s*$")
            .find(raw)?.groupValues?.get(1)?.toIntOrNull()
    }

    /**
     * Every node this build probes, in the order it is checked.
     *
     * Surfaced through the diagnostics screen so a device report shows what is
     * really there rather than an inferred support matrix.
     */
    fun probedNodes(): List<String> = listOf(
        GAMING_MODE_PROC,
        GAMING_MODE_SYS,
        FAST_CHARGE_PROC,
        CHARGE_WATT_PROC,
        PD_MIN_WATT_PROC,
        PD_MAX_WATT_PROC,
        CHARGE_MODE_PROC,
        FIXED_AICR_MA_PROC,
        FIXED_ICHG_MA_PROC,
        BATTERY_BYPASS_PROC,
        BATTERY_BYPASS_SYS,
        BATTERY_LIMIT_PROC,
        BATTERY_LIMIT_SYS,
        BATTERY_STATUS_PROC,
        THERMAL_GUARD_SYS,
        TEMP_LIMIT_SYS,
        OPP_VOLTAGE_GUARD_PROC,
        OPP_VOLTAGE_GUARD_SYS,
        TOUCH_GAME_MODE_PROC,
        TOUCH_SENSITIVITY_PROC,
        HEADPHONE_GAIN_PROC,
        MIC_GAIN_PROC,
        ACTIVE_MIC_PROC,
        ACTIVE_MIC_SYS,
        WAKELOCK_BLOCKER_PROC,
        DT2W_PROC,
        DT2W_ANDROID_TOUCH,
        TRUE_TONE_PROC,
        TRUE_TONE_SYS,
        COLOR_REFERENCE_PROC,
        COLOR_REFERENCE_SYS,
        COLOR_MODE_PROC,
        COLOR_MODE_SYS,
        COLOR_CUSTOM_PROC,
        COLOR_CUSTOM_SYS,
        HBM_MODE_PROC,
        TORCH_BRIGHTNESS_PROC,
        POX_CONFIG_PROC,
        POX_CONFIG_SYS,
        CAMERA_4K60_PROC,
        CAMERA_SLOG3_PROC,
        CAMERA_LOG_PROC,
        WQ_POWER_EFFICIENT,
        TCP_CONGESTION_CONTROL,
        SCHED_WALT_CPU_UTIL,
        SCHED_WALT_TASK_UTIL,
        SCHED_CSTATE_AWARE,
        VM_SWAPPINESS,
        VIBRATOR_STRENGTH_PROC,
        DYNAMIC_FSYNC_PROC,
        DRIVEDROID_CDROM_PROC,
        DRIVEDROID_CDROM_SYS,
        DRIVEDROID_LUN0_SYS,
        SCHED_BURST_PENALTY_OFFSET,
        SCHED_BURST_INHERIT_TYPE,
        BOOST_FG,
        USRTCH,
        FPS_144,
        FPS_FORCE_DISABLE,
        PERF_IOCTL,
        PROFILE_PROC,
        "/sys/kernel/xswapd/enabled",
        "/sys/kernel/xswapd/trigger",
        "/sys/kernel/xswapd/status",
        "/dev/memcg/memory.xswapd.enable",
        "/sys/block/zram0/disksize",
        "/sys/block/zram0/mm_stat"
    )

    /**
     * Render a sysfs selection list with [target] bracketed.
     *
     * The kernel expects the whole list back with the new entry marked, which is
     * why writing a bare scheduler name fails: it would leave the list malformed.
     */
    fun renderSelection(options: List<String>, target: String): String? {
        if (options.isEmpty() || options.none { it == target }) return null
        return options.joinToString(" ") { if (it == target) "[$it]" else it }
    }

    private const val PROBE_TTL_MS = 30_000L

    private val probeMutex = Mutex()

    private class Cache(val support: Map<TuningFeature, Boolean>, val createdAt: Long)

    @Volatile
    private var cached: Cache? = null

    /**
     * Which tuning features this kernel actually implements.
     *
     * Probed rather than assumed, because POX ships several editions and a
     * defconfig can change what gets built.
     */
    suspend fun support(): Map<TuningFeature, Boolean> = withContext(Dispatchers.IO) {
        probeMutex.withLock {
            val now = SystemClock.elapsedRealtime()
            cached?.let { if (now - it.createdAt < PROBE_TTL_MS) return@withLock it.support }
            val fresh = probe()
            cached = Cache(fresh, now)
            fresh
        }
    }

    private suspend fun probe(): Map<TuningFeature, Boolean> {
        // Root is a precondition for every probe below. Without it libsu silently
        // falls back to a plain non-root `sh`, every `test -w` fails, and the UI
        // blames the kernel for a problem that is really "this app is not rooted".
        // Check once up front so that case is reported honestly and cheaply.
        if (!ShellUtils.isRootAvailable()) {
            return TuningFeature.entries.associateWith { false }
        }

        val allCandidates = mutableListOf(
            TOUCH_GAME_MODE_PROC, USRTCH, "/proc/perfmgr/tchbst/kernel/tb_enable",
            TOUCH_SENSITIVITY_PROC, GAMING_MODE_PROC, GAMING_MODE_SYS, BOOST_FG,
            FPS_144, DYNAMIC_FSYNC_PROC,
            DRIVEDROID_CDROM_PROC, DRIVEDROID_CDROM_SYS, DRIVEDROID_LUN0_SYS,
            "/dev/memcg/memory.xswapd.enable", FAST_CHARGE_PROC,
            BATTERY_BYPASS_PROC, BATTERY_BYPASS_SYS,
            BATTERY_LIMIT_PROC, BATTERY_LIMIT_SYS,
            THERMAL_GUARD_SYS, DT2W_PROC, DT2W_ANDROID_TOUCH,
            TRUE_TONE_PROC, TRUE_TONE_SYS, COLOR_REFERENCE_PROC, COLOR_REFERENCE_SYS,
            COLOR_MODE_PROC, COLOR_CUSTOM_PROC, COLOR_CUSTOM_SYS, HBM_MODE_PROC,
            HEADPHONE_GAIN_PROC, MIC_GAIN_PROC, ACTIVE_MIC_PROC, ACTIVE_MIC_SYS,
            VIBRATOR_STRENGTH_PROC, VIBRATOR_VMAX, WAKELOCK_BLOCKER_PROC,
            CAMERA_4K60_PROC, CAMERA_4K60_SYS, CAMERA_SLOG3_PROC, CAMERA_SLOG3_SYS,
            CAMERA_LOG_PROC, CAMERA_LOG_SYS,
            TORCH_BRIGHTNESS_PROC, TORCH_BRIGHTNESS_SYS, WQ_POWER_EFFICIENT,
            TCP_CONGESTION_CONTROL, SCHED_WALT_CPU_UTIL, SCHED_WALT_TASK_UTIL,
            SCHED_CSTATE_AWARE, VM_SWAPPINESS, KPROFILES_MODE,
            HEALTH_CALIBRATION_PROC, HEALTH_CALIBRATION_SYS, HEALTH_STATUS_PROC,
            OPP_VOLTAGE_GUARD_PROC, OPP_VOLTAGE_GUARD_SYS,
            BATTERY_ESR_PROC, BATTERY_ESR_SYS, OPP_SAG_CEILING_PROC, OPP_SAG_CEILING_SYS,
            THERMAL_GRADIENT_PROC, THERMAL_GRADIENT_SYS,
            SCHED_BORE_PROC, SCHED_BORE_SYS, "/sys/block/zram0/disksize"
        )
        blockDevices().forEach { allCandidates.add("$it/queue/read_ahead_kb") }
        cpufreqPolicies().forEach { allCandidates.add("$it/cpufreq/scaling_governor") }

        val writableSet = ShellUtils.batchCheckWritable(allCandidates)
        val writable: (String) -> Boolean = { it in writableSet }

        val touchBoost = writable(TOUCH_GAME_MODE_PROC) || writable(USRTCH) || writable("/proc/perfmgr/tchbst/kernel/tb_enable")
        val touchSensitivity = writable(TOUCH_SENSITIVITY_PROC)
        val perfBoost = writable(GAMING_MODE_PROC) || writable(GAMING_MODE_SYS) || writable(BOOST_FG)
        val fpsCap = writable(FPS_144)

        val dynFsync = writable(DYNAMIC_FSYNC_PROC)
        val driveDroid = writable(DRIVEDROID_CDROM_PROC) || writable(DRIVEDROID_CDROM_SYS) || writable(DRIVEDROID_LUN0_SYS)
        val xswapd = writable("/sys/kernel/xswapd/enabled") || writable("/sys/kernel/xswapd/trigger") || writable("/dev/memcg/memory.xswapd.enable")

        val fastCharge = writable(FAST_CHARGE_PROC)
        val bypassCharging = writable(BATTERY_BYPASS_PROC) || writable(BATTERY_BYPASS_SYS)
        val chargeLimit = writable(BATTERY_LIMIT_PROC) || writable(BATTERY_LIMIT_SYS)
        val thermalGuard = writable(THERMAL_GUARD_SYS)
        val dt2w = writable(DT2W_PROC) || writable(DT2W_ANDROID_TOUCH)
        val trueTone = writable(TRUE_TONE_PROC) || writable(TRUE_TONE_SYS) ||
            writable(COLOR_REFERENCE_PROC) || writable(COLOR_REFERENCE_SYS)
        val colorMode = writable(COLOR_MODE_PROC) || writable(COLOR_CUSTOM_PROC) || writable(COLOR_CUSTOM_SYS)
        val hbmMode = writable(HBM_MODE_PROC)
        val headphoneGain = writable(HEADPHONE_GAIN_PROC)
        val micGain = writable(MIC_GAIN_PROC)
        val activeMic = writable(ACTIVE_MIC_PROC) || writable(ACTIVE_MIC_SYS)
        val vibrator = writable(VIBRATOR_STRENGTH_PROC) || writable(VIBRATOR_VMAX)
        val wakelockBlocker = writable(WAKELOCK_BLOCKER_PROC)

        val camera4k60 = writable(CAMERA_4K60_PROC) || writable(CAMERA_4K60_SYS)
        val cameraSlog3 = writable(CAMERA_SLOG3_PROC) || writable(CAMERA_SLOG3_SYS) ||
            writable(CAMERA_LOG_PROC) || writable(CAMERA_LOG_SYS)
        val torch = writable(TORCH_BRIGHTNESS_PROC) || writable(TORCH_BRIGHTNESS_SYS)
        val wqPower = writable(WQ_POWER_EFFICIENT)
        val tcpCong = writable(TCP_CONGESTION_CONTROL)
        val ttl64 = ShellUtils.runCommand("iptables -t mangle -L POSTROUTING -n 2>/dev/null").isSuccess
        val waltCpu = writable(SCHED_WALT_CPU_UTIL)
        val waltTask = writable(SCHED_WALT_TASK_UTIL)
        val cstate = writable(SCHED_CSTATE_AWARE)
        val swappiness = writable(VM_SWAPPINESS)

        val kprofiles = writable(KPROFILES_MODE) || writable(GAMING_MODE_PROC) || writable(GAMING_MODE_SYS)
        val healthCalibration = writable(HEALTH_CALIBRATION_PROC) || writable(HEALTH_CALIBRATION_SYS) || writable(HEALTH_STATUS_PROC)
        val oppGuard = writable(OPP_VOLTAGE_GUARD_PROC) || writable(OPP_VOLTAGE_GUARD_SYS)
        val schedBore = writable(SCHED_BORE_PROC) || writable(SCHED_BORE_SYS)

        var blockQueue: String? = null
        for (queue in blockDevices()) {
            if (writable("$queue/queue/read_ahead_kb")) {
                blockQueue = queue
                break
            }
        }

        var cpuPolicy: String? = null
        for (policy in cpufreqPolicies()) {
            if (writable("$policy/cpufreq/scaling_governor")) {
                cpuPolicy = policy
                break
            }
        }

        return mapOf(
            TuningFeature.GAMING_MODE to (perfBoost || touchBoost),
            TuningFeature.KPROFILES to kprofiles,
            TuningFeature.PHONE_HEALTH_CALIBRATION to (healthCalibration || oppGuard),
            TuningFeature.BORE_SCHEDULER to schedBore,
            TuningFeature.TOUCH_BOOST to touchBoost,
            TuningFeature.TOUCH_SENSITIVITY to touchSensitivity,
            TuningFeature.FPS_CAP to fpsCap,
            TuningFeature.DYNAMIC_FSYNC to dynFsync,
            TuningFeature.DRIVEDROID to driveDroid,
            TuningFeature.XSWAPD to xswapd,

            TuningFeature.FAST_CHARGE to fastCharge,
            TuningFeature.BYPASS_CHARGING to bypassCharging,
            TuningFeature.CHARGE_LIMIT to chargeLimit,
            TuningFeature.THERMAL_GUARD to thermalGuard,
            TuningFeature.DT2W to dt2w,
            TuningFeature.TRUE_TONE to trueTone,
            TuningFeature.COLOR_MODE to colorMode,
            TuningFeature.HBM_MODE to hbmMode,
            TuningFeature.HEADPHONE_GAIN to headphoneGain,
            TuningFeature.MIC_GAIN to micGain,
            TuningFeature.ACTIVE_MIC to activeMic,
            TuningFeature.VIBRATOR_STRENGTH to vibrator,
            TuningFeature.WAKELOCK_BLOCKER to wakelockBlocker,

            TuningFeature.CAMERA_4K60 to camera4k60,
            TuningFeature.CAMERA_SLOG3 to cameraSlog3,
            TuningFeature.TORCH_BRIGHTNESS to torch,
            TuningFeature.WORKQUEUE_POWER_EFFICIENT to wqPower,
            TuningFeature.TCP_CONGESTION to tcpCong,
            TuningFeature.TTL_64 to ttl64,
            TuningFeature.WALT_CPU_UTIL to waltCpu,
            TuningFeature.WALT_TASK_UTIL to waltTask,
            TuningFeature.SCHED_CSTATE_AWARE to cstate,
            TuningFeature.VM_SWAPPINESS to swappiness,

            TuningFeature.READ_AHEAD to (blockQueue != null),
            TuningFeature.IO_SCHEDULER to (blockQueue != null),
            TuningFeature.CPU_GOVERNOR to (cpuPolicy != null),
            TuningFeature.ZRAM_SIZE to writable("/sys/block/zram0/disksize")
        )
    }

    fun invalidate() {
        cached = null
    }

    /**
     * Parse an `usrtch` status dump for the value of a named field.
     *
     * `utch.c:device_show()` prints lines like `eas_boost:\t37`, so the field can
     * be confirmed after a command write even though the node does not echo the
     * value back.
     */
    fun parseUsrtchField(dump: String, field: String): Int? {
        val match = Regex("(?m)^\\s*${Regex.escape(field)}:\\s*(-?\\d+)").find(dump)
        return match?.groupValues?.get(1)?.toIntOrNull()
    }
}
