package com.ipvio.stream

import com.ipvio.stream.SmartCatLogic.ListState
import com.ipvio.stream.SmartCatLogic.Mark
import com.ipvio.stream.SmartCatLogic.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-276a. The genres, languages and countries of the example titles are the real TMDB values. */
class SmartCatLogicTest {
    private val day = 24L * 3600 * 1000

    // ---- Anime ----

    @Test
    fun animeNeedsAnimationAndJapan() {
        assertTrue(SmartCatLogic.isAnime(listOf(14, 12, 16, 10751), "ja", listOf("JP"), false))   // Spirited Away
        assertTrue(SmartCatLogic.isAnime(listOf(878, 16), "ja", emptyList(), false))              // Akira, country not loaded yet
        assertTrue(SmartCatLogic.isAnime(listOf(16), "en", listOf("JP"), false))
        assertFalse(SmartCatLogic.isAnime(listOf(28, 18), "ja", listOf("JP"), false))             // Seven Samurai: live action
        assertFalse(SmartCatLogic.isAnime(listOf(16, 35, 10751), "en", listOf("US"), false))      // Toy Story
        assertFalse(SmartCatLogic.isAnime(listOf(16), "en", emptyList(), false))
    }

    @Test
    fun animeListCountsOnlyForAnimation() {
        assertTrue(SmartCatLogic.isAnime(listOf(16, 10765), "en", listOf("US"), true))
        assertFalse(SmartCatLogic.isAnime(listOf(18), "en", listOf("US"), true))
        // A Western cartoon made with a Japanese studio
        assertFalse(SmartCatLogic.isAnime(listOf(16, 10751), "en", listOf("US", "JP"), false))
    }

    // ---- Age ----

    @Test
    fun germanRatingsAreTakenAsTheyAre() {
        for (n in listOf(0, 6, 12, 16, 18)) assertEquals(n, SmartCatLogic.ageOf("DE", "$n"))
        assertEquals(12, SmartCatLogic.ageOf("DE", " FSK 12 "))
    }

    @Test
    fun otherStepsCountAsTheStricterOne() {
        assertEquals(12, SmartCatLogic.ageOf("NL", "9"))
        assertEquals(12, SmartCatLogic.ageOf("ES", "7"))
        assertEquals(12, SmartCatLogic.ageOf("GB", "12A"))
        assertEquals(16, SmartCatLogic.ageOf("GB", "15"))
        assertEquals(18, SmartCatLogic.ageOf("BR", "18+"))
        assertEquals(0, SmartCatLogic.ageOf("GB", "U"))
        assertEquals(6, SmartCatLogic.ageOf("GB", "PG"))
    }

    @Test
    fun unknownRatingIsNotAnAge() {
        for (c in listOf(null, "", "NR", "Not Rated", "99", "ABC 12 X")) assertNull(c, SmartCatLogic.ageOf("DE", c))
        assertNull(SmartCatLogic.ageOf("US", "12"))
        assertNull(SmartCatLogic.age(emptyMap(), "DE"))
    }

    @Test
    fun ownCountryFirstThenUs() {
        assertEquals(6, SmartCatLogic.age(mapOf("DE" to "6", "US" to "PG-13"), "DE"))
        assertEquals(12, SmartCatLogic.age(mapOf("US" to "PG-13"), "DE"))
        assertEquals(16, SmartCatLogic.age(mapOf("DE" to "?", "US" to "TV-14"), "DE"))
        assertNull(SmartCatLogic.age(mapOf("GB" to "U"), "DE"))
    }

    // ---- Kids ----

    private fun kids(genres: List<Int>, age: Int?, limit: Int = 6, unrated: Boolean = false, blocked: Boolean = false) =
        SmartCatLogic.isKids(genres, age, limit, unrated, blocked)

    @Test
    fun kidsFollowsTheAgeSetting() {
        val family = listOf(35, 10751)   // Home Alone
        assertTrue(kids(family, 6))
        assertFalse(kids(family, 12))
        assertTrue(kids(family, 12, limit = 12))
        assertFalse(kids(family, 6, limit = 0))
        assertTrue(SmartCatLogic.AGE_DEFAULT in SmartCatLogic.AGE_STEPS)
    }

    @Test
    fun unratedStaysOutUnlessSwitchedOn() {
        assertFalse(kids(listOf(16, 10751), null, limit = 16))
        assertTrue(kids(listOf(16, 10751), null, unrated = true))
    }

    @Test
    fun kidsNeedsAFittingGenre() {
        assertFalse(kids(listOf(18), 0, limit = 16))
        assertFalse(kids(listOf(27, 16), 0, limit = 16, unrated = true))
        assertTrue(kids(listOf(10762), 0))
        assertFalse(kids(listOf(16, 35, 10402), 0, limit = 16, blocked = true))   // adult animation
    }

    @Test
    fun aRatedTitleIsNeverAboveTheLimit() {
        for (limit in SmartCatLogic.AGE_STEPS) for (age in listOf(0, 6, 12, 16, 18)) for (u in listOf(true, false))
            assertEquals(age <= limit, kids(listOf(10751), age, limit, u))
    }

    // ---- Marks ----

    @Test
    fun markByHandWins() {
        assertTrue(SmartCatLogic.effective(false, Mark.IN))
        assertFalse(SmartCatLogic.effective(true, Mark.OUT))
        assertTrue(SmartCatLogic.effective(true, Mark.AUTO))
        for (m in Mark.values()) assertEquals(m, Mark.of(m.code))
        assertEquals(Mark.AUTO, Mark.of(99))
    }

    // ---- Titles and rows ----

    @Test
    fun titlesInListOrderEachOnce() {
        val lib = mapOf(1 to listOf("A 4K", "A HD"), 3 to listOf("C"), 9 to listOf("not in list"))
        assertEquals(listOf("C", "A 4K"), SmartCatLogic.titles(listOf(3, 2, 1, 3), lib) { it.substringBefore(' ') })
        assertFalse(SmartCatLogic.shown(7))
        assertTrue(SmartCatLogic.shown(8))
    }

    @Test
    fun dailyRowsGiveEveryCollectionATurn() {
        val keys = CollectionRules.GENERAL.map { it.key }
        assertEquals(SmartCatLogic.dailyRows(keys, 20_000), SmartCatLogic.dailyRows(keys, 20_000))
        assertEquals(keys.toSet(), (0L until 11L).flatMap { SmartCatLogic.dailyRows(keys, 20_000 + it) }.toSet())
        assertEquals(5, SmartCatLogic.dailyRows(keys, -3).toSet().size)
        assertEquals(listOf("x"), SmartCatLogic.dailyRows(listOf("x"), 5))
        assertTrue(SmartCatLogic.dailyRows(emptyList(), 5).isEmpty())
    }

    // ---- Loading ----

    private val two = CollectionRules.LISTS.filter { it.key == "slasher" || it.key == "foundfootage" }

    /** Loads until nothing is left, with [total] pages per list; returns the steps and the final states. */
    private fun run(start: List<ListState>, now: Long, total: Int): Pair<List<Step>, List<ListState>> {
        val st = start.associateBy { it.key to it.isTv }.toMutableMap()
        val steps = ArrayList<Step>()
        while (steps.size < 1000) {
            val s = SmartCatLogic.next(st.values, now, two) ?: break
            steps.add(s)
            st[s.key to s.isTv] = ListState(s.key, s.isTv, 1, s.page, total, now)
        }
        return steps to st.values.toList()
    }

    @Test
    fun everyListGetsItsFirstPagesBeforeTheRest() {
        val (steps, _) = run(emptyList(), 0, total = 40)
        assertEquals(3 * SmartCatLogic.MAX_PAGES, steps.size)   // slasher movies and series, found footage movies
        assertTrue(steps.take(15).all { it.page <= SmartCatLogic.FIRST_PAGES })
        assertTrue(steps.drop(15).all { it.page > SmartCatLogic.FIRST_PAGES })
        assertEquals(steps.size, steps.toSet().size)
        assertTrue(steps.none { it.restart })
    }

    @Test
    fun theAgeRatingsWaitOnlyForTheFirstPagesAndTheWholeBlocklist() {
        val block = CollectionRules.ADULT_ANIMATION_LIST
        val lists = CollectionRules.LISTS.filter { it.key == "slasher" || it.key == block }
        val st = HashMap<Pair<String, Boolean>, ListState>()
        fun load(beforeAges: Boolean): List<Step> {
            val steps = ArrayList<Step>()
            while (steps.size < 1000) {
                val s = SmartCatLogic.next(st.values, 0, lists, beforeAges = beforeAges) ?: break
                steps.add(s)
                val version = lists.first { it.key == s.key }.version
                st[s.key to s.isTv] = ListState(s.key, s.isTv, version, s.page, 40, 0)
            }
            return steps
        }
        val before = load(beforeAges = true)
        val sides = st.keys.groupBy { it.first }.mapValues { it.value.size }
        assertEquals(SmartCatLogic.MAX_PAGES * sides.getValue(block), before.count { it.key == block })
        assertEquals(SmartCatLogic.FIRST_PAGES * sides.getValue("slasher"), before.count { it.key == "slasher" })
        val after = load(beforeAges = false)
        assertTrue(after.isNotEmpty())
        assertTrue(after.all { it.key == "slasher" && it.page > SmartCatLogic.FIRST_PAGES })
    }

    @Test
    fun shortAndEmptyListsEndEarly() {
        assertEquals(3 * 2, run(emptyList(), 0, total = 2).first.size)
        assertEquals(3, run(emptyList(), 0, total = 0).first.size)
    }

    @Test
    fun freshListsNeedNoRequestAndOldOnesStartAgain() {
        val (_, done) = run(emptyList(), 1_000 * day, total = 2)
        assertNull(SmartCatLogic.next(done, 1_029 * day, two))
        assertNull(SmartCatLogic.next(done, 5 * day, two))      // clock of the box set back
        val s = SmartCatLogic.next(done, 1_030 * day, two)!!
        assertEquals(1, s.page)
        assertTrue(s.restart)
    }

    @Test
    fun anInterruptedLoadContinuesWhereItStopped() {
        val st = listOf(ListState("foundfootage", false, 1, 3, 30, 0), ListState("slasher", false, 1, 5, 30, 0), ListState("slasher", true, 1, 1, 1, 0))
        assertEquals(Step("foundfootage", false, 4, false), SmartCatLogic.next(st, day, two))
    }

    @Test
    fun changedRuleLoadsTheListAgain() {
        val (_, done) = run(emptyList(), 0, total = 1)
        val changed = two.map { if (it.key == "slasher") it.copy(version = 2) else it }
        assertEquals(Step("slasher", false, 1, true), SmartCatLogic.next(done, 0, changed))
    }

    @Test
    fun requestLimitStaysBelowThePlan() {
        assertTrue(SmartCatLogic.maxRequests() <= 2_950)
        assertEquals(3 * SmartCatLogic.MAX_PAGES, SmartCatLogic.maxRequests(two))
    }

    @Test
    fun genreCollectionsAreRankedByVotesOnTheDevice() {
        val metas = listOf(Triple(1, listOf(35, 27), 10), Triple(2, listOf(35), 99), Triple(3, listOf(27, 35, 18), 50), Triple(-1, listOf(27, 35), 70), Triple(3, listOf(27, 35), 50))
        val rule = CollectionRules.GENERAL.first { it.key == "horrorcomedy" }.movie!!
        assertEquals(listOf(3, 1), SmartCatLogic.localIds(metas, rule, { it.first }, { it.second }, { it.third }))
        val many = List(700) { Triple(it + 1, listOf(27, 35), it) }
        assertEquals(500, SmartCatLogic.localIds(many, rule, { it.first }, { it.second }, { it.third }).size)
    }

    @Test
    fun aMixedRowTakesTurns() {
        assertEquals(listOf("a", "x", "b", "c"), SmartCatLogic.mix(listOf("a", "b", "c"), listOf("x")))
        assertEquals(listOf("x", "y"), SmartCatLogic.mix(emptyList(), listOf("x", "y")))
    }

    @Test
    fun progressCountsListsThatCanBeUsed() {
        val lists = CollectionRules.LISTS.filter { it.key in setOf("slasher", "foundfootage") }   // 2 types + movies only
        assertEquals(0 to 3, SmartCatLogic.progress(emptyList(), lists))
        val st = listOf(
            SmartCatLogic.ListState("slasher", false, 1, 5, 40, 1L), SmartCatLogic.ListState("slasher", true, 1, 1, 1, 1L),
            SmartCatLogic.ListState("foundfootage", false, 1, 4, 40, 1L)
        )
        assertEquals(2 to 3, SmartCatLogic.progress(st, lists))
        assertEquals(1 to 3, SmartCatLogic.progress(st.map { if (it.isTv) it.copy(version = 0) else it }, lists))
    }
}
