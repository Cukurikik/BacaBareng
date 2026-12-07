package com.bacabareng.presentation.anime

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.media.WatchStatus
import bacabareng.i18n.MR
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.Autorenew
import bacabareng.icons.materialsymbols.rounded.Check
import bacabareng.icons.materialsymbols.rounded.RemoveDone
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.EmptyScreen
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.anime.AnimeEpisodeFilter
import com.bacabareng.app.ui.anime.AnimeEpisodesScreenState
import com.bacabareng.app.ui.anime.AnimeProgressDisplay
import com.bacabareng.presentation.components.AppBar

/**
 * Episode list of one anime series (F14). The header shows the local
 * watch status and the progress: regular episodes watched over the
 * provider total with a percent when that total is known, local counts
 * only when it is not — a percent from an unknown total would be invented.
 * Specials are listed apart and never move the progress.
 */
@Composable
fun AnimeEpisodesScreen(
    state: AnimeEpisodesScreenState.Success,
    onSetFilter: (AnimeEpisodeFilter) -> Unit,
    onMarkWatched: (AnimeEpisode, Boolean) -> Unit,
    onRewatch: (AnimeEpisode) -> Unit,
    onSetStatus: (WatchStatus) -> Unit,
    navigateUp: () -> Unit,
) {
    val series = state.list.series
    val progress = state.progress
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = series.remoteTitle,
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.anime_episodes_empty,
                modifier = Modifier.padding(paddingValues),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = paddingValues +
                topSmallPaddingValues +
                PaddingValues(horizontal = MaterialTheme.padding.medium),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            item(key = "progress") {
                Column(
                    verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    Text(
                        text = stringResource(watchStatusStringRes(series.status)),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = when (val display = state.progressDisplay) {
                            is AnimeProgressDisplay.Percent -> stringResource(
                                MR.strings.anime_episodes_progress,
                                display.watched,
                                display.remoteTotal,
                                display.percent,
                            )
                            is AnimeProgressDisplay.Counts -> stringResource(
                                MR.strings.anime_episodes_progress_count,
                                display.watched,
                                display.regularTotal,
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (progress.specialTotal > 0) {
                        Text(
                            text = stringResource(
                                MR.strings.anime_episodes_specials,
                                progress.watchedSpecials,
                                progress.specialTotal,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = "status-chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    items(
                        items = WatchStatus.entries,
                        key = { status -> status.name },
                    ) { status ->
                        FilterChip(
                            selected = series.status == status,
                            onClick = { onSetStatus(status) },
                            label = { Text(text = stringResource(watchStatusChoiceStringRes(status))) },
                        )
                    }
                }
            }
            item(key = "filter-chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
                ) {
                    items(
                        items = AnimeEpisodeFilter.entries,
                        key = { filter -> filter.name },
                    ) { filter ->
                        FilterChip(
                            selected = state.filter == filter,
                            onClick = { onSetFilter(filter) },
                            label = { Text(text = stringResource(episodeFilterStringRes(filter))) },
                        )
                    }
                }
            }
            state.visibleSeasons.forEach { seasonEpisodes ->
                val season = seasonEpisodes.season
                if (!season.isImplicit || season.remoteTitle != null) {
                    item(key = "season-${season.id}") {
                        Text(
                            text = season.remoteTitle
                                ?: season.seasonNumber?.let { number ->
                                    stringResource(MR.strings.anime_episodes_season_number, number)
                                }
                                ?: season.kind,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = MaterialTheme.padding.small),
                        )
                    }
                }
                items(
                    items = seasonEpisodes.regular + seasonEpisodes.specials,
                    key = { episode -> episode.id },
                    contentType = { "anime_episode" },
                ) { episode ->
                    AnimeEpisodeListItem(
                        episode = episode,
                        onMarkWatched = { onMarkWatched(episode, !episode.watched) },
                        onRewatch = { onRewatch(episode) },
                    )
                }
            }
        }
    }
}

/**
 * Shown when the series was removed while the episode screen was open:
 * the screen says the title was not found instead of leaving silently,
 * and the user goes back from here.
 */
@Composable
fun AnimeEpisodesNotFoundScreen(
    navigateUp: () -> Unit,
) {
    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.anime_episodes),
                navigateUp = navigateUp,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        EmptyScreen(
            stringRes = MR.strings.anime_episodes_not_found,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

private fun episodeFilterStringRes(filter: AnimeEpisodeFilter) = when (filter) {
    AnimeEpisodeFilter.ALL -> MR.strings.anime_episodes_filter_all
    AnimeEpisodeFilter.UNWATCHED -> MR.strings.anime_episodes_filter_unwatched
    AnimeEpisodeFilter.WATCHED -> MR.strings.anime_episodes_filter_watched
    AnimeEpisodeFilter.SPECIALS -> MR.strings.anime_episodes_filter_specials
}

@Composable
private fun AnimeEpisodeListItem(
    episode: AnimeEpisode,
    onMarkWatched: () -> Unit,
    onRewatch: () -> Unit,
) {
    val subtitle = buildList {
        if (!episode.countsTowardProgress) {
            add(stringResource(MR.strings.anime_episode_special_badge))
        }
        if (episode.rewatchCount > 0) {
            add(stringResource(MR.strings.anime_episode_rewatch_times, episode.rewatchCount))
        }
    }.joinToString(" • ")
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.extraSmall),
        ) {
            Text(
                text = if (episode.remoteTitle.isNullOrBlank()) {
                    episode.numberText
                } else {
                    "${episode.numberText} • ${episode.remoteTitle}"
                },
                style = MaterialTheme.typography.bodyLarge,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onRewatch) {
            Icon(
                imageVector = MaterialSymbols.Rounded.Autorenew,
                contentDescription = stringResource(MR.strings.anime_episode_rewatch),
            )
        }
        IconButton(onClick = onMarkWatched) {
            Icon(
                imageVector = if (episode.watched) {
                    MaterialSymbols.Rounded.RemoveDone
                } else {
                    MaterialSymbols.Rounded.Check
                },
                contentDescription = stringResource(
                    if (episode.watched) {
                        MR.strings.anime_episode_mark_unwatched
                    } else {
                        MR.strings.anime_episode_mark_watched
                    },
                ),
            )
        }
    }
}
