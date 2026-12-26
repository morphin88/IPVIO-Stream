package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** TMDB matching: the right hit instead of blindly the first (the "Game of Thrones" case). */
class MatchLogicTest {
    private fun c(id: Int, name: String, orig: String = name, year: String? = null, votes: Int = 0) =
        MatchLogic.Candidate(id, name, orig, year, votes)

    @Test fun suchtitelOhneSprachkennung() {
        assertEquals("Game of Thrones", MatchLogic.searchTitle("DE - Game of Thrones"))
        assertEquals("Game of Thrones", MatchLogic.searchTitle("|DE| Game of Thrones"))
        assertEquals("Game of Thrones", MatchLogic.searchTitle("[GER] Game of Thrones"))
        assertEquals("Haus des Geldes", MatchLogic.searchTitle("DE: Haus des Geldes"))
        assertEquals("Game of Thrones", MatchLogic.searchTitle("Game of Thrones"))
        assertEquals("The Office", MatchLogic.searchTitle("The Office"))          // "The" is not a language
        assertEquals("Up - Oben", MatchLogic.searchTitle("Up - Oben"))           // "Up" is not a language
        assertEquals("DE", MatchLogic.searchTitle("DE"))                          // never empty
    }

    @Test fun gleichnamigerTrefferGewinntGegenBeliebtenAbleger() {
        val res = listOf(
            c(250000, "A Knight of the Seven Kingdoms", votes = 900),
            c(1399, "Game of Thrones", votes = 25000),
            c(1400, "Game of Thrones: Conquest & Rebellion", votes = 40)
        )
        assertEquals(1399, MatchLogic.pick("DE - Game of Thrones", null, res)!!.id)
    }

    @Test fun ohneGleichnamigenBleibtDerErsteTreffer() {
        val res = listOf(c(1, "La casa de papel"), c(2, "Money Heist Korea"))
        assertEquals(1, MatchLogic.pick("Haus des Geldes", null, res)!!.id)
        assertNull(MatchLogic.pick("x", null, emptyList()))
    }

    @Test fun originalnameUndJahrZaehlen() {
        val res = listOf(c(10, "Der Pate", "The Godfather", "1972", 100), c(11, "Der Pate", "The Godfather", "1990", 5000))
        assertEquals(10, MatchLogic.pick("The Godfather", 1972, res)!!.id)
        assertEquals(11, MatchLogic.pick("The Godfather", null, res)!!.id)       // without year: more votes
        assertTrue(MatchLogic.sameTitle("Amélie", "Amelie"))
        assertTrue(MatchLogic.sameTitle("Fast & Furious", "Fast and Furious"))
    }

    @Test fun staffelnPassen() {
        assertFalse(MatchLogic.seasonsFit(8, 1))    // playlist has 8 seasons, hit only 1 → wrong hit
        assertTrue(MatchLogic.seasonsFit(8, 8))
        assertTrue(MatchLogic.seasonsFit(0, 1))     // unknown
        assertTrue(MatchLogic.seasonsFit(3, 0))
    }

    @Test fun trailingYear_splitsTheYearOffTheEnd() {
        assertEquals("Tulsa King" to 2022, MatchLogic.trailingYear("Tulsa King 2022"))
        assertEquals("Tulsa King" to 2022, MatchLogic.trailingYear("Tulsa King (2022)"))
        assertEquals("The Office" to 2005, MatchLogic.trailingYear("The Office - 2005"))
    }

    @Test fun trailingYear_leavesOtherTitlesAlone() {
        assertEquals(null, MatchLogic.trailingYear("1917"))
        assertEquals(null, MatchLogic.trailingYear("Blade Runner 2049"))
        assertEquals(null, MatchLogic.trailingYear("Apollo 13"))
        assertEquals(null, MatchLogic.trailingYear("Game of Thrones"))
    }

    @Test fun sameTitle_ignoresAYearAtTheEndOfThePlaylistTitle() {
        assertEquals(true, MatchLogic.sameTitle("Tulsa King 2022", "Tulsa King"))
        assertEquals(false, MatchLogic.sameTitle("Tulsa Kings 2022", "Tulsa King"))
    }

    @Test fun searchTitle_removesABareUpperCaseEndCode() {
        assertEquals("The Godfather", MatchLogic.searchTitle("The Godfather DE"))
        assertEquals("Der Pate", MatchLogic.searchTitle("Der Pate DE"))
        assertEquals("Dark", MatchLogic.searchTitle("Dark EN"))
        assertEquals("Money Heist", MatchLogic.searchTitle("Money Heist ES"))
        assertEquals("Mission: Impossible", MatchLogic.searchTitle("Mission: Impossible IT"))
        assertEquals("The Godfather", MatchLogic.searchTitle("The Godfather - DE"))
        assertEquals("The Godfather", MatchLogic.searchTitle("DE - The Godfather DE"))
        assertEquals("Haus des Geldes", MatchLogic.searchTitle("Haus des Geldes GER"))
    }

    @Test fun searchTitle_keepsTitlesWithoutABareEndCode() {
        assertEquals("Among Us", MatchLogic.searchTitle("Among Us"))             // word, not upper case
        assertEquals("AMONG US", MatchLogic.searchTitle("AMONG US"))             // rest all upper case
        assertEquals("THE GODFATHER DE", MatchLogic.searchTitle("THE GODFATHER DE"))
        assertEquals("Kill Bill Vol 2", MatchLogic.searchTitle("Kill Bill Vol 2"))
        assertEquals("Wonder Woman 1984", MatchLogic.searchTitle("Wonder Woman 1984"))
        assertEquals("Tulsa King 2022", MatchLogic.searchTitle("Tulsa King 2022"))
        assertEquals("Dark", MatchLogic.searchTitle("Dark"))
        assertEquals("DE", MatchLogic.searchTitle("DE"))                         // single word
        assertEquals("The Godfather De", MatchLogic.searchTitle("The Godfather De"))  // not upper case
        assertEquals("The Godfather XYZ", MatchLogic.searchTitle("The Godfather XYZ")) // unknown code
        assertEquals("The Godfather [DE]", MatchLogic.searchTitle("The Godfather [DE]")) // tagged: not bare
        assertEquals("The Office", MatchLogic.searchTitle("The Office (UK)"))    // country rule from T-067 unchanged
    }

    @Test fun sameTitle_ignoresABareEndCode() {
        assertTrue(MatchLogic.sameTitle("The Godfather DE", "The Godfather", "The Godfather"))
        assertTrue(MatchLogic.sameTitle("Der Pate DE", "Der Pate"))
        assertFalse(MatchLogic.sameTitle("Among Us", "Among"))
        assertTrue(MatchLogic.sameTitle("Among Us", "Among Us"))
    }

    @Test fun pick_findsTheExactHitForATitleWithAnEndCode() {
        val res = listOf(c(1, "The Godfather Part II", year = "1974"), c(238, "The Godfather", year = "1972", votes = 9000))
        assertEquals(238, MatchLogic.pick("The Godfather DE", null, res)!!.id)
    }

    // T-539 (#373): names with Arabic letters that TMDB does not know as a whole

    private fun names(t: String) = MatchLogic.retries(t).map { it.title }

    @Test fun dubbedOrSubtitledNoteIsLeftOut() {
        assertEquals(listOf("squid game"), names("squid game - مترجم بالانجليزية"))
        assertEquals(listOf("the thundermans: undercover"), names("the thundermans: undercover غير مترجم"))
        assertEquals(listOf("gülperi"), names("gülperi-مدبلج"))
    }

    @Test fun twoLanguageNamesAreSearchedSideBySideLatinFirst() {
        assertEquals(listOf("mr. magoo -السيد ماجو", "mr. magoo", "السيد ماجو"), names("mr. magoo -السيد ماجو مدبلج"))
        assertEquals(
            listOf("öyle bir geçer zaman ki", "علي مر الزمان"),
            names("علي مر الزمان - öyle bir geçer zaman ki")
        )
        assertEquals(listOf("saber rider", "حماه الكواكب"), names("saber rider حماه الكواكب"))
        assertEquals(listOf("yakamoz s-245", "الغواصة"), MatchLogic.halves("yakamoz s-245 - الغواصة"))
    }

    @Test fun aYearGoesWithEveryRetry() {
        val r = MatchLogic.retries("the jungle book - كتاب الأدغال مدبلج 1967")
        assertEquals(MatchLogic.Retry("the jungle book", 1967, half = true), r[1])
        assertTrue(r.all { it.year == 1967 })
        // a year before the note, or a number that belongs to the name: the whole name is tried first
        assertEquals(
            listOf(MatchLogic.Retry("wonder woman 1984", null), MatchLogic.Retry("wonder woman", 1984)),
            MatchLogic.retries("wonder woman 1984 مدبلج")
        )
    }

    @Test fun otherNamesGetNoRetry() {
        assertTrue(MatchLogic.retries("Stranger Things").isEmpty())
        assertTrue(MatchLogic.retries("Dune 2021").isEmpty())
        assertTrue(MatchLogic.retries("الزوجة الأولى").isEmpty())
        assertTrue(MatchLogic.retries("الزوبعة 1977").isEmpty())
        assertTrue(MatchLogic.retries("مترجم").isEmpty())                        // never empty
        assertTrue(MatchLogic.halves("دورة html5 وcss3 للمبتدئين").isEmpty())    // the script changes more than once
    }

    @Test fun oneSideNeedsAHitOfItsOwnName() {
        val all = MatchLogic.retries("oscar 2025 - حفل توزيع جوائز الأوسكار")
        val latin = all.first { it.half }
        assertNull(MatchLogic.pickRetry(all, latin, null, listOf(c(1, "Oscar and Lucinda", votes = 50))))
        assertEquals(2, MatchLogic.pickRetry(all, latin, null, listOf(c(1, "Oscar and Lucinda"), c(2, "Oscar")))!!.id)
        // the other side's name counts too (TMDB may answer in that language)
        val two = MatchLogic.retries("mr. magoo -السيد ماجو")
        assertEquals(3, MatchLogic.pickRetry(two, two.first { it.half }, null, listOf(c(3, "السيد ماجو")))!!.id)
        // the name without its note is a whole name: the first hit is taken as for any title
        val whole = MatchLogic.retries("squid game - مترجم")
        assertEquals(4, MatchLogic.pickRetry(whole, whole[0], null, listOf(c(4, "Something Else")))!!.id)
    }

    @Test fun storedMissIsSearchedAgainOnlyWhenThereIsSomethingNewToAsk() {
        assertTrue(MatchLogic.missStands("SERIES|stranger things|0", version = 2, current = 3))
        assertTrue(MatchLogic.missStands("SERIES|الزوجة الأولى|0", version = 2, current = 3))
        assertFalse(MatchLogic.missStands("SERIES|squid game - مترجم|0", version = 2, current = 3))
        assertTrue(MatchLogic.missStands("SERIES|squid game - مترجم|0", version = 3, current = 3))
        assertFalse(MatchLogic.missStands("SERIES|stranger things|0", version = 1, current = 3))
    }
}
