package com.ipvio.stream

import android.app.Activity
import android.content.Intent
import android.util.Log

/**
 * T-342b (b3, b4): the switches of the player handover (b3) and the kept player (b4). Each is a release constant ([HANDOVER] default ON, [KEEP] default OFF). With
 * a switch off the code path is exactly the one from before T-342b (the Home preview is stopped, the player is released on Back).
 * Rules of the test-build mask: [PlayerHandoverLogic].
 *
 * Test builds only (debug and bench, [TestBuildLogic]): `am start ... --ei ph_off <n>` (or `--es ph_off keep`) or
 * `setprop debug.ipvio.ph_off <n>` switch steps off for an A/B run (a step that is off by its constant stays off) with the timing script; an intent without the extra changes
 * nothing. In the build for users nothing is read and the constants decide. b5 (guide preview) has no switch: it is a plan only.
 */
object PlayerHandoverSwitch {
    /** b3: the Home preview of the opened channel becomes the player. Set to false to go back to stop-and-build everywhere. */
    private const val HANDOVER = true

    /**
     * b4: the main player is kept after Back (stopped, not released). OFF since the first device runs (18 Dec 2026): the player build
     * takes 13 to 26 ms, so a kept player saves at most that, and the runs showed no gain. The code stays; set to true to try it again.
     */
    private const val KEEP = false

    const val EXTRA = "ph_off"
    const val PROP = "debug.ipvio.ph_off"

    private val allowed = TestBuildLogic.allowed(BuildConfig.DEBUG, BuildConfig.BUILD_TYPE)

    @Volatile private var offMask = 0

    val handover: Boolean get() = HANDOVER && !(allowed && PlayerHandoverLogic.off(offMask, PlayerHandoverLogic.OFF_HANDOVER))
    val keep: Boolean get() = KEEP && !(allowed && PlayerHandoverLogic.off(offMask, PlayerHandoverLogic.OFF_KEEP))

    /** `--ei ph_off <n>` or `--es ph_off <names>` of a start intent (also a new intent of the running app). */
    fun fromIntent(intent: Intent?) {
        if (!allowed) return
        val v = intent?.extras?.get(EXTRA) ?: return
        set(PlayerHandoverLogic.parseMask(v.toString()))
    }

    /** `setprop debug.ipvio.ph_off <n>`: read once in the background; an extra of the start intent wins. */
    fun fromProperty(activity: Activity, intentHadExtra: Boolean) {
        if (!allowed || intentHadExtra) return
        Thread({
            val text = runCatching {
                val p = ProcessBuilder("getprop", PROP).redirectErrorStream(true).start()
                p.inputStream.bufferedReader().use { it.readLine() }
            }.getOrNull()
            if (!text.isNullOrBlank()) activity.runOnUiThread { set(PlayerHandoverLogic.parseMask(text)) }
        }, "ph-prop").start()
    }

    private fun set(m: Int) {
        if (m == offMask) return
        offMask = m
        if (!keep) PlayerHandover.releaseKept("switch")
        Diag.note("Player handover: " + PlayerHandoverLogic.describe(m))
        Log.i("IPVIO-AUTO", "PHOFF $m")
    }
}
