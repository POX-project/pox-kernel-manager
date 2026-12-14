package com.pox.kernelmanager

import android.view.View
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.pox.kernelmanager.ui.components.FloatingNavBar
import com.pox.kernelmanager.ui.components.NavItem
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.pox.kernelmanager.ui.liquid.LocalWallpaper
import com.pox.kernelmanager.ui.theme.LocalThemeSpec
import com.pox.kernelmanager.ui.theme.LocalNavInset
import com.pox.kernelmanager.ui.theme.ControlStyle
import com.pox.kernelmanager.ui.theme.Transition
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pox.kernelmanager.data.repo.AppRulesRepository
import kotlinx.coroutines.launch
import com.pox.kernelmanager.ui.screens.AppRulesScreen
import com.pox.kernelmanager.ui.screens.AppearanceScreen
import com.pox.kernelmanager.ui.screens.CalibrationScreen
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

private enum class Page { HOME, TUNE, KERNEL, SETTINGS, APPEARANCE, CALIBRATION, DIAGNOSTICS, APPS }

private data class Tab(val page: Page, val title: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Page.HOME, "Home", Icons.Default.Speed),
    Tab(Page.TUNE, "Tune", Icons.Default.Tune),
    Tab(Page.KERNEL, "Kernel", Icons.Default.DeveloperBoard),
    Tab(Page.SETTINGS, "Settings", Icons.Default.Settings)
)

/** The tab a sub-page belongs to. */
private fun parentOf(page: Page) = when (page) {
    Page.APPEARANCE, Page.CALIBRATION, Page.APPS -> Page.SETTINGS
    Page.DIAGNOSTICS -> Page.KERNEL
    else -> page
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refuseOtherAppsInput()

        setContent {
            PoxTheme {
                MainContent()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The rules service hears nothing about this app, so say it here.
        AppRulesRepository.ownScreenShowing = true
        lifecycleScope.launch { AppRulesRepository.leave() }
    }

    override fun onPause() {
        AppRulesRepository.ownScreenShowing = false
        super.onPause()
    }

    /**
     * An app drawn over this one, or driving it through accessibility, must not
     * be able to press its switches.
     */
    private fun refuseOtherAppsInput() {
        window.decorView.filterTouchesWhenObscured = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) window.setHideOverlayWindows(true)
        // Debug builds stay open to UI test tools.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !BuildConfig.DEBUG) {
            window.decorView.setAccessibilityDataSensitive(View.ACCESSIBILITY_DATA_SENSITIVE_YES)
        }
    }
}

@Composable
fun MainContent() {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    val tab = parentOf(page)

    BackHandler(enabled = page != Page.HOME) {
        page = if (page != tab) tab else Page.HOME
    }

    val spec = LocalThemeSpec.current
    val items = remember { tabs.map { NavItem(it.title, it.icon) } }
    var barHeight by remember { mutableIntStateOf(0) }
    var barHidden by remember { mutableStateOf(false) }
    LaunchedEffect(page, spec.navAutoHide) { barHidden = false }
    val scrollWatcher = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < -4f) barHidden = true else if (consumed.y > 4f) barHidden = false
                return Offset.Zero
            }
        }
    }
    val inset = with(LocalDensity.current) { barHeight.toDp() }
    val duration = spec.duration.toInt()

    // Liquid glass needs the page recorded, so the bar can look through it.
    val wallpaper = LocalWallpaper.current
    val pageLayer = rememberLayerBackdrop()
    val behindBar = wallpaper?.takeIf { spec.controls == ControlStyle.LIQUID }?.let { rememberCombinedBackdrop(it, pageLayer) }

    Box(
        Modifier
            .fillMaxSize()
            .then(if (spec.navAutoHide) Modifier.nestedScroll(scrollWatcher) else Modifier)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            LocalNavInset provides inset
        ) {
            AnimatedContent(
                modifier = if (wallpaper != null) Modifier.layerBackdrop(pageLayer) else Modifier,
                targetState = page,
                transitionSpec = {
                    val kind = if (spec.motion) spec.transition else Transition.NONE
                    // Slide towards the side the new page's tab is on.
                    val side = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    when (kind) {
                        Transition.FADE -> fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
                        Transition.SLIDE -> (slideInHorizontally(tween(duration)) { it * side } togetherWith
                            slideOutHorizontally(tween(duration)) { -it * side })
                        Transition.ZOOM -> (scaleIn(tween(duration), initialScale = 0.92f) + fadeIn(tween(duration))) togetherWith
                            fadeOut(tween(duration / 2))
                        Transition.NONE -> EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                label = "Page"
            ) { current ->
                when (current) {
                    Page.HOME -> DashboardScreen(
                        viewModel = viewModel<DashboardViewModel>(),
                        features = viewModel<FeaturesViewModel>()
                    )
                    Page.TUNE -> TuningScreen(viewModel = viewModel<FeaturesViewModel>())
                    Page.KERNEL -> UpdaterScreen(
                        viewModel = viewModel<UpdaterViewModel>(),
                        onOpenDiagnostics = { page = Page.DIAGNOSTICS }
                    )
                    Page.SETTINGS -> SettingsScreen(
                        onNavigateToAppearance = { page = Page.APPEARANCE },
                        onNavigateToCalibration = { page = Page.CALIBRATION },
                        onNavigateToAppRules = { page = Page.APPS }
                    )
                    Page.APPS -> AppRulesScreen(onBack = { page = Page.SETTINGS })
                    Page.APPEARANCE -> AppearanceScreen(onBack = { page = Page.SETTINGS })
                    Page.CALIBRATION -> CalibrationScreen(onBack = { page = Page.SETTINGS })
                    Page.DIAGNOSTICS -> DiagnosticsScreen(
                        viewModel = viewModel<DiagnosticsViewModel>(),
                        onBack = { page = Page.KERNEL }
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = !barHidden,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            FloatingNavBar(
                items = items,
                selected = tabs.indexOfFirst { it.page == tab },
                onSelect = { page = tabs[it].page },
                modifier = Modifier.onSizeChanged { barHeight = it.height },
                behind = behindBar
            )
        }
    }
}
