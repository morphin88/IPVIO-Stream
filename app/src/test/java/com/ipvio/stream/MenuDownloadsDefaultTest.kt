package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-476: Downloads is in the menu as delivered; an own choice of the user wins. */
class MenuDownloadsDefaultTest {
    private fun shown(order: String?, hidden: String?) = MenuLogic.visible(
        MenuLogic.parseOrder(order), MenuLogic.parseHidden(hidden ?: MenuLogic.DEFAULT_HIDDEN)
    )

    @Test fun shownAsDelivered() = assertTrue(MenuLogic.DOWNLOADS in shown(null, null))

    @Test fun shownWithAnOrderSavedBeforeTheAreaExisted() = assertTrue(MenuLogic.DOWNLOADS in shown("0,3,1,2,5", null))

    @Test fun ownChoiceToHideItIsKept() = assertFalse(MenuLogic.DOWNLOADS in shown(null, "4,6,11,12"))

    @Test fun ownChoiceThatOnlyHidesOtherEntriesShowsIt() = assertTrue(MenuLogic.DOWNLOADS in shown(null, "3,6"))

    @Test fun resetLeadsToShown() {
        // "Reset menu" removes the stored values, so the defaults apply
        assertTrue(MenuLogic.DOWNLOADS in shown(null, null))
        assertFalse(MenuLogic.DOWNLOADS in MenuLogic.parseHidden(MenuLogic.DEFAULT_HIDDEN))
    }
}
