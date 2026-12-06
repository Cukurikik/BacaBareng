package bacabareng.domain.chapter.model

import kotlin.time.Instant
import kotlinx.serialization.json.JsonObject

data class ChapterRemoteUpdate(
    val id: Long,
    val name: String,
    val scanlator: String?,
    val chapterNumber: Double,
    val dateUpload: Instant?,
    val sourceOrder: Long,
    val memo: JsonObject,
)
