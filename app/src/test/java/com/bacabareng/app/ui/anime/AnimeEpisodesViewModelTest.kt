package com.bacabareng.app.ui.anime

import bacabareng.domain.anime.interactor.GetAnimeEpisodeList
import bacabareng.domain.anime.interactor.GetAnimeWatchProgress
import bacabareng.domain.anime.interactor.MarkAnimeEpisodeRewatched
import bacabareng.domain.anime.interactor.MarkAnimeEpisodeWatched
import bacabareng.domain.anime.interactor.SetAnimeWatchStatus
import bacabareng.domain.media.WatchStatus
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
 * Pins the F14 episode screen state (F14 UI) against an in-memory fake
 * repository: loading, filter transitions, mark/rewatch actions with
 * reload, the honest NotWatched event, and the refused-COMPLETED event.
 * The progress display is pinned at this level too: a watched special
 * never moves the percent, and an unknown total shows counts only.
 */
class AnimeEpisodesViewModelTest {

    private val watchedAt = Instant.parse("2026-12-07T10:00:00Z")

    private val testDispatcher = StandardTestDispatcher()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(
        repository: FakeAnimeRepository,
        seriesId: Long = 1,
    ): AnimeEpisodesViewModel {
        return AnimeEpisodesViewModel(
            seriesId = seriesId,
            getAnimeEpisodeList = GetAnimeEpisodeList(repository),
            getAnimeWatchProgress = GetAnimeWatchProgress(repository),
            markAnimeEpisodeWatched = MarkAnimeEpisodeWatched(repository),
            markAnimeEpisodeRewatched = MarkAnimeEpisodeRewatched(repository),
            setAnimeWatchStatus = SetAnimeWatchStatus(repository),
        )
    }

    private fun setup(remoteEpisodeCount: Int? = 2): FakeAnimeRepository {
        return FakeAnimeRepository().also {
            it.series[1] = animeSeries(
                1,
                "Series One",
                status = WatchStatus.WATCHING,
                remoteEpisodeCount = remoteEpisodeCount,
            )
            it.seasons[10] = animeSeason(10, 1)
            it.episodes[1] = animeEpisode(1, watched = true, watchedAt = watchedAt)
            it.episodes[2] = animeEpisode(2)
            it.episodes[3] = animeEpisode(
                3,
                numberText = "OVA",
                numberSort = null,
                episodeKind = "special",
                watched = true,
                watchedAt = watchedAt,
            )
        }
    }

    private suspend fun TestScope.success(viewModel: AnimeEpisodesViewModel): AnimeEpisodesScreenState.Success {
        advanceUntilIdle()
        return viewModel.state.value as AnimeEpisodesScreenState.Success
    }

    @Test
    fun `loads episodes with a watched special kept out of the percent`() = runTest(testDispatcher) {
        val repository = setup(remoteEpisodeCount = 2)
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.list.series.remoteTitle shouldBe "Series One"
        state.progress.watchedRegular shouldBe 1
        state.progress.watchedSpecials shouldBe 1
        state.progressDisplay shouldBe AnimeProgressDisplay.Percent(watched = 1, remoteTotal = 2, percent = 50)
    }

    @Test
    fun `progress without a known total shows counts, not a percent`() = runTest(testDispatcher) {
        val repository = setup(remoteEpisodeCount = null)
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.progress.fractionWatched shouldBe null
        state.progressDisplay shouldBe AnimeProgressDisplay.Counts(watched = 1, regularTotal = 2)
    }

    @Test
    fun `SPECIALS filter shows only specials and UNWATCHED hides watched episodes`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setFilter(AnimeEpisodeFilter.SPECIALS)
        advanceUntilIdle()
        val specials = viewModel.state.value as AnimeEpisodesScreenState.Success
        specials.visibleSeasons.single().regular shouldBe emptyList()
        specials.visibleSeasons.single().specials.map { it.numberText } shouldContainExactly listOf("OVA")

        viewModel.setFilter(AnimeEpisodeFilter.UNWATCHED)
        advanceUntilIdle()
        val unwatched = viewModel.state.value as AnimeEpisodesScreenState.Success
        unwatched.visibleSeasons.single().regular.map { it.numberText } shouldContainExactly listOf("2")
        unwatched.visibleSeasons.single().specials shouldBe emptyList()
    }

    @Test
    fun `marking an episode watched reloads the list and the progress`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.markWatched(2, true)

        val state = success(viewModel)
        state.progress.watchedRegular shouldBe 2
        state.progressDisplay shouldBe AnimeProgressDisplay.Percent(watched = 2, remoteTotal = 2, percent = 100)
    }

    @Test
    fun `rewatch of a watched episode records one more rewatch`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.rewatch(1)

        val state = success(viewModel)
        state.list.seasons.single().regular.single { it.id == 1L }.rewatchCount shouldBe 1
    }

    @Test
    fun `rewatch of an unwatched episode emits NotWatched and writes nothing`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)
        val event = async { viewModel.events.first() }

        viewModel.rewatch(2)
        advanceUntilIdle()

        event.await() shouldBe AnimeEpisodesEvent.RewatchNotWatched
        repository.episodes.getValue(2).rewatchCount shouldBe 0
        repository.episodes.getValue(2).watchedAt shouldBe null
    }

    @Test
    fun `COMPLETED refused while incomplete emits the event and keeps the status`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)
        val event = async { viewModel.events.first() }

        viewModel.setStatus(WatchStatus.COMPLETED)
        advanceUntilIdle()

        event.await() shouldBe AnimeEpisodesEvent.StatusChangeRefused
        val state = viewModel.state.value as AnimeEpisodesScreenState.Success
        state.list.series.status shouldBe WatchStatus.WATCHING
    }

    @Test
    fun `COMPLETED accepted once every regular episode is watched`() = runTest(testDispatcher) {
        val repository = setup()
        repository.episodes[2] = animeEpisode(2, watched = true, watchedAt = watchedAt)
        val viewModel = viewModel(repository)
        backgroundScope.launch { viewModel.state.collect {} }
        success(viewModel)

        viewModel.setStatus(WatchStatus.COMPLETED)

        val state = success(viewModel)
        state.list.series.status shouldBe WatchStatus.COMPLETED
    }

    @Test
    fun `missing series shows NotFound`() = runTest(testDispatcher) {
        val repository = FakeAnimeRepository()
        val viewModel = viewModel(repository, seriesId = 99)
        backgroundScope.launch { viewModel.state.collect {} }

        advanceUntilIdle()

        viewModel.state.value shouldBe AnimeEpisodesScreenState.NotFound
    }
}
