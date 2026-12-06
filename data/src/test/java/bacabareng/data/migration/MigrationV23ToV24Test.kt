package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * v23 -> v24: collections, enrichment, availability, activity, genre,
 * reading profiles (05-data-model-and-migrations.md §5.4). All seven
 * tables start empty; manga_genre is empty until the app backfill job
 * runs; no legacy table changes; no view touch.
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationV23ToV24Test {

    private val fixture = MigrationTestFixture()

    @Test
    fun `v23 to v24 keeps fixture data and adds empty v24 tables`() {
        val built = fixture.buildV20()
        val driver = built.driver
        Database.Schema.migrate(driver, 20, 24)
        driver.queryLong("PRAGMA user_version") shouldBe 24L
        built.verify()

        listOf(
            "collection_rule", "media_enrichment", "media_availability",
            "activity_event", "manga_genre", "reading_profile", "media_profile",
        ).forEach { table ->
            driver.queryLong("SELECT count(*) FROM $table") shouldBe 0L
        }

        val database = fixture.createDatabase(driver)

        // A collection rule round-trips.
        val ruleId = database.collection_ruleQueries.insertReturningId(
            name = "Action in library",
            mediaKind = "manga",
            ruleJson = """{"genre":"Action","inLibrary":true}""",
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = 0,
            createdAt = fixture.base,
            updatedAt = null,
            updatedBy = null,
        ).executeAsOne()
        database.collection_ruleQueries.getById(id = ruleId).executeAsOne().let { rule ->
            rule.name shouldBe "Action in library"
            rule.row_version shouldBe 1L
        }

        // Enrichment upsert is idempotent on (entity, field, provider).
        repeat(2) {
            database.media_enrichmentQueries.upsert(
                mediaKind = "manga",
                localId = built.favoriteMangaId,
                fieldName = "score",
                fieldValue = "8.4",
                provider = "kitsu",
                fetchedAt = fixture.base,
                ttlSeconds = 86_400,
                isUserLocked = false,
            )
        }
        driver.queryLong("SELECT count(*) FROM media_enrichment") shouldBe 1L

        // Activity dedup: the same sync_op_id is one row. The second
        // insert hits ON CONFLICT(sync_op_id) DO NOTHING and returns no
        // row, so this needs executeAsOneOrNull, not executeAsOne.
        repeat(2) {
            database.activity_eventQueries.insertReturningId(
                eventType = "read_chapter",
                mediaKind = "manga",
                localId = built.favoriteMangaId,
                detailJson = """{"chapterId":${built.firstChapterId}}""",
                occurredAt = fixture.base,
                deviceId = "device-1",
                syncOpId = "device-1:activity:1",
            ).executeAsOneOrNull()
        }
        driver.queryLong("SELECT count(*) FROM activity_event") shouldBe 1L

        // manga_genre is a plain set: duplicate insert is a no-op.
        database.manga_genreQueries.insert(mangaId = built.favoriteMangaId, genre = "Action")
        database.manga_genreQueries.insert(mangaId = built.favoriteMangaId, genre = "Action")
        database.manga_genreQueries.insert(mangaId = built.favoriteMangaId, genre = "Drama")
        database.manga_genreQueries.getByMangaId(mangaId = built.favoriteMangaId).executeAsList() shouldBe
            listOf("Action", "Drama")

        // A profile + one assignment; deleting the profile cascades.
        val profileId = database.reading_profileQueries.insertReturningId(
            name = "Night",
            settingsJson = """{"theme":"dark"}""",
            isDefault = false,
            createdAt = fixture.base,
            updatedAt = null,
            updatedBy = null,
        ).executeAsOne()
        database.media_profileQueries.upsert(
            mediaKind = "manga",
            localId = built.favoriteMangaId,
            profileId = profileId,
        )
        database.media_profileQueries.getByEntity(mediaKind = "manga", localId = built.favoriteMangaId)
            .executeAsOne() shouldBe profileId
        database.reading_profileQueries.deleteById(id = profileId)
        driver.queryLong("SELECT count(*) FROM media_profile") shouldBe 0L

        built.verify()
    }
}
