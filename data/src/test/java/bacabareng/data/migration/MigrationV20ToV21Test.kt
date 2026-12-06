package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import bacabareng.data.migration.MigrationTestFixture.Companion.queryStrings
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Gate Stage 3 (§8.4): v20 → v21 in one step. Written BEFORE 21.sqm —
 * this test is red until the migration lands, by design ("tidak ada test,
 * tidak ada merge").
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationV20ToV21Test {

    private val fixture = MigrationTestFixture()

    @Test
    fun `migrates v20 to v21 keeping every fixture row intact`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver

        fixture.migrate(driver, 21, 22)

        driver.queryLong("PRAGMA user_version") shouldBe 22L
        built.verify()
    }

    @Test
    fun `new sync columns backfill as unknown, never as migration time`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver

        fixture.migrate(driver, 21, 22)

        // §4.7.1: row_version = 0, updated_at/updated_by = NULL for old rows.
        // NULL means "unknown", not "changed at migration time".
        driver.queryLong("SELECT count(*) FROM manga WHERE row_version != 0") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM manga WHERE updated_at IS NOT NULL") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM manga WHERE updated_by IS NOT NULL") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM chapter WHERE row_version != 0") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM chapter WHERE updated_at IS NOT NULL") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM history WHERE row_version != 0") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM history WHERE updated_at IS NOT NULL") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM manga_track WHERE row_version != 0") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM manga_track WHERE updated_at IS NOT NULL") shouldBe 0L
    }

    @Test
    fun `sync plumbing tables exist and start empty`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver

        fixture.migrate(driver, 21, 22)

        driver.queryLong("SELECT count(*) FROM sync_outbox") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM sync_applied_op") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM sync_state") shouldBe 0L

        // An op_id written twice is a duplicate delivery, not a second op.
        driver.execute(
            null,
            "INSERT INTO sync_outbox(op_id, entity_kind, entity_id, op_type, payload_json, base_row_version, created_at, device_id) VALUES ('dev:manga:1:1', 'manga', 1, 'upsert', '{}', 0, 0, 'dev')",
            0,
        )
        driver.queryLong("SELECT count(*) FROM sync_outbox") shouldBe 1L
    }

    @Test
    fun `all three views exist and return the same rows as before migration`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        val before = built.viewSnapshot

        fixture.migrate(driver, 21, 22)

        val tables = driver.queryStrings(
            "SELECT name FROM sqlite_master WHERE type = 'view' ORDER BY name",
        )
        tables shouldContain "libraryView"
        tables shouldContain "updatesView"
        tables shouldContain "historyView"
        fixture.viewSnapshot(driver) shouldBe before
    }
}
