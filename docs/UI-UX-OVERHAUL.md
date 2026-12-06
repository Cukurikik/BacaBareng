# Rombak UI/UX BacaBareng — Rencana Implementasi

Dokumen rencana saja — **tidak ada kode aplikasi yang diubah**.
Ditulis 2026-12-06 ~17:40 WIB oleh agen perencana.

## 0. Dasar & sumber acuan

| Acuan | Isi yang dipakai |
|---|---|
| Proyek Stitch "BacaBareng Manga Library", ID `12997272707383944573` | 23 layar prototipe, tema gelap "Malam Membaca" |
| Zip ekspor `~/workspace/user/files/stitch_bacabareng_manga_library_0_bi8h.zip` | 23 folder `bacabareng_<nama>/` (`code.html` + `screen.png`) + `bacabareng/DESIGN.md` (9.638 byte). `code.html` hanya dibaca sebagai teks/mockup — **jangan disalin mentah ke Compose, jangan dijalankan di browser sebagai referensi perilaku** |
| `docs/DESIGN-STITCH.md` §4–§5 | Pemetaan 23 layar + 7 layar utama — dipakai sebagai dasar §1 dokumen ini |
| `docs/DECISIONS.md` butir 18–20 | Desain Stitch diadopsi sebagai acuan visual; sumber bawaan 9 sumber; CI sebagai mesin verifikasi |
| `docs/SCRAPER-PLAN.md` §3.1 + `docs/SCRAPER-AUDIT.md` | 9 sumber bawaan terverifikasi (lihat §4) |
| Skill yang dibaca sebelum menulis rencana ini | `generate-design` + `design-md` (google-labs Stitch), `stitch-ui-design` (mdskills), `material-3` (hamen, 667 baris), `android` (`~/workspace/skills-all/openclaw-easy/learned/android/SKILL.md`), plus `docs/SKILLS-DESIGN.md` §7 (alur Stitch → Compose manual, karena **tidak ada konverter Stitch HTML → Compose di disk**) |

### 0.1 Verifikasi inventaris (dilakukan saat rencana ini ditulis)

Seluruh inventaris layar di `DESIGN-STITCH.md` §3 **masih berlaku, tidak ada
perubahan**: `HomeScreen.kt` (`TopLevelRoute`: Library, Updates, History,
Browse, More — 5 tab bawah), `LibraryTab.kt`, `MangaScreen.kt`,
`ReaderActivity.kt`, `UpdatesScreen.kt`, `HistoryScreen.kt`, `BrowseTab.kt`,
`MoreTab.kt`, `SettingsMainScreen.kt` + 9 sub-layar, `DownloadQueueScreen.kt`,
`SettingsTrackingScreen.kt`, `ExtensionsScreen.kt`, `ExtensionStoresScreen.kt`,
`OnboardingScreen.kt` — semuanya ada di disk. Tambahan yang dikonfirmasi
untuk rencana ini: onboarding sudah ada dengan 4 langkah
(`ThemeStep`, `StorageStep`, `PermissionStep`, `GuidesStep`) — lihat §5.

### 0.2 Token desain yang dipakai (dari `DESIGN.md` Stitch)

Tema gelap aplikasi Fase 1 (seed `#6750A4`) sudah hampir sama persis dengan
Stitch; yang diadopsi penuh saat implementasi tema (§7, Agen A):

- Surface: `#141218`; container lowest `#0F0D13`, low `#1D1B20`, container
  `#211F26`, high `#2B2930`, highest `#36343A`; on-surface `#E7E0E9`,
  on-surface-variant `#CBC4D2`.
- Primary gelap `#CFBCFF` / on-primary `#381E72`; primary container `#6750A4`
  / on-primary-container `#E0D2FF`; secondary `#D0BCFF`; tertiary emas
  `#E7C365` (menggantikan pink `#EFB8C8` aplikasi saat ini — keputusan
  tertunda, lihat §8.1).
- Tipografi: Plus Jakarta Sans (headline/judul seri/header seksi) + Inter
  (isi/label/metadata/chapter). Aplikasi saat ini memakai font sistem —
  menambah kedua font adalah pekerjaan Agen A, bukan pemetaan.
- Bentuk: kartu/cover 8–16, chip/badge/tombol utama pill, sheet/dialog
  sudut atas 24. Spacing: margin/gutter 16; xs 4, sm 8, md 16, lg 24, xl 32.
- Elevasi: **tanpa drop shadow** — lapisan tonal surface-container +
  border 1px `rgba(202,196,208,0.12)`.
- Bilah bawah tinggi 80, target sentuh 48×48, tujuan aktif berindikator
  pill `#D0BCFF`. Baris chapter min. 56; chapter terbaca diredupkan ke 60%.

Selisih kecil yang masih terbuka (diputuskan Agen A saat implementasi,
dicatat di §8.1): primary gelap Stitch `#CFBCFF` vs aplikasi `#D0BCFF`;
primary container gelap `#6750A4` vs aplikasi `#4F378B`; tertiary emas
vs pink. Diskrepansi internal `DESIGN.md` Stitch sendiri: teks prosa
menyebut kanvas terdalam `#0E0D13`, sedangkan tabel tokennya `#0F0D13` —
pakai **tabel token** (`#0F0D13`, sama dengan tema aplikasi yang sudah ada).

Aturan M3 yang mengikat implementasi (skill `material-3` + `android`):
token lewat `MaterialTheme.colorScheme/typography/shapes`, **jangan hardcode**
`Color(0x…)` / `#hex` di composable; kontras teks 4,5:1, non-teks 3:1;
touch target ≥ 48dp; state hoisting; `key` primitif di lazy list;
`collectAsStateWithLifecycle()`; edge-to-edge via satu cara insets saja
(`Scaffold` `innerPadding`, jangan double padding).

---

## 1. Peta 23 layar Stitch → layar aplikasi

Konvensi kolom: **Berubah total** = layout/navigasi/komponen diganti mengikuti
Stitch. **Tidak berubah** = fitur/logika/data di baliknya tetap (ViewModel,
repository, use-case, model, navigasi antar-layar, string logika).
"Varian" = layar Stitch adalah variasi tampilan dari layar aplikasi yang
sama, bukan layar baru. **7 layar utama** (§1.8) dikerjakan pertama;
16 layar sisanya adalah varian/opsional yang diadopsi hanya bila layar
utamanya sudah hijau — jangan dikerjakan paralel dengan layar utama grup
yang sama (lihat §7).

### 1.1 Pustaka (4 layar) → `LibraryTab()` + `presentation/library/components/`

| # | Layar Stitch | Padanan | Berubah total (tampilan) | TIDAK berubah (fitur/logika) |
|---|---|---|---|---|
| 1 | `pustaka_1` — rak kurasi | `LibraryTab()` — varian | Rak horizontal "Sedang Dibaca" / "Baru Diperbarui" / "Koleksi Favorit" (carousel, badge jumlah belum dibaca, progres % di bawah judul); chip filter Semua/Sedang Dibaca/Selesai/Favorit | Kategori pustaka, isi tiap kategori, badge jumlah, mode tampil, aksi per judul (buka detail, hapus, tandai) |
| 2 | `pustaka_2` — grid polos | `LibraryTab()` — varian (CompactGrid/ComfortableGrid) | Grid 3 kolom cover 2:3 + judul + chapter terakhir + badge bulat lavender di sudut cover; tipografi judul Plus Jakarta Sans | Grid/list yang sudah ada, sortir, filter kategori, jumlah kolom per mode |
| 3 | `pustaka_3` — fokus Lanjut Baca ★ | `LibraryTab()` — varian | **Kartu hero "Lanjut Baca"** di atas grid: cover + "Terakhir dibaca", judul, Ch. 188/200, bilah progres, tombol "Lanjut" pill | Grid di bawah hero; logika "terakhir dibaca" yang sudah ada (chapter terakhir, bukan progres halaman — lihat §1.9) |
| 4 | `pustaka_tampilan_daftar` — mode daftar | `LibraryTab()` — varian (List) | Baris per judul: cover kecil, judul, "Ch. 200 • Dibaca 2 jam lalu", badge jumlah, bilah progres + % | Mode List yang sudah ada; aksi baris (buka, hapus, tandai) |

### 1.2 Detail Komik (4 layar) → `MangaScreen()` + `presentation/manga/components/`

| # | Layar Stitch | Padanan | Berubah total (tampilan) | TIDAK berubah (fitur/logika) |
|---|---|---|---|---|
| 5 | `detail_komik` — standar | `MangaScreen()` | CTA pill "Lanjut Baca Ch. 188"; tombol Favorit / Unduh / Komentar → **tombol Komentar DIHAPUS** (lihat §6); sinopsis + "Selengkapnya"; chip genre; daftar chapter dengan badge NEW, tanggal, ikon unduh, penanda "Terakhir dibaca" | Header info (cover, judul, author, artist, status, genre), daftar chapter, unduh per chapter, bookmark, tandai baca, filter scanlator, catatan |
| 6 | `detail_komik_hero_backdrop` — hero backdrop | `MangaScreen()` — varian | Cover besar sebagai backdrop + gradasi gelap; judul/author di atas gambar; tab "Detail / Chapter" terpisah | Isi tab Detail dan tab Chapter sama dengan layar standar; tidak ada data baru |
| 7 | `detail_komik_fokus_chapter` — fokus chapter | `MangaScreen()` | Kartu statistik 3 kolom (Status / 200 Chapter / — kolom ketiga **bukan rating**, lihat §6); kolom cari nomor chapter | Daftar chapter, filter/sortir chapter yang sudah ada |
| 8 | `detail_komik_kartu_terstruktur` — berkartu ★ | `MangaScreen()` — varian | **Kartu "Progres Membaca"** (terakhir dibaca Ch. 188, 94%, bilah progres, CTA di dalam kartu); kartu Sinopsis; kartu Daftar Chapter + chip rentang (151–200 / 101–150 / 1–100); rak "Komik Serupa" **DIHAPUS** (§6) | Semua aksi chapter (baca, unduh, tandai, bookmark); sinopsis; genre |

### 1.3 Halaman Baca (3 layar) → `ReaderActivity` + `presentation/reader/`

| # | Layar Stitch | Padanan | Berubah total (tampilan) | TIDAK berubah (fitur/logika) |
|---|---|---|---|---|
| 9 | `halaman_baca_gulir_vertikal` — gulir vertikal | `ReaderActivity` (Vertical/Webtoon/ContinuousVertical) | Bilah atas judul + chapter; bilah bawah navigasi chapter + indikator "12 / 42"; **kartu akhir chapter** "Lanjut ke Chapter Berikutnya?" bergaya Stitch | Mode baca, `ChapterTransition`, pemuatan halaman, arah baca |
| 10 | `halaman_baca_kontrol_lengkap` — kontrol lengkap ★ | `ReaderActivity` + `ReaderSettingsDialog` | Bilah bawah baru: slider "Hal. 12 / 42", tombol Ch. 187 / Ch. 189, Arah Baca, Kecerahan, Mode Malam (sebagai tombol cepat, bukan hanya di dialog); tombol Komentar **DIHAPUS** (§6) | Semua pengaturan reader yang sudah ada (General, ReadingMode, ColorFilter); dialog pengaturan tetap ada sebagai tempat lengkapnya |
| 11 | `halaman_baca_imersif_penuh` — imersif | `ReaderActivity` (overlay dapat disembunyikan) | Pill melayang "12 / 42 • Ch. 188" + tombol pengaturan; tanpa bilah atas/bawah | Mekanisme sembunyikan overlay dengan ketukan; semua mode baca |

### 1.4 Update (3 layar) → `UpdateScreen()` + `app/ui/updates/UpdatesTab.kt`

| # | Layar Stitch | Padanan | Berubah total (tampilan) | TIDAK berubah (fitur/logika) |
|---|---|---|---|---|
| 12 | `update_sorotan_grid` — sorotan | `UpdateScreen()` — varian | Rak "Sorotan Hari Ini" carousel kartu besar + grid "Semua Rilis Terbaru" 3 kolom — **rak sorotan TIDAK diimplementasi** (§6, tidak ada kurasi editorial); grid rilisan boleh diadopsi bila mudah | Pengelompokan per tanggal, unduh per chapter, multi-select |
| 13 | `update_linimasa_harian` — linimasa harian ★ | `UpdateScreen()` | Baris menjadi kartu (cover, judul, chapter + badge BARU, waktu, tombol unduh + **baca langsung**); chip filter horizontal Semua Rilis / Belum Dibaca / Favorit Pustaka (menggantikan dialog filter) | Pengelompokan per tanggal (`UpdatesUiModel.Header`), header "terakhir diperbarui", multi-select (bookmark / tandai baca / hapus), logika filter (hanya wadahnya pindah dari dialog ke chip) |
| 14 | `update_kartu_terstruktur` — kartu per seri | `UpdateScreen()` — varian | Kartu per seri (cover, judul, badge BARU/UP, waktu + **nama sumber**, chip genre, 2 chapter terbaru masing-masing dengan tombol Baca/Ulang) | Satu baris per chapter tetap menjadi fallback; aksi unduh/baca per chapter |

### 1.5 Riwayat (3 layar) → `HistoryScreen()` + `app/ui/history/HistoryTab.kt`

| # | Layar Stitch | Padanan | Berubah total (tampilan) | TIDAK berubah (fitur/logika) |
|---|---|---|---|---|
| 15 | `riwayat_linimasa_kronologis` — linimasa ★ | `HistoryScreen()` | Baris kartu + posisi halaman terakhir ("Hal. 12/42") + tombol putar + hapus per baris | Pengelompokan per tanggal relatif (`HistoryUiModel.Header`), hapus per item / hapus semua (dialog), tombol lanjutkan |
| 16 | `riwayat_kartu_progres` — kartu progres | `HistoryScreen()` — varian | **Kartu hero "Terakhir Dibaca"** (cover besar + badge 43%, genre, waktu, judul, "Ch. 188 • Halaman 18 dari 42", bilah progres, tombol "Lanjutkan Membaca"); daftar "Baru Saja Dibaca" + progres % | Daftar riwayat, hapus per item, lanjutkan baca |
| 17 | `riwayat_grid_visual` — grid visual | `HistoryScreen()` — varian | Mode grid 3 kolom cover + badge "Ch. 188" di atas cover + judul + waktu relatif; chip filter Semua/Sedang Dibaca/Selesai/Minggu… | Data riwayat; aksi per item sama dengan mode daftar |

### 1.6 Jelajahi (3 layar) → `BrowseTab()` + `presentation/browse/`

| # | Layar Stitch | Padanan | Berubah total (tampilan) | TIDAK berubah (fitur/logika) |
|---|---|---|---|---|
| 18 | `jelajahi_katalog_genre` — katalog + genre | `BrowseSourceScreen` + `GlobalSearchScreen` — sebagian | Bilah cari ("Cari judul, penulis, atau genre…"); chip genre (Semua/Aksi/Fantasi/Romansa…); rak "Sedang Tren" dan "Rekomendasi Untukmu" **DIHAPUS** (§6) | Katalog **per sumber** (bukan gabungan acak) — lihat §4; cari global lintas sumber |
| 19 | `jelajahi_sumber_ekstensi` — sumber & ekstensi ★ | `BrowseTab()` (tab Sumber + Ekstensi) | Segmen "Sumber / Ekstensi"; seksi "Terakhir Digunakan" (nama sumber, badge bahasa ID/EN, waktu, tombol Jelajahi); kartu "Sumber Terpasang" (versi, deskripsi, tombol Terbaru + Jelajahi); chip filter bahasa | Daftar sumber, daftar ekstensi, instalasi ekstensi, migrasi — lihat §3 untuk desain section Ekstensi |
| 20 | `jelajahi_sorotan_peringkat` — sorotan + peringkat | **Tidak ada padanan** | **TIDAK diimplementasi sama sekali** (§6): kartu "Pilihan Editor" + daftar "Peringkat Teratas" (Harian/Mingguan/Sepanjang Masa) butuh data editorial/peringkat/rating/jumlah pembaca yang tidak dimiliki aplikasi maupun sumber | — (tidak ada fitur yang dihapus, karena fiturnya memang tidak pernah ada) |

### 1.7 Pengaturan (3 layar) → `SettingsMainScreen` + sub-layar + `MoreTab()`

| # | Layar Stitch | Padanan | Berubah total (tampilan) | TIDAK berubah (fitur/logika) |
|---|---|---|---|---|
| 21 | `pengaturan_profil_preferensi_cepat` — profil + preferensi cepat | `SettingsMainScreen` + `SettingsDataScreen` — sebagian | **Kartu "Akun BacaBareng" DIHAPUS** (§6, tidak ada akun); yang diadopsi: kartu status cadangan ("Cadangan Lokal Aktif", terakhir dicadangkan, tombol "Cadangkan") + "Preferensi Cepat" (toggle Mode Malam Membaca, Unduh Hanya via Wi-Fi, Notifikasi Chapter Baru) sebagai jalan pintas ke pengaturan yang sudah ada | Semua pengaturan di balik toggle (tema, unduhan, notifikasi); cadangan & pulihkan |
| 22 | `pengaturan_kartu_kategori` — kategori berkartu | `SettingsMainScreen` | Kartu ringkasan "Penyimpanan & Cache" (1,2 GB terpakai, tombol Bersihkan Cache, bilah pemakaian unduhan/cache/sisa); grid 2 kolom kartu kategori (Tampilan, Pembaca, Unduhan, Ekstensi, Cadangan, Keamanan); baris Tentang + Bantuan & Masukan | Tujuan tiap kategori (sub-layar yang sudah ada); hitung pemakaian penyimpanan dari data yang sudah ada (unduhan + cache Coil) |
| 23 | `pengaturan_daftar_terstruktur` — daftar berkelompok ★ | `SettingsMainScreen` + sub-layar | Urutan + label + ikon grup diselaraskan ke Stitch: Umum (Bahasa, Notifikasi Update); Tampilan & Pembaca (Tema, Arah Baca Default, Jaga Layar Tetap Menyala); Unduhan & Penyimpanan (Lokasi, Hapus Cache); Cadangan & Keamanan (Cadangkan & Pulihkan, Kunci Aplikasi); Tentang (Versi, Kebijakan Privasi) | Struktur grup yang sudah ada (Appearance, Library, Reader, Download, Tracking, Browse, Data, Security, Advanced) — hanya label/ikon/urutan yang berubah, isinya tetap |

### 1.8 Tujuh layar utama (target implementasi pertama)

Satu varian per grup — dipilih yang **paling dekat dengan layar yang sudah
ada** (perubahan terkecil, nilai terbesar), sama seperti `DESIGN-STITCH.md` §5:

| Grup | Layar utama | Alasan |
|---|---|---|
| Pustaka | `pustaka_3` (Fokus Lanjut Baca) | Grid yang ada dipertahankan; hanya tambah satu kartu hero "Lanjut Baca" di atasnya |
| Detail Komik | `detail_komik_kartu_terstruktur` | Paling dekat dengan `MangaScreen` (kartu-kartu + daftar chapter); baru hanya kartu progres + chip rentang chapter |
| Halaman Baca | `halaman_baca_kontrol_lengkap` | Menyatukan kontrol yang kini tersebar di dialog menjadi bilah bawah; mode vertikal sudah default; imersif adalah varian tanpa chrome |
| Update | `update_linimasa_harian` | Sudah dikelompokkan per tanggal — hanya ubah baris jadi kartu + chip filter horizontal |
| Riwayat | `riwayat_linimasa_kronologis` | Sudah dikelompokkan per tanggal — hanya tambah posisi halaman + tombol putar/hapus per baris |
| Jelajahi | `jelajahi_sumber_ekstensi` | Padanan 1:1 dengan `BrowseTab` — tinggal penyelarasan visual + §3/§4 |
| Pengaturan | `pengaturan_daftar_terstruktur` | Struktur grup sudah sama — tinggal label, ikon, urutan grup |

### 1.9 Layar aplikasi yang TIDAK punya padanan Stitch (tetap ada, hanya ganti tema)

Layar-layar ini tidak muncul di 23 layar Stitch. Mereka **tidak dihapus,
tidak diubah logikanya** — hanya memakai token/komponen baru (§0.2) supaya
konsisten:

| Layar | File | Perlakuan |
|---|---|---|
| Antrean Unduhan | `app/ui/download/DownloadQueueScreen.kt` (+ `presentation/download/DownloadQueueList.kt`) | Tema + kartu unduhan baru; logika antrean, jeda, hapus tetap |
| Pelacak (Tracking) | `presentation/more/settings/screen/SettingsTrackingScreen.kt` | Tema + daftar berkelompok; login/penyegaran tracker tetap |
| Pencarian Global | `presentation/browse/GlobalSearchScreen.kt` | Bilah cari pill + chip (gaya Stitch §1.6 #18); logika cari lintas sumber tetap |
| Migrasi | `presentation/browse/MigrateSourceScreen.kt`, `MigrateSearchScreen.kt` | Tema saja |
| Kategori | `app/ui/category/` | Tema saja |
| Statistik | `app/ui/stats/` (+ `StatsScreen`) | Tema saja |
| Tentang / Lisensi / Bantuan | `presentation/more/settings/screen/about/` | Tema saja; tautan tetap ke `https://github.com/Cukurikik/BacaBareng` (DECISIONS butir 14–15) |
| Keamanan / Lanjutan / Data | `SettingsSecurityScreen.kt`, `SettingsAdvancedScreen.kt`, `SettingsDataScreen.kt` | Tema saja |
| Dialog & sheet bersama | `presentation/core/components/`, dialog reader | Token + radius pill/24 saja |

### 1.10 Yang baru dari sisi data (bukan sekadar tampilan) — dicatat jujur

Dua komponen Stitch menyentuh model data baca, bukan sekadar tampilan.
Keduanya **boleh ditunda ke gelombang 2** bila menghambat 7 layar utama —
layar utama tetap bisa tampil tanpa keduanya (progres disembunyikan, bukan
dipalsukan):

1. **Progres baca per judul** (bilah % + "Hal. 12/42", "18 / 42 hal") —
   muncul di pustaka (3 layar), detail (1), riwayat (2). Aplikasi menyimpan
   chapter terakhir yang dibaca, tetapi tidak menyimpan/menampilkan progres
   halaman per judul di kartu pustaka/riwayat. Butuh: sumber data progres
   halaman dari reader → model UI pustaka/riwayat → komponen bilah progres.
   Sampai tersedia: kartu hero Lanjut Baca menampilkan chapter terakhir
   saja, **tanpa** persen palsu.
2. **Rak/section di pustaka & update** ("Sedang Dibaca", "Baru Diperbarui",
   "Koleksi Favorit", "Sorotan Hari Ini") — pustaka dan update saat ini satu
   daftar datar (per kategori/per tanggal). Rak butuh logika pengelompokan
   baru di `LibraryTab`/`UpdateScreen`. `pustaka_1` (rak kurasi) adalah
   varian gelombang 2, bukan layar utama.

---

## 2. Prinsip rombak

1. **Fitur tidak berbeda jauh.** Pustaka, detail, baca, update, riwayat,
   jelajahi, pengaturan, unduhan, pelacak **tidak dihapus dan tidak diubah
   logikanya**. Yang dirombak: tampilan + navigasi + komponen.
2. **Prototipe Stitch bukan kode final.** Yang diadopsi: tata letak,
   hierarki, token visual. Perilaku, data, dan navigasi tetap mengikuti
   arsitektur aplikasi yang ada. Semua judul, angka chapter, dan rating di
   screenshot Stitch adalah data contoh — bukan data nyata.
3. **Satu varian per grup dulu** (§1.8). Varian lain menyusul setelah layar
   utama grup itu hijau di device — jangan kerjakan 4 varian pustaka
   sekaligus.
4. **Tanpa data palsu.** Komponen yang tidak punya data dihilangkan dari
   layar (§6), bukan diisi angka contoh. Kartu yang datanya belum ada
   (progres halaman) disembunyikan, bukan diisi "94%" karangan.
5. **Token, bukan hardcode.** Semua warna/jarak/radius lewat
   `MaterialTheme` + token tema (§0.2). Audit kepatuhan: grep `Color(0x`
   dan `#hex` di file yang diubah harus 0 (pola skill `material-3`).
6. **Navigasi bawah tetap 5 tab** (Library, Updates, History, Browse,
   More) — Stitch memakai 5 tab dengan tab kelima "Pengaturan" langsung,
   sedangkan aplikasi memakai "Lainnya (More)" berisi pengaturan +
   unduhan + kategori + statistik + tentang. **Tab More dipertahankan**
   (menghapusnya berarti memindahkan unduhan/kategori/statistik/tentang
   entah ke mana — lihat §8.2). Penyelarasan label/ikon 5 tab mengikuti
   Stitch sebatas tidak mengubah tujuannya.
7. **Aksesibilitas & performa ikut, bukan hiasan.** Kontras 4,5:1 teks /
   3:1 non-teks, touch ≥ 48dp, `contentDescription` pada ikon,
   `key` primitif di lazy list, `collectAsStateWithLifecycle()`,
   edge-to-edge satu cara insets. Daftar panjang (chapter, update,
   riwayat) tetap lazy — jangan ganti jadi `Column` + scroll.
8. **Satu concern per commit; `./gradlew check` sebelum commit; perubahan
   UI dijalankan di device/emulator** (AGENTS.md repo). Bila check lokal
   terblokir infrastruktur VM (preseden DECISIONS butir 20), CI menjadi
   mesin verifikasi — laporkan jujur, jangan klaim hijau.

---

## 3. Desain section Ekstensi

Masalah yang diselesaikan: di Mihon upstream, sumber online datang dari APK
ekstensi dan alur "tambah Repository GitHub" adalah gerbang utama — pengguna
baru yang tidak tahu repo apa pun tidak melihat konten apa pun. Di BacaBareng
hal itu **sudah tidak boleh terjadi**, karena 9 sumber bawaan sudah ada
(DECISIONS butir 19).

### 3.1 Prinsip

1. **Sumber bawaan adalah sumber default yang langsung tampil.** Pengguna
   membuka Jelajahi → langsung melihat 9 sumber bawaan + katalognya (§4),
   tanpa langkah apa pun.
2. **Ekstensi APK hanya opsi tambahan.** Tempatnya sendiri, jelas terpisah,
   dan tidak pernah menghalangi jalan ke sumber bawaan.
3. **Pengguna TIDAK WAJIB isi Repository GitHub.** Alur repo manual
   disembunyikan jadi **opsional lanjutan** ("Tambah repositori kustom"),
   bukan gerbang utama, bukan langkah onboarding, bukan dialog yang muncul
   saat pertama membuka Jelajahi.
4. **Jangan pura-pura ekstensi = sumber bawaan.** Keduanya dibedakan secara
   visual dan penamaan di semua layar (badge "Bawaan" vs "Ekstensi").

### 3.2 Struktur layar Jelajahi (berdasarkan `jelajahi_sumber_ekstensi` ★ + §4)

```
Jelajahi (BrowseTab — 3 tab atas: Sumber | Ekstensi | Migrasi)
│
├── Tab SUMBER  ← tab default saat pertama dibuka
│   ├── Bilah cari pill ("Cari judul, penulis, atau genre…")
│   ├── Chip filter bahasa: Semua | ID | EN
│   ├── Seksi "Terakhir Digunakan"
│   │   └── kartu sumber: nama, badge bahasa ID/EN, waktu terakhir dibuka,
│   │       tombol "Jelajahi"  (kosong → seksi disembunyikan, bukan diisi palsu)
│   ├── Seksi "Sumber Bawaan"  ← 9 sumber, selalu tampil, tanpa repo
│   │   └── kartu per sumber: nama, badge "Bawaan", badge bahasa,
│   │       deskripsi singkat, tombol "Jelajahi" (+ "Terbaru" bila ada)
│   └── Seksi "Sumber dari Ekstensi"  ← hanya bila ada ekstensi terpasang
│       └── kartu per sumber (badge "Ekstensi", nama ekstensi asalnya)
│
├── Tab EKSTENSI  ← tempat sendiri yang jelas terpisah
│   ├── Penjelasan satu baris: "Ekstensi menambah sumber dari pengembang
│   │   lain. Sumber bawaan di tab Sumber sudah bisa dipakai tanpa ekstensi."
│   ├── Daftar ekstensi terpasang (kartu: nama, versi, deskripsi,
│   │   tombol Terbaru / Detail / Hapus) — sama seperti sekarang
│   ├── Tombol "Pasang dari APK" (file lokal, alur yang sudah ada)
│   └── "Tambah repositori kustom"  ← collapsible / layar lanjutan tersendiri
│       (ExtensionStoresScreen) — berisi daftar repo + tambah repo manual.
│       TIDAK tampil di tab Sumber, TIDAK tampil di onboarding.
│
└── Tab MIGRASI  ← tidak berubah
```

### 3.3 Aturan implementasi section Ekstensi

- `SourcesScreen.kt` (tab Sumber): tambah seksi "Terakhir Digunakan" +
  seksi "Sumber Bawaan" vs "Sumber dari Ekstensi" + chip filter bahasa.
  Sumber bawaan dibaca dari `BundledSources.all()` (sudah terdaftar di
  `AndroidSourceManager`); sumber ekstensi dari `ExtensionManager` seperti
  sekarang. **Jangan gabungkan keduanya ke satu daftar acak** (§4).
- `ExtensionsScreen.kt` (tab Ekstensi): tambah blok penjelasan satu baris
  di atas daftar; tombol tambah repo **dipindah keluar** dari layar ini ke
  `ExtensionStoresScreen` (layar lanjutan). Layar ini tidak lagi
  menampilkan form tambah repo.
- `ExtensionStoresScreen.kt` (+ `ExtensionStoresContent.kt`,
  `ExtensionStoresDialogs.kt`): tetap berfungsi penuh (tambah/hapus repo,
  backup/restore repo) — hanya jalurnya yang menjadi "lanjutan", bukan
  gerbang. Tautan ke layar ini dari tab Ekstensi berupa satu baris
  "Tambah repositori kustom →".
- `BrowseSourceScreen.kt` (katalog per sumber): tidak berubah logikanya;
  hanya tema + header sumber (nama, badge Bawaan/Ekstensi, bahasa).
- Keamanan/kepercayaan ekstensi (`TrustExtension`, instalasi APK) tidak
  berubah — hanya tampilannya.
- String baru Bahasa Indonesia dulu (base), Inggris sebagai terjemahan
  (DECISIONS butir 4). Contoh string: "Sumber Bawaan", "Sumber dari
  Ekstensi", "Terakhir Digunakan", "Tambah repositori kustom",
  "Ekstensi menambah sumber dari pengembang lain. Sumber bawaan sudah
  bisa dipakai tanpa ekstensi."

---

## 4. Scraper langsung tampil — katalog per sumber

### 4.1 Sembilan sumber bawaan (final, dari SCRAPER-PLAN §3.1 + SCRAPER-AUDIT)

| # | Sumber | Kelas | Bahasa | Konten | Status verifikasi |
|---|---|---|---|---|---|
| K1 | Mangatoon | `MangatoonSource` | id | Komik, NSFW | OK (curl) |
| K2 | KomikDewasa | `KomikDewasaSource` | id | Komik, NSFW | OK (curl) |
| K4 | Komiku | `KomikuSource` | id | Komik | OK (curl, payload RSC) |
| K7 | Zhuxi Manhwa | `ZhuxiManhwaSource` | id | Komik | OK (curl, BloggerFeed) |
| K8 | LS Scanlation | `LsScanlationSource` | id | Komik, MIXED | OK (curl; situs tampak tak update sejak Jun 2023) |
| K9 | AsuraScans | `AsuraScansSource` | en | Komik | **SEBAGIAN** — browse/cari terverifikasi; detail/chapter/baca belum (Cloudflare 403 ke curl). Tetap terdaftar; bila detail/baca gagal di perangkat, turun ke DITUNDA |
| K10 | Thrive | `ThriveSource` | id | Komik | OK (curl) |
| A3 | Anoboy | `AnoboySource` | id | Anime — katalog + detail + daftar episode saja | OK (curl); `getPageList` kosong dengan sengaja (**tidak ada pemutar video**) |
| D1 | Jucelebrity | `JucelebritySource` | id | Drama — katalog + detail + daftar episode saja | OK (curl); `getPageList` kosong dengan sengaja (**tidak ada pemutar video**) |

Filter dewasa: sumber NSFW/MIXED difilter toggle `enabledContentWarnings`
yang sudah ada (default repo: SAFE+MIXED+NSFW aktif). Rombak UI **tidak
mengubah** perilaku filter ini — hanya menampilkan badge konten di kartu
sumber bila relevan.

### 4.2 Aturan tampilan katalog

1. **Katalog per sumber, bukan gabungan acak.** Tiap sumber bawaan tampil
   di halamannya masing-masing sesuai sumbernya (`BrowseSourceScreen` per
   sumber). Tidak ada "campur semua sumber jadi satu feed" — pengguna
   selalu tahu konten ini dari sumber mana.
2. **Jalan masuknya:** Jelajahi → tab Sumber → kartu sumber → katalog
   sumber itu (Populer / Terbaru / Cari di dalam sumber). Cari global
   (`GlobalSearchScreen`) tetap ada sebagai jalan kedua, dan hasilnya
   **dikelompokkan per sumber**, bukan satu daftar campur.
3. **Kartu sumber menampilkan yang benar-benar diketahui:** nama, bahasa,
   badge "Bawaan", deskripsi singkat (jenis konten: Komik/Anime/Drama),
   status ketersediaan bila diketahui (mis. AsuraScans: "Detail & baca
   belum terverifikasi"). **Jangan tampilkan** jumlah judul, rating,
   atau "populer" bila angkanya tidak ada.
4. **Anime/drama jujur soal batasnya.** Anoboy & Jucelebrity menampilkan
   katalog + detail + daftar episode; mengetuk episode **tidak memutar
   apa pun** (tidak ada player/video extractor di app ini — SCRAPER-PLAN
   §1.3). Di layar detail episode, tampilkan penjelasan singkat bahwa
   pemutaran video belum didukung — jangan tampilkan tombol play palsu.
5. **State kosong & error jujur.** Sumber yang mengembalikan daftar kosong
   / error menampilkan state kosong dengan alasannya ("Sumber tidak
   merespons", "Perlu koneksi internet"), bukan grid kosong tanpa
   penjelasan. Sumber DITUNDA (OtakuDesu, Samehadaku, Kuramanime,
   IndoManhwa, Bacami, ManhuaRMTL, Meownime) **tidak ditampilkan sama
   sekali** — jangan tampilkan kartu sumber mati.
6. **Tidak ada perubahan pada class scraper dalam rombak ini.** Rombak UI
   hanya memanggil API katalog yang sudah ada (`getPopularManga`,
   `getLatestUpdates`, `fetchSearchManga`, `getMangaDetails`,
   `getChapterList`). Perbaikan scraper adalah pekerjaan terpisah.

---

## 5. Alur onboarding baru

### 5.1 Keadaan sekarang (terverifikasi dari disk)

`OnboardingScreen.kt` sudah ada dengan 4 langkah berurutan:
`ThemeStep` (pilih tema) → `StorageStep` (penyimpanan) → `PermissionStep`
(izin) → `GuidesStep` (panduan + pulihkan backup). Judul: ikon
`RocketLaunch`, heading + deskripsi, tombol "Berikutnya"/"Selesai".

### 5.2 Alur baru (4 langkah, tanpa langkah tak perlu)

```
Langkah 1 — Sambutan
  Kartu sambutan: logo/nama BacaBareng, satu kalimat apa itu aplikasi
  ("Baca komik, anime, dan drama dari berbagai sumber, gratis, tanpa akun.")
  + tombol "Mulai". Tidak ada form, tidak ada akun, tidak ada login.
  (BARU — menggantikan langsung masuk ke pilih tema tanpa konteks.)

Langkah 2 — Bahasa & Tema
  Bahasa: Indonesia (default) / English — langsung mengubah string UI.
  Tema: Malam Membaca (default, gelap #6750A4) / Terang / ikuti sistem.
  Pratinjau langsung: kartu contoh kecil dengan token tema yang dipilih.
  (GABUNGAN dari ThemeStep yang sudah ada + pilihan bahasa yang
  sebelumnya tidak ada di onboarding — bahasa selama ini hanya di
  Pengaturan. Logika penyimpanan preferensi bahasa/tema yang sudah ada
  dipakai ulang.)

Langkah 3 — Pilih Sumber Favorit
  Daftar 9 sumber bawaan (§4.1) dengan checkbox; default: semua
  terpilih. Menjelaskan: "Sumber ini langsung bisa dipakai — tanpa
  tambah repositori, tanpa ekstensi."
  Pilihan disimpan sebagai preferensi (urutan/penanda favorit di tab
  Sumber + urutan "Terakhir Digunakan"); sumber yang tidak dipilih
  tetap ada di Jelajahi, hanya tidak ditandai favorit — TIDAK
  disembunyikan permanen, TIDAK dihapus.
  (BARU — langkah ini menggantikan kebingungan "aplikasi kosong"
  saat pertama dibuka. Bukan gerbang repo/ekstensi: tidak ada isian
  URL GitHub di langkah ini.)

Langkah 4 — Izin (seperlunya saja)
  Hanya izin yang benar-benar dipakai: notifikasi (untuk "Chapter baru")
  — dan penyimpanan bila diperlukan unduhan. Tiap izin dijelaskan
  satu baris kenapa diminta; tombol "Lewati" selalu ada; menolak
  tidak memblokir masuk ke aplikasi.
  (PENYEDERHANAAN dari PermissionStep + StorageStep yang sudah ada:
  digabung jadi satu langkah, tanpa langkah panduan terpisah.)

Selesai → langsung ke Pustaka (tab Library) — bukan ke Jelajahi,
bukan ke layar kosong. Bila pengguna memilih sumber favorit di
langkah 3, Pustaka tetap kosong secara jujur (belum ada yang
ditambahkan ke pustaka) dengan kartu kosong yang mengarah ke Jelajahi.
```

### 5.3 Aturan onboarding

- **Tanpa langkah tak perlu:** tidak ada akun/login, tidak ada repo
  GitHub, tidak ada ekstensi, tidak ada panduan panjang (panduan
  dipindah ke Pengaturan → Bantuan, tautan ke repo — DECISIONS butir 15).
  `GuidesStep` yang lama dihapus dari onboarding (isinya dipindah, bukan
  dihilangkan dari aplikasi).
- **Bisa dilewati & bisa diulang:** tombol "Lewati" di tiap langkah
  (kecuali sambutan yang hanya tombol "Mulai"); onboarding bisa dibuka
  lagi dari Pengaturan → Tentang ("Tampilkan lagi pengenalan").
- **Konsisten tema malam membaca:** seluruh langkah memakai token §0.2
  (surface `#141218`, primary `#6750A4`/`#CFBCFF`, Plus Jakarta Sans
  untuk judul langkah, Inter untuk isi). Tidak ada ilustrasi terang
  atau warna di luar token.
- **State bertahan:** pilihan tiap langkah tersimpan saat langkah itu
  selesai (`rememberSaveable` + preferensi), jadi rotasi/proses mati
  tidak mengulang dari awal (aturan state skill `android` §4).
- **File yang disentuh:** hanya `presentation/more/onboarding/`
  (`OnboardingScreen.kt`, `ThemeStep.kt`, `StorageStep.kt`,
  `PermissionStep.kt`, `GuidesStep.kt` — dirombak/digabung/dihapus
  sesuai §5.2) + string onboarding baru. Bukan wewenang rombak ini
  mengubah kapan onboarding muncul (logika pemicu pertama kali) —
  kecuali bila pemicu itu menghalangi alur baru.
- **Bahasa onboarding:** Indonesia dulu (base), Inggris terjemahan.

---

## 6. Daftar yang TIDAK diimplementasi (tidak ada datanya)

Aturan: **jangan pura-pura ada.** Komponen di bawah ini muncul di 9 dari
23 layar Stitch, tetapi datanya tidak dimiliki aplikasi maupun sumber
komik (ekstensi). Mereka **dihapus dari desain layar**, bukan diganti
angka contoh. Keputusan ini sudah dicatat di DECISIONS butir 18 dan
DESIGN-STITCH §6.1 — ditegaskan lagi di sini sebagai daftar final.

| # | Komponen Stitch | Muncul di layar | Alasan tidak ada datanya | Yang dilakukan sebagai gantinya |
|---|---|---|---|---|
| 1 | Rating bintang (mis. "4.9") | detail (3 layar), jelajahi (2), update (1) | Sumber tidak menyediakan rating | Kolom statistik detail diisi Status / Jumlah Chapter / Bahasa — tanpa bintang; tidak ada angka rating di mana pun |
| 2 | Jumlah pembaca ("1,8 Jt Pembaca") | jelajahi peringkat | Tidak ada data pembaca | Dihapus; kartu tidak menampilkan jumlah pembaca |
| 3 | Pilihan Editor | update sorotan, jelajahi sorotan | Butuh kurasi editorial — tidak ada editor/backend | Rak sorotan tidak dibuat; layar `update_sorotan_grid` hanya diambil grid rilisannya |
| 4 | Peringkat / Peringkat Teratas (Harian/Mingguan/Sepanjang Masa) | `jelajahi_sorotan_peringkat` | Tidak ada data peringkat | **Seluruh layar `jelajahi_sorotan_peringkat` tidak diimplementasi** — tidak ada padanan di aplikasi |
| 5 | Rekomendasi Untukmu | `jelajahi_katalog_genre` | Tidak ada data personalisasi/riwayat agregat | Rak rekomendasi dihapus; katalog genre hanya menampilkan chip genre + katalog per sumber |
| 6 | Komik Serupa | `detail_komik_kartu_terstruktur` | Tidak ada data kemiripan antar judul | Rak dihapus; kartu detail berakhir di daftar chapter |
| 7 | Komentar | detail, reader | Tidak ada sistem komentar/akun/backend | Tombol Komentar dihapus dari detail & reader; tidak ada layar komentar |
| 8 | Kartu akun / profil ("Akun BacaBareng", avatar, cadangan akun) | `pengaturan_profil_preferensi_cepat` | Aplikasi lokal tanpa akun | Kartu akun dihapus; yang diadopsi hanya kartu status **cadangan lokal** + tombol "Cadangkan" (data lokal yang memang ada) |
| 9 | "Sedang Tren" (peringkat #1–#3 + rating) | `jelajahi_katalog_genre` | Tidak ada data tren | Rak dihapus |
| 10 | Jumlah pembaca / "UP" berbasis data sosial lain | update, detail | Tidak ada datanya | Badge "NEW"/"UP" **boleh** dipakai hanya bila datanya memang ada (chapter baru dari sumber = NEW; update = UP) — bukan angka sosial |

Catatan: "Terakhir Digunakan" (§3.2) dan "Terakhir dibaca" adalah data
lokal yang memang ada (riwayat pemakaian sumber, chapter terakhir) —
bukan data palsu, jadi boleh tampil. Progres halaman % (§1.10) adalah
data yang *bisa* ada tapi belum ditampilkan — statusnya "ditunda ke
gelombang 2", bukan "tidak ada datanya".

---

## 7. Pembagian kerja implementasi — 3 agen tanpa tabrakan

### 7.1 Prinsip pembagian

- **Satu agen = satu area file yang tidak bersinggungan.** Batas antar-agen
  adalah batas file/direktori, bukan batas layar — karena satu layar
  (mis. Detail) menyentuh tema + komponen bersama + layar itu sendiri.
- **Agen A (Tema & Komponen) harus selesai dan hijau dulu** sebelum Agen B
  dan C memakai token/komponennya. B dan C boleh mulai membaca dan
  menyiapkan, tetapi tidak commit perubahan layar sebelum token Agen A
  mendarat — kalau tidak, B/C akan hardcode warna sementara dan menimbulkan
  konflik.
- **Satu concern per commit; `./gradlew check` sebelum commit** (AGENTS.md).
  Bila check lokal terblokir infrastruktur VM, verifikasi lewat CI
  (DECISIONS butir 20) — laporkan jujur.
- **Jangan sentuh:** class scraper (`app/source/bundled/`), `gradle/`,
  logika ViewModel/repository/use-case, string di luar area masing-masing,
  `AndroidSourceManager` (kecuali Agen B §7.3 bila perlu penanda favorit).

### 7.2 Agen A — Tema, tipografi & komponen bersama (fondasi, jalan dulu)

| Area | File yang disentuh (eksklusif Agen A) |
|---|---|
| Token warna | `presentation/theme/colorscheme/BacaBarengColorScheme.kt` (selaraskan ke §0.2; putuskan selisih §8.1), `presentation/theme/BacaBarengTheme.kt` |
| Font | Tambah resource Plus Jakarta Sans + Inter; `presentation/theme/` (Typography) — font sistem diganti di tema, bukan per layar |
| Komponen bersama | `presentation/core/components/` (kartu, chip, badge, bilah cari pill, tombol pill, bilah progres, kartu hero, bottom bar 80dp + indikator pill) — komponen baru dipakai B & C, jadi API-nya dibekukan setelah Agen A selesai |
| String tema | String yang hanya soal tema (nama tema "Malam Membaca" dsb.) |
| Verifikasi | `./gradlew check`; screenshot/uji di device: semua layar lama tetap jalan dengan tema baru (belum ada layar yang dirombak — hanya token yang berubah) |

**Dilarang untuk Agen A:** mengubah layout layar mana pun; mengubah
navigasi; mengubah logika.

### 7.3 Agen B — Pustaka, Detail, Reader, Onboarding (jalur baca)

| Area | File yang disentuh (eksklusif Agen B) |
|---|---|
| Pustaka | `app/ui/library/LibraryTab.kt`, `presentation/library/components/` (LibraryContent, LibraryCompactGrid, LibraryComfortableGrid, LibraryList, LibraryTabs, LibraryBadges) — layar utama `pustaka_3` dulu, varian lain gelombang 2 |
| Detail | `presentation/manga/MangaScreen.kt`, `presentation/manga/components/` — layar utama `detail_komik_kartu_terstruktur` dulu |
| Reader | `app/ui/reader/ReaderActivity.kt`, `presentation/reader/` (bilah bawah kontrol cepat §1.3 #10; pill melayang imersif; kartu akhir chapter) — dialog `ReaderSettingsDialog` tetap, hanya dipanggil dari tempat baru |
| Onboarding | `presentation/more/onboarding/` (OnboardingScreen, ThemeStep, StorageStep, PermissionStep, GuidesStep — dirombak sesuai §5) + string onboarding |
| Progres baca (§1.10.1) | **Gelombang 2, di luar tugas Agen B gelombang 1** — bila Agen B menyentuh model data baca, itu pekerjaan terpisah yang butuh perintah sendiri |
| Verifikasi | `./gradlew check`; uji di device: pustaka → detail → baca → kembali, semua mode baca, rotasi |

**Dilarang untuk Agen B:** `presentation/theme/`, `presentation/browse/`,
`presentation/updates/`, `presentation/history/`, `presentation/more/settings/`,
`app/ui/home/HomeScreen.kt` (navigasi bawah — lihat Agen C).

### 7.4 Agen C — Update, Riwayat, Jelajahi (+ Ekstensi), Pengaturan, Navigasi

| Area | File yang disentuh (eksklusif Agen C) |
|---|---|
| Navigasi bawah | `app/ui/home/HomeScreen.kt` (label/ikon 5 tab mengikuti Stitch sebatas tidak mengubah tujuan; tab More dipertahankan — §2.6) |
| Update | `presentation/updates/UpdatesScreen.kt`, `app/ui/updates/UpdatesTab.kt` — layar utama `update_linimasa_harian` dulu |
| Riwayat | `presentation/history/HistoryScreen.kt`, `app/ui/history/HistoryTab.kt` — layar utama `riwayat_linimasa_kronologis` dulu |
| Jelajahi + Sumber | `app/ui/browse/BrowseTab.kt`, `presentation/browse/SourcesScreen.kt`, `presentation/browse/BrowseSourceScreen.kt`, `presentation/browse/GlobalSearchScreen.kt` — struktur §3.2 + katalog per sumber §4 |
| Ekstensi | `presentation/browse/ExtensionsScreen.kt`, `ExtensionDetailsScreen.kt`, `ExtensionFilterScreen.kt`, `presentation/more/settings/screen/browse/ExtensionStoresScreen.kt` + komponennya — desain §3.3 |
| Pengaturan + Lainnya | `app/ui/more/MoreTab.kt`, `presentation/more/settings/screen/SettingsMainScreen.kt` + 9 sub-layar (hanya label/ikon/urutan/tema — isi sub-layar tidak diubah), `app/ui/download/DownloadQueueScreen.kt` (tema + kartu), `presentation/more/settings/screen/SettingsTrackingScreen.kt` (tema) |
| Verifikasi | `./gradlew check`; uji di device: update → riwayat → jelajahi per sumber → ekstensi → pengaturan → unduhan |

**Dilarang untuk Agen C:** `presentation/theme/`, `presentation/library/`,
`presentation/manga/`, `presentation/reader/`,
`presentation/more/onboarding/`.

### 7.5 Matriks tabrakan (cek cepat sebelum commit)

| File/area | Agen |
|---|---|
| `presentation/theme/**`, `presentation/core/components/**` | A |
| `app/ui/library/**`, `presentation/library/**`, `presentation/manga/**`, `app/ui/reader/**`, `presentation/reader/**`, `presentation/more/onboarding/**` | B |
| `app/ui/home/**`, `app/ui/updates/**`, `presentation/updates/**`, `app/ui/history/**`, `presentation/history/**`, `app/ui/browse/**`, `presentation/browse/**`, `app/ui/more/**`, `presentation/more/settings/**`, `app/ui/download/**` | C |
| `app/source/bundled/**`, `gradle/**`, ViewModel/repository/use-case, `AndroidSourceManager` | Tidak ada (di luar rombak) |
| `i18n` strings | Masing-masing agen hanya string areanya sendiri; Agen A: tema; Agen B: pustaka/detail/reader/onboarding; Agen C: update/riwayat/jelajahi/ekstensi/pengaturan |

Urutan: **A → (B dan C paralel)** → integrasi (koordinator menjalankan
`./gradlew check` + uji device per jalur) → gelombang 2 (varian layar
§1, progres baca §1.10.1, rak pustaka/update §1.10.2).

---

## 8. Yang masih butuh keputusan owner

### 8.1 Keputusan kecil (bisa diputuskan Agen A saat implementasi, catat di DECISIONS)

1. **Primary container gelap:** Stitch `#6750A4` vs aplikasi `#4F378B` —
   rekomendasi rencana ini: pakai Stitch `#6750A4` (konsisten dengan seed
   tema + tombol CTA).
2. **Tertiary:** emas Stitch `#E7C365` vs pink aplikasi `#EFB8C8` —
   rekomendasi: emas (dipakai jarang, hanya aksen).
3. **Primary gelap:** `#CFBCFF` vs `#D0BCFF` (selisih 1 langkah, tidak
   terlihat) — pakai `#CFBCFF` (tabel token Stitch).

### 8.2 Keputusan owner (jangan diasumsikan)

4. **Tab kelima: More vs Pengaturan langsung.** Rencana ini mempertahankan
   More (§2.6). Bila owner mau tab kelima jadi Pengaturan langsung seperti
   Stitch, perlu diputuskan ke mana pindahnya Unduhan, Kategori, Statistik,
   dan Tentang (opsi: masuk ke dalam Pengaturan sebagai grup, atau jadi
   tujuan di tempat lain).
5. **Progres baca per judul (§1.10.1):** apakah dikerjakan di gelombang 2
   (butuh perubahan model data baca), atau layar utama tampil tanpa persen
   progres untuk seterusnya? Rencana ini merekomendasikan gelombang 2.
6. **Rak pustaka/update (§1.10.2):** apakah pengelompokan rak ("Sedang
   Dibaca", "Baru Diperbarui", "Koleksi Favorit") dikerjakan gelombang 2,
   atau pustaka tetap satu grid/list per kategori?
7. **AsuraScans bila detail/baca gagal di perangkat:** turun ke DITUNDA
   (kartu sumber dihapus dari Jelajahi) atau tetap tampil dengan peringatan?
   Rencana ini merekomendasikan turun ke DITUNDA — perlu verifikasi
   perangkat dulu (SCRAPER-AUDIT §2.5).
8. **Distribusi font:** Plus Jakarta Sans + Inter diambil dari mana
   (Google Fonts, disertakan sebagai resource — lisensi OFL, perlu
   dicatat di layar lisensi) — dan apakah menambah ukuran APK sebesar
   font tersebut dapat diterima owner.
9. **Layar `jelajahi_sorotan_peringkat`:** rencana ini tidak
   mengimplementasikannya sama sekali (§1.6 #20, §6). Bila owner suatu
   hari mau peringkat/editorial, itu butuh backend/data baru — bukan
   pekerjaan rombak UI ini.

### 8.3 Bukan keputusan owner — sudah diputuskan, jangan dibuka lagi

- Desain Stitch diadopsi (DECISIONS butir 18); 9 sumber bawaan final
  (butir 19); string Indonesia default (butir 4); tema malam membaca
  seed `#6750A4` (butir 5, sementara — owner bisa ganti seed, tapi
  bukan dalam rombak ini); CI sebagai mesin verifikasi (butir 20).

---

## 9. Urutan kerja & definisi selesai

1. Agen A: tema + komponen bersama → check hijau → device: layar lama
   tetap jalan dengan tema baru.
2. Agen B + C paralel (masing-masing areanya, §7) → check hijau per agen
   → device per jalur (§7.3/§7.4).
3. Integrasi oleh koordinator: `./gradlew check` penuh + uji device
   ujung-ke-ujung (onboarding baru → pilih sumber → katalog per sumber →
   pustaka → detail → baca → update → riwayat → pengaturan).
4. Gelombang 2 (perintah terpisah): varian layar §1, progres baca §1.10.1,
   rak §1.10.2, keputusan owner §8.2 yang sudah terjawab.

**Definisi selesai rombak gelombang 1:** 7 layar utama (§1.8) tampil
mengikuti Stitch tanpa komponen §6; 9 sumber bawaan langsung tampil per
sumber (§4); ekstensi terpisah dan repo manual opsional (§3); onboarding
baru 4 langkah (§5); `./gradlew check` hijau (atau CI hijau bila check
lokal terblokir infrastruktur, dilaporkan jujur); perubahan UI dijalankan
di device/emulator dan dilaporkan apa yang dilihat dan apa yang belum
bisa dicek.
