package bacabareng.domain.provider

import bacabareng.domain.media.ExternalId
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * What a provider says about where a title is available. "Metadata exists" is not "legally
 * watchable" (§6.6): only [AvailabilityKind.STREAMING_VERIFIED] means the provider states
 * streaming availability for [region].
 */
enum class AvailabilityKind {
    METADATA_ONLY,
    STREAMING_VERIFIED,
    PURCHASE_VERIFIED,
    UNKNOWN,
}

@Serializable
data class AvailabilityInfo(
    val externalId: ExternalId,
    val region: String,
    val kind: AvailabilityKind,
    val detailUrl: String? = null,
    val fetchedAt: Instant,
)
