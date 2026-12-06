# Security & Privacy Review — BacaBareng 30-Feature Expansion

- **Pemilik dokumen:** Agent 11 — Security, Privacy & Threat Modeling
- **Tanggal:** 2026-12-06 ~21:09 WIB (perintah GAS owner 21:08 WIB)
- **Addendum Stage 1:** 2026-12-06 ~21:27 WIB (Agent 11) — lihat §7.
  SEC-01 **DEFERRED** atas perintah eksplisit owner 21:26 WIB; §7.3 aturan
  secret Stage 4; §7.4 matriks keamanan per provider; §7.5 kebijakan
  gambar; §7.6 monetisasi vs batas komersial; §7.7 risk register
  (suplemen 04-provider-research.md §14); §7.8 mal-lookup/Jikan.
- **Addendum Stage 4:** 2026-12-07 (Agent 11) — lihat §8.
  Encrypted credential store (gate Stage 4) + keputusan S7 per provider +
  checklist owner + tenggat cursor MangaBaka 2026-12-26 (dampak: tidak ada
  untuk pengguna saat ini).
- **Ruang lingkup:** STAGE 0/1 — riset/audit saja, BUKAN implementasi
- **Baseline repo:** `~/workspace/BacaBareng/`, branch lokal `main` di `0c8c9c81`
  (isi sama persis dengan remote `93c91c182fdf35114b8ccd8317aaad21344a1d98`)
- **Aturan yang dipatuhi:** tidak ada kode produksi diubah, tidak ada
  commit/push, tidak ada Gradle dijalankan (lokal diblokir, DECISIONS.md #20)
- **Dokumen acuan:** `TASK_1.md`, `TASK_2.md` (guardrail 6–9, Stage 9,
  STOP condition), `AGENTS.md`, `DECISIONS.md` (#11, #12, #14, #19),
  `docs/SKILLS-FEATURE-EXPANSION.md` §3 (Agent 11), §5, §6
- **Skill yang dibaca penuh:**
  `mdskills/learned/security-auditor-skill/SKILL.md`,
  `mdskills/learned/security-threat-model/SKILL.md`,
  `skills-all/openclaw-easy/learned/security-best-practices/SKILL.md`,
  `skills-all/openclaw-easy/learned/oauth/SKILL.md`,
  `skills-all/openclaw-easy/learned/legal/SKILL.md`,
  `skills-all/openclaw-easy/learned/mal-lookup/SKILL.md`
- **Metode:** audit baca kode (grep + baca file) atas jalur auth, token,
  network, WebView, backup, notifikasi, Manifest, sumber bawaan, ekstensi.
  Setiap temuan mencantumkan path kode sebagai bukti. Yang tidak bisa
  diverifikasi dari disk ditulis **tidak terverifikasi** — bukan dikarang.
- **Catatan keamanan laporan ini:** nilai secret TIDAK pernah ditulis di
  dokumen ini. Temuan secret hanya menyebut file + baris + nama konstanta.
  Siapa pun yang menindaklanjuti SEC-01 harus merotasi secret tersebut
  lewat kanal aman, bukan lewat chat/dokumen.

---

## 0. Ringkasan eksekutif

| Area | Keadaan baseline |
|---|---|
| Token tracker | Disimpan **plaintext** di SharedPreferences default (SEC-02, High). Tidak ada `EncryptedSharedPreferences` di repo (0 hit). |
| Secret di kode | **ADA** — `CLIENT_SECRET` hardcoded di 4 tracker (SEC-01, Critical). Bertentangan langsung dengan DECISIONS.md #11 ("Tidak ada secret/API key di kode atau APK"). |
| OAuth | Campuran: PKCE S256 benar di Comick/MangaBaka; PKCE plain di MAL; **implicit flow** di AniList; **tanpa validasi `state`** di 5 dari 7 provider OAuth (SEC-03, High). |
| Jaringan | HTTPS untuk semua sumber bawaan + API tracker; tapi `cleartextTrafficPermitted=true` global + trust user CA (SEC-04, High). Tanpa certificate pinning (risiko diterima, §1.4). |
| WebView | JS aktif + cookie pihak ketiga aktif; Safe Browsing **dimatikan**; bridge Cloudflare sempit dan terisolasi dengan baik (SEC-06, Medium). |
| Backup `.tachibk` | Protobuf + gzip **tanpa enkripsi**; opsi `privateSettings` bisa mengekspor token plaintext (SEC-05, High). |
| Notifikasi | Judul manga tampil di lock screen; sudah ada toggle `hideNotificationContent` (SEC-07, Medium). |
| Telemetri | `app/google-services.json` **tidak ada** (terverifikasi) — DECISIONS.md #12 dipatuhi di titik ini. |
| TMDB | Tidak ada key TMDB di kode (0 hit `tmdb`/`themoviedb` di `app/`, `core/`, `data/`, `domain/`, `source-api/`). Baseline bersih. |
| Ekstensi APK | Model trust-on-first-use + verifikasi signature vs signing key store (SEC-08, Medium). Ekstensi berjalan in-process dengan izin penuh aplikasi. |

**Keputusan rilis:** 1 temuan **Critical** (SEC-01) = **blocker rilis** untuk
klaim apa pun bahwa "tidak ada secret di kode/APK" dan untuk Stage 9.
SEC-02/SEC-03/SEC-04/SEC-05 (High) harus punya rencana mitigasi yang
disetujui koordinator sebelum Stage 4 (adapter provider) dimulai, karena
F07/F12/F16/F30 semuanya menyentuh token, sync, dan notifikasi.

> **Stage 1 (2026-12-06 21:26 WIB):** SEC-01 **DEFERRED atas perintah
> eksplisit owner** ("biarin saja hardcode itu") — severity tetap
> Critical, status berubah dari "blocker rilis, harus dibereskan sebelum
> Stage 4" menjadi "ditunda atas keputusan owner; risiko tetap tercatat
> dan tetap berlaku". Konsekuensi dan syarat penundaan ada di §7.1.
> Selama deferral ini berlaku, **tidak ada klaim rilis yang boleh
> menyatakan "tidak ada secret di kode/APK"** (DECISIONS.md #11 sedang
> dilanggar oleh pengecualian yang didokumentasikan ini — lihat §7.1.4).
> SEC-02/SEC-03/SEC-04/SEC-05 tetap High dan tetap menjadi gate Stage 4.

---

## 1. Permukaan serangan saat ini (baseline dari kode)

### 1.1 Auth tracker — penyimpanan token: PLAINTEXT SharedPreferences

**Bukti rantai penyimpanan (lengkap, diverifikasi):**

1. Token OAuth disimpan sebagai string JSON lewat
   `TrackPreferences.trackToken(tracker)` —
   `app/src/main/java/com/bacabareng/domain/track/service/TrackPreferences.kt:47`:
   `preferenceStore.getString(Preference.privateKey("track_token_${tracker.id}"), "")`.
   Pemanggilnya di semua tracker, mis. `Bangumi.kt:134-135`,
   `Kitsu.kt:224-225`, `Shikimori.kt:151-152`, `MangaBaka.kt:167-168`,
   `Comick.kt:123-124` — masing-masing `trackToken(this).set(json.encodeToString(oauth))`
   dengan `oauth` berisi `access_token` + `refresh_token` (DTO di
   `*/dto/*OAuth.kt`, mis. `BGMOAuth.kt:12,19`, `KitsuOAuth.kt:10,16`).
2. `PreferenceStore` diimplementasi `AndroidPreferenceStore`
   (`core/common/src/main/kotlin/bacabareng/core/common/preference/AndroidPreferenceStore.kt:24-26`)
   di atas `PreferenceManager.getDefaultSharedPreferences(context)` —
   SharedPreferences XML biasa di direktori privat aplikasi, **tanpa
   enkripsi**.
3. Grep `EncryptedSharedPreferences|EncryptedFile|MasterKey` di seluruh
   repo: **0 hit**. Tidak ada DataStore terenkripsi untuk kredensial.
4. Prefiks `__PRIVATE_` (`Preference.kt:29-35`) hanya menandai kunci
   sebagai "jangan ikut backup tanpa persetujuan user" — **bukan enkripsi**.
   Fungsinya hanya dipakai `PreferenceBackupCreator` untuk memfilter
   backup (lihat §1.6).
5. Lebih parah: **access token juga disalin ke kolom password** lewat
   `saveCredentials(username, accessToken)` — `BaseTracker.kt:105-106`
   memanggil `trackPreferences.setCredentials(...)` yang menulis
   `trackPassword` (`TrackPreferences.kt:36-44`). Contoh:
   `Anilist.kt:240`, `MyAnimeList.kt:148`, `Bangumi.kt:123`,
   `Shikimori.kt:140`, `MangaBaka.kt:147`, `Comick.kt:110`,
   `Hikka.kt:169`. Token yang sama kini ada di **dua kunci plaintext**.
   `MangaUpdates.kt:135,144` menyimpan **session token** dengan cara yang
   sama di kolom password.

**Siapa yang bisa membaca:** aplikasi lain tidak bisa (MODE_PRIVATE +
`allowBackup=false`, lihat §1.8), tapi: (a) perangkat rooted / malware
dengan root, (b) siapa pun yang memegang file backup bila user
mengaktifkan `privateSettings` (§1.6), (c) forensik perangkat yang tidak
terkunci/terenkripsi. Token AniList/MAL/Kitsu/Shikimori/Bangumi bersifat
long-lived (refresh token) — sekali bocor, penyerang bisa membaca dan
**mengubah** daftar baca/tonton korban di layanan tracker sampai token
dicabut dari sisi provider.

**Mitigasi (lokasi kode):** migrasi `trackToken` + `trackPassword` ke
`EncryptedSharedPreferences` (AndroidX Security, kunci di Android
Keystore) di `AndroidPreferenceStore` atau di `TrackPreferences`
khusus kredensial; migrasi satu arah dengan penghapusan kunci lama
setelah pemindahan; token baru (F12, F07) WAJIB memakai store terenkripsi
sejak awal. Ini prasyarat Stage 4/Stage 9 (lihat SEC-02).

### 1.2 OAuth redirect handling — tidak konsisten, 5 dari 7 tanpa `state`

**Bukti:**

- Redirect dideklarasikan di `app/src/main/AndroidManifest.xml`
  (activity `TrackLoginActivity`, `exported=true`, scheme `bacabareng`,
  host `anilist-auth`, `bangumi-auth`, `mangabaka-auth`,
  `myanimelist-auth`, `shikimori-auth`, `hikka-auth`; plus scheme
  `com.bacabareng.app` host `comick-auth`).
- Penanganan di
  `app/src/main/java/com/bacabareng/app/ui/setting/track/TrackLoginActivity.kt`:
  query/fragment dipecah manual (`split("&")`, `Uri::decode`) lalu
  `when (uri.host)` memanggil `login(code/token)` **tanpa memeriksa
  `state` kecuali Comick dan MangaBaka** (`handleComick` /
  `handleMangaBaka` memanggil `verifyOAuthState(state)`; Comick
  `ComickApi.kt:266,280-314`, MangaBaka `MangaBakaApi.kt:266,292-321` —
  state random Base64-URL, diverifikasi dengan perbandingan string).
- **AniList memakai implicit flow** — `AnilistApi.kt:206-210`:
  `response_type=token`, `client_id=16329`, tanpa `state`, tanpa PKCE.
  Token akses dikirim sebagai **fragment URL** dan dibaca lewat
  `data["access_token"]` (`TrackLoginActivity.kt:32`). Ini flow yang
  sudah deprecated (skill `oauth`: "Implicit flow: deprecated — don't
  use"). Token di fragment bisa bocor ke log browser/riwayat dan tidak
  ada ikatan antara request dan callback.
- **MAL memakai PKCE plain, bukan S256** —
  `MyAnimeListApi.kt:283,310-313`: `getPkceChallengeCode()` mengembalikan
  `codeVerifier` itu sendiri sebagai challenge (tanpa SHA-256).
  `PkceUtil.generateS256Codes()` ada (`app/src/main/java/com/bacabareng/app/util/PkceUtil.kt`)
  tapi MAL tidak memakainya; komentar di `ComickApi.kt:318` dan
  `MangaBakaApi.kt:325` menegaskan "unlike MAL" — Comick/MangaBaka
  memakai S256 dengan benar (`code_challenge_method=S256`).
- **Custom scheme bukan kanal eksklusif:** scheme `bacabareng://`
  bisa didaftarkan aplikasi lain; Android tidak menjamin aplikasi mana
  yang menerima deep link custom scheme (tidak ada App Links /
  `autoVerify`). Ditambah tidak ada validasi `state`, serangan login-CSRF
  realistis: korban mengklik tautan jahat → aplikasi terikat ke akun
  tracker milik penyerang → progres baca/tonton korban tersinkron ke
  akun penyerang (kebocoran daftar bacaan + integritas data).
- Tidak ada validasi `redirect_uri` di sisi aplikasi (tidak ada
  `redirect_uri` yang dikirim di `authUrl()` mana pun — diverifikasi
  untuk AniList, MAL, Comick, MangaBaka); keamanan bertumpu pada
  pencocokan scheme/host di Manifest saja.

**Mitigasi:** samakan semua provider ke Authorization Code + PKCE S256
+ `state` random yang diverifikasi (pola Comick/MangaBaka sudah benar —
jadikan pola baku); migrasikan AniList dari `response_type=token` ke
`code` + PKCE (butuh registrasi ulang OAuth app AniList bila perlu);
tambahkan `redirect_uri` eksplisit per provider; pertimbangkan App Links
terverifikasi bila ada domain milik BacaBareng (saat ini tidak ada —
keputusan owner, lihat §4 pertanyaan terbuka). Lihat SEC-03.

### 1.3 Penyimpanan API key / secret — ADA temuan (SEC-01)

**Bukti (nama konstanta + lokasi saja; nilai tidak dikutip di dokumen ini):**

| File | Baris | Konstanta |
|---|---|---|
| `app/src/main/java/com/bacabareng/app/data/track/bangumi/BangumiApi.kt` | 182 | `CLIENT_SECRET` |
| `app/src/main/java/com/bacabareng/app/data/track/hikka/HikkaApi.kt` | 211 | `CLIENT_SECRET` |
| `app/src/main/java/com/bacabareng/app/data/track/kitsu/KitsuApi.kt` | 264 | `CLIENT_SECRET` |
| `app/src/main/java/com/bacabareng/app/data/track/shikimori/ShikimoriApi.kt` | 222 | `CLIENT_SECRET` |
| + `CLIENT_ID` hardcoded di semua tracker | mis. `MyAnimeListApi.kt:270`, `AnilistApi.kt:204` | `CLIENT_ID` (public ID — risiko rendah, dicatat saja) |

- Total 11 baris `const val CLIENT_ID/CLIENT_SECRET` di
  `app/src/main/java/com/bacabareng/app/data/track/`.
- Secret ini dikirim dalam body token/refresh di tiap tracker
  (mis. `BangumiApi.kt:157-158,202-205`, `KitsuApi.kt:194-195,271-274`,
  `ShikimoriApi.kt:206-207,233-236`) — artinya secret ikut terkirim dari
  perangkat user dan dapat diekstrak dari APK hasil dekompilasi
  (APK tidak terenkripsi; secret di string constant mudah ditemukan).
- **Kontradiksi dengan DECISIONS.md #11** ("Tidak ada secret/API key di
  kode atau APK"). Secret ini warisan upstream Mihon (public client
  untuk aplikasi mobile — pola umum tapi tetap melanggar guardrail
  TASK_2 butir 8 dan keputusan proyek sendiri).
- **CI tidak menangkap ini:** langkah secret-scan di
  `.github/workflows/build.yml:30-45` hanya memindai pola private key,
  `ghp_`, `github_pat_`, `AKIA`, `xox[baprs]-` — **tidak ada pola
  `CLIENT_SECRET` / API key generik**. Scan hijau bukan bukti tidak ada
  secret.

**Mitigasi (SEC-01, blocker):** hapus `CLIENT_SECRET` dari kode;
untuk public client mobile, pakai PKCE-only tanpa secret (sesuai skill
`oauth`: "Never embed client_secret in mobile apps — it will be
extracted"); bila provider mewajibkan secret, alihkan token exchange
melalui backend milik proyek (saat ini tidak ada backend aktif — lihat
§4) atau minta owner mendaftarkan ulang OAuth app sebagai public client.
**Rotasi keempat secret di atas di sisi provider** karena sudah pernah
masuk repo publik `Cukurikik/BacaBareng` — penghapusan dari kode tidak
menghapusnya dari riwayat git. Jangan pernah menulis nilai secret di
chat, dokumen, atau commit message.

### 1.4 Network client — HTTPS benar, cleartext global, tanpa pinning

**Bukti:**

- Client utama `NetworkHelper`
  (`core/common/src/main/kotlin/com/bacabareng/app/network/NetworkHelper.kt:28-95`):
  OkHttp, timeout connect/read 30 dtk, call 2 mnt, cache 5 MiB,
  `AndroidCookieJar` (cookie WebView bersama — lihat §1.5),
  interceptor Cloudflare + User-Agent, DoH opsional (Cloudflare/Google/
  AdGuard/Quad9/dst.).
- **Tidak ada `CertificatePinner`, `hostnameVerifier` kustom, atau
  `TrustManager` kustom** (grep 0 hit) — TLS memakai validasi sistem
  default. Ini keputusan yang bisa diterima untuk aplikasi reader
  (pinning akan memecahkan sumber buatan user + tracker self-hosted),
  dicatat sebagai **risiko yang diterima**, bukan temuan untuk diperbaiki
  membabi buta.
- **Cleartext diizinkan global:**
  `app/src/main/res/xml/network_security_config.xml:5`
  `cleartextTrafficPermitted="true"` pada `base-config` (bukan
  per-domain), dengan komentar "Need to allow cleartext traffic for some
  sources". Konsekuensi: sumber/ gambar `http://` apa pun (mis. gambar
  chapter dari host lama — lihat `KomikDewasaSourceTest.kt:69,124` yang
  memakai `http://img2.linksaya.com/...`) dan tracker self-hosted
  (Kavita/Komga/Suwayomi, URL buatan user) bisa lewat HTTP tanpa
  enkripsi; token/session cookie tracker self-hosted bisa disadap di
  jaringan yang sama.
- **User CA dipercaya:**
  `network_security_config.xml` memuat `<certificates src="user" />`
  — perangkat dengan CA buatan user (atau CA yang dipasang malware/
  profil MDM) dapat MITM TLS aplikasi, termasuk ke API tracker.
- Semua `baseUrl` 9 sumber bawaan memakai **HTTPS** (terverifikasi —
  `MangatoonSource.kt:34`, `KomikDewasaSource.kt:33`,
  `KomikuSource.kt:30`, `AnoboySource.kt:33`, `JucelebritySource.kt:38`,
  `ZhuxiManhwaSource.kt:37`, `LsScanlationSource.kt:42`,
  `AsuraScansSource.kt:46`, `ThriveSource.kt:41`).
- Semua endpoint API tracker memakai HTTPS (`https://anilist.co`,
  `https://api.myanimelist.net`, `https://bgm.tv`, dst. — diverifikasi
  dari konstanta URL di `*Api.kt`).
- **Cookie jar bersama WebView:** `AndroidCookieJar`
  (`core/common/src/main/kotlin/com/bacabareng/app/network/AndroidCookieJar.kt`)
  memakai `android.webkit.CookieManager` global — cookie sesi sumber
  (termasuk `cf_clearance` Cloudflare) dibagikan antara OkHttp dan
  WebView, dan cookie pihak ketiga diterima di WebView
  (`setAcceptThirdPartyCookies(this, true)` di `WebViewUtil.kt:103-118`).
  Cookie sesi situs yang dibuka di WebView dalam aplikasi dapat dipakai
  ulang oleh client HTTP, dan sebaliknya.

**Mitigasi (SEC-04):** persempit cleartext ke daftar domain yang
benar-benar butuh (per-domain `<domain-config>`) dan dokumentasikan
alasannya; pertimbangkan `cleartextTrafficPermitted=false` untuk
domain tracker/API; beri peringatan di UI bila user memasukkan URL
tracker self-hosted `http://` (Kavita/Komga/Suwayomi); evaluasi
apakah `src="user"` masih diperlukan — bila tidak, hapus (default
Android 7+ sudah tidak percaya user CA; konfigurasi ini secara
sengaja mengembalikannya).

### 1.5 WebView — bridge sempit dan bagus; Safe Browsing mati

**Bukti:**

- WebView dipakai di: `WebViewActivity` / `WebViewScreenContent.kt`
  (buka situs sumber, login tracker berbasis WebView, ChallengeWebView
  Cloudflare), `ReaderActivity` (buka halaman di WebView), dan
  `SettingsAdvancedScreen.kt:224` (cek versi WebView).
- `setDefaultSettings()` (`WebViewUtil.kt`, `core/common/src/main/kotlin/com/bacabareng/app/util/system/WebViewUtil.kt`):
  `javaScriptEnabled = true`, `domStorageEnabled = true`,
  `setSupportMultipleWindows(true)`, `setSupportZoom(true)`,
  cookie pihak ketiga aktif. Ini setelan yang diperlukan untuk
  challenge Cloudflare + login tracker — dapat diterima, tapi
  memperluas permukaan XSS/iklan berbahaya dari situs sumber.
- **Tidak ada `addJavascriptInterface` umum.** Satu-satunya bridge
  adalah di `CloudflareInterceptor.kt:180-186` (fallback bila fitur
  isolated world tidak tersedia): objek anonim dengan satu method
  `@JavascriptInterface fun postMessage(event: String)` yang hanya
  memanggil `onChallengeEvent(event)` — switch atas tiga nilai string
  (`interactiveBegin`, `fail`, lainnya diabaikan) (`CloudflareInterceptor.kt:148-158`).
  Jalur utama memakai **isolated world + WebMessageListener**
  (`CloudflareInterceptor.kt:161-178`) dengan origin dibatasi ke
  `originalRequest.url.origin()` dan hanya main frame
  (`if (isMainFrame)`). Bridge dilepas setelah selesai
  (`removeJavascriptInterface` / `removeWebMessageListener`,
  `CloudflareInterceptor.kt:249-257`). **Ini implementasi yang baik
  dan menjadi contoh pola yang harus ditiru adapter baru.**
- `WebView.setWebContentsDebuggingEnabled(true)` hanya bila
  `BuildConfig.DEBUG && FLAG_DEBUGGABLE`
  (`WebViewScreenContent.kt:362`) — benar, tidak aktif di release.
- **Safe Browsing dimatikan:** `app/src/main/AndroidManifest.xml`
  `<meta-data android:name="android.webkit.WebView.EnableSafeBrowsing" android:value="false" />`.
  Konsekuensi: WebView tidak memperingatkan situs phishing/malware —
  relevan karena WebView membuka situs sumber pihak ketiga dan halaman
  login tracker. `WebView.MetricsOptOut=true` di manifest yang sama
  adalah **positif privasi** (menonaktifkan telemetri WebView).
- `shouldOverrideUrlLoading` di `WebViewScreenContent.kt:144-159`
  memuat ulang URL dengan header sumber — URL apa pun yang diklik di
  WebView sumber tetap di dalam WebView aplikasi (bukan browser
  eksternal); tidak ada validasi skema di cuplikan yang dibaca —
  **tidak terverifikasi** apakah skema non-http(s) (mis. `intent://`)
  difilter di sana.

**Mitigasi (SEC-06):** aktifkan kembali Safe Browsing
(`EnableSafeBrowsing=true`) kecuali ada alasan terukur; verifikasi
filter skema di `shouldOverrideUrlLoading`; larang
`addJavascriptInterface` baru di luar pola isolated-world Cloudflare;
tetapkan WebView minimum versi sudah ada (`MINIMUM_WEBVIEW_VERSION=118`,
`WebViewUtil.kt:21`) — pertahankan dan naikkan berkala.

### 1.6 Backup `.tachibk` — tanpa enkripsi; token bisa ikut bila user mengaktifkan opsi

**Bukti:**

- Format: protobuf (`BackupStream.kt`, `BackupDecoder.kt`) + gzip
  (`BackupCreator.kt:96` `.gzip()`, `BackupDecoder.kt:76` magic bytes
  `0x1f8b`). **Tidak ada enkripsi** di seluruh direktori
  `app/src/main/java/com/bacabareng/app/data/backup/` (grep
  `encrypt|Cipher|AES` = 0 hit). Siapa pun yang mendapat file `.tachibk`
  bisa membacanya dengan alat standar.
- **Isi backup (selalu):** judul manga, URL tracker, status, skor,
  progres baca, tanggal mulai/selesai, riwayat, kategori —
  `BackupTracking.kt` (field 1–12, 100) dan `BackupManga`. Ini data
  profil bacaan yang sensitif secara privasi (termasuk judul NSFW —
  lihat §1.9).
- **Token TIDAK ikut secara default — tapi BISA ikut:**
  `PreferenceBackupCreator.kt` membungkus semua preferensi aplikasi +
  preferensi sumber lewat `withPrivatePreferences(includePrivatePreferences)`,
  yang memfilter kunci `__PRIVATE_` bila `include=false`.
  `BackupOptions.privateSettings` **default `false`**
  (`BackupOptions.kt:16`) dan hanya aktif bila user mencentang
  "private settings" di UI backup (terikat ke `appSettings ||
  sourceSettings`). Bila aktif, **seluruh JSON OAuth (access +
  refresh token) ikut terekspos dalam file backup plaintext**.
  Ini desain yang sadar (opt-in eksplisit + label "private"), tapi
  label UI harus menjelaskan risikonya — **tidak terverifikasi**
  apakah teks UI menjelaskan bahwa token ikut tersimpan.
- **Jalur penyebaran file:** `BackupNotifier.kt:74-85`
  `showBackupComplete` menampilkan path file + aksi berbagi
  (`NotificationReceiver.shareBackupPendingActivity`) — user bisa
  mengirim backup berisi token ke aplikasi lain dengan satu ketuk.
- **Restore:** file `.tachibk` bisa dibuka dari aplikasi lain lewat
  intent-filter di `MainActivity` (scheme `file`/`content`,
  `mimeType="*/*"`, pola path `*.tachibk`). Ada `BackupFileValidator`
  (`BackupFileValidator.kt`) — **kedalaman validasi kontennya tidak
  terverifikasi** ronde ini (tidak dibaca penuh); restore file
  berbahaya diasumsikan tervalidasi strukturnya saja, bukan
  kepercayaannya (file backup bukan format yang ditandatangani).

**Mitigasi (SEC-05):** jangan pernah memasukkan token ke backup
(meskipun `privateSettings=true` — kecualikan kunci `track_token_*`
secara eksplisit, bukan hanya lewat prefiks); tawarkan enkripsi backup
berbasis kata sandi pengguna di masa depan (F07/F28 terkait — butuh
keputusan owner); beri peringatan di UI backup saat `privateSettings`
dicentang; dokumentasikan bahwa `.tachibk` adalah file sensitif
(jangan diunggah ke cloud publik / dikirim ke orang lain).

### 1.7 Log — kontrol sudah baik; satu celah kecil

**Bukti:**

- `NetworkHelper.kt:44-53`: HTTP logging hanya aktif bila
  `verboseLogging` menyala; level `HEADERS` (bukan `BODY` — baik);
  `Authorization` dan `Auth` di-redact **hanya bila**
  `redactSensitiveHeaders` menyala.
- Default aman: `NetworkPreferences.kt:18-26`
  `redactSensitiveHeaders` default `true`,
  `verboseLogging` default `isDebugBuild` (mati di release).
  Pengaturan ini terekspos di `SettingsAdvancedScreen.kt:94-104`.
- Grep `logcat` di `app/src/main/java/com/bacabareng/app/data/track/`
  yang menyebut token/auth/password: **0 hit** — tidak ada bukti token
  ditulis ke log di jalur tracker.
- **Celah:** header `Cookie` / `Set-Cookie` **tidak** di-redact —
  `HttpLoggingInterceptor` level HEADERS akan mencatat nilai cookie
  (termasuk `cf_clearance` dan cookie sesi sumber) bila user menyalakan
  verbose logging dan mematikan redact. Selain itu `CloudflareInterceptor.kt`
  mencatat URL request di log error renderer
  (`logcat ... url=$origRequestUrl`) — URL bisa mengandung token
  query pada provider yang memakai token di URL (tidak ada di tracker
  saat ini — dicatat sebagai risiko rendah).
- Crash reporting: `app/build.gradle.kts:28,114-115` masih menerapkan
  plugin Firebase Crashlytics (`mappingFileUploadEnabled`), tapi
  `app/google-services.json` **tidak ada** (terverifikasi) dan build CI
  memakai `-Pinclude-telemetry=false` (DECISIONS.md #10/#12).
  **Status varian telemetry di build lokal/CI tidak terverifikasi**
  ronde ini (file `telemetry/build.gradle.kts` tidak dibaca).

**Mitigasi:** tambahkan `Cookie`/`Set-Cookie` ke daftar redact;
pastikan verbose logging tidak pernah aktif by default di release
(sudah benar — pertahankan); sebelum Stage 9, audit log di jalur baru
(F07 sync, F26 search) dengan grep yang sama.

### 1.8 Permission aplikasi (Manifest) — daftar + justifikasi

`app/src/main/AndroidManifest.xml` (terverifikasi penuh):

| Permission | Justifikasi | Penilaian |
|---|---|---|
| `INTERNET` | Inti aplikasi (sumber, tracker) | Wajar |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Kebijakan Wi-Fi-only download (F04) | Wajar |
| `WRITE_EXTERNAL_STORAGE` (+ `requestLegacyExternalStorage=true`, `preserveLegacyExternalStorage=true`) | Legacy; targetSdk 36 membuat flag legacy **diabaikan sistem** — kode mati yang menyesatkan | Low — hapus flag + permission bila unduhan sudah Storage Access Framework / media store |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `WAKE_LOCK` | Download + update library + backup di background | Wajar |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Update terjadwal tetap jalan | Medium — minta pengecualian baterai adalah pola yang ditandai Play Store; dokumentasikan kebutuhan dan tawarkan tanpa itu (WorkManager tetap jalan) |
| `REQUEST_INSTALL_PACKAGES`, `REQUEST_DELETE_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` | Instalasi/update ekstensi APK | Wajar untuk model ekstensi; risiko lihat §1.10 |
| `QUERY_ALL_PACKAGES` | Melihat ekstensi terinstal (API 30+) | Medium — permission sensitif Play Store (`tools:ignore="QueryAllPackagesPermission"` sudah ada); pertimbangkan `<queries>` per-package sebagai pengganti bila memungkinkan |
| `POST_NOTIFICATIONS` | Notifikasi update/download (F16) | Wajar, runtime permission |
| `READ_APP_SPECIFIC_LOCALES` | Per-app locale | Wajar |
| `allowBackup=false` | **Positif** — mencegah `adb backup` menyedot DB + SharedPreferences berisi token | Pertahankan |
| Shizuku provider `exported=true` + `INTERACT_ACROSS_USERS_FULL` | Instalasi ekstensi via Shizuku (`ShizukuInstaller.kt`, `ShellInterface.kt`) | Medium — provider exported dengan permission sistem; verifikasi bahwa Shizuku benar-benar dipakai user vs kode mati (tidak terverifikasi ronde ini) |

**Aturan untuk F01–F30:** jangan tambah permission tanpa kebutuhan
terdokumentasi + persetujuan koordinator (TASK_2 Stage 9). Kandidat
yang mungkin diminta nanti: lokasi (tidak perlu — kalender musiman dari
data provider, bukan lokasi), mikrofon/kamera (tidak perlu), kontak
(tidak perlu).

### 1.9 Sumber bawaan / scraper — 9 sumber, risiko dewasa + Cloudflare

**Bukti:** `BundledSources.kt` — 9 sumber:
Mangatoon, KomikDewasa, Komiku, ZhuxiManhwa, LsScanlation, AsuraScans,
Thrive, Anoboy, Jucelebrity. Semua `baseUrl` HTTPS (§1.4).

- **Konten dewasa:** `KomikDewasaSource.kt:37` dan
  `MangatoonSource.kt:38` = `ContentWarning.NSFW`;
  `JucelebritySource.kt:42` dan `LsScanlationSource.kt:46` = `MIXED`;
  default `BundledHttpSource.kt:27` = `SAFE`. Filter lewat
  `SourcePreferences.enabledContentWarnings`
  (`SourcePreferences.kt:46`) — toggle sudah ada (DECISIONS.md #19).
  **Tidak terverifikasi** ronde ini: apakah sumber NSFW tersembunyi
  secara default untuk user baru (nilai default `enabledContentWarnings`)
  dan apakah konten NSFW ikut muncul di notifikasi update / widget /
  riwayat (F29) tanpa filter yang sama.
- **Cloudflare:** `AsuraScansSource` hanya browse/cari terverifikasi;
  detail/chapter/baca belum (Cloudflare 403 ke curl — DECISIONS.md #19).
  `CloudflareInterceptor` (§1.5) menyelesaikan challenge lewat WebView
  — ini **bypass anti-bot** yang disediakan upstream Mihon. Untuk
  ekspansi: jangan tambahkan mekanisme bypass yang lebih kuat (otomasi
  headless, pemecah CAPTCHA, rotasi identitas). Scraper baru wajib
  lolos review legal dulu (lihat §3).
- **Tidak ada video player** (DECISIONS.md #19) — sumber anime
  (Anoboy) hanya katalog + detail + daftar episode; ini membatasi
  permukaan serangan (tidak ada pemutar video pihak ketiga / DRM).
- **Risiko scraper generik:** parser HTML atas konten pihak ketiga
  (judul, URL gambar) — risiko XSS tersimpan rendah di Compose
  (tidak ada `Html.fromHtml` tanpa sanitasi yang ditemukan ronde ini —
  **tidak terverifikasi** secara menyeluruh), risiko utama adalah
  perubahan struktur situs + konten berbahaya yang lolos (iklan,
  redirect).

### 1.10 Ekstensi APK — trust-on-first-use, in-process

**Bukti:**

- `ExtensionLoader.kt:76-78`: ekstensi harus bertanda tangan; update
  harus memakai signature yang sama (subset check).
  `ExtensionLoader.kt:369-374`: bila signature tidak cocok dengan
  store mana pun dan belum di-trust user → `Extension.NotLoaded.Reason.Untrusted`.
- `TrustExtension.kt:21-38`: trust disimpan sebagai string
  `"$pkgName:$versionCode:$signatureHash"` di preferensi
  (`SourcePreferences.trustedExtensions`) — keputusan user per versi;
  `revokeAll()` tersedia. Trust otomatis bila signature cocok dengan
  `signingKey` store yang terdaftar (`ExtensionManager.kt:407`,
  `ExtensionInstaller.kt:93`).
- **Risiko residual:** setelah di-trust, ekstensi berjalan **in-process**
  dengan seluruh izin aplikasi (INTERNET, storage, akses DB/library
  lewat API sumber). Ekstensi jahat yang lolos trust pengguna bisa
  mencuri token tracker dari SharedPreferences yang sama (SEC-02
  memperbesar dampak ini) dan mengakses seluruh library. Deep link
  `bacabareng://add-repo` / `extension-store` (`AndroidManifest.xml`)
  memungkinkan situs web menambahkan repo ekstensi bila user mengetuk
  tautan — tidak ada allowlist repo; keputusan sepenuhnya di tangan
  user.
- **Positif:** model ini transparan (user diperingatkan sebelum trust),
  jauh lebih baik daripada instalasi diam-diam; `UPDATE_PACKAGES_WITHOUT_USER_ACTION`
  hanya berlaku untuk paket yang sudah dimiliki (sistem membatasi).

**Mitigasi:** pertahankan prompt trust + tampilkan fingerprint
signature di dialog trust (verifikasi apakah dialog sudah menampilkan
fingerprint — **tidak terverifikasi** ronde ini); jangan pernah
mengaktifkan auto-trust untuk store baru tanpa persetujuan owner;
edukasi di UI tambah-repo bahwa repo pihak ketiga = kode yang berjalan
dengan izin penuh aplikasi.

### 1.11 Hal lain yang diperiksa (negatif — tidak ditemukan)

- **TMDB:** 0 hit di kode produksi — tidak ada key yang bocor, tidak
  ada adapter yang perlu diaudit.
- **Firebase/telemetri di repo:** `app/google-services.json` tidak ada;
  `WebView.MetricsOptOut=true`; tidak ada panggilan analytics di jalur
  yang diaudit. (Status modul `telemetry/` tidak terverifikasi — §1.7.)
- **Token di log tracker:** 0 hit (§1.7).
- **Certificate pinning / TrustManager kustom:** 0 hit (§1.4).
- **`EncryptedSharedPreferences`:** 0 hit (§1.1).
- **Deep link lain:** `DeepLinkActivity` (`exported=true`, aksi
  `SEARCH` + `SEND` text/plain) menerima teks/URL dari aplikasi lain —
  entry point yang wajar untuk "bagikan ke BacaBareng"; risiko rendah,
  URL yang diterima diteruskan ke pencarian — **tidak terverifikasi**
  apakah URL `file://`/skema aneh difilter sebelum dipakai.

---

## 2. Threat model untuk ekspansi F01–F30

### 2.1 Model sistem & trust boundary

```mermaid
flowchart TB
    subgraph Device["Perangkat user (trust: OS + lock screen)"]
        App["Aplikasi BacaBareng\n(Compose + Room + WorkManager)"]
        Prefs["SharedPreferences\n(token plaintext — SEC-02)"]
        DB["Room DB\n(library, riwayat, progres)"]
        DL["File unduhan + backup .tachibk\n(tanpa enkripsi — SEC-05)"]
        WV["WebView\n(login tracker, challenge CF)"]
        Ext["Ekstensi APK in-process\n(trust-on-first-use)"]
    end
    subgraph Providers["Pihak ketiga (untrusted input)"]
        Src["9 sumber bawaan + sumber ekstensi\n(HTML/JSON pihak ketiga)"]
        Trk["Tracker: AniList, MAL, Kitsu,\nShikimori, Bangumi, MangaBaka,\nComick, Hikka, MangaUpdates,\nKavita/Komga/Suwayomi"]
        New["Provider baru F11/F19/F23:\nTMDB, TVmaze, AniList GraphQL,\nJikan — BELUM ADA"]
    end
    subgraph Future["Backend sinkronisasi (BELUM ADA)"]
        Sync["F07 sync backend — belum diputuskan\n(Firebase? server sendiri? tidak ada?)"]
    end
    App --> Prefs
    App --> DB
    App --> DL
    App --> WV
    App --> Ext
    App <-->|HTTPS + token| Trk
    App <-->|HTTPS + cookie cf_clearance| Src
    App <-->|???| Sync
    WV -->|cookie bersama| App
    Ext -->|izin penuh app| App
    New -.->|rencana| App
```

**Trust boundary (tegas):**

| # | Boundary | Protokol / kontrol saat ini |
|---|---|---|
| B1 | Aplikasi ↔ tracker/provider | HTTPS; Bearer token; tanpa pinning; tanpa user-CA block |
| B2 | Aplikasi ↔ sumber/scraper | HTTPS (bawaan); HTTP diizinkan global; cookie WebView bersama; challenge Cloudflare via WebView |
| B3 | Aplikasi ↔ WebView | Isolated world + origin-scoped listener (Cloudflare); JS aktif; Safe Browsing mati |
| B4 | Aplikasi ↔ ekstensi APK | Signature check + trust-on-first-use; in-process, tanpa sandbox |
| B5 | Aplikasi ↔ penyimpanan lokal | MODE_PRIVATE; `allowBackup=false`; **tanpa enkripsi** (token, DB, backup) |
| B6 | Aplikasi ↔ sistem (notifikasi, deep link) | Deep link custom scheme tanpa `state` di 5/7 provider; notifikasi menampilkan judul |
| B7 | Aplikasi ↔ backend sync F07 | **BELUM ADA** — boundary ini harus dirancang di Stage 2, bukan diasumsikan |

**Aktor ancaman (realistis, sesuai skill threat-model):**

| Aktor | Kemampuan | Bukan kemampuan |
|---|---|---|
| Situs/sumber jahat | Mengirim HTML/JSON/iklan berbahaya; memicu challenge; redirect | Tidak bisa membaca SharedPreferences langsung |
| Aplikasi lain di perangkat | Mendaftarkan scheme `bacabareng://` yang sama; mengirim intent `.tachibk`/teks | Tidak bisa membaca data privat aplikasi tanpa root (MODE_PRIVATE) |
| Jaringan (Wi-Fi publik, ISP) | MITM atas HTTP; MITM atas HTTPS bila user CA terpasang | Tidak bisa memecahkan TLS valid tanpa CA |
| Perangkat hilang / root / malware root | Membaca semua file aplikasi termasuk token plaintext | — |
| Provider tracker / metadata | Melihat token + data sinkronisasi user; mengubah/mencabut akses | Tidak bisa mengakses data lokal di luar yang dikirim aplikasi |
| Pengguna yang membagikan backup | Mengirim `.tachibk` (dengan token bila opt-in) ke pihak lain | — |

### 2.2 Aset

| Aset | Lokasi | Sensitivitas |
|---|---|---|
| OAuth access/refresh token (9+ tracker) | SharedPreferences plaintext (§1.1) | Tinggi — akses tulis ke akun tracker |
| Session token MangaUpdates / JWT Kavita | Kolom password plaintext | Tinggi |
| `client_secret` 4 tracker | Kode sumber + APK (SEC-01) | Sedang–Tinggi (kredensial proyek, ToS) |
| Library, riwayat baca, progres, skor, status privat | Room DB + backup `.tachibk` | Sedang–Tinggi (profil minat, termasuk NSFW) |
| Cookie sesi sumber + `cf_clearance` | CookieManager WebView bersama | Sedang |
| Judul/konten notifikasi | Lock screen (F16) | Sedang (judul NSFW bisa terekspos) |
| Data rekomendasi F01/F17/F27 | Riwayat baca (lokal) + query ke provider | Sedang (profil minat keluar perangkat bila dikirim ke provider) |
| Kredensial tracker self-hosted (Kavita/Komga/Suwayomi) | URL + kredensial buatan user | Tinggi bila HTTP |
| TMDB_API_KEY (rencana) | **Belum ada** — harus dirancang benar (§3) | Sedang |

### 2.3 Abuse path per area ekspansi (likelihood × impact)

Skala: L/I = Rendah/Sedang/Tinggi. Prioritas = kombinasi + kontrol yang ada.

| # | Area / Fitur | Abuse path | L | I | Prioritas | Mitigasi konkret (lokasi kode) |
|---|---|---|---|---|---|---|
| T1 | F12 Tracker Hub — OAuth | Login-CSRF: tautan `bacabareng://anilist-auth#access_token=...` mengikat aplikasi ke akun penyerang; tanpa `state` di 5/7 provider; AniList implicit flow | Sedang | Tinggi | **High** | PKCE S256 + `state` di semua provider; migrasi AniList ke code flow (`AnilistApi.authUrl`, `TrackLoginActivity.handleResult`); pola Comick/MangaBaka jadi baku |
| T2 | F12/F07 — token at rest | Token plaintext dicuri perangkat rooted/hilang/backup opt-in; dipakai untuk ubah/baca daftar tracker korban | Sedang | Tinggi | **High** | `EncryptedSharedPreferences` (Keystore) untuk `TrackPreferences.trackToken/trackPassword`; kecualikan token dari backup selamanya |
| T3 | F07 Reading Progress Sync | Sync tanpa konflik aman → progres korban ditimpa; backend belum ada → risiko desain: sync memakai token tracker sebagai identitas tanpa otorisasi per-perangkat; replay update lama menimpa progres baru | Sedang | Sedang | **High** | Desain Stage 2: ID perangkat + timestamp + vektor konflik (last-write-wins dengan jam server, bukan jam perangkat); update idempotent; jangan kirim token tracker ke backend sync; enkripsi in-transit + at-rest di backend |
| T4 | F30/F23/F11/F19 — provider baru (TMDB/TVmaze/AniList GraphQL) | Key bocor dari APK (bila hardcode); query pencarian/riwayat dikirim ke provider tanpa consent; rate limit 40 req/10 dtk (TMDB) dilanggar → key diblokir; respons provider berisi HTML/URL berbahaya dirender tanpa sanitasi | Sedang | Sedang | **High** | Key dari user (encrypted store) atau backend proxy; JANGAN hardcode (§3); rate limiter client-side; sanitasi + allowlist skema URL dari respons provider; cache lokal |
| T5 | F16 Airing Notifications | Judul anime/drama NSFW tampil di lock screen; notifikasi palsu/duplikat dari jadwal basi; permission `POST_NOTIFICATIONS` ditolak → fitur diam tanpa penjelasan | Tinggi | Rendah | Medium | Perluas `hideNotificationContent` ke F16 (pola `LibraryUpdateNotifier.kt:189-240` sudah benar — tiru); dedup by (mediaId, episode, tanggal); hormati penolakan permission dengan empty state |
| T6 | F04 Download Manager | Unduhan agresif (tanpa batas konkurensi/interval) → IP diblokir / dianggap abuse oleh sumber; file chapter disimpan di storage bersama → aplikasi lain membaca; unduhan HTTP tanpa integritas | Sedang | Sedang | Medium | Batas konkurensi + backoff + hormati `Retry-After`; Wi-Fi-only default (sudah ada preferensi); simpan di storage privat aplikasi; verifikasi ukuran/hash bila sumber menyediakan |
| T7 | F01/F17/F27 Rekomendasi | Riwayat baca lengkap dikirim ke provider rekomendasi tanpa consent; rekomendasi bocor lewat widget/notifikasi; profil minat NSFW terekspos di dashboard bersama (F29) | Sedang | Sedang | Medium | Rekomendasi **local-first** (aturan lokal dari data provider katalog, bukan kirim riwayat); bila butuh server: opt-in eksplisit + kirim minimal (genre/tag, bukan judul lengkap); widget menghormati filter konten dewasa |
| T8 | F26 Universal Search | Query pencarian (judul NSFW / minat user) dikirim ke semua provider sekaligus; hasil digabung tanpa provenance → sumber jahat menyuntik hasil; tidak ada debounce/cancel → banjir request | Sedang | Rendah | Medium | Debounce + cancel (sudah direncanakan TASK_2); kirim query hanya ke provider yang user aktifkan; tampilkan provenance per hasil; sanitasi hasil |
| T9 | F28 Activity Timeline | Timeline menggabungkan riwayat baca + tonton + status tracker → profil lengkap yang terekspos bila backup dibagikan / layar dilihat orang lain; duplikat event dari sync | Rendah | Sedang | Medium | Timeline lokal; jangan sertakan judul NSFW tanpa filter yang sama; dedup by (eventId, sumber); jangan kirim timeline ke backend tanpa opt-in |
| T10 | F29 Dashboard Widgets | Widget menampilkan judul/cover dari cache home tanpa filter dewasa; RemoteViews + data cache bisa dibaca aplikasi launcher; konfigurasi widget tersimpan tanpa validasi | Sedang | Rendah | Medium | Widget menghormati `enabledContentWarnings` + `hideNotificationContent`; maks. data dari cache lokal (pola yang sudah dipakai widget layar utama — tanpa fetch jaringan); jangan tampilkan judul NSFW di widget |
| T11 | F02 Reading Statistics | Statistik dibaca dari DB lokal — aman bila lokal; risiko muncul bila statistik dikirim ke analytics (dilarang tanpa persetujuan — §3) | Rendah | Rendah | Low | **Local-first, tanpa SDK analytics**; agregasi lokal saja |
| T12 | F09 Duplicate Detection | Merge otomatis yang salah → data user terhapus/tergabung ke entri yang salah; ID eksternal palsu dari provider menautkan dua karya berbeda | Rendah | Sedang | Medium | Jangan hapus/marge otomatis (TASK_2 F09 sudah benar); merge hanya lewat aksi user eksplisit + tampilkan bukti kecocokan (ID provider, bukan judul saja) |
| T13 | F10 Metadata Enrichment | Field lokal user ditimpa data provider tanpa provenance; gambar/URL provider jahat disimpan | Sedang | Rendah | Medium | Field-level provenance + jangan timpa override user; sanitasi URL gambar (HTTPS + allowlist host bila memungkinkan) |
| T14 | F13/F21 Kalender musiman | Tanggal tayang dari provider basi/salah → notifikasi salah; timezone salah → spoiler/kejadian terlewat | Rendah | Rendah | Low | Simpan timezone + sumber + tanggal pengambilan; tampilkan "jadwal dapat berubah"; jangan janjikan akurasi |
| T15 | F18/F27 Relationship Graph | Tautan adaptasi salah (title-only match) → rekomendasi menyesatkan + data tracker salah tertaut | Sedang | Rendah | Medium | Tautkan hanya via ID provider + confidence; tampilkan provenance; jangan pakai judul saja (TASK_2 F18 sudah benar) |
| T16 | Ekstensi baru / repo baru (semua F) | Repo ekstensi jahat → kode in-process dengan izin penuh (§1.10); store baru auto-trust tanpa sadar | Sedang | Tinggi | **High** | Pertahankan trust prompt + tampilkan fingerprint; jangan tambah auto-trust; audit store baru sebelum direkomendasikan |

### 2.4 Asumsi yang memengaruhi peringkat (eksplisit)

1. Aplikasi dipakai di perangkat non-root milik sendiri (asumsi standar
   Android). Bila owner menargetkan perangkat rooted, SEC-02 naik jadi
   Critical karena token plaintext langsung terbaca.
2. `allowBackup=false` dipertahankan — bila diubah, seluruh peringkat
   token/backup naik satu tingkat.
3. Tidak ada backend sync (F07) saat ini — T3 dinilai atas desain yang
   **belum ada**, bukan atas implementasi.
4. Provider baru (TMDB/TVmaze/AniList GraphQL) belum ada kodenya —
   T4/T7 dinilai atas rencana, bukan atas implementasi.

---

## 3. Putusan eksplisit

### 3.1 mal-lookup — DITOLAK

**Putusan: TOLAK. Jangan dipakai — baik sebagai skill agen, adapter
aplikasi, maupun jalan pintas riset provider.**

**Fakta (terverifikasi):**
`skills-all/openclaw-easy/learned/mal-lookup/SKILL.md` (47 baris):
"Direct MyAnimeList lookup tool. Bypasses Jikan/API issues by using
MAL's internal endpoints." Endpoint yang dipakai: `load.json` dan
`prefix.json` internal MAL — bukan API publik yang didokumentasikan.

**Alasan (IRAC ringkas, mengikuti skill `legal`):**

- **Issue:** apakah memakai endpoint internal MAL untuk lookup
  anime/manga melanggar ketentuan MAL?
- **Rule:** TASK_1 Stage 4 + TASK_2 guardrail 6–7: "Use official/
  authorized metadata APIs", "Do not scrape providers that prohibit
  scraping or bypass access controls", "Respect API terms, rate
  limits, attribution". Endpoint internal yang tidak didokumentasikan
  dan tidak ditujukan untuk klien pihak ketiga adalah bentuk bypass
  terhadap kontrol akses API resmi (Jikan / MAL API OAuth).
- **Application:** mal-lookup secara eksplisit dipasarkan sebagai
  bypass ("Bypasses Jikan/API issues"). Menggunakannya berarti
  (a) bergantung pada endpoint yang dapat berubah/dicabut tanpa
  pemberitahuan, (b) mengambil data di luar jalur resmi yang MAL
  sediakan untuk developer, (c) risiko pemblokiran IP/akun dan
  klaim pelanggaran ToS terhadap proyek BacaBareng yang kini
  repo publik.
- **Risiko:** sedang–tinggi. Biaya bila salah: pemblokiran akses MAL
  untuk seluruh pengguna aplikasi + reputasi proyek; biaya
  alternatifnya rendah — Jikan (API publik tidak resmi tapi terbuka
  dan didokumentasikan) dan MAL API resmi via OAuth sudah tersedia
  di kode (`MyAnimeListApi.kt` + `MyAnimeList.kt`).
- **Kesimpulan:** tolak. Informasi hukum di sini bukan nasihat hukum
  formal; bila owner ingin kepastian hukum, konsultasikan ke penasihat
  hukum berlisensi (eskalasi sesuai skill `legal`).

**Yang dipakai sebagai ganti (F11/F12/F13/F17):** Jikan API resmi
(dokumentasi publik) untuk katalog/pencarian tanpa auth; MAL API
resmi v2 via OAuth (sudah terimplementasi sebagai tracker) untuk
data user; AniList GraphQL resmi (sudah terimplementasi sebagai
tracker) untuk katalog musim. Bila Jikan tidak mencukupi, Agent 09
mencatat "unsupported" — bukan mencari jalan pintas internal.

### 3.2 Scraper baru — syarat sebelum dipakai

Scraper baru (F10/F11/F19/F23) **dilarang dipakai** sebelum semua
syarat ini terpenuhi (dicek oleh Agent 09 + Agent 11, dicatat di
`04-provider-research.md`):

1. **Review legal/ToS tertulis:** situs target mengizinkan pengambilan
   data (API resmi / ToS / lisensi). Situs yang melarang scraping atau
   memakai proteksi akses (Cloudflare challenge, login wajib, paywall)
   **tidak** diambil — preseden: OtakuDesu/Samehadaku/Kuramanime/
   IndoManhwa gugur saat implementasi; Bacami/ManhuaRMTL/Meownime
   gugur saat audit (DECISIONS.md #19, `docs/SCRAPER-AUDIT.md` §2.3).
2. **Tanpa bypass baru:** tidak ada pemecah CAPTCHA, otomasi headless
   tambahan, rotasi identitas, atau pemalsuan sesi di luar
   `CloudflareInterceptor` yang sudah ada. Bila sumber memblokir,
   sumber itu gugur — bukan bypass yang ditingkatkan.
3. **HTTPS saja** untuk base URL baru (preseden §1.4); tanpa cleartext
   tambahan (dan persempitan cleartext global SEC-04 jangan dilonggarkan
   untuk sumber baru).
4. **Rate limit + identifikasi:** User-Agent jujur BacaBareng,
   interval antar-request, hormati `Retry-After`/429, batas konkurensi
   (kaitkan dengan F04/F06).
5. **Konten dewasa:** sumber dengan konten NSFW/MIXED wajib
   mendeklarasikan `contentWarning` yang benar dan tunduk pada
   `enabledContentWarnings` (pola `BundledHttpSource.kt:27`).
   Sumber anime/drama baru: katalog + detail + daftar episode saja —
   **tanpa pemutar video** (DECISIONS.md #19).
6. **Tidak ada kredensial di scraper:** tanpa API key/secret hardcoded
   (guardrail TASK_2 butir 8; lihat SEC-01).
7. **Tes fixture HTML nyata** (pola `*SourceTest.kt` yang sudah ada)
   + entri di `docs/SCRAPER-PLAN.md` / `SCRAPER-AUDIT.md` sebelum
   dipakai fitur baru.

### 3.3 TMDB_API_KEY — cara penyimpanan yang benar

**Putusan: jangan pernah hardcode; jangan kirim key di dalam APK.**

Latar: skill `tmdb` (`skills-all/agent-skills-app/learned/.../tmdb/SKILL.md`)
butuh `TMDB_API_KEY` (gratis, limit free tier 40 req/10 dtk) dan
berbentuk CLI Python — **bukan** library Android. Adaptasi ke aplikasi
harus lewat adapter Retrofit/ktor (lihat SKILLS-FEATURE-EXPANSION.md
§2.3, §6 butir 3).

**Pilihan yang dibenarkan (urutan preferensi):**

1. **Key milik user (preferred):** user memasukkan key TMDB sendiri
   di Settings → disimpan di `EncryptedSharedPreferences` (setelah
   SEC-02 diperbaiki) → dipakai hanya untuk request TMDB dari perangkat
   itu. Kelebihan: tidak ada key proyek yang bisa bocor; kekurangan:
   friksi setup (dokumentasikan cara mendapatkan key gratis).
2. **Proxy backend milik proyek:** aplikasi memanggil backend
   BacaBareng (belum ada — butuh keputusan owner + biaya), backend
   yang memegang key dan menerapkan rate limit + cache. Key tidak
   pernah sampai ke APK.
3. **DITOLAK — BuildConfig/CI secret di APK:** key yang dimasukkan
   lewat `BuildConfig` atau secret CI tetap bisa diekstrak dari APK
   (string constant). Ini hanya obfuscation, bukan penyimpanan aman.
   Bila terpaksa dipakai sementara, harus dicatat sebagai risiko yang
   diterima + key harus key khusus aplikasi dengan batasan (domain/
   IP bila TMDB mendukung) dan siap dicabut.
4. **DITOLAK — hardcode di kode sumber:** melanggar TASK_2 guardrail 8
   dan DECISIONS.md #11; CI secret-scan tidak akan menangkapnya (§1.3).

**Kontrol tambahan (di mana pun key disimpan):** rate limiter
client-side 40 req/10 dtk (token bucket) di adapter TMDB; cache
respons (TTL sesuai syarat TMDB); jangan kirim key di URL query
bila bisa memakai header; jangan log key (lihat §1.7 — tambahkan
key ke pola redact); rotasi bila dicurigai bocor.

### 3.4 Telemetri / analytics — local-first, tanpa SDK tanpa persetujuan owner

**Putusan: pertahankan DECISIONS.md #12. Tidak ada SDK analytics /
crash reporting pihak ketiga yang dipasang tanpa persetujuan eksplisit
owner.**

- **F02 Reading Statistics:** agregasi **lokal saja** (Room + hitung
  di perangkat). Prinsip privacy-first dari skill `analytics`
  (Umami/Plausible/PostHog — tool web, bukan Android) yang bisa
  dipakai hanyalah prinsipnya: jangan track PII, minta consent,
  rate limit. Jangan pasang SDK analytics Android apa pun.
- **Crash reporting:** Firebase Crashlytics **tidak aktif** selama
  `google-services.json` tidak ada dan build memakai
  `-Pinclude-telemetry=false`. Bila owner suatu hari menginginkan
  crash reporting, butuh proyek Firebase milik BacaBareng sendiri
  (DECISIONS.md B.4) + pengumuman ke user + opt-out.
- **F01/F17/F27 rekomendasi:** local-first (§2.3 T7). Pengiriman
  riwayat ke server rekomendasi butuh opt-in eksplisit per fitur,
  bukan default.
- **F07 sync:** sinkronisasi progres bukan telemetri, tapi data yang
  keluar perangkat — butuh persetujuan + transparansi (data apa yang
  dikirim, ke mana, berapa lama disimpan) sebelum diaktifkan.
- **Yang sudah baik dan dipertahankan:** `WebView.MetricsOptOut=true`
  (Manifest), `allowBackup=false`, verbose logging default mati di
  release.

---

## 4. Daftar temuan berperingkat severity

Definisi: **Critical = blocker rilis** (harus diperbaiki/disetujui
tertulis oleh owner + koordinator sebelum klaim rilis apa pun yang
menyentuh area itu). High = harus ada rencana mitigasi sebelum
Stage 4 dimulai. Medium = sebelum Stage 9 selesai. Low = dicatat,
perbaiki bila murah.

| ID | Severity | Temuan | Bukti (path kode) |
|---|---|---|---|
| SEC-01 | **Critical — DEFERRED** (Stage 1, perintah eksplisit owner 2026-12-06 21:26 WIB; lihat §7.1) | `CLIENT_SECRET` OAuth hardcoded di kode + APK (4 tracker); bertentangan dengan DECISIONS.md #11; CI secret-scan tidak mendeteksinya | `BangumiApi.kt:182`, `HikkaApi.kt:211`, `KitsuApi.kt:264`, `ShikimoriApi.kt:222`; `.github/workflows/build.yml:30-45` (pola scan) |
| SEC-02 | High | Token OAuth/refresh + session token disimpan **plaintext** di SharedPreferences default; tanpa `EncryptedSharedPreferences` (0 hit); token disalin ke dua kunci (token + password) | `TrackPreferences.kt:47,36-44`; `AndroidPreferenceStore.kt:24-26`; `BaseTracker.kt:105-106`; `Anilist.kt:240`, `MyAnimeList.kt:148`, `Bangumi.kt:123`, `MangaUpdates.kt:135,144` |
| SEC-03 | High | OAuth tanpa validasi `state` di 5/7 provider (AniList, MAL, Bangumi, Shikimori, Hikka); AniList memakai **implicit flow** (`response_type=token`); MAL memakai PKCE **plain** (bukan S256) | `TrackLoginActivity.kt` (hanya Comick/MangaBaka memverifikasi state); `AnilistApi.kt:204-210`; `MyAnimeListApi.kt:283,310-313`; `ComickApi.kt:266,280-314` (pola benar) |
| SEC-04 | High | Cleartext global (`cleartextTrafficPermitted=true`) + trust user CA; tanpa certificate pinning | `app/src/main/res/xml/network_security_config.xml:5`; `NetworkHelper.kt` (tanpa pinning) |
| SEC-05 | High | Backup `.tachibk` tanpa enkripsi (protobuf+gzip); opsi `privateSettings` mengekspor token plaintext; file bisa dibagikan dari notifikasi | `BackupCreator.kt:96`, `BackupDecoder.kt:76`; `PreferenceBackupCreator.kt`; `BackupOptions.kt:16` (default false); `BackupNotifier.kt:74-85`; `BackupTracking.kt` |
| SEC-06 | Medium | WebView: Safe Browsing dimatikan; JS + DOM storage + cookie pihak ketiga aktif; filter skema di `shouldOverrideUrlLoading` tidak terverifikasi | `AndroidManifest.xml` (`EnableSafeBrowsing=false`); `WebViewUtil.kt:103-118`; `WebViewScreenContent.kt:144-159` |
| SEC-07 | Medium | Notifikasi menampilkan judul manga/anime di lock screen; kontrol `hideNotificationContent` sudah ada tapi nilai defaultnya tidak terverifikasi | `LibraryUpdateNotifier.kt:189-240`; `DownloadNotifier.kt:120-121`; `securityPreferences.hideNotificationContent` |
| SEC-08 | Medium | Ekstensi APK berjalan in-process dengan izin penuh aplikasi; trust-on-first-use; deep link tambah-repo tanpa allowlist; apakah dialog trust menampilkan fingerprint tidak terverifikasi | `ExtensionLoader.kt:76-78,369-374`; `TrustExtension.kt:21-38`; `ExtensionManager.kt:407`; `AndroidManifest.xml` (`bacabareng://add-repo`, `extension-store`) |
| SEC-09 | Medium | `QUERY_ALL_PACKAGES` + `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` + flag legacy storage mati (`requestLegacyExternalStorage`) — permukaan izin lebih luas dari yang dibutuhkan | `AndroidManifest.xml` |
| SEC-10 | Medium | Cloudflare challenge diselesaikan lewat WebView (bypass anti-bot warisan upstream); cookie `cf_clearance` + cookie sesi dibagikan OkHttp↔WebView | `CloudflareInterceptor.kt:36-...`; `AndroidCookieJar.kt`; `NetworkHelper.kt:30` |
| SEC-11 | Low | HTTP logging level HEADERS tidak me-redact `Cookie`/`Set-Cookie` bila verbose logging dinyalakan user | `NetworkHelper.kt:44-53`; `NetworkPreferences.kt:18-26` |
| SEC-12 | Low | Shizuku provider `exported=true` dengan permission `INTERACT_ACROSS_USERS_FULL`; pemakaian Shizuku aktual tidak terverifikasi (kemungkinan kode mati) | `AndroidManifest.xml` (provider `rikka.shizuku.ShizukuProvider`); `ShizukuInstaller.kt`, `ShellInterface.kt` |
| SEC-13 | Low | Backup restore menerima file dari aplikasi mana pun (`mimeType="*/*"`); kedalaman `BackupFileValidator` tidak terverifikasi | `AndroidManifest.xml` (intent-filter `.tachibk`); `BackupFileValidator.kt` |

**Tiga temuan severity tertinggi (untuk koordinator):**

1. **SEC-01 Critical — `CLIENT_SECRET` hardcoded (4 tracker).**
   Blocker rilis. Rotasi secret di provider + hapus dari kode
   (PKCE-only / backend proxy). Jangan tulis nilainya di mana pun.
   **Stage 1: status berubah menjadi DEFERRED atas perintah eksplisit
   owner 2026-12-06 21:26 WIB — severity tetap Critical, perbaikan
   ditunda, risiko tetap berlaku (§7.1).**
2. **SEC-02 High — token OAuth plaintext di SharedPreferences.**
   Prasyarat Stage 4: migrasi ke `EncryptedSharedPreferences`
   (Keystore) + kecualikan token dari backup selamanya.
3. **SEC-03 High — OAuth tanpa `state` (5/7 provider) + AniList
   implicit flow + MAL PKCE plain.** Samakan ke Authorization Code +
   PKCE S256 + `state` (pola Comick/MangaBaka sudah benar).

### Rencana mitigasi per tahap (untuk Agent 00)

| Tahap | Tindakan |
|---|---|
| Stage 1 (sekarang) | **SEC-01 DIPUTUSKAN owner 2026-12-06 21:26 WIB: DEFERRED** — dicatat sebagai pengecualian tertulis di §7.1 dengan konsekuensi + pemicu review. Putusan mal-lookup (§3.1) ditegaskan kembali di §7.8. Aturan secret Stage 4 (§7.3) dan matriks keamanan provider (§7.4) ditulis sebagai pengikat semua agen. |
| Stage 2 (arsitektur) | Rancang boundary B7 (backend sync F07) + store kredensial terenkripsi + kontrak OAuth baku (PKCE S256 + state) sebagai ADR. **Koreksi Stage 1 (§7.4):** MAL hanya mendukung PKCE `plain` (bukan S256) dan AniList tidak mendukung PKCE — kontrak baku harus memuat pengecualian per provider ini, bukan S256 seragam. |
| Stage 4 (adapter) | Adapter baru (TMDB/TVmaze/AniList GraphQL/Jikan) WAJIB: tanpa secret di kode, key dari user/proxy (§3.3), rate limiter, sanitasi respons. |
| Stage 9 (hardening) | SEC-02/03/04/05/06/07/08/09/10/11 ditutup atau dicatat sebagai pengecualian dengan tanggal review; audit ulang grep (`EncryptedSharedPreferences`, `CLIENT_SECRET`, `state`, `cleartextTrafficPermitted`, `EnableSafeBrowsing`) + uji backup/restore dengan `privateSettings=true` untuk membuktikan token tidak ikut. |

---

## 5. Yang tidak terverifikasi (jangan dianggap aman — perlu cek lanjutan)

1. Nilai default `securityPreferences.hideNotificationContent` dan
   nilai default `enabledContentWarnings` (apakah NSFW tersembunyi
   untuk user baru).
2. Apakah dialog trust ekstensi menampilkan fingerprint signature
   kepada user sebelum trust.
3. Kedalaman validasi `BackupFileValidator` terhadap file `.tachibk`
   berbahaya (struktur saja atau juga batas ukuran/field).
4. Filter skema URL di `WebViewScreenContent.shouldOverrideUrlLoading`
   (apakah `intent://` / skema non-http(s) diblokir).
5. Status varian telemetry di build (`telemetry/build.gradle.kts`
   tidak dibaca ronde ini) — yang terverifikasi hanya
   `app/google-services.json` tidak ada + flag CI `-Pinclude-telemetry=false`.
6. Apakah Shizuku benar-benar dipakai alur instalasi saat ini atau
   kode mati.
7. Apakah teks UI opsi backup `privateSettings` menjelaskan bahwa
   token ikut tersimpan.
8. Lokasi penyimpanan file unduhan chapter (privat aplikasi vs storage
   bersama) — `StorageManager` tidak dibaca ronde ini.
9. Sanitasi HTML/URL dari respons sumber sebelum dirender (tidak ada
   temuan, tapi tidak disapu menyeluruh).
10. Apakah judul NSFW ikut muncul di widget layar utama / riwayat /
    notifikasi tanpa filter dewasa yang sama.

---

## 6. Sumber bukti (jejak audit)

- Grep `EncryptedSharedPreferences|EncryptedFile|MasterKey`: 0 hit.
- Grep `CLIENT_SECRET` (const val): 4 file (SEC-01); `CLIENT_ID`: 11 baris.
- Grep `tmdb|themoviedb` di `app/ core/ data/ domain/ source-api/`: 0 hit.
- Grep `CertificatePinner|hostnameVerifier|TrustManager`: 0 hit.
- Grep `logcat` + token/auth/password di `data/track/`: 0 hit.
- `ls app/google-services.json`: tidak ada.
- `AndroidManifest.xml`: dibaca penuh (permission, deep link, provider,
  `allowBackup=false`, `EnableSafeBrowsing=false`, `MetricsOptOut=true`).
- `network_security_config.xml`: dibaca penuh.
- `TrackPreferences.kt`, `Preference.kt`, `AndroidPreferenceStore.kt`,
  `NetworkHelper.kt`, `NetworkPreferences.kt`, `AndroidCookieJar.kt`,
  `WebViewUtil.kt`, `CloudflareInterceptor.kt` (inti + bridge),
  `WebViewScreenContent.kt` (bagian WebView), `TrackLoginActivity.kt`,
  `BaseOAuthLoginActivity.kt`, `BackupOptions.kt`,
  `PreferenceBackupCreator.kt`, `BackupTracking.kt`,
  `LibraryUpdateNotifier.kt` (§ notifikasi), `TrustExtension.kt`,
  `ExtensionLoader.kt` (§ trust), `BundledSources.kt`,
  `BundledHttpSource.kt`, `PkceUtil.kt`: dibaca.
- Tidak ada Gradle dijalankan; tidak ada test dijalankan (di luar
  lingkup Stage 0/1 + larangan lokal DECISIONS.md #20).

---

*Dokumen ini adalah hasil riset Stage 0/1. Bukan implementasi, bukan
persetujuan rilis. Temuan Critical (SEC-01) membutuhkan keputusan
owner/koordinator sebelum pekerjaan Stage 4 dimulai.*

---

## 7. Addendum Stage 1 — 2026-12-06 ~21:27 WIB (Agent 11)

- **Ruang lingkup addendum:** riset/dokumen saja, tanpa kode, tanpa
  commit/push, tanpa menghubungi provider/maintainer. Tidak ada nilai
  secret yang ditulis di dokumen ini.
- **Dokumen acuan baru ronde ini:** `04-provider-research.md` (Agent 09,
  543 baris, dicek 2026-12-06), `00-executive-plan.md` (§3.5–3.7, §7, §8),
  `TASK_1.md`/`TASK_2.md` (guardrail 6–8, §5 Agent 11, §7 Stage 1).
- **Skill yang dibaca penuh ronde ini:**
  `skills-all/openclaw-easy/learned/api-security/SKILL.md`,
  `skills-all/openclaw-easy/learned/security-best-practices/SKILL.md`,
  `skills-all/openclaw-easy/learned/oauth/SKILL.md`,
  `skills-all/openclaw-easy/learned/legal/SKILL.md`,
  `mdskills/learned/security-threat-model/SKILL.md`.
- **Perubahan terhadap dokumen Stage 0 (changelog):** header ditambah
  baris addendum; §0 "Keputusan rilis" ditambah catatan deferral SEC-01;
  tabel §4 baris SEC-01 diubah menjadi "Critical — DEFERRED"; daftar
  "Tiga temuan severity tertinggi" butir 1 ditambah catatan deferral;
  tabel rencana mitigasi baris Stage 1/Stage 2 diperbarui (Stage 2
  ditambah koreksi PKCE MAL/AniList). Isi §1–§6 Stage 0 **tidak diubah**
  kecuali lewat catatan di §7 ini.

### 7.1 SEC-01 — DEFERRED atas perintah eksplisit owner

**Pernyataan keputusan (verbatim dari tugas Stage 1, perintah owner
2026-12-06 21:26 WIB):**

> **SEC-01 — DEFERRED atas perintah eksplisit owner 2026-12-06 21:26 WIB;
> status berubah dari "blocker rilis, harus dibereskan sebelum Stage 4"
> menjadi "ditunda atas keputusan owner; risiko tetap tercatat dan tetap
> berlaku".**

Perintah owner yang mendasarinya: "biarin saja hardcode itu". Yang
**TIDAK** dikerjakan di stage ini atas perintah itu: menghapus secret
dari kode, merotasi secret, mendaftarkan OAuth app baru untuk itu, dan
mengubah file `BangumiApi.kt`, `HikkaApi.kt`, `KitsuApi.kt`,
`ShikimoriApi.kt`. Tidak ada satu pun dari keempat file itu yang diubah
ronde ini (tugas ini hanya menyentuh dokumen ini).

#### 7.1.1 Apa yang berubah dan apa yang tidak

| Aspek | Sebelum (Stage 0) | Sesudah (Stage 1) |
|---|---|---|
| Severity SEC-01 | Critical | **Tetap Critical** — tidak ada bukti baru yang menurunkan severity; secret tetap di repo publik + APK |
| Status | Blocker rilis, harus dibereskan sebelum Stage 4 | **DEFERRED atas keputusan owner** — perbaikan ditunda, bukan dibatalkan |
| Perintah kerja | Rotasi secret di provider + hapus dari kode | **Dilarang dikerjakan stage ini** (perintah owner 21:26 WIB) |
| Risiko | Tercatat di §1.3, §2, §4 | **Tetap tercatat dan tetap berlaku** — seluruh analisis §1.3 tetap sah |
| Item keputusan 00-executive-plan §8 #7 ("SEC-01: rotasi + hapus — kapan?") | Terbuka ("segera, sebelum Stage 4") | **Terjawab sebagai ditunda** — bukan lagi "segera"; pemicu review ada di §7.1.3 |

#### 7.1.2 Konsekuensi penundaan — dinyatakan dengan jujur

1. **Secret tetap di repo publik + APK.** Keempat `CLIENT_SECRET`
   (Bangumi, Hikka, Kitsu, Shikimori) tetap dapat diekstrak siapa pun
   dari riwayat git `Cukurikik/BacaBareng` dan dari APK hasil build
   (string constant). Penghapusan di masa depan pun **tidak menghapusnya
   dari riwayat git** — rotasi di sisi provider tetap wajib bila
   penundaan ini suatu hari dicabut.
2. **Revoke oleh provider tetap mungkin, kapan saja, tanpa
   pemberitahuan ke BacaBareng.** Secret dan Client ID ini adalah milik
   aplikasi OAuth **upstream Mihon** yang dipakai bersama — bukan milik
   BacaBareng. Provider dapat mencabutnya (a) karena mendeteksi
   pemakaian oleh aplikasi lain, (b) karena rotasi rutin di sisi
   upstream, atau (c) karena penyalahgunaan oleh pihak ketiga yang
   mengekstrak secret yang sama dari APK/fork lain. Bila itu terjadi,
   **login + refresh token keempat tracker itu mati serentak untuk
   semua pengguna BacaBareng** sampai aplikasi OAuth BacaBareng sendiri
   terdaftar dan aplikasi diperbarui. Tidak ada fallback otomatis.
3. **Perluasan tracker baru TETAP tidak boleh memakai pola hardcode
   yang sama.** Deferral ini hanya mencakup 4 secret yang sudah ada —
   bukan izin untuk pola baru. Setiap adapter/tracker baru Stage 4
   **wajib** mengikuti Aturan Secret Stage 4 (§7.3). Agen mana pun yang
   menambahkan `CLIENT_SECRET`/`API key` hardcoded baru melanggar
   guardrail TASK_2 butir 8 dan DECISIONS.md #11, dan temuan itu
   menjadi blocker Stage 9 tersendiri.
4. **Blast radius diperbesar oleh berbagi kredensial upstream.**
   Secret yang sama dipakai semua fork/aplikasi turunan Mihon — perilaku
   buruk satu pihak ketiga dapat menyebabkan revoke yang menimpa
   BacaBareng tanpa BacaBareng melakukan apa pun. Ini bukan risiko
   teoretis: ini konsekuensi langsung dari kredensial bersama.
5. **Klaim DECISIONS.md #11 tidak dapat dibuat selama deferral.**
   Lihat §7.1.4.

#### 7.1.3 Pemicu review ulang deferral (kapan penundaan ini harus dibuka lagi)

Deferral ini **bukan** persetujuan permanen. Agent 11 meminta
koordinator membuka kembali SEC-01 segera bila salah satu terjadi —
mana yang lebih dulu:

- (a) salah satu dari 4 provider mencabut/menolak kredensial upstream
  (gejala: login tracker gagal massal, `invalid_client` /
  `unauthorized_client` pada token exchange);
- (b) sebelum **Stage 4 menyentuh tracker OAuth mana pun** (MAL, Kitsu,
  Shikimori, Bangumi) — perluasan tracker mensyaratkan aplikasi OAuth
  BacaBareng sendiri (§7.3, aturan S7);
- (c) sebelum klaim rilis apa pun yang menyatakan kepatuhan terhadap
  DECISIONS.md #11;
- (d) bila owner memerintahkan sendiri, atau bila ditemukan bukti
  penyalahgunaan secret tersebut di luar BacaBareng.

**Mitigasi yang masih mungkin TANPA menyentuh kode** (diizinkan dalam
deferral, karena tidak mengubah keempat file itu dan tidak merotasi):

- (M1) **Pantau pemakaian Client ID upstream:** pantau laporan login
  tracker gagal (log dukungan / issue repo) sebagai sinyal dini revoke;
  Agent 12 mencatat pola error auth tracker di rencana test Stage 9.
- (M2) **Siapkan rencana rotasi:** daftarkan aplikasi OAuth BacaBareng
  sendiri di Bangumi/Hikka/Kitsu/Shikimori **sebagai persiapan**
  (pendaftaran saja, tanpa mengubah kode) sehingga bila revoke terjadi,
  pergantian kredensial tinggal mengganti nilai di secure storage —
  ini keputusan owner (00-executive-plan §8 #2), bukan pekerjaan agen
  tanpa perintah.
- (M3) **Siapkan komunikasi pengguna:** draf pesan bila login tracker
  mati karena revoke (Agent 14, dokumen rilis) — jangan menunggu
  kejadian.
- (M4) **Cegah penularan pola:** tambahkan pola `CLIENT_SECRET` /
  `API_KEY` generik ke secret-scan CI (`.github/workflows/build.yml:30-45`)
  agar tidak ada secret hardcoded **baru** yang lolos — ini memperkuat
  scan, bukan mengubah secret yang ada. (Pekerjaan CI, butuh
  persetujuan koordinator; bukan pekerjaan Stage 1 ini.)

#### 7.1.4 Ketegangan dengan DECISIONS.md #11 — dicatat, bukan disembunyikan

DECISIONS.md #11 berbunyi: **"Tidak ada secret/API key di kode atau
APK."** (status: Diputuskan, 2026-12-06). Deferral SEC-01 berarti
keputusan proyek itu **saat ini dilanggar oleh pengecualian yang
didokumentasikan**: secret ADA di kode dan APK, dan owner memerintahkan
untuk membiarkannya.

Agent 11 tidak mengubah DECISIONS.md (bukan file milik Agent 11) dan
tidak merekomendasikan diam-diam mengabaikan #11. Yang diminta ke
koordinator/owner: **catat pengecualian ini secara formal** di
DECISIONS.md — entah sebagai catatan pengecualian pada butir #11
("dikecualikan untuk 4 CLIENT_SECRET tracker warisan upstream, deferred
2026-12-06 atas perintah owner, review pada pemicu §7.1.3") atau sebagai
butir baru di bagian B — supaya siapa pun yang membaca #11 tidak
menyimpulkan kepatuhan yang tidak ada. Sampai itu dicatat, dokumen ini
adalah satu-satunya catatan pengecualian tersebut.

### 7.2 Tinjauan ulang 13 temuan Stage 0 terhadap konteks Stage 1

**Hanya SEC-01 yang berubah statusnya** karena keputusan owner.
SEC-02–SEC-13 **tetap berlaku penuh** untuk desain Stage 4 — tidak ada
bukti baru ronde ini yang mengubah severity mana pun. Satu koreksi
faktual dicatat di SEC-03 (PKCE MAL, lihat barisnya).

| ID | Severity | Status Stage 1 | Catatan perubahan |
|---|---|---|---|
| SEC-01 | Critical | **DEFERRED** (perintah owner 2026-12-06 21:26 WIB) | Satu-satunya temuan yang berubah status. Lihat §7.1. |
| SEC-02 | High | Tetap berlaku — gate Stage 4 | Token plaintext di SharedPreferences. Prasyarat adapter baru: token baru (F12/F07) WAJIB memakai store terenkripsi sejak awal (§7.3 aturan S2). |
| SEC-03 | High | Tetap berlaku — gate Stage 4, **dengan koreksi** | **Koreksi:** MAL hanya mendukung PKCE `plain` menurut docs resmi (04 §2) — S256 bukan opsi untuk MAL dan "memperbaiki" MAL ke S256 akan merusak login. Mitigasi MAL yang benar: `state` + code lifetime singkat + penyimpanan aman, bukan S256. AniList tidak mendukung PKCE menurut docs (04 §1) — migrasi implicit → code flow tetap wajib, dan `state` menjadi pertahanan CSRF utama di sana. Pola baku Comick/MangaBaka (S256 + `state`) tetap berlaku untuk provider yang mendukungnya. |
| SEC-04 | High | Tetap berlaku | Cleartext global + trust user CA. Adapter baru: HTTPS saja; jangan tambah cleartext; peringatkan `http://` untuk tracker self-hosted. |
| SEC-05 | High | Tetap berlaku | Backup tanpa enkripsi; token harus dikecualikan dari backup **selamanya** (§7.3 aturan S5) — pengecualian ini TIDAK bergantung pada perbaikan SEC-02. |
| SEC-06 | Medium | Tetap berlaku | Safe Browsing mati; larangan `addJavascriptInterface` baru di luar pola isolated-world Cloudflare berlaku untuk adapter baru yang memakai WebView. |
| SEC-07 | Medium | Tetap berlaku | Notifikasi lock screen; perluas `hideNotificationContent` ke F16 (airing notifications) dan pastikan judul NSFW tidak lolos di widget/notifikasi (lihat §7.5). |
| SEC-08 | Medium | Tetap berlaku | Ekstensi in-process; jangan tambah auto-trust untuk store baru; adapter baru bukan ekstensi — jangan jadikan provider baru sebagai ekstensi APK tanpa review. |
| SEC-09 | Medium | Tetap berlaku | Jangan tambah permission tanpa kebutuhan terdokumentasi + persetujuan koordinator. Tidak ada permission baru yang dibutuhkan adapter provider Stage 4 (INTERNET sudah ada). |
| SEC-10 | Medium | Tetap berlaku | Jangan tambah mekanisme bypass anti-bot di luar `CloudflareInterceptor` yang ada; bila provider memblokir, provider itu gugur. |
| SEC-11 | Low | Tetap berlaku | Tambahkan `Cookie`/`Set-Cookie` ke daftar redact sebelum Stage 4; aturan log §7.3 S4 mengikat adapter baru. |
| SEC-12 | Low | Tetap berlaku | Shizuku: tidak terkait adapter provider; tetap tidak terverifikasi apakah dipakai. |
| SEC-13 | Low | Tetap berlaku | Restore `.tachibk` dari aplikasi mana pun; bila Stage 3 menambah tabel anime/drama, model backup harus diperbarui (Agent 08) agar data baru tidak hilang diam-diam saat restore. |

**Tidak ada temuan baru severity Critical/High dari konteks Stage 1**
selain yang sudah tercatat sebagai SEC-01–SEC-13. Risiko-risiko baru
yang muncul dari deferral SEC-01 dicatat sebagai entri risk register
di §7.7 (R-SEC01-deferred), bukan sebagai temuan SEC baru — supaya
nomor SEC Stage 0 tidak bergeser.

### 7.3 Aturan Penanganan Secret untuk Stage 4 (mengikat semua agen)

Aturan ini **mengikat semua agen** (03–06, 09, dan siapa pun yang
menyentuh adapter provider di Stage 4). Pelanggaran aturan ini adalah
temuan keamanan tersendiri di Stage 9 — bukan "pilihan implementasi".
Rujukan: DECISIONS.md #11 ("Tidak ada secret/API key di kode atau
APK"), TASK_2 guardrail 8 ("Never hardcode API secrets"), perjanjian
MAL §2(a) (Client ID adalah security key — dilarang dibagikan ke pihak
ketiga, wajib dijaga kerahasiaannya, dapat dicabut kapan saja), skill
`oauth` ("Never embed client_secret in mobile apps — it will be
extracted"), skill `api-security` (jangan log data sensitif; OWASP API
Top 10 #2 Broken Authentication, #7 SSRF, #10 Unsafe Consumption of
APIs).

| # | Aturan | Penjelasan / rujukan |
|---|---|---|
| S1 | **Tidak pernah hardcode secret di `*.kt`, `strings.xml`, resource, atau test fixture.** | Berlaku untuk Client ID/Secret OAuth, API key (termasuk TMDB), personal access token, dan token pengguna. Nilai secret tidak pernah ditulis di kode, dokumen, chat, atau commit message. Satu-satunya pengecualian yang ada adalah 4 `CLIENT_SECRET` warisan yang di-defer SEC-01 (§7.1) — pengecualian itu **tidak** memperluas ke secret baru. |
| S2 | **Client ID/Secret/token pengguna WAJIB di secure storage (EncryptedSharedPreferences/Keystore) atau BuildConfig secret via CI.** | Preferensi: `EncryptedSharedPreferences` (AndroidX Security, kunci di Android Keystore) untuk semua kredensial pengguna dan Client ID/Secret aplikasi — ini prasyarat perbaikan SEC-02. BuildConfig secret via CI hanya diterima untuk kredensial **level aplikasi** (mis. TMDB API key milik proyek) dan **dengan catatan sadar**: nilai yang masuk APK lewat BuildConfig tetap dapat diekstrak dari APK (string constant) — itu obfuscation, bukan penyimpanan aman. Karena itu BuildConfig **tidak pernah** untuk token pengguna, refresh token, atau Client Secret yang flow-nya menuntut server. Bila terpaksa dipakai sementara untuk kredensial aplikasi, catat sebagai risiko yang diterima + kunci harus siap dicabut + beri batasan di sisi provider bila tersedia. Pengecualian: **MAL** — lihat §8.4 (tukar code client_id-only; Secret 64 tidak disimpan di encrypted store dan tidak dikirim dari klien). |
| S3 | **Tidak pernah di-commit.** | Secret tidak masuk git dalam bentuk apa pun (kode, resource, file `.properties` yang ter-commit, fixture test, screenshot log). File lokal berisi secret masuk `.gitignore`; CI secret-scan harus diperluas dengan pola `CLIENT_SECRET`/API key generik (M4, §7.1.3) agar pelanggaran baru tertangkap — scan saat ini tidak mendeteksinya (§1.3). |
| S4 | **Token OAuth tidak boleh masuk log.** | Tidak ada `access_token`, `refresh_token`, `code_verifier`, `authorization code`, Client Secret, API key, atau `Cookie`/`Set-Cookie` di logcat, log HTTP, crash report, atau pesan error yang tampil ke user. HTTP logging level HEADERS harus me-redact `Authorization` **dan** `Cookie`/`Set-Cookie` (SEC-11); level BODY dilarang untuk request/response yang memuat token. Token di URL query dilarang (lihat S6) sebagian karena URL tercatat di log. |
| S5 | **Token tidak pernah ikut backup.** | Kunci `track_token_*` dan `trackPassword` (dan padanannya untuk adapter baru) **dikecualikan secara eksplisit** dari backup `.tachibk`, meskipun `privateSettings=true` (SEC-05). Pengecualian lewat prefiks `__PRIVATE_` saja tidak cukup — kecualikan nama kunci token secara eksplisit. Uji di Stage 9: backup dengan `privateSettings=true`, lalu buktikan token tidak ada di file hasil. |
| S6 | **Jangan kirim kredensial lewat URL query string.** | Token/API key dikirim lewat header (`Authorization: Bearer`, `X-MAL-CLIENT-ID`, `x-api-key`) — bukan `?api_key=` / `?access_token=`. Pengecualian hanya bila provider **tidak menyediakan** cara lain dan didokumentasikan per provider (TMDB v3 `?api_key=` adalah contoh yang dihindari dengan memakai Bearer v4; Bangumi v0 **melarang** token via query — patuhi larangan itu). URL tercatat di log, riwayat, dan crash report. |
| S7 | **Client Secret aplikasi tidak boleh dikirim dari klien bila flow menuntut server.** | Bila provider merancang flow-nya untuk confidential client (token exchange memakai `client_secret`), aplikasi mobile — yang tidak bisa menyimpan secret — **tidak boleh** memalsukan pola itu dengan menanam secret di APK. Pilihannya, urut preferensi: (a) daftarkan aplikasi sebagai **public client** dengan PKCE-only tanpa secret (bila provider mendukung); (b) alihkan token exchange lewat **backend milik proyek** (saat ini tidak ada — keputusan owner, 00 §8 #5); (c) bila provider mewajibkan secret DAN tidak ada backend, **jangan implementasikan flow tulis** untuk provider itu sampai (a)/(b) tersedia — baca publik tanpa auth tetap boleh. Keputusan per provider ada di matriks §7.4. |
| S8 | **OAuth baku: Authorization Code + PKCE S256 + `state` random yang diverifikasi — dengan pengecualian provider yang terdokumentasi.** | Pola Comick/MangaBaka (§1.2) adalah pola baku. Pengecualian yang **sudah terverifikasi dari docs resmi**: MAL hanya mendukung PKCE `plain` (bukan S256); AniList tidak mendukung PKCE. Untuk kedua provider itu, `state` wajib dan menjadi pertahanan CSRF utama; jangan "memperbaiki" MAL ke S256. Implicit flow (`response_type=token`, AniList saat ini) **dilarang untuk adapter baru** dan migrasi AniList ke code flow adalah prasyarat perluasan AniList (bila AniList diizinkan — lihat §7.4). |
| S9 | **Satu kredensial per aplikasi, bukan kredensial bersama.** | Adapter Stage 4 memakai aplikasi OAuth / API key **milik BacaBareng** yang didaftarkan owner (checklist 04 §13), bukan Client ID upstream Mihon dan bukan kunci pihak lain. Ini memenuhi perjanjian MAL §2(a) dan mencegah revoke bersama (§7.1.2 butir 4). |
| S10 | **Rotasi dan pencabutan harus bisa dilakukan tanpa rilis darurat kode.** | Kredensial aplikasi yang disimpan via secure storage/CI harus bisa diganti tanpa mengubah logika (nilai konfigurasi, bukan konstanta kode). Rencana rotasi per provider dicatat di dokumen adapter Stage 4; token pengguna harus bisa dicabut dari sisi aplikasi (logout menghapus token dari store + memanggil endpoint revoke bila provider menyediakannya). |

**Gate Stage 4 (untuk koordinator):** adapter provider pertama (TVmaze,
tanpa kredensial) tidak tersentuh aturan S2/S7/S9; adapter kedua dan
seterusnya (TMDB, MangaBaka v2, tracker OAuth) **tidak boleh dimulai**
sebelum Agent 11 memverifikasi: store terenkripsi tersedia (atau
keputusan tertulis bahwa token baru memakai store terenkripsi sejak
awal), aplikasi OAuth/API key BacaBareng terdaftar, dan aturan S1–S10
diterima oleh agen pelaksana.

### 7.4 Matriks keamanan per provider Stage 4

Sumber fakta: `04-provider-research.md` §1–§9, §11, §13 (dicek
2026-12-06 dari docs resmi). "Tidak terverifikasi" berarti docs resmi
tidak mempublikasikannya — bukan berarti aman. Klasifikasi status
mengikuti 04 §0.2.

| Provider | Flow OAuth yang benar | PKCE | Validasi `state` | Penyimpanan token / kredensial | User-Agent wajib | Penanganan 429/403 | YANG TIDAK BOLEH |
|---|---|---|---|---|---|---|---|
| **TVmaze** (approved) | Tanpa auth — tidak ada OAuth, tidak ada kunci | — | — | Tidak ada kredensial | Deskriptif, dianjurkan docs ("uniquely describe it") — pakai UA Bacabareng | 20 req/10 dtk per IP; 429 → backoff beberapa detik lalu retry; jangan biarkan >1 koneksi idle terbuka (IP bisa di-block); reuse koneksi / HTTP2 multiplexing | Jangan pakai Premium berbayar / Basic auth untuk sync akun tanpa perintah owner; jangan janjikan sync akun TVmaze (F20–F22 local-first); jangan pakai `/schedule/full` (MB-an) tanpa cache 24 jam |
| **TMDB** (needs credentials) | API key v3 **atau** Read Access Token v4; fitur akun pengguna butuh v4 + sesi pengguna | — (bukan OAuth user untuk baca katalog) | — | Key milik BacaBareng (owner, 04 §13); simpan per S2 — **Bearer v4 lebih aman daripada `api_key` di URL**; jangan log key; rate limiter client-side; cache maks. 6 bulan, lalu refresh/purge | UA Bacabareng standar | Batas atas lunak ~40 req/dtk (limit lama 40 req/10 dtk **dinonaktifkan 2019-12-16** — jangan kutip angka skill TMDB); hormati 429 + backoff; tidak ada SLA — timeout + retry + degradasi elegan | Jangan kirim `api_key` di URL bila Bearer tersedia (S6); jangan simpan data >6 bulan; jangan hardcode key (§3.3 Stage 0); jangan pakai key pihak lain; jangan klaim endorsement TMDB — atribusi logo + notice wajib ("This product uses the TMDB API but is not endorsed or certified by TMDB") |
| **MangaBaka** (approved katalog / needs credentials sync) | OAuth2 dengan scope (`library.read` dll.) **atau** personal access token via header `x-api-key: mb-…` | S256 (pola benar — `MangaBakaApi.kt` sudah memakai `code_challenge_method=S256` + `state`, §1.2) | **Sudah benar** — `verifyOAuthState(state)`; pertahankan sebagai pola baku | Token pengguna di store terenkripsi (S2); token milik pengguna, bukan kunci global | UA Bacabareng aktif; pastikan format memenuhi panduan | Search 30 req/menit burst 5; default 180 req/menit burst 5; 429 + `Retry-After: 10`; cache CDN HIT tidak dihitung; sync library via feed cursor (`/v2/my/library/changes`), poll latar belakang maks. tiap 15 menit, satu sync per pengguna dalam satu waktu | Jangan crawl seluruh katalog via API (pakai data dumps); jangan pakai endpoint v0 submissions (internal, tidak didukung); jangan pakai search untuk bulk (paling ketat); **cursor library terbitan sebelum akhir Nov 2026 berhenti berfungsi 2026-12-26 00:00 UTC** — poll/bootstrap ulang sebelum tanggal itu (04 R7) |
| **Kitsu** (needs credentials tracking; baca katalog tanpa kunci) | Baca publik tanpa kunci; tulis/aksi pengguna OAuth2 Authorization Code (daftar di `kitsu.io/settings/apps`) | S256 (Authorization Code + PKCE untuk public client) | Wajib — tambahkan `state` (saat ini tidak ada validasi `state` untuk Kitsu, SEC-03) | Token di store terenkripsi (S2); Client ID/Secret aplikasi BacaBareng sendiri (S9) | UA Bacabareng; pastikan berisi nama aplikasi OAuth terdaftar | Limit **tidak dipublikasikan resmi** — fair use, cache agresif, hormati 429; pagination `page[limit]` maks. 20; jangan jadikan angka pihak ketiga (60 req/menit) sebagai SLA | Jangan pakai GraphQL Kitsu (`kitsu.app/api/graphql`) sebagai permukaan utama tanpa keputusan Stage 4 — GraphQL **tidak terdokumentasi publik** (04 §4.1); pakai JSON:API edge yang terdokumentasi kecuali Agent 01/03 + koordinator memutuskan lain; jangan crawl seluruh katalog (page maks. 20) |
| **Shikimori** (needs credentials) | OAuth2 saja (metode lain deprecated, dihapus setelah 2018-07-01); scope antara lain `user_rates` | S256 (Authorization Code + PKCE) | Wajib — tambahkan `state` (saat ini tidak ada, SEC-03) | Token di store terenkripsi (S2); aplikasi OAuth BacaBareng sendiri (S9) | **WAJIB berisi nama aplikasi OAuth** — "Add your Oauth2 Application name to `User-Agent`"; **jangan tiru browser** — IP bisa di-ban; repo sudah mengirim UA Bacabareng (`ShikimoriInterceptor.kt:44`) tapi nama aplikasi OAuth harus cocok | 5 req/dtk dan 90 req/menit (docs resmi) | Jangan tiru browser (UA palsu = ban IP); jangan parse situs utama ("Please do not parse the main site. Fetch all necessary data via API."); jangan pakai REST v1/v2 untuk permukaan baru — GraphQL diutamakan docs (REST v2 dinyatakan outdated; tulis via v2 `user_rates` masih didokumentasikan) |
| **Bangumi** (needs credentials) | OAuth2 Authorization Code (v0 wajib untuk data pengguna + tulis); authorize `bgm.tv/oauth/authorize`, token/refresh `bgm.tv/oauth/access_token`; **code berlaku 60 detik** | S256 (Authorization Code + PKCE) | Wajib — tambahkan `state` (saat ini tidak ada, SEC-03) | Token di store terenkripsi (S2); aplikasi OAuth BacaBareng sendiri (S9) | **Wajib, format spesifik** — jangan pakai UA seperti `database`, `Bangumi/1.0`; server memblokir UA default; repo sudah mengirim UA Bacabareng (`BangumiInterceptor.kt:32`) — Stage 4 wajib memastikan format memenuhi panduan resmi (nama aplikasi + kontak/URL) | Angka **tidak dipublikasikan resmi** — server menegakkan rate limiting (Redis-backed) + validasi UA; 429 ada; praktik komunitas ~200 ms antar request, konkurensi ≤6 — **bukan SLA** | **Jangan kirim token via query string untuk Bangumi v0 — wajib header `Authorization: Bearer`** (S6); jangan pakai harga proxy pihak ketiga (oanor) sebagai harga Bangumi; jangan pakai legacy API untuk permukaan baru bila v0 tersedia |
| **MAL** (needs credentials) | OAuth2 Authorization Code + PKCE; baca publik via header `X-MAL-CLIENT-ID`; data/aksi pengguna via OAuth (scope `write:users`); authorize `myanimelist.net/v1/oauth2/authorize`, token `myanimelist.net/v1/oauth2/token` (juga refresh) | **`plain` SAJA — MAL tidak mendukung S256** (koreksi §7.2; jangan "perbaiki" ke S256) | Wajib — tambahkan `state` (saat ini tidak ada, SEC-03) | Client ID aplikasi BacaBareng sendiri (S9) — **hanya Client ID yang dipakai aplikasi**; Secret 64 terbitan registrasi tidak disimpan/dikirim dari klien, tukar code client_id-only per §8.4; Client ID = security key perjanjian §2(a) — **dilarang dibagikan ke pihak ketiga**; token di store terenkripsi (S2); token lifetime: docs 1 jam/refresh 1 bulan vs perilaku teramati 31 hari — **jangan andalkan salah satunya tanpa tes ulang Stage 4** | UA Bacabareng — **interceptor UA MAL saat ini dikomentari nonaktif** (`MyAnimeListInterceptor.kt:36`, 04 §11) — aktifkan dan verifikasi bila MAL dipakai Stage 4 | Limit **tidak dipublikasikan resmi**; docs hanya menyebut 403 = "DoS detected etc."; angka komunitas (1000 req/jam, ≤1 req/detik) **tidak terverifikasi, bukan SLA**; cache agresif + backoff pada 429/403 | Jangan ubah data MAL tanpa otorisasi tertulis (§3(a)(xii)); jangan integrasikan MAL dengan software/layanan tanpa otorisasi tertulis (§3(a)(vii)) — relevan F30; jangan buat form login MAL sendiri — login wajib lewat framework OAuth MAL (§3(d)); jangan pakai mal-lookup (§7.8); beri tahu MAL saat rilis + upgrade besar (§4(b)) — kewajiban owner; jangan pakai Client ID upstream Mihon (04 R2) |
| **AniList** (restricted — bila diizinkan) | OAuth2 Authorization Code; **tanpa PKCE, tanpa refresh token, tanpa scope** menurut docs; token JWT berumur panjang (~1 tahun) | **Tidak didukung** menurut docs — `state` menjadi pertahanan CSRF utama | **Wajib** — dan menjadi satu-satunya ikatan request↔callback; migrasi dari implicit flow (`response_type=token`, saat ini) ke code flow adalah prasyarat (butuh registrasi ulang OAuth app bila perlu) | Token di store terenkripsi (S2); token ~1 tahun tanpa refresh — pencabutan hanya dari sisi provider/pengguna; aplikasi OAuth BacaBareng sendiri bila diizinkan | UA Bacabareng standar | **90 req/menit normal, saat ini DEGRADED 30 req/menit**; header `X-RateLimit-*`; pelanggaran → 429 + `Retry-After` + timeout 1 menit; **permintaan kenaikan limit saat ini TIDAK diterima**; desain dengan budget 30/menit + batching GraphQL (`Page`, `id_in`) | **Jangan bangun adapter katalog/tracking AniList baru sebelum izin tertulis** (ToS §1.1, 04 §1.1) — tracker lama yang ada tidak boleh diperluas; jangan pakai API sebagai backup/penyimpanan data; jangan hoarding katalog; jangan pakai nama "AniList" di judul aplikasi tanpa "UNOFFICIAL"/"for AniList" |

**Aturan umum semua adapter (di luar tabel):** HTTPS saja; sanitasi
semua respons provider sebelum dirender/disimpan — allowlist skema
`https:` untuk URL gambar/tautan, tolak `javascript:`/`data:`/`intent:`/
`file:`; jangan render HTML provider tanpa sanitasi; tampilkan
provenance per hasil (provider + tanggal pengambilan); hormati
`Retry-After` pada 429 dan 403; batasi konkurensi + debounce pencarian
(F26); cache lokal dengan TTL per provider (TVmaze 60 menit; TMDB maks.
6 bulan; Jikan 24 jam server-side); jangan kirim riwayat baca/tonton
lengkap ke provider tanpa opt-in eksplisit (T7, §2.3 Stage 0); error
yang ditampilkan ke user tidak boleh memuat token, kunci, atau detail
internal (sanitized errors, skill api-security).

### 7.5 Kebijakan gambar/poster Stage 4

**Fakta dasar (04 §14 R12, §16):** lisensi gambar hampir semua
provider **tidak dinyatakan di docs** — AniList, Kitsu, Shikimori,
Bangumi, MAL, Jikan: "tidak terverifikasi". Yang terverifikasi: TVmaze
(boleh hotlink langsung ke CDN, cache tanpa batas, `image` bisa `NULL`);
TMDB (gambar di-host `image.tmdb.org`, ukuran via `/configuration`,
aturan logo TMDB — logo tidak boleh diwarnai ulang/diregang/dibalik/
diputar; poster film itu sendiri milik pemegang hak); MangaBaka
(endpoint gambar khusus + hash SHA-256; imgur ditolak).

**Kebijakan Stage 4 (mengikat adapter baru):**

1. **Hotlink + cache klien saja.** Aplikasi hanya menampilkan gambar
   dari URL provider (hotlink) dan menyimpannya di cache lokal
   perangkat (Coil/disk cache) untuk tampilan. **Jangan re-host,
   jangan redistribusi, jangan unggah ulang** gambar provider ke
   server/CDN milik BacaBareng, jangan jadikan gambar provider sebagai
   aset aplikasi, jangan kirim gambar ke pihak ketiga.
2. **Atribusi.** Tampilkan atribusi sesuai ketentuan tiap provider:
   TMDB — logo + notice wajib di layar Tentang dan di tempat data TMDB
   ditampilkan; TVmaze — tautan balik ke TVmaze (CC BY-SA 4.0);
   MangaBaka — kredit MangaBaka DAN provider asal data; provider lain
   — tautkan kembali ke halaman sumber (praktik wajar) meski docs tidak
   mewajibkan secara eksplisit.
3. **Takedown.** Bila provider/pemegang hak meminta penghapusan
   gambar/konten: hapus dari cache lokal, hentikan hotlink ke URL itu,
   dan patuhi tenggat provider. Sebagai batas umum, pakai **24 jam**
   (tenggat perjanjian MAL §3(e) untuk konten yang dihapus/ditangguhkan)
   kecuali provider menetapkan tenggat lain. Catat permintaan takedown
   + tindakan di dokumen rilis (Agent 14).
4. **HTTPS saja + sanitasi URL.** URL gambar harus `https:`; tolak
   skema lain; validasi host sesuai pola provider bila memungkinkan;
   jangan mengikuti redirect gambar ke host tak dikenal tanpa
   verifikasi; `image` yang `NULL` (TVmaze) ditangani sebagai empty
   state, bukan URL kosong.
5. **Filter konten dewasa berlaku untuk gambar.** Cover/poster dari
   judul NSFW tunduk pada `enabledContentWarnings` yang sama dengan
   konten teks (SEC-07/SEC-09, §1.9 Stage 0) — jangan tampilkan cover
   NSFW di widget (F29), notifikasi (F16), atau dashboard bersama
   bila filter dewasa aktif.
6. **Tidak ada gambar di backup.** Cache gambar tidak ikut backup
   `.tachibk`; backup hanya menyimpan URL/metadata, bukan byte gambar.

**Yang masih "tidak terverifikasi" (jangan diasumsikan aman):**

- Ketentuan lisensi/redistribusi gambar AniList, Kitsu, Shikimori,
  Bangumi, MAL, Jikan (docs API tidak menyatakannya).
- Ketentuan pemakaian gambar TMDB di luar atribusi logo (poster film
  milik pemegang hak — TMDB hanya meng-host kontribusi komunitas).
- Apakah staf MAL/perjanjian MAL mengizinkan penampilan `main_picture`
  di luar aplikasi MAL (forum staf: MAL tidak punya perjanjian
  distribusi gambar dengan penerbit — 04 §2).
- Status gambar dari MangaBaka untuk data pihak ketiga (ikut ToS
  masing-masing provider asal).

Bila salah satu ketidakpastian ini menjadi sengketa, jalur amannya
adalah hotlink + atribusi + takedown cepat (butir 1–3) — bukan
menghapus fitur katalog secara keseluruhan tanpa keputusan owner.

### 7.6 Monetisasi vs batas komersial provider

**Keadaan saat ini:** BacaBareng **tanpa monetisasi** (tanpa Patreon/
donasi — DECISIONS.md #14; 04 §9.1). Tabel di bawah memakai keadaan
itu sebagai baseline dan menunjukkan apa yang pecah bila owner
memutuskan monetisasi. **Jangan asumsikan akan tetap begitu** — status
ini adalah keputusan owner yang masih terbuka (00-executive-plan §8 #4)
dan harus ditinjau ulang **SEBELUM monetisasi apa pun**.

| Provider | Batas komersial (sumber: 04) | Dampak bila BacaBareng dimonetisasi (iklan / IAP / donasi / langganan) | Yang harus ditinjau ulang SEBELUM monetisasi |
|---|---|---|---|
| MangaBaka | Data orisinal **CC BY-NC-SA 4.0** — non-komersial; komersial → pricing pay-what-you-want via OpenCollective; data pihak ketiga ikut ToS masing-masing | **Pelanggaran lisensi langsung** bila data MangaBaka dipakai di aplikasi berbayar/beriklan; kewajiban ShareAlike juga berlaku untuk karya turunan | Lisensi komersial MangaBaka, atau hapus data MangaBaka dari build komersial; tinjau juga data pihak ketiga yang diagregasi MangaBaka |
| TMDB | Gratis non-komersial + atribusi; komersial = "primary purpose is to create revenue" → **wajib perjanjian tertulis dengan tim sales** (`sales@themoviedb.org`); forum: aplikasi beriklan/IAP/donasi/langganan dianggap komersial; harga forum $149/bulan **tidak terverifikasi resmi** | **Tidak boleh dipakai komersial tanpa perjanjian tertulis** — adapter TMDB harus dimatikan atau dilisensikan | Perjanjian tertulis TMDB; harga + syarat resmi (bukan angka forum); atribusi tetap wajib |
| MAL | Aplikasi komersial butuh **otorisasi tertulis MAL sebelum menghasilkan uang** (perjanjian §3(a)(xiv)); definisi komersial luas — **termasuk donasi crowdfunding dengan kuota bulanan**; iklan PPC/PPV kecil diizinkan bila tidak mengganggu UX | **Pelanggaran perjanjian** bila monetisasi tanpa otorisasi tertulis; risiko revoke Client ID + pemblokiran | Otorisasi tertulis MAL via Customer Support Form; beri tahu MAL saat rilis/upgrade besar (§4(b)); tinjau definisi "komersial" terhadap model monetisasi yang dipilih |
| AniList | Gratis non-komersial; aplikasi/layanan komersial pendapatan **< $150/bulan: gratis, tanpa izin tertulis; > $150/bulan: wajib lisensi komersial** (`contact@anilist.co`) | Di bawah $150/bulan masih gratis — tetapi ambang ini mudah terlampaui dan pemakaian di layanan tracker pesaing **sudah dilarang terlepas dari monetisasi** (§1.1) | Hitung pendapatan terhadap ambang $150/bulan; lisensi komersial bila melewati; dan tetap: izin pemakaian tracker pesaing harus diselesaikan dulu |
| Kitsu | Terms of Use situs §1.3 melarang pemakaian komersial / penyalinan / karya turunan dari "Kitsu Content" tanpa izin tertulis; **status komersial data API tidak terverifikasi** | **Tidak boleh diasumsikan boleh komersial** — risiko pelanggaran ToS | Klarifikasi tertulis dari Kitsu sebelum monetisasi; bila tidak ada jawaban, anggap tidak boleh |
| Shikimori | **Ketentuan komersial tidak ditemukan di docs yang diverifikasi** | Tidak diketahui — jangan asumsikan boleh | Verifikasi ketentuan komersial sebelum monetisasi; bila tidak ditemukan, minta klarifikasi atau jangan pakai data Shikimori di build komersial |
| Bangumi | **Ketentuan komersial tidak ditemukan di docs yang diverifikasi** | Tidak diketahui — jangan asumsikan boleh | Sama seperti Shikimori |
| TVmaze | **CC BY-SA 4.0 — boleh untuk tujuan apa pun, termasuk komersial**, selama TVmaze dikreditkan + ShareAlike dipenuhi | **Tidak ada dampak** — satu-satunya provider di daftar ini yang aman komersial tanpa perjanjian tambahan | Pastikan atribusi + ShareAlike tetap dipenuhi di build komersial; Enterprise API hanya bila butuh SLA/dukungan |
| Jikan | Tidak ada ketentuan komersial yang dipublikasikan; datanya hasil scraping MAL → status komersial mengikuti ToS MAL | Mengikuti MAL — butuh otorisasi tertulis MAL bila komersial | Sama seperti MAL; Jikan tidak memberi jalan pintas lisensi |

**Aturan proses:** keputusan monetisasi apa pun (termasuk sekadar
menambah tautan donasi — DECISIONS.md #14 mencatat tautan donasi
dihapus) **wajib** melewati review Agent 11 + Agent 09 sebelum
diterapkan, dengan daftar provider yang harus dimatikan/dilisensikan
per model monetisasi. Jangan janjikan "gratis selamanya" di dokumen
atau UI (04 §14 R4).

### 7.7 Risk register — suplemen Stage 1 (koordinasi dengan Agent 09)

**Pernyataan koordinasi:** bagian ini **BUKAN risk register kedua yang
bersaing** dengan `04-provider-research.md` §14. Register Agent 09
(R1–R12) tetap menjadi register provider yang otoritatif. Bagian ini
hanya (a) menambah **satu entri baru** yang lahir dari keputusan
Stage 1 (R-SEC01-deferred), (b) menambahkan **tiga entri rujukan**
untuk risiko keamanan yang tidak tercakup §14 (R-SEC02, R-SEC03,
R-SEC05 — isinya menunjuk ke temuan SEC yang sudah ada, bukan
menduplikasi analisis), dan (c) mencatat **diskrepansi klasifikasi**
antara kedua dokumen supaya koordinator melihatnya. Bila ada konflik
di masa depan, kedua agen memperbarui dokumen masing-masing secara
eksplisit — tidak ada yang diam-diam menimpa dokumen lain.

#### 7.7.1 Entri baru — R-SEC01-deferred

| Field | Isi |
|---|---|
| **ID** | **R-SEC01-deferred** |
| **Risiko** | Penundaan perbaikan SEC-01 (4 `CLIENT_SECRET` hardcoded tetap di repo publik + APK atas perintah owner) — provider mencabut kredensial upstream Mihon, atau pihak ketiga menyalahgunakan secret yang terekstrak, sehingga login + refresh token 4 tracker (Bangumi, Hikka, Kitsu, Shikimori) mati serentak untuk semua pengguna |
| **Dampak** | **Tinggi** — seluruh login tracker keempat provider gagal; sinkronisasi progres tracker berhenti; pengguna harus login ulang lewat aplikasi OAuth baru (yang belum ada); kepercayaan pengguna terhadap fitur tracker rusak. Dampak diperbesar karena kredensial dipakai bersama semua fork Mihon (revoke oleh perilaku pihak ketiga dapat menimpa BacaBareng tanpa BacaBareng berbuat apa-apa) |
| **Probabilitas** | **Sedang.** Paparan sudah terjadi (secret sudah di repo publik sejak impor upstream — probabilitas kebocoran = sudah terealisasi, bukan hipotetis). Yang probabilistik adalah **peristiwa revoke**: sedang — tidak ada sinyal revoke saat ini, tetapi provider berhak mencabut kapan saja dan secret bersama meningkatkan permukaan pemicu. Naik menjadi Tinggi bila ada laporan penyalahgunaan kredensial upstream atau bila upstream merotasi kredensialnya |
| **Mitigasi yang masih mungkin tanpa menyentuh kode** | M1 pantau sinyal revoke (login tracker gagal massal); M2 siapkan rencana rotasi — daftarkan aplikasi OAuth BacaBareng sendiri sebagai persiapan (keputusan owner, 00 §8 #2); M3 siapkan komunikasi pengguna bila login mati; M4 perluas pola secret-scan CI agar tidak ada secret hardcoded baru (lihat §7.1.3). **Mitigasi penuh** (hapus secret + rotasi) tetap dilarang stage ini atas perintah owner |
| **Pemicu review** | §7.1.3 (a)–(d) |
| **Pemilik** | Agent 11 + owner (keputusan); Agent 12 (pantau sinyal); Agent 00 (koordinasi) |
| **Hubungan dengan 04 §14** | Melengkapi 04 R2 (Client ID upstream). R2 membahas revoke Client ID; R-SEC01-deferred membahas **secret** + **penundaan perbaikan** sebagai risiko tersendiri. Keduanya merujuk kondisi kode yang sama dari sisi berbeda |

#### 7.7.2 Entri rujukan — risiko keamanan di luar cakupan 04 §14

| ID | Risiko (temuan SEC) | Dampak | Probabilitas | Mitigasi / pemilik | Hubungan dengan 04 §14 |
|---|---|---|---|---|---|
| R-SEC02 | Token OAuth/refresh + session token **plaintext** di SharedPreferences (SEC-02) | Tinggi — perangkat rooted/hilang/backup opt-in → token dicuri → penyerang baca/ubah daftar tracker korban | Sedang | Migrasi ke `EncryptedSharedPreferences` (Keystore); kecualikan token dari backup (S5); token baru WAJIB store terenkripsi sejak awal. Pemilik: Agent 11 (desain Stage 2) + Agent 08 (store) | **Tidak ada di 04 §14** — risiko keamanan lokal, bukan risiko provider. Ditambahkan di sini sebagai rujukan, bukan duplikat |
| R-SEC03 | OAuth tanpa validasi `state` di 5/7 provider + AniList implicit flow + MAL PKCE plain (SEC-03) | Tinggi — login-CSRF: aplikasi terikat ke akun penyerang; progres korban tersinkron ke akun penyerang | Sedang | PKCE S256 + `state` di semua provider yang mendukung (pola Comick/MangaBaka); migrasi AniList ke code flow; MAL tetap `plain` + `state` (koreksi §7.2). Pemilik: Agent 11 + Agent 04 | **Tidak ada di 04 §14** — risiko implementasi OAuth, bukan risiko provider |
| R-SEC05 | Backup `.tachibk` tanpa enkripsi; opsi `privateSettings` mengekspor token plaintext (SEC-05) | Tinggi — file backup dibagikan/dicuri → token + profil bacaan (termasuk NSFW) terbaca | Sedang bila `privateSettings` aktif; Rendah bila default | Kecualikan kunci token dari backup secara eksplisit (S5); peringatan UI saat `privateSettings` dicentang; enkripsi backup berbasis kata sandi di masa depan (keputusan owner). Pemilik: Agent 11 + Agent 08 | **Tidak ada di 04 §14** — risiko backup lokal. Terkait 00 §7 R10 (tabel baru hilang saat restore) dari sisi berlawanan: data baru harus masuk backup, token tidak boleh |

#### 7.7.3 Diskrepansi klasifikasi dengan 04 §14 — dicatat, bukan disembunyikan

| # | Soal | 04-provider-research.md §14 | Pandangan Agent 11 (Stage 1) | Status |
|---|---|---|---|---|
| D-S1 | 04 R2 probabilitas | "Sedang (sudah terjadi di kode)" | Setuju dengan nuansa: **paparan sudah terealisasi** (secret + Client ID sudah di repo publik), yang probabilistik hanyalah peristiwa **revoke** oleh provider. Dari sisi keamanan, kondisi "sudah terjadi" berarti mitigasi deteksi (M1) lebih penting daripada penilaian probabilitas kebocoran | Dicatat; tidak ada perubahan angka — R-SEC01-deferred memakai "Sedang" untuk peristiwa revoke, konsisten dengan R2 |
| D-S2 | 04 R3 menggabungkan Jikan + mal-lookup | Satu entri R3 (Sedang Jikan / Tinggi mal-lookup) | Setuju dengan pemisahan di dalam entri; dari sisi keamanan keduanya berbeda jenis: mal-lookup = **REJECTED permanen** (§7.8), Jikan = restricted dengan syarat persetujuan (§7.8). Tidak ada konflik substansi | Dicatat; tidak perlu pemisahan entri |
| D-S3 | 04 R4 probabilitas monetisasi | "Rendah saat ini / Tinggi bila monetisasi ditambah" | Setuju penuh. Tambahan Agent 11: definisi komersial MAL **termasuk donasi crowdfunding berkuota** — ambang monetisasi tercapai lebih awal dari yang terlihat bila owner menambah donasi. Lihat §7.6 | Dicatat; §7.6 mempertegas |
| D-S4 | 04 §14 tidak memuat SEC-02/SEC-03/SEC-05 | — (di luar cakupan provider) | Bukan konflik — cakupan berbeda. Ditambahkan sebagai entri rujukan §7.7.2 supaya Stage 1 exit criteria (risk register) mencakup risiko keamanan implementasi, tanpa mengubah register Agent 09 | Dicatat; register Agent 09 tetap otoritatif untuk risiko provider |
| D-S5 | 04 R7 cursor MangaBaka kedaluwarsa 2026-12-26 | "Tinggi bila tidak ditindak" | Setuju. Tambahan keamanan: kegagalan sync massal (400) dapat memicu retry storm dari banyak perangkat bila adapter tidak membatasi retry — adapter Stage 4 wajib bounded backoff + tidak retry 400 (client error) tanpa henti | Dicatat; diteruskan ke Agent 08/04 via dokumen ini |
| D-S6 | 04 R12 gambar/poster | "Sedang" — hotlink + cache klien, atribusi, Agent 11 memutuskan | Diputuskan di §7.5 (hotlink + cache klien saja, takedown 24 jam). Risiko residual: lisensi gambar 6 provider tetap "tidak terverifikasi" — klasifikasi Sedang dipertahankan, bukan diturunkan | Diputuskan §7.5; risiko residual tetap |

### 7.8 Konfirmasi: mal-lookup tetap REJECTED; syarat persetujuan Jikan

#### 7.8.1 mal-lookup — tetap REJECTED, jangan dibuka lagi

**Ditegaskan kembali Stage 1: mal-lookup tetap REJECTED.** Putusan
Stage 0 (§3.1) dan 04 §10 berlaku penuh dan tidak dibuka lagi ronde
ini: endpoint internal MAL (`load.json`, `prefix.json`) adalah bypass
API resmi, melanggar guardrail TASK_2 6–7 dan perjanjian MAL §3(a)(iv)
(bypass proteksi/monitoring API) + §3(a)(x) (penyamaran identitas
aplikasi). Tidak ada kebutuhan yang hanya bisa dipenuhi mal-lookup —
MAL API v2 resmi dan Jikan tersedia. **Satu-satunya jalan pembukaan
kembali** tetap seperti 04 §10: izin tertulis dari MAL atau kesimpulan
legal yang didokumentasikan, ditinjau ulang oleh Agent 11 — dan
peninjauan itu tidak dilakukan di Stage 1 ini. Koordinator wajib
memastikan tidak ada agen (terutama Agent 03/04) yang memakai skill
ini, untuk riset maupun adapter.

#### 7.8.2 Jikan — hanya fallback read-only, dengan syarat persetujuan eksplisit Agent 11

Jikan berstatus **restricted** (04 §3.1). Persetujuan Agent 11 untuk
memakainya sebagai fallback **TIDAK diberikan secara blanket** di
Stage 1 ini. Persetujuan hanya dapat diberikan **per kasus pemakaian
(per fitur)**, bila **semua** syarat berikut terpenuhi — dan
persetujuan itu harus ditulis di dokumen adapter Stage 4 yang
bersangkutan sebelum implementasi:

1. **Kebutuhan terbukti:** MAL API v2 resmi dan Kitsu tidak dapat
   memenuhi kebutuhan metadata spesifik fitur itu (didokumentasikan
   per fitur — bukan "Jikan lebih mudah").
2. **Read-only GET saja.** Tidak pernah untuk tracking/tulis (Jikan
   tidak bisa tulis; tidak ada auth), tidak pernah sebagai
   **satu-satunya sumber** katalog anime (F11) karena rapuh
   (outage 2026-10-24, 04 §3).
3. **Tidak pernah menyentuh data pengguna.** Hanya endpoint katalog
   publik (pencarian, detail, musim, rekomendasi). **Dilarang**
   memakai endpoint list pengguna (`/users/{username}/animelist`) —
   itu data pengguna yang diambil lewat jalur scraping.
4. **Rate limit dipatuhi di sisi klien:** 3 req/detik, 60 req/menit;
   limiter client-side + cache lokal (respons Jikan di-cache server
   24 jam); backoff pada 429; tidak ada retry storm saat Jikan down.
5. **Provenance jujur:** data yang berasal dari Jikan dilabeli
   "Jikan (data MAL, tidak resmi)" di UI/dokumen — **jangan pernah**
   ditulis "data dari MyAnimeList API".
6. **Degradasi elegan:** bila Jikan down, tampilkan status error
   jujur + cache lokal; jangan diam-diam beralih ke mal-lookup atau
   endpoint internal lain.
7. **Masa berlaku persetujuan:** persetujuan per fitur kedaluwarsa
   pada review adapter Stage 4 — dikonfirmasi ulang sebelum adapter
   itu dipakai di luar fixture/contract test.

Bila salah satu syarat tidak terpenuhi, Jikan tidak dipakai untuk
fitur itu — Agent 09 mencatat "unsupported" untuk kebutuhan tersebut.

### 7.9 Keputusan owner yang masih dibutuhkan (Stage 1 → owner)

Keputusan di bawah ini **tidak diasumsikan** — disiapkan bahannya di
dokumen ini dan menunggu jawaban owner. Merujuk 00-executive-plan §8
(nomor di bawah mengikuti nomor di sana, kecuali yang baru).

| # | Keputusan | Bahan keputusan di dokumen ini | Blokir stage |
|---|---|---|---|
| 1 | **AniList:** minta izin tertulis ke `contact@anilist.co`, atau coret dari F11/F12? | §7.4 baris AniList (ToS melarang tracker pesaing; rate limit degraded 30/menit; komersial <$150/bulan gratis); 04 §1.1 | Stage 4 untuk AniList |
| 2 | **Aplikasi OAuth BacaBareng sendiri** untuk 6 tracker (ganti Client ID Mihon)? | §7.3 aturan S9 + §7.4 per provider; 04 §13 checklist; §7.1.3 M2 (pendaftaran sebagai persiapan rotasi) | Stage 4 tracker OAuth |
| 3 | **Akun + API key TMDB** disiapkan owner? | §7.4 baris TMDB (Bearer v4 preferred; cache 6 bulan; atribusi); §7.3 S2 (BuildConfig hanya untuk kredensial level aplikasi, dengan catatan) | Stage 4 urutan 2 |
| 4 | **Status monetisasi aplikasi** (menentukan batas lisensi provider)? | §7.6 tabel lengkap — dampak per provider + ambang MAL (donasi crowdfunding berkuota = komersial) dan AniList ($150/bulan) | Sebelum monetisasi apa pun; memengaruhi adapter MangaBaka/TMDB/MAL |
| 5 | **Backend sync F07:** Firebase baru untuk BacaBareng, atau F07 ditunda permanen? | Boundary B7 belum ada (§2.1 Stage 0); aturan S7 — Client Secret tidak boleh dikirim dari klien bila flow menuntut server; keputusan ini menentukan apakah opsi (b) S7 tersedia | Stage 2 (desain B7) + Stage 4 |
| 6 | Font Plus Jakarta Sans + Inter | Bukan kewenangan Agent 11 — diteruskan apa adanya dari 00 §8 | Stage 6 |
| 7 | ~~SEC-01: rotasi secret + hapus dari kode — kapan?~~ | **TERJAWAB Stage 1: DEFERRED atas perintah owner 2026-12-06 21:26 WIB (§7.1).** Bukan lagi pertanyaan terbuka; pemicu review §7.1.3. Pengecualian DECISIONS.md #11 perlu dicatat formal (§7.1.4) | — (ditunda; pemicu review berlaku) |
| 8 | Keystore release stabil (DECISIONS.md B.4) + distribusi rilis (B.3) | Bukan kewenangan Agent 11 — diteruskan apa adanya dari 00 §8 | Rilis |
| 9 | **(Baru, Stage 1) Pencatatan formal pengecualian DECISIONS.md #11** untuk 4 `CLIENT_SECRET` yang di-defer | §7.1.4 — catat pengecualian + pemicu review di DECISIONS.md supaya #11 tidak dibaca sebagai kepatuhan yang tidak ada | Sebelum klaim rilis apa pun soal secret |
| 10 | **(Baru, Stage 1) Persetujuan Jikan per fitur** (bila ada fitur yang butuh fallback Jikan) | §7.8.2 — 7 syarat persetujuan; persetujuan blanket TIDAK diberikan | Stage 4 untuk fitur yang memakai Jikan |

**Risiko keamanan teratas untuk Stage 2/4 (ringkas, untuk koordinator):**

1. **R-SEC01-deferred** — revoke kredensial upstream dapat mematikan 4
   tracker serentak; siapkan rencana rotasi + pantau sinyal (§7.7.1).
2. **SEC-02 (token plaintext)** — token baru F12/F07 wajib store
   terenkripsi sejak awal; jangan ulangi pola plaintext untuk adapter
   baru.
3. **SEC-03 (OAuth tanpa `state` + implicit flow AniList)** — kontrak
   OAuth Stage 2 harus memuat pengecualian MAL (`plain`) dan AniList
   (tanpa PKCE) secara eksplisit; `state` wajib di semua provider.
4. **Batas komersial (§7.6)** — satu keputusan monetisasi yang salah
   dapat melanggar lisensi 4+ provider sekaligus; tinjau sebelum
   monetisasi apa pun.
5. **AniList ToS (§7.4)** — satu-satunya risiko yang dapat membatalkan
   satu provider besar secara keseluruhan; jangan bangun adapter
   AniList baru tanpa izin tertulis.

## 8. Addendum Stage 4 — 2026-12-07 (Agent 11)

- **Ruang lingkup addendum:** gate keamanan Stage 4 — encrypted credential
  store untuk kredensial BARU, keputusan S7 per provider, checklist owner,
  dan temuan tenggat cursor MangaBaka. Tidak ada nilai secret yang ditulis di
  dokumen ini (atau di dokumen checklist Stage 4).
- **Perintah:** GAS Stage 4 owner 2026-12-07 04:03 WIB; koordinator Agent 00.
- **Baseline repo:** local `main` di `317088fd` (Stage 3 hijau penuh, CI run
  #21), tree bersih sebelum kerja ini — kecuali pekerjaan paralel agen Stage 4
  lain di tree yang sama, yang tidak disentuh.
- **Skill yang dibaca penuh ronde ini:**
  `skills-all/openclaw-easy/learned/oauth/SKILL.md`,
  `skills-all/openclaw-easy/learned/oauth-helper/SKILL.md`,
  `skills-all/openclaw-easy/learned/api-security/SKILL.md`,
  `skills-all/openclaw-easy/learned/security-audit/SKILL.md`,
  `skills-all/openclaw-easy/learned/security-best-practices/SKILL.md`,
  `/opt/muse/skills/custom-connector-setup/SKILL.md`,
  `~/workspace/custom-skills/android_phase_ci_verification/SKILL.md`.
- **Dokumen acuan ronde ini:** `04-provider-research.md` (§12 urutan, §13
  checklist kredensial, §14 risk register R1–R14, §18.1 kontrak per provider),
  `03-ecosystem-architecture.md` §6.2 (aturan secret adapter), `AGENTS.md`,
  `DECISIONS.md` #20 (Gradle lokal diblokir — CI mesin verifikasi).

### 8.1 Gate verdict — tertulis

**Fondasi TVmaze BOLEH jalan.** Adapter TVmaze tanpa kredensial tidak
tersentuh aturan S2/S7/S9 (§7.3 Gate Stage 4): tanpa kunci, tanpa signup,
tanpa token pengguna — tidak ada secret yang bisa bocor, tidak ada flow tulis
yang bisa disalahgunakan. Satu-satunya kewajiban TVmaze adalah atribusi
CC BY-SA 4.0 + User-Agent deskriptif + penanganan 429 (§7.4).

**Adapter TMDB / MangaBaka v2 sync / tracker OAuth TIDAK BOLEH dimulai**
sebelum semua ini terpenuhi:

1. **Store terenkripsi tersedia** — selesai ronde ini (§8.2): interface
   `CredentialStore` + `EncryptedCredentialStore` + binding DI + fake
   in-memory untuk test. Token/kunci baru Stage 4 WAJIB memakai store ini
   sejak awal; tidak ada pola plaintext baru.
2. **Aplikasi OAuth / API key BacaBareng terdaftar** — daftar persis kebutuhan
   owner ada di `docs/feature-expansion/stage4-owner-checklist.md` (§8.6).
   Tanpa ini, S9 dilanggar (kredensial upstream/pihak lain).
3. **Aturan S1–S10 diterima** oleh agen pelaksana adapter — S7 per provider
   diputuskan di §8.4 di bawah; tidak ada pengecualian baru tanpa keputusan
   Agent 11 tertulis.

SEC-01 tetap DEFERRED (§7.1) dan tetap tidak disentuh: keempat file
(`BangumiApi.kt`, `HikkaApi.kt`, `KitsuApi.kt`, `ShikimoriApi.kt`) tidak diubah
ronde ini. Gate ini hanya berlaku untuk kredensial BARU.

### 8.2 Encrypted credential store — fondasi (selesai, dengan batas)

**Desain.** Interface murni Kotlin di modul `:app`, paket
`com.bacabareng.app.data.security` (mengikuti letak kode track di `:app`;
tidak ada modul Gradle baru, ADR-006):

| File | Isi |
|---|---|
| `app/data/security/CredentialStore.kt` | Interface `CredentialStore` (`put`/`get`/`remove`/`clearAll` per kunci) + `CredentialKey` (value class; factory per jenis kredensial — TMDB v3/v4, OAuth client id/secret, access/refresh token per provider — supaya adapter tidak bisa bertabrakan kuncinya dan tidak bisa memakai kunci plaintext warisan `track_token_*`). |
| `app/data/security/EncryptedCredentialStore.kt` | Implementasi AndroidX Security: `EncryptedSharedPreferences` (kunci AES256-SIV, nilai AES256-GCM), master key di Android Keystore (`MasterKey` AES256_GCM, tanpa user authentication — store harus bekerja untuk sync latar belakang). File terpisah (`bacabareng_encrypted_credentials`), bukan default SharedPreferences, sehingga backup `.tachibk` yang hanya membaca `PreferenceStore` tidak pernah melihat kunci ini (S5 by construction). Dibuat lazy — Keystore yang rusak menggagalkan pemakaian kredensial pertama, bukan start aplikasi. |
| `app/data/security/InMemoryCredentialStore.kt` | Fake in-memory untuk test JVM (dan adapter under test). Bukan untuk kredensial nyata di perangkat. |
| `app/di/AppBindings.kt` | `@Provides CredentialStore` dari `EncryptedCredentialStore` (`@SingleIn(AppScope)`). |
| `app/di/AppGraph.kt` | `val credentialStore: CredentialStore` terekspos di graph. |

**Aturan yang diikat oleh desain ini:** S1 (nilai tidak pernah hardcode —
hanya masuk lewat user/pendaftaran owner), S2 (Keystore + EncryptedShared-
Preferences), S4 (tidak ada logging nilai di kelas ini — tidak ada log sama
sekali), S5 (file terpisah + pengecualian eksplisit kunci warisan, §8.3),
S6 (kunci dipakai lewat header, bukan query string — ditegakkan di adapter,
bukan di store), S10 (rotasi = ganti nilai di store, bukan ubah kode;
`clearAll` menghapus semua kredensial saat logout; pencabutan sisi provider
tetap lewat endpoint revoke masing-masing provider bila tersedia).

**Yang SENGAJA tidak dilakukan ronde ini:** migrasi token tracker warisan
(SEC-02) dari SharedPreferences plaintext ke store ini. Itu pekerjaan migrasi
satu arah + hapus kunci lama yang menyentuh `TrackPreferences`/`BaseTracker`
dan perilaku login semua tracker — di luar gate ini dan berisiko tanpa
verifikasi device. SEC-02 tetap High dan tetap terbuka; yang gate ini jamin
adalah token BARU tidak pernah plaintext sejak awal. Migrasi warisan
diputuskan koordinator/owner sebagai pekerjaan tersendiri (Stage 9 atau
tindak lanjut Stage 4).

**Justifikasi dependensi baru (ala D-08).** Satu-satunya perubahan `gradle/`
ronde ini: `androidx.security:security-crypto:1.1.0` di
`gradle/libs.versions.toml` + `implementation(libs.androidx.security.crypto)`
di `app/build.gradle.kts`. Ini prasyarat gate "tidak ada token baru tanpa
store terenkripsi" — tanpa library ini, S2 tidak dapat dipenuhi dengan
mekanisme yang didokumentasikan proyek (S2 dan 03 §6.2 sama-sama menamai
`EncryptedSharedPreferences`/Keystore). Versi **1.1.0** (stabil, bukan alpha):
API `MasterKey.Builder` yang modern + Tink 1.8.0 (vs 1.0.0 yang membawa Tink
1.5.0 dari 2021). Catatan jujur: Google men-deprecate seluruh permukaan
`EncryptedSharedPreferences`/`MasterKey` di 1.1.0 (terverifikasi dari
sources jar resmi — `@deprecated Use SharedPreferences instead` /
`Use KeyGenerator with AndroidKeyStore instead`) — kelas implementasi
memakai `@Suppress("DEPRECATION")` dengan komentar yang menjelaskan itu.
Deprecation ini terkungkung di satu file implementasi: pemanggil hanya
mengenal interface `CredentialStore`, jadi bila library ini kelak dihapus
Google, yang berubah hanya file itu. Pilihan ini ditinjau ulang bila Google
menghapus library tersebut.

**Verifikasi lokal (jujur, 2026-12-07):** Gradle lokal diblokir (DECISIONS.md
#20). Verifikasi dilakukan dengan kotlinc 2.5.0 (compiler-embeddable dari
cache Gradle) + JUnit Platform launcher, tanpa Gradle:

- Kompilasi `CredentialStore` + `InMemoryCredentialStore` + test: lolos.
- Kompilasi `EncryptedCredentialStore` terhadap android.jar + AAR
  `security-crypto:1.1.0` asli (diunduh dari Google Maven): lolos, 0 error.
- Kompilasi `PreferenceBackupCreator` + test (§8.3): lolos.
- Test JVM baru: **10/10 lolos, 0 gagal** (`CredentialStoreTest` 7 +
  `PreferenceBackupCreatorTest` 3) — `@Test` baru +10 atas baseline.
- ktlint **1.8.0: 0 error** atas 8 file baru/ubah.
- Secret-check atas diff: 0 (grep `CLIENT_SECRET`/API key generik).

**Yang belum terverifikasi (jujur):** kompilasi penuh Gradle + Metro graph
(`AppBindings`/`AppGraph` — closure graph terlalu besar untuk kotlinc
langsung; CI yang mengompilasi); perilaku runtime di device (Keystore nyata,
`EncryptedSharedPreferences` di perangkat — menyusul Stage 9/10); migrasi
token warisan (tidak dikerjakan, lihat di atas). CI adalah verifier untuk
ketiganya.

### 8.3 S5 — token dikecualikan dari backup secara eksplisit (celah tertutup)

**Temuan verifikasi ulang dari disk:** `PreferenceBackupCreator` sebelumnya
hanya memfilter prefiks `__PRIVATE_` bila `includePrivatePreferences=false`.
Bila user mencentang "private settings" (`include=true`), **seluruh** kunci
privat lolos — termasuk `__PRIVATE_track_token_<id>` (JSON OAuth access +
refresh token) dan `__PRIVATE_pref_mangasync_password_<id>` (salinan access
token di kolom password). Itu persis celah SEC-05 yang §7.3 S5 larang
("pengecualian lewat prefiks saja tidak cukup").

**Perbaikan ronde ini** (`PreferenceBackupCreator.kt`): `withPrivatePreferences`
kini selalu membuang kunci kredensial dulu — lewat predikat
`isCredentialKey` (cocok `track_token_*` dan `pref_mangasync_password_*`,
dengan/tanpa prefiks `__PRIVATE_`) — baru kemudian menerapkan filter privat
biasa. Kredensial baru Stage 4 tidak butuh entri di sini: mereka hidup di
file `EncryptedCredentialStore` yang tidak dibaca backup sama sekali.

**Test:** `PreferenceBackupCreatorTest` membuktikan `createApp(true)` tetap
mengeluarkan kunci token/password sementara preferensi privat non-kredensial
(mis. username) tetap ikut bila user memilihnya, dan `createApp(false)`
mengeluarkan semua kunci privat + kredensial. Uji Stage 9 yang diminta §7.3
(backup dengan `privateSettings=true` lalu buktikan token tidak ada di file
hasil) kini punya penutup unit-test-nya; uji file hasil tetap dilakukan di
Stage 9.

**Temuan terbuka — jalur `createSource` (bukan celah ronde ini).**
`withPrivatePreferences` hanya mengenal dua nama kunci kredensial warisan
(`track_token_*`, `pref_mangasync_password_*`). Jalur `createSource` memakai
filter yang sama, jadi kunci kredensial preferensi sebuah source ekstensi
yang bernama lain tetap ikut diekspor bila `includePrivatePreferences=true`.
Ini batasan struktural yang sudah ada sebelum ronde ini — bukan kesalahan
ronde ini — dan logika backup source **tidak diubah** ronde ini. Temuan
terbuka untuk diuji di Stage 9: backup source dengan
`privateSettings=true`, lalu buktikan tidak ada kunci kredensial ekstensi di
file hasil; bila ada, putuskan di sana apakah pengecualian per-source atau
allowlist kunci yang boleh ikut backup.

### 8.4 Keputusan S7 per provider

Keputusan mengikuti §7.3 S7 (urutan preferensi: (a) public client PKCE-only
tanpa secret → (b) backend milik proyek → (c) jangan implementasikan flow
tulis sampai (a)/(b) tersedia). **Tidak ada backend milik proyek** (keputusan
owner masih terbuka, 00 §8 #5) — jadi opsi (b) tidak tersedia untuk provider
mana pun ronde ini.

| Provider | Keputusan S7 | Alasan / catatan |
|---|---|---|
| **TVmaze** | Tidak berlaku — tanpa kredensial | Tanpa auth, tanpa kunci (§8.1). |
| **TMDB** | (a) — kunci aplikasi milik BacaBareng, Bearer v4 | Bukan OAuth user untuk baca katalog; kunci level aplikasi disimpan di encrypted store, dikirim sebagai header `Authorization: Bearer` (S6). Fitur akun pengguna TMDB (list/favorit/rating) butuh sesi pengguna v4 + persetujuan eksplisit — di luar adapter katalog. |
| **MangaBaka sync** | (a) — public client, PKCE S256, tanpa secret | Docs resmi: klien publik autentikasi dengan `client_id` saja; PKCE S256 wajib; scope `library.read` + `openid` wajib. Tidak ada dynamic client registration — daftar manual. |
| **MAL** | (a) — public client, PKCE `plain`, tukar code client_id-only | MAL hanya mendukung PKCE `plain` (koreksi §7.2 — jangan "perbaiki" ke S256). `state` wajib. Dasar client_id-only — panduan auth resmi MAL, Step 6: *"(If your client doesn't have a client secret, `client_secret` will be an empty.)"* (Scheme 1, HTTP Basic) dan tabel parameter: `client_secret` *"REQUIRED, if your client has client secret"* (Scheme 2) — docs secara eksplisit memuat klien tanpa secret, jadi tukar code memakai Scheme 1 dengan secret kosong dan aplikasi **tidak pernah mengirim secret dari klien**. Secret 64 terbitan registrasi `apiconfig` tidak dimasukkan ke aplikasi dan tidak disimpan di encrypted store — owner menyimpannya di luar aplikasi, sebagai cadangan untuk backend kelak bila opsi (b) diputuskan. **Pemicu verifikasi:** perilaku live endpoint terhadap secret kosong belum teruji — adapter MAL (Agent 04) wajib menguji tukar code client_id-only DAN refresh token client_id-only terhadap endpoint resmi sebelum flow tulis MAL dirilis (panduan resmi: autentikasi klien saat refresh "completely the same as in the above Step 6"); bila server live menolaknya, MAL jatuh ke (c) sampai backend tersedia. Catatan: frasa 04 §2.1 butir 1 ("simpan Client ID + Client Secret") digantikan keputusan ini untuk sisi klien — hanya Client ID yang dipakai aplikasi. |
| **Kitsu** | (a) — pasangan default docs + authorization code flow | Pendaftaran aplikasi belum diimplementasikan Kitsu — tidak ada yang bisa didaftarkan (§8.6). **JANGAN password grant** (meminta password pengguna). Client ID Kitsu di repo adalah pasangan default publik per docs, bukan ID upstream Mihon (koreksi 04 §4.1) — yang tetap SEC-01 adalah secret-nya, yang di-defer. |
| **Shikimori** | (a) — public client, PKCE S256, tanpa secret; aplikasi OAuth BacaBareng sendiri | OAuth2 saja; `state` wajib (saat ini tidak ada — SEC-03); UA wajib berisi nama aplikasi OAuth terdaftar. |
| **Bangumi** | (a) — public client, PKCE S256, tanpa secret; aplikasi OAuth BacaBareng sendiri | OAuth2 Authorization Code; code 60 detik; token wajib header `Bearer` (v0 melarang query string); UA format spesifik (§8.6). |
| **AniList** | (c) — **jangan implementasikan flow tulis**; adapter baru DITAHAN | Tanpa PKCE menurut docs; implicit flow lama dilarang; dan ToS melarang pemakaian di layanan tracker pesaing (§7.4). Satu-satunya jalur adalah izin tertulis via `contact@anilist.co` oleh owner — sampai ada, (c) berlaku penuh. |

Tidak ada provider Stage 4 yang jatuh ke (b) — bila suatu hari backend milik
proyek diputuskan owner, keputusan ini dibuka lagi per provider.

### 8.5 Tenggat cursor MangaBaka 2026-12-26 — dampak: tidak ada untuk pengguna saat ini

Diverifikasi dari disk 2026-12-07 (bukan dari docs saja): repo memakai MangaBaka
**v1 saja** (`/v1/my/library/{id}`, `/v1/my/profile`, `/v1/series/search`,
`/v1/series/{id}` — `MangaBakaApi.kt:239,283`). Grep `cursor` /
`library/changes` / `/v2/my` atas `app/src/main`, `data/src/main`,
`domain/src/main`, `core/`: **0 hit relevan**. Aplikasi tidak pernah
memperoleh, menyimpan, atau memakai cursor `/v2/my/library/changes`.

- **Pengguna saat ini TIDAK terpengaruh.** Tidak ada cursor lama yang akan
  berhenti berfungsi untuk mereka; tidak ada tindakan darurat sebelum
  2026-12-26.
- Tenggat itu hanya memengaruhi adapter sync v2 yang **belum ada**: bila
  Stage 4 membangunnya (Agent 08/04), adapter itu wajib **bootstrap cursor
  baru dari nol** (poll pertama setelah Desember) — bukan memakai cursor
  terbitan sebelum akhir November 2026 (menjawab 400 setelah tenggat).
  Adapter v2 wajib bounded backoff + tidak retry 400 tanpa henti.
- R7 (04 §14) tetap berlaku sebagai risiko rencana Stage 4, bukan insiden
  pengguna saat ini.

### 8.6 Checklist owner

Dokumen `docs/feature-expansion/stage4-owner-checklist.md` (deliverable utama
ronde ini untuk koordinator) memuat daftar persis per provider: TMDB (akun +
API key v3/v4, pilih Bearer v4), MAL (`apiconfig`, non-commercial/hobbyist,
Client ID 32 — Secret 64 tidak masuk aplikasi, lihat §8.4; beri tahu MAL saat rilis), Shikimori
(`oauth/applications`, nama aplikasi untuk UA, token 1 hari), Bangumi
(daftar OAuth, format UA: ID developer + nama aplikasi + versi + homepage),
MangaBaka sync (akun + aplikasi OAuth/PAT, scope `library.read` + `openid`
wajib, PKCE S256, refresh 365 hari), Kitsu (tidak ada yang bisa didaftarkan),
AniList (DITAHAN — kontak `contact@anilist.co` oleh owner bila diputuskan),
dan analisis tenggat cursor §8.5. Tidak ada nilai secret di dokumen itu.

### 8.7 Yang masih terbuka setelah ronde ini (untuk koordinator)

1. **CI** — kompilasi Gradle penuh + Metro graph + seluruh suite test
   (termasuk 10 test baru) belum berjalan; CI adalah verifier (DECISIONS.md
   #20).
2. **Device** — `EncryptedCredentialStore` di Keystore nyata + migrasi/lifecycle
   token di perangkat belum diuji; dijadwalkan Stage 9/10.
3. **SEC-02 (migrasi token warisan)** — tetap High, tetap terbuka; diputuskan
   sebagai pekerjaan tersendiri (§8.2).
4. **SEC-03** — `state` + migrasi AniList implicit→code + MAL tetap `plain`
   adalah pekerjaan adapter (Agent 04), bukan gate ini; kontraknya sudah
   diputuskan di §7.3 S8 / §8.4.
5. **Keputusan owner yang masih dibutuhkan** — 00 §8 #2 (aplikasi OAuth
   BacaBareng sendiri), #3 (akun + API key TMDB), #5 (backend sync F07 — yang
   menentukan apakah opsi (b) S7 kelak tersedia), §7.9 #1 (izin AniList),
   #4 (monetisasi).
6. **Jalur `createSource` backup (§8.3)** — temuan terbuka: kunci kredensial
   preferensi source ekstensi dengan nama di luar dua prefiks warisan masih
   bisa ikut bila `include=true`; diuji di Stage 9, logika tidak diubah
   ronde ini.
