package com.bacabareng.app.data.coil

import coil3.key.Keyer
import coil3.request.Options
import com.bacabareng.domain.manga.model.hasCustomCover
import com.bacabareng.app.data.cache.CoverCache
import bacabareng.domain.manga.model.MangaCover
import bacabareng.domain.manga.model.Manga as DomainManga

class MangaKeyer(
    private val coverCache: CoverCache,
) : Keyer<DomainManga> {
    override fun key(data: DomainManga, options: Options): String {
        return if (data.favorite && data.hasCustomCover(coverCache)) {
            "${data.id};${data.coverLastModified}"
        } else {
            "${data.thumbnailUrl};${data.coverLastModified}"
        }
    }
}

class MangaCoverKeyer(
    private val coverCache: CoverCache,
) : Keyer<MangaCover> {
    override fun key(data: MangaCover, options: Options): String {
        return if (data.isMangaFavorite && coverCache.hasCustomCover(data.mangaId)) {
            "${data.mangaId};${data.lastModified}"
        } else {
            "${data.url};${data.lastModified}"
        }
    }
}
