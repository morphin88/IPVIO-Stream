package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuideSetupLogicTest {
    @Test fun panelOnlyWhenNoChannelHasData() {
        assertTrue(GuideSetupLogic.showPanel(channels = 5, loading = false, anyData = false))
        assertFalse(GuideSetupLogic.showPanel(channels = 5, loading = false, anyData = true))
    }

    @Test fun noPanelForAnEmptyListOrWhileLoading() {
        assertFalse(GuideSetupLogic.showPanel(channels = 0, loading = false, anyData = false))
        assertFalse(GuideSetupLogic.showPanel(channels = 5, loading = true, anyData = false))
    }

    @Test fun loadingWhileBusyNotStartedOrLoadingStatus() {
        assertTrue(GuideSetupLogic.loading(true, "x"))
        assertTrue(GuideSetupLogic.loading(false, GuideSetupLogic.LOADING))
        assertTrue(GuideSetupLogic.loading(false, GuideSetupLogic.NOT_STARTED))
        assertFalse(GuideSetupLogic.loading(false, GuideSetupLogic.NO_ADDRESS))
    }

    @Test fun warningOnlyWithoutAnAddress() {
        assertTrue(GuideSetupLogic.addressMissing(GuideSetupLogic.NO_ADDRESS))
        assertFalse(GuideSetupLogic.addressMissing(GuideSetupLogic.LOADING))
    }
}
