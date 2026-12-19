package com.pox.kernelmanager.ui.screens

import com.pox.kernelmanager.ui.components.PoxSlider
import com.pox.kernelmanager.ui.components.PoxSwitch
import com.pox.kernelmanager.ui.theme.LocalNavInset
import com.pox.kernelmanager.ui.components.Choice
import com.pox.kernelmanager.ui.components.ChoiceRow
import com.pox.kernelmanager.ui.components.InfoButton
import com.pox.kernelmanager.ui.components.InfoLabel
import com.pox.kernelmanager.ui.info.OptionInfoCatalog
import com.pox.kernelmanager.ui.theme.PoxCard
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pox.kernelmanager.data.model.CustomColorProfile
import com.pox.kernelmanager.data.model.CustomKprofile
import com.pox.kernelmanager.data.model.TuningFeature
import com.pox.kernelmanager.data.model.GamingModeLevel
import com.pox.kernelmanager.data.model.KprofilesLevel
import com.pox.kernelmanager.data.model.HealthCalibrationMode
import com.pox.kernelmanager.ui.components.*
import com.pox.kernelmanager.ui.viewmodel.FeaturesViewModel

/** The groups the Controls tab is split into. */
enum class TuneCategory(val label: String) {
    PERFORMANCE("Performance"),
    BATTERY("Battery"),
    DISPLAY("Display & audio"),
    MEMORY("Memory"),
    SCHEDULER("Scheduler"),
    NETWORK("Network"),
    MEDIA("Camera & torch"),
    STORAGE("Storage"),
    HEALTH("Health")
}

@Composable
fun FeaturesScreenContent(
    viewModel: FeaturesViewModel,
    category: TuneCategory,
    onOverclock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = remember(category) { androidx.compose.foundation.ScrollState(0) }
    var showCreateKprofileDialog by remember { mutableStateOf(false) }
    var showCreateColorDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(bottom = LocalNavInset.current)
        ) {
            RootStatusBanner(
                granted = uiState.features.rootGranted,
                providerLabel = uiState.features.rootProviderLabel
            )

            // 0. Active Bound Preset Banner
            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Bound Mode: ${uiState.boundModeTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (uiState.isAdvancedCustomized) {
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    ) {
                                        Text(
                                            text = "CUSTOMIZED",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (uiState.isAdvancedCustomized) {
                                    "Fine-tuned from bound preset. Tap reset to re-bind to mode defaults."
                                } else {
                                    "Advanced controls are bound to this active preset. Modifying values below customizes it."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    if (uiState.isAdvancedCustomized) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.resetToBoundModeDefaults() },
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reset to Mode Defaults",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            if (category == TuneCategory.PERFORMANCE) {
            // 1. Kprofiles & Gaming Governor
            SectionHeader(
                title = "Kprofiles & Gaming Performance Governor",
                subtitle = "In-kernel profile modes (/sys/kernel/kprofiles/kp_mode) & MediaTek perfmgr"
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kprofiles Mode (kp_mode)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Mode ${uiState.features.kprofilesMode.value}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        KprofilesLevel.entries.forEachIndexed { index, level ->
                            Choice(
                                selected = uiState.features.kprofilesMode == level,
                                onClick = { viewModel.setKprofilesMode(level) },
                                enabled = uiState.features.isSupported(TuningFeature.KPROFILES) || uiState.features.isSupported(TuningFeature.GAMING_MODE)
                            ) {
                                Text(
                                    text = when (level) {
                                        KprofilesLevel.DISABLED -> "None"
                                        KprofilesLevel.BATTERY -> "Battery"
                                        KprofilesLevel.BALANCED -> "Balanced"
                                        KprofilesLevel.PERFORMANCE -> "Perf"
                                        KprofilesLevel.CUSTOM -> "Custom"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = uiState.features.kprofilesMode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FeatureSwitchCard(
                title = "Auto-KP Screen-Off Saver",
                info = OptionInfoCatalog.forFeature("KPROFILES"),
                description = "Automatically forces Battery profile (Mode 1) on screen lock and restores profile upon display wake (/sys/kernel/kprofiles/auto_kp)",
                isChecked = uiState.features.autoKpEnabled,
                onCheckedChange = { viewModel.setAutoKp(it) },
                icon = Icons.Default.BrightnessAuto,
                enabled = uiState.features.isSupported(TuningFeature.KPROFILES) || uiState.features.isSupported(TuningFeature.GAMING_MODE)
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Kprofiles & Presets",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "One-tap user-tailored kernel tuning presets",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showCreateKprofileDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Create", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    uiState.customKprofiles.forEach { profile ->
                        val isActive = uiState.features.kprofilesMode == KprofilesLevel.CUSTOM &&
                            uiState.features.activeKprofileId == profile.id
                        PoxCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActive)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else
                                    MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = profile.name,
                                            modifier = Modifier.weight(1f, fill = false),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (profile.isPreset) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = MaterialTheme.shapes.extraSmall,
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = "PRESET",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (isActive) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = MaterialTheme.shapes.extraSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = "ACTIVE",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontSize = androidx.compose.ui.unit.TextUnit(9f, androidx.compose.ui.unit.TextUnitType.Sp),
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (profile.description.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = profile.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!profile.isPreset) {
                                        IconButton(
                                            onClick = { viewModel.deleteCustomKprofile(profile.id) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { viewModel.applyCustomKprofile(profile) },
                                        enabled = !isActive,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text(if (isActive) "Active" else "Apply", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Active POX Gaming Level",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        GamingModeLevel.entries.forEachIndexed { index, level ->
                            Choice(
                                selected = uiState.features.gamingMode == level,
                                onClick = { viewModel.setGamingMode(level) },
                                enabled = uiState.features.isSupported(TuningFeature.GAMING_MODE)
                            ) {
                                Text(
                                    text = when (level) {
                                        GamingModeLevel.POWERSAVE -> "Powersave"
                                        GamingModeLevel.BALANCED -> "Balanced"
                                        GamingModeLevel.GAMING -> "Gaming"
                                        GamingModeLevel.EXTREME -> "Extreme"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (uiState.features.isSupported(TuningFeature.GAMING_MODE)) {
                            uiState.features.gamingMode.description
                        } else {
                            "/proc/perfmgr is unavailable - grant root to enable"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            FeatureSwitchCard(
                title = "FPSGO Touch Boost",
                info = OptionInfoCatalog.forFeature("TOUCH_BOOST"),
                description = "Raises the target OPP on touch via /proc/perfmgr/tchbst/user/usrtch",
                isChecked = uiState.features.touchBoost240Hz,
                onCheckedChange = { viewModel.setTouchBoost(it) },
                icon = Icons.Default.TouchApp,
                enabled = uiState.features.isSupported(TuningFeature.TOUCH_BOOST)
            )

            PoxCard(
                onClick = onOverclock,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Overclock", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Off until you switch it on; a reboot returns to stock",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                }
            }
            }
            if (category == TuneCategory.HEALTH) {
            // 2. Phone Health & Silicon Table Calibration
            SectionHeader(
                title = "Phone Health & Silicon Table Calibration",
                subtitle = "Battery degradation adaptation, zero-brownout OPP guard & anti-freeze watchdog"
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Silicon Health Calibration Mode",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Default.HealthAndSafety,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Dynamic OPP voltage droop compensation: calibrates big-core frequency ceilings to real battery internal resistance and temperature to eliminate voltage sags and PMIC UVLO panics.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        HealthCalibrationMode.entries.forEachIndexed { index, mode ->
                            Choice(
                                selected = uiState.features.healthCalibrationMode == mode,
                                onClick = { viewModel.setHealthCalibrationMode(mode) },
                                enabled = uiState.features.isSupported(TuningFeature.PHONE_HEALTH_CALIBRATION) || uiState.features.isSupported(TuningFeature.GAMING_MODE)
                            ) {
                                Text(
                                    text = when (mode) {
                                        HealthCalibrationMode.DISABLED -> "Off"
                                        HealthCalibrationMode.AUTO_ADAPTIVE -> "Adaptive"
                                        HealthCalibrationMode.PERF_GUARD -> "Guard"
                                        HealthCalibrationMode.LONGEVITY -> "Longevity"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = uiState.features.healthCalibrationMode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = uiState.features.healthStatusSummary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            FeatureSwitchCard(
                title = "OPP Voltage Brownout Guard & Anti-Freeze",
                info = OptionInfoCatalog.forFeature("PHONE_HEALTH_CALIBRATION"),
                description = "Prevents Cortex-A76 big core voltage collapse on degraded or low cells, elevating Little A55 schedutil up-ramp to guarantee 0 UI freezes",
                isChecked = uiState.features.oppVoltageGuard,
                onCheckedChange = { viewModel.setOppVoltageGuard(it) },
                icon = Icons.Default.Shield,
                enabled = uiState.features.isSupported(TuningFeature.PHONE_HEALTH_CALIBRATION) || uiState.features.isSupported(TuningFeature.GAMING_MODE)
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Touch Sensitivity & Response Rate",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        val levels = listOf("Normal", "Gaming", "Sensitive", "Ultra")
                        levels.forEachIndexed { index, name ->
                            Choice(
                                selected = uiState.features.touchSensitivity == index,
                                onClick = { viewModel.setTouchSensitivity(index) },
                                enabled = uiState.features.isSupported(TuningFeature.TOUCH_SENSITIVITY)
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            }
            if (category == TuneCategory.BATTERY) {
            // 2. Battery & Direct Bypass
            SectionHeader(
                title = "Smart Battery & Bypass Charging",
                subtitle = "Direct hardware bypass & battery longevity ceilings"
            )

            FeatureSwitchCard(
                title = "Hardware Fast Charging",
                info = OptionInfoCatalog.forFeature("FAST_CHARGE"),
                description = "Hardware fast charging negotiation with custom wattage locking (/proc/perfmgr/fast_charge)",
                isChecked = uiState.features.fastChargeEnabled,
                onCheckedChange = { viewModel.toggleFastCharge(it) },
                icon = Icons.Default.FlashOn,
                enabled = uiState.features.isSupported(TuningFeature.FAST_CHARGE)
            )

            if (uiState.features.fastChargeEnabled) {
                var wattInputText by remember(uiState.features.chargeWatt) {
                    mutableStateOf(uiState.features.chargeWatt.toString())
                }

                PoxCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Charging Wattage Locking",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${uiState.features.chargeWatt}W Locked",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text(
                            text = "Locks charging power to this exact wattage on dedicated AC/wall chargers (DCP/PE). On USB-PD, requests matching power profile.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val maxWatt = 18
                        val presets = listOf(5, 10, 12, 15, 18)

                        OutlinedTextField(
                            value = wattInputText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }.take(2)
                                wattInputText = filtered
                                val parsed = filtered.toIntOrNull()
                                if (parsed != null && parsed in 5..maxWatt) {
                                    viewModel.setChargeWatt(parsed)
                                }
                            },
                            label = { Text("Target Wattage (5W - ${maxWatt}W Hardware Max)") },
                            suffix = { Text("W") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Quick Presets",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            presets.forEach { preset ->
                                FilterChip(
                                    selected = uiState.features.chargeWatt == preset,
                                    onClick = {
                                        wattInputText = preset.toString()
                                        viewModel.setChargeWatt(preset)
                                    },
                                    label = { Text("${preset}W", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                        Text(
                            text = "USB-PD Negotiation Limits",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Sets adapter negotiation boundaries when connected to a USB-PD charger.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Min PD: ${uiState.features.pdMinWatt}W",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(5, 9, 12, 15).forEach { preset ->
                                FilterChip(
                                    selected = uiState.features.pdMinWatt == preset,
                                    onClick = { viewModel.setPdMinWatt(preset) },
                                    label = { Text("${preset}W", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Text(
                            text = "Max PD: ${uiState.features.pdMaxWatt}W",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        val pdMaxPresets = listOf(10, 12, 15, 18)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pdMaxPresets.forEach { preset ->
                                FilterChip(
                                    selected = uiState.features.pdMaxWatt == preset,
                                    onClick = { viewModel.setPdMaxWatt(preset) },
                                    label = { Text("${preset}W", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "⚡ Non-PD Chargers: Power is locked strictly at ${uiState.features.chargeWatt}W.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "🛡️ PC Host Ports: Locked at 500mA (USB 2.0 SDP) to prevent motherboard port trip.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            FeatureSwitchCard(
                title = "Direct-Power Bypass Mode",
                info = OptionInfoCatalog.forFeature("BYPASS_CHARGING"),
                description = "Power phone directly via charger port, halting battery heating and degradation during gaming or heavy workloads",
                isChecked = uiState.features.bypassCharging,
                onCheckedChange = { viewModel.toggleBypassCharging(it) },
                icon = Icons.Default.ElectricBolt,
                enabled = uiState.features.isSupported(TuningFeature.BYPASS_CHARGING)
            )

            FeatureSliderCard(
                title = "Charging Stop Limit",
                info = OptionInfoCatalog.forFeature("CHARGE_LIMIT"),
                valueLabel = "${uiState.features.chargeLimitPercent}%",
                description = "Stops charging when battery reaches this threshold to prolong lifespan",
                value = uiState.features.chargeLimitPercent.toFloat(),
                valueRange = 50f..100f,
                steps = 9,
                formatLabel = { "${it.toInt()}%" },
                onValueConfirmed = { viewModel.setChargeLimit(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.CHARGE_LIMIT)
            )

            // Quick preset chips for Charge Limit
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(65, 80, 90, 100).forEach { preset ->
                    FilterChip(
                        selected = uiState.features.chargeLimitPercent == preset,
                        onClick = { viewModel.setChargeLimit(preset) },
                        label = { Text("${preset}% Cap", style = MaterialTheme.typography.labelSmall) },
                        enabled = uiState.features.isSupported(TuningFeature.CHARGE_LIMIT)
                    )
                }
            }

            FeatureSwitchCard(
                title = "Hardware Thermal Guard",
                info = OptionInfoCatalog.forFeature("THERMAL_GUARD"),
                description = "Clamps charging current when battery temperature exceeds ${uiState.features.tempLimitC}°C",
                isChecked = uiState.features.thermalGuardEnabled,
                onCheckedChange = { viewModel.toggleThermalGuard(it, uiState.features.tempLimitC) },
                icon = Icons.Default.Thermostat,
                enabled = uiState.features.isSupported(TuningFeature.THERMAL_GUARD)
            )

            UnsupportedReason(uiState.features.reasonFor(TuningFeature.THERMAL_GUARD))

            }
            if (category == TuneCategory.MEDIA) {
            // 3. Media & Camera Studio (begonia-specific MT6785 ISP & PMIC features)
            SectionHeader(
                title = "Media & Camera Studio",
                subtitle = "Sensor mode, display preview, and torch controls"
            )

                FeatureSwitchCard(
                    title = "Camera 4K60 FPS Mode",
                    info = OptionInfoCatalog.forFeature("CAMERA_4K60"),
                    description = "Requests a 60 FPS mode from supported GW1 sensor drivers. Recording also depends on the ROM and encoder.",
                    isChecked = uiState.features.camera4k60Enabled,
                    onCheckedChange = { viewModel.toggleCamera4k60(it) },
                    icon = Icons.Default.Videocam,
                    enabled = uiState.features.isSupported(TuningFeature.CAMERA_4K60)
                )

                FeatureSwitchCard(
                    title = "Cinema Display Preview",
                    info = OptionInfoCatalog.forFeature("CAMERA_SLOG3"),
                    description = "Applies the cinema color preset to the display.",
                    isChecked = uiState.features.slog3Enabled,
                    onCheckedChange = { viewModel.toggleSlog3(it) },
                    icon = Icons.Default.Movie,
                    enabled = uiState.features.isSupported(TuningFeature.CAMERA_SLOG3)
                )

                val torchLevel = uiState.features.torchBrightness.coerceIn(0, 10)
                val torchLabel = when (torchLevel) {
                    0 -> "Off"
                    1 -> "Level 1 (25mA • Bedside)"
                    2 -> "Level 2 (50mA)"
                    3 -> "Level 3 (75mA)"
                    4 -> "Level 4 (100mA • Stock)"
                    5 -> "Level 5 (137mA)"
                    6 -> "Level 6 (175mA • High)"
                    7 -> "Level 7 (212mA)"
                    8 -> "Level 8 (250mA • Very High)"
                    9 -> "Level 9 (287mA)"
                    10 -> "Level 10 (325mA • Max Overdrive)"
                    else -> "Level $torchLevel/10"
                }

                FeatureSliderCard(
                    title = "BegoTorch Hardware Overdrive",
                    info = OptionInfoCatalog.forFeature("TORCH_BRIGHTNESS"),
                    valueLabel = torchLabel,
                    description = "Direct MT6360 PMIC 10-step graded torch current (/proc/perfmgr/torch_brightness clamped at 325mA)",
                    value = torchLevel.toFloat(),
                    valueRange = 0f..10f,
                    steps = 9,
                    formatLabel = {
                        val lvl = it.toInt()
                        when (lvl) {
                            0 -> "OFF"
                            10 -> "Level 10 (325mA • Max Overdrive)"
                            else -> "Level $lvl/10"
                        }
                    },
                    onValueConfirmed = { viewModel.setTorchBrightness(it.toInt()) },
                    enabled = uiState.features.isSupported(TuningFeature.TORCH_BRIGHTNESS)
                )

            }
            if (category == TuneCategory.NETWORK) {
            // 4. Network & Tethering
            SectionHeader(
                title = "Network & Tethering",
                subtitle = "High-speed TCP pacing & tethering hotspot uncap"
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "TCP Congestion Algorithm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Kernel TCP pacing engine (/proc/sys/net/ipv4/tcp_congestion_control)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                    )
                    val available = if (uiState.features.availableTcpCongestions.isNotEmpty()) {
                        uiState.features.availableTcpCongestions
                    } else listOf("bbr", "westwood", "cubic")
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        available.take(4).forEachIndexed { index, algo ->
                            Choice(
                                selected = uiState.features.tcpCongestion.equals(algo, ignoreCase = true),
                                onClick = { viewModel.setTcpCongestion(algo) },
                                enabled = uiState.features.isSupported(TuningFeature.TCP_CONGESTION)
                            ) {
                                Text(algo.uppercase(), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            FeatureSwitchCard(
                title = "Tethering TTL 64 / HL 64 Hotspot Uncap",
                info = OptionInfoCatalog.forFeature("TTL_64"),
                description = "Applies netfilter mangle rules to bypass carrier hotspot tethering throttle",
                isChecked = uiState.features.ttl64Enabled,
                onCheckedChange = { viewModel.toggleTtl64(it) },
                icon = Icons.Default.WifiTethering,
                enabled = uiState.features.isSupported(TuningFeature.TTL_64)
            )

            }
            if (category == TuneCategory.SCHEDULER) {
            // 5. Advanced Kernel Scheduler & BORE
            SectionHeader(
                title = "Advanced Kernel Scheduler & BORE",
                subtitle = "BORE burst response, WALT tracking & C-state awareness"
            )

            FeatureSwitchCard(
                title = "BORE Burst Response Enhancer",
                info = OptionInfoCatalog.forFeature("BORE_SCHEDULER"),
                description = "Uses task burst length when calculating scheduler priority.",
                isChecked = uiState.features.schedBoreEnabled,
                onCheckedChange = { viewModel.setSchedBore(it) },
                icon = Icons.Default.Bolt,
                enabled = uiState.features.isSupported(TuningFeature.BORE_SCHEDULER) || uiState.features.rootGranted
            )

            FeatureSliderCard(
                title = "BORE Burst Penalty Scale",
                info = OptionInfoCatalog.get("bore_scale"),
                valueLabel = "${uiState.features.schedBurstPenaltyScale}",
                description = "Penalty multiplier (0-4095, default 1536) governing how rapidly continuous background tasks lose priority",
                value = uiState.features.schedBurstPenaltyScale.toFloat(),
                valueRange = 0f..4095f,
                steps = 15,
                formatLabel = { "${it.toInt()}" },
                onValueConfirmed = { viewModel.setSchedBurstPenaltyScale(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.BORE_SCHEDULER) || uiState.features.rootGranted
            )

            FeatureSliderCard(
                title = "BORE Burst Penalty Offset",
                info = OptionInfoCatalog.get("bore_offset"),
                valueLabel = "${uiState.features.schedBurstPenaltyOffset}",
                description = "Baseline burst duration offset before penalty scaling engages (0-63, default 24)",
                value = uiState.features.schedBurstPenaltyOffset.toFloat(),
                valueRange = 0f..63f,
                steps = 14,
                formatLabel = { "${it.toInt()}" },
                onValueConfirmed = { viewModel.setSchedBurstPenaltyOffset(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.BORE_SCHEDULER) || uiState.features.rootGranted
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "BORE Child Penalty Inheritance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Controls how newly spawned fork/clone child tasks inherit burst penalties from parent threads (0=None, 1=Parent, 2=Topological Tree)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        val inheritOptions = listOf("None", "Parent", "Tree")
                        inheritOptions.forEachIndexed { index, name ->
                            Choice(
                                selected = uiState.features.schedBurstInheritType == index,
                                onClick = { viewModel.setSchedBurstInheritType(index) },
                                enabled = uiState.features.isSupported(TuningFeature.BORE_SCHEDULER) || uiState.features.rootGranted
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            FeatureSwitchCard(
                title = "Power-Efficient Workqueues",
                info = OptionInfoCatalog.forFeature("WORKQUEUE_POWER_EFFICIENT"),
                description = "Groups unbound workqueues to avoid waking idle CPU cores (/sys/module/workqueue/parameters/power_efficient)",
                isChecked = uiState.features.wqPowerEfficient,
                onCheckedChange = { viewModel.toggleWqPowerEfficient(it) },
                icon = Icons.Default.BatterySaver,
                enabled = uiState.features.isSupported(TuningFeature.WORKQUEUE_POWER_EFFICIENT)
            )

            FeatureSwitchCard(
                title = "WALT CPU Utilization",
                info = OptionInfoCatalog.forFeature("WALT_CPU_UTIL"),
                description = "Uses Window-Assisted Load Tracking for faster CPU frequency ramp-up (/proc/sys/kernel/sched_use_walt_cpu_util)",
                isChecked = uiState.features.waltCpuUtil,
                onCheckedChange = { viewModel.toggleWaltCpuUtil(it) },
                icon = Icons.Default.Speed,
                enabled = uiState.features.isSupported(TuningFeature.WALT_CPU_UTIL)
            )

            FeatureSwitchCard(
                title = "WALT Task Utilization",
                info = OptionInfoCatalog.forFeature("WALT_TASK_UTIL"),
                description = "Uses WALT task load signals for task placement on optimal cores (/proc/sys/kernel/sched_use_walt_task_util)",
                isChecked = uiState.features.waltTaskUtil,
                onCheckedChange = { viewModel.toggleWaltTaskUtil(it) },
                icon = Icons.Default.Insights,
                enabled = uiState.features.isSupported(TuningFeature.WALT_TASK_UTIL)
            )

            FeatureSwitchCard(
                title = "C-State Aware Scheduling",
                info = OptionInfoCatalog.forFeature("SCHED_CSTATE_AWARE"),
                description = "Prefers waking CPUs in shallower idle states to save energy and latency (/proc/sys/kernel/sched_cstate_aware)",
                isChecked = uiState.features.schedCstateAware,
                onCheckedChange = { viewModel.toggleSchedCstateAware(it) },
                icon = Icons.Default.PowerSettingsNew,
                enabled = uiState.features.isSupported(TuningFeature.SCHED_CSTATE_AWARE)
            )

            }
            if (category == TuneCategory.MEMORY) {
            // 6. Memory & HyperOS xswapd Subsystem
            SectionHeader(
                title = "Memory Management & xswapd",
                subtitle = "VM swappiness, asynchronous per-memcg page swap & compressor"
            )

            FeatureSliderCard(
                title = "VM Swappiness",
                info = OptionInfoCatalog.forFeature("VM_SWAPPINESS"),
                valueLabel = "${uiState.features.vmSwappiness}",
                description = "Aggressiveness of kernel page swapping to zRAM (/proc/sys/vm/swappiness)",
                value = uiState.features.vmSwappiness.toFloat(),
                valueRange = 0f..100f,
                steps = 19,
                formatLabel = { "${it.toInt()}" },
                onValueConfirmed = { viewModel.setVmSwappiness(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.VM_SWAPPINESS)
            )

            FeatureSwitchCard(
                title = "xswapd Background Engine",
                info = OptionInfoCatalog.forFeature("XSWAPD"),
                description = "Offloads memory swap compression to unbound kernel workers, preventing binder stalls and launcher redraws",
                isChecked = uiState.features.xswapdEnabled,
                onCheckedChange = { viewModel.toggleXswapd(it) },
                icon = Icons.Default.Compress,
                enabled = uiState.features.isSupported(TuningFeature.XSWAPD)
            )

                UnsupportedReason(uiState.features.reasonFor(TuningFeature.XSWAPD))

                PoxCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Force Memory Reclaim",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Triggers an immediate 100MB xswapd reclaim pass across all apps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        FilledTonalButton(
                            onClick = { viewModel.triggerXswapdReclaim() },
                            enabled = uiState.features.isSupported(TuningFeature.XSWAPD),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Reclaim")
                        }
                    }
                }

            }
            if (category == TuneCategory.DISPLAY) {
            // 7. Display, Touch, Audio & Haptics
            SectionHeader(
                title = "Display, Touch, Audio & Haptics",
                subtitle = "Calibrated color profiles, audio amplifier boost & tactile feedback"
            )

            FeatureSwitchCard(
                title = "Double Tap to Wake (DT2W)",
                info = OptionInfoCatalog.forFeature("DT2W"),
                description = "Wake screen by double tapping touch panel in deep sleep",
                isChecked = uiState.features.doubleTapToWake,
                onCheckedChange = { viewModel.toggleDt2w(it) },
                icon = Icons.Default.TouchApp,
                enabled = uiState.features.isSupported(TuningFeature.DT2W)
            )

            FeatureSwitchCard(
                title = "True Tone Liquid Retina D65",
                info = OptionInfoCatalog.forFeature("TRUE_TONE"),
                description = "Calibrated D65 color balance reference profile for begonia LCD (/proc/perfmgr/true_tone)",
                isChecked = uiState.features.trueToneDisplay,
                onCheckedChange = { viewModel.toggleTrueTone(it) },
                icon = Icons.Default.Palette,
                enabled = uiState.features.isSupported(TuningFeature.TRUE_TONE)
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Display Color Profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        val profiles = listOf("Standard", "D65 Ref", "Vivid", "Cinema", "Custom")
                        profiles.forEachIndexed { index, name ->
                            Choice(
                                selected = uiState.features.colorMode == index,
                                onClick = { viewModel.setColorMode(index) },
                                enabled = uiState.features.isSupported(TuningFeature.COLOR_MODE)
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Custom Color Profiles",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Hardware saturation, contrast & tone curve tables",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { showCreateColorDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("New", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    uiState.customColorProfiles.forEach { profile ->
                        val isColorActive = uiState.features.colorMode == 4 &&
                            uiState.features.activeColorProfileId == profile.id
                        PoxCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            shape = MaterialTheme.shapes.small,
                            colors = CardDefaults.cardColors(
                                containerColor = if (isColorActive)
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else
                                    MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = profile.name,
                                            modifier = Modifier.weight(1f, fill = false),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (profile.isPreset) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = MaterialTheme.shapes.extraSmall,
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = "PRESET",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = androidx.compose.ui.unit.TextUnit(8f, androidx.compose.ui.unit.TextUnitType.Sp),
                                                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Sat: ${profile.saturation} | Con: ${profile.contrast} | Bri: ${profile.brightness} | Adj: ${profile.saturationAdjustment}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (!profile.isPreset) {
                                        IconButton(
                                            onClick = { viewModel.deleteCustomColorProfile(profile.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { viewModel.applyCustomColorProfile(profile) },
                                        enabled = !isColorActive,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(if (isColorActive) "Active" else "Apply", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "High Brightness Mode (HBM)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        val hbmLevels = listOf("Off", "L1 Boost", "L2 High", "L3 Peak")
                        hbmLevels.forEachIndexed { index, name ->
                            Choice(
                                selected = uiState.features.hbmMode == index,
                                onClick = { viewModel.setHbmMode(index) },
                                enabled = uiState.features.isSupported(TuningFeature.HBM_MODE)
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            FeatureSliderCard(
                title = "Headphone Analog Gain",
                info = OptionInfoCatalog.forFeature("HEADPHONE_GAIN"),
                valueLabel = "+${uiState.features.headphoneGainDb} dB",
                description = "Hardware audio amplifier gain boost for 3.5mm analog output (/proc/perfmgr/headphone_gain)",
                value = uiState.features.headphoneGainDb.toFloat(),
                valueRange = 0f..8f,
                steps = 7,
                formatLabel = { "+${it.toInt()} dB" },
                onValueConfirmed = { viewModel.setHeadphoneGain(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.HEADPHONE_GAIN)
            )

            FeatureSliderCard(
                title = "Microphone Analog Gain",
                info = OptionInfoCatalog.forFeature("MIC_GAIN"),
                valueLabel = "Level ${uiState.features.micGainLevel}",
                description = "Direct hardware microphone input sensitivity boost (/proc/perfmgr/mic_gain)",
                value = uiState.features.micGainLevel.toFloat(),
                valueRange = 0f..4f,
                steps = 3,
                formatLabel = { "Level ${it.toInt()}" },
                onValueConfirmed = { viewModel.setMicGain(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.MIC_GAIN)
            )

            PoxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Active Microphone",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            val activeLabel = when (uiState.features.activeMicMode) {
                                0 -> "Main (Bottom)"
                                1 -> "Top (Secondary)"
                                2 -> "Headset"
                                3 -> "Dual Mic"
                                else -> "Main"
                            }
                            Text(
                                text = activeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Hardware microphone routing (/proc/perfmgr/active_mic & QS tile)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                    )
                    ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                        val micOptions = listOf("Main", "Top", "Headset", "Dual")
                        micOptions.forEachIndexed { index, name ->
                            Choice(
                                selected = uiState.features.activeMicMode == index,
                                onClick = { viewModel.setActiveMic(index) },
                                enabled = uiState.features.isSupported(TuningFeature.ACTIVE_MIC)
                            ) {
                                Text(name, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            FeatureSwitchCard(
                title = "Wakelock Blocker",
                info = OptionInfoCatalog.forFeature("WAKELOCK_BLOCKER"),
                description = "Blocks a kernel-defined list of wake sources.",
                isChecked = uiState.features.wakelockBlockerEnabled,
                onCheckedChange = { viewModel.toggleWakelockBlocker(it) },
                icon = Icons.Default.Bedtime,
                enabled = uiState.features.isSupported(TuningFeature.WAKELOCK_BLOCKER)
            )

            FeatureSliderCard(
                title = "Hardware Vibrator Strength",
                info = OptionInfoCatalog.forFeature("VIBRATOR_STRENGTH"),
                valueLabel = "${uiState.features.vibratorStrengthPercent}%",
                description = "Selects the vibrator driver’s strength step.",
                value = uiState.features.vibratorStrengthPercent.toFloat(),
                valueRange = 0f..100f,
                steps = 13,
                formatLabel = { "${it.toInt()}%" },
                onValueConfirmed = { viewModel.setVibratorStrength(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.VIBRATOR_STRENGTH)
            )

            }
            if (category == TuneCategory.STORAGE) {
            // 8. Storage & Filesystem
            SectionHeader(title = "Storage & USB")

            FeatureSwitchCard(
                title = "DriveDroid CD-ROM mode",
                info = OptionInfoCatalog.forFeature("DRIVEDROID"),
                description = "New USB backing media opens as a read-only CD-ROM. Eject and reload the image to change its mode.",
                isChecked = uiState.features.driveDroidCdrom,
                onCheckedChange = { viewModel.toggleDriveDroidCdrom(it) },
                icon = Icons.Default.Album,
                enabled = uiState.features.isSupported(TuningFeature.DRIVEDROID)
            )

            UnsupportedReason(uiState.features.reasonFor(TuningFeature.DRIVEDROID))

            FeatureSliderCard(
                title = "UFS Queue Readahead",
                info = OptionInfoCatalog.forFeature("READ_AHEAD"),
                valueLabel = "${uiState.features.readAheadKb} KB",
                description = "Readahead buffer size for sequential flash throughput",
                value = uiState.features.readAheadKb.toFloat(),
                valueRange = 64f..512f,
                steps = 6,
                formatLabel = { "${it.toInt()} KB" },
                onValueConfirmed = { viewModel.setReadAhead(it.toInt()) },
                enabled = uiState.features.isSupported(TuningFeature.READ_AHEAD)
            )
            UnsupportedReason(uiState.features.reasonFor(TuningFeature.READ_AHEAD))

            if (uiState.features.availableSchedulers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                InfoLabel(
                    text = "I/O SCHEDULER",
                    info = OptionInfoCatalog.get("io_scheduler"),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                ChoiceRow(modifier = Modifier.padding(horizontal = 16.dp)) {
                    uiState.features.availableSchedulers.forEachIndexed { index, scheduler ->
                        Choice(
                            selected = uiState.features.ioScheduler == scheduler,
                            onClick = { viewModel.setIoScheduler(scheduler) },
                            enabled = uiState.features.isSupported(TuningFeature.IO_SCHEDULER)
                        ) {
                            Text(scheduler, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (uiState.features.availableGovernors.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                InfoLabel(
                    text = "CPU GOVERNOR",
                    info = OptionInfoCatalog.get("cpu_governor"),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                ChoiceRow(modifier = Modifier.padding(horizontal = 16.dp)) {
                    uiState.features.availableGovernors.forEachIndexed { index, governor ->
                        Choice(
                            selected = uiState.features.cpuGovernor == governor,
                            onClick = { viewModel.setCpuGovernor(governor) },
                            enabled = uiState.features.isSupported(TuningFeature.CPU_GOVERNOR)
                        ) {
                            Text(governor, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                UnsupportedReason(uiState.features.reasonFor(TuningFeature.CPU_GOVERNOR))
            }

            if (uiState.features.isSupported(TuningFeature.ZRAM_SIZE)) {
                Spacer(modifier = Modifier.height(16.dp))
                InfoLabel(
                    text = "ZRAM BACKING SIZE",
                    info = OptionInfoCatalog.get("zram_size"),
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.padding(horizontal = 16.dp)) {
                    listOf(128L, 256L, 512L, 1024L, 2048L).forEach { size ->
                        FilterChip(
                            selected = uiState.features.zramSizeMb == size,
                            onClick = { viewModel.setZramSizeMb(size) },
                            label = { Text("${size}M", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            }
        }

        if (showCreateKprofileDialog) {
            CreateKprofileDialog(
                onDismiss = { showCreateKprofileDialog = false },
                onSave = { viewModel.saveCustomKprofile(it) }
            )
        }

        if (showCreateColorDialog) {
            CreateColorProfileDialog(
                onDismiss = { showCreateColorDialog = false },
                onSave = { viewModel.saveCustomColorProfile(it) }
            )
        }
    }
}

@Composable
private fun CreateKprofileDialog(
    onDismiss: () -> Unit,
    onSave: (CustomKprofile) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var gamingMode by remember { mutableStateOf(GamingModeLevel.BALANCED) }
    var touchGameMode by remember { mutableStateOf(false) }
    var touchSensitivity by remember { mutableIntStateOf(0) }
    var schedBore by remember { mutableStateOf(true) }
    var schedBurstScale by remember { mutableIntStateOf(1536) }
    var schedBurstOffset by remember { mutableIntStateOf(24) }
    /* Kernel custom_params tunables (gaming_mode.h tunables order). */
    var kpUpLittleUs by remember { mutableIntStateOf(500) }
    var kpDownLittleUs by remember { mutableIntStateOf(20000) }
    var kpUpBigUs by remember { mutableIntStateOf(200) }
    var kpDownBigUs by remember { mutableIntStateOf(20000) }
    var kpTopAppBoost by remember { mutableIntStateOf(20) }
    var kpFgBoost by remember { mutableIntStateOf(5) }
    var kpGpuBoost by remember { mutableStateOf(true) }
    var kpDramBoost by remember { mutableStateOf(false) }
    var kpRescueOpp by remember { mutableIntStateOf(0) }
    var showExpertKp by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Make your own profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Power mood", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    InfoButton(OptionInfoCatalog.forFeature("GAMING_MODE"))
                }
                ChoiceRow(modifier = Modifier.fillMaxWidth()) {
                    GamingModeLevel.entries.forEachIndexed { index, level ->
                        Choice(
                            selected = gamingMode == level,
                            onClick = { gamingMode = level }
                        ) {
                            Text(
                                text = when (level) {
                                    GamingModeLevel.POWERSAVE -> "Save"
                                    GamingModeLevel.BALANCED -> "Bal"
                                    GamingModeLevel.GAMING -> "Game"
                                    GamingModeLevel.EXTREME -> "Ext"
                                },
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fast finger (touch boost)", style = MaterialTheme.typography.bodyMedium)
                    PoxSwitch(checked = touchGameMode, onCheckedChange = { touchGameMode = it })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Finger feel: $touchSensitivity", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = touchSensitivity.toFloat(),
                    onValueChange = { touchSensitivity = it.toInt() },
                    valueRange = 0f..3f,
                    steps = 2
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fair line-up (BORE)", style = MaterialTheme.typography.bodyMedium)
                    PoxSwitch(checked = schedBore, onCheckedChange = { schedBore = it })
                }
                TextButton(onClick = { showExpertKp = !showExpertKp }) {
                    Text(if (showExpertKp) "Hide expert settings" else "Show expert settings")
                }
                if (showExpertKp) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Burst Penalty Scale: $schedBurstScale", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = schedBurstScale.toFloat(),
                    onValueChange = { schedBurstScale = it.toInt() },
                    valueRange = 0f..4095f
                )
                Text("Burst Penalty Offset: $schedBurstOffset", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = schedBurstOffset.toFloat(),
                    onValueChange = { schedBurstOffset = it.toInt() },
                    valueRange = 0f..63f,
                    steps = 14
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text("Expert tunables", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("A55 ramp-up: ${kpUpLittleUs}us", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = kpUpLittleUs.toFloat(),
                    onValueChange = { kpUpLittleUs = it.toInt() },
                    valueRange = 50f..5000f
                )
                Text("A55 ramp-down: ${kpDownLittleUs}us", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = kpDownLittleUs.toFloat(),
                    onValueChange = { kpDownLittleUs = it.toInt() },
                    valueRange = 500f..100000f
                )
                Text("A76 ramp-up: ${kpUpBigUs}us", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = kpUpBigUs.toFloat(),
                    onValueChange = { kpUpBigUs = it.toInt() },
                    valueRange = 50f..5000f
                )
                Text("A76 ramp-down: ${kpDownBigUs}us", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = kpDownBigUs.toFloat(),
                    onValueChange = { kpDownBigUs = it.toInt() },
                    valueRange = 500f..100000f
                )
                Text("Top-App Boost: $kpTopAppBoost%", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = kpTopAppBoost.toFloat(),
                    onValueChange = { kpTopAppBoost = it.toInt() },
                    valueRange = 0f..100f
                )
                Text("Foreground Boost: $kpFgBoost%", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = kpFgBoost.toFloat(),
                    onValueChange = { kpFgBoost = it.toInt() },
                    valueRange = 0f..100f
                )
                Text("Peak Rescue OPP Ceiling: $kpRescueOpp (0=peak)", style = MaterialTheme.typography.bodySmall)
                PoxSlider(
                    value = kpRescueOpp.toFloat(),
                    onValueChange = { kpRescueOpp = it.toInt() },
                    valueRange = 0f..4f,
                    steps = 3
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("GPU Gaming Boost", style = MaterialTheme.typography.bodyMedium)
                    PoxSwitch(checked = kpGpuBoost, onCheckedChange = { kpGpuBoost = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lock Max DRAM OPP", style = MaterialTheme.typography.bodyMedium)
                    PoxSwitch(checked = kpDramBoost, onCheckedChange = { kpDramBoost = it })
                }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            CustomKprofile(
                                name = name.trim(),
                                description = "",
                                gamingMode = gamingMode,
                                touchGameMode = touchGameMode,
                                touchSensitivity = touchSensitivity,
                                schedBore = schedBore,
                                schedBurstPenaltyScale = schedBurstScale,
                                schedBurstPenaltyOffset = schedBurstOffset,
                                schedutilUpLittleUs = kpUpLittleUs,
                                schedutilDownLittleUs = kpDownLittleUs,
                                schedutilUpBigUs = kpUpBigUs,
                                schedutilDownBigUs = kpDownBigUs,
                                topAppBoost = kpTopAppBoost,
                                fgBoost = kpFgBoost,
                                gpuBoost = kpGpuBoost,
                                dramBoost = kpDramBoost,
                                rescueOpp = kpRescueOpp,
                                dynamicFsync = false
                            )
                        )
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun CreateColorProfileDialog(
    onDismiss: () -> Unit,
    onSave: (CustomColorProfile) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var sat by remember { mutableIntStateOf(4) }
    var contrast by remember { mutableIntStateOf(4) }
    var brightness by remember { mutableIntStateOf(4) }
    var satAdj by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Color Profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Profile Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text("Saturation: $sat (LUT step 0-9)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                PoxSlider(
                    value = sat.toFloat(),
                    onValueChange = { sat = it.toInt() },
                    valueRange = 0f..9f,
                    steps = 8
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Contrast: $contrast (LUT step 0-9)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                PoxSlider(
                    value = contrast.toFloat(),
                    onValueChange = { contrast = it.toInt() },
                    valueRange = 0f..9f,
                    steps = 8
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Brightness: $brightness (LUT step 0-9)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                PoxSlider(
                    value = brightness.toFloat(),
                    onValueChange = { brightness = it.toInt() },
                    valueRange = 0f..9f,
                    steps = 8
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Saturation Adjustment (Tone Curve): $satAdj (0-18)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                PoxSlider(
                    value = satAdj.toFloat(),
                    onValueChange = { satAdj = it.toInt() },
                    valueRange = 0f..18f,
                    steps = 17
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            CustomColorProfile(
                                name = name.trim(),
                                description = desc.trim(),
                                saturation = sat,
                                contrast = contrast,
                                brightness = brightness,
                                saturationAdjustment = satAdj
                            )
                        )
                        onDismiss()
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
