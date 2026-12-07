package bacabareng.domain.anime.model

/**
 * One episode on the F13 local calendar: the episode with the title of
 * the series it belongs to, joined in by the query so the calendar
 * never needs a second lookup per episode. The air date lives on
 * [AnimeEpisode.airDate] (stored UTC, displayed in the device zone);
 * a null air date means the episode is undated — TBA, never a guessed
 * date.
 */
data class UpcomingAnimeEpisode(
    val episode: AnimeEpisode,
    val seriesTitle: String,
)
