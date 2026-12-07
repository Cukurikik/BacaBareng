package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.repository.AnimeRepository
import dev.zacsweers.metro.Inject
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Marks one episode watched or unwatched (F14). The watch time is [now]
 * when marking watched and cleared when unmarking; the repository
 * re-evaluates the series status against §4.5a in the same transaction.
 */
@Inject
class MarkAnimeEpisodeWatched(
    private val animeRepository: AnimeRepository,
) {

    suspend fun await(episodeId: Long, watched: Boolean, now: Instant = Clock.System.now()) {
        animeRepository.markEpisodeWatched(episodeId, watched, if (watched) now else null)
    }
}
