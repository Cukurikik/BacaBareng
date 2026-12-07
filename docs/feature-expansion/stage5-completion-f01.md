# Stage 5 completion — F01 Smart Discovery (local-first)

- **Agen:** Agent 02. **Koordinator:** Agent 00 Stage 5.
- **Tanggal:** 2026-12-07 ~21:10 WIB.
- **Varian:** LOCAL-FIRST saja. Bagian provider DITAHAN (lihat §6).
- **Commit:** `816e96d4a9` (domain) + `cfe8da135e` (wiring app). Tidak ada push.
  Perintah owner: `00-executive-plan.md` dan `CHANGELOG.md` tidak disentuh —
  entri CHANGELOG ada sebagai teks di §7 dokumen ini.

## 1. Temuan awal dari disk (sebelum membangun)

- **Tidak ada section Discover.** 0 hit `recommend|discover|similar` di
  `app/src/main`, `domain/src`, `data/src` (di luar util umum). Browse hanya
  per-sumber: `getPopularManga` / `getLatestUpdates` / `getSearchManga` di
  `source-api/.../CatalogueSource.kt`; tidak ada agregasi lintas sumber,
  tidak ada skor, tidak ada pemakaian `history`/`genre` untuk rekomendasi.
- **Rute:** tidak ada rute Discover. 5 tab bawah tetap (Pustaka/Update/
  Riwayat/Jelajahi/Lainnya) — Discover masuk sebagai tujuan tingkat kedua
  dari tab Jelajahi, bukan tab ke-6 (sesuai `03-ecosystem-architecture.md`
  §10). Rute baru: `DiscoverRoute` (data object) di `AppRoutes.kt`.
- **History:** `history.sq` punya `read_duration` + `read_at` per chapter;
  `HistoryRepository.getHistoryByMangaIds` sudah ada dan dipakai apa adanya.
- **Genre:** dua sumber, keduanya dipakai apa adanya dari `Manga.genre`
  (`remote_genre`): daftar mentah per judul. Tabel normalisasi
  `manga_genre` (v24, backfill idempotent dari `remote_genre`) sudah ada di
  skema, tapi scorer tidak membutuhkannya — pencocokan genre dilakukan
  app-side atas `Manga.genre`, tanpa query baru, tanpa migrasi.
- **Content warning:** `SourcePreferences.enabledContentWarnings`
  (default SAFE+MIXED+NSFW). `AndroidSourceManager` + `ExtensionLoader`
  memfilter sumber berdasarkan toggle ini saat load. **Koreksi
  (fix round Agent 12, B1 — klaim lama di bawah ini SALAH dan sudah
  diperbaiki, lihat §9):** daftar sumber TIDAK dibaca ulang tiap
  pemanggilan — sumber bundled hanya disaring ulang saat
  `loadedExtensionsFlow` mengemis, dan perubahan toggle saja tidak
  memicu emisi itu (map ekstensi yang sama secara struktural tidak
  mengemis di `StateFlow`), jadi sumber bundled NSFW yang sudah
  terdaftar tetap ada di `getSources()` sampai aplikasi dibuka ulang.
  Yang berlaku sekarang: interactor memeriksa toggle yang sedang
  berlaku pada tiap pemanggilan (lihat §2), sehingga judul dari
  sumber yang sedang tidak diizinkan tidak pernah direkomendasikan
  meski daftarnya basi dalam satu sesi.

## 2. Yang dibangun

### Domain — `domain/recommendation/` (sesuai 03 §13)

- `model/DiscoverRecommendation.kt` — `DiscoverRecommendation(manga, score,
  reasons)` (alasan wajib non-kosong, ditegakkan `require`), `DiscoverReason`
  (`GenreMatch(seedTitle, sharedGenres)` / `PopularFallback(sourceName)`),
  `DiscoverResult` (`Disabled` / `Empty` / `Populated(recommendations,
  fallback)`).
- `DiscoverScorer.kt` — scorer murni (pure object, tanpa repository,
  tanpa jaringan, tanpa state tersimpan). Aturan:
  - Seed = judul dengan total `history.read_duration` > 0. Bobot seed =
    pangsa durasi baca total, dikali 1,5 bila seri seed berstatus
    `SManga.COMPLETED` (seri selesai yang menghabiskan waktu = sinyal
    selera lebih kuat).
  - Skor kandidat = jumlah atas seed dari
    `bobotSeed * genreSama / jumlahGenreSeed`. Seed tidak pernah
    direkomendasikan kembali; kandidat tanpa genre sama bernilai 0 dan
    dibuang; kandidat tanpa genre dibuang.
  - Genre dicocokkan case-insensitive setelah trim, tapi TIDAK
    dinormalisasi antar sumber: "Action" vs "Aksi" tidak cocok. Alasan
    memakai ejaan genre dari kandidat.
  - Urutan deterministik: skor turun, lalu judul naik (case-insensitive);
    maksimal 10; maksimal 2 alasan per rekomendasi (kontribusi terbaik).
  - Fallback: judul cached terbaru per sumber (maksimal 3 per sumber),
    diurutkan `lastUpdate` turun — ini peringkat **resensi**, bukan
    popularitas, karena tidak ada data popularitas lokal.
- `interactor/GetDiscoverRecommendations.kt` — `await(enabled, limit,
  enabledContentWarnings)`:
  baca favorit + judul terbaca-di-luar-pustaka (`getReadMangaNotInLibrary`),
  saring ke sumber yang diizinkan, hitung seed dari history, skor; bila
  skor kosong (riwayat kosong atau tidak ada genre cocok), fallback
  per-sumber atas pool minus seed. "Diizinkan" di sini berarti dua
  syarat sekaligus: sumber tercantum di
  `SourceRepository.getSources()` DAN peringatan kontennya — dibaca
  langsung dari `SourceContentWarnings` pada tiap pemanggilan —
  termasuk dalam `enabledContentWarnings` yang diteruskan pemanggil;
  id sumber yang tidak ada di peta peringatan dianggap tidak
  diizinkan. Tidak pernah memanggil
  `SourceRepository.getPopular`/`search`/`getLatest`, tidak pernah menulis
  `manga`/`favorite`; skor dihitung ulang tiap pemanggilan.
- `domain/source/service/SourceContentWarnings.kt` — antarmuka domain
  untuk peta `id sumber → ContentWarning` yang dibaca langsung tiap
  pemanggilan (lihat §9 mengapa antarmuka ini yang dipakai, bukan
  field di model `Source`).
- `DiscoverScorer.kt` — entri genre blank (`""` / `"  "`) dibuang
  sebelum pencocokan (fix round N1): tanpa itu `""` cocok dengan
  `""` dan menghasilkan alasan "Genre sama: " yang kosong.

### Wiring app

- `SourcePreferences.discoverEnabled` (boolean, default true, key
  `pref_discover_enabled`) — opt-out.
- `AppRoutes.kt`: `DiscoverRoute`; `AppNavGraph.kt`: `entry<DiscoverRoute>`.
- `app/ui/discover/DiscoverViewModel.kt` + `DiscoverScreen.kt` (wrapper
  tipis) dan `presentation/discover/DiscoverScreen.kt`: state Loading /
  Disabled / Empty / Success; tiap baris menampilkan judul + ≥1 alasan
  ("Karena kamu membaca X" + "Genre sama: …" / "Baru diperbarui di …");
  saat fallback tampil catatan bahwa ini judul baru diperbarui per sumber,
  bukan peringkat popularitas; tombol "Matikan Discover" di bawah daftar
  dan "Nyalakan Discover" saat dimatikan. ViewModel meneruskan nilai
  `enabledContentWarnings` yang baru dibacanya ke interactor pada tiap
  pemanggilan (fix round B1).
- `app/source/AppSourceContentWarnings.kt` — implementasi
  `SourceContentWarnings`: peringatan sumber bundled dari
  `BundledSources` (mis. KomikDewasa/Mangatoon = NSFW, Jucelebrity/
  LsScanlation = MIXED), peringatan sumber ekstensi dari ekstensi yang
  sedang dimuat, `LocalSource` selalu SAFE.
- Titik masuk: aksi Explore di tab Sumber (Browse) → `DiscoverRoute()`.
  Bukan tab baru.
- `SettingsBrowseScreen.kt`: grup "Discover" dengan switch
  `pref_discover_enabled` (judul + ringkasan "dihitung di perangkat").
- String ID+EN: 11 kunci `discover*` / `pref_discover_enabled*` di
  `i18n/.../base/strings.xml` dan `en/strings.xml` (paritas penuh).

### Yang TIDAK dibangun (sengaja)

- Tanpa migrasi `.sqm`, tanpa tabel baru, tanpa modul Gradle baru.
- Tanpa provider/metadata (TMDB/MangaBaka), tanpa scraping/endpoint tidak
  resmi, tanpa ML server-side, tanpa "Pilihan Editor", tanpa rating/jumlah
  pembaca (tidak ada datanya — DECISIONS #18).
- F02/F08 tidak disentuh; SEC-01 dibiarkan; kontrak frozen tidak diubah.

## 3. Kriteria penerimaan gap-doc F01

| # | Kriteria | Hasil | Bukti |
|---|---|---|---|
| (1) | Section Discover menampilkan ≥1 alasan per rekomendasi | TERPENUHI | `DiscoverRecommendation` menegakkan `reasons.isNotEmpty()`; `DiscoverScorerTest` ("every recommendation carries at least one reason naming the seed"); layar merender tiap alasan sebagai baris teks |
| (2) | Riwayat kosong → fallback populer per sumber, bukan layar kosong | TERPENUHI DENGAN CATATAN | `GetDiscoverRecommendationsTest` ("no history falls back to per-source picks" + "no genre overlap … falls back"); CATATAN: "populer" di sini = judul cached terbaru per sumber (resensi), bukan peringkat popularitas — tidak ada data popularitas lokal; layar + dokumen ini menyatakan batas itu secara eksplisit |
| (3) | Toggle matikan menghilangkan section | TERPENUHI | `GetDiscoverRecommendationsTest` ("opt-out returns Disabled even with data"); `DiscoverViewModel.setEnabled(false)` → state Disabled; switch di Pengaturan > Jelajahi + tombol di layar Discover |
| (4) | Tidak ada request jaringan baru saat mode lokal | TERPENUHI | Interactor hanya memanggil `MangaRepository`/`HistoryRepository`/`SourceRepository.getSources()`; `FakeSourceRepository` melempar di `getPopular`/`search`/`getLatest` dan kedua jalur test tetap lolos (`GetDiscoverRecommendationsTest`, "local mode makes no source network request") |

## 4. Bukti eksekusi lokal

- Harness baru `~/workspace/f01-harness/build.sh` (salinan
  `f15-harness/build.sh`, diadaptasi untuk slice rekomendasi; harness F15
  tidak diubah): kotlinc 2.5.0 + JUnit 5, tanpa Gradle, tanpa jaringan.
- **25/25 test lolos** (`DiscoverScorerTest` 11 + `GetDiscoverRecommendationsTest`
  14), terakhir sesudah fix round: `25 tests successful, 0 tests failed`.
  Semua test memakai `runTest`; tidak ada `runBlocking`.
- `@Test` di `domain/src/test` + `app/src/test`: 381 sebelum kerja ini
  (diukur 2026-12-07 ~20:59 WIB) → **439** sesudahnya; 17 di antaranya
  adalah F01 (9+8); sisanya dari agen lain yang mendarat bersamaan di
  cabang yang sama (Stage 6 Batch 3 dkk.). Fix round ini menambah **+8**
  test F01 (6 interactor B1 + 2 scorer N1) → slice F01 menjadi **25**;
  hitungan repo-wide saat dokumen ini diperbarui: **543** (sisanya dari
  agen paralel lain).
- ktlint 1.8.0: **0 temuan** pada semua file yang diubah/dibuat (domain +
  wiring). Satu temuan import-ordering sempat muncul dan diperbaiki via
  `--format`.
- Secret-grep pada diff: **0** (pola api-key/secret/password/token/bearer).
- Gradle lokal tidak dicoba (BLOKIR permanen, DECISIONS #20).

## 5. Yang hanya bisa dibuktikan CI

- Kompilasi Gradle seluruh app: wiring Compose (`DiscoverScreen`,
  `DiscoverViewModel`, `AppNavGraph`, `SourcesTab`, `SettingsBrowseScreen`),
  injeksi Metro (`@Inject`/`@ViewModelKey` pada ViewModel + interactor),
  dan generasi `MR.strings.*` dari kunci XML baru.
- Binding Metro `SourceContentWarnings → AppSourceContentWarnings`
  (fix round B1) + kompilasi `AppSourceContentWarnings` sendiri:
  tidak ada satu pun yang bisa dikompilasi harness (modul app butuh
  Android/Gradle) — hanya CI yang membuktikannya.
- Label fallback yang diganti namanya (fix round M1,
  `discover_reason_popular` → "Baru diperbarui di …") juga hanya
  terbukti lewat generasi `MR.strings.*` di CI.
- Full suite unit test + `spotlessCheck`/`check` di CI.
- Runtime di perangkat/emulator: tampilan Discover, navigasi dari tab
  Sumber, toggle di Pengaturan, cover manga di baris rekomendasi.

## 6. Yang tetap diblokir (bagian provider) + syaratnya

- Peringkat popularitas sebenarnya, rekomendasi lintas katalog (judul yang
  belum pernah ada di perangkat), metadata genre/tag yang konsisten antar
  sumber, dan relasi/rekomendasi provider (AniList/MAL) — semuanya butuh
  bagian provider F01: kredensial TMDB/MangaBaka + riset/keputusan Agent 09
  (provider resmi, ToS, lisensi) + F10 (metadata enrichment). Tanpa itu,
  rekomendasi hanya atas judul yang sudah ada di perangkat (pustaka +
  judul terbaca-di-luar-pustaka) dan genre tidak ternormalisasi antar
  sumber — didokumentasikan, tidak diklaim lengkap.
- Genre antar sumber tidak ternormalisasi ("Action" vs "Aksi" tidak cocok);
  bila F08/F01 butuh filter genre SQL, itu pekerjaan Stage 3 lanjutan
  (`media_genre`), bukan bagian ini.

## 7. Entri CHANGELOG (teks saja — jangan tempel langsung tanpa koordinasi)

> Tambahkan Discover di Jelajahi: rekomendasi bacaan berikutnya berdasarkan
> riwayat bacamu, lengkap dengan alasannya ("Karena kamu membaca …"). Kalau
> belum ada riwayat, Discover menampilkan judul yang baru diperbarui dari
> tiap sumber. Semua dihitung di perangkat, tanpa mengirim riwayat ke mana
> pun. Discover bisa dimatikan dari Pengaturan > Jelajahi. Kalau peringatan
> konten dewasa dimatikan, Discover langsung berhenti menyarankan judul
> dari sumber dewasa, tanpa menunggu aplikasi dibuka ulang.

## 9. Fix round atas review Agent 12 (2026-12-07 ~22:00 WIB)

- **B1 — BLOCKER, TERTUTUP.** Bukti reviewer benar: filter bundled di
  `AndroidSourceManager.kt:61-65` hanya jalan saat `loadedExtensionsFlow`
  mengemis; `ExtensionManager.kt:166` menugaskan map yang equal secara
  struktural bila set ekstensi tidak berubah, jadi `StateFlow` tidak
  mengemis dan toggle-off saja tidak memicu reload. Perbaikan yang
  dipilih: saring di interactor (bukan muat-ulang daftar — lihat alasan
  di bawah), 2 commit: `2b184183d6` (domain: antarmuka
  `SourceContentWarnings` + filter di interactor + 6 test) +
  `a2fed5d82e` (wiring app: `AppSourceContentWarnings` +
  ViewModel meneruskan toggle). Disiplin fix-#4: 6 test baru ditulis
  dulu — 5 di antaranya MERAH sebelum perbaikan (judul NSFW/MIXED
  tetap direkomendasikan saat toggle mati, termasuk jalur fallback
  dan seed dari sumber yang tidak diizinkan), lalu HIJAU sesudahnya
  (23/23). Klaim §1 yang salah sudah dikoreksi di atas.
  - *Mengapa antarmuka, bukan field `contentWarning` di model domain
    `Source`?* Pemetaan produksinya tidak mungkin: `SourceRepositoryImpl`
    (modul data) tidak bisa melihat `BundledHttpSource` (modul app),
    dan `Source` level-app tidak punya peringatan yang seragam —
    peringatan ekstensi hanya ada di metadata manifest APK. Field di
    model domain akan membuat test harness lolos sementara produksi
    tetap bocor (semua sumber terpetakan SAFE). Pengetahuan peringatan
    itu hidup di modul app (`BundledSources` + `ExtensionManager`),
    jadi interactor membacanya lewat antarmuka domain yang
    diimplementasikan di app.
  - *Mengapa bukan muat-ulang daftar di `AndroidSourceManager`?*
    Itu memperbaiki akar basi daftar untuk SEMUA konsumen (Browse
    dkk.), tapi berada di modul app — tidak bisa dibuktikan lokal
    sama sekali (Gradle BLOKIR, harness hanya slice domain). Di luar
    lingkup F01; dicatat sebagai tindak lanjut koordinator, bukan
    dikerjakan di sini.
  - Batas yang diketahui: sumber ekstensi yang sedang dimuat sudah
    lolos filter load-time (dan `ExtensionManager` memuat ulang saat
    toggle berubah), jadi pemetaan SAFE-nya konsisten; bila pengguna
    mematikan `applyContentWarningsToInstalled`, ekstensi terpasang
    memang sengaja mengabaikan toggle — Discover mengikuti kebijakan
    yang sama dengan seluruh aplikasi.
- **M1 — TERTUTUP.** `967a6c7aec`: `discover_reason_popular` ID
  "Populer di %1$s" → "Baru diperbarui di %1$s", EN "Popular on %1$s"
  → "Recently updated on %1$s". Hanya 2 baris itu; `strings.xml`
  terakhir disentuh commit F01 sendiri (`cfe8da135e`), tidak ada agen
  lain yang menyentuhnya — pengecualian larangan strings.xml berlaku.
  Generasi `MR.strings.*` hanya bisa dibuktikan CI.
- **N1 — TERTUTUP.** `f64552cfca`: entri genre blank dibuang sebelum
  pencocokan di scorer (seed + kandidat). 2 test baru MERAH dulu lalu
  HIJAU (25/25).
- **N2 — DICATAT SEBAGAI BATAS, BUKAN KEGAGALAN.** Tidak ada
  `contentDescription` eksplisit pada baris/cover Discover — teks
  judul + alasan tetap terbaca screen reader. Tidak dikejar di fix
  round ini.

## 8. Catatan paralelisme (cabang lokal yang sama)

- Selama kerja ini HEAD bergerak beberapa kali karena Stage 6 Batch 3
  (F13) dan agen lain mendarat di cabang yang sama (mis. `f3a09c0bfa`,
  `9bf16cbc3e`, `3530a0db6d`); `git log --oneline -3` dicek sebelum tiap
  commit; tidak ada file yang sama disentuh kedua pihak pada commit F01
  (`AppRoutes.kt`/`AppNavGraph.kt` terakhir disentuh Batch 3 sebelum kerja
  ini dimulai, tidak bersamaan).
- Insiden: commit pertama (`134b3e41e8`) sempat menyapu 8 file staged milik
  agen lain (SyncOutbox F07) karena `git commit` mengikutkan seluruh index
  — commit itu dibatalkan (`reset --soft`), file lain di-unstage (isi tetap
  di worktree), dan commit diulang bersih sebagai `816e96d4a9` (hanya 5
  file F01). Pelajaran: di checkout bersama, selalu `git add` jalur
  eksplisit dan periksa `git diff --cached --name-only` sebelum commit.
- File lain yang sedang dikerjakan agen lain di worktree (antara lain
  `SyncBindings.kt`, `MetadataProviderRegistry.kt`, `tmdb/`, F07 sync,
  F10) tidak disentuh.
