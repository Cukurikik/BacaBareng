package bacabareng.core.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import bacabareng.feature.migration.config.MigrationConfigScreen
import bacabareng.feature.migration.list.MigrationListScreen
import bacabareng.feature.support.SupportUsScreen
import bacabareng.feature.upcoming.UpcomingScreen
import com.bacabareng.app.ui.anime.AnimeCalendarScreen
import com.bacabareng.app.ui.anime.AnimeDetailScreen
import com.bacabareng.app.ui.anime.AnimeEpisodesScreen
import com.bacabareng.app.ui.anime.AnimeWatchlistScreen
import com.bacabareng.app.ui.browse.extension.ExtensionFilterScreen
import com.bacabareng.app.ui.browse.extension.details.ExtensionDetailsScreen
import com.bacabareng.app.ui.browse.extension.details.SourcePreferencesScreen
import com.bacabareng.app.ui.browse.migration.manga.MigrateMangaScreen
import com.bacabareng.app.ui.browse.migration.search.MigrateSearchScreen
import com.bacabareng.app.ui.browse.migration.search.MigrateSourceSearchScreen
import com.bacabareng.app.ui.browse.source.SourcesFilterScreen
import com.bacabareng.app.ui.browse.source.browse.BrowseSourceScreen
import com.bacabareng.app.ui.browse.source.globalsearch.GlobalSearchScreen
import com.bacabareng.app.ui.category.CategoryScreen
import com.bacabareng.app.ui.collection.SmartCollectionScreen
import com.bacabareng.app.ui.collection.SmartCollectionsScreen
import com.bacabareng.app.ui.deeplink.DeepLinkScreen
import com.bacabareng.app.ui.discover.DiscoverScreen
import com.bacabareng.app.ui.download.DownloadQueueScreen
import com.bacabareng.app.ui.home.HomeScreen
import com.bacabareng.app.ui.manga.MangaScreen
import com.bacabareng.app.ui.manga.notes.MangaNotesScreen
import com.bacabareng.app.ui.manga.track.TrackInfoDialog
import com.bacabareng.app.ui.more.NewUpdateScreen
import com.bacabareng.app.ui.more.OnboardingScreen
import com.bacabareng.app.ui.reader.profile.ReadingProfilesScreen
import com.bacabareng.app.ui.stats.StatsScreen
import com.bacabareng.app.ui.webview.WebViewScreen
import com.bacabareng.presentation.more.settings.screen.SettingsAdvancedScreen
import com.bacabareng.presentation.more.settings.screen.SettingsAppearanceScreen
import com.bacabareng.presentation.more.settings.screen.SettingsBrowseScreen
import com.bacabareng.presentation.more.settings.screen.SettingsDataScreen
import com.bacabareng.presentation.more.settings.screen.SettingsDownloadScreen
import com.bacabareng.presentation.more.settings.screen.SettingsLibraryScreen
import com.bacabareng.presentation.more.settings.screen.SettingsMainScreen
import com.bacabareng.presentation.more.settings.screen.SettingsReaderScreen
import com.bacabareng.presentation.more.settings.screen.SettingsSearchScreen
import com.bacabareng.presentation.more.settings.screen.SettingsSecurityScreen
import com.bacabareng.presentation.more.settings.screen.SettingsTrackingScreen
import com.bacabareng.presentation.more.settings.screen.about.AboutScreen
import com.bacabareng.presentation.more.settings.screen.about.OpenSourceLicensesScreen
import com.bacabareng.presentation.more.settings.screen.advanced.ClearDatabaseScreen
import com.bacabareng.presentation.more.settings.screen.appearance.AppLanguageScreen
import com.bacabareng.presentation.more.settings.screen.browse.ExtensionStoresScreen
import com.bacabareng.presentation.more.settings.screen.data.CreateBackupScreen
import com.bacabareng.presentation.more.settings.screen.data.RestoreBackupScreen
import com.bacabareng.presentation.more.settings.screen.debug.BackupSchemaScreen
import com.bacabareng.presentation.more.settings.screen.debug.DebugInfoScreen
import com.bacabareng.presentation.more.settings.screen.debug.WorkerInfoScreen

fun EntryProviderScope<NavKey>.appEntries() {
    entry<HomeRoute> {
        HomeScreen()
    }
    entry<DeepLinkRoute> { route ->
        DeepLinkScreen(route.query)
    }
    entry<WebViewRoute> { route ->
        val navigator = LocalNavigator.current
        LocalAssistContentManager.current.Provide(route) {
            WebViewScreen(route, onNavigateUp = navigator::pop)
        }
    }

    entry<MangaNotesRoute> { route ->
        MangaNotesScreen(route.mangaId)
    }
    entry<MangaRoute> { route ->
        LocalAssistContentManager.current.Provide(route) {
            MangaScreen(route.mangaId, route.fromSource)
        }
    }
    entry<TrackInfoDialogRoute>(metadata = OverlaySheetScene.overlaySheet()) { route ->
        val navigator = LocalNavigator.current
        TrackInfoDialog(
            mangaId = route.mangaId,
            mangaTitle = route.mangaTitle,
            sourceId = route.sourceId,
            onDismissRequest = { navigator.pop() },
        )
    }

    entry<GlobalSearchRoute> { route ->
        GlobalSearchScreen(route.searchQuery, route.extensionFilter)
    }

    entry<UpcomingRoute> {
        UpcomingScreen()
    }

    entry<BrowseSourceRoute> { route ->
        LocalAssistContentManager.current.Provide(route) {
            BrowseSourceScreen(route.sourceId, route.listingQuery)
        }
    }

    entry<DiscoverRoute> {
        DiscoverScreen()
    }
    entry<ExtensionDetailsRoute> { route ->
        ExtensionDetailsScreen(route.pkgName)
    }
    entry<ExtensionFilterRoute> {
        ExtensionFilterScreen()
    }
    entry<MigrateMangaRoute> { route ->
        MigrateMangaScreen(route.sourceId)
    }
    entry<MigrateSearchRoute> { route ->
        MigrateSearchScreen(route.mangaId)
    }
    entry<MigrateSourceSearchRoute> { route ->
        MigrateSourceSearchScreen(route.currentMangaId, route.sourceId, route.query)
    }
    entry<MigrationConfigRoute> { route ->
        MigrationConfigScreen(route.mangaIds)
    }
    entry<MigrationListRoute> { route ->
        MigrationListScreen(route.mangaIds, route.extraSearchQuery)
    }
    entry<SourcesFilterRoute> {
        SourcesFilterScreen()
    }
    entry<SourcePreferencesRoute> { route ->
        SourcePreferencesScreen(route.sourceId)
    }

    entry<CategoryRoute> {
        CategoryScreen()
    }
    entry<SmartCollectionsRoute> {
        SmartCollectionsScreen()
    }
    entry<SmartCollectionRoute> { route ->
        SmartCollectionScreen(route.ruleId)
    }
    entry<ReadingProfilesRoute> {
        ReadingProfilesScreen()
    }
    entry<AnimeWatchlistRoute> {
        AnimeWatchlistScreen()
    }
    entry<AnimeDetailRoute> { route ->
        AnimeDetailScreen(route.seriesId)
    }
    entry<AnimeEpisodesRoute> { route ->
        AnimeEpisodesScreen(route.seriesId)
    }
    entry<AnimeCalendarRoute> {
        AnimeCalendarScreen()
    }
    entry<DownloadQueueRoute> {
        DownloadQueueScreen()
    }
    entry<NewUpdateRoute>(metadata = TwoPaneSettingsScene.fullScreen()) { route ->
        NewUpdateScreen(
            versionName = route.versionName,
            changelogInfo = route.changelogInfo,
            releaseLink = route.releaseLink,
            downloadLink = route.downloadLink,
        )
    }
    entry<OnboardingRoute> {
        OnboardingScreen()
    }
    entry<SettingsMainScreen>(metadata = TwoPaneSettingsScene.listPane()) {
        SettingsMainScreen.Content()
    }
    entry<StatsRoute> {
        StatsScreen()
    }
    entry<SupportUsRoute>(metadata = TwoPaneSettingsScene.fullScreen()) {
        SupportUsScreen()
    }

    entry<AboutRoute> {
        AboutScreen()
    }
    entry<AppLanguageRoute> {
        AppLanguageScreen()
    }
    entry<BackupSchemaRoute> {
        BackupSchemaScreen()
    }
    entry<ClearDatabaseRoute> {
        ClearDatabaseScreen()
    }
    entry<CreateBackupRoute> {
        CreateBackupScreen()
    }
    entry<DebugInfoRoute> {
        DebugInfoScreen()
    }
    entry<ExtensionStoresRoute> {
        ExtensionStoresScreen()
    }
    entry<OpenSourceLicensesRoute> {
        OpenSourceLicensesScreen()
    }
    entry<RestoreBackupRoute> { route ->
        RestoreBackupScreen(route.uri)
    }
    entry<SettingsSearchRoute> {
        SettingsSearchScreen()
    }
    entry<WorkerInfoRoute> {
        WorkerInfoScreen()
    }

    entry<SettingsAdvancedScreen> {
        SettingsAdvancedScreen.Content()
    }
    entry<SettingsAppearanceScreen> {
        SettingsAppearanceScreen.Content()
    }
    entry<SettingsBrowseScreen> {
        SettingsBrowseScreen.Content()
    }
    entry<SettingsDataScreen> {
        SettingsDataScreen.Content()
    }
    entry<SettingsDownloadScreen> {
        SettingsDownloadScreen.Content()
    }
    entry<SettingsLibraryScreen> {
        SettingsLibraryScreen.Content()
    }
    entry<SettingsReaderScreen> {
        SettingsReaderScreen.Content()
    }
    entry<SettingsSecurityScreen> {
        SettingsSecurityScreen.Content()
    }
    entry<SettingsTrackingScreen> {
        SettingsTrackingScreen.Content()
    }
}
