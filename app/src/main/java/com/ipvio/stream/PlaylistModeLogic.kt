package com.ipvio.stream

/**
 * T-371 (issue #440): the content types of one playlist (Live TV, Movies, Series) as three independent switches. Pure logic, no
 * Android imports, testable on the JVM.
 *
 * Two forms of the same setting:
 * - the type mask [LIVE] | [MOVIES] | [SERIES] (stored as `t_<hash>` in `ipvio_plmode`);
 * - the mode code used by the screens and [SectionSourceLogic]: 0 = all, 1 = Live TV only, 2 = movies and series only (the
 *   three values that existed before, so nothing changes for stored playlists), 3 = Live TV + movies, 4 = Live TV + series,
 *   5 = movies only, 6 = series only.
 * The old key `m_<hash>` keeps the nearest of 0..2, so an older app version still reads a harmless value.
 */
object PlaylistModeLogic {
    const val LIVE = 1
    const val MOVIES = 2
    const val SERIES = 4
    const val ALL = LIVE or MOVIES or SERIES

    /** Mode code of each mask 0..7 (mask 0 is not allowed and falls back to 0 = all). */
    private val CODE_OF_MASK = intArrayOf(0, 1, 5, 3, 6, 4, 2, 0)

    /** Mask of each mode code 0..6. */
    private val MASK_OF_CODE = intArrayOf(ALL, LIVE, MOVIES or SERIES, LIVE or MOVIES, LIVE or SERIES, MOVIES, SERIES)

    const val MAX_CODE = 6

    fun maskOf(code: Int): Int = MASK_OF_CODE[code.coerceIn(0, MAX_CODE)]

    fun codeOf(mask: Int): Int = CODE_OF_MASK[if (mask in 1..ALL) mask else ALL]

    /** The value written to the old key `m_<hash>`: a code of 0..2, the nearest one for the new combinations. */
    fun legacyCode(mask: Int): Int = when (if (mask in 1..ALL) mask else ALL) {
        ALL, LIVE or MOVIES, LIVE or SERIES -> 0
        LIVE -> 1
        else -> 2   // movies and series, movies only, series only
    }

    /** Does [mask] let entries of this kind through? */
    fun allows(mask: Int, kind: Kind): Boolean = when (kind) {
        Kind.LIVE -> mask and LIVE != 0
        Kind.MOVIE -> mask and MOVIES != 0
        Kind.SERIES -> mask and SERIES != 0
    }

    /** Switch one type on or off; the last type cannot be switched off (the mask is returned unchanged). */
    fun toggle(mask: Int, bit: Int): Int {
        val next = mask xor bit
        return if (next and ALL == 0) mask else next
    }

    /**
     * The pseudo codes that carry the mask in the hidden set. The three values that existed before give exactly the
     * codes they gave before (none, `~vod`, `~live`), so stored caches and databases stay valid.
     */
    fun pseudoCodes(mask: Int): Set<String> {
        val m = if (mask in 1..ALL) mask else ALL
        val out = LinkedHashSet<String>()
        if (m and LIVE == 0) out.add(LangTagLogic.NO_LIVE)
        val movies = m and MOVIES != 0
        val series = m and SERIES != 0
        if (!movies && !series) out.add(LangTagLogic.NO_VOD)
        else if (!movies) out.add(LangTagLogic.NO_MOVIE)
        else if (!series) out.add(LangTagLogic.NO_SERIES)
        return out
    }

    /** Parts of a combination in display order (German keys of the dictionaries), for the summary line. */
    fun partKeys(mask: Int): List<String> = buildList {
        if (mask and LIVE != 0) add("Live TV")
        if (mask and MOVIES != 0) add("Filme")
        if (mask and SERIES != 0) add("Serien")
    }

    /** Phone page: the types ticked on the page (`t` fields: "live", "movies", "series"); null = no such field (older page). */
    fun maskFromFields(values: List<String>): Int? {
        if (values.isEmpty()) return null
        var m = 0
        for (v in values) m = m or when (v.trim().lowercase()) { "live" -> LIVE; "movies" -> MOVIES; "series" -> SERIES; else -> 0 }
        return if (m == 0) null else m
    }
}
