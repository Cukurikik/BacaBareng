package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.WatchStatus
import dev.zacsweers.metro.Inject

/**
 * One watchlist row (F15): the series with its local watch status, plus
 * the tracker links for that series, kept separate on purpose. The local
 * status and the tracker status are two different values — a tracker can
 * say WATCHING while the local status says PLAN_TO_WATCH — so the UI
 * shows both side by side and never merges them into one.
 */
data class AnimeWatchlistEntry(
    val series: AnimeSeries,
    val tracks: List<AnimeTrack>,
)

/** Watchlist sort orders. */
enum class AnimeWatchlistSort {
    TITLE,
    RECENTLY_UPDATED,
}

/**
 * Lists the anime watchlist (F15): every series with a local watch status
 * other than NONE. Filtering is by the local status only; tracker status
 * never filters or reorders anything. Status changes go through
 * [SetAnimeWatchStatus] — including its strict completion rule — never
 * through this interactor, and never touch the tracks.
 *
 * [awaitLinked] lists the other half of the screen: every local series
 * with no watch status yet. A series with no status cannot be reached
 * from the watchlist itself — the episode screen is only reachable from
 * a watchlist row — so without this list F15 criterion (1) could not be
 * executed for it: the user could never open it to give it a first
 * status. The linked list is therefore the entry point, not a second
 * watchlist, and a series leaves it the moment a status is set.
 */
@Inject
class GetAnimeWatchlist(
    private val animeRepository: AnimeRepository,
) {

    suspend fun await(
        status: WatchStatus? = null,
        sort: AnimeWatchlistSort = AnimeWatchlistSort.TITLE,
    ): List<AnimeWatchlistEntry> {
        val entries = animeRepository.getWatchlist().map { series ->
            AnimeWatchlistEntry(series, animeRepository.getTracks(series.id))
        }
        val filtered = if (status == null) {
            entries
        } else {
            entries.filter { it.series.status == status }
        }
        return sortEntries(filtered, sort)
    }

    suspend fun awaitLinked(
        sort: AnimeWatchlistSort = AnimeWatchlistSort.TITLE,
    ): List<AnimeWatchlistEntry> {
        val entries = animeRepository.getWithoutStatus().map { series ->
            AnimeWatchlistEntry(series, animeRepository.getTracks(series.id))
        }
        return sortEntries(entries, sort)
    }

    private fun sortEntries(
        entries: List<AnimeWatchlistEntry>,
        sort: AnimeWatchlistSort,
    ): List<AnimeWatchlistEntry> {
        return when (sort) {
            AnimeWatchlistSort.TITLE -> entries.sortedWith(
                compareBy { it.series.normalizedTitle ?: it.series.remoteTitle },
            )
            AnimeWatchlistSort.RECENTLY_UPDATED -> entries.sortedByDescending { it.series.updatedAt }
        }
    }
}
