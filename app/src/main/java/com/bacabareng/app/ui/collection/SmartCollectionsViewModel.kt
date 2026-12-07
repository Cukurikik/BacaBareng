package com.bacabareng.app.ui.collection

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.collection.interactor.CreateSmartCollection
import bacabareng.domain.collection.interactor.DeleteSmartCollection
import bacabareng.domain.collection.interactor.GetSmartCollections
import bacabareng.domain.collection.interactor.UpdateSmartCollection
import bacabareng.domain.media.model.CollectionRule
import bacabareng.domain.media.model.CollectionRuleDefinition
import bacabareng.domain.source.model.Source
import bacabareng.i18n.MR
import com.bacabareng.domain.source.interactor.GetEnabledSources
import dev.icerock.moko.resources.StringResource
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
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

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding = binding<ViewModel>())
class SmartCollectionsViewModel(
    private val getSmartCollections: GetSmartCollections,
    private val createSmartCollection: CreateSmartCollection,
    private val updateSmartCollection: UpdateSmartCollection,
    private val deleteSmartCollection: DeleteSmartCollection,
    private val getEnabledSources: GetEnabledSources,
) : ViewModel() {

    private val _events: Channel<SmartCollectionsEvent> = Channel()
    val events = _events.receiveAsFlow()

    private val dialog = MutableStateFlow<SmartCollectionsDialog?>(null)
    private val rules = MutableStateFlow<List<CollectionRule>?>(null)

    val state: StateFlow<SmartCollectionsScreenState> = combine(
        rules,
        dialog,
        getEnabledSources.subscribe(),
    ) { loadedRules, dialog, sources ->
        if (loadedRules == null) {
            SmartCollectionsScreenState.Loading
        } else {
            SmartCollectionsScreenState.Success(
                rules = loadedRules,
                sources = sources,
                dialog = dialog,
            )
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), SmartCollectionsScreenState.Loading)

    init {
        refresh()
    }

    fun createCollection(name: String, definition: CollectionRuleDefinition) {
        viewModelScope.launch {
            when (createSmartCollection.await(name, definition.toJson())) {
                is CreateSmartCollection.Result.Success -> refresh()
                CreateSmartCollection.Result.InvalidName,
                CreateSmartCollection.Result.InvalidRule,
                -> _events.send(SmartCollectionsEvent.InvalidRule)
                is CreateSmartCollection.Result.InternalError -> _events.send(SmartCollectionsEvent.InternalError)
            }
        }
    }

    fun updateCollection(rule: CollectionRule, name: String, definition: CollectionRuleDefinition) {
        viewModelScope.launch {
            when (updateSmartCollection.await(rule, name, definition.toJson())) {
                is UpdateSmartCollection.Result.Success -> refresh()
                UpdateSmartCollection.Result.InvalidName,
                UpdateSmartCollection.Result.InvalidRule,
                -> _events.send(SmartCollectionsEvent.InvalidRule)
                is UpdateSmartCollection.Result.InternalError -> _events.send(SmartCollectionsEvent.InternalError)
            }
        }
    }

    fun deleteCollection(ruleId: Long) {
        viewModelScope.launch {
            when (deleteSmartCollection.await(ruleId)) {
                is DeleteSmartCollection.Result.Success -> refresh()
                is DeleteSmartCollection.Result.InternalError -> _events.send(SmartCollectionsEvent.InternalError)
            }
        }
    }

    fun showDialog(dialog: SmartCollectionsDialog) {
        this.dialog.update { dialog }
    }

    fun dismissDialog() {
        dialog.update { null }
    }

    private fun refresh() {
        viewModelScope.launch {
            rules.value = getSmartCollections.await()
        }
    }
}

sealed interface SmartCollectionsDialog {
    data object Create : SmartCollectionsDialog
    data class Edit(val rule: CollectionRule) : SmartCollectionsDialog
    data class Delete(val rule: CollectionRule) : SmartCollectionsDialog
}

sealed interface SmartCollectionsEvent {
    sealed class LocalizedMessage(val stringRes: StringResource) : SmartCollectionsEvent
    data object InternalError : LocalizedMessage(MR.strings.internal_error)
    data object InvalidRule : LocalizedMessage(MR.strings.smart_collection_rule_invalid_short)
}

sealed interface SmartCollectionsScreenState {

    @Immutable
    data object Loading : SmartCollectionsScreenState

    @Immutable
    data class Success(
        val rules: List<CollectionRule>,
        val sources: List<Source>,
        val dialog: SmartCollectionsDialog? = null,
    ) : SmartCollectionsScreenState {

        val isEmpty: Boolean
            get() = rules.isEmpty()
    }
}
