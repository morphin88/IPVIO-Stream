package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-674: a standing picture while playback goes on. */
class FrozenPictureLogicTest {
    private val step = FrozenPictureLogic.SAMPLE_MS

    /** Runs one look every two seconds; [frames] gives the counter of look n. Returns the looks that reported a freeze. */
    private fun run(watch: FrozenPictureWatch, looks: Int, frames: (Int) -> Int, position: (Int) -> Long = { it * step },
                    eligible: (Int) -> Boolean = { true }): List<Int> =
        (0 until looks).filter { watch.sample(eligible(it), frames(it), position(it), 1_000_000L + it * step) }

    private fun watch() = FrozenPictureWatch().apply { newStream("a") }

    /** 50 frames a second until look [until], then none. */
    private fun stopsAt(until: Int): (Int) -> Int = { minOf(it, until) * 100 }

    @Test fun aPictureThatStopsIsReportedAfterEightSeconds() {
        assertEquals(listOf(7), run(watch(), 9, stopsAt(3)))
    }

    @Test fun aRunningPictureIsNeverReported() {
        assertEquals(emptyList<Int>(), run(watch(), 30, { it * 50 }))
    }

    @Test fun aStillPictureChannelThatNeverFlowedIsLeftAlone() {
        assertEquals(emptyList<Int>(), run(watch(), 30, { 1 }))
        assertEquals(emptyList<Int>(), run(watch(), 30, { minOf(it, 5) * 2 }))   // one frame a second
    }

    @Test fun pauseBufferingAndBackgroundStartTheTimeAgain() {
        assertEquals(emptyList<Int>(), run(watch(), 20, stopsAt(3), eligible = { it % 3 != 0 || it < 3 }))
    }

    @Test fun noDecoderMeansAudioOnly() {
        assertEquals(emptyList<Int>(), run(watch(), 20, { -1 }))
    }

    @Test fun standingPlaybackTimeIsNoFrozenPicture() {
        assertEquals(emptyList<Int>(), run(watch(), 20, stopsAt(3), position = { minOf(it, 3) * step }))
    }

    @Test fun aNewDecoderStartsAgainAndKeepsWhatIsKnownOfTheStream() {
        val w = watch()
        run(w, 8, stopsAt(3))
        assertEquals(false, w.sample(false, -1, 0, 2_000_000))
        // the decoder of the restart never renders a frame
        assertEquals(listOf(4), (0..5).filter { w.sample(true, 0, it * step, 3_000_000L + it * step) })
    }

    @Test fun firstRestartThenSoftwareThenNothing() {
        val w = watch()
        assertEquals(FrozenPictureLogic.Step.RESTART, w.nextStep())
        assertEquals(FrozenPictureLogic.Step.RESTART_SOFTWARE, w.nextStep())
        assertEquals(FrozenPictureLogic.Step.RESTART_SOFTWARE, w.nextStep())
        assertNull(w.nextStep())
        w.newStream("a")   // another source of the same title
        assertNull(w.nextStep())
        w.newStream("b")
        assertEquals(FrozenPictureLogic.Step.RESTART, w.nextStep())
    }
}
