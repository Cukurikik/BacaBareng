package bacabareng.domain.history.interactor

import bacabareng.domain.history.repository.HistoryRepository
import dev.zacsweers.metro.Inject

@Inject
class GetTotalReadDuration(
    private val repository: HistoryRepository,
) {

    suspend fun await(): Long {
        return repository.getTotalReadDuration()
    }
}
