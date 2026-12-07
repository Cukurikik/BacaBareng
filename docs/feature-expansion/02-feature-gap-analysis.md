# 02 — Feature Gap Analysis F01–F30 — BacaBareng 30-Feature Expansion

- **Repo:** `Cukurikik/BacaBareng`, baseline lokal `main` `0c8c9c8126` (isi sama dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98`).
- **Tanggal:** 2026-12-06 ~21:40 WIB. **Stage 0 — riset saja, bukan implementasi.**
- **Auditor:** Agent 01. File ini milik eksklusif Agent 01. Pendamping: `01-repository-inventory.md` (semua path/symbol yang dirujuk di sini didefinisikan di sana).
- **Metode:** tiap fitur diperiksa di kode sebelum diklasifikasi (`grep -rI --exclude-dir=.git`; tanpa `rg`). **Tidak ada fitur yang dilaporkan missing sebelum file relevan diperiksa.** Tidak ada `./gradlew` dijalankan (build lokal diblokir — `docs/DECISIONS.md` #20); tidak ada klaim test lolos dari eksekusi lokal.
- **Template per fitur:** mengikuti `TASK_2.md` §8 (status, bukti, masalah user, scope/non-goals, invariansi domain, state UI, persistensi, provider/API, keamanan/privasi, a11y/l10n, performa, migrasi, test, acceptance criteria, risiko + rollback, changelog/dokumentasi). Prioritas memakai Wave TASK_2 §9, disesuaikan dengan temuan gap.
- **Status yang dipakai:** `implemented` / `partial` / `missing` / `incompatible` / `unknown` (TASK_2 §5 Agent 01). Tidak ada fitur yang diklasifikasi `incompatible` pada Stage 0 — arsitektur saat ini tidak menghalangi fitur apa pun secara prinsip; hambatannya adalah ketiadaan model/domain, bukan ketidakcocokan. `unknown` dipakai hanya bila bukti tidak bisa dipastikan dari kode saja (ditandai eksplisit).

## Ringkasan klasifikasi

| Status | Jumlah | Fitur |
|---|---|---|
| implemented | 1 | F09 |
| partial | 19 | F02, F03, F04, F05, F06, F07, F08, F10, F11, F12, F14, F15, F19, F20, F22, F25, F26, F28, F29 |
| missing | 10 | F01, F13, F16, F17, F18, F21, F23, F24, F27, F30 |
| incompatible | 0 | — |
| unknown | 0 | — (dua butir `unknown` parsial dicatat di F08/F10, bukan status fitur) |
| **Total** | **30** | |

Pesan utama: **fondasi manga kuat (F02–F10 sebagian besar partial, bukan missing), fondasi anime/drama hanya setengah ada (F11/F19 partial lewat sumber yang menyamar sebagai manga; F13/F16/F17/F18/F21/F23/F24/F27/F30 missing), dan tidak ada satu pun fitur rekomendasi/discovery (F01/F17/F27) dalam bentuk apa pun.** Urutan kerja yang disarankan Stage 0: Wave A dulu (nilai cepat di atas fondasi yang ada), lalu fondasi data anime/drama (Stage 2/3) SEBELUM fitur tracking anime/drama — karena tanpa model `Episode`/`Season`, F14/F20 hanya bisa menempel pada `SChapter` yang salah secara semantik.

| Fitur | Status | Kompleksitas | Wave | Ketergantungan utama |
|---|---|---|---|---|
| F01 Smart Discovery | missing | L | E | F10, provider metadata |
| F02 Reading Statistics | partial | S | A | — (data `history` sudah ada) |
| F03 Smart Collections | partial | M | A | Agent 08 (query dinamis) |
| F04 Advanced Download Manager | partial | M | F | — |
| F05 Reading Profiles | partial | M | F | — |
| F06 Smart Page Preloading | partial | S | F | — |
| F07 Reading Progress Sync | partial | XL | D | Backend/sync (keputusan owner) |
| F08 Advanced Library Filters | partial | S | A | — |
| F09 Duplicate Detection | implemented | XS | A | — |
| F10 Metadata Enrichment | partial | M | D | Agent 09 (provider) |
| F11 Anime Catalog | partial | L | B | Stage 2/3 (model anime) |
| F12 Anime Tracker Hub | partial | L | B | F14 (model episode) |
| F13 Seasonal Anime Calendar | missing | M | B | F11 (provider musim) |
| F14 Episode Tracking | partial | M | B | Stage 2/3 |
| F15 Anime Watchlist | partial | S | B | F11/F14 |
| F16 Airing Notifications | missing | M | D | F13/F21 (jadwal tayang) |
| F17 Anime Recommendation Engine | missing | L | E | F11, F01 |
| F18 Anime–Manga Relationship Graph | missing | L | D | Agent 09 (ID lintas provider) |
| F19 Drama Catalog | partial | L | C | Stage 2/3 (model drama), Agent 09 |
| F20 Drama Episode Tracker | partial | M | C | Stage 2/3 |
| F21 Drama Release Calendar | missing | M | C | F19/F23 |
| F22 Drama Watchlist | partial | S | C | F19/F20 |
| F23 Drama Provider Integration | missing | L | D | Agent 09 (TMDB/TVmaze/ToS) |
| F24 Multi-Season Management | missing | M | C | Stage 2/3 |
| F25 Unified Entertainment Library | partial | M | A | Stage 2/3 (MediaId bersama) |
| F26 Universal Search | partial | M | A | — (lokal dulu) |
| F27 Cross-Media Recommendations | missing | XL | E | F18, F01/F17 |
| F28 Unified Activity Timeline | partial | M | F | F14/F20 (event tontonan) |
| F29 Custom Dashboard Widgets | partial | M | E | Agent 10 (desain) |
| F30 Multi-Provider Availability | missing | L | D | Agent 09 (legal/region) |

---

## F01 — Smart Discovery — missing — L — Wave E

- **Current status:** missing.
- **Evidence:** 0 hit `recommend|discover|similar|related` (di luar pemakaian kata "similar" di util umum) di `app/src/main`, `domain/src`, `data/src` — grep `grep -rIn "recommend\|discover\|Similar\|related" --include='*.kt'` hanya mengembalikan `CollectionUtils.kt` ("Similar to …" = komentar util) dan `FilterChaptersForDownload.kt`. Browse hanya per-sumber: `getPopularManga` / `getLatestUpdates` / `getSearchManga` di `source-api/.../CatalogueSource.kt`; tidak ada agregasi lintas sumber, tidak ada skor, tidak ada pemakaian `history`/`genre` untuk rekomendasi. `docs/DECISIONS.md` #18 mencatat Stitch "Rekomendasi / Komik Serupa / Pilihan Editor / Peringkat Teratas" **sengaja TIDAK diadopsi** karena tidak ada data.
- **User problem solved:** pengguna dengan pustaka besar tidak tahu apa yang dibaca berikutnya; penemuan sekarang = menelusuri tiap sumber satu per satu.
- **Scope / non-goals:** rekomendasi berbasis riwayat + genre + status selesai + preferensi eksplisit, dengan penjelasan ("karena kamu membaca X") + kontrol user (matikan/opt-out) + fallback bila provider tidak ada (tampilkan populer per sumber). Non-goal: sistem rekomendasi ML server-side; "Pilihan Editor" (butuh data editorial yang tidak ada); rating bintang/jumlah pembaca (tidak ada datanya — DECISIONS #18).
- **Domain invariants:** rekomendasi tidak boleh mengubah `manga`/`favorite`; skor rekomendasi bukan data user — boleh dihitung ulang/hilang; jangan pernah menyarankan konten dewasa bila toggle `enabledContentWarnings` mati (`AndroidSourceManager.kt`).
- **UI states:** loading / empty (riwayat kosong → fallback populer) / error provider / offline (cache terakhir) / populated; layar/section Discover baru (rute baru di `AppRoutes.kt`).
- **Persistence changes:** baru — tabel/cache skor rekomendasi (opsional; boleh tanpa DB dulu: hitung dari `history` + `manga` yang ada). Bila ada provider: cache + TTL.
- **Provider/API dependency:** butuh F10 dulu (metadata genre/tag yang konsisten); kandidat: AniList/MAL (relasi/rekomendasi) — riset Agent 09. Tanpa provider: aturan lokal dari `genre` + `history.read_duration`.
- **Security/privacy:** lokal-first; jangan kirim riwayat baca ke provider tanpa persetujuan eksplisit; jangan log judul.
- **Accessibility/localization:** string base-ID + EN; kartu rekomendasi dengan content-description.
- **Performance constraints:** hitung di background (`Dispatchers.IO`); batasi ke pustaka (bukan seluruh katalog); cache hasil.
- **Migration/backward compatibility:** aditif; tanpa migrasi bila tanpa tabel baru.
- **Unit/integration/UI tests:** aturan skor dari `history` fiktif; fallback tanpa provider; opt-out mematikan section.
- **Acceptance criteria:** (1) section Discover menampilkan ≥1 alasan per rekomendasi; (2) riwayat kosong → fallback populer per sumber, bukan layar kosong; (3) toggle matikan menghilangkan section; (4) tidak ada request jaringan baru saat mode lokal.
- **Risk and rollback strategy:** risiko: rekomendasi buruk/menyesatkan (genre `List<String>` tidak ternormalisasi — ejaan genre antar sumber berbeda). Rollback: feature-flag matikan section; hapus cache.
- **Changelog/documentation:** entri CHANGELOG + bantuan Discover.

## F02 — Reading Statistics — partial — S — Wave A

- **Current status:** partial.
- **Evidence:** layar statistik LENGKAP tapi agregat-saja: `app/src/main/java/com/bacabareng/app/ui/stats/StatsViewModel.kt` + `StatsScreen.kt`, `presentation/more/stats/StatsScreenContent.kt`, `StatsScreenState.kt` (sealed `Loading/Success`), `presentation/more/stats/data/StatsData.kt` — 4 grup: `Overview(libraryMangaCount, completedMangaCount, totalReadDuration)`, `Titles(globalUpdateItemCount, startedMangaCount, localMangaCount)`, `Chapters(totalChapterCount, readChapterCount, downloadCount)`, `Trackers(trackedTitleCount, meanScore, trackerCount)`. Sumber data sudah ada: `domain/history/interactor/GetTotalReadDuration` → `history.sq#getReadDuration` (`sum(read_duration)`), `history.read_at` + `read_duration` per chapter. Rute: `StatsRoute` (`AppRoutes.kt`), entri di `AppNavGraph.kt:145`.
- **Yang HILANG (gap):** tidak ada deret waktu (harian/mingguan/bulanan), tidak ada streak, tidak ada grafik, tidak ada milestone penyelesaian, tidak ada statistik halaman (`Chapter.lastPageRead` ada tapi tidak diagregasi; total halaman per chapter tidak ada di data). `StatsScreenState` hanya punya `Success` tanpa varian error/empty.
- **User problem solved:** "seberapa banyak saya membaca minggu ini?" — saat ini hanya total sepanjang masa.
- **Scope / non-goals:** deret harian/mingguan/bulanan (chapter + menit baca dari `history`), streak (hari berurutan dengan `read_at`), milestone (judul selesai). Non-goal: statistik lintas perangkat (butuh F07); statistik anime/drama (butuh F14/F20); analitik pihak ketiga (dilarang tanpa persetujuan — skill `analytics` hanya prinsip privacy-first).
- **Domain invariants:** statistik dihitung dari `history` (fakta), bukan disimpan sebagai sumber kebenaran kedua; `read_duration` diakumulasi di `history.sq#upsert`; jangan tampilkan angka menyesatkan bila `read_duration` = 0 (baca offline lama tanpa durasi tercatat).
- **UI states:** loading / populated; tambah empty (belum ada riwayat) + error; grafik butuh komponen baru (Agent 10).
- **Persistence changes:** TIDAK ADA (query baru di `history.sq` saja: agregasi per hari dari `read_at`). Bila streak di-cache: kolom turunan opsional.
- **Provider/API dependency:** tidak ada.
- **Security/privacy:** lokal saja; jangan kirim statistik ke mana pun; durasi baca adalah data sensitif — tampilkan hanya di perangkat.
- **Accessibility/localization:** grafik butuh alternatif teks (daftar angka); string ID+EN.
- **Performance constraints:** agregasi `history` bisa besar — indeks `history_read_at_index` sudah ada (`history.sq`); hitung di `Dispatchers.IO` (sudah begitu di `StatsViewModel`).
- **Migration/backward compatibility:** tanpa migrasi (query-only).
- **Unit/integration/UI tests:** agregasi per hari dari `history` fiktif (streak putus/nyambung, zona waktu); `StatsViewModel` dengan `history` kosong.
- **Acceptance criteria:** (1) deret 7/30 hari menampilkan chapter + menit; (2) streak benar di batas hari (zona waktu perangkat); (3) pustaka kosong → empty state, bukan angka 0 yang menyesatkan; (4) tanpa perubahan skema.
- **Risk and rollback strategy:** risiko rendah; salah hitung streak di batas hari. Rollback: kembalikan ke 4 grup agregat lama.
- **Changelog/documentation:** entri CHANGELOG (statistik harian/streak).

## F03 — Smart Collections — partial — M — Wave A

- **Current status:** partial.
- **Evidence:** koleksi MANUAL lengkap: `domain/category/model/Category.kt` (`id, name, order, flags`), tabel `category` + `manga_category` (`category.sq`, `manga_category.sq`), `CategoryRepository` + 9 interactor kategori, layar `CategoryRoute`/`CategoryScreen`, filter pustaka per kategori di `LibraryViewModel` (`includedCategories/excludedCategories`). **Tidak ada** koleksi dinamis/aturan: 0 hit `rule|Rule|smart.*collection|dynamic` di domain kategori/pustaka; `Category.flags` tidak dipakai untuk aturan.
- **User problem solved:** "tampilkan semua yang belum dibaca dari sumber X yang update minggu ini" — saat ini harus dibuat/dirawat manual per kategori.
- **Scope / non-goals:** koleksi dinamis dari aturan (tag/genre, status, unread, sumber, update recency) di samping koleksi manual; aturan disimpan sebagai data, dievaluasi saat pustaka dibaca. Non-goal: aturan lintas anime/drama (butuh Stage 2/3); query bahasa alami.
- **Domain invariants:** koleksi dinamis tidak pernah menulis `manga_category`; manual vs dinamis dibedakan di model; aturan yang merujuk sumber yang dihapus → koleksi kosong, bukan crash.
- **UI states:** loading / empty (aturan tanpa hasil) / populated; editor aturan (Agent 10); bedakan visual manual vs dinamis.
- **Persistence changes:** tabel baru `smart_collection` (id, nama, aturan JSON/terstruktur, order) ATAU perluas `category` dengan kolom `rule` — keputusan Agent 08 (disarankan tabel baru agar `category` lama stabil). Migrasi `.sqm` baru.
- **Provider/API dependency:** tidak ada.
- **Security/privacy:** aturan hanya lokal.
- **Accessibility/localization:** editor aturan aksesibel; string ID+EN.
- **Performance constraints:** evaluasi aturan = query SQL, bukan filter di memori atas seluruh pustaka (pustaka besar); indeks `manga` yang ada (`user_favorite_at`) + indeks baru bila perlu.
- **Migration/backward compatibility:** aditif; kategori manual lama tidak berubah; backup: tambah koleksi dinamis ke `Backup.kt` (lihat §8 dokumen 01) atau backup kehilangan aturan.
- **Unit/integration/UI tests:** tiap operator aturan (tag/status/unread/sumber/recency); migrasi; koleksi dengan sumber terhapus.
- **Acceptance criteria:** (1) buat koleksi "Belum dibaca + update 7 hari" → isi benar dan berubah saat pustaka berubah; (2) koleksi manual tidak terpengaruh; (3) aturan tersimpan di backup/restore.
- **Risk and rollback strategy:** risiko: query dinamis lambat di pustaka besar; aturan JSON rapuh. Rollback: hapus jenis dinamis, kategori manual tetap.
- **Changelog/documentation:** entri CHANGELOG + bantuan koleksi.

## F04 — Advanced Download Manager — partial — M — Wave F

- **Current status:** partial.
- **Evidence:** manajer unduhan substansial sudah ada: `app/data/download/DownloadManager.kt` (queue, `pauseDownloads()`, `clearQueue()`, `reorderQueue()`, `startDownloadNow()`, `downloadChapters()`, `cancelQueuedDownloads()`, `deleteChapters/deleteManga`, `getDownloadCount()`), `Downloader.kt`, `DownloadWorker.kt` (WorkManager), `DownloadCache.kt`, `DownloadProvider.kt` (penamaan direktori — ada test), `DownloadStore.kt`, `DownloadNotifier.kt`, `DownloadPendingDeleter.kt`, `model/Download.kt`, UI `app/ui/download/DownloadQueueScreen.kt` + `DownloadQueueViewModel.kt`, `presentation/download/DownloadQueueList.kt`. Preferensi (`domain/download/service/DownloadPreferences.kt`): `downloadOnlyOverWifi` (default true), `saveChaptersAsCBZ` (default true), `autoDownloadWhileReading`, `removeAfterReadSlots`, `removeAfterMarkedAsRead`, `downloadNewChapters` + kategori, `downloadNewUnreadChaptersOnly`, **`parallelSourceLimit` (5), `parallelPageLimit` (5)**. Interactor: `domain/download/interactor/DeleteDownload.kt`, `domain/chapter/interactor/FilterChaptersForDownload.kt`.
- **Yang HILANG (gap — dicari, tidak ditemukan):** estimasi penyimpanan sebelum unduh (0 hit `estimate|storage.*estimate` di download), kontrol per-sumber (limit paralel hanya global), retry eksplisit dengan backoff + jumlah percobaan (tidak ada simbol `retry` di `DownloadManager.kt`/`Downloader.kt` — verifikasi ulang Agent 02 sebelum mengklaim), jeda otomatis saat baterai rendah / hanya-WiFi sudah ada tapi tanpa status terlihat di antrean. **Catatan jujur:** `Downloader.kt` belum dibaca baris-per-baru dalam audit ini — Agent 02 wajib memastikan retry/backoff sebelum menutup gap ini.
- **User problem solved:** unduh banyak chapter dengan aman (jeda/lanjut, antrean terlihat, tidak menghabiskan kuota/baterai).
- **Scope / non-goals:** tambah: estimasi ukuran + ruang kosong, retry berbatas + tampilkan alasan gagal, kontrol per-sumber, pause per-item (bukan hanya global). Non-goal: unduh video anime (di luar scope — tidak ada pemutar); bypass proteksi sumber.
- **Domain invariants:** unduhan tidak pernah menimpa file yang sedang dibaca; `Download` state machine tetap (queued/downloading/paused/error/done); hormati `downloadOnlyOverWifi` + `RateLimitInterceptor` (jangan agresif ke sumber).
- **UI states:** loading / empty queue / error per-item (alasan) / populated + progres; izin penyimpanan ditolak.
- **Persistence changes:** kemungkinan kolom baru di `DownloadStore`/status retry (keputusan Agent 08); tanpa perubahan tabel manga/chapter.
- **Provider/API dependency:** tidak ada (kebijakan per-sumber = preferensi lokal + rate limit yang ada).
- **Security/privacy:** jangan unduh ke lokasi yang diekspos tanpa izin; hormati Scoped Storage.
- **Accessibility/localization:** progres unduhan aksesibel (persen + teks); string ID+EN.
- **Performance constraints:** batas paralel sudah ada (5/5) — pertahankan; estimasi ukuran butuh HEAD/ukuran halaman tanpa mengunduh isi.
- **Migration/backward compatibility:** unduhan yang sedang berjalan saat update app harus lanjut/gagal aman, bukan hilang diam-diam.
- **Unit/integration/UI tests:** antrean reorder/pause/cancel; retry berbatas; estimasi vs ukuran nyata; WiFi-only.
- **Acceptance criteria:** (1) estimasi tampil sebelum unduh massal; (2) gagal jaringan → retry berbatas + alasan terlihat; (3) pause/lanjut per-item; (4) limit paralel dihormati.
- **Risk and rollback strategy:** risiko: estimasi salah (ukuran halaman tidak diketahui sebelum unduh). Rollback: matikan estimasi, antrean lama tetap.
- **Changelog/documentation:** entri CHANGELOG (bila ada perubahan terlihat).

## F05 — Reading Profiles — partial — M — Wave F

- **Current status:** partial.
- **Evidence:** preferensi baca GLOBAL lengkap + override PER-MANGA, tapi tanpa profil bernama: `app/ui/reader/setting/ReaderPreferences.kt` (94 baris `val` — mode baca, skala, zona ketuk, auto-scroll, webtoon, e-ink, dsb.), layar `presentation/more/settings/screen/SettingsReaderScreen.kt` (grup Display/E-Ink/Reading/AutoScroll/Paged/Webtoon), override per-manga via `viewerFlags` di `Manga.kt` + `app/domain/manga/interactor/SetMangaViewerFlags.kt` (`awaitSetReadingMode`), `ReadingMode` mask. **Tidak ada** profil bernama / profil per tipe konten: 0 hit `profile|Profile` untuk reader (di luar `PackageInfo`/profil baseline).
- **User problem solved:** "mode malam + arah kanan-kiri untuk manga, mode webtoon + kecerahan rendah untuk manhwa" — saat ini harus diubah manual per judul/global.
- **Scope / non-goals:** profil bernama (arah, skala, fit, navigasi, override tema) yang bisa dipilih user atau diterapkan per tipe konten/sumber; jangan pernah menimpa `viewerFlags` per-manga yang sudah ada secara diam-diam. Non-goal: profil otomatis berbasis ML; sinkronisasi profil (butuh F07).
- **Domain invariants:** profil = preferensi, bukan data; `viewerFlags` per-manga tetap menang atas profil; hapus profil → judul kembali ke global, bukan ke default pabrik yang mengejutkan.
- **UI states:** daftar profil / editor / empty / populated; pilih profil di detail manga + di reader.
- **Persistence changes:** tabel/preferensi baru untuk profil (nama + blob preferensi) — keputusan Agent 08; `Manga.viewerFlags` TIDAK berubah.
- **Provider/API dependency:** tidak ada.
- **Security/privacy:** lokal saja.
- **Accessibility/localization:** editor profil aksesibel; string ID+EN.
- **Performance constraints:** penerapan profil = tulis preferensi, tanpa beban baca.
- **Migration/backward compatibility:** profil default = salinan preferensi global saat ini; tanpa migrasi data baca.
- **Unit/integration/UI tests:** terapkan profil → `viewerFlags`/preferensi efektif benar; hapus profil → fallback global; profil tidak menimpa override per-manga.
- **Acceptance criteria:** (1) buat profil "Malam", terapkan ke satu judul → mode berubah, judul lain tidak; (2) hapus profil → judul kembali ke global; (3) profil ikut backup/restore (atau didokumentasikan tidak ikut).
- **Risk and rollback strategy:** risiko: kebingungan prioritas (global vs profil vs per-manga). Rollback: sembunyikan UI profil; preferensi global tetap.
- **Changelog/documentation:** entri CHANGELOG + bantuan profil.

## F06 — Smart Page Preloading — partial — S — Wave F

- **Current status:** partial.
- **Evidence:** preload chapter berikutnya SUDAH ADA: `app/ui/reader/ReaderViewModel.kt:464-523` (`nextChapterPreloadJob`, `preloadNextChapterAfter(chapters)`, `preload(chapter)` — "Preloads the next chapter … so it doesn't take bandwidth from the current one"), `ReaderActivity.kt:930-934` (`requestPreloadChapter`), `presentation/reader/viewer/pager/PagerPageTracker.kt:46,69` (preload chapter di sekitar halaman, `checkAllowPreload`), `loader/HttpPageLoader.kt:60` (komentar: preloaded chapter hanya memuat yang diminta viewer), `loader/PageLoader.kt:26` ("Loads the page. May also preload other pages"), `loader/ChapterLoader.kt` (pemilihan `DownloadPageLoader`/`HttpPageLoader`/arsip/EPUB). **Yang HILANG:** kebijakan "smart" — tidak ada pertimbangan konektivitas (WiFi vs metered), batas memori/jaringan yang terekspos, atau kontrol user; preload hanya "chapter berikutnya", bukan prefetch halaman ke depan berbasis arah baca.
- **User problem solved:** halaman berikutnya langsung tampil tanpa menunggu, tanpa memboroskan kuota.
- **Scope / non-goals:** prefetch halaman ke depan berbasis arah baca + konektivitas (WiFi-only opsional, hormati `downloadOnlyOverWifi`), batas (jumlah halaman/Jumlah byte), pembatalan saat user keluar chapter. Non-goal: preload seluruh chapter di latar belakang tanpa batas; preload video.
- **Domain invariants:** preload tidak boleh menunda halaman yang sedang dibaca; batalkan job saat chapter berganti (`nextChapterPreloadJob?.cancel()` sudah begitu); jangan preload bila sumber membatasi laju (hormati `RateLimitInterceptor`).
- **UI states:** tidak ada UI baru yang wajib (opsional: toggle di pengaturan reader); error preload = diam (fallback ke load normal).
- **Persistence changes:** tidak ada (preferensi saja: batas preload, WiFi-only).
- **Provider/API dependency:** tidak ada.
- **Security/privacy:** tidak ada (lokal).
- **Accessibility/localization:** string pengaturan baru ID+EN bila ada toggle.
- **Performance constraints:** batasi jumlah halaman + memori (Coil cache); batalkan saat `onCleared`/ganti chapter; jangan preload di metered tanpa izin.
- **Migration/backward compatibility:** tanpa migrasi.
- **Unit/integration/UI tests:** preload dibatalkan saat ganti chapter; tidak preload di metered bila toggle mati; halaman berikutnya dari cache.
- **Acceptance criteria:** (1) baca maju 3 halaman → halaman ke-4 sudah di cache; (2) keluar chapter → job preload batal; (3) mode metered + toggle WiFi-only → hanya halaman berdekatan (≤4 ke depan + 1 ke belakang), tanpa preload jauh. — *Diluruskan Batch 2 (review Agent 12, temuan minor 1): kriteria lama "tidak ada preload jaringan" bertentangan dengan perilaku lama yang didokumentasikan string `pref_load_ahead_only_over_wifi_summary` ("hanya memuat halaman yang berdekatan") dan window `(index-1)..(index+4)` di `HttpPageLoader` parent; mengubah ke nol-preload harfiah akan menjadi regresi.*
- **Risk and rollback strategy:** risiko: boros kuota/memori bila batas salah. Rollback: kembalikan ke preload chapter-berikutnya saja.
- **Changelog/documentation:** entri CHANGELOG bila ada toggle baru.

## F07 — Reading Progress Sync — partial — XL — Wave D

- **Current status:** partial.
- **Evidence:** sinkronisasi progres ke TRACKER sudah ada, sinkronisasi ANTAR-PERANGKAT tidak ada. Bukti tracker-sync: `domain/track/interactor/SyncChapterProgressWithTrack.kt`, `AddTracks.kt`/`RefreshTracks.kt` (memakai `syncChapterProgressWithTrack`), `domain/track/service/DelayedTrackingUpdateWorker.kt`, `Track.lastChapterRead` di `Track.kt`, `manga_track.sq`. Bukti ketiadaan sync antar-perangkat: 0 hit `sync.*device|cross.device|cloud.*sync|Firebase.*sync` di `app/src/main`, `domain/src`, `data/src` (yang ketemu hanya `SyncChaptersWithSource` = sinkronisasi chapter dari sumber, bukan antar-perangkat); tidak ada backend sync; `telemetry/` noop; Firebase dihapus (`docs/DECISIONS.md` #12).
- **User problem solved:** lanjutkan baca di HP kedua dari halaman/chapter terakhir, tanpa menandai manual.
- **Scope / non-goals:** definisikan dulu backend + kebijakan konflik (timestamp, last-write-wins vs gabung, state terlihat user, perilaku offline). Non-goal: sync tanpa backend (tidak mungkin); sync riwayat penuh di v1 (mulai dari posisi baca + status favorit/track); memaksa akun.
- **Domain invariants:** `Chapter.read/bookmark/lastPageRead` + `Manga.favoriteAt` adalah kebenaran lokal bila offline; konflik tidak boleh menghapus progres yang lebih maju secara diam-diam; idempotent (update yang sama 2x = 1x); `Track` ke tracker pihak ketiga tetap terpisah dari sync antar-perangkat.
- **UI states:** loading / synced / pending (offline) / conflict (pilih) / error + tombol sync manual; layar status sync.
- **Persistence changes:** kolom `updated_at`/vector konflik di `chapter`/`manga` (keputusan Agent 08 — butuh `.sqm`); tabel antrean outbox bila offline-first.
- **Provider/API dependency:** BUTUH KEPUTUSAN OWNER: backend apa (Firebase Firestore? server sendiri? — skill `firebase-mcp` ada sebagai kandidat, konektor belum terverifikasi). Tanpa keputusan ini fitur tidak bisa diimplementasi.
- **Security/privacy:** akun + token aman (jangan log token); data baca = sensitif — enkripsi saat transit, opt-in eksplisit, hapus data server saat logout; jangan kirim judul ke pihak ketiga tanpa izin.
- **Accessibility/localization:** state sync berteks, bukan hanya ikon; string ID+EN.
- **Performance constraints:** sync incremental (delta sejak `updated_at`), bukan full dump; backoff berbatas; jangan sync saat metered tanpa izin.
- **Migration/backward compatibility:** migrasi aditif; perangkat lama tanpa kolom sync tetap jalan (sync mati).
- **Unit/integration/UI tests:** konflik (lokal lebih baru vs remote lebih baru); offline → antrean → sync saat online; idempotensi; logout menghapus antrean.
- **Acceptance criteria:** (1) baca di perangkat A → perangkat B menampilkan posisi sama setelah sync; (2) konflik menampilkan pilihan, tidak menimpa diam-diam; (3) offline penuh tetap bisa baca + antrean terlihat; (4) tanpa backend yang disetujui owner, fitur tetap "missing" — jangan bangun backend diam-diam.
- **Risk and rollback strategy:** risiko TERTINGGI di Wave D: kehilangan data progres, konflik salah, biaya backend. Rollback: matikan sync server-side; data lokal tidak berubah (sumber kebenaran tetap lokal).
- **Changelog/documentation:** entri CHANGELOG + halaman privasi/sync (DECISIONS B.5 — PRIVACY.md belum ada).

## F08 — Advanced Library Filters — partial — S — Wave A

- **Current status:** partial.
- **Evidence:** filter + sort pustaka sudah KUAT: `app/ui/library/LibraryViewModel.kt:125-249` — `filterDownloaded/filterUnread/filterStarted/filterBookmarked/filterCompleted/filterIntervalCustom` (TriState `ENABLED_IS/ENABLED_NOT/DISABLED`), `globalFilterDownloaded`, filter per kategori (include/exclude), `LibrarySort` 10 tipe (`LibrarySortMode.kt`: Alphabetical, LastRead, LastUpdate, UnreadCount, TotalChapters, LatestChapter, ChapterFetchDate, DateAdded, TrackerMean, Random) + arah, `LibraryDisplayMode` 4 mode, **bahasa query pustaka** `domain/library/model/search/LibrarySearchAst/Lexer/Parser.kt` (`queryNode.matches(it)` di `LibraryViewModel:163`), filter chapter per-manga via `chapterFlags` (unread/downloaded/bookmarked di `Manga.kt`). Test: `domain/.../LibraryFlagsTest.kt` (5 `@Test`), `app/.../UpdatesFilterStateTest.kt`.
- **Yang HILANG (gap):** filter berdasarkan **status manga** (ongoing/completed — ada `Manga.status` tapi tidak ada filter pustaka yang memakainya — *unknown parsial: perlu cek `LibraryViewModel` baris 150-260 oleh Agent 02 sebelum final*), **genre/tag** (`Manga.genre: List<String>?` tidak dipakai sebagai filter — 0 hit `genre` di `LibraryViewModel.kt`), **sumber** (filter sumber hanya ada di layar Browse, bukan pustaka), **preset filter tersimpan**. Filter "downloaded" memakai `downloadCount > 0 || isLocal`.
- **User problem solved:** menemukan judul di pustaka ribuan entri berdasarkan kombinasi kriteria.
- **Scope / non-goals:** tambah filter status/genre/sumber + gabungan (AND/OR) + simpan preset. Non-goal: query bahasa alami; filter lintas anime/drama (butuh Stage 2/3).
- **Domain invariants:** filter tidak mengubah data; `LibrarySearchAst` tetap didukung; filter + sort + kategori saling kombinasi tanpa saling menonaktifkan diam-diam.
- **UI states:** filter bar + dialog (sudah ada pola `LibrarySettingsDialog`); empty (filter tanpa hasil — bedakan dari pustaka kosong); populated.
- **Persistence changes:** preset filter tersimpan (preferensi/tabel kecil — keputusan Agent 08); filter aktif boleh di `LibraryPreferences` yang ada.
- **Provider/API dependency:** tidak ada.
- **Security/privacy:** tidak ada.
- **Accessibility/localization:** kontrol filter aksesibel; string ID+EN.
- **Performance constraints:** filter di SQL/Flow, bukan di memori atas seluruh pustaka; pertahankan `key` primitif di lazy list (skill Compose performance).
- **Migration/backward compatibility:** aditif; filter lama (TriState) tetap berfungsi.
- **Unit/integration/UI tests:** kombinasi filter (status+genre+sumber); preset simpan/muat; pustaka besar (paging tetap jalan).
- **Acceptance criteria:** (1) filter status=Completed + genre=X menghasilkan himpunan benar; (2) preset tersimpan antar restart; (3) filter kosong → empty state yang menjelaskan filter aktif.
- **Risk and rollback strategy:** risiko rendah; genre tidak ternormalisasi antar sumber (ejaan berbeda) → hasil filter bisa tidak lengkap — dokumentasikan, jangan klaim lengkap. Rollback: sembunyikan filter baru.
- **Changelog/documentation:** entri CHANGELOG (filter baru).

## F09 — Duplicate Detection — implemented — XS — Wave A

- **Current status:** implemented.
- **Evidence:** deteksi + alur penanganan lengkap: query `data/.../manga.sq#getDuplicateLibraryManga` — duplikat bila (a) `lower(remote_title) LIKE '%' || lower(:remoteTitle) || '%'` (substring judul, judul kosong dikecualikan) ATAU (b) berbagi `manga_track` dengan `tracker_id` + `remote_id` yang sama (`track_dupes` CTE, `remote_id != 0`); dialog `presentation/manga/DuplicateMangaDialog.kt` (`possible_duplicates_title/summary`, daftar `MangaWithChapterCount`, aksi per duplikat); alur migrasi `bacabareng/feature/migration/` (`MigrateMangaScreen`, `MigrationConfigScreen`, `MigrationListScreen`, `MigrateMangaDialog`, `MigrateMangaUseCase`) untuk memindahkan progres antar sumber; dedup chapter di `domain/chapter/interactor/SyncChaptersWithSource.kt:171-242` (`changedOrDuplicateReadUrls`, `markDuplicateAsRead`).
- **Batasan yang dicatat (bukan gap yang mengubah status):** pencocokan judul = substring LIKE (bukan normalisasi judul — "One Piece" vs "One-Piece" bisa lolos/kena palsu); tidak ada penggabungan otomatis (by design — TASK_2 melarang hapus otomatis); tidak ada tautan/link antar duplikat yang dipertahankan (hanya migrasi sekali jalan).
- **User problem solved:** judul yang sama dari 2 sumber tidak menumpuk di pustaka tanpa disadari.
- **Scope / non-goals:** sudah tercakup. Peningkatan opsional (bukan wajib): normalisasi judul (hapus tanda baca/spasi) + skor kemiripan — itu F09-tahap-2, bukan F09. Non-goal: hapus otomatis.
- **Domain invariants:** deteksi tidak pernah menghapus/menggabung otomatis; migrasi memindahkan progres baca, bukan menghapus sumber data.
- **UI states:** dialog duplikat (populated/empty); sudah ada.
- **Persistence changes:** tidak ada.
- **Provider/API dependency:** tidak ada (tracker `remote_id` dipakai bila ada).
- **Security/privacy:** tidak ada.
- **Accessibility/localization:** dialog sudah ada; string sudah diterjemahkan.
- **Performance constraints:** query `LIKE '%…%'` tanpa indeks judul — pustaka besar bisa lambat; pantau (Agent 13).
- **Migration/backward compatibility:** tidak ada.
- **Unit/integration/UI tests:** ADA pola — tapi tidak ada test khusus `getDuplicateLibraryManga` di `src/test` (gap test untuk Agent 12: tambah test query dengan judul mirip + tracker sama).
- **Acceptance criteria:** (1) tambah judul sama dari sumber lain → dialog duplikat muncul; (2) dua judul berbagi `remote_id` tracker → terdeteksi walau judul berbeda; (3) tidak ada penghapusan otomatis.
- **Risk and rollback strategy:** risiko: false positive substring. Rollback: tidak berlaku (fitur sudah ada); perbaikan = normalisasi judul.
- **Changelog/documentation:** tidak ada (fitur sudah ada; catat di laporan akhir sebagai implemented).

## F10 — Metadata Enrichment — partial — M — Wave D

- **Current status:** partial.
- **Evidence:** pengayaan dari SUMBER sudah ada, dari PROVIDER METADATA belum. Bukti sumber: `UpdateMangaFromRemote` (domain source interactor — refresh `remote_title/author/artist/description/genre/status/cover` dari sumber, `manga.sq#updateRemote`/`insertNetworkManga` dengan perlindungan entri pustaka: `WHERE user_favorite_at IS NULL` untuk timpa detail); metadata file lokal: `core-metadata/` (`ComicInfo.kt` XML + `MangaDetails.kt`) dipakai `LocalSource`/`metadata/EpubReaderExtensions.kt`; tracker memberi detail terbatas: `AnilistApi.getMangaDetails(id)`, `MangaUpdatesApi` (seri/author/rating), `ComickApi` (pencarian). **Tidak ada:** pengayaan dari provider metadata khusus (AniList/MAL sebagai sumber metadata — hanya dipakai sebagai tracker), provenance per-field, aturan gabung (merge rules), perlindungan override user (metadata remote menimpa `remote_*` bila di luar pustaka; di dalam pustaka, `updateRemote` memakai `coalesce` — *unknown parsial: perilaku override judul/deskripsi pustaka oleh refresh perlu dibaca Agent 02 di `MangaRepositoryImpl`*).
- **User problem solved:** judul dengan metadata sumber yang tipis/salah (tanpa deskripsi/genre/cover) dilengkapi dari sumber tepercaya tanpa merusak koreksi user.
- **Scope / non-goals:** pengayaan opsional per-field dari provider tepercaya + provenance (sumber tiap field) + cache + user bisa menolak/mengunci field. Non-goal: pengayaan otomatis massal tanpa izin; scraping provider yang melarang (TASK_1/2).
- **Domain invariants:** metadata user (notes, `user_*`) tidak pernah ditimpa provider; `remote_*` hanya dari sumber/provider yang dicatat; field kosong provider ≠ hapus field yang ada.
- **UI states:** loading / empty (tanpa hasil) / error provider / populated + indikator sumber per field + tombol "kunci field".
- **Persistence changes:** kolom provenance (`remote_memo: JsonObject` di `manga` SUDAH ADA — bisa dipakai tanpa migrasi) atau tabel `metadata_source` baru (keputusan Agent 08).
- **Provider/API dependency:** Agent 09 dulu: AniList GraphQL (sudah terhubung sebagai tracker — pakai ulang transport!), MangaUpdates, Kitsu; lisensi/atribusi per provider.
- **Security/privacy:** jangan kirim judul pustaka ke provider tanpa opt-in; cache lokal saja.
- **Accessibility/localization:** indikator sumber berteks; string ID+EN.
- **Performance constraints:** cache + TTL; pengayaan per judul, bukan massal; batasi laju (`RateLimitInterceptor`).
- **Migration/backward compatibility:** aditif; `remote_memo` sudah ada — migrasi mungkin tidak perlu.
- **Unit/integration/UI tests:** gabung field (provider kosong vs ada); override user dipertahankan; provenance tercatat; cache TTL.
- **Acceptance criteria:** (1) judul tanpa deskripsi → deskripsi terisi dari provider + sumber tercatat; (2) deskripsi yang dikoreksi user tidak tertimpa; (3) matikan pengayaan → tidak ada request provider.
- **Risk and rollback strategy:** risiko: metadata provider salah → menimpa data benar; ToS provider. Rollback: matikan provider; kembalikan dari cache/backup.
- **Changelog/documentation:** entri CHANGELOG + atribusi provider di layar Tentang.

---

## F11 — Anime Catalog — partial — L — Wave B

- **Current status:** partial.
- **Evidence:** katalog anime BERJALAN lewat satu sumber bawaan yang menyamar sebagai manga: `app/.../source/bundled/AnoboySource.kt` (anoboy.be, `lang = "id"`) — `getPopularManga()` (daftar anime `?abch_view=anime`), `getLatestUpdates()`, `getSearchManga()` (grid `.absearch-grid`, "Anime tidak ditemukan" → halaman kosong), `getMangaUpdate()` (detail + `fetchAllEpisodes()` — 50 episode/halaman, `?episode_page=N`), `getPageList()` = `emptyList()` by design (tidak ada pemutar video). Test: `AnoboySourceTest.kt` (5 `@Test`). Komentar file + `BundledSources.kt:11-14` + `docs/SCRAPER-PLAN.md` §1.3 menegaskan desain ini. **Yang HILANG:** tidak ada model `AnimeSeries` (semua `SManga`), tidak ada musim/studio/genre terstruktur di UI (genre = `List<String>` mentah dari situs), tidak ada halaman detail anime (yang ada `MangaScreen` manga), tidak ada provider metadata anime (AniList GraphQL hanya dipakai sebagai tracker manga).
- **User problem solved:** cari + telusuri anime subtitle Indonesia di dalam app, tanpa keluar ke browser.
- **Scope / non-goals:** katalog + cari + detail (judul, sinonim, studio, genre, musim, status tayang) + daftar episode; metadata dari provider resmi (AniList/Jikan — Agent 09) di samping scraper Anoboy. Non-goal: pemutar video / streaming (dilarang TASK_2 §1.6 + DECISIONS #19); unduh video; subtitle.
- **Domain invariants:** anime ≠ manga — JANGAN paksa ke `Manga`/`Chapter`/`Page` (TASK_2 §4); `AnimeSeries` punya `Season` → `Episode`; episode tanpa video URL tetap valid (katalog saja); judul alternatif disimpan, bukan ditimpa.
- **UI states:** loading / empty (pencarian kosong) / error (sumber down/Cloudflare) / offline / populated; detail anime baru (rute baru).
- **Persistence changes:** tabel baru `anime_series`, `anime_season`, `anime_episode` (atau sejenis) + indeks + `.sqm` (Agent 08); migrasi Anoboy yang sudah difavoritkan sebagai manga → tautkan ke entri anime baru (jangan duplikasi, jangan hapus favorit lama).
- **Provider/API dependency:** AniList GraphQL (transport sudah ada di `AnilistApi.kt` — pakai ulang), Jikan/MAL; Anoboy scraper tetap sebagai sumber katalog ID; butuh review legal scraper (Agent 09/11).
- **Security/privacy:** jangan memutar/mengunduh video dari sumber tak berlisensi; atribusi provider; jangan simpan kredensial di kode.
- **Accessibility/localization:** detail anime aksesibel; string ID+EN.
- **Performance constraints:** paging per sumber (`SourcePagingSource` sudah ada untuk manga — adaptasi); gambar via Coil (sudah ada); cache metadata + TTL.
- **Migration/backward compatibility:** favorit Anoboy lama (sebagai `manga`) harus tetap tampil — migrasi tautan, bukan hapus.
- **Unit/integration/UI tests:** parsing Anoboy (sudah ada 5 test — pertahankan); model anime (musim/episode); migrasi tautan manga→anime; provider fixture (tanpa jaringan nyata).
- **Acceptance criteria:** (1) cari "One Piece" → hasil anime dengan detail studio/genre/musim; (2) buka detail anime → daftar episode tampil, ketuk episode tidak memutar video dan tidak crash; (3) favorit anime lama tetap ada setelah migrasi; (4) tanpa provider → katalog Anoboy tetap jalan.
- **Risk and rollback strategy:** risiko: Anoboy berubah DOM/Cloudflare (sudah pernah menggugurkan 4 sumber lain); provider membatasi laju. Rollback: matikan katalog anime baru; Anoboy sebagai sumber manga tetap jalan.
- **Changelog/documentation:** entri CHANGELOG + atribusi AniList/Anoboy.

## F12 — Anime Tracker Hub — partial — L — Wave B

- **Current status:** partial.
- **Evidence:** hub tracker SUDAH ADA (12 tracker — lihat dokumen 01 §7), termasuk 5 yang anime-native: AniList (`anilist/Anilist.kt` + `AnilistApi.kt` GraphQL), MyAnimeList (`myanimelist/`, ID 1), Kitsu (`kitsu/`), Shikimori (`shikimori/`), Bangumi (`bangumi/`) — plus MangaBaka, MangaUpdates, Komga, Kavita, Suwayomi, Hikka, Comick. `TrackerManager.kt` (daftar + `loggedInTrackers()`), `SettingsTrackingScreen.kt` (login/logout per tracker), `TrackLoginActivity.kt` (OAuth browser). **Yang HILANG:** semuanya manga-only — `Track.kt` hanya `lastChapterRead: Double` / `totalChapters: Long` / `status: Long` (status manga: `reading/completed/on_hold/dropped/plan_to_read/rereading` di `MyAnimeListUtils.kt`); tidak ada status tontonan (`watching/plan_to_watch`), tidak ada progres episode, tidak ada UI hub anime (yang ada dialog `TrackInfoDialogRoute` per manga).
- **User problem solved:** satu tempat untuk melihat + mengubah status tontonan di semua layanan anime yang dipakai.
- **Scope / non-goals:** pakai ulang `TrackerManager` + OAuth yang ada; tambah model progres episode + status tontonan + UI hub; sinkronisasi dua arah (baca status remote → lokal). Non-goal: tracker baru sebelum memakai yang ada; pemutar; sinkronisasi antar-perangkat (itu F07).
- **Domain invariants:** satu `Track` = satu (media, tracker); `remoteId` adalah identitas remote; update progres idempotent; jangan kirim progres episode sebagai `lastChapterRead` (satuan berbeda — ini jebakan utama).
- **UI states:** loading / belum login (per tracker) / error auth (token kedaluwarsa → refresh via `*Interceptor`) / populated; hub menampilkan status per layanan.
- **Persistence changes:** perluas `manga_track` ATAU tabel `anime_track` baru (keputusan Agent 08 — disarankan tabel baru agar `Track` manga tidak tercemar); `.sqm` baru.
- **Provider/API dependency:** AniList/MAL/Kitsu/Shikimori/Bangumi — transport + OAuth SUDAH ADA; butuh endpoint anime-nya (bukan manga) + scope OAuth yang benar (Agent 09 memverifikasi scope per layanan).
- **Security/privacy:** token OAuth tidak pernah di-log; simpan aman (ranah Agent 11); logout menghapus token + antrean.
- **Accessibility/localization:** status tontonan berteks; string ID+EN.
- **Performance constraints:** refresh status tracker di background; jangan refresh semua tracker sekaligus tanpa batas.
- **Migration/backward compatibility:** `manga_track` lama tidak berubah; anime_track baru aditif.
- **Unit/integration/UI tests:** pemetaan status per tracker (watching↔reading dsb.); refresh token kedaluwarsa; idempotensi update; hub dengan 0 tracker login.
- **Acceptance criteria:** (1) login AniList → hub menampilkan daftar tontonan AniList; (2) tandai episode 5 ditonton → AniList ter-update; (3) status remote yang berubah di web → tampil setelah refresh; (4) tracker manga lama tidak terpengaruh.
- **Risk and rollback strategy:** risiko: scope OAuth anime berbeda dari manga (login ulang); API anime MAL butuh persetujuan aplikasi. Rollback: matikan hub anime; tracker manga tetap.
- **Changelog/documentation:** entri CHANGELOG + bantuan login tracker.

## F13 — Seasonal Anime Calendar — missing — M — Wave B

- **Current status:** missing.
- **Evidence:** tidak ada kalender musiman anime. Yang ada hanya kalender manga: `UpcomingRoute`/`UpcomingScreen.kt` + `UpcomingViewModel.kt` + `UpcomingUIModel.kt` (Header per `LocalDate` + jumlah manga) memakai `domain/manga/repository/MangaRepository.kt#getUpcomingManga` → `manga.sq#getUpcomingManga` (berdasar `state_chapter_next_update`, status manga, kategori). 0 hit `season.*anime|anime.*season|Seasonal` di `app/src/main`, `domain/src`. `AnilistApi` tidak punya query musim.
- **User problem solved:** "anime apa yang tayang musim ini / musim depan, dan kapan episode barunya?"
- **Scope / non-goals:** daftar musim/tahun + kalender (tanggal tayang, zona waktu, tanggal tak diketahui ditampilkan sebagai "TBA" — jangan tebak tanggal), atribusi provider. Non-goal: notifikasi tayang (itu F16); kalender drama (F21).
- **Domain invariants:** tanggal tayang dari provider, bukan dari sumber manga (`nextUpdate` manga ≠ jadwal anime); episode tanpa tanggal = unknown, bukan `null` yang dirender sebagai 1970; zona waktu perangkat untuk tampil, UTC untuk simpan.
- **UI states:** loading / empty (musim tanpa data) / error provider / offline (cache musim lalu) / populated; kalender + daftar.
- **Persistence changes:** cache jadwal (tabel `anime_schedule` atau kolom di `anime_episode`: `airing_at`) + `.sqm` (Agent 08).
- **Provider/API dependency:** AniList GraphQL (musim + `airingSchedule`) — riset Agent 09 (limit, field); fallback: Jikan `/seasons`.
- **Security/privacy:** tidak ada (data publik).
- **Accessibility/localization:** tanggal dalam format lokal; string ID+EN.
- **Performance constraints:** cache per musim; jangan fetch ulang tiap buka kalender.
- **Migration/backward compatibility:** aditif; `UpcomingScreen` manga tidak berubah.
- **Unit/integration/UI tests:** musim dingin/semi/panas/gugur + pergantian tahun; tanggal TBA; zona waktu (tayang 23:30 JST = hari berbeda di WIB).
- **Acceptance criteria:** (1) pilih musim 2026 Dingin → daftar anime musim itu tampil; (2) episode tanpa tanggal tampil "TBA"; (3) tanggal tampil benar di WIB; (4) offline → cache musim terakhir tampil dengan penanda basi.
- **Risk and rollback strategy:** risiko: data musim basi/salah dari provider. Rollback: sembunyikan tab musim; kalender manga tetap.
- **Changelog/documentation:** entri CHANGELOG + atribusi provider.

## F14 — Episode Tracking — partial — M — Wave B

- **Current status:** partial.
- **Evidence:** episode HANYA ADA sebagai `SChapter` dari Anoboy: `AnoboySource.parseEpisodes()` (`AnoboySource.kt:128-160`) membuat `SChapter(name = "Episode $number", chapterNumber = number)`; di DB menjadi `chapter` biasa dengan `user_read/user_bookmark/user_last_page_read` (`chapter.sq`); progres "ditonton" = `read = true` (salah semantik: tidak ada durasi, tidak ada rewatch). `ChapterRecognition`/`MissingChapters` (ada test) bekerja atas nomor chapter `Double` — episode spesial (OVA, episode 0, 12.5) tidak punya representasi khusus. **Tidak ada** model episode, status tonton, atau rewatch: 0 hit `watched|rewatch|WatchStatus` di domain.
- **User problem solved:** "saya sudah nonton sampai episode 7, dan mau nonton ulang episode 1."
- **Scope / non-goals:** progres episode (ditonton/belum, rewatch, spesial dengan nomor non-integer + tipe: TV/OVA/film/spesial), tanggal tonton. Non-goal: progres menit/detik video (tidak ada pemutar); sinkronisasi tracker otomatis per episode sebelum F12 siap (tahap 2).
- **Domain invariants:** episode ≠ chapter — nomor episode boleh `Double` + `episodeType` + `seasonNumber`; spesial tidak dihitung ke "total episode" untuk persen selesai; tandai ditonton tidak menandai chapter manga apa pun.
- **UI states:** loading / empty (belum ada episode) / populated + filter (belum/ditonton/spesial); dialog tandai.
- **Persistence changes:** tabel `anime_episode_progress` (atau kolom di `anime_episode`) + `.sqm`; data `chapter.read` lama dari Anoboy dimigrasikan menjadi progres episode (keputusan Agent 08).
- **Provider/API dependency:** tidak ada (lokal dulu); sinkronisasi ke tracker = F12 tahap 2.
- **Security/privacy:** lokal saja.
- **Accessibility/localization:** status episode berteks; string ID+EN.
- **Performance constraints:** update progres = 1 baris; jangan refresh seluruh daftar episode saat 1 episode ditandai.
- **Migration/backward compatibility:** migrasi `chapter.read` Anoboy → progres episode; favorit manga-Anoboy lama tetap.
- **Unit/integration/UI tests:** episode 12.5/spesial tidak merusak persen selesai; rewatch; migrasi dari `chapter.read`.
- **Acceptance criteria:** (1) tandai episode 7 → persen selesai memakai episode reguler saja; (2) episode spesial bisa ditandai tanpa mengubah persen; (3) rewatch tercatat; (4) data lama Anoboy tidak hilang.
- **Risk and rollback strategy:** risiko: migrasi salah memetakan `read` → ditonton. Rollback: kembalikan tampilan episode sebagai chapter (mode lama) — data progres baru tidak dipakai.
- **Changelog/documentation:** entri CHANGELOG.

## F15 — Anime Watchlist — partial — S — Wave B

- **Current status:** partial.
- **Evidence:** watchlist HANYA ADA sebagai favorit manga + status tracker: `Manga.favoriteAt` (`favorite = favoriteAt != null`, `manga.sq#getFavorites`), kategori manual (F03), status tracker `PLAN_TO_READ` (`MyAnimeListUtils.kt`, `MangaUpdates` `WISH_LIST`). Tidak ada status `plan_to_watch/watching/paused/completed/dropped` khusus anime, tidak ada layar watchlist anime.
- **User problem solved:** daftar "mau ditonton / sedang ditonton / selesai" yang terpisah dari pustaka manga.
- **Scope / non-goals:** status tontonan + filter/sort watchlist anime (memakai ulang pola `LibrarySort` + filter TriState). Non-goal: rekomendasi (F17); sinkronisasi status ke tracker sebelum F12.
- **Domain invariants:** status watchlist milik `AnimeSeries`, bukan `Manga`; satu status aktif per judul; status lokal boleh berbeda dari status tracker (tampilkan keduanya, jangan gabung diam-diam).
- **UI states:** loading / empty (belum ada rencana) / populated + filter status.
- **Persistence changes:** kolom/tabel status di model anime (`.sqm`, Agent 08).
- **Provider/API dependency:** tidak ada (lokal dulu).
- **Security/privacy:** lokal saja.
- **Accessibility/localization:** status berteks; string ID+EN.
- **Performance constraints:** query status berindeks.
- **Migration/backward compatibility:** favorit Anoboy lama bisa diimpor sebagai "plan_to_watch" (opsional, dengan konfirmasi — jangan otomatis).
- **Unit/integration/UI tests:** transisi status; filter per status; impor favorit lama.
- **Acceptance criteria:** (1) tambah anime ke "Mau Ditonton" → muncul di watchlist, tidak di pustaka manga; (2) ubah ke "Selesai" → filter selesai menampilkannya; (3) status tracker tidak tertimpa.
- **Risk and rollback strategy:** risiko rendah. Rollback: sembunyikan watchlist; favorit tetap.
- **Changelog/documentation:** entri CHANGELOG.

## F16 — Airing Notifications — missing — M — Wave D

- **Current status:** missing.
- **Evidence:** tidak ada notifikasi tayang. Notifikasi yang ada (`app/data/notification/Notifications.kt`): grup `BACKUP_RESTORE / DOWNLOADER / LIBRARY / APK_UPDATES`, channel `COMMON / LIBRARY_PROGRESS / LIBRARY_ERROR / NEW_CHAPTERS / DOWNLOADER_PROGRESS / DOWNLOADER_ERROR` — tidak ada channel airing. 0 hit `airing|Airing` di `app/src/main` (di luar nama file sumber). Penjadwalan yang ada: `LibraryUpdateWorker` periodik (WorkManager, interval preferensi) — bisa dipakai ulang polanya, tapi tidak ada jadwal tayang sebagai input.
- **User problem solved:** diingatkan saat episode anime baru tayang.
- **Scope / non-goals:** opt-in per judul (atau per musim), notifikasi saat episode tayang (berdasar jadwal provider), dedup (1 notifikasi per episode), hormati izin `POST_NOTIFICATIONS` (targetSdk 36). Non-goal: notifikasi chapter manga baru (sudah ada `NEW_CHAPTERS`); pengingat waktu eksak via alarm (butuh izin alarm — hindari).
- **Domain invariants:** notifikasi hanya dari jadwal provider yang segar (tandai basi); jangan notifikasi episode yang sudah ditandai ditonton; opt-in default MATI.
- **UI states:** izin ditolak (jelaskan + arahkan ke pengaturan) / opt-in per judul / daftar jadwal; permission denied state wajib.
- **Persistence changes:** preferensi opt-in per anime + tabel jadwal tayang (dari F13) + `.sqm` bila perlu.
- **Provider/API dependency:** F13 (jadwal tayang AniList/Jikan) — tanpa jadwal, tidak ada notifikasi yang benar.
- **Security/privacy:** konten notifikasi = judul + nomor episode saja (jangan bocorkan detail lain di lock screen); opt-in eksplisit.
- **Accessibility/localization:** teks notifikasi ID; string ID+EN.
- **Performance constraints:** WorkManager periodik (min. 15 menit — skill android Rule 6); cek jadwal secukupnya, jangan polling tiap menit; dedup via ID episode.
- **Migration/backward compatibility:** aditif; channel baru (channel Android immutable — buat ID channel baru, jangan ubah yang lama).
- **Unit/integration/UI tests:** dedup (jadwal sama 2x → 1 notifikasi); izin ditolak → tidak ada notifikasi + state benar; jadwal basi → tidak ada notifikasi; zona waktu.
- **Acceptance criteria:** (1) opt-in anime X → notifikasi muncul saat episode tayang; (2) episode sudah ditonton → tidak ada notifikasi; (3) izin ditolak → tidak ada notifikasi + penjelasan; (4) tidak ada notifikasi ganda untuk episode yang sama.
- **Risk and rollback strategy:** risiko: jadwal provider salah → notifikasi palsu; WorkManager ditunda OEM (Doze). Rollback: matikan worker airing; notifikasi manga tetap.
- **Changelog/documentation:** entri CHANGELOG + penjelasan izin.

## F17 — Anime Recommendation Engine — missing — L — Wave E

- **Current status:** missing.
- **Evidence:** sama seperti F01 — 0 hit rekomendasi di kode; tidak ada mesin/skor/fitur apa pun. AniList punya data relasi/rekomendasi di API, tapi `AnilistApi.kt` tidak memanggilnya (hanya `addLibManga/updateLibManga/deleteLibManga/search/findLibManga/getCurrentUser/getMangaDetails`).
- **User problem solved:** "anime apa yang mirip dengan yang saya tonton?"
- **Scope / non-goals:** rekomendasi dari genre/tag/relasi provider + riwayat tontonan lokal, dengan alasan + opt-out; fallback aturan lokal bila provider tidak ada. Non-goal: ML server-side; rekomendasi video.
- **Domain invariants:** sama seperti F01 + jangan rekomendasikan yang sudah selesai/dropped kecuali diminta; penjelasan wajib (bukan black box).
- **UI states:** loading / empty / error / populated + alasan per item.
- **Persistence changes:** cache rekomendasi + TTL (opsional).
- **Provider/API dependency:** F11 (katalog) + Agent 09 (endpoint rekomendasi/relasi AniList).
- **Security/privacy:** lokal-first; riwayat tidak dikirim tanpa izin.
- **Accessibility/localization:** alasan berteks; string ID+EN.
- **Performance constraints:** cache; hitung di background.
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** alasan benar untuk input fiktif; fallback tanpa provider; opt-out.
- **Acceptance criteria:** (1) tiap rekomendasi menampilkan alasan; (2) tanpa provider → rekomendasi lokal tetap ada; (3) opt-out menghilangkan section.
- **Risk and rollback strategy:** risiko: rekomendasi tidak relevan (genre mentah). Rollback: matikan section.
- **Changelog/documentation:** entri CHANGELOG.

## F18 — Anime–Manga Relationship Graph — missing — L — Wave D

- **Current status:** missing.
- **Evidence:** tidak ada model relasi. Satu-satunya "relasi" yang ada adalah deteksi duplikat manga-manga (`manga.sq#getDuplicateLibraryManga` — judul mirip ATAU `tracker_id`+`remote_id` sama) dan `Track.remoteId` per tracker. Tidak ada tabel relasi, tidak ada tipe relasi (adaptasi/sumber/sekuel/prekuel/spin-off), tidak ada UI relasi. `AnilistApi.getMangaDetails` tidak mengambil relasi.
- **User problem solved:** "manga ini diadaptasi dari anime apa / anime ini dari manga apa?" — tanpa menebak dari judul.
- **Scope / non-goals:** tautan antar entri memakai ID provider + tipe relasi + kepercayaan (confidence); tampilkan di detail manga/anime. Non-goal: pencocokan hanya dari judul (dilarang TASK_2 — false match); graf visual yang kompleks di v1 (daftar relasi cukup).
- **Domain invariants:** relasi butuh ID provider di kedua sisi; judul-saja bukan bukti; kepercayaan rendah → tampilkan sebagai "kemungkinan", bukan fakta; relasi tidak mengubah data kedua entri.
- **UI states:** loading / empty (tanpa relasi) / populated + tipe relasi + kepercayaan.
- **Persistence changes:** tabel `media_relation` (from_id, from_type, to_id, to_type, relation_type, provider, confidence) + `.sqm` (Agent 08).
- **Provider/API dependency:** AniList GraphQL `relations` (riset Agent 09); MAL/Kitsu sebagai sumber kedua.
- **Security/privacy:** data publik; tidak ada.
- **Accessibility/localization:** tipe relasi berteks; string ID+EN.
- **Performance constraints:** relasi dimuat bersama detail, bukan seluruh graf.
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** relasi dari ID provider; judul sama tapi ID berbeda → TIDAK ditautkan; kepercayaan rendah ditampilkan berbeda.
- **Acceptance criteria:** (1) detail manga menampilkan adaptasi animenya (bila ada di provider); (2) judul sama tanpa ID sama → tidak ditautkan; (3) relasi tampil dengan tipe + sumber.
- **Risk and rollback strategy:** risiko: ID provider salah → tautan salah. Rollback: sembunyikan section relasi.
- **Changelog/documentation:** entri CHANGELOG + atribusi provider.

---

## F19 — Drama Catalog — partial — L — Wave C

- **Current status:** partial.
- **Evidence:** katalog drama BERJALAN lewat satu sumber bawaan yang menyamar sebagai manga, sejajar F11: `app/.../source/bundled/JucelebritySource.kt` (WordPress-based, `lang = "id"`) — katalog + detail + daftar episode sebagai `SChapter`; film = 1 entri "Episode 1"; multi-season dikodekan sebagai string nama chapter ("Season S Episode E", `parseEpisodes()` :119-136); `getPageList()` kosong (tidak ada pemutar). Test: `JucelebritySourceTest.kt` (5 `@Test`). Komentar file + `docs/SCRAPER-PLAN.md` §1.3. **Yang HILANG:** tidak ada model `DramaShow`, tidak ada filter negara/tipe (Korea/Jepang/China/Thailand), tidak ada halaman detail drama, tidak ada provider metadata drama (TMDB/TVmaze = 0 hit di seluruh `.kt`).
- **User problem solved:** cari + telusuri drama Asia di dalam app.
- **Scope / non-goals:** katalog + cari + detail (negara, tipe, tahun, episode, status) + daftar episode; metadata dari provider resmi (TMDB TV — riset Agent 09) di samping scraper Jucelebrity. Non-goal: pemutar video / streaming; unduh video.
- **Domain invariants:** drama ≠ manga ≠ anime — model `DramaShow` sendiri (Stage 2/3); episode drama memakai nomor + musim + tanggal tayang; film = 1 episode khusus, bukan musim 1.
- **UI states:** loading / empty / error / offline / populated; filter negara/tipe.
- **Persistence changes:** tabel baru `drama_show`, `drama_season`, `drama_episode` + `.sqm` (Agent 08); migrasi favorit Jucelebrity lama (sebagai manga) → tautan drama.
- **Provider/API dependency:** TMDB (TV + watch provider) adalah kandidat utama (skill `tmdb` ADA di workspace — CLI Python, butuh adaptasi ke adapter Android via `custom_connector_setup`; butuh `TMDB_API_KEY`, limit free 40 req/10 dtk — SKILLS-FEATURE-EXPANSION.md §2.3); TVmaze sebagai kandidat kedua (Agent 09). Jucelebrity scraper tetap.
- **Security/privacy:** kunci API tidak di-hardcode (TASK_2 guardrail 8); atribusi TMDB wajib; jangan putar video tak berlisensi.
- **Accessibility/localization:** filter negara berteks; string ID+EN.
- **Performance constraints:** paging + cache + TTL (limit TMDB 40/10 dtk — patuhi).
- **Migration/backward compatibility:** favorit Jucelebrity lama tetap tampil.
- **Unit/integration/UI tests:** parsing Jucelebrity (sudah ada 5 test); model drama; migrasi tautan; provider fixture TMDB (tanpa kunci nyata).
- **Acceptance criteria:** (1) cari drama → hasil dengan negara/tipe/tahun; (2) detail drama → daftar episode per musim; (3) ketuk episode tidak memutar video; (4) tanpa kunci TMDB → katalog Jucelebrity tetap jalan.
- **Risk and rollback strategy:** risiko: Jucelebrity berubah DOM; TMDB butuh kunci + limit. Rollback: matikan katalog drama baru; Jucelebrity sebagai sumber manga tetap.
- **Changelog/documentation:** entri CHANGELOG + atribusi TMDB/Jucelebrity.

## F20 — Drama Episode Tracker — partial — M — Wave C

- **Current status:** partial.
- **Evidence:** sama seperti F14, untuk drama: episode Jucelebrity menjadi `SChapter` (`parseEpisodes()`, nama "Episode N" / "Season S Episode E") dengan `read/bookmark` sebagai proksi "ditonton". Tidak ada progres episode drama, status musim, atau tanggal tonton.
- **User problem solved:** "saya sudah nonton drama ini sampai episode 10 musim 2."
- **Scope / non-goals:** progres per episode + per musim + status show (menonton/selesai/dll.), tanggal tonton, spesial. Non-goal: progres menit video; sinkronisasi tracker drama (tidak ada tracker drama di repo — lihat F23).
- **Domain invariants:** episode drama terikat (show, season, episode); musim tanpa episode = unknown, bukan 0; spesial tidak dihitung ke persen selesai musim.
- **UI states:** loading / empty / populated + filter per musim.
- **Persistence changes:** tabel progres episode drama + `.sqm`; migrasi `chapter.read` Jucelebrity → progres (Agent 08).
- **Provider/API dependency:** tidak ada (lokal dulu); F23 tahap 2.
- **Security/privacy:** lokal saja.
- **Accessibility/localization:** status berteks; string ID+EN.
- **Performance constraints:** update 1 baris per episode.
- **Migration/backward compatibility:** migrasi dari `chapter.read` Jucelebrity; favorit lama tetap.
- **Unit/integration/UI tests:** persen per musim; spesial; migrasi.
- **Acceptance criteria:** (1) tandai episode S2E10 → persen musim 2 benar; (2) spesial tidak mengubah persen; (3) data lama tidak hilang.
- **Risk and rollback strategy:** risiko: migrasi salah. Rollback: tampilkan episode sebagai chapter (mode lama).
- **Changelog/documentation:** entri CHANGELOG.

## F21 — Drama Release Calendar — missing — M — Wave C

- **Current status:** missing.
- **Evidence:** tidak ada kalender drama. Kalender yang ada hanya `UpcomingScreen` manga (`state_chapter_next_update`). 0 hit `drama.*calendar|calendar.*drama|airing.*drama` di kode. TMDB (sumber tanggal tayang TV) = 0 hit.
- **User problem solved:** "episode drama berikutnya tayang kapan?"
- **Scope / non-goals:** kalender episode/musim mendatang (tanggal tayang, zona waktu, indikator kesegaran data, koreksi jadwal), atribusi provider. Non-goal: notifikasi (F16 — dipakai bersama bila jadwal ada); kalender anime (F13).
- **Domain invariants:** tanggal dari provider (TMDB/TVmaze), bukan dari `nextUpdate` manga; tanggal tak diketahui = "TBA"; tampilkan kesegaran data (kapan terakhir diambil).
- **UI states:** loading / empty / error / offline (cache + penanda basi) / populated.
- **Persistence changes:** cache jadwal (`airing_at` di episode drama) + `.sqm` bila perlu.
- **Provider/API dependency:** F19/F23 (TMDB TV air dates / TVmaze schedule) — riset Agent 09.
- **Security/privacy:** data publik.
- **Accessibility/localization:** tanggal lokal; string ID+EN.
- **Performance constraints:** cache per minggu; jangan fetch tiap buka.
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** zona waktu tayang; TBA; data basi ditandai.
- **Acceptance criteria:** (1) minggu ini menampilkan episode drama yang tayang; (2) TBA tampil bukan tanggal palsu; (3) offline → cache + penanda basi.
- **Risk and rollback strategy:** risiko: jadwal provider berubah/basi. Rollback: sembunyikan kalender drama.
- **Changelog/documentation:** entri CHANGELOG + atribusi.

## F22 — Drama Watchlist — partial — S — Wave C

- **Current status:** partial.
- **Evidence:** sama seperti F15: hanya favorit manga (`favoriteAt`) + kategori + status tracker manga (`PLAN_TO_READ`). Tidak ada status tontonan drama.
- **User problem solved:** daftar drama "mau ditonton / sedang ditonton / selesai".
- **Scope / non-goals:** status watchlist drama + filter/sort (pola `LibrarySort`). Non-goal: sinkronisasi tracker (tidak ada tracker drama).
- **Domain invariants:** status milik `DramaShow`; lokal-first.
- **UI states:** loading / empty / populated + filter status.
- **Persistence changes:** kolom/tabel status drama (`.sqm`, Agent 08).
- **Provider/API dependency:** tidak ada (lokal dulu).
- **Security/privacy:** lokal saja.
- **Accessibility/localization:** status berteks; string ID+EN.
- **Performance constraints:** query berindeks.
- **Migration/backward compatibility:** favorit Jucelebrity lama bisa diimpor (opsional, konfirmasi).
- **Unit/integration/UI tests:** transisi status; filter.
- **Acceptance criteria:** (1) tambah drama ke "Mau Ditonton" → muncul di watchlist drama, bukan pustaka manga; (2) filter status benar.
- **Risk and rollback strategy:** risiko rendah. Rollback: sembunyikan watchlist.
- **Changelog/documentation:** entri CHANGELOG.

## F23 — Drama Provider Integration — missing — L — Wave D

- **Current status:** missing.
- **Evidence:** tidak ada adapter provider drama. Yang ada hanya scraper Jucelebrity (bukan provider API) + 0 hit `tmdb|tvmaze` di seluruh `.kt`. Skill TMDB ADA di workspace (`skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-tmdb/SKILL.md` — CLI Python, `TMDB_API_KEY`, limit 40 req/10 dtk, `search/movie/tv/where/trending/recommend/discover/watchlist` — SKILLS-FEATURE-EXPANSION.md §2.3), tapi BUKAN kode aplikasi dan belum diadaptasi.
- **User problem solved:** metadata drama yang akurat + legal (judul, episode, tanggal tayang, ketersediaan) dari sumber resmi, bukan hanya scraper.
- **Scope / non-goals:** adapter TMDB (TV) dan/atau TVmaze di balik interface provider (`api-design` — typed model, pagination, rate limit, retry berbatas, error ternormalisasi, atribusi, cache); pisahkan API dari domain. Non-goal: scraping situs yang melarang; bypass kontrol akses; streaming.
- **Domain invariants:** provider = sumber data, bukan sumber kebenaran user; ID eksternal disimpan terpisah dari ID lokal; metadata provider tidak menimpa data user.
- **UI states:** loading / error provider (rate limit, kunci salah) / empty / populated + atribusi terlihat.
- **Persistence changes:** tabel ID eksternal + cache metadata + TTL (Agent 08).
- **Provider/API dependency:** TMDB (butuh kunci — cara penyimpanan diputuskan owner/Agent 11, JANGAN hardcode), TVmaze (tanpa auth untuk dasar — verifikasi Agent 09). WAJIB riset resmi dulu (Stage 1): endpoint, limit, lisensi gambar, atribusi, region.
- **Security/privacy:** kunci via BuildConfig/secret, bukan di repo; jangan log kunci/token; cache lokal.
- **Accessibility/localization:** error provider berteks jelas (bukan kode HTTP mentah); string ID+EN.
- **Performance constraints:** patuhi 40 req/10 dtk (TMDB); backoff; cache.
- **Migration/backward compatibility:** aditif; tanpa provider, Jucelebrity tetap jalan.
- **Unit/integration/UI tests:** contract test dengan fixture (tanpa jaringan); rate limit; error ternormalisasi; cache TTL.
- **Acceptance criteria:** (1) satu adapter TMDB TV tervalidasi end-to-end dengan fixture + kunci uji; (2) rate limit dihormati; (3) atribusi TMDB tampil; (4) kunci tidak ada di repo/APK.
- **Risk and rollback strategy:** risiko: ToS/lisensi TMDB, kunci bocor, limit. Rollback: matikan adapter; katalog Jucelebrity tetap.
- **Changelog/documentation:** entri CHANGELOG + atribusi + dokumen provider (04-provider-research.md, Agent 09).

## F24 — Multi-Season Management — missing — M — Wave C

- **Current status:** missing.
- **Evidence:** musim HANYA ADA sebagai substring nama chapter: `JucelebritySource.parseEpisodes()` membuat `SChapter(name = "Season $season Episode $episode")` — tidak ada entitas musim, tidak ada grouping, tidak ada progres per musim, tidak ada aturan selesai per show. 0 hit `class Season|seasonNumber|Season(` di domain/data. Antologi/format non-musim tidak direpresentasikan.
- **User problem solved:** drama dengan banyak musim + spesial + antologi — progres per musim dan aturan "selesai" yang benar.
- **Scope / non-goals:** grouping musim, progres per musim, spesial, antologi, aturan selesai show-level (selesai bila semua musim yang diketahui selesai; jangan tandai selesai bila jumlah episode tak diketahui). Non-goal: musim anime (model sama bisa dipakai ulang — keputusan Stage 2).
- **Domain invariants:** musim = entitas (`seasonNumber`, bisa null untuk antologi/film); episode tanpa musim ≠ musim 1; show selesai ≠ semua episode ditonton bila ada episode yang tak diketahui jumlahnya.
- **UI states:** loading / empty / populated + pemilih musim + progres per musim.
- **Persistence changes:** tabel `drama_season` (+ `anime_season` bila diputuskan bersama) + `.sqm` (Agent 08).
- **Provider/API dependency:** F19/F23 (data musim dari TMDB `seasons`).
- **Security/privacy:** lokal saja.
- **Accessibility/localization:** pemilih musim aksesibel; string ID+EN.
- **Performance constraints:** muat musim yang dipilih saja (paging per musim).
- **Migration/backward compatibility:** parse ulang nama chapter Jucelebrity lama ("Season S Episode E") menjadi musim — migrasi satu arah, verifikasi Agent 08.
- **Unit/integration/UI tests:** antologi (tanpa musim); spesial; aturan selesai dengan jumlah tak diketahui; migrasi nama chapter.
- **Acceptance criteria:** (1) drama 3 musim menampilkan 3 grup + progres tiap musim; (2) antologi tampil tanpa grup musim palsu; (3) show tidak tertandai selesai bila episode terakhir tak diketahui.
- **Risk and rollback strategy:** risiko: migrasi nama chapter salah parse. Rollback: tampilkan daftar episode datar (mode lama).
- **Changelog/documentation:** entri CHANGELOG.

## F25 — Unified Entertainment Library — partial — M — Wave A

- **Current status:** partial.
- **Evidence:** pustaka TERPADU secara fisik tapi tidak secara tipe: `LibraryViewModel` + `manga.sq#getFavorites` menampilkan SEMUA favorit — manga, anime-Anoboy, drama-Jucelebrity — dalam satu daftar, karena semuanya `Manga`. Tidak ada pembeda tipe media di model (`Manga` tanpa `mediaType`), tidak ada tab/section anime/drama, tidak ada agregasi lintas domain. `LibraryManga` hanya agregasi manga.
- **User problem solved:** satu pustaka untuk semua hiburan, dengan detail yang tetap khas tiap media.
- **Scope / non-goals:** pustaka bersama dengan tipe media eksplisit (Manga/Anime/Drama), filter per tipe, detail yang tetap khas (reader vs episode). Bangun sebagai AGREGASI presentasi di atas repository yang berbeda (TASK_2 §4) — JANGAN paksa satu tabel untuk semua. Non-goal: menggabung model domain (dilarang TASK_2 §4); migrasi paksa favorit lama di v1.
- **Domain invariants:** tiap media tetap di agregatnya sendiri; `MediaId` bersama hanya untuk listing/pencarian tingkat atas; progres manga (chapter) dan anime/drama (episode) tidak dicampur.
- **UI states:** loading / empty per tipe / populated + filter tipe; tab/section baru (Agent 10 — bottom-nav sudah 5 tab, perlu keputusan).
- **Persistence changes:** penanda tipe untuk entri lama (kolom `media_type` di `manga` ATAU tabel tautan — keputusan Agent 08; favorit Anoboy/Jucelebrity lama perlu diklasifikasi ulang).
- **Provider/API dependency:** tidak ada (lokal dulu; F11/F19 memberi isi).
- **Security/privacy:** tidak ada.
- **Accessibility/localization:** filter tipe berteks; string ID+EN.
- **Performance constraints:** agregasi di Flow/paging, bukan gabung list besar di memori.
- **Migration/backward compatibility:** klasifikasi ulang favorit lama (Anoboy→anime, Jucelebrity→drama, sisanya→manga) — migrasi data, verifikasi Agent 08.
- **Unit/integration/UI tests:** agregasi 3 tipe; filter tipe; migrasi klasifikasi.
- **Acceptance criteria:** (1) pustaka menampilkan manga + anime + drama dengan lencana tipe; (2) filter "Anime saja" benar; (3) favorit lama tidak hilang/duplikat setelah migrasi.
- **Risk and rollback strategy:** risiko: klasifikasi ulang salah (sumber yang campur manga+anime). Rollback: tampilkan pustaka manga saja (mode lama).
- **Changelog/documentation:** entri CHANGELOG.

## F26 — Universal Search — partial — M — Wave A

- **Current status:** partial.
- **Evidence:** pencarian global lintas SUMBER sudah ada (manga-only): `app/ui/browse/source/globalsearch/SearchViewModel.kt` (job pencarian yang bisa dibatalkan — `searchJob?.cancel()`, `viewModelScope.launch(Dispatchers.IO)`), `GlobalSearchScreen.kt` + `presentation/browse/GlobalSearchScreen.kt` (toolbar, hasil per sumber, item loading/error), `GlobalSearchRoute(searchQuery, extensionFilter?)` (`AppRoutes.kt`). Pencarian pustaka lokal: `LibrarySearchAst/Lexer/Parser` + `LibraryViewModel`. **Yang HILANG:** lintas KATALOG anime/drama (hanya sumber manga yang terpasang), dedup hasil lintas sumber (tidak ada simbol dedup di `SearchViewModel` — hasil dikelompokkan per sumber), pagination hasil global (per-sumber `MangasPage.hasNextPage` ada, tapi agregasi halaman global tidak), filter provider.
- **User problem solved:** cari judul sekali, dapat hasil dari semua katalog (manga + anime + drama) tanpa duplikat.
- **Scope / non-goals:** cari lintas katalog lokal + sumber + provider (tahap 2), debounce, batalkan request basi, pagination, dedup (judul + ID provider), state loading/error/empty yang jelas per sumber. Non-goal: pencarian full-text isi chapter; pencarian video.
- **Domain invariants:** hasil dari sumber berbeda = entri berbeda sampai terbukti sama (ID provider / F09); batalkan request basi (jangan tampilkan hasil query lama); jangan gabungkan skor antar provider yang tak sebanding.
- **UI states:** loading per sumber / error per sumber / empty / populated + debounce terlihat; offline (hanya lokal).
- **Persistence changes:** tidak ada (riwayat pencarian opsional — preferensi).
- **Provider/API dependency:** F11/F19/F23 tahap 2 (provider anime/drama); tahap 1 = sumber + pustaka yang ada.
- **Security/privacy:** query pencarian tidak dikirim ke provider tanpa izin implisit pencarian itu sendiri; jangan log query.
- **Accessibility/localization:** hasil berteks + sumber; string ID+EN.
- **Performance constraints:** debounce + cancel (sudah ada polanya); batas sumber bersamaan (rate limit per-host sudah ada); pagination.
- **Migration/backward compatibility:** tanpa migrasi; layar GlobalSearch yang ada dipertahankan.
- **Unit/integration/UI tests:** debounce/cancel (query cepat 2x → hasil query terakhir saja); dedup; error satu sumber tidak mematikan hasil lain; empty.
- **Acceptance criteria:** (1) ketik cepat → hanya hasil query terakhir tampil; (2) satu sumber error → sumber lain tetap tampil + error terlihat; (3) judul sama dari 2 sumber tampil sebagai 1 hasil dengan 2 sumber (atau didokumentasikan tidak didedup di v1); (4) offline → hasil lokal saja.
- **Risk and rollback strategy:** risiko: dedup salah menggabung judul berbeda. Rollback: kembalikan ke hasil per-sumber (mode lama).
- **Changelog/documentation:** entri CHANGELOG.

## F27 — Cross-Media Recommendations — missing — XL — Wave E

- **Current status:** missing.
- **Evidence:** 0 hit rekomendasi lintas media; prasyaratnya pun missing: F18 (relasi) missing, F01/F17 missing. Tidak ada data bersama antar media kecuali `Track.remoteId` per tracker (manga-only).
- **User problem solved:** "suka manga ini → anime/drama apa yang sejenis?"
- **Scope / non-goals:** rekomendasi lintas media dari relasi eksplisit (F18) + tag/genre bersama + data provider; tampilkan provenance + kepercayaan. Non-goal: bangun sebelum F18/F01/F17 ada (urutan: F18 → F01/F17 → F27); ML server-side.
- **Domain invariants:** rekomendasi lintas media butuh relasi/ID, bukan kemiripan judul; kepercayaan rendah → label "kemungkinan".
- **UI states:** loading / empty / populated + provenance per item.
- **Persistence changes:** cache rekomendasi (opsional).
- **Provider/API dependency:** F18 + AniList/TMDB (relasi + rekomendasi).
- **Security/privacy:** lokal-first; riwayat tidak dikirim tanpa izin.
- **Accessibility/localization:** provenance berteks; string ID+EN.
- **Performance constraints:** cache; background.
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** rekomendasi dari relasi fiktif; tanpa relasi → fallback genre; kepercayaan.
- **Acceptance criteria:** (1) detail manga menampilkan anime terkait (bila relasi ada); (2) tiap saran menampilkan sumber + kepercayaan; (3) tanpa relasi → tidak ada saran palsu.
- **Risk and rollback strategy:** risiko: saran salah karena genre mentah. Rollback: matikan section.
- **Changelog/documentation:** entri CHANGELOG.

## F28 — Unified Activity Timeline — partial — M — Wave F

- **Current status:** partial.
- **Evidence:** linimasa baca manga SUDAH ADA: `presentation/history/HistoryScreen.kt` (+ `HistoryViewModel`, state provider) memakai `history` (`read_at`, `read_duration`, `history.sq` + view `historyView.sq`); tab `History` di `HomeScreen`; `UpdatesTab` (update chapter baru) terpisah. **Yang HILANG:** peristiwa selain baca (status berubah, selesai, milestone, tontonan anime/drama), gabungan baca + tonton dalam satu linimasa, dedup peristiwa dari sync (tidak ada sync — F07).
- **User problem solved:** "apa yang saya lakukan minggu ini di semua media?"
- **Scope / non-goals:** linimasa gabungan (baca, tonton, perubahan status, milestone) dari `history` + progres episode (F14/F20) + event status; privacy-aware (sembunyikan/ekspor opsional). Non-goal: aktivitas sosial/teman; sync peristiwa (F07).
- **Domain invariants:** peristiwa = fakta turunan (dari `history`/progres), bukan tabel kebenaran kedua; urutan kronologis dari `read_at`/timestamp tonton; jangan duplikasi peristiwa yang sama dari dua sumber data.
- **UI states:** loading / empty / populated + filter per media; tanggal dikelompokkan.
- **Persistence changes:** kemungkinan tabel `activity_event` (atau query gabungan atas `history` + progres episode — keputusan Agent 08; disarankan query dulu, tabel bila perlu dedup).
- **Provider/API dependency:** tidak ada.
- **Security/privacy:** linimasa = data sensitif — jangan ekspor/kirim tanpa izin; sediakan hapus riwayat (sudah ada `removeAllHistory`/`resetHistoryByMangaId` di `history.sq`).
- **Accessibility/localization:** peristiwa berteks + tanggal lokal; string ID+EN.
- **Performance constraints:** paging linimasa (bukan muat semua `history`); indeks `history_read_at_index` sudah ada.
- **Migration/backward compatibility:** aditif; `HistoryScreen` lama dipertahankan sebagai tampilan "baca saja" bila perlu.
- **Unit/integration/UI tests:** urutan peristiwa campuran; dedup; filter media; hapus riwayat.
- **Acceptance criteria:** (1) baca chapter + tonton episode di hari sama → keduanya tampil berurutan; (2) filter "Anime saja" benar; (3) hapus riwayat → linimasa kosong.
- **Risk and rollback strategy:** risiko: duplikasi peristiwa. Rollback: kembalikan ke History baca-saja.
- **Changelog/documentation:** entri CHANGELOG.

## F29 — Custom Dashboard Widgets — partial — M — Wave E

- **Current status:** partial.
- **Evidence:** widget home SUDAH ADA tapi tetap (fixed): `presentation-widget/` — `BaseUpdatesGridGlanceWidget` (Glance 1.2.0, `provideGlance`), `UpdatesGridGlanceWidget` + `UpdatesGridCoverScreenGlanceWidget` (+ receiver), `WidgetManager.kt`, komponen `UpdatesWidget/UpdatesMangaCover/LockedWidget`. Isi: grid update manga (maks. 5 judul dari cache home, tanpa fetch jaringan — MEMORY 2026-12-05). **Yang HILANG:** konfigurasi per widget (pilih section: lanjut baca / lanjut nonton / baru update / musiman / rencana), ukuran/layout pilihan, widget "lanjut baca" / "lanjut nonton" (belum ada — yang ada hanya grid update). Skill Glance resmi ADA (SKILLS-FEATURE-EXPANSION.md §2.1: `glance-canonical-layouts`, `glance-appwidget-updates-and-memory` — dibaca penuh).
- **User problem solved:** home screen yang menampilkan yang user mau (lanjut baca, musim ini, rencana) tanpa buka app.
- **Scope / non-goals:** widget terkonfigurasi (pilih 1 section per widget, ukuran Glance yang didukung), state kosong yang jujur, update via WorkManager (`updateAppWidgetState` + `updateAll`). Non-goal: widget interaktif penuh ( Glance terbatas); widget yang fetch jaringan tiap update (baterai).
- **Domain invariants:** widget membaca cache/DB lokal saja (jangan fetch jaringan dari widget); konfigurasi tersimpan aman (DataStore/preferensi, bukan file mentah); widget tidak menulis data user.
- **UI states:** loading / empty (belum ada data — tampilkan kosong jujur, bukan contoh) / populated / locked (bila ada kunci — `LockedWidget` sudah ada polanya).
- **Persistence changes:** konfigurasi widget (preferensi/DataStore per widget ID) — keputusan Agent 08/10; tanpa perubahan tabel media.
- **Provider/API dependency:** tidak ada (data lokal).
- **Security/privacy:** jangan tampilkan judul dewasa di widget bila toggle dewasa mati; konten widget terlihat di lock screen — hormati itu.
- **Accessibility/localization:** ukuran teks widget mengikuti sistem; string ID+EN.
- **Performance constraints:** batas memori bitmap RemoteViews (`6*W*H` — skill Glance), downsampling cover, update berbatas (WorkManager).
- **Migration/backward compatibility:** widget update-grid lama tetap jalan; konfigurasi default = perilaku lama.
- **Unit/integration/UI tests:** konfigurasi tersimpan/dimuat; empty state; update widget; batas memori bitmap.
- **Acceptance criteria:** (1) tambah widget "Lanjut Baca" → menampilkan judul yang sedang dibaca; (2) ubah konfigurasi → widget berubah; (3) tanpa data → empty state jujur; (4) widget lama tetap jalan.
- **Risk and rollback strategy:** risiko: update widget boros baterai/memori. Rollback: kembalikan ke widget update-grid tetap.
- **Changelog/documentation:** entri CHANGELOG + bantuan widget.

## F30 — Multi-Provider Availability — missing — L — Wave D

- **Current status:** missing.
- **Evidence:** tidak ada data ketersediaan. 0 hit `availab|streaming.*provider|watch.*provider|where.*watch` di `app/src/main`, `domain/src`, `data/src`. TMDB `where` (streaming availability per region — skill `tmdb` §2.3) tidak dipakai di kode. Sumber hanya menunjukkan "katalog ada di sumber ini" — bukan ketersediaan legal.
- **User problem solved:** "di layanan legal mana drama/anime ini bisa ditonton di wilayah saya?"
- **Scope / non-goals:** tampilkan info katalog/ketersediaan dari provider bila diizinkan (TMDB watch providers per region), dengan pembedaan JELAS: "metadata ada" ≠ "stream legal tersedia"; jangan pernah menyiratkan stream tersedia kecuali terverifikasi. Non-goal: tautan streaming tanpa verifikasi; bypass region; rekomendasi VPN.
- **Domain invariants:** ketersediaan = data provider + region + tanggal ambil (bisa basi); jangan simpan sebagai fakta permanen; tampilkan region yang dipakai.
- **UI states:** loading / empty (tanpa data wilayah) / error / populated + penanda kesegaran + region.
- **Persistence changes:** cache ketersediaan per (media, region) + TTL (Agent 08).
- **Provider/API dependency:** TMDB `watch/providers` (riset Agent 09: region ID, lisensi, atribusi) dan/atau JustWatch (legalitas/ToS — verifikasi dulu); butuh keputusan legal (Agent 11) sebelum tampilkan merek layanan.
- **Security/privacy:** region dari preferensi user (bukan lokasi GPS); jangan kirim lokasi tepat.
- **Accessibility/localization:** nama layanan berteks; string ID+EN.
- **Performance constraints:** cache + TTL; jangan fetch per buka detail.
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** region berbeda → hasil berbeda; data basi ditandai; tanpa provider → tidak ada klaim ketersediaan.
- **Acceptance criteria:** (1) detail menampilkan layanan + region + tanggal data; (2) teks membedakan "metadata" vs "tersedia"; (3) tanpa data → tidak ada klaim; (4) ganti region → hasil berubah.
- **Risk and rollback strategy:** risiko TINGGI (legal): menyiratkan ketersediaan yang salah / merek dagang. Wajib lolos review Agent 09/11 sebelum tampil. Rollback: sembunyikan section ketersediaan.
- **Changelog/documentation:** entri CHANGELOG + atribusi + catatan legal.

---

## Penutup Stage 0 (Agent 01)

1. **Jangan mulai dari F11–F24 sebelum Stage 2/3 selesai.** Tanpa model `AnimeSeries/Season/Episode` dan `DramaShow/Season/Episode` + `MediaId` bersama, setiap fitur anime/drama akan menempel pada `SChapter` dan mengulangi kesalahan Anoboy/Jucelebrity — yang saat ini "berjalan" justru karena tidak ada yang memeriksa semantiknya.
2. **Wave A bisa jalan segera (F02, F03, F08, F09, F25, F26):** semuanya di atas data yang sudah ada (`history`, `category`, `manga`, `chapter`, `GlobalSearch`). F09 sudah implemented — jangan dibangun ulang.
3. **Dua keputusan owner yang memblokir:** (a) backend sync F07 (tanpa backend, F07 tetap missing — jangan bangun backend diam-diam); (b) kunci + ToS TMDB untuk F19/F23/F30 (tanpa kunci, drama hanya punya Jucelebrity).
4. **Dua `unknown` parsial untuk Agent 02 (bukan status fitur):** (i) F08 — apakah `LibraryViewModel` sudah memfilter status manga (baca baris 150–260); (ii) F10 — perilaku `updateRemote` terhadap field pustaka yang sudah dikoreksi user (`MangaRepositoryImpl`). Keduanya tidak mengubah status `partial`.
5. **Test adalah utang terbesar:** 194 `@Test` + 2 `@ParameterizedTest` di 25 file, tapi 0 test tracker, 0 test migrasi, 0 test di `data/`/`presentation-widget/`. Agent 12 harus menutup ini sebelum Stage 3 — terutama test migrasi SQLDelight, karena setiap fitur Wave B/C menambah tabel.

## Verifikasi akhir dokumen ini

- Semua path/symbol di atas dibaca dari disk pada 2026-12-06 ~21:10–21:50 WIB (grep `--exclude-dir=.git`, tanpa `rg`, tanpa `./gradlew`).
- Hitungan: 1 implemented + 19 partial + 10 missing + 0 incompatible + 0 unknown = 30 fitur.
- Tidak ada kode produksi diubah; tidak ada commit/push.
