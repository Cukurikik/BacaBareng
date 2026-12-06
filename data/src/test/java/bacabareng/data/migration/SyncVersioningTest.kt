package bacabareng.data.migration

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * Kontrak §4.7 di level query: mutasi user-state menaikkan row_version +1
 * dan menulis updated_at/updated_by dalam pernyataan yang sama; refresh
 * metadata TIDAK menaikkan row_version; op_id deterministik unik.
 */
@Execution(ExecutionMode.CONCURRENT)
class SyncVersioningTest {

    private val fixture = MigrationTestFixture()
    private val now = Instant.parse("2024-06-02T00:00:00Z")

    @Test
    fun `manga user-state update bumps version, metadata-only update does not`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        val database = built.database

        built.rowVersion(driver, "manga", built.favoriteMangaId).first shouldBe 0L

        database.mangaQueries.update(
            userFavoriteAtSet = false,
            userFavoriteAt = null,
            stateChapterLastUpdate = now,
            stateChapterNextUpdate = null,
            stateChapterFetchInterval = null,
            userReaderFlags = null,
            userChapterFlags = null,
            stateCoverLastModified = null,
            id = built.favoriteMangaId,
            userNotes = null,
            updatedAt = now,
            updatedBy = null,
        )
        built.rowVersion(driver, "manga", built.favoriteMangaId).let { (version, updatedAt) ->
            version shouldBe 0L
            updatedAt shouldBe null
        }

        database.mangaQueries.update(
            userFavoriteAtSet = false,
            userFavoriteAt = null,
            stateChapterLastUpdate = null,
            stateChapterNextUpdate = null,
            stateChapterFetchInterval = null,
            userReaderFlags = null,
            userChapterFlags = null,
            stateCoverLastModified = null,
            id = built.favoriteMangaId,
            userNotes = "catatan baru",
            updatedAt = now,
            updatedBy = "device-a",
        )
        built.rowVersion(driver, "manga", built.favoriteMangaId).let { (version, updatedAt, updatedBy) ->
            version shouldBe 1L
            updatedAt shouldBe now.toEpochMilliseconds()
            updatedBy shouldBe "device-a"
        }
    }

    @Test
    fun `chapter user-state update bumps version, date-fetch-only update does not`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        val database = built.database

        database.chapterQueries.update(
            userRead = null,
            userBookmark = null,
            userLastPageRead = null,
            stateDateFetch = now,
            id = built.firstChapterId,
            updatedAt = now,
            updatedBy = null,
        )
        built.rowVersion(driver, "chapter", built.firstChapterId).first shouldBe 0L

        database.chapterQueries.update(
            userRead = false,
            userBookmark = null,
            userLastPageRead = null,
            stateDateFetch = null,
            id = built.firstChapterId,
            updatedAt = now,
            updatedBy = "device-a",
        )
        built.rowVersion(driver, "chapter", built.firstChapterId).first shouldBe 1L
    }

    @Test
    fun `history upsert starts at version 1 and accumulates duration on conflict`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        val database = built.database

        // A fresh history row is a user event: version 1.
        database.historyQueries.upsert(
            chapterId = built.readChapterId,
            readAt = now,
            readDuration = 3_000,
            updatedAt = now,
            updatedBy = null,
        )
        built.rowVersion(driver, "history", built.readChapterId, idColumn = "chapter_id").let { (version, _) ->
            version shouldBe 1L
        }
        driver.queryLong(
            "SELECT read_duration FROM history WHERE chapter_id = ${built.readChapterId}",
        ) shouldBe 3_000L

        database.historyQueries.upsert(
            chapterId = built.readChapterId,
            readAt = now,
            readDuration = 2_000,
            updatedAt = now,
            updatedBy = null,
        )
        built.rowVersion(driver, "history", built.readChapterId, idColumn = "chapter_id").let { (version, _) ->
            version shouldBe 2L
        }
        driver.queryLong(
            "SELECT read_duration FROM history WHERE chapter_id = ${built.readChapterId}",
        ) shouldBe 5_000L
    }

    @Test
    fun `tracker upsert starts at version 1 and bumps on conflict`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        val database = built.database

        database.manga_trackQueries.upsert(
            mangaId = built.favoriteMangaId,
            trackerId = 7,
            remoteId = 99,
            remoteUrl = "https://example.com/track/99",
            libraryId = null,
            title = "Same Title",
            lastChapterRead = 2.0,
            totalChapters = 12,
            status = 1,
            score = 7.0,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = now,
            updatedBy = null,
        )
        val trackId = driver.queryLong(
            "SELECT id FROM manga_track WHERE manga_id = ${built.favoriteMangaId} AND tracker_id = 7",
        )
        built.rowVersion(driver, "manga_track", trackId).first shouldBe 1L

        database.manga_trackQueries.upsert(
            mangaId = built.favoriteMangaId,
            trackerId = 7,
            remoteId = 99,
            remoteUrl = "https://example.com/track/99",
            libraryId = null,
            title = "Same Title",
            lastChapterRead = 3.0,
            totalChapters = 12,
            status = 1,
            score = 7.0,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = now,
            updatedBy = null,
        )
        built.rowVersion(driver, "manga_track", trackId).first shouldBe 2L
    }

    @Test
    fun `duplicate op_id is rejected by the unique constraint`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)

        driver.execute(
            null,
            "INSERT INTO sync_outbox(op_id, entity_kind, entity_id, op_type, payload_json, " +
                "base_row_version, created_at, device_id) " +
                "VALUES ('device-a:manga:1:1', 'manga', 1, 'upsert', '{}', 0, 0, 'device-a')",
            0,
        )
        val thrown = assertThrows<Exception> {
            driver.execute(
                null,
                "INSERT INTO sync_outbox(op_id, entity_kind, entity_id, op_type, payload_json, " +
                    "base_row_version, created_at, device_id) " +
                    "VALUES ('device-a:manga:1:1', 'manga', 1, 'upsert', '{}', 0, 0, 'device-a')",
                0,
            )
        }
        thrown.message.orEmpty() shouldContain "UNIQUE"
    }

    @Test
    fun `resetting history bumps version and clears read_at`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        val database = built.database

        val historyId = driver.queryLong(
            "SELECT id FROM history WHERE chapter_id = ${built.firstChapterId}",
        )
        database.historyQueries.resetHistoryById(updatedAt = now, updatedBy = "device-a", id = historyId)
        built.rowVersion(driver, "history", historyId).let { (version, updatedAt, updatedBy) ->
            version shouldBe 1L
            updatedAt shouldBe now.toEpochMilliseconds()
            updatedBy shouldBe "device-a"
        }
        driver.queryLong("SELECT count(*) FROM history WHERE id = $historyId AND read_at IS NULL") shouldBe 1L
    }

    private fun MigrationTestFixture.V20Fixture.rowVersion(
        driver: SqlDriver,
        table: String,
        id: Long,
        idColumn: String = "id",
    ): Triple<Long, Long?, String?> {
        // Table and column names come from a fixed allowlist in this test file,
        // never from user input.
        require(table in setOf("manga", "chapter", "history", "manga_track"))
        require(idColumn in setOf("id", "chapter_id"))
        return driver.executeQuery(
            null,
            "SELECT row_version, updated_at, updated_by FROM $table WHERE $idColumn = ?",
            { cursor ->
                check(cursor.next().value) { "No row in $table for id $id" }
                QueryResult.Value(Triple(cursor.getLong(0) ?: 0L, cursor.getLong(1), cursor.getString(2)))
            },
            1,
        ) { bindLong(0, id) }.value
    }
}
