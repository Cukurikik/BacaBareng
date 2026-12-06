package bacabareng.domain.category.interactor

import bacabareng.domain.library.model.LibraryDisplayMode
import bacabareng.domain.library.service.LibraryPreferences
import dev.zacsweers.metro.Inject

@Inject
class SetDisplayMode(
    private val preferences: LibraryPreferences,
) {

    fun await(display: LibraryDisplayMode) {
        preferences.displayMode.set(display)
    }
}
