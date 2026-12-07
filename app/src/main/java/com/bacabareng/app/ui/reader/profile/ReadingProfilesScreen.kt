package com.bacabareng.app.ui.reader.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.LocalNavigator
import bacabareng.domain.media.model.ReadingProfileSettingsParser
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.app.util.system.toast
import com.bacabareng.presentation.profile.ReadingProfileDeleteDialog
import com.bacabareng.presentation.profile.ReadingProfileEditorDialog
import com.bacabareng.presentation.profile.ReadingProfilesScreen
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun ReadingProfilesScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<ReadingProfilesViewModel>()

    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is ReadingProfilesEvent.LocalizedMessage -> context.toast(event.stringRes)
            }
        }
    }

    if (state is ReadingProfilesScreenState.Loading) {
        LoadingScreen()
        return
    }

    val successState = state as ReadingProfilesScreenState.Success

    ReadingProfilesScreen(
        state = successState,
        onClickCreate = { viewModel.showDialog(ReadingProfilesDialog.Create) },
        onClickEdit = { viewModel.showDialog(ReadingProfilesDialog.Edit(it)) },
        onClickDelete = { viewModel.showDialog(ReadingProfilesDialog.Delete(it)) },
        navigateUp = navigator::pop,
    )

    when (val dialog = successState.dialog) {
        null -> {}
        ReadingProfilesDialog.Create -> {
            ReadingProfileEditorDialog(
                initialName = "",
                initialSettings = null,
                isEdit = false,
                onDismissRequest = viewModel::dismissDialog,
                onSave = viewModel::createProfile,
            )
        }
        is ReadingProfilesDialog.Edit -> {
            ReadingProfileEditorDialog(
                initialName = dialog.profile.name,
                initialSettings = ReadingProfileSettingsParser.parse(dialog.profile.settingsJson),
                isEdit = true,
                onDismissRequest = viewModel::dismissDialog,
                onSave = { name, settings -> viewModel.updateProfile(dialog.profile, name, settings) },
            )
        }
        is ReadingProfilesDialog.Delete -> {
            ReadingProfileDeleteDialog(
                profile = dialog.profile,
                onDismissRequest = viewModel::dismissDialog,
                onDelete = { viewModel.deleteProfile(dialog.profile.id) },
            )
        }
    }
}
