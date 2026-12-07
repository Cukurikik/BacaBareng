# Adapter TMDB — Drama Catalog + Metadata Enrichment (F10/F19/F20/F21/F23/F24)

**Status:** Implementasi ronde 1 Stage 5 (F10) — adapter + test mock/fake; verifikasi live DITUNDA.
**Tanggal:** 2026-12-07.
**Penulis:** Agent 02 — Manga/Library (F10).
**Dasar:** `04-provider-research.md` §7 + §18.1 (kontrak TMDB), `03-ecosystem-architecture.md`
§6.2 (kontrak `MetadataProvider`), `security-privacy-review.md` §7.3 (aturan secret S1–S10),
`stage4-owner-checklist.md` §2 (gate kredensial TMDB).
**Klasifikasi provider:** approved — dengan kunci owner, non-komersial, atribusi wajib.

## 0. Yang dibuat ronde ini

| Lapisan | File |
|---|---|
| Adapter TMDB | `app/src/main/java/bacabareng/data/provider/tmdb/` — `TmdbProvider.kt`, `TmdbJson.kt`, `TmdbClient.kt`, `TmdbAuth.kt` |
| Transport bersama (diubah) | `app/src/main/java/bacabareng/data/provider/ProviderLogging.kt` — redaksi `api_key=`/`access_token=` di URL log |
| DI + registry (diubah) | `app/src/main/java/com/bacabareng/app/di/AppBindings.kt` — `providesTmdbProvider` (cache TMDB sendiri + baca `CredentialStore` per request); `app/src/main/java/bacabareng/data/provider/MetadataProviderRegistry.kt` — TMDB terdaftar kedua setelah TVmaze |
| Contract test + fixture | `app/src/test/java/bacabareng/data/provider/tmdb/` — `TmdbProviderTest.kt`, `TmdbClientFactoryTest.kt`, `TmdbFixtures.kt`; `app/src/test/java/bacabareng/data/provider/MetadataProviderRegistryTest.kt` (diperbarui: dua provider); `ProviderTransportTest.kt` (+2 test redaksi URL) |
| Harness lokal | `~/workspace/f10-harness/build.sh` (+ stub `android.os.SystemClock`, stub Metro) — kompilasi kotlinc 2.5.0 + OkHttp 4.12.0/Okio 3.9.0 dari cache Gradle (bukan OkHttp 5.5.1 repo; API yang dipakai ada di keduanya — CI yang memutuskan) |
| Konektor agen | `~/workspace/custom-connectors/custom.tmdb/` — `CONNECTOR.md` + `connector.yaml` + `bin/tmdb.py` (dibuat parent, 7 Des 21:08 WIB; lihat §9) |

Adapter belum terekspos ke UI apa pun (tidak ada ViewModel/layar yang memakainya) — ini fondasi
untuk katalog drama (F19) dan pengayaan metadata (F10) yang dipakai Stage 6. Tidak ada modul
Gradle baru, tidak ada `.sqm` yang diubah, tidak ada dependensi baru.

## 1. Endpoint yang dipakai

Base: `https://api.themoviedb.org/3`. Semua GET. Endpoint dikonfirmasi dari docs resmi
(`developer.themoviedb.org/reference/search-tv` dan `/reference/tv-series-details`, dibaca
2026-12-07 14:03 UTC); bentuk respons ditulis dari struktur field di 04 §7 — tidak ada
panggilan live yang dibuat (lihat §9).

| Metode port | Endpoint | Catatan |
|---|---|---|
| `searchCatalog` | `GET /search/tv?query=&include_adult=false&language=&page=` | Pagination nyata: `hasNextPage = page < total_pages`. |
| `getDetails` | `GET /tv/{id}?append_to_response=external_ids&language=` | Satu show + `external_ids` (IMDb/TVDB) dalam satu panggilan. |
| `getEpisodes` | `GET /tv/{id}` (daftar season) lalu `GET /tv/{id}/season/{n}` per season | Season 0 = spesial. |
| `getSeasonal` | `GET /discover/tv?air_date.gte=&air_date.lte=&sort_by=popularity.desc&page=1` | Snapshot kuartal kalender, bukan endpoint musiman (lihat §6). |
| `getAvailability` | `GET /tv/{id}/watch/providers` | Per region; `link` region dipakai sebagai `detailUrl`. |

Endpoint yang **tidak** dipakai ronde ini: `/search/movie`, `/movie/{id}` (tidak ada
`MediaKind` film), `/trending/*`, `/tv/{id}/season/{n}/episode/{m}`, `/configuration`
(pengaturan ukuran gambar sudah hardcode dari ukuran resmi `w500`/`w300`).

## 2. Mapping field

### Search/discover item → MediaDetails

| TMDB | MediaDetails | Catatan |
|---|---|---|
| `id` | `externalId` | `ExternalId(provider = "tmdb", externalId = id.toString())` |
| `name` | `title` | |
| `original_name` | `originalTitle` | |
| `overview` | `synopsis` | String kosong → null. |
| `genre_ids` | `genres` | Nama dari peta statis `TMDB_TV_GENRES` (daftar `/genre/tv/list`); id tak dikenal dibuang, bukan ditebak. |
| `original_language` | `language` | |
| `origin_country[0]` | `country` | |
| `poster_path` | `coverUrl` | `https://image.tmdb.org/t/p/w500<path>`; hanya `https:`. |
| `vote_average` | `rating` | Hanya bila `vote_count > 0` — `0.0` tanpa vote berarti "belum dinilai", bukan rating 0. |
| `first_air_date` | `firstAirDate` | `"YYYY-MM-DD"` → awal hari itu UTC; string kosong → null. |

### TV details → MediaDetails

Tambahan dari tabel di atas: `status` (string mentah: `Returning Series`, `Ended`, …),
`networks[0].name` → `network`, `episode_run_time[0]` → `runtimeMinutes`,
`last_air_date` → `lastAirDate`, `homepage` → `homepageUrl` (hanya `https:`),
`external_ids.imdb_id` → `externalIds["imdb"]`, `external_ids.tvdb_id` → `externalIds["thetvdb"]`.

### Season episode → EpisodeInfo

| TMDB | EpisodeInfo | Catatan |
|---|---|---|
| `id` | `externalId` | |
| `season_number` / `episode_number` | `seasonNumber` / `episodeNumber` | |
| `name` / `overview` | `title` / `synopsis` | |
| `air_date` | `airDate` | Tanggal saja tanpa jam/zona → awal hari UTC; null tetap null (P6). |
| `runtime` | `runtimeMinutes` | |
| `still_path` | `imageUrl` | `https://image.tmdb.org/t/p/w300<path>`; hanya `https:`. |
| season 0 vs lainnya | `kind` | Season 0 → `SPECIAL`; sisanya `REGULAR`. TMDB tidak punya tipe per episode. |

## 3. Auth — bisa ditukar v3 ↔ v4 (titik tukar)

`TmdbAuth` (sealed interface, `TmdbAuth.kt`) adalah satu-satunya tempat mekanisme auth
diputuskan; `TmdbProvider` hanya memanggil `auth().applyTo(urlBuilder, requestBuilder)`:

| Mode | Penempatan | Kapan dipakai |
|---|---|---|
| `BearerV4(token)` | Header `Authorization: Bearer` | **Diutamakan** — token tidak pernah masuk URL/log (S6). Dipakai bila `CredentialStore` menyimpan `tmdb_read_access_token_v4`. |
| `ApiKeyV3(key)` | Query `?api_key=` | Fallback — dipakai bila hanya `tmdb_api_key_v3` yang tersimpan. Ini penempatan yang dipakai konektor agen `custom.tmdb` (lihat §9). |

DI (`AppBindings.providesTmdbProvider`) membaca `CredentialStore` **pada tiap request**:
v4 dulu, bila kosong v3, bila keduanya kosong/blank → `Unauthorized("tmdb")` tanpa network
(cache lokal tetap boleh dibaca — metadata publik yang sudah diambil tidak butuh kunci
untuk dibaca ulang). Store yang korup/tidak tersedia (`GeneralSecurityException` /
`IOException`) juga menjadi `Unauthorized`, bukan crash.

**Kredensial selalu milik pengguna aplikasi (keputusan owner 7 Des 21:14 WIB).**
Tidak ada kredensial owner/developer yang dibake ke aplikasi — bukan di kode, strings,
fixture, maupun BuildConfig/CI secret. Pengguna memasukkan API key TMDB miliknya sendiri
di pengaturan saat runtime; nilainya disimpan di `EncryptedCredentialStore` (AndroidX
Security/Keystore) dan dibaca adapter dari sana. `TmdbAuth.fromUserInput` mengklasifikasi
input pengguna (32 hex huruf kecil → v3; tiga segmen base64url → v4; lainnya → null,
bukan kredensial) — klasifikasi bentuk saja, bukan bukti valid; yang membuktikan adalah
panggilan live. Layar pengaturan + ViewModel-nya adalah follow-up (§10): tertunda karena
`AppNavGraph.kt` / `AppRoutes.kt` / `strings.xml` (ID+EN) sedang dimiliki Fase B Stage 6
sampai Fase B selesai — jangan mulai sebelum itu. Sampai layar itu ada, state
belum-terautentikasi sudah jujur di level adapter: tanpa kredensial tersimpan, fitur
provider nonaktif dengan `Unauthorized`, bukan gagal diam-diam, crash, atau fallback palsu.

**Titik tukar ke v4:** bila pengguna memasukkan token v4 (JWT), tidak ada kode adapter
yang berubah. Yang berubah hanya (a) nilai yang disimpan lewat Secure Vault
(`credentials.request_api_access` dengan `placement: bearer_header`, reconnect), dan
(b) isi `custom.tmdb` — helper `tmdb.py` harus memakai `add_surrogate_to_request`
(header) bukan `url_with_surrogate_query_param`. Adapter sudah membaca v4 lebih dulu
bila keduanya tersimpan, jadi peralihan itu otomatis di sisi aplikasi.

**Deviasi yang dicatat dari `provider-tvmaze.md` §10:** dokumen TVmaze memutuskan
"adapter TMDB wajib Bearer, bukan `?api_key=`" (S6). Keputusan koordinator 7 Des 21:08 WIB
mengubahnya: kredensial yang owner kirim berformat 32 karakter (kunci v3), dan konektor
`custom.tmdb` terdaftar dengan penempatan query param — maka adapter **mendukung v3 sebagai
fallback** dengan mitigasi: `ProviderLoggingInterceptor` me-redact `api_key=` (dan
`access_token=`) dari setiap URL yang di-log (lihat §8), dan `TmdbAuth.toString()` tidak
pernah mencetak nilai kredensial. Bila suatu saat hanya v4 yang dipakai, fallback v3 bisa
dihapus tanpa mengubah pemanggil.

## 4. Rate limit, retry, koneksi

- **Limit:** batas atas lunak TMDB ~40 req/detik (bisa berubah; limit lama 40 req/10 dtk
  dinonaktifkan 2019-12-16 — jangan dikutip). Client-side cap konservatif:
  `rateLimitHost(api.themoviedb.org, 30, 10s)` — 3 req/detik, jauh di bawah batas atas.
- **429:** dipetakan ke `ProviderError.RateLimited(retryAfterSeconds)` dari header `Retry-After`.
  Retry bounded: maks. 3 percobaan total; jeda = `Retry-After` bila ada (dibatasi 30 detik),
  bila tidak ada maka backoff 1 dtk, 2 dtk. Hanya 429 yang di-retry.
- **Timeout:** connect 10 dtk, read 30 dtk. `SocketTimeoutException` → `ProviderUnavailable`
  (tanpa `httpCode`).
- **Koneksi:** pool default OkHttp (TMDB tidak punya peringatan koneksi idle seperti TVmaze).
- **Cancellation:** seperti TVmaze — `executeSuspend` + `invokeOnCancellation { call.cancel() }`;
  `CancellationException` selalu diteruskan.
- **User-Agent:** deskriptif, diinjeksikan ke factory
  (`BacaBareng/1.0.0 (Android; https://github.com/Cukurikik/BacaBareng)`), versi dari
  BuildConfig saat DI wiring.

## 5. Cache

Cache TMDB **terpisah** dari cache TVmaze (direktori `tmdb_provider_cache` + indeks
`tmdb_provider_cache.index`, TTL 24 jam) — dibangun di dalam `providesTmdbProvider`, bukan
sebagai binding `ProviderCache` kedua (dua binding sejenis akan ambigu di Metro). Alasan
pemisahan: TTL berbeda (24 jam vs 60 menit) dan purge konten TMDB saat lisensi berakhir
(§1.D) tidak boleh menghapus entri TVmaze.

| Kunci | TTL | Isi |
|---|---|---|
| `search:<query>:<page>` | 24 jam | Hasil `/search/tv` |
| `show:<id>` | 24 jam | Detail TV (+ `external_ids`); dipakai `getDetails` + `getEpisodes` |
| `episodes:<id>:<season>` | 24 jam | Satu season |
| `discover:<from>:<to>` | 24 jam | Hasil `/discover/tv` satu kuartal |
| `providers:<id>` | 24 jam | Hasil `/tv/{id}/watch/providers` |

TTL 24 jam jauh di bawah batas Terms §1.C (maks. 6 bulan). Hanya body GET 200 yang disimpan;
error tidak pernah di-cache; entri korup dibuang dan dilaporkan sebagai miss. Cache tidak
ikut backup (enrichment cache, dapat dibangun ulang).

## 6. Atribusi (API Terms §3)

Setiap `MediaDetails` membawa notice ini (kata "application" menggantikan placeholder
`[website, program, service, application, product]` di teks Terms):

```
This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.
```

String ini wajib ditampilkan di UI detail (dan di layar Tentang saat data TMDB dipakai),
bersama **logo TMDB** — logo harus kurang menonjol dari branding aplikasi sendiri dan tidak
boleh diwarnai ulang/diregang/dibalik/diputar. Aset logo + penempatan UI-nya adalah
follow-up UI (Agent 10), bukan bagian adapter ini.

## 7. Batasan — dibaca sebelum memakai adapter ini

1. **Hanya drama (TV).** `supportedTypes = {DRAMA}`. TMDB tidak punya manga; anime hanya
   ada sebagai kategori TV tanpa field khusus anime — bukan cakupan adapter ini. Tipe lain
   mendapat halaman kosong (search/seasonal) atau `NotFound` (detail/episode) tanpa network.
2. **Tanpa film.** `/search/movie` + `/movie/{id}` tidak dipakai — tidak ada `MediaKind` film.
3. **`getSeasonal` adalah snapshot kuartal, bukan satu musim.** TMDB tidak punya endpoint
   musiman; adapter membaca `/discover/tv` pada rentang kuartal kalender (Winter 1 Jan–31 Mar,
   Spring 1 Apr–30 Jun, Summer 1 Jul–30 Sep, Fall 1 Okt–31 Des), diurutkan popularitas,
   halaman 1 saja. Bukan jadwal tayang lengkap satu musim.
4. **Tanggal tayang hanya tanggal.** `air_date` TMDB tidak membawa jam/zona — dipetakan ke
   awal hari UTC, bukan ditebak jamnya (P6).
5. **Availability adalah data katalog, bukan jaminan legal.** `STREAMING_VERIFIED` berarti
   TMDB menyatakan ada penawaran streaming untuk region itu; bukan sumber kebenaran lisensi
   streaming (§6.6, 04 §7.1). Region dinormalisasi ke huruf besar sebelum lookup — kunci
   peta TMDB adalah kode negara huruf besar ("US", "ID") — dan `AvailabilityInfo.region`
   yang dikembalikan selalu kode yang dinormalisasi, jadi "id" dan "ID" memberi hasil
   yang sama.
6. **Genre search dari peta statis.** Bila TMDB menambah id genre TV baru, peta
   `TMDB_TV_GENRES` harus diperbarui — id tak dikenal dibuang diam-diam (terdokumentasi,
   bukan ditebak).
7. **Tanpa tracking pengguna.** Fitur akun TMDB (list/favorit/rating/watchlist) butuh v4 +
   sesi pengguna — tidak dipakai ronde ini; F20–F22 di atas TMDB local-first.

## 8. Pemetaan error (HTTP → ProviderError)

| Kondisi | ProviderError |
|---|---|
| 429 (+ `Retry-After`) | `RateLimited(retryAfterSeconds)` |
| 404, atau id yang tidak bisa di-resolve (tipe/provider salah, id bukan angka) | `NotFound(externalId)` |
| 401 / 403 | `Unauthorized(providerId)` — termasuk: tidak ada kredensial tersimpan |
| Timeout / 5xx / status lain | `ProviderUnavailable(providerId, httpCode)` (`httpCode` null untuk gagal transport) |
| `UnknownHostException` / `ConnectException` | `Offline` |
| Body tidak sesuai skema (decode gagal) | `InvalidResponse(providerId)` |
| Pembatalan coroutine | `CancellationException` diteruskan, bukan `ProviderError` |

Adapter tidak pernah melempar exception mentah ke pemanggil (§6.2, P9).

## 9. Keamanan (aturan S1–S10) + status verifikasi live

- **S1/S3:** tidak ada secret di kode, fixture, log, atau commit. Satu-satunya nilai
  mirip kredensial di test adalah `fake-v3-key-for-tests` / `fake-v4-token-for-tests`
  (palsu, untuk membuktikan penempatan + redaksi) dan satu JWT contoh di `TmdbAuthTest`
  (`eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.abc-def_123` — contoh textbook JWT, header
  `{"alg":"HS256"}`, payload `{"sub":"1"}`, signature palsu; bukan kredensial nyata).
- **S2:** kredensial hanya hidup di `CredentialStore` terenkripsi (`tmdb_read_access_token_v4`
  / `tmdb_api_key_v3` — factory `CredentialKey` yang sudah ada) dan **hanya berasal dari
  pengguna aplikasi saat runtime** (keputusan owner 7 Des 21:14 WIB — tidak ada kunci
  developer yang dibake ke APK, karena kunci itu bisa diekstrak siapa saja dan melanggar
  ketentuan provider, mis. MAL §2(a) soal Client ID, TMDB non-commercial); rotasi = ganti
  nilai di store, bukan perubahan kode (S10).
- **S4:** `ProviderLoggingInterceptor` me-redact `Authorization`, `Cookie`, `Set-Cookie`
  (sudah ada) **dan** `api_key=`/`access_token=` di URL log (baru ronde ini — dibutuhkan
  karena fallback v3 menaruh kunci di URL). Body tidak pernah di-log. `TmdbAuth.toString()`
  mencetak `[REDACTED]`, bukan nilai.
- **S6:** Bearer v4 diutamakan (header); `?api_key=` hanya fallback v3 yang didokumentasikan
  di §3 — dengan redaksi log sebagai mitigasi.
- **Sanitasi URL (§7.4):** gambar dan tautan hanya `https:`; `http:` maupun skema aktif
  (`javascript:`, `data:`, `intent:`, `file:`) dibuang → null.
- **Larangan Terms §1.C:** konten TMDB tidak boleh dipakai untuk melatih/memvalidasi ML/AI —
  adapter ini hanya menampilkan/mengurutkan data apa adanya. F01/F17/F27 yang memakai data
  TMDB terikat larangan yang sama. Bila aplikasi dimonetisasi, status non-komersial TMDB
  harus ditinjau ulang Agent 11 sebelum dipakai komersial (Terms §2).

### Status verifikasi live — DITUNDA (bukan kegagalan adapter)

- Konektor agen `custom.tmdb` terdaftar dengan penempatan `query_param:api_key` dan helper
  `bin/tmdb.py` (`configuration`, `search-movie`, `search-tv`, `movie`, `tv`). Helper
  membangun URL dengan benar — request terbukti membawa kredensial.
- **`GET /3/configuration` tetap 401.** Alasannya kini jelas (klarifikasi koordinator
  7 Des 21:09 WIB): **nilai yang tersimpan di konektor `custom.tmdb` saat ini bukan API key
  TMDB — itu token iCal TVmaze** (`api.tvmaze.com/ical/followed`). Kredensial yang dikirim
  ke TMDB adalah nilai yang salah jenis, bukan key yang salah ketik. **Jangan pakai nilai
  itu untuk TMDB dalam bentuk apa pun** (tidak ada nilai yang ditulis di dokumen ini).
- Yang ditunggu: API key TMDB yang benar dari `themoviedb.org` Settings → API
  (32 karakter heksadesimal huruf kecil), disimpan ulang lewat Secure Vault sebagai
  `custom.tmdb`. Bila owner akhirnya memakai token v4 (JWT), lihat titik tukar di §3.
- Sampai saat itu: adapter + test selesai dengan mock/fake; **tidak ada panggilan live
  TMDB yang dilakukan dari ronde ini**.

## 10. Yang belum dilakukan (follow-up, bukan kekurangan tersembunyi)

- **Verifikasi live:** `GET /3/configuration` + `search-tv` + `tv/{id}` dengan key TMDB yang
  benar, begitu tersimpan — lalu catat hasilnya di dokumen ini (v3 vs v4 mana yang terbukti).
- **UI pengaturan kredensial TMDB (keputusan owner 7 Des 21:14 WIB):** layar pengaturan
  tempat pengguna memasukkan API key TMDB miliknya sendiri (field bermasker +
  `PasswordVisualTransformation`, status TERKONFIGURASI v3/v4 atau BELUM TERKONFIGURASI —
  jenis saja, tidak pernah menampilkan nilainya), `TmdbSettingsViewModel` di atas
  `CredentialStore` yang sudah ada (simpan/hapus kedua jenis kunci; input tidak valid →
  pesan kesalahan, bukan disimpan), memakai `TmdbAuth.fromUserInput` yang sudah jadi
  ronde ini + `TmdbAuthTest` 6 test. **TERTUNDA sampai Fase B Stage 6 selesai** — layar
  ini butuh entri baru di `AppNavGraph.kt` / `AppRoutes.kt` / `strings.xml` (ID+EN), dan
  ketiga file itu sedang dimiliki Fase B (instruksi koordinator 7 Des 21:16 WIB: jangan
  mulai slice baru yang menyentuhnya sampai Fase B selesai).
- **Layar Tentang + UI detail:** logo TMDB + notice §6 (Agent 10), bersama atribusi TVmaze.
- **Konsumen registry:** `MetadataProviderRegistry` kini mendaftarkan TVmaze (pertama, untuk
  DRAMA) + TMDB (kedua). `providerFor(DRAMA)` tetap mengembalikan TVmaze; pemanggil yang
  butuh TMDB memilih dari `providers` berdasarkan id. Belum ada ViewModel/layar yang
  memakainya.
- **Pengayaan F10 (tulis ke `media_enrichment`):** tabel `media_enrichment` (v24) sudah ada
  dengan `is_user_locked` + provenance, tapi belum ada penulis/pembaca Kotlin-nya. Slice
  berikutnya: use-case yang menerapkan `MediaDetails` TMDB ke judul drama + menghormati
  field yang dikunci user. Lihat `stage5-completion-f10.md` §4.
- **Purge cache §1.D:** `ProviderCache.clear()` sudah tersedia per cache; job/pemicu yang
  memanggilnya saat lisensi berakhir belum ada.

## 11. Verifikasi lokal ronde ini

- Harness `~/workspace/f10-harness/build.sh` (kotlinc 2.5.0, `okhttp-jvm-5.5.1.jar` dari
  Maven Central + `okio-jvm-3.18.2` dari cache Gradle, stub `android.os.SystemClock` +
  stub Metro): kompilasi slice provider + test. CI (`Build & Test App`) yang memutuskan
  dengan toolchain repo.
- Test JVM (fake transport via `CannedInterceptor`, tanpa network sungguhan): `TmdbProviderTest`
  24 test (23 + 1 normalisasi region huruf kecil, fix round review Agent 12, 7 Des 21:42 WIB),
  `TmdbAuthTest` 6 test, `TmdbClientFactoryTest` 1 test, `ProviderTransportTest` +2
  test redaksi URL, `MetadataProviderRegistryTest` diperbarui (CI-only: butuh mockk +
  `Context` Android + `AppBindings`) — total `@Test` baru/perbaruan dihitung ulang dari
  disk, lihat `stage5-completion-f10.md` §6.
- Regresi: `TvMazeProviderTest` + `TvMazeClientFactoryTest` ikut di harness (perubahan
  `ProviderLogging` menyentuh keduanya) — harus tetap hijau.
- ktlint 1.8.0 atas semua berkas baru/ubah: **0 temuan** (dijalankan 7 Des 21:23 WIB;
  termasuk perbaikan 2 temuan `standard:wrapping` di `TmdbProvider.kt` baris 174–175
  yang ditemukan koordinator — ekspresi boolean berparens diganti dua baris bernama).
- Secret-grep atas diff: **0 nilai nyata** (hanya nilai palsu `fake-…-for-tests` + JWT
  contoh textbook di `TmdbAuthTest`).
