import com.astekotaku.arsivtr.ArsivTRPlugin
import com.astekotaku.arsivtr.ArsivTRProvider
import com.fasterxml.jackson.databind.ObjectMapper
import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.ExtractorLink
import com.lagradost.nicehttp.*
import kotlinx.coroutines.runBlocking
import okhttp3.*
import java.util.concurrent.TimeUnit

/** Ağ yerine kayıtlı yanıtlar kullanır; CloudStream sınıfları gerçektir. */
val json = ObjectMapper()
var failures = 0
var requests = 0
var lastTimeout = 0L
var fault: ((Int) -> Response)? = null
const val BY = "https://creativecommons.org/licenses/by/4.0/"

fun lesson(id: String, title: String, license: String? = BY) = mapOf("identifier" to "teradigma-$id-video", "title" to title, "licenseurl" to license)
val index = listOf(
    lesson("b-tb-10-1-1-lise", "Popülasyon Dinamikleri — Lise ders videosu (Teradigma)"),
    lesson("b-tb-1-1-2-lise", "Kimyasal Bağlar — Lise ders videosu (Teradigma)"),
    lesson("b-tb-1-1-1-lise", "Elementler ve Atomlar — Lise ders videosu (Teradigma)"),
    lesson("b-tb-2-1-3-10-lise", "Hücreler Arası Bağlantılar — Lise ders videosu (Teradigma)"),
    lesson("b-tb-2-1-3-7-lise", "Mitokondri — Lise ders videosu (Teradigma)"),
    lesson("b-tb-3-2-1-universite", "Epitel Doku - Universite ders videosu (Teradigma)"),
    lesson("k-ok-1-2-ortaokul", "Atom yapısı — Ortaokul ders videosu (Teradigma)"),
    lesson("k-ok-1-3-ortaokul", "Lisanssız kayıt", null),
)
val days = listOf("010000-012959", "000000-002959", "003000-005959").map {
    mapOf("identifier" to "globallivesproject_Basak_Taner_2013_tur_Istanbul_TR-34-$it", "title" to "x", "licenseurl" to "http://creativecommons.org/licenses/by/3.0/")
}
fun item(uploader: String, license: String?, creator: Any = "X", collection: Any = "opensource_movies", files: List<Map<String, Any>> = video, extra: Map<String, Any> = emptyMap()) =
    mapOf("metadata" to mapOf("title" to "Başlık", "uploader" to uploader, "licenseurl" to license, "creator" to creator, "collection" to collection,
        "description" to "<div>Açıklama <b>metni</b></div>", "year" to "2020") + extra, "files" to files)
val video = listOf(
    mapOf("name" to "Ders Videosu ö.ia.mp4", "source" to "derivative", "height" to "480"),
    mapOf("name" to "Ders Videosu ö.mp4", "source" to "original", "height" to "1080"),
    mapOf("name" to "alt.srt", "source" to "original"), mapOf("name" to "__ia_thumb.jpg", "source" to "original"),
)
val items: Map<String, Any> = mapOf(
    "teradigma-b-tb-2-1-3-7-lise-video" to item(requireNotNull(System.getenv("ARSIVTR_TERADIGMA_UPLOADER")), BY, "Teradigma"),
    "globallivesproject_Basak_Taner_2013_tur_Istanbul_TR-34-000000-002959" to item("archive-fixture@example.com", "http://creativecommons.org/licenses/by/3.0/", collection = listOf("basaktaner", "globallives")),
    "ZeytinOkuluYolu" to item(requireNotNull(System.getenv("ARSIVTR_ZEYTIN_UPLOADER")), "https://creativecommons.org/licenses/by-nc-nd/4.0/", listOf("Sururi Uras")),
    "karagoz-kopya" to item("baskasi@example.com", "https://creativecommons.org/licenses/by-nc-nd/4.0/", "Semerkand TV"),
    "sahte-teradigma" to item("baskasi@example.com", BY, "Teradigma"),
    "ezel-kopya" to item(requireNotNull(System.getenv("ARSIVTR_TERADIGMA_UPLOADER")), "https://creativecommons.org/publicdomain/mark/1.0/"),
    "sahte-lisans" to item(requireNotNull(System.getenv("ARSIVTR_TERADIGMA_UPLOADER")), "https://creativecommons.org.example.com/licenses/by/4.0/"),
    "lisanssiz" to item(requireNotNull(System.getenv("ARSIVTR_TERADIGMA_UPLOADER")), null),
    "kisitli" to item(requireNotNull(System.getenv("ARSIVTR_TERADIGMA_UPLOADER")), BY, extra = mapOf("access-restricted-item" to "true")),
    "ozel-dosya" to item(requireNotNull(System.getenv("ARSIVTR_TERADIGMA_UPLOADER")), BY, files = listOf(mapOf("name" to "a.mp4", "source" to "original", "private" to "true"))),
    "silinmis" to emptyMap<String, Any>(),
)

class FakeRequests : Requests() {
    override suspend fun custom(method: String, url: String, headers: Map<String, String>, referer: String?, params: Map<String, String>,
        cookies: Map<String, String>, data: Map<String, String>?, files: List<NiceFile>?, json: Any?, requestBody: RequestBody?,
        allowRedirects: Boolean, cacheTime: Int, cacheUnit: TimeUnit, timeout: Long, interceptor: Interceptor?, verify: Boolean,
        responseParser: ResponseParser?): NiceResponse {
        requests++; lastTimeout = timeout
        check(verify) { "SSL kapali" }
        fault?.let { return NiceResponse(it(requests), null) }
        val body: Any = when {
            "creator%3ATeradigma" in url -> mapOf("response" to mapOf("docs" to index))
            "collection%3Abasaktaner" in url -> mapOf("response" to mapOf("docs" to days))
            else -> items[url.substringAfter("/metadata/")] ?: return NiceResponse(Response(404, ""), null)
        }
        return NiceResponse(Response(200, ObjectMapper().writeValueAsString(body)), null)
    }
}
fun check(name: String, ok: Boolean, info: Any? = "") { println((if (ok) "GECTI  " else "KALDI  ") + name + (if (info == "") "" else " -> $info")); if (!ok) failures++ }
suspend fun error(block: suspend () -> Unit): String? = try { block(); null } catch (e: ErrorLoadingException) { e.message }
fun page(id: String) = "https://archive.org/details/$id"

fun main(): Unit = runBlocking {
    app = FakeRequests()
    val plugin = ArsivTRPlugin(); plugin.filename = "ArsivTR.cs3"; plugin.load()
    val p = APIHolder.allProviders.single { it.name == "ArsivTR" }
    check("eklenti yuklendi, dil", p.lang == "tr" && p.hasMainPage && p is ArsivTRProvider, p.lang)

    // Önce hata durumları: önbellek boşken
    requests = 0; fault = { throw java.net.SocketTimeoutException("t") }
    check("zaman asimi mesaji", error { p.search("atom") }!!.contains("zaman aşımı"), "$requests istek, sure siniri $lastTimeout sn")
    check("her istek bir kez yinelendi", requests == 4 && lastTimeout == 20L)
    fault = { throw java.net.UnknownHostException() }; check("internet yok", error { p.search("atom") }!!.contains("İnternet bağlantısı yok"))
    fault = { Response(429, "") }; check("istek siniri 429", error { p.search("atom") }!!.contains("çok fazla istek"))
    fault = { Response(200, "<html>") }; check("bozuk yanit", error { p.search("atom") }!!.contains("beklenmeyen"))
    fault = null
    requests = 0
    val home = p.mainPage.map { p.getMainPage(1, MainPageRequest(it.name, it.data, false))!!.items.single() }
    check("ana sayfa kategorileri", home.map { it.name } == listOf("Ders serileri", "Belgeseller ve söyleşiler"), home.map { h -> h.name + ": " + h.list.size })
    check("seri sirasi", home[0].list.map { it.name } == listOf("Temel Biyoloji (Lise)", "Temel Biyoloji (Üniversite)", "Organik Kimya (Ortaokul)"))
    check("her kartta afis var", home.all { h -> h.list.all { it.posterUrl!!.startsWith("https://archive.org/services/img/") } })
    check("katalog bellekte tutuluyor", requests == 2, "$requests istek")
    check("ikinci sayfa bos", p.getMainPage(2, MainPageRequest("a", "ders", false))!!.items.single().list.isEmpty())

    val s = p.load(home[0].list[0].url) as TvSeriesLoadResponse
    check("bolum listesi sirali", s.episodes.map { Triple(it.season, it.episode, it.name) } == listOf(
        Triple(1, 1, "Elementler ve Atomlar"), Triple(1, 2, "Kimyasal Bağlar"), Triple(2, 1, "Mitokondri"),
        Triple(2, 2, "Hücreler Arası Bağlantılar"), Triple(10, 1, "Popülasyon Dinamikleri")), s.episodes.size)
    check("aciklama ve lisans", "CC BY 4.0" in s.plot!! && s.posterUrl != null)
    check("lisanssiz bolum elendi", (p.load(home[0].list[2].url) as TvSeriesLoadResponse).episodes.size == 1)
    val day = p.load(home[1].list[0].url) as TvSeriesLoadResponse
    check("belgesel bolumleri", day.episodes.map { it.name } == listOf("00:00 – 00:29", "00:30 – 00:59", "01:00 – 01:29"), day.name)

    check("Turkce harfsiz arama", p.search("hucreler arasi")!!.map { it.name } == listOf("Hücreler Arası Bağlantılar (Lise)"))
    check("buyuk harf arama", p.search("MİTOKONDRİ", 1)!!.items.size == 1)
    check("seri arama", p.search("organik kimya")!!.single().name == "Organik Kimya (Ortaokul)")
    check("sonucsuz arama", p.search("ezel")!!.isEmpty() && p.search("  ")!!.isEmpty())

    val movie = p.load(page("ZeytinOkuluYolu")) as MovieLoadResponse
    check("tekil video ayrintisi", movie.plot!!.startsWith("Açıklama metni") && "CC BY-NC-ND 4.0" in movie.plot!! && movie.year == 2020)
    val links = ArrayList<ExtractorLink>(); val subs = ArrayList<SubtitleFile>()
    check("video baglantilari", p.loadLinks(s.episodes[2].data, false, { subs += it }, { links += it }) && links.map { it.quality } == listOf(1080, 480), links.map { it.name })
    check("dosya adresi kodlandi", links[0].url == "https://archive.org/download/teradigma-b-tb-2-1-3-7-lise-video/Ders%20Videosu%20%C3%B6.mp4")
    check("altyazi", subs.size == 1)
    links.clear(); check("koleksiyonla dogrulama", p.loadLinks(day.episodes[0].data, false, {}, { links += it }) && links.size == 2)
    links.clear()
    for ((id, want) in listOf("karagoz-kopya" to "yayıncısı", "sahte-teradigma" to "yayıncısı", "ezel-kopya" to "lisansı", "sahte-lisans" to "lisansı",
        "lisanssiz" to "lisansı", "kisitli" to "kapalı", "ozel-dosya" to "oynatılabilir", "silinmis" to "kaldırılmış", "yok" to "bulunamadı", "../x" to "Geçersiz")) {
        val m = error { p.loadLinks(page(id), false, {}, { links += it }) }
        check("reddedildi: $id", m != null && want in m, m)
    }
    check("reddedilenler baglanti vermedi", links.isEmpty())
    check("baska site adresi", error { p.load("https://example.com/details/ZeytinOkuluYolu") } != null)
    requests = 0; fault = { n -> if (n == 1) Response(503, "") else Response(200, json.writeValueAsString(items["ZeytinOkuluYolu"])) }
    check("gecici 503 sonrasi toparlandi", p.load(page("ZeytinOkuluYolu")) != null && requests == 2)
    println(if (failures == 0) "TUM TESTLER GECTI" else "$failures TEST KALDI")
    kotlin.system.exitProcess(if (failures == 0) 0 else 1)
}
