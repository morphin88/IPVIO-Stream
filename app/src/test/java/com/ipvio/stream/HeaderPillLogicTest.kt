package com.ipvio.stream

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/** T-501: the header pill is see-through and white icons stay readable on it, whatever picture lies behind. */
class HeaderPillLogicTest {
    private val alpha = (HeaderPillLogic.FILL ushr 24) / 255.0
    private val grey = HeaderPillLogic.FILL and 0xFF

    /** Grey value of the pill over a grey [picture]. */
    private fun over(picture: Int) = grey * alpha + picture * (1 - alpha)

    private fun luminance(v: Double) = (v / 255).let { if (it <= 0.04045) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }

    private fun whiteOn(v: Double) = 1.05 / (luminance(v) + 0.05)

    @Test fun whiteIconsReachThreeToOneOnEveryPicture() {
        for (picture in 0..255) assertTrue("picture $picture", whiteOn(over(picture)) >= 3.0)
    }

    @Test fun thePictureStillShowsThrough() {
        assertTrue(over(255) - over(0) >= 100)
        assertTrue("lighter than a black picture", over(0) > 0)
    }
}
