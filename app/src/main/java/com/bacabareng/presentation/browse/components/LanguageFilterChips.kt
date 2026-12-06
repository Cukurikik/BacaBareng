package com.bacabareng.presentation.browse.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource
import com.bacabareng.app.util.system.LocaleHelper

/**
 * Horizontal language chips ("Semua" plus one per language present). Shown
 * only when more than one language is present; with a single language there
 * is nothing to filter. The caller owns the selected language.
 */
@Composable
fun LanguageFilterChips(
    languages: List<String>,
    selectedLanguage: String?,
    onSelectLanguage: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (languages.size < 2) return
    val context = LocalContext.current
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = MaterialTheme.padding.medium),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item(key = "language-all") {
            FilterChip(
                selected = selectedLanguage == null,
                onClick = { onSelectLanguage(null) },
                label = { Text(text = stringResource(MR.strings.all)) },
            )
        }
        items(
            items = languages,
            key = { "language-$it" },
        ) { language ->
            FilterChip(
                selected = selectedLanguage == language,
                onClick = { onSelectLanguage(language) },
                label = { Text(text = LocaleHelper.getSourceDisplayName(language, context)) },
            )
        }
    }
}
