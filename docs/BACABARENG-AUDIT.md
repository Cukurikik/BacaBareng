# BACABARENG — Audit Basis Mihon (Fase 0)

Tanggal audit: 2026-12-06 ~04:55 WIB (data dikumpulkan 2026-12-06 04:40–04:55 WIB).
Auditor: Agen 5 — CI & Dokumen.
Nama akhir: **BacaBareng**.
Repo target: `Cukurikik/BacaBareng` — **SUDAH ADA** (menurut perintah tugas).
Package target: `com.bacabareng.app`. Versi target: 1.0.0 (versionCode 1).

## 1. Sumber yang diaudit

| Item | Nilai terverifikasi |
|---|---|
| Upstream | `mihonapp/mihon` (publik, Apache-2.0) |
| Clone lokal | `~/workspace/BacaBareng` (ekstrak zip, bukan clone git) |
| Sumber | Zip `BacaBareng-main.zip` (7,3 MB, main 2026-12-06 00:02) yang diunggah owner, diekstrak ke `~/workspace/BacaBareng/` |
| HEAD | **Tidak terverifikasi** — zip tanpa `.git`, tidak ada commit lokal (`git log` gagal: branch `main` belum punya commit). Isi cocok dengan Mihon main per tanggal zip |
| Ukuran disk | 35M |
| File (di luar `.git`) | 1.489 |
| File Kotlin | 944 (`.kt`) |
| File test | 11 `*Test.kt`; direktori test: `app/src/test`, `core/common/src/test`, `domain/src/test`, `app/src/main/java/eu/kanade/test` |
| Lisensi | Apache License 2.0 (`LICENSE`, kepala file terverifikasi) |

## 2. Struktur modul (18 modul, `settings.gradle.kts`)

`rootProject.name = "Mihon"` — akan jadi `"BacaBareng"`.

`:app`, `:baseline-profile`, `:core-metadata`, `:core:archive`, `:core:common`,
`:core:metro`, `:core:navigation`, `:data`, `:domain`, `:i18n`,
`:icons:custom-material-symbols`, `:icons:material-symbols`, `:icons:simple-icons`,
`:presentation-core`, `:presentation-widget`, `:source-api`, `:source-local`,
`:telemetry`.

Build-logic: `gradle/build-logic` (convention plugin `mihon.plugins.*`).
Katalog versi: `gradle/libs.versions.toml` (233 baris) + `gradle/mihon.versions.toml`
(16 baris: SDK + plugin).

## 3. Konfigurasi build (`app/build.gradle.kts`)

| Item | Upstream (Mihon) | Target (BacaBareng) |
|---|---|---|
| `namespace` | `eu.kanade.tachiyomi` | `com.bacabareng.app` |
| `applicationId` | `app.mihon` | `com.bacabareng.app` |
| `versionName` / `versionCode` | `0.21.3` / 39 | `1.0.0` / 1 |
| minSdk / targetSdk / compileSdk | 26 / 36 / 37.2 (`gradle/mihon.versions.toml`) | dipertahankan 26 / 36 / 37.2 |
| NDK | 29.0.14206865 | dipertahankan |
| Build type | debug (`.dev`), release (R8 + shrink), `foss` (`.foss`), `nightly` (`.debug`), `benchmark` | dipertahankan, sesuaikan nama bila perlu |
| ABI split | armeabi-v7a, arm64-v8a, x86, x86_64 + universal APK | dipertahankan |
| Signing | `keystore.properties` (tidak di-commit) atau env `MIHON_GITHUB_RELEASE` + `storeFile`/`storePassword`/`keyAlias`/`keyPassword` | TIDAK ada secret di repo; release unsigned sampai owner menyiapkan signing |
| DI | Metro 1.6.1 + Injekt 1.16.1 (bukan Hilt) | dipertahankan |
| Format check | Spotless (`./gradlew spotlessCheck`) | dipertahankan — JANGAN ganti ke ktlint |
| Telemetri | Firebase Crashlytics, opsional via `Config.includeTelemetry` | dipertahankan apa adanya di Fase 1 |

Toolchain: Gradle wrapper 9.9.3, Java 21 (`.github/.java-version`), Kotlin 2.5.0,
AGP 9.5.3, Compose BOM 2026.12.00, `gradle.properties` (`org.gradle.caching=true`,
`parallel=true`, `isolated-projects=true`, `jvmargs=-Xmx4g`).

## 4. Dependensi utama (`gradle/libs.versions.toml`, terverifikasi dari file)

- Compose BOM 2026.12.00, Activity Compose 1.13.0, Lifecycle 2.11.1, Navigation3 1.2.2, Paging 3.5.3
- Coil 3.6.3, Jsoup 1.24.1, OkHttp (bundle), kotlinx-coroutines 1.11.0, kotlinx-datetime 0.8.0, kotlinx-serialization 1.13.0
- Apollo GraphQL 5.2.0 (AniList, Kitsu, Shikimori, Suwayomi) — paket `mihon.graphql.*`
- Room/SQLite 2.7.1 (via androidx-sqlite), SQLDelight (migrasi diverifikasi di CI)
- WorkManager 2.12.0, Firebase BOM 35.2.0 + Crashlytics 3.0.8, MaterialKolor 5.0.1
- Test: JUnit 6.1.3, MockK 1.14.13, Kotest assertions 6.2.7, kotlinx-coroutines-test
- Kualitas: ktlint 1.8.0 (versi katalog; gate yang dipakai adalah Spotless), AboutLibraries 15.3.0, LeakCanary 2.14

Daftar lengkap + lisensi tiap library ada di `docs/LICENSES.md` (versi
terverifikasi dari katalog; lisensi tiap dependensi belum dicek satu per satu
— ditandai di dokumen itu).

## 5. CI upstream (`.github/workflows/`)

| Workflow | Isi (terverifikasi) |
|---|---|
| `build.yml` ("Build & Test") | `ubuntu-26.04`, JDK 21 (Temurin, via `.java-version`), `gradle/actions/setup-gradle` v6.4.1 (cache key `GRADLE_ENCRYPTION_KEY`), Dependency Review (PR), `./gradlew spotlessCheck`, `./gradlew testDebugUnitTest`, `./gradlew verifySqlDelightMigration`, `assembleRelease -Pdist=ci`, upload APK arm64 + mapping. Concurrency cancel-in-progress. Trigger: push ke `main` + PR (kecuali `**.md`, `fastlane/**`, strings i18n non-base). |
| `release.yml` ("Release") | Job Extract tag + Build + Build (FOSS); `./gradlew assembleRelease -Pdist=github`, decode signing keystore dari secret, rename + upload APK. |
| `update_website.yml` | Pemeliharaan situs (tidak relevan untuk Fase 1 — dihapus). |

Catatan: tidak ada `ktlint` CLI di CI upstream — gate format adalah **Spotless**.
Perintah verifikasi lokal menurut `AGENTS.md` upstream: `./gradlew check` sebelum
commit, jangan skip/disable check.

Perubahan CI pada Fase 1 (agen 5, sudah diterapkan di disk): secret-scan grep
sebagai langkah pertama `build.yml`, langkah `lintDebug` + upload laporan lint,
`-Pinclude-telemetry=false` pada `assembleRelease`; `release.yml` diarahkan ke
`Cukurikik/BacaBareng` (token `BACABARENG_BOT_TOKEN`, nama APK `bacabareng-*`).

## 6. Identitas & string

- `app_name = "Mihon"` di `i18n/src/commonMain/moko-resources/base/strings.xml`
  (satu-satunya sumber nama aplikasi; `AndroidManifest.xml` memakai `@string/app_name`).
- i18n: 70 direktori locale di `i18n/src/commonMain/moko-resources/` (termasuk `base` dan `in`).
  Konvensi target (harimu-android-dev §6): **Bahasa Indonesia default**, Inggris sebagai terjemahan.
- Tema: `Theme.Tachiyomi` / `Theme.Tachiyomi.SplashScreen` (manifest); warna/tema
  Material 3 — target "malam membaca" indigo/violet (token primitive → semantic → component).
- Ikon launcher: adaptive icon `app/src/main/res/mipmap/ic_launcher.xml` +
  `drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`,
  `ic_launcher_monochrome.xml` — ikon baru BacaBareng wajib dibuat (belum ada).
- `fastlane/metadata/android/en-US/`: title, short/long description, feature graphic,
  icon, 4 screenshot — wajib diganti untuk BacaBareng (atau dihapus bila tidak dipakai).

## 7. Manifest — titik rebrand (`app/src/main/AndroidManifest.xml`)

- `android:theme="@style/Theme.Tachiyomi"` → tema BacaBareng.
- Deep link lama: `tachiyomi://add-repo`, `mihon://extension-store`,
  `mihon://{anilist,bangumi,mangabaka,myanimelist,shikimori,hikka}-auth`,
  `app.mihon://comick-auth` → skema `bacabareng://` + `com.bacabareng.app://comick-auth`.
- Aksi: `eu.kanade.tachiyomi.SEARCH` → `com.bacabareng.app.SEARCH`.
- FileProvider authority `${applicationId}.provider` dan Shizuku `${applicationId}.shizuku`
  — otomatis ikut `applicationId` baru.
- Backup: pola path `.*\.tachibk` — format backup dipertahankan (kompatibilitas file lama),
  diputuskan di `docs/DECISIONS.md` bila diubah.

## 8. Hitungan rebrand (via `grep -rI --exclude-dir=.git`, 2026-12-06 ~04:40 WIB)

| Pola | File (sebelum) | Kemunculan (sebelum) |
|---|---|---|
| `mihon` (case-insensitive) | 455 | 3.005 |
| `eu.kanade.tachiyomi` | 546 | 1.982 |

Catatan metode: `rg` (ripgrep) TIDAK dipakai di repo ini — preseden KOMIKINO:
tiga proses `rg` macet ±52 menit (termasuk `rg --no-ignore` yang ikut memindai
`.git`). `git grep` juga tidak berlaku di sini karena repo lokal belum punya
commit (zip tanpa `.git`). Hitungan memakai `grep -rI --exclude-dir=.git`
(~3 detik). Angka "sebelum" diukur agen 5 sebelum mengedit file areanya.

### 8a. Hitungan sesudah — area agen 5 (CI & dokumen), 2026-12-06 ~04:55 WIB

| File | `mihon` sebelum → sesudah | `tachiyomi` sebelum → sesudah | Keterangan |
|---|---|---|---|
| `.github/workflows/build.yml` | 0 → **0** | 0 → **0** | Bersih |
| `.github/workflows/release.yml` | 32 → **0** | 0 → **0** | Bersih; token & nama APK diganti |
| `.github/workflows/update_website.yml` | 2 → **dihapus** | 0 → **dihapus** | File dihapus (trash, bisa dipulihkan) |
| `.github/FUNDING.yml` | 1 → **dihapus** | 0 → **dihapus** | File dihapus (trash, bisa dipulihkan) |
| `README.md` | 16 → **5** | 0 → **4** | Sisa = atribusi Mihon/Tachiyomi yang disengaja |
| `CHANGELOG.md` | 635 → **635** | 5 → **5** | Riwayat upstream dipertahankan; entri baru 1.0.0 = 0/0 |
| `CODE_OF_CONDUCT.md` | 1 → **0** | 0 → **0** | Bersih |
| `CONTRIBUTING.md` | 9 → **0** | 1 → **0** | Bersih |
| `docs/DECISIONS.md` | — → **12** | — → **2** | Baru; sisa = rujukan upstream/package yang disengaja |
| `docs/LICENSES.md` | — → **5** | — → **2** | Baru; sisa = nama proyek/fork upstream yang disengaja |

Total area agen 5 (di luar riwayat `CHANGELOG.md`): `mihon` 696 → **22**,
`tachiyomi` 6 → **8** (naik karena dokumen baru menyebut `Theme.Tachiyomi`
dan `eu.kanade.tachiyomi` sebagai nama lama yang diganti — rujukan, bukan sisa
rebrand). Sisa `mihon`/`tachiyomi` di area ini seluruhnya **disengaja**:
atribusi upstream, riwayat changelog, dan rujukan nama lama di dokumen
keputusan/lisensi.

### 8b. Hitungan repo-wide (snapshot, 2026-12-06 ~04:55 WIB)

| Pola | File | Kemunculan |
|---|---|---|
| `mihon` (case-insensitive) | 447 | 2.943 |
| `eu.kanade.tachiyomi` | 546 | 1.982 |

Repo-wide turun 62 kemunculan / 8 file dari angka sebelum — sebagian dari
area agen 5, sebagian dari agen lain yang bekerja paralel di area masing-masing
saat snapshot ini diambil. Angka repo-wide akan terus berubah sampai semua agen
Fase 1 selesai; hitungan final menjadi tanggung jawab koordinator setelah
rebrand sumber selesai.

### 8c. Hitungan final koordinator (2026-12-06 ~05:03 WIB, semua 5 agen selesai)

| Pola | File | Kemunculan | Sebelum → sesudah |
|---|---|---|---|
| `mihon` (case-insensitive) | 50 | **830** | 455 / 3.005 → **50 / 830** |
| `tachiyomi` (case-insensitive) | — | **32** | 12.391 → **32** |
| `eu.kanade.tachiyomi` | 3 file docs | **7** | 546 / 1.982 → **7** (semua di `docs/`) |
| `app.mihon` | 3 file docs | **4** | 6 / 8 → **4** (semua di `docs/`) |

Rincian sisa `mihon` (830): `CHANGELOG.md` 635 (riwayat upstream, dipertahankan),
`docs/` 51 (rujukan nama lama + atribusi, disengaja — termasuk 2 di
`docs/SKILLS-DESIGN.md`, dokumen pemindaian skill design paralel yang ditulis
koordinator lain ke folder yang sama, bukan bagian Fase 1), locale `i18n/`
non-base/non-en ~130 (terjemahan upstream, preseden KOMIKINO B.7: dibiarkan),
`README.md` 5 + `fastlane/.../changelogs/1.txt` 1 (atribusi), `ShellInterface.kt`
1 (header copyright "Copyright 2024 Mihon Open Source Project", dipertahankan
per DECISIONS #6). **Di luar CHANGELOG/docs/locale/README/atribusi: 0.**
Sisa `tachiyomi` (32): `docs/` 22 + `CHANGELOG.md` 5 + `README.md` 4
(atribusi/rujukan), `presentation-widget` 0 setelah perbaikan koordinator
(`tachiyomi.presentation.widget.*` → `bacabareng.presentation.widget.*`,
`@color/tachiyomi_*` → `@color/bacabareng_*`).
Perbaikan koordinator di luar agen: `.github/ISSUE_TEMPLATE/*.yml`
(`Mihon` → `BacaBareng`, versi 0.21.3 → 1.0.0, `mihon.app` →
`github.com/Cukurikik/BacaBareng`, 13 kemunculan → 0).
File `.kt` tetap **944**, `.kts` tetap **22** (tidak ada file kode hilang/tambah).
`git status`: 1.527 entri, **0 commit** (lihat §9.3 — commit ditahan karena
`./gradlew check` tidak bisa jalan di VM ini).

## 9. Blocker & risiko (per 04:55 WIB)

1. **Repo lokal tanpa riwayat git.** Zip tanpa `.git` → tidak ada commit,
   tidak ada HEAD upstream yang terverifikasi, `git grep`/`git diff` tidak
   berlaku. Koordinator perlu `git init` + commit awal sebelum push ke
   `Cukurikik/BacaBareng`. Jangan klaim SHA upstream.
2. **Push belum bisa diverifikasi** sampai blocker (1) selesai — jangan klaim
   URL repo sebagai sudah berisi kode (repo disebut SUDAH ADA menurut perintah
   tugas, belum diverifikasi live oleh agen ini).
3. **Build lokal TIDAK BISA dijalankan — `./gradlew check` GAGAL karena infra VM,
   bukan kode (2026-12-06 ~05:03 WIB, koordinator).** AGENTS.md melarang commit
   sebelum `./gradlew check` hijau, jadi **TIDAK ADA commit** (repo tetap 0 commit,
   1.527 entri `git status`). Yang dicoba, semua dengan JDK 21 Temurin
   (`~/workspace/toolchain/jdk-21`) + Android SDK
   (`~/workspace/toolchain/android-sdk`, hanya platform android-36 +
   build-tools 36.0.0; compileSdk proyek 37.2 belum terinstal):
   (a) `./gradlew check -Pinclude-telemetry=false` (daemon default) — Gradle
   9.9.3 berhasil diunduh via curl (129 MB, 2 mnt 5 dtk; wrapper gagal timeout
   10 dtk) lalu `FAILURE: Could not connect to the Gradle daemon` (daemon
   pid 379854, sehat, health check tiap 10 dtk, lalu exit 0 sendiri).
   (b) Retry `--no-daemon` + `-Djava.net.preferIPv4Stack=true` + Gradle home
   khusus — gagal identik (daemon pid 389222; log:
   "Daemon will be stopped ... no longer found in the daemon registry").
   (c) Retry `--no-daemon` + `--max-workers=2` + `GRADLE_USER_HOME=/home/hatch/.gradle`
   — gagal identik dalam 39 dtk (daemon pid 2634, sehat).
   (d) Diagnostik `./gradlew help --no-daemon --info` — gagal identik:
   "Removing daemon from the registry due to communication failure", daemon
   `state=Busy` (daemon MENERIMA build, lalu komunikasi putus; 0 baris
   "Downloading", build tidak pernah mulai). Kontrol: `./gradlew --version
   --no-daemon` **BERHASIL** (Gradle 9.9.3, exit 0) — toolchain hidup, yang
   putus hanya koneksi client↔daemon saat build sungguhan. Pola sama persis
   dengan KOMIKINO (4x gagal, "daemon tak bisa konek"). Bukan error kompilasi:
   **0 test jalan, 0 error kode terlihat**. Log: `~/workspace/bacabareng-check3.log`
   (3,8 KB), `~/workspace/bacabareng-help-info.log` (5,5 KB);
   log `/tmp/bacabareng-check*.log` hilang saat runtime restart ~05:01 WIB.
   Jalan keluar: jalankan `./gradlew check` di mesin lain / CI GitHub
   (workflow `build.yml` sudah berisi secret-scan + lintDebug + Spotless +
   `-Pinclude-telemetry=false`), atau perbaiki koneksi daemon di VM ini;
   jangan commit sebelum salah satunya hijau.
4. **Jangan sentuh `gradle/`** (AGENTS.md upstream) kecuali diminta — rebrand
   applicationId/namespace/version TIDAK menyentuh build-logic.
5. **Satu concern per commit**, judul imperatif ≤72 karakter, entri `CHANGELOG.md`
   untuk perubahan yang terlihat pengguna (AGENTS.md upstream).
6. **Atribusi wajib**: Apache-2.0 dipertahankan; atribusi Mihon/Tachiyomi di
   LICENSE/README/layar lisensi aplikasi. Rebrand bukan klaim karya dari nol.
7. **Signing CI masih placeholder.** `release.yml` memakai secret
   (`SIGNING_KEY`, `KEY_STORE_PASSWORD`, `ALIAS`, `KEY_PASSWORD`,
   `BACABARENG_BOT_TOKEN`) yang belum ada — tag pertama akan gagal sampai
   owner menyiapkan secret tersebut. Rilis pertama unsigned.
8. **Tautan `AppUpdateChecker` di CONTRIBUTING.md dilepas.** Tautan dalam
   ke berkas updater tidak ditulis karena layout sumber hasil rebrand
   (agen lain) belum final saat dokumen ini ditulis — perbaiki tautannya
   setelah rebrand sumber selesai.

## 10. Fitur upstream (dari `README.md`, untuk konteks Fase 2)

Baca lokal; reader manga/webtoon/komik yang bisa dikonfigurasi; tracker MangaBaka,
MyAnimeList, AniList, Kitsu, MangaUpdates, Shikimori, Bangumi, Hikka; kategori;
tema terang/gelap; jadwal update pustaka; backup lokal/cloud; Android 8.0+.
Tautan Discord/Weblate/mihon.app wajib diganti dengan repo BacaBareng di Fase 1.
