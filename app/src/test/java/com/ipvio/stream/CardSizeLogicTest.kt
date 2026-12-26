package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CardSizeLogicTest {
    /** Width of one card in dp, the way the home screen computes it: design pixels of the screen width. */
    private fun width(screenDp: Float, card: CardSizeLogic.Card, size: Int, narrow: Boolean): Float {
        val k = screenDp / 1658f
        val content = screenDp - 2 * 24 * k - 68 * k   // page margins and sidebar
        val n = CardSizeLogic.perRow(card, size, narrow)
        return (content - 16 * k * (n - 1)) / n
    }

    @Test fun threeSizesLookClearlyDifferentOnUsualScreenWidths() {
        // TV, phone in landscape, tablet in landscape, phone upright
        listOf(960f to false, 850f to false, 1280f to false, 400f to true).forEach { (screen, narrow) ->
            listOf(CardSizeLogic.Card.POSTER, CardSizeLogic.Card.LAND, CardSizeLogic.Card.WIDE).forEach { card ->
                val s = width(screen, card, CardSizeLogic.SMALL, narrow)
                val m = width(screen, card, CardSizeLogic.NORMAL, narrow)
                val l = width(screen, card, CardSizeLogic.LARGE, narrow)
                assertTrue("$card at $screen dp: small $s, normal $m", m > s * 1.15f)
                assertTrue("$card at $screen dp: normal $m, large $l", l > m * 1.15f)
            }
        }
    }

    @Test fun channelDetailCardsDifferOnAWideScreen() {
        assertEquals(listOf(4, 3, 2), (0..2).map { CardSizeLogic.perRow(CardSizeLogic.Card.CHANNEL_DETAIL, it, false) })
    }

    @Test fun defaultKeepsEightPostersPerRow() {
        assertEquals(8, CardSizeLogic.perRow(CardSizeLogic.Card.POSTER, CardSizeLogic.DEFAULT, false))
    }

    @Test fun storedValuesOutsideTheRangeAreClamped() {
        assertEquals(10, CardSizeLogic.perRow(CardSizeLogic.Card.POSTER, -3, false))
        assertEquals(6, CardSizeLogic.perRow(CardSizeLogic.Card.POSTER, 9, false))
    }
}
