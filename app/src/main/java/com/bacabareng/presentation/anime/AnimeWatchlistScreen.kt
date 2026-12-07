package com.bacabareng.presentation.anime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import bacabareng.domain.anime.interactor.AnimeWatchlistEntry
import bacabareng.domain.anime.interactor.AnimeWatchlistSort
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.media.WatchStatus
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.MoreVert
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.anime.AnimeWatchlistScreenState
import com.bacabareng.presentation.components.AppBar

/**
 * Anime watchlist (F15). Every row is a series already in the local
 * database with a watch status — there is no catalog here, so no title
 * can be added from this screen; that comes with the anime detail screen.
 * Below the watchlist, the linked section lists the local series with no
 * status yet: tapping one opens its episodes, where a first status can be
 * given. The local status and the tracker links are shown as separate
 * lines: changing the local status never writes to a tracker.
 */
@Composable
fun AnimeWatchlistScreen(
    state: AnimeWatchlistScreenState.Success,
    onSetFilter: (WatchStatus?) -> Unit,
    onSetSort: (AnimeWatchlistSort) -> Unit,
    onSetStatus: (AnimeSeries, WatchStatus) -> Unit,
    onClickSeries: (AnimeSeries) -> Unit,
    navigateUp: () -> Unit,
) {
    val lazyListState = rememberLazyListState()
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.anime_watchlist),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.anime_watchlist_empty,
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            contentPadding = paddingValues +
                topSmallPaddingValues +
                PaddingValues(horizontal = MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            item(key = "filter-chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    item(key = "filter-all") {
                        FilterChip(
                            selected = state.filter == null,
                            onClick = { onSetFilter(null) },
                            label = { Text(text = stringResource(MR.strings.anime_watchlist_filter_all)) },
                        )
                    }
                    items(
                        items = watchlistStatuses,
                        key = { status -> status.name },
                    ) { status ->
                        FilterChip(
                            selected = state.filter == status,
                            onClick = { onSetFilter(status) },
                            label = { Text(text = stringResource(watchStatusStringRes(status))) },
                        )
                    }
                }
            }
            item(key = "sort-chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    items(
                        items = AnimeWatchlistSort.entries,
                        key = { sort -> sort.name },
                    ) { sort ->
                        FilterChip(
                            selected = state.sort == sort,
                            onClick = { onSetSort(sort) },
                            label = { Text(text = stringResource(watchlistSortStringRes(sort))) },
                        )
                    }
                }
            }
            items(
                items = state.entries,
                key = { entry -> entry.series.id },
                contentType = { "anime_watchlist_entry" },
            ) { entry ->
                AnimeWatchlistRow(
                    entry = entry,
                    onClick = { onClickSeries(entry.series) },
                    onSetStatus = { status -> onSetStatus(entry.series, status) },
                )
            }
            if (state.linked.isNotEmpty()) {
                item(key = "linked-header") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                        modifier = Modifier.padding(top = MaterialTheme.padding.medium),
                    ) {
                        Text(
                            text = stringResource(MR.strings.anime_watchlist_linked_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(MR.strings.anime_watchlist_linked_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(
                    items = state.linked,
                    key = { entry -> "linked-${entry.series.id}" },
                    contentType = { "anime_linked_entry" },
                ) { entry ->
                    AnimeWatchlistRow(
                        entry = entry,
                        onClick = { onClickSeries(entry.series) },
                        onSetStatus = { status -> onSetStatus(entry.series, status) },
                    )
                }
            }
        }
    }
}

/** The statuses a watchlist row can have: NONE never appears, the query excludes it. */
private val watchlistStatuses = listOf(
    WatchStatus.PLAN_TO_WATCH,
    WatchStatus.WATCHING,
    WatchStatus.ON_HOLD,
    WatchStatus.COMPLETED,
    WatchStatus.DROPPED,
)

private fun watchlistSortStringRes(sort: AnimeWatchlistSort) = when (sort) {
    AnimeWatchlistSort.TITLE -> MR.strings.anime_watchlist_sort_title
    AnimeWatchlistSort.RECENTLY_UPDATED -> MR.strings.anime_watchlist_sort_recent
}

@Composable
private fun AnimeWatchlistRow(
    entry: AnimeWatchlistEntry,
    onClick: () -> Unit,
    onSetStatus: (WatchStatus) -> Unit,
) {
    var showStatusMenu by remember { mutableStateOf(false) }
    val series = entry.series
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(
                horizontal = MaterialTheme.padding.small,
                vertical = MaterialTheme.padding.small,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            Text(
                text = series.remoteTitle,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(watchStatusStringRes(series.status)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entry.tracks.forEach { track ->
                Text(
                    text = stringResource(MR.strings.anime_watchlist_tracker, track.title),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = { showStatusMenu = true }) {
            Icon(
                imageVector = MaterialSymbols.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.anime_watch_status),
            )
        }
        DropdownMenu(
            expanded = showStatusMenu,
            onDismissRequest = { showStatusMenu = false },
        ) {
            WatchStatus.entries.forEach { status ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(watchStatusChoiceStringRes(status))) },
                    onClick = {
                        showStatusMenu = false
                        onSetStatus(status)
                    },
                )
            }
        }
    }
}
