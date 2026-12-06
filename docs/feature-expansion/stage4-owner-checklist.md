# Stage 4 — Owner Checklist (Pendaftaran Provider)

- **Pemilik dokumen:** Agent 11 — Security, Privacy & Threat Modeling
- **Tanggal:** 2026-12-07 (perintah GAS Stage 4 owner 04:03 WIB)
- **Untuk:** ANDIKA (owner) — semua pendaftaran dilakukan owner lewat alur resmi
  masing-masing provider; agen **tidak** membuat akun, **tidak** meminta secret di
  chat, dan **tidak** menyimpan nilai secret apa pun.
- **Dokumen acuan:** `04-provider-research.md` §13 (checklist kredensial),
  §18.1 (kontrak per provider), `security-privacy-review.md` §7.3 (aturan S1–S10)
  dan §7.4 (matriks keamanan per provider).
- **Aturan penyerahan nilai:** JANGAN kirim Client Secret, API key, atau token
  lewat chat/dokumen. Nilai kredensial masuk ke aplikasi lewat encrypted store
  (in-app entry atau CI secret — mekanisme pastinya diputuskan saat adapter
  dibangun, Stage 4) — bukan lewat dokumen ini. Dokumen ini hanya mencatat
  **apa yang harus didaftarkan**, bukan nilainya.

> **Urutan integrasi yang mengikat (04 §12):** TVmaze → TMDB → MangaBaka v2 →
> OAuth trackers (MAL → Kitsu → Shikimori → Bangumi). Bagian di bawah mengikuti
> urutan itu. TVmaze tidak butuh apa pun dari owner (§1).

---

## 1. TVmaze — tidak ada

Tidak ada akun, kunci, atau pendaftaran. Satu-satunya kewajiban aplikasi adalah
atribusi CC BY-SA 4.0 (tautan balik ke TVmaze di aplikasi). Adapter TVmaze boleh
jalan tanpa gate owner — lihat §9.

## 2. TMDB — akun + API key v3 / Read Access Token v4

**Gate urutan 2 (04 §12). Tanpa ini adapter TMDB tidak boleh dimulai.**

| Langkah | Detail |
|---|---|
| 1. Buat akun TMDB | `https://www.themoviedb.org` — daftar akun biasa (gratis). |
| 2. Buka Settings → API | `https://www.themoviedb.org/settings/api` (jalur: Settings → API). |
| 3. Terima terms | Setujui API Terms of Use TMDB sebelum kunci diterbitkan. BacaBareng memakai TMDB **non-komersial** (tanpa iklan/IAP/donasi/langganan) — bila status ini berubah, perjanjian tertulis dengan TMDB wajib dulu (§7.6 security-privacy-review.md). |
| 4. Isi form aplikasi | Nama aplikasi: **BacaBareng**. Deskripsi penggunaan: aplikasi Android katalog film/TV (drama) non-komersial — katalog + detail + season/episode + availability per region; tanpa streaming, tanpa pemutar video. Bila form meminta URL aplikasi, isi `https://github.com/Cukurikik/BacaBareng`. Isi kolom lain sesuai yang tampil di halaman — jangan isi kredensial lain. |
| 5. Terima kunci yang diterbitkan | TMDB menerbitkan **dua** kredensial untuk aplikasi yang sama: **API Key v3** (32 karakter hex, dipakai sebagai `?api_key=`) dan **API Read Access Token v4** (JWT panjang, dipakai sebagai header `Authorization: Bearer`). |

**Pilihan yang dipakai adapter (diputuskan Agent 11, §7.4): Bearer v4.**
Alasan: token dikirim lewat header, bukan query string (aturan S6 — URL tercatat
di log); v3 `?api_key=` dilarang dipakai adapter. Simpan token v4 di encrypted
store (S2); jangan hardcode; jangan log.

**Kewajiban lain yang ikut kunci ini:** tampilkan logo TMDB + notice persis
*"This [website, program, service, application, product] uses TMDB and the TMDB
APIs but is not endorsed, certified, or otherwise approved by TMDB"* di layar
Tentang dan di tempat data TMDB tampil; cache data TMDB maks. 6 bulan lalu
refresh/purge; konten TMDB **dilarang** dipakai untuk melatih ML/AI (API Terms
§1.C) — rekomendasi F01/F17/F27 hanya menampilkan/mengurutkan data apa adanya.

## 3. MyAnimeList — aplikasi di `myanimelist.net/apiconfig`

**Gate urutan 4, pertama (04 §12). Tanpa ini tracker MAL tidak boleh diperluas.**

| Langkah | Detail |
|---|---|
| 1. Buka `https://myanimelist.net/apiconfig` | Login dengan akun MAL owner, lalu **Create ID**. |
| 2. Setujui perjanjian | Setujui **API License and Developer Agreement** (`https://myanimelist.net/static/apiagreement.html`, terakhir diubah 2019-08-08). |
| 3. Pilih jenis aplikasi | **Non-commercial, hobbyist** (bukan komersial — BacaBareng tanpa monetisasi; aplikasi komersial butuh otorisasi tertulis MAL dulu, perjanjian §3(a)(xiv)). |
| 4. Terima kredensial | **Client ID 32 karakter** + **Client Secret 64 karakter**. Secret diterbitkan bersamaan — **jangan dimasukkan ke aplikasi**: aplikasi MAL memakai tukar code client_id-only (keputusan S7 (a), security-privacy-review.md §8.4); owner menyimpan Secret di luar aplikasi, sebagai cadangan untuk backend kelak. |
| 5. Beri tahu MAL saat rilis | **Kewajiban owner (perjanjian §4(b)):** beri tahu MAL saat aplikasi rilis dan saat upgrade besar; MAL berhak me-review dan menolak aplikasi. |

**Yang wajib diingat owner:**

- Client ID adalah **security key** (perjanjian §2(a)): **dilarang dibagikan ke
  pihak ketiga**, wajib dijaga kerahasiaannya, dapat dicabut MAL kapan saja.
- Login pengguna **wajib lewat framework OAuth MAL** — jangan pernah membuat
  form login MAL sendiri / meminta password pengguna MAL (§3(d)).
- Flow: OAuth2 Authorization Code + PKCE **`plain` saja** (MAL tidak mendukung
  S256 — jangan "memperbaiki" ke S256); `state` wajib diverifikasi; scope
  `write:users`.
- Baca `expires_in` dari respons token (docs MAL bertentangan: tabel "1 jam"
  vs contoh 28 hari) — adapter me-refresh pada 401 `invalid_token`, bukan
  mengasumsikan 1 jam.
- Client ID upstream Mihon yang ada di kode saat ini **tidak boleh** dipakai
  untuk adapter baru (S9) — adapter Stage 4 memakai **Client ID** aplikasi
  BacaBareng sendiri dari pendaftaran ini, disimpan di encrypted store;
  Secret-nya tidak pernah masuk aplikasi (keputusan S7 (a) §8.4).
- Sebelum flow tulis MAL dirilis, adapter wajib menguji tukar code
  client_id-only terhadap endpoint resmi MAL — bila server live menolak
  secret kosong, MAL ditahan sampai backend tersedia (§8.4).

## 4. Shikimori — aplikasi OAuth di `shikimori.one/oauth/applications`

**Gate urutan 4 (04 §12).**

| Langkah | Detail |
|---|---|
| 1. Buka `https://shikimori.one/oauth/applications` | Login dengan akun Shikimori owner, daftarkan aplikasi OAuth baru. |
| 2. Terima kredensial | **Client ID + Client Secret** aplikasi BacaBareng sendiri (S9). |
| 3. Catat **nama aplikasi untuk User-Agent** | Docs Shikimori mewajibkan `User-Agent` berisi **nama aplikasi OAuth yang terdaftar** ("Add your Oauth2 Application name to `User-Agent`"). Jangan tiru browser — IP bisa di-ban bila UA salah/hilang. Nama ini harus sama dengan yang didaftarkan di langkah 1; adapter Stage 4 wajib memakai nama itu (bukan sekadar nama paket). |

**Yang wajib diingat owner:**

- OAuth2 saja (metode lain deprecated/dihapus). Scope antara lain `user_rates`.
- **Access token hanya 1 hari** — refresh harus andal; umur refresh token tidak
  dinyatakan di docs (tidak terverifikasi).
- Rate limit resmi: 5 req/detik dan 90 req/menit.
- Jangan parse situs utama Shikimori ("Please do not parse the main site.
  Fetch all necessary data via API."). REST v2 dinyatakan outdated — GraphQL
  diutamakan docs; tulis via v2 `user_rates` masih didokumentasikan.

## 5. Bangumi — aplikasi OAuth di `bgm.tv`

**Gate urutan 4, terakhir (04 §12).**

| Langkah | Detail |
|---|---|
| 1. Daftarkan aplikasi OAuth | Di `bgm.tv` (alur pendaftaran OAuth Bangumi) — login dengan akun Bangumi owner. |
| 2. Terima kredensial | **Client ID + Client Secret** aplikasi BacaBareng sendiri (S9). |
| 3. Siapkan format User-Agent | User-Agent wajib sesuai panduan resmi (`docs-raw/user agent.md`): **ID personal developer + nama aplikasi + versi (bila didistribusikan) + homepage proyek (bila open source)**. Template yang dipakai adapter Stage 4 (ID developer diisi owner dari akun Bangumi-nya): |

```text
<ID-developer-Bangumi>/BacaBareng/<versi> (Android) (https://github.com/Cukurikik/BacaBareng)
```

> Jangan memakai User-Agent seperti `database`, `Bangumi/1.0`, atau
> `Bangumi/1.3.13.0` — server memblokir UA default dan UA yang dilarang itu.
> UA repo saat ini (`Bacabareng v… (com.bacabareng.app)`) memenuhi nama +
> versi, tetapi **belum tentu** memenuhi syarat ID developer + homepage —
> Stage 4 wajib memastikan format final sebelum adapter Bangumi dipakai.

**Yang wajib diingat owner:**

- OAuth2 Authorization Code grant; **code berlaku 60 detik**; access token
  **7 hari**; refresh dengan rotasi; scope belum diimplementasikan.
- **Token dilarang via query string** (v0) — wajib header `Authorization:
  Bearer` (S6).
- Angka rate limit **tidak dipublikasikan** (server menegakkan limit +
  validasi UA; 429 ada). Praktik komunitas (~200 ms antar request,
  konkurensi ≤6) **bukan SLA**.
- Jangan pakai harga proxy pihak ketiga (oanor) sebagai harga Bangumi.

## 6. MangaBaka — library sync (akun + aplikasi OAuth / PAT)

**Gate urutan 3 (04 §12) untuk sync; katalog publik tidak butuh apa pun.**

| Langkah | Detail |
|---|---|
| 1. Buat akun MangaBaka | `https://mangabaka.org` — akun biasa. |
| 2. Daftarkan aplikasi OAuth | `mangabaka.org` → Developers → daftar aplikasi (manual — **tidak ada dynamic client registration**). Alternatif: personal access token (`mb-…`, header `x-api-key`). |
| 3. Scope | **`library.read`** (dan `library.write` bila sync tulis dipakai) + **`openid` wajib** — API memeriksa setiap bearer token terhadap userinfo; token tanpa `openid` mendapat 401 di semua endpoint. |
| 4. PKCE | **S256 wajib** untuk semua klien (termasuk web app dengan secret). |
| 5. Refresh | Refresh token **365 hari**, dihitung ulang tiap refresh; tiap refresh mengembalikan refresh token baru dan **menghentikan yang lama — mengirim refresh token yang sudah dihentikan akan mencabut SEMUA token aplikasi itu untuk pengguna tersebut**. Simpan refresh token baru di setiap refresh. |

**Yang wajib diingat owner:**

- Authorization code 10 menit; access token 7 hari (1 hari bila mengandung
  `mod`); ID token JWT (EdDSA) 10 jam.
- Token OAuth di `Authorization: Bearer`, PAT di `x-api-key` — tertukar = 401,
  keduanya dikirim = 400.
- Search 30 req/menit (burst 5); default 180 req/menit (burst 5); 429 +
  `Retry-After: 10`.
- Data orisinal MangaBaka **CC BY-NC-SA 4.0 (non-komersial)** — bila BacaBareng
  kelak dimonetisasi, status ini ditinjau ulang Agent 11 dulu.
- Untuk seluruh katalog: unduh **data dumps**, jangan crawl API.
- **Tenggat cursor 2026-12-26 — lihat §8.**

## 7. Kitsu — tidak ada yang bisa didaftarkan

**Tidak ada tindakan owner.** Pendaftaran aplikasi **belum diimplementasikan**
Kitsu (docs resmi: *"has not yet been implemented"*). Tracking Stage 4 memakai
**pasangan default per docs + authorization code flow** seperti repo saat ini.

- Baca katalog: tanpa kunci.
- **JANGAN memakai password grant** — password grant meminta password pengguna
  Kitsu; aplikasi mobile tidak boleh meminta password pengguna (pakai
  authorization code flow).
- Adapter baru memakai **JSON:API edge** (`https://kitsu.app/api/edge`), bukan
  GraphQL repo yang tak terdokumentasi (04 §4.1).
- Terms §1.3 melarang commercial use / derivative works tanpa izin tertulis
  Kitsu — tinjau ulang sebelum monetisasi apa pun.

## 8. Tenggat cursor MangaBaka 2026-12-26 — apa yang sebenarnya terpengaruh

**Fakta dari disk (diverifikasi 2026-12-07, bukan dari docs saja):**

- Aplikasi BacaBareng saat ini memakai **MangaBaka v1 saja**:
  `/v1/my/library/{id}` (tambah/hapus/cari/update entri per item),
  `/v1/my/profile`, `/v1/series/search`, `/v1/series/{id}`
  (`MangaBakaApi.kt:239,283`).
- **Tidak ada** pemakaian feed perubahan cursor-based di repo: grep
  `cursor` / `library/changes` / `/v2/my` atas `app/src/main`,
  `data/src/main`, `domain/src/main`, `core/` menghasilkan **0 hit** yang
  relevan (hanya `cursorBrush` UI dan cursor MediaStore yang tidak terkait).
  Aplikasi **tidak pernah memperoleh, menyimpan, atau memakai cursor**
  `/v2/my/library/changes`.

**Artinya, dengan jujur:**

- **Pengguna BacaBareng saat ini TIDAK terpengaruh** oleh tenggat
  2026-12-26 00:00 UTC. Tidak ada cursor lama yang akan berhenti berfungsi
  untuk mereka, karena tidak ada cursor yang dipakai. Tidak ada tindakan
  darurat yang harus dilakukan sebelum tanggal itu untuk pengguna saat ini.
- Tenggat itu **hanya** memengaruhi adapter sync v2 yang **belum ada**:
  bila Stage 4 membangun sync library MangaBaka v2 (Agent 08/04), adapter
  itu **wajib bootstrap cursor baru dari nol** (poll pertama setelah
  Desember / setelah tenggat) — bukan memakai cursor terbitan sebelum akhir
  November 2026, karena cursor seperti itu menjawab 400 setelah tenggat.
  Karena repo tidak punya cursor lama, bootstrap dari nol adalah satu-satunya
  jalur yang tersedia — dan itu jalur yang benar.
- R7 (04 §14) tetap berlaku sebagai risiko rencana Stage 4, bukan sebagai
  insiden pengguna saat ini. Adapter v2 wajib bounded backoff + tidak retry
  400 tanpa henti (400 = client error, bukan untuk di-retry).

## 9. AniList — DITAHAN (tidak ada pendaftaran)

**Tidak ada tindakan owner saat ini, dan tidak ada pendaftaran yang dilakukan
agen.** AniList DITAHAN dari katalog/tracking baru Stage 4 (04 §12, §18 butir 1;
security-privacy-review.md §7.4 baris AniList): ToS AniList melarang pemakaian
data di layanan list/tracker anime-manga pesaing, dan kalimat otorisasi
"may be authorized on request" **tidak ada** di ToS resmi yang berlaku —
tidak ada jalur izin yang dijanjikan ToS.

- Bila owner memutuskan meminta pengecualian, **owner sendiri** menghubungi
  `contact@anilist.co` — agen dilarang menghubungi. Itu meminta pengecualian
  BARU, bukan mengaktifkan klausul yang ada.
- Tracker AniList lama yang ada di repo **tidak diperluas** sampai keputusan
  itu ada.
- Bila kelak diizinkan: tanpa PKCE, tanpa refresh token, tanpa scope; token
  ~1 tahun; `state` menjadi pertahanan CSRF utama; rate limit 90 req/menit
  (saat ini DEGRADED 30 req/menit, tanpa kenaikan limit); komersial
  >$150/bulan butuh lisensi.

## 10. Ringkasan: apa yang owner serahkan, dan kapan

| # | Provider | Yang diserahkan owner | Gate |
|---|---|---|---|
| 1 | TVmaze | — (tidak ada) | — |
| 2 | TMDB | Akun + API key v3 / token v4 (**pakai Bearer v4**) | Urutan 2 |
| 3 | MangaBaka sync | Akun + aplikasi OAuth (atau PAT `mb-…`); scope `library.read` + `openid`; PKCE S256; refresh 365 hari | Urutan 3 |
| 4 | MAL | Aplikasi di `apiconfig` (non-commercial, hobbyist); Client ID 32 (dipakai aplikasi) + Secret 64 (disimpan owner di luar aplikasi, tidak dikirim dari klien); beri tahu MAL saat rilis | Urutan 4 |
| 5 | Kitsu | — (tidak ada yang bisa didaftarkan) | Urutan 4 |
| 6 | Shikimori | Aplikasi OAuth + **nama aplikasi untuk User-Agent**; token 1 hari | Urutan 4 |
| 7 | Bangumi | Aplikasi OAuth; format UA (ID developer + nama + versi + homepage) | Urutan 4 |
| 8 | AniList | DITAHAN — kontak `contact@anilist.co` oleh owner bila diputuskan | — |

**Yang tidak pernah diserahkan lewat chat/dokumen:** nilai Client Secret, API
key, token, atau password apa pun. Bila owner sudah mendaftarkan semuanya,
langkah berikut adalah keputusan Stage 4 tentang cara nilai itu masuk ke
encrypted store (in-app entry atau CI secret) — bukan pengiriman nilai lewat
chat.

---

*Dokumen ini hanya mencatat pendaftaran yang harus dilakukan owner. Tidak ada
nilai secret di dokumen ini — bila ada, itu pelanggaran aturan S1/S3 dan harus
dihapus + dirotasi.*
