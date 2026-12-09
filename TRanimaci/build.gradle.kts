version = 20

cloudstream {
    authors     = listOf("keyiflerolsun","patr0n")
    language    = "tr"
    description = "TRanimeci - Türkiye'nin Online Anime izleme sitesi."

    /**
     * Status int as the following:
     * 0: Down
     * 1: Ok
     * 2: Slow
     * 3: Beta only
    **/
    status  = 1 // will be 3 if unspecified
    tvTypes = listOf("Anime")
    iconUrl = "https://www.google.com/s2/favicons?domain=tranimaci.com&sz=%size%"
}

// The host app provides coroutines at runtime; compile against its Android API.
dependencies {
    add("compileOnly", "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
}
