package bacabareng.data

import android.app.ActivityManager
import android.content.Context
import androidx.core.content.getSystemService
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import bacabareng.data.database.DatabaseRepositoryImpl
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteConcurrencyModel.MultipleReadersSingleWriter
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteConfiguration
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteConnectionFactory
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteDatabaseType
import com.eygraber.sqldelight.androidx.driver.AndroidxSqliteDriver
import com.eygraber.sqldelight.androidx.driver.FileProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@ContributesTo(AppScope::class)
@BindingContainer
object DatabaseBindings {

    /**
     * WAL on every device, so a write never blocks reads. Low-RAM devices get one reader instead of four, since each
     * connection keeps its own page cache.
     */
    @Provides
    @SingleIn(AppScope::class)
    fun providesSqlDriver(context: Context, databaseRepository: DatabaseRepositoryImpl): SqlDriver {
        val isLowRam = context.getSystemService<ActivityManager>()?.isLowRamDevice == true
        return AndroidxSqliteDriver(
            connectionFactory = object : AndroidxSqliteConnectionFactory {
                override val driver: SQLiteDriver = BundledSQLiteDriver()

                override fun createConnection(name: String): SQLiteConnection {
                    return driver.open(name).apply {
                        execSQL("PRAGMA busy_timeout = 3000")
                    }
                }
            },
            databaseType = AndroidxSqliteDatabaseType.FileProvider(context, "bacabareng.db"),
            schema = Database.Schema,
            configuration = AndroidxSqliteConfiguration(
                isForeignKeyConstraintsEnabled = true,
                concurrencyModel = MultipleReadersSingleWriter(isWal = true, walCount = if (isLowRam) 1 else 4),
            ),
            // Runs before the driver compares the schema version, and onOpen once the schema is ready
            onConfigure = {
                val version = executePragmaQuery("user_version", { QueryResult.Value(it.apply { next() }.getLong(0)) })
                databaseRepository.isMigrating.value = version in 1..<Database.Schema.version
            },
            onOpen = {
                databaseRepository.isMigrating.value = false
            },
        )
    }

    @Provides
    @SingleIn(AppScope::class)
    fun providesDatabase(driver: SqlDriver): Database {
        return Database(
            driver = driver,
            historyAdapter = History.Adapter(
                read_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            mangaAdapter = Manga.Adapter(
                remote_genreAdapter = StringListColumnAdapter,
                remote_update_strategyAdapter = UpdateStrategyColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_favorite_atAdapter = InstantColumnAdapter,
                state_chapter_last_updateAdapter = InstantColumnAdapter,
                state_chapter_next_updateAdapter = InstantColumnAdapter,
                state_cover_last_modifiedAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            chapterAdapter = Chapter.Adapter(
                remote_date_uploadAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_last_page_readAdapter = IntColumnAdapter,
                state_date_fetchAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            manga_trackAdapter = Manga_track.Adapter(
                start_dateAdapter = InstantColumnAdapter,
                finish_dateAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_seriesAdapter = Anime_series.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_studiosAdapter = StringListColumnAdapter,
                remote_genresAdapter = StringListColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_favorite_atAdapter = InstantColumnAdapter,
                user_started_atAdapter = InstantColumnAdapter,
                user_finished_atAdapter = InstantColumnAdapter,
                state_last_updateAdapter = InstantColumnAdapter,
                state_next_airingAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_seasonAdapter = Anime_season.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_episodeAdapter = Anime_episode.Adapter(
                air_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_watched_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            anime_trackAdapter = Anime_track.Adapter(
                start_dateAdapter = InstantColumnAdapter,
                finish_dateAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_showAdapter = Drama_show.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_studiosAdapter = StringListColumnAdapter,
                remote_genresAdapter = StringListColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_favorite_atAdapter = InstantColumnAdapter,
                user_started_atAdapter = InstantColumnAdapter,
                user_finished_atAdapter = InstantColumnAdapter,
                state_last_updateAdapter = InstantColumnAdapter,
                state_next_airingAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_seasonAdapter = Drama_season.Adapter(
                remote_start_dateAdapter = InstantColumnAdapter,
                remote_end_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_episodeAdapter = Drama_episode.Adapter(
                air_dateAdapter = InstantColumnAdapter,
                remote_memoAdapter = MemoColumnAdapter,
                user_watched_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            drama_trackAdapter = Drama_track.Adapter(
                start_dateAdapter = InstantColumnAdapter,
                finish_dateAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            external_id_mappingAdapter = External_id_mapping.Adapter(
                verified_atAdapter = InstantColumnAdapter,
            ),
            collection_ruleAdapter = Collection_rule.Adapter(
                created_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
            media_enrichmentAdapter = Media_enrichment.Adapter(
                fetched_atAdapter = InstantColumnAdapter,
            ),
            media_availabilityAdapter = Media_availability.Adapter(
                fetched_atAdapter = InstantColumnAdapter,
                expires_atAdapter = InstantColumnAdapter,
            ),
            media_relationAdapter = Media_relation.Adapter(
                verified_atAdapter = InstantColumnAdapter,
            ),
            activity_eventAdapter = Activity_event.Adapter(
                occurred_atAdapter = InstantColumnAdapter,
            ),
            reading_profileAdapter = Reading_profile.Adapter(
                created_atAdapter = InstantColumnAdapter,
                updated_atAdapter = InstantColumnAdapter,
            ),
        )
    }
}
