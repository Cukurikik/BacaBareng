# SKILLS-DESIGN — Pemindaian Skill Design untuk BacaBareng / Stitch

Tanggal: 2026-12-06 ~05:00 WIB. Koordinator pemindaian skill design.
Tujuan: baca SELURUH skills DESIGN di workspace yang relevan untuk desain
BacaBareng via Google Stitch, SEBELUM generate Stitch dimulai.
Tidak ada kode BacaBareng diedit, tidak ada generate Stitch, tidak ada
commit/push, tidak ada download skill baru — koleksi beku, hanya baca di disk.

## 0. Yang dibaca dulu (sebelum pemindaian)

| Dokumen | Ukuran | Isi kunci |
|---|---|---|
| `~/workspace/custom-skills/stitch-ui/SKILL.md` | 49 baris / 2.967 B | Stitch = rapid prototyping, bukan final design; 1 prompt = 1 layar; tanya dulu jenis layar/pengguna/device; model cepat dulu, kualitas belakangan; tunjukkan layar sebelum iterasi; export Figma hanya via web app Stitch. |
| `~/workspace/custom-connectors/custom.stitch/CONNECTOR.md` | 114 baris / 6.724 B | MCP `stitch.googleapis.com/mcp`, auth `X-Goog-Api-Key`; helper `bin/client.py` (`list-tools`, `call-tool`); **18 tool terverifikasi 2026-12-04 23:28 WIB** (`create/get/update/delete/list_projects`, `list/get/update_screens`, `download_file`, `generate_screen_from_text`, `edit_screens`, `generate_variants`, `upload_design_md`, `create/update/list_design_systems`, `create_design_system_from_design_md`, `apply_design_system`); `list_projects` terverifikasi kembalikan 4 proyek; generasi bisa timeout 45 dtk di helper padahal server masih jalan — cek state dulu sebelum ulang. Model yang disebut: `GEMINI_3_FLASH` / `GEMINI_3_PRO` (lihat §6 konflik). |
| `~/workspace/BacaBareng/docs/SKILLS-REBRAND.md` §2–§4 | 253 baris / 23.235 B | Skill design yang **sudah dibaca penuh di ronde rebrand — tidak dibaca ulang**: `mdskills/learned/android/SKILL.md` (950 baris, acuan utama Material 3 + Compose), `ui-ux-pro-max` (386), `mobile-design` (284), `theme-factory` (59), `ui-ux-designer` (209), `brand-guidelines` (73, brand Anthropic — hanya struktur), `brand-style` (259, brand Screenpipe — hanya format), `i18n-localization` (179), `mobile-security-coder` (190), `cursor-android-jetpack-compose` (90), `android-remote-control-mcp` (README 691 + CLAUDE.md 666), `cursor-kotlin-springboot-best-practices` (97), `gradle-mcp-server` (167, deprecated). |
| `~/workspace/BacaBareng/AGENTS.md` | 97 baris / 5.088 B | Kotlin + Jetpack Compose multi-modul; `./gradlew check` sebelum commit; satu concern per commit; jangan buka PR; jangan bicara atas nama user ke maintainer. |

## 1. Angka — dipindai vs dibaca (terverifikasi dari disk)

### 1a. Ukuran koleksi (dari SKILLS-REBRAND.md §1a, tidak dihitung ulang ronde ini)

| Koleksi | SKILL.md di disk | Ukuran disk | File inventaris |
|---|---|---|---|
| `~/workspace/skills-all/` | 263.487 | 81 GB | 79 |
| `~/workspace/mdskills/` | 1.655 | 1,2 GB | 2 |
| **Total** | **265.142** | **~82 GB** | **81** |

Angka di atas adalah hitungan file di disk, bukan jumlah skill unik
(satu skill bisa punya beberapa SKILL.md/duplikat).

### 1b. Pemindaian inventaris ronde ini

| Lapisan | Yang dipindai | Hasil |
|---|---|---|
| `mdskills/inventory.md` (2.828 baris) + `data/inventory.csv` (2.606 baris) | grep keyword design (lihat tabel bawah) | `design` 39/190 baris, `ui` 131/522, `figma` 6/10, `stitch` 6/7, `logo` 0/0, `palette` 0/1, `typography` 0/4, `dark-mode` 0/2 |
| `skills-all/*/inventory.md` (37 file) | grep keyword design | **122 baris cocok total** (98 baris skill, sisanya meta/kategori); per situs: agent-skills-app 58, intempt 22, openagentskill 11, skillsmd-dev 6, scult 5, openskills-cc 5, skillvault-md 3, aitmpl 3, ui-skills hanya 2 (inventory ui-skills hanya 47 baris ringkasan padahal `learned/` berisi 830 direktori — grep inventory sangat undercount untuk ui-skills) |
| `skills-all/*/data/inventory.csv` (31 file) | grep keyword | stitch 425 baris, figma 1.154, design-md 290, material-3 10, jetpack-compose 98 |
| `find` nama target atas seluruh koleksi | `find … -iname "*stitch*/*figma*/*design-md*"` | **GAGAL / dibunuh (SIGTERM) setelah ~951 detik** — koleksi 81 GB terlalu besar untuk find menyeluruh; hanya output parsial (stitch-ui-design, design-md, ui-ux-pro-max) yang sempat keluar. Pemindaian ronde ini memakai `ls` pola + grep inventory, bukan find. |

Hitungan direktori (ls pola, maxdepth 3, tanpa find rekursif):
- `*stitch*`: skills-all **122** direktori, mdskills **2**; google-labs `stitch-skills` di 6769skills = **24** direktori.
- `*figma*`: skills-all **283** direktori, mdskills **6** (`figma`, `figma-automation`, `figma-context-mcp`, `figma-flutter-mcp`, `figma-implement-design`, `figma-maxxing`).
- `*design-md*`: skills-all **76** direktori (termasuk 50+ varian gaya `bergside-awesome-design-md-skills__*` seperti `material`, `expressive`, `minimal` — itu template gaya desain, bukan skill Stitch).
- `android__skills__*` di 6769skills: **42/42 ADA** (dikonfirmasi ulang).

### 1c. Dibaca penuh ronde ini

3 pemindai paralel. **42 file SKILL.md unik dibaca penuh** (44 pembacaan,
termasuk 1 duplikat byte-identik `mobile-android-design` yang dibaca 2 pemindai
dan 2 dokumen pra-baca stitch-ui/konektor):

| Kelompok | Dibaca penuh | Catatan |
|---|---|---|
| Stitch / Figma / Android-resmi (6769skills + agentskillsforall + ui-skills) | 15 file baru + stitch-ui/konektor (pra-baca) | §2A–D |
| mdskills design | 16 file | §3 |
| skills-all design | 12 file (11 unik baru + 1 duplikat mobile-android-design) + 1 file referensi `details.md` | §4 |
| **Total ronde ini** | **42 unik** | — |
| Sudah dibaca ronde rebrand (tidak dihitung ulang) | 18 SKILL.md + 8 pengganti verbatim | SKILLS-REBRAND.md §2–§3 |

Hanya dicek keberadaan/ukuran (belum dibaca penuh): 7 kandidat mdskills
(§3.2) + ~13 kandidat baru skills-all (§4.2) + 6 kandidat mdskills belum
diperiksa (§3.3). Total kandidat baru yang ditemukan ronde ini (belum ada di
SKILLS-REBRAND.md): 29 di mdskills `learned/` + ~13 di skills-all.

## 2. Skill yang dibaca penuh — kelompok Stitch / Figma / Android-resmi

### 2A. Skill Android resmi Google (6769skills, 42/42 ADA)

| # | Skill | Path SKILL.md (relatif `~/workspace/`) | Ukuran | Isi kunci |
|---|---|---|---|---|
| 1 | jetpack-compose-performance | `skills-all/6769skills/learned/android__skills__jetpack-compose-performance/SKILL.md` | 193 baris / 21.009 B; `references/` ADA | Audit performa Compose 7 kategori; `computedStateOf` (1.13+) vs `derivedStateOf`; larang tambah `@Stable`/`@Immutable` ke model berisi koleksi (Strong Skipping `===` O(1) vs `.equals()` O(N)); lazy item wajib `key` primitif + `contentType`; defer state read ke Layout/Draw via lambda. |
| 2 | migrate-xml-views-to-jetpack-compose | `skills-all/6769skills/learned/android__skills__migrate-xml-views-to-jetpack-compose/SKILL.md` | 124 / 5.434 B; `references/` ADA | Migrasi XML→Compose 10 langkah; hanya migrasi UI, jaga paritas visual; jangan migrasi seluruh tema, cukup minimum untuk kandidat itu. |
| 3 | edge-to-edge | `skills-all/6769skills/learned/android__skills__edge-to-edge/SKILL.md` | 426 / 14.433 B; `references/` TIDAK ADA (self-contained) | Syarat target SDK 35+; `enableEdgeToEdge()` sebelum `setContent` + `adjustResize`; insets via `Scaffold` `innerPadding` (pilih SATU cara, jangan double padding); `fitInside(WindowInsetsRulers.Ime)` lebih disukai daripada `imePadding()`; checklist akhir. |
| 4 | navigation-3 | `skills-all/6769skills/learned/android__skills__navigation-3/SKILL.md` | 119 / 6.686 B; `references/` ADA | Migrasi Navigation 2→3 + type-safe navigation; back stack, entry-provider DSL, deep link, scene (dialog/bottom sheet/list-detail/two-pane), animasi, ViewModel + returning results. SKILL.md ini hanya indeks — detail di `references/`. |

### 2B. Skill Stitch resmi google-labs (6769skills, 24 direktori `google-labs-code__stitch-skills__*`)

| # | Skill | Path SKILL.md (relatif `~/workspace/`) | Ukuran | Isi kunci |
|---|---|---|---|---|
| 5 | design-md (`stitch::design-md`) | `skills-all/6769skills/learned/google-labs-code__stitch-skills__design-md/SKILL.md` | 172 / 8.108 B; `examples/` ADA, `references/` TIDAK ADA | Analisis proyek Stitch via MCP (`list_projects` → `list_screens` → `get_screen` → `download_file` html/screenshot, JANGAN fetch `downloadUrl` langsung) lalu sintesis jadi `DESIGN.md` "source of truth" (atmosfer, palet nama-deskriptif + hex + peran, tipografi, styling komponen, prinsip layout); terjemahkan nilai teknis ke bahasa visual ("rounded-full" → "pill-shaped"). |
| 6 | generate-design (`stitch::generate-design`) | `skills-all/6769skills/learned/google-labs-code__stitch-skills__generate-design/SKILL.md` | 350 / 11.946 B; `references/` + `examples/` ADA; byte-identik dengan `stitch-generate-design/SKILL.md` | Pipeline WAJIB enhance prompt sebelum generate (cek design system dulu via `list_design_systems`; bila ada, JANGAN tulis warna/font/tema di prompt); 4 alur: generate-from-text (`deviceType` MOBILE/DESKTOP/TABLET), from-image, edit (`edit_screens`, hex boleh di edit), variants (1–5, REFINE/EXPLORE/REIMAGINE); download aset ke `.stitch/designs/` via `download_file`, jangan fetch `downloadUrl`. |
| 7 | stitch-loop | `skills-all/6769skills/learned/google-labs-code__stitch-skills__stitch-loop/SKILL.md` | 270 / 11.185 B | Loop otonom bangun situs via "baton" `.stitch/next-prompt.md`; prasyarat `.stitch/DESIGN.md` + `.stitch/SITE.md`; simpan `projectId`/screen di `.stitch/metadata.json`; integrasi ke `site/public/{page}.html` (web, BUKAN Compose); WAJIB update baton sebelum selesai, jangan recreate halaman yang sudah ada. |
| 8 | manage-design-system (`stitch::manage-design-system`) | `skills-all/6769skills/learned/google-labs-code__stitch-skills__manage-design-system/SKILL.md` | 142 / 6.337 B | Buat/update design system di Stitch dari `DESIGN.md` — upload DESIGN.md (`upload_design_md` bila <~5KB) lalu `create_design_system_from_design_md`; **checkpoint: WAJIB minta konfirmasi user sebelum upload**; `apply_design_system` hanya kirim `id` + `sourceScreen`; update `.stitch/metadata.json`. |
| 9 | extract-design-md (`stitch::extract-design-md`) | `skills-all/6769skills/learned/google-labs-code__stitch-skills__extract-design-md/SKILL.md` | 469 / 19.780 B (terbesar di keluarga Stitch) | Ekstrak DESIGN.md dari source code frontend (React/Vue/Svelte/Angular/CSS, Tailwind config, theme/token) atau live URL (Puppeteer headless lokal; nilai tak teramati ditandai unknown, jangan dikarang); 4 fase → tulis `.stitch/DESIGN.md` dengan YAML frontmatter `name`+`colors` WAJIB; arahnya kode→DESIGN.md, kebalikan design-md. |
| 10 | stitch-mcp-generate-screen-from-text (gabelul stitch-kit, bukan google-labs) | `skills-all/agentskillsforall/learned/gabelul-stitch-kit__stitch-mcp-generate-screen-from-text/SKILL.md` | 136 / 6.025 B; `examples/` ADA; kit gabelul total 34 direktori | Pemetaan 1:1 ke tool `generate_screen_from_text` (projectId numerik saja tanpa prefix `projects/`; `designSystem` pakai prefix `assets/`); struktur prompt `[Context] [Layout] [Components]`; `deviceType` MOBILE/DESKTOP/TABLET/AGNOSTIC; **model: `GEMINI_3_1_PRO` recommended, `GEMINI_3_PRO` DEPRECATED, `GEMINI_3_FLASH` iterasi cepat** — KONFLIK dengan CONNECTOR.md lokal (lihat §6); batch PRD ≤10 layar per call; generasi 60–180 dtk (≤5 mnt multi-layar), jangan retry — cek `list_screens` setelah timeout. |

### 2C. Skill Material 3 / Compose

| # | Skill | Path SKILL.md (relatif `~/workspace/`) | Ukuran | Isi kunci |
|---|---|---|---|---|
| 11 | material-3-expressive (albermonte) | `skills-all/agentskillsforall/learned/albermonte-android-skills__material-3-expressive/SKILL.md` | 187 / 8.312 B; `references/` + `assets/examples/` + `scripts/` ADA | M3 Expressive; intensitas Foundational/Excellent/Transformative (default Foundational, Compact, dynamic color on); maks 1–2 hero moment per flow; output = guidance + referensi token (`md.sys.color.*`, jangan hardcode); checklist a11y (kontras 4,5:1 teks / 3:1 non-teks, touch 48dp, reduced-motion fallback, contentDescription). |
| 12 | material-3 (hamen) | `skills-all/agentskillsforall/learned/hamen-material-3-skill__material-3/SKILL.md` | 667 / 31.358 B (terbesar kelompok ini); `references/` dirujuk | Implementasi MD3/Material You, Compose-first (`androidx.compose.material3`, `MaterialTheme`, dynamic color API 31+, adaptive scaffold + window size class, spacing 8dp); sistem token `md.sys.*` lengkap (warna, 15 peran typescale + emphasized, shape 0–48dp/full, elevasi tonal 0–5); katalog 30+ komponen; anti-pattern (jangan campur MD2/MD3, jangan hardcode warna); audit kepatuhan MD3 skor 0–100 per 10 kategori + quick-check grep (`Color(0x`, `#hex`). |
| 13 | modern-jetpack-compose (anhvt52) | `skills-all/agentskillsforall/learned/anhvt52-jetpack-compose-skills__modern-jetpack-compose/SKILL.md` | 132 / 4.918 B; `references/` ADA (11 file) | Review/generate Compose modern — 11 langkah (API deprecated → struktur composable → state → side effect → stabilitas rekomposisi → navigasi → Material 3/Expressive → a11y → performa → Kotlin → hygiene); MVVM + UDF, ViewModel + StateFlow, `collectAsStateWithLifecycle()`; tiap composable non-trivial di file sendiri. |
| 14 | mobile-android-design (wshobson) | `skills-all/ui-skills/learned/wshobson-mobile-android-design/SKILL.md` (juga `skills-all/scult/learned/mobile-android-design/SKILL.md` — **101 baris / 3.797 B, byte-identik, md5 sama**; `references/` ADA) | 101 / 3.797 B; `references/details.md` 9.201 B | Material Design 3 (Material You) + Compose untuk app Android native adaptif; contoh `ItemListCard` (Card 12dp, `primaryContainer`, `titleMedium`/`bodyMedium`); warna via `MaterialTheme.colorScheme` (dark mode otomatis), dynamic color 12+, `WindowSizeClass`, `contentDescription`, touch ≥48dp, state hoisting, `remember`/`rememberSaveable`, `@Preview`. **Caveat: salinan scult TIDAK lengkap — `references/details.md` tidak ada di scult; pakai salinan ui-skills.** |

### 2D. Skill Figma

| # | Skill | Path SKILL.md (relatif `~/workspace/`) | Ukuran | Isi kunci |
|---|---|---|---|---|
| 15 | figma-implement-design (openai, 6769skills) | `skills-all/6769skills/learned/openai__skills__figma-implement-design/SKILL.md` | 258 / 11.621 B | Figma→kode produksi 1:1 via Figma MCP server — 7 langkah: (1) fileKey+nodeId dari URL Figma; (2) `get_design_context`; bila truncated → `get_metadata` lalu fetch child satu-satu; (3) `get_screenshot` sebagai source of truth visual; (4) download aset dari endpoint `localhost` MCP, jangan tambah paket ikon, jangan placeholder; (5) terjemahkan ke konvensi proyek (output MCP React+Tailwind = representasi, bukan kode final); (6) paritas 1:1 (token > hardcode); (7) validasi vs screenshot. Butuh Figma MCP terkoneksi — **tidak ada konektor Figma di workspace ini**; bukan Compose-native, adaptasi React+Tailwind→Compose manual. Varian lain (md5 berbeda, bukan duplikat): `davila7__claude-code-templates__figma-implement-design` 266 / 11.540 B, `tech-leads-club__agent-skills__figma-implement-design` 264 / 11.646 B. |

## 3. Skill yang dibaca penuh — kelompok mdskills (16 file)

### 3.1 Prioritas yang diminta

| # | Skill | Path (relatif `~/workspace/`) | Ukuran | Isi kunci |
|---|---|---|---|---|
| 16 | figma-implement-design (mdskills) | `mdskills/learned/figma-implement-design/.claude/skills/figma-implement-design/SKILL.md` | 264 / 11.513 B | Workflow 7 langkah Figma MCP → kode 1:1 (`get_design_context` → `get_screenshot` → download aset → terjemah ke konvensi proyek → validasi vs screenshot); butuh Figma MCP + URL Figma `fileKey`/`node-id`; aset `localhost` dipakai langsung, dilarang placeholder & paket ikon baru; bila token proyek bentrok dengan Figma, utamakan token proyek. **Koreksi terhadap klaim ronde Stitch/Figma: SKILL.md-nya ADA, tapi di `.claude/skills/`, bukan root** — yang hanya INFO.md adalah root-nya. |
| 17 | interface-design | `mdskills/learned/interface-design/SKILL.md` | 391 / 20.045 B | Desain interface (dashboard/admin/SaaS, BUKAN landing page) berbasis "intent first" — domain, color world, signature element; larang output generik ("sameness is failure"); sistem token (4 level teks, progresi border), layering halus (elevasi = selisih lightness kecil), dark mode pakai border bukan shadow; simpan pola ke `.interface-design/system.md`. Pendukung HILANG: `references/principles.md`, `references/validation.md`, `references/critique.md` TIDAK ADA. |
| 18 | canvas-design | `mdskills/learned/canvas-design/SOURCE-SKILL.md` | 129 / 11.939 B (+ `SOURCE-README.md` 96 / 5.547 B; `CLI-OUTPUT.txt` "Failed to fetch skill … aborted due to timeout") | Skill Anthropic — buat dulu "design philosophy" (manifesto gerakan estetik, 4–6 paragraf) lalu ekspresikan sebagai 1 halaman PDF/PNG yang 90% visual, 10% teks. **Relevansi BacaBareng rendah** — poster/art statis, bukan UI aplikasi. Pendukung HILANG: `./canvas-fonts` TIDAK ADA; tidak ada SKILL.md top-level. |
| 19 | design-studio | — | — | **Direktori `mdskills/learned/design-studio/` TIDAK ADA** — skill-nya hidup sebagai `mdskills/learned/design/` (slug `design`, lihat no. 22). Bukan hilang, hanya nama direktori ≠ nama display (inventory: `Design Studio | design | skills | 121 | 8.1`). |
| 20 | pixel-agents | `mdskills/learned/pixel-agents/SKILL.md` | 133 / 7.684 B | **BUKAN skill desain UI** — README repo ekstensi VS Code yang mengubah agen Claude Code jadi karakter pixel-art di kantor virtual; butuh VS Code 1.109+ + Claude Code CLI. Tidak berguna untuk Stitch/BacaBareng. |
| 21 | impeccable | `mdskills/learned/impeccable/SKILL.md` | 422 / 18.544 B | Turunan skill `frontend-design` Anthropic — 1 skill + **23 command** (`/impeccable init/craft/audit/critique/polish/bolder/quieter/distill/harden/animate/colorize/typeset/layout/delight/live`…), `PRODUCT.md` + `DESIGN.md` sebagai konteks, **60 aturan detektor deterministik** anti "AI slop" (larang Inter untuk semua, gradien ungu-biru, card-dalam-card, teks abu di background berwarna, bounce easing). Pendukung HILANG SEMUA — 23 command, skrip hook/detektor, file referensi TIDAK ADA (hanya SKILL.md + INFO.md); pakai penuh harus `npx impeccable install`. |
| 22 | design-md (mdskills) | `mdskills/learned/design-md/.claude/skills/design-md/SKILL.md` | 172 / 7.654 B | **Paling relevan untuk Stitch** — analisis proyek Stitch via MCP lalu sintesis "Semantic Design System" ke `DESIGN.md` (atmosfer, palet nama-deskriptif + hex + peran, geometri, depth, tipografi, styling komponen, prinsip layout) sebagai source of truth untuk prompt Stitch berikutnya; rujuk Stitch Effective Prompting Guide. SKILL.md top-level tidak ada; hanya INFO.md + file `.claude/`. |
| 23 | stitch-ui-design (mdskills) | `mdskills/learned/stitch-ui-design/.claude/skills/stitch-ui-design/SKILL.md` | 378 / 10.873 B | **Paling relevan untuk Stitch** — panduan crafting prompt Stitch (spesifik + konteks + gaya visual + platform + functional requirements; template prompt; strategi iterasi: annotate-to-edit, varian, progressive refinement; contoh siap pakai: landing page, mobile app, dashboard, form multi-langkah; workflow Stitch → Figma → kode dan Stitch → HTML → framework; anti-pattern prompt vague). SKILL.md top-level tidak ada; hanya INFO.md + file `.claude/`. |

### 3.2 Temuan grep — kandidat baru mdskills (dibaca penuh, 9 file)

| # | Skill | Path (relatif `~/workspace/`) | Ukuran | Isi kunci |
|---|---|---|---|---|
| 24 | design (alias Design Studio) | `mdskills/learned/design/SKILL.md` | 299 / 16.758 B | Tim desain virtual: Design Manager + 7 peran (Product/UX/UI Designer, UX Researcher, Content Designer, Design System Lead, Motion Designer) + agen (Accessibility Auditor, Design QA, Figma Creator, Critique, Lint); 17 command plugin; alur Research → Strategy → Creative → Figma → Polish → Delivery; default Tailwind + Lucide + Inter. Pendukung HILANG: `references/*.md`, `agents/*.md` TIDAK ADA. |
| 25 | stitch-loop (mdskills) | `mdskills/learned/stitch-loop/SOURCE-SKILL.md` | 270 / 11.003 B | **Sangat relevan Stitch:** pola "baton" otonom — baca `.stitch/next-prompt.md` → generate screen Stitch → integrasi ke `site/public/` → tulis baton berikutnya; butuh `.stitch/DESIGN.md` (dari skill `design-md`) + `.stitch/SITE.md` + `.stitch/metadata.json`; verifikasi visual opsional via Chrome DevTools MCP. Isinya **BERBEDA** dari google-labs `stitch-loop/SKILL.md` (270 / 11.185 B), bukan duplikat. |
| 26 | figma (OpenAI curated) | `mdskills/learned/figma/.claude/skills/figma/SKILL.md` | 42 / 3.170 B | Aturan Figma MCP: `get_design_context` → `get_screenshot` dulu baru implementasi; terjemah React+Tailwind ke konvensi proyek; aset `localhost` dipakai langsung, tanpa placeholder; link-based prompting (node ID dari URL). Pendukung HILANG: `references/figma-mcp-config.md` + `references/figma-tools-and-prompts.md` TIDAK ADA. |
| 27 | figma-automation | `mdskills/learned/figma-automation/.claude/skills/figma-automation/SKILL.md` | 181 / 6.902 B | Otomasi Figma via Rube MCP (Composio): 5 workflow (get file/components, export/render image, ekstrak design token → Tailwind, comments/versions, browse team/project); perangkap: `ids` string koma (bukan array), node ID dash vs colon, payload 413, hanya file Design (bukan FigJam/Slides). |
| 28 | figma-maxxing | `mdskills/learned/figma-maxxing/.claude/skills/figma-maxxing/SKILL.md` | 352 / 22.847 B | Kumpulan 8 skill audit Figma (preflight, orient, slop-check, handoff-gate, comment-fix-loop, click-flow, bridge-doctor, canon) + 90 gotcha; tes: 10/10 defect tertanam ketemu di 1 demo screen via Figma MCP resmi; butuh Figma MCP resmi atau figma-console-mcp. Pendukung HILANG — file ini sebenarnya README repo; ke-8 sub-skill, `docs/`, `hooks/`, `assets/` TIDAK ADA. |
| 29 | design-orchestration | `mdskills/learned/design-orchestration/SKILL.md` | 200 / 4.578 B | Meta-skill routing (bukan kreatif): brainstorming wajib → risk assessment → eskalasi kondisional ke multi-agent review → execution-readiness check; larang implementasi tanpa desain tervalidasi. |
| 30 | design-skill-os | `mdskills/learned/design-skill-os/.claude/skills/design-skill-os/SKILL.md` | 153 / 7.833 B | "Design Skill OS Pro Max": klaim 161 reasoning rules + 67 UI styles dari 10 buku desain, aturan 60-30-10 warna, skala tipografi golden ratio, Red Team audit (heuristik, WCAG AA, anti-schtick). Pendukung HILANG TOTAL ISI INTI — "Brain" (`src/design-skill/SKILL.md`), `data/` (161 rules), `scripts/`, `templates/` TIDAK ADA; file ini hanya README promo. |
| 31 | tailwind-design-system | `mdskills/learned/tailwind-design-system/SOURCE-SKILL.md` | 41 / 1.505 B | Bangun design system Tailwind: token, varian komponen, responsif, aksesibilitas, dark mode; bila butuh contoh buka `resources/implementation-playbook.md`. Pendukung HILANG — playbook TIDAK ADA; yang ada hanya SOURCE-SKILL + SOURCE-README (874 baris / 137.088 B, README repo sumber). |
| 32 | web-design-guidelines | `mdskills/learned/web-design-guidelines/.claude/skills/web-design-guidelines/SKILL.md` | 39 / 1.231 B | Review kode UI terhadap Web Interface Guidelines Vercel: fetch fresh `command.md` dari GitHub tiap review. Isi aturan TIDAK ada di file — diambil live dari URL. |

### 3.3 Hanya head/INFO (belum dibaca penuh — 7 kandidat mdskills, wc terverifikasi)

| Skill | Path | Ukuran | Catatan |
|---|---|---|---|
| radix-ui-design-system | `mdskills/learned/radix-ui-design-system/.claude/skills/radix-ui-design-system/SKILL.md` | 847 / 21.713 B | Design system aksesibel dari primitif headless Radix UI (WAI-ARIA, keyboard nav, WCAG 2.1 AA/AAA). Relevansi BacaBareng rendah (React/web, bukan Compose). |
| kpi-dashboard-design | `mdskills/learned/kpi-dashboard-design/.claude/skills/kpi-dashboard-design/SKILL.md` | 440 / 17.822 B | Pola dashboard KPI; merujuk `resources/implementation-playbook.md` (TIDAK ADA). |
| tool-design | `mdskills/learned/tool-design/.claude/skills/tool-design/SKILL.md` | 311 / 15.496 B | Desain tool API untuk agen (bukan UI) — relevansi visual nol. |
| product-design-harness | `mdskills/learned/product-design-harness/.claude/skills/product-design-harness/SKILL.md` | 126 / 5.816 B + `SOURCE-GITHUB/` lengkap (93 file) | Harness penilaian arah produk; satu-satunya kandidat dengan `resources/` lengkap. Bukan skill visual. |
| mcp-design-system-extractor | `mdskills/learned/mcp-design-system-extractor/` | TIDAK ADA SKILL.md (hanya INFO.md + SOURCE-README.md 287 / 9.298 B) | MCP server pengekstrak komponen dari Storybook. Bukan skill. |
| figma-context-mcp | `mdskills/learned/figma-context-mcp/` | TIDAK ADA SKILL.md (hanya INFO.md + 2 README duplikat 95 / 4.186 B) | MCP server Figma → kode. Bukan skill. |
| figma-flutter-mcp | `mdskills/learned/figma-flutter-mcp/` | TIDAK ADA SKILL.md (hanya INFO.md + 2 README duplikat 256 / 10.848 B) | MCP server Figma → Flutter. Tidak relevan untuk Compose/Kotlin. |

Ada di disk, belum diperiksa isinya (6): `enhance-prompt`, `shadcn-ui`, `react-components` (ketiganya dari google-labs-code/stitch-skills), `tailwind-patterns`, `magic-mcp` (21st.dev Magic), `ui-tars-desktop`.

## 4. Skill yang dibaca penuh — kelompok skills-all (12 file + 1 referensi)

### 4.1 Dibaca penuh

| # | Skill | Path SKILL.md (relatif `~/workspace/`) | Ukuran | Isi kunci |
|---|---|---|---|---|
| 33 | mobile-android-design (baca ulang, kini penuh) | `skills-all/ui-skills/learned/wshobson-mobile-android-design/SKILL.md` | 101 / 3.797 B; `references/details.md` 337 baris / 9.247 B dibaca penuh | Sama dengan no. 14 (duplikat byte-identik dengan salinan scult; salinan scult kehilangan `references/details.md`). `details.md`: M3 principles, LazyColumn sticky header + `GridCells.Adaptive`, `dynamicLight/DarkColorScheme` + custom `lightColorScheme` (primary `0xFF6750A4` — **sama dengan seed tema malam-membaca KOMIKINO/BacaBareng**), tipografi 57/28/22/16/12sp, Card/Button/FAB. |
| 34 | rebranding | `skills-all/openagentskill/learned/rebranding/SKILL.md` | 187 / 6.930 B | Strategi rebrand generik (bukan teknis aplikasi): diagnosis jujur → audit ekuitas brand → scope Keep/Update/Replace → arah brand baru → narasi transisi → rollout 4 fase → risiko. Tipe: refresh / repositioning / full rebrand / extension. **Nol instruksi teknis** (tanpa package, strings, ikon, tema). Skill terkait yang dirujuk (`brand-audit`, `brand-strategy`, …) belum dicek keberadaannya. |
| 35 | the-brand-kit-reader | `skills-all/intempt/learned/the-brand-kit-reader/SKILL.md` | 272 / 18.706 B | Baca **situs live** menjadi brand kit satu halaman — offer 1 kalimat, audiens, voice (5 kata sifat + 3 frasa verbatim), proof dikutip verbatim, visual kit (hex/font), daftar gap (tetap pertanyaan, jangan ditebak). Pendukung ADA: `references/` 4 file. Relevansi RENDAH untuk BacaBareng — untuk iklan, bukan rebrand aplikasi; yang bisa dipinjam hanya disiplin "kutip apa adanya, daftar gap jangan ditebak". |
| 36 | make-logo | `skills-all/ui-skills/learned/arla6ka-make-logo/SKILL.md` (juga `skills-all/openagentskill/learned/make-logo/SKILL.md` — **104 / 7.858 B, md5 sama, identik**) | 104 / 7.858 B | Buat logo dari referensi moodboard + Are.na (ukur proporsi → kalibrasi → 6 arah berbeda) → cek jarak/kontras/stroke 16px → logo book PDF → paket SVG/PNG 16–1024px + favicon.ico + trademark sheet. Larangan: jangan trace merek terkenal, jangan klaim "cleared". Pendukung ADA LENGKAP — `scripts/` 14 file + `references/` 5 file; butuh Python 3.10+ (numpy/scipy/pillow), Node 18+, Playwright/Chromium, `potrace`. Relevansi SEDANG — satu-satunya pipeline logo lengkap di disk; output logo generik, bukan adaptive icon Android. **Koreksi path: `agent-skills-app/learned/make-logo/` TIDAK ADA — direktori sebenarnya berawalan author/repo.** |
| 37 | design-playful-app-icons | `skills-all/ui-skills/learned/chunkithwang-design-playful-app-icons/SKILL.md` | 91 / 5.725 B | Sistem visual text-only: brief `object + action + emotion` → 1 lane visual → 3 arah siluet → skor makna/siluet/orisinalitas → prompt generasi → evaluasi di 1024/180/60/32 px. Aturan: 1 subjek dominan, isi 70–85% kanvas, 2–5 bagian bulat, 1 hook, 1 hue dominan + 1 kontras; larang tiru ikon/maskot existing, larang teks/watermark. Pendukung ADA: `references/` 3 file. Relevansi SEDANG-TINGGI untuk ikon — satu-satunya skill yang menyebut Android adaptive icon eksplisit ("separate foreground and background, verify safe-zone template"). Gayanya playful/maskot — belum tentu cocok untuk reader manga; tidak ada ukuran mipmap Android. |
| 38 | color-palettes | `skills-all/agent-skills-app/learned/GPTomics-bioSkills-data-visualization-color-palettes/SKILL.md` | 311 / 14.518 B | **FALSE POSITIVE — palet visualisasi ilmiah, BUKAN palet brand/UI**: viridis/cividis/magma, Crameri, Okabe-Ito 8 warna, ColorBrewer; kriteria perceptual-uniform + CVD-safe + grayscale-monoton; contoh R/Python. Relevansi NOL untuk tema BacaBareng. **Coret sebagai acuan palet brand** (SKILLS-REBRAND.md §4 salah kaprah dari nama). |
| 39 | theme-gen | `skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-theme-gen/SKILL.md` | 83 / 2.683 B | CLI `npx ai-theme --primary "#3B82F6" …` → shade scale 50–950 + semantic token + CSS variables / Tailwind config, kontras aksesibel, flag `--dark-mode`. Pendukung ADA: `src/cli.ts` + `src/index.ts`, `dist/`, `package.json`. Relevansi RENDAH — output CSS/Tailwind untuk web, bukan token Compose/M3; tidak ada seed→M3, tidak ada `ColorScheme` Kotlin. |
| 40 | compose-gen | `skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-compose-gen/SKILL.md` | 81 / 2.356 B | **FALSE POSITIVE — `npx ai-docker-compose`, generator `docker-compose.yml`, BUKAN Jetpack Compose.** Relevansi NOL. **Coret dari daftar kandidat design/Compose** (SKILLS-REBRAND.md §4 salah kaprah dari substring "compose"). |
| 41 | ui-ux-expert | `skills-all/agent-skills-app/learned/martinholovsky-claude-skills-generator-skills-ui-ux-expert/SKILL.md` | 1.566 / 42.772 B (terbesar kelompok ini) | Desainer UI/UX web — TDD dulu, pola performa, 7 pola UX, **WCAG 2.2** lengkap (kontras 4,5:1 teks / 3:1 UI, touch 44×44px min), checklist pra-implementasi, testing (Playwright + axe). **Cacat file: penomoran bab rusak** — bab 1–5, lalu bab 4 lagi, bab 5 lagi, lalu lompat ke bab 8, 13–16; **bab 6, 7, 9–12 tidak ada**. Semua contoh Vue/TypeScript/web — **nol Kotlin/Compose/Android**. Relevansi RENDAH-SEDANG — hanya prinsip WCAG/touch/hierarki yang transferable. |
| 42 | senior-mobile | `skills-all/agent-skills-app/learned/borghei-Claude-Skills-engineering-team-senior-mobile/SKILL.md` | 119 / 8.781 B | Scaffolding + MVVM lintas platform (SwiftUI / Jetpack Compose / React Native / Flutter); 3 script; template Android target API 36, Kotlin 2 Compose compiler + KSP; Compose: sealed `UiState` + `StateFlow`. Pendukung SEBAGIAN HILANG — `scripts/` 3 file + `references/` 6 file ADA, tapi **`REFERENCE.md` yang dirujuk TIDAK ADA**. Relevansi SEDANG-RENDAH — scaffolding proyek baru (tidak cocok untuk rebrand multi-modul Mihon yang sudah ada). |
| 43 | app-icon-generator | `skills-all/agent-skills-app/learned/rshankras-claude-code-apple-skills-skills-generators-app-icon-generator/SKILL.md` | 387 / 20.421 B | **Apple saja (iOS/macOS)** — era Liquid Glass iOS 26/macOS 26 + Icon Composer; hanya placeholder PNG 1024 flat / source art, bukan ikon final. Pendukung ADA: `apple-hig-icons.md` + template Swift. Relevansi RENDAH untuk BacaBareng — Apple-only, butuh macOS + Xcode 26 + Swift; nol adaptive icon Android/mipmap. Yang transferable hanya prinsip uji ukuran kecil + varian gelap. |
| 44 | theme-factory ×3 (1 isi) | `skills-all/agent-skills-app/learned/Bbeierle12-Skill-MCP-Claude-skills-theme-factory/SKILL.md` + varian `anthropics-skills-skills-theme-factory` + `ovachiever-droid-tings-skills-theme-factory` — **ketiga file byte-identik, md5 `258bd4d04c12fafce1f41d9bfe9b79a7`, 59 / 3.124 B** | 59 / 3.124 B | 10 tema preset (Ocean Depths, Sunset Boulevard, Forest Canopy, Modern Minimalist, Golden Hour, Arctic Frost, Desert Rose, Tech Innovation, Botanical Garden, **Midnight Galaxy**) untuk slide/dokumen/landing HTML; alur: tampilkan `theme-showcase.pdf` → user pilih → baca file tema di `themes/`. Pendukung: `themes/` 10 file ADA di ketiganya; `theme-showcase.pdf` ADA di Bbeierle12 + anthropics, TIDAK ADA di ovachiever. Relevansi RENDAH — tema presentasi, bukan tema aplikasi. |

### 4.2 Hanya dicek keberadaan (belum dibaca penuh — kandidat baru skills-all, ~13 nama)

| Kandidat baru | Path (relatif `skills-all/`) | `wc -l` / `wc -c` | Catatan |
|---|---|---|---|
| figma (sundial) | `agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-figma/SKILL.md` | 175 / 6.817 | Tool Figma; relevan untuk handoff desain |
| mobile-design (sickn33) | `agent-skills-app/learned/sickn33-antigravity-awesome-skills-skills-mobile-design/SKILL.md` | 247 / 9.178 | Beda dari `mdskills/mobile-design`; perlu baca penuh sebelum pakai |
| ui-design-system (borghei) | `agent-skills-app/learned/borghei-Claude-Skills-product-team-ui-design-system/SKILL.md` | 243 / 13.779 | + varian ovachiever 32/1.060 (stub) dan alirezarezvani `fail` di inventory |
| design-system-starter | `agent-skills-app/learned/softaworks-agent-toolkit-skills-design-system-starter/SKILL.md` | 603 / 14.918 | Terbesar di kandidat baru; design system generik |
| stitch-ui-design (openagentskill) | `openagentskill/learned/stitch-ui-design/SKILL.md` | 378 / 10.873 | Terkait Stitch (bukan skill `stitch-ui` custom); perlu baca penuh |
| canvas-design (anthropics) | `agent-skills-app/learned/anthropics-skills-skills-canvas-design/SKILL.md` | 129 / 11.939 | Anthropic canvas design |
| ux-researcher-designer | `agent-skills-app/learned/ovachiever-droid-tings-skills-ux-researcher-designer/SKILL.md` | 30 / 950 | Terlihat stub (30 baris) |
| tailwind-design-system | `agent-skills-app/learned/rmyndharis-antigravity-skills-skills-tailwind-design-system/SKILL.md` | 33 / 1.196 | Terlihat stub, web-only |
| mobile-ios-design | `ui-skills/learned/wshobson-mobile-ios-design/SKILL.md` | 259 / 6.921 | Satu author dengan mobile-android-design; iOS, bukan Android |
| visual-design-foundations | `ui-skills/learned/wshobson-visual-design-foundations/SKILL.md` | 318 / 7.218 | Satu author; fondasi visual generik |
| design-system-patterns | `ui-skills/learned/wshobson-design-system-patterns/SKILL.md` | 115 / 4.003 | Satu author; pola design system |

Hanya judul inventory (belum dicek `test -f`): `frontend-design` anthropics (openskills.cc #1, 123.179 install; dir `openagentskill/learned/anthropic-frontend-design` ada lewat `ls`, SKILL.md belum di-`test -f`), `open-design` nexu-io (repo 467 skill), `emilkowalski/skills` (21 skill design), `ui-ux-pro-max` varian openskills, `brand-discovery` affaan-m (sudah dicatat SKILLS-REBRAND.md §4: tidak ada di `learned/`).

Bukan kandidat baru / false positive dari grep: `api-design*`, `database-design*`, `system-design*`, `game-design*`, `wp-block-themes`, `manim-composer`, semua skill Brand Designer intempt bertema video/iklan.

## 5. Hanya diinventarisasi judulnya (belum dibaca penuh) — tambahan ronde ini

- **Repo resmi `android/skills` — 42 skill, 42/42 ADA** di `skills-all/6769skills/learned/android__skills__*/SKILL.md` (dikonfirmasi ulang ronde ini; 4 dibaca penuh di §2A, 38 sisanya belum dibaca — antara lain `anr-audit-and-fix`, `r8-analyzer`, `testing-setup`, `adaptive`, `glance-canonical-layouts`, `media3-cast-integration`, `play-billing-library-version-upgrade`, `camerax`, `wear-compose-m3`).
- **Belum dibaca dalam ronde ini** (hanya wc/keberadaan): `code-to-design` google-labs (77 / 3.649 B), `enhance-prompt`, `taste-design`, `upload-to-stitch`, `extract-static-html`, `react-components`/`react-native` (google-labs stitch-skills), `aistorehub/learned/stitch-skills/*` (SKILL.md per sub-skill belum di-wc), `openagentskill/learned/stitch/SKILL.md` (ada di root, wc belum diukur), `openagentskill/learned/stitch-ui-design` (lihat §4.2), `openclaw-easy/learned/stitch-ui-designer` / `figma-to-mobile`, `figma-design-to-code` / `figma-design` (6769skills).
- **Tidak ada SKILL.md di disk (5, dari SKILLS-REBRAND.md §4, tetap berlaku):** `theme-factory` (skillcreatorai, agent-skills-app — direktori tidak ada), `brand-discovery` (affaan-m, openagentskill), `Anthropic Brand Guidelines` (openagentskill), `rea` (skillsmd-dev — dir ada, tanpa SKILL.md), `ui-ux-pro-max-skill` (skillsmd-dev — dir ada, tanpa SKILL.md).

## 6. Gap — skill yang TIDAK ADA untuk desain BacaBareng / Stitch

Terverifikasi dengan grep inventory + cek `learned/`:

1. **Tidak ada skill Stitch→Compose langsung.** Semua skill Stitch menghasilkan HTML/web (atau React/React-Native/SwiftUI via gabelul kit) — `stitch-loop` mengintegrasikan ke `site/public/*.html`. Tidak ada konverter Stitch HTML→Compose di disk. Alur Stitch→Compose BacaBareng harus manual: Stitch (`generate-design` + `design-md` / design system) → terjemah token/komponen ke Compose memakai `material-3` + `material-3-expressive` + `modern-jetpack-compose` + `mobile-android-design` + `jetpack-compose-performance` + `edge-to-edge` + `navigation-3`.
2. **Mihon / Tachiyomi: TIDAK ADA.** 0 hit di semua inventory (SKILLS-REBRAND.md §5.1, tetap berlaku).
3. **Logo/ikon launcher Android: TIDAK ADA.** Tidak ada skill adaptive icon / foreground-background / mipmap. Yang ada hanya generik (`app-icon-generator` berorientasi Apple, `make-logo` pipeline lengkap tapi logo generik, `design-playful-app-icons` playful/maskot — satu-satunya yang menyebut adaptive icon eksplisit, tanpa ukuran mipmap).
4. **Tema Compose/M3 dari seed warna: TIDAK ADA.** `theme-gen` output CSS/Tailwind; `theme-factory` output slide; `color-palettes` ilmiah (false positive). Tidak ada yang menghasilkan `ColorScheme`/`Typography` Kotlin. Seed yang dipakai BacaBareng (`#6750A4`, malam-membaca) hanya muncul sebagai contoh di `mobile-android-design/references/details.md` (`lightColorScheme` primary `0xFF6750A4`).
5. **i18n Bahasa Indonesia / strings Android: TIDAK ADA.** `strings` 0 hit; `i18n-localization` tanpa contoh Android (SKILLS-REBRAND.md §5.5).
6. **Skill brand generik untuk BacaBareng: TIDAK ADA.** Yang ada hanya brand orang lain (Anthropic, Screenpipe) — hanya template struktur.
7. **Konflik versi model Stitch (baru ronde ini):** CONNECTOR.md lokal (terverifikasi 2026-12-04) menyebut `GEMINI_3_FLASH` / `GEMINI_3_PRO`; skill gabelul (lebih baru) menyebut `GEMINI_3_1_PRO` recommended dan `GEMINI_3_PRO` deprecated. **Perlu `list-tools` ulang sebelum generate** untuk konfirmasi model ID yang berlaku.
8. **Figma butuh MCP server + URL, belum terverifikasi koneksinya.** `figma-implement-design` mensyaratkan Figma MCP server terkoneksi; tidak ada konektor Figma di daftar konektor workspace ini. Juga tidak ada skill Figma khusus Android/Compose; adaptasi React+Tailwind→Compose manual.
9. **File pendukung hilang (pola sistemik, diperkuat ronde ini):** hampir semua skill hanya tersalin SKILL.md-nya saja — `interface-design` (`references/*.md`), `design` (`references/` + `agents/`), `figma` (`references/*.md`), `impeccable` (23 command + hook/detektor), `design-skill-os` (inti "Brain" + data/scripts/templates), `figma-maxxing` (8 sub-skill), `tailwind-design-system` + `kpi-dashboard-design` (`resources/implementation-playbook.md`), `theme-factory` (10 tema — detail ada di `themes/*.md` agent-skills-app, belum dibaca), `canvas-design` (`./canvas-fonts`), `scult/mobile-android-design` (`references/details.md`), `senior-mobile` (`REFERENCE.md`), `ui-ux-expert` (bab 6, 7, 9–12). Pengecualian positif: `product-design-harness` (resources lengkap, 93 file), `make-logo` (scripts 14 file + references 5 file), `material-3-expressive` (references + assets/examples + scripts).
10. **Pola lokasi file (koreksi penting ronde ini):** SKILL.md sering BUKAN di root `learned/<nama>/`, melainkan di `learned/<nama>/.claude/skills/<nama>/SKILL.md` — pencarian yang hanya cek root akan salah menyimpulkan "tidak ada". Ini terjadi pada `figma-implement-design`, `design-md`, `stitch-ui-design`, `figma` (mdskills). Klaim ronde Stitch/Figma bahwa mdskills `figma-implement-design`/`design-md` "hanya INFO.md" **salah untuk lokasi `.claude/`** — SKILL.md-nya ada di sana (264 dan 172 baris).
11. **Koreksi terhadap SKILLS-REBRAND.md §4:** (a) `compose-gen` bukan Jetpack Compose — coret; (b) `color-palettes` bukan palet brand — coret sebagai acuan tema; (c) path pendek `agent-skills-app/learned/<nama>/` untuk make-logo/theme-gen/dll. salah — direktori sebenarnya berawalan author/repo; (d) `mobile-android-design` kini sudah dibaca penuh (bukan lagi "belum dibaca penuh") — salinan lengkap adalah ui-skills, bukan scult.
12. **Android build/CI belum dibaca penuh** (`android-cicd`, `gradle-kotlin-dsl-doctor`, `gradle-patterns` baru dicek keberadaannya) — di luar lingkup desain ronde ini.

## 7. Rekomendasi pemakaian untuk desain Stitch → BacaBareng

Urutan pakai (bukan perintah kerja — generate Stitch belum dijalankan):

1. **Prompt + generate Stitch:** `stitch-ui-design` (mdskills, 378 baris — template prompt + iterasi) + `generate-design` (google-labs, 350 — pipeline enhance prompt, 4 alur) + `stitch-mcp-generate-screen-from-text` (gabelul, 136 — pemetaan tool 1:1). Konfirmasi dulu model ID via `list-tools` (konflik §6.7).
2. **Design system sebagai source of truth:** `design-md` (google-labs 172 / mdskills 172 — sintesis layar → `DESIGN.md`) + `manage-design-system` (142 — upload + apply, wajib konfirmasi user sebelum upload) + `extract-design-md` (469 — bila mengekstrak dari kode/URL yang sudah ada).
3. **Loop otonom (bila dipakai):** `stitch-loop` (google-labs 270 / mdskills 270 — baton `.stitch/next-prompt.md`; outputnya web HTML, bukan Compose — jangan pakai integrasi `site/public/`-nya untuk BacaBareng).
4. **Terjemah ke Compose:** `material-3` (hamen, 667 — token `md.sys.*`, katalog 30+ komponen, audit skor 0–100) + `material-3-expressive` (187 — intensitas + hero moment) + `modern-jetpack-compose` (132 — 11 langkah review) + `mobile-android-design` (101 + `references/details.md` — M3 + Compose spesifik Android) + `android/SKILL.md` ronde rebrand (950 — acuan utama).
5. **Patuhi saat implementasi:** `edge-to-edge` (426) + `navigation-3` (119) + `jetpack-compose-performance` (193) + `migrate-xml-views-to-jetpack-compose` (124, bila ada XML tersisa).
6. **Bila ada desain Figma:** `figma-implement-design` (openai 258 / mdskills 264 — alur 7 langkah, butuh Figma MCP + URL; adaptasi React+Tailwind→Compose manual).
7. **Kualitas/craft UI:** `interface-design` (391 — intent first, anti-generik) + `impeccable` (422 — 60 aturan anti AI slop; file pendukung hilang, hanya SKILL.md yang bisa dipakai) + `ui-ux-pro-max` (386, ronde rebrand).
8. **Keputusan identitas:** `rebranding` (187 — kerangka Keep/Update/Replace, bukan teknis) untuk nama/identitas; logo via `make-logo` (104 + scripts lengkap) atau konsep ikon via `design-playful-app-icons` (91); ikon launcher Android tetap dikerjakan manual dari audit KOMIKINO + `android/SKILL.md` (tidak ada skill yang meng-cover).
9. **Jangan buang waktu pada:** `compose-gen` (docker-compose), `color-palettes` (ilmiah), `tailwind-design-system` (stub + playbook hilang), `ux-researcher-designer` (stub), `pixel-agents` (VS Code pixel-art), `canvas-design` (poster), `tool-design` (desain tool agen), `claude-speed-reader` / `decompose-mcp` (di luar domain).

## 8. Batasan laporan ini

- Tidak ada kode BacaBareng yang diedit, tidak ada generate Stitch, tidak ada commit/push, tidak ada download skill baru.
- "Dibaca penuh" = file SKILL.md dibuka dan isinya dibaca oleh pemindai; koordinator tidak membaca ulang semua 42 file — ukuran/keberadaan diverifikasi dari laporan pemindai (`wc -l`/`wc -c`, md5/diff untuk duplikat). Skill di §3.3, §4.2, §5 hanya dicek keberadaan/ukurannya, isinya belum dibaca — jangan dikutip sebagai "dibaca".
- Angka inventaris CSV (425/1.154/290 baris) adalah hitungan baris cocok, bukan jumlah skill unik.
- `find` menyeluruh atas koleksi dibunuh setelah ~951 detik (SIGTERM, output parsial) — pemindaian memakai `ls` pola + grep inventory.
