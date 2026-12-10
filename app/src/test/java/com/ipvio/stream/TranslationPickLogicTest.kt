package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** #211: a text of another region of the same language (pure, org.json only). */
class TranslationPickLogicTest {
    private val answer = """{"id":1,"translations":[
        {"iso_3166_1":"US","iso_639_1":"en","data":{"overview":"English text"}},
        {"iso_3166_1":"AE","iso_639_1":"ar","data":{"overview":"نص من الإمارات"}},
        {"iso_3166_1":"EG","iso_639_1":"ar","data":{"overview":"نص من مصر"}},
        {"iso_3166_1":"SA","iso_639_1":"ar","data":{"overview":""}}]}"""

    @Test fun picksTheOtherRegionWhenTheRequestedRegionHasNoText() {
        assertEquals("نص من الإمارات", TranslationPickLogic.overview(answer, "ar", "SA"))
    }

    @Test fun prefersTheRequestedRegionWhenItHasText() {
        assertEquals("نص من مصر", TranslationPickLogic.overview(answer, "ar", "EG"))
    }

    @Test fun otherLanguagesAndBrokenAnswersGiveNull() {
        assertNull(TranslationPickLogic.overview(answer, "fr", "FR"))
        assertNull(TranslationPickLogic.overview("not json", "ar", "SA"))
        assertNull(TranslationPickLogic.overview("{}", "ar", "SA"))
    }

    @Test fun emptyRegionStillFindsATextOfTheLanguage() {
        assertEquals("نص من الإمارات", TranslationPickLogic.overview(answer, "ar", ""))
    }
}
