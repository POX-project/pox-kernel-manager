package com.pox.kernelmanager.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import com.pox.kernelmanager.ui.components.springPress
import com.pox.kernelmanager.ui.components.segmentColors
import com.pox.kernelmanager.ui.components.segmentShape
import com.pox.kernelmanager.ui.components.segmentTrack
import com.pox.kernelmanager.ui.components.PoxSlider
import com.pox.kernelmanager.ui.components.PoxSwitch
import androidx.compose.foundation.clickable
import androidx.compose.runtime.saveable.rememberSaveable
import com.pox.kernelmanager.ui.components.Choice
import com.pox.kernelmanager.ui.components.ChoiceRow
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pox.kernelmanager.ui.components.PoxTopAppBar
import com.pox.kernelmanager.ui.components.SectionHeader
import com.pox.kernelmanager.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val spec = ThemeManager.spec
    val dark = isDarkTheme()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    var openGroup by rememberSaveable { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    fun say(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ThemeManager.updateWallpaper(uri.toString())
        }
    }

    Scaffold(
        topBar = { PoxTopAppBar(title = "Appearance", onBack = onBack) },
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(snackbar, Modifier.padding(bottom = LocalNavInset.current)) },
        modifier = modifier
    ) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)
        ) {
            SectionHeader(title = "Theme")
            val themes = ThemePresets.all.filter {
                !it.systemColors || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            } + ThemeManager.customs
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                themes.forEach { theme ->
                    ThemePreview(theme, dark, selected = theme.id == spec.id) { ThemeManager.select(theme.id) }
                }
            }

            if (ThemeManager.isCustom) {
                TextButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) { Text("Delete ${spec.name}") }
            }
            if (confirmDelete) {
                AlertDialog(
                    onDismissRequest = { confirmDelete = false },
                    title = { Text("Delete ${spec.name}?") },
                    confirmButton = {
                        TextButton(onClick = { ThemeManager.delete(spec.id); confirmDelete = false }) { Text("Delete") }
                    },
                    dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } }
                )
            }

            SectionHeader(title = "Mode")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp).segmentTrack()) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    val press = remember { MutableInteractionSource() }
                    SegmentedButton(
                        modifier = Modifier.springPress(press), interactionSource = press,
                        selected = ThemeManager.mode == mode,
                        onClick = { ThemeManager.updateMode(mode) },
                        shape = segmentShape(index, ThemeMode.entries.size),
                        colors = segmentColors()
                    ) { Text(mode.displayName) }
                }
            }

            SectionHeader(
                title = "Customize",
                subtitle = "${ThemeKnobs.all.size} settings. Changes apply as you make them"
            )
            KnobGroup.entries.forEach { group ->
                KnobSection(
                    group = group,
                    spec = spec,
                    open = openGroup == group.name,
                    onToggle = { openGroup = if (openGroup == group.name) "" else group.name }
                ) {
                    if (group == KnobGroup.BACKDROP && spec.backdrop == Backdrop.IMAGE) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { wallpaperPicker.launch(arrayOf("image/*")) }) {
                                Text("Choose image")
                            }
                            if (ThemeManager.wallpaperUri != null) {
                                TextButton(onClick = { ThemeManager.updateWallpaper(null) }) { Text("Use built-in") }
                            }
                        }
                    }
                }
            }

            SectionHeader(title = "Share", subtitle = "A theme is a short piece of text")
            Panel {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        clipboard.setText(AnnotatedString(spec.toJson()))
                        say("Theme copied")
                    }) { Text("Copy theme") }
                    OutlinedButton(onClick = {
                        ThemeManager.importJson(clipboard.getText()?.text.orEmpty()).fold(
                            onSuccess = { say("Imported ${it.name}") },
                            onFailure = { say("The clipboard does not hold a theme") }
                        )
                    }) { Text("Paste theme") }
                }
            }
            Spacer(Modifier.height(24.dp + LocalNavInset.current))
        }
    }
}

/** A miniature of the theme, drawn with its own colors, shape, border and font. */
@Composable
private fun ThemePreview(theme: ThemeSpec, dark: Boolean, selected: Boolean, onClick: () -> Unit) {
    val colors = if (theme.systemColors) MaterialTheme.colorScheme else remember(theme, dark) { Palette.scheme(theme, dark) }
    val family = theme.headingFont.family()
    val card = cornerShape(theme.cardShape, (theme.corner * 0.45f).dp)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            color = colors.background,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(
                if (selected) 3.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier.size(width = 92.dp, height = 124.dp)
                .semantics { contentDescription = "Theme ${theme.name}" }
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                val bar = cornerShape(
                    if (theme.navShape == NavShape.CUT) CardShape.CUT else CardShape.ROUND,
                    if (theme.navShape == NavShape.SQUARE) 0.dp else 7.dp
                )
                Row(
                    Modifier.padding(if (theme.navFloating) 6.dp else 0.dp)
                        .then(if (theme.navCompact) Modifier.width(56.dp) else Modifier.fillMaxWidth())
                        .height(14.dp)
                        .background(if (theme.navAccent) colors.primaryContainer else colors.surfaceContainerHighest, bar),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { Box(Modifier.size(5.dp).background(if (it == 0) colors.primary else colors.outline, CircleShape)) }
                }
            }
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Aa", color = colors.onBackground, fontFamily = family, style = MaterialTheme.typography.titleLarge)
                repeat(2) { index ->
                    Box(
                        Modifier.fillMaxWidth().height(20.dp).clip(card)
                            .background(if (theme.surface == SurfaceStyle.OUTLINED) colors.background else colors.surfaceContainerHigh)
                            .border(
                                if (theme.surface == SurfaceStyle.FILLED && theme.border == 0f) 0.dp else theme.border.coerceAtLeast(1f).dp,
                                if (theme.surface == SurfaceStyle.FILLED && theme.border == 0f) Color.Transparent else colors.outline,
                                card
                            )
                    ) {
                        Box(
                            Modifier.align(Alignment.CenterStart).padding(start = 6.dp)
                                .size(width = if (index == 0) 40.dp else 26.dp, height = 6.dp)
                                .background(if (index == 0) colors.primary else colors.tertiary, CircleShape)
                        )
                    }
                }
            }
        }
        Text(
            theme.name, style = MaterialTheme.typography.labelMedium, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 92.dp).padding(top = 4.dp)
        )
    }
}

@Composable
private fun Panel(content: @Composable ColumnScope.() -> Unit) {
    PoxCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

/** A collapsible group of theme settings, one control per [ThemeKnob]. */
@Composable
private fun KnobSection(
    group: KnobGroup,
    spec: ThemeSpec,
    open: Boolean,
    onToggle: () -> Unit,
    extra: @Composable () -> Unit
) {
    // Wallpaper colours replace the whole palette, so the other colour settings would do nothing.
    val knobs = ThemeKnobs.all.filter { it.group == group }
        .filter { !(spec.systemColors && group == KnobGroup.COLOR && it.id != "systemColors") }
    PoxCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(group.label, style = MaterialTheme.typography.titleMedium)
            Text(
                "${knobs.size}  ${if (open) "▲" else "▼"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (open) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                knobs.forEach { knob -> KnobControl(knob, spec) }
                extra()
            }
        }
    }
}

@Composable
private fun KnobControl(knob: ThemeKnob, spec: ThemeSpec) {
    when (knob) {
        is ThemeKnob.Slide -> Column {
            val value = knob.get(spec)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(knob.label, style = MaterialTheme.typography.bodyMedium)
                Text(knob.format(value), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (knob.id == "hue") {
                val track = remember { Brush.horizontalGradient((0..12).map { Palette.tone(it * 30f, 0.15f, 65) }) }
                Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(8.dp).background(track, CircleShape))
            }
            PoxSlider(
                value = value.coerceIn(knob.range.start, knob.range.endInclusive),
                onValueChange = { new -> ThemeManager.edit { knob.set(it, new) } },
                valueRange = knob.range,
                modifier = Modifier.semantics { contentDescription = knob.label }
            )
        }

        is ThemeKnob.Flip -> Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(knob.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            PoxSwitch(
                checked = knob.get(spec),
                onCheckedChange = { on -> ThemeManager.edit { knob.set(it, on) } },
                modifier = Modifier.semantics { contentDescription = knob.label }
            )
        }

        is ThemeKnob.Pick -> Column {
            Text(knob.label, style = MaterialTheme.typography.bodyMedium)
            ChoiceRow(Modifier.fillMaxWidth()) {
                knob.options.forEachIndexed { index, option ->
                    Choice(
                        selected = knob.get(spec) == index,
                        onClick = { ThemeManager.edit { knob.set(it, index) } }
                    ) { Text(option) }
                }
            }
        }
    }
}
