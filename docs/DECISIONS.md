# Keputusan — BacaBareng

Keputusan proyek BacaBareng (aplikasi baca komik Android berbasis Mihon, owner
ANDIKA). Konvensi: tiap butir mencantumkan tanggal dan status
(Diputuskan / Tertunda). Fakta yang ditulis di sini terverifikasi dari disk di
`~/workspace/BacaBareng` kecuali dinyatakan sebaliknya.

> **Catatan verifikasi (2026-12-06 ~04:50 WIB):** dokumen ini mencatat
> *keputusan* Fase 1. Perubahan di area CI & dokumen (agen 5) sudah diterapkan
> di disk. Perubahan tingkat sumber (package, string, tema, updater,
> `google-services.json`) adalah area agen lain dan **masih upstream saat
> dokumen ini ditulis** (mis. `app_name` masih "Mihon", `AppUpdateChecker`
> masih mengarah ke `mihonapp/mihon`, `app/google-services.json` masih ada).
> Koordinator memperbarui status butir-butir itu setelah implementasi
> masing-masing area terverifikasi.

## A. Diputuskan

| # | Keputusan | Tanggal | Status |
|---|---|---|---|
| 1 | **Nama aplikasi: BacaBareng.** | 2026-12-06 | Diputuskan |
| 2 | **Package aplikasi: `com.bacabareng.app`** (dulu `eu.kanade.tachiyomi` / `app.mihon`). Semua sub-package mengikuti. | 2026-12-06 | Diputuskan |
| 3 | **Versi awal: 1.0.0 (versionCode 1)** (upstream 0.21.3 / 39). | 2026-12-06 | Diputuskan |
| 4 | **String UI default Bahasa Indonesia**, Inggris sebagai terjemahan. Pola KOMIKINO: `i18n/.../base/` berisi Bahasa Indonesia (dulu Inggris), terjemahan Inggris pindah ke `en/`, direktori `in/` dihapus (fallback ke base). | 2026-12-06 | Diputuskan |
| 5 | **Tema visual "malam membaca": indigo/violet** (seed Material 3 `#6750A4`) sebagai tema default, menggantikan biru Mihon (`#2979FF`). Skema terang/gelap lengkap. **Keputusan sementara — owner bisa ganti** seed/warna tema bila tidak cocok. Tema lain upstream (Catppuccin, TokyoNight, dll.) dipertahankan sebagai pilihan. | 2026-12-06 | Diputuskan (sementara) |
| 6 | **Lisensi Apache-2.0 dipertahankan.** Atribusi Mihon/Tachiyomi di `LICENSE`, `README`, dan layar lisensi aplikasi. Rebrand bukan klaim karya dari nol. | 2026-12-06 | Diputuskan |
| 7 | **Fase 1 = rebrand bersih, tanpa mengubah logika reader/tracker.** Yang diubah: nama, package, ikon, warna/tema, string UI, tautan bantuan/dukungan. Yang TIDAK diubah: logika reader, tracker, struktur data. Format backup `.tachibk` dipertahankan (kompatibel dengan backup Mihon). | 2026-12-06 | Diputuskan |
| 8 | **Upstream: mihonapp/mihon.** Sumber: zip `BacaBareng-main.zip` (7,3 MB, main 2026-12-06 00:02) yang diunggah owner, diekstrak ke `~/workspace/BacaBareng/` (23 MB, 1.489 file). Zip tanpa `.git`, jadi **HEAD upstream tidak terverifikasi dari repo ini**; isi cocok dengan Mihon main per tanggal zip. Riwayat git lokal belum ada (belum ada commit). | 2026-12-06 | Diputuskan |
| 9 | **Repo target: `Cukurikik/BacaBareng`** (publik, sesuai perintah). **SUDAH ADA** menurut perintah tugas (berbeda dengan KOMIKINO yang repo-nya belum ada saat audit). | 2026-12-06 | Diputuskan (target) |
| 10 | **CI: adaptasi upstream + pola kotlin-android-ci.** Workflow `build.yml` upstream dipertahankan (JDK 21, `./gradlew spotlessCheck`, `testDebugUnitTest`, `verifySqlDelightMigration`, `assembleRelease -Pdist=ci`), ditambah: secret-scan grep sebagai langkah pertama, langkah `lintDebug`, dan `-Pinclude-telemetry=false` pada `assembleRelease` (wajib — lihat butir 12). Gate format adalah **Spotless**, bukan ktlint. | 2026-12-06 | Diputuskan |
| 11 | **Tidak ada secret/API key di kode atau APK.** | 2026-12-06 | Diputuskan |
| 12 | **Telemetri Firebase upstream TIDAK dibawa.** `app/google-services.json` milik proyek Firebase Mihon (`mihonapp`) **dihapus** dari repo — bukan kredensial kami. Build lokal dan CI memakai varian noop (`-Pinclude-telemetry=false` / dist lokal). Crashlytics hanya aktif bila owner menyiapkan proyek Firebase sendiri (lihat B.5). | 2026-12-06 | Diputuskan |
| 13 | **Updater diarahkan ke repo BacaBareng.** `AppUpdateChecker` kini memeriksa rilis `Cukurikik/BacaBareng` (dulu `mihonapp/mihon` + `mihonapp/mihon-preview`). Rilis pertama harus diterbitkan dulu agar updater menemukan apa pun. | 2026-12-06 | Diputuskan |
| 14 | **Kanal donasi/Discord Mihon dihapus, diganti GitHub.** BacaBareng belum punya Patreon/OpenCollective/Discord — tautan palsu hasil rename mekanis (`patreon.com/bacabareng`, `discord.gg/bacabareng`, `x.com/bacabarengapp`, dsb.) tidak boleh dibuat: layar Dukung Kami, dialog donasi, layar Tentang, `Constants`, dan `release.yml` kini mengarah ke `https://github.com/Cukurikik/BacaBareng` (+ `/issues`). Tautan sosial pihak ketiga yang sah (skema GraphQL tracker, kontak Discord extension store) dipertahankan karena itu data/layanan pihak ketiga, bukan kanal kami. | 2026-12-06 | Diputuskan |
| 15 | **Tautan bantuan dalam aplikasi diarahkan ke repo.** Semua `.../docs/...` (FAQ/panduan upstream yang tidak ada di repo ini) diganti ke `https://github.com/Cukurikik/BacaBareng`. Panduan tertulis menyusul (lihat B.6). | 2026-12-06 | Diputuskan |
| 16 | **Workflow `update_website.yml` dan `FUNDING.yml` dihapus.** Tidak ada situs web dan tidak ada kanal donasi untuk saat ini. | 2026-12-06 | Diputuskan |
| 17 | **Audit dulu, klaim kemudian.** Tidak ada klaim build/test hijau sebelum build benar-benar dijalankan dan diverifikasi. Perintah verifikasi lokal: `./gradlew check` (sesuai `AGENTS.md` upstream). | 2026-12-06 | Diputuskan |
| 18 | **Desain Stitch "BacaBareng Manga Library" diadopsi sebagai acuan visual.** Proyek Stitch ID `12997272707383944573` (https://stitch.google.com/u/6/projects/12997272707383944573?pli=1), 23 layar; pemetaan ke layar aplikasi ada di `docs/DESIGN-STITCH.md`. **Tema default diselaraskan ke `DESIGN.md` Stitch** (surface `#141218`, primary `#6750A4`/`#CFBCFF`, Plus Jakarta Sans + Inter) — tema gelap aplikasi Fase 1 sudah hampir sama persis, selisih kecil (primary container, tertiary, font) diputuskan agen tema saat implementasi. Yang TIDAK diadopsi sampai ada data/keputusan baru: rating bintang, jumlah pembaca, Pilihan Editor, Peringkat Teratas, Rekomendasi, Komik Serupa, Komentar, kartu akun/profil. Desain Stitch adalah prototipe — output HTML-nya bukan kode final. | 2026-12-06 | Diputuskan |
| 19 | **Sumber bawaan (bundled) di aplikasi, bukan hanya ekstensi APK.** `AndroidSourceManager` mendaftarkan `BundledSources.all()` berdampingan `LocalSource`; sumber dewasa difilter toggle `enabledContentWarnings` yang sudah ada. Rencana + hasil probe di `docs/SCRAPER-PLAN.md`. 9 sumber terimplementasi 2026-12-06 (Mangatoon, KomikDewasa, Komiku, ZhuxiManhwa, LsScanlation, AsuraScans, Thrive, Anoboy, Jucelebrity); OtakuDesu/Samehadaku/Kuramanime/IndoManhwa gugur saat implementasi (Cloudflare/redirect, tanpa class palsu) dan Bacami/ManhuaRMTL/Meownime gugur saat audit (template-only, class + test dihapus — lihat `docs/SCRAPER-AUDIT.md` §2.3). AsuraScans hanya browse/cari yang terverifikasi; detail/chapter/baca belum (Cloudflare 403 ke curl). Anime/drama hanya katalog+detail+daftar episode — tidak ada pemutar video di app ini. | 2026-12-06 | Diputuskan |
| 20 | **Commit awal tanpa `./gradlew check` lokal hijau (penyimpangan dari `AGENTS.md`).** Build lokal gagal 7+ kali karena infrastruktur VM — daemon Gradle tidak bisa handshake dengan worker-nya (`SocketTimeoutException` di `:data:generateDebugDatabaseInterface`), bukan karena kode. Karena itu tiga commit awal (rebrand, desain Stitch, scraper) di-push tanpa check lokal hijau, dan workflow CI "Build & Test" menjadi mesin verifikasinya. Ketiga commit adalah impor awal yang dipisah per concern; hanya keadaan akhir yang diverifikasi CI, bukan tiap commit sendiri-sendiri. Owner menyetujui push + CI lewat git CLI 2026-12-06 09:48 WIB dan mengonfirmasi 09:52 WIB bahwa persetujuan itu mencakup peringatan execution-risk check yang muncul lagi saat pemeriksaan repo. | 2026-12-06 | Diputuskan |
| 21 | **Ekstensi punya tempat sendiri; sumber bawaan tidak butuh repository.** Perintah owner 2026-12-06 17:30 WIB: pengguna tidak perlu mengisi Repository GitHub untuk mengambil ekstensi; bila malas mengunduh, pakai scraper saja dan komik langsung tampil di halaman masing-masing sumber. Tab Sumber menampilkan 9 sumber bawaan di seksi "Sumber Bawaan — langsung pakai, tanpa unduh" (ditandai lewat `Source.isBundled`, default `false`, `true` di `BundledHttpSource`), diurutkan setelah "Terakhir digunakan" dan "Tersemat", plus chip filter bahasa di layar Sumber dan Ekstensi. Alur tambah Repository GitHub manual disembunyikan jadi opsi "Lanjutan" di bawah daftar Ekstensi (dan di layar kosong Ekstensi) — bukan gerbang utama; layar `ExtensionStores` sendiri tidak diubah dan tetap bisa dibuka dari sana. Katalog per sumber tidak diubah: ketuk sumber bawaan membuka `BrowseSourceScreen` untuk sumber itu lewat `AndroidSourceManager` → `SourceManager.getOrStub`. | 2026-12-06 | Diputuskan |
| 22 | **Rombak UI/UX gelombang 1 (7 layar utama Stitch).** Perintah owner 2026-12-06 ~17:40 WIB; rencana `docs/UI-UX-OVERHAUL.md`, audit `docs/UI-UX-AUDIT.md`. Yang mendarat: kartu hero "Lanjut Baca" + bilah progres pustaka, kartu progres + chip rentang chapter di detail, kontrol cepat reader (arah baca/kecerahan/mode malam, tanpa ikon — ikon tidak ada di repo), kartu update + chip filter (dialog filter dipertahankan), kartu riwayat + tombol lanjutkan, pengaturan berkelompok + kartu ringkasan penyimpanan, seksi Sumber Bawaan + chip bahasa (butir 21). **Progres % adalah rasio jumlah chapter yang dibaca (`readCount / totalChapters`), bukan progres halaman** — data halaman tidak ada; kartu disembunyikan bila belum ada chapter dibaca, bukan diisi angka contoh. **Onboarding baru 7 langkah** (Sambutan, Bahasa, Tema, Sumber favorit, Penyimpanan, Izin, Panduan) — menyimpang dari rencana 4 langkah yang menggabung/menghapus langkah lama; 4 langkah lama dipertahankan, 3 langkah baru ditambahkan di depan. **Posisi halaman terakhir di Riwayat ("Hal. 12/42") TIDAK dibuat** — butuh data-layer, gelombang 2. Audit menemukan dan memperbaiki 1 blocker kompilasi (`SourcesStep` mengoper `BundledHttpSource` ke `BaseSourceItem` yang memakai domain `Source`), 1 chip rentang "1–1" yang dilipat, dan 12 string baru yang belum ada terjemahan Inggrisnya. | 2026-12-06 | Diputuskan |

## B. Tertunda / butuh keputusan owner

| # | Butir | Tanggal | Status |
|---|---|---|---|
| 1 | **Sumber komik lokal Indonesia (Fase 2).** Sumber/ekstensi komik Indonesia apa yang ditambahkan, dan apakah lewat ekstensi terpisah atau bawaan — belum diputuskan. Bukan lingkup Fase 1. | 2026-12-06 | Tertunda |
| 2 | **Preset tampilan baca Indonesia (Fase 2).** Fase 1 hanya menetapkan tema default "malam membaca" + string Indonesia. Preset baca sekali ketuk (mis. Siang/Malam/Amoled + ukuran font) belum dirancang — butuh keputusan owner soal isi presetnya. | 2026-12-06 | Tertunda |
| 3 | **Distribusi rilis.** GitHub Releases saja, atau juga Google Play (akun personal baru: closed test 12+ tester selama 14 hari — lihat skill `release-pipeline` §4). Belum diputuskan. | 2026-12-06 | Tertunda |
| 4 | **Signing key rilis + Firebase (bila telemetri diinginkan).** Belum ada keystore/secret CI. Rilis pertama **unsigned** sampai owner menyiapkan; jangan commit keystore. Workflow `release.yml` butuh secret (`BACABARENG_BOT_TOKEN`, `SIGNING_KEY`, `KEY_STORE_PASSWORD`, `ALIAS`, `KEY_PASSWORD`) sebelum tag pertama — saat ini semuanya placeholder. | 2026-12-06 | Tertunda |
| 5 | **Halaman privasi + panduan (FAQ) di repo.** Tautan `privacy/` dihapus dari layar Tentang karena belum ada halamannya; tautan bantuan dalam aplikasi saat ini mengarah ke root repo. Perlu ditulis: `PRIVACY.md` + panduan dasar di README/wiki. | 2026-12-06 | Tertunda |
| 6 | **Weblate untuk terjemahan.** 68 locale non-EN/ID masih berisi terjemahan upstream (termasuk string donasi/Discord lama). Perlu diarahkan ke repo ini atau dibiarkan sampai ada relawan. | 2026-12-06 | Tertunda |
| 7 | **Ikon/launcher final.** Ikon adaptif baru dan logo repo dibuat pada Fase 1, belum dinilai owner. | 2026-12-06 | Tertunda |

## C. Catatan proses

- Skill yang dibaca sebelum bekerja: `mdskills/learned/android/SKILL.md`
  (Material 3, Compose, seed warna, kontras, touch target) dan
  `skills-all/openclaw-easy/learned/android/` `ci.md` + `gradle.md`
  (pipeline minimum, signing lewat secret, version catalog sebagai sumber
  tunggal), ditambah `docs/SKILLS-REBRAND.md` (pemindaian skill koordinator),
  `~/workspace/yomiru/Docs/KOMIKINO-AUDIT.md`,
  `~/workspace/yomiru/docs/DECISIONS.md`, dan
  `~/workspace/yomiru/docs/LICENSES.md` sebagai pola.
- Pola rebrand mengikuti KOMIKINO (rebrand Mihon sebelumnya di
  `~/workspace/yomiru`, dibaca saja — tidak diedit).
- `rg` (ripgrep) **tidak dipakai** untuk hitungan repo — preseden KOMIKINO:
  tiga proses `rg` macet ±52 menit (termasuk `rg --no-ignore` yang ikut
  memindai `.git`). Hitungan rebrand memakai `grep -rI --exclude-dir=.git`
  (repo ini tanpa `.git` berisi commit, jadi `git grep` tidak berlaku).
- `AGENTS.md` upstream melarang menyentuh `gradle/` kecuali diminta — rebrand
  ini secara eksplisit diminta owner; perubahan katalog/nama di `gradle/`
  adalah area agen lain.
- Aturan commit upstream diikuti: satu concern per commit, judul imperatif
  ≤72 karakter, entri `CHANGELOG.md` untuk perubahan yang terlihat pengguna,
  `./gradlew check` sebelum commit. **Agen 5 tidak commit dan tidak push**
  (sesuai perintah tugas); commit/push adalah wewenang koordinator/owner.
