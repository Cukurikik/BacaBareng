package bacabareng.domain.anime.repository

import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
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

    suspend fun insertSeason(
        seriesId: Long,
        seasonNumber: Int?,
        kind: String,
        remoteTitle: String?,
        remoteEpisodeCount: Int?,
        remoteStartDate: Instant?,
        remoteEndDate: Instant?,
        remoteMemo: JsonObject,
    ): Long

    suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode>

    /**
     * F13 local calendar: episodes whose air date falls in the
     * half-open instant range [from, to), with the series title joined
     * in. The range is half-open on purpose — an episode airing exactly
     * at `to` belongs to the next day — so callers pass `to` as the
     * start of the day after the last requested date. Ordered by air
     * date, then id. Episodes without an air date are never here; see
     * [getUndatedEpisodes].
     */
    suspend fun getUpcomingEpisodes(from: Instant, to: Instant): List<UpcomingAnimeEpisode>

    /**
     * F13 TBA bucket: every episode with no air date, in series-title
     * order. These are undated — the calendar shows them as "TBA" and
     * never guesses a date for them.
     */
    suspend fun getUndatedEpisodes(): List<UpcomingAnimeEpisode>

    suspend fun getEpisodeById(id: Long): AnimeEpisode

    suspend fun insertEpisode(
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
    ): Long

    /**
     * Marks an episode watched/unwatched and re-evaluates the series status
     * against the completion rule (§4.5a) in the same transaction.
     */
    suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?)

    /**
     * Records one more rewatch of an episode (05 §4.5): increments only
     * the episode's `user_rewatch_count` by one and refreshes
     * `user_watched_at`. It is a separate method from [markEpisodeWatched]
     * on purpose — marking watched must keep its existing semantics
     * (a watched flag that is already 1 stays 1, and the status
     * re-evaluation in [markEpisodeWatched] is the only place the series
     * status moves), while a rewatch never changes `user_watched`, so
     * progress and the series status cannot change here. The series-level
     * `user_rewatch_count` is not touched either: no rule defines when one
     * episode rewatch counts as a series rewatch, and rewatching episode 1
     * ten times is not rewatching the series ten times. Call only for an
     * already-watched episode; the episode interactor enforces that and
     * reports an unwatched episode instead of writing.
     */
    suspend fun markEpisodeRewatched(episodeId: Long, watchedAt: Instant?)

    /**
     * Sets the user status. Requesting COMPLETED when the completion rule
     * does not pass leaves the current status untouched; the effective
     * status is returned.
     */
    suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus

    /** Sets the library membership timestamp (null removes from library). */
    suspend fun setFavorite(seriesId: Long, favoriteAt: Instant?)

    suspend fun getLibrary(): List<AnimeSeries>

    /**
     * F15 watchlist: every series with a watch status other than NONE.
     * Favorites ([getLibrary]) are a different list — a series can be on
     * either, both, or neither.
     */
    suspend fun getWatchlist(): List<AnimeSeries>

    /**
     * F15 linked section: every local series with no watch status yet
     * (NONE). These are the series that can only be reached through the
     * watchlist's linked section — today they arrive by backup restore
     * or D-06 linking, and the UI link screen is Batch 3/F11 — so this
     * is the list that makes F15 criterion (1) executable for them.
     */
    suspend fun getWithoutStatus(): List<AnimeSeries>

    suspend fun getTracks(seriesId: Long): List<AnimeTrack>

    suspend fun upsertTrack(track: AnimeTrack)

    suspend fun deleteSeries(seriesId: Long)
}
