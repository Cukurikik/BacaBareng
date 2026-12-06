# 00 — Agent Assignments — BacaBareng 30-Feature Expansion

Tanggal: 2026-12-06 ~21:22 WIB. Koordinator: Agent 00.
Aturan: satu pemilik per file; riset boleh paralel; implementasi serial mengikuti
dependency graph di `00-executive-plan.md` §4. Skill per agen: lihat
`docs/SKILLS-FEATURE-EXPANSION.md` §3 (baca penuh skill di kolom masing-masing
sebelum Stage-nya; yang masih frontmatter saja wajib dibaca penuh dulu).

## Agent 00 — Principal Coordinator / Integrator

- **Peran:** orkestrasi, resolusi dependensi, review integrasi, decision log, stop bila
  ada risiko lisensi/keamanan/migrasi/arsitektur yang belum terselesaikan.
- **Skill baca dulu:** multi-agent-coordinator, multi-agent-orchestration,
  multi-agent-roles, workflow, workflow-patterns, workflow-decomposer,
  design-orchestration, architecture (mdskills), android_phase_ci_verification.
- **Memiliki:** `00-executive-plan.md`, `00-agent-assignments.md`,
  `final-implementation-report.md` (Stage 10, bersama 12/14).
- **Tidak boleh:** edit produksi luas; push tanpa persetujuan owner.
- **Status Stage 0:** selesai — dokumen ini + `00-executive-plan.md`.

## Agent 01 — Repository Inventory & Architecture Auditor

- **Peran:** inventaris repo + gap analysis F01–F30 berbasis bukti kode.
- **Skill:** android (openclaw-easy), architecture (mdskills), architecture-patterns,
  architecture-diagram, mermaid-architect, kotlin.
- **Memiliki:** `01-repository-inventory.md`, `02-feature-gap-analysis.md`;
  kontribusi ke `03-ecosystem-architecture.md` (Stage 2).
- **Dependensi:** — (baseline). **Stage:** 0, 2.
- **Status Stage 0:** selesai (368 + 650 baris). Klasifikasi: 1 implemented / 19 partial /
  10 missing. Serahkan ke Agent 02: F08 (filter status di `LibraryViewModel`?) dan
  F10 (perilaku `updateRemote` terhadap field koreksi user) — keduanya tidak mengubah
  status partial.

## Agent 02 — Manga Reading & Library Specialist (F01–F10)

- **Peran:** implementasi fitur manga/library yang disetujui saja; reuse reader, library,
  download, tracking, settings yang ada.
- **Skill:** android, kotlin, modern-jetpack-compose, jetpack-compose-performance,
  analytics (prinsip privacy-first, F02).
- **Memiliki:** `manga-features.md`; file domain manga/library yang ditunjuk koordinator.
- **Dependensi:** 08 (persistensi), 10 (UI). **Stage:** 5 (Wave A didahulukan).
- **Status Stage 0:** belum mulai — menunggu Stage 2/3 untuk fitur yang butuh skema baru;
  F09 jangan dibangun ulang (sudah implemented).

## Agent 03 — Anime Catalog & Metadata Specialist (F11, F13, F17)

- **Peran:** katalog anime, seasonal browsing, input rekomendasi; riset docs + lisensi dulu.
- **Skill:** anime (Jikan — riset saja), api-design, api-integration, api-rate-limiting,
  tmdb (pendukung, bukan anime khusus).
- **Memiliki:** `anime-catalog.md`; file domain/adapter anime katalog yang ditunjuk.
- **Dependensi:** 09 (provider), 08 (data). **Stage:** 4, 6 (Wave B).
- **Status Stage 0:** belum mulai. Catatan: AniList DITAHAN (ToS) sampai izin tertulis.

## Agent 04 — Anime Tracking Specialist (F12, F14, F15, F16)

- **Peran:** tracking anime, progres episode, watchlist, notifikasi airing opt-in.
- **Skill:** oauth, oauth-helper, api-rate-limiting, notification, security-best-practices.
- **Memiliki:** `anime-tracking.md`; file tracking/notifikasi anime yang ditunjuk.
- **Dependensi:** 09 (provider), 08 (data). **Stage:** 4, 6 (Wave B).
- **Status Stage 0:** belum mulai. Catatan: jangan pakai mal-lookup (REJECTED);
  OAuth BacaBareng sendiri wajib sebelum tracker diperluas.

## Agent 05 — Drama Catalog Specialist (F19, F23)

- **Peran:** katalog drama K/J/C/Thai + strategi adapter provider.
- **Skill:** tmdb (TV/drama + streaming availability), api-design, api-integration,
  api-rate-limiting, legal (ToS/region), custom_connector_setup.
- **Memiliki:** `drama-catalog.md` + matriks kapabilitas provider; file katalog drama.
- **Dependensi:** 09 (provider), 08 (data). **Stage:** 4, 7 (Wave C).
- **Status Stage 0:** belum mulai. Urutan provider: TVmaze dulu, TMDB kedua.

## Agent 06 — Drama Tracking Specialist (F20–F22, F24)

- **Peran:** tracking show/season/episode drama, watchlist, kalender rilis, multi-season.
- **Skill:** notification, oauth-helper, api-rate-limiting, security-best-practices.
- **Memiliki:** `drama-tracking.md`; file progres/kalender drama.
- **Dependensi:** 05 (metadata), 08 (data). **Stage:** 7 (Wave C).
- **Status Stage 0:** belum mulai.

## Agent 07 — Unified Library & Search Specialist (F25, F26, F28, F29)

- **Peran:** library lintas media, universal search, timeline aktivitas, dashboard
  konfigurabel — agregasi presentasi, BUKAN model persistensi bersama yang dipaksa.
- **Skill:** glance-canonical-layouts, glance-appwidget-updates-and-memory (F29),
  navigation-3, modern-jetpack-compose, jetpack-compose-performance (F26), design-system.
- **Memiliki:** `unified-experience.md`; file agregasi/search/UI bersama yang ditunjuk.
- **Dependensi:** 03–06 (kontrak domain), 08 (persistensi). **Stage:** 2, 8.
- **Status Stage 0:** belum mulai.

## Agent 08 — Persistence, Migration, Sync & Data Integrity

- **Peran:** skema, migrasi, DAO, backup, sinkronisasi aman-konflik. Satu-satunya pemilik
  skema — agen lain mengajukan change request, bukan edit langsung.
- **Skill:** sql, sqlite, backups (prinsip restore-test), workflow-orchestration-patterns
  (idempotensi/Saga — pola saja), firebase-mcp (kandidat backend F07).
- **Memiliki:** `05-data-model-and-migrations.md`, `data-migrations-sync.md` (gabung ke
  05 bila duplikat); semua `.sq`/`.sqm` + DAO + migrasi.
- **Dependensi:** — (Stage 3 fondasi). **Stage:** 2, 3, 5–8 (review skema).
- **Status Stage 0:** selesai (1.047 baris, baseline SQLDelight v20). Koreksi penting:
  persistensi = SQLDelight, BUKAN Room — semua "Room migration" di TASK_1/2
  diterjemahkan ke `.sqm` + `verifySqlDelightMigration`. Gate: test migrasi wajib
  sebelum tabel anime/drama pertama.

## Agent 09 — Provider/API Research & Compliance

- **Peran:** riset docs resmi provider, verifikasi endpoint/auth/limit/atribusi/lisensi;
  klasifikasi approved/needs credentials/unsupported/restricted/rejected.
- **Skill:** tmdb, anime (Jikan), api-design, api-security, legal, custom_connector_setup,
  search-2 (riset web).
- **Memiliki:** `04-provider-research.md`; dokumen riset/kompliansi provider.
- **Dependensi:** 11 (review legal). **Stage:** 1, 4.
- **Status Stage 0:** selesai (543 baris, 10 provider). Putusan: AniList restricted
  (ToS), TVmaze approved, TMDB needs credentials, mal-lookup rejected. Kitsu docs
  resmi gagal fetch (HTTP 502 ×3) — wajib fetch ulang Stage 4.

## Agent 10 — UI/UX, Compose, Accessibility & Localization

- **Peran:** audit design system + navigasi; desain entry point Manga/Anime/Drama tanpa
  mengacaukan reader; a11y + l10n.
- **Skill:** android (mdskills 950 — acuan utama), material-3, material-3-expressive,
  mobile-android-design, design (mdskills), design-system*, stitch-ui,
  stitch-ui-designer, design-md, generate-design, accessibility-toolkit (prinsip),
  i18n-localization.
- **Memiliki:** `06-ui-ux-plan.md`; file desain/UI yang ditunjuk koordinator.
- **Dependensi:** 07 (unified), 03–06 (kontrak domain). **Stage:** 6, 8.
- **Status Stage 0:** selesai (897 baris, baseline). Temuan: tab bawah penuh 5/5;
  font Plus Jakarta Sans + Inter belum ada di repo; tidak ada taksonomi state
  loading/empty/error/offline/partial bersama.

## Agent 11 — Security, Privacy & Threat Modeling

- **Peran:** review auth/OAuth/token storage/log/notifikasi/sync/backup/URL eksternal;
  threat model + safeguard least-privilege; blokir rilis bila ada temuan critical.
- **Skill:** security-auditor-skill, security-threat-model (mdskills, dibaca penuh),
  security-audit, security-best-practices, oauth, legal, android-permissions-security,
  android-intent-security (frontmatter saja — baca penuh sebelum dipakai).
- **Memiliki:** `security-privacy-review.md`; perbaikan keamanan sempit yang disetujui
  koordinator.
- **Dependensi:** semua agen provider/auth/sync. **Stage:** 1, 9.
- **Status Stage 0:** selesai (847 baris). **SEC-01 CRITICAL (blocker rilis):**
  `CLIENT_SECRET` hardcoded di `BangumiApi.kt:182`, `HikkaApi.kt:211`,
  `KitsuApi.kt:264`, `ShikimoriApi.kt:222` — rotasi + hapus sebelum Stage 4.
  mal-lookup: DITOLAK.

## Agent 12 — Test Engineering & Quality Gate

- **Peran:** matriks test semua fitur (unit/repository/adapter/migrasi/Compose/offline/
  pagination/rate-limit/timezone/sync conflict/regresi); jalankan check yang didukung;
  catat perintah + hasil + batasan persis; jangan tandai test yang dilewati sebagai lolos.
- **Skill:** testing-setup (6769skills — abaikan saran Hilt Step 2),
  test-driven-development, testing-patterns, android_phase_ci_verification (WAJIB).
- **Memiliki:** `00-baseline.md` (Stage 0), `08-test-plan-and-results.md` (Stage 10);
  file test yang ditunjuk.
- **Dependensi:** semua agen implementasi. **Stage:** 0, 9, 10.
- **Status Stage 0:** selesai (603 baris). Total: 196 metode / 210 invokasi; 0 test
  migrasi skema; 0 androidTest/Robolectric/Compose test. Batasan: Gradle lokal diblokir,
  0 test dieksekusi di stage ini; CI satu-satunya mesin verifikasi.

## Agent 13 — Performance & Reliability

- **Peran:** profiling library besar, search lintas media, image loading, paging,
  prefetch, antrean unduhan, indexing DB, rekomposisi Compose — ukur, jangan kira-kira.
- **Skill:** jetpack-compose-performance, android-profiler, anr-audit-and-fix,
  performance-profiler, performance-tuning.
- **Memiliki:** `performance-review.md`; test/benchmark performa + optimasi sempit.
- **Dependensi:** 02 (download/prefetch), 07 (search), 08 (indexing). **Stage:** 9.
- **Status Stage 0:** belum mulai.

## Agent 14 — Documentation, Release & Upstream Attribution

- **Peran:** konsolidasi docs, diagram, provider disclosure, help user, changelog,
  migration notes, release checklist; jaga atribusi Mihon/Tachiyomi + Apache-2.0;
  bedakan implemented vs planned.
- **Skill:** documents, mermaid, mermaid-architect, mermaid-diagram, architecture-diagram,
  release-coordination-toolkit, legal (lisensi/atribusi), design-md.
- **Memiliki:** `07-release-and-documentation.md`; docs/changelog/release notes.
- **Dependensi:** semua agen. **Stage:** 10.
- **Status Stage 0:** belum mulai.

## Matriks kepemilikan file (ringkas)

| File | Pemilik |
|---|---|
| `00-baseline.md` | 12 |
| `00-executive-plan.md` | 00 |
| `00-agent-assignments.md` | 00 |
| `01-repository-inventory.md` | 01 |
| `02-feature-gap-analysis.md` | 01 |
| `03-ecosystem-architecture.md` | 00 + 01 + 07 + 08 (Stage 2) |
| `04-provider-research.md` | 09 |
| `05-data-model-and-migrations.md` | 08 |
| `06-ui-ux-plan.md` | 10 |
| `07-release-and-documentation.md` | 14 |
| `08-test-plan-and-results.md` | 12 |
| `security-privacy-review.md` | 11 |
| `performance-review.md` | 13 |
| `manga-features.md` | 02 |
| `anime-catalog.md` | 03 |
| `anime-tracking.md` | 04 |
| `drama-catalog.md` | 05 |
| `drama-tracking.md` | 06 |
| `unified-experience.md` | 07 |
| `data-migrations-sync.md` | 08 (gabung ke 05 bila duplikat) |
| `final-implementation-report.md` | 00 + 12 + 14 |

## Aturan konflik

- Satu pemilik per file pada satu waktu. Agen lain yang butuh mengubah file orang lain
  mengajukan change request ke pemilik via koordinator — jangan edit langsung.
- Bila dua agen butuh file yang sama di stage yang sama, koordinator membagi
  kepemilikan per seksi atau mengurutkan serial.
- Semua agen membaca `android_phase_ci_verification` sebelum push apa pun; tidak ada
  push tanpa persetujuan owner.
