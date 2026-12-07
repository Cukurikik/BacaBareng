package bacabareng.data.manga

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.core.common.util.lang.toLong
import bacabareng.core.common.util.system.logcat
import bacabareng.data.Database
import bacabareng.data.subscribeToList
import bacabareng.data.subscribeToOne
import bacabareng.data.subscribeToOneOrNull
import bacabareng.data.sync.SyncOutboxPayload
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.library.model.LibraryManga
import bacabareng.domain.manga.model.Manga
import bacabareng.domain.manga.model.MangaRemoteUpdate
import bacabareng.domain.manga.model.MangaUpdate
import bacabareng.domain.manga.model.MangaWithChapterCount
import bacabareng.domain.manga.repository.MangaRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import logcat.LogPriority
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class MangaRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : MangaRepository {

    override suspend fun getMangaById(id: Long): Manga {
        return database.mangaQueries
            .getMangaById(id, MangaMapper::mapManga)
            .awaitAsOne()
    }

    override fun getMangaByIdAsFlow(id: Long): Flow<Manga> {
        return database.mangaQueries
            .getMangaById(id, MangaMapper::mapManga)
            .subscribeToOne()
    }

    override suspend fun getMangaByUrlAndSourceId(url: String, sourceId: Long): Manga? {
        return database.mangaQueries
            .getMangaByUrlAndSource(sourceId = sourceId, remoteUrl = url, mapper = MangaMapper::mapManga)
            .awaitAsOneOrNull()
    }

    override fun getMangaByUrlAndSourceIdAsFlow(url: String, sourceId: Long): Flow<Manga?> {
        return database.mangaQueries
            .getMangaByUrlAndSource(sourceId = sourceId, remoteUrl = url, mapper = MangaMapper::mapManga)
            .subscribeToOneOrNull()
    }

    override suspend fun getFavorites(): List<Manga> {
        return database.mangaQueries
            .getFavorites(MangaMapper::mapManga)
            .awaitAsList()
    }

    override suspend fun getReadMangaNotInLibrary(): List<Manga> {
        return database.mangaQueries
            .getReadMangaNotInLibrary(MangaMapper::mapManga)
            .awaitAsList()
    }

    override suspend fun getLibraryManga(): List<LibraryManga> {
        return database.libraryViewQueries
            .library(MangaMapper::mapLibraryManga)
            .awaitAsList()
    }

    override suspend fun getLibraryMangaByIds(ids: List<Long>): List<LibraryManga> {
        if (ids.isEmpty()) return emptyList()
        return database.libraryViewQueries
            .libraryByIds(ids, MangaMapper::mapLibraryManga)
            .awaitAsList()
    }

    override fun getLibraryMangaAsFlow(): Flow<List<LibraryManga>> {
        return database.libraryViewQueries
            .library(MangaMapper::mapLibraryManga)
            .subscribeToList()
    }

    override fun getFavoritesBySourceId(sourceId: Long): Flow<List<Manga>> {
        return database.mangaQueries
            .getFavoriteBySourceId(sourceId, MangaMapper::mapManga)
            .subscribeToList()
    }

    override suspend fun getDuplicateLibraryManga(id: Long, title: String): List<MangaWithChapterCount> {
        return database.mangaQueries
            .getDuplicateLibraryManga(id, title, MangaMapper::mapMangaWithChapterCount)
            .awaitAsList()
    }

    override suspend fun getUpcomingManga(
        statuses: Set<Long>,
        excludedCategories: List<Long>,
        includedCategories: List<Long>,
    ): Flow<List<Manga>> {
        val timeZone = TimeZone.currentSystemDefault()
        val startOfDay = Clock.System.now().toLocalDateTime(timeZone).date.atStartOfDayIn(timeZone)
        return database.mangaQueries
            .getUpcomingManga(
                startOfDay = startOfDay,
                statuses = statuses,
                includedEmpty = includedCategories.isEmpty(),
                includedCategories = includedCategories,
                excludedEmpty = excludedCategories.isEmpty(),
                excludedCategories = excludedCategories,
                mapper = MangaMapper::mapManga,
            )
            .subscribeToList()
    }

    override suspend fun resetViewerFlags(): Boolean {
        return try {
            val now = Clock.System.now()
            database.transaction {
                // Same predicate as the reset, read in the same transaction,
                // so every bumped row gets its outbox row with the new version.
                val reset = database.mangaQueries.getIdsWithViewerFlags { id, rowVersion ->
                    id to rowVersion
                }.awaitAsList()
                database.mangaQueries.resetViewerFlags(
                    updatedAt = now,
                    updatedBy = writer.deviceId,
                )
                reset.forEach { (id, rowVersion) ->
                    writer.record(
                        entityKind = "manga",
                        entityId = id,
                        opType = "upsert",
                        payloadJson = SyncOutboxPayload.manga(
                            favoriteAt = null,
                            favoriteAtChanged = false,
                            notes = null,
                            readerFlags = 0,
                            chapterFlags = null,
                        ),
                        newRowVersion = rowVersion + 1,
                        now = now,
                    )
                }
            }
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    override suspend fun deleteNonLibraryManga(sourceIds: List<Long>, keepReadManga: Boolean) {
        database.mangaQueries.deleteNonLibraryManga(sourceIds, keepReadManga.toLong())
    }

    override suspend fun setMangaCategories(mangaId: Long, categoryIds: List<Long>) {
        database.transaction {
            database.manga_categoryQueries.deleteMangaCategoryByMangaId(mangaId)
            categoryIds.forEach { categoryId ->
                database.manga_categoryQueries.insert(mangaId = mangaId, categoryId = categoryId)
            }
        }
    }

    override suspend fun getExcludedScanlators(mangaId: Long): Set<String> {
        return database.excluded_scanlatorQueries
            .getExcludedScanlatorsByMangaId(mangaId)
            .awaitAsList()
            .toSet()
    }

    override suspend fun getMangaWithoutNormalizedTitle(limit: Long): List<Manga> {
        return database.mangaQueries.getWithoutNormalizedTitle(limit, MangaMapper::mapManga).awaitAsList()
    }

    override suspend fun updateNormalizedTitle(id: Long, normalizedTitle: String?) {
        database.mangaQueries.updateNormalizedTitle(normalizedTitle, id)
    }

    override suspend fun getMangaForGenreBackfill(limit: Long): List<Pair<Long, List<String>>> {
        return database.mangaQueries.getForGenreBackfill(limit) { id, remoteGenre ->
            // remoteGenre is non-null here: the query filters
            // `remote_genre IS NOT NULL`, so SQLDelight types it
            // List<String> and an Elvis would be dead code.
            id to remoteGenre
        }.awaitAsList()
    }

    override suspend fun insertMangaGenres(mangaId: Long, genres: List<String>) {
        database.transaction {
            genres.forEach { genre ->
                database.manga_genreQueries.insert(mangaId, genre)
            }
        }
    }

    override suspend fun getExcludedScanlatorsByMangaIds(mangaIds: List<Long>): Map<Long, List<String>> {
        return database.excluded_scanlatorQueries
            .getExcludedScanlatorsByMangaIds(mangaIds)
            .awaitAsList()
            .groupBy({ it.manga_id }, { it.scanlator })
    }

    override fun getExcludedScanlatorsAsFlow(mangaId: Long): Flow<Set<String>> {
        return database.excluded_scanlatorQueries
            .getExcludedScanlatorsByMangaId(mangaId)
            .subscribeToList()
            .map { it.toSet() }
    }

    override suspend fun setExcludedScanlators(mangaId: Long, excludedScanlators: Set<String>) {
        database.transaction {
            val current = database.excluded_scanlatorQueries
                .getExcludedScanlatorsByMangaId(mangaId)
                .awaitAsList()
                .toSet()
            excludedScanlators.minus(current).forEach { scanlator ->
                database.excluded_scanlatorQueries.insert(mangaId, scanlator)
            }
            val toRemove = current.minus(excludedScanlators)
            // An empty delete still tells every chapter query to run again
            if (toRemove.isNotEmpty()) {
                database.excluded_scanlatorQueries.remove(mangaId, toRemove)
            }
        }
    }

    override suspend fun update(update: MangaUpdate): Boolean {
        return try {
            partialUpdate(update)
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    override suspend fun updateAll(mangaUpdates: List<MangaUpdate>): Boolean {
        return try {
            partialUpdate(*mangaUpdates.toTypedArray())
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    override suspend fun insertNetworkManga(manga: List<Manga>): List<Manga> {
        return database.transactionWithResult {
            manga.map {
                database.mangaQueries.insertNetworkManga(
                    sourceId = it.source,
                    remoteUrl = it.url,
                    remoteArtist = it.artist,
                    remoteAuthor = it.author,
                    remoteDescription = it.description,
                    remoteGenre = it.genre,
                    remoteTitle = it.title,
                    remoteStatus = it.status,
                    remoteCover = it.thumbnailUrl,
                    userFavoriteAt = it.favoriteAt,
                    stateChapterLastUpdate = it.lastUpdate,
                    stateChapterNextUpdate = it.nextUpdate,
                    stateChapterFetchInterval = it.fetchInterval.toLong(),
                    stateInitialized = it.initialized,
                    userReaderFlags = it.viewerFlags,
                    userChapterFlags = it.chapterFlags,
                    stateCoverLastModified = it.coverLastModified,
                    remoteUpdateStrategy = it.updateStrategy,
                    remoteMemo = it.memo,
                    updateTitle = it.title.isNotBlank(),
                    updateCover = !it.thumbnailUrl.isNullOrBlank(),
                    updateDetails = it.initialized,
                    mapper = MangaMapper::mapManga,
                )
                    .awaitAsOne()
            }
        }
    }

    override suspend fun updateRemote(update: MangaRemoteUpdate): Boolean {
        return try {
            database.mangaQueries.updateRemote(
                remoteArtist = update.artist,
                remoteAuthor = update.author,
                remoteDescription = update.description,
                remoteGenre = update.genre,
                remoteTitle = update.title,
                remoteStatus = update.status,
                remoteCover = update.thumbnailUrl,
                stateInitialized = update.initialized,
                stateCoverLastModified = update.coverLastModified,
                remoteUpdateStrategy = update.updateStrategy,
                remoteMemo = update.memo,
                updateMemo = update.updateMemo,
                id = update.id,
            )
            true
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e)
            false
        }
    }

    private suspend fun partialUpdate(vararg mangaUpdates: MangaUpdate) {
        database.transaction {
            mangaUpdates.forEach { value ->
                with(value) {
                    val now = Clock.System.now()
                    // A write that changes nothing is not a mutation (m5):
                    // only the fields that actually differ reach the query,
                    // so the query's version bump fires exactly on a change.
                    val current = database.mangaQueries.getUserStateById(id, ::mapMangaUserState)
                        .awaitAsOneOrNull()
                    val favoriteChanged = isSet(::favoriteAt) && favoriteAt != current?.favoriteAt
                    val notesChanged = notes != null && notes != current?.notes
                    val readerFlagsChanged = viewerFlags != null && viewerFlags != current?.readerFlags
                    val chapterFlagsChanged = chapterFlags != null && chapterFlags != current?.chapterFlags
                    val userChanged = favoriteChanged || notesChanged || readerFlagsChanged || chapterFlagsChanged
                    database.mangaQueries.update(
                        userFavoriteAtSet = favoriteChanged,
                        userFavoriteAt = if (favoriteChanged) favoriteAt else null,
                        stateChapterLastUpdate = lastUpdate,
                        stateChapterNextUpdate = nextUpdate,
                        stateChapterFetchInterval = fetchInterval?.toLong(),
                        userReaderFlags = if (readerFlagsChanged) viewerFlags else null,
                        userChapterFlags = if (chapterFlagsChanged) chapterFlags else null,
                        stateCoverLastModified = coverLastModified,
                        id = id,
                        userNotes = if (notesChanged) notes else null,
                        updatedAt = now,
                        updatedBy = writer.deviceId,
                    )
                    if (userChanged && current != null) {
                        writer.record(
                            entityKind = "manga",
                            entityId = id,
                            opType = "upsert",
                            payloadJson = SyncOutboxPayload.manga(
                                favoriteAt = if (favoriteChanged) favoriteAt else null,
                                favoriteAtChanged = favoriteChanged,
                                notes = if (notesChanged) notes else null,
                                readerFlags = if (readerFlagsChanged) viewerFlags else null,
                                chapterFlags = if (chapterFlagsChanged) chapterFlags else null,
                            ),
                            newRowVersion = current.rowVersion + 1,
                            now = now,
                        )
                    }
                }
            }
        }
    }
}

private data class MangaUserState(
    val favoriteAt: Instant?,
    val notes: String,
    val readerFlags: Long,
    val chapterFlags: Long,
    val rowVersion: Long,
)

private fun mapMangaUserState(
    favoriteAt: Instant?,
    notes: String,
    readerFlags: Long,
    chapterFlags: Long,
    rowVersion: Long,
): MangaUserState = MangaUserState(favoriteAt, notes, readerFlags, chapterFlags, rowVersion)
