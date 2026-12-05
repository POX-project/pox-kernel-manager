package com.pox.kernelmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pox.kernelmanager.ui.screens.DashboardScreen
import com.pox.kernelmanager.ui.screens.DiagnosticsScreen
import com.pox.kernelmanager.ui.screens.SettingsScreen
import com.pox.kernelmanager.ui.screens.TuningScreen
import com.pox.kernelmanager.ui.screens.UpdaterScreen
import com.pox.kernelmanager.ui.theme.PoxTheme
import com.pox.kernelmanager.ui.viewmodel.DashboardViewModel
import com.pox.kernelmanager.ui.viewmodel.DiagnosticsViewModel
import com.pox.kernelmanager.ui.viewmodel.FeaturesViewModel
import com.pox.kernelmanager.ui.viewmodel.UpdaterViewModel

data class NavItem(
    val title: String,
    val icon: ImageVector
)

enum class SettingsSubScreen {
    MAIN,
    UPDATER,
    DIAGNOSTICS
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PoxTheme {
                MainContent()
            }
        }
    }
}

@Composable
fun MainContent() {
    val navItems = listOf(
        NavItem(title = "Dashboard", icon = Icons.Default.Speed),
        NavItem(title = "Tuning", icon = Icons.Default.Tune),
        NavItem(title = "Settings", icon = Icons.Default.Settings)
    )

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var settingsSubScreen by rememberSaveable { mutableStateOf(SettingsSubScreen.MAIN) }
    val haptic = LocalHapticFeedback.current

    val dashboardViewModel: DashboardViewModel = viewModel()
    val featuresViewModel: FeaturesViewModel = viewModel()
    val updaterViewModel: UpdaterViewModel = viewModel()
    val diagnosticsViewModel: DiagnosticsViewModel = viewModel()

    BackHandler(enabled = selectedIndex == 2 && settingsSubScreen != SettingsSubScreen.MAIN) {
        settingsSubScreen = SettingsSubScreen.MAIN
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Column {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    thickness = 1.dp
                )
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    navItems.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = selectedIndex == index,
                            onClick = {
                                if (selectedIndex != index) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                selectedIndex = index
                                if (index != 2) {
                                    settingsSubScreen = SettingsSubScreen.MAIN
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    modifier = Modifier.size(22.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = item.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedIndex,
            label = "ScreenTransition",
            transitionSpec = {
                val forward = targetState > initialState
                val px = if (forward) 1 else -1
                (
                    slideInHorizontally(tween(260)) { width -> px * width / 7 } +
                        fadeIn(tween(220))
                ).togetherWith(
                    slideOutHorizontally(tween(200)) { width -> -px * width / 9 } +
                        fadeOut(tween(140))
                )
            },
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) { index ->
            when (index) {
                0 -> DashboardScreen(viewModel = dashboardViewModel)
                1 -> TuningScreen(viewModel = featuresViewModel)
                2 -> {
                    AnimatedContent(
                        targetState = settingsSubScreen,
                        label = "SettingsSubScreenTransition",
                        transitionSpec = {
                            val opening = targetState != SettingsSubScreen.MAIN
                            val px = if (opening) 1 else -1
                            (
                                slideInHorizontally(tween(240)) { width -> px * width / 8 } +
                                    fadeIn(tween(200))
                            ).togetherWith(
                                slideOutHorizontally(tween(190)) { width -> -px * width / 10 } +
                                    fadeOut(tween(130))
                            )
                        }
                    ) { subScreen ->
                        when (subScreen) {
                            SettingsSubScreen.MAIN -> SettingsScreen(
                                onNavigateToUpdater = { settingsSubScreen = SettingsSubScreen.UPDATER },
                                onNavigateToDiagnostics = { settingsSubScreen = SettingsSubScreen.DIAGNOSTICS }
                            )
                            SettingsSubScreen.UPDATER -> UpdaterScreen(
                                viewModel = updaterViewModel,
                                onBack = { settingsSubScreen = SettingsSubScreen.MAIN }
                            )
                            SettingsSubScreen.DIAGNOSTICS -> DiagnosticsScreen(
                                viewModel = diagnosticsViewModel,
                                onBack = { settingsSubScreen = SettingsSubScreen.MAIN }
                            )
                        }
                    }
                }
            }
        }
    }
}
