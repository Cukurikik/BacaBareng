package bacabareng.domain.recommendation.interactor

import bacabareng.domain.extension.model.ContentWarning
import bacabareng.domain.history.repository.HistoryRepository
import bacabareng.domain.manga.repository.MangaRepository
import bacabareng.domain.recommendation.DiscoverScorer
import bacabareng.domain.recommendation.DiscoverSeed
import bacabareng.domain.recommendation.model.DiscoverResult
import bacabareng.domain.source.repository.SourceRepository
import bacabareng.domain.source.service.SourceContentWarnings
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first

/**
 * Smart Discovery, local-first variant (F01).
 *
 * Reads only what is already on the device — library titles, titles read
 * but not in the library, and `history.read_duration` — and scores them
 * with [DiscoverScorer]. It never calls a source listing
 * ([SourceRepository.getPopular]/`search`) and never writes to `manga` or
 * `favorite`: recommendations are derived data, recomputed on every call.
 *
 * Content warnings: the candidate pool is restricted to sources
 * [SourceRepository.getSources] currently lists whose warning, read
 * live from [SourceContentWarnings] on every call, is in
 * [enabledContentWarnings]. The list alone is not enough: bundled
 * sources are only re-filtered when the extension flow emits, so a
 * toggle change inside one session leaves a bundled NSFW source listed
 * until the next app start — the interactor re-checks the toggle here,
 * so a title from a source that is currently disallowed is never
 * recommended even then. A source id missing from the warnings map is
 * treated as disallowed. The caller passes the toggle value it just
 * read, the same way it passes [enabled].
 *
 * When history is empty, or no candidate shares a genre with anything
 * read, the result falls back to the most recently updated cached titles
 * per source instead of an empty screen. That fallback is a recency
 * ranking over the local cache, not popularity: ranking by true
 * popularity needs provider data, which the local-first variant does not
 * fetch. The provider-backed ranking is a separate, blocked piece of F01.
 */
@Inject
class GetDiscoverRecommendations(
    private val mangaRepository: MangaRepository,
    private val historyRepository: HistoryRepository,
    private val sourceRepository: SourceRepository,
    private val sourceContentWarnings: SourceContentWarnings,
) {

    suspend fun await(
        enabled: Boolean = true,
        limit: Int = DiscoverScorer.MAX_RECOMMENDATIONS,
        enabledContentWarnings: Set<ContentWarning> = ContentWarning.entries.toSet(),
    ): DiscoverResult {
        if (!enabled) return DiscoverResult.Disabled

        val sources = sourceRepository.getSources().first()
        val warnings = sourceContentWarnings.getContentWarnings()
        val allowedSourceIds = sources
            .filter { source -> warnings[source.id]?.let { it in enabledContentWarnings } ?: false }
            .map { it.id }
            .toSet()
        val sourceNames = sources.associate { it.id to it.name }

        val pool = (mangaRepository.getFavorites() + mangaRepository.getReadMangaNotInLibrary())
            .distinctBy { it.id }
            .filter { it.source in allowedSourceIds }
        if (pool.isEmpty()) return DiscoverResult.Empty

        val historyByManga = historyRepository.getHistoryByMangaIds(pool.map { it.id })
        val seeds = pool.mapNotNull { manga ->
            val duration = historyByManga[manga.id].orEmpty().sumOf { it.readDuration }
            if (duration > 0) DiscoverSeed(manga, duration) else null
        }

        val scored = if (seeds.isEmpty()) {
            emptyList()
        } else {
            DiscoverScorer.score(pool, seeds, limit)
        }
        if (scored.isNotEmpty()) return DiscoverResult.Populated(scored, fallback = false)

        // The fallback must not recommend a seed back to the user either:
        // a title the user already reads a lot of is not a discovery.
        val seedIds = seeds.map { it.manga.id }.toSet()
        val fallback = DiscoverScorer.fallback(pool.filter { it.id !in seedIds }, sourceNames, limit)
        if (fallback.isEmpty()) return DiscoverResult.Empty
        return DiscoverResult.Populated(fallback, fallback = true)
    }
}
