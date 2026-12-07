package bacabareng.domain.media.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.repository.ReadingProfileRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

@Inject
class UnassignReadingProfile(
    private val profileRepository: ReadingProfileRepository,
) {

    suspend fun await(mediaKind: String, localId: Long): Result {
        return try {
            profileRepository.unassign(mediaKind, localId)
            Result.Success
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            Result.InternalError(e)
        }
    }

    sealed interface Result {
        data object Success : Result
        data class InternalError(val error: Throwable) : Result
    }
}
