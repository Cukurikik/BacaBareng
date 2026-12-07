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

## 14. Adendum Stage 4 — fondasi provider adapter (DIMULAI 2026-12-07 ~04:03 WIB)

Perintah owner: GAS 04:03 WIB ("SAATNYA STAGE 4, GUNAKAN SELURUH SKILLS DI
WORKSCAPE YANG COCOK"). Koordinator: Agent 00.

**Prasyarat terpenuhi:** Stage 3 SELESAI + CI HIJAU PENUH run #21 (47699721859,
head 317088fd05f650f4f0c4066548c96ef64e5d8f8c; spotless, unit test 97 :app
PASSED 0 FAILED, lint, verifySqlDelightMigration, build, APK semua hijau).
Local main terselaraskan di 317088fd, tree bersih.

**Ruang lingkup ronde ini (satu provider dulu):** fondasi transport bersama +
kontrak `MetadataProvider`/`WatchTracker` (03 §6.2/§6.3) + adapter TVmaze
(tanpa auth) + contract test fixture. TMDB / MangaBaka v2 / tracker OAuth
TIDAK dimulai sebelum gate Agent 11 (encrypted token store + aplikasi OAuth
BacaBareng terdaftar + S1–S10 diterima).

**Pembagian kerja (kepemilikan file eksklusif, tanpa tumpang tindih):**
- Agent 08 — perbaiki utang Stage 3 M-N1 (audit event WATCHING→COMPLETED) +
  M-N2 (dedup restore activity-event) + m-N1 (KDoc). Wajib sebelum Stage 4
  menyentuh activity/restore.
- Agent 09 — fondasi provider + adapter TVmaze + dokumen adapter (+ desain
  TMDB, dokumen saja). Membaca penuh sebelum kerja: TMDB skill,
  custom_connector_setup, api-design, api-integration, api-rate-limiting,
  api-security, oauth, oauth-helper, testing-patterns, test-driven-development,
  architecture. Pakai ulang RateLimitInterceptor + TtlDiskCache yang ada.
- Agent 11 — encrypted credential store (fondasi gate) + keputusan S7 per
  provider + checklist owner persis (TMDB key, MAL/Shikimori/Bangumi/MangaBaka
  OAuth) + verdict gate tertulis + adendum §7 security review.
- Agent 12 — review independen semua hasil (menyusul setelah 08/09/11 kembali).

**Gate & batasan yang mengikat ronde ini:** urutan TVmaze → TMDB → MangaBaka v2
→ MAL → Kitsu → Shikimori → Bangumi; AniList DITAHAN (ToS §5); Jikan hanya
fallback dengan persetujuan eksplisit; mal-lookup REJECTED; Kitsu hanya via
JSON:API edge (bukan GraphQL repo); TMDB content tidak untuk training ML/AI,
cache maks. 6 bulan + atribusi wajib; MangaBaka cursor deadline 2026-12-26;
SEC-01 DIBIARKAN (jangan sentuh 4 file warisan); S1–S10 mengikat; tidak ada
video player/streaming/download; sync tetap local-first; kontrak frozen tidak
diubah; .sqm 1–24 tidak diubah tanpa test migrasi; jangan melemahkan test;
jangan push tanpa perintah owner.

**Yang masih menunggu owner (bukan blocker TVmaze):** akun + API key TMDB;
aplikasi OAuth BacaBareng sendiri (MAL, Shikimori, Bangumi, MangaBaka sync);
keputusan AniList, monetisasi, backend sync F07, font, keystore — lihat
`docs/feature-expansion/stage4-owner-checklist.md` (Agent 11) setelah selesai.

## Hasil ronde ini — SELESAI, menunggu keputusan push owner (2026-12-07 ~05:45 WIB)

**Commit (lokal, belum push):** `6664eb53d0` (koordinator, §14) →
`0e84bdcbd5` (Agent 09, kontrak provider) → `dd806118f7` (Agent 08, M-N1) →
`50bcb8bc4f` (Agent 08, M-N2) → `9d8bff76dc` (Agent 11, credential store) →
`5291dc6786` (Agent 09, transport) → `0cfd340c46` (Agent 09, adapter TVmaze) →
`95410a0991` (Agent 09, fix m1+m2) → `7e10bba86b` (Agent 11, fix M3+m3–m6) →
`085f653d2c` (koordinator, penutupan m9+m10) → commit catatan ini (di bawah).
Tree bersih di `7e10bba86b` sebelum penutupan ini.

**Yang selesai di disk:**
- M-N1 + M-N2 (utang Stage 3) TERBUKTI tertutup: audit event WATCHING→COMPLETED
  di anime + drama; dedup restore activity-event berbasis konten.
- Kontrak `MetadataProvider` + `ProviderResult`/`ProviderError` + `CatalogPage`/
  `MediaDetails`/`EpisodeInfo`/`AvailabilityInfo` (domain/provider, 9 file).
- Transport bersama: mapping error, retry 429 maks 3x, cache `TtlDiskCache`,
  logging dengan redaksi token (5 file, tanpa dep baru).
- Adapter TVmaze (tanpa auth): search/show/episode/schedule, limit 20 req/10 dtk,
  TTL 60 menit, atribusi CC BY-SA 4.0 (10 file + `provider-tvmaze.md`).
- Encrypted credential store: `CredentialStore` + `EncryptedCredentialStore`
  (AndroidX Security, Keystore) + fake in-memory + DI + dep security-crypto 1.1.0;
  S5: token dibuang dari backup sebelum filter privat (12 file).
- Gate S7 per provider diputuskan (§8.4): TVmaze boleh jalan; TMDB/MangaBaka v2/
  OAuth BELUM boleh mulai sebelum aplikasi OAuth + kunci owner ada.
  M3 diselesaikan opsi (i): MAL public client PKCE `plain`, tukar code
  client_id-only (kutipan docs MAL Step 6 terverifikasi Agent 12 ronde 2);
  Secret 64 tidak masuk aplikasi/store.

**Review independen Agent 12:**
- Ronde 1: PASSED WITH NOTES — 0 blocker; M1–M3 + m1–m8.
- Fix round menutup M3 + m1–m6 (2 commit di atas).
- Ronde 2: PASSED WITH NOTES — semua temuan ronde 1 TERTUTUP (bukti dari disk);
  2 minor baru m9 (S2 tanpa carve-out MAL) + m10 (pemicu §8.4 hanya tukar code,
  belum refresh) — keduanya ditutup koordinator di penutupan ini (dokumen saja).
- Angka verifikasi Agent 12 ronde 2 (dijalankan sendiri): harness provider
  56/56 hijau; `@Test` 232 → **272** (+40); ktlint 1.8.0 0 error; secret-grep 0;
  `.sqm` 0 tersentuh; 0 test dilemahkan/dihapus.
- Koordinator memverifikasi dari disk: HEAD, diff kedua commit fix, recount
  `@Test` 232 → 272, ktlint 1.8.0 atas 6 file fix round 0 error, secret-grep 0,
  `.sqm` 0.

**Penundaan tertulis eksplisit (M1):** `WatchTracker` TIDAK didefinisikan ronde
ini — kontrak §6.3 merujuk model `WatchTrack` yang belum diputuskan Agent 08,
TVmaze tidak butuh tracking, dan tidak ada registry yang butuh interface itu
untuk kompilasi. `WatchTracker` baru didefinisikan setelah Agent 08 memutuskan
`WatchTrack`. Jangan biarkan hilang diam-diam — ini item Stage 4 yang
ditunda, bukan dibatalkan.

**Tindak lanjut terbuka (bukan blocker push ronde fondasi):**
- M2 — DI wiring `TvMazeProvider`/`ProviderCache`/`createTvMazeOkHttpClient`
  belum ada; adapter belum terjangkau produksi. Prasyarat Stage 6 (saat ada
  consumer pertama): wiring per `provider-tvmaze.md` §9 + verifikasi registry
  dan direktori cache.
- m7 — batas dedup M-N2 (dua event identik `(eventType, occurredAt-ms,
  detailJson)` tidak dibedakan; `detailJson` null vs `""` dianggap berbeda).
  Praktis tidak berarti; dicatat saja.
- m8 — `getSeasonal` tanpa parameter `country` = jadwal default TVmaze (AS);
  UI Stage 6 wajib tidak menyajikannya sebagai jadwal worldwide.
- m6 — jalur `createSource` backup masih bisa membocorkan kredensial ekstensi
  bernama di luar dua prefiks warisan; diuji Stage 9.
- Pemicu §8.4 — adapter MAL (Agent 04) wajib menguji tukar code DAN refresh
  client_id-only terhadap endpoint resmi sebelum flow tulis MAL dirilis; bila
  server menolak, MAL jatuh ke (c) sampai backend tersedia.
- Stage 3: M2 (`installationId` + outbox writers), M3, m2, m3, m5, m6, m7
  masih terbuka; SEC-02 (migrasi token warisan) masih High, pekerjaan terpisah.
- TMDB adapter: gate = kunci API owner + store terenkripsi (sudah ada).
  MangaBaka v2: gate = aplikasi OAuth owner + review komersial; cursor
  bootstrap dari nol (deadline 2026-12-26 hanya mengikat adapter v2 ini).
  OAuth MAL → Kitsu → Shikimori → Bangumi: gate = aplikasi OAuth owner
  terdaftar (Kitsu tidak bisa diregistrasi — pasangan default docs).

**Belum terverifikasi (CI yang memutuskan):** kompilasi Gradle penuh + Metro
graph + suite lengkap (termasuk `SeriesStatusTest` M-N1 yang butuh SQLDelight);
runtime device/Keystore nyata; perilaku live endpoint MAL terhadap secret
kosong. Gradle lokal tetap diblokir (DECISIONS.md #20).

**Langkah berikut:** keputusan push owner (git CLI vs kartu persetujuan
connector) → push → monitor CI di SHA penuh (spotless, unit test, lint,
verifySqlDelightMigration, build, APK). JANGAN push tanpa perintah owner.

## 15. Adendum Stage 5 — fitur manga/library F01–F10 (DIMULAI 2026-12-07 ~06:47 WIB)

**Rekonsiliasi penomoran (terverifikasi dari disk oleh koordinator):** TASK_1
Stage 5 ("DATABASE AND DOMAIN DESIGN", deliverable
`05-data-model-and-migrations.md`) SUDAH selesai di Stage 2 (desain final,
2.217 baris) + Stage 3 (implementasi skema v21–v24, `.sqm` 1–24 lengkap, test
migrasi; CI hijau run #21). Pekerjaan Stage 5 yang sebenarnya = TASK_2
Stage 5: implementasi F01–F10 sebagai vertical slice kecil.

**Baseline Stage 5:** remote main `2c66e24f` (Stage 4, CI run #22 HIJAU PENUH
47715480291, **286 test PASSED, 0 FAILED** — :core:common 23, :domain 109,
:data 18, :app 136; spotless/lint/verifySqlDelightMigration/build/APK hijau).
Lokal terselaraskan di `2c66e24f`, tree bersih, `@Test` 272 (grep; CI
mengeksekusi 286 — selisih karena test berparameter/dihitung per invokasi).

**Slice Stage 5 (nilai tertinggi + risiko terendah dulu, satu commit per slice):**
- Slice A — F02 Reading Statistics (S, Wave A): deret harian/mingguan/bulanan +
  streak + milestone dari `history`; query-only, tanpa migrasi, tanpa provider.
- Slice B — F08 Advanced Library Filters (S, Wave A): filter status/genre/sumber
  + gabungan + preset tersimpan (preset di `LibraryPreferences` yang ada —
  keputusan koordinator, tanpa perubahan skema).
- Slice C — F03 Smart Collections (M, Wave A): koleksi dinamis berbasis aturan;
  tabel baru + migrasi v25 + backup (Agent 08 pemilik skema).
- Slice D — F06 Smart Page Preloading (S, Wave F): prefetch berbatas berbasis
  arah baca + konektivitas, caps, pembatalan; preferensi saja.
- Slice E — F05 Reading Profiles (M, Wave F): profil bernama; persistensi
  diputuskan Agent 08.
- Slice F — F04 Advanced Download Manager (M, Wave F): estimasi penyimpanan,
  retry berbatas + alasan terlihat, kontrol per-sumber, pause per-item.
- F09: SUDAH terimplementasi (Stage 0) — JANGAN dibangun ulang; hanya tambah
  test `getDuplicateLibraryManga` yang dicatat hilang (Agent 12, Stage 0).

**DITUNDA / DIBLOKIR (jangan dibangun diam-diam):**
- F01 Smart Discovery (missing, L, Wave E): butuh F10 + provider metadata;
  ditunda sampai F10 + kredensial provider ada.
- F07 Reading Progress Sync (XL): DITAHAN — butuh keputusan backend owner
  (Firebase/server sendiri); tanpa keputusan ini fitur tidak bisa dibangun.
- F10 Metadata Enrichment (bagian provider): DITAHAN — butuh kredensial
  MangaBaka/TMDB owner; pengayaan dari sumber sudah ada (`UpdateMangaFromRemote`).
- M1 WatchTracker + M2 DI wiring TVmaze (Stage 4): tetap ditunda kecuali slice
  Stage 5 benar-benar membutuhkannya.
- F16/AniList/Jikan/mal-lookup/video player: tetap DITAHAN/DITOLAK seperti Stage 1.

**Pembagian kerja:** Batch 1 paralel — Agent 02 (F02 + F08) dan Agent 08
(fondasi v25 untuk F03). Batch 2 setelah batch 1 mendarat — Agent 02 (F03
domain/UI di atas v25 + F06 + F05 + F04). Review independen Agent 12 atas
semua slice, lalu fix round. JANGAN push tanpa perintah owner.

### Batch 1 — SELESAI SEBAGIAN (2026-12-07 ~07:19 WIB)

**Agent 08 — fondasi persistensi F03 (v25) SELESAI, head lokal `3311412b21`
(6 commit di atas `dc7c1ac154`, tree bersih, TIDAK push):** `25.sqm`
(25→26, aditif, indeks saja) + `collection_rule_evaluation.sq` (6 query) +
`CollectionRuleDefinition.kt` (rule JSON v1) + `CollectionRuleRepository` +
test migrasi/evaluasi + dokumentasi v25. `@Test` 272 → **294 (+22)**.
Koordinator memverifikasi dari disk: 6 commit + tree bersih + recount
`@Test` 294 + ktlint 1.8.0 0 pelanggaran pada 8 file yang diubah (jar
diunduh ulang dari Maven Central — `/tmp` sudah tidak menyimpan jar lama).
JVM test `CollectionRuleDefinitionTest` 10/10 diklaim Agent 08 (kotlinc +
JUnit5, pola Stage 3) — TIDAK dijalankan ulang koordinator; CI yang
memutuskan. Kompilasi `:data`/`:domain`/`:app` penuh + test migrasi JVM +
`verifySqlDelightMigration` + spotless + lint juga diputuskan CI.

**RATIFIKASI koordinator (penyimpangan kontrak dari brief):** Agent 08 TIDAK
membuat tabel `smart_collection` baru. Alasan terverifikasi dari disk:
kontrak Stage 2 (05 §4.8/§5.4 + DDL §5) sudah menetapkan `collection_rule`
(v24) sebagai tabel koleksi dinamis lengkap dengan `rule_json` berversi —
tabel kedua akan menjadi sumber kebenaran ganda (TASK_2 §1.3). v25 mengisi
celah yang sebenarnya ada: indeks evaluasi + model aturan + repo evaluate.
Keputusan ini DIRATIFIKASI. Catatan untuk Batch 2/UI: 05 §4.8 meminta
`rule_json` tak valid menampilkan state error yang jujur (bukan diam-diam
kosong) — UI F03 wajib merendernya begitu; `score` belum bisa dievaluasi
di v1 (skor hanya ada per tracker di `manga_track`).

**Agent 02 — slice F02 + F08: BERHENTI (bukan oleh koordinator).** Laporan
Agent 02 dihapus oleh safety classifier runtime sebelum sampai ke
koordinator; isinya tidak terlihat dan tidak dipulihkan. Sesuai instruksi
sistem, pekerjaan F02/F08 TIDAK dilanjutkan dalam bentuk apa pun oleh
koordinator (tidak di-delegasi ulang, tidak dibuat ulang, tidak
direkonstruksi). Di disk: TIDAK ADA commit Agent 02 (head tetap
`3311412b21` — hanya 6 commit Agent 08). Status F02/F08: belum dikerjakan,
menunggu keputusan parent/owner.

**Gradle lokal — pertanyaan terbuka untuk parent/owner:** Agent 08
mencatat 3 upaya gagal (wrapper timeout; daemon handshake 2x; `--no-daemon`
10m 11d lalu gagal konfigurasi "SDK location not found") dan menduga
perbaikan `ANDROID_HOME=~/workspace/toolchain/android-sdk`. Izin retry
sempat diminta dan timeout tanpa jawaban. Koordinator TIDAK menyetujui
retry sendiri — Gradle lokal tercatat BLOKIR permanen (DECISIONS.md #20);
CI tetap mesin verifikasi. Bila owner ingin retry lokal, itu keputusan
owner.

**Batch 2 (F03 domain/UI di atas v25 + F06 + F05 + F04) BELUM dimulai —
menunggu keputusan parent** atas penghentian F02/F08 di atas.

### Batch 1 — SELESAI + TERVERIFIKASI CI (2026-12-07 ~09:17 WIB)

**Dinyatakan SELESAI oleh parent.** Rangkaian penutup: push Batch 1
`0308cdf0`, CI run #23 (47724349702) SUCCESS ~10m 11s — 274 PASSED tercetak
(:domain 119, :data 19, :app 136; :core:common 23 FROM-CACHE), 0 FAILED —
**tapi APK run #23 RUSAK (crash launch, JANGAN disampaikan).** Dua cacat
ditemukan sesudahnya dan diperbaiki di disk: (1) crash WorkManager —
`App.onCreate` → `BackfillWorker.enqueue` → `getInstance()` throw karena
`App` tidak implement `Configuration.Provider` (auto-init hanya di proses
utama; aplikasi punya proses kedua `:error_handler`); fix commit lokal
`a77076b448` (App implement Configuration.Provider + test regresi
AppWorkManagerTest + CHANGELOG). (2) 13 test tidak pernah jalan di run #23
(11 `SmartCollectionEvaluationTest` + 2 `SeriesStatusTest`): korelasi 100%
— semua test :data yang jalan pakai `runTest`, kedua file yang hilang pakai
`runBlocking`; perbaikan: konversi 13 metode `runBlocking`→`runTest`,
commit lokal `a1634d8393` (2 file test saja, 0 kode produksi).
Keputusan owner 08:28 WIB: tunggu perbaikan 13 test, push bareng dengan
fix WorkManager. **Push gabungan BERHASIL ~09:10 WIB:** snapshot remote
`41ffe43dd6bdb946b5907dbc2cd17ad1b19bf240` (parent 0308cdf0, 5/5 blob
MATCH). **CI run #24 (47731772145) SUCCESS 9m 38s** — semua step hijau;
log via browser: 169 baris PASSED tercetak, 0 FAILED (:data 32, :app 137;
:core:common 23 + :domain 119 FROM-CACHE; total 311) — **13/13 test yang
dikonversi MUNCUL dan PASSED** (:data 19→32, korelasi runBlocking
TERBUKTI). **APK universal baru terverifikasi + diganti 09:17 WIB:**
`com.bacabareng.app` v1.0.0/1, minSdk 26, targetSdk 36, 4 ABI × 10 lib,
SHA-256 `fd4eb6666530c990197654c154efed46e18260bebc6039c1568a9ddb364bdbfb`
— di `~/workspace/your_files/BacaBareng-v1.0.0-universal-release.apk`.
Branch lokal diselaraskan ke `41ffe43d` (bersih, 0 diff).

### Batch 2 — DIMULAI 2026-12-07 ~09:19 WIB

Koordinator Agent 00 (baru). Urutan slice: F06 → F03 UI → F05 → F04
(nilai tertinggi + risiko terendah dulu; F06 tanpa migrasi, F03 di atas
fondasi v25). **F02/F08 TETAP DILARANG disentuh dalam bentuk apa pun.**
Ditahan: F01, F07, F10 provider, M1/M2, F16/AniList/Jikan/mal-lookup/
video player. Tiap slice: implementasi → review independen → fix round →
commit lokal, tanpa push (menunggu perintah owner).

**F06 Smart Page Preloading — SELESAI + REVIEW LOLOS (2026-12-07 ~09:38 WIB).**
Implementor Agent 02, commit lokal `9e7ae3e4a0` (11 file +387/−19):
`PagePreloadPlanner` murni (arah baca, batas pref `preloadPagesAhead`
default 5 range 1–10, jendela metered 4 halaman) dipakai
`HttpPageLoader.loadByRollingChunked`; `canLoadAhead()` + WiFi-only tetap
dihormati; tanpa migrasi/dependensi baru. @Test 295→**309 (+14)**,
0 `runBlocking`; koordinator verifikasi dari disk: ktlint 1.8.0 0 temuan,
secret-grep bersih. **Review independen Agent 12: PASSED WITH NOTES,
0 blocker** — planner disimulasikan ulang dan cocok dengan 11 ekspektasi
+ edge case; wiring `ReaderViewModel`→`ChapterLoader`→`HttpPageLoader`
benar; kriteria (1)+(2) terpenuhi; kriteria (3) diluruskan (bukan nol
preload saat metered, melainkan hanya halaman berdekatan — sesuai
perilaku lama + string summary yang ada). Minor 1 (kata-kata kriteria (3)
di 02) DIPERBAIKI koordinator di commit ini; minor 2 (test loader pakai
waktu nyata di `runTest` — risiko flake rendah) + minor 3 (celah cakupan
test wiring arah/limit) dicatat, tidak menghalangi. Belum terverifikasi:
kompilasi penuh + eksekusi `HttpPageLoaderTest` + uji perangkat (CI yang
memutuskan).

**F03 Smart Collections domain+UI — SELESAI + REVIEW LOLOS (2026-12-07 ~09:51 WIB).**
Implementor Agent 02, commit lokal `ebf27dd256` (29 file +1922/−1):
domain `SmartCollectionContents` (Populated/Empty/InvalidRule — rule rusak
tampil sebagai error jujur) + 5 interactor + `CollectionRuleDefinition.toJson()`,
query `libraryByIds` baru di `libraryView.sq` (tanpa perubahan skema),
rute `SmartCollectionsRoute`/`SmartCollectionRoute` + layar daftar/isi/editor
predikat 6 field (tanpa `score`) + titik masuk "Koleksi pintar" di
`SettingsLibraryScreen` (tanpa tab ke-6), 21 string + 1 plural ID+EN.
@Test 309→**325 (+16)**, 0 `runBlocking`; koordinator verifikasi dari disk:
ktlint 1.8.0 0 temuan, secret-grep bersih, `score` hanya di komentar
penjelas. **Review independen Agent 12: PASSED WITH NOTES, 0 blocker** —
domain jujur (InvalidRule tanpa pemanggilan manga), editor hanya 6 field,
`libraryByIds` benar (scope pustaka + guard empty), navigasi benar,
test menguji klaimnya, backup Proto 109 utuh tanpa nomor baru.
Temuan minor: M1 (Populated kosong → blank) + M3 (SOURCE kosong tanpa
penjelasan) + M4 (toJson tak normalkan versi) + M5 (parser tak trim genre)
+ M6 (cast tak-terperiksa) — diperbaiki di fix round (agen dikerahkan);
M2 (isi tidak reaktif live — refresh hanya saat dibuka ulang) DITUNDA
dengan alasan tertulis (evaluasi-on-read adalah desain Batch 1 yang
disahkan; langganan flow pustaka = perubahan arsitektur di luar scope
slice). Belum terverifikasi: kompilasi penuh + codegen SQLDelight/Metro/MR
+ UI perangkat (CI yang memutuskan).

**F03 fix round — SELESAI (2026-12-07 ~09:54 WIB).** Commit lokal
`691403b5af` (8 file +105/−53): M1 (load kosong → `Empty`, + test), M3
(penjelasan saat kondisi SOURCE tak bisa dibuat, +1 string ID+EN), M4
(`toJson()` selalu tulis `CURRENT_VERSION`, + test), M5 (parser trim
genre, + test), M6 (`when` exhaustive ganti cast). @Test total 341
(+3 fix round + 13 dari commit F05 yang mendarat paralel). Koordinator
verifikasi dari disk: ktlint 1.8.0 0 temuan, secret-grep bersih. M2 tetap
ditunda (alasan di atas).

**F05 Reading Profiles — SELESAI (2026-12-07 ~10:15 WIB).** Implementor
Agent 02, 6 commit lokal (`016ca74d53` → `2513ee1e9e`, 28 file unik
+1598/−39): skema `settings_json` v1 berversi (parser tidak pernah throw;
8 field masuk v1 — readingMode, imageScaleType, zoomStart, cropBorders,
cropBordersWebtoon, webtoonSidePadding, navigationModePager,
navigationModeWebtoon — semua punya jalur apply per-judul yang jujur;
tema/kecerahan/color filter/dll KELUAR v1 dan didokumentasikan, bukan
dipura-pura); resolver precedence `viewerFlags` > profil > global; hapus
profil → kembali ke global (bukan default pabrik); profil tidak pernah
menulis `viewerFlags`; repo ditambah lookup/update/unassign + query
`updateProfile`; UI daftar+editor profil di Settings → Reader + picker
di sheet reader (chip mode efektif); `is_default` tidak dipakai v1
(didokumentasikan); `ReaderPreferences.kt` tidak diubah; tanpa perubahan
skema, tanpa nomor Proto baru (Proto 111 sudah mencakup). @Test 325→
**355 (+27 F05)**, 27/27 PASS dieksekusi lokal (kotlinc 2.5.0 + JUnit
Platform 6.1.3); koordinator verifikasi dari disk: ktlint 1.8.0
0 temuan, secret-grep bersih, 0 `runBlocking`. Catatan: pemilih profil
di detail manga BELUM dibangun (brief membolehkan "dan/atau di reader")
— tindak lanjut kecil bila diinginkan. Review independen Agent 12
sedang berjalan. Belum terverifikasi: kompilasi penuh (khususnya wiring
Metro + codegen SQLDelight `updateProfile` + Compose UI baru) + uji
perangkat (CI yang memutuskan).

**F05 review independen Agent 12: PASSED WITH NOTES, 0 blocker
(2026-12-07 ~10:18 WIB).** Skema v1 jujur dan konsisten (8 field, jalur
apply terverifikasi per field, rentang parser cocok sumber kebenaran UI);
invarian precedence benar di dua implementasi; hapus profil → global
(FK cascade + test anti-default-pabrik); repository konsisten; UI sesuai
brief; test 27 semua `runTest`; string 15/15 selaras; backup Proto 111
utuh; pemilih profil di detail manga dinilai tindak lanjut yang sah
(bukan celah penerimaan). Temuan minor: M1 (klaim "parse never throws"
SALAH untuk nilai objek/array/null — jalur crash di layar daftar) +
M3 (hint tak menyebut baris lain mengedit global) + M4 (InvalidSettings
→ toast nama-salah) + M5 (update/delete id asing diam-diam sukses) —
diperbaiki di fix round (agen dikerahkan); M2 (precedence diduplikasi,
interactor resolver tak dipakai produksi) + M6 (daftar dimuat sekali
saat init) — TIDAK di-refactor, didokumentasikan sebagai batasan di
data-migrations-sync.md (resolver = API publik untuk pemakai mendatang,
mis. picker detail manga). M7 hanya catatan lingkup. Klaim "27/27 PASS
lokal" tidak diverifikasi reviewer dari disk (hanya jumlah/bentuk test)
— eksekusi urusan CI.

**F05 fix round — SELESAI (2026-12-07 ~10:21 WIB).** Commit lokal
`5dffff3c33` (11 file +130/−57): M1 (seluruh badan `parse` dibungkus
try/catch — `parse` kini benar-benar tidak pernah throw, + test nilai
objek/array/null), M3 (string hint baru khusus reader sheet —
`reading_profile_reader_hint` — string bersama tidak diubah karena juga
dipakai dialog editor; klaim dokumen diperbaiki), M4 (InvalidSettings →
toast sendiri memakai string yang sudah ada), M5 (update/delete id asing
→ `NotFound`, + test). M2 + M6 didokumentasikan sebagai batasan di
data-migrations-sync.md (bukan di-refactor). @Test total **358 (+3)**;
koordinator verifikasi dari disk: ktlint 1.8.0 0 temuan, secret-grep
bersih; konstruksi `return try` + non-local `return null` di `parse`
diperiksa dan sah di Kotlin (`let` inline). Belum terverifikasi:
kompilasi penuh + suite domain + `MR.strings` string baru (CI yang
memutuskan).

**F04 Advanced Download Manager — SELESAI (2026-12-07 ~10:33 WIB).**
Implementor Agent 02, 8 commit lokal (`e84b94b9f3` → `02a44183eb`, 23 file
+1009/−38): estimasi penyimpanan jujur (`DownloadEstimator` murni —
halaman diketahui hanya bila daftar halaman sudah diambil, rata-rata
byte/halaman disampel dari chapter sama di disk, byte parsial
dikurangkan, tak diketahui = null + `unknownChapterCount`, tanpa
menyentuh jaringan); retry yang ada kini terlihat (`DownloadRetryPolicy`
— retry 3× 2/4/8 detik yang sudah ada di `downloadImage` kini dinamai +
`retryAttempts`/`errorMessage` ditulis di semua jalur gagal dan tampil
di antrean); kontrol per-sumber (`perSourceChapterLimit`, default 2,
slider 1–5; batas global 5/5 tidak berubah); pause/lanjut per-item
(state baru `Download.State.PAUSED(5)` — nilai 5 menjaga perbandingan
status yang ada; pause bertahan restart via `DownloadStore`
SharedPreferences `paused_chapter_ids`, BUKAN Room); WiFi gate murni
(`networkBlock()` di `DownloadWorker`); banner estimasi + indikator
PAUSED + aksi pause/resume di antrean dan daftar chapter; 8 string baru
ID+EN. @Test 358→**379 (+21 F04)**; koordinator verifikasi dari disk:
ktlint 1.8.0 0 temuan, secret-grep bersih (satu false positive
`IconButtonTokens`), 0 `runBlocking`. Koreksi gap doc terbukti dari
kode: klaim "tidak ada retry" SALAH (retry sudah ada di level gambar
halaman — yang hilang adalah keterlihatannya); estimasi 0 hit BENAR;
kontrol per-sumber + pause per-item BENAR hilang. Tanpa perubahan
skema, tanpa dependensi baru. Belum terverifikasi: kompilasi penuh +
eksekusi 21 test + UI perangkat + `selectNextDownload`/join-wait
per-sumber + pemulihan pause saat restart (CI + device yang memutuskan).
Review independen Agent 12 sedang berjalan.

**F04 review independen Agent 12: PASSED WITH NOTES, 0 blocker
(2026-12-07 ~10:36 WIB).** Estimasi jujur (murni, tanpa jaringan,
keempat keadaan banner benar); koreksi gap doc soal retry benar
(`DownloadRetryPolicy` dipakai di satu-satunya tempat, tanpa duplikat);
pause per-item benar (PAUSED(5) dikecualikan kedua perbandingan status,
persistensi SharedPreferences, pemangkasan entri basi); kontrol
per-sumber benar (logika join-wait ditelaah statis — belum terbukti
runtime, tanpa test cabang itu); WiFi gate murni; `when` exhaustive
(kecuali satu `else` — M5); test 21/21 tanpa `runBlocking`; string 8/8
selaras; kriteria penerimaan (1)–(4) terpenuhi. Temuan minor: M1 (id
pause basi di `removeAll`) + M2 (`remainingBytes` kurang hitung) + M5
(`else` menelan cabang) + M6 (`retryAttempts` basi saat stop jaringan)
+ M8 (`startLocked` true sia-sia bila hanya PAUSED) + M4 (banner bisa
basi — bila tanpa restrukturisasi) — diperbaiki di fix round (agen
dikerahkan); M3 (bias sampel estimasi) + M7 (limit dibaca sekali per
source job) — didokumentasikan sebagai batasan (M3/M7 mengikuti pola
yang sudah ada).

**F04 fix round — SELESAI (2026-12-07 ~10:47 WIB).** Commit lokal
`1053702006` (5 file +61/−4): M1 (prune id pause di `removeAll` +
`updateQueue`), M2 (sisa dijumlah per chapter estimable, clamp ≥ 0),
M5 (`statusText` exhaustive tanpa `else`), M6 (reset `retryAttempts`
di `stopLocked`). @Test total **381 (+2)**; 9/9 test estimator
dieksekusi lokal (kotlinc + JUnit Platform Console); koordinator
verifikasi dari disk: ktlint 1.8.0 0 temuan, secret-grep bersih. M4
(banner bisa basi) TIDAK diperbaiki — dibuktikan butuh restrukturisasi
emisi state (StateFlow tidak mengemisikan list baru berisi sama;
`touchQueue()` tidak efektif untuk alasan yang sama — temuan sampingan:
nudge `resumeDownload` juga tidak efektif, tidak diubah); M8 TIDAK
diubah (satu-satunya pemanggil `start()` adalah `DownloadWorker.doWork`,
`false` → `Result.failure()` — antrean paused-only bukan kegagalan);
M3 + M7 didokumentasikan sebagai batasan.

### Batch 2 — SELESAI DI DISK (2026-12-07 ~10:47 WIB), BELUM PUSH

**Dinyatakan SELESAI oleh koordinator.** Head lokal `1053702006`
(parent `41ffe43d` = remote main; Batch 2 = 26 commit lokal di atasnya:
4 slice + 3 fix round + 6 commit pencatatan koordinator §15). Tree
bersih. **@Test 295 → 381 (+86)** — F06 +14, F03 +16, F03 fix round +3,
F05 +27, F05 fix round +3, F04 +21, F04 fix round +2. ktlint 1.8.0
0 temuan di setiap slice + fix round (dijalankan ulang koordinator dari
disk); secret-grep 0 di semua diff; 0 `runBlocking` di test baru;
0 test dilemahkan/dihapus; 0 perubahan `.sqm` (skema v26 tidak berubah);
0 modul/dependensi baru; 0 sentuhan F02/F08, SEC-01, kontrak frozen.
Review independen Agent 12: F06, F03, F05, F04 semua PASSED WITH
NOTES, 0 blocker; semua temuan minor diperbaiki atau didokumentasikan
dengan alasan tertulis.

**Yang BELUM terverifikasi (CI yang memutuskan):** kompilasi Gradle
penuh + Metro graph + codegen SQLDelight/MR.strings + suite lengkap
(termasuk 86 test baru) + spotless + lint + verifySqlDelightMigration
+ APK universal. Gradle lokal tetap BLOKIR permanen (DECISIONS.md #20).

**Ditunda/didokumentasikan (bukan hilang):** F03 M2 (isi koleksi tidak
reaktif live); F05 picker profil di detail manga (tindak lanjut kecil);
F05 M2 (resolver sebagai API publik; ViewModel precedence inline) + M6
(daftar dimuat sekali per sesi reader); F04 M4 (banner bisa basi +
`touchQueue()` tidak efektif) + M3 (bias sampel estimasi) + M7 (limit
dibaca sekali per source job) + M8 (worker dimulai sia-sia bila hanya
PAUSED); F02/F08 TETAP DILARANG disentuh; ditahan F01, F07, F10
provider, M1/M2 Stage 4, F16/AniList/Jikan/mal-lookup/video player.

**Langkah berikut:** keputusan push owner (kartu persetujuan connector,
prosedur snapshot seperti Batch 1) → monitor CI di SHA penuh → bila
hijau, APK universal baru → baru Batch 3/Stage 6. JANGAN push tanpa
perintah owner.

## 16. Adendum Stage 6 — fitur anime F11–F18 (DIMULAI 2026-12-07 ~17:55 WIB)

Perintah owner: "Kerjakan Selanjutnya" 17:55 WIB (TASK_1.md di-upload
ulang — file yang sama). Koordinator: Agent 00.

**Baseline Stage 6 (terverifikasi koordinator dari disk):** local main =
remote main = `23d1917e4b58d509296e15a443500ece9b3429ab` (fix run #25),
tree bersih. CI run #26 HIJAU PENUH (47801252500, 17/17 step): :data
35/35 PASSED (LibraryMangaByIdsTest 3/3), :app 174 PASSED, 0 FAILED;
:core:common + :domain FROM-CACHE (total suite 397 tidak tercetak di log
run ini — hanya 209 yang dieksekusi ulang). `@Test` dihitung ulang dari
disk: **381**. APK universal run #26 terverifikasi aapt2 + di-deliver ke
owner (98.779.544 byte, SHA-256 `f32fe06d…`, 4 ABI × 10 lib, minSdk 26,
targetSdk 36). Skema v26 (`.sqm` 1–25 lengkap).

**Koreksi lokasi skills repo:** `~/workspace/BacaBareng/.agents/skills/`,
`Docs/AgentSkills/`, dan `SKILL.md` root TIDAK ADA di repo ini (yang ada
di HariMu, bukan BacaBareng). Peta skills yang berlaku: `docs/
SKILLS-FEATURE-EXPANSION.md` + `~/workspace/skills-all/` +
`~/workspace/mdskills/` + `~/workspace/custom-skills/
android_phase_ci_verification/SKILL.md` (wajib). JANGAN pakai
api-endpoint-creator (quarantined).

**Rekonsiliasi scope F11–F18 (terverifikasi dari disk oleh koordinator):**
- Fondasi Stage 3 SUDAH ada dan JANGAN dibangun ulang: model
  `AnimeSeries/AnimeSeason/AnimeEpisode/AnimeTrack` + `DramaTrack`
  (`domain/anime/model/Anime.kt`, `domain/drama/model/Drama.kt`),
  `AnimeRepository` (interface lengkap: `insertSeries`,
  `getSeriesByProviderRemoteId`, `markEpisodeWatched` + re-evaluasi
  aturan selesai §4.5a dalam transaksi yang sama, `setUserStatus`
  dengan aturan selesai ketat, `setFavorite`, `getLibrary`,
  `getTracks`/`upsertTrack`), `WatchStatus` + `MediaId` + `MediaKind`
  (`domain/media/Media.kt`), tabel v23 (`anime_series/season/episode/
  track` + cermin drama), `BackfillWorker` + penautan Anoboy/Jucelebrity
  satu-per-satu (D-06), `CompletionRule` + `TitleNormalizer`.
  Yang BELUM ada: interface `WatchTracker` (M1), repository track
  anime/drama terpisah (hanya `TrackRepository` manga yang ada),
  DI wiring TVmaze (M2), query kalender (`getUpcoming` episode anime —
  tidak ada di `.sq` anime), layar anime apa pun (0 layar detail/
  watchlist/kalender anime; Anoboy masih tampil sebagai manga).
- **TvMazeProvider HANYA melayani DRAMA** (`supportedTypes = {DRAMA}`;
  `searchCatalog` + `getSeasonal` menolak non-DRAMA; KDoc file
  menegaskan "it is not an anime basis"). Jadi TVmaze TIDAK melayani
  katalog anime F11 maupun kalender musiman anime F13 — keduanya tetap
  butuh provider anime (AniList/Jikan/TMDB/MangaBaka) yang semuanya
  masih tertahan (lihat di bawah). M2 tetap dikerjakan Batch 1 karena
  wiring-nya adalah prasyarat pola registry + melayani drama (Stage 7)
  dan F13 drama.
- **F14 Episode Tracking (M, Wave B) — BISA local-first:** repo sudah
  punya `markEpisodeWatched` + aturan selesai; slice = interactor +
  UI daftar episode + filter + rewatch, tanpa provider, tanpa migrasi
  (kemungkinan besar). Migrasi `chapter.read` Anoboy → progres episode
  diputuskan Agent 08 di slice ini (jangan otomatis tanpa konfirmasi).
- **F15 Anime Watchlist (S, Wave B) — BISA local-first:** repo sudah
  punya `setUserStatus` + `setFavorite` + `getLibrary`; slice =
  interactor + UI watchlist + filter/sort status, tanpa provider.
- **F11 Anime Catalog (L, Wave B) — SEBAGIAN BISA:** katalog lokal +
  detail anime + daftar episode + penautan favorit Anoboy lama (D-06)
  BISA dibangun; bagian provider (pencarian/metadata AniList/Jikan/
  TMDB/MangaBaka) DITAHAN sampai kredensial/izin ada. Kriteria
  penerimaan (1) "cari One Piece → detail studio/genre/musim" HANYA
  bisa dipenuhi penuh bila provider ada — dicatat sebagai batasan
  slice, bukan dipura-pura terpenuhi dari Anoboy.
- **F13 Seasonal Anime Calendar (M, Wave B) — SEBAGIAN BISA:**
  kalender dari `anime_episode.air_date` lokal + `state_next_airing`
  BISA dibangun (butuh query baru + repo method); daftar musiman dari
  provider DITAHAN (TVmaze DRAMA-only; AniList/Jikan tertahan). TBA +
  zona waktu (WIB vs JST) wajib benar sejak awal.
- **F12 Anime Tracker Hub (L, Wave B) — FONDASI LOKAL SAJA:**
  `WatchTracker` (M1) + `AnimeTrackRepository`/`DramaTrackRepository`
  lokal + pemetaan status per tracker (data, tanpa jaringan) BISA
  dibangun; adapter remote (MAL/Kitsu/Shikimori/Bangumi) DITAHAN —
  gate = aplikasi OAuth owner terdaftar (Kitsu tidak bisa diregistrasi
  — pasangan default docs + gate Agent 11). Pemicu §8.4 tetap berlaku:
  Agent 04 wajib menguji tukar code DAN refresh MAL client_id-only
  terhadap endpoint resmi sebelum flow tulis MAL dirilis.
- **F18 Anime–Manga Relationship Graph (L, Wave D) — SEBAGIAN BISA:**
  tabel `media_relation` (v22) sudah ada; penautan manual oleh pengguna
  (relasi = data pengguna, 05 §6) BISA dibangun; relasi dari provider
  (AniList `relations`/MangaBaka cross-ID) DITAHAN. Title-only matching
  TETAP DILARANG.
- **F17 Anime Recommendation Engine (L, Wave E) — SETELAH F11:**
  rekomendasi lokal yang bisa dijelaskan (genre/tag/relasi lokal) +
  opt-out wajib BISA dibangun; rekomendasi provider DITAHAN (AniList).
  Tanpa provider, fallback lokal wajib ada (bukan section kosong).
- **F16 Airing Notifications — DITAHAN** (Stage 1): butuh F13 stabil +
  job berkala + izin notifikasi. Kolom `user_notify_airing` sudah ada
  di v23 (default 0) — jangan aktifkan.

**DITAHAN / DIBLOKIR (jangan dibangun diam-diam):** F16; AniList di
F11/F12/F13/F17/F18 (ToS §5, butuh izin tertulis owner ke
contact@anilist.co); Jikan sebagai jalur utama (fallback saja, perlu
approval Agent 11 per fitur); TMDB key + OAuth MAL/Shikimori/Bangumi/
MangaBaka owner (belum ada — lihat `stage4-owner-checklist.md`);
mal-lookup REJECTED; video player/streaming/download DITOLAK;
F02/F08 DILARANG disentuh; SEC-01 DIBIARKAN; kontrak frozen;
tanpa modul Gradle baru (ADR-006); arsitektur 3 agregat (ADR-001–006).

**Rencana batch Stage 6 (tiap batch: implementasi → review Agent 12 →
fix round → commit lokal, TANPA push):**
- Batch 1 (ini): §16 ini + **M1** (Agent 08: putuskan model
  `WatchTrack` + definisikan `WatchTracker` di `domain/provider/`,
  mengikuti 03 §6.3 — `AnimeTrack`/`DramaTrack` sudah ada sebagai
  model tulis terpisah, jadi keputusan intinya: apakah port memakai
  satu `WatchTrack` dengan `MediaId` + mapper, atau dua set metode
  per media) + **M2** (Agent 09: DI wiring TvMazeProvider +
  ProviderCache + `createTvMazeOkHttpClient` per provider-tvmaze.md
  §9 + registry provider, tanpa konsumen palsu).
- Batch 2: F14 + F15 (local-first; repo sudah siap).
- Batch 3: F11 lokal (detail + episode + penautan Anoboy) + F13
  lokal (kalender dari air_date + query baru).
- Batch 4: F12 fondasi lokal (repo track + pemetaan status) + F18
  penautan manual; F17 setelah F11 (rekomendasi lokal + opt-out).

**Stage 5 leftovers — disposisi:** F03 M2 (isi koleksi tidak reaktif
live) — tetap ditunda, alasan tertulis di §15 (evaluasi-on-read
adalah desain yang disahkan); F05 picker profil di detail manga +
M2/M6 — tindak lanjut kecil, BUKAN bagian Stage 6 (catat tetap
tertunda); F04 M4 (banner bisa basi + `touchQueue()` tidak efektif)
+ M3/M7/M8 — tetap ditunda dengan alasan tertulis di §15; TIDAK ada
yang hilang tanpa jejak.

**Pembagian kerja Batch 1:** Agent 08 (M1, pemilik domain/skema) dan
Agent 09 (M2, pemilik adapter TVmaze) paralel — file tidak tumpang
tindih (M1 di `domain/`, M2 di `app/`). Review independen Agent 12
atas keduanya. JANGAN push tanpa perintah owner.

### Batch 1 — SELESAI DI DISK (2026-12-07 ~18:20 WIB), BELUM PUSH

**Dinyatakan SELESAI oleh koordinator.** Head lokal `c4ee8d5400`
(parent `23d1917e` = remote main; Batch 1 = 5 commit lokal di atasnya:
§16 + M1 + M2 (2 commit) + fix round). Tree bersih. **@Test 381 →
397 (+16)** — M1 +11, M2 +5, fix round +0. ktlint 1.8.0 0 temuan di
setiap langkah (dijalankan ulang koordinator dari disk); secret-grep 0;
0 `runBlocking` di test baru; 0 test dilemahkan/dihapus; 0 perubahan
`.sqm` (skema v26 tidak berubah); 0 modul/dependensi baru; 0 sentuhan
F02/F08, SEC-01, kontrak frozen.

**M1 — WatchTracker (Agent 08, commit `92be376347`, 4 file +503):**
keputusan opsi (b) — dua set metode per media (`AnimeTrack`/
`DramaTrack`), TANPA model `WatchTrack` baru, TANPA `MediaId` di jalur
tulis. Alasan: draf §6.3 (satu `WatchTrack`) bertentangan dengan 03
§4.3 (MediaId bukan parameter tulis) + §11 (tulis polimorfik ditolak);
jalur baca boleh polimorfik (`WatchTrackSearch` read-only + `MediaKind`).
Aturan dipin: idempotent, tidak pernah auto-complete, NONE tanpa
padanan remote. 11/11 test hijau lokal (kotlinc+JUnit5) + revert-to-red
terbukti. Penyimpangan draf dicatat: `MediaType`→`MediaKind`,
`TrackSearch` (di `:app`, satuan chapter) → `WatchTrackSearch`,
status track `Int` native, tanpa `totalEpisodes` di track.

**M2 — DI wiring TVmaze (Agent 09, commit `67e6340591` + `2dab0f5808`,
5 file +182):** `MetadataProviderRegistry` (hanya TVmaze;
`providerFor(ANIME/MANGA)` = null — TVmaze bukan basis anime),
`providesProviderCache` (`cacheDir/provider_cache` + indeks
`noBackupFilesDir`, TTL 60 menit `TvMazeApi.METADATA_TTL`) +
`providesTvMazeProvider` (UA `BacaBareng/<BuildConfig.VERSION_NAME>`),
eksposur di `AppGraph`, 5 test baru, §9 provider-tvmaze.md diperbarui.
30/30 hijau lokal (25 regresi + 5 baru). 0 perubahan adapter TVmaze.

**Review independen Agent 12: PASSED WITH NOTES, 0 blocker.** Semua
klaim implementor diverifikasi dari disk (termasuk eksekusi test
sendiri: M1 11/11 + revert-to-red 10/11, M2 30/30; `@Test` 397
dihitung ulang; ktlint 0 atas 7 file). 8 minor m1–m8: fix round
(commit `c4ee8d5400`, 6 file +28/−9) menutup m1 (KDoc search tidak
di-gate `supportsType`), m5 (`tvMazeProvider` → `private val`), m6
(literal `60.minutes` → `TvMazeApi.METADATA_TTL` di helper test), m7
(bullet `WatchTracker` basi di §9 diperbaiki), m8 (wording indeks
ChapterCache diluruskan); m2/m3/m4 (celah cakupan overload drama,
monotonisitas, `totalEpisodes = null` di `WatchTrackSearch`)
didokumentasikan di `data-migrations-sync.md` sebagai pekerjaan
Batch 4. `WatchTrackerRegistry` (§6.3, registry tracker) masih belum
ada — tetap pekerjaan Batch 4, bukan duplikasi `MetadataProviderRegistry`.

**Yang BELUM terverifikasi (CI yang memutuskan):** codegen Metro
(validasi graph + `@Provides` baru), kompilasi Gradle penuh `:app` +
`:domain`, suite lengkap 397 test, spotless, lint. Gradle lokal tetap
BLOKIR permanen (DECISIONS.md #20).

**Langkah berikut:** Batch 2 (F14 + F15 local-first) — koordinator
mengerahkan setelah laporan Batch 1 ini; push Batch 1 menunggu
perintah owner (kartu persetujuan connector, prosedur snapshot).

### Batch 2 — DIMULAI 2026-12-07 ~18:21 WIB

Perintah owner: "Ya Kerjakan Selanjutnya" 17:55 WIB. Koordinator:
Agent 00. Head awal `8173cb59a4` (Batch 1, tree bersih).

**Koreksi metode hitung @Test (terverifikasi koordinator dari disk):**
`@Test` kanonik = **397** — hanya direktori `src/test`
(`find . -path "*/src/test/*" -name "*.kt" | xargs grep -h -o
"@Test" | wc -l` = 397; per modul: app 163, domain 176, data 35,
core/common 23). Grep seluruh repo menghasilkan 403 karena 6 hit
`@Test` di `baseline-profile/src/main` (generator/benchmark, bukan
unit test). Semua hitungan Batch 2 memakai metode kanonik 397.

**Pembagian kerja (kepemilikan file eksklusif, tanpa tumpang tindih):**
- Fase A — Agent 08 (F14 domain SAJA, tanpa UI): keputusan rewatch
  + keputusan migrasi Anoboy + interactor episode + test. Milik:
  `domain/anime/**`, `data/anime/**`, `anime_episode.sq`, test anime.
- Fase B (setelah Fase A mendarat) — Agent 02 (F14 UI + F15 penuh):
  UI daftar episode + UI watchlist + interactor F15 + query
  `getWatchlist` + string + CHANGELOG. Milik: seluruh UI anime +
  AppNavGraph + interactor F15. Alasan serial: F14 UI + F15 sama-sama
  butuh `AnimeRepository` dan AppNavGraph — dua agen paralel di file
  yang sama akan mengontaminasi commit satu sama lain di satu working
  tree.
- Review independen Agent 12 atas tiap slice, lalu fix round.
  JANGAN push tanpa perintah owner.

**Yang ditahan Batch 2 (jangan dibangun diam-diam):** F16; AniList;
Jikan primer; kredensial owner TMDB/OAuth; mal-lookup; video player;
F02/F08 DILARANG; SEC-01 DIBIARKAN; m2/m3/m4 (WatchTracker, Batch 4);
`WatchTrackerRegistry` (§6.3, Batch 4).

### Batch 2 — SELESAI DI DISK (2026-12-07 ~19:31 WIB), BELUM PUSH

**Dinyatakan SELESAI oleh koordinator.** Head lokal `6cf32efd93`
(parent `23d1917e` = remote main; Batch 2 = 16 commit lokal di atas
`8173cb59a4`: 1 pembukaan koordinator + F14 domain 4 + F14 UI/F15 3
+ fix round #1 6 + fix round #2 2 — ditambah commit penutup ini).
Tree bersih. **@Test 397 → 445
(+48)** — F14 domain +12, F14 UI/F15 +26, fix round #1 +9, fix
round #2 +1. ktlint 1.8.0 0 temuan di setiap langkah (dijalankan
ulang koordinator dari disk); secret-grep 0; 0 `runBlocking` di test
baru; 0 test dilemahkan/dihapus; 0 perubahan `.sqm` (skema v26 tidak
berubah); 0 modul/dependensi baru; 0 sentuhan F02/F08, SEC-01,
kontrak frozen (kecuali penambahan metode repo yang diizinkan).

**F14 Episode Tracking — SELESAI.** Interactor episode + progres
(regular saja, spesial dikecualikan) + rewatch (`markEpisodeRewatched`
baru: `user_rewatch_count` +1, `user_watched` tidak disentuh) + UI
daftar episode (filter, tandai, rewatch, chip status — COMPLETED
yang ditolak tampil lewat toast alasan) + layar NotFound. Keputusan:
TIDAK ada migrasi Anoboy otomatis (D-06; pencocokan judul-saja
dilarang invarian F18). Kriteria (1)–(4) terpenuhi (verifikasi
Agent 12).

**F15 Anime Watchlist — SELESAI.** Query `getWatchlist`
(`user_status != 0`, daftar berbeda dari `getLibrary` favorit) +
`getWithoutStatus` + interactor filter/sort + layar watchlist (titik
masuk tab Lainnya, tanpa tab ke-6) + seksi "Tertaut — belum ada
status" (perbaikan B1: jalan masuk status pertama) + status tracker
tampil terpisah, tidak pernah ditulis. Kriteria (1)–(3) terpenuhi
(verifikasi Agent 12). Batasan jujur: serial masuk watchlist hanya
bila sudah ada di DB lokal (hari ini praktis hanya via restore;
penautan UI datang Batch 3/F11); tanpa feed live (muat saat dibuka +
sesudah aksi); persen hanya bila total provider diketahui.

**Review independen Agent 12 (tiga putaran):** ronde 1 FAILED (B1
blocker: watchlist tanpa jalan masuk — navigasi melingkar + string
empty-state berjanji palsu); fix round #1 menutup B1 (seksi tertaut)
+ M1/M2/M3/M7; re-review FAILED (B2 blocker baru: catch
`NoSuchElementException` tidak pernah menangkap serial-hilang
produksi — `awaitAsOne()` melempar NPE → crash; N1 angka
revert-to-red salah); fix round #2 menutup B2 (`getSeriesById`
melempar `NoSuchElementException` eksplisit + test data
`AnimeSeriesByIdTest`) + N1 (5 gagal/37 lolos); **re-review final
PASSED WITH NOTES** — B2 + N1 tertutup (bytecode `awaitAsOne`
diverifikasi sendiri reviewer; rantai NotFound ujung-ke-ujung;
harness 42/42 hijau). Catatan baru N2/N3 (bukan blocker, tindak
lanjut Stage 7 yang tercatat di data-migrations-sync.md):
`getEpisodeById`/`markEpisodeWatched` (`executeAsOne()` → NPE) +
`ViewModel.setStatus()` tanpa pelindung — ketiganya + cermin drama
`getShowById` wajib ditutup bersamaan di Stage 7.

**Yang BELUM terverifikasi (CI yang memutuskan):** kompilasi Gradle
penuh + Metro graph + codegen SQLDelight/MR + suite lengkap 445 +
`AnimeWatchlistQueryTest`/`EpisodeRewatchTest`/`AnimeSeriesByIdTest`
vs SQLDelight nyata + tampilan Compose di device. Gradle lokal tetap
BLOKIR permanen (DECISIONS.md #20). Catatan infra: `/tmp` terhapus
total saat runtime restart di tengah Batch 2 — harness + kotlinc +
ktlint 1.8.0 kini di lokasi persisten (`~/workspace/f15-harness/`,
`~/workspace/toolchain/kotlinc/`, `~/workspace/toolchain/ktlint/`).

**Ditunda/didokumentasikan (bukan hilang):** m2/m3/m4 (WatchTracker,
Batch 4); `WatchTrackerRegistry` (§6.3, Batch 4); F03 M2; F05 picker
profil di detail manga + M2/M6; F04 M4/M3/M7/M8; F02/F08 TETAP
DILARANG; ditahan F01, F07, F10 provider, F16/AniList/Jikan/
mal-lookup/video player; N2/N3 + `getShowById` (Stage 7).

**Langkah berikut:** keputusan push owner (kartu persetujuan
connector, prosedur snapshot seperti Batch 1/Stage 5) → monitor CI
di SHA penuh → bila hijau, APK universal baru → baru Batch 3
(F11 lokal + F13 lokal). JANGAN push tanpa perintah owner.

### Batch 3 — DIMULAI 2026-12-07 ~20:54 WIB

Perintah owner: "LANJUTKAN TUGAS BERIKUTNYA" 20:54 WIB (TASK_1.md
di-upload ulang — file yang sama). Koordinator: Agent 00. Head awal
`54f5de87` (Stage 6 Batch 1+2, tree bersih, CI run #27 HIJAU PENUH:
461 PASSED, 0 FAILED di log).

**@Test kanonik awal: 445** (metode kanonik §16 Batch 2: hanya
direktori `src/test`).

**Pembagian kerja (kepemilikan file eksklusif, tanpa tumpang tindih):**
- Fase A — Agent 08 (F11 domain/data + F13 domain/data, tanpa UI):
  interactor detail anime + jalur baca manga tertaut + query kalender
  `getUpcomingEpisodes` + interactor kalender + test. Milik:
  `domain/anime/**`, `data/anime/**`, `anime_episode.sq`,
  `anime_series.sq` bila perlu, `media_relation.sq` bila perlu,
  test anime. Alasan serial: F11 UI + F13 UI sama-sama butuh
  interactor + AppNavGraph — dua agen paralel di file yang sama akan
  mengontaminasi commit satu sama lain di satu working tree.
- Fase B (setelah Fase A mendarat) — Agent 02 (F11 UI + F13 UI):
  layar detail anime + layar kalender + titik masuk penautan Anoboy
  + rute + string + CHANGELOG. Milik: seluruh UI anime +
  AppNavGraph + AppRoutes.
- Review independen Agent 12 atas tiap slice, lalu fix round.
  JANGAN push tanpa perintah owner.

**Yang ditahan Batch 3 (jangan dibangun diam-diam):** katalog anime
live + kalender musiman provider (F11/F13 provider — TvMaze
DRAMA-only; AniList/Jikan/TMDB/MangaBaka tertahan); F16; AniList;
Jikan primer; kredensial owner TMDB/OAuth; mal-lookup; video player;
F02/F08 DILARANG; SEC-01 DIBIARKAN; m2/m3/m4 (WatchTracker, Batch 4);
`WatchTrackerRegistry` (§6.3, Batch 4); N2/N3 + `getShowById`
(Stage 7 — kecuali Batch 3 menyentuh areanya, maka tangani atau
catat tetap tertunda dengan alasan tertulis).

**Kandidat opsional F13 — feed iCal pribadi TVmaze owner (dicatat
2026-12-07 21:09 WIB, BUKAN scope Batch 3):** owner memiliki feed
iCal pribadi TVmaze (`api.tvmaze.com/ical/followed`, token pribadi di
query URL) — daftar serial yang ia follow, dalam format kalender.
Kalender F13 nantinya BISA juga membaca feed follow pribadi ini bila
owner menginginkannya — keputusan owner, bukan bagian F13 lokal
Batch 3. Bila dipakai suatu saat, token-nya WAJIB masuk lewat Secure
Vault / EncryptedCredentialStore, JANGAN PERNAH hardcode atau tulis
nilai token itu ke file/log/commit. Nilai token TIDAK ada di catatan
ini dan TIDAK BOLEH diminta — parent yang mengurus penyimpanannya
bila owner memutuskan memakai feed ini.

### Batch 3 — SELESAI DI DISK (2026-12-07 ~23:40 WIB), BELUM PUSH

**Dinyatakan SELESAI oleh koordinator.** Head lokal `376f21f396`
(parent `54f5de87` = remote main; Batch 3 = 57 commit lokal di atas
remote: penyelesaian Stage 5 + Fase A + perbaikan CI #28 + Fase B).
Tree bersih setelah commit dokumen ini. **@Test kanonik 445 → 585
(+140)** — 445→566 (+121: penyelesaian Stage 5 + Fase A
ter-interleave, sudah termasuk dalam push `19b123e7`), lalu 566→585
(+19: Fase B — 7 test kalender + 12 test detail, 5 state + 7
tautan), perbaikan CI #28 +0. Harness `~/workspace/f15-harness/build.sh`: COMPILE OK,
71/71 test sukses (slice domain + ViewModel anime). Secret-grep 0;
0 `runBlocking` baru; 0 test dilemahkan/dihapus; 0 perubahan `.sqm`
(skema tidak berubah); 0 perubahan `gradle/`; 0 sentuhan F02/F08,
SEC-01, kontrak beku, feed iCal TVmaze; 0 kredensial di diff (TMDB
key tidak ada di kode/strings/BuildConfig — D-S5-1 dipatuhi).

**Fase A (F11/F13 domain/data) — SELESAI.** Interactor detail anime
(`GetAnimeDetail`: progres episode + tautan manga tertaut) + query
kalender `getUpcomingEpisodes`/`getUndatedEpisodes` + interactor
`GetAnimeCalendar` (pengelompokan lokal per tanggal tayang) + test.
Catatan: `MediaRepository.getLinkedMedia` untuk tautan `same_work`
terverifikasi; feed iCal TVmaze owner dicatat sebagai kandidat
opsional masa depan, bukan scope.

**Fase B (F11/F13 UI) — SELESAI.** Layar detail anime (sinopsis,
episode, manga tertaut) + layar kalender 7 hari + TBA + dialog
penautan manga Anoboy/Jucelebrity (pilih dari daftar → konfirmasi →
`LinkMangaToSeries`; dua varian hasil jujur: taut ke seri ini, atau
buka seri hasil) + rute `AnimeDetailRoute`/`AnimeCalendarRoute` +
titik masuk kalender di `MoreScreen` (0 tab baru) + string ID+EN +
entri CHANGELOG kata-biasa. Perbaikan insidental: 5 import
`com.bacabareng.presentation.core.*` di `AnimeDetailScreen.kt`
diperbaiki ke `bacabareng.presentation.core.*` (paket itu tidak ada;
file belum pernah terkompilasi; CI #28 tidak pernah menangkapnya
karena mati di kompilasi `:data` dulu). Perbaikan CI #28
(`08f9ee2704`, 1 baris import `awaitAsOne` di
`TrackRepositoryImpl.kt`) termasuk dalam sapuan ini.

**Review independen Agent 12 (satu putaran): PASSED WITH NOTES** —
0 blocker, 5 notes (N1 `confirmLink` menelan
`CancellationException` sesaat; N2 batal-dari-Confirm belum dipin
test; N3 koreksi kalimat dokumen soal body commit — sudah
diperbaiki; N4 entri CHANGELOG — sudah digabung; N5
`getEpisodeById` fake vs produksi tetap tertunda Stage 7). N1/N2/N5
ditindaklanjuti Batch 4 / Stage 7. Rincian di
`docs/feature-expansion/stage6-batch3.md`.

**Yang BELUM terverifikasi (CI yang memutuskan):** kompilasi Gradle
penuh + Metro graph + codegen SQLDelight/MR + suite lengkap 585 +
tampilan Compose di device. Gradle lokal tetap BLOKIR permanen
(DECISIONS.md #20).

**Ditunda/didokumentasikan (bukan hilang):** F16; AniList/Jikan
primer; kredensial owner TMDB/OAuth; mal-lookup; video player;
F02/F08 TETAP DILARANG; SEC-01 DIBIARKAN; m2/m3/m4 (WatchTracker,
Batch 4); `WatchTrackerRegistry` (§6.3, Batch 4); N1/N2 (Batch 4);
N2/N3 + `getShowById` (Stage 7); katalog anime live + kalender
musiman provider (F11/F13 provider — TvMaze DRAMA-only).

**Langkah berikut:** keputusan push owner (kartu persetujuan
connector) → monitor CI di SHA penuh → bila hijau, APK universal
baru → baru Batch 4 (F12 fondasi lokal + F18 penautan manual).
JANGAN push tanpa perintah owner.
