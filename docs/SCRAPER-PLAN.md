# Rencana Scraper BacaBareng — Komik / Anime / Drama

Perintah owner ANDIKA 2026-12-06 06:28 WIB: scraper agar komik/anime/drama
**bisa tampil langsung** di aplikasi. Pipeline: PIKIRKAN > RENCANAKAN >
PIKIRKAN > IMPLEMENTASIKAN > TEST > AUDIT > PERBAIKI > TEST AGAIN >
JIKA SUDAH BAGUS > BUILD. Dokumen ini adalah langkah RENCANAKAN
(ditulis 2026-12-06 ~06:35 WIB dari hasil probe 3 agen).

## 1. Keputusan arsitektur (PIKIRKAN)

### 1.1 Sumber bawaan (bundled), bukan ekstensi APK

`AndroidSourceManager` (`app/src/main/java/com/bacabareng/app/source/`)
hanya me-seed `LocalSource`; semua sumber online datang dari APK ekstensi
via `ExtensionManager`/`ExtensionLoader`. Menambah class `HttpSource` saja
**tidak akan membuat apa pun tampil** — sumber harus didaftarkan.

Keputusan: sumber diimplementasikan sebagai `HttpSource` di modul `:app`
(paket `com.bacabareng.app.source.bundled`) dan didaftarkan di
`AndroidSourceManager` berdampingan dengan `LocalSource`, lewat
`BundledSources.all()`. Ini perubahan arsitektur yang disengaja, bukan
pola upstream Mihon — dicatat di `docs/DECISIONS.md` butir baru saat
implementasi selesai.

### 1.2 API yang dipakai

- `CatalogueSource` menyediakan default suspend (`getPopularManga` dsb.)
  yang mendelegasikan ke `fetch*` Observable (deprecated). Sumber baru
  **meng-override langsung API suspend** (pola `LocalSource`), memakai
  `client.newCall(GET(url, headers)).awaitSuccess().asJsoup()`
  (`com.bacabareng.app.network.GET`/`awaitSuccess`,
  `com.bacabareng.app.util.asJsoup`). `ParsedHttpSource` deprecated —
  jangan dipakai. ID sumber dari `generateId(name, lang, versionId)` (MD5).
- Fungsi parse dibuat `internal` per sumber (menerima `Document`/HTML)
  supaya bisa diuji unit tanpa jaringan dan tanpa DI (`network` di
  `HttpSource` di-inject lazy via Injekt — test parse tidak boleh
  menyentuhnya).

### 1.3 Anime & drama: batas model manga

BacaBareng adalah aplikasi baca komik (Mihon). Model `HttpSource` adalah
katalog/detail/chapter/halaman **gambar**. Tidak ada `AnimeSource`,
tidak ada pemutar video, tidak ada video extractor di repo ini.

Konsekuensi jujur: scraper anime/drama hanya bisa menampilkan
**katalog + detail + daftar episode** (episode = chapter). `getPageList`
mengembalikan `emptyList()` dengan KDoc yang menjelaskan pemutaran video
belum didukung — mengetuk episode tidak memutar apa pun. Pemutaran video
butuh pekerjaan terpisah (player + video extractor / WebView interceptor),
bukan sekadar scraper. **Tidak ada satu pun URL video (m3u8/mp4/iframe)
yang terlihat di probe mana pun** — klaim "bisa diputar" dilarang.

### 1.4 Toggle dewasa

Flag NSFW sumber di app ini berasal dari metadata ekstensi
(`bacabareng.extension.nsfw` di `ExtensionLoader`); filter
`enabledContentWarnings` diterapkan di level ekstensi. Sumber bawaan
tidak melewati `ExtensionManager`, jadi base class membawa
`open val contentWarning: ContentWarning` dan `AndroidSourceManager`
memfilter sumber bawaan NSFW/MIXED terhadap
`SourcePreferences.enabledContentWarnings` (default repo: SAFE+MIXED+NSFW
aktif — toggle yang sudah ada, bukan default-mati baru).

### 1.5 Metodologi selector — JANGAN tebak

Probe memakai `browser.open` (teks saja, tanpa class/id HTML) sehingga
**tidak ada selector yang terverifikasi dari probe**. Implementer WAJIB
mengambil HTML mentah tiap situs dengan `curl -sL -A <User-Agent>`
(egress VM lambat tapi curl terbukti bisa — Gradle 9.9.3 129 MB pernah
terunduh) lalu mengekstrak selector nyata dari HTML itu. Bila curl gagal
(403/CF/DNS), sumber itu TIDAK diimplementasi dengan selector tebakan —
ditunda/dicatat di §3. Selector template engine (Madara/WP/Blogger) hanya
boleh dipakai sebagai titik awal dan harus dikonfirmasi dari HTML mentah
yang di-curl; tiap sumber mencatat tingkat keyakinan
(Terverifikasi-curl / Template-engine / Belum-terverifikasi).

## 2. Hasil probe (ringkas, 2026-12-06 ~06:30 WIB)

### 2.1 Komik — UP 12 · CHALLENGE 1 · DOWN 1 · UNKNOWN 3

| Situs | Status | Engine | Keterangan |
|---|---|---|---|
| web1.mgkomik.cc | UNKNOWN (403) | ? | Butuh browser live |
| asurascans.com | UP | Custom | Render server-side; pola URL/selector belum diketahui |
| 01.apkomik.com | UP (cache 124 hari) | Kemungkinan Madara/WP, tak terbukti | Jangan dipakai sebelum verifikasi ulang |
| komik6.mangatoon.cc | UP | WordPress | Konten dewasa eksplisit; gambar Jetpack Photon + linksaya |
| komikdewasa.mom | UP | WordPress | Dewasa; kemungkinan gate usia/cookie |
| bacami.net | UP | WordPress tema custom | CDN bmcdn.my.id; domain ganda .net/.site |
| zhuximanhwa.blogspot.com | UP | Blogger | Struktur postingan blog, bukan katalog manga |
| yaomic.com/id | UP | Custom (platform resmi) | Berlisensi + kemungkinan paywall/login — bukan target scraper |
| sxkomik.art | UNKNOWN (DNS) | ? | Situs ada menurut Semrush/Similarweb; fetcher gagal resolve |
| 01.komiku.asia | UP | WordPress | CDN content.komiku.me + cdnkomiku.xyz |
| thrive.moe | UP | ? | Render di fetch; engine tak teridentifikasi |
| 02.komiknesia.asia | CHALLENGE (Turnstile) | ? | Butuh WebView/ChallengeWebView — tidak ada di app |
| v2.komikcast.fit | DOWN | — | Induk resmi tutup 2026-08-15 → Voratoon |
| g.shinigami.asia | UNKNOWN (403) | ? | Butuh browser live |
| indomanhwa.com | UP | ? | Render di fetch; engine tak teridentifikasi |
| lsscanlation.blogspot.com | UP | Blogger | Label Yaoi/Smut/Mature; tampak tak update sejak Jun 2023 |
| manhuarmtl.com | UP | WordPress | Cover varian `-175x238`; konten MTL |

### 2.2 Anime — UP 10 · UNKNOWN 3 · DOWN 0 · CHALLENGE 0

| Situs | Status | Keterangan |
|---|---|---|
| v19.kuramanime.ing / v9.kuramanime.blog / v9.kuramanime.work | UP (3 mirror = 1 sumber) | Katalog kuat; halaman episode hanya SEO-spam di teks, player/daftar episode kemungkinan JS; domain berputar (v19→v20) |
| otakudesu.blog | UP | **Paling kuat**: detail terstruktur + daftar episode Ep 1–10 lengkap + link Batch |
| meownime.ltd | UP | WordPress; kemungkinan download-batch |
| v2.samehadaku.how | UP | Katalog + halaman episode (label unduhan MKV/MP4 via Gofile/dll.); daftar episode per judul belum diprobe |
| anoboy.be | UP | Katalog + halaman episode; daftar episode belum terlihat isinya |
| kusonime.com | UP | Download batch saja, bukan streaming; link di balik shortlink |
| anichin.cafe / anichin.watch | UNKNOWN (DNS) | Kemungkinan mati/berpindah |
| anichin.com.co | UP | Donghua; tabel episode KOSONG di extract — kemungkinan AJAX |
| sv4.kazefuri.cloud | UP | Donghua; download, bukan streaming murni |
| kazefuri.id | UNKNOWN (DNS) | Mirror sv4 adalah yang sama |

### 2.3 Drama — UP 3 · UNKNOWN 4 · DOWN 0

| Situs | Status | Keterangan |
|---|---|---|
| viki.com | UP | Layanan legal Rakuten: DRM, login, Viki Pass/berbayar, geo-block — **jangan jadi target scraper** |
| licil.org / licil.org/barat | UNKNOWN (cache 122 hari / timeout) | Klon LK21; status live tak terverifikasi |
| 178.128.91.191 / 134.209.105.11 | UNKNOWN | Fetch diblokir kebijakan tool (IP mentah) — bukan bukti mati |
| jucelebrity.com | UP | Klon LK21; WordPress (`lk21layarkacafilm.vip/wp-content/`); sebagian konten dewasa di daftar |
| lokalfilm.id | UP | Judul film TIDAK ADA di teks — kemungkinan SPA/AJAX; login ditawarkan |

### 2.4 Repo ekstensi — 7/9 terbaca, 2 gagal

- **yuzono/anime-repo**: satu-satunya yang berguna — Kuramanime,
  OtakuDesu, Samehadaku (lang `id`) + 6 situs `id` lain. Tapi ini store
  **Aniyomi** (ekstensi anime); BacaBareng berbasis Mihon tidak bisa
  memuat ekstensi anime — jangan daftarkan sebagai store.
- **keiyoushi/extensions & yuzono/manga-repo**: `index.min.json` hanya
  placeholder; katalog asli kini `index.pb` (protobuf Mihon 0.20+).
  Perlu diputuskan/diuji apakah `ExtensionManager` BacaBareng mendukung
  `index.pb` — tindak lanjut terpisah, bukan bagian pipeline ini.
- **mojuru/cursed-manga-repo**: 404 di `index.min.json` (diduga pindah ke
  `index.pb`, belum terverifikasi). **hollow/aniyomi-extensions-fr**:
  fetch gagal (rate-limit/server). **Claudemirovsky**: valid tapi pt-BR/tr
  saja. **LittleSurvival**: zh saja. **Kareadita**: hanya Kavita.
  **Secozzi**: placeholder mati.
- **Komik owner: 0/17 cocok** di index mana pun yang terbaca.
  **Drama owner: 0/4 cocok.**

## 3. Keputusan per sumber

### 3.1 Diimplementasikan (9 sumber — turun dari 16 rencana awal)

Empat sumber gugur saat implementasi (2026-12-06 ~06:46–06:55 WIB):
OtakuDesu, Samehadaku, Kuramanime (semua 403 Cloudflare di semua varian
curl/header/mirror) dan IndoManhwa (semua path non-homepage redirect ke
`/`, detail/chapter/cari tak terverifikasi) — dihapus dari registry,
dicatat di §3.2. Tiga sumber template-engine (Bacami, ManhuaRMTL,
Meownime) **gugur saat audit** (2026-12-06 ~07:00 WIB, lihat
`docs/SCRAPER-AUDIT.md` §2.3): hanya selector template tanpa satu pun
HTML mentah (Bacami tak terjangkau curl, ManhuaRMTL & Meownime 403
Cloudflare), test-nya memakai fixture sintetik — class + test-nya
dihapus dari repo, konsisten dengan preseden 4 sumber pertama.

| # | Sumber | Kelas (paket `com.bacabareng.app.source.bundled`) | lang | ContentWarning | Dasar |
|---|---|---|---|---|---|
| K1 | Mangatoon | `MangatoonSource` | id | NSFW | WP; dewasa eksplisit |
| K2 | KomikDewasa | `KomikDewasaSource` | id | NSFW | WP; dewasa |
| K4 | Komiku | `KomikuSource` | id | SAFE | WP |
| K7 | Zhuxi Manhwa | `ZhuxiManhwaSource` | id | SAFE | Blogger |
| K8 | LS Scanlation | `LsScanlationSource` | id | MIXED | Blogger; label Yaoi/Smut/Mature |
| K9 | AsuraScans | `AsuraScansSource` | en | SAFE | Custom; browse terverifikasi, detail/chapter belum |
| K10 | Thrive | `ThriveSource` | id | SAFE | Engine tak diketahui; selector dari HTML mentah via curl |
| A3 | Anoboy | `AnoboySource` | id | SAFE | Anime; katalog+episode |
| D1 | Jucelebrity | `JucelebritySource` | id | MIXED | Drama; WP LK21-clone; sebagian konten dewasa |

### 3.2 Ditunda / tidak diimplementasikan (dengan alasan)

| Situs | Alasan |
|---|---|
| OtakuDesu / Samehadaku / Kuramanime | 403 Cloudflare di semua varian curl/header/mirror; tanpa HTML mentah, class tidak dibuat (2026-12-06) |
| IndoManhwa | Semua path non-homepage redirect ke `/`; detail/chapter/cari tak terverifikasi; class tidak dibuat (2026-12-06) |
| Bacami / ManhuaRMTL / Meownime | Template-only, 0 HTML mentah (Bacami redirect ke host mati, ManhuaRMTL & Meownime 403 CF); class + test yang sempat dibuat **dihapus audit** 2026-12-06 — lihat `docs/SCRAPER-AUDIT.md` §2.3 |
| komikcast v2.fit | Induk tutup 2026-08-15 → Voratoon (belum diprobe) |
| komiknesia | Cloudflare Turnstile; app tidak punya WebView bypass |
| mgkomik, shinigami | HTTP 403 di semua jalur fetch; butuh browser live |
| sxkomik | DNS tak ter-resolve dari fetcher |
| apkomik | Hanya cache 124 hari; verifikasi ulang wajib |
| yaomic | Platform resmi berlisensi + kemungkinan paywall |
| kusonime | Download batch saja (shortlink + Google Drive login); bukan katalog episode |
| anichin.com.co | Daftar episode kemungkinan AJAX (tabel kosong di extract) |
| kazefuri sv4 | Download donghua; daftar episode tak terlihat |
| anichin.cafe/.watch, kazefuri.id | DNS tak ter-resolve |
| viki | Legal/DRM/login/berbayar/geo-block — jangan di-scrape |
| lokalfilm | SPA/AJAX (judul tak ada di teks); butuh penemuan API |
| licil.org (+/barat), 178.128.91.191, 134.209.105.11 | Tak terverifikasi (cache usang / timeout / tool-blocked) |
| lsscanlation | Diimplementasikan (K8) meski tampak tak update sejak 2023 — dicatat di KDoc |

### 3.3 Infrastruktur (dibuat koordinator sebelum implementasi per situs)

- `BundledHttpSource.kt` — base `HttpSource`: `contentWarning`,
  `supportsLatest = true`, helper `fetchDocument(url)`, KDoc batas anime.
- `WordPressMangaSource.kt` — base WP/Madara: endpoint populer/terbaru/
  cari + rantai fallback selector engine (Madara `div.page-item-detail`
  → MangaThemes `.bs .bsx` → generik), detail + chapter + halaman baca
  (`div.reading-content img`). Semua selector dikonfirmasi dari HTML
  mentah via curl per situs; subclass boleh override selector per situs.
- `BloggerMangaSource.kt` — base Blogger: daftar postingan, cari
  `/search?q=`, detail postingan + chapter dari tautan di isi postingan.
- `BundledSources.kt` — registry `all(): List<BundledHttpSource>`
  (9 sumber §3.1 setelah 4 gugur saat implementasi + 3 gugur saat audit).
- `AndroidSourceManager` — seed `BundledSources.all()` berdampingan
  dengan `LocalSource`; filter NSFW/MIXED terhadap
  `SourcePreferences.enabledContentWarnings`; daftarkan stub source
  untuk tiap sumber bawaan.

## 4. Test

- Per sumber: `*Test.kt` di
  `app/src/test/java/com/bacabareng/app/source/bundled/` — minimal 2 test:
  parse daftar (populer/cari) + parse detail/chapter, memakai fixture HTML
  (cuplikan nyata yang di-curl, dipangkas seminimal mungkin, diberi
  komentar sumber URL + tanggal ambil). **Tidak ada live fetch di test.**
- Test registry: `BundledSourcesTest` — `BundledSources` mengembalikan
  9 sumber (sesuai §3.1), ID unik, nama unik, `baseUrl` tanpa trailing slash.
- Perintah: `./gradlew testDebugUnitTest` (lalu `lintDebug`,
  `assembleDebug` bila hijau).

## 5. Audit & build

- Audit oleh agen independen (bukan penulis kode): verifikasi tiap
  sumber dari disk + hasil test; per sumber OK/GAGAL + alasan.
- Perbaiki failure → test lagi → ulangi sampai bersih atau blocker
  terdokumentasi.
- Build lokal `./gradlew assembleDebug`. Risiko diketahui: daemon Gradle
  VM gagal konek 5x berturut-turut ("Could not connect to the Gradle
  daemon", daemon sehat, client tak bisa konek); retry ke-6 dibatalkan
  owner (SIGTERM setelah 261 dtk). Bila build gagal lagi karena daemon,
  laporkan jujur dengan log, jangan klaim hijau.
- Aturan: LOKAL SAJA — tanpa push, tanpa CI GitHub, tanpa commit dulu
  (`AGENTS.md`: `./gradlew check` sebelum commit), tanpa buka PR.
  Jangan tambah Hilt (Metro + Injekt).
