package com.bacabareng.domain.source.interactor

import dev.zacsweers.metro.Inject
import com.bacabareng.domain.source.service.SourcePreferences
import bacabareng.core.common.preference.getAndSet
import bacabareng.domain.source.model.Source

@Inject
class ToggleSourcePin(
    private val preferences: SourcePreferences,
) {

    fun await(source: Source) {
        val isPinned = source.id.toString() in preferences.pinnedSources.get()
        preferences.pinnedSources.getAndSet { pinned ->
            if (isPinned) pinned.minus("${source.id}") else pinned.plus("${source.id}")
        }
    }
}
