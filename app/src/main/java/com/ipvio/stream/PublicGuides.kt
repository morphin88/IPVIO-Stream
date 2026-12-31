package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request

/**
 * T-704 (#618): the chosen countries of the public guides ([PublicGuideLogic]). Off until a country is chosen; only then
 * the source is contacted. Stored in "ipvio_epg".
 */
object PublicGuides {
    private const val PREFS = "ipvio_epg"

    var countries by mutableStateOf(emptyList<String>())
        private set
    /** Addresses of the files of the chosen countries, loaded after the playlist's and the own guide. */
    @Volatile var urls: List<String> = emptyList()
        private set

    fun init(c: Context) {
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        countries = PublicGuideLogic.split(p.getString("public_countries", ""))
        urls = PublicGuideLogic.split(p.getString("public_urls", "")).filter { it.startsWith(PublicGuideLogic.BASE) }
    }

    /** The countries the source offers now, or null when it cannot be reached. */
    suspend fun listing(): Map<String, List<String>>? = withContext(Dispatchers.IO) {
        runCatching {
            Net.base.newCall(Request.Builder().url(PublicGuideLogic.BASE).build()).execute().use { r ->
                if (!r.isSuccessful) null else PublicGuideLogic.parseListing(r.body!!.string()).takeIf { it.isNotEmpty() }
            }
        }.getOrNull()
    }

    fun choose(c: Context, chosen: List<String>, listing: Map<String, List<String>>) {
        countries = chosen
        urls = PublicGuideLogic.urls(listing, chosen)
        save(c)
    }

    fun clear(c: Context) {
        countries = emptyList()
        urls = emptyList()
        save(c)
    }

    private fun save(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("public_countries", countries.joinToString(" ")).putString("public_urls", urls.joinToString(" ")).apply()
    }
}
