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
        assertTrue(XtreamFirstLogic.isRefusal("Zugang abgelehnt. Benutzername, Passwort oder Abo prüfen.", 0))
        assertFalse(XtreamFirstLogic.isRefusal("timeout", 0))
        assertFalse(XtreamFirstLogic.isRefusal(null, 0))
    }
    @Test fun an_http_403_of_the_api_falls_back_to_get_php() {
        // #478: the provider blocks player_api.php but serves get.php
        for (code in listOf(401, 403)) {
            assertFalse(XtreamFirstLogic.isRefusal(PlaylistLogic.httpError(code), code))
            assertTrue(XtreamFirstLogic.apiBlocked(code))
        }
        assertFalse(XtreamFirstLogic.apiBlocked(0))
        assertFalse(XtreamFirstLogic.apiBlocked(500))
    }
    @Test fun a_known_api_login_that_is_blocked_tries_get_php_once() {
        for (code in listOf(401, 403)) assertTrue(XtreamFirstLogic.triesListAfterBlock(code, listRefused = false))
        // get.php refused as well: no further request to it
        assertFalse(XtreamFirstLogic.triesListAfterBlock(403, listRefused = true))
        // a refused login (user_info, status 0) and other answers
        assertFalse(XtreamFirstLogic.triesListAfterBlock(0, false))
        assertFalse(XtreamFirstLogic.triesListAfterBlock(500, false))
    }
    @Test fun the_list_after_a_block_must_not_lose_the_movies_of_the_stored_one() {
        assertTrue(XtreamFirstLogic.takesListAfterBlock(isList = true, hasVod = true, hasStored = true))
        assertTrue(XtreamFirstLogic.takesListAfterBlock(isList = true, hasVod = false, hasStored = false))
        assertFalse(XtreamFirstLogic.takesListAfterBlock(isList = true, hasVod = false, hasStored = true))
        assertFalse(XtreamFirstLogic.takesListAfterBlock(isList = false, hasVod = false, hasStored = false))
    }
}
