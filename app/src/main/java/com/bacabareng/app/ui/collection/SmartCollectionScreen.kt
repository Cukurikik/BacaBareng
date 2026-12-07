package com.bacabareng.app.ui.collection

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.domain.media.model.CollectionRuleParser
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.app.util.system.toast
import com.bacabareng.presentation.collection.SmartCollectionContentsScreen
import com.bacabareng.presentation.collection.SmartCollectionEditorDialog
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun SmartCollectionScreen(ruleId: Long) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<SmartCollectionViewModel, SmartCollectionViewModel.Factory> {
        create(ruleId = ruleId)
    }

    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val currentState = state) {
        SmartCollectionScreenState.Loading -> {
            LoadingScreen()
            return
        }
        SmartCollectionScreenState.NotFound -> {
            // The rule was deleted while this screen was open.
            LaunchedEffect(Unit) {
                navigator.pop()
            }
            return
        }
        is SmartCollectionScreenState.Success -> {
            SmartCollectionContentsScreen(
                state = currentState,
                onClickManga = { navigator.push(MangaRoute(it.manga.id)) },
                onClickEditRule = viewModel::showEditDialog,
                navigateUp = navigator::pop,
            )

            if (currentState.showEditDialog) {
                SmartCollectionEditorDialog(
                    initialName = currentState.rule.name,
                    initialDefinition = CollectionRuleParser.parse(currentState.rule.ruleJson),
                    sources = currentState.sources,
                    isEdit = true,
                    onDismissRequest = viewModel::dismissEditDialog,
                    onSave = viewModel::updateCollection,
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            if (event is SmartCollectionEvent.LocalizedMessage) {
                context.toast(event.stringRes)
            }
        }
    }
}
