package com.astekotaku.dramadunyam

import com.fasterxml.jackson.databind.ObjectMapper

private val json=ObjectMapper()
private var passed=0
private fun verify(name:String, value:Boolean) {
    check(value) { "FAIL: $name" }
    passed++
    println("PASS $name")
}
fun main() {
    val permit="verified-test-only"
    val allowed="media.example.test"
    fun sub(lang:String, url:String="https://$allowed/caption.vtt", ref:String=permit, auth:Boolean=true)=mapOf(
        "url" to url,"language" to lang,"permissionRef" to ref,"playbackAuthorized" to auth)
    fun source(id:String, lang:String="en", subtitles:List<Any> = emptyList(), ref:String=permit, drm:Any?=false, access:String="public",
               auth:Boolean=true,url:String="https://$allowed/$id.mp4",height:Int=720)=mapOf(
        "url" to url,"audio" to lang,"subtitles" to subtitles,"permissionRef" to ref,"drm" to drm,
        "access" to access,"playbackAuthorized" to auth,"height" to height)
    fun episode(id:String,n:Int,tracks:List<Any>)=mapOf("id" to id,"number" to n,"title" to "Bölüm $n","sources" to tracks)
    fun series(id:String, title:String, eps:List<Any>, ref:String=permit, auth:Boolean=true)=mapOf(
        "id" to id,"title" to title,"description" to "Örnek açıklama","poster" to "https://$allowed/poster.jpg",
        "categories" to listOf("Romance"),"aliases" to listOf("Örnek Alternatif"),"type" to "AsianDrama","episodes" to eps,"permissionRef" to ref,"metadataAuthorized" to auth)
    val original=source("original")
    val subTr=source("sub",subtitles=listOf(sub("en"),sub("tr","https://$allowed/tr.vtt")))
    val dub=source("dub","tr-TR",height=480)
    val refused=listOf(
        source("wrongRef",ref="unknown"),source("drm",drm=true),source("noDrmInfo",drm=null),
        source("membership",access="members"),source("notAllowed",auth=false),source("wrongHost",url="https://other.example.test/x.mp4"),
        source("spoof",url="https://$allowed.evil.test/x.mp4"),source("userinfo",url="https://evil@$allowed/x.mp4"),
        source("nonTLS",url="http://$allowed/x.mp4"),source("token",url="https://$allowed/x.mp4?token=secret"),
        source("dash",url="https://$allowed/x.mpd"),source("port",url="https://$allowed:8080/x.mp4")
    )
    val withBadSubtitle=source("notsub",subtitles=listOf(sub("tr",ref="unknown"),sub("tr",auth=false)))
    val input=json.writeValueAsString(mapOf("schemaVersion" to 1,"series" to listOf(
        series("original","A",listOf(episode("a",1,listOf(original)))),
        series("sub","B",listOf(episode("b",1,listOf(subTr)))),
        series("dub","İlk Aşk",listOf(episode("e2",2,listOf(original)),episode("e1",1,listOf(original,subTr,dub,withBadSubtitle)+refused))),
        series("untrusted","D",listOf(episode("d",1,listOf(dub))),ref="unknown"),
        series("noMeta","E",listOf(episode("e",1,listOf(dub))),auth=false)
    )))
    val parsed=CatalogPolicy(mapOf(permit to setOf(allowed))).parse(input)
    verify("Unconfigured policy denies every item",CatalogPolicy(emptyMap()).parse(input).isEmpty())
    verify("Only trusted metadata accepted", parsed.size==3)
    verify("Turkish dub then Turkish subtitles then original",parsed.map { it.id } == listOf("dub","sub","original"))
    val d=parsed.first()
    verify("Episode sequence remains chronological",d.episodes.map { it.number }==listOf(1,2))
    val tracks=d.episodes.first().tracks
    verify("Untrusted DRM membership/token/host sources rejected",tracks.size==4)
    verify("Turkish audio wins even at lower resolution",tracks.first().audio=="tr-TR")
    verify("Turkish subtitle next",tracks[1].priority()==1)
    verify("Turkish subtitle listed first",tracks[1].subtitles.first().language=="tr")
    verify("Unauthorized subtitles cannot affect ranking",tracks.last { it.url.endsWith("notsub.mp4") }.priority()==2)
    verify("Turkish diacritic search",d.searchText().contains(normalize("ilk ask")))
    verify("Original genre names map to Turkish category", d.hasGenre("romantik"))
    verify("Search matches alternative name and out-of-order terms", d.matches("alternatif ornek"))
    verify("AsianDrama type recognized", d.asianDrama)
    verify("Authorized poster",d.poster=="https://$allowed/poster.jpg")
    verify("Unknown schema denied",runCatching { CatalogPolicy(emptyMap()).parse("""{"schemaVersion":2,"series":[]}""") }.isFailure)
    verify("Empty production rights map",AccessConfig.feedUrl==null && AccessConfig.rights.isEmpty() && AccessConfig.metadataHosts.isEmpty())
    println("$passed tests passed, no network requests")
}
