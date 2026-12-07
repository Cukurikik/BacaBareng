package bacabareng.domain.manga.model

import com.bacabareng.app.source.model.UpdateStrategy
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant

data class MangaRemoteUpdate(
    val id: Long,
    val title: String?,
    val author: String?,
    val artist: String?,
    val description: String?,
    val genre: List<String>?,
    val status: Long,
    val thumbnailUrl: String?,
    val updateStrategy: UpdateStrategy,
    val memo: JsonObject,
    /** False when [memo] is empty: an empty memo must not wipe the stored one. Defaults to false so callers that do not know the memo keep the stored one. */
    val updateMemo: Boolean = false,
    val initialized: Boolean,
    val coverLastModified: Instant?,
)
