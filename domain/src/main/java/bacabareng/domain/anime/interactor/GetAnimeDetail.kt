package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.model.AnimeEpisodeList
import bacabareng.domain.anime.model.AnimeWatchProgress
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.repository.MediaRepository
import dev.zacsweers.metro.Inject

/**
 * One detail read (F11 local slice): the series with its seasons and
 * episodes, its watch progress, and the manga linked to it.
 *
 * [linkedManga] carries identities only ([MediaId]). The titles are
 * resolved by the caller (Fase B) through MangaRepository: resolving
 * them here would need `getMangaById`, which throws on a dangling link
 * — a manga deleted after linking would crash the whole detail read —
 * and no nullable manga read exists. A link whose target is gone is
 * the UI's problem to render (skip it), not a reason to fail the
 * detail.
 */
data class AnimeDetail(
    val episodes: AnimeEpisodeList,
    val progress: AnimeWatchProgress,
    val linkedManga: List<MediaId>,
)

/**
 * Reads the anime detail (F11, local-only slice) by composing the
 * pieces that already own each part, instead of re-implementing them:
 * [GetAnimeEpisodeList] owns the series with its seasons and episodes,
 * [GetAnimeWatchProgress] owns the progress — reused, never
 * recomputed — and [MediaRepository.getLinkedMedia] owns the links.
 * Composing the two episode readers means seasons and episodes are
 * read twice from the local database; that is the price of a single
 * source of truth for progress, and local reads are cheap.
 *
 * Links come only from verified `same_work` relations
 * ([MediaRepository.getLinkedMedia]) — the user explicitly linked the
 * manga through LinkMangaToSeries with confirmation. Title-only
 * matching is never a link (F18 invariant): candidates from
 * `findCandidatesByNormalizedTitle` are for display only and are
 * never consulted here.
 *
 * A missing series fails with NoSuchElementException from
 * `getSeriesById` (the B2 fix), propagated as-is. There is no
 * provider behind this detail: studio/genre/season metadata beyond
 * what is already stored locally, and any seasonal or search catalog,
 * need a provider and are NOT answered here.
 */
@Inject
class GetAnimeDetail(
    private val episodeList: GetAnimeEpisodeList,
    private val watchProgress: GetAnimeWatchProgress,
    private val mediaRepository: MediaRepository,
) {

    suspend fun await(seriesId: Long): AnimeDetail {
        val episodes = episodeList.await(seriesId)
        val progress = watchProgress.await(seriesId)
        val linkedManga = mediaRepository.getLinkedMedia(MediaId(MediaKind.ANIME, seriesId))
            .filter { it.kind == MediaKind.MANGA }
        return AnimeDetail(episodes, progress, linkedManga)
    }
}
