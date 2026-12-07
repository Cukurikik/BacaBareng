package bacabareng.data.anime

import bacabareng.data.Database
import bacabareng.data.drama.DramaRepositoryImpl
import bacabareng.data.migration.MigrationTestFixture
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.media.WatchStatus
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * Proves the §4.5a status re-evaluation writes its audit trail and
 * promotes a fresh series: a lazy SQLDelight insert without a terminal
 * call never runs, so a missing executeAsOneOrNull here is silent.
 */
@Execution(ExecutionMode.CONCURRENT)
class SeriesStatusTest {

    private val fixture = MigrationTestFixture()

    private fun writer(database: Database) = SyncOutboxWriter(database, SyncDeviceIdProvider { "device-a" })

    private suspend fun v24Database(): Database {
        val built = fixture.buildV20()
        fixture.migrate(built.driver, 21, 25)
        return fixture.createDatabase(built.driver)
    }

    private fun Database.statusEvents(mediaKind: String, localId: Long): List<Pair<String, String?>> {
        return activity_eventQueries.getByMedia(mediaKind, localId) { _, eventType, _, _, detailJson, _, _, _ ->
            eventType to detailJson
        }.executeAsList()
    }

    @Test
    fun `anime first watch promotes and demotion writes status_change events`() = runTest {
        val database = v24Database()
        val anime = AnimeRepositoryImpl(database, writer(database))
        val seriesId = anime.insertSeries(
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
        anime.getSeriesById(seriesId).status shouldBe WatchStatus.NONE
        val seasonId = anime.getSeasons(seriesId).single().id
        val firstEpisode = anime.insertEpisode(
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
        val secondEpisode = anime.insertEpisode(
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

        // M4: the first watched episode promotes NONE to WATCHING.
        anime.markEpisodeWatched(firstEpisode, true, fixture.base)
        anime.getSeriesById(seriesId).status shouldBe WatchStatus.WATCHING

        // Watching the last regular episode completes the series.
        anime.markEpisodeWatched(secondEpisode, true, fixture.base)
        anime.getSeriesById(seriesId).status shouldBe WatchStatus.COMPLETED

        // B2: unwatching one episode demotes COMPLETED to WATCHING.
        anime.markEpisodeWatched(firstEpisode, false, null)
        anime.getSeriesById(seriesId).status shouldBe WatchStatus.WATCHING

        // The promotion, the completion and the demotion are all audited
        // (§4.5a literally requires an event only for the demotion, but
        // the WATCHING -> COMPLETED step is the transition that matters
        // most, so it writes one too — M-N1).
        database.statusEvents("anime", seriesId) shouldContainExactlyInAnyOrder listOf(
            "status_change" to """{"from":"none","to":"watching","reason":"first_episode_watched"}""",
            "status_change" to """{"from":"watching","to":"completed","reason":"all_episodes_watched"}""",
            "status_change" to """{"from":"completed","to":"watching","reason":"episode_count_corrected"}""",
        )
    }

    @Test
    fun `drama plan to watch completes outright when its only episode is watched`() = runTest {
        val database = v24Database()
        val drama = DramaRepositoryImpl(database, writer(database))
        val showId = drama.insertShow(
            provider = "tmdb",
            remoteId = "1396",
            remoteTitle = "Breaking Bad",
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteCountry = "US",
            remoteShowType = "drama",
            remoteNetwork = "AMC",
            remoteOriginalLanguage = "en",
            remoteStartDate = null,
            remoteEndDate = null,
            remoteCover = null,
            remoteBanner = null,
            remoteEpisodeCount = 1,
            remoteDurationMin = 49,
            remoteStudios = null,
            remoteGenres = null,
            remoteMemo = JsonObject(emptyMap()),
        )
        drama.setUserStatus(showId, WatchStatus.PLAN_TO_WATCH) shouldBe WatchStatus.PLAN_TO_WATCH
        val seasonId = drama.getSeasons(showId).single().id
        val episode = drama.insertEpisode(
            showId = showId,
            seasonId = seasonId,
            numberText = "1",
            numberSort = 1.0,
            absoluteNumber = 1,
            broadcastOrder = 1,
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

        // M4: the first (and only) watched episode promotes PLAN_TO_WATCH
        // straight to COMPLETED instead of stopping at WATCHING.
        drama.markEpisodeWatched(episode, true, fixture.base)
        drama.getShowById(showId).status shouldBe WatchStatus.COMPLETED
        database.statusEvents("drama", showId) shouldContainExactlyInAnyOrder listOf(
            "status_change" to """{"from":"plan_to_watch","to":"completed","reason":"first_episode_watched"}""",
        )
    }
}
