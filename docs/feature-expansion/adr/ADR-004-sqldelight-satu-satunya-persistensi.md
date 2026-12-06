# ADR-004: SQLDelight .sqm sebagai Satu-Satunya Persistensi (Bukan Room)

## Status
Accepted (Stage 3 — disahkan koordinator Agent 00, 2026-12-06 ~21:54 WIB, perintah GAS owner 21:53 WIB)
## Context
TASK_1 Stage 5 dan TASK_2 §5 Agent 08 berulang kali menyebut "Room migrations"
dan "`addMigrations`". Kenyataan di repo berbeda — terverifikasi dari kode
(Stage 0, Agent 08; dikonfirmasi ulang Stage 2):

- `data/build.gradle.kts:6` memakai plugin `libs.plugins.sqldelight`
  (SQLDelight **2.4.1**, dialek sqlite-3-38); `Database` dibuat lewat
  `bacabareng.data.Database` (generated) di
  `data/src/main/java/bacabareng/data/DatabaseBindings.kt`.
- Pencarian `androidx.room`, `@Entity`, `@Database(` di seluruh `app/src`,
  `data/src`, `domain/src`, `core/` menghasilkan **0 hit**; tidak ada dependensi
  Room di `gradle/libs.versions.toml`.
- Skema saat ini: 9 file `.sq` + 3 view + 20 migrasi `1.sqm`–`20.sqm`
  (skema v20, 1.274 baris); `DatabaseBindings.kt` membandingkan `user_version`
  PRAGMA dengan `Database.Schema.version`; CI menjalankan
  `./gradlew verifySqlDelightMigration` (`.github/workflows/build.yml:81`).
- Driver: `BundledSQLiteDriver` + `MultipleReadersSingleWriter` (WAL) +
  `PRAGMA busy_timeout = 3000` + FK aktif.
- **Tidak ada test migrasi skema** di repo (hanya `MigratorTest`, 6 test MockK
  tentang pemilihan strategi migrator aplikasi — bukan skema DB). Ini gap
  terbesar sebelum tabel baru dibuat.

## Decision
Kami akan memakai **SQLDelight sebagai satu-satunya persistensi** untuk seluruh
ekspansi. Semua frasa "Room migrations"/"`addMigrations`" di TASK_1/2 diterjemahkan
ke padanan SQLDelight:

| Istilah TASK | Padanan di repo ini |
|---|---|
| Room migration | File `.sqm` bernomor urut (`21.sqm`, `22.sqm`, …) |
| `addMigrations` | Rantai `.sqm` yang diterapkan berurutan dari `user_version` saat driver dibuka |
| Verifikasi migrasi | `./gradlew verifySqlDelightMigration` di CI **+** test migrasi data (baru, wajib) |
| Entity/DAO | File `.sq` (tabel + query) + repository impl di `:data` |

Aturan migrasi yang mengikat (dari `05-data-model-and-migrations.md` §3 +
skill `sql` expand-migrate-contract):

- `.sqm` yang sudah terkirim **tidak pernah diubah**; migrasi baru bernomor
  `versi_saat_ini + 1`.
- **Expand-migrate-contract:** tambah tabel/kolom nullable → isi/backfill →
  baru kontraktualkan (NOT NULL/UNIQUE) di migrasi berikutnya. Jangan lakukan
  rebuild gaya `17.sqm` sebagai langkah pertama.
- **Tidak ada destructive fallback** (`fallbackToDestructiveMigration`,
  `deleteDatabase()` di jalur upgrade — 0 hit, tetap 0).
- View yang membaca tabel yang berubah **harus di-drop + recreate** di migrasi
  yang sama (pola `16.sqm`–`19.sqm`).
- **Gate Stage 3:** test migrasi data dibangun **SEBELUM** tabel anime/drama
  pertama dibuat. `verifySqlDelightMigration` hanya memvalidasi rantai skema,
  bukan preservasi data.
- `NULL = tidak diketahui` (preseden `19.sqm`: `0` terbaca 1970 adalah bug).
- Penghapusan baris di migrasi baru wajib: (a) alasan tertulis di file `.sqm`,
  (b) jumlah baris yang hilang dibuktikan lewat test, (c) didahului backup.

## Consequences

### Positive
- Satu stack persistensi, satu rantai migrasi, satu alat verifikasi CI — tidak
  ada dua database yang harus dijaga konsisten.
- Seluruh tim (dan seluruh dokumen Stage 0) sudah berbahasa `.sq`/`.sqm`;
  tidak ada biaya migrasi Room→SQLDelight atau sebaliknya.
- Pola migrasi berisiko (`17.sqm` dedup, `19.sqm` rebuild) sudah terdokumentasi
  sebagai preseden yang **tidak** boleh diulang tanpa alasan tertulis.

### Negative
- Tidak ada skill Room-migration di workspace (gap skill yang dicatat Stage 0)
  — agen Stage 3 harus menulis pola dari docs SQLDelight resmi + pola repo
  sendiri.
- SQLDelight tidak punya `addMigrations` test API seperti Room — test migrasi
  harus dibangun di atas `SqlDriver`/`Database` langsung (pekerjaan Agent 08+12).
- Query SQL ditulis manual (`.sq`) — kesalahan query hanya tertangkap saat
  kompilasi/generasi, bukan oleh type system Room.

### Risks
- Satu `ALTER TABLE` yang salah = data pustaka pengguna rusak saat update —
  **mitigasi**: gate test migrasi Stage 3 + `verifySqlDelightMigration` +
  aturan penghapusan baris di atas.
- Godaan menambah Room "untuk tabel baru saja" (dua database) — **mitigasi**:
  ADR ini; dua database berarti dua rantai migrasi, dua backup, dan satu
  sumber kebenaran yang terbelah. Ditolak.

## Related
- `03-ecosystem-architecture.md` §5, §9
- `05-data-model-and-migrations.md` (seluruhnya — baseline + kebutuhan)
- `00-baseline.md` §6.1 (gap 1: migrasi tanpa test data)
