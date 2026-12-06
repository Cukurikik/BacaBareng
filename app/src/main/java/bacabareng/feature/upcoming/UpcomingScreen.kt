package bacabareng.feature.upcoming

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import com.bacabareng.presentation.category.visualName
import com.bacabareng.presentation.components.TabbedDialog
import com.bacabareng.presentation.components.TabbedDialogPaddings
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.core.common.preference.TriState
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.SettingsItemsPaddings
import bacabareng.presentation.core.components.TriStateItem
import bacabareng.presentation.core.components.material.padding
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.LoadingScreen
import bacabareng.presentation.core.util.collectAsState

@Composable
fun UpcomingScreen() {
    val navigator = LocalNavigator.current

    val viewModel = metroViewModel<UpcomingViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (state.dialog) {
        is UpcomingViewModel.Dialog.FilterSheet -> {
            UpcomingFilterDialog(
                viewModel = viewModel,
            )
        }

        null -> {}
    }

    UpcomingScreenContent(
        state = state,
        setSelectedYearMonth = viewModel::setSelectedYearMonth,
        onClickUpcoming = { navigator.push(MangaRoute(it.id)) },
        hasActiveFilters = state.hasActiveFilters,
        onClickFilter = viewModel::showFilterDialog,
    )
}

@Composable
private fun ColumnScope.CategoryFilterSheet(
    viewModel: UpcomingViewModel,
) {
    Text(
        stringResource(MR.strings.pref_filter_upcoming_categories_details),
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = SettingsItemsPaddings.Horizontal,
                vertical = SettingsItemsPaddings.Vertical,
            ),
    )

    HorizontalDivider(modifier = Modifier.padding(MaterialTheme.padding.extraSmall))

    val allCategories by viewModel.getCategories.subscribe().collectAsState(initial = emptyList())

    if (allCategories.isEmpty()) {
        LoadingScreen(modifier = Modifier.padding(16.dp))
        return
    }

    val excluded by viewModel.upcomingPreferences.filterExcludedCategories.collectAsState()
    val included by viewModel.upcomingPreferences.filterIncludedCategories.collectAsState()

    val selected = remember {
        allCategories.map { category ->
            when (category.id) {
                in included -> TriState.ENABLED_IS
                in excluded -> TriState.ENABLED_NOT
                else -> TriState.DISABLED
            }
        }.toMutableStateList()
    }

    Column {
        allCategories.fastForEachIndexed { idx, category ->
            val state = selected[idx]
            TriStateItem(
                label = category.visualName,
                state = state,
                onClick = {
                    selected[idx] = state.next()
                    viewModel.cycleCategory(category)
                },
            )
        }
    }
}

@Composable
fun UpcomingFilterDialog(
    viewModel: UpcomingViewModel,
) {
    TabbedDialog(
        onDismissRequest = viewModel::resetDialog,
        tabTitles = listOf(
            stringResource(MR.strings.categories),
        ),
    ) {
        Column(
            modifier = Modifier
                .padding(vertical = TabbedDialogPaddings.Vertical)
                .verticalScroll(rememberScrollState()),
        ) {
            CategoryFilterSheet(viewModel = viewModel)
        }
    }
}
