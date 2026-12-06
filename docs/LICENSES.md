# Lisensi — BacaBareng

Prinsip: **audit dulu, klaim kemudian** (skill `harimu-android-dev` §2 no. 8 —
cek lisensi sebelum menambah library).

**Versi di bawah ini terverifikasi dari `gradle/libs.versions.toml` di repo
(2026-12-06).** Kolom lisensi mengikuti lisensi yang diterbitkan tiap proyek;
otoritas runtime adalah layar lisensi di aplikasi (plugin AboutLibraries),
yang dihasilkan dari metadata dependensi. **Lisensi tiap dependensi belum
dicek satu per satu** — yang terverifikasi dari file adalah versinya; kolom
lisensi adalah klaim mengikuti lisensi yang diterbitkan proyek tersebut.
Bila ada dependensi berlisensi copyleft kuat (GPL/AGPL) ditemukan, wajib
dilaporkan ke owner sebelum dipakai — sampai Fase 1 ini **tidak ada**
dependensi GPL/AGPL yang teridentifikasi di katalog.

## 1. Lisensi proyek

| Proyek | Lisensi |
|---|---|
| **Mihon** (upstream, `mihonapp/mihon`) | Apache License 2.0 (terverifikasi dari `LICENSE`) |
| **Tachiyomi** (proyek pendahulu Mihon) | Apache License 2.0 |
| **BacaBareng** (rebrand/adaptasi ini) | Apache License 2.0 — dipertahankan dari upstream |

## 2. Dependensi utama (versi terverifikasi)

| Dependensi | Versi | Lisensi |
|---|---|---|
| Kotlin (gradle plugin) | 2.5.0 | Apache-2.0 |
| Android Gradle Plugin | 9.5.3 | Apache-2.0 |
| Jetpack Compose BOM | 2026.12.00 | Apache-2.0 |
| AndroidX (core, lifecycle, navigation3, paging, work, sqlite, preference) | lihat katalog | Apache-2.0 |
| Material (Material 3) | 1.14.0 | Apache-2.0 |
| Coil 3 (image loading) | 3.6.3 | Apache-2.0 |
| OkHttp / Okio | 5.5.1 / 3.18.2 | Apache-2.0 |
| Jsoup (HTML parser) | 1.24.1 | MIT |
| kotlinx-coroutines / datetime / serialization | 1.11.0 / 0.8.0 / 1.13.0 | Apache-2.0 |
| Apollo GraphQL | 5.2.0 | Apache-2.0 |
| SQLDelight (+ androidx driver) | 2.4.1 (+ 0.2.2) | Apache-2.0 |
| Metro (DI) / Injekt | 1.6.1 / 1.16.1 | Apache-2.0 |
| Room-adjacent: androidx-sqlite | 2.7.1 | Apache-2.0 |
| Firebase BOM / Crashlytics / Analytics | 35.2.0 / 3.0.8 | Apache-2.0 (tidak aktif di build lokal/CI — varian noop) |
| MaterialKolor | 5.0.1 | Apache-2.0 |
| moko-resources (i18n) | 0.26.4 | Apache-2.0 |
| AboutLibraries | 15.3.0 | Apache-2.0 |
| Conscrypt (TLS 1.3) | 2.10.0 | Apache-2.0 |
| libarchive (me.zhanghai) | 1.1.7 | Apache-2.0 |
| Shizuku (api + provider) | 13.1.5 | Apache-2.0 |
| RxJava | 1.3.8 | Apache-2.0 |
| LeakCanary | 2.14 | Apache-2.0 |
| Logcat (Square) | 0.4 | Apache-2.0 |
| JUnit Jupiter / Kotest / MockK (test) | 6.1.3 / 6.2.7 / 1.14.13 | EPL-2.0 / Apache-2.0 / Apache-2.0 |
| Spotless (format check) | 8.12.0 | Apache-2.0 |
| ktlint BOM (katalog; gate yang dipakai adalah Spotless) | 1.8.0 | MIT |
| PhotoView (fork chrisbanes) | 2.3.0 | Apache-2.0 |
| swipe (saket) | 1.3.0 | Apache-2.0 |
| Reorderable, Compose Grid, Material Motion, Rich Editor, Compose WebView | 3.1.0 / 2.9.0 / 2.0.1 / 1.2.1 / 0.33.6 | Apache-2.0 |
| markdown renderer (mikepenz) | 0.46.0 | Apache-2.0 |
| subsampling-scale-image-view (fork Mihon, `com.github.mihonapp`) | commit `72a0537151` | Apache-2.0 (fork upstream; dipertahankan sebagai dependensi eksternal) |
| DirectionalViewPager (`com.github.tachiyomiorg`) | 1.0.0 | Apache-2.0 |
| unifile (`com.github.mihon`) | commit `08f224c8f9` | Apache-2.0 |
| QuickJS (quickjs-java) | commit `547f5b1597` | Apache-2.0 |
| image-decoder / webgpuviewer (ca.mpreg) | 18 / 60 | Lihat layar lisensi aplikasi |
| string-similarity-kotlin | 0.1.0 | Apache-2.0 |
| xmlutil | 1.0.2 | Apache-2.0 |
| java-nat-sort | 1.1 | Lihat layar lisensi aplikasi |
| Tapmoc / Valkyrie (plugin) | 0.5.0 / 0.5.2 | Apache-2.0 |

## 3. Yang TIDAK ada di proyek ini

- Tidak ada API key / secret di dokumen ini.
- Tidak ada dependensi baru yang ditambahkan pada Fase 1 (rebrand bersih).
- Tidak ada dependensi GPL/AGPL yang teridentifikasi di katalog (`gradle/libs.versions.toml`).
- Telemetri Firebase tidak aktif di build lokal/CI; `google-services.json`
  milik proyek Firebase Mihon dihapus dari repo (lihat `docs/DECISIONS.md`
  butir 12).
