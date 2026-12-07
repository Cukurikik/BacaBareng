package bacabareng.data.provider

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
 * provider by [MediaKind] and only ever see the [MetadataProvider] port. Only
 * TVmaze is registered for now; a later provider joins as another constructor
 * parameter, the way TrackerManager lists its trackers.
 */
@Inject
@SingleIn(AppScope::class)
class MetadataProviderRegistry(
    private val tvMazeProvider: TvMazeProvider,
) {

    val providers: List<MetadataProvider> = listOf(tvMazeProvider)

    /** The first registered provider that answers for [type], or null when none does. */
    fun providerFor(type: MediaKind): MetadataProvider? = providers.firstOrNull { type in it.supportedTypes }
}
