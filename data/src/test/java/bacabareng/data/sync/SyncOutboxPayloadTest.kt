package bacabareng.data.sync

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.parallel.Execution
import org.junit.jupiter.api.parallel.ExecutionMode
import kotlin.time.Instant

/**
 * Payload JSON for sync outbox rows (§4.7.2): changed fields only, instants
 * as epoch milliseconds, a deliberately-cleared field as JSON null, an
 * unchanged field absent. Pure Kotlin, so this runs in the local kotlinc
 * harness as well as on CI.
 */
@Execution(ExecutionMode.CONCURRENT)
class SyncOutboxPayloadTest {

    private val at = Instant.parse("2024-06-01T00:00:00Z")

    @Test
    fun `manga payload carries only changed fields`() {
        SyncOutboxPayload.manga(
            favoriteAt = at,
            favoriteAtChanged = true,
            notes = "catatan baru",
            readerFlags = null,
            chapterFlags = null,
        ) shouldBe """{"user_favorite_at":1717200000000,"user_notes":"catatan baru"}"""
    }

    @Test
    fun `manga unfavorite writes an explicit null`() {
        SyncOutboxPayload.manga(
            favoriteAt = null,
            favoriteAtChanged = true,
            notes = null,
            readerFlags = null,
            chapterFlags = null,
        ) shouldBe """{"user_favorite_at":null}"""
    }

    @Test
    fun `manga payload with no change is an empty object`() {
        SyncOutboxPayload.manga(
            favoriteAt = null,
            favoriteAtChanged = false,
            notes = null,
            readerFlags = null,
            chapterFlags = null,
        ) shouldBe "{}"
    }

    @Test
    fun `manga reader flags reset is a payload of its own`() {
        SyncOutboxPayload.manga(
            favoriteAt = null,
            favoriteAtChanged = false,
            notes = null,
            readerFlags = 0,
            chapterFlags = null,
        ) shouldBe """{"user_reader_flags":0}"""
    }

    @Test
    fun `chapter payload carries read and page`() {
        SyncOutboxPayload.chapter(read = true, bookmark = null, lastPageRead = 5) shouldBe
            """{"user_read":true,"user_last_page_read":5}"""
    }

    @Test
    fun `history payload carries the read time and the duration delta`() {
        SyncOutboxPayload.history(readAt = at, readAtChanged = true, readDurationDelta = 3_000) shouldBe
            """{"read_at":1717200000000,"read_duration_delta":3000}"""
    }

    @Test
    fun `history reset writes an explicit null read time`() {
        SyncOutboxPayload.history(readAt = null, readAtChanged = true, readDurationDelta = null) shouldBe
            """{"read_at":null}"""
    }

    @Test
    fun `history duration-only change omits the read time`() {
        SyncOutboxPayload.history(readAt = null, readAtChanged = false, readDurationDelta = 2_000) shouldBe
            """{"read_duration_delta":2000}"""
    }

    @Test
    fun `series status payload carries status and finished time`() {
        SyncOutboxPayload.seriesStatus(status = 2, finishedAt = at, finishedAtChanged = true) shouldBe
            """{"user_status":2,"user_finished_at":1717200000000}"""
    }

    @Test
    fun `series favorite payload carries the favorite time`() {
        SyncOutboxPayload.seriesFavorite(favoriteAt = at, favoriteAtChanged = true) shouldBe
            """{"user_favorite_at":1717200000000}"""
    }

    @Test
    fun `episode watched payload carries watched and watched time`() {
        SyncOutboxPayload.episodeWatched(watched = true, watchedAt = at, watchedAtChanged = true) shouldBe
            """{"user_watched":true,"user_watched_at":1717200000000}"""
    }

    @Test
    fun `episode unwatch clears the watched time explicitly`() {
        SyncOutboxPayload.episodeWatched(watched = false, watchedAt = null, watchedAtChanged = true) shouldBe
            """{"user_watched":false,"user_watched_at":null}"""
    }

    @Test
    fun `episode rewatch payload carries the new count`() {
        SyncOutboxPayload.episodeRewatch(rewatchCount = 3, watchedAt = at, watchedAtChanged = true) shouldBe
            """{"user_rewatch_count":3,"user_watched_at":1717200000000}"""
    }

    @Test
    fun `manga track payload carries the full post-state`() {
        SyncOutboxPayload.mangaTrack(
            mangaId = 42,
            trackerId = 7,
            remoteId = 99,
            remoteUrl = "https://example.com/track/99",
            libraryId = null,
            title = "Same Title",
            lastChapterRead = 2.0,
            totalChapters = 12,
            status = 1,
            score = 7.0,
            startDate = null,
            finishDate = null,
            private = false,
        ) shouldBe
            """{"manga_id":42,"tracker_id":7,"remote_id":99,"remote_url":"https://example.com/track/99","library_id":null,"title":"Same Title","last_chapter_read":2.0,"total_chapters":12,"status":1,"score":7.0,"start_date":null,"finish_date":null,"private":false}"""
    }

    @Test
    fun `media track payload carries the full post-state`() {
        SyncOutboxPayload.mediaTrack(
            seriesId = 11,
            trackerId = 7,
            remoteId = 7,
            remoteUrl = "https://example.com/track/7",
            libraryId = 123,
            title = "Same Title",
            status = 1,
            score = 8.5,
            lastEpisodeText = "Ep. 3",
            episodesWatched = 3,
            startDate = at,
            finishDate = null,
            private = true,
        ) shouldBe
            """{"series_id":11,"tracker_id":7,"remote_id":7,"remote_url":"https://example.com/track/7","library_id":123,"title":"Same Title","status":1,"score":8.5,"last_episode_text":"Ep. 3","episodes_watched":3,"start_date":1717200000000,"finish_date":null,"private":true}"""
    }

    @Test
    fun `collection rule payload carries the full post-state`() {
        SyncOutboxPayload.collectionRule(
            name = "Aksi",
            ruleJson = """{"v":1,"all":[],"any":[]}""",
            ruleVersion = 1,
            isDynamic = true,
            sortOrder = 0,
        ) shouldBe
            """{"name":"Aksi","rule_json":"{\"v\":1,\"all\":[],\"any\":[]}","rule_version":1,"is_dynamic":true,"sort_order":0}"""
    }

    @Test
    fun `reading profile payload carries name and settings`() {
        SyncOutboxPayload.readingProfile(name = "Malam", settingsJson = """{"v":1}""") shouldBe
            """{"name":"Malam","settings_json":"{\"v\":1}"}"""
    }
}
