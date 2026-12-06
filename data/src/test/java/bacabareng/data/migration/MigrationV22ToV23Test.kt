package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * v22 -> v23: anime + drama aggregates (05-data-model-and-migrations.md §5.3).
 * All eight tables start empty; no legacy table changes; no view touch.
 * Foreign keys cascade, so deleting a series deletes its seasons,
 * episodes and tracks. Partial unique indexes enforce at most one
 * implicit season and one numbered season per series.
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationV22ToV23Test {

    private val fixture = MigrationTestFixture()

    @Test
    fun `v22 to v23 keeps fixture data and adds empty anime and drama tables`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        fixture.migrate(driver, 22, 23)
        fixture.migrate(driver, 23, 24)
        driver.queryLong("PRAGMA user_version") shouldBe 24L
        built.verify()

        listOf(
            "anime_series",
            "anime_season",
            "anime_episode",
            "anime_track",
            "drama_show",
            "drama_season",
            "drama_episode",
            "drama_track",
        ).forEach { table ->
            driver.queryLong("SELECT count(*) FROM $table") shouldBe 0L
        }

        val database = fixture.createDatabase(driver)
        val seriesId = database.anime_seriesQueries.insertReturningId(
            provider = "kitsu",
            remoteId = "1",
            remoteTitle = "Cowboy Bebop",
            normalizedTitle = "cowboy bebop",
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteFormat = 1,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteCover = null,
            remoteBanner = null,
            remoteEpisodeCount = 26,
            remoteDurationMin = 24,
            remoteStudios = listOf("Sunrise"),
            remoteGenres = listOf("Action", "Sci-Fi"),
            remoteMemo = JsonObject(emptyMap()),
            userFavoriteAt = fixture.base,
            userNotes = "",
            userStatus = 1,
            userScore = null,
            userStartedAt = null,
            userFinishedAt = null,
            userRewatchCount = 0,
            userNotifyAiring = false,
            stateLastUpdate = null,
            stateNextAiring = null,
            stateInitialized = true,
            updatedAt = fixture.base,
            rowVersion = 1,
            updatedBy = null,
        ).executeAsOne()

        // §4.2.2a: every series gets an implicit season in the same transaction.
        val seasonId = database.anime_seasonQueries.insertReturningId(
            seriesId = seriesId,
            seasonNumber = null,
            kind = "regular",
            remoteTitle = null,
            remoteEpisodeCount = 26,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteMemo = JsonObject(emptyMap()),
            updatedAt = fixture.base,
            rowVersion = 1,
            updatedBy = null,
        ).executeAsOne()

        // A second implicit season for the same series must fail.
        runCatching {
            database.anime_seasonQueries.insertReturningId(
                seriesId = seriesId,
                seasonNumber = null,
                kind = "regular",
                remoteTitle = null,
                remoteEpisodeCount = null,
                remoteStartDate = null,
                remoteEndDate = null,
                remoteMemo = JsonObject(emptyMap()),
                updatedAt = fixture.base,
                rowVersion = 1,
                updatedBy = null,
            ).executeAsOne()
        }.isFailure shouldBe true

        val episodeId = database.anime_episodeQueries.insertReturningId(
            seriesId = seriesId,
            seasonId = seasonId,
            numberText = "1",
            numberSort = 1.0,
            absoluteNumber = 1,
            episodeKind = "regular",
            remoteTitle = "Asteroid Blues",
            remoteSynopsis = null,
            airDate = fixture.base,
            durationMin = 24,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            userWatched = false,
            userWatchedAt = null,
            userRewatchCount = 0,
            updatedAt = fixture.base,
            rowVersion = 1,
            updatedBy = null,
        ).executeAsOne()

        database.anime_episodeQueries.markWatched(
            userWatched = true,
            userWatchedAt = fixture.base,
            updatedAt = fixture.base,
            updatedBy = null,
            id = episodeId,
        )
        database.anime_episodeQueries.countRegularWatched(seriesId = seriesId).executeAsOne() shouldBe 1L
        database.anime_episodeQueries.countRegularTotal(seriesId = seriesId).executeAsOne() shouldBe 1L

        // A duplicate (season, kind, number) episode must fail.
        runCatching {
            database.anime_episodeQueries.insertReturningId(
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
                userWatched = false,
                userWatchedAt = null,
                userRewatchCount = 0,
                updatedAt = fixture.base,
                rowVersion = 1,
                updatedBy = null,
            ).executeAsOne()
        }.isFailure shouldBe true

        // FK cascade: deleting the series deletes season + episode.
        database.anime_seriesQueries.deleteById(id = seriesId)
        driver.queryLong("SELECT count(*) FROM anime_season") shouldBe 0L
        driver.queryLong("SELECT count(*) FROM anime_episode") shouldBe 0L

        // Drama mirror: one show with the drama-only columns.
        val dramaId = database.drama_showQueries.insertReturningId(
            provider = "tmdb",
            remoteId = "1396",
            remoteTitle = "Breaking Bad",
            normalizedTitle = "breaking bad",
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
            remoteEpisodeCount = 62,
            remoteDurationMin = 49,
            remoteStudios = null,
            remoteGenres = listOf("Crime", "Drama"),
            remoteMemo = JsonObject(emptyMap()),
            userFavoriteAt = null,
            userNotes = "",
            userStatus = 0,
            userScore = null,
            userStartedAt = null,
            userFinishedAt = null,
            userRewatchCount = 0,
            userNotifyAiring = false,
            stateLastUpdate = null,
            stateNextAiring = null,
            stateInitialized = false,
            updatedAt = fixture.base,
            rowVersion = 1,
            updatedBy = null,
        ).executeAsOne()
        database.drama_showQueries.getById(id = dramaId).executeAsOne().let { show ->
            show.remote_country shouldBe "US"
            show.remote_network shouldBe "AMC"
            show.remote_episode_count shouldBe 62
        }

        // Fixture data still intact after the v23 inserts and deletes.
        built.verify()
    }
}
