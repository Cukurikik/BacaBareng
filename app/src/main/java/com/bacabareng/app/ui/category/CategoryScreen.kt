package com.bacabareng.app.ui.category

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.util.fastMap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.LocalNavigator
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.app.util.system.toast
import com.bacabareng.presentation.category.CategoryScreen
import com.bacabareng.presentation.category.components.CategoryCreateDialog
import com.bacabareng.presentation.category.components.CategoryDeleteDialog
import com.bacabareng.presentation.category.components.CategoryRenameDialog
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun CategoryScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<CategoryViewModel>()

    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state is CategoryScreenState.Loading) {
        LoadingScreen()
        return
    }

    val successState = state as CategoryScreenState.Success

    CategoryScreen(
        state = successState,
        onClickCreate = { viewModel.showDialog(CategoryDialog.Create) },
        onClickRename = { viewModel.showDialog(CategoryDialog.Rename(it)) },
        onClickDelete = { viewModel.showDialog(CategoryDialog.Delete(it)) },
        onChangeOrder = viewModel::changeOrder,
        navigateUp = navigator::pop,
    )

    when (val dialog = successState.dialog) {
        null -> {}
        CategoryDialog.Create -> {
            CategoryCreateDialog(
                onDismissRequest = viewModel::dismissDialog,
                onCreate = viewModel::createCategory,
                categories = successState.categories.fastMap { it.name },
            )
        }
        is CategoryDialog.Rename -> {
            CategoryRenameDialog(
                onDismissRequest = viewModel::dismissDialog,
                onRename = { viewModel.renameCategory(dialog.category, it) },
                categories = successState.categories.fastMap { it.name },
                category = dialog.category.name,
            )
        }
        is CategoryDialog.Delete -> {
            CategoryDeleteDialog(
                onDismissRequest = viewModel::dismissDialog,
                onDelete = { viewModel.deleteCategory(dialog.category.id) },
                category = dialog.category.name,
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            if (event is CategoryEvent.LocalizedMessage) {
                context.toast(event.stringRes)
            }
        }
    }
}
