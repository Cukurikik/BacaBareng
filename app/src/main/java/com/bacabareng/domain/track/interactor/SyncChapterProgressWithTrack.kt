package com.bacabareng.domain.track.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.chapter.interactor.GetChaptersByMangaId
import bacabareng.domain.chapter.interactor.UpdateChapter
import bacabareng.domain.chapter.model.ChapterUpdate
import bacabareng.domain.track.interactor.UpsertTrack
import bacabareng.domain.track.model.Track
import com.bacabareng.app.data.track.EnhancedTracker
import com.bacabareng.app.data.track.Tracker
import com.bacabareng.domain.track.model.toDbTrack
import com.bacabareng.domain.track.model.toDomainTrack
import dev.zacsweers.metro.Inject
import kotlin.math.max
import logcat.LogPriority

@Inject
class SyncChapterProgressWithTrack(
    private val updateChapter: UpdateChapter,
    private val upsertTrack: UpsertTrack,
    private val getChaptersByMangaId: GetChaptersByMangaId,
) {

    suspend fun await(
        mangaId: Long,
        remoteTrack: Track,
        tracker: Tracker,
    ) {
        if (tracker !is EnhancedTracker) {
            return
        }

        val sortedChapters = getChaptersByMangaId.await(mangaId)
            .sortedBy { it.chapterNumber }
            .filter { it.isRecognizedNumber }

        val chapterUpdates = sortedChapters
            .filter { chapter -> chapter.chapterNumber <= remoteTrack.lastChapterRead && !chapter.read }
            .map { ChapterUpdate(it.id) { read = true } }

        // only take into account continuous reading
        val localLastRead = sortedChapters.takeWhile { it.read }.lastOrNull()?.chapterNumber ?: 0F
        val lastRead = max(remoteTrack.lastChapterRead, localLastRead.toDouble())
        val updatedTrack = remoteTrack.copy(lastChapterRead = lastRead).toDbTrack()

        try {
            // Trackers apply changes such as the status to this track; some return a search result
            val _ = tracker.update(updatedTrack)
            updateChapter.awaitAll(chapterUpdates)
            upsertTrack.await(updatedTrack.toDomainTrack(idRequired = false)!!)
        } catch (e: Throwable) {
            logcat(LogPriority.WARN, e)
        }
    }
}
