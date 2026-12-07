package bacabareng.data.track

import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.async.coroutines.awaitAsOne
import app.cash.sqldelight.async.coroutines.awaitAsOneOrNull
import bacabareng.data.Database
import bacabareng.data.subscribeToList
import bacabareng.data.sync.SyncOutboxPayload
import bacabareng.data.sync.SyncOutboxWriter
import bacabareng.domain.track.model.Track
import bacabareng.domain.track.repository.TrackRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.Flow
import kotlin.time.Clock
import kotlin.time.Instant

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class TrackRepositoryImpl(
    private val database: Database,
    private val writer: SyncOutboxWriter,
) : TrackRepository {

    override suspend fun getTrackById(id: Long): Track? {
        return database.manga_trackQueries
            .getTrackById(id, TrackMapper::mapTrack)
            .awaitAsOneOrNull()
    }

    override suspend fun getTracksByMangaId(mangaId: Long): List<Track> {
        return database.manga_trackQueries
            .getTracksByMangaId(mangaId, TrackMapper::mapTrack)
            .awaitAsList()
    }

    override suspend fun getTracksByMangaIds(mangaIds: List<Long>): Map<Long, List<Track>> {
        return database.manga_trackQueries
            .getTracksByMangaIds(mangaIds, TrackMapper::mapTrack)
            .awaitAsList()
            .groupBy { it.mangaId }
    }

    override suspend fun getTracks(): List<Track> {
        return database.manga_trackQueries
            .getTracks(TrackMapper::mapTrack)
            .awaitAsList()
    }

    override fun getTracksAsFlow(): Flow<List<Track>> {
        return database.manga_trackQueries
            .getTracks(TrackMapper::mapTrack)
            .subscribeToList()
    }

    override fun getTracksByMangaIdAsFlow(mangaId: Long): Flow<List<Track>> {
        return database.manga_trackQueries
            .getTracksByMangaId(mangaId, TrackMapper::mapTrack)
            .subscribeToList()
    }

    override suspend fun delete(mangaId: Long, trackerId: Long) {
        database.manga_trackQueries.delete(
            mangaId = mangaId,
            trackerId = trackerId,
        )
    }

    override suspend fun upsert(track: Track) {
        upsertValues(track)
    }

    override suspend fun upsertAll(tracks: List<Track>) {
        upsertValues(*tracks.toTypedArray())
    }

    private suspend fun upsertValues(vararg tracks: Track) {
        database.transaction {
            tracks.forEach { mangaTrack ->
                val now = Clock.System.now()
                // The upsert overwrites every user-state field, so an
                // identical re-upsert is a no-op (m5): skip the write and
                // the outbox row instead of minting a phantom op.
                val current = database.manga_trackQueries.getByMangaAndTracker(
                    mangaTrack.mangaId,
                    mangaTrack.trackerId,
                    ::mapTrackUserState,
                ).awaitAsOneOrNull()
                if (current != null && current.sameAs(mangaTrack)) return@forEach
                database.manga_trackQueries.upsert(
                    mangaId = mangaTrack.mangaId,
                    trackerId = mangaTrack.trackerId,
                    remoteId = mangaTrack.remoteId,
                    libraryId = mangaTrack.libraryId,
                    title = mangaTrack.title,
                    lastChapterRead = mangaTrack.lastChapterRead,
                    totalChapters = mangaTrack.totalChapters,
                    status = mangaTrack.status,
                    score = mangaTrack.score,
                    remoteUrl = mangaTrack.remoteUrl,
                    startDate = mangaTrack.startDate,
                    finishDate = mangaTrack.finishDate,
                    private = mangaTrack.private,
                    updatedAt = now,
                    updatedBy = writer.deviceId,
                )
                val stored = database.manga_trackQueries.getByMangaAndTracker(
                    mangaTrack.mangaId,
                    mangaTrack.trackerId,
                    ::mapTrackUserState,
                ).awaitAsOne()
                writer.record(
                    entityKind = "manga_track",
                    // The surrogate row id: op_ids only need to be unique
                    // per writing device. The receiver resolves the row by
                    // the natural key (manga_id, tracker_id) in the payload.
                    entityId = stored.id,
                    opType = "upsert",
                    // The upsert is full-state, so the payload carries the
                    // full post-state, key first, nulls included.
                    payloadJson = SyncOutboxPayload.mangaTrack(
                        mangaId = mangaTrack.mangaId,
                        trackerId = mangaTrack.trackerId,
                        remoteId = mangaTrack.remoteId,
                        remoteUrl = mangaTrack.remoteUrl,
                        libraryId = mangaTrack.libraryId,
                        title = mangaTrack.title,
                        lastChapterRead = mangaTrack.lastChapterRead,
                        totalChapters = mangaTrack.totalChapters,
                        status = mangaTrack.status,
                        score = mangaTrack.score,
                        startDate = mangaTrack.startDate,
                        finishDate = mangaTrack.finishDate,
                        private = mangaTrack.private,
                    ),
                    newRowVersion = stored.rowVersion,
                    now = now,
                )
            }
        }
    }
}

private data class TrackUserState(
    val id: Long,
    val remoteId: Long,
    val remoteUrl: String,
    val libraryId: Long?,
    val title: String,
    val lastChapterRead: Double,
    val totalChapters: Long,
    val status: Long,
    val score: Double,
    val startDate: Instant?,
    val finishDate: Instant?,
    val private: Boolean,
    val rowVersion: Long,
) {
    fun sameAs(track: Track): Boolean {
        return remoteId == track.remoteId &&
            remoteUrl == track.remoteUrl &&
            libraryId == track.libraryId &&
            title == track.title &&
            lastChapterRead == track.lastChapterRead &&
            totalChapters == track.totalChapters &&
            status == track.status &&
            score == track.score &&
            startDate == track.startDate &&
            finishDate == track.finishDate &&
            private == track.private
    }
}

private fun mapTrackUserState(
    id: Long,
    remoteId: Long,
    remoteUrl: String,
    libraryId: Long?,
    title: String,
    lastChapterRead: Double,
    totalChapters: Long,
    status: Long,
    score: Double,
    startDate: Instant?,
    finishDate: Instant?,
    private: Boolean,
    rowVersion: Long,
): TrackUserState = TrackUserState(
    id,
    remoteId,
    remoteUrl,
    libraryId,
    title,
    lastChapterRead,
    totalChapters,
    status,
    score,
    startDate,
    finishDate,
    private,
    rowVersion,
)
