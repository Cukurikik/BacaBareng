# Stage 5 Completion — F10 Metadata Enrichment (bagian lokal + adapter TMDB)

**Agen:** Agent 02 — Manga/Library (F10).
**Tanggal:** 2026-12-07.
**Status:** SELESAI di disk, commit lokal (belum push — JANGAN push tanpa perintah koordinator).
**Dasar:** `02-feature-gap-analysis.md` F10 (partial), `05-data-model-and-migrations.md`
§4.6 + ADR-06, `04-provider-research.md` §7, `stage4-owner-checklist.md` §2,
`security-privacy-review.md` §7.3 (S1–S10).

> **Bukan CHANGELOG.md.** Batch 3 Stage 6 berjalan paralel di cabang yang sama, jadi entri
> CHANGELOG untuk slice ini ditulis sebagai teks di §7 bawah — koordinator yang memindahkannya
> ke `CHANGELOG.md` saat giliran F10 tiba. `00-executive-plan.md` tidak disentuh.

## 1. Temuan inspeksi — apa yang sudah ada vs celah (dibuktikan dari disk)

### 1.1 `UpdateMangaFromRemote` + `updateRemote` (gap-doc: unknown parsial — TERJAWAB)

Dibaca: `app/.../domain/source/interactor/UpdateMangaFromRemote.kt`,
`data/.../manga/MangaRepositoryImpl.kt`, `data/.../sqldelight/.../manga.sq` (`updateRemote`,
`insertNetworkManga`, `update`).

Yang sudah ada (benar):
- Judul pustaka dilindungi: `title` hanya dikirim bila entri bukan favorit ATAU preferensi
  `updateMangaTitles` aktif (`UpdateMangaFromRemote.kt`).
- `updateRemote` memakai `coalesce` untuk `remote_title/author/artist/description/genre/cover`
  — nilai **null** dari sumber tidak menimpa nilai yang ada.
- `insertNetworkManga` hanya menimpa detail bila `user_favorite_at IS NULL` (entri pustaka aman).
- `update` (user-state: favorit/notes/flags) tidak menyentuh `remote_*` sama sekali.
- Metadata user (`user_notes`, `user_*`) tidak pernah ditulis oleh jalur refresh remote.

Celah yang TERBUKTI (reproduksi sqlite3, `/tmp/f10-repro-updateRemote.sql`):
1. **Status dihapus oleh sumber yang tidak tahu.** `remote_status = :remoteStatus` tanpa
   guard. `SMangaImpl.status` default `0` (UNKNOWN), dan `copyFromComicInfo` menulis
   `status = UNKNOWN` bila `ComicInfo.xml` tidak punya `PublishingStatus`. Refresh judul
   lokal berstatus ONGOING dari ComicInfo tanpa status → status menjadi UNKNOWN (0).
   Reproduksi: status `1 → 0`.
2. **Memo dihapus oleh memo kosong.** `remote_memo = :remoteMemo` tanpa guard; memo default
   sumber adalah `{}` kosong. Refresh menimpa memo berisi kunci sumber menjadi `{}`.
   Reproduksi: memo `{"source_key":"nilai"} → {}`.
3. **String kosong menimpa nilai dikenal.** `coalesce` hanya melindungi null, bukan `""`.
   Sumber yang mengirim `author = ""` menghapus author yang dikenal.
   Reproduksi: author `'Penulis Dikenal' → ''`.
4. **`update_strategy` tidak bisa dijaga dengan cara yang sama.** Tidak ada sentinel
   "tidak diketahui" (`ALWAYS_UPDATE`/`ONLY_FETCH_ONCE` saja) — tidak dibedakan "sumber
   tidak mengatur" dari "sumber meminta ALWAYS_UPDATE". TIDAK diubah; dicatat sebagai batas.

### 1.2 `remote_memo` (kolom provenance JSON di `manga`) — BELUM dipakai untuk provenance

- `remote_memo` (`BLOB AS JsonObject NOT NULL`) hanya dipakai sebagai: blob mentah sumber
  (ditulis `updateRemote`/`insertNetworkManga`, dibaca `MangaMapper`), dan round-trip backup
  (`SeriesBackupCreators`/`SeriesRestorers`). **Tidak ada satu pun pembaca yang memakai
  isinya untuk provenance per-field**, dan tidak ada kunci field user di mana pun.
- Tabel `media_enrichment` (v24, 05 §4.6 + ADR-06) SUDAH ADA dengan `provider`, `fetched_at`,
  `ttl_seconds`, `is_user_locked` — tapi **0 kode Kotlin menulis/membacanya** (hanya adapter
  SQLDelight di `DatabaseBindings`). Provenance per-field dirancang, belum dirangkai.

### 1.3 Metadata file lokal `core-metadata/` (ComicInfo) di `LocalSource` — SUDAH ADA, 1 celah

- `LocalSource.getMangaDetails` SUDAH mengayakan manga sumber-lokal dari `ComicInfo.xml`
  tingkat atas, dari arsip chapter (disalin ke tingkat atas), atau dari JSON legacy (lalu
  dikonversi ke `ComicInfo.xml`); `EpubReaderExtensions.fillMetadata` mengisi author/deskripsi
  dari EPUB. `copyFromComicInfo` hanya menulis field yang non-null (judul/penulis/ringkasan/
  genre/artist) — kecuali **status** (celah 1.1 butir 1 di atas, diperbaiki ronde ini).
- Tidak ada pengayaan dari sumber-lokal yang hilang: yang hilang adalah perlindungan
  refresh-nya, bukan pembacaan metadatanya.

### 1.4 Keputusan slice lokal (berdasarkan bukti, bukan asumsi)

Bagian lokal **tidak** lengkap (3 celah terbukti di §1.1), tapi celahnya kecil dan
terlokalisasi — maka yang dibangun adalah **pengerasan jalur refresh** (§2), bukan churn
besar. Provenance per-field + kunci field user **tidak** dibangun ronde ini: tabelnya ada,
tapi belum ada produsen (TMDB baru jadi adapter, belum ada use-case penerapan) maupun UI
kunci — membangun penulis tanpa pembaca adalah dead code. Dicatat sebagai follow-up §4.

## 2. Yang dibangun — bagian lokal (L1: refresh tidak menghapus yang diketahui)

| File | Perubahan |
|---|---|
| `data/.../sqldelight/.../manga.sq` (`updateRemote`) | `remote_status = coalesce(nullif(:remoteStatus, 0), remote_status)` — UNKNOWN tidak menimpa status yang diketahui; `remote_memo = CASE WHEN :updateMemo THEN :remoteMemo ELSE remote_memo END` — memo kosong tidak menimpa memo berisi. |
| `domain/.../manga/model/MangaRemoteUpdate.kt` | Field baru `updateMemo: Boolean = false` (false = memo kosong, jangan timpa). Default `false` disengaja: commit ronde ini tetap bisa dikompilasi sendiri walau `MangaRepositoryImpl.kt` belum ikut ter-commit (lihat catatan di bawah). |
| `data/.../manga/MangaRepositoryImpl.kt` | Meneruskan `updateMemo` ke query. |
| `app/.../domain/source/interactor/UpdateMangaFromRemote.kt` | `author/artist/description`: `?.takeIf { it.isNotBlank() }` (blank = null → coalesce menjaga nilai lama); `updateMemo = remoteManga.memo.isNotEmpty()`. Judul/cover/genre sudah terjaga sebelumnya. |
| `core-metadata/.../comicinfo/ComicInfo.kt` (`copyFromComicInfo`) | Status hanya ditulis bila `publishingStatus` ada (`?.let`) — ComicInfo tanpa status tidak lagi mengubah status in-memory menjadi UNKNOWN. |

Tidak ada migrasi (query saja, bukan skema). `insertNetworkManga` tidak diubah (perlindungan
pustaka lewat `WHERE user_favorite_at IS NULL` sudah benar). `update_strategy` tidak diubah
(tidak ada sentinel — §1.1 butir 4).

> **Catatan commit (7 Des 21:23 WIB):** dua baris L1 — guard SQL `updateRemote` di
> `manga.sq` (status 0 + memo kosong) dan penerusan `updateMemo` di
> `MangaRepositoryImpl.kt` — **belum bisa ter-commit ronde ini**: kedua file itu saat ini
> juga memuat hunk agen lain yang belum ter-commit (F07 sync outbox: `SyncOutboxWriter`,
> `getUserStateById`, `getIdsWithViewerFlags`; `git status` 21:23 WIB), dan instruksi
> koordinator melarang meng-commit file milik agen lain. Hunk L1 di kedua file itu tetap
> ada di tree (terverifikasi: 1 baris `updateMemo` di `MangaRepositoryImpl.kt`, 2 baris
> guard di `manga.sq`) dan harus ikut ter-commit bersama hunk F07 itu — atau diterapkan
> ulang setelah file itu bersih. Dampak sementara: guard blank-string
> (`author/artist/description`) dan guard status `ComicInfo` **sudah hidup** dari file
> yang ter-commit ronde ini; guard SQL status-0 dan memo-kosong **belum hidup** sampai
> kedua file itu ter-commit. Bukti sqlite3 di bawah memakai SQL baru — berlaku penuh
> setelah commit susulan itu.

**Bukti perbaikan (sqlite3, `/tmp/f10-verify-updateRemote.sql`):** sumber kosong →
status tetap `1`, author tetap `'Penulis Dikenal'`, memo tetap `{"source_key":"nilai"}`;
sumber berisi → status `2`, author `'Penulis Baru'`, memo `{"k":"v2"}` (nilai benar tetap
menimpa). Bukti SQL, bukan klaim.

## 3. Yang dibangun — adapter TMDB (search + detail; mock/fake)

Rincian endpoint/mapping/rate-limit/cache/atribusi: `docs/feature-expansion/provider-tmdb.md`.

| File | Isi |
|---|---|
| `app/.../data/provider/tmdb/TmdbAuth.kt` | `TmdbAuth` sealed: `BearerV4` (header, diutamakan) / `ApiKeyV3` (query `?api_key=`, fallback); `toString()` me-redact nilai; `fromUserInput` mengklasifikasi kredensial yang diketik pengguna (32 hex huruf kecil → v3, tiga segmen base64url → v4, lainnya → null). |
| `app/.../data/provider/tmdb/TmdbClient.kt` | `TmdbApi` (base `https://api.themoviedb.org/3`, cap 30 req/10 dtk, TTL 24 jam, notice atribusi §3 Terms) + `createTmdbOkHttpClient` (rate limit + UA + logging ter-redact). |
| `app/.../data/provider/tmdb/TmdbJson.kt` | DTO search/details/season/watch-providers + mapping ke `MediaDetails`/`EpisodeInfo`; peta genre TV statis; rating `0.0` tanpa vote → null; tanggal → awal hari UTC. |
| `app/.../data/provider/tmdb/TmdbProvider.kt` | `MetadataProvider` DRAMA-only: `searchCatalog` (`/search/tv`, paginasi nyata), `getDetails` (`/tv/{id}?append_to_response=external_ids`), `getEpisodes` (details → season 0..N), `getSeasonal` (`/discover/tv` kuartal), `getAvailability` (`/tv/{id}/watch/providers`). Tanpa kredensial → `Unauthorized` tanpa network (cache tetap dibaca). |
| `app/.../data/provider/ProviderLogging.kt` | Redaksi `api_key=`/`access_token=` di URL log (S6 — dibutuhkan fallback v3). |
| `app/.../di/AppBindings.kt` | `providesTmdbProvider`: cache TMDB sendiri (TTL 24 jam) + baca `CredentialStore` per request (v4 dulu, lalu v3, lalu null → Unauthorized; store korup → Unauthorized, bukan crash). |
| `app/.../data/provider/MetadataProviderRegistry.kt` | TMDB terdaftar kedua setelah TVmaze; `providerFor(DRAMA)` tetap TVmaze. |

**Auth bisa ditukar (titik tukar):** bila pengguna memasukkan token v4 (JWT), tidak ada kode
adapter yang berubah — yang berubah hanya nilai di Secure Vault (`placement:
bearer_header`, reconnect) dan helper `custom.tmdb` (header, bukan query param). Adapter
membaca v4 lebih dulu bila keduanya tersimpan.

**Kredensial selalu milik pengguna (keputusan owner 7 Des 21:14 WIB):** tidak ada kredensial
owner/developer yang dibake ke aplikasi — bukan di `*.kt`, strings, fixture, maupun
BuildConfig/CI secret. API key TMDB harus dimasukkan pengguna aplikasi sendiri saat runtime
dan disimpan di `EncryptedCredentialStore`; `custom.tmdb` di vault Muse hanya untuk
verifikasi live saat development dan tidak boleh masuk ke kode aplikasi. Alasan: kunci
developer yang dibake ke APK bisa diekstrak siapa saja dan melanggar ketentuan provider
(mis. MAL §2(a) soal Client ID, TMDB non-commercial). State belum-terautentikasi sudah
jujur di level adapter (tanpa kredensial → `Unauthorized`, tanpa network, bukan gagal
diam-diam/crash/fallback palsu). Layar pengaturan + ViewModel-nya tertunda — lihat §5
butir 8.

## 4. Kriteria penerimaan gap-doc F10 — status

| Kriteria (02 F10) | Status | Bukti |
|---|---|---|
| Judul tanpa deskripsi → deskripsi terisi dari provider + sumber tercatat | **SEBAGIAN** — adapter TMDB (drama) mengembalikan deskripsi + `providerAttribution`; penerapan ke judul pustaka + pencatatan ke `media_enrichment` belum ada (follow-up §5) | `TmdbProviderTest` (mapping detail), `provider-tmdb.md` §2 |
| Deskripsi yang dikoreksi user tidak tertimpa | **TERPENUHI (jalur refresh)** — field kosong/tidak-diketahui sumber tidak lagi menimpa nilai yang ada (status/author/artist/description/genre/memo) | §2 + bukti sqlite3; catatan: belum ada mekanisme "koreksi user" eksplisit atas `remote_*` (tidak ada UI edit field) — yang dilindungi adalah nilai yang sudah ada di DB |
| Matikan pengayaan → tidak ada request provider | **TERPENUHI** — tanpa kredensial tersimpan adapter tidak menyentuh network (`Unauthorized`); cache tetap dibaca | `TmdbProviderTest`: `no stored credential answers unauthorized without network` |
| Metadata user (`notes`, `user_*`) tidak pernah ditimpa | **TERPENUHI** — jalur refresh tidak menulis `user_*` | Inspeksi §1.1 |
| `remote_*` hanya dari sumber yang dicatat | **TERPENUHI** — `remote_*` hanya ditulis `updateRemote`/`insertNetworkManga` dari sumber judul itu | Inspeksi §1.1 |
| Field kosong provider ≠ hapus field yang ada | **TERPENUHI (lokal)** — §2 | Bukti sqlite3 |
| Pengayaan per judul, bukan massal otomatis | **TERPENUHI** — adapter dipanggil per judul; tidak ada job massal | Desain adapter |
| Atribusi TMDB tampil di UI | **BELUM** — notice + logo adalah follow-up UI (Agent 10); konstanta `TmdbApi.ATTRIBUTION` tersedia dan dibawa setiap `MediaDetails` | `provider-tmdb.md` §6, §10 |

## 5. Yang tetap diblokir / follow-up (bukan kekurangan tersembunyi)

1. **Verifikasi live TMDB — DITUNDA.** Konektor `custom.tmdb` terdaftar (`query_param:api_key`,
   helper `bin/tmdb.py` membangun URL dengan benar), tapi **`GET /3/configuration` tetap
   401**. Alasan (klarifikasi koordinator 7 Des 21:09 WIB): **nilai yang tersimpan saat ini
   bukan API key TMDB — itu token iCal TVmaze** (`api.tvmaze.com/ical/followed`). Kredensial
   yang dikirim ke TMDB adalah nilai yang salah jenis, bukan key yang salah ketik. Jangan
   pakai nilai itu untuk TMDB dalam bentuk apa pun; tidak ada nilai token yang ditulis di
   dokumen ini. Yang ditunggu: API key TMDB yang benar dari `themoviedb.org` Settings → API
   (32 karakter heksadesimal huruf kecil), disimpan ulang lewat Secure Vault. Bila owner
   akhirnya memakai token v4 (JWT), lihat titik tukar §3. **Tidak ada panggilan live TMDB
   yang dilakukan dari ronde ini.**
2. **Penerapan enrichment ke pustaka + provenance `media_enrichment`.** Tabel v24 ada
   (`is_user_locked` + provenance), 0 penulis/pembaca Kotlin. Slice berikut: use-case yang
   menerapkan `MediaDetails` TMDB ke judul drama + menghormati field yang dikunci user,
   + UI kunci field + indikator sumber per field.
3. **UI atribusi** (logo TMDB + notice) di layar Tentang + detail — Agent 10.
4. **Konsumen registry** — belum ada ViewModel/layar yang memakai `MetadataProviderRegistry`.
5. **Purge cache §1.D** (lisensi berakhir) — `ProviderCache.clear()` tersedia; pemicunya belum ada.
6. **`update_strategy` tanpa sentinel** — tidak bisa dibedakan "sumber tidak mengatur" dari
   "sumber meminta ALWAYS_UPDATE" (§1.1 butir 4).
7. **Tidak ada UI edit field `remote_*`** — "koreksi user" hari ini hanya berarti "nilai yang
   sudah ada di DB tidak ditimpa refresh" (§4). Bila owner mau koreksi eksplisit per field,
   itu butuh UI + kolom kunci (terkait butir 2).
8. **UI pengaturan kredensial TMDB — TERTUNDA sampai Fase B Stage 6 selesai.** Yang sudah
   jadi ronde ini: `TmdbAuth.fromUserInput` (klasifikasi input pengguna) + `TmdbAuthTest`
   (6 test) + pembacaan `CredentialStore` per request di DI (kunci yang dimasukkan
   pengguna langsung berlaku tanpa restart). Yang belum: layar `SettingsTmdbScreen`
   (field bermasker, status jenis-kredensial saja tanpa nilai, pesan error input tidak
   valid) + `TmdbSettingsViewModel` (simpan/hapus via `CredentialStore` yang sudah ada).
   Alasan penundaan: layar itu butuh entri baru di `AppNavGraph.kt` / `AppRoutes.kt` /
   `strings.xml` (ID+EN), dan instruksi koordinator 7 Des 21:16 WIB melarang memulai slice
   baru yang menyentuh ketiga file itu sampai Fase B selesai (file-file itu milik Fase B).

## 6. Verifikasi

### Test — hitungan dari disk (bukan klaim)

- Baseline sebelum slice ini: **410 `@Test`** (`app/src/test` + `domain/src/test` +
  `core/common/src/test`, dihitung 7 Des siang) — angka ini sudah termasuk Batch 3 yang
  berjalan paralel; delta di bawah hanya milik slice F10.
- Sesudah slice ini: **468 `@Test`** total (dihitung ulang dari disk 7 Des 21:23 WIB);
  provider tests `30 → 64` (**+34 milik F10**): `TmdbProviderTest` 23 (baru),
  `TmdbAuthTest` 6 (baru), `TmdbClientFactoryTest` 1 (baru), `ProviderTransportTest`
  +2 (7 → 9, redaksi URL), `MetadataProviderRegistryTest` +2 (5 → 7, dua provider + DI TMDB).
  Selisih 410 → 468 di luar +34 F10 adalah Batch 3 yang berjalan paralel.
- **Fix round review Agent 12 (7 Des 21:42 WIB):** provider tests `64 → 65` (**+1 milik
  F10**): `TmdbProviderTest` 23 → 24 (test baru normalisasi region huruf kecil, M2).
  Total global tidak dihitung ulang ronde ini — Batch 3 berjalan paralel di cabang yang
  sama, jadi angka global 468 di atas sudah basi saat fix round ini ditulis.

### Eksekusi lokal (harness `~/workspace/f10-harness/build.sh`, kotlinc 2.5.0)

- Kompilasi slice provider + test: **OK** (setelah perbaikan: harness memakai
  `okhttp-jvm-5.5.1.jar` dari Maven Central — artefak `okhttp` 5.5.1 polos hanya berisi
  metadata multiplatform; plus `okio-jvm-3.18.2` dari cache Gradle. Repo memakai OkHttp
  5.5.1; harness sebelumnya memakai 4.12.0 dan gagal 2 error `ResponseBody?` nullable —
  itu perbedaan versi harness, bukan bug kode).
- Test: `TmdbProviderTest` (23) + `TmdbAuthTest` (6) + `TmdbClientFactoryTest` (1) +
  `ProviderTransportTest` (9) + regresi `TvMazeProviderTest` (17) +
  `TvMazeClientFactoryTest` (1) — **57 test, 57 berhasil, 0 gagal** (run terakhir
  7 Des ~21:22 WIB, log `/tmp/f10-test3.log`; run sebelumnya 51/51, `/tmp/f10-test.log`).
- Yang hanya bisa dibuktikan CI: `MetadataProviderRegistryTest` (butuh mockk + `Context`
  Android + `AppBindings` — tidak bisa jalan di harness kotlinc JVM), kompilasi penuh
  Gradle (termasuk SQLDelight `updateRemote` baru + DI Metro), `testDebugUnitTest`,
  `verifySqlDelightMigration` (tidak ada `.sqm` baru — tidak ada migrasi yang diverifikasi),
  dan eksekusi di perangkat. Gradle lokal tidak dijalankan (BLOKIR permanen, DECISIONS.md
  #20) — `AGENTS.md` meminta `./gradlew check` sebelum commit, tapi brief slice ini
  (dan DECISIONS.md #20) melarang Gradle lokal; harness kotlinc + ktlint adalah pengganti
  yang disetujui untuk slice ini, CI yang memutuskan dengan toolchain repo.

### L1 — bukti sqlite3

- Repro (SQL lama): status `1 → 0`, author terhapus, memo `{}` — `/tmp/f10-repro-updateRemote.sql`.
- Verifikasi (SQL baru): sumber kosong → nilai lama dipertahankan; sumber berisi → nilai
  baru menimpa — `/tmp/f10-verify-updateRemote.sql`.

### ktlint 1.8.0 + secret-grep

- ktlint 1.8.0 atas 17 berkas baru/ubah milik slice ini: **0 temuan** (dijalankan
  7 Des 21:23 WIB, log `/tmp/f10-ktlint.log`). Riwayat: koordinator menemukan 2 temuan
  `standard:wrapping` di `TmdbProvider.kt` baris 174–175 (ekspresi boolean berparens);
  diperbaiki dengan mengganti ekspresi itu menjadi dua baris bernama (`offers` +
  `hasOffer`); ktlint ulang 0 temuan. `MangaRepositoryImpl.kt` / `manga.sq` tidak
  di-ktlint ronde ini — berisi hunk agen lain yang belum ter-commit (lihat §2).
- Secret-grep atas diff (`grep -riE 'api[_-]?key|token|secret|password'` + pola JWT/hex
  32 karakter): **0 nilai nyata** — hanya `fake-v3-key-for-tests` /
  `fake-v4-token-for-tests` (palsu), nama kunci `tmdb_api_key_v3` /
  `tmdb_read_access_token_v4` (identifier, bukan nilai), dan satu JWT contoh textbook di
  `TmdbAuthTest` (header `{"alg":"HS256"}`, payload `{"sub":"1"}`, signature palsu).

### Fix round review Agent 12 (7 Des 21:42 WIB, M1 + M2; N1 dicatat saja)

- **M2 — reproduksi dulu, baru perbaikan.** Test baru
  `availability normalizes a lowercase region to the tmdb country code` ditulis dulu dan
  dijalankan sebelum perbaikan: **MERAH** — `expected:<STREAMING_VERIFIED> but was:
  <METADATA_ONLY>` pada `getAvailability(harborId, "id")` (57/58 hijau, 1 gagal).
  Perbaikan: `getAvailability` menormalisasi `region.uppercase()` sebelum lookup peta
  TMDB dan mengembalikan kode yang dinormalisasi di `AvailabilityInfo.region`
  (`TmdbProvider.kt:172-180`). Rerun harness: **58/58 hijau** (run terakhir 7 Des
  21:42 WIB; `TmdbProviderTest` 24, `TmdbAuthTest` 6, `TmdbClientFactoryTest` 1,
  `ProviderTransportTest` 9, regresi `TvMazeProviderTest` 17 + `TvMazeClientFactoryTest` 1).
- **M1 — teks CHANGELOG §7 dikoreksi** dari "data film dan serial TV" menjadi "data
  serial TV". Diperiksa juga `provider-tmdb.md` (§1 "tidak dipakai", §7 butir 2 "Tanpa
  film") dan KDoc `TmdbProvider.kt` ("TV (drama) only") — ketiganya sudah benar, tidak
  ada klaim "film" lain. Teks §7 tetap belum ditempel ke `CHANGELOG.md` (koordinator
  yang menggabungkan).
- **N1 — `getSeasonal` bukan kalender musim: TIDAK ada yang dikoreksi.** Diperiksa
  `TmdbProvider.kt` (KDoc + `getSeasonal`), `provider-tmdb.md` (§1, §6), dokumen ini,
  dan `app/src/main/res/values/` — tidak ada string/UI/komentar yang mengklaim hasil
  `getSeasonal` sebagai kalender musim; yang tertulis adalah "snapshot kuartal
  kalender, bukan endpoint musiman" / "bukan jadwal tayang lengkap satu musim".
  Hit "kalender musiman" lain di `docs/` adalah F13 (kalender anime, arsitektur) — bukan
  klaim tentang `getSeasonal` TMDB, di luar cakupan ronde ini.
- ktlint 1.8.0 atas 2 berkas kode yang diubah ronde ini (`TmdbProvider.kt`,
  `TmdbProviderTest.kt`): **0 temuan**. Secret-grep atas diff M2: **0 nilai nyata**.

## 7. Teks entri CHANGELOG (untuk dipindah koordinator ke CHANGELOG.md)

> Perbaiki penyegaran metadata pustaka agar data yang sudah diketahui tidak hilang: status,
> penulis, dan info lain kini tetap tersimpan bila sumber tidak memberikannya. Tambahkan
> dukungan data serial TV dari TMDB (memerlukan kunci API TMDB dari pengaturan;
> tanpa kunci, aplikasi tetap berjalan seperti biasa).

> **Koreksi fix round (review Agent 12, M1, 7 Des 21:42 WIB):** teks di atas sebelumnya
> menulis "data film dan serial TV" — salah, karena adapter TMDB TV-only
> (`supportedTypes = {DRAMA}`; `/search/movie` + `/movie/{id}` tidak dipakai,
> `provider-tmdb.md` §7 butir 2 "Tanpa film"). Teks ini belum ditempel ke `CHANGELOG.md`;
> koordinator yang memindahkannya saat giliran F10 tiba.

## 8. Commit (lokal saja — JANGAN push)

| # | Commit | Isi |
|---|---|---|
| 1 | `454522f0c8` | Add TMDB metadata provider with user credential auth |
| 2 | `49eef03489` | Add mock-based tests for the TMDB provider |
| 3 | `5f7ee8898f` | Keep known library values on refresh from empty sources |
| 4 | — (commit dokumen ini; SHA di `git log`) | Document F10 local slice and TMDB adapter |
| 5 | `61fae17864` | Normalize TMDB availability region to uppercase before lookup (M2 fix round review Agent 12: test baru + perbaikan + catatan `provider-tmdb.md` §7/§11) |
| 6 | — (commit dokumen ini; SHA di `git log`) | Correct F10 changelog text to TV-only and record Agent 12 fix round (M1 + catatan M2/N1) |
