package com.astekotaku.cloudstream

import android.app.AlertDialog
import android.content.Context
import com.lagradost.cloudstream3.plugins.CloudstreamPlugin
import com.lagradost.cloudstream3.plugins.Plugin

@CloudstreamPlugin
class AstekOtakuMainPlugin : Plugin() {
    override fun load(context: Context) {
        val appContext = context.applicationContext
        val sources = AstekOtakuSourceRegistry.create()

        sources.forEach { registerMainAPI(it.api) }
        registerMainAPI(
            AstekOtakuAggregatorProvider(sources) { source ->
                sourceEnabled(appContext, source.id)
            }
        )

        openSettings = { settingsContext ->
            val preferences = settingsContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            val labels = sources.map { it.label }.toTypedArray()
            val checked = BooleanArray(sources.size) { index ->
                preferences.getBoolean(sourcePreferenceKey(sources[index].id), true)
            }

            AlertDialog.Builder(settingsContext)
                .setTitle("AstekOtaku kaynakları")
                .setMultiChoiceItems(labels, checked) { _, index, enabled ->
                    preferences.edit()
                        .putBoolean(sourcePreferenceKey(sources[index].id), enabled)
                        .apply()
                }
                .setPositiveButton("Kapat", null)
                .show()
        }
    }

    private fun sourceEnabled(context: Context, id: String): Boolean =
        context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            .getBoolean(sourcePreferenceKey(id), true)

    private fun sourcePreferenceKey(id: String) = "source_enabled_$id"

    private companion object {
        const val PREFERENCES_NAME = "astekotaku-cloudstream-sources"
    }
}
