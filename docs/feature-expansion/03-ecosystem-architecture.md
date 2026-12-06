# 03 — Ecosystem Architecture — BacaBareng Manga + Anime + Drama

- **Repo:** `Cukurikik/BacaBareng`, branch lokal `main` di `0c8c9c8126` (isi sama persis
  dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98` — snapshot push konektor;
  jangan force-push/rebase).
- **Tanggal:** 2026-12-06 ~21:40 WIB (perintah GAS owner 21:38 WIB).
- **Penulis:** Agent 01 — Repository Architecture Auditor (Stage 2).
- **Status:** Stage 2 — arsitektur & kontrak. **Riset + desain saja, bukan implementasi.
  Tidak ada kode produksi diubah, tidak ada commit/push, tidak ada `./gradlew` dijalankan**
  (build lokal diblokir — `docs/DECISIONS.md` #20; CI satu-satunya mesin verifikasi).
- **Dokumen pendamping (baca dulu):** `00-baseline.md` (Agent 12),
  `00-executive-plan.md` (§3–§9, Agent 00), `01-repository-inventory.md` (Agent 01),
  `02-feature-gap-analysis.md` (Agent 01), `04-provider-research.md` (Agent 09),
  `05-data-model-and-migrations.md` (Agent 08), `06-ui-ux-plan.md` (Agent 10),
  `security-privacy-review.md` §7 (Agent 11), `feature-acceptance-stage1.md`.
- **Keputusan arsitektur besar:** `adr/ADR-001`–`ADR-006` (direktori yang sama).
  Dokumen ini adalah peta; ADR adalah catatan keputusan yang mengikat.
- **Aturan yang mengikat dokumen ini:** `TASK_1.md` Stage 3, `TASK_2.md` §4 (batas
  arsitektur) + §7 Stage 2 (exit criteria) + §8 (template acceptance); `AGENTS.md`
  (jangan sentuh `gradle/`, jangan buka PR, jangan bicara atas nama owner);
  SEC-01 DEFERRED atas perintah owner 2026-12-06 21:26 WIB ("biarin saja hardcode itu") —
  aturan secret S1–S10 (`security-privacy-review.md` §7.3) berlaku untuk yang **baru**.

## 0. Ringkasan eksekutif

BacaBareng hari ini adalah **satu bounded context (manga) yang bekerja**, di atas
arsitektur berlapis yang sudah benar: `domain` (model + interface + interactor, tanpa
dependensi Android-UI) → `data` (implementasi repository SQLDelight) → `app`
(UI Compose + tracker + download + backup + sumber bawaan), dengan `source-api`
sebagai kontrak sumber yang dipakai ekstensi. Ekspansi ini **tidak merombak lapisan
itu**. Ia menambahkan **dua bounded context baru (anime, drama)** sebagai agregat
saudara manga — bukan sebagai turunan, bukan sebagai manga yang menyamar — plus
**satu proyeksi bersama yang tipis (`MediaItem`)** hanya untuk listing/search
tingkat tinggi, dan **satu lapisan adapter provider** yang membuat AniList (dan
provider apa pun) bisa dicoret/dicolok tanpa mengubah kontrak inti.

Tiga kalimat yang menentukan seluruh desain:

1. **Anime dan drama adalah agregat terpisah** (`AnimeSeries → Season → Episode`,
   `DramaShow → Season → Episode`) dengan tabel, repository, progres, dan status
   sendiri. Tidak ada `Chapter`/`Page` yang dipakai ulang untuk episode, tidak ada
   kolom `manga_track` yang dipakai ulang untuk progres tontonan (ADR-001).
2. **Satu-satunya hal yang dibagi ketiga media adalah identitas dan proyeksi baca.**
   `MediaId` + tabel `media_external_id` untuk identitas lintas provider, dan
   `MediaItem` sebagai proyeksi read-only yang dibangun di lapisan presentasi dari
   tiga repository — tidak pernah dipersistensikan, tidak pernah menjadi input
   operasi domain (ADR-002, ADR-005).
3. **Provider adalah adapter yang bisa dicabut.** Port (`domain/provider/`) stabil
   dan tanpa dependensi provider; adapter (`app/data/provider/`) satu per provider,
   masing-masing dengan auth, rate-limit, cache, dan error mapping sendiri; AniList
   adalah adapter opsional di belakang satu feature-flag, bukan dependensi domain
   (ADR-003). Persistensi tetap **SQLDelight `.sq`/`.sqm` satu-satunya** — bukan Room
   (ADR-004). **Tidak ada modul Gradle baru di Stage 3–4** — konteks baru hidup
   sebagai paket di dalam modul yang sudah ada sampai ada dua konsumen yang
   membuktikan perlunya pemisahan (ADR-006).

**Yang dokumen ini TIDAK putuskan** (diserahkan ke pemiliknya): detail field per
entitas (Agent 08, Stage 3/5), detail endpoint per provider (Agent 03–06 + 09,
Stage 4), desain layar (Agent 10, Stage 6), dan 8 keputusan owner yang masih
terbuka (§14 — AniList, OAuth, TMDB, monetisasi, backend sync, font, SEC-01,
keystore).

---

## 1. Verifikasi dari kode — keadaan arsitektur saat ini

Semua angka di bagian ini **dihitung ulang dari disk oleh Agent 01 pada Stage 2**
(`grep -rI --exclude-dir=.git`, tanpa `rg`), bukan dikutip dari dokumen Stage 0.
Bila angka di sini berbeda dengan Stage 0, angka di sinilah yang benar — alasannya
dicatat di §1.7 (diskrepansi D-01/D-02/D-03).

### 1.1 Modul Gradle + dependency graph sebenarnya

`settings.gradle.kts` memuat **18 modul** (bukan 20 — lihat §1.7): `:app`,
`:baseline-profile`, `:core-metadata`, `:core:archive`, `:core:common`, `:core:metro`,
`:core:navigation`, `:data`, `:domain`, `:i18n`, `:icons:custom-material-symbols`,
`:icons:material-symbols`, `:icons:simple-icons`, `:presentation-core`,
`:presentation-widget`, `:source-api`, `:source-local`, `:telemetry`.
`rootProject.name = "Bacabareng"`. Katalog tunggal `gradle/libs.versions.toml`
(Kotlin 2.5.0, AGP 9.5.3, Compose BOM 2026.12.00, Navigation 3 1.2.2, SQLDelight
2.4.1, Metro 1.6.1, Injekt 1.16.1, OkHttp 5.5.1, Apollo 5.2.0, Coil 3.6.3,
WorkManager 2.12.0, Paging 3.5.3, Glance 1.2.0) + `gradle/bacabareng.versions.toml`
untuk convention plugin (`android-sdk-min 26`, `compileSdk 37.2`, `targetSdk 36`,
NDK 29.0.14206865, Java 17). **Tidak ada Hilt** (0 hit) — jangan tambah Hilt.

File `.kt` per modul (di luar `.git` dan `build/` — total **982**):

| Modul | `.kt` | Modul | `.kt` |
|---|---|---|---|
| `app` | 671 | `presentation-core` | 40 |
| `domain` | 114 | `data` | 27 |
| `core/common` | 51 | `source-api` | 19 |
| `presentation-widget` | 11 | `source-local` | 7 |
| `core/archive` | 6 | `core/navigation` | 6 |
| `core/metro` | 4 | `baseline-profile` | 4 |
| `telemetry` | 3 | `core-metadata` | 2 |
| `i18n` | 0 (resource XML) | **Total** | **982** |

Arah dependensi yang terverifikasi dari `build.gradle.kts` tiap modul:

```mermaid
flowchart TD
    APP["app<br/>UI + tracker + download<br/>+ backup + bundled sources"]
    DATA["data<br/>repository impl<br/>SQLDelight"]
    DOMAIN["domain<br/>model + repo interface<br/>+ interactor"]
    SRCAPI["source-api<br/>Source / HttpSource<br/>SManga / SChapter / Page"]
    SRCLOCAL["source-local<br/>LocalSource"]
    PCORE["presentation-core<br/>komponen Compose bersama"]
    PWIDGET["presentation-widget<br/>widget Glance"]
    NAV["core:navigation<br/>NavKey + Navigator"]
    COMMON["core:common<br/>network + pref + cache"]
    METRO["core:metro<br/>DI wiring"]
    ARCHIVE["core:archive"]
    META["core-metadata"]
    I18N["i18n"]
    TELE["telemetry<br/>noop"]

    APP --> DOMAIN
    APP --> DATA
    APP --> SRCAPI
    APP --> SRCLOCAL
    APP --> PCORE
    APP --> PWIDGET
    APP --> NAV
    APP --> COMMON
    APP --> METRO
    APP --> ARCHIVE
    APP --> META
    APP --> I18N
    APP --> TELE
    DATA --> DOMAIN
    DATA --> SRCAPI
    DATA --> COMMON
    DATA --> METRO
    DOMAIN --> SRCAPI
    DOMAIN --> COMMON
    DOMAIN --> METRO
    SRCAPI --> COMMON
    SRCLOCAL --> SRCAPI
    PCORE --> COMMON
    PCORE --> I18N
    PWIDGET --> DOMAIN
    PWIDGET --> PCORE
    PWIDGET --> COMMON
    PWIDGET --> METRO
    PWIDGET --> I18N
    NAV --> PCORE
    COMMON --> METRO
    COMMON --> I18N
```

**Aturan arah yang berlaku hari ini dan dipertahankan:** `domain` tidak bergantung
pada `app`/`data`; `data` mengimplementasikan interface `domain`; `source-api`
adalah kontrak yang dipakai `app`, `domain`, `data`, dan ekstensi APK. **Tidak ada
siklus dependensi antar modul.** Setiap modul baru (bila kelak ada) wajib mematuhi
arah ini: tidak ada modul yang bergantung ke `app`, dan `domain` tidak pernah
bergantung ke modul yang membawa Android-UI atau provider konkret.

DI: Metro `@DependencyGraph` di `app/src/main/java/com/bacabareng/app/di/AppGraph.kt:59`
(`@DependencyGraph.Factory` di `:126`), `AppScope`, `@SingleIn`, `@ContributesBinding`
di implementasi repository (`data/.../DatabaseBindings.kt` menyediakan `SqlDriver` +
`Database`). Binding baru (repository anime/drama, adapter provider) mengikuti pola
yang sama: interface di `domain`, `@Inject @SingleIn(AppScope) @ContributesBinding`
di implementasi. **Tidak ada perubahan pada `AppGraph.kt` yang dibutuhkan di luar
penambahan binding** — graph tidak perlu dipecah di Stage 3–4 (lihat ADR-006).

### 1.2 Paket domain saat ini

`domain/src/main/java/bacabareng/domain/` — 16 subpaket, semuanya manga-sentris:

| Subpaket | Isi |
|---|---|
| `manga/` | model `Manga`, `MangaCover`, `MangaUpdate`, `SManga`; interactor (13); repository |
| `chapter/` | model `Chapter`, `ChapterSummary`; interactor (9); service `ChapterRecognition`, `MissingChapters` |
| `category/` | model `Category`; interactor (9) |
| `history/` | model + interactor `GetTotalReadDuration` dkk. (5) |
| `track/` | model `Track`; interactor (4); repository `TrackRepository` |
| `library/` | model `LibraryManga`, `LibrarySort`, `LibraryDisplayMode`; `search/` (`LibrarySearchAst/Lexer/Parser`) |
| `source/` | model `Source`, `StubSource`; service `SourceManager` (interface) |
| `updates/`, `upcoming/`, `release/` | model + interactor kalender/rilis manga |
| `extension/`, `download/`, `storage/`, `database/`, `backup/`, `common/` | model/repository/service pendukung |

**Tidak ada** subpaket `anime/`, `drama/`, `media/`, `provider/`, `activity/`,
`recommendation/`, `search/` (universal). Itu adalah celah yang diisi §3 — sebagai
paket baru di dalam `:domain`, bukan modul baru.

### 1.3 Kontrak source-api (yang TIDAK boleh diubah)

`source-api/src/main/kotlin/com/bacabareng/app/source/` — 19 file:

- `Source.kt` — `id: Long, name, lang, isBundled: Boolean = false, supportsLatest`.
- `CatalogueSource.kt` — `getPopularManga / getLatestUpdates / getSearchManga /
  getMangaUpdate / getPageList` (suspend, mengembalikan `MangasPage`/`SMangaUpdate`/
  `List<Page>`).
- `online/HttpSource.kt` — `HttpSource : CatalogueSource` (OkHttp + `fetchDocument`
  Jsoup); `online/ParsedHttpSource.kt`, `online/ResolvableSource.kt`.
- `model/SManga.kt` — `url, title, thumbnail_url?, artist?, author?, status: Int
  (UNKNOWN 0 / ONGOING 1 / COMPLETED 2 / LICENSED 3 / PUBLISHING_FINISHED 4 /
  CANCELLED 5 / ON_HIATUS 6), description?, genre: String?, update_strategy,
  initialized, memo: JsonObject`.
- `model/SChapter.kt` — `url, name, chapter_number: Float, scanlator?, date_upload:
  Long, memo: JsonObject`.
- `model/Page.kt`, `MangasPage.kt`, `Filter.kt`, `FilterList.kt`, `SMangaUpdate.kt`,
  `UpdateStrategy.kt`.

**Keputusan: kontrak ini dibekukan untuk manga dan ekstensi.** Kontrak ini adalah
API publik yang dipakai ekstensi APK pihak ketiga (arsitektur Mihon) — mengubah
`SManga`/`SChapter`/`CatalogueSource` akan mematahkan ekstensi yang sudah terpasang.
Anime/drama **tidak** mendapatkan `AnimeSource : CatalogueSource` dan **tidak**
mendapatkan `getPageList()` yang dipaksa. Mereka mendapatkan kontrak sendiri
(§6.2) yang hidup berdampingan, bukan sebagai turunan `CatalogueSource`.

### 1.4 AndroidSourceManager + 9 bundled sources

`app/src/main/java/com/bacabareng/app/source/AndroidSourceManager.kt`
(`@Inject @SingleIn(AppScope) @ContributesBinding`, implements
`domain/source/service/SourceManager`): menggabungkan **3 lapis** menjadi satu
`Map<Long, Source>` (`sourcesMapFlow`, `:42`, `:52–76`):

1. `LocalSource.ID → localSource` (`source-local/`, ID tetap);
2. `BundledSources.all()` difilter toggle `enabledContentWarnings`
   (`SourcePreferences`);
3. ekstensi dari `ExtensionManager.loadedExtensionsFlow`.

API: `get / getOrStub / getAll / getOnlineSources / getStubSources`; `getOrStub`
membuat `StubSource` bila sumber belum terpasang (agar pustaka tetap menampilkan
entri dari sumber yang dihapus).

`BundledSources.kt:19–27` — 9 sumber (`MangatoonSource`, `KomikDewasaSource`,
`KomikuSource`, `ZhuxiManhwaSource`, `LsScanlationSource`, `AsuraScansSource`,
`ThriveSource`, **`AnoboySource` (anime)**, **`JucelebritySource` (drama/TV)**).

**Bukti pola topeng (terverifikasi dari kode, bukan dari dokumen):**

- `AnoboySource.kt:29` — `class AnoboySource : BundledHttpSource()`; `:68`
  `override suspend fun getPageList(chapter: SChapter): List<Page> = emptyList()`;
  `:128` `parseEpisodes(document): List<SChapter>` (nama `"Episode $number"`,
  `chapterNumber = number`); `:142` `fetchAllEpisodes(seriesUrl)` (50 episode/halaman).
- `JucelebritySource.kt:78` — `getPageList() = emptyList()`; `:133–148`
  `seasonEpisode(label)` mem-parsing `"Season $season Episode $episode"` dari
  **string nama chapter** (`name = if (season <= 1) "Episode $episode" else
  "Season $season Episode $episode"`).

Konsekuensi arsitektural: hari ini `Chapter.chapterNumber: Double`
(`domain/.../chapter/model/Chapter.kt`) adalah satu-satunya "nomor episode" yang
ada, `Chapter.user_read` adalah satu-satunya "sudah ditonton", dan
`Chapter.user_last_page_read` tidak bermakna untuk episode. **Pola ini dihentikan
di Stage 2 dan tidak diperluas** — sumber anime/drama baru dilarang memakai
`SChapter` sebagai episode (ADR-001). Anoboy/Jucelebrity sendiri dimigrasikan ke
kontrak baru pada Stage 6 (bukan Stage 3): favorit manga-Anoboy lama ditautkan ke
entri anime baru lewat `media_external_id` + `manga_id` tautan (§7.3), bukan
dihapus dan bukan diduplikasi.

### 1.5 TrackerManager + model Track (manga-only, terverifikasi)

`app/src/main/java/com/bacabareng/app/data/track/TrackerManager.kt` — konstruktor
menerima **12** tracker (`MyAnimeList, Anilist, Kitsu, Shikimori, Bangumi, Komga,
MangaUpdates, Kavita, Suwayomi, Hikka, MangaBaka, Comick`) dan `trackers = listOf(...)`
dalam urutan itu (`:35–50`); `loggedInTrackers()`, `get(id: Long)`,
`getAll(ids: Set<Long>)`. Lihat §1.7 D-03 untuk asal angka "13".

Model ada **dua lapis** (fakta yang harus diketahui perancang adapter baru):

- Domain: `domain/.../track/model/Track.kt` — `id, mangaId, trackerId, remoteId:
  Long, libraryId: Long?, title, lastChapterRead: Double, totalChapters: Long,
  status: Long, score: Double, remoteUrl, startDate/finishDate: Instant?, private:
  Boolean`.
- Data: `app/.../data/database/models/Track.kt` — interface `Track : Serializable`
  dengan `manga_id, tracker_id, remote_id, last_chapter_read: Double, total_chapters,
  score, status, started_reading_date, finished_reading_date, tracking_url, private`
  + `copyPersonalFrom(other)`.

Kontrak `Tracker` (`app/.../data/track/Tracker.kt`) adalah **kontrak manga secara
menyeluruh**: `update(track: Track, didReadChapter: Boolean = false)`,
`bind(track, hasReadChapters)`, `register(item: Track, mangaId: Long)`,
`setRemoteLastChapterRead(track, chapterNumber: Int)`,
`setRemoteScore / setRemoteStartDate / setRemoteFinishDate / setRemotePrivate`,
`getReadingStatus() / getRereadingStatus() / getCompletionStatus()`,
`getStatusList(): List<Long>`, `supportsReadingDates`, `supportsPrivateTracking`.
`BaseTracker.kt:109–164` mengimplementasikan sebagian besar metode ini sekali untuk
semua tracker (termasuk `updateRemote` di `Dispatchers.IO`).

**Temuan arsitektur (menentukan §6.3):** interface `Tracker` **tidak dapat diperluas
dengan aman** untuk episode. Menambahkan `setRemoteLastEpisodeWatched` ke `Tracker`
akan memaksa 12 implementasi manga (termasuk Komga/Kavita/Suwayomi yang self-hosted
dan tidak punya konsep episode anime) mengimplementasikan metode yang tidak mereka
miliki, dan akan mengikat semantik episode ke `Track.last_chapter_read: Double`
yang salah satuan. Karena itu F12 memakai **interface baru yang aditif**
(`WatchTracker`, §6.3) — tracker yang mendukung anime mengimplementasikan keduanya,
yang tidak mendukung tetap hanya `Tracker`. `BaseTracker` tidak diubah.

Persistensi tracking: `manga_track.sq` (`UNIQUE(manga_id, tracker_id)`, FK cascade
ke `manga`, indeks `(tracker_id, remote_id)`). **Tidak dipakai ulang untuk
anime/drama** — tabel `anime_track` / `drama_track` baru (§5).

### 1.6 Navigasi (Navigation 3) — terverifikasi

- Rute: `core/navigation/src/main/kotlin/bacabareng/core/navigation/AppRoutes.kt`
  (144 baris).
- Graph: `app/src/main/java/bacabareng/core/navigation/AppNavGraph.kt` (212 baris).
- Tab utama: `app/src/main/java/com/bacabareng/app/ui/home/HomeScreen.kt:64` —
  `sealed interface TopLevelRoute : NavKey` dengan 5 `data object`: `Library`,
  `Updates`, `History`, `Browse`, `More` (`:73–122`). **Sudah penuh 5/5** (batas M3).
- `Navigator` (`core/navigation/.../Navigator.kt`): `NavBackStack<NavKey>`
  (`push/replace/popTo/replaceAll`, `rememberSaveableStateHolderNavEntryDecorator`).
- Tidak ada rute Anime/Drama/Episode/Season/Watchlist/Calendar/Recommendations —
  semua rute bermuatan `mangaId`/`sourceId`.

Rute baru anime/drama didefinisikan sebagai `NavKey` di `AppRoutes.kt` + `entry<>`
di `AppNavGraph.kt` (kepemilikan Agent 10, Stage 6), mengikuti preseden yang sudah
ada: `Settings*Screen` membuktikan `NavKey` boleh dideklarasikan di luar
`AppRoutes.kt` (lihat §1.7 D-02) — tetapi untuk rute media baru, **pusatkan di
`AppRoutes.kt`** agar graph dapat diaudit dari satu file.

### 1.7 Diskrepansi Stage 0 — SELESAI (D-01, D-02, D-03)

Semua diskrepansi yang dicatat `00-executive-plan.md` §9 dan `00-baseline.md` §7
**ditutup di Stage 2 ini dengan hitungan dari kode**. Tidak ada yang dilempar ke
Stage 10 lagi, kecuali pembuktian eksekusi CI (yang memang hanya bisa dilakukan
Stage 10 — lihat catatan D-01 butir 4).

#### D-01 — Total test 196/210 vs "94 PASSED" — SELESAI

| Hitungan | Nilai | Metode |
|---|---|---|
| File test `src/test` | **24** | `find app/src/test domain/src/test core/common/src/test -name '*.kt'` |
| `@Test` | **194** | `grep -rI -h '@Test'` atas ketiga direktori = 194 baris |
| `@ParameterizedTest` | **2** | `DownloadProviderTest.kt` (2 metode) |
| **Metode test** | **196** = 194 + 2 | — |
| **Invokasi** | **210** = 194 + (2 × 8 kasus `MethodSource "chapters"`) | 8 `Arguments.of(...)` per metode |
| Per modul | app 78 `@Test` + 2 param = 80 metode / **94 invokasi**; domain 93; core/common 23 | `grep -c` per modul, cocok dengan tabel per file `00-baseline.md` §2.2 |
| **"94 PASSED" di CI run 47652867675** | **= modul `:app` saja** (78 + 16 = 94) | Bukan total repo |

Kesimpulan D-01:

1. **Agent 12 benar** (196 metode / 210 invokasi / 24 file). Klaim "94" sebagai
   total repo adalah **salah** — 94 adalah invokasi modul `:app` saja; domain (93)
   dan core/common (23) tidak tercakup dalam angka itu.
2. **Asal selisih "25 file" Agent 01:** Agent 01 menghitung 25 file `src/test`
   — hitungan ulang dari disk menunjukkan **24** file test. File ke-25 adalah
   kekeliruan hitung yang kemungkinan berasal dari 3 file benchmark
   `baseline-profile/src/main/` (`BaselineProfileGenerator.kt`,
   `StartupBenchmarks.kt`, `StartupProfileGenerator.kt`) yang memuat **6 kemunculan
   `@Test` di `src/main`** — itu benchmark, bukan unit test, dan tidak boleh
   dihitung sebagai test (sesuai `01-repository-inventory.md` §12.1 yang sudah
   mencatatnya dengan benar sebagai "bukan unit test").
3. **Asal selisih "1.313 vs 982 file `.kt`":** 1.313 adalah hitungan **termasuk
   `build/`** (kode generated SQLDelight/Compose/Metro); 982 adalah hitungan di
   luar `.git` dan `build/`. Angka yang benar untuk ukuran kode sumber adalah
   **982**; 1.313 hanya benar bila dihitung bersama artefak build.
4. **Yang masih terbuka untuk Stage 10 (bukan untuk arsitektur):** pembuktian
   eksekusi — menghitung ulang baris `PASSED` **per modul** dari log/XML test
   report CI run hijau, dan memperbaiki workflow agar test report diunggah juga
   saat hijau (`build.yml` langkah 10 hanya mengunggah bila gagal, tanpa
   `always()`). Arsitektur tidak bergantung pada hasil hitungan itu.

#### D-02 — Entri nav graph 45 vs 33 — SELESAI

| Hitungan | Nilai | Metode |
|---|---|---|
| `entry<>` di `AppNavGraph.kt` | **45** | `grep -c 'entry<'` = 45 (baris 52–209) |
| Deklarasi `NavKey` di `AppRoutes.kt` | **35** | `grep -c 'data object\|data class'` = 35 |
| Deklarasi `NavKey` di luar `AppRoutes.kt` | **10** | 10 layar pengaturan di `app/.../presentation/more/settings/screen/` |
| **Total kunci rute** | **45** = 35 + 10 | Cocok persis dengan jumlah `entry<>` |

Kesimpulan D-02: **Agent 10 benar** (45 entry). Angka "33" Agent 01 salah hitung
(35 deklarasi di `AppRoutes.kt`, bukan 33). Selisih 45 − 35 = 10 dijelaskan penuh:
`SettingsMainScreen` (`SettingsMainScreen.kt:62`, `data object ... : NavKey`) +
9 sub-layar pengaturan yang mengimplementasikan `SearchableSettings : NavKey`
(`SearchableSettings.kt:13`): Advanced, Appearance, Browse, Data, Download,
Library, Reader, Security, Tracking. `SettingsSearchRoute` sendiri sudah termasuk
dalam 35 di `AppRoutes.kt`. **Tidak ada rute yang hilang dan tidak ada entri ganda.**
Implikasi untuk ekspansi: pola "NavKey di luar AppRoutes.kt" sudah ada presedennya,
tetapi rute media baru tetap dipusatkan di `AppRoutes.kt` (§1.6) agar graph
tetap dapat diaudit dari satu tempat — pengecualian pengaturan tidak dijadikan pola.

#### D-03 — Jumlah tracker 12 vs "13 layanan" — SELESAI (Stage 1)

`TrackerManager.kt:35–50` memuat **12** tracker dalam `trackers = listOf(...)`.
Angka "13" Agent 12 berasal dari menghitung **direktori** di
`app/.../data/track/` — ada 13 subdirektori, tetapi yang ke-13 adalah `model/`
(`TrackSearch.kt` dkk.), bukan layanan tracker. **Jawaban: 12 tracker, 13
direktori (12 layanan + 1 paket model).** Tidak ada tracker ke-13 yang
bersembunyi di luar manager.

---

## 2. Prinsip arsitektur (mengikat Stage 3–8)

| # | Prinsip | Artinya di repo ini |
|---|---|---|
| P1 | **Bounded context per media** | Manga, anime, drama adalah tiga agregat dengan identitas, tabel, repository, progres, dan status sendiri. Tidak ada pewarisan antar agregat media, tidak ada tabel bersama untuk progres. |
| P2 | **Aditif + backward-compatible** | Kontrak yang sudah ada (`source-api`, `Tracker`, `manga`/`chapter`, backup `.tachibk`, rute navigasi) tidak diubah secara breaking. Yang baru ditambahkan sebagai interface/tabel/rute baru. Satu-satunya pengecualian yang diizinkan adalah migrasi data Anoboy/Jucelebrity (Stage 6) — dan itu pun tautan, bukan hapus. |
| P3 | **Tanpa abstraksi tanpa 2 use case** | Tidak ada interface/kelas abstrak/mapper generik yang dibuat "untuk nanti". Setiap abstraksi bersama di §4–§6 mencantumkan minimal 2 use case konkret yang sudah ada (mis. `WatchStatus` dipakai F15 + F22; `MediaItem` dipakai F25 + F26). Bila hanya 1 use case, duplikasi kecil yang eksplisit lebih baik daripada abstraksi prematur. |
| P4 | **Local-first, sync kemudian** | Semua fitur F11–F26 bekerja penuh tanpa backend dan tanpa akun. Sinkronisasi antar-perangkat (F07) adalah lapisan opsional di atas state lokal yang sudah benar — bukan prasyarat fitur mana pun. Tanpa keputusan backend owner, F07 tetap berupa kontrak (§8), bukan implementasi. |
| P5 | **Domain tidak tahu provider** | `domain` tidak mengimpor nama provider apa pun (AniList, TMDB, TVmaze, Kitsu, …). Provider hanya dikenal lewat port generik (`MetadataProvider`, `WatchTracker`) + `providerId: String` opaque. Satu-satunya tempat nama provider muncul: adapter di `app`, registry di DI, dan string UI atribusi. |
| P6 | **NULL = tidak diketahui** | Preseden `19.sqm`: `0` sebagai "tidak diketahui" adalah bug (terbaca 1970). Semua tanggal/jumlah baru memakai NULL untuk unknown. Jangan ulangi pola `0`. |
| P7 | **Jujur soal data** | Tidak ada rating/jumlah pembaca/rekomendasi/pilihan editor tanpa data (`DECISIONS.md` #18, `06-ui-ux-plan.md` §3.2). State kosong yang jujur; tanggal tayang yang tidak diketahui tampil sebagai "belum diketahui", bukan tanggal karangan; ketersediaan dibedakan tegas antara "metadata ada" vs "legal tersedia" (§7.6). |
| P8 | **Satu pemilik per file/batas** | Batas modul di §3 adalah kepemilikan: perubahan skema hanya lewat Agent 08 (Stage 3); adapter provider hanya lewat Agent 03–06 (Stage 4); layar hanya lewat Agent 10 (Stage 6). Arsitektur ini tidak mengubah kepemilikan file Stage 0 — ia memberi tiap pemilik batas yang tidak tumpang tindih. |
| P9 | **Kegagalan satu provider ≠ kegagalan fitur** | Pencarian, kalender, dan rekomendasi bersifat partial-by-design: satu provider gagal → bagian itu menampilkan error lokal, sisanya tetap tampil. Tidak ada `throw` yang merambat dari adapter ke UI tanpa diubah menjadi `ProviderResult` (§6.4). |

---

## 3. Peta modul target — batas, kepemilikan, arah dependensi

### 3.1 Tidak ada modul Gradle baru di Stage 3–4 (ADR-006)

Target Stage 3–8 memakai **18 modul yang sudah ada**. Konteks baru hidup sebagai
**paket** di dalam modul yang sudah ada. Modul Gradle baru hanya dibuat bila salah
satu pemicu di ADR-006 terpenuhi (dua konsumen independen, dependensi yang
berkonflik, atau isolasi build yang terukur) — bukan karena "rapi di diagram".

### 3.2 Kepemilikan modul untuk ekspansi

| Modul | Pemilik baru (ekspansi) | Yang tinggal di sana | Yang DILARANG di sana |
|---|---|---|---|
| `:domain` | Agent 01 (kontrak) + 08 (skema) | `media/` (MediaId/MediaItem/ExternalId/WatchStatus), `anime/`, `drama/`, `provider/` (port), `activity/`, `search/` (use-case universal), `recommendation/` (aturan lokal) | Nama provider konkret; OkHttp/Apollo; Android-UI; SQL |
| `:data` | Agent 08 | `.sq` baru + repository impl (`AnimeRepositoryImpl`, `DramaRepositoryImpl`, `MediaRepositoryImpl`, `ActivityRepositoryImpl`) + mapper + `DatabaseBindings` (adapter kolom baru) | Logika provider HTTP; logika UI |
| `:app` | Agent 03–06 (adapter) + 07 (unified) + 10 (layar) | `data/provider/<nama>/` (adapter metadata + tracker), `data/track/` (WatchTracker impl), worker + notifikasi tayang, `AppNavGraph` entries, layar Compose anime/drama/unified | Definisi skema (itu `:data`); kontrak domain (itu `:domain`) |
| `:source-api` | — (dibekukan) | Kontrak manga + ekstensi, **tidak berubah** | Kontrak anime/drama — jangan taruh di sini |
| `:source-local` | — | `LocalSource` (tetap manga) | — |
| `:presentation-core` | Agent 10 | Komponen bersama lintas media **setelah** dipakai ≥3 layar: `MediaCard`, `MediaStatusChip`, `EpisodeRow`, `SeasonPicker` | Logika domain; fetch jaringan |
| `:presentation-widget` | Agent 07 | Widget Glance baru (Lanjut Tonton, kalender tayang) — baca dari cache/repository, **tanpa fetch jaringan** (preseden widget sekarang) | Fetch jaringan dari widget |
| `:core:navigation` | Agent 10 | `NavKey` media baru di `AppRoutes.kt` | Layar (itu `:app`) |
| `:core:common` | Agent 01/08 | Taksonomi error provider bersama (`ProviderError`), rate-limit (`RateLimitInterceptor` — sudah ada), cache TTL (`TtlDiskCache` — sudah ada), `NetworkHelper` | Logika per-provider (rate spesifik provider tinggal di adapter) |
| `:core:metro` | — | Wiring DI (tidak berubah kecuali binding baru) | — |
| `:i18n` | Agent 10 | String baru base-ID + EN dalam commit yang sama | String hardcode di composable |

### 3.3 Diagram arsitektur modul target

```mermaid
flowchart LR
    subgraph UI["Presentation — app + presentation-core + presentation-widget"]
        LIB["LibraryTab<br/>unified + segmen media"]
        DET["Detail Manga / Anime / Drama"]
        DISC["Discover / GlobalSearch"]
        CAL["Calendar<br/>musiman + rilis"]
        ACT["Activity Timeline"]
        SET["Settings / Tracker Hub"]
    end
    subgraph APP["app — application layer"]
        VM["ViewModel + StateFlow<br/>per layar"]
        NAVG["AppNavGraph<br/>45 entry + rute baru"]
        ADAPT["Provider adapters<br/>app/data/provider/*"]
        WATCH["WatchTracker impl<br/>app/data/track/*"]
        WORK["Workers + Notifikasi<br/>LibraryUpdate / Airing"]
    end
    subgraph DOM["domain — ports + agregat"]
        MEDIA["media/<br/>MediaId, MediaItem<br/>ExternalId, WatchStatus"]
        ANIME["anime/<br/>AnimeSeries/Season/Episode"]
        DRAMA["drama/<br/>DramaShow/Season/Episode"]
        MANGA["manga/ chapter/<br/>track/ library/"]
        PORT["provider/<br/>MetadataProvider<br/>WatchTracker ports"]
        USE["use-case<br/>search / activity<br/>recommendation"]
    end
    subgraph DAT["data — SQLDelight"]
        REPO["Repository impl<br/>Anime / Drama / Media<br/>Activity"]
        SQ[".sq baru<br/>anime_* drama_*<br/>media_external_id<br/>activity_event"]
    end
    subgraph EXT["Luar aplikasi"]
        PROV["Provider HTTP<br/>TVmaze / TMDB / Kitsu<br/>AniList opsional"]
        TRK["Tracker OAuth<br/>AniList / MAL / Kitsu ..."]
        BKP["Backup .tachibk"]
    end

    LIB --> VM
    DET --> VM
    DISC --> VM
    CAL --> VM
    ACT --> VM
    SET --> VM
    VM --> MEDIA
    VM --> ANIME
    VM --> DRAMA
    VM --> MANGA
    VM --> USE
    VM --> NAVG
    ADAPT --> PORT
    ADAPT --> PROV
    WATCH --> PORT
    WATCH --> TRK
    WORK --> ANIME
    WORK --> DRAMA
    REPO --> MEDIA
    REPO --> ANIME
    REPO --> DRAMA
    REPO --> SQ
    USE --> PORT
    USE --> REPO
    REPO --> BKP
```

**Arah dependensi (membaca diagram dari atas ke bawah):** UI → ViewModel → domain
(agregat + port + use-case) → data (repository impl → SQLDelight). Adapter provider
di `app` mengimplementasikan port `domain` dan berbicara ke HTTP — adapter tidak
pernah diimpor oleh `domain` atau `data`. Tidak ada panah yang mengarah ke atas.
Satu-satunya pengecualian yang sudah ada dan dipertahankan: `TrackerManager` di
`app` diinjeksi ke interactor app (`AddTracks`, `RefreshTracks`,
`SyncChapterProgressWithTrack` di `app/.../domain/track/interactor/`) — pola yang
sama dipakai untuk `WatchTracker` (§6.3).

---

## 4. Bounded context & agregat

### 4.1 Tiga agregat media — saudara, bukan turunan

```mermaid
flowchart TD
    subgraph MANGA_CTX["Manga — SUDAH ADA"]
        M["Manga<br/>id, source, url, title<br/>author, genre, status<br/>favoriteAt, viewerFlags"]
        C["Chapter<br/>id, mangaId, url, name<br/>chapterNumber: Double<br/>read, bookmark<br/>lastPageRead"]
        P["Page — runtime only<br/>TIDAK dipersistensikan"]
        M --> C
        C --> P
    end
    subgraph ANIME_CTX["Anime — BARU"]
        AS["AnimeSeries<br/>id, titles, studio<br/>genres, status, format<br/>startDate, endDate"]
        ASE["AnimeSeason<br/>id, seriesId<br/>seasonNumber, title?"]
        AE["AnimeEpisode<br/>id, seasonId<br/>episodeNumber, title?<br/>airingAt?, duration?"]
        AP["AnimeWatchProgress<br/>episodeId, watched<br/>watchedAt?, rewatchCount"]
        AW["AnimeWatchStatus<br/>seriesId, status<br/>WatchStatus"]
        AS --> ASE
        ASE --> AE
        AE --> AP
        AS --> AW
    end
    subgraph DRAMA_CTX["Drama — BARU"]
        DS["DramaShow<br/>id, titles, country<br/>genres, status<br/>firstAirDate, lastAirDate"]
        DSE["DramaSeason<br/>id, showId<br/>seasonNumber, title?"]
        DE["DramaEpisode<br/>id, seasonId<br/>episodeNumber, title?<br/>airDate?, runtime?"]
        DP["DramaWatchProgress<br/>episodeId, watched<br/>watchedAt?"]
        DW["DramaWatchStatus<br/>showId, status<br/>WatchStatus"]
        DS --> DSE
        DSE --> DE
        DE --> DP
        DS --> DW
    end
    subgraph SHARED["Dibagi — tipis, baca-saja"]
        MI["MediaItem<br/>proyeksi read-only<br/>§4.3"]
        MID["MediaId<br/>type + localId"]
        EXT["ExternalId<br/>provider + externalId"]
    end
    MANGA_CTX -.->|"proyeksi"| MI
    ANIME_CTX -.->|"proyeksi"| MI
    DRAMA_CTX -.->|"proyeksi"| MI
    MI --> MID
    MID --> EXT
```

**Aturan agregat (mengikat):**

- **Tidak ada kelas dasar bersama** untuk `Manga`/`AnimeSeries`/`DramaShow`, dan
  tidak ada kelas dasar bersama untuk `Chapter`/`AnimeEpisode`/`DramaEpisode`.
  Kesamaan bentuk (judul, cover, status) adalah kebetulan tampilan, bukan
  kesamaan domain — menyatukannya akan memaksa satu agregat menanggung field
  agregat lain (mis. `lastPageRead` pada episode, `seasonNumber` pada chapter).
- **Satu-satunya enum status yang dibagi anime+drama adalah `WatchStatus`**
  (`Watching / Planning / Paused / Completed / Dropped / Custom?` — varian final
  diputuskan Agent 08): 2 use case konkret (F15 watchlist anime + F22 watchlist
  drama) dengan semantik yang identik. Manga **tidak** memakai `WatchStatus` —
  status baca manga tetap `read/bookmark` + `Track.status: Long` per-tracker.
- **Episode tanpa season konvensional** (miniseri, antologi — F24): `DramaSeason`
  boleh berisi satu season implisit (`seasonNumber = 1`, `title = null`) yang dibuat
  otomatis saat show diimpor tanpa data season; aturan ini diputuskan final di
  Stage 3 (Agent 08), bukan di sini. Anime memakai aturan yang sama untuk
  film/ONA satu episode.
- **Nomor episode fleksibel:** `episodeNumber` bukan integer sederhana — simpan
  sebagai angka desimal + `episodeType` (Regular / Special / OVA / Movie / Recap)
  + `sortOrder` terpisah untuk urutan tampil. Episode spesial **tidak** dihitung
  ke total episode untuk persen selesai (aturan F14/F20, sudah diputuskan
  Stage 0). Detail field di Agent 08.

### 4.2 Apa yang bisa diperluas dari interface bersama yang ada — hasil investigasi

| Interface bersama yang ada | Bisa diperluas aman? | Putusan |
|---|---|---|
| `CatalogueSource` / `HttpSource` / `SManga` / `SChapter` / `Page` (`source-api`) | **Tidak.** Kontrak publik ekstensi; `SChapter.chapter_number: Float` + `Page` mengasumsikan halaman yang bisa dibaca. | **Dibekukan.** Anime/drama memakai kontrak baru (§6.2). Anoboy/Jucelebrity dimigrasikan ke kontrak baru Stage 6. |
| `Tracker` + `BaseTracker` (`app/data/track/`) | **Tidak.** Manga secara menyeluruh (§1.5): `mangaId`, `lastChapterRead`, `didReadChapter`. | **Interface baru `WatchTracker`** (§6.3). `BaseTracker` tidak diubah; transport OAuth dipakai ulang. |
| `TrackRepository` (`domain/track/repository/`) | **Tidak** untuk episode — terikat `Track.mangaId`. | Repository baru `AnimeTrackRepository` / `DramaTrackRepository` (atau satu `WatchTrackRepository` dengan `MediaId` — diputuskan Agent 08; rekomendasi awal: dua repository terpisah, satu per media, mengikuti pola `TrackRepository`). |
| `MangaRepository` / `ChapterRepository` | **Tidak** — query `.sq` manga mengasumsikan semantik chapter (`getChapterSummaryByMangaId`, view, backup). | Repository baru per media (§5). |
| `SourceManager` / `AndroidSourceManager` | **Sebagian, ya — untuk katalog.** `SourceManager.get/getAll/getOnlineSources` adalah registry sumber generik; sumber katalog anime/drama yang berbentuk katalog (Anoboy) memang sudah hidup di sini. | **Registry katalog tetap di `SourceManager`** untuk sumber katalog (termasuk Anoboy/Jucelebrity setelah migrasi kontrak). Tetapi **metadata provider (TVmaze/TMDB) dan tracker anime bukan `Source`** — mereka adapter di `domain/provider/` (§6.2), bukan entri `AndroidSourceManager`. Garisnya: `Source` = katalog yang bisa di-browse per-sumber; `MetadataProvider` = API metadata terstruktur. |
| `LibraryManga` / `LibrarySort` / `LibraryDisplayMode` | **Tidak langsung.** Agregasi pustaka manga (`LibraryManga` = manga + unreadCount + readCount + totalChapters). | **Proyeksi baru `MediaItem`** (§4.3) + `LibraryViewModel` agregasi di presentasi (ADR-005). `LibrarySort` dipakai ulang sebagai pola (bukan sebagai tipe) untuk sort watchlist. |
| `HistoryRepository` (`history.sq`) | **Tidak** untuk event tontonan — satu baris per chapter + `read_duration` kumulatif. | Tabel `activity_event` baru untuk timeline unified F28 (§5); `history` tetap manga. |
| `CategoryRepository` (`category` + `manga_category`) | **Ya, sebagian.** Kategori manual adalah koleksi per-manga hari ini. | Koleksi manual lintas media diputuskan Stage 3: **opsi A (direkomendasikan)** — `manga_category` tetap manga; koleksi unified adalah agregasi presentasi atas kategori per-media + `smart_collection` baru (F03). Jangan ubah `manga_category` menjadi polimorfik. |
| `RateLimitInterceptor` (`core/common`) | **Ya.** Pembatas laju per-host sudah ada. | Dipakai ulang oleh semua adapter provider; batas spesifik provider dikonfigurasi di adapter, bukan di interceptor. |
| `TtlDiskCache` (`core/common`) | **Ya.** Cache disk TTL sudah ada + 22 test. | Pola cache metadata provider (F10/F11/F19) memakai ini; TTL per provider dicatat di adapter (§6.4). |
| `Navigator` / `NavKey` | **Ya.** | Rute media baru sebagai `NavKey` baru (§1.6). |

### 4.3 MediaItem — proyeksi bersama, hanya untuk listing/search

`MediaItem` adalah **proyeksi read-only** yang dibangun di lapisan presentasi
(use-case `GetUnifiedLibrary` / `UniversalSearch`, §7) dari tiga repository.
Definisi arsitektural (detail field di Agent 08):

```kotlin
// domain/media/MediaItem.kt — PROYEKSI, bukan entitas. Tidak dipersistensikan.
enum class MediaType { MANGA, ANIME, DRAMA }

data class MediaId(val type: MediaType, val localId: Long)

data class MediaItem(
    val id: MediaId,
    val type: MediaType,
    val title: String,
    val coverUrl: String?,
    val statusLine: String?,        // "Ongoing · 12 episode" — teks tampil, bukan state
    val progressSummary: ProgressSummary?, // rasio + label, dihitung dari agregat asal
    val providerAttribution: String?,      // "TVmaze" / "Anoboy" / null bila lokal
)
```

Aturan `MediaItem` (ADR-002):

- Dibangun dari agregat asal **setiap kali dibutuhkan** (atau dari cache memori
  ber-TTL pendek di ViewModel) — tidak ada tabel `media_item`, tidak ada sinkron
  tulis ke tiga agregat lewat `MediaItem`.
- **Tidak pernah menjadi parameter** operasi domain (tandai baca/tonton, ubah status,
  hapus, sync). Operasi selalu memakai ID agregat asal (`mangaId`, `animeSeriesId`,
  `dramaShowId`) + repository asal.
- `progressSummary` hanya menampilkan apa yang sudah dihitung agregat asal
  (`readCount/totalChapters`, episode ditonton/total episode reguler) — tidak
  menghitung ulang dari `MediaItem`.
- Bila satu media ada di dua agregat (mis. manga Anoboy lama + anime baru hasil
  migrasi), keduanya tampil sebagai dua `MediaItem` berbeda sampai pengguna
  menautkan/migrasi (F09) — jangan gabung diam-diam di proyeksi.

---

## 5. Model data — ER (existing + baru)

Skema saat ini: SQLDelight v20, 9 tabel (`manga`, `chapter`, `category`,
`manga_category`, `history`, `manga_track`, `source`, `excluded_scanlator`,
`extension_store`) + 3 view (`libraryView`, `updatesView`, `historyView`).
Detail kolom existing: `05-data-model-and-migrations.md` §2. Diagram di bawah
menunjukkan **relasi** (bukan seluruh kolom — kolom lengkap di Agent 08, Stage 3).

```mermaid
erDiagram
    source ||--o{ manga : "source_id"
    manga ||--o{ chapter : "manga_id FK CASCADE"
    manga ||--o{ manga_track : "manga_id FK CASCADE"
    manga ||--o{ history : "manga_id FK CASCADE"
    chapter ||--o{ history : "chapter_id UNIQUE FK"
    manga ||--o{ manga_category : "manga_id"
    category ||--o{ manga_category : "category_id"
    manga ||--o{ excluded_scanlator : "manga_id"

    manga ||--o{ media_external_id : "tautan opsional"
    anime_series ||--o{ media_external_id : "tautan opsional"
    drama_show ||--o{ media_external_id : "tautan opsional"
    anime_series ||--o{ anime_season : "series_id FK CASCADE"
    anime_season ||--o{ anime_episode : "season_id FK CASCADE"
    anime_episode ||--o{ anime_watch_progress : "episode_id FK CASCADE"
    anime_series ||--o{ anime_watch_status : "series_id FK CASCADE"
    anime_series ||--o{ anime_track : "series_id FK CASCADE"
    anime_series ||--o{ anime_schedule : "series_id FK CASCADE"
    drama_show ||--o{ drama_season : "show_id FK CASCADE"
    drama_season ||--o{ drama_episode : "season_id FK CASCADE"
    drama_episode ||--o{ drama_watch_progress : "episode_id FK CASCADE"
    drama_show ||--o{ drama_watch_status : "show_id FK CASCADE"
    drama_show ||--o{ drama_track : "show_id FK CASCADE"
    drama_show ||--o{ drama_schedule : "show_id FK CASCADE"
    media_relation ||--o{ anime_series : "dari"
    media_relation ||--o{ manga : "ke"
    media_relation ||--o{ drama_show : "ke"
    activity_event ||--o{ manga : "ref opsional"
    activity_event ||--o{ anime_series : "ref opsional"
    activity_event ||--o{ drama_show : "ref opsional"
    smart_collection ||--o{ manga_category : "terpisah"
    media_availability ||--o{ anime_series : "ref opsional"
    media_availability ||--o{ drama_show : "ref opsional"
    media_availability ||--o{ manga : "ref opsional"
```

**Tabel baru (Stage 3, Agent 08 — nama final di tangan Agent 08, daftar ini
adalah kebutuhan, bukan DDL):**

| Tabel | Kebutuhan (F) | Kunci |
|---|---|---|
| `anime_series` | Katalog anime (F11) | PK `id`; `UNIQUE(provider, provider_series_id)` bila dari provider; judul + judul alternatif; studio; genre (lihat catatan); status; tanggal mulai/selesai NULL-able |
| `anime_season` | Musim anime (F11/F24) | FK `series_id` CASCADE; `UNIQUE(series_id, season_number)` |
| `anime_episode` | Episode anime (F14) | FK `season_id` CASCADE; `episode_number` desimal + `episode_type` + `sort_order`; `airing_at` NULL-able (UTC); `UNIQUE(season_id, episode_number, episode_type)` |
| `anime_watch_progress` | Progres tonton (F14) | FK `episode_id` CASCADE, UNIQUE per episode; `watched`, `watched_at?`, `rewatch_count` |
| `anime_watch_status` | Watchlist anime (F15) | FK `series_id` UNIQUE; `status: WatchStatus`; `updated_at` |
| `anime_track` | Tracking anime (F12) | `UNIQUE(series_id, tracker_id)`; `remote_id`, `last_episode_watched` (bukan chapter!), `total_episodes`, `status`, `score` — cermin `manga_track` dengan semantik episode |
| `anime_schedule` | Kalender musiman (F13) | FK `series_id`; `season_year`, `season` (Winter/Spring/Summer/Fall), `airing_at?`, `provider`, `fetched_at` (kesegaran) |
| `drama_show`, `drama_season`, `drama_episode`, `drama_watch_progress`, `drama_watch_status`, `drama_track`, `drama_schedule` | Cermin anime untuk drama (F19–F22, F24) + `country` di show | Sama dengan anime; `drama_episode` tambah `broadcast_order` vs `release_order` bila provider membedakan |
| `media_external_id` | Identitas lintas provider (F09/F18) | `(media_type, local_id, provider, external_id)`; `UNIQUE(provider, external_id)`; `UNIQUE(media_type, local_id, provider)` |
| `media_relation` | Relasi anime–manga (F18/F27) | `(from_type, from_id, to_type, to_id, relation_type, confidence, provenance)`; `relation_type` ∈ adaptasi/sumber/sekuel/prekuel/spin-off/alternatif; **tanpa** relasi dari title-only match |
| `media_availability` | Ketersediaan (F30) | `(media_type, local_id, provider, region, kind, fetched_at, expires_at)`; `kind` ∈ MetadataOnly / StreamingVerified / ... (§7.6) |
| `activity_event` | Timeline unified (F28) | `(id, event_type, media_type?, local_id?, occurred_at, payload_json?)`; tiga FK nullable (atau `media_type + local_id` polimorfik — diputuskan Agent 08); dedup key untuk event dari sync |
| `smart_collection` | Koleksi dinamis (F03) | `(id, name, rule_json, order)`; rule dievaluasi saat dibaca, tidak disalin ke `manga_category` |
| `sync_outbox` | Antrean sync F07 (bila backend diputuskan) | `(id, media_type, local_id, field, payload, idempotency_key UNIQUE, created_at)` — **tabel ini dibuat hanya bila owner memutuskan backend** (§8); jangan buat spekulatif |

**Catatan pemodelan yang mengikat Agent 08:**

- `genre` di tabel baru: **jangan** ulangi pola `manga.remote_genre` (list
  terserialisasi via `StringListColumnAdapter` — tidak bisa difilter di SQL,
  `05-data-model-and-migrations.md` §1.4). Bila F08/F01 butuh filter genre di SQL,
  normalisasi ke tabel `media_genre(media_type, local_id, genre)` atau FTS —
  diputuskan Stage 3.
- `remote_memo: JsonObject` (kantong opaque) **dilarang** untuk field yang perlu
  di-query/index (rating, studio, season, tanggal tayang, availability) — field
  itu jadi kolom nyata dengan provenance per field (F10). Memo hanya untuk data
  mentah provider yang belum dinormalisasi.
- Indeks: tiap kolom FK diindeks (pola skill `sql`); indeks partial untuk
  watchlist (`WHERE status = ...`) dan untuk jadwal (`airing_at`); indeks
  `(provider, external_id)` di `media_external_id` untuk dedup F09.
- View baru: `libraryView`/`updatesView`/`historyView` **tidak diubah** untuk
  anime/drama. Pustaka unified adalah agregasi di repository/presentation
  (ADR-005), bukan view keempat yang melebur tiga agregat — kecuali Stage 3
  membuktikan view unified lebih murah; bila begitu, view itu read-only dan
  tidak menggantikan repository per-media.

---

## 6. Kontrak domain tingkat arsitektur

Detail field per entitas adalah milik Agent 08 (Stage 3/5). Bagian ini
mendefinisikan **bentuk kontraknya** — nama, lokasi, invariansi, dan siapa yang
boleh memanggil siapa — supaya Stage 3/4 tidak menemukan kontrak yang
bertentangan.

### 6.1 Identitas media & ID provider eksternal

```kotlin
// domain/media/MediaId.kt
enum class MediaType { MANGA, ANIME, DRAMA }

data class MediaId(val type: MediaType, val localId: Long)
// Identitas LOKAL: (type, localId) unik di seluruh aplikasi.
// localId = PK baris di tabel agregat asal (manga.id / anime_series.id / drama_show.id).
// MediaId TIDAK PERNAH dipakai sebagai FK di SQL — FK selalu ke tabel asal.

// domain/media/ExternalId.kt
data class ExternalId(val provider: String, val externalId: String)
// provider = nama kanonis provider ("anilist" | "mal" | "kitsu" | "tvmaze" | "tmdb"
//   | "mangabaka" | "anoboy" | ...). String opaque di domain; daftar kanonis di
//   adapter registry (app), bukan di domain — supaya provider baru tidak mengubah domain.
```

**Aturan identitas:**

1. Identitas lokal adalah `(MediaType, localId)`; identitas eksternal adalah
   `(provider, externalId)`; keduanya dihubungkan **hanya** lewat
   `media_external_id` — tidak ada kolom `anilist_id`/`mal_id` di tabel agregat.
2. Satu baris lokal boleh punya banyak `ExternalId` (satu per provider); satu
   `(provider, externalId)` hanya menunjuk ke satu baris lokal per media-type.
3. **Mapping lintas provider** (F18) terjadi lewat tabel ini, bukan lewat judul:
   dua baris lokal dinyatakan "sama" bila berbagi `(provider, externalId)`, atau
   bila pengguna menautkan manual (F09). **Title-only matching dilarang** —
   pencocokan judul hanya menghasilkan *kandidat* yang harus dikonfirmasi pengguna.
4. Anoboy/Jucelebrity (sumber katalog, bukan provider metadata): identitas
   eksternalnya adalah `(provider = "anoboy", externalId = <url seri>)` — URL
   adalah ID yang stabil untuk scraper; bila URL berubah, tautan putus dan
   pengguna menautkan ulang (jangan tebak dari judul).
5. `MediaId` tidak stabil lintas install ulang (localId adalah PK lokal) —
   backup/restore dan sync **tidak boleh** memakai `localId` sebagai identitas
   antar-perangkat; mereka memakai `(provider, externalId)` + URL sumber
   (`manga.source_id + remote_url` untuk manga, preseden yang sudah ada).

### 6.2 Kontrak katalog anime/drama (pengganti CatalogueSource untuk media baru)

```kotlin
// domain/provider/MetadataProvider.kt — PORT (domain). Implementasi di app/data/provider/*.
interface MetadataProvider {
    val providerId: String            // "tvmaze" | "tmdb" | "kitsu" | "anilist" | ...
    val supportedTypes: Set<MediaType>
    suspend fun searchCatalog(query: String, type: MediaType, page: Int): ProviderResult<CatalogPage>
    suspend fun getDetails(externalId: ExternalId, type: MediaType): ProviderResult<MediaDetails>
    suspend fun getEpisodes(externalId: ExternalId, type: MediaType): ProviderResult<List<EpisodeInfo>>
    suspend fun getSeasonal(year: Int, season: Season, type: MediaType): ProviderResult<CatalogPage>
    suspend fun getAvailability(externalId: ExternalId, region: String): ProviderResult<AvailabilityInfo>
}

// domain/provider/ProviderResult.kt — taksonomi error BERSAMA (core/common atau domain/provider)
sealed interface ProviderResult<out T> {
    data class Success<T>(val value: T, val fetchedAt: Instant, val isCache: Boolean) : ProviderResult<T>
    data class Failure(val error: ProviderError) : ProviderResult<Nothing>
}
sealed interface ProviderError {
    data object Offline : ProviderError
    data class RateLimited(val retryAfterSeconds: Long?) : ProviderError
    data class NotFound(val externalId: ExternalId?) : ProviderError
    data class Unauthorized(val providerId: String) : ProviderError   // token kedaluwarsa/dicabut
    data class ProviderUnavailable(val providerId: String, val httpCode: Int?) : ProviderError
    data class InvalidResponse(val providerId: String) : ProviderError // skema berubah
}
```

**Aturan adapter (§6.4, diringkas — detail Stage 4):**

- Satu adapter = satu provider = satu file/klien HTTP + satu `MetadataProvider`
  impl + (bila mendukung tracking) satu `WatchTracker` impl. Jangan satu adapter
  untuk dua provider.
- Adapter **tidak pernah** melempar exception mentah ke ViewModel — selalu
  `ProviderResult.Failure` dengan taksonomi di atas. HTTP 429 → `RateLimited`
  dengan `Retry-After`; timeout → `ProviderUnavailable`; 404 → `NotFound`.
- Rate-limit: `RateLimitInterceptor` (core/common, sudah ada) sebagai lantai
  dasar + limiter spesifik provider di adapter (AniList 30/menit degraded,
  TVmaze 20 req/10 dtk, TMDB ~40 req/dtk lunak, Kitsu/Shikimori/Bangumi/MAL
  sesuai `04-provider-research.md` — angka komunitas **bukan** SLA).
- Cache: metadata di-cache lokal dengan TTL per provider (TVmaze: bebas cache;
  TMDB: maks. 6 bulan lalu refresh/purge; AniList: jangka pendek, **dilarang**
  jadi backup/penyimpanan; MAL: hapus dalam 24 jam bila konten dihapus/ditangguhkan
  — lihat `04-provider-research.md`). Cache memakai `TtlDiskCache` / tabel cache
  di `:data`, bukan memori ViewModel.
- Atribusi: setiap `MediaDetails` membawa `providerAttribution: String` yang
  wajib ditampilkan di UI detail (TMDB: "This product uses the TMDB API but is
  not endorsed or certified by TMDB"; AniList: nama "AniList" di judul aplikasi
  wajib "UNOFFICIAL"/"for AniList").
- Secret (aturan S1–S10, `security-privacy-review.md` §7.3): **tidak pernah**
  hardcode secret di `*.kt`/resource/fixture; Client ID/Secret/token di
  `EncryptedSharedPreferences`/Keystore atau BuildConfig secret via CI (hanya
  untuk kredensial level aplikasi, dengan catatan sadar); OAuth baku Authorization
  Code + PKCE S256 + `state` terverifikasi — **dengan pengecualian yang
  terverifikasi**: MAL hanya PKCE `plain`, AniList tanpa PKCE (jadi `state` adalah
  pertahanan CSRF utama); implicit flow dilarang untuk adapter baru.

### 6.3 Kontrak tracking tontonan — interface baru `WatchTracker`

```kotlin
// domain/provider/WatchTracker.kt — PORT (domain). ADITIF; Tracker (manga) tidak diubah.
interface WatchTracker {
    val trackerId: Long              // id yang sama dengan TrackerManager (1 = MAL, dst.)
    val providerId: String
    fun supportsType(type: MediaType): Boolean   // ANIME, DRAMA, atau keduanya
    fun getWatchStatusList(): List<WatchStatus>
    fun mapToRemoteStatus(status: WatchStatus): Long   // status Long per-tracker (cermin Track.status)
    fun mapFromRemoteStatus(remoteStatus: Long): WatchStatus?
    suspend fun updateProgress(track: WatchTrack, episodesWatched: Int): WatchTrack
    suspend fun bind(track: WatchTrack): WatchTrack
    suspend fun search(query: String, type: MediaType): List<TrackSearch>
    suspend fun refresh(track: WatchTrack): WatchTrack
}

// domain/anime/AnimeTrack.kt dan domain/drama/DramaTrack.kt — atau satu WatchTrack
// dengan MediaId (diputuskan Agent 08; rekomendasi awal: dua data class terpisah,
// cermin Track, supaya tidak ada MediaId polimorfik di jalur tulis).
data class AnimeTrack(
    val id: Long, val seriesId: Long, val trackerId: Long, val remoteId: Long,
    val libraryId: Long?, val title: String,
    val lastEpisodeWatched: Int,          // BUKAN Double; episode dihitung, bukan diukur
    val totalEpisodes: Long?,             // NULL = tidak diketahui — jangan tandai selesai
    val status: WatchStatus,              // enum domain; mapping Long hanya di adapter
    val score: Double, val remoteUrl: String,
    val startDate: Instant?, val finishDate: Instant?,
    val private: Boolean,
)
```

**Aturan tracking:**

- `TrackerManager` tetap manajer 12 tracker manga. Tracker anime adalah
  **registry kedua** (`WatchTrackerRegistry`, di `app`, dibangun dari
  `TrackerManager` yang sama + capability check `supportsType`) — bukan manager
  baru yang menduplikasi login/OAuth. Login/logout/token **dipakai ulang** dari
  tracker yang sudah ada: satu login AniList melayani manga (`Tracker`) dan anime
  (`WatchTracker`) sekaligus; token tidak diduplikasi.
- Update progres **idempotent**: `updateProgress` dengan nilai yang sama dua kali
  = satu kali di sisi remote (bandingkan dulu dengan `refresh` bila ragu; jangan
  kirim update buta berulang).
- **Jangan kirim progres episode sebagai `lastChapterRead`** — satuan berbeda,
  dan ini adalah jebakan utama F12 (sudah dicatat Stage 0). Adapter yang
  mengimplementasikan keduanya (`Anilist` dkk.) memakai dua jalur kode yang
  terpisah, dengan test pemetaan status terpisah.
- Status tontonan lokal boleh berbeda dari status tracker — tampilkan keduanya,
  jangan gabung diam-diam (aturan F15 Stage 0).
- `totalEpisodes = null` (tidak diketahui) → **jangan pernah** tandai seri selesai
  otomatis, dan persen selesai tidak ditampilkan sebagai 100% (aturan F14/F20).

### 6.4 Status tracking, progress read/watch, koleksi

| Konsep | Manga (ada) | Anime (baru) | Drama (baru) |
|---|---|---|---|
| Status di library | `favoriteAt != null` + kategori | `AnimeWatchStatus.status: WatchStatus` | `DramaWatchStatus.status: WatchStatus` |
| Status di tracker | `Track.status: Long` (per-tracker) | `AnimeTrack.status: WatchStatus` + mapping Long di adapter | `DramaTrack.status: WatchStatus` + mapping Long |
| Progress | `Chapter.read/bookmark`, `lastPageRead: Int`, `history.read_duration` (kumulatif) | `AnimeWatchProgress.watched`, `watched_at?`, `rewatch_count`; progres = episode reguler ditonton / total episode reguler | Sama dengan anime; tambah `broadcast_order` bila perlu |
| Selesai | Semua chapter `read` | Semua episode **reguler** ditonton DAN `totalEpisodes` diketahui | Sama dengan anime |
| Koleksi manual | `category` + `manga_category` | Kategori per-media (tabel status/kategori anime sendiri bila Stage 3 memutuskan — rekomendasi awal: **jangan** perluas `manga_category`; koleksi unified adalah agregasi presentasi) | Sama dengan anime |
| Koleksi dinamis | — (baru) | `smart_collection` + rule (F03), dievaluasi per media-type | Sama |

**Aturan progres yang mengikat:**

- Progres **monoton naik** untuk sync (§8): menandai episode ditonton tidak pernah
  dibatalkan oleh sync; pembatalan hanya aksi pengguna eksplisit di perangkat itu.
- `read_duration` (manga) diakumulasi (`history.sq#upsert`); durasi tonton anime/drama
  **tidak** diakumulasi dari `history` — bila kelak ada durasi tonton, ia tabel
  sendiri dengan aturan idempotensi (§8). Jangan tulis durasi tonton ke `history`.
- Rewatch: `rewatch_count` bertambah bila pengguna menandai ulang episode yang
  sudah ditonton sebagai "tonton ulang" — bukan dengan menghapus `watched`.

### 6.5 Jadwal rilis

- Simpan **UTC** (`airing_at: Instant?`), tampilkan **lokal perangkat** (zona waktu
  pengguna). Episode tanpa tanggal = `NULL` = "belum diketahui" — jangan render
  1970, jangan tebak.
- Sumber jadwal: provider (`AiringSchedule` AniList, `/episodes` Kitsu dengan
  tanggal tayang, `/v0/episodes` Bangumi dengan `airdate`, TVmaze episode
  `airdate`, TMDB `/tv/{id}/season/{n}/episode/{m}`) — **bukan** dari
  `Manga.nextUpdate` (itu jadwal update chapter manga, bukan jadwal tayang).
- Kesegaran: setiap baris jadwal membawa `fetched_at` + `provider`; jadwal yang
  lebih tua dari TTL provider ditampilkan dengan penanda "jadwal bisa berubah /
  data basi". Koreksi jadwal (provider mengubah tanggal) menimpa jadwal lama —
  jadwal adalah data provider, bukan data pengguna.
- Musim: `Season` = Winter/Spring/Summer/Fall + tahun (kalender anime); drama
  memakai tanggal rilis per episode/musim, bukan musim anime (F21 ≠ F13).

### 6.6 Availability multi-provider (F30)

```kotlin
// domain/media/Availability.kt
enum class AvailabilityKind { METADATA_ONLY, STREAMING_VERIFIED, PURCHASE_VERIFIED, UNKNOWN }
data class MediaAvailability(
    val id: MediaId, val provider: String, val region: String,  // region = "ID" dst.
    val kind: AvailabilityKind, val detailUrl: String?,
    val fetchedAt: Instant, val expiresAt: Instant?,
)
```

Aturan: **"metadata ada" ≠ "legal tersedia".** `METADATA_ONLY` berarti provider
mengenal judul itu — bukan berarti bisa ditonton di sana. `STREAMING_VERIFIED`
hanya bila provider menyatakan ketersediaan streaming untuk region itu (TMDB
`watch/providers`) dan masih dalam masa cache. Jangan pernah menampilkan tombol
"Putar"/"Tonton di …" kecuali `kind == STREAMING_VERIFIED` dan URL terverifikasi.
Sumber pertama: TMDB `watch/providers` (per region); TVmaze tidak punya tracking
pengguna di tier gratis dan tidak memberi availability streaming — jangan klaim
lebih dari yang diberinya.

---

## 7. Aliran data (data flow)

### 7.1 Baca katalog + detail (anime/drama)

```mermaid
sequenceDiagram
    participant U as Pengguna
    participant S as Layar Detail<br/>Compose
    participant VM as ViewModel
    participant UC as Use-case<br/>GetAnimeDetails
    participant R as AnimeRepository<br/>data
    participant DB as SQLDelight<br/>anime_*
    participant P as MetadataProvider<br/>adapter
    participant EXT as Provider HTTP<br/>TVmaze / TMDB / ...

    U->>S: Buka detail anime
    S->>VM: load(seriesId)
    VM->>UC: execute(seriesId)
    UC->>R: getSeries(seriesId)
    R->>DB: SELECT anime_series
    DB-->>R: baris lokal
    R-->>UC: AnimeSeries + episodes
    UC-->>VM: State.Success (lokal dulu)
    VM-->>S: tampilkan data lokal
    par Refresh provider (bila cache basi)
        UC->>P: getDetails(externalId)
        P->>EXT: GET /shows/{id}
        EXT-->>P: JSON
        P-->>UC: ProviderResult.Success
        UC->>R: upsertSeries(details)
        R->>DB: UPDATE anime_series
        UC-->>VM: State.Success (segar)
    end
```

**Pola yang mengikat:** lokal dulu (tampilkan cache), refresh kemudian (bila basi),
gagal refresh ≠ layar error (tampilkan data lokal + penanda basi). Pola ini sudah
dipakai manga (`insertNetworkManga` tidak menimpa entri pustaka) dan dipertahankan
untuk anime/drama — dengan satu penegasan: refresh provider **tidak pernah**
menimpa field yang dikoreksi pengguna (status tontonan, catatan, progres) — hanya
field `remote_*` (metadata provider).

### 7.2 Tandai episode ditonton (+ sync tracker)

```mermaid
flowchart TD
    UI["Ketuk episode → Tandai ditonton"] --> VM2["ViewModel: MarkEpisodeWatched"]
    VM2 --> UC2["Use-case: MarkEpisodeWatched<br/>domain/anime"]
    UC2 --> R2["AnimeRepository<br/>upsertWatchProgress"]
    R2 --> DB2["SQLDelight<br/>anime_watch_progress"]
    UC2 --> Q["Outbox? — HANYA bila<br/>F07 backend diputuskan"]
    UC2 --> TR["WatchTracker.updateProgress<br/>bila series terikat tracker<br/>+ online + opt-in"]
    TR --> EXT2["Tracker remote<br/>AniList / MAL / Kitsu"]
    TR -.->|"gagal → antre?<br/>DelayedTrackingUpdateWorker<br/>pola yang sudah ada"| Q
    DB2 --> UI2["State.Success<br/>progres musim terhitung ulang"]
```

### 7.3 Pencarian universal (F26)

```mermaid
flowchart TD
    Q0["Query pengguna<br/>debounce 300ms, cancel request basi"] --> FAN["UniversalSearch use-case<br/>domain/search"]
    FAN --> L1["Pencarian lokal<br/>manga.sq LIKE / FTS<br/>anime_series / drama_show"]
    FAN --> L2["Pencarian sumber katalog<br/>AndroidSourceManager<br/>getSearchManga per sumber"]
    FAN --> L3["Pencarian provider<br/>MetadataProvider.searchCatalog<br/>TVmaze / TMDB / Kitsu"]
    L1 --> DEDUP["Dedup by MediaId<br/>+ ExternalId<br/>+ judul ternormalisasi"]
    L2 --> DEDUP
    L3 --> DEDUP
    DEDUP --> RES["Hasil per media-type<br/>+ error per sumber<br/>partial-by-design"]
    RES --> UI3["GlobalSearchScreen<br/>loading / empty / error<br/>per provider / populated"]
```

Aturan: debounce + cancel (request basi dibatalkan, bukan ditimpa); pagination per
sumber; dedup lintas provider via `media_external_id` dulu, judul ternormalisasi
sebagai fallback kandidat (bukan bukti); satu provider gagal → hasil provider itu
menampilkan error lokal, provider lain tetap tampil.

### 7.4 Notifikasi tayang (F16/F21)

```mermaid
flowchart TD
    SCHED["anime_schedule / drama_schedule<br/>airing_at UTC + fetched_at"] --> WORK2["AiringCheckWorker<br/>WorkManager periodik<br/>interval preferensi"]
    WORK2 --> CHK["Episode tayang ≤ 24 jam<br/>+ belum dinotifikasi<br/>+ belum ditonton"]
    CHK --> OPT["Opt-in per series?<br/>default MATI"]
    OPT -->|ya| NOTIF["Notifikasi CHANNEL_AIRING<br/>baru, terpisah dari<br/>CHANNEL_NEW_CHAPTERS"]
    OPT -->|tidak| SKIP["Lewati"]
    NOTIF --> DEDUP2["Dedup key<br/>seriesId + episodeId<br/>di tabel notifikasi<br/>jangan notifikasi ganda"]
    NOTIF --> PERM["Izin POST_NOTIFICATIONS<br/>ditolak → state denied<br/>jelaskan + arahkan<br/>ke pengaturan"]
```

Channel baru `CHANNEL_AIRING` wajib terpisah dari `CHANNEL_NEW_CHAPTERS` (manga)
— pengguna yang mematikan notifikasi chapter tidak kehilangan notifikasi tayang,
dan sebaliknya. Judul di notifikasi tunduk pada toggle privasi yang sudah ada
(`hideNotificationContent`, SEC-07).

### 7.5 Rekomendasi (F01/F17/F27) — aturan lokal dulu

Rekomendasi adalah **aturan lokal di `domain/recommendation/`** atas data yang
sudah ada (`history`, `genre`, `media_relation`, status selesai) + sinyal provider
**hanya** bila adapter tersedia. Setiap rekomendasi membawa **alasan**
(`reason: String`, mis. "Karena kamu menonton X") + **sumber** (`provenance`) +
**kontrol opt-out**. Tanpa provider, rekomendasi = aturan lokal dari `genre` +
`history.read_duration` + relasi eksplisit; tanpa riwayat, fallback = populer per
sumber (bukan layar kosong). **Dilarang:** melatih ML/AI dari konten TMDB (TMDB
Terms, `04-provider-research.md` §7 — relevan F01/F17/F27); mengirim riwayat
baca/tonton ke provider tanpa persetujuan eksplisit; menampilkan rating/jumlah
pembaca tanpa data.

---

## 8. Sinkronisasi — local-first, F07 tanpa backend

**Keadaan yang mengikat:** tidak ada backend sync. Firebase konektor
`custom.firebase` **tidak terhubung**; proyek yang pernah dites adalah Yumi
(`yumi-8cca2`), bukan BacaBareng; database Firestore default belum ada
(5 NOT_FOUND, 6 Des ~01:51 WIB). **Jangan bangun backend diam-diam** (keputusan
owner, `00-executive-plan.md` §3.7). Yang dirancang di sini adalah **kontrak**,
bukan implementasi — supaya bila owner memutuskan backend, kontraknya sudah ada
dan data lokal tidak perlu dirombak.

### 8.1 Kontrak sync (bila backend diputuskan)

| Aspek | Kontrak |
|---|---|
| Sumber kebenaran | **Lokal.** Perangkat membaca/menulis lokal dulu; sync adalah penyalin, bukan pemilik. Offline penuh tetap bisa baca/tonton. |
| Yang disinkronkan (v1) | Posisi baca/tonton + status favorit/watchlist + status tracker. Bukan: file unduhan, cover, statistik turunan (dihitung ulang). |
| Identitas antar-perangkat | `(provider, externalId)` + URL sumber — **bukan** `localId` (PK lokal tidak stabil lintas install). Perangkat dikenal lewat `installationId` (sudah ada di `BasePreferences`). |
| `updated_at` | Setiap baris yang disinkronkan membawa `updated_at: Instant` (ditambah di migrasi Stage 3, aditif, nullable dulu). Tanpa `updated_at`, konflik tidak bisa diputuskan — ini prasyarat, bukan opsional. |
| Idempotensi | Setiap perubahan membawa `idempotency_key` (UUID per aksi pengguna); server/outbox menolak duplikat key. Update yang sama 2x = 1x. |
| Outbox | `sync_outbox` (tabel §5) — antrean lokal perubahan saat offline; dikirim saat online; dihapus setelah ACK server. Tabel ini **dibuat hanya bila backend diputuskan**. |
| Status terlihat | `SyncState`: Synced / Pending / Conflict / Offline / Error — tampil di UI (bukan hanya ikon). |

### 8.2 Resolusi konflik (per field, bukan per baris)

| Field | Kebijakan | Alasan |
|---|---|---|
| Progres baca/tonton (`lastPageRead`, episode ditonton) | **Max (monoton naik)** — nilai yang lebih maju menang; tidak pernah mundur oleh sync | Progres yang sudah dicapai tidak boleh hilang |
| `read` / `watched` boolean | **OR** — bila salah satu perangkat menandai, hasilnya ditandai | Sama dengan max untuk boolean |
| `read_duration` / durasi tonton | **Jumlah dengan dedup idempotency key** — bukan overwrite, bukan jumlah buta | `history.sq#upsert` sudah mengakumulasi; sync yang overwrite akan menghilangkan durasi |
| Status (favorit/watchlist/tracker) | **Last-write-wins by `updated_at`** — yang terbaru menang | Status adalah pilihan terakhir pengguna |
| Catatan (`notes`) | **Last-write-wins by `updated_at`** + tampilkan konflik bila keduanya berubah sejak sync terakhir (pilih manual) | Catatan tidak bisa digabung otomatis |
| Metadata provider (`remote_*`) | **Provider menang** — selalu refresh dari provider, bukan dari sync | Metadata bukan data pengguna |
| Hapus | **Tombstone, bukan delete langsung** — hapus di satu perangkat = tombstone + `deleted_at`; perangkat lain menerapkan tombstone, bukan menghidupkan kembali | Tanpa tombstone, sync akan menghidupkan kembali data yang dihapus |

**Yang tidak ada di kontrak ini (sengaja):** nama backend, protokol transport,
skema server, dan aturan merge otomatis lintas provider — semuanya menunggu
keputusan owner #5 (§14). Kontrak ini cukup untuk Stage 3 membuat kolom
`updated_at` + `sync_outbox` **siap**, tanpa membangun backend.

---

## 9. Strategi migrasi (SQLDelight `.sqm`)

### 9.1 Prinsip (dari `05-data-model-and-migrations.md` + skill `sql`)

- **Expand-migrate-contract:** tambah tabel/kolom nullable → isi/backfill data →
  baru kontraktualkan (jadikan NOT NULL / tambah UNIQUE) di migrasi berikutnya.
  Jangan lakukan rebuild gaya `17.sqm` sebagai langkah pertama untuk fitur baru.
- **Tidak ada destructive fallback.** Tidak ada `fallbackToDestructiveMigration`,
  tidak ada `DROP TABLE` di luar `.sqm` yang sudah terkirim, tidak ada
  `deleteDatabase()` di jalur upgrade (terverifikasi 0 hit di Stage 0).
- **`.sqm` yang sudah terkirim tidak pernah diubah.** Migrasi baru bernomor
  `versi_saat_ini + 1`. Rantai saat ini `1.sqm`–`20.sqm` (skema v20); migrasi
  pertama ekspansi adalah `21.sqm`.
- **View harus di-drop + recreate** bila tabel dasarnya berubah (pola `16.sqm`–
  `19.sqm` — kegagalan melakukannya adalah mode gagal migrasi yang paling mungkin).
- **Gate Stage 3 (mengikat, dari `00-executive-plan.md` §4):** test migrasi
  dibangun **SEBELUM** tabel anime/drama pertama dibuat. `verifySqlDelightMigration`
  di CI memvalidasi rantai skema — **bukan** preservasi data. Test migrasi data
  (DB versi lama + baris representatif → migrasi → asert data selamat) adalah
  pekerjaan Agent 08 + 12, dan merupakan prasyarat Stage 3 selesai.

### 9.2 Urutan migrasi yang diusulkan

```mermaid
flowchart TD
    V20["Skema v20<br/>9 tabel manga<br/>+ 3 view"]
    M21["21.sqm — FONDASI SYNC<br/>updated_at + row_version<br/>+ updated_by di manga/chapter<br/>history/manga_track<br/>sync_outbox + sync_applied_op<br/>+ sync_state (lokal saja,<br/>tanpa backend F07)"]
    M22["22.sqm — IDENTITAS<br/>media_external_id<br/>+ media_title + media_relation<br/>+ manga.normalized_title<br/>backfill aplikasi,<br/>bukan SQL"]
    M23["23.sqm — ANIME + DRAMA<br/>anime_series/season/episode/track<br/>drama_show/season/episode/track<br/>semua kolom baru NULL-able<br/>+ user_notify_airing (F16 ditahan)"]
    M24["24.sqm — MANGA/LIBRARY<br/>collection_rule<br/>media_enrichment<br/>media_availability<br/>activity_event + manga_genre<br/>+ reading_profile + media_profile"]
    V20 --> M21 --> M22 --> M23 --> M24
    M24 --> BKP["Backup .tachibk<br/>nomor Proto baru<br/>untuk tabel baru<br/>+ test restore"]
```

**Kanonik (dikoreksi koordinator Stage 2):** penomoran ini mengikuti
`05-data-model-and-migrations.md` §5–§7 (Agent 08, pemilik skema) — identitas
(v22) mendahului anime/drama (v23), fondasi sync (v21) mendahului keduanya.
Pola expand-migrate-contract dari §9.1 diterapkan **di dalam** tiap versi
(tambah nullable → backfill → kontraktualkan di versi berikutnya), bukan
sebagai nomor versi tersendiri. Penautan Anoboy/Jucelebrity dikerjakan aplikasi
dengan konfirmasi pengguna (bukan SQL, bukan otomatis).

**Aturan backup yang mengikat:** setiap tabel baru yang berisi data pengguna
wajib masuk model backup `.tachibk` (`Backup.kt` + creator/restorer +
`BackupSchemaScreen`) dengan **nomor Proto yang belum pernah dipakai** — atau
kehilangannya saat restore didokumentasikan eksplisit sebagai batasan (bukan
diam-diam). Field `favoriteAt` mengikuti aturan fallback `BackupManga.getMangaImpl()`
(`dateAdded` → `favoriteModifiedAt` → `UNKNOWN_FAVORITE_AT`). Test restore
end-to-end (bukan hanya `BackupStreamTest`) adalah prasyarat Stage 3 selesai.

### 9.3 Risiko migrasi terbesar (dari Stage 0, dipertahankan)

- `17.sqm` (617 baris, dedup + hapus orphan) dan `19.sqm` (rebuild tabel,
  `nullif(..., 0)`) adalah migrasi paling berisiko di rantai — **jangan jadikan
  preseden**: penghapusan baris di migrasi baru wajib (a) alasan tertulis di file
  `.sqm`, (b) dibuktikan jumlah baris yang hilang lewat test, (c) didahului backup.
- Migrasi 15.sqm membuang scaffolding sync (`version`, `is_syncing`,
  `last_modified_at`) — Stage 3 yang menambah `updated_at` harus mencatat bahwa
  kolom itu **pernah ada dan dibuang**, supaya tidak ada yang mengira ini
  "mengembalikan" scaffolding lama tanpa desain (§8).

---

## 10. Navigasi & presentasi — batas yang mengikat Stage 6

(Diambil dari `06-ui-ux-plan.md` §2.9 — diputuskan di sini sebagai batas
arsitektur, detail layar di Agent 10.)

- **5 tab bawah tetap** (Pustaka/Update/Riwayat/Jelajahi/Lainnya). **Jangan tambah
  tab ke-6.** Anime/Drama/Kalender/Aktivitas masuk sebagai: segmen media-type di
  dalam `LibraryTab` + `BrowseTab` (opsi A+C), Kalender sebagai tujuan tingkat
  kedua (dari More dan dari header Discover), Aktivitas sebagai tab atas di dalam
  Riwayat atau tujuan dari More.
- **Rute baru** (nama final Agent 10): `AnimeRoute(seriesId)`,
  `AnimeSeasonRoute`/`DramaRoute(showId)`, `AnimeCalendarRoute`,
  `DramaCalendarRoute`, `WatchlistRoute`, `ActivityRoute`, `GlobalSearchRoute`
  (sudah ada — diperluas dengan filter media-type, bukan rute baru).
- **Reader dilindungi:** `ReaderActivity` + `ReaderViewModel` + 6 `ReadingMode` +
  `ReaderSettingsDialog` **tidak diubah** tanpa perintah owner. Episode
  anime/drama **tidak memutar video** — jangan tampilkan tombol play; di detail
  episode tampilkan penjelasan singkat bahwa pemutaran belum didukung.
- **State handling untuk layar baru (menutup celah Detail manga):**
  `Loading / Success / Error / Offline / Empty / Partial` — `MangaViewModel.State`
  hari ini hanya `Loading/Success` (tanpa `State.Error`); layar anime/drama baru
  **wajib** mendefinisikan keenam state sejak awal, bukan meniru celah itu.
- **Komponen bersama** (`presentation-core`) hanya diekstrak setelah dipakai
  ≥3 layar (skill design-system) — jangan buat `MediaCard` generik untuk 1 layar.

---

## 11. Apa yang DITOLAK — abstraksi & pola yang tidak dibangun

| Yang ditolak | Alasan | Alternatif yang dipakai |
|---|---|---|
| `Media` / `MediaItem` sebagai **entitas persistensi** (satu tabel `media_item`) | Melebur tiga agregat; progres/status per media punya invariansi berbeda; migrasi + backup + sync jadi satu titik gagal | `MediaItem` sebagai proyeksi read-only (§4.3, ADR-002/005) |
| `AnimeSource : CatalogueSource` / episode sebagai `SChapter` | Memaksa episode ke `chapter_number: Float` + `Page`; `getPageList()` kosong adalah kebohongan tipe | Kontrak `MetadataProvider` baru (§6.2, ADR-001) |
| Memperluas `Tracker` dengan metode episode | 12 implementasi manga dipaksa mengimplementasikan episode; satuan `lastChapterRead` salah | `WatchTracker` baru yang aditif (§6.3) |
| `manga_track` / `chapter` dipakai ulang untuk episode | Kunci `(manga_id, tracker_id)` + `last_chapter_read REAL` tidak menyatakan episode/spesial/multi-season | `anime_track` / `drama_track` + `anime_watch_progress` (§5) |
| Modul Gradle `:feature-anime` / `:feature-drama` / `:provider-api` sekarang | Hanya 1 konsumen per adapter; belum ada dependensi konflik; pemisahan prematur = biaya build + navigasi antar-modul tanpa manfaat | Paket di modul yang ada; pemicu pemisahan di ADR-006 |
| `Room` / migrasi Room / `addMigrations` | Stack sebenarnya SQLDelight; Room tidak ada di repo (0 hit) | `.sq`/`.sqm` + `verifySqlDelightMigration` (ADR-004) |
| Backend sync F07 sekarang | Owner belum memutuskan backend; Firebase belum siap (§8) | Kontrak sync §8 + kolom `updated_at` siap; implementasi menunggu keputusan #5 |
| Adapter AniList sebagai dependensi inti | ToS melarang tracker pesaing tanpa izin tertulis; rate degraded 30/menit; tanpa refresh token/scope | AniList sebagai adapter opsional di belakang flag (ADR-003) |
| `mal-lookup` (endpoint internal MAL) | Bypass API resmi; melanggar guardrail TASK_2 + perjanjian MAL | MAL resmi (needs credentials) atau Jikan fallback-only (restricted) |
| Rekomendasi ML / "Pilihan Editor" / rating | Tidak ada data; TMDB melarang pelatihan ML/AI dari kontennya | Aturan lokal + alasan + opt-out (§7.5) |
| Satu `MediaRepository` polimorfik untuk tulis | Tulis polimorfik menyembunyikan invariansi per agregat (aturan selesai, spesial, season) | Repository tulis per media; agregasi baca di presentasi |
| `remote_memo` JsonObject untuk field yang di-query | Opaque bagi SQL — tidak bisa difilter/di-index | Kolom nyata + provenance per field (§5) |

---

## 12. Urutan Stage 3–8 (jejak dependensi)

```mermaid
flowchart TD
    S2["Stage 2 — SELESAI<br/>dokumen ini + ADR-001–006"]
    S3["Stage 3 — Persistensi<br/>Agent 08<br/>test migrasi dulu,<br/>baru 21.sqm–24.sqm<br/>+ backup Proto baru"]
    S4["Stage 4 — Adapter provider<br/>Agent 03–06 + 09<br/>satu provider dulu:<br/>TVmaze → TMDB →<br/>MangaBaka v2 → tracker OAuth"]
    S5["Stage 5 — Manga/library<br/>Agent 02<br/>F01–F10 vertical slices"]
    S6["Stage 6 — Anime<br/>Agent 03 + 04<br/>katalog → tracking →<br/>kalender/notifikasi"]
    S7["Stage 7 — Drama<br/>Agent 05 + 06<br/>katalog → tracking →<br/>kalender/multi-season"]
    S8["Stage 8 — Unified<br/>Agent 07 + 10<br/>F25–F30 presentasi<br/>+ agregasi"]
    S9["Stage 9 — Hardening<br/>Agent 11 + 12 + 13"]
    S10["Stage 10 — Regression<br/>Agent 12 + 14 + 00<br/>tutup D-01 eksekusi CI"]

    S2 --> S3
    S2 --> S4
    S3 --> S5
    S3 --> S6
    S3 --> S7
    S4 --> S6
    S4 --> S7
    S5 --> S8
    S6 --> S8
    S7 --> S8
    S8 --> S9 --> S10
```

**Aturan urutan yang mengikat (dari `00-executive-plan.md` §4, dipertahankan):**

1. Stage 2 → Stage 3: tidak ada tabel baru sebelum model anime/drama +
   `MediaId` + merge rules disepakati (dokumen ini).
2. Stage 3 → Stage 5/6/7: test migrasi dulu, baru tabel anime/drama.
3. Stage 4 satu provider dulu: TVmaze → TMDB → MangaBaka v2 → tracker OAuth
   (MAL→Kitsu→Shikimori→Bangumi) — hanya setelah aplikasi OAuth BacaBareng
   terdaftar + tinjauan Agent 11.
4. Stage 8 sesudah domain: unified library/search adalah agregasi presentasi di
   atas repository domain yang berbeda — bukan model persistensi bersama yang dipaksa.
5. Stage 9/10 gate: sweep `android_phase_ci_verification` sebelum push apa pun;
   CI hijau + test migrasi + tanpa temuan critical.

---

## 13. Traceabilitas F01–F30 → modul & kontrak

| Fitur | Modul/kontrak utama | Dependensi |
|---|---|---|
| F01 Smart Discovery | `domain/recommendation/` (aturan lokal) + `MetadataProvider` (opsional) | F10 |
| F02 Reading Statistics | Query `history.sq` baru (tanpa migrasi) + `activity_event` (bila perlu) | — |
| F03 Smart Collections | `smart_collection` + `category` (manual tetap) | Agent 08 |
| F04 Download Manager | `app/data/download/` (ada) + `DownloadStore` (keputusan Stage 3: tetap file vs tabel) | — |
| F05 Reading Profiles | Preferensi baru / tabel profil (Stage 3) | — |
| F06 Page Preloading | `app/ui/reader/` (ada) + preferensi batas | — |
| F07 Progress Sync | Kontrak §8 + `updated_at` + `sync_outbox` (bila backend diputuskan) | Keputusan owner #5 |
| F08 Library Filters | Query SQLDelight + `MediaItem` filter media-type | — |
| F09 Duplicate Detection | `media_external_id` + `getDuplicateLibraryManga` (ada) + dialog konfirmasi | — |
| F10 Metadata Enrichment | `MetadataProvider` + provenance per field (kolom nyata) | Agent 09 |
| F11 Anime Catalog | `domain/anime/` + `anime_series/season/episode` + `MetadataProvider` | Stage 3 |
| F12 Anime Tracker Hub | `WatchTracker` + `anime_track` + `TrackerManager` (reuse login) | F14 |
| F13 Seasonal Calendar | `anime_schedule` + `MetadataProvider.getSeasonal` | F11 |
| F14 Episode Tracking | `anime_episode` + `anime_watch_progress` | Stage 3 |
| F15 Anime Watchlist | `anime_watch_status` + `WatchStatus` | F11/F14 |
| F16 Airing Notifications | `CHANNEL_AIRING` + `AiringCheckWorker` + `anime_schedule` | F13/F21 |
| F17 Anime Recommendations | `domain/recommendation/` + `media_relation` | F11, F01 |
| F18 Anime–Manga Relations | `media_relation` + `media_external_id` | Agent 09 |
| F19 Drama Catalog | `domain/drama/` + `drama_show/season/episode` + TMDB/TVmaze | Stage 3 |
| F20 Drama Episode Tracker | `drama_episode` + `drama_watch_progress` | Stage 3 |
| F21 Drama Release Calendar | `drama_schedule` + TMDB/TVmaze | F19/F23 |
| F22 Drama Watchlist | `drama_watch_status` + `WatchStatus` | F19/F20 |
| F23 Drama Provider Integration | `MetadataProvider` (TMDB/TVmaze) | Agent 09 |
| F24 Multi-Season Management | `drama_season` (+ `anime_season`) + aturan season implisit | Stage 3 |
| F25 Unified Library | `MediaItem` agregasi presentasi (ADR-005) | Stage 2/3 |
| F26 Universal Search | `domain/search/` use-case + dedup (§7.3) | — (lokal dulu) |
| F27 Cross-Media Recommendations | `media_relation` + `domain/recommendation/` | F18 |
| F28 Activity Timeline | `activity_event` + agregasi presentasi | F14/F20 |
| F29 Dashboard Widgets | `presentation-widget` (Glance, tanpa fetch jaringan) | Agent 10 |
| F30 Multi-Provider Availability | `media_availability` + TMDB `watch/providers` | Agent 09 |

---

## 14. Keputusan owner yang masih terbuka (butuh jawaban sebelum stage terkait)

Diambil dari `00-executive-plan.md` §8 + `security-privacy-review.md` §7 — tidak
ada yang diputuskan di dokumen ini:

1. **AniList:** minta izin tertulis ke `contact@anilist.co`, atau coret dari
   F11/F12? (Stage 1/4 — memengaruhi ADR-003: bila dicoret, adapter AniList
   tidak dibuat; tracker AniList yang sudah ada tetap sebagai warisan, tidak
   diperluas.)
2. **Aplikasi OAuth BacaBareng sendiri** untuk 6 tracker (ganti Client ID Mihon)?
   (Stage 4 — MAL melarang berbagi Client ID; Kitsu tidak bisa didaftarkan karena
   registrasi aplikasi belum diimplementasikan.)
3. **Akun + API key TMDB** disiapkan owner? (Stage 4/7 — Bearer v4 preferred;
   cache maks. 6 bulan; atribusi wajib.)
4. **Status monetisasi aplikasi** (menentukan batas lisensi provider: MangaBaka
   CC BY-NC-SA non-komersial; TMDB komersial butuh perjanjian tertulis; MAL
   komersial butuh izin tertulis — definisi komersial MAL termasuk donasi
   crowdfunding berkuota; AniList >$150/bln butuh lisensi). Arsitektur ini
   **monetisasi-netral**: tidak ada desain yang mengunci ke komersial atau
   non-komersial — tetapi titik keputusannya dicatat: bila monetisasi ditambah,
   (a) MangaBaka katalog harus dicopot atau dilisensikan ulang, (b) TMDB butuh
   perjanjian tertulis, (c) MAL butuh otorisasi tertulis, (d) Kitsu Terms §1.3
   melarang commercial use tanpa izin tertulis, (e) AniList >$150/bln butuh
   lisensi. Provider yang aman terhadap perubahan monetisasi: TVmaze (CC BY-SA,
   tanpa batas komersial yang dinyatakan) — itulah alasan TVmaze didahulukan di
   Stage 4.
5. **Backend sync F07:** Firebase baru untuk BacaBareng, atau F07 ditunda
   permanen? (Stage 3 — menentukan apakah `sync_outbox` dibuat.)
6. **Font Plus Jakarta Sans + Inter:** sumber + lisensi OFL + dampak ukuran APK?
   (Stage 6.)
7. **SEC-01:** rotasi secret di 4 provider + hapus dari kode — kapan?
   (DEFERRED atas perintah owner; tetap blocker rilis menurut Agent 11.)
8. **Keystore release stabil** (DECISIONS.md B.4, masih terbuka) + distribusi
   rilis (B.3).

---

## 15. Asumsi eksplisit

| # | Asumsi | Bila salah |
|---|---|---|
| A1 | `AnoboySource`/`JucelebritySource` tetap boleh beroperasi sebagai sumber katalog selama migrasi Stage 6 (tidak dimatikan mendadak) | Bila scraper mati (Cloudflare/DOM berubah — sudah menggugurkan 4 sumber lain), katalog anime/drama bergantung penuh pada provider metadata; jadwal Stage 6 maju |
| A2 | `TrackerManager` + login OAuth 12 tracker dapat dipakai ulang untuk anime tanpa login ulang (satu token per layanan) | Bila scope OAuth anime berbeda dari manga (MAL `write:users` vs scope anime), pengguna harus login ulang per layanan — alur login ulang dirancang Stage 4 |
| A3 | TVmaze tetap tanpa auth/kunci dan limit 20 req/10 dtk (status approved Stage 1) | Bila TVmaze mengubah ToS/limit, adapter TVmaze diganti urutan dengan TMDB; kontrak `MetadataProvider` tidak berubah |
| A4 | Genre dapat dinormalisasi cukup untuk F01/F08 tanpa tabel genre terpisah di v1 (filter genre app-side dulu) | Bila filter genre SQL dibutuhkan, Stage 3 menambah `media_genre` (sudah dicatat §5) |
| A5 | Satu season implisit cukup untuk miniseri/antologi tanpa season konvensional (F24) | Bila provider mengirim struktur season yang tidak bisa dipetakan ke satu season implisit, Agent 08 merevisi model season di Stage 3 |
| A6 | `MediaItem` sebagai proyeksi cukup untuk F25/F26 tanpa tabel unified | Bila pustaka besar (>10 ribu entri lintas media) membuat agregasi presentasi lambat, Stage 8 boleh menambah view read-only — bukan tabel tulis (ADR-005) |
| A7 | Angka limit provider dari `04-provider-research.md` (Stage 1, 2026-12-06) masih berlaku saat Stage 4 | Adapter membaca `Retry-After`/429 secara defensif; angka docs tidak dijadikan SLA |

---

## 16. Sumber yang dibaca & bukti (Stage 2, Agent 01)

- `~/workspace/user/files/TASK_1.md` (Stage 3), `TASK_2.md` (§4, §7 Stage 2, §8).
- `~/workspace/BacaBareng/AGENTS.md` (penuh).
- `docs/feature-expansion/00-baseline.md`, `00-executive-plan.md` (§3–§9),
  `01-repository-inventory.md`, `02-feature-gap-analysis.md`,
  `04-provider-research.md`, `05-data-model-and-migrations.md`,
  `06-ui-ux-plan.md`, `security-privacy-review.md` (§7),
  `feature-acceptance-stage1.md`.
- Skill (dibaca penuh sebelum dipakai): `architecture` (openclaw-easy — level
  adaptif; dipakai hanya kerangka berpikirnya, bukan isi bangunan),
  `architecture-decision-records` (template ADR + lifecycle Proposed→Accepted→
  Deprecated→Superseded; ADR tidak pernah diubah setelah diterima),
  `architecture-patterns` (Clean/Hexagonal/DDD — dipakai: ports & adapters untuk
  provider, dependency rule inward-only, tanpa over-engineering untuk CRUD),
  `mermaid-diagram` + `mermaid-architect` (diagram valid: ID aman, label dikutip,
  `flowchart TD/LR`, `erDiagram`, `sequenceDiagram`),
  `android_phase_ci_verification` (hitung ulang dari disk; SHA penuh; cek rantai
  migrasi; jangan klaim test lolos tanpa eksekusi).
- Kode (dihitung/dibaca dari disk, 2026-12-06 ~21:40 WIB): `settings.gradle.kts`,
  `app/build.gradle.kts`, `domain/build.gradle.kts`, `data/build.gradle.kts`,
  `source-api/build.gradle.kts`, `presentation-widget/build.gradle.kts`,
  `core/navigation/build.gradle.kts`, `gradle/libs.versions.toml`,
  `app/.../di/AppGraph.kt`, `source-api/.../source/` (19 file),
  `app/.../source/AndroidSourceManager.kt`, `app/.../source/bundled/BundledSources.kt`,
  `AnoboySource.kt`, `JucelebritySource.kt`,
  `app/.../data/track/TrackerManager.kt`, `Tracker.kt`, `BaseTracker.kt`,
  `app/.../data/database/models/Track.kt`,
  `domain/.../track/model/Track.kt`, `domain/.../track/repository/TrackRepository.kt`,
  `domain/.../chapter/model/Chapter.kt`,
  `core/navigation/.../AppRoutes.kt`, `app/.../core/navigation/AppNavGraph.kt`,
  `app/.../ui/home/HomeScreen.kt`, `data/src/main/sqldelight/bacabareng/data/*.sq`,
  `data/src/main/sqldelight/bacabareng/migrations/1.sqm`–`20.sqm`,
  `app/.../data/notification/Notifications.kt`,
  `app/.../data/library/LibraryUpdateWorker.kt`.
- **Tidak ada** `./gradlew` yang dijalankan (build lokal diblokir, DECISIONS #20);
  tidak ada klaim test lolos dari eksekusi lokal. Semua hitungan adalah statis
  dari disk.
