package com.ipvio.stream

import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * T-292: measurement switch for the billboard drawing (rules in [BillboardPerfLogic]). Debug and bench builds only; in a release
 * build [mask] stays 0 and nothing is read or stored. Read the bits where the new way is chosen: `if (!BbSwitch.off(BillboardPerfLogic.NO_BAKE))`.
 */
object BbSwitch {
    private val allowed = BillboardPerfLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

    /** Current mask (a state, so the screens follow a change made with a new start intent). */
    var mask by mutableIntStateOf(0)
        private set

    /** T-320c: second mask (bake candidates, [BillboardBakeMask]); 0 = today's behaviour. */
    var mask2 by mutableIntStateOf(0)
        private set

    /** true when [bit] of the second mask is set. */
    fun on2(bit: Int): Boolean = BillboardBakeMask.has(mask2, bit)

    /** true when [bit] is set, i.e. the new way behind it is switched off (OWN_LAYER: switched on). */
    fun off(bit: Int): Boolean = BillboardPerfLogic.has(mask, bit)

    /** `am start ... --ei bb_mask <n>` (or `--es`): sets the mask; an intent without the extra changes nothing. */
    fun fromIntent(intent: Intent?) {
        if (!allowed) return
        val ex = intent?.extras
        val v = ex?.get(BillboardPerfLogic.EXTRA)
        val v2 = ex?.get(BillboardPerfLogic.EXTRA2)
        if (v == null && v2 == null) return
        if (v != null) set(BillboardPerfLogic.parse(v.toString()), if (v2 != null) BillboardBakeMask.parse(v2.toString()) else 0)   // T-320c: bb_mask alone means mask2 = 0
        else set(mask, BillboardBakeMask.parse(v2.toString()))
    }

    /** `setprop debug.ipvio.bb <n>`: read once at the start, in the background; an extra of the start intent wins. */
    fun fromProperty(activity: android.app.Activity, intentHadExtra: Boolean, intentHadExtra2: Boolean = false) {
        if (!allowed || (intentHadExtra && intentHadExtra2)) return   // bb_mask in the intent also means mask2 = 0 (see fromIntent), so the second property is read only without either extra
        Thread({
            fun read(name: String): String? = runCatching {
                val p = ProcessBuilder("getprop", name).redirectErrorStream(true).start()
                p.inputStream.bufferedReader().use { it.readLine() }
            }.getOrNull()
            val text = if (intentHadExtra) null else read(BillboardPerfLogic.PROP)
            val text2 = if (intentHadExtra || intentHadExtra2) null else read(BillboardPerfLogic.PROP2)   // T-320c
            if (!text.isNullOrBlank()) activity.runOnUiThread { set(BillboardPerfLogic.parse(text), mask2) }
            if (!text2.isNullOrBlank()) activity.runOnUiThread { set(mask, BillboardBakeMask.parse(text2)) }
        }, "bb-prop").start()
    }

    /** T-296: called after the mask changed (the activity puts the window background back or takes it off). */
    var onChange: (() -> Unit)? = null

    private fun set(m: Int, m2: Int) {
        if (m == mask && m2 == mask2) return
        val changed = m != mask
        val changed2 = m2 != mask2
        mask = m
        mask2 = m2
        Diag.note(BillboardPerfLogic.describe(m, m2))
        // T-320a: the device script checks this line to see that the mask reached the app (test builds only: [set] is not reached otherwise).
        // T-320c: the second mask has a line of its own (`BBMASK2 <n>`), so the old check of `BBMASK <n>` keeps working unchanged.
        if (changed) android.util.Log.i("IPVIO-AUTO", "BBMASK $m")
        if (changed2) android.util.Log.i("IPVIO-AUTO", "BBMASK2 $m2")
        if (changed) onChange?.invoke()
    }

    /** One line in the log with the active mask (next to the `Frames:` lines), written at every start of the activity. */
    fun logMask() { if (allowed) Diag.note(BillboardPerfLogic.describe(mask, mask2)) }
}

/**
 * T-524: counts in test builds which way the billboard was drawn per frame, and the slow ones ([BillboardPathLogic]). The line goes to
 * logcat with the tag of the device tests (`IPVIO-AUTO: BBPATH ...`). A release build does nothing here.
 */
object BbPath {
    private val on = BillboardPerfLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)
    @Volatile private var path = BillboardPathLogic.NONE
    private val counter = BillboardPathLogic.Counter()

    /** Called by the billboard's draw step (main thread). */
    fun drawn(way: Int) { if (on) path = way }

    /** Called once per frame by the frame statistics thread. */
    fun frame(durationNs: Long) {
        if (!on) return
        counter.add(path, durationNs, android.os.SystemClock.elapsedRealtime())?.let { android.util.Log.i("IPVIO-AUTO", it) }
    }
}

/**
 * Perfetto section around [block] (`android.os.Trace`, no new dependency). Only for code that does not suspend: begin and end
 * must be on the same thread.
 */
inline fun <T> bbTrace(name: String, block: () -> T): T {
    android.os.Trace.beginSection(name)
    try { return block() } finally { android.os.Trace.endSection() }
}
