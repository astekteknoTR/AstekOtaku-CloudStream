package com.astekotaku.cloudstream

import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.newMovieLoadResponse
import com.lagradost.cloudstream3.newMovieSearchResponse
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink

/**
 * Playback smoke-test source using Blender Foundation's CC BY 3.0 Big Buck Bunny.
 * The HLS master playlist exposes the real renditions; CloudStream/ExoPlayer
 * can switch among the qualities declared by the source without invented URLs.
 */
class AstekOtakuTestProvider : MainAPI() {
    override var mainUrl = "https://test-streams.mux.dev/"
    override var name = "AstekOtaku TR - Açık Lisans Testi"
    override var lang = "tr"
    override val supportedTypes = setOf(TvType.Movie)
    override val hasMainPage = false

    private val streamUrl = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"
    private val title = "Big Buck Bunny - Açık Lisanslı Test Videosu"

    override suspend fun search(query: String): List<SearchResponse> {
        val normalized = query.lowercase()
        if (normalized.isNotBlank() && listOf("bunny", "big buck", "test", "açık lisans", "acik lisans").none(normalized::contains)) {
            return emptyList()
        }
        return listOf(newMovieSearchResponse(title, streamUrl, TvType.Movie) {
            this.posterUrl = "https://peach.blender.org/wp-content/uploads/title_anouncement.jpg?x11217"
            this.plot = "Blender Foundation tarafından CC BY 3.0 lisansıyla yayımlanan kısa film. Bu kayıt yalnızca oynatma ve kalite seçimi testi içindir."
            this.year = 2008
        })
    }

    override suspend fun load(url: String) = newMovieLoadResponse(title, url, TvType.Movie, url) {
        this.plot = "Açık lisanslı test videosu: Big Buck Bunny (CC BY 3.0). Türkçe altyazı/dublaj bu kaynakta sunulmuyor."
        this.year = 2008
    }

    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (com.lagradost.cloudstream3.SubtitleFile) -> Unit,
        callback: (com.lagradost.cloudstream3.utils.ExtractorLink) -> Unit
    ): Boolean {
        if (data != streamUrl) return false
        callback.invoke(
            newExtractorLink(
                source = name,
                name = "Big Buck Bunny - HLS (kaynağın gerçek kalite seviyeleri)",
                url = streamUrl,
                type = ExtractorLinkType.M3U8
            ) {
                this.referer = "https://test-streams.mux.dev/"
                this.quality = Qualities.Unknown.value
            }
        )
        return true
    }
}

