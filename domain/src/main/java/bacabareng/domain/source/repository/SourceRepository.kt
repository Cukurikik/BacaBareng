package bacabareng.domain.source.repository

import androidx.paging.PagingSource
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.source.model.Source
import bacabareng.domain.source.model.SourceWithCount
import com.bacabareng.app.source.model.FilterList
import kotlinx.coroutines.flow.Flow

typealias SourcePagingSource = PagingSource<Long, Manga>

interface SourceRepository {

    fun getSources(): Flow<List<Source>>

    fun getSourcesWithFavoriteCount(): Flow<List<Pair<Source, Long>>>

    fun getSourcesWithNonLibraryManga(): Flow<List<SourceWithCount>>

    fun search(sourceId: Long, query: String, filterList: FilterList): SourcePagingSource

    fun getPopular(sourceId: Long): SourcePagingSource

    fun getLatest(sourceId: Long): SourcePagingSource
}
