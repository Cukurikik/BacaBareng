package com.bacabareng.app.ui.collection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.SmartCollectionRoute
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.app.util.system.toast
import com.bacabareng.presentation.collection.SmartCollectionDeleteDialog
import com.bacabareng.presentation.collection.SmartCollectionEditorDialog
import com.bacabareng.presentation.collection.SmartCollectionsScreen
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SmartCollectionsScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<SmartCollectionsViewModel>()

    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val currentState = state) {
        SmartCollectionsScreenState.Loading -> {
            LoadingScreen()
            return
        }
        is SmartCollectionsScreenState.Success -> {
            SmartCollectionsScreen(
                state = currentState,
                onClickCreate = { viewModel.showDialog(SmartCollectionsDialog.Create) },
                onClickRule = { navigator.push(SmartCollectionRoute(it.id)) },
                onClickEdit = { viewModel.showDialog(SmartCollectionsDialog.Edit(it)) },
                onClickDelete = { viewModel.showDialog(SmartCollectionsDialog.Delete(it)) },
                navigateUp = navigator::pop,
            )

            when (val dialog = currentState.dialog) {
                null -> {}
                SmartCollectionsDialog.Create -> {
                    SmartCollectionEditorDialog(
                        initialName = "",
                        initialDefinition = null,
                        sources = currentState.sources,
                        isEdit = false,
                        onDismissRequest = viewModel::dismissDialog,
                        onSave = viewModel::createCollection,
                    )
                }
                is SmartCollectionsDialog.Edit -> {
                    SmartCollectionEditorDialog(
                        initialName = dialog.rule.name,
                        initialDefinition = CollectionRuleParser.parse(dialog.rule.ruleJson),
                        sources = currentState.sources,
                        isEdit = true,
                        onDismissRequest = viewModel::dismissDialog,
                        onSave = { name, definition ->
                            viewModel.updateCollection(dialog.rule, name, definition)
                        },
                    )
                }
                is SmartCollectionsDialog.Delete -> {
                    SmartCollectionDeleteDialog(
                        rule = dialog.rule,
                        onDismissRequest = viewModel::dismissDialog,
                        onDelete = { viewModel.deleteCollection(dialog.rule.id) },
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            if (event is SmartCollectionsEvent.LocalizedMessage) {
                context.toast(event.stringRes)
            }
        }
    }
}
