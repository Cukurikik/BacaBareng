package com.bacabareng.app.source.bundled

/**
 * Registry of sources bundled with the app. Listed in docs/SCRAPER-PLAN.md
 * §3.1 — every entry there must appear here, and vice versa. Sources
 * dropped during implementation (Cloudflare/unverifiable, 2026-12-06):
 * OtakuDesu, Samehadaku, Kuramanime, IndoManhwa — see the plan §3.2.
 * Sources dropped by the audit (template-only, no real HTML, 2026-12-06):
 * Bacami, ManhuaRMTL, Meownime — see docs/SCRAPER-AUDIT.md §2.3.
 *
 * Anime sources (Meownime) only provide catalogue + details + episode
 * list: BacaBareng has no video player, so their
 * [com.bacabareng.app.source.model.Page] list is empty by design
 * (see docs/SCRAPER-PLAN.md §1.3).
 */
object BundledSources {

    fun all(): List<BundledHttpSource> = listOf(
        MangatoonSource(),
        KomikDewasaSource(),
        KomikuSource(),
        ZhuxiManhwaSource(),
        LsScanlationSource(),
        AsuraScansSource(),
        ThriveSource(),
        AnoboySource(),
        JucelebritySource(),
    )
}
