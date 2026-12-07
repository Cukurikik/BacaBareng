package com.bacabareng.presentation.manga

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.RadioItem
import bacabareng.presentation.core.components.material.TextButton
import bacabareng.presentation.core.i18n.stringResource

/**
 * Picks the reading profile for one title (F05): "no profile" reads with
 * the globals, any other row assigns that profile. Picking closes the
 * dialog only when the view model reports success; profiles are created
 * and edited under Settings → Reader, not here.
 */
@Composable
fun ReadingProfilePickerDialog(
    profiles: List<ReadingProfile>,
    assignedProfileId: Long?,
    onProfileSelected: (Long?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(MR.strings.reading_profile_for_this_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (profiles.isEmpty()) {
                    Text(stringResource(MR.strings.reading_profile_empty))
                }
                RadioItem(
                    label = stringResource(MR.strings.reading_profile_no_profile),
                    selected = assignedProfileId == null,
                    onClick = { onProfileSelected(null) },
                )
                profiles.forEach { profile ->
                    RadioItem(
                        label = profile.name,
                        selected = assignedProfileId == profile.id,
                        onClick = { onProfileSelected(profile.id) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(MR.strings.action_cancel))
            }
        },
    )
}
