package bacabareng.data.manga

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import com.bacabareng.app.source.model.UpdateStrategy
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * F09 duplicate detection (Stage 0/Agent 12 gap): `getDuplicateLibraryManga`
 * finds library manga by a similar title OR by a shared tracker entry
 * (same tracker + remote id), never the manga itself, never a title
 * outside the library, and never anything for a blank title.
 */
@Execution(ExecutionMode.CONCURRENT)
class DuplicateLibraryMangaTest {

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

    private fun Setup.insertManga(title: String, inLibrary: Boolean): Long {
        return database.mangaQueries.insertReturningId(
            sourceId = 1,
            remoteUrl = "https://example.com/manga-$title",
            remoteTitle = title,
            remoteAuthor = null,
            remoteArtist = null,
            remoteDescription = null,
            remoteGenre = null,
            remoteStatus = 1,
            remoteCover = null,
            remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
            remoteMemo = JsonObject(emptyMap()),
            userFavoriteAt = if (inLibrary) fixture.base else null,
            userNotes = "",
            userReaderFlags = 0,
            userChapterFlags = 0,
            stateChapterLastUpdate = null,
            stateChapterNextUpdate = null,
            stateChapterFetchInterval = 0,
            stateCoverLastModified = null,
            stateInitialized = true,
        ).executeAsOne()
    }

    @Test
    fun `a library manga with the same title is a duplicate`() = runTest {
        val setup = setup()
        val duplicates = setup.repository.getDuplicateLibraryManga(
            setup.built.favoriteMangaId,
            "same title",
        )
        duplicates.map { it.manga.id } shouldContainExactlyInAnyOrder
            listOf(setup.built.sameTitleOtherSourceId)
    }

    @Test
    fun `a library manga with a different title but the same tracker is a duplicate`() = runTest {
        val setup = setup()
        val differentTitleId = setup.insertManga("Totally Different", inLibrary = true)
        // Same tracker (1) and remote id (21) as the favorite's MAL track
        // row in the fixture, under a title that does not match at all.
        setup.database.manga_trackQueries.upsert(
            mangaId = differentTitleId,
            trackerId = 1,
            remoteId = 21,
            remoteUrl = "https://myanimelist.net/manga/21",
            libraryId = null,
            title = "Totally Different",
            lastChapterRead = 0.0,
            totalChapters = 12,
            status = 1,
            score = 0.0,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = fixture.base,
            updatedBy = null,
        )
        val duplicates = setup.repository.getDuplicateLibraryManga(
            setup.built.favoriteMangaId,
            "same title",
        )
        duplicates.map { it.manga.id } shouldContainExactlyInAnyOrder
            listOf(setup.built.sameTitleOtherSourceId, differentTitleId)
    }

    @Test
    fun `a same-title manga outside the library and a different tracker are not duplicates`() = runTest {
        val setup = setup()
        setup.insertManga("Same Title", inLibrary = false)
        val unrelatedId = setup.insertManga("Unrelated", inLibrary = true)
        setup.database.manga_trackQueries.upsert(
            mangaId = unrelatedId,
            trackerId = 1,
            remoteId = 999,
            remoteUrl = "https://myanimelist.net/manga/999",
            libraryId = null,
            title = "Unrelated",
            lastChapterRead = 0.0,
            totalChapters = 0,
            status = 0,
            score = 0.0,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = fixture.base,
            updatedBy = null,
        )
        val duplicates = setup.repository.getDuplicateLibraryManga(
            setup.built.favoriteMangaId,
            "same title",
        )
        duplicates.map { it.manga.id } shouldContainExactlyInAnyOrder
            listOf(setup.built.sameTitleOtherSourceId)
    }

    @Test
    fun `a blank title matches nothing, not the whole library`() = runTest {
        val setup = setup()
        setup.repository.getDuplicateLibraryManga(
            setup.built.favoriteMangaId,
            "",
        ) shouldBe emptyList()
        setup.repository.getDuplicateLibraryManga(
            setup.built.favoriteMangaId,
            "   ",
        ) shouldBe emptyList()
    }
}
