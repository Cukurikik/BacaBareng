package com.bacabareng.app.ui.anime

import bacabareng.domain.anime.interactor.GetAnimeDetail
import bacabareng.domain.anime.interactor.GetAnimeEpisodeList
import bacabareng.domain.anime.interactor.GetAnimeWatchProgress
import bacabareng.domain.drama.model.DramaEpisode
import bacabareng.domain.drama.model.DramaSeason
import bacabareng.domain.drama.model.DramaShow
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.drama.repository.DramaRepository
import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.model.MangaRemoteUpdate
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.manga.model.MangaWithChapterCount
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.WatchStatus
import bacabareng.domain.media.repository.MediaRepository
import bacabareng.domain.source.model.StubSource
import bacabareng.domain.source.repository.StubSourceRepository
import com.bacabareng.domain.media.interactor.LinkMangaToSeries
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Instant

/**
 * Pins the F11 detail screen state (F11 UI) against in-memory fake
 * repositories: loading, the linked-manga titles resolved through
 * MangaRepository, a dangling link skipped instead of failing the
 * whole detail, and the missing-series NotFound. The progress display
 * is pinned at this level too: it reuses [progressDisplay], so a
 * watched special never moves the percent.
 */
class AnimeDetailViewModelTest {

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

    private class FakeMediaRepository : MediaRepository {
        val linked = mutableMapOf<MediaId, List<MediaId>>()
        val candidatesByTitle = mutableMapOf<String, List<MediaId>>()
        val addedExternalIds = mutableListOf<Pair<MediaId, ExternalId>>()
        val linkedPairs = mutableListOf<Pair<MediaId, MediaId>>()

        override suspend fun getExternalIds(id: MediaId): List<ExternalId> = TODO("not used by F11 UI tests")

        override suspend fun addExternalId(id: MediaId, externalId: ExternalId) {
            addedExternalIds += id to externalId
        }

        override suspend fun getTitles(id: MediaId): List<Triple<String, String?, String>> =
            TODO("not used by F11 UI tests")

        override suspend fun addTitle(id: MediaId, title: String, titleKind: String) =
            TODO("not used by F11 UI tests")

        override suspend fun linkSameWork(first: MediaId, second: MediaId): Long {
            linkedPairs += first to second
            // The production read is bidirectional, so the fake records both ways.
            linked[first] = linked[first].orEmpty() + second
            linked[second] = linked[second].orEmpty() + first
            return linkedPairs.size.toLong()
        }

        override suspend fun unlinkSameWork(relationId: Long) = TODO("not used by F11 UI tests")

        override suspend fun findCandidatesByNormalizedTitle(normalizedTitle: String): List<MediaId> =
            candidatesByTitle[normalizedTitle].orEmpty()

        override suspend fun getLinkedMedia(id: MediaId): List<MediaId> = linked[id].orEmpty()

        override suspend fun isSameWork(first: MediaId, second: MediaId): Boolean =
            TODO("not used by F11 UI tests")
    }

    /** Drama is never touched by the anime link flow, so every method is a stub. */
    private class FakeDramaRepository : DramaRepository {
        override suspend fun getShowById(id: Long): DramaShow = TODO("not used by F11 UI tests")

        override fun getShowByIdAsFlow(id: Long): Flow<DramaShow> = TODO("not used by F11 UI tests")

        override suspend fun getShowByProviderRemoteId(provider: String, remoteId: String): DramaShow? =
            TODO("not used by F11 UI tests")

        override suspend fun insertShow(
            provider: String,
            remoteId: String,
            remoteTitle: String,
            remoteSynopsis: String?,
            remoteStatus: Int,
            remoteCountry: String?,
            remoteShowType: String?,
            remoteNetwork: String?,
            remoteOriginalLanguage: String?,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteCover: String?,
            remoteBanner: String?,
            remoteEpisodeCount: Int?,
            remoteDurationMin: Int?,
            remoteStudios: List<String>?,
            remoteGenres: List<String>?,
            remoteMemo: JsonObject,
        ): Long = TODO("not used by F11 UI tests")

        override suspend fun getSeasons(showId: Long): List<DramaSeason> =
            TODO("not used by F11 UI tests")

        override suspend fun insertSeason(
            showId: Long,
            seasonNumber: Int?,
            kind: String,
            remoteTitle: String?,
            remoteEpisodeCount: Int?,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteMemo: JsonObject,
        ): Long = TODO("not used by F11 UI tests")

        override suspend fun getEpisodesBySeason(seasonId: Long): List<DramaEpisode> =
            TODO("not used by F11 UI tests")

        override suspend fun insertEpisode(
            showId: Long,
            seasonId: Long,
            numberText: String,
            numberSort: Double?,
            absoluteNumber: Int?,
            broadcastOrder: Int?,
            episodeKind: String,
            remoteTitle: String?,
            remoteSynopsis: String?,
            airDate: Instant?,
            durationMin: Int?,
            remoteUrl: String?,
            remoteMemo: JsonObject,
            watched: Boolean,
            watchedAt: Instant?,
            rewatchCount: Int,
        ): Long = TODO("not used by F11 UI tests")

        override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) =
            TODO("not used by F11 UI tests")

        override suspend fun setUserStatus(showId: Long, status: WatchStatus): WatchStatus =
            TODO("not used by F11 UI tests")

        override suspend fun setFavorite(showId: Long, favoriteAt: Instant?) =
            TODO("not used by F11 UI tests")

        override suspend fun getLibrary(): List<DramaShow> = TODO("not used by F11 UI tests")

        override suspend fun getTracks(showId: Long): List<DramaTrack> =
            TODO("not used by F11 UI tests")

        override suspend fun upsertTrack(track: DramaTrack) = TODO("not used by F11 UI tests")

        override suspend fun deleteShow(showId: Long) = TODO("not used by F11 UI tests")
    }

    private class FakeStubSourceRepository : StubSourceRepository {
        val stubs = mutableMapOf<Long, StubSource>()

        override fun subscribeAll(): Flow<List<StubSource>> = flowOf(stubs.values.toList())

        override suspend fun getStubSource(id: Long): StubSource? = stubs[id]

        override suspend fun upsertStubSource(id: Long, lang: String, name: String) {
            stubs[id] = StubSource(id, lang, name)
        }
    }

    /**
     * In-memory [MangaRepository] for the detail tests. [getMangaById]
     * mirrors the production contract: a missing row throws
     * NullPointerException, the way SQLDelight `awaitAsOne()` throws for
     * an empty result — so a dangling link really exercises the
     * ViewModel's per-id catch.
     */
    private class FakeMangaRepository : MangaRepository {
        val manga = mutableMapOf<Long, Manga>()

        override suspend fun getMangaById(id: Long): Manga {
            return manga[id]
                ?: throw NullPointerException("ResultSet returned null for getMangaById")
        }

        override fun getMangaByIdAsFlow(id: Long): Flow<Manga> = TODO("not used by F11 UI tests")

        override suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga? = null

        override fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?> =
            TODO("not used by F11 UI tests")

        override suspend fun getFavorites(): List<Manga> = TODO("not used by F11 UI tests")

        override suspend fun getReadMangaNotInLibrary(): List<Manga> = TODO("not used by F11 UI tests")

        override suspend fun getLibraryManga(): List<LibraryManga> = TODO("not used by F11 UI tests")

        override suspend fun getLibraryMangaByIds(ids: List<Long>): List<LibraryManga> =
            TODO("not used by F11 UI tests")

        override fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>> = TODO("not used by F11 UI tests")

        override fun getFavoritesBySourceId(sourceId: Long): Flow<List<Manga>> =
            TODO("not used by F11 UI tests")

        override suspend fun getDuplicateLibraryManga(id: Long, title: String): List<MangaWithChapterCount> =
            TODO("not used by F11 UI tests")

        override suspend fun getUpcomingManga(
            statuses: Set<Long>,
            excludedCategories: List<Long>,
            includedCategories: List<Long>,
        ): Flow<List<Manga>> = TODO("not used by F11 UI tests")

        override suspend fun resetViewerFlags(): Boolean = TODO("not used by F11 UI tests")

        override suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) =
            TODO("not used by F11 UI tests")

        override suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>) =
            TODO("not used by F11 UI tests")

        override suspend fun getExcludedScanlators(mangaId: Long): Set<String> =
            TODO("not used by F11 UI tests")

        override suspend fun getMangaWithoutNormalizedTitle(limit: Long): List<Manga> =
            TODO("not used by F11 UI tests")

        override suspend fun updateNormalizedTitle(id: Long, normalizedTitle: String?) =
            TODO("not used by F11 UI tests")

        override suspend fun getMangaForGenreBackfill(limit: Long): List<Pair<Long, List<String>>> =
            TODO("not used by F11 UI tests")

        override suspend fun insertMangaGenres(mangaId: Long, genres: List<String>) =
            TODO("not used by F11 UI tests")

        override suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> =
            TODO("not used by F11 UI tests")

        override fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>> =
            TODO("not used by F11 UI tests")

        override suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>) =
            TODO("not used by F11 UI tests")

        override suspend fun update(update: MangaUpdate): Boolean = TODO("not used by F11 UI tests")

        override suspend fun updateRemote(update: MangaRemoteUpdate): Boolean =
            TODO("not used by F11 UI tests")

        override suspend fun updateAll(mangaUpdates: List<MangaUpdate>): Boolean =
            TODO("not used by F11 UI tests")

        override suspend fun insertNetworkManga(manga: List<Manga>): List<Manga> =
            TODO("not used by F11 UI tests")
    }

    private fun viewModel(
        repository: FakeAnimeRepository,
        mediaRepository: FakeMediaRepository,
        mangaRepository: FakeMangaRepository,
        stubSourceRepository: FakeStubSourceRepository = FakeStubSourceRepository(),
        dramaRepository: FakeDramaRepository = FakeDramaRepository(),
        seriesId: Long = 1,
    ): AnimeDetailViewModel {
        return AnimeDetailViewModel(
            seriesId = seriesId,
            getAnimeDetail = GetAnimeDetail(
                GetAnimeEpisodeList(repository),
                GetAnimeWatchProgress(repository),
                mediaRepository,
            ),
            mangaRepository = mangaRepository,
            mediaRepository = mediaRepository,
            stubSourceRepository = stubSourceRepository,
            linkMangaToSeries = LinkMangaToSeries(
                mangaRepository = mangaRepository,
                animeRepository = repository,
                dramaRepository = dramaRepository,
                mediaRepository = mediaRepository,
            ),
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

    private suspend fun TestScope.success(viewModel: AnimeDetailViewModel): AnimeDetailScreenState.Success {
        advanceUntilIdle()
        return viewModel.state.value as AnimeDetailScreenState.Success
    }

    @Test
    fun `loads detail with progress percent and linked manga title`() = runTest(testDispatcher) {
        val repository = setup(remoteEpisodeCount = 2)
        val mediaRepository = FakeMediaRepository().also {
            it.linked[MediaId(MediaKind.ANIME, 1)] = listOf(MediaId(MediaKind.MANGA, 101))
        }
        val mangaRepository = FakeMangaRepository().also {
            it.manga[101] = Manga.create().copy(id = 101, title = "Manga One")
        }
        val viewModel = viewModel(repository, mediaRepository, mangaRepository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.detail.episodes.series.remoteTitle shouldBe "Series One"
        state.progressDisplay shouldBe AnimeProgressDisplay.Percent(watched = 1, remoteTotal = 2, percent = 50)
        state.linkedMangaTitles shouldContainExactly listOf(LinkedMangaTitle(id = 101, title = "Manga One"))
    }

    @Test
    fun `a dangling linked manga is skipped and the detail still succeeds`() = runTest(testDispatcher) {
        val repository = setup(remoteEpisodeCount = 2)
        val mediaRepository = FakeMediaRepository().also {
            it.linked[MediaId(MediaKind.ANIME, 1)] = listOf(
                MediaId(MediaKind.MANGA, 101),
                MediaId(MediaKind.MANGA, 999),
            )
        }
        val mangaRepository = FakeMangaRepository().also {
            it.manga[101] = Manga.create().copy(id = 101, title = "Manga One")
        }
        val viewModel = viewModel(repository, mediaRepository, mangaRepository)
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.detail.episodes.series.remoteTitle shouldBe "Series One"
        state.linkedMangaTitles shouldContainExactly listOf(LinkedMangaTitle(id = 101, title = "Manga One"))
    }

    @Test
    fun `a series with no linked manga shows an empty linked list`() = runTest(testDispatcher) {
        val repository = setup()
        val viewModel = viewModel(repository, FakeMediaRepository(), FakeMangaRepository())
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.linkedMangaTitles.shouldBeEmpty()
    }

    @Test
    fun `a series with no episodes is empty but still loads`() = runTest(testDispatcher) {
        val repository = FakeAnimeRepository().also {
            it.series[1] = animeSeries(1, "Series One", status = WatchStatus.WATCHING)
        }
        val viewModel = viewModel(repository, FakeMediaRepository(), FakeMangaRepository())
        backgroundScope.launch { viewModel.state.collect {} }

        val state = success(viewModel)

        state.isEmpty shouldBe true
        state.detail.episodes.series.remoteTitle shouldBe "Series One"
    }

    @Test
    fun `missing series shows NotFound`() = runTest(testDispatcher) {
        val viewModel = viewModel(FakeAnimeRepository(), FakeMediaRepository(), FakeMangaRepository(), seriesId = 99)
        backgroundScope.launch { viewModel.state.collect {} }

        advanceUntilIdle()

        viewModel.state.value shouldBe AnimeDetailScreenState.NotFound
    }

    /**
     * Link fixtures: series "Series One" with two linkable manga (Anoboy
     * 101, Jucelebrity 102), one manga from another source (Komiku 103),
     * one dangling candidate (104, no manga row), and one anime-kind
     * candidate (105) — only 101 and 102 may ever be offered.
     */
    private class LinkFixtures(
        val repository: FakeAnimeRepository,
        val mediaRepository: FakeMediaRepository,
        val mangaRepository: FakeMangaRepository,
        val stubSourceRepository: FakeStubSourceRepository,
    )

    private fun linkFixtures(): LinkFixtures {
        val repository = setup()
        val mediaRepository = FakeMediaRepository().also {
            it.candidatesByTitle["series one"] = listOf(
                MediaId(MediaKind.MANGA, 101),
                MediaId(MediaKind.MANGA, 102),
                MediaId(MediaKind.MANGA, 103),
                MediaId(MediaKind.MANGA, 104),
                MediaId(MediaKind.ANIME, 105),
            )
        }
        val mangaRepository = FakeMangaRepository().also {
            it.manga[101] = Manga.create().copy(
                id = 101,
                title = "Series One",
                url = "https://anoboy.be/series-one",
                source = 11,
            )
            it.manga[102] = Manga.create().copy(
                id = 102,
                title = "Series One",
                url = "https://jucelebrity.com/series-one",
                source = 12,
            )
            it.manga[103] = Manga.create().copy(
                id = 103,
                title = "Series One",
                url = "https://komiku.id/series-one",
                source = 13,
            )
        }
        val stubSourceRepository = FakeStubSourceRepository().also {
            it.stubs[11] = StubSource(11, "id", "Anoboy")
            it.stubs[12] = StubSource(12, "id", "Jucelebrity")
            it.stubs[13] = StubSource(13, "id", "Komiku")
        }
        return LinkFixtures(repository, mediaRepository, mangaRepository, stubSourceRepository)
    }

    private fun linkViewModel(fixtures: LinkFixtures): AnimeDetailViewModel {
        return viewModel(
            fixtures.repository,
            fixtures.mediaRepository,
            fixtures.mangaRepository,
            fixtures.stubSourceRepository,
        )
    }

    private suspend fun TestScope.openCandidates(viewModel: AnimeDetailViewModel): LinkDialogState.Candidates {
        viewModel.openLinkDialog()
        advanceUntilIdle()
        return viewModel.linkDialogState.value as LinkDialogState.Candidates
    }

    private fun TestScope.collectEvents(viewModel: AnimeDetailViewModel): Deferred<AnimeDetailEvent> {
        // async + first(), the same pattern AnimeWatchlistViewModelTest uses:
        // a backgroundScope collector never observes a rendezvous Channel
        // send under runTest, the awaited first() does.
        return backgroundScope.async { viewModel.events.first() }
    }

    @Test
    fun `link dialog lists only Anoboy and Jucelebrity manga candidates`() = runTest(testDispatcher) {
        val fixtures = linkFixtures()
        val viewModel = linkViewModel(fixtures)
        backgroundScope.launch { viewModel.state.collect {} }

        val candidates = openCandidates(viewModel)

        candidates.candidates shouldContainExactly listOf(
            LinkCandidate(101, "Series One", "Anoboy", "anoboy", "https://anoboy.be/series-one"),
            LinkCandidate(102, "Series One", "Jucelebrity", "jucelebrity", "https://jucelebrity.com/series-one"),
        )
    }

    @Test
    fun `already linked manga are excluded from link candidates`() = runTest(testDispatcher) {
        val fixtures = linkFixtures()
        fixtures.mediaRepository.linked[MediaId(MediaKind.ANIME, 1)] = listOf(MediaId(MediaKind.MANGA, 101))
        val viewModel = linkViewModel(fixtures)
        backgroundScope.launch { viewModel.state.collect {} }

        val candidates = openCandidates(viewModel)

        candidates.candidates shouldContainExactly listOf(
            LinkCandidate(102, "Series One", "Jucelebrity", "jucelebrity", "https://jucelebrity.com/series-one"),
        )
    }

    @Test
    fun `confirming a candidate whose series is this one links it and reloads the detail`() =
        runTest(testDispatcher) {
            val fixtures = linkFixtures()
            fixtures.repository.series[1] = animeSeries(
                1,
                "Series One",
                status = WatchStatus.WATCHING,
                remoteEpisodeCount = 2,
            ).copy(provider = "anoboy", remoteId = "https://anoboy.be/series-one")
            val viewModel = linkViewModel(fixtures)
            backgroundScope.launch { viewModel.state.collect {} }
            val events = collectEvents(viewModel)

            val candidates = openCandidates(viewModel)
            viewModel.selectLinkCandidate(candidates.candidates.single { it.mangaId == 101L })
            advanceUntilIdle()
            viewModel.linkDialogState.value shouldBe LinkDialogState.Confirm(
                LinkCandidate(101, "Series One", "Anoboy", "anoboy", "https://anoboy.be/series-one"),
            )
            viewModel.confirmLink()
            advanceUntilIdle()

            viewModel.linkDialogState.value shouldBe LinkDialogState.Hidden
            events.isCompleted shouldBe false
            val state = viewModel.state.value as AnimeDetailScreenState.Success
            state.linkedMangaTitles shouldContainExactly listOf(LinkedMangaTitle(id = 101, title = "Series One"))
            fixtures.mediaRepository.linkedPairs shouldContainExactly listOf(
                MediaId(MediaKind.MANGA, 101) to MediaId(MediaKind.ANIME, 1),
            )
            fixtures.mediaRepository.addedExternalIds.map { it.second.provider } shouldContainExactly
                listOf("anoboy", "anoboy")
        }

    @Test
    fun `confirming a candidate without a series creates a new series and opens it`() =
        runTest(testDispatcher) {
            val fixtures = linkFixtures()
            val viewModel = linkViewModel(fixtures)
            backgroundScope.launch { viewModel.state.collect {} }
            val events = collectEvents(viewModel)

            val candidates = openCandidates(viewModel)
            viewModel.selectLinkCandidate(candidates.candidates.single { it.mangaId == 102L })
            advanceUntilIdle()
            viewModel.confirmLink()
            advanceUntilIdle()

            viewModel.linkDialogState.value shouldBe LinkDialogState.Hidden
            events.await() shouldBe AnimeDetailEvent.OpenSeries(2)
            val created = fixtures.repository.series[2]
            created?.provider shouldBe "jucelebrity"
            created?.remoteId shouldBe "https://jucelebrity.com/series-one"
            created?.remoteTitle shouldBe "Series One"
            fixtures.mediaRepository.linkedPairs shouldContainExactly listOf(
                MediaId(MediaKind.MANGA, 102) to MediaId(MediaKind.ANIME, 2),
            )
        }

    @Test
    fun `dismissing the link dialog without confirming writes nothing`() = runTest(testDispatcher) {
        val fixtures = linkFixtures()
        val viewModel = linkViewModel(fixtures)
        backgroundScope.launch { viewModel.state.collect {} }

        openCandidates(viewModel)
        viewModel.dismissLinkDialog()
        advanceUntilIdle()

        viewModel.linkDialogState.value shouldBe LinkDialogState.Hidden
        fixtures.mediaRepository.addedExternalIds.shouldBeEmpty()
        fixtures.mediaRepository.linkedPairs.shouldBeEmpty()
        fixtures.repository.series.keys shouldContainExactly listOf(1L)
    }

    @Test
    fun `link dialog with no candidates shows an empty list`() = runTest(testDispatcher) {
        val viewModel = viewModel(setup(), FakeMediaRepository(), FakeMangaRepository())
        backgroundScope.launch { viewModel.state.collect {} }

        val candidates = openCandidates(viewModel)

        candidates.candidates.shouldBeEmpty()
    }

    @Test
    fun `link dialog with an unnormalizable title shows an empty list`() = runTest(testDispatcher) {
        val repository = setup()
        repository.series[1] = animeSeries(
            1,
            "Anime",
            status = WatchStatus.WATCHING,
            remoteEpisodeCount = 2,
        )
        val viewModel = viewModel(repository, FakeMediaRepository(), FakeMangaRepository())
        backgroundScope.launch { viewModel.state.collect {} }

        val candidates = openCandidates(viewModel)

        candidates.candidates.shouldBeEmpty()
    }
}
