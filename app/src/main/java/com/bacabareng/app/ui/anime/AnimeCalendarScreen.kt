package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.AnimeDetailRoute
import bacabareng.core.navigation.LocalNavigator
import bacabareng.i18n.MR
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.presentation.anime.AnimeCalendarScreen
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun AnimeCalendarScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<AnimeCalendarViewModel>()

    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val currentState = state) {
        AnimeCalendarScreenState.Loading -> {
            LoadingScreen()
            return
        }
        is AnimeCalendarScreenState.Success -> {
            AnimeCalendarScreen(
                state = currentState,
                onPreviousWeek = viewModel::prevWeek,
                onNextWeek = viewModel::nextWeek,
                onGoToCurrentWeek = viewModel::goToCurrentWeek,
                onOpenSeries = { seriesId -> navigator.push(AnimeDetailRoute(seriesId)) },
                navigateUp = navigator::pop,
                title = stringResource(MR.strings.anime_calendar),
                previousWeekLabel = stringResource(MR.strings.anime_calendar_previous_week),
                nextWeekLabel = stringResource(MR.strings.anime_calendar_next_week),
                currentWeekLabel = stringResource(MR.strings.anime_calendar_current_week),
                undatedTitle = stringResource(MR.strings.anime_calendar_undated),
                emptyText = stringResource(MR.strings.anime_calendar_empty),
            )
        }
    }
}
