package com.bacabareng.app.ui.anime

import bacabareng.domain.anime.interactor.AnimeWatchlistSort
import bacabareng.domain.anime.interactor.GetAnimeWatchlist
import bacabareng.domain.anime.interactor.SetAnimeWatchStatus
import bacabareng.domain.media.WatchStatus
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Instant

/**
 * Pins the F15 watchlist screen state against an in-memory fake
 * repository: loading, filter and sort transitions, status changes with
 * reload, the refused-COMPLETED event, removal from the list on NONE,
 * the linked section for series without a status, and the rule that a
 * local status change never writes to a tracker.
 */
class AnimeWatchlistViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(repository: FakeAnimeRepository): AnimeWatchlistViewModel {
        return AnimeWatchlistViewModel(
            getAnimeWatchlist = GetAnimeWatchlist(repository),
            setAnimeWatchStatus = SetAnimeWatchStatus(repository),
        )
    }

    private fun setup(): FakeAnimeRepository {
        return FakeAnimeRepository().also {
            it.series[1] = animeSeries(
                1,
                "Watching One",
                status = WatchStatus.WATCHING,
                remoteEpisodeCount = 2,
                updatedAt = Instant.parse("2026-12-01T10:00:00Z"),
            )
            it.series[2] = animeSeries(
                2,
                "Planned One",
                status = WatchStatus.PLAN_TO_WATCH,
                updatedAt = Instant.parse("2026-12-07T10:00:00Z"),
            )
            it.series[3] = animeSeries(3, "No Status")
            it.tracks[9] = animeTrack(9, 1, "MyAnimeList", status = 1)
            it.seasons[10] = animeSeason(10, 1)
            it.episodes[1] = animeEpisode(1, watched = true, watchedAt = Instant.parse("2026-12-07T10:00:00Z"))
            it.episodes[2] = animeEpisode(2)
        }
    }

    private suspend fun TestScope.success(viewModel: AnimeWatchlistViewModel): AnimeWatchlistScreenState.Success {
        advanceUntilIdle()
        return viewModel.state.value as AnimeWatchlistScreenState.Success
    }

    @Test
    fun `loads the watchlist with tracker links kept separate from the local status`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        // Default sort is title A–Z: "Planned One" before "Watching One".
        state.entries.map { it.series.id } shouldContainExactly listOf(2, 1)
        val watching = state.entries.single { it.series.id == 1L }
        watching.series.status shouldBe WatchStatus.WATCHING
        watching.tracks.map { it.title } shouldContainExactly listOf("MyAnimeList")
        watching.tracks.single().status shouldBe 1
    }

    @Test
    fun `filter shows only the requested status`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setFilter(WatchStatus.WATCHING)

        val state = success(viewModel)
        state.entries.map { it.series.id } shouldContainExactly listOf(1)
        state.filter shouldBe WatchStatus.WATCHING
    }

    @Test
    fun `sort by recently updated puts the newest first`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setSort(AnimeWatchlistSort.RECENTLY_UPDATED)

        val state = success(viewModel)
        state.entries.map { it.series.id } shouldContainExactly listOf(2, 1)
        state.sort shouldBe AnimeWatchlistSort.RECENTLY_UPDATED
    }

    @Test
    fun `COMPLETED refused while incomplete emits the event and keeps the entry`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)
        val event = async { viewModel.events.first() }

        viewModel.setStatus(1, WatchStatus.COMPLETED)
        advanceUntilIdle()

        event.await() shouldBe AnimeWatchlistEvent.StatusChangeRefused
        val state = viewModel.state.value as AnimeWatchlistScreenState.Success
        state.entries.single { it.series.id == 1L }.series.status shouldBe WatchStatus.WATCHING
    }

    @Test
    fun `COMPLETED accepted once every regular episode is watched`() = runTest(testDispatcher) {
        val repository = setup()
        repository.episodes[2] = animeEpisode(2, watched = true)
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setStatus(1, WatchStatus.COMPLETED)

        val state = success(viewModel)
        state.entries.single { it.series.id == 1L }.series.status shouldBe WatchStatus.COMPLETED
    }

    @Test
    fun `setting NONE removes the series from the watchlist`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setStatus(2, WatchStatus.NONE)

        val state = success(viewModel)
        state.entries.map { it.series.id } shouldContainExactly listOf(1)
    }

    @Test
    fun `linked section lists the series without a status, not the watchlist`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.entries.map { it.series.id } shouldContainExactly listOf(2, 1)
        state.linked.map { it.series.id } shouldContainExactly listOf(3)
        state.isEmpty shouldBe false
    }

    @Test
    fun `giving a linked series a status moves it from the linked section to the watchlist`() =
        runTest(testDispatcher) {
            val repository = setup()
            val viewModel = viewModel(repository)
            backgroundScope.launch { viewModel.state.collect {} }
            success(viewModel)

            viewModel.setStatus(3, WatchStatus.PLAN_TO_WATCH)

            val state = success(viewModel)
            state.linked.shouldBeEmpty()
            state.entries.map { it.series.id } shouldContainExactly listOf(3, 2, 1)
        }

    @Test
    fun `a status filter hides the linked section`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setFilter(WatchStatus.WATCHING)

        val state = success(viewModel)
        state.entries.map { it.series.id } shouldContainExactly listOf(1)
        state.linked.shouldBeEmpty()
    }

    @Test
    fun `a restored series with a status lands on the watchlist, one without stays linked`() =
        runTest(testDispatcher) {
            val repository = FakeAnimeRepository()
            repository.series[1] = animeSeries(1, "Restored With Status")
            repository.series[2] = animeSeries(2, "Restored Without Status")
            // Restore order (SeriesRestorers): insert, then user state.
            SetAnimeWatchStatus(repository).await(1, WatchStatus.WATCHING)
            val viewModel = viewModel(repository)
            backgroundScope.launch { viewModel.state.collect {} }

            val state = success(viewModel)

            state.entries.map { it.series.id } shouldContainExactly listOf(1)
            state.linked.map { it.series.id } shouldContainExactly listOf(2)
        }

    @Test
    fun `changing the local status never writes to a tracker`() = runTest(testDispatcher) {
        val repository = setup()
        repository.episodes[2] = animeEpisode(2, watched = true)
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setStatus(1, WatchStatus.COMPLETED)
        advanceUntilIdle()

        repository.upsertedTracks.shouldBeEmpty()
        repository.tracks.getValue(9).status shouldBe 1
    }
}
