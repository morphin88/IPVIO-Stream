package com.ipvio.stream

/** The stack lines kept of a crash for Diagnostics (class, method and line number only, no message texts). */
object CrashFramesLogic {
    const val APP_FRAMES = 4
    const val OTHER_FRAMES = 3

    /** File name R8 writes in an optimized build: this prefix and a long id of the mapping file. */
    private const val MAP_PREFIX = "r8-map-id-"
    private const val MAP_DIGITS = 8

    /**
     * The app's own frames. T-470: a crash inside a library (drawing, layout, focus) has none; then its top frames are kept,
     * otherwise Diagnostics shows only the kind of the error and nothing about the place.
     *
     * T-490: every frame is named by its short class, method and line, because an optimized build replaces the file name by the
     * id of its mapping file. That id stands once, shortened, at the end.
     */
    fun line(trace: Array<StackTraceElement>): String {
        val own = trace.filter { it.className.startsWith("com.ipvio") }.take(APP_FRAMES)
        val frames = own.ifEmpty { trace.take(OTHER_FRAMES) }
        val places = frames.joinToString(" < ") { it.className.substringAfterLast('.') + "." + it.methodName + ":" + it.lineNumber }
        val map = frames.firstNotNullOfOrNull { f -> f.fileName?.takeIf { it.startsWith(MAP_PREFIX) } }
        return if (map == null) places else places + " · r8 " + map.removePrefix(MAP_PREFIX).take(MAP_DIGITS)
    }
}
