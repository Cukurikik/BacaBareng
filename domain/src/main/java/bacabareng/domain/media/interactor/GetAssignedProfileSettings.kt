package bacabareng.domain.media.interactor

import bacabareng.domain.media.model.ReadingProfileSettings
import bacabareng.domain.media.model.ReadingProfileSettingsParser
import dev.zacsweers.metro.Inject

/**
 * The parsed settings of the profile assigned to one title, or null when
 * the title has no profile, the profile is gone, or its stored JSON does
 * not parse. Null always means "read with the global preferences": a
 * corrupt profile never crashes the reader and never blocks the title.
 */
@Inject
class GetAssignedProfileSettings(
    private val getAssignedReadingProfile: GetAssignedReadingProfile,
) {

    suspend fun await(mediaKind: String, localId: Long): ReadingProfileSettings? {
        val profile = getAssignedReadingProfile.await(mediaKind, localId) ?: return null
        return ReadingProfileSettingsParser.parse(profile.settingsJson)
    }
}
