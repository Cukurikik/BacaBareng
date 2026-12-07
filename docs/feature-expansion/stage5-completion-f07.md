# Stage 5 completion — F07 Sync Local-First Contract (Agent 08)

Tanggal: 7 Des 2026. Status: kontrak lokal selesai; sinkronisasi antar-perangkat
tetap menunggu keputusan backend owner (lihat §5).

## 1. Ringkasan

M2 tertutup: `installationId` kini terikat ke data module, `updated_by` terisi
identitas perangkat, dan setiap perubahan user-state menulis baris outbox
(`sync_outbox`) dengan `op_id` deterministik via `SyncOpId.build` (R10).
Debt m5 dan m2 diputuskan dengan alasan tertulis (§3). Tidak ada backend yang
dibangun, tidak ada transport sync, tidak ada layar status sync, tidak ada
tombol sync manual.

## 2. Keputusan desain + alasan

### 2.1 Device-id binding

- `SyncDeviceIdProvider` (fun interface, `bacabareng.data.sync`,
  `fun deviceId(): String?`) disediakan app module dari
  `BasePreferences.installationId`, dibaca lazy per panggilan; null/blank =
  writer tidak dikenal. Provider tinggal di file baru
  `app/.../di/SyncBindings.kt` (`@ContributesTo(AppScope::class)`
  `@BindingContainer`) — bukan `AppBindings.kt`, karena file itu sedang
  dikerjakan Batch 3 saat pekerjaan ini dimulai.
- `installationId` adalah identitas perangkat lokal, BUKAN kredensial
  provider, jadi binding ini sah di bawah prinsip owner (§2.5).

### 2.2 Outbox writer

- `SyncOutboxWriter(database, deviceIdProvider)` — `record(...)` membangun
  `op_id` via `SyncOpId.build` (`<device>:<kind>:<id>:<newVersion>`), insert
  via `sync_outboxQueries.insertOp` dengan `baseRowVersion = newRowVersion - 1`,
  `createdAt` epoch-ms. Device id blank → baris outbox dilewati sepenuhnya
  (R10 melarang id kosong; jangan pernah mengarang id); update baris tetap
  jalan dengan `updated_by` NULL.
- `pendingCount()` via query baru `countPending` di `sync_outbox.sq`,
  dipaparkan lewat interface domain baru
  `bacabareng.domain.sync.repository.SyncOutboxRepository`
  (`suspend fun pendingCount(): Long`) + `SyncOutboxRepositoryImpl`.
  Sengaja TIDAK ada operasi sync-now: tanpa backend itu tombol palsu.
- Setiap pasangan (update baris + outbox) ditulis dalam satu transaksi yang
  sama (§4.7.1 butir 6): update tanpa outbox, atau outbox tanpa update,
  tidak pernah terjadi.

### 2.3 Payload (`SyncOutboxPayload`, Kotlin murni, `kotlinx.serialization.json`)

- Hanya field yang berubah (changed-fields-only JSON); Instant sebagai
  epoch-ms; null yang disengaja sebagai JSON null; field tak berubah
  dihilangkan. Alasan: payload full-state membiarkan nilai basi menang
  dalam balapan LWW per-field.
- Pengecualian: upsert track/rule/profile menimpa seluruh user-state, jadi
  payload-nya membawa full post-state, key alami dulu. Payload history
  membawa DELTA durasi sesi, bukan total lokal (§4.7.3).
- `entity_id` history = `chapter_id` (natural key UNIQUE). `entity_id` track
  = surrogate row id (op_id hanya perlu unik per perangkat penulis);
  payload membawa natural key (`manga_id`/`tracker_id` atau
  `series_id`/`tracker_id`) dulu agar penerima kelak bisa me-resolve baris.
- Kind: `manga`, `chapter`, `history`, `manga_track`, `anime_series`,
  `anime_episode`, `anime_track`, `drama_show`, `drama_episode`,
  `drama_track`, `collection_rule`, `reading_profile`; `op_type` selalu
  `upsert`.

### 2.4 Status M2 per repository

| Repository | Selesai |
|---|---|
| `MangaRepositoryImpl` — `partialUpdate` (no-op skip + outbox), `resetViewerFlags` (satu outbox per baris yang di-reset) | Ya |
| `ChapterRepositoryImpl` — `partialUpdate` | Ya |
| `HistoryRepositoryImpl` — upsert (delta), reset per id / per manga | Ya |
| `TrackRepositoryImpl` — upsert manga_track | Ya |
| `AnimeRepositoryImpl` — watched/rewatch, `setUserStatus`, `setFavorite`, `upsertTrack`, promosi status via `reevaluateStatus` | Ya |
| `DramaRepositoryImpl` — sama dengan anime kecuali rewatch (tidak ada metodenya) | Ya |
| `CollectionRuleRepositoryImpl` / `ReadingProfileRepositoryImpl` — update (no-op skip + outbox) | Ya |

Insert anime/drama/rule/profile kini mengisi `updatedBy` dengan device id
(row baru mulai `row_version = 1`). Insert manga/chapter TIDAK menyentuh
`row_version`/`updated_by` (butuh ~55 call site fixture); baris baru mulai
versi 0 seperti baris backfill; mutasi user-state pertama menaikkan ke 1.
Itu deviasi yang didokumentasikan, bukan perbaikan diam-diam.

### 2.5 Prinsip kredensial owner (keputusan 21:14 WIB, 7 Des 2026)

"SELURUH yang berhubungan dengan kredensial di Stage 5 HARUS dari pengguna
aplikasi." Diterapkan untuk F07:

- TIDAK ADA kredensial owner/developer yang dibake ke aplikasi — bukan di
  `*.kt`, strings, fixture, BuildConfig, maupun CI secret. Desain F07 tidak
  mengandung kredensial/endpoint apa pun (grep pada diff: 0 hit
  http/key/secret/token/password/bearer/endpoint).
- Alasan: kunci developer yang dibake ke APK bisa diekstrak siapa saja dan
  melanggar ketentuan provider (mis. MAL §2(a) soal Client ID, TMDB
  non-commercial).
- Bila sync kelak mendapat transport, kredensial/backend HARUS berasal dari
  pengguna/keputusan pengguna (akun pengguna sendiri, backend yang pengguna
  pilih/setujui). State belum-terkonfigurasi harus jujur (sync nonaktif
  dengan penjelasan sampai pengguna mengatur), bukan gagal diam-diam.

## 3. Debt yang diputuskan

- **m5 — DIPUTUSKAN, memblokir kebenaran kontrak:** tulis no-op TIDAK
  menaikkan `row_version` dan TIDAK menulis baris outbox. §4.7.1 menyebut
  versi naik pada *mutasi*; tulis yang tidak mengubah apa pun bukan mutasi,
  dan menaikkannya akan mencetak `op_id` deterministik baru untuk
  non-perubahan — mengalahkan idempotensi. Diimplementasikan di level
  repository (baca state saat ini dulu, hanya field yang benar-benar berubah
  yang diteruskan ke query); semantik SQL query tidak berubah, jadi
  query-level test di `SyncVersioningTest` tetap lolos. Pengecualian teknis:
  `resetHistoryByMangaId` kini memakai guard `AND read_at IS NOT NULL`
  agar bulk reset hanya menaikkan baris yang benar-benar di-reset.
- **m2 — DIPUTUSKAN, tidak memblokir:** semantik equality `CompletionRule`
  dipertahankan `==` (contract-literal, sudah ditest/dipakai). `>=` akan
  mengklaim selesai saat jumlah tontonan lokal dan remote tidak sama
  besarnya — ketidakcocokan yang menandakan data basi, bukan selesai;
  `==` yang konservatif menolak selesai pada jumlah yang tidak cocok dan
  membiarkan refresh merekonsiliasi.

## 4. Yang sengaja TIDAK dibangun (gap terdokumentasi)

- Baris outbox delete/tombstone (`deleteSeries`/`deleteShow`, hapus track,
  `deleteNonLibraryManga`, `deleteAllHistory`, `removeResettedHistory`) —
  retensi tombstone adalah keputusan sync-adapter (§4.7.3).
- Assign/unassign `media_profile` tidak punya kolom sync (keputusan skema
  ditunda).
- Jalur restore (`RestoreRepositoryImpl`) tidak disentuh — restore me-replay
  dengan `updated_by` NULL tanpa outbox (bootstrap, bukan mutasi pengguna).
- `insertNetworkManga` / `insertMangaGenres` / keanggotaan kategori bukan
  user-state §4.7.1.
- `insertStatusChangeEvent` (anime/drama): `deviceId` kini device id
  (provenance); `syncOpId` tetap null (keputusan dedup konten M-N2 tetap —
  mencetak syncOpId deterministik untuk activity event di luar slice ini).
- Refresh metadata anime/drama (`updateMetadata` di `.sq`) belum punya
  pemanggil repository — tidak ada yang perlu diuji di level repository
  sampai jalur refresh itu dikabelkan (saat dikabelkan, ia tidak boleh
  menulis outbox maupun menaikkan versi: itu refresh, bukan mutasi).

## 5. Yang selesai vs yang menunggu keputusan backend owner

Selesai (kontrak lokal): M2 per §2.4; `op_id` deterministik + duplikat
ditolak; no-op tidak menaikkan versi/tidak menulis outbox; metadata
refresh tidak menulis outbox/tidak menaikkan versi (diuji di manga +
chapter; anime/drama menunggu pemanggil `updateMetadata`); `updated_by`
terisi installationId; pending-count outbox terpapar lewat repository.

TIDAK terpenuhi tanpa backend — kriteria penerimaan gap-doc F07:

1. Baca di perangkat A → perangkat B menampilkan posisi sama setelah sync.
   TIDAK: tidak ada transport, tidak ada penerima op.
2. Konflik menampilkan pilihan, tidak menimpa diam-diam. TIDAK: tidak ada
   konflik yang bisa terjadi tanpa perangkat kedua; resolusi konflik (§4.7.3)
   belum diimplementasikan di mana pun.
3. Offline penuh tetap bisa baca + antrean terlihat. SEBAGIAN: offline
   tetap bisa baca (kebenaran lokal tidak berubah) dan antrean TERTULIS
   (outbox + pending-count terpapar), tapi antrean tidak terlihat oleh
   pengguna — tidak ada layar status sync (sengaja: tanpa backend itu layar
   palsu).
4. Tanpa backend yang disetujui owner, fitur tetap "missing" — jangan bangun
   backend diam-diam. DIPATUHI: tidak ada backend yang dibangun.

Yang tetap menunggu keputusan owner: backend apa (Firebase Firestore?
server sendiri?), kebijakan konflik, dan dari mana kredensial sync berasal
(prinsip §2.5: dari pengguna). Sampai keputusan itu ada, F07 berhenti di
kontrak lokal ini.

## 6. Test + bukti

- `SyncOutboxPayloadTest`: 17 `@Test` (baru) — payload per kind, delta
  history, null yang disengaja, field tak berubah dihilangkan.
- `SyncOutboxTest`: 10 → 22 `@Test` — chapter 4, history 4, track 2,
  anime 4 (watched + promosi series, no-op status/favorit, track,
  M1 konkuren status), drama 3 (watched + promosi show, track,
  M1 konkuren favorit), manga 3 (notes, favorit,
  flags set/reset), profile 2 (rule, reading profile), plus duplikat
  op_id + pending-count.
- Bukti lokal: harness `~/workspace/f07-harness/build.sh` (kotlinc 2.5.0 +
  JUnit5, hanya mengompilasi `SyncOutboxPayload` murni + test-nya; test
  data butuh generated source SQLDelight sehingga CI adalah kompilernya)
  — **17/17 lolos**. Seluruh test repository `SyncOutboxTest` (22),
  wiring Metro, dan codegen SQLDelight HANYA bisa dibuktikan CI.
- ktlint 1.8.0: 0 temuan pada semua file yang diubah (file `.sq` tidak
  bisa di-lint ktlint — bukan Kotlin; verifikasi SQLDelight lewat CI).
  Secret-grep pada diff: 0. Tidak ada test yang dilemahkan/dihapus/
  di-`@Ignore`.
- Fix round review Agent 12, temuan M1 (7 Des 2026): `setUserStatus` /
  `setFavorite` anime + drama membaca snapshot seri SEBELUM transaksi,
  jadi dua penulis bersamaan mencetak `op_id` yang sama dari
  `rowVersion + 1` dan `insertOp` kedua gagal UNIQUE. Perbaikan: snapshot
  dibaca DI DALAM transaksi (`transactionWithResult` untuk
  `setUserStatus`, `transaction` untuk `setFavorite`) — pola yang sama
  dengan `partialUpdate` manga — sehingga penulis kedua melihat versi
  yang sudah naik; `updateSeriesStatus` / `updateShowStatus` kini
  mendokumentasikan invarian itu di KDoc. Try/catch duplikat TIDAK
  dipakai: menelan op berarti op sync hilang, dan retry tidak punya
  versi baru yang benar tanpa baca ulang. Reproduksi lokal via sqlite3
  (`/tmp/m1-repro/`): logika lama → `UNIQUE constraint failed:
  sync_outbox.op_id` (exit 1); logika baru → op_id `:2` dan `:3`,
  versi akhir 3 (exit 0). Dua `@Test` baru membuktikan konkuren
  (`SyncOutboxTest`, CI-only): status anime konkuren + favorit drama
  konkuren masing-masing menghasilkan op_id `:2` + `:3` dan versi 3.

## 7. Commit

Semua di `main`, author `CUKURIKIK <266119688+Cukurikik@users.noreply.github.com>`,
tanpa push:

- `c76ac9776d` "Add local-first sync outbox writer and device id binding"
  — plumbing: `SyncDeviceIdProvider`, `SyncOutboxWriter`,
  `SyncOutboxPayload`, `SyncOutboxRepositoryImpl`, domain
  `SyncOutboxRepository`, `SyncBindings.kt`, `SyncOutboxPayloadTest`.
- `7c0f03648c` "Wire sync outbox into chapter user-state writes".
- `9fbc143e58` "Wire sync outbox into history and tracker writes".
- `53f582546e` "Wire sync outbox into anime and drama user-state writes"
  — anime + drama + 5 test anime/drama, perbaikan konstruksi repo di
  5 file test anime yang ada.
- `53553db4c5` "Wire sync outbox into manga user-state writes + F10 L1 SQL
  guards" — manga F07 + hunk F10 L1 (lihat §8; keduanya tidak bisa dipisah
  per file).
- `ea58cb5a16` "Wire sync outbox into profile rule and reading profile
  writes" — rule + reading profile + 2 test.
- `c0edd97bec` "Read anime and drama user-state snapshots inside the
  transaction" — fix round review Agent 12, temuan M1: snapshot
  `setUserStatus` / `setFavorite` anime + drama pindah ke dalam
  transaksi + 2 test konkuren, catatan §6.
- Commit dokumen ini: `stage5-completion-f07.md` + status M2/m2/m5 di
  `data-migrations-sync.md`.

(`37957d3988` "Add pending-count query for sync outbox" adalah ancestor
dari commit-commit di atas.)

## 8. Catatan kerja paralel (collision log)

- Stage 6 Batch 3 berjalan di cabang lokal yang sama; HEAD bergerak selama
  slice ini. Sebelum setiap commit: `git log --oneline -3` +
  `git status --short`; commit hanya file sendiri dengan pathspec eksplisit,
  stage + commit atomik dalam satu exec (jangan pernah meninggalkan file
  staged — agen lain pernah menyapu file staged ke commit `816e96d4a9`).
- LARANGAN `reset --hard` / `git clean` tetap berlaku (commit Batch 3
  `36de81b340` pernah terhapus oleh `reset --hard HEAD~1` agen lain).
- Manga: file `MangaRepositoryImpl.kt` + `manga.sq` memuat hunk F07 dan
  hunk F10 L1 yang saling menempel (guard `remote_status = coalesce(
  nullif(:remoteStatus, 0), remote_status)` + gate memo `CASE WHEN
  :updateMemo` + penerusan `updateMemo`; commit F10 `5f7ee8898f` tidak bisa
  memuatnya karena file milik F07). Per instruksi koordinator, keduanya
  di-commit BERSAMA dalam `53553db4c5` dan disebutkan di pesan commit —
  bukan di-checkout/di-revert. Tidak ada konflik baris yang sama.
- `AppBindings.kt` sempat disentuh lalu di-revert secara bedah agar hanya
  diff Batch 3 yang tersisa di sana; binding F07 tinggal di file baru
  `SyncBindings.kt`.
- File agen lain di tree (`docs/feature-expansion/stage5-completion.md`,
  dsb.) tidak disentuh/dikomit.
- Jangan mulai slice yang menyentuh `AppNavGraph.kt`, `AppRoutes.kt`, atau
  `strings.xml` sampai Fase B selesai (instruksi koordinator 21:16 WIB).

## 9. Teks CHANGELOG (teks saja — JANGAN edit `CHANGELOG.md` langsung)

> Perubahan yang Anda buat di pustaka, progres baca/tonton, dan pengaturan
> kini dicatat dengan identitas perangkat Anda, sehingga siap disinkronkan
> antar-perangkat begitu sinkronisasi diaktifkan. Sinkronisasi
> antar-perangkat sendiri belum tersedia — masih menunggu keputusan backend.
