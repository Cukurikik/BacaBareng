package bacabareng.domain.collection.model

import bacabareng.domain.library.model.LibraryManga

/**
 * The three honest outcomes of evaluating a smart collection (F03, 05 §4.8):
 * a valid rule with matches, a valid rule with no matches, and a rule whose
 * JSON does not parse. The invalid case carries the rule name so the UI can
 * say the rule itself is broken instead of silently showing an empty list
 * as if the collection were genuinely empty.
 */
sealed interface SmartCollectionContents {

    data class Populated(val items: List<LibraryManga>) : SmartCollectionContents

    data object Empty : SmartCollectionContents

    data class InvalidRule(val ruleName: String) : SmartCollectionContents
}
