# SKILLS-FEATURE-EXPANSION — Pemindaian Skill untuk 30-Feature Expansion BacaBareng

Tanggal: 2026-12-06 ~21:05 WIB. Koordinator pemindaian skill.
Tujuan: cari SELURUH skills di workspace yang cocok untuk tugas **BacaBareng
30-Feature Expansion & Anime/Drama Ecosystem** (`TASK_1.md` + `TASK_2.md`,
dibuat oleh ANDIKA sendiri), SEBELUM Stage 1–10 dimulai.
Tidak ada kode produksi diubah, tidak ada Stage dimulai — hanya pemindaian +
laporan ini.

## 0. Yang dibaca dulu (sebelum pemindaian)

| Dokumen | Isi kunci yang dipakai |
|---|---|
| `~/workspace/user/files/TASK_1.md` | 30 fitur F01–F30, Stage 1–10, 10 agen (auditor s.d. koordinator); aturan: jangan anggap fitur hilang sebelum cek kode; provider resmi saja; migrasi Room eksplisit, jangan reset DB; `./gradlew spotlessCheck / testDebugUnitTest / check / assembleDebug`. |
| `~/workspace/user/files/TASK_2.md` | Blueprint 15 agen (Agent 00–14), matriks dependensi, Stage 0–10 (baseline → provider validation → arsitektur → persistensi → adapter → manga → anime → drama → unified → hardening → release), Wave A–F, template acceptance F01–F30. |
| `~/workspace/BacaBareng/AGENTS.md` | Kotlin + Jetpack Compose multi-modul; `./gradlew check` sebelum commit; jangan skip/disable check; jangan sentuh `gradle/` kecuali diminta; 1 concern per commit, judul imperatif ≤72 karakter; jangan buka PR; jangan bicara atas nama user ke maintainer. |
| `~/workspace/BacaBareng/docs/SKILLS-REBRAND.md` | Pola laporan ini; 265.142 SKILL.md di disk (skills-all 263.487 + mdskills 1.655); skill yang sudah dibaca penuh ronde rebrand (18 SKILL.md + 8 pengganti) — **tidak dibaca ulang**, dirujuk di §2.5. |
| `~/workspace/BacaBareng/docs/SKILLS-DESIGN.md` | Pola laporan ini; 42 SKILL.md dibaca penuh ronde desain (Stitch google-labs 24, Android resmi 42/42, Material 3/Compose) — **tidak dibaca ulang**, dirujuk di §2.1–2.2. |

## 1. Angka — diperiksa vs dibaca (terverifikasi dari disk ronde ini)

### 1a. Kandidat yang diperiksa ronde ini

| Lapisan | Yang diperiksa | Hasil |
|---|---|---|
| `skills-all/openclaw-easy/learned/` — daftar parent (41 skill) | cek keberadaan `SKILL.md` + hitung baris | **40 ADA, 1 HILANG** (`security-threat-model` TIDAK ADA di sini — adanya di `mdskills/learned/`, lihat §2.4) |
| `mdskills/learned/` — daftar tugas (22 entri) | cek `SKILL.md` / `SOURCE-SKILL.md` / `INFO.md` | **7 punya SKILL.md**, 13 hanya `INFO.md` (metadata listing, tanpa isi skill), 2 `performance-testing-review-*` hanya `INFO.md` |
| `skills-all/6769skills/learned/android__skills__*` | `ls -d` | **42/42 ADA** (dikonfirmasi ulang; nama lengkap di §2.1) |
| `skills-all/6769skills/learned/google-labs-code__stitch-skills__*` | `ls -d` | **24 ADA** (sudah dibaca ronde desain; tidak dihitung ulang) |
| `skills-all/openclaw-easy/learned/` — `ls -d` pola target | `compose* jetpack* room* i18n* localization* accessibility* backup* download* sync* widget* calendar* search* recommendation* analytics* changelog* release*` | **25 cocok** (lihat §2.6); `compose*` / `jetpack*` / `room*` / `i18n*` / `localization*` / `widget*` / `recommendation*` / `changelog*` = **0** |
| `~/workspace/custom-skills/` | cek 5 skill | 5 ADA (4 dengan SKILL.md; `android_phase_ci_verification` + `stitch-ui` + `firebase-mcp` tanpa frontmatter `name:`/`description:` di file — isi dibaca penuh) |
| Repo BacaBareng | `.agents/skills`, `.claude/skills` | **TIDAK ADA** — tidak ada skill di dalam repo; acuannya `AGENTS.md` + `docs/` (§0) |
| Grep provider di semua `skills-all/*/inventory.md` | `anilist\|kitsu\|tmdb\|tvmaze\|shikimori\|bangumi\|mangabaka` | **1 file cocok**: `agent-skills-app/inventory.md` — baris `tmdb` (skill ADA, §2.3); sisanya 0 |
| Grep provider di `mdskills/inventory.md` | sama | **2 baris**: `Wizzy MCP Tmdb` (baris 311) + `AniList MCP Server` (baris 1225) — keduanya **listing MCP server, bukan SKILL.md** (§5) |

### 1b. Dibaca penuh ronde ini (16 SKILL.md unik)

| Kelompok | Dibaca penuh | Catatan |
|---|---|---|
| `mdskills/learned/` | 6 | `architecture` (65 baris), `security-threat-model` (81), `security-auditor-skill` (177), `design` (299), `design-orchestration` (200), `workflow-orchestration-patterns` (340) |
| `6769skills` Android resmi | 5 | `glance-canonical-layouts` (251), `glance-appwidget-updates-and-memory` (198), `testing-setup` (209), `android-profiler` (57), `anr-audit-and-fix` (35) |
| `agent-skills-app/learned/` | 1 | `tmdb` (sundial-org, 100 baris) — **temuan baru ronde ini** |
| `openclaw-easy/learned/` | 3 | `backups` (63), `analytics` (48), `sync` (44) |
| `custom-skills/` | 1 | `android_phase_ci_verification` (59) |
| **Total ronde ini** | **16** | — |
| Sudah dibaca ronde rebrand/desain (tidak dihitung ulang) | 18 SKILL.md + 8 pengganti (rebrand) + 42 (desain) | SKILLS-REBRAND.md §1c, SKILLS-DESIGN.md §1c |

### 1c. Hanya dicek judul/frontmatter (bukan baca penuh — JANGAN pakai tanpa baca dulu)

- `openclaw-easy/learned/`: 41 skill diverifikasi keberadaan + jumlah baris; deskripsi
  frontmatter dibaca untuk ~30 di antaranya (lihat §2.3). Isi penuh **belum** dibaca.
- `6769skills` Android: 42 nama diverifikasi; frontmatter dibaca untuk 4 tambahan
  (`navigation-event` 309, `wear-widgets` 175, `android-permissions-security` 621,
  `android-intent-security` 573); isi penuh **belum** dibaca kecuali 5 di §1b.
- `mdskills/learned/`: 15 entri hanya `INFO.md` — **bukan skill yang bisa dibaca**,
  hanya metadata listing (judul + deskripsi 1–2 kalimat + sumber). Dirinci di §2.4.
- `openclaw-easy/learned/` pola target: `accessibility-toolkit` (175),
  `calendar-skill` (64), `calendar-manager` (103), `download-tools` (40),
  `download-anything` (139), `search-2` (203), `release-coordination-toolkit` (32),
  `notification` (101) — frontmatter saja.

### 1d. Ringkasan relevansi

| Kategori | Jumlah |
|---|---|
| Kandidat diperiksa ronde ini (unik, semua lapisan) | ~150 |
| Dibaca penuh ronde ini | 16 |
| Relevan untuk TASK_1/2 (termasuk yang dibaca ronde sebelumnya) | **~55 skill** (§2) |
| Relevan + dibaca penuh (ronde ini atau sebelumnya) | ~30 |
| Relevan tapi HANYA frontmatter/judul (baca penuh sebelum dipakai) | ~25 |
| Tidak relevan / menyesatkan (dicatat di §2.6) | ~12 |

## 2. Skill relevan — per kelompok

Path relatif `~/workspace/` kecuali disebutkan lain. `name` + `description`
dikutip dari frontmatter SKILL.md (1 baris, dipotong bila panjang).

### 2.1 Skill Android resmi Google — `skills-all/6769skills/learned/android__skills__*` (42/42 ADA)

Dibaca penuh ronde desain (SKILLS-DESIGN.md §2A): `jetpack-compose-performance`
(193), `migrate-xml-views-to-jetpack-compose` (124), `edge-to-edge` (426),
`navigation-3` (119). Dibaca penuh ronde ini: `testing-setup` (209),
`glance-canonical-layouts` (251), `glance-appwidget-updates-and-memory` (198),
`android-profiler` (57), `anr-audit-and-fix` (35). Sisanya (nama terverifikasi,
isi belum dibaca): `adaptive`, `agp-9-upgrade`, `android-cli`,
`android-for-cars-parked-apps`, `android-intent-security` (573),
`android-jni-security`, `android-permissions-security` (621), `appfunctions`,
`camerax`, `credential-holder`, `credential-issuer`, `credential-verifier`,
`display-glasses-with-jetpack-compose-glimmer`, `engage-sdk-integration`,
`ink-app-builder`, `ink-custom-brush-builder`, `ios-to-android`,
`leanback-to-compose-tv-migration`, `litert-lm`, `litert-runtime`,
`media3-cast-integration`, `ml-kit-genai-prompt-api`, `mlkit-agent-api`,
`navigation-event` (309), `phone-number-verification`,
`play-billing-library-version-upgrade`, `play-policy-insights`,
`projected-hardware`, `r8-analyzer`, `restore-credentials`, `verified-email`,
`wear-compose-m3`, `wear-widgets` (175).

| # | Skill | Path | Isi kunci / dipakai untuk |
|---|---|---|---|
| 1 | jetpack-compose-performance | `skills-all/6769skills/learned/android__skills__jetpack-compose-performance/SKILL.md` | Audit performa Compose 7 kategori; `computedStateOf` vs `derivedStateOf`; lazy item wajib `key` primitif + `contentType`. → Agent 13, F06/F26/F29, Stage 9. |
| 2 | testing-setup | `.../android__skills__testing-setup/SKILL.md` | Strategi testing Android: unit/UI/screenshot/E2E, fakes, in-memory DB, navigasi. **Peringatan isi**: Step 2 menyarankan install Hilt bila tanpa DI — **JANGAN diikuti**; BacaBareng pakai Metro + Injekt, bukan Hilt (DECISIONS.md). → Agent 12, Stage 9/10. |
| 3 | glance-canonical-layouts | `.../android__skills__glance-canonical-layouts/SKILL.md` | Widget home screen Jetpack Glance: 10 layout kanonik (action/check list, image grid, search toolbar, snap scrolling…), wajib Glance 1.2.0+, `SizeMode.Exact`, register receiver di Manifest. → Agent 07/10, **F29**, Stage 8. |
| 4 | glance-appwidget-updates-and-memory | `.../android__skills__glance-appwidget-updates-and-memory/SKILL.md` | Update state widget, batas memori bitmap RemoteViews (`6*W*H`), downsampling, `updateAppWidgetState` + `updateAll`, WorkManager, FileProvider. → Agent 07/10, **F29**, Stage 8. |
| 5 | android-profiler | `.../android__skills__android-profiler/SKILL.md` | Rekam/analisis Perfetto: jank, ANR, startup, memori, baterai. Indeks ke orchestrator `references/`. → Agent 13, Stage 9. |
| 6 | anr-audit-and-fix | `.../android__skills__anr-audit-and-fix/SKILL.md` | Audit risiko ANR statis + diagnosis stack dump; hanya perbaiki `APP_DEFECT`/`APP_RESOURCE_OVERLOAD`. → Agent 13, Stage 9. |
| 7 | edge-to-edge | `.../android__skills__edge-to-edge/SKILL.md` | `enableEdgeToEdge()`, insets via `Scaffold` (satu cara saja). → Agent 10, Stage 6. |
| 8 | navigation-3 | `.../android__skills__navigation-3/SKILL.md` | Migrasi Navigation 2→3, type-safe, deep link, scene. → Agent 10, Stage 6/8 (F25/F26). |
| 9 | navigation-event | `.../android__skills__navigation-event/SKILL.md` | Back gesture + Predictive Back. Hanya frontmatter dibaca. → Agent 10. |
| 10 | migrate-xml-views-to-jetpack-compose | `.../android__skills__migrate-xml-views-to-jetpack-compose/SKILL.md` | Migrasi XML→Compose 10 langkah, jaga paritas visual. → Agent 10 (bila ada sisa View). |
| 11 | android-permissions-security | `.../android__skills__android-permissions-security/SKILL.md` | Audit permission + IPC. Hanya frontmatter dibaca. → Agent 11, Stage 9 (F16 notifikasi, F04 download). |
| 12 | android-intent-security | `.../android__skills__android-intent-security/SKILL.md` | Audit Intent + keamanan komponen. Hanya frontmatter dibaca. → Agent 11. |
| 13 | agp-9-upgrade | `.../android__skills__agp-9-upgrade/SKILL.md` | Upgrade AGP 9. Hanya nama diverifikasi. → Agent 01/12 bila Gradle disentuh (TASK_2 melarang kecuali perlu). |

### 2.2 Stitch / Material 3 / Compose (sudah dibaca penuh ronde desain — dirujuk, tidak diulang)

| Skill | Path | Dipakai untuk |
|---|---|---|
| design-md (`stitch::design-md`) | `skills-all/6769skills/learned/google-labs-code__stitch-skills__design-md/SKILL.md` | Ekstrak DESIGN.md dari proyek Stitch → Stage 6 (Agent 10). |
| generate-design (`stitch::generate-design`) | `.../google-labs-code__stitch-skills__generate-design/SKILL.md` | Generate layar Stitch baru (anime/drama/library) → Agent 10. |
| stitch-loop, manage-design-system, extract-design-md | `.../google-labs-code__stitch-skills__*/SKILL.md` | Loop desain + design system Stitch → Agent 10. |
| material-3-expressive, material-3 | `skills-all/agentskillsforall/learned/albermonte-android-skills__material-3-expressive/SKILL.md`, `.../hamen-material-3-skill__material-3/SKILL.md` | Token MD3, audit kepatuhan 0–100 → Agent 10, Stage 6. |
| modern-jetpack-compose | `skills-all/agentskillsforall/learned/anhvt52-jetpack-compose-skills__modern-jetpack-compose/SKILL.md` | Review Compose modern (MVVM + UDF, StateFlow) → Agent 02/07/10. |
| mobile-android-design | `skills-all/ui-skills/learned/wshobson-mobile-android-design/SKILL.md` | MD3 + Compose native adaptif → Agent 10. |
| figma-implement-design | `skills-all/6769skills/learned/openai__skills__figma-implement-design/SKILL.md` | Figma→kode (butuh Figma MCP — **tidak ada konektor Figma** di workspace). → Agent 10, opsional. |

### 2.3 Skill TMDB — temuan baru ronde ini

| Skill | Path | Isi kunci / dipakai untuk |
|---|---|---|
| tmdb | `skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-tmdb/SKILL.md` | **Dibaca penuh (100 baris).** `name: tmdb`, "Search movies/TV, get cast, ratings, streaming info, and personalized recommendations via TMDb API." CLI Python (`uv run scripts/tmdb.py search/movie/tv/where/trending/recommend/discover/watchlist/suggest/pref`); butuh `TMDB_API_KEY` (gratis di themoviedb.org); limit free tier **40 req / 10 detik**; watch provider per region; rekomendasi gabung data TMDb + preferensi + riwayat Plex. → Agent 05/09, **F19/F23 (drama/TV catalog), F27, F30 (streaming availability)**. **Batasan**: ini skill agen-CLI, BUKAN library Android — untuk dipakai di aplikasi harus diadaptasi jadi provider adapter (Retrofit/ktor) lewat `custom_connector_setup`; jangan panggil script Python dari aplikasi. TMDb = film/TV, bukan anime khusus (anime hanya lewat kategori TV). |

### 2.4 `skills-all/openclaw-easy/learned/` — 40 ADA (keberadaan + baris terverifikasi; isi penuh belum dibaca kecuali disebut)

| Skill | Baris | Description (frontmatter, 1 baris) | Dipakai untuk |
|---|---|---|---|
| android | 264 | "Builds, debugs, ships, and hardens Android apps: Gradle, Jetpack Compose, XML Views, ADB, and the Play release path." | Agent 01/02/12/13 — semua stage implementasi. |
| kotlin | 178 | (multi-baris, Kotlin idiomatik) | Semua agen implementasi. |
| anime | 92 | "CLI for AI agents to search and lookup anime info for their humans. Uses Jikan (unofficial MyAnimeList API). No auth required." | Agent 03/09 — riset katalog anime F11/F13/F17; **hanya riset agen**, bukan adapter aplikasi; Jikan = API tidak resmi MAL. |
| mal-lookup | 47 | "Direct MyAnimeList lookup tool. Bypasses Jikan/API issues by using MAL's internal endpoints." | Agent 09/04 — F12. **⚠️ PERINGATAN (§6): endpoint internal MAL, berpotensi melanggar ToS; JANGAN dipakai tanpa review legal Agent 09/11.** |
| api-design | 523 | "REST API design patterns including resource naming, status codes, pagination, filtering, error responses, versioning, and rate limiting." | Agent 03–06/09 — Stage 4 adapter. |
| api-integration | 130 | Integrasi REST/GraphQL + manajemen autentikasi API. | Agent 03–06 — Stage 4. |
| api-rate-limiting | 260 | "Rate limiting algorithms, implementation strategies, HTTP conventions, tiered limits, distributed patterns, and client-side handling." | Agent 03–06/13 — Stage 4/9 (F04, F06, F26). |
| api-security | 449 | (frontmatter kosong di grep; isi belum dibaca) | Agent 11 — Stage 4/9. Baca penuh sebelum dipakai. |
| architecture | 78 | (deskripsi belum diambil; isi belum dibaca) | Agent 00/01 — Stage 2/3. |
| architecture-decision-records | 297 | (deskripsi belum diambil) | Agent 00/01 — ADR Stage 2/3. |
| architecture-diagram | 243 | "AI architecture diagram generator supporting Mermaid charts… system architecture, ER diagram, flowchart…" | Agent 00/01/14 — Stage 2/3, diagram Mermaid. |
| architecture-patterns | 355 | (deskripsi belum diambil) | Agent 01 — Stage 3. |
| multi-agent-coordinator | 159 | (deskripsi belum diambil) | Agent 00 — orkestrasi 15 agen. |
| multi-agent-orchestration | 517 | (deskripsi belum diambil) | Agent 00. |
| multi-agent-dev-team | 337 | "2-agent collaborative software development workflow for OpenClaw" | Agent 00. |
| multi-agent-collaboration | 67 | (deskripsi multi-baris) | Agent 00. |
| multi-agent-roles | 391 | (deskripsi belum diambil) | Agent 00. |
| workflow | 96 | (deskripsi belum diambil) | Agent 00 — Stage 0–10. |
| workflow-patterns | 339 | (deskripsi belum diambil) | Agent 00. |
| workflow-decomposer | 154 | "工作流任务拆解与模型编排" (dekomposisi workflow + orkestrasi model) | Agent 00 — pecah Stage jadi milestone. |
| oauth | 84 | "Implement OAuth 2.0 and OpenID Connect flows securely." | Agent 04/11 — F12 tracker auth, Stage 4/9. |
| oauth-helper | 254 | (deskripsi multi-baris) | Agent 04/11 — F12. |
| legal | 97 | "Think through any legal situation like a lawyer. Issue spotting, jurisdiction, risk assessment, actionable conclusions." | Agent 09/11 — Stage 1/4, review ToS provider + scraper. |
| legal-advisor | 28 | "Generate legal templates for labor, consumer, rental, and traffic disputes…" | Agent 09/11 — pendukung `legal` (template sengketa, bukan nasihat ToS). |
| mermaid | 108 | (deskripsi belum diambil) | Agent 01/14 — diagram Stage 3/10. |
| mermaid-architect | 36 | "Generate beautiful, hand-drawn Mermaid diagrams with robust syntax (quoted labels, ELK layout)." | Agent 01/14. |
| mermaid-diagram | 65 | (deskripsi belum diambil) | Agent 01/14. |
| design | 151 | (deskripsi belum diambil) | Agent 10 — Stage 6. |
| design-md | 275 | (deskripsi belum diambil) | Agent 10 — DESIGN.md Stitch. |
| design-system | 135 | "Build design systems with tokens, components, and documentation that scale across teams and products." | Agent 10 — Stage 6. |
| design-system-creation | 266 | "Complete workflow for creating distinctive design systems from scratch…" | Agent 10. |
| design-system-patterns | 295 | "Foundational design system architecture — token hierarchies, theming infrastructure, token pipelines, and governance." | Agent 10. |
| notification | 101 | "Manage terminal notifications with scheduling, filtering, and delivery tracking." | Agent 04/06 — **F16 airing notifications**: prinsip penjadwalan + dedup; implementasi Android tetap pakai WorkManager + `POST_NOTIFICATIONS` (bukan skill ini secara harfiah). |
| performance-profiler | 41 | (deskripsi belum diambil) | Agent 13 — Stage 9. |
| performance-tuning | 111 | "Deep performance tuning workflow—goals and measurement, profiling, hotspots, caching and concurrency trade-offs…" | Agent 13 — Stage 9. |
| sql | 224 | (deskripsi multi-baris) | Agent 08 — Stage 3/5 (Room/SQLite). |
| sqlite | 77 | "Use SQLite correctly with proper concurrency, pragmas, and type handling." | Agent 08 — Stage 3/5. |
| test-driven-development | 213 | (deskripsi multi-baris) | Agent 12 — Stage 9/10. |
| testing-patterns | 388 | "Unit, integration, and E2E testing patterns with framework-specific guidance." | Agent 12 — Stage 9/10. |
| stitch-ui-designer | 69 | "Design, preview, and generate UI code using Google Stitch (via MCP)…" | Agent 10 — Stage 6. |
| security-audit | 102 | "Comprehensive security auditing for Clawdbot deployments. Scans for exposed credentials, open ports, weak configs…" | Agent 11 — Stage 9 (fokus deployment Clawdbot; pakai prinsipnya, bukan harfiah). |
| security-best-practices | 133 | "Review code with secure-by-default standards, prioritize exploitable risks, and deliver minimal-diff fixes with evidence and regression checks." | Agent 11 — Stage 9. |
| **security-threat-model** | — | **HILANG di `openclaw-easy/learned/`** (koreksi terhadap daftar parent). Yang ADA: `mdskills/learned/security-threat-model/SKILL.md` (81 baris, dibaca penuh §2.5). | Agent 11. |

### 2.5 `mdskills/learned/` — 7 SKILL.md (6 dibaca penuh ronde ini; `android` sudah dibaca ronde rebrand)

| Skill | Baris | Status | Dipakai untuk |
|---|---|---|---|
| android | 950 | Dibaca penuh ronde rebrand (SKILLS-REBRAND.md §2) — **acuan utama Material 3 + Compose** (kontras ≥4,5:1, touch ≥48dp, 15 peran tipografi) | Agent 10 — Stage 6/8. |
| architecture | 65 | **Dibaca penuh ronde ini.** Framework keputusan arsitektur: requirements → trade-off → ADR; "Simplicity is the ultimate sophistication"; referensi `context-discovery.md`, `trade-off-analysis.md`, `pattern-selection.md`. | Agent 00/01 — Stage 2/3; dukung TASK_1 "hindari abstraksi spekulatif". |
| design | 299 | **Dibaca penuh ronde ini.** Virtual design team (Manager + 7 peran + agen a11y/QA/Figma); plugin `design-studio`; output HTML/Figma; **bukan Compose-native** — adaptasi manual ke Compose. | Agent 10 — Stage 6 (tim desain untuk 8 area UI). |
| design-orchestration | 200 | **Dibaca penuh ronde ini.** Meta-skill routing: brainstorming wajib → risk assessment → eskalasi kondisional → execution readiness check; **larang implementasi tanpa desain tervalidasi**. | Agent 00 — Stage 1/2 (gate sebelum Stage 3+); cocok dengan TASK_2 "no implementation until provider risks accepted". |
| workflow-orchestration-patterns | 340 | **Dibaca penuh ronde ini.** Orkestrasi Temporal: Saga + kompensasi, entity workflow, fan-out/fan-in, idempotensi, retry/backoff. **Konteksnya distributed systems/Temporal — bukan Android**; yang bisa dipakai: pola Saga/kompensasi (rollback milestone), idempotensi (update progres F07/F14), retry policy. Jangan import Temporal. | Agent 00/08 — Stage 2/7 (rollback, sync idempotent). |
| security-auditor-skill | 177 | **Dibaca penuh ronde ini.** `name: security-auditor`. DevSecOps + OWASP + IDOR + supply chain + compliance (GDPR/HIPAA/PCI-DSS/SOC 2); trace data flow lintas trust boundary; prioritaskan severity + remediation. | Agent 11 — Stage 9 (audit penuh sebelum release). |
| security-threat-model | 81 | **Dibaca penuh ronde ini.** Threat modeling berbasis repo: trust boundary, aset, abuse path, likelihood×impact, mitigasi ke lokasi konkret; output `<repo>-threat-model.md`. | Agent 11 — Stage 1/9 (threat model provider/auth/token/sync). |

**Hanya `INFO.md` (metadata listing, TANPA isi skill — jangan diklaim dibaca):**
`architecture-decision-records`, `architecture-patterns`, `design-md`,
`gradle-mcp-server` (SOURCE-README ada, 167 baris, dibaca ronde rebrand;
**deprecated** — jangan pakai untuk Gradle baru), `orchestrate`,
`performance-engineer-skill`, `performance-profiling`,
`test-driven-development`, `testing-patterns` (SOURCE-SKILL.md ada — belum dibaca),
`workflow`, `workflow-patterns`, `security-best-practices`, `test-automator-skill`,
`test-fixing` (deskripsi INFO: "Run tests and systematically fix all failing
tests using smart error grouping" — judul saja), `performance-testing-review-ai-review`,
`performance-testing-review-multi-agent-review` (deskripsi INFO: AI code review +
static analysis — judul saja). Bila salah satunya dibutuhkan, unduh dulu isi
skill aslinya dari `source_url` di INFO.md (atau pakai padanan `openclaw-easy`
di §2.3 yang sudah ada SKILL.md-nya).

### 2.6 `openclaw-easy/learned/` — hasil `ls -d` pola target (25 cocok)

| Pola | Ditemukan | Relevansi |
|---|---|---|
| `accessibility-toolkit` (+ `accessibility-toolkit-1-0-0`) | 175 baris; "Friction-reduction patterns for agents helping humans with disabilities. Voice-first workflows…" | **Sebagian** — Agent 10, a11y Stage 6/8; konteksnya voice-first/smart home, bukan audit WCAG Compose. Pakai prinsipnya saja. |
| `analytics`, `analytics-and-advisory-intelligence`, `analytics-tracking-2` | `analytics` 48 baris, **dibaca penuh**: privacy-first analytics (Umami/Plausible/PostHog), GDPR consent, jangan track PII, rate limit + backoff 429. | **Sebagian** — Agent 02, F02 Reading Statistics: prinsip privacy-first + local-first cocok; tool-nya web (Umami/PostHog), **bukan** analytics Android. Jangan pasang SDK analytics tanpa persetujuan owner. |
| `backups` | 63 baris, **dibaca penuh**: 3-2-1 rule, restore test wajib, jangan backup DB hidup via copy file, enkripsi sebelum upload, dokumentasi restore. | Agent 08 — Stage 3/9, kompatibilitas backup/restore (`.tachibk`); prinsip generik, adaptasi ke Room/SQLite + WorkManager. |
| `calendar*` (7) | `calendar-skill` 64 ("Calendar Management — Google Calendar, Outlook & Exchange"), `calendar-manager` 103 (Bahasa Mandarin, Google Calendar), `calendar-extractor`, `calendar-hold-sync`, `calendar-reminder(s)`, `calendar-scheduling` | **Hati-hati — BUKAN kalender musiman anime/drama.** Ini skill kalender pengguna (Google/Outlook). Hanya pola penjadwalan/timezone-nya yang relevan untuk F13/F21; kalender rilis anime/drama dibangun dari data provider (AniList/TMDB), bukan dari Google Calendar. |
| `download-anything` (139), `download-tools` (40) | `download-tools`: "CLI download tools for YouTube and WeChat" | **TIDAK relevan** — F04 Download Manager adalah unduhan chapter manga dari sumber resmi app, bukan YouTube/WeChat. Jangan dipakai. |
| `release-coordination-toolkit` (32) | "Release-day coordination helpers for cutover, verification, and rollback readiness." | **Sebagian** — Agent 14, Stage 10 (checklist release/rollback). |
| `search-2` (203), `search-cluster`, `search-memory`, `search-openclaw-docs`, `search-reddit`, `search-with-tavily`, `search-x`, `searchbar`, `searching-assistant` | `search-2`: "Search the web using Tavily's LLM-optimized search API." | **Riset saja** — Agent 09 (riset provider Stage 1/4); bukan implementasi Universal Search F26 (itu di aplikasi, pakai debounce + pagination + dedup). |
| `sync` (44) | **Dibaca penuh**: rsync/rclone file sync, `--dry-run`, checksum, unison bidirectional. | **Hati-hati — BUKAN sync progres baca.** Ini sinkronisasi file/direktori. Hanya prinsip konflik + verifikasi checksum yang bisa dipinjam untuk F07; sync progres aplikasi butuh desain sendiri (Agent 08, backend/Firebase). |
| `compose*`, `jetpack*`, `room*`, `i18n*`, `localization*`, `widget*`, `recommendation*`, `changelog*` | **0** | Gap — lihat §5. (i18n ada di `mdskills/learned/i18n-localization`, sudah dibaca ronde rebrand.) |

### 2.7 Custom skills + system skills (workspace)

| Skill | Path | Dipakai untuk |
|---|---|---|
| android_phase_ci_verification | `~/workspace/custom-skills/android_phase_ci_verification/SKILL.md` (59 baris, **dibaca penuh**) | **WAJIB untuk semua agen sebelum push** (Agent 00/12, Stage 9/10): sweep pre-push (hitung ulang test dari disk, sweep `when` exhaustive, rantai migrasi, kontrak nullability), query CI SHA penuh 40 karakter, kutip TOTAL/FAILURES dari log, jangan weaken test. |
| stitch-ui | `~/workspace/custom-skills/stitch-ui/SKILL.md` (49) | Agent 10 — Stitch MCP (18 tool). |
| firebase-mcp | `~/workspace/custom-skills/firebase-mcp/SKILL.md` (57) | Agent 08 — kandidat backend sync F07 (Firestore/Auth/Storage via MCP); verifikasi status konektor dulu. |
| patch | `~/workspace/custom-skills/patch/SKILL.md` (18) | **Tidak relevan** (game browser Patch + Blender). |
| roblox | `~/workspace/custom-skills/roblox/SKILL.md` (27) | **Tidak relevan**. |
| custom_connector_setup (system) | `/opt/muse/skills/custom-connector-setup/SKILL.md` | **Kunci Stage 4** — bangun konektor resmi AniList/Kitsu/TMDB/TVmaze/Shikimori/Bangumi via API/MCP (Agent 09). |
| documents (system) | `/opt/muse/skills/documents/SKILL.md` | Agent 14 — dokumen/laporan `docs/feature-expansion/`. |
| goals (system) | `/opt/muse/skills/goals/SKILL.md` | Agent 00 — lacak milestone Wave A–F sebagai goal bila owner minta. |

### 2.8 Sudah dibaca ronde sebelumnya — dirujuk (tidak dihitung ulang)

- Rebrand: `mdskills/learned/i18n-localization` (179, lokalisasi — Agent 10,
  Stage 6/8, 68 locale tersisa), `mobile-security-coder` (190, Agent 11),
  `cursor-android-jetpack-compose` (90, Agent 02/10), `android-remote-control-mcp`
  (Agent 13, device testing), `ui-ux-pro-max` (386), `mobile-design` (284),
  `theme-factory` (59), `ui-ux-designer` (209) — Agent 10.
- Desain: 42 SKILL.md (§1b SKILLS-DESIGN.md), termasuk seluruh keluarga Stitch
  google-labs (24) dan Material 3/Compose (§2.2 di atas).

## 3. Pemetaan skill → agen TASK_2 (Agent 00–14)

| Agen | Skill utama (baca dulu) | Skill pendukung |
|---|---|---|
| 00 Principal Coordinator | multi-agent-coordinator, multi-agent-orchestration, multi-agent-roles, workflow, workflow-patterns, workflow-decomposer, design-orchestration, architecture (mdskills) | android_phase_ci_verification, architecture-decision-records, documents, goals |
| 01 Inventory / Architecture Auditor | android (openclaw-easy), architecture (mdskills), architecture-patterns, architecture-diagram, mermaid-architect | kotlin, agp-9-upgrade, gradle-mcp-server (deprecated — hati-hati) |
| 02 Manga/Library (F01–F10) | android, kotlin, modern-jetpack-compose, jetpack-compose-performance | analytics (prinsip privacy-first, F02), sql/sqlite (via Agent 08), design-system |
| 03 Anime Catalog (F11/F13/F17) | anime (Jikan — riset), api-design, api-integration, api-rate-limiting | tmdb (bukan anime khusus — pendukung), architecture-patterns |
| 04 Anime Tracking (F12/F14–F16) | oauth, oauth-helper, api-rate-limiting, notification | mal-lookup ⚠️ (§6), security-best-practices |
| 05 Drama Catalog (F19/F23) | **tmdb** (TV/drama + streaming availability), api-design, api-integration, api-rate-limiting | legal (ToS/region), custom_connector_setup |
| 06 Drama Tracking (F20–F22/F24) | notification, oauth-helper | api-rate-limiting, security-best-practices |
| 07 Unified Library/Search (F25/F26/F28/F29) | **glance-canonical-layouts, glance-appwidget-updates-and-memory** (F29), navigation-3, modern-jetpack-compose | jetpack-compose-performance (F26), design-system |
| 08 Persistence/Migration/Sync | sql, sqlite, **backups** (prinsip restore-test), workflow-orchestration-patterns (idempotensi/Saga) | firebase-mcp (kandidat backend F07), sync (prinsip saja — bukan file sync) |
| 09 Provider/API Research | **tmdb**, anime (Jikan), api-design, api-security, legal, custom_connector_setup, search-2 (riset web) | mal-lookup ⚠️ (§6); MCP leads: AniList MCP Server, Wizzy MCP Tmdb (§5) |
| 10 UI/UX/Compose/A11y/L10n | android (mdskills 950 — acuan utama), material-3, material-3-expressive, mobile-android-design, design (mdskills), design-system*, stitch-ui, stitch-ui-designer, design-md, generate-design | accessibility-toolkit (prinsip), i18n-localization (ronde rebrand), edge-to-edge, navigation-event, migrate-xml-views-to-jetpack-compose |
| 11 Security/Privacy/Threat | **security-auditor-skill, security-threat-model** (mdskills, dibaca penuh), security-audit, security-best-practices, oauth, legal | android-permissions-security, android-intent-security (frontmatter saja), api-security |
| 12 Test Engineering / QA Gate | **testing-setup** (6769skills), test-driven-development, testing-patterns, **android_phase_ci_verification** (WAJIB) | test-fixing (judul saja — INFO.md), performance-testing-review-* (judul saja) |
| 13 Performance/Reliability | jetpack-compose-performance, **android-profiler, anr-audit-and-fix**, performance-profiler, performance-tuning | performance-engineer-skill / performance-profiling (INFO.md saja) |
| 14 Docs/Release/Attribution | documents, mermaid, mermaid-architect, mermaid-diagram, architecture-diagram, release-coordination-toolkit | legal (lisensi/attribution), design-md |

## 4. Pemetaan skill → Stage 0–10 dan fitur F01–F30

| Stage | Skill yang dipakai |
|---|---|
| Stage 0 Baseline | android, kotlin, architecture (mdskills), android_phase_ci_verification |
| Stage 1 Provider validation | legal, api-design, api-security, tmdb, anime, custom_connector_setup, security-threat-model |
| Stage 2 Arsitektur/kontrak | architecture (mdskills), architecture-patterns, architecture-decision-records, architecture-diagram, mermaid-architect, design-orchestration, workflow-orchestration-patterns (pola saja) |
| Stage 3 Persistensi | sql, sqlite, backups, workflow-orchestration-patterns (idempotensi), firebase-mcp (kandidat) |
| Stage 4 Adapter provider | api-design, api-integration, api-rate-limiting, api-security, oauth, oauth-helper, tmdb, custom_connector_setup |
| Stage 5 Manga/library | android, kotlin, modern-jetpack-compose, jetpack-compose-performance, analytics (prinsip) |
| Stage 6 Anime | anime, tmdb (pendukung), oauth, notification, api-rate-limiting |
| Stage 7 Drama | **tmdb**, api-design, api-integration, notification |
| Stage 8 Unified | glance-canonical-layouts, glance-appwidget-updates-and-memory, navigation-3, jetpack-compose-performance, design-system* |
| Stage 9 Hardening | security-auditor-skill, security-threat-model, security-best-practices, android-profiler, anr-audit-and-fix, performance-tuning, android-permissions-security, android-intent-security, android_phase_ci_verification |
| Stage 10 Regression/release | testing-setup, test-driven-development, testing-patterns, android_phase_ci_verification, documents, release-coordination-toolkit, mermaid-architect |

| Fitur | Skill paling relevan |
|---|---|
| F01 Smart Discovery | api-design (rekomendasi provider), analytics (prinsip) — **tidak ada skill rekomendasi khusus** (§5) |
| F02 Reading Statistics | analytics (prinsip privacy-first; tool web — adaptasi), sql/sqlite |
| F03 Smart Collections | sql/sqlite, architecture-patterns |
| F04 Advanced Download Manager | api-rate-limiting, android-permissions-security |
| F05 Reading Profiles | design-system-patterns, sql/sqlite |
| F06 Smart Page Preloading | jetpack-compose-performance, api-rate-limiting, performance-tuning |
| F07 Reading Progress Sync | workflow-orchestration-patterns (idempotensi/konflik), firebase-mcp, sql/sqlite; `sync` hanya prinsip |
| F08 Advanced Library Filters | sql/sqlite, jetpack-compose-performance |
| F09 Duplicate Detection | sql, architecture-patterns |
| F10 Metadata Enrichment | api-design, tmdb, anime |
| F11 Anime Catalog | anime (Jikan riset), api-design |
| F12 Anime Tracker Hub | oauth, oauth-helper, mal-lookup ⚠️ |
| F13 Seasonal Anime Calendar | anime, api-design; `calendar-skill` **bukan** (kalender Google) |
| F14 Episode Tracking | sql/sqlite, api-design |
| F15 Anime Watchlist | tmdb (pola watchlist CLI), sql/sqlite |
| F16 Airing Notifications | notification, android-permissions-security |
| F17 Anime Recommendation | anime, api-design — **tidak ada skill engine rekomendasi** (§5) |
| F18 Anime–Manga Relationships | api-design, sql (ID mapping) |
| F19 Drama Catalog | **tmdb** |
| F20 Drama Episode Tracker | sql/sqlite, tmdb (data episode TV) |
| F21 Drama Release Calendar | tmdb (tanggal tayang TV), notification |
| F22 Drama Watchlist | tmdb (pola watchlist), sql/sqlite |
| F23 Drama Provider Integration | **tmdb**, api-design, api-integration, custom_connector_setup, legal |
| F24 Multi-Season Management | tmdb (data season TV), sql/sqlite |
| F25 Unified Library | navigation-3, design-system, architecture-patterns |
| F26 Universal Search | jetpack-compose-performance, api-rate-limiting, sql |
| F27 Cross-Media Recommendations | tmdb (recommend/discover), api-design |
| F28 Unified Activity Timeline | sql/sqlite, design-system |
| F29 Custom Dashboard Widgets | **glance-canonical-layouts, glance-appwidget-updates-and-memory** |
| F30 Multi-Provider Availability | **tmdb** (`where` — streaming availability per region), legal |

## 5. Gap — skill yang TIDAK ADA (jujur)

| Yang dicari | Hasil | Pengganti / rekomendasi |
|---|---|---|
| Skill AniList resmi | **TIDAK ADA SKILL.md.** Hanya listing MCP: `AniList MCP Server` (`anilist-mcp`, github.com/yuna0x0/anilist-mcp) di `mdskills/inventory.md` baris 1225. | Agent 09: sambungkan via `custom_connector_setup` (GraphQL AniList, OAuth) + riset docs resmi anilist.co. Jangan klaim ada skill AniList. |
| Skill Kitsu | **TIDAK ADA** (0 hit di semua inventory + `ls`). | Agent 09: konektor via `custom_connector_setup` (JSON:API Kitsu, OAuth2) + docs resmi kitsu.app. |
| Skill Shikimori | **TIDAK ADA** (0 hit). | Agent 09: konektor via `custom_connector_setup` (REST + OAuth Shikimori) + docs resmi. |
| Skill Bangumi | **TIDAK ADA** (0 hit). | Agent 09: konektor via `custom_connector_setup` (Bangumi API) + docs resmi. |
| Skill TVmaze | **TIDAK ADA** (0 hit). | Agent 09: konektor via `custom_connector_setup` (TVmaze API gratis, tanpa auth untuk dasar) + docs resmi. |
| Skill MangaBaka | **TIDAK ADA** (0 hit). | Agent 09: riset web resmi dulu; bila tidak ada API publik, klasifikasikan "unsupported" di `04-provider-research.md`. |
| Skill Jikan (MAL API) | **TIDAK ADA sebagai skill sendiri.** Yang ada: `anime` (openclaw-easy, Jikan, 92 baris, riset agen) + `mal-lookup` (endpoint internal — ⚠️ §6). | Agent 03/09: pakai `anime` untuk riset; adapter aplikasi Jikan dibangun via `custom_connector_setup` dari docs resmi Jikan. |
| Skill Mihon / Tachiyomi | **TIDAK ADA** (0 hit `mihon\|tachiyomi` di semua inventory; dikonfirmasi ulang ronde rebrand). | Acuan tetap: kode repo BacaBareng sendiri + `AGENTS.md` + `docs/SCRAPER-AUDIT.md` + upstream Mihon (Apache-2.0). |
| Skill Room / Room migration khusus | **TIDAK ADA** (`room*` = 0 di openclaw-easy; 6769skills hanya false positive "classroom/boardroom"). Yang ada: `sql` + `sqlite` (generik) + `testing-setup` Step 7 (in-memory DB test). | Agent 08: pakai `sql`/`sqlite` + docs resmi Room (developer.android.com) + pola migrasi repo sendiri; tulis skill baru bila pola migrasi berulang. |
| Skill Jetpack Compose / Compose khusus (di openclaw-easy) | **TIDAK ADA** (`compose*`/`jetpack*` = 0 di openclaw-easy/learned). Yang ada: `android` (openclaw-easy, 264) + `android` mdskills (950) + keluarga 6769skills (§2.1) + `modern-jetpack-compose` (agentskillsforall). | Cukup — gabungan di atas menutup Compose. |
| Skill i18n/lokalisasi (di openclaw-easy) | **TIDAK ADA** (`i18n*`/`localization*` = 0). Yang ada: `mdskills/learned/i18n-localization` (179, dibaca ronde rebrand). | Agent 10 pakai yang mdskills. |
| Skill widget (di openclaw-easy) | **TIDAK ADA** (`widget*` = 0). Yang ada: Glance resmi 6769skills (§2.1) + `presentation-widget` di repo. | Cukup — Glance resmi lebih baik. |
| Skill recommendation engine | **TIDAK ADA.** `tmdb` punya `recommend`/`discover`/`suggest` (CLI) tapi bukan engine. | Agent 03/07: desain rekomendasi dari data provider + aturan lokal (F01/F17/F27); jangan klaim ada skill engine. |
| Skill scraper legal / tracker hub | **TIDAK ADA.** | Agent 09/11: review `legal` + docs SCRAPER-AUDIT; semua scraper baru wajib lolos review legal sebelum dipakai (§6). |
| Skill changelog / release notes | **TIDAK ADA** (`changelog*` = 0). | Agent 14: ikuti `CHANGELOG.md` repo + `release-coordination-toolkit` (checklist). |
| Skill `security-threat-model` di openclaw-easy | **TIDAK ADA** (koreksi daftar parent) — adanya di mdskills. | Pakai `mdskills/learned/security-threat-model/SKILL.md`. |
| Skill `gradle-mcp-server` (mdskills) | Hanya `INFO.md` + `SOURCE-README.md`; **deprecated** (SKILLS-REBRAND.md). | Jangan pakai; Gradle diaudit manual (Agent 01) + `android` (openclaw-easy). |
| AniList MCP / TMDB MCP sebagai konektor siap pakai | Hanya listing inventory (bukan skill, bukan konektor terpasang). | Agent 09: evaluasi via `custom_connector_setup`; jangan asumsikan MCP server itu sudah terhubung. |

## 6. Peringatan — baca sebelum memakai

1. **mal-lookup — JANGAN pakai tanpa review legal.** `skills-all/openclaw-easy/learned/mal-lookup/SKILL.md`
   (47 baris): "Direct MyAnimeList lookup tool. Bypasses Jikan/API issues by using
   MAL's internal endpoints." Endpoint internal = bypass API resmi; berpotensi
   melanggar ToS MyAnimeList. Agent 09/11 wajib review legal dulu (skill `legal`);
   bila ditolak, pakai Jikan resmi atau OAuth MAL resmi. Jangan rekomendasikan
   tanpa review.
2. **Scraper apa pun** (termasuk yang sudah ada di repo — 9 sumber bawaan,
   `docs/SCRAPER-AUDIT.md`) harus lewat review legal Agent 09/11 sebelum dipakai
   untuk fitur baru (F10/F11/F19/F23). TASK_1/2 melarang scrape provider yang
   melarang scraping atau bypass access control.
3. **TMDB skill butuh `TMDB_API_KEY`** (env, gratis) dan berbentuk CLI Python
   (`uv` + `scripts/tmdb.py`) — bukan library Android. Jangan hardcode key di
   repo (TASK_2 guardrail 8); jangan panggil script dari aplikasi. Adaptasi ke
   adapter Retrofit/ktor lewat `custom_connector_setup`.
4. **`testing-setup` menyarankan Hilt** (Step 2) bila proyek tanpa DI — **JANGAN
   diikuti**: BacaBareng pakai Metro 1.6.1 + Injekt 1.16.1, bukan Hilt (DECISIONS.md;
   0 hit Hilt di repo). Pakai langkah testing-nya, abaikan saran DI-nya.
5. **`sync`, `calendar-skill`, `analytics`, `notification`, `search-2` mudah
   disalahartikan** (§2.6): `sync` = rsync file, bukan sync progres; `calendar-*`
   = Google/Outlook, bukan kalender musiman; `analytics` = Umami/PostHog web,
   bukan analytics Android; `notification` = notifikasi terminal, bukan
   `NotificationManager` Android; `search-*` = riset web, bukan F26.
   Agen wajib baca isi SKILL.md sebelum mengutipnya untuk fitur.
6. **`workflow-orchestration-patterns` = Temporal/distributed systems**,
   bukan orkestrasi agen Android. Yang diambil hanya pola (Saga, idempotensi,
   retry) — jangan import Temporal ke proyek.
7. **15 entri mdskills hanya `INFO.md`** (§2.5) — bukan skill yang bisa
   dijalankan. Jangan tulis "dibaca penuh" untuk yang hanya judulnya dicek.
8. **Token/secret**: tidak ada skill di atas yang boleh dipakai untuk menyimpan
   atau menulis kredensial ke repo. OAuth token via secure storage (TASK_2
   guardrail 8); kunci API via BuildConfig/secret, bukan hardcode.

## 7. Koreksi & temuan baru vs daftar parent

- **TMDB skill ADA** — parent menyatakan "TIDAK ADA tmdb (di learned)" untuk
  `openclaw-easy/learned/` (benar untuk koleksi itu), tetapi skill `tmdb` ADA di
  `skills-all/agent-skills-app/learned/sundial-org-awesome-openclaw-skills-skills-tmdb/SKILL.md`
  (dibaca penuh ronde ini, §2.3). Ini satu-satunya skill provider resmi yang
  ditemukan (film/TV/drama + streaming availability).
- **`security-threat-model` HILANG di `openclaw-easy/learned/`** (parent
  mencantumkannya di sana) — yang ADA adalah `mdskills/learned/security-threat-model/SKILL.md`.
- **AniList MCP Server + Wizzy MCP Tmdb** hanya listing di `mdskills/inventory.md`
  (baris 1225, 311) — bukan SKILL.md, bukan konektor terpasang; dicatat sebagai
  lead konektor di §5.
- **42 skill Android resmi Google terkonfirmasi ulang** (6769skills) + 5 di
  antaranya dibaca penuh ronde ini (testing-setup, 2 Glance, profiler, ANR).
- **Tidak ada skill Room/Compose/Jetpack/i18n/widget/recommendation/changelog
  di `openclaw-easy/learned/`** (pola `ls -d` = 0) — ditutup oleh koleksi lain
  (§2.1, §2.5, §2.8).

## 8. Cara memakai laporan ini

1. Koordinator (Agent 00) membagikan §3 ke tiap agen sebagai "baca dulu" sebelum
   Stage masing-masing; agen membaca penuh skill di kolomnya (yang masih
   frontmatter saja di §1c wajib dibaca penuh dulu).
2. Agent 09 memulai dari §2.3 + §5: TMDB sudah ada skill-nya; AniList/Kitsu/
   Shikimori/Bangumi/TVmaze dibangun via `custom_connector_setup` dari docs resmi.
3. Agent 12 + semua agen: `android_phase_ci_verification` adalah checklist
   wajib sebelum push apa pun (sudah terbukti mencegah gagal unit test di
   perbaikan run 13, commit `0c8c9c81`/`93c91c18`, CI run 47652867675 hijau).
4. Bila pola berulang tanpa skill (migrasi Room, tracker hub, rekomendasi),
   buat skill baru di `~/workspace/custom-skills/` mengikuti template
   `custom_connector_setup` — jangan klaim skill itu sudah ada.
