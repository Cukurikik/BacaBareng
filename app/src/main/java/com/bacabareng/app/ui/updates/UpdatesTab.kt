package com.bacabareng.app.ui.updates

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import bacabareng.core.common.i18n.stringResource
import bacabareng.core.common.preference.TriState
import bacabareng.core.navigation.DownloadQueueRoute
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.core.navigation.UpcomingRoute
import bacabareng.i18n.MR
import com.bacabareng.app.ui.home.ShowBottomNavEvent
import com.bacabareng.app.ui.home.TopLevelRoute
import com.bacabareng.app.ui.main.MainActivity
import com.bacabareng.app.ui.reader.ReaderActivity
import com.bacabareng.app.ui.updates.UpdatesViewModel.Event
import com.bacabareng.presentation.updates.UpdateScreen
import com.bacabareng.presentation.updates.UpdatesDeleteConfirmationDialog
import com.bacabareng.presentation.updates.UpdatesFilterDialog
import com.bacabareng.presentation.updates.UpdatesFilterState
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun UpdatesTab() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val resultBus = LocalResultEventBus.current
    val viewModel = metroViewModel<UpdatesViewModel>()
    val settingsViewModel = metroViewModel<UpdatesSettingsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val updatesPreferences = settingsViewModel.updatesPreferences
    val filterUnread by updatesPreferences.filterUnread.changes()
        .collectAsStateWithLifecycle(initialValue = updatesPreferences.filterUnread.get())
    val filterBookmarked by updatesPreferences.filterBookmarked.changes()
        .collectAsStateWithLifecycle(initialValue = updatesPreferences.filterBookmarked.get())
    val filterDownloaded by updatesPreferences.filterDownloaded.changes()
        .collectAsStateWithLifecycle(initialValue = updatesPreferences.filterDownloaded.get())
    val filterStarted by updatesPreferences.filterStarted.changes()
        .collectAsStateWithLifecycle(initialValue = updatesPreferences.filterStarted.get())

    UpdateScreen(
        state = state,
        snackbarHostState = viewModel.snackbarHostState,
        lastUpdated = viewModel.lastUpdated,
        filterState = UpdatesFilterState(
            unread = filterUnread,
            bookmarked = filterBookmarked,
            downloaded = filterDownloaded,
            started = filterStarted,
        ),
        onSetFilter = { property, value ->
            property(updatesPreferences).set(value)
        },
        onClearFilters = {
            // Qualified on purpose: the local filterUnread/filterBookmarked/
            // filterDownloaded/filterStarted vals above are TriState values,
            // not the preferences these names refer to here.
            updatesPreferences.filterUnread.set(TriState.DISABLED)
            updatesPreferences.filterBookmarked.set(TriState.DISABLED)
            updatesPreferences.filterDownloaded.set(TriState.DISABLED)
            updatesPreferences.filterStarted.set(TriState.DISABLED)
        },
        onClickCover = { item -> navigator.push(MangaRoute(item.update.mangaId)) },
        onSelectAll = viewModel::toggleAllSelection,
        onInvertSelection = viewModel::invertSelection,
        onUpdateLibrary = viewModel::updateLibrary,
        onDownloadChapter = viewModel::downloadChapters,
        onMultiBookmarkClicked = viewModel::bookmarkUpdates,
        onMultiMarkAsReadClicked = viewModel::markUpdatesRead,
        onMultiDeleteClicked = viewModel::showConfirmDeleteChapters,
        onUpdateSelected = viewModel::toggleSelection,
        onOpenChapter = {
            val intent = ReaderActivity.newIntent(context, it.update.mangaId, it.update.chapterId)
            context.startActivity(intent)
        },
        onCalendarClicked = { navigator.push(UpcomingRoute) },
        onFilterClicked = viewModel::showFilterDialog,
        hasActiveFilters = state.hasActiveFilters,
    )

    val onDismissDialog = { viewModel.setDialog(null) }
    when (val dialog = state.dialog) {
        is UpdatesViewModel.Dialog.DeleteConfirmation -> {
            UpdatesDeleteConfirmationDialog(
                onDismissRequest = onDismissDialog,
                onConfirm = { viewModel.deleteChapters(dialog.toDelete) },
            )
        }
        is UpdatesViewModel.Dialog.FilterSheet -> {
            UpdatesFilterDialog(
                onDismissRequest = onDismissDialog,
                viewModel = settingsViewModel,
            )
        }
        null -> {}
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                Event.InternalError -> viewModel.snackbarHostState.showSnackbar(
                    context.stringResource(MR.strings.internal_error),
                )
                is Event.LibraryUpdateTriggered -> {
                    val msg = if (event.started) {
                        MR.strings.updating_library
                    } else {
                        MR.strings.update_already_running
                    }
                    viewModel.snackbarHostState.showSnackbar(context.stringResource(msg))
                }
            }
        }
    }

    LaunchedEffect(state.selectionMode) {
        resultBus.sendResult(
            result = ShowBottomNavEvent(!state.selectionMode),
        )
    }

    LaunchedEffect(state.isLoading) {
        if (!state.isLoading) {
            (context as? MainActivity)?.ready = true
        }
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Updates.reselectEventKey) {
        navigator.push(DownloadQueueRoute)
    }

    DisposableEffect(Unit) {
        viewModel.resetNewUpdatesCount()

        onDispose {
            viewModel.resetNewUpdatesCount()
        }
    }
}
