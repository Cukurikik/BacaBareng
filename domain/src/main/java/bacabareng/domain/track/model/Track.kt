package bacabareng.domain.track.model

import kotlin.time.Instant
import kotlinx.serialization.Serializable

@Serializable
data class Track(
    val id: Long,
    val mangaId: Long,
    val trackerId: Long,
    val remoteId: Long,
    val libraryId: Long?,
    val title: String,
    val lastChapterRead: Double,
    val totalChapters: Long,
    val status: Long,
    val score: Double,
    val remoteUrl: String,
    val startDate: Instant?,
    val finishDate: Instant?,
    val private: Boolean,
)
