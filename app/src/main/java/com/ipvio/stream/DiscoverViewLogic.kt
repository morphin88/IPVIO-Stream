package com.ipvio.stream

/**
 * T-405: rules of the Discover results, pure part (no Android imports). The first card of the list is the title shown
 * large; the row below holds the others, so no title is on the screen twice.
 */
object DiscoverViewLogic {
    const val ROW_TITLE = "Passende Titel"
    const val PROFILE_KEY = "Discover-Profil"
    const val SETTINGS_KEY = "Discover-Einstellungen"
    const val NO_TRAILER = "Für diesen Titel gibt es keinen Trailer"

    /** Every text of this step: each needs a row in `DictT405.kt` (test). */
    val TEXTS = listOf(ROW_TITLE, PROFILE_KEY, SETTINGS_KEY, NO_TRAILER)

    /** The posters under the actions: every card but the one shown large. */
    fun <T> row(cards: List<T>): List<T> = cards.drop(1)

    /**
     * A poster of the row was chosen: it is shown large and the title shown before takes its place, so the cursor stays
     * where it is.
     */
    fun <T> pick(cards: List<T>, rowIndex: Int): List<T> {
        val at = rowIndex + 1
        if (rowIndex < 0 || at >= cards.size) return cards
        val out = cards.toMutableList()
        out[0] = cards[at]
        out[at] = cards[0]
        return out
    }

    /** What is known about the trailer of one title. [final] = TMDB has answered; false = ask again later. */
    data class Trailer(val key: String?, val lang: String?, val final: Boolean)

    enum class Press { PLAY, TELL_NONE, WAIT }

    /** OK on "Trailer". While the answer for the shown title is open, nothing happens (never the previous title's trailer). */
    fun press(current: Trailer?): Press = when {
        current == null -> Press.WAIT
        current.key == null -> Press.TELL_NONE
        else -> Press.PLAY
    }

    /** The button is drawn muted without a trailer; while the answer is open it keeps the look of the last known one. */
    fun dimmed(current: Trailer?, last: Trailer?): Boolean = (current ?: last)?.key == null

    /** True when the title still has to be asked. */
    fun needsLookup(known: Trailer?): Boolean = known == null || !known.final

    /**
     * Whether new results move the cursor to "Play": only when the results were not on screen when the request started.
     * On the results ("More like this", a wider choice) the cursor stays on the pressed button.
     */
    fun movesToPlay(from: DiscoverScreenLogic.Stage): Boolean = from != DiscoverScreenLogic.Stage.RESULTS

    /** The button that widens the choice disappears under the cursor: the cursor goes to its neighbour. */
    fun leftWithoutCursor(shown: Boolean, hadFocus: Boolean): Boolean = !shown && hadFocus
}
