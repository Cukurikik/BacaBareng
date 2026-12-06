package com.bacabareng.app.ui.browse.migration.manga

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallExtendedFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.manga.components.BaseMangaListItem
import com.bacabareng.app.util.system.toast
import kotlinx.coroutines.flow.collectLatest
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.core.navigation.MigrationConfigRoute
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.automirroredrounded.ArrowForward
import bacabareng.domain.manga.model.Manga
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.FastScrollLazyColumn
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.screens.LoadingScreen
import bacabareng.presentation.core.util.selectedBackground
import bacabareng.presentation.core.util.shouldExpandFAB

@Composable
fun MigrateMangaScreen(sourceId: Long) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel =
        assistedMetroViewModel<MigrateMangaViewModel, MigrateMangaViewModel.Factory> { create(sourceId = sourceId) }

    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state.isLoading) {
        LoadingScreen()
        return
    }

    BackHandler(enabled = state.selectionMode) {
        viewModel.clearSelection()
    }

    val lazyListState = rememberLazyListState()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = state.source!!.name,
                navigateUp = {
                    if (state.selectionMode) {
                        viewModel.clearSelection()
                    } else {
                        navigator.pop()
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            SmallExtendedFloatingActionButton(
                text = { Text(text = stringResource(MR.strings.migrationConfigScreen_continueButtonText)) },
                icon = {
                    Icon(imageVector = MaterialSymbols.AutoMirroredRounded.ArrowForward, contentDescription = null)
                },
                onClick = {
                    val selection = state.selection
                    viewModel.clearSelection()
                    navigator.push(MigrationConfigRoute(selection.toList()))
                },
                expanded = lazyListState.shouldExpandFAB(),
                modifier = Modifier.animateFloatingActionButton(
                    visible = state.selectionMode,
                    alignment = Alignment.BottomEnd,
                ),
            )
        },
    ) { contentPadding ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.empty_screen,
                modifier = Modifier.padding(contentPadding),
            )
            return@Scaffold
        }

        MigrateMangaContent(
            lazyListState = lazyListState,
            contentPadding = contentPadding,
            state = state,
            onClickItem = viewModel::toggleSelection,
            onClickCover = { navigator.push(MangaRoute(it.id)) },
        )
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                MigrationMangaEvent.FailedFetchingFavorites -> {
                    context.toast(MR.strings.internal_error)
                }
            }
        }
    }
}

@Composable
private fun MigrateMangaContent(
    lazyListState: LazyListState,
    contentPadding: PaddingValues,
    state: MigrateMangaViewModel.State,
    onClickItem: (Manga) -> Unit,
    onClickCover: (Manga) -> Unit,
) {
    FastScrollLazyColumn(
        state = lazyListState,
        contentPadding = contentPadding,
    ) {
        items(state.titles) { manga ->
            MigrateMangaItem(
                manga = manga,
                isSelected = manga.id in state.selection,
                onClickItem = onClickItem,
                onClickCover = onClickCover,
            )
        }
    }
}

@Composable
private fun MigrateMangaItem(
    manga: Manga,
    isSelected: Boolean,
    onClickItem: (Manga) -> Unit,
    onClickCover: (Manga) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseMangaListItem(
        modifier = modifier.selectedBackground(isSelected),
        manga = manga,
        onClickItem = { onClickItem(manga) },
        onClickCover = { onClickCover(manga) },
    )
}
