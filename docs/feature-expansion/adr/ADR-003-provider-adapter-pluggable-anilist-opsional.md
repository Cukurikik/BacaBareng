# ADR-003: Provider Adapter Pluggable — AniList Opsional

## Status
Accepted (Stage 3 — disahkan koordinator Agent 00, 2026-12-06 ~21:54 WIB, perintah GAS owner 21:53 WIB)
## Context
Ekspansi butuh metadata dan tracking dari banyak provider (AniList, MAL, Kitsu,
Shikimori, Bangumi, MangaBaka, TMDB, TVmaze, Jikan). Masing-masing punya auth,
limit, ketentuan gambar, batas komersial, dan status hukum yang berbeda
(`04-provider-research.md`):

- **AniList (restricted):** ToS resmi melarang pemakaian di layanan list/tracker
  anime-manga pesaing — dan BacaBareng adalah layanan itu. Rate limit degraded
  30/menit; tanpa refresh token; tanpa scope; tanpa dukungan PKCE yang dinyatakan.
  Kalimat otorisasi-atas-permintaan **tidak ada** di ToS yang berlaku.
- **TVmaze (approved):** tanpa auth, tanpa kunci, CC BY-SA 4.0, limit 20 req/10 dtk.
- **TMDB (needs credentials):** kunci owner; cache maks. 6 bulan; **dilarang
  memakai konten TMDB untuk melatih ML/AI**; komersial butuh perjanjian tertulis.
- **Kitsu:** baca katalog tanpa kunci; tracking butuh OAuth2; **GraphQL Kitsu
  tidak terdokumentasi resmi** — adapter baru memakai JSON:API edge; Terms §1.3
  melarang commercial use tanpa izin tertulis.
- **MangaBaka:** katalog approved (CC BY-NC-SA 4.0, non-komersial); cursor library
  terbitan sebelum akhir Nov 2026 berhenti berfungsi **2026-12-26 00:00 UTC**.
- **mal-lookup: REJECTED** (bypass API resmi MAL). **Jikan: restricted**,
  fallback-only, tidak pernah untuk tracking.

Di sisi lain, repo sudah punya pola adapter yang bekerja: 12 tracker di
`app/.../data/track/` (masing-masing `<Nama>.kt` + `<Nama>Api.kt` +
`<Nama>Interceptor.kt` + `<Nama>Utils.kt` + `dto/`), `TrackerManager` sebagai
registry, `RateLimitInterceptor` di `core/common`, dan `TtlDiskCache` dengan
22 test. Pola itu adalah fondasi — tetapi kontrak `Tracker`-nya manga-only
(lihat ADR-001 dan §6.3 dokumen arsitektur).

## Decision
Kami akan memakai **ports & adapters (heksagonal)** untuk semua provider baru:

- **Port di `domain/provider/`** (stabil, tanpa nama provider, tanpa dependensi
  HTTP): `MetadataProvider` (searchCatalog / getDetails / getEpisodes /
  getSeasonal / getAvailability), `WatchTracker` (progres + status tontonan),
  `ProviderResult<T>` + taksonomi error bersama (`Offline`, `RateLimited`,
  `NotFound`, `Unauthorized`, `ProviderUnavailable`, `InvalidResponse`).
- **Satu adapter per provider** di `app/data/provider/<nama>/` (metadata) dan
  `app/data/track/<nama>/` (tracking, mengikuti pola 12 tracker yang sudah ada).
  Adapter tidak pernah melempar exception mentah ke ViewModel — selalu
  `ProviderResult.Failure`.
- **AniList adalah adapter opsional** di belakang satu feature-flag: domain tidak
  bergantung padanya; mencoret AniList (bila owner memilih begitu, keputusan
  terbuka #1) berarti menghapus satu adapter + satu entri registry — tanpa
  mengubah kontrak inti, tanpa mengubah agregat, tanpa mengubah UI selain
  menghilangkan sumber AniList dari daftar. Tracker AniList yang sudah ada adalah
  warisan yang **tidak diperluas** sampai ada izin tertulis.
- **Urutan Stage 4:** TVmaze → TMDB → MangaBaka v2 → tracker OAuth
  (MAL→Kitsu→Shikimori→Bangumi), hanya setelah aplikasi OAuth BacaBareng terdaftar
  + tinjauan Agent 11.
- **Aturan secret S1–S10** (`security-privacy-review.md` §7.3) berlaku untuk semua
  kredensial baru: tidak pernah hardcode; token di EncryptedSharedPreferences/
  Keystore; OAuth baku Authorization Code + PKCE S256 + `state` — dengan
  pengecualian terverifikasi (MAL hanya PKCE `plain`; AniList tanpa PKCE, `state`
  menjadi pertahanan CSRF utama); implicit flow dilarang untuk adapter baru.
  SEC-01 (4 `CLIENT_SECRET` warisan) tetap DEFERRED atas perintah owner dan
  **tidak** menjadi preseden untuk secret baru.

## Consequences

### Positive
- Provider bisa dicoret/dicolok tanpa mengubah domain, agregat, atau UI inti —
  risiko hukum satu provider (AniList) tidak merambat ke arsitektur.
- Contract test per adapter dengan fixture (pola `KomikuSourceTest`) dapat
  ditulis tanpa jaringan nyata; adapter dapat diuji dengan fake port.
- Rate-limit, cache TTL, atribusi, dan error mapping per provider terisolasi di
  adapter masing-masing — bukan di logika domain.

### Negative
- Lebih banyak antarmuka dan adapter (satu per provider) daripada satu klien
  generik — biaya awal lebih besar, tetapi sesuai dengan perbedaan nyata antar
  provider (auth, limit, skema) yang tidak bisa diseragamkan tanpa kehilangan
  informasi.
- Registry + feature-flag AniList menambah satu cabang konfigurasi yang harus
  diuji (AniList aktif vs nonaktif).

### Risks
- Provider mengubah skema/limit/ToS tanpa pemberitahuan (Jikan sudah pernah
  tidak dapat dijangkau; AniList degraded sejak Juli 2026) — **mitigasi**:
  `InvalidResponse` + `ProviderUnavailable` sebagai degradasi elegan;
  partial-by-design di pencarian/kalender; jangan jadikan satu provider
  satu-satunya sumber katalog (fallback TVmaze/TMDB).
- MangaBaka cursor expiry 2026-12-26 — **mitigasi**: poll/bootstrap ulang sebelum
  tanggal itu (tugas Stage 4, `04-provider-research.md` R7).
- Monetisasi mengubah batas lisensi (MangaBaka non-komersial, TMDB, MAL, Kitsu
  §1.3, AniList >$150/bln) — **mitigasi**: arsitektur monetisasi-netral; titik
  keputusan dicatat di `03-ecosystem-architecture.md` §14 butir 4; TVmaze
  didahulukan karena tahan terhadap perubahan monetisasi.

## Related
- ADR-001: Domain anime/drama terpisah dari manga
- `03-ecosystem-architecture.md` §6.2, §6.3, §7.3
- `04-provider-research.md` (seluruhnya)
- `security-privacy-review.md` §7.3–§7.4
