package com.pox.kernelmanager.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.pox.kernelmanager.data.model.Tunable
import com.pox.kernelmanager.data.model.accepts
import com.pox.kernelmanager.data.model.valueLabel
import kotlin.math.roundToInt
import com.pox.kernelmanager.ui.components.PoxSlider
import com.pox.kernelmanager.ui.components.PoxSwitch
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.data.model.Control
import com.pox.kernelmanager.data.model.TunableGroup
import com.pox.kernelmanager.data.repo.TunableState
import com.pox.kernelmanager.data.repo.TunablesRepository
import com.pox.kernelmanager.ui.components.Choice
import com.pox.kernelmanager.ui.components.ChoiceRow
import com.pox.kernelmanager.ui.components.InfoButton
import com.pox.kernelmanager.ui.info.OptionInfoCatalog
import com.pox.kernelmanager.ui.theme.LocalNavInset
import com.pox.kernelmanager.ui.theme.PoxCard
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

/**
 * Settings that are useful to kernel developers but confusing or risky for
 * normal use. They stay available (the kernel still exposes them) but are
 * folded away until "Show expert settings" is switched on, or a search asks
 * for them by name.
 */
private val expertTunables = setOf(
    // memory internals
    "dirty_bytes", "dirty_background_bytes", "page_cluster", "min_free",
    "extra_free", "watermark_scale", "overcommit", "overcommit_ratio",
    "stat_interval", "laptop_mode", "extfrag", "ksm_sleep", "ksm_pages",
    // scheduler internals
    "child_first", "rt_runtime", "cfs_slice", "rr_slice", "uclamp_min",
    "uclamp_max", "timer_migration", "perf_time",
    // frame tuning internals
    "fb_threshold", "frame_headroom", "frame_variance", "frame_runtime",
    "floor_opp", "rescue_step", "rescue_enhance",
    // network internals
    "mtu_probing", "ecn", "timestamps", "dsack", "window_scaling",
    "slow_start_idle", "no_metrics", "syn_retries", "synack_retries",
    "notsent_lowat", "ttl", "backlog", "netdev_budget", "somaxconn",
    "rmem_max", "wmem_max", "rmem_default", "wmem_default", "busy_poll",
    "busy_read", "cubic_beta", "hystart", "friendliness",
    // storage & files internals
    "nr_requests", "add_random", "iostats", "nomerges", "rq_affinity",
    "fuse_bgreq", "lease_break", "leases", "dir_notify", "aio_max", "pipe_max",
    // log & RCU internals
    "printk_time", "console_suspend", "devkmsg", "rcu_expedited"
)

/** Every runtime kernel setting, searchable, each showing what the kernel holds. */
@Composable
fun TunablesView() {
    var states by remember { mutableStateOf<List<TunableState>?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf<TunableGroup?>(null) }
    var showExpert by rememberSaveable { mutableStateOf(false) }
    var restore by remember { mutableStateOf(TunablesRepository.restoreOnBoot) }
    var changed by remember { mutableStateOf(TunablesRepository.changedIds()) }
    var note by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var confirmUndo by remember { mutableStateOf(false) }

    suspend fun reload() {
        states = TunablesRepository.load()
        changed = TunablesRepository.changedIds()
    }
    LaunchedEffect(Unit) { reload() }

    fun apply(state: TunableState, value: String) {
        scope.launch {
            val now = TunablesRepository.apply(state, value)
            states = states?.map { if (it.tunable.id == now.tunable.id) now else it }
            changed = TunablesRepository.changedIds()
            note = if (now.value == value) "${state.tunable.title}: $value"
            else "${state.tunable.title}: the kernel kept ${now.value}"
        }
    }

    if (confirmUndo) {
        AlertDialog(
            onDismissRequest = { confirmUndo = false },
            title = { Text("Undo ${changed.size} changes?") },
            text = { Text("Each setting goes back to what it was before you changed it.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUndo = false
                    scope.launch { TunablesRepository.revertAll(); reload(); note = "Original values restored" }
                }) { Text("Undo") }
            },
            dismissButton = { TextButton(onClick = { confirmUndo = false }) { Text("Keep") } }
        )
    }

    val all = states
    if (all == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (all.isEmpty()) {
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("These settings need root", style = MaterialTheme.typography.titleMedium)
            Text(
                "Allow root for this app, or use an unrooted Pox kernel that trusts this app.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            FilledTonalButton(onClick = { scope.launch { states = null; reload() } }) { Text("Try again") }
        }
        return
    }
    val shown = all.filter {
        val info = OptionInfoCatalog.forTunable(it.tunable.id)
        val visible = showExpert || query.isNotBlank() || it.tunable.id !in expertTunables
        (group == null || it.tunable.group == group) && visible &&
            (query.isBlank() || "${it.tunable.title} ${it.tunable.help} ${it.tunable.id} ${info?.title.orEmpty()} ${info?.body.orEmpty()}".contains(query.trim(), ignoreCase = true))
    }
    val expertCount = all.count { it.tunable.id in expertTunables }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp + LocalNavInset.current),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search ${all.size} kernel settings") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                (listOf<TunableGroup?>(null) + TunableGroup.entries).forEach { item ->
                    val count = if (item == null) all.size else all.count { it.tunable.group == item }
                    if (count > 0) {
                        FilterChip(
                            selected = group == item,
                            onClick = { group = item },
                            label = { Text("${item?.label ?: "All"} $count") }
                        )
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Show expert settings ($expertCount)",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )
                PoxSwitch(
                    checked = showExpert,
                    onCheckedChange = { showExpert = it },
                    modifier = Modifier.semantics { contentDescription = "Show expert settings" }
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Reapply my changes after reboot", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                PoxSwitch(
                    checked = restore,
                    onCheckedChange = { restore = it; TunablesRepository.restoreOnBoot = it },
                    modifier = Modifier.semantics { contentDescription = "Reapply my changes after reboot" }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    enabled = changed.isNotEmpty(),
                    onClick = { confirmUndo = true }
                ) { Text("Undo ${changed.size}") }
                OutlinedButton(
                    enabled = changed.isNotEmpty(),
                    onClick = { clipboard.setText(AnnotatedString(TunablesRepository.export())); note = "Copied ${changed.size} settings" }
                ) { Text("Copy") }
                OutlinedButton(onClick = {
                    scope.launch {
                        val result = TunablesRepository.import(clipboard.getText()?.text.orEmpty())
                        reload()
                        note = result.fold({ "Applied $it settings" }, { "The clipboard does not hold kernel settings" })
                    }
                }) { Text("Paste") }
            }
            if (note.isNotEmpty()) {
                Text(note, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
        items(shown, key = { it.tunable.id }) { state ->
            TunableCard(
                state = state,
                changed = state.tunable.id in changed,
                onSet = { apply(state, it) },
                onReset = {
                    scope.launch {
                        TunablesRepository.revert(state.tunable.id)
                        reload()
                        note = "${state.tunable.title} reset"
                    }
                }
            )
        }
    }
}

@Composable
private fun TunableCard(state: TunableState, changed: Boolean, onSet: (String) -> Unit, onReset: () -> Unit) {
    val tunable = state.tunable
    val info = OptionInfoCatalog.forTunable(tunable.id)
    PoxCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            val control = tunable.control
            // The whole row flips a switch, not just the switch itself.
            val flip = (control as? Control.Toggle)?.let {
                Modifier.clickable { onSet(if (state.value == it.on) it.off else it.on) }
            } ?: Modifier
            Row(Modifier.fillMaxWidth().then(flip), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            info?.title ?: tunable.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (changed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (info != null) {
                            Spacer(Modifier.width(6.dp))
                            InfoButton(info)
                        }
                    }
                    Text(info?.body ?: tunable.help, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (control is Control.Toggle) {
                    PoxSwitch(
                        checked = state.value == control.on,
                        onCheckedChange = { onSet(if (it) control.on else control.off) },
                        modifier = Modifier.padding(start = 12.dp).semantics { contentDescription = tunable.title }
                    )
                }
            }
            when (control) {
                is Control.Toggle -> Unit
                is Control.Number -> NumberControl(tunable.title, state.value, control, onSet)
                is Control.Choice ->
                    // A long list of numbers, such as CPU clocks, reads better as a slider.
                    if (state.options.size > 6 && state.options.all { it.toLongOrNull() != null }) {
                        StepControl(tunable, state, onSet)
                    } else {
                        ChoiceRow(Modifier.fillMaxWidth()) {
                            state.options.forEach { option ->
                                Choice(selected = option == state.value, onClick = { onSet(option) }) {
                                    Text(tunable.valueLabel(option))
                                }
                            }
                        }
                    }
            }
            if (changed) {
                TextButton(onClick = onReset, modifier = Modifier.align(Alignment.End)) { Text("Reset") }
            }
        }
    }
}

/** A slider over a fixed list of values, smallest first. */
@Composable
private fun StepControl(tunable: Tunable, state: TunableState, onSet: (String) -> Unit) {
    val options = remember(state.options) { state.options.sortedBy { it.toLong() } }
    val current = options.indexOf(state.value)
    var dragged by remember(state.value) { mutableStateOf<Int?>(null) }
    val index = dragged ?: current.coerceAtLeast(0)
    PoxSlider(
        value = index.toFloat(),
        onValueChange = { dragged = it.roundToInt() },
        onValueChangeFinished = { dragged?.let { onSet(options[it]) } },
        valueRange = 0f..(options.size - 1).toFloat(),
        steps = (options.size - 2).coerceAtLeast(0),
        modifier = Modifier.semantics { contentDescription = tunable.title }
    )
    Text(
        // A value outside the list is shown as it is rather than as the nearest one.
        tunable.valueLabel(dragged?.let { options[it] } ?: state.value),
        style = MaterialTheme.typography.labelMedium,
        textAlign = TextAlign.End,
        modifier = Modifier.fillMaxWidth()
    )
}

/** A slider that writes when released, with steppers and typing for exact values. */
@Composable
private fun NumberControl(title: String, value: String, control: Control.Number, onSet: (String) -> Unit) {
    val current = value.toLongOrNull()
    var dragged by remember(value) { mutableStateOf<Long?>(null) }
    var typing by remember { mutableStateOf(false) }
    val shown = dragged ?: current
    fun snap(x: Float) = (control.min + ((x - control.min) / control.step).roundToLong() * control.step)
        .coerceIn(control.min, control.max)

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { current?.let { onSet((it - control.step).coerceIn(control.min, control.max).toString()) } }) {
            Icon(Icons.Default.Remove, contentDescription = "Lower $title")
        }
        PoxSlider(
            value = (shown ?: control.min).coerceIn(control.min, control.max).toFloat(),
            onValueChange = { dragged = snap(it) },
            onValueChangeFinished = { dragged?.let { onSet(it.toString()) } },
            valueRange = control.min.toFloat()..control.max.toFloat(),
            modifier = Modifier.weight(1f).semantics { contentDescription = title }
        )
        IconButton(onClick = { current?.let { onSet((it + control.step).coerceIn(control.min, control.max).toString()) } }) {
            Icon(Icons.Default.Add, contentDescription = "Raise $title")
        }
    }
    TextButton(onClick = { typing = true }, modifier = Modifier.fillMaxWidth()) {
        Text(readable(shown, control.unit) ?: value, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
    }

    if (typing) {
        var text by remember { mutableStateOf(value) }
        val valid = control.accepts(text.trim(), emptyList())
        AlertDialog(
            onDismissRequest = { typing = false },
            title = { Text(title) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    isError = !valid,
                    supportingText = { Text("${control.min} to ${control.max} ${control.unit}".trim()) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = { onSet(text.trim()); typing = false }) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { typing = false }) { Text("Cancel") } }
        )
    }
}

private fun readable(value: Long?, unit: String): String? = when {
    value == null -> null
    unit == "B" && value >= 1L shl 20 -> "%.1f MB".format(value / 1048576.0)
    unit == "B" && value >= 1024 -> "${value / 1024} KB"
    else -> "$value $unit".trim()
}
