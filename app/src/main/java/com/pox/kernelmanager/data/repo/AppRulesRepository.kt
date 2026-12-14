package com.pox.kernelmanager.data.repo

import android.content.Context
import com.pox.kernelmanager.PoxApplication
import com.pox.kernelmanager.data.model.AppRule
import com.pox.kernelmanager.data.model.SensorSwitches
import com.pox.kernelmanager.data.root.KernelNodes
import com.pox.kernelmanager.data.root.ShellUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

/**
 * Per-app rules, and putting them on and taking them off as apps come and go.
 * What a rule changed is saved before it is changed, so leaving the app, a
 * service restart or a crash all lead back to the user's own settings.
 */
object AppRulesRepository {
    private const val KEY_RULES = "rules"
    private const val KEY_UNDO = "undo"

    private val prefs by lazy {
        PoxApplication.instance.getSharedPreferences("pox_app_rules", Context.MODE_PRIVATE)
    }

    private val state by lazy { MutableStateFlow(AppRule.listFromJson(prefs.getString(KEY_RULES, null))) }
    val rules by lazy { state.asStateFlow() }

    private val mutex = Mutex()
    private var current: String? = null

    /**
     * True while Pox's own screen is showing. Android sends no event for it, and
     * still sends late ones for the app just left.
     */
    @Volatile
    var ownScreenShowing = false

    fun save(rule: AppRule) = persist(
        (state.value.filterNot { it.packageName == rule.packageName } + rule).sortedBy { it.label.lowercase() }
    )

    fun remove(packageName: String) = persist(state.value.filterNot { it.packageName == packageName })

    private fun persist(list: List<AppRule>) {
        state.value = list
        prefs.edit().putString(KEY_RULES, AppRule.listToJson(list)).apply()
    }

    /** [packageName] is now on screen. */
    suspend fun onForeground(packageName: String) = mutex.withLock {
        if (ownScreenShowing || packageName == current) return@withLock
        undo()
        current = packageName
        state.value.find { it.packageName == packageName }?.let { apply(it) }
    }

    /** Puts back what the last rule changed. */
    suspend fun leave() = mutex.withLock {
        undo()
        current = null
    }

    private suspend fun apply(rule: AppRule) {
        val profile = rule.profile?.let { ShellUtils.fastRead(KernelNodes.KPROFILES_MODE)?.trim()?.toIntOrNull() }
        val gpu = rule.gpuKhz?.let { OverclockRepository.read()?.takeIf { it.hasGpu } }
        val sensors = if (rule.touchesSensors) SensorRepository.read() else null

        val before = JSONObject()
        profile?.let { before.put("profile", it) }
        gpu?.let { before.put("gpu", it.requested.gpuKhz) }
        sensors?.let { before.put("sensors", it.format()) }
        // On disk before anything changes.
        prefs.edit().putString(KEY_UNDO, before.toString()).commit()

        if (profile != null) ShellUtils.fastWrite(KernelNodes.KPROFILES_MODE, rule.profile.toString())
        if (gpu != null) OverclockRepository.apply(gpu.requested.copy(gpuKhz = rule.gpuKhz!!))
        if (sensors != null) SensorRepository.write(sensors.with(rule))
    }

    private suspend fun undo() {
        val before = prefs.getString(KEY_UNDO, null)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return
        if (before.has("profile")) ShellUtils.fastWrite(KernelNodes.KPROFILES_MODE, before.getInt("profile").toString())
        if (before.has("gpu")) OverclockRepository.read()?.let {
            OverclockRepository.apply(it.requested.copy(gpuKhz = before.getInt("gpu")))
        }
        SensorSwitches.parse(before.optString("sensors"))?.let { SensorRepository.write(it) }
        prefs.edit().remove(KEY_UNDO).commit()
    }
}
