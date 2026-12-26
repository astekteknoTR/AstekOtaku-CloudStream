package com.astekotaku.arsivtr

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import java.util.Locale

internal class Lesson(val id: String, val title: String, val season: Int, val episode: Int)

internal class Series(
    val key: String,
    val title: String,
    val plot: String,
    val tags: List<String>,
    val lessons: List<Lesson>,
    val educational: Boolean,
)

internal object Catalog {
    private const val TTL_MS = 30 * 60 * 1000L
    private val lock = Mutex()
    private var cached: List<Series> = emptyList()
    private var loadedAt = 0L

    private val subjects = mapOf("b-tb" to "Temel Biyoloji", "k-ok" to "Organik Kimya", "k-ak" to "Anorganik Kimya")
    private val levels = linkedMapOf("ortaokul" to "Ortaokul", "lise" to "Lise", "universite" to "Üniversite")
    private val lessonId = Regex("^teradigma-([a-z]+-[a-z]+)-(\\d+(?:-\\d+)*)-(ortaokul|lise|universite)-video$")
    private val lessonSuffix = Regex("\\s+[—–-]\\s+(?:Ortaokul|Lise|[ÜU]niversite) ders videosu.*$")
    private val recordingId = Regex("TR-34-(\\d{2})(\\d{2})\\d{2}-(\\d{2})(\\d{2})\\d{2}$")

    /** Seriler 30 dakika bellekte tutulur. Yenileme başarısızsa eldeki liste kullanılır. */
    suspend fun series(): List<Series> {
        lock.lock()
        try {
            if (cached.isNotEmpty() && System.currentTimeMillis() - loadedAt < TTL_MS) return cached
            val lessons = attempt { lessonSeries(ArchiveClient.search("creator:Teradigma AND mediatype:movies")) }
            val day = attempt { listOfNotNull(recordingSeries(ArchiveClient.search("collection:basaktaner AND mediatype:movies"))) }
            val fresh = lessons.getOrDefault(emptyList()) + day.getOrDefault(emptyList())
            if (fresh.isEmpty()) {
                if (cached.isNotEmpty()) return cached
                throw lessons.exceptionOrNull() ?: day.exceptionOrNull() ?: return emptyList()
            }
            if (lessons.isSuccess && day.isSuccess) {
                cached = fresh
                loadedAt = System.currentTimeMillis()
            } else if (cached.isNotEmpty()) {
                return cached
            }
            return fresh
        } finally {
            lock.unlock()
        }
    }

    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun lessonSeries(docs: List<ArchiveDoc>): List<Series> {
        class Row(val doc: ArchiveDoc, val subject: String, val level: String, val number: List<Int>)
        val rows = docs.mapNotNull { d ->
            val (subject, number, level) = lessonId.find(d.id)?.destructured ?: return@mapNotNull null
            Row(d, subject, level, number.split("-").map { it.toInt() })
        }
        return rows.groupBy { it.subject to it.level }.map { (key, group) ->
            val (subject, level) = key
            val counters = HashMap<Int, Int>()
            val lessons = group.sortedWith { a, b -> compare(a.number, b.number) }.map { r ->
                val season = r.number.first()
                val episode = (counters[season] ?: 0) + 1
                counters[season] = episode
                Lesson(r.doc.id, r.doc.title.replace(lessonSuffix, ""), season, episode)
            }
            val subjectName = subjects[subject] ?: ("Ders " + subject.uppercase(Locale.ROOT))
            Series(
                "$subject-$level", "$subjectName (${levels[level]})",
                "Teradigma'nın ${levels[level]} düzeyi için hazırladığı Türkçe $subjectName ders videoları.\n\nYayıncı: Teradigma\nLisans: CC BY 4.0",
                listOf("Eğitim", subjectName, levels.getValue(level)), lessons, true,
            )
        }.sortedWith(compareBy({ subjects.keys.indexOf(it.key.substringBeforeLast("-")).let { i -> if (i < 0) 99 else i } },
            { levels.keys.indexOf(it.key.substringAfterLast("-")) }))
    }

    fun recordingSeries(docs: List<ArchiveDoc>): Series? {
        val lessons = docs.mapNotNull { d -> recordingId.find(d.id)?.let { d to it.groupValues } }
            .sortedBy { (_, g) -> g[1] + g[2] }
            .mapIndexed { i, (d, g) -> Lesson(d.id, "${g[1]}:${g[2]} – ${g[3]}:${g[4]}", 1, i + 1) }
        if (lessons.isEmpty()) return null
        return Series(
            "basaktaner", "Başak Taner: İstanbul'da 24 Saat",
            "İstanbul'da ilaç dağıtımı yapan Başak Taner'in bir gününün kesintisiz kaydı. Bölüm adları kaydın saatini gösterir.\n\nYayıncı: Global Lives Project\nLisans: CC BY 3.0",
            listOf("Belgesel", "İstanbul"), lessons, false,
        )
    }

    /** "hucre" yazınca "Hücre" de bulunur. */
    fun normalize(s: String): String {
        val lower = s.replace('I', 'ı').replace('İ', 'i').lowercase(Locale.ROOT)
        val from = "ıçğöşüâîû"
        val to = "icgosuaiu"
        return lower.map { c -> from.indexOf(c).let { if (it >= 0) to[it] else c } }.joinToString("")
    }

    fun matches(query: String, vararg texts: String): Boolean {
        val words = normalize(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
        val text = normalize(texts.joinToString(" "))
        return words.isNotEmpty() && words.all { it in text }
    }

    private fun compare(a: List<Int>, b: List<Int>): Int {
        for (i in 0 until minOf(a.size, b.size)) if (a[i] != b[i]) return a[i].compareTo(b[i])
        return a.size.compareTo(b.size)
    }
}
