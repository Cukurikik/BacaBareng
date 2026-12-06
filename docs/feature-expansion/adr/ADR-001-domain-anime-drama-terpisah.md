# ADR-001: Domain Anime/Drama Terpisah dari Manga

## Status
Accepted (Stage 3 — disahkan koordinator Agent 00, 2026-12-06 ~21:54 WIB, perintah GAS owner 21:53 WIB)

## Context
BacaBareng hari ini adalah satu bounded context manga yang bekerja. Anime dan drama
sudah "berjalan" di aplikasi — tetapi hanya sebagai manga yang menyamar:
`AnoboySource` (anime, `app/.../source/bundled/AnoboySource.kt:29`) dan
`JucelebritySource` (drama/TV) memetakan serial→`SManga` dan episode→`SChapter`,
dengan `getPageList() = emptyList()` di keduanya (`AnoboySource.kt:68`,
`JucelebritySource.kt:78`). Tidak ada satu pun kelas domain `Anime`/`Drama`/
`Episode`/`Season`/`Watchlist` di repo (grep = 0).

Harga dari topeng itu sudah terlihat di kode:

- `Chapter.chapterNumber: Double` adalah satu-satunya "nomor episode" — episode
  spesial (OVA, 12.5, episode 0) tidak punya representasi.
- `Chapter.user_read` adalah satu-satunya "sudah ditonton" — tidak ada durasi,
  tidak ada rewatch.
- `Chapter.user_last_page_read` tidak bermakna untuk episode.
- `JucelebritySource.kt:133–148` mengodekan musim sebagai **string nama chapter**
  (`"Season $season Episode $episode"`) — musim bukan data, melainkan teks.
- Semua fitur (unduhan, reader, tracker, statistik, backup) memperlakukan episode
  video sebagai chapter manga yang bisa dibaca halamannya — padahal tidak ada
  halaman.

TASK_2 §4 menetapkan aturan: jangan paksa anime/drama ke abstraksi Chapter/Page.
Stage 0 (Agent 01/08) mengonfirmasi tidak ada model episode di mana pun dan
`manga_track` (`last_chapter_read REAL`) tidak boleh dipakai ulang untuk episode.

## Decision
Kami akan memodelkan anime dan drama sebagai **dua agregat terpisah yang saudara
dengan manga, bukan turunan dan bukan perluasan**:

- `AnimeSeries → AnimeSeason → AnimeEpisode` + `AnimeWatchProgress` +
  `AnimeWatchStatus` (paket `domain/anime/`, tabel `anime_*`).
- `DramaShow → DramaSeason → DramaEpisode` + `DramaWatchProgress` +
  `DramaWatchStatus` (paket `domain/drama/`, tabel `drama_*`).
- Tidak ada kelas dasar bersama untuk `Manga`/`AnimeSeries`/`DramaShow`, dan tidak
  ada kelas dasar bersama untuk `Chapter`/`AnimeEpisode`/`DramaEpisode`.
- Satu-satunya enum status yang dibagi anime+drama adalah `WatchStatus`
  (dipakai F15 + F22 — memenuhi aturan 2 use case). Manga tidak memakai
  `WatchStatus`.
- Nomor episode memakai angka desimal + `episodeType` (Regular/Special/OVA/Movie/
  Recap) + `sortOrder` terpisah; episode spesial tidak dihitung ke total episode
  untuk persen selesai.
- Sumber anime/drama **baru** dilarang memakai `SChapter` sebagai episode.
  Anoboy/Jucelebrity dimigrasikan ke kontrak baru pada Stage 6 (tautan, bukan
  hapus — favorit manga-Anoboy lama ditautkan ke entri anime baru lewat
  `media_external_id`).

## Consequences

### Positive
- Invariansi tiap media terjaga: aturan selesai, spesial, multi-season, dan
  rewatch dapat dinyatakan benar tanpa merusak query chapter yang sudah ada
  (`getChapterSummaryByMangaId`, view, backup, `getDuplicateLibraryManga`).
- Tracker, statistik, dan backup per media dapat berkembang independen.
- Migrasi Anoboy/Jucelebrity menjadi pekerjaan yang eksplisit dan teruji,
  bukan perluasan diam-diam dari tipuan lama.

### Negative
- Duplikasi kecil yang disengaja: tiga agregat dengan bentuk mirip (judul, cover,
  status) tetapi tanpa kelas dasar bersama; perubahan "lintas media" harus
  dilakukan di tiga tempat (atau di proyeksi `MediaItem`, ADR-002/005).
- Lebih banyak tabel dan repository di Stage 3 (±14 tabel baru) — biaya migrasi
  dan test migrasi naik; gate test-migrasi-sebelum-tabel menjadi wajib.
- Anoboy/Jucelebrity butuh migrasi tautan Stage 6; selama Stage 3–5 keduanya
  tetap berjalan sebagai sumber manga (topeng lama masih hidup sementara).

### Risks
- Godaan untuk "sedikit saja" memakai `SChapter` untuk sumber anime baru demi
  kecepatan — **mitigasi**: larangan eksplisit di dokumen arsitektur §11 +
  review Agent 01 di Stage 4/6.
- Model season untuk antologi/miniseri tanpa season konvensional — **mitigasi**:
  satu season implisit (`seasonNumber = 1`, `title = null`); diputuskan final
  Agent 08 di Stage 3.

## Related
- ADR-002: MediaItem bersama hanya untuk listing/search
- ADR-005: Unified library sebagai agregasi presentasi
- `03-ecosystem-architecture.md` §4.1, §11
- `02-feature-gap-analysis.md` F11, F14, F19, F20
- `05-data-model-and-migrations.md` §5.1
