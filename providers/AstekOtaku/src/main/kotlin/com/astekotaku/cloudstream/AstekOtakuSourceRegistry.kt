package com.astekotaku.cloudstream

/** Add only providers whose catalogs and media are authorized for this plugin. */
object AstekOtakuSourceRegistry {
    fun create(): List<AstekOtakuSource> = listOf(
        AstekOtakuSource(
            id = "open-license-test",
            label = "Açık lisanslı test videosu",
            api = AstekOtakuTestProvider(providerName = "AstekOtaku Birleşik Test Kaynağı"),
        ),
    )
}
