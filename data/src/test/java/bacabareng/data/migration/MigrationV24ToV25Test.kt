package bacabareng.data.migration

import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import bacabareng.data.migration.MigrationTestFixture.Companion.queryStrings
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * v24 -> v25: F03 Smart Collections evaluation indexes (05 §4.8, 02 F03).
 * The v25 migration adds three indexes only. `collection_rule` itself is
 * unchanged: the v24 table already is the smart-collection store, so there
 * is no new table to fill and no rule to backfill. Manual categories and
 * existing rules must survive the step untouched.
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationV24ToV25Test {

    private val fixture = MigrationTestFixture()

    @Test
    fun `v24 to v25 keeps fixture data and adds evaluation indexes`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        fixture.migrate(driver, 22, 23)
        fixture.migrate(driver, 23, 24)
        fixture.migrate(driver, 24, 25)
        fixture.migrate(driver, 25, 26)
        driver.queryLong("PRAGMA user_version") shouldBe 26L
        built.verify()

        driver.queryStrings(
            "SELECT name FROM sqlite_master WHERE type = 'index' AND name IN (" +
                "'manga_source_id_index', 'manga_library_status_index', 'chapter_manga_unread_index')",
        ) shouldContainExactlyInAnyOrder listOf(
            "manga_source_id_index",
            "manga_library_status_index",
            "chapter_manga_unread_index",
        )

        // Manual categories are untouched: still two links on the favorite manga.
        driver.queryLong("SELECT count(*) FROM manga_category") shouldBe 2L

        // A collection rule round-trips at v25 with the v1 rule JSON.
        val database = fixture.createDatabase(driver)
        val ruleId = database.collection_ruleQueries.insertReturningId(
            name = "Unread Action",
            mediaKind = "manga",
            ruleJson = """{"v":1,"all":[{"field":"genre","op":"=","value":"Action"}]}""",
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = 0,
            createdAt = fixture.base,
            updatedAt = null,
            updatedBy = null,
        ).executeAsOne()
        database.collection_ruleQueries.getById(id = ruleId).executeAsOne().let { rule ->
            rule.name shouldBe "Unread Action"
            rule.row_version shouldBe 1L
        }

        // The new indexes serve the evaluation queries on the migrated schema.
        database.collection_rule_evaluationQueries.getMangaIdsByStatus(status = 1).executeAsList()
            .shouldContainExactlyInAnyOrder(
                listOf(built.favoriteMangaId, built.sameTitleOtherSourceId),
            )
        database.collection_rule_evaluationQueries.getMangaIdsBySource(sourceId = 1).executeAsList() shouldBe
            listOf(built.favoriteMangaId)

        built.verify()
    }
}
