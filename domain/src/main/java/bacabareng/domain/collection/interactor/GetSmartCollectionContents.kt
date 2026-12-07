package bacabareng.domain.collection.interactor

import bacabareng.domain.collection.model.SmartCollectionContents
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.domain.media.repository.CollectionRuleRepository
import dev.zacsweers.metro.Inject
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Evaluates one smart collection into its manga (F03, 05 §4.8). Matching
 * stays in SQL through [CollectionRuleRepository.evaluate]; the manga rows
 * for the matched ids are then loaded by id, never by filtering the whole
 * library in memory. A rule that does not parse is reported as
 * [SmartCollectionContents.InvalidRule], never as an empty collection.
 */
@Inject
class GetSmartCollectionContents(
    private val ruleRepository: CollectionRuleRepository,
    private val mangaRepository: MangaRepository,
) {

    suspend fun await(rule: CollectionRule, now: Instant = Clock.System.now()): SmartCollectionContents {
        val definition = CollectionRuleParser.parse(rule.ruleJson)
            ?: return SmartCollectionContents.InvalidRule(rule.name)
        val ids = ruleRepository.evaluate(definition, now)
        if (ids.isEmpty()) return SmartCollectionContents.Empty
        // A title can leave the library between evaluation and load, so an
        // empty load is the same explicit empty state, never a blank list.
        val items = mangaRepository.getLibraryMangaByIds(ids)
        if (items.isEmpty()) return SmartCollectionContents.Empty
        return SmartCollectionContents.Populated(items)
    }

    suspend fun await(ruleId: Long, now: Instant = Clock.System.now()): SmartCollectionContents? {
        val rule = ruleRepository.getById(ruleId) ?: return null
        return await(rule, now)
    }
}
