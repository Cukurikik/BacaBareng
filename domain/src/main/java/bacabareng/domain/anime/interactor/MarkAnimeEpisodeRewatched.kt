package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import dev.zacsweers.metro.Inject
import kotlin.time.Clock
import kotlin.time.Instant

/** The outcome of a rewatch attempt. */
sealed interface RewatchResult {

    /** The episode after the rewatch was recorded. */
    data class Rewatched(val episode: AnimeEpisode) : RewatchResult

    /** The episode has never been watched, so nothing was recorded. */
    data object NotWatched : RewatchResult
}

/**
 * Records one more rewatch of an episode (F14, 05 §4.5). Only an episode
 * that is already watched can be rewatched: an unwatched episode returns
 * [RewatchResult.NotWatched] and nothing is written. A recorded rewatch
 * increments the episode's rewatch count and refreshes its last-watched
 * time; it never changes the watched flag, the progress, or the series
 * status.
 */
@Inject
class MarkAnimeEpisodeRewatched(
    private val animeRepository: AnimeRepository,
) {

    suspend fun await(episodeId: Long, now: Instant = Clock.System.now()): RewatchResult {
        val episode = animeRepository.getEpisodeById(episodeId)
        if (!episode.watched) return RewatchResult.NotWatched
        animeRepository.markEpisodeRewatched(episodeId, now)
        return RewatchResult.Rewatched(animeRepository.getEpisodeById(episodeId))
    }
}
