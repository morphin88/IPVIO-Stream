package com.ipvio.stream

/** T-124: timing of the in-app toast (no Android imports, so a JVM test can cover it). */
object AppToastLogic {
    /** Same as the old system toast: about 2 s short, 3.5 s long. */
    const val SHORT_MS = 2000L
    const val LONG_MS = 3500L

    fun durationMs(long: Boolean): Long = if (long) LONG_MS else SHORT_MS

    /** One line in a pill: line breaks become spaces, very long text is cut. */
    fun clean(text: CharSequence, max: Int = 160): String {
        val t = text.toString().replace('\n', ' ').trim()
        return if (t.length <= max) t else t.take(max - 1).trimEnd() + "…"
    }
}
