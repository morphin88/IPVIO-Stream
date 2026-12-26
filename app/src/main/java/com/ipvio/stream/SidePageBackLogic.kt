package com.ipvio.stream

/**
 * T-614: Back on a page with its own menu bar that replaces the home screen (Downloads, Discover). Without a handler the
 * system default ran and left the app. Pure logic, no Android imports, JVM tests.
 */
object SidePageBackLogic {
    enum class Step { TO_MENU, HOME }

    /** TV: from the page to the menu, from the menu to Home. Touch has no cursor, so it goes to Home in one step (as B-230). */
    fun step(touch: Boolean, inSidebar: Boolean): Step = if (touch || inSidebar) Step.HOME else Step.TO_MENU
}
