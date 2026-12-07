package bacabareng.data.history

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.core.common.util.system.logcat
import bacabareng.data.Database
import bacabareng.data.subscribeToList
import bacabareng.data.sync.SyncOutboxPayload
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.history.model.History
import bacabareng.domain.history.model.HistoryUpdate
import bacabareng.domain.history.model.HistoryWithRelations
import bacabareng.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import logcat.LogPriority
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class HistoryRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : HistoryRepository {

    override fun getHistory(query: String): Flow<List<HistoryWithRelations>> {
        return database.historyViewQueries
            .history(query, HistoryMapper::mapHistoryWithRelations)
            .subscribeToList()
    }

    override suspend fun getLastHistory(): HistoryWithRelations? {
        return database.historyViewQueries
            .getLatestHistory(HistoryMapper::mapHistoryWithRelations)
            .awaitAsOneOrNull()
    }

    override suspend fun getTotalReadDuration(): Long {
        return database.historyQueries
            .getReadDuration()
            .awaitAsOne()
    }

    override suspend fun getHistoryByMangaId(mangaId: Long): List<History> {
        return database.historyQueries
            .getHistoryByMangaId(mangaId, HistoryMapper::mapHistory)
            .awaitAsList()
    }

    override suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<History>> {
        return database.historyQueries
            .getHistoryByMangaIds(mangaIds) { mangaId, id, chapterId, readAt, readDuration ->
                mangaId to HistoryMapper.mapHistory(id, chapterId, readAt, readDuration)
            }
            .awaitAsList()
            .groupBy({ it.first }, { it.second })
    }

    override suspend fun resetHistory(historyId: Long) {
        try {
            val now = Clock.System.now()
            database.transaction {
                // A row whose read_at is already NULL has nothing to reset (m5).
                val current = database.historyQueries.getStateById(historyId, ::mapHistoryState)
                    .awaitAsOneOrNull() ?: return@transaction
                if (current.readAt == null) return@transaction
                database.historyQueries.resetHistoryById(
                    updatedAt = now,
                    updatedBy = writer.deviceId,
                    id = historyId,
                )
                writer.record(
                    entityKind = "history",
                    entityId = current.chapterId,
                    opType = "upsert",
                    payloadJson = SyncOutboxPayload.history(
                        readAt = null,
                        readAtChanged = true,
                        readDurationDelta = null,
                    ),
                    newRowVersion = current.rowVersion + 1,
                    now = now,
                )
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun resetHistoryByMangaId(mangaId: Long) {
        try {
            val now = Clock.System.now()
            database.transaction {
                // The bulk reset only touches rows with read_at set (the
                // query guards it); read the same set first so each bumped
                // row gets its outbox row with the new version. The chapter
                // id is the history entity's sync key (chapter_id is UNIQUE).
                val reset = database.historyQueries.getResettableByMangaId(mangaId) { id, chapterId, rowVersion ->
                    Triple(id, chapterId, rowVersion)
                }.awaitAsList()
                if (reset.isEmpty()) return@transaction
                database.historyQueries.resetHistoryByMangaId(
                    updatedAt = now,
                    updatedBy = writer.deviceId,
                    mangaId = mangaId,
                )
                reset.forEach { (_, chapterId, rowVersion) ->
                    writer.record(
                        entityKind = "history",
                        entityId = chapterId,
                        opType = "upsert",
                        payloadJson = SyncOutboxPayload.history(
                            readAt = null,
                            readAtChanged = true,
                            readDurationDelta = null,
                        ),
                        newRowVersion = rowVersion + 1,
                        now = now,
                    )
                }
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }

    override suspend fun deleteAllHistory(): Boolean {
        return try {
            database.historyQueries.removeAllHistory()
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
            false
        }
    }

    override suspend fun deleteResetHistory() {
        database.historyQueries.removeResettedHistory()
    }

    override suspend fun upsertHistory(historyUpdate: HistoryUpdate) {
        try {
            val now = Clock.System.now()
            database.transaction {
                val current = database.historyQueries.getByChapterId(
                    historyUpdate.chapterId,
                    ::mapHistoryRow,
                ).awaitAsOneOrNull()
                // A repeat of the same read time with no new duration is not
                // a mutation (m5): the upsert would only re-add zero.
                val readAtChanged = historyUpdate.readAt != current?.readAt
                val durationChanged = historyUpdate.sessionReadDuration != 0L
                if (!readAtChanged && !durationChanged) return@transaction
                database.historyQueries.upsert(
                    chapterId = historyUpdate.chapterId,
                    readAt = historyUpdate.readAt,
                    readDuration = historyUpdate.sessionReadDuration,
                    updatedAt = now,
                    updatedBy = writer.deviceId,
                )
                val newVersion = database.historyQueries.getByChapterId(
                    historyUpdate.chapterId,
                    ::mapHistoryRow,
                ).awaitAsOneOrNull()?.rowVersion ?: return@transaction
                writer.record(
                    entityKind = "history",
                    entityId = historyUpdate.chapterId,
                    opType = "upsert",
                    payloadJson = SyncOutboxPayload.history(
                        readAt = if (readAtChanged) historyUpdate.readAt else null,
                        readAtChanged = readAtChanged,
                        // Sync carries the session delta, never the local
                        // total (§4.7.3): the receiver applies a delta once
                        // per op_id and a redelivery is a no-op.
                        readDurationDelta = if (durationChanged) historyUpdate.sessionReadDuration else null,
                    ),
                    newRowVersion = newVersion,
                    now = now,
                )
            }
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, throwable = e)
        }
    }
}

private data class HistoryRow(
    val id: Long,
    val readAt: Instant?,
    val readDuration: Long,
    val rowVersion: Long,
)

private fun mapHistoryRow(
    id: Long,
    readAt: Instant?,
    readDuration: Long,
    rowVersion: Long,
): HistoryRow = HistoryRow(id, readAt, readDuration, rowVersion)

private data class HistoryState(
    val chapterId: Long,
    val readAt: Instant?,
    val rowVersion: Long,
)

private fun mapHistoryState(
    chapterId: Long,
    readAt: Instant?,
    rowVersion: Long,
): HistoryState = HistoryState(chapterId, readAt, rowVersion)
