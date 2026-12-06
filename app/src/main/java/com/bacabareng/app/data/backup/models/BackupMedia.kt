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
)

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
)
