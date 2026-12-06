package com.bacabareng.app.source

import bacabareng.domain.source.model.StubSource
import bacabareng.source.local.isLocal
import com.bacabareng.app.source.online.HttpSource
import com.bacabareng.domain.source.service.SourcePreferences

fun Source.getNameForMangaInfo(preferences: SourcePreferences): String {
    val enabledLanguages = preferences.enabledLanguages.get()
        .filterNot { it in listOf("all", "other") }
    val hasOneActiveLanguages = enabledLanguages.size == 1
    val isInEnabledLanguages = lang in enabledLanguages
    return when {
        // For edge cases where user disables a source they got manga of in their library.
        hasOneActiveLanguages && !isInEnabledLanguages -> displayName
        // Hide the language tag when only one language is used.
        hasOneActiveLanguages && isInEnabledLanguages -> name
        else -> displayName
    }
}

fun Source.isLocalOrStub(): Boolean = isLocal() || this is StubSource

/**
 * The source's name with its language, as [HttpSource.toString] gives it. A source implementing [Source] directly has
 * no such [toString], and the default one changes on every launch, which would move its downloads.
 */
val Source.displayName: String
    get() = if (this is HttpSource || isLocalOrStub()) toString() else "$name (${lang.uppercase()})"
