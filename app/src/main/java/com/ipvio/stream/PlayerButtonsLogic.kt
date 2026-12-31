package com.ipvio.stream

/**
 * T-062: which buttons the Live TV player shows, and in which order (pure logic, no Android).
 *
 * The rewind and fast-forward buttons and "Settings" are fixed and not part of this list. Everything here can be
 * hidden or moved in Settings > Live TV. "Score overlay" is off until the user adds it (T-420). Whether a shown button is also available (needs an archive, a buffer,
 * several qualities ...) is decided by the player when it draws the row.
 */
object PlayerButtonsLogic {
    const val BACKLIVE = "backlive"
    const val REC = "rec"
    const val FROMSTART = "fromstart"
    const val ARCHIVE = "archive"
    const val FAV = "fav"
    const val TRACKS = "tracks"
    const val QUALITY = "quality"
    const val SCORE = "score"
    const val ASPECT = "aspect"
    const val SECOND = "second"
    const val EXTERNAL = "external"

    /** Every button that can be shown or hidden, in the order used by the settings page. */
    val ALL = listOf(BACKLIVE, REC, FROMSTART, ARCHIVE, FAV, TRACKS, QUALITY, SCORE, ASPECT, SECOND, EXTERNAL)

    /**
     * Shown by default. Aspect ratio, second picture and "Open externally" are in the player menu ("Settings"), the score
     * overlay is only there for who adds it.
     */
    val DEFAULT = listOf(BACKLIVE, REC, FROMSTART, ARCHIVE, FAV, TRACKS, QUALITY)

    /** T-725: after rewinding through the archive the way back is always there, also when "Back to live" is switched off. */
    fun withLive(shown: List<String>, rewound: Boolean): List<String> = if (rewound && BACKLIVE !in shown) listOf(BACKLIVE) + shown else shown

    /** Stored text to list. null = never changed = default. Unknown ids and repeats are dropped; an empty text means none. */
    fun decode(stored: String?): List<String> {
        if (stored == null) return DEFAULT
        return stored.split(',').map { it.trim() }.filter { it in ALL }.distinct()
    }

    /**
     * T-420: the choice from the new key [stored]; without one, the choice made before under [former] without the score
     * overlay, which now is off until added. null and null = never changed = default.
     */
    fun resolve(stored: String?, former: String?): List<String> =
        if (stored != null || former == null) decode(stored) else decode(former) - SCORE

    fun encode(list: List<String>): String = list.filter { it in ALL }.distinct().joinToString(",")

    /** Shows a hidden button (at the end) or hides a shown one. */
    fun toggle(list: List<String>, id: String): List<String> =
        if (id !in ALL) list else if (id in list) list - id else list + id

    /** Puts a shown button at [index] (0 = first); other buttons keep their order. A hidden button is not changed. */
    fun move(list: List<String>, id: String, index: Int): List<String> {
        if (id !in list) return list
        val rest = list - id
        return rest.take(index.coerceIn(0, rest.size)) + id + rest.drop(index.coerceIn(0, rest.size))
    }

    /** True when the player shows the button [id] now: some need an archive, several qualities or a stream that can be recorded. */
    fun offered(id: String, canRec: Boolean, archive: Boolean, qualities: Boolean): Boolean = when (id) {
        REC -> canRec
        FROMSTART, ARCHIVE -> archive
        QUALITY -> qualities
        else -> true
    }

    // T-714: where the row of keys stands
    const val START = 0
    const val CENTER = 1
    const val END = 2

    /** A stored value outside the three places counts as [START], as before T-714. */
    fun side(stored: Int): Int = if (stored in START..END) stored else START

    /** Direction in which the row moves by its inner margin, so that the outermost key stands exactly on the margin of the picture. */
    fun shift(side: Int): Int = side(side) - 1
}
