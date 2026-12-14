package com.pox.kernelmanager.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.data.root.ShellUtils
import com.pox.kernelmanager.ui.theme.PoxCard

/**
 * A UFS wear estimate as the chip reports it: 1 to 10 are tenths of its rated
 * life used, 11 is past it, 0 is not reported.
 */
internal fun wearText(raw: String?): String? {
    val step = raw?.trim()?.removePrefix("0x")?.toIntOrNull(16) ?: return null
    return when (step) {
        in 1..10 -> "${(step - 1) * 10}–${step * 10}% used"
        11 -> "Past rated life"
        else -> null
    }
}

/** Shown only when the kernel reports wear and root can read it. */
@Composable
fun StorageHealthCard(modifier: Modifier = Modifier) {
    val wear by produceState<List<Pair<String, String>>>(emptyList()) {
        val base = "/sys/devices/platform/bootdevice/life_time_"
        value = listOf("a" to "Memory type A", "b" to "Memory type B").mapNotNull { (file, name) ->
            wearText(ShellUtils.fastRead(base + file))?.let { name to it }
        }
    }
    if (wear.isEmpty()) return
    PoxCard(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Storage wear", style = MaterialTheme.typography.titleMedium)
            wear.forEach { (name, value) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value)
                }
            }
        }
    }
}
