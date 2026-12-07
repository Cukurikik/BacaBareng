package bacabareng.data.anime

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.media.WatchStatus
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * Proves the F14 rewatch write against real SQLDelight (05 §4.5):
 * `incrementRewatch` moves only the per-episode rewatch count and the
 * last-watched time — never the watched flag, never the series-level
 * rewatch count. The interactor-level rules (unwatched episodes refuse a
 * rewatch, specials never move the percent) live in
 * `EpisodeTrackingTest`; this test pins the query itself. It also pins
 * that [AnimeRepositoryImpl.setUserStatus] refuses COMPLETED while the
 * completion rule does not pass.
 */
@Execution(ExecutionMode.CONCURRENT)
class EpisodeRewatchTest {

    private val fixture = MigrationTestFixture()

    private fun writer(database: Database) = SyncOutboxWriter(database, SyncDeviceIdProvider { "device-a" })
    private val rewatchedAt = Instant.parse("2026-12-07T18:00:00Z")

    private suspend fun v24Database(): Database {
        val built = fixture.buildV20()
        fixture.migrate(built.driver, 21, 25)
        return fixture.createDatabase(built.driver)
    }

    private suspend fun AnimeRepositoryImpl.seriesWithTwoEpisodes(): Triple<Long, Long, Long> {
        val seriesId = insertSeries(
            provider = "kitsu",
            remoteId = "1",
            remoteTitle = "Cowboy Bebop",
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteFormat = 1,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteCover = null,
            remoteBanner = null,
            remoteEpisodeCount = 2,
            remoteDurationMin = 24,
            remoteStudios = null,
            remoteGenres = null,
            remoteMemo = JsonObject(emptyMap()),
        )
        val seasonId = getSeasons(seriesId).single().id
        val first = insertEpisode(
            seriesId = seriesId,
            seasonId = seasonId,
            numberText = "1",
            numberSort = 1.0,
            absoluteNumber = 1,
            episodeKind = "regular",
            remoteTitle = null,
            remoteSynopsis = null,
            airDate = null,
            durationMin = null,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            watched = false,
            watchedAt = null,
            rewatchCount = 0,
        )
        val second = insertEpisode(
            seriesId = seriesId,
            seasonId = seasonId,
            numberText = "2",
            numberSort = 2.0,
            absoluteNumber = 2,
            episodeKind = "regular",
            remoteTitle = null,
            remoteSynopsis = null,
            airDate = null,
            durationMin = null,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            watched = false,
            watchedAt = null,
            rewatchCount = 0,
        )
        return Triple(seriesId, first, second)
    }

    @Test
    fun `rewatch increments only the per-episode count and last-watched time`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val (seriesId, first, _) = anime.seriesWithTwoEpisodes()

        anime.markEpisodeWatched(first, true, fixture.base)
        anime.getEpisodeById(first).rewatchCount shouldBe 0

        anime.markEpisodeRewatched(first, rewatchedAt)
        val afterFirst = anime.getEpisodeById(first)
        afterFirst.rewatchCount shouldBe 1
        afterFirst.watched shouldBe true
        afterFirst.watchedAt shouldBe rewatchedAt

        anime.markEpisodeRewatched(first, rewatchedAt)
        anime.getEpisodeById(first).rewatchCount shouldBe 2

        // The series-level rewatch count is not a sum of episode rewatches.
        anime.getSeriesById(seriesId).rewatchCount shouldBe 0

        // Unwatching does not erase the rewatch history.
        anime.markEpisodeWatched(first, false, null)
        val afterUnwatch = anime.getEpisodeById(first)
        afterUnwatch.watched shouldBe false
        afterUnwatch.rewatchCount shouldBe 2
    }

    @Test
    fun `setUserStatus refuses COMPLETED while episodes remain unwatched`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val (seriesId, first, _) = anime.seriesWithTwoEpisodes()

        anime.markEpisodeWatched(first, true, fixture.base)
        anime.getSeriesById(seriesId).status shouldBe WatchStatus.WATCHING

        anime.setUserStatus(seriesId, WatchStatus.COMPLETED) shouldBe WatchStatus.WATCHING
        anime.getSeriesById(seriesId).status shouldBe WatchStatus.WATCHING
    }
}
