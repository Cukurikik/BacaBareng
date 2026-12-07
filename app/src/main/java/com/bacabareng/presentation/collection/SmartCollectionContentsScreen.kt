package com.bacabareng.presentation.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import bacabareng.domain.collection.model.SmartCollectionContents
import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.asMangaCover
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.Edit
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.screens.EmptyScreenAction
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.collection.SmartCollectionScreenState
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.library.components.MangaListItem
import com.bacabareng.presentation.library.components.UnreadBadge
import com.bacabareng.presentation.library.components.readProgress

/**
 * The contents of one smart collection. The three evaluation outcomes are
 * shown as three distinct states: the manga list, an explicit empty state,
 * and an honest error state naming the broken rule — never an empty list
 * standing in for a broken rule.
 */
@Composable
fun SmartCollectionContentsScreen(
    state: SmartCollectionScreenState.Success,
    onClickManga: (LibraryManga) -> Unit,
    onClickEditRule: () -> Unit,
    navigateUp: () -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = state.rule.name,
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconButton(onClick = onClickEditRule) {
                        Icon(
                            imageVector = MaterialSymbols.Rounded.Edit,
                            contentDescription = stringResource(MR.strings.action_edit),
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        when (val contents = state.contents) {
            is SmartCollectionContents.Populated -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = paddingValues +
                        topSmallPaddingValues +
                        PaddingValues(vertical = MaterialTheme.padding.extraSmall),
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    items(
                        items = contents.items,
                        key = { item -> item.manga.id },
                        contentType = { "smart_collection_manga" },
                    ) { libraryManga ->
                        MangaListItem(
                            coverData = libraryManga.manga.asMangaCover(),
                            title = libraryManga.manga.title,
                            onClick = { onClickManga(libraryManga) },
                            onLongClick = {},
                            badge = { UnreadBadge(count = libraryManga.unreadCount) },
                            progress = readProgress(libraryManga),
                        )
                    }
                }
            }
            SmartCollectionContents.Empty -> {
                EmptyScreen(
                    stringRes = MR.strings.smart_collection_contents_empty,
                    modifier = Modifier.padding(paddingValues),
                )
            }
            is SmartCollectionContents.InvalidRule -> {
                EmptyScreen(
                    message = stringResource(
                        MR.strings.smart_collection_rule_invalid,
                        contents.ruleName,
                    ),
                    modifier = Modifier.padding(paddingValues),
                    actions = listOf(
                        EmptyScreenAction(
                            stringRes = MR.strings.smart_collection_edit,
                            icon = MaterialSymbols.Rounded.Edit,
                            onClick = onClickEditRule,
                        ),
                    ),
                )
            }
        }
    }
}
