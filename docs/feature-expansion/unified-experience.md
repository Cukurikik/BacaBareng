# unified-experience — Unified Library, Search, Activity, Widgets, Recommendations & Availability

> **Agent 07 — Unified Library & Search Specialist. Stage 2 (arsitektur & kontrak).**
> **Tanggal:** 2026-12-06 ~21:40 WIB (perintah GAS owner 21:38 WIB).
> **Status:** Kontrak Stage 2 — desain saja. **Tidak ada kode produksi diubah, tidak ada
> commit/push, tidak ada test dieksekusi** (Gradle lokal diblokir — `docs/DECISIONS.md` #20;
> CI adalah mesin verifikasi). **Tidak ada klaim test lolos.**
> **Pemilik eksklusif file ini:** Agent 07. Jangan ubah file agen lain dari dokumen ini.
> **Repo:** lokal `main` `0c8c9c8126` (isi sama dengan remote
> `93c91c182fdf35114b8ccd8317aaad21344a1d98` — jangan force-push/rebase).

## Cara membaca dokumen ini

- **Kontrak = nama + tanggung jawab + dependensi, bukan kode.** Tidak ada potongan kode
  implementasi di dokumen ini; nama yang diusulkan adalah proposal untuk diratifikasi
  Agent 00/01 (penempatan modul) dan Agent 08 (skema) — lihat §7.
- **"Terverifikasi dari disk"** = dibaca langsung dari file yang disebut (path + simbol).
  Yang berasal dari dokumen Stage 0/1 dikutip dengan sumbernya; yang belum diverifikasi
  ditulis **"tidak terverifikasi"**.
- **Aturan mengikat yang diwarisi (tidak dinegosiasi ulang di sini):**
  TASK_2 §4 (agregasi presentasi, bukan model persistensi bersama; jangan paksa
  anime/drama ke `Chapter`/`Page`); 00-executive-plan §3.4 (bottom nav 5/5);
  00-executive-plan §8 (8 keputusan owner terbuka); SEC-01 **DEFERRED** (owner 21:26 WIB,
  "biarin saja hardcode itu" — jangan sentuh, lihat §7.5);
  TMDB API Terms §1.C (larang pelatihan ML/AI dari konten TMDB — 04-provider-research §7);
  DECISIONS.md #18 (0 data palsu; state kosong jujur); DECISIONS.md #19 (tanpa pemutar video).
- **Dokumen yang dibaca dulu (penuh):** `TASK_1.md` (Stage 6), `TASK_2.md` (§4, §7 Stage 2 +
  Stage 8, §8, §9 Wave A/E/F), `00-baseline.md`, `00-executive-plan.md` (§3.4, §6 Wave A),
  `01-repository-inventory.md`, `02-feature-gap-analysis.md` (F25–F30),
  `06-ui-ux-plan.md` (897 baris — diverifikasi + dijadikan dasar, bukan ditulis ulang),
  `04-provider-research.md` (khusus §7 TMDB, §15 matriks), `security-privacy-review.md` (§7),
  `feature-acceptance-stage1.md` (§0–§1, konvensi universal), `05-data-model-and-migrations.md`
  (§5–§6), `AGENTS.md` repo; skill `architecture/SKILL.md`,
  `architecture-patterns/SKILL.md`, `design/SKILL.md`,
  `android_phase_ci_verification/SKILL.md` (dibaca penuh sebelum dipakai).
- **Pola arsitektur yang dipakai:** Clean Architecture + Hexagonal (ports & adapters) dari
  skill `architecture-patterns` — dependensi mengarah ke dalam; domain tidak mengimpor
  UI/data; agregasi unified adalah **use-case presentasi** di atas port repository domain
  yang berbeda, bukan lapisan persistensi baru. Skill `architecture` (bangunan) tidak
  relevan secara substansi selain prinsip "bedakan maksud desain dari syarat teknis" —
  dicatat agar tidak diklaim sebagai dasar. Skill `design` dipakai untuk hierarki
  (satu rank-1 per layar), spacing 8dp, kontras, dan aturan "desain keempat state
  non-happy sebelum memoles happy state".

## 0. Ringkasan eksekutif

| Fitur | Status Stage 0 | Wave | Inti kontrak dokumen ini |
|---|---|---|---|
| F25 Unified Entertainment Library | partial | A | `UnifiedMediaItem` + `MediaType` segmen di `LibraryTab`; agregasi `Flow.combine` atas 3 repository; tanpa tabel bersama |
| F26 Universal Search | partial | A | Perluas `SearchViewModel` (cancel sudah ada; tambah debounce, dedup lintas sumber, pagination global, state per sumber) |
| F28 Unified Activity Timeline | partial | F | `ActivityEvent` turunan dari `history` + progres episode; idempotency key anti-duplikat sync; local-first, privacy-aware |
| F29 Custom Dashboard Widgets | partial | E | 1 section per instance widget Glance; konfigurasi per widget-ID di preferensi; baca cache/DB lokal saja, tanpa fetch jaringan |
| F27 Cross-Media Recommendations | missing | E | `Recommendation` display-only (relasi eksplisit F18 → tag bersama → provider apa adanya); provenance + confidence wajib; **tanpa pelatihan ML dari konten TMDB** |
| F30 Multi-Provider Availability | missing | D | `AvailabilityInfo` (provider + region + `fetchedAt`); metadata ≠ legal availability; region dari preferensi, bukan GPS |

**Keputusan navigasi final yang direkomendasikan (detail §4): A+C yang dipertajam —
"5 tab tetap; segmen media-type di dalam Library + Discover; Kalender dan Aktivitas
sebagai tujuan tingkat kedua; tanpa tab ke-6; tanpa Profile tab (tanpa akun)."**
Alternatif B (tab per media-type) dan D (semua di More) ditolak dengan alasan tercatat
di §4.3. Keputusan ini masih butuh ratifikasi Agent 00/10 + owner (titik keputusan
D-07-1/D-07-2, §8).

**Yang TIDAK dirancang ulang di sini (dependensi eksplisit, §7):** model
`AnimeSeries/Season/Episode` dan `DramaShow/Season/Episode` (Agent 03/05/08),
`MediaId` kanonik + tabel mapping external-ID + merge rules (Agent 08, 05 §5 butir 1–3 —
masih terbuka), adapter provider (Agent 03–06 + 09), skema `.sqm` (Agent 08),
keputusan legal F30 (Agent 09/11), desain visual Stitch S6–S8 (Agent 10).

---

## 1. Verifikasi dari kode + 06-ui-ux-plan.md

Semua butir di bawah diverifikasi dari disk pada 2026-12-06 ~21:40 WIB
(`grep`/`find`, tanpa `rg`, tanpa `./gradlew`).

### 1.1 Struktur navigasi sebenarnya

**Kerangka:** Jetpack Navigation 3 (`NavKey` type-safe, `NavigatorDisplay`,
`NavigationSuiteScaffold`). Bukan Navigation 2 / bukan NavHost string-route.

| Artefak | Temuan terverifikasi |
|---|---|
| `core/navigation/.../AppRoutes.kt` | ±33 deklarasi `NavKey` (`HomeRoute`, `DeepLinkRoute`, `WebViewRoute`, `MangaRoute(mangaId, fromSource)`, `MangaNotesRoute`, `TrackInfoDialogRoute`, `GlobalSearchRoute(searchQuery, extensionFilter?)`, `UpcomingRoute`, `BrowseSourceRoute`, `ExtensionDetailsRoute`, `ExtensionFilterRoute`, `Migrate*` (5), `SourcesFilterRoute`, `SourcePreferencesRoute`, `CategoryRoute`, `DownloadQueueRoute`, `NewUpdateRoute`, `OnboardingRoute`, `StatsRoute`, `SupportUsRoute`, `AboutRoute`, `AppLanguageRoute`, `BackupSchemaRoute`, `ClearDatabaseRoute`, `CreateBackupRoute`, `DebugInfoRoute`, `ExtensionStoresRoute`, `OpenSourceLicensesRoute`, `RestoreBackupRoute(uri)`, `SettingsSearchRoute`, `WorkerInfoRoute`). **Tidak ada** route Anime/Drama/Episode/Season/Watchlist/Calendar/Activity/Recommendation. |
| `app/.../core/navigation/AppNavGraph.kt` | **45 `entry<>`** (dihitung ulang) — cocok dengan Agent 10, bukan 33 (Agent 01). Selisih dijelaskan sebagian karena entry `Settings*Screen` (Advanced/Appearance/Browse/Data/Download/Library/Reader/Security/Tracking) + `SettingsMainScreen` didefinisikan di luar `AppRoutes.kt`; **diskrepansi hitung D-02 (00-executive-plan §9) tetap terbuka untuk rekonsiliasi final Agent 01** — dokumen ini memakai 45 entry sebagai angka graph, ±33 sebagai angka deklarasi di `AppRoutes.kt`. |
| `app/.../ui/home/HomeScreen.kt` (355 baris) | `sealed interface TopLevelRoute : NavKey` dengan 5 `data object`: `Library` (`label_library`), `Updates` (`label_recent_updates`, badge `newUpdatesCount`), `History` (`label_recent_manga`), `Browse` (`browse`, badge `extensionUpdatesCount`), `More` (`label_more`). `NavigationSuiteScaffold`: `NavigationBar` di ponsel, `NavigationRail` di tablet (`isTabletUi()`, ambang `smallestScreenWidthDp >= 720`). Tiap tab punya back stack sendiri (`rememberNavigator`, `SaveableStateProvider` per `contentKey`, transisi fade-through 200 ms, `predictivePopTransitionSpec`). Ketuk ulang tab aktif → event `reselect`. `ShowBottomNavEvent` bisa menyembunyikan nav bawah (dipakai reader). |
| `Navigator` (`core/navigation/.../Navigator.kt`) | Membungkus `NavBackStack<NavKey>` (`push/replace/popTo/replaceAll`, `rememberSaveableStateHolderNavEntryDecorator`, `SinglePaneSceneStrategy`, predictive-pop). Scene khusus: `OverlaySheetScene` (dialog tracker), `TwoPaneSettingsScene.fullScreen()` / `.listPane()` (pengaturan). |
| Deep link | Hanya `DeepLinkRoute(query)` + `MainActivity` menangani intent `.tachibk` (backup) dan deep link; `AssistContentManager` memetakan `NavKey` → URL untuk assist. **Tidak terverifikasi** ada App Link terverifikasi per konten (06 Lampiran B). |

**Kesimpulan navigasi:** kapasitas tab bawah **5/5 penuh** — fakta keras M3 (3–5 destinasi
tingkat atas). 8 area unified (Manga/Anime/Drama/Discover/Library/Calendar/Activity/
Profile+Settings) tidak bisa masing-masing jadi tab. Keputusan di §4.

### 1.2 Layar Library / Discover / Search yang ada

| Layar | File kunci | Yang sudah ada (terverifikasi) | Yang hilang untuk unified |
|---|---|---|---|
| Pustaka | `app/.../ui/library/LibraryTab.kt` (262 baris), `LibraryViewModel.kt`, `presentation/library/components/` (12 file: `LibraryPager`, `LibraryTabs`, `LibraryContent`, `LibraryToolbar`, `LibraryContinueReadingHero`, `LibraryCompactGrid`, `LibraryComfortableGrid`, `LibraryList`, `LazyLibraryGrid`, `CommonMangaItem`, `LibraryBadges`, `GlobalSearchItem`) | Kategori sebagai `PrimaryScrollableTabRow` (`LibraryTabs.kt:21`); 4 mode tampil (`LibraryDisplayMode`: CompactGrid/ComfortableGrid/List/CoverOnlyGrid); hero "Lanjut Baca" (`LibraryContinueReadingHero`); progres `readProgress() = readCount/totalChapters`; `LibraryViewModel.state: StateFlow<State>` dari `combine(...)` atas kategori + filter tracker + query (`searchQuery: MutableStateFlow`, `search()`); pencarian pustaka lokal `LibrarySearchAst/Lexer/Parser` (`domain/.../library/model/search/`); filter TriState; multi-select. | **Tidak ada pembeda media-type**: 0 hit `mediaType`/`MediaType` di `LibraryViewModel.kt`, `Manga.kt`, `LibraryManga.kt` — pustaka "terpadu" hanya karena Anoboy/Jucelebrity menyamar sebagai `Manga` (02 F25). Tidak ada segmen Manga/Anime/Drama, tidak ada rak per media, tidak ada agregasi lintas domain. |
| Detail manga | `presentation/manga/MangaScreen.kt` + `components/` (19 file) | Small/Large (ponsel 1 kolom / tablet 2 kolom), `MangaInfoHeader`, `MangaReadingProgressCard`, `MangaChapterRangeChips` (>50 chapter). | `MangaViewModel.State` hanya `Loading`/`Success` — **tidak ada `State.Error`** (06 §1.5). Gagal muat detail tidak terverifikasi tampilannya. Layar detail anime/drama **dilarang meniru celah ini** — wajib punya `Error` sejak awal (§5). |
| Jelajahi / Discover | `app/.../ui/browse/BrowseTab.kt` (`TabbedScreen` 3 tab atas: Sumber/Ekstensi/Migrasi), `presentation/browse/` (9 file: `SourcesScreen`, `BrowseSourceScreen`, `GlobalSearchScreen`, `ExtensionsScreen`, `ExtensionStoresScreen`, …) | `SourcesScreen` (seksi Terakhir Digunakan > Tersemat > Sumber Bawaan > grup bahasa; chip filter bahasa; badge "Bawaan" vs "Ekstensi"); `BrowseSourceScreen` (katalog per sumber + filter); 9 sumber bawaan (`BundledSources.all()`). | Tidak ada katalog gabungan ber-rak; tidak ada segmen media-type; tidak ada filter musim/genre/studio/negara. |
| Pencarian global | `app/.../ui/browse/source/globalsearch/SearchViewModel.kt` (baca penuh — 300+ baris), `GlobalSearchViewModel.kt` (59 baris, delegasi tipis), `GlobalSearchRoute(searchQuery, extensionFilter?)` | **Sudah ada dan bagus sebagai fondasi:** `searchJob?.cancel()` (batalkan request basi); `Dispatchers.IO.limitedParallelism(5)`; fan-out `async` per sumber + `awaitAll()`; state **per sumber** `Map<Source, SearchItemResult>` dengan `SearchItemResult` sealed (`Loading` / `Error(throwable)` / `Success(result: List<Manga>)`); `progress`/`total` (jumlah sumber selesai); `distinctBy { it.url }` **dalam satu sumber**; `networkToLocalManga()`; filter `SourceFilter` (`All` / `PinnedOnly`); `onlyShowHasResults`; guard query sama (`lastQuery`/`lastSourceFilter`); `isActive` sebelum `updateItem`. | **Tidak ada debounce** (0 hit `debounce`/`delay(` di paket `globalsearch/` — `search()` dipanggil langsung saat query/filter berubah); **tidak ada dedup lintas sumber** (hasil dikelompokkan per sumber, judul sama dari 2 sumber tampil 2x); **tidak ada pagination global** (hanya `getSearchManga(1, …)` — halaman 1 per sumber; `MangasPage.hasNextPage` ada tapi tidak dipakai agregasi global); **hanya sumber manga yang terpasang** (tidak ada katalog anime/drama/provider); tidak ada filter media-type/provider; tidak ada state offline khusus (offline = `Error` per sumber via `ExceptionFormatter`). Koreksi terhadap 02 F26: file ViewModel bernama `SearchViewModel.kt` (bukan `SearchViewModel` di path yang dikutip 02 — nama sama, path `globalsearch/` terverifikasi). |
| Riwayat | `presentation/history/HistoryScreen.kt`, `app/.../ui/history/HistoryTab.kt` | Dikelompokkan per tanggal relatif; hapus per item/semua (dialog); tombol lanjutkan. Data dari `history` (`read_at`, `read_duration`). | Posisi halaman terakhir tidak ada; tidak ada peristiwa tontonan/status/milestone; bukan linimasa unified. |
| Update | `presentation/updates/UpdatesScreen.kt` | Dikelompokkan per tanggal; chip filter horizontal (4 filter, `UpdatesFilterStateTest` 6 test); multi-select. | Tidak ada state error eksplisit (gagal refresh = tidak terverifikasi). |
| Kalender manga | `bacabareng/feature/upcoming/UpcomingScreen.kt` (`UpcomingRoute`) | Filter tahun/bulan + kategori (TriState); daftar manga yang akan update berdasar `state_chapter_next_update`; klik → `MangaRoute`. **Preseden pola kalender di repo** — tapi manga saja, tanpa tanggal tayang episode, tanpa zona waktu tayang, tanpa data provider anime/drama. | Bukan kalender musiman/rilis (F13/F21). Jangan dipaksa menampung anime/drama tanpa kontrak tanggal tayang (06 §2.6). |
| Statistik | `app/.../ui/stats/StatsScreen.kt` (`StatsRoute`) | Statistik baca lokal; `GetTotalReadDuration` (`history.read_duration`). | Cakupan vs F02 tidak terverifikasi (06 Lampiran B). Timeline ≠ statistik — jangan gabung paksa (06 §2.7). |
| Pengaturan | `presentation/more/settings/screen/` (10 entri, 5 grup Stitch) + `SettingsSearchScreen` | Appearance/Reader/Library/Downloads/Tracking/Browse/Data/Security/Advanced/About. `SettingsTrackingScreen` (12 tracker manga). | **Tidak ada grup Profil/Akun** — aplikasi lokal tanpa akun (DECISIONS.md #18). |

### 1.3 State loading / empty / error / offline yang sudah ada

Matriks 06 §1.5 diverifikasi ulang dan **diterima sebagai dasar** (tidak ditulis ulang
buta). Ringkasan yang mengikat kontrak ini:

| Layar | Loading | Empty (jujur) | Error eksplisit | Offline khusus | Partial |
|---|---|---|---|---|---|
| Pustaka | ◐ (kosong → empty) | ✅ 3 pesan (`LibraryPagerEmptyScreen`: cari kosong / filter aktif / kategori kosong) | ❌ | ❌ | ❌ |
| Detail manga | ✅ `State.Loading` | ◐ | ❌ (tanpa `State.Error`) | ❌ | ❌ |
| Reader | ✅ | — | ✅ `ReaderError` (pesan + Retry + "Open in WebView") | ❌ | ❌ |
| Update / Riwayat | ✅ `LoadingScreen` | ✅ | ❌ | ❌ | ❌ |
| Katalog per sumber | ✅ | ✅ + aksi | ✅ **satu-satunya error eksplisit** (Paging `LoadState.Error` + snackbar) | ◐ (`exception_offline` bila `!isOnline()`, bukan layar khusus) | ◐ implisit (snackbar + item tetap tampil) |
| Cari global | **tidak terverifikasi** (06: tidak ada hit `EmptyScreen`/`LoadingScreen` di grep — state per sumber ada di ViewModel, tampilan di `GlobalSearchScreen.kt` 106 baris belum diaudit per state) | — | per sumber (`SearchItemResult.Error`) | ❌ | ◐ implisit (per-sumber) |

**Pola baku yang wajib dipakai ulang layar baru:** `LoadingScreen` / `EmptyScreen`
(+ `EmptyScreenAction`) dari `presentation-core/.../screens/`; `PullRefresh` (M3);
snackbar untuk error non-fatal; `ExceptionFormatter.formattedMessage`
(`HttpException` → kode, `UnknownHostException` → `exception_offline` bila offline /
`exception_unknown_host` bila online, `NoResultsException` → `no_results_found`,
`SourceNotInstalledException` → `loader_not_implemented_error`).
**Gap terbesar:** tidak ada taksonomi error bersama dan tidak ada `State.Partial` /
state offline khusus di layar mana pun — kontrak §5 menutupnya untuk semua layar baru.

### 1.4 Komponen design system yang bisa dipakai ulang

Diterima dari 06 §1.4 (terverifikasi dari disk oleh Agent 10; saya verifikasi ulang
keberadaan file-nya, bukan tiap token):

- **Tema:** `BacaBarengColorScheme.kt` — dark 47 peran / light 33 peran; primary gelap
  `#CFBCFF`, `primaryContainer #6750A4`, tertiary emas `#E7C365`, surface/background
  `#141218`, `surfaceContainer` `#0F0D13`/`#1D1B21`/`#211F25`/`#2B292F`/`#36343A`,
  `onSurface #E7E0E9`, `onSurfaceVariant #CBC4D2`. 15 skema lain dipertahankan sebagai
  pilihan. **Semua warna lewat `MaterialTheme.colorScheme`** — 0 `Color(0x…)` di
  composable baru (pengecualian tercatat 06 §1.4.5: placeholder cover, scrim grid,
  tint tracker hijau `0xFF4CAF50` — bersihkan saat layar terkait disentuh).
- **Tipografi:** `BacaBarengTypography.kt` — 7 gaya override (headlineLarge 32/40 Bold,
  headlineMedium 24/32 SemiBold, headlineSmall 20/28 SemiBold, titleLarge 18/24 SemiBold,
  titleMedium 16/22 SemiBold, labelMedium 12/16, labelSmall 11/14); sisanya default M3.
  **Font Plus Jakarta Sans + Inter BELUM ada sebagai resource** (`res/font/` kosong) —
  keputusan owner terbuka (00 §8 #6); layar baru memakai tipografi sistem yang sama
  sampai font mendarat, jangan pakai font sementara per layar.
- **Bentuk:** `BacaBarengShapes.kt` — hanya `extraLarge = 24.dp` override; radius
  kartu/cover 8–16, chip/badge/tombol pill, sheet/dialog 24.
- **Komponen bersama `presentation-core/.../components/`:** `ActionButton`, `Badges`,
  `CircularProgressIndicator`, `CollapsibleBox`, `LabeledCheckbox`, `LazyColumnWithAction`,
  `LazyGrid`, `LazyList`, `LinkIcon`, `ListGroupHeader`, `Pill`, `SectionCard`,
  `SettingsItems`, `TwoPanelBox`, `VerticalFastScroller`, `WheelPicker`, `AdaptiveSheet`,
  `material/` (AlertDialog, Button, IconButtonTokens, IconToggleButton, PullRefresh,
  Scaffold, Slider, Surface, Tabs), `screens/` (`EmptyScreen`, `InfoScreen`,
  `LoadingScreen`), util (`WindowSize`, `Elevation`, `PaddingValues`, `LazyListState`).
- **Komponen per fitur yang dipakai ulang:** `LibraryTabs` (`PrimaryScrollableTabRow`
  — pola tab atas yang sudah ada), `TabbedScreen`/`TabbedDialog`, `CommonMangaItem`
  (kartu grid — pola kartu media), `LibraryContinueReadingHero` (pola hero lanjut),
  `MangaChapterListItem` (pola baris progres — **jangan** dipakai mentah untuk episode;
  butuh varian episode dari Agent 04/06), `TrackInfoDialogRoute` (pola dialog tracker),
  `TwoPaneSettingsScene` (pola list-detail tablet — dipakai ulang untuk detail
  anime/drama layar lebar).
- **Aturan yang mengikat (06 §3.1):** tanpa drop shadow (lapisan tonal + border 1px
  `rgba(202,196,208,0.12)`); spacing 4/8/16/24/32; bilah bawah 80; target sentuh ≥48dp;
  baris daftar min. 56; edge-to-edge satu cara (`Scaffold` `innerPadding` saja);
  ambang tablet 720dp dipertahankan (bukan migrasi `WindowSizeClass` diam-diam);
  layar baru wajib varian ponsel + tablet (Small/Large seperti `MangaScreen`).

### 1.5 Widget yang ada (`presentation-widget`, 11 file `.kt`, 0 test)

Terverifikasi dari disk (`ls` + `WidgetManager.kt`):

| Artefak | Temuan |
|---|---|
| `BaseUpdatesGridGlanceWidget.kt` (+ `UpdatesGridGlanceWidget`, `UpdatesGridCoverScreenGlanceWidget`, 2 receiver) | Glance 1.2.0, `GlanceAppWidget` + `provideGlance`. Isi: grid update manga, **maks. 5 judul dari cache home, tanpa fetch jaringan** (MEMORY 2026-12-05). |
| `components/UpdatesWidget.kt`, `UpdatesMangaCover.kt`, `LockedWidget.kt` | Pola widget terkunci sudah ada (`LockedWidget`) — dipakai ulang untuk state terkunci/privasi F29. |
| `WidgetManager.kt` | `init(scope)`, `onWidgetEnabled/onWidgetDisabled`. |
| `di/PresentationWidgetGraph.kt`, `util/GlanceUtils.kt` | Wiring DI Metro + util Glance. |
| Test | **0 test** di `presentation-widget/` (00-baseline §2.4; 00-executive-plan §1). |

**Yang hilang (02 F29):** konfigurasi per widget (pilih section), widget "Lanjut Baca" /
"Lanjut Tonton", widget kalender/musiman, ukuran/layout pilihan. Skill Glance resmi
sudah dipetakan (`glance-canonical-layouts`, `glance-appwidget-updates-and-memory` —
SKILLS-FEATURE-EXPANSION §2.1) — dibaca penuh di Stage 8 sebelum implementasi widget.

### 1.6 Data yang sudah ada untuk agregasi (fondasi Wave A)

- `manga.sq#getFavorites`, `getDuplicateLibraryManga` (duplikat via `LIKE lower(title)` +
  `manga_track` berbagi `tracker_id`+`remote_id`), `getUpcomingManga`, `getReadMangaNotInLibrary`.
- `history.sq` (terverifikasi dari disk): tabel `history(id, manga_id FK, chapter_id UNIQUE FK,
  read_at Instant?, read_duration INTEGER)`; `upsert` **mengakumulasi** `read_duration`
  (`read_duration = read_duration + excluded.read_duration`); indeks `history_manga_id_index`,
  `history_read_at_index`; `removeAllHistory`, `resetHistoryByMangaId`, `removeResettedHistory`,
  `getReadDuration` (`coalesce(sum(read_duration), 0)`).
- `chapter.sq` / `manga_track.sq` / `category.sq` / `manga_category.sq` — lihat 01 §5.
- **Tidak ada** tabel `anime_*` / `drama_*` / `activity_event` / `external_id` / `availability`
  (05 §6; grep 0 — 01 §4.2). Semua itu dependensi Agent 08 (§7).

---

## 2. Prinsip arsitektur unified (mengikat)

1. **Agregasi presentasi, bukan persistensi bersama.** Setiap media tetap di agregat
   domainnya sendiri (`Manga`/`Chapter`, `AnimeSeries`/`Season`/`Episode`,
   `DramaShow`/`Season`/`Episode` — dua yang terakhir milik Agent 03/05/08).
   Lapisan unified hanya **membaca** repository domain lewat port dan menggabungkan
   hasilnya di memori/Flow untuk tampilan. Tidak ada tabel `unified_media`, tidak ada
   `UNION` SQL lintas domain sebagai kebenaran, tidak ada migrasi yang melebur model.
2. **`MediaItem` bersama hanya untuk listing/search tingkat tinggi** (TASK_2 §4).
   `UnifiedMediaItem` adalah model presentasi (tidak dipersistensikan, tidak punya
   logika progres sendiri). Begitu pengguna membuka detail, navigasi memakai rute +
   model domain spesifik (`MangaRoute` / `AnimeRoute` / `DramaRoute`) — tidak ada
   "detail unified".
3. **Progres tidak dicampur.** Progres manga = rasio chapter (`readCount/totalChapters`,
   preseden `readProgress()`); progres anime/drama = rasio episode reguler (spesial
   tidak dihitung — feature-acceptance-stage1 konvensi F14/F20); show tidak ditandai
   selesai bila jumlah episode tidak diketahui. Satu kartu unified menampilkan **satu**
   progres dari domain asalnya, dengan label satuan yang benar ("Bab 12/42" vs
   "Episode 7/12" vs "S2 E10").
4. **Peristiwa adalah turunan, bukan kebenaran kedua** (02 F28). Timeline dihitung dari
   `history` + progres episode + perubahan status; tidak ada penulisan ganda (satu aksi
   pengguna = satu baris sumber kebenaran + nol/turunan). Dedup adalah fungsi dari
   kunci idempotensi, bukan penghapusan data.
5. **Kegagalan parsial adalah keadaan normal.** Satu provider/sumber gagal ≠ seluruh
   layar gagal. Setiap agregasi memodelkan hasil per sumber (`Loading/Success/Error/
   Empty`) dan layar menampilkan `Partial` bila sebagian gagal — pola ini sudah ada
   secara implisit di `SearchViewModel` (`Map<Source, SearchItemResult>`) dan dijadikan
   pola baku §5.
6. **Local-first, privacy-aware.** Semua agregasi bekerja penuh offline dari DB lokal;
   provider hanya menambah (katalog/rekomendasi/ketersediaan) dan selalu dengan
   penanda kesegaran. Tidak ada data pustaka/riwayat yang dikirim ke provider tanpa
   aksi pencarian/pengayaan eksplisit pengguna; query pencarian tidak di-log
   (02 F26; security §7.3 S4).
7. **Tanpa data palsu** (DECISIONS.md #18; 06 §3.2). Tidak ada rating bintang, jumlah
   pembaca, "Pilihan Editor", peringkat, rekomendasi tanpa sumber, atau angka sosial.
   Rak/section disembunyikan bila datanya belum ada (preseden: hero "Lanjut Baca"
   sembunyi bila belum ada yang dibaca). Tanggal tidak diketahui = "tanggal belum
   diketahui", bukan tanggal karangan.
8. **Satu sumber kebenaran per keputusan.** Dokumen ini tidak mendefinisikan ulang:
   skema (Agent 08), adapter provider (Agent 03–06/09), desain visual (Agent 10),
   matriks test (Agent 12). Bila kontrak di sini bertentangan dengan dokumen mereka,
   yang berlaku adalah dokumen pemiliknya + keputusan koordinator (Agent 00).

---

## 3. Kontrak unified per fitur

Template per fitur mengikuti TASK_2 §8 (diringkas ke butir yang diputuskan Stage 2;
butir implementasi penuh — test, changelog — milik Stage 8/Agent 12/14).

### 3.1 F25 — Unified Entertainment Library (partial, M, Wave A)

**Masalah pengguna:** satu pustaka untuk semua hiburan, dengan detail yang tetap khas
tiap media (02 F25).

**Status & bukti:** partial. Pustaka hari ini menampilkan semua favorit (termasuk
Anoboy/Jucelebrity) dalam satu daftar **karena semuanya `Manga`** — bukan karena ada
agregasi. 0 hit `mediaType` di model/domain pustaka (§1.2). `LibraryManga` hanya
agregasi manga.

**Kontrak interface/presentasi yang dibutuhkan:**

| Nama (diusulkan) | Tanggung jawab | Dependensi |
|---|---|---|
| `MediaType` (enum presentasi/domain-tipis) | `Manga`, `Anime`, `Drama` (+ `All` hanya sebagai nilai filter UI, bukan tipe data). Satu-satunya enum bersama lintas media; tidak membawa perilaku domain. | — (diratifikasi Agent 01: penempatan modul `domain` vs `presentation-core`) |
| `MediaRef` (value object tipis) | Referensi ke satu karya: `(mediaType, localId)` + opsional `canonicalId` bila Agent 08 memutuskan `media_id` kanonik (05 §5 butir 1 — **masih terbuka**). Dipakai sebagai kunci daftar, deep-link, dan dedup tampilan. **Bukan** identitas kanonik sampai Agent 08 memutuskan. | Agent 08: keputusan `media_id` vs mapping per-sumber |
| `UnifiedMediaItem` (model presentasi, tidak dipersistensikan) | Satu baris/kartu pustaka lintas media: `ref: MediaRef`, `title`, `coverUrl?`, `mediaType`, `progressLabel` (string sudah diformat per domain, mis. "Bab 12/42" / "Episode 7/12"), `progressFraction: Float?` (null bila total tidak diketahui — jangan tampilkan persen palsu), `statusLabel?` (status baca/tonton lokal), `sourceLabel?` (nama sumber/provider), `updatedAt: Instant?`, `deepLink: NavKey` (rute detail domain spesifik). Tidak menyimpan progres; hanya menampilkan proyeksi domain. | `Manga` + `LibraryManga` (ada); `AnimeSeries` + progres episode (Agent 03/04/08); `DramaShow` + progres episode (Agent 05/06/08) |
| `GetUnifiedLibraryItems` (interactor/use-case, pola `domain/.../interactor/`) | Menggabungkan `Flow<List<LibraryManga>>` (manga, ada) + `Flow<List<AnimeSeries…>>` + `Flow<List<DramaShow…>>` via `combine`; menerapkan filter `MediaType` + filter/sort pustaka yang sudah ada (F08, Agent 02); mengembalikan `Flow<UnifiedLibraryState>`; **tidak** menggabungkan list besar di memori tanpa paging (02 F25: agregasi di Flow/paging). Sampai F11/F19 mendarat, aliran anime/drama mengembalikan list kosong + state `Empty` yang jujur per segmen (bukan error). | `MangaRepository.getFavorites` (ada); repository anime/drama (Agent 08); `LibrarySort`/`LibraryDisplayMode` (ada — dipakai ulang) |
| `UnifiedLibraryState` | State layar pustaka unified — lihat §5.1. | §5 |
| `LibraryMediaTypeSegment` (komponen UI) | Segmen Manga/Anime/Drama di atas `LibraryTabs` (kategori) — lihat §4.2. Memakai `PrimaryScrollableTabRow` / segmented control dari `presentation-core` (jangan buat komponen tab baru bila yang ada cukup — skill design-system: "Build 3 instances before extracting"). | Agent 10 (desain final segmen) |

**Domain invariants:** tiap media tetap di agregatnya sendiri; `MediaRef`/`UnifiedMediaItem`
hanya untuk listing tingkat atas; progres manga (chapter) dan anime/drama (episode)
tidak dicampur; favorit lama Anoboy/Jucelebrity **tidak** dimigrasi paksa di v1 —
klasifikasi ulang (`media_type` atau tabel tautan) adalah keputusan + migrasi Agent 08
(02 F25) dengan verifikasi jumlah baris; sampai migrasi itu ada, segmen Anime/Drama
menampilkan entri lama itu apa adanya dengan label sumber (jujur soal asal data),
bukan menyembunyikannya.

**UI states:** loading / empty per tipe / populated + filter tipe (§5.1). **Tanpa** tab
bawah baru.

**Persistence changes:** **tidak ada di v1** dari sisi unified (tanpa tabel baru).
Perubahan yang mungkin dari Agent 08: penanda tipe untuk entri lama (kolom/tabel tautan)
+ `.sqm` + test migrasi — itu milik Agent 08, bukan kontrak ini.

**Provider/API dependency:** tidak ada (lokal dulu; F11/F19 memberi isi).

**Security/privacy:** tidak ada (data lokal).

**Aksesibilitas/lokalisasi:** filter tipe berteks ("Semua", "Manga", "Anime", "Drama" —
string base ID + EN di commit yang sama); segmen punya `contentDescription` aksi;
kartu pustaka satu unit fokus TalkBack (`mergeDescendants`, 06 §3.3).

**Performance constraints:** agregasi di Flow/paging; `contentType` + key primitif di
lazy list (preseden F08, 06 §2.5); jangan gabung list besar di memori.

**Acceptance criteria (Stage 8):** (1) pustaka menampilkan manga + anime + drama
dengan lencana tipe; (2) filter "Anime saja" benar; (3) favorit lama tidak
hilang/duplikat setelah migrasi klasifikasi (bila migrasi dilakukan); (4) tanpa
anime/drama di DB, segmen Anime/Drama menampilkan empty state jujur (bukan error,
bukan angka contoh); (5) alur pustaka → detail → baca tidak berubah (regresi reader
dilarang).

**Risiko & rollback:** klasifikasi ulang salah (sumber campur manga+anime) → rollback:
tampilkan pustaka manga saja (mode lama) lewat feature-flag/sembunyikan segmen.

### 3.2 F26 — Universal Search (partial, M, Wave A)

**Masalah pengguna:** cari judul sekali, dapat hasil dari semua katalog (manga + anime +
drama) tanpa duplikat (02 F26).

**Status & bukti:** partial. Fondasi sudah kuat (§1.2): cancel, paralelisme terbatas (5),
state per sumber, guard query sama. Yang hilang: debounce, dedup lintas sumber,
pagination global, lintas katalog anime/drama, filter provider/media-type.

**Kontrak interface/presentasi yang dibutuhkan:**

| Nama (diusulkan) | Tanggung jawab | Dependensi |
|---|---|---|
| `UniversalSearchViewModel` (perluasan `SearchViewModel`, bukan pengganti) | Mempertahankan seluruh perilaku `SearchViewModel` yang terverifikasi (cancel, `limitedParallelism(5)`, state per sumber, `isActive` guard) dan menambah: debounce, fan-out ke katalog anime/drama + provider, dedup lintas sumber, pagination global, filter media-type/provider. **Jangan** menulis ulang `SearchViewModel` dari nol; perluas lewat subclass/komposisi seperti `GlobalSearchViewModel` (59 baris) hari ini. | `SearchViewModel` (ada); katalog anime (Agent 03); katalog drama (Agent 05); adapter provider (Agent 03–06/09) |
| `SearchDebouncer` (aturan, bukan komponen baru bila `debounce()` Flow cukup) | Menunda eksekusi pencarian sampai pengguna berhenti mengetik; **nilai awal yang diusulkan 300 ms** (titik keputusan D-07-4 — dapat diubah dari pengujian, bukan konstanta sakral); membatalkan job lama saat query berubah (memakai `searchJob?.cancel()` yang sudah ada); tidak mengeksekusi query kosong; tidak menunda pencarian dari deep link/`initialQuery` (perilaku `GlobalSearchViewModel.init` dipertahankan). | — |
| `UniversalSearchSource` (port — satu antarmuka per sumber pencarian) | Kontrak minimal tiap sumber yang bisa dicari: `sourceId: String` (stabil, untuk kunci state), `displayName: String` (string resource, bukan nama mentah provider), `mediaTypes: Set<MediaType>`, `suspend fun searchPage(query, page, pageSize): SearchPage`. Adapter: `LocalLibrarySearchSource` (pustaka lokal, `LibrarySearchAst` — ada), `MangaCatalogueSearchSource` (membungkus `Source.getSearchManga` — ada), `AnimeCatalogSearchSource` (Agent 03), `DramaCatalogSearchSource` (Agent 05), `ProviderSearchSource` per provider (Agent 03–06, di belakang `RateLimitInterceptor` yang sudah ada). | Agent 03/05/09 (kontrak katalog + rate limit per provider) |
| `SearchPage` | `items: List<UnifiedMediaItem>`, `hasNextPage: Boolean`, `nextPage: Int?`. **Tidak ada skor gabungan lintas provider** — skor antar provider tak sebanding (02 F26 invariant) dan tidak digabung/diurutkan silang. Urutan tampilan: dikelompokkan per sumber/media-type (preseden `GlobalSearchScreen` hari ini), bukan ranking global. | `UnifiedMediaItem` (§3.1) |
| `SearchDedupPolicy` | Aturan dedup lintas sumber — **hanya dari ID provider** (tabel mapping external-ID Agent 08) dengan confidence: `High` (ID sama di ≥2 sumber tepercaya) → gabung jadi 1 hasil dengan daftar sumber; `Low`/tanpa ID → **tampilkan terpisah dengan label sumber** (jangan gabung dari judul saja — larangan F18 berlaku di sini). Hasil gabungan menampilkan semua sumber + provenance per sumber. Titik keputusan D-07-5. | Agent 08: tabel mapping external-ID (05 §5 butir 2) + merge rules (butir 3); Agent 01/02: normalisasi judul untuk F09 (05 §5 butir 4) |
| `UniversalSearchState` | State layar — lihat §5.2. Mempertahankan `progress`/`total` per sumber dari `SearchViewModel.State` hari ini. | §5 |
| `GlobalSearchRoute` (perluasan, bukan rute baru) | Tambah parameter opsional `mediaType: MediaType?` (default null = semua) dan `providerFilter: String?` — rute yang sama, deep-link lama tetap jalan. **Tidak ada** `UniversalSearchRoute` baru (menghindari duplikasi rute pencarian). Keputusan ini diratifikasi Agent 01 (pemilik `AppRoutes.kt`). | Agent 01 |

**Domain invariants:** hasil dari sumber berbeda = entri berbeda sampai terbukti sama
(ID provider / F09); batalkan request basi (jangan tampilkan hasil query lama —
`isActive` guard yang sudah ada dipertahankan); jangan gabungkan skor antar provider;
pencarian tidak menulis data pengguna; riwayat pencarian (bila ditambah) = preferensi
opsional, bukan tabel media.

**UI states:** loading per sumber / error per sumber / empty / populated + debounce
terlihat (indikator "mencari…") / offline (hanya lokal) / partial (§5.2).

**Persistence changes:** tidak ada (riwayat pencarian opsional — preferensi).

**Provider/API dependency:** tahap 1 = sumber + pustaka yang ada; tahap 2 = F11/F19/F23
(provider anime/drama). Rate limit per-host sudah ada (`RateLimitInterceptor`,
`SpecificHostRateLimitInterceptor`); adapter baru wajib menghormati 429 + `Retry-After`
(security §7.4).

**Security/privacy:** query tidak dikirim ke provider tanpa aksi pencarian itu sendiri;
jangan log query (security §7.3 S4); jangan kirim judul pustaka ke provider untuk
"pencarian" tanpa query pengguna.

**Aksesibilitas/lokalisasi:** hasil berteks + label sumber/provider; filter media-type
berteks; string ID+EN; traversal fokus: bilah cari → filter → hasil.

**Performance constraints:** debounce + cancel (sudah ada polanya) + `limitedParallelism(5)`
dipertahankan; batas sumber bersamaan; pagination (jangan muat seluruh katalog);
cache hasil query terakhir di memori selama sesi (bukan persistensi).

**Acceptance criteria (Stage 8):** (1) ketik cepat → hanya hasil query terakhir tampil
(debounce + cancel); (2) satu sumber error → sumber lain tetap tampil + error terlihat
(partial); (3) judul sama dari 2 sumber dengan ID provider sama → 1 hasil dengan 2
sumber; tanpa ID sama → tampil terpisah dengan label sumber (atau didokumentasikan
tidak didedup di v1 — 02 F26 butir 3); (4) offline → hasil lokal saja + penanda
offline; (5) pagination: gulir ke bawah memuat halaman berikut per sumber tanpa
mengulang halaman 1; (6) `GlobalSearchRoute` lama (deep link) tetap jalan.

**Risiko & rollback:** dedup salah menggabung judul berbeda → rollback: kembalikan ke
hasil per-sumber (mode lama) lewat feature-flag.

### 3.3 F28 — Unified Activity Timeline (partial, M, Wave F)

**Masalah pengguna:** "apa yang saya lakukan minggu ini di semua media?" (02 F28).

**Status & bukti:** partial. Linimasa baca manga SUDAH ADA (`HistoryScreen` +
`HistoryViewModel` atas `history` + view `historyView.sq`; tab `History`). Yang hilang:
peristiwa selain baca (status berubah, selesai, milestone, tontonan anime/drama),
gabungan baca + tonton dalam satu linimasa, dedup peristiwa dari sync.

**Kontrak interface/presentasi yang dibutuhkan:**

| Nama (diusulkan) | Tanggung jawab | Dependensi |
|---|---|---|
| `ActivityEventKind` (enum) | `ChapterRead`, `EpisodeWatched`, `StatusChanged`, `Completed` (manga/anime/drama selesai), `Milestone` (mis. streak/100 bab — hanya dari data yang ada, tanpa angka karangan). Jenis baru hanya ditambah bila ada sumber datanya. | Agent 02 (F02 statistik — definisi milestone); Agent 04/06 (event tontonan) |
| `ActivityEvent` (model presentasi turunan) | Satu baris linimasa: `id: String` (**kunci idempotensi**, lihat bawah), `mediaRef: MediaRef`, `kind`, `occurredAt: Instant` (UTC simpan, tampil zona perangkat), `title`, `detailLabel?` (mis. "Bab 12", "S2 E10", "Selesai"), `origin: ActivityOrigin` (`Local` / `TrackerSync` / `Import`). **Turunan** — dihitung dari sumber kebenaran, bukan ditulis sebagai baris baru saat aksi terjadi (kecuali Agent 08 memutuskan tabel `activity_event` diperlukan untuk dedup — lihat dependensi). | Agent 08: `history` (ada) + progres episode (F14/F20) + status (F15/F22) sebagai sumber event |
| `ActivityIdempotencyKey` (aturan) | Kunci dedup: `(mediaRef, kind, occurredAt, originEventId?)`. Aturan: dua peristiwa dengan kunci sama = satu peristiwa (tampilkan sekali); peristiwa sync (`origin = TrackerSync`) dengan kunci yang sama dengan peristiwa lokal = **satu** peristiwa (jangan gandakan event dari sync — TASK_2 F28); `read_duration` yang diakumulasi di `history.upsert` **tidak** menghasilkan peristiwa baru per akumulasi (satu peristiwa per `chapter_id`, preseden `history.chapter_id UNIQUE`). Tanpa backend sync (F07 ditahan, keputusan owner — 00 §8 #5), dedup sync hari ini bersifat **defensif** (kontrak siap, bukan perilaku yang diuji terhadap backend yang belum ada). | Agent 08 (keputusan tabel vs query turunan); Agent 12 (test dedup) |
| `GetActivityTimeline` (interactor/use-case) | Query gabungan: `history` (baca — ada, `history_read_at_index` sudah ada) + progres episode anime/drama (F14/F20) + perubahan status (F15/F22, bila tercatat waktu) — digabung, diurutkan kronologis menurun, di-`paging` (bukan muat semua `history`); filter `MediaType` + filter `ActivityEventKind`; mendukung hapus (delegasi ke `removeAllHistory`/`resetHistoryByMangaId` yang sudah ada di `history.sq` + penghapusan progres episode milik Agent 04/06). | Agent 08; Agent 04/06 |
| `ActivityTimelineState` | State layar — lihat §5.3. | §5 |

**Domain invariants:** peristiwa = fakta turunan (dari `history`/progres), bukan tabel
kebenaran kedua; urutan kronologis dari `read_at`/timestamp tonton; jangan duplikasi
peristiwa yang sama dari dua sumber data; `HistoryScreen` lama dipertahankan sebagai
tampilan "baca saja" bila perlu (02 F28); hapus riwayat → linimasa kosong.

**UI states:** loading / empty / populated + filter per media/jenis + tanggal
dikelompokkan (§5.3). Penempatan layar: §4.4 (tab atas di dalam Riwayat).

**Persistence changes:** kemungkinan tabel `activity_event` **atau** query gabungan atas
`history` + progres episode — **keputusan Agent 08** (02 F28 menyarankan query dulu,
tabel bila perlu dedup); dokumen ini tidak memutuskan. Bila tabel diputuskan: `.sqm` +
test migrasi + nomor Proto backup (milik Agent 08).

**Provider/API dependency:** tidak ada.

**Security/privacy:** linimasa = data sensitif — **local-only di v1**: jangan ekspor,
jangan kirim, jangan tampilkan di widget/lock screen tanpa opt-in eksplisit; sediakan
hapus riwayat (sudah ada `removeAllHistory`/`resetHistoryByMangaId`); judul dewasa
tunduk pada toggle dewasa (02 F29/F16 — aturan yang sama). Notifikasi tidak memakai
isi linimasa (security SEC-07: konten notifikasi minimal).

**Aksesibilitas/lokalisasi:** peristiwa berteks + tanggal lokal (format lokal + zona
perangkat, simpan UTC); string ID+EN; filter berteks.

**Performance constraints:** paging linimasa (bukan muat semua `history`); indeks
`history_read_at_index` sudah ada; indeks waktu di tabel progres episode adalah
tuntutan ke Agent 08.

**Acceptance criteria (Stage 8):** (1) baca chapter + tonton episode di hari sama →
keduanya tampil berurutan; (2) filter "Anime saja" benar; (3) hapus riwayat → linimasa
kosong; (4) peristiwa sync yang sama tidak tampil ganda (diuji dengan fixture,
bukan backend nyata — F07 belum ada); (5) offline penuh (timeline lokal saja).

**Risiko & rollback:** duplikasi peristiwa → rollback: kembalikan ke History baca-saja.

### 3.4 F29 — Custom Dashboard Widgets (partial, M, Wave E)

**Masalah pengguna:** home screen menampilkan yang pengguna mau (lanjut baca, musim ini,
rencana) tanpa buka app (02 F29).

**Status & bukti:** partial. Widget home SUDAH ADA tapi tetap (fixed): grid update manga
(maks. 5 judul dari cache home, tanpa fetch jaringan — §1.5), 0 test. Yang hilang:
konfigurasi per widget, widget "lanjut baca"/"lanjut tonton", widget kalender/musiman.

**Kontrak interface/presentasi yang dibutuhkan:**

| Nama (diusulkan) | Tanggung jawab | Dependensi |
|---|---|---|
| `DashboardSectionId` (enum konfigurasi) | `ContinueReading`, `ContinueWatching`, `RecentlyUpdated`, `Seasonal` (musim ini — butuh F13), `Planned` (rencana/watchlist — butuh F15/F22). Section hanya ditawarkan bila sumber datanya ada; `Seasonal`/`Planned` **tidak** ditawarkan sebelum F13/F15/F22 mendarat (jangan tampilkan section kosong permanen sebagai pilihan). | Agent 03/04/06 (data musiman + watchlist); Agent 10 (desain section) |
| `DashboardWidgetConfig` (model konfigurasi, per instance widget) | `widgetId: Int` (ID AppWidget sistem), `section: DashboardSectionId`, `mediaTypeFilter: MediaType?` (null = semua — hanya bermakna untuk section lintas media), `maxItems: Int` (default 5 — preseden widget sekarang; batas atas mengikuti batas memori bitmap RemoteViews `6*W*H`, skill Glance). **Satu section per instance widget** (keterbatasan Glance/konfigurasi Android — titik keputusan D-07-6). Konfigurasi default = perilaku lama (grid update) agar widget lama tetap jalan. | Agent 08: penyimpanan konfigurasi (preferensi — repo memakai SharedPreferences, bukan DataStore; keputusan Agent 08/10); Agent 10 |
| `DashboardWidgetDataSource` (port baca lokal) | Satu-satunya sumber data widget: **cache/DB lokal saja** (query yang sama dengan `GetUnifiedLibraryItems`/`GetActivityTimeline`/update — dibatasi `maxItems`). **Dilarang** fetch jaringan dari widget (baterai + kebijakan widget sekarang). Update via WorkManager (`updateAppWidgetState` + `updateAll` — pola 02 F29) dengan interval berbatas; cover di-downsample (batas memori bitmap). | `GetUnifiedLibraryItems` (§3.1); Agent 08 (query berindeks) |
| `DashboardWidgetState` | State per widget — lihat §5.4. Termasuk `Locked` (memakai pola `LockedWidget` yang sudah ada) dan `Empty` jujur. | §5 |

**Domain invariants:** widget membaca cache/DB lokal saja; konfigurasi tersimpan aman
(preferensi per widget ID, bukan file mentah — 02 F29; penyimpanan token/secret tidak
relevan di sini, tapi aturan security §7.3 S5 berlaku bila konfigurasi kelak menyimpan
apa pun yang sensitif — tidak direncanakan); widget **tidak menulis** data pengguna
(tidak menandai baca/tonton dari widget di v1 — ketuk widget membuka app ke detail);
judul dewasa tidak tampil bila toggle dewasa mati; konten widget terlihat di lock
screen — hormati itu (02 F29).

**UI states:** loading / empty (jujur, bukan contoh) / populated / locked (§5.4).
Konfigurasi diubah dari app (layar konfigurasi widget — milik Agent 10) atau dari
konfigurasi sistem widget; ubah konfigurasi → widget berubah (via `updateAll`).

**Persistence changes:** konfigurasi widget (preferensi per widget ID) — keputusan
Agent 08/10; **tanpa** perubahan tabel media.

**Provider/API dependency:** tidak ada (data lokal).

**Security/privacy:** jangan tampilkan judul dewasa bila toggle dewasa mati; jangan
tampilkan isi linimasa sensitif (F28) di widget tanpa opt-in eksplisit (titik
keputusan D-07-9); konten lock-screen minimal (judul + progres saja).

**Aksesibilitas/lokalisasi:** ukuran teks widget mengikuti sistem; string ID+EN;
ketuk widget = membuka app (bukan aksi diam-diam).

**Performance constraints:** batas memori bitmap RemoteViews (`6*W*H` — skill Glance);
downsampling cover (Coil sudah ada); update berbatas (WorkManager, bukan polling);
tanpa fetch jaringan.

**Acceptance criteria (Stage 8):** (1) tambah widget "Lanjut Baca" → menampilkan judul
yang sedang dibaca; (2) ubah konfigurasi → widget berubah; (3) tanpa data → empty
state jujur; (4) widget lama (grid update) tetap jalan dengan konfigurasi default;
(5) widget tidak melakukan request jaringan (diuji dengan pemantauan jaringan /
verifikasi kode — Agent 12).

**Risiko & rollback:** update widget boros baterai/memori → rollback: kembalikan ke
widget update-grid tetap (feature-flag per section).

### 3.5 F27 — Cross-Media Recommendations + F30 — Multi-Provider Availability

Keduanya digabung di satu sub-bab karena berbagi sumber data (relasi + provider) dan
batas legal yang sama, tetapi kontraknya terpisah dan **F27 tidak bergantung pada F30**
(atau sebaliknya).

#### 3.5.1 F27 — Cross-Media Recommendations (missing, XL, Wave E)

**Masalah pengguna:** "suka manga ini → anime/drama apa yang sejenis?" (02 F27).

**Status & bukti:** missing. 0 hit rekomendasi lintas media; prasyaratnya pun missing:
F18 (relasi) missing, F01/F17 missing. Tidak ada data bersama antar media kecuali
`Track.remoteId` per tracker (manga-only).

**Urutan yang mengikat (02 F27): F18 → F01/F17 → F27.** F27 tidak dibangun sebelum
relasi eksplisit ada. Sampai saat itu, section rekomendasi **tidak digambar** (06 §4.1:
tidak digambar sampai ada data/provider — komponen "Rekomendasi Untukmu" sudah dihapus
dari desain gelombang 1).

**Kontrak interface/presentasi yang dibutuhkan:**

| Nama (diusulkan) | Tanggung jawab | Dependensi |
|---|---|---|
| `RecommendationReason` (enum + data) | `ExplicitRelation` (dari F18: adaptasi/sumber/sekuel/prekuel/spin-off), `SharedTag` (genre/tag bersama — ternormalisasi), `ProviderSuggestion` (data provider apa adanya). Setiap rekomendasi membawa **tepat satu** alasan utama + teks penjelasan (string resource, bukan skor mentah). | Agent 03/05 (F18 — relasi + confidence); Agent 02 (F01 — sinyal lokal) |
| `Recommendation` (model presentasi, display-only) | `target: MediaRef`, `reason: RecommendationReason`, `confidence: RecommendationConfidence` (`High`/`Medium`/`Low` — bukan angka persen palsu; `Low` tampil sebagai "kemungkinan", bukan fakta — feature-acceptance-stage1 F18), `provenance: RecommendationProvenance` (`provider`, `fetchedAt`, `relationType?`), `explanation: String` (sudah diformat, mis. "Adaptasi anime dari manga ini — Kitsu"). **Tidak ada skor gabungan lintas sumber.** | F18 (Agent 03/05/08); provider (Agent 09) |
| `GetCrossMediaRecommendations` (interactor/use-case) | Urutan sumber (mengikat): (1) relasi eksplisit F18 (confidence tertinggi); (2) tag/genre bersama dari data lokal (fallback bila tanpa relasi — harus berlabel "berdasarkan genre yang sama", bukan klaim hubungan); (3) data provider (`/recommendations` TMDB / relasi Kitsu — **ditampilkan/ diurutkan apa adanya**). Mengembalikan list kosong + state `Empty` jujur bila tanpa relasi dan tanpa provider (bukan saran palsu). **Dilarang** melatih model dari data apa pun di perangkat untuk fitur ini di v1 (lihat batas TMDB di bawah); rekomendasi berbasis aturan + data provider apa adanya. Opt-out: toggle mematikan section (disimpan di preferensi). | Agent 03/05/08 (F18); Agent 09/11 (batas provider) |
| `RecommendationSectionState` | State section rekomendasi di layar detail — lihat §5.5. Section disembunyikan bila kosong (aturan 06 §3.2 butir 2). | §5 |

**Batas TMDB §1.C (mengikat, 04 §7 + §14 R13):** konten TMDB **dilarang** dipakai
untuk melatih/memvalidasi ML/AI. Konsekuensi kontrak: rekomendasi yang memakai data
TMDB hanya boleh **menampilkan/mengurutkan data apa adanya** (mis. daftar
`/recommendations` TMDB + penjelasan provenance) — bukan melatih model darinya, bukan
mengekstrak fitur TMDB ke model lokal. Bila lisensi TMDB berakhir/dicabut, wajib
berhenti memakai dan menghapus/membersihkan semua konten TMDB termasuk cache
(§1.D). Keputusan batas ini milik Agent 11 di Stage 4 (04 §7.1 butir 4) — dokumen ini
hanya mengikatkan batasnya ke kontrak, bukan memutuskan ulang.

**Batas AniList:** AniList **restricted, DITAHAN** untuk katalog/tracking/rekomendasi baru
(ToS melarang layanan tracker pesaing; 04 §1.1; 00 §3.6). Relasi/rekomendasi AniList
(`relations`/`recommendations`) **tidak** dipakai F27 tanpa izin tertulis owner
(`contact@anilist.co`, oleh owner; agen dilarang menghubungi provider). Jangan jadikan
AniList dependensi kontrak.

**Domain invariants:** rekomendasi lintas media butuh relasi/ID, bukan kemiripan judul;
kepercayaan rendah → label "kemungkinan"; rekomendasi bukan data pengguna (boleh
dihitung ulang/hilang — cache saja); jangan rekomendasikan yang sudah selesai/dropped
kecuali diminta (feature-acceptance-stage1 F17).

**UI states:** loading / empty / populated + provenance per item (§5.5). Tanpa section
bila tanpa data.

**Persistence changes:** cache rekomendasi (opsional; boleh tanpa DB dulu — hitung dari
`history` + data tontonan lokal). Cache TMDB maks. 6 bulan (04 §7) — bila dipakai,
TTL ini milik Agent 08.

**Provider/API dependency:** F18 + AniList/TMDB (relasi + rekomendasi) — AniList
ditahan; TMDB butuh kunci owner (00 §8 #3); Kitsu (kategori/relasi) needs credentials;
Jikan `/recommendations` restricted, fallback saja (feature-acceptance-stage1 F17).

**Security/privacy:** lokal-first; riwayat tidak dikirim tanpa izin eksplisit; jangan
log judul; opt-out mematikan section.

**Performance constraints:** cache; hitung di background (`Dispatchers.IO`); batasi ke
pustaka/riwayat (bukan seluruh katalog).

**Acceptance criteria (Stage 8):** (1) detail manga menampilkan anime terkait (bila
relasi ada); (2) tiap saran menampilkan sumber + kepercayaan; (3) tanpa relasi →
tidak ada saran palsu (section kosong/disembunyikan); (4) opt-out menghilangkan
section; (5) tidak ada rekomendasi yang bersumber dari AniList baru; (6) tidak ada
data TMDB yang dipakai untuk pelatihan (diuji lewat review kode + batas adapter —
Agent 11/12).

**Risiko & rollback:** saran salah karena genre mentah (tidak ternormalisasi) →
rollback: matikan section (feature-flag); hapus cache.

#### 3.5.2 F30 — Multi-Provider Availability (missing, L, Wave D)

**Masalah pengguna:** "di layanan legal mana drama/anime ini bisa ditonton di wilayah
saya?" (02 F30).

**Status & bukti:** missing. 0 hit `availab|streaming.*provider|watch.*provider` di
`app/`, `domain/`, `data/` (02 F30). TMDB `where` tidak dipakai di kode. Sumber hanya
menunjukkan "katalog ada di sumber ini" — bukan ketersediaan legal.

**Kontrak interface/presentasi yang dibutuhkan:**

| Nama (diusulkan) | Tanggung jawab | Dependensi |
|---|---|---|
| `AvailabilityInfo` (model presentasi + cache) | `mediaRef: MediaRef`, `region: String` (kode region, mis. "ID" — dari preferensi pengguna, **bukan GPS**), `offers: List<ProviderOffer>`, `fetchedAt: Instant`, `freshnessLabel: String` (mis. "Data 3 hari lalu — bisa berubah"), `disclaimer: String` (string resource tetap — lihat bawah). Ketersediaan = **data provider + region + tanggal ambil** (bisa basi); jangan simpan sebagai fakta permanen. | Agent 08: tabel cache `(media, region)` + TTL; Agent 09/11: legal |
| `ProviderOffer` | `providerName: String` (teks, bukan hanya logo), `offerType: OfferType` (`Stream` / `Rent` / `Buy` / `Free` / `CatalogOnly`), `providerUrl: String?` (hanya bila provider mengizinkan deep-link; sanitasi skema `https:` saja — security §7.4 aturan umum), `note: String?`. **Tidak ada** tipe "tonton di sini" generik — tiap offer menyatakan jenisnya. | Agent 09 (TMDB `watch/providers` per region; TVmaze tidak memberi data streaming — 04 §15) |
| `GetAvailability` (interactor/use-case) | Mengambil dari cache dulu (tampilkan cache + label kesegaran bila ada), refresh di background dengan TTL; tanpa provider/kunci → kembalikan `Empty` (bukan klaim); region berubah → hasil berubah (query ulang per region). **Tidak pernah** menyiratkan stream tersedia kecuali data provider menyatakan offer `Stream`/`Free` untuk region itu **dan** masih segar. | Agent 08 (cache + TTL); Agent 09 (TMDB `watch/providers`) |
| `AvailabilitySectionState` | State section ketersediaan di layar detail — lihat §5.5. | §5 |

**Pembedaan yang mengikat (teks UI, bukan sekadar komentar kode):**

- "Metadata ada" ≠ "tersedia secara legal". Section memakai dua baris yang berbeda:
  (a) "Katalog: judul ini tercatat di [provider]" (metadata presence);
  (b) "Tersedia di [region]: [layanan] ([jenis offer]) — data [tanggal]" (availability).
- Bila hanya (a) yang ada, section menampilkan (a) saja + kalimat "Belum ada info
  layanan streaming terverifikasi untuk wilayah ini" — **bukan** tombol play, bukan
  klaim "Tonton di …".
- TMDB **bukan** sumber kebenaran lisensi streaming (04 §7.1 butir 4; 02 F30).
  Teks disclaimer (diusulkan, final milik Agent 11): "Info ketersediaan dari TMDB
  per [region], diambil [tanggal]. Ketersediaan dapat berubah; BacaBareng tidak
  menjamin stream tersedia."

**Domain invariants:** ketersediaan = data provider + region + tanggal ambil; jangan
simpan sebagai fakta permanen; tampilkan region yang dipakai; jangan tautkan
streaming tanpa verifikasi; jangan rekomendasikan bypass region / VPN (02 F30 non-goal).

**UI states:** loading / empty (tanpa data wilayah) / error / populated + penanda
kesegaran + region (§5.5).

**Persistence changes:** cache ketersediaan per (media, region) + TTL (Agent 08).
Cache TMDB tunduk pada batas 6 bulan (04 §7).

**Provider/API dependency:** TMDB `/tv/{id}/watch/providers` (dan `/movie/{id}/
watch/providers` untuk film) — needs credentials (kunci owner); JustWatch hanya bila
legalitas/ToS-nya terverifikasi Agent 09/11 (02 F30) — **bukan** dependensi default.
**Wajib lolos review Agent 09/11 sebelum tampil** (risiko legal TINGGI — 02 F30).

**Security/privacy:** region dari preferensi pengguna (bukan lokasi GPS); jangan kirim
lokasi tepat; atribusi TMDB wajib (logo + notice resmi §3 — 04 §7.1 butir 2; teks
notice resmi: "This [website, program, service, application, product] uses TMDB and
the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB").

**Performance constraints:** cache + TTL; jangan fetch per buka detail.

**Acceptance criteria (Stage 8):** (1) detail menampilkan layanan + region + tanggal
data; (2) teks membedakan "metadata" vs "tersedia"; (3) tanpa data → tidak ada klaim;
(4) ganti region → hasil berubah; (5) lolos review Agent 09/11 (gate).

**Risiko & rollback:** risiko TINGGI (legal): menyiratkan ketersediaan yang salah /
merek dagang → rollback: sembunyikan section ketersediaan (feature-flag).

---

## 4. Penyelesaian navigasi 5/5 — keputusan final yang direkomendasikan

### 4.1 Keputusan: A+C yang dipertajam ("5 tab tetap; segmen di dalam; tujuan tingkat kedua")

Keputusan ini **mengadopsi rekomendasi awal Agent 10 (06 §2.9) dan mempertajamnya
menjadi keputusan final yang direkomendasikan Agent 07** — dengan penempatan
Aktivitas dan Kalender yang diputuskan eksplisit (bukan "diputuskan nanti"), karena
kontrak F28/F13/F21 di dokumen ini bergantung pada penempatan itu. Ratifikasi akhir
tetap milik Agent 00 + Agent 10 + owner (§8, D-07-1/D-07-2).

| Tab bawah (5 — TIDAK BERUBAH) | Isi setelah keputusan | Perubahan |
|---|---|---|
| 1. Pustaka (`Library`) | `LibraryTab` + **segmen media-type** (Semua/Manga/Anime/Drama) di atas tab kategori + rak per media (bila ada data) + hero "Lanjut Baca" **dan** "Lanjut Tonton" (hero kedua hanya bila ada progres tontonan — aturan kosong jujur) | Segmen baru (§4.2); hero tonton baru (Stage 8); kategori + mode tampil + multi-select tidak berubah |
| 2. Update (`Updates`) | Tetap (update chapter; episode baru anime/drama **tidak** dicampur ke sini di v1 — update episode adalah peristiwa linimasa F28 / notifikasi F16, bukan "chapter baru") | **Tidak berubah** di Stage 8 |
| 3. Riwayat (`History`) | `HistoryTab` + **tab atas kedua: Aktivitas** (Riwayat baca | Aktivitas unified) — F28 tinggal di sini (§4.4) | Tab atas baru di dalam tab (bukan tab bawah baru) |
| 4. Jelajahi (`Browse`) | `BrowseTab` + **segmen media-type** di katalog/pencarian + jalan ke Kalender dari header (§4.3) | Segmen baru; 3 tab atas (Sumber/Ekstensi/Migrasi) tidak berubah |
| 5. Lainnya (`More`) | Tetap + **jalan ke Kalender + Aktivitas** sebagai baris tujuan (jalan kedua, untuk discoverability) + Statistik tetap | 2 baris tujuan baru; struktur 5 grup pengaturan tidak berubah |

**Tidak ada tab ke-6. Tidak ada tab Profile** (tanpa akun — DECISIONS.md #18).
**Tidak ada tab Anime/Drama/Kalender/Aktivitas di bilah bawah.**

### 4.2 Rute / segmen baru (dan yang bukan rute)

| Elemen | Jenis | Keterangan |
|---|---|---|
| Segmen media-type di `LibraryTab` | **State UI, bukan rute** | `MediaTypeFilter` (`All`/`Manga`/`Anime`/`Drama`, default `All` — titik keputusan D-07-3) di atas `LibraryTabs` (kategori). Dua dimensi tab (media-type × kategori) dihindari kebingungan dengan: media-type sebagai **segmented control** (bukan tab bar kedua) + kategori tetap `PrimaryScrollableTabRow` yang sudah ada. Bila pengujian pengguna (Stage 6) menunjukkan dua baris tab membingungkan, fallback: media-type sebagai chip filter horizontal di `LibraryToolbar` (bukan baris tab). |
| Segmen media-type di `BrowseTab` / `GlobalSearchScreen` | **State UI + parameter rute** | Filter chip media-type di hasil cari; `GlobalSearchRoute` diperluas dengan parameter opsional `mediaType` (§3.2). Katalog per media (F11/F19) memakai segmen yang sama di `BrowseSourceScreen` (bila sumbernya campuran) atau layar katalog domain (Agent 03/05). |
| `UnifiedCalendarRoute` (nama diusulkan) | **Rute baru (tujuan tingkat kedua)** | Satu layar kalender unified: tampilan bulan/minggu/musim; menggabungkan `UpcomingScreen` (manga — **dipakai ulang, bukan ditulis ulang**) + F13 (musim anime) + F21 (rilis drama). Filter media-type di dalam layar. Masuk dari: More (baris "Kalender") **dan** aksi kalender di header Discover. Bukan tab. Butuh kontrak tanggal tayang Agent 03/05/06/08 — layar tidak digambar sebelum kontrak itu ada (06 §4.1 urutan 4). |
| Aktivitas (F28) | **Tab atas di dalam `HistoryTab`, bukan rute baru** | `HistoryTab` menjadi `TabbedScreen` 2 tab atas: "Riwayat" (baca — `HistoryScreen` yang ada) \| "Aktivitas" (`ActivityTimelineScreen` baru). Jalan kedua dari More (baris "Aktivitas"). Alasan: Aktivitas adalah perluasan Riwayat (sumber datanya `history` + progres), bukan area baru yang setara Pustaka. |
| `AnimeRoute` / `DramaRoute` (detail + katalog) | **Rute baru — milik Agent 03/05/01** | Dokumen ini hanya menyatakan kebutuhan rutenya (deep-link dari `UnifiedMediaItem.deepLink`); nama parameter + isi rute diputuskan Agent 01/03/05 di `03-ecosystem-architecture.md`. Jangan buat rute ini di Stage 8 sebelum kontrak domain Stage 2 ada. |
| `ActivityRoute` mandiri | **Tidak dibuat** | Aktivitas bukan rute mandiri — ia tab atas History (§4.4). Bila Stage 6 membuktikan tab atas History membingungkan, fallback: tujuan tingkat kedua dari More saja (opsi D parsial — lihat §4.3). |
| Onboarding | **Tidak berubah** (hanya teks) | 7 langkah tetap; ubah teks `WelcomeStep` bila belum menyebut ketiganya + `SourcesStep` tetap (06 §4.3). **Jangan tambah langkah ke-8** tanpa keputusan Stage 6. |

### 4.3 Alternatif + trade-off (yang dipertimbangkan dan diputuskan)

| Opsi (06 §2.9) | Isi | Keputusan Agent 07 | Alasan |
|---|---|---|---|
| **A — Hub media-type di dalam tab yang ada** | 5 tab tetap; segmen di Library + Discover; Kalender/Aktivitas tujuan tingkat kedua | **DITERIMA sebagai dasar** | 0 tab baru; pola `TabbedScreen` + `PrimaryScrollableTabRow` sudah ada; reader tidak terganggu; biaya navigasi terkecil. |
| **C — Hub Discover sebagai pintu masuk anime/drama** | `BrowseTab` menjadi hub Discover: segmen Manga/Anime/Drama + rak katalog per media | **DITERIMA, digabung dengan A** | Discover memang tempat katalog; selaras F26/F30. Risiko 2 dimensi tab di BrowseTab (3 tab atas + segmen media) dimitigasi dengan segmen sebagai chip/segmented control, bukan tab bar kedua. |
| **B — Tab per media-type** (Manga/Anime/Drama/Jelajahi/Lainnya) | Update + Riwayat digabung/dibuang demi tab Anime/Drama | **DITOLAK** | Melanggar batas 5 bila Update/Riwayat dipertahankan; memindahkan Update/Riwayat = merombak alur yang sudah dikenal pengguna + memutus badge update (nilai harian). Ditolak kecuali owner memerintahkan eksplisit. |
| **D — More sebagai hub sekunder** (semua fitur baru hanya di More) | Kalender, Aktivitas, Statistik, Watchlist hanya di More | **DITOLAK sebagai satu-satunya jalan; DITERIMA sebagai jalan kedua** | Discoverability rendah untuk fitur utama ekspansi (kalender tayang adalah fitur harian; aktivitas adalah perluasan Riwayat). More dipakai sebagai jalan kedua (redundan yang disengaja), bukan satu-satunya. |
| Varian yang dipertimbangkan tambahan: **tab bawah 5 diganti isinya** (mis. History → Aktivitas, Browse → Discover) | Ganti label/fungsi tab yang ada | **DITOLAK** | Mengganti fungsi tab yang dikenal = memutus memori otot pengguna + badge + deep link yang ada; biaya migrasi > manfaat. Label tab tidak berubah. |

### 4.4 Apa yang TIDAK diubah (reader workflow dipertahankan)

- **Reader dilindungi penuh (06 §1.10):** `ReaderActivity` + `ReaderViewModel` + seluruh
  `ReadingMode` (Default/LTR/RTL/Vertical/Webtoon/ContinuousVertical) +
  `ReaderSettingsDialog` + kontrol cepat bilah bawah + `ChapterTransition` +
  pemuatan halaman + `ReaderError` + overlay + `ViewerNavigation` + `ChapterNavigator` +
  `AutoScrollControls`. Tidak ada tombol play/komentar di reader; episode anime/drama
  tidak memutar video — jangan tampilkan tombol play palsu.
- **Alur pustaka → detail → baca** tidak berubah (kategori, mode tampil, multi-select,
  migrasi sumber, unduhan).
- **Alur unduh, migrasi, backup/restore** tidak berubah.
- **Onboarding 7 langkah** (hanya teks yang boleh disesuaikan).
- **Tab bawah: label, ikon, badge, perilaku reselect** tidak berubah.
- **Pengaturan 5 grup + 9 sub-layar** tidak berubah strukturnya (hanya tambah jalan ke
  Kalender/Aktivitas dari More — bukan grup baru).
- **Widget grid update lama** tetap jalan (konfigurasi default F29 = perilaku lama).

---

## 5. Taksonomi state bersama + state model per layar

### 5.1 Taksonomi bersama (mengikat semua layar baru)

Tidak ada layar baru yang memakai `State` ad hoc tanpa taksonomi ini. Taksonomi ini
menutup celah 06 §1.5 (tidak ada `State.Error` di Detail; tidak ada state offline /
partial di layar mana pun).

```text
ContentState<T> (sealed — nama diusulkan; penempatan diratifikasi Agent 01):
  Loading                          — muat pertama; tampilkan LoadingScreen
  Populated(data: T)               — data lengkap tampil
  Empty(reason: EmptyReason)       — data kosong JUJUR; EmptyReason: NoData | NoResults(query)
                                     | FilterActive | NotConfigured (mis. widget belum dipilih)
                                     | NoProvider (butuh kunci/izin provider)
  Error(kind: ErrorKind, retry: () -> Unit)
                                   — ErrorKind: Network | Provider | Unknown | DataCorrupt?
                                     Pesan berteks (bukan kode HTTP mentah) via ExceptionFormatter
  Offline(cachedData: T?)          — tanpa jaringan: tampilkan cache bila ada + penanda
                                     "offline — data bisa basi"; tanpa cache → Empty(NoData) + penanda offline
  Partial(data: T, failed: List<FailedPart>)
                                   — sebagian gagal; data tampil + penanda bagian gagal
                                     (snackbar + label per bagian, preseden BrowseSourceScreen)
  PermissionDenied(permission, rationale, openSettings: () -> Unit)
                                   — hanya bila relevan (F16 notifikasi; izin penyimpanan widget?)
                                     Tampilkan rationale + tombol ke pengaturan; jangan loop minta izin
```

Aturan pemakaian:

1. **Satu `Loading` per layar** (bukan per kartu) untuk muat pertama; muat tambahan
   (pagination, refresh) memakai indikator inline (`PullRefresh` / footer loading).
2. **Error selalu punya aksi** (Retry; atau "Buka di WebView" bila relevan, preseden
   `ReaderError`; atau "Ubah filter" bila filter penyebab kosong).
3. **Offline ≠ Error.** Offline memakai `exception_offline` + penanda basi, bukan pesan
   error generik. Cache ditampilkan dengan label kesegaran ("Data 3 hari lalu").
4. **Partial wajib menyebut apa yang gagal** (nama sumber/provider), bukan "sebagian
   data gagal".
5. **PermissionDenied tidak pernah tampil sebagai Error.** Izin ditolak = keadaan
   yang dijelaskan, bukan kegagalan.
6. **Empty tidak pernah diisi angka contoh** (DECISIONS.md #18). Rak/section kosong
   disembunyikan; layar kosong menampilkan `EmptyScreen` + aksi yang jujur
   ("Cari judul", "Jelajahi katalog", "Ubah filter").

### 5.2 State model per layar

#### F25 — Pustaka unified (`UnifiedLibraryState`)

| State | Kondisi | Tampilan |
|---|---|---|
| `Loading` | Muat pertama pustaka | `LoadingScreen` |
| `Populated(items, mediaTypeFilter, category)` | Ada item untuk filter aktif | Grid/list yang ada (4 mode tampil dipertahankan) + segmen media-type + lencana tipe per kartu |
| `Empty(NoData)` | Pustaka kosong total | `LibraryPagerEmptyScreen` (pesan yang ada) |
| `Empty(NoResults)` | Filter media-type/kategori tanpa hasil | Pesan filter aktif (pola yang ada) + aksi "Hapus filter" |
| `Empty(NoProvider)` | Segmen Anime/Drama dipilih tapi F11/F19 belum ada datanya | Pesan jujur: "Belum ada anime di pustaka — katalog anime belum tersedia" + aksi "Jelajahi" (bukan error) |
| `Error` | Gagal baca DB lokal (jarang; DB rusak) | Pesan + Retry (bukan crash) |
| `Offline` | — (pustaka lokal: offline tidak relevan; state ini tidak dipakai F25) | — |
| `Partial` | Satu domain gagal dimuat (mis. query anime error) tapi manga tampil | Item tampil + snackbar/label "Anime gagal dimuat" + Retry per segmen |

#### F26 — Pencarian universal (`UniversalSearchState`)

| State | Kondisi | Tampilan |
|---|---|---|
| `Loading` (per sumber) | `SearchItemResult.Loading` per sumber | Skeleton/item loading per sumber (pola yang ada); indikator "mencari…" saat debounce berjalan |
| `Populated(resultsBySource)` | ≥1 sumber `Success` berisi | Hasil dikelompokkan per sumber/media-type + label sumber + lencana tipe; `progress/total` ("3 dari 5 sumber selesai") |
| `Empty(NoResults)` | Semua sumber `Success` kosong | `EmptyScreen` + "Tidak ada hasil untuk '[query]'" + aksi "Ubah filter" |
| `Error` (per sumber) | `SearchItemResult.Error` per sumber | Pesan per sumber via `ExceptionFormatter` (bukan kode mentah) + Retry per sumber |
| `Offline` | `!isOnline()` | Hasil lokal saja (pustaka + cache) + penanda "Offline — hanya hasil lokal" |
| `Partial` | ≥1 sumber error + ≥1 sumber sukses | Hasil tampil + label error per sumber gagal (pola yang sudah ada di `SearchViewModel`) |

#### F28 — Aktivitas (`ActivityTimelineState`)

| State | Kondisi | Tampilan |
|---|---|---|
| `Loading` | Muat pertama linimasa | `LoadingScreen` |
| `Populated(events, groupedByDay)` | Ada peristiwa | Linimasa dikelompokkan per tanggal (preseden `HistoryScreen`/`UpdatesScreen`) + filter media-type/jenis |
| `Empty(NoData)` | Belum ada aktivitas apa pun | `EmptyScreen` jujur ("Belum ada aktivitas — mulai membaca atau menonton") + aksi "Jelajahi" |
| `Empty(NoResults)` | Filter tanpa hasil | Pesan filter + "Hapus filter" |
| `Error` | Gagal baca `history`/progres | Pesan + Retry |
| `Offline` | — (lokal: tidak relevan) | — |
| `Partial` | Satu sumber event gagal (mis. progres episode) | Peristiwa tampil + label bagian gagal |
| `PermissionDenied` | — (tidak relevan F28) | — |

#### F29 — Widget (`DashboardWidgetState`, per instance)

| State | Kondisi | Tampilan widget |
|---|---|---|
| `Loading` | Muat pertama setelah tambah widget | Placeholder Glance (bukan kosong) |
| `Populated(items)` | Ada item untuk section | Daftar/cover sesuai section (maks. `maxItems`) |
| `Empty(NoData)` | Section tanpa data | Teks jujur ("Belum ada yang sedang dibaca") + ketuk → buka app (bukan contoh) |
| `Empty(NotConfigured)` | Widget baru belum dikonfigurasi | "Pilih section widget" + ketuk → buka konfigurasi |
| `Locked` | Perangkat/konten terkunci (pola `LockedWidget`) | Tampilan terkunci yang sudah ada |
| `Error` | Gagal baca DB lokal | Teks singkat + ketuk → buka app (widget tidak menampilkan stack trace) |
| `Offline` | — (widget lokal: tidak relevan) | — |

#### F27/F30 — Section di layar detail (`RecommendationSectionState`, `AvailabilitySectionState`)

| State | Kondisi (keduanya) | Tampilan |
|---|---|---|
| `Loading` | Mengambil relasi/ketersediaan | Skeleton section (bukan layar penuh) |
| `Populated` | Ada rekomendasi / ada offer | Daftar + provenance/kepercayaan (F27) / layanan + region + tanggal (F30) |
| `Empty` | Tanpa relasi / tanpa data wilayah | **Section disembunyikan** (F27) atau baris jujur "Belum ada info … terverifikasi" (F30) — bukan error |
| `Error` | Provider gagal | Section menampilkan pesan singkat + Retry (F27) / sembunyikan + label (F30 — jangan tampilkan klaim) |
| `Offline` | Tanpa jaringan | Cache + label kesegaran (bila ada); tanpa cache → `Empty` |
| `Partial` | Sebagian provider gagal | Item tampil + label provider gagal |

**Catatan F30:** `Error` pada ketersediaan **tidak boleh** menampilkan klaim ketersediaan
apa pun — gagal = tidak ada klaim, bukan klaim negatif palsu.

### 5.3 Exhaustive `when` (checklist android_phase_ci_verification)

Setiap `when` atas `ContentState`, `MediaType`, `ActivityEventKind`,
`DashboardSectionId`, `OfferType`, `SearchItemResult` yang disentuh Stage 8 wajib
swept: tambah cabang baru atau fallback eksplisit. Ini checklist pre-push, bukan
saran — kegagalan run 13 (00-baseline §3.3) berakar pada `when`/import yang tidak
tersapu.

---

## 6. Aksesibilitas + lokalisasi (mengikat layar baru)

Diwarisi dari 06 §3.3/§3.4 + skill `design` (`accessibility.md`) — diringkas ke
butir yang mengikat kontrak ini; detail pengukuran milik Agent 10/12.

**Aksesibilitas:**

1. Kontras teks ≥4,5:1, non-teks ≥3:1 — **diukur** per layar baru (bukan diasumsikan
   dari token; 06 Lampiran B: rasio kontras belum pernah diukur).
2. `contentDescription` bermakna aksi ("Tambah ke favorit", "Filter Anime") di semua
   elemen interaktif; `null` hanya dekoratif murni (06: 77 pemakaian `null` belum
   terverifikasi satu per satu — jangan tambah yang belum terverifikasi).
3. `mergeDescendants = true` untuk kartu/baris daftar (satu unit fokus TalkBack);
   `customActions` untuk aksi geser/tekan-lama (multi-select, hapus, tandai baca/tonton).
4. Touch target ≥48×48dp; tidak ada elemen interaktif di zona gesture sistem; semua
   aksi gesture punya alternatif non-gesture; swipe-to-dismiss bisa di-undo.
5. Uji font skala 200% tanpa teks terpotong/tumpang tindih; traversal fokus mengikuti
   urutan baca; dialog hanya untuk keputusan kritis; snackbar untuk umpan balik
   non-kritis.
6. RTL: padding start/end lewat `LocalLayoutDirection`; ikon berarah memakai varian
   `AutoMirrored`. Warna bukan satu-satunya penanda informasi (pasangkan ikon/teks —
   skill `design` Core Rule 7 / 06 §3.3 butir 1).
7. Status (baca/tonton, musim, episode) berteks, bukan hanya warna/ikon.

**Lokalisasi:**

1. String baru: **base Indonesia dulu, Inggris sebagai terjemahan — keduanya mendarat
   di commit yang sama** (base 1.015 string, en 971 — 44 string base belum ada di en;
   jangan tambah selisih baru).
2. Jangan hardcode teks pengguna di composable; jangan hardcode format tanggal/angka —
   pakai format lokal + zona waktu yang benar (simpan UTC, tampil zona perangkat).
3. Status/tontonan/musim/episode + nama media-type memakai string yang **sama** di
   semua layar ("Manga"/"Anime"/"Drama" konsisten).
4. 68 locale upstream **tidak** diterjemahkan dalam ekspansi ini (DECISIONS.md B.6);
   string baru cukup base + en. Jangan tambah `<plurals>` XML tanpa cek pola moko
   yang ada (06 §1.7: 0 `<plurals>` di base — plural lewat API moko).
5. Tanggal tayang: tampilkan zona waktu + kesegaran data ("jadwal bisa berubah");
   tanggal tidak diketahui = "tanggal belum diketahui".

---

## 7. Dependensi eksplisit ke kontrak Agent 01 / 08 (dan agen lain)

**Aturan:** dokumen ini **tidak merancang ulang** skema, adapter, atau desain visual
milik agen lain. Setiap baris di bawah adalah permintaan kontrak dengan pemilik yang
jelas; bila pemiliknya mengubah kontrak, dokumen ini mengikuti (koordinator Agent 00
menengahi konflik).

### 7.1 Ke Agent 01 — arsitektur & inventaris (`03-ecosystem-architecture.md`)

| # | Yang dibutuhkan dari Agent 01 | Dipakai oleh | Status |
|---|---|---|---|
| D-01-1 | Ratifikasi penempatan modul kode unified: use-case agregasi di `domain` vs `app` (pola repo: interactor di `domain`, ViewModel di `app`) + penempatan `MediaType`/`MediaRef`/`UnifiedMediaItem` (`domain` vs `presentation-core`) | F25/F26/F28 | Terbuka — diputuskan Stage 2 |
| D-01-2 | Nama + parameter rute `AnimeRoute`/`DramaRoute` (detail + katalog) + rute kalender unified (`UnifiedCalendarRoute` — nama diusulkan §4.2) di `AppRoutes.kt` + `AppNavGraph.kt` | F25/F26 (deep-link), §4 | Terbuka |
| D-01-3 | Rekonsiliasi D-02: 45 `entry<>` vs ±33 deklarasi `NavKey` di `AppRoutes.kt` (entry `Settings*Screen` di luar `AppRoutes.kt`?) | §1.1 | Terbuka (Stage 0) |
| D-01-4 | Arah dependensi: `app` → `domain` (agregasi) dipertahankan; larangan `domain` mengimpor `app`/`data` | Semua | Prinsip repo (01 §1.3) — diterima |
| D-01-5 | Keputusan: perluasan `GlobalSearchRoute` (parameter opsional) vs rute baru | F26 | Terbuka — rekomendasi §3.2: perluas |

### 7.2 Ke Agent 08 — persistensi, migrasi, sync (`05-data-model-and-migrations.md` + Stage 3)

| # | Yang dibutuhkan dari Agent 08 | Dipakai oleh | Status |
|---|---|---|---|
| D-08-1 | **Keputusan `media_id` kanonik** (05 §5 butir 1): ada `media_id` internal stabil lintas sumber/provider, atau identitas tetap per-sumber-per-provider + tabel mapping? Menentukan isi `MediaRef.canonicalId`. | F25/F26/F27/F28 | **Terbuka — blocker konseptual F27; bukan blocker F25/F26 v1** (v1 memakai `(mediaType, localId)`) |
| D-08-2 | **Tabel mapping external-ID** (provider, external_id, media ref, confidence, provenance, waktu verifikasi — 05 §5 butir 2) | F26 (dedup), F27 (relasi), F09 | Terbuka |
| D-08-3 | **Merge rules** (kapan dua baris = karya sama; siapa menang bila field bertentangan; reversibel/undo — 05 §5 butir 3). Preseden 17.sqm adalah preseden *migrasi*, bukan aturan merge produk — jangan disalin mentah. | F26, F27 | Terbuka |
| D-08-4 | Normalisasi judul untuk dedup (05 §5 butir 4) | F26 | Terbuka |
| D-08-5 | Tabel `anime_series`/`anime_season`/`anime_episode` + `drama_show`/`drama_season`/`drama_episode` + progres episode (`.sqm` + test migrasi + nomor Proto backup) — sebagai **sumber event** F28 dan **sumber item** F25 | F25/F28 | Terbuka (Stage 3; gate: test migrasi dulu — 00 §4 aturan 3) |
| D-08-6 | Keputusan **tabel `activity_event` vs query turunan** (02 F28: query dulu, tabel bila perlu dedup) + indeks waktu di tabel progres episode | F28 | Terbuka |
| D-08-7 | Klasifikasi ulang favorit lama Anoboy→anime, Jucelebrity→drama (kolom `media_type` vs tabel tautan) + migrasi data + verifikasi jumlah baris | F25 | Terbuka |
| D-08-8 | Tabel cache ketersediaan per (media, region) + TTL (batas TMDB 6 bulan) + cache rekomendasi (opsional) | F30, F27 | Terbuka |
| D-08-9 | Penyimpanan konfigurasi widget per widget-ID (SharedPreferences — pola repo — vs DataStore; keputusan eksplisit) | F29 | Terbuka |
| D-08-10 | Status kanonik lintas media: satu enum bersama vs tiga enum terpisah (05 §5 butir 6 — rekomendasi awal Agent 08: terpisah) — menentukan `statusLabel` di `UnifiedMediaItem` | F25/F28 | Terbuka — rekomendasi dokumen ini: **terpisah** (semantik "completed" manga ≠ anime ≠ drama) |
| D-08-11 | Penomoran episode (nomor non-integer, spesial, season — 05 §5 butir 5) | F28 (label peristiwa), F25 (progressLabel) | Terbuka |

**Yang TIDAK diminta dari Agent 08:** tabel `unified_media` / model persistensi bersama
(dilarang TASK_2 §4); perubahan pada tabel `manga`/`chapter`/`history` yang sudah ada
kecuali klasifikasi D-08-7 (bila diputuskan); `fallbackToDestructiveMigration`
(dilarang — tidak ada di codebase).

### 7.3 Ke Agent 03 / 04 — anime (katalog + tracking)

| # | Yang dibutuhkan | Dipakai oleh |
|---|---|---|
| D-03-1 | Kontrak `AnimeSeries/Season/Episode` + query daftar + progres episode + status tontonan (F11/F14/F15) — sebagai sumber item F25 dan sumber event F28 | F25, F28, F29 |
| D-03-2 | Field tanggal tayang per episode (`airing_at`, boleh NULL = tidak diketahui) + musim/tahun (F13) — sebagai sumber kalender unified | §4.2 (kalender) |
| D-03-3 | Kontrak relasi F18 (tipe relasi + confidence + provenance) — sebagai sumber alasan F27 | F27 |
| D-03-4 | Pola baris episode (varian `MangaChapterListItem` untuk episode — jangan pakai mentah) | F25 (kartu), F28 |

### 7.4 Ke Agent 05 / 06 — drama (katalog + tracking)

| # | Yang dibutuhkan | Dipakai oleh |
|---|---|---|
| D-05-1 | Kontrak `DramaShow/Season/Episode` + negara/tipe terstruktur + progres per musim (F19/F20/F24) | F25, F28, F29 |
| D-05-2 | Field tanggal tayang per episode + kesegaran jadwal (F21) | §4.2 (kalender) |
| D-05-3 | Aturan selesai tingkat acara (jangan tandai selesai bila jumlah episode tidak diketahui) | F25 (progressFraction null), F28 (`Completed` event) |

### 7.5 Ke Agent 09 / 11 — provider, legal, keamanan

| # | Yang dibutuhkan | Dipakai oleh |
|---|---|---|
| D-09-1 | Matriks provider final Stage 1 + klasifikasi AniList (restricted — izin tertulis owner atau coret) | F27 (larang AniList baru), F30 |
| D-09-2 | Kunci TMDB milik BacaBareng (owner) + atribusi logo/notice + batas cache 6 bulan + larangan ML/AI §1.C (ditegakkan di adapter) | F27, F30 |
| D-09-3 | Review legal F30 sebelum tampil (gate — 02 F30 risiko TINGGI); verifikasi JustWatch bila dipakai | F30 |
| D-11-1 | Aturan Secret Stage 4 (§7.3 security-privacy-review: S1–S10) berlaku untuk **semua adapter baru** F26/F27/F30 — tanpa pengecualian baru | Semua adapter baru |
| D-11-2 | Kebijakan gambar provider (hotlink + cache klien saja, jangan re-host/redistribusi — 04 §16 "tidak terverifikasi") | F25/F26/F29 (cover) |
| D-11-3 | **SEC-01 DEFERRED — jangan sentuh.** `CLIENT_SECRET` hardcoded di `BangumiApi.kt:182`, `HikkaApi.kt:211`, `KitsuApi.kt:264`, `ShikimoriApi.kt:222` tetap seperti sekarang atas perintah owner 21:26 WIB ("biarin saja hardcode itu"). Severity tetap Critical, risiko tetap tercatat (security §7.1). Deferral **hanya** mencakup 4 secret yang sudah ada — **bukan** izin pola baru (§7.1.2 butir 3). Adapter baru yang menambah secret hardcoded = pelanggaran guardrail TASK_2 butir 8 + blocker Stage 9 tersendiri. | — (dicatat, bukan dikerjakan) |

### 7.6 Ke Agent 10 — UI/UX (`06-ui-ux-plan.md` → rencana final Stage 6)

| # | Yang dibutuhkan | Dipakai oleh |
|---|---|---|
| D-10-1 | Ratifikasi keputusan navigasi §4 (A+C dipertajam) + desain final segmen media-type (segmented control vs chip) + penempatan Aktivitas (tab atas History) | §4 |
| D-10-2 | Layar Stitch S6 (Pustaka unified), S7 (Aktivitas), S8 (Pencarian universal), S5 (Kalender) — di proyek Stitch yang sama, token yang sama (06 §4.2) | Stage 6/8 |
| D-10-3 | Desain layar konfigurasi widget + section widget (F29) | F29 |
| D-10-4 | Keputusan font (Plus Jakarta Sans + Inter — sumber + dampak APK; 00 §8 #6) — layar baru memakai tipografi sistem sampai font mendarat | Semua layar baru |
| D-10-5 | Pengukuran kontras per layar baru + audit TalkBack + uji font 200% (06 §4.4 butir 2–3, 5) | §6 |

### 7.7 Ke Agent 02 / 12 / 00

| # | Yang dibutuhkan | Dipakai oleh |
|---|---|---|
| D-02-1 (Agent 02) | Filter/sort pustaka F08 + koleksi F03 sebagai fondasi `GetUnifiedLibraryItems` (filter komposabel dipakai ulang, bukan ditulis ulang); definisi milestone F02 untuk `ActivityEventKind.Milestone` | F25, F28 |
| D-12-1 (Agent 12) | Matriks test F25–F30 (§9) + keputusan lapisan test UI (instrumented vs Robolectric vs Compose-test JVM — 00-baseline D-04, terbuka) + hitung ulang test per modul di Stage 10 (D-01: 94 vs 210) | §9 |
| D-00-1 (Agent 00) | Keputusan owner §8 + resolusi konflik bila kontrak ini bertentangan dengan dokumen agen lain | Semua |

---

## 8. Asumsi eksplisit + titik keputusan owner

### 8.1 Asumsi eksplisit (bila salah, kontrak direvisi — bukan diimplementasi buta)

| # | Asumsi | Dasar | Bila salah |
|---|---|---|---|
| A-1 | F25/F26 v1 bisa jalan di atas data manga yang ada (segmen Anime/Drama tampil empty jujur sampai F11/F19 mendarat) | Wave A (00 §6): F25/F26 di atas data yang sudah ada | Bila owner menuntut anime/drama tampil di v1, Stage 6/7 harus mendahului Stage 8 |
| A-2 | `SearchViewModel` (cancel, paralelisme 5, state per sumber) dipertahankan sebagai fondasi F26 — bukan ditulis ulang | Verifikasi §1.2 (baca penuh file) | Bila Agent 01 memutuskan rewrite, kontrak §3.2 direvisi |
| A-3 | Timeline dihitung turunan dari `history` + progres episode (tanpa tabel `activity_event`) sampai Agent 08 memutuskan lain | 02 F28 (disarankan query dulu) | Bila Agent 08 memutuskan tabel, tambah `.sqm` + test migrasi (Stage 3) |
| A-4 | F07 sync **tetap ditahan** (tanpa backend — keputusan owner, 00 §8 #5); dedup sync di F28 bersifat defensif (kontrak siap, belum teruji terhadap backend) | 00 §3.7 | Bila owner memutuskan backend, kontrak `ActivityIdempotencyKey` diuji terhadap backend nyata (Stage 9) |
| A-5 | Monetisasi-netral: tidak ada paywall/IAP/iklan di fitur unified; status ini menentukan batas lisensi provider (TMDB non-komersial, MangaBaka CC BY-NC-SA — 04 §14 R4) | 00 §8 #4 (terbuka) | Bila owner memonetisasi, Agent 09/11 meninjau ulang semua provider **sebelum** F27/F30 tampil |
| A-6 | Region ketersediaan default = preferensi pengguna / locale app (bukan GPS, bukan IP) | 02 F30 (region dari preferensi) | Bila owner meminta deteksi otomatis, butuh persetujuan privasi Agent 11 dulu |
| A-7 | Satu section per instance widget (keterbatasan Glance/konfigurasi Android) | 02 F29 + pola konfigurasi widget Android | Bila Agent 10 membuktikan multi-section layak, kontrak §3.4 direvisi |
| A-8 | Debounce awal 300 ms (dapat diubah dari pengujian) | Usulan Agent 07 (bukan angka dari docs) | Diubah berdasar uji ketik Stage 8 — bukan konstanta sakral |
| A-9 | Status tontonan/baca tiga enum terpisah (manga/anime/drama) — bukan satu enum bersama | 05 §5 butir 6 (rekomendasi awal Agent 08) | Bila Agent 08 memutuskan satu enum, `statusLabel` disesuaikan |

### 8.2 Titik keputusan owner (butuh jawaban — jangan diasumsikan)

| # | Keputusan | Opsi | Rekomendasi Agent 07 | Memblokir |
|---|---|---|---|---|
| **D-07-1** | Kalender sebagai tujuan tingkat kedua (bukan tab) | (a) Tujuan tingkat kedua dari More + header Discover [direkomendasikan]; (b) Tab bawah ke-6 (melanggar M3); (c) Hanya di More | (a) | Desain kalender Stage 6 |
| **D-07-2** | Aktivitas sebagai tab atas di Riwayat vs tujuan More saja | (a) Tab atas di History + baris More [direkomendasikan]; (b) Hanya tujuan More | (a) | Desain F28 Stage 6 |
| **D-07-3** | Default segmen media-type di Pustaka | (a) "Semua" [direkomendasikan — menunjukkan nilai unified]; (b) "Manga" (perilaku lama sebagai default) | (a) — dengan catatan: segmen Anime/Drama menampilkan empty jujur sampai F11/F19 ada | Implementasi F25 Stage 8 |
| **D-07-4** | Nilai debounce pencarian | 200–500 ms (awal 300 ms) | 300 ms, dapat diubah dari uji | Implementasi F26 Stage 8 |
| **D-07-5** | Dedup lintas sumber v1 | (a) Hanya dari ID provider (confidence high) [direkomendasikan — sesuai larangan title-matching F18]; (b) + dedup judul ternormalisasi (butuh normalisasi Agent 08 + ambang) | (a) | Implementasi F26 Stage 8 |
| **D-07-6** | Widget: 1 section per instance vs multi-section | (a) 1 section [direkomendasikan]; (b) multi-section (bila Agent 10 membuktikan layak) | (a) | Desain F29 Stage 6 |
| **D-07-7** | Region default ketersediaan (F30) | (a) Preferensi/locale [direkomendasikan]; (b) Deteksi otomatis (butuh review privasi) | (a) | Implementasi F30 Stage 8 |
| **D-07-8** | Rekomendasi opt-out vs opt-in | (a) Tampil default + toggle opt-out [direkomendasikan]; (b) Opt-in (mati default) | (a) — dengan catatan: section tidak tampil bila tanpa data | Implementasi F27 Stage 8 |
| **D-07-9** | Privasi linimasa/widget | (a) Local-only, tanpa tampil di widget/lock screen tanpa opt-in eksplisit [direkomendasikan]; (b) Izinkan tampil dengan opt-in | (a) | Desain F28/F29 Stage 6 |
| **D-07-10** | AniList: izin tertulis vs coret | (a) Minta izin tertulis ke `contact@anilist.co` (oleh owner); (b) Coret AniList dari F11/F12/F27 | — (bukan rekomendasi Agent 07; keputusan owner + Agent 09) | Adapter anime Stage 4 |
| **D-07-11** | Kunci TMDB owner + font + monetisasi | Lihat 00-executive-plan §8 #3/#4/#6 | — (diteruskan; bukan diputuskan di sini) | F19/F23/F30, layar baru |

Keputusan owner yang sudah ada dan **tidak** dibuka ulang di sini: SEC-01 DEFERRED
(21:26 WIB); CI dilarang untuk Yumi (tidak relevan — repo ini BacaBareng); mal-lookup
DITOLAK (Stage 0); tanpa pemutar video (DECISIONS.md #19).

---

## 9. Rencana test kontrak (untuk Agent 12 — bukan eksekusi)

Tidak ada test yang dieksekusi di Stage 2 (Gradle lokal diblokir). Matriks ini adalah
**rencana** untuk `08-test-plan-and-results.md` (Stage 10), mengikuti taksonomi
00-baseline §5. TDD berlaku untuk semua test baru (test gagal dulu, lalu kode minimal).

| Fitur | Unit | Repository / kontrak adapter | UI / Compose | Lainnya |
|---|---|---|---|---|
| F25 | Agregasi 3 tipe; filter media-type; `progressFraction` null bila total tak diketahui; `UnifiedMediaItem` tidak menyimpan progres | Per-domain repository (fake in-memory lebih diutamakan daripada mock — testing-patterns) | Segmen media-type; empty per tipe; lencana tipe; regresi alur pustaka → detail → baca | Migrasi klasifikasi (Agent 08): favorit lama tidak hilang/duplikat |
| F26 | Debounce (ketik cepat 2x → hasil query terakhir saja); cancel request basi; dedup ID-provider; error satu sumber ≠ mati semua; empty | Contract test per `UniversalSearchSource` (fixture, tanpa jaringan nyata, tanpa kunci nyata) | Loading/error/empty per sumber; partial; offline → lokal saja; pagination (halaman 2 tanpa ulang halaman 1) | Rate-limit 429 (backoff); performance pencarian lintas katalog |
| F28 | Urutan peristiwa campuran; dedup kunci idempotensi; filter media/jenis; hapus riwayat → kosong | Query gabungan (fake repo); paging linimasa | Tab atas History; pengelompokan tanggal; empty jujur | Privacy: tidak ada ekspor/kirim (review kode); timezone (batas hari lokal vs UTC) |
| F29 | Konfigurasi tersimpan/dimuat per widget-ID; default = perilaku lama; empty state; batas memori bitmap | — (baca lokal saja) | Glance widget (screenshot/ukuran); konfigurasi berubah → widget berubah | Widget tanpa fetch jaringan (verifikasi kode/pemantauan); update berbatas |
| F27 | Rekomendasi dari relasi fiktif; tanpa relasi → fallback genre berlabel / kosong; confidence rendah → "kemungkinan"; opt-out mematikan section | Contract test provider (fixture) | Provenance + alasan tampil per item; section sembunyi bila kosong | **Tanpa pelatihan ML dari konten TMDB** (review kode adapter — Agent 11) |
| F30 | Region berbeda → hasil berbeda; data basi ditandai; tanpa provider → tidak ada klaim | Contract test TMDB `watch/providers` (fixture, tanpa kunci nyata) | Layanan + region + tanggal tampil; teks "metadata" vs "tersedia" berbeda | Legal review Agent 09/11 (gate tampil) |

**Yang TIDAK boleh diklaim:** test lolos tanpa eksekusi; instrumented test ada (0
`androidTest` hari ini — keputusan lapisan milik Agent 12/Stage 10, D-04).

---

## 10. Urutan Stage 8 (implementasi — bukan sekarang)

Mengikuti TASK_2 §7 Stage 8 + 06 §4.1 (urutan 5–9). Stage 8 dimulai **sesudah**
domain (Stage 6/7) — unified adalah agregasi di atas repository domain yang berbeda.

| Urutan | Slice | Bergantung pada | F |
|---|---|---|---|
| 1 | Pustaka unified v1 (segmen media-type + agregasi manga; Anime/Drama empty jujur) | Stage 2 kontrak ini; F08/F03 (Agent 02) | F25 |
| 2 | Pencarian universal v1 (debounce + cancel + dedup ID + pagination; sumber manga + pustaka lokal) | §3.2; Agent 08 (mapping ID) | F26 |
| 3 | Aktivitas unified (tab atas History; event baca dulu, event tontonan menyusul F14/F20) | Agent 08 (D-08-6); Agent 04/06 | F28 |
| 4 | Kalender unified (gabung Upcoming + F13 + F21) | Agent 03/05/06 (tanggal tayang) | F13/F21 (via §4.2) |
| 5 | Widget terkonfigurasi (section Lanjut Baca dulu; Lanjut Tonton + Musiman + Rencana menyusul domain) | Agent 10 (desain); domain terkait | F29 |
| 6 | Ketersediaan (F30) — **sesudah** review legal Agent 09/11 + kunci TMDB owner | Agent 09/11; Agent 08 (cache) | F30 |
| 7 | Rekomendasi lintas media (F27) — **terakhir** (sesudah F18 + F01/F17) | Agent 03/05/08 (F18); Agent 11 (batas TMDB) | F27 |

**Exit criteria Stage 8 (TASK_2 §7):** cross-media flows tested; no domain model
leakage; no reader regression. Setiap slice: UI/state/domain/data sesuai kebutuhan +
test + migrasi (bila ada) + lokalisasi (base + EN) + changelog + bukti runtime
(emulator/device — 06 §4.4).

---

## Lampiran A — Diagram

### A.1 Arsitektur agregasi (Clean + Hexagonal — skill architecture-patterns)

```mermaid
flowchart TD
    subgraph UI["Presentation (app / presentation-core)"]
        LIB["LibraryTab + segmen MediaType"]
        SEARCH["GlobalSearchScreen + filter media-type"]
        ACT["ActivityTimeline (tab atas History)"]
        CAL["UnifiedCalendarRoute"]
        WID["Dashboard widgets (Glance)"]
        DET["Detail Manga/Anime/Drama (rute domain)"]
    end
    subgraph UC["Use-case agregasi (domain interactor) — Agent 07"]
        ULIB["GetUnifiedLibraryItems"]
        USEARCH["UniversalSearchViewModel / SearchMedia"]
        UACT["GetActivityTimeline"]
        UREC["GetCrossMediaRecommendations"]
        UAVAIL["GetAvailability"]
    end
    subgraph DOM["Domain (terpisah — milik agen domain)"]
        M["MangaRepository\n+ ChapterRepository\n+ HistoryRepository"]
        A["AnimeRepository\n(Series/Season/Episode)\n— Agent 03/04/08"]
        D["DramaRepository\n(Show/Season/Episode)\n— Agent 05/06/08"]
        MAP["ExternalIdMapping\n— Agent 08"]
    end
    subgraph PROV["Provider adapters (Stage 4)"]
        P["TVmaze / TMDB / Kitsu /\nShikimori / Bangumi / MAL\n— Agent 03-06/09"]
    end
    LIB --> ULIB --> M
    ULIB --> A
    ULIB --> D
    SEARCH --> USEARCH --> M
    USEARCH --> A
    USEARCH --> D
    USEARCH --> MAP
    ACT --> UACT --> M
    UACT --> A
    UACT --> D
    CAL --> A
    CAL --> D
    WID --> ULIB
    DET --> UREC --> MAP
    UREC --> P
    DET --> UAVAIL --> P
    UREC -.->|"display-only,\ntanpa pelatihan ML"| P
```

Aturan arah: UI → use-case → repository domain → data. Domain tidak mengimpor UI/data.
`UnifiedMediaItem`/`MediaRef` hanya hidup di UI + use-case — tidak pernah mencapai
tabel.

### A.2 Alur pencarian universal (state per sumber — perluasan SearchViewModel)

```mermaid
sequenceDiagram
    participant U as Pengguna
    participant VM as UniversalSearchViewModel
    participant D as SearchDebouncer (300ms)
    participant S as UniversalSearchSource (per sumber)
    participant DD as SearchDedupPolicy (ID provider)
    U->>VM: ketik query
    VM->>D: debounce + cancel job lama
    D->>VM: query stabil
    VM->>S: fan-out async (max 5 paralel)
    S-->>VM: SearchPage / Error (per sumber)
    VM->>DD: dedup lintas sumber (ID saja)
    DD-->>VM: hasil gabung + provenance
    VM-->>U: Populated / Partial / Empty / Offline
```

### A.3 Keputusan navigasi (5 tab tetap)

```mermaid
flowchart TD
    H["Home (NavigationSuiteScaffold)"]
    H --> L["1. Pustaka — segmen Semua/Manga/Anime/Drama"]
    H --> U["2. Update — tidak berubah"]
    H --> R["3. Riwayat — tab atas: Riwayat | Aktivitas (F28)"]
    H --> B["4. Jelajahi — segmen media-type + jalan ke Kalender"]
    H --> M["5. Lainnya — baris Kalender + Aktivitas"]
    B --> CAL["UnifiedCalendarRoute (tingkat kedua)"]
    M --> CAL
    M --> R
    L --> DM["MangaRoute / AnimeRoute / DramaRoute (detail domain)"]
```

---

## Lampiran B — Indeks file yang diverifikasi ronde ini

**Kode (dibaca dari disk):**
`core/navigation/.../AppRoutes.kt`, `app/.../core/navigation/AppNavGraph.kt` (45 entry),
`app/.../ui/home/HomeScreen.kt` (355 baris), `app/.../ui/browse/source/globalsearch/
SearchViewModel.kt` (baca penuh), `GlobalSearchViewModel.kt` (59 baris),
`app/.../ui/library/LibraryTab.kt` (262 baris), `LibraryViewModel.kt` (grep),
`presentation/library/components/` (12 file, `ls`), `presentation-widget/.../`
(11 file, `ls` + `WidgetManager.kt`), `data/.../history.sq` (baca penuh),
`presentation/browse/GlobalSearchScreen.kt` (106 baris, `wc`),
`presentation/manga/MangaScreen.kt` (via 06 §1.5 — tidak dibaca ulang penuh ronde ini;
celah `State.Error` dikutip dari 06, bukan klaim baca ulang).

**Dokumen Stage 0/1 (dibaca penuh / bagian yang disebut):** `00-baseline.md`,
`00-executive-plan.md`, `01-repository-inventory.md`, `02-feature-gap-analysis.md`
(F25–F30, baris 522–650), `04-provider-research.md` (§7 TMDB, §14–§15),
`05-data-model-and-migrations.md` (§5–§6), `06-ui-ux-plan.md` (penuh, 897 baris),
`security-privacy-review.md` (§7, incl. §7.1 SEC-01 deferred, §7.3 S1–S10, §7.4),
`feature-acceptance-stage1.md` (§0–§1 + F10–F24 ringkas), `AGENTS.md` repo,
`TASK_1.md`, `TASK_2.md`.

**Skill (dibaca penuh):** `architecture/SKILL.md` (substansi bangunan — dicatat tidak
relevan selain prinsip umum), `architecture-patterns/SKILL.md` (Clean/Hexagonal/DDD —
dipakai §2 + Lampiran A.1), `design/SKILL.md` (hierarki/spacing/kontras — dipakai §6),
`android_phase_ci_verification/SKILL.md` (sweep `when` §5.3, hitung ulang, tanpa klaim
test — dipakai §5.3 + §9).

## Lampiran C — Yang dinyatakan "tidak terverifikasi" (jangan diklaim)

- Tampilan state loading/empty/error `GlobalSearchScreen.kt` per state (06: tidak ada
  hit `EmptyScreen`/`LoadingScreen` di grep; ViewModel-nya terverifikasi, tampilan
  Compose-nya belum diaudit per state ronde ini).
- Isi `MangaScreen` / perilaku gagal muat detail (dikutip dari 06 §1.5, bukan baca
  ulang penuh ronde ini).
- Rasio kontras token, audit TalkBack, uji font 200%, uji RTL menyeluruh (06 Lampiran B).
- Runtime di device/emulator untuk layar mana pun (Stage 2, tanpa Gradle/device).
- Angka test CI per modul (D-01: 94 vs 210 — milik Agent 12/Stage 10).
- Keputusan Agent 08 yang masih terbuka (§7.2 D-08-1–D-08-11) — dikutip sebagai
  terbuka, bukan diputuskan di sini.

---

## Laporan kembali ke koordinator (Agent 00)

- **Kontrak unified selesai (dokumen ini):** F25 (agregasi presentasi + segmen
  media-type + `UnifiedMediaItem`/`MediaRef`/`GetUnifiedLibraryItems`), F26 (perluas
  `SearchViewModel` — cancel + paralelisme 5 sudah ada; tambah debounce 300 ms,
  dedup ID-provider, pagination global, state per sumber), F28 (`ActivityEvent` turunan
  + kunci idempotensi anti-duplikat sync + local-first), F29 (1 section per instance
  widget Glance + konfigurasi per widget-ID + baca lokal saja), F27 (display-only,
  provenance + confidence, **tanpa pelatihan ML dari konten TMDB §1.C**, AniList
  ditahan), F30 (`AvailabilityInfo` + pembedaan tegas metadata ≠ legal availability).
- **Keputusan navigasi (direkomendasikan, butuh ratifikasi 00/10 + owner): A+C
  dipertajam** — 5 tab tetap; segmen media-type di Library + Discover; Kalender
  sebagai `UnifiedCalendarRoute` tingkat kedua (More + header Discover); Aktivitas
  sebagai tab atas di dalam Riwayat (+ baris More); opsi B dan D-ditotolakkan dengan
  alasan (§4.3); reader + alur pustaka/detail/baca + onboarding + widget lama
  **tidak berubah**.
- **Dependensi ke Agent 01/08 (eksplisit, §7):** Agent 01 — penempatan modul,
  nama rute Anime/Drama/Kalender, rekonsiliasi D-02 (45 vs ±33), perluasan
  `GlobalSearchRoute`; Agent 08 — 11 butir (D-08-1–D-08-11), yang paling menentukan:
  keputusan `media_id` kanonik, tabel mapping external-ID + merge rules, tabel
  anime/drama + progres episode, keputusan tabel `activity_event` vs query turunan,
  klasifikasi ulang favorit Anoboy/Jucelebrity, cache ketersediaan + TTL, penyimpanan
  konfigurasi widget, status enum terpisah. **Tidak satu pun dirancang ulang di sini.**
- **Asumsi + titik keputusan terbuka (§8):** 9 asumsi (A-1–A-9) + 11 titik keputusan
  owner (D-07-1–D-07-11); yang paling mendesak untuk Stage 6: D-07-1 (Kalender
  tingkat kedua), D-07-2 (Aktivitas di Riwayat), D-07-3 (default segmen "Semua").
- **Verifikasi yang dilakukan:** `AppNavGraph` 45 `entry<>` (hitung ulang);
  `SearchViewModel` dibaca penuh (cancel/paralelisme/state per sumber terverifikasi;
  debounce 0 hit; dedup lintas sumber tidak ada; pagination global tidak ada);
  `history.sq` dibaca penuh; widget 11 file + `WidgetManager` terverifikasi (0 test);
  0 hit `mediaType` di model pustaka; `MangaScreen` tanpa `State.Error` (dikutip 06).
- **Tidak ada** perubahan kode produksi, commit, atau push dari Agent 07 di stage ini.
  Satu-satunya file yang saya tulis adalah dokumen ini. **Tidak ada** klaim test lolos.
