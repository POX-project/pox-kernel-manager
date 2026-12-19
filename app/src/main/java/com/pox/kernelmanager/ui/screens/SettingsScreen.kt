package com.pox.kernelmanager.ui.screens

import com.pox.kernelmanager.data.repo.ThermalRepository
import com.pox.kernelmanager.ui.components.HeaderAction
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Palette
import com.pox.kernelmanager.data.model.BuildChannel
import com.pox.kernelmanager.ui.components.ChannelBadge
import com.pox.kernelmanager.ui.theme.LocalNavInset
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.BuildConfig
import com.pox.kernelmanager.data.learning.AdaptiveLearningManager
import com.pox.kernelmanager.data.learning.CalibrationProgress
import com.pox.kernelmanager.data.repo.TuningRepository
import com.pox.kernelmanager.ui.components.FeatureSwitchCard
import com.pox.kernelmanager.ui.info.OptionInfoCatalog
import com.pox.kernelmanager.ui.components.PoxTopAppBar
import com.pox.kernelmanager.ui.components.SectionHeader
import com.pox.kernelmanager.ui.theme.PoxCard
import com.pox.kernelmanager.ui.theme.ThemeManager
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
/** Shown only on a kernel that can turn thermal throttling off. */
@Composable
private fun ThermalSwitch() {
    val scope = rememberCoroutineScope()
    var off by remember { mutableStateOf<Boolean?>(null) }
    var confirming by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { off = ThermalRepository.read() }
    val state = off ?: return

    fun set(value: Boolean) {
        scope.launch {
            ThermalRepository.write(value)
            off = ThermalRepository.read()
        }
    }
    FeatureSwitchCard(
        title = "Thermal throttling off",
        info = OptionInfoCatalog.get("thermal_off"),
        description = "Full CPU and GPU speed however warm the phone gets. Turns back on after a restart.",
        isChecked = state,
        onCheckedChange = { if (it) confirming = true else set(false) }
    )
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Turn throttling off?") },
            text = {
                Text(
                    "The phone will run much hotter and can age its battery and chip faster. " +
                        "The emergency shutdown and charging limits stay on."
                )
            },
            confirmButton = { TextButton(onClick = { confirming = false; set(true) }) { Text("Turn off throttling") } },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun SettingsScreen(
    onNavigateToAppearance: () -> Unit,
    onNavigateToCalibration: () -> Unit,
    onNavigateToAppRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val learningStats = remember { AdaptiveLearningManager.getStats() }

    Scaffold(
        topBar = {
            PoxTopAppBar(
                title = "Settings",
                start = HeaderAction(Icons.Default.Science, "Calibration", onNavigateToCalibration),
                end = HeaderAction(Icons.Default.Palette, "Appearance", onNavigateToAppearance)
            )
        },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(paddingValues)
                .padding(bottom = LocalNavInset.current)
        ) {
            SectionHeader(title = "Look")
            NavigationRow(
                icon = Icons.Default.Palette,
                title = "Appearance",
                subtitle = "Theme: ${ThemeManager.spec.name}",
                onClick = onNavigateToAppearance
            )

            SectionHeader(title = "Tuning")
            NavigationRow(
                icon = Icons.Default.Apps,
                title = "App rules and sensors",
                subtitle = "Settings per app, camera and microphone blocks",
                onClick = onNavigateToAppRules
            )
            ThermalSwitch()
            var restoreOnBoot by remember { mutableStateOf(TuningRepository.shouldRestoreProfileOnBoot()) }
            FeatureSwitchCard(
                title = "Reapply saved profile on boot",
                info = OptionInfoCatalog.get("reapply_profile"),
                description = "Restore the last applied tuning preset after reboot.",
                isChecked = restoreOnBoot,
                onCheckedChange = {
                    restoreOnBoot = it
                    TuningRepository.setRestoreProfileOnBoot(it)
                }
            )

            NavigationRow(
                icon = Icons.Default.Science,
                title = "Calibration",
                subtitle = if (learningStats.isCalibrated) "Measured ${learningStats.lastCalibratedTimestamp}" else "Not calibrated yet",
                onClick = onNavigateToCalibration
            )

            // Section 4: About & Repository
            SectionHeader(
                title = "About",
                subtitle = "Pox Kernel Project details and device specs"
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pox Kernel Manager",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BuildChannel.badge(BuildConfig.CHANNEL)?.let { ChannelBadge(it) }
                        }
                    }

                    HorizontalDivider()

                    val targetDeviceLabel = "Redmi Note 8 Pro (begonia / begoniain)"
                    val socLabel = "MediaTek Helio G90T (MT6785)"
                    val archLabel = "ARM64 v8.2-A (2x A76 + 6x A55)"
                    val repoUrl = "https://github.com/POX-project/pox-begonia-kernel"

                    SettingInfoRow("Target Device", targetDeviceLabel)
                    SettingInfoRow("SoC", socLabel)
                    SettingInfoRow("Architecture", archLabel)
                    SettingInfoRow("Maintainer", "TXO R (Pox Project)")

                    Spacer(modifier = Modifier.height(4.dp))

                    FilledTonalButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(repoUrl)
                            )
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Visit GitHub Repository")
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun NavigationRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    PoxCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null)
        }
    }
}

@Composable
private fun SettingInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
