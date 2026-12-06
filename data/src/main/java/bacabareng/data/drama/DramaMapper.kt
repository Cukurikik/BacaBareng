package bacabareng.data.drama

import bacabareng.data.Drama_episode
import bacabareng.data.Drama_season
import bacabareng.data.Drama_show
import bacabareng.data.Drama_track
import bacabareng.domain.drama.model.DramaEpisode
import bacabareng.domain.drama.model.DramaSeason
import bacabareng.domain.drama.model.DramaShow
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.media.WatchStatus

object DramaMapper {

    fun mapShow(row: Drama_show): DramaShow = DramaShow(
        id = row.id,
        provider = row.provider,
        remoteId = row.remote_id,
        remoteTitle = row.remote_title,
        normalizedTitle = row.normalized_title,
        remoteSynopsis = row.remote_synopsis,
        remoteStatus = row.remote_status.toInt(),
        remoteCountry = row.remote_country,
        remoteShowType = row.remote_show_type,
        remoteNetwork = row.remote_network,
        remoteOriginalLanguage = row.remote_original_language,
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

    fun mapSeason(row: Drama_season): DramaSeason = DramaSeason(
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

    fun mapEpisode(row: Drama_episode): DramaEpisode = DramaEpisode(
        id = row.id,
        seriesId = row.series_id,
        seasonId = row.season_id,
        numberText = row.number_text,
        numberSort = row.number_sort,
        absoluteNumber = row.absolute_number?.toInt(),
        broadcastOrder = row.broadcast_order?.toInt(),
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

    fun mapTrack(row: Drama_track): DramaTrack = DramaTrack(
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
