package com.bacabareng.app.ui.anime

import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.CompletionRule
import bacabareng.domain.media.WatchStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

/**
 * In-memory [AnimeRepository] for the anime ViewModel tests. It mirrors
 * the repository contract the production implementation owns — the
 * COMPLETED guard in [setUserStatus] and the rewatch-count-only write in
 * [markEpisodeRewatched] are the same rules the real repository
 * implements — but the repository itself is proven by the data-module
 * tests against real SQLDelight, not here.
 */
internal class FakeAnimeRepository : AnimeRepository {
    val series = mutableMapOf<Long, AnimeSeries>()
    val seasons = mutableMapOf<Long, AnimeSeason>()
    val episodes = mutableMapOf<Long, AnimeEpisode>()
    val tracks = mutableMapOf<Long, AnimeTrack>()
    val upsertedTracks = mutableListOf<AnimeTrack>()

    override suspend fun getSeriesById(id: Long): AnimeSeries = series.getValue(id)

    override fun getSeriesByIdAsFlow(id: Long): Flow<AnimeSeries> = flowOf(series.getValue(id))

    override suspend fun getSeriesByProviderRemoteId(provider: String, remoteId: String): AnimeSeries? {
        return series.values.find { it.provider == provider && it.remoteId == remoteId }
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
        val id = (series.keys.maxOrNull() ?: 0) + 1
        series[id] = animeSeries(id, remoteTitle).copy(
            provider = provider,
            remoteId = remoteId,
            normalizedTitle = bacabareng.domain.media.TitleNormalizer.normalize(remoteTitle),
        )
        return id
    }

    override suspend fun getSeasons(seriesId: Long): List<AnimeSeason> {
        return seasons.values.filter { it.seriesId == seriesId }
            .sortedWith(compareBy<AnimeSeason> { it.seasonNumber == null }.thenBy { it.seasonNumber })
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
    ): Long = TODO("not used by anime ViewModel tests")

    override suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode> {
        // Deliberately unsorted: the interactor owns the display order.
        return episodes.values.filter { it.seasonId == seasonId }
    }

    override suspend fun getUpcomingEpisodes(from: Instant, to: Instant): List<UpcomingAnimeEpisode> {
        return episodes.values
            .filter { it.airDate != null && it.airDate >= from && it.airDate < to }
            .sortedWith(compareBy({ it.airDate }, { it.id }))
            .map { UpcomingAnimeEpisode(it, series.getValue(it.seriesId).remoteTitle) }
    }

    override suspend fun getUndatedEpisodes(): List<UpcomingAnimeEpisode> {
        return episodes.values
            .filter { it.airDate == null }
            .sortedWith(
                compareBy<AnimeEpisode> {
                    val s = series.getValue(it.seriesId)
                    s.normalizedTitle ?: s.remoteTitle
                }.thenBy { it.id },
            )
            .map { UpcomingAnimeEpisode(it, series.getValue(it.seriesId).remoteTitle) }
    }

    override suspend fun getEpisodeById(id: Long): AnimeEpisode = episodes.getValue(id)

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
    ): Long = TODO("not used by anime ViewModel tests")

    override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) {
        val episode = episodes.getValue(episodeId)
        episodes[episodeId] = episode.copy(watched = watched, watchedAt = watchedAt)
    }

    override suspend fun markEpisodeRewatched(episodeId: Long, watchedAt: Instant?) {
        val episode = episodes.getValue(episodeId)
        episodes[episodeId] = episode.copy(rewatchCount = episode.rewatchCount + 1, watchedAt = watchedAt)
    }

    override suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus {
        val current = series.getValue(seriesId)
        if (status == WatchStatus.COMPLETED) {
            val watched = episodes.values.count {
                it.seriesId == seriesId && it.countsTowardProgress && it.watched
            }.toLong()
            if (!CompletionRule.isCompleted(current.remoteEpisodeCount, watched)) {
                return current.status
            }
        }
        series[seriesId] = current.copy(status = status)
        return status
    }

    override suspend fun setFavorite(seriesId: Long, favoriteAt: Instant?) {
        val current = series.getValue(seriesId)
        series[seriesId] = current.copy(favoriteAt = favoriteAt)
    }

    override suspend fun getLibrary(): List<AnimeSeries> {
        return series.values.filter { it.favoriteAt != null }
    }

    override suspend fun getWatchlist(): List<AnimeSeries> {
        return series.values.filter { it.status != WatchStatus.NONE }
    }

    override suspend fun getWithoutStatus(): List<AnimeSeries> {
        return series.values.filter { it.status == WatchStatus.NONE }
    }

    override suspend fun getTracks(seriesId: Long): List<AnimeTrack> {
        return tracks.values.filter { it.seriesId == seriesId }
    }

    override suspend fun upsertTrack(track: AnimeTrack) {
        upsertedTracks += track
        tracks[track.id] = track
    }

    override suspend fun deleteSeries(seriesId: Long) {
        series.remove(seriesId)
    }
}

internal fun animeSeries(
    id: Long,
    remoteTitle: String,
    normalizedTitle: String? = null,
    status: WatchStatus = WatchStatus.NONE,
    remoteEpisodeCount: Int? = null,
    favoriteAt: Instant? = null,
    updatedAt: Instant? = null,
): AnimeSeries {
    return AnimeSeries(
        id = id,
        provider = "kitsu",
        remoteId = id.toString(),
        remoteTitle = remoteTitle,
        normalizedTitle = normalizedTitle,
        remoteSynopsis = null,
        remoteStatus = 2,
        remoteFormat = 1,
        remoteStartDate = null,
        remoteEndDate = null,
        remoteCover = null,
        remoteBanner = null,
        remoteEpisodeCount = remoteEpisodeCount,
        remoteDurationMin = null,
        remoteStudios = null,
        remoteGenres = null,
        remoteMemo = JsonObject(emptyMap()),
        favoriteAt = favoriteAt,
        notes = "",
        status = status,
        score = null,
        startedAt = null,
        finishedAt = null,
        rewatchCount = 0,
        notifyAiring = false,
        lastUpdate = null,
        nextAiring = null,
        initialized = true,
        updatedAt = updatedAt,
        rowVersion = 1,
        updatedBy = null,
    )
}

internal fun animeSeason(id: Long, seriesId: Long): AnimeSeason {
    return AnimeSeason(
        id = id,
        seriesId = seriesId,
        seasonNumber = null,
        kind = "regular",
        remoteTitle = null,
        remoteEpisodeCount = null,
        remoteStartDate = null,
        remoteEndDate = null,
        remoteMemo = JsonObject(emptyMap()),
        updatedAt = null,
        rowVersion = 1,
        updatedBy = null,
    )
}

internal fun animeEpisode(
    id: Long,
    seriesId: Long = 1,
    seasonId: Long = 10,
    numberText: String = id.toString(),
    numberSort: Double? = id.toDouble(),
    episodeKind: String = "regular",
    watched: Boolean = false,
    watchedAt: Instant? = null,
    rewatchCount: Int = 0,
): AnimeEpisode {
    return AnimeEpisode(
        id = id,
        seriesId = seriesId,
        seasonId = seasonId,
        numberText = numberText,
        numberSort = numberSort,
        absoluteNumber = null,
        episodeKind = episodeKind,
        remoteTitle = null,
        remoteSynopsis = null,
        airDate = null,
        durationMin = null,
        remoteUrl = null,
        remoteMemo = JsonObject(emptyMap()),
        watched = watched,
        watchedAt = watchedAt,
        rewatchCount = rewatchCount,
        updatedAt = null,
        rowVersion = 1,
        updatedBy = null,
    )
}

internal fun animeTrack(id: Long, seriesId: Long, title: String, status: Int): AnimeTrack {
    return AnimeTrack(
        id = id,
        seriesId = seriesId,
        trackerId = 1,
        remoteId = 7,
        remoteUrl = "https://example.test/7",
        libraryId = null,
        title = title,
        status = status,
        score = 0.0,
        lastEpisodeText = null,
        episodesWatched = 0,
        startDate = null,
        finishDate = null,
        private = false,
        updatedAt = null,
        rowVersion = 1,
        updatedBy = null,
    )
}
