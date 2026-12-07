package bacabareng.domain.source.service

import bacabareng.domain.extension.model.ContentWarning

/**
 * Content warnings of the sources the app knows, read live from the
 * registries that own them: the bundled-source registry and the loaded
 * extensions. [GetDiscoverRecommendations] consults this on every call
 * instead of trusting the source list, because that list is only
 * re-filtered when the extension flow emits — a toggle change inside one
 * session leaves a bundled NSFW source listed until the next app start.
 *
 * Every source id the list can contain must be mapped, including the
 * local source (always [ContentWarning.SAFE]: local files carry no
 * warning). Callers treat an id missing from the map as disallowed, so
 * a source whose warning is unknown is never recommended.
 */
interface SourceContentWarnings {

    suspend fun getContentWarnings(): Map<Long, ContentWarning>
}
