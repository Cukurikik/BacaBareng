package bacabareng.domain.media.repository

import bacabareng.domain.media.MediaId
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class ActivityEvent(
    val id: Long,
    val eventType: String,
    val mediaId: MediaId,
    val detailJson: String?,
    val occurredAt: Instant,
    val deviceId: String?,
    val syncOpId: String?,
)

interface ActivityRepository {

    suspend fun recordEvent(
        eventType: String,
        mediaId: MediaId,
        detailJson: String?,
        occurredAt: Instant,
        deviceId: String?,
        syncOpId: String?,
    ): Long?

    suspend fun getTimeline(limit: Long): List<ActivityEvent>

    suspend fun getEventsByMedia(mediaId: MediaId): List<ActivityEvent>
}
