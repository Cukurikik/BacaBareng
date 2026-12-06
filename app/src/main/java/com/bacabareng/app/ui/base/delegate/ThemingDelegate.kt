package com.bacabareng.app.ui.base.delegate

import android.app.Activity
import bacabareng.app.di.appGraph
import com.bacabareng.app.R
import com.bacabareng.domain.ui.model.AppTheme

interface ThemingDelegate {
    fun applyAppTheme(activity: Activity)

    companion object {
        fun getThemeResIds(appTheme: AppTheme, isAmoled: Boolean): List<Int> {
            return buildList(2) {
                add(themeResources.getOrDefault(appTheme, R.style.Theme_Bacabareng))
                if (isAmoled) add(R.style.ThemeOverlay_Bacabareng_Amoled)
            }
        }
    }
}

class ThemingDelegateImpl : ThemingDelegate {
    override fun applyAppTheme(activity: Activity) {
        val uiPreferences = activity.appGraph.uiPreferences
        ThemingDelegate.getThemeResIds(uiPreferences.appTheme.get(), uiPreferences.themeDarkAmoled.get())
            .forEach(activity::setTheme)
    }
}

private val themeResources: Map<AppTheme, Int> = mapOf(
    AppTheme.MONET to R.style.Theme_Bacabareng_Monet,
    AppTheme.CATPPUCCIN to R.style.Theme_Bacabareng_Catppuccin,
    AppTheme.TOKYONIGHT to R.style.Theme_Bacabareng_TokyoNight,
    AppTheme.GREEN_APPLE to R.style.Theme_Bacabareng_GreenApple,
    AppTheme.LAVENDER to R.style.Theme_Bacabareng_Lavender,
    AppTheme.MIDNIGHT_DUSK to R.style.Theme_Bacabareng_MidnightDusk,
    AppTheme.MONOCHROME to R.style.Theme_Bacabareng_Monochrome,
    AppTheme.NORD to R.style.Theme_Bacabareng_Nord,
    AppTheme.STRAWBERRY_DAIQUIRI to R.style.Theme_Bacabareng_StrawberryDaiquiri,
    AppTheme.TAKO to R.style.Theme_Bacabareng_Tako,
    AppTheme.TEALTURQUOISE to R.style.Theme_Bacabareng_TealTurquoise,
    AppTheme.YINYANG to R.style.Theme_Bacabareng_YinYang,
    AppTheme.YOTSUBA to R.style.Theme_Bacabareng_Yotsuba,
    AppTheme.TIDAL_WAVE to R.style.Theme_Bacabareng_TidalWave,
)
