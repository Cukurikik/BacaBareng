package bacabareng.domain.collection.interactor

import bacabareng.core.common.util.system.logcat
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.domain.media.repository.CollectionRuleRepository
import dev.zacsweers.metro.Inject
import logcat.LogPriority
import kotlin.time.Clock

@Inject
class UpdateSmartCollection(
    private val ruleRepository: CollectionRuleRepository,
) {

    suspend fun await(rule: CollectionRule, name: String, ruleJson: String): Result {
        if (name.isBlank()) return Result.InvalidName
        if (CollectionRuleParser.parse(ruleJson) == null) return Result.InvalidRule
        return try {
            ruleRepository.update(
                id = rule.id,
                name = name,
                mediaKind = rule.mediaKind,
                ruleJson = ruleJson,
                ruleVersion = CollectionRuleParser.CURRENT_VERSION,
                isDynamic = rule.isDynamic,
                sortOrder = rule.sortOrder,
                updatedAt = Clock.System.now(),
            )
            Result.Success
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            Result.InternalError(e)
        }
    }

    sealed interface Result {
        data object Success : Result
        data object InvalidName : Result
        data object InvalidRule : Result
        data class InternalError(val error: Throwable) : Result
    }
}
