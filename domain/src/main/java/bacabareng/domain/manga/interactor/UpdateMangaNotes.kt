package bacabareng.domain.manga.interactor

import dev.zacsweers.metro.Inject
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.manga.repository.MangaRepository

@Inject
class UpdateMangaNotes(
    private val mangaRepository: MangaRepository,
) {

    @IgnorableReturnValue
    suspend operator fun invoke(mangaId: Long, notes: String): Boolean {
        return mangaRepository.update(
            MangaUpdate(mangaId) {
                this.notes = notes
            },
        )
    }
}
