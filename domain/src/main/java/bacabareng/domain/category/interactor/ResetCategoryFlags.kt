package bacabareng.domain.category.interactor

import dev.zacsweers.metro.Inject
import bacabareng.domain.category.repository.CategoryRepository
import bacabareng.domain.library.model.plus
import bacabareng.domain.library.service.LibraryPreferences

@Inject
class ResetCategoryFlags(
    private val preferences: LibraryPreferences,
    private val categoryRepository: CategoryRepository,
) {

    suspend fun await() {
        val sort = preferences.sortingMode.get()
        categoryRepository.updateAllFlags(sort.type + sort.direction)
    }
}
