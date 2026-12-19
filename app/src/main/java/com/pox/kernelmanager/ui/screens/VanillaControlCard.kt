package com.pox.kernelmanager.ui.screens

import com.pox.kernelmanager.ui.components.Choice
import com.pox.kernelmanager.ui.components.ChoiceRow
import com.pox.kernelmanager.ui.components.PoxSlider
import com.pox.kernelmanager.ui.components.PoxSwitch
import com.pox.kernelmanager.ui.theme.PoxCard
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.pox.kernelmanager.data.repo.VanillaControls
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val MODES = listOf(-1 to "Saver", 0 to "Balanced", 1 to "Gaming", 2 to "Extreme")
private val WATTS = listOf(5, 10, 15, 18).map { it to "$it W" }
private val COLORS = listOf("Standard", "D65 Ref", "Vivid", "Cinema", "Custom").mapIndexed { i, name -> i to name }
private val TOUCH = listOf("Normal", "Gaming", "Sensitive", "Ultra").mapIndexed { i, name -> i to name }
private val MICS = listOf("Main", "Top", "Headset", "Dual").mapIndexed { i, name -> i to name }

/** Controls and live readings for the unrooted kernel. Draws nothing elsewhere. */
@Composable
fun VanillaControlCard() {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf<VanillaControls.Snapshot?>(null) }
    var refused by remember { mutableStateOf(false) }
    var more by rememberSaveable { mutableStateOf(false) }

    // Poll only while the screen is visible.
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                snapshot = VanillaControls.read()
                delay(2_000)
            }
        }
    }

    val current = snapshot ?: return
    val settings = current.settings
    val monitor = current.monitor

    fun set(key: String, value: Int) {
        scope.launch {
            refused = !VanillaControls.set(context, key, value)
            snapshot = VanillaControls.read()
        }
    }

    PoxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Live", style = MaterialTheme.typography.titleMedium)
            Reading("Little cores", mhz(monitor["little_khz"], monitor["little_max_khz"]))
            Reading("Big cores", mhz(monitor["big_khz"], monitor["big_max_khz"]))
            Reading("Battery", "${monitor["battery_percent"]}%  ${monitor["battery_temp_c"]} °C  ${monitor["battery_mv"]} mV")

            Section("Performance")
            Options(null, MODES, settings["gaming_mode"]) { set("gaming_mode", it) }
            Toggle("Switch profiles automatically", settings["auto_kp"]) { set("auto_kp", it) }
            Toggle("BORE scheduler", settings["sched_bore"], "Keeps the screen responsive under load") {
                set("sched_bore", it)
            }
            Toggle("Delay file syncs", settings["dynamic_fsync"], "Faster writes; recent data can be lost in a crash") {
                set("dynamic_fsync", it)
            }
            Toggle("Block draining wakelocks", settings["wakelock_blocker"]) { set("wakelock_blocker", it) }

            Section("Charging")
            Toggle("Fast charging", settings["fast_charge"]) { set("fast_charge", it) }
            if (settings["fast_charge"] == 1) {
                Options(null, WATTS, settings["charge_watt"]) { set("charge_watt", it) }
            }
            Level("Stop charging at", settings["battery_limit"], 50..100, 5, { if (it >= 100) "Full" else "$it%" }) {
                set("battery_limit", it)
            }
            Toggle("Charge bypass", settings["battery_bypass"], "Run from the charger without filling the battery") {
                set("battery_bypass", it)
            }

            if (more) {
                Section("Display and touch")
                Options("Colour", COLORS, settings["color_mode"]) { set("color_mode", it) }
                Toggle("Calibrated colour", settings["color_reference"]) { set("color_reference", it) }
                Toggle("High brightness mode", settings["hbm_mode"]) { set("hbm_mode", it) }
                Options("Touch sensitivity", TOUCH, settings["touch_sensitivity"]) { set("touch_sensitivity", it) }
                Toggle("Game touch response", settings["touch_game_mode"]) { set("touch_game_mode", it) }
                Toggle("Double tap to wake", settings["dt2w"]) { set("dt2w", it) }

                Section("Sound and vibration")
                Level("Headphone gain", settings["headphone_gain"], 0..8) { set("headphone_gain", it) }
                Level("Microphone gain", settings["mic_gain"], 0..4) { set("mic_gain", it) }
                Options("Microphone", MICS, settings["active_mic"]) { set("active_mic", it) }
                Level("Vibration strength", settings["vibrator_strength"], 0..100, 5, { "$it%" }) {
                    set("vibrator_strength", it)
                }

                Section("Camera and torch")
                Toggle("Force 4K at 60 fps", settings["camera_4k60"]) { set("camera_4k60", it) }
                Toggle("Log colour profile", settings["camera_log"]) { set("camera_log", it) }
                Level("Torch", settings["torch_brightness"], 0..10, 1, { if (it == 0) "Off" else "$it" }) {
                    set("torch_brightness", it)
                }
            }
            TextButton(onClick = { more = !more }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(if (more) "Fewer controls" else "Display, sound, camera and torch")
            }

            if (refused) {
                Text(
                    "The kernel refused that change. On an unrooted kernel this app must be the signed Pox Manager build; otherwise grant it root.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun mhz(now: Int?, max: Int?) = "${(now ?: 0) / 1000} / ${(max ?: 0) / 1000} MHz"

@Composable
private fun Reading(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Section(title: String) {
    HorizontalDivider()
    Text(title, style = MaterialTheme.typography.titleMedium)
}

/** Rows for a setting this kernel does not report are left out. */
@Composable
private fun Toggle(label: String, value: Int?, help: String? = null, onChange: (Int) -> Unit) {
    if (value == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value > 0, role = Role.Switch) { onChange(if (it) 1 else 0) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (help != null) {
                Text(
                    help,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        PoxSwitch(checked = value > 0, onCheckedChange = null)
    }
}

@Composable
private fun Options(label: String?, options: List<Pair<Int, String>>, value: Int?, onSelect: (Int) -> Unit) {
    if (value == null) return
    if (label != null) Text(label, style = MaterialTheme.typography.bodyMedium)
    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
        options.forEach { (option, name) ->
            Choice(selected = value == option, onClick = { onSelect(option) }) { Text(name) }
        }
    }
}

/** A slider that writes once, when the finger lifts. */
@Composable
private fun Level(
    label: String,
    value: Int?,
    range: IntRange,
    step: Int = 1,
    format: (Int) -> String = { "$it" },
    onSet: (Int) -> Unit
) {
    if (value == null) return
    var shown by remember(value) { mutableStateOf(value.coerceIn(range).toFloat()) }
    fun snapped() = range.first + ((shown - range.first) / step).roundToInt() * step
    Reading(label, format(snapped()))
    PoxSlider(
        value = shown,
        onValueChange = { shown = it },
        valueRange = range.first.toFloat()..range.last.toFloat(),
        steps = (range.last - range.first) / step - 1,
        onValueChangeFinished = { onSet(snapped()) },
        modifier = Modifier.semantics { contentDescription = label }
    )
}
