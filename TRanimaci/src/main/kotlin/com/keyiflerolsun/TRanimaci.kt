package com.keyiflerolsun

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.LoadResponse.Companion.addTrailer
import com.lagradost.cloudstream3.utils.*
import org.jsoup.nodes.Element
import android.util.Log

class TRanimaci : MainAPI() {
    override var mainUrl              = "https://tranimaci.com"
    override var name                 = "TrAnimeci"
    override val hasMainPage          = true
    override var lang                 = "tr"
    override val hasQuickSearch       = true
    override val supportedTypes       = setOf(TvType.Anime)

    override var sequentialMainPage            = true
    override var sequentialMainPageDelay       = 500L
    override var sequentialMainPageScrollDelay = 500L

    override val mainPage = mainPageOf(
        "${mainUrl}/yeni"      to "Yeni Bölümler",
        "${mainUrl}/anime"     to "Tüm Animeler",
        "${mainUrl}/populer"   to "Popüler",
        "${mainUrl}/kategori/aksiyon-anime" to "Aksiyon",
        "${mainUrl}/kategori/macera-anime"  to "Macera",
        "${mainUrl}/kategori/komedi-anime"  to "Komedi",
        "${mainUrl}/kategori/harem-anime"    to "Harem",
        "${mainUrl}/kategori/fantastik-anime" to "Fantastik"
    )

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val url = request.data.replace("SAYFA", "$page")
        val response = app.get(url)
        val document = response.document
        val home = document.select("a[href]").mapNotNull { it.toMainPageResult(request.name == "Yeni Bölümler") }
        Log.i("TRanimaci", "Catalog ${request.name}: HTTP ${response.code}; links=${document.select("a[href]").size}; results=${home.size}")
        
        // Ayni sonuclari filtreleyelim
        val distinctHome = home.distinctBy { it.url }

        return newHomePageResponse(request.name, distinctHome, false)
    }

    private fun Element.toMainPageResult(allowVideo: Boolean = false): SearchResponse? {
        val href = attr("href").trim()
        if (href.isBlank()) return null
        val uri = runCatching { java.net.URI(mainUrl + "/").resolve(href) }.getOrNull() ?: return null
        if (uri.host?.removePrefix("www.") != "tranimaci.com") return null
        val parts = uri.path.trim('/').split('/').let { if (it.firstOrNull() in listOf("tr", "en")) it.drop(1) else it }
        if (parts.size != 2 || (parts[0] != "anime" && !(allowVideo && parts[0] == "video"))) return null
        val kind = parts[0]
        val slug = uri.path.trim('/').split('/').let { parts ->
            when {
                parts.size == 2 && parts[0] == kind -> parts[1]
                parts.size == 3 && parts[0] in listOf("tr", "en") && parts[1] == kind -> parts[2]
                else -> null
            }
        }?.takeIf { it.isNotBlank() } ?: return null

        val img = selectFirst("img")
        val title = sequenceOf(
            selectFirst("h2, h3, h4")?.text(),
            img?.attr("alt"),
            attr("title"),
            attr("aria-label")
        ).mapNotNull { it?.trim()?.takeIf { value -> value.isNotBlank() } }
            .firstOrNull { !it.equals("image", true) && !it.equals("poster", true) }
            ?: slug.replace('-', ' ')

        val poster = sequenceOf(img?.attr("data-src"), img?.attr("src"))
            .mapNotNull { it?.trim()?.takeIf { value -> value.isNotBlank() && !value.startsWith("data:") } }
            .firstOrNull()?.let { value ->
                val decoded = if (value.contains("/_next/image?url=")) {
                    runCatching { java.net.URLDecoder.decode(value.substringAfter("url=").substringBefore("&"), "UTF-8") }.getOrDefault(value)
                } else value
                runCatching { java.net.URI(mainUrl + "/").resolve(decoded).toString() }.getOrNull()
            }

        return newAnimeSearchResponse(title, "$mainUrl/$kind/$slug", TvType.Anime) {
            this.posterUrl = poster
        }
    }

    override suspend fun search(query: String): List<SearchResponse> {
        val url = "$mainUrl/arama?q=${java.net.URLEncoder.encode(query, "UTF-8")}"
        val document = app.get(url).document

        return document.select("a").mapNotNull { it.toMainPageResult() }.distinctBy { it.url }
    }

    override suspend fun quickSearch(query: String): List<SearchResponse> = search(query)

    override suspend fun load(url: String): LoadResponse? {
        val initial = app.get(url).document
        val detailUrl = if (java.net.URI(url).path.startsWith("/video/")) {
            initial.select("a[href]").mapNotNull { anchor ->
                anchor.toMainPageResult()?.url
            }.firstOrNull() ?: return null
        } else url
        val document = if (detailUrl == url) initial else app.get(detailUrl).document

        val title = document.selectFirst("h1")?.text()?.trim() ?: return null
        
        var posterUrl = document.selectFirst("img[alt*='$title']")?.attr("src") ?: ""
        if (posterUrl.contains("/_next/image?url=")) {
            posterUrl = java.net.URLDecoder.decode(posterUrl.substringAfter("url=").substringBefore("&"), "UTF-8")
        }
        if (posterUrl.isNotBlank() && !posterUrl.startsWith("http")) {
            posterUrl = "$mainUrl$posterUrl"
        }

        // Try to find description
        val plot = document.select("p").map { it.text().trim() }
            .filter { it.length > 50 }
            .maxByOrNull { it.length } ?: ""

        val episodes = mutableListOf<Episode>()
        
        val episodeLinks = document.select("a[href*='/video/']")
        val distinctLinks = episodeLinks.distinctBy { it.attr("href") }
        
        for (ep in distinctLinks) {
            val epHref = ep.attr("href")
            val fullHref = if (epHref.startsWith("http")) epHref else "$mainUrl$epHref"
            
            // Extract episode number from text like "Bölüm 1" or from URL "-1-bolum"
            val numFromUrl = Regex("""-(\d+)-bolum""").find(epHref)?.groupValues?.get(1)?.toIntOrNull()
            val numFromText = Regex("""Bölüm\s*(\d+)""").find(ep.text())?.groupValues?.get(1)?.toIntOrNull()
            
            val epNum = numFromText ?: numFromUrl

            episodes.add(newEpisode(fullHref) {
                this.name = ep.text().trim()
                this.episode = epNum
            })
        }

        return newTvSeriesLoadResponse(title, detailUrl, TvType.Anime, episodes) {
            this.posterUrl = posterUrl
            this.plot = plot
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {
        // TRanimaci v2 uses Next.js and API calls. WebViewExtractor is the most reliable way to extract the generated MP4/M3U8 URLs.
        val context = TRanimaciPlugin.pluginContext
        if (context != null) {
            TRanimaciWebViewExtractor(context).getUrl(data, "$mainUrl/", subtitleCallback, callback)
            return true
        } else {
            // Fallback if context is null
            return false
        }
    }
}
