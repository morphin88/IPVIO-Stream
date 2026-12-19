package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyTestHonourLogicTest {
    @Test fun freshScriptStartIsHonoured() = assertTrue(KeyTestLogic.honourOnCreate(0x10000000, false))
    @Test fun startFromHistoryIsIgnored() = assertFalse(KeyTestLogic.honourOnCreate(0x10000000 or 0x00100000, false))
    @Test fun restoredInstanceIsIgnored() = assertFalse(KeyTestLogic.honourOnCreate(0, true))
    @Test fun historyFlagValueMatchesAndroid() = assertTrue(KeyTestLogic.FLAG_FROM_HISTORY == 0x00100000)
}
