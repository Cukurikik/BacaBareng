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
)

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
)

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
)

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
)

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
