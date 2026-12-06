package bacabareng.data.anime

import bacabareng.data.Anime_episode
import bacabareng.data.Anime_season
import bacabareng.data.Anime_series
import bacabareng.data.Anime_track
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.media.WatchStatus

object AnimeMapper {

    fun mapSeries(row: Anime_series): AnimeSeries = AnimeSeries(
        id = row.id,
        provider = row.provider,
        remoteId = row.remote_id,
        remoteTitle = row.remote_title,
        normalizedTitle = row.normalized_title,
        remoteSynopsis = row.remote_synopsis,
        remoteStatus = row.remote_status.toInt(),
        remoteFormat = row.remote_format.toInt(),
        remoteStartDate = row.remote_start_date,
        remoteEndDate = row.remote_end_date,
        remoteCover = row.remote_cover,
        remoteBanner = row.remote_banner,
        remoteEpisodeCount = row.remote_episode_count?.toInt(),
        remoteDurationMin = row.remote_duration_min?.toInt(),
        remoteStudios = row.remote_studios,
        remoteGenres = row.remote_genres,
        remoteMemo = row.remote_memo,
        favoriteAt = row.user_favorite_at,
        notes = row.user_notes,
        status = WatchStatus.fromValue(row.user_status.toInt()),
        score = row.user_score,
        startedAt = row.user_started_at,
        finishedAt = row.user_finished_at,
        rewatchCount = row.user_rewatch_count.toInt(),
        notifyAiring = row.user_notify_airing,
        lastUpdate = row.state_last_update,
        nextAiring = row.state_next_airing,
        initialized = row.state_initialized,
        updatedAt = row.updated_at,
        rowVersion = row.row_version,
        updatedBy = row.updated_by,
    )

    fun mapSeason(row: Anime_season): AnimeSeason = AnimeSeason(
        id = row.id,
        seriesId = row.series_id,
        seasonNumber = row.season_number?.toInt(),
        kind = row.kind,
        remoteTitle = row.remote_title,
        remoteEpisodeCount = row.remote_episode_count?.toInt(),
        remoteStartDate = row.remote_start_date,
        remoteEndDate = row.remote_end_date,
        remoteMemo = row.remote_memo,
        updatedAt = row.updated_at,
        rowVersion = row.row_version,
        updatedBy = row.updated_by,
    )

    fun mapEpisode(row: Anime_episode): AnimeEpisode = AnimeEpisode(
        id = row.id,
        seriesId = row.series_id,
        seasonId = row.season_id,
        numberText = row.number_text,
        numberSort = row.number_sort,
        absoluteNumber = row.absolute_number?.toInt(),
        episodeKind = row.episode_kind,
        remoteTitle = row.remote_title,
        remoteSynopsis = row.remote_synopsis,
        airDate = row.air_date,
        durationMin = row.duration_min?.toInt(),
        remoteUrl = row.remote_url,
        remoteMemo = row.remote_memo,
        watched = row.user_watched,
        watchedAt = row.user_watched_at,
        rewatchCount = row.user_rewatch_count.toInt(),
        updatedAt = row.updated_at,
        rowVersion = row.row_version,
        updatedBy = row.updated_by,
    )

    fun mapTrack(row: Anime_track): AnimeTrack = AnimeTrack(
        id = row.id,
        seriesId = row.series_id,
        trackerId = row.tracker_id,
        remoteId = row.remote_id,
        remoteUrl = row.remote_url,
        libraryId = row.library_id,
        title = row.title,
        status = row.status.toInt(),
        score = row.score,
        lastEpisodeText = row.last_episode_text,
        episodesWatched = row.episodes_watched.toInt(),
        startDate = row.start_date,
        finishDate = row.finish_date,
        private = row.private,
        updatedAt = row.updated_at,
        rowVersion = row.row_version,
        updatedBy = row.updated_by,
    )
}
