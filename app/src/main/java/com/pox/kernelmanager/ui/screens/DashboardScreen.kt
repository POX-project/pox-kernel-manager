package com.pox.kernelmanager.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import com.pox.kernelmanager.ui.components.StorageHealthCard
import com.pox.kernelmanager.ui.components.springPress
import com.pox.kernelmanager.ui.components.segmentColors
import com.pox.kernelmanager.ui.components.segmentShape
import com.pox.kernelmanager.ui.components.segmentTrack
import com.pox.kernelmanager.ui.components.ChannelBadge
import com.pox.kernelmanager.ui.theme.LocalNavInset
import com.pox.kernelmanager.ui.theme.LocalThemeSpec
import com.pox.kernelmanager.data.model.DeviceInfo
import com.pox.kernelmanager.data.model.KprofilesLevel
import com.pox.kernelmanager.data.model.TuningFeature
import com.pox.kernelmanager.ui.viewmodel.FeaturesViewModel
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pox.kernelmanager.BuildConfig
import com.pox.kernelmanager.ui.components.ChargingDetailCard
import com.pox.kernelmanager.ui.components.PoxTopAppBar
import com.pox.kernelmanager.ui.components.SectionHeader
import com.pox.kernelmanager.ui.components.StatCard
import com.pox.kernelmanager.ui.components.StatusBadge
import com.pox.kernelmanager.ui.viewmodel.DashboardViewModel
import com.pox.kernelmanager.ui.theme.PoxCard

enum class DashboardDetailType {
    KERNEL_INFO,
    BATTERY_INFO,
    CPU_INFO,
    GPU_MEMORY_INFO
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    features: FeaturesViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()
    var activeDetail by remember { mutableStateOf<DashboardDetailType?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner.lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForegrounded()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onAppBackgrounded()
        }
    }

    Scaffold(
        topBar = {
            PoxTopAppBar(
                title = "Home",
                onRefresh = { viewModel.refresh() },
                isRefreshing = uiState.isLoading,
                onShare = { viewModel.shareKernelInfo() }
            )
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        modifier = modifier
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(paddingValues)
        ) {
            VanillaControlCard()

            val spec = LocalThemeSpec.current
            if (spec.showStatus) {
                StatusCard(
                    info = uiState.deviceInfo,
                    onClick = { activeDetail = DashboardDetailType.KERNEL_INFO }
                )
            }

            if (spec.showProfile) QuickProfileCard(features)

            val stats = uiState.stats
            // Either big core can be parked, so take whichever one is running.
            val big = stats.cpuCores.filter { it.coreId == 6 || it.coreId == 7 }
                .maxByOrNull { it.currentFreqMhz ?: 0 }
            val little = stats.cpuCores.firstOrNull { it.coreId == 0 }
            fun ratio(now: Int?, max: Int?) =
                if (now != null && max != null && max > 0) (now / max.toFloat()).coerceIn(0f, 1f) else 0f
            fun mhz(value: Int?) = value?.takeIf { it > 0 }?.let { "$it MHz" } ?: "Unavailable"
            val total = stats.ramTotalMb.coerceAtLeast(1)
            val tiles = listOf<@Composable (Modifier) -> Unit>(
                { modifier ->
                    StatCard(
                        title = "Big cores",
                        value = mhz(big?.currentFreqMhz),
                        icon = Icons.Default.Speed,
                        subtitle = stats.cpuUsagePercent?.let { "CPU load $it%" } ?: "Cortex-A76",
                        progress = ratio(big?.currentFreqMhz, big?.maxFreqMhz),
                        onClick = { activeDetail = DashboardDetailType.CPU_INFO }, modifier = modifier
                    )
                },
                { modifier ->
                    StatCard(
                        title = "Little cores",
                        value = mhz(little?.currentFreqMhz),
                        icon = Icons.Default.Memory,
                        subtitle = stats.cpuGovernor,
                        progress = ratio(little?.currentFreqMhz, little?.maxFreqMhz),
                        onClick = { activeDetail = DashboardDetailType.CPU_INFO }, modifier = modifier
                    )
                },
                { modifier ->
                    StatCard(
                        title = "GPU",
                        value = mhz(stats.gpuFreqMhz),
                        icon = Icons.Default.Games,
                        subtitle = stats.gpuLoadPercent.takeIf { it >= 0 }?.let { "Load $it%" } ?: "Load unavailable",
                        progress = stats.gpuLoadPercent.coerceAtLeast(0) / 100f,
                        onClick = { activeDetail = DashboardDetailType.GPU_MEMORY_INFO }, modifier = modifier
                    )
                },
                { modifier ->
                    StatCard(
                        title = "Memory",
                        value = "%.1f / %.1f GB".format(stats.ramUsedMb / 1024f, total / 1024f),
                        icon = Icons.Default.Storage,
                        subtitle = "ZRAM ${stats.zramUsedMb} MB",
                        progress = stats.ramUsedMb.toFloat() / total.toFloat(),
                        onClick = { activeDetail = DashboardDetailType.GPU_MEMORY_INFO }, modifier = modifier
                    )
                }
            )
            if (spec.showLive) {
                SectionHeader(title = "Live")
                tiles.chunked(spec.tileColumns.toInt().coerceIn(1, 2)).forEach { row ->
                    MetricRow { row.forEach { it(Modifier.weight(1f)) } }
                }
            }

            StorageHealthCard()
            if (spec.showBattery) {
                SectionHeader(title = "Battery")
                ChargingDetailCard(
                    stats = stats,
                    onClick = { activeDetail = DashboardDetailType.BATTERY_INFO }
                )
            }

            Spacer(modifier = Modifier.height(16.dp + LocalNavInset.current))
        }

        // Advanced Modal BottomSheet for Kernel & Hardware Details
        activeDetail?.let { detailType ->
            ModalBottomSheet(
                onDismissRequest = { activeDetail = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (detailType) {
                        DashboardDetailType.KERNEL_INFO -> {
                            Text(
                                text = "Kernel & Hardware Architecture",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            DetailRow("Release (UTS_RELEASE)", uiState.deviceInfo.kernelRelease)
                            DetailRow("Architecture", "ARM64 (aarch64 v8.2-A)")
                            DetailRow("SoC Platform", uiState.deviceInfo.socName)
                            DetailRow("Device Codename", "begonia / begoniain")
                            DetailRow("Variant", uiState.deviceInfo.kernelEdition)
                            DetailRow("Commit", uiState.deviceInfo.commitHash.ifBlank { "unknown" })
                            DetailRow("SELinux Policy", uiState.deviceInfo.selinuxStatus)
                            DetailRow("Root Solution", uiState.deviceInfo.rootProvider.displayName)
                            DetailRow("Sultan Debloat", "Active (CONFIG_SULTAN_DEBLOAT)")
                            DetailRow("Dynamic Fsync", "Active (/proc/perfmgr/dynamic_fsync)")
                            DetailRow("Wakelock Shield", "Active (/proc/perfmgr/wakelock_blocker)")
                        }

                        DashboardDetailType.BATTERY_INFO -> {
                            Text(
                                text = "Battery & Charging Subsystem",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            DetailRow("Battery Level", "${uiState.stats.batteryLevel}%")
                            DetailRow("Battery Temperature", "${uiState.stats.batteryTempC}°C")
                            DetailRow("Battery Voltage", "${uiState.stats.batteryVoltageMv} mV")
                            DetailRow("Instant Current", "${uiState.stats.batteryCurrentMa} mA")
                            DetailRow("Power Consumption / Rate", "${String.format("%.2f", uiState.stats.batteryWattageW)} W")
                            DetailRow("Charging State", if (uiState.stats.isCharging) "Charging" else "Discharging")
                            DetailRow("Hardware Bypass Mode", if (uiState.stats.isBypassActive) "ACTIVE (Power Port Only)" else "Inactive")
                            DetailRow("Proc Battery Status", "/proc/perfmgr/battery_status")
                            DetailRow("Bypass Node", "/sys/kernel/battery_protection/bypass_mode")
                            DetailRow("Thermal Guard Trip", "/sys/kernel/battery_protection/temp_limit")
                            DetailRow("PC USB SDP Limit", "Locked at 500mA (Motherboard Guard)")
                        }

                        DashboardDetailType.CPU_INFO -> {
                            Text(
                                text = "CPU Complex & Scheduler",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            DetailRow("Architecture", "Octa-Core Big.LITTLE (2x A76 + 6x A55)")
                            DetailRow("Active Governor", uiState.stats.cpuGovernor)
                            DetailRow("Schedutil Tune", "/sys/devices/system/cpu/cpufreq/schedutil")
                            DetailRow("BORE Scheduler", "Burst-Oriented Response Enhancer Active")
                            DetailRow("EAS Energy Model", "WALT & C-State Aware Active")
                            DetailRow("OPP Voltage Guard", "Armed • Brownout & Freeze Shield Active")
                            uiState.stats.cpuCores.forEach { core ->
                                val clusterName = if (core.isBigCore) "Big A76" else "LITTLE A55"
                                DetailRow("Core ${core.coreId} ($clusterName)", "${core.currentFreqMhz} MHz (${core.minFreqMhz}-${core.maxFreqMhz} MHz)")
                            }
                        }

                        DashboardDetailType.GPU_MEMORY_INFO -> {
                            Text(
                                text = "GPU & Memory Compression",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            DetailRow("GPU Model", "ARM Mali-G76 MC4 (Bifrost)")
                            DetailRow("GPU Frequency", uiState.stats.gpuFreqMhz.takeIf { it > 0 }?.let { "$it MHz" } ?: "Unavailable")
                            DetailRow("GPU Active Load", uiState.stats.gpuLoadPercent.takeIf { it >= 0 }?.let { "$it%" } ?: "Unavailable")
                            DetailRow("Physical RAM", "${uiState.stats.ramUsedMb} MB / ${uiState.stats.ramTotalMb} MB")
                            DetailRow("ZRAM Cushion", "${uiState.stats.zramUsedMb} MB")
                            DetailRow("Compression Ratio", "${String.format("%.2f", uiState.stats.zramCompRatio)}x (zstd-percpu)")
                            DetailRow("VM Swappiness", "/proc/sys/vm/swappiness (Tuned: 100)")
                            DetailRow("VFS Cache Pressure", "/proc/sys/vm/vfs_cache_pressure (Tuned: 100)")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { activeDetail = null },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close Details")
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun MetricRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

/** What is running: kernel version, root and SELinux at a glance. */
@Composable
private fun StatusCard(info: DeviceInfo, onClick: () -> Unit) {
    val version = Regex("Pox-v([0-9][0-9.]*)").find(info.kernelRelease)?.groupValues?.get(1)
    PoxCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (version != null) "Pox $version" else info.kernelEdition.ifEmpty { "Kernel" },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                info.buildChannel?.let { ChannelBadge(it) }
            }
            Text(
                text = info.kernelRelease.ifEmpty { "Reading kernel release" },
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(
                    if (info.rootGranted) "Root: ${info.rootProvider.displayName}" else "Root: not granted",
                    "SELinux ${info.selinuxStatus}",
                    "NoMount".takeIf { info.noMountActive }
                ).joinToString("  •  "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** The most common action, one tap from launch. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickProfileCard(viewModel: FeaturesViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val supported = state.features.rootGranted && (
        state.features.isSupported(TuningFeature.KPROFILES) ||
            state.features.isSupported(TuningFeature.GAMING_MODE)
        )
    if (!supported) return
    val choices = listOf(KprofilesLevel.BATTERY, KprofilesLevel.BALANCED, KprofilesLevel.PERFORMANCE)
    PoxCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Profile", style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().segmentTrack()) {
                choices.forEachIndexed { index, level ->
                    val press = remember { MutableInteractionSource() }
                    SegmentedButton(
                        modifier = Modifier.springPress(press), interactionSource = press,
                        selected = state.features.kprofilesMode == level,
                        onClick = { viewModel.setKprofilesMode(level) },
                        shape = segmentShape(index, choices.size),
                        colors = segmentColors(),
                        icon = {}
                    ) { Text(level.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) }
                }
            }
            Text(
                state.features.kprofilesMode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f, fill = false)
        )
    }
}
