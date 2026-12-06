package bacabareng.domain.provider

import kotlinx.serialization.Serializable

/** One page of catalog results. Providers without pagination always return [hasNextPage] false. */
@Serializable
data class CatalogPage(
    val items: List<MediaDetails>,
    val hasNextPage: Boolean,
)
