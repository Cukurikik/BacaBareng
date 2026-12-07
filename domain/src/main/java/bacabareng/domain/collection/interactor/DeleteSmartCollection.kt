package bacabareng.domain.collection.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.repository.CollectionRuleRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority

@Inject
class DeleteSmartCollection(
    private val ruleRepository: CollectionRuleRepository,
) {

    suspend fun await(ruleId: Long): Result {
        return try {
            ruleRepository.delete(ruleId)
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
