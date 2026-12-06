package com.bacabareng.app.data.backup.create.creators

import bacabareng.core.common.extensions.toByteArray
import bacabareng.core.common.extensions.toEpochMillisOrZero
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.drama.model.DramaEpisode
import bacabareng.domain.drama.model.DramaSeason
import bacabareng.domain.drama.model.DramaShow
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.drama.repository.DramaRepository
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.repository.MediaRepository
import com.bacabareng.app.data.backup.models.BackupAnimeEpisode
import com.bacabareng.app.data.backup.models.BackupAnimeSeason
import com.bacabareng.app.data.backup.models.BackupAnimeSeries
import com.bacabareng.app.data.backup.models.BackupDramaEpisode
import com.bacabareng.app.data.backup.models.BackupDramaSeason
import com.bacabareng.app.data.backup.models.BackupDramaShow
import com.bacabareng.app.data.backup.models.BackupExternalId
import com.bacabareng.app.data.backup.models.BackupMediaTitle
import com.bacabareng.app.data.backup.models.BackupSeriesTrack
import dev.zacsweers.metro.Inject

@Inject
class AnimeBackupCreator(
    private val animeRepository: AnimeRepository,
    private val mediaRepository: MediaRepository,
) {

    suspend operator fun invoke(): List<BackupAnimeSeries> {
        return animeRepository.getLibrary().map { series ->
            val id = MediaId(MediaKind.ANIME, series.id)
            val seasons = animeRepository.getSeasons(series.id).map { season ->
                season.toBackup(animeRepository.getEpisodesBySeason(season.id))
            }
            val tracks = animeRepository.getTracks(series.id).map { it.toBackup() }
            val externalIds = mediaRepository.getExternalIds(id).map { it.toBackup() }
            val titles = mediaRepository.getTitles(id)
                .map { (title, normalizedTitle, titleKind) ->
                    BackupMediaTitle(title, normalizedTitle, titleKind)
                }
            BackupAnimeSeries(
                provider = series.provider,
                remoteId = series.remoteId,
                title = series.remoteTitle,
                synopsis = series.remoteSynopsis,
                status = series.remoteStatus,
                format = series.remoteFormat,
                startDate = series.remoteStartDate.toEpochMillisOrZero().takeIf { series.remoteStartDate != null },
                endDate = series.remoteEndDate.toEpochMillisOrZero().takeIf { series.remoteEndDate != null },
                cover = series.remoteCover,
                banner = series.remoteBanner,
                episodeCount = series.remoteEpisodeCount,
                durationMin = series.remoteDurationMin,
                studios = series.remoteStudios.orEmpty(),
                favoriteAt = series.favoriteAt.toEpochMillisOrZero().takeIf { series.favoriteAt != null },
                userStatus = series.status.value,
                userScore = series.score,
                notes = series.notes,
                seasons = seasons,
                tracking = tracks,
                externalIds = externalIds,
                titles = titles,
                memo = series.remoteMemo.toByteArray(),
                nextAiring = series.nextAiring.toEpochMillisOrZero().takeIf { series.nextAiring != null },
                notifyAiring = series.notifyAiring,
                rewatchCount = series.rewatchCount,
                genres = series.remoteGenres.orEmpty(),
            )
        }
    }
}

private fun AnimeSeason.toBackup(episodes: List<AnimeEpisode>) = BackupAnimeSeason(
    seasonNumber = seasonNumber,
    kind = kind,
    title = remoteTitle,
    episodeCount = remoteEpisodeCount,
    startDate = remoteStartDate.toEpochMillisOrZero().takeIf { remoteStartDate != null },
    endDate = remoteEndDate.toEpochMillisOrZero().takeIf { remoteEndDate != null },
    episodes = episodes.map { it.toBackup() },
    memo = remoteMemo.toByteArray(),
)

private fun AnimeEpisode.toBackup() = BackupAnimeEpisode(
    numberText = numberText,
    numberSort = numberSort,
    absoluteNumber = absoluteNumber,
    episodeKind = episodeKind,
    title = remoteTitle,
    synopsis = remoteSynopsis,
    airDate = airDate.toEpochMillisOrZero().takeIf { airDate != null },
    durationMin = durationMin,
    url = remoteUrl,
    watched = watched,
    watchedAt = watchedAt.toEpochMillisOrZero().takeIf { watchedAt != null },
    rewatchCount = rewatchCount,
    memo = remoteMemo.toByteArray(),
)

private fun AnimeTrack.toBackup() = BackupSeriesTrack(
    trackerId = trackerId,
    remoteId = remoteId,
    remoteUrl = remoteUrl,
    libraryId = libraryId,
    title = title,
    status = status,
    score = score,
    lastEpisodeText = lastEpisodeText,
    episodesWatched = episodesWatched,
    startDate = startDate.toEpochMillisOrZero().takeIf { startDate != null },
    finishDate = finishDate.toEpochMillisOrZero().takeIf { finishDate != null },
    private = private,
)

private fun ExternalId.toBackup() = BackupExternalId(
    provider = provider,
    externalId = externalId,
    confidence = confidence,
    provenance = provenance,
    verifiedAt = verifiedAt.toEpochMillisOrZero().takeIf { verifiedAt != null },
)

@Inject
class DramaBackupCreator(
    private val dramaRepository: DramaRepository,
    private val mediaRepository: MediaRepository,
) {

    suspend operator fun invoke(): List<BackupDramaShow> {
        return dramaRepository.getLibrary().map { show ->
            val id = MediaId(MediaKind.DRAMA, show.id)
            val seasons = dramaRepository.getSeasons(show.id).map { season ->
                season.toBackup(dramaRepository.getEpisodesBySeason(season.id))
            }
            val tracks = dramaRepository.getTracks(show.id).map { it.toBackup() }
            val externalIds = mediaRepository.getExternalIds(id).map { it.toBackup() }
            val titles = mediaRepository.getTitles(id)
                .map { (title, normalizedTitle, titleKind) ->
                    BackupMediaTitle(title, normalizedTitle, titleKind)
                }
            BackupDramaShow(
                provider = show.provider,
                remoteId = show.remoteId,
                title = show.remoteTitle,
                synopsis = show.remoteSynopsis,
                status = show.remoteStatus,
                showType = show.remoteShowType,
                startDate = show.remoteStartDate.toEpochMillisOrZero().takeIf { show.remoteStartDate != null },
                endDate = show.remoteEndDate.toEpochMillisOrZero().takeIf { show.remoteEndDate != null },
                cover = show.remoteCover,
                banner = show.remoteBanner,
                episodeCount = show.remoteEpisodeCount,
                durationMin = show.remoteDurationMin,
                studios = show.remoteStudios.orEmpty(),
                favoriteAt = show.favoriteAt.toEpochMillisOrZero().takeIf { show.favoriteAt != null },
                userStatus = show.status.value,
                userScore = show.score,
                notes = show.notes,
                seasons = seasons,
                tracking = tracks,
                externalIds = externalIds,
                titles = titles,
                memo = show.remoteMemo.toByteArray(),
                nextAiring = show.nextAiring.toEpochMillisOrZero().takeIf { show.nextAiring != null },
                notifyAiring = show.notifyAiring,
                rewatchCount = show.rewatchCount,
                country = show.remoteCountry,
                network = show.remoteNetwork,
                originalLanguage = show.remoteOriginalLanguage,
                genres = show.remoteGenres.orEmpty(),
            )
        }
    }
}

private fun DramaSeason.toBackup(episodes: List<DramaEpisode>) = BackupDramaSeason(
    seasonNumber = seasonNumber,
    kind = kind,
    title = remoteTitle,
    episodeCount = remoteEpisodeCount,
    startDate = remoteStartDate.toEpochMillisOrZero().takeIf { remoteStartDate != null },
    endDate = remoteEndDate.toEpochMillisOrZero().takeIf { remoteEndDate != null },
    episodes = episodes.map { it.toBackup() },
    memo = remoteMemo.toByteArray(),
)

private fun DramaEpisode.toBackup() = BackupDramaEpisode(
    numberText = numberText,
    numberSort = numberSort,
    absoluteNumber = absoluteNumber,
    episodeKind = episodeKind,
    title = remoteTitle,
    synopsis = remoteSynopsis,
    airDate = airDate.toEpochMillisOrZero().takeIf { airDate != null },
    durationMin = durationMin,
    url = remoteUrl,
    watched = watched,
    watchedAt = watchedAt.toEpochMillisOrZero().takeIf { watchedAt != null },
    rewatchCount = rewatchCount,
    memo = remoteMemo.toByteArray(),
    broadcastOrder = broadcastOrder,
)

private fun DramaTrack.toBackup() = BackupSeriesTrack(
    trackerId = trackerId,
    remoteId = remoteId,
    remoteUrl = remoteUrl,
    libraryId = libraryId,
    title = title,
    status = status,
    score = score,
    lastEpisodeText = lastEpisodeText,
    episodesWatched = episodesWatched,
    startDate = startDate.toEpochMillisOrZero().takeIf { startDate != null },
    finishDate = finishDate.toEpochMillisOrZero().takeIf { finishDate != null },
    private = private,
)
