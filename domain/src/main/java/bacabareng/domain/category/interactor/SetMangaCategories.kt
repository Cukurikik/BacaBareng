package bacabareng.domain.category.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.manga.repository.MangaRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

@Inject
class SetMangaCategories(
    private val mangaRepository: MangaRepository,
) {

    suspend fun await(mangaId: Long, categoryIds: List<Long>) {
        try {
            mangaRepository.setMangaCategories(mangaId, categoryIds)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
        }
    }
}
