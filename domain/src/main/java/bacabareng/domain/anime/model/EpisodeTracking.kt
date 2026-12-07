package bacabareng.domain.anime.model

import bacabareng.domain.media.CompletionRule

/**
 * The episodes of one series, grouped per season (F14). Regular episodes
 * and specials are kept apart because only regular episodes count toward
 * progress and completion (§4.5).
 */
data class AnimeSeasonEpisodes(
    val season: AnimeSeason,
    val regular: List<AnimeEpisode>,
    val specials: List<AnimeEpisode>,
)

data class AnimeEpisodeList(
    val series: AnimeSeries,
    val seasons: List<AnimeSeasonEpisodes>,
)

/**
 * Watch progress of one series (05 §4.5/§4.5a). [fractionWatched] is the
 * watched regular count over the remote total, or null when the provider
 * has not reported a total — a percent from an unknown total would be an
 * invented number, so callers show the counts instead. [isCompleted] is
 * [CompletionRule.isCompleted]: specials never count on either side.
 */
data class AnimeWatchProgress(
    val seriesId: Long,
    val watchedRegular: Int,
    val regularTotal: Int,
    val watchedSpecials: Int,
    val specialTotal: Int,
    val remoteTotal: Int?,
    val fractionWatched: Double?,
    val isCompleted: Boolean,
)

/**
 * Display order for episodes: by [AnimeEpisode.numberSort] ascending.
 * Episodes without a sort number go last — they have no reliable numeric
 * position — and ties break on [AnimeEpisode.numberText] then id, so the
 * order is deterministic and a null sort number never crashes the sort.
 * This deliberately differs from the `getBySeasonId` SQL order, which puts
 * NULL `number_sort` first.
 */
val episodeDisplayOrder: Comparator<AnimeEpisode> =
    compareBy<AnimeEpisode> { it.numberSort == null }
        .thenBy { it.numberSort }
        .thenBy { it.numberText }
        .thenBy { it.id }
