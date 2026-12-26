import com.lagradost.cloudstream3.gradle.CloudstreamExtension

version = 1

configure<CloudstreamExtension> {
    description = "Internet Archive'daki açık lisanslı Türkçe ders videoları ve belgeseller. Yalnızca yayıncısı doğrulanan içerikler oynatılır."
    authors = listOf("AstekOtaku")
    language = "tr"
    status = 3 // Beta
    tvTypes = listOf("TvSeries", "Documentary")
    iconUrl = "https://raw.githubusercontent.com/astekteknoTR/AstekOtaku-CloudStream/main/assets/astekotaku-logo.webp"
}

dependencies {
    // Uygulamanın içinde zaten var; eklentiye paketlenmez.
    "compileOnly"("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    "compileOnly"("com.fasterxml.jackson.core:jackson-databind:2.13.1")
}
