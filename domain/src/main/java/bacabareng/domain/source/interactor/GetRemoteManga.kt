package bacabareng.domain.source.interactor

import dev.zacsweers.metro.Inject
import com.bacabareng.app.source.model.FilterList
import bacabareng.domain.source.repository.SourcePagingSource
import bacabareng.domain.source.repository.SourceRepository

@Inject
class GetRemoteManga(
    private val repository: SourceRepository,
) {

    operator fun invoke(sourceId: Long, query: String, filterList: FilterList): SourcePagingSource {
        return when (query) {
            QUERY_POPULAR -> repository.getPopular(sourceId)
            QUERY_LATEST -> repository.getLatest(sourceId)
            else -> repository.search(sourceId, query, filterList)
        }
    }

    companion object {
        const val QUERY_POPULAR = "com.bacabareng.domain.source.interactor.POPULAR"
        const val QUERY_LATEST = "com.bacabareng.domain.source.interactor.LATEST"
    }
}
