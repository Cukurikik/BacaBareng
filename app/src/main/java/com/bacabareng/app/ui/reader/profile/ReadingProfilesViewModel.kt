package com.bacabareng.app.ui.reader.profile

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bacabareng.domain.media.interactor.CreateReadingProfile
import bacabareng.domain.media.interactor.DeleteReadingProfile
import bacabareng.domain.media.interactor.GetReadingProfiles
import bacabareng.domain.media.interactor.UpdateReadingProfile
import bacabareng.domain.media.model.ReadingProfile
import bacabareng.domain.media.model.ReadingProfileSettings
import bacabareng.i18n.MR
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
class ReadingProfilesViewModel(
    private val getReadingProfiles: GetReadingProfiles,
    private val createReadingProfile: CreateReadingProfile,
    private val updateReadingProfile: UpdateReadingProfile,
    private val deleteReadingProfile: DeleteReadingProfile,
) : ViewModel() {

    private val _events: Channel<ReadingProfilesEvent> = Channel()
    val events = _events.receiveAsFlow()

    private val dialog = MutableStateFlow<ReadingProfilesDialog?>(null)
    private val profiles = MutableStateFlow<List<ReadingProfile>?>(null)

    val state: StateFlow<ReadingProfilesScreenState> = combine(
        profiles,
        dialog,
    ) { loadedProfiles, dialog ->
        if (loadedProfiles == null) {
            ReadingProfilesScreenState.Loading
        } else {
            ReadingProfilesScreenState.Success(
                profiles = loadedProfiles,
                dialog = dialog,
            )
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), ReadingProfilesScreenState.Loading)

    init {
        refresh()
    }

    fun createProfile(name: String, settings: ReadingProfileSettings) {
        viewModelScope.launch {
            when (createReadingProfile.await(name, settings)) {
                is CreateReadingProfile.Result.Success -> refresh()
                CreateReadingProfile.Result.InvalidName -> _events.send(ReadingProfilesEvent.InvalidName)
                CreateReadingProfile.Result.InvalidSettings -> _events.send(ReadingProfilesEvent.InvalidSettings)
                is CreateReadingProfile.Result.InternalError -> _events.send(ReadingProfilesEvent.InternalError)
            }
        }
    }

    fun updateProfile(profile: ReadingProfile, name: String, settings: ReadingProfileSettings) {
        viewModelScope.launch {
            when (updateReadingProfile.await(profile, name, settings)) {
                is UpdateReadingProfile.Result.Success -> refresh()
                UpdateReadingProfile.Result.InvalidName -> _events.send(ReadingProfilesEvent.InvalidName)
                UpdateReadingProfile.Result.InvalidSettings -> _events.send(ReadingProfilesEvent.InvalidSettings)
                // The profile is already gone; reload the list so the
                // screen shows what actually exists.
                UpdateReadingProfile.Result.NotFound -> refresh()
                is UpdateReadingProfile.Result.InternalError -> _events.send(ReadingProfilesEvent.InternalError)
            }
        }
    }

    fun deleteProfile(profileId: Long) {
        viewModelScope.launch {
            when (deleteReadingProfile.await(profileId)) {
                is DeleteReadingProfile.Result.Success -> refresh()
                // The profile is already gone; reload the list so the
                // screen shows what actually exists.
                DeleteReadingProfile.Result.NotFound -> refresh()
                is DeleteReadingProfile.Result.InternalError -> _events.send(ReadingProfilesEvent.InternalError)
            }
        }
    }

    fun showDialog(dialog: ReadingProfilesDialog) {
        this.dialog.update { dialog }
    }

    fun dismissDialog() {
        dialog.update { null }
    }

    private fun refresh() {
        viewModelScope.launch {
            profiles.value = getReadingProfiles.await()
        }
    }
}

sealed interface ReadingProfilesDialog {
    data object Create : ReadingProfilesDialog
    data class Edit(val profile: ReadingProfile) : ReadingProfilesDialog
    data class Delete(val profile: ReadingProfile) : ReadingProfilesDialog
}

sealed interface ReadingProfilesEvent {
    sealed class LocalizedMessage(val stringRes: StringResource) : ReadingProfilesEvent
    data object InternalError : LocalizedMessage(MR.strings.internal_error)
    data object InvalidName : LocalizedMessage(MR.strings.reading_profile_name_invalid)
    data object InvalidSettings : LocalizedMessage(MR.strings.reading_profile_settings_invalid)
}

sealed interface ReadingProfilesScreenState {

    @Immutable
    data object Loading : ReadingProfilesScreenState

    @Immutable
    data class Success(
        val profiles: List<ReadingProfile>,
        val dialog: ReadingProfilesDialog? = null,
    ) : ReadingProfilesScreenState {

        val isEmpty: Boolean
            get() = profiles.isEmpty()
    }
}
