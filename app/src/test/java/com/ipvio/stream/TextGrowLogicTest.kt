package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class TextGrowLogicTest {
    @Test fun normalAndSmallTextKeepTheHeight() {
        assertEquals(110f, TextGrowLogic.height(110f, 1f), 0.001f)
        assertEquals(110f, TextGrowLogic.height(110f, 0.9f), 0.001f)
    }

    @Test fun veryLargeTextGrowsInTheSameRatio() = assertEquals(143f, TextGrowLogic.height(110f, 1.3f), 0.001f)

    @Test fun hugeSystemFontIsLimited() = assertEquals(56f * TextGrowLogic.MAX, TextGrowLogic.height(56f, 2.6f), 0.001f)
}
