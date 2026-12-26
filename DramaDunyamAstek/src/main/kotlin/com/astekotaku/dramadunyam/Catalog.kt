package com.astekotaku.dramadunyam

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import java.net.URI
import java.text.Normalizer
import java.util.Locale

internal data class Track(val url: String, val audio: String, val subtitles: List<Caption>, val height: Int?) {
    fun priority(): Int = when {
        isTurkish(audio) -> 0
        subtitles.any { isTurkish(it.language) } -> 1
        else -> 2
    }
    fun label() = when (priority()) {
        0 -> "Türkçe dublaj"
        1 -> "Türkçe altyazı"
        else -> "Özgün ses"
    }
}
internal data class Caption(val url: String, val language: String)
internal data class EpisodeItem(val id: String, val number: Int, val title: String, val tracks: List<Track>)
internal data class Drama(val id: String, val title: String, val description: String, val poster: String?, val categories: List<String>, val episodes: List<EpisodeItem>, val aliases: List<String>, val asianDrama: Boolean) {
    fun priority() = episodes.flatMap { it.tracks }.minOfOrNull { it.priority() } ?: 3
    fun searchText() = normalize((listOf(title,description)+categories+aliases).joinToString(" "))
    fun matches(query: String): Boolean {
        val words = normalize(query).trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val haystack = searchText()
        return words.isNotEmpty() && words.all { it in haystack }
    }
    fun hasGenre(genre: String): Boolean {
        val synonyms = mapOf(
            "romantik" to listOf("romantik","romance","romantic","ask","love"),
            "dram" to listOf("dram","drama"),
            "komedi" to listOf("komedi","comedy"),
            "fantastik" to listOf("fantastik","fantasy","supernatural"),
            "aksiyon" to listOf("aksiyon","action"),
            "aile" to listOf("aile","family"),
            "intikam" to listOf("intikam","revenge"),
            "korku" to listOf("korku","horror")
        )[genre] ?: listOf(genre)
        return categories.any { category -> synonyms.any { normalize(category).contains(it) } }
    }
}
internal fun isTurkish(value: String): Boolean = value.trim().lowercase(Locale.ROOT).replace('_','-').let {
    it == "tr" || it.startsWith("tr-") || it == "tur" || it == "turkish" || it == "türkçe"
}
internal fun normalize(value: String): String = Normalizer.normalize(value.replace('ı','i').replace('İ','I'), Normalizer.Form.NFD)
    .replace(Regex("\\p{M}+"), "").lowercase(Locale.ROOT)
internal val validId = Regex("[A-Za-z0-9_-]{1,100}")

internal class CatalogPolicy(private val rights: Map<String,Set<String>>) {
    private val parser = ObjectMapper()
    fun parse(json: String): List<Drama> {
        val root = parser.readTree(json)
        require(root.path("schemaVersion").asInt(-1)==1 && root.path("series").isArray) { "Katalog biçimi geçersiz." }
        return root.path("series").mapNotNull { node ->
            val id = node.str("id"); val title = node.str("title")
            val hosts = rights[node.str("permissionRef")] ?: return@mapNotNull null
            if (!validId.matches(id) || title.isBlank() || !node.yes("metadataAuthorized")) return@mapNotNull null
            val episodes = node.path("episodes").mapNotNull episode@{ e ->
                val eid = e.str("id"); val number = e.path("number").asInt(0)
                if (!validId.matches(eid) || number < 1) return@episode null
                val tracks = e.path("sources").mapNotNull track@{ s ->
                    val mediaHosts = rights[s.str("permissionRef")] ?: return@track null
                    if (!s.yes("playbackAuthorized") || s.str("access") != "public" || !s.path("drm").isBoolean || s.path("drm").asBoolean()) return@track null
                    val url = safeUrl(s.str("url"), mediaHosts, setOf("mp4")) ?: return@track null
                    val captions = s.path("subtitles").mapNotNull caption@{ sub ->
                        val subHosts = rights[sub.str("permissionRef")] ?: return@caption null
                        if (!sub.yes("playbackAuthorized")) return@caption null
                        val link = safeUrl(sub.str("url"), subHosts, setOf("srt","vtt")) ?: return@caption null
                        Caption(link, sub.str("language"))
                    }.distinctBy { it.url }.sortedBy { if (isTurkish(it.language)) 0 else 1 }
                    Track(url, s.str("audio"), captions, s.path("height").asInt(0).takeIf { it in 144..2160 })
                }.distinctBy { it.url }.sortedWith(compareBy<Track> { it.priority() }.thenByDescending { it.height ?: 0 })
                EpisodeItem(eid,number,e.str("title").ifBlank { "$number. Bölüm" },tracks)
            }.distinctBy { it.id }.sortedBy { it.number }
            Drama(id,title,node.str("description"),safeUrl(node.str("poster"),hosts,setOf("jpg","jpeg","png","webp")),
                node.path("categories").map { it.asText("") }.filter { it.isNotBlank() }, episodes,
                node.path("aliases").map { it.asText("") }.filter { it.isNotBlank() },
                node.str("type").equals("AsianDrama", ignoreCase = true))
        }.distinctBy { it.id }.sortedWith(compareBy<Drama> { it.priority() }.thenBy { normalize(it.title) })
    }
    private fun JsonNode.str(key: String) = path(key).asText("").trim()
    private fun JsonNode.yes(key: String) = path(key).isBoolean && path(key).asBoolean()
    companion object {
        fun safeUrl(raw: String, hosts: Set<String>, extensions: Set<String> = emptySet()): String? {
            val u = runCatching { URI(raw) }.getOrNull() ?: return null
            val host = u.host?.lowercase(Locale.ROOT) ?: return null
            if (u.scheme != "https" || u.userInfo != null || u.rawFragment != null ||
                u.rawQuery != null || (u.port != -1 && u.port != 443) || host !in hosts) return null
            if (extensions.isNotEmpty() && u.path.substringAfterLast('.', "").lowercase(Locale.ROOT) !in extensions) return null
            return u.toASCIIString()
        }
    }
}
