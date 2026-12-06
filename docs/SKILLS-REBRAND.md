# SKILLS-REBRAND — Pemindaian Skill untuk Rebrand BacaBareng

Tanggal: 2026-12-06 ~04:36 WIB. Koordinator pemindaian skill.
Tujuan: baca SELURUH skills di workspace yang relevan untuk rebrand BacaBareng
(fork Mihon → nama BacaBareng, package target `com.bacabareng.app`, v1.0.0,
strings default Bahasa Indonesia), SEBELUM kerja rebrand dimulai.

## 0. Yang dibaca dulu (sebelum pemindaian)

| Dokumen | Isi kunci yang dipakai |
|---|---|
| `~/workspace/BacaBareng/AGENTS.md` | Kotlin + Jetpack Compose, multi-modul Gradle; `./gradlew check` sebelum commit, jangan skip/disable; jangan sentuh `gradle/` kecuali diminta; 1 concern per commit, judul imperatif ≤72 karakter; jangan buka PR; jangan bicara atas nama user ke maintainer. |
| `~/workspace/yomiru/AGENTS.md` | Sama dengan di atas, judul "Komikino" (rebrand Mihon sebelumnya). |
| `~/workspace/yomiru/Docs/KOMIKINO-AUDIT.md` | Pola rebrand Mihon yang sama: namespace `eu.kanade.tachiyomi` → `com.komikino.app`, applicationId `app.mihon` → `com.komikino.app`, version 0.21.3/39 → 1.0.0/1, `app_name` di `i18n/.../base/strings.xml`, tema `Theme.Tachiyomi`, ikon adaptive `mipmap/ic_launcher.xml`, deep link `mihon://`/`tachiyomi://` → skema baru, hitungan `git grep`: `mihon` 2.993 kemunculan / 454 file, `eu.kanade.tachiyomi` 1.978 / 545 file. Pelajaran: JANGAN `rg --no-ignore` di repo ini (macet ±52 menit); pakai `git grep`. |

## 1. Angka — dipindai vs dibaca (terverifikasi dari disk)

### 1a. Ukuran koleksi (dihitung koordinator dengan `find` + `du`)

| Koleksi | SKILL.md di disk | Ukuran disk | File inventaris |
|---|---|---|---|
| `~/workspace/skills-all/` | **263.487** | **81 GB** | 79 (inventory.md/csv/json, maxdepth 3) |
| `~/workspace/mdskills/` | **1.655** | **1,2 GB** | 2 (`inventory.md`, `data/inventory.csv`) |
| **Total** | **265.142** | **~82 GB** | **81** |

Catatan: klaim lama "166.438 skill" (skills-all) dan "2.603 listing" (mdskills)
TIDAK diverifikasi ulang — angka di atas adalah hasil hitung file di disk,
bukan jumlah skill unik (satu skill bisa punya beberapa SKILL.md/duplikat).
`~/workspace/skills-all/learned/` berisi 1 entri; sebagian besar skill tersimpan
per situs di `learned/`.

### 1b. Pemindaian inventaris (judul saja, bukan baca penuh)

| Lapisan | Yang dipindai | Hasil |
|---|---|---|
| `skills-all/*/inventory.md` (37 file, subagent inventaris) | 3.599 baris | 63 baris cocok keyword, 71 hit keyword, **59 kandidat unik** |
| `mdskills/inventory.md` (koordinator, grep langsung) | 2.604 listing | ~40 baris cocok keyword (Mobile 54; UI UX Pro Max; Android Design Guidelines; Android Jetpack Compose; i18n-localization; Brand Guidelines; Theme Factory; Gradle MCP Server; Kotlin Spring Boot/Ktor rules) |
| `skills-all/*/data/inventory.csv` (31 file, subagent inventaris) | — | 16.861 baris cocok keyword (angka BARIS, bukan skill unik) |
| `skills-all/data/` top-level | `learn_log_W3.tsv` + `.lock` | 0 cocok keyword |

Hit keyword di `inventory.md` skills-all (case-insensitive): android 10,
kotlin 1, compose 4, jetpack **0**, gradle **0**, mihon **0**, tachiyomi **0**,
manga **0**, comic **0**, reader 6, rebrand **0**, branding **0**, brand 17,
logo **0**, icon 1, material-design **0**, ui-ux 4, mobile 16, localization 1,
i18n 1, indonesia 1, strings **0**, theme 6, color 1.

### 1c. Dibaca penuh (SKILL.md atau pengganti verbatim yang dibaca penuh)

4 subagent, 26 file dibaca penuh (satu file per skill yang ditugaskan):

| Kelompok | Ditugaskan | SKILL.md penuh | Pengganti dibaca penuh | SKILL.md tidak ada |
|---|---|---|---|---|
| Android/Kotlin/Compose/Gradle (mdskills) | 9 | 3 | 6 (`.cursorrules` ×2, README, README+CLAUDE.md, SOURCE-README ×2) | 1 dari 9 (gradle-mcp-server; SOURCE-README dibaca) |
| Branding/Logo/Icon/Theme/UI-UX (mdskills) | 9 | 8 | 1 (SOURCE-README brand-copywriter) | 1 dari 9 (brand-copywriter) |
| i18n/Lokalisasi/Mobile/Reader (mdskills) | 8 | 7 | 1 (SOURCE-SKILL.md mobile-security-coder) | 0 (semua ada, 6 di `.claude/skills/`) |
| Inventaris skills-all | — | 0 (hanya cek keberadaan) | — | — |
| **Total dibaca penuh** | **26** | **18 SKILL.md** | **8 pengganti** | — |

Spot-check koordinator (ukuran `wc -l`, keberadaan file, `diff`):
`android/SKILL.md` 950 baris ✓, `ui-ux-pro-max/SKILL.md` 386 ✓,
`i18n-localization/SKILL.md` 179 ✓,
`mobile-design/.claude/skills/mobile-design/SKILL.md` 284 ✓,
`theme-factory/.claude/skills/theme-factory/SKILL.md` 59 ✓,
`brand-guidelines` vs `brand-guidelines-anthropic` byte-identik ✓,
`brand-copywriter/SKILL.md` TIDAK ADA ✓,
`mobile-android-design/SKILL.md` ada di `ui-skills` dan `scult` ✓,
`rebranding/SKILL.md` ada di `openagentskill/learned/` ✓,
42 direktori `android__skills__*` di `6769skills/learned/` ✓,
`jetpack-compose-performance` + `migrate-xml-views-to-jetpack-compose` ADA ✓,
grep `mihon|tachiyomi` di semua `inventory.md` = **0 file / 0 baris** ✓,
grep `rebrand` di semua `inventory.md` = **0 baris** ✓.

## 2. Skill yang dibaca penuh — paling relevan (top 15)

Urutan = relevansi untuk rebrand BacaBareng (nama/ikon/tema/strings/Compose/Gradle).

| # | Skill | Path SKILL.md (relatif `~/workspace/`) | Ukuran | Isi kunci (1–3 baris) |
|---|---|---|---|---|
| 1 | android — Android Design Guidelines | `mdskills/learned/android/SKILL.md` | 950 baris / 33.769 B | **Acuan utama UI.** Material 3 aturan bernomor (R1.1–R10.10): dynamic color Android 12+ + fallback statis, larang hardcode hex — pakai peran warna `MaterialTheme.colorScheme`, wajib light+dark, palet brand dari seed via Material Theme Builder. Compose: `NavigationBar` 3–5 destinasi, `WindowSizeClass`, `enableEdgeToEdge()` + `Scaffold`/`WindowInsets`, tipografi 15 peran (sp, min 12sp body). A11y: `contentDescription` wajib, touch ≥48×48dp, kontras ≥4,5:1. |
| 2 | mobile-android-design — Design native Android UI with Material Design 3 + Jetpack Compose | `skills-all/ui-skills/learned/wshobson-mobile-android-design/SKILL.md` (juga `skills-all/scult/learned/mobile-android-design/SKILL.md`) | keberadaan terverifikasi, isi belum dibaca penuh | Kandidat paling relevan untuk UI/tema BacaBareng menurut inventaris (Material 3 + Compose). **Belum dibaca penuh — baca sebelum dipakai.** |
| 3 | ui-ux-pro-max | `mdskills/learned/ui-ux-pro-max/SKILL.md` | 386 baris / 14.398 B | Design guide web+mobile: 50+ style, 97 palet, 57 font pairing, 99 UX guideline; alur `--design-system` via `scripts/search.py`; stack `jetpack-compose` tersedia; kontras ≥4,5:1, touch ≥44×44px, "No emoji icons — Use SVG". Caveat: `scripts/search.py` TIDAK ada di disk. |
| 4 | mobile-design | `mdskills/learned/mobile-design/.claude/skills/mobile-design/SKILL.md` | 284 baris / 9.347 B | Touch-first, Android = Roboto, touch min 48dp, Material Icons; larang touch <44–48px dan gesture-only tanpa fallback; decision tree "Android only → Compose". Caveat: 6 file referensi wajib (`mobile-design-thinking.md`, `touch-psychology.md`, `platform-android.md`, dsb.) TIDAK ada di disk. |
| 5 | i18n-localization | `mdskills/learned/i18n-localization/SKILL.md` | 179 baris / 4.062 B | Prinsip lokalisasi: translation keys (bukan raw text), namespace per fitur, pluralization, format tanggal/angka per locale, RTL, ICU message format; fallback ke bahasa default; checklist rilis. Pendamping `scripts/i18n_checker.py` (404 baris). Caveat: contoh hanya React/Next.js/Python — **tidak ada contoh Android `strings.xml` / `stringResource` / `values-in/`**; perlu adaptasi. |
| 6 | mobile-security-coder | `mdskills/learned/mobile-security-coder/SOURCE-SKILL.md` (SKILL.md tidak ada; ini salinan verbatim upstream) | 190 baris / 13.825 B | WebView: URL allowlisting, JS nonaktif default, CSP, batas akses file; Android: Keystore, Network Security Config, permission, ProGuard/R8, validasi skema deep link, certificate pinning (butuh backup pin + rotasi); SQLite encryption, backup exclusion, screenshot protection. Prompt generik, tanpa contoh kode Kotlin. |
| 7 | cursor-android-jetpack-compose | `mdskills/learned/cursor-android-jetpack-compose/.cursorrules` (SKILL.md TIDAK ADA) | 90 baris / 2.693 B | Clean Architecture data/domain/presentation + Hilt, Flow, UDF ViewModel+UI State, state hoisting, `remember`/`derivedStateOf`, optimasi rekomposisi, `@Preview`, `LazyColumn`. Peringatan file: "adapt to existing project architecture" — **jangan paksa struktur foldernya ke multi-modul Mihon**. |
| 8 | android-remote-control-mcp | `mdskills/learned/android-remote-control-mcp/README.md` + `CLAUDE.md` (SKILL.md TIDAK ADA) | README 691 baris / 52.265 B; CLAUDE.md 666 baris / 41.846 B | CLAUDE.md §8 (Compose + Material 3): dark mode wajib, touch ≥48dp + ripple + `contentDescription`, state hoisting, composable kecil, `LazyColumn`, ViewModel `StateFlow`. §7 Kotlin+Ktor, §9 testing (JUnit 5 + MockK + Turbine, "tests must always pass"). Berguna sebagai pola, bukan panduan rebrand. |
| 9 | theme-factory | `mdskills/learned/theme-factory/.claude/skills/theme-factory/SKILL.md` | 59 baris / 3.124 B | 10 tema preset (Ocean Depths, Sunset Boulevard, … **Midnight Galaxy** — paling dekat dengan tema malam-membaca). Caveat: `themes/` (detail hex/font) dan `theme-showcase.pdf` TIDAK ada di disk — hanya nama tema, tanpa spesifikasi warna. |
| 10 | ui-ux-designer | `mdskills/learned/ui-ux-designer/SKILL.md` | 209 baris / 9.561 B | Design system, tokenisasi, atomic design, multi-theme + dark mode, Material Design untuk mobile native. Konseptual; `resources/implementation-playbook.md` yang dirujuk TIDAK ada di disk. |
| 11 | mobile-developer | `mdskills/learned/mobile-developer/.claude/skills/mobile-developer/SKILL.md` | 205 baris / 8.732 B | Lintas-platform generik (RN/Flutter/iOS/Android): MVVM/MVI, Hilt, Room, offline-first, CI/CD (Bitrise/GitHub Actions/Codemagic), Fastlane, OWASP MASVS. Playbook rujukan TIDAK ada di disk. |
| 12 | brand-guidelines (Anthropic) | `mdskills/learned/brand-guidelines/.claude/skills/brand-guidelines/SKILL.md` | 73 baris / 2.235 B | **Bukan brand generik — brand Anthropic** (`#141413`/`#faf9f5`/`#d97757`, Poppins/Lora). Hanya layak sebagai contoh STRUKTUR panduan brand; warna/font-nya jangan dipakai. Duplikat byte-identik: `brand-guidelines-anthropic` dan `brand-guidelines-community` (3 nama = 1 isi). |
| 13 | brand-style (Screenpipe) | `mdskills/learned/brand-style/.claude/skills/brand-style/SKILL.md` | 259 baris / 5.051 B | Brand Screenpipe ("Black & White Geometric Minimalism", NO COLOR, radius 0, Space Grotesk/Crimson Text/IBM Plex Mono). Format panduannya lengkap dan bisa ditiru; identitasnya jangan disalin. |
| 14 | cursor-kotlin-springboot-best-practices | `mdskills/learned/cursor-kotlin-springboot-best-practices/.cursorrules` (SKILL.md TIDAK ADA) | 97 baris / 7.136 B | Idiom Kotlin yang berlaku di BacaBareng: `val` default, hindari `!!`, data class, `when`, extension function, scope function, sealed class `Result<out T>`, DI constructor. Konteks Spring Boot/JPA tidak berlaku. |
| 15 | gradle-mcp-server | `mdskills/learned/gradle-mcp-server/SOURCE-README.md` (SKILL.md TIDAK ADA) | 167 baris / 9.822 B | MCP server (JDK 17+, Gradle Tooling API): `get_gradle_project_info`, `execute_gradle_task`, `run_gradle_tests` — alat bantu query/eksekusi build multi-modul. **Peringatan: deprecated upstream** ("no longer maintained, use rnett/gradle-mcp"). |

## 3. Skill yang dibaca penuh — sisanya (relevansi rendah/nol, dicatat jujur)

| Skill | Path | Ukuran | Penilaian |
|---|---|---|---|
| frontend-mobile-development-component-scaffold | `mdskills/learned/frontend-mobile-development-component-scaffold/.claude/skills/frontend-mobile-development-component-scaffold/SKILL.md` | 403 baris / 11.568 B | React/React Native + TypeScript saja; hanya disiplin scaffolding (props bertipe, test, a11y) yang bisa ditransfer. |
| frontend-mobile-security-xss-scan | `mdskills/learned/frontend-mobile-security-xss-scan/.claude/skills/frontend-mobile-security-xss-scan/SKILL.md` | 322 baris / 9.243 B | Pola XSS web (innerHTML/DOMPurify); relevan hanya sebagai prinsip sanitasi + validasi URL untuk konten HTML/WebView. |
| mobile-mcp | `mdskills/learned/mobile-mcp/README.md` (SKILL.md TIDAK ADA) | 634 baris / 25.615 B | MCP otomasi device via adb (`mobile_launch_app`, `mobile_install_app`, screenshot, logcat) — alat UJI runtime di emulator/device, bukan coding/rebrand. |
| mobile-games | `mdskills/learned/mobile-games/.claude/skills/mobile-games/SKILL.md` | 108 baris / 2.282 B | Prinsip game generik; yang bisa dipinjam hanya touch 44×44, hemat baterai, syarat Play Store (target API, 64-bit, App Bundle). |
| screen-reader-testing | `mdskills/learned/screen-reader-testing/.claude/skills/screen-reader-testing/SKILL.md` | 33 baris / 1.110 B | Stub web (VoiceOver/NVDA/JAWS); playbook rujukan TIDAK ada; **tidak ada TalkBack Android / Compose semantics**. |
| auto-mobile | `mdskills/learned/auto-mobile/.claude/skills/auto-mobile/SKILL.md` | 41 baris / 2.049 B | Hanya README proyek Zillow AutoMobile (otomasi UI test Android) — dokumen `docs/` yang dirujuk TIDAK ada di disk. |
| decompose-mcp | `mdskills/learned/decompose-mcp/.claude/skills/decompose-mcp/SKILL.md` | 132 baris / 6.169 B | Klasifikasi teks (authority/risk/attention) — **relevansi nol** untuk rebrand. |
| cursor-kotlin-ktor-development | `mdskills/learned/cursor-kotlin-ktor-development/SOURCE-README.md` (SKILL.md TIDAK ADA) | 367 baris / 51.862 B | **Bukan aturan Ktor sama sekali** — README repo induk awesome-cursorrules; kata "Ktor" muncul 1× (satu baris link). Jangan dijadikan acuan. |
| claude-speed-reader | `mdskills/learned/claude-speed-reader/.claude/skills/claude-speed-reader/SKILL.md` | 22 baris / 746 B | Speed-reading respons Claude (RSVP/Spritz) — **tidak relevan** meski namanya mengandung "reader". |
| brand-copywriter | `mdskills/learned/brand-copywriter/` — **SKILL.md TIDAK ADA** (hanya INFO + SOURCE-README + CLI-OUTPUT timeout) | SOURCE-README 108 baris / 4.664 B | Copywriting AIDA/PAS/BAB — relevan untuk tagline, bukan logo/ikon/warna; SKILL.md aslinya tidak tersedia. |

## 4. Hanya diinventarisasi judulnya (belum dibaca penuh)

Kandidat dari `inventory.md` skills-all (59 unik) + `inventory.csv` (lapisan kedua).
Status keberadaan `SKILL.md` dicek per direktori (bukan dibaca). Yang paling bernilai
— **baca penuh sebelum dipakai di rebrand**:

- **Repo resmi `android/skills` — 42 skill, 42/42 ADA** di
  `skills-all/6769skills/learned/android__skills__<nama>/SKILL.md`, antara lain:
  `jetpack-compose-performance`, `migrate-xml-views-to-jetpack-compose`,
  `navigation-3`, `edge-to-edge`, `agp-9-upgrade`, `anr-audit-and-fix`,
  `r8-analyzer`, `testing-setup`, `adaptive`, `glance-canonical-layouts`,
  `media3-cast-integration`, `play-billing-library-version-upgrade`,
  `leanback-to-compose-tv-migration`, `android-cli`, `camerax`,
  `glance-appwidget-updates-and-memory`, `wear-compose-m3`, `wear-widgets`.
- **JetBrains (6769skills):** `gradle-kotlin-dsl-doctor`,
  `kotlin-tooling-agp9-migration`, `kotlin-tooling-java-to-kotlin`,
  `compose-ui-control`, `compose-ui-test-server`,
  `java-kotlin-migration-assistant` — semua ADA.
- **affaan-m (6769skills):** `android-clean-architecture`,
  `compose-multiplatform-patterns`, `kotlin-patterns`, `kotlin-testing`,
  `kotlin-coroutines-flows`, `kotlin-ktor-patterns` — semua ADA.
- **agentskillsforall:** `android-skills__edge-to-edge`,
  `android-skills__migrate-xml-views-to-jetpack-compose`,
  `android-skills__navigation-3`,
  `albermonte-android-skills__material-3-expressive`,
  `anhvt52-jetpack-compose-skills__modern-jetpack-compose`,
  `…__gradle-patterns`, `…__jetpack-compose` — semua ADA.
- **scult:** `android-clean-architecture`, `android-native-dev`,
  `kotlin-patterns`, `kotlin-testing`, `kotlin-specialist`,
  `argent-android-emulator-setup` — semua ADA.
- **Lainnya (ADA):** `kotlin-coroutines-expert` + `android-cicd` (aitmpl),
  `claude-android-skill` (aistorehub), `mobile-android-design` (ui-skills/scult, §2 no. 2),
  `rebranding` (openagentskill — generik, ditemukan lewat `learned/`, tidak tercantum di inventory),
  `the-brand-kit-reader` (intempt — "Read a live site into a working brand kit"),
  `app-icon-generator` (agent-skills-app, berorientasi Apple),
  `make-logo` + `design-playful-app-icons` (ui-skills, generik),
  `theme-factory` ×3 varian + `theme-gen` + `color-palettes` (agent-skills-app),
  `compose-gen`, `ui-ux-expert`, `senior-mobile` (agent-skills-app),
  `jina-reader`, `wechat-article-reader` (reader = artikel, false positive),
  `manim-composer`, `first-principles-decomposer`, `wp-block-themes`
  (cocok karena substring "compose"/"theme", bukan Compose/tema Android).
- **npx-manual — 21 skill reverse-engineering/keamanan Android, semua ADA**
  (`android-reverse-engineering`, `mobile-reverse`, `mobile-pentest`,
  `testing-mobile-applications`, `apktool`, `jadx`, `rev-frida`,
  `bypassing-mobile-pinning`, `offensive-mobile`, …) — relevan untuk audit
  keamanan/pengujian, bukan untuk rebrand identitas.
- **intempt — 14 skill Brand Designer (video/marketing), semua ADA**
  (`the-activation-reel`, `the-ai-influencer`, `the-angle-vault`,
  `the-character-director`, `the-brand-kit-reader`, …) — branding video,
  bukan rebrand aplikasi.
- **Manga/komik — semua ADA `SKILL.md`, tapi generator gaya manga, BUKAN reader:**
  `blender-skills/learned/manga-style/`, `blender-skills/learned/comic-book-style/`,
  `skillsllm/learned/ache-life-to-comic-skill/`,
  `skills-hub-ai/learned/scenario-labs-skills-scenario-comic-creator/`,
  `skills-pub/learned/crawlora-org-crawlora-skills-anime-manga-research/`,
  `openclaw-easy/learned/baoyu-comic/`,
  `openclaw-easy/learned/comic-manga-generator-cellcog/`.

### Hanya judul, TANPA SKILL.md di disk (5)

| Kandidat | Situs | Keadaan |
|---|---|---|
| `theme-factory` (skillcreatorai) | agent-skills-app | Direktori tidak ada (baris inventory berstatus `fail`) |
| `brand-discovery` (affaan-m) | openagentskill | Tidak ada di `learned/` |
| `Anthropic Brand Guidelines` | openagentskill | Tidak ada di `learned/` (skill `brand-guidelines` lain ada, beda skill) |
| `rea` | skillsmd-dev | Dir ada, hanya AGENTS.md/README/dll — tanpa SKILL.md |
| `ui-ux-pro-max-skill` | skillsmd-dev | Dir ada (README multibahasa), tanpa SKILL.md |

Belum terverifikasi: direktori `affaan-m-everything-claude-code-kotlin-patterns`
dan `…-kotlin-testing` di `skillvault-md/learned/` terlihat ada lewat `ls`,
tapi `SKILL.md`-nya belum dicek `test -f`.

## 5. Gap — skill yang TIDAK ADA untuk rebrand ini

Terverifikasi dengan grep di semua `inventory.md` (0 hit) dan sebagian di CSV:

1. **Mihon / Tachiyomi: TIDAK ADA.** 0 hit di semua 37 `inventory.md` skills-all +
   `mdskills/inventory.md`, dan 0 di 31 `data/inventory.csv` (16.861 baris cocok
   keyword lain, nol untuk mihon/tachiyomi).
2. **Rebrand aplikasi: TIDAK ADA.** Kata `rebrand` = 0 baris di semua `inventory.md`;
   di CSV 49 baris `rebrand*` mayoritas `rebrandly` (URL shortener MCP, bukan rebrand).
   Satu-satunya `rebranding` (openagentskill) bersifat generik dan tidak tercantum di inventory.
3. **Logo/ikon launcher Android: TIDAK ADA.** Tidak ada skill adaptive icon /
   foreground-background / mipmap. Yang ada hanya generik (`app-icon-generator`
   berorientasi Apple, `make-logo`, `design-playful-app-icons`) dan aturan ikon umum
   di ui-ux-pro-max ("Use SVG icons", 24×24 konsisten).
4. **Gradle / Jetpack / Material Design di inventory.md: 0 hit.** Baru muncul di
   lapisan CSV (jetpack 154, gradle 97, material-design 30 baris) — artinya
   inventarisasi judul saja tidak menemukan mereka; harus lewat CSV/`learned/`.
5. **i18n Bahasa Indonesia / strings Android: TIDAK ADA.** `indonesia` = 1 hit
   inventory (bukan skill ID), `strings` = 0 hit. `i18n-localization` ada tapi
   contohnya React/Python, tanpa `strings.xml`/`values-in/`.
6. **Skill brand generik untuk BacaBareng: TIDAK ADA.** Yang ada hanya brand orang
   lain (Anthropic ×3 nama = 1 isi; Screenpipe) — hanya template struktur.
7. **File pendukung hilang (pola umum):** banyak SKILL.md merujuk `scripts/`,
   `resources/`, `themes/`, atau playbook yang TIDAK ikut tersalin — hanya
   SKILL.md + INFO.md yang ada (ui-ux-pro-max, mobile-design, ui-ux-designer,
   theme-factory, mobile-developer, screen-reader-testing, auto-mobile).
   Alur yang bergantung pada file itu tidak bisa dijalankan dari disk ini.
8. **Tidak ada skill Android build/CI yang dibaca penuh.** Yang ada di inventaris
   (`android-cicd`, `argent-android-emulator-setup`, `agp-9-upgrade`,
   `gradle-kotlin-dsl-doctor`, `gradle-patterns`) baru dicek keberadaannya,
   belum dibaca penuh. Perintah verifikasi repo tetap menurut AGENTS.md:
   `./gradlew check` (gate Spotless upstream, bukan ktlint).

## 6. Rekomendasi pemakaian untuk rebrand

1. Acuan utama UI/tema/aksesibilitas: `mdskills/learned/android/SKILL.md`
   (Material 3, Compose, seed warna, kontras, touch target).
2. Acuan UI/tema kedua (baca penuh dulu):
   `skills-all/ui-skills/learned/wshobson-mobile-android-design/SKILL.md`
   + 42 skill resmi `android/skills` di `skills-all/6769skills/learned/android__skills__*`
   (khususnya `jetpack-compose-performance`, `migrate-xml-views-to-jetpack-compose`,
   `edge-to-edge`, `navigation-3`, `r8-analyzer`).
3. Acuan Compose/arsitektur/testing:
   `cursor-android-jetpack-compose/.cursorrules` + `android-remote-control-mcp/CLAUDE.md` §7–9
   (jangan paksa struktur foldernya ke multi-modul Mihon).
4. Acuan strings/lokalisasi: `mdskills/learned/i18n-localization/SKILL.md`
   (prinsip key/plural/RTL/fallback) — adaptasi manual ke `strings.xml` /
   `values-in/`; pola KOMIKINO: Bahasa Indonesia base, Inggris ke `en/`.
5. Acuan keamanan WebView/deep link: `mobile-security-coder/SOURCE-SKILL.md`.
6. Acuan Gradle: baca penuh `gradle-kotlin-dsl-doctor` / `gradle-patterns`
   (6769skills/agentskillsforall) sebelum menyentuh build; ingat AGENTS.md:
   jangan sentuh `gradle/` kecuali diminta.
7. Logo/ikon launcher, tema malam-membaca, dan nama/tagline TIDAK ter-cover
   skill mana pun — kerjakan dari audit KOMIKINO (§0) + `android/SKILL.md`,
   bukan dari skill brand orang lain. Abaikan `cursor-kotlin-ktor-development`
   (kosong), `decompose-mcp` dan `claude-speed-reader` (di luar domain).
8. Pola lokasi file: SKILL.md sering BUKAN di root `learned/<nama>/`, melainkan
   di `learned/<nama>/.claude/skills/<nama>/SKILL.md` (6 dari 8 skill kelompok
   i18n; 5 dari 9 kelompok branding) — pencarian yang hanya cek root akan
   salah menyimpulkan "tidak ada".

## 7. Batasan laporan ini

- Tidak ada kode BacaBareng yang diedit, tidak ada commit/push, tidak ada
  download skill baru (koleksi beku, sesuai perintah).
- "Dibaca penuh" = file dibuka dan isinya dibaca oleh subagent pemindai;
  koordinator memverifikasi ukuran/keberadaan 5 teratas + keberadaan kunci
  lewat `wc`/`ls`/`diff`/`grep` dari disk. Skill di §4 hanya dicek
  keberadaan `SKILL.md`-nya, isinya belum dibaca — jangan dikutip sebagai
  "dibaca".
- Angka CSV (16.861 baris) adalah hitungan subagent inventaris atas baris
  cocok, bukan jumlah skill unik; klaim "166.438 skill" tidak diverifikasi ulang.
