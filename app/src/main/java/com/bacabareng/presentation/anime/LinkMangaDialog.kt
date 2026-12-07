package com.bacabareng.presentation.anime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource
import com.bacabareng.app.ui.anime.LinkCandidate
import com.bacabareng.app.ui.anime.LinkDialogState

/**
 * Manga link dialog (F18): the user picks one title-matched candidate
 * and confirms. Picking never links anything by itself — the link is
 * only made after confirmation, through LinkMangaToSeries. An empty
 * candidate list says so honestly instead of inventing a link.
 */
@Composable
fun LinkMangaDialog(
    state: LinkDialogState,
    onDismissRequest: () -> Unit,
    onSelectCandidate: (LinkCandidate) -> Unit,
    onConfirm: () -> Unit,
) {
    when (state) {
        LinkDialogState.Hidden -> return
        LinkDialogState.Loading,
        is LinkDialogState.Linking,
        -> {
            AlertDialog(
                onDismissRequest = {},
                confirmButton = {},
                title = {
                    Text(text = stringResource(MR.strings.anime_detail_link_manga))
                },
                text = {
                    CircularProgressIndicator()
                },
            )
        }
        is LinkDialogState.Candidates -> {
            AlertDialog(
                onDismissRequest = onDismissRequest,
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = onDismissRequest) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                },
                title = {
                    Text(text = stringResource(MR.strings.anime_detail_link_manga))
                },
                text = {
                    if (state.candidates.isEmpty()) {
                        Text(text = stringResource(MR.strings.anime_detail_link_no_candidates))
                    } else {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                        ) {
                            state.candidates.forEach { candidate ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectCandidate(candidate) }
                                        .padding(vertical = MaterialTheme.padding.extraSmall),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = candidate.title,
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                        Text(
                                            text = candidate.sourceName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
            )
        }
        is LinkDialogState.Confirm -> {
            val candidate = state.candidate
            AlertDialog(
                onDismissRequest = onDismissRequest,
                confirmButton = {
                    TextButton(onClick = onConfirm) {
                        Text(text = stringResource(MR.strings.anime_detail_link_manga))
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissRequest) {
                        Text(text = stringResource(MR.strings.action_cancel))
                    }
                },
                title = {
                    Text(text = stringResource(MR.strings.anime_detail_link_confirm_title))
                },
                text = {
                    Text(
                        text = stringResource(
                            MR.strings.anime_detail_link_confirm_text,
                            candidate.sourceName,
                            candidate.url,
                        ),
                    )
                },
            )
        }
    }
}
