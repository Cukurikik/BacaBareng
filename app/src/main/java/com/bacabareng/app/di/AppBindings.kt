package bacabareng.app.di

import android.content.Context
import bacabareng.core.common.util.system.logcat
import bacabareng.core.metro.AppCoroutineScope
import bacabareng.core.metro.IsDebugBuild
import bacabareng.data.provider.ProviderCache
import bacabareng.data.provider.tmdb.TmdbApi
import bacabareng.data.provider.tmdb.TmdbAuth
import bacabareng.data.provider.tmdb.TmdbProvider
import bacabareng.data.provider.tmdb.createTmdbOkHttpClient
import bacabareng.data.provider.tvmaze.TvMazeApi
import bacabareng.data.provider.tvmaze.TvMazeProvider
import bacabareng.data.provider.tvmaze.createTvMazeOkHttpClient
import bacabareng.telemetry.TelemetryConfig
import com.bacabareng.app.BuildConfig
import com.bacabareng.app.data.security.CredentialKey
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
import java.io.IOException
import java.security.GeneralSecurityException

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

    /**
     * TMDB metadata adapter. The credential is read from the encrypted
     * [CredentialStore] on every request, so rotating it takes effect without
     * a restart and a missing/corrupt store degrades to Unauthorized instead
     * of crashing the app. Bearer v4 is preferred when stored; the v3 API key
     * is the fallback for a 32-character key the user enters in settings
     * (stage4-owner-checklist.md §2, stage5-completion-f10.md §5). The value
     * itself is never logged (S4) and never written anywhere by this code.
     *
     * TMDB gets its own [ProviderCache] built here — not the shared TVmaze
     * one, which would be an ambiguous binding — because its TTL is 24 hours
     * (Terms §1.C cap: 6 months), not TVmaze's 60 minutes, and because
     * purging TMDB content on licence end (§1.D) must not wipe TVmaze
     * entries. Same cacheDir/noBackupFilesDir split as the TVmaze cache.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun providesTmdbProvider(
        context: Context,
        json: Json,
        @AppCoroutineScope scope: CoroutineScope,
        credentialStore: CredentialStore,
    ): TmdbProvider {
        val userAgent = "BacaBareng/${BuildConfig.VERSION_NAME} (Android; https://github.com/Cukurikik/BacaBareng)"
        val cache = ProviderCache(
            directory = File(context.cacheDir, "tmdb_provider_cache"),
            indexFile = File(context.noBackupFilesDir, "tmdb_provider_cache.index"),
            ttl = TmdbApi.METADATA_TTL,
            scope = scope,
            json = json,
        )
        return TmdbProvider(
            client = createTmdbOkHttpClient(userAgent),
            cache = cache,
            auth = {
                try {
                    credentialStore.get(CredentialKey.tmdbReadAccessToken())
                        ?.takeIf { it.isNotBlank() }
                        ?.let { TmdbAuth.BearerV4(it) }
                        ?: credentialStore.get(CredentialKey.tmdbApiKey())
                            ?.takeIf { it.isNotBlank() }
                            ?.let { TmdbAuth.ApiKeyV3(it) }
                } catch (_: GeneralSecurityException) {
                    null
                } catch (_: IOException) {
                    null
                }
            },
        )
    }
}
