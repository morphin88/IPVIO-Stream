package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Issue #222: Tamil, Telugu, Kannada, Gujarati, Marathi and Punjabi as tag languages. */
class IndianLangTagTest {
    @Test fun detectsLanguageWords() {
        assertEquals("ta", LangTagLogic.detect("Tamil Movies"))
        assertEquals("te", LangTagLogic.detect("Telugu HD"))
        assertEquals("kn", LangTagLogic.detect("Kannada Entertainment"))
        assertEquals("gu", LangTagLogic.detect("Gujarati News"))
        assertEquals("mr", LangTagLogic.detect("Marathi Series"))
        assertEquals("pa", LangTagLogic.detect("Punjabi Music"))
    }

    @Test fun detectsScripts() {
        assertEquals("ta", LangTagLogic.detectScript("தமிழ் படங்கள்"))
        assertEquals("te", LangTagLogic.detectScript("తెలుగు సినిమాలు"))
        assertEquals("kn", LangTagLogic.detectScript("ಕನ್ನಡ ಚಲನಚಿತ್ರಗಳು"))
        assertEquals("gu", LangTagLogic.detectScript("ગુજરાતી ફિલ્મો"))
        assertEquals("pa", LangTagLogic.detectScript("ਪੰਜਾਬੀ ਫਿਲਮਾਂ"))
    }

    @Test fun everyNewLanguageHasADisplayName() {
        for (c in listOf("ta", "te", "kn", "gu", "mr", "pa")) assertEquals(true, LangTagLogic.NAMES.containsKey(c))
    }

    @Test fun ordinaryWordsAreNotTaggedAsLanguages() {
        assertNull(LangTagLogic.detect("Mar Del Plata"))
        assertNull(LangTagLogic.detect("Pan Am"))
    }
}
