# Desain Stitch → BacaBareng

Pemetaan layar prototipe Stitch ke layar aplikasi BacaBareng yang sudah ada di
repo ini. Dokumen pemetaan saja — **tidak ada kode aplikasi yang diubah**.

> **Desain Stitch adalah prototipe — output HTML-nya bukan kode final.**
> `code.html` tiap layar adalah mockup statis untuk dibaca sebagai teks dan
> dilihat screenshot-nya (`screen.png`); jangan disalin mentah ke Compose,
> jangan dijalankan di browser sebagai referensi perilaku. Yang diadopsi
> adalah **tata letak, hierarki, dan token visualnya**; perilaku, data, dan
> navigasi tetap mengikuti arsitektur aplikasi yang ada. Semua judul, angka
> chapter, dan rating di screenshot adalah data contoh Stitch, bukan data
> nyata.

## 1. Sumber desain

- **Proyek Stitch:** "BacaBareng Manga Library"
- **ID proyek:** `12997272707383944573`
- **Tautan:** https://stitch.google.com/u/6/projects/12997272707383944573?pli=1
- **Ekspor zip:** `~/workspace/user/files/stitch_bacabareng_manga_library_0_bi8h.zip`
  (11 MB, diterima 2026-12-06 05:31 WIB; diekstrak sementara ke
  `/tmp/stitch-bacabareng/` saat pemetaan ini dibuat — bukan ke folder kerja
  di workspace)
- **Isi:** 23 layar, masing-masing satu subfolder `bacabareng_<nama>/` berisi
  `code.html` + `screen.png`, plus `bacabareng/DESIGN.md` (design system).
- **Platform:** MOBILE, tema gelap "Malam Membaca".

## 2. Ringkasan token desain (dari `DESIGN.md` Stitch)

Token lengkap ada di tangan agen tema; ringkasan di sini hanya untuk
pemetaan. Perbandingan terhadap tema aplikasi yang sudah ada
(`app/src/main/java/com/bacabareng/presentation/theme/colorscheme/BacaBarengColorScheme.kt`,
dibuat Fase 1 dari seed `#6750A4`) dicatat di §2.4.

### 2.1 Warna (mode gelap)

| Peran | Stitch | Keterangan |
|---|---|---|
| Background / surface | `#141218` | Kanvas utama |
| Surface container lowest | `#0F0D13` | Paling dalam (latar reader) |
| Surface container low | `#1D1B20` | Kartu, chip tak terpilih, bilah bawah |
| Surface container | `#211F26` | Kartu naik, bilah cari aktif |
| Surface container high | `#2B2930` | Modal, sheet |
| Surface container highest | `#36343A` | Paling tinggi |
| On surface | `#E7E0E9` | Teks utama |
| On surface variant | `#CBC4D2` | Metadata, jumlah chapter |
| Primary (gelap) | `#CFBCFF` | Aksen lavender |
| On primary | `#381E72` | Teks di atas primary |
| Primary container | `#6750A4` | Isi tombol CTA utama |
| On primary container | `#E0D2FF` | |
| Secondary | `#D0BCFF` | Ikon aktif, chip terpilih |
| Tertiary | `#E7C365` | Aksen emas (jarang dipakai) |
| Error | `#FFB4AB` | |
| Outline / outline variant | `#948E9C` / `#494551` | Garis tipis, border chip |

### 2.2 Tipografi

- **Judul/headline:** Plus Jakarta Sans — headline-lg 32/40 (mobile 26/34,
  700), headline-md 24/32 (600), headline-sm 20/28 (600), title-lg 18/24 (600).
- **Isi/label/metadata:** Inter — title-md 16/22 (600), body-lg 16/24,
  body-md 14/20, body-sm 12/16, label-lg 14/20 (500), label-md 12/16 (500,
  +0.02em), label-sm 11/14 (500, +0.03em).
- Judul seri dan header seksi memakai Plus Jakarta Sans; daftar chapter,
  sinopsis, dan metadata memakai Inter.

### 2.3 Bentuk, jarak, komponen

- **Radius:** sm 4, default 8, md 12, lg 16, xl 24, full (pill 9999).
  Kartu/cover 8–16; chip, badge, dan tombol utama pill; sheet/dialog sudut
  atas 24.
- **Spacing:** gutter/margin 16; xs 4, sm 8, md 16, lg 24, xl 32.
- **Grid:** mobile 4 kolom (kartu 2-up atau carousel horizontal), tablet 8
  kolom, desktop 12 kolom bermax-width.
- **Elevasi:** tanpa drop shadow — mengandalkan lapisan tonal
  surface-container; pemisah berupa border 1px `rgba(202,196,208,0.12)`.
- **Tombol utama:** isi `#6750A4`, teks `#E6E1E5`, pill, tinggi min. 48.
  Aksi sekunder: isi `#211F26`, teks `#D0BCFF`.
- **Chip:** tinggi 32–36; tak terpilih `#1D1B20` + border `#CAC4D0`;
  terpilih `#D0BCFF` 16% + teks `#D0BCFF`.
- **Badge:** pill tinggi 20 ("NEW", "UP", jumlah belum dibaca), lavender
  lembut dengan teks gelap.
- **Kartu:** cover rasio 2:3, judul `title-md`, metadata `body-sm`.
- **Bilah bawah:** tinggi 80, target sentuh 48×48, tujuan aktif diberi
  indikator pill `#D0BCFF` di belakang ikon.
- **Baris chapter:** tinggi min. 56; chapter terbaca diredupkan ke 60%.
- **Bilah cari:** pill di `#211F26`, placeholder `#CAC4D0`, cincin fokus
  `#D0BCFF`.

### 2.4 Selaras dengan tema aplikasi yang sudah ada

Tema gelap aplikasi (Fase 1, seed `#6750A4`) **sudah hampir sama persis**
dengan token Stitch: background/surface `#141218`, container
`#0F0D13`/`#1D1B20`/`#211F26`/`#2B2930`/`#36343B` sama; on-surface aplikasi
`#E6E0E9` vs Stitch `#E7E0E9` (selisih 1 langkah, tidak terlihat).
Selisih yang perlu diputuskan agen tema saat implementasi:

- Primary gelap: Stitch `#CFBCFF`, aplikasi `#D0BCFF` (selisih 1 langkah).
- Primary container (gelap): Stitch `#6750A4`, aplikasi `#4F378B`.
- Tertiary: Stitch emas `#E7C365`, aplikasi pink `#EFB8C8`.
- **Font:** Stitch memakai Plus Jakarta Sans + Inter; aplikasi saat ini
  memakai font sistem (tidak ada `FontFamily` kustom di
  `presentation/theme/`). Menambah kedua font adalah pekerjaan tema,
  bukan pemetaan ini.

## 3. Layar aplikasi yang sudah ada (inventaris, diverifikasi dari disk)

Navigasi utama: `app/src/main/java/com/bacabareng/app/ui/home/HomeScreen.kt`
(`TopLevelRoute`: Library, Updates, History, Browse, More — 5 tab bawah).
Perbedaan dengan Stitch: tab kelima aplikasi adalah **Lainnya (More)**,
bukan Pengaturan langsung; Pengaturan dibuka dari layar Lainnya (atau
langsung saat tab dipilih ulang).

| Area | Layar / composable | File |
|---|---|---|
| Pustaka | `LibraryTab()` + `LibraryContent`, `LibraryPager`, `LibraryTabs` (tab kategori + badge jumlah), mode tampil CompactGrid / ComfortableGrid / List / CoverOnlyGrid | `app/ui/library/LibraryTab.kt`; `presentation/library/components/` (`LibraryContent.kt`, `LibraryComfortableGrid.kt`, `LibraryCompactGrid.kt`, `LibraryList.kt`, `LibraryTabs.kt`, `LibraryBadges.kt`) |
| Detail komik | `MangaScreen()` (Small/Large impl), `MangaInfoHeader` (cover, judul, author, artist, status, genre), daftar chapter (`MangaChapterListItem`), tombol Mulai/Lanjut Baca, unduh per chapter, bookmark, tandai baca, filter scanlator, catatan | `presentation/manga/MangaScreen.kt`; `presentation/manga/components/` |
| Reader | `ReaderActivity`, mode `ReadingMode` (Default, LeftToRight, RightToLeft, Vertical, Webtoon, ContinuousVertical), dialog pengaturan (`ReaderSettingsDialog`: General, ReadingMode, ColorFilter), overlay konten/navigasi, indikator halaman, transisi antar chapter | `app/ui/reader/ReaderActivity.kt`; `app/ui/reader/setting/ReadingMode.kt`; `presentation/reader/` |
| Update | `UpdateScreen()` — daftar dikelompokkan per tanggal (`UpdatesUiModel.Header(date)`), header "terakhir diperbarui", unduh per chapter, multi-select (bookmark / tandai baca / hapus), dialog filter | `presentation/updates/UpdatesScreen.kt`; `app/ui/updates/UpdatesTab.kt` |
| Riwayat | `HistoryScreen()` — daftar dikelompokkan per tanggal relatif (`HistoryUiModel.Header(date)`), hapus per item / hapus semua (dialog), tombol lanjutkan | `presentation/history/HistoryScreen.kt`; `app/ui/history/HistoryTab.kt` |
| Jelajahi | `BrowseTab()` — 3 tab: Sumber (`SourcesScreen`), Ekstensi (`ExtensionsScreen`), Migrasi; `BrowseSourceScreen` (katalog per sumber + filter); `GlobalSearchScreen` (cari lintas sumber) | `app/ui/browse/BrowseTab.kt`; `presentation/browse/` |
| Pengaturan | `MoreTab()` → `MoreScreen` (antrean unduhan, kategori, statistik, data & penyimpanan, pengaturan, dukungan, tentang); `SettingsMainScreen` (dua panel) + 9 sub-layar: Appearance, Library, Reader, Download, Tracking, Browse, Data, Security, Advanced; `AboutScreen`, `StatsScreen` | `app/ui/more/MoreTab.kt`; `presentation/more/settings/screen/SettingsMainScreen.kt` dan sub-layarnya |

## 4. Pemetaan 23 layar Stitch

Kolom "Padanan" memakai nama layar/composable dari §3. "Varian" berarti
layar Stitch adalah variasi tampilan dari layar aplikasi yang sama — bukan
layar baru.

### 4.1 Pustaka (4 layar)

| # | Layar Stitch | Tujuan | Komponen utama (dari screenshot) | Padanan di aplikasi | Kesenjangan |
|---|---|---|---|---|---|
| 1 | `pustaka_1` | Pustaka dengan rak kurasi | Chip filter (Semua/Sedang Dibaca/Selesai/Favorit); rak "Sedang Dibaca", "Baru Diperbarui", "Koleksi Favorit" (carousel horizontal, badge jumlah belum dibaca, progres % di bawah judul); bilah bawah 5 tab | `LibraryTab()` — varian | Tidak ada rak/section di pustaka (hanya satu grid/list per kategori); tidak ada progres baca % di kartu pustaka (hanya badge belum dibaca) |
| 2 | `pustaka_2` | Pustaka grid polos | Grid 3 kolom cover 2:3 + judul + chapter terakhir + badge jumlah belum dibaca; chip filter | `LibraryTab()` — varian (CompactGrid/ComfortableGrid) | Paling dekat dengan yang ada; selisih hanya visual (badge bulat lavender di sudut cover, tipografi judul) |
| 3 | `pustaka_3` | Pustaka fokus Lanjut Baca | Kartu hero "Lanjut Baca": cover + "Terakhir dibaca", judul, Ch. 188/200, bilah progres, tombol "Lanjut" pill; grid di bawahnya | `LibraryTab()` — varian | Kartu hero Lanjut Baca belum ada; bilah progres per judul belum ada di pustaka |
| 4 | `pustaka_tampilan_daftar` | Pustaka mode daftar | Baris kartu per judul: cover kecil, judul, "Ch. 200 • Dibaca 2 jam lalu", badge jumlah, bilah progres + % | `LibraryTab()` — varian (List) | Mode List sudah ada; selisih: baris Stitch menampilkan waktu terakhir dibaca + bilah progres % (aplikasi menampilkan badge, tanpa progres/waktu baca) |

### 4.2 Detail Komik (4 layar)

| # | Layar Stitch | Tujuan | Komponen utama (dari screenshot) | Padanan di aplikasi | Kesenjangan |
|---|---|---|---|---|---|
| 5 | `detail_komik` | Detail standar | Cover + badge "Tamat" + rating bintang 4.9 + judul + author; CTA "Lanjut Baca Ch. 188" pill; tombol Favorit / Unduh / Komentar; Sinopsis + "Selengkapnya"; chip genre; Daftar Chapter (200) dengan badge NEW, tanggal, ikon unduh, penanda "Terakhir dibaca" | `MangaScreen()` | Tidak ada rating bintang publik (sumber tidak menyediakan rating) dan tidak ada sistem Komentar; selebihnya sudah ada (CTA lanjut, favorit, unduh, sinopsis, genre, daftar chapter) |
| 6 | `detail_komik_hero_backdrop` | Detail dengan hero backdrop | Cover besar sebagai backdrop + gradasi gelap; judul/author di atas gambar; CTA + 3 tombol aksi; tab "Detail / Chapter" | `MangaScreen()` — varian | Tab Detail/Chapter terpisah belum ada (aplikasi satu layar gulir); hero backdrop penuh belum ada (aplikasi memakai header cover kecil) |
| 7 | `detail_komik_fokus_chapter` | Detail fokus daftar chapter | Header ringkas (cover kecil + judul + chip genre); kartu statistik 3 kolom (Rating 4.9 / Status Tamat / 200 Chapter); CTA + 3 tombol aksi; sinopsis singkat; Daftar Chapter + kolom cari nomor chapter | `MangaScreen()` | Kartu statistik 3 kolom belum ada; kolom cari nomor chapter belum ada; rating tetap tidak tersedia (lihat #5) |
| 8 | `detail_komik_kartu_terstruktur` | Detail berkartu | Kartu "Progres Membaca" (Terakhir dibaca Ch. 188, 94%, bilah progres, CTA di dalam kartu); kartu Sinopsis; kartu Daftar Chapter + chip rentang (151–200 / 101–150 / 1–100); rak "Komik Serupa" horizontal | `MangaScreen()` — varian | Kartu progres membaca belum ada; pengelompokan chapter per rentang belum ada; "Komik Serupa" belum ada sama sekali (tidak ada data kemiripan) |

### 4.3 Halaman Baca (3 layar)

| # | Layar Stitch | Tujuan | Komponen utama (dari screenshot) | Padanan di aplikasi | Kesenjangan |
|---|---|---|---|---|---|
| 9 | `halaman_baca_gulir_vertikal` | Baca gulir vertikal | Halaman komik tersusun vertikal tanpa chrome; bilah atas judul + chapter; bilah bawah: navigasi chapter, indikator "12 / 42"; kartu akhir chapter "Lanjut ke Chapter Berikutnya?" | `ReaderActivity` (mode Vertical/Webtoon/ContinuousVertical) | Sudah ada intinya (mode vertikal + transisi akhir chapter, `ChapterTransition`); selisih: kartu akhir chapter bergaya Stitch vs transisi aplikasi |
| 10 | `halaman_baca_kontrol_lengkap` | Baca dengan kontrol lengkap | Bilah atas judul chapter; halaman penuh; bilah bawah: slider "Hal. 12 / 42", tombol Ch. 187 / Ch. 189, Arah Baca, Kecerahan, Mode Malam, Komentar | `ReaderActivity` + `ReaderSettingsDialog` | Kontrol cepat (arah baca, kecerahan, mode malam) belum ada sebagai tombol di bilah bawah — saat ini tersebar di dialog pengaturan reader; tombol Komentar tidak ada (tidak ada sistem komentar) |
| 11 | `halaman_baca_imersif_penuh` | Baca imersif tanpa chrome | Halaman memenuhi layar; hanya pill melayang "12 / 42 • Ch. 188" + tombol pengaturan; tanpa bilah atas/bawah | `ReaderActivity` (overlay dapat disembunyikan) | Konsep sudah ada (overlay reader bisa disembunyikan dengan ketukan); selisih: pill indikator melayang ala Stitch belum ada |

### 4.4 Update (3 layar)

| # | Layar Stitch | Tujuan | Komponen utama (dari screenshot) | Padanan di aplikasi | Kesenjangan |
|---|---|---|---|---|---|
| 12 | `update_sorotan_grid` | Update dengan sorotan | "Sorotan Hari Ini" (carousel kartu besar, badge BARU/UP, genre + waktu); "Semua Rilis Terbaru" grid 3 kolom + jumlah komik | `UpdateScreen()` — varian | Rak sorotan "Pilihan Editor" belum ada (butuh kurasi editorial — tidak ada datanya); grid rilisan belum ada (aplikasi memakai daftar baris) |
| 13 | `update_linimasa_harian` | Update linimasa per hari | Chip filter (Semua Rilis / Belum Dibaca / Favorit Pustaka); grup Hari Ini / Kemarin / Minggu Ini + jumlah rilis; baris kartu per rilis (cover, judul, chapter + badge BARU, waktu, tombol unduh + baca) | `UpdateScreen()` | Paling dekat dengan yang ada (aplikasi sudah mengelompokkan per tanggal); selisih: chip filter horizontal (aplikasi memakai dialog filter) dan tombol baca langsung per baris |
| 14 | `update_kartu_terstruktur` | Update kartu per seri | Chip filter; grup "Rilis Hari Ini" + jumlah seri; kartu per seri (cover, judul, badge BARU/UP, waktu + studio, chip genre, 2 chapter terbaru masing-masing dengan tombol Baca/Ulang) | `UpdateScreen()` — varian | Kartu per seri dengan 2 chapter + tombol Baca per chapter belum ada (aplikasi satu baris per chapter); label studio/sumber per kartu belum ditampilkan seperti ini |

### 4.5 Riwayat (3 layar)

| # | Layar Stitch | Tujuan | Komponen utama (dari screenshot) | Padanan di aplikasi | Kesenjangan |
|---|---|---|---|---|---|
| 15 | `riwayat_linimasa_kronologis` | Riwayat linimasa | Grup Hari Ini / Kemarin / Minggu Ini + jumlah komik; baris kartu (cover, judul, "Ch. 188 • Hal. 12/42", waktu relatif, tombol putar + hapus) | `HistoryScreen()` | Paling dekat dengan yang ada (aplikasi sudah mengelompokkan per tanggal + hapus per item); selisih: posisi halaman terakhir ("Hal. 12/42") belum ditampilkan di baris riwayat |
| 16 | `riwayat_kartu_progres` | Riwayat fokus progres | Kartu hero "Terakhir Dibaca" (cover besar + badge 43%, genre, waktu, judul, "Ch. 188 • Halaman 18 dari 42", bilah progres, tombol "Lanjutkan Membaca"); daftar "Baru Saja Dibaca" (cover kecil, genre, chapter, waktu, %, tombol Lanjut, hapus) | `HistoryScreen()` — varian | Kartu hero Terakhir Dibaca + bilah progres halaman belum ada; daftar di bawahnya mirip baris riwayat yang ada + progres % |
| 17 | `riwayat_grid_visual` | Riwayat grid visual | Chip filter (Semua/Sedang Dibaca/Selesai/Minggu…); grid 3 kolom cover + badge "Ch. 188" di atas cover + judul + waktu relatif | `HistoryScreen()` — varian | Mode grid belum ada di riwayat (aplikasi hanya daftar baris); badge nomor chapter di atas cover belum ada |

### 4.6 Jelajahi (3 layar)

| # | Layar Stitch | Tujuan | Komponen utama (dari screenshot) | Padanan di aplikasi | Kesenjangan |
|---|---|---|---|---|---|
| 18 | `jelajahi_katalog_genre` | Katalog + genre | Bilah cari ("Cari judul, penulis, atau genre…"); chip genre (Semua/Aksi/Fantasi/Romansa…); rak "Sedang Tren" (peringkat #1–#3 + rating bintang); rak "Rekomendasi Untukmu" (grid + chip genre) | `BrowseSourceScreen` + `GlobalSearchScreen` — sebagian | Tidak ada katalog lintas sumber dengan rak tren/rekomendasi (aplikasi: katalog per sumber + cari global); tidak ada data tren, rating, atau rekomendasi personal |
| 19 | `jelajahi_sumber_ekstensi` | Sumber & ekstensi | Segmen "Sumber / Ekstensi"; seksi "Terakhir Digunakan" (nama sumber, badge bahasa ID/EN, waktu, tombol Jelajahi); "Sumber Terpasang" (versi, deskripsi, tombol Terbaru + Jelajahi); chip filter bahasa | `BrowseTab()` (tab Sumber + Ekstensi) | Paling dekat dengan yang ada; selisih: seksi "Terakhir Digunakan" dan filter bahasa sebagai chip belum ada |
| 20 | `jelajahi_sorotan_peringkat` | Sorotan + peringkat | Kartu "Pilihan Editor" besar (badge TERPOPULER, genre, rating 4.9, sinopsis, tombol Baca Sekarang + bookmark); "Peringkat Teratas" (segmen Harian/Mingguan/Sepanjang Masa; daftar peringkat 1–4 + rating + jumlah pembaca) | **Belum ada di aplikasi** | Tidak ada padanan: tidak ada data editorial, peringkat, rating, atau jumlah pembaca di aplikasi maupun di sumber — fitur ini butuh backend/data baru, bukan sekadar tampilan |

### 4.7 Pengaturan (3 layar)

| # | Layar Stitch | Tujuan | Komponen utama (dari screenshot) | Padanan di aplikasi | Kesenjangan |
|---|---|---|---|---|---|
| 21 | `pengaturan_profil_preferensi_cepat` | Profil + preferensi cepat | Kartu "Akun BacaBareng" (avatar, badge "Cadangan Lokal Aktif", terakhir dicadangkan, tombol "Cadangkan"); "Preferensi Cepat" (toggle Mode Malam Membaca, Unduh Hanya via Wi-Fi, Notifikasi Chapter Baru); "Pengaturan Lanjutan" (Pembaca, Penyimpanan, Sumber & Ekstensi, Tentang) | `SettingsMainScreen` + `SettingsDataScreen` — sebagian | Tidak ada akun/profil (aplikasi lokal tanpa akun — kartu profil tidak bisa diadopsi apa adanya; yang bisa diadopsi: kartu status cadangan + tombol Cadangkan); toggle cepat belum ada di satu tempat (tersebar di sub-layar masing-masing) |
| 22 | `pengaturan_kartu_kategori` | Kategori berkartu | Kartu "Penyimpanan & Cache" (1,2 GB terpakai, tombol Bersihkan Cache, bilah pemakaian unduhan/cache/sisa); grid 2 kolom kartu kategori (Tampilan, Pembaca, Unduhan, Ekstensi, Cadangan, Keamanan); baris Tentang + Bantuan & Masukan | `SettingsMainScreen` | Kartu ringkasan penyimpanan + bilah pemakaian belum ada; grid kartu kategori 2 kolom belum ada (aplikasi memakai daftar + dua panel di tablet) |
| 23 | `pengaturan_daftar_terstruktur` | Daftar berkelompok | Grup Umum (Bahasa, Notifikasi Update); Tampilan & Pembaca (Tema, Arah Baca Default, Jaga Layar Tetap Menyala); Unduhan & Penyimpanan (Lokasi, Hapus Cache); Cadangan & Keamanan (Cadangkan & Pulihkan, Kunci Aplikasi); Tentang (Versi, Kebijakan Privasi) | `SettingsMainScreen` + sub-layar | Paling dekat dengan yang ada (struktur grup aplikasi sudah sama: Appearance, Library, Reader, Download, Tracking, Browse, Data, Security, Advanced); selisih hanya label/ikon dan urutan grup |

## 5. Tujuh layar utama (target implementasi pertama)

Satu varian per grup — dipilih yang **paling dekat dengan layar yang sudah
ada** (perubahan terkecil, nilai terbesar), bukan yang paling mewah:

| Grup | Layar utama | Alasan |
|---|---|---|
| Pustaka | `pustaka_3` (Fokus Lanjut Baca) | Grid yang ada dipertahankan; hanya tambah satu kartu hero "Lanjut Baca" (cover + progres + tombol Lanjut) di atasnya. Rak di `pustaka_1` butuh pengelompokan baru dan lebih banyak kerja. |
| Detail Komik | `detail_komik_kartu_terstruktur` | Paling dekat dengan `MangaScreen` yang ada (kartu-kartu + daftar chapter); yang baru hanya kartu progres membaca dan chip rentang chapter. "Komik Serupa" dan rating ditunda (tidak ada datanya). |
| Halaman Baca | `halaman_baca_kontrol_lengkap` | Menyatukan kontrol yang kini tersebar di dialog pengaturan reader menjadi bilah bawah (slider halaman, pindah chapter, arah baca, kecerahan, mode malam). Mode gulir vertikal (`halaman_baca_gulir_vertikal`) sudah menjadi mode default; imersif (`halaman_baca_imersif_penuh`) adalah varian tanpa chrome, bukan layar terpisah. |
| Update | `update_linimasa_harian` | Aplikasi sudah mengelompokkan update per tanggal — varian ini hanya mengubah baris menjadi kartu + chip filter horizontal. Sorotan (`update_sorotan_grid`) butuh kurasi editorial yang tidak ada. |
| Riwayat | `riwayat_linimasa_kronologis` | Aplikasi sudah mengelompokkan riwayat per tanggal — varian ini hanya menambah posisi halaman terakhir ("Hal. 12/42") dan tombol putar/hapus per baris. |
| Jelajahi | `jelajahi_sumber_ekstensi` | Padanan 1:1 dengan `BrowseTab` (tab Sumber + Ekstensi) yang sudah ada — tinggal penyelarasan visual (kartu sumber, seksi Terakhir Digunakan, chip bahasa). Katalog genre dan peringkat butuh data yang tidak ada. |
| Pengaturan | `pengaturan_daftar_terstruktur` | Struktur grup aplikasi sudah sama dengan varian ini — tinggal penyelarasan label, ikon, dan urutan grup. Kartu profil dan grid kategori butuh komponen baru. |

## 6. Kesenjangan terbesar

Diurutkan dari yang paling menghambat adopsi visual Stitch:

1. **Tidak ada data untuk fitur sosial/komunitas Stitch.** Rating bintang
   (4.9), jumlah pembaca ("1,8 Jt Pembaca"), "Pilihan Editor", "Peringkat
   Teratas", "Rekomendasi Untukmu", "Komik Serupa", dan tombol Komentar
   muncul di 9 dari 23 layar — semuanya butuh data yang tidak dimiliki
   aplikasi maupun sumber komik (ekstensi). Tanpa backend/data baru, bagian
   ini **tidak bisa diimplementasi**; layar harus diadopsi tanpa komponen
   tersebut. Satu-satunya layar tanpa padanan sama sekali adalah
   `jelajahi_sorotan_peringkat` (§4.6, #20).
2. **Tidak ada progres baca per judul di pustaka/riwayat.** Bilah progres %
   dan posisi halaman terakhir ("Hal. 12/42", "18 / 42 hal") muncul di
   pustaka (3 layar), detail (1), dan riwayat (2) — aplikasi menyimpan
   chapter terakhir yang dibaca, tetapi tidak menampilkan progres halaman
   per judul di kartu pustaka/riwayat. Ini komponen baru yang menyentuh
   model data baca, bukan sekadar tampilan.
3. **Tidak ada rak/section di pustaka dan update.** "Sedang Dibaca",
   "Baru Diperbarui", "Koleksi Favorit", "Sorotan Hari Ini" — pustaka dan
   update aplikasi saat ini satu daftar datar (per kategori/per tanggal).
   Rak butuh logika pengelompokan baru di `LibraryTab`/`UpdateScreen`.
4. **Tidak ada akun/profil.** Kartu "Akun BacaBareng" di pengaturan tidak
   bisa diadopsi apa adanya (aplikasi lokal tanpa akun). Yang bisa diadopsi:
   kartu status cadangan + tombol Cadangkan, dan "Preferensi Cepat" sebagai
   jalan pintas ke pengaturan yang sudah ada.
5. **Font kustom belum dipakai.** Plus Jakarta Sans + Inter (Stitch) vs
   font sistem (aplikasi). Perlu penambahan font + penetapan di tema.
6. **Selisih kecil token tema.** Primary container gelap (`#6750A4` Stitch
   vs `#4F378B` aplikasi) dan tertiary (emas `#E7C365` vs pink `#EFB8C8`);
   diputuskan agen tema saat implementasi (§2.4).
7. **Tab kelima berbeda.** Stitch: Pengaturan langsung. Aplikasi: Lainnya
   (More) berisi pengaturan + unduhan + kategori + statistik + tentang.
   Penyelarasan navigasi ini keputusan produk, bukan sekadar tampilan.

## 7. Catatan untuk agen implementasi

- Kerja per grup mengikuti §5; jangan mengerjakan ketujuh grup sekaligus
  tanpa perintah.
- Komponen yang **tidak** diimplementasi sampai ada keputusan/data baru:
  rating bintang, jumlah pembaca, Pilihan Editor, Peringkat Teratas,
  Rekomendasi Untukmu, Komik Serupa, Komentar, kartu akun/profil.
- Verifikasi mengikuti `AGENTS.md` repo: `./gradlew check` sebelum commit,
  dan perubahan UI dijalankan di device/emulator.
- Dokumen ini dibuat 2026-12-06 dari zip Stitch dan pemeriksaan langsung
  file-file di `app/src/main/java/` dan `domain/src/main/java/`.
