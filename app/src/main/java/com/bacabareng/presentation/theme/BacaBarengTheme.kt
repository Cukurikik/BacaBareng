package com.bacabareng.presentation.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.bacabareng.domain.ui.model.AppTheme
import com.bacabareng.presentation.theme.colorscheme.BaseColorScheme
import com.bacabareng.presentation.theme.colorscheme.CatppuccinColorScheme
import com.bacabareng.presentation.theme.colorscheme.GreenAppleColorScheme
import com.bacabareng.presentation.theme.colorscheme.LavenderColorScheme
import com.bacabareng.presentation.theme.colorscheme.MidnightDuskColorScheme
import com.bacabareng.presentation.theme.colorscheme.MonetColorScheme
import com.bacabareng.presentation.theme.colorscheme.MonochromeColorScheme
import com.bacabareng.presentation.theme.colorscheme.NordColorScheme
import com.bacabareng.presentation.theme.colorscheme.StrawberryColorScheme
import com.bacabareng.presentation.theme.colorscheme.BacaBarengColorScheme
import com.bacabareng.presentation.theme.colorscheme.TakoColorScheme
import com.bacabareng.presentation.theme.colorscheme.TealTurqoiseColorScheme
import com.bacabareng.presentation.theme.colorscheme.TidalWaveColorScheme
import com.bacabareng.presentation.theme.colorscheme.TokyoNightColorScheme
import com.bacabareng.presentation.theme.colorscheme.YinYangColorScheme
import com.bacabareng.presentation.theme.colorscheme.YotsubaColorScheme
import bacabareng.app.di.appGraph

@Composable
fun BacaBarengTheme(
    appTheme: AppTheme? = null,
    amoled: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val uiPreferences = remember { context.appGraph.uiPreferences }
    BaseBacaBarengTheme(
        appTheme = appTheme ?: uiPreferences.appTheme.get(),
        isAmoled = amoled ?: uiPreferences.themeDarkAmoled.get(),
        content = content,
    )
}

@Composable
fun BacaBarengPreviewTheme(
    appTheme: AppTheme = AppTheme.DEFAULT,
    isAmoled: Boolean = false,
    content: @Composable () -> Unit,
) = BaseBacaBarengTheme(appTheme, isAmoled, content)

@Composable
private fun BaseBacaBarengTheme(
    appTheme: AppTheme,
    isAmoled: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    MaterialExpressiveTheme(
        colorScheme = remember(appTheme, isDark, isAmoled) {
            getThemeColorScheme(
                context = context,
                appTheme = appTheme,
                isDark = isDark,
                isAmoled = isAmoled,
            )
        },
        typography = BacaBarengTypography,
        shapes = BacaBarengShapes,
        content = content,
    )
}

private fun getThemeColorScheme(
    context: Context,
    appTheme: AppTheme,
    isDark: Boolean,
    isAmoled: Boolean,
): ColorScheme {
    val colorScheme = if (appTheme == AppTheme.MONET) {
        MonetColorScheme(context)
    } else {
        colorSchemes.getOrDefault(appTheme, BacaBarengColorScheme)
    }
    return colorScheme.getColorScheme(
        isDark = isDark,
        isAmoled = isAmoled,
        overrideDarkSurfaceContainers = appTheme != AppTheme.MONET,
    )
}

private val colorSchemes: Map<AppTheme, BaseColorScheme> = mapOf(
    AppTheme.DEFAULT to BacaBarengColorScheme,
    AppTheme.CATPPUCCIN to CatppuccinColorScheme,
    AppTheme.TOKYONIGHT to TokyoNightColorScheme,
    AppTheme.GREEN_APPLE to GreenAppleColorScheme,
    AppTheme.LAVENDER to LavenderColorScheme,
    AppTheme.MIDNIGHT_DUSK to MidnightDuskColorScheme,
    AppTheme.MONOCHROME to MonochromeColorScheme,
    AppTheme.NORD to NordColorScheme,
    AppTheme.STRAWBERRY_DAIQUIRI to StrawberryColorScheme,
    AppTheme.TAKO to TakoColorScheme,
    AppTheme.TEALTURQUOISE to TealTurqoiseColorScheme,
    AppTheme.TIDAL_WAVE to TidalWaveColorScheme,
    AppTheme.YINYANG to YinYangColorScheme,
    AppTheme.YOTSUBA to YotsubaColorScheme,
)
