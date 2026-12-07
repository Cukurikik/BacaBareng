package com.bacabareng.app.ui.anime

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.AnimeDetailRoute
import bacabareng.core.navigation.AnimeEpisodesRoute
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.i18n.MR
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.app.util.system.toast
import com.bacabareng.presentation.anime.AnimeDetailScreen
import com.bacabareng.presentation.anime.AnimeEpisodesNotFoundScreen
import dev.zacsweers.metrox.viewmodel.assistedMetroViewModel
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AnimeDetailScreen(seriesId: Long) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val viewModel = assistedMetroViewModel<AnimeDetailViewModel, AnimeDetailViewModel.Factory> {
        create(seriesId = seriesId)
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val linkDialogState by viewModel.linkDialogState.collectAsStateWithLifecycle()

    when (val currentState = state) {
        AnimeDetailScreenState.Loading -> {
            LoadingScreen()
            return
        }
        AnimeDetailScreenState.NotFound -> {
            AnimeEpisodesNotFoundScreen(navigateUp = navigator::pop)
        }
        is AnimeDetailScreenState.Success -> {
            AnimeDetailScreen(
                state = currentState,
                linkDialogState = linkDialogState,
                onOpenEpisodes = { navigator.push(AnimeEpisodesRoute(seriesId)) },
                onLinkManga = viewModel::openLinkDialog,
                onLinkDialogDismiss = viewModel::dismissLinkDialog,
                onSelectLinkCandidate = viewModel::selectLinkCandidate,
                onConfirmLink = viewModel::confirmLink,
                onClickLinkedManga = { linked -> navigator.push(MangaRoute(linked.id)) },
                navigateUp = navigator::pop,
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is AnimeDetailEvent.OpenSeries -> {
                    navigator.push(AnimeDetailRoute(event.seriesId))
                }
                AnimeDetailEvent.LinkFailed -> {
                    context.toast(MR.strings.anime_detail_link_failed)
                }
            }
        }
    }
}
