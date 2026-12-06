# 01 — Repository Inventory — BacaBareng 30-Feature Expansion

- **Repo:** `Cukurikik/BacaBareng`, `~/workspace/BacaBareng/`
- **Baseline:** branch lokal `main` di `0c8c9c8126` ("Fix UI/UX overhaul compile errors"); isi file sama persis dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98` (snapshot push via konektor — beda hash, isi sama; jangan force-push/rebase).
- **CI terakhir:** run `47652867675` HIJAU (94 baris `PASSED` di log, 0 `FAILED` — lihat §12 soal perbedaan angka ini dengan hitungan `@Test` dari disk).
- **Tanggal audit:** 2026-12-06 ~21:10–21:40 WIB. **Stage 0 — riset saja, bukan implementasi.**
- **Auditor:** Agent 01. File ini milik eksklusif Agent 01.
- **Metode:** baca kode dari disk (`grep -rI --exclude-dir=.git`, tanpa `rg` — preseden macet 52 menit, `docs/DECISIONS.md` §C). Setiap klaim menyebut path + simbol. **Tidak ada `./gradlew` yang dijalankan** — build Gradle lokal diblokir di VM ini (`docs/DECISIONS.md` #20: daemon Gradle gagal handshake `SocketTimeoutException` di `:data:generateDebugDatabaseInterface`); CI adalah mesin verifikasi. Tidak ada klaim "test lolos" dari eksekusi lokal.
- **Dokumen acuan yang dibaca dulu:** `~/workspace/user/files/TASK_1.md`, `TASK_2.md`; `~/workspace/BacaBareng/AGENTS.md`; `docs/DECISIONS.md`; `docs/SKILLS-FEATURE-EXPANSION.md` §3 (baris Agent 01) dan §2.1/2.4; skill `skills-all/openclaw-easy/learned/android/SKILL.md` (+ `testing.md`, `ci.md`, `gradle.md` — dirujuk lewat SKILL.md, isi penuh file referensi tidak dibuka ulang karena SKILL.md sudah memuat ringkasan aturannya), `kotlin/SKILL.md`, `mdskills/learned/architecture/SKILL.md`, `architecture-diagram`, `mermaid-architect` (frontmatter/dirujuk di SKILLS-FEATURE-EXPANSION.md §2.3).
- **Status git saat audit:** tree bersih kecuali `docs/SKILLS-FEATURE-EXPANSION.md` (untracked). Tidak ada kode produksi diubah, tidak ada commit/push oleh audit ini.

## Ringkasan eksekutif

BacaBareng adalah **fork/rebrand Mihon** (penerus Tachiyomi), aplikasi baca manga/komik Android, **Kotlin + Jetpack Compose, multi-modul Gradle**, package `com.bacabareng.app`, v1.0.0 (versionCode 1). Persistensi **BUKAN Room — melainkan SQLDelight 2.4.1** (12 file `.sq` + 20 migrasi `.sqm`, skema v20) — ini fakta terpenting bagi Agent 08: semua rencana migrasi harus ditulis sebagai `.sqm` SQLDelight + `verifySqlDelightMigration`, bukan `RoomDatabase.Migration`.

Arsitektur mengikuti pola upstream Mihon: `domain/` (model + repository interface + interactor/use-case, tanpa dependensi Android-UI), `data/` (implementasi repository SQLDelight + mapping), `app/` (UI Compose + data layer konkret: tracker, download, backup, sumber bawaan), `source-api/` (kontrak `Source`/`HttpSource`/`SManga`/`SChapter`/`Page` yang dipakai ekstensi), `source-local/` (sumber lokal), `presentation-core/` + `presentation-widget/` (komponen UI bersama + widget Glance), `core/` (`common`, `metro`, `navigation`, `archive`), `core-metadata/` (ComicInfo), `i18n/` (moko-resources, base = Bahasa Indonesia, 1015 string, 70 locale), `telemetry/` (varian noop — Firebase dihapus, `docs/DECISIONS.md` #12).

Dua temuan yang menentukan seluruh ekspansi:

1. **Anime dan drama SUDAH ADA sebagai katalog — tapi hanya sebagai manga yang menyamar.** `AnoboySource` (anime subtitle Indonesia) dan `JucelebritySource` (drama/TV) di `app/src/main/java/com/bacabareng/app/source/bundled/` memetakan serial anime/drama ke `SManga` dan episode ke `SChapter`, dengan `getPageList()` mengembalikan `emptyList()` (tidak ada pemutar video, by design — `docs/DECISIONS.md` #19, `docs/SCRAPER-PLAN.md` §1.3). Tidak ada satu pun kelas domain `Anime`/`Drama`/`Episode`/`Season`/`Watchlist` di repo (grep `class (Anime|Drama|Episode|Season|Watchlist)` = 0; satu-satunya `SeriesDto` adalah DTO wire tracker Kavita/Komga). Jadi F11/F19 bukan "mulai dari nol", melainkan "lepaskan topeng manga dari dua sumber yang sudah berjalan" — plus risiko: semua logika reader/library/tracker saat ini mengasumsikan `SChapter` = sesuatu yang bisa dibaca halamannya.
2. **Tracker hub SUDAH ADA dan luas — tapi manga-only.** 12 tracker terdaftar di `TrackerManager` (`app/src/main/java/com/bacabareng/app/data/track/TrackerManager.kt`): MangaBaka, MyAnimeList, AniList, Kitsu, Shikimori, Bangumi, Komga, MangaUpdates, Kavita, Suwayomi, Hikka, Comick. Model `Track` (`domain/src/main/java/bacabareng/domain/track/model/Track.kt`) hanya mengenal `lastChapterRead: Double` / `totalChapters: Long` — tidak ada episode, musim, atau status tontonan. AniList memakai Apollo GraphQL (`https://graphql.anilist.co`), Kitsu memakai GraphQL juga, sisanya REST via OkHttp + kotlinx.serialization. Ini fondasi F12, tapi butuh model `Track` baru (atau paralel) untuk episode.

Angka kunci (dihitung dari disk, lihat §12 untuk rincian): **1.313 file `.kt`**, **±200 anotasi test** di `src/test` (194 `@Test` + 2 `@ParameterizedTest`), **9 sumber bawaan**, **12 tracker**, **9 tabel SQLDelight**, **20 migrasi**, **~35 rute navigasi Navigation 3**, **70 locale i18n**.

## 1. Modul Gradle + dependency graph

### 1.1 `settings.gradle.kts`

- `rootProject.name = "Bacabareng"`.
- `pluginManagement` memakai `includeBuild("gradle/build-logic")` (convention plugins sendiri); repositori: `google()`, `mavenCentral()`, `gradlePluginPortal()`, JitPack.
- `dependencyResolutionManagement`: katalog bernama **`bacabarengx`** dari `gradle/bacabareng.versions.toml`; `repositoriesMode = FAIL_ON_PROJECT_REPOS`.
- `enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")` — akses modul lewat `projects.*` yang type-safe.
- 20 modul di-`include`:

| Modul | Path | Peran |
|---|---|---|
| `:app` | `app/` | Aplikasi: UI Compose, DI root, tracker, download, backup, sumber bawaan, ekstensi |
| `:baseline-profile` | `baseline-profile/` | Benchmark + generator baseline profile (macrobenchmark) |
| `:core-metadata` | `core-metadata/` | Metadata file lokal: ComicInfo XML, `MangaDetails` |
| `:core:archive` | `core/archive/` | Pembaca arsip (CBZ/ZIP/dll.) |
| `:core:common` | `core/common/` | Util bersama: network (OkHttp), preferensi, cache, logcat |
| `:core:metro` | `core/metro/` | Wiring DI Metro: `AppCoroutineScope`, `GraphProvider` |
| `:core:navigation` | `core/navigation/` | Rute Navigation 3 + `Navigator` |
| `:data` | `data/` | Implementasi repository (SQLDelight), mapping, `DatabaseBindings` |
| `:domain` | `domain/` | Model domain, repository interface, interactor |
| `:i18n` | `i18n/` | String moko-resources (multiplatform) |
| `:icons:custom-material-symbols`, `:icons:material-symbols`, `:icons:simple-icons` | `icons/` | Ikon (tanpa `.kt`) |
| `:presentation-core` | `presentation-core/` | Komponen + layar Compose bersama |
| `:presentation-widget` | `presentation-widget/` | Widget home Glance |
| `:source-api` | `source-api/` | Kontrak sumber: `Source`, `HttpSource`, `SManga`, `SChapter`, `Page`, `Filter` |
| `:source-local` | `source-local/` | `LocalSource` (komik dari file lokal) |
| `:telemetry` | `telemetry/` | Telemetri: varian `firebase/` dan `noop/` (yang aktif = noop) |

### 1.2 Katalog versi

Dua katalog (sumber tunggal versi — jangan hardcode di `build.gradle.kts`):

- `gradle/libs.versions.toml` — katalog utama. Versi kunci: Kotlin `2.5.0`, AGP `9.5.3`, Compose BOM `2026.12.00`, Navigation 3 `1.2.2`, SQLDelight `2.4.1` (+ driver AndroidX `0.2.2`), OkHttp `5.5.1`, kotlinx-serialization `1.13.0`, kotlinx-coroutines `1.11.0`, kotlinx-datetime `0.8.0`, Apollo (GraphQL) `5.2.0`, Coil 3 `3.6.3`, WorkManager `2.12.0`, Paging 3 `3.5.3`, Glance `1.2.0`, Metro `1.6.1`, Injekt `1.16.1`, Jsoup `1.24.1`, RxJava `1.3.8`, JUnit `6.1.3` (Jupiter + params), MockK `1.14.13`, Kotest assertions `6.2.7`, Spotless `8.12.0` (ktlint `1.8.0`), desugar `2.1.5`. **Tidak ada Hilt** (0 hit; Metro + Injekt — jangan ikuti saran Hilt di skill `testing-setup`).
- `gradle/bacabareng.versions.toml` — katalog `bacabarengx` untuk convention plugins: `android-sdk-min = "26"`, `android-sdk-compile = "37.2"`, `android-sdk-target = "36"`, NDK `29.0.14206865`, Java `17`; plugin `bacabareng.plugins.android.application/library/base/compose/spotless/kotlin-multiplatform`.
- `gradle/build-logic/` — 7 convention plugin Kotlin (`PluginAndroidApplication.kt`, `PluginAndroidBase.kt`, `PluginAndroidLibrary.kt`, `PluginAndroidTest.kt`, `PluginComposeAndroid.kt`, `PluginKotlinMultiplatform.kt`, `PluginSpotless.kt`) + `bacabareng/gradle/BuildConfig.kt`, `BuildInfo.kt`, konfigurasi Kotlin. **Jangan sentuh `gradle/`** kecuali diminta (`AGENTS.md` §Scope).
- Gradle wrapper: `gradle-9.9.3-bin.zip`; JDK CI: Temurin 21 (`.github/.java-version` = `21`); Java toolchain 17 di katalog.
- `app/build.gradle.kts`: `applicationId = "com.bacabareng.app"`, `versionCode = 1`, `versionName = "1.0.0"`; varian `dev` (`.dev`), `foss` (`.foss`), `debug`, `benchmark`; `versionName` akhir ditambah jumlah commit (`"$versionName-$it"`).

### 1.3 Dependency graph (arah)

```
app ──> domain, data, source-api, source-local, presentation-core,
│       presentation-widget, core:{common, metro, navigation, archive},
│       core-metadata, i18n, icons:*, telemetry
│       + Compose/M3/Navigation3/WorkManager/Coil/Apollo/OkHttp/…
data ──> domain, source-api, core:{common, metro}
│       + SQLDelight, kotlinx-serialization (json/json-okio/protobuf), datetime
domain ──> source-api, core:{common, metro}
│       + Metro runtime, coroutines, serialization, datetime, Paging (api)
source-api ──> core:common + serialization-json, Injekt, RxJava, Jsoup, Compose runtime
source-local ──> source-api (kontrak) + arsip/metadata
presentation-core ──> core:common (api), i18n (api), icons:material-symbols
│       + Compose/M3/NavSuite, Paging
presentation-widget ──> domain, presentation-core, core:{common, metro}, i18n
│       + Glance 1.2.0, Coil core, datetime
core/navigation ──> presentation-core + Navigation3, Compose Material Motion
core/common ──> core:metro, i18n
│       + OkHttp (api), Apollo (api), kotlinx-serialization (api), RxJava (api),
│         Jsoup, Coil image-decoder, archive, QuickJS, Unifile
core/metro ──> Metro runtime (saja)
core-metadata ──> (kecil; ComicInfo via xmlutil-serialization)
telemetry ──> (noop: tanpa dependensi Firebase)
```

Aturan arah yang terlihat: `domain` tidak bergantung pada `app`/`data`; `data` mengimplementasikan interface `domain`; `source-api` adalah kontrak yang dipakai `app`, `domain`, `data`, dan ekstensi. **Tidak ada modul `anime`/`drama`/media-umum** — celah arsitektur utama untuk Stage 2/3 (Agent 00/08).

## 2. Paket Kotlin per modul (hitungan dari disk)

Total **1.313 file `.kt`** (di luar `.git` dan `build/`). Per modul:

| Modul | File `.kt` | Paket/keterangan utama |
|---|---|---|
| `app` | 671 | `com.bacabareng.app.*` (data: tracker/download/backup/library/extension/source; ui: home/library/updates/history/browse/reader/manga/stats/more; di: `AppGraph`) + `com.bacabareng.presentation.*` (layar Compose) + `com.bacabareng.domain.*` (interactor turunan app) + `bacabareng.feature.*` (upcoming, migration, library) + `bacabareng.core.*` (navigation, migration) + `bacabareng.graphql.kitsu.adapter` |
| `domain` | 114 | `bacabareng.domain.{manga,chapter,category,history,updates,upcoming,release,track,source,extension,library,download,storage,database,backup}` — model + repository interface + interactor + service |
| `core/common` | 51 | `com.bacabareng.app.{core,network,util}` — `NetworkHelper`, interceptor rate-limit, DoH, preferensi, cache |
| `presentation-core` | 40 | `com.bacabareng.presentation.*` — komponen/layar bersama |
| `data` | 27 | `bacabareng.data.{manga,chapter,category,history,updates,source,track,extension,release,database,backup}` — `*RepositoryImpl`, mapper |
| `source-api` | 19 | `com.bacabareng.app.source.{,online,model}` + `com.bacabareng.app.util` (`JsoupExtensions`) |
| `presentation-widget` | 11 | `bacabareng.presentation.widget.*` — Glance |
| `source-local` | 7 | `bacabareng.source.local.{,filter,image,io,metadata}` |
| `core/archive` | 6 | arsip |
| `core/navigation` | 6 | `bacabareng.core.navigation` |
| `baseline-profile` | 4 | benchmark/macrobenchmark |
| `core/metro` | 4 | DI Metro |
| `telemetry` | 3 | `TelemetryConfig` (firebase/noop) |
| `core-metadata` | 2 | `MangaDetails`, `ComicInfo` |
| `i18n`, `icons/*` | 0 | sumber daya, bukan Kotlin |

Paket domain (`domain/src/main/java/bacabareng/domain/`, per subpaket):

| Subpaket | File | Isi |
|---|---|---|
| `manga/interactor` | 13 | Get/Set manga, viewer flags, fetch interval, dsb. |
| `chapter/interactor` | 9 | sinkronisasi chapter, filter download, dsb. |
| `category/interactor` | 9 | CRUD kategori |
| `manga/model` | 7 | `Manga`, `MangaCover`, `MangaUpdate`, `SManga`, `TriState`, … |
| `history/interactor` | 5 | `GetTotalReadDuration`, dsb. |
| `extension/interactor` | 5 | toko ekstensi |
| `chapter/model` | 5 | `Chapter`, `ChapterSummary`, … |
| `track/interactor` | 4 | `AddTracks`, `RefreshTracks`, `SyncChapterProgressWithTrack`, … |
| `source/model` | 4 | `Source`, `StubSource`, … |
| `library/model` | 4 + 3 search | `LibraryManga`, `LibrarySort`, `LibraryDisplayMode`, `LibrarySearchAst/Lexer/Parser` |
| `history/model`, `chapter/service`, `updates/*`, `upcoming/*`, `release/*`, `track/*`, `source/*`, `download/service`, `storage/service`, `database/repository`, `backup/*`, `extension/*` | 1–3 tiap | model/repository/service/interactor pendukung |

Paket `app` terbesar: `com.bacabareng.app.data` (154 file — tracker 100+, download, backup, library, notification, extension), `com.bacabareng.app.ui` (137), `com.bacabareng.presentation.more` (62 — settings + stats + onboarding), `presentation.browse` (25), `presentation.manga` (24), `presentation.reader` (20), `presentation.theme` (19), `app.source` (16 — `AndroidSourceManager` + bundled), `presentation.library` (14), `app.extension` (11).

## 3. Navigasi Compose

- **Navigation 3** (`androidx.navigation3:navigation3-runtime/ui 1.2.2`, `navigationEvent 1.2.0`). Bukan Navigation 2 / bukan NavController string-route.
- Rute: `core/navigation/src/main/kotlin/bacabareng/core/navigation/AppRoutes.kt` — **±35 `NavKey` serializable** (`@Serializable data object / data class … : NavKey`): `HomeRoute`, `DeepLinkRoute(query)`, `WebViewRoute(url, initialTitle?, sourceId?)`, `MangaNotesRoute(mangaId)`, `MangaRoute(mangaId, fromSource)`, `TrackInfoDialogRoute`, `GlobalSearchRoute(searchQuery, extensionFilter?)`, `UpcomingRoute`, `BrowseSourceRoute(sourceId, listingQuery?)`, `ExtensionDetailsRoute(pkgName)`, `ExtensionFilterRoute`, `MigrateMangaRoute(sourceId)`, `MigrateSearchRoute(mangaId)`, `MigrateSourceSearchRoute`, `MigrationConfigRoute(mangaIds)`, `MigrationListRoute`, `SourcesFilterRoute`, `SourcePreferencesRoute(sourceId)`, `CategoryRoute`, `DownloadQueueRoute`, `NewUpdateRoute`, `OnboardingRoute`, `StatsRoute`, `SupportUsRoute`, `AboutRoute`, `AppLanguageRoute`, `BackupSchemaRoute`, `ClearDatabaseRoute`, `CreateBackupRoute`, `DebugInfoRoute`, `ExtensionStoresRoute`, `OpenSourceLicensesRoute`, `RestoreBackupRoute(uri)`, `SettingsSearchRoute`, `WorkerInfoRoute`.
- Graph: `app/src/main/java/bacabareng/core/navigation/AppNavGraph.kt` — `entry<…>` per rute (33 entri), beberapa dengan scene khusus (`OverlaySheetScene` untuk dialog tracker, `TwoPaneSettingsScene.fullScreen()` untuk Support/NewUpdate). `Navigator` (`core/navigation/.../Navigator.kt`) membungkus `NavBackStack<NavKey>` (`push/replace/popTo/replaceAll`, `rememberSaveableStateHolderNavEntryDecorator`, `SinglePaneSceneStrategy`, predictive-pop).
- **Deep link:** `DeepLinkRoute(query)` + `MainActivity` menangani intent `.tachibk` (backup) dan deep link; `AssistContentManager` (`core/navigation/.../AssistContentManager.kt`) memetakan `NavKey` → URL untuk assist. Tidak ada App Links terverifikasi di sini (di luar lingkup audit — Agent 11).
- **Tab utama** (`app/src/main/java/com/bacabareng/app/ui/home/HomeScreen.kt`): 5 `TopLevelRoute` — `Library`, `Updates`, `History`, `Browse`, `More` (masing-masing `LibraryTab`, `UpdatesTab`, `HistoryTab`, `BrowseTab`, `MoreTab`). Tidak ada tab Anime/Drama/Discover/Calendar — penambahan tab adalah keputusan Stage 6 (Agent 10), dan bottom-nav sudah penuh (5 tab).
- **Tidak ada rute Anime/Drama/Episode/Season/Watchlist/Calendar/Recommendations** — semua rute bermuatan `mangaId`/`sourceId`/`chapter` implisit. Rute baru untuk F11–F24 harus ditambahkan di `AppRoutes.kt` + `AppNavGraph.kt` (kepemilikan Agent 10, koordinasi Agent 00).

## 4. Domain entities + interfaces

### 4.1 Entitas inti (`domain/src/main/java/bacabareng/domain/`)

**`manga/model/Manga.kt`** — `@Serializable @Immutable data class Manga`: `id, source: Long, lastUpdate/nextUpdate: Instant?, fetchInterval: Int, favoriteAt: Instant?` (favorite = `favoriteAt != null`), `viewerFlags: Long, chapterFlags: Long, coverLastModified, url, title, artist?, author?, description?, genre: List<String>?, status: Long, thumbnailUrl?, updateStrategy: UpdateStrategy, initialized: Boolean, notes: String, memo: JsonObject`. Turunan: `favorite`, `expectedNextUpdate` (null bila `COMPLETED`), `sorting/displayMode/unreadFilter/downloadedFilter/bookmarkedFilter` (bitmask dari `chapterFlags`), `sortDescending()`. **Tidak ada:** rating, jumlah pembaca, tag terstruktur (genre hanya `List<String>`), relasi ke anime/drama, `mediaType`.
**`chapter/model/Chapter.kt`** — `id, mangaId, read: Boolean, bookmark: Boolean, lastPageRead: Int, dateFetch: Instant, sourceOrder: Long, url, name, dateUpload: Instant?, chapterNumber: Double, scanlator?, memo: JsonObject`. `isRecognizedNumber = chapterNumber >= 0`. `chapterNumber: Double` adalah satu-satunya "nomor episode" yang ada — dipakai Anoboy/Jucelebrity untuk nomor episode. **Tidak ada:** durasi, tanggal tayang, nomor musim, status tonton.
**`track/model/Track.kt`** — `@Serializable data class Track`: `id, mangaId, trackerId, remoteId: Long, libraryId: Long?, title, lastChapterRead: Double, totalChapters: Long, status: Long, score: Double, remoteUrl, startDate/finishDate: Instant?, private: Boolean`. Status adalah `Long` per-tracker (dipetakan di `*Utils.kt` tiap tracker, mis. `MyAnimeListUtils.kt`: `READING/COMPLETED/ON_HOLD/DROPPED/PLAN_TO_READ/REREADING`).
**`category/model/Category.kt`** — `id, name, order, flags: Long`; `UNCATEGORIZED_ID = 0L`; `isSystemCategory`. Kategori = koleksi manual (lihat F03).
**`library/model/LibraryManga.kt`** — agregasi `manga + unreadCount + readCount + totalChapters + categories + …` untuk layar pustaka. **`library/model/LibrarySortMode.kt`** — `LibrarySort(type, direction)`; `Type`: Alphabetical, LastRead, LastUpdate, UnreadCount, TotalChapters, LatestChapter, ChapterFetchDate, DateAdded, TrackerMean, Random; `Direction`: Ascending/Descending (bitmask `FlagWithMask`). **`library/model/LibraryDisplayMode.kt`** — `CompactGrid | ComfortableGrid | List | CoverOnlyGrid`. **`library/model/search/`** — `LibrarySearchAst.kt`, `LibrarySearchLexer.kt`, `LibrarySearchParser.kt`: bahasa query pencarian pustaka (AST) — dipakai `LibraryViewModel` (`queryNode.matches(it)`).
**`history/model/`** (3 file), **`updates/model/`**, **`upcoming/`**, **`release/model/`**, **`source/model/Source.kt`** (`isBundled: Boolean = false`, `id/name/lang/…`), **`extension/model/`** — model pendukung, semuanya manga-sentris.
**`source-api` DTO (`source-api/src/main/kotlin/com/bacabareng/app/source/model/`)**: `SManga` (url/title/author/artist/description/genre/status/thumbnailUrl/initialized + `UpdateStrategy`), `SChapter`/`SChapterImpl` (url/name/dateUpload/chapterNumber/scanlator), `Page` (index/imageUrl), `MangasPage` (list + hasNextPage), `Filter`/`FilterList`, `SMangaUpdate`. Ini kontrak yang dipakai semua sumber — termasuk Anoboy/Jucelebrity yang menyamar sebagai manga.

### 4.2 Repository interfaces (`domain/.../repository/`)

| Interface | File | Metode inti (ringkas) |
|---|---|---|
| `MangaRepository` | `domain/manga/repository/MangaRepository.kt` | CRUD manga, `getFavorites`, `getUpcomingManga(…)`, `getDuplicateLibraryManga`, `getSourceIdWithFavoriteCount`, … (diimplementasi via query `.sq`) |
| `ChapterRepository` | `domain/chapter/repository/ChapterRepository.kt` | CRUD chapter, tandai baca/bookmark, `lastPageRead` |
| `CategoryRepository` | `domain/category/repository/CategoryRepository.kt` | CRUD kategori + `manga_category` |
| `HistoryRepository` | `domain/history/repository/HistoryRepository.kt` | riwayat baca (`read_at`, `read_duration`) |
| `TrackRepository` | `domain/track/repository/TrackRepository.kt` | CRUD `manga_track` |
| `UpdatesRepository` | `domain/updates/repository/UpdatesRepository.kt` | daftar update |
| `SourceRepository` / `StubSourceRepository` | `domain/source/repository/` | sumber + stub |
| `ExtensionStoreRepository` | `domain/extension/repository/` | toko ekstensi |
| `DatabaseRepository` | `domain/database/repository/DatabaseRepository.kt` | akses driver DB |
| `RestoreRepository` | `domain/backup/repository/RestoreRepository.kt` | restore dari backup |

**Tidak ada** repository/interface untuk: Anime, Drama, Episode, Season, Watchlist, Recommendation, Statistics, Collection (rule-based), Activity, Availability. Semua itu harus dibuat baru (Stage 2/3) — bukan memperluas `MangaRepository` secara ad hoc.

### 4.3 Interactor / use-case (`domain/.../interactor/`)

Manga 13, chapter 9, kategori 9, history 5, extension 5, track 4 (`AddTracks`, `RefreshTracks`, `SyncChapterProgressWithTrack`, …), source 2, updates 1, upcoming 1, release 1. Pola: kelas kecil `@Inject` dengan `suspend fun await(…)` / `subscribe(…)` mengembalikan `Flow`. Service: `domain/download/service/DownloadPreferences`, `domain/library/service/LibraryPreferences`, `domain/updates/service`, `domain/upcoming/service`, `domain/release/service`, `domain/chapter/service` (`ChapterRecognition`, `MissingChapters` — ada testnya), `domain/storage/service`, `domain/backup/service/BackupPreferences`, `domain/source/service/SourceManager` (interface yang diimplementasi `AndroidSourceManager`).

## 5. Repository + persistensi — SQLDelight, bukan Room

**Bukti:** `data/build.gradle.kts:50` memakai `libs.bundles.sqldelight` + `androidx.sqlite.bundled`; `data/src/main/java/bacabareng/data/DatabaseBindings.kt` menyediakan `SqlDriver` (`providesSqlDriver(context, databaseRepository)`); `data/src/main/java/bacabareng/data/database/DatabaseRepositoryImpl.kt` membungkus `Lazy<SqlDriver>`; **0 file `RoomDatabase`/`@Entity`/`@Dao`** (tidak ditemukan dalam pencarian; skema didefinisikan sebagai SQL di `.sq`). `verifySqlDelightMigration` adalah langkah CI (§12).

### 5.1 File `.sq` (12) — `data/src/main/sqldelight/bacabareng/data/`

| File | Tabel | Kolom kunci |
|---|---|---|
| `manga.sq` | `manga` | `id, source_id, remote_url, remote_title, remote_author/artist/description, remote_genre (List<String>), remote_status, remote_cover, remote_update_strategy (UpdateStrategy), remote_memo (JsonObject BLOB), user_favorite_at (Instant), user_notes, user_reader_flags, user_chapter_flags, state_chapter_last_update/next_update/fetch_interval, state_cover_last_modified, state_initialized`; `UNIQUE(source_id, remote_url)`; indeks `manga_user_favorite_at_index` |
| `chapter.sq` | `chapter` | `id, manga_id FK CASCADE, remote_url/name/scanlator, remote_chapter_number REAL, remote_date_upload, remote_order, remote_memo, user_read, user_bookmark, user_last_page_read, state_date_fetch`; `UNIQUE(manga_id, remote_url)`; indeks date-fetch + unread |
| `history.sq` | `history` | `id, manga_id FK, chapter_id UNIQUE FK, read_at (Instant?), read_duration INTEGER`; `upsert` mengakumulasi `read_duration` |
| `manga_track.sq` | `manga_track` (`manga_sync` di migrasi lama) | `manga_id, tracker_id, remote_id, library_id?, title, last_chapter_read REAL, total_chapters, status, score, remote_url, start/finish date, private` |
| `category.sq` | `category` | `id, name, order, flags` |
| `manga_category.sq` | `manga_category` | `manga_id, category_id` (many-to-many) |
| `source.sq` | `source` | stub source (`id, name, lang, …`) |
| `excluded_scanlator.sq` | `excluded_scanlator` | `manga_id, scanlator` |
| `extension_store.sq` | `extension_store` | toko ekstensi (+ `icon_url` dari migrasi 20) |
| `view/historyView.sq`, `view/libraryView.sq`, `view/updatesView.sq` | view | agregasi riwayat/pustaka/update untuk UI |

Query penting yang sudah ada: `manga.sq#getDuplicateLibraryManga` (duplikat via `LIKE lower(title)` + `manga_track` yang berbagi `tracker_id`+`remote_id`), `getUpcomingManga` (berdasar `state_chapter_next_update` + kategori + status), `getFavorites`, `getReadMangaNotInLibrary`, `insertNetworkManga` (`ON CONFLICT(source_id, remote_url) DO UPDATE … WHERE user_favorite_at IS NULL` — entri pustaka tidak ditimpa data remote), `chapter.sq` + `history.sq#getReadDuration` (`sum(read_duration)` — bahan F02).

### 5.2 Migrasi — skema v20

`data/src/main/sqldelight/bacabareng/migrations/1.sqm` … `20.sqm` (20 file). Contoh: `1.sqm` — perbaikan skor MangaUpdates (`UPDATE manga_sync SET score = max(score, 0) WHERE sync_id = 7`); `20.sqm` — `ALTER TABLE extension_store ADD COLUMN icon_url TEXT;`. **Aturan untuk Agent 08:** perubahan skema = tambah `.sqm` bernomor berikutnya + ubah `.sq` + uji migrasi; **jangan** `fallbackToDestructiveMigration` (tidak ada di codebase; dilarang pola upstream). Tidak ada test migrasi khusus yang ditemukan di `src/test` (lihat §12 — gap untuk Agent 12).

### 5.3 Implementasi repository (`data/src/main/java/bacabareng/data/`)

`MangaRepositoryImpl`, `ChapterRepositoryImpl` (+ `ChapterSanitizer`), `CategoryRepositoryImpl`, `HistoryRepositoryImpl` (+ `HistoryMapper`), `TrackRepositoryImpl` (+ `TrackMapper`), `UpdatesRepositoryImpl`, `SourceRepositoryImpl` (+ `SourcePagingSource` — paging per sumber), `StubSourceRepositoryImpl`, `ExtensionStoreRepositoryImpl`, `DatabaseRepositoryImpl`, `RestoreRepositoryImpl`, `ReleaseServiceImpl` (+ `GithubRelease`). DI: Metro `@Inject @SingleIn(AppScope)` + `ContributesBinding`.

## 6. Arsitektur sumber manga

### 6.1 Kontrak (`source-api/`)

- `Source.kt` — `id: Long, name, lang, isBundled: Boolean` (default `false`), `supportsLatest`, dsb. Komentar: bundled didaftar di `BundledSources`.
- `CatalogueSource.kt` — `getPopularManga / getLatestUpdates / getSearchManga / getMangaUpdate / getPageList` (suspend, mengembalikan `MangasPage`/`SMangaUpdate`/`List<Page>`).
- `online/HttpSource.kt` — `HttpSource : CatalogueSource` (OkHttp + `fetchDocument` Jsoup); `online/ParsedHttpSource.kt` (parsing HTML), `online/ResolvableSource.kt`.
- `model/Filter.kt` + `FilterList.kt` — filter browse per sumber (dipakai `BrowseSourceScreen`).
- `UnmeteredSource.kt`, `ConfigurableSource.kt`, `SourceFactory.kt`.
- **Tidak ada** kontrak `AnimeSource`/`DramaSource`/`VideoSource` — anime/drama dipaksa lewat `CatalogueSource` manga.

### 6.2 `AndroidSourceManager` + registry

`app/src/main/java/com/bacabareng/app/source/AndroidSourceManager.kt` (`@Inject @SingleIn(AppScope) @ContributesBinding`, implements `domain/source/service/SourceManager`): menggabungkan **3 lapis** menjadi satu `Map<Long, Source>` (`sourcesMapFlow`): (1) `LocalSource.ID → localSource`, (2) `BundledSources.all()` difilter toggle `enabledContentWarnings` (`SourcePreferences`), (3) ekstensi dari `ExtensionManager.loadedExtensionsFlow`. API: `get/getOrStub/getAll/getOnlineSources/getStubSources`; `getOrStub` membuat `StubSource` bila sumber belum terpasang (agar pustaka tetap menampilkan entri dari sumber yang dihapus).

### 6.3 Sembilan sumber bawaan (`BundledSources`)

`app/src/main/java/com/bacabareng/app/source/bundled/BundledSources.kt` — `object BundledSources { fun all(): List<BundledHttpSource> }`, `BundledHttpSource.kt` (`isBundled = true`, `supportsLatest = true`), plus kelas dasar `BloggerMangaSource.kt` (+ `BloggerFeed.kt`), `WordPressMangaSource.kt` (induk `JucelebritySource`):

| # | Sumber | Bahasa | Jenis konten | Catatan verifikasi |
|---|---|---|---|---|
| 1 | `MangatoonSource` | id | manga | Blogger-based |
| 2 | `KomikDewasaSource` | id | manga dewasa (content-warning) | — |
| 3 | `KomikuSource` | id | manga | — |
| 4 | `ZhuxiManhwaSource` | id | manhwa | — |
| 5 | `LsScanlationSource` | id | manga/scanlation | — |
| 6 | `AsuraScansSource` | en | manga/manhwa | hanya browse/cari terverifikasi; detail/chapter/baca belum (Cloudflare 403 ke curl — `docs/DECISIONS.md` #19) |
| 7 | `ThriveSource` | id | manga | — |
| 8 | `AnoboySource` | id | **anime** (anoboy.be) | katalog + detail + daftar episode sebagai `SChapter` ("Episode N"); `getPageList()` = `emptyList()` by design; movie = 1 entri |
| 9 | `JucelebritySource` | id | **drama/TV** | katalog + detail + daftar episode; film = 1 entri "Episode 1"; multi-season dikodekan sebagai string nama chapter ("Season S Episode E") — lihat `parseEpisodes()` |

Gugur saat implementasi/audit (tercatat di `BundledSources.kt` + `docs/SCRAPER-PLAN.md` §3.2 / `docs/SCRAPER-AUDIT.md` §2.3): OtakuDesu, Samehadaku, Kuramanime, IndoManhwa (Cloudflare/redirect), Bacami, ManhuaRMTL, Meownime (template-only; class + test dihapus). **Test sumber:** 9 file test di `app/src/test/java/com/bacabareng/app/source/bundled/` (`*SourceTest.kt` + `BundledSourcesTest.kt`, 3–5 `@Test` tiap file) + `SourceIsBundledTest.kt`.

### 6.4 `LocalSource` (`source-local/`)

`LocalSource.kt` (ID tetap), `filter/OrderBy.kt`, `image/LocalCoverManager.kt`, `io/{Archive,Format,LocalSourceFileSystem}.kt`, `metadata/EpubReaderExtensions.kt` — komik lokal dari file (CBZ/ZIP/EPUB/direktori), cover lokal, metadata ComicInfo (`core-metadata`). `isLocal()` dipakai Stats (`localMangaCount`).

### 6.5 Ekstensi

`app/src/main/java/com/bacabareng/app/extension/` — `ExtensionManager.kt`, `api/`, `installer/Installer.kt`, `util/{ExtensionInstallActivity, ExtensionInstallReceiver, ExtensionInstaller, ExtensionLoader}.kt`. Ekstensi = APK terpisah berisi `Source` (arsitektur Mihon). `ExtensionStores` (toko repo GitHub) tetap ada tapi disembunyikan sebagai opsi "Lanjutan" (`docs/DECISIONS.md` #21). Tab Sumber menampilkan seksi "Sumber Bawaan — langsung pakai, tanpa unduh" (`SourcesScreen.kt`, `SourcesViewModel.kt` — `BUNDLED_KEY`).

## 7. Integrasi tracker yang SUDAH ada

Semua di `app/src/main/java/com/bacabareng/app/data/track/` — pola per tracker: `<Nama>.kt` (implementasi `BaseTracker`/`EnhancedTracker`), `<Nama>Api.kt` (transport), `<Nama>Interceptor.kt` (OAuth refresh), `<Nama>Utils.kt` (pemetaan status), `dto/` (model wire kotlinx.serialization). Base: `Tracker.kt` (interface), `BaseTracker.kt`, `EnhancedTracker.kt`, `DeletableTracker.kt`, `TrackerDependencies.kt`, `TrackerManager.kt`, `model/TrackSearch.kt`. Login: `app/ui/setting/track/TrackLoginActivity.kt` (OAuth via browser); pengaturan: `presentation/more/settings/screen/SettingsTrackingScreen.kt`.

| # | Tracker | ID | Transport | Auth | Cakupan data | File kunci |
|---|---|---|---|---|---|---|
| 1 | MyAnimeList | 1 | REST `https://api.myanimelist.net/v2` | OAuth2 (`BASE_OAUTH_URL = https://myanimelist.net/v1/oauth2`) | manga (endpoint manga; `MALManga`, `MALListItem`) | `myanimelist/MyAnimeList.kt`, `MyAnimeListApi.kt`, `MyAnimeListInterceptor.kt`, `MyAnimeListUtils.kt` |
| 2 | AniList | — | **GraphQL Apollo** `https://graphql.anilist.co` | OAuth2 (`https://anilist.co/api/v2/oauth/authorize`) | manga (+ skema GraphQL anime tersedia di API, tidak dipakai app) | `anilist/Anilist.kt`, `AnilistApi.kt` (ApolloClient), `AnilistInterceptor.kt`, `dto/ALOAuth.kt`, `ALUser.kt` |
| 3 | Kitsu | — | REST + GraphQL adapter | OAuth2 | manga | `kitsu/Kitsu.kt`, `KitsuApi.kt`, `dto/KitsuOAuth.kt`, `KitsuUser.kt`; `bacabareng/graphql/kitsu/adapter/KitsuMapAdapter.kt` |
| 4 | Shikimori | — | REST | OAuth2 | manga | `shikimori/Shikimori.kt`, `ShikimoriApi.kt`, `ShikimoriInterceptor.kt` |
| 5 | Bangumi | — | REST | OAuth2 | manga | `bangumi/Bangumi.kt`, `BangumiApi.kt`, `dto/BGMCollectionResponse.kt`, `BGMOAuth.kt`, `BGMSearch.kt`, `BGMUser.kt` |
| 6 | MangaUpdates | 7 | REST | login user/pass | manga, seri + author + rating | `mangaupdates/MangaUpdates.kt`, `MangaUpdatesApi.kt`, `dto/MU*.kt` (15 file) |
| 7 | MangaBaka | — | REST | OAuth2 | manga | `mangabaka/MangaBaka.kt`, `MangaBakaApi.kt`, `dto/MangaBakaItem.kt`, `MangaBakaListEntry.kt`, `MangaBakaOAuth.kt`, `MangaBakaUserProfile.kt` |
| 8 | Komga | — | REST (self-hosted) | basic/server | manga/komik server sendiri (`SeriesDto`, `SeriesMetadataDto`) | `komga/Komga.kt`, `KomgaApi.kt`, `KomgaModels.kt` |
| 9 | Kavita | — | REST (self-hosted) | token/server | manga/komik server sendiri (`SeriesDto`) | `kavita/Kavita.kt`, `KavitaApi.kt`, `KavitaModels.kt` |
| 10 | Suwayomi | — | REST (self-hosted server) | token | manga | `suwayomi/Suwayomi.kt`, `SuwayomiApi.kt`, `SuwayomiMangaFragmentExtensions.kt` |
| 11 | Hikka | — | REST | OAuth2 | manga | `hikka/Hikka.kt`, `HikkaApi.kt`, `dto/HK*.kt` (9 file) |
| 12 | Comick | — | REST | OAuth2 | manga | `comick/Comick.kt`, `ComickApi.kt`, `dto/ComickLibraryEntry.kt`, `ComickOAuth.kt`, `ComickSearchResult.kt`, `ComickUser.kt` |

Catatan penting untuk F12/F23: **tidak ada tracker anime/drama yang dipakai untuk anime/drama** — semua `Track` menunjuk `mangaId`; `SyncChapterProgressWithTrack` (`domain/track/interactor/`) menyinkronkan progres chapter ke tracker saat chapter ditandai baca; `DelayedTrackingUpdateWorker` (`domain/track/service/`) menunda update tracker. **Tidak ada TMDB / TVmaze / Jikan** di repo (0 hit `tmdb|tvmaze|jikan` di seluruh `.kt`). Token disimpan lewat `loadOAuth()/saveOAuth()` per tracker (detail penyimpanan aman = ranah Agent 11; tidak diaudit mendalam di sini).

## 8. Backup / restore (`.tachibk`)

- Format: **protobuf** (`kotlinx-serialization-protobuf`), file `<applicationId>_YYYY-MM-DD_HH-MM.tachibk` (`BackupCreator.kt:170-174`, `FILENAME_REGEX`). Kompatibel dengan backup Mihon (`docs/DECISIONS.md` #7).
- Model: `app/src/main/java/com/bacabareng/app/data/backup/models/Backup.kt` — `@Serializable data class Backup` (`@ProtoNumber`): `1 backupManga`, `2 backupCategories`, `101 backupSources`, `104 backupPreferences`, `105 backupSourcePreferences`, `106 backupExtensionStores`; plus `BackupManga/BackupChapter/BackupCategory/BackupHistory/BackupPreference/BackupSource/BackupTracking/BackupExtensionStore`.
- Buat: `backup/create/BackupCreator.kt`, `BackupCreateWorker.kt` (WorkManager), `BackupOptions.kt`, `creators/{Categories,Manga,Preference,Sources,ExtensionStores}BackupCreator.kt`, `BackupStream.kt`, `BackupFileValidator.kt`, `BackupNotifier.kt`.
- Pulihkan: `backup/restore/BackupRestorer.kt`, `BackupRestoreWorker.kt`, `RestoreOptions.kt`, `restorers/{Categories,ExtensionStore,Manga,Preference}Restorer.kt`; `data/.../backup/RestoreRepositoryImpl.kt` + `domain/backup/repository/RestoreRepository.kt` + `domain/backup/model/RestoredManga.kt`; `domain/backup/service/BackupPreferences.kt`.
- Validasi + skema: layar `BackupSchemaRoute`/`BackupSchemaScreen` (skema file backup bisa dilihat di app); `MainActivity.kt:697` menangani intent file `.tachibk`.
- **Implikasi ekspansi:** tabel baru (anime/drama/episode/dll.) TIDAK otomatis ikut backup — setiap entitas baru wajib ditambah ke `Backup.kt` + creator/restorer + `BackupSchemaScreen`, atau backup akan diam-diam kehilangan data itu. Backup TIDAK mencakup: progres episode anime/drama (belum ada), statistik turunan (dihitung ulang), token tracker (perlu dicek Agent 11 — `BackupTracking` menyimpan apa, bukan token mentah? — **unknown, tandai untuk Agent 11**).

## 9. Network client + serialisasi

- **OkHttp 5.5.1** adalah HTTP client utama: `core/common/src/main/kotlin/com/bacabareng/app/network/NetworkHelper.kt` — `clientBuilder()` + `client` (lazy) + `cloudflareClient`; `OkHttpExtensions.kt` (`newCachelessCallWithProgress`); interceptor: `interceptor/RateLimitInterceptor.kt` (`rateLimit(permits, period)`, `rateLimitHost(…)` — pembatas laju per-host, penting untuk F04/F06/F26), `SpecificHostRateLimitInterceptor.kt`; DNS-over-HTTPS: `DohProviders.kt` (Cloudflare, Google, AdGuard, Quad9, AliDNS, DNSPod, 360, Quad101, Mullvad, ControlD, Najalla, Shecan). **Tidak ada Retrofit. Tidak ada Ktor.**
- **GraphQL Apollo 5.2.0** — hanya untuk AniList (`AnilistApi.kt:43` — `ApolloClient.Builder().serverUrl("https://graphql.anilist.co")…okHttpClient`) + adapter Kitsu (`graphql/kitsu/adapter/KitsuMapAdapter.kt`, `core/common/.../ApolloExtensions.kt` untuk transform hasil GraphQL).
- **Serialisasi: kotlinx.serialization** — JSON (`AppBindings.kt:45 providesJson(): Json = Json { … }`), JSON-Okio, Protobuf (backup). DTO tracker + `Manga.memo: JsonObject` + `Chapter.memo: JsonObject` memakai ini. Coil 3 untuk gambar (`App.kt` — `SingletonImageLoader`, `OkHttpNetworkFetcherFactory`, `allowRgb565`, memory cache).
- **Jsoup 1.24.1** — parsing HTML sumber bawaan (`fetchDocument` di `HttpSource`/`BundledHttpSource`).
- **Pola error/rate-limit:** `RateLimitInterceptor` sudah ada sebagai fondasi; belum ada lapisan error terpadu lintas provider (tiap `*Api.kt` menangani sendiri) — Agent 03–06 perlu menormalisasi ini di Stage 4.

## 10. Background work + notifikasi

- **WorkManager 2.12.0** (`androidx.work`):
  - `app/data/library/LibraryUpdateWorker.kt` — update pustaka periodik; `setupTask()` (`:439`) — `PeriodicWorkRequestBuilder` dengan interval dari preferensi (`autoUpdateInterval`), `Constraints` (network `UNMETERED` bila Wi-Fi-only else `CONNECTED`), `enqueueUniquePeriodicWork(ExistingPeriodicWorkPolicy.UPDATE)`; ada migrasi setup-nya (`core/migration/migrations/SetupLibraryUpdateMigration.kt`).
  - `app/data/library/MetadataUpdateWorker.kt` — update metadata.
  - `app/data/download/DownloadWorker.kt` — pekerja unduhan (foreground service-backed; lihat §F04 di dokumen 02).
  - `app/data/backup/create/BackupCreateWorker.kt` + `backup/restore/BackupRestoreWorker.kt`.
  - `domain/track/service/DelayedTrackingUpdateWorker.kt` — update tracker tertunda.
  - Util: `app/util/system/WorkManagerExtensions.kt`; layar debug: `WorkerInfoRoute`/`WorkerInfoScreen`.
- **Notifikasi** (`app/data/notification/`): `Notifications.kt` (channel + grup), `NotificationHandler.kt`, `NotificationReceiver.kt`. Grup: `GROUP_BACKUP_RESTORE`, `GROUP_DOWNLOADER`, `GROUP_LIBRARY`, `GROUP_APK_UPDATES`; channel: `CHANNEL_COMMON` (LOW), `CHANNEL_LIBRARY_PROGRESS` (LOW), `CHANNEL_LIBRARY_ERROR` (LOW), `CHANNEL_NEW_CHAPTERS` (DEFAULT), `CHANNEL_DOWNLOADER_PROGRESS` (LOW), `CHANNEL_DOWNLOADER_ERROR` (LOW). **Tidak ada channel tayang/airing** — F16 butuh channel baru + izin `POST_NOTIFICATIONS` (targetSdk 36 → runtime permission; lihat skill android Rule 3/§33).
- **Lainnya:** `AppUpdateChecker` → rilis `Cukurikik/BacaBareng` (`docs/DECISIONS.md` #13); `data/release/ReleaseServiceImpl.kt` + `GithubRelease.kt`.

## 11. Komponen UI + design system

- **Compose Material 3** (BOM 2026.12.00), `presentation-core` sebagai komponen bersama; layar di `app/.../presentation/` + `app/.../ui/`; `presentation/more/settings/screen/*` (pengaturan berkelompok), `presentation/browse/` (Sources, GlobalSearch, `BrowseSourceScreen`), `presentation/library/`, `presentation/manga/` (`MangaScreen`, `DuplicateMangaDialog`, `MangaNotesScreen`), `presentation/reader/` (viewer pager/webtoon, `ReaderQuickControls`, settings dialog), `presentation/history/`, `presentation/updates/`, `presentation/category/`, `presentation/download/DownloadQueueList.kt`, `presentation/track/`, `presentation/components/`, `presentation/theme/`.
- **Tema Stitch "BacaBareng"** — `app/src/main/java/com/bacabareng/presentation/theme/colorscheme/BacaBarengColorScheme.kt`: dark: `primary #CFBCFF (0xFFCFBCFF)`, `primaryContainer #6750A4`, `tertiary #E7C365` (emas, dipakai badge unduhan), `background/surface #141218`, `surfaceTint #CFBCFF`; light: `primary #6750A4` dst. `BacaBarengTheme.kt` + `BaseColorScheme.kt` + 12 skema lain (Catppuccin, TokyoNight, Nord, Monet, Monochrome, dsb. — dipertahankan sebagai pilihan, `docs/DECISIONS.md` #5). Tipografi: Plus Jakarta Sans + Inter (acuan Stitch; resource font belum terverifikasi di audit ini — Agent 10). `AppTheme.kt` / `ThemeMode.kt` (`domain/ui/model/`).
- **Layar utama hasil rombak UI/UX 2026-12-06** (`docs/UI-UX-OVERHAUL.md`, `docs/UI-UX-AUDIT.md`): hero "Lanjut Baca" + bilah progres pustaka (rasio `readCount/totalChapters` — BUKAN progres halaman, `docs/DECISIONS.md` #22), kartu progres detail, kontrol cepat reader, kartu update + riwayat, pengaturan berkelompok, onboarding 7 langkah (`presentation/more/onboarding/`, `SourcesStep.kt` memakai `BundledSources.all()`).
- **Widget home (Glance 1.2.0)** — `presentation-widget/`: `BaseUpdatesGridGlanceWidget.kt` (`GlanceAppWidget`, `provideGlance`), `UpdatesGridGlanceWidget.kt` + `UpdatesGridCoverScreenGlanceWidget.kt` (+ receiver masing-masing), `components/{LockedWidget, UpdatesMangaCover, UpdatesWidget}.kt`, `WidgetManager.kt`, `util/GlanceUtils.kt`, `di/PresentationWidgetGraph.kt`. Isi: grid update manga (maks. 5 judul dari cache home — tanpa fetch jaringan, sesuai MEMORY 2026-12-05). **Bukan** widget kustom/konfigurabel (lihat F29).
- **State/arsitektur UI:** ViewModel per layar (Metro `@ViewModelKey` + `ContributesIntoMap`), `StateFlow` + `collectAsStateWithLifecycle` (pola umum), `StatsScreenState` sealed (`Loading/Success`), layar memakai `Loading/Empty/Error` secara tidak seragam (Agent 10 mengaudit per layar di Stage 6).
- **Aksesibilitas/lokalisasi:** `i18n/` moko-resources — base (Bahasa Indonesia) `strings.xml` **1.015 string**, `en/strings.xml` 971 string; total **70 locale** (direktori di `i18n/src/commonMain/moko-resources/`). String baru wajib base-ID + terjemahan EN (pelajaran rombak UI: 12 string baru sempat tanpa terjemahan EN).

## 12. Test yang ada + workflow CI

### 12.1 Hitungan test dari disk (bukan dari log CI)

| Lokasi `src/test` | File test | `@Test` | Keterangan |
|---|---|---|---|
| `domain/src/test` | 5 | 93 | `ChapterRecognitionTest` 47, `FetchIntervalTest` 32, `MissingChaptersTest` 6, `LibraryFlagsTest` 5, `GetApplicationReleaseTest` 3 |
| `app/src/test` | 18 | 78 | 9 file `*SourceTest` (bundled, 3–5 tiap) + `BundledSourcesTest` 5, `BackupStreamTest` 8, `ChapterRangesTest` 8, `UpdatesFilterStateTest` 6, `ReadProgressTest` 6, `MigratorTest` 6, `SourceIsBundledTest` 2, `DownloadProviderTest` 0 `@Test` (2 `@ParameterizedTest` + `@MethodSource("chapters")`, 8 kasus di method pertama) |
| `core/common/src/test` | 2 | 23 | `TtlDiskCacheTest` 22, `WebViewUtilTest` 1 |
| **Total `src/test`** | **25 file** | **194 `@Test` + 2 `@ParameterizedTest`** | — |
| `baseline-profile/src/main` | 3 file benchmark | 6 kemunculan `@Test` | **Bukan unit test** (kode benchmark di `src/main`: `BaselineProfileGenerator`, `StartupBenchmarks`, `StartupProfileGenerator`) — jangan dihitung sebagai test |

**Penjelasan selisih dengan CI:** CI run `47652867675` mencatat "94 baris test PASSED, 0 FAILED" — itu hitungan **baris log** `PASSED` dari workflow (yang hanya menjalankan `./gradlew testDebugUnitTest` tanpa ringkasan TOTAL), bukan jumlah metode test. Hitungan disk di atas (194 + parameter) adalah jumlah anotasi; jumlah metode yang dieksekusi bisa berbeda (parameterized, test yang diabaikan, dsb.). **Jangan klaim "194 test lolos"** — tidak ada eksekusi lokal (Gradle diblokir, §0); angka CI yang sah dikutip dari log adalah 94 baris PASSED / 0 FAILED pada run 47652867675.

**Gap test yang terlihat dari disk (untuk Agent 12):** tidak ada test di `data/` (repository/SQLDelight), `source-api/`, `source-local/`, `presentation-core/`, `presentation-widget/`; **tidak ada test migrasi SQLDelight**; tidak ada test tracker (12 tracker, 0 test); tidak ada test UI/Compose; tidak ada test backup-restore end-to-end (hanya `BackupStreamTest`); tidak ada test `DownloadManager` (hanya `DownloadProviderTest` untuk penamaan direktori).

### 12.2 Workflow CI (`.github/workflows/build.yml` — "Build & Test")

Trigger: `pull_request` (semua path kecuali `**.md`, `fastlane/**`, string i18n non-base) + `push` ke `main`; `concurrency` cancel-in-progress; `permissions: contents: read`; runner `ubuntu-26.04`. Langkah berurutan:

1. Checkout (`actions/checkout` v7.0.1)
2. **Secret scan** (grep pola private key / `ghp_` / `github_pat_` / `AKIA` / `xox[baprs]-`, gagal bila cocok)
3. Dependency Review (hanya PR)
4. Set up JDK Temurin 21 (`.github/.java-version`)
5. Set up Gradle (`gradle/actions/setup-gradle` v6.4.1, cache terenkripsi `GRADLE_ENCRYPTION_KEY`)
6. `./gradlew spotlessCheck` (gate format = Spotless/ktlint, bukan ktlint langsung)
7. `./gradlew testDebugUnitTest` (id `unit_tests`)
8. `./gradlew lintDebug` (id `android_lint`; upload `lint-report` bila gagal)
9. `./gradlew verifySqlDelightMigration`
10. Upload test report (hanya bila unit test gagal)
11. `./gradlew assembleRelease -Pdist=ci -Pinclude-telemetry=false` (telemetri mati — Firebase dihapus)
12. Upload artefak: APK `arm64-v8a`, APK `universal`, mapping release

`release.yml` terpisah (butuh secret `BACABARENG_BOT_TOKEN`, `SIGNING_KEY`, `KEY_STORE_PASSWORD`, `ALIAS`, `KEY_PASSWORD` — semuanya placeholder, `docs/DECISIONS.md` B.4). Rilis pertama masih unsigned.

## 13. Lisensi + atribusi upstream Mihon

- `LICENSE` — **Apache License 2.0** (teks penuh). `README.md:41-43,92-95` — BacaBareng adalah adaptasi **Mihon** (`mihonapp/mihon`), penerus **Tachiyomi**, "bukan karya dari nol"; lisensi Apache-2.0 upstream dipertahankan penuh + atribusi Mihon dan Tachiyomi; hak cipta kode upstream milik kontributor Mihon/Tachiyomi.
- Layar lisensi di aplikasi: `OpenSourceLicensesRoute` → `presentation/more/settings/screen/about/OpenSourceLicensesScreen.kt` (AboutLibraries) + `AboutScreen.kt`; `docs/DECISIONS.md` #6, #14 (tautan donasi/Discord Mihon dihapus → GitHub `Cukurikik/BacaBareng`).
- Aturan header file (`AGENTS.md` §Code): setiap file berisi kode hasil salinan substansial dari tempat lain WAJIB mencantumkan `// From <repo url>` / `// Adapted from <repo url>` + `// Copyright <holders>, <licence>` di header. Lisensi disampaikan ke pengguna lewat layar lisensi aplikasi, bukan lewat repo.
- **Implikasi ekspansi:** semua adapter provider baru, kode contoh dari docs provider, dan skema GraphQL (mis. AniList) harus mematuhi aturan header ini; jangan menghapus atribusi Mihon; perubahan yang terlihat pengguna wajib masuk `CHANGELOG.md` (judul imperatif ≤72 karakter, satu concern per commit — `AGENTS.md`).

## 14. Temuan arsitektur terpenting (untuk koordinator / Stage 2)

1. **Persistensi = SQLDelight v20, bukan Room.** Semua desain data (Stage 3/5, Agent 08) harus berbahasa `.sq`/`.sqm` + `verifySqlDelightMigration`. Tidak ada `RoomDatabase`, tidak ada test migrasi — keduanya harus dibangun sebelum tabel anime/drama pertama dibuat. Skema saat ini 9 tabel, semuanya manga-sentris; `manga_track` adalah satu-satunya jembatan ke dunia luar (tracker).
2. **Anime/drama sudah "berjalan" dengan identitas palsu.** Anoboy + Jucelebrity membuktikan katalog + detail + daftar episode bisa hidup di atas `SManga`/`SChapter`, tetapi dengan harga: `getPageList()` kosong, `lastPageRead` tak bermakna, "Season S Episode E" hanya string nama chapter, dan semua fitur (unduhan, reader, tracker, statistik, backup) memperlakukan episode video sebagai chapter manga. **Jangan** memperluas tipuan ini (mis. menambah sumber anime lagi di atas `SChapter`); Stage 2 harus memisahkan domain `AnimeSeries/Season/Episode` + `DramaShow/Season/Episode` dengan `MediaId` bersama yang tipis, dan memigrasikan Anoboy/Jucelebrity ke kontrak baru itu.
3. **Tracker hub adalah aset terbesar yang belum dimanfaatkan untuk anime.** 12 tracker (termasuk AniList GraphQL + Kitsu + MAL + Shikimori + Bangumi — semuanya punya sisi anime di API-nya) sudah terautentikasi (OAuth) dan tersinkronisasi progres chapter. Hambatannya hanya model: `Track.lastChapterRead: Double` tidak bisa menyatakan episode. F12/F14/F15 sebagian besar adalah "tambah model episode + pakai ulang `TrackerManager`", bukan "bangun integrasi baru". Sebaliknya, **tidak ada** provider metadata TV/drama (TMDB/TVmaze = 0 hit) — F19/F23 butuh riset provider + kunci/ToS dari nol (Agent 09).
4. **UI sudah penuh; ekspansi butuh ruang navigasi baru.** 5 tab bawah terisi (Library/Updates/History/Browse/More), 35 rute Navigation 3 semuanya manga. Menambah Anime/Drama tanpa merombak navigasi akan mengubur fitur baru di dalam `More` — keputusan Stage 6 (Agent 10), bukan keputusan kode.
5. **Kualitas gerbang sudah ada tapi berlubang di area yang paling dibutuhkan ekspansi.** CI menjalankan Spotless + unit test + lint + `verifySqlDelightMigration` + assemble release — bagus. Tetapi: 0 test tracker, 0 test migrasi, 0 test di `data/`/`presentation-widget/`, dan build lokal diblokir di VM ini sehingga semua verifikasi Stage 0–10 bergantung pada CI. Agent 12 harus menutup lubang ini sebelum Stage 3 (persistensi) dimulai.

## Lampiran — file kunci per area (jalan pintas)

| Area | File |
|---|---|
| Modul/katalog | `settings.gradle.kts`, `gradle/libs.versions.toml`, `gradle/bacabareng.versions.toml`, `app/build.gradle.kts` |
| Navigasi | `core/navigation/src/main/kotlin/bacabareng/core/navigation/AppRoutes.kt`, `app/src/main/java/bacabareng/core/navigation/AppNavGraph.kt`, `app/src/main/java/com/bacabareng/app/ui/home/HomeScreen.kt` |
| Domain | `domain/src/main/java/bacabareng/domain/manga/model/Manga.kt`, `domain/.../chapter/model/Chapter.kt`, `domain/.../track/model/Track.kt`, `domain/.../library/model/` |
| Persistensi | `data/src/main/sqldelight/bacabareng/data/*.sq`, `data/src/main/sqldelight/bacabareng/migrations/{1..20}.sqm`, `data/src/main/java/bacabareng/data/DatabaseBindings.kt` |
| Sumber | `source-api/src/main/kotlin/com/bacabareng/app/source/`, `app/src/main/java/com/bacabareng/app/source/AndroidSourceManager.kt`, `app/src/main/java/com/bacabareng/app/source/bundled/BundledSources.kt` |
| Tracker | `app/src/main/java/com/bacabareng/app/data/track/TrackerManager.kt`, `app/src/main/java/com/bacabareng/app/data/track/*/` |
| Backup | `app/src/main/java/com/bacabareng/app/data/backup/` |
| Network | `core/common/src/main/kotlin/com/bacabareng/app/network/NetworkHelper.kt`, `.../interceptor/RateLimitInterceptor.kt` |
| Background | `app/src/main/java/com/bacabareng/app/data/library/LibraryUpdateWorker.kt`, `app/src/main/java/com/bacabareng/app/data/download/DownloadWorker.kt`, `app/src/main/java/com/bacabareng/app/data/notification/Notifications.kt` |
| Tema/widget | `app/src/main/java/com/bacabareng/presentation/theme/colorscheme/BacaBarengColorScheme.kt`, `presentation-widget/src/main/java/bacabareng/presentation/widget/` |
| CI | `.github/workflows/build.yml`, `.github/workflows/release.yml` |
| Keputusan | `docs/DECISIONS.md` (#7 backup, #12 telemetri, #19 sumber bawaan, #20 Gradle lokal diblokir, #22 rombak UI) |
