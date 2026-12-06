package bacabareng.domain.category.interactor

import dev.zacsweers.metro.Inject
import bacabareng.domain.library.model.LibraryDisplayMode
import bacabareng.domain.library.service.LibraryPreferences

@Inject
class SetDisplayMode(
    private val preferences: LibraryPreferences,
) {

    fun await(display: LibraryDisplayMode) {
        preferences.displayMode.set(display)
    }
}
