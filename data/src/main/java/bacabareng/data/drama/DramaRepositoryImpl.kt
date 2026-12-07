package bacabareng.data.drama

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.data.Database
import bacabareng.data.subscribeToOne
import bacabareng.data.sync.SyncOutboxPayload
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.drama.model.DramaEpisode
import bacabareng.domain.drama.model.DramaSeason
import bacabareng.domain.drama.model.DramaShow
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.drama.repository.DramaRepository
import bacabareng.domain.media.CompletionRule
import bacabareng.domain.media.TitleNormalizer
import bacabareng.domain.media.WatchStatus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class DramaRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : DramaRepository {

    override suspend fun getShowById(id: Long): DramaShow {
        return database.drama_showQueries.getById(id, DramaMapper::mapShow).awaitAsOne()
    }

    override fun getShowByIdAsFlow(id: Long): Flow<DramaShow> {
        return database.drama_showQueries.getById(id, DramaMapper::mapShow).subscribeToOne()
    }

    override suspend fun getShowByProviderRemoteId(provider: String, remoteId: String): DramaShow? {
        return database.drama_showQueries
            .getByProviderRemoteId(provider, remoteId, DramaMapper::mapShow)
            .awaitAsOneOrNull()
    }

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
    ): Long {
        val now = Clock.System.now()
        var showId = -1L
        database.transaction {
            showId = database.drama_showQueries.insertReturningId(
                provider = provider,
                remoteId = remoteId,
                remoteTitle = remoteTitle,
                normalizedTitle = TitleNormalizer.normalize(remoteTitle),
                remoteSynopsis = remoteSynopsis,
                remoteStatus = remoteStatus.toLong(),
                remoteCountry = remoteCountry,
                remoteShowType = remoteShowType,
                remoteNetwork = remoteNetwork,
                remoteOriginalLanguage = remoteOriginalLanguage,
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
            // §4.3.2a: every show gets an implicit season in the same transaction.
            database.drama_seasonQueries.insertReturningId(
                seriesId = showId,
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
                mediaKind = "drama",
                localId = showId,
                title = remoteTitle,
                normalizedTitle = TitleNormalizer.normalize(remoteTitle),
                titleKind = "main",
            )
        }
        return showId
    }

    override suspend fun getSeasons(showId: Long): List<DramaSeason> {
        return database.drama_seasonQueries.getBySeriesId(showId, DramaMapper::mapSeason).awaitAsList()
    }

    override suspend fun insertSeason(
        showId: Long,
        seasonNumber: Int?,
        kind: String,
        remoteTitle: String?,
        remoteEpisodeCount: Int?,
        remoteStartDate: Instant?,
        remoteEndDate: Instant?,
        remoteMemo: JsonObject,
    ): Long {
        return database.drama_seasonQueries.insertReturningId(
            seriesId = showId,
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

    override suspend fun getEpisodesBySeason(seasonId: Long): List<DramaEpisode> {
        return database.drama_episodeQueries.getBySeasonId(seasonId, DramaMapper::mapEpisode).awaitAsList()
    }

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
    ): Long {
        return database.drama_episodeQueries.insertReturningId(
            seriesId = showId,
            seasonId = seasonId,
            numberText = numberText,
            numberSort = numberSort,
            absoluteNumber = absoluteNumber?.toLong(),
            broadcastOrder = broadcastOrder?.toLong(),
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
            val episode = database.drama_episodeQueries.getById(episodeId, DramaMapper::mapEpisode)
                .executeAsOne()
            if (episode.watched == watched && episode.watchedAt == watchedAt) return@transaction
            database.drama_episodeQueries.markWatched(
                userWatched = watched,
                userWatchedAt = watchedAt,
                updatedAt = now,
                updatedBy = writer.deviceId,
                id = episodeId,
            )
            writer.record(
                entityKind = "drama_episode",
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

    override suspend fun setUserStatus(showId: Long, status: WatchStatus): WatchStatus {
        val now = Clock.System.now()
        // The snapshot is read inside the transaction (M1): two writers
        // reading the same row_version outside it would mint the same
        // op_id and the second insertOp would fail UNIQUE.
        return database.transactionWithResult {
            val show = getShowById(showId)
            if (status == WatchStatus.COMPLETED) {
                val watched = database.drama_episodeQueries.countRegularWatched(showId).awaitAsOne()
                if (!CompletionRule.isCompleted(show.remoteEpisodeCount, watched)) {
                    return@transactionWithResult show.status
                }
            }
            val finishedAt = when (status) {
                WatchStatus.COMPLETED -> now
                WatchStatus.WATCHING -> if (show.status == WatchStatus.COMPLETED) null else show.finishedAt
                else -> show.finishedAt
            }
            if (status == show.status && finishedAt == show.finishedAt) {
                return@transactionWithResult show.status
            }
            updateShowStatus(show, status, finishedAt, now)
            status
        }
    }

    override suspend fun setFavorite(showId: Long, favoriteAt: Instant?) {
        val now = Clock.System.now()
        // Same M1 read-inside-transaction as setUserStatus above.
        database.transaction {
            val show = getShowById(showId)
            if (favoriteAt == show.favoriteAt) return@transaction
            database.drama_showQueries.updateUserState(
                userFavoriteAt = favoriteAt,
                userNotes = show.notes,
                userStatus = show.status.value.toLong(),
                userScore = show.score,
                userStartedAt = show.startedAt,
                userFinishedAt = show.finishedAt,
                userRewatchCount = show.rewatchCount.toLong(),
                userNotifyAiring = show.notifyAiring,
                updatedAt = now,
                updatedBy = writer.deviceId,
                id = showId,
            )
            writer.record(
                entityKind = "drama_show",
                entityId = showId,
                opType = "upsert",
                payloadJson = SyncOutboxPayload.seriesFavorite(
                    favoriteAt = favoriteAt,
                    favoriteAtChanged = true,
                ),
                newRowVersion = show.rowVersion + 1,
                now = now,
            )
        }
    }

    override suspend fun getLibrary(): List<DramaShow> {
        return database.drama_showQueries.getLibrary(DramaMapper::mapShow).awaitAsList()
    }

    override suspend fun getTracks(showId: Long): List<DramaTrack> {
        return database.drama_trackQueries.getBySeriesId(showId, DramaMapper::mapTrack).awaitAsList()
    }

    override suspend fun upsertTrack(track: DramaTrack) {
        val now = Clock.System.now()
        database.transaction {
            val current = database.drama_trackQueries.getBySeriesId(track.seriesId, DramaMapper::mapTrack)
                .awaitAsList().singleOrNull { it.trackerId == track.trackerId }
            // The upsert overwrites every user-state field, so an identical
            // re-upsert is a no-op (m5).
            if (current != null && sameTrackState(current, track)) return@transaction
            database.drama_trackQueries.upsert(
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
            val stored = database.drama_trackQueries.getBySeriesId(track.seriesId, DramaMapper::mapTrack)
                .awaitAsList().single { it.trackerId == track.trackerId }
            writer.record(
                entityKind = "drama_track",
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

    override suspend fun deleteShow(showId: Long) {
        database.drama_showQueries.deleteById(showId)
    }

    /** Re-evaluates the show status after a watched-flag change (§4.5a). */
    private suspend fun reevaluateStatus(showId: Long, now: Instant) {
        val show = database.drama_showQueries.getById(showId, DramaMapper::mapShow).executeAsOne()
        val watched = database.drama_episodeQueries.countRegularWatched(showId).executeAsOne()
        val effective = CompletionRule.reevaluate(show.status, show.remoteEpisodeCount, watched)
        val completedNow = CompletionRule.isCompleted(show.remoteEpisodeCount, watched)
        when {
            effective != show.status -> {
                updateShowStatus(show, effective, null, now)
                insertStatusChangeEvent(showId, show.status, effective, "episode_count_corrected", now)
            }
            completedNow && show.status == WatchStatus.WATCHING -> {
                updateShowStatus(show, WatchStatus.COMPLETED, now, now)
                insertStatusChangeEvent(showId, show.status, WatchStatus.COMPLETED, "all_episodes_watched", now)
            }
            // §4.5: the first watched episode promotes a fresh show to
            // WATCHING; a show whose every episode is already watched
            // completes outright instead of stopping at WATCHING.
            watched > 0 && (show.status == WatchStatus.NONE || show.status == WatchStatus.PLAN_TO_WATCH) -> {
                val target = if (completedNow) WatchStatus.COMPLETED else WatchStatus.WATCHING
                updateShowStatus(
                    show,
                    target,
                    if (target == WatchStatus.COMPLETED) now else show.finishedAt,
                    now,
                )
                insertStatusChangeEvent(showId, show.status, target, "first_episode_watched", now)
            }
        }
    }

    /**
     * Writes a show user-state change and its outbox row in the caller's
     * transaction. The payload carries only the status (which always
     * changes here) and the finished time when it moves. The show
     * snapshot must be read inside the caller's transaction (M1): a
     * pre-transaction snapshot can mint a duplicate op_id.
     */
    private suspend fun updateShowStatus(
        show: DramaShow,
        status: WatchStatus,
        finishedAt: Instant?,
        now: Instant,
    ) {
        database.drama_showQueries.updateUserState(
            userFavoriteAt = show.favoriteAt,
            userNotes = show.notes,
            userStatus = status.value.toLong(),
            userScore = show.score,
            userStartedAt = show.startedAt,
            userFinishedAt = finishedAt,
            userRewatchCount = show.rewatchCount.toLong(),
            userNotifyAiring = show.notifyAiring,
            updatedAt = now,
            updatedBy = writer.deviceId,
            id = show.id,
        )
        writer.record(
            entityKind = "drama_show",
            entityId = show.id,
            opType = "upsert",
            payloadJson = SyncOutboxPayload.seriesStatus(
                status = status.value.toLong(),
                finishedAt = if (finishedAt != show.finishedAt) finishedAt else null,
                finishedAtChanged = finishedAt != show.finishedAt,
            ),
            newRowVersion = show.rowVersion + 1,
            now = now,
        )
    }

    private fun sameTrackState(current: DramaTrack, track: DramaTrack): Boolean {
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
        showId: Long,
        from: WatchStatus,
        to: WatchStatus,
        reason: String,
        now: Instant,
    ) {
        database.activity_eventQueries.insertReturningId(
            eventType = "status_change",
            mediaKind = "drama",
            localId = showId,
            detailJson = """{"from":"${from.name.lowercase()}","to":"${to.name.lowercase()}","reason":"$reason"}""",
            occurredAt = now,
            deviceId = writer.deviceId,
            syncOpId = null,
        ).executeAsOneOrNull()
    }
}
