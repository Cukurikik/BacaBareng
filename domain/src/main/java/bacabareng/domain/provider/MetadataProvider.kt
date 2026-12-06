package bacabareng.domain.provider

import bacabareng.domain.media.ExternalId
import bacabareng.domain.media.MediaKind

/**
 * Port for a structured metadata provider (TVmaze, TMDB, …). Implementations live in
 * `:app` under `data/provider/<name>`; domain never names a concrete provider (P5).
 */
interface MetadataProvider {

    /** Opaque provider id, e.g. "tvmaze". Matches [ExternalId.provider] for ids this provider resolves. */
    val providerId: String

    /** Media kinds this provider can answer for. Callers check this before calling. */
    val supportedTypes: Set<MediaKind>

    suspend fun searchCatalog(query: String, type: MediaKind, page: Int): ProviderResult<CatalogPage>

    suspend fun getDetails(externalId: ExternalId, type: MediaKind): ProviderResult<MediaDetails>

    suspend fun getEpisodes(externalId: ExternalId, type: MediaKind): ProviderResult<List<EpisodeInfo>>

    suspend fun getSeasonal(year: Int, season: Season, type: MediaKind): ProviderResult<CatalogPage>

    suspend fun getAvailability(externalId: ExternalId, region: String): ProviderResult<AvailabilityInfo>
}
