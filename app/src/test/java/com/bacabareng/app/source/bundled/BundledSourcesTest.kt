package com.bacabareng.app.source.bundled

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

/**
 * Registry invariants (docs/SCRAPER-PLAN.md §4, docs/SCRAPER-AUDIT.md §3.1):
 * the bundled list must match the plan, source IDs (MD5 of
 * "name/lang/versionId") must be unique, and base URLs must have no
 * trailing slash so `baseUrl + manga.url` never produces a double slash.
 * No live fetch.
 */
class BundledSourcesTest {

    private val sources = BundledSources.all()

    @Test
    fun `registry has the nine audited sources`() {
        sources.map { it.name } shouldBe listOf(
            "Mangatoon",
            "KomikDewasa",
            "Komiku",
            "Zhuxi Manhwa",
            "LS Scanlation",
            "Asura Scans",
            "Thrive",
            "Anoboy",
            "Jucelebrity",
        )
    }

    @Test
    fun `source ids are unique`() {
        sources.map { it.id }.toSet() shouldHaveSize sources.size
    }

    @Test
    fun `source names are unique`() {
        sources.map { it.name.lowercase() }.toSet() shouldHaveSize sources.size
    }

    @Test
    fun `bundled sources report themselves as bundled`() {
        sources.forEach { source ->
            source.isBundled shouldBe true
        }
    }

    @Test
    fun `base urls have no trailing slash`() {
        sources.forEach { source ->
            source.baseUrl.endsWith("/") shouldBe false
        }
    }
}
