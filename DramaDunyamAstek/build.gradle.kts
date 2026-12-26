import com.lagradost.cloudstream3.gradle.CloudstreamExtension

version = 2
configure<CloudstreamExtension> {
    description = "AstekOtaku özgün test sürümü: Türkçe dublaj ve altyazı öncelikli. İzinli katalog yapılandırılana kadar içerik ve oynatma kapalı."
    authors = listOf("AstekOtaku")
    language = "tr"
    status = 3
    tvTypes = listOf("AsianDrama", "TvSeries")
    iconUrl = "https://raw.githubusercontent.com/astekteknoTR/AstekOtaku-CloudStream/main/assets/astekotaku-logo.webp"
}
dependencies {
    "compileOnly"("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.1")
    "compileOnly"("com.fasterxml.jackson.core:jackson-databind:2.13.1")
}
