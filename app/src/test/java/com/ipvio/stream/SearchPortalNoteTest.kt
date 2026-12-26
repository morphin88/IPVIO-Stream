package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * T-363: the search looks up "the " + text on a Stalker portal too (portals page by name and ignore `search=`), and the
 * hit count says how the portal look-up is going.
 */
class SearchPortalNoteTest {
    private val o = StalkerFindLogic
    private fun rows(block: String) = block.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()
    private fun src(name: String) = java.io.File("src/main/java/com/ipvio/stream/$name").takeIf { it.exists() }?.readText()

    @Test
    fun aTextIsAlsoLookedUpAfterThe() {
        assertEquals(listOf("altrui", "the altrui"), o.portalTexts("altrui"))
    }

    @Test
    fun theLookUpTextsAreTrimmedAndLowerCase() {
        assertEquals(listOf("altrui", "the altrui"), o.portalTexts("  AltRui "))
    }

    @Test
    fun aTextThatStartsWithTheIsLookedUpOnce() {
        assertEquals(listOf("the cage"), o.portalTexts("The Cage"))
    }

    @Test
    fun aWordThatOnlyBeginsLikeTheStillGetsTheVariant() {
        assertEquals(listOf("theo", "the theo"), o.portalTexts("theo"))
    }

    @Test
    fun anEmptyTextIsNotLookedUp() {
        assertEquals(emptyList<String>(), o.portalTexts("   "))
    }

    @Test
    fun aNameStartingWithTheMatchesTheVariantButNotThePlainText() {
        assertTrue(o.matches("The Altruists", "the altrui", prefix = true))
        assertTrue(!o.matches("The Altruists", "altrui", prefix = true))
    }

    @Test
    fun theBinarySearchFindsTheNameDeepInABigCategory() {
        val names = (1..1150).map { "Alpha %04d".format(it) } + (1..400).map { "Zulu %04d".format(it) } + "The Altruists"
        val pages = names.sortedBy { o.key(it) }.chunked(14)
        val order = o.order(pages.first(), pages.last())
        var requests = 0
        val p = o.startPage(pages.size, "the altrui", order, pages.first().first(), pages.last().first()) { requests++; pages[it - 1].first() }
        assertTrue("page found", p != null && pages[p - 1].any { o.matches(it, "the altrui", prefix = true) })
        assertTrue("requests: $requests", requests <= 13)
    }

    @Test
    fun theNoteSaysWhatThePortalLookUpIsDoing() {
        assertEquals("Suche auch auf dem Portal …", o.note(StalkerFindLogic.Phase.RUNNING, 0))
        assertEquals("Portal durchsucht", o.note(StalkerFindLogic.Phase.DONE, 0))
        assertEquals("{0} weitere Titel vom Portal", o.note(StalkerFindLogic.Phase.DONE, 3))
        assertEquals("1 weiterer Titel vom Portal", o.note(StalkerFindLogic.Phase.DONE, 1))
        assertEquals("Portal-Suche nicht fertig – versuch es gleich noch mal", o.note(StalkerFindLogic.Phase.UNFINISHED, 2))
        assertEquals("Portal-Suche geht gleich weiter …", o.note(StalkerFindLogic.Phase.WAITING, 0))
    }

    @Test
    fun anUnfinishedLookUpWaitsWhileRetriesAreLeft() {
        assertEquals(StalkerFindLogic.Phase.WAITING, o.afterUnfinished(2))
        assertEquals(StalkerFindLogic.Phase.WAITING, o.afterUnfinished(1))
        assertEquals(StalkerFindLogic.Phase.UNFINISHED, o.afterUnfinished(0))
    }

    @Test
    fun theBudgetIsFullAgainWhenTheLastRequestLeavesTheWindow() {
        val b = StalkerFindLogic.RequestBudget(60, 120_000)
        assertEquals(0L, b.fullIn(1_000))
        b.spend(40, 10_000)
        b.spend(16, 50_000)
        assertEquals(4, b.left(60_000))
        assertEquals(110_000L, b.fullIn(60_000))
        assertEquals(60, b.left(60_000 + b.fullIn(60_000)))
        assertEquals(0L, b.fullIn(200_000))
    }

    @Test
    fun theSearchScreenRetriesOnlyWhileTheSameTextIsShown() {
        val screen = src("SearchScreen.kt") ?: error("source not found")
        // Inside LaunchedEffect(q): a new text or leaving the screen cancels the wait
        val effect = screen.substringAfter("LaunchedEffect(q) {\n        StalkerFind.typing(q)").substringBefore("val portalNote")
        assertTrue(effect.contains("val wait = StalkerFind.searchFreeInMs() + 1000"))
        assertTrue(effect.contains("delay(wait)"))
        assertTrue(effect.contains("var retries = StalkerFindLogic.SEARCH_RETRIES"))
    }

    @Test
    fun everyNoteIsTranslatedIntoAllLanguages() {
        val r = rows(DictT363)
        val keys = r.map { it[0] }.toSet()
        listOf(
            o.note(StalkerFindLogic.Phase.RUNNING, 0), o.note(StalkerFindLogic.Phase.DONE, 0),
            o.note(StalkerFindLogic.Phase.DONE, 1), o.note(StalkerFindLogic.Phase.UNFINISHED, 0),
            o.note(StalkerFindLogic.Phase.WAITING, 0), o.note(StalkerFindLogic.Phase.DONE, 2),
        ).forEach { assertTrue("no row for: $it", it in keys) }
        r.forEach { row ->
            assertEquals("row: " + row[0], I18nCore.CODES.size, row.size)
            assertTrue("empty text in row: " + row[0], row.all { it.isNotBlank() })
        }
        r.filter { "{0}" in it[0] }.forEach { row -> assertTrue("placeholder lost: " + row[0], row.all { "{0}" in it }) }
    }

    @Test
    fun theEnglishNotesReadAsIntended() {
        val en = rows(DictT363).associate { it[0] to it[1] }
        assertEquals("Searching the portal too …", en["Suche auch auf dem Portal …"])
        assertEquals("Portal searched", en["Portal durchsucht"])
        assertEquals("{0} more titles from the portal", en["{0} weitere Titel vom Portal"])
        assertEquals("1 more title from the portal", en["1 weiterer Titel vom Portal"])
    }

    @Test
    fun theDictionaryIsRegistered() {
        val lang = src("Lang.kt") ?: error("source not found")
        assertTrue(lang.contains("loadT363Texts()"))
    }

    @Test
    fun thePortalSearchLooksUpEveryTextAndMayRunAgainWhenUnfinished() {
        val find = src("StalkerFind.kt") ?: error("source not found")
        assertTrue(find.contains("for (cat in cands) for (t in texts) {"))
        assertTrue(find.contains("val texts = StalkerFindLogic.portalTexts(lower)"))
        assertTrue(find.contains("if (stopped || unfinished) done.remove(\"s|\$u|\$lower\")"))
        // Only a text searched to the end says "Portal searched"; one still running from an earlier call shows no note
        assertTrue(find.contains("if (synchronized(lock) { StalkerFindLogic.coveredBy(lower, complete) }) return SearchResult(StalkerFindLogic.Phase.DONE)"))
        assertTrue(find.contains("if (!once(\"s|\$u|\$lower\")) return none"))
    }

    @Test
    fun theSearchScreenShowsTheNoteOnTheHitCountLine() {
        val screen = src("SearchScreen.kt") ?: error("source not found")
        assertTrue(screen.contains("val running = { portal = q to StalkerFind.SearchResult(StalkerFindLogic.Phase.RUNNING) }"))
        // T-365: the line is drawn by PortalLine, which gets the note after the look-up and adds the clock itself
        assertTrue(screen.contains("portalProgress, portalWait, portalNote,"))
        assertTrue(screen.contains("Text(count + (text?.let { \" · \$it\" } ?: \"\"),"))
    }
}
