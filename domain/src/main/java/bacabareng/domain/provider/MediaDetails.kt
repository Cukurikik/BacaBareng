package bacabareng.domain.provider

import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaKind
import kotlinx.serialization.Serializable
import kotlin.time.Instant

/**
 * Provider-neutral detail record. NULL means unknown (P6) — never a guessed date or value.
 * [providerAttribution] must be shown in the UI wherever these details are displayed.
 */
@Serializable
data class MediaDetails(
    val externalId: ExternalId,
    val kind: MediaKind,
    val title: String,
    val originalTitle: String? = null,
    val synopsis: String? = null,
    val status: String? = null,
    val genres: List<String> = emptyList(),
    val language: String? = null,
    val country: String? = null,
    val network: String? = null,
    val coverUrl: String? = null,
    val rating: Double? = null,
    val firstAirDate: Instant? = null,
    val lastAirDate: Instant? = null,
    val runtimeMinutes: Int? = null,
    val homepageUrl: String? = null,
    val externalIds: Map<String, String> = emptyMap(),
    val providerAttribution: String,
)
