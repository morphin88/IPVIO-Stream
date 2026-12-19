package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemBarsLogicTest {
    @Test fun immersiveOnPhoneAndTabletOnly() {
        assertTrue(SystemBarsLogic.immersive(SizeClass.PHONE))
        assertTrue(SystemBarsLogic.immersive(SizeClass.TABLET))
        assertFalse(SystemBarsLogic.immersive(SizeClass.TV))
    }

    @Test fun tvNeverGetsCutoutModeWhateverTheAndroidVersion() {
        for (sdk in listOf(24, 28, 30, 34, 37)) assertFalse(SystemBarsLogic.useCutoutMode(SizeClass.TV, sdk))
    }

    @Test fun cutoutModeNeedsAndroid9() {
        assertFalse(SystemBarsLogic.useCutoutMode(SizeClass.PHONE, 27))
        assertTrue(SystemBarsLogic.useCutoutMode(SizeClass.PHONE, 28))
        assertTrue(SystemBarsLogic.useCutoutMode(SizeClass.TABLET, 37))
    }
}
