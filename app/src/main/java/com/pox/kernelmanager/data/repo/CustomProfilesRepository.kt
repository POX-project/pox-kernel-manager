package com.pox.kernelmanager.data.repo

import android.content.Context
import com.pox.kernelmanager.PoxApplication
import com.pox.kernelmanager.data.model.CustomColorProfile
import com.pox.kernelmanager.data.model.CustomKprofile
import com.pox.kernelmanager.data.model.KprofilesLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

object CustomProfilesRepository {
    private val prefs by lazy {
        PoxApplication.instance.getSharedPreferences("pox_custom_profiles", Context.MODE_PRIVATE)
    }

    private const val KEY_COLOR_PROFILES = "custom_color_profiles_json"
    private const val KEY_KPROFILES = "custom_kprofiles_json"
    private const val KEY_ACTIVE_COLOR_ID = "active_color_profile_id"
    private const val KEY_ACTIVE_KPROFILE_ID = "active_kprofile_id"

    fun getColorProfiles(): List<CustomColorProfile> {
        val savedJson = prefs.getString(KEY_COLOR_PROFILES, null)
        val list = mutableListOf<CustomColorProfile>()
        list.addAll(CustomColorProfile.DEFAULT_PRESETS)
        if (!savedJson.isNullOrBlank()) {
            runCatching {
                val array = JSONArray(savedJson)
                for (i in 0 until array.length()) {
                    list.add(CustomColorProfile.fromJson(array.getJSONObject(i)))
                }
            }
        }
        return list
    }

    fun saveColorProfile(profile: CustomColorProfile) {
        val current = getColorProfiles().filter { !it.isPreset }.toMutableList()
        val index = current.indexOfFirst { it.id == profile.id }
        if (index >= 0) {
            current[index] = profile
        } else {
            current.add(profile)
        }
        val array = JSONArray()
        current.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_COLOR_PROFILES, array.toString()).apply()
    }

    fun deleteColorProfile(id: String) {
        val current = getColorProfiles().filter { !it.isPreset && it.id != id }
        val array = JSONArray()
        current.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_COLOR_PROFILES, array.toString()).apply()
    }

    fun getActiveColorProfileId(): String? = prefs.getString(KEY_ACTIVE_COLOR_ID, null)

    fun setActiveColorProfileId(id: String?) {
        prefs.edit().putString(KEY_ACTIVE_COLOR_ID, id).apply()
    }

    fun getKprofiles(): List<CustomKprofile> {
        val savedJson = prefs.getString(KEY_KPROFILES, null)
        val list = mutableListOf<CustomKprofile>()
        list.addAll(CustomKprofile.DEFAULT_PRESETS)
        if (!savedJson.isNullOrBlank()) {
            runCatching {
                val array = JSONArray(savedJson)
                for (i in 0 until array.length()) {
                    list.add(CustomKprofile.fromJson(array.getJSONObject(i)))
                }
            }
        }
        return list
    }

    fun saveKprofile(profile: CustomKprofile) {
        val current = getKprofiles().filter { !it.isPreset }.toMutableList()
        val index = current.indexOfFirst { it.id == profile.id }
        if (index >= 0) {
            current[index] = profile
        } else {
            current.add(profile)
        }
        val array = JSONArray()
        current.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_KPROFILES, array.toString()).apply()
    }

    fun deleteKprofile(id: String) {
        val current = getKprofiles().filter { !it.isPreset && it.id != id }
        val array = JSONArray()
        current.forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY_KPROFILES, array.toString()).apply()
    }

    fun getActiveKprofileId(): String? = prefs.getString(KEY_ACTIVE_KPROFILE_ID, null)

    fun setActiveKprofileId(id: String?) {
        prefs.edit().putString(KEY_ACTIVE_KPROFILE_ID, id).apply()
    }

    suspend fun applyColorProfile(profile: CustomColorProfile): TuningApplyResult = withContext(Dispatchers.IO) {
        TuningRepository.setColorCustom(
            sat = profile.saturation,
            contrast = profile.contrast,
            brightness = profile.brightness,
            satAdj = profile.saturationAdjustment
        ).also { if (it.isHardwareApplied) setActiveColorProfileId(profile.id) }
    }

    suspend fun applyKprofile(profile: CustomKprofile): TuningApplyResult = withContext(Dispatchers.IO) {
        // 1. Set Gaming Mode & Kprofiles Level to Custom
        // 2. The kernel custom profile (kp_mode 4) applies the 10 tunables
        //    from custom_params, so push them BEFORE activating mode 4 —
        //    otherwise "Custom" would silently apply builtin defaults.
        //
        // Field order MUST match gaming_mode.c kprofiles_custom_proc_show:
        // up_little_us down_little_us up_big_us down_big_us top_app_boost
        // fg_boost gpu_boost dram_boost touch_boost rescue_opp
        val customParams = listOf(
            profile.schedutilUpLittleUs,
            profile.schedutilDownLittleUs,
            profile.schedutilUpBigUs,
            profile.schedutilDownBigUs,
            profile.topAppBoost,
            profile.fgBoost,
            if (profile.gpuBoost) 1 else 0,
            if (profile.dramBoost) 1 else 0,
            if (profile.touchGameMode) 1 else 0,
            profile.rescueOpp
        ).joinToString(" ")

        val mode = TuningRepository.setAutoKp(false)
        if (!mode.isHardwareApplied) return@withContext mode
        val baseline = TuningRepository.setGamingMode(profile.gamingMode)
        if (!baseline.isHardwareApplied) return@withContext baseline
        val params = TuningRepository.setKprofilesCustomParams(customParams)
        if (!params.isHardwareApplied) return@withContext params
        val activated = TuningRepository.setKprofilesMode(KprofilesLevel.CUSTOM)
        if (!activated.isHardwareApplied) return@withContext activated

        val optional = listOf(
            "touch sensitivity" to TuningRepository.setTouchSensitivity(profile.touchSensitivity),
            "BORE" to TuningRepository.setSchedBore(profile.schedBore),
            "burst scale" to TuningRepository.setSchedBurstPenaltyScale(profile.schedBurstPenaltyScale),
            "burst offset" to TuningRepository.setSchedBurstPenaltyOffset(profile.schedBurstPenaltyOffset),
            "burst inheritance" to TuningRepository.setSchedBurstInheritType(profile.schedBurstInheritType),
            "display mode" to TuningRepository.setColorMode(profile.colorMode)
        )
        setActiveKprofileId(profile.id)
        val skipped = optional.filterNot { it.second.isHardwareApplied }.map { it.first }
        val details = if (skipped.isEmpty()) "" else " · Unavailable: " + skipped.joinToString()
        TuningApplyResult(true, "Profile '${profile.name}' applied$details")
    }
}
