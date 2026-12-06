# ADR-006: Tanpa Modul Gradle Baru di Stage 3–4

## Status
Accepted (Stage 3 — disahkan koordinator Agent 00, 2026-12-06 ~21:54 WIB, perintah GAS owner 21:53 WIB)
## Context
Ekspansi menambah dua bounded context (anime, drama) + satu lapisan adapter
provider. Naluri yang wajar adalah membuat modul Gradle baru untuk masing-masing
(`:feature-anime`, `:feature-drama`, `:provider-api`). Tetapi aturan yang mengikat
ekspansi ini — TASK_2 §4 ("jangan buat abstraksi generik tanpa minimal 2 use
case konkret") dan AGENTS.md ("no speculative abstractions") — berlaku juga
untuk modul Gradle: modul baru adalah abstraksi dengan biaya nyata (waktu build,
navigasi antar-modul, pemisahan DI graph, dan surface API yang harus dijaga).

Keadaan saat ini: 18 modul, `:app` 671 file `.kt`, `:domain` 114, `:data` 27.
Setiap adapter provider baru hanya punya **satu konsumen** (`:app`) dan tidak
butuh dependensi yang berkonflik dengan modul lain (OkHttp/Apollo sudah di
`:app`; SQLDelight sudah di `:data`; Metro sudah di mana-mana). Tidak ada dua
konsumen independen yang membuktikan perlunya pemisahan.

## Decision
Kami **tidak** membuat modul Gradle baru di Stage 3–4. Konteks baru hidup sebagai
**paket** di dalam modul yang sudah ada:

| Konteks baru | Lokasi |
|---|---|
| `domain/anime/`, `domain/drama/`, `domain/media/`, `domain/provider/` (port), `domain/search/`, `domain/activity/`, `domain/recommendation/` | `:domain` (paket baru) |
| `.sq` baru + repository impl | `:data` (file baru) |
| Adapter provider + `WatchTracker` impl + worker/notifikasi + layar | `:app` (paket baru) |
| Komponen bersama lintas media (setelah ≥3 layar) | `:presentation-core` |
| `NavKey` media baru | `:core:navigation` (`AppRoutes.kt`) |

Modul Gradle baru hanya dibuat bila **salah satu pemicu** terpenuhi — dan
pemicunya harus dibuktikan dengan angka, bukan perasaan:

1. **Dua konsumen independen** — satu paket dipakai oleh dua modul yang tidak
   saling bergantung (mis. adapter provider dipakai `:app` dan `:presentation-widget`
   sekaligus).
2. **Dependensi konflik** — satu paket butuh versi dependensi yang tidak
   kompatibel dengan modul induknya.
3. **Isolasi build yang terukur** — `:app` melewati ambang yang disepakati
   koordinator (mis. >1.000 file `.kt` atau waktu build debug yang terukur
   memburuk karena satu paket) dan pemisahan terbukti memperbaikinya.

Bila pemicu terpenuhi, kandidat pertama pemisahan adalah `:provider-<nama>`
(adapter provider dengan dependensi berat sendiri) atau `:feature-anime`/
`:feature-drama` (presentasi per media) — diputuskan saat itu, bukan sekarang.

## Consequences

### Positive
- Nol biaya migrasi modul di Stage 3–4 (yang berisiko dan tidak menambah nilai
  pengguna); seluruh energi ke tabel, kontrak, dan adapter.
- DI graph (`AppGraph.kt`) tidak perlu dipecah — binding baru ditambahkan
  mengikuti pola `@ContributesBinding` yang sudah ada.
- Batas antar konteks tetap ditegakkan oleh paket + review, bukan oleh Gradle —
  cukup untuk tim sekecil ini pada tahap ini.

### Negative
- `:app` terus membesar (671 file → lebih) sampai pemicu tercapai; waktu build
  `:app` tidak terbantu pemisahan.
- Batas paket lebih mudah dilanggar diam-diam daripada batas modul (tidak ada
  compiler yang melarang `app` mengimpor paket yang salah) — mitigasi: review
  Agent 01 di Stage 4/6 + kepemilikan file yang jelas (§3.2 dokumen arsitektur).

### Risks
- Pemisahan yang tertunda terlalu lama membuat `:app` menjadi god class module —
  **mitigasi**: pemicu di atas diukur tiap stage (hitung file `.kt` per modul
  dari disk, seperti §1.1 dokumen arsitektur) dan dilaporkan ke koordinator;
  keputusan pemisahan diambil sebelum Stage 8 bila ambang tercapai.

## Related
- `03-ecosystem-architecture.md` §3
- TASK_2 §4 (aturan 2 use case), AGENTS.md (no speculative abstractions)
