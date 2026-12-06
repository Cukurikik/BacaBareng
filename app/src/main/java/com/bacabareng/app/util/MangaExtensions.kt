package com.bacabareng.app.util

import com.bacabareng.domain.manga.interactor.UpdateManga
import com.bacabareng.domain.manga.model.toSManga
import com.bacabareng.app.data.cache.CoverCache
import bacabareng.domain.manga.model.Manga
import bacabareng.source.local.image.LocalCoverManager
import bacabareng.source.local.isLocal
import java.io.InputStream

fun Manga.removeCovers(coverCache: CoverCache) {
    if (isLocal()) return
    coverCache.deleteFromCache(this, true)
}

suspend fun Manga.editCover(
    coverManager: LocalCoverManager,
    stream: InputStream,
    updateManga: UpdateManga,
    coverCache: CoverCache,
) {
    if (isLocal()) {
        coverManager.update(toSManga(), stream)
        updateManga.awaitUpdateCoverLastModified(id)
    } else if (favorite) {
        coverCache.setCustomCoverToCache(this, stream)
        updateManga.awaitUpdateCoverLastModified(id)
    }
}
