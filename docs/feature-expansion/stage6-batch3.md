# Stage 6 Batch 3 — Fase B: rute + titik masuk kalender, dialog penautan manga (Agent 02-C, 2026-12-07)

UI di atas Fase A (F11 lokal + F13 lokal, domain/data). Commit lokal
saja, tidak ada push. Tidak ada perubahan skema SQLDelight, tidak ada
migrasi, tidak ada sentuhan F02/F08, SEC-01, N2/N3, `getShowById`,
atau feed iCal TVmaze.

## Yang dibuat

**Rute + titik masuk kalender (F13).** `AnimeCalendarRoute` (data
object) di `core/navigation/.../AppRoutes.kt` + entry di
`app/.../bacabareng/core/navigation/AppNavGraph.kt`, di samping entry
anime lain. String ID+EN (`anime_calendar`,
`anime_calendar_previous_week`, `anime_calendar_next_week`,
`anime_calendar_current_week`, `anime_calendar_undated`,
`anime_calendar_empty`) di `i18n/.../base/strings.xml` +
`en/strings.xml`; wrapper `app/.../ui/anime/AnimeCalendarScreen.kt`
meneruskan `MR.strings` ke parameter-parameter layar presentasi —
logika layarnya tidak diubah, default Indonesia-nya kini hanya
fallback. Titik masuk: baris baru di `MoreScreen` (parameter
`onClickAnimeCalendar`, pola `onClickAnimeWatchlist`) yang didorong
dari `MoreTab` ke `AnimeCalendarRoute`; 0 tab baru.

**Dialog penautan di layar detail (F18).** Logika penautan ditaruh di
`AnimeDetailViewModel` — bukan ViewModel terpisah — karena pemuatan
kandidat butuh detail yang sudah dimuat: judul series untuk
normalisasi, dan id manga yang sudah tertaut untuk dikeluarkan.
Dialognya sendiri (`presentation/anime/LinkMangaDialog.kt`) murni
presentasi, pola `AlertDialog` `CategoryDialogs`.

Alur: `openLinkDialog()` → normalisasi judul series
(`TitleNormalizer`) → `findCandidatesByNormalizedTitle` → filter kind
`MANGA`, sumber Anoboy/Jucelebrity saja, keluarkan yang sudah
tertaut, lewati kandidat menggantung (NPE per id, pola yang sama
dengan judul manga tertaut) → user memilih → konfirmasi (tampilkan
sumber + url) → `LinkMangaToSeries(mangaId, ANIME, provider)`.

Dua varian hasil, keduanya jujur: (a) id hasil == seri ini → muat
ulang detail, manga muncul di daftar tertaut; (b) id hasil != seri
ini → event `OpenSeries` → navigasi ke `AnimeDetailRoute` hasil —
artinya seri baru dibuat dari manga itu, atau manga itu sudah punya
seri lain. Gagal setelah konfirmasi (manga dihapus di antara pilih
dan konfirmasi, atau tulis gagal) → kembali ke daftar kandidat +
toast `anime_detail_link_failed` (event `LinkFailed`, pola event
`Channel` + `LaunchedEffect` yang sama dengan watchlist).

**Pemetaan sumber → provider** memakai nama stub source
(`StubSourceRepository.getStubSource(manga.source)?.name`, lowercase):
`"Anoboy"` → `"anoboy"`, `"Jucelebrity"` → `"jucelebrity"` — dua
nilai yang diterima `LinkMangaToSeries`. Manga dari sumber lain, atau
yang stub-nya tidak ada, tidak muncul sebagai kandidat.

**Perbaikan insidental (bukan scope, tapi file ini yang disentuh).**
Lima import `com.bacabareng.presentation.core.*` di
`presentation/anime/AnimeDetailScreen.kt` (02-A) diperbaiki ke
`bacabareng.presentation.core.*` — paket itu tidak ada, jadi file
tersebut belum pernah terkompilasi. CI tidak pernah menangkapnya:
run #28 mati di kompilasi `:data` sebelum `:app` sempat dikompilasi.
Perbaikan dicatat di sini — body commit `63347a80c3` ternyata kosong
(koreksi N3 review Agent 12, 7 Des 23:39 WIB).

## Test

7 test baru di `AnimeDetailViewModelTest` (semua `runTest`, 0
`runBlocking`, 0 test lain dilemahkan/dihapus): kandidat hanya
Anoboy/Jucelebrity (Komiku tersaring, kandidat menggantung dilewati,
kandidat kind anime tersaring); sudah-tertaut dikeluarkan; varian
cocok — menaut ke seri ini + muat ulang detail +
`LinkMangaToSeries` dipanggil dengan provider benar; varian seri
baru — seri dibuat + event `OpenSeries`; batal tidak menulis apa pun
(0 `addExternalId`, 0 `linkSameWork`, 0 seri baru); tanpa kandidat;
judul tak bisa dinormalisasi (`"Anime"` → null).

Fakes: `FakeMediaRepository` kini mengimplementasi
`findCandidatesByNormalizedTitle` / `addExternalId` / `linkSameWork`
(dua arah, seperti bacaan produksi), `FakeAnimeRepository`
mengimplementasi `insertSeries`, plus `FakeDramaRepository` (semua
TODO — alur anime tidak pernah menyentuhnya) dan
`FakeStubSourceRepository` baru. Pola event memakai
`async { viewModel.events.first() }` seperti
`AnimeWatchlistViewModelTest`: `backgroundScope.collect` tidak
mengamati `send` pada `Channel` rendezvous di bawah `runTest`
(artefak test — pengiriman terbukti terjadi dari `linkedPairs` dan
seri baru yang tercipta; di produksi kolektor `LaunchedEffect`
menerima seperti biasa).

Harness `~/workspace/f15-harness/build.sh`: ditambah
`LinkMangaToSeries`, `TitleNormalizer`, `StubSourceRepository`,
`StubSource`, `Drama`, `DramaRepository`, file `source-api`
(`Source`, `Filter`, `FilterList`, `MangasPage`, `Page`, `SChapter`,
`SChapterImpl`, `SMangaUpdate`) + `ProgressListener`, dan 3 stub
harness baru (`rx/Observable`, `android/net/Uri`,
`androidx/compose/runtime/Stable`). Hanya baris baru yang ditambah;
baris agen lain tidak diedit. `files.txt` tidak diubah — manifest
lama yang tidak dipakai `build.sh`.

## Batasan jujur

- Penautan HANYA lewat `LinkMangaToSeries`, setelah user memilih +
  konfirmasi. Judul-saja bukan dasar tautan (invarian F18):
  kandidat hanya untuk ditampilkan saat user memilih manual.
- `LinkMangaToSeries` hanya menaut manga ke seri yang berasal dari
  manga itu sendiri (pasangan provider+url): manga yang dipilih di
  detail seri Y tidak pernah "dipindah" ke Y. Bila manga itu belum
  punya seri, seri BARU dibuat dan dibuka; bila sudah punya seri
  lain, seri itu yang dibuka. Tautan ke Y hanya terjadi bila Y memang
  seri dari manga tersebut — misalnya tautan `same_work`-nya hilang.
- Belum ada jalur membuat seri baru dari manga tanpa lewat detail.
- Pemetaan sumber mengandalkan nama stub source: manga dari sumber
  yang stub-nya belum terdaftar (atau namanya berubah) tidak muncul
  sebagai kandidat — diam-diam, bukan error.
- F11/F13 tetap lokal-saja tanpa provider; TvMaze drama-only. Tidak
  ada katalog musiman provider, tidak ada metadata studio/genre di
  luar yang sudah tersimpan lokal.
- Tidak ada test rute kalender: tidak ada pola test navigasi di repo.
- Kompilasi Gradle penuh, suite lengkap, dan uji perangkat hanya bisa
  dibuktikan CI (Gradle lokal blokir permanen; harness hanya
  mengompilasi slice domain + ViewModel anime + testnya; layar
  Compose, rute, dan string tidak tercakup harness).

## CHANGELOG (kata biasa — SUDAH digabung ke CHANGELOG.md 7 Des 23:40 WIB)

- "Kalender anime kini bisa dibuka dari menu Lainnya — menampilkan episode yang tayang minggu ini dan yang belum ada tanggalnya."
- "Detail anime kini bisa menautkan manga Anoboy atau Jucelebrity dengan judul yang sama — pilih dari daftar, konfirmasi, dan manga tertaut muncul di detail."
- "Judul anime kini punya layar detail sendiri: sinopsis, episode, dan manga yang tertaut — dibuka dari watchlist."

## Review independen Agent 12 — PASSED WITH NOTES (2026-12-07 23:39 WIB)

0 blocker; 5 notes. Tidak ada yang wajib diperbaiki sebelum push.

- N1 — `confirmLink` (`AnimeDetailViewModel.kt:142`) menangkap
  `Exception` sehingga `CancellationException` ikut tertelan sesaat
  (tidak ada event palsu — pengiriman `LinkFailed` sesudahnya ikut
  dibatalkan). Tindak lanjut: tangkap hanya `NullPointerException` +
  error tulis, atau lempar ulang `CancellationException`. Bukan
  blocker; ditunda ke Batch 4.
- N2 — Jalur batal-dari-Confirm belum dipin test (test batal hanya
  dari state Candidates). Satu baris kode yang sama; saran satu test
  tambahan. Ditunda ke Batch 4.
- N3 — Kalimat lama dokumen ini soal "dicatat di body commit-nya"
  tidak akurat (body `63347a80c3` kosong) — sudah dikoreksi di atas.
- N4 — Entri CHANGELOG Fase B sudah digabung ke `CHANGELOG.md`.
- N5 — Ketidakcocokan fake vs produksi `getEpisodeById`
  (`awaitAsOne()` → NPE) tetap tertunda ke Stage 7 — sudah tercatat
  di `data-migrations-sync.md`, bukan regresi Fase B.

## Status — SELESAI DI DISK, SIAP PUSH (2026-12-07 ~23:40 WIB)

Head lokal `376f21f396` + commit dokumen ini (koordinator).
@Test kanonik 585 (app/src 237, core 23, data 89, domain 236).
Harness `~/workspace/f15-harness/build.sh`: COMPILE OK, 71/71 test
sukses. Kompilasi Gradle penuh + suite lengkap + uji perangkat hanya
bisa dibuktikan CI. Push + monitor CI urusan main agent (butuh kartu
persetujuan owner).
