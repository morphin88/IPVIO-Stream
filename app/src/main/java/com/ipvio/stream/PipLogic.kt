package com.ipvio.stream

/** T-706 (#617): when Android's picture-in-picture may be used, and the shape of the window. Pure logic. */
object PipLogic {
    /** What the full player shows. [restricted] = Kids profile, adult or private content: never on the home screen. */
    class Candidate(val playing: Boolean, val width: Int, val height: Int, val restricted: Boolean)

    fun mayEnter(supported: Boolean, c: Candidate?): Boolean = supported && c != null && c.playing && !c.restricted

    /**
     * Whether the title that plays must stay off the home screen. [known] = its entry, null when it was not found: then the answer
     * is yes. [isPrivate] = in a private category.
     */
    fun restricted(kids: Boolean, known: Item?, isPrivate: Boolean): Boolean =
        kids || isPrivate || known == null || ParentalLogic.isAdult(known)

    /** Width and height for the window; Android refuses shapes beyond 2.39 : 1. An unknown size gives 16 : 9. */
    fun aspect(width: Int, height: Int): Pair<Int, Int> = when {
        width <= 0 || height <= 0 -> 16 to 9
        width * 100L > height * 239L -> 239 to 100
        height * 100L > width * 239L -> 100 to 239
        else -> width to height
    }
}
