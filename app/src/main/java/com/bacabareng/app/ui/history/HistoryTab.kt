package com.bacabareng.app.ui.history

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.ResultEffect
import bacabareng.core.common.i18n.stringResource
import bacabareng.core.navigation.CategoryRoute
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.domain.chapter.model.Chapter
import bacabareng.feature.migration.dialog.MigrateMangaDialog
import bacabareng.i18n.MR
import com.bacabareng.app.ui.home.TopLevelRoute
import com.bacabareng.app.ui.main.MainActivity
import com.bacabareng.app.ui.reader.ReaderActivity
import com.bacabareng.presentation.category.components.ChangeCategoryDialog
import com.bacabareng.presentation.history.HistoryScreen
import com.bacabareng.presentation.history.components.HistoryDeleteAllDialog
import com.bacabareng.presentation.history.components.HistoryDeleteDialog
import com.bacabareng.presentation.manga.DuplicateMangaDialog
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun HistoryTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel = metroViewModel<HistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    HistoryScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onClickCover = { navigator.push(MangaRoute(it)) },
        onClickResume = viewModel::getNextChapterForManga,
        onDialogChange = viewModel::setDialog,
        onClickFavorite = viewModel::addFavorite,
    )

    val onDismissRequest = { viewModel.setDialog(null) }
    when (val dialog = state.dialog) {
        is HistoryViewModel.Dialog.Delete -> {
            HistoryDeleteDialog(
                onDismissRequest = onDismissRequest,
                onDelete = { all ->
                    if (all) {
                        viewModel.removeAllFromHistory(dialog.history.mangaId)
                    } else {
                        viewModel.removeFromHistory(dialog.history)
                    }
                },
            )
        }
        is HistoryViewModel.Dialog.DeleteAll -> {
            HistoryDeleteAllDialog(
                onDismissRequest = onDismissRequest,
                onDelete = viewModel::removeAllHistory,
            )
        }
        is HistoryViewModel.Dialog.DuplicateManga -> {
            DuplicateMangaDialog(
                duplicates = dialog.duplicates,
                onDismissRequest = onDismissRequest,
                onConfirm = { viewModel.addFavorite(dialog.manga) },
                onOpenManga = { navigator.push(MangaRoute(it.id)) },
                onMigrate = { viewModel.showMigrateDialog(dialog.manga, it) },
            )
        }
        is HistoryViewModel.Dialog.ChangeCategory -> {
            ChangeCategoryDialog(
                initialSelection = dialog.initialSelection,
                onDismissRequest = onDismissRequest,
                onEditCategories = { navigator.push(CategoryRoute) },
                onConfirm = { include, _ ->
                    viewModel.moveMangaToCategoriesAndAddToLibrary(dialog.manga, include)
                },
            )
        }
        is HistoryViewModel.Dialog.Migrate -> {
            MigrateMangaDialog(
                current = dialog.current,
                target = dialog.target,
                // Initiated from the context of [dialog.target] so we show [dialog.current].
                onClickTitle = { navigator.push(MangaRoute(dialog.current.id)) },
                onDismissRequest = onDismissRequest,
            )
        }
        null -> {}
    }

    LaunchedEffect(state.list) {
        if (state.list != null) {
            (context as? MainActivity)?.ready = true
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { e ->
            when (e) {
                HistoryViewModel.Event.InternalError ->
                    snackbarHostState.showSnackbar(context.stringResource(MR.strings.internal_error))
                HistoryViewModel.Event.HistoryCleared ->
                    snackbarHostState.showSnackbar(context.stringResource(MR.strings.clear_history_completed))
                is HistoryViewModel.Event.OpenChapter -> openChapter(context, snackbarHostState, e.chapter)
            }
        }
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.History.reselectEventKey) {
        openChapter(context, snackbarHostState, viewModel.getNextChapter())
    }
}

private suspend fun openChapter(context: Context, snackbarHostState: SnackbarHostState, chapter: Chapter?) {
    if (chapter != null) {
        val intent = ReaderActivity.newIntent(context, chapter.mangaId, chapter.id)
        context.startActivity(intent)
    } else {
        snackbarHostState.showSnackbar(context.stringResource(MR.strings.no_next_chapter))
    }
}
