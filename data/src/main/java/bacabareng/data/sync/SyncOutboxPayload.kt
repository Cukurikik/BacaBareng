package bacabareng.data.sync

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.time.Instant

/**
 * Builds the changed-fields-only `payload_json` for one sync outbox row
 * (§4.7.2): the receiver applies exactly the fields present, so a payload
 * must never carry a field the write did not change — a full-state payload
 * would let a stale value win a per-field LWW race on another field.
 *
 * A null argument means "unchanged, leave it out", unless the sibling
 * `...Changed` flag says the field was deliberately set to null
 * (unfavorite, cleared date). Track and rule/profile upserts are the
 * exception: they overwrite the whole user-state in one statement, so
 * their payloads carry the full post-state, nulls included. Instants are
 * epoch milliseconds, the same unit `updated_at` uses.
 */
object SyncOutboxPayload {

    fun manga(
        favoriteAt: Instant?,
        favoriteAtChanged: Boolean,
        notes: String?,
        readerFlags: Long?,
        chapterFlags: Long?,
    ): String = buildJsonObject {
        if (favoriteAtChanged) put("user_favorite_at", favoriteAt?.toEpochMilliseconds())
        notes?.let { put("user_notes", it) }
        readerFlags?.let { put("user_reader_flags", it) }
        chapterFlags?.let { put("user_chapter_flags", it) }
    }.toString()

    fun chapter(read: Boolean?, bookmark: Boolean?, lastPageRead: Int?): String = buildJsonObject {
        read?.let { put("user_read", it) }
        bookmark?.let { put("user_bookmark", it) }
        lastPageRead?.let { put("user_last_page_read", it) }
    }.toString()

    fun history(readAt: Instant?, readAtChanged: Boolean, readDurationDelta: Long?): String = buildJsonObject {
        if (readAtChanged) put("read_at", readAt?.toEpochMilliseconds())
        readDurationDelta?.let { put("read_duration_delta", it) }
    }.toString()

    fun seriesStatus(status: Long, finishedAt: Instant?, finishedAtChanged: Boolean): String = buildJsonObject {
        put("user_status", status)
        if (finishedAtChanged) put("user_finished_at", finishedAt?.toEpochMilliseconds())
    }.toString()

    fun seriesFavorite(favoriteAt: Instant?, favoriteAtChanged: Boolean): String = buildJsonObject {
        if (favoriteAtChanged) put("user_favorite_at", favoriteAt?.toEpochMilliseconds())
    }.toString()

    fun episodeWatched(watched: Boolean, watchedAt: Instant?, watchedAtChanged: Boolean): String = buildJsonObject {
        put("user_watched", watched)
        if (watchedAtChanged) put("user_watched_at", watchedAt?.toEpochMilliseconds())
    }.toString()

    fun episodeRewatch(rewatchCount: Long, watchedAt: Instant?, watchedAtChanged: Boolean): String = buildJsonObject {
        put("user_rewatch_count", rewatchCount)
        if (watchedAtChanged) put("user_watched_at", watchedAt?.toEpochMilliseconds())
    }.toString()

    fun mangaTrack(
        mangaId: Long,
        trackerId: Long,
        remoteId: Long,
        remoteUrl: String,
        libraryId: Long?,
        title: String,
        lastChapterRead: Double,
        totalChapters: Long,
        status: Long,
        score: Double,
        startDate: Instant?,
        finishDate: Instant?,
        private: Boolean,
    ): String = buildJsonObject {
        put("manga_id", mangaId)
        put("tracker_id", trackerId)
        put("remote_id", remoteId)
        put("remote_url", remoteUrl)
        put("library_id", libraryId)
        put("title", title)
        put("last_chapter_read", lastChapterRead)
        put("total_chapters", totalChapters)
        put("status", status)
        put("score", score)
        put("start_date", startDate?.toEpochMilliseconds())
        put("finish_date", finishDate?.toEpochMilliseconds())
        put("private", private)
    }.toString()

    fun mediaTrack(
        seriesId: Long,
        trackerId: Long,
        remoteId: Long,
        remoteUrl: String,
        libraryId: Long?,
        title: String,
        status: Long,
        score: Double,
        lastEpisodeText: String?,
        episodesWatched: Long,
        startDate: Instant?,
        finishDate: Instant?,
        private: Boolean,
    ): String = buildJsonObject {
        put("series_id", seriesId)
        put("tracker_id", trackerId)
        put("remote_id", remoteId)
        put("remote_url", remoteUrl)
        put("library_id", libraryId)
        put("title", title)
        put("status", status)
        put("score", score)
        put("last_episode_text", lastEpisodeText)
        put("episodes_watched", episodesWatched)
        put("start_date", startDate?.toEpochMilliseconds())
        put("finish_date", finishDate?.toEpochMilliseconds())
        put("private", private)
    }.toString()

    fun collectionRule(
        name: String,
        ruleJson: String,
        ruleVersion: Long,
        isDynamic: Boolean,
        sortOrder: Long,
    ): String = buildJsonObject {
        put("name", name)
        put("rule_json", ruleJson)
        put("rule_version", ruleVersion)
        put("is_dynamic", isDynamic)
        put("sort_order", sortOrder)
    }.toString()

    fun readingProfile(name: String, settingsJson: String): String = buildJsonObject {
        put("name", name)
        put("settings_json", settingsJson)
    }.toString()
}
