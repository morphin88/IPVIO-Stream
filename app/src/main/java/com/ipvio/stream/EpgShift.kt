package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

/**
 * T-702 (#615): the detected time-zone correction of each provider's XMLTV guide ([EpgShiftLogic]). Only the provider's own
 * "xmltv.php" is moved, never an own guide. Asks only the user's provider, at most [EpgShiftLogic.MAX_ASKED] short guides,
 * once in 12 hours. Stored in "ipvio_epg".
 */
object EpgShift {
    private const val PREFS = "ipvio_epg"
    /** Beside the stored guide, so both are there or gone together. */
    private const val APPLIED_FILE = "xmltv_shift.txt"
    private const val EVERY_MS = 12 * 3_600_000L

    var on by mutableStateOf(true)
        private set
    /** Provider host → seconds its guide is moved by. */
    var shifts by mutableStateOf(emptyMap<String, Long>())
        private set
    @Volatile private var app: Context? = null
    @Volatile private var checkedAt = 0L
    /** Provider host → seconds the shows of the guide on screen were moved by. Differs from [shifts] until a reload came through. */
    @Volatile private var applied = emptyMap<String, Long>()
    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)

    fun init(c: Context) {
        app = c.applicationContext
        val p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        on = p.getBoolean("tz_auto", true)
        shifts = EpgShiftLogic.decode(p.getString("tz_shift", ""))
    }

    fun isProviderGuide(url: String): Boolean = "xmltv.php" in url

    /** The stored guide is about to be used: what it was moved by. */
    fun readApplied(c: Context) {
        applied = EpgShiftLogic.decode(runCatching { File(c.cacheDir, APPLIED_FILE).readText() }.getOrNull())
    }

    /** A newly loaded guide is on screen (see [EpgShiftLogic.applied]). */
    fun shown(used: Map<String, Long>, filled: Boolean) { applied = EpgShiftLogic.applied(used, applied, filled) }

    /** That guide was stored. */
    fun storeApplied(c: Context) { runCatching { File(c.cacheDir, APPLIED_FILE).writeText(EpgShiftLogic.encode(applied)) } }

    fun setOn(c: Context, v: Boolean) {
        on = v
        checkedAt = 0L
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("tz_auto", v).apply()
    }

    /** Seconds the guide file at [url] is moved by while it is read. */
    fun shiftFor(url: String): Long =
        if (!on || !isProviderGuide(url)) 0L else shifts[EpgOverrideLogic.hostOf(url)] ?: 0L

    /** After a guide is on screen: compares it with a few short guides and loads it again when the correction changed. */
    fun check(urls: List<String>, live: List<Item>, reload: () -> Unit) {
        val c = app ?: return
        val now = System.currentTimeMillis()
        if (!on || now - checkedAt < EVERY_MS) return
        val hosts = urls.filter { isProviderGuide(it) }.map { EpgOverrideLogic.hostOf(it) }.toSet()
        if (hosts.isEmpty()) return
        checkedAt = now
        scope.launch {
            delay(10_000)
            val next = HashMap(shifts)
            val base = applied
            var again = false
            for (host in hosts) {
                val current = base[host] ?: 0L
                if (current == EpgShiftLogic.UNKNOWN) continue
                val found = ArrayList<Long>()
                var asked = 0
                val nowSec = System.currentTimeMillis() / 1000
                for (item in live) {
                    if (asked >= EpgShiftLogic.MAX_ASKED || EpgShiftLogic.agreed(found) != null) break
                    val url = Epg.xtreamApi(item, "get_short_epg") ?: continue
                    if (EpgOverrideLogic.hostOf(url) != host) continue
                    val full = Xmltv.asSent(item)   // T-728: without the viewer's own offset
                    if (full.none { it.end > nowSec }) continue
                    asked++
                    val body = EpgNet.fetch("$url&limit=8") ?: continue
                    EpgShiftLogic.channelShift(Epg.parseListings(body), full)?.let { found.add(it) }
                }
                val shift = EpgShiftLogic.agreed(found) ?: continue
                val value = EpgShiftLogic.next(current, shift) ?: if (shift == 0L) current else continue
                next[host] = value
                if (shift == 0L) continue
                again = true
                Diag.note("Guide: time zone correction of the provider's guide is now ${EpgShiftLogic.label(value)}")
            }
            val stored = next.filterValues { it != 0L }
            if (!on) return@launch
            // a guide moved differently came on screen meanwhile: the comparison was with the one before
            if (applied != base) { checkedAt = 0L; check(urls, live, reload); return@launch }
            if (!again && stored == shifts) return@launch
            shifts = stored
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("tz_shift", EpgShiftLogic.encode(stored)).apply()
            if (!again) return@launch
            Epg.trim()
            EpgFull.trim()
            reload()
        }
    }
}
