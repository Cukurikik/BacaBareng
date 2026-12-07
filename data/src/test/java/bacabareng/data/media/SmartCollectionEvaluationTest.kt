package bacabareng.data.media

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import bacabareng.data.migration.MigrationTestFixture.Companion.queryStrings
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import com.bacabareng.app.source.model.UpdateStrategy
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * F03 rule evaluation in SQL (05 §4.8, 02 F03): every predicate runs as one
 * indexed query returning manga ids; the repository only intersects/unions
 * those id sets. The fixture library is two manga: the favorite manga
 * (source 1, status ongoing, chapters 1 read + 1 unread in progress + 1
 * unread from an excluded scanlator) and the same-title manga from source 2
 * (favorite, no chapters). Genre rows come from manga_genre, never from the
 * serialized remote_genre list.
 */
@Execution(ExecutionMode.CONCURRENT)
class SmartCollectionEvaluationTest {

    private val fixture = MigrationTestFixture()

    private suspend fun setup(): Setup {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        fixture.migrate(driver, 22, 23)
        fixture.migrate(driver, 23, 24)
        fixture.migrate(driver, 24, 25)
        fixture.migrate(driver, 25, 26)
        val database = fixture.createDatabase(driver)
        val writer = SyncOutboxWriter(database, SyncDeviceIdProvider { "device-a" })
        return Setup(built, driver, database, CollectionRuleRepositoryImpl(database, writer))
    }

    private class Setup(
        val built: MigrationTestFixture.V20Fixture,
        val driver: app.cash.sqldelight.db.SqlDriver,
        val database: Database,
        val repository: CollectionRuleRepositoryImpl,
    )

    private fun Database.insertLibraryManga(
        sourceId: Long,
        url: String,
        title: String,
        status: Long,
    ): Long {
        return mangaQueries.insertReturningId(
            sourceId = sourceId,
            remoteUrl = url,
            remoteTitle = title,
            remoteAuthor = null,
            remoteArtist = null,
            remoteDescription = null,
            remoteGenre = null,
            remoteStatus = status,
            remoteCover = null,
            remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
            remoteMemo = JsonObject(emptyMap()),
            userFavoriteAt = fixture.base,
            userNotes = "",
            userReaderFlags = 0,
            userChapterFlags = 0,
            stateChapterLastUpdate = null,
            stateChapterNextUpdate = null,
            stateChapterFetchInterval = 0,
            stateCoverLastModified = null,
            stateInitialized = true,
        ).executeAsOne()
    }

    private fun Database.insertChapter(
        mangaId: Long,
        url: String,
        scanlator: String?,
        read: Boolean,
    ) {
        chapterQueries.insertReturningId(
            mangaId = mangaId,
            remoteUrl = url,
            remoteName = url.substringAfterLast('/'),
            remoteScanlator = scanlator,
            remoteChapterNumber = 1.0,
            remoteDateUpload = fixture.base,
            remoteOrder = 1,
            remoteMemo = JsonObject(emptyMap()),
            userRead = read,
            userBookmark = false,
            userLastPageRead = 0,
            stateDateFetch = fixture.base,
        ).executeAsOne()
    }

    @Test
    fun `status and source predicates match only library manga`() = runTest {
        val setup = setup()
        val now = fixture.base
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"status","op":"=","value":1}]}""",
            now,
        ) shouldContainExactlyInAnyOrder
            listOf(setup.built.favoriteMangaId, setup.built.sameTitleOtherSourceId)
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"status","op":"=","value":2}]}""",
            now,
        ) shouldBe emptyList()
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"source","op":"=","value":1}]}""",
            now,
        ) shouldBe listOf(setup.built.favoriteMangaId)
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"source","op":"=","value":2}]}""",
            now,
        ) shouldBe listOf(setup.built.sameTitleOtherSourceId)
    }

    @Test
    fun `a rule pointing at a deleted or unknown source never crashes`() = runTest {
        val setup = setup()
        val now = fixture.base
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"source","op":"=","value":999}]}""",
            now,
        ) shouldBe emptyList()
        // Deleting the source row does not delete its library manga, so the
        // rule keeps matching them; the point is evaluation still runs.
        setup.driver.execute(null, "DELETE FROM source WHERE id = 2", 0)
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"source","op":"=","value":2}]}""",
            now,
        ) shouldBe listOf(setup.built.sameTitleOtherSourceId)
    }

    @Test
    fun `genre reads manga_genre rows, not the serialized remote_genre list`() = runTest {
        val setup = setup()
        val now = fixture.base
        with(setup.database) {
            manga_genreQueries.insert(mangaId = setup.built.favoriteMangaId, genre = "Action")
            manga_genreQueries.insert(mangaId = setup.built.favoriteMangaId, genre = "Drama")
            manga_genreQueries.insert(mangaId = setup.built.nonLibraryReadId, genre = "Action")
        }
        // The same-title manga carries remote_genre ["Action"] but no
        // manga_genre row, so it must not match: SQL cannot filter the
        // serialized list, and the rule must not pretend otherwise.
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"genre","op":"=","value":"Action"}]}""",
            now,
        ) shouldBe listOf(setup.built.favoriteMangaId)
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"genre","op":"=","value":"Drama"}]}""",
            now,
        ) shouldBe listOf(setup.built.favoriteMangaId)
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"genre","op":"=","value":"Comedy"}]}""",
            now,
        ) shouldBe emptyList()
    }

    @Test
    fun `favorite true is the whole library and favorite false is empty`() = runTest {
        val setup = setup()
        val now = fixture.base
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"favorite","op":"=","value":true}]}""",
            now,
        ) shouldContainExactlyInAnyOrder
            listOf(setup.built.favoriteMangaId, setup.built.sameTitleOtherSourceId)
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"favorite","op":"=","value":false}]}""",
            now,
        ) shouldBe emptyList()
    }

    @Test
    fun `unread counts only non-excluded unread chapters`() = runTest {
        val setup = setup()
        val now = fixture.base
        val excludedOnlyId = setup.database.insertLibraryManga(
            sourceId = 1,
            url = "https://example.com/excluded-only",
            title = "Excluded Only",
            status = 1,
        )
        with(setup.database) {
            insertChapter(excludedOnlyId, "https://example.com/excluded-only/1", "Scanlator X", false)
            insertChapter(excludedOnlyId, "https://example.com/excluded-only/2", "Scanlator X", false)
            excluded_scanlatorQueries.insert(mangaId = excludedOnlyId, scanlator = "Scanlator X")
        }
        val fullyReadId = setup.database.insertLibraryManga(
            sourceId = 1,
            url = "https://example.com/fully-read",
            title = "Fully Read",
            status = 2,
        )
        setup.database.insertChapter(fullyReadId, "https://example.com/fully-read/1", null, true)
        setup.database.insertChapter(fullyReadId, "https://example.com/fully-read/2", null, true)

        // The favorite manga has one unread in-progress chapter; its other
        // unread chapter is from the excluded scanlator and does not count.
        // The excluded-only manga has no countable unread chapter at all.
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"unread","op":">","value":0}]}""",
            now,
        ) shouldBe listOf(setup.built.favoriteMangaId)
        // unread = 0 means "no countable unread chapter", which includes a
        // manga with no chapters and one whose unread chapters are excluded.
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"unread","op":"=","value":0}]}""",
            now,
        ) shouldContainExactlyInAnyOrder
            listOf(setup.built.sameTitleOtherSourceId, excludedOnlyId, fullyReadId)
    }

    @Test
    fun `unread matches libraryView totalCount greater than readCount`() = runTest {
        val setup = setup()
        val now = fixture.base
        val fromView = setup.driver.queryStrings(
            "SELECT id FROM libraryView WHERE totalCount > readCount",
        ).map { it.toLong() }
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"unread","op":">","value":0}]}""",
            now,
        ) shouldContainExactlyInAnyOrder fromView
    }

    @Test
    fun `updated recently uses chapter fetch time`() = runTest {
        val setup = setup()
        // Fixture chapters were fetched at base (2024-06-01); "now" is ten days later.
        val now = Instant.parse("2024-06-11T00:00:00Z")
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"updated_recently","op":"<=","value":7}]}""",
            now,
        ) shouldBe emptyList()
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"updated_recently","op":"<=","value":30}]}""",
            now,
        ) shouldBe listOf(setup.built.favoriteMangaId)
    }

    @Test
    fun `all intersects, any unions, an empty rule is the whole library`() = runTest {
        val setup = setup()
        val now = fixture.base
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"status","op":"=","value":1},""" +
                """{"field":"source","op":"=","value":2}]}""",
            now,
        ) shouldBe listOf(setup.built.sameTitleOtherSourceId)
        setup.repository.evaluateJson(
            """{"v":1,"any":[{"field":"source","op":"=","value":2},""" +
                """{"field":"status","op":"=","value":2}]}""",
            now,
        ) shouldBe listOf(setup.built.sameTitleOtherSourceId)
        setup.repository.evaluateJson("""{"v":1}""", now) shouldContainExactlyInAnyOrder
            listOf(setup.built.favoriteMangaId, setup.built.sameTitleOtherSourceId)
    }

    @Test
    fun `an invalid rule evaluates to empty, never to a crash`() = runTest {
        val setup = setup()
        val now = fixture.base
        setup.repository.evaluateJson("""{"v":1,"all":[""", now) shouldBe emptyList()
        setup.repository.evaluateJson("""{"v":2,"all":[]}""", now) shouldBe emptyList()
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"score","op":"=","value":8}]}""",
            now,
        ) shouldBe emptyList()
    }

    @Test
    fun `evaluation never writes manga_category`() = runTest {
        val setup = setup()
        val now = fixture.base
        setup.driver.queryLong("SELECT count(*) FROM manga_category") shouldBe 2L
        setup.repository.evaluateJson("""{"v":1}""", now)
        setup.repository.evaluateJson(
            """{"v":1,"all":[{"field":"unread","op":">","value":0}]}""",
            now,
        )
        setup.driver.queryLong("SELECT count(*) FROM manga_category") shouldBe 2L
        setup.database.categoryQueries.getCategoriesByMangaId(setup.built.favoriteMangaId)
            .executeAsList().size shouldBe 2
    }

    @Test
    fun `update bumps row_version and getById reflects the edit`() = runTest {
        val setup = setup()
        val ruleId = setup.repository.insert(
            name = "Draft",
            mediaKind = "manga",
            ruleJson = """{"v":1,"all":[]}""",
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = 1,
            createdAt = fixture.base,
        )
        setup.repository.getById(ruleId)?.let { rule ->
            rule.name shouldBe "Draft"
            rule.rowVersion shouldBe 1L
        } ?: error("inserted rule not found")
        setup.repository.update(
            id = ruleId,
            name = "Unread Action",
            mediaKind = "manga",
            ruleJson = """{"v":1,"all":[{"field":"unread","op":">","value":0}]}""",
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = 0,
            updatedAt = fixture.base,
        )
        setup.repository.getById(ruleId)?.let { rule ->
            rule.name shouldBe "Unread Action"
            rule.ruleJson shouldBe """{"v":1,"all":[{"field":"unread","op":">","value":0}]}"""
            rule.rowVersion shouldBe 2L
        } ?: error("updated rule not found")
    }
}
