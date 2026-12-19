package com.pox.kernelmanager.data.model

/**
 * Kernel settings that can be changed while the phone is running.
 *
 * Ranges are deliberately narrower than what the kernel accepts: a value that
 * can hang or reboot the phone is not offered. Panic, sysrq, USB and security
 * switches are left out for the same reason. A setting is only shown when its
 * node exists on the running kernel.
 */
enum class TunableGroup(val label: String) {
    MEMORY("Memory"), SCHEDULER("Processor"), CPU("CPU speed"), GPU("Graphics"),
    NETWORK("Internet"), STORAGE("Storage"), FILES("Files"), SYSTEM("System")
}

sealed interface Control {
    data class Toggle(val on: String = "1", val off: String = "0") : Control
    data class Number(val min: Long, val max: Long, val step: Long = 1, val unit: String = "") : Control
    /** [optionsPath] is a node listing the choices; when null and [options] is empty the node lists them itself. */
    data class Choice(val options: List<String> = emptyList(), val optionsPath: String? = null) : Control
}

data class Tunable(
    val id: String,
    val group: TunableGroup,
    val title: String,
    val help: String,
    /** Every listed node gets the same value; the first one that exists is read. */
    val paths: List<String>,
    val control: Control,
    /** Set when the plain node is overridden and writes must go here instead. */
    val limit: CpuLimit? = null
)

/**
 * MediaTek's power manager owns the CPU clock range and ignores scaling_min_freq
 * and scaling_max_freq. It takes "cluster kHz" here, and "cluster -1" to let go.
 */
data class CpuLimit(val node: String, val cluster: Int) {
    fun line(value: String) = "$cluster $value"
}

/** The current value inside a node's text, which may list every choice with the active one in brackets. */
fun parseNode(raw: String): String {
    val text = raw.trim()
    return Regex("\\[([^]]+)]").find(text)?.groupValues?.get(1) ?: text
}

/**
 * False when a node reads 0 although 0 is not one of its values: the kernel is
 * using a twin setting (dirty_bytes vs dirty_ratio), and writing this one would
 * switch the twin off with no way to restore it.
 */
fun Control.inUse(value: String): Boolean = !(this is Control.Number && min > 0 && value == "0")

/** Whether [value] is something [control] is allowed to write. */
fun Control.accepts(value: String, offered: List<String>): Boolean = when (this) {
    is Control.Toggle -> value == on || value == off
    is Control.Number -> value.toLongOrNull()?.let { it in min..max } == true
    is Control.Choice -> value in offered
}

object Tunables {
    val all: List<Tunable> by lazy { build() }

    private fun build(): List<Tunable> {
        val out = mutableListOf<Tunable>()
        var group = TunableGroup.MEMORY
        fun add(id: String, title: String, help: String, control: Control, vararg paths: String) {
            out += Tunable(id, group, title, help, paths.toList(), control)
        }
        fun toggle(id: String, title: String, help: String, path: String, on: String = "1", off: String = "0") =
            add(id, title, help, Control.Toggle(on, off), path)
        fun number(id: String, title: String, help: String, path: String, min: Long, max: Long, step: Long = 1, unit: String = "") =
            add(id, title, help, Control.Number(min, max, step, unit), path)
        fun choice(id: String, title: String, help: String, path: String, vararg options: String) =
            add(id, title, help, Control.Choice(options.toList()), path)

        group = TunableGroup.MEMORY
        val vm = "/proc/sys/vm"
        number("swappiness", "Swappiness", "How eagerly idle memory moves to ZRAM", "$vm/swappiness", 0, 100, 5)
        number("vfs_cache_pressure", "Cache reclaim pressure", "Higher drops file metadata sooner", "$vm/vfs_cache_pressure", 10, 300, 10)
        number("dirty_ratio", "Dirty limit", "Unsaved data allowed before apps must wait", "$vm/dirty_ratio", 1, 60, 1, "%")
        number("dirty_background", "Background writeback at", "Unsaved data that starts background saving", "$vm/dirty_background_ratio", 1, 40, 1, "%")
        number("dirty_bytes", "Dirty limit in bytes", "Same limit, for kernels that count bytes", "$vm/dirty_bytes", 16777216, 536870912, 16777216, "B")
        number("dirty_background_bytes", "Background writeback in bytes", "Same trigger, for kernels that count bytes", "$vm/dirty_background_bytes", 4194304, 268435456, 4194304, "B")
        number("dirty_expire", "Dirty data age", "How old unsaved data may get", "$vm/dirty_expire_centisecs", 500, 6000, 100, "cs")
        number("dirty_writeback", "Writeback interval", "How often the saver wakes", "$vm/dirty_writeback_centisecs", 100, 3000, 100, "cs")
        number("page_cluster", "Swap read-ahead", "Pages read together from swap, as a power of two", "$vm/page-cluster", 0, 3)
        number("min_free", "Reserved free memory", "Kept free for the kernel", "$vm/min_free_kbytes", 4096, 65536, 512, "KB")
        number("extra_free", "Extra free buffer", "Headroom before apps stall on reclaim", "$vm/extra_free_kbytes", 0, 131072, 1024, "KB")
        number("watermark_scale", "Reclaim watermark gap", "Higher starts background reclaim earlier", "$vm/watermark_scale_factor", 10, 1000, 10)
        choice("overcommit", "Memory overcommit", "0 guesses, 1 always allows", "$vm/overcommit_memory", "0", "1")
        number("overcommit_ratio", "Overcommit ratio", "Share of RAM counted for strict accounting", "$vm/overcommit_ratio", 20, 100, 5, "%")
        number("stat_interval", "Statistics interval", "Seconds between memory statistic updates", "$vm/stat_interval", 1, 60, 1, "s")
        toggle("oom_kill_allocating", "Kill the allocating task", "On out-of-memory, kill whoever asked", "$vm/oom_kill_allocating_task")
        number("laptop_mode", "Laptop mode", "Batches disk writes; 0 is off", "$vm/laptop_mode", 0, 5)
        number("extfrag", "Compaction threshold", "Lower compacts fragmented memory more readily", "$vm/extfrag_threshold", 0, 1000, 50)
        toggle("vma_readahead", "Smart swap read-ahead", "Read neighbouring pages of the same app", "/sys/kernel/mm/swap/vma_ra_enabled", "true", "false")
        toggle("ksm_run", "Merge identical pages", "Saves memory and costs some CPU", "/sys/kernel/mm/ksm/run")
        number("ksm_sleep", "Merge scan pause", "Rest between page merge scans", "/sys/kernel/mm/ksm/sleep_millisecs", 20, 2000, 20, "ms")
        number("ksm_pages", "Merge scan size", "Pages checked per scan", "/sys/kernel/mm/ksm/pages_to_scan", 50, 2000, 50)

        group = TunableGroup.SCHEDULER
        val kernel = "/proc/sys/kernel"
        toggle("child_first", "New process runs first", "Favour the child after fork", "$kernel/sched_child_runs_first")
        number("rt_runtime", "Real-time budget", "CPU time real-time tasks get each second", "$kernel/sched_rt_runtime_us", 800000, 950000, 10000, "µs")
        number("cfs_slice", "Bandwidth slice", "Quota handed to a group at a time", "$kernel/sched_cfs_bandwidth_slice_us", 1000, 20000, 1000, "µs")
        number("rr_slice", "Round-robin slice", "Turn length for round-robin tasks", "$kernel/sched_rr_timeslice_ms", 1, 100, 1, "ms")
        number("uclamp_min", "Utilisation floor", "Lowest load the scheduler may assume", "$kernel/sched_uclamp_util_min", 0, 1024, 32)
        number("uclamp_max", "Utilisation ceiling", "Highest load the scheduler may assume", "$kernel/sched_uclamp_util_max", 256, 1024, 32)
        toggle("timer_migration", "Move timers off idle cores", "Lets idle cores sleep longer", "$kernel/timer_migration")
        number("perf_time", "Profiler CPU cap", "Time performance sampling may use", "$kernel/perf_cpu_time_max_percent", 1, 100, 1, "%")
        toggle("wq_efficient", "Power-efficient work queues", "Run deferred work on awake cores", "/sys/module/workqueue/parameters/power_efficient", "Y", "N")
        for ((key, name) in listOf("top-app" to "Foreground app", "foreground" to "Visible apps", "background" to "Background apps")) {
            number("boost_$key", "$name boost", "Extra clock headroom for this group", "/dev/stune/$key/schedtune.boost", 0, 100, 5, "%")
            toggle("idle_$key", "$name prefer idle cores", "Wake tasks on sleeping cores", "/dev/stune/$key/schedtune.prefer_idle")
        }
        number("shares_top", "Foreground CPU weight", "Share of CPU when cores are busy", "/dev/cpuctl/top-app/cpu.shares", 256, 4096, 128)
        number("shares_bg", "Background CPU weight", "Share of CPU when cores are busy", "/dev/cpuctl/background/cpu.shares", 128, 1024, 64)
        choice("cpus_bg", "Background app cores", "Which cores background apps may use", "/dev/cpuset/background/cpus", "0-1", "0-3", "0-5", "0-7")
        choice("cpus_sysbg", "Background service cores", "Which cores system services may use", "/dev/cpuset/system-background/cpus", "0-1", "0-3", "0-5", "0-7")
        choice("cpus_fg", "Visible app cores", "Which cores visible apps may use", "/dev/cpuset/foreground/cpus", "0-3", "0-5", "0-7")
        toggle("auto_kp", "Automatic power profile", "Saver profile while the screen is off", "/sys/kernel/kprofiles/auto_kp")

        group = TunableGroup.CPU
        val ppm = "/proc/ppm/policy/userlimit"
        for ((cluster, pair) in listOf("policy0" to "Little cores", "policy6" to "Big cores").withIndex()) {
            val (policy, name) = pair
            val dir = "/sys/devices/system/cpu/cpufreq/$policy"
            add("gov_$policy", "$name governor", "How this cluster picks its clock", Control.Choice(optionsPath = "$dir/scaling_available_governors"), "$dir/scaling_governor")
            add("min_$policy", "$name minimum clock", "In kHz; the power manager may override it", Control.Choice(optionsPath = "$dir/scaling_available_frequencies"), "$dir/scaling_min_freq")
            out[out.lastIndex] = out.last().copy(limit = CpuLimit("${ppm}_min_cpu_freq", cluster))
            add("max_$policy", "$name maximum clock", "In kHz; the power manager may override it", Control.Choice(optionsPath = "$dir/scaling_available_frequencies"), "$dir/scaling_max_freq")
            out[out.lastIndex] = out.last().copy(limit = CpuLimit("${ppm}_max_cpu_freq", cluster))
        }

        group = TunableGroup.GPU
        val ged = "/sys/module/ged/parameters"
        toggle("ged_boost", "GPU boost engine", "MediaTek frame-aware GPU boosting", "$ged/ged_boost_enable")
        toggle("gpu_boost", "GPU boost", "Raise the GPU clock for late frames", "$ged/enable_gpu_boost")
        toggle("cpu_boost", "CPU boost for frames", "Raise the CPU clock for late frames", "$ged/enable_cpu_boost")
        toggle("gx_boost", "Game boost", "Extra boosting for games", "$ged/gx_boost_on")
        toggle("gx_game", "Game mode hint", "Tell the GPU driver a game is running", "$ged/gx_game_mode")
        toggle("ged_smart", "Smart boost", "Predictive GPU boosting", "$ged/ged_smart_boost")
        toggle("gpu_dvfs", "GPU frequency scaling", "Off holds the current GPU clock", "$ged/gpu_dvfs_enable")
        number("fb_threshold", "GPU step-up load", "Load that raises the GPU clock", "$ged/g_fb_dvfs_threshold", 50, 100, 5, "%")
        val fbt = "/sys/module/fbt_cpu/parameters"
        number("rescue_percent", "Frame rescue point", "How late a frame must be to get help", "$fbt/rescue_percent", 0, 100, 1, "%")
        number("rescue_90", "Frame rescue point at 90 Hz", "Same, for 90 frames per second", "$fbt/rescue_percent_90", 0, 100, 1, "%")
        number("rescue_120", "Frame rescue point at 120 Hz", "Same, for 120 frames per second", "$fbt/rescue_percent_120", 0, 100, 1, "%")
        number("min_rescue", "Minimum rescue", "Smallest rescue boost", "$fbt/min_rescue_percent", 0, 100, 1, "%")
        number("rescue_step", "Rescue strength", "Clock steps added to rescue a frame", "$fbt/rescue_opp_f", 0, 15)
        number("rescue_enhance", "Rescue extension", "Extra rescue for very late frames", "$fbt/rescue_enhance_f", 0, 100, 5, "%")
        number("frame_headroom", "Frame headroom", "Margin kept above the measured frame load", "$fbt/bhr", 0, 30)
        number("frame_variance", "Frame load variance", "Unevenness that counts as unstable", "$fbt/variance", 0, 100, 5)
        number("frame_runtime", "Frame run-time share", "Part of the frame budget for CPU work", "$fbt/run_time_percent", 20, 100, 5, "%")
        number("floor_opp", "Frame clock floor step", "Clock steps kept above the floor", "$fbt/floor_opp", 0, 15)

        group = TunableGroup.NETWORK
        val ip = "/proc/sys/net/ipv4"
        val core = "/proc/sys/net/core"
        choice("fastopen", "TCP Fast Open", "1 outgoing, 2 incoming, 3 both", "$ip/tcp_fastopen", "0", "1", "2", "3")
        choice("ecn", "Congestion notification", "0 off, 1 request, 2 accept only", "$ip/tcp_ecn", "0", "1", "2")
        choice("mtu_probing", "Packet size probing", "0 off, 1 on black holes, 2 always", "$ip/tcp_mtu_probing", "0", "1", "2")
        toggle("timestamps", "TCP timestamps", "Better round-trip measurement", "$ip/tcp_timestamps")
        toggle("sack", "Selective acknowledgement", "Resend only what was lost", "$ip/tcp_sack")
        toggle("dsack", "Duplicate acknowledgement", "Report data received twice", "$ip/tcp_dsack")
        toggle("window_scaling", "Window scaling", "Needed for fast downloads", "$ip/tcp_window_scaling")
        toggle("low_latency", "Low latency TCP", "Prefer latency over throughput", "$ip/tcp_low_latency")
        toggle("slow_start_idle", "Slow start after idle", "Off keeps speed on reused connections", "$ip/tcp_slow_start_after_idle")
        toggle("tw_reuse", "Reuse closed sockets", "Recycle connections in TIME-WAIT", "$ip/tcp_tw_reuse")
        toggle("no_metrics", "Forget connection history", "Do not cache speeds per host", "$ip/tcp_no_metrics_save")
        toggle("syncookies", "SYN cookies", "Protects listening sockets under load", "$ip/tcp_syncookies")
        number("fin_timeout", "Close timeout", "Wait for the other side to finish", "$ip/tcp_fin_timeout", 10, 120, 5, "s")
        number("keepalive_time", "Keepalive after", "Idle time before probing", "$ip/tcp_keepalive_time", 300, 7200, 300, "s")
        number("keepalive_intvl", "Keepalive interval", "Time between probes", "$ip/tcp_keepalive_intvl", 15, 120, 5, "s")
        number("keepalive_probes", "Keepalive probes", "Unanswered probes before dropping", "$ip/tcp_keepalive_probes", 3, 15)
        number("syn_retries", "Connect retries", "Attempts to open a connection", "$ip/tcp_syn_retries", 2, 8)
        number("synack_retries", "Accept retries", "Attempts to answer a connection", "$ip/tcp_synack_retries", 2, 8)
        number("notsent_lowat", "Unsent data limit", "Lower cuts upload lag", "$ip/tcp_notsent_lowat", 4096, 131072, 4096, "B")
        number("ttl", "Default TTL", "Hop limit on sent packets", "$ip/ip_default_ttl", 64, 128)
        number("backlog", "Receive backlog", "Packets queued before processing", "$core/netdev_max_backlog", 500, 10000, 500)
        number("netdev_budget", "Receive budget", "Packets processed per pass", "$core/netdev_budget", 100, 1000, 50)
        number("somaxconn", "Pending connections", "Queue length for listening sockets", "$core/somaxconn", 128, 4096, 128)
        number("rmem_max", "Largest receive buffer", "Upper limit per socket", "$core/rmem_max", 262144, 16777216, 262144, "B")
        number("wmem_max", "Largest send buffer", "Upper limit per socket", "$core/wmem_max", 262144, 16777216, 262144, "B")
        number("rmem_default", "Default receive buffer", "Starting size per socket", "$core/rmem_default", 65536, 4194304, 65536, "B")
        number("wmem_default", "Default send buffer", "Starting size per socket", "$core/wmem_default", 65536, 4194304, 65536, "B")
        choice("qdisc", "Queue discipline", "How outgoing packets are ordered on new interfaces", "$core/default_qdisc", "fq", "fq_codel", "pfifo_fast")
        number("busy_poll", "Busy polling", "Spin waiting for packets; costs battery", "$core/busy_poll", 0, 100, 10, "µs")
        number("busy_read", "Busy reading", "Same, for blocking reads", "$core/busy_read", 0, 100, 10, "µs")
        number("cubic_beta", "Cubic back-off", "Window kept after loss, out of 1024", "/sys/module/tcp_cubic/parameters/beta", 512, 921, 1)
        toggle("hystart", "Cubic hybrid slow start", "Leave slow start before losses", "/sys/module/tcp_cubic/parameters/hystart")
        toggle("friendliness", "Cubic fairness", "Share politely with older TCP", "/sys/module/tcp_cubic/parameters/tcp_friendliness")

        group = TunableGroup.STORAGE
        fun queue(node: String) = arrayOf("sda", "sdb", "sdc").map { "/sys/block/$it/queue/$node" }.toTypedArray()
        add("read_ahead", "Read-ahead", "Data fetched in advance from storage", Control.Number(32, 4096, 32, "KB"), *queue("read_ahead_kb"))
        add("nr_requests", "Queue depth", "Requests waiting per device", Control.Number(32, 512, 32), *queue("nr_requests"))
        add("add_random", "Use disk timing as entropy", "Off saves a little overhead", Control.Toggle(), *queue("add_random"))
        add("iostats", "Disk statistics", "Off saves a little overhead", Control.Toggle(), *queue("iostats"))
        add("nomerges", "Request merging", "0 merge all, 1 simple only, 2 none", Control.Choice(listOf("0", "1", "2")), *queue("nomerges"))
        add("rq_affinity", "Completion core", "1 same group, 2 exact core", Control.Choice(listOf("0", "1", "2")), *queue("rq_affinity"))
        toggle("mtp_rx_boost", "Faster USB file copies", "Boost while receiving over MTP", "/sys/module/usb_f_mtp/parameters/mtp_rx_boost", "Y", "N")
        number("fuse_bgreq", "Shared storage queue", "Background requests for /sdcard", "/sys/module/fuse/parameters/max_user_bgreq", 64, 4096, 64)

        group = TunableGroup.FILES
        val fs = "/proc/sys/fs"
        number("file_max", "Open file limit", "System-wide", "$fs/file-max", 131072, 2097152, 65536)
        number("watches", "File watches per user", "For apps that watch folders", "$fs/inotify/max_user_watches", 8192, 524288, 8192)
        number("instances", "Watchers per user", "Separate watch lists", "$fs/inotify/max_user_instances", 128, 1024, 64)
        number("queued_events", "Queued file events", "Before events are dropped", "$fs/inotify/max_queued_events", 4096, 65536, 4096)
        number("lease_break", "Lease break time", "Grace period to release a file lease", "$fs/lease-break-time", 5, 90, 5, "s")
        toggle("leases", "File leases", "Let programs lease files", "$fs/leases-enable")
        toggle("dir_notify", "Directory notifications", "Legacy folder change signals", "$fs/dir-notify-enable")
        number("aio_max", "Async request limit", "Outstanding asynchronous I/O", "$fs/aio-max-nr", 65536, 1048576, 65536)
        number("pipe_max", "Largest pipe", "Upper size of a pipe buffer", "$fs/pipe-max-size", 65536, 4194304, 65536, "B")

        group = TunableGroup.SYSTEM
        toggle("printk_time", "Timestamps in kernel log", "Prefix log lines with the time", "/sys/module/printk/parameters/time", "Y", "N")
        toggle("console_suspend", "Keep console while sleeping", "Y here keeps logging through suspend", "/sys/module/printk/parameters/console_suspend", "N", "Y")
        choice("devkmsg", "App writes to kernel log", "How user space may write to the log", "$kernel/printk_devkmsg", "ratelimit", "off", "on")
        toggle("rcu_expedited", "Expedited RCU", "Faster kernel cleanup, more wakeups", "/sys/kernel/rcu_expedited")
        return out
    }
}

/** Plain names for settings whose values are codes. */
fun Tunable.valueLabel(value: String): String {
    val names = when (id) {
        "fastopen" -> listOf("Off", "Outgoing", "Incoming", "Both")
        "ecn" -> listOf("Off", "Request", "Accept")
        "mtu_probing" -> listOf("Off", "When stuck", "Always")
        "nomerges" -> listOf("Merge all", "Simple only", "No merging")
        "rq_affinity" -> listOf("Any core", "Same group", "Same core")
        "overcommit" -> listOf("Guess", "Always")
        else -> null
    }
    names?.getOrNull(value.toIntOrNull() ?: -1)?.let { return it }
    if (id.startsWith("cpus_")) return "Cores $value"
    if (id.startsWith("min_policy") || id.startsWith("max_policy")) {
        return value.toLongOrNull()?.let { "${it / 1000} MHz" } ?: value
    }
    return value
}
