package com.bacabareng.presentation.more.onboarding

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.Check
import bacabareng.presentation.core.i18n.stringResource
import com.bacabareng.app.util.system.LocaleHelper
import java.util.Locale

internal class LanguageStep : OnboardingStep {

    private var selectedTag by mutableStateOf(currentTag())

    override val isComplete: Boolean = true

    @Composable
    override fun Content() {
        Column(
            modifier = Modifier.padding(vertical = 8.dp),
        ) {
            Text(
                text = stringResource(MR.strings.pref_app_language),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            LanguageRow(tag = INDONESIAN_TAG)
            LanguageRow(tag = ENGLISH_TAG)
        }
    }

    @Composable
    private fun LanguageRow(tag: String) {
        val selected = selectedTag == tag
        ListItem(
            modifier = Modifier.clickable { select(tag) },
            trailingContent = {
                if (selected) {
                    Icon(
                        imageVector = MaterialSymbols.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            },
            supportingContent = { Text(LocaleHelper.getDisplayName(tag)) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            content = { Text(LocaleHelper.getLocalizedDisplayName(tag)) },
        )
    }

    private fun select(tag: String) {
        if (tag == selectedTag) return
        selectedTag = tag
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
    }

    companion object {
        // Tags match the locale directories in i18n/src/commonMain/moko-resources
        // (base is Indonesian, en is English); AppLanguageScreen reads the same
        // tags from the generated locales_config.xml.
        private const val INDONESIAN_TAG = "in"
        private const val ENGLISH_TAG = "en"

        private fun currentTag(): String {
            val applied = AppCompatDelegate.getApplicationLocales().get(0)?.language
            if (applied == "in" || applied == "id") return INDONESIAN_TAG
            if (applied == "en") return ENGLISH_TAG
            return when (Locale.getDefault().language) {
                "in", "id" -> INDONESIAN_TAG
                "en" -> ENGLISH_TAG
                // The app's default language is Indonesian
                else -> INDONESIAN_TAG
            }
        }
    }
}
