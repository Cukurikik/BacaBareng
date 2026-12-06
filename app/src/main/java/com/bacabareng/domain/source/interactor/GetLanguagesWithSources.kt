package com.bacabareng.domain.source.interactor

import bacabareng.domain.source.model.Source
import bacabareng.domain.source.repository.SourceRepository
import com.bacabareng.app.util.system.LocaleHelper
import com.bacabareng.domain.source.service.SourcePreferences
import dev.zacsweers.metro.Inject
import java.util.SortedMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

@Inject
class GetLanguagesWithSources(
    private val repository: SourceRepository,
    private val preferences: SourcePreferences,
) {

    fun subscribe(): Flow<SortedMap<String, List<Source>>> {
        return combine(
            preferences.enabledLanguages.changes(),
            preferences.disabledSources.changes(),
            repository.getSources(),
        ) { enabledLanguage, disabledSource, sources ->
            val sortedSources = sources.sortedWith(
                compareBy<Source> { it.id.toString() in disabledSource }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
            )

            sortedSources
                .groupBy { it.lang }
                .toSortedMap(
                    compareBy<String> { it !in enabledLanguage }.then(LocaleHelper.comparator),
                )
        }
    }
}
