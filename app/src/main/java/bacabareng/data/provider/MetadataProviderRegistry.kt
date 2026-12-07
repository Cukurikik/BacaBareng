package bacabareng.data.provider

import bacabareng.data.provider.tmdb.TmdbProvider
import bacabareng.data.provider.tvmaze.TvMazeProvider
import bacabareng.domain.media.MediaKind
import bacabareng.domain.provider.MetadataProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * The metadata providers registered for catalog, details and seasonal lookups.
 *
 * Domain never names a concrete provider (P5): callers ask this registry for a
 * provider by [MediaKind] and only ever see the [MetadataProvider] port.
 * Order matters for [providerFor]: TVmaze stays first for DRAMA (no key,
 * no signup), TMDB second (needs the user's own TMDB credential in the
 * credential store, and answers Unauthorized until it is stored). Callers that need
 * TMDB specifically pick it from [providers] by id instead.
 */
@Inject
@SingleIn(AppScope::class)
class MetadataProviderRegistry(
    private val tvMazeProvider: TvMazeProvider,
    private val tmdbProvider: TmdbProvider,
) {

    val providers: List<MetadataProvider> = listOf(tvMazeProvider, tmdbProvider)

    /** The first registered provider that answers for [type], or null when none does. */
    fun providerFor(type: MediaKind): MetadataProvider? = providers.firstOrNull { type in it.supportedTypes }
}
