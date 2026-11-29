package com.ipvio.desktop

import com.ipvio.stream.Episode
import com.ipvio.stream.Item
import com.ipvio.stream.StalkerApi
import com.ipvio.stream.StalkerLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Episodes of a series entry: M3U lists carry them, a Stalker series is a placeholder whose episodes the portal gives on request. */
object SeriesSource {
    fun order(l: List<Episode>): List<Episode> = l.sortedWith(compareBy({ it.season }, { it.num }))

    fun label(e: Episode): String =
        "S%02dE%02d".format(e.season, e.num) + (e.title.takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")

    /** null = the portal did not answer (see [StalkerApi.lastSeriesDetail] is not public; the caller shows a general text). */
    suspend fun episodes(series: Item): List<Episode>? = withContext(Dispatchers.IO) {
        val lazy = StalkerLogic.lazyUrls(series).firstOrNull()?.first
        if (lazy == null) order(series.episodes.toList()) else StalkerApi.episodeList(lazy)?.let { order(it) }
    }
}
