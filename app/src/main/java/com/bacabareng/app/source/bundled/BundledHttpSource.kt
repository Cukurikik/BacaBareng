package com.bacabareng.app.source.bundled

import bacabareng.domain.extension.model.ContentWarning
import com.bacabareng.app.network.GET
import com.bacabareng.app.network.awaitSuccess
import com.bacabareng.app.source.online.HttpSource
import com.bacabareng.app.util.asJsoup
import org.jsoup.nodes.Document

/**
 * Base class for sources bundled with the app, registered in
 * [AndroidSourceManager][com.bacabareng.app.source.AndroidSourceManager]
 * alongside LocalSource instead of coming from an extension APK.
 *
 * Parse functions on subclasses are `internal` and take a [Document] so
 * they can be unit-tested with HTML fixtures without network or DI.
 * [fetchDocument] is the only network entry point subclasses should use.
 */
abstract class BundledHttpSource : HttpSource() {

    /**
     * Content warning of this source. Read by AndroidSourceManager to
     * filter bundled sources against `SourcePreferences.enabledContentWarnings`
     * (the adult toggle that already exists), mirroring how extension
     * metadata (`bacabareng.extension.nsfw`) is honoured for extensions.
     */
    open val contentWarning: ContentWarning = ContentWarning.SAFE

    override val isBundled: Boolean = true

    override val supportsLatest: Boolean = true

    protected suspend fun fetchDocument(url: String): Document {
        return client.newCall(GET(url, headers)).awaitSuccess().asJsoup()
    }

    /**
     * Extracts the chapter number from a chapter name, e.g. "Chapter 188"
     * or "Ch. 12.5". Returns 0 when no number is present.
     */
    protected fun parseChapterNumber(name: String): Float {
        return Regex("""(\d+(?:\.\d+)?)""").findAll(name).lastOrNull()?.value?.toFloatOrNull() ?: 0f
    }
}
