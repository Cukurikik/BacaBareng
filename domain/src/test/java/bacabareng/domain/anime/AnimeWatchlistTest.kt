package bacabareng.domain.anime

import bacabareng.domain.anime.interactor.AnimeWatchlistSort
import bacabareng.domain.anime.interactor.GetAnimeWatchlist
import bacabareng.domain.anime.interactor.SetAnimeWatchStatus
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.CompletionRule
import bacabareng.domain.media.WatchStatus
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import kotlin.time.Instant

/**
 * Pins the F15 watchlist interactor (05 §4.5) against an in-memory fake
 * repository. The fake mirrors the repository contract — the watchlist
 * is exactly the series whose status is not NONE, and the COMPLETED
 * guard in [FakeAnimeRepository.setUserStatus] is the same rule the real
 * repository implements — but the repository itself is proven by
 * [bacabareng.data.anime.AnimeWatchlistQueryTest] against real
 * SQLDelight, not here.
 */
class AnimeWatchlistTest {

    private val now = Instant.parse("2026-12-07T10:00:00Z")

    private class FakeAnimeRepository : AnimeRepository {
        val series = mutableMapOf<Long, AnimeSeries>()
        val seasons = mutableMapOf<Long, AnimeSeason>()
        val episodes = mutableMapOf<Long, AnimeEpisode>()
        val tracks = mutableMapOf<Long, AnimeTrack>()
        val upsertedTracks = mutableListOf<AnimeTrack>()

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
        ): Long = TODO("not used by F15 tests")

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
        ): Long = TODO("not used by F15 tests")

        override suspend fun getEpisodesBySeason(seasonId: Long): List<AnimeEpisode> {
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
        ): Long = TODO("not used by F15 tests")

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

        override suspend fun getTracks(seriesId: Long): List<AnimeTrack> {
            return tracks.values.filter { it.seriesId == seriesId }
        }

        override suspend fun upsertTrack(track: AnimeTrack) {
            upsertedTracks += track
            tracks[track.id] = track
        }

        override suspend fun deleteSeries(seriesId: Long) {
            series.remove(seriesId)
        }
    }

    private fun series(
        id: Long,
        remoteTitle: String,
        normalizedTitle: String? = null,
        status: WatchStatus = WatchStatus.NONE,
        remoteEpisodeCount: Int? = null,
        favoriteAt: Instant? = null,
        updatedAt: Instant? = null,
    ): AnimeSeries {
        return AnimeSeries(
            id = id,
            provider = "kitsu",
            remoteId = id.toString(),
            remoteTitle = remoteTitle,
            normalizedTitle = normalizedTitle,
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
            favoriteAt = favoriteAt,
            notes = "",
            status = status,
            score = null,
            startedAt = null,
            finishedAt = null,
            rewatchCount = 0,
            notifyAiring = false,
            lastUpdate = null,
            nextAiring = null,
            initialized = true,
            updatedAt = updatedAt,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    private fun track(id: Long, seriesId: Long, title: String, status: Int): AnimeTrack {
        return AnimeTrack(
            id = id,
            seriesId = seriesId,
            trackerId = 1,
            remoteId = 7,
            remoteUrl = "https://example.test/7",
            libraryId = null,
            title = title,
            status = status,
            score = 0.0,
            lastEpisodeText = null,
            episodesWatched = 0,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    private fun episode(id: Long, watched: Boolean): AnimeEpisode {
        return AnimeEpisode(
            id = id,
            seriesId = 1,
            seasonId = 10,
            numberText = id.toString(),
            numberSort = id.toDouble(),
            absoluteNumber = id.toInt(),
            episodeKind = "regular",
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

    @Test
    fun `watchlist holds every non-NONE status and nothing else`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Watching One", status = WatchStatus.WATCHING)
        repository.series[2] = series(2, "Planned One", status = WatchStatus.PLAN_TO_WATCH)
        repository.series[3] = series(3, "Held One", status = WatchStatus.ON_HOLD)
        repository.series[4] = series(4, "Done One", status = WatchStatus.COMPLETED)
        repository.series[5] = series(5, "Dropped One", status = WatchStatus.DROPPED)
        repository.series[6] = series(6, "No Status", status = WatchStatus.NONE)

        val entries = GetAnimeWatchlist(repository).await()

        entries.map { it.series.id } shouldContainExactly listOf(4, 5, 3, 2, 1)
    }

    @Test
    fun `a favorite without a watch status is not on the watchlist`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Favorite Only", favoriteAt = now)

        val entries = GetAnimeWatchlist(repository).await()
        val library = repository.getLibrary()

        entries.shouldBeEmpty()
        library.map { it.id } shouldContainExactly listOf(1)
    }

    @Test
    fun `filter returns only the requested status`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Watching One", status = WatchStatus.WATCHING)
        repository.series[2] = series(2, "Watching Two", status = WatchStatus.WATCHING)
        repository.series[3] = series(3, "Planned One", status = WatchStatus.PLAN_TO_WATCH)
        val watchlist = GetAnimeWatchlist(repository)

        watchlist.await(status = WatchStatus.WATCHING).map { it.series.id } shouldContainExactly listOf(1, 2)
        watchlist.await(status = WatchStatus.PLAN_TO_WATCH).map { it.series.id } shouldContainExactly listOf(3)
        watchlist.await(status = WatchStatus.COMPLETED).shouldBeEmpty()
    }

    @Test
    fun `title sort uses the normalized title when one exists`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Zulu Remote", normalizedTitle = "alpha", status = WatchStatus.WATCHING)
        repository.series[2] = series(2, "bravo", status = WatchStatus.WATCHING)
        repository.series[3] = series(3, "Charlie Remote", normalizedTitle = "charlie", status = WatchStatus.WATCHING)

        val entries = GetAnimeWatchlist(repository).await(sort = AnimeWatchlistSort.TITLE)

        entries.map { it.series.id } shouldContainExactly listOf(1, 2, 3)
    }

    @Test
    fun `recently updated sort is newest first with unknown dates last`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(
            1,
            "Old",
            status = WatchStatus.WATCHING,
            updatedAt = Instant.parse("2026-12-01T10:00:00Z"),
        )
        repository.series[2] = series(
            2,
            "New",
            status = WatchStatus.WATCHING,
            updatedAt = Instant.parse("2026-12-07T10:00:00Z"),
        )
        repository.series[3] = series(3, "Dateless", status = WatchStatus.WATCHING, updatedAt = null)

        val entries = GetAnimeWatchlist(repository).await(sort = AnimeWatchlistSort.RECENTLY_UPDATED)

        entries.map { it.series.id } shouldContainExactly listOf(2, 1, 3)
    }

    @Test
    fun `tracks ride along without being merged into the local status`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Tracked", status = WatchStatus.PLAN_TO_WATCH)
        repository.tracks[9] = track(9, 1, "MyAnimeList", status = 1)

        val entry = GetAnimeWatchlist(repository).await().single()

        entry.series.status shouldBe WatchStatus.PLAN_TO_WATCH
        entry.tracks.map { it.title } shouldContainExactly listOf("MyAnimeList")
        entry.tracks.single().status shouldBe 1
    }

    @Test
    fun `changing the local status never writes to a tracker`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Tracked", status = WatchStatus.PLAN_TO_WATCH, remoteEpisodeCount = 1)
        repository.tracks[9] = track(9, 1, "MyAnimeList", status = 1)
        repository.episodes[1] = episode(1, watched = true)

        val effective = SetAnimeWatchStatus(repository).await(1, WatchStatus.COMPLETED)

        effective shouldBe WatchStatus.COMPLETED
        repository.upsertedTracks.shouldBeEmpty()
        repository.tracks.getValue(9).status shouldBe 1
    }

    @Test
    fun `COMPLETED is refused on the watchlist while episodes remain unwatched`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(
            1,
            "Half Done",
            status = WatchStatus.WATCHING,
            remoteEpisodeCount = 2,
        )
        repository.episodes[1] = episode(1, watched = true)
        repository.episodes[2] = episode(2, watched = false)

        val effective = SetAnimeWatchStatus(repository).await(1, WatchStatus.COMPLETED)

        effective shouldBe WatchStatus.WATCHING
        GetAnimeWatchlist(repository).await(status = WatchStatus.COMPLETED).shouldBeEmpty()
        GetAnimeWatchlist(repository).await(status = WatchStatus.WATCHING)
            .map { it.series.id } shouldContainExactly listOf(1)
    }

    @Test
    fun `COMPLETED set through setUserStatus appears under the COMPLETED filter`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Done One", remoteEpisodeCount = 1)
        repository.episodes[1] = episode(1, watched = true)
        val watchlist = GetAnimeWatchlist(repository)

        val effective = SetAnimeWatchStatus(repository).await(1, WatchStatus.COMPLETED)

        effective shouldBe WatchStatus.COMPLETED
        watchlist.await(status = WatchStatus.COMPLETED).map { it.series.id } shouldContainExactly listOf(1)
        watchlist.await().map { it.series.id } shouldContainExactly listOf(1)
    }

    @Test
    fun `setting a status through setUserStatus moves a series onto the watchlist and NONE moves it off`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Fresh One")
        val watchlist = GetAnimeWatchlist(repository)

        watchlist.await().shouldBeEmpty()

        SetAnimeWatchStatus(repository).await(1, WatchStatus.WATCHING) shouldBe WatchStatus.WATCHING
        watchlist.await().map { it.series.id } shouldContainExactly listOf(1)

        SetAnimeWatchStatus(repository).await(1, WatchStatus.NONE) shouldBe WatchStatus.NONE
        watchlist.await().shouldBeEmpty()
    }

    @Test
    fun `awaitLinked lists only the series without a status, in title order`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Zulu Remote", normalizedTitle = "zulu")
        repository.series[2] = series(2, "Alpha", status = WatchStatus.WATCHING)
        repository.series[3] = series(3, "bravo")
        repository.tracks[9] = track(9, 3, "MyAnimeList", status = 1)

        val linked = GetAnimeWatchlist(repository).awaitLinked()

        linked.map { it.series.id } shouldContainExactly listOf(3, 1)
        linked.single { it.series.id == 3L }.tracks.map { it.title } shouldContainExactly listOf("MyAnimeList")
    }

    @Test
    fun `giving a linked series a status moves it from the linked list to the watchlist`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Fresh One")
        val watchlist = GetAnimeWatchlist(repository)

        watchlist.awaitLinked().map { it.series.id } shouldContainExactly listOf(1)
        watchlist.await().shouldBeEmpty()

        SetAnimeWatchStatus(repository).await(1, WatchStatus.PLAN_TO_WATCH)

        watchlist.awaitLinked().shouldBeEmpty()
        watchlist.await().map { it.series.id } shouldContainExactly listOf(1)
    }
}
