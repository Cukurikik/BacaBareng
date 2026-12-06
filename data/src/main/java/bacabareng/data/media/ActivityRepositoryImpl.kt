package bacabareng.data.media

import app.cash.sqldelight.async.coroutines.awaitAsList
import bacabareng.data.Database
import bacabareng.domain.media.MediaId
import bacabareng.domain.media.MediaKind
import bacabareng.domain.media.repository.ActivityEvent
import bacabareng.domain.media.repository.ActivityRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class ActivityRepositoryImpl(
    private val database: Database,
) : ActivityRepository {

    override suspend fun recordEvent(
        eventType: String,
        mediaId: MediaId,
        detailJson: String?,
        occurredAt: Instant,
        deviceId: String?,
        syncOpId: String?,
    ): Long? {
        // ON CONFLICT(sync_op_id) DO NOTHING + RETURNING id: a duplicate
        // sync event inserts nothing and returns no row.
        return database.activity_eventQueries.insertReturningId(
            eventType = eventType,
            mediaKind = mediaId.kind.code,
            localId = mediaId.localId,
            detailJson = detailJson,
            occurredAt = occurredAt,
            deviceId = deviceId,
            syncOpId = syncOpId,
        ).executeAsOneOrNull()
    }

    override suspend fun getTimeline(limit: Long): List<ActivityEvent> {
        return database.activity_eventQueries.getTimeline(limit) {
                id,
                eventType,
                mediaKind,
                localId,
                detailJson,
                occurredAt,
                deviceId,
                syncOpId,
            ->
            ActivityEvent(
                id = id,
                eventType = eventType,
                mediaId = MediaId(MediaKind.fromCode(mediaKind) ?: MediaKind.MANGA, localId),
                detailJson = detailJson,
                occurredAt = occurredAt,
                deviceId = deviceId,
                syncOpId = syncOpId,
            )
        }.awaitAsList()
    }

    override suspend fun getEventsByMedia(mediaId: MediaId): List<ActivityEvent> {
        return database.activity_eventQueries.getByMedia(mediaId.kind.code, mediaId.localId) {
                id,
                eventType,
                mediaKind,
                localId,
                detailJson,
                occurredAt,
                deviceId,
                syncOpId,
            ->
            ActivityEvent(
                id = id,
                eventType = eventType,
                mediaId = MediaId(MediaKind.fromCode(mediaKind) ?: MediaKind.MANGA, localId),
                detailJson = detailJson,
                occurredAt = occurredAt,
                deviceId = deviceId,
                syncOpId = syncOpId,
            )
        }.awaitAsList()
    }
}
