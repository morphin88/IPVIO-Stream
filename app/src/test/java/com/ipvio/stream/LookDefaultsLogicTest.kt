package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LookDefaultsLogicTest {
    @Test fun fresh_install_gets_the_new_default_background() {
        assertTrue(LookDefaultsLogic.isFreshInstall(hasAccent = false, hasBg = false, hasVersion = false))
        assertEquals(4, LookDefaultsLogic.startBg(true))
    }

    @Test fun existing_install_keeps_the_former_background() {
        assertFalse(LookDefaultsLogic.isFreshInstall(hasAccent = true, hasBg = false, hasVersion = false))
        assertFalse(LookDefaultsLogic.isFreshInstall(hasAccent = false, hasBg = true, hasVersion = false))
        assertFalse(LookDefaultsLogic.isFreshInstall(hasAccent = false, hasBg = false, hasVersion = true))
        assertEquals(0, LookDefaultsLogic.startBg(false))
    }
}
