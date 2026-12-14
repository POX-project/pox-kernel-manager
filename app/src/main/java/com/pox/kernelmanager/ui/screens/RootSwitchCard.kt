package com.pox.kernelmanager.ui.screens

import com.pox.kernelmanager.ui.theme.PoxCard
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.data.model.RootVariant
import com.pox.kernelmanager.ui.viewmodel.UpdaterViewModel

@Composable
fun RootSwitchCard(viewModel: UpdaterViewModel) {
    val running by viewModel.runningVariant.collectAsState()
    val message by viewModel.rootSwitchMessage.collectAsState()
    val isFlashing by viewModel.isFlashingActive.collectAsState()
    var pending by remember { mutableStateOf<RootVariant?>(null) }

    PoxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Root", style = MaterialTheme.typography.titleMedium)
            Text(
                "Choose one to install its kernel, then reboot.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            RootVariant.entries.forEach { variant ->
                val selected = variant == running
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = selected,
                            enabled = !isFlashing,
                            role = Role.RadioButton,
                            onClick = { pending = variant }
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selected, onClick = null, enabled = !isFlashing)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(variant.label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            variant.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    pending?.let { variant ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Switch to ${variant.label}?") },
            text = {
                Text(
                    "This writes a new kernel to the boot partition. A backup of the current one " +
                        "is made first. After rebooting, grant root to Pox Manager again in the " +
                        "new root app."
                )
            },
            confirmButton = {
                TextButton(onClick = { pending = null; viewModel.switchRoot(variant) }) { Text("Install") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancel") }
            }
        )
    }
}
