package com.pox.kernelmanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.pox.kernelmanager.data.repo.OverclockLimits
import com.pox.kernelmanager.data.repo.OverclockRepository
import com.pox.kernelmanager.data.repo.OverclockStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OverclockProfileDialog(onClose: () -> Unit) {
    var status by remember { mutableStateOf<OverclockStatus?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf<OverclockLimits?>(null) }
    var applying by remember { mutableStateOf(false) }
    var confirmation by remember { mutableStateOf<OverclockLimits?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                status = OverclockRepository.read()
                loaded = true
                delay(2000)
            }
        }
    }

    fun apply(limits: OverclockLimits) {
        applying = true
        scope.launch {
            try {
                val result = OverclockRepository.apply(limits)
                message = result.message
                status = OverclockRepository.read()
                if (result.isHardwareApplied) draft = null
            } finally {
                applying = false
            }
        }
    }

    val current = status
    val off = OverclockLimits()
    val selected = draft ?: current?.requested ?: off
    AlertDialog(
        onDismissRequest = { if (!applying) onClose() },
        title = { Text("Overclock") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "These clocks are above what this phone is sold with. They can crash the " +
                        "phone, run it hot and wear it out. A reboot always returns to stock.",
                    color = MaterialTheme.colorScheme.error
                )
                if (!loaded) {
                    Text("Reading kernel operating points…")
                } else if (current == null) {
                    Text("This kernel does not have the overclock option.")
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selected == off,
                            onClick = { draft = off },
                            enabled = !applying,
                            label = { Text("Off (stock)") }
                        )
                        FilterChip(
                            selected = selected == current.maxProfile,
                            onClick = { draft = current.maxProfile },
                            enabled = !applying,
                            label = { Text("Maximum") }
                        )
                    }
                    val cpu = current.little.choicesKhz.size > 1 || current.big.choicesKhz.size > 1
                    if (cpu) {
                        ClockChoices("Efficiency cores", current.little.choicesKhz, selected.littleKhz, !applying) {
                            draft = selected.copy(littleKhz = it)
                        }
                        ClockChoices("Performance cores", current.big.choicesKhz, selected.bigKhz, !applying) {
                            draft = selected.copy(bigKhz = it)
                        }
                    }
                    if (current.hasGpu) {
                        ClockChoices("GPU", current.gpuChoicesKhz, selected.gpuKhz, !applying) {
                            draft = selected.copy(gpuKhz = it)
                        }
                    }
                    Text(
                        "While on, the phone maker's skin-temperature CPU limit is lifted. " +
                            "The chip's own heat throttling and battery protection still apply.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    if (cpu) {
                        Text(
                            "Current limit: ${clockLabel(current.little.effectiveKhz)} efficiency, " +
                                "${clockLabel(current.big.effectiveKhz)} performance cores",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text(
                            "The CPU stays at its stock clocks: this chip's firmware does not run them faster.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = current != null && !applying && current.requested != selected,
                onClick = { if (selected == off) apply(selected) else confirmation = selected }
            ) { Text(if (applying) "Applying…" else "Apply") }
        },
        dismissButton = { TextButton(onClick = onClose, enabled = !applying) { Text("Close") } }
    )

    confirmation?.let { limits ->
        AlertDialog(
            onDismissRequest = { confirmation = null },
            title = { Text("Turn overclock on?") },
            text = { Text(profileText(limits) + " Stability varies from chip to chip.") },
            confirmButton = {
                TextButton(onClick = { confirmation = null; apply(limits) }) { Text("Turn on") }
            },
            dismissButton = {
                TextButton(onClick = { confirmation = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockChoices(
    title: String,
    choicesKhz: List<Int>,
    selectedKhz: Int,
    enabled: Boolean,
    onPick: (Int) -> Unit
) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choicesKhz.forEach { khz ->
            FilterChip(
                selected = selectedKhz == khz,
                onClick = { onPick(khz) },
                enabled = enabled,
                label = { Text(clockLabel(khz)) }
            )
        }
    }
}

private fun profileText(limits: OverclockLimits): String {
    val parts = listOfNotNull(
        limits.littleKhz.takeIf { it > 0 }?.let { "efficiency cores ${clockLabel(it)}" },
        limits.bigKhz.takeIf { it > 0 }?.let { "performance cores ${clockLabel(it)}" },
        limits.gpuKhz.takeIf { it > 0 }?.let { "GPU ${clockLabel(it)}" }
    )
    return parts.joinToString(", ").replaceFirstChar(Char::uppercase) + "."
}

private fun clockLabel(khz: Int?): String = when (khz) {
    null -> "Unavailable"
    0 -> "Stock"
    else -> "${khz / 1000} MHz"
}
