package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.AnimeEpisodesRoute
import bacabareng.core.navigation.LocalNavigator
import bacabareng.i18n.MR
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.app.util.system.toast
import com.bacabareng.presentation.anime.AnimeWatchlistScreen
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AnimeWatchlistScreen() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<AnimeWatchlistViewModel>()

    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val currentState = state) {
        AnimeWatchlistScreenState.Loading -> {
            LoadingScreen()
            return
        }
        is AnimeWatchlistScreenState.Success -> {
            AnimeWatchlistScreen(
                state = currentState,
                onSetFilter = viewModel::setFilter,
                onSetSort = viewModel::setSort,
                onSetStatus = { series, status -> viewModel.setStatus(series.id, status) },
                onClickSeries = { series -> navigator.push(AnimeEpisodesRoute(series.id)) },
                navigateUp = navigator::pop,
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                AnimeWatchlistEvent.StatusChangeRefused -> {
                    context.toast(MR.strings.anime_status_change_refused)
                }
            }
        }
    }
}
