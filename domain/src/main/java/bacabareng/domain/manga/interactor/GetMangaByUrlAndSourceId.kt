package bacabareng.domain.manga.interactor

import dev.zacsweers.metro.Inject
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.repository.MangaRepository

@Inject
class GetMangaByUrlAndSourceId(
    private val mangaRepository: MangaRepository,
) {
    suspend fun await(url: String, sourceId: Long): Manga? {
        return mangaRepository.getMangaByUrlAndSourceId(url, sourceId)
    }
}
