package bacabareng.domain.history.interactor

import dev.zacsweers.metro.Inject
import bacabareng.domain.history.model.HistoryUpdate
import bacabareng.domain.history.repository.HistoryRepository

@Inject
class UpsertHistory(
    private val historyRepository: HistoryRepository,
) {

    suspend fun await(historyUpdate: HistoryUpdate) {
        historyRepository.upsertHistory(historyUpdate)
    }
}
