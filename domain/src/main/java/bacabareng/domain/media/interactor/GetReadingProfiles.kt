package bacabareng.domain.media.interactor

import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.Inject

@Inject
class GetReadingProfiles(
    private val profileRepository: ReadingProfileRepository,
) {

    suspend fun await(): List<ReadingProfile> {
        return profileRepository.getAll()
    }

    suspend fun awaitProfile(profileId: Long): ReadingProfile? {
        return profileRepository.getById(profileId)
    }
}
