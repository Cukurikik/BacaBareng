package com.bacabareng.app.ui.collection

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.collection.interactor.GetSmartCollectionContents
import bacabareng.domain.collection.interactor.GetSmartCollections
import bacabareng.domain.collection.interactor.UpdateSmartCollection
import bacabareng.domain.collection.model.SmartCollectionContents
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.source.model.Source
import bacabareng.i18n.MR
import com.bacabareng.domain.source.interactor.GetEnabledSources
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Assisted
import dev.zacsweers.metro.AssistedFactory
import dev.zacsweers.metro.AssistedInject
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactoryKey
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.WhileSubscribed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

@AssistedInject
class SmartCollectionViewModel(
    @Assisted private val ruleId: Long,
    private val getSmartCollections: GetSmartCollections,
    private val getSmartCollectionContents: GetSmartCollectionContents,
    private val updateSmartCollection: UpdateSmartCollection,
    private val getEnabledSources: GetEnabledSources,
) : ViewModel() {

    @AssistedFactory
    @ManualViewModelAssistedFactoryKey
    @ContributesIntoMap(AppScope::class)
    interface Factory : ManualViewModelAssistedFactory {
        fun create(ruleId: Long): SmartCollectionViewModel
    }

    private val _events: Channel<SmartCollectionEvent> = Channel()
    val events = _events.receiveAsFlow()

    private val dialog = MutableStateFlow(false)
    private val loaded = MutableStateFlow<Loaded?>(null)

    val state: StateFlow<SmartCollectionScreenState> = combine(
        loaded,
        dialog,
        getEnabledSources.subscribe(),
    ) { loaded, showEditDialog, sources ->
        when {
            loaded == null -> SmartCollectionScreenState.Loading
            loaded.rule == null -> SmartCollectionScreenState.NotFound
            else -> SmartCollectionScreenState.Success(
                rule = loaded.rule,
                contents = loaded.contents,
                sources = sources,
                showEditDialog = showEditDialog,
            )
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), SmartCollectionScreenState.Loading)

    init {
        refresh()
    }

    fun updateCollection(name: String, definition: CollectionRuleDefinition) {
        val rule = loaded.value?.rule ?: return
        viewModelScope.launch {
            when (updateSmartCollection.await(rule, name, definition.toJson())) {
                is UpdateSmartCollection.Result.Success -> refresh()
                UpdateSmartCollection.Result.InvalidName,
                UpdateSmartCollection.Result.InvalidRule,
                -> _events.send(SmartCollectionEvent.InvalidRule)
                is UpdateSmartCollection.Result.InternalError -> _events.send(SmartCollectionEvent.InternalError)
            }
        }
    }

    fun showEditDialog() {
        dialog.update { true }
    }

    fun dismissEditDialog() {
        dialog.update { false }
    }

    // The live contents subscription, replaced whenever the rule is
    // reloaded or edited, so a library change re-evaluates the contents
    // while this screen is open (F03 M2) instead of only on open.
    private var contentsJob: Job? = null

    private fun refresh() {
        viewModelScope.launch {
            val rule = getSmartCollections.awaitRule(ruleId)
            contentsJob?.cancel()
            if (rule == null) {
                contentsJob = null
                loaded.value = Loaded(null, SmartCollectionContents.Empty)
            } else {
                contentsJob = viewModelScope.launch {
                    getSmartCollectionContents.subscribe(rule).collect { contents ->
                        loaded.value = Loaded(rule, contents)
                    }
                }
            }
        }
    }

    private data class Loaded(
        val rule: CollectionRule?,
        val contents: SmartCollectionContents,
    )
}

sealed interface SmartCollectionEvent {
    sealed class LocalizedMessage(val stringRes: StringResource) : SmartCollectionEvent
    data object InternalError : LocalizedMessage(MR.strings.internal_error)
    data object InvalidRule : LocalizedMessage(MR.strings.smart_collection_rule_invalid_short)
}

sealed interface SmartCollectionScreenState {

    @Immutable
    data object Loading : SmartCollectionScreenState

    @Immutable
    data object NotFound : SmartCollectionScreenState

    @Immutable
    data class Success(
        val rule: CollectionRule,
        val contents: SmartCollectionContents,
        val sources: List<Source>,
        val showEditDialog: Boolean = false,
    ) : SmartCollectionScreenState
}
