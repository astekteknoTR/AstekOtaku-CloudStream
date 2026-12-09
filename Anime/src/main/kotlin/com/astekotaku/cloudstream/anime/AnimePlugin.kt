package com.astekotaku.cloudstream.anime

import android.app.AlertDialog
import android.content.Context
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.HomePageList
import com.lagradost.cloudstream3.HomePageResponse
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.MainPageRequest
import com.lagradost.cloudstream3.SearchResponse
import com.lagradost.cloudstream3.TvType
import com.lagradost.cloudstream3.mainPageOf
import com.lagradost.cloudstream3.newHomePageResponse
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin
import kotlinx.coroutines.CancellationException

private val sourceNames = listOf("Anizium", "Anizm", "WioAnime")
private const val PREFS = "astekotaku_anime_sources"

@CloudstreamPlugin
class AnimePlugin : Plugin() {
    override fun load(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        registerMainAPI(AnimeHub { prefs.getBoolean(it, true) })
        openSettings = { activity ->
            AlertDialog.Builder(activity)
                .setTitle("Anime kaynakları")
                .setMessage("Kaynak eklentilerini ayrıca kurun. Yalnızca izleme izniniz olan içerikleri kullanın.")
                .setPositiveButton("Kaynak seç") { _, _ ->
                    AlertDialog.Builder(activity)
                        .setTitle("Kaynakları aç / kapat")
                        .setMultiChoiceItems(sourceNames.toTypedArray(),
                            BooleanArray(sourceNames.size) { prefs.getBoolean(sourceNames[it], true) }
                        ) { _, index, enabled ->
                            prefs.edit().putBoolean(sourceNames[index], enabled).apply()
                        }
                        .setPositiveButton("Kapat", null).show()
                }
                .setNegativeButton("Kapat", null)
                .show()
        }
    }
}

class AnimeHub(private val enabled: (String) -> Boolean) : MainAPI() {
    override var name = "Anime"
    override var mainUrl = "https://github.com/astekteknoTR/AstekOtaku-CloudStream"
    override var lang = "tr"
    override val supportedTypes = setOf(TvType.Anime, TvType.AnimeMovie, TvType.OVA)
    override val hasMainPage = true
    override val mainPage = mainPageOf(*sourceNames.map { it to it }.toTypedArray())

    private fun source(label: String): MainAPI? {
        if (!enabled(label)) return null
        return APIHolder.allProviders.firstOrNull { api ->
            api !== this && (api.name.equals(label, true) ||
                api.name.equals("${label}Provider", true))
        }
    }

    private suspend fun <T> safe(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    } catch (_: LinkageError) {
        null
    }

    override suspend fun getMainPage(page: Int, request: MainPageRequest): HomePageResponse {
        val api = source(request.name) ?: return newHomePageResponse(request, emptyList(), false)
        if (!api.hasMainPage) return newHomePageResponse(request, emptyList(), false)
        val first = api.mainPage.firstOrNull()
            ?: return newHomePageResponse(request, emptyList(), false)
        val result = safe { api.getMainPage(page, MainPageRequest(first.name, first.data, first.horizontalImages)) }
            ?: return newHomePageResponse(request, emptyList(), false)
        val rows = result.items.map { row ->
            HomePageList("${request.name} · ${row.name}", row.list, row.isHorizontalImages)
        }
        return newHomePageResponse(rows, result.hasNext)
    }

    override suspend fun search(query: String): List<SearchResponse> {
        return sourceNames.mapNotNull { source(it) }.flatMap { api ->
            safe { api.search(query) }.orEmpty()
        }.distinctBy { it.apiName to it.url }
    }
}
