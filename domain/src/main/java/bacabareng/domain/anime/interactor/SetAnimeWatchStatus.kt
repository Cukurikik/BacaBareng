package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.WatchStatus
import dev.zacsweers.metro.Inject

/**
 * Sets the user status of a series (F14). The repository is the only place
 * that can refuse a status: requesting COMPLETED while the completion rule
 * (§4.5a) does not pass leaves the current status untouched. This returns
 * the effective status — callers must use the returned value and never
 * assume the requested status was applied.
 */
@Inject
class SetAnimeWatchStatus(
    private val animeRepository: AnimeRepository,
) {

    suspend fun await(seriesId: Long, status: WatchStatus): WatchStatus {
        return animeRepository.setUserStatus(seriesId, status)
    }
}
