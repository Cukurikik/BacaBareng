# 00 — Executive Plan — BacaBareng 30-Feature Expansion

Tanggal: 2026-12-06 ~21:22 WIB. Koordinator: Agent 00 (Principal Coordinator).
Status: **Stage 0 SELESAI** (baseline + inventaris + gap analysis). Belum ada implementasi.
Perintah owner: GAS 2026-12-06 21:08 WIB. Repo: `Cukurikik/BacaBareng`, lokal main
`0c8c9c8126` (isi sama persis dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98` —
snapshot push konektor; jangan force-push/rebase).

## 0. Dokumen Stage 0 (semua di `docs/feature-expansion/`)

| File | Agen | Baris | Isi |
|---|---|---|---|
| `00-baseline.md` | 12 | 603 | Baseline repo + inventaris test + matriks test F01–F30 + batasan |
| `00-executive-plan.md` | 00 | — | Dokumen ini |
| `00-agent-assignments.md` | 00 | — | Tugas + kepemilikan file Agent 00–14 |
| `01-repository-inventory.md` | 01 | 368 | Inventaris modul/paket/navigasi/domain/persistensi/tracker/backup/CI |
| `02-feature-gap-analysis.md` | 01 | 650 | Klasifikasi F01–F30 + template acceptance per fitur |
| `04-provider-research.md` | 09 | 543 | Matriks 10 provider dari docs resmi + klasifikasi + risiko |
| `05-data-model-and-migrations.md` | 08 | 1.047 | Baseline SQLDelight v20 + kebutuhan entitas baru (bukan desain final) |
| `06-ui-ux-plan.md` | 10 | 897 | Baseline navigasi + design system + gap 8 area unified |
| `security-privacy-review.md` | 11 | 847 | Baseline threat model + 13 temuan berperingkat severity |

Total Stage 0: **7 dokumen, 4.955 baris.** Tidak ada kode produksi diubah, tidak ada
commit/push, tidak ada `./gradlew` dijalankan (build lokal diblokir — DECISIONS.md #20).

## 1. Baseline (ringkas — detail di `00-baseline.md` + `01-repository-inventory.md`)

- **Stack:** Kotlin 2.5.0, Compose BOM 2026.12.00, Navigation 3, AGP 9.5.3, Gradle 9.9.3,
  JDK 21 (CI). Package `com.bacabareng.app` v1.0.0/1, minSdk 26, targetSdk 36,
  compileSdk 37.2. **1.313 file `.kt`**, 20 modul (app 671, domain 114, core/common 51).
  DI Metro 1.6.1 + Injekt 1.16.1 — **tanpa Hilt** (jangan tambah Hilt).
- **Persistensi = SQLDelight 2.4.1, BUKAN Room.** Skema v20 (`1.sqm`–`20.sqm`, 1.274 baris),
  9 tabel + 3 view, database `bacabareng.db`, WAL aktif. **Koreksi terminologi:**
  semua "Room migrations"/"`addMigrations`" di TASK_1/2 diterjemahkan ke `.sqm` +
  `verifySqlDelightMigration` di repo ini. Preferensi = SharedPreferences (bukan DataStore).
- **Test:** 196 metode test (210 invokasi; 2 `@ParameterizedTest` × 8 kasus) di 24–25 file:
  app 78 `@Test` + 2 param (94 invokasi), domain 93, core/common 23. **0 test** di
  `data/`, `source-api/`, `presentation-widget/`; 0 test tracker; 0 test migrasi skema;
  0 `androidTest`/Robolectric/Compose UI test. Framework: JUnit Jupiter 6.1.3 +
  Kotest assertions + MockK + kotlinx-coroutines-test.
- **CI terakhir HIJAU:** run 47652867675 (head `93c91c18`), "BUILD SUCCESSFUL in 2m 1s".
  **Koreksi angka:** "94 PASSED" di log = modul `:app` saja, BUKAN total repo (210).
  Stage 10 wajib menghitung ulang per modul dari log/XML test report.
- **Sumber manga:** kontrak `source-api` (`Source`/`HttpSource`/`SManga`/`SChapter`/`Page`);
  `AndroidSourceManager` = LocalSource + 9 bundled sources + ekstensi APK. Tracker: **12**
  (`TrackerManager.kt`) — MangaBaka, MAL, AniList, Kitsu, Shikimori, Bangumi, Komga,
  MangaUpdates, Kavita, Suwayomi, Hikka, Comick — semua manga-only
  (`Track.lastChapterRead: Double`). Backup `.tachibk` protobuf, kompatibel Mihon.
- **UI:** Navigation 3, 5 tab bawah (Pustaka/Update/Riwayat/Jelajahi/Lainnya) — **sudah
  penuh 5/5**. Tema Stitch `BacaBarengColorScheme` 47 peran gelap / 33 terang
  (primary `#CFBCFF`, primaryContainer `#6750A4`, tertiary `#E7C365`, surface `#141218`).
  Onboarding 7 langkah. Base string Indonesia 1.015, en 971, 70 locale (68 upstream).
- **Lisensi:** Apache-2.0, atribusi Mihon/Tachiyomi dipertahankan, layar lisensi ada.

## 2. Klasifikasi F01–F30 (dari `02-feature-gap-analysis.md`, bukti kode per fitur)

| Status | Jumlah | Fitur |
|---|---|---|
| implemented | 1 | F09 Duplicate Detection |
| partial | 19 | F02, F03, F04, F05, F06, F07, F08, F10, F11, F12, F14, F15, F19, F20, F22, F25, F26, F28, F29 |
| missing | 10 | F01, F13, F16, F17, F18, F21, F23, F24, F27, F30 |
| incompatible / unknown | 0 / 0 | — |

**Yang paling penting dari klasifikasi ini:** 19 fitur berstatus partial — ekspansi ini
bukan membangun dari nol, melainkan menyelesaikan dan melepaskan topeng. Dua fitur
anime/drama (F11/F19) berstatus partial BUKAN karena ada domain anime/drama, melainkan
karena Anoboy + Jucelebrity sudah berjalan sebagai sumber manga berkedok (lihat §3.2).

## 3. Temuan arsitektur terpenting

### 3.1 Persistensi = SQLDelight v20, bukan Room — dan tanpa test migrasi
Semua desain data Stage 2/3/5 harus berbahasa `.sq`/`.sqm` + `verifySqlDelightMigration`.
`MigratorTest` (6 test) hanya menguji pemilihan strategi migrator aplikasi via MockK —
**0 test migrasi skema DB** di seluruh repo. Migrasi 17.sqm (617 baris, dedup + hapus
orphan) dan 19.sqm (rebuild tabel) adalah yang paling berisiko. **Gate Stage 3:**
test migrasi harus dibangun SEBELUM tabel anime/drama pertama dibuat.

### 3.2 Anime/drama sudah "berjalan" dengan identitas palsu
Anoboy (anime) + Jucelebrity (drama/TV) adalah `BundledHttpSource` yang memetakan
serial→`SManga`, episode→`SChapter`, dengan `getPageList() = emptyList()` (tanpa pemutar,
by design). **Tidak ada satu pun kelas domain `Anime`/`Drama`/`Episode`/`Season`/**
`Watchlist` di repo** (grep = 0; hanya `SeriesDto` DTO wire Kavita/Komga). F11/F19
bukan mulai dari nol, melainkan melepaskan topeng manga — dan F14/F20 yang menempel
pada `SChapter` adalah jebakan semantik yang harus dihentikan di Stage 2. Aturan
TASK_2 §4 berlaku penuh: jangan paksa anime/drama ke abstraksi Chapter/Page.

### 3.3 Tracker hub adalah aset terbesar yang belum dipakai untuk anime
12 tracker termasuk AniList (Apollo GraphQL), Kitsu, MAL, Shikimori, Bangumi sudah
terautentikasi OAuth dan tersinkronisasi progres chapter. Hambatan F12/F14/F15 hanyalah
model (`Track` tidak mengenal episode). Sebaliknya **provider metadata TV/drama = nol**
(TMDB/TVmaze/Jikan = 0 hit di seluruh `.kt`) — F19/F23/F30 butuh provider + kunci/ToS
dari nol (Agent 09). Skill TMDB hanya ada sebagai CLI Python, bukan kode aplikasi.

### 3.4 Bottom navigation sudah penuh (5/5) vs 8 area unified
M3 melarang >5 tab bawah. Anime/Drama/Kalender/Aktivitas tidak bisa jadi tab baru.
Opsi yang direkomendasikan Agent 10 (keputusan final Stage 6): 5 tab tetap; segmen
media-type di dalam Library + Discover/Browse; Kalender/Aktivitas sebagai tujuan
tingkat kedua. Jangan tambah tab membabi buta.

### 3.5 Temuan keamanan SEC-01 — CRITICAL, blocker rilis (Agent 11)
`CLIENT_SECRET` OAuth **hardcoded di kode + APK** di 4 file: `BangumiApi.kt:182`,
`HikkaApi.kt:211`, `KitsuApi.kt:264`, `ShikimoriApi.kt:222`. Bertentangan langsung
dengan DECISIONS.md #11. CI secret-scan tidak mendeteksinya (hanya memindai private
key, `ghp_`, `AKIA`, `xox`). Nilai secret TIDAK ditulis di dokumen mana pun; rotasi
di sisi provider wajib karena sudah masuk repo publik. **Ini harus dibereskan sebelum
Stage 4 memperluas tracker** — dan sebaiknya sebelum Stage 1 selesai. Temuan High
lainnya: token OAuth plaintext di SharedPreferences default (SEC-02, 0 hit
`EncryptedSharedPreferences`), OAuth tanpa validasi `state` di 5/7 provider + AniList
implicit flow + MAL PKCE plain (SEC-03).

### 3.6 AniList ToS melarang tracker pesaing (Agent 09)
ToS resmi AniList (dibaca langsung, update 2026-08-18) melarang pemakaian di layanan
list/tracker anime-manga pesaing — BacaBareng adalah layanan itu. Katalog/tracking
AniList baru **tidak boleh dibangun tanpa izin tertulis** (`contact@anilist.co`, oleh
owner; agen dilarang menghubungi provider). Rate limit 90/menit (saat ini degraded
30/menit); komersial >$150/bln butuh lisensi. Ini satu-satunya risiko yang bisa
membatalkan satu provider besar secara keseluruhan.
**mal-lookup DITOLAK** (Agent 09 + Agent 11 sepakat): endpoint internal MAL =
bypass API resmi, melanggar guardrail TASK_2 + perjanjian MAL.

### 3.7 Sync F07 tidak punya fondasi
Tidak ada `updated_at`/versi baris sejak 15.sqm (scaffolding sync dibuang);
`read_duration` diakumulasi dan `last_page_read` di-overwrite — tanpa idempotency key
+ kebijakan konflik per field, sync dua perangkat offline bisa menimpa progres atau
menggandakan durasi. Firebase: konektor `custom.firebase` **tidak terhubung**; proyek
yang dites adalah Yumi (`yumi-8cca2`), bukan BacaBareng; database Firestore default
**belum ada** (5 NOT_FOUND, 6 Des ~01:51 WIB); SA tidak bisa membuat DB (403).
**F07 tetap partial — jangan bangun backend diam-diam** (keputusan owner).

## 4. Dependency graph antar stage/agen

```mermaid
flowchart TD
    S0[Stage 0 Baseline — SELESAI] --> S1[Stage 1 Provider validation — 09 + 11]
    S0 --> S2[Stage 2 Arsitektur & kontrak — 00 + 01 + 07 + 08]
    S1 --> S2
    S1 --> S4[Stage 4 Adapter provider — 03-06 + 09]
    S2 --> S3[Stage 3 Persistensi — 08]
    S3 --> S5[Stage 5 Manga/library — 02]
    S3 --> S6[Stage 6 Anime — 03 + 04]
    S3 --> S7[Stage 7 Drama — 05 + 06]
    S4 --> S6
    S4 --> S7
    S5 --> S8[Stage 8 Unified — 07 + 10]
    S6 --> S8
    S7 --> S8
    S8 --> S9[Stage 9 Hardening — 11 + 12 + 13]
    S9 --> S10[Stage 10 Regression & release — 12 + 14 + 00]
    SEC01[SEC-01 hardcoded CLIENT_SECRET] -.-> S1
    SEC01 -.-> S4
    ANILIST[AniList ToS — izin owner] -.-> S4
    OAUTH[OAuth BacaBareng sendiri] -.-> S4
    TMDB[TMDB API key owner] -.-> S7
```

**Aturan urutan yang mengikat:**
1. **Stage 1 → Stage 2:** tidak ada desain kontrak sebelum provider diklasifikasi
   (AniList ditahan, TVmaze/TMDB didahulukan).
2. **Stage 2 → Stage 3:** tidak ada tabel baru sebelum model anime/drama + `MediaId`
   bersama + merge rules disepakati. F11–F24 jangan dimulai sebelum ini selesai.
3. **Stage 3 → Stage 5/6/7:** test migrasi dulu, baru tabel anime/drama.
4. **Stage 4 satu provider dulu:** TVmaze → TMDB → MangaBaka v2 → tracker OAuth
   (MAL→Kitsu→Shikimori→Bangumi) — hanya setelah aplikasi OAuth BacaBareng terdaftar
   + tinjauan Agent 11.
5. **Stage 8 sesudah domain:** unified library/search adalah agregasi presentasi di
   atas repository domain yang berbeda — bukan model persistensi bersama yang dipaksa.
6. **Stage 9/10 gate:** `android_phase_ci_verification` sweep sebelum push apa pun;
   CI hijau + test migrasi + tanpa temuan critical.

## 5. Rencana Stage 1–10 (ringkas; detail per stage di TASK_2 §7)

| Stage | Agen | Exit criteria |
|---|---|---|
| 1 Provider validation | 09, 11 | Matriks provider final + risk register + daftar accepted/rejected + keputusan AniList/OAuth/TMDB dari owner |
| 2 Arsitektur & kontrak | 00, 01, 07, 08 | `03-ecosystem-architecture.md` (Mermaid + ADR) + kontrak domain + proposal skema + rencana migrasi |
| 3 Persistensi | 08 (review 00/12) | Entitas + DAO + `.sqm` + test migrasi dari skema v20 + backup `.tachibk` kompatibel |
| 4 Adapter provider | 03–06, 09 | ≥1 adapter resmi tervalidasi end-to-end + contract test fixture + rate-limit/retry/cancel |
| 5 Manga/library | 02 | F01–F10 per vertical slice, masing-masing reviewable + test + changelog + l10n |
| 6 Anime | 03, 04 | F11–F18 inkremental: katalog → tracking/watchlist/episode/kalender/notifikasi → relasi/rekomendasi |
| 7 Drama | 05, 06 | F19–F24 inkremental, season/episode fleksibel + kalender + multi-season |
| 8 Unified | 07, 10 | F25–F30 sebagai presentasi/agregasi; tanpa kebocoran model domain; tanpa regresi reader |
| 9 Hardening | 11, 12, 13 | 0 temuan critical/high terbuka; skenario performa tercatat |
| 10 Regression & release | 12, 14, 00 | `check` hijau (CI), migrasi terverifikasi, release notes + batasan lengkap |

**Dokumen yang masih harus dibuat di stage berikut** (bukan Stage 0):
`03-ecosystem-architecture.md`, `07-release-and-documentation.md`,
`08-test-plan-and-results.md`, `manga-features.md`, `anime-catalog.md`,
`anime-tracking.md`, `drama-catalog.md`, `drama-tracking.md`,
`unified-experience.md`, `data-migrations-sync.md` (gabung ke 05 bila duplikat),
`performance-review.md`, `final-implementation-report.md`.

## 6. Rekomendasi Wave pertama (berdasarkan bukti)

**Wave A — jalan segera (nilai tinggi, dependensi eksternal rendah):**
F02 Reading Statistics (data `history.read_duration` sudah ada), F03 Smart Collections
(query SQLDelight + kategori sudah ada), F08 Advanced Library Filters, F09 Duplicate
Detection (**sudah implemented — jangan dibangun ulang**, hanya verifikasi + ekspos),
F25 Unified Library (fondasi agregasi), F26 Universal Search (mulai dari pencarian
lokal + katalog sumber yang ada). Prasyarat: Stage 2 kontrak ringan + Stage 3 test
migrasi bila ada tabel baru; F02/F03/F08/F09 kemungkinan besar tanpa migrasi skema.

**Wave B/C — sesudah Stage 2/3:** F11–F15 (anime), F19–F22/F24 (drama).
**Wave D — sesudah provider + OAuth:** F07, F10, F16, F18, F23, F30.
**Wave E/F — terakhir:** F01/F17/F27 (rekomendasi — tidak ada skill engine),
F29 (widget Glance — skill resmi sudah ada), F04/F05/F06/F28 (infrastruktur baca).

**Yang TIDAK boleh dimulai sekarang:** implementasi anime/drama apa pun sebelum Stage 2;
adapter AniList sebelum izin tertulis; sync F07 sebelum keputusan backend owner;
scraper baru sebelum review legal Agent 09/11.

## 7. Risk register (ringkas — detail per dokumen)

| # | Risiko | Dampak | Mitigasi / pemilik |
|---|---|---|---|
| R1 | SEC-01 CLIENT_SECRET hardcoded (4 file, repo publik) | Critical — secret bocor, langgar DECISIONS #11 | Rotasi provider + hapus dari kode sebelum Stage 4 (11 + owner) |
| R2 | AniList ToS melarang tracker pesaing | Provider besar batal | Minta izin tertulis owner, atau coret AniList (09 + owner) |
| R3 | 0 test migrasi skema; rebuild tabel 17/19.sqm berisiko | Kehilangan data user | Test migrasi wajib sebelum Stage 3 (08 + 12) |
| R4 | Client ID upstream Mihon di 6 tracker OAuth | Langgar perjanjian MAL (Client ID = security key) | Daftar aplikasi OAuth BacaBareng sendiri (09 + 11 + owner) |
| R5 | "94 PASSED" ≠ total repo; 0 UI/instrumented test | Regresi UI/UX tidak terdeteksi | Hitung per modul di Stage 10; tambah Compose test (12) |
| R6 | Bottom nav penuh 5/5 | Desain unified terhambat | Opsi navigasi Agent 10, putusan Stage 6 (10 + 00) |
| R7 | Font Plus Jakarta Sans + Inter belum ada di repo | Layar baru tidak sesuai Stitch | Putusan sumber/lisensi OFL + dampak APK (10 + owner) |
| R8 | Monetisasi vs batas komersial provider (MangaBaka CC BY-NC-SA, TMDB non-komersial, MAL izin tertulis, AniList <$150/bln) | Lisensi dilanggar bila dimonetisasi | Keputusan status monetisasi owner (11 + owner) |
| R9 | Gradle lokal diblokir; CI satu-satunya verifikasi | Iterasi lambat; kartu persetujuan timeout | Sweep pre-push + pantau CI SHA penuh; ketuk kartu cepat (00 + 12) |
| R10 | Tabel baru hilang saat restore `.tachibk` | Data anime/drama hilang diam-diam | Model backup + nomor Proto baru di Stage 3 (08) |

## 8. Keputusan owner yang terbuka (butuh jawaban sebelum stage terkait)

1. **AniList:** minta izin tertulis ke `contact@anilist.co`, atau coret dari F11/F12? (Stage 1/4)
2. **Aplikasi OAuth BacaBareng sendiri** untuk 6 tracker (ganti Client ID Mihon)? (Stage 4)
3. **Akun + API key TMDB** disiapkan owner? (Stage 4/7)
4. **Status monetisasi aplikasi** (menentukan batas lisensi provider)? (Stage 1)
5. **Backend sync F07:** Firebase baru untuk BacaBareng, atau F07 ditunda permanen? (Stage 3)
6. **Font Plus Jakarta Sans + Inter:** sumber + lisensi + dampak ukuran APK? (Stage 6)
7. **SEC-01:** rotasi secret di 4 provider + hapus dari kode — kapan? (segera, sebelum Stage 4)
8. **Keystore release stabil** (DECISIONS.md B.4, masih terbuka) + distribusi rilis (B.3).

## 9. Diskrepansi antar agen (dicatat, bukan disembunyikan)

| # | Soal | Temuan | Status |
|---|---|---|---|
| D-01 | Total test | Agent 12: 196 metode / 210 invokasi (24 file); Agent 01: 194 `@Test` + 2 param (25 file) | Selisih metode hitung (param test dihitung 1 vs 8); pakai 196/210 Agent 12; Stage 10 hitung ulang dari XML report |
| D-02 | Entri nav graph | Agent 10: 45 entry `AppNavGraph.kt`; Agent 01: 33 entri / ±35 `NavKey` | Kemungkinan hitung entry vs rute; verifikasi ulang Stage 6 |
| D-03 | Jumlah tracker | Agent 01/09: 12 di `TrackerManager.kt`; Agent 12: "13 layanan tracker" | Kemungkinan 1 tracker di luar manager; verifikasi Stage 1 |
| D-04 | Penyebab gagal run 13 | Agent 12: "penyebab tidak pernah teridentifikasi" (log 403) | Dikoreksi: penyebab TERIDENTIFIKASI sesudahnya — combine 6-flow + import item/stickyHeader + shadowing TriState; diperbaiki commit `0c8c9c81`/`93c91c18`, CI hijau run 47652867675 |
| D-05 | `Schema.version=20` | Disimpulkan dari rantai `1.sqm`–`20.sqm`, bukan dari konstanta kode | Verifikasi saat Stage 3 (Agent 08) |

## 10. Aturan kerja yang mengikat semua stage

- Baca skill yang relevan dulu (SKILLS-FEATURE-EXPANSION.md §3 per agen) — jangan kerja buta.
- Satu pemilik per file; riset boleh paralel, implementasi serial per dependensi.
- Jangan anggap fitur hilang sebelum cek kode; tiap klaim ada path/symbol.
- Jangan weaken/skip/hapus test; sweep `android_phase_ci_verification` sebelum push.
- Jangan hardcode secret; jangan scrape provider yang melarang; jangan reset DB user.
- Jangan commit/push tanpa persetujuan owner (kartu persetujuan; ketuk cepat — timeout ~30 menit).
- Jangan bicara atas nama owner ke maintainer/provider; jangan buka PR.
- Gradle lokal diblokir — CI adalah mesin verifikasi; laporkan batasan dengan jujur.
- Hilt dilarang (Metro + Injekt); `gradle/` jangan disentuh kecuali diminta owner.

## 11. Adendum Stage 2 — arsitektur & kontrak (SELESAI 2026-12-06 ~21:48 WIB)

Perintah owner: GAS 21:38 WIB, tanpa menjawab dulu keputusan #1 (AniList) dan
#4 (monetisasi) — kontrak dirancang tanpa mengasumsikan keduanya (AniList
opsional/pluggable, monetisasi-netral).

**Dokumen:** `03-ecosystem-architecture.md` (1.360 baris, 10 diagram Mermaid),
`05-data-model-and-migrations.md` (2.217 baris, desain final), `unified-experience.md`
(1.166 baris, baru), `adr/` (6 ADR + README). Total Stage 2: 4.743 baris.
Tidak ada kode diubah, tidak ada commit/push.

**Keputusan arsitektur terbesar (ADR):** ADR-001 domain anime/drama terpisah dari
manga; ADR-002 MediaItem hanya listing/search; ADR-003 provider adapter pluggable
(AniList opsional di belakang feature-flag); ADR-004 SQLDelight satu-satunya
persistensi; ADR-005 unified library agregasi presentasi; ADR-006 tanpa modul
Gradle baru Stage 3–4.

**Skema kanonik v21–v24 (Agent 08, pemilik skema):** v21 fondasi sync
(`updated_at`/`row_version`/`updated_by` + `sync_outbox`, lokal saja, tanpa
backend); v22 identitas (`external_id_mapping`, tanpa kolom per provider);
v23 anime+drama (`anime_series/season/episode/track` + cermin drama, aturan
selesai ketat: completed hanya bila jumlah episode diketahui & semua episode
regular ditonton); v24 manga/library (koleksi, enrichment, availability,
activity, profil). Semua aditif; rebuild gaya 17/19.sqm dilarang v21–v24.
Backup Proto baru proposal 107–111 + 114/115 (butuh persetujuan sebelum
`Backup.kt` diubah). Test migrasi JVM (`sqlite-driver`, `data/src/test/`
baru) adalah gate Stage 3 — satu-satunya perubahan `gradle/` yang diminta.

**Navigasi unified (Agent 07):** 5 tab tetap; segmen media-type di Library +
Discover; Kalender + Aktivitas tujuan tingkat kedua; tanpa tab ke-6; tanpa
tab Profile. Butuh ratifikasi Agent 10 + owner (D-07-1–D-07-3).

**Diskrepansi diselesaikan:** D-01 (196 metode/210 invokasi — Agent 12 benar;
1.313 file `.kt` termasuk `build/`, 982 kode sumber); D-02 (45 `entry<>` =
35 NavKey + 10 layar pengaturan di luar AppRoutes); D-03 (12 tracker;
"13" adalah `DummyTracker` helper test).

**Koreksi koordinator:** penomoran migrasi di `03` §9.2 sempat bentrok dengan
`05` (Agent 01: 21=expand anime, 24=sync opsional) — diselaraskan ke skema
kanonik Agent 08; expand-migrate-contract tetap berlaku sebagai teknik di
dalam tiap versi, bukan sebagai nomor versi.

**Kesiapan Stage 3:** bisa mulai setelah koordinator mengesahkan 6 ADR +
memutuskan D-03 (nomor Proto) dan D-08 (dependensi test `data`). Yang masih
mengganjal: 10 keputusan owner terbuka Stage 1 (AniList, OAuth sendiri, TMDB
key, monetisasi, Kitsu edge, ML TMDB, MangaBaka 2026-12-26, pengecualian
DECISIONS #11, Jikan per fitur, backend sync) + font + keystore.

## 12. Adendum Stage 3 — pengesahan koordinator (2026-12-06 ~21:54 WIB, GAS owner 21:53 WIB)

**Pengesahan ADR Stage 2:** ADR-001 s.d. ADR-006 berstatus **Accepted** (disahkan
koordinator Agent 00; status di tiap file `adr/ADR-00*.md` + `adr/README.md`
diperbarui). Setelah accepted, ADR tidak boleh diubah — penggantian lewat ADR baru.

**D-03 — DISETUJUI:** nomor Proto backup 107–111 (top-level: 107 anime, 108 drama,
109 koleksi, 110 aktivitas, 111 profil baca) + 114/115 (di `BackupManga`:
externalIds, titles) sesuai `05-data-model-and-migrations.md` §6.2. Agent 08
boleh mengubah `Backup.kt` + model backup dengan nomor tersebut. Nomor bersifat
permanen begitu dipakai.

**D-08 — DISETUJUI:** penambahan dependensi test ke modul `data`:
`testImplementation(libs.bundles.test)` di `data/build.gradle.kts` +
`sqldelight-sqliteDriver` (`app.cash.sqldelight:sqlite-driver:2.4.1`) di
`gradle/libs.versions.toml`. Justifikasi eksplisit (AGENTS.md: jangan sentuh
`gradle/` kecuali diminta): ini satu-satunya perubahan `gradle/` yang diminta
desain Stage 2, dan merupakan prasyarat gate "tidak ada test, tidak ada merge"
— tanpa driver SQLite JVM, test migrasi tidak dapat berjalan sebagai unit test
di CI yang ada (tanpa emulator). Owner memerintahkan Stage 3 (GAS 21:53 WIB)
yang gate pertamanya adalah infrastruktur test ini.

**D-06 — DIPUTUSKAN koordinator:** penautan Anoboy/Jucelebrity ditawarkan
**satu-per-satu saat entri dibuka** (bukan job massal pasca-upgrade). Alasan:
konfirmasi per entri lebih aman, scope Stage 3 lebih kecil, dan penautan
otomatis tanpa konfirmasi dilarang (§7.5). Baris `manga` lama tidak dihapus/
disembunyikan otomatis.

**D-07 — DITUNDA ke Stage 8:** kategori manual tetap manga-only di v21–v24
(`category`/`manga_category` tidak diubah); koleksi dinamis lintas media lewat
`collection_rule` (v24). Dual-write vs migrasi satu kali ke tabel generik
diputuskan di Stage 8 bila F03 membutuhkannya.

**Keputusan owner yang TETAP TERBUKA dan TIDAK memblokir Stage 3:** AniList
(#1), OAuth BacaBareng sendiri (#2), TMDB key (#3), monetisasi (#4), backend
sync F07 (#5), font (#6), keystore (#8). **SEC-01 DEFERRED** ("biarin saja
hardcode itu", 21:26 WIB) — jangan sentuh 4 file warisan.

## 13. Adendum Stage 3 — fondasi persistensi (SELESAI di disk, menunggu CI)

Perintah owner: GAS 21:53 WIB. Koordinator: Agent 00. Pelaksana: Agent 08
(pemilik tunggal skema/migrasi/DAO); review independen: Agent 12 (dua putaran).

**Hasil:** 19 commit lokal dari baseline `0c8c9c8126` (11 implementasi + 8
perbaikan), head **`71b1922847`** (+1 commit pencatatan utang re-review oleh
koordinator, menyusul). Diff vs baseline: **90 file, +8.135/−20**.
**TIDAK di-push** — push menyusul dengan kartu persetujuan owner, lalu CI
yang memutuskan (Gradle lokal diblokir, DECISIONS #20).

**Isi:** D-08 (dependensi test `data`), fixture migrasi + gate v20→v21,
21.sqm (kolom sync + outbox), 22.sqm (identitas/mapping/judul), 23.sqm
(8 tabel anime/drama), 24.sqm (7 tabel koleksi/enrichment/availability/
aktivitas/genre/profil), domain (`TitleNormalizer`, `CompletionRule` §4.5a,
`SyncOpId`, `MediaMerger`, model + 4 repository), backup Proto 107–111 +
114/115 + round-trip test, `BackfillWorker` + penautan Anoboy/Jucelebrity
(D-06, satu-per-satu), `data-migrations-sync.md` + CHANGELOG.

**Review putaran 1 (Agent 12): TIDAK LOLOS** — 4 blocker: B1 (test migrasi
pasti gagal di CI: `insertReturningId` tanpa terminal call), B2 (event audit
`status_change` tidak pernah ditulis), B3 (restore tidak idempotent: UNIQUE
throw + `coroutineScope` membatalkan seluruh restore), B4 (`BackfillWorker`
loop tanpa akhir + duplikasi `media_title` untuk judul null-normalized).
**Ronde perbaikan (Agent 08):** B1–B4 tertutup + temuan baru **B0**
(28 akses query SQLDelight telanjang di 3 repository impl — tidak bisa
compile; dikualifikasi `database.`), M1 (dua sub-kasus §8.4), M4
(auto-promosi NONE/PLAN_TO_WATCH → WATCHING), m1 (pin tag Proto 107).

**Review putaran 2 (Agent 12): LOLOS DENGAN CATATAN.** B0–B4, M1, m1
terverifikasi tertutup dari disk (42/42 `insertReturningId` punya terminal
call; simulasi sqlite3 untuk guard restore/upsert/sentinel; 101 `@Test`
data+app, 0 `@Ignore`, `.sqm` 1–20 tidak diubah, secret-check 0).
**Koreksi kronologi (Agent 12, dikonfirmasi koordinator):** klaim "B0
penyebab CI run 13 merah" SALAH — commit Stage 3 bertanggal 15:02–16:11
UTC, setelah run 13; B0 hanya akan membuat CI run *berikutnya* merah.
**Utang baru dari re-review (dicatat di `data-migrations-sync.md`):**
M-N1 (WATCHING→COMPLETED tanpa event audit — perbaiki sebelum Stage 3
dinyatakan selesai penuh), M-N2 (restore menduplikasi event aktivitas lokal
karena `syncOpId=null` tidak pernah konflik — butuh strategi dedup),
m-N1 (KDoc `insertStatusChangeEvent` menyesatkan), m-N2 (setUserStatus
manual tanpa event). Utang lama tetap berlaku: M2 (prasyarat Stage 4),
M3, m2, m3, m5, m6, m7.

**Verifikasi lokal yang sudah dilakukan:** harness sqlite3 `CREATE ==
MIGRATE` di v24 (79 objek identik); 15 asersi kotlinc murni lolos
(`TitleNormalizer`/`CompletionRule`/`SyncOpId`/`MediaMerger`); simulasi
sqlite3 untuk B3/B4. **Menunggu CI:** kompilasi `:data`+`:app` (terutama
B0), 101 test data+app (20 data baru incl. `SeriesStatusTest` + gate
§8.4), `verifySqlDelightMigration`, `testDebugUnitTest` penuh, spotless,
lint. **Penyimpangan kontrak yang disahkan:** snapshot `v20-schema.sql` +
`PRAGMA user_version = 20` sebagai pengganti `migrate(0,20)` (1.sqm butuh
tabel legacy Mihon — rantai 1–20 memang tidak bisa jalan dari DB kosong);
`updated_by = null` (modul `data` tak bisa melihat `installationId` —
prasyarat Stage 4); sentinel `''` untuk judul tak bisa dinormalisasi
(NULL tetap "belum diproses").

**Langkah berikut:** push head `71b1922847` dengan kartu persetujuan owner
+ pantau CI pada SHA penuh; bila CI hijau, Stage 3 selesai (dengan
M-N1/M-N2 diperbaiki sebelum Stage 4 menyentuh activity/restore); bila
CI merah, kutip baris log TOTAL/FAILURES apa adanya dan perbaiki.
