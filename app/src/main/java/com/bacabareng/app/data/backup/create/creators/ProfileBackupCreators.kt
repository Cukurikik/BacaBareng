package com.bacabareng.app.data.backup.create.creators

import bacabareng.core.common.extensions.toEpochMillisOrZero
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.drama.repository.DramaRepository
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.repository.ActivityRepository
import bacabareng.domain.media.repository.CollectionRuleRepository
import bacabareng.domain.media.repository.ReadingProfileRepository
import com.bacabareng.app.data.backup.models.BackupActivityEvent
import com.bacabareng.app.data.backup.models.BackupCollectionRule
import com.bacabareng.app.data.backup.models.BackupProfileAssignment
import com.bacabareng.app.data.backup.models.BackupReadingProfile
import dev.zacsweers.metro.Inject

/**
 * Stable identity key for a local entity, so backup entries that reference
 * local ids can be resolved after a restore (local ids do not survive).
 */
suspend fun identityKeyFor(
    mangaRepository: MangaRepository,
    animeRepository: AnimeRepository,
    dramaRepository: DramaRepository,
    mediaId: MediaId,
): String {
    return when (mediaId.kind) {
        MediaKind.MANGA -> {
            val manga = mangaRepository.getMangaById(mediaId.localId)
            "manga:${manga.source}:${manga.url}"
        }
        MediaKind.ANIME -> {
            val series = animeRepository.getSeriesById(mediaId.localId)
            "anime:${series.provider}:${series.remoteId}"
        }
        MediaKind.DRAMA -> {
            val show = dramaRepository.getShowById(mediaId.localId)
            "drama:${show.provider}:${show.remoteId}"
        }
    }
}

@Inject
class CollectionBackupCreator(
    private val collectionRuleRepository: CollectionRuleRepository,
) {

    suspend operator fun invoke(): List<BackupCollectionRule> {
        return collectionRuleRepository.getAll().map { rule ->
            BackupCollectionRule(
                name = rule.name,
                mediaKind = rule.mediaKind,
                ruleJson = rule.ruleJson,
                ruleVersion = rule.ruleVersion,
                isDynamic = rule.isDynamic,
                sortOrder = rule.sortOrder,
                createdAt = rule.createdAt.toEpochMilliseconds(),
            )
        }
    }
}

@Inject
class ActivityBackupCreator(
    private val activityRepository: ActivityRepository,
    private val mangaRepository: MangaRepository,
    private val animeRepository: AnimeRepository,
    private val dramaRepository: DramaRepository,
) {

    suspend operator fun invoke(): List<BackupActivityEvent> {
        return activityRepository.getTimeline(Long.MAX_VALUE).map { event ->
            BackupActivityEvent(
                eventType = event.eventType,
                mediaKind = event.mediaId.kind.code,
                localId = event.mediaId.localId,
                detailJson = event.detailJson,
                occurredAt = event.occurredAt.toEpochMilliseconds(),
                deviceId = event.deviceId,
                syncOpId = event.syncOpId,
                identityKey = identityKeyFor(mangaRepository, animeRepository, dramaRepository, event.mediaId),
            )
        }
    }
}

@Inject
class ReadingProfileBackupCreator(
    private val readingProfileRepository: ReadingProfileRepository,
    private val mangaRepository: MangaRepository,
    private val animeRepository: AnimeRepository,
    private val dramaRepository: DramaRepository,
) {

    suspend operator fun invoke(): List<BackupReadingProfile> {
        return readingProfileRepository.getAll().map { profile ->
            val assignments = readingProfileRepository.getAssignments(profile.id).map { assignment ->
                val mediaId = MediaId(MediaKind.fromCode(assignment.mediaKind) ?: MediaKind.MANGA, assignment.localId)
                BackupProfileAssignment(
                    mediaKind = assignment.mediaKind,
                    localId = assignment.localId,
                    identityKey = identityKeyFor(mangaRepository, animeRepository, dramaRepository, mediaId),
                )
            }
            BackupReadingProfile(
                name = profile.name,
                settingsJson = profile.settingsJson,
                isDefault = profile.isDefault,
                createdAt = profile.createdAt.toEpochMilliseconds(),
                assignments = assignments,
            )
        }
    }
}
