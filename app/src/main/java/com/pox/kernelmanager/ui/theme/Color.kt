package com.pox.kernelmanager.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * POX design palette — lifted 1:1 from poxproject.netlify.app.
 *
 * The site runs three flat "slide" palettes (indigo / light / mint), a single
 * monospace typeface and one accent at a time. No elevation shimmer, no tonal
 * gradients: flat colour, thin rules, pill chips.
 */
val PoxNavy = Color(0xFF030164)
val PoxLight = Color(0xFFF5F7FD)
val PoxCoral = Color(0xFFFF4B3E)
val PoxMint = Color(0xFF00E599)

// Indigo slide (default): navy field, light ink, mint accent, coral call-to-action.
private val PoxIndigoScheme = androidx.compose.material3.darkColorScheme(
    primary = PoxMint,
    onPrimary = PoxNavy,
    primaryContainer = Color(0xFF0B0A78),
    onPrimaryContainer = PoxLight,
    inversePrimary = Color(0xFF007A50),
    secondary = PoxCoral,
    onSecondary = PoxLight,
    secondaryContainer = Color(0xFF221F86),
    onSecondaryContainer = PoxLight,
    tertiary = PoxLight,
    onTertiary = PoxNavy,
    tertiaryContainer = Color(0xFF171580),
    onTertiaryContainer = PoxLight,
    background = PoxNavy,
    onBackground = PoxLight,
    surface = PoxNavy,
    onSurface = PoxLight,
    surfaceVariant = Color(0xFF10107A),
    onSurfaceVariant = Color(0xFFB7B9E6),
    surfaceTint = PoxMint,
    inverseSurface = PoxLight,
    inverseOnSurface = PoxNavy,
    error = PoxCoral,
    onError = PoxLight,
    errorContainer = Color(0xFF4A0F0C),
    onErrorContainer = Color(0xFFFFD9D6),
    outline = Color(0xFF4A4A9E),
    outlineVariant = Color(0xFF2A2A85),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF1B1A88),
    surfaceDim = Color(0xFF02004A),
    surfaceContainerLowest = Color(0xFF02004A),
    surfaceContainerLow = Color(0xFF05046E),
    surfaceContainer = Color(0xFF0A0978),
    surfaceContainerHigh = Color(0xFF12117F),
    surfaceContainerHighest = Color(0xFF1B1A88)
)

// Light slide: paper field, navy ink, coral accent, mint support.
private val PoxLightScheme = androidx.compose.material3.lightColorScheme(
    primary = PoxCoral,
    onPrimary = PoxLight,
    primaryContainer = Color(0xFFFFE0DD),
    onPrimaryContainer = PoxNavy,
    inversePrimary = Color(0xFFB71C10),
    secondary = Color(0xFF00A86F),
    onSecondary = PoxLight,
    secondaryContainer = Color(0xFFC9F9E6),
    onSecondaryContainer = PoxNavy,
    tertiary = PoxNavy,
    onTertiary = PoxLight,
    tertiaryContainer = Color(0xFFE1E5F5),
    onTertiaryContainer = PoxNavy,
    background = PoxLight,
    onBackground = PoxNavy,
    surface = PoxLight,
    onSurface = PoxNavy,
    surfaceVariant = Color(0xFFE7EBF7),
    onSurfaceVariant = Color(0xFF4A4E7E),
    surfaceTint = PoxCoral,
    inverseSurface = PoxNavy,
    inverseOnSurface = PoxLight,
    error = Color(0xFFBA1A1A),
    onError = PoxLight,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF9BA0C4),
    outlineVariant = Color(0xFFD3D8E8),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDFE4F4),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FAFE),
    surfaceContainer = Color(0xFFEFF2FB),
    surfaceContainerHigh = Color(0xFFE7EBF7),
    surfaceContainerHighest = Color(0xFFDFE4F4)
)

// Mint slide: mint field, navy ink, navy primary, coral hot action.
private val PoxMintScheme = androidx.compose.material3.lightColorScheme(
    primary = PoxNavy,
    onPrimary = PoxMint,
    primaryContainer = Color(0xFF00C483),
    onPrimaryContainer = PoxNavy,
    inversePrimary = PoxLight,
    secondary = PoxCoral,
    onSecondary = PoxLight,
    secondaryContainer = Color(0xFF00D18D),
    onSecondaryContainer = PoxNavy,
    tertiary = PoxNavy,
    onTertiary = PoxLight,
    tertiaryContainer = Color(0xFF00D18D),
    onTertiaryContainer = PoxNavy,
    background = PoxMint,
    onBackground = PoxNavy,
    surface = PoxMint,
    onSurface = PoxNavy,
    surfaceVariant = Color(0xFF00D18D),
    onSurfaceVariant = Color(0xFF0A4A35),
    surfaceTint = PoxNavy,
    inverseSurface = PoxNavy,
    inverseOnSurface = PoxMint,
    error = Color(0xFF8F1008),
    onError = PoxLight,
    errorContainer = PoxCoral,
    onErrorContainer = PoxLight,
    outline = Color(0xFF0FA86E),
    outlineVariant = Color(0xFF10B476),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF0BF3A4),
    surfaceDim = Color(0xFF00BE7B),
    surfaceContainerLowest = Color(0xFF0BF3A4),
    surfaceContainerLow = Color(0xFF00E896),
    surfaceContainer = Color(0xFF00DA8D),
    surfaceContainerHigh = Color(0xFF00CC84),
    surfaceContainerHighest = Color(0xFF00BE7B)
)

// Material Dark: M3 neutral surfaces with the POX accents kept at accessible
// contrast. Deliberately not the site's indigo field — this is the option for
// users who want the app to sit quietly next to stock M3 apps.
private val PoxMaterialDarkScheme = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFF4CE0A5),
    onPrimary = Color(0xFF05130E),
    primaryContainer = Color(0xFF00513A),
    onPrimaryContainer = Color(0xFFA9F5D6),
    inversePrimary = Color(0xFF006A4C),
    secondary = Color(0xFFB9CBC1),
    onSecondary = Color(0xFF23342C),
    secondaryContainer = Color(0xFF394B42),
    onSecondaryContainer = Color(0xFFD5E7DC),
    tertiary = Color(0xFFFFB4AB),
    onTertiary = Color(0xFF690005),
    tertiaryContainer = Color(0xFF93000A),
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF121316),
    onBackground = Color(0xFFE6E3EA),
    surface = Color(0xFF121316),
    onSurface = Color(0xFFE6E3EA),
    surfaceVariant = Color(0xFF23242A),
    onSurfaceVariant = Color(0xFFB6B3BD),
    surfaceTint = Color(0xFF4CE0A5),
    inverseSurface = Color(0xFFE6E3EA),
    inverseOnSurface = Color(0xFF2B2C33),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF918E99),
    outlineVariant = Color(0xFF46464F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF38393F),
    surfaceDim = Color(0xFF0C0D0F),
    surfaceContainerLowest = Color(0xFF0C0D0F),
    surfaceContainerLow = Color(0xFF1B1C21),
    surfaceContainer = Color(0xFF1B1C21),
    surfaceContainerHigh = Color(0xFF23242A),
    surfaceContainerHighest = Color(0xFF2B2C33)
)

// Liquid Glass: Apple-inspired material rather than a palette. Deep blue field,
// light ink, and deliberately translucent surface containers so the gradient
// backdrop reads through every card. Mint stays the accent.
private val PoxGlassScheme = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFF7CEECB),
    onPrimary = Color(0xFF05241B),
    primaryContainer = Color(0x337CEECB),
    onPrimaryContainer = Color(0xFFC9FBEC),
    inversePrimary = Color(0xFF006A4C),
    secondary = Color(0xFF9DB8FF),
    onSecondary = Color(0xFF0A1633),
    secondaryContainer = Color(0x339DB8FF),
    onSecondaryContainer = Color(0xFFDCE5FF),
    tertiary = Color(0xFFFFB3AB),
    onTertiary = Color(0xFF2B0503),
    tertiaryContainer = Color(0x33FFB3AB),
    onTertiaryContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0A1220),
    onBackground = Color(0xFFF2F5FF),
    surface = Color(0xFF0A1220),
    onSurface = Color(0xFFF2F5FF),
    surfaceVariant = Color(0x1AFFFFFF),
    onSurfaceVariant = Color(0xFFBDC7E2),
    surfaceTint = Color(0xFF7CEECB),
    inverseSurface = Color(0xFFF2F5FF),
    inverseOnSurface = Color(0xFF16203A),
    error = Color(0xFFFF9A90),
    onError = Color(0xFF2B0503),
    errorContainer = Color(0x33FF9A90),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF8B97B8),
    outlineVariant = Color(0x38FFFFFF),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF1B2740),
    surfaceDim = Color(0xFF070D18),
    surfaceContainerLowest = Color(0xFF070D18),
    surfaceContainerLow = Color(0x14FFFFFF),
    surfaceContainer = Color(0x1AFFFFFF),
    surfaceContainerHigh = Color(0x24FFFFFF),
    surfaceContainerHighest = Color(0x2EFFFFFF)
)

internal fun poxSchemeFor(mode: ThemeMode, systemDark: Boolean) = when (mode) {
    ThemeMode.SYSTEM -> if (systemDark) PoxIndigoScheme else PoxLightScheme
    ThemeMode.DARK -> PoxIndigoScheme
    ThemeMode.LIGHT -> PoxLightScheme
    ThemeMode.MINT -> PoxMintScheme
    ThemeMode.MATERIAL_DARK -> PoxMaterialDarkScheme
    ThemeMode.GLASS -> PoxGlassScheme
}
