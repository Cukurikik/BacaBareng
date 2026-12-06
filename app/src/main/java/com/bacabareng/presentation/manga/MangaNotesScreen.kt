package com.bacabareng.presentation.manga

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.components.AppBarTitle
import com.bacabareng.presentation.manga.components.MangaNotesTextArea
import com.bacabareng.app.ui.manga.notes.MangaNotesViewModel
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.i18n.stringResource

@Composable
fun MangaNotesScreen(
    state: MangaNotesViewModel.State,
    navigateUp: () -> Unit,
    onUpdate: (String) -> Unit,
) {
    Scaffold(
        topBar = { topBarScrollBehavior ->
            AppBar(
                titleContent = {
                    AppBarTitle(
                        title = stringResource(MR.strings.action_edit_notes),
                        subtitle = state.manga.title,
                    )
                },
                navigateUp = navigateUp,
                scrollBehavior = topBarScrollBehavior,
            )
        },
    ) { contentPadding ->
        MangaNotesTextArea(
            state = state,
            onUpdate = onUpdate,
            modifier = Modifier
                .padding(contentPadding)
                .consumeWindowInsets(contentPadding)
                .imePadding(),
        )
    }
}
