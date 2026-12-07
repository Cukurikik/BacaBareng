package bacabareng.data.anime

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.media.WatchStatus
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Proves the F15 `getWatchlist` and `getWithoutStatus` queries against
 * real SQLDelight: the watchlist is exactly the series whose
 * `user_status` is not NONE, the linked section is exactly the series
 * whose status is NONE, and favorites are a different list — a favorite
 * without a status is not on the watchlist, and a watched series need
 * not be a favorite.
 */
@Execution(ExecutionMode.CONCURRENT)
class AnimeWatchlistQueryTest {

    private val fixture = MigrationTestFixture()

    private fun writer(database: Database) = SyncOutboxWriter(database, SyncDeviceIdProvider { "device-a" })

    private suspend fun v24Database(): Database {
        val built = fixture.buildV20()
        fixture.migrate(built.driver, 21, 25)
        return fixture.createDatabase(built.driver)
    }

    private suspend fun insertSeries(
        anime: AnimeRepositoryImpl,
        remoteId: String,
        remoteTitle: String,
    ): Long {
        return anime.insertSeries(
            provider = "kitsu",
            remoteId = remoteId,
            remoteTitle = remoteTitle,
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteFormat = 1,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteCover = null,
            remoteBanner = null,
            remoteEpisodeCount = null,
            remoteDurationMin = null,
            remoteStudios = null,
            remoteGenres = null,
            remoteMemo = JsonObject(emptyMap()),
        )
    }

    @Test
    fun `getWatchlist holds non-NONE statuses and excludes favorites without a status`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val watching = insertSeries(anime, "1", "Watching One")
        val planned = insertSeries(anime, "2", "Planned One")
        val none = insertSeries(anime, "3", "No Status")
        val favoriteOnly = insertSeries(anime, "4", "Favorite Only")

        anime.setUserStatus(watching, WatchStatus.WATCHING)
        anime.setUserStatus(planned, WatchStatus.PLAN_TO_WATCH)
        anime.setFavorite(favoriteOnly, fixture.base)

        anime.getWatchlist().map { it.id } shouldContainExactlyInAnyOrder listOf(watching, planned)
        anime.getLibrary().map { it.id } shouldContainExactly listOf(favoriteOnly)
        anime.getSeriesById(none).status shouldBe WatchStatus.NONE
    }

    @Test
    fun `removing the status removes the series from the watchlist`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val seriesId = insertSeries(anime, "1", "Watching One")
        anime.setUserStatus(seriesId, WatchStatus.WATCHING)

        anime.getWatchlist().map { it.id } shouldContainExactly listOf(seriesId)

        anime.setUserStatus(seriesId, WatchStatus.NONE)

        anime.getWatchlist().shouldBeEmpty()
    }

    @Test
    fun `getWithoutStatus holds only series without a status and drops them once a status is set`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val noneOne = insertSeries(anime, "1", "No Status One")
        val noneTwo = insertSeries(anime, "2", "No Status Two")
        val watching = insertSeries(anime, "3", "Watching One")

        anime.setUserStatus(watching, WatchStatus.WATCHING)

        anime.getWithoutStatus().map { it.id } shouldContainExactlyInAnyOrder listOf(noneOne, noneTwo)

        anime.setUserStatus(noneOne, WatchStatus.PLAN_TO_WATCH)

        anime.getWithoutStatus().map { it.id } shouldContainExactly listOf(noneTwo)
        anime.getWatchlist().map { it.id } shouldContainExactlyInAnyOrder listOf(watching, noneOne)
    }
}
