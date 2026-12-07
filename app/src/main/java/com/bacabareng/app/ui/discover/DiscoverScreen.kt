package com.bacabareng.app.ui.discover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MangaRoute
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.presentation.discover.DiscoverScreen
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun DiscoverScreen() {
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<DiscoverViewModel>()

    val state by viewModel.state.collectAsStateWithLifecycle()

    if (state == DiscoverScreenState.Loading) {
        LoadingScreen()
        return
    }

    DiscoverScreen(
        state = state,
        onClickManga = { manga -> navigator.push(MangaRoute(manga.id)) },
        onSetEnabled = viewModel::setEnabled,
        navigateUp = navigator::pop,
    )
}
