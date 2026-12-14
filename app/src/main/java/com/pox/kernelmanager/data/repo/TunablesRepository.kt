package com.pox.kernelmanager.data.repo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import android.content.Context
import com.pox.kernelmanager.PoxApplication
import com.pox.kernelmanager.data.model.Control
import com.pox.kernelmanager.data.model.Tunable
import com.pox.kernelmanager.data.model.Tunables
import com.pox.kernelmanager.data.model.accepts
import com.pox.kernelmanager.data.model.inUse
import com.pox.kernelmanager.data.model.parseNode
import com.pox.kernelmanager.data.root.ShellUtils
import org.json.JSONObject

/** A setting found on this kernel, with what it holds now. */
data class TunableState(val tunable: Tunable, val value: String, val options: List<String>)

/** Reads and writes [Tunables], and remembers what was changed. */
object TunablesRepository {
    private const val NODE = "/proc/perfmgr/pox_tune"
    private const val PREFS = "pox_tunables"
    private const val SAVED = "saved"
    private const val ORIGINAL = "original"
    private const val BOOT = "original_boot"
    private const val RESTORE = "restore_on_boot"
    private const val RESTORING = "restoring"

    private val prefs by lazy { PoxApplication.instance.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    var restoreOnBoot: Boolean
        get() = prefs.getBoolean(RESTORE, false)
        set(value) { prefs.edit().putBoolean(RESTORE, value).apply() }

    fun changedIds(): Set<String> = read(SAVED).keys

    private fun quote(value: String) = "'" + value.replace("'", "'\\''") + "'"

    private fun read(key: String): MutableMap<String, String> {
        val json = runCatching { JSONObject(prefs.getString(key, "{}")!!) }.getOrDefault(JSONObject())
        return json.keys().asSequence().associateWith { json.getString(it) }.toMutableMap()
    }

    private fun write(key: String, map: Map<String, String>) {
        prefs.edit().putString(key, JSONObject(map).toString()).apply()
    }

    /**
     * The unrooted kernel's own door: it lets this app, verified by its
     * signature, change a fixed table of settings. Null when it is not offered.
     */
    private fun node(): Map<String, String>? = runCatching {
        File(NODE).readText().lineSequence().filter { '=' in it }
            .associate { it.substringBefore('=') to it.substringAfter('=').trim() }
    }.getOrNull()

    /** True when settings are being read and written without root. */
    var rootless by mutableStateOf(false)
        private set

    /** One round trip for every node, so opening the screen is quick. */
    suspend fun load(list: List<Tunable> = Tunables.all): List<TunableState> = withContext(Dispatchers.IO) {
        VanillaControls.register()
        val direct = node()
        rootless = direct != null
        if (direct != null) {
            return@withContext list.mapNotNull { t -> state(t, direct[t.id], direct["${t.id}?"]) }
        }
        val paths = list.flatMap { t ->
            t.paths + listOfNotNull((t.control as? Control.Choice)?.optionsPath)
        }.distinct()
        val script = paths.joinToString("\n") {
            "[ -e ${quote(it)} ] && { echo ${quote("@@$it")}; cat ${quote(it)} 2>/dev/null; echo; }"
        } + "\ntrue"
        val found = HashMap<String, StringBuilder>()
        var current: StringBuilder? = null
        ShellUtils.runCommand(script).output.forEach { line ->
            if (line.startsWith("@@")) current = StringBuilder().also { found[line.substring(2)] = it }
            else current?.appendLine(line)
        }
        list.mapNotNull { t ->
            state(
                t,
                t.paths.firstNotNullOfOrNull { found[it]?.toString()?.trim() },
                (t.control as? Control.Choice)?.optionsPath?.let { found[it]?.toString() }
            )
        }
    }

    private fun state(t: Tunable, raw: String?, listed: String?): TunableState? {
        if (raw == null || !t.control.inUse(parseNode(raw))) return null
        val choice = t.control as? Control.Choice
        val options = when {
            choice == null -> emptyList()
            choice.options.isNotEmpty() -> choice.options
            else -> (listed ?: raw).split(Regex("\\s+")).map { it.trim('[', ']') }.filter { it.isNotEmpty() }
        }
        return TunableState(t, parseNode(raw), options)
    }

    private suspend fun put(tunable: Tunable, value: String) = withContext(Dispatchers.IO) {
        if (node() != null) {
            runCatching { File(NODE).writeText("${tunable.id}=$value\n") }
        } else {
            val limit = tunable.limit
            val script = if (limit != null) {
                "printf '%s\\n' ${quote(limit.line(value))} > ${quote(limit.node)}"
            } else tunable.paths.joinToString("\n") {
                "[ -e ${quote(it)} ] && printf '%s\\n' ${quote(value)} > ${quote(it)}"
            }
            ShellUtils.runCommand("$script\ntrue")
        }
    }

    /**
     * Writes a value and reads it back. The returned state holds what the kernel
     * actually has, which differs from the request when it refused or clamped it.
     */
    suspend fun apply(state: TunableState, value: String): TunableState {
        if (!state.tunable.control.accepts(value, state.options)) return state
        forgetOriginalsAfterReboot()
        val originals = read(ORIGINAL)
        if (state.tunable.id !in originals) write(ORIGINAL, originals + (state.tunable.id to state.value))
        put(state.tunable, value)
        val now = load(listOf(state.tunable)).firstOrNull() ?: state
        if (now.value == value) {
            write(SAVED, read(SAVED) + (state.tunable.id to value))
            VanillaControls.follow(PoxApplication.instance, state.tunable.id, value)
        }
        return now
    }

    /** Keeps a remembered value in step when the same setting is changed on another screen. */
    fun follow(id: String, value: String) {
        val saved = read(SAVED)
        if (id in saved) write(SAVED, saved + (id to value))
    }

    /**
     * What undoes a change. A CPU limit is let go of, not set to what was read
     * before: that reading may have been a passing cap, which would then stick.
     */
    private fun undo(tunable: Tunable, original: String) = if (tunable.limit != null) "-1" else original

    /** Puts one setting back as it was and stops remembering it. */
    suspend fun revert(id: String) {
        forgetOriginalsAfterReboot()
        val originals = read(ORIGINAL)
        val tunable = Tunables.all.find { it.id == id } ?: return
        originals[id]?.let { put(tunable, undo(tunable, it)) }
        write(ORIGINAL, originals - id)
        write(SAVED, read(SAVED) - id)
    }

    /** Puts back what each changed setting held before this app first touched it. */
    suspend fun revertAll() {
        forgetOriginalsAfterReboot()
        read(ORIGINAL).forEach { (id, value) -> Tunables.all.find { it.id == id }?.let { put(it, undo(it, value)) } }
        write(ORIGINAL, emptyMap())
        write(SAVED, emptyMap())
    }

    /**
     * Writes the user's own choices again. Called after a profile or preset, so
     * applying one never silently undoes a value the user picked by hand.
     */
    suspend fun reapplySaved() {
        val saved = read(SAVED)
        if (saved.isEmpty()) return
        load(Tunables.all.filter { it.id in saved }).forEach { apply(it, saved.getValue(it.tunable.id)) }
    }

    fun export(): String = JSONObject(read(SAVED) as Map<*, *>).toString(2)

    /** Applies a copied set of settings; unknown names and unsafe values are skipped. */
    suspend fun import(text: String): Result<Int> = runCatching {
        require(text.length <= 20_000) { "Too long" }
        val json = JSONObject(text.trim())
        val wanted = json.keys().asSequence().associateWith { json.getString(it) }
        val states = load(Tunables.all.filter { it.id in wanted })
        require(states.isNotEmpty()) { "No known settings" }
        states.count { apply(it, wanted.getValue(it.tunable.id)).value == wanted[it.tunable.id] }
    }

    /**
     * Writes the saved settings after a boot, when the user asked for that. If the
     * last attempt never finished, something in it took the phone down, so it is
     * switched off instead of being tried again.
     */
    suspend fun restore(): Boolean {
        if (!restoreOnBoot) return true
        if (prefs.getBoolean(RESTORING, false)) {
            prefs.edit().putBoolean(RESTORE, false).putBoolean(RESTORING, false).commit()
            return true
        }
        val saved = read(SAVED)
        if (saved.isEmpty()) return true
        val states = load(Tunables.all.filter { it.id in saved })
        if (states.isEmpty()) return false
        prefs.edit().putBoolean(RESTORING, true).commit()
        states.forEach { apply(it, saved.getValue(it.tunable.id)) }
        prefs.edit().putBoolean(RESTORING, false).commit()
        return true
    }

    /** Values from before a reboot are not this boot's defaults. */
    private suspend fun forgetOriginalsAfterReboot() {
        val boot = runCatching { File("/proc/sys/kernel/random/boot_id").readText().trim() }.getOrNull()
            ?: ShellUtils.runCommand("cat /proc/sys/kernel/random/boot_id").output.firstOrNull()?.trim().orEmpty()
        if (boot.isNotEmpty() && boot != prefs.getString(BOOT, null)) {
            prefs.edit().putString(BOOT, boot).putString(ORIGINAL, "{}").apply()
        }
    }
}
