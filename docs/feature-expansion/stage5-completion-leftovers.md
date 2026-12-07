# Stage 5 completion — sisa-sisa kecil (Agent 02, 2026-12-07 ~21:00 WIB)

Tindak lanjut dari §15 `00-executive-plan.md` bagian "Ditunda/didokumentasikan":
F03 M2, F05 picker profil di detail manga + M2 + M6, F04 M4 + M3 + M7 + M8,
dan test gap F09 (Stage 0/Agent 12). Koordinator: Agent 00 Stage 5.

Aturan yang dipatuhi: JANGAN push (commit lokal saja, satu concern per
commit, judul imperatif ≤72 karakter, author CUKURIKIK); JANGAN sentuh
`docs/feature-expansion/00-executive-plan.md` dan JANGAN edit
`CHANGELOG.md` (entri CHANGELOG ada di bawah sebagai teks saja, untuk
koordinator); JANGAN sentuh F02/F08, SEC-01, kontrak frozen; JANGAN buat
modul Gradle baru; tanpa migrasi `.sqm`; tanpa secret (secret-grep 0 di
semua diff); JANGAN lemahkan/skip/hapus/`@Ignore` test; Gradle lokal
BLOKIR permanen (DECISIONS.md #20) — tidak di-retry.

Baseline `@Test` kanonik (hanya `src/test`, metode §16 Batch 2) saat
pekerjaan ini dimulai: **463**. Ketujuh commit di bawah menambah **+7**
(+3 subscribe F03, +4 duplikat F09). Hitungan akhir tree saat file ini
ditulis (533) mencakup pekerjaan paralel agen lain (Stage 6 Batch 3 +
sync outbox), bukan pekerjaan ini.

## (1) F03 M2 — isi Smart Collection reaktif live — SELESAI

Commit `851cf0b414` — `Make smart collection contents follow library changes live`.

- Temuan awal: reaktivitas ternyata TIDAK butuh restrukturisasi besar.
  `MangaRepository.getLibraryMangaAsFlow()` sudah ada — flow SQLDelight
  `libraryView.subscribeToList()` — jadi lapisan data sudah reaktif;
  yang evaluation-on-read hanyalah `GetSmartCollectionContents.await()`
  + `SmartCollectionViewModel.refresh()` yang memanggilnya sekali saat
  dibuka. Desain evaluation-on-read §15 tetap dihormati bentuknya
  (evaluasi tetap di SQL per predikat, bukan filter di memori); yang
  berubah hanya pemicunya.
- `GetSmartCollectionContents.subscribe(rule)`: `getLibraryMangaAsFlow()
  .map { await(rule) }.distinctUntilChanged()` — tiap emisi pustaka
  mengevaluasi ulang aturan (dengan waktu saat itu, jadi predikat
  recency tetap segar selama layar terbuka); perubahan pustaka yang
  tidak mengubah isi tidak mengemisikan apa-apa. Aturan sendiri tetap
  per langganan: mengedit aturan butuh langganan baru (VM
  `refresh()` membuat ulang langganan saat aturan dimuat/diubah).
- `SmartCollectionViewModel` menyimpan satu `contentsJob` per aturan
  yang dimuat, dibatalkan dan dibuat ulang tiap `refresh()`.
- Test baru `SmartCollectionSubscribeTest` (+3): re-evaluasi saat
  pustaka berubah; supresi isi yang identik (re-evaluasi jalan, emisi
  tidak); aturan tak valid dilaporkan sekali tanpa memuat pustaka.
  Fake `MangaRepository` tulisan tangan (mockk tidak ada di cache
  Gradle lokal, jadi tidak bisa dipakai harness) — semua metode yang
  tidak dipakai melempar `TODO`, sehingga pemakaian lain gagal keras.
- Bukti lokal: harness `/tmp/s5leftovers/build.sh` (kotlinc 2.5.0 +
  JUnit Platform 6.1.3): **12/12 hijau** (3 subscribe + 9 estimator
  regresi). Revert-to-red terbukti: varian tanpa
  `distinctUntilChanged()` → **11/12, tepat test supresi yang gagal**.
  ktlint 1.8.0: 0 temuan pada 3 file.
- Yang hanya bisa dibuktikan CI: kompilasi Gradle penuh + Metro graph
  (`SmartCollectionViewModel` + codegen SQLDelight `libraryView`) +
  perilaku layar di device (isi berubah saat judul dibaca/dihapus
  sementara layar koleksi terbuka).

## (2) F05 picker profil di detail manga — SELESAI

Commit `e51d74bbfe` — `Add a reading profile picker to the manga detail screen`.

- Menu overflow detail manga ("Profil baca") membuka dialog pemilih:
  daftar profil yang ada saat itu + "Tanpa profil", memakai interactor
  yang sudah ada (`GetReadingProfiles`, `GetAssignedReadingProfile`,
  `AssignReadingProfile`, `UnassignReadingProfile`) — tanpa interactor
  baru, tanpa string baru (semua string sudah ada:
  `reading_profiles`, `reading_profile_for_this_title`,
  `reading_profile_no_profile`, `reading_profile_empty`,
  `action_cancel`).
- `MangaViewModel`: `Dialog.ReadingProfilePicker(profiles,
  assignedProfileId)` (data dialog membawa snapshot, pola yang sama
  dengan `DuplicateManga`/`DeleteChapters`), `showReadingProfileDialog()`
  memuat profil + assignment saat dialog dibuka (bukan saat layar
  dibuka, jadi profil yang dibuat di Settings sementara itu ikut
  tampil), `assignReadingProfile(profileId?)` menutup dialog hanya bila
  hasilnya `Success` — pick yang gagal (profil dihapus sementara itu)
  membiarkan dialog terbuka, bukan berpura-pura berhasil.
- Threading UI: `MangaToolbar.onClickReadingProfile` → `MangaScreen`
  (top-level + Small + Large impl) → `app/ui/manga/MangaScreen.kt`
  (`viewModel::showReadingProfileDialog` + cabang dialog
  `ReadingProfilePickerDialog`).
- ktlint 1.8.0: 0 temuan pada 5 file.
- Yang hanya bisa dibuktikan CI: kompilasi Gradle penuh (Metro graph
  — 4 dependensi baru di konstruktor `MangaViewModel` — + Compose) +
  tampilan dialog di device. Tidak ada test VM lokal untuk
  `MangaViewModel` (butuh AndroidX + Metro); tidak ada test yang
  dilemahkan.

## (3) F05 M2 — resolver sebagai API publik — DITUNDA (alasan tertulis)

Tidak ada commit. Alasan: penyatuan reader ke resolver publik
(`GetEffectiveReadingSettings` / `ReadingProfileSettingsResolver`)
bukan penggantian satu baris, melainkan refactor
`ReaderSettingsViewModel` yang sensitif — precedence inline saat ini
tersebar di LIMA flow yang terpisah (`readingMode`, `paged`,
`longStrip`, `simpleLongStrip`, plus jalur WebGPU `webgpuPaged` /
`webgpuLongStrip` yang sengaja TIDAK memakai profil), masing-masing
dibangun oleh helper `settings()` yang menggabungkan preferensi
global + `assignedProfileSettings` per field, dengan field non-v1
(`landscapeZoom`, `navigateToPan`, dual-page, tap-zone invert, dan
semua pengaturan WebGPU) yang TIDAK ADA di `ResolvedReadingSettings`.
Resolver mengembalikan satu struct 8 field v1; menyatukan berarti
membangun satu flow resolved lalu menurunkan kelima flow darinya dan
membuktikan tidak ada field yang berubah perilakunya — tanpa harness
test VM lokal (VM butuh `ReaderViewModel`, preferensi, dan Metro) dan
tanpa test VM yang mengunci precedence inline saat ini. Test yang ada
(`ReadingProfileSettingsTest`, `ReadingProfileInteractorsTest`)
mengunci precedence resolver dan interactor, BUKAN precedence inline
VM; menyatukan tanpa pengunci VM berisiko mengubah perilaku baca
secara diam-diam. Manfaatnya pun kecil: resolver sudah menjadi API
publik yang dipakai picker detail manga (butir 2 memakai interactor
di atasnya) dan tetap menjadi jalur yang benar untuk pemakai mendatang.
Keputusan: biarkan kedua jalur seperti didokumentasikan di
data-migrations-sync.md v25 F05 ("Resolution API vs reader wiring").

## (4) F05 M6 — daftar profil + assignment dimuat sekali per sesi reader — SELESAI

Commit `3530a0db6d` — `Reload reading profiles when a title opens and on reader resume`.

- Titik yang benar (diperiksa dari kode, bukan tebakan): assignment
  SUDAH dimuat ulang tiap judul baru (`mangaFlow.collect` →
  `refreshAssignedProfile`), tetapi daftar profil hanya dimuat sekali
  di `init`. Perbaikan: daftar kini dibaca ulang BERSAMA assignment di
  dalam `refreshAssignedProfile` — satu jalur, tanpa launch terpisah di
  `init` — sehingga judul baru selalu melihat daftar terbaru.
- Foreground: `ReaderActivity.onResume()` kini memanggil
  `settingsViewModel.refreshProfiles()` (publik, baru) — titik ini
  benar karena `settingsViewModel` sudah dipakai di seluruh activity
  (komposisi + `setViewerReadingMode`), jadi memanggilnya di
  `onResume` tidak menciptakan VM lebih awal dari yang seharusnya.
- ktlint 1.8.0: 0 temuan pada 2 file.
- Yang hanya bisa dibuktikan CI: kompilasi Gradle penuh + perilaku di
  device (edit profil di Settings → kembali ke reader → daftar
  terbaru tampil tanpa membuka judul lain).

## (5) F04 M4 — banner bisa basi + `touchQueue()` tidak efektif — SELESAI (keduanya)

Commit `e9ed04f72a` — `Refresh the download estimate on status changes, drop the dead queue nudge`.

- Kebasian banner, dipersempit dari kode (bukan asumsi): layar SUDAH
  memanggil `refreshEstimate()` lewat `LaunchedEffect(downloadList)`,
  jadi banner segar saat antrean berubah komposisinya (tambah/hapus/
  urut ulang). Yang basi hanyalah perubahan yang TIDAK mengubah daftar:
  pause/resume/error/finish yang statusnya berubah tetapi objek
  `Download`-nya sama. Perbaikan: `DownloadQueueViewModel` kini juga
  me-refresh estimasi pada tiap perubahan status via
  `DownloadManager.statusFlow()` (`collectLatest`, jadi estimasi yang
  tertunda dibatalkan bila status berubah lagi).
- Sisa kebasian yang didokumentasikan (bukan dipura-pura hilang):
  daftar halaman yang diambil di tengah unduhan (page count menjadi
  diketahui) tidak me-refresh banner sampai perubahan status
  berikutnya — me-refresh pada tiap progres halaman akan memindai disk
  berkali-kali dan bukan perbaikan yang jujur di sini.
- Nudge mati dihapus dengan jujur: `touchQueue()` di
  `Downloader.resumeDownload` dihapus beserta komentarnya.
  `_queueState.update { it.toList() }` tidak pernah mengemisikan
  apa-apa karena StateFlow membuang nilai yang equal secara struktural
  (daftar baru berisi `Download` yang sama — dan `status` tidak masuk
  `equals` data class). KDoc `resumeDownload` kini menyatakan jujur
  bahwa judul yang dilanjutkan diambil downloader yang sedang berjalan
  pada emisi antrean atau iterasi loop berikutnya, bukan seketika.
- ktlint 1.8.0: 0 temuan pada 2 file.
- Yang hanya bisa dibuktikan CI: kompilasi Gradle penuh + perilaku
  banner di device (pause/resume → estimasi berubah) + resume saat
  downloader sibuk tetap terambil.

## (6) F04 M3 — bias sampel estimasi `DownloadEstimator` — DITUNDA (alasan tertulis)

Tidak ada commit. Analisis bias yang terbukti dari kode (bukan dari
pengukuran — tidak ada data disk untuk mengukurnya):

- Sampel bukan acak (self-selection): `sampleAveragePageBytes`
  merata-ratakan SEMUA chapter yang sudah ada di disk untuk judul itu.
  Chapter yang sudah diunduh adalah chapter yang pengguna pilih
  (biasanya awal/terbaru), bukan sampel acak dari chapter yang
  diestimasi — ukuran halaman antar chapter satu judul bisa berbeda
  (cover, halaman ganda, kualitas scan).
- Mean, bukan median: satu halaman besar (cover/splash) menarik
  rata-rata ke atas; median butuh daftar ukuran per halaman, bukan
  sekadar jumlah — mengubah kontrak sampling (`bytes`/`pages` → daftar
  per halaman) dan kontrak `ChapterDownloadSize.averagePageBytes`.
- Overhead CBZ: file `.cbz` dihitung penuh (`file.length()`) dibagi
  jumlah entri gambar — termasuk `ComicInfo.xml` + overhead zip,
  sehingga rata-rata per halaman CBZ sedikit lebih tinggi dari loose
  dir; campurannya tergantung format simpan pengguna.
- Direktori `_tmp` (unduhan parsial) ikut terhitung sebagai sampel —
  halaman awal chapter yang sedang diunduh (termasuk cover) ikut
  menentukan estimasi chapter itu sendiri.

Tidak ada perbaikan yang bisa dibuktikan benar tanpa data disk: median
vs mean, pengecualian `_tmp`, atau pemisahan CBZ/loose semuanya
mengubah angka estimasi ke arah yang tidak terukur secara lokal
(`DownloadManager` butuh Android/UniFile; `DownloadEstimator` murni
hanya memakai rata-rata yang diberikan). Mengubahnya berdasarkan
spekulasi akan mengganti satu bias yang diketahui dengan bias lain
yang tidak diketahui. Estimator tetap jujur seperti yang dirancang:
chapter tanpa page count/average dilaporkan unknown, bukan ditebak.

## (7) F04 M7 — limit per-sumber dibaca sekali per source job — SELESAI

Commit `7f85f611a3` — `Re-read the per-source chapter limit on every source job round`.

- `launchSourceJob` membaca `perSourceChapterLimit` sekali saat job
  dibuat; menggeser slider di tengah unduhan tidak berpengaruh sampai
  downloader restart. Perbaikan: dibaca ulang di puncak tiap putaran
  loop (`coerceAtLeast(1)` dipertahankan); `selectNextDownload`
  menerima nilai segar yang sama. `parallelPageLimit` (semaphore
  `slots`) sengaja TIDAK diubah — itu limit lain, di luar M7.
- ktlint 1.8.0: 0 temuan pada 1 file.
- Yang hanya bisa dibuktikan CI: perilaku runtime (geser slider saat
  unduhan berjalan → jumlah chapter per sumber berikutnya berubah).
  Logika murni `selectNextDownload` tidak berubah, jadi test lamanya
  tetap berlaku; tidak ada test baru yang bisa membuktikan pembacaan
  ulang preferensi tanpa `Downloader` (Android).

## (8) F04 M8 — worker dimulai sia-sia bila hanya item PAUSED — SELESAI

Commit `0828ddf4c3` — `Do not start the downloader for a paused-only queue`.

- Semantik diperiksa dulu: satu-satunya pemanggil `start()` adalah
  `DownloadWorker.doWork`, dan `false` → `Result.failure()` (yang
  membuat WorkManager retry). Karena itu `start()` TIDAK diubah — ia
  tetap mengembalikan `true` untuk antrean paused-only, sesuai catatan
  Batch 2.
- Perbaikan dipindah ke `doWork`: bila antrean tidak kosong tetapi
  tidak ada item runnable (`status != DOWNLOADED && != PAUSED` —
  cerminan persis himpunan yang `startLocked` anggap pending, termasuk
  ERROR yang akan di-reset ke QUEUE), `doWork` mengembalikan
  `Result.success()` tanpa memulai downloader. Antrean kosong
  sengaja tetap memakai jalur lama (`start()` → false → failure).
  Mengembalikan success (bukan failure) adalah bagian dari perbaikan:
  antrean yang sengaja di-pause pengguna bukan kegagalan yang layak
  di-retry WorkManager.
- ktlint 1.8.0: 0 temuan pada 1 file.
- Yang hanya bisa dibuktikan CI: perilaku WorkManager di device
  (worker run dengan antrean paused-only selesai success tanpa
  menjalankan downloader; antrean kosong tetap failure).

## (9) F09 test gap — `getDuplicateLibraryManga` — SELESAI

Commit `f42d1302cc` — `Add data tests for duplicate library manga lookup`.

- Test baru `DuplicateLibraryMangaTest` (+4) terhadap SQLDelight nyata
  di atas fixture migrasi (pola `LibraryMangaByIdsTest`, migrate
  21→26): judul sama di pustaka; judul berbeda tetapi tracker sama
  (tracker 1 + remote 21, sama dengan track MAL fixture); judul sama
  di LUAR pustaka + tracker berbeda tidak terhitung; judul kosong
  ("" dan "   ") tidak cocok dengan apa pun. Query produksi TIDAK
  diubah.
- ktlint 1.8.0: 0 temuan pada 1 file.
- Yang hanya bisa dibuktikan CI: eksekusi test terhadap SQLDelight
  nyata (test data tidak jalan di harness lokal).
- CATATAN TREE (bukan milikku, jangan di-commit olehku): sesudah
  commit ini, agen lain (sync outbox) mengubah file ini di working
  tree — konstruktor `MangaRepositoryImpl(database, writer)` — agar
  cocok dengan konstruktor baru. Perubahan itu BELUM ter-commit dan
  BUKAN milikku; koordinator yang memutuskan commit-nya bersama
  pekerjaan sync outbox itu. Versi ter-commit `f42d1302cc` tetap
  memakai konstruktor lama.

## Entri CHANGELOG (teks saja — JANGAN disalin ke CHANGELOG.md oleh agen ini)

- "Isi koleksi pintar kini mengikuti perubahan pustaka secara langsung, tanpa harus menutup dan membuka ulang koleksi."
- "Detail manga kini punya pemilih profil baca di menu: pilih profil untuk judul ini, atau kembali ke pengaturan global."
- "Profil baca yang diubah di Pengaturan kini langsung terlihat saat kembali ke pembaca."
- "Perkiraan ukuran unduhan di antrean kini diperbarui saat unduhan dijeda, dilanjutkan, atau gagal, bukan hanya saat antrean berubah."
- "Batas unduhan per sumber kini langsung berlaku saat digeser, tanpa menunggu unduhan dimulai ulang."

## Yang tidak dikerjakan / tidak disentuh

- F05 M2 dan F04 M3: ditunda dengan alasan tertulis di atas (bukan
  hilang).
- F02/F08: tidak disentuh dalam bentuk apa pun.
- SEC-01, kontrak frozen, `AppNavGraph.kt`, `AppRoutes.kt`,
  `strings.xml`: tidak disentuh.
- Tidak ada perubahan `.sqm` (skema tetap v26), modul Gradle baru,
  atau secret di diff mana pun.
