package com.bacabareng.app.source

import bacabareng.domain.extension.model.ContentWarning
import bacabareng.domain.source.service.SourceContentWarnings
import bacabareng.source.local.LocalSource
import com.bacabareng.app.extension.ExtensionManager
import com.bacabareng.app.source.bundled.BundledSources
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn

/**
 * Live content warnings for every listed source (F01, Agent 12 B1).
 *
 * Bundled sources carry their warning on the source class itself, and
 * loaded extensions carry theirs from the apk manifest metadata — both
 * are read here on every call, so the map is fresh even when the source
 * list itself is stale within a session. The local source has no
 * warning by nature and is always SAFE. A source id missing from the
 * map is treated as disallowed by the caller.
 */
@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class AppSourceContentWarnings(
    private val extensionManager: ExtensionManager,
) : SourceContentWarnings {

    override suspend fun getContentWarnings(): Map<Long, ContentWarning> {
        val warnings = BundledSources.all()
            .associate { it.id to it.contentWarning }
            .toMutableMap()
        warnings[LocalSource.ID] = ContentWarning.SAFE
        extensionManager.getLoadedExtensions().forEach { extension ->
            extension.sources.forEach { source ->
                warnings[source.id] = extension.contentWarning
            }
        }
        return warnings
    }
}
