package com.ipvio.stream

import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.media3.exoplayer.DefaultLoadControl
import coil.Coil

/**
 * Adaptation to the device's working memory. Many TV boxes and sticks have only 1 GB RAM:
 * there the image cache and player buffer are kept smaller so the app is not ended by the system.
 * Tiers: 0 = low (< 1.5 GB), 1 = medium (< 3 GB), 2 = high.
 */
object Mem {
    private var cachedTier = -1

    fun totalMb(ctx: Context): Long {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        return mi.totalMem / (1024 * 1024)
    }

    fun tier(ctx: Context): Int {
        if (cachedTier >= 0) return cachedTier
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mb = totalMb(ctx)
        cachedTier = tierFor(mb, am?.isLowRamDevice == true)
        return cachedTier
    }

    fun tierFor(totalMb: Long, lowRamFlag: Boolean): Int = when {
        lowRamFlag || (totalMb in 1..1536) -> 0
        totalMb in 1..3072 -> 1
        else -> 2
    }

    /** Share of the working memory for the image cache (Coil). */
    fun imageCachePercent(tier: Int): Double = when (tier) { 0 -> 0.08; 1 -> 0.13; else -> 0.18 }

    /** Images decoded at the same time (Coil default: 4). Two on small boxes, so decoding leaves CPU cores for scrolling. */
    fun imageDecoders(tier: Int): Int = if (tier >= 2) 4 else 2

    /** Buffer sizes for the player: (min ms, max ms, start ms, rebuffer ms, byte limit). */
    fun bufferPlan(tier: Int): IntArray = when (tier) {
        // After a stall playback resumes only with a few seconds in the buffer (rebuffer ms); too little means stall, play 1 s, stall again.
        // T-069e: start ms 1,000 / 1,250 / 1,500 (before 1,500 / 2,000 / 2,500): the picture comes sooner after Play and zapping.
        // On a slow line the automatic buffer mode raises it again (+2 s per level) and lowers it after clean playbacks.
        0 -> intArrayOf(10_000, 25_000, 1_000, 5_000, 14 * 1024 * 1024)
        1 -> intArrayOf(20_000, 40_000, 1_250, 6_000, 28 * 1024 * 1024)
        else -> intArrayOf(30_000, 60_000, 1_500, 8_000, -1)
    }

    /** T-269: the [DefaultLoadControl] inside [OnDemandLoadControl]; the player screen tells it whether a stream is on demand. */
    fun loadControl(ctx: Context): OnDemandLoadControl {
        val p = BufferLogic.scale(bufferPlan(tier(ctx)), BufferLogic.level(AppSettings.bufferMode, AppSettings.bufferLearned))
        val b = DefaultLoadControl.Builder().setBufferDurationsMs(p[0], p[1], p[2], p[3])
        val bytes = BufferLogic.byteLimit(p[4], Runtime.getRuntime().maxMemory())
        if (bytes > 0) b.setTargetBufferBytes(bytes).setPrioritizeTimeOverSizeThresholds(false)
        // T-672 (#585): played video kept for a short rewind; from the keyframe, so the whole stretch can be jumped to
        val backMs = PlayerFocusBufferLogic.backBufferMs(tier(ctx))
        if (backMs > 0) b.setBackBuffer(backMs, true)
        return OnDemandLoadControl(b.build(), p[1] * 1000L, bytes, p[0] * 1000L, Runtime.getRuntime().maxMemory(), backMs * 1000L)   // T-379e: min buffer and heap for the byte limit raise
    }

    /** True if the app's Java memory is used by more than [limit] (background work then stops instead of crashing). */
    fun heapTight(limit: Double = 0.75): Boolean {
        val r = Runtime.getRuntime()
        return r.totalMemory() - r.freeMemory() > r.maxMemory() * limit
    }

    /** T-069b: counts [trim] calls; the home screen kept under a detail page checks the memory again on each one. */
    var trimTick by androidx.compose.runtime.mutableIntStateOf(0)
        private set

    /** On memory shortage: empty everything that can be reloaded. */
    fun trim(ctx: Context) {
        trimTick++
        runCatching { Coil.imageLoader(ctx).memoryCache?.clear() }
        runCatching { MetaRepo.trim() }
        runCatching { ProviderInfo.trim() }   // T-545: the index over the provider's series list (read again when needed)
        runCatching { Epg.trim(); EpgFull.trim(); CreditsRepo.trim() }
        runCatching { ScreenCaches.clear() }
        runCatching { SmartCatTitles.trim() }
        runCatching { SeriesMod.trim() }
        PlayerHandover.releaseKept("trim")   // T-342b (b4): the kept player is not worth memory on a shortage
        BillboardBake.clear()   // T-294: the baked billboard pictures (made again on the next title)
        ReadAhead.giveBack()   // T-719: the ring of the larger read-ahead; playback asks for the rest again
    }
}

/**
 * T-069: lists kept for the next visit of Live TV, the player's channel list and the category pages, and the index of movie
 * sources for Play (T-069c). Emptied when memory is low ([Mem.trim]) and whenever the playlist changes (MainActivity), so
 * they never keep the titles of a previous playlist alive. They are rebuilt on the next visit.
 * T-569: the genres and quality versions of Live TV and the language versions are not emptied here, only what belongs to an
 * earlier list: their screens show less until the next background pass is done, and the new result may already be there.
 */
object ScreenCaches {
    fun clear() {
        LiveListCache.clear()
        ChannelIndexes.clear()
        GuideCats.clear()
        PlayerOverlayLists.clear()
        CatFolderCache.v.clear()
        CatPreviewCache.v.clear()
        Sources.clearIndex()
        if (PlaylistStore.unfilteredChannels().isEmpty()) { LiveGenre.kept.clear(); LiveBundleLogic.kept.clear() }
        else { LiveGenre.kept.dropGone(); LiveBundleLogic.kept.dropGone() }
        LangVersions.dropOther()
        LazySeries.trim()
    }

    /** T-569: frees the genres and quality versions of lists that were not made from [all], the shown list. Background only. */
    fun dropOld(all: List<Item>) {
        LiveGenre.kept.dropOthers(all) { PlaylistStore.channels === all }
        LiveBundleLogic.kept.dropOthers(all) { PlaylistStore.channels === all }
    }
}

/**
 * Remembers the last crash (only the kind and the top stack lines, no message texts with addresses),
 * so it can be shown in the diagnostics area.
 */
object CrashLog {
    private const val PREFS = "ipvio_crash"
    private val once = InstallOnce()

    /** One handler per process: later calls (activity recreation) do nothing (T-317). */
    fun install(ctx: Context) {
        once.runOnce { installHandler(ctx) }
    }

    private fun installHandler(ctx: Context) {
        val app = ctx.applicationContext
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching {
                val frames = CrashFramesLogic.line(e.stackTrace)
                val kind = e.javaClass.simpleName + (if (e is OutOfMemoryError) " (Speicher voll)" else "")
                app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString("last", kind + (if (frames.isNotEmpty()) " · " + frames else ""))
                    .putLong("at", System.currentTimeMillis()).commit()
            }
            prev?.uncaughtException(t, e)
        }
    }

    fun last(ctx: Context): Pair<String, Long>? {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val s = sp.getString("last", null) ?: return null
        return s to sp.getLong("at", 0L)
    }
}
