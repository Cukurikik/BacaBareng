package bacabareng.domain.chapter.interactor

import dev.zacsweers.metro.Inject
import bacabareng.domain.chapter.model.ChapterSummary
import bacabareng.domain.chapter.repository.ChapterRepository

@Inject
class GetChapterSummaryByMangaId(
    private val chapterRepository: ChapterRepository,
) {

    suspend fun await(mangaId: Long): ChapterSummary {
        return chapterRepository.getChapterSummaryByMangaId(mangaId)
    }
}
