package com.bacabareng.app.data.migration

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkerParameters
import bacabareng.app.di.AppGraph
import bacabareng.app.di.appGraph
import bacabareng.core.common.util.system.logcat
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.TitleNormalizer
import bacabareng.domain.media.repository.MediaRepository
import com.bacabareng.app.util.system.workManager
import dev.zacsweers.metro.Inject
import logcat.LogPriority

/**
 * Idempotent backfill for the v22/v24 columns (design §5.2/§5.4): manga
 * written before the migrations have NULL normalized_title and no
 * manga_genre rows. Runs in the background, in chunks, never blocking
 * app start; re-running after a crash or a kill is a no-op. Enqueued
 * once from [App.onCreate] with KEEP, so it runs at most once per
 * install until it succeeds.
 */
class BackfillWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    private val graph: AppGraph = context.appGraph()

    @Inject
    private lateinit var mangaRepository: MangaRepository

    @Inject
    private lateinit var mediaRepository: MediaRepository

    override suspend fun doWork(): Result {
        graph.inject(this)
        return try {
            backfillNormalizedTitles()
            backfillGenres()
            Result.success()
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Backfill failed, will retry" }
            Result.retry()
        }
    }

    private suspend fun backfillNormalizedTitles() {
        while (true) {
            val batch = mangaRepository.getMangaWithoutNormalizedTitle(BATCH_SIZE)
            if (batch.isEmpty()) return
            batch.forEach { manga ->
                val normalized = TitleNormalizer.normalize(manga.title)
                // A title with no normalizable form ("Manga", "!!!", "")
                // is stored as '' (see manga.sq): NULL means "not
                // processed yet", so writing NULL back would make the
                // worker pick this row up again on every pass, forever.
                mangaRepository.updateNormalizedTitle(manga.id, normalized ?: "")
                // Mirror the main title into media_title (§3.5) so search
                // and backup see manga titles too — but never a title
                // with no normalized form: NULL never conflicts in the
                // media_title UNIQUE index, so every pass would add
                // another duplicate row for the same title.
                if (normalized != null) {
                    mediaRepository.addTitle(
                        MediaId(MediaKind.MANGA, manga.id),
                        title = manga.title,
                        titleKind = "main",
                    )
                }
            }
        }
    }

    private suspend fun backfillGenres() {
        while (true) {
            val batch = mangaRepository.getMangaForGenreBackfill(BATCH_SIZE)
            if (batch.isEmpty()) return
            batch.forEach { (mangaId, genres) ->
                mangaRepository.insertMangaGenres(mangaId, genres)
            }
        }
    }

    companion object {
        const val TAG = "BackfillWorker"
        private const val BATCH_SIZE = 500L

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<BackfillWorker>().build()
            context.workManager.enqueueUniqueWork(TAG, ExistingWorkPolicy.KEEP, request)
        }
    }
}
