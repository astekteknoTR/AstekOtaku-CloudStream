package com.astekotaku.arsivtr

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink
import org.jsoup.Jsoup

class ArsivTRProvider : MainAPI() {
    override var name = "ArsivTR"
    override var mainUrl = ArchiveClient.BASE
    override var lang = "tr"
    override val hasMainPage = true
    override val supportedTypes = setOf(TvType.TvSeries, TvType.Documentary)

    // Ağ katmanının iki denemesine yetecek üst sınırlar.
    override val getMainPageTimeoutMs = 90_000L
    override val searchTimeoutMs = 90_000L
    override val loadTimeoutMs = 90_000L
    override val loadLinksTimeoutMs = 60_000L

    override val mainPage = mainPageOf(
        LESSONS to "Ders serileri",
        DOCUMENTARIES to "Belgeseller ve söyleşiler",
    )

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        if (page > 1) return newHomePageResponse(request, emptyList(), false)
        val lessons = request.data == LESSONS
        val series = Catalog.series().filter { it.educational == lessons }.map { it.toCard() }
        val singles = if (lessons) emptyList() else Sources.singles.map { card(it.title, it.id) }
        return newHomePageResponse(request, series + singles, false)
    }

    override suspend fun search(query: String): List<SearchResponse> = findAll(query)

    override suspend fun search(query: String, page: Int): SearchResponseList {
        val all = findAll(query)
        val from = (page - 1).coerceAtLeast(0) * PAGE_SIZE
        return newSearchResponseList(all.drop(from).take(PAGE_SIZE), all.size > from + PAGE_SIZE)
    }

    private suspend fun findAll(query: String): List<SearchResponse> {
        val series = Catalog.series()
        return series.filter { Catalog.matches(query, it.title) }.map { it.toCard() } +
            Sources.singles.filter { Catalog.matches(query, it.title) }.map { card(it.title, it.id) } +
            series.filter { it.educational }.flatMap { s ->
                s.lessons.filter { Catalog.matches(query, it.title) }.map { card("${it.title} (${s.tags.last()})", it.id) }
            }
    }

    override suspend fun load(url: String): LoadResponse {
        val key = url.substringAfter("#", "")
        if (key.isNotEmpty()) {
            val s = Catalog.series().firstOrNull { it.key == key }
                ?: throw ErrorLoadingException("Bu seri artık arşivde yok.")
            return newTvSeriesLoadResponse(s.title, url, TvType.TvSeries, s.lessons.map { l ->
                newEpisode(ArchiveClient.page(l.id), {
                    name = l.title
                    season = l.season
                    episode = l.episode
                    posterUrl = ArchiveClient.poster(l.id)
                })
            }) {
                plot = s.plot
                tags = s.tags
                posterUrl = ArchiveClient.poster(s.lessons.first().id)
            }
        }
        val item = permittedItem(url)
        val title = Sources.singles.firstOrNull { it.id == item.id }?.title ?: item.title
        return newMovieLoadResponse(title, url, TvType.Documentary, url) {
            plot = listOf(
                Jsoup.parse(item.description).text(),
                "Yayıncı: ${item.creator}\nLisans: ${Sources.licenseName(item.license)}",
            ).filter { it.isNotBlank() }.joinToString("\n\n")
            year = item.year
            posterUrl = ArchiveClient.poster(item.id)
        }
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit,
    ): Boolean {
        val item = permittedItem(data)
        item.files.filter { it.name.endsWith(".srt", true) || it.name.endsWith(".vtt", true) }.forEach {
            subtitleCallback(newSubtitleFile("Altyazı: ${it.name.substringAfterLast('/')}", ArchiveClient.download(item.id, it.name)))
        }
        val mp4 = item.files.filter { it.name.endsWith(".mp4", true) }.sortedByDescending { it.height ?: 0 }
        if (mp4.isEmpty()) throw ErrorLoadingException("Bu kaydın oynatılabilir video dosyası yok.")
        mp4.forEach { f ->
            callback(
                newExtractorLink(
                    name,
                    if (f.original) "Internet Archive (özgün dosya)" else "Internet Archive",
                    ArchiveClient.download(item.id, f.name),
                    ExtractorLinkType.VIDEO,
                ) { quality = f.height ?: Qualities.Unknown.value }
            )
        }
        return true
    }

    /** Hem ayrıntı sayfasında hem oynatmadan hemen önce izin kontrolü yapar. */
    private suspend fun permittedItem(url: String): ArchiveItem {
        val prefix = "${ArchiveClient.BASE}/details/"
        if (!url.startsWith(prefix)) throw ErrorLoadingException("Geçersiz video adresi.")
        val item = ArchiveClient.item(url.removePrefix(prefix).trimEnd('/'))
        Sources.rejectionReason(item)?.let { throw ErrorLoadingException(it) }
        return item
    }

    private fun Series.toCard(): SearchResponse =
        newTvSeriesSearchResponse(title, "$mainUrl/details/${lessons.first().id}#$key", TvType.TvSeries) {
            posterUrl = ArchiveClient.poster(lessons.first().id)
        }

    private fun card(title: String, id: String): SearchResponse =
        newMovieSearchResponse(title, ArchiveClient.page(id), TvType.Documentary) {
            posterUrl = ArchiveClient.poster(id)
        }

    private companion object {
        const val LESSONS = "ders"
        const val DOCUMENTARIES = "belgesel"
        const val PAGE_SIZE = 40
    }
}
