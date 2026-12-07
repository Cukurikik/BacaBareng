package com.bacabareng.app.data.backup.restore.restorers

import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.drama.model.DramaEpisode
import bacabareng.domain.drama.model.DramaSeason
import bacabareng.domain.drama.model.DramaShow
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.drama.repository.DramaRepository
import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.model.MangaRemoteUpdate
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.manga.model.MangaWithChapterCount
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.WatchStatus
import bacabareng.domain.media.repository.ActivityEvent
import bacabareng.domain.media.repository.ActivityRepository
import com.bacabareng.app.data.backup.models.BackupActivityEvent
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * M-N2: a re-restore used to duplicate every local activity event,
 * because insertStatusChangeEvent writes syncOpId=null and NULL never
 * conflicts in a SQLite UNIQUE, so ON CONFLICT(sync_op_id) could not
 * dedup. ActivityRestorer now dedups on the event content instead.
 * The fake below reproduces the real insert semantics of
 * activity_event.sq (a non-null sync_op_id that is already stored
 * inserts nothing; a null one always inserts) so the test proves the
 * restorer — not the fake — stops the duplication.
 */
@Execution(ExecutionMode.CONCURRENT)
class ActivityRestorerTest {

    /** In-memory ActivityRepository with the real SQL conflict rule. */
    private class FakeActivityRepository : ActivityRepository {
        val stored = mutableListOf<ActivityEvent>()

        override suspend fun recordEvent(
            eventType: String,
            mediaId: MediaId,
            detailJson: String?,
            occurredAt: Instant,
            deviceId: String?,
            syncOpId: String?,
        ): Long? {
            if (syncOpId != null && stored.any { it.syncOpId == syncOpId }) return null
            val id = (stored.size + 1).toLong()
            stored += ActivityEvent(id, eventType, mediaId, detailJson, occurredAt, deviceId, syncOpId)
            return id
        }

        override suspend fun getTimeline(limit: Long): List<ActivityEvent> {
            return stored.sortedByDescending { it.occurredAt }.take(limit.toInt().coerceAtLeast(0))
        }

        override suspend fun getEventsByMedia(mediaId: MediaId): List<ActivityEvent> {
            return stored.filter { it.mediaId == mediaId }
        }
    }

    private class FakeAnimeRepository(private val series: AnimeSeries) : AnimeRepository {
        override suspend fun getSeriesById(id: Long): AnimeSeries = TODO("not needed")
        override fun getSeriesByIdAsFlow(id: Long): Flow<AnimeSeries> = TODO("not needed")
        override suspend fun getSeriesByProviderRemoteId(provider: String, remoteId: String): AnimeSeries? {
            return series.takeIf { it.provider == provider && it.remoteId == remoteId }
        }
        override suspend fun insertSeries(
            provider: String,
            remoteId: String,
            remoteTitle: String,
            remoteSynopsis: String?,
            remoteStatus: Int,
            remoteFormat: Int,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteCover: String?,
            remoteBanner: String?,
            remoteEpisodeCount: Int?,
            remoteDurationMin: Int?,
            remoteStudios: List<String>?,
            remoteGenres: List<String>?,
            remoteMemo: JsonObject,
        ): Long = TODO("not needed")
        override suspend fun getSeasons(seriesId: Long): List<AnimeSeason> = TODO("not needed")
        override suspend fun insertSeason(
            seriesId: Long,
            seasonNumber: Int?,
            kind: String,
            remoteTitle: String?,
            remoteEpisodeCount: Int?,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteMemo: JsonObject,
        ): Long = TODO("not needed")
        override suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode> = TODO("not needed")
        override suspend fun getUpcomingEpisodes(from: Instant, to: Instant): List<UpcomingAnimeEpisode> =
            TODO("not needed")
        override suspend fun getUndatedEpisodes(): List<UpcomingAnimeEpisode> = TODO("not needed")
        override suspend fun insertEpisode(
            seriesId: Long,
            seasonId: Long,
            numberText: String,
            numberSort: Double?,
            absoluteNumber: Int?,
            episodeKind: String,
            remoteTitle: String?,
            remoteSynopsis: String?,
            airDate: Instant?,
            durationMin: Int?,
            remoteUrl: String?,
            remoteMemo: JsonObject,
            watched: Boolean,
            watchedAt: Instant?,
            rewatchCount: Int,
        ): Long = TODO("not needed")
        override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) =
            TODO("not needed")
        override suspend fun getEpisodeById(id: Long): AnimeEpisode = TODO("not needed")
        override suspend fun markEpisodeRewatched(episodeId: Long, watchedAt: Instant?) = TODO("not needed")
        override suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus = TODO("not needed")
        override suspend fun setFavorite(seriesId: Long, favoriteAt: Instant?) = TODO("not needed")
        override suspend fun getLibrary(): List<AnimeSeries> = TODO("not needed")
        override suspend fun getWatchlist(): List<AnimeSeries> = TODO("not needed")
        override suspend fun getWithoutStatus(): List<AnimeSeries> = TODO("not needed")
        override suspend fun getTracks(seriesId: Long): List<AnimeTrack> = TODO("not needed")
        override suspend fun upsertTrack(track: AnimeTrack) = TODO("not needed")
        override suspend fun deleteSeries(seriesId: Long) = TODO("not needed")
    }

    private class FakeMangaRepository : MangaRepository {
        override suspend fun getMangaById(id: Long): Manga = TODO("not needed")
        override fun getMangaByIdAsFlow(id: Long): Flow<Manga> = TODO("not needed")
        override suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga? = null
        override fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?> =
            TODO("not needed")
        override suspend fun getFavorites(): List<Manga> = TODO("not needed")
        override suspend fun getReadMangaNotInLibrary(): List<Manga> = TODO("not needed")
        override suspend fun getLibraryManga(): List<LibraryManga> = TODO("not needed")
        override suspend fun getLibraryMangaByIds(ids: List<Long>): List<LibraryManga> = TODO("not needed")
        override fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>> = TODO("not needed")
        override fun getFavoritesBySourceId(sourceId: Long): Flow<List<Manga>> = TODO("not needed")
        override suspend fun getDuplicateLibraryManga(id: Long, title: String): List<MangaWithChapterCount> =
            TODO("not needed")
        override suspend fun getUpcomingManga(
            statuses: Set<Long>,
            excludedCategories: List<Long>,
            includedCategories: List<Long>,
        ): Flow<List<Manga>> = TODO("not needed")
        override suspend fun resetViewerFlags(): Boolean = TODO("not needed")
        override suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) =
            TODO("not needed")
        override suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>) = TODO("not needed")
        override suspend fun getExcludedScanlators(mangaId: Long): Set<String> = TODO("not needed")
        override suspend fun getMangaWithoutNormalizedTitle(limit: Long): List<Manga> = TODO("not needed")
        override suspend fun updateNormalizedTitle(id: Long, normalizedTitle: String?) = TODO("not needed")
        override suspend fun getMangaForGenreBackfill(limit: Long): List<Pair<Long, List<String>>> =
            TODO("not needed")
        override suspend fun insertMangaGenres(mangaId: Long, genres: List<String>) = TODO("not needed")
        override suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> =
            TODO("not needed")
        override fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>> = TODO("not needed")
        override suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>) =
            TODO("not needed")
        override suspend fun update(update: MangaUpdate): Boolean = TODO("not needed")
        override suspend fun updateRemote(update: MangaRemoteUpdate): Boolean = TODO("not needed")
        override suspend fun updateAll(mangaUpdates: List<MangaUpdate>): Boolean = TODO("not needed")
        override suspend fun insertNetworkManga(manga: List<Manga>): List<Manga> = TODO("not needed")
    }

    private class FakeDramaRepository : DramaRepository {
        override suspend fun getShowById(id: Long): DramaShow = TODO("not needed")
        override fun getShowByIdAsFlow(id: Long): Flow<DramaShow> = TODO("not needed")
        override suspend fun getShowByProviderRemoteId(provider: String, remoteId: String): DramaShow? = null
        override suspend fun insertShow(
            provider: String,
            remoteId: String,
            remoteTitle: String,
            remoteSynopsis: String?,
            remoteStatus: Int,
            remoteCountry: String?,
            remoteShowType: String?,
            remoteNetwork: String?,
            remoteOriginalLanguage: String?,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteCover: String?,
            remoteBanner: String?,
            remoteEpisodeCount: Int?,
            remoteDurationMin: Int?,
            remoteStudios: List<String>?,
            remoteGenres: List<String>?,
            remoteMemo: JsonObject,
        ): Long = TODO("not needed")
        override suspend fun getSeasons(showId: Long): List<DramaSeason> = TODO("not needed")
        override suspend fun insertSeason(
            showId: Long,
            seasonNumber: Int?,
            kind: String,
            remoteTitle: String?,
            remoteEpisodeCount: Int?,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteMemo: JsonObject,
        ): Long = TODO("not needed")
        override suspend fun getEpisodesBySeason(seasonId: Long): List<DramaEpisode> = TODO("not needed")
        override suspend fun insertEpisode(
            showId: Long,
            seasonId: Long,
            numberText: String,
            numberSort: Double?,
            absoluteNumber: Int?,
            broadcastOrder: Int?,
            episodeKind: String,
            remoteTitle: String?,
            remoteSynopsis: String?,
            airDate: Instant?,
            durationMin: Int?,
            remoteUrl: String?,
            remoteMemo: JsonObject,
            watched: Boolean,
            watchedAt: Instant?,
            rewatchCount: Int,
        ): Long = TODO("not needed")
        override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) =
            TODO("not needed")
        override suspend fun setUserStatus(showId: Long, status: WatchStatus): WatchStatus = TODO("not needed")
        override suspend fun setFavorite(showId: Long, favoriteAt: Instant?) = TODO("not needed")
        override suspend fun getLibrary(): List<DramaShow> = TODO("not needed")
        override suspend fun getTracks(showId: Long): List<DramaTrack> = TODO("not needed")
        override suspend fun upsertTrack(track: DramaTrack) = TODO("not needed")
        override suspend fun deleteShow(showId: Long) = TODO("not needed")
    }

    private fun series() = AnimeSeries(
        id = 7,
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
        remoteEpisodeCount = 2,
        remoteDurationMin = 24,
        remoteStudios = null,
        remoteGenres = null,
        remoteMemo = JsonObject(emptyMap()),
        favoriteAt = null,
        notes = "",
        status = WatchStatus.WATCHING,
        score = null,
        startedAt = null,
        finishedAt = null,
        rewatchCount = 0,
        notifyAiring = false,
        lastUpdate = null,
        nextAiring = null,
        initialized = true,
        updatedAt = null,
        rowVersion = 1,
        updatedBy = null,
    )

    private fun restorer(activityRepository: ActivityRepository): ActivityRestorer {
        return ActivityRestorer(
            activityRepository = activityRepository,
            mangaRepository = FakeMangaRepository(),
            animeRepository = FakeAnimeRepository(series()),
            dramaRepository = FakeDramaRepository(),
        )
    }

    private fun statusEvent(occurredAt: Long, syncOpId: String? = null) = BackupActivityEvent(
        eventType = "status_change",
        mediaKind = "anime",
        localId = 0,
        detailJson = """{"from":"watching","to":"completed","reason":"all_episodes_watched"}""",
        occurredAt = occurredAt,
        deviceId = null,
        syncOpId = syncOpId,
        identityKey = "anime:kitsu:1",
    )

    @Test
    fun `restoring the same local event twice stores it once`() {
        runBlocking {
            val activity = FakeActivityRepository()
            val restorer = restorer(activity)
            val events = listOf(statusEvent(occurredAt = 1_717_200_000_000))

            restorer.restore(events)
            restorer.restore(events)

            activity.stored.size shouldBe 1
        }
    }

    @Test
    fun `distinct events are both restored`() {
        runBlocking {
            val activity = FakeActivityRepository()
            val restorer = restorer(activity)

            restorer.restore(
                listOf(
                    statusEvent(occurredAt = 1_717_200_000_000),
                    statusEvent(occurredAt = 1_717_200_001_000),
                ),
            )

            activity.stored.size shouldBe 2
        }
    }

    @Test
    fun `restoring the same synced event twice still stores it once`() {
        runBlocking {
            val activity = FakeActivityRepository()
            val restorer = restorer(activity)
            val events = listOf(statusEvent(occurredAt = 1_717_200_000_000, syncOpId = "device:activity_event:1:1"))

            restorer.restore(events)
            restorer.restore(events)

            activity.stored.size shouldBe 1
        }
    }
}
