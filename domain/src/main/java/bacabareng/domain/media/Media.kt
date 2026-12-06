package bacabareng.domain.media

import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Cross-media kind, stored as [code] in the generic tables (§5.2–§5.4). */
@Serializable
enum class MediaKind(val code: String) {
    MANGA("manga"),
    ANIME("anime"),
    DRAMA("drama"),
    ;

    companion object {
        fun fromCode(code: String): MediaKind? = entries.find { it.code == code }
    }
}

/** Identity of one local entity in any of the three media kinds. */
@Serializable
data class MediaId(
    val kind: MediaKind,
    val localId: Long,
)

/** One row of `external_id_mapping` (§3.4, §5.2). */
@Serializable
data class ExternalId(
    val provider: String,
    val externalId: String,
    val confidence: Double = 1.0,
    val provenance: String? = null,
    val verifiedAt: Instant? = null,
)

/** Canonical local watch status (§4.5). Separate from per-tracker native status. */
@Serializable
enum class WatchStatus(val value: Int) {
    NONE(0),
    WATCHING(1),
    COMPLETED(2),
    ON_HOLD(3),
    DROPPED(4),
    PLAN_TO_WATCH(5),
    ;

    companion object {
        fun fromValue(value: Int): WatchStatus = entries.find { it.value == value } ?: NONE
    }
}

/** Light cross-media reference for search results and the timeline. */
@Serializable
data class MediaItem(
    val id: MediaId,
    val title: String,
    val normalizedTitle: String?,
    val favoriteAt: Instant?,
)
