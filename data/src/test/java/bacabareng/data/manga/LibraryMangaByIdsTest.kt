package bacabareng.data.manga

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * F03 contents loading (05 §4.8): the manga for the ids a rule matched in
 * SQL are loaded by id from `libraryView` — the whole library is never
 * read to be filtered in memory. An empty id list returns empty instead of
 * producing an invalid `IN ()`, and ids outside the library (unknown, or
 * read but not in the library) simply do not come back.
 */
@Execution(ExecutionMode.CONCURRENT)
class LibraryMangaByIdsTest {

    private val fixture = MigrationTestFixture()

    private suspend fun setup(): Setup {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        fixture.migrate(driver, 22, 23)
        fixture.migrate(driver, 23, 24)
        fixture.migrate(driver, 24, 25)
        fixture.migrate(driver, 25, 26)
        val database = fixture.createDatabase(driver)
        val writer = SyncOutboxWriter(database, SyncDeviceIdProvider { "device-a" })
        return Setup(built, database, MangaRepositoryImpl(database, writer))
    }

    private class Setup(
        val built: MigrationTestFixture.V20Fixture,
        val database: Database,
        val repository: MangaRepositoryImpl,
    )

    @Test
    fun `returns exactly the requested library manga with their counts`() = runTest {
        val setup = setup()
        val items = setup.repository.getLibraryMangaByIds(
            listOf(setup.built.sameTitleOtherSourceId, setup.built.favoriteMangaId),
        )
        items.map { it.manga.id } shouldContainExactlyInAnyOrder
            listOf(setup.built.favoriteMangaId, setup.built.sameTitleOtherSourceId)
        val favorite = items.first { it.manga.id == setup.built.favoriteMangaId }
        // The fixture favorite manga has 3 chapters, but the one from the
        // excluded scanlator does not count in libraryView.
        favorite.totalChapters shouldBe 2
        favorite.readCount shouldBe 1
        favorite.unreadCount shouldBe 1
    }

    @Test
    fun `unknown and non-library ids do not come back`() = runTest {
        val setup = setup()
        setup.repository.getLibraryMangaByIds(
            listOf(999, setup.built.nonLibraryReadId),
        ) shouldBe emptyList()
        setup.repository.getLibraryMangaByIds(
            listOf(setup.built.favoriteMangaId, setup.built.nonLibraryReadId),
        ).map { it.manga.id } shouldContainExactly listOf(setup.built.favoriteMangaId)
    }

    @Test
    fun `an empty id list returns empty`() = runTest {
        val setup = setup()
        setup.repository.getLibraryMangaByIds(emptyList()) shouldBe emptyList()
    }
}
