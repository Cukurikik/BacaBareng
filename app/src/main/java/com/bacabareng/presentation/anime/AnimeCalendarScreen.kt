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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.style.TextAlign
import bacabareng.app.di.appGraph
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.ui.UiPreferences
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.rounded.KeyboardArrowLeft
import bacabareng.icons.materialsymbols.rounded.KeyboardArrowRight
import bacabareng.presentation.components.relativeDateText
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.components.material.topSmallPaddingValues
import bacabareng.presentation.core.util.plus
import com.bacabareng.app.ui.anime.AnimeCalendarScreenState
import com.bacabareng.app.util.lang.toTimestampString
import com.bacabareng.presentation.components.AppBar
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Anime airing calendar (F13, local-only slice). Only days with an
 * airing are listed, each with its episodes in air order; the undated
 * episodes sit in a "TBA" bucket at the end — the air date is unknown,
 * never a guessed date, and never rendered as 1970. Air times are shown
 * in the device zone. The week header shows the absolute date range in
 * the user's date format; day headers use the app's relative date text.
 * The text parameters carry Indonesian defaults: the string resources
 * for this screen belong to the navigation wiring (Agent 02-C), which
 * passes them in from the wrapper once they exist.
 */
@Composable
fun AnimeCalendarScreen(
    state: AnimeCalendarScreenState.Success,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onGoToCurrentWeek: () -> Unit,
    onOpenSeries: (Long) -> Unit,
    navigateUp: () -> Unit,
    title: String = "Kalender anime",
    previousWeekLabel: String = "Minggu sebelumnya",
    nextWeekLabel: String = "Minggu berikutnya",
    currentWeekLabel: String = "Minggu ini",
    undatedTitle: String = "TBA",
    emptyText: String = "Tidak ada episode yang tayang minggu ini.",
) {
    val context = LocalContext.current
    val locale = LocalLocale.current
    val preferences = remember { context.appGraph.uiPreferences }
    val dateFormat = remember {
        UiPreferences.dateFormat(preferences.dateFormat.get(), locale.platformLocale)
    }
    val timeFormatter = remember(locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale.platformLocale)
    }

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = title,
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
            item(key = "week-header") {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onPreviousWeek) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.KeyboardArrowLeft,
                                contentDescription = previousWeekLabel,
                            )
                        }
                        Text(
                            text = "${dateFormat.format(state.weekStart.toJavaLocalDate())} – " +
                                dateFormat.format(state.weekEnd.toJavaLocalDate()),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onNextWeek) {
                            Icon(
                                imageVector = MaterialSymbols.Rounded.KeyboardArrowRight,
                                contentDescription = nextWeekLabel,
                            )
                        }
                    }
                    TextButton(onClick = onGoToCurrentWeek) {
                        Text(text = currentWeekLabel)
                    }
                }
            }
            if (state.isEmpty) {
                item(key = "empty") {
                    Text(
                        text = emptyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            state.calendar.days.forEach { day ->
                item(key = "day-${day.date}") {
                    Text(
                        text = relativeDateText(day.date),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = MaterialTheme.padding.small),
                    )
                }
                items(
                    items = day.episodes,
                    key = { upcoming -> upcoming.episode.id },
                    contentType = { "anime_calendar_episode" },
                ) { upcoming ->
                    AnimeCalendarEpisodeRow(
                        upcoming = upcoming,
                        airTime = upcoming.episode.airDate?.toTimestampString(timeFormatter),
                        onOpenSeries = onOpenSeries,
                    )
                }
            }
            if (state.calendar.undated.isNotEmpty()) {
                item(key = "undated-header") {
                    Text(
                        text = undatedTitle,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = MaterialTheme.padding.small),
                    )
                }
                items(
                    items = state.calendar.undated,
                    key = { upcoming -> "undated-${upcoming.episode.id}" },
                    contentType = { "anime_calendar_episode" },
                ) { upcoming ->
                    AnimeCalendarEpisodeRow(
                        upcoming = upcoming,
                        airTime = null,
                        onOpenSeries = onOpenSeries,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimeCalendarEpisodeRow(
    upcoming: UpcomingAnimeEpisode,
    airTime: String?,
    onOpenSeries: (Long) -> Unit,
) {
    val episode = upcoming.episode
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenSeries(episode.seriesId) }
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
                text = upcoming.seriesTitle,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = if (airTime != null) {
                    "Episode ${episode.numberText} • $airTime"
                } else {
                    "Episode ${episode.numberText}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
