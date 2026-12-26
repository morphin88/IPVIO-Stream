package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-493: the way to the autostart permission. */
class AutoStartLogicTest {
    @Test fun theStandardPageWithThePackageIsTriedFirst() {
        val first = AutoStartLogic.TARGETS.first()
        assertEquals(AutoStartLogic.OVERLAY_ACTION, first.action)
        assertTrue(first.withPackage)
        assertEquals("com.android.tv.settings", AutoStartLogic.TARGETS.last().component?.first)
    }

    @Test fun everyTargetNamesAnActionOrAComponent() {
        AutoStartLogic.TARGETS.forEach { assertTrue(it.action != null || it.component != null) }
    }

    @Test fun placeholderActivitiesAreNotUsed() {
        assertFalse(AutoStartLogic.usable("com.android.tv.frameworkpackagestubs", "com.android.tv.frameworkpackagestubs.Stubs\$SettingsStub"))
        assertFalse(AutoStartLogic.usable("com.google.android.tv.frameworkpackagestubs", "com.example.Anything"))
        assertFalse(AutoStartLogic.usable("com.vendor.settings", "com.vendor.settings.EmptyStubActivity"))
        assertTrue(AutoStartLogic.usable("com.android.settings", "com.android.settings.Settings\$OverlaySettingsActivity"))
    }

    @Test fun theNextWayIsTakenOnlyWhenNothingOpenedAndThePermissionIsMissing() {
        assertTrue(AutoStartLogic.tryNext(appInFront = true, granted = false))
        assertFalse(AutoStartLogic.tryNext(appInFront = false, granted = false))
        assertFalse(AutoStartLogic.tryNext(appInFront = true, granted = true))
    }

    @Test fun adbCommandUsesTheRealPackageName() {
        assertEquals("adb shell appops set com.ipvio.stream.test SYSTEM_ALERT_WINDOW allow", AutoStartLogic.adbCommand("com.ipvio.stream.test"))
    }
}
