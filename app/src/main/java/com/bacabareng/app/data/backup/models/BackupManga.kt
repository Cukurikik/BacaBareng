package com.bacabareng.app.data.backup.models

import bacabareng.core.common.extensions.JsonObjectEmptyBytes
import bacabareng.core.common.extensions.toInstantOrNull
import bacabareng.core.common.extensions.toJsonObject
import bacabareng.domain.manga.model.Manga
import com.bacabareng.app.source.model.UpdateStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import kotlin.time.Instant

@Suppress("DEPRECATION")
@Serializable
class BackupManga(
    // in 1.x some of these values have different names
    @ProtoNumber(1) var source: Long,
    // url is called key in 1.x
    @ProtoNumber(2) var url: String,
    @ProtoNumber(3) var title: String = "",
    @ProtoNumber(4) var artist: String? = null,
    @ProtoNumber(5) var author: String? = null,
    @ProtoNumber(6) var description: String? = null,
    @ProtoNumber(7) var genre: List<String> = emptyList(),
    @ProtoNumber(8) var status: Int = 0,
    // thumbnailUrl is called cover in 1.x
    @ProtoNumber(9) var thumbnailUrl: String? = null,
    // @ProtoNumber(10) val customCover: String = "", 1.x value, not used in 0.x
    // @ProtoNumber(11) val lastUpdate: Long = 0, 1.x value, not used in 0.x
    // @ProtoNumber(12) val lastInit: Long = 0, 1.x value, not used in 0.x
    @ProtoNumber(13) var dateAdded: Long = 0,
    @ProtoNumber(14) var viewer: Int = 0, // Replaced by viewer_flags
    // @ProtoNumber(15) val flags: Int = 0, 1.x value, not used in 0.x
    @ProtoNumber(16) var chapters: List<BackupChapter> = emptyList(),
    @ProtoNumber(17) var categories: List<Long> = emptyList(),
    @ProtoNumber(18) var tracking: List<BackupTracking> = emptyList(),
    // Bump by 100 for values that are not saved/implemented in 1.x but are used in 0.x
    @ProtoNumber(100) var favorite: Boolean = true,
    @ProtoNumber(101) var chapterFlags: Int = 0,
    // @ProtoNumber(102) var brokenHistory, legacy history model with non-compliant proto number
    @ProtoNumber(103) var viewer_flags: Int? = null,
    @ProtoNumber(104) var history: List<BackupHistory> = emptyList(),
    @ProtoNumber(105) var updateStrategy: UpdateStrategy = UpdateStrategy.ALWAYS_UPDATE,
    // @ProtoNumber(106) var lastModifiedAt: Long, artifact of the abandoned sync attempt
    @ProtoNumber(107) var favoriteModifiedAt: Long? = null,
    // Bacabareng values start here
    @ProtoNumber(108) var excludedScanlators: List<String> = emptyList(),
    // @ProtoNumber(109) var version: Long, artifact of the abandoned sync attempt
    @ProtoNumber(110) var notes: String = "",
    @ProtoNumber(111) var initialized: Boolean = false,
    @ProtoNumber(112) var memo: ByteArray = JsonObjectEmptyBytes,
    @ProtoNumber(113) var nextUpdate: Long = 0,
    @ProtoNumber(114) var externalIds: List<BackupExternalId> = emptyList(),
    @ProtoNumber(115) var titles: List<BackupMediaTitle> = emptyList(),
) {
    fun getMangaImpl(): Manga {
        return Manga.create().copy(
            url = this@BackupManga.url,
            title = this@BackupManga.title,
            artist = this@BackupManga.artist,
            author = this@BackupManga.author,
            description = this@BackupManga.description,
            genre = this@BackupManga.genre,
            status = this@BackupManga.status.toLong(),
            thumbnailUrl = this@BackupManga.thumbnailUrl,
            source = this@BackupManga.source,
            // For libraries older than dateAdded, the favorite timestamp is the only record of when
            // an entry was added. It was written by a trigger in seconds, unlike dateAdded.
            favoriteAt = if (this@BackupManga.favorite) {
                this@BackupManga.dateAdded.toInstantOrNull()
                    ?: this@BackupManga.favoriteModifiedAt?.let { Instant.fromEpochSeconds(it) }
                    ?: Manga.UNKNOWN_FAVORITE_AT
            } else {
                null
            },
            viewerFlags = (this@BackupManga.viewer_flags ?: this@BackupManga.viewer).toLong(),
            chapterFlags = this@BackupManga.chapterFlags.toLong(),
            updateStrategy = this@BackupManga.updateStrategy,
            notes = this@BackupManga.notes,
            initialized = this@BackupManga.initialized,
            memo = this@BackupManga.memo.toJsonObject(),
            nextUpdate = this@BackupManga.nextUpdate.toInstantOrNull(),
        )
    }

    // Value equality: a plain class has none, and memo is a ByteArray, so a
    // decoded backup would never equal the original without this.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupManga) return false
        return source == other.source &&
            url == other.url &&
            title == other.title &&
            artist == other.artist &&
            author == other.author &&
            description == other.description &&
            genre == other.genre &&
            status == other.status &&
            thumbnailUrl == other.thumbnailUrl &&
            dateAdded == other.dateAdded &&
            viewer == other.viewer &&
            chapters == other.chapters &&
            categories == other.categories &&
            tracking == other.tracking &&
            favorite == other.favorite &&
            chapterFlags == other.chapterFlags &&
            viewer_flags == other.viewer_flags &&
            history == other.history &&
            updateStrategy == other.updateStrategy &&
            favoriteModifiedAt == other.favoriteModifiedAt &&
            excludedScanlators == other.excludedScanlators &&
            notes == other.notes &&
            initialized == other.initialized &&
            memo.contentEquals(other.memo) &&
            nextUpdate == other.nextUpdate &&
            externalIds == other.externalIds &&
            titles == other.titles
    }

    override fun hashCode(): Int {
        var result = source.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + (artist?.hashCode() ?: 0)
        result = 31 * result + (author?.hashCode() ?: 0)
        result = 31 * result + (description?.hashCode() ?: 0)
        result = 31 * result + genre.hashCode()
        result = 31 * result + status
        result = 31 * result + (thumbnailUrl?.hashCode() ?: 0)
        result = 31 * result + dateAdded.hashCode()
        result = 31 * result + viewer
        result = 31 * result + chapters.hashCode()
        result = 31 * result + categories.hashCode()
        result = 31 * result + tracking.hashCode()
        result = 31 * result + favorite.hashCode()
        result = 31 * result + chapterFlags
        result = 31 * result + (viewer_flags?.hashCode() ?: 0)
        result = 31 * result + history.hashCode()
        result = 31 * result + updateStrategy.hashCode()
        result = 31 * result + (favoriteModifiedAt?.hashCode() ?: 0)
        result = 31 * result + excludedScanlators.hashCode()
        result = 31 * result + notes.hashCode()
        result = 31 * result + initialized.hashCode()
        result = 31 * result + memo.contentHashCode()
        result = 31 * result + nextUpdate.hashCode()
        result = 31 * result + externalIds.hashCode()
        result = 31 * result + titles.hashCode()
        return result
    }
}
