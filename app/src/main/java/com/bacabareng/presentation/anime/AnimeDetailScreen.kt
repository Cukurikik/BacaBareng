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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.i18n.MR
import bacabareng.presentation.components.AppBar
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.anime.AnimeDetailScreenState
import com.bacabareng.app.ui.anime.AnimeProgressDisplay
import com.bacabareng.app.ui.anime.LinkCandidate
import com.bacabareng.app.ui.anime.LinkDialogState
import com.bacabareng.app.ui.anime.LinkedMangaTitle

/**
 * Detail of one anime series (F11, local-only slice). Episodes are
 * read-only here: marking an episode watched stays on the episode
 * screen, reached through "Lihat episode". The linked-manga section
 * lists the manga linked to this series; tapping one opens its manga
 * detail. "Tautkan manga" opens the link dialog, which lists
 * title-matched Anoboy/Jucelebrity manga for the user to pick and
 * confirm — picking alone never links anything.
 */
@Composable
fun AnimeDetailScreen(
    state: AnimeDetailScreenState.Success,
    linkDialogState: LinkDialogState,
    onOpenEpisodes: () -> Unit,
    onLinkManga: () -> Unit,
    onLinkDialogDismiss: () -> Unit,
    onSelectLinkCandidate: (LinkCandidate) -> Unit,
    onConfirmLink: () -> Unit,
    onClickLinkedManga: (LinkedMangaTitle) -> Unit,
    navigateUp: () -> Unit,
) {
    val series = state.detail.episodes.series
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
            item(key = "actions") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
                ) {
                    Button(onClick = onOpenEpisodes) {
                        Text(text = stringResource(MR.strings.anime_detail_view_episodes))
                    }
                    OutlinedButton(onClick = onLinkManga) {
                        Text(text = stringResource(MR.strings.anime_detail_link_manga))
                    }
                }
            }
            item(key = "linked-manga-header") {
                Text(
                    text = stringResource(MR.strings.anime_detail_linked_manga),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = MaterialTheme.padding.small),
                )
            }
            if (state.linkedMangaTitles.isEmpty()) {
                item(key = "linked-manga-empty") {
                    Text(
                        text = stringResource(MR.strings.anime_detail_linked_manga_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(
                    items = state.linkedMangaTitles,
                    key = { linked -> linked.id },
                    contentType = { "anime_detail_linked_manga" },
                ) { linked ->
                    Text(
                        text = linked.title,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onClickLinkedManga(linked) }
                            .padding(vertical = MaterialTheme.padding.extraSmall),
                    )
                }
            }
            if (state.isEmpty) {
                item(key = "episodes-empty") {
                    Text(
                        text = stringResource(MR.strings.anime_episodes_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                state.detail.episodes.seasons.forEach { seasonEpisodes ->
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
                        contentType = { "anime_detail_episode" },
                    ) { episode ->
                        AnimeDetailEpisodeRow(episode = episode)
                    }
                }
            }
        }
    }
    LinkMangaDialog(
        state = linkDialogState,
        onDismissRequest = onLinkDialogDismiss,
        onSelectCandidate = onSelectLinkCandidate,
        onConfirm = onConfirmLink,
    )
}

/** One episode line, read-only: no watch toggle here, that lives on the episode screen. */
@Composable
private fun AnimeDetailEpisodeRow(episode: AnimeEpisode) {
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
    }
}
