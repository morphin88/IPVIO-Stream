package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-216: the options row on the series page (quality, language, source, "applies to all episodes"). */
class DetailOptionsLogicTest {
    @Test fun noSeveralVersions_noRow() {
        assertFalse(DetailOptionsLogic.showOptionsRow(multi = false, qualityCount = 3, langCount = 2, sourceCount = 2))
    }

    @Test fun severalVersionsButOneChoiceEach_noRow() {
        // the case of finding F9: before, only the hint was left on screen
        assertFalse(DetailOptionsLogic.showOptionsRow(multi = true, qualityCount = 1, langCount = 1, sourceCount = 1))
        assertFalse(DetailOptionsLogic.showOptionsRow(multi = true, qualityCount = 0, langCount = 0, sourceCount = 0))
    }

    @Test fun anyDropdownWithAChoice_showsTheRow() {
        assertTrue(DetailOptionsLogic.showOptionsRow(multi = true, qualityCount = 2, langCount = 1, sourceCount = 1))
        assertTrue(DetailOptionsLogic.showOptionsRow(multi = true, qualityCount = 1, langCount = 2, sourceCount = 0))
        assertTrue(DetailOptionsLogic.showOptionsRow(multi = true, qualityCount = 0, langCount = 1, sourceCount = 3))
    }
}
