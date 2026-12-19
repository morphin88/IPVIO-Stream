package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.ipvio.stream.PlayerTouchLogic.TapAction as A

/** T-224h: decisions of the player on touch. TV (touch = false) must give the values it always had. */
class PlayerTouchLogicTest {
    @Test fun tap_on_tv_toggles_controls_only_while_nothing_is_open() {
        assertEquals(A.TOGGLE_CONTROLS, PlayerTouchLogic.tapAction(false, false, false, false, false))
        assertEquals(A.NONE, PlayerTouchLogic.tapAction(false, false, true, false, false))
        assertEquals(A.NONE, PlayerTouchLogic.tapAction(false, false, false, true, false))
        assertEquals(A.NONE, PlayerTouchLogic.tapAction(false, false, false, false, true))
        assertEquals(A.NONE, PlayerTouchLogic.tapAction(false, true, false, false, false))
    }

    @Test fun tap_on_touch_closes_panel_then_channel_list() {
        assertEquals(A.CLOSE_PANEL, PlayerTouchLogic.tapAction(true, false, true, false, false))
        assertEquals(A.CLOSE_PANEL, PlayerTouchLogic.tapAction(true, false, true, true, false))
        assertEquals(A.CLOSE_CHANNELS, PlayerTouchLogic.tapAction(true, false, false, true, false))
    }

    @Test fun tap_on_touch_does_nothing_in_the_guide_and_toggles_otherwise() {
        assertEquals(A.NONE, PlayerTouchLogic.tapAction(true, false, false, false, true))
        assertEquals(A.TOGGLE_CONTROLS, PlayerTouchLogic.tapAction(true, false, false, false, false))
        assertEquals(A.NONE, PlayerTouchLogic.tapAction(true, true, false, false, false))
    }

    @Test fun gesture_key_is_constant_on_tv_and_follows_item_and_step_on_touch() {
        assertEquals("", PlayerTouchLogic.gestureKey(false, "a", 10_000L))
        assertEquals("", PlayerTouchLogic.gestureKey(false, "b", 30_000L))
        assertEquals("a|10000", PlayerTouchLogic.gestureKey(true, "a", 10_000L))
        assertTrue(PlayerTouchLogic.gestureKey(true, "a", 10_000L) != PlayerTouchLogic.gestureKey(true, "b", 10_000L))
        assertTrue(PlayerTouchLogic.gestureKey(true, "a", 10_000L) != PlayerTouchLogic.gestureKey(true, "a", 30_000L))
    }

    @Test fun ping_is_throttled() {
        assertTrue(PlayerTouchLogic.shouldPing(0L, 1_000L))
        assertFalse(PlayerTouchLogic.shouldPing(1_000L, 1_100L))
        assertTrue(PlayerTouchLogic.shouldPing(1_000L, 1_250L))
    }

    @Test fun panel_height_is_the_old_value_on_tv() {
        assertEquals(1016, PlayerTouchLogic.panelMaxDp(false, 1080, 1.5f, 64, 240))
        assertEquals(240, PlayerTouchLogic.panelMaxDp(false, 200, 1f, 64, 240))
    }

    @Test fun panel_height_on_a_phone_is_in_app_dp() {
        // 360 dp high phone, density factor 0.72: 500 app dp on screen, minus the margin
        assertEquals(436, PlayerTouchLogic.panelMaxDp(true, 360, 0.72f, 64, 240))
        assertEquals(296, PlayerTouchLogic.panelMaxDp(false, 360, 0.72f, 64, 240))
        assertEquals(296, PlayerTouchLogic.panelMaxDp(true, 360, 0f, 64, 240))
    }

    @Test fun drag_to_the_right_shows_earlier_times_and_stays_in_range() {
        // 5 px per minute: 100 px = 20 minutes = 1200 s
        assertEquals(10_000L - 1_200L, PlayerTouchLogic.dragWindow(10_000L, 100f, 5f, 0L, 100_000L))
        assertEquals(10_000L + 1_200L, PlayerTouchLogic.dragWindow(10_000L, -100f, 5f, 0L, 100_000L))
        assertEquals(0L, PlayerTouchLogic.dragWindow(500L, 1_000f, 5f, 0L, 100_000L))
        assertEquals(100_000L, PlayerTouchLogic.dragWindow(99_000L, -1_000f, 5f, 0L, 100_000L))
        assertEquals(10_000L, PlayerTouchLogic.dragWindow(10_000L, 50f, 0f, 0L, 100_000L))
    }

    @Test fun drag_with_an_empty_range_stays_at_the_lower_end() {
        assertEquals(5_000L, PlayerTouchLogic.dragWindow(5_000L, 100f, 5f, 5_000L, 4_000L))
    }

    // T-224m (V11): guide header height and show details
    @Test fun guide_header_on_tv_keeps_238_dp() {
        assertEquals(238, PlayerTouchLogic.guideHeaderDp(false, 540, 1f, 66, 58, 110))
        assertEquals(238, PlayerTouchLogic.guideHeaderDp(false, 360, 0.72f, 82, 58, 110))
    }

    @Test fun guide_header_on_a_phone_leaves_room_for_five_rows() {
        // 400 dp high phone, factor 0.72: 556 app dp; 556 - 110 - 5 * 66 = 116
        val h = PlayerTouchLogic.guideHeaderDp(true, 400, 0.72f, 66, 67, 110)
        assertEquals(116, h)
        assertTrue(556 - 110 - h >= 5 * 66)
    }

    @Test fun guide_header_never_below_the_title_row_or_above_the_tv_value() {
        // 360 dp phone: 500 app dp; 500 - 110 - 330 = 60, below the 67 dp title row
        assertEquals(67, PlayerTouchLogic.guideHeaderDp(true, 360, 0.72f, 66, 67, 110))
        // tablet with plenty of room: never higher than on TV
        assertEquals(238, PlayerTouchLogic.guideHeaderDp(true, 800, 1f, 66, 67, 110))
        // unknown factor: real dp are used
        assertEquals(90, PlayerTouchLogic.guideHeaderDp(true, 530, 0f, 66, 67, 110))
    }

    @Test fun guide_details_only_with_enough_room_on_touch() {
        assertTrue(PlayerTouchLogic.guideShowsDetail(false, 58, 58))
        assertTrue(PlayerTouchLogic.guideShowsDetail(true, 238, 67))
        assertFalse(PlayerTouchLogic.guideShowsDetail(true, 116, 67))
        assertTrue(PlayerTouchLogic.guideShowsDetail(true, 131, 67))
    }
}
