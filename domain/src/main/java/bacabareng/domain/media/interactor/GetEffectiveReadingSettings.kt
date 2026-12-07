package bacabareng.domain.media.interactor

import bacabareng.domain.media.model.ReadingProfileSettingsResolver
import bacabareng.domain.media.model.ResolvedReadingSettings
import dev.zacsweers.metro.Inject

/**
 * The settings one title actually reads with: its assigned profile where
 * set, the per-manga `viewerFlags` reading mode where set, and the global
 * preferences everywhere else. A missing or corrupt profile resolves to
 * the globals, never to a crash and never to a factory default the user
 * did not ask for.
 */
@Inject
class GetEffectiveReadingSettings(
    private val getAssignedProfileSettings: GetAssignedProfileSettings,
) {

    suspend fun await(
        mediaKind: String,
        localId: Long,
        global: ResolvedReadingSettings,
        mangaReadingModeFlag: Int,
    ): ResolvedReadingSettings {
        val profile = getAssignedProfileSettings.await(mediaKind, localId)
        return ReadingProfileSettingsResolver.resolve(global, profile, mangaReadingModeFlag)
    }
}
