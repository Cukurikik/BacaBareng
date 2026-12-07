package bacabareng.domain.recommendation

import bacabareng.domain.extension.model.ContentWarning
import bacabareng.domain.history.model.History
import bacabareng.domain.history.model.HistoryUpdate
import bacabareng.domain.history.model.HistoryWithRelations
import bacabareng.domain.history.repository.HistoryRepository
import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.model.MangaRemoteUpdate
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.manga.model.MangaWithChapterCount
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.recommendation.interactor.GetDiscoverRecommendations
import bacabareng.domain.recommendation.model.DiscoverReason
import bacabareng.domain.recommendation.model.DiscoverResult
import bacabareng.domain.source.model.Source
import bacabareng.domain.source.model.SourceWithCount
import bacabareng.domain.source.repository.SourcePagingSource
import bacabareng.domain.source.repository.SourceRepository
import bacabareng.domain.source.service.SourceContentWarnings
import com.bacabareng.app.source.model.FilterList
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class GetDiscoverRecommendationsTest {

    private class FakeMangaRepository(
        var favorites: List<Manga> = emptyList(),
        var readNotInLibrary: List<Manga> = emptyList(),
    ) : MangaRepository {
        override suspend fun getMangaById(id: Long): Manga = error("unused")
        override fun getMangaByIdAsFlow(id: Long): Flow<Manga> = error("unused")
        override suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga? = error("unused")
        override fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?> = error("unused")
        override suspend fun getFavorites(): List<Manga> = favorites
        override suspend fun getReadMangaNotInLibrary(): List<Manga> = readNotInLibrary
        override suspend fun getLibraryManga(): List<LibraryManga> = error("unused")
        override suspend fun getLibraryMangaByIds(ids: List<Long>): List<LibraryManga> = error("unused")
        override fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>> = error("unused")
        override fun getFavoritesBySourceId(sourceId: Long): Flow<List<Manga>> = error("unused")
        override suspend fun getDuplicateLibraryManga(id: Long, title: String): List<MangaWithChapterCount> =
            error("unused")
        override suspend fun getUpcomingManga(
            statuses: Set<Long>,
            excludedCategories: List<Long>,
            includedCategories: List<Long>,
        ): Flow<List<Manga>> = error("unused")
        override suspend fun resetViewerFlags(): Boolean = error("unused")
        override suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) = error("unused")
        override suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>) = error("unused")
        override suspend fun getExcludedScanlators(mangaId: Long): Set<String> = error("unused")
        override suspend fun getMangaWithoutNormalizedTitle(limit: Long): List<Manga> = error("unused")
        override suspend fun updateNormalizedTitle(id: Long, normalizedTitle: String?) = error("unused")
        override suspend fun getMangaForGenreBackfill(limit: Long): List<Pair<Long, List<String>>> = error("unused")
        override suspend fun insertMangaGenres(mangaId: Long, genres: List<String>) = error("unused")
        override suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> =
            error("unused")
        override fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>> = error("unused")
        override suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>) = error("unused")
        override suspend fun update(update: MangaUpdate): Boolean = error("unused")
        override suspend fun updateRemote(update: MangaRemoteUpdate): Boolean = error("unused")
        override suspend fun updateAll(mangaUpdates: List<MangaUpdate>): Boolean = error("unused")
        override suspend fun insertNetworkManga(manga: List<Manga>): List<Manga> = error("unused")
    }

    private class FakeHistoryRepository(
        var durationsByManga: Map<Long, Long> = emptyMap(),
    ) : HistoryRepository {
        override fun getHistory(query: String): Flow<List<HistoryWithRelations>> = error("unused")
        override suspend fun getLastHistory(): HistoryWithRelations? = error("unused")
        override suspend fun getTotalReadDuration(): Long = error("unused")
        override suspend fun getHistoryByMangaId(mangaId: Long): List<History> = error("unused")
        override suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<History>> {
            return durationsByManga
                .filterKeys { it in mangaIds }
                .mapValues { (mangaId, duration) ->
                    listOf(History(id = mangaId, chapterId = mangaId, readAt = null, readDuration = duration))
                }
        }
        override suspend fun resetHistory(historyId: Long) = error("unused")
        override suspend fun resetHistoryByMangaId(mangaId: Long) = error("unused")
        override suspend fun deleteAllHistory(): Boolean = error("unused")
        override suspend fun deleteResetHistory() = error("unused")
        override suspend fun upsertHistory(historyUpdate: HistoryUpdate) = error("unused")
    }

    private class FakeSourceRepository(
        var sources: List<Source> = emptyList(),
    ) : SourceRepository {
        override fun getSources(): Flow<List<Source>> = flowOf(sources)
        override fun getSourcesWithFavoriteCount(): Flow<List<Pair<Source, Long>>> = error("unused")
        override fun getSourcesWithNonLibraryManga(): Flow<List<SourceWithCount>> = error("unused")
        override fun search(sourceId: Long, query: String, filterList: FilterList): SourcePagingSource =
            error("network access is not allowed in local mode")
        override fun getPopular(sourceId: Long): SourcePagingSource =
            error("network access is not allowed in local mode")
        override fun getLatest(sourceId: Long): SourcePagingSource =
            error("network access is not allowed in local mode")
    }

    private class FakeSourceContentWarnings(
        var warnings: Map<Long, ContentWarning> = emptyMap(),
    ) : SourceContentWarnings {
        override suspend fun getContentWarnings(): Map<Long, ContentWarning> = warnings
    }

    private fun manga(
        id: Long,
        title: String,
        source: Long = 1L,
        genres: List<String>? = null,
        lastUpdate: Instant? = null,
    ): Manga = Manga.create().copy(
        id = id,
        title = title,
        source = source,
        genre = genres,
        lastUpdate = lastUpdate,
    )

    private fun source(id: Long, name: String) = Source(
        id = id,
        lang = "id",
        name = name,
        supportsLatest = true,
        isStub = false,
    )

    private fun interactor(
        mangaRepository: FakeMangaRepository,
        historyRepository: FakeHistoryRepository,
        sourceRepository: FakeSourceRepository,
        warnings: Map<Long, ContentWarning>? = null,
    ) = GetDiscoverRecommendations(
        mangaRepository,
        historyRepository,
        sourceRepository,
        // No explicit map: every listed source is SAFE, so the existing
        // tests keep their behaviour and only the warning tests below
        // pass a map with NSFW/MIXED entries.
        FakeSourceContentWarnings(
            warnings ?: sourceRepository.sources.associate { it.id to ContentWarning.SAFE },
        ),
    )

    @Test
    fun `opt-out returns Disabled even with data`() = runTest {
        val mangaRepository = FakeMangaRepository(
            favorites = listOf(manga(1, "Seed", genres = listOf("Action"))),
        )
        val result = interactor(
            mangaRepository,
            FakeHistoryRepository(mapOf(1L to 100L)),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await(enabled = false)

        result shouldBe DiscoverResult.Disabled
    }

    @Test
    fun `empty library and cache returns Empty`() = runTest {
        val result = interactor(
            FakeMangaRepository(),
            FakeHistoryRepository(),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()

        result shouldBe DiscoverResult.Empty
    }

    @Test
    fun `no history falls back to per-source picks, never an empty screen`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "One", lastUpdate = Instant.fromEpochMilliseconds(1_000)),
                    manga(2, "Two", lastUpdate = Instant.fromEpochMilliseconds(2_000)),
                ),
            ),
            FakeHistoryRepository(),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()

        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe true
        populated.recommendations.map { it.manga.title } shouldBe listOf("Two", "One")
        populated.recommendations.forEach { recommendation ->
            val reason = recommendation.reasons.single() as DiscoverReason.PopularFallback
            reason.sourceName shouldBe "Source One"
        }
    }

    @Test
    fun `history scores by shared genre and names the seed title`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Seed Title", genres = listOf("Action", "Fantasy")),
                    manga(2, "Pick", genres = listOf("Action")),
                    manga(3, "Other", genres = listOf("Romance")),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()

        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe false
        populated.recommendations.map { it.manga.title } shouldBe listOf("Pick")
        val reason = populated.recommendations.single().reasons.single() as DiscoverReason.GenreMatch
        reason.seedTitle shouldBe "Seed Title"
        reason.sharedGenres shouldBe listOf("Action")
    }

    @Test
    fun `no genre overlap with history falls back instead of an empty screen`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Seed", genres = listOf("Action")),
                    manga(2, "Other", genres = listOf("Romance")),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()

        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe true
        populated.recommendations.map { it.manga.title } shouldBe listOf("Other")
    }

    @Test
    fun `titles from a disallowed source are never recommended`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Seed", genres = listOf("Action")),
                    manga(2, "Hidden Pick", genres = listOf("Action"), source = 99L),
                ),
                readNotInLibrary = listOf(
                    manga(3, "Hidden Cached", genres = listOf("Action"), source = 99L),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()

        // Only source 1 is listed (source 99 is disallowed / gone), so
        // neither title from source 99 may appear, in either path.
        result shouldBe DiscoverResult.Empty
    }

    @Test
    fun `read titles outside the library join the candidate pool`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(manga(1, "Seed", genres = listOf("Action"))),
                readNotInLibrary = listOf(manga(2, "Cached Pick", genres = listOf("Action"))),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()

        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe false
        populated.recommendations.map { it.manga.title } shouldBe listOf("Cached Pick")
    }

    @Test
    fun `local mode makes no source network request`() = runTest {
        // The fake source repository throws on getPopular/search/getLatest.
        // Both paths below pass, so neither path touches them: Discover
        // reads only the local repositories.
        val scored = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Seed", genres = listOf("Action")),
                    manga(2, "Pick", genres = listOf("Action")),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()
        (scored as DiscoverResult.Populated).fallback shouldBe false

        val fallback = interactor(
            FakeMangaRepository(favorites = listOf(manga(1, "Only"))),
            FakeHistoryRepository(),
            FakeSourceRepository(listOf(source(1, "Source One"))),
        ).await()
        (fallback as DiscoverResult.Populated).fallback shouldBe true
    }

    @Test
    fun `nsfw titles are excluded when the toggle is off in the same session`() = runTest {
        // B1: the NSFW source is STILL listed — the toggle was turned off
        // after app start, so the bundled list is stale. Only the live
        // toggle read on this call may exclude its titles.
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Seed", genres = listOf("Action")),
                    manga(2, "Safe Pick", genres = listOf("Action")),
                    manga(3, "Adult Pick", genres = listOf("Action"), source = 2L),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"), source(2, "Adult Source"))),
            warnings = mapOf(1L to ContentWarning.SAFE, 2L to ContentWarning.NSFW),
        ).await(enabledContentWarnings = setOf(ContentWarning.SAFE, ContentWarning.MIXED))

        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe false
        populated.recommendations.map { it.manga.title } shouldBe listOf("Safe Pick")
    }

    @Test
    fun `nsfw titles are excluded from the fallback when the toggle is off`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Safe Title", lastUpdate = Instant.fromEpochMilliseconds(1_000)),
                    manga(
                        2,
                        "Adult Title",
                        source = 2L,
                        lastUpdate = Instant.fromEpochMilliseconds(2_000),
                    ),
                ),
            ),
            FakeHistoryRepository(),
            FakeSourceRepository(listOf(source(1, "Source One"), source(2, "Adult Source"))),
            warnings = mapOf(1L to ContentWarning.SAFE, 2L to ContentWarning.NSFW),
        ).await(enabledContentWarnings = setOf(ContentWarning.SAFE, ContentWarning.MIXED))

        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe true
        populated.recommendations.map { it.manga.title } shouldBe listOf("Safe Title")
    }

    @Test
    fun `nsfw titles are recommended again when the toggle is on`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Seed", genres = listOf("Action")),
                    manga(2, "Safe Pick", genres = listOf("Action")),
                    manga(3, "Adult Pick", genres = listOf("Action"), source = 2L),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"), source(2, "Adult Source"))),
            warnings = mapOf(1L to ContentWarning.SAFE, 2L to ContentWarning.NSFW),
        ).await(
            enabledContentWarnings = setOf(
                ContentWarning.SAFE,
                ContentWarning.MIXED,
                ContentWarning.NSFW,
            ),
        )

        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe false
        populated.recommendations.map { it.manga.title } shouldBe listOf("Adult Pick", "Safe Pick")
    }

    @Test
    fun `mixed titles follow the toggle like nsfw ones`() = runTest {
        val mangaRepository = FakeMangaRepository(
            favorites = listOf(
                manga(1, "Seed", genres = listOf("Action")),
                manga(2, "Mixed Pick", genres = listOf("Action"), source = 2L),
            ),
        )
        val historyRepository = FakeHistoryRepository(mapOf(1L to 600L))
        val sourceRepository = FakeSourceRepository(
            listOf(source(1, "Source One"), source(2, "Mixed Source")),
        )
        val warnings = mapOf(1L to ContentWarning.SAFE, 2L to ContentWarning.MIXED)

        val off = interactor(mangaRepository, historyRepository, sourceRepository, warnings)
            .await(enabledContentWarnings = setOf(ContentWarning.SAFE))
        // The seed has no allowed candidate left, and the MIXED title is
        // excluded from the fallback too.
        off shouldBe DiscoverResult.Empty

        val on = interactor(mangaRepository, historyRepository, sourceRepository, warnings)
            .await(enabledContentWarnings = setOf(ContentWarning.SAFE, ContentWarning.MIXED))
        val populated = on as DiscoverResult.Populated
        populated.recommendations.map { it.manga.title } shouldBe listOf("Mixed Pick")
    }

    @Test
    fun `titles from a source with unknown warning are never recommended`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Seed", genres = listOf("Action")),
                    manga(2, "Unknown Pick", genres = listOf("Action"), source = 2L),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"), source(2, "Unknown Source"))),
            // Deliberately no entry for source 2: its warning is unknown.
            warnings = mapOf(1L to ContentWarning.SAFE),
        ).await()

        result shouldBe DiscoverResult.Empty
    }

    @Test
    fun `a disallowed seed does not seed recommendations for safe titles`() = runTest {
        val result = interactor(
            FakeMangaRepository(
                favorites = listOf(
                    manga(1, "Adult Seed", genres = listOf("Action"), source = 2L),
                    manga(2, "Safe Pick", genres = listOf("Action")),
                ),
            ),
            FakeHistoryRepository(mapOf(1L to 600L)),
            FakeSourceRepository(listOf(source(1, "Source One"), source(2, "Adult Source"))),
            warnings = mapOf(1L to ContentWarning.SAFE, 2L to ContentWarning.NSFW),
        ).await(enabledContentWarnings = setOf(ContentWarning.SAFE, ContentWarning.MIXED))

        // The seed is gone from the pool, so there is no scoring signal:
        // the safe title can only appear as a recency fallback.
        val populated = result as DiscoverResult.Populated
        populated.fallback shouldBe true
        populated.recommendations.map { it.manga.title } shouldBe listOf("Safe Pick")
    }
}
