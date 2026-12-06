<div align="center">

<a href="https://github.com/Cukurikik/BacaBareng">
    <img src="./.github/assets/logo.png" alt="Logo BacaBareng" title="Logo BacaBareng" width="80"/>
</a>

# BacaBareng

### Pembaca komik lengkap
Baca manga, webtoon, dan komik dengan lebih mudah di perangkat Android.

[![CI](https://img.shields.io/github/actions/workflow/status/Cukurikik/BacaBareng/build.yml?labelColor=27303D)](https://github.com/Cukurikik/BacaBareng/actions/workflows/build.yml)
[![License: Apache-2.0](https://img.shields.io/github/license/Cukurikik/BacaBareng?labelColor=27303D&color=0877d2)](/LICENSE)

## Unduh

*Membutuhkan Android 8.0 atau lebih baru.*

Rilis APK tersedia di halaman [Releases](https://github.com/Cukurikik/BacaBareng/releases)
(setelah rilis pertama diterbitkan).

## Fitur

<div align="left">

* Baca konten lokal.
* Pembaca yang bisa dikonfigurasi dengan banyak mode tampilan, arah baca, dan pengaturan lain.
* Dukungan pelacak: [MangaBaka](https://mangabaka.org), [MyAnimeList](https://myanimelist.net/), [AniList](https://anilist.co/), [Kitsu](https://kitsu.app/), [MangaUpdates](https://mangaupdates.com), [Shikimori](https://shikimori.one), [Bangumi](https://bgm.tv/), dan [Hikka](https://hikka.io/).
* Kategori untuk mengatur perpustakaan.
* Tema terang dan gelap, termasuk tema khas BacaBareng **"malam membaca"** (indigo/violet).
* Jadwal pembaruan perpustakaan untuk bab baru.
* Buat cadangan secara lokal untuk dibaca offline atau ke layanan cloud yang diinginkan.
* Dan masih banyak lagi...

</div>

## Tentang BacaBareng

**BacaBareng** adalah aplikasi baca komik untuk Android berbahasa Indonesia.
Aplikasi ini adalah hasil rebrand dan adaptasi dari proyek sumber terbuka
**Mihon** ([mihonapp/mihon](https://github.com/mihonapp/mihon)),
penerus **Tachiyomi** — **bukan** karya dari nol. Lisensi Apache-2.0 upstream
dipertahankan penuh, beserta atribusi Mihon dan Tachiyomi.

Yang berubah dari upstream pada versi 1.0.0: nama aplikasi dan package
(`com.bacabareng.app`), ikon dan tema "malam membaca" (indigo/violet), string UI
default Bahasa Indonesia (Inggris sebagai terjemahan), tautan dan kanal
dukungan yang mengarah ke repo ini. Logika reader, tracker, dan struktur data
upstream tidak diubah pada fase ini.

## Build dari sumber

Persyaratan: JDK 21, Android SDK (compileSdk 37, minSdk 26, targetSdk 36),
Gradle 9.9.3 (lewat wrapper).

```sh
./gradlew spotlessCheck
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Perintah verifikasi penuh sebelum commit (sesuai `AGENTS.md`):

```sh
./gradlew check
```

Build rilis tidak menandatangani APK kecuali keystore disiapkan (lihat
`app/build.gradle.kts` — `keystore.properties` di root repo, tidak pernah
di-commit — atau variabel lingkungan `BACABARENG_GITHUB_RELEASE` + kredensial
keystore untuk CI). Telemetri Firebase **tidak** disertakan pada build lokal
dan CI (build varian noop); file `google-services.json` milik upstream
sengaja **tidak** dibawa ke repo ini.

## Bahasa

String UI default **Bahasa Indonesia** (`i18n/src/commonMain/moko-resources/base/`),
dengan terjemahan Inggris di `en/`. Terjemahan bahasa lain dikelola lewat
Weblate (menyusul — lihat `docs/DECISIONS.md`).

## Berkontribusi

Lihat [CONTRIBUTING.md](CONTRIBUTING.md). Sebelum melaporkan masalah, periksa
dulu [issues](https://github.com/Cukurikik/BacaBareng/issues) yang sudah ada.

## Atribusi & Lisensi

BacaBareng dilisensikan di bawah **Apache License 2.0**. Lihat file `LICENSE`.

Proyek ini berdiri di atas karya:

- **Mihon** — [mihonapp/mihon](https://github.com/mihonapp/mihon) — Apache-2.0
- **Tachiyomi** — proyek pendahulu Mihon — Apache-2.0

Hak cipta atas kode upstream tetap milik para kontributor Mihon/Tachiyomi.
Daftar lisensi dependensi ada di `docs/LICENSES.md`, dan keputusan-keputusan
proyek dicatat di `docs/DECISIONS.md`.
