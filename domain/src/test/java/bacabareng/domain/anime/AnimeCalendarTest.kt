package bacabareng.domain.anime

import bacabareng.domain.anime.interactor.GetAnimeCalendar
import bacabareng.domain.anime.model.AnimeEpisode
import bacabareng.domain.anime.model.AnimeSeason
import bacabareng.domain.anime.model.AnimeSeries
import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.anime.model.UpcomingAnimeEpisode
import bacabareng.domain.anime.repository.AnimeRepository
import bacabareng.domain.media.WatchStatus
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.time.Instant

/**
 * Pins the F13 local calendar interactor (02 F13 criteria (2)/(3))
 * against an in-memory fake repository. The fake mirrors the
 * repository contract — the half-open [from, to) window and the
 * undated bucket are the same rules the real repository implements —
 * but the repository itself is proven by
 * [bacabareng.data.anime.AnimeCalendarQueryTest] against real
 * SQLDelight, not here.
 */
class AnimeCalendarTest {

    private val jakarta = TimeZone.of("Asia/Jakarta")
    private val tokyo = TimeZone.of("Asia/Tokyo")
    private val utc = TimeZone.of("UTC")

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
        ): Long = TODO("not used by F13 tests")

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
        ): Long = TODO("not used by F13 tests")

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
        ): Long = TODO("not used by F13 tests")

        override suspend fun markEpisodeWatched(episodeId: Long, watched: Boolean, watchedAt: Instant?) =
            TODO("not used by F13 tests")

        override suspend fun markEpisodeRewatched(episodeId: Long, watchedAt: Instant?) =
            TODO("not used by F13 tests")

        override suspend fun setUserStatus(seriesId: Long, status: WatchStatus): WatchStatus =
            TODO("not used by F13 tests")

        override suspend fun setFavorite(seriesId: Long, favoriteAt: Instant?) = TODO("not used by F13 tests")

        override suspend fun getLibrary(): List<AnimeSeries> = TODO("not used by F13 tests")

        override suspend fun getWatchlist(): List<AnimeSeries> = TODO("not used by F13 tests")

        override suspend fun getWithoutStatus(): List<AnimeSeries> = TODO("not used by F13 tests")

        override suspend fun getTracks(seriesId: Long): List<AnimeTrack> {
            return tracks.values.filter { it.seriesId == seriesId }
        }

        override suspend fun upsertTrack(track: AnimeTrack) = TODO("not used by F13 tests")

        override suspend fun deleteSeries(seriesId: Long) = TODO("not used by F13 tests")
    }

    private fun series(id: Long, remoteTitle: String): AnimeSeries {
        return AnimeSeries(
            id = id,
            provider = "kitsu",
            remoteId = id.toString(),
            remoteTitle = remoteTitle,
            normalizedTitle = null,
            remoteSynopsis = null,
            remoteStatus = 2,
            remoteFormat = 1,
            remoteStartDate = null,
            remoteEndDate = null,
            remoteCover = null,
            remoteBanner = null,
            remoteEpisodeCount = null,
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

    private fun episode(
        id: Long,
        seriesId: Long,
        seasonId: Long = 10,
        airDate: Instant?,
    ): AnimeEpisode {
        return AnimeEpisode(
            id = id,
            seriesId = seriesId,
            seasonId = seasonId,
            numberText = id.toString(),
            numberSort = id.toDouble(),
            absoluteNumber = id.toInt(),
            episodeKind = "regular",
            remoteTitle = null,
            remoteSynopsis = null,
            airDate = airDate,
            durationMin = null,
            remoteUrl = null,
            remoteMemo = JsonObject(emptyMap()),
            watched = false,
            watchedAt = null,
            rewatchCount = 0,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )
    }

    @Test
    fun `episodes group per local date in the requested zone`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Dated Series")
        repository.episodes[1] = episode(1, 1, airDate = Instant.parse("2026-12-08T14:30:00Z"))
        repository.episodes[2] = episode(2, 1, airDate = Instant.parse("2026-12-08T16:30:00Z"))
        repository.episodes[3] = episode(3, 1, airDate = Instant.parse("2026-12-09T02:00:00Z"))

        val calendar = GetAnimeCalendar(repository).await(
            from = LocalDate(2026, 12, 8),
            to = LocalDate(2026, 12, 9),
            zone = jakarta,
        )

        calendar.days.map { it.date } shouldContainExactly
            listOf(LocalDate(2026, 12, 8), LocalDate(2026, 12, 9))
        calendar.days[0].episodes.map { it.episode.id } shouldContainExactly listOf(1, 2)
        calendar.days[1].episodes.map { it.episode.id } shouldContainExactly listOf(3)
        calendar.days[0].episodes.map { it.seriesTitle }.toSet() shouldContainExactly setOf("Dated Series")
    }

    @Test
    fun `an airing at 01-30 JST lands on the previous day in WIB`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Late Night Series")
        // 01:30 JST on Dec 8 = 16:30 UTC on Dec 7 = 23:30 WIB on Dec 7.
        repository.episodes[1] = episode(1, 1, airDate = Instant.parse("2026-12-07T16:30:00Z"))

        val inWib = GetAnimeCalendar(repository).await(
            from = LocalDate(2026, 12, 7),
            to = LocalDate(2026, 12, 8),
            zone = jakarta,
        )
        val inJst = GetAnimeCalendar(repository).await(
            from = LocalDate(2026, 12, 7),
            to = LocalDate(2026, 12, 8),
            zone = tokyo,
        )

        inWib.days.map { it.date } shouldContainExactly listOf(LocalDate(2026, 12, 7))
        inJst.days.map { it.date } shouldContainExactly listOf(LocalDate(2026, 12, 8))
    }

    @Test
    fun `undated episodes land in the TBA bucket and never on a day`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Mixed Series")
        repository.episodes[1] = episode(1, 1, airDate = Instant.parse("2026-12-08T14:30:00Z"))
        repository.episodes[2] = episode(2, 1, airDate = null)

        val calendar = GetAnimeCalendar(repository).await(
            from = LocalDate(2026, 12, 8),
            to = LocalDate(2026, 12, 8),
            zone = utc,
        )

        calendar.days.map { it.date } shouldContainExactly listOf(LocalDate(2026, 12, 8))
        calendar.days.single().episodes.map { it.episode.id } shouldContainExactly listOf(1)
        calendar.undated.map { it.episode.id } shouldContainExactly listOf(2)
        calendar.undated.single().episode.airDate shouldBe null
    }

    @Test
    fun `the end date is inclusive and the day after is excluded`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Boundary Series")
        repository.episodes[1] = episode(1, 1, airDate = Instant.parse("2026-12-09T23:59:00Z"))
        repository.episodes[2] = episode(2, 1, airDate = Instant.parse("2026-12-10T00:00:00Z"))

        val calendar = GetAnimeCalendar(repository).await(
            from = LocalDate(2026, 12, 8),
            to = LocalDate(2026, 12, 9),
            zone = utc,
        )

        calendar.days.map { it.date } shouldContainExactly listOf(LocalDate(2026, 12, 9))
        calendar.days.single().episodes.map { it.episode.id } shouldContainExactly listOf(1)
    }

    @Test
    fun `an empty window returns no days but still lists undated episodes`() = runTest {
        val repository = FakeAnimeRepository()
        repository.series[1] = series(1, "Empty Window")
        repository.episodes[1] = episode(1, 1, airDate = Instant.parse("2026-12-08T14:30:00Z"))
        repository.episodes[2] = episode(2, 1, airDate = null)

        val calendar = GetAnimeCalendar(repository).await(
            from = LocalDate(2026, 12, 9),
            to = LocalDate(2026, 12, 10),
            zone = utc,
        )

        calendar.days.shouldBeEmpty()
        calendar.undated.map { it.episode.id } shouldContainExactly listOf(2)
    }

    @Test
    fun `an inverted range is rejected`() = runTest {
        val repository = FakeAnimeRepository()

        assertThrows<IllegalArgumentException> {
            GetAnimeCalendar(repository).await(
                from = LocalDate(2026, 12, 9),
                to = LocalDate(2026, 12, 8),
                zone = utc,
            )
        }
    }
}
