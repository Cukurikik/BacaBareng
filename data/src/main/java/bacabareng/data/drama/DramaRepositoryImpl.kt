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
            showId = drama_showQueries.insertReturningId(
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
            drama_seasonQueries.insertReturningId(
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
            media_titleQueries.upsert(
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

    override suspend fun getEpisodesBySeason(seasonId: Long): List<DramaEpisode> {
        return database.drama_episodeQueries.getBySeasonId(seasonId, DramaMapper::mapEpisode).awaitAsList()
    }

    override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) {
        val now = Clock.System.now()
        database.transaction {
            drama_episodeQueries.markWatched(
                userWatched = watched,
                userWatchedAt = watchedAt,
                updatedAt = now,
                updatedBy = null,
                id = episodeId,
            )
            val showId = drama_episodeQueries.getById(episodeId, DramaMapper::mapEpisode)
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

    override suspend fun getLibrary(): List<DramaShow> {
        return database.drama_showQueries.getLibrary(DramaMapper::mapShow).awaitAsList()
    }

    override suspend fun getTracks(showId: Long): List<DramaTrack> {
        return database.drama_trackQueries.getBySeriesId(showId, DramaMapper::mapTrack).awaitAsList()
    }

    override suspend fun deleteShow(showId: Long) {
        database.drama_showQueries.deleteById(showId)
    }

    /** Re-evaluates the show status after a watched-flag change (§4.5a). */
    private fun reevaluateStatus(showId: Long, now: Instant) {
        val show = drama_showQueries.getById(showId, DramaMapper::mapShow).executeAsOne()
        val watched = drama_episodeQueries.countRegularWatched(showId).executeAsOne()
        val effective = CompletionRule.reevaluate(show.status, show.remoteEpisodeCount, watched)
        val completedNow = CompletionRule.isCompleted(show.remoteEpisodeCount, watched)
        when {
            effective != show.status -> {
                drama_showQueries.updateUserState(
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
                activity_eventQueries.insertReturningId(
                    eventType = "status_change",
                    mediaKind = "drama",
                    localId = showId,
                    detailJson = """{"from":"completed","to":"watching","reason":"episode_count_corrected"}""",
                    occurredAt = now,
                    deviceId = null,
                    syncOpId = null,
                )
            }
            completedNow && show.status == WatchStatus.WATCHING -> {
                drama_showQueries.updateUserState(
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
            }
        }
    }
}
