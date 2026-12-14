package com.pox.kernelmanager.ui.liquid

import androidx.compose.runtime.staticCompositionLocalOf
import com.kyant.backdrop.Backdrop

/** The app's background, for glass to look through. Null unless the theme uses liquid glass. */
val LocalWallpaper = staticCompositionLocalOf<Backdrop?> { null }
