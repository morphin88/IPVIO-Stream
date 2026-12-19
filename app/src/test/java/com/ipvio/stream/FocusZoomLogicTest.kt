package com.ipvio.stream

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** T-229: geometry of the shared focus zoom (bring-into-view room of a zoomed card). */
class FocusZoomLogicTest {
    @Test fun noZoomKeepsTheRectangle() {
        assertArrayEquals(floatArrayOf(0f, 0f, 100f, 50f), FocusZoomLogic.zoomedRect(0f, 0f, 100f, 50f, 100f, 50f, 1f), 0.001f)
    }

    @Test fun zoomGrowsTheWholeElementAboutItsCentre() {
        // 1.08 on a 100 x 50 card: 4 px more on the left and right, 2 px more above and below
        assertArrayEquals(floatArrayOf(-4f, -2f, 104f, 52f), FocusZoomLogic.zoomedRect(0f, 0f, 100f, 50f, 100f, 50f, 1.08f), 0.001f)
    }

    @Test fun partOfTheElementMovesWithTheZoom() {
        // the lower half of the card: the centre line stays, the bottom edge moves down
        assertArrayEquals(floatArrayOf(-4f, 25f, 104f, 52f), FocusZoomLogic.zoomedRect(0f, 25f, 100f, 50f, 100f, 50f, 1.08f), 0.001f)
    }

    @Test fun centreStaysWhereItIs() {
        assertEquals(50f, FocusZoomLogic.zoom(50f, 50f, 1.07f), 0.0001f)
        assertEquals(-3.5f, FocusZoomLogic.zoom(0f, 50f, 1.07f), 0.0001f)
    }

    @Test fun leftPivotGrowsOnlyToTheRight() {
        // list rows zoom from their left edge (TransformOrigin(0f, 0.5f)): the left edge stays, the row grows to the right
        assertArrayEquals(floatArrayOf(0f, -2f, 108f, 52f), FocusZoomLogic.zoomedRect(0f, 0f, 100f, 50f, 100f, 50f, 1.08f, pivotX = 0f), 0.001f)
    }
}
