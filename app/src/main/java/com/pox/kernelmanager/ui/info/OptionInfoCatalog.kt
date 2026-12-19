package com.pox.kernelmanager.ui.info

/**
 * Plain-language explanations for every option, keyed by a stable id.
 *
 * Keys are never display text: a [com.pox.kernelmanager.data.model.Tunable] is
 * found by its `id`, a [com.pox.kernelmanager.data.model.TuningFeature] by
 * `feature:<enum name>`, and a level choice by its enum and value. Renaming a
 * label never loses its explanation.
 *
 * The words are deliberately simple: short sentences, everyday examples, no
 * kernel jargon. They are meant for a kid (and for a tired adult).
 */
object OptionInfoCatalog {
    private val entries = linkedMapOf<String, OptionInfo>()

    private fun e(key: String, title: String, body: String) {
        entries[key] = OptionInfo(title, body)
    }

    init {
        // ---- tuning features (keys: feature:<ENUM>) -----------------------
        e("feature:GAMING_MODE", "GAME POWER",
            "Chooses how hard the phone works when you play. More power = smoother game but warmer phone and faster battery drain.")
        e("feature:KPROFILES", "PHONE MOOD",
            "Picks a ready-made mood: save battery, stay balanced, go fast, or use your own settings.")
        e("feature:PHONE_HEALTH_CALIBRATION", "BATTERY CHECK-UP",
            "The phone watches the old battery and lowers the fast speeds a little when the battery is weak. This stops sudden shut-downs.")
        e("feature:BORE_SCHEDULER", "FAIR LINE-UP",
            "A smarter line-up for apps that want the CPU. Short busy apps get to go first. Long busy apps wait a bit so everything stays smooth.")
        e("feature:TOUCH_BOOST", "FAST FINGER",
            "When you touch the screen, the phone jumps up to a faster speed for a moment. Feels quicker.")
        e("feature:TOUCH_SENSITIVITY", "FINGER FEEL",
            "How easily the screen notices your finger. Higher = lighter taps count. Lower = you must press more.")
        e("feature:FAST_CHARGE", "FAST FILL",
            "Lets the battery fill up faster when the charger and cable can give more power. Makes more heat.")
        e("feature:BYPASS_CHARGING", "RUN ON CABLE",
            "The charger powers the phone directly and the battery rests. Good for long gaming while plugged in. Less battery wear, but you must stay plugged.")
        e("feature:CHARGE_LIMIT", "STOP FILLING HERE",
            "Stops charging at a chosen percent. 80% is kinder to the battery and makes it last more years.")
        e("feature:THERMAL_GUARD", "HEAT BRAKE",
            "Cuts power when the phone gets too hot. Stops burns and crashes. Turn off only if you know what you are doing.")
        e("feature:DT2W", "TAP-TAP WAKE",
            "Two quick taps on the sleeping screen wake the phone.")
        e("feature:TRUE_TONE", "SCREEN MATCHES ROOM",
            "The screen slowly changes its white balance to match the light in the room. Looks more natural, less blue at night.")
        e("feature:COLOR_MODE", "SCREEN COLORS",
            "Picks how colorful the screen looks: normal, accurate, extra punchy, or your own mix.")
        e("feature:HBM_MODE", "SUN MODE",
            "Makes the screen extra bright for a short time so you can see it outdoors. Uses more battery and can get warm.")
        e("feature:HEADPHONE_GAIN", "HEADPHONE LOUDNESS",
            "Makes sound in wired headphones louder. Too much can distort or hurt ears. Go up slowly.")
        e("feature:MIC_GAIN", "MIC LOUDNESS",
            "How loud the microphone hears you. Too much picks up hiss and room noise.")
        e("feature:ACTIVE_MIC", "WHICH MIC",
            "Chooses which microphone hears you: the bottom one near your mouth, the top one, or both.")
        e("feature:VIBRATOR_STRENGTH", "BUZZ POWER",
            "How strong the phone buzzes for calls, taps and games.")
        e("feature:WAKELOCK_BLOCKER", "SLEEP GUARD",
            "Stops apps from secretly keeping the phone awake. Saves battery. A few apps (alarm, music) may need to be allowed.")
        e("feature:CAMERA_4K60", "SMOOTH 4K VIDEO",
            "Lets the camera record 4K video at 60 pictures a second. Very smooth. Can get hot and fill storage fast.")
        e("feature:CAMERA_SLOG3", "FLAT CINEMA VIDEO",
            "A flat, gray-looking video mode that keeps more light and dark detail. You color it later on a computer. Not for normal clips.")
        e("feature:TORCH_BRIGHTNESS", "FLASHLIGHT POWER",
            "How bright the flashlight shines. Higher is brighter and hotter.")
        e("feature:WORKQUEUE_POWER_EFFICIENT", "LAZY CORES",
            "Background chores run on cores that are already awake instead of waking new ones. Saves battery.")
        e("feature:TCP_CONGESTION", "INTERNET ENGINE",
            "Chooses how the phone sends data on the internet. 'bbr' is usually fastest and fairest.")
        e("feature:TTL_64", "HOTSPOT HIDE",
            "Makes shared internet look like it came from one normal phone. Helps some carriers' hotspot checks, but follow your plan's rules.")
        e("feature:WALT_CPU_UTIL", "CPU LOAD METER",
            "How the phone measures how busy each CPU core is. Leave on unless you have a reason.")
        e("feature:WALT_TASK_UTIL", "APP LOAD METER",
            "How the phone measures how busy each app is. Helps it choose the right core.")
        e("feature:SCHED_CSTATE_AWARE", "SLEEPY CORE FIRST",
            "When waking a core, prefer one that was resting close by. Saves a little power.")
        e("feature:VM_SWAPPINESS", "MEMORY SQUEEZER (SHORT)",
            "How eagerly the phone squeezes memory into the compressed swap box. Bigger = more squeezing.")
        e("feature:XSWAPD", "MEMORY TINY BOX",
            "A helper that squeezes unused app memory into a small box to free room. Needs swap space to work.")
        e("feature:DYNAMIC_FSYNC", "SAVE WHEN NEEDED",
            "Skips some disk saves when it is safe, then saves everything before important moments. Keeps data safe and the phone snappy.")
        e("feature:DRIVEDROID", "USB AS A CD",
            "Shows a disc or shadow file to a computer over USB. Useful to boot a PC or run old installers.")
        e("feature:READ_AHEAD", "READ AHEAD",
            "The phone fetches extra data before it asks, so files open faster. Too much wastes memory.")
        e("feature:IO_SCHEDULER", "DISK LINE-UP",
            "Chooses the order in which saved data is read and written. Different orders suit different work.")
        e("feature:CPU_GOVERNOR", "CPU SPEED RULE",
            "The rule that picks the CPU speed: 'schedutil' reacts to work, 'performance' always runs fast, 'powersave' always runs slow.")
        e("feature:ZRAM_SIZE", "SQUEEZE BOX SIZE",
            "How big the compressed memory box is. Bigger box = more apps can stay alive, but it eats a little real memory.")

        // ---- level choices ----------------------------------------------
        e("gaming:-1", "POWER SAVE", "Slowest and coolest. Best for battery, worst for heavy games.")
        e("gaming:0", "BALANCED", "Normal speed. The phone decides. Good for most days.")
        e("gaming:1", "GAME MODE", "Faster CPU and touch response. Warmer phone.")
        e("gaming:2", "MAX GAME", "Everything at top speed. Smooth game, hot phone, fast battery drain.")

        e("kprofile:0", "MOOD OFF", "No special mood. Stock behavior.")
        e("kprofile:1", "BATTERY MOOD", "Slows things and saves power. Best when you cannot charge.")
        e("kprofile:2", "BALANCED MOOD", "Smooth and thrifty. Good all day.")
        e("kprofile:3", "FAST MOOD", "High speed, high power. Gaming and heavy apps.")
        e("kprofile:4", "MY MOOD", "Your own saved mix of settings.")

        e("health:0", "CHECK-UP OFF", "Standard battery and heat tables only.")
        e("health:1", "AUTO CHECK-UP", "Watches the real battery and adjusts speed safely. Best for most phones.")
        e("health:2", "FAST GUARD", "Keeps speed high but still watches voltage. A middle ground.")
        e("health:3", "LONG LIFE", "Babies the battery. Slower peaks, but the battery lives longer.")

        e("tier:LOW", "LOW TIER", "Small and thrifty. Best for standby and light apps.")
        e("tier:NORMAL", "NORMAL TIER", "Balance of smooth and thrifty.")
        e("tier:PRO", "PRO TIER", "Quicker touches and faster app opening.")
        e("tier:ULTRA", "ULTRA TIER", "Gaming power with careful heat.")
        e("tier:EXTREME", "EXTREME TIER", "Top speed, top heat, top battery use.")

        e("easyProfile:MAX_BATTERY", "MAX BATTERY", "Saves the most power. Cooler and slower.")
        e("easyProfile:BALANCED", "BALANCED", "Smooth enough, thrifty enough.")
        e("easyProfile:MAX_PERFORMANCE", "MAX SPEED", "Fastest and smoothest. Uses the most power.")

        e("brainless:BATTERY_BACKUP", "BATTERY BACKUP", "Longest time between charges. Gentle charging, cool phone.")
        e("brainless:STABILITY", "STABILITY", "Balanced everyday setup that just works.")
        e("brainless:PERFORMANCE", "PERFORMANCE", "Fast touches, fast apps, gaming boost.")

        // ---- runtime tunables (keys: Tunable.id) -------------------------
        e("swappiness", "MEMORY SQUEEZER",
            "How eagerly the phone moves sleepy app memory into the compressed box. Big = squeeze more. Small = squeeze less. If apps reload often, make it smaller.")
        e("vfs_cache_pressure", "FILE MEMORY CLEANUP",
            "How fast file names and folder info are dropped from memory. Big = drop faster. Small = apps open faster but use more memory.")
        e("dirty_ratio", "UNSAVED DATA LIMIT",
            "How much unsaved data apps may pile up before they must wait for the disk. Big = smoother but risky on power loss.")
        e("dirty_background", "BACKGROUND SAVE START",
            "How much unsaved data starts quiet background saving. Big = fewer pauses, but more data at risk.")
        e("dirty_bytes", "UNSAVED BYTES LIMIT",
            "Same as the dirty limit, but counted in bytes instead of percent. Use one or the other.")
        e("dirty_background_bytes", "BACKGROUND SAVE BYTES",
            "Same as background save start, but counted in bytes.")
        e("dirty_expire", "OLD DATA AGE",
            "How old unsaved data may get before it must be written. Smaller = safer, more disk wake-ups.")
        e("dirty_writeback", "SAVE TIMER",
            "How often the phone wakes to write unsaved data. Small = more often, a bit more battery.")
        e("page_cluster", "SWAP READ-AHEAD",
            "How many pages are read together from the squeeze box. Swap is random, so 0 avoids wasted work.")
        e("min_free", "EMERGENCY FREE MEMORY",
            "Memory kept empty for the kernel itself. Too small can freeze under pressure. Too big wastes memory.")
        e("extra_free", "EXTRA FREE BUFFER",
            "Extra breathing room before apps start waiting for memory.")
        e("watermark_scale", "EARLY CLEANUP GAP",
            "How early the phone starts cleaning memory in the background. Bigger = earlier, smoother, slightly more battery.")
        e("overcommit", "PROMISE MEMORY",
            "How the phone answers apps that ask for memory. 'Guess' is safe. 'Always allow' can overpromise and later fail.")
        e("overcommit_ratio", "PROMISE RATIO",
            "How much memory may be promised when strict counting is on.")
        e("stat_interval", "MEMORY METER TICK",
            "Seconds between memory statistic updates. Smaller = fresher numbers, a bit more work.")
        e("oom_kill_allocating", "KILL WHO ASKED",
            "When memory runs out, kill the app that asked for the last bit, not a random big app.")
        e("laptop_mode", "BATCH DISK WRITES",
            "Gathers disk writes into groups so the disk sleeps longer. 0 is off. Helps battery on spinning disks; our phone has flash.")
        e("extfrag", "MEMORY PACKER",
            "How easily the phone packs scattered free memory into big blocks. Lower packs sooner, costs a little CPU.")
        e("vma_readahead", "SMART SWAP READ-AHEAD",
            "Reads nearby pages of the same app together from the squeeze box. Usually saves time. Turn off if it wastes memory.")
        e("ksm_run", "MERGE TWIN PAGES",
            "Finds identical memory pages and keeps only one copy. Saves memory, costs a little CPU.")
        e("ksm_sleep", "MERGE REST",
            "How long the page merger rests between rounds. Bigger = less CPU, slower saving.")
        e("ksm_pages", "MERGE BATCH",
            "How many pages one merge round checks. Bigger = faster saving, more CPU.")

        e("child_first", "NEW KID GOES FIRST",
            "After an app splits into two, let the new one run first.")
        e("rt_runtime", "REAL-TIME BUDGET",
            "How much CPU time urgent real-time work may take each second. Leave room or the phone can lock up.")
        e("cfs_slice", "GROUP TIME SLICE",
            "How much CPU one group gets before it must share.")
        e("rr_slice", "ROUND-ROBIN TURN",
            "Turn length for tasks that take turns fairly.")
        e("uclamp_min", "LOWEST LOAD FLOOR",
            "The smallest busy-ness the scheduler may assume. Higher can keep clocks up.")
        e("uclamp_max", "HIGHEST LOAD CAP",
            "The biggest busy-ness the scheduler may assume. Lower can save battery.")
        e("timer_migration", "MOVE TIMERS OFF SLEEPY CORES",
            "Timers hop away from resting cores so they can stay asleep longer.")
        e("perf_time", "PROFILER CAP",
            "How much CPU time the performance sampler may use.")
        e("wq_efficient", "LAZY BACKGROUND WORK",
            "Background chores run on cores that are already awake. Saves battery.")
        e("boost_top-app", "FOREGROUND APP BOOST",
            "Extra speed headroom for the app you are looking at.")
        e("boost_foreground", "VISIBLE APP BOOST",
            "Extra speed headroom for apps you can see.")
        e("boost_background", "BACKGROUND APP BOOST",
            "Extra speed headroom for apps in the back. Usually keep low to save battery.")
        e("idle_top-app", "FOREGROUND LIKES RESTING CORES",
            "Wake the foreground app on cores that were sleeping nearby.")
        e("idle_foreground", "VISIBLE APPS LIKE RESTING CORES",
            "Same, for visible apps.")
        e("idle_background", "BACKGROUND LIKES RESTING CORES",
            "Same, for background apps.")
        e("shares_top", "FOREGROUND CPU SHARE",
            "How much CPU the foreground gets when everything is busy. Bigger = more.")
        e("shares_bg", "BACKGROUND CPU SHARE",
            "How much CPU background apps get. Smaller keeps the front smooth.")
        e("cpus_bg", "BACKGROUND CORES",
            "Which CPU cores background apps may use. Fewer small cores saves battery.")
        e("cpus_sysbg", "SERVICE CORES",
            "Which cores system services may use.")
        e("cpus_fg", "VISIBLE APP CORES",
            "Which cores visible apps may use.")
        e("auto_kp", "AUTO MOOD SAVER",
            "While the screen is off, switch to the battery-saving mood, then back when you wake it.")

        e("gov_policy0", "LITTLE CPU RULE",
            "Speed rule for the four small cores: schedutil reacts, performance stays fast, powersave stays slow.")
        e("min_policy0", "LITTLE CPU FLOOR",
            "Slowest the small cores may go. Higher = snappier, more battery.")
        e("max_policy0", "LITTLE CPU CEILING",
            "Fastest the small cores may go. The power manager can override this.")
        e("gov_policy6", "BIG CPU RULE",
            "Speed rule for the two big cores.")
        e("min_policy6", "BIG CPU FLOOR",
            "Slowest the big cores may go. Keep low to save battery.")
        e("max_policy6", "BIG CPU CEILING",
            "Fastest the big cores may go. The power manager can override this.")

        e("ged_boost", "GPU BOOST ENGINE",
            "MediaTek's frame-aware GPU helper. Raises GPU power when frames are late.")
        e("gpu_boost", "GPU SPEED BOOST",
            "Lift the GPU clock for late frames.")
        e("cpu_boost", "CPU BOOST FOR FRAMES",
            "Lift the CPU clock for late frames.")
        e("gx_boost", "GAME BOOST",
            "Extra boosting while a game runs.")
        e("gx_game", "GAME HINT",
            "Tells the GPU driver a game is running so it tunes for frames.")
        e("ged_smart", "SMART BOOST",
            "Tries to predict late frames before they happen.")
        e("gpu_dvfs", "GPU SPEED CHANGING",
            "Turn GPU speed changing off to hold the current GPU clock. Mostly for testing.")
        e("fb_threshold", "GPU STEP-UP LOAD",
            "How busy the GPU must be before its clock goes up.")
        e("rescue_percent", "FRAME RESCUE POINT",
            "How late a frame must be before it gets help.")
        e("rescue_90", "RESCUE AT 90 FPS",
            "Same rescue point, tuned for 90 frames a second.")
        e("rescue_120", "RESCUE AT 120 FPS",
            "Same rescue point, tuned for 120 frames a second.")
        e("min_rescue", "SMALLEST RESCUE",
            "The least help a late frame gets.")
        e("rescue_step", "RESCUE STRENGTH",
            "How many speed steps are added to save a late frame.")
        e("rescue_enhance", "EXTRA RESCUE",
            "More help for very late frames.")
        e("frame_headroom", "FRAME MARGIN",
            "Space kept above the measured frame load so small spikes do not stutter.")
        e("frame_variance", "FRAME WOBBLE LIMIT",
            "How uneven frames may be before the phone calls it unstable.")
        e("frame_runtime", "CPU SHARE OF A FRAME",
            "How much of each frame's time budget may be used by CPU work.")
        e("floor_opp", "FRAME CLOCK FLOOR",
            "Speed steps kept above the absolute floor while drawing frames.")

        e("fastopen", "QUICK CONNECT",
            "Reuses a known connection so the first bytes go sooner. 0 off, 1 outgoing, 2 incoming, 3 both.")
        e("ecn", "CONGESTION FLAGS",
            "Lets routers say 'I am getting full' instead of dropping packets. 0 off, 1 ask, 2 accept.")
        e("mtu_probing", "PACKET SIZE TESTING",
            "Finds the biggest packet that gets through. 0 off, 1 when stuck, 2 always.")
        e("timestamps", "PACKET CLOCKS",
            "Adds time marks so the phone can measure the trip better.")
        e("sack", "RESEND ONLY LOST BITS",
            "The other side says exactly what arrived, so only missing pieces are resent.")
        e("dsack", "DOUBLE-ARRIVAL REPORT",
            "Reports data that arrived twice, so the sender slows down sensibly.")
        e("window_scaling", "BIG WINDOW",
            "Lets the receive window grow. Needed for fast downloads. Keep on.")
        e("low_latency", "LATENCY FIRST",
            "Prefers quick replies over raw speed. Good for calls and games.")
        e("slow_start_idle", "RESTART GENTLY AFTER IDLE",
            "Off keeps speed on connections that were idle a moment. Often helps.")
        e("tw_reuse", "REUSE OLD CONNECTIONS",
            "Recycles safely closed connections instead of waiting. Fewer slow starts.")
        e("no_metrics", "FORGET OLD SPEEDS",
            "Do not remember per-host speed history. Starts fresh every time.")
        e("syncookies", "FLOOD SHIELD",
            "Protects listening apps when too many fake connections arrive.")
        e("fin_timeout", "CLOSE WAIT",
            "How long to wait for the other side to finish closing.")
        e("keepalive_time", "IDLE BEFORE PING",
            "How long a quiet connection waits before checking the other side is alive.")
        e("keepalive_intvl", "PING GAP",
            "Time between alive checks.")
        e("keepalive_probes", "PING TRIES",
            "How many unanswered checks before giving up.")
        e("syn_retries", "CONNECT TRIES",
            "How many times to try opening a connection.")
        e("synack_retries", "ACCEPT TRIES",
            "How many times to try answering a connection.")
        e("notsent_lowat", "UNSENT DATA LIMIT",
            "Smaller keeps uploads snappy by not queueing too much at once.")
        e("ttl", "HOP LIMIT",
            "How many routers a packet may pass before it is dropped.")
        e("backlog", "RECEIVE QUEUE",
            "Packets that can wait before processing. Bigger helps bursts.")
        e("netdev_budget", "RECEIVE BUDGET",
            "Packets processed per pass before other work gets a turn.")
        e("somaxconn", "LISTEN QUEUE",
            "How many pending connections a listening app may hold.")
        e("rmem_max", "MAX RECEIVE BUFFER",
            "Biggest receive buffer one connection may use. Bigger helps fast downloads.")
        e("wmem_max", "MAX SEND BUFFER",
            "Biggest send buffer one connection may use.")
        e("rmem_default", "START RECEIVE BUFFER",
            "Starting receive buffer size for new connections.")
        e("wmem_default", "START SEND BUFFER",
            "Starting send buffer size for new connections.")
        e("qdisc", "PACKET LINE-UP",
            "How outgoing packets are ordered on new network interfaces. 'fq' is a good default.")
        e("busy_poll", "WAIT AND WATCH",
            "Spin and watch for packets instead of sleeping. Faster, costs battery.")
        e("busy_read", "WAIT AND WATCH (READ)",
            "Same spinning, for reads that would otherwise sleep.")
        e("cubic_beta", "CUBIC BACK-OFF",
            "How much of the window CUBIC keeps after a loss, out of 1024. Higher = keeps more.")
        e("hystart", "CUBIC QUICK START",
            "Leaves slow start before a loss when it sees the path is full.")
        e("friendliness", "CUBIC SHARING",
            "Shares politely with older TCP versions.")

        e("read_ahead", "READ AHEAD",
            "Data fetched in advance from storage so files open faster. Too much wastes memory.")
        e("nr_requests", "DISK QUEUE DEPTH",
            "How many requests may wait at the disk. Deeper can smooth bursts.")
        e("add_random", "USE DISK TIMING AS LUCK",
            "Feeds tiny disk timing noise to the random generator. Off saves a little work.")
        e("iostats", "DISK COUNTERS",
            "Keeps per-disk statistics. Off saves a little work.")
        e("nomerges", "JOIN REQUESTS?",
            "0 join all, 1 join simple ones only, 2 never join.")
        e("rq_affinity", "FINISH ON WHICH CORE",
            "1 finishes on the same core group, 2 on the exact core.")
        e("mtp_rx_boost", "FASTER USB COPIES",
            "Boosts while receiving files over USB from a computer.")
        e("fuse_bgreq", "SHARED STORAGE QUEUE",
            "How many background requests /sdcard may keep waiting.")

        e("file_max", "OPEN FILE LIMIT",
            "Most files the whole system may have open at once.")
        e("watches", "FILE WATCHERS",
            "How many files one user may watch for changes.")
        e("instances", "WATCH LISTS",
            "How many separate watch lists one user may have.")
        e("queued_events", "WATCH EVENT QUEUE",
            "How many change events may wait before some are dropped.")
        e("lease_break", "LEASE GRACE",
            "How long a program may hold a file lease before it must let go.")
        e("leases", "FILE LEASES",
            "Lets programs lease files (used by some servers).")
        e("dir_notify", "FOLDER SIGNALS",
            "Old-style folder change signals. Rarely needed.")
        e("aio_max", "ASYNC I/O LIMIT",
            "How many asynchronous disk requests may be in flight.")
        e("pipe_max", "BIGGEST PIPE",
            "Largest pipe buffer two programs may use to pass data.")

        e("printk_time", "LOG TIMESTAMPS",
            "Puts the time at the start of every kernel log line.")
        e("console_suspend", "KEEP LOGGING WHILE ASLEEP",
            "Keeps the console alive through sleep so late crashes are visible. Costs a little power.")
        e("devkmsg", "APPS WRITE TO KERNEL LOG",
            "How user space may write to the kernel log: rate-limited, off, or on.")
        e("rcu_expedited", "FASTER KERNEL CLEANUP",
            "Uses quicker (but more wakeful) RCU grace periods. Faster cleanup, more battery.")

        // ---- cards that are not simple switches --------------------------
        e("kprofiles_mode", "PHONE MOOD",
            "Pick a ready-made mood: save battery, balanced, fast, or your own mix. The phone changes many small settings at once.")
        e("gaming_level", "GAME POWER LEVEL",
            "How hard the phone works for games. Higher = smoother and hotter.")
        e("health_mode", "BATTERY CHECK-UP MODE",
            "How carefully the phone watches the old battery while choosing fast speeds.")
        e("touch_sensitivity", "FINGER FEEL",
            "How easily the screen notices a light finger. Higher = lighter tap counts.")
        e("charge_watt", "CHARGE POWER",
            "The most watts the phone may ask from the charger. Lower = cooler battery and slower fill.")
        e("pd_min", "SMALLEST USB-C POWER",
            "The least wattage the phone will accept from a USB-C charger. Raise it only if your charger is strong.")
        e("pd_max", "BIGGEST USB-C POWER",
            "The most wattage the phone will ask from a USB-C charger. The charger and cable must be able to give it.")
        e("display_color_profile", "SCREEN COLOR MIX",
            "Pick a color style or make your own. Changes how red, green and blue look together.")
        e("hbm", "SUN BRIGHTNESS",
            "Extra screen brightness for outdoor light. Hot and thirsty, so use it only when needed.")
        e("active_mic", "WHICH MIC HEARS YOU",
            "Choose the bottom mic, the top mic, or both. Both can cancel noise but may sound thinner.")
        e("io_scheduler", "DISK LINE-UP",
            "How saved data requests are ordered. 'noop' is simple, 'cfq' is fair, 'deadline' hates long waits.")
        e("cpu_governor", "CPU SPEED RULE",
            "How the CPU picks its speed: react to work, always fast, or always slow.")
        e("zram_size", "SQUEEZE BOX SIZE",
            "How big the compressed memory box is. Bigger keeps more apps alive but uses a little real memory.")
        e("bore_scale", "BURST PENALTY STRENGTH",
            "How strongly a long busy app is pushed back in the line-up. Bigger = more fairness, less raw speed.")
        e("bore_offset", "BURST FREE HEADROOM",
            "How long an app may run before the penalty starts. Bigger = more patience.")
        e("bore_inherit", "BURST INHERITANCE",
            "Whether a child app inherits the burst history of its parent. 0 none, 1 own parent, 2 whole family tree.")
        e("thermal_off", "TURN OFF HEAT BRAKE",
            "Let the phone run at full speed no matter how warm it gets. It can get very hot and may crash or hurt the battery. Turns back on after a restart.")
        e("reapply_profile", "REMEMBER MY SETTINGS",
            "Put your last chosen profile back automatically after a reboot.")
        e("use_calibration", "USE MEASURED BATTERY DATA",
            "Let the presets use the battery measurements saved by the calibration screen. Better guesses, safer speeds.")
        e("block_camera", "CAMERA OFF FOR THIS APP",
            "This app cannot open either camera. Everything else still works normally.")
        e("block_mic", "MIC OFF FOR THIS APP",
            "This app hears silence from the microphone. Normal phone calls still work.")
        e("block_motion", "MOTION SENSORS OFF",
            "This app cannot use the shake, tilt, compass or step sensors.")
        e("block_light", "LIGHT SENSOR OFF",
            "This app cannot read the light sensor. Auto brightness keeps its last value.")
    }

    fun get(key: String): OptionInfo? = entries[key]

    fun forFeature(name: String): OptionInfo? = entries["feature:$name"]

    fun forTunable(id: String): OptionInfo? = entries[id]

    fun forGaming(value: Int): OptionInfo? = entries["gaming:$value"]

    fun forKprofile(value: Int): OptionInfo? = entries["kprofile:$value"]

    fun forHealth(value: Int): OptionInfo? = entries["health:$value"]

    fun forTier(name: String): OptionInfo? = entries["tier:$name"]

    fun forEasyProfile(name: String): OptionInfo? = entries["easyProfile:$name"]

    fun forBrainless(name: String): OptionInfo? = entries["brainless:$name"]
}
