package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartKeysLogicTest {
    @Test
    fun dpadOkAndBackCount() {
        for (k in listOf(19, 20, 21, 22, 23, 66, 160, 4, 96)) assertTrue("key $k", StartKeysLogic.counts(k))
    }

    @Test
    fun volumeMediaAndColourKeysDoNotCount() {
        // volume up/down/mute, play/pause, media next, red/green/yellow/blue, menu, home
        for (k in listOf(24, 25, 164, 85, 87, 183, 184, 185, 186, 82, 3)) assertFalse("key $k", StartKeysLogic.counts(k))
    }
}
