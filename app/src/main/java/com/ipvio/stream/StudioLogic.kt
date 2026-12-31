package com.ipvio.stream

/**
 * T-388: rules of the Appearance studio (settings pages View, Design and colour, Menu, Customize home): the settings sit in a slim
 * rail, the real app is drawn smaller next to it, so nothing that changes is covered. Pure, no Android imports, covered by JVM tests.
 * Which setting is on which page and why: `docs/redesign/APPEARANCE.md`.
 */
object StudioLogic {
    /** Page numbers = position in the settings overview; unchanged since before T-388. */
    const val VIEW = 2
    const val DESIGN = 3
    const val MENU = 4
    const val HOME = 17
    /** Settings of the simple mode (T-389). Not in [PAGES]: it is no page of Appearance and may ask for the PIN first ([BoomerPage]). */
    const val BOOMER = 16
    /** T-404: "Customize Sports Hub". Not a tile of the settings overview: it is opened in the hub, on the Sports Hub page or by the search. */
    const val SPORT_HUB = 100
    val PAGES: Set<Int> = setOf(VIEW, DESIGN, MENU, HOME)

    fun isStudio(page: Int): Boolean = page in PAGES

    /** Screen of the app the preview shows. */
    enum class Screen { HOME, BROWSE, CATEGORIES, SPORT, SERIES }

    /** State the preview shows on top: one highlighted card, the big preview, the open menu. */
    enum class Demo { NONE, CARD, BIG, MENU }

    /**
     * Place in the app where a setting is seen. [keys] = blocks of the home screen, the first one that is there comes into view
     * (empty = top of the page). [mark] = frame that block, because the row in the rail is about exactly this block.
     */
    data class Spot(val screen: Screen, val keys: List<String> = emptyList(), val demo: Demo = Demo.NONE, val mark: Boolean = false, val menuId: Int = -1)

    val TOP = Spot(Screen.HOME)
    val BIG = Spot(Screen.HOME, demo = Demo.BIG)
    private val CARD_ROWS = listOf("newm", "topm", "news", "tops", "because", "wl", "trend", "hist")
    val CARDS = Spot(Screen.HOME, CARD_ROWS)
    /** One card shows its preview. Only the grid and the categories open cards, so with the cinema view the categories are shown. */
    fun cardFocus(cinema: Boolean) = Spot(if (cinema) Screen.CATEGORIES else Screen.BROWSE, demo = Demo.CARD)
    val BROWSE = Spot(Screen.BROWSE)
    val CATEGORIES = Spot(Screen.CATEGORIES)
    /** T-723: the page of one series of the playlist. */
    val SERIES = Spot(Screen.SERIES)

    /** T-723: a series that shows the layouts well: the first one with several seasons that are already known, else the first one. */
    fun <T> sample(all: Sequence<T>, seasons: (T) -> Int): T? {
        var first: T? = null
        for (x in all.take(SAMPLE_MAX)) { if (seasons(x) in 2..12) return x; if (first == null) first = x }
        return first
    }
    private const val SAMPLE_MAX = 5_000
    fun menu(id: Int = -1) = Spot(Screen.HOME, demo = Demo.MENU, menuId = id)
    fun block(id: String) = Spot(Screen.HOME, listOf(id), mark = true)

    /** What a page shows before a row has been chosen. */
    fun start(page: Int): Spot = when (page) { VIEW -> BROWSE; MENU -> menu(); SPORT_HUB -> sport(""); else -> TOP }

    /** T-404: a tab, a part of the overview or the start tab of the Sports Hub ([SportHubLogic.tabKey], [SportHubLogic.sectionKey]). */
    fun sport(key: String): Spot = Spot(Screen.SPORT, if (key.isEmpty()) emptyList() else listOf(key))

    /** Does the home list item [key] belong to the block [block]? Genre blocks are several items ("sg:Drama"). */
    fun isBlock(key: Any?, block: String): Boolean = key is String && (key == block || (block == "sg" || block == "mg" || block == "coll") && key.startsWith("$block:"))

    /** Where the small app sits in the window. All values in the unit of the window size; [scale] applies to both directions. */
    data class Frame(val x: Float, val y: Float, val scale: Float, val rail: Float)

    /** Width of the rail, distance of the preview to the edges and the room kept below it for the explanation, in app dp. */
    const val RAIL_DP = 380f
    const val MARGIN_DP = 24f
    const val CAPTION_DP = 150f
    private const val RAIL_MAX_SHARE = 0.44f

    /** [dp] = size of one app dp in the unit of [w] and [h]; [rtl] mirrors the picture (rail on the left). */
    fun frame(w: Float, h: Float, dp: Float, rtl: Boolean): Frame {
        val rail = minOf(RAIL_DP * dp, w * RAIL_MAX_SHARE)
        val m = MARGIN_DP * dp
        val freeW = w - rail - 2 * m
        val freeH = h - m - CAPTION_DP * dp
        val s = minOf(freeW / w, freeH / h).coerceIn(0.2f, 1f)
        val x = m + (freeW - w * s) / 2
        return Frame(if (rtl) rail + x else x, m, s, rail)
    }

    /** Left and Right on a value: the neighbour, never past the ends. */
    fun step(index: Int, count: Int, delta: Int): Int = if (count <= 0) 0 else (index + delta).coerceIn(0, count - 1)

    /**
     * The blocks in the order the home screen really shows them, hidden ones included. The new home without the tile row puts
     * "Live TV" where the tiles are stored ([BillboardLogic.homeOrder]); before T-388 the editor showed the stored order instead.
     */
    fun shownOrder(order: List<String>, classic: Boolean, tilesOn: Boolean): List<String> {
        val visible = BillboardLogic.homeOrder(order, classic, tilesOn)
        if ("tiles" in visible || "tiles" !in order) return visible
        val at = visible.indexOf("chnow")
        return visible.toMutableList().also { it.add(at + 1, "tiles") }
    }

    /** The order to store so that the home screen shows [shown]: the reverse of [shownOrder]. */
    fun storedOrder(shown: List<String>, classic: Boolean, tilesOn: Boolean): List<String> {
        if (classic || tilesOn) return shown
        val rest = shown.filter { it != "tiles" }
        val at = rest.indexOf("chnow")
        if (at < 0 || "tiles" !in shown) return shown
        // Stored with the tiles in the place of "Live TV" and "Live TV" right behind: the home screen swaps the two again
        return rest.toMutableList().also { it.add(at, "tiles") }
    }

    /** Moves [id] by [delta] in the shown order; a hidden tile row next to it is skipped, so one press always moves one visible place. */
    fun moveShown(shown: List<String>, id: String, delta: Int, fixedFirst: Boolean, skip: (String) -> Boolean = { false }): List<String> {
        val i = shown.indexOf(id)
        if (i < 0 || delta == 0) return shown
        var j = i + delta
        while (j in shown.indices && skip(shown[j])) j += delta
        val min = if (fixedFirst) 1 else 0
        if (i < min || j < min || j > shown.lastIndex) return shown
        return shown.toMutableList().also { it.removeAt(i); it.add(j, id) }
    }
}

/**
 * T-388: undo of the studio. Holds the state before each change. Several changes of the same setting in a row ([id]) are one step,
 * so holding Right on a value is undone with one press.
 */
data class UndoHistory<T>(private val steps: List<Pair<String, T>> = emptyList()) {
    val empty: Boolean get() = steps.isEmpty()

    fun before(id: String, state: T): UndoHistory<T> =
        if (steps.lastOrNull()?.first == id) this else UndoHistory((steps + (id to state)).takeLast(MAX))

    /** The state to go back to (null = nothing left) and the remaining history. Steps that changed nothing in the end are skipped. */
    fun undo(current: T): Pair<T?, UndoHistory<T>> {
        val left = steps.dropLastWhile { it.second == current }
        return left.lastOrNull()?.second to UndoHistory(left.dropLast(1))
    }

    private companion object { const val MAX = 30 }
}
