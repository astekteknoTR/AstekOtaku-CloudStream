package com.astekotaku.cloudstream

import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.SearchResponse
import java.util.concurrent.CancellationException

data class AstekOtakuSource(
    val id: String,
    val label: String,
    val api: MainAPI,
)

/** A single CloudStream provider that searches the enabled, approved source APIs. */
class AstekOtakuAggregatorProvider(
    private val sources: List<AstekOtakuSource>,
    private val isEnabled: (AstekOtakuSource) -> Boolean,
) : MainAPI() {
    override var mainUrl = "https://github.com/astekteknoTR/AstekOtaku-CloudStream"
    override var name = "AstekOtaku"
    override var lang = "tr"
    override val supportedTypes = sources.flatMap { it.api.supportedTypes }.toSet()
    override val hasMainPage = false

    override suspend fun search(query: String): List<SearchResponse> = buildList {
        sources.filter(isEnabled).forEach { source ->
            try {
                source.api.search(query)?.let(::addAll)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // A source outage should not prevent searches from the other approved providers.
            }
        }
    }
}
