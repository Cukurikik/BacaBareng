package bacabareng.domain.recommendation.model

import bacabareng.domain.manga.model.Manga

/**
 * One local-first recommendation (F01). The score is derived data: it is
 * recomputed from `history` + `manga` on every read and is never stored,
 * so it may be dropped or recomputed without losing user data.
 */
data class DiscoverRecommendation(
    val manga: Manga,
    val score: Double,
    val reasons: List<DiscoverReason>,
) {
    init {
        require(reasons.isNotEmpty()) { "A recommendation without a reason must never be shown" }
    }
}

/**
 * Why this title is recommended. Every recommendation carries at least one
 * reason; the UI renders them verbatim, so they must name the seed title
 * or the source instead of a bare score.
 */
sealed interface DiscoverReason {

    /** Shares [sharedGenres] with [seedTitle], a title the user has read. */
    data class GenreMatch(
        val seedTitle: String,
        val sharedGenres: List<String>,
    ) : DiscoverReason

    /**
     * No reading signal exists, so this is a per-source fallback pick from
     * the local cache, ranked by most recent update — not a popularity
     * ranking, because no popularity data exists locally.
     */
    data class PopularFallback(val sourceName: String) : DiscoverReason
}

/** What the Discover screen shows for the current library state. */
sealed interface DiscoverResult {

    /** The user turned Discover off; the section must not be shown. */
    data object Disabled : DiscoverResult

    /** Nothing to recommend: the library and the local cache are empty. */
    data object Empty : DiscoverResult

    /**
     * Recommendations to show. [fallback] is true when they come from the
     * per-source fallback instead of reading history, so the UI can say so.
     */
    data class Populated(
        val recommendations: List<DiscoverRecommendation>,
        val fallback: Boolean,
    ) : DiscoverResult
}
