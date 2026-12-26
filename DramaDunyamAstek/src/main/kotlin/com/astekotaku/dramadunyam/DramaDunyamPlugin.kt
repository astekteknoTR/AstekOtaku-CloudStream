package com.astekotaku.dramadunyam

import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin

@CloudstreamPlugin
class DramaDunyamPlugin : BasePlugin() {
    override fun load() {
        registerMainAPI(DramaDunyamProvider())
    }
}
