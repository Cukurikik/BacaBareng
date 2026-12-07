package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.LocalNavigator
import bacabareng.i18n.MR
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.app.util.system.toast
import com.bacabareng.presentation.anime.AnimeEpisodesNotFoundScreen
import com.bacabareng.presentation.anime.AnimeEpisodesScreen
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AnimeEpisodesScreen(seriesId: Long) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<AnimeEpisodesViewModel, AnimeEpisodesViewModel.Factory> {
        create(seriesId = seriesId)
    }

    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val currentState = state) {
        AnimeEpisodesScreenState.Loading -> {
            LoadingScreen()
            return
        }
        AnimeEpisodesScreenState.NotFound -> {
            AnimeEpisodesNotFoundScreen(navigateUp = navigator::pop)
        }
        is AnimeEpisodesScreenState.Success -> {
            AnimeEpisodesScreen(
                state = currentState,
                onSetFilter = viewModel::setFilter,
                onMarkWatched = { episode, watched -> viewModel.markWatched(episode.id, watched) },
                onRewatch = { episode -> viewModel.rewatch(episode.id) },
                onSetStatus = viewModel::setStatus,
                navigateUp = navigator::pop,
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                AnimeEpisodesEvent.RewatchNotWatched -> {
                    context.toast(MR.strings.anime_episodes_rewatch_not_watched)
                }
                AnimeEpisodesEvent.StatusChangeRefused -> {
                    context.toast(MR.strings.anime_status_change_refused)
                }
            }
        }
    }
}
