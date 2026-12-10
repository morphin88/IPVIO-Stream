package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdAliasLogicTest {
    private val a = XtreamLogic.Acct("http://old.example", "user1", "pass1")
    private val b = XtreamLogic.Acct("http://new.example:8080", "user2", "p@ss 2")
    private val c = XtreamLogic.Acct("http://third.example", "user3", "pass3")
    private fun live(x: XtreamLogic.Acct, id: String) = XtreamLogic.liveUrl(x, id)
    private fun movie(x: XtreamLogic.Acct, id: String) = XtreamLogic.movieUrl(x, id, "mkv")

    @Test fun withoutAliasTheIdIsTheOldHash() {
        val u = live(a, "55")
        assertEquals(u.hashCode().toString(), IdAliasLogic.idOf(u, emptyList()))
    }
    @Test fun idsStayTheSameAfterAChangeOfServerUserAndPassword() {
        val al = IdAliasLogic.extend(emptyList(), a, b)
        assertEquals(IdAliasLogic.idOf(live(a, "55"), emptyList()), IdAliasLogic.idOf(live(b, "55"), al))
        assertEquals(IdAliasLogic.idOf(movie(a, "7"), emptyList()), IdAliasLogic.idOf(movie(b, "7"), al))
    }
    @Test fun differentTitlesKeepDifferentIds() {
        val al = IdAliasLogic.extend(emptyList(), a, b)
        assertNotEquals(IdAliasLogic.idOf(live(b, "55"), al), IdAliasLogic.idOf(live(b, "56"), al))
    }
    @Test fun aChainOfChangesKeepsTheFirstLoginAsOrigin() {
        val al = IdAliasLogic.extend(IdAliasLogic.extend(emptyList(), a, b), b, c)
        assertEquals(1, al.size)
        assertEquals(a, al[0].orig)
        assertEquals(IdAliasLogic.idOf(live(a, "9"), emptyList()), IdAliasLogic.idOf(live(c, "9"), al))
    }
    @Test fun changingBackToTheOriginalLoginDropsTheAlias() {
        val al = IdAliasLogic.extend(IdAliasLogic.extend(emptyList(), a, b), b, a)
        assertTrue(al.isEmpty())
    }
    @Test fun otherPlaylistsAreNotTouched() {
        val al = IdAliasLogic.extend(emptyList(), a, b)
        val other = XtreamLogic.Acct("http://other.example", "u", "p")
        assertEquals(live(other, "1").hashCode().toString(), IdAliasLogic.idOf(live(other, "1"), al))
    }
    @Test fun sameLoginChangesNothing() {
        assertTrue(IdAliasLogic.extend(emptyList(), a, a).isEmpty())
    }
    @Test fun encodeAndDecodeRoundTrip() {
        val al = IdAliasLogic.extend(emptyList(), a, b)
        assertEquals(al, IdAliasLogic.decode(IdAliasLogic.encode(al)))
    }
    @Test fun damagedTextGivesNoAliases() {
        assertTrue(IdAliasLogic.decode("nope").isEmpty())
        assertTrue(IdAliasLogic.decode(null).isEmpty())
        assertTrue(IdAliasLogic.decode("""[{"cb":"","ob":""},"x"]""").isEmpty())
    }
}
