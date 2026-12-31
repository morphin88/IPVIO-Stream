package com.ipvio.stream

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object EpgFull {
    private val cache = LruCache<String, Pair<Long, List<EpgEntry>>>(300)
    fun trim() { cache.clear(); EpgNet.nothing.clear() }

    /**
     * Program of a channel: from 1 h back, for channels with archive (catchup) as far back as the archive reaches.
     * First cache and loaded XMLTV (without network), then Xtream.
     */
    suspend fun get(item: Item): List<EpgEntry> {
        val nowMs = System.currentTimeMillis()
        val nowSec = nowMs / 1000
        cache[item.id]?.let { if (nowMs - it.first < 600_000) return it.second }
        // The full program table can hold days of shows: parsing and Base64 decoding run off the main thread, whoever calls this
        return withContext(Dispatchers.Default) { getFresh(item, nowMs, nowSec) }
    }

    /**
     * What [get] would return without a request: the cached program if still fresh, or (T-567) that of the loaded guide when it
     * is enough. Nothing is stored for the guide, so a new guide or another manual choice counts at once. Cheap enough for
     * composition: map lookups and one pass over the shows of this channel.
     */
    fun peek(item: Item): List<EpgEntry>? {
        val nowMs = System.currentTimeMillis()
        cache[item.id]?.let { if (nowMs - it.first < 600_000) return it.second }
        val days = Catchup.of(item)?.days ?: 0
        return local(item, days, nowMs / 1000).takeIf { EpgFullLogic.enough(it, days, nowMs / 1000) }
    }

    private fun local(item: Item, days: Int, nowSec: Long): List<EpgEntry> {
        val from = EpgFullLogic.from(days, nowSec)
        return Xmltv.realForItem(item).filter { it.end > from }
    }

    private suspend fun getFresh(item: Item, nowMs: Long, nowSec: Long): List<EpgEntry> {
        val days = Catchup.of(item)?.days ?: 0
        val from = EpgFullLogic.from(days, nowSec)
        val local = local(item, days, nowSec)
        if (EpgFullLogic.enough(local, days, nowSec) && !Xmltv.isPublic(item)) return local
        val url = Epg.xtreamApi(item, "get_simple_data_table")
        // T-515: a channel whose table was empty a moment ago is not asked again; the loaded XMLTV above is always read
        if (url != null && !EpgNet.nothing.skip(url, nowMs)) {
            val body = EpgNet.fetch(url)
            if (body != null) {
                val min = Xmltv.offsetOf(item)   // T-728
                val out = EpgOffsetLogic.shift(Epg.parseListings(body) { _, e -> e + min * 60L > from }, min)
                if (out.isNotEmpty()) { cache[item.id] = nowMs to out; return out }
                EpgNet.nothing.empty(url, System.currentTimeMillis())
            }
        }
        if (local.isNotEmpty()) return local
        return Epg.now(item)
    }

    /** Past shows in a channel's archive, newest first. */
    suspend fun archive(item: Item): List<EpgEntry> {
        val info = Catchup.of(item) ?: return emptyList()
        return CatchupLogic.archived(info, get(item), System.currentTimeMillis() / 1000)
    }
}
