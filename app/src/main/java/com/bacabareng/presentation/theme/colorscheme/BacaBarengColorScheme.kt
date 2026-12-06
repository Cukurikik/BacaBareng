package com.bacabareng.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Colors for BacaBareng — malam membaca (default theme)
 * Dark scheme aligned with the Stitch "Malam Membaca" design tokens
 * (DESIGN.md in stitch_bacabareng_manga_library_0_bi8h.zip).
 *
 * Key colors:
 * Primary #CFBCFF
 * Secondary #D0BCFF
 * Tertiary #E7C365
 */
internal object BacaBarengColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFFCFBCFF),
        onPrimary = Color(0xFF381E72),
        primaryContainer = Color(0xFF6750A4),
        onPrimaryContainer = Color(0xFFE0D2FF),
        inversePrimary = Color(0xFF6750A4),
        secondary = Color(0xFFD0BCFF), // Unread badge
        onSecondary = Color(0xFF37265E), // Unread badge text
        secondaryContainer = Color(0xFF503F79), // Navigation bar selector pill & pro
        onSecondaryContainer = Color(0xFFC2AEF0), // Navigation bar selector icon
        tertiary = Color(0xFFE7C365), // Downloaded badge
        onTertiary = Color(0xFF3E2E00), // Downloaded badge text
        tertiaryContainer = Color(0xFFC9A74D),
        onTertiaryContainer = Color(0xFF503D00),
        background = Color(0xFF141218),
        onBackground = Color(0xFFE7E0E9),
        surface = Color(0xFF141218),
        onSurface = Color(0xFFE7E0E9),
        surfaceVariant = Color(0xFF36343A), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFFCBC4D2),
        surfaceTint = Color(0xFFCFBCFF),
        inverseSurface = Color(0xFFE7E0E9),
        inverseOnSurface = Color(0xFF322F36),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        outline = Color(0xFF948E9C),
        outlineVariant = Color(0xFF494551),
        surfaceDim = Color(0xFF141218),
        surfaceBright = Color(0xFF3B383F),
        surfaceContainerLowest = Color(0xFF0F0D13),
        surfaceContainerLow = Color(0xFF1D1B21),
        surfaceContainer = Color(0xFF211F25), // Navigation bar background
        surfaceContainerHigh = Color(0xFF2B292F),
        surfaceContainerHighest = Color(0xFF36343A),
        primaryFixed = Color(0xFFE9DDFF),
        primaryFixedDim = Color(0xFFCFBCFF),
        onPrimaryFixed = Color(0xFF22005D),
        onPrimaryFixedVariant = Color(0xFF4F378A),
        secondaryFixed = Color(0xFFE9DDFF),
        secondaryFixedDim = Color(0xFFD0BCFF),
        onSecondaryFixed = Color(0xFF210F48),
        onSecondaryFixedVariant = Color(0xFF4D3D76),
        tertiaryFixed = Color(0xFFFFDF93),
        tertiaryFixedDim = Color(0xFFE7C365),
        onTertiaryFixed = Color(0xFF241A00),
        onTertiaryFixedVariant = Color(0xFF594400),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF6750A4),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFEADDFF),
        onPrimaryContainer = Color(0xFF21005D),
        inversePrimary = Color(0xFFD0BCFF),
        secondary = Color(0xFF625B71), // Unread badge
        onSecondary = Color(0xFFFFFFFF), // Unread badge text
        secondaryContainer = Color(0xFFE8DEF8), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFF1D192B), // Navigation bar selector icon
        tertiary = Color(0xFF7D5260), // Downloaded badge
        onTertiary = Color(0xFFFFFFFF), // Downloaded badge text
        tertiaryContainer = Color(0xFFFFD8E4),
        onTertiaryContainer = Color(0xFF31111D),
        background = Color(0xFFFEF7FF),
        onBackground = Color(0xFF1D1B20),
        surface = Color(0xFFFEF7FF),
        onSurface = Color(0xFF1D1B20),
        surfaceVariant = Color(0xFFE7E0EC), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFF49454F),
        surfaceTint = Color(0xFF6750A4),
        inverseSurface = Color(0xFF322F35),
        inverseOnSurface = Color(0xFFF5EFF7),
        error = Color(0xFFB3261E),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFF9DEDC),
        onErrorContainer = Color(0xFF410E0B),
        outline = Color(0xFF79747E),
        outlineVariant = Color(0xFFCAC4D0),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F2FA),
        surfaceContainer = Color(0xFFF3EDF7), // Navigation bar background
        surfaceContainerHigh = Color(0xFFECE6F0),
        surfaceContainerHighest = Color(0xFFE6E0E9),
    )
}
