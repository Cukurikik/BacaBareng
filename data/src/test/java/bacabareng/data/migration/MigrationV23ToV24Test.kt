package bacabareng.data.migration

import bacabareng.data.Database
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import bacabareng.data.migration.MigrationTestFixture.Companion.queryStrings
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode

/**
 * v23 -> v24: collections, enrichment, availability, activity, genre,
 * reading profiles (05-data-model-and-migrations.md §5.4). All seven
 * tables start empty; manga_genre is empty until the app backfill job
 * runs; no legacy table changes; no view touch. Anime and drama rows
 * written at v23 must survive the step to v24 (§8.4).
 */
@Execution(ExecutionMode.CONCURRENT)
class MigrationV23ToV24Test {

    private val fixture = MigrationTestFixture()

    @Test
    fun `v23 to v24 keeps fixture data and adds empty v24 tables`() = runTest {
        val built = fixture.buildV20()
        val driver = built.driver
        fixture.migrate(driver, 21, 22)
        fixture.migrate(driver, 22, 23)
        fixture.migrate(driver, 23, 24)
        driver.queryLong("PRAGMA user_version") shouldBe 24L

        // §8.4: anime + drama data written at v23, not at v20.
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
            userWatched = true,
            userWatchedAt = fixture.base,
            userRewatchCount = 0,
            updatedAt = fixture.base,
            rowVersion = 1,
            updatedBy = null,
        ).executeAsOne()
        val showId = database.drama_showQueries.insertReturningId(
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
        val dramaSeasonId = database.drama_seasonQueries.insertReturningId(
            seriesId = showId,
            seasonNumber = null,
            kind = "regular",
            remoteTitle = null,
            remoteEpisodeCount = 62,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteMemo = JsonObject(emptyMap()),
            updatedAt = fixture.base,
            rowVersion = 1,
            updatedBy = null,
        ).executeAsOne()
        val dramaEpisodeId = database.drama_episodeQueries.insertReturningId(
            seriesId = showId,
            seasonId = dramaSeasonId,
            numberText = "1",
            numberSort = 1.0,
            absoluteNumber = 1,
            broadcastOrder = 1,
            episodeKind = "regular",
            remoteTitle = "Pilot",
            remoteSynopsis = null,
            airDate = fixture.base,
            durationMin = 49,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            userWatched = false,
            userWatchedAt = null,
            userRewatchCount = 0,
            updatedAt = fixture.base,
            rowVersion = 1,
            updatedBy = null,
        ).executeAsOne()

        fixture.migrate(driver, 24, 25)
        driver.queryLong("PRAGMA user_version") shouldBe 25L
        built.verify()

        // The v23 anime + drama rows survived, user state included.
        driver.queryLong("SELECT count(*) FROM anime_series") shouldBe 1L
        driver.queryLong("SELECT count(*) FROM anime_season") shouldBe 1L
        driver.queryLong("SELECT count(*) FROM anime_episode") shouldBe 1L
        driver.queryLong("SELECT count(*) FROM drama_show") shouldBe 1L
        driver.queryLong("SELECT count(*) FROM drama_season") shouldBe 1L
        driver.queryLong("SELECT count(*) FROM drama_episode") shouldBe 1L
        driver.queryStrings("SELECT remote_title FROM anime_series") shouldBe listOf("Cowboy Bebop")
        driver.queryStrings("SELECT remote_title FROM drama_show") shouldBe listOf("Breaking Bad")
        driver.queryLong("SELECT user_watched FROM anime_episode WHERE id = $episodeId") shouldBe 1L
        driver.queryLong("SELECT user_watched FROM drama_episode WHERE id = $dramaEpisodeId") shouldBe 0L

        listOf(
            "collection_rule",
            "media_enrichment",
            "media_availability",
            "activity_event",
            "manga_genre",
            "reading_profile",
            "media_profile",
        ).forEach { table ->
            driver.queryLong("SELECT count(*) FROM $table") shouldBe 0L
        }

        // A collection rule round-trips.
        val ruleId = database.collection_ruleQueries.insertReturningId(
            name = "Action in library",
            mediaKind = "manga",
            ruleJson = """{"genre":"Action","inLibrary":true}""",
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = 0,
            createdAt = fixture.base,
            updatedAt = null,
            updatedBy = null,
        ).executeAsOne()
        database.collection_ruleQueries.getById(id = ruleId).executeAsOne().let { rule ->
            rule.name shouldBe "Action in library"
            rule.row_version shouldBe 1L
        }

        // Enrichment upsert is idempotent on (entity, field, provider).
        repeat(2) {
            database.media_enrichmentQueries.upsert(
                mediaKind = "manga",
                localId = built.favoriteMangaId,
                fieldName = "score",
                fieldValue = "8.4",
                provider = "kitsu",
                fetchedAt = fixture.base,
                ttlSeconds = 86_400,
                isUserLocked = false,
            )
        }
        driver.queryLong("SELECT count(*) FROM media_enrichment") shouldBe 1L

        // Activity dedup: the same sync_op_id is one row. The second
        // insert hits ON CONFLICT(sync_op_id) DO NOTHING and returns no
        // row, so this needs executeAsOneOrNull, not executeAsOne.
        repeat(2) {
            database.activity_eventQueries.insertReturningId(
                eventType = "read_chapter",
                mediaKind = "manga",
                localId = built.favoriteMangaId,
                detailJson = """{"chapterId":${built.firstChapterId}}""",
                occurredAt = fixture.base,
                deviceId = "device-1",
                syncOpId = "device-1:activity:1",
            ).executeAsOneOrNull()
        }
        driver.queryLong("SELECT count(*) FROM activity_event") shouldBe 1L

        // manga_genre is a plain set: duplicate insert is a no-op.
        database.manga_genreQueries.insert(mangaId = built.favoriteMangaId, genre = "Action")
        database.manga_genreQueries.insert(mangaId = built.favoriteMangaId, genre = "Action")
        database.manga_genreQueries.insert(mangaId = built.favoriteMangaId, genre = "Drama")
        database.manga_genreQueries.getByMangaId(mangaId = built.favoriteMangaId).executeAsList() shouldBe
            listOf("Action", "Drama")

        // A profile + one assignment; deleting the profile cascades.
        val profileId = database.reading_profileQueries.insertReturningId(
            name = "Night",
            settingsJson = """{"theme":"dark"}""",
            isDefault = false,
            createdAt = fixture.base,
            updatedAt = null,
            updatedBy = null,
        ).executeAsOne()
        database.media_profileQueries.upsert(
            mediaKind = "manga",
            localId = built.favoriteMangaId,
            profileId = profileId,
        )
        database.media_profileQueries.getByEntity(mediaKind = "manga", localId = built.favoriteMangaId)
            .executeAsOne() shouldBe profileId
        database.reading_profileQueries.deleteById(id = profileId)
        driver.queryLong("SELECT count(*) FROM media_profile") shouldBe 0L

        built.verify()
    }
}
