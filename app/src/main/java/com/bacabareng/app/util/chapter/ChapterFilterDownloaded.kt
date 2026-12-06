package com.bacabareng.app.util.chapter

import bacabareng.domain.chapter.model.Chapter
import bacabareng.domain.manga.model.Manga
import bacabareng.source.local.isLocal
import com.bacabareng.app.data.download.DownloadCache

/**
 * Returns a copy of the list with not downloaded chapters removed.
 */
fun List<Chapter>.filterDownloaded(manga: Manga, downloadCache: DownloadCache): List<Chapter> {
    if (manga.isLocal()) return this

    return filter { downloadCache.isChapterDownloaded(it.name, it.scanlator, it.url, manga.title, manga.source) }
}
