package com.bacabareng.app.data.backup.models

import bacabareng.core.common.extensions.JsonObjectEmptyBytes
import bacabareng.core.common.extensions.toByteArray
import bacabareng.core.common.extensions.toEpochMillisOrZero
import bacabareng.core.common.extensions.toInstantOrNull
import bacabareng.core.common.extensions.toJsonObject
import bacabareng.domain.chapter.model.Chapter
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber
import kotlin.time.Instant

@Serializable
class BackupChapter(
    // in 1.x some of these values have different names
    // url is called key in 1.x
    @ProtoNumber(1) var url: String,
    @ProtoNumber(2) var name: String,
    @ProtoNumber(3) var scanlator: String? = null,
    @ProtoNumber(4) var read: Boolean = false,
    @ProtoNumber(5) var bookmark: Boolean = false,
    // lastPageRead is called progress in 1.x
    @ProtoNumber(6) var lastPageRead: Long = 0,
    @ProtoNumber(7) var dateFetch: Long = 0,
    @ProtoNumber(8) var dateUpload: Long = 0,
    // chapterNumber is called number is 1.x
    @ProtoNumber(9) var chapterNumber: Float = 0F,
    @ProtoNumber(10) var sourceOrder: Long = 0,
    // @ProtoNumber(11) var lastModifiedAt: Long, artifact of the abandoned sync attempt
    // @ProtoNumber(12) var version: Long, artifact of the abandoned sync attempt
    @ProtoNumber(13) var memo: ByteArray = JsonObjectEmptyBytes,
) {
    fun toChapterImpl(): Chapter {
        return Chapter.create().copy(
            url = this@BackupChapter.url,
            name = this@BackupChapter.name,
            chapterNumber = this@BackupChapter.chapterNumber.toDouble(),
            scanlator = this@BackupChapter.scanlator,
            read = this@BackupChapter.read,
            bookmark = this@BackupChapter.bookmark,
            // Only untrusted source of this value, and a truncating narrow can land negative
            lastPageRead = this@BackupChapter.lastPageRead.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
            dateFetch = Instant.fromEpochMilliseconds(this@BackupChapter.dateFetch),
            dateUpload = this@BackupChapter.dateUpload.toInstantOrNull(),
            sourceOrder = this@BackupChapter.sourceOrder,
            memo = this@BackupChapter.memo.toJsonObject(),
        )
    }

    // Value equality: a plain class has none, and memo is a ByteArray, so a
    // decoded backup would never equal the original without this.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupChapter) return false
        return url == other.url &&
            name == other.name &&
            scanlator == other.scanlator &&
            read == other.read &&
            bookmark == other.bookmark &&
            lastPageRead == other.lastPageRead &&
            dateFetch == other.dateFetch &&
            dateUpload == other.dateUpload &&
            chapterNumber == other.chapterNumber &&
            sourceOrder == other.sourceOrder &&
            memo.contentEquals(other.memo)
    }

    override fun hashCode(): Int {
        var result = url.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + (scanlator?.hashCode() ?: 0)
        result = 31 * result + read.hashCode()
        result = 31 * result + bookmark.hashCode()
        result = 31 * result + lastPageRead.hashCode()
        result = 31 * result + dateFetch.hashCode()
        result = 31 * result + dateUpload.hashCode()
        result = 31 * result + chapterNumber.hashCode()
        result = 31 * result + sourceOrder.hashCode()
        result = 31 * result + memo.contentHashCode()
        return result
    }
}

fun Chapter.toBackupChapter() = BackupChapter(
    url = url,
    name = name,
    chapterNumber = chapterNumber.toFloat(),
    scanlator = scanlator,
    read = read,
    bookmark = bookmark,
    lastPageRead = lastPageRead.toLong(),
    dateFetch = dateFetch.toEpochMilliseconds(),
    dateUpload = dateUpload.toEpochMillisOrZero(),
    sourceOrder = sourceOrder,
    memo = memo.toByteArray(),
)
