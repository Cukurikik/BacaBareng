package bacabareng.data.migration

import app.cash.sqldelight.db.QueryResult
import bacabareng.data.Database
import bacabareng.data.anime.AnimeRepositoryImpl
import bacabareng.data.chapter.ChapterRepositoryImpl
import bacabareng.data.drama.DramaRepositoryImpl
import bacabareng.data.history.HistoryRepositoryImpl
import bacabareng.data.manga.MangaRepositoryImpl
import bacabareng.data.media.CollectionRuleRepositoryImpl
import bacabareng.data.media.ReadingProfileRepositoryImpl
import bacabareng.data.migration.MigrationTestFixture.Companion.queryLong
import bacabareng.data.sync.SyncDeviceIdProvider
import bacabareng.data.sync.SyncOutboxRepositoryImpl
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.data.track.TrackRepositoryImpl
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.chapter.model.ChapterUpdate
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.history.model.HistoryUpdate
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.media.WatchStatus
import bacabareng.domain.track.model.Track
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * F07 local-first contract at the repository level: a user-state change
 * writes its row update (with `updated_by` = installation id) and its
 * outbox row (deterministic op_id) in one transaction; a metadata refresh
 * and a no-op write write neither. The SQL half of the contract stays in
 * SyncVersioningTest; the writer half (duplicate op_id) is proven here
 * through the writer instead of raw SQL.
 *
 * Chapter first: the manga half (update, resetViewerFlags, no-op) lands
 * with the manga wiring, which shares its files with uncommitted F10
 * work and waits for that to land first. Manga, anime, drama, collection
 * rules and reading profiles are covered here.
 */
@Execution(ExecutionMode.CONCURRENT)
class SyncOutboxTest {

    private val fixture = MigrationTestFixture()
    private val now = Instant.parse("2024-06-02T00:00:00Z")

    private suspend fun setup(deviceId: String? = "device-a"): Setup {
        val built = fixture.buildV20()
        fixture.migrate(built.driver, 21, 26)
        val writer = SyncOutboxWriter(built.database, SyncDeviceIdProvider { deviceId })
        return Setup(
            built = built,
            database = built.database,
            writer = writer,
            chapter = ChapterRepositoryImpl(built.database, writer),
            history = HistoryRepositoryImpl(built.database, writer),
            track = TrackRepositoryImpl(built.database, writer),
            anime = AnimeRepositoryImpl(built.database, writer),
            drama = DramaRepositoryImpl(built.database, writer),
            manga = MangaRepositoryImpl(built.database, writer),
            rule = CollectionRuleRepositoryImpl(built.database, writer),
            profile = ReadingProfileRepositoryImpl(built.database, writer),
        )
    }

    private class Setup(
        val built: MigrationTestFixture.V20Fixture,
        val database: Database,
        val writer: SyncOutboxWriter,
        val chapter: ChapterRepositoryImpl,
        val history: HistoryRepositoryImpl,
        val track: TrackRepositoryImpl,
        val anime: AnimeRepositoryImpl,
        val drama: DramaRepositoryImpl,
        val manga: MangaRepositoryImpl,
        val rule: CollectionRuleRepositoryImpl,
        val profile: ReadingProfileRepositoryImpl,
    )

    @Test
    fun `chapter read update writes an outbox row, repeat and fetch-only write nothing`() = runTest {
        val setup = setup()
        val id = setup.built.inProgressChapterId

        setup.chapter.update(ChapterUpdate(id) { read = true })
        setup.chapter.update(ChapterUpdate(id) { read = true })
        setup.chapter.update(ChapterUpdate(id) { dateFetch = now })

        setup.built.version("chapter", id).first shouldBe 1L
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:chapter:$id:1",
                entityKind = "chapter",
                entityId = id,
                opType = "upsert",
                payloadJson = """{"user_read":true}""",
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `blank device id writes the row update but no outbox row`() = runTest {
        val setup = setup(deviceId = "")
        val id = setup.built.inProgressChapterId

        setup.chapter.update(ChapterUpdate(id) { read = true })

        setup.built.version("chapter", id).let { (version, _, updatedBy) ->
            version shouldBe 1L
            updatedBy shouldBe null
        }
        setup.database.outboxRows() shouldBe emptyList()
    }

    @Test
    fun `history upsert writes an outbox row with the session delta`() = runTest {
        val setup = setup()
        val chapterId = setup.built.readChapterId

        setup.history.upsertHistory(HistoryUpdate(chapterId, now, 3_000))

        setup.built.version("history", chapterId, "chapter_id").let { (version, updatedAt, updatedBy) ->
            version shouldBe 1L
            updatedAt shouldBe now.toEpochMilliseconds()
            updatedBy shouldBe "device-a"
        }
        setup.built.driver.queryLong(
            "SELECT read_duration FROM history WHERE chapter_id = $chapterId",
        ) shouldBe 3_000L
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:history:$chapterId:1",
                entityKind = "history",
                entityId = chapterId,
                opType = "upsert",
                payloadJson = """{"read_at":1717286400000,"read_duration_delta":3000}""",
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `history repeat upsert with no new duration writes nothing, a new duration writes again`() = runTest {
        val setup = setup()
        val chapterId = setup.built.readChapterId

        setup.history.upsertHistory(HistoryUpdate(chapterId, now, 3_000))
        setup.history.upsertHistory(HistoryUpdate(chapterId, now, 0))
        setup.built.version("history", chapterId, "chapter_id").first shouldBe 1L
        setup.database.outboxRows().size shouldBe 1

        setup.history.upsertHistory(HistoryUpdate(chapterId, now, 2_000))
        setup.built.version("history", chapterId, "chapter_id").first shouldBe 2L
        setup.built.driver.queryLong(
            "SELECT read_duration FROM history WHERE chapter_id = $chapterId",
        ) shouldBe 5_000L
        setup.database.outboxRows().map { it.payloadJson } shouldBe listOf(
            """{"read_at":1717286400000,"read_duration_delta":3000}""",
            """{"read_duration_delta":2000}""",
        )
    }

    @Test
    fun `history reset writes an outbox row, resetting again writes nothing`() = runTest {
        val setup = setup()
        val chapterId = setup.built.firstChapterId
        val historyId = setup.built.driver.queryLong(
            "SELECT id FROM history WHERE chapter_id = $chapterId",
        )

        setup.history.resetHistory(historyId)
        setup.history.resetHistory(historyId)

        setup.built.version("history", historyId).first shouldBe 1L
        setup.built.driver.queryLong(
            "SELECT count(*) FROM history WHERE id = $historyId AND read_at IS NULL",
        ) shouldBe 1L
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:history:$chapterId:1",
                entityKind = "history",
                entityId = chapterId,
                opType = "upsert",
                payloadJson = """{"read_at":null}""",
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `history reset by manga only resets rows with a read time`() = runTest {
        val setup = setup()
        val mangaId = setup.built.favoriteMangaId

        setup.history.resetHistoryByMangaId(mangaId)

        // The first chapter's row had a read time (reset, version 1); the
        // in-progress chapter's row was already NULL (untouched, version 0).
        setup.built.version("history", setup.built.firstChapterId, "chapter_id").first shouldBe 1L
        setup.built.version("history", setup.built.inProgressChapterId, "chapter_id").first shouldBe 0L
        setup.database.outboxRows().size shouldBe 1
        setup.database.outboxRows().single().entityId shouldBe setup.built.firstChapterId
    }

    @Test
    fun `track upsert writes an outbox row, identical upsert writes nothing`() = runTest {
        val setup = setup()
        val mangaId = setup.built.favoriteMangaId
        val track = Track(
            id = 0,
            mangaId = mangaId,
            trackerId = 7,
            remoteId = 99,
            libraryId = null,
            title = "Same Title",
            lastChapterRead = 2.0,
            totalChapters = 12,
            status = 1,
            score = 7.0,
            remoteUrl = "https://example.com/track/99",
            startDate = null,
            finishDate = null,
            private = false,
        )

        setup.track.upsert(track)
        setup.track.upsert(track)

        val trackId = setup.built.driver.queryLong(
            "SELECT id FROM manga_track WHERE manga_id = $mangaId AND tracker_id = 7",
        )
        setup.built.version("manga_track", trackId).let { (version, _, updatedBy) ->
            version shouldBe 1L
            updatedBy shouldBe "device-a"
        }
        val expectedPayload =
            """{"manga_id":$mangaId,"tracker_id":7,"remote_id":99,"remote_url":"https://example.com/track/99","library_id":null,"title":"Same Title","last_chapter_read":2.0,"total_chapters":12,"status":1,"score":7.0,"start_date":null,"finish_date":null,"private":false}"""
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:manga_track:$trackId:1",
                entityKind = "manga_track",
                entityId = trackId,
                opType = "upsert",
                payloadJson = expectedPayload,
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `track upsert with a changed field writes a second op`() = runTest {
        val setup = setup()
        val mangaId = setup.built.favoriteMangaId
        val track = Track(
            id = 0,
            mangaId = mangaId,
            trackerId = 7,
            remoteId = 99,
            libraryId = null,
            title = "Same Title",
            lastChapterRead = 2.0,
            totalChapters = 12,
            status = 1,
            score = 7.0,
            remoteUrl = "https://example.com/track/99",
            startDate = null,
            finishDate = null,
            private = false,
        )

        setup.track.upsert(track)
        setup.track.upsert(track.copy(lastChapterRead = 3.0))

        val trackId = setup.built.driver.queryLong(
            "SELECT id FROM manga_track WHERE manga_id = $mangaId AND tracker_id = 7",
        )
        setup.built.version("manga_track", trackId).first shouldBe 2L
        setup.database.outboxRows().map { it.opId } shouldBe listOf(
            "device-a:manga_track:$trackId:1",
            "device-a:manga_track:$trackId:2",
        )
    }

    @Test
    fun `anime mark watched writes episode and series promotion outbox rows, repeat writes nothing`() = runTest {
        val setup = setup()
        val (seriesId, first) = animeSeriesWithTwoEpisodes(setup)

        setup.anime.markEpisodeWatched(first, true, now)
        setup.anime.markEpisodeWatched(first, true, now)

        setup.built.version("anime_episode", first).let { (version, _, updatedBy) ->
            version shouldBe 2L
            updatedBy shouldBe "device-a"
        }
        setup.built.version("anime_series", seriesId).let { (version, _, updatedBy) ->
            version shouldBe 2L
            updatedBy shouldBe "device-a"
        }
        setup.database.outboxRows() shouldContainExactlyInAnyOrder listOf(
            OutboxRow(
                opId = "device-a:anime_episode:$first:2",
                entityKind = "anime_episode",
                entityId = first,
                opType = "upsert",
                payloadJson = """{"user_watched":true,"user_watched_at":1717286400000}""",
                baseRowVersion = 1,
                deviceId = "device-a",
                status = "pending",
            ),
            OutboxRow(
                opId = "device-a:anime_series:$seriesId:2",
                entityKind = "anime_series",
                entityId = seriesId,
                opType = "upsert",
                payloadJson = """{"user_status":1}""",
                baseRowVersion = 1,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `anime status and favorite no-ops write nothing`() = runTest {
        val setup = setup()
        val (seriesId, _) = animeSeriesWithTwoEpisodes(setup)

        setup.anime.setUserStatus(seriesId, WatchStatus.NONE)
        setup.anime.setFavorite(seriesId, null)

        setup.built.version("anime_series", seriesId).first shouldBe 1L
        setup.database.outboxRows() shouldBe emptyList()
    }

    @Test
    fun `concurrent anime status changes mint distinct op ids`() = runTest {
        val setup = setup()
        val (seriesId, _) = animeSeriesWithTwoEpisodes(setup)

        // M1: both writers used to read row_version 1 before either
        // committed, so the second insertOp failed UNIQUE on the same
        // op_id. The snapshot is now read inside the transaction.
        val results = awaitAll(
            async { setup.anime.setUserStatus(seriesId, WatchStatus.WATCHING) },
            async { setup.anime.setUserStatus(seriesId, WatchStatus.PLAN_TO_WATCH) },
        )
        results shouldContainExactlyInAnyOrder listOf(WatchStatus.WATCHING, WatchStatus.PLAN_TO_WATCH)

        setup.built.version("anime_series", seriesId).first shouldBe 3L
        setup.database.outboxRows().map { it.opId } shouldContainExactlyInAnyOrder listOf(
            "device-a:anime_series:$seriesId:2",
            "device-a:anime_series:$seriesId:3",
        )
    }

    @Test
    fun `anime track upsert writes an outbox row, identical upsert writes nothing`() = runTest {
        val setup = setup()
        val (seriesId, _) = animeSeriesWithTwoEpisodes(setup)
        val track = AnimeTrack(
            id = 0,
            seriesId = seriesId,
            trackerId = 1,
            remoteId = 100,
            remoteUrl = "https://kitsu.example/track/100",
            libraryId = null,
            title = "Cowboy Bebop",
            status = 1,
            score = 8.0,
            lastEpisodeText = "E1",
            episodesWatched = 1,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = null,
            rowVersion = 0,
            updatedBy = null,
        )

        setup.anime.upsertTrack(track)
        setup.anime.upsertTrack(track)

        val stored = setup.anime.getTracks(seriesId).single()
        stored.updatedBy shouldBe "device-a"
        stored.rowVersion shouldBe 1L
        val expectedPayload =
            """{"series_id":$seriesId,"tracker_id":1,"remote_id":100,"remote_url":"https://kitsu.example/track/100","library_id":null,"title":"Cowboy Bebop","status":1,"score":8.0,"last_episode_text":"E1","episodes_watched":1,"start_date":null,"finish_date":null,"private":false}"""
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:anime_track:${stored.id}:1",
                entityKind = "anime_track",
                entityId = stored.id,
                opType = "upsert",
                payloadJson = expectedPayload,
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `drama mark watched writes episode and show promotion outbox rows, repeat writes nothing`() = runTest {
        val setup = setup()
        val (showId, first) = dramaShowWithTwoEpisodes(setup)

        setup.drama.markEpisodeWatched(first, true, now)
        setup.drama.markEpisodeWatched(first, true, now)

        setup.built.version("drama_episode", first).let { (version, _, updatedBy) ->
            version shouldBe 2L
            updatedBy shouldBe "device-a"
        }
        setup.built.version("drama_show", showId).let { (version, _, updatedBy) ->
            version shouldBe 2L
            updatedBy shouldBe "device-a"
        }
        setup.database.outboxRows() shouldContainExactlyInAnyOrder listOf(
            OutboxRow(
                opId = "device-a:drama_episode:$first:2",
                entityKind = "drama_episode",
                entityId = first,
                opType = "upsert",
                payloadJson = """{"user_watched":true,"user_watched_at":1717286400000}""",
                baseRowVersion = 1,
                deviceId = "device-a",
                status = "pending",
            ),
            OutboxRow(
                opId = "device-a:drama_show:$showId:2",
                entityKind = "drama_show",
                entityId = showId,
                opType = "upsert",
                payloadJson = """{"user_status":1}""",
                baseRowVersion = 1,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `concurrent drama favorite changes mint distinct op ids`() = runTest {
        val setup = setup()
        val (showId, _) = dramaShowWithTwoEpisodes(setup)

        // M1: same stale-snapshot race as the anime status path — the
        // favorite snapshot is now read inside the transaction.
        awaitAll(
            async { setup.drama.setFavorite(showId, now) },
            async { setup.drama.setFavorite(showId, Instant.parse("2024-06-03T00:00:00Z")) },
        )

        setup.built.version("drama_show", showId).first shouldBe 3L
        setup.database.outboxRows().map { it.opId } shouldContainExactlyInAnyOrder listOf(
            "device-a:drama_show:$showId:2",
            "device-a:drama_show:$showId:3",
        )
    }

    @Test
    fun `drama track upsert writes an outbox row, identical upsert writes nothing`() = runTest {
        val setup = setup()
        val (showId, _) = dramaShowWithTwoEpisodes(setup)
        val track = DramaTrack(
            id = 0,
            seriesId = showId,
            trackerId = 1,
            remoteId = 100,
            remoteUrl = "https://tvmaze.example/track/100",
            libraryId = null,
            title = "Show",
            status = 1,
            score = 8.0,
            lastEpisodeText = "E1",
            episodesWatched = 1,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = null,
            rowVersion = 0,
            updatedBy = null,
        )

        setup.drama.upsertTrack(track)
        setup.drama.upsertTrack(track)

        val stored = setup.drama.getTracks(showId).single()
        stored.updatedBy shouldBe "device-a"
        stored.rowVersion shouldBe 1L
        val expectedPayload =
            """{"series_id":$showId,"tracker_id":1,"remote_id":100,"remote_url":"https://tvmaze.example/track/100","library_id":null,"title":"Show","status":1,"score":8.0,"last_episode_text":"E1","episodes_watched":1,"start_date":null,"finish_date":null,"private":false}"""
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:drama_track:${stored.id}:1",
                entityKind = "drama_track",
                entityId = stored.id,
                opType = "upsert",
                payloadJson = expectedPayload,
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    private suspend fun animeSeriesWithTwoEpisodes(setup: Setup): Pair<Long, Long> {
        val seriesId = setup.anime.insertSeries(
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
        val seasonId = setup.anime.getSeasons(seriesId).single().id
        val first = setup.anime.insertEpisode(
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
        setup.anime.insertEpisode(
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
        return seriesId to first
    }

    private suspend fun dramaShowWithTwoEpisodes(setup: Setup): Pair<Long, Long> {
        val showId = setup.drama.insertShow(
            provider = "tvmaze",
            remoteId = "1",
            remoteTitle = "Show",
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteCountry = null,
            remoteShowType = null,
            remoteNetwork = null,
            remoteOriginalLanguage = null,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteCover = null,
            remoteBanner = null,
            remoteEpisodeCount = 2,
            remoteDurationMin = null,
            remoteStudios = null,
            remoteGenres = null,
            remoteMemo = JsonObject(emptyMap()),
        )
        val seasonId = setup.drama.getSeasons(showId).single().id
        val first = setup.drama.insertEpisode(
            showId = showId,
            seasonId = seasonId,
            numberText = "1",
            numberSort = 1.0,
            absoluteNumber = 1,
            broadcastOrder = null,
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
        setup.drama.insertEpisode(
            showId = showId,
            seasonId = seasonId,
            numberText = "2",
            numberSort = 2.0,
            absoluteNumber = 2,
            broadcastOrder = null,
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
        return showId to first
    }

    @Test
    fun `manga notes update writes an outbox row, repeat and metadata-only write nothing`() = runTest {
        val setup = setup()
        val id = setup.built.favoriteMangaId

        setup.manga.update(MangaUpdate(id) { notes = "catatan baru" })
        setup.manga.update(MangaUpdate(id) { notes = "catatan baru" })
        setup.manga.update(MangaUpdate(id) { lastUpdate = now })

        setup.built.version("manga", id).let { (version, _, updatedBy) ->
            version shouldBe 1L
            updatedBy shouldBe "device-a"
        }
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:manga:$id:1",
                entityKind = "manga",
                entityId = id,
                opType = "upsert",
                payloadJson = """{"user_notes":"catatan baru"}""",
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `manga favorite change writes an outbox row with the favorite time`() = runTest {
        val setup = setup()
        val id = setup.built.nullsMangaId

        setup.manga.update(MangaUpdate(id) { favoriteAt = now })

        setup.built.version("manga", id).let { (version, _, updatedBy) ->
            version shouldBe 1L
            updatedBy shouldBe "device-a"
        }
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:manga:$id:1",
                entityKind = "manga",
                entityId = id,
                opType = "upsert",
                payloadJson = """{"user_favorite_at":1717286400000}""",
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `manga viewer flags set then reset writes an outbox row each, second reset writes nothing`() = runTest {
        val setup = setup()
        val id = setup.built.favoriteMangaId

        setup.manga.update(MangaUpdate(id) { viewerFlags = 4 })
        setup.manga.resetViewerFlags()
        setup.manga.resetViewerFlags()

        setup.built.version("manga", id).let { (version, _, updatedBy) ->
            version shouldBe 2L
            updatedBy shouldBe "device-a"
        }
        setup.database.outboxRows() shouldContainExactlyInAnyOrder listOf(
            OutboxRow(
                opId = "device-a:manga:$id:1",
                entityKind = "manga",
                entityId = id,
                opType = "upsert",
                payloadJson = """{"user_reader_flags":4}""",
                baseRowVersion = 0,
                deviceId = "device-a",
                status = "pending",
            ),
            OutboxRow(
                opId = "device-a:manga:$id:2",
                entityKind = "manga",
                entityId = id,
                opType = "upsert",
                payloadJson = """{"user_reader_flags":0}""",
                baseRowVersion = 1,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `collection rule update writes an outbox row, identical update writes nothing`() = runTest {
        val setup = setup()
        val id = setup.rule.insert(
            name = "Rule",
            mediaKind = "manga",
            ruleJson = "{}",
            ruleVersion = 1,
            isDynamic = false,
            sortOrder = 0,
            createdAt = now,
        )

        setup.rule.update(id, "Rule 2", "manga", "{}", 1, false, 0, now)
        setup.rule.update(id, "Rule 2", "manga", "{}", 1, false, 0, now)

        setup.built.version("collection_rule", id).let { (version, _, updatedBy) ->
            version shouldBe 2L
            updatedBy shouldBe "device-a"
        }
        val expectedPayload =
            """{"name":"Rule 2","rule_json":"{}","rule_version":1,"is_dynamic":false,"sort_order":0}"""
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:collection_rule:$id:2",
                entityKind = "collection_rule",
                entityId = id,
                opType = "upsert",
                payloadJson = expectedPayload,
                baseRowVersion = 1,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `reading profile update writes an outbox row, identical update writes nothing`() = runTest {
        val setup = setup()
        val id = setup.profile.insert(
            name = "Profile",
            settingsJson = "{}",
            isDefault = false,
            createdAt = now,
        )

        setup.profile.update(id, "Profile 2", "{}", now)
        setup.profile.update(id, "Profile 2", "{}", now)

        setup.built.version("reading_profile", id).let { (version, _, updatedBy) ->
            version shouldBe 2L
            updatedBy shouldBe "device-a"
        }
        setup.database.outboxRows() shouldBe listOf(
            OutboxRow(
                opId = "device-a:reading_profile:$id:2",
                entityKind = "reading_profile",
                entityId = id,
                opType = "upsert",
                payloadJson = """{"name":"Profile 2","settings_json":"{}"}""",
                baseRowVersion = 1,
                deviceId = "device-a",
                status = "pending",
            ),
        )
    }

    @Test
    fun `writer rejects a duplicate op id`() = runTest {
        val setup = setup()

        setup.writer.record("manga", 1, "upsert", "{}", 1, now)
        val thrown = try {
            setup.writer.record("manga", 1, "upsert", "{}", 1, now)
            null
        } catch (e: Exception) {
            e
        }
        checkNotNull(thrown).message.orEmpty() shouldContain "UNIQUE"
    }

    @Test
    fun `pending count reflects written ops`() = runTest {
        val setup = setup()
        val outbox = SyncOutboxRepositoryImpl(setup.writer)

        outbox.pendingCount() shouldBe 0L
        setup.chapter.update(ChapterUpdate(setup.built.inProgressChapterId) { read = true })
        outbox.pendingCount() shouldBe 1L
    }

    private data class OutboxRow(
        val opId: String,
        val entityKind: String,
        val entityId: Long,
        val opType: String,
        val payloadJson: String,
        val baseRowVersion: Long,
        val deviceId: String,
        val status: String,
    )

    private fun mapOutboxRow(
        @Suppress("UNUSED_PARAMETER") id: Long,
        opId: String,
        entityKind: String,
        entityId: Long,
        opType: String,
        payloadJson: String,
        baseRowVersion: Long,
        @Suppress("UNUSED_PARAMETER") createdAt: Long,
        deviceId: String,
        status: String,
        @Suppress("UNUSED_PARAMETER") attempts: Long,
    ): OutboxRow = OutboxRow(opId, entityKind, entityId, opType, payloadJson, baseRowVersion, deviceId, status)

    private fun Database.outboxRows(): List<OutboxRow> {
        return sync_outboxQueries.getPendingOps(::mapOutboxRow).executeAsList()
    }

    private fun MigrationTestFixture.V20Fixture.version(
        table: String,
        id: Long,
        idColumn: String = "id",
    ): Triple<Long, Long?, String?> {
        // Table and column names come from a fixed allowlist in this test
        // file, never from user input.
        require(
            table in setOf(
                "manga",
                "chapter",
                "history",
                "manga_track",
                "anime_series",
                "anime_episode",
                "drama_show",
                "drama_episode",
                "collection_rule",
                "reading_profile",
            ),
        )
        require(idColumn in setOf("id", "chapter_id"))
        return driver.executeQuery(
            null,
            "SELECT row_version, updated_at, updated_by FROM $table WHERE $idColumn = ?",
            { cursor ->
                check(cursor.next().value) { "No row in $table for id $id" }
                QueryResult.Value(Triple(cursor.getLong(0) ?: 0L, cursor.getLong(1), cursor.getString(2)))
            },
            1,
        ) { bindLong(0, id) }.value
    }
}
