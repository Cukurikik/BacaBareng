package com.bacabareng.app.ui.reader.viewer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bacabareng.app.data.download.DownloadManager
import com.bacabareng.app.source.Source
import com.bacabareng.app.ui.reader.model.ChapterTransition
import bacabareng.domain.manga.model.Manga
import bacabareng.source.local.isLocal

class TransitionDownloadState(
    val currChapterDownloaded: Boolean,
    goingToChapterDownloaded: Boolean,
    private val isGoingToChapterOnDisk: (suspend () -> Boolean)?,
) {
    var goingToChapterDownloaded by mutableStateOf(goingToChapterDownloaded)
        private set

    suspend fun checkDisk() {
        isGoingToChapterOnDisk?.let { goingToChapterDownloaded = it() }
    }
}

fun DownloadManager.transitionDownloadState(
    transition: ChapterTransition,
    manga: Manga?,
    source: Source?,
): TransitionDownloadState? {
    if (manga == null || source == null) return null
    val goingToChapter = transition.to?.chapter.takeUnless { manga.isLocal() }
    return TransitionDownloadState(
        currChapterDownloaded = transition.from.pageLoader?.isLocal == true,
        goingToChapterDownloaded = manga.isLocal() ||
            goingToChapter?.let {
                isChapterDownloaded(
                    chapterName = it.name,
                    chapterScanlator = it.scanlator,
                    chapterUrl = it.url,
                    mangaTitle = manga.title,
                    sourceId = manga.source,
                )
            } ?: false,
        isGoingToChapterOnDisk = goingToChapter?.let {
            {
                isChapterDownloadedOnDisk(
                    chapterName = it.name,
                    chapterScanlator = it.scanlator,
                    chapterUrl = it.url,
                    mangaTitle = manga.title,
                    source = source,
                )
            }
        },
    )
}
