package com.bacabareng.app.data.track.mangaupdates.dto

import com.bacabareng.app.data.database.models.Track
import com.bacabareng.app.data.track.mangaupdates.MangaUpdates.Companion.READING_LIST
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MUListItem(
    val series: MUSeries? = null,
    @SerialName("list_id")
    val listId: Long? = null,
    val status: MUStatus? = null,
    val priority: Int? = null,
) {
    @IgnorableReturnValue
    fun copyTo(track: Track): Track {
        return track.apply {
            this.status = listId ?: READING_LIST
            this.last_chapter_read = this@MUListItem.status?.chapter?.toDouble() ?: 0.0
        }
    }
}
