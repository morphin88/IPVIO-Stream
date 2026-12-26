package com.ipvio.stream

/** T-399: sizes of a channel row and what stands in it. Plain Kotlin, so JVM tests cover it. */
object ChannelRowLogic {
    /** The row size of everyone who never chose one: small (stored key `channel_row_size`, 0 = small, 1 = normal, 2 = large). */
    const val DEFAULT_SIZE = 0

    /**
     * One row size. The height is fixed; [nextLine] adds a third line with the following show. The channel name has a line of
     * its own in every size, so marks, icons and the time never take room from it.
     */
    data class Dims(val height: Int, val logo: Int, val title: Int, val epg: Int, val nextLine: Boolean, val icon: Int)

    private val DIMS = listOf(
        Dims(height = 56, logo = 52, title = 16, epg = 13, nextLine = false, icon = 14),
        Dims(height = 72, logo = 62, title = 17, epg = 14, nextLine = true, icon = 15),
        Dims(height = 88, logo = 72, title = 18, epg = 16, nextLine = true, icon = 17)
    )

    fun dims(size: Int): Dims = DIMS[size.coerceIn(0, DIMS.lastIndex)]

    /**
     * Time behind the running show: "20:15–21:00". A clock with a day period ("8:15 PM") is twice as wide, then only the start
     * stands there, so the title of the show keeps its room.
     */
    fun time(start: String, end: String): String =
        if ((start + end).all { it.isDigit() || it == ':' || it == '.' }) "$start–$end" else start

    /** The one-line row shows only the resolution of a quality mark ("FHD · 50 fps" -> "FHD"). */
    fun shortQuality(quality: String): String = quality.substringBefore(" · ")
}
