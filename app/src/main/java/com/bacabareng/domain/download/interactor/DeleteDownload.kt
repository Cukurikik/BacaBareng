package com.bacabareng.domain.download.interactor

import dev.zacsweers.metro.Inject
import com.bacabareng.app.data.download.DownloadManager
import bacabareng.domain.chapter.model.Chapter
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.source.service.SourceManager

@Inject
class DeleteDownload(
    private val sourceManager: SourceManager,
    private val downloadManager: DownloadManager,
) {

    suspend fun awaitAll(manga: Manga, vararg chapters: Chapter) {
        sourceManager.get(manga.source)?.let { source ->
            downloadManager.deleteChapters(chapters.toList(), manga, source)
        }
    }
}
