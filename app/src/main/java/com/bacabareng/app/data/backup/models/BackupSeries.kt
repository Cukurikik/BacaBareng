package com.bacabareng.app.data.backup.models

import bacabareng.core.common.extensions.JsonObjectEmptyBytes
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/**
 * Backup model for one `anime_series` + its seasons, episodes and tracks
 * (§6.2, top-level field 107). Numbering is per-message from 1.
 */
@Serializable
data class BackupAnimeSeries(
    @ProtoNumber(1) var provider: String = "",
    @ProtoNumber(2) var remoteId: String = "",
    @ProtoNumber(3) var title: String = "",
    @ProtoNumber(4) var synopsis: String? = null,
    @ProtoNumber(5) var status: Int = 0,
    @ProtoNumber(6) var format: Int = 0,
    @ProtoNumber(7) var startDate: Long? = null,
    @ProtoNumber(8) var endDate: Long? = null,
    @ProtoNumber(9) var cover: String? = null,
    @ProtoNumber(10) var banner: String? = null,
    @ProtoNumber(11) var episodeCount: Int? = null,
    @ProtoNumber(12) var durationMin: Int? = null,
    @ProtoNumber(13) var studios: List<String> = emptyList(),
    @ProtoNumber(14) var favoriteAt: Long? = null,
    @ProtoNumber(15) var userStatus: Int = 0,
    @ProtoNumber(16) var userScore: Double? = null,
    @ProtoNumber(17) var notes: String = "",
    @ProtoNumber(18) var seasons: List<BackupAnimeSeason> = emptyList(),
    @ProtoNumber(19) var tracking: List<BackupSeriesTrack> = emptyList(),
    @ProtoNumber(20) var externalIds: List<BackupExternalId> = emptyList(),
    @ProtoNumber(21) var titles: List<BackupMediaTitle> = emptyList(),
    @ProtoNumber(22) var memo: ByteArray = JsonObjectEmptyBytes,
    @ProtoNumber(23) var nextAiring: Long? = null,
    @ProtoNumber(24) var notifyAiring: Boolean = false,
    @ProtoNumber(25) var rewatchCount: Int = 0,
    @ProtoNumber(26) var genres: List<String> = emptyList(),
) {
    // Generated equals() compares the ByteArray memo by reference, so a
    // decoded backup would never equal the original.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupAnimeSeries) return false
        return provider == other.provider &&
            remoteId == other.remoteId &&
            title == other.title &&
            synopsis == other.synopsis &&
            status == other.status &&
            format == other.format &&
            startDate == other.startDate &&
            endDate == other.endDate &&
            cover == other.cover &&
            banner == other.banner &&
            episodeCount == other.episodeCount &&
            durationMin == other.durationMin &&
            studios == other.studios &&
            favoriteAt == other.favoriteAt &&
            userStatus == other.userStatus &&
            userScore == other.userScore &&
            notes == other.notes &&
            seasons == other.seasons &&
            tracking == other.tracking &&
            externalIds == other.externalIds &&
            titles == other.titles &&
            memo.contentEquals(other.memo) &&
            nextAiring == other.nextAiring &&
            notifyAiring == other.notifyAiring &&
            rewatchCount == other.rewatchCount &&
            genres == other.genres
    }

    override fun hashCode(): Int {
        var result = provider.hashCode()
        result = 31 * result + remoteId.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + (synopsis?.hashCode() ?: 0)
        result = 31 * result + status
        result = 31 * result + format
        result = 31 * result + (startDate?.hashCode() ?: 0)
        result = 31 * result + (endDate?.hashCode() ?: 0)
        result = 31 * result + (cover?.hashCode() ?: 0)
        result = 31 * result + (banner?.hashCode() ?: 0)
        result = 31 * result + (episodeCount?.hashCode() ?: 0)
        result = 31 * result + (durationMin?.hashCode() ?: 0)
        result = 31 * result + studios.hashCode()
        result = 31 * result + (favoriteAt?.hashCode() ?: 0)
        result = 31 * result + userStatus
        result = 31 * result + (userScore?.hashCode() ?: 0)
        result = 31 * result + notes.hashCode()
        result = 31 * result + seasons.hashCode()
        result = 31 * result + tracking.hashCode()
        result = 31 * result + externalIds.hashCode()
        result = 31 * result + titles.hashCode()
        result = 31 * result + memo.contentHashCode()
        result = 31 * result + (nextAiring?.hashCode() ?: 0)
        result = 31 * result + notifyAiring.hashCode()
        result = 31 * result + rewatchCount
        result = 31 * result + genres.hashCode()
        return result
    }
}

/**
 * Backup model for one `drama_show` + its seasons, episodes and tracks
 * (§6.2, top-level field 108). Field 6 is the show type; drama-only
 * fields are 26–28.
 */
@Serializable
data class BackupDramaShow(
    @ProtoNumber(1) var provider: String = "",
    @ProtoNumber(2) var remoteId: String = "",
    @ProtoNumber(3) var title: String = "",
    @ProtoNumber(4) var synopsis: String? = null,
    @ProtoNumber(5) var status: Int = 0,
    @ProtoNumber(6) var showType: String? = null,
    @ProtoNumber(7) var startDate: Long? = null,
    @ProtoNumber(8) var endDate: Long? = null,
    @ProtoNumber(9) var cover: String? = null,
    @ProtoNumber(10) var banner: String? = null,
    @ProtoNumber(11) var episodeCount: Int? = null,
    @ProtoNumber(12) var durationMin: Int? = null,
    @ProtoNumber(13) var studios: List<String> = emptyList(),
    @ProtoNumber(14) var favoriteAt: Long? = null,
    @ProtoNumber(15) var userStatus: Int = 0,
    @ProtoNumber(16) var userScore: Double? = null,
    @ProtoNumber(17) var notes: String = "",
    @ProtoNumber(18) var seasons: List<BackupDramaSeason> = emptyList(),
    @ProtoNumber(19) var tracking: List<BackupSeriesTrack> = emptyList(),
    @ProtoNumber(20) var externalIds: List<BackupExternalId> = emptyList(),
    @ProtoNumber(21) var titles: List<BackupMediaTitle> = emptyList(),
    @ProtoNumber(22) var memo: ByteArray = JsonObjectEmptyBytes,
    @ProtoNumber(23) var nextAiring: Long? = null,
    @ProtoNumber(24) var notifyAiring: Boolean = false,
    @ProtoNumber(25) var rewatchCount: Int = 0,
    @ProtoNumber(26) var country: String? = null,
    @ProtoNumber(27) var network: String? = null,
    @ProtoNumber(28) var originalLanguage: String? = null,
    @ProtoNumber(29) var genres: List<String> = emptyList(),
) {
    // Generated equals() compares the ByteArray memo by reference, so a
    // decoded backup would never equal the original.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupDramaShow) return false
        return provider == other.provider &&
            remoteId == other.remoteId &&
            title == other.title &&
            synopsis == other.synopsis &&
            status == other.status &&
            showType == other.showType &&
            startDate == other.startDate &&
            endDate == other.endDate &&
            cover == other.cover &&
            banner == other.banner &&
            episodeCount == other.episodeCount &&
            durationMin == other.durationMin &&
            studios == other.studios &&
            favoriteAt == other.favoriteAt &&
            userStatus == other.userStatus &&
            userScore == other.userScore &&
            notes == other.notes &&
            seasons == other.seasons &&
            tracking == other.tracking &&
            externalIds == other.externalIds &&
            titles == other.titles &&
            memo.contentEquals(other.memo) &&
            nextAiring == other.nextAiring &&
            notifyAiring == other.notifyAiring &&
            rewatchCount == other.rewatchCount &&
            country == other.country &&
            network == other.network &&
            originalLanguage == other.originalLanguage &&
            genres == other.genres
    }

    override fun hashCode(): Int {
        var result = provider.hashCode()
        result = 31 * result + remoteId.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + (synopsis?.hashCode() ?: 0)
        result = 31 * result + status
        result = 31 * result + (showType?.hashCode() ?: 0)
        result = 31 * result + (startDate?.hashCode() ?: 0)
        result = 31 * result + (endDate?.hashCode() ?: 0)
        result = 31 * result + (cover?.hashCode() ?: 0)
        result = 31 * result + (banner?.hashCode() ?: 0)
        result = 31 * result + (episodeCount?.hashCode() ?: 0)
        result = 31 * result + (durationMin?.hashCode() ?: 0)
        result = 31 * result + studios.hashCode()
        result = 31 * result + (favoriteAt?.hashCode() ?: 0)
        result = 31 * result + userStatus
        result = 31 * result + (userScore?.hashCode() ?: 0)
        result = 31 * result + notes.hashCode()
        result = 31 * result + seasons.hashCode()
        result = 31 * result + tracking.hashCode()
        result = 31 * result + externalIds.hashCode()
        result = 31 * result + titles.hashCode()
        result = 31 * result + memo.contentHashCode()
        result = 31 * result + (nextAiring?.hashCode() ?: 0)
        result = 31 * result + notifyAiring.hashCode()
        result = 31 * result + rewatchCount
        result = 31 * result + (country?.hashCode() ?: 0)
        result = 31 * result + (network?.hashCode() ?: 0)
        result = 31 * result + (originalLanguage?.hashCode() ?: 0)
        result = 31 * result + genres.hashCode()
        return result
    }
}

@Serializable
data class BackupDramaSeason(
    @ProtoNumber(1) var seasonNumber: Int? = null,
    @ProtoNumber(2) var kind: String = "regular",
    @ProtoNumber(3) var title: String? = null,
    @ProtoNumber(4) var episodeCount: Int? = null,
    @ProtoNumber(5) var startDate: Long? = null,
    @ProtoNumber(6) var endDate: Long? = null,
    @ProtoNumber(7) var episodes: List<BackupDramaEpisode> = emptyList(),
    @ProtoNumber(8) var memo: ByteArray = JsonObjectEmptyBytes,
) {
    // Generated equals() compares the ByteArray memo by reference, so a
    // decoded backup would never equal the original.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupDramaSeason) return false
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
data class BackupDramaEpisode(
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
    @ProtoNumber(14) var broadcastOrder: Int? = null,
) {
    // Generated equals() compares the ByteArray memo by reference, so a
    // decoded backup would never equal the original.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BackupDramaEpisode) return false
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
            memo.contentEquals(other.memo) &&
            broadcastOrder == other.broadcastOrder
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
        result = 31 * result + (broadcastOrder?.hashCode() ?: 0)
        return result
    }
}

/** One `collection_rule` (§6.2, top-level field 109). */
@Serializable
data class BackupCollectionRule(
    @ProtoNumber(1) var name: String = "",
    @ProtoNumber(2) var mediaKind: String = "all",
    @ProtoNumber(3) var ruleJson: String = "",
    @ProtoNumber(4) var ruleVersion: Int = 1,
    @ProtoNumber(5) var isDynamic: Boolean = true,
    @ProtoNumber(6) var sortOrder: Int = 0,
    @ProtoNumber(7) var createdAt: Long = 0,
)

/**
 * One `activity_event` (§6.2, top-level field 110). Local ids do not
 * survive a restore, so the stable [identityKey] is stored alongside:
 * `manga:<source>:<url>` or `anime|drama:<provider>:<remoteId>`. The
 * restorer resolves the key to the new local id and skips events it
 * cannot resolve. sync_op_id is kept so a later sync does not
 * re-apply a restored event.
 */
@Serializable
data class BackupActivityEvent(
    @ProtoNumber(1) var eventType: String = "",
    @ProtoNumber(2) var mediaKind: String = "",
    @ProtoNumber(3) var localId: Long = 0,
    @ProtoNumber(4) var detailJson: String? = null,
    @ProtoNumber(5) var occurredAt: Long = 0,
    @ProtoNumber(6) var deviceId: String? = null,
    @ProtoNumber(7) var syncOpId: String? = null,
    @ProtoNumber(8) var identityKey: String = "",
)

/** One assignment of a reading profile to an entity (by stable identity). */
@Serializable
data class BackupProfileAssignment(
    @ProtoNumber(1) var mediaKind: String = "",
    @ProtoNumber(2) var localId: Long = 0,
    @ProtoNumber(3) var identityKey: String = "",
)

/** One `reading_profile` + its assignments (§6.2, top-level field 111). */
@Serializable
data class BackupReadingProfile(
    @ProtoNumber(1) var name: String = "",
    @ProtoNumber(2) var settingsJson: String = "",
    @ProtoNumber(3) var isDefault: Boolean = false,
    @ProtoNumber(4) var createdAt: Long = 0,
    @ProtoNumber(5) var assignments: List<BackupProfileAssignment> = emptyList(),
)
