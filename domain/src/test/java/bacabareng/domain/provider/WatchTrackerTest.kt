package bacabareng.domain.provider

import bacabareng.domain.anime.model.AnimeTrack
import bacabareng.domain.drama.model.DramaTrack
import bacabareng.domain.media.CompletionRule
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.WatchStatus
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test

/**
 * Pins the [WatchTracker] port contract (03 §6.3, 05 §4.5/§4.5a) with a fictitious
 * in-test tracker — never a real provider, never the network. The fake's mapping
 * (11/22/33/44/55) and tracker id (99) belong to no real tracker; they exist only
 * so the round-trip, idempotency and no-auto-complete rules have something to run
 * against. Real adapters (Batch 4) must satisfy the same contract with their own
 * native values.
 */
class WatchTrackerTest {

    /** Fictitious tracker: anime-only, remote statuses 11/22/33/44/55. */
    private class FakeTracker : WatchTracker {

        override val trackerId: Long = 99
        override val providerId: String = "fiksi"

        var remoteCalls: Int = 0
        var remoteAnimeProgress: Int = 0
        var remoteDramaProgress: Int = 0

        override fun supportsType(type: MediaKind): Boolean = type == MediaKind.ANIME

        override fun getWatchStatusList(): List<WatchStatus> =
            listOf(
                WatchStatus.WATCHING,
                WatchStatus.COMPLETED,
                WatchStatus.ON_HOLD,
                WatchStatus.DROPPED,
                WatchStatus.PLAN_TO_WATCH,
            )

        override fun mapToRemoteStatus(status: WatchStatus): Long =
            when (status) {
                WatchStatus.WATCHING -> 11
                WatchStatus.COMPLETED -> 22
                WatchStatus.ON_HOLD -> 33
                WatchStatus.DROPPED -> 44
                WatchStatus.PLAN_TO_WATCH -> 55
                WatchStatus.NONE -> throw IllegalArgumentException("NONE has no remote status")
            }

        override fun mapFromRemoteStatus(remoteStatus: Long): WatchStatus? =
            when (remoteStatus) {
                11L -> WatchStatus.WATCHING
                22L -> WatchStatus.COMPLETED
                33L -> WatchStatus.ON_HOLD
                44L -> WatchStatus.DROPPED
                55L -> WatchStatus.PLAN_TO_WATCH
                else -> null
            }

        override suspend fun updateProgress(track: AnimeTrack, episodesWatched: Int): AnimeTrack {
            if (episodesWatched == track.episodesWatched) return track
            remoteCalls++
            remoteAnimeProgress = episodesWatched
            return track.copy(
                episodesWatched = episodesWatched,
                lastEpisodeText = episodesWatched.toString(),
            )
        }

        override suspend fun updateProgress(track: DramaTrack, episodesWatched: Int): DramaTrack {
            if (episodesWatched == track.episodesWatched) return track
            remoteCalls++
            remoteDramaProgress = episodesWatched
            return track.copy(
                episodesWatched = episodesWatched,
                lastEpisodeText = episodesWatched.toString(),
            )
        }

        override suspend fun bind(track: AnimeTrack): AnimeTrack {
            if (track.remoteId != 0L) return track
            return track.copy(remoteId = 4242, remoteUrl = "https://tracker.example/fiksi/4242")
        }

        override suspend fun bind(track: DramaTrack): DramaTrack {
            if (track.remoteId != 0L) return track
            return track.copy(remoteId = 4242, remoteUrl = "https://tracker.example/fiksi/4242")
        }

        override suspend fun search(query: String, type: MediaKind): List<WatchTrackSearch> {
            if (query.isBlank()) return emptyList()
            return listOf(
                WatchTrackSearch(
                    type = type,
                    remoteId = 4242,
                    title = "Fiksi Title",
                    remoteUrl = "https://tracker.example/fiksi/4242",
                    totalEpisodes = 12,
                ),
            )
        }

        override suspend fun refresh(track: AnimeTrack): AnimeTrack =
            track.copy(
                episodesWatched = remoteAnimeProgress,
                lastEpisodeText = remoteAnimeProgress.toString(),
            )

        override suspend fun refresh(track: DramaTrack): DramaTrack =
            track.copy(
                episodesWatched = remoteDramaProgress,
                lastEpisodeText = remoteDramaProgress.toString(),
            )
    }

    private fun animeTrack(episodesWatched: Int = 3, status: Int = 11): AnimeTrack =
        AnimeTrack(
            id = 1,
            seriesId = 10,
            trackerId = 99,
            remoteId = 4242,
            remoteUrl = "https://tracker.example/fiksi/4242",
            libraryId = null,
            title = "Fiksi Title",
            status = status,
            score = 0.0,
            lastEpisodeText = episodesWatched.toString(),
            episodesWatched = episodesWatched,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )

    private fun dramaTrack(episodesWatched: Int = 2, status: Int = 33): DramaTrack =
        DramaTrack(
            id = 1,
            seriesId = 20,
            trackerId = 99,
            remoteId = 4242,
            remoteUrl = "https://tracker.example/fiksi/4242",
            libraryId = null,
            title = "Fiksi Drama",
            status = status,
            score = 0.0,
            lastEpisodeText = episodesWatched.toString(),
            episodesWatched = episodesWatched,
            startDate = null,
            finishDate = null,
            private = false,
            updatedAt = null,
            rowVersion = 1,
            updatedBy = null,
        )

    @Test
    fun `status mapping round-trips for every trackable status`() {
        val tracker = FakeTracker()
        val cases = WatchStatus.entries.mapNotNull { status ->
            when (status) {
                WatchStatus.NONE -> null
                WatchStatus.WATCHING -> status to 11L
                WatchStatus.COMPLETED -> status to 22L
                WatchStatus.ON_HOLD -> status to 33L
                WatchStatus.DROPPED -> status to 44L
                WatchStatus.PLAN_TO_WATCH -> status to 55L
            }
        }
        cases.size shouldBe 5
        cases.forEach { (status, remote) ->
            tracker.mapToRemoteStatus(status) shouldBe remote
            tracker.mapFromRemoteStatus(remote) shouldBe status
        }
    }

    @Test
    fun `mapToRemoteStatus rejects NONE`() {
        shouldThrow<IllegalArgumentException> {
            FakeTracker().mapToRemoteStatus(WatchStatus.NONE)
        }
    }

    @Test
    fun `mapFromRemoteStatus returns null for an unknown remote status`() {
        FakeTracker().mapFromRemoteStatus(999) shouldBe null
    }

    @Test
    fun `watch status list holds every trackable status and never NONE`() {
        val tracker = FakeTracker()
        val expected = WatchStatus.entries.filter { status ->
            when (status) {
                WatchStatus.NONE -> false
                WatchStatus.WATCHING,
                WatchStatus.COMPLETED,
                WatchStatus.ON_HOLD,
                WatchStatus.DROPPED,
                WatchStatus.PLAN_TO_WATCH,
                -> true
            }
        }
        tracker.getWatchStatusList() shouldBe expected
    }

    @Test
    fun `supportsType only answers the kinds the tracker serves`() {
        val tracker = FakeTracker()
        tracker.supportsType(MediaKind.ANIME) shouldBe true
        tracker.supportsType(MediaKind.DRAMA) shouldBe false
        tracker.supportsType(MediaKind.MANGA) shouldBe false
    }

    @Test
    fun `updateProgress with the same value twice sends once`() = runTest {
        val tracker = FakeTracker()
        val first = tracker.updateProgress(animeTrack(episodesWatched = 3), 5)
        first.episodesWatched shouldBe 5
        first.lastEpisodeText shouldBe "5"
        val second = tracker.updateProgress(first, 5)
        second shouldBe first
        tracker.remoteCalls shouldBe 1
    }

    @Test
    fun `updateProgress with a new value sends episodes and keeps the native status`() = runTest {
        val tracker = FakeTracker()
        val updated = tracker.updateProgress(dramaTrack(episodesWatched = 2, status = 33), 7)
        updated.episodesWatched shouldBe 7
        updated.lastEpisodeText shouldBe "7"
        updated.status shouldBe 33
        updated.remoteId shouldBe 4242
        tracker.remoteCalls shouldBe 1
    }

    @Test
    fun `updateProgress never promotes the track status to completed`() = runTest {
        val tracker = FakeTracker()
        val updated = tracker.updateProgress(animeTrack(episodesWatched = 3, status = 11), 12)
        updated.status shouldBe 11
        CompletionRule.isCompleted(remoteEpisodeCount = null, watchedRegular = 50) shouldBe false
    }

    @Test
    fun `bind links an unbound track and leaves a bound track alone`() = runTest {
        val tracker = FakeTracker()
        val unbound = animeTrack().copy(remoteId = 0, remoteUrl = "")
        val bound = tracker.bind(unbound)
        bound.remoteId shouldBe 4242
        bound.remoteUrl shouldBe "https://tracker.example/fiksi/4242"
        tracker.bind(bound) shouldBe bound
    }

    @Test
    fun `refresh returns the remote progress`() = runTest {
        val tracker = FakeTracker()
        tracker.remoteAnimeProgress = 9
        val refreshed = tracker.refresh(animeTrack(episodesWatched = 3))
        refreshed.episodesWatched shouldBe 9
        refreshed.lastEpisodeText shouldBe "9"
    }

    @Test
    fun `search results carry the requested media kind`() = runTest {
        val tracker = FakeTracker()
        val anime = tracker.search("fiksi", MediaKind.ANIME)
        anime.size shouldBe 1
        anime.first().type shouldBe MediaKind.ANIME
        anime.first().remoteId shouldBe 4242
        val drama = tracker.search("fiksi", MediaKind.DRAMA)
        drama.first().type shouldBe MediaKind.DRAMA
        tracker.search("   ", MediaKind.ANIME) shouldBe emptyList()
    }
}
