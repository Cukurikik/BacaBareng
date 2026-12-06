# Audit Scraper BacaBareng — Komik / Anime / Drama

Audit independen (bukan penulis kode) oleh agen lanjutan, 2026-12-06 ~07:00 WIB.
Sumber: baca langsung 17 file `app/src/main/java/com/bacabareng/app/source/bundled/`,
12 file test `app/src/test/java/com/bacabareng/app/source/bundled/`
(45 `@Test`, dihitung dengan `grep -c`), `AndroidSourceManager`,
`docs/SCRAPER-PLAN.md`, dan hasil `./gradlew testDebugUnitTest`.
Tidak ada live fetch di audit ini; klaim "OK" hanya dari fixture HTML
nyata yang di-curl 2026-12-06 + kode yang dibaca.

## 1. Ringkasan putusan

| # | Sumber | Putusan | Dasar |
|---|---|---|---|
| K1 | Mangatoon | OK | Terverifikasi-curl; fixture nyata |
| K2 | KomikDewasa | OK | Terverifikasi-curl; fixture nyata |
| K3 | Bacami | **DITUNDA — hapus dari registry** | Template-only; situs tak terjangkau curl |
| K4 | Komiku | OK | Terverifikasi-curl (payload RSC) |
| K5 | ManhuaRMTL | **DITUNDA — hapus dari registry** | Template-only; 403 Cloudflare |
| K6 | Meownime | **DITUNDA — hapus dari registry** | Template-only; 403 Cloudflare |
| K7 | Zhuxi Manhwa | OK | Terverifikasi-curl; BloggerFeed JSON |
| K8 | LS Scanlation | OK | Terverifikasi-curl; situs tak update sejak Jun 2023 |
| K9 | AsuraScans | SEBAGIAN | Browse/cari terverifikasi; detail/chapter/baca belum |
| K10 | Thrive | OK | Terverifikasi-curl |
| A3 | Anoboy | OK | Terverifikasi-curl |
| D1 | Jucelebrity | OK | Terverifikasi-curl |

Hasil: **9 OK, 1 SEBAGIAN, 3 DITUNDA** (dari 12).

## 2. Temuan per sumber

### 2.1 OK — Mangatoon, KomikDewasa
- Tema MangaReader, selector dari HTML mentah (`wp-content/themes/mangareader`,
  `.bs .bsx`, `#chapterlist .eph-num a`, `#readerarea noscript` + fallback
  JSON `ts_reader.run` di Mangatoon).
- `stripHost` menyimpan URL relatif — tahan terhadap perpindahan domain
  (komik6 → komik8 terbukti 301).
- Tanggal chapter memakai `SimpleDateFormat("d MMMM yyyy", Locale("id","ID"))`
  — benar untuk format tanggal Indonesia di situs ini.
- Tidak ada bug yang ditemukan dari pembacaan kode.

### 2.2 OK — Komiku
- Bukan WP klasik: Next.js + payload RSC. Daftar/detail/chapter/baca
  diparse dari payload RSC (`"slug","title"`, `"comic":{...},"chapters":[...]`,
  `"pages":[...]`) + DOM `.rd-page img`.
- Rapuh secara inheren (regex atas JSON, asumsi urutan field `"slug"` lalu
  `"title"`), tetapi fixture adalah payload nyata dan test menutupinya.
  Bila situs mengubah bentuk payload, sumber ini yang pertama rusak —
  dicatat sebagai risiko, bukan bug.
- `parseKomikuChapters` membangun URL baca `/read/id/<slug>/ch<n>-<id>`
  dari field `id` — sesuai pola yang terverifikasi.

### 2.3 DITUNDA — Bacami, ManhuaRMTL, Meownime
- Ketiganya hanya memakai selector template bawaan `WordPressMangaSource`
  (Madara → MangaThemes → generik) tanpa override dan **tanpa satu pun
  HTML mentah** yang mengonfirmasinya:
  - Bacami: `bacami.net` 301 ke `v1.bacami.site` yang tidak bisa dijangkau
    (curl 000); `bacami.site` 403 Cloudflare. `baseUrl` yang dipakai
    (`bacami.net`) adalah host yang me-redirect ke host mati.
  - ManhuaRMTL: 403 Cloudflare ("Just a moment...") di semua User-Agent.
  - Meownime: 403 Cloudflare ("Sorry, you have been blocked") di semua
    User-Agent.
- Test ketiganya memakai **fixture sintetik** (struktur template Madara yang
  ditulis tangan, bukan HTML situs) — test hijau di sini TIDAK membuktikan
  apa pun tentang situs aslinya. Komentar test-nya sendiri mengakuinya.
- Preseden implementasi: OtakuDesu/Samehadaku/Kuramanime/IndoManhwa yang
  tak terverifikasi **tidak dibuat class-nya sama sekali**. Konsisten
  dengan preseden itu, ketiga sumber ini **dihapus dari registry**
  (`BundledSources`) dan class + test-nya dihapus, sampai ada HTML mentah
  yang terverifikasi. Membiarkannya terdaftar hanya menampilkan sumber
  yang hampir pasti mengembalikan daftar kosong / error.
- Perbaikan yang dilakukan audit ini: hapus `BacamiSource`,
  `ManhuaRmtlSource`, `MeownimeSource` + ketiga file test-nya dari
  registry; catat di `docs/SCRAPER-PLAN.md` §3.2 dan `docs/DECISIONS.md`.

### 2.4 OK — Zhuxi Manhwa, LS Scanlation
- Template custom Blogger: 0 kemunculan `.post-outer`/`.post-body`, jadi
  base `BloggerMangaSource` tidak dipakai — keduanya meng-override semua
  endpoint dengan benar (Popular Posts `section.post`, detail `h1` +
  `figure img` + `a[rel=tag]`, baca `div.separator img`).
- Terbaru/cari/chapter memakai JSON feed Blogger milik situs sendiri
  (`BloggerFeed`, `/feeds/posts/default?...&alt=json`) — parsing feed
  adalah parsing data yang situs itu sendiri muat. `chapterFeedLabel`
  diambil dari `<script src='/feeds/...&callback=chapterlist|autolist'>`
  di halaman detail.
- Catatan LS Scanlation: entri terbaru di feed bertanggal 2023-06-16 —
  situs tampak tak update; itu soal data, bukan kode.
- Duplikasi: kedua class ini ~90% identik (beda `baseUrl`, nama, dan
  callback feed `chapterlist` vs `autolist`). Bukan bug; penyatuan
  ditunda supaya tidak mengubah perilaku yang sudah terverifikasi.

### 2.5 SEBAGIAN — AsuraScans
- Terverifikasi dari HTML mentah: katalog browse (`div.series-card`,
  `a[href^=/comics/]`, cover `cdn.asurascans.com/asura-images/covers/*`,
  40 kartu/halaman, `?sort=popular`, dedupe hasil cari yang ganda).
- **Belum terverifikasi**: halaman detail dan halaman baca menjawab
  Cloudflare 403 ke curl (semua UA, dengan/tanpa cookie + Referer).
  Akibatnya:
  - `parseDetails` memakai selector generik (`h1`, `img[src*=asura-images/covers]`,
    `a[href^="/browse?genres="]`) — masuk akal tapi belum terbukti cocok.
  - `parseChapters` memakai pola URL yang terbukti dari homepage
    (`a[href=/comics/<slug>/chapter/<n>]`) — pola URL terbukti, struktur
    halaman detail belum.
  - `parsePageList` adalah heuristik generik (semua `img[src^=http]`
    kecuali logo/avatar/cover) — paling rapuh: bila halaman baca memuat
    `img` UI lain, gambar sampah ikut masuk sebagai halaman.
  - Fixture test detail dirakit dari fragmen homepage, bukan HTML detail nyata.
- KDoc class mengklaim `CloudflareInterceptor` (WebView) "berkemungkinan"
  menyelesaikan challenge saat runtime — **belum terbukti di perangkat**.
  Putusan: **tetap terdaftar** (katalognya nyata dan terverifikasi), dengan
  syarat verifikasi perangkat sebelum diandalkan; bila detail/baca gagal
  di perangkat, sumber ini turun ke DITUNDA.
- Tidak ada perbaikan kode yang dilakukan audit ini untuk AsuraScans
  (tidak ada bug logis yang ditemukan; yang kurang adalah bukti, bukan kode).

### 2.6 OK — Thrive
- Next.js + data MangaDex. Homepage tanpa paginasi (halaman 2+ sengaja
  kosong), section `h2` + sibling scroller, detail (`h1`,
  `p.max-h-36`, `h3` Status/Tags), chapter `a[href=/read/<uuid>]`
  (skip `/read/false`), baca `img[src*=cdn.thrive.moe/data/]`.
- Semua selector dari HTML mentah yang di-curl. Tidak ada bug yang ditemukan.

### 2.7 OK — Anoboy
- Katalog `ul.abmenu-names`, kartu `.abch-card.abch-series`, cari
  `.absearch-grid`, detail `.abseries-information`, episode
  `.abseries-grid a.abch-card.abch-episode` (50/halaman,
  `?episode_page=N`).
- `fetchAllEpisodes` mengambil halaman episode berurutan sampai tidak ada
  tombol next, dibatasi 50 halaman — benar dan berbatas.
- `getPageList` kosong dengan sengaja (anime, tanpa player) — sesuai
  `docs/SCRAPER-PLAN.md` §1.3.

### 2.8 OK — Jucelebrity
- WP LK21-clone: trending `.gmr-item-modulepost`, terbaru
  `article.item-infinite`, episode `.gmr-listseries a[href*="/eps/"]`.
- Film tanpa episode mendapat satu entri "Episode 1" — keputusan sadar
  yang didokumentasikan.
- URL disimpan path-only karena situs menaut ke mirror
  (`lk21layarkacafilm.vip`); permintaan lewat `baseUrl` mengikuti redirect
  situs sendiri. `getPageList` kosong dengan sengaja (drama, tanpa player).

## 3. Temuan lintas sumber

1. **Tidak ada test registry.** `docs/SCRAPER-PLAN.md` §4 menuntut test
   registry ("BundledSources mengembalikan 16 sumber" — angka usang,
   seharusnya 12 setelah 4 gugur, dan 9 setelah audit ini), tetapi tidak
   ada file `BundledSourcesTest`. ID sumber dihitung dari MD5
   `"${name.lowercase()}/$lang/$versionId"` (`HttpSource.generateId`,
   `versionId` default 1) — 12 nama berbeda ⇒ ID unik secara konstruksi,
   tetapi tidak ada test yang menguncinya. Perbaikan: tambah test
   registry (jumlah, ID unik, nama unik, `baseUrl` tanpa trailing slash).
2. **`BloggerMangaSource` tidak dipakai siapa pun.** Zhuxi dan LS
   meng-override semua endpoint; tidak ada subclass lain. Base class
   tetap dipertahankan sebagai fallback terdokumentasi — bukan bug.
3. **Duplikasi Mangatoon ↔ KomikDewasa** (daftar/detail/chapter/baca
   nyaris identik, beda selector detail) dan **Zhuxi ↔ LS** — sengaja
   dibiarkan; penyatuan berisiko mengubah perilaku terverifikasi.
4. **`WordPressMangaSource` kehilangan pemakai parse bawaannya.**
   Setelah ketiga sumber template dihapus, tidak ada subclass yang memakai
   `parseMangaList`/`mangaFromCard`/`parseDetails`/`parseChapters`/
   `parsePageList` bawaan — Mangatoon, KomikDewasa, Komiku, dan
   Jucelebrity meng-override semuanya dengan parser masing-masing; yang
   masih dipakai dari base hanya `nextPageSelector()` (Mangatoon dan
   KomikDewasa). Base class tetap dipertahankan sebagai scaffolding
   bersama + fallback terdokumentasi — bukan bug, tetapi bila suatu saat
   dibersihkan, metode parse bawaan itulah yang pertama bisa dihapus.
5. **Angka di `docs/SCRAPER-PLAN.md` §4 usang** ("16 sumber" — seharusnya
   12, lalu 9 setelah audit). Diperbaiki bersama perubahan registry.

## 4. Hasil test

**Tidak ada satu pun test yang berhasil dijalankan sampai laporan ini
ditulis** — semua percobaan `./gradlew testDebugUnitTest` gagal di
tingkat infrastruktur build (daemon/worker/SDK/dependensi), sebelum
test mana pun dieksekusi. Jadi: **TOTAL test = 0 jalan, FAILURES = 0
(karena tidak ada yang jalan), bukan 0 karena lolos.** Direktori hasil
`app/build/test-results/testDebugUnitTest/` kosong (0 berkas).

Jumlah `@Test` di kode (dihitung dengan `grep -c`, bukan dari hasil
jalan): 41 — 45 awal, dikurangi 8 milik 3 sumber template yang dihapus
audit (Bacami 3, ManhuaRMTL 2, Meownime 3), ditambah 4 test registry
baru (`BundledSourcesTest`). Test-test ini **belum pernah terbukti
hijau**; fixture-nya sudah diaudit (§2) tetapi eksekusinya terblokir
§5.

Perubahan kode yang dilakukan audit ini (semua di disk, belum commit):
- `gradle/libs.versions.toml`: 3 koordinat JitPack dikembalikan ke
  `com.github.tachiyomiorg:*` (unifile, subsampling-scale-image-view,
  DirectionalViewPager).
- `BundledSources.kt`: registry 12 → 9 sumber.
- Dihapus: `BacamiSource`, `ManhuaRmtlSource`, `MeownimeSource` + 3
  file test-nya.
- Baru: `BundledSourcesTest.kt` (4 test registry).
- `gradle.properties` (root + `gradle/build-logic/`): flag IPv4 di
  `org.gradle.jvmargs` + `kotlin.daemon.jvm.options` (lihat §5 — flag
  `-D` di `org.gradle.jvmargs` ternyata dibuang Gradle, jadi edit ini
  saja tidak cukup; tetap disimpan sebagai dokumentasi + tidak merugikan).
- `docs/SCRAPER-PLAN.md` (§3.1/§3.2/§3.3/§4) dan `docs/DECISIONS.md`
  (butir #19) diperbarui ke 9 sumber.
- Infrastruktur build di luar repo: Gradle home khusus
  `~/workspace/bacabareng-gradle-home` (2,0 GB), platform SDK
  `android-37.2` terinstal manual di `~/workspace/toolchain/android-sdk`
  (zip resmi Google, `platform-37.2_r02.zip`, 68.094.624 byte).

## 5. Riwayat percobaan build/test (bukti log)

- Percobaan 1–6 (koordinator sebelumnya): `Could not connect to the
  Gradle daemon`, 0 test jalan. Daemon sehat, client tak bisa konek.
- Percobaan 7 (audit ini, `~/workspace/bacabareng-scraper-test2.log`):
  perintah sesuai hipotesis koordinator sebelumnya
  (`-Dorg.gradle.jvmargs="-Xmx4g -Djava.net.preferIPv4Stack=true"`) —
  **GAGAL, EXIT 1, ~34 dtk**. Bukti: daemon pid 3337 hidup, mengiklankan
  `localhost/127.0.0.1:42665`, health check lolos — tetapi `daemonOpts`
  di log daemon **tidak mengandung `preferIPv4Stack`**: flag `-D` di
  baris perintah setelah nama task tidak diteruskan ke JVM daemon
  (Gradle membaca `org.gradle.jvmargs` dari `gradle.properties`).
  Hipotesis IPv4 **belum teruji** pada percobaan ini, bukan terbukti salah.
- Percobaan 8 (audit ini, `~/workspace/bacabareng-help-stack.log`,
  `./gradlew help --no-daemon --stacktrace`): **GAGAL, EXIT 1**.
  Akar yang akhirnya terlihat: `Caused by: java.net.SocketTimeoutException:
  Peer did not complete the connection handshake in time` —
  koneksi TCP ke `127.0.0.1:38585` (port daemon pid 3958, cocok dengan
  `Listening on` di log daemon) tersambung, tetapi handshake remoting
  Gradle tak pernah selesai. Loopback TCP sendiri sehat (uji socket
  Python 127.0.0.1 OK). Jadi ini bukan soal alamat/IPv4 di sisi alamat —
  melainkan handshake yang tak selesai.
- Percobaan 9 (audit ini, proyek minimal `/tmp/gmin`, Gradle 9.9.3,
  `GRADLE_USER_HOME` baru): **GAGAL** dengan pola yang sama — membuktikan
  masalah bukan spesifik BacaBareng, bukan registry daemon, bukan
  `gradle.properties` proyek. Gradle 9.3.1 pada proyek minimal juga
  **GAGAL** — bukan soal versi Gradle.
- Percobaan 10 (audit ini, proyek minimal, `GRADLE_OPTS=
  "-Djava.net.preferIPv4Stack=true"` + `gradle.properties` proyek minimal
  `org.gradle.jvmargs=-Xmx1g -Djava.net.preferIPv4Stack=true`):
  **BUILD SUCCESSFUL dalam 1m 17s.** Hipotesis IPv4 **TERKONFIRMASI** —
  dengan catatan cara pakainya: flag harus ada di JVM client sejak start
  (`GRADLE_OPTS`, bukan `-D` di baris perintah) dan di JVM daemon
  (`org.gradle.jvmargs` di `gradle.properties`). Bukti pembanding:
  build `vm-monitor-android` (Gradle 9.3.1) yang memakai `GRADLE_OPTS`
  yang sama berjalan normal di VM ini.
- Percobaan 11 (audit ini, `~/workspace/bacabareng-scraper-test3.log`):
  `./gradlew testDebugUnitTest --no-daemon` dengan
  `GRADLE_OPTS="-Djava.net.preferIPv4Stack=true"` saja (tanpa ubah repo):
  **handshake daemon BERHASIL** ("Daemon will be stopped at the end of
  the build"), tetapi **BUILD FAILED dalam 1m 10s** karena
  `Timeout waiting to lock journal cache (/home/hatch/.gradle/caches/journal-1).
  It is currently in use by another process. Owner PID: 8966` —
  kontensi lock dengan build Gradle lain yang berbagi `GRADLE_USER_HOME`
  yang sama. Bukan kegagalan kode BacaBareng.
- Percobaan 12 (audit ini, `~/workspace/bacabareng-scraper-test4.log`):
  ulangi percobaan 11 setelah PID 8966 selesai — **BUILD FAILED dalam
  9m 25s, 4 task**: `SDK location not found. Define a valid SDK location
  with an ANDROID_HOME environment variable or by setting the sdk.dir
  path in your project's local properties file`. Percobaan-percobaan
  sebelumnya tidak menyetel `ANDROID_HOME`; SDK ada di
  `~/workspace/toolchain/android-sdk` tetapi Gradle tidak menemukannya
  tanpa variabel itu / `local.properties`. Bukan kegagalan kode.
  Temuan sampingan: kompilasi Kotlin gagal konek ke Kotlin daemon
  (`Failed connecting to the daemon in 4 retries`) lalu memakai fallback
  in-process — akar yang sama (IPv4 loopback): daemon Kotlin tidak
  mendapat flag IPv4. Perbaikan yang dicoba di percobaan 13:
  `-Pkotlin.daemon.jvm.options=-Xmx2g -Djava.net.preferIPv4Stack=true`.
- Percobaan 13 (audit ini, SDK 37): `compileSdk` proyek adalah `37.2`
  (`gradle/bacabareng.versions.toml`; nilai yang sama persis dengan
  upstream Mihon main — diverifikasi via curl ke GitHub, jadi bukan
  kesalahan rebrand). SDK lokal hanya punya `platforms;android-36`.
  `sdkmanager "platforms;android-37"` **gagal**: `Failed to find package`
  + `IO exception while downloading manifest` (meski `curl` ke
  `dl.google.com/android/repository/repository2-1.xml` berhasil 200,
  389 KB). Isi manifest stabil itu sendiri: **0 kemunculan `android-37`,
  API maksimum 36**. Jadi platform API 37 tidak bisa diunduh dari kanal
  stabil saat ini. Apakah AGP 9.1.1 menerima `37.2` dengan platform
  android-36 atau menuntut android-37 — diputuskan oleh percobaan 13
  (test5, `~/workspace/bacabareng-scraper-test5.log`, dengan
  `ANDROID_HOME` disetel): bila AGP menuntut android-37, opsi yang
  tersisa adalah (a) cari kanal preview/canary, atau (b) turunkan
  `compileSdk` ke 36 — keputusan itu butuh owner karena mengubah
  konfigurasi build upstream (targetSdk tetap 36, jadi dampak runtime
  minimal, tetapi ini perubahan terhadap upstream).
- Percobaan 13 (audit ini, `~/workspace/bacabareng-scraper-test5.log`):
  `./gradlew testDebugUnitTest --no-daemon` dengan `ANDROID_HOME` +
  `GRADLE_OPTS` IPv4 + `-Pkotlin.daemon.jvm.options` IPv4 — **BUILD
  FAILED dalam 1m 28s**: lagi-lagi lock journal
  (`/home/hatch/.gradle/caches/journal-1`, Owner PID 12526 — build
  `vm-monitor-android` yang berbagi `GRADLE_USER_HOME` yang sama).
  Perbaikan: Gradle home khusus BacaBareng
  `~/workspace/bacabareng-gradle-home` (2,0 GB, disalin dari home
  bersama: `modules-2`, `9.9.3`, `build-cache-1`, `wrapper/dists`) —
  pola yang sama dengan `cinemanga-gradle-home` di proyek Yumi.
- Percobaan 14 (audit ini, `~/workspace/bacabareng-scraper-test6.log`,
  home khusus): **BUILD FAILED dalam 1m 5s** — akhirnya kesalahan yang
  sebenarnya terlihat: `Failed to install the following Android SDK
  packages as some licences have not been accepted.
  platforms;android-37.2 Android SDK Platform 37.2`. `compileSdk` proyek
  adalah `37.2` (`gradle/bacabareng.versions.toml` — nilai yang sama
  dengan upstream Mihon main, bukan kesalahan rebrand); platform itu
  tidak terinstal (hanya android-36).
- Percobaan 15 (audit ini, SDK 37.2): `sdkmanager
  "platforms;android-37.2"` menemukan paketnya tetapi **gagal 2x**
  (`Connection reset` saat mengunduh; manifest kadang gagal diambil —
  `HttpURLConnection.doTunneling` di proxy egress tidak stabil untuk
  Java, sementara `curl` ke host yang sama berhasil 200). Jalan keluar:
  unduh langsung dengan curl
  `https://dl.google.com/android/repository/platform-37.2_r02.zip`
  (68.094.624 byte, cocok dengan `Content-Length`, lolos `unzip -t`),
  ekstrak ke `platforms/android-37.2/`, tulis `package.xml` mengikuti
  `android-36` (api-level 37, revision 2, path
  `platforms;android-37.2`). Catatan: manifest stabil
  `repository2-1.xml` TIDAK memuat android-37 (API maks 36) — paket
  37.2 datang dari kanal lain yang dipakai sdkmanager. Lisensi
  `android-sdk-license` sudah diterima di `$ANDROID_HOME/licenses`
  (kedua hash ada).
- Percobaan 16 (audit ini, `~/workspace/bacabareng-scraper-test7.log`,
  home khusus + SDK 37.2): **BUILD FAILED dalam 4m 15s** — dependensi
  JitPack tidak ditemukan: `com.github.bacabareng:unifile:08f224c8f9`,
  `com.github.bacabarengapp:subsampling-scale-image-view:72a0537151`,
  `com.github.bacabarengorg:DirectionalViewPager:1.0.0` (semua 404 di
  JitPack; repo `bacabareng/unifile` 404 di GitHub API). Penyebab:
  rebrand mengubah nama grup Maven dependensi pihak ketiga di
  `gradle/libs.versions.toml` tanpa membuat fork-nya. Perbaikan audit:
  kembalikan ketiganya ke `com.github.tachiyomiorg:*` (koordinat
  upstream terverifikasi 200 di JitPack; ini library pihak ketiga yang
  dipakai apa adanya, bukan branding). Dicatat di `docs/DECISIONS.md`.
- Percobaan 17 (audit ini, `~/workspace/bacabareng-scraper-test8.log`,
  setelah perbaikan JitPack + hapus 3 sumber template + test registry):
  **BUILD FAILED dalam 8m 40s, 120 task** — `:data:generateDebugDatabaseInterface`
  (SQLDelight) gagal: `Failed to run Gradle Worker Daemon`, didahului
  `Failed connecting to the daemon in 4 retries` (Kotlin daemon).
  `-Pkotlin.daemon.jvm.options` ternyata tidak mempan.
- Percobaan 18 (audit ini, `~/workspace/bacabareng-scraper-test9.log`):
  setelah menambah flag IPv4 ke `org.gradle.jvmargs` di kedua
  `gradle.properties` + `kotlin.daemon.jvm.options` di root — **BUILD
  FAILED dalam 2m 41s**: `:data:generateDebugDatabaseInterface` gagal
  lagi, kini `ConnectException: Could not connect to server
  [... port:34907, addresses:[/127.0.0.1]] Caused by:
  java.net.SocketException: Connection reset` (worker → daemon).
  Temuan penjelas: daemon pid 21801 (log dibuat SETELAH edit
  `gradle.properties`) tetap ber-`daemonOpts=-Xmx4g,-Dfile.encoding=UTF-8`
  tanpa flag IPv4. Dibuktikan dengan proyek minimal + daemon hidup
  (pid 23638, `/proc/<pid>/cmdline`): Gradle 9.9.3 **membuang semua
  properti `-D` dari `org.gradle.jvmargs`** — `-Xmx1g` lolos,
  `-Dfoo.bar=bazqux` dan `-Djava.net.preferIPv4Stack=true` tidak
  (kemungkinan disetel lewat `System.setProperty` di dalam daemon,
  yang sudah terlambat untuk `preferIPv4Stack` karena dibaca sekali
  saat start JVM). Jadi flag IPv4 TIDAK PERNAH sampai ke JVM daemon
  lewat `gradle.properties`. Jalan keluar: `JDK_JAVA_OPTIONS=
  "-Djava.net.preferIPv4Stack=true"` — dibaca JVM sendiri saat start,
  berlaku untuk SEMUA proses Java (client, daemon Gradle, daemon
  Kotlin, worker daemon). Catatan sampingan: file
  `~/.gradle/gradle.properties` di home bersama berisi
  `kotlin.daemon.jvm.options=-Djava.net.preferIPv4Stack=true` —
  ditulis agen lain (retry paralel), bukan oleh audit ini; nilainya
  disalin ke home khusus BacaBareng.
- Percobaan 19 (audit ini, `~/workspace/bacabareng-scraper-test10.log`):
  `./gradlew testDebugUnitTest --no-daemon` dengan `GRADLE_OPTS` IPv4 +
  `JDK_JAVA_OPTIONS` IPv4 + home khusus + `ANDROID_HOME` — **BUILD
  FAILED dalam 1m 51s, 122 task**: `:data:generateDebugDatabaseInterface`
  gagal lagi (worker → daemon, kini `SocketTimeoutException: Peer did
  not complete the connection handshake in time`, port 38639).
  `JDK_JAVA_OPTIONS` tidak menyelesaikan worker.
- Percobaan 20 (audit ini, `~/workspace/bacabareng-sqldelight-alone.log`):
  task itu saja, `--max-workers=1`, mesin sedang sepi (load turun,
  0 proses Java lain) — **BUILD FAILED dalam 1m 37s, pola sama persis**.
  Jadi ini bukan soal beban CPU. Selama run ini worker berhasil
  ditangkap hidup (pid 25837): cmdline-nya
  `java @.../gradle-worker-classpath...txt -Xmx512M -Dfile.encoding=UTF-8
  -Duser.country=US -Duser.language=en -Duser.variant
  worker.org.gradle.process.internal.worker.GradleWorkerMain` —
  **tanpa flag IPv4**, dan environ-nya **tanpa `JDK_JAVA_OPTIONS` dan
  tanpa `GRADLE_OPTS`**: Gradle menyaring env saat mem-fork worker.
  Worker juga tidak mewarisi `org.gradle.jvmargs` (hanya `-Xmx512M` +
  flag implisit). Artinya: **tidak ada jalur yang sudah dicoba yang
  bisa menaruh `-Djava.net.preferIPv4Stack=true` di baris perintah JVM
  worker** — `org.gradle.jvmargs` membuang `-D`, `-D` di baris perintah
  tidak diteruskan ke daemon (dibuktikan daemon hidup pid 26272:
  cmdline hanya `-Xmx1g`), `GRADLE_OPTS` hanya untuk client,
  `JDK_JAVA_OPTIONS` disaring dari env worker.
- Yang belum dicoba (butuh persetujuan untuk retry): `_JAVA_OPTIONS`
  (env var HotSpot yang dibaca JVM saat start — mungkin lolos dari
  filter env Gradle karena namanya berbeda) sebagai `export
  _JAVA_OPTIONS="-Djava.net.preferIPv4Stack=true"` sebelum build; atau
  menjalankan build lewat Tooling API embedded (tanpa daemon sama
  sekali); atau memindahkan pekerjaan SQLDelight keluar dari worker
  (bukan wewenang audit — mengubah konfigurasi plugin). Bila semua
  gagal, jalan keluar terakhir adalah menjalankan test di mesin/CI
  lain yang loopback-nya normal — build ini tidak pernah hijau di VM
  ini karena alasan infrastruktur, bukan karena kode scraper.
