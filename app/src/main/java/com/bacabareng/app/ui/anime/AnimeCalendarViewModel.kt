package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.anime.interactor.AnimeCalendar
import bacabareng.domain.anime.interactor.GetAnimeCalendar
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/**
 * Anime airing calendar (F13, local-only slice). The window is seven
 * days, [today, today + 6], in the device zone — the same inclusive
 * date range [GetAnimeCalendar] pins, so an episode airing exactly at
 * midnight never lands in two windows. There is no live feed: the
 * calendar is re-read from the repository whenever the window moves,
 * and days with no airings are omitted by the interactor itself.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class AnimeCalendarViewModel(
    private val getAnimeCalendar: GetAnimeCalendar,
) : ViewModel() {

    private val zone = TimeZone.currentSystemDefault()

    private val weekStart = MutableStateFlow(today())
    private val loaded = MutableStateFlow<AnimeCalendar?>(null)

    val state: StateFlow<AnimeCalendarScreenState> = combine(
        loaded,
        weekStart,
    ) { loaded, weekStart ->
        if (loaded == null) {
            AnimeCalendarScreenState.Loading
        } else {
            AnimeCalendarScreenState.Success(
                calendar = loaded,
                weekStart = weekStart,
            )
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), AnimeCalendarScreenState.Loading)

    init {
        refresh()
    }

    fun nextWeek() {
        weekStart.value = weekStart.value.plus(WEEK_DAYS, DateTimeUnit.DAY)
        refresh()
    }

    fun prevWeek() {
        weekStart.value = weekStart.value.plus(-WEEK_DAYS, DateTimeUnit.DAY)
        refresh()
    }

    fun goToCurrentWeek() {
        weekStart.value = today()
        refresh()
    }

    private fun today(): LocalDate = Clock.System.todayIn(zone)

    private fun refresh() {
        viewModelScope.launch {
            val start = weekStart.value
            loaded.value = getAnimeCalendar.await(
                from = start,
                to = start.plus(WEEK_DAYS - 1, DateTimeUnit.DAY),
                zone = zone,
            )
        }
    }

    private companion object {
        const val WEEK_DAYS = 7
    }
}

sealed interface AnimeCalendarScreenState {

    @Immutable
    data object Loading : AnimeCalendarScreenState

    @Immutable
    data class Success(
        val calendar: AnimeCalendar,
        val weekStart: LocalDate,
    ) : AnimeCalendarScreenState {

        /** Last day of the window, inclusive: [weekStart] + 6 days. */
        val weekEnd: LocalDate
            get() = weekStart.plus(6, DateTimeUnit.DAY)

        val isEmpty: Boolean
            get() = calendar.days.isEmpty() && calendar.undated.isEmpty()
    }
}
