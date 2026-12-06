package bacabareng.domain.source.models

import bacabareng.domain.chapter.model.Chapter
import bacabareng.domain.manga.model.Manga

data class RemoteMangaUpdate(
    val manga: Manga,
    val newChapters: List<Chapter>,
)
