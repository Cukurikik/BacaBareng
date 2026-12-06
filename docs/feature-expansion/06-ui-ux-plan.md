# 06 — UI/UX Plan (Baseline + Rencana Awal)

> **Status:** STAGE 0 — riset saja. Dokumen baseline + rencana awal.
> Desain final diputuskan di Stage 6; dokumen ini berisi inventaris
> (diverifikasi dari disk) + arah, **bukan** desain final dan **bukan**
> redesign layar mana pun.
>
> **Tanggal:** 2026-12-06 (perintah GAS owner 21:08 WIB).
> **Repo:** `~/workspace/BacaBareng/`, branch lokal `main` di
> `0c8c9c8126` (isi sama persis dengan remote
> `93c91c182fdf35114b8ccd8317aaad21344a1d98`).
> **Penulis:** Agent 10 — UI/UX, Compose, Accessibility & Localization.
> **Acuan yang dibaca dulu:** `TASK_1.md` + `TASK_2.md` (Stage 6),
> `AGENTS.md`, `docs/DECISIONS.md`, `docs/DESIGN-STITCH.md`,
> `docs/UI-UX-OVERHAUL.md`, `docs/UI-UX-AUDIT.md`,
> `docs/SKILLS-FEATURE-EXPANSION.md` (§2.1/2.2, §3 baris Agent 10),
> skill `mdskills/learned/android/SKILL.md` (acuan utama M3 + Compose),
> `skills-all/6769skills/learned/android__skills__navigation-3/SKILL.md`,
> `.../android__skills__edge-to-edge/SKILL.md`,
> `skills-all/openclaw-easy/learned/design-system/SKILL.md`,
> `~/workspace/custom-skills/stitch-ui/SKILL.md`.
>
> **Metode:** audit baca kode saja. Tidak ada kode produksi diubah,
> tidak ada commit/push, tidak ada Gradle dijalankan (lokal diblokir,
> DECISIONS.md #20). Hitungan di bawah ini dari `grep`/`find` di disk,
> bukan dari build. Bila sesuatu tidak diverifikasi dari disk, ditulis
> **"tidak terverifikasi"** — tidak dikarang.

## 0. Ringkasan eksekutif

- Navigasi saat ini sudah **Navigation 3** (`NavKey` type-safe,
  `NavigatorDisplay`, `NavigationSuiteScaffold`): 5 tab bawah
  **Pustaka / Update / Riwayat / Jelajahi / Lainnya**, dengan
  Navigation Rail di tablet. Kapasitas tab bawah **sudah penuh (5/5)** —
  ini batasan keras ekspansi: 8 area unified (Manga/Anime/Drama/
  Discover/Library/Calendar/Activity/Profile+Settings) **tidak bisa**
  masing-masing jadi tab bawah.
- Design system sudah kuat dan sudah selaras Stitch: tema default
  `BacaBarengColorScheme` (47 peran gelap / 33 terang), tipografi
  Stitch (7 gaya di-override), shapes Stitch, 16 skema warna
  (termasuk Monet/dynamic), komponen bersama di `presentation-core`.
  **Satu-satunya hardcode warna di luar tema** tinggal placeholder
  cover, scrim judul grid, satu tint tracker hijau, dan warna zona
  navigasi reader (debug/visual) — 0 hardcode di layar yang dirombak
  gelombang 1.
- **Font Plus Jakarta Sans + Inter BELUM ada sebagai resource**
  (tipografi memakai font sistem; komentar eksplisit di
  `BacaBarengTypography.kt`). Ini gap yang harus ditutup Stage 6
  sebelum layar anime/drama digambar — termasuk keputusan lisensi OFL
  + ukuran APK (DECISIONS.md #22 butir 8, masih terbuka).
- State handling **tidak merata**: loading/empty sudah baku lewat
  `LoadingScreen`/`EmptyScreen` di hampir semua layar daftar;
  **error eksplisit hanya ada di katalog per sumber**
  (`BrowseSourceScreen`, Paging `LoadState.Error` + snackbar);
  **tidak ada layar yang punya state offline khusus** (offline hanya
  diterjemahkan jadi pesan error lewat `ExceptionFormatter` —
  `exception_offline` bila `!isOnline()`); **partial-data tidak
  dimodelkan di mana pun** (tidak ada `State.Partial`).
- Anime/drama hari ini **bukan layar**: Anoboy (anime) dan Jucelebrity
  (drama) adalah `BundledHttpSource` yang dirender lewat layar manga
  yang sama (`MangaScreen` + daftar chapter = daftar episode,
  `getPageList` sengaja kosong — **tidak ada pemutar video**).
  Jadi seluruh UI anime/drama (katalog, detail, episode, kalender,
  watchlist) adalah **pekerjaan baru**, bukan adaptasi layar yang ada.
- Aksesibilitas: fondasi ada (`contentDescription` di 155 pemakaian /
  70 file, `mergeDescendants` di beberapa tempat, touch target M3
  bawaan 48dp, edge-to-edge di kedua Activity) tapi **tidak ada audit
  TalkBack, tidak ada uji font 200%, tidak ada pengukuran kontras** —
  semuanya "tidak terverifikasi" dan masuk rencana Stage 6.
- Lokalisasi: base Indonesia **1.015 string**, Inggris **971 string**
  (44 string base belum ada di en — fallback moko ke base); 70 direktori
  locale di `i18n/` = base + en + **68 locale upstream** (DECISIONS.md
  B.6, belum diarahkan ke repo ini).

---

## 1. Inventaris UI saat ini (dari kode)

### 1.1 Struktur navigasi

**Kerangka:** Jetpack Navigation 3 (bukan Navigation 2 / bukan NavHost
string). Route adalah `@Serializable NavKey` di
`core/navigation/src/main/kotlin/bacabareng/core/navigation/AppRoutes.kt`;
tampilan nav di
`app/src/main/java/bacabareng/core/navigation/AppNavGraph.kt`
(**45 `entry<>`**); tab atas di
`app/src/main/java/com/bacabareng/app/ui/home/HomeScreen.kt`.

**Tab bawah (5, sudah penuh):**

| # | Tab (`TopLevelRoute`) | Label (string) | Layar | Badge |
|---|---|---|---|---|
| 1 | `Library` | `label_library` | `LibraryTab()` | — |
| 2 | `Updates` | `label_recent_updates` | `UpdatesTab()` | jumlah chapter baru (`newUpdatesCount`, bila `newShowUpdatesCount`) |
| 3 | `History` | `label_recent_manga` | `HistoryTab()` | — |
| 4 | `Browse` | `browse` | `BrowseTab()` | jumlah update ekstensi (`extensionUpdatesCount`) |
| 5 | `More` | `label_more` | `MoreTab()` | — |

Perilaku tab (terverifikasi di `HomeScreen.kt`):

- `NavigationSuiteScaffold`: `NavigationBar` di ponsel,
  `NavigationRail` di tablet (`isTabletUi()`, ambang
  `smallestScreenWidthDp >= 720` — `presentation-core/.../util/WindowSize.kt`).
- Tiap tab punya back stack sendiri (`rememberNavigator`,
  `SaveableStateProvider` per `contentKey`, transisi fade-through
  200 ms, `predictivePopTransitionSpec` terpasang).
- Ketuk ulang tab yang aktif → event `reselect` (gulir ke atas /
  refresh per tab). Badge tab Updates/Browse memakai
  `contentDescription` plural yang benar (TalkBack membaca jumlah,
  bukan angka mentah).
- Label selalu tampil; ikon animated-vector (isi saat terpilih,
  garis saat tidak) — sesuai M3 R2.1–R2.3 skill `android`.
- `ShowBottomNavEvent` bisa menyembunyikan nav bawah (dipakai reader);
  di tablet nav selalu tampil.

**Route sekunder (45 entry di `AppNavGraph.kt`, dikelompokkan):**

| Kelompok | Route |
|---|---|
| Root / deep link | `HomeRoute`, `DeepLinkRoute`, `WebViewRoute`, `OnboardingRoute`, `NewUpdateRoute` |
| Manga | `MangaRoute(mangaId, fromSource)`, `MangaNotesRoute`, `TrackInfoDialogRoute` (overlay sheet) |
| Jelajahi | `GlobalSearchRoute`, `BrowseSourceRoute(sourceId, listingQuery)`, `ExtensionDetailsRoute`, `ExtensionFilterRoute`, `SourcesFilterRoute`, `SourcePreferencesRoute`, `ExtensionStoresRoute` |
| Migrasi | `MigrateMangaRoute`, `MigrateSearchRoute`, `MigrateSourceSearchRoute`, `MigrationConfigRoute`, `MigrationListRoute` |
| Pustaka / unduhan | `CategoryRoute`, `DownloadQueueRoute`, `StatsRoute` |
| Kalender manga | `UpcomingRoute` → `UpcomingScreen` (lihat §1.2) |
| Pengaturan (two-pane di tablet) | `SettingsMainScreen` (list pane), `SettingsAppearanceScreen`, `SettingsReaderScreen`, `SettingsLibraryScreen`, `SettingsDownloadScreen`, `SettingsTrackingScreen`, `SettingsBrowseScreen`, `SettingsDataScreen`, `SettingsSecurityScreen`, `SettingsAdvancedScreen`, `SettingsSearchScreen`, `AppLanguageRoute`, `AboutRoute`, `SupportUsRoute`, `OpenSourceLicensesRoute`, `CreateBackupRoute`, `RestoreBackupRoute`, `BackupSchemaRoute`, `ClearDatabaseRoute`, `DebugInfoRoute`, `WorkerInfoRoute` |

Catatan navigasi untuk ekspansi:

- **Tidak ada route Anime/Drama.** Semua konten anime/drama hari ini
  masuk lewat `MangaRoute` (Anoboy/Jucelebrity sebagai source manga).
  Route baru (`AnimeRoute`, `DramaRoute`, dsb.) adalah pekerjaan
  Stage 6 + Agent 01/08 (kontrak domain dulu, route sesudahnya).
- `TwoPaneSettingsScene` sudah ada sebagai pola list-detail di tablet —
  pola yang sama bisa dipakai untuk detail anime/drama di layar lebar
  (Stage 6, bukan keputusan dokumen ini).
- Deep link: hanya `DeepLinkRoute(query)` — **tidak terverifikasi**
  apakah ada App Link terverifikasi per konten; jangan diasumsikan ada.

### 1.2 Daftar layar utama

| Area | Layar / composable | File kunci |
|---|---|---|
| Pustaka | `LibraryTab()` + `LibraryContent`, `LibraryPager`, `LibraryTabs` (tab kategori + badge), 4 mode tampil: `CompactGrid` / `ComfortableGrid` / `List` / `CoverOnlyGrid` (`LibraryDisplayMode`); kartu hero `LibraryContinueReadingHero` ("Lanjut Baca"); progres `readProgress()` = `readCount / totalChapters` | `app/ui/library/LibraryTab.kt`; `presentation/library/components/` (12 file) |
| Detail manga | `MangaScreen()` — `MangaScreenSmallImpl` (ponsel, satu kolom gulir) + `MangaScreenLargeImpl` (tablet, dua kolom); `MangaInfoHeader` (cover, judul, author, artist, status, genre); `MangaReadingProgressCard`; `MangaChapterRangeChips` (tampil bila chapter > 50); daftar chapter `MangaChapterListItem`; state `MangaViewModel.State`: `Loading` / `Success` (tidak ada `State.Error` — lihat §1.5) | `presentation/manga/MangaScreen.kt`; `presentation/manga/components/` (19 file) |
| Reader | `ReaderActivity` + `ReaderViewModel`; mode `ReadingMode` (Default, LeftToRight, RightToLeft, Vertical, Webtoon, ContinuousVertical); `ReaderSettingsDialog` (General, ReadingMode, ColorFilter); kontrol cepat di bilah bawah (arah baca, kecerahan −75..100, mode malam `invertedColors`); `ReaderPageIndicator` (pill tema); `ReaderError` (gagal muat halaman: pesan + Retry + "Open in WebView"); `ChapterTransition`; overlay konten/navigasi; zona navigasi `ViewerNavigation` (MENU/PREV/NEXT/LEFT/RIGHT) | `app/ui/reader/ReaderActivity.kt`; `app/ui/reader/setting/`; `presentation/reader/` |
| Update | `UpdatesScreen()` — dikelompokkan per tanggal (`UpdatesUiModel.Header`), header "terakhir diperbarui", chip filter horizontal (4 filter, dialog `UpdatesFilterDialog` dipertahankan), multi-select (bookmark / tandai baca / hapus), unduh per chapter | `presentation/updates/UpdatesScreen.kt`; `app/ui/updates/UpdatesTab.kt` |
| Riwayat | `HistoryScreen()` — dikelompokkan per tanggal relatif, hapus per item / hapus semua (dialog), tombol lanjutkan; **posisi halaman terakhir ("Hal. 12/42") TIDAK ada** (butuh data-layer, gelombang 2) | `presentation/history/HistoryScreen.kt`; `app/ui/history/HistoryTab.kt` |
| Jelajahi | `BrowseTab()` — `TabbedScreen` 3 tab atas: Sumber / Ekstensi / Migrasi; `SourcesScreen` (seksi Terakhir Digunakan > Tersemat > Sumber Bawaan > grup bahasa; chip filter bahasa; badge "Bawaan" vs "Ekstensi"); `BrowseSourceScreen` (katalog per sumber + filter); `GlobalSearchScreen` (cari lintas sumber, hasil dikelompokkan per sumber); `ExtensionsScreen` + `ExtensionStoresScreen` (tambah repo = opsi "Lanjutan") | `app/ui/browse/BrowseTab.kt`; `presentation/browse/` |
| Kalender manga (sudah ada, manga saja) | `UpcomingScreen()` — filter tahun/bulan + kategori (TriState), daftar manga yang akan update; klik → `MangaRoute`. **Ini preseden pola kalender di repo** — bukan kalender musiman anime/drama (tidak ada tanggal tayang episode, tidak ada zona waktu tayang, tidak ada data provider anime) | `app/src/main/java/bacabareng/feature/upcoming/UpcomingScreen.kt` |
| Lainnya (More) | `MoreScreen`: Antrean Unduhan (dengan status `DownloadQueueState`: Stopped/Paused/Downloading + jumlah pending), Kategori, Statistik, Data & Penyimpanan, Pengaturan, Dukungan, Tentang | `presentation/more/MoreScreen.kt`; `app/ui/more/MoreTab.kt` |
| Pengaturan | `SettingsMainScreen` (dua panel di tablet; 10 entri dalam 5 grup Stitch — lihat §1.2.1) + 9 sub-layar + About/Licenses/Backup/Debug; `SettingsSearchScreen` (cari pengaturan) | `presentation/more/settings/screen/` |
| Statistik | `StatsScreen` — statistik baca lokal (bukan F02 penuh; **tidak terverifikasi** cakupan metriknya vs F02) | `app/ui/stats/StatsScreen.kt`; `presentation/more/stats/` |
| Unduhan | `DownloadQueueScreen` + `DownloadQueueList` | `app/ui/download/` |
| Pelacak (manga) | `SettingsTrackingScreen` — tracker yang sudah ada: AniList, Kitsu, MyAnimeList, Shikimori, Bangumi, MangaUpdates, Comick, Hikka, Kavita, Komga, Suwayomi, MangaBaka (`app/data/track/`) | `presentation/more/settings/screen/SettingsTrackingScreen.kt` |
| Widget | Glance widget grid update (cover) — `BaseUpdatesGridGlanceWidget`, `UpdatesGridGlanceWidget`, `UpdatesGridCoverScreenGlanceWidget` + receiver; **tidak ada widget "lanjut baca/tonton" atau widget kalender** | `presentation-widget/src/main/java/bacabareng/presentation/widget/` |
| Onboarding | 7 langkah (lihat §1.3) | `presentation/more/onboarding/` |

#### 1.2.1 Pengaturan — 5 grup (Stitch `pengaturan_daftar_terstruktur`)

`SettingsMainScreen.kt` (10 entri, `subList` menutup tepat 0..10):

| Grup | Entri |
|---|---|
| Tampilan & Pembaca | Appearance, Reader |
| Pustaka & Konten | Library, Downloads, Tracking |
| Jelajahi & Data | Browse, Data & Storage |
| Keamanan & Lanjutan | Security, Advanced |
| Tentang | About (nama app + versi) |

Sub-layar yang ada: Appearance, Library, Reader, Download, Tracking,
Browse, Data, Security, Advanced + About, AppLanguage, Backup/Restore,
ClearDatabase, Debug/WorkerInfo, OpenSourceLicenses, ExtensionStores.
**Tidak ada grup Profil/Akun** — aplikasi lokal tanpa akun
(DECISIONS.md #18; kartu akun Stitch tidak diadopsi).

### 1.3 Onboarding — 7 langkah (keadaan setelah gelombang 1)

`OnboardingScreen.kt` (`rememberSaveable currentStep`, tombol
"Berikutnya"/"Selesai", `BackHandler` mundur satu langkah):

| # | Langkah | Isi |
|---|---|---|
| 1 | `WelcomeStep` | Sambutan + apa itu aplikasi (tanpa akun/login) |
| 2 | `LanguageStep` | Bahasa Indonesia (default) / English — mekanisme sama dengan `AppLanguageScreen` (`AppCompatDelegate.setApplicationLocales`, tag `in`/`en` sesuai `locales_config.xml`) |
| 3 | `ThemeStep` | Pilih tema; menyematkan `AppTheme.DEFAULT` ("Malam Membaca") bila belum pernah memilih |
| 4 | `SourcesStep` | Pilih sumber favorit (9 sumber bawaan, default semua terpilih; hanya mem-pin — tidak menyembunyikan sumber) |
| 5 | `StorageStep` | Penyimpanan |
| 6 | `PermissionStep` | Izin (notifikasi dkk.; "Lewati" selalu ada) |
| 7 | `GuidesStep` | Panduan + pulihkan backup |

Aturan yang sudah berlaku: tiap langkah tersimpan saat selesai
(`rememberSaveable` + preferensi) sehingga rotasi/proses mati tidak
mengulang dari awal; onboarding bisa diulang dari Pengaturan → Tentang.
**Gap untuk ekspansi:** tidak ada langkah yang menyebut anime/drama,
tidak ada pilihan "apa yang kamu tonton/baca" (preferensi media-type),
tidak ada penjelasan bahwa episode anime/drama tidak memutar video.
Apakah onboarding perlu langkah ke-8 atau cukup ubah `SourcesStep` /
`WelcomeStep` — keputusan Stage 6 (rekomendasi awal: jangan tambah
langkah; ubah teks langkah 1 + 4 saja — lihat §4.3).

### 1.4 Design system

#### 1.4.1 Token warna — `BacaBarengColorScheme.kt` (104 baris)

Tema default "malam membaca", seed `#6750A4` (DECISIONS.md #5,
sementara — owner bisa ganti). Selaras penuh dengan tabel token
Stitch (bukan prosa `DESIGN.md` yang menyebut `#0E0D13` — dipakai
tabel `#0F0D13`).

| Peran (gelap) | Nilai | Peran (terang) | Nilai |
|---|---|---|---|
| primary | `#CFBCFF` | primary | `#6750A4` |
| onPrimary | `#381E72` | onPrimary | `#FFFFFF` |
| primaryContainer | `#6750A4` | primaryContainer | `#EADDFF` |
| onPrimaryContainer | `#E0D2FF` | onPrimaryContainer | `#21005D` |
| secondary | `#D0BCFF` | secondary | `#625B71` |
| secondaryContainer (pill nav + indikator progres) | `#503F79` | secondaryContainer | `#E8DEF8` |
| tertiary (emas) | `#E7C365` | tertiary | `#7D5260` |
| surface / background | `#141218` | surface / background | `#FEF7FF` |
| onSurface | `#E7E0E9` | onSurface | `#1D1B20` |
| onSurfaceVariant | `#CBC4D2` | onSurfaceVariant | `#49454F` |
| surfaceContainerLowest | `#0F0D13` | surfaceContainerLowest | `#FFFFFF` |
| surfaceContainerLow | `#1D1B21` | surfaceContainerLow | `#F7F2FA` |
| surfaceContainer (latar nav bar) | `#211F25` | surfaceContainer | `#F3EDF7` |
| surfaceContainerHigh | `#2B292F` | surfaceContainerHigh | `#ECE6F0` |
| surfaceContainerHighest | `#36343A` | surfaceContainerHighest | `#E6E0E9` |
| outline / outlineVariant | `#948E9C` / `#494551` | outline / outlineVariant | `#79747E` / `#CAC4D0` |
| error | `#FFB4AB` | error | `#B3261E` |

Hitungan peran (grep `Color(0x`): **47 peran gelap, 33 peran terang**.
Selisih vs Stitch yang sudah diputuskan saat implementasi gelombang 1:
`surfaceContainerLow` `#1D1B21` (Stitch `#1D1B20`), `surfaceContainer`
`#211F25` (Stitch `#211F26`), `surfaceContainerHigh` `#2B292F`
(Stitch `#2B2930`) — selisih 1 langkah, tidak terlihat; dicatat, bukan
masalah.

Selain tema default ada **15 skema lain** di
`presentation/theme/colorscheme/` (total 16 file termasuk
`BaseColorScheme.kt`): Catppuccin, GreenApple, Lavender, MidnightDusk,
Monet (dynamic color), Monochrome, Nord, Strawberry, Tako,
TealTurqoise, TidalWave, TokyoNight, YinYang, Yotsuba.
`BacaBarengTheme.kt` memilih skema dari `AppTheme` + `ThemeMode`
(System/Light/Dark). **Dynamic color (Monet) adalah salah satu pilihan
tema, bukan default** — menyimpang dari R1.1/R1.11 skill `android`
(dynamic sebagai default); ini keadaan yang diwarisi upstream +
keputusan tema Fase 1, bukan untuk diubah diam-diam di Stage 6.

#### 1.4.2 Tipografi — `BacaBarengTypography.kt` (53 baris)

Skala Stitch, hanya 7 gaya yang di-override dari default M3:
`headlineLarge` 32/40 Bold, `headlineMedium` 24/32 SemiBold,
`headlineSmall` 20/28 SemiBold, `titleLarge` 18/24 SemiBold,
`titleMedium` 16/22 SemiBold, `labelMedium` 12/16 Medium +0.24sp,
`labelSmall` 11/14 Medium +0.33sp. Sisanya default M3 (body 16/14/12,
labelLarge 14, dst. — semua `sp`, sesuai R4.1–R4.3).

> **GAP — font:** "Font family stays the platform default: Plus
> Jakarta Sans and Inter are not bundled as font resources in this
> repo." (komentar di file). **Tidak ada file di `res/font/`**
> (hasil `find` kosong). Menambah kedua font = pekerjaan tema Stage 6
> (lisensi OFL dicatat di layar lisensi; dampak ukuran APK diputuskan
> owner — DECISIONS.md #22 butir 8).

#### 1.4.3 Bentuk — `BacaBarengShapes.kt` (13 baris)

Hanya `extraLarge = RoundedCornerShape(24.dp)` di-override (sudut
sheet/dialog Stitch 24); radius lain mengikuti default M3 Expressive
(sm 4, default 8, md 12, lg 16, full pill). Kartu/cover 8–16,
chip/badge/tombol utama pill — sesuai DESIGN-STITCH §2.3.

#### 1.4.4 Komponen bersama

Dua lapis (jangan dicampur saat menambah komponen baru):

- **`presentation-core/.../components/`** (dipakai semua modul):
  `ActionButton`, `Badges`, `CircularProgressIndicator`,
  `CollapsibleBox`, `LabeledCheckbox`, `LazyColumnWithAction`,
  `LazyGrid`, `LazyList`, `LinkIcon`, `ListGroupHeader`, `Pill`,
  `SectionCard`, `SettingsItems`, `TwoPanelBox`,
  `VerticalFastScroller`, `WheelPicker`, `AdaptiveSheet`,
  `material/` (`AlertDialog`, `Button`, `IconButtonTokens`,
  `IconToggleButton`, `PullRefresh`, `Scaffold`, `Slider`,
  `Surface`, `Tabs`); `screens/` (`EmptyScreen`, `InfoScreen`,
  `LoadingScreen`); `theme/` (`Color`, `Typography`); util
  (`WindowSize`, `Elevation`, `PaddingValues`, `LazyListState`).
- **`app/.../presentation/components/`**: `AppBar`, `Banners`,
  `DateText`, `DownloadDropdownMenu`, `DropdownMenu`, `EmptyScreen`,
  `TabbedDialog`, `TabbedScreen`, plus komponen per fitur
  (`presentation/library/components/`, `presentation/manga/components/`
  19 file, `presentation/browse/components/`, `presentation/reader/`,
  `presentation/history/components/`, `presentation/updates/`).

Aturan komponen yang sudah berlaku (UI-UX-OVERHAUL §0.2/§2):
token lewat `MaterialTheme.colorScheme/typography/shapes`;
**tanpa drop shadow** (lapisan tonal + border 1px
`rgba(202,196,208,0.12)`); bilah bawah tinggi 80, target sentuh
48×48; baris chapter min. 56; chapter terbaca diredupkan ke 60%.

#### 1.4.5 Audit hardcode warna (hasil grep ronde ini)

`Color(0x…)` di luar `presentation/theme/colorscheme/` — **6 file**:

| File | Hardcode | Penilaian |
|---|---|---|
| `presentation/browse/components/BrowseIcons.kt:77` | `Color(0x1F888888)` (placeholder) | placeholder ikon — ganti ke token bila disentuh Stage 6 |
| `presentation/manga/components/MangaCover.kt:54` | `CoverPlaceholderColor = Color(0x1F888888)` | sama |
| `presentation/library/components/CommonMangaItem.kt:160` | `1f to Color(0xAA000000)` (scrim judul grid) | scrim — ganti ke `Color.Black` + alpha token / `surface` scrim bila disentuh |
| `presentation/more/settings/widget/TrackingPreferenceWidget.kt:114` | `Color(0xFF4CAF50)` (tint hijau tracker) | **satu-satunya hardcode semantik** — harus jadi token bila layar tracker disentuh |
| `app/ui/reader/viewer/ViewerNavigation.kt:22–26` | 5 warna zona navigasi (MENU/PREV/NEXT/LEFT/RIGHT) | warna debug/visual zona — bukan UI produksi yang dilihat pengguna; biarkan |
| (tema) `presentation/theme/colorscheme/*.kt` | seluruh `Color(0x…)` | **tempat yang benar** — definisi token, bukan hardcode |

Kesimpulan: 0 hardcode di layar gelombang 1 (sesuai UI-UX-AUDIT §4);
sisa di atas adalah daftar perbaikan kecil Stage 6, bukan blocker.

### 1.5 State handling — matriks per layar

Skala: ✅ ada · ◐ sebagian · ❌ tidak ada · — tidak relevan.
"Offline" = state khusus offline (bukan sekadar pesan error).
"Partial" = layar menampilkan data sebagian + penanda bagian yang gagal.

| Layar | Loading | Empty (jujur) | Error eksplisit | Offline khusus | Partial |
|---|---|---|---|---|---|
| Pustaka (`LibraryPager`) | ◐ (tidak ada `LoadingScreen` khusus; daftar kosong → empty) | ✅ `LibraryPagerEmptyScreen`: 3 pesan berbeda (cari kosong / filter aktif / kategori kosong) + tombol cari global | ❌ tidak ada state error pustaka | ❌ | ❌ |
| Detail manga (`MangaScreen`) | ✅ `State.Loading` | ◐ (chapter kosong → daftar kosong; **tidak terverifikasi** apakah ada pesan khusus) | ❌ **tidak ada `State.Error`** (`MangaViewModel.State` hanya `Loading`/`Success`; gagal muat detail = ? — tidak terverifikasi dari baca cepat; wajib dicek Agent 01/Stage 6 sebelum layar detail anime/drama meniru pola ini) | ❌ | ❌ |
| Reader | ✅ (pemuatan halaman) | — | ✅ `ReaderError`: pesan + Retry + "Open in WebView" | ❌ (error halaman tidak membedakan offline) | ❌ |
| Update | ✅ `LoadingScreen` | ✅ (`error_no_match` bila filter aktif, `information_no_recent` bila kosong) | ❌ (tidak ada state error; gagal refresh update = ? — tidak terverifikasi) | ❌ | ❌ |
| Riwayat | ✅ `LoadingScreen` | ✅ `EmptyScreen` | ❌ | — (data lokal) | — |
| Katalog per sumber (`BrowseSourceScreen`) | ✅ `LoadingScreen` | ✅ `EmptyScreen` + aksi (coba lagi / ubah filter / buka di WebView, sesuai konteks) | ✅ **satu-satunya error eksplisit**: Paging `LoadState.Error` → pesan via `formattedMessage` + snackbar bila sebagian sudah tampil | ◐ (pesan `exception_offline` bila `!isOnline()`, tapi bukan layar/state khusus) | ◐ (snackbar error + item yang sudah tampil tetap tampil — pola partial **implisit**, tidak dimodelkan) |
| Cari global (`GlobalSearchScreen`) | **tidak terverifikasi** (tidak ada hit `EmptyScreen`/`LoadingScreen` di grep — wajib dicek Stage 6) | **tidak terverifikasi** | **tidak terverifikasi** | ❌ | ❌ |
| Sumber/Ekstensi | ✅ (`EmptyScreen`/`LoadingScreen` dipakai) | ✅ | ◐ (gagal muat ekstensi ada di `ExtensionsViewModel`; bentuk UI-nya tidak terverifikasi) | ❌ | ❌ |
| Pengaturan | — (preferensi lokal) | — | — | — | — |
| Onboarding | — | — | ❌ (gagal pilih sumber/izin = ? — tidak terverifikasi) | — | — |

Pola yang sudah baku dan **wajib dipakai ulang** layar baru:
`LoadingScreen` / `EmptyScreen` (+ `EmptyScreenAction`) dari
`presentation-core/.../screens/`; `PullRefresh` (M3) di Update;
snackbar untuk error non-fatal; `ExceptionFormatter.formattedMessage`
(`HttpException` → kode, `UnknownHostException` → `exception_offline`
bila offline / `exception_unknown_host` bila online,
`NoResultsException` → `no_results_found`,
`SourceNotInstalledException` → `loader_not_implemented_error`).

**Gap terbesar state handling untuk ekspansi:** tidak ada taksonomi
error bersama (loading/empty/error/offline/partial/permission-denied)
dan tidak ada `State.Error` di Detail — layar anime/drama baru harus
mendefinisikan ini sejak awal (Stage 6), bukan meniru celah Detail.

### 1.6 Aksesibilitas (baseline)

Yang sudah ada (terverifikasi dari disk):

- `contentDescription`: **155 pemakaian di 70 file**; 77 di antaranya
  `contentDescription = null` (dekoratif — benar per R6.1 bila memang
  dekoratif; **tidak terverifikasi** satu per satu apakah yang null
  itu memang dekoratif atau ikon aksi yang kehilangan label).
- Badge tab memakai `semantics { contentDescription = … }` (jumlah
  dibaca TalkBack sebagai kalimat plural, bukan angka mentah) —
  `HomeScreen.kt` `tabBadge()`.
- `semantics` / `mergeDescendants` / `customActions`: **11 hit** di
  seluruh `app/src/main/java` — jarang; sebagian besar item daftar
  (kartu pustaka, baris chapter, baris riwayat) **belum** digabung
  jadi satu unit fokus TalkBack (R6.3 belum diterapkan sistematis).
- Touch target: komponen M3 bawaan (`IconButton`, `NavigationBarItem`,
  chip, tombol) sudah 48dp; tidak ada override yang mengecilkan target
  yang ditemukan di grep ronde ini — **tidak terverifikasi** per layar.
- Kontras: token Stitch/M3 (teks `#E7E0E9` di `#141218` dst.) —
  **rasio kontras tidak pernah diukur** di repo ini (tidak ada file
  pengukuran / screenshot kontras); klaim "≥4,5:1" **tidak
  terverifikasi** dan wajib diukur Stage 6 (alat: Accessibility
  Scanner / Compose semantics + perhitungan token).
- `enableEdgeToEdge()`: `MainActivity` (dengan `isNavigationBarContrastEnforced`
  sesuai skill edge-to-edge) + `ReaderActivity`; `Scaffold`
  `innerPadding` sebagai satu-satunya cara insets (tidak ada double
  padding yang ditemukan) — sesuai skill edge-to-edge §3.
- RTL: `LocalLayoutDirection` dipakai di `TabbedScreen` dan
  `LibraryContent` (padding start/end) — parsial; **tidak
  terverifikasi** apakah seluruh layar aman RTL (bahasa RTL ada di
  locale: ar, fa, he, ur tidak ada — lihat §1.7).
- Font skala besar: **tidak ada** penanganan `fontScale` khusus di kode
  (0 hit `fontScale`); semua teks `sp` sehingga ikut skala sistem —
  **uji 200% belum pernah dilakukan** (tidak terverifikasi).
- Notifikasi: channel per tipe sudah ada upstream (tidak diaudit
  ronde ini — ranah Agent 04/06/11).

Yang belum ada: audit TalkBack per layar, `customActions` untuk aksi
geser/tekan-lama (multi-select, hapus, tandai baca), traversal order
kustom di layar kompleks (Detail dua kolom tablet), dukungan
"bold text / high contrast" (R6.9), dan checklist a11y per layar baru.

### 1.7 Lokalisasi (baseline)

- Sistem: moko-resources, `i18n/src/commonMain/moko-resources/`.
- **Base = Bahasa Indonesia: 1.015 `<string>`**
  (`base/strings.xml`).
- **Inggris: 971 string** (`en/strings.xml`) — **44 string base belum
  ada di en** (contoh: `action_filter_empty`, `action_undo`,
  `backup_choice`, `cant_open_last_read_chapter`,
  `copied_to_clipboard_plain`, …; 0 string en yang tidak ada di base).
  Fallback moko ke base menutupi kekurangan ini di runtime — tapi
  string baru ekspansi **wajib** ditulis base dulu + en (aturan
  DECISIONS.md #4; audit gelombang 1 menemukan 12 string baru tanpa
  en dan memperbaikinya — jangan ulangi).
- **Plurals: 0 `<plurals>` di `base/strings.xml`** (grep = 0) —
  plural ditangani lewat API moko (`MR.plurals.…`, dipakai di badge
  tab). Jangan menambah `<plurals>` XML tanpa cek pola moko yang ada.
- **70 direktori locale** = base + en + **68 locale upstream**
  (am, ar, as, az, be, bg, bn, ca, ceb, cs, cv, da, de, el, eo, es,
  eu, fa, fi, fil, fr, gl, he, hi, hr, hu, it, ja, jv, ka-rGE, kk,
  km, kmr, kn, ko, lt, lv, ml, mr, ms, my, nb-rNO, ne, nl, nn, pl,
  pt, pt-rBR, ro, ru, sa, sah, sc, sdh, sk, sq, sr, sv, ta, te, th,
  tr, tt, uk, uz, vi, zh-rCN, zh-rTW). Isinya masih terjemahan
  upstream (termasuk string donasi/Discord lama) — DECISIONS.md B.6:
  Weblate 68 locale tersisa, belum diputuskan.
- Bahasa aplikasi: `AppLanguageScreen` + `locales_config.xml`
  (tag `in`/`en`); onboarding `LanguageStep` memakai mekanisme yang sama.
- **Gap untuk ekspansi:** ±30 fitur × string baru (status tonton,
  musim, episode, kalender, aktivitas, widget) semuanya butuh string
  base + en sejak layar digambar; nama media-type (Manga/Anime/Drama)
  harus konsisten lintas layar; format tanggal/waktu tayang harus
  zona-waktu sadar (F13/F21) dan memakai format lokal (jangan hardcode
  `dd/MM/yyyy` di composable — **tidak terverifikasi** apakah ada
  hardcode format tanggal di layar yang ada; cek Stage 6).

### 1.8 Adaptif & layar lebar

- Tablet: ambang `smallestScreenWidthDp >= 720` (`isTabletUi()`).
  Yang sudah adaptif: nav bawah → rail (`HomeScreen`),
  `MangaScreen` Small/Large (dua kolom), `SettingsMainScreen`
  two-pane (`TwoPaneSettingsScene`), `AdaptiveSheet` (dialog vs
  sheet), padding reader/ChapterNavigator (24dp tablet / 8dp ponsel).
- Yang **belum** memakai `WindowSizeClass` M3 resmi
  (`material3-window-size-class`, R3.1 skill `android`): repo memakai
  ambang boolean 720dp sendiri, bukan Compact/Medium/Expanded.
  Grid Stitch (ponsel 4 kolom, tablet 8, desktop 12) **tidak**
  diimplementasikan sebagai size class — jumlah kolom grid pustaka
  diatur per `LibraryDisplayMode`, bukan per lebar layar.
  Keputusan Stage 6: pertahankan ambang 720dp yang ada (konsisten
  dengan repo) atau migrasi ke `WindowSizeClass` — jangan migrasi
  diam-diam; catat sebagai keputusan desain.
- Foldable/lipat: **tidak ada** penanganan `WindowLayoutInfo`/hinge
  (R3.9–R3.10) — tidak terverifikasi ada/tidaknya; anggap belum ada.
- Maks lebar konten di layar lebar (R3.4, ~840dp): **tidak
  terverifikasi** — cek Stage 6 saat menggambar detail anime/drama.

### 1.9 Widget (F29 — baseline)

Sudah ada: widget Glance grid update (cover) —
`BaseUpdatesGridGlanceWidget` + 2 varian + receiver + `WidgetManager`
+ `LockedWidget`. **Tidak ada** widget "Lanjut Baca", "Lanjut
Tonton", kalender tayang, atau widget yang bisa dikonfigurasi
pengguna. Skill Glance resmi sudah dipetakan
(SKILLS-FEATURE-EXPANSION §2.1 #3–4: `glance-canonical-layouts`,
`glance-appwidget-updates-and-memory` — baca penuh sebelum Stage 8).
Widget baru memakai RemoteViews/Glance yang sama, bukan widget
pengaturan (istilah "widget" di `presentation/more/settings/widget/`
adalah komponen preferensi pengaturan — jangan dicampur).

### 1.10 Reader — alur yang DILINDUNGI (jangan di-redesign)

Yang tidak boleh berubah tanpa perintah owner (TASK_1/2 Stage 6 +
DECISIONS.md #7):

- `ReaderActivity` + `ReaderViewModel` + seluruh `ReadingMode`
  (Default/LTR/RTL/Vertical/Webtoon/ContinuousVertical).
- `ReaderSettingsDialog` (General / ReadingMode / ColorFilter) —
  kontrol cepat bilah bawah (arah baca, kecerahan, mode malam)
  **menulis preferensi yang sama** dengan dialog; dialog tetap
  tempat lengkapnya.
- `ChapterTransition`, pemuatan halaman, `ReaderError` (Retry +
  WebView), overlay sembunyi-dengan-ketukan + pill indikator
  `ReaderPageIndicator`.
- Zona navigasi `ViewerNavigation`, `ReaderContentOverlay`,
  `ReaderNavigationOverlay`, `ChapterNavigator`, `AutoScrollControls`.

Yang **boleh** disentuh Stage 6 di sekitar reader (dan hanya itu):
label/ikon kontrol cepat bila ada ikon yang cocok (saat ini kontrol
kecerahan/mode malam tampil tanpa ikon — batas visual yang dicatat
UI-UX-AUDIT §4), dan **tidak ada** tombol play/komentar di reader
(komentar tidak ada sistemnya; episode anime/drama tidak memutar
video — jangan tampilkan tombol play palsu).

---

## 2. Analisis kesenjangan — 8 area unified

Konvensi: ✅ sudah ada · ◐ sebagian / bisa dipakai ulang · ❌ belum ada
(harus dibuat) · ⛔ dilarang / tidak ada datanya (DECISIONS.md #18).

### 2.1 Manga — fondasi (sudah paling lengkap)

| Kebutuhan (F01–F10) | Status | Catatan UI |
|---|---|---|
| Pustaka + kategori + 4 mode tampil | ✅ | Lihat §1.2; rak/section ("Sedang Dibaca", "Baru Diperbarui", "Koleksi Favorit") **belum ada** — pustaka satu grid/list per kategori (DESIGN-STITCH §6.3; gelombang 2) |
| Kartu hero "Lanjut Baca" + progres chapter | ✅ (gelombang 1) | `readProgress()` = rasio chapter; **bukan** progres halaman — posisi halaman terakhir belum ada (butuh data-layer) |
| Detail + kartu progres + chip rentang chapter | ✅ (gelombang 1) | Statistik 3 kolom memakai Status/Jumlah Chapter/Bahasa — **tanpa rating** |
| Reader 6 mode + kontrol cepat | ✅ | Dilindungi (§1.10) |
| Update / Riwayat (linimasa per tanggal) | ✅ | Chip filter horizontal; dialog filter dipertahankan |
| Statistik baca (F02) | ◐ | `StatsScreen` ada; cakupan vs F02 **tidak terverifikasi** |
| Filter lanjutan pustaka (F08), koleksi pintar (F03), duplikat (F09), metadata (F10) | ❌ UI-nya | Butuh layar/filter baru di atas `LibraryTab`; jangan tambah tab — masuk sebagai filter/sheet di pustaka |
| Discovery pintar (F01), rekomendasi (F17/F27) | ⛔ | Tidak ada data rekomendasi — rak "Rekomendasi Untukmu" dihapus dari desain (OVERHAUL §6.5) |

### 2.2 Anime — BARU SELURUHNYA (F11–F18)

| Kebutuhan | Status | Catatan UI |
|---|---|---|
| Katalog anime (F11) | ❌ | Yang ada hanya `AnoboySource` (katalog per sumber lewat `BrowseSourceScreen` + detail manga). **Belum ada**: layar katalog anime, kartu anime (studio, musim, status tayang, jumlah episode), filter musim/genre/studio |
| Detail anime | ❌ | `MangaScreen` dipakai ulang untuk Anoboy hari ini (chapter = episode). Detail anime butuh: header musim/studio, daftar episode + spesial, status tonton per episode, hubungan adaptasi (F18) — **jangan** sekadar mengganti label chapter → episode di `MangaScreen` tanpa kontrak domain (Agent 03/08) |
| Tracker hub (F12) | ◐ | Tracker AniList/Kitsu/MAL/Shikimori/Bangumi **sudah ada** untuk manga (`SettingsTrackingScreen`); belum ada UI hub anime (status tonton, skor, sinkronisasi) — pakai ulang pola `TrackInfoDialogRoute` / `SettingsTrackingScreen`, jangan buat sistem login baru |
| Kalender musiman (F13) | ❌ | Preseden `UpcomingScreen` hanya untuk manga + bulan/tahun lokal; kalender anime butuh: musim/tahun, tanggal tayang zona-waktu sadar, status "tanggal tidak diketahui", atribusi provider |
| Episode tracking (F14) | ❌ | Model episode ≠ chapter (nomor non-sekuensial, spesial, rewatch). UI: tandai tonton per episode, progres musim, jangan tandai selesai bila jumlah episode tidak diketahui |
| Watchlist (F15) | ❌ | Status: Planning/Watching/Paused/Completed/Dropped (+ kustom). Masuk ke Pustaka unified atau layar sendiri — lihat §2.9 |
| Notifikasi tayang (F16) | ❌ UI-nya | Butuh: opt-in per seri, channel notifikasi sendiri (jangan campur channel chapter baru), izin `POST_NOTIFICATIONS` dengan rationale, dedup |
| Rekomendasi anime (F17) | ⛔ | Tidak ada data/engine rekomendasi (SKILLS-FEATURE-EXPANSION §5) — layar rekomendasi **tidak digambar** sampai provider diputuskan Agent 09 |
| Hubungan anime–manga (F18) | ❌ | Butuh komponen "hubungan" (adaptasi/sumber/sekuel/spin-off) dengan confidence + provenance; **larang** pencocokan judul saja |

### 2.3 Drama — BARU SELURUHNYA (F19–F24)

| Kebutuhan | Status | Catatan UI |
|---|---|---|
| Katalog drama (F19) | ❌ | Yang ada hanya `JucelebritySource` lewat layar manga. Belum ada: filter negara (K/J/C/Thai/dll.), tipe, status tayang |
| Detail drama + episode (F20) | ❌ | Sama seperti anime, plus: nomor episode siaran vs urutan rilis, spesial, tanggal tayang per episode |
| Kalender rilis (F21) | ❌ | Sama seperti F13 + indikator kesegaran data ("jadwal bisa berubah") |
| Watchlist drama (F22) | ❌ | Sama seperti F15, local-first bila memungkinkan |
| Provider drama (F23) | ❌ UI-nya | TMDB adalah kandidat (skill `tmdb` ada; F19/F23/F30) — UI ketersediaan harus bedakan "metadata ada" vs "legal tersedia" (F30) |
| Multi-season (F24) | ❌ | Pengelompokan musim, progres per musim, antologi (tanpa musim konvensional), aturan selesai tingkat acara — komponen season-picker baru |

### 2.4 Discover — SEBAGIAN (F01/F26/F30 + katalog)

| Kebutuhan | Status | Catatan UI |
|---|---|---|
| Jelajahi per sumber + ekstensi | ✅ | `BrowseTab` 3 tab; seksi Bawaan/Terakhir Digunakan/Tersemat; chip bahasa |
| Katalog lintas sumber + genre | ◐ | `BrowseSourceScreen` per sumber; **tidak ada** katalog gabungan ber-rak (tren/rekomendasi dihapus — ⛔) |
| Pencarian global (F26) | ◐ | `GlobalSearchScreen` ada (hasil per sumber); **belum terverifikasi**: debounce, cancel, pagination, dedup, state loading/error/empty — wajib diaudit Stage 6 sebelum dijadikan "Universal Search" |
| Pencarian universal lintas media | ❌ | Butuh: tab/filter media-type di hasil cari, dedup lintas provider, state per provider (satu provider gagal ≠ seluruh cari gagal — partial) |
| Ketersediaan multi-provider (F30) | ❌ | Komponen "tersedia di" per region; jangan menyiratkan streaming tersedia bila belum terverifikasi |

### 2.5 Library (unified) — SEBAGIAN (F25/F03/F08/F09)

| Kebutuhan | Status | Catatan UI |
|---|---|---|
| Pustaka manga + kategori | ✅ | Lihat §2.1 |
| Pustaka unified (manga+anime+drama) | ❌ | Pertanyaan desain inti §2.9: satu pustaka ber-filter media-type, atau tiga pustaka? Rekomendasi awal: **satu `LibraryTab` + filter media-type + rak per media** (bukan 3 tab bawah baru) — keputusan Stage 6 |
| Filter lanjutan (F08) | ❌ | Filter komposabel (status/sumber/tag/belum-baca/waktu update/kategori/lokal) — sheet/filter chip di atas grid yang ada; jaga performa pustaka besar (key primitif di lazy list, `contentType`) |
| Koleksi pintar (F03) + duplikat (F09) | ❌ | Koleksi dinamis berbasis aturan; layar gabung/taut duplikat (jangan hapus otomatis) |

### 2.6 Calendar — SEBAGIAN (F13/F21 + Upcoming)

| Kebutuhan | Status | Catatan UI |
|---|---|---|
| Kalender manga mendatang | ✅ | `UpcomingScreen` (bulan/tahun + filter kategori) |
| Kalender musiman anime + rilis drama | ❌ | Butuh tampilan kalender baru (bulan/minggu/musim) + tanggal tidak diketahui + zona waktu + kesegaran data. **Jangan** memaksa `UpcomingScreen` menampung anime/drama tanpa kontrak tanggal tayang (Agent 03/05/08) |
| Notifikasi kalender | ❌ | Lihat F16 (§2.2) |

### 2.7 Activity — BELUM ADA (F28 + sebagian F02)

| Kebutuhan | Status | Catatan UI |
|---|---|---|
| Riwayat baca (linimasa) | ✅ | `HistoryScreen` (manga saja) |
| Timeline aktivitas unified | ❌ | Baca + tonton + perubahan status + milestone dalam satu linimasa kronologis; privacy-aware (jangan gandakan event dari sync); filter per media-type; state kosong jujur |
| Statistik (F02) | ◐ | `StatsScreen` ada; timeline ≠ statistik — jangan gabung paksa |

### 2.8 Profile + Settings — SEBAGIAN (akun tidak ada; pengaturan lengkap)

| Kebutuhan | Status | Catatan UI |
|---|---|---|
| Pengaturan 5 grup + 9 sub-layar | ✅ | Lihat §1.2.1; `SettingsSearchScreen` ada |
| Profil pengguna | ⛔ | **Tidak ada akun** — kartu "Akun BacaBareng" tidak diadopsi (DECISIONS.md #18). Yang boleh: kartu status cadangan lokal + tombol "Cadangkan" (sudah ada polanya di gelombang 1) |
| Preferensi cepat | ◐ | Toggle cepat (Mode Malam, Wi-Fi saja, Notifikasi) tersebar; belum ada satu tempat "Preferensi Cepat" — kandidat layar More/Settings |
| Profil baca (F05) | ❌ | Preset reader per tipe konten (jangan timpa preferensi global diam-diam) — masuk Settings → Reader, bukan layar baru |
| Tentang / lisensi / bantuan | ✅ | `AboutScreen`, `OpenSourceLicensesScreen`; tautan ke `github.com/Cukurikik/BacaBareng` |

### 2.9 Batasan bottom navigation + opsi struktur

**Batasan keras (M3 R2.1 skill `android`):** Navigation Bar hanya
untuk **3–5** destinasi tingkat atas. Saat ini **5/5 terisi**. M3
melarang >5 item; Navigation Rail (tablet) pun memakai daftar yang
sama. Menambah tab "Anime", "Drama", "Kalender", "Aktivitas" secara
membabi buta = **dilarang**.

**Opsi struktur (arah, bukan keputusan final — diputuskan Stage 6
bersama Agent 00/01/07):**

| Opsi | Struktur | Kelebihan | Kekurangan / risiko |
|---|---|---|---|
| **A — Hub media-type di dalam tab yang ada (rekomendasi awal)** | 5 tab tetap. `LibraryTab` + `BrowseTab` masing-masing punya pemilih media-type (Manga/Anime/Drama) sebagai tab atas/segmen di dalam layar; Kalender + Aktivitas masuk sebagai tujuan dari More / dari header Library (atau satu tujuan "Kalender" di More). | 0 tab baru; pola `TabbedScreen` + `sourcesTab()` sudah ada; reader tidak terganggu; biaya navigasi terkecil. | Discover/Library jadi layar berlapis — risiko membingungkan bila segmennya tidak jelas; perlu riset navigasi Stage 6. |
| **B — Tab per media-type** | Tab bawah: Manga / Anime / Drama / Jelajahi / Lainnya (Update+Riwayat digabung ke dalam Manga? atau dibuang). | Paling jelas per media. | Melanggar batas 5 bila Update/Riwayat dipertahankan; memindahkan Update/Riwayat = merombak alur yang sudah dikenal pengguna; ditolak kecuali owner memerintahkan. |
| **C — Hub "Discover" sebagai pintu masuk anime/drama** | `BrowseTab` menjadi hub Discover: segmen Manga/Anime/Drama + rak katalog per media; Library tetap unified dengan filter media-type. | Discover memang tempat katalog; selaras F26/F30. | BrowseTab sudah 3 tab (Sumber/Ekstensi/Migrasi) — menambah segmen media-type di dalamnya = 2 dimensi tab; perlu desain hati-hati (jangan tab-dalam-tab yang membingungkan). |
| **D — More sebagai hub sekunder** | Kalender, Aktivitas, Statistik, Watchlist tinggal di More (daftar tujuan), bukan tab. | 0 perubahan tab; cocok untuk layar yang jarang dibuka. | Discoverability rendah untuk fitur utama ekspansi (kalender tayang adalah fitur harian); jangan jadikan D satu-satunya jalan ke Anime/Drama. |

**Arah yang diusulkan dokumen ini (untuk diputuskan Stage 6):**
**A + C**: 5 tab tetap; media-type sebagai segmen di dalam
Library (unified, F25) dan Discover/Browse (F11/F19/F26); Kalender
(F13/F21) sebagai tujuan tingkat kedua yang bisa dijangkau dari
More **dan** dari header Discover (bukan tab baru); Aktivitas (F28)
sebagai tab atas di dalam Riwayat/History (riwayat baca + aktivitas
unified) atau tujuan dari More — diputuskan setelah kontrak data
Agent 08 ada. **Apa pun opsinya: jangan tambah tab bawah ke-6.**

**Layar yang TIDAK boleh di-redesign** (diulang tegas): Reader
(§1.10) beserta `ReaderSettingsDialog`; alur pustaka → detail →
baca; alur unduh; alur migrasi sumber; onboarding 7 langkah (hanya
teks yang boleh disesuaikan — lihat §4.3).

---

## 3. Aturan desain yang mengikat ekspansi

Aturan ini mengikat Stage 6–8. Pelanggaran = desain ditolak di review
Agent 10, bukan diperbaiki diam-diam.

### 3.1 Token & komponen

1. **Token Stitch yang dipakai** (gelap; terang mengikuti
   `BacaBarengColorScheme.kt`): primary `#CFBCFF`,
   primaryContainer `#6750A4`, tertiary emas `#E7C365`,
   surface `#141218`, container `#0F0D13` / `#1D1B21` /
   `#211F25` / `#2B292F` / `#36343A`, onSurface `#E7E0E9`,
   onSurfaceVariant `#CBC4D2`, secondary `#D0BCFF`,
   outline `#948E9C` / `#494551`, error `#FFB4AB`.
   **Semua warna lewat `MaterialTheme.colorScheme`** — 0 `Color(0x…)`
   di composable baru (audit: grep `Color(0x` di file baru harus 0
   di luar `presentation/theme/colorscheme/`; pengecualian yang
   dicatat §1.4.5 tetap berlaku).
2. **0 hardcoded color, 0 hardcoded ukuran teks** (semua `sp` lewat
   `MaterialTheme.typography`), 0 hardcoded radius di luar
   `BacaBarengShapes` / `Shapes` M3.
3. Komponen baru **wajib** memakai komponen bersama
   (`presentation-core/.../components/`, `Pill`, `SectionCard`,
   `Badges`, `EmptyScreen`, `LoadingScreen`, `PullRefresh`) sebelum
   membuat komponen baru; komponen baru yang terbukti dipakai ≥3
   layar masuk ke `presentation-core`, bukan diduplikasi per layar
   (skill design-system: "Build 3 instances before extracting").
4. **Tanpa drop shadow** — lapisan tonal + border 1px; radius
   kartu/cover 8–16, chip/badge/tombol pill, sheet/dialog 24;
   spacing 4/8/16/24/32; bilah bawah 80, target sentuh ≥48dp;
   baris daftar min. 56.
5. **Edge-to-edge satu cara**: `Scaffold` `innerPadding` saja
   (skill edge-to-edge §3); jangan tambah `safeDrawingPadding` di
   parent `NavigationSuiteScaffold`; IME: `adjustResize` +
   `fitInside(Ime)` / `imePadding()` — jangan keduanya.
6. **Adaptif**: ambang tablet 720dp yang ada dipertahankan sampai
   diputuskan migrasi `WindowSizeClass`; layar baru wajib punya
   varian ponsel + tablet (Small/Large seperti `MangaScreen`);
   konten tidak melebar penuh di layar lebar (max-width / list-detail
   — nilai pastinya diputuskan Stage 6).

### 3.2 Kejujuran data (DECISIONS.md #18 — mengikat)

1. **0 data palsu.** Yang TIDAK dibuat tanpa data: rating bintang,
   jumlah pembaca, Pilihan Editor, Peringkat Teratas, Rekomendasi,
   Komik Serupa, Komentar, kartu akun/profil. Komponen yang tidak
   punya data **dihapus dari layar**, bukan diisi angka contoh.
2. **State kosong yang jujur.** Kartu/rak disembunyikan bila datanya
   belum ada (contoh yang sudah benar: hero "Lanjut Baca" sembunyi
   bila belum ada yang dibaca; seksi "Terakhir Digunakan" sembunyi
   bila kosong; kartu progres sembunyi bila `readCount == 0`).
   Jangan tampilkan "94%" / "Hal. 12/42" / "1,8 Jt Pembaca" karangan.
3. **Progres hanya dari data yang ada.** Progres baca = rasio chapter
   (`readCount / totalChapters`); progres halaman per judul **belum
   ada** datanya — layar baru tidak boleh menampilkan persen halaman
   sampai data-layer-nya ada (Agent 08).
4. **Anime/drama jujur soal batasnya.** Katalog + detail + daftar
   episode saja; **tidak ada pemutar video** — jangan tampilkan
   tombol play; di detail episode tampilkan penjelasan singkat bahwa
   pemutaran belum didukung. AsuraScans tetap "detail & baca belum
   terverifikasi" bila belum terverifikasi di perangkat.
5. **Badge NEW/UP hanya dari data sumber** (chapter/episode baru),
   bukan angka sosial. Label studio/sumber per kartu hanya bila
   datanya memang ada.
6. **Tanggal tidak diketahui = tampil sebagai "tanggal belum
   diketahui"**, bukan tanggal karangan; jadwal tayang menampilkan
   zona waktu + kesegaran data ("jadwal bisa berubah").

### 3.3 Aksesibilitas (mengikat layar baru)

1. Kontras teks ≥4,5:1, non-teks ≥3:1 (R6.7) — **diukur** per layar
   baru (bukan diasumsikan dari token); warna bukan satu-satunya
   penanda informasi (R6.8: pasangkan ikon/teks).
2. `contentDescription` bermakna aksi ("Tambah ke favorit", bukan
   "ikon hati") di semua elemen interaktif; `null` hanya untuk
   dekoratif murni (R6.1–R6.2).
3. `mergeDescendants = true` untuk kartu/baris daftar (satu unit
   fokus TalkBack); `customActions` untuk aksi geser/tekan-lama
   (R6.3–R6.4).
4. Touch target ≥48×48dp (R6.5–R6.6); tidak ada elemen interaktif di
   zona gesture sistem (R7.1–R7.2); semua aksi gesture punya
   alternatif non-gesture (R7.4); swipe-to-dismiss harus bisa
   di-undo (R7.3).
5. Uji font skala 200% tanpa teks terpotong/tumpang tindih (R4.4);
   traversal fokus mengikuti urutan baca; dialog hanya untuk
   keputusan kritis (R5.11–R5.13); snackbar untuk umpan balik
   non-kritis (R5.14–R5.16).
6. RTL: padding start/end lewat `LocalLayoutDirection`; ikon
   berarah memakai varian `AutoMirrored`.

### 3.4 Lokalisasi (mengikat layar baru)

1. String baru: **base Indonesia dulu, Inggris sebagai terjemahan** —
   keduanya mendarat di commit yang sama (pelajaran audit gelombang 1:
   12 string baru tanpa en).
2. Jangan hardcode teks pengguna di composable; jangan hardcode format
   tanggal/angka — pakai format lokal + zona waktu yang benar.
3. Status (tonton/baca, musim, episode) memakai string yang sama di
   semua layar; nama media-type konsisten (Manga/Anime/Drama).
4. 68 locale upstream **tidak** diterjemahkan dalam ekspansi ini
   (DECISIONS.md B.6 — butuh keputusan owner/Weblate); string baru
   cukup base + en.

### 3.5 Font

Plus Jakarta Sans (judul/headline/header seksi) + Inter
(isi/label/metadata/chapter) **belum ada sebagai resource** (§1.4.2).
Sebelum layar anime/drama digambar, Stage 6 harus: (a) memutuskan
sumber font (Google Fonts, OFL — catat di layar lisensi),
(b) mengukur dampak ukuran APK, (c) memasang sebagai `FontFamily` di
tema (bukan per layar). Sampai font mendarat, layar baru memakai
tipografi sistem yang sama dengan layar yang ada — jangan pakai font
sementara per layar.

---

## 4. Rencana kerja Stage 6

### 4.1 Urutan layar yang dirancang dulu

Urutan mengikuti dependensi data (bukan keinginan visual): katalog →
detail → progres → kalender → unified. Jangan menggambar rekomendasi/
peringkat sebelum provider diputuskan Agent 09.

| Urutan | Layar | Bergantung pada | F | Catatan |
|---|---|---|---|---|
| 1 | **Katalog anime** (browse + cari + filter musim/genre/studio) | Agent 03 (kontrak katalog) + Agent 09 (provider) | F11 | Stitch baru (lihat §4.2); pola `BrowseSourceScreen` dipakai ulang |
| 2 | **Detail anime** (header musim/studio, daftar episode + spesial, status tonton) | Agent 04 (episode/progres) + Agent 08 (model) | F11/F14/F15 | Jangan meniru `MangaScreen` mentah — kontrak episode dulu |
| 3 | **Katalog drama + detail drama** | Agent 05 (TMDB dkk.) | F19/F20/F24 | Pola sama dengan 1–2 + season-picker + filter negara |
| 4 | **Kalender (anime musiman + rilis drama)** | Agent 03/05/06 (tanggal tayang) | F13/F21 | Perluas pola `UpcomingScreen`, jangan tempel paksa |
| 5 | **Pustaka unified + filter media-type** | Agent 07 (agregasi presentasi) + Agent 08 | F25/F08/F03 | Satu `LibraryTab` + segmen media-type (opsi A §2.9); rak per media |
| 6 | **Pencarian universal** | Agent 07 + Agent 09 | F26/F30 | Audit `GlobalSearchScreen` dulu (debounce/cancel/paging/dedup — tidak terverifikasi) |
| 7 | **Aktivitas unified + statistik** | Agent 07/02 | F28/F02 | Tab atas di Riwayat atau tujuan More (diputuskan saat desain) |
| 8 | **Watchlist + tracker hub anime** | Agent 04 | F12/F15/F22 | Pakai ulang `SettingsTrackingScreen` + `TrackInfoDialogRoute` |
| 9 | **Widget (F29) + notifikasi tayang (F16)** | Agent 07/04/06 | F29/F16 | Terakhir — butuh semua kontrak di atas stabil |
| — | Rekomendasi (F01/F17/F27), peringkat, "Komik Serupa" | — | — | **Tidak digambar** sampai ada data/provider (⛔ §3.2) |

### 4.2 Kebutuhan Stitch baru

Proyek Stitch yang ada: "BacaBareng Manga Library"
(ID `12997272707383944573`, 23 layar, tema gelap "Malam Membaca").
Layar baru **wajib** dibuat di proyek yang sama (atau proyek Stitch
baru yang dicatat di sini) dengan token yang sama — jangan buat
proyek Stitch dengan tema berbeda.

| # | Layar Stitch baru | Isi (satu prompt = satu layar; skill `stitch-ui`) | Padanan Compose |
|---|---|---|---|
| S1 | Katalog anime | Grid + chip filter musim/genre/studio; kartu anime (cover 2:3, judul, studio, musim, status tayang, jumlah episode — **tanpa rating/jumlah penonton**) | Layar katalog anime baru |
| S2 | Detail anime | Header (cover, judul, studio, musim, status), kartu progres tonton, daftar episode + badge spesial, tombol status watchlist | Layar detail anime baru |
| S3 | Katalog drama | Seperti S1 + filter negara (K/J/C/Thai) + tipe | Layar katalog drama baru |
| S4 | Detail drama | Seperti S2 + season-picker + progres per musim | Layar detail drama baru |
| S5 | Kalender tayang | Tampilan bulan/minggu/musim; kartu tayangan hari ini; penanda "tanggal belum diketahui" | Layar kalender baru |
| S6 | Pustaka unified | Segmen media-type (Manga/Anime/Drama) + rak per media + hero "Lanjut Tonton" | `LibraryTab` (perluasan) |
| S7 | Aktivitas | Linimasa kronologis (baca/tonton/status) + filter media-type + state kosong jujur | Layar aktivitas baru / tab atas Riwayat |
| S8 | Pencarian universal | Bilah cari + filter media-type + hasil per media + state partial (satu provider gagal) | `GlobalSearchScreen` (perluasan) |

Aturan Stitch (skill `stitch-ui` + `design-md`): satu prompt satu
layar; model cepat (`GEMINI_3_FLASH`) untuk iterasi, model kualitas
(`GEMINI_3_PRO`) untuk varian final; tunjukkan layar sebelum iterasi;
catat project ID + screen ID + model + prompt tiap layar; output
Stitch adalah prototipe — **jangan disalin mentah ke Compose**,
jangan dijalankan di browser sebagai referensi perilaku.
Varian yang sudah ada dan **tidak perlu** dibuat ulang: 7 layar utama
gelombang 1 (§5 DESIGN-STITCH) — pakai sebagai referensi langsung.

### 4.3 Perubahan kecil yang ikut Stage 6 (bukan layar baru)

- **Onboarding:** ubah teks `WelcomeStep` ("Baca komik, anime, dan
  drama…") bila belum menyebut ketiganya — cek isi saat ini dulu;
  `SourcesStep` tetap (sumber favorit mencakup Anoboy/Jucelebrity);
  **jangan tambah langkah ke-8** tanpa keputusan Stage 6.
- **More/Settings:** tambah jalan ke Kalender + Aktivitas (opsi A/D
  §2.9); tambah grup/tujuan Watchlist bila diputuskan; kartu
  ringkasan penyimpanan tetap (pola gelombang 1).
- **Hardcode §1.4.5:** bersihkan 4 hardcode (placeholder cover,
  scrim grid, tint tracker hijau) saat layar terkait disentuh.
- **Font:** pasang Plus Jakarta Sans + Inter (lihat §3.5).
- **String:** semua string baru base + en di commit yang sama.

### 4.4 Bukti screenshot / emulator (evidence)

Stage 0 ini **tidak punya** bukti runtime (Gradle lokal diblokir;
tidak ada device/emulator di tangan Agent 10 — sama seperti batas
yang dicatat UI-UX-AUDIT §8). Stage 6 **wajib** melampirkan:

1. Screenshot per layar baru di **ponsel (compact)** + **tablet
   (≥720dp, rail + varian Large)** — dari emulator/device, bukan
   dari Stitch (Stitch hanya prototipe).
2. Screenshot tiap state: loading / empty / error / offline /
   partial / permission-denied — minimal untuk katalog, detail,
   kalender, pencarian.
3. Screenshot font skala 200% + TalkBack traversal (rekaman/urutan
   fokus) untuk 1 alur penuh (katalog → detail → tandai tonton).
4. Perintah verifikasi yang dijalankan + hasilnya
   (`./gradlew check` / CI run — sesuai AGENTS.md repo; bila lokal
   terblokir, CI adalah mesin verifikasi, dilaporkan jujur seperti
   DECISIONS.md #20).
5. Kontras terukur per layar baru (nilai rasio, bukan klaim).

**Tidak ada** klaim "sudah diuji di device" tanpa butir 1–5 di atas.

### 4.5 Definisi selesai Stage 6 (UI/UX)

- [ ] Layar urutan 1–8 (§4.1) digambar di Stitch (S1–S8) + dipetakan
      ke file Compose yang akan diubah/dibuat (nama file + modul).
- [ ] Keputusan struktur navigasi (§2.9, opsi A/B/C/D) diputuskan
      bersama Agent 00/01/07 dan dicatat di DECISIONS.md.
- [ ] Taksonomi state (loading/empty/error/offline/partial/
      permission-denied) didefinisikan dan dipakai semua layar baru;
      celah `State.Error` di `MangaScreen` sudah dicek Agent 01.
- [ ] Font Plus Jakarta Sans + Inter mendarat (atau diputuskan
      tertunda oleh owner dengan alasan tercatat).
- [ ] Checklist a11y §3.3 + l10n §3.4 terpenuhi per layar baru;
      kontras terukur; uji font 200% lolos.
- [ ] 0 komponen §3.2 (rating/pembaca/editorial/peringkat/
      rekomendasi/serupa/komentar/akun) muncul di layar baru.
- [ ] Bukti §4.4 lengkap; `./gradlew check` hijau (atau CI hijau
      bila lokal terblokir, dilaporkan jujur).
- [ ] Dokumen ini diperbarui dari "baseline + rencana awal" menjadi
      "rencana final Stage 6" (atau diganti dokumen final Stage 6
      yang merujuk ke sini).

### 4.6 Keputusan owner yang masih terbuka (jangan diasumsikan)

1. Struktur navigasi: opsi A/B/C/D (§2.9) — rekomendasi awal A+C.
2. Font: sumber + dampak ukuran APK (DECISIONS.md #22 butir 8).
3. Tab kelima More vs Pengaturan langsung (OVERHAUL §8.2 butir 4)
   — masih terbuka sejak gelombang 1.
4. Progres halaman per judul (gelombang 2) — apakah dikerjakan atau
   layar tampil tanpa persen progres untuk seterusnya.
5. Rak pustaka/update (gelombang 2) — apakah dikerjakan.
6. Weblate 68 locale (DECISIONS.md B.6) — tidak menghalangi Stage 6
   (string baru cukup base + en).

---

## Lampiran A — Indeks file yang diverifikasi ronde ini

Navigasi: `app/src/main/java/com/bacabareng/app/ui/home/HomeScreen.kt`,
`core/navigation/src/main/kotlin/bacabareng/core/navigation/AppRoutes.kt`,
`app/src/main/java/bacabareng/core/navigation/AppNavGraph.kt`,
`app/src/main/java/com/bacabareng/app/ui/main/MainActivity.kt`,
`app/src/main/java/com/bacabareng/app/ui/reader/ReaderActivity.kt`.

Layar: `presentation/library/components/` (12 file),
`presentation/manga/MangaScreen.kt` + `presentation/manga/components/`
(19 file), `presentation/updates/UpdatesScreen.kt`,
`presentation/history/HistoryScreen.kt`,
`presentation/browse/` (9 file + components),
`app/src/main/java/bacabareng/feature/upcoming/UpcomingScreen.kt`,
`presentation/more/MoreScreen.kt`,
`presentation/more/settings/screen/SettingsMainScreen.kt` (+ 9 sub-layar),
`presentation/more/onboarding/` (7 langkah),
`presentation-widget/src/main/java/bacabareng/presentation/widget/`.

Tema: `presentation/theme/BacaBarengTheme.kt`,
`presentation/theme/colorscheme/BacaBarengColorScheme.kt`,
`presentation/theme/BacaBarengTypography.kt`,
`presentation/theme/BacaBarengShapes.kt`,
`presentation-core/src/main/java/bacabareng/presentation/core/components/`,
`presentation-core/src/main/java/bacabareng/presentation/core/screens/`,
`presentation-core/src/main/java/bacabareng/presentation/core/util/WindowSize.kt`,
`app/src/main/java/com/bacabareng/presentation/util/ExceptionFormatter.kt`.

Data terkait UI: `app/src/main/java/com/bacabareng/app/source/bundled/BundledSources.kt`,
`AnoboySource.kt`, `JucelebritySource.kt`,
`app/src/main/java/com/bacabareng/app/data/track/` (AniList, Kitsu,
MAL, Shikimori, Bangumi, MangaUpdates, Comick, Hikka, Kavita, Komga,
Suwayomi, MangaBaka).

Lokalisasi: `i18n/src/commonMain/moko-resources/base/strings.xml`
(1.015 string), `i18n/src/commonMain/moko-resources/en/strings.xml`
(971 string), 70 direktori locale.

## Lampiran B — Yang dinyatakan "tidak terverifikasi" (jangan diklaim)

- Rasio kontras token (belum pernah diukur).
- Audit TalkBack / traversal fokus / `customActions` per layar.
- Uji font skala 200%; uji RTL menyeluruh.
- Apakah `contentDescription = null` (77 pemakaian) semuanya memang
  dekoratif.
- State error `MangaScreen` (tidak ada `State.Error`) — bagaimana gagal
  muat detail ditampilkan.
- State loading/empty/error `GlobalSearchScreen` (grep tidak menemukan
  `EmptyScreen`/`LoadingScreen` di file itu).
- Cakupan `StatsScreen` vs F02 (Reading Statistics).
- Bentuk UI gagal muat ekstensi; gagal onboarding (pilih sumber/izin).
- Deep link / App Link per konten; dukungan foldable/hinge; max-width
  konten di layar lebar.
- Runtime di device/emulator untuk layar mana pun (Stage 0, tanpa
  Gradle/device).
