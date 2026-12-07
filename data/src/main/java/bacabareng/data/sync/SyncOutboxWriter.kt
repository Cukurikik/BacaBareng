package bacabareng.data.sync

import app.cash.sqldelight.async.coroutines.awaitAsOne
import bacabareng.data.Database
import bacabareng.domain.media.SyncOpId
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlin.time.Instant

/**
 * Writes local-first sync outbox rows (F07, §4.7.2/butir 6). Every
 * user-state mutation writes its row update and its outbox row in the same
 * transaction — both commit or both fail. Without a backend the rows only
 * pile up as 'pending'; nothing ever blocks on them.
 *
 * A blank device id writes no outbox row: SyncOpId.build refuses it (R10)
 * and inventing an id would collide across devices. The row update itself
 * still happens, with updated_by NULL ("unknown writer").
 */
@Inject
@SingleIn(AppScope::class)
class SyncOutboxWriter(
    private val database: Database,
    private val deviceIdProvider: SyncDeviceIdProvider,
) {

    suspend fun record(
        entityKind: String,
        entityId: Long,
        opType: String,
        payloadJson: String,
        newRowVersion: Long,
        now: Instant,
    ) {
        val deviceId = deviceId ?: return
        database.sync_outboxQueries.insertOp(
            opId = SyncOpId.build(deviceId, entityKind, entityId, newRowVersion),
            entityKind = entityKind,
            entityId = entityId,
            opType = opType,
            payloadJson = payloadJson,
            baseRowVersion = newRowVersion - 1,
            createdAt = now.toEpochMilliseconds(),
            deviceId = deviceId,
        )
    }

    suspend fun pendingCount(): Long {
        return database.sync_outboxQueries.countPending().awaitAsOne()
    }

    /** The writing device's id, or null when unknown (blank counts as unknown). */
    val deviceId: String?
        get() = deviceIdProvider.deviceId()?.takeIf { it.isNotBlank() }
}
