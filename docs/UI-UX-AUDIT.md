# Audit Rombak UI/UX BacaBareng — Gelombang 1

Audit independen atas kerja 4 agen paralel (rencana + visual + ekstensi +
onboarding), dilakukan 2026-12-06 ~17:45 WIB oleh agen TEST > AUDIT >
PERBAIKI > CI. Yang diaudit: diff kerja terhadap HEAD `d805e60b29`
(33 file diubah + 9 file baru, 977 sisipan / 197 hapusan sebelum perbaikan
audit) beserta 8 file baru. Metode: baca seluruh diff, lacak tiap referensi
baru ke definisinya di disk, bandingkan string base vs en, grep pola
terlarang (`Color(0x`, `#hex`, Hilt, rating/komentar/komik serupa).

## Ringkasan

| Area | Hasil |
|---|---|
| Fitur hilang / perilaku berubah | 1 penyimpangan rencana (onboarding 7 langkah, bukan 4 — sesuai brief tugas), selebihnya tidak ada |
| String baru base + en | 12 dari 20 string baru belum ada di en — DIPERBAIKI audit |
| Data palsu | Tidak ada |
| Hardcode warna di luar tema | Tidak ada (malah 1 hardcode lama dihapus) |
| Hilt baru | Tidak ada |
| Kompilasi | 1 blocker: `SourcesStep` — DIPERBAIKI audit |
| Test baru | 22 test (8 + 6 + 6 + 2) + 1 test `isBundled` bawaan agen ekstensi |
| Spotless | 1 impor tak terpakai di file baru — DIPERBAIKI audit |

## 1. Fitur yang hilang / perilaku yang berubah

Tidak ada fitur yang dihapus dan tidak ada logika lama yang diubah
perilakunya — kecuali yang direncanakan di `docs/UI-UX-OVERHAUL.md` §6
(tombol Komentar memang tidak ada; rak Komik Serupa / rating / Pilihan
Editor memang tidak dibuat). Yang diperiksa satu per satu:

- **Pustaka:** kartu hero "Lanjut Baca" hanya tampil bila ada judul yang
  sudah mulai dibaca dan masih ada chapter belum dibaca; disembunyikan
  saat mencari atau memilih. Bilah progres di grid/list memakai rasio
  `readCount / totalChapters` (rasio chapter, bukan progres halaman —
  data halaman tidak ada; lihat §5). Grid/list di bawah hero tidak
  berubah; judul hero juga tetap muncul di grid (duplikasi visual yang
  sama seperti Stitch `pustaka_3`, bukan bug).
- **Detail:** kartu Progres Membaca hanya tampil bila ada chapter yang
  sudah dibaca; chip rentang hanya tampil bila chapter > 50. Semua aksi
  chapter (baca, unduh, tandai, bookmark) tidak berubah.
- **Reader:** kontrol cepat (arah baca, kecerahan, mode malam) menulis
  preferensi yang sama dengan dialog pengaturan reader
  (`customBrightnessValue` rentang -75..100 sama persis dengan
  `ColorFilterPage`; `invertedColors`; `setMangaReadingMode`). Dialog
  tetap ada sebagai tempat lengkapnya. Indikator halaman imersif tetap
  di tempat yang sama, hanya tampilannya jadi pill tema.
- **Update:** chip filter mencerminkan 4 preferensi yang sama dengan
  dialog filter, dan dialognya **dipertahankan** (`UpdatesTab` masih
  memakai `UpdatesFilterDialog`). Satu penyederhanaan: chip hanya
  beralih DISABLED ↔ ENABLED_IS — nilai ENABLED_NOT (kecualikan) hanya
  bisa diatur lewat dialog; mengetuk chip saat filter dalam keadaan
  ENABLED_NOT akan mematikannya. Bukan kehilangan fitur, tapi dicatat.
- **Riwayat:** kartu + tombol putar (lanjutkan) + hapus per baris;
  aksi-aksi lama (buka cover, favorit, hapus) dipertahankan.
  Posisi halaman terakhir ("Hal. 12/42") TIDAK dibuat — butuh
  data-layer, gelombang 2 (sesuai catatan agen visual).
- **Jelajahi / Ekstensi:** seksi "Sumber Bawaan" diurutkan setelah
  "Terakhir digunakan" dan "Tersemat", sebelum grup bahasa
  (`SourcesViewModel`: LAST_USED > PINNED > BUNDLED > bahasa).
  Sumber bawaan yang dipin atau terakhir dipakai tetap naik ke grupnya
  masing-masing. Alur tambah Repository GitHub manual pindah ke opsi
  "Lanjutan" di bawah daftar Ekstensi dan di layar kosong Ekstensi;
  layar `ExtensionStores` sendiri tidak diubah dan tetap terjangkau
  (juga dari Pengaturan → Jelajahi dan dari `MainActivity`). Aksi
  overflow "Extension stores" di `ExtensionsTab` dihapus karena
  jalurnya sudah ada di dalam layar.
- **Pengaturan:** 10 entri dikelompokkan jadi 5 grup Stitch
  (`subList(0,2)`, `(2,5)`, `(5,7)`, `(7,9)`, `(9,10)` — menutup
  tepat 0..10); urutan Reader ↔ Library ditukar mengikuti Stitch.
  Kartu ringkasan penyimpanan memakai `StorageInfo` yang sama dengan
  layar Data dan membuka layar itu. Isi sub-layar tidak diubah.
- **Onboarding — penyimpangan dari rencana:** rencana §5.2 menetapkan
  4 langkah (Sambutan, Bahasa & Tema, Sumber Favorit, Izin) dengan
  `GuidesStep` dihapus dan Storage + Permission digabung. Yang
  diimplementasi: **7 langkah** — 3 langkah baru (Sambutan, Bahasa,
  Sumber Favorit) ditambahkan di depan 4 langkah lama yang semuanya
  dipertahankan (Tema, Penyimpanan, Izin, Panduan). Ini sesuai brief
  tugas ("Onboarding baru 7 langkah"), jadi diterima dan dicatat di
  `docs/DECISIONS.md` butir 22 sebagai keputusan, bukan pelanggaran.
  `ThemeStep` kini menyematkan tema `AppTheme.DEFAULT` ("Malam
  Membaca") bila pengguna belum pernah memilih tema; pilihan yang
  sudah ada dipertahankan saat onboarding diulang dari Pengaturan.

## 2. String baru (base + en)

20 string baru di base; saat audit hanya 8 yang ada di en. 12 yang
hilang sudah ditambahkan audit (terjemahan di bawah):

| String | EN (ditambahkan audit) |
|---|---|
| `library_last_read` | Last read |
| `library_read_progress` | Read %1$d of %2$d chapters |
| `manga_reading_progress` | Reading Progress |
| `manga_continue_chapter` | Continue Reading %1$s |
| `updates_filter_all_releases` | All Releases |
| `reader_reading_direction` | Reading Direction |
| `reader_brightness` | Brightness |
| `reader_night_mode` | Night Mode |
| `settings_group_display_reader` | Display & Reader |
| `settings_group_library_content` | Library & Content |
| `settings_group_browse_data` | Browse & Data |
| `settings_group_security_advanced` | Security & Advanced |

Catatan: puluhan string base lain juga tidak punya padanan en sejak
lama (mis. `action_filter_empty`, `pref_enable_acra`) — itu keadaan
lama repo, bukan dari rombak ini, dan moko-resources memakai base
sebagai fallback. Audit hanya melengkapi 12 string baru rombak ini.

## 3. Data palsu

Tidak ada. Yang diperiksa:

- Progres % di hero pustaka, kartu detail, dan bilah grid/list
  semuanya dihitung dari `readCount / totalChapters` (data pustaka
  yang memang ada). Kartu disembunyikan bila tidak ada chapter yang
  dibaca, bukan diisi angka contoh.
- Tidak ada rating bintang, jumlah pembaca, Pilihan Editor, Peringkat,
  Rekomendasi, Komik Serupa, atau Komentar di kode baru — grep atas
  diff hanya menemukan kata-kata itu di `docs/DECISIONS.md` butir 18
  (daftar yang TIDAK diadopsi).
- Badge NEW/UP di Update memakai data chapter baru dari sumber,
  bukan angka sosial (tidak diubah rombak ini).
- Seksi "Terakhir Digunakan" memakai riwayat pemakaian sumber yang
  memang ada; kosong berarti seksi tidak tampil.
- Onboarding "Pilih sumber favorit" hanya mem-pin sumber (mengatur
  urutan di Jelajahi); tidak ada sumber yang disembunyikan atau
  dihapus oleh pilihan itu.

## 4. Warna hardcode & tema

- Grep diff: 0 kemunculan `Color(0x` / `#hex` di file yang diubah.
  Satu-satunya warna literal ada di `docs/DECISIONS.md` (teks).
- `ReaderPageIndicator` justru MENGHAPUS hardcode lama
  (`Color(235, 235, 235)` + stroke `Color(45, 45, 45)`) dan memakai
  `surfaceContainerHigh` + `onSurface` dari tema.
- Semua kartu/chip/bilah baru memakai
  `MaterialTheme.colorScheme` / `shapes` / `padding`.
- Tombol Kecerahan / Mode Malam di reader tampil tanpa ikon (hanya
  label teks) karena ikon yang cocok tidak ada di repo dan fetch SVG
  gagal timeout — dicatat sebagai batas visual, bukan hardcode.
- Tidak ada Hilt baru: 0 kemunculan `Hilt` / `@Hilt` di diff; DI
  tetap Metro seperti sebelumnya.

## 5. Temuan yang diperbaiki audit

### 5.1 BLOCKER — `SourcesStep` tidak bisa dikompilasi

`presentation/more/onboarding/SourcesStep.kt` mengoper
`BundledHttpSource` (implementasi `com.bacabareng.app.source.Source`)
ke `BaseSourceItem(source: bacabareng.domain.source.model.Source)` —
dua tipe yang tidak berhubungan, jadi kompilasi gagal. Perbaikan:
petakan ke domain `Source` (`id`, `lang`, `name`, `supportsLatest`,
`isStub = false`, `isBundled = true`) sebelum memanggil
`BaseSourceItem`. Satu-satunya pemanggil `BaseSourceItem` lain
(`MigrateSourceScreen`, `SourcesFilterScreen`, `SourcesScreen`)
sudah memakai domain `Source`, jadi tidak ada yang perlu diubah.

### 5.2 Rentang chapter "1–1" untuk seri 51 chapter

`chapterRanges` membagi dari atas per 50: seri 51 chapter menghasilkan
rentang `2–51` + `1–1` — chip "1–1" yang tidak berguna. Perbaikan:
rentang bawah 1 chapter dilipat ke rentang di atasnya (51 chapter →
satu rentang `1–51`, sehingga chip tidak tampil; 101 chapter →
`52–101` + `1–51`). Perilaku lain tidak berubah: tiap nomor chapter
1..maks tetap masuk tepat satu rentang.

### 5.3 String EN (lihat §2) — 12 string ditambahkan.

### 5.4 Impor tak terpakai di file baru

`MangaChapterRangeChips.kt` mengimpor `androidx.compose.ui.unit.dp`
tanpa pemakaian — dihapus. (Impor tak terpakai lain yang ditemukan,
mis. `combinedClickable`/`CircleShape` di `ExtensionsScreen` dan
`getNameForMangaInfo` di `MangaScreen`, sudah ada di HEAD dan CI
HEAD hijau — dibiarkan, di luar lingkup rombak.)

## 6. Yang diperiksa dan dinyatakan benar

- Offset gulir chip rentang: layar kecil `5 + (kartu progres ? 1 : 0)`
  = INFO_BOX, ACTION_ROW, [PROGRES], DESKRIPSI, HEADER, CHIPS; layar
  besar `2` = HEADER + CHIPS di kolom chapter. Keduanya benar HANYA
  bila chip tampil — dan `onRangeSelected` memang hanya bisa dipicu
  dari chip, jadi aman. `scrollToChapterRange` memakai indeks
  `chapterListItems` yang 1:1 dengan item lazy (`sharedChapterItems`
  memancarkan satu item per entri, termasuk `MissingCount`).
- `rememberReadingProgress` memakai chapter terbaca dengan nomor
  tertinggi sebagai "terakhir dibaca" — perkiraan yang wajar dari
  data yang ada (bukan waktu baca; waktu baca per chapter tidak
  disimpan). `selectedRangeIndex` awal dihitung saat chapter pertama
  kali tersedia; bila chapter dimuat belakangan, indeks tetap 0
  (rentang teratas — berisi chapter terbaru untuk seri yang sedang
  berjalan). Batas kecil, bukan bug.
- `readProgress`: `null` bila belum mulai atau tanpa chapter;
  di-`coerceIn(0f, 1f)` sehingga `readCount > total` tidak melebihi
  100%. `hasStarted = readCount > 0`.
- `SourcesViewModel`: filter bahasa diterapkan SEBELUM pengelompokan,
  jadi seksi "Sumber Bawaan" yang tampil hanya berisi sumber dengan
  bahasa terpilih — benar. `ExtensionsViewModel`: bahasa dikumpulkan
  dari keempat daftar (update, terpasang, tersedia, gagal muat).
- `LanguageStep` memakai mekanisme yang sama dengan
  `AppLanguageScreen` (`AppCompatDelegate.setApplicationLocales`,
  tag `in`/`en` sesuai `locales_config.xml`).
- `UpdatesFilterState.hasActiveFilter` benar untuk keempat filter
  dalam kedua keadaan aktif (`ENABLED_IS`, `ENABLED_NOT`).
- Tidak ada perubahan pada class scraper, `gradle/`, ViewModel /
  repository / use-case di luar penambahan filter bahasa dan
  `isBundled` (lihat DECISIONS butir 21).

## 7. Test baru (22 test, tanpa mock/demo)

| File | Test | Yang diuji |
|---|---|---|
| `presentation/manga/components/ChapterRangesTest` | 8 | `chapterRanges` (kosong, ≤50, 200, 75, 51, 101, pecahan) + `ChapterRange.contains` |
| `presentation/library/components/ReadProgressTest` | 6 | `readProgress` (belum mulai, tanpa chapter, setengah, penuh, melebihi total, 1/3) |
| `presentation/updates/UpdatesFilterStateTest` | 6 | `hasActiveFilter` (semua mati, tiap filter, ENABLED_NOT) |
| `domain/source/model/SourceIsBundledTest` | 2 | default `isBundled = false`, eksplisit `true` |

Ditambah 1 test bawaan agen ekstensi di `BundledSourcesTest`
(semua 9 sumber bawaan melaporkan `isBundled = true`).
Total harapan CI: 71 (HEAD) + 1 + 22 = **94 test**.

Yang TIDAK bisa diuji unit tanpa UI (dicatat, bukan diada-adakan):
pemilihan hero "Lanjut Baca" (logika inline di `LibraryPager`),
perilaku pin sumber onboarding (menyentuh preferensi + Compose),
dan tampilan kartu/chip — semuanya butuh verifikasi perangkat.

## 8. Belum terverifikasi

- **Runtime di device/emulator:** tidak ada. Build lokal VM gagal
  (handshake worker Gradle, preseden DECISIONS butir 20) — verifikasi
  lewat CI. Yang belum dilihat langsung: tampilan hero/kartu/chip di
  layar, gulir ke rentang chapter, kontrol cepat reader, onboarding
  7 langkah ujung-ke-ujung, dan ikon aplikasi.
- **Widget / ikon:** tidak ada perubahan ikon di rombak ini.
- **AsuraScans** tetap hanya browse/cari terverifikasi (DECISIONS
  butir 19); rombak ini tidak mengubah status itu.

## 9. Hasil CI (ditambahkan setelah push)

- **Run 12 — `47640586374`, head `a9196d91dd` — FAILURE.**
  Job "Build & Test App" gagal di langkah **Check code format**
  (`spotlessCheck`), total durasi 1m 13s. Penyebab: 2 pelanggaran
  `import-ordering` ktlint — `ReaderActivity.kt` (tiga impor
  `bacabareng.icons.custommaterialsymbols.*` diletakkan setelah
  `com.bacabareng.*`) dan `UpdatesTab.kt` (impor `TriState` setelah
  impor `bacabareng.core.navigation.*`). Secret scan, Checkout, JDK,
  dan Gradle setup semuanya success. Diperbaiki di commit
  `7839a2eab0` ("Fix Spotless import ordering in reader and updates");
  verifikasi lokal dengan ktlint 1.8.0 standalone (versi yang sama
  dengan `gradle/libs.versions.toml`): 0 pelanggaran pada 41 file
  `.kt` yang diubah, tanpa trailing whitespace.
- **Run 13 — `47642864790`, head `7839a2eab0` — FAILURE.**
  Spotless kini success; job yang sama gagal di langkah **Run unit
  tests**, total durasi 2m 4s. **Penyebabnya TIDAK teridentifikasi
  (blocker):** log job butuh auth (API log 403 tanpa auth), artefak
  `test-report` tidak terunggah (langkah upload di workflow memakai
  `if: steps.unit_tests.outcome == 'failure'` tanpa `always()`,
  sehingga ikut ter-skip saat step sebelumnya gagal), fetch halaman
  job lewat browser gagal (network error), dan kompilasi lokal
  terblokir handshake daemon Gradle (DECISIONS butir 20) ditambah
  persetujuan untuk percobaan lokal itu keburu kedaluwarsa (tidak
  diulang tanpa perintah owner). Pemeriksaan statis ulang tidak
  menemukan kesalahan kompilasi maupun ekspektasi test yang salah
  pada kode baru: preseden HEAD membuktikan pola
  `sortedWith(LocaleHelper.comparator)` bisa dikompilasi, signature
  `MangaCover.Book` cocok dengan pemakaian hero, semua wiring
  ViewModel → layar cocok, dan 22 ekspektasi test baru dihitung ulang
  dari implementasi (termasuk lipatan rentang "1–1"). Yang masih
  dibutuhkan: baris log dari run 13 (via browser / API terotentikasi)
  atau re-run job yang gagal untuk membedakan flake vs kegagalan
  nyata. **TOTAL/FAILURES dan APK belum tersedia** — run tidak
  mencapai langkah Build app.
