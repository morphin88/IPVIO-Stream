package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-708 (#622, B-1118): the guide of a Tvheadend playlist. */
class TvheadendLogicTest {
    @Test fun guideOfAChannelPlaylist() {
        assertEquals("http://10.0.0.2:9981/xmltv/channels", TvheadendLogic.guideUrl("http://10.0.0.2:9981/playlist/channels"))
        assertEquals("http://tv:9981/xmltv/channels?profile=pass", TvheadendLogic.guideUrl(" http://tv:9981/playlist/channels.m3u?profile=pass "))
        assertEquals("https://h/tvh/xmltv/auth/channels?auth=abc", TvheadendLogic.guideUrl("https://h/tvh/playlist/auth/channels?auth=abc"))
    }

    @Test fun otherAddressesAreLeftAlone() {
        assertNull(TvheadendLogic.guideUrl("http://x/get.php?username=a&password=b&type=m3u_plus"))
        assertNull(TvheadendLogic.guideUrl("http://x/playlist/channels/list.m3u"))
        assertNull(TvheadendLogic.guideUrl("http://x/list.m3u?u=/playlist/channels"))
        assertNull(TvheadendLogic.guideUrl("content://playlist/channels"))
    }
}
