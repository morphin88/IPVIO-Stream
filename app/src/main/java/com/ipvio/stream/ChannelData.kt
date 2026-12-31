package com.ipvio.stream

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * T-712: switch and stored copy of the channel data of iptv-org/database (genres, adult mark), off by default. [ChannelLogos] loads
 * it, from the list the logos also need. The rules are in [ChannelDataLogic] and [KnownChannels].
 */
object ChannelData {
    private const val PREFS = "ipvio_logos"
    private const val KEY = "data"
    /** Not in the cache folder: when Android clears that, marked channels would show until the next download. */
    private const val FILE = "channel_data.txt"
    private const val FIRST_READ_MS = 5_000L
    private const val UPDATE_DELAY_MS = 20_000L

    var on by mutableStateOf(false)
        private set
    /** Changes when other facts are in use; a key for lists that depend on them. */
    var version by mutableIntStateOf(0)
        private set

    private val scope = CoroutineScope(SupervisorJob() + BgWork.io + BgWork.guard)
    private val main = Handler(Looper.getMainLooper())
    /** Open until the stored copy was read at the start. */
    @Volatile private var reading: CountDownLatch? = null
    /** The list put together last, so new facts can look up its names ahead. */
    @Volatile private var lastList: java.lang.ref.WeakReference<List<Item>>? = null
    private var inited = false

    fun file(c: Context): File = File(c.noBackupFilesDir, FILE)

    /** Main thread, before the playlist is read. */
    @Synchronized fun init(c: Context) {
        if (inited) return
        inited = true
        if (!c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)) return
        on = true
        // both hold Compose state, which must not be created by a background thread while the first screen is drawn
        PrivateCats.init(c)
        ChannelLogos.mode
        val app = c.applicationContext
        val latch = CountDownLatch(1)
        reading = latch
        scope.launch {
            try { read(app) } finally { latch.countDown() }
            delay(UPDATE_DELAY_MS)   // not while the app starts
            if (on) ChannelLogos.loadLists(app)
        }
    }

    /** With a PIN and hidden adult content the data can only be switched off on the unlocked parental control page. */
    val locked: Boolean get() = on && Parental.hideAdult && Parental.pinSet && !Parental.unlocked

    /** Returns false when [locked] keeps it on. */
    fun setOn(c: Context, v: Boolean): Boolean {
        init(c)
        if (!v && locked) return false
        if (v == on) return true
        on = v
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, v).apply()
        val app = c.applicationContext
        if (v) ChannelLogos.loadLists(app)
        else {
            KnownChannels.use(null)
            changed()
            scope.launch { if (!on) file(app).delete() }
        }
        return true
    }

    /** The stored copy is there or new: put it in use. Background only. */
    fun read(c: Context) {
        val f = file(c)
        if (!f.exists()) return
        try {
            val index = f.bufferedReader().useLines { l -> ChannelDataLogic.Index(l.mapNotNull { ChannelDataLogic.decode(it) }) }
            if (index.size == 0) return
            KnownChannels.use(index, lastList?.get().orEmpty())
            if (!on) KnownChannels.use(null)   // switched off meanwhile
            // At the start no list was put together yet: it finds the facts there and nothing has to be done again
            else if (lastList != null) main.post { changed() }
        } catch (e: Exception) {
            Diag.note("Channel data: not read (${e.javaClass.simpleName})")
        } catch (e: OutOfMemoryError) {
            Diag.note("Channel data: not read (memory)")
        }
    }

    /**
     * Called with every list the playlist store puts together, before its filters run. When parental control ([adult]) or the
     * private categories ask for adult channels, the stored copy is waited for, so none shows for a moment at the start, and the names
     * are looked up here instead of on the main thread.
     */
    fun prepare(list: List<Item>, adult: Boolean) {
        if (!on || list.isEmpty() || Looper.myLooper() == Looper.getMainLooper()) return
        val needed = adult || PrivateCats.parental
        if (needed) reading?.await(FIRST_READ_MS, TimeUnit.MILLISECONDS)
        // the whole list, not the few titles added to it; before the look-up: facts that come after it build the lists again
        if (list.size >= (lastList?.get()?.size ?: 0)) lastList = java.lang.ref.WeakReference(list)
        if (needed) KnownChannels.warm(list)
    }

    /** Everything made with other facts is made again. Main thread. */
    private fun changed() {
        LiveGenre.clear()
        version++
        if (Parental.hideAdult) Parental.refilter()
        if (PrivateCats.parental) PrivateCats.refresh()
    }
}
