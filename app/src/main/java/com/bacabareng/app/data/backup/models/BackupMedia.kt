package com.bacabareng.app.data.backup.models

import bacabareng.core.common.extensions.JsonObjectEmptyBytes
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/** One row of `external_id_mapping` (§5.2), backed up with its owner entity. */
@Serializable
data class BackupExternalId(
    @ProtoNumber(1) var provider: String = "",
    @ProtoNumber(2) var externalId: String = "",
    @ProtoNumber(3) var confidence: Double = 1.0,
    @ProtoNumber(4) var provenance: String? = null,
    @ProtoNumber(5) var verifiedAt: Long? = null,
)

/** One row of `media_title` (§5.2), backed up with its owner entity. */
@Serializable
data class BackupMediaTitle(
    @ProtoNumber(1) var title: String = "",
    @ProtoNumber(2) var normalizedTitle: String? = null,
    @ProtoNumber(3) var titleKind: String = "alternative",
)

/** One row of `anime_track` / `drama_track` (§4.2.4). */
@Serializable
data class BackupSeriesTrack(
    @ProtoNumber(1) var trackerId: Long = 0,
    @ProtoNumber(2) var remoteId: Long = 0,
    @ProtoNumber(3) var remoteUrl: String = "",
    @ProtoNumber(4) var libraryId: Long? = null,
    @ProtoNumber(5) var title: String = "",
    @ProtoNumber(6) var status: Int = 0,
    @ProtoNumber(7) var score: Double = 0.0,
    @ProtoNumber(8) var lastEpisodeText: String? = null,
    @ProtoNumber(9) var episodesWatched: Int = 0,
    @ProtoNumber(10) var startDate: Long? = null,
    @ProtoNumber(11) var finishDate: Long? = null,
    @ProtoNumber(12) var private: Boolean = false,
)

@Serializable
data class BackupAnimeSeason(
    @ProtoNumber(1) var seasonNumber: Int? = null,
    @ProtoNumber(2) var kind: String = "regular",
    @ProtoNumber(3) var title: String? = null,
    @ProtoNumber(4) var episodeCount: Int? = null,
    @ProtoNumber(5) var startDate: Long? = null,
    @ProtoNumber(6) var endDate: Long? = null,
    @ProtoNumber(7) var episodes: List<BackupAnimeEpisode> = emptyList(),
    @ProtoNumber(8) var memo: ByteArray = JsonObjectEmptyBytes,
) {
    // Generated equals() compares the ByteArray memo by reference, so a
    // decoded backup would never equal the original.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupAnimeSeason) return false
        return seasonNumber == other.seasonNumber &&
            kind == other.kind &&
            title == other.title &&
            episodeCount == other.episodeCount &&
            startDate == other.startDate &&
            endDate == other.endDate &&
            episodes == other.episodes &&
            memo.contentEquals(other.memo)
    }

    override fun hashCode(): Int {
        var result = (seasonNumber?.hashCode() ?: 0)
        result = 31 * result + kind.hashCode()
        result = 31 * result + (title?.hashCode() ?: 0)
        result = 31 * result + (episodeCount?.hashCode() ?: 0)
        result = 31 * result + (startDate?.hashCode() ?: 0)
        result = 31 * result + (endDate?.hashCode() ?: 0)
        result = 31 * result + episodes.hashCode()
        result = 31 * result + memo.contentHashCode()
        return result
    }
}

@Serializable
data class BackupAnimeEpisode(
    @ProtoNumber(1) var numberText: String = "",
    @ProtoNumber(2) var numberSort: Double? = null,
    @ProtoNumber(3) var absoluteNumber: Int? = null,
    @ProtoNumber(4) var episodeKind: String = "regular",
    @ProtoNumber(5) var title: String? = null,
    @ProtoNumber(6) var synopsis: String? = null,
    @ProtoNumber(7) var airDate: Long? = null,
    @ProtoNumber(8) var durationMin: Int? = null,
    @ProtoNumber(9) var url: String? = null,
    @ProtoNumber(10) var watched: Boolean = false,
    @ProtoNumber(11) var watchedAt: Long? = null,
    @ProtoNumber(12) var rewatchCount: Int = 0,
    @ProtoNumber(13) var memo: ByteArray = JsonObjectEmptyBytes,
) {
    // Generated equals() compares the ByteArray memo by reference, so a
    // decoded backup would never equal the original.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupAnimeEpisode) return false
        return numberText == other.numberText &&
            numberSort == other.numberSort &&
            absoluteNumber == other.absoluteNumber &&
            episodeKind == other.episodeKind &&
            title == other.title &&
            synopsis == other.synopsis &&
            airDate == other.airDate &&
            durationMin == other.durationMin &&
            url == other.url &&
            watched == other.watched &&
            watchedAt == other.watchedAt &&
            rewatchCount == other.rewatchCount &&
            memo.contentEquals(other.memo)
    }

    override fun hashCode(): Int {
        var result = numberText.hashCode()
        result = 31 * result + (numberSort?.hashCode() ?: 0)
        result = 31 * result + (absoluteNumber?.hashCode() ?: 0)
        result = 31 * result + episodeKind.hashCode()
        result = 31 * result + (title?.hashCode() ?: 0)
        result = 31 * result + (synopsis?.hashCode() ?: 0)
        result = 31 * result + (airDate?.hashCode() ?: 0)
        result = 31 * result + (durationMin?.hashCode() ?: 0)
        result = 31 * result + (url?.hashCode() ?: 0)
        result = 31 * result + watched.hashCode()
        result = 31 * result + (watchedAt?.hashCode() ?: 0)
        result = 31 * result + rewatchCount
        result = 31 * result + memo.contentHashCode()
        return result
    }
}
