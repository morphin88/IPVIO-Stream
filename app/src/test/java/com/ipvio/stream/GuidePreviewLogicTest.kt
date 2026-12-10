package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class GuidePreviewLogicTest {
    @Test fun firstOkOnAnotherChannelPreviews() =
        assertEquals(GuidePreviewLogic.Action.PREVIEW, GuidePreviewLogic.onOk(true, null, "b", "a"))
    @Test fun okOnAnotherChannelWhileOneIsPreviewedSwitchesThePreview() =
        assertEquals(GuidePreviewLogic.Action.PREVIEW, GuidePreviewLogic.onOk(true, "b", "c", "a"))
    @Test fun secondOkOnThePreviewedChannelOpensIt() =
        assertEquals(GuidePreviewLogic.Action.OPEN, GuidePreviewLogic.onOk(true, "b", "b", "a"))
    @Test fun okOnTheChannelThatPlaysOpensIt() =
        assertEquals(GuidePreviewLogic.Action.OPEN, GuidePreviewLogic.onOk(true, null, "a", "a"))
    @Test fun withThePreviewOffOkOpensAsBefore() {
        assertEquals(GuidePreviewLogic.Action.OPEN, GuidePreviewLogic.onOk(false, null, "b", "a"))
        assertEquals(GuidePreviewLogic.Action.OPEN, GuidePreviewLogic.onOk(false, "b", "c", "a"))
    }
}
