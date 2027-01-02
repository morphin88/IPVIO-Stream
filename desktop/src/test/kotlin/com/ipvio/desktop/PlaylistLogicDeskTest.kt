package com.ipvio.desktop

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistLogicDeskTest {
    @Test fun recognisesPlaceholderAddresses() {
        assertTrue(PlaylistLogicDesk.isPlaceholder("http://HOST/"))
        assertTrue(PlaylistLogicDesk.isPlaceholder(" http://host "))
    }

    @Test fun realAddressesPass() {
        assertFalse(PlaylistLogicDesk.isPlaceholder("http://smartbox.example:80/live/u/p/1.ts"))
        assertFalse(PlaylistLogicDesk.isPlaceholder("not an address"))
    }
}
