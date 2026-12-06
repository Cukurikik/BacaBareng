package com.bacabareng.app.data.backup.restore.restorers

import bacabareng.core.common.extensions.toInstantOrNull
import bacabareng.core.common.extensions.toJsonObject
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.drama.repository.DramaRepository
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.WatchStatus
import bacabareng.domain.media.repository.ActivityRepository
import bacabareng.domain.media.repository.CollectionRuleRepository
import bacabareng.domain.media.repository.MediaRepository
import bacabareng.domain.media.repository.ReadingProfileRepository
import com.bacabareng.app.data.backup.models.BackupActivityEvent
import com.bacabareng.app.data.backup.models.BackupAnimeSeries
import com.bacabareng.app.data.backup.models.BackupCollectionRule
import com.bacabareng.app.data.backup.models.BackupDramaShow
import com.bacabareng.app.data.backup.models.BackupReadingProfile
import com.bacabareng.app.data.backup.models.BackupSeriesTrack
import dev.zacsweers.metro.Inject
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

/**
 * Resolves a backup identity key (`manga:<source>:<url>` or
 * `anime|drama:<provider>:<remoteId>`) to the new local id after restore.
 * Returns null when the entity was not restored.
 */
suspend fun resolveIdentityKey(
    mangaRepository: MangaRepository,
    animeRepository: AnimeRepository,
    dramaRepository: DramaRepository,
    identityKey: String,
): MediaId? {
    val parts = identityKey.split(":", limit = 3)
    if (parts.size < 3) return null
    return when (parts[0]) {
        "manga" -> {
            val source = parts[1].toLongOrNull() ?: return null
            mangaRepository.getMangaByUrlAndSourceId(parts[2], source)?.let { MediaId(MediaKind.MANGA, it.id) }
        }
        "anime" -> {
            animeRepository.getSeriesByProviderRemoteId(parts[1], parts[2])?.let { MediaId(MediaKind.ANIME, it.id) }
        }
        "drama" -> {
            dramaRepository.getShowByProviderRemoteId(parts[1], parts[2])?.let { MediaId(MediaKind.DRAMA, it.id) }
        }
        else -> null
    }
}

@Inject
class AnimeRestorer(
    private val animeRepository: AnimeRepository,
    private val mediaRepository: MediaRepository,
) {

    suspend fun restore(backupSeries: List<BackupAnimeSeries>) {
        backupSeries.forEach { backup ->
            val existing = animeRepository.getSeriesByProviderRemoteId(backup.provider, backup.remoteId)
            val seriesId = existing?.id ?: animeRepository.insertSeries(
                provider = backup.provider,
                remoteId = backup.remoteId,
                remoteTitle = backup.title,
                remoteSynopsis = backup.synopsis,
                remoteStatus = backup.status,
                remoteFormat = backup.format,
                remoteStartDate = backup.startDate?.toInstantOrNull(),
                remoteEndDate = backup.endDate?.toInstantOrNull(),
                remoteCover = backup.cover,
                remoteBanner = backup.banner,
                remoteEpisodeCount = backup.episodeCount,
                remoteDurationMin = backup.durationMin,
                remoteStudios = backup.studios.ifEmpty { null },
                remoteGenres = backup.genres.ifEmpty { null },
                remoteMemo = backup.memo.toJsonObject(),
            )
            val id = MediaId(MediaKind.ANIME, seriesId)
            backup.externalIds.forEach { externalId ->
                mediaRepository.addExternalId(
                    id,
                    ExternalId(
                        provider = externalId.provider,
                        externalId = externalId.externalId,
                        confidence = externalId.confidence,
                        provenance = externalId.provenance,
                        verifiedAt = externalId.verifiedAt?.let { Instant.fromEpochMilliseconds(it) },
                    ),
                )
            }
            backup.titles.forEach { title ->
                mediaRepository.addTitle(id, title.title, title.titleKind)
            }
            backup.seasons.forEach { season ->
                // insertSeries already created the implicit season; reuse it
                // when the backup season is implicit, otherwise create it.
                val seasonId = if (season.seasonNumber == null) {
                    animeRepository.getSeasons(seriesId).firstOrNull { it.seasonNumber == null }?.id
                        ?: animeRepository.insertSeason(
                            seriesId = seriesId,
                            seasonNumber = null,
                            kind = season.kind,
                            remoteTitle = season.title,
                            remoteEpisodeCount = season.episodeCount,
                            remoteStartDate = season.startDate?.toInstantOrNull(),
                            remoteEndDate = season.endDate?.toInstantOrNull(),
                            remoteMemo = season.memo.toJsonObject(),
                        )
                } else {
                    animeRepository.insertSeason(
                        seriesId = seriesId,
                        seasonNumber = season.seasonNumber,
                        kind = season.kind,
                        remoteTitle = season.title,
                        remoteEpisodeCount = season.episodeCount,
                        remoteStartDate = season.startDate?.toInstantOrNull(),
                        remoteEndDate = season.endDate?.toInstantOrNull(),
                        remoteMemo = season.memo.toJsonObject(),
                    )
                }
                season.episodes.forEach { episode ->
                    animeRepository.insertEpisode(
                        seriesId = seriesId,
                        seasonId = seasonId,
                        numberText = episode.numberText,
                        numberSort = episode.numberSort,
                        absoluteNumber = episode.absoluteNumber,
                        episodeKind = episode.episodeKind,
                        remoteTitle = episode.title,
                        remoteSynopsis = episode.synopsis,
                        airDate = episode.airDate?.toInstantOrNull(),
                        durationMin = episode.durationMin,
                        remoteUrl = episode.url,
                        remoteMemo = episode.memo.toJsonObject(),
                        watched = episode.watched,
                        watchedAt = episode.watchedAt?.toInstantOrNull(),
                        rewatchCount = episode.rewatchCount,
                    )
                }
            }
            backup.tracking.forEach { track ->
                animeRepository.upsertTrack(track.toAnimeTrack(seriesId))
            }
            // User state is restored last: status COMPLETED is only kept
            // when the completion rule passes (setUserStatus enforces it).
            animeRepository.setFavorite(seriesId, backup.favoriteAt?.let { Instant.fromEpochMilliseconds(it) })
            animeRepository.setUserStatus(seriesId, WatchStatus.fromValue(backup.userStatus))
        }
    }
}

private fun BackupSeriesTrack.toAnimeTrack(seriesId: Long) = AnimeTrack(
    id = -1,
    seriesId = seriesId,
    trackerId = trackerId,
    remoteId = remoteId,
    remoteUrl = remoteUrl,
    libraryId = libraryId,
    title = title,
    status = status,
    score = score,
    lastEpisodeText = lastEpisodeText,
    episodesWatched = episodesWatched,
    startDate = startDate?.let { Instant.fromEpochMilliseconds(it) },
    finishDate = finishDate?.let { Instant.fromEpochMilliseconds(it) },
    private = private,
    updatedAt = null,
    rowVersion = 1,
    updatedBy = null,
)

@Inject
class DramaRestorer(
    private val dramaRepository: DramaRepository,
    private val mediaRepository: MediaRepository,
) {

    suspend fun restore(backupShows: List<BackupDramaShow>) {
        backupShows.forEach { backup ->
            val existing = dramaRepository.getShowByProviderRemoteId(backup.provider, backup.remoteId)
            val showId = existing?.id ?: dramaRepository.insertShow(
                provider = backup.provider,
                remoteId = backup.remoteId,
                remoteTitle = backup.title,
                remoteSynopsis = backup.synopsis,
                remoteStatus = backup.status,
                remoteCountry = backup.country,
                remoteShowType = backup.showType,
                remoteNetwork = backup.network,
                remoteOriginalLanguage = backup.originalLanguage,
                remoteStartDate = backup.startDate?.toInstantOrNull(),
                remoteEndDate = backup.endDate?.toInstantOrNull(),
                remoteCover = backup.cover,
                remoteBanner = backup.banner,
                remoteEpisodeCount = backup.episodeCount,
                remoteDurationMin = backup.durationMin,
                remoteStudios = backup.studios.ifEmpty { null },
                remoteGenres = backup.genres.ifEmpty { null },
                remoteMemo = backup.memo.toJsonObject(),
            )
            val id = MediaId(MediaKind.DRAMA, showId)
            backup.externalIds.forEach { externalId ->
                mediaRepository.addExternalId(
                    id,
                    ExternalId(
                        provider = externalId.provider,
                        externalId = externalId.externalId,
                        confidence = externalId.confidence,
                        provenance = externalId.provenance,
                        verifiedAt = externalId.verifiedAt?.let { Instant.fromEpochMilliseconds(it) },
                    ),
                )
            }
            backup.titles.forEach { title ->
                mediaRepository.addTitle(id, title.title, title.titleKind)
            }
            backup.seasons.forEach { season ->
                val seasonId = if (season.seasonNumber == null) {
                    dramaRepository.getSeasons(showId).firstOrNull { it.seasonNumber == null }?.id
                        ?: dramaRepository.insertSeason(
                            showId = showId,
                            seasonNumber = null,
                            kind = season.kind,
                            remoteTitle = season.title,
                            remoteEpisodeCount = season.episodeCount,
                            remoteStartDate = season.startDate?.toInstantOrNull(),
                            remoteEndDate = season.endDate?.toInstantOrNull(),
                            remoteMemo = season.memo.toJsonObject(),
                        )
                } else {
                    dramaRepository.insertSeason(
                        showId = showId,
                        seasonNumber = season.seasonNumber,
                        kind = season.kind,
                        remoteTitle = season.title,
                        remoteEpisodeCount = season.episodeCount,
                        remoteStartDate = season.startDate?.toInstantOrNull(),
                        remoteEndDate = season.endDate?.toInstantOrNull(),
                        remoteMemo = season.memo.toJsonObject(),
                    )
                }
                season.episodes.forEach { episode ->
                    dramaRepository.insertEpisode(
                        showId = showId,
                        seasonId = seasonId,
                        numberText = episode.numberText,
                        numberSort = episode.numberSort,
                        absoluteNumber = episode.absoluteNumber,
                        broadcastOrder = episode.broadcastOrder,
                        episodeKind = episode.episodeKind,
                        remoteTitle = episode.title,
                        remoteSynopsis = episode.synopsis,
                        airDate = episode.airDate?.toInstantOrNull(),
                        durationMin = episode.durationMin,
                        remoteUrl = episode.url,
                        remoteMemo = episode.memo.toJsonObject(),
                        watched = episode.watched,
                        watchedAt = episode.watchedAt?.toInstantOrNull(),
                        rewatchCount = episode.rewatchCount,
                    )
                }
            }
            backup.tracking.forEach { track ->
                dramaRepository.upsertTrack(track.toDramaTrack(showId))
            }
            dramaRepository.setFavorite(showId, backup.favoriteAt?.let { Instant.fromEpochMilliseconds(it) })
            dramaRepository.setUserStatus(showId, WatchStatus.fromValue(backup.userStatus))
        }
    }
}

private fun BackupSeriesTrack.toDramaTrack(showId: Long) = DramaTrack(
    id = -1,
    seriesId = showId,
    trackerId = trackerId,
    remoteId = remoteId,
    remoteUrl = remoteUrl,
    libraryId = libraryId,
    title = title,
    status = status,
    score = score,
    lastEpisodeText = lastEpisodeText,
    episodesWatched = episodesWatched,
    startDate = startDate?.let { Instant.fromEpochMilliseconds(it) },
    finishDate = finishDate?.let { Instant.fromEpochMilliseconds(it) },
    private = private,
    updatedAt = null,
    rowVersion = 1,
    updatedBy = null,
)

@Inject
class CollectionRestorer(
    private val collectionRuleRepository: CollectionRuleRepository,
) {

    suspend fun restore(rules: List<BackupCollectionRule>) {
        rules.forEach { rule ->
            collectionRuleRepository.insert(
                name = rule.name,
                mediaKind = rule.mediaKind,
                ruleJson = rule.ruleJson,
                ruleVersion = rule.ruleVersion,
                isDynamic = rule.isDynamic,
                sortOrder = rule.sortOrder,
                createdAt = Instant.fromEpochMilliseconds(rule.createdAt),
            )
        }
    }
}

@Inject
class ActivityRestorer(
    private val activityRepository: ActivityRepository,
    private val mangaRepository: MangaRepository,
    private val animeRepository: AnimeRepository,
    private val dramaRepository: DramaRepository,
) {

    suspend fun restore(events: List<BackupActivityEvent>) {
        events.forEach { event ->
            val mediaId = resolveIdentityKey(mangaRepository, animeRepository, dramaRepository, event.identityKey)
                ?: return@forEach
            activityRepository.recordEvent(
                eventType = event.eventType,
                mediaId = mediaId,
                detailJson = event.detailJson,
                occurredAt = Instant.fromEpochMilliseconds(event.occurredAt),
                deviceId = event.deviceId,
                syncOpId = event.syncOpId,
            )
        }
    }
}

@Inject
class ReadingProfileRestorer(
    private val readingProfileRepository: ReadingProfileRepository,
    private val mangaRepository: MangaRepository,
    private val animeRepository: AnimeRepository,
    private val dramaRepository: DramaRepository,
) {

    suspend fun restore(profiles: List<BackupReadingProfile>) {
        profiles.forEach { profile ->
            val profileId = readingProfileRepository.insert(
                name = profile.name,
                settingsJson = profile.settingsJson,
                isDefault = profile.isDefault,
                createdAt = Instant.fromEpochMilliseconds(profile.createdAt),
            )
            profile.assignments.forEach { assignment ->
                val mediaId = resolveIdentityKey(
                    mangaRepository, animeRepository, dramaRepository, assignment.identityKey,
                ) ?: return@forEach
                readingProfileRepository.assign(mediaId.kind.code, mediaId.localId, profileId)
            }
        }
    }
}
