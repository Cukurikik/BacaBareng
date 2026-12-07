package bacabareng.domain.collection.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.domain.media.repository.CollectionRuleRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority
import kotlin.time.Clock

@Inject
class CreateSmartCollection(
    private val ruleRepository: CollectionRuleRepository,
) {

    suspend fun await(name: String, ruleJson: String): Result {
        if (name.isBlank()) return Result.InvalidName
        if (CollectionRuleParser.parse(ruleJson) == null) return Result.InvalidRule
        return try {
            val sortOrder = (ruleRepository.getAll().maxOfOrNull { it.sortOrder } ?: -1) + 1
            val id = ruleRepository.insert(
                name = name,
                mediaKind = "manga",
                ruleJson = ruleJson,
                ruleVersion = CollectionRuleParser.CURRENT_VERSION,
                isDynamic = true,
                sortOrder = sortOrder,
                createdAt = Clock.System.now(),
            )
            Result.Success(id)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            Result.InternalError(e)
        }
    }

    sealed interface Result {
        data class Success(val ruleId: Long) : Result
        data object InvalidName : Result
        data object InvalidRule : Result
        data class InternalError(val error: Throwable) : Result
    }
}
