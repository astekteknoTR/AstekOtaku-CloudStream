package com.astekotaku.arsivtr

import java.net.URI
import java.security.MessageDigest
import java.util.Locale

/**
 * Oynatılmasına izin verilen yayıncılar.
 *
 * Internet Archive'da lisans etiketini yükleyen kişi seçtiği için etiket tek başına yeterli değildir.
 * Her video ayrıca yayıncının bilinen hesabıyla veya arşivin yönettiği koleksiyonla eşleşmelidir.
 * Hesap adresleri açık yazılmaz, SHA-256 özetleri tutulur.
 */
internal class Source(
    val creator: String,
    private val uploaderHash: String? = null,
    private val collection: String? = null,
) {
    fun owns(item: ArchiveItem): Boolean =
        (uploaderHash != null && sha256(item.uploader.trim().lowercase(Locale.ROOT)) == uploaderHash) ||
            (collection != null && collection in item.collections)
}

internal object Sources {
    val teradigma = Source("Teradigma", uploaderHash = "dbe31942eab70e639fb05ffa7eaa87cc93820ffd323d0fe3c8dfc32294572c1d")
    val globalLives = Source("Global Lives Project", collection = "basaktaner")
    private val openTable = Source("Açık Masa", uploaderHash = "2c218804882f746b5f0d52a7f29d2942b45ae9c5810bc3cb26a29656cc8bd233")
    private val oliveSchool = Source("Sururi Uras", uploaderHash = "1cdcc497f2bcabf39adb4241df435dd0693869f7ad14a2f418f32a470c9cf1cd")

    private val all = listOf(teradigma, globalLives, openTable, oliveSchool)

    /** Tek videolar: kimlik ve ekranda görünecek ad. */
    val singles = listOf(
        Single("OpenTableDebateHowDoWeProduceGrasshoppersAndAnts", "Açık Masa: Nasıl Üretiyoruz?"),
        Single("ZeytinOkuluYolu", "Zeytin Okulu Yolu"),
    )

    /** İzin kontrolü. Reddedilirse kullanıcıya gösterilecek neden döner, uygunsa null. */
    fun rejectionReason(item: ArchiveItem): String? = when {
        item.restricted -> "Bu video arşivde erişime kapalı."
        licenseName(item.license) == null -> "Bu videonun açık lisansı doğrulanamadı."
        all.none { it.owns(item) } -> "Bu videonun yayıncısı izin listesinde değil."
        else -> null
    }

    /** Creative Commons lisansının kısa adı. Kamu malı etiketi bilerek kabul edilmez. */
    fun licenseName(url: String): String? {
        val uri = runCatching { URI(url.trim()) }.getOrNull() ?: return null
        if (uri.host?.removePrefix("www.") != "creativecommons.org") return null
        val m = Regex("^/licenses/(by(?:-nc)?(?:-sa|-nd)?)/(\\d\\.\\d)(?:/.*)?$").find(uri.path ?: "") ?: return null
        return "CC " + m.groupValues[1].uppercase(Locale.ROOT) + " " + m.groupValues[2]
    }
}

internal class Single(val id: String, val title: String)

private fun sha256(s: String): String =
    MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
