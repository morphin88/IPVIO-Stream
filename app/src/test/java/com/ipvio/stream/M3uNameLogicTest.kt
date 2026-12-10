package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M3uNameLogicTest {
    @Test fun plainTitle() = assertEquals("Das Erste", M3uNameLogic.titleOf("#EXTINF:-1,Das Erste"))
    @Test fun titleWithCommaStaysWhole() =
        assertEquals("Twilight, chapitre 2 : Tentation", M3uNameLogic.titleOf("#EXTINF:-1 tvg-id=\"x\" group-title=\"Films\",Twilight, chapitre 2 : Tentation"))
    @Test fun commaInsideQuotedAttributeIsSkipped() =
        assertEquals("News", M3uNameLogic.titleOf("#EXTINF:-1 tvg-name=\"A, B\" group-title=\"X, Y\",News"))
    @Test fun spaceBeforeCommaIsFine() = assertEquals("Title", M3uNameLogic.titleOf("#EXTINF:-1 tvg-id=\"a\" ,Title"))
    @Test fun noCommaOrEmptyTitleGivesNull() {
        assertNull(M3uNameLogic.titleOf("#EXTINF:-1"))
        assertNull(M3uNameLogic.titleOf("#EXTINF:-1 tvg-id=\"a\",  "))
    }
    @Test fun displayTitleFallsBackToTheOldName() {
        assertEquals("old", M3uNameLogic.displayTitle("#EXTINF:-1", "old"))
        assertEquals("a, b", M3uNameLogic.displayTitle("#EXTINF:-1,a, b", "b"))
    }
}
