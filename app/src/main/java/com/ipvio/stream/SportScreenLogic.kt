package com.ipvio.stream

/** T-594: small rules of the Sports Hub screens. No Android imports (`SportScreenLogicTest`). */
object SportScreenLogic {
    /** Did a channel deliver a guide that can hold finished games? Without one (offline, guide not loaded) an archive search says nothing. */
    fun hasPast(shows: List<EpgEntry>, now: Long): Boolean = shows.any { it.end <= now }
}

/**
 * The search texts of the channel window ("Assign channel") together with the channel list they were built for. A playlist refresh can
 * replace the list while the window is open; the texts of the old list must never be used with the new one (a longer list read past
 * their end, which ended the app).
 */
class SportPickTexts<T>(private val ordered: List<T>, text: (T) -> String) {
    private val texts = ordered.map(text)

    /** The texts, or null when [list] is another list than the one they were built for. */
    fun of(list: List<T>): List<String>? = texts.takeIf { list === ordered }
}
