package bacabareng.domain.media.interactor

import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.Inject

/**
 * The profile assigned to one title, or null when the title has none or
 * the profile is gone. The caller parses the settings: a profile whose
 * stored JSON does not parse is still returned, so the caller can show it
 * as broken instead of silently dropping it.
 */
@Inject
class GetAssignedReadingProfile(
    private val profileRepository: ReadingProfileRepository,
) {

    suspend fun await(mediaKind: String, localId: Long): ReadingProfile? {
        return try {
            val assignment = profileRepository.getAssignmentFor(mediaKind, localId) ?: return null
            profileRepository.getById(assignment.profileId)
        } catch (_: Exception) {
            null
        }
    }
}
