package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Migration failure behaviour (§8.6). SQLDelight runs each migration in a
 * transaction, so a failing step must leave the database at the previous
 * version with its data intact — no half-migrated schema.
 *
 * Honest limit: what a unit test can prove is the transaction guarantee
 * itself (a body that throws rolls back completely) plus that re-running
 * migrate() on an already-migrated database is a no-op. A mid-file
 * failure inside a real .sqm is covered by the same transaction
 * guarantee, which only CI can exercise against the generated code.
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationFailureTest {

    private val fixture = MigrationTestFixture()

    @Test
    fun `a transaction that throws rolls back completely`() {
        val built = fixture.buildV20()
        val driver = built.driver
        val database = built.database

        runCatching {
            database.transaction {
                categoryQueries.insert(name = "Temp Category", flags = 0)
                error("simulated failure mid-transaction")
            }
        }.isFailure shouldBe true

        driver.queryLong("SELECT count(*) FROM category WHERE name = 'Temp Category'") shouldBe 0L
        driver.queryLong("PRAGMA user_version") shouldBe 20L
        built.verify()
    }

    @Test
    fun `migrating to the current version is a no-op`() {
        val built = fixture.buildV20()
        val driver = built.driver
        Database.Schema.migrate(driver, 20, 24)
        driver.queryLong("PRAGMA user_version") shouldBe 24L
        Database.Schema.migrate(driver, 24, 24)
        driver.queryLong("PRAGMA user_version") shouldBe 24L
        built.verify()
    }
}
