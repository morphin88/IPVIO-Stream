package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-300: the choice between API first and get.php. Pure JVM. */
class XtreamFirstLogicTest {
    private val plain = "http://h.example:8080/get.php?username=u&password=p&type=m3u_plus&output=ts"

    @Test fun missing_marker_means_api_first() = assertEquals(XtreamFirstLogic.Way.API_FIRST, XtreamFirstLogic.wayFor(null, plain))
    @Test fun true_marker_is_known_api() = assertEquals(XtreamFirstLogic.Way.API_KNOWN, XtreamFirstLogic.wayFor(true, plain))
    @Test fun false_marker_stays_on_list() = assertEquals(XtreamFirstLogic.Way.LIST, XtreamFirstLogic.wayFor(false, plain))
    @Test fun true_marker_wins_over_filter() =
        assertEquals(XtreamFirstLogic.Way.API_KNOWN, XtreamFirstLogic.wayFor(true, "$plain&category=12"))
    @Test fun extra_parameter_keeps_list_path() {
        assertTrue(XtreamFirstLogic.keepsListPath("$plain&category=12"))
        assertEquals(XtreamFirstLogic.Way.LIST, XtreamFirstLogic.wayFor(null, "$plain&category=12"))
    }
    @Test fun plain_and_player_api_addresses_do_not_keep_list_path() {
        assertFalse(XtreamFirstLogic.keepsListPath(plain))
        assertFalse(XtreamFirstLogic.keepsListPath("http://h/player_api.php?username=u&password=p"))
        assertFalse(XtreamFirstLogic.keepsListPath("http://h/get.php?USERNAME=u&Password=p&Type=m3u&Output=hls"))
    }
    @Test fun fallback_marks_list_only_after_incomplete_api_and_without_marker() {
        assertTrue(XtreamFirstLogic.markListAfterFallback(true, false))
        assertFalse(XtreamFirstLogic.markListAfterFallback(false, false))
        assertFalse(XtreamFirstLogic.markListAfterFallback(true, true))
    }
    @Test fun refusal_is_recognised() {
        assertTrue(XtreamFirstLogic.isRefusal("Zugang abgelehnt (401)"))
        assertFalse(XtreamFirstLogic.isRefusal("timeout"))
        assertFalse(XtreamFirstLogic.isRefusal(null))
    }
}
