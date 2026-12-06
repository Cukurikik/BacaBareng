package com.bacabareng.presentation.more.onboarding

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import bacabareng.app.di.appGraph
import bacabareng.i18n.MR
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.util.collectAsState
import com.bacabareng.domain.ui.model.AppTheme
import com.bacabareng.domain.ui.model.setAppCompatDelegateThemeMode
import com.bacabareng.presentation.more.settings.widget.AppThemeModePreferenceWidget
import com.bacabareng.presentation.more.settings.widget.AppThemePreferenceWidget

internal class ThemeStep : OnboardingStep {

    override val isComplete: Boolean = true

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val uiPreferences = remember { context.appGraph.uiPreferences }
        val themeModePref = uiPreferences.themeMode
        val themeMode by themeModePref.collectAsState()

        val appThemePref = uiPreferences.appTheme
        val appTheme by appThemePref.collectAsState()

        val amoledPref = uiPreferences.themeDarkAmoled
        val amoled by amoledPref.collectAsState()

        // "Malam Membaca" (AppTheme.DEFAULT) is the default theme. UiPreferences
        // falls back to MONET on devices with dynamic color, so pin the default
        // explicitly for first-run users who never picked a theme. A theme
        // already picked — e.g. when re-running onboarding from Settings — is kept.
        LaunchedEffect(Unit) {
            if (!appThemePref.isSet()) {
                appThemePref.set(AppTheme.DEFAULT)
            }
        }

        Column {
            Text(
                text = stringResource(MR.strings.onboarding_theme_info),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            AppThemeModePreferenceWidget(
                value = themeMode,
                onItemClick = {
                    themeModePref.set(it)
                    setAppCompatDelegateThemeMode(it)
                },
            )

            AppThemePreferenceWidget(
                value = appTheme,
                amoled = amoled,
                onItemClick = { appThemePref.set(it) },
            )
        }
    }
}
