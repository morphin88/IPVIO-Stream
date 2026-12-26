package com.ipvio.stream

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-579: the cross-fade between two baked pictures goes on when the title changes meanwhile. */
class BakedDeckTest {
    private class Pic : ImageBitmap {
        override val width = 4
        override val height = 4
        override val colorSpace: ColorSpace get() = ColorSpaces.Srgb
        override val hasAlpha = false
        override val config get() = ImageBitmapConfig.Argb8888
        override fun readPixels(buffer: IntArray, startX: Int, startY: Int, width: Int, height: Int, bufferOffset: Int, stride: Int) = Unit
        override fun prepareToDraw() = Unit
    }

    private val a = Pic()
    private val b = Pic()
    private val c = Pic()
    private val clock = BroadcastFrameClock()
    private var nowMs = 0L

    private suspend fun frames(ms: Long) {
        val end = nowMs + ms
        while (nowMs < end) {
            repeat(5) { yield() }
            nowMs += 16
            clock.sendFrame(nowMs * 1_000_000)
        }
        repeat(5) { yield() }
    }

    /** Like the `LaunchedEffect` of a title: shows the picture, then lives until the title changes. */
    private fun CoroutineScope.title(deck: BakedDeck, pic: ImageBitmap?): Job = launch(clock) { deck.show(pic, 600); awaitCancellation() }

    private fun test(block: suspend CoroutineScope.(BakedDeck) -> Unit) = runBlocking {
        val deck = BakedDeck()
        val page = CoroutineScope(coroutineContext + Job())
        page.block(deck)
        page.cancel()
        deck.onForgotten()
    }

    @Test
    fun aNewTitleDuringTheFadeDoesNotFreezeTheMix() = test { deck ->
        title(deck, a); frames(50)
        val second = title(deck, b); frames(200)
        assertSame(a, deck.prev)
        assertTrue(deck.t.value in 0.01f..0.99f)
        // the next title is chosen; its picture is not there yet
        second.cancel()
        frames(700)
        assertSame(b, deck.cur)
        assertNull("the old picture is gone", deck.prev)
        assertEquals(1f, deck.t.value, 0f)
    }

    @Test
    fun theNextPictureFadesFromTheLastOne() = test { deck ->
        title(deck, a); frames(50)
        val second = title(deck, b); frames(200)
        second.cancel()
        title(deck, c); frames(32)
        assertSame(c, deck.cur)
        assertSame(b, deck.prev)
        assertTrue("starts again at the old picture", deck.t.value < 0.2f)
        frames(300)
        assertSame("the end of the first fade must not end the second", b, deck.prev)
        frames(400)
        assertNull(deck.prev)
        assertEquals(1f, deck.t.value, 0f)
    }

    @Test
    fun theSamePictureAgainLetsTheFadeRun() = test { deck ->
        title(deck, a); frames(50)
        val second = title(deck, b); frames(200)
        val before = deck.t.value
        second.cancel()
        title(deck, b); frames(16)
        assertSame(a, deck.prev)
        assertTrue("no jump to the end", deck.t.value in before..0.99f)
        frames(700)
        assertNull(deck.prev)
    }

    @Test
    fun withoutAFadeAndTheFirstPictureShowAtOnce() = test { deck ->
        title(deck, a); frames(16)
        assertSame(a, deck.cur)
        assertNull(deck.prev)
        launch(clock) { deck.show(b, 0) }; frames(16)
        assertSame(b, deck.cur)
        assertNull(deck.prev)
        assertEquals(1f, deck.t.value, 0f)
    }

    @Test
    fun aPictureFadesOutToNone() = test { deck ->
        title(deck, a); frames(16)
        title(deck, null); frames(200)
        assertNull(deck.cur)
        assertSame(a, deck.prev)
        frames(700)
        assertNull(deck.prev)
    }

    @Test
    fun noMemoryForThePictureGivesNoneAndFreesTheOthers() {
        var freed = 0
        assertNull(BillboardBakeLogic.orNone<Any>({ freed++ }) { throw OutOfMemoryError("test") })
        assertEquals(1, freed)
        assertSame(a, BillboardBakeLogic.orNone({ freed++ }) { a })
        assertEquals(1, freed)
    }
}
