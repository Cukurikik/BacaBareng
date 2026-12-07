package bacabareng.domain.media.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

@Inject
class AssignReadingProfile(
    private val profileRepository: ReadingProfileRepository,
) {

    suspend fun await(mediaKind: String, localId: Long, profileId: Long): Result {
        return try {
            if (profileRepository.getById(profileId) == null) return Result.NotFound
            profileRepository.assign(mediaKind, localId, profileId)
            Result.Success
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            Result.InternalError(e)
        }
    }

    sealed interface Result {
        data object Success : Result
        data object NotFound : Result
        data class InternalError(val error: Throwable) : Result
    }
}
