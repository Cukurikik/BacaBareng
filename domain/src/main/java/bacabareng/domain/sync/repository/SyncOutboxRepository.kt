package bacabareng.domain.sync.repository

/**
 * Read-only view of the local-first sync outbox (F07). The pending count is
 * the number of local user-state changes waiting for a sync backend; it is
 * observability for the contract, not a sync control — there is no backend
 * to drive, so there is deliberately no sync-now operation here.
 */
interface SyncOutboxRepository {
    suspend fun pendingCount(): Long
}
