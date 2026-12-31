package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.concurrent.ConcurrentHashMap

/**
 * T-700 (#613): events read from channel names ([EventNameLogic]), used where a channel has no guide entry of its own.
 * Off by default; the channel names, ids and favourites are never changed. Stored in "ipvio_livetv".
 */
object EventNames {
    private const val PREFS = "ipvio_livetv"

    var on by mutableStateOf(false)
        private set
    /** Zone of names without a zone of their own, index into [EventNameLogic.ZONE_CHOICES]. */
    var zoneChoice by mutableIntStateOf(0)
        private set
    private var inited = false

    private class Parsed(val event: EventNameLogic.Event?)
    private val memo = ConcurrentHashMap<String, Parsed>()
    @Volatile private var memoKey = ""

    @Synchronized fun init(c: Context) {
        if (inited) return
        inited = true
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        on = p.getBoolean("names_events", false)
        zoneChoice = p.getInt("names_zone", 0).coerceIn(0, EventNameLogic.ZONE_CHOICES.lastIndex)
    }

    fun setOn(c: Context, v: Boolean) { on = v; save(c) }
    fun setZone(c: Context, v: Int) { zoneChoice = v; save(c) }

    private fun save(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("names_events", on).putInt("names_zone", zoneChoice).apply()
        memo.clear()
        Epg.trim()
        EpgFull.trim()
        Xmltv.guideChanged()
    }

    /** The event in the name of the Live TV channel [item], or null (also while the switch is off). */
    fun of(item: Item): EventNameLogic.Event? {
        if (!on || item.kind != Kind.LIVE) return null
        val zone = EventNameLogic.zoneFor(zoneChoice, General.zone())
        val now = System.currentTimeMillis() / 1000
        // a name without a date means "today", and finished events fall out: read again after an hour
        val key = zone.id + "|" + now / 3600
        if (memoKey != key) { memo.clear(); memoKey = key }
        return memo.getOrPut(item.title) { Parsed(EventNameLogic.parse(item.title, now, zone)) }.event
    }

    /** The event as a guide entry: the pairing or show as title, the short channel name as description. */
    fun entries(item: Item): List<EpgEntry> =
        of(item)?.let { listOf(EpgEntry(it.title, it.shortName, it.start, it.end)) }.orEmpty()
}
