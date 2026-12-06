# ADR-005: Unified Library sebagai Agregasi Presentasi, Bukan Model Persistensi Bersama

## Status
Accepted (Stage 3 — disahkan koordinator Agent 00, 2026-12-06 ~21:54 WIB, perintah GAS owner 21:53 WIB)
## Context
F25 (Unified Entertainment Library) meminta satu pustaka untuk manga, anime,
dan drama. Ada dua cara membangunnya: (a) satu tabel/model persistensi bersama
yang melebur ketiganya, atau (b) agregasi presentasi di atas tiga repository
domain yang berbeda.

Pustaka manga hari ini sudah memakai agregasi untuk tampil (`LibraryManga` =
manga + unreadCount + readCount + totalChapters; `libraryView.sq` sebagai view
agregasi baca). Tetapi progres dan status tiap media punya invariansi yang
berbeda: progres manga = chapter dibaca + `lastPageRead`; progres anime/drama =
episode ditonton + rewatch; aturan "selesai" manga = semua chapter dibaca,
anime/drama = semua episode **reguler** ditonton DAN total episode diketahui
(ADR-001). Satu tabel bersama akan memaksa satu kolom untuk menyatakan tiga
semantik progres yang berbeda — persis kesalahan yang dilakukan `SChapter`
untuk episode.

TASK_2 §4 menetapkan: unified library/search adalah agregasi presentasi dan
tidak boleh menghapus invariansi domain. Stage 0 (Agent 07/08) sepakat: jangan
buat tabel `media_item` yang melebur ketiganya.

## Decision
Kami akan membangun pustaka unified sebagai **agregasi presentasi**:

- Lapisan presentasi (use-case `GetUnifiedLibrary` di `domain/` + `LibraryViewModel`
  di `app`) membaca tiga repository (`MangaRepository`, `AnimeRepository`,
  `DramaRepository`) dan menggabungkan hasilnya menjadi daftar `MediaItem`
  (ADR-002) dengan segmen media-type (Manga/Anime/Drama) + filter/sort per
  media-type.
- **Tidak ada** tabel `media_item`, tidak ada kolom polimorfik di `manga`/
  `chapter`, tidak ada `manga_category` polimorfik. Koleksi manual tetap
  per-media; koleksi unified adalah gabungan tampilan atas koleksi per-media +
  `smart_collection` (F03).
- Filter/sort unified (F08) dievaluasi per repository (query SQL per media),
  bukan dengan memuat seluruh pustaka ke memori lalu memfilter di Kotlin —
  pustaka besar wajib tetap memakai paging + indeks yang ada.
- Satu-satunya pengecualian yang diizinkan: **view SQL read-only** (bukan tabel)
  bila Stage 8 membuktikan agregasi presentasi lambat pada pustaka besar
  (>10 ribu entri lintas media). View itu tidak menggantikan repository
  per-media dan tidak menerima tulis.

## Consequences

### Positive
- Invariansi tiap domain terjaga penuh; satu media tidak bisa merusak progres/
  status media lain lewat model bersama.
- Backup/restore/sync tetap per agregat; tidak ada model keempat yang harus
  ikut backup (risiko R10: tabel baru hilang saat restore — dihindari dengan
  tidak membuat tabel itu).
- Pustaka unified dapat dibangun bertahap (manga dulu, lalu anime, lalu drama)
  tanpa migrasi skema untuk pustakanya sendiri.

### Negative
- Tiga query + penggabungan di memori untuk satu layar pustaka (biaya baca 3x;
  dimitigasi paging per media + cache memori ber-TTL pendek di ViewModel).
- Filter komposabel lintas media (mis. "semua yang belum selesai dari semua
  media") harus dievaluasi per media lalu digabung — bukan satu query SQL.
- Duplikasi kecil logika sort/filter per media di lapisan presentasi.

### Risks
- Performa pustaka besar — **mitigasi**: ukur di Stage 8 (Agent 13); bila
  terbukti lambat, view read-only sebagai jalan keluar yang sudah disiapkan
  (bukan tabel tulis).
- Godaan "sementara" menambah tabel unified demi satu fitur (mis. sort global)
  — **mitigasi**: ADR ini; sort global diselesaikan di presentasi, bukan
  dengan tabel baru.

## Related
- ADR-001: Domain anime/drama terpisah dari manga
- ADR-002: MediaItem bersama hanya untuk listing/search
- `03-ecosystem-architecture.md` §4.3, §7, §10
- `06-ui-ux-plan.md` §2.5, §2.9 (satu LibraryTab + segmen media-type)
