package bacabareng.domain.collection.interactor

import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.repository.CollectionRuleRepository
import dev.zacsweers.metro.Inject

@Inject
class GetSmartCollections(
    private val ruleRepository: CollectionRuleRepository,
) {

    /**
     * All dynamic collections, in `sort_order` (the repository query orders
     * by `sort_order, id`, so the list is already in display order).
     */
    suspend fun await(): List<CollectionRule> {
        return ruleRepository.getAll()
    }

    suspend fun awaitRule(ruleId: Long): CollectionRule? {
        return ruleRepository.getById(ruleId)
    }
}
