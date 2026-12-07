package bacabareng.domain.anime.interactor

import bacabareng.domain.anime.model.AnimeWatchProgress
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.CompletionRule
import dev.zacsweers.metro.Inject

/**
 * Summarizes the watch progress of one series (F14, 05 §4.5/§4.5a). Only
 * regular episodes are counted: a watched special is reported in
 * [AnimeWatchProgress.watchedSpecials] and never moves the fraction or
 * the completion verdict.
 */
@Inject
class GetAnimeWatchProgress(
    private val animeRepository: AnimeRepository,
) {

    suspend fun await(seriesId: Long): AnimeWatchProgress {
        val series = animeRepository.getSeriesById(seriesId)
        var watchedRegular = 0
        var regularTotal = 0
        var watchedSpecials = 0
        var specialTotal = 0
        for (season in animeRepository.getSeasons(seriesId)) {
            for (episode in animeRepository.getEpisodesBySeason(season.id)) {
                if (episode.countsTowardProgress) {
                    regularTotal++
                    if (episode.watched) watchedRegular++
                } else {
                    specialTotal++
                    if (episode.watched) watchedSpecials++
                }
            }
        }
        val remoteTotal = series.remoteEpisodeCount
        return AnimeWatchProgress(
            seriesId = seriesId,
            watchedRegular = watchedRegular,
            regularTotal = regularTotal,
            watchedSpecials = watchedSpecials,
            specialTotal = specialTotal,
            remoteTotal = remoteTotal,
            fractionWatched = if (remoteTotal != null && remoteTotal > 0) {
                watchedRegular.toDouble() / remoteTotal.toDouble()
            } else {
                null
            },
            isCompleted = CompletionRule.isCompleted(remoteTotal, watchedRegular.toLong()),
        )
    }
}
