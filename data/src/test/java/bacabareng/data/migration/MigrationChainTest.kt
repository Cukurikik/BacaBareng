package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Full chain 20 -> 24 in one step and step by step (§8.4). Both paths
 * must land on user_version 24 with the same fixture data intact.
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationChainTest {

    private val fixture = MigrationTestFixture()

    @Test
    fun `migrate 20 to 24 in one step`() {
        val built = fixture.buildV20()
        Database.Schema.migrate(built.driver, 20, 24)
        built.driver.queryLong("PRAGMA user_version") shouldBe 24L
        built.verify()
    }

    @Test
    fun `migrate 20 to 24 step by step`() {
        val built = fixture.buildV20()
        val driver = built.driver
        Database.Schema.migrate(driver, 20, 21)
        driver.queryLong("PRAGMA user_version") shouldBe 21L
        Database.Schema.migrate(driver, 21, 22)
        driver.queryLong("PRAGMA user_version") shouldBe 22L
        Database.Schema.migrate(driver, 22, 23)
        driver.queryLong("PRAGMA user_version") shouldBe 23L
        Database.Schema.migrate(driver, 23, 24)
        driver.queryLong("PRAGMA user_version") shouldBe 24L
        built.verify()
    }
}
