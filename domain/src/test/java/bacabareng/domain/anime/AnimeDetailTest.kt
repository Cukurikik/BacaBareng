package bacabareng.domain.anime

import bacabareng.domain.anime.interactor.GetAnimeDetail
import bacabareng.domain.anime.interactor.GetAnimeEpisodeList
import bacabareng.domain.anime.interactor.GetAnimeWatchProgress
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.WatchStatus
import bacabareng.domain.media.repository.MediaRepository
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.time.Instant

/**
 * Pins the F11 local detail interactor against in-memory fakes. The
 * fakes mirror the repository contracts — progress counts regular
 * episodes only, and links are exactly the verified `same_work`
 * relations — but the repositories themselves are proven by
 * [bacabareng.data.anime.SeriesStatusTest],
 * [bacabareng.data.anime.AnimeWatchlistQueryTest], and
 * [bacabareng.data.media.MediaLinkedTest] against real SQLDelight,
 * not here.
 */
class AnimeDetailTest {

    private val now = Instant.parse("2026-12-07T10:00:00Z")

    private class FakeAnimeRepository : AnimeRepository {
        val series = mutableMapOf<Long, AnimeSeries>()
        val seasons = mutableMapOf<Long, AnimeSeason>()
        val episodes = mutableMapOf<Long, AnimeEpisode>()
        val tracks = mutableMapOf<Long, AnimeTrack>()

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
        ): Long = TODO("not used by F11 tests")

        override suspend fun getSeasons(seriesId: Long): List<AnimeSeason> {
            return seasons.values.filter { it.seriesId == seriesId }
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
        ): Long = TODO("not used by F11 tests")

        override suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode> {
            return episodes.values.filter { it.seasonId == seasonId }
        }

        override suspend fun getUpcomingEpisodes(from: Instant, to: Instant): List<UpcomingAnimeEpisode> =
            TODO("not used by F11 tests")

        override suspend fun getUndatedEpisodes(): List<UpcomingAnimeEpisode> = TODO("not used by F11 tests")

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
        ): Long = TODO("not used by F11 tests")

        override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) =
            TODO("not used by F11 tests")

        override suspend fun markEpisodeRewatched(episodeId: Long, watchedAt: Instant?) =
            TODO("not used by F11 tests")

        override suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus =
            TODO("not used by F11 tests")

        override suspend fun setFavorite(seriesId: Long, favoriteAt: Instant?) = TODO("not used by F11 tests")

        override suspend fun getLibrary(): List<AnimeSeries> = TODO("not used by F11 tests")

        override suspend fun getWatchlist(): List<AnimeSeries> = TODO("not used by F11 tests")

        override suspend fun getWithoutStatus(): List<AnimeSeries> = TODO("not used by F11 tests")

        override suspend fun getTracks(seriesId: Long): List<AnimeTrack> {
            return tracks.values.filter { it.seriesId == seriesId }
        }

        override suspend fun upsertTrack(track: AnimeTrack) = TODO("not used by F11 tests")

        override suspend fun deleteSeries(seriesId: Long) = TODO("not used by F11 tests")
    }

    private class FakeMediaRepository : MediaRepository {
        val linked = mutableMapOf<MediaId, List<MediaId>>()

        override suspend fun getExternalIds(id: MediaId): List<ExternalId> = TODO("not used by F11 tests")

        override suspend fun addExternalId(id: MediaId, externalId: ExternalId) =
            TODO("not used by F11 tests")

        override suspend fun getTitles(id: MediaId): List<Triple<String, String?, String>> =
            TODO("not used by F11 tests")

        override suspend fun addTitle(id: MediaId, title: String, titleKind: String) =
            TODO("not used by F11 tests")

        override suspend fun linkSameWork(first: MediaId, second: MediaId): Long =
            TODO("not used by F11 tests")

        override suspend fun unlinkSameWork(relationId: Long) = TODO("not used by F11 tests")

        override suspend fun findCandidatesByNormalizedTitle(normalizedTitle: String): List<MediaId> =
            TODO("not used by F11 tests")

        override suspend fun getLinkedMedia(id: MediaId): List<MediaId> = linked[id].orEmpty()

        override suspend fun isSameWork(first: MediaId, second: MediaId): Boolean =
            TODO("not used by F11 tests")
    }

    private fun series(
        id: Long,
        remoteTitle: String,
        remoteEpisodeCount: Int? = null,
    ): AnimeSeries {
        return AnimeSeries(
            id = id,
            provider = "anoboy",
            remoteId = "https://example.test/$id",
            remoteTitle = remoteTitle,
            normalizedTitle = null,
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteFormat = 0,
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
        seriesId: Long,
        seasonId: Long,
        episodeKind: String = "regular",
        watched: Boolean = false,
    ): AnimeEpisode {
        return AnimeEpisode(
            id = id,
            seriesId = seriesId,
            seasonId = seasonId,
            numberText = id.toString(),
            numberSort = id.toDouble(),
            absoluteNumber = id.toInt(),
            episodeKind = episodeKind,
            remoteTitle = null,
            remoteSynopsis = null,
            airDate = null,
            durationMin = null,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            watched = watched,
            watchedAt = if (watched) now else null,
            rewatchCount = 0,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    private fun detail(
        anime: FakeAnimeRepository,
        media: FakeMediaRepository,
    ): GetAnimeDetail {
        return GetAnimeDetail(
            episodeList = GetAnimeEpisodeList(anime),
            watchProgress = GetAnimeWatchProgress(anime),
            mediaRepository = media,
        )
    }

    @Test
    fun `detail combines series seasons episodes progress and linked manga`() = runTest {
        val anime = FakeAnimeRepository()
        val media = FakeMediaRepository()
        anime.series[1] = series(1, "Detail Series", remoteEpisodeCount = 4)
        anime.seasons[10] = season(10, 1)
        anime.episodes[1] = episode(1, 1, 10, watched = true)
        anime.episodes[2] = episode(2, 1, 10, watched = false)
        anime.episodes[3] = episode(3, 1, 10, episodeKind = "special", watched = true)
        media.linked[MediaId(MediaKind.ANIME, 1)] = listOf(MediaId(MediaKind.MANGA, 101))

        val result = detail(anime, media).await(1)

        result.episodes.series.id shouldBe 1
        result.episodes.seasons.single().season.id shouldBe 10
        result.episodes.seasons.single().regular.map { it.id } shouldContainExactly listOf(1, 2)
        result.episodes.seasons.single().specials.map { it.id } shouldContainExactly listOf(3)
        result.progress.watchedRegular shouldBe 1
        result.progress.regularTotal shouldBe 2
        result.progress.watchedSpecials shouldBe 1
        result.progress.specialTotal shouldBe 1
        result.progress.fractionWatched shouldBe 0.25
        result.progress.isCompleted shouldBe false
        result.linkedManga shouldContainExactly listOf(MediaId(MediaKind.MANGA, 101))
    }

    @Test
    fun `detail without links returns an empty linked list`() = runTest {
        val anime = FakeAnimeRepository()
        val media = FakeMediaRepository()
        anime.series[1] = series(1, "Unlinked Series")
        anime.seasons[10] = season(10, 1)

        val result = detail(anime, media).await(1)

        result.linkedManga.shouldBeEmpty()
        result.progress.regularTotal shouldBe 0
    }

    @Test
    fun `only manga links are listed, other kinds are filtered out`() = runTest {
        val anime = FakeAnimeRepository()
        val media = FakeMediaRepository()
        anime.series[1] = series(1, "Filtered Series")
        anime.seasons[10] = season(10, 1)
        media.linked[MediaId(MediaKind.ANIME, 1)] = listOf(
            MediaId(MediaKind.MANGA, 101),
            MediaId(MediaKind.DRAMA, 201),
            MediaId(MediaKind.MANGA, 102),
        )

        val result = detail(anime, media).await(1)

        result.linkedManga shouldContainExactly
            listOf(MediaId(MediaKind.MANGA, 101), MediaId(MediaKind.MANGA, 102))
    }

    @Test
    fun `a missing series fails with NoSuchElementException`() = runTest {
        val anime = FakeAnimeRepository()
        val media = FakeMediaRepository()

        assertThrows<NoSuchElementException> {
            detail(anime, media).await(999)
        }
    }
}
