package com.bacabareng.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import bacabareng.domain.media.model.ReadingProfileSettings
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource
import com.bacabareng.app.ui.reader.setting.ReaderPreferences
import com.bacabareng.app.ui.reader.setting.ReadingMode

/**
 * Edits a reading profile: a name plus the v1 settings. Every setting
 * offers "follow global" (null): only the fields the user sets are stored,
 * so the rest keep following the global reader preferences.
 */
@Composable
fun ReadingProfileEditorDialog(
    initialName: String,
    initialSettings: ReadingProfileSettings?,
    isEdit: Boolean,
    onDismissRequest: () -> Unit,
    onSave: (String, ReadingProfileSettings) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var readingMode by remember { mutableStateOf(initialSettings?.readingMode) }
    var imageScaleType by remember { mutableStateOf(initialSettings?.imageScaleType) }
    var zoomStart by remember { mutableStateOf(initialSettings?.zoomStart) }
    var cropBorders by remember { mutableStateOf(initialSettings?.cropBorders) }
    var cropBordersWebtoon by remember { mutableStateOf(initialSettings?.cropBordersWebtoon) }
    var webtoonSidePadding by remember { mutableStateOf(initialSettings?.webtoonSidePadding) }
    var navigationModePager by remember { mutableStateOf(initialSettings?.navigationModePager) }
    var navigationModeWebtoon by remember { mutableStateOf(initialSettings?.navigationModeWebtoon) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        name,
                        ReadingProfileSettings(
                            readingMode = readingMode,
                            imageScaleType = imageScaleType,
                            zoomStart = zoomStart,
                            cropBorders = cropBorders,
                            cropBordersWebtoon = cropBordersWebtoon,
                            webtoonSidePadding = webtoonSidePadding,
                            navigationModePager = navigationModePager,
                            navigationModeWebtoon = navigationModeWebtoon,
                        ),
                    )
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        title = {
            Text(
                text = stringResource(
                    if (isEdit) MR.strings.reading_profile_edit else MR.strings.reading_profile_create,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
            ) {
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(MR.strings.name)) },
                    singleLine = true,
                )
                Text(
                    text = stringResource(MR.strings.reading_profile_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.pref_viewer_type),
                    selected = readingMode,
                    options = listOf(null) + ReadingMode.entries.drop(1).map { it.flagValue },
                    optionLabel = { value ->
                        value?.let { stringResource(ReadingMode.fromPreference(it).stringRes) }
                            ?: stringResource(MR.strings.reading_profile_use_global)
                    },
                    onSelect = { readingMode = it },
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.pref_image_scale_type),
                    selected = imageScaleType,
                    options = listOf(null) + (1..6).toList(),
                    optionLabel = { value ->
                        value?.let { stringResource(ReaderPreferences.ImageScaleType[it - 1]) }
                            ?: stringResource(MR.strings.reading_profile_use_global)
                    },
                    onSelect = { imageScaleType = it },
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.pref_zoom_start),
                    selected = zoomStart,
                    options = listOf(null) + (1..4).toList(),
                    optionLabel = { value ->
                        value?.let { stringResource(ReaderPreferences.ZoomStart[it - 1]) }
                            ?: stringResource(MR.strings.reading_profile_use_global)
                    },
                    onSelect = { zoomStart = it },
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.pref_crop_borders),
                    selected = cropBorders,
                    options = listOf(null, true, false),
                    optionLabel = { value ->
                        when (value) {
                            null -> stringResource(MR.strings.reading_profile_use_global)
                            true -> stringResource(MR.strings.smart_collection_yes)
                            false -> stringResource(MR.strings.smart_collection_no)
                        }
                    },
                    onSelect = { cropBorders = it },
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.reading_profile_crop_borders_webtoon),
                    selected = cropBordersWebtoon,
                    options = listOf(null, true, false),
                    optionLabel = { value ->
                        when (value) {
                            null -> stringResource(MR.strings.reading_profile_use_global)
                            true -> stringResource(MR.strings.smart_collection_yes)
                            false -> stringResource(MR.strings.smart_collection_no)
                        }
                    },
                    onSelect = { cropBordersWebtoon = it },
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.pref_webtoon_side_padding),
                    selected = webtoonSidePadding,
                    options = listOf(null, 0, 5, 10, 15, 20, 25),
                    optionLabel = { value ->
                        value?.let { "$it%" }
                            ?: stringResource(MR.strings.reading_profile_use_global)
                    },
                    onSelect = { webtoonSidePadding = it },
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.pref_viewer_nav),
                    selected = navigationModePager,
                    options = listOf(null) + (0..5).toList(),
                    optionLabel = { value ->
                        value?.let { stringResource(ReaderPreferences.TapZones[it]) }
                            ?: stringResource(MR.strings.reading_profile_use_global)
                    },
                    onSelect = { navigationModePager = it },
                )
                DropdownSelector(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(MR.strings.reading_profile_viewer_nav_webtoon),
                    selected = navigationModeWebtoon,
                    options = listOf(null) + (0..5).toList(),
                    optionLabel = { value ->
                        value?.let { stringResource(ReaderPreferences.TapZones[it]) }
                            ?: stringResource(MR.strings.reading_profile_use_global)
                    },
                    onSelect = { navigationModeWebtoon = it },
                )
            }
        },
    )
}

@Composable
private fun <T> DropdownSelector(
    label: String,
    selected: T,
    options: List<T>,
    // @Composable: labels are resolved with stringResource at the call
    // sites, which a plain (T) -> String lambda cannot do.
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.titleSmall)
        OutlinedButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = { expanded = true },
        ) {
            Text(text = optionLabel(selected))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                )
            }
        }
    }
}
