package bacabareng.domain.drama.repository

import bacabareng.domain.drama.model.DramaEpisode
import bacabareng.domain.drama.model.DramaSeason
import bacabareng.domain.drama.model.DramaShow
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.media.WatchStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

interface DramaRepository {

    suspend fun getShowById(id: Long): DramaShow

    fun getShowByIdAsFlow(id: Long): Flow<DramaShow>

    suspend fun getShowByProviderRemoteId(provider: String, remoteId: String): DramaShow?

    /**
     * Creates a show with its implicit season in one transaction (§4.3.2a).
     * The normalized title is derived from [remoteTitle] by TitleNormalizer.
     */
    suspend fun insertShow(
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
    ): Long

    suspend fun getSeasons(showId: Long): List<DramaSeason>

    suspend fun insertSeason(
        showId: Long,
        seasonNumber: Int?,
        kind: String,
        remoteTitle: String?,
        remoteEpisodeCount: Int?,
        remoteStartDate: Instant?,
        remoteEndDate: Instant?,
        remoteMemo: JsonObject,
    ): Long

    suspend fun getEpisodesBySeason(seasonId: Long): List<DramaEpisode>

    suspend fun insertEpisode(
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
    ): Long

    /**
     * Marks an episode watched/unwatched and re-evaluates the show status
     * against the completion rule (§4.5a) in the same transaction.
     */
    suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?)

    /**
     * Sets the user status. Requesting COMPLETED when the completion rule
     * does not pass leaves the current status untouched; the effective
     * status is returned.
     */
    suspend fun setUserStatus(showId: Long, status: WatchStatus): WatchStatus

    /** Sets the library membership timestamp (null removes from library). */
    suspend fun setFavorite(showId: Long, favoriteAt: Instant?)

    suspend fun getLibrary(): List<DramaShow>

    suspend fun getTracks(showId: Long): List<DramaTrack>

    suspend fun upsertTrack(track: DramaTrack)

    suspend fun deleteShow(showId: Long)
}
