package com.bacabareng.app.ui.stats

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import bacabareng.core.navigation.LocalNavigator
import bacabareng.i18n.MR
import bacabareng.presentation.core.components.material.Scaffold
import bacabareng.presentation.core.i18n.stringResource
import bacabareng.presentation.core.screens.LoadingScreen
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.more.stats.StatsScreenContent
import com.bacabareng.presentation.more.stats.StatsScreenState
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun StatsScreen() {
    val navigator = LocalNavigator.current

    val viewModel = metroViewModel<StatsViewModel>()
    val state by viewModel.state.collectAsState()

    Scaffold(
        topBar = { scrollBehavior ->
            AppBar(
                title = stringResource(MR.strings.label_stats),
                navigateUp = navigator::pop,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        if (state is StatsScreenState.Loading) {
            LoadingScreen()
            return@Scaffold
        }

        StatsScreenContent(
            state = state as StatsScreenState.Success,
            paddingValues = paddingValues,
        )
    }
}
