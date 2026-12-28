package com.ipvio.desktop

import com.ipvio.stream.CatchupInfo
import com.ipvio.stream.CatchupLogic
import com.ipvio.stream.EpgEntry
import com.ipvio.stream.Net
import com.ipvio.stream.StalkerApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/** One show of the guide; [archive] = the provider keeps a recording of it. */
class GuideShow(val e: EpgEntry, val archive: Boolean)

/** The guide of one channel: [zone] is the time zone of the Xtream server (the archive address is written in it). */
class GuideData(val shows: List<GuideShow>, val zone: TimeZone, val xtream: Boolean)

/**
 * The programme guide of a live channel, with the days that lie in the past when the provider keeps an archive.
 * Xtream: the "get_simple_data_table" query lists the whole programme (past days too) and marks each show that has a
 * recording. Portal (Stalker): the short guide only (what is on now and next); an archive is not read from portals yet.
 */
object Guide {
    private val http = Net.base.newBuilder().callTimeout(25, TimeUnit.SECONDS).build()

    /** Xtream sends title and description Base64-encoded; some providers send plain text. */
    fun decode(s: String): String {
        if (s.isBlank()) return ""
        return try {
            val d = String(java.util.Base64.getMimeDecoder().decode(s), Charsets.UTF_8)
            if (d.isBlank() || d.contains('\uFFFD')) s else d
        } catch (e: Exception) { s }
    }

    /** Reads "epg_listings" of an Xtream answer. Broken entries are skipped; the result is sorted by start time. */
    fun parseTable(body: String): List<GuideShow> {
        val out = ArrayList<GuideShow>()
        try {
            val a = JSONObject(body).optJSONArray("epg_listings") ?: return emptyList()
            for (x in 0 until a.length()) {
                val o = a.optJSONObject(x) ?: continue
                val s = o.optString("start_timestamp").toLongOrNull() ?: continue
                val e = o.optString("stop_timestamp").toLongOrNull() ?: continue
                if (e <= s || e - s > 86400L) continue
                val arch = CatchupLogic.apiInt(o.optString("has_archive")) > 0
                out.add(GuideShow(EpgEntry(decode(o.optString("title")), decode(o.optString("description")), s, e), arch))
            }
        } catch (e: Exception) { return emptyList() }
        out.sortBy { it.e.start }
        return out
    }

    /** The time zone from the server info of the Xtream login answer (null when it is missing or unknown). */
    fun serverZone(body: String): TimeZone? = try {
        val id = JSONObject(body).optJSONObject("server_info")?.optString("timezone").orEmpty()
        if (id.isBlank()) null else TimeZone.getTimeZone(id).takeIf { it.id == id }
    } catch (e: Exception) { null }

    /** Address of a show in the archive (null when it cannot be built). */
    fun archiveUrl(live: String, e: EpgEntry, zone: TimeZone, now: Long): String? {
        val info = CatchupInfo(CatchupLogic.XC, CatchupLogic.MAX_DAYS)
        if (!CatchupLogic.canPlay(info, e.start, e.end, now)) return null
        return CatchupLogic.url(info, live, e.start, e.end, now, zone)
    }

    private fun get(u: String): String? = try {
        http.newCall(Request.Builder().url(u).build()).execute().use { if (it.isSuccessful) it.body?.string() else null }
    } catch (e: Exception) { null }

    suspend fun load(url: String): GuideData = withContext(Dispatchers.IO) {
        val x = CatchupLogic.xtreamLive(url)
        if (x != null) {
            val base = "${x.host}/player_api.php?username=${x.user}&password=${x.pass}"
            val table = get("$base&action=get_simple_data_table&stream_id=${x.id}")?.let(::parseTable).orEmpty()
            val shows = table.ifEmpty { get("$base&action=get_short_epg&stream_id=${x.id}&limit=12")?.let(::parseTable).orEmpty() }
            val zone = get(base)?.let(::serverZone) ?: TimeZone.getDefault()
            return@withContext GuideData(shows, zone, true)
        }
        if (StalkerSource.isPortalAddress(url)) {
            val list = try { StalkerApi.shortEpg(url, 12) } catch (e: Exception) { emptyList() }
            return@withContext GuideData(list.map { GuideShow(it, false) }, TimeZone.getDefault(), false)
        }
        GuideData(emptyList(), TimeZone.getDefault(), false)
    }
}
