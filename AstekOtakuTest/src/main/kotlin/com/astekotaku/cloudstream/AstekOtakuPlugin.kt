package com.astekotaku.cloudstream

import android.content.Context
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin

@CloudstreamPlugin
class AstekOtakuPlugin : Plugin() {
    override fun load(context: Context) {
        registerMainAPI(AstekOtakuTestProvider())
    }
}
