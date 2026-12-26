package com.astekotaku.arsivtr

import com.lagradost.cloudstream3.plugins.BasePlugin
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin

@CloudstreamPlugin
class ArsivTRPlugin : BasePlugin() {
    override fun load() {
        registerMainAPI(ArsivTRProvider())
    }
}
