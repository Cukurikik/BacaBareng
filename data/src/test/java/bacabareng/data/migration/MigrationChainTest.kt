package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Full chain 20 -> 25 in one step and step by step (§8.4). Both paths
 * must land on user_version 26 with the same fixture data intact.
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationChainTest {

    private val fixture = MigrationTestFixture()

    @Test
    fun `migrate 20 to 25 in one step`() = runTest {
        val built = fixture.buildV20()
        fixture.migrate(built.driver, 21, 26)
        built.driver.queryLong("PRAGMA user_version") shouldBe 26L
        built.verify()
    }

    @Test
    fun `migrate 20 to 25 step by step`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        driver.queryLong("PRAGMA user_version") shouldBe 22L
        fixture.migrate(driver, 22, 23)
        driver.queryLong("PRAGMA user_version") shouldBe 23L
        fixture.migrate(driver, 23, 24)
        driver.queryLong("PRAGMA user_version") shouldBe 24L
        fixture.migrate(driver, 24, 25)
        driver.queryLong("PRAGMA user_version") shouldBe 25L
        fixture.migrate(driver, 25, 26)
        driver.queryLong("PRAGMA user_version") shouldBe 26L
        built.verify()
    }
}
