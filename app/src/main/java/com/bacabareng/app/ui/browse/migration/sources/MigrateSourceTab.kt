package com.bacabareng.app.ui.browse.migration.sources

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import com.bacabareng.presentation.browse.MigrateSourceScreen
import com.bacabareng.presentation.components.AppBar
import com.bacabareng.presentation.components.TabContent
import bacabareng.core.navigation.LocalNavigator
import bacabareng.core.navigation.MigrateMangaRoute
import bacabareng.icons.materialsymbols.MaterialSymbols
import bacabareng.icons.materialsymbols.automirroredrounded.Help
import bacabareng.i18n.MR
import bacabareng.presentation.core.i18n.stringResource

@Composable
fun migrateSourceTab(): TabContent {
    val uriHandler = LocalUriHandler.current
    val navigator = LocalNavigator.current
    val viewModel = metroViewModel<MigrateSourceViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    return TabContent(
        titleRes = MR.strings.label_migration,
        actions = listOf(
            AppBar.Action(
                title = stringResource(MR.strings.migration_help_guide),
                icon = MaterialSymbols.AutoMirroredRounded.Help,
                onClick = {
                    uriHandler.openUri("https://bacabareng.app/docs/guides/source-migration")
                },
            ),
        ),
        content = { contentPadding, _ ->
            MigrateSourceScreen(
                state = state,
                contentPadding = contentPadding,
                onClickItem = { source ->
                    navigator.push(MigrateMangaRoute(source.id))
                },
                onToggleSortingDirection = viewModel::toggleSortingDirection,
                onToggleSortingMode = viewModel::toggleSortingMode,
            )
        },
    )
}
