# Architecture Decision Records — BacaBareng 30-Feature Expansion

Keputusan arsitektur besar Stage 2. Format mengikuti skill
`architecture-decision-records` (template Standard: Status, Context, Decision,
Consequences, Related). **ADR yang sudah Accepted tidak pernah diubah** — bila
keputusan berubah, tulis ADR baru yang mensupersede ADR lama.

| ADR | Judul | Status | Tanggal |
|---|---|---|---|
| [ADR-001](ADR-001-domain-anime-drama-terpisah.md) | Domain anime/drama terpisah dari manga | Accepted | 2026-12-06 |
| [ADR-002](ADR-002-mediaitem-hanya-listing-search.md) | MediaItem bersama hanya untuk listing/search | Accepted | 2026-12-06 |
| [ADR-003](ADR-003-provider-adapter-pluggable-anilist-opsional.md) | Provider adapter pluggable — AniList opsional | Accepted | 2026-12-06 |
| [ADR-004](ADR-004-sqldelight-satu-satunya-persistensi.md) | SQLDelight .sqm sebagai satu-satunya persistensi (bukan Room) | Accepted | 2026-12-06 |
| [ADR-005](ADR-005-unified-library-agregasi-presentasi.md) | Unified library sebagai agregasi presentasi, bukan model persistensi bersama | Accepted | 2026-12-06 |
| [ADR-006](ADR-006-tanpa-modul-gradle-baru.md) | Tanpa modul Gradle baru di Stage 3–4 | Accepted | 2026-12-06 |

## Membuat ADR baru
1. Salin template Standard dari skill `architecture-decision-records`.
2. Nomor berikutnya (`ADR-007`, …) dengan slug deskriptif.
3. Ajukan ke koordinator (Agent 00); perbarui tabel ini setelah diterima.
4. Jangan ubah ADR yang sudah Accepted — tulis ADR baru yang mensupersede.
