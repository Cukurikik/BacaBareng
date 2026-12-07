package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.anime.interactor.GetAnimeEpisodeList
import bacabareng.domain.anime.interactor.GetAnimeWatchProgress
import bacabareng.domain.anime.interactor.MarkAnimeEpisodeRewatched
import bacabareng.domain.anime.interactor.MarkAnimeEpisodeWatched
import bacabareng.domain.anime.interactor.RewatchResult
import bacabareng.domain.anime.interactor.SetAnimeWatchStatus
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeEpisodeList
import bacabareng.domain.anime.model.AnimeSeasonEpisodes
import bacabareng.domain.anime.model.AnimeWatchProgress
import bacabareng.domain.media.WatchStatus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Episode list of one anime series (F14). There is no live episode feed:
 * the list and the progress are re-read from the repository when the
 * screen opens and after every action, the same evaluation-on-read shape
 * as the smart-collection contents screen. Specials are shown apart from
 * regular episodes and never move the progress.
 */
@AssistedInject
class AnimeEpisodesViewModel(
    @Assisted private val seriesId: Long,
    private val getAnimeEpisodeList: GetAnimeEpisodeList,
    private val getAnimeWatchProgress: GetAnimeWatchProgress,
    private val markAnimeEpisodeWatched: MarkAnimeEpisodeWatched,
    private val markAnimeEpisodeRewatched: MarkAnimeEpisodeRewatched,
    private val setAnimeWatchStatus: SetAnimeWatchStatus,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(seriesId: Long): AnimeEpisodesViewModel
    }

    private val _events: Channel<AnimeEpisodesEvent> = Channel()
    val events = _events.receiveAsFlow()

    private val loaded = MutableStateFlow<Loaded?>(null)
    private val filter = MutableStateFlow(AnimeEpisodeFilter.ALL)

    val state: StateFlow<AnimeEpisodesScreenState> = combine(
        loaded,
        filter,
    ) { loaded, filter ->
        val list = loaded?.list
        val progress = loaded?.progress
        when {
            loaded == null -> AnimeEpisodesScreenState.Loading
            list == null || progress == null -> AnimeEpisodesScreenState.NotFound
            else -> AnimeEpisodesScreenState.Success(
                list = list,
                progress = progress,
                filter = filter,
            )
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), AnimeEpisodesScreenState.Loading)

    init {
        refresh()
    }

    fun setFilter(filter: AnimeEpisodeFilter) {
        this.filter.value = filter
    }

    fun markWatched(episodeId: Long, watched: Boolean) {
        viewModelScope.launch {
            markAnimeEpisodeWatched.await(episodeId, watched)
            refresh()
        }
    }

    fun rewatch(episodeId: Long) {
        viewModelScope.launch {
            when (markAnimeEpisodeRewatched.await(episodeId)) {
                is RewatchResult.Rewatched -> refresh()
                RewatchResult.NotWatched -> _events.send(AnimeEpisodesEvent.RewatchNotWatched)
            }
        }
    }

    fun setStatus(status: WatchStatus) {
        viewModelScope.launch {
            val effective = setAnimeWatchStatus.await(seriesId, status)
            if (status == WatchStatus.COMPLETED && effective != WatchStatus.COMPLETED) {
                _events.send(AnimeEpisodesEvent.StatusChangeRefused)
            }
            refresh()
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            loaded.value = try {
                Loaded(
                    list = getAnimeEpisodeList.await(seriesId),
                    progress = getAnimeWatchProgress.await(seriesId),
                )
            } catch (_: NoSuchElementException) {
                // The series was removed while this screen was open.
                Loaded(list = null, progress = null)
            }
        }
    }

    private data class Loaded(
        val list: AnimeEpisodeList?,
        val progress: AnimeWatchProgress?,
    )
}

sealed interface AnimeEpisodesEvent {
    /** A rewatch was asked for an episode that was never watched: nothing was written. */
    data object RewatchNotWatched : AnimeEpisodesEvent

    /** COMPLETED was asked for but the completion rule refused it; the status is unchanged. */
    data object StatusChangeRefused : AnimeEpisodesEvent
}

/** Episode list filter. SPECIALS shows specials only; the other filters apply to every episode. */
enum class AnimeEpisodeFilter {
    ALL,
    UNWATCHED,
    WATCHED,
    SPECIALS,
}

/**
 * How the progress header renders [AnimeWatchProgress]: a percent against
 * the provider total when that total is known, local counts only when it
 * is not. Specials never appear here — [AnimeWatchProgress] already
 * excludes them from both the counts and the fraction — so a watched
 * special cannot move the number this returns.
 */
sealed interface AnimeProgressDisplay {
    data class Percent(val watched: Int, val remoteTotal: Int, val percent: Int) : AnimeProgressDisplay
    data class Counts(val watched: Int, val regularTotal: Int) : AnimeProgressDisplay
}

fun progressDisplay(progress: AnimeWatchProgress): AnimeProgressDisplay {
    val fraction = progress.fractionWatched
    val remoteTotal = progress.remoteTotal
    return if (fraction != null && remoteTotal != null) {
        AnimeProgressDisplay.Percent(progress.watchedRegular, remoteTotal, (fraction * 100).toInt())
    } else {
        AnimeProgressDisplay.Counts(progress.watchedRegular, progress.regularTotal)
    }
}

/**
 * Applies [filter] to one season's episodes. Seasons left with no visible
 * episode are dropped, so a filter never shows an empty season header.
 */
fun filterSeasonEpisodes(
    seasons: List<AnimeSeasonEpisodes>,
    filter: AnimeEpisodeFilter,
): List<AnimeSeasonEpisodes> {
    return seasons.mapNotNull { seasonEpisodes ->
        val regular = when (filter) {
            AnimeEpisodeFilter.ALL -> seasonEpisodes.regular
            AnimeEpisodeFilter.UNWATCHED -> seasonEpisodes.regular.filterNot(AnimeEpisode::watched)
            AnimeEpisodeFilter.WATCHED -> seasonEpisodes.regular.filter(AnimeEpisode::watched)
            AnimeEpisodeFilter.SPECIALS -> emptyList()
        }
        val specials = when (filter) {
            AnimeEpisodeFilter.ALL -> seasonEpisodes.specials
            AnimeEpisodeFilter.UNWATCHED -> seasonEpisodes.specials.filterNot(AnimeEpisode::watched)
            AnimeEpisodeFilter.WATCHED -> seasonEpisodes.specials.filter(AnimeEpisode::watched)
            AnimeEpisodeFilter.SPECIALS -> seasonEpisodes.specials
        }
        if (regular.isEmpty() && specials.isEmpty()) {
            null
        } else {
            AnimeSeasonEpisodes(seasonEpisodes.season, regular, specials)
        }
    }
}

sealed interface AnimeEpisodesScreenState {

    @Immutable
    data object Loading : AnimeEpisodesScreenState

    @Immutable
    data object NotFound : AnimeEpisodesScreenState

    @Immutable
    data class Success(
        val list: AnimeEpisodeList,
        val progress: AnimeWatchProgress,
        val filter: AnimeEpisodeFilter = AnimeEpisodeFilter.ALL,
    ) : AnimeEpisodesScreenState {

        /** Seasons with the current filter applied; empty seasons are dropped. */
        val visibleSeasons: List<AnimeSeasonEpisodes>
            get() = filterSeasonEpisodes(list.seasons, filter)

        /** Percent against the provider total, or local counts when the total is unknown. */
        val progressDisplay: AnimeProgressDisplay
            get() = progressDisplay(progress)

        val isEmpty: Boolean
            get() = list.seasons.all { it.regular.isEmpty() && it.specials.isEmpty() }
    }
}
