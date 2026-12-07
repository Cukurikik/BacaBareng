package com.bacabareng.app.ui.anime

import bacabareng.domain.anime.interactor.GetAnimeCalendar
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * Pins the F13 calendar screen state against an in-memory fake
 * repository: the default seven-day window, week navigation in both
 * directions, returning to the current week, days without airings
 * omitted, and the TBA bucket surviving every move. Air dates are
 * built relative to today in the device zone, so no date is hardcoded
 * and no undated episode is ever given a guessed date.
 */
class AnimeCalendarViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val zone = TimeZone.currentSystemDefault()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: FakeAnimeRepository): AnimeCalendarViewModel {
        return AnimeCalendarViewModel(
            getAnimeCalendar = GetAnimeCalendar(repository),
        )
    }

    private fun today(): LocalDate = Clock.System.todayIn(zone)

    private fun airDate(daysFromToday: Int): Instant {
        return today().plus(daysFromToday, DateTimeUnit.DAY).atStartOfDayIn(zone) + 14.hours
    }

    private fun setup(): FakeAnimeRepository {
        return FakeAnimeRepository().also {
            it.series[1] = animeSeries(1, "Dated Series")
            it.series[2] = animeSeries(2, "Undated Series")
            it.episodes[1] = animeEpisode(1, seriesId = 1).copy(airDate = airDate(1))
            it.episodes[2] = animeEpisode(2, seriesId = 1).copy(airDate = airDate(6))
            it.episodes[3] = animeEpisode(3, seriesId = 1).copy(airDate = airDate(7))
            it.episodes[4] = animeEpisode(4, seriesId = 2)
        }
    }

    private suspend fun TestScope.success(viewModel: AnimeCalendarViewModel): AnimeCalendarScreenState.Success {
        advanceUntilIdle()
        return viewModel.state.value as AnimeCalendarScreenState.Success
    }

    @Test
    fun `loads the current seven-day window starting today`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        val start = today()
        state.weekStart shouldBe start
        state.weekEnd shouldBe start.plus(6, DateTimeUnit.DAY)
        // Day 6 is the last day inside the window; day 7 is outside it.
        state.calendar.days.map { it.date } shouldContainExactly
            listOf(start.plus(1, DateTimeUnit.DAY), start.plus(6, DateTimeUnit.DAY))
        state.calendar.days[0].episodes.map { it.episode.id } shouldContainExactly listOf(1)
        state.calendar.days[1].episodes.map { it.episode.id } shouldContainExactly listOf(2)
        state.calendar.undated.map { it.episode.id } shouldContainExactly listOf(4)
    }

    @Test
    fun `next week moves the window seven days ahead`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.nextWeek()

        val state = success(viewModel)
        val start = today().plus(7, DateTimeUnit.DAY)
        state.weekStart shouldBe start
        state.calendar.days.map { it.date } shouldContainExactly listOf(start)
        state.calendar.days.single().episodes.map { it.episode.id } shouldContainExactly listOf(3)
        state.calendar.undated.map { it.episode.id } shouldContainExactly listOf(4)
    }

    @Test
    fun `previous week moves the window seven days back`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.prevWeek()

        val state = success(viewModel)
        state.weekStart shouldBe today().plus(-7, DateTimeUnit.DAY)
        state.calendar.days.shouldBeEmpty()
        state.calendar.undated.map { it.episode.id } shouldContainExactly listOf(4)
    }

    @Test
    fun `going back to the current week restores today's window`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.nextWeek()
        success(viewModel)
        viewModel.nextWeek()
        success(viewModel)
        viewModel.goToCurrentWeek()

        val state = success(viewModel)
        val start = today()
        state.weekStart shouldBe start
        state.calendar.days.map { it.date } shouldContainExactly
            listOf(start.plus(1, DateTimeUnit.DAY), start.plus(6, DateTimeUnit.DAY))
    }

    @Test
    fun `days without airings are omitted`() = runTest(testDispatcher) {
        val repository = FakeAnimeRepository()
        repository.series[1] = animeSeries(1, "Sparse Series")
        repository.episodes[1] = animeEpisode(1, seriesId = 1).copy(airDate = airDate(2))
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.calendar.days.map { it.date } shouldContainExactly
            listOf(today().plus(2, DateTimeUnit.DAY))
        state.calendar.undated.shouldBeEmpty()
    }

    @Test
    fun `the TBA bucket survives moving to another week`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.nextWeek()

        val state = success(viewModel)
        state.calendar.undated.map { it.episode.id } shouldContainExactly listOf(4)
        state.calendar.undated.single().episode.airDate shouldBe null
    }

    @Test
    fun `a week with no dated episodes still loads with an empty day list`() = runTest(testDispatcher) {
        val repository = FakeAnimeRepository()
        repository.series[2] = animeSeries(2, "Undated Series")
        repository.episodes[4] = animeEpisode(4, seriesId = 2)
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.calendar.days.shouldBeEmpty()
        state.calendar.undated.map { it.episode.id } shouldContainExactly listOf(4)
        state.isEmpty shouldBe false
    }
}
