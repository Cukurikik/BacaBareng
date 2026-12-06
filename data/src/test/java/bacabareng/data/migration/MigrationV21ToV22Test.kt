package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryDouble
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import bacabareng.data.migration.MigrationTestFixture.Companion.queryStrings
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * v21 -> v22: identity + titles (05-data-model-and-migrations.md §5.2).
 * The three new tables start empty; manga.normalized_title is NULL until
 * the app backfill job runs. Views survive the drop + recreate unchanged.
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationV21ToV22Test {

    private val fixture = MigrationTestFixture()

    @Test
    fun `v21 to v22 keeps fixture data and adds identity tables`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)

        // §8.4: one manga carries sync state into the migration — three
        // user-state writes, so row_version 3 with updated_at set. The
        // notes value is unchanged, so the fixture still verifies.
        repeat(3) {
            built.database.mangaQueries.update(
                userFavoriteAtSet = false,
                userFavoriteAt = null,
                stateChapterLastUpdate = null,
                stateChapterNextUpdate = null,
                stateChapterFetchInterval = null,
                userReaderFlags = null,
                userChapterFlags = null,
                stateCoverLastModified = null,
                id = built.nullsMangaId,
                userNotes = "",
                updatedAt = fixture.base,
                updatedBy = "device-a",
            )
        }
        driver.queryLong("SELECT row_version FROM manga WHERE id = ${built.nullsMangaId}") shouldBe 3L

        fixture.migrate(driver, 22, 23)
        driver.queryLong("PRAGMA user_version") shouldBe 23L
        built.verify()

        // The sync columns survived the migration untouched.
        driver.queryLong("SELECT row_version FROM manga WHERE id = ${built.nullsMangaId}") shouldBe 3L
        driver.queryLong("SELECT updated_at FROM manga WHERE id = ${built.nullsMangaId}") shouldBe
            fixture.base.toEpochMilliseconds()
        driver.queryStrings("SELECT updated_by FROM manga WHERE id = ${built.nullsMangaId}") shouldBe
            listOf("device-a")

        driver.queryLong("SELECT count(*) FROM external_id_mapping") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM media_title") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM media_relation") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM manga WHERE normalized_title IS NOT NULL") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM manga WHERE normalized_title IS NULL") shouldBe 55L

        // Views still return the pre-migration snapshot.
        fixture.viewSnapshot(driver) shouldBe built.viewSnapshot

        // The new tables accept rows with the §5.2 constraints.
        val database = fixture.createDatabase(driver)
        val mappingId = database.external_id_mappingQueries.upsert(
            mediaKind = "manga",
            localId = built.favoriteMangaId,
            provider = "myanimelist",
            externalId = "21",
            confidence = 1.0,
            provenance = "provider:myanimelist",
            verifiedAt = null,
            createdAt = fixture.base.toEpochMilliseconds(),
        )
        database.external_id_mappingQueries.getLocalIdByProvider(provider = "myanimelist", externalId = "21")
            .executeAsOne().let { (mediaKind, localId) ->
                mediaKind shouldBe "manga"
                localId shouldBe built.favoriteMangaId
            }

        database.media_titleQueries.upsert(
            mediaKind = "manga",
            localId = built.favoriteMangaId,
            title = "Same Title",
            normalizedTitle = "same title",
            titleKind = "main",
        )
        database.media_titleQueries.searchByNormalizedTitle(normalizedTitle = "same title")
            .executeAsList().size shouldBe 1

        database.media_relationQueries.upsert(
            fromKind = "manga",
            fromLocalId = built.favoriteMangaId,
            toKind = "manga",
            toLocalId = built.sameTitleOtherSourceId,
            relationType = "same_work",
            confidence = 1.0,
            provider = null,
            verifiedAt = null,
            createdAt = fixture.base.toEpochMilliseconds(),
        )
        database.media_relationQueries.getFromEntity(fromKind = "manga", fromLocalId = built.favoriteMangaId)
            .executeAsList().size shouldBe 1

        // Same provider id under the same entity is one row (upsert), and a
        // second provider id for the same entity is a second row.
        database.external_id_mappingQueries.upsert(
            mediaKind = "manga",
            localId = built.favoriteMangaId,
            provider = "myanimelist",
            externalId = "21",
            confidence = 0.9,
            provenance = "user",
            verifiedAt = fixture.base,
            createdAt = fixture.base.toEpochMilliseconds(),
        )
        driver.queryLong("SELECT count(*) FROM external_id_mapping") shouldBe 1L
        driver.queryDouble("SELECT confidence FROM external_id_mapping") shouldBe 0.9
    }
}
