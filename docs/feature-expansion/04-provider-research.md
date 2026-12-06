# 04 — Provider Research (Riset Provider & Kepatuhan)

**Proyek:** BacaBareng (`Cukurikik/BacaBareng`) — 30-Feature Expansion & Anime/Drama Ecosystem
**Tahap:** Stage 0/1 — riset saja (TASK_1 Stage 4; TASK_2 Stage 1, exit criteria: provider matrix + risk register + accepted/rejected list)
**Penulis:** Agent 09 — Provider/API Research & Compliance
**Tanggal riset:** 2026-12-06 (semua pengecekan dilakukan hari ini, WIB; jam UTC dicatat bila bersumber dari crawl)
**Verifikasi Stage 1:** 2026-12-06 (verifikasi ulang + pelengkapan oleh Agent 09 yang sama; semua halaman resmi di-fetch ulang hari ini — lihat §19. Fakta yang berubah/kedaluwarsa ditandai **"Koreksi Stage 1:"**; fakta yang bertahan ditandai **"Terverifikasi ulang Stage 1"**.)
**Keputusan owner yang mengikat (2026-12-06 21:26 WIB):** SEC-01 (CLIENT_SECRET hardcoded di Bangumi/Hikka/Kitsu/ShikimoriApi) **DIBIARKAN** ("biarin saja hardcode itu") — dokumen ini TIDAK mengerjakan SEC-01; temuan SEC-01 dicatat sebagai kondisi yang dibiarkan atas perintah owner, bukan sebagai pekerjaan terbuka. mal-lookup tetap REJECTED.
**Baseline repo:** `~/workspace/BacaBareng/`, branch lokal `main` di `0c8c9c8126` (isi sama persis dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98`)
**Status dokumen:** Riset. BUKAN implementasi. Tidak ada konektor/adapter dibuat, tidak ada API key dibuat, tidak ada secret disimpan, tidak ada kode produksi diubah, tidak ada commit/push.

## 0. Cara membaca dokumen ini

- **Setiap klaim punya URL sumber + tanggal cek.** Bila docs resmi tidak ditemukan atau fetch gagal, tertulis **"tidak terverifikasi"** — tidak dikarang.
- **Klasifikasi** mengikuti TASK_2 Stage 1: `approved` / `needs credentials` / `unsupported` / `restricted` / `rejected`.
- **"Gratis" tidak berarti "tanpa batas".** Semua angka limit dikutip dari docs resmi; angka dari blog pihak ketiga ditandai sebagai tidak resmi.
- **Gambar/poster:** tidak ada satu pun provider di bawah ini yang melisensikan ulang gambar sampul milik pemegang hak cipta. Ketentuan gambar dicatat apa adanya; keputusan tampilkan/hotlink/cache diputuskan Agent 11.
- **Nama provider dalam dokumen ini adalah merek pihak ketiga**, bukan milik BacaBareng. Aturan penamaan AniList (§1.1) berlaku bila nama itu dipakai di judul aplikasi.
- **Nilai client ID / secret TIDAK ditulis di dokumen ini.** Repo saat ini menanam client ID OAuth upstream Mihon di kode tracker (lihat §8); itu temuan kepatuhan untuk Agent 11, bukan sesuatu yang disalin ke sini.

### 0.1 Skill yang dibaca sebelum riset

| Skill / dokumen | Isi yang dipakai |
|---|---|
| `~/workspace/user/files/TASK_1.md` Stage 4 | Daftar provider + 13 butir verifikasi per provider |
| `~/workspace/user/files/TASK_2.md` §1 guardrail 6–8, §5 Agent 09, Stage 1 exit criteria | Official/authorized APIs only; jangan scrape provider yang melarang scraping; jangan hardcode secret; klasifikasi approved/needs credentials/unsupported/restricted/rejected |
| `~/workspace/BacaBareng/AGENTS.md` | Jangan buka PR; jangan bicara atas nama user ke maintainer |
| `~/workspace/BacaBareng/docs/DECISIONS.md` #11, #19 | Tidak ada secret/API key di kode atau APK; sumber bawaan 9 sumber; anime/drama hanya katalog+detail+daftar episode, tanpa pemutar video |
| `~/workspace/BacaBareng/docs/SKILLS-FEATURE-EXPANSION.md` §2.3, §3 (Agent 09), §5, §6 | TMDB satu-satunya skill provider resmi; gap skill AniList/Kitsu/Shikimori/Bangumi/TVmaze/MangaBaka; peringatan mal-lookup |
| `skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-tmdb/SKILL.md` (dibaca penuh, 100 baris) | TMDB CLI Python, butuh `TMDB_API_KEY`, limit free tier menurut skill **40 req / 10 detik** — angka ini **KADALUWARSA** (docs resmi TMDB saat ini: limit lama 40 req/10 dtk dinonaktifkan 2019-12-16, batas atas ~40 req/detik; lihat §7.2). Skill ini CLI agen, BUKAN library Android — adaptasi ke adapter butuh `custom_connector_setup`, jangan panggil script Python dari aplikasi |
| `skills-all/openclaw-easy/learned/api-design/SKILL.md` (dibaca penuh, 523 baris) | Pola REST: pagination, `429` + `Retry-After`, envelope error, versioning — dipakai sebagai checklist desain adapter Stage 4 |
| `skills-all/openclaw-easy/learned/api-security/SKILL.md` (dibaca penuh, 449 baris) | OAuth2/JWT, validasi input, rate limiting, OWASP API Top 10 — dipakai sebagai checklist keamanan adapter Stage 4 |
| `skills-all/openclaw-easy/learned/legal/SKILL.md` (dibaca penuh, 97 baris) | Kerangka IRAC + matriks risiko — dipakai untuk klasifikasi; ini informasi legal, BUKAN nasihat hukum |
| `skills-all/openclaw-easy/learned/anime/SKILL.md` (dibaca penuh, 92 baris) | Jikan v4, tanpa auth, limit 3 req/detik, 60 req/menit — riset agen saja, bukan adapter aplikasi |
| `skills-all/openclaw-easy/learned/mal-lookup/SKILL.md` (dibaca penuh, 47 baris) | Lihat §9 — REJECTED |
| `/opt/muse/skills/custom-connector-setup/SKILL.md` (dibaca penuh) | Cara membangun konektor resmi nanti (Stage 4): cari konektor existing dulu, baca docs resmi auth, `credentials.request_api_access`, credential di connection `custom.<provider>`, jangan simpan secret di file |

### 0.2 Matriks singkat (baca ini dulu)

| # | Provider | Cakupan | Status | Alasan satu baris |
|---|---|---|---|---|
| 1 | **AniList** (GraphQL) | Anime + manga | **restricted** | ToS resmi melarang pemakaian di layanan list/tracker anime-manga pesaing — dan BacaBareng adalah layanan itu. Butuh izin tertulis / klarifikasi Agent 11 sebelum pemakaian baru apa pun. **Stage 1:** larangan + tidak adanya kalimat otorisasi terverifikasi ulang langsung dari halaman resmi (lihat §1.1); rincian auth kini terverifikasi dari halaman auth resmi, bukan arsip |
| 2 | **MyAnimeList** (REST v2, resmi) | Anime + manga | **needs credentials** | API resmi + OAuth2 + Client ID wajib; aplikasi komersial butuh izin tertulis; Client ID dilarang dibagikan ke pihak ketiga (repo saat ini memakai ID upstream Mihon). **Stage 1:** umur token terverifikasi dari panduan auth resmi — tapi contoh respons docs bertentangan dengan tabelnya (lihat §2) |
| 3 | **Jikan v4** (komunitas, tidak resmi) | Anime + manga (data MAL) | **restricted** | Scraping MAL, read-only, tanpa auth; tidak ada jaminan reliabilitas; hanya fallback metadata, tidak pernah untuk tracking. **Stage 1:** halaman docs gagal render (Redocly), angka limit dikonfirmasi dari indeks resmi docs (lihat §3) |
| 4 | **mal-lookup** (endpoint internal MAL) | Anime + manga | **rejected** | Mem-bypass API resmi via endpoint internal MAL tanpa otorisasi — melanggar guardrail TASK_2 dan perjanjian MAL. Jangan dipakai; butuh persetujuan Agent 11 (yang hampir pasti menolak) |
| 5 | **Kitsu** (JSON:API) | Anime + manga | **needs credentials** | Baca katalog tanpa kunci; tracking butuh OAuth2; limit & lisensi data TIDAK dipublikasikan resmi — jangan asumsikan bebas. **Stage 1:** Apiary MASIH 502 (percobaan ke-4); mirror resmi terverifikasi; **Terms §1.3 melarang commercial use / derivative works tanpa izin tertulis** (baru terverifikasi); GraphQL repo TIDAK terdokumentasi resmi (lihat §4) |
| 6 | **Shikimori** (REST v2 + GraphQL) | Anime + manga (+ranobe) | **needs credentials** | OAuth2 + User-Agent wajib berisi nama aplikasi OAuth (IP bisa di-ban); komunitas berbahasa Rusia; ketentuan komersial tidak terverifikasi. **Stage 1:** umur token terverifikasi — access 1 hari (lihat §5) |
| 7 | **Bangumi** (REST v0 + legacy) | Anime + manga + buku + musik + game | **needs credentials** | OAuth2 + User-Agent wajib; limit angka TIDAK dipublikasikan resmi; komunitas berbahasa Mandarin. **Stage 1:** umur token terverifikasi — access 7 hari, code 60 detik, scope belum diimplementasikan (lihat §6) |
| 8 | **MangaBaka** (REST v1/v2) | Manga/manhwa/manhua saja | **approved** (katalog manga) / **needs credentials** (sinkronisasi library) | Docs developer resmi lengkap; data orisinal CC BY-NC-SA 4.0 (non-komersial); data pihak ketiga ikut ToS masing-masing provider. **Stage 1:** OAuth reference terverifikasi — PKCE S256 wajib, access 7 hari, refresh 365 hari; cursor expiry 2026-12-26 dikonfirmasi ulang (lihat §9) |
| 9 | **TMDB** (REST v3) | Film + TV (drama) | **needs credentials** | Kunci API gratis untuk non-komersial + atribusi wajib; komersial butuh perjanjian tertulis; cache maks. 6 bulan; anime hanya sebagai kategori TV. **Stage 1:** API Terms of Use dibaca penuh — **dilarang memakai konten TMDB untuk melatih ML/AI** (baru; relevan untuk F01/F17/F27) |
| 10 | **TVmaze** (REST) | TV (drama) | **approved** | Tanpa auth, tanpa kunci, tanpa signup; lisensi CC BY-SA 4.0; limit 20 req/10 dtk; tanpa tracking pengguna di tier gratis (butuh Premium berbayar). **Stage 1:** seluruh halaman docs dibaca ulang penuh — semua klaim Stage 0 bertahan, tanpa perubahan |

**Accepted (boleh dipakai Stage 4):** TVmaze, MangaBaka (katalog manga), TMDB (dengan kunci owner), Kitsu/Shikimori/Bangumi/MAL (dengan kredensial BacaBareng sendiri — lihat §13).
**Restricted (pakai hanya dengan syarat):** AniList, Jikan.
**Rejected:** mal-lookup.

---

## 1. AniList — GraphQL

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://docs.anilist.co/` (GraphQL guide, auth, rate limiting, terms of use, GraphiQL di `https://anilist.co/graphiql`) | docs.anilist.co — dicek 2026-12-06 |
| Endpoint | `POST https://graphql.anilist.co`, body `{query, variables}`. GraphQL saja, tanpa REST fallback | docs.anilist.co/guide/graphql + arsip referensi anilist-mcp-server — dicek 2026-12-06 |
| Auth | Baca publik: **tanpa auth, tanpa kunci**. Tulis/baca list pengguna: **OAuth2 Authorization Code grant atau Implicit grant**. **Terverifikasi ulang Stage 1 langsung dari halaman auth resmi** (`https://docs.anilist.co/guide/auth`, dibaca penuh 2026-12-06): **"Scopes are not supported. Access tokens provide (almost) full access to a user's data."** — tanpa scope; **"AniList access tokens are long-lived. They will remain valid for 1 year from the time they are issued."** — token ~1 tahun; **"Refresh tokens are not currently supported. Once a token expires, you will need to re-authenticate your users."** — tanpa refresh token; **PKCE tidak disebut di halaman auth resmi → tidak ada dukungan PKCE yang dinyatakan**. Buat aplikasi butuh nama + redirect URL (custom URI scheme didukung; ada alur auth pin `https://anilist.co/api/v2/oauth/pin`); aplikasi yang dibuat **tidak bisa dihapus**. Authorize: `https://anilist.co/api/v2/oauth/authorize`; token: `https://anilist.co/api/v2/oauth/token`; header `Authorization: Bearer <token>`. **Celah verifikasi §16 Stage 0 untuk auth AniList kini TERTUTUP** — tidak lagi mengandalkan arsip | docs.anilist.co/guide/auth — dibaca langsung penuh 2026-12-06 |
| Rate limit | **90 req/menit (normal), saat ini DEGRADED 30 req/menit.** Banner docs: *"The API is currently in a degraded state and is limited to 30 requests per minute. This is a temporary measure until the API is fully restored."* Header `X-RateLimit-Limit` / `X-RateLimit-Remaining` / `X-RateLimit-Reset`; pelanggaran → HTTP `429` + `Retry-After` + timeout 1 menit. Ada burst limiter terpisah. **Permintaan kenaikan limit saat ini TIDAK diterima** ("We are not currently accepting requests for increased rate limits"). **Terverifikasi ulang Stage 1** (`https://docs.anilist.co/guide/rate-limiting`, dibaca penuh 2026-12-06): banner degraded 30/menit **MASIH tampil**; semua angka dan header sama persis dengan Stage 0 — tidak ada perubahan | https://docs.anilist.co/guide/rate-limiting — dibaca ulang penuh 2026-12-06 |
| Field data | `Media`: judul romaji/English/native, `format`, `status`, `episodes`, `chapters`, `volumes`, `genres`, `tags`, `studios`, `staff`, `characters`, `score`/`averageScore`, `popularity`, `coverImage`, `bannerImage`, `relations`, `recommendations`, `idMal` (tautan ke MAL ID), `AiringSchedule` (`airingAt`, `episode`, `timeUntilAiring`). `MediaList`: `progress`, `progressVolumes`, `status`, `score`. `Page(page, perPage)` maks. 50 per halaman | docs.anilist.co (schema GraphQL) — dicek 2026-12-06 |
| Search | `Media(search: $search, type: ANIME/MANGA, isAdult: false)`, filter musim/tahun/genre/status/format; pagination `Page` | docs.anilist.co — dicek 2026-12-06 |
| Cakupan | Anime + manga. **Tidak ada drama live-action.** | docs.anilist.co — dicek 2026-12-06 |
| Episode/season | Jumlah episode + jadwal tayang per episode (`AiringSchedule`, timestamp pasti). **Tidak ada daftar episode per musim dengan sinopsis per episode** setara TVmaze/TMDB — episode dimodelkan sebagai angka progres + jadwal tayang, bukan katalog episode | docs.anilist.co (schema) — dicek 2026-12-06 |
| Gambar | `coverImage` (large/medium) + `bannerImage`, di-host CDN AniList. **Ketentuan lisensi/redistribusi gambar tidak dinyatakan di docs API yang diverifikasi → tidak terverifikasi.** Praktik umum adalah hotlink URL cover; bukan izin tertulis | docs.anilist.co — dicek 2026-12-06 |
| Komersial | Gratis untuk non-komersial. **Aplikasi/layanan komersial dengan pendapatan < $150/bulan: gratis, tanpa izin tertulis. > $150/bulan: wajib lisensi komersial** (email `contact@anilist.co`) | https://docs.anilist.co/guide/terms-of-use — dibaca langsung 2026-12-06 |
| Caching | **DILARANG memakai API sebagai layanan backup/penyimpanan data.** Hoarding/pengumpulan massal dilarang. **Tidak ada TTL cache resmi yang dipublikasikan → tidak terverifikasi.** Implikasi: cache hanya jangka pendek untuk tampilan; jangan membangun salinan katalog lokal permanen dari AniList | https://docs.anilist.co/guide/terms-of-use — dibaca langsung 2026-12-06 |
| Atribusi | Tidak ada keharusan atribusi data yang dinyatakan di ToS API. **Naming guidelines:** bila "AniList"/"AniChart" dipakai di judul/nama aplikasi, wajib tambahkan "UNOFFICIAL" atau "for AniList"/"for AniChart"; nama "AniList" saja dilarang | https://docs.anilist.co/guide/terms-of-use — dibaca langsung 2026-12-06 |
| Pemeliharaan | Backend closed source; **tidak ada changelog/release note resmi untuk schema GraphQL**. Docs site kadang mencerminkan perubahan. API dalam keadaan degraded (30/menit) sejak setidaknya Juli 2026 — durasi "sementara" tidak dinyatakan | docs.anilist.co + arsip referensi — dicek 2026-12-06 |
| **Klasifikasi** | **restricted** | Lihat §1.1 |

### 1.1 Peringatan keras — larangan layanan tracker pesaing (alasan status restricted)

ToS resmi AniList (dibaca langsung 2026-12-06, `https://docs.anilist.co/guide/terms-of-use`) butir 5:

> "Use of the AniList API within competing, non-complementary services of the same nature is prohibited. This includes, but is not limited to, anime and manga list or tracker services. The restriction applies to all data provided through the API, including both user data and media data."

Update ToS 2026-08-18 memperluas larangan ini dari data pengguna saja menjadi **semua data** (pengguna + media). BacaBareng adalah aplikasi pustaka manga dengan tracking (dan ekspansi ini menambah anime tracking — F12/F14/F15) — yaitu persis kategori "anime and manga list or tracker services" yang dilarang.

**Konsekuensi untuk Stage 4:**

1. **Jangan membangun adapter katalog/tracking AniList baru** (F11/F12/F13/F17) sebelum Agent 11 + owner memutuskan jalur hukumnya.
2. **Tracker AniList yang SUDAH ADA di repo** (warisan upstream Mihon, lihat §8) adalah fakta yang sudah berjalan, bukan persetujuan untuk memperluas pemakaian. Perluasan apa pun (mis. memakai AniList sebagai sumber katalog F11, atau menyimpan data AniList secara massal) adalah keputusan baru yang butuh review Agent 11.
3. **Jalur yang mungkin (bukan janji):** kutipan lama ToS menyebut layanan pesaing "may be authorized on request if they provide significant sustained integration/syncing with the AniList API and AniList user accounts" — kalimat ini **Terverifikasi ulang Stage 1: TIDAK ADA di halaman ToS resmi saat ini**. Halaman `https://docs.anilist.co/guide/terms-of-use` dibaca langsung **penuh (34 baris) pada 2026-12-06 14:10 UTC** dan tidak memuat kalimat itu di bagian mana pun; butir 5 berbunyi persis seperti dikutip di atas. Kalimat otorisasi itu hanya muncul di **mirror lama** docs (mis. `7cf187a5.apiv2-graphql-docs.pages.dev/guide/terms-of-use`) dan kutipan pihak ketiga yang menyalin ToS lama. **Koreksi Stage 1:** tanggal update "2026-08-18" **tidak tampil di halaman resmi itu sendiri** (halaman tidak mencantumkan tanggal pembaruan) — tanggal itu dikuatkan oleh arsip referensi `anilist-mcp-server/docs/api-references.md` yang mengutip commit `b6177f5` repo `AniList/docs`: *"The 2026-08-18 terms-of-use update extended the ban on use in competing list/tracker services to all data (user and media) and dropped the [authorization-on-request sentence]"*. Kesimpulan tidak berubah: **jangan mengandalkan jalur otorisasi atas permintaan — tidak ada jalurnya di ToS yang berlaku**. Bila owner mau, Agent 11/owner yang menghubungi `contact@anilist.co` — agen dilarang menghubungi provider (TASK_2 guardrail 15).
4. Jangan memakai AniList sebagai **backup/penyimpanan** data pengguna dan jangan melakukan **hoarding** (mis. mengunduh seluruh katalog untuk seed lokal).

---

## 2. MyAnimeList — REST v2 (API resmi)

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://myanimelist.net/apiconfig/references/api/v2` (spesifikasi OpenAPI 3 yang disematkan; masih berlabel **beta**) | myanimelist.net — dibaca langsung 2026-12-06 (crawl 2026-06-21) |
| Perjanjian | `https://myanimelist.net/static/apiagreement.html` — **API License and Developer Agreement, terakhir diubah 2019-08-08**, kontrak mengikat dengan MyAnimeList Co., Ltd. | myanimelist.net — dibaca langsung 2026-12-06 (crawl 2026-06-20) |
| Endpoint | `https://api.myanimelist.net/v2` | docs resmi — dicek 2026-12-06 |
| Auth | Dua mode: (a) **baca publik: header `X-MAL-CLIENT-ID`** dengan Client ID aplikasi (tanpa OAuth); (b) **data/aksi pengguna: OAuth2 Authorization Code + PKCE, hanya metode `plain` yang didukung** (panduan auth resmi: *"Currently, only the `plain` method is supported"*; `code_verifier`/`code_challenge` 43–128 karakter, wajib unik per permintaan), scope `write:users` (satu-satunya scope di referensi API v2), `Authorization: Bearer`. Authorize `https://myanimelist.net/v1/oauth2/authorize`, token `https://myanimelist.net/v1/oauth2/token` (juga untuk refresh). Autentikasi klien saat tukar code ada dua skema: HTTP Basic (`client_id` sebagai username, `client_secret` sebagai password) atau kredensial di body. Parameter `state` RECOMMENDED dan **"The client should verify the `state`"** (panduan resmi). **Tidak ada CORS** — fetch dari browser gagal (preflight 405); dari aplikasi Android native tidak masalah. **Terverifikasi ulang Stage 1** dari panduan auth + referensi API v2 resmi (dibaca penuh 2026-12-06) | docs resmi + panduan auth MAL — dibaca ulang penuh 2026-12-06 |
| Token lifetime | **Terverifikasi ulang Stage 1 dari panduan auth resmi** (`https://myanimelist.net/apiconfig/references/authorization`, dibaca penuh 2026-12-06): tabel Overview menyatakan **Access Token lifetime: One hour; Refresh Token lifetime: One month**; `client_id` 32 byte, `client_secret` 64 byte. **Koreksi Stage 1 — docs resmi bertentangan dengan dirinya sendiri:** contoh respons token di halaman yang sama menampilkan `"expires_in" : 2415600` (= 28 hari), dan bagian refresh menyatakan *"The expiration date of the new token you receive is one month from when you receive it."* Perilaku teramati pihak ketiga (2026-07-05) `expires_in=2678400` (31 hari) konsisten dengan contoh docs, bukan dengan tabel "One hour". **Jangan mengandalkan salah satu angka tanpa tes empiris Stage 4** — adapter harus membaca `expires_in` dari respons dan mem-refresh pada 401 `invalid_token`, bukan mengasumsikan 1 jam. Refresh token lama masih bisa dipakai sampai kedaluwarsa, tapi begitu token baru diterbitkan, token lama dicabut otomatis | docs resmi auth — dibaca langsung penuh 2026-12-06 |
| Rate limit | **TIDAK dipublikasikan di docs resmi.** Docs hanya menyebut `403 Forbidden` = "DoS detected etc." Angka yang beredar (1000 req/jam; ≤1 req/detik) berasal dari komunitas/blog — **tidak terverifikasi resmi, jangan dijadikan SLA**. **Terverifikasi ulang Stage 1:** referensi API v2 (`https://myanimelist.net/apiconfig/references/api/v2`, dibaca penuh 2026-12-06) tetap tidak memuat angka limit apa pun; tabel status hanya mencantumkan 403 "DoS detected etc.". Praktik aman: cache agresif + backoff pada 429/403 | docs resmi — dibaca ulang penuh 2026-12-06 |
| Field data | `fields=` memilih field (default tidak semua dikembalikan): `id`, `title`, `main_picture`, `alternative_titles`, `start_date`, `end_date`, `synopsis`, `mean`, `rank`, `popularity`, `num_list_users`, `num_scoring_users`, `nsfw`, `genres`, `studios`, `num_episodes`, `start_season`, `broadcast`, `source`, `average_episode_duration`, `rating`, `pictures`, `background`, `related_anime`, `related_manga`, `recommendations`, `my_list_status{...}`, `statistics`. Manga: `num_volumes`, `num_chapters`, `authors{...}` | docs resmi — dicek 2026-12-06 |
| Search | `GET /v2/anime?q=&limit=&offset=&fields=` (limit maks. 100); `GET /v2/manga?q=` sama; `GET /v2/anime/ranking?ranking_type=` (maks. 500); `GET /v2/anime/season/{year}/{season}` (winter/spring/summer/fall, maks. 500); `GET /v2/anime/suggestions` (OAuth saja, maks. 100) | docs resmi — dicek 2026-12-06 |
| Cakupan | Anime + manga (termasuk manhwa/manhua/doujin/novel di ranking manga). **Tidak ada drama live-action.** | docs resmi — dicek 2026-12-06 |
| Episode/season | Hanya **jumlah episode** (`num_episodes`) + musim tayang + `broadcast` (hari/jam). **Tidak ada daftar episode per episode, tanggal tayang per episode, atau nomor episode spesial.** Untuk F14 (episode tracking) MAL hanya memberi angka progres, bukan katalog episode | docs resmi — dicek 2026-12-06 |
| Gambar | `main_picture` + `pictures` (URL gambar MAL). **MAL tidak melisensikan poster/sampul** — gambar umumnya milik pemegang hak cipta / kiriman pengguna; staf MAL menyatakan MAL tidak punya perjanjian distribusi gambar dengan penerbit. **Ketentuan pemakaian gambar di luar MAL → tidak terverifikasi / berisiko; putuskan di Agent 11** | Perjanjian MAL + jawaban staf MAL di forum (2026) — dicek 2026-12-06 |
| Komersial | **Aplikasi komersial butuh otorisasi tertulis MAL sebelum menghasilkan uang** (perjanjian §3(a)(xiv): dilarang "generate, charge or earn any fees, profits, revenues…" melalui aplikasi komersial tanpa otorisasi tertulis dari Customer Support Form). Definisi komersial luas: termasuk donasi crowdfunding dengan kuota bulanan. Non-komersial mencakup aplikasi gratis/open source/komunitas; iklan PPC/PPV kecil diizinkan bila tidak mengganggu UX | https://myanimelist.net/static/apiagreement.html §1(h)(i), §3(a)(xiv) — dibaca langsung 2026-12-06 |
| Caching | Tidak ada TTL cache resmi yang dipublikasikan → **tidak terverifikasi**. Perjanjian §3(c): **dilarang menyimpan/memproses data pribadi pengguna MAL di sisi server**; sisi klien hanya selama wajar untuk fungsi aplikasi. Bila konten MAL dihapus/ditangguhkan, wajib dihapus/diubah **dalam 24 jam** setelah permintaan (§3(e)) | Perjanjian MAL §3(c), §3(e) — dibaca langsung 2026-12-06 |
| Atribusi | Boleh memakai Company Marks **hanya untuk mengatribusikan MAL sebagai sumber** (mis. "authorized by MyAnimeList"); dilarang meniru UX MAL atau menimbulkan kebingungan seolah aplikasi adalah produk MAL (§3(a)(ix),(xi),(xiii)) | Perjanjian MAL §3(a) — dibaca langsung 2026-12-06 |
| Pemeliharaan | API v2 masih **beta** sejak ~2019. v1 sudah dimatikan. Tidak ada SLA. | docs resmi — dicek 2026-12-06 |
| **Klasifikasi** | **needs credentials** | Lihat §2.1 |

### 2.1 Yang wajib diperhatikan sebelum Stage 4 menyentuh MAL

1. **Client ID adalah "security key" — dilarang dibagikan ke pihak ketiga** (perjanjian §2(a): *"You may not share your Client ID with any third party, must keep your Client ID and all log-in information secure… Your Client ID may be revoked at any time"*). **Repo saat ini menanam Client ID upstream Mihon di `MyAnimeListApi.kt`** — itu ID milik pihak lain yang dipakai bersama. Stage 4 WAJIB mendaftarkan aplikasi BacaBareng sendiri di `myanimelist.net/apiconfig` dan menyimpan Client ID + Client Secret lewat secure storage / BuildConfig secret, bukan hardcode (DECISIONS.md #11, TASK_2 guardrail 8).
2. **Wajib memberitahu MAL saat rilis + saat upgrade besar**, dan MAL berhak me-review aplikasi dan menolaknya (§4(b)). Ini kewajiban owner, bukan agen.
3. **Jangan mengubah data MAL** (judul/sinopsis/dll.) tanpa otorisasi tertulis (§3(a)(xii)).
4. **Jangan integrasikan MAL dengan software/layanan yang tidak diotorisasi tertulis** (§3(a)(vii)) — relevan untuk F30 (multi-provider availability) bila menampilkan data MAL berdampingan.
5. **Login wajib lewat framework OAuth MAL** (§3(d)) — jangan membuat form login MAL sendiri / jangan meminta password pengguna MAL.

---

## 3. Jikan v4 — API komunitas (tidak resmi) untuk data MAL

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://docs.api.jikan.moe/` (OpenAPI 3.0, 100 endpoint). Situs `https://jikan.moe/`. **Koreksi Stage 1:** halaman docs **gagal render saat di-fetch 2026-12-06** (aplikasi Redocly menampilkan "Something went wrong... Please check the console") — isi docs di bawah dikonfirmasi dari **indeks resmi halaman docs itu sendiri** (crawl docs.api.jikan.moe, 5 hari lalu) yang memuat teks lengkap bagian Rate Limiting dan caching; bukan dari blog pihak ketiga | docs.api.jikan.moe — fetch gagal render 2026-12-06; isi dikonfirmasi dari indeks resmi docs |
| Sifat | **"Jikan is an Unofficial MyAnimeList API. It scrapes the website to satisfy the need for a complete API — which MyAnimeList lacks."** Tidak berafiliasi dengan MAL. Open source (MIT, `jikan-me/jikan-rest`) | docs.api.jikan.moe — dicek 2026-12-06 |
| Endpoint | `https://api.jikan.moe/v4` | docs resmi Jikan — dicek 2026-12-06 |
| Auth | **Tanpa auth. Read-only GET saja. Tidak ada endpoint terautentikasi — tidak bisa update list MAL pengguna** | docs.api.jikan.moe — dicek 2026-12-06 |
| Rate limit | **3 req/detik, 60 req/menit**, harian unlimited. Pelanggaran → `429`. Masih mungkin di-rate-limit oleh MAL di sisi server Jikan. **Terverifikasi ulang Stage 1** (indeks resmi docs.api.jikan.moe): tabel *"Daily: Unlimited; Per Minute: 60 requests; Per Second: 3 requests. Note: It's still possible to get rate limited from MyAnimeList.net instead."* | docs resmi Jikan (via indeks resmi) — dicek ulang 2026-12-06 |
| Field data | Anime/manga lengkap (skor, ranking, musim, karakter, staf, review, rekomendasi, trailer), `/v4/top/anime`, `/v4/seasons/now`, `/v4/seasons/{year}/{season}`, `/v4/anime/{id}/recommendations`, `/v4/users/{username}/animelist` (list publik) | docs.api.jikan.moe — dicek 2026-12-06 |
| Search | `GET /v4/anime?q=&limit=&sfw` dan setara manga; filter genre/tahun/status | docs.api.jikan.moe — dicek 2026-12-06 |
| Cakupan | Anime + manga (data MAL). Tidak ada drama | docs.api.jikan.moe — dicek 2026-12-06 |
| Episode/season | Jumlah episode + data musim; **tidak ada katalog episode per episode dengan tanggal tayang** | docs.api.jikan.moe — dicek 2026-12-06 |
| Gambar | URL gambar dari MAL (lihat §2 gambar — ketentuan sama, tidak terverifikasi) | — |
| Komersial | **Tidak ada ketentuan komersial yang dipublikasikan → tidak terverifikasi.** Jikan didanai patron (Patreon). Karena datanya hasil scraping MAL, status komersialnya mengikuti ToS MAL — dan perjanjian MAL melarang circumventing mekanisme proteksi (§3(a)(iv)) | docs.api.jikan.moe + perjanjian MAL — dicek 2026-12-06 |
| Caching | **Semua respons di-cache Jikan selama 24 jam** (server-side). Klien tetap harus cache sendiri karena limit ketat. **Terverifikasi ulang Stage 1** (indeks resmi docs: *"All requests are cached for 24 hours."*) | docs.api.jikan.moe — dicek ulang 2026-12-06 |
| Atribusi | Tidak ada keharusan atribusi yang dipublikasikan → tidak terverifikasi | docs.api.jikan.moe — dicek 2026-12-06 |
| Pemeliharaan | **Risiko reliabilitas nyata:** pengujian pihak ketiga 2026-10-24 melaporkan `api.jikan.moe` tidak dapat dijangkau dari dua jaringan berbeda (situs + docs tetap hidup). Layanan komunitas gratis, tanpa SLA, bergantung pada struktur situs MAL | dev.to (pengujian 2026-10-24) — dicek 2026-12-06 |
| **Klasifikasi** | **restricted** | Lihat §3.1 |

### 3.1 Batasan pemakaian Jikan

- **Hanya fallback metadata read-only** (mis. skor/ranking MAL untuk F10/F17) dan hanya bila Agent 11 menyetujui — bukan jalur utama.
- **Tidak pernah untuk tracking** (tidak bisa tulis; tidak ada auth) dan **tidak pernah sebagai satu-satunya sumber** katalog anime (F11) karena rapuh.
- Skill `anime` (openclaw-easy) memakai Jikan — itu **skill riset agen (CLI)**, bukan adapter aplikasi. Adapter aplikasi Jikan, bila diputuskan, dibangun via `custom_connector_setup` dari docs resmi Jikan.
- Bedakan tegas dari MAL resmi (§2): Jikan ≠ MAL. Jangan menulis "data dari MyAnimeList API" bila sumbernya Jikan.

---

## 4. Kitsu — JSON:API

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://kitsu.docs.apiary.io/` (API Blueprint); mirror Markdown `https://hummingbird-me.github.io/api-docs/`; OpenAPI 3.0.3 di `github.com/hummingbird-me/api-docs` (cabang `openapi3`, berkas `api/kitsu.yml`). **Koreksi Stage 1:** Apiary **MASIH gagal di-fetch 2026-12-06 (HTTP 502, percobaan ke-4 — Stage 0 sudah 3x; tidak dicoba lagi)**. Mirror berhasil di-fetch penuh 2026-12-06 (6.979 baris, spesifikasi OpenAPI yang di-render) dan menjadi sumber verifikasi Stage 1. **Catatan:** mirror menampilkan base path lama `https://kitsu.io/api/edge` — host kanonis saat ini adalah **`https://kitsu.app/api/edge`** (pindah domain kitsu.io → kitsu.app; host lama masih menjawab) | kitsu.docs.apiary.io — **fetch langsung GAGAL 2026-12-06 (HTTP 502, percobaan ke-4)**; mirror resmi terverifikasi penuh 2026-12-06 |
| Endpoint | `https://kitsu.app/api/edge` (dulu `kitsu.io/api/edge`; host lama masih menjawab, pakai yang baru). Format **JSON:API** (`data`/`attributes`/`relationships`) | kitsu.app/api/edge — dicek 2026-12-06 |
| Auth | **Baca publik: tanpa kunci.** Tulis/aksi pengguna (library, follow): **OAuth2**. **Terverifikasi ulang Stage 1 dari mirror resmi** (bagian Authentication + OAuth2, dibaca penuh 2026-12-06): yang didokumentasikan adalah **password grant** (`POST https://kitsu.io/api/oauth/token`, `grant_type=password`, username + password) dan **refresh_token grant**; contoh respons token: `expires_in: 2591963` (~30 hari, default), `scope: 'public'`, `token_type: 'bearer'`. Scope `read`/`write`/`admin` dinyatakan **"Not yet implemented"**. **Pendaftaran aplikasi "has not yet been implemented"** — docs menyatakan `client_id`/`client_secret` boleh dikosongkan atau memakai **pasangan default bersama yang diterbitkan di docs** (nilai TIDAK ditulis di dokumen ini, sesuai aturan). **Implikasi:** (1) password grant meminta password pengguna Kitsu — **tidak boleh dipakai aplikasi mobile** (minta password = anti-pola; pakai authorization code flow seperti yang dipakai repo saat ini, meski flow itu tidak terdokumentasikan di mirror); (2) tidak ada registrasi aplikasi OAuth Kitsu yang perlu owner lakukan — tidak ada yang bisa didaftarkan | docs Kitsu (mirror resmi) — dibaca penuh 2026-12-06 |
| Rate limit | **TIDAK dipublikasikan di docs resmi** (tidak ada angka limit, tidak ada header rate-limit). **Terverifikasi ulang Stage 1:** pencarian teks penuh di mirror resmi (6.979 baris) menghasilkan **0 kemunculan "rate limit"** — docs resmi memang tidak memuat angka apa pun. Angka "60 req/menit" yang beredar di agregator pihak ketiga (mis. findfreeapi) **tidak terverifikasi resmi, jangan dijadikan SLA**. Praktik: fair use, cache agresif, hormati 429. Pengujian pihak ketiga 2026-10-24: API Kitsu bekerja, limit "Not published" | docs Kitsu (mirror) + pengujian pihak ketiga 2026-10-24 — dicek ulang 2026-12-06 |
| Field data | `anime`/`manga`/`episodes`/`chapters`/`categories`/`characters`: `canonicalTitle`, `titles{en, en_jp, ja_jp}`, `synopsis`, `averageRating`, `popularityRank`, `ratingRank`, `episodeCount`/`chapterCount`, `status`, `startDate`/`endDate`, `posterImage`, `coverImage`, `ageRating` + `ageRatingGuide`, `subtype` (TV/movie/OVA/ONA/special/music), `youtubeVideoId` (trailer) | docs Kitsu — dicek 2026-12-06 |
| Search | `filter[text]=`, `filter[status]=`, `filter[year]=`, `filter[subtype]=`; `sort=`; `include=` (relasi); sparse fieldsets; pagination `page[limit]` (maks. **20**, default 10) + `page[offset]`; `links.next` | docs Kitsu — dicek 2026-12-06 |
| Cakupan | Anime + manga. **Tidak ada drama.** | docs Kitsu — dicek 2026-12-06 |
| Episode/season | Resource `/episodes` lengkap (nomor, judul, tanggal tayang, sinopsis, thumbnail) — **salah satu yang terbaik untuk F14** di antara provider anime. Tidak ada konsep "season" TV ala TMDB/TVmaze; episode per anime | docs Kitsu — dicek 2026-12-06 |
| Gambar | `posterImage` + `coverImage` (URL Kitsu). **Ketentuan lisensi/redistribusi gambar tidak dinyatakan di docs yang diverifikasi → tidak terverifikasi** | docs Kitsu — dicek 2026-12-06 |
| Komersial | **Koreksi Stage 1 — kini terverifikasi, dan membatasi:** Terms of Use situs (`https://kitsu.app/terms`, v1.0, 2016-12-01) §1.3, dikonfirmasi dari indeks resmi halaman itu (crawl 3 hari lalu; fetch langsung halaman gagal render karena JS-gated): *"You may not, under any circumstances, make commercial use of, copy, access or otherwise use Kitsu content available through the Kitsu Services … separate or apart from your use of Kitsu Services, whether to create a derivative work of all or any part of the Kitsu Content or otherwise"* — tanpa izin tertulis Kitsu. **Tidak ada lisensi data API terpisah yang dinyatakan.** Artinya: pemakaian data Kitsu di konteks komersial (termasuk bila BacaBareng kelak dimonetisasi) butuh izin tertulis; status komersial berubah dari "tidak terverifikasi" (Stage 0) menjadi **terbatas — butuh izin tertulis untuk komersial**. Baca katalog non-komersial untuk aplikasi gratis tetap dalam praktik yang didokumentasikan API-nya, tetapi keputusan komersial ada di tangan owner + Agent 11 | kitsu.app/terms §1.3 — dikonfirmasi dari indeks resmi 2026-12-06 |
| Caching | Tidak ada TTL resmi → **tidak terverifikasi**. Data anime berubah lambat, cache lokal wajar; jangan crawl seluruh katalog (page maks. 20 membuat hoarding mahal — dan dilarang secara umum) | docs Kitsu — dicek 2026-12-06 |
| Atribusi | Tidak ada keharusan atribusi API yang dinyatakan di docs → **tidak terverifikasi** (praktik wajar: tautkan kembali ke Kitsu) | docs Kitsu — dicek 2026-12-06 |
| Pemeliharaan | API aktif; domain pindah kitsu.io → kitsu.app. Tidak ada SLA. Ada peta lintas provider (anilist/mal/anidb/kitsu/thetvdb) di ekosistem Kitsu — berguna untuk F18 | docs Kitsu + arsip referensi — dicek 2026-12-06 |
| **Klasifikasi** | **needs credentials** (tracking) — baca katalog tanpa kunci | Lihat §4.1 |

### 4.1 Catatan khusus Kitsu untuk Stage 4

- **Repo saat ini memakai GraphQL Kitsu** (`https://kitsu.app/api/graphql`, Apollo, `KitsuApi.kt:50`) untuk search/detail/library manga — bukan JSON:API edge yang terdokumentasi. **Terverifikasi ulang Stage 1: GraphQL Kitsu TIDAK terdokumentasi di docs resmi.** Pencarian teks penuh di mirror resmi (6.979 baris) menghasilkan **0 kemunculan "graphql"**; satu-satunya permukaan API yang didokumentasikan adalah JSON:API edge. **Keputusan Stage 1 (rekomendasi Agent 09 untuk Agent 01/03 + koordinator): adapter Kitsu baru Stage 4 memakai JSON:API edge (`https://kitsu.app/api/edge`) yang terdokumentasi; GraphQL yang dipakai repo saat ini dipertahankan apa adanya (tidak diperluas) sampai ada keputusan migrasi — permukaan tak terdokumentasi bisa berubah tanpa pemberitahuan.**
- **Koreksi Stage 1 — nuansa Client ID Kitsu (penting untuk SEC-01):** Client ID di `KitsuApi.kt:263` **sama persis dengan pasangan default bersama yang diterbitkan di docs resmi Kitsu sendiri** (bagian App Registration: pendaftaran aplikasi belum diimplementasikan, jadi docs menerbitkan pasangan default untuk dipakai semua klien). Artinya Client ID Kitsu di repo **bukan bocoran ID upstream Mihon** — ia adalah nilai publik per docs. Yang tetap masuk SEC-01 adalah **Client Secret yang ditanam di kode** — dan atas **keputusan owner 2026-12-06 21:26 WIB ("biarin saja hardcode itu"), SEC-01 DIBIARKAN**: tidak ada rotasi/penghapusan yang dikerjakan dokumen ini. Catatan ini tidak mengubah status "needs credentials" — tracking Kitsu tetap butuh OAuth2 — tetapi mengoreksi asumsi Stage 0 bahwa semua Client ID tracker berasal dari upstream Mihon (untuk Kitsu, asalnya adalah docs publik Kitsu).
- Kitsu adalah satu-satunya provider anime di daftar ini yang memberi **resource episode lengkap + tanggal tayang** tanpa auth — kandidat kuat untuk F14 bila AniList/MAL tidak bisa dipakai.
- **Koreksi Stage 1:** "Daftarkan aplikasi OAuth Kitsu milik BacaBareng sendiri" **tidak bisa dilakukan** — pendaftaran aplikasi belum diimplementasikan Kitsu (lihat baris Auth §4). Yang bisa dilakukan Stage 4: memakai pasangan default per docs untuk authorization code flow (seperti repo saat ini), atau menunggu Kitsu membuka registrasi aplikasi. Jangan menulis aplikasi OAuth Kitsu sebagai gate owner di §13 — tidak ada gate yang bisa dilewati owner di sini.

---

## 5. Shikimori — REST v2 + GraphQL

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://shikimori.one/api/doc` (v2; v1/v2 dinyatakan **outdated**, GraphQL diutamakan). GraphQL: `https://shikimori.one/api/doc/graphql`. Host kanonis `shikimori.io`; `shikimori.one` alias transport yang melayani data identik | shikimori.one/api/doc — **dibaca langsung 2026-12-06** |
| Endpoint | `https://shikimori.one/api` (+ `/api/graphql`). **HTTPS saja** | docs resmi — dicek 2026-12-06 |
| Auth | **OAuth2 saja.** Metode auth lain deprecated dan dihapus setelah 2018-07-01. Panduan: `https://shikimori.one/oauth`. Scope antara lain `user_rates` (ubah list anime/manga). Baca publik umumnya tanpa auth. **Terverifikasi ulang Stage 1 dari panduan OAuth resmi** (dibaca penuh 2026-12-06): authorization code grant; **"Access Token is expired in 1 day"** — access token 1 hari; refresh mengembalikan access token + refresh token baru; **umur refresh token TIDAK dinyatakan di panduan → tidak terverifikasi**; header `User-Agent: APPLICATION_NAME` wajib juga pada panggilan OAuth (`/oauth/token`) | docs resmi + panduan OAuth — dibaca ulang penuh 2026-12-06 |
| Rate limit | **5 req/detik dan 90 req/menit** (bagian "Restrictions" di docs resmi, diverifikasi langsung) | docs resmi — dicek 2026-12-06 |
| Field data | Anime/manga/ranobe, karakter, orang, genre, klub, penerbit; `user_rates` v2: `status` (planned/watching/rewatching/completed/on_hold/dropped), `score`, `episodes`, `rewatches`, `volumes`, `chapters`; **poster anime/manga/karakter/orang BARU hanya tersedia lewat GraphQL** | docs resmi — dicek 2026-12-06 |
| Search | `GET /api/animes?search=&limit=&page=&order=&season=&status=&kind=` (limit maks. 50); `GET /api/mangas?search=`; GraphQL `animes(ids:, search:, ...)` | docs resmi — dicek 2026-12-06 |
| Cakupan | Anime + manga + ranobe. **Tidak ada drama.** Komunitas berbahasa Rusia; ID beraroma MAL (`id` MAL dicantumkan sebagai tautan eksternal) | docs resmi — dicek 2026-12-06 |
| Episode/season | Jumlah episode + status tayang; `episode_notifications` (POST, butuh token privat) untuk pemberitahuan rilis episode. **Tidak ada katalog episode per episode dengan sinopsis** | docs resmi — dicek 2026-12-06 |
| Gambar | Poster via GraphQL (baru) / REST (lama). **Ketentuan lisensi gambar → tidak terverifikasi** | docs resmi — dicek 2026-12-06 |
| Komersial | **Tidak ditemukan ketentuan komersial/lisensi data di docs API yang diverifikasi → tidak terverifikasi** | docs resmi — dicek 2026-12-06 |
| Caching | Tidak ada TTL resmi → **tidak terverifikasi** | docs resmi — dicek 2026-12-06 |
| Atribusi | Tidak ada keharusan atribusi yang dinyatakan di docs → tidak terverifikasi | docs resmi — dicek 2026-12-06 |
| Pemeliharaan | API aktif, v2 didokumentasikan lengkap; GraphQL adalah arah yang dianjurkan ("Prefer using graphql over v2/v1 when it is possible"). **"Please do not parse the main site. Fetch all necessary data via API."** | docs resmi — dicek 2026-12-06 |
| **Klasifikasi** | **needs credentials** | Lihat §5.1 |

### 5.1 Peringatan keras — User-Agent

Docs resmi bagian "Requirements" (dibaca langsung 2026-12-06):

> "Add your Oauth2 Application name to `User-Agent` requests header. Don't mimic a browser. Your IP address may be banned if you use API without properly set `User-Agent` header."

Repo sudah mengirim `User-Agent: Bacabareng v… (com.bacabareng.app)` di `ShikimoriInterceptor.kt:44` — tetapi **nama aplikasi OAuth yang didaftarkan harus cocok**; Stage 4 wajib memastikan UA berisi nama aplikasi OAuth BacaBareng yang terdaftar, bukan sekadar nama paket. Prioritas Shikimori untuk ekspansi **lebih rendah** daripada Kitsu/TMDB/TVmaze karena basis data Rusia-sentris dan ketentuan komersial yang tidak terverifikasi — ia tetap dipertahankan sebagai tracker yang sudah ada (F12), bukan sebagai sumber katalog utama (F11).

---

## 6. Bangumi — REST v0 + legacy

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | Repo docs resmi `https://github.com/bangumi/api` (README + `docs-raw/How-to-Auth.md`, `Search-API.md`, `user agent.md`; spesifikasi OpenAPI `open-api/v0.yaml` yang disinkron dari `bangumi/server`). Tidak ada situs docs terpisah — repo GitHub ini adalah docs-nya | github.com/bangumi/api — dibaca langsung 2026-12-06 |
| Endpoint | `https://api.bgm.tv` — **v0 (modern)** + **legacy** (`api.bgm.tv` tanpa `/v0`) | repo docs resmi — dicek 2026-12-06 |
| Auth | **OAuth2 Authorization Code grant** (v0 wajib untuk data pengguna + tulis). Authorize `https://bgm.tv/oauth/authorize`; token/refresh `https://bgm.tv/oauth/access_token`; status token `https://bgm.tv/oauth/token_status`. **Code berlaku 60 detik.** **v0 TIDAK mengizinkan token via query string — wajib header `Authorization: Bearer`.** Baca publik v0 umumnya tanpa token; legacy sebagian tanpa auth. **Terverifikasi ulang Stage 1 dari `docs-raw/How-to-Auth.md` resmi** (dibaca penuh 2026-12-06): contoh respons token `expires_in: 604800` (**access token 7 hari**), `scope: null` — **scope "belum diimplementasikan"** (tabel parameter authorize: scope "尚未实现"); refresh mengembalikan access + refresh token baru; `state` disediakan untuk cegah CSRF; `redirect_uri` harus sama persis di authorize dan token | repo docs resmi (`docs-raw/How-to-Auth.md`) — dibaca ulang penuh 2026-12-06 |
| Rate limit | **Angka TIDAK dipublikasikan di docs resmi → tidak terverifikasi.** Yang terverifikasi: server menegakkan rate limiting (`bangumi/server` `web/mw/rate-limit.go`, Redis-backed) + validasi User-Agent (`web/mw/ua/new.go`, memblokir UA default); HTTP `429` ada. Praktik komunitas: jeda ~200 ms antar request, konkurensi ≤6. **Jangan jadikan angka komunitas sebagai SLA.** Harga yang beredar di agregator pihak ketiga (oanor, €29,50/bulan) adalah **proxy berbayar pihak ketiga, BUKAN harga Bangumi** — jangan dikutip sebagai harga Bangumi | repo docs resmi + `bangumi/server` — dicek 2026-12-06 |
| Field data | `Subject`: `id`, `type` (1=buku, 2=anime, 3=musik, 4=game, 6=real-person), `name`, `name_cn`, `summary`, `date`, `platform`, `images`, `rating{score, total}`, `tags`, `infobox`, `total_episodes`; `Episode`: `id`, `type` (0=normal, 1=SP…), `sort` (nomor urut), `name`, `name_cn`, `duration`, `airdate`, `comment`; `Collection`: `type` (1=planned/2=completed/3=watching/4=on_hold/5=dropped), `rate`, `ep_status`, `comment` | repo docs resmi (OpenAPI v0) — dicek 2026-12-06 |
| Search | Legacy: `GET /search/subject/{keywords}?type=&responseGroup=&start=&max_results=` (maks. 25). v0: `POST /v0/search/subjects` (filter `tag`, `type`, `sort`) | repo docs resmi — dicek 2026-12-06 |
| Cakupan | Anime + manga + buku + musik + game + live-action (subject type 6). **Drama live-action tercakup sebagai subject (terutama Mandarin/Jepang), tapi bukan katalog drama khusus** — tidak ada filter negara drama ala TMDB | repo docs resmi — dicek 2026-12-06 |
| Episode/season | **Resource episode lengkap v0** (`/v0/episodes?subject_id=&limit=&offset=`, `airdate`, `sort`, tipe SP) + kalender mingguan legacy (`/calendar` — acara tayang per hari). Cocok untuk F13/F14/F21 | repo docs resmi — dicek 2026-12-06 |
| Gambar | `images{large, common, medium, small, grid}` (URL Bangumi). **Ketentuan lisensi gambar → tidak terverifikasi** | repo docs resmi — dicek 2026-12-06 |
| Komersial | **Tidak ditemukan ketentuan komersial/lisensi data di docs yang diverifikasi → tidak terverifikasi** | repo docs resmi — dicek 2026-12-06 |
| Caching | Tidak ada TTL resmi → **tidak terverifikasi** | repo docs resmi — dicek 2026-12-06 |
| Atribusi | Tidak ada keharusan atribusi yang dinyatakan → tidak terverifikasi | repo docs resmi — dicek 2026-12-06 |
| Pemeliharaan | Repo aktif (199 commit, 1265 star, terakhir 2026); OpenAPI v0 disinkron dari `bangumi/server`. **User-Agent wajib dan spesifik** (lihat §6.1) | github.com/bangumi/api — dicek 2026-12-06 |
| **Klasifikasi** | **needs credentials** | Lihat §6.1 |

### 6.1 Peringatan keras — User-Agent

Docs resmi (`docs-raw/user agent.md`, dibaca penuh 2026-12-06 — teks asli Mandarin):

> "非浏览器的 API 使用者请指定一个带有**开发者个人 ID **和**应用名称**的 User Agent。" — "Pengguna API non-browser wajib menentukan User-Agent yang memuat **ID personal developer** dan **nama aplikasi**."

> "如果你的应用需要进行分发（如安卓客户端，或者某个语言的 SDK Library），请附上**版本号**。" — bila aplikasi didistribusikan (mis. klien Android), lampirkan **nomor versi**.

> "如果你的应用是一个开源项目，请在 User Agent 附上项目主页。" — bila open source, lampirkan **homepage proyek**.

> "各种请求库的默认 UA 可能会被禁用。" — UA default library request **bisa diblokir**.

> "请不要使用类似于 `database`，`Bangumi/1.0`，`Bangumi/1.3.13.0` 的 User Agent。" — **"Jangan memakai User-Agent seperti `database`, `Bangumi/1.0`, `Bangumi/1.3.13.0`."**

**Koreksi Stage 1:** UA repo saat ini (`"Bacabareng v… (com.bacabareng.app)"`) memenuhi nama aplikasi + versi, tetapi **belum tentu memenuhi syarat "ID personal developer" dan "homepage proyek"** — Stage 4 wajib memastikan format UA Bangumi memuat keduanya (mis. `andika/BacaBareng/1.0.0 (Android) (https://github.com/Cukurikik/BacaBareng)` — format final diputuskan Stage 4, bukan dokumen ini), karena server memblokir UA default. Prioritas Bangumi untuk katalog **menengah**: data episode + kalender bagus, tetapi komunitas Mandarin-sentris, limit tidak dipublikasikan, dan ketentuan komersial tidak terverifikasi.

---

## 7. TMDB (The Movie Database) — REST v3

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://developer.themoviedb.org/docs` (Getting Started, diperbarui 2025-10-08) + referensi `https://developer.themoviedb.org/reference`. Pendaftaran kunci: `https://www.themoviedb.org/documentation/api` (Settings → API di akun) | developer.themoviedb.org — dibaca langsung 2026-12-06 |
| Endpoint | `https://api.themoviedb.org/3` | docs resmi — dicek 2026-12-06 |
| Auth | **Dua kredensial aplikasi, akses sama:** (a) **API Key v3** (32 karakter hex, `?api_key=`); (b) **API Read Access Token v4** (JWT panjang, header `Authorization: Bearer`) — **Bearer adalah metode yang direkomendasikan docs**. Akun TMDB wajib; setujui terms sebelum kunci diterbitkan. Fitur akun pengguna (list/favorit/rating/watchlist) butuh v4 + sesi pengguna | docs resmi — dicek 2026-12-06 |
| Rate limit | Halaman resmi `https://developer.themoviedb.org/docs/rate-limiting` (diperbarui 2025-10-20): *"As of December 16, 2019, we have disabled the original API rate limiting (40 requests every 10 seconds.) … we do still have some upper limits … They sit somewhere in the 40 requests per second range. This limit could change at any time so be respectful … and respect the `429`."* **Tidak ada kuota harian tetap; tidak ada SLA.** **Terverifikasi ulang Stage 1** (dibaca langsung penuh 2026-12-06, crawl 14:11 UTC): teks sama persis dengan Stage 0, tanpa perubahan. **Koreksi terhadap skill TMDB (tetap berlaku):** skill menulis limit "40 requests per 10 seconds (free tier)" — itu limit lama yang **dinonaktifkan 2019-12-16** | developer.themoviedb.org/docs/rate-limiting — dibaca ulang penuh 2026-12-06 |
| Field data | Movie/TV: `id`, `title`/`name`, `original_title`, `overview`, `poster_path`, `backdrop_path`, `vote_average`, `vote_count`, `popularity`, `genres`, `release_date`/`first_air_date`, `status`, `tagline`, `runtime`, `production_companies`, `credits` (cast/crew), `videos` (trailer), `images`, `external_ids` (IMDb/TVDB/Wikidata), `recommendations`, `similar`, `watch/providers` (per region). TV: `seasons[]` (`season_number`, `episode_count`, `air_date`, `poster_path`), `networks`, `origin_country`, `original_language`, `episode_run_time` | docs resmi — dicek 2026-12-06 |
| Search | `/search/movie`, `/search/tv`, `/search/person`, `/search/multi`; `/discover/movie`, `/discover/tv` (filter genre/tahun/rating/negara/bahasa/penyedia); `/trending/{media_type}/{time_window}`; `/find/{external_id}` (IMDb/TVDB) | docs resmi — dicek 2026-12-06 |
| Cakupan | **Film + TV (drama).** K-drama/J-drama/C-drama/Thai tercakup sebagai TV dengan `origin_country` + `original_language`. **Anime hanya sebagai kategori TV** — tidak ada field khusus anime, tidak ada ID AniList/MAL; ID eksternal hanya IMDb/TVDB/Wikidata | docs resmi — dicek 2026-12-06 |
| Episode/season | **Lengkap:** `/tv/{id}/season/{n}` (daftar episode musim itu), `/tv/{id}/season/{n}/episode/{m}` (`episode_number`, `air_date`, `runtime`, `still_path`, `overview`, `vote_average`, `guest_stars`, `crew`), `/tv/{id}/episode_groups`. Mendukung F20/F21/F24 | docs resmi — dicek 2026-12-06 |
| Gambar | Gambar di-host `image.tmdb.org` dengan ukuran via `/configuration` (`poster_sizes`, `backdrop_sizes`, `still_sizes`, `logo_sizes`, `profile_sizes`). **Syarat gambar:** pakai konfigurasi ukuran resmi; logo TMDB tidak boleh diwarnai ulang/diregang/dibalik/diputar. Lisensi foto/poster film itu sendiri milik pemegang hak — TMDB hanya meng-host kontribusi komunitas; ketentuan pemakaian gambar di luar atribusi logo → **tidak terverifikasi penuh, putuskan di Agent 11** | docs resmi — dicek 2026-12-06 |
| Komersial | **Gratis untuk non-komersial dengan atribusi.** **Terverifikasi ulang Stage 1 dari API Terms of Use resmi** (`https://www.themoviedb.org/documentation/api/terms-of-use`, dibaca penuh 2026-12-06) §2: *"The license … does not permit any commercial use … Selling, leasing, or sublicensing the TMDB APIs, access to the TMDB APIs, or TMDB Content, or deriving revenues from the use or provision of TMDB, the TMDB APIs, or TMDB Content, for commercial or monetary gain, directly or indirectly, is … considered a commercial use and is only permitted under a separate written agreement between You and TMDB."* Contoh komersial menurut Terms: mengenakan biaya ke pengguna, menjual aplikasi, memakai TMDB di LLM/chatbot atau untuk menggerakkan traffic/pendapatan (termasuk iklan), mengoperasikan situs yang menghasilkan uang dari rekomendasi konten, dan **melatih/memvalidasi sistem ML/AI**. Forum TMDB 2026-03-10/2026-10-15: aplikasi yang menghasilkan uang dari iklan, in-app purchase, donasi, atau langganan dianggap komersial (harga yang dikutip staf untuk perusahaan <$1M: $149/bulan — angka forum, bukan halaman harga resmi → **tidak terverifikasi sebagai harga resmi**) | API Terms of Use TMDB §1–§2 + FAQ TMDB — dibaca langsung penuh 2026-12-06 |
| Caching | **Dilarang menyimpan data TMDB lebih dari 6 bulan.** Rencanakan refresh. Tidak ada SLA — bangun timeout + retry. **Terverifikasi ulang Stage 1 dari API Terms §1.C** (dibaca penuh 2026-12-06): *"Cache, for longer than 6 months, any information obtained through or from TMDB or the TMDB APIs"* — dilarang. **Tambahan Stage 1 dari Terms yang sama:** §1.C juga melarang *"Use the TMDB APIs or TMDB Content in connection with, including for training, a machine learning (ML) or artificial intelligence (AI) based Application"* — **konten TMDB DILARANG dipakai untuk melatih ML/AI** (relevan langsung untuk F01/F17/F27: mesin rekomendasi tidak boleh dilatih dari data TMDB; memakai skor/rekomendasi TMDB apa adanya sebagai data tampilan bukan pelatihan — batas ini diputuskan Agent 11 di Stage 4). §1.D: bila lisensi berakhir/dicabut, **wajib segera berhenti memakai dan menghapus/membersihkan semua konten TMDB termasuk cache**. §1.C juga melarang memakai TMDB sebagai image hosting untuk iklan/grafik dan menjual/memberi sublisensi API/konten | API Terms of Use TMDB §1 — dibaca langsung penuh 2026-12-06 |
| Atribusi | **Wajib:** tampilkan logo TMDB + pemberitahuan. **Terverifikasi ulang Stage 1 dari API Terms §3** (teks persis, dibaca penuh 2026-12-06): *"You must use the TMDB logo to identify Your use of TMDB, the TMDB APIs, or TMDB Content. Any use of any TMDB logos in Your Application must be less prominent than the logos or marks that primarily describe or identify Your Application … In addition, You must place the following notice prominently in or on Your Application: 'This [website, program, service, application, product] uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB.'"* Logo harus kurang menonjol dari branding sendiri | API Terms of Use TMDB §3 — dibaca langsung penuh 2026-12-06 |
| Pemeliharaan | API v3 aktif; docs diperbarui 2025-10. Forum dukungan: `themoviedb.org` (API support forum) | docs resmi — dicek 2026-12-06 |
| **Klasifikasi** | **needs credentials** | Lihat §7.1 |

### 7.1 TMDB adalah kandidat utama drama (F19/F23) — dengan dua syarat

1. **Kunci API milik BacaBareng** (owner membuat akun TMDB → Settings → API → terima terms → kunci diterbitkan). Jangan pakai kunci pihak lain; jangan hardcode (simpan via secure storage/BuildConfig secret; token Bearer lebih aman daripada `api_key` di URL karena URL tercatat di log).
2. **Atribusi + logo di aplikasi** (layar Tentang + di mana data TMDB ditampilkan) dan **pembersihan cache 6 bulan** — keduanya harus masuk acceptance criteria Stage 4. **Koreksi Stage 1:** teks notice resmi (API Terms §3) adalah *"This [website, program, service, application, product] uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB"* — bukan "This product uses the TMDB API but is not endorsed or certified by TMDB" seperti dikutip Stage 0 dari arsip. Pakai teks resmi.
3. **Koreksi terhadap skill TMDB:** skill menulis limit "40 requests per 10 seconds (free tier)" — itu limit lama yang **dinonaktifkan 2019-12-16**. Adapter Stage 4 wajib memakai angka resmi saat ini (~40 req/detik, lunak, bisa berubah) + backoff pada 429. Jangan mengutip angka skill sebagai fakta.
4. **Larangan pelatihan ML/AI (baru Stage 1):** konten TMDB tidak boleh dipakai untuk melatih/memvalidasi ML/AI (API Terms §1.C) — F01/F17/F27 yang memakai data TMDB hanya boleh menampilkan/mengurutkan data apa adanya, bukan melatih model darinya. Keputusan batas ini milik Agent 11 di Stage 4.
4. **F30 (availability):** `/tv/{id}/watch/providers` memberi penyedia streaming per region — tetapi ini **data katalog ketersediaan, bukan jaminan legal stream tersedia** (TASK_2 F30: bedakan metadata presence dari legal availability). TMDB bukan sumber kebenaran lisensi streaming.

---

## 8. TVmaze — REST (publik)

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://www.tvmaze.com/api` (satu halaman lengkap: endpoint, embedding, images, HTTPS, caching, rate limiting, CORS, licensing) | tvmaze.com/api — **dibaca langsung penuh 2026-12-06** (crawl 2026-12-06 14:10 UTC); **dibaca ulang penuh Stage 1, 2026-12-06 (611 baris)** — semua klaim Stage 0 bertahan, tanpa perubahan |
| Endpoint | `https://api.tvmaze.com` | docs resmi — dicek 2026-12-06 |
| Auth | **TIDAK ADA. Tanpa kunci, tanpa signup, tanpa registrasi** untuk API publik. User-level API (followed shows, marked episodes) hanya untuk member **Premium** (HTTP Basic auth, berbayar) — bukan bagian dari API publik | docs resmi — dicek 2026-12-06 |
| Rate limit | **"At least 20 calls every 10 seconds" per IP**; pelanggaran → HTTP `429`; backoff beberapa detik lalu retry. Rate limiting di backend, bukan edge cache — endpoint populer yang ter-cache mungkin tidak pernah mencapai limit. **Jangan biarkan >1 koneksi idle terbuka — IP bisa di-block.** Tutup koneksi / reuse / HTTP2 multiplexing | docs resmi — dicek 2026-12-06 |
| Field data | Show: `id`, `name`, `type`, `language`, `genres`, `status`, `runtime`, `averageRuntime`, `premiered`, `ended`, `officialSite`, `schedule{time, days}`, `rating{average}`, `weight`, `network`, `webChannel`, `externals{tvrage, thetvdb, imdb}`, `image{medium, original}`, `summary`, `_links`. Episode: `id`, `name`, `season`, `number`, `type`, `airdate`, `airtime`, `airstamp` (ISO + timezone), `runtime`, `rating`, `image`, `summary`, `_links` | docs resmi — dicek 2026-12-06 |
| Search | `/search/shows?q=` (fuzzy, fuzziness 2, urut relevansi); `/singlesearch/shows?q=` (fuzziness 1, satu hasil — hati-hati nama ganda); `/lookup/shows?tvrage=&thetvdb=&imdb=` (redirect 301 ke show); `/search/people?q=` | docs resmi — dicek 2026-12-06 |
| Cakupan | **TV worldwide** (termasuk K/J/C-drama via network/webChannel + anime sebagai entri TV — tetapi TVmaze bukan basis anime; cakupan anime parsial). **Tidak ada manga, tidak ada film.** | docs resmi — dicek 2026-12-06 |
| Episode/season | **Paling lengkap di daftar ini untuk TV:** `/shows/{id}/episodes` (spesial default TIDAK termasuk; `?specials=1` untuk menyertakan), `/shows/{id}/seasons`, `/seasons/{id}/episodes` (spesial selalu termasuk), `/shows/{id}/episodebynumber?season=&number=`, `/shows/{id}/episodesbydate?date=`, `/shows/{id}/alternatelists` (urutan DVD/dll.), `/schedule?country=&date=`, `/schedule/web`, `/schedule/full` (semua episode mendatang, beberapa MB, cache 24 jam), `/updates/shows?since=day|week|month` (sinkronisasi inkremental), `/shows?page=` (maks. 250/halaman, indeks untuk cache lokal) | docs resmi — dicek 2026-12-06 |
| Gambar | Show/orang/karakter: poster; episode: landscape; `image{medium, original}`. **Boleh hotlink langsung ke CDN gambar**; disarankan cache di sisi klien. **Gambar aman di-cache tanpa batas: konten URL tertentu tidak pernah berubah** (bila gambar utama berubah, URL-nya berubah). `image` bisa `NULL` | docs resmi — dicek 2026-12-06 |
| Komersial | **Lisensi CC BY-SA 4.0 — boleh untuk tujuan apa pun, termasuk komersial**, selama TVmaze dikreditkan sebagai sumber dan ketentuan ShareAlike dipenuhi. Atribusi: tautkan kembali ke TVmaze (mis. via URL di API). **Enterprise API** tersedia bila butuh lisensi/SLA/dukungan lain (hubungi sales) | docs resmi — dicek 2026-12-06 |
| Caching | **Semua output di-cache load balancer 60 menit** (perubahan situs butuh ≤1 jam untuk tampil di API); `/schedule/full` 24 jam; `/shows` index 24 jam. Desain sinkronisasi: `/updates/shows` + `/shows?page=` | docs resmi — dicek 2026-12-06 |
| Atribusi | Wajib kredit TVmaze (CC BY-SA 4.0) — tautan balik dari dalam aplikasi/situs | docs resmi — dicek 2026-12-06 |
| Pemeliharaan | API aktif; ada thread changelog forum; CORS enabled (`Access-Control-Allow-Origin: *`) | docs resmi — dicek 2026-12-06 |
| **Klasifikasi** | **approved** | Lihat §8.1 |

### 8.1 TVmaze adalah kandidat pertama Stage 4 — dengan satu batas

- **Tanpa kredensial = tanpa gate owner.** Adapter bisa dibangun dan diuji kontrak (fixture) segera setelah Stage 2/3 — satu-satunya provider di daftar ini yang demikian.
- **Batas:** tidak ada tracking pengguna di tier gratis. F20–F22 (episode tracker, watchlist) di atas TVmaze harus **local-first** (Room lokal); sinkronisasi akun TVmaze butuh Premium berbayar per pengguna — **bukan** sesuatu yang dibeli/diintegrasikan tanpa perintah owner.
- **User-Agent deskriptif dianjurkan** ("strongly recommend setting your client's HTTP User-Agent to something that'll uniquely describe it") — repo sudah mengirim UA Bacabareng di semua tracker; adapter TVmaze wajib ikut.
- Jadwal TVmaze adalah **jadwal tayang broadcast** (negara + tanggal); episode dari web channel global (Netflix dsb.) tidak muncul di `/schedule` (hanya di `/schedule/web`). Untuk F21, tampilkan sumber + zona waktu + kesegaran data secara jujur.

---

## 9. MangaBaka — REST v1/v2

| Butir | Temuan | Sumber + tanggal cek |
|---|---|---|
| Docs resmi | `https://mangabaka.org/developers` (Concepts, Guides, API reference, OpenAPI `https://mangabaka.org/api.json` ~700 KB, MCP). Docs developer lengkap dan aktif | mangabaka.org/developers — dibaca langsung 2026-12-06 |
| Endpoint | `https://api.mangabaka.org` (`api.mangabaka.dev` deprecated). Versi di path: `/v1/`, `/v2/`; tiap endpoint menyatakan stabilitasnya sendiri (cek stabilitas per endpoint, bukan per versi) | docs resmi — dicek 2026-12-06 |
| Auth | **OAuth2 dengan scope** (`library.read` dll.) + **personal access token** via header `x-api-key: mb-…`. Baca publik tanpa auth (untuk endpoint publik). **Terverifikasi ulang Stage 1 dari OAuth reference resmi** (`https://mangabaka.org/developers/concepts/oauth-reference`, dibaca penuh 2026-12-06): **PKCE S256 wajib untuk semua klien** (termasuk web app dengan secret); **selalu minta scope `openid`** — API memeriksa setiap bearer token terhadap userinfo, token tanpa `openid` mendapat 401 di semua endpoint; grant `authorization_code` + `refresh_token`; klien publik autentikasi dengan `client_id` saja; **authorization code 10 menit; access token 7 hari (1 hari bila mengandung `mod`); refresh token 365 hari, dihitung ulang tiap refresh; ID token JWT (EdDSA) 10 jam**; tiap refresh mengembalikan refresh token baru dan **menghentikan yang lama — mengirim refresh token yang sudah dihentikan akan mencabut SEMUA token aplikasi itu untuk pengguna tersebut**; `redirect_uri` harus sama persis di authorize dan token; `http` redirect hanya diterima untuk `localhost`/`127.0.0.1`/`[::1]` (untuk `127.0.0.1`/`[::1]` port bebas, untuk `localhost` port harus sama persis); token OAuth di `Authorization: Bearer`, PAT di `x-api-key` — tertukar = 401, keduanya dikirim = 400; **tidak ada dynamic client registration** (daftar aplikasi manual); tidak ada end-session endpoint (cabut refresh token sebagai gantinya) | docs resmi (OAuth reference) — dibaca langsung penuh 2026-12-06 |
| Rate limit | **Resmi, diverifikasi langsung** (`https://mangabaka.org/developers/concepts/rate-limits-and-caching`, dibaca 2026-12-06): Search (`GET /v1/series/search`, `/v2/series/search`) **30 req/menit, burst 5**; Default (semua yang lain, termasuk `/my`) **180 req/menit, burst 5**; per IP klien (IPv6 per prefix /64); budget per jenis; **cache CDN HIT tidak dihitung** (header `cf-cache-status: HIT`); `429` + `Retry-After: 10`; data dumps + RSS **tidak di-rate-limit**; pemanggilan MCP tidak pernah dari cache (semua dihitung). **Terverifikasi ulang Stage 1** (dibaca penuh 2026-12-06, crawl 14:10 UTC): angka dan aturan sama persis, tanpa perubahan | docs resmi — dibaca ulang langsung 2026-12-06 |
| Field data | Series: judul, sinonim, `content_rating`, tag (pohon tag + bobot), gambar (cover, `GET /v1/series/{id}/images`, paginasi limit ≤50, ada `hashes.sha256`), tautan lintas provider (AniList/MAL/MangaDex/MangaUpdates/Kitsu/Shikimori/Anime-Planet), status, demografi, bahasa. Library: list, entri, progres, rating, catatan, keanggotaan list | docs resmi — dicek 2026-12-06 |
| Search | `GET /v1/series/search`, `GET /v2/series/search` (30/menit — paling ketat; jangan dipakai untuk bulk) | docs resmi — dicek 2026-12-06 |
| Cakupan | **Manga/manhwa/manhua saja. Tidak ada anime, tidak ada drama, tidak ada episode.** | docs resmi — dicek 2026-12-06 |
| Episode/season | **Tidak berlaku** (manga: volume/chapter, bukan episode/season) | docs resmi — dicek 2026-12-06 |
| Gambar | Endpoint gambar khusus + hash SHA-256; imgur ditolak (rate limiting agresif). **Ketentuan redistribusi gambar ikut lisensi data (§9.1)** | docs resmi — dicek 2026-12-06 |
| Komersial | **Data orisinal MangaBaka: CC BY-NC-SA 4.0** — gratis personal/non-komersial dengan atribusi; komersial → lihat pricing (pay-what-you-want via OpenCollective). **Data pihak ketiga (AniList, MAL, MangaDex, dll.) tetap di bawah ToS masing-masing provider** — wajib diikuti saat dipakai. Provider pihak ketiga (termasuk AniList/MAL/dll.) boleh memakai data MangaBaka secara komersial s.d. $10.000/bulan tanpa lisensi terpisah (reciprocal license) | `https://mangabaka.org/developers/concepts/license-and-attribution` — dibaca langsung 2026-12-06 |
| Caching | **Hanya respons 200 dari GET tanpa auth yang di-cache CDN**; `/my` + tulis tidak pernah di-cache. Masa cache per endpoint dinyatakan di referensi API; CDN boleh menyajikan salinan hingga 60 detik lewat kedaluwarsa. **Untuk seluruh katalog: unduh data dumps, jangan crawl API.** Sinkronisasi library: feed perubahan berbasis cursor (`GET /v2/my/library/changes?limit=250`, maks. 1000) — baca sekali, simpan cursor, lalu hanya yang berubah; poll latar belakang maks. tiap 15 menit; satu sync per pengguna dalam satu waktu. **Baru Stage 1 (dari guide resmi + pengumuman sync API):** ada endpoint multi-pengguna `GET /v2/my/apps/{clientId}/library/changes` untuk menemukan pengguna yang berubah sejak sinkronisasi terakhir (relevan bila kelak ada backend sync; bukan untuk klien mobile langsung) | docs resmi (rate-limits + guide "Sync a user's library") — dicek 2026-12-06 |
| Atribusi | **Kredit MangaBaka DAN provider asal data** — tautan di footer/README/About, atau tautan ke series di MangaBaka di samping data sendiri | docs resmi lisensi — dibaca langsung 2026-12-06 |
| Pemeliharaan | Docs aktif; API v2 berjalan; **peringatan operasional: cursor library yang diterbitkan sebelum akhir November 2026 berhenti berfungsi 2026-12-26 00:00 UTC (jawab 400)** — poll semua pengguna setidaknya sekali di Desember atau bootstrap ulang. **Terverifikasi ulang Stage 1** (guide resmi "Sync a user's library", crawl 1 hari lalu): *"Cursors issued before late November 2026 stop working at 2026-12-26 00:00 UTC and answer `400`. Poll every user at least once in December and store the new cursor, or bootstrap them after."* — tenggat **20 hari lagi** dari tanggal cek ini; R7 tetap HIGH (lihat §14) | docs resmi (guide sync) — dikonfirmasi ulang 2026-12-06 |
| **Klasifikasi** | **approved** (katalog manga) / **needs credentials** (sinkronisasi library) | Lihat §9.1 |

### 9.1 MangaBaka adalah kandidat utama pengayaan manga (F10)

- Satu-satunya provider di daftar ini yang **mengagregasi + menormalisasi ID lintas provider** (AniList/MAL/MangaDex/MangaUpdates/Kitsu/Shikimori) — nilai terbesar untuk F09 (duplicate detection) dan F18 (relationship graph).
- **Batas non-komersial CC BY-NC-SA 4.0** berlaku untuk data orisinal MangaBaka. BacaBareng saat ini tanpa monetisasi (DECISIONS.md: tanpa Patreon/donasi) — tetapi bila owner kelak memonetisasi, status ini harus ditinjau ulang Agent 11 SEBELUM data MangaBaka dipakai komersial.
- Repo memakai **v1** (`MangaBakaApi.kt`: `/v1/series`, `/v1/series/search`, `/v1/my/library`, `/v1/my/profile`); **v2 tersedia** — Stage 4 mengevaluasi migrasi v2 (terutama feed perubahan cursor-based) sebelum membangun adapter baru.
- Jangan memakai endpoint **v0 submissions (internal)** — ditandai internal di docs pihak ketiga; bukan permukaan publik yang didukung.

---

## 10. Peringatan eksplisit — mal-lookup: REJECTED

**Skill:** `skills-all/openclaw-easy/learned/mal-lookup/SKILL.md` v1.3.0 (dibaca penuh 2026-12-06).
**Deskripsi skill:** *"Direct MyAnimeList lookup tool. Bypasses Jikan/API issues by using MAL's internal endpoints."*
**Cara kerja:** memakai endpoint internal MAL (`load.json` dan `prefix.json`) untuk mencari anime/manga, mengambil list pengguna, dan chart — tanpa otorisasi API resmi.

**Keputusan: REJECTED — jangan dipakai, jangan dibangun adapter darinya, jangan dipakai bahkan untuk riset lanjutan.**

Alasan:

1. **Bypass API resmi.** Endpoint internal bukan API publik yang ditawarkan MAL; memakai endpoint internal untuk menghindari limit/masalah API resmi adalah bypass kontrol akses — dilarang TASK_2 guardrail 6 ("Do not build unauthorized…") dan guardrail 7 ("Respect API terms, rate limits…").
2. **Melanggar perjanjian MAL.** Perjanjian MAL §3(a)(iv) melarang "defeat, avoid, bypass, remove, deactivate or otherwise circumvent any software protection or monitoring mechanisms of the API"; §3(a)(x) melarang menyamarkan identitas aplikasi saat meminta otorisasi. Endpoint internal tidak memberi jalan otorisasi yang sah.
3. **Tidak ada docs, tidak ada SLA, tidak ada izin.** Tidak ada URL docs resmi untuk `load.json`/`prefix.json`; endpoint bisa berubah/dimatikan tanpa pemberitahuan; pemakaian bisa berujung pemblokiran IP/akun.
4. **Ada jalur resmi yang sah:** MAL API v2 (§2) untuk data + tulis resmi, dan Jikan (§3, restricted) untuk baca publik. Tidak ada kebutuhan yang hanya bisa dipenuhi mal-lookup.

**Syarat pembukaan kembali:** hanya Agent 11 (Security/Privacy) yang boleh meninjau ulang — dan peninjauan itu harus menghasilkan izin tertulis dari MAL atau kesimpulan legal yang didokumentasikan. Tanpa itu, status tetap REJECTED. Koordinator (Agent 00) wajib memastikan tidak ada agen lain (Agent 03/04) yang memakai skill ini — SKILLS-FEATURE-EXPANSION.md §6 sudah memberi peringatan yang sama.

---

## 11. Status tracker yang SUDAH ADA di repo (cek dari kode)

Dicatat dari `app/src/main/java/com/bacabareng/app/data/track/` di `0c8c9c8126`, 2026-12-06. Ini **temuan Agent 09 untuk dicocokkan dengan Agent 01** (pemilik `01-repository-inventory.md`); bukan audit tuntas Agent 01 — bila ada perbedaan, audit Agent 01 yang berlaku.

### 11.0 Diskrepansi D-03 TERSELESAIKAN (Stage 1)

**Jawaban: 12 tracker — angka Agent 01/09 benar; "13 layanan" Agent 12 salah hitung.** Bukti (dicek ulang dari kode 2026-12-06):
- `TrackerManager.kt`: konstruktor menerima **12** parameter tracker dan `val trackers = listOf(...)` berisi **12** entri persis: `mangaBaka, myAnimeList, aniList, kitsu, shikimori, bangumi, komga, mangaUpdates, kavita, suwayomi, hikka, comick`.
- Direktori `app/src/main/java/com/bacabareng/app/data/track/` berisi **13 subdirektori**: 12 direktori layanan di atas **+ `model/`**. `model/` hanya berisi `TrackSearch.kt` — model bersama (bukan layanan tracker, tidak punya `id`, tidak terdaftar di `TrackerManager`). Agent 12 hampir pasti menghitung `model/` sebagai layanan ke-13.
- **Koreksi untuk koordinator (00-executive-plan.md §9 D-03):** pakai **12**; tidak ada tracker ke-13 di luar manager. `00-executive-plan.md` §1 dan §3.3 yang menulis 12 sudah benar.

**`TrackerManager.kt`** mendaftarkan **12 tracker** (urutan di kode): MangaBaka, MyAnimeList, AniList, Kitsu, Shikimori, Bangumi, Komga, MangaUpdates, Kavita, Suwayomi, Hikka, Comick.

| Tracker | Paket kode | Base URL / API | Auth di kode | Catatan kepatuhan |
|---|---|---|---|---|
| MyAnimeList | `track/myanimelist/` | `https://api.myanimelist.net/v2`; OAuth `https://myanimelist.net/v1/oauth2` | OAuth2 + Client ID (nilai di `MyAnimeListApi.kt`) | Client ID upstream Mihon — wajib diganti aplikasi BacaBareng sendiri (§2.1). Interceptor UA Bacabareng **dikomentari nonaktif** (`MyAnimeListInterceptor.kt:36`) — periksa di Stage 4 |
| AniList | `track/anilist/` | GraphQL `https://graphql.anilist.co`; authorize `https://anilist.co/api/v2/oauth/authorize` | OAuth2 + Client ID (nilai di `AnilistApi.kt`) | Client ID upstream Mihon — wajib diganti. Pemakaian baru tunduk §1.1 |
| Kitsu | `track/kitsu/` | **GraphQL** `https://kitsu.app/api/graphql` (Apollo); token `https://kitsu.app/api/oauth/token` | OAuth2 + Client ID (nilai di `KitsuApi.kt`) | GraphQL tidak terdokumentasi publik (§4.1). Client ID upstream — wajib diganti |
| Shikimori | `track/shikimori/` | `https://shikimori.io/api` — GraphQL untuk search/detail + **REST v2 `/user_rates`** untuk tulis | OAuth2 + Client ID (nilai di `ShikimoriApi.kt`) | v2 dinyatakan outdated oleh docs (GraphQL diutamakan) — tetapi tulis via v2 masih didokumentasikan. UA Bacabareng aktif. Client ID upstream — wajib diganti |
| Bangumi | `track/bangumi/` | `https://api.bgm.tv` — **v0** (`/v0/users/-/collections`, `/v0/search/subjects`, `/v0/subjects/{id}`, `/v0/me`) | OAuth2 + Client ID (nilai di `BangumiApi.kt`) | Sudah v0 (modern). UA Bacabareng aktif. Client ID upstream — wajib diganti |
| MangaBaka | `track/mangabaka/` | `https://api.mangabaka.org` — **v1** (`/v1/series`, `/v1/series/search`, `/v1/my/library`, `/v1/my/profile`); OAuth `https://mangabaka.org/auth/oauth2` | OAuth2 + Client ID (nilai di `MangaBakaApi.kt`) | v2 tersedia (§9). UA Bacabareng aktif. Client ID upstream — wajib diganti |
| MangaUpdates | `track/mangaupdates/` | (tidak diteliti mendalam di dokumen ini — di luar daftar TASK_1 §Stage 4; diserahkan ke Agent 01) | — | Termasuk dalam daftar tracker repo; bukan bagian matriks ini |
| Komga / Kavita / Suwayomi | `track/komga/`, `track/kavita/`, `track/suwayomi/` | Server self-hosted pengguna (bukan provider metadata publik) | Kredensial server pengguna | Bukan provider metadata — tidak dinilai di dokumen ini; relevan untuk F07/F12 sebagai backend pribadi |
| Hikka / Comick | `track/hikka/`, `track/comick/` | (tidak diteliti mendalam — di luar daftar TASK_1; diserahkan ke Agent 01) | — | Termasuk dalam daftar tracker repo; bukan bagian matriks ini |

**Temuan lintas tracker (untuk Agent 11 + Stage 4):**

1. **Tracker OAuth publik memakai Client ID yang ditanam di kode** (6 file `*Api.kt`). Untuk MAL ini secara eksplisit dilarang perjanjian MAL (§2(a): Client ID tidak boleh dibagikan ke pihak ketiga; Client ID = "security key"). **Koreksi Stage 1:** tidak semua Client ID itu berasal dari upstream Mihon — **Client ID Kitsu di `KitsuApi.kt:263` sama dengan pasangan default publik yang diterbitkan docs resmi Kitsu sendiri** (lihat §4.1). Untuk 5 tracker lain (MAL, AniList, Shikimori, Bangumi, MangaBaka), asal upstream Mihon tetap seperti temuan Stage 0. **Keputusan owner 2026-12-06 21:26 WIB ("biarin saja hardcode itu"):** SEC-01 (CLIENT_SECRET hardcoded) **DIBIARKAN** — tidak ada rotasi/penghapusan yang dikerjakan. Yang tetap terbuka sebagai keputusan owner (§18 butir 2) adalah **pendaftaran aplikasi OAuth BacaBareng sendiri** untuk pemakaian ke depan; sebelum itu, JANGAN memperluas pemakaian tracker apa pun.
2. **User-Agent Bacabareng sudah dikirim** di hampir semua interceptor (`"Bacabareng v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})"`) — bagus; pengecualian MAL (dikomentari nonaktif) harus diperbaiki bila MAL dipakai.
3. **Tracker yang ada adalah tracker MANGA** (progres chapter/volume). Tidak ada satu pun tracker anime episode / drama di repo — F12/F14/F20 adalah pekerjaan baru, bukan perluasan tracker lama. Model `Track` manga tidak boleh dipaksa untuk episode anime/drama (TASK_1/2: domain terpisah).
4. **Tidak ada adapter katalog metadata umum** di repo — tracker di atas hanya sinkronisasi list pengguna, bukan sumber katalog F11/F19. Adapter katalog Stage 4 adalah komponen baru.

---

## 12. Rekomendasi urutan integrasi Stage 4

Satu provider dulu (TASK_2 Stage 4: "one provider at a time"). Urutan diusulkan berdasarkan: (a) tanpa gate kredensial, (b) kejelasan lisensi, (c) kelengkapan data episode/season, (d) risiko hukum terendah.

**Keputusan Stage 1: urutan TIDAK BERUBAH.** Semua verifikasi ulang menguatkan urutan ini (TVmaze paling bersih; TMDB butuh kunci + atribusi + larangan ML/AI baru; MangaBaka butuh perhatian cursor 2026-12-26; tracker OAuth butuh aplikasi BacaBareng sendiri). Satu tambahan prasyarat: **adapter Kitsu Stage 4 memakai JSON:API edge yang terdokumentasi, bukan GraphQL repo** (lihat §4.1).

### Urutan 1 — TVmaze (pertama)

**Kenapa:** satu-satunya provider approved tanpa kredensial apa pun; lisensi CC BY-SA 4.0 jelas termasuk komersial; data episode/season/jadwal paling lengkap untuk TV; limit jelas (20 req/10 dtk); gambar boleh di-cache tanpa batas; docs resmi satu halaman yang lengkap.
**Untuk fitur:** F19 (Drama Catalog — fondasi), F20 (Drama Episode Tracker, local-first), F21 (Drama Release Calendar), F24 (Multi-Season Management), sebagian F30 (ketersediaan katalog — bukan streaming).
**Exit criteria slice ini:** adapter + contract test fixture + atribusi TVmaze di layar Tentang + UA deskriptif + penanganan 429 + cache 60 menit. Tanpa kredensial owner.

### Urutan 2 — TMDB (kedua)

**Kenapa:** katalog film/TV terdalam + data season/episode lengkap + availability per region (F30) + rekomendasi/discover (F17/F27); kunci gratis untuk non-komersial; limit longgar (~40 req/detik).
**Gate:** owner membuat akun TMDB + meminta API key (lihat §13). **Syarat:** atribusi logo + notice di aplikasi; cache maks. 6 bulan; tinjau ulang bila ada monetisasi.
**Untuk fitur:** F19 (memperkaya drama + film), F23, F27, F30.

### Urutan 3 — MangaBaka v2 (ketiga)

**Kenapa:** pengayaan manga (F10) + ID lintas provider untuk F09/F18; docs resmi terbaik; limit jelas; data dumps untuk katalog.
**Gate:** tinjau ulang status komersial (CC BY-NC-SA 4.0) bila ada rencana monetisasi; evaluasi migrasi v1 → v2 + feed perubahan cursor-based.
**Untuk fitur:** F09, F10, F18.

### Urutan 4 — Tracker OAuth (setelah 1–3 hijau + aplikasi OAuth BacaBareng terdaftar)

**MAL → Kitsu → Shikimori → Bangumi** (urutan ini: MAL paling besar datanya dan paling ketat aturannya — selesaikan kepatuhannya dulu; Kitsu punya data episode; Shikimori/Bangumi komunitas spesifik).
**Gate per provider:** aplikasi OAuth BacaBareng sendiri terdaftar (kecuali Kitsu — pendaftaran belum diimplementasikan, lihat §4.1); Client ID/Secret baru di secure storage (bukan kode); token refresh + penyimpanan aman ditinjau Agent 11; atribusi di layar Tentang. **Catatan Stage 1:** SEC-01 lama (secret hardcoded yang sudah ada) **DIBIARKAN atas keputusan owner 2026-12-06 21:26 WIB** — gate ini hanya berlaku untuk kredensial BARU yang didaftarkan Stage 4, bukan rotasi/penghapusan secret lama.
**Untuk fitur:** F12 (Anime Tracker Hub), F14/F15/F16.

### Ditahan (tidak masuk Stage 4 tanpa keputusan terpisah)

- **AniList (katalog/tracking baru):** ditahan sampai Agent 11 + owner memutuskan jalur izin (kontak `contact@anilist.co` oleh owner; agen dilarang menghubungi). Tracker lama yang ada tidak diperluas.
- **Jikan:** hanya fallback metadata read-only bila disetujui Agent 11; bukan jalur utama.
- **mal-lookup:** REJECTED permanen kecuali Agent 11 membalikkan dengan dasar tertulis (§10).

---

## 13. Kebutuhan kredensial per provider (checklist owner)

**Tidak ada secret yang diminta atau disimpan sekarang.** Daftar ini adalah apa yang harus disiapkan owner (atau didaftarkan atas nama BacaBareng) SEBELUM Stage 4 menyentuh provider terkait. Agen tidak membuat akun, tidak meminta secret di chat, dan tidak menyimpan apa pun — pendaftaran dilakukan owner lewat alur resmi masing-masing provider (atau via `credentials.request_api_access` pada saat Stage 4, sesuai skill `custom-connector-setup`).

| Provider | Yang harus disiapkan owner | Cara / tempat | Catatan |
|---|---|---|---|
| TVmaze | **Tidak ada** | — | Tanpa kunci; cukup atribusi CC BY-SA 4.0 di aplikasi |
| MangaBaka (katalog) | **Tidak ada** untuk baca publik | — | Atribusi MangaBaka + provider asal data |
| MangaBaka (library sync) | Akun MangaBaka + aplikasi OAuth (atau personal access token `mb-…`) | `mangabaka.org` → Developers → daftar aplikasi | Scope `library.read` dkk. + **`openid` wajib**; PKCE S256 wajib; refresh token 365 hari dengan rotasi (kirim token lama yang sudah dihentikan = semua token dicabut) |
| TMDB | Akun TMDB + API Key v3 / Read Access Token v4 | `themoviedb.org` → Settings → API → terima terms → isi form aplikasi | Pilih Bearer token (v4) untuk adapter; jangan letakkan kunci di URL |
| Kitsu | **Tidak ada yang bisa didaftarkan** — pendaftaran aplikasi belum diimplementasikan Kitsu (lihat §4.1). Tracking memakai pasangan default per docs + authorization code flow seperti repo saat ini | — | Baca katalog tidak butuh apa pun; **jangan** memakai password grant (meminta password pengguna) |
| Shikimori | Aplikasi OAuth Shikimori (client id + secret) + **nama aplikasi untuk User-Agent** | `shikimori.one/oauth/applications` | UA wajib berisi nama aplikasi OAuth; **access token hanya 1 hari** — refresh harus andal |
| Bangumi | Aplikasi OAuth Bangumi (client id + secret) | `bgm.tv` → daftar aplikasi OAuth | User-Agent wajib sesuai panduan resmi (ID developer + nama aplikasi + versi + homepage); scope belum diimplementasikan |
| MyAnimeList | Aplikasi MAL (Client ID 32 karakter + Client Secret 64 karakter) — pilih non-commercial, hobbyist | `myanimelist.net/apiconfig` → Create ID → setujui API License and Developer Agreement | Client ID = security key: jangan dibagikan, jangan hardcode; beri tahu MAL saat rilis (§2.1); PKCE hanya `plain`; baca `expires_in` dari respons, jangan asumsikan 1 jam (§2) |
| AniList | **DITAHAN** — aplikasi OAuth + kemungkinan izin tertulis | `anilist.co/settings/developer` (bila diputuskan) | Hanya setelah keputusan Agent 11/owner (§1.1) |
| Jikan | **Tidak ada** (tanpa auth) | — | Hanya bila disetujui Agent 11 sebagai fallback |
| mal-lookup | **Tidak ada — REJECTED** | — | Jangan disiapkan |

**Aturan penyimpanan (semua provider):** Client ID/Secret/token pengguna di secure storage Android (EncryptedSharedPreferences / Keystore) atau BuildConfig secret via CI — **tidak pernah** hardcode di `*.kt`, tidak pernah di `strings.xml`, tidak pernah di-commit. Token OAuth pengguna tidak di-log (lihat skill api-security: jangan log data sensitif; OWASP API Top 10). Kredensial aplikasi (Client Secret) tidak boleh dikirim dari aplikasi klien bila flow-nya menuntut server — ini desain yang harus diputuskan Agent 11 di Stage 4 (MAL PKCE `plain` + AniList tanpa PKCE adalah contoh flow yang dirancang untuk klien publik; verifikasi ulang sebelum implementasi).

---

## 14. Risk register (Stage 1 exit criteria)

| # | Risiko | Provider | Dampak bila terjadi | Probabilitas | Mitigasi / pemilik |
|---|---|---|---|---|---|
| R1 | **Larangan ToS: pemakaian di layanan tracker pesaing** — AniList melarang semua data (pengguna + media) dipakai di layanan list/tracker anime-manga | AniList | Pemblokiran API / tuntutan ToS; seluruh fitur anime berbasis AniList mati | Tinggi bila dipakai tanpa izin | JANGAN pakai untuk katalog/tracking baru sebelum izin tertulis; Agent 11 + owner memutuskan; pakai TVmaze/TMDB/Kitsu sebagai gantinya |
| R2 | **Client ID upstream Mihon di kode + larangan berbagi Client ID MAL** (nuansa Stage 1: Client ID Kitsu BUKAN dari Mihon — pasangan default publik docs Kitsu, lihat §4.1) | MAL (+ 4 tracker lain) | Revoke Client ID → semua login tracker mati; pelanggaran perjanjian MAL | Sedang (sudah terjadi di kode) | Daftarkan aplikasi BacaBareng sendiri per provider untuk pemakaian ke depan; kredensial BARU di secure storage; Agent 11 memverifikasi sebelum Stage 4. **SEC-01 lama DIBIARKAN atas keputusan owner 2026-12-06 21:26 WIB — tidak ada rotasi/penghapusan secret lama** |
| R3 | **Scraping ilegal / bypass kontrol akses** (Jikan + mal-lookup) | MAL (via Jikan/mal-lookup) | Pemblokiran IP, pelanggaran ToS MAL, risiko hukum | Sedang (Jikan) / Tinggi (mal-lookup) | mal-lookup REJECTED; Jikan hanya fallback read-only dengan persetujuan Agent 11; utamakan MAL v2 resmi |
| R4 | **Batas non-komersial** (MangaBaka CC BY-NC-SA 4.0; TMDB non-komersial; MAL butuh izin tertulis komersial; AniList <$150/bulan) | MangaBaka, TMDB, MAL, AniList | Pelanggaran lisensi bila aplikasi dimonetisasi (iklan/IAP/donasi/langganan) | Rendah saat ini (tanpa monetisasi) / Tinggi bila monetisasi ditambah | Catat status komersial di DECISIONS.md; tinjau ulang Agent 11 SEBELUM monetisasi apa pun; jangan janjikan "gratis selamanya" |
| R5 | **AniList degraded 30 req/menit + tanpa kenaikan limit** | AniList | Sinkronisasi lambat / timeout; UX buruk pada library besar | Tinggi (berlangsung sejak ≥ Juli 2026) | Desain adapter dengan budget 30/menit + batching GraphQL (`Page`, `id_in`); jangan andalkan 90/menit |
| R6 | **Rate limit & lisensi tidak dipublikasikan** | Kitsu, Bangumi, MAL | Throttle tak terduga (429/403) atau pelanggaran lisensi yang tidak disadari | Sedang | Cache agresif + backoff + jeda antar request; asumsikan paling ketat; verifikasi ulang tiap rilis Stage 4. **Stage 1:** Bangumi menegakkan limit di server (Redis-backed) + validasi UA — angka tetap tidak dipublikasikan; Kitsu tetap tanpa angka resmi (mirror 0 hit "rate limit") |
| R7 | **Cursor sync MangaBaka kedaluwarsa 2026-12-26** | MangaBaka | Sync library gagal massal (400) bila cursor lama tidak di-refresh | Tinggi bila tidak ditindak | Poll/bootstrap ulang semua pengguna sebelum 2026-12-26; catat di rencana Stage 4 (milik Agent 08/04). **Stage 1: dikonfirmasi ulang dari guide resmi; tenggat 20 hari lagi dari 2026-12-06** |
| R8 | **User-Agent wajib, IP bisa di-ban** | Shikimori, Bangumi | IP pengguna di-ban karena UA salah/hilang | Sedang | UA berisi nama aplikasi OAuth terdaftar; jangan tiru browser; verifikasi di contract test Stage 4 |
| R9 | **Ketersediaan Jikan tidak stabil** (outage 2026-10-24) + data 24 jam basi | Jikan | Katalog kosong / data basi saat Jikan down | Sedang | Jangan jadikan sumber tunggal; fallback berlapis + cache lokal + status error jujur di UI |
| R10 | **TVmaze tanpa tracking pengguna (Premium berbayar)** | TVmaze | Ekspektasi sinkronisasi akun TVmaze tidak terpenuhi | Pasti (by design) | Tracking local-first; jangan janjikan sync akun TVmaze; Premium hanya bila owner memerintahkan |
| R11 | **TMDB cache maks. 6 bulan + tanpa SLA** | TMDB | Data basi / downtime tanpa kompensasi | Rendah–Sedang | Job refresh berkala; timeout + retry + degradasi elegan (tampilkan cache + label kesegaran) |
| R12 | **Gambar/poster: lisensi tidak jelas di hampir semua provider** | Semua | Klaim hak cipta / takedown bila gambar dipakai di luar ketentuan | Sedang | Hotlink + cache klien saja (jangan re-host/redistribusi); atribusi; Agent 11 memutuskan kebijakan gambar Stage 4 |
| R13 | **BARU Stage 1 — TMDB melarang pelatihan ML/AI dari kontennya** (API Terms §1.C) | TMDB | Pelanggaran Terms bila mesin rekomendasi (F01/F17/F27) dilatih dari data TMDB; lisensi bisa dicabut + wajib hapus semua konten TMDB termasuk cache (§1.D) | Sedang (bila rekomendasi dibangun tanpa batas ini) | Rekomendasi berbasis TMDB hanya tampilkan/urutkan data apa adanya; JANGAN latih model dari konten TMDB; Agent 11 menetapkan batas di Stage 4 |
| R14 | **BARU Stage 1 — Kitsu Terms §1.3 melarang commercial use / derivative works tanpa izin tertulis** | Kitsu | Pelanggaran Terms bila data Kitsu dipakai di konteks komersial (termasuk bila BacaBareng dimonetisasi) | Rendah saat ini (tanpa monetisasi) / Tinggi bila monetisasi ditambah | Sama seperti R4: tinjau ulang Agent 11 SEBELUM monetisasi apa pun; jangan janjikan pemakaian komersial data Kitsu |

**3 risiko provider terbesar (untuk koordinator):**

1. **R1 — AniList ToS melarang tracker pesaing.** Ini satu-satunya risiko yang bisa membatalkan satu provider besar secara keseluruhan. BacaBareng adalah layanan tracker manga — dan ekspansi ini menambah anime tracking. Tanpa izin tertulis AniList, katalog/tracking AniList baru tidak boleh dibangun.
2. **R2 — Client ID upstream di kode.** Enam tracker OAuth memakai Client ID milik Mihon, dan perjanjian MAL secara eksplisit melarang berbagi Client ID. Ini bukan risiko masa depan — ini kondisi kode saat ini. Stage 4 harus membereskannya dulu (aplikasi OAuth BacaBareng sendiri) sebelum memperluas tracker apa pun.
3. **R3/R4 — Scraping + batas komersial.** mal-lookup (REJECTED) dan Jikan (scraping MAL) membawa risiko ToS; sementara MangaBaka/TMDB/MAL/AniList masing-masing punya batas non-komersial yang akan dilanggar seketika bila aplikasi dimonetisasi. Kedua hal ini butuh keputusan Agent 11 + owner, bukan keputusan teknis.

**Catatan Stage 1:** 3 risiko terbesar TIDAK berubah. Dua risiko baru ditambahkan ke register: **R13** (larangan pelatihan ML/AI dari konten TMDB — relevan untuk F01/F17/F27) dan **R14** (Kitsu Terms §1.3 melarang commercial use/derivative works — memperluas R4 ke Kitsu). R7 naik urgensinya karena tenggat cursor 2026-12-26 tinggal 20 hari.

---

## 15. Pemetaan provider → fitur (F01–F30)

| Fitur | Provider utama | Provider pendukung / catatan |
|---|---|---|
| F10 Metadata Enrichment | MangaBaka (manga), TMDB (TV) | Kitsu (anime, episode); AniList DITAHAN (§1.1) |
| F11 Anime Catalog | Kitsu (JSON:API), Shikimori/Bangumi (sekunder) | Jikan fallback (restricted); AniList DITAHAN |
| F12 Anime Tracker Hub | MAL v2, Kitsu, Shikimori, Bangumi (OAuth milik BacaBareng) | AniList DITAHAN; tracker repo sudah ada (§11) |
| F13 Seasonal Anime Calendar | Kitsu (`filter[year]`, `status`), MAL seasonal, Bangumi `/calendar` | AniList `AiringSchedule` DITAHAN |
| F14 Episode Tracking | Kitsu `/episodes`, Bangumi `/v0/episodes` | MAL/AniList hanya angka progres, bukan katalog episode |
| F15 Anime Watchlist | Local-first + sync ke tracker OAuth (MAL/Kitsu/dll.) | TVmaze tidak punya watchlist gratis |
| F16 Airing Notifications | Kitsu/Bangumi (airdate) + TVmaze `/schedule` | Butuh job berkala + izin `POST_NOTIFICATIONS` (Agent 11) |
| F17 Anime Recommendation Engine | Kitsu (kategori/relasi), TMDB `/recommendations` (TV) | Jikan `/recommendations` (restricted); tidak ada engine khusus |
| F18 Anime–Manga Relationships | MangaBaka (ID lintas provider) | AniList `relations` + `idMal` DITAHAN; Kitsu cross-source mapping |
| F19 Drama Catalog | **TVmaze (pertama)**, TMDB (kedua) | Bangumi subject type 6 (sekunder, Mandarin-sentris) |
| F20 Drama Episode Tracker | TVmaze (episode/season), TMDB (season/episode) — local-first | TVmaze Premium TIDAK dipakai untuk sync |
| F21 Drama Release Calendar | TVmaze `/schedule`, TMDB `air_date` | Bangumi `/calendar` (sekunder) |
| F22 Drama Watchlist | Local-first (+ TMDB v4 account lists bila owner menghendaki) | — |
| F23 Drama Provider Integration | TVmaze + TMDB | Lihat §12 urutan 1–2 |
| F24 Multi-Season Management | TVmaze (`/seasons`, alternate lists), TMDB (`/tv/{id}/season/{n}`) | — |
| F26 Universal Search | TVmaze + TMDB + Kitsu + MangaBaka (per jenis media) | Debounce + cancel + dedup di adapter (Agent 07) |
| F27 Cross-Media Recommendations | TMDB + MangaBaka (ID lintas provider) | — |
| F30 Multi-Provider Availability | TMDB `/watch/providers` (per region) | Bedakan metadata vs legal availability; TVmaze tidak memberi data streaming |

Fitur yang **tidak** tercakup provider mana pun di daftar ini: tidak ada. Yang tidak tercakup adalah **playback video** — sengaja di luar cakupan (DECISIONS.md #19: tanpa pemutar video; TASK_2 guardrail 6: tanpa scraping video/DRM/paywall).

---

## 16. Metode, batasan & yang belum terverifikasi (diperbarui Stage 1)

- **Metode:** baca docs resmi via `browser.open` (fetch teks halaman) + `browser.search` untuk menemukan URL docs resmi dan mengonfirmasi isi halaman yang gagal render. Halaman yang dibaca langsung penuh Stage 0 + Stage 1: AniList ToS, AniList auth, AniList rate limiting, MAL API v2 reference, MAL authorization reference, MAL API License and Developer Agreement, TMDB Getting Started + Rate Limiting + API Terms of Use (penuh), TVmaze API (penuh, 611 baris, dibaca ulang Stage 1), Shikimori API doc (bagian info + restrictions + requirements + user_rates) + panduan OAuth Shikimori, MangaBaka rate-limits + license-and-attribution + OAuth reference + concepts, Bangumi api repo README + `docs-raw/How-to-Auth.md` + `docs-raw/user agent.md` (mentah), Jikan docs (fetch gagal render — isi dikonfirmasi dari indeks resmi docs), Kitsu mirror (penuh, 6.979 baris).
- **Keterbatasan verifikasi — status Stage 1:**
  - **TERTUTUP — AniList auth:** rincian grant OAuth kini terverifikasi langsung dari `docs.anilist.co/guide/auth/` (tanpa scope, tanpa refresh, token 1 tahun, tanpa PKCE yang dinyatakan). Tidak lagi mengandalkan arsip.
  - **TERTUTUP — AniList rate limiting:** dibaca ulang penuh; banner degraded 30/menit masih tampil; tidak ada perubahan.
  - **TERTUTUP — kalimat otorisasi AniList:** dikonfirmasi TIDAK ADA di halaman ToS resmi saat ini (dibaca penuh 34 baris); tanggal update 2026-08-18 tidak tampil di halaman — hanya dikuatkan arsip referensi (lihat §1.1).
  - **TETAP TERBUKA — Kitsu Apiary (`https://kitsu.docs.apiary.io/`) gagal di-fetch 2026-12-06 (HTTP 502, percobaan ke-4).** Jangan fetch ulang tanpa alasan — Apiary tampak mati; sumber verifikasi adalah mirror `hummingbird-me.github.io/api-docs` (OpenAPI yang di-render, terverifikasi penuh Stage 1). **Stage 4 wajib cek ulang mirror/OpenAPI sebelum membangun adapter** dan mengoreksi dokumen ini bila ada perbedaan.
  - **TETAP TERBUKA — Kitsu Terms:** fetch langsung `https://kitsu.app/terms` gagal render (JS-gated); isi §1.3 dikonfirmasi dari indeks resmi halaman (crawl 3 hari lalu). Bila Stage 4 butuh kutipan pasal lain dari Terms Kitsu, baca via browser live atau salinan teks Terms.
  - **TETAP TERBUKA — Jikan docs:** halaman `https://docs.api.jikan.moe/` gagal render (error aplikasi Redocly) saat di-fetch 2026-12-06; angka limit + caching dikonfirmasi dari indeks resmi docs. Stage 4 wajib buka ulang halaman docs sebelum membangun adapter Jikan (bila disetujui).
  - **Angka limit MAL (1000 req/jam, ≤1 req/detik) dan Kitsu (60 req/menit) berasal dari pihak ketiga** — docs resmi tidak mempublikasikannya. Ditulis sebagai "tidak terverifikasi resmi" dan tidak boleh dijadikan SLA. **Tambahan Stage 1:** docs MAL sendiri bertentangan soal umur access token (tabel "One hour" vs contoh `expires_in: 2415600`) — wajib tes empiris Stage 4.
  - **Umur refresh token Shikimori tidak dinyatakan** di panduan OAuth resmi → tidak terverifikasi.
  - **Harga komersial TMDB ($149/bulan)** berasal dari pernyataan staf di forum TMDB, bukan halaman harga resmi — ditandai tidak terverifikasi sebagai harga resmi.
  - **Harga agregator oanor untuk Bangumi** adalah harga proxy pihak ketiga — BUKAN harga Bangumi; tidak dipakai sebagai fakta Bangumi.
  - **Lisensi gambar** hampir semua provider tidak dinyatakan di docs API — dicatat "tidak terverifikasi", diputuskan Agent 11.
  - **Tidak ada pengujian live** (tidak ada request API yang dikirim, tidak ada akun yang dibuat, tidak ada konektor yang dibangun) — sesuai tugas Stage 0/1 (riset saja). Angka limit adalah klaim docs, bukan hasil ukur.
- **Tanggal cek:** semua pengecekan 2026-12-06 (Stage 0 dan verifikasi ulang Stage 1 di hari yang sama). Docs bisa berubah — Stage 4 wajib cek ulang halaman resmi sebelum implementasi tiap adapter, dan perbarui tanggal cek di dokumen ini.
- **Bahasa docs:** Shikimori (Inggris, komunitas Rusia), Bangumi (Mandarin + Inggris di repo docs), Kitsu (Inggris), MAL (Inggris), AniList (Inggris), TMDB (Inggris), TVmaze (Inggris), MangaBaka (Inggris).

---

## 17. Daftar sumber (URL resmi per provider)

| Provider | URL sumber utama |
|---|---|
| AniList docs | https://docs.anilist.co/ |
| AniList ToS | https://docs.anilist.co/guide/terms-of-use |
| AniList rate limiting | https://docs.anilist.co/guide/rate-limiting |
| AniList GraphQL endpoint | https://graphql.anilist.co |
| AniList GraphiQL | https://anilist.co/graphiql |
| MAL API v2 reference | https://myanimelist.net/apiconfig/references/api/v2 |
| MAL API License and Developer Agreement | https://myanimelist.net/static/apiagreement.html |
| MAL API endpoint | https://api.myanimelist.net/v2 |
| Jikan docs | https://docs.api.jikan.moe/ |
| Jikan situs | https://jikan.moe/ |
| Kitsu docs (Apiary) | https://kitsu.docs.apiary.io/ |
| Kitsu docs (mirror) | https://hummingbird-me.github.io/api-docs/ |
| Kitsu OpenAPI | https://github.com/hummingbird-me/api-docs |
| Kitsu endpoint | https://kitsu.app/api/edge |
| Kitsu Terms | https://kitsu.app/terms |
| Shikimori API doc | https://shikimori.one/api/doc |
| Shikimori GraphQL doc | https://shikimori.one/api/doc/graphql |
| Shikimori OAuth guide | https://shikimori.one/oauth |
| Bangumi API docs (repo resmi) | https://github.com/bangumi/api |
| Bangumi endpoint | https://api.bgm.tv |
| MangaBaka developers | https://mangabaka.org/developers |
| MangaBaka rate limits & caching | https://mangabaka.org/developers/concepts/rate-limits-and-caching |
| MangaBaka license & attribution | https://mangabaka.org/developers/concepts/license-and-attribution |
| MangaBaka concepts | https://mangabaka.org/developers/concepts |
| MangaBaka endpoint | https://api.mangabaka.org |
| MangaBaka OpenAPI | https://mangabaka.org/api.json |
| TMDB developer docs | https://developer.themoviedb.org/docs |
| TMDB rate limiting | https://developer.themoviedb.org/docs/rate-limiting |
| TMDB API key registration | https://www.themoviedb.org/documentation/api |
| TMDB endpoint | https://api.themoviedb.org/3 |
| TVmaze API docs | https://www.tvmaze.com/api |
| TVmaze endpoint | https://api.tvmaze.com |
| Skill TMDB (workspace) | `~/workspace/skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-tmdb/SKILL.md` |
| Skill anime / Jikan (workspace) | `~/workspace/skills-all/openclaw-easy/learned/anime/SKILL.md` |
| Skill mal-lookup (workspace) | `~/workspace/skills-all/openclaw-easy/learned/mal-lookup/SKILL.md` |
| AniList auth (BARU Stage 1) | https://docs.anilist.co/guide/auth |
| MAL authorization reference (BARU Stage 1) | https://myanimelist.net/apiconfig/references/authorization |
| TMDB API Terms of Use (BARU Stage 1) | https://www.themoviedb.org/documentation/api/terms-of-use |
| MangaBaka OAuth reference (BARU Stage 1) | https://mangabaka.org/developers/concepts/oauth-reference |
| MangaBaka sync guide (BARU Stage 1) | https://mangabaka.org/developers/guides/sync-a-library |
| Shikimori OAuth guide (BARU Stage 1) | https://shikimori.one/oauth |
| Bangumi auth doc mentah (BARU Stage 1) | https://raw.githubusercontent.com/bangumi/api/master/docs-raw/How-to-Auth.md |
| Bangumi User-Agent doc mentah (BARU Stage 1) | https://raw.githubusercontent.com/bangumi/api/master/docs-raw/user%20agent.md |
| Arsip referensi AniList ToS 2026-08-18 (BARU Stage 1) | https://github.com/grinv/anilist-mcp-server/blob/HEAD/docs/api-references.md |

---

## 18. Keputusan yang dibutuhkan (untuk koordinator Agent 00 → owner)

1. **AniList:** apakah owner meminta Agent 11 mengkaji jalur izin (kontak `contact@anilist.co` oleh owner) — atau AniList dicoret dari katalog/tracking baru dan tracker lama dibiarkan apa adanya? (Blokir Stage 4 untuk AniList sampai diputuskan.) **Catatan Stage 1:** kalimat otorisasi "may be authorized on request" **tidak ada di ToS resmi yang berlaku** — jadi tidak ada jalur izin yang dijanjikan ToS; bila owner menghubungi AniList, itu meminta pengecualian BARU, bukan mengaktifkan klausul yang ada.
2. **Aplikasi OAuth BacaBareng sendiri** (MAL, Shikimori, Bangumi, MangaBaka): apakah owner mendaftarkan sekarang, atau Stage 4 dimulai dari TVmaze/TMDB saja yang tidak butuh OAuth? (Tanpa ini, tracker OAuth tidak bisa diperluas.) **Catatan Stage 1:** Kitsu dikeluarkan dari daftar ini — pendaftaran aplikasi Kitsu belum diimplementasikan, tidak ada yang bisa didaftarkan owner.
3. **Akun + API key TMDB:** apakah owner membuat akun TMDB dan meminta kunci (gratis, non-komersial)? (Gate urutan 2.)
4. **Monetisasi:** apakah BacaBareng akan tetap tanpa monetisasi? (Menentukan status MangaBaka CC BY-NC-SA, TMDB non-komersial, MAL komersial, AniList <$150/bulan — **ditambah Stage 1: Kitsu Terms §1.3 melarang commercial use/derivative works tanpa izin tertulis**.)
5. **Kitsu GraphQL vs JSON:API:** adapter Kitsu Stage 4 memakai JSON:API edge yang terdokumentasi (rekomendasi Stage 1, lihat §4.1) atau mempertahankan GraphQL yang dipakai repo? (Keputusan Agent 01/03 + koordinator — rekomendasi dokumen ini kini tegas: JSON:API edge untuk adapter baru.)
6. **mal-lookup:** dikonfirmasi tetap REJECTED (tidak butuh tindakan owner kecuali Agent 11 memutuskan sebaliknya dengan dasar tertulis).
7. **BARU Stage 1 — Batas pelatihan ML/AI dari konten TMDB:** apakah mesin rekomendasi (F01/F17/F27) dirancang tanpa melatih model dari konten TMDB (larangan API Terms §1.C), atau data TMDB tidak dipakai sama sekali untuk rekomendasi? (Keputusan Agent 11 + koordinator di Stage 4.)
8. **SUDAH DIPUTUSKAN owner 2026-12-06 21:26 WIB — SEC-01 DIBIARKAN ("biarin saja hardcode itu").** Bukan lagi keputusan terbuka: CLIENT_SECRET hardcoded di Bangumi/Hikka/Kitsu/ShikimoriApi tidak dirotasi/dihapus. Dicatat di sini agar tidak dibuka lagi tanpa perintah owner baru.
9. **BARU Stage 1 — Tenggat operasional MangaBaka 2026-12-26:** cursor library lama berhenti berfungsi 2026-12-26 00:00 UTC (20 hari lagi). Bukan keputusan owner, tapi tenggat yang harus masuk rencana Stage 4 (Agent 08/04).

---

## 18.1 Kontrak data per provider yang approved / needs credentials (Stage 1)

Bagian ini mendefinisikan, per provider yang boleh dipakai Stage 4, **kepemilikan data, atribusi, cache TTL, rate limit, user consent, dan penanganan API key/secret**. Ini adalah kontrak yang harus dipenuhi adapter Stage 4; bukan implementasi. **Tanpa hardcode BARU** — kredensial baru hanya lewat secure storage / BuildConfig secret via CI (DECISIONS.md #11, TASK_2 guardrail 8). SEC-01 lama dibiarkan atas perintah owner (lihat §18 butir 8) dan TIDAK menjadi preseden untuk kredensial baru.

### TVmaze — approved

| Aspek | Kontrak |
|---|---|
| Data ownership | Data milik TVmaze + kontributor komunitas; BacaBareng hanya menampilkan + cache lokal. Lisensi **CC BY-SA 4.0** (boleh komersial, ShareAlike). |
| Atribusi | Wajib kredit TVmaze sebagai sumber — tautan balik dari dalam aplikasi (mis. via URL di API / layar Tentang). |
| Cache TTL | Output API di-cache load balancer 60 menit; `/schedule/full` + `/shows` index 24 jam. Klien: cache tampil 60 menit; **gambar boleh di-cache tanpa batas** (URL gambar tidak pernah berubah isinya). Sinkronisasi inkremental via `/updates/shows` + `/shows?page=` (maks. 250/halaman). |
| Rate limit | **Minimal 20 req/10 dtk per IP**; 429 → backoff beberapa detik lalu retry. Jangan biarkan >1 koneksi idle terbuka (IP bisa di-block). |
| User consent | Tidak ada akun pengguna di tier gratis → **tidak ada data pengguna yang dikirim**. Tracking (F20–F22) local-first; sync akun TVmaze butuh Premium — bukan bagian Stage 4 tanpa perintah owner. |
| API key/secret | **Tidak ada.** Tanpa kunci, tanpa signup. |

### MangaBaka — approved (katalog) / needs credentials (library sync)

| Aspek | Kontrak |
|---|---|
| Data ownership | Data orisinal MangaBaka: **CC BY-NC-SA 4.0** (non-komersial + atribusi + ShareAlike). Data pihak ketiga (AniList/MAL/MangaDex/dll.) ikut ToS masing-masing provider — wajib diikuti saat dipakai. |
| Atribusi | Kredit **MangaBaka DAN provider asal data** — tautan di footer/README/About, atau tautan ke series di MangaBaka di samping data sendiri. |
| Cache TTL | Hanya GET 200 tanpa auth yang di-cache CDN (masa per endpoint di referensi API; CDN boleh sajikan salinan ≤60 dtk lewat kedaluwarsa). `/my` + tulis tidak pernah di-cache. **Untuk seluruh katalog: unduh data dumps, jangan crawl API.** Sync library via feed cursor (`GET /v2/my/library/changes`, maks. 1000); poll latar belakang maks. tiap 15 menit; satu sync per pengguna dalam satu waktu; simpan cursor hanya setelah halaman diterapkan (ideal dalam transaksi lokal yang sama). |
| Rate limit | Search 30 req/menit (burst 5); Default 180 req/menit (burst 5); per IP (IPv6 per /64); CDN HIT tidak dihitung; 429 + `Retry-After: 10`. |
| User consent | Sync library hanya dengan **OAuth token pengguna (scope `library.read`, selalu sertakan `openid`)** atau PAT pengguna (`x-api-key`). Token milik pengguna, bukan kunci global. Data aktivitas pengguna (`/v2/my/activity`) adalah data pribadi — jangan cache di tempat yang bisa dibaca pihak lain; hapus bersama data pengguna lainnya. |
| API key/secret | OAuth: PKCE **S256 wajib**; access 7 hari; refresh 365 hari dengan rotasi (token lama yang sudah dihentikan mencabut semua token — simpan refresh token baru di setiap refresh). Client ID/Secret aplikasi BacaBareng di secure storage; **tidak ada dynamic client registration** (daftar manual). |

### TMDB — needs credentials

| Aspek | Kontrak |
|---|---|
| Data ownership | Konten TMDB milik TMDB/kontributor; lisensi non-eksklusif, non-transferable, non-sublicensable. **Dilarang:** menjual/memberi sublisensi API/konten, memakai TMDB sebagai image hosting iklan, membuat turunan dari API/konten, memakai konten untuk **melatih ML/AI** (API Terms §1.C). Bila lisensi berakhir/dicabut: **wajib segera berhenti memakai dan menghapus semua konten TMDB termasuk cache** (§1.D). |
| Atribusi | Wajib logo TMDB (kurang menonjol dari branding sendiri) + notice persis: *"This [website, program, service, application, product] uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB"* — tampilkan secara prominen di aplikasi (layar Tentang + di mana data TMDB tampil). |
| Cache TTL | **Maks. 6 bulan** (API Terms §1.C). Rencanakan job refresh berkala; tampilkan label kesegaran bila memakai cache. |
| Rate limit | Batas atas lunak **~40 req/detik**, bisa berubah sewaktu-waktu; hormati `429`. Tanpa kuota harian tetap, tanpa SLA — timeout + retry + degradasi elegan. |
| User consent | Fitur akun pengguna TMDB (list/favorit/rating/watchlist) butuh sesi pengguna v4 + persetujuan eksplisit pengguna; katalog publik tidak butuh data pengguna. |
| API key/secret | Kunci milik BacaBareng (owner membuat akun → Settings → API → terima terms). **Pilih API Read Access Token v4 (Bearer)** — lebih aman daripada `api_key` di URL (URL tercatat di log). Simpan via secure storage/BuildConfig secret; jangan hardcode; jangan letakkan kunci di URL. |

### MyAnimeList — needs credentials

| Aspek | Kontrak |
|---|---|
| Data ownership | "MyAnimeList Content" milik MAL/pengguna; lisensi terbatas, revocable, non-transferable, non-sublicensable, hanya untuk aplikasi yang disetujui. **Dilarang:** mengubah data MAL tanpa otorisasi tertulis (§3(a)(xii)); mengintegrasikan dengan software/layanan yang tidak diotorisasi tertulis (§3(a)(vii)); meniru UX MAL / menimbulkan kesan aplikasi adalah produk MAL. |
| Atribusi | Boleh memakai Company Marks **hanya untuk mengatribusikan MAL sebagai sumber** (mis. "authorized by MyAnimeList"). |
| Cache TTL | Tidak ada TTL resmi → **tidak terverifikasi**. Perjanjian §3(c): **dilarang menyimpan/memproses data pribadi pengguna MAL di sisi server**; sisi klien hanya selama wajar untuk fungsi aplikasi. Bila konten MAL dihapus/ditangguhkan, wajib dihapus/diubah **dalam 24 jam** setelah permintaan (§3(e)). |
| Rate limit | **Tidak dipublikasikan** (hanya 403 "DoS detected etc."). Cache agresif + backoff pada 429/403; jangan jadikan angka komunitas sebagai SLA. |
| User consent | Login **wajib lewat framework OAuth MAL** (§3(d)) — jangan membuat form login MAL sendiri / jangan meminta password pengguna MAL. Scope `write:users`. Wajib beri tahu MAL saat rilis + upgrade besar; MAL berhak me-review dan menolak aplikasi (§4(b)). |
| API key/secret | Client ID 32 karakter + Client Secret 64 karakter, milik aplikasi BacaBareng sendiri (daftar di `myanimelist.net/apiconfig`). **Client ID = security key: dilarang dibagikan ke pihak ketiga, wajib dijaga** (§2(a)). PKCE hanya `plain`. Baca `expires_in` dari respons (docs bertentangan: tabel "One hour" vs contoh 28 hari — lihat §2); refresh pada 401 `invalid_token`. Simpan via secure storage; jangan hardcode. |

### Kitsu — needs credentials (tracking) / baca katalog tanpa kunci

| Aspek | Kontrak |
|---|---|
| Data ownership | "Kitsu Content" milik Kitsu/pemasok konten. **Terms §1.3: dilarang commercial use / copy / derivative works tanpa izin tertulis Kitsu.** Tidak ada lisensi data API terpisah. |
| Atribusi | Tidak ada keharusan atribusi API yang dinyatakan di docs → tidak terverifikasi (praktik wajar: tautkan kembali ke Kitsu). |
| Cache TTL | Tidak ada TTL resmi → **tidak terverifikasi**. Data berubah lambat; cache lokal wajar; jangan crawl seluruh katalog (page maks. 20). |
| Rate limit | **Tidak dipublikasikan** (mirror resmi: 0 kemunculan "rate limit"). Fair use, cache agresif, hormati 429. Angka "60 req/menit" dari agregator pihak ketiga tidak terverifikasi. |
| User consent | Tracking butuh OAuth2 pengguna. **Jangan memakai password grant** (meminta password pengguna) — pakai authorization code flow. Konten NSFW/R18 disembunyikan untuk request tanpa auth dan akun dengan NSFW dimatikan. |
| API key/secret | **Tidak ada registrasi aplikasi** (belum diimplementasikan Kitsu) — pakai pasangan default per docs + authorization code flow. Adapter baru memakai **JSON:API edge** (`https://kitsu.app/api/edge`), bukan GraphQL repo yang tak terdokumentasi (lihat §4.1). |

### Shikimori — needs credentials

| Aspek | Kontrak |
|---|---|
| Data ownership | Data Shikimori; ketentuan komersial/lisensi data **tidak terverifikasi** di docs API — jangan asumsikan bebas; klarifikasi sebelum konteks komersial. **"Please do not parse the main site. Fetch all necessary data via API."** |
| Atribusi | Tidak ada keharusan atribusi yang dinyatakan → tidak terverifikasi. |
| Cache TTL | Tidak ada TTL resmi → **tidak terverifikasi**. |
| Rate limit | **5 req/detik dan 90 req/menit** (bagian Restrictions docs resmi). |
| User consent | OAuth2 saja (metode lain deprecated/dihapus). Scope `user_rates` untuk ubah list. **Access token hanya 1 hari** — refresh harus andal; umur refresh token tidak dinyatakan. |
| API key/secret | Aplikasi OAuth BacaBareng sendiri (client id + secret). **User-Agent wajib berisi nama aplikasi OAuth yang terdaftar** — jangan tiru browser; IP bisa di-ban bila UA salah/hilang. UA wajib juga pada panggilan `/oauth/token`. |

### Bangumi — needs credentials

| Aspek | Kontrak |
|---|---|
| Data ownership | Data Bangumi; ketentuan komersial/lisensi data **tidak terverifikasi** di docs — jangan asumsikan bebas; klarifikasi sebelum konteks komersial. |
| Atribusi | Tidak ada keharusan atribusi yang dinyatakan → tidak terverifikasi. |
| Cache TTL | Tidak ada TTL resmi → **tidak terverifikasi**. |
| Rate limit | **Angka tidak dipublikasikan**; server menegakkan rate limiting (Redis-backed) + validasi User-Agent; HTTP `429` ada. Praktik komunitas (jeda ~200 ms, konkurensi ≤6) **bukan SLA**. |
| User consent | OAuth2 Authorization Code grant. Code berlaku 60 detik; **access token 7 hari**; refresh dengan rotasi; scope belum diimplementasikan. v0 melarang token via query string — wajib header `Authorization: Bearer`. |
| API key/secret | Aplikasi OAuth BacaBareng sendiri (client id + secret). **User-Agent wajib** berformat: ID personal developer + nama aplikasi + versi (bila didistribusikan) + homepage proyek (bila open source); UA default library bisa diblokir; jangan pakai `database`, `Bangumi/1.0`, `Bangumi/1.3.13.0`. |

### AniList & Jikan — restricted (bukan bagian kontrak di atas)

- **AniList:** tidak ada kontrak data — pemakaian baru **DITAHAN** sampai keputusan izin (§1.1, §18 butir 1). Bila kelak diizinkan: tanpa scope, tanpa refresh, token 1 tahun, tanpa PKCE yang dinyatakan; dilarang dipakai sebagai backup/penyimpanan; dilarang hoarding; rate limit 90/menit (degraded 30/menit); komersial >$150/bulan butuh lisensi.
- **Jikan:** tidak ada kontrak data — hanya fallback metadata read-only bila disetujui Agent 11 (§3.1). Limit 3 req/detik, 60 req/menit; cache server 24 jam; tanpa auth; tidak pernah untuk tracking.

---

## 19. Verifikasi Stage 1

**Tanggal cek:** 2026-12-06 (hari yang sama dengan Stage 0; semua halaman resmi di-fetch ulang + dibaca penuh pada hari ini, WIB — jam UTC crawl dicatat per halaman).
**Pelaksana:** Agent 09 (pemilik dokumen ini). **Cakupan:** verifikasi ulang 3 klaim kunci Stage 0 + penutupan celah §16 + penyelesaian D-03 + pembaruan semua tabel 13 butir + klasifikasi akhir + kontrak data (§18.1) + risk register (§14). **Tidak ada** implementasi kode, commit/push, akun yang dibuat, API key yang dibuat, secret yang disimpan, atau provider yang dihubungi.

### 19.1 Apa yang diverifikasi ulang (dengan hasil)

| # | Yang diverifikasi | Hasil Stage 1 |
|---|---|---|
| V1 | AniList ToS §5 melarang tracker pesaing | **TERKONFIRMASI** — dibaca langsung penuh (34 baris, crawl 2026-12-06 14:10 UTC). Kutipan persis di §1.1 |
| V2 | Kalimat "may be authorized on request" di ToS AniList | **TERKONFIRMASI TIDAK ADA** di halaman resmi saat ini; hanya ada di mirror lama + kutipan lama. Tanggal update 2026-08-18 tidak tampil di halaman — dikuatkan arsip referensi (anilist-mcp-server, commit AniList/docs `b6177f5`) |
| V3 | MAL §2(a) melarang berbagi Client ID | **TERKONFIRMASI** — dibaca langsung penuh (crawl 2026-06-20; halaman terakhir diubah 2019-08-08). Kutipan persis di §2.1 |
| V4 | TMDB rate limit (40 req/10 dtk dinonaktifkan 2019-12-16; ~40 req/detik) | **TERKONFIRMASI** — dibaca langsung penuh (crawl 2026-12-06 14:11 UTC; halaman diperbarui 2025-10-20). Kutipan persis di §7 |
| V5 | Auth AniList (PKCE? refresh? scope? umur token?) | **TERTUTUP** — diverifikasi langsung dari `docs.anilist.co/guide/auth` (bukan arsip): tanpa scope, tanpa refresh, token 1 tahun, tanpa PKCE yang dinyatakan; grant Authorization Code + Implicit |
| V6 | Rate limit AniList (90/menit, degraded 30/menit) | **TERKONFIRMASI, tanpa perubahan** — banner degraded masih tampil |
| V7 | Kitsu Apiary | **TETAP GAGAL — HTTP 502, percobaan ke-4** (tidak dicoba lagi). Mirror resmi terverifikasi penuh (6.979 baris) sebagai pengganti |
| V8 | Kitsu GraphQL vs JSON:API | **DIPUTUSKAN (rekomendasi): JSON:API edge** — pencarian penuh mirror: 0 kemunculan "graphql"; 0 kemunculan "rate limit". GraphQL repo tak terdokumentasi resmi |
| V9 | Limit MAL / Kitsu / Bangumi / Shikimori di docs resmi | MAL: tetap tidak dipublikasikan. Kitsu: tetap tidak dipublikasikan (mirror 0 hit). Bangumi: tetap tidak dipublikasikan (server menegakkan, Redis-backed). Shikimori: 5 rps / 90 rpm terkonfirmasi ulang |
| V10 | Umur token MAL | **KOREKSI:** docs resmi bertentangan dengan dirinya sendiri — tabel "One hour" vs contoh respons `expires_in: 2415600` (28 hari); refresh 1 bulan. Wajib tes empiris Stage 4 |
| V11 | Umur token Shikimori / Bangumi / MangaBaka | Shikimori: access 1 hari (refresh tidak dinyatakan). Bangumi: access 7 hari, code 60 dtk, scope belum diimplementasikan. MangaBaka: access 7 hari, refresh 365 hari (rotasi keras), PKCE S256 wajib, `openid` wajib |
| V12 | TMDB API Terms of Use | **BARU dibaca penuh** — larangan pelatihan ML/AI (§1.C), larangan cache >6 bulan, kewajiban hapus semua konten bila lisensi berakhir (§1.D), teks atribusi persis (§3) |
| V13 | Kitsu Terms §1.3 | **BARU terverifikasi** (indeks resmi; fetch langsung gagal render) — commercial use / derivative works dilarang tanpa izin tertulis |
| V14 | TVmaze (seluruh halaman) | **TERKONFIRMASI, tanpa perubahan** — dibaca ulang penuh 611 baris |
| V15 | MangaBaka rate limit + lisensi + cursor 2026-12-26 | **TERKONFIRMASI, tanpa perubahan** — cursor expiry dikonfirmasi ulang dari guide resmi (tenggat 20 hari) |
| V16 | Jikan limit + caching | **TERKONFIRMASI dari indeks resmi docs** (halaman docs gagal render — Redocly): 3 req/dtk, 60 req/menit, harian unlimited, cache 24 jam |
| V17 | Bangumi User-Agent + auth | **TERKONFIRMASI dari docs mentah resmi** — UA wajib memuat ID developer + nama aplikasi + versi + homepage; auth code 60 dtk, token 7 hari |
| V18 | Diskrepansi D-03 (jumlah tracker) | **TERSELESAIKAN — 12 tracker** (lihat §11.0). "13 layanan" Agent 12 = menghitung direktori `model/` sebagai layanan |
| V19 | Skill TMDB ("40 req / 10 dtk") | **TERKONFIRMASI KADALUWARSA** — limit lama dinonaktifkan 2019-12-16 (docs resmi). Skill adalah CLI agen, bukan adapter aplikasi |

### 19.2 Apa yang berubah vs Stage 0

1. **Klasifikasi TIDAK BERUBAH** untuk semua provider: TVmaze approved; MangaBaka katalog approved / sync needs credentials; TMDB needs credentials; MAL/Kitsu/Shikimori/Bangumi needs credentials; AniList restricted; Jikan restricted; mal-lookup REJECTED. Tidak ada verifikasi Stage 1 yang membuktikan sebaliknya.
2. **Urutan integrasi §12 TIDAK BERUBAH** (TVmaze → TMDB → MangaBaka v2 → tracker OAuth MAL→Kitsu→Shikimori→Bangumi).
3. **Koreksi eksplisit (diringkas):**
   - **Koreksi Stage 1 — AniList:** kalimat otorisasi atas permintaan dipastikan tidak ada di ToS berlaku; tanggal 2026-08-18 tidak tampil di halaman resmi (hanya arsip referensi). Auth AniList kini terverifikasi dari halaman resmi, bukan arsip.
   - **Koreksi Stage 1 — MAL:** docs auth resmi bertentangan soal umur access token (tabel 1 jam vs contoh 28 hari); adapter wajib baca `expires_in` + refresh pada 401.
   - **Koreksi Stage 1 — Kitsu:** (a) pendaftaran aplikasi OAuth **belum diimplementasikan** — "daftarkan aplikasi Kitsu sendiri" tidak bisa dilakukan; (b) Client ID Kitsu di repo **bukan dari upstream Mihon** melainkan pasangan default publik docs Kitsu; (c) status komersial berubah dari "tidak terverifikasi" menjadi **terbatas — Terms §1.3 melarang commercial use/derivative works tanpa izin tertulis**; (d) GraphQL repo dipastikan tak terdokumentasi resmi (0 hit di mirror) — rekomendasi tegas: JSON:API edge untuk adapter baru.
   - **Koreksi Stage 1 — TMDB:** teks notice atribusi resmi berbeda dari kutipan Stage 0 (lihat §7); **larangan pelatihan ML/AI** dari konten TMDB adalah temuan baru (relevan F01/F17/F27); kewajiban hapus semua konten bila lisensi berakhir.
   - **Koreksi Stage 1 — Jikan:** halaman docs gagal render saat fetch; angka dikonfirmasi dari indeks resmi docs, bukan dari halaman yang dibaca langsung.
   - **Koreksi Stage 1 — Bangumi:** syarat User-Agent lebih spesifik dari yang ditulis Stage 0 (ID developer + nama aplikasi + versi + homepage).
   - **Koreksi Stage 1 — D-03:** jumlah tracker yang benar adalah **12**, bukan 13.
   - **Koreksi Stage 1 — MangaBaka:** ada endpoint multi-pengguna `GET /v2/my/apps/{clientId}/library/changes` (baru diketahui); OAuth reference lengkap kini terverifikasi (PKCE S256, `openid`, rotasi refresh 365 hari).
4. **Risiko baru:** R13 (larangan pelatihan ML/AI TMDB), R14 (Kitsu Terms §1.3 komersial). R7 naik urgensi (tenggat cursor 20 hari).
5. **Bagian baru:** §11.0 (D-03), §18.1 (kontrak data per provider), §19 (bagian ini).

### 19.3 Apa yang masih tidak terverifikasi

- Kitsu Apiary mati (HTTP 502, 4 percobaan) — verifikasi Kitsu bersandar pada mirror + OpenAPI resmi; Stage 4 wajib cek ulang mirror sebelum membangun adapter.
- Kitsu Terms: hanya §1.3 yang dikonfirmasi (indeks resmi); pasal lain belum dibaca langsung (fetch gagal render JS-gated).
- Jikan docs: halaman gagal render; Stage 4 wajib buka ulang sebelum adapter Jikan (bila disetujui).
- Umur refresh token Shikimori tidak dinyatakan di docs resmi.
- Umur access token MAL: docs resmi bertentangan internal — butuh tes empiris Stage 4.
- Limit MAL/Kitsu/Bangumi tetap tidak dipublikasikan resmi (angka komunitas bukan SLA).
- Lisensi gambar hampir semua provider tetap tidak dinyatakan — keputusan Agent 11.
- Ketentuan komersial Shikimori/Bangumi tetap tidak ditemukan di docs yang diverifikasi.
- Harga komersial TMDB ($149/bulan) tetap angka forum, bukan harga resmi.
- Tidak ada pengujian live apa pun (sesuai tugas riset Stage 1).

### 19.4 Keputusan owner yang masih dibutuhkan untuk Stage 2

(Dari §18 — diringkas untuk koordinator; yang sudah diputuskan tidak diulang di sini kecuali sebagai catatan.)

1. **AniList:** coret dari katalog/tracking baru, atau owner menghubungi `contact@anilist.co` untuk meminta pengecualian BARU (ToS berlaku tidak menjanjikan jalur izin)? — **blokir Stage 4 untuk AniList sampai diputuskan.**
2. **Aplikasi OAuth BacaBareng sendiri** (MAL, Shikimori, Bangumi, MangaBaka): didaftarkan sekarang, atau Stage 4 mulai dari TVmaze/TMDB saja? (Kitsu tidak masuk daftar — tidak ada yang bisa didaftarkan.)
3. **Akun + API key TMDB** disiapkan owner? (Gate urutan 2.)
4. **Status monetisasi** (menentukan MangaBaka CC BY-NC-SA, TMDB non-komersial, MAL komersial, AniList <$150/bulan, **Kitsu Terms §1.3**).
5. **Kitsu GraphQL vs JSON:API:** konfirmasi rekomendasi Stage 1 (JSON:API edge untuk adapter baru) oleh Agent 01/03 + koordinator.
6. **Batas pelatihan ML/AI dari konten TMDB** untuk F01/F17/F27 (Agent 11 + koordinator, Stage 4).
7. **Tenggat operasional MangaBaka 2026-12-26** (20 hari): masukkan refresh cursor ke rencana Stage 4 (Agent 08/04) — bukan keputusan owner, tapi butuh penjadwalan.
8. **Catatan — SUDAH DIPUTUSKAN owner 2026-12-06 21:26 WIB:** SEC-01 DIBIARKAN ("biarin saja hardcode itu"); mal-lookup tetap REJECTED. Keduanya bukan keputusan terbuka.
