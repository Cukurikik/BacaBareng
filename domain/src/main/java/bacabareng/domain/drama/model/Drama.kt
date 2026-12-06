package bacabareng.domain.drama.model

import androidx.compose.runtime.Immutable
import bacabareng.domain.media.WatchStatus
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlin.time.Instant
import java.io.Serializable as JavaSerializable

@Serializable
@Immutable
data class DramaShow(
    val id: Long,
    val provider: String,
    val remoteId: String,
    val remoteTitle: String,
    val normalizedTitle: String?,
    val remoteSynopsis: String?,
    val remoteStatus: Int,
    val remoteCountry: String?,
    val remoteShowType: String?,
    val remoteNetwork: String?,
    val remoteOriginalLanguage: String?,
    val remoteStartDate: Instant?,
    val remoteEndDate: Instant?,
    val remoteCover: String?,
    val remoteBanner: String?,
    val remoteEpisodeCount: Int?,
    val remoteDurationMin: Int?,
    val remoteStudios: List<String>?,
    val remoteGenres: List<String>?,
    val remoteMemo: JsonObject,
    val favoriteAt: Instant?,
    val notes: String,
    val status: WatchStatus,
    val score: Double?,
    val startedAt: Instant?,
    val finishedAt: Instant?,
    val rewatchCount: Int,
    val notifyAiring: Boolean,
    val lastUpdate: Instant?,
    val nextAiring: Instant?,
    val initialized: Boolean,
    val updatedAt: Instant?,
    val rowVersion: Long,
    val updatedBy: String?,
) : JavaSerializable {

    val favorite: Boolean
        get() = favoriteAt != null
}

@Serializable
@Immutable
data class DramaSeason(
    val id: Long,
    val seriesId: Long,
    val seasonNumber: Int?,
    val kind: String,
    val remoteTitle: String?,
    val remoteEpisodeCount: Int?,
    val remoteStartDate: Instant?,
    val remoteEndDate: Instant?,
    val remoteMemo: JsonObject,
    val updatedAt: Instant?,
    val rowVersion: Long,
    val updatedBy: String?,
) : JavaSerializable {

    /** True for the implicit single season (§4.3.2a). */
    val isImplicit: Boolean
        get() = seasonNumber == null
}

@Serializable
@Immutable
data class DramaEpisode(
    val id: Long,
    val seriesId: Long,
    val seasonId: Long,
    val numberText: String,
    val numberSort: Double?,
    val absoluteNumber: Int?,
    val broadcastOrder: Int?,
    val episodeKind: String,
    val remoteTitle: String?,
    val remoteSynopsis: String?,
    val airDate: Instant?,
    val durationMin: Int?,
    val remoteUrl: String?,
    val remoteMemo: JsonObject,
    val watched: Boolean,
    val watchedAt: Instant?,
    val rewatchCount: Int,
    val updatedAt: Instant?,
    val rowVersion: Long,
    val updatedBy: String?,
) : JavaSerializable {

    /** Only 'regular' episodes count toward progress and completion (§4.5). */
    val countsTowardProgress: Boolean
        get() = episodeKind == "regular"
}

@Serializable
@Immutable
data class DramaTrack(
    val id: Long,
    val seriesId: Long,
    val trackerId: Long,
    val remoteId: Long,
    val remoteUrl: String,
    val libraryId: Long?,
    val title: String,
    val status: Int,
    val score: Double,
    val lastEpisodeText: String?,
    val episodesWatched: Int,
    val startDate: Instant?,
    val finishDate: Instant?,
    val private: Boolean,
    val updatedAt: Instant?,
    val rowVersion: Long,
    val updatedBy: String?,
) : JavaSerializable
