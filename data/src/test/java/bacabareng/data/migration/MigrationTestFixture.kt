package bacabareng.data.migration

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import bacabareng.data.Chapter
import bacabareng.data.Database
import bacabareng.data.History
import bacabareng.data.InstantColumnAdapter
import bacabareng.data.IntColumnAdapter
import bacabareng.data.Manga
import bacabareng.data.Manga_track
import bacabareng.data.MemoColumnAdapter
import bacabareng.data.StringListColumnAdapter
import bacabareng.data.UpdateStrategyColumnAdapter
import bacabareng.data.manga.MangaMapper
import com.bacabareng.app.source.model.UpdateStrategy
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

/**
 * Builds a v20 database with the edge cases of 05-data-model-and-migrations.md
 * §8.3 (F-01–F-12) and verifies it survives a migration untouched.
 *
 * Data is written through the generated SQLDelight queries so the column
 * adapters (Instant, List<String>, JsonObject) apply exactly like production.
 * Raw SQL is only used where the fixture itself needs a raw value (view
 * aggregates, PRAGMA user_version, sqlite_master).
 */
class MigrationTestFixture {

    val base: Instant = Instant.parse("2024-06-01T00:00:00Z")

    fun createDriver(): JdbcSqliteDriver {
        return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { driver ->
            driver.execute(null, "PRAGMA foreign_keys=ON", 0)
        }
    }

    fun createDatabase(driver: SqlDriver): Database {
        return Database(
            driver = driver,
            historyAdapter = History.Adapter(
                read_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            mangaAdapter = Manga.Adapter(
                remote_genreAdapter = StringListColumnAdapter,
                remote_update_strategyAdapter = UpdateStrategyColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_favorite_atAdapter = InstantColumnAdapter,
                state_chapter_last_updateAdapter = InstantColumnAdapter,
                state_chapter_next_updateAdapter = InstantColumnAdapter,
                state_cover_last_modifiedAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            chapterAdapter = Chapter.Adapter(
                remote_date_uploadAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_last_page_readAdapter = IntColumnAdapter,
                state_date_fetchAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            manga_trackAdapter = Manga_track.Adapter(
                start_dateAdapter = InstantColumnAdapter,
                finish_dateAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_seriesAdapter = Anime_series.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_studiosAdapter = StringListColumnAdapter,
                remote_genresAdapter = StringListColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_favorite_atAdapter = InstantColumnAdapter,
                user_started_atAdapter = InstantColumnAdapter,
                user_finished_atAdapter = InstantColumnAdapter,
                state_last_updateAdapter = InstantColumnAdapter,
                state_next_airingAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_seasonAdapter = Anime_season.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_episodeAdapter = Anime_episode.Adapter(
                air_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_watched_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_trackAdapter = Anime_track.Adapter(
                start_dateAdapter = InstantColumnAdapter,
                finish_dateAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_showAdapter = Drama_show.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_studiosAdapter = StringListColumnAdapter,
                remote_genresAdapter = StringListColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_favorite_atAdapter = InstantColumnAdapter,
                user_started_atAdapter = InstantColumnAdapter,
                user_finished_atAdapter = InstantColumnAdapter,
                state_last_updateAdapter = InstantColumnAdapter,
                state_next_airingAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_seasonAdapter = Drama_season.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_episodeAdapter = Drama_episode.Adapter(
                air_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_watched_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_trackAdapter = Drama_track.Adapter(
                start_dateAdapter = InstantColumnAdapter,
                finish_dateAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            collection_ruleAdapter = Collection_rule.Adapter(
                created_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            media_enrichmentAdapter = Media_enrichment.Adapter(
                fetched_atAdapter = InstantColumnAdapter,
            ),
            media_availabilityAdapter = Media_availability.Adapter(
                fetched_atAdapter = InstantColumnAdapter,
                expires_atAdapter = InstantColumnAdapter,
            ),
            activity_eventAdapter = Activity_event.Adapter(
                occurred_atAdapter = InstantColumnAdapter,
            ),
            reading_profileAdapter = Reading_profile.Adapter(
                created_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
        )
    }

    /** Builds a v20 database from the frozen snapshot and fills it with the §8.3 fixture. */
    fun buildV20(): V20Fixture {
        val driver = createDriver()
        // Migrations 1-20 assume the legacy Mihon schema (mangas, manga_sync)
        // and fail on an empty database, so v20 is built from the frozen
        // snapshot of the v20 .sq files instead of migrate(driver, 0, 20).
        val schema = javaClass.classLoader
            ?.getResourceAsStream("bacabareng/data/migration/v20-schema.sql")
            ?.bufferedReader()?.readText()
            ?: error("v20-schema.sql test resource not found")
        driver.execute(null, schema, 0)
        driver.execute(null, "PRAGMA user_version = 20", 0)
        driver.queryLong("PRAGMA user_version") shouldBe 20L
        val database = createDatabase(driver)

        with(database) {
            sourceQueries.upsert(id = 1, name = "Source A", language = "en")
            sourceQueries.upsert(id = 2, name = "Source B", language = "id")

            // F-01: favorite with favorite_at = 0 (UNKNOWN_FAVORITE_AT). 19.sqm
            // exempts this column from the 0 -> NULL rule; a migration that
            // "cleans" zeros blindly breaks it.
            val favoriteMangaId = mangaQueries.insertReturningId(
                sourceId = 1,
                remoteUrl = "https://example.com/manga-fav",
                remoteTitle = "Same Title",
                remoteAuthor = "Author A",
                remoteArtist = "Artist A",
                remoteDescription = "Description A",
                remoteGenre = listOf("Action", "Drama"),
                remoteStatus = 1,
                remoteCover = "https://example.com/cover.jpg",
                remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
                remoteMemo = JsonObject(emptyMap()),
                userFavoriteAt = Instant.fromEpochMilliseconds(0),
                userNotes = "catatan",
                userReaderFlags = 0,
                userChapterFlags = 0,
                stateChapterLastUpdate = base,
                stateChapterNextUpdate = null,
                stateChapterFetchInterval = 7,
                stateCoverLastModified = null,
                stateInitialized = true,
            ).executeAsOne()

            // F-03: every nullable remote field NULL.
            val nullsMangaId = mangaQueries.insertReturningId(
                sourceId = 1,
                remoteUrl = "https://example.com/manga-nulls",
                remoteTitle = "Null Fields",
                remoteAuthor = null,
                remoteArtist = null,
                remoteDescription = null,
                remoteGenre = null,
                remoteStatus = 0,
                remoteCover = null,
                remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
                remoteMemo = JsonObject(emptyMap()),
                userFavoriteAt = null,
                userNotes = "",
                userReaderFlags = 0,
                userChapterFlags = 0,
                stateChapterLastUpdate = null,
                stateChapterNextUpdate = null,
                stateChapterFetchInterval = 0,
                stateCoverLastModified = null,
                stateInitialized = false,
            ).executeAsOne()

            // F-09: same title, different source — must stay two rows.
            val sameTitleOtherSourceId = mangaQueries.insertReturningId(
                sourceId = 2,
                remoteUrl = "https://example.com/manga-same-title",
                remoteTitle = "Same Title",
                remoteAuthor = "Author B",
                remoteArtist = null,
                remoteDescription = null,
                remoteGenre = listOf("Action"),
                remoteStatus = 1,
                remoteCover = null,
                remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
                remoteMemo = JsonObject(emptyMap()),
                userFavoriteAt = base,
                userNotes = "",
                userReaderFlags = 0,
                userChapterFlags = 0,
                stateChapterLastUpdate = null,
                stateChapterNextUpdate = null,
                stateChapterFetchInterval = 0,
                stateCoverLastModified = null,
                stateInitialized = true,
            ).executeAsOne()

            // F-10: non-library manga with a read chapter, and one without chapters.
            val nonLibraryReadId = mangaQueries.insertReturningId(
                sourceId = 1,
                remoteUrl = "https://example.com/manga-read-not-library",
                remoteTitle = "Read Outside Library",
                remoteAuthor = null,
                remoteArtist = null,
                remoteDescription = null,
                remoteGenre = null,
                remoteStatus = 1,
                remoteCover = null,
                remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
                remoteMemo = JsonObject(emptyMap()),
                userFavoriteAt = null,
                userNotes = "",
                userReaderFlags = 0,
                userChapterFlags = 0,
                stateChapterLastUpdate = null,
                stateChapterNextUpdate = null,
                stateChapterFetchInterval = 0,
                stateCoverLastModified = null,
                stateInitialized = true,
            ).executeAsOne()
            val nonLibraryNoChaptersId = mangaQueries.insertReturningId(
                sourceId = 1,
                remoteUrl = "https://example.com/manga-no-chapters",
                remoteTitle = "No Chapters",
                remoteAuthor = null,
                remoteArtist = null,
                remoteDescription = null,
                remoteGenre = null,
                remoteStatus = 0,
                remoteCover = null,
                remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
                remoteMemo = JsonObject(emptyMap()),
                userFavoriteAt = null,
                userNotes = "",
                userReaderFlags = 0,
                userChapterFlags = 0,
                stateChapterLastUpdate = null,
                stateChapterNextUpdate = null,
                stateChapterFetchInterval = 0,
                stateCoverLastModified = null,
                stateInitialized = false,
            ).executeAsOne()

            val firstChapterId = chapterQueries.insertReturningId(
                mangaId = favoriteMangaId,
                remoteUrl = "https://example.com/manga-fav/1",
                remoteName = "Chapter 1",
                remoteScanlator = "Scanlator X",
                remoteChapterNumber = 1.0,
                remoteDateUpload = base,
                remoteOrder = 1,
                remoteMemo = JsonObject(emptyMap()),
                userRead = true,
                userBookmark = true,
                userLastPageRead = 0,
                stateDateFetch = base,
            ).executeAsOne()

            // F-04: unrecognized number (-1), no upload date, mid-read but unread.
            val inProgressChapterId = chapterQueries.insertReturningId(
                mangaId = favoriteMangaId,
                remoteUrl = "https://example.com/manga-fav/x",
                remoteName = "Special?",
                remoteScanlator = null,
                remoteChapterNumber = -1.0,
                remoteDateUpload = null,
                remoteOrder = 2,
                remoteMemo = JsonObject(emptyMap()),
                userRead = false,
                userBookmark = false,
                userLastPageRead = 5,
                stateDateFetch = base,
            ).executeAsOne()

            chapterQueries.insertReturningId(
                mangaId = favoriteMangaId,
                remoteUrl = "https://example.com/manga-fav/2",
                remoteName = "Chapter 2",
                remoteScanlator = "Scanlator X",
                remoteChapterNumber = 2.0,
                remoteDateUpload = base,
                remoteOrder = 3,
                remoteMemo = JsonObject(emptyMap()),
                userRead = false,
                userBookmark = false,
                userLastPageRead = 0,
                stateDateFetch = base,
            ).executeAsOne()

            val readChapterId = chapterQueries.insertReturningId(
                mangaId = nonLibraryReadId,
                remoteUrl = "https://example.com/manga-read-not-library/1",
                remoteName = "Chapter 1",
                remoteScanlator = null,
                remoteChapterNumber = 1.0,
                remoteDateUpload = base,
                remoteOrder = 1,
                remoteMemo = JsonObject(emptyMap()),
                userRead = true,
                userBookmark = false,
                userLastPageRead = 0,
                stateDateFetch = base,
            ).executeAsOne()

            // F-05: one reset history row (read_at NULL, duration kept) and one normal row.
            historyQueries.upsert(chapterId = firstChapterId, readAt = base, readDuration = 42_000)
            historyQueries.upsert(chapterId = inProgressChapterId, readAt = null, readDuration = 5_000)

            // F-06: tracker rows with NULL library_id, score 0, private 1.
            manga_trackQueries.upsert(
                mangaId = favoriteMangaId,
                trackerId = 1,
                remoteId = 21,
                remoteUrl = "https://myanimelist.net/manga/21",
                libraryId = null,
                title = "Same Title",
                lastChapterRead = 1.0,
                totalChapters = 12,
                status = 1,
                score = 0.0,
                startDate = null,
                finishDate = null,
                private = true,
            )
            manga_trackQueries.upsert(
                mangaId = favoriteMangaId,
                trackerId = 2,
                remoteId = 101,
                remoteUrl = "https://anilist.co/manga/101",
                libraryId = 123,
                title = "Same Title",
                lastChapterRead = 1.0,
                totalChapters = 12,
                status = 1,
                score = 8.5,
                startDate = base,
                finishDate = null,
                private = false,
            )
            manga_trackQueries.upsert(
                mangaId = favoriteMangaId,
                trackerId = 3,
                remoteId = 7,
                remoteUrl = "https://kitsu.io/manga/7",
                libraryId = null,
                title = "Same Title",
                lastChapterRead = 0.0,
                totalChapters = 0,
                status = 0,
                score = 0.0,
                startDate = null,
                finishDate = null,
                private = false,
            )

            // F-07: system category (id 0) + two user categories, both linked.
            categoryQueries.insert(name = "Kategori A", flags = 0)
            categoryQueries.insert(name = "Kategori B", flags = 0)
            val categories = categoryQueries.getCategories().executeAsList()
            categories.map { it.id } shouldContainExactlyInAnyOrder listOf(0L, 1L, 2L)
            manga_categoryQueries.insert(mangaId = favoriteMangaId, categoryId = 1)
            manga_categoryQueries.insert(mangaId = favoriteMangaId, categoryId = 2)

            // F-08: extension_store with and without icon_url (20.sqm column).
            extension_storeQueries.upsert(
                indexUrl = "https://a.example/repo.json",
                name = "Repo A",
                badgeLabel = "A",
                signingKey = "key-a",
                contactWebsite = "https://a.example",
                contactDiscord = null,
                isLegacy = false,
                extensionListUrl = null,
                iconUrl = null,
            )
            extension_storeQueries.upsert(
                indexUrl = "https://b.example/repo.json",
                name = "Repo B",
                badgeLabel = "B",
                signingKey = "key-b",
                contactWebsite = "https://b.example",
                contactDiscord = null,
                isLegacy = true,
                extensionListUrl = "https://b.example/list.json",
                iconUrl = "https://b.example/icon.png",
            )

            // F-11: one excluded scanlator.
            excluded_scanlatorQueries.insert(mangaId = favoriteMangaId, scanlator = "Scanlator X")

            // F-12: volume — 50 manga, 500 chapters, 20 history rows.
            val volumeChapterIds = mutableListOf<Long>()
            repeat(50) { mangaIndex ->
                val mangaId = mangaQueries.insertReturningId(
                    sourceId = 1,
                    remoteUrl = "https://example.com/volume/$mangaIndex",
                    remoteTitle = "Volume Manga $mangaIndex",
                    remoteAuthor = null,
                    remoteArtist = null,
                    remoteDescription = null,
                    remoteGenre = listOf("Comedy"),
                    remoteStatus = 1,
                    remoteCover = null,
                    remoteUpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
                    remoteMemo = JsonObject(emptyMap()),
                    userFavoriteAt = null,
                    userNotes = "",
                    userReaderFlags = 0,
                    userChapterFlags = 0,
                    stateChapterLastUpdate = null,
                    stateChapterNextUpdate = null,
                    stateChapterFetchInterval = 0,
                    stateCoverLastModified = null,
                    stateInitialized = true,
                ).executeAsOne()
                repeat(10) { chapterIndex ->
                    val chapterId = chapterQueries.insertReturningId(
                        mangaId = mangaId,
                        remoteUrl = "https://example.com/volume/$mangaIndex/${chapterIndex + 1}",
                        remoteName = "Chapter ${chapterIndex + 1}",
                        remoteScanlator = null,
                        remoteChapterNumber = (chapterIndex + 1).toDouble(),
                        remoteDateUpload = base,
                        remoteOrder = (chapterIndex + 1).toLong(),
                        remoteMemo = JsonObject(emptyMap()),
                        userRead = chapterIndex == 0,
                        userBookmark = false,
                        userLastPageRead = 0,
                        stateDateFetch = base,
                    ).executeAsOne()
                    if (volumeChapterIds.size < 20) volumeChapterIds += chapterId
                }
            }
            volumeChapterIds.forEach { chapterId ->
                historyQueries.upsert(chapterId = chapterId, readAt = base, readDuration = 1_000)
            }

            return V20Fixture(
                driver = driver,
                database = database,
                favoriteMangaId = favoriteMangaId,
                nullsMangaId = nullsMangaId,
                sameTitleOtherSourceId = sameTitleOtherSourceId,
                nonLibraryReadId = nonLibraryReadId,
                nonLibraryNoChaptersId = nonLibraryNoChaptersId,
                firstChapterId = firstChapterId,
                inProgressChapterId = inProgressChapterId,
                readChapterId = readChapterId,
                viewSnapshot = viewSnapshot(driver),
            )
        }
    }

    fun viewSnapshot(driver: SqlDriver): ViewSnapshot {
        return ViewSnapshot(
            libraryCount = driver.queryLong("SELECT count(*) FROM libraryView"),
            libraryTotalChapters = driver.queryLong("SELECT coalesce(sum(totalCount), 0) FROM libraryView"),
            libraryReadChapters = driver.queryLong("SELECT coalesce(sum(readCount), 0) FROM libraryView"),
            libraryBookmarks = driver.queryLong("SELECT coalesce(sum(bookmarkCount), 0) FROM libraryView"),
            updatesCount = driver.queryLong("SELECT count(*) FROM updatesView"),
            historyCount = driver.queryLong("SELECT count(*) FROM historyView"),
            historyReadDuration = driver.queryLong("SELECT coalesce(sum(readDuration), 0) FROM historyView"),
        )
    }

    data class ViewSnapshot(
        val libraryCount: Long,
        val libraryTotalChapters: Long,
        val libraryReadChapters: Long,
        val libraryBookmarks: Long,
        val updatesCount: Long,
        val historyCount: Long,
        val historyReadDuration: Long,
    )

    data class V20Fixture(
        val driver: SqlDriver,
        val database: Database,
        val favoriteMangaId: Long,
        val nullsMangaId: Long,
        val sameTitleOtherSourceId: Long,
        val nonLibraryReadId: Long,
        val nonLibraryNoChaptersId: Long,
        val firstChapterId: Long,
        val inProgressChapterId: Long,
        val readChapterId: Long,
        val viewSnapshot: ViewSnapshot,
    ) {
        /** Re-checks every F-case against [database] after a migration. */
        fun verify() {
            with(database) {
                mangaQueries.getMangaById(favoriteMangaId, MangaMapper::mapManga).executeAsOne().let { manga ->
                    manga.favoriteAt shouldBe Instant.fromEpochMilliseconds(0)
                    manga.title shouldBe "Same Title"
                    manga.notes shouldBe "catatan"
                    manga.genre shouldBe listOf("Action", "Drama")
                }
                mangaQueries.getMangaById(nullsMangaId, MangaMapper::mapManga).executeAsOne().let { manga ->
                    manga.author shouldBe null
                    manga.artist shouldBe null
                    manga.description shouldBe null
                    manga.genre shouldBe null
                    manga.favoriteAt shouldBe null
                }
                mangaQueries.getMangaById(sameTitleOtherSourceId, MangaMapper::mapManga).executeAsOne().let { manga ->
                    manga.title shouldBe "Same Title"
                    manga.source shouldBe 2L
                }
                mangaQueries.getMangaById(nonLibraryReadId, MangaMapper::mapManga).executeAsOne().let { manga ->
                    manga.favoriteAt shouldBe null
                }
                mangaQueries.getMangaById(nonLibraryNoChaptersId, MangaMapper::mapManga).executeAsOne().let { manga ->
                    manga.favoriteAt shouldBe null
                }

                chapterQueries.getChapterById(inProgressChapterId, ::mapChapterForTest).executeAsOne().let { chapter ->
                    chapter.chapterNumber shouldBe -1.0
                    chapter.dateUpload shouldBe null
                    chapter.lastPageRead shouldBe 5
                    chapter.read shouldBe false
                }
                chapterQueries.getChapterById(firstChapterId, ::mapChapterForTest).executeAsOne().let { chapter ->
                    chapter.read shouldBe true
                    chapter.bookmark shouldBe true
                }

                historyQueries.getHistoryByMangaId(favoriteMangaId) { id, chapterId, readAt, readDuration ->
                    Triple(id, chapterId, readAt to readDuration)
                }.executeAsList().let { rows ->
                    rows.size shouldBe 2
                    rows.single { it.second == inProgressChapterId }.third.let { (readAt, duration) ->
                        readAt shouldBe null
                        duration shouldBe 5_000L
                    }
                    rows.single { it.second == firstChapterId }.third.let { (readAt, duration) ->
                        readAt shouldBe Instant.parse("2024-06-01T00:00:00Z")
                        duration shouldBe 42_000L
                    }
                }

                manga_trackQueries.getTracksByMangaId(favoriteMangaId) {
                        id,
                        mangaId,
                        trackerId,
                        remoteId,
                        remoteUrl,
                        libraryId,
                        title,
                        lastChapterRead,
                        totalChapters,
                        status,
                        score,
                        startDate,
                        finishDate,
                        private,
                    ->
                    TrackRow(trackerId, remoteId, libraryId, score, private)
                }.executeAsList().let { tracks ->
                    tracks.size shouldBe 3
                    tracks.single { it.trackerId == 1L }.let { track ->
                        track.libraryId shouldBe null
                        track.score shouldBe 0.0
                        track.private shouldBe true
                    }
                    tracks.single { it.trackerId == 2L }.libraryId shouldBe 123L
                }

                categoryQueries.getCategories().executeAsList().map { it.id } shouldContainExactlyInAnyOrder
                    listOf(0L, 1L, 2L)
                categoryQueries.getCategoriesByMangaId(favoriteMangaId).executeAsList().size shouldBe 2

                extension_storeQueries.getAll().executeAsList().let { stores ->
                    stores.size shouldBe 2
                    stores.single { it.index_url == "https://a.example/repo.json" }.icon_url shouldBe null
                    stores.single { it.index_url == "https://b.example/repo.json" }.icon_url shouldBe
                        "https://b.example/icon.png"
                }

                sourceQueries.findAll().executeAsList().size shouldBe 2
                excluded_scanlatorQueries.getExcludedScanlatorsByMangaId(favoriteMangaId).executeAsList() shouldBe
                    listOf("Scanlator X")

                driver.queryLong("SELECT count(*) FROM manga") shouldBe 55L
                driver.queryLong("SELECT count(*) FROM chapter") shouldBe 504L
                driver.queryLong("SELECT count(*) FROM history") shouldBe 22L
                driver.queryLong("SELECT count(*) FROM manga_track") shouldBe 3L

                // The read-but-not-in-library manga still resolves through its query.
                mangaQueries.getReadMangaNotInLibrary(MangaMapper::mapManga).executeAsList()
                    .map { it.id } shouldContainExactlyInAnyOrder listOf(nonLibraryReadId)

                MigrationTestFixture().viewSnapshot(driver) shouldBe viewSnapshot
            }
        }

        private data class TrackRow(
            val trackerId: Long,
            val remoteId: Long,
            val libraryId: Long?,
            val score: Double,
            val private: Boolean,
        )
    }

    companion object {
        fun SqlDriver.queryLong(sql: String): Long {
            return executeQuery(null, sql, { cursor ->
                check(cursor.next()) { "Expected one row for: $sql" }
                cursor.getLong(0) ?: 0L
            }, 0).value
        }

        fun SqlDriver.queryStrings(sql: String): List<String> {
            return executeQuery(null, sql, { cursor ->
                buildList {
                    while (cursor.next()) {
                        add(cursor.getString(0).orEmpty())
                    }
                }
            }, 0).value
        }
    }
}

private fun mapChapterForTest(
    id: Long,
    mangaId: Long,
    remoteUrl: String,
    remoteName: String,
    remoteScanlator: String?,
    remoteChapterNumber: Double,
    remoteDateUpload: Instant?,
    remoteOrder: Long,
    remoteMemo: JsonObject,
    userRead: Boolean,
    userBookmark: Boolean,
    userLastPageRead: Int,
    stateDateFetch: Instant,
) = bacabareng.domain.chapter.model.Chapter(
    id = id,
    mangaId = mangaId,
    read = userRead,
    bookmark = userBookmark,
    lastPageRead = userLastPageRead,
    dateFetch = stateDateFetch,
    sourceOrder = remoteOrder,
    url = remoteUrl,
    name = remoteName,
    dateUpload = remoteDateUpload,
    chapterNumber = remoteChapterNumber,
    scanlator = remoteScanlator,
    memo = remoteMemo,
)
