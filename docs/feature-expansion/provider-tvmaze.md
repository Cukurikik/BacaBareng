# Adapter TVmaze — Drama Catalog (F19/F20/F21/F24)

**Status:** Implementasi ronde 1 Stage 4 — fondasi transport + adapter TVmaze.
**Tanggal:** 2026-12-07.
**Penulis:** Agent 09 — Provider/API Research & Compliance.
**Dasar:** `04-provider-research.md` §8 + §18.1 (kontrak TVmaze), `03-ecosystem-architecture.md`
§6.2 (kontrak `MetadataProvider`), `security-privacy-review.md` §7.3 (aturan secret S1–S10).
**Klasifikasi provider:** approved — tanpa auth, tanpa kunci, tanpa signup.

## 0. Yang dibuat ronde ini

| Lapisan | File |
|---|---|
| Port domain | `domain/src/main/java/bacabareng/domain/provider/` — `MetadataProvider.kt`, `ProviderResult.kt`, `ProviderError.kt`, `CatalogPage.kt`, `MediaDetails.kt`, `EpisodeInfo.kt`, `AvailabilityInfo.kt`, `Season.kt` |
| Transport bersama | `app/src/main/java/bacabareng/data/provider/` — `ProviderErrors.kt`, `ProviderHttp.kt`, `ProviderRetry.kt`, `ProviderCache.kt`, `ProviderLogging.kt` |
| Adapter TVmaze | `app/src/main/java/bacabareng/data/provider/tvmaze/` — `TvMazeProvider.kt`, `TvMazeJson.kt`, `TvMazeClient.kt` |
| Contract test + fixture | `app/src/test/java/bacabareng/data/provider/` — `ProviderTransportTest.kt`, `ProviderTestHelpers.kt`; `.../tvmaze/` — `TvMazeProviderTest.kt`, `TvMazeClientFactoryTest.kt`, `TvMazeFixtures.kt` |

Adapter belum terekspos ke UI apa pun (tidak ada ViewModel/layar yang memakainya) — ini fondasi
untuk katalog drama (F19) yang dipakai Stage 6. Tidak ada modul Gradle baru (ADR-006), tidak ada
`.sqm` yang diubah, tidak ada dependensi baru.

**Deviasi kontrak §6.2 (terdokumentasi):** kontrak `03-ecosystem-architecture.md` §6.2 menulis
`MetadataProvider` dengan `MediaType` (MANGA/ANIME/DRAMA), tapi implementasi memakai `MediaKind`
(`domain/media/Media.kt`) yang sudah ada dengan anggota yang sama — menduplikasi enum itu sebagai
`MediaType` hanya akan melanggar DRY. `supportedTypes`, `searchCatalog`, `getDetails`,
`getEpisodes`, dan `getSeasonal` semuanya memakai `MediaKind`.

## 1. Endpoint yang dipakai

Base: `https://api.tvmaze.com`. Semua GET, tanpa header auth apa pun.

| Metode port | Endpoint | Catatan |
|---|---|---|
| `searchCatalog` | `GET /search/shows?q=` | Fuzzy, urut relevansi. **Tanpa pagination** — hanya page 1 mengembalikan hasil; page > 1 mengembalikan halaman kosong tanpa network. |
| `getDetails` | `GET /shows/{id}` | Satu show. |
| `getEpisodes` | `GET /shows/{id}/episodes?specials=1` | Spesial default TIDAK termasuk; `specials=1` dipakai supaya daftar lengkap — spesial ditandai `EpisodeKind.SPECIAL` dan tidak dihitung ke progres (§6.4). |
| `getSeasonal` | `GET /schedule?date=&embed=show` | Jadwal broadcast satu tanggal (lihat §6). |
| `getAvailability` | `GET /shows/{id}` (dipakai ulang) | Tidak ada endpoint availability di TVmaze (lihat §7). |

Endpoint yang **tidak** dipakai ronde ini: `/shows/{id}/seasons` + `/seasons/{id}/episodes`
(daftar episode datar + `seasonNumber` per episode sudah cukup untuk kontrak),
`/shows/{id}/episodebynumber`, `/shows/{id}/episodesbydate`, `/schedule/full`
(ber-MB, tidak dibutuhkan — `/schedule` per tanggal sudah cukup), `/schedule/web`,
`/updates/shows`, `/shows?page=`. Bila Stage 6 butuh sinkronisasi inkremental, `/updates/shows`
+ `/shows?page=` adalah jalurnya (04 §8).

## 2. Mapping field

### Show → MediaDetails

| TVmaze | MediaDetails | Catatan |
|---|---|---|
| `id` | `externalId` | `ExternalId(provider = "tvmaze", externalId = id.toString())` |
| `name` | `title` | |
| `genres` | `genres` | |
| `status` | `status` | String mentah provider (`Running`, `Ended`, …); pemetaan ke enum domain diputuskan Stage 6. |
| `language` | `language` | |
| `network.country.code` / `webChannel.country.code` | `country` | Network didahulukan; dipakai untuk asal drama (mis. `KR`, `JP`). |
| `network.name` / `webChannel.name` | `network` | |
| `image.original` / `image.medium` | `coverUrl` | `image` bisa `NULL` → `coverUrl` null (empty state, bukan URL kosong). Hanya `https:` yang diteruskan (§8). |
| `rating.average` | `rating` | null bila tidak ada. |
| `premiered` (`YYYY-MM-DD`) | `firstAirDate` | Awal hari itu dalam UTC. Tanggal yang tidak bisa diparse → null. |
| `ended` (`YYYY-MM-DD`) | `lastAirDate` | Sama; null untuk show yang masih jalan. |
| `runtime` / `averageRuntime` | `runtimeMinutes` | `runtime` didahulukan. |
| `officialSite` | `homepageUrl` | Hanya `https:` yang diteruskan (§7.4); `http:` dibuang → null — TVmaze sendiri mengembalikan `officialSite` `http:` untuk sebagian show (mis. contoh show 1), jadi `homepageUrl` show seperti itu null. Skema aktif (`javascript:`, `data:`, …) dibuang. |
| `externals.tvrage` / `thetvdb` / `imdb` | `externalIds` | Map `String → String`; entri null tidak dimasukkan. |
| — | `providerAttribution` | Selalu string atribusi §5 (wajib tampil di UI detail). |

`summary` TVmaze adalah HTML (`<p><b>…`). Adapter menanggalkan tag + mendekode entitas umum
(`&amp;`, `&lt;`, `&gt;`, `&quot;`, `&#39;`, `&nbsp;`) + merapikan whitespace. Ini best-effort,
bukan parser HTML penuh — ringkasan yang hanya berisi tag menjadi null.

### Episode → EpisodeInfo

| TVmaze | EpisodeInfo | Catatan |
|---|---|---|
| `id` | `externalId` | Sama seperti show. |
| `season` | `seasonNumber` | null = tidak diketahui (P6). |
| `number` | `episodeNumber` | null = tidak diketahui. |
| `name` | `title` | |
| `summary` | `synopsis` | Strip HTML seperti di atas. |
| `airstamp` (ISO + zona waktu) | `airDate` | Satu-satunya sumber instant yang jujur. |
| `airdate` + `airtime` | — | **Tidak** dipakai: tanpa zona waktu keduanya tidak bisa menjadi `Instant` tanpa menebak. Episode tanpa `airstamp` mendapat `airDate` null. |
| `runtime` | `runtimeMinutes` | |
| `image.original` / `image.medium` | `imageUrl` | Hanya `https:`. |
| `type` | `kind` | `regular` (atau hilang) → `REGULAR`; lainnya (`special`, `significant_special`, `insignia`) → `SPECIAL`. |

### Schedule → seasonal

`/schedule?date=<hari pertama musim>&embed=show` mengembalikan episode hari itu dengan show
ter-embed. Adapter mengambil show unik (distinct by id) menjadi `CatalogPage`
(`hasNextPage = false`). Episode tanpa `_embedded.show` dilewati.

## 3. Rate limit, retry, koneksi

- **Limit:** 20 request / 10 detik per IP, ditegakkan client-side oleh
  `SpecificHostRateLimitInterceptor` yang sudah ada (`rateLimitHost(api.tvmaze.com, 20, 10s)`).
  Tidak ada limiter baru yang ditulis.
- **429:** dipetakan ke `ProviderError.RateLimited(retryAfterSeconds)` dari header `Retry-After`
  (detik, atau tanggal HTTP). Retry bounded: maks. 3 percobaan total; jeda = `Retry-After`
  bila ada (dibatasi 30 detik), bila tidak ada maka backoff 1 dtk, 2 dtk. Hanya 429 yang
  di-retry — kegagalan lain langsung kembali.
- **Timeout:** connect 10 dtk, read 30 dtk. `SocketTimeoutException` → `ProviderUnavailable`
  (tanpa `httpCode`).
- **Koneksi:** `ConnectionPool(maxIdleConnections = 1)` — docs TVmaze memperingatkan IP bisa
  di-block bila >1 koneksi idle dibiarkan terbuka. HTTP/2 multiplexing dari OkHttp dipakai
  apa adanya; tidak ada konfigurasi koneksi lain.
- **Cancellation:** request dijalankan lewat `OkHttpClient.executeSuspend` (enqueue +
  `invokeOnCancellation { call.cancel() }`). Membatalkan coroutine pencarian membatalkan
  panggilan HTTP-nya; `CancellationException` selalu diteruskan, tidak pernah diubah menjadi
  `ProviderError`.
- **User-Agent:** deskriptif, diinjeksikan ke factory
  (mis. `BacaBareng/1.0.0 (Android; https://github.com/Cukurikik/BacaBareng)`) — versi
  diambil dari BuildConfig saat DI wiring (lihat §9), bukan dari adapter.

## 4. Cache

`ProviderCache` membungkus `TtlDiskCache` yang sudah ada (dipakai `ChapterCache`) — tidak ada
cache baru yang ditulis. Yang disimpan adalah body mentah + `fetchedAt` (envelope JSON), sehingga
`ProviderResult.Success` dari cache membawa `isCache = true` + `fetchedAt` yang benar.

| Kunci | TTL | Isi |
|---|---|---|
| `search:<query>` | 60 menit | Hasil `/search/shows` |
| `show:<id>` | 60 menit | Satu show (dipakai `getDetails` + `getAvailability`) |
| `episodes:<id>` | 60 menit | Daftar episode (`?specials=1`) |
| `schedule:<date>` | 60 menit | Jadwal satu tanggal |

TTL 60 menit mengikuti cache load balancer TVmaze (04 §8). Gambar boleh di-cache tanpa batas
oleh TVmaze (URL gambar tidak pernah berubah isinya) — itu urusan Coil/disk cache gambar,
bukan cache metadata ini. Hanya body GET 200 yang disimpan; error tidak pernah di-cache;
entri korup dibuang dan dilaporkan sebagai miss.

## 5. Atribusi (CC BY-SA 4.0)

Data TVmaze berlisensi CC BY-SA 4.0 — boleh untuk tujuan apa pun termasuk komersial, selama
TVmaze dikreditkan. Setiap `MediaDetails` membawa:

```
Data provided by TVmaze (https://www.tvmaze.com), licensed under CC BY-SA 4.0
```

String ini wajib ditampilkan di UI detail (dan di layar Tentang saat data TVmaze dipakai).
Gambar boleh di-hotlink langsung ke CDN TVmaze dan di-cache klien tanpa batas.

## 6. Batasan — dibaca sebelum memakai adapter ini

1. **Tanpa tracking pengguna.** Tier gratis TVmaze tidak punya akun/followed shows/marked
   episodes (itu Premium berbayar, Basic auth). F20–F22 di atas TVmaze **local-first** (Room
   lokal); jangan janjikan sinkronisasi akun TVmaze. Premium hanya bila owner memerintahkan.
2. **`getSeasonal` adalah snapshot satu hari, bukan satu musim.** TVmaze tidak punya endpoint
   musiman; adapter membaca `/schedule` pada hari pertama musim (Winter 1 Jan, Spring 1 Apr,
   Summer 1 Jul, Fall 1 Okt). UI kalender (F21) yang butuh rentang harus memanggil per tanggal.
   Zona waktu: tanggal jadwal adalah tanggal broadcast; tampilkan sumber + zona waktu +
   kesegaran data secara jujur (§6.5, 04 §8.1).
3. **Availability selalu `METADATA_ONLY`.** TVmaze tidak memberi data streaming; `getAvailability`
   hanya menyatakan "TVmaze mengenal judul ini" + `detailUrl` ke halaman show-nya. Jangan
   tampilkan tombol "Tonton di …" dari hasil ini (§6.6, P7).
4. **Hanya drama.** `supportedTypes = {DRAMA}`. Judul anime yang kebetulan ada di TVmaze sebagai
   entri TV bukan cakupan adapter ini (04 §8: TVmaze bukan basis anime). Tipe lain mendapat
   halaman kosong (search/seasonal) atau `NotFound` (detail/episode) tanpa network.
5. **Search tidak punya pagination.** `hasNextPage` selalu false; page ≠ 1 kosong.
6. **Jadwal web channel tidak ada di `/schedule`.** Episode dari web channel global (Netflix
   dsb.) hanya ada di `/schedule/web` — adapter ini belum memakainya; jadwal yang ditampilkan
   adalah jadwal broadcast (negara default TVmaze).
7. **Tidak ada film, tidak ada manga.** Di luar cakupan TVmaze sepenuhnya.

## 7. Pemetaan error (HTTP → ProviderError)

| Kondisi | ProviderError |
|---|---|
| 429 (+ `Retry-After`) | `RateLimited(retryAfterSeconds)` |
| 404, atau id yang tidak bisa di-resolve (tipe/provider salah, id bukan angka) | `NotFound(externalId)` |
| 401 / 403 | `Unauthorized(providerId)` — tidak terjadi di tier gratis, tapi taksonominya sama |
| Timeout / 5xx / status lain | `ProviderUnavailable(providerId, httpCode)` (`httpCode` null untuk gagal transport) |
| `UnknownHostException` / `ConnectException` | `Offline` |
| Body tidak sesuai skema (decode gagal) | `InvalidResponse(providerId)` |
| Pembatalan coroutine | `CancellationException` diteruskan, bukan `ProviderError` |

Adapter tidak pernah melempar exception mentah ke pemanggil (§6.2, P9).

## 8. Keamanan (aturan S1–S10 yang mengikat ronde ini)

- **S1/S3:** TVmaze tanpa kredensial — tidak ada secret di kode, fixture, atau log. Test
  memakai nilai token **palsu** (`fake-token-xyz`) hanya untuk membuktikan redaksi.
- **S4:** `ProviderLoggingInterceptor` mencatat satu baris per request/response dan me-redact
  `Authorization`, `Cookie`, `Set-Cookie` menjadi `[REDACTED]` (perbandingan case-insensitive).
  Body tidak pernah di-log. Fondasi ini sudah berlaku untuk adapter berikutnya yang membawa
  token (TMDB Bearer).
- **S6:** tidak ada kredensial di query string — dan tidak akan ada: adapter TMDB wajib memakai
  header `Authorization: Bearer`, bukan `?api_key=`.
- **Sanitasi URL (§7.4 aturan umum):** gambar dan tautan hanya `https:`; `http:` maupun skema
  aktif (`javascript:`, `data:`, `intent:`, `file:`) dibuang → null.
- **S2/S5/S7/S9/S10:** tidak berlaku untuk TVmaze (tanpa kredensial/token), tapi berlaku penuh
  untuk adapter berikutnya — lihat §10.

## 9. Yang belum dilakukan (follow-up, bukan kekurangan tersembunyi)

- **DI wiring (M2 — SELESAI Stage 6 Batch 1, Agent 09):** `TvMazeProvider` kini
  terjangkau produksi lewat Metro — adapter tidak diubah. `AppBindings`
  menyediakan `ProviderCache` di direktori cache aplikasi
  (`File(context.cacheDir, "provider_cache")` + indeks
  `File(context.noBackupFilesDir, "provider_cache.index")`, TTL 60 menit TVmaze,
  dengan pemisahan cacheDir/noBackupFilesDir yang sama seperti `ChapterCache`
  tetapi indeksnya satu file, bukan direktori indeks seperti `ChapterCache`) dan `TvMazeProvider` (`OkHttpClient` via
  `createTvMazeOkHttpClient`, User-Agent
  `BacaBareng/<BuildConfig.VERSION_NAME> (Android; https://github.com/Cukurikik/BacaBareng)`).
  `MetadataProviderRegistry` (`bacabareng/data/provider/`, mengikuti pola
  `TrackerManager`) mendaftarkan tepat satu provider — TVmaze — dengan
  `providerFor(type)` (DRAMA → TVmaze; ANIME/MANGA → null) dan diekspos di
  `AppGraph.metadataProviderRegistry`. Belum ada konsumen (slice F11/F13/F19
  dst. yang memakai registry ini belum ada). Atribusi §5 sudah tersedia sebagai
  `TvMazeApi.ATTRIBUTION` dan dibawa setiap `MediaDetails`. Test baru:
  `MetadataProviderRegistryTest` (5 test, `runTest`, tanpa jaringan).
- **Layar Tentang:** atribusi TVmaze (§5) belum ditampilkan di UI — masuk acceptance Stage 6
  bersama atribusi TMDB.
- **`WatchTracker`:** didefinisikan di ronde ini (M1, Stage 6 Batch 1) sebagai
  `domain/provider/WatchTracker.kt` — dua set metode per media (`AnimeTrack` /
  `DramaTrack`), tanpa model `WatchTrack` baru; keputusan dan alasannya di
  `docs/feature-expansion/data-migrations-sync.md` bagian M1. TVmaze sendiri
  tidak butuh tracking (local-first).
- **Verifikasi CI:** Gradle lokal diblokir (DECISIONS.md #20). Verifikasi lokal di bawah ini
  memakai kotlinc JVM + fake transport; CI (`Build & Test App`) yang memutuskan.

## 10. Desain adapter TMDB berikutnya — DOKUMEN SAJA, belum diimplementasikan

Urutan 2 (04 §12). Adapter TMDB **tidak** dibangun ronde ini — gate kredensial + Agent 11
belum dilewati. Desain yang sudah diputuskan dari riset, untuk dipakai saat gate terbuka:

| Aspek | Desain |
|---|---|
| Endpoint | `https://api.themoviedb.org/3` — `/search/tv`, `/search/movie`, `/tv/{id}`, `/tv/{id}/season/{n}`, `/tv/{id}/season/{n}/episode/{m}`, `/tv/{id}/watch/providers`, `/discover/tv`, `/trending/{media_type}/{time_window}` |
| Auth | **API Read Access Token v4 (Bearer)** via header `Authorization: Bearer` — lebih aman dari `api_key` di URL (S6). Kunci milik BacaBareng, dibuat owner (04 §13). |
| Penyimpanan kunci | Secure storage / BuildConfig secret via CI (S2) — **bukan** hardcode (S1); token pengguna tidak pernah di BuildConfig; rotasi tanpa rilis darurat kode (S10). Gate Agent 11: store terenkripsi terverifikasi dulu. |
| Atribusi | Logo TMDB + notice persis: *"This [website, program, service, application, product] uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB"* — di layar Tentang + di tempat data TMDB tampil. |
| Cache | **Maks. 6 bulan** (API Terms §1.C), lalu refresh/purge; bila lisensi berakhir/dicabut, hapus **semua** konten TMDB termasuk cache (§1.D). |
| Rate limit | Batas atas lunak **~40 req/detik**, bisa berubah; hormati 429 + backoff. Angka skill TMDB "40 req/10 dtk" **kadaluwarsa** (dinonaktifkan 2019-12-16) — jangan dipakai. |
| Availability | `/tv/{id}/watch/providers` per region → `STREAMING_VERIFIED` hanya bila provider menyatakan ketersediaan streaming untuk region itu; tetap bedakan metadata vs legal availability. |
| Larangan | **Konten TMDB dilarang dipakai untuk melatih/memvalidasi ML/AI** (API Terms §1.C) — F01/F17/F27 hanya menampilkan/mengurutkan data apa adanya. Bila BacaBareng dimonetisasi, status non-komersial TMDB harus ditinjau ulang Agent 11 sebelum dipakai komersial. |
| Transport yang dipakai ulang | `ProviderCache` (TTL 6 bulan maks.), `retryOnRateLimited`, `executeSuspend`, `ProviderLoggingInterceptor` (redaksi Bearer), `RateLimitInterceptor` per-host. Yang baru: interceptor auth Bearer + konfigurasi gambar via `/configuration` (`image.tmdb.org` + ukuran resmi). |

## 11. Verifikasi lokal ronde ini

- kotlinc atas file baru/ubah + stub `android.os.SystemClock` (harness `/tmp/tvmaze9/build.sh`,
  toolchain kotlinc 2.5.0 — dibutuhkan karena kotlinx-serialization 1.13.0 membawa metadata
  Kotlin 2.4 yang tidak dibaca kotlinc 2.2.10; stdlib 2.5.0; OkHttp 5.5.1 JVM dari Maven
  Central; **bukan** toolchain repo — CI yang memutuskan dengan toolchain repo):
  `ALL COMPILE OK`.
- Test JVM baru (fake transport via OkHttp Interceptor, tanpa network sungguhan):
  **26/26 hijau, 0 gagal** — `ProviderErrorTest` 1, `ProviderTransportTest` 7,
  `TvMazeProviderTest` 17, `TvMazeClientFactoryTest` 1. `@Test` dihitung ulang dari disk
  dengan `grep -c "@Test"` per berkas (bukan dari klaim).
- Regresi terdekat: `TtlDiskCacheTest` (komponen yang dipakai ulang) **22/22 hijau**.
- ktlint 1.8.0 atas semua berkas baru: **0 error** (setelah `--format` untuk indentasi +
  perbaikan manual satu baris >120 karakter + rename `malformedJson` → `MALFORMED_JSON`).
- Secret-check: 0 secret — satu-satunya nilai mirip token adalah `fake-token-xyz` (palsu,
  untuk membuktikan redaksi log); tidak ada API key / client secret / token nyata.
- Catatan jujur: satu test sempat tidak dieksekusi JUnit (`cancelling search…` memakai
  `= runBlocking {}` sehingga metodenya mengembalikan nilai — JUnit menolaknya dengan
  warning). Tertangkap saat penghitungan ulang jumlah test (23 ditemukan vs 24 `@Test`),
  diperbaiki menjadi block body, lalu **24 → 25 test** (termasuk test sanitasi URL baru)
  dieksekusi penuh. Ronde perbaikan review: `safeLink` diketatkan ke `https:`-only
  (review m1) + test `safeLink` baru → **25 → 26 test**, dan ekspektasi `homepageUrl`
  fixture `http:` diubah menjadi null.
