package com.ipvio.stream

/** T-603: small rules of the game page, the league page and the Live tab. No Android imports (`SportGamePageLogicTest`). */
object SportGamePageLogic {
    /**
     * Is a game page on screen? [pages] = the pages open in the hub from the bottom up, each with the key of its game when it is a game
     * page, else null. A page that is not in the list stands next to the game list (tablet) and is hidden by any page.
     */
    fun onScreen(pages: List<String?>, game: String): Boolean {
        val at = pages.lastIndexOf(game)
        return if (at < 0) pages.isEmpty() else at == pages.lastIndex
    }

    /** May the page of [game] ask the service again now? [visible] = the app is seen. */
    fun reloadNow(pages: List<String?>, game: String, visible: Boolean): Boolean = visible && onScreen(pages, game)

    /** Are the details to be asked for? [asked] = the state of the game at the last answer (null = none yet). A running game always. */
    fun load(asked: Int?, state: Int): Boolean = state == 1 || asked != state

    /**
     * The game that takes the cursor when the focused [cursor] leaves the list: the next one of [before] that is still in [now],
     * else the last one before it. Null = nothing to do (no cursor in the list, or its game is still there, or nothing is left).
     */
    fun heir(before: List<String>, now: List<String>, cursor: String?): String? {
        if (cursor == null) return null
        val at = before.indexOf(cursor)
        if (at < 0) return null
        val left = now.toHashSet()
        if (cursor in left) return null
        for (i in at + 1 until before.size) if (before[i] in left) return before[i]
        for (i in at - 1 downTo 0) if (before[i] in left) return before[i]
        return null
    }
}
