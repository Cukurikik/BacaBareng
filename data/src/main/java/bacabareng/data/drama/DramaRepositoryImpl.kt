package bacabareng.data.drama

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.data.Database
import bacabareng.data.subscribeToOne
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
                updatedBy = null,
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
                updatedBy = null,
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
            updatedBy = null,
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
            updatedBy = null,
        ).executeAsOne()
    }

    override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) {
        val now = Clock.System.now()
        database.transaction {
            database.drama_episodeQueries.markWatched(
                userWatched = watched,
                userWatchedAt = watchedAt,
                updatedAt = now,
                updatedBy = null,
                id = episodeId,
            )
            val showId = database.drama_episodeQueries.getById(episodeId, DramaMapper::mapEpisode)
                .executeAsOne().seriesId
            reevaluateStatus(showId, now)
        }
    }

    override suspend fun setUserStatus(showId: Long, status: WatchStatus): WatchStatus {
        val now = Clock.System.now()
        val show = getShowById(showId)
        if (status == WatchStatus.COMPLETED) {
            val watched = database.drama_episodeQueries.countRegularWatched(showId).awaitAsOne()
            if (!CompletionRule.isCompleted(show.remoteEpisodeCount, watched)) {
                return show.status
            }
        }
        val finishedAt = when (status) {
            WatchStatus.COMPLETED -> now
            WatchStatus.WATCHING -> if (show.status == WatchStatus.COMPLETED) null else show.finishedAt
            else -> show.finishedAt
        }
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
            updatedBy = null,
            id = showId,
        )
        return status
    }

    override suspend fun setFavorite(showId: Long, favoriteAt: Instant?) {
        val now = Clock.System.now()
        val show = getShowById(showId)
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
            updatedBy = null,
            id = showId,
        )
    }

    override suspend fun getLibrary(): List<DramaShow> {
        return database.drama_showQueries.getLibrary(DramaMapper::mapShow).awaitAsList()
    }

    override suspend fun getTracks(showId: Long): List<DramaTrack> {
        return database.drama_trackQueries.getBySeriesId(showId, DramaMapper::mapTrack).awaitAsList()
    }

    override suspend fun upsertTrack(track: DramaTrack) {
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
            updatedAt = Clock.System.now(),
            updatedBy = null,
        )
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
                database.drama_showQueries.updateUserState(
                    userFavoriteAt = show.favoriteAt,
                    userNotes = show.notes,
                    userStatus = effective.value.toLong(),
                    userScore = show.score,
                    userStartedAt = show.startedAt,
                    userFinishedAt = null,
                    userRewatchCount = show.rewatchCount.toLong(),
                    userNotifyAiring = show.notifyAiring,
                    updatedAt = now,
                    updatedBy = null,
                    id = showId,
                )
                insertStatusChangeEvent(showId, show.status, effective, "episode_count_corrected", now)
            }
            completedNow && show.status == WatchStatus.WATCHING -> {
                database.drama_showQueries.updateUserState(
                    userFavoriteAt = show.favoriteAt,
                    userNotes = show.notes,
                    userStatus = WatchStatus.COMPLETED.value.toLong(),
                    userScore = show.score,
                    userStartedAt = show.startedAt,
                    userFinishedAt = now,
                    userRewatchCount = show.rewatchCount.toLong(),
                    userNotifyAiring = show.notifyAiring,
                    updatedAt = now,
                    updatedBy = null,
                    id = showId,
                )
                insertStatusChangeEvent(showId, show.status, WatchStatus.COMPLETED, "all_episodes_watched", now)
            }
            // §4.5: the first watched episode promotes a fresh show to
            // WATCHING; a show whose every episode is already watched
            // completes outright instead of stopping at WATCHING.
            watched > 0 && (show.status == WatchStatus.NONE || show.status == WatchStatus.PLAN_TO_WATCH) -> {
                val target = if (completedNow) WatchStatus.COMPLETED else WatchStatus.WATCHING
                database.drama_showQueries.updateUserState(
                    userFavoriteAt = show.favoriteAt,
                    userNotes = show.notes,
                    userStatus = target.value.toLong(),
                    userScore = show.score,
                    userStartedAt = show.startedAt,
                    userFinishedAt = if (target == WatchStatus.COMPLETED) now else show.finishedAt,
                    userRewatchCount = show.rewatchCount.toLong(),
                    userNotifyAiring = show.notifyAiring,
                    updatedAt = now,
                    updatedBy = null,
                    id = showId,
                )
                insertStatusChangeEvent(showId, show.status, target, "first_episode_watched", now)
            }
        }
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
            deviceId = null,
            syncOpId = null,
        ).executeAsOneOrNull()
    }
}
