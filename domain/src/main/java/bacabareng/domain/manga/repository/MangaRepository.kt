package bacabareng.domain.manga.repository

import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.model.MangaRemoteUpdate
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.manga.model.MangaWithChapterCount
import kotlinx.coroutines.flow.Flow

interface MangaRepository {

    suspend fun getMangaById(id: Long): Manga

    fun getMangaByIdAsFlow(id: Long): Flow<Manga>

    suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga?

    fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?>

    suspend fun getFavorites(): List<Manga>

    suspend fun getReadMangaNotInLibrary(): List<Manga>

    suspend fun getLibraryManga(): List<LibraryManga>

    /**
     * The library rows for exactly [ids] (F03: the ids a smart-collection
     * rule matched in SQL). An empty [ids] returns an empty list.
     */
    suspend fun getLibraryMangaByIds(ids: List<Long>): List<LibraryManga>

    fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>>

    fun getFavoritesBySourceId(sourceId: Long): Flow<List<Manga>>

    suspend fun getDuplicateLibraryManga(id: Long, title: String): List<MangaWithChapterCount>

    suspend fun getUpcomingManga(
        statuses: Set<Long>,
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<Manga>>

    suspend fun resetViewerFlags(): Boolean

    suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean)

    suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>)

    suspend fun getExcludedScanlators(mangaId: Long): Set<String>

    /**
     * Backfill (v22/v24, idempotent): manga written before the migrations
     * have NULL normalized_title and no manga_genre rows. The app job
     * fills them in chunks; re-running is a no-op. A title with no
     * normalizable form is stored as '' so it is not picked up again
     * (NULL means "not processed yet", see manga.sq).
     */
    suspend fun getMangaWithoutNormalizedTitle(limit: Long): List<Manga>

    suspend fun updateNormalizedTitle(id: Long, normalizedTitle: String?)

    suspend fun getMangaForGenreBackfill(limit: Long): List<Pair<Long, List<String>>>

    suspend fun insertMangaGenres(mangaId: Long, genres: List<String>)

    suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>>

    fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>>

    suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>)

    suspend fun update(update: MangaUpdate): Boolean

    suspend fun updateRemote(update: MangaRemoteUpdate): Boolean

    suspend fun updateAll(mangaUpdates: List<MangaUpdate>): Boolean

    suspend fun insertNetworkManga(manga: List<Manga>): List<Manga>
}
