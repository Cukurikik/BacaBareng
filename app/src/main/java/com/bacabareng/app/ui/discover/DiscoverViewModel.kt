package com.bacabareng.app.ui.discover

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.recommendation.interactor.GetDiscoverRecommendations
import bacabareng.domain.recommendation.model.DiscoverRecommendation
import bacabareng.domain.recommendation.model.DiscoverResult
import com.bacabareng.domain.source.service.SourcePreferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Smart Discovery (F01). The list is re-read from the local repositories
 * when the screen opens and after the opt-out toggle changes — evaluation
 * on read, the same shape as the anime watchlist screen. Turning Discover
 * off never deletes history or library data; it only hides the section,
 * and turning it back on recomputes the same recommendations.
 */
@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class)
class DiscoverViewModel(
    private val sourcePreferences: SourcePreferences,
    private val getDiscoverRecommendations: GetDiscoverRecommendations,
) : ViewModel() {

    private val loaded = MutableStateFlow<DiscoverScreenState>(DiscoverScreenState.Loading)

    val state: StateFlow<DiscoverScreenState> = loaded.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(),
        DiscoverScreenState.Loading,
    )

    init {
        refresh()
    }

    fun setEnabled(enabled: Boolean) {
        sourcePreferences.discoverEnabled.set(enabled)
        refresh()
    }

    private fun refresh() {
        viewModelScope.launch {
            val result = getDiscoverRecommendations.await(
                enabled = sourcePreferences.discoverEnabled.get(),
                enabledContentWarnings = sourcePreferences.enabledContentWarnings.get(),
            )
            loaded.value = when (result) {
                DiscoverResult.Disabled -> DiscoverScreenState.Disabled
                DiscoverResult.Empty -> DiscoverScreenState.Empty
                is DiscoverResult.Populated -> DiscoverScreenState.Success(
                    recommendations = result.recommendations,
                    fallback = result.fallback,
                )
            }
        }
    }
}

sealed interface DiscoverScreenState {

    @Immutable
    data object Loading : DiscoverScreenState

    @Immutable
    data object Disabled : DiscoverScreenState

    @Immutable
    data object Empty : DiscoverScreenState

    @Immutable
    data class Success(
        val recommendations: List<DiscoverRecommendation>,
        val fallback: Boolean,
    ) : DiscoverScreenState
}
