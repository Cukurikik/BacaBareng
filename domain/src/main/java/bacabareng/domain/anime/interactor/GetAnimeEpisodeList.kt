package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.model.AnimeEpisodeList
import bacabareng.domain.anime.model.AnimeSeasonEpisodes
import bacabareng.domain.anime.model.episodeDisplayOrder
import bacabareng.domain.anime.repository.AnimeRepository
import dev.zacsweers.metro.Inject

/**
 * Lists the episodes of one series, grouped per season (F14). Seasons keep
 * the repository order (the implicit season sorts first, §4.2.2a);
 * episodes inside a season are sorted by [episodeDisplayOrder] and split
 * into regular episodes and specials — specials never count toward
 * progress (§4.5), so they are reported separately instead of mixed into
 * the list.
 */
@Inject
class GetAnimeEpisodeList(
    private val animeRepository: AnimeRepository,
) {

    suspend fun await(seriesId: Long): AnimeEpisodeList {
        val series = animeRepository.getSeriesById(seriesId)
        val seasons = animeRepository.getSeasons(seriesId).map { season ->
            val (regular, specials) = animeRepository.getEpisodesBySeason(season.id)
                .sortedWith(episodeDisplayOrder)
                .partition { it.countsTowardProgress }
            AnimeSeasonEpisodes(season, regular, specials)
        }
        return AnimeEpisodeList(series, seasons)
    }
}
