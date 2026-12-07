package bacabareng.domain.recommendation

import bacabareng.domain.manga.model.Manga
import bacabareng.domain.recommendation.model.DiscoverReason
import bacabareng.domain.recommendation.model.DiscoverRecommendation
import com.bacabareng.app.source.model.SManga

/** One read title feeding the scorer: the title plus its total read time. */
data class DiscoverSeed(
    val manga: Manga,
    val readDuration: Long,
)

/**
 * Pure local-first scorer (F01). No provider, no network, no stored state:
 * every function here is deterministic over the [Manga] rows and the
 * [DiscoverSeed] read durations it is given.
 *
 * Rules, in order:
 * - A seed is a title with a positive total `history.read_duration`.
 *   A seed weighs its share of the total read time, boosted when the seed
 *   series itself is finished ([SManga.COMPLETED]) — a finished series the
 *   user spent time on is a stronger taste signal than an abandoned one.
 * - A candidate scores the sum over seeds of
 *   `seedWeight * sharedGenres / seedGenres`, so a seed that shares one
 *   of its ten genres counts less than a seed that shares its only genre.
 * - Seeds are never recommended back to the user, and a candidate with no
 *   shared genre scores zero and is dropped.
 * - Genre spellings are matched case-insensitively after trimming, but
 *   genres are NOT normalized across sources: "Action" from one source
 *   and "Aksi" from another do not match, and the scorer must not claim
 *   otherwise. The shared genres in a reason keep the candidate's own
 *   spelling.
 */
object DiscoverScorer {

    const val MAX_RECOMMENDATIONS = 10

    /** Fallback picks per source, so one source cannot flood the list. */
    const val MAX_PER_SOURCE = 3

    /** Extra weight for a seed whose series is finished. */
    const val COMPLETED_SEED_BOOST = 1.5

    fun score(
        candidates: List<Manga>,
        seeds: List<DiscoverSeed>,
        limit: Int = MAX_RECOMMENDATIONS,
    ): List<DiscoverRecommendation> {
        val totalDuration = seeds.sumOf { it.readDuration }
        if (totalDuration <= 0 || candidates.isEmpty()) return emptyList()

        val seedIds = seeds.map { it.manga.id }.toSet()
        val seedGenres = seeds.associate { seed ->
            seed to seed.manga.genre.orEmpty().map { it.normalizeGenre() }.filter { it.isNotEmpty() }.toSet()
        }

        return candidates
            .filter { it.id !in seedIds }
            .mapNotNull { candidate -> scoreCandidate(candidate, seeds, seedGenres, totalDuration) }
            .sortedWith(
                compareByDescending<DiscoverRecommendation> { it.score }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.manga.title },
            )
            .take(limit)
    }

    private fun scoreCandidate(
        candidate: Manga,
        seeds: List<DiscoverSeed>,
        seedGenres: Map<DiscoverSeed, Set<String>>,
        totalDuration: Long,
    ): DiscoverRecommendation? {
        val candidateGenres = candidate.genre.orEmpty()
        if (candidateGenres.isEmpty()) return null
        // Blank entries ("", "  ") normalise to "" and would otherwise
        // match each other across any seed and candidate, producing an
        // empty "Genre sama: " reason. Drop them before matching.
        val normalizedCandidateGenres = candidateGenres.map { it.normalizeGenre() }.filter { it.isNotEmpty() }.toSet()

        val contributions = seeds.mapNotNull { seed ->
            val seedGenreSet = seedGenres[seed].orEmpty()
            if (seedGenreSet.isEmpty()) return@mapNotNull null
            val shared = normalizedCandidateGenres.intersect(seedGenreSet)
            if (shared.isEmpty()) return@mapNotNull null
            val weight = seed.readDuration.toDouble() / totalDuration *
                if (seed.manga.status == SManga.COMPLETED.toLong()) COMPLETED_SEED_BOOST else 1.0
            Contribution(seed, shared, weight * shared.size / seedGenreSet.size)
        }
        val totalScore = contributions.sumOf { it.value }
        if (totalScore <= 0.0) return null

        // At most two reasons, best contribution first, so a row stays readable.
        val reasons = contributions
            .sortedByDescending { it.value }
            .take(2)
            .map { contribution ->
                DiscoverReason.GenreMatch(
                    seedTitle = contribution.seed.manga.title,
                    sharedGenres = candidateGenres.filter {
                        it.normalizeGenre() in contribution.sharedGenres
                    }.distinct(),
                )
            }
        return DiscoverRecommendation(candidate, totalScore, reasons)
    }

    /**
     * Fallback when there is no reading signal: the most recently updated
     * cached titles per source. This is a recency ranking over the local
     * cache, not popularity — no popularity data exists locally, and the
     * local-first variant must not fetch it.
     */
    fun fallback(
        candidates: List<Manga>,
        sourceNames: Map<Long, String>,
        limit: Int = MAX_RECOMMENDATIONS,
    ): List<DiscoverRecommendation> {
        val picks = candidates
            .groupBy { it.source }
            .values
            .flatMap { perSource ->
                perSource
                    .sortedWith(
                        compareByDescending<Manga> { it.lastUpdate }
                            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title },
                    )
                    .take(MAX_PER_SOURCE)
            }
        return picks
            .sortedWith(
                compareByDescending<Manga> { it.lastUpdate }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title },
            )
            .take(limit)
            .map { manga ->
                DiscoverRecommendation(
                    manga = manga,
                    score = 0.0,
                    reasons = listOf(
                        DiscoverReason.PopularFallback(
                            sourceName = sourceNames[manga.source] ?: manga.source.toString(),
                        ),
                    ),
                )
            }
    }

    private fun String.normalizeGenre(): String = trim().lowercase()

    private data class Contribution(
        val seed: DiscoverSeed,
        val sharedGenres: Set<String>,
        val value: Double,
    )
}
