package com.ipvio.stream

/**
 * T-103: rules of the big preview on the home screen (billboard). Pure logic, no Android imports, covered by JVM tests.
 */
object BillboardLogic {
    /** The home trailer plays only while its picture is fully there and the home screen is not hidden under a page. */
    fun trailerOn(setting: Boolean, full: Boolean, stopped: Boolean, hidden: Boolean): Boolean = setting && full && !stopped && !hidden

    /** T-643: the setting the big preview reads: the home switch, or a trailer asked for on the focused title ("Trailer" in the card menu). */
    fun trailerSetting(home: Boolean, askedId: String?, focusedId: String?): Boolean = home || (askedId != null && askedId == focusedId)

    /** T-643: a trailer asked for starts at once; the home trailer after the usual delay. */
    fun trailerDelayMs(asked: Boolean): Long = if (asked) 0L else TrailerLogic.PREVIEW_DELAY_MS

    /**
     * T-220: reading shade of the banner (position across the width, 0 = left edge, and the opacity of the theme background there).
     * Darkest behind title, meta line and description at the left, gone before the right edge, so that part of the picture stays
     * free. Text stayed hard to read on bright pictures with the fade from the bottom alone (maintainer, 10 Dec 2026).
     */
    val READ_SHADE: List<Pair<Float, Float>> = listOf(0f to 0.90f, 0.25f to 0.82f, 0.45f to 0.66f, 0.62f to 0.55f, 0.75f to 0.25f, 0.88f to 0f)

    /**
     * T-294: the fade from the bottom into the theme background (position from the top, opacity of the theme background there).
     * Cinema view (T-107): only a soft shade at the bottom; classic view: the picture is free above (T-115). An opacity of 0 is
     * meant as `Color.Transparent` (black without opacity), not as the background without opacity: the gradient mixes them differently.
     * Before T-294 these stops were written in `BillboardBackdrop`; the values are the same.
     */
    val FADE_CINEMA: List<Pair<Float, Float>> = listOf(0f to 0f, 0.45f to 0f, 0.62f to 0.6f, 1f to 0.85f)
    val FADE_CLASSIC: List<Pair<Float, Float>> = listOf(0f to 0f, 0.38f to 0f, 0.58f to 0.82f, 0.78f to 1f)

    fun verticalFade(cinema: Boolean): List<Pair<Float, Float>> = if (cinema) FADE_CINEMA else FADE_CLASSIC
    /**
     * Title size in design points by title length. Before: 84 / 66 / 54, which the maintainer found too big (1 Dec 2026).
     * The title stays on one line (long titles get smaller).
     */
    fun titleSp(length: Int): Int = when {
        length <= 24 -> 64
        length <= 34 -> 52
        else -> 42
    }

    /** Line height for [titleSp]: a little above the size, so a single line does not jump when the size changes. */
    fun titleLineSp(size: Int): Int = size + 8

    /** Lines of the description under the title (before: 2). */
    const val DESC_LINES = 3

    /** Characters of the description before it is shortened (before: 170). */
    const val DESC_CHARS = 240

    /**
     * Rows (LazyColumn keys) during which the big preview is not shown: the slideshow at the top, the quick tiles and hints.
     * T-104: the Live TV row ("chnow") shows the preview too (channel info and a muted channel preview). Before T-103 also "Continue watching", "My list" and
     * "Recently watched" were left out; now the preview stays while the focus is in any movie or series row.
     */
    val HIDDEN_ROWS: Set<String> = setOf("hero", "top", "tiles", "hero1", "hero2", "top1", "top2", "hint1", "hint2", "hero14", "hero15", "top14", "top15", "hint14", "hint15")

    fun showsFor(rowKey: String?): Boolean = rowKey !in HIDDEN_ROWS

    /** T-104: rest on a live card this long before the channel plays muted in the big preview. */
    const val LIVE_PREVIEW_DELAY_MS = 1_500L

    /** T-104: largest picture of the live preview (it is a preview: less data and decoding work than the full player). */
    const val LIVE_PREVIEW_MAX_W = 1280
    const val LIVE_PREVIEW_MAX_H = 720
    const val LIVE_PREVIEW_MAX_BITRATE = 4_000_000

    /** T-104: share of a show that has run at [nowSec] (0..1); 0 when the times are unknown. */
    fun progress(nowSec: Long, start: Long, end: Long): Float =
        if (end <= start) 0f else ((nowSec - start).toFloat() / (end - start)).coerceIn(0f, 1f)

    // ───────── T-106: "Classic" home screen (Settings > View): the preview as before T-103 / T-104 ─────────

    /** Rows without preview in the classic home screen (the list before T-103). */
    val CLASSIC_HIDDEN_ROWS: Set<String> = setOf(
        "hero", "top", "tiles", "resume", "chnow", "hero1", "hero2", "top1", "top2", "res1", "res2", "wl1", "wl2", "hr1", "hr2", "hint1", "hint2", "hero14", "hero15", "top14", "top15", "res14", "res15", "wl14", "wl15", "hr14", "hr15", "hint14", "hint15"
    )

    fun showsFor(rowKey: String?, classic: Boolean): Boolean = if (classic) rowKey !in CLASSIC_HIDDEN_ROWS else showsFor(rowKey)

    /** Title size before T-103 (84 / 66 / 54). */
    fun titleSp(length: Int, classic: Boolean): Int =
        if (!classic) titleSp(length) else if (length <= 24) 84 else if (length <= 34) 66 else 54

    fun titleLineSp(size: Int, classic: Boolean): Int = if (classic) 84 else titleLineSp(size)

    fun descLines(classic: Boolean): Int = if (classic) 2 else DESC_LINES
    fun descChars(classic: Boolean): Int = if (classic) 170 else DESC_CHARS

    /** Live channels mark the preview (channel info, muted preview, still pictures) only in the new home screen. */
    fun liveInPreview(classic: Boolean): Boolean = !classic

    // ───────── T-107: first view of the new home screen and the calm trailer ─────────

    /**
     * Order of the home blocks. The new home screen has no quick tiles (Live TV, Movies, Series, Favorites ...; the sidebar does
     * that): "tiles" is dropped, and the Live TV row ("chnow") takes its place directly under the big picture (reference picture).
     * Every other block keeps its place. Classic is returned unchanged, and so is the order when the tile row is switched on ([tilesOn], T-163).
     */
    fun homeOrder(order: List<String>, classic: Boolean, tilesOn: Boolean = false): List<String> {
        // T-163: with the tile row switched on (Settings > Customize home) the new home keeps the order as chosen
        if (classic || tilesOn) return order
        val t = order.indexOf("tiles")
        val c = order.indexOf("chnow")
        val moved = if (t >= 0 && c > t) order.toMutableList().also { it[t] = "chnow"; it[c] = "tiles" } else order
        return moved.filter { it != "tiles" }
    }

    /** Height of the big picture on the home start page, in design points: the screen minus the Live TV row (title and cards). */
    fun heroHeightDp(screenDp: Int, classic: Boolean, default: Int): Int =
        if (classic) default else (screenDp - LIVE_ROW_DP).coerceIn(default, MAX_HERO_DP)

    /** Where the top edge of the selected row sits (share of the screen height): the cinema view keeps the rows low, with a gap below. */
    fun rowPivot(classic: Boolean): Float = if (classic) 0.5f else CINEMA_PIVOT
    const val CINEMA_PIVOT = 0.66f

    const val LIVE_ROW_DP = 230
    const val MAX_HERO_DP = 640

    /** Calm trailer: no key for this long while the trailer is on the screen, then everything but the two buttons fades out. */
    const val CALM_IDLE_MS = 3_000L
    const val CALM_FADE_MS = 700
    const val CALM_WAKE_MS = 250

    /** Buttons of the calm trailer. */
    const val CALM_PLAY = 0
    const val CALM_STOP = 1

    /** Left / Right move between the two buttons; the result always stays 0 or 1. */
    fun calmMove(sel: Int, dx: Int): Int = (sel + dx).coerceIn(CALM_PLAY, CALM_STOP)

    /** Calm only while the trailer is really on the screen, the preview is shown and the home screen is not hidden under a page. */
    fun calmWanted(trailerVisible: Boolean, previewShown: Boolean, hidden: Boolean, touch: Boolean = false, undo: Boolean = false): Boolean =
        // T-633: not while "Undo" is offered: the button would fade out while its time runs, and the first key would only wake the screen
        trailerVisible && previewShown && !hidden && !undo && !touch   // T-224d (D5): never on touch, a fading home screen has no key to wake it
}
