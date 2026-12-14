package com.pox.kernelmanager.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import com.pox.kernelmanager.ui.components.springPress
import com.pox.kernelmanager.ui.components.segmentColors
import com.pox.kernelmanager.ui.components.segmentShape
import com.pox.kernelmanager.ui.components.segmentTrack
import com.pox.kernelmanager.ui.components.HeaderAction
import androidx.compose.material.icons.filled.Speed
import com.pox.kernelmanager.ui.components.fadeTopEdge
import com.pox.kernelmanager.ui.theme.LocalNavInset
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.data.learning.AdaptiveLearningManager
import com.pox.kernelmanager.data.model.BrainlessPresets
import com.pox.kernelmanager.data.model.BrainlessProfile
import com.pox.kernelmanager.data.model.EasyModePresets
import com.pox.kernelmanager.data.model.EasyModeProfile
import com.pox.kernelmanager.data.model.EasyModeTier
import com.pox.kernelmanager.data.repo.TuningRepository
import com.pox.kernelmanager.data.root.ShellUtils
import com.pox.kernelmanager.ui.components.PoxTopAppBar
import com.pox.kernelmanager.ui.components.SectionHeader
import com.pox.kernelmanager.ui.theme.PoxCard
import com.pox.kernelmanager.ui.viewmodel.FeaturesViewModel
import kotlinx.coroutines.launch

private enum class TuneTab(val title: String) { PROFILES("Profiles"), CONTROLS("Controls"), KERNEL("All settings") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TuningScreen(
    viewModel: FeaturesViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val savedMode = remember { TuningRepository.getActiveTuningMode() }
    var tab by rememberSaveable {
        mutableStateOf(if (savedMode == "ADVANCED") TuneTab.CONTROLS else TuneTab.PROFILES)
    }
    var byTier by rememberSaveable { mutableStateOf(savedMode == "EASY") }
    var category by rememberSaveable { mutableStateOf(TuneCategory.PERFORMANCE) }
    var showOverclock by remember { mutableStateOf(false) }
    if (showOverclock) OverclockProfileDialog { showOverclock = false }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage) {
        uiState.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Profiles and Controls write through a root shell. Without one, only the
    // settings the kernel offers the Manager can be changed.
    val rooted by produceState<Boolean?>(null) { value = ShellUtils.isRootAvailable() }
    val tabs = if (rooted == false) listOf(TuneTab.KERNEL) else TuneTab.entries
    if (rooted == false) tab = TuneTab.KERNEL

    Scaffold(
        topBar = {
            PoxTopAppBar(
                title = "Tune",
                onRefresh = { viewModel.refresh() },
                start = HeaderAction(Icons.Default.Speed, "Overclock") { showOverclock = true }
            )
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbarHostState, Modifier.padding(bottom = LocalNavInset.current)) },
        modifier = modifier
    ) { paddingValues ->
        Column(Modifier.fillMaxSize().padding(paddingValues)) {
            if (rooted == false) {
                Text(
                    "No root: these are the settings your kernel lets the Manager change. " +
                        "Quick controls are on Home.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            } else SingleChoiceSegmentedButtonRow(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).segmentTrack()
            ) {
                tabs.forEachIndexed { index, item ->
                    val press = remember { MutableInteractionSource() }
                    SegmentedButton(
                        modifier = Modifier.springPress(press), interactionSource = press,
                        selected = tab == item,
                        onClick = {
                            tab = item
                            if (item == TuneTab.CONTROLS) {
                                TuningRepository.setActiveTuningMode("ADVANCED")
                                viewModel.refresh()
                            } else if (item == TuneTab.PROFILES) {
                                TuningRepository.setActiveTuningMode(if (byTier) "EASY" else "BRAINLESS")
                            }
                        },
                        shape = segmentShape(index, tabs.size),
                        colors = segmentColors()
                    ,
                        icon = {}
                    ) { Text(item.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false) }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (tab == TuneTab.PROFILES) {
                    listOf(false to "One tap", true to "By power tier").forEach { (value, label) ->
                        FilterChip(
                            selected = byTier == value,
                            onClick = {
                                byTier = value
                                TuningRepository.setActiveTuningMode(if (value) "EASY" else "BRAINLESS")
                            },
                            label = { Text(label) }
                        )
                    }
                } else if (tab == TuneTab.CONTROLS) {
                    TuneCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item.label) }
                        )
                    }
                }
            }

            val bound = uiState.boundModeTitle.takeUnless { uiState.isAdvancedCustomized }.orEmpty()
            // The tabs stay put, so what scrolls under them fades out there.
            Box(Modifier.weight(1f).fadeTopEdge(20.dp)) { when {
                tab == TuneTab.KERNEL -> TunablesView()
                tab == TuneTab.CONTROLS -> FeaturesScreenContent(
                    viewModel = viewModel,
                    category = category,
                    onOverclock = { showOverclock = true }
                )
                byTier -> EasyModeView(boundTitle = bound, onApplyPreset = viewModel::applyEasyPreset)
                else -> BrainlessModeView(
                    boundTitle = bound,
                    applying = uiState.isLoading,
                    onApplyProfile = viewModel::applyBrainlessProfile
                )
            } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EasyModeView(
    boundTitle: String,
    onApplyPreset: (com.pox.kernelmanager.data.model.EasyPresetConfig) -> Unit
) {
    var selectedTier by remember { mutableStateOf(TuningRepository.getActiveEasyTier()) }
    var selectedProfile by remember { mutableStateOf(TuningRepository.getActiveEasyProfile()) }
    val scrollState = rememberScrollState()
    val tierScrollState = rememberScrollState()

    val learningStats = remember { AdaptiveLearningManager.getPresetStats() }
    val currentConfig = remember(selectedTier, selectedProfile) {
        EasyModePresets.getPreset(selectedTier, selectedProfile)
    }
    val adaptedConfig = remember(selectedTier, selectedProfile, learningStats) {
        EasyModePresets.adaptPreset(currentConfig, learningStats)
    }
    val isPresetActive = boundTitle == "Easy Mode • ${selectedTier.title} (${selectedProfile.title})"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
                .padding(bottom = LocalNavInset.current)
    ) {
        // Section: Tier Selector (Scrollable horizontally to prevent squishing)
        SectionHeader(
            title = "Performance Tiers",
            subtitle = "Swipe to select power envelope from Battery Saver to Gaming"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(tierScrollState)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EasyModeTier.entries.forEach { tier ->
                val isSelected = selectedTier == tier
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTier = tier },
                    label = {
                        Text(
                            text = tier.title,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = tier.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Section: Profile Selector (3 Sub-profiles)
        SectionHeader(
            title = "Optimization Profile",
            subtitle = "Fine-tune governor bias, background tasks and responsiveness"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EasyModeProfile.entries.forEach { profile ->
                val isSelected = selectedProfile == profile
                Surface(
                    onClick = { selectedProfile = profile },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = profile.icon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = profile.title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Preset Details Hero Card
        PoxCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                imageVector = selectedTier.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${selectedTier.title} • ${selectedProfile.title}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (isPresetActive) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "LAST APPLIED",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (adaptedConfig.adaptationNotes.any { "BORE" in it }) {
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = "Adapted",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = selectedTier.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Summary Chips wrapped with FlowRow to prevent horizontal clipping
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    currentConfig.summaryHighlights.forEach { highlight ->
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest
                        ) {
                            Text(
                                text = highlight,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Detailed Specs
                Text(
                    text = "Preset changes",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                ConfigParamRow("Performance mode", when (adaptedConfig.effectiveGamingMode) {
                    -1 -> "Powersave"
                    1 -> "Gaming"
                    2 -> "Extreme"
                    else -> "Balanced"
                })
                ConfigParamRow(
                    "BORE scheduler",
                    if (adaptedConfig.effectiveSchedBoreEnabled) {
                        "Scale ${adaptedConfig.effectiveBurstPenaltyScale} · Offset ${adaptedConfig.effectiveBurstPenaltyOffset}"
                    } else "Off"
                )
                ConfigParamRow("Touch boost", if (adaptedConfig.effectiveTouchGameMode) "On" else "Off")
                ConfigParamRow("Touch sensitivity", adaptedConfig.effectiveTouchSensitivity.toString())
                ConfigParamRow("Wake policy", if (adaptedConfig.effectiveWakelockBlocker) "Block selected wakelocks" else "Default")
                ConfigParamRow("Display reference", if (adaptedConfig.effectiveTrueTone) "On" else "Off")

                if (adaptedConfig.adaptationNotes.any { "BORE" in it }) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = MaterialTheme.shapes.medium
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Silicon & Usage Adaptations Active",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        adaptedConfig.adaptationNotes.filter { "BORE" in it }.forEach { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = { onApplyPreset(currentConfig) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(
                        imageVector = if (isPresetActive) Icons.Default.CheckCircle else Icons.Default.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPresetActive) {
                            if (adaptedConfig.isAdapted) "Re-Bind & Apply Adapted ${selectedTier.title} Preset" else "Re-Bind & Apply ${selectedTier.title} Preset"
                        } else {
                            if (adaptedConfig.isAdapted) "Apply & Bind Adapted ${selectedTier.title} Preset" else "Apply & Bind ${selectedTier.title} Preset"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Self-Learning Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Continuous Silicon & Usage Learning Active",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Presets apply the listed scheduler, touch, display, and wake settings. Supported controls vary by kernel and ROM.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BrainlessModeView(
    boundTitle: String,
    applying: Boolean,
    onApplyProfile: (BrainlessProfile) -> Unit
) {
    val learningStats = remember { AdaptiveLearningManager.getPresetStats() }
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
                .padding(bottom = LocalNavInset.current)
    ) {
        SectionHeader(
            title = "Brainless Profiles",
            subtitle = "One-tap scheduler, touch, and display presets."
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BrainlessProfile.entries.forEach { profile ->
                val isActive = boundTitle == "Brainless • ${profile.title}"
                val baseConfig = remember(profile) { BrainlessPresets.getPreset(profile) }
                val adaptedConfig = remember(profile, learningStats) {
                    BrainlessPresets.adaptPreset(baseConfig, learningStats)
                }

                PoxCard(
                    onClick = { onApplyProfile(profile) },
                    enabled = !applying,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when (profile) {
                                    BrainlessProfile.BATTERY_BACKUP -> MaterialTheme.colorScheme.tertiaryContainer
                                    BrainlessProfile.STABILITY -> MaterialTheme.colorScheme.primaryContainer
                                    BrainlessProfile.PERFORMANCE -> MaterialTheme.colorScheme.errorContainer
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = profile.icon,
                                        contentDescription = null,
                                        tint = when (profile) {
                                            BrainlessProfile.BATTERY_BACKUP -> MaterialTheme.colorScheme.onTertiaryContainer
                                            BrainlessProfile.STABILITY -> MaterialTheme.colorScheme.onPrimaryContainer
                                            BrainlessProfile.PERFORMANCE -> MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = profile.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isActive) {
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = "LAST APPLIED",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = profile.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            RadioButton(
                                selected = isActive,
                                onClick = { onApplyProfile(profile) },
                                enabled = !applying
                            )
                        }

                        Text(
                            text = profile.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Highlights chips
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf(
                                when (adaptedConfig.effectiveGamingMode) {
                                    -1 -> "Powersave"
                                    1 -> "Gaming"
                                    2 -> "Extreme"
                                    else -> "Balanced"
                                },
                                if (adaptedConfig.effectiveTouchGameMode) "Touch boost on" else "Touch boost off"
                            ).forEach { tag ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        if (adaptedConfig.adaptationNotes.any { "BORE" in it }) {
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = adaptedConfig.adaptationNotes.firstOrNull { "BORE" in it }.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Info Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Continuous Self-Tuning Active",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Brainless mode monitors your battery resistance, thermal gradient, and voltage sag to continuously adapt operating frequencies and charging limits without manual intervention.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ConfigParamRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f, fill = false),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
