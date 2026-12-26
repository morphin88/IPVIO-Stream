package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-596: a general pattern must not swallow a more specific one (W-01, "No Treffer"). All dictionaries, as in the app. */
class PatternOrderTest {
    init { Lang.registerDictionaries() }

    private val EN = 1
    private val NL = I18nCore.CODES.indexOf("nl")

    @Test fun emptySearchIsFullyTranslated() {
        // SearchScreen translates the template as a whole and fills in the query afterwards
        assertEquals("No results for \"{0}\"", I18nCore.translate("Keine Treffer zu „{0}“", EN))
        assertEquals("Geen resultaten voor “{0}”", I18nCore.translate("Keine Treffer zu „{0}“", NL))
    }

    @Test fun generalPatternStillServesTheOtherCategories() {
        assertEquals("No Movies for “x”", I18nCore.translate("Keine Filme zu „x“", EN))
    }

    @Test fun retryCountersKeepTheirText() {
        assertEquals("Connection lost – retrying (2/3)", I18nCore.translate("Verbindung unterbrochen – neuer Versuch (2/3)", EN))
        assertEquals("Connection lost – retrying (2/50)", I18nCore.translate("Verbindung unterbrochen – neuer Versuch (2/50)", EN))
    }

    @Test fun partlyOverlappingPatternsKeepTheirOrder() {
        // The channel count pattern and the "Resume" pattern both match; neither is a special case of the other
        assertEquals("Resume · 7 channels", I18nCore.translate("Fortsetzen · 7 Sender", EN))
    }
}
