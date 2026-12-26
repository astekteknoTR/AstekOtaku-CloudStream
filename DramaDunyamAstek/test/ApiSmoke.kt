package com.astekotaku.dramadunyam
import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.ErrorLoadingException
import kotlinx.coroutines.runBlocking

fun main() {
    check(BasePlugin::class.java.isAssignableFrom(DramaDunyamPlugin::class.java))
    check(DramaDunyamPlugin::class.java.isAnnotationPresent(CloudstreamPlugin::class.java))
    check(MainAPI::class.java.isAssignableFrom(DramaDunyamProvider::class.java))
    println("PASS plugin class, runtime annotation and MainAPI inheritance")
    val p = DramaDunyamProvider()
    check(p.lang == "tr")
    check(p.name == "DramaDunyam Astek Beta")
    println("PASS provider initializes on JVM using official API")
    runBlocking {
        val e=runCatching { FeedClient.read() }.exceptionOrNull()
        check(e is ErrorLoadingException)
        check(e.message?.contains("henüz yapılandırılmadı")==true)
        println("PASS unconfigured live feed fails closed")
    }
}
