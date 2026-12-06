package bacabareng.domain.manga.interactor

import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.model.MangaWithChapterCount
import bacabareng.domain.manga.repository.MangaRepository
import dev.zacsweers.metro.Inject

@Inject
class GetDuplicateLibraryManga(
    private val mangaRepository: MangaRepository,
) {

    suspend operator fun invoke(manga: Manga): List<MangaWithChapterCount> {
        return mangaRepository.getDuplicateLibraryManga(manga.id, manga.title.lowercase())
    }
}
