package com.bacabareng.presentation.collection

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import bacabareng.domain.media.model.CollectionRule
import bacabareng.i18n.MR
import bacabareng.presentation.core.i18n.stringResource

@Composable
fun SmartCollectionDeleteDialog(
    rule: CollectionRule,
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
            Text(text = stringResource(MR.strings.smart_collection_delete))
        },
        text = {
            Text(
                text = stringResource(
                    MR.strings.smart_collection_delete_confirm,
                    rule.name,
                ),
            )
        },
    )
}
