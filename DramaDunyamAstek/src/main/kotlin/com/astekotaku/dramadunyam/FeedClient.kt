package com.astekotaku.dramadunyam

import com.lagradost.cloudstream3.ErrorLoadingException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.nio.charset.StandardCharsets

internal object FeedClient {
    private const val MAX_BYTES = 2 * 1024 * 1024
    suspend fun read(): List<Drama> = withContext(Dispatchers.IO) {
        val address = AccessConfig.feedUrl?.let { CatalogPolicy.safeUrl(it,AccessConfig.metadataHosts) }
            ?: throw ErrorLoadingException("İzinli DramaDunyam kataloğu henüz yapılandırılmadı.")
        val c = URL(address).openConnection() as HttpURLConnection
        c.connectTimeout = 8_000
        c.readTimeout = 12_000
        c.instanceFollowRedirects = false
        c.requestMethod = "GET"
        c.setRequestProperty("Accept", "application/json")
        try {
            when (c.responseCode) {
                200 -> Unit
                401,403 -> throw ErrorLoadingException("Kataloğa erişim izni yok.")
                429 -> throw ErrorLoadingException("Çok fazla istek. Daha sonra tekrar deneyin.")
                else -> throw ErrorLoadingException("Katalog yanıt vermiyor (HTTP ${c.responseCode}).")
            }
            if (c.contentLength > MAX_BYTES) throw ErrorLoadingException("Katalog çok büyük.")
            val output = ByteArrayOutputStream()
            c.inputStream.use { stream ->
                val bytes = ByteArray(8192)
                while (true) {
                    val n = stream.read(bytes)
                    if (n < 0) break
                    if (output.size() + n > MAX_BYTES) throw ErrorLoadingException("Katalog çok büyük.")
                    output.write(bytes, 0, n)
                }
            }
            try {
                CatalogPolicy(AccessConfig.rights).parse(output.toString(StandardCharsets.UTF_8.name()))
            } catch (e: Exception) {
                throw ErrorLoadingException("İzinli katalog okunamadı.")
            }
        } catch (e: SocketTimeoutException) {
            throw ErrorLoadingException("Bağlantı zaman aşımına uğradı.")
        } catch (e: IOException) {
            throw ErrorLoadingException("Kataloğa bağlanılamadı.")
        } finally { c.disconnect() }
    }
}
