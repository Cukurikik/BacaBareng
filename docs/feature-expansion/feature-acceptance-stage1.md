# Feature Acceptance — Stage 1 (Anime/Drama, F10–F24 + F30)

- **Proyek:** BacaBareng (`Cukurikik/BacaBareng`) — 30-Feature Expansion & Anime/Drama Ecosystem
- **Tahap:** Stage 1 — validasi produk & provider (TASK_2 Stage 1). **Riset saja, bukan implementasi.**
- **Tim penulis:** Agent 03 (Anime Catalog) + Agent 04 (Anime Tracking) + Agent 05 (Drama Catalog) + Agent 06 (Drama Tracking) — satu dokumen, satu suara.
- **Tanggal:** 2026-12-06 ~21:30 WIB.
- **Baseline repo:** lokal `main` `0c8c9c8126` (isi sama dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98`).
- **Pemilik tunggal file ini:** tim gabungan Agent 03–06. Jangan ubah file lain dari dokumen ini.
- **Status dokumen:** Acceptance Stage 1. Bukan desain final (Stage 2), bukan skema final (Stage 3), bukan adapter (Stage 4). Tidak ada kode produksi diubah, tidak ada commit/push, tidak ada provider yang dihubungi, tidak ada test yang dieksekusi (Gradle lokal diblokir — `docs/DECISIONS.md` #20), tidak ada secret/kunci yang ditulis di dokumen ini.

## 0. Cara membaca dokumen ini

- **Template per fitur** mengikuti TASK_2 §8 (status, bukti, masalah user, scope/non-goals, invariansi domain, state UI, persistensi, provider/API, keamanan/privasi, a11y/l10n, performa, migrasi, test, acceptance criteria, risiko + rollback, changelog/dokumentasi).
- **Status saat ini** disalin dari `02-feature-gap-analysis.md` (Agent 01, Stage 0) — bukan penilaian ulang tim ini.
- **Klasifikasi provider** disalin dari `04-provider-research.md` (Agent 09, dicek 2026-12-06 dari docs resmi). Klasifikasi itu bersifat **PROVISIONAL untuk Stage 1 ini**: bila Agent 09 mengubah klasifikasi di matriks final Stage 1, matriks final Agent 09 yang berlaku; di mana pun dokumen ini menulis "menunggu verifikasi final Agent 09", artinya klasifikasi di bawah ini belum boleh dianggap final.
- **"Tidak ada TTL resmi"** ditulis apa adanya bila docs resmi provider tidak mempublikasikan TTL; usul TTL di §4 selalu diberi label "usulan" + alasan, bukan angka resmi.
- **Tidak ada klaim API** yang bersumber dari blog pihak ketiga; angka limit/komersial dari pihak ketiga selalu ditandai "tidak terverifikasi resmi".
- **Keputusan owner yang mengikat** (2026-12-06 21:26 WIB): SEC-01 (CLIENT_SECRET hardcoded di 4 tracker) **DIBIARKAN** — bukan urusan Stage 1 ini dan tidak dibahas sebagai pekerjaan di dokumen ini. **mal-lookup SUDAH DITOLAK** Stage 0 — tidak dipakai/dipertimbangkan lagi di fitur mana pun. **AniList untuk katalog/tracking BARU ditahan** sampai ada izin tertulis; tracker lama yang ada tidak diperluas.
- **Aturan yang mengikat semua fitur di dokumen ini:** katalog/metadata saja, **TANPA pemutar video** (DECISIONS.md #19; TASK_2 §1.6). Anime/drama **TIDAK BOLEH** dimodelkan sebagai manga `Chapter`/`Page`. Persistensi memakai **SQLDelight `.sqm`** (skema v20) — frasa "Room migration" di TASK_1/2 diterjemahkan ke `.sqm` + `verifySqlDelightMigration` di repo ini (05-data-model-and-migrations.md §1.1–1.2). Tidak ada test migrasi skema di repo hari ini (05 §3.2) — setiap `.sqm` baru wajib disertai test migrasi di Stage 3.

### 0.1 Ringkasan keputusan Stage 1 (detail per fitur di §1–§2)

| Keputusan | Fitur | Alasan satu baris |
|---|---|---|
| ACCEPTED | F10, F11, F12, F13, F14, F15, F17, F18, F19, F20, F21, F22, F23, F24, F30 | Provider approved/needs-credentials tersedia + domain jelas; lihat syarat/gate per fitur di §2 |
| DITAHAN | F16 | Butuh jadwal tayang yang andal (F13/F21) + job berkala + izin notifikasi — belum bisa diterima sebelum jadwal stabil |
| DITAHAN (bagian) | AniList di F11/F12/F13/F17/F18 | ToS melarang layanan tracker pesaing; tunggu izin tertulis owner |
| DITAHAN (bagian) | Jikan sebagai jalur utama | Hanya fallback metadata read-only, bila disetujui Agent 11; tidak pernah untuk tracking, tidak pernah sumber tunggal |
| DITAHAN (ketergantungan) | F07-sync | Tanpa backend — bukan fitur tim ini; dicatat sebagai ketergantungan F12/F15/F22 saja |
| REJECTED | Pemutar/streaming/unduh video di fitur mana pun | Di luar scope DECISIONS.md #19 + TASK_2 guardrail 6 |
| REJECTED | mal-lookup sebagai provider | Sudah ditolak Stage 0 (bypass API resmi MAL) |
| REJECTED | Scraping situs yang melarang / bypass DRM / paywall bypass | Dilarang TASK_2 guardrail 6–7 |

Catatan: "ACCEPTED" di sini berarti **boleh masuk Stage 2–4**, bukan "siap diimplementasi hari ini" — setiap fitur accepted masih punya gate (kontrak domain Stage 2, test migrasi Stage 3, kredensial/registrasi OAuth atau kunci API di Stage 4) yang tercantum di acceptance criteria-nya.

### 0.2 Peta dependensi Stage 2 (ringkas; detail di §5)

1. **Kontrak domain dulu (Stage 2):** F11/F19 tidak boleh dimulai sebelum model `AnimeSeries/Season/Episode` dan `DramaShow/Season/Episode` + `MediaId` bersama + merge rules disepakati — tanpa itu keduanya menempel pada `SChapter` (jebakan Anoboy/Jucelebrity, 00-executive-plan §3.2).
2. **Model Episode/Season dulu:** F14/F20 bergantung pada model Episode/Season (bukan `SChapter`); F24 bergantung pada entitas Season yang sama.
3. **Airdate yang andal dulu:** F13/F21 bergantung pada provider yang benar-benar punya tanggal tayang per episode (Kitsu, Bangumi, TVmaze, TMDB — ada; MAL dan Jikan — tidak ada; AniList — ditahan).

---

## 1. Acceptance per fitur (template TASK_2 §8)

Konvensi yang berlaku untuk SEMUA fitur di bawah ini (tidak diulang per fitur kecuali ada pengecualian):

- **Non-goal universal:** pemutar video, streaming, unduh video, subtitle, DRM/paywall bypass, scraping situs yang melarang. Ketuk episode menampilkan detail/status — tidak memutar apa pun, tidak crash.
- **Domain invariant universal:** anime ≠ manga ≠ drama. Episode punya nomor (boleh non-integer: 12.5, 0, spesial), tipe (TV/OVA/film/spesial), musim, dan tanggal tayang yang boleh tidak diketahui (NULL = tidak diketahui, jangan `0`/1970 — preseden 19.sqm). Spesial tidak dihitung ke persen selesai. Show tidak ditandai selesai bila jumlah episode tidak diketahui.
- **UI states universal:** loading / empty (jujur, bukan angka karangan — DECISIONS.md #18) / error (pesan berteks, bukan kode HTTP mentah) / offline (cache + penanda basi) / populated / permission denied (bila relevan). State offline khusus dan partial-data **belum dimodelkan di layar mana pun** hari ini (06-ui-ux-plan §1.5) — layar baru wajib memodelkannya sejak awal, bukan meniru celah `MangaScreen` (tanpa `State.Error`).
- **Navigasi universal:** 5 tab bawah sudah penuh 5/5 (Pustaka/Update/Riwayat/Jelajahi/Lainnya) — tidak ada tab bawah ke-6. Anime/drama masuk sebagai segmen media-type di dalam Library + Discover/Browse, atau tujuan tingkat kedua (opsi A+C Agent 10, keputusan final Stage 6).
- **A11y/l10n universal:** string baru base Indonesia dulu + Inggris di commit yang sama (base 1.015 string, en 971 — 44 string base belum ada di en); status/tontonan/musim/episode memakai string yang sama di semua layar; `contentDescription` bermakna aksi; kartu/baris daftar satu unit fokus TalkBack (`mergeDescendants`); touch target ≥48dp; kontras ≥4,5:1 diukur, bukan diasumsikan; tanggal memakai format lokal + zona waktu perangkat (simpan UTC).
- **Keamanan universal:** tidak ada secret/kunci/token di kode, `strings.xml`, atau dokumen; token OAuth pengguna tidak pernah di-log; kunci API aplikasi lewat secure storage/BuildConfig secret via CI; atribusi provider tampil di layar Tentang + di tempat data provider ditampilkan.
- **Rollback universal:** tidak ada down-migration SQLDelight — rollback = matikan fitur (feature-flag/sembunyikan UI) + hotfix migrasi maju; data lokal tidak berubah; backup `.tachibk` adalah jaring pengaman (setiap tabel baru berisi data pengguna harus masuk model backup dengan nomor Proto baru ATAU daftar eksplisit "tidak di-backup + alasan" — 05 §6.1 R2).

---

### F10 — Metadata Enrichment

- **Feature ID / name:** F10 — Metadata Enrichment.
- **Current status:** partial (02-feature-gap-analysis). Pengayaan dari SUMBER sudah ada (`UpdateMangaFromRemote`; `remote_memo` JsonObject sudah ada); pengayaan dari PROVIDER METADATA belum ada; tidak ada provenance per-field, merge rules, atau perlindungan override user yang terverifikasi.
- **Evidence:** `UpdateMangaFromRemote` (domain source interactor), `core-metadata/` (`ComicInfo.kt`, `MangaDetails.kt`), `AnilistApi.getMangaDetails(id)` (tracker saja), `MangaUpdatesApi`, `ComickApi`; `manga.remote_memo` (BLOB JsonObject, opaque bagi SQL).
- **User problem solved:** judul dengan metadata sumber yang tipis/salah (tanpa deskripsi/genre/cover) dilengkapi dari sumber tepercaya tanpa merusak koreksi user.
- **Scope / non-goals:** pengayaan opsional per-field dari provider tepercaya + provenance (sumber tiap field) + cache + user bisa menolak/mengunci field. Non-goal: pengayaan otomatis massal tanpa izin; scraping provider yang melarang; memakai AniList sebagai sumber enrichment baru (ditahan — lihat bawah).
- **Domain invariants:** metadata user (`user_*`, notes) tidak pernah ditimpa provider; field kosong provider ≠ hapus field yang ada; `remote_memo` JsonObject **bukan** tempat field enrichment yang perlu di-query/di-index (05 §5.1 butir 4) — field yang perlu di-query harus jadi kolom/tabel nyata dengan provenance.
- **UI states:** loading / empty (tanpa hasil) / error provider / offline (cache) / populated + indikator sumber per field + tombol "kunci field".
- **Persistence changes (diperkirakan):** tabel/kolom enrichment dengan provenance per field (provider + waktu ambil + TTL) — keputusan Agent 08 Stage 3; kemungkinan memakai `remote_memo` yang sudah ada hanya untuk data mentah yang tidak terstruktur. Satu `.sqm` baru bila ada tabel/kolom baru; tanpa rebuild tabel `manga`.
- **Provider/API dependency:** MangaBaka — **approved** (katalog manga) / **needs credentials** (sinkronisasi library); TMDB — **needs credentials** (TV/drama); Kitsu — **needs credentials** (anime, episode). AniList — **restricted, DITAHAN** untuk pemakaian baru (ToS tracker pesaing). Klasifikasi per 04-provider-research.md §0.2/§15; menunggu verifikasi final Agent 09 bila matriks Stage 1 berubah.
- **Security/privacy considerations:** jangan kirim judul pustaka ke provider tanpa opt-in eksplisit; cache lokal saja; atribusi MangaBaka + provider asal data (lisensi MangaBaka §9: kredit MangaBaka DAN provider asal).
- **Accessibility/localization:** indikator sumber berteks (bukan hanya ikon/warna); string ID+EN.
- **Performance constraints:** cache + TTL (lihat §4); pengayaan per judul, bukan massal; patuhi rate limit per provider (`RateLimitInterceptor` yang ada); jangan fetch ulang tiap buka detail.
- **Migration/backward compatibility:** aditif; `remote_memo` sudah ada — migrasi mungkin tidak perlu bila enrichment memakai tabel baru; data pustaka lama tidak berubah; backup: tabel enrichment masuk model backup atau daftar eksplisit "dapat dibangun ulang dari provider".
- **Unit/integration/UI tests:** gabung field (provider kosong vs ada); override user dipertahankan; provenance tercatat; cache TTL (kedaluwarsa → refresh, bukan data basi tanpa penanda); matikan enrichment → tidak ada request provider.
- **Acceptance criteria:** (1) judul tanpa deskripsi → deskripsi terisi dari provider + sumber tercatat; (2) deskripsi yang dikoreksi user tidak tertimpa; (3) matikan pengayaan → tidak ada request provider; (4) data enrichment basi ditandai kesegarannya.
- **Risk and rollback strategy:** risiko: metadata provider salah → menimpa data benar; ToS/lisensi provider (MangaBaka CC BY-NC-SA 4.0 — non-komersial; tinjau ulang bila ada monetisasi). Rollback: matikan provider; kembalikan dari cache/backup.
- **Changelog/documentation:** entri CHANGELOG + atribusi provider di layar Tentang.

### F11 — Anime Catalog

- **Feature ID / name:** F11 — Anime Catalog.
- **Current status:** partial. Katalog anime BERJALAN lewat satu sumber bawaan yang menyamar sebagai manga: `AnoboySource.kt` (anoboy.be, `lang = "id"`) — `getPopularManga()` / `getLatestUpdates()` / `getSearchManga()` / `getMangaUpdate()` + `fetchAllEpisodes()` (50 episode/halaman), `getPageList() = emptyList()` by design. Test: `AnoboySourceTest.kt` (5 `@Test`). Yang hilang: tidak ada model `AnimeSeries`, musim/studio/genre terstruktur di UI, halaman detail anime, provider metadata anime.
- **Evidence:** `app/.../source/bundled/AnoboySource.kt`, `BundledSources.kt:11-14`, `docs/SCRAPER-PLAN.md` §1.3, `AnoboySourceTest.kt`.
- **User problem solved:** cari + telusuri anime subtitle Indonesia di dalam app, tanpa keluar ke browser.
- **Scope / non-goals:** katalog + cari + detail (judul, sinonim, studio, genre, musim, status tayang) + daftar episode; metadata dari provider resmi di samping scraper Anoboy. Non-goal: pemutar video / streaming; unduh video; subtitle. **Identitas palsu Anoboy (serial→`SManga`) harus dilepas di Stage 2/3 — bukan dipertahankan sebagai fondasi katalog.**
- **Domain invariants:** anime ≠ manga — JANGAN paksa ke `Manga`/`Chapter`/`Page`; `AnimeSeries` punya `Season` → `Episode`; episode tanpa video URL tetap valid (katalog saja); judul alternatif disimpan, bukan ditimpa; tanggal tidak diketahui = NULL/"TBA", bukan tanggal karangan.
- **UI states:** loading / empty (pencarian kosong) / error (sumber down/Cloudflare) / offline (cache) / populated; detail anime baru (rute baru — `AnimeRoute`, belum ada hari ini). Tanpa tombol play; penjelasan singkat bahwa pemutaran belum didukung (06 §3.2 butir 4).
- **Persistence changes (diperkirakan):** tabel baru `anime_series`, `anime_season`, `anime_episode` (+ indeks) via `.sqm` baru (nomor berikutnya setelah v20); migrasi tautan: favorit Anoboy yang sudah ada sebagai `manga` → ditautkan ke entri anime baru (jangan duplikasi, jangan hapus favorit lama). View yang membaca `manga`/`chapter` harus di-drop + recreate dalam migrasi yang sama bila tersentuh (05 §2.10).
- **Provider/API dependency:** Kitsu (JSON:API) — **needs credentials** (baca katalog tanpa kunci; tracking butuh OAuth2) — kandidat utama katalog anime (04 §15). Shikimori — **needs credentials**; Bangumi — **needs credentials** (sekunder). Jikan v4 — **restricted**: hanya fallback metadata read-only, bila disetujui Agent 11; bukan jalur utama, bukan sumber tunggal. AniList GraphQL — **restricted, DITAHAN** untuk katalog baru (ToS §1.1; transport `AnilistApi.kt` yang sudah ada hanya dipakai sebagai tracker manga yang sudah berjalan, tidak diperluas). Anoboy scraper tetap sebagai sumber katalog ID — butuh review legal Agent 09/11 sebelum dipakai sebagai fondasi (bukan klaim legal di dokumen ini). Klasifikasi per 04 §0.2/§15; menunggu verifikasi final Agent 09.
- **Security/privacy considerations:** jangan memutar/mengunduh video dari sumber tak berlisensi; atribusi provider; jangan simpan kredensial di kode; lisensi gambar poster hampir semua provider "tidak terverifikasi" (04 §16) — kebijakan gambar diputuskan Agent 11 (hotlink + cache klien saja, jangan re-host/redistribusi).
- **Accessibility/localization:** detail anime aksesibel (kartu satu unit fokus); string ID+EN; nama media-type "Anime" konsisten.
- **Performance constraints:** paging per sumber (`SourcePagingSource` sudah ada untuk manga — adaptasi); gambar via Coil (sudah ada); cache metadata + TTL (lihat §4); Kitsu `page[limit]` maks. 20 — jangan crawl seluruh katalog.
- **Migration/backward compatibility:** favorit Anoboy lama (sebagai `manga`) harus tetap tampil — migrasi tautan, bukan hapus; tanpa destructive fallback; test migrasi wajib (0 test migrasi skema hari ini).
- **Unit/integration/UI tests:** parsing Anoboy (5 test yang ada — pertahankan); model anime (musim/episode); migrasi tautan manga→anime (fixture sebelum/sesudah); provider contract test dengan fixture (tanpa jaringan nyata, tanpa kunci nyata); error provider + offline + empty.
- **Acceptance criteria:** (1) cari "One Piece" → hasil anime dengan detail studio/genre/musim; (2) buka detail anime → daftar episode tampil, ketuk episode tidak memutar video dan tidak crash; (3) favorit anime lama tetap ada setelah migrasi; (4) tanpa provider → katalog Anoboy tetap jalan; (5) tidak ada data AniList baru yang dipakai tanpa izin tertulis.
- **Risk and rollback strategy:** risiko: Anoboy berubah DOM/Cloudflare (sudah pernah menggugurkan 4 sumber lain); provider membatasi laju; Kitsu docs Apiary gagal di-fetch Agent 09 (HTTP 502, 3 percobaan — 04 §16) sehingga adapter Kitsu Stage 4 wajib fetch ulang docs resmi sebelum dibangun. Rollback: matikan katalog anime baru; Anoboy sebagai sumber manga tetap jalan.
- **Changelog/documentation:** entri CHANGELOG + atribusi Kitsu/Anoboy (+ AniList hanya bila izin diperoleh — tidak diklaim di sini).

### F12 — Anime Tracker Hub

- **Feature ID / name:** F12 — Anime Tracker Hub.
- **Current status:** partial. Hub tracker SUDAH ADA (12 tracker — `TrackerManager.kt`), termasuk 5 yang anime-native: AniList, MyAnimeList, Kitsu, Shikimori, Bangumi — plus MangaBaka, MangaUpdates, Komga, Kavita, Suwayomi, Hikka, Comick. Yang hilang: semuanya manga-only — `Track.kt` hanya `lastChapterRead: Double` / `totalChapters: Long` / status manga; tidak ada status tontonan (`watching`/`plan_to_watch`), tidak ada progres episode, tidak ada UI hub anime.
- **Evidence:** `TrackerManager.kt`, `SettingsTrackingScreen.kt`, `TrackLoginActivity.kt`, `Track.kt`, `MyAnimeListUtils.kt`, `manga_track.sq`.
- **User problem solved:** satu tempat untuk melihat + mengubah status tontonan di semua layanan anime yang dipakai.
- **Scope / non-goals:** pakai ulang `TrackerManager` + OAuth yang ada; tambah model progres episode + status tontonan + UI hub; sinkronisasi dua arah (baca status remote → lokal). Non-goal: tracker baru sebelum memakai yang ada; pemutar; sinkronisasi antar-perangkat (itu F07 — ditahan, lihat §2); memperluas tracker AniList (ditahan).
- **Domain invariants:** satu `Track` = satu (media, tracker); `remoteId` adalah identitas remote; update progres idempotent; **jangan kirim progres episode sebagai `lastChapterRead`** (satuan berbeda — jebakan utama, 02 F12); status lokal boleh berbeda dari status tracker — tampilkan keduanya, jangan gabung diam-diam.
- **UI states:** loading / belum login (per tracker) / error auth (token kedaluwarsa → refresh via interceptor) / populated; hub menampilkan status per layanan; permission denied tidak relevan (OAuth di browser, bukan izin Android).
- **Persistence changes (diperkirakan):** tabel `anime_track` baru (disarankan Agent 01/08 — agar `Track` manga tidak tercemar) ATAU perluas `manga_track` — keputusan Stage 2/3; `.sqm` baru. `manga_track` lama tidak berubah. Token OAuth tetap di penyimpanan aman (ranah Agent 11 — saat ini token plaintext di SharedPreferences default, SEC-02; Stage 4 wajib meninjau sebelum memperluas tracker).
- **Provider/API dependency:** MyAnimeList (REST v2) — **needs credentials** (OAuth2 + Client ID wajib; aplikasi komersial butuh izin tertulis; Client ID dilarang dibagikan — repo saat ini memakai ID upstream Mihon, wajib diganti aplikasi BacaBareng sendiri di Stage 4). Kitsu — **needs credentials** (OAuth2 untuk tracking; baca katalog tanpa kunci). Shikimori — **needs credentials** (OAuth2 saja; User-Agent wajib berisi nama aplikasi OAuth). Bangumi — **needs credentials** (OAuth2; User-Agent wajib). AniList — **restricted, DITAHAN** untuk tracking baru. Jikan — **restricted**: tidak pernah untuk tracking (tidak bisa tulis, tanpa auth). Klasifikasi per 04 §0.2/§11/§15; menunggu verifikasi final Agent 09. **Gate Stage 4:** aplikasi OAuth BacaBareng sendiri terdaftar per provider SEBELUM tracker diperluas (04 §12 urutan 4; 00 §8 butir 2).
- **Security/privacy considerations:** token OAuth tidak pernah di-log; simpan aman (Agent 11); logout menghapus token + antrean; login wajib lewat framework OAuth provider (MAL §3(d) — jangan buat form login sendiri / jangan minta password pengguna); jangan ubah data MAL tanpa otorisasi tertulis (perjanjian MAL §3(a)(xii)).
- **Accessibility/localization:** status tontonan berteks; string ID+EN.
- **Performance constraints:** refresh status tracker di background; jangan refresh semua tracker sekaligus tanpa batas; patuhi rate limit per provider (MAL: tidak dipublikasikan resmi — cache agresif + backoff; Shikimori 5 req/detik + 90 req/menit; Kitsu/Bangumi: tidak dipublikasikan — asumsikan paling ketat, lihat §4).
- **Migration/backward compatibility:** `manga_track` lama tidak berubah; `anime_track` baru aditif; backup: tabel tracking anime masuk model backup (data pengguna) atau daftar eksplisit.
- **Unit/integration/UI tests:** pemetaan status per tracker (watching↔reading dsb.); refresh token kedaluwarsa; idempotensi update (update sama 2x = 1x); hub dengan 0 tracker login; sinkronisasi dua arah (status remote berubah di web → tampil setelah refresh); tracker manga lama tidak terpengaruh.
- **Acceptance criteria:** (1) login MAL/Kitsu → hub menampilkan daftar tontonan layanan itu; (2) tandai episode 5 ditonton → layanan ter-update (bila scope OAuth mengizinkan); (3) status remote yang berubah di web → tampil setelah refresh; (4) tracker manga lama tidak terpengaruh; (5) tidak ada pemakaian AniList baru; (6) tidak ada Client ID upstream yang dipakai untuk aplikasi BacaBareng baru (gate Stage 4).
- **Risk and rollback strategy:** risiko: scope OAuth anime berbeda dari manga (login ulang); API anime MAL butuh persetujuan aplikasi; Client ID upstream bisa dicabut (04 R2). Rollback: matikan hub anime; tracker manga tetap.
- **Changelog/documentation:** entri CHANGELOG + bantuan login tracker + atribusi per provider.

### F13 — Seasonal Anime Calendar

- **Feature ID / name:** F13 — Seasonal Anime Calendar.
- **Current status:** missing. Tidak ada kalender musiman anime. Yang ada hanya kalender manga (`UpcomingRoute`/`UpcomingScreen.kt` + `UpcomingViewModel.kt`, berdasar `state_chapter_next_update`). 0 hit `season.*anime|anime.*season|Seasonal` di kode; `AnilistApi` tidak punya query musim.
- **Evidence:** `UpcomingScreen.kt`, `MangaRepository.kt#getUpcomingManga`, `manga.sq#getUpcomingManga`; grep 0 hit di `app/src/main`, `domain/src`.
- **User problem solved:** "anime apa yang tayang musim ini / musim depan, dan kapan episode barunya?"
- **Scope / non-goals:** daftar musim/tahun + kalender (tanggal tayang, zona waktu, tanggal tak diketahui ditampilkan sebagai "TBA" — jangan tebak tanggal), atribusi provider. Non-goal: notifikasi tayang (itu F16 — ditahan); kalender drama (F21).
- **Domain invariants:** tanggal tayang dari provider, bukan dari `nextUpdate` manga; episode tanpa tanggal = unknown, bukan `null` yang dirender sebagai 1970; zona waktu perangkat untuk tampil, UTC untuk simpan; musim dingin/semi/panas/gugur + pergantian tahun ditangani eksplisit.
- **UI states:** loading / empty (musim tanpa data) / error provider / offline (cache musim lalu + penanda basi) / populated; kalender + daftar. Jangan memaksa `UpcomingScreen` manga menampung anime tanpa kontrak tanggal tayang (06 §2.6).
- **Persistence changes (diperkirakan):** cache jadwal — tabel `anime_schedule` atau kolom `airing_at` di `anime_episode` + `.sqm` (Agent 08). Bergantung pada tabel anime F11 (Stage 3).
- **Provider/API dependency:** Kitsu (`filter[year]`, `status`) — **needs credentials** (baca tanpa kunci); MAL seasonal (`GET /v2/anime/season/{year}/{season}`, maks. 500) — **needs credentials**; Bangumi `/calendar` — **needs credentials**. Jikan `/v4/seasons/now` — **restricted**, fallback saja. AniList `AiringSchedule` — **restricted, DITAHAN**. **Mana yang punya airdate andal:** Kitsu dan Bangumi punya tanggal tayang per episode; MAL hanya musim tayang + `broadcast` (hari/jam) — tidak ada tanggal tayang per episode (04 §2). Klasifikasi per 04 §15; menunggu verifikasi final Agent 09.
- **Security/privacy considerations:** data publik; tidak ada data pengguna yang dikirim.
- **Accessibility/localization:** tanggal dalam format lokal; zona waktu tampil eksplisit; string ID+EN.
- **Performance constraints:** cache per musim; jangan fetch ulang tiap buka kalender; patuhi rate limit (Kitsu tidak dipublikasikan — cache agresif; MAL tidak dipublikasikan — cache agresif).
- **Migration/backward compatibility:** aditif; `UpcomingScreen` manga tidak berubah.
- **Unit/integration/UI tests:** musim dingin/semi/panas/gugur + pergantian tahun; tanggal TBA; zona waktu (tayang 23:30 JST = hari berbeda di WIB); offline → cache + penanda basi; provider fixture tanpa jaringan.
- **Acceptance criteria:** (1) pilih musim 2026 Dingin → daftar anime musim itu tampil; (2) episode tanpa tanggal tampil "TBA"; (3) tanggal tampil benar di WIB; (4) offline → cache musim terakhir tampil dengan penanda basi; (5) tidak ada data musim yang bersumber dari AniList baru.
- **Risk and rollback strategy:** risiko: data musim basi/salah dari provider. Rollback: sembunyikan tab musim; kalender manga tetap.
- **Changelog/documentation:** entri CHANGELOG + atribusi provider.

### F14 — Episode Tracking

- **Feature ID / name:** F14 — Episode Tracking.
- **Current status:** partial. Episode HANYA ADA sebagai `SChapter` dari Anoboy: `AnoboySource.parseEpisodes()` membuat `SChapter(name = "Episode $number", chapterNumber = number)`; di DB menjadi `chapter` biasa; progres "ditonton" = `read = true` (salah semantik: tidak ada durasi, tidak ada rewatch). Episode spesial (OVA, episode 0, 12.5) tidak punya representasi khusus. 0 hit `watched|rewatch|WatchStatus` di domain.
- **Evidence:** `AnoboySource.kt:128-160`, `chapter.sq`, `ChapterRecognition`/`MissingChapters` (bekerja atas nomor chapter `Double`).
- **User problem solved:** "saya sudah nonton sampai episode 7, dan mau nonton ulang episode 1."
- **Scope / non-goals:** progres episode (ditonton/belum, rewatch, spesial dengan nomor non-integer + tipe: TV/OVA/film/spesial), tanggal tonton. Non-goal: progres menit/detik video (tidak ada pemutar); sinkronisasi tracker otomatis per episode sebelum F12 siap (tahap 2).
- **Domain invariants:** episode ≠ chapter — nomor episode boleh `Double` + `episodeType` + `seasonNumber`; spesial tidak dihitung ke "total episode" untuk persen selesai; tandai ditonton tidak menandai chapter manga apa pun; **ini dependensi paling kritis Stage 2: F14 tidak boleh dimulai sebelum model Episode/Season disepakati** (lihat §5).
- **UI states:** loading / empty (belum ada episode) / populated + filter (belum/ditonton/spesial); dialog tandai; error bila daftar episode gagal dimuat.
- **Persistence changes (diperkirakan):** tabel `anime_episode_progress` (atau kolom di `anime_episode`) + `.sqm`; data `chapter.read` lama dari Anoboy dimigrasikan menjadi progres episode (keputusan Agent 08 — migrasi satu arah, verifikasi jumlah baris; jangan ulangi pola dedup destruktif 17.sqm sebagai aksi produk).
- **Provider/API dependency:** tidak ada (lokal dulu); sinkronisasi ke tracker = F12 tahap 2. **Data katalog episode (bukan progres)** tersedia dari Kitsu `/episodes` (nomor, judul, tanggal tayang, sinopsis — salah satu yang terbaik untuk F14, 04 §4) dan Bangumi `/v0/episodes` (`airdate`, `sort`, tipe SP) — keduanya **needs credentials** (baca tanpa kunci untuk Kitsu; Bangumi baca publik v0 umumnya tanpa token). MAL/AniList hanya angka progres, bukan katalog episode (04 §15).
- **Security/privacy considerations:** lokal saja (tahap 1).
- **Accessibility/localization:** status episode berteks; string ID+EN.
- **Performance constraints:** update progres = 1 baris; jangan refresh seluruh daftar episode saat 1 episode ditandai.
- **Migration/backward compatibility:** migrasi `chapter.read` Anoboy → progres episode; favorit manga-Anoboy lama tetap; rollback = tampilkan episode sebagai chapter (mode lama) — data progres baru tidak dipakai.
- **Unit/integration/UI tests:** episode 12.5/spesial tidak merusak persen selesai; rewatch; migrasi dari `chapter.read` (fixture); filter belum/ditonton/spesial.
- **Acceptance criteria:** (1) tandai episode 7 → persen selesai memakai episode reguler saja; (2) episode spesial bisa ditandai tanpa mengubah persen; (3) rewatch tercatat; (4) data lama Anoboy tidak hilang.
- **Risk and rollback strategy:** risiko: migrasi salah memetakan `read` → ditonton. Rollback: kembalikan tampilan episode sebagai chapter (mode lama).
- **Changelog/documentation:** entri CHANGELOG.

### F15 — Anime Watchlist

- **Feature ID / name:** F15 — Anime Watchlist.
- **Current status:** partial. Watchlist HANYA ADA sebagai favorit manga + status tracker: `Manga.favoriteAt`, kategori manual (F03), status tracker `PLAN_TO_READ`. Tidak ada status `plan_to_watch/watching/paused/completed/dropped` khusus anime, tidak ada layar watchlist anime.
- **Evidence:** `Manga.kt` (`favoriteAt`), `manga.sq#getFavorites`, `MyAnimeListUtils.kt`, status tracker manga.
- **User problem solved:** daftar "mau ditonton / sedang ditonton / selesai" yang terpisah dari pustaka manga.
- **Scope / non-goals:** status tontonan + filter/sort watchlist anime (memakai ulang pola `LibrarySort` + filter TriState). Non-goal: rekomendasi (F17); sinkronisasi status ke tracker sebelum F12.
- **Domain invariants:** status watchlist milik `AnimeSeries`, bukan `Manga`; satu status aktif per judul; status lokal boleh berbeda dari status tracker (tampilkan keduanya, jangan gabung diam-diam); ketergantungan: butuh kontrak domain F11 dulu (Stage 2) — status tidak boleh ditempel pada `Manga`.
- **UI states:** loading / empty (belum ada rencana) / populated + filter status.
- **Persistence changes (diperkirakan):** kolom/tabel status di model anime (`.sqm`, Agent 08); bergantung pada tabel `anime_series` F11.
- **Provider/API dependency:** tidak ada (lokal dulu); sinkronisasi ke tracker OAuth (MAL/Kitsu/dll.) = F12 tahap 2. TVmaze tidak punya watchlist gratis (04 §15).
- **Security/privacy considerations:** lokal saja (tahap 1).
- **Accessibility/localization:** status berteks; string ID+EN.
- **Performance constraints:** query status berindeks.
- **Migration/backward compatibility:** favorit Anoboy lama bisa diimpor sebagai "plan_to_watch" (opsional, dengan konfirmasi pengguna — jangan otomatis).
- **Unit/integration/UI tests:** transisi status; filter per status; impor favorit lama (dengan konfirmasi).
- **Acceptance criteria:** (1) tambah anime ke "Mau Ditonton" → muncul di watchlist, tidak di pustaka manga; (2) ubah ke "Selesai" → filter selesai menampilkannya; (3) status tracker tidak tertimpa.
- **Risk and rollback strategy:** risiko rendah. Rollback: sembunyikan watchlist; favorit tetap.
- **Changelog/documentation:** entri CHANGELOG.

### F16 — Airing Notifications — DITAHAN

- **Feature ID / name:** F16 — Airing Notifications.
- **Current status:** missing. Tidak ada notifikasi tayang. Notifikasi yang ada (`Notifications.kt`): grup `BACKUP_RESTORE / DOWNLOADER / LIBRARY / APK_UPDATES`, channel `COMMON / LIBRARY_PROGRESS / LIBRARY_ERROR / NEW_CHAPTERS / DOWNLOADER_PROGRESS / DOWNLOADER_ERROR` — tidak ada channel airing. 0 hit `airing|Airing` di `app/src/main`.
- **Evidence:** `app/data/notification/Notifications.kt`; `LibraryUpdateWorker` periodik (WorkManager) — polanya bisa dipakai ulang, tapi tidak ada jadwal tayang sebagai input.
- **User problem solved:** diingatkan saat episode anime baru tayang.
- **Scope / non-goals (bila kelak diterima):** opt-in per judul (atau per musim), notifikasi saat episode tayang (berdasar jadwal provider), dedup (1 notifikasi per episode), hormati izin `POST_NOTIFICATIONS` (targetSdk 36). Non-goal: notifikasi chapter manga baru (sudah ada `NEW_CHAPTERS`); pengingat waktu eksak via alarm (butuh izin alarm — hindari).
- **Domain invariants:** notifikasi hanya dari jadwal provider yang segar (tandai basi); jangan notifikasi episode yang sudah ditandai ditonton; opt-in default MATI.
- **UI states:** izin ditolak (jelaskan + arahkan ke pengaturan — state permission denied wajib) / opt-in per judul / daftar jadwal; error jadwal basi.
- **Persistence changes (diperkirakan):** preferensi opt-in per anime + tabel jadwal tayang (dari F13) + `.sqm` bila perlu; channel Android baru (channel immutable — buat ID channel baru, jangan ubah yang lama).
- **Provider/API dependency:** F13 (jadwal tayang Kitsu/Bangumi) + TVmaze `/schedule` — tanpa jadwal yang andal, tidak ada notifikasi yang benar. Kitsu/Bangumi **needs credentials**; TVmaze **approved**. AniList `AiringSchedule` — **restricted, DITAHAN**.
- **Security/privacy considerations:** konten notifikasi = judul + nomor episode saja (jangan bocorkan detail lain di lock screen); opt-in eksplisit; jangan tampilkan judul dewasa bila toggle dewasa mati.
- **Accessibility/localization:** teks notifikasi ID; string ID+EN.
- **Performance constraints:** WorkManager periodik (min. 15 menit); cek jadwal secukupnya, jangan polling tiap menit; dedup via ID episode; WorkManager bisa ditunda OEM (Doze) — dokumentasikan sebagai batasan, bukan janji waktu eksak.
- **Migration/backward compatibility:** aditif; channel baru.
- **Unit/integration/UI tests:** dedup (jadwal sama 2x → 1 notifikasi); izin ditolak → tidak ada notifikasi + state benar; jadwal basi → tidak ada notifikasi; zona waktu.
- **Acceptance criteria (untuk membuka penahanan):** (1) F13/F21 menyediakan jadwal tayang yang andal + penanda kesegaran; (2) opt-in anime X → notifikasi muncul saat episode tayang; (3) episode sudah ditonton → tidak ada notifikasi; (4) izin ditolak → tidak ada notifikasi + penjelasan; (5) tidak ada notifikasi ganda untuk episode yang sama.
- **Risk and rollback strategy:** risiko: jadwal provider salah → notifikasi palsu; WorkManager ditunda OEM (Doze). Rollback: matikan worker airing; notifikasi manga tetap. **Keputusan Stage 1: DITAHAN** — masuk Stage 2 hanya setelah F13/F21 terbukti menyediakan jadwal yang andal dan job berkala + izin notifikasi dirancang (Wave D).
- **Changelog/documentation:** entri CHANGELOG + penjelasan izin (bila kelak diterima).

### F17 — Anime Recommendation Engine

- **Feature ID / name:** F17 — Anime Recommendation Engine.
- **Current status:** missing. 0 hit rekomendasi di kode; tidak ada mesin/skor/fitur apa pun. AniList punya data relasi/rekomendasi di API, tapi `AnilistApi.kt` tidak memanggilnya (hanya `addLibManga/updateLibManga/deleteLibManga/search/findLibManga/getCurrentUser/getMangaDetails`).
- **Evidence:** grep 0 hit rekomendasi di `app/src/main`, `domain/src`, `data/src` (02 F01/F17).
- **User problem solved:** "anime apa yang mirip dengan yang saya tonton?"
- **Scope / non-goals:** rekomendasi dari genre/tag/relasi provider + riwayat tontonan lokal, dengan alasan + opt-out; fallback aturan lokal bila provider tidak ada. Non-goal: ML server-side; rekomendasi video; "Pilihan Editor"/peringkat (tidak ada datanya — DECISIONS.md #18, komponen dihapus dari desain, bukan diisi angka contoh).
- **Domain invariants:** sama seperti F01 + jangan rekomendasikan yang sudah selesai/dropped kecuali diminta; penjelasan wajib (bukan black box); skor rekomendasi bukan data user — boleh dihitung ulang/hilang.
- **UI states:** loading / empty / error / populated + alasan per item.
- **Persistence changes (diperkirakan):** cache rekomendasi + TTL (opsional; boleh tanpa DB dulu — hitung dari `history` + data tontonan lokal).
- **Provider/API dependency:** F11 (katalog) + F01 (sinyal) dulu. Kitsu (kategori/relasi) — **needs credentials**; TMDB `/recommendations` (TV) — **needs credentials**; Jikan `/recommendations` — **restricted**, fallback saja. AniList `relations`/`recommendations` — **restricted, DITAHAN**. Klasifikasi per 04 §15; menunggu verifikasi final Agent 09.
- **Security/privacy considerations:** lokal-first; riwayat tidak dikirim tanpa izin eksplisit; jangan log judul.
- **Accessibility/localization:** alasan berteks; string ID+EN.
- **Performance constraints:** cache; hitung di background (`Dispatchers.IO`); batasi ke pustaka/riwayat (bukan seluruh katalog).
- **Migration/backward compatibility:** aditif; tanpa migrasi bila tanpa tabel baru.
- **Unit/integration/UI tests:** alasan benar untuk input fiktif; fallback tanpa provider; opt-out mematikan section; genre mentah tidak menghasilkan rekomendasi menyesatkan tanpa label.
- **Acceptance criteria:** (1) tiap rekomendasi menampilkan alasan; (2) tanpa provider → rekomendasi lokal tetap ada; (3) opt-out menghilangkan section; (4) tidak ada rekomendasi yang bersumber dari AniList baru.
- **Risk and rollback strategy:** risiko: rekomendasi tidak relevan (genre `List<String>` tidak ternormalisasi — ejaan genre antar sumber berbeda). Rollback: matikan section (feature-flag); hapus cache.
- **Changelog/documentation:** entri CHANGELOG. **Wave E — terakhir di antara fitur accepted tim ini** (setelah F11 + F01 stabil).

### F18 — Anime–Manga Relationship Graph

- **Feature ID / name:** F18 — Anime–Manga Relationship Graph.
- **Current status:** missing. Tidak ada model relasi. Satu-satunya "relasi" yang ada adalah deteksi duplikat manga-manga (`manga.sq#getDuplicateLibraryManga`) dan `Track.remoteId` per tracker. Tidak ada tabel relasi, tipe relasi (adaptasi/sumber/sekuel/prekuel/spin-off), atau UI relasi.
- **Evidence:** grep 0 hit model relasi; `AnilistApi.getMangaDetails` tidak mengambil relasi.
- **User problem solved:** "manga ini diadaptasi dari anime apa / anime ini dari manga apa?" — tanpa menebak dari judul.
- **Scope / non-goals:** tautan antar entri memakai ID provider + tipe relasi + kepercayaan (confidence); tampilkan di detail manga/anime. Non-goal: pencocokan hanya dari judul (**dilarang** TASK_2 — false match); graf visual yang kompleks di v1 (daftar relasi cukup).
- **Domain invariants:** relasi butuh ID provider di kedua sisi; judul-saja bukan bukti; kepercayaan rendah → tampilkan sebagai "kemungkinan", bukan fakta; relasi tidak mengubah data kedua entri. **Dependensi paling kritis Stage 2: butuh tabel mapping external ID dulu** (05 §5.3) — tanpa itu F18 tidak bisa dibangun dengan benar.
- **UI states:** loading / empty (tanpa relasi) / populated + tipe relasi + kepercayaan + sumber (provenance).
- **Persistence changes (diperkirakan):** tabel `media_relation` (from_id, from_type, to_id, to_type, relation_type, provider, confidence) + tabel mapping external ID (provider, external_id, media ref, confidence, provenance, waktu verifikasi) + `.sqm` (Agent 08).
- **Provider/API dependency:** MangaBaka — **approved** (katalog manga) — satu-satunya provider yang mengagregasi + menormalisasi ID lintas provider (AniList/MAL/MangaDex/MangaUpdates/Kitsu/Shikimori) — nilai terbesar untuk F18 (04 §9.1). Kitsu cross-source mapping (sekunder). AniList `relations` + `idMal` — **restricted, DITAHAN**. MAL `related_anime`/`related_manga` — **needs credentials**. Klasifikasi per 04 §15; menunggu verifikasi final Agent 09.
- **Security/privacy considerations:** data publik; tidak ada data pengguna yang dikirim.
- **Accessibility/localization:** tipe relasi berteks; string ID+EN.
- **Performance constraints:** relasi dimuat bersama detail, bukan seluruh graf.
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** relasi dari ID provider; judul sama tapi ID berbeda → TIDAK ditautkan; kepercayaan rendah ditampilkan berbeda; tanpa ID → tidak ada tautan palsu.
- **Acceptance criteria:** (1) detail manga menampilkan adaptasi animenya (bila ada di provider); (2) judul sama tanpa ID sama → tidak ditautkan; (3) relasi tampil dengan tipe + sumber; (4) tidak ada relasi yang bersumber dari AniList baru.
- **Risk and rollback strategy:** risiko: ID provider salah → tautan salah. Rollback: sembunyikan section relasi.
- **Changelog/documentation:** entri CHANGELOG + atribusi provider.

### F19 — Drama Catalog

- **Feature ID / name:** F19 — Drama Catalog.
- **Current status:** partial. Katalog drama BERJALAN lewat satu sumber bawaan yang menyamar sebagai manga, sejajar F11: `JucelebritySource.kt` (WordPress-based, `lang = "id"`) — katalog + detail + daftar episode sebagai `SChapter`; film = 1 entri "Episode 1"; multi-season dikodekan sebagai string nama chapter ("Season S Episode E", `parseEpisodes()` :119-136); `getPageList()` kosong (tidak ada pemutar). Test: `JucelebritySourceTest.kt` (5 `@Test`). Yang hilang: tidak ada model `DramaShow`, filter negara/tipe (Korea/Jepang/China/Thailand), halaman detail drama, provider metadata drama (TMDB/TVmaze = 0 hit di seluruh `.kt`).
- **Evidence:** `app/.../source/bundled/JucelebritySource.kt`, `docs/SCRAPER-PLAN.md` §1.3, `JucelebritySourceTest.kt`.
- **User problem solved:** cari + telusuri drama Asia di dalam app.
- **Scope / non-goals:** katalog + cari + detail (negara, tipe, tahun, episode, status) + daftar episode; metadata dari provider resmi di samping scraper Jucelebrity. Non-goal: pemutar video / streaming; unduh video.
- **Domain invariants:** drama ≠ manga ≠ anime — model `DramaShow` sendiri (Stage 2/3); episode drama memakai nomor + musim + tanggal tayang; film = 1 episode khusus, bukan musim 1; negara/tipe (K/J/C/Thai/dll.) adalah field terstruktur, bukan substring judul.
- **UI states:** loading / empty / error / offline / populated; filter negara/tipe. Tanpa tombol play.
- **Persistence changes (diperkirakan):** tabel baru `drama_show`, `drama_season`, `drama_episode` + `.sqm` (Agent 08); migrasi favorit Jucelebrity lama (sebagai manga) → tautan drama (jangan duplikasi, jangan hapus favorit lama).
- **Provider/API dependency:** TVmaze — **approved** (tanpa auth, tanpa kunci, tanpa signup) — kandidat pertama drama (04 §12 urutan 1). TMDB (TV) — **needs credentials** (kunci API gratis non-komersial + atribusi wajib; komersial butuh perjanjian tertulis) — kandidat kedua. Bangumi subject type 6 (live-action, terutama Mandarin/Jepang) — **needs credentials**, sekunder (bukan katalog drama khusus; tidak ada filter negara drama ala TMDB). Jucelebrity scraper tetap — review legal Agent 09/11 sebelum dipakai sebagai fondasi. Klasifikasi per 04 §0.2/§15; menunggu verifikasi final Agent 09.
- **Security/privacy considerations:** kunci API tidak di-hardcode (TASK_2 guardrail 8); atribusi TMDB wajib (logo + notice "This product uses the TMDB API but is not endorsed or certified by TMDB"); atribusi TVmaze wajib (CC BY-SA 4.0, tautan balik); jangan putar video tak berlisensi.
- **Accessibility/localization:** filter negara berteks; string ID+EN.
- **Performance constraints:** paging + cache + TTL (lihat §4); TVmaze 20 req/10 detik per IP; TMDB ~40 req/detik (angka resmi saat ini — **bukan** 40 req/10 detik dari skill TMDB, yang kedaluwarsa sejak 2019-12-16, 04 §7.1).
- **Migration/backward compatibility:** favorit Jucelebrity lama tetap tampil.
- **Unit/integration/UI tests:** parsing Jucelebrity (5 test yang ada); model drama; migrasi tautan; provider contract test fixture TMDB/TVmaze (tanpa kunci nyata); filter negara/tipe.
- **Acceptance criteria:** (1) cari drama → hasil dengan negara/tipe/tahun; (2) detail drama → daftar episode per musim; (3) ketuk episode tidak memutar video; (4) tanpa kunci TMDB → katalog Jucelebrity + TVmaze tetap jalan (TVmaze tanpa kunci).
- **Risk and rollback strategy:** risiko: Jucelebrity berubah DOM; TMDB butuh kunci + limit; TVmaze tanpa tracking pengguna (Premium berbayar — bukan sesuatu yang dibeli tanpa perintah owner). Rollback: matikan katalog drama baru; Jucelebrity sebagai sumber manga tetap.
- **Changelog/documentation:** entri CHANGELOG + atribusi TMDB/TVmaze/Jucelebrity.

### F20 — Drama Episode Tracker

- **Feature ID / name:** F20 — Drama Episode Tracker.
- **Current status:** partial. Sama seperti F14, untuk drama: episode Jucelebrity menjadi `SChapter` (`parseEpisodes()`, nama "Episode N" / "Season S Episode E") dengan `read/bookmark` sebagai proksi "ditonton". Tidak ada progres episode drama, status musim, atau tanggal tonton.
- **Evidence:** `JucelebritySource.kt:119-136`, `chapter.sq`.
- **User problem solved:** "saya sudah nonton drama ini sampai episode 10 musim 2."
- **Scope / non-goals:** progres per episode + per musim + status show (menonton/selesai/dll.), tanggal tonton, spesial. Non-goal: progres menit video; sinkronisasi tracker drama (tidak ada tracker drama di repo — lihat F23).
- **Domain invariants:** episode drama terikat (show, season, episode); musim tanpa episode = unknown, bukan 0; spesial tidak dihitung ke persen selesai musim; show tidak ditandai selesai bila jumlah episode tidak diketahui. **Bergantung pada model Episode/Season F19/F24 (Stage 2/3), bukan `SChapter`.**
- **UI states:** loading / empty / populated + filter per musim.
- **Persistence changes (diperkirakan):** tabel progres episode drama + `.sqm`; migrasi `chapter.read` Jucelebrity → progres (Agent 08).
- **Provider/API dependency:** tidak ada (lokal dulu); F23 tahap 2. Data katalog episode tersedia dari TVmaze (`/shows/{id}/episodes`, `/seasons/{id}/episodes` — **approved**) dan TMDB (`/tv/{id}/season/{n}` — **needs credentials**) — keduanya local-first; TVmaze Premium TIDAK dipakai untuk sync.
- **Security/privacy considerations:** lokal saja (tahap 1).
- **Accessibility/localization:** status berteks; string ID+EN.
- **Performance constraints:** update 1 baris per episode.
- **Migration/backward compatibility:** migrasi dari `chapter.read` Jucelebrity; favorit lama tetap.
- **Unit/integration/UI tests:** persen per musim; spesial; migrasi; aturan selesai dengan jumlah tak diketahui.
- **Acceptance criteria:** (1) tandai episode S2E10 → persen musim 2 benar; (2) spesial tidak mengubah persen; (3) data lama tidak hilang.
- **Risk and rollback strategy:** risiko: migrasi salah. Rollback: tampilkan episode sebagai chapter (mode lama).
- **Changelog/documentation:** entri CHANGELOG.

### F21 — Drama Release Calendar

- **Feature ID / name:** F21 — Drama Release Calendar.
- **Current status:** missing. Tidak ada kalender drama. Kalender yang ada hanya `UpcomingScreen` manga (`state_chapter_next_update`). 0 hit `drama.*calendar|calendar.*drama|airing.*drama` di kode. TMDB (sumber tanggal tayang TV) = 0 hit.
- **Evidence:** grep 0 hit; `UpcomingScreen.kt` (manga saja).
- **User problem solved:** "episode drama berikutnya tayang kapan?"
- **Scope / non-goals:** kalender episode/musim mendatang (tanggal tayang, zona waktu, indikator kesegaran data, koreksi jadwal), atribusi provider. Non-goal: notifikasi (F16 — dipakai bersama bila jadwal ada, dan F16 saat ini ditahan); kalender anime (F13).
- **Domain invariants:** tanggal dari provider (TMDB/TVmaze), bukan dari `nextUpdate` manga; tanggal tak diketahui = "TBA"; tampilkan kesegaran data (kapan terakhir diambil); tampilkan zona waktu + sumber jadwal secara jujur (TVmaze `/schedule` adalah jadwal broadcast per negara; episode web channel global tidak muncul di `/schedule`, hanya di `/schedule/web` — 04 §8.1).
- **UI states:** loading / empty / error / offline (cache + penanda basi) / populated.
- **Persistence changes (diperkirakan):** cache jadwal (`airing_at` di episode drama) + `.sqm` bila perlu; bergantung pada tabel drama F19.
- **Provider/API dependency:** TVmaze `/schedule`, `/schedule/web`, `/schedule/full` — **approved** (paling lengkap untuk TV; `/schedule/full` cache 24 jam). TMDB `air_date` per episode — **needs credentials**. Bangumi `/calendar` — **needs credentials** (sekunder). **Mana yang punya airdate andal:** TVmaze (`airstamp` ISO + timezone per episode) dan TMDB (`air_date` per episode) — keduanya ada. Klasifikasi per 04 §15; menunggu verifikasi final Agent 09.
- **Security/privacy considerations:** data publik.
- **Accessibility/localization:** tanggal lokal; string ID+EN.
- **Performance constraints:** cache per minggu; jangan fetch tiap buka; TVmaze `/schedule/full` beberapa MB — jangan fetch penuh tiap buka (gunakan `/updates/shows` + `/shows?page=` untuk sinkronisasi inkremental, 04 §8).
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** zona waktu tayang; TBA; data basi ditandai; jadwal berubah/koreksi.
- **Acceptance criteria:** (1) minggu ini menampilkan episode drama yang tayang; (2) TBA tampil bukan tanggal palsu; (3) offline → cache + penanda basi.
- **Risk and rollback strategy:** risiko: jadwal provider berubah/basi. Rollback: sembunyikan kalender drama.
- **Changelog/documentation:** entri CHANGELOG + atribusi.

### F22 — Drama Watchlist

- **Feature ID / name:** F22 — Drama Watchlist.
- **Current status:** partial. Sama seperti F15: hanya favorit manga (`favoriteAt`) + kategori + status tracker manga (`PLAN_TO_READ`). Tidak ada status tontonan drama.
- **Evidence:** `Manga.kt` (`favoriteAt`), status tracker manga.
- **User problem solved:** daftar drama "mau ditonton / sedang ditonton / selesai".
- **Scope / non-goals:** status watchlist drama + filter/sort (pola `LibrarySort`). Non-goal: sinkronisasi tracker (tidak ada tracker drama).
- **Domain invariants:** status milik `DramaShow`; lokal-first; satu status aktif per judul.
- **UI states:** loading / empty / populated + filter status.
- **Persistence changes (diperkirakan):** kolom/tabel status drama (`.sqm`, Agent 08); bergantung pada tabel `drama_show` F19.
- **Provider/API dependency:** tidak ada (lokal dulu). TMDB v4 account lists hanya bila owner menghendaki (04 §15) — bukan gate.
- **Security/privacy considerations:** lokal saja.
- **Accessibility/localization:** status berteks; string ID+EN.
- **Performance constraints:** query berindeks.
- **Migration/backward compatibility:** favorit Jucelebrity lama bisa diimpor (opsional, konfirmasi pengguna).
- **Unit/integration/UI tests:** transisi status; filter.
- **Acceptance criteria:** (1) tambah drama ke "Mau Ditonton" → muncul di watchlist drama, bukan pustaka manga; (2) filter status benar.
- **Risk and rollback strategy:** risiko rendah. Rollback: sembunyikan watchlist.
- **Changelog/documentation:** entri CHANGELOG.

### F23 — Drama Provider Integration

- **Feature ID / name:** F23 — Drama Provider Integration.
- **Current status:** missing. Tidak ada adapter provider drama. Yang ada hanya scraper Jucelebrity (bukan provider API) + 0 hit `tmdb|tvmaze` di seluruh `.kt`. Skill TMDB ADA di workspace (CLI Python, `TMDB_API_KEY`, `search/movie/tv/where/trending/recommend/discover/watchlist`) tapi BUKAN kode aplikasi dan belum diadaptasi.
- **Evidence:** grep 0 hit `tmdb|tvmaze`; skill TMDB `skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-tmdb/SKILL.md`.
- **User problem solved:** metadata drama yang akurat + legal (judul, episode, tanggal tayang, ketersediaan) dari sumber resmi, bukan hanya scraper.
- **Scope / non-goals:** adapter TMDB (TV) dan/atau TVmaze di balik interface provider (typed model, pagination, rate limit, retry berbatas, error ternormalisasi, atribusi, cache — pola skill `api-design`); pisahkan API dari domain. Non-goal: scraping situs yang melarang; bypass kontrol akses; streaming. **Skill TMDB adalah CLI Python untuk riset agen — jangan panggil script Python dari aplikasi; adapter dibangun via `custom_connector_setup` dari docs resmi (04 §0.1).**
- **Domain invariants:** provider = sumber data, bukan sumber kebenaran user; ID eksternal disimpan terpisah dari ID lokal; metadata provider tidak menimpa data user; satu provider dulu (TASK_2 Stage 4) — urutan 04 §12: TVmaze → TMDB.
- **UI states:** loading / error provider (rate limit, kunci salah — berteks jelas, bukan kode HTTP mentah) / empty / populated + atribusi terlihat.
- **Persistence changes (diperkirakan):** tabel ID eksternal + cache metadata + TTL (Agent 08).
- **Provider/API dependency:** TVmaze — **approved** (tanpa auth; satu-satunya provider yang adaptornya bisa dibangun + diuji kontrak tanpa gate owner). TMDB — **needs credentials** (gate: owner membuat akun TMDB + meminta API key; pilih Bearer token v4, jangan letakkan kunci di URL — 04 §7.1). Klasifikasi per 04 §0.2/§12; menunggu verifikasi final Agent 09.
- **Security/privacy considerations:** kunci via BuildConfig/secret, bukan di repo; jangan log kunci/token; cache lokal; User-Agent deskriptif wajib (TVmaze "strongly recommend"; repo sudah mengirim UA Bacabareng di tracker).
- **Accessibility/localization:** error provider berteks jelas; string ID+EN.
- **Performance constraints:** patuhi rate limit resmi (TVmaze 20 req/10 detik; TMDB ~40 req/detik — bukan 40/10 detik); backoff eksponensial + jitter pada 429 dengan `Retry-After` (skill `api-rate-limiting`); cache (lihat §4); jangan biarkan >1 koneksi idle terbuka ke TVmaze (IP bisa di-block — 04 §8).
- **Migration/backward compatibility:** aditif; tanpa provider, Jucelebrity tetap jalan.
- **Unit/integration/UI tests:** contract test dengan fixture (tanpa jaringan, tanpa kunci nyata); rate limit (429 → backoff + retry berbatas); error ternormalisasi (taksonomi error bersama — 04/api-design: 400/401/403/404/409/422/429/5xx dipetakan ke error domain, bukan dilempar mentah); cache TTL; pembatalan request basi.
- **Acceptance criteria:** (1) satu adapter TVmaze TV tervalidasi end-to-end dengan fixture (tanpa kredensial owner); (2) adapter TMDB tervalidasi setelah kunci owner tersedia; (3) rate limit dihormati; (4) atribusi TVmaze + TMDB tampil; (5) kunci tidak ada di repo/APK; (6) docs Kitsu/TMDB dicek ulang dari halaman resmi sebelum adapter dibangun (keterbatasan verifikasi 04 §16).
- **Risk and rollback strategy:** risiko: ToS/lisensi TMDB (komersial butuh perjanjian tertulis), kunci bocor, limit. Rollback: matikan adapter; katalog Jucelebrity tetap.
- **Changelog/documentation:** entri CHANGELOG + atribusi + dokumen provider (04-provider-research.md, Agent 09).

### F24 — Multi-Season Management

- **Feature ID / name:** F24 — Multi-Season Management.
- **Current status:** missing. Musim HANYA ADA sebagai substring nama chapter: `JucelebritySource.parseEpisodes()` membuat `SChapter(name = "Season $season Episode $episode")` — tidak ada entitas musim, grouping, progres per musim, atau aturan selesai per show. 0 hit `class Season|seasonNumber|Season(` di domain/data. Antologi/format non-musim tidak direpresentasikan.
- **Evidence:** `JucelebritySource.kt:119-136`; grep 0 hit entitas Season.
- **User problem solved:** drama dengan banyak musim + spesial + antologi — progres per musim dan aturan "selesai" yang benar.
- **Scope / non-goals:** grouping musim, progres per musim, spesial, antologi, aturan selesai show-level (selesai bila semua musim yang diketahui selesai; jangan tandai selesai bila jumlah episode tak diketahui). Non-goal: musim anime (model Season yang sama bisa dipakai ulang — keputusan Stage 2; jangan putuskan di sini).
- **Domain invariants:** musim = entitas (`seasonNumber`, bisa null untuk antologi/film); episode tanpa musim ≠ musim 1; show selesai ≠ semua episode ditonton bila ada episode yang tak diketahui jumlahnya; musim tanpa episode = unknown, bukan 0.
- **UI states:** loading / empty / populated + pemilih musim + progres per musim.
- **Persistence changes (diperkirakan):** tabel `drama_season` (+ `anime_season` bila diputuskan bersama di Stage 2) + `.sqm` (Agent 08); migrasi parse ulang nama chapter Jucelebrity lama ("Season S Episode E") menjadi musim — satu arah, verifikasi Agent 08.
- **Provider/API dependency:** F19/F23 (data musim dari TMDB `seasons` — **needs credentials** — dan TVmaze `/seasons` + alternate lists — **approved**). TVmaze: spesial default TIDAK termasuk di `/shows/{id}/episodes` (`?specials=1` untuk menyertakan) — adapter wajib menangani ini eksplisit (04 §8).
- **Security/privacy considerations:** lokal saja.
- **Accessibility/localization:** pemilih musim aksesibel; string ID+EN.
- **Performance constraints:** muat musim yang dipilih saja (paging per musim).
- **Migration/backward compatibility:** parse ulang nama chapter lama menjadi musim; rollback = tampilkan daftar episode datar (mode lama).
- **Unit/integration/UI tests:** antologi (tanpa musim); spesial (termasuk/tidak termasuk per provider); aturan selesai dengan jumlah tak diketahui; migrasi nama chapter (fixture "Season S Episode E" → musim + episode).
- **Acceptance criteria:** (1) drama 3 musim menampilkan 3 grup + progres tiap musim; (2) antologi tampil tanpa grup musim palsu; (3) show tidak tertandai selesai bila episode terakhir tak diketahui.
- **Risk and rollback strategy:** risiko: migrasi nama chapter salah parse. Rollback: tampilkan daftar episode datar (mode lama).
- **Changelog/documentation:** entri CHANGELOG.

### F30 — Multi-Provider Availability

- **Feature ID / name:** F30 — Multi-Provider Availability.
- **Current status:** missing. Tidak ada data ketersediaan. 0 hit `availab|streaming.*provider|watch.*provider|where.*watch` di `app/src/main`, `domain/src`, `data/src`. TMDB `where` (streaming availability per region — skill TMDB §2.3) tidak dipakai di kode. Sumber hanya menunjukkan "katalog ada di sumber ini" — bukan ketersediaan legal.
- **Evidence:** grep 0 hit; skill TMDB (`where` + `--region`).
- **User problem solved:** "di layanan legal mana drama/anime ini bisa ditonton di wilayah saya?"
- **Scope / non-goals:** tampilkan info katalog/ketersediaan dari provider bila diizinkan (TMDB watch providers per region), dengan pembedaan JELAS: "metadata ada" ≠ "stream legal tersedia"; jangan pernah menyiratkan stream tersedia kecuali terverifikasi. Non-goal: tautan streaming tanpa verifikasi; bypass region; rekomendasi VPN; menampilkan merek layanan tanpa review legal Agent 11.
- **Domain invariants:** ketersediaan = data provider + region + tanggal ambil (bisa basi); jangan simpan sebagai fakta permanen; tampilkan region yang dipakai; region dari preferensi user (bukan lokasi GPS); jangan kirim lokasi tepat.
- **UI states:** loading / empty (tanpa data wilayah) / error / populated + penanda kesegaran + region; tanpa data → tidak ada klaim ketersediaan (bukan section kosong yang menyesatkan).
- **Persistence changes (diperkirakan):** cache ketersediaan per (media, region) + TTL (Agent 08) — cache saja, bukan fakta; masuk daftar "dapat dibangun ulang dari provider" bila tidak masuk backup.
- **Provider/API dependency:** TMDB `/tv/{id}/watch/providers` (+ `/movie/{id}/watch/providers`) — **needs credentials** (kunci owner; atribusi wajib). TMDB adalah data katalog ketersediaan, **bukan jaminan legal stream tersedia** (04 §7.1 butir 4). JustWatch — **tidak terverifikasi** (disebut di 02 F30 sebagai "verifikasi dulu") — jangan dipakai sebelum Agent 09 memverifikasi docs resmi + ToS-nya. TVmaze tidak memberi data streaming (04 §15). Klasifikasi per 04 §15; menunggu verifikasi final Agent 09. **Gate:** review legal Agent 11 sebelum merek layanan ditampilkan (risiko TINGGI — 02 F30).
- **Security/privacy considerations:** region dari preferensi user, bukan GPS; jangan kirim lokasi tepat ke provider; jangan log region + judul bersamaan bila bisa dihindari.
- **Accessibility/localization:** nama layanan berteks; string ID+EN; region ditampilkan sebagai nama, bukan kode mentah.
- **Performance constraints:** cache + TTL; jangan fetch per buka detail; TMDB ~40 req/detik + backoff 429.
- **Migration/backward compatibility:** aditif.
- **Unit/integration/UI tests:** region berbeda → hasil berbeda; data basi ditandai; tanpa provider → tidak ada klaim; ganti region → hasil berubah; fixture per region.
- **Acceptance criteria:** (1) detail menampilkan layanan + region + tanggal data; (2) teks membedakan "metadata" vs "tersedia"; (3) tanpa data → tidak ada klaim; (4) ganti region → hasil berubah; (5) lolos review Agent 11 sebelum tampil.
- **Risk and rollback strategy:** risiko TINGGI (legal): menyiratkan ketersediaan yang salah / merek dagang. Wajib lolos review Agent 09/11 sebelum tampil. Rollback: sembunyikan section ketersediaan.
- **Changelog/documentation:** entri CHANGELOG + atribusi + catatan legal.

---

## 2. Daftar ACCEPTED / REJECTED / DITAHAN untuk Stage 2–4

### 2.1 ACCEPTED (boleh masuk Stage 2–4, dengan gate per fitur)

| Fitur | Wave | Gate sebelum implementasi | Provider utama |
|---|---|---|---|
| F10 Metadata Enrichment | D | Kontrak provenance + merge rules (Stage 2); MangaBaka/TMDB siap | MangaBaka (approved), TMDB (needs credentials), Kitsu (needs credentials) |
| F11 Anime Catalog | B | Kontrak domain anime (Stage 2); test migrasi (Stage 3); Kitsu docs dicek ulang (Stage 4) | Kitsu, Shikimori/Bangumi sekunder, Jikan fallback saja; AniList ditahan |
| F12 Anime Tracker Hub | B | Aplikasi OAuth BacaBareng sendiri per provider (Stage 4); tabel `anime_track` (Stage 3) | MAL, Kitsu, Shikimori, Bangumi; AniList ditahan |
| F13 Seasonal Anime Calendar | B | Kontrak tanggal tayang (Stage 2); cache jadwal (Stage 3) | Kitsu, MAL seasonal, Bangumi `/calendar`; AniList ditahan |
| F14 Episode Tracking | B | Model Episode/Season (Stage 2) — **gate paling kritis** | Lokal dulu; Kitsu/Bangumi untuk katalog episode |
| F15 Anime Watchlist | B | Tabel `anime_series` F11 (Stage 3) | Lokal dulu; sync = F12 tahap 2 |
| F17 Anime Recommendation Engine | E | F11 + F01 stabil; sinyal genre ternormalisasi | Kitsu, TMDB; AniList ditahan |
| F18 Anime–Manga Relationship Graph | D | Tabel mapping external ID (Stage 2/3) — **gate paling kritis** | MangaBaka (approved), Kitsu; AniList ditahan |
| F19 Drama Catalog | C | Kontrak domain drama (Stage 2); test migrasi (Stage 3) | TVmaze (approved, pertama), TMDB (kedua) |
| F20 Drama Episode Tracker | C | Model Episode/Season drama (Stage 2/3) | Lokal dulu; TVmaze/TMDB katalog episode |
| F21 Drama Release Calendar | C | Cache jadwal + penanda kesegaran (Stage 3) | TVmaze `/schedule`, TMDB `air_date` |
| F22 Drama Watchlist | C | Tabel `drama_show` F19 (Stage 3) | Lokal dulu |
| F23 Drama Provider Integration | D | Urutan satu provider dulu: TVmaze → TMDB (Stage 4) | TVmaze (approved), TMDB (needs credentials) |
| F24 Multi-Season Management | C | Entitas Season (Stage 2/3) | TVmaze `/seasons`, TMDB seasons |
| F30 Multi-Provider Availability | D | Review legal Agent 11 (gate); kunci TMDB owner | TMDB `/watch/providers`; JustWatch belum terverifikasi |

### 2.2 DITAHAN

| Fitur / bagian | Alasan satu baris | Syarat membuka |
|---|---|---|
| F16 Airing Notifications | Butuh jadwal tayang andal (F13/F21) + job berkala + izin `POST_NOTIFICATIONS` | F13/F21 terbukti menyediakan jadwal + penanda kesegaran; desain job + izin selesai |
| AniList (katalog/tracking baru di F11/F12/F13/F17/F18) | ToS resmi melarang pemakaian di layanan list/tracker anime-manga pesaing; BacaBareng adalah layanan itu | Izin tertulis dari AniList (`contact@anilist.co`, oleh owner) atau keputusan owner mencoret AniList |
| Jikan sebagai jalur utama | Scraping MAL, read-only, tanpa auth, tanpa SLA; outage tercatat 2026-10-24 | Hanya fallback metadata read-only bila disetujui Agent 11; tidak pernah sumber tunggal, tidak pernah untuk tracking |
| F07 Reading Progress Sync (ketergantungan) | Tanpa backend — bukan fitur tim ini; Firebase BacaBareng belum ada (proyek yang dites adalah Yumi `yumi-8cca2`, database Firestore default belum ada) | Keputusan backend owner; F12/F15/F22 dirancang local-first agar tidak diblokir F07 |

### 2.3 REJECTED

| Yang ditolak | Alasan satu baris |
|---|---|
| Pemutar video / streaming / unduh video di fitur mana pun (F11/F14/F19/F20/dll.) | Di luar scope DECISIONS.md #19 + TASK_2 guardrail 6; katalog/metadata saja |
| mal-lookup sebagai provider (fitur mana pun) | Sudah ditolak Stage 0 — bypass API resmi MAL via endpoint internal tanpa otorisasi |
| Scraping situs yang melarang / bypass kontrol akses / bypass DRM / paywall bypass | Dilarang TASK_2 guardrail 6–7 dan perjanjian provider |
| "Pilihan Editor" / peringkat teratas / rating bintang / jumlah pembaca tanpa data | Tidak ada datanya (DECISIONS.md #18) — komponen dihapus, bukan diisi angka contoh |
| Menandai show selesai bila jumlah episode tidak diketahui (F14/F20/F24) | Invariant domain — dilarang sebagai perilaku, bukan sekadar "belum didukung" |

---

## 3. Ketergantungan antar-fitur (catatan Stage 1, bukan desain)

Tidak ada fitur di bawah ini yang boleh melewati dependensinya di Stage 2:

- **F11/F19 butuh kontrak domain dulu.** Tanpa model `AnimeSeries/Season/Episode`, `DramaShow/Season/Episode`, `MediaId` bersama, dan merge rules (Stage 2), F11/F19 akan menempel pada `SChapter` dan mengulangi kesalahan Anoboy/Jucelebrity. Ini dependensi Stage 2, bukan Stage 4.
- **F14/F20 butuh model Episode/Season (bukan SChapter).** Progres episode, spesial, rewatch, dan persen selesai hanya benar di atas model Episode/Season. Migrasi `chapter.read` → progres episode adalah pekerjaan Stage 3 dengan fixture, bukan konversi label di UI.
- **F13/F21 butuh data airdate yang andal.** Provider yang **punya** tanggal tayang per episode: Kitsu (`/episodes` — nomor, judul, tanggal tayang, sinopsis), Bangumi (`/v0/episodes` — `airdate`, `sort`, tipe SP), TVmaze (`airstamp` ISO + timezone per episode), TMDB (`air_date` per episode). Provider yang **tidak punya**: MAL (hanya `num_episodes` + musim tayang + `broadcast` hari/jam — tidak ada tanggal tayang per episode), Jikan (jumlah episode + data musim saja). AniList punya `AiringSchedule` — **ditahan**. Konsekuensi: F13 tidak boleh mengandalkan MAL saja untuk tanggal per episode; F21 tidak boleh mengandalkan Jucelebrity/`nextUpdate` manga.
- **F18 butuh ID lintas provider (MangaBaka).** MangaBaka adalah satu-satunya provider yang mengagregasi + menormalisasi ID lintas provider (AniList/MAL/MangaDex/MangaUpdates/Kitsu/Shikimori). Tanpa tabel mapping external ID (Stage 2/3), F18 hanya bisa title-matching — yang dilarang. Kitsu cross-source mapping adalah sumber kedua.
- **F30 butuh TMDB watch/providers + pembedaan metadata vs legal availability.** TMDB memberi penyedia streaming per region, tetapi itu data katalog ketersediaan, bukan jaminan legal stream tersedia. Review legal Agent 11 adalah gate sebelum merek layanan ditampilkan; JustWatch belum terverifikasi dan tidak boleh dipakai sebelum Agent 09 memverifikasi docs resmi + ToS-nya.

---

## 4. Per provider (approved / needs-credentials): ownership, atribusi, TTL, rate limit, consent

Sumber angka: `04-provider-research.md` (Agent 09, docs resmi, dicek 2026-12-06). Bila Agent 09 mengubah angka/klasifikasi di matriks final Stage 1, matriks final yang berlaku — bagian ini menunggu verifikasi final Agent 09. Pola adapter umum (semua provider): typed model, pagination (cursor bila tersedia — skill `api-design`), error ternormalisasi (taksonomi bersama, bukan kode HTTP mentah), pembatalan request basi, `429` + `Retry-After` dihormati dengan backoff eksponensial + jitter (skill `api-rate-limiting`), User-Agent deskriptif `Bacabareng v… (com.bacabareng.app)`.

### 4.1 TVmaze — approved

- **Klasifikasi:** approved (04 §0.2, §8). Tanpa auth, tanpa kunci, tanpa signup (API publik).
- **Data ownership:** data show/episode/jadwal adalah data TVmaze (CC BY-SA 4.0 — boleh untuk tujuan apa pun termasuk komersial, selama TVmaze dikreditkan + ShareAlike dipenuhi). Data pengguna (progres tontonan, watchlist) **tidak** dimiliki/disimpan TVmaze — tracking di atas TVmaze local-first; sinkronisasi akun TVmaze butuh Premium berbayar per pengguna dan **bukan** sesuatu yang dibeli/diintegrasikan tanpa perintah owner (04 R10).
- **Atribusi yang wajib tampil:** kredit TVmaze sebagai sumber (tautan balik dari dalam aplikasi — mis. di layar Tentang + di tempat data TVmaze ditampilkan).
- **Cache TTL (resmi):** semua output di-cache load balancer **60 menit** (perubahan situs butuh ≤1 jam tampil di API); `/schedule/full` **24 jam**; `/shows` index **24 jam**. Gambar aman di-cache tanpa batas (bila gambar utama berubah, URL-nya berubah). Desain sinkronisasi: `/updates/shows?since=day|week|month` + `/shows?page=` (maks. 250/halaman) — jangan fetch `/schedule/full` (beberapa MB) tiap buka.
- **Rate limit + strategi backoff (resmi):** **20 req/10 detik per IP**; pelanggaran → `429`; backoff beberapa detik lalu retry. Jangan biarkan >1 koneksi idle terbuka (IP bisa di-block); tutup koneksi / reuse / HTTP2 multiplexing. Backoff: hormati `Retry-After` bila ada; bila tidak, backoff eksponensial + jitter, maks. percobaan berbatas (bukan retry tanpa batas); 429 tidak boleh diterjemahkan sebagai 500/503.
- **User consent yang dibutuhkan:** tidak ada (data publik, tanpa akun). Consent yang **tidak** boleh diasumsikan: sinkronisasi akun TVmaze (Premium) — butuh perintah owner + persetujuan pengguna terpisah.

### 4.2 TMDB — needs credentials

- **Klasifikasi:** needs credentials (04 §0.2, §7). Akun TMDB wajib; setujui terms sebelum kunci diterbitkan. Dua kredensial aplikasi: API Key v3 (32 karakter hex, `?api_key=`) atau API Read Access Token v4 (JWT, header `Authorization: Bearer`) — **Bearer adalah metode yang direkomendasikan docs** (jangan letakkan kunci di URL karena URL tercatat di log).
- **Data ownership:** data film/TV adalah data TMDB (kontribusi komunitas; foto/poster milik pemegang hak — TMDB hanya meng-host). Data pengguna (list/favorit/rating/watchlist akun TMDB) butuh v4 + sesi pengguna — di luar scope Stage 1 ini kecuali owner menghendaki. Data progres/watchlist lokal BacaBareng tetap milik pengguna di perangkat.
- **Atribusi yang wajib tampil:** logo TMDB + pemberitahuan *"This product uses the TMDB API but is not endorsed or certified by TMDB"* (logo harus kurang menonjol dari branding sendiri; logo tidak boleh diwarnai ulang/diregang/dibalik/diputar). Gambar memakai ukuran resmi via `/configuration`.
- **Cache TTL (resmi):** **dilarang menyimpan data TMDB lebih dari 6 bulan** — rencanakan refresh/penyingkiran cache. Tidak ada SLA — bangun timeout + retry + degradasi elegan (tampilkan cache + label kesegaran).
- **Rate limit + strategi backoff (resmi):** halaman resmi `developer.themoviedb.org/docs/rate-limiting` (diperbarui 2025-10-20): limit lama **40 req/10 detik dinonaktifkan 2019-12-16**; batas atas saat ini **~40 req/detik** (lunak, bisa berubah sewaktu-waktu). **Koreksi terhadap skill TMDB:** skill menulis "40 requests per 10 seconds (free tier)" — angka itu kedaluwarsa; adapter Stage 4 wajib memakai angka resmi saat ini + backoff pada 429. Tidak ada kuota harian tetap; tidak ada SLA.
- **User consent yang dibutuhkan:** tidak ada untuk baca katalog dengan kunci aplikasi. Fitur akun TMDB (list/favorit/rating) butuh login pengguna TMDB terpisah (di luar scope ini). Komersial = "primary purpose is to create revenue" → wajib perjanjian tertulis dengan tim sales — status monetisasi BacaBareng adalah keputusan owner (00 §8 butir 4).

### 4.3 MangaBaka — approved (katalog manga) / needs credentials (sinkronisasi library)

- **Klasifikasi:** approved untuk katalog manga; needs credentials untuk sinkronisasi library (04 §0.2, §9). OAuth2 dengan scope (`library.read` dll.) + personal access token via header `x-api-key: mb-…`.
- **Data ownership:** data orisinal MangaBaka: **CC BY-NC-SA 4.0** — gratis personal/non-komersial dengan atribusi; komersial → lihat pricing (pay-what-you-want via OpenCollective). **Data pihak ketiga (AniList, MAL, MangaDex, dll.) tetap di bawah ToS masing-masing provider** — wajib diikuti saat dipakai. Data library pengguna adalah data pengguna (sinkronisasi via feed perubahan berbasis cursor — baca sekali, simpan cursor, lalu hanya yang berubah).
- **Atribusi yang wajib tampil:** kredit MangaBaka DAN provider asal data — tautan di footer/README/About, atau tautan ke series di MangaBaka di samping data sendiri.
- **Cache TTL (resmi):** hanya respons 200 dari GET tanpa auth yang di-cache CDN; `/my` + tulis tidak pernah di-cache. Masa cache per endpoint dinyatakan di referensi API; CDN boleh menyajikan salinan hingga 60 detik lewat kedaluwarsa. Untuk seluruh katalog: unduh data dumps, jangan crawl API. Sinkronisasi library: poll latar belakang **maks. tiap 15 menit**; satu sync per pengguna dalam satu waktu. **Peringatan operasional:** cursor library yang diterbitkan sebelum akhir November 2026 berhenti berfungsi **2026-12-26 00:00 UTC** (jawab 400) — poll/bootstrap ulang sebelum tanggal itu (milik Agent 08/04 di Stage 4).
- **Rate limit + strategi backoff (resmi):** Search (`GET /v1/series/search`, `/v2/series/search`) **30 req/menit, burst 5**; Default (semua yang lain, termasuk `/my`) **180 req/menit, burst 5**; per IP klien (IPv6 per prefix /64); budget per jenis; **cache CDN HIT tidak dihitung** (header `cf-cache-status: HIT`); `429` + `Retry-After: 10`. Data dumps + RSS tidak di-rate-limit. Backoff: hormati `Retry-After: 10`; jangan pakai search untuk bulk (paling ketat).
- **User consent yang dibutuhkan:** baca publik tanpa consent khusus. Sinkronisasi library butuh akun MangaBaka + OAuth/token milik pengguna (scope `library.read` dkk.) dengan persetujuan eksplisit; token milik pengguna, bukan kunci global.

### 4.4 Kitsu — needs credentials

- **Klasifikasi:** needs credentials (04 §0.2, §4). Baca katalog tanpa kunci; tracking butuh OAuth2 (daftarkan aplikasi di `kitsu.io/settings/apps` → client id/secret, authorization code flow).
- **Data ownership:** data anime/manga/episode adalah data Kitsu; data library pengguna adalah data pengguna (OAuth). Ada peta lintas provider (anilist/mal/anidb/kitsu/thetvdb) di ekosistem Kitsu — berguna untuk F18.
- **Atribusi yang wajib tampil:** tidak ada keharusan atribusi API yang dinyatakan di docs → **tidak terverifikasi** (praktik wajar: tautkan kembali ke Kitsu). Stage 4 wajib cek ulang sebelum tampil.
- **Cache TTL:** tidak ada TTL resmi yang dipublikasikan → **tidak ada TTL resmi — usulan: cache katalog 24 jam + jadwal tayang 6 jam**, dengan alasan: data anime berubah lambat, tetapi tanggal tayang bisa berubah mendekati hari tayang; cache hanya untuk tampilan, jangan crawl seluruh katalog (page maks. 20 membuat hoarding mahal — dan dilarang secara umum).
- **Rate limit + strategi backoff:** **tidak dipublikasikan di docs resmi** (tidak ada angka limit, tidak ada header rate-limit). Estimasi pihak ketiga bervariasi (60 req/menit; "beberapa ratus req/jam") — **semuanya tidak terverifikasi resmi, jangan dijadikan SLA**. Praktik: fair use, cache agresif, hormati 429 dengan backoff eksponensial + jitter, jeda antar request; asumsikan paling ketat sampai Stage 4 mengukur dari perilaku nyata.
- **User consent yang dibutuhkan:** baca katalog tanpa consent. Tracking butuh login OAuth Kitsu pengguna + aplikasi OAuth BacaBareng sendiri (jangan pakai client ID upstream).
- **Catatan verifikasi:** docs Apiary Kitsu gagal di-fetch Agent 09 (HTTP 502, 3 percobaan) — fakta dikutip dari mirror + arsip referensi. **Stage 4 wajib fetch ulang docs Kitsu sebelum membangun adapter** dan mengoreksi dokumen ini bila ada perbedaan. Repo saat ini memakai **GraphQL Kitsu** (`https://kitsu.app/api/graphql`) — GraphQL itu **tidak terdokumentasi publik** di docs resmi yang diverifikasi; Stage 4 harus memutuskan: tetap di GraphQL atau pindah ke JSON:API edge (`https://kitsu.app/api/edge`) yang terdokumentasi (keputusan Agent 01/03 + koordinator).

### 4.5 Shikimori — needs credentials

- **Klasifikasi:** needs credentials (04 §0.2, §5). OAuth2 saja (metode auth lain deprecated dan dihapus setelah 2018-07-01). Scope antara lain `user_rates` (ubah list anime/manga). Baca publik umumnya tanpa auth.
- **Data ownership:** data anime/manga/ranobe adalah data Shikimori (komunitas berbahasa Rusia; ID beraroma MAL dicantumkan sebagai tautan eksternal). Data `user_rates` pengguna adalah data pengguna (OAuth).
- **Atribusi yang wajib tampil:** tidak ada keharusan atribusi yang dinyatakan di docs → **tidak terverifikasi**; Stage 4 cek ulang.
- **Cache TTL:** tidak ada TTL resmi → **tidak ada TTL resmi — usulan: cache katalog 24 jam**, dengan alasan: data anime berubah lambat; cache hanya untuk tampilan, bukan salinan katalog permanen.
- **Rate limit + strategi backoff (resmi):** **5 req/detik dan 90 req/menit** (bagian "Restrictions" di docs resmi, diverifikasi langsung). Backoff eksponensial + jitter pada 429; jangan burst di atas 5/detik.
- **User consent yang dibutuhkan:** tracking butuh login OAuth Shikimori + aplikasi OAuth BacaBareng sendiri. **User-Agent wajib berisi nama aplikasi OAuth yang didaftarkan** — repo sudah mengirim `User-Agent: Bacabareng v… (com.bacabareng.app)` di `ShikimoriInterceptor.kt:44`, tetapi nama aplikasi OAuth yang didaftarkan harus cocok; IP bisa di-ban bila UA salah/hilang ("Don't mimic a browser"). Prioritas Shikimori untuk katalog **lebih rendah** daripada Kitsu/TMDB/TVmaze (basis data Rusia-sentris, ketentuan komersial tidak terverifikasi) — dipertahankan sebagai tracker yang sudah ada (F12), bukan sumber katalog utama (F11).

### 4.6 Bangumi — needs credentials

- **Klasifikasi:** needs credentials (04 §0.2, §6). OAuth2 Authorization Code grant (v0 wajib untuk data pengguna + tulis); code berlaku 60 detik; v0 **tidak mengizinkan token via query string — wajib header `Authorization: Bearer`**. Baca publik v0 umumnya tanpa token; legacy sebagian tanpa auth.
- **Data ownership:** data subject/episode/collection adalah data Bangumi (komunitas berbahasa Mandarin). Data collection pengguna adalah data pengguna (OAuth).
- **Atribusi yang wajib tampil:** tidak ada keharusan atribusi yang dinyatakan → **tidak terverifikasi**; Stage 4 cek ulang.
- **Cache TTL:** tidak ada TTL resmi → **tidak ada TTL resmi — usulan: cache katalog 24 jam + kalender mingguan 6 jam**, dengan alasan: `/calendar` adalah jadwal tayang mingguan yang berubah mendekati hari tayang; cache hanya untuk tampilan.
- **Rate limit + strategi backoff:** angka **tidak dipublikasikan di docs resmi** → tidak terverifikasi. Yang terverifikasi: server menegakkan rate limiting (Redis-backed) + validasi User-Agent; HTTP `429` ada. Praktik komunitas (jeda ~200 ms antar request, konkurensi ≤6) — **jangan dijadikan SLA**. Backoff eksponensial + jitter pada 429; hormati `Retry-After` bila ada.
- **User consent yang dibutuhkan:** tracking butuh login OAuth Bangumi + aplikasi OAuth BacaBareng sendiri. **User-Agent wajib dan spesifik** (docs resmi: jangan memakai UA seperti `database`, `Bangumi/1.0`, `Bangumi/1.3.13.0`; semua klien non-browser wajib mengirim UA berformat yang memuat identitas developer + aplikasi). Repo sudah mengirim UA Bacabareng di `BangumiInterceptor.kt:32` — Stage 4 wajib memastikan formatnya memenuhi panduan resmi.

### 4.7 MyAnimeList (MAL) — needs credentials

- **Klasifikasi:** needs credentials (04 §0.2, §2). API resmi REST v2 (masih berlabel **beta**). Dua mode: (a) baca publik: header `X-MAL-CLIENT-ID` dengan Client ID aplikasi (tanpa OAuth); (b) data/aksi pengguna: OAuth2 Authorization Code + PKCE (hanya metode `plain` yang didukung), scope `write:users`.
- **Data ownership:** data anime/manga adalah data MAL (perjanjian MAL mengikat — API License and Developer Agreement, terakhir diubah 2019-08-08). **Dilarang menyimpan/memproses data pribadi pengguna MAL di sisi server** (§3(c)); sisi klien hanya selama wajar untuk fungsi aplikasi. Bila konten MAL dihapus/ditangguhkan, wajib dihapus/diubah **dalam 24 jam** setelah permintaan (§3(e)). Jangan mengubah data MAL tanpa otorisasi tertulis (§3(a)(xii)).
- **Atribusi yang wajib tampil:** boleh memakai Company Marks **hanya untuk mengatribusikan MAL sebagai sumber** (mis. "authorized by MyAnimeList"); dilarang meniru UX MAL atau menimbulkan kebingungan seolah aplikasi adalah produk MAL.
- **Cache TTL:** tidak ada TTL resmi yang dipublikasikan → **tidak ada TTL resmi — usulan: cache katalog 24 jam + status list pengguna tidak di-cache lebih dari 1 jam**, dengan alasan: data katalog berubah lambat, tetapi status list pengguna adalah data pengguna yang harus segar; dan kewajiban hapus-dalam-24-jam (§3(e)) menuntut cache yang bisa disingkirkan cepat.
- **Rate limit + strategi backoff:** **tidak dipublikasikan di docs resmi** (docs hanya menyebut `403 Forbidden` = "DoS detected etc."). Angka yang beredar (1000 req/jam; ≤1 req/detik) berasal dari komunitas/blog — **tidak terverifikasi resmi, jangan dijadikan SLA**. Praktik aman: cache agresif + backoff pada 429/403 dengan jeda eksponensial + jitter; asumsikan paling ketat.
- **User consent yang dibutuhkan:** baca publik butuh Client ID aplikasi (bukan consent pengguna). Aksi pengguna butuh login OAuth MAL (framework OAuth MAL — jangan buat form login sendiri / jangan minta password pengguna, §3(d)). **Client ID adalah "security key" — dilarang dibagikan ke pihak ketiga** (perjanjian §2(a)); repo saat ini menanam Client ID upstream Mihon — Stage 4 **wajib** mendaftarkan aplikasi BacaBareng sendiri di `myanimelist.net/apiconfig` dan menyimpan Client ID + Client Secret lewat secure storage/BuildConfig secret, bukan hardcode. Wajib memberitahu MAL saat rilis + saat upgrade besar; MAL berhak me-review aplikasi dan menolaknya (§4(b)) — kewajiban owner, bukan agen.
- **Batas airdate:** MAL hanya memberi `num_episodes` + musim tayang + `broadcast` (hari/jam) — **tidak ada daftar episode per episode, tanggal tayang per episode, atau nomor episode spesial** (04 §2). Untuk F14/F13, MAL hanya memberi angka progres/musim, bukan katalog episode.

### 4.8 Provider restricted — dicatat, bukan dipakai sebagai fondasi

- **AniList (GraphQL) — restricted, DITAHAN.** Rate limit 90 req/menit normal, saat ini **degraded 30 req/menit** (banner docs; permintaan kenaikan limit saat ini tidak diterima). Tidak ada TTL cache resmi → tidak terverifikasi; dilarang memakai API sebagai layanan backup/penyimpanan data; hoarding dilarang. Komersial >$150/bulan butuh lisensi. ToS butir 5 (update 2026-08-18) melarang pemakaian di layanan list/tracker anime-manga pesaing — untuk **semua data** (pengguna + media). Tracker AniList yang sudah ada di repo adalah fakta yang sudah berjalan, bukan persetujuan untuk memperluas pemakaian. Jalur yang mungkin (bukan janji): izin tertulis via `contact@anilist.co` oleh owner; agen dilarang menghubungi provider.
- **Jikan v4 — restricted, fallback saja.** Scraping MAL, read-only, tanpa auth; **3 req/detik, 60 req/menit**, harian unlimited; semua respons di-cache Jikan selama **24 jam** (server-side). Tidak ada endpoint terautentikasi — tidak bisa update list. Tidak ada ketentuan komersial yang dipublikasikan → tidak terverifikasi. Risiko reliabilitas nyata (outage 2026-10-24). Hanya fallback metadata read-only bila disetujui Agent 11; tidak pernah untuk tracking; tidak pernah sebagai satu-satunya sumber katalog (F11).
- **mal-lookup — REJECTED.** Endpoint internal MAL (`load.json`, `prefix.json`) tanpa otorisasi — bypass API resmi, melanggar perjanjian MAL §3(a)(iv)/(x) dan guardrail TASK_2. Jangan dipakai, jangan dibangun adapter darinya, jangan dipakai bahkan untuk riset lanjutan. Syarat pembukaan kembali: hanya Agent 11 dengan izin tertulis MAL atau kesimpulan legal yang didokumentasikan.

---

## 5. Dependensi antar-fitur untuk Stage 2 (tiga paling kritis + sisanya)

### 5.1 Tiga dependensi paling kritis untuk Stage 2

1. **Kontrak domain anime/drama + `MediaId` bersama + merge rules — sebelum F11/F19/F14/F20 apa pun.** Tanpa model `AnimeSeries/Season/Episode` dan `DramaShow/Season/Episode` yang disepakati Stage 2, setiap fitur anime/drama menempel pada `SChapter` dan mengulangi kesalahan Anoboy/Jucelebrity — yang saat ini "berjalan" justru karena tidak ada yang memeriksa semantiknya (02 Penutup butir 1). Termasuk di dalamnya: identitas kanonik karya, tabel mapping external ID (prasyarat F18), normalisasi judul (prasyarat F09/F26 lintas media), dan penomoran episode yang tahan terhadap provider yang tidak sepakat (AniList vs TMDB vs TVmaze bisa berbeda — 05 §5.3 butir 5). **Blokir:** F11, F14, F15, F19, F20, F22, F24.
2. **Test migrasi SQLDelight — sebelum tabel anime/drama pertama dibuat.** 0 test migrasi skema di repo; rantai 1–20.sqm (1.274 baris) hanya dijaga `verifySqlDelightMigration` di CI, yang memeriksa konsistensi skema, bukan kebenaran isi hasil migrasi (05 §3.2). Migrasi 17.sqm (617 baris, dedup + hapus orphan) dan 19.sqm (rebuild tabel) adalah yang paling berisiko. Gate Stage 3 (00 §3.1): test migrasi harus dibangun SEBELUM tabel anime/drama pertama dibuat — termasuk test rantai ujung-ke-ujung v1→v20, test tiap `.sqm` baru dengan fixture kasus tepi (nilai `0` vs NULL, `favorite_at = 0`, duplikat, orphan, view yang di-recreate), dan test backup round-trip `.tachibk` (05 §7). **Blokir:** semua `.sqm` baru (F11/F14/F15/F19/F20/F22/F24 dan tabel relasi F18).
3. **Aplikasi OAuth BacaBareng sendiri + kunci TMDB owner — sebelum adapter tracker/katalog berbayar-kredensial.** Enam tracker OAuth memakai Client ID milik Mihon (04 §11; perjanjian MAL secara eksplisit melarang berbagi Client ID — 04 R2); SEC-01 dibiarkan oleh keputusan owner dan bukan urusan Stage 1, tetapi **perluasan tracker apa pun** (F12) dan **adapter TMDB** (F19/F23/F30) tidak boleh dimulai sebelum aplikasi OAuth BacaBareng terdaftar per provider + kunci TMDB owner tersedia. Yang bisa jalan tanpa gate ini: TVmaze (approved, tanpa kunci) dan pekerjaan lokal-first (F14/F15/F20/F22). **Blokir:** F12 (perluasan tracker), F23-adapter-TMDB, F30; **tidak memblokir:** F23-adapter-TVmaze, F14/F15/F20/F22 lokal-first.

### 5.2 Dependensi lainnya (urutan Stage 2–4)

| Dari | Ke | Catatan |
|---|---|---|
| F11 | F13, F15, F17 | Kalender musim, watchlist, dan rekomendasi butuh katalog + model anime |
| F19 | F20, F21, F22, F24 | Episode tracker, kalender rilis, watchlist, dan multi-season butuh katalog + model drama |
| F14 | F12 (tahap 2) | Sinkronisasi progres episode ke tracker hanya setelah hub tracker siap; tahap 1 lokal dulu |
| F13/F21 | F16 | Notifikasi tayang butuh jadwal yang andal + penanda kesegaran (F16 ditahan sampai ini ada) |
| F18 | F27 (di luar tim ini) | Rekomendasi lintas media butuh relasi eksplisit + ID lintas provider |
| F23 (TVmaze) | F19/F20/F21/F24 | Adapter TVmaze adalah fondasi drama; TMDB menyusul setelah kunci owner |
| F10 | F01/F17 (di luar tim ini) | Rekomendasi butuh metadata genre/tag yang konsisten |
| F07 (ditahan) | F12/F15/F22 (sync antar-perangkat) | Sync antar-perangkat adalah Wave D terpisah; fitur tim ini dirancang local-first agar tidak diblokir |
| Stage 2 (kontrak) | Stage 3 (persistensi) | Tidak ada tabel baru sebelum model + `MediaId` + merge rules disepakati (00 §4 aturan 2) |
| Stage 3 (persistensi) | Stage 4 (adapter) | Adapter provider butuh tabel cache/ID eksternal yang sudah ada; satu provider dulu (TVmaze → TMDB → MangaBaka v2 → tracker OAuth) |

---

## 6. Keputusan owner yang masih dibutuhkan

(Dari 00-executive-plan §8, yang relevan dengan tim ini; SEC-01 sudah diputuskan DIBIARKAN dan tidak diulang sebagai pertanyaan.)

1. **AniList:** minta izin tertulis ke `contact@anilist.co` (oleh owner; agen dilarang menghubungi provider), atau coret AniList dari katalog/tracking baru dan biarkan tracker lama apa adanya? — **Blokir Stage 4 untuk AniList** (F11/F12/F13/F17/F18) sampai diputuskan.
2. **Aplikasi OAuth BacaBareng sendiri** untuk MAL, Kitsu, Shikimori, Bangumi, MangaBaka (ganti Client ID Mihon)? — **Blokir perluasan tracker F12** sampai terdaftar; tanpa ini Stage 4 dimulai dari TVmaze/TMDB saja.
3. **Akun + API key TMDB** disiapkan owner? (gratis, non-komersial; Settings → API → terima terms.) — **Gate urutan 2** (F19/F23/F30-adapter-TMDB).
4. **Status monetisasi aplikasi** (tetap tanpa monetisasi, atau kelak dimonetisasi)? — Menentukan batas lisensi MangaBaka (CC BY-NC-SA 4.0, non-komersial), TMDB (non-komersial), MAL (izin tertulis komersial), AniList (<$150/bulan gratis).
5. **F16 (notifikasi tayang):** apakah job berkala + izin notifikasi dirancang setelah F13/F21 stabil, atau F16 tetap ditahan lebih lama? — Menentukan Wave D.
6. **Kitsu GraphQL vs JSON:API:** apakah adapter Kitsu Stage 4 memakai JSON:API edge yang terdokumentasi (disarankan 04 §4.1) atau mempertahankan GraphQL yang dipakai repo (tidak terdokumentasi publik)? — Keputusan Agent 01/03 + koordinator; perlu fetch ulang docs Kitsu (Apiary gagal 502).
7. **F07 backend sync:** Firebase baru untuk BacaBareng, atau F07 ditunda permanen? — Bukan fitur tim ini, tetapi memengaruhi apakah F12/F15/F22 kelak mendapat sync antar-perangkat; sampai diputuskan, fitur tim ini local-first.

---

## 7. Batasan, yang tidak diklaim, dan verifikasi akhir

- **Tidak ada klaim test lolos:** tidak ada `./gradlew` yang dijalankan (DECISIONS.md #20); semua "test yang dibutuhkan" di §1 adalah rencana test Stage 3/4/6–8, bukan hasil eksekusi.
- **Tidak ada klaim API dari blog pihak ketiga:** angka limit MAL (1000 req/jam; ≤1 req/detik), Kitsu (60 req/menit), Bangumi (jeda ~200 ms, konkurensi ≤6), dan harga komersial TMDB ($149/bulan, forum) semuanya ditandai "tidak terverifikasi resmi" dan tidak dijadikan SLA.
- **Tidak ada klaim ketersediaan provider:** angka limit adalah klaim docs resmi 2026-12-06, bukan hasil ukur; tidak ada pengujian live (tidak ada request API yang dikirim, tidak ada akun yang dibuat, tidak ada konektor yang dibangun).
- **Klasifikasi provider provisional:** bila matriks final Stage 1 Agent 09 mengubah klasifikasi, matriks final yang berlaku; dokumen ini mencatat "menunggu verifikasi final Agent 09" di tiap rujukan klasifikasi.
- **Konflik internal tim (diselesaikan sebelum menulis):** (a) F17 diterima sebagai Wave E dengan syarat F11+F01 dulu — bukan ditolak — karena provider (Kitsu/TMDB) dan domain (rekomendasi explainable + opt-out) jelas, meskipun tidak ada engine hari ini; (b) F16 ditahan, bukan diterima bersyarat — karena tanpa jadwal tayang yang andal, acceptance criteria-nya tidak bisa diuji; (c) F18 diterima dengan MangaBaka sebagai sumber ID lintas provider utama — bukan AniList — karena AniList ditahan; (d) F30 diterima bersyarat review legal Agent 11 — bukan ditolak — karena TMDB `/watch/providers` adalah data katalog yang sah bila dibedakan tegas dari jaminan legal.
- **Sumber yang dibaca penuh sebelum menulis:** `TASK_1.md`, `TASK_2.md` (§3, §5 Agent 03–06, §7 Stage 1, §8 template, §9 Wave B/C), `02-feature-gap-analysis.md`, `04-provider-research.md` (§0.2, §15, §12, §13, §16), `05-data-model-and-migrations.md`, `06-ui-ux-plan.md`, `00-executive-plan.md` (§3.2, §6, §8), `AGENTS.md` (BacaBareng), skill `api-design`, `api-rate-limiting`, dan skill TMDB (CLI Python — riset saja, bukan adapter aplikasi).
- **Tidak ada file lain yang diubah.** Satu dokumen ini adalah satu-satunya hasil kerja tim.
