package bacabareng.data.sync

import bacabareng.domain.sync.repository.SyncOutboxRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class SyncOutboxRepositoryImpl(
    private val writer: SyncOutboxWriter,
) : SyncOutboxRepository {

    override suspend fun pendingCount(): Long = writer.pendingCount()
}
