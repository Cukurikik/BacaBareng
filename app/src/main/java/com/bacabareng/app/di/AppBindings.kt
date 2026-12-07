package bacabareng.app.di

import android.content.Context
import bacabareng.core.common.util.system.logcat
import bacabareng.core.metro.AppCoroutineScope
import bacabareng.core.metro.IsDebugBuild
import bacabareng.data.provider.ProviderCache
import bacabareng.data.provider.tvmaze.TvMazeApi
import bacabareng.data.provider.tvmaze.TvMazeProvider
import bacabareng.data.provider.tvmaze.createTvMazeOkHttpClient
import bacabareng.telemetry.TelemetryConfig
import com.bacabareng.app.BuildConfig
import com.bacabareng.app.data.security.CredentialStore
import com.bacabareng.app.data.security.EncryptedCredentialStore
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import logcat.LogPriority
import nl.adaptivity.xmlutil.XmlDeclMode
import nl.adaptivity.xmlutil.core.XmlVersion
import nl.adaptivity.xmlutil.serialization.XML
import java.io.File

@BindingContainer
object AppBindings {

    @Provides
    @SingleIn(AppScope::class)
    @AppCoroutineScope
    fun providesAppCoroutineScope(@IsDebugBuild isDebugBuild: Boolean): CoroutineScope {
        // Work here outlives the screen that started it, so a failure would crash the app on whatever screen is open
        // by then. Debug builds still crash so the bug gets noticed.
        val handler = CoroutineExceptionHandler { _, throwable ->
            if (isDebugBuild) {
                val thread = Thread.currentThread()
                thread.uncaughtExceptionHandler?.uncaughtException(thread, throwable)
            } else {
                logcat(LogPriority.ERROR, throwable) { "Uncaught exception in the app scope" }
                TelemetryConfig.recordException(throwable)
            }
        }
        return CoroutineScope(SupervisorJob() + Dispatchers.IO + handler)
    }

    @Provides
    @SingleIn(AppScope::class)
    fun providesJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    @Provides
    @SingleIn(AppScope::class)
    fun providesXML(): XML = XML.v1 {
        policy {
            ignoreUnknownChildren()
            autoPolymorphic = true
        }
        xmlDeclMode = XmlDeclMode.Charset
        xmlVersion = XmlVersion.XML10
        setIndent(2)
    }

    @Provides
    @SingleIn(AppScope::class)
    fun providesProtoBuf(): ProtoBuf = ProtoBuf

    @Provides
    @SingleIn(AppScope::class)
    fun providesCredentialStore(store: EncryptedCredentialStore): CredentialStore = store

    /**
     * Raw-body cache for metadata providers: entries under the app cache directory,
     * index in [Context.noBackupFilesDir] so clearing the cache directory leaves it
     * (same cacheDir/noBackupFilesDir split as ChapterCache, but a single index file
     * instead of ChapterCache's index directory). The TTL is TVmaze's 60 minutes; a later provider
     * with a different TTL needs its own cache instead of sharing this one.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun providesProviderCache(
        context: Context,
        json: Json,
        @AppCoroutineScope scope: CoroutineScope,
    ): ProviderCache = ProviderCache(
        directory = File(context.cacheDir, "provider_cache"),
        indexFile = File(context.noBackupFilesDir, "provider_cache.index"),
        ttl = TvMazeApi.METADATA_TTL,
        scope = scope,
        json = json,
    )

    /**
     * TVmaze metadata adapter. The User-Agent version comes from BuildConfig so it
     * tracks the release instead of hardcoding a version that rots; the adapter
     * itself stays constructible in JVM tests without BuildConfig.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun providesTvMazeProvider(cache: ProviderCache): TvMazeProvider {
        val userAgent = "BacaBareng/${BuildConfig.VERSION_NAME} (Android; https://github.com/Cukurikik/BacaBareng)"
        return TvMazeProvider(createTvMazeOkHttpClient(userAgent), cache)
    }
}
