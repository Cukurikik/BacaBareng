package bacabareng.domain.media.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

/**
 * Deletes a profile. The database drops its assignments with it (FK
 * cascade on `media_profile.profile_id`), so every title that used the
 * profile reads with the global preferences again — never with a stale or
 * factory-default profile.
 */
@Inject
class DeleteReadingProfile(
    private val profileRepository: ReadingProfileRepository,
) {

    suspend fun await(profileId: Long): Result {
        return try {
            if (profileRepository.getById(profileId) == null) return Result.NotFound
            profileRepository.delete(profileId)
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
