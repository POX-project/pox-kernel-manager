package com.pox.kernelmanager.data.model

import org.json.JSONArray
import org.json.JSONObject

/** The kernel's sensor switches. [proximity]: 0 measured, 1 always far, 2 always near. */
data class SensorSwitches(
    val camera: Boolean = false,
    val mic: Boolean = false,
    val motion: Boolean = false,
    val light: Boolean = false,
    val proximity: Int = PROXIMITY_MEASURED
) {
    fun format(): String =
        "camera=${camera.bit} mic=${mic.bit} motion=${motion.bit} light=${light.bit} proximity=$proximity"

    /** [this] with what an app rule asks for on top; a rule only ever adds blocks. */
    fun with(rule: AppRule): SensorSwitches = SensorSwitches(
        camera = camera || rule.blockCamera,
        mic = mic || rule.blockMic,
        motion = motion || rule.blockMotion,
        light = light || rule.blockLight,
        proximity = rule.proximity ?: proximity
    )

    private val Boolean.bit get() = if (this) 1 else 0

    companion object {
        const val PROXIMITY_MEASURED = 0
        const val PROXIMITY_FAR = 1
        const val PROXIMITY_NEAR = 2

        fun parse(raw: String?): SensorSwitches? {
            val pairs = raw?.trim()?.split(Regex("\\s+"))
                ?.mapNotNull { word -> word.split('=').takeIf { it.size == 2 }?.let { it[0] to it[1].toIntOrNull() } }
                ?.toMap() ?: return null
            val keys = listOf("camera", "mic", "motion", "light", "proximity")
            if (keys.any { pairs[it] == null }) return null
            return SensorSwitches(
                pairs["camera"] == 1, pairs["mic"] == 1, pairs["motion"] == 1, pairs["light"] == 1,
                pairs.getValue("proximity")!!.coerceIn(PROXIMITY_MEASURED, PROXIMITY_NEAR)
            )
        }
    }
}

/** Settings that hold only while [packageName] is on screen. Null means leave as it is. */
data class AppRule(
    val packageName: String,
    val label: String,
    val profile: Int? = null,
    val gpuKhz: Int? = null,
    val proximity: Int? = null,
    val blockCamera: Boolean = false,
    val blockMic: Boolean = false,
    val blockMotion: Boolean = false,
    val blockLight: Boolean = false
) {
    val touchesSensors: Boolean
        get() = blockCamera || blockMic || blockMotion || blockLight || proximity != null

    val isEmpty: Boolean get() = profile == null && gpuKhz == null && !touchesSensors

    fun summary(): String = listOfNotNull(
        profile?.let { value -> KprofilesLevel.entries.find { it.value == value }?.title },
        gpuKhz?.let { if (it == 0) "GPU stock" else "GPU ${it / 1000} MHz" },
        proximity?.let { listOf("Proximity measured", "Proximity far", "Proximity near")[it] },
        "Camera off".takeIf { blockCamera },
        "Mic muted".takeIf { blockMic },
        "Motion off".takeIf { blockMotion },
        "Light sensor off".takeIf { blockLight }
    ).joinToString(" · ").ifEmpty { "Nothing changes yet" }

    fun toJson(): JSONObject = JSONObject()
        .put("package", packageName).put("label", label)
        .putOpt("profile", profile).putOpt("gpuKhz", gpuKhz).putOpt("proximity", proximity)
        .put("camera", blockCamera).put("mic", blockMic).put("motion", blockMotion).put("light", blockLight)

    companion object {
        private fun JSONObject.int(key: String): Int? = if (has(key)) optInt(key) else null

        fun fromJson(json: JSONObject): AppRule? {
            val name = json.optString("package").ifBlank { return null }
            return AppRule(
                packageName = name,
                label = json.optString("label").ifBlank { name },
                profile = json.int("profile"),
                gpuKhz = json.int("gpuKhz"),
                proximity = json.int("proximity")?.coerceIn(0, 2),
                blockCamera = json.optBoolean("camera"),
                blockMic = json.optBoolean("mic"),
                blockMotion = json.optBoolean("motion"),
                blockLight = json.optBoolean("light")
            )
        }

        fun listToJson(rules: List<AppRule>): String = JSONArray(rules.map { it.toJson() }).toString()

        fun listFromJson(text: String?): List<AppRule> = runCatching {
            val array = JSONArray(text ?: "[]")
            (0 until array.length()).mapNotNull { fromJson(array.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }
}
