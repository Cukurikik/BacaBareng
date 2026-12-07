package bacabareng.data.anime

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * Proves the F13 `getUpcomingEpisodes` and `getUndatedEpisodes`
 * queries against real SQLDelight: the range is half-open [from, to)
 * — an episode airing exactly at `to` belongs to the next day and is
 * not returned — episodes come back in air-date order with the series
 * title joined in, and episodes without an air date are only ever in
 * the undated bucket, never in a dated window.
 */
@Execution(ExecutionMode.CONCURRENT)
class AnimeCalendarQueryTest {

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

    private suspend fun insertEpisode(
        anime: AnimeRepositoryImpl,
        seriesId: Long,
        seasonId: Long,
        numberText: String,
        airDate: Instant?,
    ): Long {
        return anime.insertEpisode(
            seriesId = seriesId,
            seasonId = seasonId,
            numberText = numberText,
            numberSort = numberText.toDoubleOrNull(),
            absoluteNumber = numberText.toIntOrNull(),
            episodeKind = "regular",
            remoteTitle = null,
            remoteSynopsis = null,
            airDate = airDate,
            durationMin = null,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            watched = false,
            watchedAt = null,
            rewatchCount = 0,
        )
    }

    @Test
    fun `getUpcomingEpisodes returns only the half-open window in air order with series titles`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val seriesId = insertSeries(anime, "1", "Window Series")
        val seasonId = anime.getSeasons(seriesId).single().id
        insertEpisode(anime, seriesId, seasonId, "1", Instant.parse("2026-12-07T23:30:00Z"))
        val atFrom = insertEpisode(anime, seriesId, seasonId, "2", Instant.parse("2026-12-08T00:00:00Z"))
        val middle = insertEpisode(anime, seriesId, seasonId, "3", Instant.parse("2026-12-08T14:30:00Z"))
        val later = insertEpisode(anime, seriesId, seasonId, "4", Instant.parse("2026-12-08T16:30:00Z"))
        insertEpisode(anime, seriesId, seasonId, "5", Instant.parse("2026-12-10T00:00:00Z"))
        insertEpisode(anime, seriesId, seasonId, "6", null)

        val upcoming = anime.getUpcomingEpisodes(
            from = Instant.parse("2026-12-08T00:00:00Z"),
            to = Instant.parse("2026-12-10T00:00:00Z"),
        )

        // Exact match proves the exclusions too: the episode before the
        // window, the one exactly at `to`, and the undated one are all
        // absent — only the three inside [from, to) remain, in order.
        upcoming.map { it.episode.id } shouldContainExactly listOf(atFrom, middle, later)
        upcoming.map { it.seriesTitle }.toSet() shouldContainExactlyInAnyOrder listOf("Window Series")
    }

    @Test
    fun `getUndatedEpisodes returns only episodes without an air date`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val seriesId = insertSeries(anime, "1", "Mixed Series")
        val seasonId = anime.getSeasons(seriesId).single().id
        insertEpisode(anime, seriesId, seasonId, "1", Instant.parse("2026-12-08T14:30:00Z"))
        val undatedOne = insertEpisode(anime, seriesId, seasonId, "2", null)
        val undatedTwo = insertEpisode(anime, seriesId, seasonId, "3", null)

        val undated = anime.getUndatedEpisodes()

        undated.map { it.episode.id } shouldContainExactly listOf(undatedOne, undatedTwo)
        undated.map { it.seriesTitle }.toSet() shouldContainExactlyInAnyOrder listOf("Mixed Series")
    }

    @Test
    fun `an empty window returns no episodes while undated ones stay in their own bucket`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val seriesId = insertSeries(anime, "1", "Empty Window")
        val seasonId = anime.getSeasons(seriesId).single().id
        val undated = insertEpisode(anime, seriesId, seasonId, "1", null)
        insertEpisode(anime, seriesId, seasonId, "2", Instant.parse("2026-12-08T14:30:00Z"))

        val upcoming = anime.getUpcomingEpisodes(
            from = Instant.parse("2026-12-09T00:00:00Z"),
            to = Instant.parse("2026-12-10T00:00:00Z"),
        )

        upcoming.map { it.episode.id } shouldContainExactly emptyList()
        anime.getUndatedEpisodes().map { it.episode.id } shouldContainExactly listOf(undated)
    }
}
