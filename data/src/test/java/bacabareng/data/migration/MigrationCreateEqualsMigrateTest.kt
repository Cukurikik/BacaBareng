package bacabareng.data.migration

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import bacabareng.data.migration.MigrationTestFixture.Companion.queryStrings
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * create == migrate (§8.4): a fresh v25 database built from the .sq files
 * must have the same tables, columns, indexes, views and triggers as a
 * v20 database migrated to v25. Columns are compared through PRAGMA
 * table_info (raw CREATE text differs cosmetically: ALTER TABLE appends
 * columns on one line, CREATE lists them one per line).
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationCreateEqualsMigrateTest {

    private val fixture = MigrationTestFixture()

    @Test
    fun `create v25 equals migrate 20 to 25`() = runTest {
        val created = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        Database.Schema.create(created).await()
        val migrated = fixture.buildV20().driver
        fixture.migrate(migrated, 21, 26)

        snapshot(created) shouldBe snapshot(migrated)
    }

    private fun snapshot(driver: app.cash.sqldelight.db.SqlDriver): Map<String, String> {
        val objects = driver.queryStrings(
            "SELECT type || ':' || name FROM sqlite_master WHERE name NOT LIKE 'sqlite_%' ORDER BY type, name",
        )
        return objects.associateWith { name ->
            val (type, objectName) = name.split(":", limit = 2)
            when (type) {
                "table", "view" -> driver.queryStrings(
                    "SELECT name || ':' || type || ':' || coalesce(\"notnull\", 0) || ':' || " +
                        "coalesce(dflt_value, '') || ':' || pk FROM pragma_table_info('$objectName')",
                ).sorted().joinToString("\n")
                "index" -> driver.queryStrings(
                    "SELECT name FROM pragma_index_info('$objectName')",
                ).sorted().joinToString(",") + "|" +
                    driver.queryStrings(
                        "SELECT sql FROM sqlite_master WHERE name = '$objectName'",
                    ).singleOrNull().orEmpty()
                "trigger" -> driver.queryStrings(
                    "SELECT sql FROM sqlite_master WHERE name = '$objectName'",
                ).singleOrNull().orEmpty()
                else -> ""
            }
        }
    }
}
