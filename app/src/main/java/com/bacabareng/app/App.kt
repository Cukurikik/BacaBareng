package com.bacabareng.app

import android.annotation.SuppressLint
import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log
import android.webkit.WebView
import androidx.core.content.ContextCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.preference.PreferenceManager
import androidx.work.Configuration
import bacabareng.app.di.AppGraph
import bacabareng.app.di.injekt.MetroInjektRegistrar
import bacabareng.core.common.i18n.stringResource
import bacabareng.core.common.preference.Preference
import bacabareng.core.common.preference.PreferenceStore
import bacabareng.core.common.util.system.logcat
import bacabareng.core.metro.AppCoroutineScope
import bacabareng.core.metro.GraphProvider
import bacabareng.core.migration.Migration
import bacabareng.core.migration.Migrator
import bacabareng.domain.source.service.SourceManager
import bacabareng.i18n.MR
import bacabareng.presentation.widget.WidgetManager
import bacabareng.telemetry.TelemetryConfig
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.allowRgb565
import coil3.request.crossfade
import coil3.util.DebugLogger
import com.bacabareng.app.core.security.PrivacyPreferences
import com.bacabareng.app.crash.CrashActivity
import com.bacabareng.app.crash.GlobalExceptionHandler
import com.bacabareng.app.data.cache.CoverCache
import com.bacabareng.app.data.coil.BufferedSourceFetcher
import com.bacabareng.app.data.coil.CoverRequestInterceptor
import com.bacabareng.app.data.coil.ExtensionIconFetcher
import com.bacabareng.app.data.coil.ImageDecoder
import com.bacabareng.app.data.coil.InstalledExtensionIconKeyer
import com.bacabareng.app.data.coil.InstalledSourceIconKeyer
import com.bacabareng.app.data.coil.MangaCoverFetcher
import com.bacabareng.app.data.coil.MangaCoverKeyer
import com.bacabareng.app.data.coil.MangaKeyer
import com.bacabareng.app.data.migration.BackfillWorker
import com.bacabareng.app.data.notification.Notifications
import com.bacabareng.app.extension.ExtensionManager
import com.bacabareng.app.network.NetworkHelper
import com.bacabareng.app.network.NetworkPreferences
import com.bacabareng.app.ui.base.delegate.SecureActivityDelegate
import com.bacabareng.app.util.system.DeviceUtil
import com.bacabareng.app.util.system.WebViewUtil
import com.bacabareng.app.util.system.animatorDurationScale
import com.bacabareng.app.util.system.cancelNotification
import com.bacabareng.app.util.system.isDebugBuildType
import com.bacabareng.app.util.system.notify
import com.bacabareng.domain.base.BasePreferences
import com.bacabareng.domain.ui.UiPreferences
import com.bacabareng.domain.ui.model.setAppCompatDelegateThemeMode
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import logcat.AndroidLogcatLogger
import logcat.LogPriority
import logcat.LogcatLogger
import org.conscrypt.Conscrypt
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.InjektScope
import java.security.Security
import kotlin.concurrent.thread
import bacabareng.icons.materialsymbols.R as MaterialSymbolsR

class App :
    Application(),
    DefaultLifecycleObserver,
    SingletonImageLoader.Factory,
    GraphProvider<AppGraph>,
    Configuration.Provider {

    override val graph: AppGraph by lazy {
        createGraphFactory<AppGraph.Factory>().create(context = this, isDebugBuild = isDebugBuildType)
    }

    // WorkManager's auto-initializer runs only in the main process, but
    // onCreate touches WorkManager in every process (BackfillWorker), so
    // without this the app crashes on launch in any other process. Providing
    // the configuration lets WorkManager initialize itself on demand there.
    // Uses only BuildConfig: this can run before the graph is injected.
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.INFO)
            .build()

    @Inject private lateinit var preferenceStore: PreferenceStore

    @Inject private lateinit var basePreferences: BasePreferences

    @Inject private lateinit var privacyPreferences: PrivacyPreferences

    @Inject private lateinit var networkPreferences: NetworkPreferences

    @Inject private lateinit var uiPreferences: UiPreferences

    // Lazy: only the image loader uses these, and process starts without UI (workers, receivers) never build it
    @Inject private lateinit var coverCache: Lazy<CoverCache>

    @Inject private lateinit var networkHelper: Lazy<NetworkHelper>

    @Inject private lateinit var sourceManager: Lazy<SourceManager>

    @Inject private lateinit var extensionManager: Lazy<ExtensionManager>

    @Inject private lateinit var widgetManager: WidgetManager

    @Inject private lateinit var migrations: Set<Migration>

    @Inject @AppCoroutineScope
    private lateinit var scope: CoroutineScope

    private val disableIncognitoReceiver = DisableIncognitoReceiver()

    @SuppressLint("LaunchActivityFromNotification")
    override fun onCreate() {
        super<Application>.onCreate()

        // Must run before the graph is built, since injecting dependencies initializes WebView and the
        // suffix can't be set once a provider exists in the process. Secondary processes die otherwise.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val process = getProcessName()
            if (packageName != process) WebView.setDataDirectorySuffix(process)
        }

        // The graph and the code after it read the default preferences straight away. Loading them takes a disk
        // read, so start it on another thread while the graph is built; the first read then waits less or not at all
        thread(name = "PreferencesPreload") { PreferenceManager.getDefaultSharedPreferences(this) }
        // The first use of Dispatchers.Main finds its factory with a ServiceLoader, which reads the APK
        thread(name = "MainDispatcherPreload") { Dispatchers.Main }

        Injekt = InjektScope(MetroInjektRegistrar(application = this, graphProvider = this))
        graph.inject(this)

        TelemetryConfig.init(applicationContext)

        GlobalExceptionHandler.initialize(applicationContext, CrashActivity::class.java)

        // TLS 1.3 support for Android < 10
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            Security.insertProviderAt(Conscrypt.newProvider(), 1)
        }

        setupNotificationChannels()

        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        // Show notification to disable Incognito Mode when it's enabled
        basePreferences.incognitoMode.changes()
            .onEach { enabled ->
                if (enabled) {
                    disableIncognitoReceiver.register()
                    notify(
                        Notifications.ID_INCOGNITO_MODE,
                        Notifications.CHANNEL_INCOGNITO_MODE,
                    ) {
                        setContentTitle(stringResource(MR.strings.pref_incognito_mode))
                        setContentText(stringResource(MR.strings.notification_incognito_text))
                        setSmallIcon(MaterialSymbolsR.drawable.rounded_eyeglasses_2)
                        setOngoing(true)

                        val pendingIntent = PendingIntent.getBroadcast(
                            this@App,
                            0,
                            Intent(ACTION_DISABLE_INCOGNITO_MODE).setPackage(BuildConfig.APPLICATION_ID),
                            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE,
                        )
                        setContentIntent(pendingIntent)
                    }
                } else {
                    disableIncognitoReceiver.unregister()
                    cancelNotification(Notifications.ID_INCOGNITO_MODE)
                }
            }
            .launchIn(scope)

        privacyPreferences.analytics
            .changes()
            .onEach(TelemetryConfig::setAnalyticsEnabled)
            .launchIn(scope)

        privacyPreferences.crashlytics
            .changes()
            .onEach(TelemetryConfig::setCrashlyticsEnabled)
            .launchIn(scope)

        setAppCompatDelegateThemeMode(uiPreferences.themeMode.get())

        // Updates widget update
        widgetManager.init(scope)

        // Idempotent v22/v24 backfill (normalized titles + manga genres).
        // Runs once in the background; re-running after a kill is a no-op.
        BackfillWorker.enqueue(this)

        if (!LogcatLogger.isInstalled) {
            val minLogPriority = when {
                networkPreferences.verboseLogging.get() -> LogPriority.VERBOSE
                BuildConfig.DEBUG -> LogPriority.DEBUG
                else -> LogPriority.INFO
            }
            LogcatLogger.install()
            LogcatLogger.loggers += AndroidLogcatLogger(minLogPriority)
        }

        initializeMigrator()
    }

    private fun initializeMigrator() {
        val preference = preferenceStore.getInt(Preference.appStateKey("last_version_code"), 0)
        logcat {
            "Migration from ${preference.get()} to ${BuildConfig.VERSION_CODE} with ${migrations.size} migration(s)"
        }
        Migrator.initialize(
            old = preference.get(),
            new = BuildConfig.VERSION_CODE,
            migrations = migrations.toList(),
            onMigrationComplete = {
                logcat { "Updating last version to ${BuildConfig.VERSION_CODE}" }
                preference.set(BuildConfig.VERSION_CODE)
            },
        )
    }

    override fun newImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(this).apply {
            val callFactoryLazy = lazy { networkHelper.value.client }
            val coverCache = coverCache.value
            val sourceManager = sourceManager.value
            components {
                // NetworkFetcher.Factory
                add(OkHttpNetworkFetcherFactory(callFactoryLazy::value))
                // Decoder.Factory
                add(ImageDecoder.Factory())
                // Fetcher.Factory
                add(BufferedSourceFetcher.Factory())
                add(MangaCoverFetcher.MangaCoverFactory(callFactoryLazy, coverCache, sourceManager))
                add(MangaCoverFetcher.MangaFactory(callFactoryLazy, coverCache, sourceManager))
                add(ExtensionIconFetcher.ExtensionFactory(context))
                add(ExtensionIconFetcher.SourceFactory(context, extensionManager))
                // Keyer
                add(MangaCoverKeyer(coverCache))
                add(MangaKeyer(coverCache))
                add(InstalledExtensionIconKeyer())
                add(InstalledSourceIconKeyer())
                // Interceptor
                add(CoverRequestInterceptor())
            }

            memoryCache(
                MemoryCache.Builder()
                    .maxSizePercent(context)
                    .build(),
            )

            crossfade((300 * this@App.animatorDurationScale).toInt())
            allowRgb565(DeviceUtil.isLowRamDevice(this@App))
            if (networkPreferences.verboseLogging.get()) logger(DebugLogger())

            // Coil spawns a new thread for every image load by default
            fetcherCoroutineContext(Dispatchers.IO.limitedParallelism(8))
            decoderCoroutineContext(Dispatchers.IO.limitedParallelism(3))
        }
            .build()
    }

    override fun onStart(owner: LifecycleOwner) {
        SecureActivityDelegate.onApplicationStart(this)
    }

    override fun onStop(owner: LifecycleOwner) {
        SecureActivityDelegate.onApplicationStopped(this)
    }

    override fun getPackageName(): String {
        try {
            // Override the value passed as X-Requested-With in WebView requests
            val stackTrace = Thread.currentThread().stackTrace
            val isChromiumCall = stackTrace.any { trace ->
                trace.className.lowercase() in setOf("org.chromium.base.buildinfo", "org.chromium.base.apkinfo") &&
                    trace.methodName.lowercase() in setOf("getall", "getpackagename", "<init>")
            }

            if (isChromiumCall) return WebViewUtil.spoofedPackageName(applicationContext)
        } catch (_: Exception) {
        }

        return super.getPackageName()
    }

    private fun setupNotificationChannels() {
        try {
            Notifications.createChannels(this)
        } catch (e: Exception) {
            logcat(LogPriority.ERROR, e) { "Failed to modify notification channels" }
        }
    }

    private inner class DisableIncognitoReceiver : BroadcastReceiver() {
        private var registered = false

        override fun onReceive(context: Context, intent: Intent) {
            basePreferences.incognitoMode.set(false)
        }

        fun register() {
            if (!registered) {
                ContextCompat.registerReceiver(
                    this@App,
                    this,
                    IntentFilter(ACTION_DISABLE_INCOGNITO_MODE),
                    ContextCompat.RECEIVER_NOT_EXPORTED,
                )
                registered = true
            }
        }

        fun unregister() {
            if (registered) {
                unregisterReceiver(this)
                registered = false
            }
        }
    }
}

private const val ACTION_DISABLE_INCOGNITO_MODE = "tachi.action.DISABLE_INCOGNITO_MODE"
