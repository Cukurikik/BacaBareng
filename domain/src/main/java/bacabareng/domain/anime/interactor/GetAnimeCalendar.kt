package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import dev.zacsweers.metro.Inject
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/** One day on the F13 local calendar, with its episodes in air order. */
data class AnimeCalendarDay(
    val date: LocalDate,
    val episodes: List<UpcomingAnimeEpisode>,
)

/**
 * The F13 local calendar for one date range: one [AnimeCalendarDay]
 * per date that has an airing, plus the TBA bucket.
 *
 * [undated] holds every episode with no air date. It is shown as "TBA"
 * — the air date is unknown, not a guessed date, and never rendered
 * as 1970. Days with no airings are omitted: a day with nothing on it
 * carries no information, and the UI renders the requested range
 * headers itself when it needs them.
 */
data class AnimeCalendar(
    val days: List<AnimeCalendarDay>,
    val undated: List<UpcomingAnimeEpisode>,
)

/**
 * Groups the local episodes by air date (F13, local-only slice).
 * Air dates are stored UTC and grouped in [zone] — the device zone by
 * default — so an episode airing 01:30 JST lands on the previous day
 * in WIB, not on the JST date. The requested range is inclusive in
 * dates ([from]..[to]); under the hood the repository range is
 * half-open, with `to` as the start of the day after [to], so an
 * episode airing exactly at midnight never lands in two windows.
 *
 * This is local data only: there is no provider behind it, no network
 * fetch, and no seasonal cache. A seasonal list from a provider
 * (AniList/Jikan) and its offline cache are NOT covered here — the
 * calendar only shows episodes already in the local database.
 */
@Inject
class GetAnimeCalendar(
    private val animeRepository: AnimeRepository,
) {

    suspend fun await(
        from: LocalDate,
        to: LocalDate,
        zone: TimeZone = TimeZone.currentSystemDefault(),
    ): AnimeCalendar {
        require(from <= to) { "Calendar range must not be empty: from $from is after to $to" }
        val fromInstant = from.atStartOfDayIn(zone)
        val toInstant = to.plus(1, DateTimeUnit.DAY).atStartOfDayIn(zone)
        val dated = animeRepository.getUpcomingEpisodes(fromInstant, toInstant)
        // The query only returns rows with air_date in [from, to), so
        // airDate is non-null here; a null would mean the repository
        // broke its own contract, and failing loudly beats silently
        // dropping an episode from the calendar.
        val days = dated.groupBy { it.episode.airDate!!.toLocalDateTime(zone).date }
            .toSortedMap()
            .map { (date, episodes) -> AnimeCalendarDay(date, episodes) }
        return AnimeCalendar(days, animeRepository.getUndatedEpisodes())
    }
}
