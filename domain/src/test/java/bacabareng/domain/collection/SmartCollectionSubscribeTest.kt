package bacabareng.domain.collection

import bacabareng.domain.collection.interactor.GetSmartCollectionContents
import bacabareng.domain.collection.model.SmartCollectionContents
import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.model.MangaRemoteUpdate
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.manga.model.MangaWithChapterCount
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.media.repository.CollectionRuleRepository
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * F03 M2: smart-collection contents are reactive. The subscription
 * re-evaluates the rule on every library emission (the SQLDelight
 * `libraryView` flow) and emits nothing when the contents are unchanged,
 * so the screen follows the library without re-reading the whole library
 * in memory and without a manual refresh.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Execution(ExecutionMode.CONCURRENT)
class SmartCollectionSubscribeTest {

    private val now = Instant.parse("2024-06-11T00:00:00Z")

    private fun libraryManga(id: Long): LibraryManga {
        return LibraryManga(
            manga = Manga.create().copy(id = id, title = "Manga $id"),
            categories = emptyList(),
            totalChapters = 2,
            readCount = 1,
            bookmarkCount = 0,
            latestUpload = null,
            chapterFetchedAt = null,
            lastRead = null,
        )
    }

    private fun rule(
        ruleJson: String = """{"v":1,"all":[{"field":"unread","op":">","value":0}]}""",
    ): CollectionRule {
        return CollectionRule(
            id = 1,
            name = "Unread",
            mediaKind = "manga",
            ruleJson = ruleJson,
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = 0,
            createdAt = now,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    private class FakeRuleRepository : CollectionRuleRepository {
        var evaluatedIds: List<Long> = emptyList()
        var evaluateCalls = 0

        override suspend fun getAll(): List<CollectionRule> = emptyList()
        override suspend fun getById(id: Long): CollectionRule? = null
        override suspend fun insert(
            name: String,
            mediaKind: String,
            ruleJson: String,
            ruleVersion: Int,
            isDynamic: Boolean,
            sortOrder: Int,
            createdAt: Instant,
        ): Long = TODO("not needed for subscription tests")

        override suspend fun update(
            id: Long,
            name: String,
            mediaKind: String,
            ruleJson: String,
            ruleVersion: Int,
            isDynamic: Boolean,
            sortOrder: Int,
            updatedAt: Instant,
        ) = TODO("not needed for subscription tests")

        override suspend fun delete(id: Long) = TODO("not needed for subscription tests")

        override suspend fun evaluate(rule: CollectionRuleDefinition, now: Instant): List<Long> {
            evaluateCalls++
            return evaluatedIds
        }

        override suspend fun evaluateJson(ruleJson: String, now: Instant): List<Long> {
            return evaluatedIds
        }
    }

    /**
     * Only the two methods the contents use case touches are implemented;
     * every other repository method throws, so a test fails loudly if the
     * subscription ever reads the library another way.
     */
    private class FakeMangaRepository(
        initialLibrary: List<LibraryManga>,
        private val byIds: Map<List<Long>, List<LibraryManga>>,
    ) : MangaRepository {
        val libraryFlow = MutableStateFlow(initialLibrary)
        var loadCalls = 0

        override suspend fun getLibraryMangaByIds(ids: List<Long>): List<LibraryManga> {
            loadCalls++
            return byIds[ids] ?: emptyList()
        }

        override fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>> = libraryFlow

        override suspend fun getMangaById(id: Long): Manga =
            TODO("not needed for subscription tests")

        override fun getMangaByIdAsFlow(id: Long): Flow<Manga> =
            TODO("not needed for subscription tests")

        override suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga? =
            TODO("not needed for subscription tests")

        override fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?> =
            TODO("not needed for subscription tests")

        override suspend fun getFavorites(): List<Manga> =
            TODO("not needed for subscription tests")

        override suspend fun getReadMangaNotInLibrary(): List<Manga> =
            TODO("not needed for subscription tests")

        override suspend fun getLibraryManga(): List<LibraryManga> =
            TODO("not needed for subscription tests")

        override fun getFavoritesBySourceId(sourceId: Long): Flow<List<Manga>> =
            TODO("not needed for subscription tests")

        override suspend fun getDuplicateLibraryManga(id: Long, title: String): List<MangaWithChapterCount> =
            TODO("not needed for subscription tests")

        override suspend fun getUpcomingManga(
            statuses: Set<Long>,
            excludedCategories: List<Long>,
            includedCategories: List<Long>,
        ): Flow<List<Manga>> = TODO("not needed for subscription tests")

        override suspend fun resetViewerFlags(): Boolean =
            TODO("not needed for subscription tests")

        override suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) =
            TODO("not needed for subscription tests")

        override suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>) =
            TODO("not needed for subscription tests")

        override suspend fun getExcludedScanlators(mangaId: Long): Set<String> =
            TODO("not needed for subscription tests")

        override suspend fun getMangaWithoutNormalizedTitle(limit: Long): List<Manga> =
            TODO("not needed for subscription tests")

        override suspend fun updateNormalizedTitle(id: Long, normalizedTitle: String?) =
            TODO("not needed for subscription tests")

        override suspend fun getMangaForGenreBackfill(limit: Long): List<Pair<Long, List<String>>> =
            TODO("not needed for subscription tests")

        override suspend fun insertMangaGenres(mangaId: Long, genres: List<String>) =
            TODO("not needed for subscription tests")

        override suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> =
            TODO("not needed for subscription tests")

        override fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>> =
            TODO("not needed for subscription tests")

        override suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>) =
            TODO("not needed for subscription tests")

        override suspend fun update(update: MangaUpdate): Boolean =
            TODO("not needed for subscription tests")

        override suspend fun updateRemote(update: MangaRemoteUpdate): Boolean =
            TODO("not needed for subscription tests")

        override suspend fun updateAll(mangaUpdates: List<MangaUpdate>): Boolean =
            TODO("not needed for subscription tests")

        override suspend fun insertNetworkManga(manga: List<Manga>): List<Manga> =
            TODO("not needed for subscription tests")
    }

    @Test
    fun `a library change re-evaluates the contents and emits the new list`() = runTest {
        val fakeRules = FakeRuleRepository()
        fakeRules.evaluatedIds = listOf(1)
        val fakeManga = FakeMangaRepository(
            initialLibrary = listOf(libraryManga(1)),
            byIds = mapOf(
                listOf(1L) to listOf(libraryManga(1)),
                listOf(1L, 2L) to listOf(libraryManga(1), libraryManga(2)),
            ),
        )
        val contents = GetSmartCollectionContents(fakeRules, fakeManga)
        val collected = async { contents.subscribe(rule()).take(2).toList() }
        runCurrent()
        fakeRules.evaluatedIds = listOf(1, 2)
        fakeManga.libraryFlow.value = listOf(libraryManga(1), libraryManga(2))
        collected.await() shouldBe listOf(
            SmartCollectionContents.Populated(listOf(libraryManga(1))),
            SmartCollectionContents.Populated(listOf(libraryManga(1), libraryManga(2))),
        )
        fakeRules.evaluateCalls shouldBe 2
        fakeManga.loadCalls shouldBe 2
    }

    @Test
    fun `a library change that leaves the contents identical emits nothing new`() = runTest {
        val fakeRules = FakeRuleRepository()
        fakeRules.evaluatedIds = listOf(1)
        val fakeManga = FakeMangaRepository(
            initialLibrary = listOf(libraryManga(1)),
            byIds = mapOf(listOf(1L) to listOf(libraryManga(1))),
        )
        val contents = GetSmartCollectionContents(fakeRules, fakeManga)
        val collected = async { contents.subscribe(rule()).take(2).toList() }
        runCurrent()
        // Another title joined the library, but the rule still matches
        // exactly the same contents, so nothing new is emitted.
        fakeManga.libraryFlow.value = listOf(libraryManga(1), libraryManga(2))
        runCurrent()
        // The rule was re-evaluated on the library change, but the
        // identical result was suppressed, not re-emitted.
        fakeRules.evaluateCalls shouldBe 2
        collected.isCompleted shouldBe false
        collected.cancel()
    }

    @Test
    fun `an invalid rule is reported once and the library is never loaded`() = runTest {
        val fakeRules = FakeRuleRepository()
        fakeRules.evaluatedIds = listOf(1)
        val fakeManga = FakeMangaRepository(
            initialLibrary = listOf(libraryManga(1)),
            byIds = mapOf(listOf(1L) to listOf(libraryManga(1))),
        )
        val contents = GetSmartCollectionContents(fakeRules, fakeManga)
        val collected = async {
            contents.subscribe(rule(ruleJson = """{"v":1,"all":[""")).take(1).toList()
        }
        collected.await() shouldBe listOf(SmartCollectionContents.InvalidRule("Unread"))
        fakeManga.loadCalls shouldBe 0
    }
}
