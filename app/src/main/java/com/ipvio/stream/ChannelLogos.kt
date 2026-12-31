package com.ipvio.stream

import android.content.Context
import android.util.JsonReader
import android.util.JsonToken
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * T-703 (#619): own channel logos and, when switched on (off by default), logos of the open collection iptv-org/database.
 * Only then anything is loaded from it. Stored in "ipvio_logos"; the list of the collection is a cache file.
 */
object ChannelLogos {
    private const val PREFS = "ipvio_logos"
    private const val FILE = "channel_logos.txt"
    private const val API = "https://iptv-org.github.io/api/"
    private const val MAX_AGE_MS = 7 * 86_400_000L

    var mode by mutableIntStateOf(LogoLogic.OFF)
        private set
    @Volatile private var own: Map<String, String> = emptyMap()
    /** The channel whose own logo is being asked for; null = no dialog. */
    var asking by mutableStateOf<List<Item>?>(null)

    @Volatile private var index: LogoLogic.Index? = null
    private class Found(val url: String?)
    private val memo = ConcurrentHashMap<String, Found>()
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private var loading = false
    private var again = false
    private var inited = false

    @Synchronized fun init(c: Context) {
        if (inited) return
        inited = true
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        mode = p.getInt("mode", LogoLogic.OFF).coerceIn(LogoLogic.OFF, LogoLogic.ALL)
        own = LogoLogic.decodeOwn(p.getString("own", ""))
        if (mode != LogoLogic.OFF) load(c.applicationContext)
    }

    fun setMode(c: Context, v: Int) {
        init(c)
        mode = v
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("mode", v).apply()
        if (v != LogoLogic.OFF) load(c.applicationContext)
        Xmltv.guideChanged()
    }

    fun ownFor(item: Item): String? = own[item.id]

    /** Sets (or with a blank address removes) the own logo of [items], a channel and its quality variants. */
    fun setOwn(c: Context, items: List<Item>, url: String) {
        init(c)
        val next = HashMap(own)
        for (i in items) if (url.isBlank()) next.remove(i.id) else next[i.id] = url
        own = next
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("own", LogoLogic.encodeOwn(next)).apply()
        Xmltv.guideChanged()
    }

    /** The logo of the Live TV channel [item]; [current] is the playlist's or the guide's. Cheap, safe in composition. */
    fun apply(item: Item, current: String?): String? = LogoLogic.pick(mode, own[item.id], current) {
        val i = index ?: return@pick null
        memo.getOrPut(item.id) { Found(i.find(item.tvgId, item.title)) }.url
    }

    /** T-712: loads what is missing or a week old: the logos when they are on, the channel data when that is on. */
    fun loadLists(c: Context) = load(c.applicationContext)

    /** Reads the stored list, then loads a new one when it is missing or a week old. A call during a run is done after it. */
    @Synchronized private fun load(c: Context) {
        again = true
        if (loading) return
        loading = true
        scope.launch { while (next()) pass(c) }
    }

    @Synchronized private fun next(): Boolean {
        if (!again) loading = false
        return again.also { again = false }
    }

    private fun old(f: File) = !f.exists() || System.currentTimeMillis() - f.lastModified() > MAX_AGE_MS

    private fun pass(c: Context) {
        try {
            val logos = File(c.cacheDir, FILE)
            val data = ChannelData.file(c)
            if (mode != LogoLogic.OFF && index == null && logos.exists()) use(logos)
            if (ChannelData.on && !KnownChannels.active) ChannelData.read(c)
            val newLogos = mode != LogoLogic.OFF && old(logos)
            val newData = ChannelData.on && old(data)
            if (!newLogos && !newData) return
            download(logos.takeIf { newLogos }, data.takeIf { newData })
            if (newLogos && logos.exists()) use(logos)
            if (newData) ChannelData.read(c)
        } catch (e: Exception) {
            Diag.note("Channel lists: not loaded (${e.javaClass.simpleName})")
        } catch (e: OutOfMemoryError) {
            Diag.note("Channel lists: not loaded (memory)")
        }
    }

    private fun use(file: File) {
        val entries = file.bufferedReader().useLines { lines -> lines.mapNotNull { LogoLogic.decodeIndex(it) }.toList() }
        index = LogoLogic.Index(entries)
        memo.clear()
        Xmltv.guideChanged()
    }

    private fun <T> fetch(name: String, read: (JsonReader) -> T): T =
        Net.base.newCall(Request.Builder().url(API + name).build()).execute().use { r ->
            if (!r.isSuccessful) throw java.io.IOException("HTTP ${r.code}")
            JsonReader(r.body!!.charStream()).use(read)
        }

    /** The next object as name → value; lists become their string members, everything else is skipped. */
    private fun flat(j: JsonReader): Map<String, Any> {
        val out = HashMap<String, Any>()
        j.beginObject()
        while (j.hasNext()) {
            val n = j.nextName()
            when (j.peek()) {
                JsonToken.STRING, JsonToken.NUMBER -> out[n] = j.nextString()
                JsonToken.BOOLEAN -> out[n] = j.nextBoolean()
                JsonToken.BEGIN_ARRAY -> {
                    val l = ArrayList<String>()
                    j.beginArray()
                    while (j.hasNext()) if (j.peek() == JsonToken.STRING) l.add(j.nextString()) else j.skipValue()
                    j.endArray()
                    out[n] = l
                }
                else -> j.skipValue()
            }
        }
        j.endObject()
        return out
    }

    /** The logo of each channel of the collection. */
    private fun fetchLogos(): Map<String, LogoLogic.Logo> = fetch("logos.json") { j ->
        val m = HashMap<String, LogoLogic.Logo>()
        j.beginArray()
        while (j.hasNext()) {
            val o = flat(j)
            val id = o["channel"] as? String ?: continue
            val url = o["url"] as? String ?: continue
            // a logo of one regional feed counts only when the channel has no general one
            val logo = LogoLogic.Logo(url, o["in_use"] != false && o["feed"] == null, o["format"] as? String ?: "",
                (o["width"] as? String)?.toDoubleOrNull()?.toInt() ?: 0)
            LogoLogic.choose(listOfNotNull(m[id], logo))?.let { m[id] = it }
        }
        j.endArray()
        m
    }

    /** A new stored list, written beside the old one and swapped in only when it is complete and not empty. */
    private class Out(val file: File) {
        private val tmp = File(file.path + ".tmp")
        private val w = tmp.bufferedWriter()
        private var n = 0
        fun line(s: String) { w.write(s); w.write("\n"); n++ }
        fun close(ok: Boolean) {
            w.close()
            if (!ok || n == 0) { tmp.delete(); return }
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
    }

    /** Writes the list of the logos and, T-712, the channel data (null = not asked for) from one read of the channels. */
    private fun download(logoFile: File?, dataFile: File?) {
        val logos = if (logoFile == null) emptyMap() else fetchLogos()
        fetch("channels.json") { j ->
            val logoOut = logoFile?.let { Out(it) }
            val dataOut = dataFile?.let { Out(it) }
            var ok = false
            try {
                j.beginArray()
                while (j.hasNext()) {
                    val o = flat(j)
                    val id = o["id"] as? String ?: continue
                    val names = listOfNotNull(o["name"] as? String) + strings(o["alt_names"])
                    val country = (o["country"] as? String).orEmpty().lowercase().let { if (it == "uk") "gb" else it }
                    logos[id]?.let { logoOut?.line(LogoLogic.encodeIndex(LogoLogic.Entry(id, country, it.url, names))) }
                    dataOut?.line(ChannelDataLogic.encode(ChannelDataLogic.Entry(
                        id, country, ChannelDataLogic.facts(strings(o["categories"]), o["is_nsfw"] == true), names)))
                }
                j.endArray()
                ok = true
            } finally {
                logoOut?.close(ok)
                dataOut?.close(ok)
            }
        }
    }

    private fun strings(v: Any?): List<String> = (v as? List<*>).orEmpty().filterIsInstance<String>()
}
