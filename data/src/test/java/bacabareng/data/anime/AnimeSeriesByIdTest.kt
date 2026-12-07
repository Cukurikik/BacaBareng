package bacabareng.data.anime

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Pins the missing-series contract of [AnimeRepositoryImpl.getSeriesById]
 * against real SQLDelight: a row that is not there throws
 * [NoSuchElementException], never the [NullPointerException] that
 * `awaitAsOne()` throws on an empty result — the episode screen catches
 * only [NoSuchElementException] for its NotFound branch, so the
 * production exception type is what decides between that screen and a
 * crash.
 */
@Execution(ExecutionMode.CONCURRENT)
class AnimeSeriesByIdTest {

    private val fixture = MigrationTestFixture()

    private fun writer(database: Database) = SyncOutboxWriter(database, SyncDeviceIdProvider { "device-a" })

    private suspend fun v24Database(): Database {
        val built = fixture.buildV20()
        fixture.migrate(built.driver, 21, 25)
        return fixture.createDatabase(built.driver)
    }

    @Test
    fun `getSeriesById on a missing id throws NoSuchElementException, not NullPointerException`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))

        assertThrows<NoSuchElementException> { anime.getSeriesById(999L) }
    }
}
