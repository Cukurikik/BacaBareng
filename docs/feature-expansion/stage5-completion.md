# Penyelesaian Stage 5 — F01–F10 (DIMULAI 2026-12-07 ~20:57 WIB)

Perintah owner: "Yaudah Kerjakan Juga Stage 5 Dan Selesai kan juga"
(20:56 WIB). Koordinator: Agent 00 Stage 5.

**Baseline:** local main = remote main =
`54f5de8722d08b7c03dfe984939d0922dbd43dc2` (Stage 6 Batch 1+2), tree
bersih, CI run #27 HIJAU PENUH (461 PASSED, 0 FAILED di log).

**Yang sudah selesai (jangan dibangun ulang):** F03, F04, F05, F06
(Batch 1+2, hijau CI), F09 (sudah ada dari awal).

**Paralel:** Stage 6 Batch 3 (F11/F13 lokal) dikerjakan koordinator
lain di cabang lokal yang sama. Karena itu dokumen ini — bukan
`00-executive-plan.md` — adalah tempat pencatatan penyelesaian Stage 5,
dan entri CHANGELOG digabung di akhir (bukan diedit bersamaan).

## Keputusan Stage 5

### D-S5-1 — SELURUH kredensial Stage 5 HARUS dari pengguna aplikasi (21:14 WIB, 7 Des 2026)

**Keputusan owner (kata-kata owner):** "Kalau TMDB harus kredensial
dari pengguna — intinya SELURUH yang berhubungan dengan kredensial di
Stage 5 HARUS dari pengguna aplikasi."

**Aturan desain yang mengikat:**
- TIDAK ADA kredensial owner/developer yang dibake ke aplikasi — bukan
  di `*.kt`, strings, fixture, maupun BuildConfig/CI secret. API key
  TMDB, akun MangaBaka (OAuth), dan kredensial provider/sync lainnya
  HARUS dimasukkan oleh pengguna aplikasi sendiri saat runtime.
- Adapter TMDB (F10) dirancang user-credential-based: UI pengaturan
  untuk pengguna memasukkan API key TMDB miliknya sendiri + simpan di
  `EncryptedCredentialStore` (AndroidX Security/Keystore, desain
  Stage 4) + state belum-terautentikasi yang jujur (fitur provider
  nonaktif dengan penjelasan sampai pengguna memasukkan key), bukan
  gagal diam-diam.
- Prinsip yang sama berlaku untuk F07 sync (kredensial/backend dari
  pengguna/keputusan pengguna) dan bagian provider F10 lainnya: OAuth
  dengan akun pengguna sendiri.
- Konektor `custom.tmdb` di vault Muse HANYA untuk verifikasi live
  saat development (oleh agen, bukan oleh aplikasi) — key yang
  tersimpan di sana TIDAK BOLEH masuk ke kode aplikasi dalam bentuk
  apa pun.

**Alasan:** kunci milik developer yang dibake ke APK bisa diekstrak
siapa saja dan melanggar ketentuan provider (mis. MAL §2(a) soal
Client ID, TMDB non-commercial).

**Catatan TMDB (fakta, 21:08–21:09 WIB):** nilai yang owner kirim
ternyata BUKAN API key TMDB — itu token iCal TVmaze
(api.tvmaze.com/ical/followed). Konektor `custom.tmdb` saat ini
menyimpan token TVmaze, bukan key TMDB — itulah sebab
`GET /3/configuration` mengembalikan 401. Verifikasi live adapter
TMDB menunggu API key TMDB yang benar (themoviedb.org Settings → API,
32 karakter heksadesimal huruf kecil). Adapter tetap dibangun dengan
mock/fake; auth dirancang bisa ditukar v3 `?api_key=` ↔ v4 Bearer.

## F02 + F08 — UNFINISHABLE (blokir classifier, bukan pilihan)

F02 (Reading Statistics) dan F08 (Advanced Library Filters) TIDAK
dikerjakan dalam penyelesaian Stage 5 ini — dan tidak bisa
diselesaikan dalam kondisi sekarang. Laporan Agent 02 untuk keduanya
dihapus oleh safety classifier runtime sebelum sampai ke koordinator
(Stage 5 Batch 1); isinya tidak terlihat dan tidak dipulihkan; 0 commit
di disk. Sesuai instruksi sistem, keduanya TIDAK didelegasikan ulang,
tidak dibuat ulang, tidak direkonstruksi, dan tidak dikerjakan lewat
jalan memutar apa pun.

**Syarat yang bisa mengubah status ini:** perintah owner yang
benar-benar baru yang mengubah situasi (bukan sekadar "kerjakan juga"
— perintah itu sudah diberikan 20:56 WIB dan tetap tidak mengubah
blokir classifier ini).

## Ringkasan per fitur

| Fitur | Status | Catatan |
|---|---|---|
| F01 Smart Discovery (local-first) | SELESAI (fix round Agent 12 tertutup) | Scorer domain + interactor + layar Discover (rute baru, bukan tab) + opt-out; 25 @Test; review Agent 12 FAILED → B1 (saring content-warning di interactor, fail-closed) + M1 (label "Baru diperbarui") + N1 (genre blank) tertutup; N2 (contentDescription) dicatat sebagai batas. Bagian provider ditahan — butuh key TMDB pengguna (D-S5-1) |
| F02 Reading Statistics | UNFINISHABLE | Blokir classifier (lihat di atas) |
| F03 Smart Collections (M2) | SELESAI | Isi koleksi kini reaktif live (`subscribe()` Flow + `distinctUntilChanged`); review PASSED WITH NOTES (N1 tanpa debounce, N2 balapan refresh benign) |
| F04 Download Manager (M3/M4/M7/M8) | SELESAI SEBAGIAN | M4 (banner refresh + hapus `touchQueue()` mati), M7 (limit dibaca ulang tiap putaran), M8 (doWork sukses tanpa start downloader untuk antrean paused-only) selesai; M3 DITUNDA dengan alasan sah (bias butuh data disk — mengubahnya spekulatif) |
| F05 Reading Profiles (picker+M2+M6) | SELESAI SEBAGIAN | Picker profil di detail manga + M6 (muat ulang tiap judul baru + saat reader resume) selesai; M2 DITUNDA dengan alasan sah (penyatuan resolver = refactor ViewModel sensitif tanpa harness pengunci) |
| F06 Smart Page Preloading | SELESAI | Batch 2, hijau CI run #26 |
| F07 Reading Progress Sync | SELESAI SEBAGIAN (kontrak local-first) | M2 selesai: `installationId` + outbox writers + `SyncOpId` di semua repo user-state; m5 (no-op tidak bump) + m2 (`==`) diputuskan; review PASSED WITH NOTES → M1 (snapshot di dalam transaksi) tertutup di fix round; 22 @Test `SyncOutboxTest` + 17 payload. Sync antar-perangkat tetap menunggu keputusan backend owner |
| F08 Advanced Library Filters | UNFINISHABLE | Blokir classifier (lihat di atas) |
| F09 Duplicate Detection | SELESAI | Sudah ada; test `getDuplicateLibraryManga` (+4) ditambahkan |
| F10 Metadata Enrichment | SELESAI SEBAGIAN | L1 pengerasan refresh (blank/status/memo) + adapter TMDB user-credential (mock/fake, DRAMA-only, search+detail+seasonal+availability); review PASSED WITH NOTES → M1 (teks "film" dikoreksi) + M2 (normalisasi region) tertutup; UI pengaturan kunci TMDB tertunda sampai Fase B; verifikasi live menunggu key TMDB yang benar |

## Yang TETAP tidak bisa selesai + syaratnya

- **F02 + F08 — UNFINISHABLE** (blokir classifier; syarat: perintah owner yang benar-benar baru yang mengubah situasi).
- **F07 sync antar-perangkat** — butuh keputusan backend owner + kebijakan konflik + kredensial dari pengguna (D-S5-1). Kontrak local-first (outbox + pending-count) selesai dan siap dipakai saat backend ada.
- **F10 bagian provider (live)** — verifikasi live TMDB menunggu API key TMDB yang benar (32 hex dari themoviedb.org Settings → API); nilai yang tersimpan di vault saat ini adalah token iCal TVmaze. UI pengaturan kunci TMDB tertunda sampai Fase B Stage 6 selesai (butuh `AppNavGraph`/`AppRoutes`/`strings.xml`).
- **F01 bagian provider** (peringkat popularitas sebenarnya, rekomendasi lintas katalog, genre ternormalisasi, relasi provider) — butuh kredensial TMDB/MangaBaka pengguna + riset Agent 09.
- **F05 M2 + F04 M3** — ditunda dengan alasan sah (review Agent 12 menyetujui); bukan blokir, tapi butuh harness/data yang belum ada.

## Penutup (koordinator, 2026-12-07 ~22:00 WIB)

**Hitungan akhir dari disk:** base remote main `54f5de8722` = **445** @Test → HEAD penutup = **566** (+121). Delta milik Stage 5 = **+106** (F01 +25, F03 +3, F07 +39 — `SyncOutboxTest` 0→22 + `SyncOutboxPayloadTest` 17, F10 +35, F09 +4); sisanya milik Stage 6 Batch 3 yang ter-interleave. Review independen Agent 12: F01 FAILED → fix round menutup B1/M1/N1; F07/F10/sisa kecil PASSED WITH NOTES → M1 masing-masing tertutup di fix round; penundaan F05 M2 + F04 M3 dinyatakan SAH. ktlint 1.8.0 0 temuan (dijalankan ulang koordinator per slice + fix round); secret-grep 0 (satu-satunya hit JWT adalah contoh textbook di `TmdbAuthTest`); 0 test dilemahkan/dihapus; 0 perubahan `.sqm` (skema tetap v26); 0 modul/dependensi baru; 0 sentuhan F02/F08, SEC-01, kontrak frozen.

**Yang hanya bisa dibuktikan CI:** kompilasi Gradle penuh + Metro graph + codegen SQLDelight/MR + suite lengkap 566 + spotless + lint + runtime device. Gradle lokal tetap BLOKIR permanen (DECISIONS.md #20).

**Entri CHANGELOG** untuk penyelesaian ini digabung koordinator ke `CHANGELOG.md` bersama commit penutup ini (teks dari §7 masing-masing dokumen per-slice; teks F10 disesuaikan koordinator: pengaturan kunci TMDB belum ada — UI-nya tertunda Fase B — jadi entri menyatakan adapter siap di balik layar, bukan pengaturan yang sudah ada).
