package com.ipvio.stream

/**
 * T-400: how many cards stand in one row for the three card sizes (Small, Normal, Large). Pure, no Android imports.
 * Every table holds three different numbers, on a wide screen and on a phone held upright, so the sizes always look
 * clearly different. Before, the new home screen showed 8 posters for both Normal and Large, and upright the rounding
 * of [TouchLayoutLogic.columns] made Normal and Large landscape cards equally wide.
 */
object CardSizeLogic {
    const val SMALL = 0
    const val NORMAL = 1
    const val LARGE = 2

    /** Size of a user who never chose one: the new home screen keeps its 8 posters per row. */
    const val DEFAULT = NORMAL

    enum class Card(internal val wide: IntArray, internal val narrow: IntArray) {
        POSTER(intArrayOf(10, 8, 6), intArrayOf(4, 3, 2)),
        /** Landscape pictures and channel cards. */
        LAND(intArrayOf(8, 6, 5), intArrayOf(3, 2, 1)),
        /** Continue watching. */
        WIDE(intArrayOf(5, 4, 3), intArrayOf(3, 2, 1)),
        /** Favorites > Channels (card with logo and running show). */
        CHANNEL_DETAIL(intArrayOf(4, 3, 2), intArrayOf(1, 1, 1))
    }

    /** T-460: a channel card narrower than this (design pixels) has no room for its name beside the logo. */
    const val STACKED_BELOW = 230

    /** True = the name takes the whole width of the channel card, on two lines; [k] = dp per design pixel. */
    fun stacksChannelName(cardDp: Float, k: Float): Boolean = cardDp < STACKED_BELOW * k

    /** Cards per row; [narrow] = phone held upright. */
    fun perRow(card: Card, size: Int, narrow: Boolean): Int = (if (narrow) card.narrow else card.wide)[size.coerceIn(SMALL, LARGE)]
}
