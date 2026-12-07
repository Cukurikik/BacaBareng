package com.bacabareng.presentation.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.model.ReadingProfileSettingsParser
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.Delete
import bacabareng.icons.materialsymbols.rounded.Edit
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.reader.profile.ReadingProfilesScreenState
import com.bacabareng.presentation.category.components.CategoryFloatingActionButton
import com.bacabareng.presentation.components.AppBar
import dev.icerock.moko.resources.StringResource

@Composable
fun ReadingProfilesScreen(
    state: ReadingProfilesScreenState.Success,
    onClickCreate: () -> Unit,
    onClickEdit: (ReadingProfile) -> Unit,
    onClickDelete: (ReadingProfile) -> Unit,
    navigateUp: () -> Unit,
) {
    val lazyListState = rememberLazyListState()
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.reading_profiles),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            CategoryFloatingActionButton(
                lazyListState = lazyListState,
                onCreate = onClickCreate,
            )
        },
    ) { paddingValues ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.reading_profile_empty,
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            contentPadding = paddingValues +
                topSmallPaddingValues +
                PaddingValues(horizontal = MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            items(
                items = state.profiles,
                key = { profile -> profile.id },
                contentType = { "reading_profile" },
            ) { profile ->
                ReadingProfileListItem(
                    profile = profile,
                    onClickEdit = { onClickEdit(profile) },
                    onClickDelete = { onClickDelete(profile) },
                )
            }
        }
    }
}

@Composable
private fun ReadingProfileListItem(
    profile: ReadingProfile,
    onClickEdit: () -> Unit,
    onClickDelete: () -> Unit,
) {
    val settings = ReadingProfileSettingsParser.parse(profile.settingsJson)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClickEdit)
            .padding(
                horizontal = MaterialTheme.padding.small,
                vertical = MaterialTheme.padding.small,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = if (settings == null) {
                    stringResource(MR.strings.reading_profile_settings_invalid)
                } else if (settings.isEmpty) {
                    stringResource(MR.strings.reading_profile_use_global)
                } else {
                    settings.summaryLabels().map { stringResource(it) }.joinToString(" · ")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (settings == null) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        IconButton(onClick = onClickEdit) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Edit,
                contentDescription = stringResource(MR.strings.action_edit),
            )
        }
        IconButton(onClick = onClickDelete) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Delete,
                contentDescription = stringResource(MR.strings.action_delete),
            )
        }
    }
}

private fun bacabareng.domain.media.model.ReadingProfileSettings.summaryLabels(): List<StringResource> {
    return buildList {
        if (readingMode != null) add(MR.strings.pref_viewer_type)
        if (imageScaleType != null) add(MR.strings.pref_image_scale_type)
        if (zoomStart != null) add(MR.strings.pref_zoom_start)
        if (cropBorders != null || cropBordersWebtoon != null) add(MR.strings.pref_crop_borders)
        if (webtoonSidePadding != null) add(MR.strings.pref_webtoon_side_padding)
        if (navigationModePager != null || navigationModeWebtoon != null) add(MR.strings.pref_viewer_nav)
    }
}
