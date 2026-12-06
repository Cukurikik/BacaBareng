package bacabareng.domain.anime.repository

import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.media.WatchStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

interface AnimeRepository {

    suspend fun getSeriesById(id: Long): AnimeSeries

    fun getSeriesByIdAsFlow(id: Long): Flow<AnimeSeries>

    suspend fun getSeriesByProviderRemoteId(provider: String, remoteId: String): AnimeSeries?

    /**
     * Creates a series with its implicit season in one transaction (§4.2.2a).
     * The normalized title is derived from [remoteTitle] by TitleNormalizer.
     */
    suspend fun insertSeries(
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
    ): Long

    suspend fun getSeasons(seriesId: Long): List<AnimeSeason>

    suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode>

    /**
     * Marks an episode watched/unwatched and re-evaluates the series status
     * against the completion rule (§4.5a) in the same transaction.
     */
    suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?)

    /**
     * Sets the user status. Requesting COMPLETED when the completion rule
     * does not pass leaves the current status untouched; the effective
     * status is returned.
     */
    suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus

    suspend fun getLibrary(): List<AnimeSeries>

    suspend fun getTracks(seriesId: Long): List<AnimeTrack>

    suspend fun deleteSeries(seriesId: Long)
}
