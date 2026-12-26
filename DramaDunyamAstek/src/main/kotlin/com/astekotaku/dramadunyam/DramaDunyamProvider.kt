package com.astekotaku.dramadunyam

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink

class DramaDunyamProvider : MainAPI() {
    override var name = "DramaDunyam Astek Beta"
    override var mainUrl = "https://dramadunyam.org"
    override var lang = "tr"
    override val hasMainPage = true
    override val supportedTypes = setOf(TvType.AsianDrama, TvType.TvSeries)
    override val getMainPageTimeoutMs = 30_000L
    override val searchTimeoutMs = 30_000L
    override val loadTimeoutMs = 30_000L
    override val loadLinksTimeoutMs = 30_000L

    override val mainPage = mainPageOf(
        "dub" to "Türkçe dublaj", "sub" to "Türkçe altyazı",
        "all" to "Tüm izinli diziler", "asian" to "Asya dizileri",
        "romantik" to "Romantik", "dram" to "Dram", "komedi" to "Komedi",
        "fantastik" to "Fantastik", "aksiyon" to "Aksiyon", "aile" to "Aile", "intikam" to "İntikam", "korku" to "Korku"
    )
    private val size = 40
    private fun Drama.tvType() = if (asianDrama) TvType.AsianDrama else TvType.TvSeries
    private fun Drama.card() = newTvSeriesSearchResponse(title, "$mainUrl/#catalog/$id", tvType()) { posterUrl = poster }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val items = FeedClient.read().filter { d -> when(request.data) {
            "dub" -> d.priority() == 0
            "sub" -> d.episodes.any { e -> e.tracks.any { it.priority()==1 } }
            "all" -> true
            "asian" -> d.asianDrama
            else -> d.hasGenre(request.data)
        } }
        val from = (page.coerceIn(1,10000)-1)*size
        return newHomePageResponse(request,items.drop(from).take(size).map { it.card() }, items.size > from+size)
    }
    override suspend fun search(query: String): List<SearchResponse> {
        val q = normalize(query).trim()
        if (q.isEmpty()) return emptyList()
        return FeedClient.read().filter { it.matches(q) }.map { it.card() }
    }
    override suspend fun search(query: String, page: Int): SearchResponseList {
        val all = search(query)
        val from = (page.coerceIn(1,10000)-1)*size
        return newSearchResponseList(all.drop(from).take(size),all.size > from+size)
    }
    override suspend fun load(url: String): LoadResponse {
        val prefix = "$mainUrl/#catalog/"
        val id = url.removePrefix(prefix)
        if (!url.startsWith(prefix) || !validId.matches(id)) throw ErrorLoadingException("Geçersiz dizi adresi.")
        val d = FeedClient.read().firstOrNull { it.id==id } ?: throw ErrorLoadingException("Dizi artık izinli katalogda yok.")
        return newTvSeriesLoadResponse(d.title,url,d.tvType(),d.episodes.map { e ->
            val track = e.tracks.firstOrNull()
            newEpisode("${d.id}|${e.id}") {
                name = e.title + (track?.let { " · ${it.label()}" } ?: " · Oynatma izni yok")
                episode = e.number
                posterUrl = d.poster
            }
        }) {
            plot = d.description
            tags = d.categories
            posterUrl = d.poster
        }
    }
    override suspend fun loadLinks(data: String,isCasting: Boolean,subtitleCallback: (SubtitleFile)->Unit,callback:(ExtractorLink)->Unit): Boolean {
        val ids = data.split('|')
        if (ids.size != 2 || ids.any { !validId.matches(it) }) throw ErrorLoadingException("Geçersiz bölüm adresi.")
        // Always fetch fresh rights information; never resolve arbitrary URLs supplied by the user.
        val d = FeedClient.read().firstOrNull { it.id == ids[0] }
        val e = d?.episodes?.firstOrNull { it.id == ids[1] }
            ?: throw ErrorLoadingException("Bölüm artık izinli katalogda yok.")
        if (e.tracks.isEmpty()) throw ErrorLoadingException("Bu bölüm için doğrulanmış oynatma izni yok.")
        e.tracks.flatMap { it.subtitles }.distinctBy { it.url }.sortedBy { if(isTurkish(it.language)) 0 else 1 }.forEach {
            subtitleCallback(newSubtitleFile(if(isTurkish(it.language)) "Türkçe" else it.language.ifBlank { "Altyazı" },it.url))
        }
        for (t in e.tracks) {
            callback(newExtractorLink(name,"${t.priority()+1} · ${t.label()}",t.url,ExtractorLinkType.VIDEO) {
                quality = t.height ?: Qualities.Unknown.value
            })
        }
        return true
    }
}
