package com.bacabareng.presentation.profile

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.i18n.MR
import bacabareng.presentation.core.i18n.stringResource

@Composable
fun ReadingProfileDeleteDialog(
    profile: ReadingProfile,
    onDismissRequest: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                onClick = {
                    onDelete()
                    onDismissRequest()
                },
            ) {
                Text(text = stringResource(MR.strings.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(MR.strings.action_cancel))
            }
        },
        title = {
            Text(text = stringResource(MR.strings.reading_profile_delete))
        },
        text = {
            Text(
                text = stringResource(
                    MR.strings.reading_profile_delete_confirm,
                    profile.name,
                ),
            )
        },
    )
}
