# 00-baseline — Baseline Repo & QA (Stage 0)

> **Agent 12 — Test Engineering & QA Baseline, BacaBareng 30-Feature Expansion.**
> **Status:** riset saja (Stage 0). **Tidak ada kode produksi diubah, tidak ada
> commit/push, tidak ada test dieksekusi di stage ini.**
> **Tanggal:** 2026-12-06 ~21:09 WIB (perintah GAS owner 21:08 WIB).
> **Dokumen ini adalah milik eksklusif Agent 12** dan menjadi dasar
> `docs/feature-expansion/08-test-plan-and-results.md` (Stage 10).

## Cara membaca dokumen ini

- Semua angka dihitung ulang dari disk dengan
  `grep -rI --exclude-dir=.git` (bukan `rg` — preseden `rg` macet ±52 menit,
  DECISIONS.md §C; bukan klaim lama yang dipercaya begitu saja).
- Angka CI (run 47652867675, run 13, run 12) **tidak di-query ulang secara
  live di stage ini**: `gh` CLI di VM ini tidak terautentikasi
  (`gh auth login` belum dilakukan) dan konektor GitHub MCP tidak menyediakan
  tool Actions run/log. Angka-angka itu diambil dari `docs/UI-UX-AUDIT.md` §7–§9
  (ditulis dari CI pada saat itu) + brief koordinator + MEMORY. Lihat §4.2.
- **"Test" di dokumen ini = metode test di disk** (`@Test` / `@ParameterizedTest`),
  kecuali dinyatakan lain sebagai "invocation" (eksekusi, termasuk ekspansi
  kasus parameter).

---

## 1. Baseline repo

### 1.1 Git: branch, commit, status

| Item | Nilai (terverifikasi dari disk, 2026-12-06 ~21:09 WIB) |
|---|---|
| Branch lokal | `main` |
| HEAD lokal | `0c8c9c8126` — "Fix UI/UX overhaul compile errors" |
| Remote HEAD | `93c91c182fdf35114b8ccd8317aaad21344a1d98` (`git ls-remote origin HEAD`) |
| Remote | `origin` → `https://github.com/Cukurikik/BacaBareng.git` (fetch + push) |
| `git status` | Bersih, **kecuali 1 untracked**: `docs/SKILLS-FEATURE-EXPANSION.md` |
| Riwayat singkat | `0c8c9c81` ← `079ae34a2e` "Record CI outcome in UI/UX audit" ← `7839a2eab0` "Fix Spotless import ordering in reader and updates" ← `a9196d91dd` ← `a6ee61c9e4` ← `8a6593f19b` ← `babcdf7cd0` ← `51ff7e90dd` |

**Mengapa hash lokal ≠ hash remote (bukan masalah, jangan diperbaiki):**
push terakhir dilakukan lewat konektor GitHub sebagai **snapshot push** —
konektor menulis ulang isi file yang sama persis sebagai commit baru
`93c91c18`, sehingga hash berbeda dari commit lokal `0c8c9c81` padahal **isi
file sama persis** (terverifikasi pada saat push; lihat MEMORY 2026-12-06
~20:21 WIB). Branch lokal tetap di `0c8c9c81`. **Jangan force-push, jangan
rebase, jangan "menyamakan" hash** — perbedaan ini bersifat kosmetik dan
sudah diketahui koordinator.

### 1.2 Ukuran repo & modul

| Ukuran | Nilai |
|---|---|
| Total file (di luar `.git` dan `build/`) | **1.663** |
| File Kotlin (`.kt`, di luar `.git` dan `build/`) | **982** |
| Modul Gradle (`settings.gradle.kts`) | **18**: `:app`, `:baseline-profile`, `:core-metadata`, `:core:archive`, `:core:common`, `:core:metro`, `:core:navigation`, `:data`, `:domain`, `:i18n`, `:icons:custom-material-symbols`, `:icons:material-symbols`, `:icons:simple-icons`, `:presentation-core`, `:presentation-widget`, `:source-api`, `:source-local`, `:telemetry` |
| Nama proyek | `Bacabareng` (`rootProject.name`) |
| Katalog versi | `gradle/libs.versions.toml` (233 baris, sumber tunggal dependensi) + `gradle/bacabareng.versions.toml` (16 baris, hanya plugin `bacabareng.*`) |

File Kotlin per modul (di luar `build/`):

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

### 1.3 Versi aplikasi & toolchain (dari `app/build.gradle.kts` + katalog)

| Item | Nilai | Sumber |
|---|---|---|
| `applicationId` / `namespace` | `com.bacabareng.app` | `app/build.gradle.kts:35,38` |
| `versionName` / `versionCode` | **1.0.0 / 1** | `app/build.gradle.kts:40-41` |
| `minSdk` | **26** (Android 8) | `gradle/libs.versions.toml:3` (`android-sdk-min`) |
| `targetSdk` | **36** | `libs.versions.toml:5` |
| `compileSdk` | **37.2** | `libs.versions.toml:4` (`android-sdk-compile`) |
| NDK | `29.0.14206865` | `libs.versions.toml:6` |
| Java | 17 | `libs.versions.toml:7` |
| Kotlin | 2.5.0 | `libs.versions.toml:49` (`kotlin-gradle`) |
| AGP | 9.5.3 | `libs.versions.toml:4` (`android-gradle`) |
| SQLDelight | 2.4.1 | `libs.versions.toml:70` |
| Metro (DI) | 1.6.1 | `libs.versions.toml:59` |
| Injekt | 1.16.1 | `libs.versions.toml:45` |
| Spotless (gate format) | 8.12.0 | `libs.versions.toml:69` |
| kotlinx-coroutines | 1.11.0 | `libs.versions.toml:50` |
| OkHttp | 5.5.1 | `libs.versions.toml:60` |
| Coil | 3.6.3 | `libs.versions.toml:34` |
| Paging | 3.5.3 | `libs.versions.toml:20` |

Varian build: `dev` (`.dev`), `foss` (`.foss`), `debug`, `benchmark`
(`-benchmark`); `assembleRelease` CI memakai `-Pdist=ci
-Pinclude-telemetry=false` (telemetri Firebase upstream **dihapus**,
DECISIONS.md butir 12).

**DI: Metro 1.6.1 + Injekt 1.16.1 — bukan Hilt.** 0 hit Hilt di repo.
Skill `testing-setup` Step 2 menyarankan Hilt bila proyek tanpa DI:
**jangan diikuti** (SKILLS-FEATURE-EXPANSION.md §6 butir 4). Test memakai
konstruktor langsung + MockK, tanpa runner DI khusus.

**Persistensi: SQLDelight, bukan Room.** Skema di
`data/src/main/sqldelight/bacabareng/data/` (9 file `.sq`:
`category`, `chapter`, `excluded_scanlator`, `extension_store`, `history`,
`manga`, `manga_category`, `manga_track`, `source`) + 20 berkas migrasi
`data/src/main/sqldelight/bacabareng/migrations/1.sqm`–`20.sqm`.
Tidak ada pola Room migration khusus di workspace (gap skill, lihat
SKILLS-FEATURE-EXPANSION.md §5); acuan migrasi adalah pola repo sendiri +
`verifySqlDelightMigration` di CI.

---

## 2. Inventaris test dari DISK (dihitung ulang)

### 2.1 Ringkasan

| Angka | Nilai |
|---|---|
| File test (`.kt` di `src/test`) | **24** |
| Metode test | **196** = 194 `@Test` + 2 `@ParameterizedTest` |
| Invokasi test (ekspansi kasus parameter) | **210** = 194 + (2 metode × 8 kasus `MethodSource "chapters"`) |
| `@Disabled` / `@Ignore` | **0** — tidak ada test yang di-skip di tree |
| `@TestFactory` / `@Nested` / `@RepeatedTest` | 0 |
| Direktori `src/androidTest` | **0 di semua modul** — tidak ada instrumented test |
| File test di luar `app`, `domain`, `core/common` | **0** |

Per modul:

| Modul | File test | `@Test` | `@ParameterizedTest` | Metode | Invokasi |
|---|---|---|---|---|---|
| `app` | 17 | 78 | 2 | 80 | **94** (78 + 2×8) |
| `domain` | 5 | 93 | 0 | 93 | 93 |
| `core/common` | 2 | 23 | 0 | 23 | 23 |
| `data` | 0 | 0 | 0 | 0 | 0 |
| `core-metadata`, `presentation-core`, `presentation-widget`, `source-api`, `source-local`, `core/archive`, `core/metro`, `core/navigation`, `telemetry`, `baseline-profile`, `i18n` | 0 | 0 | 0 | 0 | 0 |
| **Total** | **24** | **194** | **2** | **196** | **210** |

Verifikasi hitungan: jumlah per file (kolom `@Test` pada §2.2) = 194;
`grep -rI -h '^\s*@Test\s*$'` atas ketiga direktori test = 194 baris —
dua cara hitung cocok. `DownloadProviderTest` menyumbang 0 `@Test` +
2 `@ParameterizedTest` dengan `MethodSource "chapters"` berisi 8
`Arguments.of(...)` (baris 62–71 file itu; 1 kasus `scanlator = null`
langsung `return` di awal — tetap dihitung sebagai invokasi).

**Peringatan penting — diskrepansi 94 vs 210 (terbuka, D-01):**
angka "94 PASSED, 0 FAILED" yang dikutip untuk CI run terakhir
(§3.2) **sama persis dengan jumlah invokasi modul `app` saja (94)**.
Jumlah invokasi seluruh repo di disk adalah 210. Kemungkinan besar
laporan CI sebelumnya hanya menangkap output task
`:app:testDebugUnitTest` (atau hanya mengulang ekspektasi audit
"71 + 1 + 22 = 94", UI-UX-AUDIT.md:220), sehingga hasil task
`:domain:testDebugUnitTest` (93) dan `:core:common:testDebugUnitTest`
(23) tidak dikutip terpisah. **Stage 10 wajib menutup diskrepansi ini**
dengan menghitung ulang baris `PASSED` per modul dari log CI dan/atau
XML test report — jangan ulangi klaim "94" sebagai total repo.

### 2.2 Per file test

#### Modul `app` — 17 file, 80 metode, 94 invokasi

| File test | `@Test` | Yang diuji (dari nama + isi) |
|---|---|---|
| `bacabareng/core/migration/MigratorTest.kt` | 6 | Pemilihan strategi migrasi (`InitialMigrationStrategy` dst.) dengan MockK `spyk`/`verify` — **bukan migrasi data skema** |
| `bacabareng/domain/source/model/SourceIsBundledTest.kt` | 2 | Default `isBundled = false`, eksplisit `true` (baru, rombak UI/UX) |
| `com/bacabareng/app/data/backup/BackupStreamTest.kt` | 8 | Stream backup (level stream, ProtoBuf) |
| `com/bacabareng/app/data/download/DownloadProviderTest.kt` | 0 (+2 param) | Penamaan direktori chapter unduhan, kompatibilitas pra-0.21.0 vs 0.21.0/0.21.1 (8 kasus × 2 metode) |
| `com/bacabareng/app/source/bundled/AnoboySourceTest.kt` | 5 | Parser sumber bawaan Anoboy (fixture) |
| `com/bacabareng/app/source/bundled/AsuraScansSourceTest.kt` | 3 | Parser sumber bawaan AsuraScans — browse/cari saja (detail/chapter/baca belum terverifikasi, DECISIONS butir 19) |
| `com/bacabareng/app/source/bundled/BundledSourcesTest.kt` | 5 | Semua 9 sumber bawaan melaporkan `isBundled = true` |
| `com/bacabareng/app/source/bundled/JucelebritySourceTest.kt` | 5 | Parser sumber bawaan Jucelebrity (fixture) |
| `com/bacabareng/app/source/bundled/KomikDewasaSourceTest.kt` | 3 | Parser sumber bawaan KomikDewasa (fixture) |
| `com/bacabareng/app/source/bundled/KomikuSourceTest.kt` | 4 | Parser Komiku atas fixture HTML/RSC inline |
| `com/bacabareng/app/source/bundled/LsScanlationSourceTest.kt` | 4 | Parser sumber bawaan LsScanlation (fixture) |
| `com/bacabareng/app/source/bundled/MangatoonSourceTest.kt` | 4 | Parser sumber bawaan Mangatoon (fixture) |
| `com/bacabareng/app/source/bundled/ThriveSourceTest.kt` | 5 | Parser sumber bawaan Thrive (fixture) |
| `com/bacabareng/app/source/bundled/ZhuxiManhwaSourceTest.kt` | 4 | Parser sumber bawaan ZhuxiManhwa (fixture) |
| `com/bacabareng/presentation/library/components/ReadProgressTest.kt` | 6 | Fungsi murni `readProgress` (belum mulai, tanpa chapter, setengah, penuh, melebihi total, 1/3) |
| `com/bacabareng/presentation/manga/components/ChapterRangesTest.kt` | 8 | Fungsi murni `chapterRanges` + `ChapterRange.contains` (kosong, ≤50, 200, 75, 51, 101, pecahan) |
| `com/bacabareng/presentation/updates/UpdatesFilterStateTest.kt` | 6 | `UpdatesFilterState.hasActiveFilter` (semua mati, tiap filter, `ENABLED_NOT`) |

#### Modul `domain` — 5 file, 93 metode

| File test | `@Test` | Yang diuji |
|---|---|---|
| `bacabareng/domain/chapter/service/ChapterRecognitionTest.kt` | 47 | Pengenalan nomor/volume chapter dari judul (kasus terbanyak di repo) |
| `bacabareng/domain/manga/interactor/FetchIntervalTest.kt` | 32 | Interval fetch/update manga, MockK |
| `bacabareng/domain/chapter/service/MissingChaptersTest.kt` | 6 | Deteksi chapter yang hilang |
| `bacabareng/domain/library/model/LibraryFlagsTest.kt` | 5 | Flag pustaka |
| `bacabareng/domain/release/interactor/GetApplicationReleaseTest.kt` | 3 | Cek rilis aplikasi, MockK |

#### Modul `core/common` — 2 file, 23 metode

| File test | `@Test` | Yang diuji |
|---|---|---|
| `bacabareng/core/common/cache/TtlDiskCacheTest.kt` | 22 | Cache disk TTL |
| `com/bacabareng/app/util/system/WebViewUtilTest.kt` | 1 | Util WebView |

### 2.3 Framework & jenis test (dibuktikan dari build files + import)

| Framework / alat | Versi | Bukti |
|---|---|---|
| JUnit Jupiter (JUnit 5) | 6.1.3 | `libs.versions.toml:47,147`; `import org.junit.jupiter.api.Test` di **23 dari 24** file test (satu file sisanya hanya `@ParameterizedTest`) |
| Kotest assertions | 6.2.7 | `libs.versions.toml:48,149`; `import io.kotest.matchers.shouldBe` di 23 file; `io.kotest.assertions.nondeterministic.eventually` di `MigratorTest` |
| MockK | 1.14.13 | `libs.versions.toml:60,172`; dipakai di 4 file (`MigratorTest`, `DownloadProviderTest`, `FetchIntervalTest`, `GetApplicationReleaseTest`) — mock **hanya di boundary** (repository/service), sesuai pola testing-patterns |
| kotlinx-coroutines-test | 1.11.0 | `libs.versions.toml:156`; `runTest` di 5 file |
| Jsoup (parsing fixture HTML) | — | `import org.jsoup.Jsoup` di 9 file test sumber bawaan |
| Bundle test | `test = ["junit-jupiter", "kotest-assertions", "mockk"]` | `libs.versions.toml:233`; dipakai `testImplementation(libs.bundles.test)` di `app`, `domain`, `core/common` + `testRuntimeOnly(libs.junit.platform.launcher)` |
| JUnit Platform | — | `useJUnitPlatform()` di `gradle/build-logic/.../Project.kt` (`configureTest()`); `testLogging { events(PASSED, SKIPPED, FAILED) }` — sumber baris `PASSED` di log CI |

**Jenis test yang ADA:** hanya **unit test lokal JVM** (`src/test`).
Semua test berjalan di JVM tanpa perangkat.

**Jenis test yang TIDAK ADA (hasil grep atas katalog + build files +
`src/test` + `src/androidTest`):**

| Jenis | Bukti ketiadaan |
|---|---|
| Robolectric | 0 hit di `src/test`, katalog, maupun build files |
| Compose UI test / `createComposeRule` | 0 hit; tidak ada dependensi `ui-test-*` di katalog/build |
| Espresso / instrumented test | 0 hit; tidak ada direktori `src/androidTest` di modul mana pun; tidak ada `androidTestImplementation` di build files mana pun |
| Turbine (assert Flow) | 0 hit — padahal repo memakai Flow/StateFlow; asersi Flow dilakukan manual |
| Truth | 0 hit |
| Screenshot test (Roborazzi/Paparazzi/Dropshots) | 0 hit |
| Test coverage (JaCoCo) | Tidak ada plugin/laporan coverage di workflow maupun build-logic yang digrep; workflow tidak mengunggah laporan coverage |
| Test DB in-memory (SQLDelight/ Room) | 0 test memakai driver in-memory; `MigratorTest` memakai MockK, bukan DB nyata |

Catatan: `androidx-test-junit 1.3.0` ada di katalog (`libs.versions.toml:26,123`)
tetapi **tidak dipakai oleh build file mana pun** yang digrep — kemungkinan
sisa upstream untuk `baseline-profile` (macrobenchmark) yang tidak terverifikasi
tahap ini. Jangan klaim ada instrumented test hanya karena katalog memuatnya.

### 2.4 Coverage area: yang ada vs yang kosong

| Area | Status test | Bukti / catatan |
|---|---|---|
| Pengenalan chapter & interval fetch (domain) | **Ada, kuat** | 47 + 32 + 6 test — 85 dari 196 metode (43%) terkonsentrasi di 3 file domain |
| Cache disk TTL | Ada | 22 test |
| Parser 9 sumber bawaan (fixture HTML/RSC inline, **tanpa live fetch** — eksplisit di header `KomikuSourceTest`: "Tidak ada live fetch") | Ada | 38 test (9 file + `BundledSourcesTest`); fixture diambil 2026-12-06 — **akan basi** saat situs berubah struktur; 8 file lain belum dibaca satu per satu tahap ini, pola fixture diasumsikan sama |
| Fungsi murni presentasi (progres baca, rentang chapter, filter update) | Ada | 20 test; hanya logika murni, **bukan Compose** |
| Penamaan direktori download | Ada (parsial) | 16 invokasi; hanya penamaan — antrean/pause/resume/retry/konkurensi/batas storage **tanpa test** |
| Stream backup | Ada (parsial) | 8 test level stream; round-trip backup/restore penuh (`.tachibk`, kompatibel Mihon) **tanpa test** |
| Strategi migrasi (pemilihan strategi) | Ada (parsial) | 6 test MockK; **migrasi data skema 1.sqm–20.sqm tanpa test** — tidak ada test yang membuktikan data pengguna selamat melewati rantai migrasi |
| **Modul `data` (27 file `.kt`: repository, SQLDelight DAO/query, backup, download, tracker)** | **KOSONG — 0 test** | Area persistensi + integrasi sama sekali tanpa test unit |
| **Tracker (13 layanan: AniList, MyAnimeList, Kitsu, Shikimori, Bangumi, MangaBaka, MangaUpdates, Comick, Hikka, Kavita, Komga, Suwayomi + `model`)** | **KOSONG — 0 test** | `app/src/main/java/com/bacabareng/app/data/track/` — OAuth, mapping status, sync skor/progres tanpa satu pun test; hanya ada `DummyTracker` di `app/src/main/java/com/bacabareng/test/` (helper main, bukan test) |
| **Reader (pager/webtoon, `PagerPageTracker`, `WebtoonPageTracker`)** | **KOSONG — 0 test** | Fitur inti aplikasi tanpa test |
| **Navigasi (core/navigation, deep link, back handling)** | **KOSONG — 0 test** | testing-setup Step 10 (navigation test) belum diterapkan |
| **UI/UX rombakan terakhir (7 layar Stitch, hero "Lanjut Baca", kartu progres, kontrol cepat reader, onboarding 7 langkah, widget)** | **KOSONG — 0 test Compose/UI** | Yang tidak bisa diuji unit dicatat di UI-UX-AUDIT.md §7 ("pemilihan hero inline di `LibraryPager`, pin sumber onboarding, tampilan kartu/chip — semuanya butuh verifikasi perangkat"); **verifikasi perangkat belum dilakukan** (§4.3) |
| **Widget (`presentation-widget`, 11 file `.kt`)** | **KOSONG — 0 test** | Widget layar utama (RemoteViews, maks. 5 judul dari cache) tanpa test |
| **Ekstensi / ExtensionStore** | **KOSONG — 0 test** | Loader ekstensi + `ChallengeWebView` tanpa test |
| **Notifikasi / WorkManager (update terjadwal, airing)** | **KOSONG — 0 test** | Belum ada test harness WorkManager |
| **Pencarian / filter pustaka lanjutan** | **KOSONG** (kecuali filter update) | F08 belum ada implementasi/test |
| **Statistik baca, koleksi, sinkronisasi, rekomendasi** | **KOSONG** | Fitur F01–F03, F07 belum ada — wajar, belum diimplementasi; dicatat agar matriks §5 tidak mengasumsikan fondasi test yang tidak ada |
| **Timezone / locale / format tanggal** | **KOSONG** | Hanya `java.time`/`kotlinx-datetime` dipakai di test yang ada (`FetchIntervalTest` memakai `ZoneId`); tidak ada test timezone khusus |
| **Rate-limit / retry / backoff provider** | **KOSONG** | Tidak ada test kontrak adapter (belum ada adapter provider anime/drama) |
| **Aksesibilitas / screenshot** | **KOSONG** | Tidak ada test a11y maupun golden screenshot |

Distribusi test sangat timpang: **43% metode test ada di 3 file domain**
(`ChapterRecognitionTest` 47 + `FetchIntervalTest` 32 + `TtlDiskCacheTest`
22 = 101 dari 196), sementara seluruh lapisan data/integrasi/UI = 0.
Piramida test (testing-patterns: ~70% unit / ~20% integrasi / ~10% E2E)
**tidak terpenuhi di atas unit**: lapisan integrasi dan E2E = 0%.

---

## 3. Baseline CI

### 3.1 Workflow `.github/workflows/build.yml` ("Build & Test")

Trigger: `push` ke `main` + `pull_request` (filter path: semua kecuali
`**.md`, `fastlane/**`, string i18n non-base). Concurrency: satu grup per
workflow+PR/ref, `cancel-in-progress: true`. Runner: `ubuntu-26.04`.
`permissions: contents: read`.

Langkah, berurutan (satu job `build`, "Build & Test App"):

| # | Langkah | Perintah / aksi | Catatan QA |
|---|---|---|---|
| 1 | Checkout | `actions/checkout@v7.0.1` | — |
| 2 | **Secret scan** | `grep -rInE` pola private key / `ghp_` / `github_pat_` / `AKIA` / `xox[baprs]-` (exclude `.git`, `build`); gagal bila cocok | Gate pertama; sesuai DECISIONS butir 11 (tidak ada secret di kode/APK) |
| 3 | Dependency Review | `actions/dependency-review-action@v5.0.1` | **Hanya saat PR** |
| 4 | Set up JDK | `setup-java@v6.3.0`, Temurin, versi dari `.github/.java-version` | — |
| 5 | Set up Gradle | `gradle/actions/setup-gradle@v6.4.1`, cache terenkripsi (`GRADLE_ENCRYPTION_KEY`) | — |
| 6 | Check code format | `./gradlew spotlessCheck` | **Gate format = Spotless, bukan ktlint** (DECISIONS butir 10) |
| 7 | Run unit tests | `./gradlew testDebugUnitTest` | Menjalankan task test semua modul Android (`app`, `domain`, `core/common`, …) |
| 8 | Run Android Lint | `./gradlew lintDebug` | Laporan diunggah hanya bila gagal |
| 9 | Verify SQLDelight migrations | `./gradlew verifySqlDelightMigration` | Validasi rantai migrasi — **bukan test data migrasi** |
| 10 | Upload test report | Artefak `app/build/reports/tests/testDebugUnitTest` | **Hanya bila `unit_tests` gagal** — dan tanpa `always()`, sehingga ikut ter-skip bila step sebelumnya gagal (lihat run 13) |
| 11 | Build app | `./gradlew assembleRelease -Pdist=ci -Pinclude-telemetry=false` | Telemetri mati (DECISIONS butir 12) |
| 12 | Upload APK | `app-arm64-v8a-release.apk` + `app-universal-release.apk` + mapping | APK universal terakhir terverifikasi: 98.503.576 byte, SHA-256 `a8f3cbd6…` (MEMORY 2026-12-06 ~20:21 WIB) |

Yang **tidak ada** di workflow: upload test report saat hijau (lihat D-01),
laporan coverage, instrumented test/emulator, screenshot test, maupun
`./gradlew check` penuh (AGENTS.md upstream meminta `check`, workflow
menjalankan subset: spotless + unit test + lint + migrasi + assemble).
`release.yml` terpisah (di luar lingkup baseline ini; butuh secret signing
yang masih placeholder — DECISIONS B.4).

### 3.2 Run terakhir: 47652867675 — SUCCESS (baseline hijau)

| Item | Nilai |
|---|---|
| Run | `47652867675` |
| Head | `93c91c18` (snapshot push; isi = lokal `0c8c9c81`) |
| Hasil | **SUCCESS** — semua step hijau |
| Test (sebagaimana dikutip sebelumnya) | **"94 PASSED, 0 FAILED"**, `"BUILD SUCCESSFUL in 2m 1s"` |
| APK | Universal 98.503.576 byte, SHA-256 `a8f3cbd6edf63969824e78cf31c3c5492d6ccac2371c3bf8801dccea396e3d91`, 4 ABI, v1.0.0/1 |

**Kualifikasi jujur (baca bersama §2.1, D-01):** angka "94 PASSED" **tidak
saya verifikasi ulang dari log di stage ini** (tidak ada akses live ke
log Actions, §4.2) dan nilainya sama persis dengan invokasi modul `app`
(94), bukan total repo (210). Angka ini saya catat sebagai **baseline
yang dilaporkan sebelumnya**, bukan sebagai hitungan yang saya
revalidasi. Sampai Stage 10 menutup D-01, klaim yang aman adalah:
"CI terakhir hijau; jumlah test per modul belum direkonsiliasi."

### 3.3 Baseline failure yang SUDAH teratasi (terpisah dari failure baru)

Sesuai exit criteria Stage 0 ("baseline test failures recorded separately
from new failures"), kegagalan berikut **dicatat sebagai baseline yang
sudah diperbaiki** — bila failure serupa muncul di Stage 9/10, bandingkan
dulu ke daftar ini sebelum menyatakannya sebagai regresi baru:

| Run | Head | Hasil | Penyebab & perbaikan |
|---|---|---|---|
| **Run 12 — `47640586374`** | `a9196d91dd` | **FAILURE** di `spotlessCheck` (durasi 1m 13s) | 2 pelanggaran `import-ordering` ktlint: `ReaderActivity.kt` (impor `bacabareng.icons.custommaterialsymbols.*` setelah `com.bacabareng.*`) dan `UpdatesTab.kt` (impor `TriState` setelah `bacabareng.core.navigation.*`). Secret scan, Checkout, JDK, Gradle setup success. **Diperbaiki commit `7839a2eab0`** ("Fix Spotless import ordering in reader and updates"); verifikasi lokal ktlint 1.8.0 standalone: 0 pelanggaran pada 41 file `.kt` yang diubah. Sumber: `docs/UI-UX-AUDIT.md` §9. |
| **Run 13 — `47642864790`** | `7839a2eab0` | **FAILURE** di `Run unit tests` (durasi 2m 4s); Spotless kini success | **Penyebab TIDAK PERNAH teridentifikasi dari log.** Log job butuh auth (API log 403 tanpa auth), artefak `test-report` **tidak terunggah** (langkah upload memakai `if: steps.unit_tests.outcome == 'failure'` tanpa `always()`, sehingga ikut ter-skip saat step sebelumnya gagal), fetch halaman job lewat browser gagal (network error), kompilasi lokal terblokir handshake daemon Gradle (DECISIONS butir 20). Pemeriksaan statis ulang tidak menemukan kesalahan kompilasi maupun ekspektasi test yang salah pada kode baru. **Diperbaiki commit `0c8c9c81`** ("Fix UI/UX overhaul compile errors", = remote `93c91c18`), yang kemudian hijau di run 47652867675. Karena penyebab run 13 tidak diketahui, **tidak boleh diasumsikan** sebagai flake maupun sebagai bug kode — statusnya: *failure baseline yang teratasi oleh perbaikan kompilasi, penyebab pasti tidak tercatat*. Sumber: `docs/UI-UX-AUDIT.md` §9. |

**Dua kelemahan workflow yang terungkap run 13 (untuk Stage 9/10):**
1. Upload test report tanpa `always()` → saat unit test gagal, artefak
   diagnosis justru tidak tersedia. Rekomendasi: tambah `always()` pada
   langkah upload (perubahan workflow, perlu persetujuan koordinator —
   **bukan** dilakukan di Stage 0).
2. Tidak ada upload test report saat hijau → hitungan test run hijau
   hanya hidup di baris log (lihat D-01).

---

## 4. Batasan verifikasi yang JUJUR

### 4.1 Gradle lokal DIBLOKIR — tidak ada test yang saya eksekusi

- **Saya menjalankan NOL perintah `./gradlew` di stage ini** (sesuai
  DECISIONS.md butir 20 dan perintah tugas). Build lokal gagal 7+ kali
  karena infrastruktur VM — daemon Gradle tidak bisa handshake dengan
  worker-nya (`SocketTimeoutException` di
  `:data:generateDebugDatabaseInterface`), bukan karena kode.
- `gradle.properties` sudah berisi mitigasi parsial
  (`-Djava.net.preferIPv4Stack=true` untuk Gradle + Kotlin daemon;
  komentar mengacu ke `docs/SCRAPER-APP... §5` / preseden IPv4) — tetapi
  DECISIONS butir 20 tetap mencatat build lokal gagal, dan **saya tidak
  mencoba ulang** (perintah tugas: jangan buang waktu).
- **Konsekuensi: jangan klaim satu pun test lolos dari tangan saya.**
  Semua angka test di §2 adalah **hitungan statis dari disk**
  (anotasi `@Test`/`@ParameterizedTest`), bukan hasil eksekusi.
  **CI adalah satu-satunya mesin verifikasi** untuk repo ini sampai
  batasan ini berubah.

### 4.2 CI tidak di-query ulang secara live di stage ini

- `gh` CLI: tidak terautentikasi di VM ini (`gh auth login` belum
  dilakukan — dan auth bukan bagian tugas Stage 0 saya).
- Konektor GitHub MCP (`/opt/hatch/bin/github`, status `connected`):
  menyediakan tool konten repo (commit, file, issue, PR) tetapi
  **tidak menyediakan tool Actions run/log** (daftar tool terverifikasi
  2026-12-06 ~21:09 WIB).
- Maka §3.2–§3.3 bersumber pada `docs/UI-UX-AUDIT.md` §7–§9 + brief
  koordinator + MEMORY, **bukan** pembacaan ulang log CI oleh saya.
  Stage 10 (atau koordinator dengan akses browser/API terotentikasi)
  wajib membaca ulang log run hijau terakhir per modul untuk menutup D-01.

### 4.3 Runtime verification di device/emulator: BELUM dilakukan

- Untuk rombakan UI/UX terakhir (7 layar, hero "Lanjut Baca", kartu
  progres, kontrol cepat reader, onboarding 7 langkah, widget, ikon
  'Y + Play'): **tidak ada runtime verification di device/emulator**
  (UI-UX-AUDIT.md §8). Yang belum dilihat langsung: tampilan
  hero/kartu/chip di layar, gulir ke rentang chapter, kontrol cepat
  reader, onboarding ujung-ke-ujung, ikon aplikasi.
- APK universal terakhir (98.503.576 byte, SHA `a8f3cbd6…`) terverifikasi
  dari sisi artefak (ukuran, SHA, 4 ABI, minSdk/targetSdk) — **bukan**
  dari sisi perilaku runtime. Owner memasang dan melihat APK run
  sebelumnya (98.476.448 byte, SHA `a99f380c…`) berfungsi di HP-nya
  (6 Des ~17:30 WIB); APK run terakhir belum ada konfirmasi pemasangan
  owner yang tercatat.
- Tidak ada emulator/device di VM ini untuk Stage 0; pengujian perangkat
  adalah pekerjaan Stage 9/10 (dan butuh perangkat/CI emulator yang
  saat ini tidak ada di workflow).

### 4.4 Batasan lain

- Hitungan framework di §2.3 berasal dari grep atas katalog + build
  files + `src/test`; dependensi transitif tidak diaudit.
- 8 dari 9 file test sumber bawaan belum dibaca penuh — klaim
  "fixture, tanpa live fetch" terverifikasi penuh hanya untuk
  `KomikuSourceTest`; pola yang sama pada 8 file lain adalah asumsi
  yang ditandai, bukan fakta.
- `androidx-test-junit 1.3.0` di katalog tidak tertelusur pemakainya;
  kemungkinan sisa upstream (baseline-profile) — belum diverifikasi.
- Angka versi skema SQLDelight tidak diasert: 20 berkas migrasi
  (`1.sqm`–`20.sqm`) terverifikasi ada; kode generated tidak ada di disk
  (`data/build/generated/sqldelight` kosong saat dicek), sehingga nomor
  versi skema efektif tidak saya klaim.

---

## 5. Matriks test untuk F01–F30 (RENCANA, bukan eksekusi)

Matriks ini adalah **rencana** — dasar `08-test-plan-and-results.md`
(Stage 10). Tidak satu pun barisnya berarti test sudah ada. Kolom "Jenis
test" memakai taksonomi TASK_2 Agent 12: unit, repository, adapter
contract, migrasi DB, Compose/UI, offline, pagination, rate-limit,
timezone, sync conflict, regresi. "Fondasi hari ini" = apa yang sudah ada
di disk untuk fitur itu (kebanyakan: tidak ada).

| Fitur | Jenis test yang akan dibutuhkan | Fondasi hari ini |
|---|---|---|
| **F01 Smart Discovery** | Unit (aturan ranking, explainability), repository (riwayat baca), adapter contract (provider rekomendasi), regresi (fallback tanpa provider), offline (cache rekomendasi) | Tidak ada — tidak ada skill engine rekomendasi (SKILLS-FEATURE-EXPANSION.md §5) |
| **F02 Reading Statistics** | Unit (agregasi harian/mingguan/bulanan, streak, edge metadata kosong), repository (query statistik), timezone (batas hari lokal vs UTC), regresi (metrik menyesatkan saat metadata tak lengkap) | Tidak ada; prinsip privacy-first dari skill `analytics` (bukan tool Android) |
| **F03 Smart Collections** | Unit (evaluasi rule: tag/status/unread/source/recency), repository (query dinamis), regresi (koleksi manual vs dinamis), performance (pustaka besar) | Tidak ada; pola query di `LibraryFlagsTest` (5) hanya flag, bukan rule |
| **F04 Advanced Download Manager** | Unit (state antrean, pause/resume/retry), repository (status download), offline (Wi-Fi-only), rate-limit (per-source throttle), regresi (nama direktori — **sudah ada**, `DownloadProviderTest` 16 invokasi) | Parsial: penamaan direktori saja; antrean/konkurensi/storage estimate tanpa test |
| **F05 Reading Profiles** | Unit (profil vs preferensi global, tanpa overwrite diam-diam), repository (persistensi profil), Compose/UI (pemilih profil), regresi (profil per tipe konten) | Tidak ada |
| **F06 Smart Page Preloading** | Unit (batas prefetch, arah baca), offline (konektivitas), rate-limit (throttle per provider), performance (cap memori/jaringan, cancellation) | Tidak ada |
| **F07 Reading Progress Sync** | Unit (kebijakan konflik last-write-wins vs merge, timestamp), sync conflict (dua perangkat, offline-then-online), repository (state sync), offline (antrean perubahan), regresi (tidak ada duplikat event) | Tidak ada — tidak ada backend sync; skill `sync` (rsync file) **bukan** sync progres; kandidat backend Firebase belum terverifikasi |
| **F08 Advanced Library Filters** | Unit (komposisi filter/sort), repository (query gabungan), performance (pustaka besar), regresi (filter update — **sudah ada**, `UpdatesFilterStateTest` 6) | Parsial: hanya filter update |
| **F09 Duplicate Detection** | Unit (normalisasi judul, pencocokan ID eksternal), repository (candidate duplicates), regresi (**tidak pernah hapus otomatis** — merge/link aman saja) | Tidak ada |
| **F10 Metadata Enrichment** | Adapter contract (provider metadata, field provenance), unit (merge rule, user override), offline (cache + TTL — pola `TtlDiskCacheTest` 22 bisa dipakai ulang), regresi (field pengguna tidak tertimpa) | Tidak ada; fixture parser sumber bawaan (38 test) adalah pola terdekat |
| **F11 Anime Catalog** | Adapter contract (AniList/Jikan/TMDB — fixture, tanpa live), unit (normalisasi judul/season/studio/genre/tanggal), pagination, offline (cache katalog), regresi (metadata tak lengkap ≠ error) | Tidak ada — katalog anime belum ada; tracker AniList dkk. ada sebagai kode tanpa test |
| **F12 Anime Tracker Hub** | Unit (mapping status per layanan), adapter contract (OAuth per layanan — token tidak pernah di-log), sync conflict (skor/status beda layanan), regresi (reuse arsitektur tracker yang ada) | Tidak ada — 13 layanan tracker **0 test**; ini gap terbesar di sisi anime |
| **F13 Seasonal Anime Calendar** | Unit (season/year, tanggal tak diketahui), timezone (tayang per zona), adapter contract (data musim), Compose/UI (tampilan kalender), regresi (atribusi provider) | Tidak ada; skill `calendar-skill` (Google Calendar) **bukan** kalender musiman |
| **F14 Episode Tracking** | Unit (nomor episode + spesial — bukan integer sederhana), repository (progress, rewatch), sync conflict, regresi (jangan tandai selesai bila jumlah episode tak diketahui) | Tidak ada; pola terdekat: `ChapterRecognitionTest` (47) untuk penomoran chapter |
| **F15 Anime Watchlist** | Unit (status watch/planning/paused/completed/dropped/custom), repository (filter/sort), Compose/UI | Tidak ada |
| **F16 Airing Notifications** | Unit (jadwal, dedup notifikasi), timezone, offline (jadwal basi), permission (ditolak vs diberikan — denied path wajib diuji), regresi (tidak ada notifikasi ganda) | Tidak ada — tidak ada test WorkManager/notifikasi sama sekali |
| **F17 Anime Recommendation Engine** | Unit (aturan rekomendasi, explainability, opt-out), adapter contract (provider), regresi (degradasi tanpa kredensial provider) | Tidak ada — tidak ada skill engine rekomendasi |
| **F18 Anime–Manga Relationships** | Unit (relasi adaptasi/sekuel/prekuel/spin-off, confidence), repository (ID mapping lintas provider), regresi (**dilarang** match hanya dari judul — false positive) | Tidak ada |
| **F19 Drama Catalog** | Adapter contract (TMDB TV — skill `tmdb` ADA, CLI Python, butuh adaptasi ke adapter Android), unit (filter negara/tipe), pagination, offline | Tidak ada; `tmdb` adalah satu-satunya skill provider resmi yang ditemukan |
| **F20 Drama Episode Tracker** | Unit (season/episode, spesial, urutan tayang), repository (progress), regresi (metadata tak lengkap) | Tidak ada |
| **F21 Drama Release Calendar** | Unit (jadwal tayang, koreksi jadwal), timezone, offline (indikator kesegaran sumber), Compose/UI | Tidak ada |
| **F22 Drama Watchlist** | Unit (status), repository, Compose/UI — local-first | Tidak ada |
| **F23 Drama Provider Integration** | Adapter contract (TMDB/TVmaze — pisahkan API dari domain), rate-limit, pagination, auth, regresi (legal availability ≠ metadata presence) | Tidak ada |
| **F24 Multi-Season Management** | Unit (pengelompokan season, progress per season, anthology, aturan selesai), repository, regresi (jangan asumsikan semua drama punya season konvensional) | Tidak ada |
| **F25 Unified Entertainment Library** | Unit (agregasi presentasi lintas domain — **tanpa** model persistensi bersama yang dipaksa), repository (per domain), Compose/UI, regresi (invarian tiap domain terjaga) | Tidak ada |
| **F26 Universal Search** | Unit (debounce, cancel request basi, dedup hasil), pagination, adapter contract (per provider/source), offline (error/empty state), performance (pencarian lintas katalog) | Tidak ada; skill `search-2` (Tavily web) **bukan** F26 |
| **F27 Cross-Media Recommendations** | Unit (relasi eksplisit, tag bersama, confidence + provenance), adapter contract, regresi (tampilkan provenance, bukan klaim tanpa sumber) | Tidak ada |
| **F28 Unified Activity Timeline** | Unit (agregasi kronologis, dedup event sync), repository, privacy (tanpa data sensitif), regresi (tidak ada event ganda dari sync) | Tidak ada; `history.sq` ada sebagai skema, tanpa test |
| **F29 Custom Dashboard Widgets** | Unit (konfigurasi widget, persistensi aman, empty state), Compose/UI (Glance — skill `glance-canonical-layouts` + `glance-appwidget-updates-and-memory` sudah dibaca), regresi (widget tanpa fetch jaringan — seperti widget sekarang) | Tidak ada — widget sekarang (RemoteViews, 5 judul dari cache) **0 test** |
| **F30 Multi-Provider Availability** | Adapter contract (TMDB `where` — availability per region), unit (bedakan metadata presence vs legal availability), regresi (**jangan** imply stream tersedia bila belum terverifikasi) | Tidak ada |

**Prinsip lintas fitur (dari skill yang dibaca):**
- TDD (skill `test-driven-development`): test gagal dulu untuk perilaku
  baru, saksikan merah, lalu kode minimal — **tidak berlaku surut** untuk
  196 test yang sudah ada; berlaku untuk semua test F01–F30 yang baru.
- testing-patterns: piramida ~70/20/10; mock hanya di boundary
  (API/DB/filesystem/jam); fake (repo in-memory) lebih diutamakan
  daripada mock untuk perilaku; tidak ada `sleep()`; satu subjek asersi
  per test; setiap bug fix membawa regression test.
- testing-setup Step 5: unit test untuk setiap file berisi business logic
  (ViewModel, Repository, DAO) — **jangan** unit test Activity, layout
  Compose, atau file konfigurasi DI. Step 7: DB (SQLDelight) diuji
  instrumented dengan in-memory DB — **belum ada infrastrukturnya** di
  repo ini (0 androidTest); Stage 3/10 harus memutuskan: in-memory
  SQLDelight di JVM vs instrumented.
- testing-setup Step 2 (Hilt): **diabaikan** — Metro + Injekt.
- android/testing.md: pin locale/timezone/font scale untuk run;
  matikan animasi; test denied-permission path, bukan hanya granted;
  golden screenshot di-generate di lingkungan CI yang sama.
- android/ci.md: assemble release di setiap PR (sudah dilakukan
  workflow); publikasikan test result + lint report sebagai artefak
  (workflow saat ini hanya saat gagal — lihat §3.3 butir 2).

---

## 6. Known gaps QA (daftar)

### 6.1 Tiga gap terbesar

**Gap 1 — Migrasi skema tanpa test data (risiko: kehilangan data pengguna).**
20 berkas migrasi SQLDelight (`1.sqm`–`20.sqm`) dan 9 tabel, tetapi
**nol test migrasi data**: tidak ada test yang membuat DB versi lama
dengan baris representatif, menjalankan migrasi, lalu mengasert data
selamat. Yang ada hanya `MigratorTest` (6 test MockK) tentang pemilihan
strategi migrasi, dan `verifySqlDelightMigration` di CI yang memvalidasi
rantai migrasi — keduanya **tidak membuktikan preservasi data**.
Setiap fitur F01–F30 yang butuh kolom/tabel baru (hampir semua: F02,
F03, F07, F11–F15, F19–F24, F28) akan menambah migrasi ke rantai ini.
Tanpa migration test, satu `ALTER TABLE` yang salah = data pustaka
pengguna rusak saat update. **Ini gap #1 untuk Stage 3 (Agent 08) dan
Stage 10.** Perlu: migration test per rantai versi yang didukung +
`addMigrations` di test yang sama (checklist
`android_phase_ci_verification`: "Check the full migration chain in
production code and in every test").

**Gap 2 — Nol UI/instrumented test; rombakan UI/UX tanpa jaring pengaman
otomatis (risiko: regresi visual/fungsional tak terdeteksi).**
0 `src/androidTest`, 0 Robolectric, 0 Compose UI test, 0 screenshot
test — untuk aplikasi yang **seluruh nilainya adalah UI** (reader,
pustaka, 7 layar yang baru dirombak, onboarding 7 langkah, widget).
Satu-satunya penutup adalah 20 test fungsi murni presentasi
(`ReadProgressTest`, `ChapterRangesTest`, `UpdatesFilterStateTest`)
yang tidak menyentuh Compose sama sekali. Runtime verification device
juga belum dilakukan (§4.3). Artinya: Stage 5–8 (implementasi fitur
dengan UI) akan mendarat **tanpa ada test yang bisa menangkap regresi
tampilan/navigasi**, kecuali Stage 10 membangun lapisan instrumented
minimal (alurnya: critical journey — buka pustaka → detail → reader →
kembali; plus onboarding) atau setidaknya Robolectric + Compose test
di JVM. Keputusan lapisan ini (instrumented vs Robolectric) adalah
keputusan Stage 2/10, bukan Stage 0 — tapi ketiadaannya harus dicatat
sekarang agar tidak diasumsikan ada.

**Gap 3 — Tracker & scraper tanpa kontrak test (risiko: provider berubah,
aplikasi diam-diam rusak).**
13 layanan tracker (AniList, MAL, Kitsu, Shikimori, Bangumi, MangaBaka,
MangaUpdates, Comick, Hikka, Kavita, Komga, Suwayomi) = **0 test**,
padahal F12/F14–F16/F18 (anime tracking) akan dibangun di atasnya.
9 test parser sumber bawaan berbasis fixture snapshot 2026-12-06
**akan basi** saat situs mengubah markup/RSC — tanpa mekanisme
penanda kesegaran fixture, test hijau hari ini tidak menjamin parser
jalan besok; AsuraScans sudah terbukti hanya browse/cari (Cloudflare
403 untuk detail, DECISIONS butir 19) dan tidak ada test yang menahan
batas itu. Untuk F11/F19/F23: adapter provider baru **wajib** lahir
dengan contract test ber-fixture (pola `KomikuSourceTest`) + kebijakan
rate-limit/timeout — jangan ulangi pola "scraper tanpa test".

### 6.2 Gap lain (prioritas menengah/rendah)

| # | Gap | Dampak untuk ekspansi |
|---|---|---|
| G-04 | Modul `data` 0 test (27 file `.kt`: repository, query SQLDelight, backup, download, tracker) | Semua fitur butuh repository test; fondasi integrasi tidak ada |
| G-05 | Backup/restore round-trip tanpa test (hanya stream, 8 test) | F07/F28 + migrasi backup `.tachibk` berisiko; restore test wajib (skill `backups`: "restore test wajib, jangan backup DB hidup via copy file") |
| G-06 | Download queue/pause/resume/retry/konkurensi tanpa test | F04 adalah Wave F (resource-intensive) — tanpa test, antrean tidak bisa direfaktor aman |
| G-07 | Tidak ada test timezone/locale | F13/F16/F21 (kalender & notifikasi tayang) rawan gagal lintas zona; CI locale ≠ locale pengguna |
| G-08 | Tidak ada test rate-limit/retry/backoff/pagination | F04/F06/F11/F19/F23/F26 — provider akan throttle; tanpa test, perilaku saat 429 tidak terdefinisi |
| G-09 | Tidak ada test sync conflict / idempotensi | F07/F14 — update progres ganda/offline bisa duplikat atau hilang |
| G-10 | Tidak ada test Flow (Turbine tidak ada) | ViewModel/StateFlow diuji manual; pola "emits loading, then content" belum punya alat |
| G-11 | Tidak ada laporan coverage; test report hanya diunggah saat gagal | Regresi coverage tidak terlihat; run hijau tidak meninggalkan artefak test (D-01) |
| G-12 | Test report upload tanpa `always()` | Saat unit test gagal, artefak diagnosis hilang (pelajaran run 13) |
| G-13 | Tidak ada test a11y / screenshot / R8-release smoke | F25/F26/F29 (UI baru luas) + rilis: kerusakan R8 hanya terlihat di release (android/testing.md, android/ci.md) |
| G-14 | Fixture scraper tanpa penanda tanggal kesegaran (kecuali Komiku) | Test parser bisa hijau atas snapshot basi |
| G-15 | `DummyTracker` di `src/main` (bukan `src/test`) | Helper test hidup di main — risiko ikut ter-build ke APK; perlu dipindah/ditinjau Stage 10 |
| G-16 | Tidak ada skill Room-migration / tracker-hub / recommendation-engine di workspace | Agen Stage 3–6 harus menulis pola sendiri dari docs resmi (SKILLS-FEATURE-EXPANSION.md §5) |

---

## 7. Diskrepansi & pertanyaan terbuka (untuk koordinator / Stage 10)

| ID | Pertanyaan | Bukti | Tindak lanjut |
|---|---|---|---|
| **D-01** | Total test CI "94 PASSED" vs disk 210 invokasi — mana yang benar per modul? | §2.1: 94 = invokasi modul `app` saja; domain 93 + core/common 23 tidak dikutip | Stage 10: hitung ulang baris `PASSED` per modul dari log CI run hijau; pertimbangkan upload test report juga saat hijau |
| **D-02** | Penyebab pasti kegagalan run 13 (47642864790) | UI-UX-AUDIT.md §9: tidak teridentifikasi (log 403, artefak tidak terunggah) | Tidak bisa ditutup retroaktif; bila failure serupa muncul, bandingkan baris log, jangan asumsikan flake |
| **D-03** | Apakah `testDebugUnitTest` CI menjalankan task test `domain` + `core/common` (bukan hanya `app`)? | Workflow menjalankan `./gradlew testDebugUnitTest` tanpa filter modul — secara Gradle, semua modul Android ikut; tetapi belum ada bukti log per modul | Verifikasi dari log CI Stage 10 |
| **D-04** | Lapisan test apa untuk Stage 3–8: instrumented (emulator CI) vs Robolectric vs Compose-test JVM? | 0 dari ketiganya hari ini; workflow tanpa emulator | Keputusan Stage 2 (arsitektur) + Stage 10; catat biaya runner emulator (android/ci.md: butuh akselerasi HW) |
| **D-05** | Versi skema SQLDelight efektif (angka) | 20 file migrasi ada; kode generated tidak ada di disk | Agent 08 tentukan saat menulis migrasi pertama (Stage 3) |

---

## 8. Sumber yang dibaca (Stage 0, Agent 12)

- `~/workspace/user/files/TASK_1.md` (penuh), `TASK_2.md` (penuh —
  Stage 0 exit criteria, Stage 9/10, template acceptance F01–F30,
  Wave A–F).
- `~/workspace/BacaBareng/AGENTS.md` (penuh).
- `~/workspace/BacaBareng/docs/DECISIONS.md` (penuh — khusus butir 20:
  Gradle lokal diblokir; butir 10, 12, 19, 21).
- `~/workspace/BacaBareng/docs/SKILLS-FEATURE-EXPANSION.md` (penuh —
  §3 baris Agent 12, §2.1 testing-setup, §5 gap skill, §6 peringatan).
- `~/workspace/BacaBareng/docs/UI-UX-AUDIT.md` §7–§9 (test baru,
  belum terverifikasi, hasil CI run 12/13).
- `~/workspace/custom-skills/android_phase_ci_verification/SKILL.md`
  (penuh, 59 baris — checklist sweep + cara baca verdict CI).
- `skills-all/6769skills/learned/android__skills__testing-setup/SKILL.md`
  (penuh, 209 baris — Step 2 Hilt **diabaikan**, Metro + Injekt).
- `skills-all/openclaw-easy/learned/testing-patterns/SKILL.md` (penuh),
  `test-driven-development/SKILL.md` (penuh),
  `android/SKILL.md` + `android/testing.md` + `android/ci.md` (penuh).
- Disk repo: `git log/status/ls-remote`, `settings.gradle.kts`,
  `app/build.gradle.kts`, `domain/build.gradle.kts`,
  `core/common/build.gradle.kts`, `gradle/libs.versions.toml`,
  `gradle/bacabareng.versions.toml`, `gradle/build-logic/.../Project.kt`,
  `.github/workflows/build.yml`, seluruh `src/test` (24 file),
  `data/src/main/sqldelight/**` (skema + 20 migrasi).

## 9. Laporan kembali ke koordinator (Agent 00)

- **Total test per modul (disk, dihitung ulang): app 80 metode / 94
  invokasi (17 file); domain 93 metode (5 file); core/common 23 metode
  (2 file); modul lain 0. Total repo: 196 metode / 210 invokasi, 0
  skipped.** Framework: JUnit Jupiter 6.1.3 + Kotest 6.2.7 + MockK
  1.14.13 + coroutines-test; hanya unit JVM; 0 instrumented/UI/Robolectric.
- **3 gap QA terbesar:** (1) migrasi skema 20 file tanpa satu pun test
  data; (2) nol UI/instrumented test + runtime device belum dilakukan
  untuk rombakan UI/UX; (3) 13 layanan tracker 0 test + fixture scraper
  snapshot 2026-12-06 yang akan basi.
- **Batasan verifikasi:** Gradle lokal diblokir (DECISIONS #20) — saya
  mengeksekusi NOL test; CI satu-satunya mesin verifikasi; angka CI
  run terakhir tidak saya query ulang live (gh tidak terautentikasi,
  MCP GitHub tanpa tool Actions) dan diskrepansi D-01 (94 vs 210)
  terbuka untuk Stage 10.
- **Baseline failure teratasi (terpisah dari failure baru):** run 12
  spotless (diperbaiki `7839a2eab0`), run 13 unit test gagal penyebab
  tak diketahui (diperbaiki `0c8c9c81`/`93c91c18`); run terakhir
  47652867675 SUCCESS.
- **Tidak ada** perubahan kode produksi, commit, atau push dari Agent 12
  di stage ini. Satu-satunya file yang saya tulis adalah dokumen ini.
