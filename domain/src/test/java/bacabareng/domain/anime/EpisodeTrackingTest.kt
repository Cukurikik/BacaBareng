package bacabareng.domain.anime

import bacabareng.domain.anime.interactor.GetAnimeEpisodeList
import bacabareng.domain.anime.interactor.GetAnimeWatchProgress
import bacabareng.domain.anime.interactor.MarkAnimeEpisodeRewatched
import bacabareng.domain.anime.interactor.MarkAnimeEpisodeWatched
import bacabareng.domain.anime.interactor.RewatchResult
import bacabareng.domain.anime.interactor.SetAnimeWatchStatus
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.CompletionRule
import bacabareng.domain.media.WatchStatus
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import kotlin.time.Instant

/**
 * Pins the F14 episode interactors (05 §4.5/§4.5a) against an in-memory
 * fake repository. The fake mirrors the repository contract — the
 * COMPLETED guard in [FakeAnimeRepository.setUserStatus] and the
 * rewatch-count-only write in [FakeAnimeRepository.markEpisodeRewatched]
 * are the same rules the real repository implements — but the repository
 * itself is proven by [bacabareng.data.anime.EpisodeRewatchTest] and
 * SeriesStatusTest against real SQLDelight, not here.
 */
class EpisodeTrackingTest {

    private val watchedAt = Instant.parse("2026-12-07T10:00:00Z")
    private val rewatchedAt = Instant.parse("2026-12-07T18:00:00Z")

    private class FakeAnimeRepository : AnimeRepository {
        val series = mutableMapOf<Long, AnimeSeries>()
        val seasons = mutableMapOf<Long, AnimeSeason>()
        val episodes = mutableMapOf<Long, AnimeEpisode>()

        override suspend fun getSeriesById(id: Long): AnimeSeries = series.getValue(id)

        override fun getSeriesByIdAsFlow(id: Long): Flow<AnimeSeries> = flowOf(series.getValue(id))

        override suspend fun getSeriesByProviderRemoteId(provider: String, remoteId: String): AnimeSeries? {
            return series.values.find { it.provider == provider && it.remoteId == remoteId }
        }

        override suspend fun insertSeries(
            provider: String,
            remoteId: String,
            remoteTitle: String,
            remoteSynopsis: String?,
            remoteStatus: Int,
            remoteFormat: Int,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteCover: String?,
            remoteBanner: String?,
            remoteEpisodeCount: Int?,
            remoteDurationMin: Int?,
            remoteStudios: List<String>?,
            remoteGenres: List<String>?,
            remoteMemo: JsonObject,
        ): Long = TODO("not used by F14 tests")

        override suspend fun getSeasons(seriesId: Long): List<AnimeSeason> {
            return seasons.values.filter { it.seriesId == seriesId }
                .sortedWith(compareBy<AnimeSeason> { it.seasonNumber == null }.thenBy { it.seasonNumber })
        }

        override suspend fun insertSeason(
            seriesId: Long,
            seasonNumber: Int?,
            kind: String,
            remoteTitle: String?,
            remoteEpisodeCount: Int?,
            remoteStartDate: Instant?,
            remoteEndDate: Instant?,
            remoteMemo: JsonObject,
        ): Long = TODO("not used by F14 tests")

        override suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode> {
            // Deliberately unsorted: the interactor owns the display order.
            return episodes.values.filter { it.seasonId == seasonId }
        }

        override suspend fun getUpcomingEpisodes(from: Instant, to: Instant): List<UpcomingAnimeEpisode> {
            return episodes.values
                .filter { it.airDate != null && it.airDate >= from && it.airDate < to }
                .sortedWith(compareBy({ it.airDate }, { it.id }))
                .map { UpcomingAnimeEpisode(it, series.getValue(it.seriesId).remoteTitle) }
        }

        override suspend fun getUndatedEpisodes(): List<UpcomingAnimeEpisode> {
            return episodes.values
                .filter { it.airDate == null }
                .sortedWith(
                    compareBy<AnimeEpisode> {
                        val s = series.getValue(it.seriesId)
                        s.normalizedTitle ?: s.remoteTitle
                    }.thenBy { it.id },
                )
                .map { UpcomingAnimeEpisode(it, series.getValue(it.seriesId).remoteTitle) }
        }

        override suspend fun getEpisodeById(id: Long): AnimeEpisode = episodes.getValue(id)

        override suspend fun insertEpisode(
            seriesId: Long,
            seasonId: Long,
            numberText: String,
            numberSort: Double?,
            absoluteNumber: Int?,
            episodeKind: String,
            remoteTitle: String?,
            remoteSynopsis: String?,
            airDate: Instant?,
            durationMin: Int?,
            remoteUrl: String?,
            remoteMemo: JsonObject,
            watched: Boolean,
            watchedAt: Instant?,
            rewatchCount: Int,
        ): Long = TODO("not used by F14 tests")

        override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) {
            val episode = episodes.getValue(episodeId)
            episodes[episodeId] = episode.copy(watched = watched, watchedAt = watchedAt)
        }

        override suspend fun markEpisodeRewatched(episodeId: Long, watchedAt: Instant?) {
            val episode = episodes.getValue(episodeId)
            episodes[episodeId] = episode.copy(rewatchCount = episode.rewatchCount + 1, watchedAt = watchedAt)
        }

        override suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus {
            val current = series.getValue(seriesId)
            if (status == WatchStatus.COMPLETED) {
                val watched = episodes.values.count {
                    it.seriesId == seriesId && it.countsTowardProgress && it.watched
                }.toLong()
                if (!CompletionRule.isCompleted(current.remoteEpisodeCount, watched)) {
                    return current.status
                }
            }
            series[seriesId] = current.copy(status = status)
            return status
        }

        override suspend fun setFavorite(seriesId: Long, favoriteAt: Instant?) {
            val current = series.getValue(seriesId)
            series[seriesId] = current.copy(favoriteAt = favoriteAt)
        }

        override suspend fun getLibrary(): List<AnimeSeries> {
            return series.values.filter { it.favoriteAt != null }
        }

        override suspend fun getWatchlist(): List<AnimeSeries> {
            return series.values.filter { it.status != WatchStatus.NONE }
        }

        override suspend fun getWithoutStatus(): List<AnimeSeries> {
            return series.values.filter { it.status == WatchStatus.NONE }
        }

        override suspend fun getTracks(seriesId: Long): List<AnimeTrack> = emptyList()

        override suspend fun upsertTrack(track: AnimeTrack) = TODO("not used by F14 tests")

        override suspend fun deleteSeries(seriesId: Long) {
            series.remove(seriesId)
        }
    }

    private fun series(id: Long, remoteEpisodeCount: Int?): AnimeSeries {
        return AnimeSeries(
            id = id,
            provider = "kitsu",
            remoteId = id.toString(),
            remoteTitle = "Series $id",
            normalizedTitle = null,
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteFormat = 1,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteCover = null,
            remoteBanner = null,
            remoteEpisodeCount = remoteEpisodeCount,
            remoteDurationMin = null,
            remoteStudios = null,
            remoteGenres = null,
            remoteMemo = JsonObject(emptyMap()),
            favoriteAt = null,
            notes = "",
            status = WatchStatus.NONE,
            score = null,
            startedAt = null,
            finishedAt = null,
            rewatchCount = 0,
            notifyAiring = false,
            lastUpdate = null,
            nextAiring = null,
            initialized = true,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    private fun season(id: Long, seriesId: Long): AnimeSeason {
        return AnimeSeason(
            id = id,
            seriesId = seriesId,
            seasonNumber = null,
            kind = "regular",
            remoteTitle = null,
            remoteEpisodeCount = null,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteMemo = JsonObject(emptyMap()),
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    private fun episode(
        id: Long,
        numberText: String,
        numberSort: Double?,
        episodeKind: String = "regular",
        watched: Boolean = false,
    ): AnimeEpisode {
        return AnimeEpisode(
            id = id,
            seriesId = 1,
            seasonId = 10,
            numberText = numberText,
            numberSort = numberSort,
            absoluteNumber = null,
            episodeKind = episodeKind,
            remoteTitle = null,
            remoteSynopsis = null,
            airDate = null,
            durationMin = null,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            watched = watched,
            watchedAt = if (watched) watchedAt else null,
            rewatchCount = 0,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    /** One series with its implicit season; episodes are added per test. */
    private fun setup(remoteEpisodeCount: Int?): FakeAnimeRepository {
        return FakeAnimeRepository().also {
            it.series[1] = series(1, remoteEpisodeCount)
            it.seasons[10] = season(10, 1)
        }
    }

    @Test
    fun `specials do not change progress percent`() = runTest {
        val repository = setup(remoteEpisodeCount = 2)
        repository.episodes[1] = episode(1, "1", 1.0, watched = true)
        repository.episodes[2] = episode(2, "2", 2.0)
        repository.episodes[3] = episode(3, "OVA", null, episodeKind = "special", watched = true)

        val progress = GetAnimeWatchProgress(repository).await(1)

        progress.watchedRegular shouldBe 1
        progress.regularTotal shouldBe 2
        progress.fractionWatched shouldBe 0.5
        progress.watchedSpecials shouldBe 1
        progress.specialTotal shouldBe 1
        progress.isCompleted shouldBe false
    }

    @Test
    fun `specials alone never complete a series`() = runTest {
        val repository = setup(remoteEpisodeCount = 1)
        repository.episodes[3] = episode(3, "OVA", null, episodeKind = "special", watched = true)

        val progress = GetAnimeWatchProgress(repository).await(1)

        progress.fractionWatched shouldBe 0.0
        progress.isCompleted shouldBe false
    }

    @Test
    fun `episodes 12 point 5 and 0 sort in numeric order with specials separate`() = runTest {
        val repository = setup(remoteEpisodeCount = 4)
        repository.episodes[2] = episode(2, "2", 2.0)
        repository.episodes[4] = episode(4, "12.5", 12.5)
        repository.episodes[0] = episode(0, "0", 0.0)
        repository.episodes[1] = episode(1, "1", 1.0)
        repository.episodes[9] = episode(9, "SP", 99.0, episodeKind = "special")

        val list = GetAnimeEpisodeList(repository).await(1)
        val seasonEpisodes = list.seasons.single()

        seasonEpisodes.regular.map { it.numberText } shouldBe listOf("0", "1", "2", "12.5")
        seasonEpisodes.specials.map { it.numberText } shouldBe listOf("SP")
    }

    @Test
    fun `rewatch is recorded on a watched episode`() = runTest {
        val repository = setup(remoteEpisodeCount = 1)
        repository.episodes[1] = episode(1, "1", 1.0, watched = true)
        val rewatch = MarkAnimeEpisodeRewatched(repository)

        val first = rewatch.await(1, rewatchedAt)
        val firstEpisode = (first as RewatchResult.Rewatched).episode
        firstEpisode.rewatchCount shouldBe 1
        firstEpisode.watched shouldBe true
        firstEpisode.watchedAt shouldBe rewatchedAt

        val second = rewatch.await(1, rewatchedAt)
        (second as RewatchResult.Rewatched).episode.rewatchCount shouldBe 2
    }

    @Test
    fun `rewatch of an unwatched episode writes nothing`() = runTest {
        val repository = setup(remoteEpisodeCount = 1)
        repository.episodes[1] = episode(1, "1", 1.0, watched = false)

        val result = MarkAnimeEpisodeRewatched(repository).await(1, rewatchedAt)

        result shouldBe RewatchResult.NotWatched
        repository.episodes.getValue(1).rewatchCount shouldBe 0
        repository.episodes.getValue(1).watchedAt shouldBe null
    }

    @Test
    fun `unwatching lowers progress`() = runTest {
        val repository = setup(remoteEpisodeCount = 2)
        repository.episodes[1] = episode(1, "1", 1.0, watched = true)
        repository.episodes[2] = episode(2, "2", 2.0, watched = true)
        val progress = GetAnimeWatchProgress(repository)
        val mark = MarkAnimeEpisodeWatched(repository)

        progress.await(1).fractionWatched shouldBe 1.0

        mark.await(1, false, watchedAt)
        val after = progress.await(1)
        after.watchedRegular shouldBe 1
        after.fractionWatched shouldBe 0.5
        repository.episodes.getValue(1).watchedAt shouldBe null
    }

    @Test
    fun `COMPLETED is refused while episodes remain unwatched`() = runTest {
        val repository = setup(remoteEpisodeCount = 2)
        repository.episodes[1] = episode(1, "1", 1.0, watched = true)
        repository.episodes[2] = episode(2, "2", 2.0)
        repository.setUserStatus(1, WatchStatus.WATCHING)

        val effective = SetAnimeWatchStatus(repository).await(1, WatchStatus.COMPLETED)

        effective shouldBe WatchStatus.WATCHING
        repository.series.getValue(1).status shouldBe WatchStatus.WATCHING
    }

    @Test
    fun `COMPLETED is accepted once every regular episode is watched`() = runTest {
        val repository = setup(remoteEpisodeCount = 2)
        repository.episodes[1] = episode(1, "1", 1.0, watched = true)
        repository.episodes[2] = episode(2, "2", 2.0, watched = true)

        val effective = SetAnimeWatchStatus(repository).await(1, WatchStatus.COMPLETED)

        effective shouldBe WatchStatus.COMPLETED
        repository.series.getValue(1).status shouldBe WatchStatus.COMPLETED
    }

    @Test
    fun `episodes without a sort number sort last without crashing`() = runTest {
        val repository = setup(remoteEpisodeCount = 3)
        repository.episodes[2] = episode(2, "B", null)
        repository.episodes[3] = episode(3, "A", null)
        repository.episodes[1] = episode(1, "1", 1.0)

        val list = GetAnimeEpisodeList(repository).await(1)

        list.seasons.single().regular.map { it.numberText } shouldBe listOf("1", "A", "B")
    }

    @Test
    fun `progress without a known total has no percent and never completes`() = runTest {
        val repository = setup(remoteEpisodeCount = null)
        repository.episodes[1] = episode(1, "1", 1.0, watched = true)
        repository.episodes[2] = episode(2, "2", 2.0, watched = true)
        repository.episodes[3] = episode(3, "3", 3.0, watched = true)

        val progress = GetAnimeWatchProgress(repository).await(1)

        progress.watchedRegular shouldBe 3
        progress.fractionWatched shouldBe null
        progress.isCompleted shouldBe false
    }
}
