package com.ipvio.stream

/**
 * T-491: buttons that stand together (a window, a banner, a row of actions) must show at once where the cursor is (pure, no Android
 * imports). Only the button with the cursor looks filled and strong; the main button steps back while another element of its group
 * has the cursor, and the button with the cursor also gets a ring with a gap.
 */
object KeyGroupLogic {
    /** The main button gives up its filled look: the cursor is in its group, but not on it. Without a cursor (touch) it stays filled. */
    fun stepsBack(main: Boolean, focused: Boolean, groupHasCursor: Boolean): Boolean = main && !focused && groupHasCursor

    /**
     * H11 (T-500), the main key of the player (Play / Pause): on a remote it is filled only with the cursor on it, wherever else
     * the cursor is (another key, the timeline, the skip button). On touch it follows its group ([stepsBack]).
     */
    fun playerStepsBack(main: Boolean, focused: Boolean, touch: Boolean, groupStepsBack: Boolean): Boolean =
        main && !focused && (!touch || groupStepsBack)

    /** Ring with a gap around the focused button. Inside a group every button has it, outside only the main button (as before). */
    fun ring(focused: Boolean, main: Boolean, inGroup: Boolean): Boolean = focused && (main || inGroup)

    /** The thin outline of the "Outline only" look. Not together with the ring: two white lines around one button read as noise. */
    fun outline(focused: Boolean, main: Boolean, inGroup: Boolean): Boolean = focused && !main && !inGroup

    /**
     * Red text and edge of a button that removes something: at rest, and on the white focus fill, so it stays recognisable with the
     * cursor on it. On the other focus fills the text is white.
     */
    fun redInk(danger: Boolean, focused: Boolean, darkInk: Boolean): Boolean = danger && (!focused || darkInk)
}
