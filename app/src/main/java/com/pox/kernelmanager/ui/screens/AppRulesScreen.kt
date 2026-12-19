package com.pox.kernelmanager.ui.screens

import com.pox.kernelmanager.ui.info.OptionInfoCatalog

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.pox.kernelmanager.data.model.AppRule
import com.pox.kernelmanager.data.model.KprofilesLevel
import com.pox.kernelmanager.data.model.SensorSwitches
import com.pox.kernelmanager.data.repo.AppRulesRepository
import com.pox.kernelmanager.data.repo.OverclockRepository
import com.pox.kernelmanager.data.repo.SensorRepository
import com.pox.kernelmanager.service.AppRulesService
import com.pox.kernelmanager.ui.components.Choice
import com.pox.kernelmanager.ui.components.ChoiceRow
import com.pox.kernelmanager.ui.components.FeatureSwitchCard
import com.pox.kernelmanager.ui.components.PoxTopAppBar
import com.pox.kernelmanager.ui.components.SectionHeader
import com.pox.kernelmanager.ui.theme.LocalNavInset
import com.pox.kernelmanager.ui.theme.PoxCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class Launchable(val packageName: String, val label: String)

private val proximityNames = listOf("Measured", "Always far", "Always near")

/** Apps that have a launcher icon, by name. */
private suspend fun launchableApps(context: Context): List<Launchable> = withContext(Dispatchers.IO) {
    val manager = context.packageManager
    manager.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        .map { Launchable(it.activityInfo.packageName, it.loadLabel(manager).toString()) }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

@Composable
fun AppRulesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val rules by AppRulesRepository.rules.collectAsState()
    var enabled by remember { mutableStateOf(AppRulesService.isEnabled(context)) }
    var sensors by remember { mutableStateOf<SensorSwitches?>(null) }
    var checked by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AppRule?>(null) }

    LifecycleResumeEffect(Unit) {
        enabled = AppRulesService.isEnabled(context)
        scope.launch {
            sensors = SensorRepository.read()
            checked = true
        }
        onPauseOrDispose { }
    }

    fun set(next: SensorSwitches) {
        scope.launch {
            if (!SensorRepository.write(next)) snackbar.showSnackbar("The kernel did not accept the change")
            sensors = SensorRepository.read()
        }
    }

    Scaffold(
        topBar = { PoxTopAppBar(title = "App rules", onBack = onBack) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = LocalNavInset.current)) },
        modifier = modifier
    ) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)
                .padding(bottom = LocalNavInset.current)
        ) {
            SectionHeader(title = "Per app", subtitle = "Settings that hold while an app is open")
            if (!enabled) {
                RuleCard {
                    Text("Pox needs to know which app is open", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "It sees the app's name only, never its contents.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = {
                        scope.launch {
                            enabled = AppRulesService.enableWithRoot(context)
                            if (!enabled) context.startActivity(
                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }) { Text("Turn on") }
                }
            }
            rules.forEach { rule ->
                RuleCard(onClick = { editing = rule }) {
                    Text(rule.label, style = MaterialTheme.typography.titleMedium)
                    Text(
                        rule.summary(), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(onClick = { picking = true }, modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text("Add app")
            }

            SectionHeader(title = "Sensors", subtitle = "Applies to every app until you change it or restart")
            val now = sensors
            if (now == null) {
                RuleCard {
                    Text(if (checked) "This kernel has no sensor switches" else "Reading the kernel…")
                }
            } else {
                RuleCard {
                    Text("Proximity sensor", style = MaterialTheme.typography.titleMedium)
                    ChoiceRow {
                        proximityNames.forEachIndexed { index, name ->
                            Choice(selected = now.proximity == index, onClick = { set(now.copy(proximity = index)) }) { Text(name) }
                        }
                    }
                }
                FeatureSwitchCard("Block camera", "Apps cannot open either camera.", now.camera, { set(now.copy(camera = it)) }, info = OptionInfoCatalog.get("block_camera"))
                FeatureSwitchCard("Mute microphone", "Recording apps hear silence. Phone calls still work.", now.mic, { set(now.copy(mic = it)) }, info = OptionInfoCatalog.get("block_mic"))
                FeatureSwitchCard("Stop motion sensors", "Accelerometer, gyroscope, compass and step counting.", now.motion, { set(now.copy(motion = it)) }, info = OptionInfoCatalog.get("block_motion"))
                FeatureSwitchCard("Stop light sensor", "Automatic brightness holds its last value.", now.light, { set(now.copy(light = it)) }, info = OptionInfoCatalog.get("block_light"))
            }
        }
    }

    if (picking) {
        AppPicker(
            taken = rules.map { it.packageName }.toSet(),
            onDismiss = { picking = false },
            onPick = { picking = false; editing = AppRule(it.packageName, it.label) }
        )
    }
    editing?.let { rule ->
        RuleEditor(
            rule = rule,
            isSaved = rules.any { it.packageName == rule.packageName },
            onDismiss = { editing = null },
            onRemove = { AppRulesRepository.remove(rule.packageName); editing = null },
            onSave = { AppRulesRepository.save(it); editing = null }
        )
    }
}

@Composable
private fun RuleCard(onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    PoxCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), onClick = onClick) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
private fun AppPicker(taken: Set<String>, onDismiss: () -> Unit, onPick: (Launchable) -> Unit) {
    val context = LocalContext.current
    val apps by produceState<List<Launchable>?>(null) { value = launchableApps(context) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose an app") },
        text = {
            val list = apps?.filterNot { it.packageName in taken }
            if (list == null) CircularProgressIndicator()
            else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(list, key = { it.packageName }) { app ->
                    TextButton(onClick = { onPick(app) }, modifier = Modifier.fillMaxWidth()) {
                        Text(app.label, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun RuleEditor(
    rule: AppRule,
    isSaved: Boolean,
    onDismiss: () -> Unit,
    onRemove: () -> Unit,
    onSave: (AppRule) -> Unit
) {
    var draft by remember(rule) { mutableStateOf(rule) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(rule.label) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Options("Profile", listOf(null to "Keep") + listOf(
                    KprofilesLevel.BATTERY, KprofilesLevel.BALANCED, KprofilesLevel.PERFORMANCE
                ).map { it.value to it.title }, draft.profile) { draft = draft.copy(profile = it) }
                Options("Graphics", listOf(null to "Keep", 0 to "Stock") +
                    OverclockRepository.GPU_CHOICES_KHZ.map { it to "${it / 1000}" }, draft.gpuKhz) { draft = draft.copy(gpuKhz = it) }
                Options("Proximity", listOf(null to "Keep") + proximityNames.mapIndexed { i, n -> i to n },
                    draft.proximity) { draft = draft.copy(proximity = it) }
                Toggle("Block camera", draft.blockCamera) { draft = draft.copy(blockCamera = it) }
                Toggle("Mute microphone", draft.blockMic) { draft = draft.copy(blockMic = it) }
                Toggle("Stop motion sensors", draft.blockMotion) { draft = draft.copy(blockMotion = it) }
                Toggle("Stop light sensor", draft.blockLight) { draft = draft.copy(blockLight = it) }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(draft) }, enabled = !draft.isEmpty) { Text("Save") } },
        dismissButton = {
            Row {
                if (isSaved) TextButton(onClick = onRemove) { Text("Remove") }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun <T> Options(title: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleSmall)
    ChoiceRow {
        options.forEach { (value, name) ->
            Choice(selected = value == selected, onClick = { onSelect(value) }) { Text(name) }
        }
    }
}

@Composable
private fun Toggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
