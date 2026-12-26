package com.astekotaku.arsivtr

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.lagradost.cloudstream3.ErrorLoadingException
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.delay
import java.io.IOException
import java.io.InterruptedIOException
import java.net.URLEncoder
import java.net.UnknownHostException

internal class ArchiveDoc(val id: String, val title: String)

internal class ArchiveFile(val name: String, val height: Int?, val original: Boolean)

internal class ArchiveItem(
    val id: String,
    val title: String,
    val description: String,
    val creator: String,
    val uploader: String,
    val license: String,
    val collections: List<String>,
    val year: Int?,
    val restricted: Boolean,
    val files: List<ArchiveFile>,
)

/** Internet Archive'ın herkese açık arama ve üstveri servisleri. */
internal object ArchiveClient {
    const val BASE = "https://archive.org"
    private const val TIMEOUT_SECONDS = 20L
    private const val RETRY_DELAY_MS = 1500L
    private val json = ObjectMapper()

    /** Yalnızca açık lisanslı kayıtları döndürür. */
    suspend fun search(query: String): List<ArchiveDoc> {
        val url = "$BASE/advancedsearch.php?q=${encode(query)}&fl=identifier,title,licenseurl" +
            "&rows=2000&page=1&sort=identifier+asc&output=json"
        val docs = getJson(url).path("response").path("docs")
        if (!docs.isArray) throw ErrorLoadingException("Arşiv araması beklenmeyen bir yanıt verdi.")
        return docs.mapNotNull { d ->
            val id = d.path("identifier").asText("")
            if (id.isEmpty() || Sources.licenseName(d.path("licenseurl").first()) == null) null
            else ArchiveDoc(id, d.path("title").first().ifBlank { id })
        }
    }

    suspend fun item(id: String): ArchiveItem {
        if (!VALID_ID.matches(id)) throw ErrorLoadingException("Geçersiz video adresi.")
        val root = getJson("$BASE/metadata/$id")
        val m = root.path("metadata")
        if (!m.isObject) throw ErrorLoadingException("Bu video arşivden kaldırılmış.")
        return ArchiveItem(
            id = id,
            title = m.path("title").first().ifBlank { id },
            description = m.path("description").all().joinToString("\n"),
            creator = m.path("creator").all().joinToString(", "),
            uploader = m.path("uploader").first(),
            license = m.path("licenseurl").first(),
            collections = m.path("collection").all(),
            year = Regex("\\d{4}").find(m.path("year").first().ifBlank { m.path("date").first() })?.value?.toInt(),
            restricted = root.path("is_dark").asBoolean(false) || m.path("access-restricted-item").first() == "true",
            files = root.path("files").filter { it.path("private").asText("") != "true" }.map {
                ArchiveFile(
                    it.path("name").asText(""),
                    it.path("height").asText("").toIntOrNull()?.takeIf { h -> h > 0 },
                    it.path("source").asText("") == "original",
                )
            },
        )
    }

    fun poster(id: String) = "$BASE/services/img/$id"
    fun page(id: String) = "$BASE/details/$id"
    fun download(id: String, file: String) = "$BASE/download/$id/" + file.split("/").joinToString("/") { encode(it) }

    private suspend fun getJson(url: String): JsonNode {
        var last = "Internet Archive'a ulaşılamadı."
        repeat(2) { attempt ->
            if (attempt > 0) delay(RETRY_DELAY_MS)
            try {
                val r = app.get(url, timeout = TIMEOUT_SECONDS)
                when (val code = r.code) {
                    200 -> return try {
                        json.readTree(r.text)
                    } catch (e: com.fasterxml.jackson.core.JsonProcessingException) {
                        throw ErrorLoadingException("Arşiv beklenmeyen bir yanıt verdi.")
                    }
                    404 -> throw ErrorLoadingException("Video arşivde bulunamadı.")
                    429 -> last = "Arşiv çok fazla istek aldı. Birkaç dakika sonra yeniden dene."
                    in 500..599 -> last = "Internet Archive şu an yanıt veremiyor (hata $code)."
                    else -> throw ErrorLoadingException("Arşiv isteği reddetti (hata $code).")
                }
            } catch (e: UnknownHostException) {
                last = "İnternet bağlantısı yok veya archive.org adresine ulaşılamıyor."
            } catch (e: InterruptedIOException) {
                last = "Bağlantı zaman aşımına uğradı. Yeniden dene."
            } catch (e: IOException) {
                last = "Bağlantı kesildi. Yeniden dene."
            }
        }
        throw ErrorLoadingException(last)
    }

    private val VALID_ID = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,150}")

    private fun encode(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    /** Arşiv alanları tek değer ya da liste olabilir. */
    private fun JsonNode.all(): List<String> = when {
        isArray -> map { it.asText("") }
        isMissingNode || isNull -> emptyList()
        else -> listOf(asText(""))
    }

    private fun JsonNode.first(): String = all().firstOrNull().orEmpty()
}
