package com.pox.kernelmanager.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.*
import com.pox.kernelmanager.PoxApplication
import org.json.JSONArray

enum class ThemeMode(val displayName: String) {
    SYSTEM("Auto"),
    DARK("Dark"),
    LIGHT("Light")
}

/**
 * The selected theme and the user's own theme, persisted in preferences.
 * Compose state, so every change redraws the app immediately.
 */
object ThemeManager {
    private const val PREFS_NAME = "pox_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACTIVE = "active_theme"
    private const val KEY_CUSTOM = "custom_theme"
    private const val KEY_URI = "custom_wallpaper_uri"
    private const val KEY_CUSTOMS = "custom_themes"
    private const val CUSTOM_ID = "custom"

    private val prefs: SharedPreferences by lazy {
        PoxApplication.instance.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var mode by mutableStateOf(
        ThemeMode.entries.find { it.name == prefs.getString(KEY_THEME_MODE, null) } ?: ThemeMode.DARK
    )
        private set

    /** Every theme the user has made. Editing or importing never replaces another. */
    var customs by mutableStateOf(loadCustoms())
        private set

    private fun loadCustoms(): List<ThemeSpec> {
        val list = prefs.getString(KEY_CUSTOMS, null)?.let { text ->
            runCatching {
                val array = JSONArray(text)
                (0 until array.length()).mapNotNull { ThemeSpec.fromJson(array.getString(it)).getOrNull() }
            }.getOrNull()
        }
        // The single theme kept by earlier versions.
        return list ?: listOfNotNull(prefs.getString(KEY_CUSTOM, null)?.let { ThemeSpec.fromJson(it).getOrNull() })
    }

    private var activeId by mutableStateOf(prefs.getString(KEY_ACTIVE, null) ?: ThemePresets.Emerald.id)

    val spec: ThemeSpec
        get() = customs.find { it.id == activeId }
            ?: ThemePresets.all.find { it.id == activeId }
            ?: ThemePresets.Emerald

    val isCustom: Boolean get() = customs.any { it.id == activeId }

    var wallpaperUri by mutableStateOf(prefs.getString(KEY_URI, null))
        private set

    fun updateMode(value: ThemeMode) {
        mode = value
        prefs.edit().putString(KEY_THEME_MODE, value.name).apply()
    }

    fun select(id: String) {
        activeId = id
        prefs.edit().putString(KEY_ACTIVE, id).apply()
    }

    /** Editing a preset starts a new theme of the user's own; presets never change. */
    fun edit(change: (ThemeSpec) -> ThemeSpec) {
        val current = spec
        val base = if (isCustom) current else current.copy(id = newId(), name = newName("My ${current.name}"))
        store(change(base).sanitized().copy(id = base.id))
    }

    fun importJson(text: String): Result<ThemeSpec> = ThemeSpec.fromJson(text).map {
        it.copy(id = newId(), name = newName(it.name)).also(::store)
    }

    fun delete(id: String) {
        if (customs.none { it.id == id }) return
        persist(customs.filterNot { it.id == id })
        if (activeId == id) select(ThemePresets.Emerald.id)
    }

    private fun newId(): String =
        generateSequence(1) { it + 1 }.map { "$CUSTOM_ID-$it" }.first { id -> customs.none { it.id == id } }

    private fun newName(wanted: String): String =
        generateSequence(1) { it + 1 }.map { if (it == 1) wanted else "$wanted $it" }
            .first { name -> customs.none { it.name == name } }

    private fun store(value: ThemeSpec) {
        val replaced = customs.any { it.id == value.id }
        persist(if (replaced) customs.map { if (it.id == value.id) value else it } else customs + value)
        select(value.id)
    }

    private fun persist(list: List<ThemeSpec>) {
        customs = list
        prefs.edit()
            .putString(KEY_CUSTOMS, JSONArray(list.map { it.toJson() }).toString())
            .remove(KEY_CUSTOM)
            .apply()
    }

    fun updateWallpaper(uri: String?) {
        wallpaperUri = uri
        prefs.edit().putString(KEY_URI, uri).apply()
    }
}
