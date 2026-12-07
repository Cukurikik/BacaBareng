package bacabareng.app.di

import android.content.Context
import bacabareng.core.metro.IsDebugBuild
import bacabareng.data.cache.ChapterCache
import bacabareng.data.provider.MetadataProviderRegistry
import bacabareng.domain.backup.service.BackupPreferences
import bacabareng.domain.category.interactor.GetCategories
import bacabareng.domain.category.interactor.ResetCategoryFlags
import bacabareng.domain.download.service.DownloadPreferences
import bacabareng.domain.extension.interactor.GetExtensionStoreCountAsFlow
import bacabareng.domain.extension.repository.ExtensionStoreRepository
import bacabareng.domain.library.service.LibraryPreferences
import bacabareng.domain.manga.interactor.GetFavorites
import bacabareng.domain.manga.interactor.ResetViewerFlags
import bacabareng.domain.source.service.SourceManager
import bacabareng.domain.storage.service.StoragePreferences
import bacabareng.domain.track.interactor.UpsertTrack
import com.bacabareng.app.App
import com.bacabareng.app.core.security.PrivacyPreferences
import com.bacabareng.app.core.security.SecurityPreferences
import com.bacabareng.app.data.backup.create.BackupCreateWorker
import com.bacabareng.app.data.backup.restore.BackupRestoreWorker
import com.bacabareng.app.data.cache.CoverCache
import com.bacabareng.app.data.download.DownloadCache
import com.bacabareng.app.data.download.DownloadManager
import com.bacabareng.app.data.download.DownloadWorker
import com.bacabareng.app.data.library.LibraryUpdateWorker
import com.bacabareng.app.data.library.MetadataUpdateWorker
import com.bacabareng.app.data.migration.BackfillWorker
import com.bacabareng.app.data.notification.NotificationReceiver
import com.bacabareng.app.data.security.CredentialStore
import com.bacabareng.app.data.track.TrackerManager
import com.bacabareng.app.data.updater.AppUpdateChecker
import com.bacabareng.app.extension.ExtensionManager
import com.bacabareng.app.extension.util.ExtensionInstallActivity
import com.bacabareng.app.network.JavaScriptEngine
import com.bacabareng.app.network.NetworkHelper
import com.bacabareng.app.network.NetworkPreferences
import com.bacabareng.app.ui.base.delegate.SecureActivityDelegateImpl
import com.bacabareng.app.ui.main.MainActivity
import com.bacabareng.app.ui.reader.ReaderActivity
import com.bacabareng.app.ui.reader.setting.ReaderPreferences
import com.bacabareng.app.ui.setting.track.BaseOAuthLoginActivity
import com.bacabareng.app.util.CrashLogUtil
import com.bacabareng.domain.base.BasePreferences
import com.bacabareng.domain.extension.interactor.TrustExtension
import com.bacabareng.domain.source.service.SourcePreferences
import com.bacabareng.domain.track.interactor.AddTracks
import com.bacabareng.domain.track.service.DelayedTrackingUpdateWorker
import com.bacabareng.domain.track.service.TrackPreferences
import com.bacabareng.domain.ui.UiPreferences
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import nl.adaptivity.xmlutil.serialization.XML

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [AppBindings::class],
)
interface AppGraph : ViewModelGraph {
    fun inject(app: App)
    fun inject(mainActivity: MainActivity)
    fun inject(readerActivity: ReaderActivity)
    fun inject(baseOAuthLoginActivity: BaseOAuthLoginActivity)
    fun inject(libraryUpdateWorker: LibraryUpdateWorker)
    fun inject(metadataUpdateWorker: MetadataUpdateWorker)
    fun inject(backupRestoreWorker: BackupRestoreWorker)
    fun inject(backupCreateWorker: BackupCreateWorker)
    fun inject(delayedTrackingUpdateWorker: DelayedTrackingUpdateWorker)
    fun inject(downloadWorker: DownloadWorker)
    fun inject(backfillWorker: BackfillWorker)
    fun inject(notificationReceiver: NotificationReceiver)
    fun inject(notificationReceiver: SecureActivityDelegateImpl)
    fun inject(extensionInstallActivity: ExtensionInstallActivity)

    val context: Context

    val viewModelFactory: MetroViewModelFactory

    val basePreferences: BasePreferences
    val uiPreferences: UiPreferences
    val readerPreferences: ReaderPreferences
    val networkPreferences: NetworkPreferences
    val libraryPreferences: LibraryPreferences
    val sourcePreferences: SourcePreferences
    val trackPreferences: TrackPreferences
    val credentialStore: CredentialStore
    val backupPreferences: BackupPreferences
    val storagePreferences: StoragePreferences
    val privacyPreferences: PrivacyPreferences
    val securityPreferences: SecurityPreferences
    val downloadPreferences: DownloadPreferences

    val crashLogUtil: CrashLogUtil

    val downloadManager: DownloadManager

    val updateChecker: AppUpdateChecker

    val trustExtension: TrustExtension
    val extensionStoreRepository: ExtensionStoreRepository

    val sourceManager: SourceManager
    val trackerManager: TrackerManager
    val metadataProviderRegistry: MetadataProviderRegistry
    val extensionManager: ExtensionManager
    val chapterCache: ChapterCache
    val coverCache: CoverCache
    val downloadCache: DownloadCache

    val json: Json
    val protoBuf: ProtoBuf
    val xml: XML
    val networkHelper: NetworkHelper
    val javaScriptEngine: JavaScriptEngine

    val getFavorites: GetFavorites
    val getCategories: GetCategories
    val resetViewerFlags: ResetViewerFlags
    val resetCategoryFlags: ResetCategoryFlags
    val addTracks: AddTracks
    val upsertTrack: UpsertTrack

    val getExtensionStoreCountAsFlow: GetExtensionStoreCountAsFlow

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: Context, @Provides @IsDebugBuild isDebugBuild: Boolean): AppGraph
    }
}
