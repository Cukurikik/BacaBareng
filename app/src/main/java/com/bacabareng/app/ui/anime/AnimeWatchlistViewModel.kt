package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.anime.interactor.AnimeWatchlistEntry
import bacabareng.domain.anime.interactor.AnimeWatchlistSort
import bacabareng.domain.anime.interactor.GetAnimeWatchlist
import bacabareng.domain.anime.interactor.SetAnimeWatchStatus
import bacabareng.domain.media.WatchStatus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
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
 * Anime watchlist (F15). The list is re-read from the repository when the
 * screen opens, after a status change, and whenever the filter or sort
 * changes — evaluation-on-read, the same shape as the episode screen.
 * Each row keeps its tracker links apart from the local status: changing
 * the local status never writes to a tracker, and a refused COMPLETED is
 * reported instead of shown as done. Below the watchlist, the linked
 * section lists the local series with no status yet: tapping one opens
 * its episodes, where a first status can be given, and it leaves the
 * section the moment that status is set. The linked section is only
 * loaded when no status filter is active — a filter names one status,
 * and a series without a status matches none of them.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class AnimeWatchlistViewModel(
    private val getAnimeWatchlist: GetAnimeWatchlist,
    private val setAnimeWatchStatus: SetAnimeWatchStatus,
) : ViewModel() {

    private val _events: Channel<AnimeWatchlistEvent> = Channel()
    val events = _events.receiveAsFlow()

    private val loaded = MutableStateFlow<Loaded?>(null)
    private val filter = MutableStateFlow<WatchStatus?>(null)
    private val sort = MutableStateFlow(AnimeWatchlistSort.TITLE)

    val state: StateFlow<AnimeWatchlistScreenState> = combine(
        loaded,
        filter,
        sort,
    ) { loaded, filter, sort ->
        if (loaded == null) {
            AnimeWatchlistScreenState.Loading
        } else {
            AnimeWatchlistScreenState.Success(
                entries = loaded.entries,
                linked = loaded.linked,
                filter = filter,
                sort = sort,
            )
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), AnimeWatchlistScreenState.Loading)

    init {
        refresh()
    }

    fun setFilter(status: WatchStatus?) {
        filter.value = status
        refresh()
    }

    fun setSort(sort: AnimeWatchlistSort) {
        this.sort.value = sort
        refresh()
    }

    fun setStatus(seriesId: Long, status: WatchStatus) {
        viewModelScope.launch {
            val effective = setAnimeWatchStatus.await(seriesId, status)
            if (status == WatchStatus.COMPLETED && effective != WatchStatus.COMPLETED) {
                _events.send(AnimeWatchlistEvent.StatusChangeRefused)
            }
            refresh()
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            loaded.value = Loaded(
                entries = getAnimeWatchlist.await(status = filter.value, sort = sort.value),
                linked = if (filter.value == null) {
                    getAnimeWatchlist.awaitLinked(sort = sort.value)
                } else {
                    emptyList()
                },
            )
        }
    }

    private data class Loaded(
        val entries: List<AnimeWatchlistEntry>,
        val linked: List<AnimeWatchlistEntry>,
    )
}

sealed interface AnimeWatchlistEvent {
    /** COMPLETED was asked for but the completion rule refused it; the status is unchanged. */
    data object StatusChangeRefused : AnimeWatchlistEvent
}

sealed interface AnimeWatchlistScreenState {

    @Immutable
    data object Loading : AnimeWatchlistScreenState

    @Immutable
    data class Success(
        val entries: List<AnimeWatchlistEntry>,
        val linked: List<AnimeWatchlistEntry> = emptyList(),
        val filter: WatchStatus? = null,
        val sort: AnimeWatchlistSort = AnimeWatchlistSort.TITLE,
    ) : AnimeWatchlistScreenState {

        val isEmpty: Boolean
            get() = entries.isEmpty() && linked.isEmpty()
    }
}
