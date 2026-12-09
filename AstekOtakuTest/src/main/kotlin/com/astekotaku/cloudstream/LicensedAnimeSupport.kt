package com.astekotaku.cloudstream

import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.addEpisodes
import com.lagradost.cloudstream3.newAnimeLoadResponse
import com.lagradost.cloudstream3.newEpisode
import com.lagradost.cloudstream3.newSubtitleFile
import com.lagradost.cloudstream3.utils.ExtractorLinkType
import com.lagradost.cloudstream3.utils.Qualities
import com.lagradost.cloudstream3.utils.newExtractorLink

/** A licensed source's real episode streams and optional Turkish subtitle. */
data class LicensedAnimeEpisode(
    val title: String,
    val season: Int,
    val episode: Int,
    val subbedUrl: String? = null,
    val dubbedUrl: String? = null,
    val turkishSubtitleUrl: String? = null,
)

/**
 * Shared helpers for future providers whose anime catalogs and video feeds are
 * explicitly authorized. Only available subbed/dubbed streams are surfaced.
 */
suspend fun MainAPI.newLicensedAnimeLoadResponse(
    title: String,
    pageUrl: String,
    sources: List<LicensedAnimeEpisode>,
    posterUrl: String? = null,
    plot: String? = null,
) = newAnimeLoadResponse(title, pageUrl, TvType.Anime) {
    this.posterUrl = posterUrl
    this.plot = plot
    val subbedEpisodes = sources.filter { !it.subbedUrl.isNullOrBlank() }.map { item ->
        newEpisode(item.subbedUrl!!) {
            name = item.title
            season = item.season
            episode = item.episode
        }
    }
    val dubbedEpisodes = sources.filter { !it.dubbedUrl.isNullOrBlank() }.map { item ->
        newEpisode(item.dubbedUrl!!) {
            name = item.title
            season = item.season
            episode = item.episode
        }
    }
    if (subbedEpisodes.isNotEmpty()) addEpisodes(DubStatus.Subbed, subbedEpisodes)
    if (dubbedEpisodes.isNotEmpty()) addEpisodes(DubStatus.Dubbed, dubbedEpisodes)
}

/** Emits a legal direct stream and, when provided by its source, a Turkish subtitle. */
suspend fun MainAPI.loadLicensedAnimeStream(
    streamUrl: String,
    turkishSubtitleUrl: String?,
    subtitleCallback: (com.lagradost.cloudstream3.SubtitleFile) -> Unit,
    callback: (com.lagradost.cloudstream3.utils.ExtractorLink) -> Unit,
): Boolean {
    require(streamUrl.startsWith("https://", ignoreCase = true)) { "Licensed media URLs must use HTTPS" }
    val type = when {
        streamUrl.substringBefore('?').endsWith(".m3u8", ignoreCase = true) -> ExtractorLinkType.M3U8
        streamUrl.substringBefore('?').endsWith(".mpd", ignoreCase = true) -> ExtractorLinkType.DASH
        else -> ExtractorLinkType.VIDEO
    }
    callback(
        newExtractorLink(
            source = name,
            name = "${name} - ${if (type == ExtractorLinkType.M3U8) "HLS" else "Video"}",
            url = streamUrl,
            type = type,
        ) {
            referer = mainUrl
            quality = Qualities.Unknown.value
        }
    )
    if (!turkishSubtitleUrl.isNullOrBlank()) {
        require(turkishSubtitleUrl.startsWith("https://", ignoreCase = true)) { "Subtitle URLs must use HTTPS" }
        subtitleCallback(newSubtitleFile("Türkçe", turkishSubtitleUrl))
    }
    return true
}
