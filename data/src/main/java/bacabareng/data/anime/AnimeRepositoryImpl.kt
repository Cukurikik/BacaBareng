package bacabareng.data.anime

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.data.Database
import bacabareng.data.subscribeToOne
import bacabareng.data.sync.SyncOutboxPayload
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.CompletionRule
import bacabareng.domain.media.TitleNormalizer
import bacabareng.domain.media.WatchStatus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AnimeRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : AnimeRepository {

    override suspend fun getSeriesById(id: Long): AnimeSeries {
        // awaitAsOne() throws NullPointerException on an empty result, but
        // callers catch NoSuchElementException for a missing series (the
        // episode screen's NotFound branch), so translate explicitly here.
        return database.anime_seriesQueries.getById(id, AnimeMapper::mapSeries).awaitAsOneOrNull()
            ?: throw NoSuchElementException("No anime series with id $id")
    }

    override fun getSeriesByIdAsFlow(id: Long): Flow<AnimeSeries> {
        return database.anime_seriesQueries.getById(id, AnimeMapper::mapSeries).subscribeToOne()
    }

    override suspend fun getSeriesByProviderRemoteId(provider: String, remoteId: String): AnimeSeries? {
        return database.anime_seriesQueries
            .getByProviderRemoteId(provider, remoteId, AnimeMapper::mapSeries)
            .awaitAsOneOrNull()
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
    ): Long {
        val now = Clock.System.now()
        var seriesId = -1L
        database.transaction {
            seriesId = database.anime_seriesQueries.insertReturningId(
                provider = provider,
                remoteId = remoteId,
                remoteTitle = remoteTitle,
                normalizedTitle = TitleNormalizer.normalize(remoteTitle),
                remoteSynopsis = remoteSynopsis,
                remoteStatus = remoteStatus.toLong(),
                remoteFormat = remoteFormat.toLong(),
                remoteStartDate = remoteStartDate,
                remoteEndDate = remoteEndDate,
                remoteCover = remoteCover,
                remoteBanner = remoteBanner,
                remoteEpisodeCount = remoteEpisodeCount?.toLong(),
                remoteDurationMin = remoteDurationMin?.toLong(),
                remoteStudios = remoteStudios,
                remoteGenres = remoteGenres,
                remoteMemo = remoteMemo,
                userFavoriteAt = null,
                userNotes = "",
                userStatus = WatchStatus.NONE.value.toLong(),
                userScore = null,
                userStartedAt = null,
                userFinishedAt = null,
                userRewatchCount = 0,
                userNotifyAiring = false,
                stateLastUpdate = now,
                stateNextAiring = null,
                stateInitialized = true,
                updatedAt = now,
                rowVersion = 1,
                updatedBy = writer.deviceId,
            ).executeAsOne()
            // §4.2.2a: every series gets an implicit season in the same transaction.
            database.anime_seasonQueries.insertReturningId(
                seriesId = seriesId,
                seasonNumber = null,
                kind = "regular",
                remoteTitle = null,
                remoteEpisodeCount = remoteEpisodeCount?.toLong(),
                remoteStartDate = remoteStartDate,
                remoteEndDate = remoteEndDate,
                remoteMemo = remoteMemo,
                updatedAt = now,
                rowVersion = 1,
                updatedBy = writer.deviceId,
            ).executeAsOne()
            // The main title is mirrored into media_title (§3.5).
            database.media_titleQueries.upsert(
                mediaKind = "anime",
                localId = seriesId,
                title = remoteTitle,
                normalizedTitle = TitleNormalizer.normalize(remoteTitle),
                titleKind = "main",
            )
        }
        return seriesId
    }

    override suspend fun getSeasons(seriesId: Long): List<AnimeSeason> {
        return database.anime_seasonQueries.getBySeriesId(seriesId, AnimeMapper::mapSeason).awaitAsList()
    }

    override suspend fun insertSeason(
        seriesId: Long,
        seasonNumber: Int?,
        kind: String,
        remoteTitle: String?,
        remoteEpisodeCount: Int?,
        remoteStartDate: Instant?,
        remoteEndDate: Instant?,
        remoteMemo: JsonObject,
    ): Long {
        return database.anime_seasonQueries.insertReturningId(
            seriesId = seriesId,
            seasonNumber = seasonNumber?.toLong(),
            kind = kind,
            remoteTitle = remoteTitle,
            remoteEpisodeCount = remoteEpisodeCount?.toLong(),
            remoteStartDate = remoteStartDate,
            remoteEndDate = remoteEndDate,
            remoteMemo = remoteMemo,
            updatedAt = Clock.System.now(),
            rowVersion = 1,
            updatedBy = writer.deviceId,
        ).executeAsOne()
    }

    override suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode> {
        return database.anime_episodeQueries.getBySeasonId(seasonId, AnimeMapper::mapEpisode).awaitAsList()
    }

    override suspend fun getUpcomingEpisodes(from: Instant, to: Instant): List<UpcomingAnimeEpisode> {
        return database.anime_episodeQueries
            .getUpcomingEpisodes(from, to, ::mapUpcomingEpisode)
            .awaitAsList()
    }

    override suspend fun getUndatedEpisodes(): List<UpcomingAnimeEpisode> {
        return database.anime_episodeQueries
            .getUndatedEpisodes(::mapUpcomingEpisode)
            .awaitAsList()
    }

    override suspend fun getEpisodeById(id: Long): AnimeEpisode {
        return database.anime_episodeQueries.getById(id, AnimeMapper::mapEpisode).awaitAsOne()
    }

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
    ): Long {
        return database.anime_episodeQueries.insertReturningId(
            seriesId = seriesId,
            seasonId = seasonId,
            numberText = numberText,
            numberSort = numberSort,
            absoluteNumber = absoluteNumber?.toLong(),
            episodeKind = episodeKind,
            remoteTitle = remoteTitle,
            remoteSynopsis = remoteSynopsis,
            airDate = airDate,
            durationMin = durationMin?.toLong(),
            remoteUrl = remoteUrl,
            remoteMemo = remoteMemo,
            userWatched = watched,
            userWatchedAt = watchedAt,
            userRewatchCount = rewatchCount.toLong(),
            updatedAt = Clock.System.now(),
            rowVersion = 1,
            updatedBy = writer.deviceId,
        ).executeAsOne()
    }

    override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) {
        val now = Clock.System.now()
        database.transaction {
            val episode = database.anime_episodeQueries.getById(episodeId, AnimeMapper::mapEpisode)
                .executeAsOne()
            if (episode.watched == watched && episode.watchedAt == watchedAt) return@transaction
            database.anime_episodeQueries.markWatched(
                userWatched = watched,
                userWatchedAt = watchedAt,
                updatedAt = now,
                updatedBy = writer.deviceId,
                id = episodeId,
            )
            writer.record(
                entityKind = "anime_episode",
                entityId = episodeId,
                opType = "upsert",
                payloadJson = SyncOutboxPayload.episodeWatched(
                    watched = watched,
                    watchedAt = if (watchedAt != episode.watchedAt) watchedAt else null,
                    watchedAtChanged = watchedAt != episode.watchedAt,
                ),
                newRowVersion = episode.rowVersion + 1,
                now = now,
            )
            reevaluateStatus(episode.seriesId, now)
        }
    }

    override suspend fun markEpisodeRewatched(episodeId: Long, watchedAt: Instant?) {
        val now = Clock.System.now()
        database.transaction {
            val episode = database.anime_episodeQueries.getById(episodeId, AnimeMapper::mapEpisode)
                .executeAsOne()
            // One statement, no status re-evaluation: the watched flag is
            // untouched, so the watched count behind §4.5a cannot move.
            // A rewatch is always a new event (the count rises), never a no-op.
            database.anime_episodeQueries.incrementRewatch(
                userWatchedAt = watchedAt,
                updatedAt = now,
                updatedBy = writer.deviceId,
                id = episodeId,
            )
            writer.record(
                entityKind = "anime_episode",
                entityId = episodeId,
                opType = "upsert",
                payloadJson = SyncOutboxPayload.episodeRewatch(
                    rewatchCount = episode.rewatchCount + 1L,
                    watchedAt = if (watchedAt != episode.watchedAt) watchedAt else null,
                    watchedAtChanged = watchedAt != episode.watchedAt,
                ),
                newRowVersion = episode.rowVersion + 1,
                now = now,
            )
        }
    }

    override suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus {
        val now = Clock.System.now()
        // The snapshot is read inside the transaction (M1): two writers
        // reading the same row_version outside it would mint the same
        // op_id and the second insertOp would fail UNIQUE.
        return database.transactionWithResult {
            val series = getSeriesById(seriesId)
            if (status == WatchStatus.COMPLETED) {
                val watched = database.anime_episodeQueries.countRegularWatched(seriesId).awaitAsOne()
                if (!CompletionRule.isCompleted(series.remoteEpisodeCount, watched)) {
                    return@transactionWithResult series.status
                }
            }
            val finishedAt = when (status) {
                WatchStatus.COMPLETED -> now
                WatchStatus.WATCHING -> if (series.status == WatchStatus.COMPLETED) null else series.finishedAt
                else -> series.finishedAt
            }
            if (status == series.status && finishedAt == series.finishedAt) {
                return@transactionWithResult series.status
            }
            updateSeriesStatus(series, status, finishedAt, now)
            status
        }
    }

    override suspend fun setFavorite(seriesId: Long, favoriteAt: Instant?) {
        val now = Clock.System.now()
        // Same M1 read-inside-transaction as setUserStatus above.
        database.transaction {
            val series = getSeriesById(seriesId)
            if (favoriteAt == series.favoriteAt) return@transaction
            database.anime_seriesQueries.updateUserState(
                userFavoriteAt = favoriteAt,
                userNotes = series.notes,
                userStatus = series.status.value.toLong(),
                userScore = series.score,
                userStartedAt = series.startedAt,
                userFinishedAt = series.finishedAt,
                userRewatchCount = series.rewatchCount.toLong(),
                userNotifyAiring = series.notifyAiring,
                updatedAt = now,
                updatedBy = writer.deviceId,
                id = seriesId,
            )
            writer.record(
                entityKind = "anime_series",
                entityId = seriesId,
                opType = "upsert",
                payloadJson = SyncOutboxPayload.seriesFavorite(
                    favoriteAt = favoriteAt,
                    favoriteAtChanged = true,
                ),
                newRowVersion = series.rowVersion + 1,
                now = now,
            )
        }
    }

    override suspend fun getLibrary(): List<AnimeSeries> {
        return database.anime_seriesQueries.getLibrary(AnimeMapper::mapSeries).awaitAsList()
    }

    override suspend fun getWatchlist(): List<AnimeSeries> {
        return database.anime_seriesQueries.getWatchlist(AnimeMapper::mapSeries).awaitAsList()
    }

    override suspend fun getWithoutStatus(): List<AnimeSeries> {
        return database.anime_seriesQueries.getWithoutStatus(AnimeMapper::mapSeries).awaitAsList()
    }

    override suspend fun getTracks(seriesId: Long): List<AnimeTrack> {
        return database.anime_trackQueries.getBySeriesId(seriesId, AnimeMapper::mapTrack).awaitAsList()
    }

    override suspend fun upsertTrack(track: AnimeTrack) {
        val now = Clock.System.now()
        database.transaction {
            val current = database.anime_trackQueries.getBySeriesId(track.seriesId, AnimeMapper::mapTrack)
                .awaitAsList().singleOrNull { it.trackerId == track.trackerId }
            // The upsert overwrites every user-state field, so an identical
            // re-upsert is a no-op (m5).
            if (current != null && sameTrackState(current, track)) return@transaction
            database.anime_trackQueries.upsert(
                seriesId = track.seriesId,
                trackerId = track.trackerId,
                remoteId = track.remoteId,
                remoteUrl = track.remoteUrl,
                libraryId = track.libraryId,
                title = track.title,
                status = track.status.toLong(),
                score = track.score,
                lastEpisodeText = track.lastEpisodeText,
                episodesWatched = track.episodesWatched.toLong(),
                startDate = track.startDate,
                finishDate = track.finishDate,
                private = track.private,
                updatedAt = now,
                updatedBy = writer.deviceId,
            )
            val stored = database.anime_trackQueries.getBySeriesId(track.seriesId, AnimeMapper::mapTrack)
                .awaitAsList().single { it.trackerId == track.trackerId }
            writer.record(
                entityKind = "anime_track",
                // The surrogate row id: op_ids only need to be unique per
                // writing device. The receiver resolves the row by the
                // natural key (series_id, tracker_id) in the payload.
                entityId = stored.id,
                opType = "upsert",
                payloadJson = SyncOutboxPayload.mediaTrack(
                    seriesId = track.seriesId,
                    trackerId = track.trackerId,
                    remoteId = track.remoteId,
                    remoteUrl = track.remoteUrl,
                    libraryId = track.libraryId,
                    title = track.title,
                    status = track.status.toLong(),
                    score = track.score,
                    lastEpisodeText = track.lastEpisodeText,
                    episodesWatched = track.episodesWatched.toLong(),
                    startDate = track.startDate,
                    finishDate = track.finishDate,
                    private = track.private,
                ),
                newRowVersion = stored.rowVersion,
                now = now,
            )
        }
    }

    override suspend fun deleteSeries(seriesId: Long) {
        database.anime_seriesQueries.deleteById(seriesId)
    }

    /**
     * Maps one row of the F13 calendar queries: the episode columns in
     * table order, then the joined series title (aliased `series_title`
     * in the query, so it never collides with the episode's own
     * `remote_title`).
     */
    private fun mapUpcomingEpisode(
        id: Long,
        seriesId: Long,
        seasonId: Long,
        numberText: String,
        numberSort: Double?,
        absoluteNumber: Long?,
        episodeKind: String,
        remoteTitle: String?,
        remoteSynopsis: String?,
        airDate: Instant?,
        durationMin: Long?,
        remoteUrl: String?,
        remoteMemo: JsonObject,
        userWatched: Boolean,
        userWatchedAt: Instant?,
        userRewatchCount: Long,
        updatedAt: Instant?,
        rowVersion: Long,
        updatedBy: String?,
        seriesTitle: String,
    ): UpcomingAnimeEpisode {
        return UpcomingAnimeEpisode(
            episode = AnimeMapper.mapEpisode(
                id = id,
                seriesId = seriesId,
                seasonId = seasonId,
                numberText = numberText,
                numberSort = numberSort,
                absoluteNumber = absoluteNumber,
                episodeKind = episodeKind,
                remoteTitle = remoteTitle,
                remoteSynopsis = remoteSynopsis,
                airDate = airDate,
                durationMin = durationMin,
                remoteUrl = remoteUrl,
                remoteMemo = remoteMemo,
                userWatched = userWatched,
                userWatchedAt = userWatchedAt,
                userRewatchCount = userRewatchCount,
                updatedAt = updatedAt,
                rowVersion = rowVersion,
                updatedBy = updatedBy,
            ),
            seriesTitle = seriesTitle,
        )
    }

    /** Re-evaluates the series status after a watched-flag change (§4.5a). */
    private suspend fun reevaluateStatus(seriesId: Long, now: Instant) {
        val series = database.anime_seriesQueries.getById(seriesId, AnimeMapper::mapSeries).executeAsOne()
        val watched = database.anime_episodeQueries.countRegularWatched(seriesId).executeAsOne()
        val effective = CompletionRule.reevaluate(series.status, series.remoteEpisodeCount, watched)
        val completedNow = CompletionRule.isCompleted(series.remoteEpisodeCount, watched)
        when {
            effective != series.status -> {
                updateSeriesStatus(series, effective, null, now)
                insertStatusChangeEvent(seriesId, series.status, effective, "episode_count_corrected", now)
            }
            completedNow && series.status == WatchStatus.WATCHING -> {
                updateSeriesStatus(series, WatchStatus.COMPLETED, now, now)
                insertStatusChangeEvent(seriesId, series.status, WatchStatus.COMPLETED, "all_episodes_watched", now)
            }
            // §4.5: the first watched episode promotes a fresh series to
            // WATCHING; a series whose every episode is already watched
            // completes outright instead of stopping at WATCHING.
            watched > 0 && (series.status == WatchStatus.NONE || series.status == WatchStatus.PLAN_TO_WATCH) -> {
                val target = if (completedNow) WatchStatus.COMPLETED else WatchStatus.WATCHING
                updateSeriesStatus(
                    series,
                    target,
                    if (target == WatchStatus.COMPLETED) now else series.finishedAt,
                    now,
                )
                insertStatusChangeEvent(seriesId, series.status, target, "first_episode_watched", now)
            }
        }
    }

    /**
     * Writes a series user-state change and its outbox row in the caller's
     * transaction. The payload carries only the status (which always
     * changes here) and the finished time when it moves. The series
     * snapshot must be read inside the caller's transaction (M1): a
     * pre-transaction snapshot can mint a duplicate op_id.
     */
    private suspend fun updateSeriesStatus(
        series: AnimeSeries,
        status: WatchStatus,
        finishedAt: Instant?,
        now: Instant,
    ) {
        database.anime_seriesQueries.updateUserState(
            userFavoriteAt = series.favoriteAt,
            userNotes = series.notes,
            userStatus = status.value.toLong(),
            userScore = series.score,
            userStartedAt = series.startedAt,
            userFinishedAt = finishedAt,
            userRewatchCount = series.rewatchCount.toLong(),
            userNotifyAiring = series.notifyAiring,
            updatedAt = now,
            updatedBy = writer.deviceId,
            id = series.id,
        )
        writer.record(
            entityKind = "anime_series",
            entityId = series.id,
            opType = "upsert",
            payloadJson = SyncOutboxPayload.seriesStatus(
                status = status.value.toLong(),
                finishedAt = if (finishedAt != series.finishedAt) finishedAt else null,
                finishedAtChanged = finishedAt != series.finishedAt,
            ),
            newRowVersion = series.rowVersion + 1,
            now = now,
        )
    }

    private fun sameTrackState(current: AnimeTrack, track: AnimeTrack): Boolean {
        return current.remoteId == track.remoteId &&
            current.remoteUrl == track.remoteUrl &&
            current.libraryId == track.libraryId &&
            current.title == track.title &&
            current.status == track.status &&
            current.score == track.score &&
            current.lastEpisodeText == track.lastEpisodeText &&
            current.episodesWatched == track.episodesWatched &&
            current.startDate == track.startDate &&
            current.finishDate == track.finishDate &&
            current.private == track.private
    }

    /**
     * Writes a status_change audit event. The insert is a lazy SQLDelight
     * query, so it needs a terminal call to run at all; executeAsOneOrNull
     * is used because insertReturningId returns no row when ON
     * CONFLICT(sync_op_id) skips the insert — which cannot happen here,
     * since this call site passes syncOpId=null and NULL never conflicts
     * in a SQLite UNIQUE, so the insert always returns its row.
     */
    private fun insertStatusChangeEvent(
        seriesId: Long,
        from: WatchStatus,
        to: WatchStatus,
        reason: String,
        now: Instant,
    ) {
        database.activity_eventQueries.insertReturningId(
            eventType = "status_change",
            mediaKind = "anime",
            localId = seriesId,
            detailJson = """{"from":"${from.name.lowercase()}","to":"${to.name.lowercase()}","reason":"$reason"}""",
            occurredAt = now,
            deviceId = writer.deviceId,
            syncOpId = null,
        ).executeAsOneOrNull()
    }
}
