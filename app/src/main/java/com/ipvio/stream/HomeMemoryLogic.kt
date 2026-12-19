package com.ipvio.stream

/**
 * T-307a: the numbers-only Diagnostics line "Memory after Home". It tells which holder (playlist window, TMDB slim index, image
 * cache, baked billboard pictures, live preview) uses how much memory once Home is shown on a weak device, so the later steps of
 * T-307 can be judged by numbers. No Android imports, so JVM tests cover it. The Android side is [HomeMemory].
 */
object HomeMemoryLogic {
    /** Wait after the first Home rows ([SpeedLog.milestone] "U1") before the numbers are read, so start work has settled. */
    const val DELAY_MS = 3_000L

    /** One reading; -1 means unknown. Sizes in bytes unless named otherwise. */
    data class Reading(
        val heapUsed: Long,
        val heapMax: Long,
        val nativeHeap: Long,
        val pss: Long,
        val windowTitles: Int,
        val slimEntries: Int,
        val imageCacheUsed: Long,
        val imageCacheMax: Long,
        val bakedPictures: Int,
        val bakedBytes: Long,
        val livePreview: Boolean
    )

    fun line(r: Reading): String =
        "Memory after Home: heap ${mb(r.heapUsed)} of ${mb(r.heapMax)}, native ${mb(r.nativeHeap)}, total PSS ${mb(r.pss)}, " +
            "window ${count(r.windowTitles)} titles, slim index ${count(r.slimEntries)} entries, " +
            "image cache ${mb(r.imageCacheUsed)} of ${mb(r.imageCacheMax)}, " +
            "baked pictures ${count(r.bakedPictures)} (${mb(r.bakedBytes)}), live preview ${if (r.livePreview) "on" else "off"}"

    private fun mb(bytes: Long): String = if (bytes < 0) "unknown" else "%,.1f MB".format(java.util.Locale.ROOT, bytes / 1048576.0)

    private fun count(n: Int): String = if (n < 0) "unknown" else "%,d".format(java.util.Locale.ROOT, n)
}
