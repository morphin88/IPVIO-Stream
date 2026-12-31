package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** T-674: the software video decoder ends with its title, and ending it never stops the next episode. */
class VideoDecoderSwitchTest {
    @Test fun softwareEndsOnceWithTheTitle() {
        val s = VideoDecoderSwitch()
        assertFalse(s.leave("a|1|1"))
        s.software = true
        assertFalse(s.leave("a|1|1"))   // another source of the same title keeps it
        assertTrue(s.software)
        assertTrue(s.leave("a|1|2"))
        assertFalse(s.software)
        assertFalse(s.leave("a|1|2"))   // the second call for the same title must not stop the player again
    }

    /** The effect that follows an episode change does not open the stream again, so the stop has to come before the opening. */
    @Test fun nextEpisodeLeavesTheDecoderBeforeItOpens() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).first { it.isDirectory }
        val body = File(dir, "PlayerScreen.kt").readText().substringAfter("fun playEpisode(ep: Episode) {").substringBefore("\n    }")
        val leave = body.indexOf("leaveSoftwareDecoder()")
        assertTrue(leave >= 0)
        assertTrue(leave < body.indexOf("openStream("))
        assertTrue(body.indexOf("cur = PlayReq(") < leave)
    }
}
