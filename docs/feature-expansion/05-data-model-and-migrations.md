# 05 — Data Model & Migrations (Desain Final Stage 2)

**Agen:** Agent 08 — Persistence, Migration, Sync & Data Integrity
**Stage:** 2 (arsitektur & kontrak — DESAIN FINAL; bukan implementasi, bukan `.sq`/`.sqm`)
**Tanggal:** 2026-12-06 ~21:39 WIB (perintah GAS owner 21:38 WIB; koordinator Agent 00)
**Repo:** `Cukurikik/BacaBareng`, branch lokal `main` di `0c8c9c8126`
(Isi SAMA PERSIS dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98`;
CI terakhir HIJAU run `47652867675` — keduanya sesuai brief koordinator,
tidak diverifikasi ulang oleh agen ini.)
**Status dokumen:** DESAIN FINAL Stage 2. Menggantikan status Stage 0 dokumen ini
("baseline + daftar kebutuhan", 1.047 baris, 2026-12-06 ~21:09 WIB).
Semua TBD Stage 0 di §5 dokumen lama kini diputuskan di sini — kecuali yang
dicatat eksplisit sebagai titik keputusan owner di §10. Yang diputuskan di
sini bersifat **kontrak**: Stage 3 (persistence foundation) mengimplementasikan
skema v21–v24 persis dari §5–§7 dokumen ini, dan setiap penyimpangan wajib
kembali ke koordinator sebagai perubahan kontrak, bukan keputusan sepihak.
**Bukan kode:** tidak ada `.sq`/`.sqm`/`.kt` yang ditulis, diubah, di-commit,
atau di-push dari dokumen ini. Sketsa DDL di §5 adalah desain yang harus
ditulis ulang sebagai file `.sq`/`.sqm` di Stage 3 (dengan penomoran,
penamaan query, dan adapter yang mengikuti konvensi repo).
**Aturan yang mengikat dokumen ini:** TASK_1 Stage 5 + TASK_2 §1 butir 9,
§4, §5 Agent 08, §7 Stage 2–3, §8 template acceptance; `docs/DECISIONS.md`
#7 (format backup `.tachibk` dipertahankan), #11 (tidak ada secret di kode/APK
— lihat pengecualian SEC-01 di bawah), #19 (sumber bawaan; anime/drama hanya
katalog+detail+daftar episode, tanpa pemutar video), #20 (Gradle lokal BLOKIR
— tidak ada `./gradlew` yang dijalankan untuk dokumen ini; semua klaim dari
membaca kode di disk); `docs/feature-expansion/00-executive-plan.md` §3.1,
§3.7, §7 R3/R10, §8; `feature-acceptance-stage1.md` (F10–F24 + F30, status
Stage 1: F16 DITAHAN, AniList untuk pemakaian baru DITAHAN, mal-lookup
REJECTED, pemutar video REJECTED di semua fitur); `security-privacy-review.md`
§7 (aturan secret S1–S10 untuk yang BARU; SEC-01 DEFERRED atas perintah owner
2026-12-06 21:26 WIB — "biarin saja hardcode itu" — jangan sentuh 4
`CLIENT_SECRET` warisan); `04-provider-research.md` (klasifikasi provider +
TMDB API Terms §1.C: konten TMDB dilarang dipakai untuk melatih ML/AI,
cache maks. 6 bulan, §1.D wajib hapus semua konten bila lisensi berakhir).

**Skill yang dibaca dulu (penuh, sebelum kerja):**
`skills-all/openclaw-easy/learned/sql/SKILL.md` (expand-migrate-contract,
index tiap kolom FK, equality-dulu lalu range/sort, transaksi pendek,
NULL three-valued, migrasi aditif dulu),
`skills-all/openclaw-easy/learned/sqlite/SKILL.md` (WAL, `busy_timeout`,
FK off-by-default, `ALTER TABLE` terbatas + pola copy-rebuild dalam
transaksi, jangan backup DB hidup via copy file, `-wal`/`-shm` ikut tersalin),
`skills-all/openclaw-easy/learned/architecture-decision-records/SKILL.md`
(ADR: Proposed → Accepted; jangan ubah ADR yang sudah accepted — tulis yang
baru untuk menggantikan; konteks-keputusan-konsekuensi),
`~/workspace/custom-skills/android_phase_ci_verification/SKILL.md`
(cek rantai migrasi di kode produksi DAN di tiap test yang memanggil
`addMigrations` — diterjemahkan ke `.sqm` + `verifySqlDelightMigration` di
repo ini; hitung ulang dari disk; SHA penuh 40 karakter; kutip
TOTAL/FAILURES dari log CI).
Skill yang dibaca di Stage 0 dan tetap dipakai: `backups` (3-2-1, restore
test wajib), `firebase-mcp` + `custom.firebase/CONNECTOR.md` (status
kandidat backend sync F07 — lihat §8.3 dokumen Stage 0, tidak berubah),
`workflow-orchestration-patterns` (hanya pola Saga/kompensasi + idempotensi;
Temporal TIDAK diimport).

---

## 0. Ringkasan eksekutif — keputusan final Stage 2

1. **Stack tetap SQLDelight SAJA, skema v20 → v24 bertahap.** Satu `.sqm`
   per versi (21, 22, 23, 24), semuanya **aditif** — tidak satu pun
   rebuild tabel lama gaya 17.sqm/19.sqm di v21–v24. Tiap versi punya
   satu tanggung jawab (lihat §5): v21 fondasi sync, v22 identitas +
   mapping, v23 anime + drama, v24 manga/library + enrichment +
   availability + aktivitas. `verifySqlDelightMigration` tetap gate CI.
2. **Tiga agregat terpisah, tanpa tabel media gabungan.** Manga tetap
   `manga` + `chapter`. Anime = `anime_series` → `anime_season` →
   `anime_episode` + `anime_track`. Drama = `drama_show` →
   `drama_season` → `drama_episode` + `drama_track`. Yang dibagi hanya
   tabel generik lintas media: `external_id_mapping`, `media_title`,
   `media_relation`, `media_enrichment`, `media_availability`,
   `activity_event`, `sync_outbox`. Tidak ada tabel `media_item` yang
   melebur ketiganya (TASK_2 §4: unified library F25 adalah agregasi
   presentasi, bukan model persistensi bersama).
3. **Identitas stabil tanpa bergantung pada satu provider.** Identitas
   internal = `(media_kind, local_id)`. Identitas lintas provider =
   baris di `external_id_mapping` (`provider`, `external_id`,
   `confidence`, `provenance`) — bukan kolom per provider. Skema tidak
   memuat satu pun kolom `anilist_id`/`mal_id`/sejenis, sehingga
   larangan AniList (ToS, 04 §1.1) tidak menyentuh skema: AniList
   hanyalah satu nilai `provider` di antara yang lain, dan bila
   AniList dicoret, tidak ada kolom yang menganggur.
4. **Merge/dedup tidak pernah menghapus.** Dua baris dianggap karya
   yang sama hanya bila berbagi pasangan `(provider, external_id)`
   dengan confidence ≥ ambang, atau ada relasi `same_work` terverifikasi.
   Merge = membuat relasi + menautkan, bukan menghapus baris dan bukan
   menggabungkan otomatis saat migrasi (preseden 17.sqm TIDAK diulang
   sebagai perilaku produk — F09: tidak pernah hapus otomatis).
5. **Versi baris dirancang dari nol (pengganti scaffolding sync yang
   dibuang 15.sqm).** Setiap tabel berisi state pengguna mendapat
   `updated_at INTEGER` (epoch-ms UTC, NULL = tidak diketahui /
   pra-v21), `row_version INTEGER NOT NULL DEFAULT 0` (naik 1 tiap
   mutasi user-state, tidak naik saat refresh metadata), dan
   `updated_by TEXT` (installationId perangkat penulis terakhir).
   Konflik diselesaikan per field (§4.7): LWW berdasarkan
   `(updated_at, updated_by)` untuk status/skor/posisi, penjumlahan
   delta idempotent ber-`op_id` untuk `read_duration`, dan status
   selesai TIDAK PERNAH disinkronkan sebagai nilai — selesai selalu
   diturunkan dari flag episode + jumlah episode yang diketahui.
6. **Jangan tandai selesai bila jumlah episode tidak diketahui — di
   semua lapisan.** `remote_episode_count` NULL = tidak diketahui.
   Tidak ada `0` sebagai "tidak diketahui" (preseden bug 19.sqm).
   Specials/recap tidak pernah dihitung ke persen selesai. Aturan ini
   ditegakkan di repository (bukan CHECK DB, karena DB tidak bisa tahu
   total provider secara andal) + diuji (§8).
7. **Episode punya representasi sendiri.** `number_text TEXT` (tampilan
   verbatim provider: "12", "12.5", "0"), `number_sort REAL?` (kunci
   urut numerik, NULL bila tak terurai), `absolute_number INTEGER?`,
   `episode_kind` (`regular`/`special`/`recap`/`trailer`/`movie`/
   `ova`/`ona`), `air_date` NULL = TBA. Season implisit: series tanpa
   data season mendapat SATU baris season (`season_number` NULL,
   `kind='regular'`) agar episode selalu punya `season_id`.
8. **Backup `.tachibk` dialokasikan nomor Proto baru (proposal,
   butuh keputusan owner §10 D-03):** top-level 107 anime, 108 drama,
   109 koleksi, 110 aktivitas, 111 profil baca. Enrichment +
   availability + outbox + sync state TIDAK ikut backup (dapat
   dibangun ulang dari provider / plumbing lokal) — daftar eksplisit,
   bukan diam-diam hilang (R10, 00 §7).
9. **Gate Stage 3: test migrasi dibangun SEBELUM tabel anime/drama
   pertama.** Modul `data` hari ini punya 0 test dan 0 dependensi test;
   Stage 3 wajib menambahkan `testImplementation(libs.bundles.test)` +
   driver SQLite JVM (`app.cash.sqldelight:sqlite-driver:2.4.1` — belum
   ada di katalog; penambahan satu baris, butuh persetujuan koordinator
   §10 D-08) dan menulis test rantai v20→v24 dengan fixture data lama
   (§8). Tidak ada test migrasi → tidak ada merge `.sqm` baru.
10. **F07 tetap local-first tanpa backend.** Outbox + `op_id` +
    `sync_applied_op` dirancang backend-agnostik. Firebase: konektor
    `custom.firebase` TIDAK terhubung; proyek yang dites adalah Yumi
    (`yumi-8cca2`), bukan BacaBareng; database Firestore (default)
    BELUM ADA (5 NOT_FOUND, terakhir 6 Des ~01:51 WIB — tidak
    diverifikasi ulang live di Stage 2 ini). Jangan blokir migrasi
    lokal menunggu Firebase (00 §8 #5, keputusan owner terbuka).

---

## 1. Verifikasi ulang baseline v20 (2026-12-06 ~21:39 WIB)

Bagian ini memverifikasi ulang klaim Stage 0 dari `.sq`/`.sqm`/kode di
disk — bukan menyalinnya buta. Semua yang di bawah ini dibaca dari disk
pada 2026-12-06 ~21:39 WIB (HEAD lokal masih `0c8c9c8126`,
`git status` bersih kecuali `docs/SKILLS-FEATURE-EXPANSION.md` +
`docs/feature-expansion/` untracked).

### 1.1 Stack persistensi — terverifikasi, tidak berubah

| Aspek | Verifikasi ulang |
|---|---|
| Plugin + versi | `data/build.gradle.kts:6` — `alias(libs.plugins.sqldelight)`; `gradle/libs.versions.toml:70` — `sqldelight = "2.4.1"`; dialek `libs.sqldelight.sqliteDialect338` (`data/build.gradle.kts:17`); `generateAsync.set(true)`; `schemaOutputDirectory` di-set ke `./src/main/sqldelight` (prasyarat `verifySqlDelightMigration`) |
| Dependensi runtime | `gradle/libs.versions.toml:188-192,232` — bundle `sqldelight` = `sqldelight-androidxDriver` (`com.eygraber:sqldelight-androidx-driver 0.2.2`), `async`, `coroutines`, `androidx-paging3-extensions`; driver `androidx.sqlite.bundled` (`data/build.gradle.kts:49`) |
| File database | `data/src/main/java/bacabareng/data/DatabaseBindings.kt:52` — `AndroidxSqliteDatabaseType.FileProvider(context, "bacabareng.db")` |
| Concurrency | `DatabaseBindings.kt:35-60` — `MultipleReadersSingleWriter(isWal = true, walCount = 1 low-RAM / 4)`, `isForeignKeyConstraintsEnabled = true`, `PRAGMA busy_timeout = 3000` per koneksi |
| Deteksi migrasi | `DatabaseBindings.kt:56-61` — `onConfigure` membaca `user_version`, `isMigrating = version in 1..<Database.Schema.version`; `onOpen` → `false`. Flag di `data/.../database/DatabaseRepositoryImpl.kt` |
| Room | **Tetap 0 hit** `androidx.room` / `@Entity` / `@Database(` di `app/src`, `data/src`, `domain/src`, `core/`; 0 hit `room` di `gradle/libs.versions.toml`. Semua "Room migration"/"`addMigrations`" di TASK_1/2 = `.sqm` + `verifySqlDelightMigration` |
| Preferensi | `core/common/.../preference/AndroidPreferenceStore.kt:24-26` — `SharedPreferences` via `PreferenceManager.getDefaultSharedPreferences(context)` (BUKAN DataStore). `BasePreferences.installationId` (string, default `""`) adalah kandidat `device_id` sync (§4.7) |
| Unduhan | `DownloadCache.kt:99` — indeks unduhan `AtomicFile(File(context.cacheDir, "dl_index_cache_v3"))`, BUKAN tabel DB. **Tidak ada tabel `download`** — tabel antrean unduh DITUNDA ke slice F04 (Wave F), lihat §10 D-11 |

### 1.2 Tabel + view v20 yang sebenarnya — terverifikasi dari `.sq`

9 tabel (`data/src/main/sqldelight/bacabareng/data/`, 9 file) + 3 view
(`data/src/main/sqldelight/bacabareng/view/`, 3 file). Jumlah kolom
dihitung dari pernyataan `CREATE TABLE` di tiap file:

| Tabel | Kolom (jumlah) | Kolom kunci yang dipakai desain Stage 2 |
|---|---|---|
| `manga` | 21 | `id PK`, `UNIQUE(source_id, remote_url)`, `remote_title`, `remote_genre TEXT AS List<String>?`, `remote_status`, `remote_memo BLOB AS JsonObject NOT NULL`, `user_favorite_at INTEGER AS Instant?` (NULL = tidak di pustaka; `0` = favorit sebelum waktu dicatat — `Manga.UNKNOWN_FAVORITE_AT`), `user_notes`, `user_reader_flags`, `user_chapter_flags`, `state_chapter_next_update`, `state_initialized` |
| `chapter` | 13 | `id PK`, `UNIQUE(manga_id, remote_url)`, `FK manga_id CASCADE`, `remote_chapter_number REAL NOT NULL` (`-1` = tidak dikenali), `remote_date_upload INTEGER AS Instant?`, `remote_order`, `remote_memo`, `user_read`, `user_bookmark`, `user_last_page_read INTEGER AS Int NOT NULL`, `state_date_fetch INTEGER AS Instant NOT NULL` |
| `history` | 5 | `id PK`, `manga_id FK CASCADE`, `chapter_id INTEGER NOT NULL UNIQUE FK CASCADE`, `read_at INTEGER AS Instant?` (NULL = riwayat di-reset), `read_duration INTEGER NOT NULL` (kumulatif; `upsert` menjumlahkan `read_duration + excluded.read_duration`) |
| `manga_track` | 14 | `id PK`, `UNIQUE(manga_id, tracker_id)`, `FK manga_id CASCADE`, `remote_id INTEGER NOT NULL`, `remote_url`, `library_id INTEGER?`, `title`, `last_chapter_read REAL NOT NULL`, `total_chapters INTEGER NOT NULL`, `status INTEGER NOT NULL`, `score REAL NOT NULL`, `start_date`/`finish_date INTEGER AS Instant?`, `private INTEGER AS Boolean NOT NULL DEFAULT 0` |
| `category` | 4 | `id PK`, `name`, `` `order` `` `UNIQUE`, `flags`; baris sistem `id=0, name="", order=-1, flags=0` (`INSERT OR IGNORE`); trigger `system_category_delete_trigger` menolak `DELETE` bila `old.id <= 0` |
| `manga_category` | 2 | junction `UNIQUE(manga_id, category_id)`, FK cascade dua arah |
| `source` | 3 | `id PK`, `name`, `language` |
| `excluded_scanlator` | 2 | `UNIQUE(manga_id, scanlator)`, FK cascade ke `manga` |
| `extension_store` | 9 | `index_url TEXT PK`, `name`, `badge_label`, `signing_key`, `contact_website`, `contact_discord?`, `is_legacy`, `extension_list_url?`, `icon_url?` (kolom terakhir dari 20.sqm) |

Indeks yang ada (semua terverifikasi di `.sq`): `manga_user_favorite_at_index
ON manga(user_favorite_at) WHERE user_favorite_at IS NOT NULL` (partial);
`chapter_state_date_fetch_index ON chapter(state_date_fetch)`;
`chapter_unread_state_date_fetch_index ON chapter(state_date_fetch) WHERE
user_read = 0` (partial); `history_manga_id_index`;
`history_read_at_index`; `manga_category_category_id_index`;
`manga_track_tracker_id_remote_id_index ON manga_track(tracker_id, remote_id)`.

View (definisi lengkap dibaca ulang):

| View | Isi |
|---|---|
| `libraryView` | `SELECT M.*` + agregat chapter (`totalCount`, `readCount`, `latestUpload`, `chapterFetchedAt`, `lastRead` dari `history` — optimasi tanpa join histori ke tiap chapter, 18.sqm — `bookmarkCount`, `categories` via `group_concat`), hanya `user_favorite_at IS NOT NULL`. **Perhatian desain:** `M.*` membeku saat view dibuat — lihat aturan view di §7.3 |
| `updatesView` | `manga`+`chapter` favorit + `excludedScanlator`, `state_date_fetch > user_favorite_at`, `ORDER BY state_date_fetch DESC` |
| `historyView` | `history`+`chapter`+`manga` + `maxReadAt`/`maxReadAtChapterId` per manga |

Tidak ada tabel: `page`, `download`, `stats`, `collection_rule`,
`activity_event`, `anime_*`, `drama_*`, `external_id`, `availability`,
`sync_*` — semuanya masih harus dibuat (v21–v24, §5).

### 1.3 Rantai migrasi 1–20 — terverifikasi (1.274 baris)

`wc -l` atas `data/src/main/sqldelight/bacabareng/migrations/*.sqm`
= **1.274 baris** (cocok dengan Stage 0). Nomor 1–20 lengkap, tanpa
lompatan. Isi ringkas terverifikasi ulang dari file (bukan dari ingatan):

| # | Baris | Isi (terverifikasi) |
|---|---|---|
| 1 | 4 | Data fix skor MangaUpdates (`score = max(score, 0) WHERE sync_id = 7`) |
| 2 | 46 | Tambah `version` + `is_syncing` di `mangas`/`chapters` + 3 trigger penambah versi (scaffolding sync — dibuang di 15.sqm) |
| 3 | 8 | Buat `extension_repos` |
| 4 | 4 | Tambah `private` di `manga_sync` |
| 5 | 3 | Tambah `notes` di `mangas` |
| 6 | 39 | Recreate `libraryView` (tambah `bookmarkCount`, filter scanlator) |
| 7 | 24 | Recreate `updatesView` (tambah URL chapter) |
| 8 | 7 | Perbaiki `library_id`/`remote_id` Kitsu (sync_id 3) + Suwayomi (9) dari URL |
| 9 | 29 | Recreate `updatesView` (tambah `excludedScanlator`) |
| 10 | 9 | Indeks performa (6 indeks) |
| 11 | 16 | Buat `extension_store` dari `extension_repos`, lalu `DROP TABLE extension_repos` |
| 12 | 2 | Tambah `memo BLOB DEFAULT '{}'` di `mangas` + `chapters` |
| 13 | 1 | Tambah `extension_list_url` di `extension_store` |
| 14 | 5 | Rescale skor Kitsu `score * 2` (1–10 → 2–20) |
| 15 | 15 | **Buang scaffolding sync**: drop 5 trigger, drop `version`/`is_syncing`/`last_modified_at` dari `mangas` + `chapters` |
| 16 | 114 | Gabung `favorite`+`date_added`+`favorite_modified_at` → `favorite_at` (fallback `coalesce(date_added, 0)` bila `favorite = 1`); drop 3 kolom; recreate 3 view; indeks `library_favorite_at_index` |
| 17 | **617** | **Paling besar.** Drop 3 view; salin tiap tabel "tanpa index" (`..._copy AS SELECT ... FROM ... NOT INDEXED`) untuk melewati index rusak; hapus orphan; gabung manga duplikat `(source, url)` (simpan 1: pustaka dulu, lalu id terkecil; field kosong diisi dari salinan lain; pindahkan chapter/history/track); rename tabel ke nama baru (`mangas`→`manga`, `chapters`→`chapter`, `manga_sync`→`manga_track`, dst.); rebuild `category` (renumber `order`); recreate view |
| 18 | 59 | Recreate `libraryView` — optimasi `lastRead` |
| 19 | **271** | **Rebuild `manga`/`chapter`/`manga_track` + recreate 3 view.** `0` → `NULL` via `nullif(..., 0)` untuk waktu yang tidak diketahui (kecuali `user_favorite_at`: `0` dipertahankan). Pola: `ALTER TABLE ... RENAME TO ..._temp` → `CREATE TABLE` baru → isi ulang → `DROP TABLE ..._temp`, dengan `PRAGMA legacy_alter_table = 1` (lalu dikembalikan `0`) agar FK tidak menunjuk ke tabel temp yang di-drop |
| 20 | 1 | Tambah `icon_url` di `extension_store` |

**Strategi migrator aplikasi** (bukan skema — jangan dikacaukan):
`MigratorTest.kt` (6 test, MockK `spyk`/`verify`) menguji pemilihan
strategi migrasi versi *aplikasi* (`InitialMigrationStrategy` /
`NoopMigrationStrategy` / `VersionRangeMigrationStrategy`), BUKAN skema
SQLDelight. Migrasi skema diterapkan SQLDelight berurutan dari
`user_version` PRAGMA saat driver dibuka; tidak ada `addMigrations`
(Room) di repo ini — checklist skill `android_phase_ci_verification`
soal "rantai migrasi di tiap test yang memanggil `addMigrations`"
diterjemahkan menjadi: rantai `.sqm` + test migrasi §8 (yang hari ini
kosong — lihat §1.5).

### 1.4 Nomor Proto backup `.tachibk` yang ada — terverifikasi dari kode

`app/src/main/java/com/bacabareng/app/data/backup/models/Backup.kt`
(terverifikasi 2026-12-06 ~21:39 WIB): **tidak ada field versi format.**
Top-level yang terpakai: `1 backupManga`, `2 backupCategories`,
`101 backupSources`, `104 backupPreferences`, `105 backupSourcePreferences`,
`106 backupExtensionStores`; `100` dikomentari sebagai legacy
(`backupBrokenSources`, "non-compliant proto number") — **tidak boleh
dipakai ulang**. Nomor top-level yang bebas: 3–99 (kecuali 100), 102, 103,
107+.

Per model (terverifikasi via `grep ProtoNumber`):

| Model | Nomor terpakai | Nomor pensiun (dikomentari — JANGAN dipakai ulang) |
|---|---|---|
| `BackupManga` | 1–9, 13, 14, 16, 17, 18, 100 (`favorite`), 101 (`chapterFlags`), 103 (`viewer_flags`), 104 (`history`), 105 (`updateStrategy`), 107 (`favoriteModifiedAt`), 108 (`excludedScanlators`), 110 (`notes`), 111 (`initialized`), 112 (`memo`), 113 (`nextUpdate`) | 10 (`customCover`), 11 (`lastUpdate`), 12 (`lastInit`), 15 (`flags`), 102 (`brokenHistory`), 106 (`lastModifiedAt` — artefak sync yang ditinggalkan), 109 (`version` — artefak sync) |
| `BackupChapter` | 1–10, 13 (`memo`) | 11 (`lastModifiedAt`), 12 (`version`) — keduanya artefak sync yang ditinggalkan |
| `BackupTracking` | 1–12, 100 (`mediaId`) | — |
| `BackupHistory` | 1–3 | — |
| `BackupCategory` | 1, 2, 3, 100 (`flags`) | 3 pernah dipakai `updateInterval` (1.x, dikomentari) — nomor 3 kini dipakai `id`; ini preseden bahwa nomor yang dikomentari sebagai "1.x value not used in 0.x" TIDAK otomatis bebas — lihat §6.1 |
| `BackupSource` | 1, 2 | — |
| `BackupExtensionStore` | 1–9 | — |
| `BackupPreference` / `BackupSourcePreferences` | 1, 2 | — |

Koreksi terhadap Stage 0 §4.2: `BackupManga` memakai nomor 100–113
untuk field 1.x yang dipertahankan (`favorite` 100, `chapterFlags` 101,
`history` 104, dst.) — rentang 100+ bukan "cadangan" kosong, melainkan
ruang yang sudah terisi sebagian. Alokasi baru (§6) memakai 107–111
top-level dan 114+ di dalam `BackupManga` (bebas hari ini), dan TIDAK
menyentuh nomor pensiun mana pun.

### 1.5 Test yang ada (dihitung ulang dari disk) + celah untuk gate Stage 3

`grep -rI "@Test"` atas `app/src/test` + `domain/src/test` +
`core/common/src/test` = **194 baris**; + 2 `@ParameterizedTest`
(`DownloadProviderTest`, 8 kasus `MethodSource "chapters"` tiap metode)
= **196 metode / 210 invokasi** — cocok dengan Agent 12 (00-baseline
§2.1) dan Agent 01 (194 `@Test` + 2 param). Diskrepansi D-01
("94 PASSED" di log CI run 47652867675 = invokasi modul `:app` saja,
bukan total repo 210) **tetap terbuka** untuk Stage 10 — bukan urusan
dokumen ini, kecuali bahwa test migrasi baru (§8) akan menambah hitungan
modul `:data:` dan wajib dihitung per modul di Stage 10.

Yang terverifikasi relevan dengan gate Stage 3:

- **`data/src/test` TIDAK ADA** (`ls data/src/` hanya `main`) — modul
  `data` (27 file `.kt`: repository, query SQLDelight, backup, download,
  tracker) punya **0 test** dan **0 dependensi test** di
  `data/build.gradle.kts` (tidak ada `testImplementation` sama sekali;
  `libs.bundles.test` hanya dipakai `app` + `domain` + `core/common`).
- **0 test memakai `SqlDriver`/`Database(`** di ketiga direktori test —
  tidak ada test migrasi skema, tidak ada test repository.
- **Tidak ada driver SQLite JVM di katalog**: `grep` atas
  `gradle/libs.versions.toml` + `*.kts` untuk `sqlite-driver` /
  `JdbcSqliteDriver` = 0 hit. Yang ada hanya driver AndroidX
  (`sqldelight-androidxDriver` 0.2.2, butuh Android) dan dialek
  `sqlite-3-38-dialect`. Ini menentukan pilihan framework §8.2.
- **0 `src/androidTest` di semua modul; 0 Robolectric; 0 Compose UI
  test** (00-baseline §2.3). CI tidak punya langkah emulator
  (`.github/workflows/build.yml:63,67,81,88` — `spotlessCheck`,
  `testDebugUnitTest`, `verifySqlDelightMigration`, assemble release).
  Maka test migrasi HARUS jalan sebagai unit test JVM di CI yang ada —
  bukan instrumented test.
- Tracker yang terdaftar (terverifikasi dari `TrackerManager.kt` +
  `BaseTracker(<id>L, ...)` tiap layanan): **12 tracker** —
  1 MyAnimeList, 2 AniList, 3 Kitsu, 4 Shikimori, 5 Bangumi, 6 Komga,
  7 MangaUpdates, 8 Kavita, 9 Suwayomi, 10 Hikka, 11 MangaBaka,
  12 Comick. (Catatan untuk diskrepansi 00 §9 D-03 "13 layanan":
  yang ke-13 adalah `DummyTracker`, helper di `app/src/main/.../test/`,
  bukan tracker produksi — 12 adalah angka yang benar untuk
  `tracker_id`.)
- Pola Anoboy/Jucelebrity terverifikasi ulang:
  `AnoboySource.kt:128-136` `parseEpisodes` → `SChapter` bernama
  `"Episode $number"`, `getPageList() = emptyList()` (:68);
  `JucelebritySource.kt:119-142` `parseEpisodes` → `SChapter` bernama
  `"Episode $episode"` atau `"Season $season Episode $episode"`
  (musim dikodekan sebagai string nama chapter). Keduanya HARUS
  dihentikan polanya di Stage 2/3 (§2 ADR-01) — bukan diperluas.
- `verifySqlDelightMigration` adalah langkah CI
  (`.github/workflows/build.yml:81`) — memverifikasi konsistensi
  rantai skema, BUKAN kebenaran isi hasil migrasi (tidak ada data
  pengguna di CI). Karena itu §8 tetap mewajibkan test migrasi
  berbasis data.

### 1.6 Yang TIDAK diverifikasi ulang (batas dokumen ini)

- Tidak ada `./gradlew` yang dijalankan (DECISIONS #20 — Gradle lokal
  diblokir; `SocketTimeoutException` daemon di
  `:data:generateDebugDatabaseInterface`). Tidak ada klaim "test lolos".
- Status Firebase adalah status terakhir tercatat 6 Des ~01:51 WIB
  (05 Stage 0 §8.1); tidak ada pemanggilan konektor Firebase di
  Stage 2 ini. Bila owner sudah membuat database Firestore sejak itu,
  §10 D-02 harus dicek ulang dengan `firestore_list_collections`
  sebelum keputusan backend apa pun.
- Status login/OAuth tiap tracker tidak diaudit ulang — ranah
  Agent 04/09. Nilai secret TIDAK ditulis di dokumen ini.

---

## 2. Prinsip + ADR (Architecture Decision Records)

Enam ADR di bawah ini adalah keputusan Stage 2. Format mengikuti skill
`architecture-decision-records` (konteks–keputusan–konsekuensi).
**Status: Proposed** — menjadi **Accepted** bila koordinator (Agent 00)
mengesahkan dokumen ini; setelah accepted, ADR tidak boleh diubah —
penggantian dilakukan dengan ADR baru yang menyatakan supersesi.

### ADR-01: Anime dan Drama adalah agregat sendiri, bukan Chapter/Page

**Status:** Proposed (Stage 2, 2026-12-06).

**Konteks:** Anoboy + Jucelebrity hari ini memetakan serial→`SManga` dan
episode→`SChapter` (`getPageList() = emptyList()`), dengan musim dikodekan
sebagai string nama chapter ("Season S Episode E"). Semua logika reader,
library, tracker, statistik, dan backup mengasumsikan `SChapter` adalah
sesuatu yang bisa dibaca halamannya (`user_last_page_read`,
`getChapterSummaryByMangaId`, view, `BackupChapter`). TASK_1 Stage 3 +
TASK_2 §4 melarang memaksa anime/drama ke abstraksi Chapter/Page.

**Keputusan:** Anime = `anime_series` → `anime_season` → `anime_episode`
+ `anime_track`. Drama = `drama_show` → `drama_season` → `drama_episode`
+ `drama_track`. Tidak ada FK dari tabel anime/drama ke `manga`/`chapter`,
dan tidak ada reuse kolom chapter/track manga untuk episode.
`chapter.remote_chapter_number REAL` dan `manga_track.last_chapter_read
REAL` tetap milik manga saja.

**Konsekuensi positif:** semantik episode (spesial, musim, tanggal tayang,
hitungan selesai) tidak merusak query manga; migrasi Anoboy/Jucelebrity
menjadi penautan (§3.4), bukan pemindahan paksa; tracker episode tidak
mencemari `Track.lastChapterRead`.

**Konsekuensi negatif:** duplikasi bentuk (dua pasang tabel series/
season/episode yang hampir sama); query lintas media harus agregasi di
repository/presentation, bukan satu query SQL.

**Risiko + mitigasi:** godaan "satu tabel series + kolom kind" di Stage 3 —
ditolak di sini; bila ada yang mengusulkan, wajib ADR baru dengan dua
kasus konkret yang membuktikan penghematan melebihi kehilangan kekhususan
domain (aturan TASK_2 Stage 2: tidak ada abstraksi generik tanpa ≥2 kasus
konkret).

### ADR-02: Tidak ada tabel media kanonik gabungan; identitas = (kind, local_id) + mapping eksternal

**Status:** Proposed (Stage 2, 2026-12-06).

**Konteks:** F09 (dedup), F18 (relasi anime–manga), F25 (pustaka unified),
dan F26 (pencarian universal) semuanya butuh jawaban "apakah dua entri ini
karya yang sama?". Opsi yang dipertimbangkan: (a) satu tabel `media` induk
dengan `manga`/`anime_series`/`drama_show` sebagai anak; (b) identitas
tetap per domain + tabel mapping generik; (c) identitas hanya dari judul
yang dinormalisasi.

**Keputusan:** Opsi (b). Tidak ada tabel `media`/`media_item`. Identitas
internal adalah pasangan `(media_kind, local_id)` dengan `media_kind ∈
{'manga','anime','drama'}`. Sameness lintas provider dinyatakan HANYA
lewat baris `external_id_mapping` dan relasi `same_work` di
`media_relation` (§3). Opsi (c) ditolak sebagai identitas — judul yang
dinormalisasi hanya sinyal kandidat, bukan bukti (TASK_2 F18 melarang
title-only matching).

**Konsekuensi positif:** skema tidak bergantung pada provider mana pun
(AniList hanyalah satu nilai `provider`); menambah provider baru = baris
baru, bukan kolom/migrasi; pustaka unified tetap agregasi presentasi.

**Konsekuensi negatif:** setiap query "karya yang sama" butuh join ke
`external_id_mapping`; tidak ada satu `id` global yang bisa dilempar ke
semua layar (navigasi tetap memakai `(kind, id)` — lihat 06-ui-ux-plan
untuk rute).

### ADR-03: Versi baris lokal (updated_at + row_version + updated_by) + outbox, bukan scaffolding sync 2.sqm/15.sqm

**Status:** Proposed (Stage 2, 2026-12-06).

**Konteks:** 2.sqm menambahkan `version`/`is_syncing` + trigger, lalu
15.sqm membuang ketiganya beserta `last_modified_at`. Sejak itu tidak ada
`updated_at`/versi baris. F07 butuh (a) urutan perubahan, (b) idempotency,
(c) kebijakan konflik — tanpa backend yang sudah diputuskan (Firebase
belum siap, §10 D-02).

**Keputusan:** Setiap tabel berisi state pengguna mendapat tiga kolom
(§4.7): `updated_at INTEGER` (epoch-ms UTC, NULL = tidak diketahui /
pra-v21), `row_version INTEGER NOT NULL DEFAULT 0`, `updated_by TEXT`
(installationId). Ditambah dua tabel plumbing: `sync_outbox` (perubahan
lokal yang menunggu dikirim, ber-`op_id` unik deterministik) dan
`sync_applied_op` (op yang sudah diterapkan, untuk dedup inbound).
Tidak ada trigger penambah versi (pelajaran 15.sqm: trigger sync di DB
menjadi beban yang akhirnya dibuang; penambahan versi dilakukan di
query repository, dalam transaksi yang sama dengan mutasi).

**Konsekuensi positif:** local-first penuh tanpa backend; idempotency
dapat diuji tanpa server; konflik punya aturan per field (§4.7) sebelum
satu baris sync pun ditulis.

**Konsekuensi negatif:** tiga kolom tambahan di banyak tabel; `updated_at`
bergantung pada jam perangkat (skew — lihat §4.7 butir 5); outbox yang
tidak pernah dikirim menumpuk bila backend tidak pernah ada (butuh
kebijakan retensi/purge — §5.1).

### ADR-04: Status selesai adalah turunan, bukan nilai yang disimpan/disinkronkan

**Status:** Proposed (Stage 2, 2026-12-06).

**Konteks:** TASK_2 F14/F20 + acceptance Stage 1: "Show tidak ditandai
selesai bila jumlah episode tidak diketahui"; "Spesial tidak dihitung ke
persen selesai". Manga punya preseden buruk yang harus dihindari: status
tersimpan sebagai satu angka yang bisa ditulis siapa saja.

**Keputusan:** Tidak ada kolom `is_completed` di tabel anime/drama.
`user_status = COMPLETED` pada series/show hanya boleh ditulis oleh
repository SETELAH memeriksa aturan selesai (§4.5); persen selesai dan
status selesai untuk tampilan dihitung dari query
(`watched_regular / total_regular` bila total diketahui). Yang
disinkronkan (F07) hanyalah flag per episode + `user_status` sebagai
sinyal intent — dan penerima sync WAJIB menghitung ulang kelayakan
COMPLETED dari sisinya, bukan mempercayai nilai yang datang.

**Konsekuensi positif:** aturan "jangan tandai selesai bila total tak
diketahui" berlaku bahkan bila data sync rusak/berumur; satu sumber
kebenaran (flag episode).

**Konsekuensi negatif:** butuh query agregat tiap kali menampilkan persen
(indeks di §5 menutupnya); ada dua tempat yang harus sepakat soal aturan
(repository penulis + penerima sync).

### ADR-05: Test migrasi berjalan sebagai unit test JVM dengan driver SQLite SQLDelight, bukan instrumented test

**Status:** Proposed (Stage 2, 2026-12-06).

**Konteks:** 0 test migrasi skema; 0 `androidTest`; 0 Robolectric; CI
tanpa emulator; modul `data` tanpa dependensi test; katalog tanpa driver
SQLite JVM (§1.5).

**Keputusan:** Test migrasi (§8) memakai JUnit Jupiter 6.1.3 + Kotest
6.2.7 (standar repo) di JVM, dengan `app.cash.sqldelight:sqlite-driver`
(JDBC, `JdbcSqliteDriver(IN_MEMORY)`) + `Database.Schema.migrate(driver,
oldVersion, newVersion)`. Penambahan dependensi test ke modul `data`
adalah satu-satunya perubahan `gradle/` yang diminta dokumen ini
(§10 D-08, butuh persetujuan koordinator).

**Konsekuensi positif:** test jalan di CI yang ada tanpa emulator;
fixture data lama dapat diperiksa field-per-field; `create == migrate`
dapat diuji.

**Konsekuensi negatif:** driver JDBC ≠ driver AndroidX di perangkat
(perilaku SQLite sama, perilaku driver bisa berbeda di tepi — mis.
konkurensi WAL tidak diuji di sini; itu ranah test perangkat Stage 9/10,
bukan gate migrasi); satu baris katalog baru yang harus dirawat.

**Alternatif yang ditolak:** instrumented test (`androidTest` +
`AndroidxSqliteDriver`) — butuh emulator CI yang tidak ada dan
memperlambat gate; Robolectric — 0 preseden di repo, dan AGENTS.md
mencatat preseden `/tmp` penuh oleh Robolectric di proyek lain
(2026-12-01).

### ADR-06: Enrichment dan availability adalah cache ber-TTL dengan provenance, bukan kolom di tabel media

**Status:** Proposed (Stage 2, 2026-12-06).

**Konteks:** `manga.remote_memo` (BLOB JsonObject) adalah satu-satunya
tempat metadata tambahan hari ini — opaque bagi SQL (tidak bisa di-query/
di-index/dimigrasi). F10 butuh provenance per field + perlindungan
override pengguna; F30 butuh cache availability per region; TMDB melarang
cache >6 bulan dan melarang pelatihan ML/AI dari kontennya (04 §7,
Terms §1.C/§1.D).

**Keputusan:** Field enrichment yang perlu di-query menjadi baris di
`media_enrichment` (`field_name`, `field_value`, `provider`,
`fetched_at`, `ttl_seconds`, `is_user_locked`); availability menjadi
baris di `media_availability` (`provider`, `region`,
`availability_kind`, `fetched_at`, `expires_at`). `remote_memo` tetap
boleh menyimpan data mentah provider yang belum dinormalisasi — dan
HANYA itu.

**Konsekuensi positif:** provenance + TTL dapat ditegakkan di SQL;
override pengguna tidak tertimpa (aturan merge §4.6); kepatuhan TMDB
(purge cache >6 bulan, hapus semua bila lisensi berakhir) punya tempat
yang jelas.

**Konsekuensi negatif:** satu query tambahan untuk membaca field
enrichment per judul (ditutup dengan indeks + batas: enrichment hanya
untuk field yang benar-benar ditampilkan/difilter).

---

## 3. Identitas media, ID eksternal, merge/dedup — FINAL

Bagian ini menutup semua TBD §5.3 dokumen Stage 0.

### 3.1 Identitas yang sudah ada (tidak berubah)

- **Manga:** `(source_id, remote_url)` UNIQUE — identitas *di sumber*,
  bukan identitas kanonik karya. Manga yang sama di dua sumber = dua
  baris `manga` (17.sqm hanya menggabungkan duplikat DALAM satu sumber).
- **Tracker:** `(tracker_id, remote_id)` di `manga_track` — identitas
  *di layanan tracker*, sudah dipakai deteksi duplikat
  (`getDuplicateLibraryManga`).
- Keduanya dipertahankan. Tidak ada migrasi identitas untuk data lama.

### 3.2 Identitas baru (final)

| Konsep | Definisi final |
|---|---|
| Identitas internal | Pasangan `(media_kind, local_id)`; `media_kind ∈ {'manga','anime','drama'}` (TEXT, divalidasi di kode aplikasi lewat allowlist — TIDAK memakai CHECK di SQL agar menambah kind baru tidak butuh rebuild tabel; lihat §5). `local_id` = PK tabel domain (`manga.id`, `anime_series.id`, `drama_show.id`). Tidak ada ID global lintas kind. |
| Identitas di provider | Baris `external_id_mapping` (§5.2): satu baris per (entitas lokal, provider, external id). `external_id` adalah TEXT (bukan INTEGER) — sebagian provider memakai id non-numerik (Kitsu JSON:API memakai string; TMDB memakai integer yang disimpan sebagai teks tanpa kehilangan). Perbandingan selalu sebagai teks. |
| Kode provider | TEXT dari allowlist kode di kode aplikasi (`ProviderCode`): `anilist`, `mal`, `kitsu`, `shikimori`, `bangumi`, `mangabaka`, `mangaupdates`, `hikka`, `comick`, `komga`, `kavita`, `suwayomi`, `tmdb`, `tvmaze`, `anoboy`, `jucelebrity`, dan sumber katalog lain bila ditambah Stage 4. **AniList hanyalah satu nilai** — skema tidak bergantung padanya (keputusan owner 00 §8 #1 tidak memblokir skema). |
| Judul ternormalisasi | `normalized_title TEXT` — hasil fungsi normalizer di kode aplikasi (lihat §3.3), disimpan di `media_title` + kolom `normalized_title` di `anime_series`/`drama_show`/`manga` (nullable, v22). BUKAN identitas; hanya sinyal kandidat + kunci pencarian. |

### 3.3 Normalisasi judul (kontrak untuk Stage 3)

Normalizer adalah SATU fungsi di domain (`TitleNormalizer`, pure,
diuji unit — bukan logika di SQL dan bukan logika yang diduplikasi per
layar). Aturan final v1 (cukup untuk F09 kandidat + F26):

1. Lowercase (Unicode-aware, `lowercase()` Kotlin — bukan `LOWER()` SQL
   yang bergantung pada locale SQLite).
2. Hapus tanda baca dan pemisah (`[^a-z0-9 ]` setelah transliterasi
   sederhana — TIDAK ada transliterasi CJK→Latin di v1; judul Jepang/
   Mandarin/Korea yang tidak berhuruf Latin dinormalisasi apa adanya
   setelah langkah 1–3; ini batas yang dicatat, bukan kekurangan yang
   disembunyikan).
3. Rapatkan spasi berulang, trim.
4. Hapus kata pengisi di akhir yang hanya format — daftar allowlist
   kecil dan eksplisit di kode (`"manga"`, `"manhwa"`, `"manhua"`,
   `"anime"`, `"drama"` bila berdiri sendiri sebagai kata terakhir
   SETELAH pemisah — contoh: "One Piece Manga" → "one piece").
   Daftar ini versioned (`NORMALIZER_VERSION = 1`); bila daftar berubah,
   `normalized_title` dihitung ulang oleh job backfill aplikasi (bukan
   migrasi SQL).
5. Judul kosong setelah normalisasi → `normalized_title = NULL` (bukan
   string kosong — string kosong akan cocok dengan semua judul kosong;
   preseden `getDuplicateLibraryManga` sudah menjaga ini dengan
   `trim(:remoteTitle) != ''`).

Dua judul yang ternormalisasi sama adalah **kandidat** duplikat, bukan
bukti. Bukti butuh §3.4.

### 3.4 Aturan merge/dedup (final — mengikat F09, F18, F27)

**Kapan dua baris dianggap karya yang sama (aturan "sama", berurutan):**

1. **Bukti kuat — berbagi `(provider, external_id)`.** Dua entitas
   (kind boleh sama atau beda — anime vs manga untuk F18) yang punya
   baris `external_id_mapping` dengan `provider` + `external_id` yang
   sama persis dianggap karya yang sama, TANPA memandang judul.
   Syarat: kedua baris mapping punya `confidence >= 0.8` ATAU salah
   satunya `verified_at IS NOT NULL` (verifikasi manusia/provider).
   Contoh: `anime_series` Kitsu id 123 dan `manga` MangaBaka id 456
   yang sama-sama memetakan ke `(mal, "21")` → sama.
2. **Bukti sedang — relasi `same_work` terverifikasi.** Baris
   `media_relation` dengan `relation_type = 'same_work'` dan
   `verified_at IS NOT NULL` (dibuat oleh aksi pengguna "tautkan" atau
   impor dari relasi provider yang tepercaya — mis. AniList `relations`
   bila diizinkan, Kitsu mapping lintas provider) juga menyatakan sama.
3. **Bukan bukti — judul saja.** Judul ternormalisasi yang sama +
   TANPA bukti 1/2 hanya menghasilkan **kandidat** yang ditampilkan ke
   pengguna untuk ditautkan manual. TIDAK PERNAH otomatis merge dari
   judul (TASK_2 F18: dilarang title-only matching).

**Apa yang terjadi saat merge (aksi "tautkan", F09):**

1. TIDAK ADA baris yang dihapus. TIDAK ADA `DELETE` di jalur merge.
   (Preseden 17.sqm yang menghapus baris duplikat adalah migrasi
   sekali-jalan upstream dengan alasan tertulis — BUKAN pola produk.)
2. Yang dibuat: baris `media_relation` (`same_work`, `confidence = 1.0`,
   `verified_at = now`, `provider = 'user'`) + baris
   `external_id_mapping` yang disalin silang bila satu sisi punya
   mapping yang tidak dimiliki sisi lain (dengan `confidence` asal dan
   `provenance = 'merge:<relation_id>'` — asal-usul tetap terlacak).
3. Yang TIDAK terjadi otomatis: penggabungan field metadata, penggabungan
   progres, atau pemindahan favorit. Bila dua entri pustaka ditautkan,
   keduanya tetap tampil sebagai entri pustaka masing-masing sampai
   pengguna memilih "jadikan utama" (aksi terpisah, Stage 5+; bukan
   bagian skema v21–v24).
4. Merge reversibel: menghapus baris `media_relation` + baris mapping
   hasil salinan silang (yang bertanda `provenance LIKE 'merge:%'`)
   mengembalikan keadaan semula. Tidak ada data pengguna yang hilang
   dalam operasi ini.

**Aturan menang bila field bertentangan (field-level, untuk enrichment
dan metadata — melengkapi §4.6):**

| Prioritas (tinggi → rendah) | Sumber field |
|---|---|
| 1 | Input/override pengguna (`user_*`, `notes`, `is_user_locked = 1`) — tidak pernah ditimpa provider/sumber |
| 2 | Data tracker yang terhubung (untuk status/skor/progres — hanya bila pengguna mengaktifkan sync tracker itu) |
| 3 | Enrichment provider dengan `fetched_at` terbaru per field (di antara provider yang diizinkan) |
| 4 | Data sumber katalog (`remote_*` dari sumber tempat entri itu berasal) |
| 5 | Nilai lama yang sudah ada (bila provider mengembalikan kosong — kosong ≠ hapus) |

**Dedup di dalam migrasi (aturan untuk Stage 3):** `.sqm` v21–v24
TIDAK melakukan dedup/merge data apa pun. Bila suatu saat dibutuhkan
(kasus 17.sqm), syaratnya: alasan tertulis di file `.sqm`, jumlah baris
yang hilang dibuktikan lewat test fixture, didahului anjuran backup
(§7.4), dan disetujui koordinator sebagai perubahan kontrak.

### 3.5 Judul alternatif (final)

Tabel generik `media_title` (§5.2): satu baris per
`(media_kind, local_id, normalized_title)` dengan `title_kind ∈
{'main','alternative','native','english','romaji'}`. Judul utama
(`remote_title`) tetap di tabel domain sebagai sumber tampilan; baris
`media_title` dengan `title_kind='main'` adalah salinan yang
diperbarui bersamaan (ditulis repository dalam transaksi yang sama).
Pencarian universal (F26) membaca `media_title` (dengan indeks
`normalized_title`), bukan `LIKE` atas `remote_title` per tabel.
Judul alternatif tidak pernah menimpa `remote_title`.

---

## 4. Desain final per domain

Konvensi kolom di semua tabel baru (mengikuti repo): `remote_*` = data
dari sumber/provider, `user_*` = state milik pengguna, `state_*` =
state turunan/sinkronisasi internal. Tambahan Stage 2: `updated_at` /
`row_version` / `updated_by` (§4.7) pada setiap tabel berisi state
pengguna. **NULL = tidak diketahui** di semua kolom baru (jangan `0`,
jangan string kosong, jangan tanggal 1970 — preseden 19.sqm).
Tipe tanggal: `INTEGER` epoch-ms UTC + adapter `InstantColumnAdapter`
(yang sudah ada di `DatabaseBindings.kt`); tampilkan di zona waktu
perangkat (acceptance Stage 1 §1).

### 4.1 Manga — delta dari v20 (tidak ada rebuild)

Yang berubah untuk manga di v21–v24 hanyalah penambahan kolom +
tabel pendamping. **Tidak ada perubahan pada kolom `manga`/`chapter`/
`history`/`manga_track` yang sudah ada** (nama, tipe, dan NULL-ability
tetap), kecuali penambahan kolom di §4.1.1. Alasan: 17.sqm/19.sqm sudah
membuktikan rebuild tabel manga berisiko; tidak ada kebutuhan yang
membayar harga itu.

#### 4.1.1 Kolom sync (v21 — semua tabel berisi state pengguna)

| Tabel | Kolom baru | Arti |
|---|---|---|
| `manga` | `updated_at INTEGER` (NULL), `row_version INTEGER NOT NULL DEFAULT 0`, `updated_by TEXT` (NULL) | Versi state pengguna manga (`user_favorite_at`, `user_notes`, `user_reader_flags`, `user_chapter_flags`). Refresh metadata remote TIDAK menaikkan `row_version` |
| `chapter` | `updated_at`, `row_version`, `updated_by` (sama) | Versi progres baca (`user_read`, `user_bookmark`, `user_last_page_read`) |
| `history` | `updated_at`, `row_version`, `updated_by` (sama) | Versi baris histori (dipakai F02/F28 + sync durasi — lihat §4.7) |
| `manga_track` | `updated_at`, `row_version`, `updated_by` (sama) | Versi state tracker manga |

Backfill migrasi: `row_version = 0`, `updated_at = NULL`,
`updated_by = NULL` untuk semua baris lama (jujur: tidak diketahui
kapan terakhir diubah — JANGAN isi dengan waktu migrasi). Baris baru
pasca-v21: `row_version = 1`, `updated_at = waktu insert`,
`updated_by = installationId`.

#### 4.1.2 Judul ternormalisasi (v22)

`manga.normalized_title TEXT` (NULL = belum dihitung / judul kosong
setelah normalisasi). Diisi oleh job backfill aplikasi pasca-migrasi
(bukan oleh `.sqm` — normalisasi adalah logika aplikasi §3.3, bukan
SQL). Indeks partial `WHERE normalized_title IS NOT NULL` (§5.2).

#### 4.1.3 Yang TIDAK ditambahkan ke tabel manga

- Tidak ada kolom `anilist_id`/`mal_id`/sejenis (ADR-02 — mapping
  generik §5.2).
- Tidak ada kolom rating pengguna (skor tetap di `manga_track`;
  manga tanpa tracker tidak punya skor — itu perilaku yang benar,
  bukan kekurangan).
- Tidak ada kolom `media_type`/`format` (manga/manhwa/manhua hanya
  tersirat dari sumber; bila dibutuhkan, itu enrichment §4.6, bukan
  kolom baru).
- Tidak ada `external_id` di `manga` (mapping generik §5.2).

### 4.2 Anime — tabel baru (v23)

#### 4.2.1 `anime_series`

| Kelompok | Kolom | Arti / aturan |
|---|---|---|
| Identitas | `id INTEGER NOT NULL PRIMARY KEY`; `provider TEXT NOT NULL` (kode allowlist §3.2 — tanpa CHECK SQL); `remote_id TEXT NOT NULL`; `UNIQUE(provider, remote_id)` | Satu baris per (provider, id provider). Entri yang sama dari provider lain = baris lain + `external_id_mapping` (§3.4) |
| Judul | `remote_title TEXT NOT NULL`; `normalized_title TEXT?` (dari §3.3; NULL bila belum dihitung) | Judul alternatif di `media_title` (§3.5), bukan di sini |
| Metadata remote | `remote_synopsis TEXT?`; `remote_status INTEGER NOT NULL` (enum anime: 0=unknown, 1=airing, 2=finished, 3=not_yet_aired, 4=cancelled — pemetaan per provider ada di adapter Stage 4, bukan di skema); `remote_format INTEGER NOT NULL DEFAULT 0` (0=unknown, 1=tv, 2=movie, 3=ova, 4=ona, 5=special, 6=music — mengikuti subtipe Kitsu, 04 §4); `remote_start_date INTEGER AS Instant?`; `remote_end_date INTEGER AS Instant?`; `remote_cover TEXT?`; `remote_banner TEXT?`; `remote_episode_count INTEGER?` (**NULL = tidak diketahui**; 0 hanya bila provider menyatakan 0 — praktis tidak pernah); `remote_duration_min INTEGER?` (durasi rata-rata per episode, NULL bila tidak diketahui); `remote_studios TEXT AS List<String>?` (adapter yang sama dengan `remote_genre` — terserialisasi, tidak bisa difilter di SQL; bila filter studio dibutuhkan, itu tabel normalisasi di luar v21–v24); `remote_genres TEXT AS List<String>?`; `remote_memo BLOB AS JsonObject NOT NULL` (data mentah provider, ADR-06) | Semua tanggal/jumlah NULL = tidak diketahui. Skor provider TIDAK disimpan di sini — skor adalah enrichment (§4.6) karena skor berbeda antar provider dan tidak sebanding (02 §F26: jangan gabungkan skor antar provider yang tak sebanding) |
| State pengguna | `user_favorite_at INTEGER AS Instant?` (NULL = tidak di pustaka; `0` = favorit sebelum waktu dicatat — pola yang sama dengan `manga`, agar aturan backup `favoriteAt` konsisten); `user_notes TEXT NOT NULL DEFAULT ''`; `user_status INTEGER NOT NULL DEFAULT 0` (enum lokal: 0=none, 1=watching, 2=completed, 3=on_hold, 4=dropped, 5=plan_to_watch — TERPISAH dari status tracker per layanan, lihat §4.2.4); `user_score REAL?` (NULL = belum dinilai; JANGAN 0 — 0 adalah skor yang valid di sebagian skala); `user_started_at INTEGER AS Instant?`; `user_finished_at INTEGER AS Instant?`; `user_rewatch_count INTEGER NOT NULL DEFAULT 0`; `user_notify_airing INTEGER AS Boolean NOT NULL DEFAULT 0` (opt-in notifikasi tayang F16 — kolom disiapkan v23, fitur DITAHAN Stage 1 sampai jadwal stabil) | `user_status = 2 (completed)` hanya boleh ditulis repository setelah lolos aturan §4.5 |
| State sistem | `state_last_update INTEGER AS Instant?` (kapan metadata terakhir di-refresh — indikator kesegaran untuk F13/F21); `state_next_airing INTEGER AS Instant?` (waktu tayang episode berikutnya yang diketahui, denormalisasi dari episode — NULL bila tidak ada/tidak diketahui); `state_initialized INTEGER AS Boolean NOT NULL DEFAULT 0` | `state_next_airing` diperbarui saat episode di-refresh; kalender membaca kolom ini + `anime_episode.air_date` |
| Sync | `updated_at`, `row_version`, `updated_by` (§4.7) | — |

Indeks (§5.3): `anime_series_user_favorite_at_index` (partial, pustaka);
`anime_series_provider_remote_id_index` (UNIQUE sudah mencakupnya —
tidak perlu indeks ganda); `anime_series_normalized_title_index`
(partial, F09/F26); `anime_series_state_next_airing_index` (kalender).

#### 4.2.2 `anime_season`

| Kolom | Arti / aturan |
|---|---|
| `id INTEGER NOT NULL PRIMARY KEY` | — |
| `series_id INTEGER NOT NULL`, `FK series_id REFERENCES anime_series(id) ON DELETE CASCADE` | — |
| `season_number INTEGER?` | Nomor musim (1, 2, …). NULL = season implisit/tunggal (§4.2.2a) atau tidak diketahui |
| `kind TEXT NOT NULL DEFAULT 'regular'` | `'regular'` / `'specials'` / `'anthology'`. Season specials menampung episode `episode_kind='special'` |
| `remote_title TEXT?` | Judul musim bila provider memberinya (mis. "Season 2: …") |
| `remote_episode_count INTEGER?` | NULL = tidak diketahui (per musim) |
| `remote_start_date`, `remote_end_date INTEGER AS Instant?` | NULL = tidak diketahui |
| `remote_memo BLOB AS JsonObject NOT NULL` | Data mentah provider |
| `updated_at`, `row_version`, `updated_by` | Season punya sedikit state pengguna (hampir tidak ada) — kolom tetap ada agar aturan sync seragam; `row_version` naik bila metadata season di-refresh? TIDAK — refresh metadata tidak menaikkan `row_version` (§4.7 butir 3). Kolom ada untuk konsistensi + masa depan |

**§4.2.2a — Season implisit (aturan final):** setiap `anime_series`
yang dibuat WAJIB punya ≥1 baris `anime_season` (dibuat repository
dalam transaksi yang sama dengan series). Bila provider tidak memberi
data musim, dibuat satu season implisit (`season_number = NULL`,
`kind = 'regular'`, `remote_title = NULL`). Episode SELALU punya
`season_id` — tidak ada episode tanpa season. Bila provider kemudian
memberi data musim, season implisit DIPECAH oleh repository (episode
dipindah ke season baru, season implisit dihapus bila kosong) — operasi
aplikasi, bukan migrasi. Drama mengikuti aturan yang sama (§4.3.2a).

**Unik:** `UNIQUE(series_id, season_number)` tidak berlaku untuk NULL
di SQLite (NULL ≠ NULL) — maka dipakai indeks unik partial:
`CREATE UNIQUE INDEX ... ON anime_season(series_id, season_number)
WHERE season_number IS NOT NULL` + indeks partial untuk implisit:
`CREATE UNIQUE INDEX ... ON anime_season(series_id) WHERE season_number
IS NULL` (maks. satu season implisit per series). Keduanya di §5.3.

#### 4.2.3 `anime_episode`

| Kolom | Arti / aturan |
|---|---|
| `id INTEGER NOT NULL PRIMARY KEY` | — |
| `series_id INTEGER NOT NULL`, `FK series_id REFERENCES anime_series(id) ON DELETE CASCADE` | Denormalisasi (selain `season_id`) agar query per series + kalender tidak perlu join season dulu; kedua FK CASCADE |
| `season_id INTEGER NOT NULL`, `FK season_id REFERENCES anime_season(id) ON DELETE CASCADE` | — |
| `number_text TEXT NOT NULL` | Nomor tampil verbatim dari provider: "12", "12.5", "0", "1". TIDAK dinormalisasi di sini — tampil apa adanya |
| `number_sort REAL?` | Kunci urut numerik (`"12.5"` → 12.5; `"0"` → 0.0). NULL bila tidak terurai sebagai angka (mis. "SP2" tanpa angka) — episode semacam itu diurutkan sesudah yang bernomor, lalu menurut `absolute_number`, lalu `id` |
| `absolute_number INTEGER?` | Nomor absolut lintas musim (1, 2, …; mis. One Piece). NULL = tidak diketahui |
| `episode_kind TEXT NOT NULL DEFAULT 'regular'` | `'regular'` / `'special'` / `'recap'` / `'trailer'` / `'movie'` / `'ova'` / `'ona'`. Hanya `'regular'` yang dihitung ke progres/penyelesaian (§4.5) |
| `remote_title TEXT?`; `remote_synopsis TEXT?` | NULL = tidak diketahui |
| `air_date INTEGER AS Instant?` | Tanggal tayang (UTC). NULL = TBA/tidak diketahui — JANGAN isi tanggal karangan (acceptance Stage 1 §1) |
| `duration_min INTEGER?` | Durasi episode, NULL = tidak diketahui |
| `remote_url TEXT?` | URL halaman episode di provider/sumber (katalog saja — bukan URL video; tidak ada pemutar, DECISIONS #19) |
| `remote_memo BLOB AS JsonObject NOT NULL` | Data mentah provider |
| `user_watched INTEGER AS Boolean NOT NULL DEFAULT 0` | Sudah ditonton |
| `user_watched_at INTEGER AS Instant?` | Kapan ditandai ditonton (NULL bila belum). Dipakai F02 (statistik tonton) + F28 (timeline) — tanpa tabel histori tonton terpisah |
| `user_rewatch_count INTEGER NOT NULL DEFAULT 0` | Jumlah tonton ulang episode ini |
| `updated_at`, `row_version`, `updated_by` | — |

**Unik:** `UNIQUE(season_id, episode_kind, number_text)` — dua episode
dalam satu season tidak boleh berbagi (kind + nomor tampil) yang sama.
**Indeks:** `(series_id, air_date)` (kalender F13 + `state_next_airing`);
`(season_id, number_sort, absolute_number, id)` (daftar episode terurut);
`(series_id, user_watched)` (hitung progres — partial `WHERE
user_watched = 1` dipertimbangkan; lihat §5.3).

#### 4.2.4 `anime_track` (F12 — tracker hub, progres episode)

Satu baris per `(series_id, tracker_id)` — cermin `manga_track`, dengan
semantik episode:

| Kolom | Arti / aturan |
|---|---|
| `id INTEGER NOT NULL PRIMARY KEY` | — |
| `series_id INTEGER NOT NULL`, `FK series_id REFERENCES anime_series(id) ON DELETE CASCADE` | — |
| `tracker_id INTEGER NOT NULL` | ID integer yang sama dengan `TrackerManager` (1 MAL, 2 AniList, 3 Kitsu, 4 Shikimori, 5 Bangumi, 6 Komga, 7 MangaUpdates, 8 Kavita, 9 Suwayomi, 10 Hikka, 11 MangaBaka, 12 Comick — terverifikasi §1.5). TIDAK ADA tracker baru yang ditambahkan skema ini |
| `remote_id INTEGER NOT NULL`; `remote_url TEXT NOT NULL`; `library_id INTEGER?`; `title TEXT NOT NULL` | Sama dengan `manga_track`. `remote_id` INTEGER karena ke-12 tracker yang ada memakai id numerik (disimpan sebagai Long di kode) — risiko id non-numerik dicatat di §10 D-14 |
| `status INTEGER NOT NULL` | Status NATIVE tracker (dipetakan di `*Utils.kt` tiap tracker — sama seperti manga). Status LOKAL kanonik tinggal di `anime_series.user_status` (§4.2.1) — keduanya boleh berbeda dan ditampilkan berdampingan, tidak digabung diam-diam (acceptance F12) |
| `score REAL NOT NULL` | Skor di tracker (mengikuti konvensi `manga_track`: REAL NOT NULL; 0 = belum dinilai di sisi tracker — ambiguitas warisan ini TIDAK diulang di kolom baru `anime_series.user_score` yang memakai NULL) |
| `last_episode_text TEXT?` | Episode terakhir yang dilaporkan ke tracker, sebagai teks (mis. "12") — BUKAN float. Tracker hanya menerima satu angka progres; nilai ini dihitung dari flag episode lokal (§4.5) |
| `episodes_watched INTEGER NOT NULL DEFAULT 0` | Jumlah episode REGULAR yang ditonton (dihitung, specials tidak masuk). Nilai yang dikirim ke tracker sebagai progres. Disimpan agar sync tidak perlu menghitung ulang tiap kali + agar konflik dapat diputuskan (§4.7) |
| `start_date`, `finish_date INTEGER AS Instant?`; `private INTEGER AS Boolean NOT NULL DEFAULT 0` | Sama dengan `manga_track` |
| `updated_at`, `row_version`, `updated_by` | — |

**UNIQUE(series_id, tracker_id)** + indeks `(tracker_id, remote_id)`
(cermin `manga_track_tracker_id_remote_id_index`, dipakai dedup F09).

**JANGAN kirim progres episode sebagai `last_chapter_read`**
(acceptance F12 — satuan berbeda). `manga_track` tidak pernah dipakai
untuk anime — bila ada kode yang melakukannya, itu bug, bukan reuse.

### 4.3 Drama — tabel baru (v23, cermin anime dengan perbedaan yang dicatat)

`drama_show`, `drama_season`, `drama_episode`, `drama_track` memakai
bentuk yang SAMA dengan §4.2 (kolom, aturan season implisit, aturan
episode, aturan track) dengan perbedaan berikut — dan HANYA berikut:

| Tabel | Perbedaan dari padanan anime |
|---|---|
| `drama_show` | Tambah `remote_country TEXT?` (kode negara asal, mis. `'KR'`/`'JP'`/`'CN'`/`'TH'` — dari TMDB `origin_country`); `remote_show_type TEXT?` (mis. `'k-drama'`/`'j-drama'`/`'c-drama'`/`'thai'`/lainnya — nilai dari provider, tanpa CHECK agar tipe baru tidak butuh migrasi); `remote_network TEXT?` (stasiun/platform pertama, mis. tvN — satu TEXT, bukan tabel; bila filter multi-network dibutuhkan, itu di luar v21–v24); `remote_original_language TEXT?` (kode bahasa, mis. `'ko'`). TIDAK ADA `remote_format` (format TV/movie/OVA adalah konsep anime — drama memakai `remote_show_type` + `episode_kind='movie'` bila film) |
| `drama_season` | Sama persis dengan `anime_season` (termasuk season implisit §4.2.2a — drama tanpa musim konvensional, mis. miniseri/antologi, memakai season implisit atau `kind='anthology'`) |
| `drama_episode` | Sama persis dengan `anime_episode`, ditambah `broadcast_order INTEGER?` (urutan tayang bila berbeda dari urutan penomoran — mis. episode ditayangkan di luar urutan; NULL = sama dengan urutan nomor) |
| `drama_track` | Sama persis dengan `anime_track` (tracker yang sama; status lokal kanonik di `drama_show.user_status`, enum yang sama dengan §4.2.1) |

**Keputusan yang dicatat (bukan dihindari):** duplikasi empat tabel
adalah biaya yang dibayar sadar (ADR-01). Satu tabel `series` bersama
dengan kolom `kind` DITOLAK karena: FK dan indeks per domain menjadi
campuran, aturan "drama punya negara/tipe, anime punya format/studio"
menjadi kolom NULL bergantian, dan query kalender/progres per domain
harus selalu memfilter `kind` (risiko lupa filter = data bocor antar
domain). Bila di masa depan terbukti duplikasi ini mahal, penggabungan
dilakukan lewat ADR baru + migrasi — bukan lewat kolom `kind` yang
ditambahkan diam-diam di Stage 3.

### 4.4 Metadata manga/anime/drama — ringkas

| Media | Sumber metadata utama (Stage 4) | Field yang WAJIB ada sebelum tampil sebagai "lengkap" | Field yang BOLEH NULL selamanya |
|---|---|---|---|
| Manga | Sumber katalog yang sudah ada (`remote_*` di `manga`) + enrichment F10 | `remote_title`, `source_id`, `remote_url` | author, artist, description, genre, cover, tanggal |
| Anime | Kitsu (katalog tanpa kunci), Bangumi, Shikimori; AniList DITAHAN; Jikan hanya fallback read-only | `provider`, `remote_id`, `remote_title` | synopsis, studio, genre, tanggal mulai/selesai, jumlah episode, cover, durasi |
| Drama | TMDB (butuh kunci owner, 00 §8 #3), TVmaze (tanpa kunci) | `provider`, `remote_id`, `remote_title` | synopsis, negara, network, tanggal, jumlah episode, cover, durasi |

Metadata yang tidak diketahui TIDAK PERNAH diisi dengan nilai karangan
(tanggal hari ini, jumlah episode 12 sebagai default, skor 0 sebagai
"belum dinilai" di kolom baru). Layar menampilkan state kosong yang
jujur (acceptance Stage 1 §1: "empty (jujur, bukan angka karangan)").

### 4.5 Status tracking + progres + aturan selesai (final)

**Enum status lokal kanonik** (sama untuk anime + drama;
`anime_series.user_status` / `drama_show.user_status`):

| Nilai | Arti | Kapan boleh ditulis |
|---|---|---|
| 0 `NONE` | Bukan di pustaka / tanpa status | Default; juga saat dihapus dari pustaka |
| 1 `WATCHING` | Sedang ditonton | Pengguna memilih, atau otomatis saat episode pertama ditandai ditonton (dan status masih NONE/PLAN_TO_WATCH) |
| 2 `COMPLETED` | Selesai | HANYA bila aturan selesai §4.5a lolos — diperiksa repository tiap kali |
| 3 `ON_HOLD` | Dijeda | Pengguna memilih |
| 4 `DROPPED` | Dihentikan | Pengguna memilih |
| 5 `PLAN_TO_WATCH` | Rencana tonton | Pengguna memilih (watchlist F15/F22) |

Status tracker per layanan (`anime_track.status` /
`drama_track.status`) adalah nilai NATIVE tracker (berbeda per layanan)
dan TIDAK disamakan paksa dengan enum lokal — pemetaan ada di
`*Utils.kt` tiap tracker (pola `manga_track` yang sudah ada).

**§4.5a — Aturan selesai (mengikat, diuji §8):**

```
completed(series) ⟺
    remote_episode_count IS NOT NULL
    AND remote_episode_count > 0
    AND count(episode WHERE series_id = ? AND episode_kind = 'regular'
              AND user_watched = 1) = remote_episode_count
```

- `remote_episode_count` NULL → TIDAK PERNAH completed (apa pun
  jumlah episode yang ditonton — pengguna bisa menonton 50 episode
  serial yang sedang tayang tanpa serial itu "selesai").
- Specials/recap/trailer/movie/ova/ona TIDAK dihitung di kedua sisi.
- Bila provider kemudian mengoreksi `remote_episode_count` (mis. dari
  12 menjadi 24 saat musim baru diumumkan), series yang tadinya
  COMPLETED kembali menjadi WATCHING secara otomatis pada refresh
  berikutnya (repository memeriksa ulang; `user_finished_at` dikosongkan
  bila status kembali — dengan jejak di `activity_event`).
- Persen selesai untuk tampilan: `watched_regular / remote_episode_count`
  bila total diketahui; bila tidak diketahui, tampilkan hitungan
  ("37 episode ditonton") TANPA persen (persen dari total yang tidak
  diketahui adalah angka karangan).
- Manga TIDAK memakai aturan ini (manga tidak punya "total chapter"
  yang andal di `manga` — progres manga tetap `readCount/totalChapters`
  dari `libraryView`, dan kartu progres menyembunyikan diri bila belum
  ada chapter dibaca, DECISIONS #22).

**Progres tonton (per episode):** satu-satunya sumber kebenaran adalah
`anime_episode.user_watched` / `drama_episode.user_watched` (+
`user_watched_at`). `anime_track.episodes_watched` adalah turunan yang
disimpan (cache hitungan) — bila berbeda dari hitungan flag, flag yang
menang dan cache dihitung ulang. `last_episode_text` dihitung dari
episode regular dengan `number_sort` terbesar yang ditonton (bila ada;
bila episode ditonton di luar urutan, yang dikirim ke tracker adalah
JUMLAH, bukan nomor terakhir — sebagian tracker hanya menerima jumlah;
yang mana dipakai per tracker diputuskan adapter Stage 4, bukan skema).

**Rewatch:** `user_rewatch_count` di series/show + per episode.
Menandai episode yang sudah ditonton sebagai "ditonton lagi" menaikkan
`user_rewatch_count` episode itu (bukan mengubah `user_watched` —
yang sudah 1 tetap 1). Status REWATCHING bukan nilai enum tersendiri:
series dengan `user_rewatch_count > 0` dan `user_status = WATCHING`
ditampilkan sebagai "menonton ulang" di UI (keputusan presentasi,
bukan kolom baru).

### 4.6 Enrichment (F10) + availability (F30)

**`media_enrichment`** (§5.4): satu baris per
`(media_kind, local_id, field_name, provider)`. `field_name` dari
allowlist di kode aplikasi (v1: `description`, `cover`, `genres`,
`rating`, `studios`, `alternative_titles`, `status`, `start_date`,
`end_date` — menambah field baru TIDAK butuh migrasi, hanya entri
allowlist + test). `field_value` TEXT (untuk `genres`/`studios`/
`alternative_titles`: JSON list yang sama formatnya dengan
`StringListColumnAdapter`). `fetched_at` + `ttl_seconds` (TTL usulan
per provider — lihat acceptance Stage 1 §4; angka TTL resmi hanya yang
dipublikasikan provider, sisanya diberi label "usulan").

**Aturan merge enrichment (final):**
1. Field dengan `is_user_locked = 1` TIDAK PERNAH ditimpa (pengguna
   mengunci lewat tombol "kunci field" di detail — acceptance F10).
2. Field kosong dari provider (`NULL`/string kosong/list kosong) TIDAK
   menghapus nilai yang ada.
3. Di antara provider: `fetched_at` terbaru menang per field — KECUALI
   bila provider itu sudah tidak diizinkan lagi (mis. AniList dicoret)
   — barisnya tetap ada sampai purge, tapi tidak lagi menang.
4. Nilai enrichment TIDAK PERNAH ditulis ke kolom `remote_*` tabel
   domain (kolom `remote_*` hanya dari sumber katalog asal) — layar
   membaca enrichment sebagai lapisan tampil terpisah. Ini menjaga
   `updateRemote`/`insertNetworkManga` tidak menimpa enrichment.
5. **Batas TMDB (§1.C):** baris enrichment/availability dari TMDB
   TIDAK BOLEH dipakai untuk melatih/memvalidasi ML/AI (F01/F17/F27
   hanya boleh menampilkan/mengurutkan data TMDB apa adanya — 04 §14
   R13). Batas ini ditegakkan di lapisan rekomendasi (Agent 11, Stage 4),
   bukan di SQL — tapi skema mencatat `provider='tmdb'` pada tiap baris
   agar audit dapat membuktikan asal data.

**`media_availability`** (§5.4): satu baris per
`(media_kind, local_id, provider, region, availability_kind,
provider_name)`. `region` = kode negara ISO (mis. `'ID'`, `'US'`).
`availability_kind ∈ {'stream','rent','buy','free','theater'}` (tanpa
CHECK SQL — allowlist kode). `fetched_at` + `expires_at` WAJIB diisi
untuk baris TMDB (cache maks. 6 bulan — 04 §7 Terms §1.C; bila
`expires_at` terlewat, baris dianggap basi dan TIDAK ditampilkan sebagai
"tersedia" — tampilkan "tidak diketahui/basi"). Bila lisensi TMDB
berakhir/dicabut (§1.D): purge SEMUA baris `provider='tmdb'` dari kedua
tabel + cover yang di-cache — operasi aplikasi yang diuji (§8, daftar
uji kepatuhan).
**Pembedaan tegas (F30):** availability = "provider metadata
menyatakan tersedia di region ini" — BUKAN janji bahwa stream itu legal/
berfungsi. Layar wajib membedakan "metadata ada" vs "legal tersedia"
(acceptance F30).

### 4.7 Progress read/watch + sync conflict resolution (final, local-first)

#### 4.7.1 Kolom versi — kontrak penulisan

| Kolom | Tipe | Aturan |
|---|---|---|
| `updated_at` | `INTEGER` (epoch-ms UTC) | Waktu mutasi user-state terakhir di perangkat ini. NULL = pra-v21/tidak diketahui (diperlakukan sebagai yang PALING LAMA dalam LWW). Ditulis oleh repository dalam pernyataan yang sama dengan mutasi (bukan trigger, ADR-03). Jam perangkat; skew dicatat di butir 5 |
| `row_version` | `INTEGER NOT NULL DEFAULT 0` | Naik 1 (+1) pada SETIAP mutasi user-state. TIDAK naik saat refresh metadata remote (`remote_*`, `state_*`). Backfill v21: 0. Baris baru: 1 |
| `updated_by` | `TEXT` (NULL) | `installationId` perangkat penulis terakhir (`BasePreferences.installationId`; default `""` bila belum ada — bila kosong, tulis NULL agar "tidak diketahui" tetap NULL, bukan string kosong). Tie-break LWW + audit |

**Yang termasuk "user-state" (menaikkan versi):** `manga.user_favorite_at/
user_notes/user_reader_flags/user_chapter_flags`;
`chapter.user_read/user_bookmark/user_last_page_read`;
`history.read_at` (reset/baru) — `read_duration` diatur §4.7.3;
`manga_track.*` (semua kolom kecuali `id`); semua `user_*` di tabel
baru; `collection_rule`, `reading_profile`, `activity_event` (append-only,
versi = 1 selamanya).
**Yang TIDAK menaikkan versi:** semua `remote_*`, semua `state_*`
(kecuali `state_*` yang ditulis pengguna — tidak ada), `remote_memo`.

#### 4.7.2 Idempotency — `op_id` deterministik

Setiap mutasi user-state yang masuk `sync_outbox` membawa
`op_id TEXT NOT NULL UNIQUE` dengan format deterministik:

```
op_id = <device_id> + ":" + <entity_kind> + ":" + <entity_id> + ":" + <row_version_baru>
```

Contoh: `a1b2:manga:42:7` = perangkat `a1b2`, manga id 42, versi 7.
Sifat: (a) mutasi yang sama (perangkat + entitas + versi yang sama)
yang dikirim dua kali punya `op_id` yang sama → penerima kedua kalinya
adalah no-op (cek `sync_applied_op` dulu); (b) tidak ada UUID acak yang
harus disimpan di luar outbox; (c) `row_version` yang naik menjamin
setiap mutasi baru punya `op_id` baru. Bila `installationId` kosong
(belum diinisialisasi), repository WAJIB menginisialisasi dulu sebelum
menulis outbox (jangan pakai string kosong sebagai device id — dua
perangkat dengan id kosong akan bertabrakan `op_id`).

**Tabel plumbing (v21, §5.1):**
- `sync_outbox(id PK, op_id TEXT NOT NULL UNIQUE, entity_kind TEXT NOT
  NULL, entity_id INTEGER NOT NULL, op_type TEXT NOT NULL
  ('upsert'/'delete'), payload_json TEXT NOT NULL, base_row_version
  INTEGER NOT NULL, created_at INTEGER NOT NULL, device_id TEXT NOT
  NULL, status TEXT NOT NULL DEFAULT 'pending', attempts INTEGER NOT
  NULL DEFAULT 0)` — `payload_json` = objek JSON field→nilai BARU untuk
  field yang berubah (bukan seluruh baris — hemat + jelas). Status:
  `pending` → `sent` → `acked` / `failed` (retry berbatas — batas
  percobaan diputuskan adapter sync Stage 4, bukan skema).
- `sync_applied_op(op_id TEXT NOT NULL PRIMARY KEY, applied_at INTEGER
  NOT NULL, entity_kind TEXT NOT NULL, entity_id INTEGER NOT NULL)` —
  dedup inbound; purge berkala (op lebih lama dari 90 hari boleh dihapus
  — keputusan retensi §5.1; tanpa purge tabel ini tumbuh tanpa batas).
- `sync_state(scope TEXT NOT NULL PRIMARY KEY, last_row_version INTEGER
  NOT NULL DEFAULT 0, updated_at INTEGER, device_id TEXT)` — satu baris
  per scope (`'manga'`, `'chapter'`, `'anime'`, …) untuk resume sync;
  scope baru = baris baru, bukan kolom baru.

#### 4.7.3 Kebijakan konflik per field (final)

"Konflik" = dua perangkat mengubah field yang sama saat offline, lalu
keduanya sync. Resolver berjalan di penerima (dan di pengirim saat
mendorong), deterministik, tanpa bertanya ke pengguna di v21–v24
(single-user, multi-device; konflik interaktif adalah pekerjaan masa
depan bila backend ada — dicatat di §10 D-02).

| Field | Kebijakan | Alasan |
|---|---|---|
| `user_read`, `user_watched`, `user_bookmark` (boolean) | **LWW** `(updated_at, updated_by)` | Unmark harus dapat diekspresikan — OR-merge ("true menang") akan membuat "tandai belum dibaca" tidak pernah menang. Risiko: unmark lama menimpa mark baru bila jam skew — diterima, dicatat butir 5 |
| `user_last_page_read` (Int) | **LWW** `(updated_at, updated_by)` | JANGAN ambil max: pengguna yang membaca ulang dari halaman 1 akan "kalah" dari posisi lama bila max dipakai. LWW menghormati intent terakhir |
| `read_duration` (akumulasi) | **Penjumlahan delta idempotent** | SATU-SATUNYA field yang dijumlahkan. Pengirim mengirim DELTA sesi (`+42000 ms`, `op_id` unik), bukan total. Penerima menerapkan delta hanya bila `op_id` belum ada di `sync_applied_op`; bila sudah ada → no-op. `history.upsert` lokal yang sudah menjumlahkan (`read_duration + excluded`) TIDAK dipakai untuk sync — sync membaca delta dari outbox, bukan total lokal. Bila delta hilang (restore dari backup — outbox tidak ikut backup, §6), durasi yang hilang TIDAK direkonstruksi (dicatat sebagai kehilangan yang diketahui, bukan dihitung ulang dari total) |
| `user_status`, `user_score`, `user_notes`, `user_favorite_at`, `start_date`, `finish_date`, `title` (tracker) | **LWW** `(updated_at, updated_by)` | `user_notes`: LWW seluruh nilai (tidak ada merge teks — CRDT teks di luar scope; dicatat sebagai batas). `user_favorite_at`: NULL adalah nilai (unfavorite adalah op, bukan ketiadaan op) |
| `user_watched_at` (per episode) | **LWW** per episode | Mengikuti `user_watched` |
| `episodes_watched`, `last_episode_text` (cache hitungan tracker) | **Dihitung ulang, bukan di-resolve** | Penerima menghitung ulang dari flag episode lokal SETELAH menerapkan flag yang masuk. Nilai yang datang dari remote dipakai hanya sebagai petunjuk bila flag episode belum ada (kasus: tracker diubah dari web) |
| Status COMPLETED | **Tidak pernah di-resolve sebagai nilai** | Penerima menghitung ulang dari §4.5a. Nilai COMPLETED yang datang dari remote yang tidak lolos aturan lokal DITOLAK (dan dicatat di `activity_event` sebagai "completed ditolak — total tidak diketahui") |
| `remote_*` (metadata) | **LWW per `state_last_update`** | Metadata terbaru menang; refresh yang lebih lama (mis. dari cache basi) tidak menimpa yang lebih baru. Tidak menaikkan `row_version` |
| Hapus (`delete` op) vs ubah | **Delete menang bila `updated_at` delete > `updated_at` ubah terakhir**; bila ubah lebih baru, delete ditolak dan baris dipertahankan (tombstone dicatat di outbox sampai ack) | Tanpa tombstone, delete yang disync akan "hidup kembali" dari perangkat lain. Tombstone = baris outbox `op_type='delete'` yang dipertahankan sampai semua perangkat ack — retensi tombstone diputuskan adapter sync (bukan skema) |

**Butir 5 — Jam perangkat (skew):** `updated_at` memakai jam
perangkat (UTC epoch-ms). Skew antar perangkat (satu perangkat 10
menit lebih cepat) dapat membalik urutan LWW. Mitigasi v21–v24:
(a) tie-break deterministik `updated_by` (lexicographic) bila
`updated_at` sama persis; (b) `row_version` per perangkat TIDAK
dipakai sebagai urutan global (versi hanya bermakna di perangkat
asalnya); (c) bila backend kelak ada, backend memberi `server_at`
sebagai sumber urutan kedua — kolomnya BELUM ditambahkan (menambahnya
sekarang tanpa backend adalah spekulasi; dicatat di §10 D-02).
Dampak residual diterima dan ditulis di sini, bukan disembunyikan.

**Butir 6 — Offline:** semua mutasi menulis DB lokal + outbox dalam
SATU transaksi SQLDelight (keduanya commit atau keduanya gagal).
Tanpa backend, outbox hanya menumpuk (`status='pending'`) — aplikasi
tetap berfungsi penuh offline; tidak ada blokir, tidak ada error sync
yang mengganggu (status sync ditampilkan sebagai "belum disinkronkan —
tanpa backend", bukan sebagai error).

### 4.8 Koleksi pengguna (F03)

- **Koleksi manual yang sudah ada** dipertahankan: `category` +
  `manga_category` (manga saja). TIDAK dimigrasi ke tabel generik di
  v21–v24 (biaya dual-write/migrasi > manfaat untuk Wave A — lihat
  §10 D-07).
- **Koleksi dinamis (baru, v24) — `collection_rule`:** `id PK`,
  `name TEXT NOT NULL`, `media_kind TEXT NOT NULL`
  (`'manga'`/`'anime'`/`'drama'`/`'all'`), `rule_json TEXT NOT NULL`
  (predikat terstruktur berversi, contoh: `{"v":1,"all":[{"field":
  "status","op":"=","value":1},{"field":"unread","op":">","value":0}]}`),
  `rule_version INTEGER NOT NULL DEFAULT 1`, `is_dynamic INTEGER NOT
  NULL DEFAULT 1`, `sort_order INTEGER NOT NULL DEFAULT 0`,
  `created_at`, `updated_at`, `row_version`, `updated_by`.
  Evaluasi di aplikasi (bukan SQL mentah): field yang boleh dipakai
  adalah allowlist kecil (`status`, `unread`, `source`, `genre`,
  `updated_recently`, `favorite`, `score`) — query SQL dibangun dari
  predikat terstruktur dengan placeholder (aturan skill `sql` #1:
  identifier dari allowlist, nilai dari placeholder). `rule_json` yang
  tidak valid (field di luar allowlist, JSON rusak) → koleksi
  menampilkan state error yang jujur, bukan crash dan bukan semua item.
  Koleksi dinamis TIDAK menyalin anggotanya ke `manga_category`
  (dievaluasi saat dibaca — bila dievaluasi sekali lalu disalin, ia
  menjadi koleksi manual yang basi).
- **Kategori lintas media (manual):** DITUNDA — §10 D-07 (dual-write
  `manga_category` + tabel generik baru vs migrasi satu kali; butuh
  keputusan koordinator sebelum Stage 3 menulisnya).

### 4.9 Jadwal rilis (F13/F21) — tanpa tabel jadwal terpisah

Tidak ada tabel `schedule`. Jadwal adalah **query** atas data yang
sudah ada:

- Anime: `anime_episode.air_date` (NULL = TBA) + `anime_series.
  state_next_airing` (denormalisasi) + `anime_series.remote_status`.
- Drama: `drama_episode.air_date` + `drama_show.state_next_airing`.
- Kalender membaca episode dengan `air_date` dalam rentang +
  `user_favorite_at IS NOT NULL` (hanya yang diikuti — jadwal serial
  yang tidak diikuti tidak membanjiri kalender).
- Kesegaran: `state_last_update` per series/show adalah indikator
  freshness (acceptance F21: "source freshness indicators"). Episode
  dengan `air_date` yang sudah lewat tapi `user_watched = 0` dan
  `state_last_update` sudah lama = "jadwal mungkin basi" (ditampilkan
  dengan penanda, bukan dianggap pasti tayang).
- Alasan tidak ada tabel jadwal: tabel jadwal akan menduplikasi
  `air_date` episode dan drift darinya; satu sumber kebenaran
  (episode) lebih murah + lebih benar. Bila Stage 4 menemukan provider
  yang memberi jadwal tanpa detail episode (mis. Bangumi `/calendar`),
  jadwal itu ditulis SEBAGAI episode (dengan `remote_title` NULL bila
  tak ada judul) — bukan ke tabel terpisah.

### 4.10 Availability (F30) — lihat §4.6 + §5.4

Satu-satunya tambahan di sini: availability TIDAK PERNAH menjadi
kolom di `anime_series`/`drama_show` (ketersediaan berubah per region
dan per waktu; kolom tunggal akan basi dan menyesatkan). Selalu baris
`media_availability` ber-TTL.

### 4.11 Profil baca (F05) — v24

- **`reading_profile`:** `id PK`, `name TEXT NOT NULL UNIQUE`,
  `settings_json TEXT NOT NULL` (arah baca, skala, fit mode, perilaku
  navigasi, override tema — skema JSON berversi `{"v":1,...}`),
  `is_default INTEGER NOT NULL DEFAULT 0` (maks. satu default — ditegakkan
  aplikasi, bukan UNIQUE partial yang rapuh), `created_at`,
  `updated_at`, `row_version`, `updated_by`.
- **`media_profile`:** junction `(media_kind TEXT, local_id INTEGER,
  profile_id INTEGER FK CASCADE, UNIQUE(media_kind, local_id))` —
  override per judul. Tanpa baris = pakai profil default global
  (default global disimpan di SharedPreferences — bukan DB — karena
  itu preferensi aplikasi, bukan data relasional; mengikuti preseden
  `user_reader_flags` yang hari ini juga preferensi-per-manga).
- Aturan: memilih profil TIDAK PERNAH menimpa `user_reader_flags` /
  `user_chapter_flags` global diam-diam (TASK_2 F05) — profil hanya
  berlaku saat diterapkan; melepas profil mengembalikan flag global
  yang lama (flag global tidak dihapus saat profil dipakai).

---

## 5. Proposal skema SQLDelight v21–v24 (FINAL Stage 2)

**Cara membaca:** tiap sub-bagian = SATU file `.sqm` (satu versi) +
perubahan `.sq` yang menyertainya. Sketsa DDL di bawah ini ditulis dalam
dialek SQLDelight/SQLite 3.38 (dialek `sqlite-3-38`, §1.1) dan mengikuti
konvensi penamaan repo (`snake_case`, prefiks `remote_`/`user_`/`state_`,
indeks `<tabel>_<kolom>_index`). **Ini desain, bukan file final** —
Stage 3 menulis `.sq`/`.sqm` yang sebenarnya (termasuk pernyataan
query, adapter di `DatabaseBindings.kt`, dan model domain) dan WAJIB
menjaga kesetaraan ini: `CREATE` segar di versi terbaru HARUS
menghasilkan skema yang sama dengan migrasi berurutan dari v20 (§8.4).
Bila Stage 3 menemukan sketsa ini tidak dapat ditulis apa adanya
(mis. batasan SQLDelight), yang diubah adalah penulisan — bukan
keputusan — dan perubahan itu dicatat di dokumen ini sebagai amandemen
Stage 3.

**Aturan umum semua versi:**
- Satu `.sqm` per versi; JANGAN ubah `.sqm` yang sudah terkirim
  (1–20 dan, setelah terkirim, 21–24); JANGAN lompat nomor.
- `ALTER TABLE ... ADD COLUMN` hanya untuk kolom nullable ATAU
  `NOT NULL` dengan `DEFAULT` (batas SQLite — skill `sqlite`).
- Setiap `.sqm` yang menyentuh `manga`/`chapter`/`history` WAJIB
  drop + recreate ketiga view dengan definisi yang TIDAK BERUBAH
  (lihat §7.3 — `M.*` di `libraryView` membeku saat view dibuat).
- Tidak ada `DROP TABLE` data pengguna di v21–v24. Tidak ada
  `DELETE FROM <tabel pengguna>` di `.sqm` mana pun.
- Setiap tabel baru: PK `INTEGER NOT NULL PRIMARY KEY` (aturan skill
  `sql` #2 — BIGINT/INTEGER PK; UUID acak ditolak karena fragmentasi
  B-tree), setiap kolom FK diindeks (aturan #4), `FOREIGN KEY ...
  ON DELETE CASCADE` ke induk domain.
- `TEXT` tanpa batas panjang (aturan skill `sql` #7 — `varchar(255)`
  adalah cargo-cult); tanggal sebagai `INTEGER` epoch-ms UTC
  (bukan TEXT ISO8601 — konsisten dengan adapter `Instant` yang ada);
  boolean sebagai `INTEGER 0/1` (SQLite tidak punya BOOLEAN — skill
  `sqlite`); skor/angka pecahan sebagai `REAL` hanya bila provider
  memang memberi pecahan (skor tracker), bukan untuk uang/jumlah.

### 5.1 v21 — Fondasi sync (kolom versi + outbox) — 21.sqm

**Tujuan:** satu-satunya prasyarat F07 yang dapat dibangun tanpa
backend. Tidak ada tabel domain baru. Tidak ada perubahan perilaku
tampilan.

**Perubahan `.sq` (definisi tabel):** tambah tiga kolom ke tiap tabel
di §4.1.1 (`manga`, `chapter`, `history`, `manga_track`) —
`updated_at INTEGER`, `row_version INTEGER NOT NULL DEFAULT 0`,
`updated_by TEXT`. Definisi `CREATE TABLE` di tiap `.sq` diperbarui
agar `CREATE` segar dan hasil migrasi sama (§8.4).

**Isi 21.sqm (sketsa):**

```sql
-- v21: fondasi sync local-first (ADR-03). Aditif saja; tidak ada rebuild.
-- Backfill: row_version = 0, updated_at/updated_by = NULL (tidak diketahui, bukan waktu migrasi).

ALTER TABLE manga ADD COLUMN updated_at INTEGER;
ALTER TABLE manga ADD COLUMN row_version INTEGER NOT NULL DEFAULT 0;
ALTER TABLE manga ADD COLUMN updated_by TEXT;

ALTER TABLE chapter ADD COLUMN updated_at INTEGER;
ALTER TABLE chapter ADD COLUMN row_version INTEGER NOT NULL DEFAULT 0;
ALTER TABLE chapter ADD COLUMN updated_by TEXT;

ALTER TABLE history ADD COLUMN updated_at INTEGER;
ALTER TABLE history ADD COLUMN row_version INTEGER NOT NULL DEFAULT 0;
ALTER TABLE history ADD COLUMN updated_by TEXT;

ALTER TABLE manga_track ADD COLUMN updated_at INTEGER;
ALTER TABLE manga_track ADD COLUMN row_version INTEGER NOT NULL DEFAULT 0;
ALTER TABLE manga_track ADD COLUMN updated_by TEXT;

CREATE TABLE sync_outbox(
    id INTEGER NOT NULL PRIMARY KEY,
    op_id TEXT NOT NULL UNIQUE,
    entity_kind TEXT NOT NULL,
    entity_id INTEGER NOT NULL,
    op_type TEXT NOT NULL, -- 'upsert' | 'delete' (allowlist kode; tanpa CHECK agar op baru tak butuh rebuild)
    payload_json TEXT NOT NULL,
    base_row_version INTEGER NOT NULL,
    created_at INTEGER NOT NULL,
    device_id TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'pending', -- 'pending' | 'sent' | 'acked' | 'failed'
    attempts INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE sync_applied_op(
    op_id TEXT NOT NULL PRIMARY KEY,
    applied_at INTEGER NOT NULL,
    entity_kind TEXT NOT NULL,
    entity_id INTEGER NOT NULL
);

CREATE TABLE sync_state(
    scope TEXT NOT NULL PRIMARY KEY,
    last_row_version INTEGER NOT NULL DEFAULT 0,
    updated_at INTEGER,
    device_id TEXT
);

-- View dibaca dari manga/chapter/history: drop + recreate dengan definisi
-- yang TIDAK BERUBAH (aturan §7.3).
DROP VIEW historyView;
DROP VIEW libraryView;
DROP VIEW updatesView;
-- ... definisi ketiga view disalin byte-identik dari *.sq ...
```

**Indeks v21 (dengan alasan query):**

| Indeks | Alasan query |
|---|---|
| `sync_outbox_status_created_at_index ON sync_outbox(status, created_at)` | Pekerja sync mengambil op `pending` tertua dulu (`WHERE status='pending' ORDER BY created_at`) — equality `status` dulu, lalu sort `created_at` (skill `sql` #3) |
| `sync_outbox_entity_index ON sync_outbox(entity_kind, entity_id)` | Mencari op yang belum terkirim untuk satu entitas (mis. sebelum menghapus baris — pastikan tidak ada op pending yang akan menghidupkannya lagi) |
| `sync_applied_op_entity_index ON sync_applied_op(entity_kind, entity_id)` | Audit/diagnosis "op apa saja yang pernah diterapkan untuk entitas ini" |

**Backward compatibility:** semua kolom baru nullable/ber-default —
baris lama terbaca tanpa perubahan; query lama yang tidak menyebut
kolom baru tetap jalan; view di-recreate tanpa perubahan definisi.
**Retensi outbox (keputusan):** `sync_applied_op` boleh di-purge untuk
`applied_at` > 90 hari (job aplikasi, bukan migrasi — 90 hari melebihi
jendela offline yang wajar untuk satu pengguna; bila backend kelak
punya retensi sendiri, angka ini ditinjau ulang). `sync_outbox` dengan
`status='acked'` boleh dihapus setelah ack tercatat; `pending`/`failed`
TIDAK PERNAH dihapus otomatis.

### 5.2 v22 — Identitas + mapping + judul (22.sqm)

**Tujuan:** fondasi F09/F18/F26/F27 tanpa satu pun tabel domain baru.

**Isi 22.sqm (sketsa):**

```sql
-- v22: identitas lintas provider (ADR-02) + judul ternormalisasi (§3.3).

ALTER TABLE manga ADD COLUMN normalized_title TEXT;
-- Backfill normalized_title dilakukan job aplikasi pasca-migrasi (bukan SQL).

CREATE TABLE external_id_mapping(
    id INTEGER NOT NULL PRIMARY KEY,
    media_kind TEXT NOT NULL, -- 'manga' | 'anime' | 'drama' (allowlist kode)
    local_id INTEGER NOT NULL,
    provider TEXT NOT NULL, -- kode provider §3.2 (allowlist kode)
    external_id TEXT NOT NULL,
    confidence REAL NOT NULL DEFAULT 1.0, -- 0.0..1.0; 1.0 = dari provider langsung / diverifikasi
    provenance TEXT, -- 'provider:<nama>' | 'user' | 'merge:<relation_id>' | 'import:<sumber>'
    verified_at INTEGER, -- NULL = belum diverifikasi
    created_at INTEGER NOT NULL,
    UNIQUE(media_kind, local_id, provider, external_id)
);

CREATE TABLE media_title(
    id INTEGER NOT NULL PRIMARY KEY,
    media_kind TEXT NOT NULL,
    local_id INTEGER NOT NULL,
    title TEXT NOT NULL,
    normalized_title TEXT,
    title_kind TEXT NOT NULL DEFAULT 'alternative', -- 'main' | 'alternative' | 'native' | 'english' | 'romaji'
    UNIQUE(media_kind, local_id, normalized_title)
);

CREATE TABLE media_relation(
    id INTEGER NOT NULL PRIMARY KEY,
    from_kind TEXT NOT NULL,
    from_local_id INTEGER NOT NULL,
    to_kind TEXT NOT NULL,
    to_local_id INTEGER NOT NULL,
    relation_type TEXT NOT NULL, -- 'same_work' | 'adaptation' | 'source' | 'sequel' | 'prequel' | 'spinoff' | 'side_story' | 'alternative'
    confidence REAL NOT NULL DEFAULT 1.0,
    provider TEXT, -- provider asal relasi; NULL bila dari pengguna
    verified_at INTEGER, -- NULL = belum diverifikasi
    created_at INTEGER NOT NULL,
    UNIQUE(from_kind, from_local_id, to_kind, to_local_id, relation_type)
);

-- manga disentuh (kolom baru) -> view drop + recreate, definisi TIDAK BERUBAH (§7.3).
DROP VIEW historyView;
DROP VIEW libraryView;
DROP VIEW updatesView;
-- ... definisi ketiga view disalin byte-identik dari *.sq ...
```

**Indeks v22 (dengan alasan query):**

| Indeks | Alasan query |
|---|---|
| `external_id_mapping_provider_index ON external_id_mapping(provider, external_id)` | Reverse lookup: "entitas lokal mana yang memakai id provider ini?" — query dedup F09 + impor tracker. Equality `provider` dulu, lalu `external_id` (skill `sql` #3) |
| `external_id_mapping_media_index ON external_id_mapping(media_kind, local_id)` | "Semua id eksternal untuk entitas ini" — detail + ekspor backup. (UNIQUE di atas sudah mencakup `(media_kind, local_id, provider, external_id)` sebagai awalan — indeks ini REDUNDAN dengan UNIQUE dan TIDAK dibuat; dicatat di sini agar Stage 3 tidak menambahkannya. Aturan skill `sql`: periksa prefix redundan sebelum menambah indeks.) |
| `media_title_normalized_index ON media_title(normalized_title) WHERE normalized_title IS NOT NULL` | Pencarian universal F26 + kandidat dedup F09 atas judul ternormalisasi (partial — baris tanpa judul ternormalisasi tidak masuk indeks) |
| `media_title_media_index ON media_title(media_kind, local_id)` | "Semua judul untuk entitas ini" — detail + ekspor backup |
| `media_relation_from_index ON media_relation(from_kind, from_local_id)` | "Relasi keluar dari entitas ini" — graf relasi F18/F27 |
| `media_relation_to_index ON media_relation(to_kind, to_local_id)` | "Relasi masuk ke entitas ini" — graf relasi dua arah |

**Backward compatibility:** tiga tabel baru kosong; kolom
`manga.normalized_title` NULL sampai job backfill jalan (job boleh
gagal/tertunda — pencarian tetap jalan lewat `remote_title` seperti
sebelumnya). Tidak ada perilaku yang berubah untuk pengguna yang tidak
memakai F09/F18.

### 5.3 v23 — Anime + drama (23.sqm)

**Tujuan:** F11–F15, F19–F22, F24 (fondasi data). Tidak menyentuh
tabel lama — maka TIDAK ada drop/recreate view di 23.sqm.

**Isi 23.sqm (sketsa — kolom lengkap di §4.2/§4.3; di sini bentuk
`CREATE TABLE` + indeks):**

```sql
-- v23: agregat anime + drama (ADR-01). Tabel baru saja; tabel lama tak disentuh.

CREATE TABLE anime_series(
    id INTEGER NOT NULL PRIMARY KEY,
    provider TEXT NOT NULL,
    remote_id TEXT NOT NULL,
    remote_title TEXT NOT NULL,
    normalized_title TEXT,
    remote_synopsis TEXT,
    remote_status INTEGER NOT NULL DEFAULT 0,
    remote_format INTEGER NOT NULL DEFAULT 0,
    remote_start_date INTEGER,
    remote_end_date INTEGER,
    remote_cover TEXT,
    remote_banner TEXT,
    remote_episode_count INTEGER,
    remote_duration_min INTEGER,
    remote_studios TEXT, -- List<String> terserialisasi (adapter yang sama dengan manga.remote_genre)
    remote_genres TEXT, -- List<String> terserialisasi
    remote_memo BLOB NOT NULL,
    user_favorite_at INTEGER,
    user_notes TEXT NOT NULL DEFAULT '',
    user_status INTEGER NOT NULL DEFAULT 0,
    user_score REAL,
    user_started_at INTEGER,
    user_finished_at INTEGER,
    user_rewatch_count INTEGER NOT NULL DEFAULT 0,
    user_notify_airing INTEGER NOT NULL DEFAULT 0,
    state_last_update INTEGER,
    state_next_airing INTEGER,
    state_initialized INTEGER NOT NULL DEFAULT 0,
    updated_at INTEGER,
    row_version INTEGER NOT NULL DEFAULT 0,
    updated_by TEXT,
    UNIQUE(provider, remote_id)
);

CREATE TABLE anime_season(
    id INTEGER NOT NULL PRIMARY KEY,
    series_id INTEGER NOT NULL,
    season_number INTEGER,
    kind TEXT NOT NULL DEFAULT 'regular',
    remote_title TEXT,
    remote_episode_count INTEGER,
    remote_start_date INTEGER,
    remote_end_date INTEGER,
    remote_memo BLOB NOT NULL,
    updated_at INTEGER,
    row_version INTEGER NOT NULL DEFAULT 0,
    updated_by TEXT,
    FOREIGN KEY(series_id) REFERENCES anime_series(id) ON DELETE CASCADE
);

CREATE TABLE anime_episode(
    id INTEGER NOT NULL PRIMARY KEY,
    series_id INTEGER NOT NULL,
    season_id INTEGER NOT NULL,
    number_text TEXT NOT NULL,
    number_sort REAL,
    absolute_number INTEGER,
    episode_kind TEXT NOT NULL DEFAULT 'regular',
    remote_title TEXT,
    remote_synopsis TEXT,
    air_date INTEGER,
    duration_min INTEGER,
    remote_url TEXT,
    remote_memo BLOB NOT NULL,
    user_watched INTEGER NOT NULL DEFAULT 0,
    user_watched_at INTEGER,
    user_rewatch_count INTEGER NOT NULL DEFAULT 0,
    updated_at INTEGER,
    row_version INTEGER NOT NULL DEFAULT 0,
    updated_by TEXT,
    UNIQUE(season_id, episode_kind, number_text),
    FOREIGN KEY(series_id) REFERENCES anime_series(id) ON DELETE CASCADE,
    FOREIGN KEY(season_id) REFERENCES anime_season(id) ON DELETE CASCADE
);

CREATE TABLE anime_track(
    id INTEGER NOT NULL PRIMARY KEY,
    series_id INTEGER NOT NULL,
    tracker_id INTEGER NOT NULL,
    remote_id INTEGER NOT NULL,
    remote_url TEXT NOT NULL,
    library_id INTEGER,
    title TEXT NOT NULL,
    status INTEGER NOT NULL,
    score REAL NOT NULL,
    last_episode_text TEXT,
    episodes_watched INTEGER NOT NULL DEFAULT 0,
    start_date INTEGER,
    finish_date INTEGER,
    private INTEGER NOT NULL DEFAULT 0,
    updated_at INTEGER,
    row_version INTEGER NOT NULL DEFAULT 0,
    updated_by TEXT,
    UNIQUE(series_id, tracker_id),
    FOREIGN KEY(series_id) REFERENCES anime_series(id) ON DELETE CASCADE
);

-- drama_show / drama_season / drama_episode / drama_track: bentuk yang sama,
-- dengan perbedaan §4.3 (drama_show: + remote_country, remote_show_type,
-- remote_network, remote_original_language; tanpa remote_format;
-- drama_episode: + broadcast_order INTEGER).
```

**Indeks v23 (dengan alasan query):**

| Indeks | Alasan query |
|---|---|
| `anime_series_user_favorite_at_index ON anime_series(user_favorite_at) WHERE user_favorite_at IS NOT NULL` | Pustaka anime (cermin `manga_user_favorite_at_index`) — partial, hanya baris pustaka |
| `anime_series_normalized_title_index ON anime_series(normalized_title) WHERE normalized_title IS NOT NULL` | Kandidat dedup F09 + pencarian lokal (cermin v22) |
| `anime_series_state_next_airing_index ON anime_series(state_next_airing) WHERE user_favorite_at IS NOT NULL` | Kalender F13: "apa yang tayang berikutnya dari yang saya ikuti" — partial pustaka |
| `anime_season_series_index ON anime_season(series_id)` | FK diindeks (skill `sql` #4) + daftar season per series |
| `anime_season_implicit_unique ON anime_season(series_id) WHERE season_number IS NULL` | Maks. satu season implisit per series (§4.2.2a) — UNIQUE partial, bukan indeks biasa |
| `anime_season_number_unique ON anime_season(series_id, season_number) WHERE season_number IS NOT NULL` | Nomor musim unik per series (NULL dikecualikan — SQLite menganggap NULL berbeda) |
| `anime_episode_series_air_index ON anime_episode(series_id, air_date)` | Kalender per series + `state_next_airing` (equality `series_id`, lalu range/sort `air_date`) |
| `anime_episode_air_index ON anime_episode(air_date) WHERE air_date IS NOT NULL` | Kalender global F13/F21: episode yang tayang dalam rentang (partial — TBA tidak masuk indeks) |
| `anime_episode_season_order_index ON anime_episode(season_id, number_sort, absolute_number, id)` | Daftar episode terurut per season (tiebreak `id` deterministik — skill `sql`: `ORDER BY` tanpa tiebreak unik tidak deterministik) |
| `anime_episode_series_watched_index ON anime_episode(series_id, user_watched)` | Hitung progres per series (`watched_regular / total`) tanpa scan seluruh episode |
| `anime_track_tracker_remote_index ON anime_track(tracker_id, remote_id)` | Dedup F09 via tracker (cermin `manga_track_tracker_id_remote_id_index`) |
| (drama: cermin yang sama dengan prefiks `drama_`) | Alasan yang sama per domain |

**Backward compatibility:** semua tabel baru kosong; tidak ada baris
lama yang berubah. **Anoboy/Jucelebrity TIDAK di-migrasi di SQL**
(§7.5): favorit Anoboy/Jucelebrity tetap sebagai baris `manga` sampai
pekerjaan penautan aplikasi Stage 3 selesai — pengguna tidak kehilangan
apa pun; yang berubah hanyalah: entri anime/drama BARU tidak lagi
ditulis sebagai `manga`.

**Catatan kolom `remote_memo BLOB NOT NULL` tanpa DEFAULT:** mengikuti
`manga.remote_memo`/`chapter.remote_memo` (yang juga `NOT NULL` tanpa
default di `.sq` — nilai `{}` ditulis aplikasi saat insert, via
`MemoColumnAdapter`). Stage 3 WAJIB mengikuti pola yang sama (jangan
tambah `DEFAULT '{}'` di `.sq` bila `.sq` manga tidak memakainya —
konsistensi dengan pola yang ada lebih penting daripada kenyamanan).

### 5.4 v24 — Manga/library + enrichment + availability + aktivitas (24.sqm)

**Tujuan:** Wave A (F02/F03/F08/F09) + F10 + F30 + F28 (fondasi data).
Tidak menyentuh tabel lama — TIDAK ada drop/recreate view di 24.sqm.

**Isi 24.sqm (sketsa):**

```sql
-- v24: koleksi dinamis, enrichment, availability, aktivitas, genre, profil baca.

CREATE TABLE collection_rule(
    id INTEGER NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    media_kind TEXT NOT NULL, -- 'manga' | 'anime' | 'drama' | 'all'
    rule_json TEXT NOT NULL,
    rule_version INTEGER NOT NULL DEFAULT 1,
    is_dynamic INTEGER NOT NULL DEFAULT 1,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL,
    updated_at INTEGER,
    row_version INTEGER NOT NULL DEFAULT 0,
    updated_by TEXT
);

CREATE TABLE media_enrichment(
    id INTEGER NOT NULL PRIMARY KEY,
    media_kind TEXT NOT NULL,
    local_id INTEGER NOT NULL,
    field_name TEXT NOT NULL, -- allowlist kode §4.6
    field_value TEXT NOT NULL,
    provider TEXT NOT NULL,
    fetched_at INTEGER NOT NULL,
    ttl_seconds INTEGER,
    is_user_locked INTEGER NOT NULL DEFAULT 0,
    UNIQUE(media_kind, local_id, field_name, provider)
);

CREATE TABLE media_availability(
    id INTEGER NOT NULL PRIMARY KEY,
    media_kind TEXT NOT NULL,
    local_id INTEGER NOT NULL,
    provider TEXT NOT NULL,
    region TEXT NOT NULL,
    availability_kind TEXT NOT NULL, -- 'stream' | 'rent' | 'buy' | 'free' | 'theater'
    provider_name TEXT,
    deep_link TEXT,
    fetched_at INTEGER NOT NULL,
    expires_at INTEGER,
    UNIQUE(media_kind, local_id, provider, region, availability_kind, provider_name)
);

CREATE TABLE activity_event(
    id INTEGER NOT NULL PRIMARY KEY,
    event_type TEXT NOT NULL, -- 'read_chapter' | 'watch_episode' | 'status_change' | 'added_to_library' | 'finished_series' | 'started_series' | ...
    media_kind TEXT NOT NULL,
    local_id INTEGER NOT NULL,
    detail_json TEXT,
    occurred_at INTEGER NOT NULL,
    device_id TEXT,
    sync_op_id TEXT UNIQUE -- dedup event dari sync (F28: tanpa event ganda)
);

CREATE TABLE manga_genre(
    manga_id INTEGER NOT NULL,
    genre TEXT NOT NULL,
    UNIQUE(manga_id, genre),
    FOREIGN KEY(manga_id) REFERENCES manga(id) ON DELETE CASCADE
);

CREATE TABLE reading_profile(
    id INTEGER NOT NULL PRIMARY KEY,
    name TEXT NOT NULL UNIQUE,
    settings_json TEXT NOT NULL,
    is_default INTEGER NOT NULL DEFAULT 0,
    created_at INTEGER NOT NULL,
    updated_at INTEGER,
    row_version INTEGER NOT NULL DEFAULT 0,
    updated_by TEXT
);

CREATE TABLE media_profile(
    media_kind TEXT NOT NULL,
    local_id INTEGER NOT NULL,
    profile_id INTEGER NOT NULL,
    UNIQUE(media_kind, local_id),
    FOREIGN KEY(profile_id) REFERENCES reading_profile(id) ON DELETE CASCADE
);
```

**Indeks v24 (dengan alasan query):**

| Indeks | Alasan query |
|---|---|
| `media_enrichment_media_index ON media_enrichment(media_kind, local_id, field_name)` | Baca semua enrichment satu judul per field (detail) — equality kind+id, lalu field |
| `media_enrichment_provider_index ON media_enrichment(provider, fetched_at)` | Purge/refresh per provider (mis. purge TMDB bila lisensi berakhir §1.D; refresh yang kedaluwarsa) |
| `media_availability_media_index ON media_availability(media_kind, local_id, region)` | "Di mana judul ini tersedia untuk saya?" — equality kind+id+region |
| `media_availability_expiry_index ON media_availability(expires_at) WHERE expires_at IS NOT NULL` | Purge/refresh cache kedaluwarsa (khususnya TMDB ≤6 bulan) |
| `activity_event_time_index ON activity_event(occurred_at DESC)` | Timeline F28 (kronologis menurun) — sort DESC di indeks |
| `activity_event_media_index ON activity_event(media_kind, local_id, occurred_at DESC)` | Timeline per judul + dedup per media |
| `manga_genre_genre_index ON manga_genre(genre)` | Filter/agregasi genre F01/F08 di SQL (menutup celah §1.4 — genre terserialisasi). Backfill dari `remote_genre` dilakukan job aplikasi pasca-migrasi (bukan `.sqm`) |
| `media_profile_profile_index ON media_profile(profile_id)` | FK diindeks (skill `sql` #4) + "judul apa saja memakai profil ini" (saat profil dihapus/diubah) |

**Backward compatibility:** semua tabel baru kosong. `manga_genre`
kosong sampai job backfill jalan — filter genre tetap jalan app-side
dari `remote_genre` seperti sebelumnya sampai backfill selesai (job
boleh tertunda; bukan gate rilis). `activity_event` kosong sampai ada
aktivitas baru — histori lama TIDAK diimpor ke event (riwayat baca
tetap di `history`; timeline F28 membaca `history` + episode
`user_watched_at` + `activity_event` untuk periode sebelum v24 —
sumber ganda ini dicatat sebagai batas, bukan disembunyikan).

### 5.5 Yang TIDAK masuk v21–v24 (dicatat eksplisit, bukan dilupakan)

| Yang tidak dibuat | Alasan / ke mana |
|---|---|
| Tabel `download_queue` / status unduhan | F04 adalah Wave F (resource-intensive); diputuskan di slice F04 — §10 D-11. Unduhan tetap file + `dl_index_cache_v3` |
| Tabel `stats` / agregat statistik | F02 dihitung dari `history` + `user_watched_at` episode (query agregat). Bila Agent 13 membuktikan query agregat lambat di pustaka besar, tabel agregat ditambah di versi berikutnya via ADR — bukan sekarang (jangan optimalisasi prematur) |
| Tabel `schedule` / `calendar` | Jadwal adalah query atas `air_date` (§4.9) |
| Tabel `search_history` | Riwayat pencarian (bila dibutuhkan F26) adalah SharedPreferences (bukan data relasional) sampai ada kebutuhan retensi/query — diputuskan Stage 8 |
| Tabel `recommendation` | F01/F17/F27 tidak punya engine (tidak ada skill engine rekomendasi — 00 §6 Wave E terakhir). Skor/rekomendasi provider ditampilkan apa adanya (bukan dilatih — batas TMDB §1.C) |
| Kolom `server_at` (timestamp backend) | Belum ada backend — menambahnya sekarang adalah spekulasi (ADR-03, §4.7 butir 5) |
| Tabel `media` / `media_item` gabungan | Ditolak ADR-02 |
| Kolom `anilist_id` / `mal_id` / `tmdb_id` di tabel domain | Ditolak ADR-02 — mapping generik §5.2 |
| `user_position_ms` (posisi tonton) | Tidak ada pemutar (DECISIONS #19) — posisi tonton tanpa pemutar tidak bermakna |
| Perubahan apa pun pada `manga_track` selain kolom sync v21 | `manga_track` tetap milik manga; anime/drama punya track sendiri (§4.2.4) |

---

## 6. Backup `.tachibk` — dampak + nomor Proto baru (FINAL Stage 2)

Format dipertahankan (DECISIONS #7): streaming Protobuf + gzip, tanpa
nomor versi format eksplisit — versioning lewat nomor field Proto.
Restore membaca model Protobuf dan menulis lewat repository +
`updateFromBackup` (pola `coalesce` — field backup yang kosong tidak
menimpa data yang ada). Prinsip yang mengikat (R10, 00 §7): **setiap
tabel baru berisi data pengguna masuk model backup ATAU daftar eksplisit
"tidak di-backup + alasan"**. Tidak ada opsi "diam-diam tidak masuk".

### 6.1 Aturan nomor Proto (mengikat Stage 3)

1. Nomor yang sudah terpakai (§1.4) TIDAK PERNAH dipakai ulang untuk
   field berbeda. Nomor yang dikomentari sebagai pensiun (10, 11, 12,
   15, 102, 106, 109 di `BackupManga`; 11, 12 di `BackupChapter`;
   100 top-level `backupBrokenSources`) TIDAK PERNAH dipakai ulang —
   komentar "1.x value not used in 0.x" berarti "tidak dipakai di 0.x",
   bukan "bebas dipakai ulang". (Preseden `BackupCategory` nomor 3
   yang dipakai ulang dari `updateInterval` menjadi `id` adalah
   preseden yang TIDAK boleh diulang — ia hanya aman karena kedua
   pemakaian berada di era format yang berbeda; di era yang sama,
   reuse = korupsi data lama.)
2. Field baru WAJIB punya nilai default di model Kotlin (agar backup
   lama tanpa field itu tetap bisa dibaca) dan WAJIB memakai nomor
   yang belum pernah dipakai di model itu.
3. Model baru (anime/drama/dll.) memakai penomoran sendiri mulai dari
   1 (namespace per message) — yang butuh alokasi top-level hanyalah
   daftar di `Backup` itu sendiri (§6.2).

### 6.2 Alokasi nomor Proto baru — PROPOSAL (butuh keputusan owner §10 D-03)

Nomor top-level di `Backup` yang bebas hari ini: 3–99 (kecuali 100),
102, 103, 107+. Alokasi yang diusulkan (angka-angka ini menjadi
PERMANEN begitu dipakai — tidak bisa diubah tanpa memutus backup lama):

| Nomor top-level (baru) | Field | Isi |
|---|---|---|
| `107` | `backupAnime: List<BackupAnimeSeries>` | `anime_series` + season + episode + `anime_track` + judul (`media_title` yang kind='anime') + mapping eksternal milik anime |
| `108` | `backupDrama: List<BackupDramaShow>` | `drama_show` + season + episode + `drama_track` + judul + mapping eksternal milik drama |
| `109` | `backupCollections: List<BackupCollectionRule>` | `collection_rule` (+ `media_category` bila D-07 memutuskan tabel generik — bila tidak, hanya rule) |
| `110` | `backupActivity: List<BackupActivityEvent>` | `activity_event` (tanpa `sync_op_id`? — `sync_op_id` ikut disimpan agar restore tidak menduplikasi event saat sync nanti; diputuskan Stage 3 bersama implementasi) |
| `111` | `backupReadingProfiles: List<BackupReadingProfile>` | `reading_profile` + `media_profile` |

Di dalam `BackupManga` (bebas hari ini: 19–99 kecuali 100, dan 114+):

| Nomor di `BackupManga` (baru) | Field | Isi |
|---|---|---|
| `114` | `externalIds: List<BackupExternalId>` | Baris `external_id_mapping` milik manga ini (provider + external_id + confidence + provenance + verified_at) |
| `115` | `titles: List<BackupMediaTitle>` | Baris `media_title` milik manga ini (judul alternatif) |

Di dalam `BackupAnimeSeries` / `BackupDramaShow` (model baru, nomor
mulai dari 1): `1 provider`, `2 remoteId`, `3 title`,
`4 synopsis`, `5 status`, `6 format/showType`, `7 startDate`,
`8 endDate`, `9 cover`, `10 banner`, `11 episodeCount`,
`12 durationMin`, `13 studios/genres`, `14 favoriteAt`,
`15 userStatus`, `16 userScore`, `17 notes`, `18 seasons`,
`19 tracking`, `20 externalIds`, `21 titles`, `22 memo`,
`23 nextAiring`, `24 notifyAiring`, `25 rewatchCount` — penomoran
final per model ditulis Stage 3 bersama modelnya (yang mengikat di
sini hanyalah nomor top-level 107–111 + 114/115 di `BackupManga`).

**Relasi lintas media (`media_relation`)** ikut backup sebagai bagian
dari `BackupAnimeSeries`/`BackupDramaShow`/`BackupManga`? — TIDAK
sebagai field sendiri. Relasi disimpan sekali, di sisi `from`:
tiap model backup membawa daftar `relations` (relasi keluar dari
entitas itu). Nomor di tiap model baru dialokasikan Stage 3.
Alasan: relasi adalah data pengguna (tautan manual F09/F18) — bila
tidak ikut backup, tautan manual hilang diam-diam saat restore (R10).

### 6.3 Daftar eksplisit "tidak di-backup + alasan" (final)

| Tabel / data | Alasan tidak ikut backup |
|---|---|
| `media_enrichment` | Dapat dibangun ulang dari provider (cache ber-TTL + provenance). Restore yang memulihkan enrichment basi lebih buruk daripada refresh ulang. Pengecualian: field yang `is_user_locked = 1` (koreksi pengguna) — field itu ikut backup sebagai bagian dari model media yang bersangkutan (bukan sebagai enrichment) — diputuskan Stage 3 bersama model backup |
| `media_availability` | Cache ber-TTL per region (TMDB ≤6 bulan). Dapat dibangun ulang; menyimpannya berarti memulihkan klaim "tersedia" yang mungkin sudah basi |
| `sync_outbox`, `sync_applied_op`, `sync_state` | Plumbing sync perangkat-lokal. Outbox yang pending HILANG saat restore — konsekuensi yang dicatat: setelah restore, bila backend kelak ada, perangkat harus melakukan re-sync penuh (unggah state saat ini) karena delta yang belum terkirim tidak dapat direkonstruksi. Ini diterima karena alternatifnya (backup op yang belum terkirim lalu menerapkannya dua kali) lebih berbahaya |
| `manga_genre` | Turunan dari `manga.remote_genre` (dapat dihitung ulang dari backup manga). Backfill ulang pasca-restore |
| File chapter unduhan, file cover | Sudah tidak ikut backup hari ini (§4.3 dokumen Stage 0 — tetap berlaku) |
| Token OAuth / kredensial | TIDAK PERNAH ikut backup (S5 — dikecualikan eksplisit, bukan hanya lewat prefiks `__PRIVATE_`; uji Stage 9: backup dengan `privateSettings=true`, buktikan token tidak ada di file) |
| `normalized_title` (kolom) | Dihitung ulang dari judul (fungsi §3.3) — bukan data pengguna |

### 6.4 Kompatibilitas restore (kontrak)

- Backup LAMA (tanpa field 107–111) tetap bisa di-restore ke aplikasi
  BARU: field baru default kosong (daftar kosong) — anime/drama lama
  tidak ada, jadi tidak ada yang hilang.
- Backup BARU ke aplikasi LAMA: field Proto yang tidak dikenal
  DIABAIKAN oleh protobuf (bukan error) — pengguna yang downgrade
  kehilangan data anime/drama diam-diam. Ini konsekuensi yang sama
  dengan downgrade skema (§7.4): satu-satunya "rollback" adalah restore
  `.tachibk` — dan restore dari backup baru ke aplikasi lama tidak
  memulihkan tabel baru. Catatan rilis WAJIB menyebut ini bila rilis
  membawa v23/v24.
- Restore TIDAK PERNAH menghapus data anime/drama yang sudah ada di
  perangkat kecuali backup secara eksplisit memuat entri yang sama
  (dikenali via `(provider, remote_id)` / `(source_id, remote_url)`) —
  mengikuti pola `updateFromBackup` + `coalesce` yang sudah ada.
- Test restore ada di §8.5 (round-trip + restore backup Mihon lama).

---

## 7. Strategi migrasi langkah-demi-langkah (FINAL Stage 2)

### 7.1 Urutan rilis (satu versi = satu rilis yang dapat di-review)

| Langkah | File | Isi | Gate sebelum lanjut |
|---|---|---|---|
| 0 — Gate | (test dulu) | Test migrasi §8 ditulis + hijau untuk rantai v20→v21 di CI, SEBELUM 21.sqm ditulis. Fixture v20 dibangun dari `migrate(driver, 0, 20)` + data representatif (§8.3) | Test gate hijau; koordinator menyetujui penambahan dependensi test (§10 D-08) |
| 1 | `21.sqm` | Kolom sync (§5.1) + `sync_outbox`/`sync_applied_op`/`sync_state` + recreate 3 view (definisi tak berubah) | Test v20→v21 (§8.4): data utuh, `user_version=21`, `create==migrate` |
| 2 | `22.sqm` | `external_id_mapping`/`media_title`/`media_relation` + `manga.normalized_title` + recreate 3 view + job backfill `normalized_title` (aplikasi, bukan SQL) | Test v21→v22; backfill tidak memblokir buka aplikasi (job latar, idempotent, dapat dilanjutkan) |
| 3 | `23.sqm` | 8 tabel anime/drama (§5.3) + indeks. TIDAK ada migrasi data Anoboy/Jucelebrity di SQL | Test v22→v23; penautan Anoboy/Jucelebrity dikerjakan aplikasi terpisah (§7.5) + diuji fixture |
| 4 | `24.sqm` | 7 tabel §5.4 + indeks + job backfill `manga_genre` (aplikasi) | Test v23→v24; backfill genre idempotent |
| 5 | Backup | Model backup §6.2 (nomor Proto 107–111 + 114/115) + creator/restorer + `BackupSchemaScreen` | Test round-trip §8.5; restore backup Mihon lama tetap jalan |

**Aturan urutan yang mengikat:** v23 (tabel anime/drama) TIDAK BOLEH
didahului oleh v22 (identitas/mapping) — tanpa mapping, episode anime
yang masuk dari dua provider tidak dapat didedup. v21 (sync) TIDAK
BOLEH dilewati — tabel v23/v24 membawa kolom sync sejak lahir; bila
kolom sync ditambahkan belakangan ke tabel yang sudah berisi data
anime, backfill `row_version`/`updated_at` menjadi pekerjaan terpisah
yang rawan. **Tidak ada "v21–v24 dalam satu .sqm"** — satu file per
versi, masing-masing reviewable, masing-masing punya test (§8).

### 7.2 Pola migrasi yang dipakai (dan yang dilarang)

**Dipakai di v21–v24:**
- `ALTER TABLE ... ADD COLUMN` (nullable / NOT NULL + DEFAULT) —
  satu-satunya DDL untuk tabel lama.
- `CREATE TABLE` + `CREATE INDEX` (termasuk partial + unique partial)
  untuk tabel baru.
- Drop + recreate view HANYA bila menyentuh tabel dasarnya, dengan
  definisi yang tidak berubah (§7.3).
- Transaksi driver: SQLDelight menjalankan tiap `.sqm` dalam transaksi
  (bila gagal, `user_version` tidak naik — diuji §8.6).

**DILARANG di v21–v24:**
- Rebuild tabel lama gaya 17.sqm/19.sqm (`*_copy`/`*_temp`, `DROP TABLE`
  lalu isi ulang, `PRAGMA legacy_alter_table`) — TIDAK ADA kebutuhan
  yang membenarkannya di keempat versi ini. Bila kebutuhan muncul di
  masa depan: ADR baru + alasan tertulis di `.sqm` + test fixture
  besar + anjuran backup (§7.4) + persetujuan koordinator.
- `DELETE FROM <tabel pengguna>` / dedup / penggabungan baris di
  `.sqm` — dilarang (§3.4).
- `DROP TABLE` apa pun kecuali tabel `*_copy`/`*_temp` sementara
  dalam pola rebuild yang (saat ini) dilarang — praktisnya: tidak ada
  `DROP TABLE` di v21–v24.
- Mengubah `.sqm` yang sudah terkirim (1–20, lalu 21–24 setelah
  terkirim) — `verifySqlDelightMigration` menangkapnya di CI; yang
  sudah terlanjur salah diperbaiki dengan migrasi MAJU berikutnya,
  bukan edit.
- `fallbackToDestructiveMigration`, `deleteDatabase()` di jalur
  upgrade, atau penghapusan massal dari jalur migrasi — tetap 0 hit
  (verifikasi Stage 0 §3.3 tetap berlaku; satu-satunya penghapusan
  yang disengaja adalah aksi pengguna eksplisit di layar Hapus
  Database, yang hanya menyentuh manga non-pustaka).

### 7.3 Aturan view (mengikat — jebakan yang sudah diantisipasi upstream)

1. Setiap `.sqm` yang mengubah kolom tabel `manga`/`chapter`/`history`
   (v21, v22) WAJIB `DROP VIEW historyView; DROP VIEW libraryView;
   DROP VIEW updatesView;` di awal dan me-recreate ketiganya di akhir
   file dengan definisi yang **byte-identik** dengan `.sq` saat ini.
   Alasan: `libraryView` memakai `SELECT M.*` — daftar kolom view
   membeku saat view dibuat; tanpa recreate, view tidak melihat kolom
   baru (tidak fatal, tapi membuat skema hasil migrasi ≠ skema hasil
   `CREATE` segar — dan §8.4 menguji kesetaraan itu).
2. `.sqm` yang TIDAK menyentuh tabel dasar view (v23, v24) TIDAK
   BOLEH menyentuh view (jangan drop/recreate tanpa alasan — setiap
   sentuhan adalah peluang gagal).
3. Test §8.4 (create == migrate) adalah penangkap otomatis bila
   aturan ini dilanggar: bila view tidak di-recreate, perbandingan
   `sqlite_master` akan menunjukkan perbedaan definisi view.

### 7.4 Anjuran backup sebelum upgrade berisiko

v21–v24 semuanya aditif (risiko rendah) — TIDAK ada anjuran backup
khusus per rilis. Yang tetap berlaku umum: auto-backup yang sudah ada
(`BackupCreator(isAutoBackup)`) + catatan rilis yang menyebut migrasi.
Bila suatu hari sebuah migrasi butuh rebuild (pola yang saat ini
dilarang §7.2), rilis itu WAJIB: (a) menganjurkan backup eksplisit
sebelum upgrade, (b) menyebut migrasi di catatan rilis, (c) membawa
test fixture besar (§8.7).

### 7.5 Penautan Anoboy/Jucelebrity (bukan migrasi SQL — pekerjaan aplikasi Stage 3)

Favorit Anoboy (anime) + Jucelebrity (drama) hari ini adalah baris
`manga` (dengan `chapter` berisi episode sebagai `SChapter`). Yang
dilakukan Stage 3 (aplikasi, BUKAN `.sqm`):

1. Saat pengguna membuka entri Anoboy/Jucelebrity yang sudah ada,
   aplikasi menawarkan (bukan memaksa) "tautkan ke katalog anime/
   drama": membuat `anime_series`/`drama_show` baru (provider
   `anoboy`/`jucelebrity`, `remote_id` dari URL) + baris
   `external_id_mapping` + relasi `same_work` ke baris `manga` lama.
2. Baris `manga` lama TIDAK dihapus dan TIDAK disembunyikan otomatis
   (pengguna bisa menghapusnya sendiri bila mau — aksi pengguna,
   bukan migrasi).
3. Pencocokan ke provider metadata (Kitsu/TMDB/dll.) untuk penautan
   itu memakai aturan §3.4 (bukti kuat dulu; judul hanya kandidat;
   pengguna mengonfirmasi).
4. Keputusan yang masih terbuka untuk koordinator (§10 D-06): apakah
   penautan ditawarkan satu-per-satu (saat dibuka) atau sekali jalan
   (job pasca-upgrade dengan layar konfirmasi massal). Yang TIDAK
   boleh: penautan otomatis tanpa konfirmasi di latar belakang.

### 7.6 Rollback (yang benar-benar tersedia)

1. **Tidak ada down-migration.** SQLDelight hanya maju. "Rollback"
   versi aplikasi = tetap di versi skema lama dengan merilis hotfix
   yang membawa migrasi maju berikutnya.
2. **Jaring pengaman = backup `.tachibk`** (§6) + anjuran eksplisit
   (§7.4). Bila migrasi gagal di perangkat pengguna: karena tidak ada
   destructive fallback, kegagalan migrasi = aplikasi tidak bisa dibuka
   (bukan data hilang diam-diam). Itu perilaku yang benar — jangan
   "memperbaiki" dengan menambahkan fallback destruktif. Perbaikan
   lewat hotfix migrasi maju + panduan restore dari `.tachibk`.
3. **Expand-migrate-contract (skill `sql`):** tahap ekspansi (v21–v24:
   tambah kolom/tabel nullable) dan tahap kontraksi (hapus kolom/tabel
   lama — TIDAK ADA di v21–v24) dipisah ke rilis berbeda, agar versi
   lama dan baru dapat hidup berdampingan selama satu rilis.
4. **Kompensasi ala Saga (pola skill workflow-orchestration, tanpa
   Temporal):** untuk operasi multi-langkah di level aplikasi (merge
   duplikat F09, impor backup besar, penautan §7.5), daftarkan
   kompensasi SEBELUM mengeksekusi (simpan salinan baris yang akan
   diubah), jalankan langkah, dan bila gagal, jalankan kompensasi
   berurutan terbalik. Pola ini berlaku untuk operasi aplikasi —
   BUKAN untuk `.sqm` (yang sudah transaksional di driver).

---

## 8. Test migrasi — GATE Stage 3 (dirancang SEBELUM tabel anime/drama pertama)

**Status hari ini (terverifikasi §1.5): 0 test migrasi skema.**
Gate ini adalah prasyarat Stage 3 (TASK_2 §7 Stage 3 + 00 §4 aturan 3:
"test migrasi dulu, baru tabel anime/drama"). **Tidak ada test → tidak
ada merge `.sqm` baru** (aturan §9 dokumen Stage 0 butir 8, dipertahankan).

### 8.1 Di mana test tinggal

- Lokasi BARU: `data/src/test/` (tidak ada hari ini — dibuat Stage 3).
  Modul `data` adalah pemilik skema (`Database`, `.sq`, `.sqm`), jadi
  test migrasi tinggal di `data`, bukan di `app`.
- Bahasa: Kotlin; paket yang disarankan:
  `bacabareng.data.migration` (mengikuti paket `bacabareng.data`).

### 8.2 Framework + dependensi (final — ADR-05)

| Kebutuhan | Pilihan final | Bukti / alasan |
|---|---|---|
| Runner + asersi | JUnit Jupiter 6.1.3 + Kotest assertions 6.2.7 (`libs.bundles.test`) | Standar repo (00-baseline §2.3: 23 dari 24 file test memakai keduanya). `testImplementation(libs.bundles.test)` ditambahkan ke `data/build.gradle.kts` (modul `data` hari ini 0 dependensi test) |
| Coroutine | `kotlinx-coroutines-test` 1.11.0 (`libs.kotlinx.coroutines.test`) | Standar repo (`runTest` di 5 file test) — dipakai bila test memanggil repository suspend |
| Driver SQLite JVM | `app.cash.sqldelight:sqlite-driver:2.4.1` (`JdbcSqliteDriver`) | **Belum ada di katalog** — ditambahkan sebagai `sqldelight-sqliteDriver` di `gradle/libs.versions.toml` + `testImplementation` di `data/build.gradle.kts`. Satu baris katalog + satu baris modul; butuh persetujuan koordinator (§10 D-08) karena menyentuh `gradle/` (AGENTS.md: jangan sentuh `gradle/` kecuali diminta — permintaan ini eksplisit di dokumen desain ini) |
| Cara menjalankan migrasi | `Database.Schema.migrate(driver, oldVersion, newVersion)` (API SQLDelight yang dihasilkan) + `Database.Schema.create(driver)` untuk skema segar | Pola standar SQLDelight 2.x: `migrate` menerapkan `.sqm` berurutan; `create` membangun dari `.sq` |
| Yang TIDAK dipakai | Robolectric (0 di repo; preseden `/tmp` penuh), `androidTest`/emulator (0 infra; CI tanpa emulator), MockK untuk DB (MockK hanya di boundary repository/service — untuk migrasi, DB-nya nyata/in-memory, bukan mock) | Alasan di ADR-05 |

### 8.3 Fixture — data lama yang harus selamat

Fixture dibangun dengan menjalankan `migrate(driver, 0, 20)` lalu
mengisi baris lewat query yang dihasilkan SQLDelight (agar adapter
kolom — `Instant`, `List<String>`, `JsonObject` — diterapkan seperti
produksi; JANGAN menulis SQL mentah yang melewati adapter, kecuali
untuk kasus yang memang butuh nilai mentah seperti `favorite_at = 0`).
Setiap fixture WAJIB memuat kasus tepi berikut (daftar minimum —
Stage 3 boleh menambah, tidak boleh mengurangi):

| # | Kasus tepi | Mengapa (preseden) |
|---|---|---|
| F-01 | Manga favorit dengan `user_favorite_at = 0` (`UNKNOWN_FAVORITE_AT`) | 19.sqm MENGECUALIKAN kolom ini dari aturan `0 → NULL` — regresi yang paling mungkin di v21 (bila ada yang "membersihkan" 0 secara membabi buta) |
| F-02 | Manga + chapter dengan tanggal `0` yang sudah menjadi NULL di v19 (mis. `state_chapter_last_update = NULL`) | Memastikan v21–v24 tidak mengembalikan `0`/1970 |
| F-03 | Manga dengan `remote_author`/`remote_artist`/`remote_description`/`remote_genre` NULL | NULL-ability kolom lama tidak boleh berubah oleh penambahan kolom baru |
| F-04 | Chapter dengan `remote_chapter_number = -1` (tidak dikenali) + `remote_date_upload = NULL` + `user_last_page_read > 0` tapi `user_read = 0` (sedang dibaca) | Semantik chapter yang paling mudah rusak oleh migrasi progres |
| F-05 | `history` dengan `read_at = NULL` (di-reset) + `read_duration > 0`, dan `history` normal dengan `read_at` + durasi | Aturan reset (`removeResettedHistory`) + akumulasi durasi harus selamat |
| F-06 | `manga_track` dengan `library_id = NULL`, `score = 0`, `private = 1`, dan tracker_id dari tiap layanan yang ada (minimal MAL 1, AniList 2, Kitsu 3) | NULL-ability + nilai default tracker |
| F-07 | Baris sistem `category id=0` + 2 kategori pengguna + `manga_category` yang menautkan keduanya | Trigger `system_category_delete_trigger` + `UNIQUE(order)` harus selamat |
| F-08 | `extension_store` dengan `icon_url = NULL` (pra-20.sqm) dan dengan `icon_url` terisi | Kolom termuda (20.sqm) sebagai regresi rantai |
| F-09 | Manga duplikat `(source_id, remote_url)`? — TIDAK (UNIQUE melarangnya di v20). Gantinya: dua manga dengan judul sama dari sumber berbeda (kasus F09 lintas sumber) | Memastikan migrasi tidak menggabungkan keduanya |
| F-10 | Manga non-pustaka (`user_favorite_at IS NULL`) dengan chapter terbaca + manga non-pustaka tanpa chapter | `deleteNonLibraryManga` / `getReadMangaNotInLibrary` bergantung pada NULL ini |
| F-11 | `source` dengan 2 baris + `excluded_scanlator` 1 baris | Tabel kecil yang sering terlupakan di perbandingan skema |
| F-12 | Volume: ≥50 manga, ≥500 chapter, ≥20 histori (skala kecil yang cukup untuk menangkap kesalahan massal tanpa memperlambat CI) | Skala minimum; uji performa besar terpisah (§8.7) |

Helper yang disarankan Stage 3 (bukan kontrak kaku): satu
`MigrationTestFixture` yang membangun DB v20 + data di atas dan
mengembalikan `(driver, idsYangDiharapkan)`; tiap test migrasi memakai
helper yang sama agar fixture tidak diduplikasi per file.

### 8.4 Cakupan test (per versi — WAJIB)

| File test (nama yang diusulkan Stage 3) | Cakupan |
|---|---|
| `MigrationChainTest.kt` | Rantai ujung-ke-ujung: `migrate(driver, 0, 20)` → isi fixture §8.3 → `migrate(driver, 20, 24)` → `user_version == 24`; semua 9 tabel lama + 3 view + semua tabel baru ada (`sqlite_master`); data fixture utuh field-per-field (lihat §8.8 kriteria) |
| `MigrationV20ToV21Test.kt` | v20→v21 SATU langkah: `user_version == 21`; tiap tabel lama: jumlah baris sama + semua kolom lama sama persis (bandingkan lewat query yang dihasilkan, bukan `SELECT *` mentah — kolom baru dikecualikan dari perbandingan); kolom baru: `row_version == 0`, `updated_at IS NULL`, `updated_by IS NULL` untuk semua baris lama; `sync_outbox`/`sync_applied_op`/`sync_state` kosong; ketiga view ada + mengembalikan baris yang sama dengan sebelum migrasi (bandingkan isi `libraryView`/`updatesView`/`historyView` sebelum vs sesudah) |
| `MigrationV21ToV22Test.kt` | v21→v22: tabel baru ada + kosong; `manga.normalized_title IS NULL` untuk semua baris; view sama; data v21 (termasuk kolom sync yang sudah diisi test — mis. satu manga dengan `row_version = 3`, `updated_at` terisi) SELAMAT — membuktikan kolom sync tidak di-reset migrasi berikutnya |
| `MigrationV22ToV23Test.kt` | v22→v23: 8 tabel anime/drama ada + kosong; indeks §5.3 ada (`sqlite_master` / `PRAGMA index_list`); data lama utuh; `UNIQUE(provider, remote_id)` ditegakkan (insert duplikat → gagal); FK CASCADE dicek (hapus `anime_series` → season/episode/track ikut terhapus — dengan `PRAGMA foreign_keys = ON`, karena FK off-by-default per skill `sqlite`) |
| `MigrationV23ToV24Test.kt` | v23→v24: 7 tabel baru ada + kosong; data anime/drama yang diisi test di v23 SELAMAT ke v24 (membuktikan rantai tidak merusak tabel baru yang sudah berisi data) |
| `MigrationCreateEqualsMigrateTest.kt` | **Kesetaraan create == migrate:** `Schema.create(driver)` di versi terbaru vs `migrate(driver, 0, <terbaru>)` — bandingkan `sqlite_master` (tabel, kolom via `PRAGMA table_info`, indeks, view, trigger) — HARUS identik. Ini penangkap otomatis bila view tidak di-recreate (§7.3) atau `.sq` dan `.sqm` berbeda |
| `MigrationFailureTest.kt` | Perilaku gagal (§8.6): migrasi yang gagal di tengah tidak menaikkan `user_version` dan percobaan berikutnya mengulang dari versi lama (bukan dari keadaan setengah jadi). Implementasi: uji dengan DB yang sengaja dibuat tidak konsisten? — lihat §8.6 untuk batas yang jujur tentang apa yang DAPAT diuji |
| `SyncVersioningTest.kt` | Kontrak §4.7 di level query: mutasi user-state menaikkan `row_version` +1 dan menulis `updated_at`/`updated_by` dalam pernyataan yang sama; refresh metadata TIDAK menaikkan `row_version`; `op_id` deterministik (§4.7.2) unik — insert `op_id` yang sama dua kali → gagal (UNIQUE) |
| `CompletionRuleTest.kt` | Aturan §4.5a di level repository/query: series dengan `remote_episode_count = NULL` TIDAK PERNAH completed (meski semua episode ditonton); specials tidak dihitung; koreksi total 12→24 mengembalikan COMPLETED → WATCHING. (Test ini memakai repository/domain — bila repository belum ada di Stage 3, test ditulis sebagai test query agregat atas tabel episode + aturan di helper test yang SAMA dengan yang akan dipakai repository — duplikasi sementara yang dicatat, bukan disembunyikan) |
| `BackupRoundTripTest.kt` | (§8.5 — tinggal di `app/src/test`, karena kode backup tinggal di `app`) |

### 8.5 Test backup (di `app/src/test`, bukan `data`)

- **Round-trip:** buat data (manga + chapter + histori + tracking +
  kategori + preferensi + SATU anime series + SATU drama show +
  koleksi dinamis + aktivitas) → ekspor `.tachibk` → hapus DB →
  impor → bandingkan isi (termasuk `favoriteAt` incl. `0`,
  `lastPageRead`, `read_duration`, status tonton anime/drama,
  relasi `same_work`). Menutup gap §4.4 dokumen Stage 0 (tidak ada
  test restore end-to-end — hanya `BackupStreamTest` 8 test level stream).
- **Restore backup Mihon lama:** file `.tachibk` dari Mihon harus
  tetap bisa diimpor (DECISIONS #7); field yang tidak dikenal
  diabaikan, field lama yang dikomentari tidak merusak restore.
- **Token tidak ikut backup (S5):** backup dengan
  `privateSettings=true` → buktikan tidak ada kunci `track_token_*` /
  `trackPassword` di file hasil (uji keamanan Stage 9, dirancang di sini
  agar tidak terlupakan).
- **Purge TMDB (§1.D):** bila lisensi TMDB berakhir — purge semua
  baris `provider='tmdb'` di enrichment + availability → buktikan
  tidak ada sisa (uji kepatuhan; pemicu manual di test, bukan simulasi
  pencabutan lisensi sungguhan).

### 8.6 Test perilaku migrasi gagal — batas yang jujur

Yang DAPAT diuji di JVM tanpa merusak `.sqm` yang terkirim:
(a) `migrate(driver, 20, 21)` pada DB fixture yang valid → sukses,
`user_version == 21`; (b) memanggil `migrate` dua kali (kedua kalinya
no-op karena versi sudah 21 — membuktikan idempotensi pemanggilan);
(c) membuka DB v21 dengan `Database.Schema` LAMA? — tidak dapat diuji
tanpa dua versi kode yang dihasilkan (di luar scope test unit).
Yang TIDAK dapat diuji tanpa `.sqm` yang sengaja dirusak (dan merusak
`.sqm` demi test adalah ide buruk): "migrasi gagal di tengah lalu
`user_version` tetap 20". Maka test kegagalan dirancang sebagai:
**test transaksi manual** — dalam satu transaksi, jalankan pernyataan
migrasi v21 yang valid lalu pernyataan yang gagal (mis. insert yang
melanggar UNIQUE) → `ROLLBACK` → buktikan `user_version` tetap 20 dan
data fixture utuh. Ini membuktikan SIFAT transaksional jalur yang
dipakai SQLDelight, bukan menguji file `.sqm` itu sendiri — batas ini
ditulis eksplisit agar tidak ada yang mengira test ini membuktikan
"21.sqm tidak bisa gagal di tengah".

### 8.7 Test performa migrasi (pengukuran dulu, ambang kemudian)

Fixture besar (1.000 manga + 10.000 chapter + 1.000 histori) →
`migrate(driver, 20, 24)` diukur waktunya di CI (dicatat sebagai
pengukuran, BUKAN gate yang menggagalkan — tidak ada ambang yang
diinventarisasi sebelum pengukuran pertama ada). Bila migrasi v21–v24
terbukti lambat di perangkat low-RAM (WAL 1 reader), Stage 3
menindaklanjuti dengan batching/pembatasan — bukan dengan melewati
test. Catatan: v21–v24 aditif (tidak ada copy-rebuild), jadi ekspektasi
yang wajar adalah cepat; bila pengukuran membuktikan sebaliknya, itu
temuan, bukan kegagalan test.

### 8.8 Kriteria lolos (gate — semuanya harus hijau)

1. `./gradlew :data:testDebugUnitTest` hijau di CI (semua test §8.4).
2. `./gradlew verifySqlDelightMigration` hijau (tidak pernah dilewati/
   di-disable).
3. **0 data hilang:** jumlah baris tiap tabel lama sebelum vs sesudah
   migrasi SAMA; perbandingan field-per-field fixture §8.3 SAMA
   (termasuk `favorite_at = 0` yang dipertahankan, `read_at = NULL`,
   `read_duration` yang dijumlahkan, `library_id = NULL`).
4. **Create == migrate** (§8.4) identik di `sqlite_master`.
5. **Setiap `.sqm` baru punya ≥1 file test khusus** (tabel §8.4) —
   tidak ada test, tidak ada merge.
6. **Tidak ada `.sqm` lama yang diubah** (ditangkap CI verify +
   `git diff --stat` pada review).
7. **Tidak ada klaim "test lolos" tanpa eksekusi CI** — angka yang
   dilaporkan ke koordinator adalah baris `PASSED`/`FAILED` dari log
   CI per modul (menutup D-01 untuk modul `:data:` — hitung terpisah
   dari `:app`).
8. **Lint + Spotless hijau** untuk file test baru (gate format repo
   adalah Spotless, bukan ktlint langsung — DECISIONS #10).

**Yang TIDAK menjadi kriteria lolos (dicatat agar tidak disalahartikan):**
test migrasi TIDAK membuktikan performa di perangkat nyata, TIDAK
membuktikan perilaku WAL multi-koneksi di perangkat, dan TIDAK
membuktikan restore di perangkat pengguna dengan DB yang rusak
(17.sqm lahir karena index rusak di DB nyata — fixture §8.3 tidak
mencakup index rusak; bila Stage 3 mau, tambahkan fixture "DB dengan
index rusak" sebagai test terpisah, bukan sebagai kriteria lolos v21).

---

## 9. Risiko data (diperbarui Stage 2 — dari §6 dokumen Stage 0)

### 9.1 Tiga risiko terbesar (tetap — dengan mitigasi yang kini konkret)

**R1 — Rebuild tabel gaya 17.sqm/19.sqm pada data pengguna yang sudah
besar.** Status Stage 2: **risiko ini TIDAK TERJADI di v21–v24**
(keempat migrasi aditif — §7.2 melarang rebuild). Risiko residual:
agen Stage 3 yang "memperbaiki" skema dengan rebuild karena tidak
membaca dokumen ini. Mitigasi: larangan tertulis §7.2 + test
`create == migrate` (§8.4) yang akan gagal bila ada yang menulis
`.sq` tanpa `.sqm` yang setara + review koordinator atas tiap `.sqm`.
Pola 19.sqm (`*_temp` + `PRAGMA legacy_alter_table = 1` + recreate
view) tetap didokumentasikan di §1.3 sebagai pola yang BOLEH dipakai
suatu hari — dengan syarat ADR baru + fixture + anjuran backup.

**R2 — Kehilangan data saat restore karena tabel baru tidak masuk
model backup.** Status Stage 2: **ditutup oleh desain** — §6.2
mengalokasikan nomor Proto untuk semua tabel berisi data pengguna,
§6.3 mendaftar eksplisit yang tidak ikut backup beserta alasannya,
§8.5 menguji round-trip. Risiko residual: nomor Proto 107–111 masih
PROPOSAL (§10 D-03) — bila owner mengubah alokasi, Stage 3 harus
mengikuti alokasi final, bukan proposal ini.

**R3 — Konflik sync F07 merusak progres baca.** Status Stage 2:
**ditutup oleh desain, belum oleh implementasi** — §4.7 memberi
(a) kolom `updated_at`/`row_version`/`updated_by`,
(b) upsert idempotent ber-`op_id` deterministik,
(c) aturan konflik per field (durasi = delta idempotent, posisi =
LWW, selesai = turunan), (d) status sync yang terlihat pengguna
(outbox `status` + `sync_state`). Yang belum ada: backend (§10 D-02)
dan implementasi resolvernya (Stage 3+). JANGAN mulai implementasi
sync sebelum keempatnya ada — dan keempatnya kini ada di §4.7.

### 9.2 Risiko lain (diperbarui)

- **R4 — Orphan & duplikat baru dari sumber bawaan.** Tetap berlaku.
  9 sumber bawaan menulis `manga`/`chapter` lewat
  `insertNetworkManga` (upsert per `(source_id, remote_url)`); sumber
  yang mengubah URL-nya menciptakan manga duplikat baru. F09 kini
  punya jawaban (mapping + kandidat judul §3.4) — sebagai proses,
  bukan sekali jalan.
- **R5 — `remote_memo` JsonObject sebagai tempat sampah.** Ditutup
  oleh ADR-06: memo hanya untuk data mentah yang belum dinormalisasi;
  field yang perlu di-query menjadi kolom/tabel nyata.
- **R6 — Genre terserialisasi.** Ditutup sebagian oleh `manga_genre`
  (v24) + job backfill. Sisa: `remote_studios`/`remote_genres` di
  tabel anime/drama masih terserialisasi (keputusan sadar §4.2.1 —
  filter studio/genre anime di SQL butuh tabel normalisasi di luar
  v21–v24; bila F08 membutuhkannya, itu versi berikutnya).
- **R7 — WAL + backup file mentah.** Tetap berlaku; jalur backup
  resmi (Protobuf, §6) tidak punya masalah ini — jangan tambah jalur
  copy-file tanpa `VACUUM INTO` / API backup SQLite.
- **R8 — View yang tertinggal saat migrasi.** Ditutup oleh aturan
  §7.3 + test `create == migrate` (§8.4) sebagai penangkap otomatis.
- **R9 — Tidak ada downgrade path.** Tetap berlaku (SQLDelight hanya
  maju). Satu-satunya "rollback" adalah restore `.tachibk` (§7.6) —
  dan §6.4 mencatat bahwa backup BARU yang di-restore ke aplikasi
  LAMA kehilangan data anime/drama diam-diam (protobuf mengabaikan
  field tak dikenal). Catatan rilis WAJIB menyebut ini.
- **R10 — BARU Stage 2: `op_id` bertabrakan bila `installationId`
  kosong.** Dua perangkat dengan id kosong akan menghasilkan `op_id`
  yang sama (`:manga:42:7`) — dedup akan membuang mutasi yang sah.
  Mitigasi: repository WAJIB menginisialisasi `installationId`
  sebelum menulis outbox (§4.7.2); test `SyncVersioningTest` (§8.4)
  mencakup kasus id kosong → tidak ada outbox yang ditulis.
- **R11 — BARU Stage 2: `number_sort` yang salah mengurutkan
  episode.** Provider yang memberi nomor "12A"/"12B"/"SP2" — parse
  ke REAL bisa menghasilkan urutan yang salah (mis. "12A" → 12.0
  bertabrakan dengan "12"). Mitigasi: `number_sort` HANYA kunci urut,
  bukan identitas (identitas = `(season_id, episode_kind,
  number_text)`); episode dengan `number_sort` yang sama diurutkan
  lanjut oleh `absolute_number`, lalu `id` (deterministik); aturan
  parse (apa yang terurai, apa yang NULL) didefinisikan di domain
  Stage 3 + diuji (kasus: "12.5", "0", "SP2", "12A").
- **R12 — BARU Stage 2: skor tracker `REAL NOT NULL` (0 = belum
  dinilai) di `anime_track`/`drama_track` mewarisi ambiguitas
  `manga_track`.** Diterima sadar demi konsistensi dengan tracker
  yang ada (adapter tracker sudah menangani 0 sebagai "belum
  dinilai"); kolom BARU `user_score` memakai NULL agar ambiguitas
  tidak meluas. Bila Stage 4 menemukan tracker yang memakai 0
  sebagai skor valid, kolom tracker diubah — bukan kolom pengguna.
- **R13 — TMDB: pelatihan ML/AI + cache >6 bulan + pencabutan
  lisensi (04 §14).** Ditutup oleh desain: `provider='tmdb'` pada
  tiap baris enrichment/availability (§4.6) agar purge/audit dapat
  dilakukan; `expires_at` wajib untuk baris TMDB; test purge §8.5.
  Penegakan batas "jangan latih ML dari konten TMDB" ada di lapisan
  rekomendasi (Agent 11, Stage 4) — skema hanya memberi jejak
  provenance-nya.
- **R14 — Kitsu Terms §1.3 melarang commercial use / derivative
  works tanpa izin tertulis (04 §4 Stage 1).** Bila BacaBareng
  dimonetisasi (00 §8 #4, keputusan owner terbuka), data Kitsu —
  termasuk yang sudah tersimpan di `anime_series`/`media_enrichment`
  — mungkin harus dihapus/diizinkan tertulis. Skema mencatat
  `provider` pada tiap baris agar penghapusan per provider dapat
  dilakukan (purge by provider, pola yang sama dengan TMDB §8.5).

---

## 10. Asumsi eksplisit + titik keputusan owner (FINAL — jangan diasumsikan diam-diam)

### 10.1 Asumsi yang dibuat dokumen ini (dicatat agar dapat dibantah)

| # | Asumsi | Bila salah, maka |
|---|---|---|
| A-01 | `Database.Schema.version = 20` (disimpulkan dari rantai 1–20.sqm + pemakaian `Database.Schema.version` di `DatabaseBindings.kt`; tidak ada file snapshot `.db` di repo untuk membacanya langsung) | Nomor versi berikutnya bukan 21 — Stage 3 memverifikasi dari kode yang dihasilkan sebelum menulis 21.sqm (D-05 di 00 §9) |
| A-02 | SQLDelight menjalankan tiap `.sqm` dalam satu transaksi sehingga `user_version` tidak naik bila migrasi gagal di tengah (perilaku driver; belum pernah diuji di repo ini — tidak ada test migrasi) | Test §8.6 harus ditulis sebagai test transaksi manual (§8.6) dan hasilnya dilaporkan — bila driver ternyata tidak transaksional untuk `.sqm`, strategi migrasi harus diubah SEBELUM v21 dikirim |
| A-03 | `installationId` (`BasePreferences`) dapat diinisialisasi andal sebelum outbox pertama ditulis, dan nilainya stabil per perangkat | Bila tidak stabil, `op_id` deterministik (§4.7.2) tidak dapat dijamin — butuh desain idempotency lain (UUID acak + tabel dedup yang lebih besar) |
| A-04 | Ke-12 tracker memakai `remote_id` numerik (disimpan sebagai Long di kode) — sehingga `anime_track.remote_id INTEGER` cukup | Bila satu tracker butuh id non-numerik (mis. UUID string Kitsu library entry), v24+ menambah `remote_id_text` — dicatat D-14 |
| A-05 | `SELECT M.*` di `libraryView` membeku saat view dibuat (alasan aturan recreate §7.3) | Bila ternyata SQLite me-resolve `*` tiap kali view dipakai, aturan §7.3 tetap tidak merugikan (recreate dengan definisi identik adalah no-op yang aman) — aturan dipertahankan karena mengikuti preseden 16–19.sqm |
| A-06 | Normalizer judul v1 (§3.3) cukup tanpa transliterasi CJK→Latin | Bila F09/F26 terbukti gagal untuk judul Jepang/Mandarin/Korea tanpa transliterasi, normalizer v2 (dengan transliterasi + `NORMALIZER_VERSION = 2` + backfill ulang) ditambahkan — skema tidak berubah (hanya nilai `normalized_title`) |
| A-07 | Satu `anime_series` per `(provider, remote_id)` cukup; provider yang sama tidak memberi dua "serial" berbeda dengan id yang sama | Bila provider mendaur ulang id (mis. id musiman), identitas harus menjadi `(provider, remote_id, season)` — perubahan skema; belum ada bukti provider melakukannya |
| A-08 | Jam perangkat cukup andal untuk LWW dengan tie-break `updated_by` (§4.7 butir 5) | Bila skew terbukti merusak (laporan pengguna), backend kelak memberi `server_at` — kolomnya belum ditambahkan (spekulasi yang dihindari ADR-03) |

### 10.2 Titik keputusan owner / koordinator (terbuka — butuh jawaban)

| # | Keputusan | Konteks | Dibutuhkan sebelum | Pemilik |
|---|---|---|---|---|
| **D-01** | **AniList:** minta izin tertulis ke `contact@anilist.co`, atau coret dari F11/F12? | 00 §8 #1; 04 §1.1 (ToS melarang layanan tracker pesaing — semua data); acceptance Stage 1 (DITAHAN) | Stage 4 (adapter AniList). **Skema TIDAK terblokir** — AniList hanyalah nilai `provider` (§3.2) | Owner (+ Agent 11) |
| **D-02** | **Backend sync F07:** proyek Firebase BARU untuk BacaBareng, atau F07 ditunda permanen? | 00 §8 #5; 05 Stage 0 §8 (konektor tidak terhubung; proyek Yumi `yumi-8cca2` bukan BacaBareng; DB Firestore default belum ada 6 Des ~01:51 WIB; SA tidak bisa membuat DB — 403) | Stage 4 (transport sync). **Migrasi lokal v21 TIDAK terblokir** — outbox backend-agnostik (§4.7) | Owner |
| **D-03** | **Nomor Proto baru 107–111 (top-level) + 114/115 (di `BackupManga`)** — setujui alokasi §6.2? | Nomor Proto bersifat permanen; salah alokasi = backup yang tidak dapat dibaca silang | Stage 3 (model backup) — sebelum `Backup.kt` diubah | Owner / koordinator |
| **D-04** | **Status monetisasi aplikasi** (menentukan batas lisensi provider) | 00 §8 #4; 00 §7 R8 (MangaBaka CC BY-NC-SA, TMDB non-komersial, MAL izin tertulis, AniList <$150/bln, Kitsu Terms §1.3) | Stage 1/4 (provider). Skema mencatat `provider` per baris agar purge per provider dapat dilakukan (R14) | Owner |
| **D-05** | **Akun + API key TMDB** disiapkan owner? | 00 §8 #3; 04 §7 (needs credentials; Bearer v4 direkomendasikan; cache ≤6 bulan; larangan ML/AI §1.C) | Stage 4/7 (drama). Skema drama TIDAK terblokir (TVmaze tanpa kunci sebagai katalog awal) | Owner |
| **D-06** | **Penautan Anoboy/Jucelebrity:** ditawarkan satu-per-satu (saat dibuka) atau sekali jalan (job + layar konfirmasi massal)? | §7.5 — yang dilarang hanya penautan otomatis tanpa konfirmasi | Stage 3 (pekerjaan aplikasi penautan) | Koordinator (+ Agent 10 untuk UI konfirmasi) |
| **D-07** | **Kategori manual lintas media:** dual-write (`manga_category` + tabel generik baru) atau migrasi satu kali ke tabel generik? | §4.8 — `category`/`manga_category` tetap manga-only di v21–v24; koleksi dinamis sudah generik via `collection_rule` | Stage 3 (bila F03 butuh kategori manual lintas media) atau Stage 8 | Koordinator |
| **D-08** | **Penambahan dependensi test ke modul `data`** (`testImplementation(libs.bundles.test)` + `sqldelight-sqliteDriver` di katalog) | §8.2 — satu-satunya perubahan `gradle/` yang diminta dokumen ini; AGENTS.md melarang sentuh `gradle/` kecuali diminta | Stage 3 (sebelum test migrasi pertama ditulis) | Koordinator |
| **D-09** | **SEC-01 — SUDAH DIPUTUSKAN (deferred):** "biarin saja hardcode itu" (owner 2026-12-06 21:26 WIB) | security-privacy-review §7.1 — 4 `CLIENT_SECRET` warisan (Bangumi, Hikka, Kitsu, Shikimori) dibiarkan; aturan S1–S10 mengikat yang BARU. Pemicu review ulang: §7.1.3 (revoke massal, sebelum Stage 4 menyentuh tracker OAuth, sebelum klaim kepatuhan DECISIONS #11) | — (dicatat sebagai keputusan yang sudah ada, bukan pertanyaan terbuka) | Owner (sudah diputuskan) |
| **D-10** | **F16 Airing Notifications — DITAHAN Stage 1** (butuh jadwal andal + job berkala + izin notifikasi) | acceptance Stage 1 §0.1 — kolom `user_notify_airing` disiapkan v23 (default 0) agar aktivasi F16 kelak tidak butuh migrasi; fitur tetap non-aktif | Stage 6 (aktivasi F16) | Koordinator |
| **D-11** | **Tabel antrean unduhan (F04):** pindah ke DB atau tetap file + `dl_index_cache_v3`? | §5.5 — F04 adalah Wave F; diputuskan di slice F04, bukan di desain skema ini | Slice F04 (Wave F) | Koordinator (+ Agent 02) |
| **D-12** | **Agregat statistik (F02):** query agregat atas `history` + `user_watched_at` cukup, atau butuh tabel agregat? | §5.5 — diputuskan bila Agent 13 membuktikan query agregat lambat di pustaka besar | Stage 5 (F02) / Stage 9 (performa) | Koordinator (+ Agent 13) |
| **D-13** | **Aplikasi OAuth BacaBareng sendiri** untuk 6 tracker (ganti Client ID Mihon)? | 00 §8 #2; 04 §13; security §7.3 S9 — gate Stage 4 sebelum tracker diperluas | Stage 4 (tracker OAuth) | Owner |
| **D-14** | **Risiko `remote_id` non-numerik** (A-04): verifikasi format id tiap tracker Stage 4, khususnya Kitsu library entry | §4.2.4 — bila ada id string, v24+ menambah `remote_id_text` | Stage 4 (adapter tracker anime) | Agent 04 (+ Agent 08) |
| **D-15** | **Cursor MangaBaka kedaluwarsa 2026-12-26 00:00 UTC** (04 R7 — cursor library terbitan sebelum akhir Nov 2026 berhenti berfungsi) | Bukan keputusan skema — tenggat operasional adapter sync MangaBaka; dicatat di sini karena sync F07/F12 bergantung padanya | Sebelum 2026-12-26 (poll/bootstrap ulang) | Owner / Agent 04 |
| **D-16** | **Keystore release stabil** (DECISIONS B.4, masih terbuka) + distribusi rilis (B.3) | APK debug cert (kunci baru tiap runner CI) berisiko gagal verifikasi tanda tangan saat update — tidak terkait skema, dicatat karena rilis yang membawa migrasi v21–v24 harus dapat di-update pengguna tanpa kehilangan DB | Sebelum rilis yang membawa v21 | Owner |

---

## 11. Checklist Stage 3 (untuk Agent 08 — dari desain ini)

1. Verifikasi `Database.Schema.version` dari kode yang dihasilkan
   (A-01) — bila bukan 20, sesuaikan penomoran §5 sebelum menulis
   apa pun.
2. Minta persetujuan koordinator untuk D-08 (dependensi test) +
   D-03 (nomor Proto) — keduanya memblokir pekerjaan.
3. Buat `data/src/test/` + `MigrationTestFixture` (§8.3) + test
   rantai v20→v21 — HIJAU di CI — **sebelum** menulis `21.sqm`.
4. Tulis `21.sqm` → `22.sqm` → `23.sqm` → `24.sqm` berurutan, satu
   per satu, masing-masing dengan file testnya (§8.4) + jalankan
   `./gradlew verifySqlDelightMigration` + `:data:testDebugUnitTest`
   di CI tiap langkah (Gradle lokal diblokir — CI adalah mesin
   verifikasi; laporkan batasan dengan jujur).
5. Tulis `.sq` baru (`anime_series`, `anime_season`, `anime_episode`,
   `anime_track`, `drama_*`, + 7 tabel v24 + 3 tabel v22) + adapter
   di `DatabaseBindings.kt` (adapter `Instant`/`List<String>`/
   `JsonObject` yang sudah ada dipakai ulang — jangan buat adapter
   baru tanpa alasan) + model domain + repository.
6. Job backfill aplikasi: `normalized_title` (v22) + `manga_genre`
   (v24) — idempotent, latar belakang, tidak memblokir buka aplikasi.
7. Penautan Anoboy/Jucelebrity (§7.5) — aplikasi, dengan konfirmasi
   pengguna (D-06).
8. Model backup §6.2 + creator/restorer + `BackupSchemaScreen` +
   test round-trip §8.5.
9. Sebelum push apa pun: sweep `android_phase_ci_verification`
   (rantai migrasi di kode produksi DAN di test; hitung ulang test
   dari disk; SHA penuh 40 karakter; kutip TOTAL/FAILURES dari log
   CI per modul — menutup D-01 untuk `:data:`).
10. Jangan commit/push tanpa persetujuan owner (kartu persetujuan;
    ketuk cepat — timeout ~30 menit). Jangan force-push/rebase.
    Jangan ubah `.sqm` yang sudah terkirim. Jangan sentuh file agen
    lain. Jangan tulis secret apa pun (S1–S10; SEC-01 deferred —
    jangan sentuh 4 file warisan).

---

## Lampiran A — Indeks file yang dirujuk (diperbarui Stage 2)

| Path | Yang dibuktikan / diputuskan |
|---|---|
| `data/build.gradle.kts` | plugin SQLDelight 2.4.1, dialek sqlite-3-38, `generateAsync`, driver `androidx.sqlite.bundled`, `schemaOutputDirectory`; 0 dependensi test di modul `data` |
| `gradle/libs.versions.toml:47-48,60,70-71,147-149,172,188-192,220,232-233` | JUnit 6.1.3, Kotest 6.2.7, MockK 1.14.13, SQLDelight 2.4.1, bundle `test` + `sqldelight`; tidak ada Room; tidak ada `sqlite-driver` JVM |
| `data/src/main/java/bacabareng/data/DatabaseBindings.kt` | file `bacabareng.db`, WAL, FK on, `busy_timeout=3000`, deteksi migrasi, column adapter |
| `data/src/main/java/bacabareng/data/database/DatabaseRepositoryImpl.kt` | flag `isMigrating`, `awaitOpen()` |
| `data/src/main/sqldelight/bacabareng/data/*.sq` (9 file) | definisi tabel + query (dihitung ulang §1.2) |
| `data/src/main/sqldelight/bacabareng/view/*.sq` (3 file) | `libraryView`, `updatesView`, `historyView` |
| `data/src/main/sqldelight/bacabareng/migrations/1.sqm`–`20.sqm` (1.274 baris) | rantai migrasi (§1.3) |
| `.github/workflows/build.yml:63,67,81,88` | `spotlessCheck`, `testDebugUnitTest`, `verifySqlDelightMigration`, upload test report (hanya bila gagal) |
| `domain/src/main/java/bacabareng/domain/manga/model/Manga.kt` | model `Manga` + bitmask flag + `UNKNOWN_FAVORITE_AT` |
| `domain/src/main/java/bacabareng/domain/chapter/model/Chapter.kt` | model `Chapter` (tidak ada `Page` di DB) |
| `domain/src/main/java/bacabareng/domain/track/model/Track.kt` | model `Track` (`lastChapterRead: Double`) |
| `app/src/main/java/com/bacabareng/app/data/track/TrackerManager.kt` + `BaseTracker(<id>L, ...)` | 12 tracker + id integer 1–12 (§1.5) |
| `app/src/main/java/com/bacabareng/app/source/bundled/AnoboySource.kt` (parseEpisodes, `getPageList() = emptyList()`) + `JucelebritySource.kt` (nama chapter "Season S Episode E") | pola serial→SManga / episode→SChapter yang dihentikan (ADR-01) |
| `app/src/main/java/com/bacabareng/app/data/backup/models/Backup.kt`, `BackupManga.kt`, `BackupChapter.kt`, `BackupTracking.kt`, `BackupHistory.kt`, `BackupCategory.kt`, `BackupSource.kt`, `BackupExtensionStore.kt`, `BackupPreference.kt` | nomor Proto yang ada + yang pensiun (§1.4) |
| `app/src/main/java/com/bacabareng/app/data/backup/BackupStream.kt`, `BackupDecoder.kt`, `create/BackupCreator.kt` | streaming gzip+protobuf, magic JSON lama, nama file |
| `app/src/main/java/com/bacabareng/app/data/download/DownloadProvider.kt`, `DownloadCache.kt:99` | unduhan = file + indeks `dl_index_cache_v3`, bukan tabel DB |
| `core/common/src/main/kotlin/bacabareng/core/common/preference/AndroidPreferenceStore.kt` | preferensi = SharedPreferences, bukan DataStore |
| `app/src/main/java/com/bacabareng/domain/base/BasePreferences.kt` | `installationId` (kandidat `device_id` sync) |
| `app/src/main/java/com/bacabareng/presentation/more/settings/screen/advanced/ClearDatabaseScreen.kt` | hapus DB eksplisit pengguna (non-pustaka saja) |
| `app/src/test/java/bacabareng/core/migration/MigratorTest.kt` | test migrator versi aplikasi (6 test MockK) — BUKAN test skema DB |
| `app/src/test/java/com/bacabareng/app/data/backup/BackupStreamTest.kt` | 8 test level stream — BUKAN restore end-to-end |
| `docs/DECISIONS.md` #7, #11, #12, #19, #20, B.4 | backup `.tachibk`; secret; telemetri; sumber bawaan; Gradle lokal diblokir; keystore |
| `docs/feature-expansion/00-executive-plan.md` §3.1, §3.7, §7 R3/R10, §8, §9 D-05 | gate Stage 3, risiko backup/sync, keputusan owner terbuka |
| `docs/feature-expansion/00-baseline.md` §2 | hitungan test 196/210, framework, 0 androidTest/Robolectric |
| `docs/feature-expansion/02-feature-gap-analysis.md` | klasifikasi F01–F30 (F09 implemented, F07 partial XL Wave D, F10 partial M Wave D) |
| `docs/feature-expansion/04-provider-research.md` §0.2, §1.1, §4, §7, §14 R13/R14 | klasifikasi provider, larangan AniList, Kitsu Terms §1.3, TMDB Terms §1.C/§1.D (larangan ML/AI, cache ≤6 bulan) |
| `docs/feature-expansion/feature-acceptance-stage1.md` §0–§1 | F16 DITAHAN, AniList DITAHAN, mal-lookup REJECTED, tanpa pemutar video, invariansi domain universal |
| `docs/feature-expansion/security-privacy-review.md` §7 (§7.1 SEC-01 DEFERRED, §7.3 S1–S10, §7.4) | aturan secret untuk yang baru; token tidak ikut backup (S5); TMDB Bearer (S6) |
| `~/workspace/custom-connectors/custom.firebase/CONNECTOR.md`, `~/workspace/custom-skills/firebase-mcp/SKILL.md` | status konektor Firebase (tidak terhubung; multi-secret ditolak; proyek Yumi `yumi-8cca2`) |
| `~/MEMORY.md` (Yumi Firebase 6 Des ~01:51, ~02:13 WIB), `~/memory/2026-12-06.md:134-142` | Firestore API aktif, database (default) belum ada, Auth/Storage belum terverifikasi |

## Lampiran B — Yang TIDAK diverifikasi / tidak diklaim dalam Stage 2 ini

- Tidak ada `./gradlew` yang dijalankan (DECISIONS #20): tidak ada
  test yang dieksekusi, tidak ada klaim "test lolos". Total test
  194 `@Test` + 2 `@ParameterizedTest` = 196 metode / 210 invokasi
  adalah hitungan statis dari disk (§1.5), bukan hasil eksekusi.
- `Database.Schema.version = 20` adalah kesimpulan dari rantai
  1–20.sqm + pemakaian `Database.Schema.version` (A-01); Stage 3
  memverifikasi dari kode yang dihasilkan.
- Isi database pengguna nyata tidak pernah dibaca (tidak ada
  perangkat/DB pengguna dalam Stage 2 ini); semua asersi migrasi
  berasal dari file `.sqm`.
- Status Firebase adalah status terakhir tercatat 6 Des ~01:51 WIB;
  perlu pengecekan ulang `firestore_list_collections` sebelum
  keputusan F07 (D-02).
- Status tiap layanan tracker (login/OAuth aktif atau tidak) tidak
  diaudit di sini — ranah Agent 04/09.
- Angka TTL per provider di acceptance Stage 1 §4 yang berlabel
  "usulan" tetap usulan — dokumen ini tidak mengubahnya menjadi angka
  resmi.
- Perilaku transaksional `.sqm` di driver SQLDelight (A-02) belum
  diuji — test §8.6 dirancang untuk mengujinya di Stage 3.
- Desain ini TIDAK memutuskan: backend sync (D-02), nomor Proto
  final (D-03, proposal), monetisasi (D-04), kunci TMDB (D-05),
  penautan Anoboy/Jucelebrity (D-06), kategori lintas media (D-07),
  dependensi test (D-08), F16 (D-10), antrean unduhan (D-11), agregat
  statistik (D-12), OAuth BacaBareng sendiri (D-13), `remote_id`
  non-numerik (D-14), cursor MangaBaka (D-15), keystore (D-16).
