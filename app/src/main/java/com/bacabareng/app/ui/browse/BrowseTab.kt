package com.bacabareng.app.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.ResultEffect
import bacabareng.core.navigation.GlobalSearchRoute
import bacabareng.core.navigation.LocalNavigator
import bacabareng.i18n.MR
import com.bacabareng.app.ui.browse.extension.ExtensionsViewModel
import com.bacabareng.app.ui.browse.extension.extensionsTab
import com.bacabareng.app.ui.browse.migration.sources.migrateSourceTab
import com.bacabareng.app.ui.browse.source.sourcesTab
import com.bacabareng.app.ui.home.TopLevelRoute
import com.bacabareng.app.ui.main.MainActivity
import com.bacabareng.presentation.components.TabbedScreen
import dev.zacsweers.metrox.viewmodel.metroViewModel

@Composable
fun BrowseTab() {
    val context = LocalContext.current
    val navigator = LocalNavigator.current

    // Hoisted for extensions tab's search bar
    val extensionsViewModel = metroViewModel<ExtensionsViewModel>()
    val extensionsSearchQuery by extensionsViewModel.searchQuery.collectAsStateWithLifecycle()

    val tabs = listOf(
        sourcesTab(),
        extensionsTab(extensionsViewModel),
        migrateSourceTab(),
    )

    val state = rememberPagerState { tabs.size }

    TabbedScreen(
        titleRes = MR.strings.browse,
        tabs = tabs,
        state = state,
        searchQuery = extensionsSearchQuery,
        onChangeSearchQuery = extensionsViewModel::search,
    )

    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }

    ResultEffect<BrowseShowExtensionsEvent> {
        state.scrollToPage(1)
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Browse.reselectEventKey) {
        navigator.push(GlobalSearchRoute())
    }
}

data object BrowseShowExtensionsEvent
