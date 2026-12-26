package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-587: when OMDb is asked. The requests themselves: [MetaRepoRequestsTest]. */
class OmdbLogicTest {
    @Test
    fun aRefusedKeyOrTheLimitPausesTheRequestsOfThisKeyForAWhile() {
        for (code in listOf(401, 429)) {
            val p = OmdbPause()
            assertFalse(p.active("a", 1_000))
            p.answered("a", code, 1_000)
            assertTrue(p.active("a", 1_000))
            assertTrue(p.active("a", 999 + OmdbLogic.PAUSE_MS))
            assertFalse(p.active("a", 1_000 + OmdbLogic.PAUSE_MS))
            assertFalse("a new key", p.active("b", 1_000))
            assertFalse("clock set back", p.active("a", 500))
        }
    }

    @Test
    fun otherAnswersDoNotPause() {
        val p = OmdbPause()
        for (code in listOf(0, 200, 404, 500, 503, 522)) p.answered("a", code, 1_000)
        assertFalse(p.active("a", 1_000))
    }

    @Test
    fun aFreshRatingIsNotAskedForAgain() {
        assertFalse(OmdbLogic.needed(hasRating = true, answeredAgoMs = 5_000, needAge = true, hasAge = true))
        assertFalse(OmdbLogic.needed(hasRating = true, answeredAgoMs = 5_000, needAge = false, hasAge = false))
        assertTrue("no rating", OmdbLogic.needed(false, 5_000, true, true))
        assertTrue("not asked in this run", OmdbLogic.needed(true, null, true, true))
        assertTrue("a day old", OmdbLogic.needed(true, OmdbLogic.RECENT_MS, true, true))
        assertTrue("clock set back", OmdbLogic.needed(true, -1, true, true))
        assertTrue("age rating missing", OmdbLogic.needed(true, 5_000, true, false))
    }
}
