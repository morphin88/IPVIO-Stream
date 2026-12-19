package com.ipvio.stream

import android.content.Context
import android.os.Debug
import android.os.Handler
import android.os.Looper
import coil.Coil

/**
 * T-307a: writes the Diagnostics line "Memory after Home" once per process, [HomeMemoryLogic.DELAY_MS] after the first Home
 * rows. The reading runs on a low-priority thread. Lines only; nothing is stored and no behaviour changes. Rules: [HomeMemoryLogic].
 */
object HomeMemory {
    @Volatile private var done = false

    fun noteOnce(c: Context) {
        if (done) return
        done = true
        val app = c.applicationContext
        Handler(Looper.getMainLooper()).postDelayed({
            Thread({
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND)
                runCatching { Diag.note(HomeMemoryLogic.line(read(app))) }
            }, "home-memory").start()
        }, HomeMemoryLogic.DELAY_MS)
    }

    private fun read(c: Context): HomeMemoryLogic.Reading {
        val rt = Runtime.getRuntime()
        val pss = runCatching { Debug.MemoryInfo().also { Debug.getMemoryInfo(it) }.totalPss.toLong() * 1024L }.getOrDefault(-1L)
        val cache = runCatching { Coil.imageLoader(c).memoryCache }.getOrNull()
        return HomeMemoryLogic.Reading(
            heapUsed = rt.totalMemory() - rt.freeMemory(),
            heapMax = rt.maxMemory(),
            nativeHeap = runCatching { Debug.getNativeHeapAllocatedSize() }.getOrDefault(-1L),
            pss = pss,
            windowTitles = runCatching { PlaylistStore.unfilteredChannels().size }.getOrDefault(-1),
            slimEntries = runCatching { MetaRepo.slimCount() }.getOrDefault(-1),
            imageCacheUsed = cache?.size?.toLong() ?: -1L,
            imageCacheMax = cache?.maxSize?.toLong() ?: -1L,
            bakedPictures = BillboardBake.count(),
            bakedBytes = BillboardBake.bytes(),
            livePreview = PlaybackPrefs.homePreview
        )
    }
}
