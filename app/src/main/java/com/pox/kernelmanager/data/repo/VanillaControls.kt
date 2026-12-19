package com.pox.kernelmanager.data.repo

import android.content.Context
import android.os.Process
import com.pox.kernelmanager.PoxApplication
import com.pox.kernelmanager.data.root.ShellUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Rootless tuning and monitoring on unrooted Pox kernels. The kernel lets this
 * app, and no other, use these two nodes; elsewhere they are unreadable.
 */
object VanillaControls {
    private const val CONFIG = "/proc/perfmgr/pox_config"
    private const val MONITOR = "/proc/perfmgr/pox_monitor"
    private const val PREFS = "vanilla_controls"
    private const val REGISTER = "/proc/perfmgr/manager_uid"

    @Volatile
    private var registered = false

    /**
     * An unrooted kernel believes this app only after it names its own APK, which
     * the kernel then verifies. Nothing else on an unrooted phone could do it.
     * Elsewhere the node is missing and this does nothing.
     */
    @Synchronized
    fun register() {
        if (registered) return
        registered = runCatching {
            val apk = PoxApplication.instance.applicationInfo.sourceDir
            File(REGISTER).writeText("${Process.myUid()} $apk")
        }.isSuccess
    }

    /** Settings the kernel accepts from an unrooted app, in the order to reapply them. */
    private val KEYS = listOf(
        "auto_kp", "gaming_mode", "sched_bore", "dynamic_fsync", "wakelock_blocker",
        "fast_charge", "charge_watt", "battery_limit", "battery_bypass",
        "color_mode", "color_reference", "hbm_mode",
        "touch_game_mode", "touch_sensitivity", "dt2w",
        "headphone_gain", "mic_gain", "active_mic", "vibrator_strength",
        "camera_4k60", "camera_log"
    )

    /** Written on request but never put back at boot: nobody wants the torch to come on by itself. */
    private val MOMENTARY = listOf("torch_brightness")

    data class Snapshot(val settings: Map<String, Int>, val monitor: Map<String, Int>)

    fun parse(text: String): Map<String, Int> = text.lineSequence()
        .mapNotNull { line ->
            val value = line.substringAfter('=', "").trim().toIntOrNull()
            if (value == null) null else line.substringBefore('=').trim() to value
        }
        .toMap()

    /** Null when this kernel does not offer rootless control to us. */
    suspend fun read(): Snapshot? = withContext(Dispatchers.IO) {
        register()
        runCatching {
            Snapshot(parse(File(CONFIG).readText()), parse(File(MONITOR).readText()))
        }.getOrNull()
    }

    /** Writes a setting and remembers it, returning false if the kernel refused. */
    suspend fun set(context: Context, key: String, value: Int): Boolean = withContext(Dispatchers.IO) {
        if (key !in KEYS + MOMENTARY || !write(key, value)) return@withContext false
        if (key in KEYS) {
            prefs(context).edit().putInt(key, value).apply()
            TunablesRepository.follow(key, value.toString())
        }
        true
    }

    /** Keeps a remembered value in step when the same setting is changed on another screen. */
    fun follow(context: Context, key: String, value: String) {
        val number = value.toIntOrNull() ?: return
        if (prefs(context).contains(key)) prefs(context).edit().putInt(key, number).apply()
    }

    /**
     * Settings live in kernel memory, so put the saved ones back after a boot.
     * One refused setting does not stop the rest.
     */
    suspend fun restore(context: Context): Boolean = withContext(Dispatchers.IO) {
        register()
        val saved = prefs(context).all
        KEYS.mapNotNull { key -> (saved[key] as? Int)?.let { key to it } }
            .map { (key, value) -> write(key, value) }
            .all { it }
    }

    private suspend fun write(key: String, value: Int): Boolean {
        val line = "$key=$value\n"
        // With root the kernel lets us tune anything, so go through su. Without
        // it, only the release-signed Manager may write, from its own uid.
        if (ShellUtils.isRootAvailable())
            return ShellUtils.fastWrite(CONFIG, line)
        return runCatching { File(CONFIG).writeText(line) }.isSuccess
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
