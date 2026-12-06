# ADR-002: MediaItem Bersama Hanya untuk Listing/Search

## Status
Accepted (Stage 3 — disahkan koordinator Agent 00, 2026-12-06 ~21:54 WIB, perintah GAS owner 21:53 WIB)
## Context
Tiga agregat media (manga, anime, drama — ADR-001) butuh ditampilkan bersama di
dua tempat: pustaka unified (F25) dan pencarian universal (F26). Ada dua cara:
(a) satu model persistensi bersama yang melebur ketiganya, atau (b) proyeksi
baca yang dibangun dari tiga agregat saat dibutuhkan.

Pustaka manga hari ini memakai agregasi `LibraryManga` (manga + unreadCount +
readCount + totalChapters) — pola agregasi untuk tampil sudah ada di repo. Yang
belum ada adalah agregasi lintas media. TASK_2 §4 menetapkan: `MediaItem` bersama
boleh dipakai untuk listing/search tingkat tinggi, tetapi agregat dan model
progres khusus harus tetap di balik batas domain.

## Decision
Kami akan memakai `MediaItem` sebagai **proyeksi read-only** di `domain/media/`:

```kotlin
enum class MediaType { MANGA, ANIME, DRAMA }
data class MediaId(val type: MediaType, val localId: Long)
data class MediaItem(
    val id: MediaId, val type: MediaType, val title: String, val coverUrl: String?,
    val statusLine: String?, val progressSummary: ProgressSummary?,
    val providerAttribution: String?,
)
```

dengan aturan:

- Dibangun dari agregat asal setiap kali dibutuhkan (atau cache memori ber-TTL
  pendek di ViewModel) — **tidak ada tabel `media_item`**, tidak ada sinkron
  tulis ke tiga agregat lewat `MediaItem`.
- **Tidak pernah menjadi parameter** operasi domain (tandai baca/tonton, ubah
  status, hapus, sync). Operasi selalu memakai ID agregat asal + repository asal.
- `progressSummary` hanya menampilkan apa yang sudah dihitung agregat asal —
  tidak menghitung ulang dari `MediaItem`.
- Bila satu media ada di dua agregat (manga Anoboy lama + anime baru hasil
  migrasi), keduanya tampil sebagai dua `MediaItem` berbeda sampai pengguna
  menautkan/migrasi — jangan gabung diam-diam di proyeksi.
- Identitas lokal adalah `(MediaType, localId)`; identitas eksternal adalah
  `(provider, externalId)`; keduanya dihubungkan hanya lewat tabel
  `media_external_id`. `MediaId` tidak pernah dipakai sebagai FK di SQL.

## Consequences

### Positive
- Pustaka unified dan pencarian universal bisa dibangun tanpa mengubah satu pun
  tabel manga yang sudah ada dan tanpa satu titik gagal tulis bersama.
- Invariansi progres/status per media tidak bisa rusak lewat jalur tulis
  polimorfik — karena jalur itu tidak ada.
- Backup/restore dan sync tetap per agregat; tidak ada model keempat yang harus
  ikut backup.

### Negative
- Agregasi presentasi harus membaca tiga repository (biaya query 3x untuk
  pustaka unified; dimitigasi dengan paging per media + cache memori).
- Bila pustaka lintas media membesar (>10 ribu entri), agregasi presentasi bisa
  lambat — mitigasi sudah dicatat: view read-only di Stage 8 bila terbukti
  perlu (bukan tabel tulis).

### Risks
- Godaan untuk memakai `MediaItem` sebagai parameter operasi "demi praktis" —
  **mitigasi**: aturan eksplisit di atas + review Agent 01; operasi domain yang
  menerima `MediaItem` ditolak di review.
- `localId` tidak stabil lintas install ulang — **mitigasi**: backup/sync memakai
  `(provider, externalId)` + URL sumber, bukan `localId`.

## Related
- ADR-001: Domain anime/drama terpisah dari manga
- ADR-005: Unified library sebagai agregasi presentasi
- `03-ecosystem-architecture.md` §4.3, §6.1
