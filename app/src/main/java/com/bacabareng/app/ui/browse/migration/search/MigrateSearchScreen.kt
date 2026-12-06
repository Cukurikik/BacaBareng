package com.bacabareng.app.ui.browse.migration.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation3.runtime.result.LocalResultEventBus
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import com.bacabareng.presentation.browse.MigrateSearchScreen
import com.bacabareng.app.ui.browse.source.globalsearch.SearchViewModel
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.core.navigation.MigrateSourceSearchRoute
import bacabareng.core.navigation.MigrationListRoute
import bacabareng.feature.migration.dialog.MigrateMangaDialog
import bacabareng.feature.migration.list.MatchOverrideEvent
@Composable
fun MigrateSearchScreen(mangaId: Long) {
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current

    val viewModel =
        assistedMetroViewModel<MigrateSearchViewModel, MigrateSearchViewModel.Factory> { create(mangaId = mangaId) }
    val state by viewModel.state.collectAsState()

    MigrateSearchScreen(
        state = state,
        fromSourceId = state.from?.source,
        navigateUp = navigator::pop,
        onChangeSearchQuery = viewModel::updateSearchQuery,
        onSearch = { viewModel.search() },
        getManga = { viewModel.getManga(it) },
        onChangeSearchFilter = viewModel::setSourceFilter,
        onToggleResults = viewModel::toggleFilterResults,
        onClickSource = { navigator.push(MigrateSourceSearchRoute(state.from!!.id, it.id, state.searchQuery)) },
        onClickItem = {
            val migrateListRoute = navigator
                .routes.filterIsInstance<MigrationListRoute>()
                .lastOrNull()

            if (migrateListRoute == null) {
                viewModel.setMigrateDialog(mangaId, it)
            } else {
                resultEventBus.sendResult(
                    result = MatchOverrideEvent(current = mangaId, target = it.id),
                )
                navigator.popTo { screen -> screen is MigrationListRoute }
            }
        },
        onLongClickItem = { navigator.push(MangaRoute(it.id, true)) },
    )

    when (val dialog = state.dialog) {
        is SearchViewModel.Dialog.Migrate -> {
            MigrateMangaDialog(
                current = dialog.current,
                target = dialog.target,
                // Initiated from the context of [dialog.current] so we show [dialog.target].
                onClickTitle = { navigator.push(MangaRoute(dialog.target.id, true)) },
                onDismissRequest = { viewModel.clearDialog() },
                onComplete = { navigator.replace(MangaRoute(dialog.target.id)) },
            )
        }
        else -> {}
    }
}
