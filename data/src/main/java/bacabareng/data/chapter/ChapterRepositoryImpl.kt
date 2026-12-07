package bacabareng.data.chapter

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.core.common.util.lang.toLong
import bacabareng.data.Database
import bacabareng.data.subscribeToList
import bacabareng.data.sync.SyncOutboxPayload
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.chapter.model.Chapter
import bacabareng.domain.chapter.model.ChapterRemoteUpdate
import bacabareng.domain.chapter.model.ChapterSummary
import bacabareng.domain.chapter.model.ChapterUpdate
import bacabareng.domain.chapter.repository.ChapterRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class ChapterRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : ChapterRepository {

    override suspend fun update(chapterUpdate: ChapterUpdate) {
        partialUpdate(chapterUpdate)
    }

    override suspend fun updateAll(chapterUpdates: List<ChapterUpdate>) {
        partialUpdate(*chapterUpdates.toTypedArray())
    }

    override suspend fun updateFromRemote(
        removedIds: List<Long>,
        added: List<Chapter>,
        updated: List<ChapterRemoteUpdate>,
    ): List<Chapter> {
        return database.transactionWithResult {
            if (removedIds.isNotEmpty()) {
                database.chapterQueries.removeChaptersWithIds(removedIds)
            }
            val existing = added.map { it.mangaId }
                .distinct()
                .flatMap { mangaId ->
                    database.chapterQueries
                        .getChaptersByMangaId(
                            mangaId = mangaId,
                            applyScanlatorFilter = false.toLong(),
                            mapper = ::mapChapter,
                        )
                        .awaitAsList()
                        .map { mangaId to it.url }
                }
                .toMutableSet()
            val stored = added.filter { existing.add(it.mangaId to it.url) }.map { chapter ->
                val chapterId = database.chapterQueries.insertReturningId(
                    mangaId = chapter.mangaId,
                    remoteUrl = chapter.url,
                    remoteName = chapter.name,
                    remoteScanlator = chapter.scanlator,
                    userRead = chapter.read,
                    userBookmark = chapter.bookmark,
                    userLastPageRead = chapter.lastPageRead,
                    remoteChapterNumber = chapter.chapterNumber,
                    remoteOrder = chapter.sourceOrder,
                    stateDateFetch = chapter.dateFetch,
                    remoteDateUpload = chapter.dateUpload,
                    remoteMemo = chapter.memo,
                )
                    .awaitAsOne()
                chapter.copy(id = chapterId)
            }
            updated.forEach { chapterUpdate ->
                database.chapterQueries.updateRemote(
                    remoteName = chapterUpdate.name,
                    remoteScanlator = chapterUpdate.scanlator,
                    remoteChapterNumber = chapterUpdate.chapterNumber,
                    remoteOrder = chapterUpdate.sourceOrder,
                    remoteDateUpload = chapterUpdate.dateUpload,
                    id = chapterUpdate.id,
                    remoteMemo = chapterUpdate.memo,
                )
            }
            stored
        }
    }

    private suspend fun partialUpdate(vararg chapterUpdates: ChapterUpdate) {
        database.transaction {
            chapterUpdates.forEach { chapterUpdate ->
                val now = Clock.System.now()
                // A write that changes nothing is not a mutation (m5): only
                // the fields that actually differ reach the query, so the
                // query's version bump fires exactly on a change.
                val current = database.chapterQueries.getUserStateById(chapterUpdate.id, ::mapChapterUserState)
                    .awaitAsOneOrNull()
                val readChanged = chapterUpdate.read != null && chapterUpdate.read != current?.read
                val bookmarkChanged = chapterUpdate.bookmark != null && chapterUpdate.bookmark != current?.bookmark
                val pageChanged = chapterUpdate.lastPageRead != null &&
                    chapterUpdate.lastPageRead != current?.lastPageRead
                val userChanged = readChanged || bookmarkChanged || pageChanged
                database.chapterQueries.update(
                    userRead = if (readChanged) chapterUpdate.read else null,
                    userBookmark = if (bookmarkChanged) chapterUpdate.bookmark else null,
                    userLastPageRead = if (pageChanged) chapterUpdate.lastPageRead else null,
                    stateDateFetch = chapterUpdate.dateFetch,
                    id = chapterUpdate.id,
                    updatedAt = now,
                    updatedBy = writer.deviceId,
                )
                if (userChanged && current != null) {
                    writer.record(
                        entityKind = "chapter",
                        entityId = chapterUpdate.id,
                        opType = "upsert",
                        payloadJson = SyncOutboxPayload.chapter(
                            read = if (readChanged) chapterUpdate.read else null,
                            bookmark = if (bookmarkChanged) chapterUpdate.bookmark else null,
                            lastPageRead = if (pageChanged) chapterUpdate.lastPageRead else null,
                        ),
                        newRowVersion = current.rowVersion + 1,
                        now = now,
                    )
                }
            }
        }
    }

    override suspend fun getChapterByMangaId(mangaId: Long, applyScanlatorFilter: Boolean): List<Chapter> {
        return database.chapterQueries
            .getChaptersByMangaId(
                mangaId = mangaId,
                applyScanlatorFilter = applyScanlatorFilter.toLong(),
                mapper = ::mapChapter,
            )
            .awaitAsList()
    }

    override suspend fun getChaptersByMangaIds(mangaIds: List<Long>): Map<Long, List<Chapter>> {
        return database.chapterQueries
            .getChaptersByMangaIds(mangaIds, ::mapChapter)
            .awaitAsList()
            .groupBy { it.mangaId }
    }

    override suspend fun getChapterSummaryByMangaId(mangaId: Long): ChapterSummary {
        return database.chapterQueries
            .getChapterSummaryByMangaId(mangaId) { total, latestChapterNumber ->
                ChapterSummary(chapterCount = total, latestChapterNumber = latestChapterNumber)
            }
            .awaitAsOne()
    }

    override suspend fun getScanlatorsByMangaId(mangaId: Long): List<String> {
        return database.chapterQueries
            .getScanlatorsByMangaId(mangaId) { it.orEmpty() }
            .awaitAsList()
    }

    override fun getScanlatorsByMangaIdAsFlow(mangaId: Long): Flow<List<String>> {
        return database.chapterQueries
            .getScanlatorsByMangaId(mangaId) { it.orEmpty() }
            .subscribeToList()
    }

    override suspend fun getBookmarkedChaptersByMangaId(mangaId: Long): List<Chapter> {
        return database.chapterQueries
            .getBookmarkedChaptersByMangaId(mangaId, ::mapChapter)
            .awaitAsList()
    }

    override suspend fun getChapterById(id: Long): Chapter? {
        return database.chapterQueries
            .getChapterById(id, ::mapChapter)
            .awaitAsOneOrNull()
    }

    override suspend fun getChapterByMangaIdAsFlow(mangaId: Long, applyScanlatorFilter: Boolean): Flow<List<Chapter>> {
        return database.chapterQueries
            .getChaptersByMangaId(
                mangaId = mangaId,
                applyScanlatorFilter = applyScanlatorFilter.toLong(),
                mapper = ::mapChapter,
            )
            .subscribeToList()
    }

    override suspend fun getChapterByUrlAndMangaId(url: String, mangaId: Long): Chapter? {
        return database.chapterQueries
            .getChapterByUrlAndMangaId(mangaId = mangaId, remoteUrl = url, mapper = ::mapChapter)
            .awaitAsOneOrNull()
    }

    private fun mapChapter(
        id: Long,
        mangaId: Long,
        remoteUrl: String,
        remoteName: String,
        remoteScanlator: String?,
        remoteChapterNumber: Double,
        remoteDateUpload: Instant?,
        remoteOrder: Long,
        remoteMemo: JsonObject,
        userRead: Boolean,
        userBookmark: Boolean,
        userLastPageRead: Int,
        stateDateFetch: Instant,
    ): Chapter = Chapter(
        id = id,
        mangaId = mangaId,
        read = userRead,
        bookmark = userBookmark,
        lastPageRead = userLastPageRead,
        dateFetch = stateDateFetch,
        sourceOrder = remoteOrder,
        url = remoteUrl,
        name = remoteName,
        dateUpload = remoteDateUpload,
        chapterNumber = remoteChapterNumber,
        scanlator = remoteScanlator,
        memo = remoteMemo,
    )
}

private data class ChapterUserState(
    val read: Boolean,
    val bookmark: Boolean,
    val lastPageRead: Int,
    val rowVersion: Long,
)

private fun mapChapterUserState(
    read: Boolean,
    bookmark: Boolean,
    lastPageRead: Int,
    rowVersion: Long,
): ChapterUserState = ChapterUserState(read, bookmark, lastPageRead, rowVersion)
