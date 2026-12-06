package com.bacabareng.app.data.backup.restore.restorers

import bacabareng.domain.backup.model.RestoredHistory
import bacabareng.domain.backup.model.RestoredManga
import bacabareng.domain.backup.repository.RestoreRepository
import bacabareng.domain.category.interactor.GetCategories
import bacabareng.domain.manga.interactor.FetchInterval
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.repository.MediaRepository
import com.bacabareng.app.data.backup.models.BackupCategory
import com.bacabareng.app.data.backup.models.BackupManga
import dev.zacsweers.metro.Inject
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
class MangaRestorer(
    private val restoreRepository: RestoreRepository,
    private val getCategories: GetCategories,
    private val fetchInterval: FetchInterval,
    private val mangaRepository: MangaRepository,
    private val mediaRepository: MediaRepository,
) {

    private val timeZone = TimeZone.currentSystemDefault()
    private val now = Clock.System.now().toLocalDateTime(timeZone)
    private val currentFetchWindow = fetchInterval.getWindow(now.date, timeZone)

    /**
     * Restores [backupMangas] all together, so either every one of them is restored or none is.
     */
    suspend fun restore(
        backupMangas: List<BackupManga>,
        backupCategories: List<BackupCategory>,
    ) {
        val dbCategoriesByName = getCategories.await().associateBy { it.name }
        val backupCategoriesByOrder = backupCategories.associateBy { it.order }

        val entries = backupMangas.map { backupManga ->
            RestoredManga(
                manga = backupManga.getMangaImpl(),
                chapters = backupManga.chapters.map { it.toChapterImpl() },
                categoryIds = backupManga.categories.mapNotNull { backupCategoryOrder ->
                    backupCategoriesByOrder[backupCategoryOrder]?.let { backupCategory ->
                        dbCategoriesByName[backupCategory.name]?.id
                    }
                },
                history = backupManga.history.map {
                    val history = it.getHistoryImpl()
                    RestoredHistory(it.url, history.readAt, history.readDuration)
                },
                tracks = backupManga.tracking.map { it.getTrackImpl() },
                excludedScanlators = backupManga.excludedScanlators,
            )
        }

        restoreRepository.restoreManga(entries) { manga ->
            fetchInterval.withFetchInterval(manga, now, timeZone, currentFetchWindow).apply {
                // A next update still ahead was worked out with the chapters the backup came from
                manga.nextUpdate
                    ?.takeIf { it >= currentFetchWindow.start }
                    ?.let { nextUpdate = it }
            }
        }

        // Fields 114/115: external ids and alternate titles, resolved to the
        // restored rows by (source, url).
        backupMangas.forEach { backupManga ->
            val restored = mangaRepository.getMangaByUrlAndSourceId(backupManga.url, backupManga.source)
                ?: return@forEach
            val mediaId = MediaId(MediaKind.MANGA, restored.id)
            backupManga.externalIds.forEach { externalId ->
                mediaRepository.addExternalId(
                    mediaId,
                    ExternalId(
                        provider = externalId.provider,
                        externalId = externalId.externalId,
                        confidence = externalId.confidence,
                        provenance = externalId.provenance,
                        verifiedAt = externalId.verifiedAt?.let { Instant.fromEpochMilliseconds(it) },
                    ),
                )
            }
            backupManga.titles.forEach { title ->
                mediaRepository.addTitle(mediaId, title.title, title.titleKind)
            }
        }
    }
}
