package bacabareng.domain.manga.interactor

import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.repository.MangaRepository
import dev.zacsweers.metro.Inject

@Inject
class GetMangaByUrlAndSourceId(
    private val mangaRepository: MangaRepository,
) {
    suspend fun await(url: String, sourceId: Long): Manga? {
        return mangaRepository.getMangaByUrlAndSourceId(url, sourceId)
    }
}
