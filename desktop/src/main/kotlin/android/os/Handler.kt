package android.os

import javax.swing.SwingUtilities

/** Desktop stand-in: the main looper is the Swing event thread. */
class Looper private constructor() {
    companion object {
        private val main = Looper()
        fun getMainLooper(): Looper = main
    }
}

class Handler(@Suppress("UNUSED_PARAMETER") looper: Looper) {
    private val timers = java.util.concurrent.ConcurrentHashMap<Runnable, java.util.Timer>()
    fun post(r: Runnable): Boolean { SwingUtilities.invokeLater(r); return true }
    fun postDelayed(r: Runnable, ms: Long): Boolean {
        val t = java.util.Timer(true); timers[r] = t
        t.schedule(object : java.util.TimerTask() { override fun run() { timers.remove(r); SwingUtilities.invokeLater(r) } }, ms)
        return true
    }
    fun removeCallbacks(r: Runnable) { timers.remove(r)?.cancel() }
}
