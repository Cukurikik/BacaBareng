package bacabareng.domain.provider

import bacabareng.domain.media.ExternalId
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/** Regular episodes count toward progress; specials never do (§6.4). */
enum class EpisodeKind {
    REGULAR,
    SPECIAL,
}

/** One episode as reported by a provider. [airDate] is null when the provider gives no usable instant. */
@Serializable
data class EpisodeInfo(
    val externalId: ExternalId,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val title: String? = null,
    val synopsis: String? = null,
    val airDate: Instant? = null,
    val runtimeMinutes: Int? = null,
    val imageUrl: String? = null,
    val kind: EpisodeKind = EpisodeKind.REGULAR,
)
