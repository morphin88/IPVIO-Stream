package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-705 (#620, B-1115): the guided clean-up. */
class TidyLogicTest {
    private val cats = listOf(
        TidyLogic.Category("DE | Sport", "DE", 10, 1), TidyLogic.Category("DE | News", "DE", 5, 0),
        TidyLogic.Category("FR | Sport", "FR", 8, 0), TidyLogic.Category("### 24/7 ###", "", 2, 2),
        TidyLogic.Category("Mixed", "", 4, 0)
    )
    private fun found(
        categories: List<TidyLogic.Category> = cats, duplicates: Int = 3, prefixed: Int = 5, events: Int = 0, noLogo: Int = 1,
        bundleOn: Boolean = false, logosOn: Boolean = true
    ) = TidyLogic.Found(categories, duplicates, prefixed, events, noLogo, bundleOn, false, false, logosOn)

    @Test fun dividers() {
        listOf("##### SPORT #####", "=== DE ===", "★★★★★", "--- ---", "|||").forEach { assertTrue(it, TidyLogic.isDivider(it)) }
        listOf("Sport 1", "A-B", "beIN SPORTS", "*VIP* Cinema", "24/7", "").forEach { assertFalse(it, TidyLogic.isDivider(it)) }
    }

    @Test fun onlyTheStepsThatApply() {
        assertEquals(listOf(TidyLogic.Step.COUNTRIES, TidyLogic.Step.EMPTY, TidyLogic.Step.NAMES, TidyLogic.Step.DUPLICATES), TidyLogic.steps(found()))
        assertEquals(listOf(TidyLogic.Step.NAMES), TidyLogic.steps(found(categories = listOf(cats[0]), bundleOn = true)))
        assertTrue(TidyLogic.steps(found(categories = emptyList(), duplicates = 0, prefixed = 0, noLogo = 0)).isEmpty())
    }

    @Test fun categoriesWithoutACountryStay() {
        assertEquals(listOf("DE" to 2, "FR" to 1), TidyLogic.countries(cats))
        assertEquals(listOf("FR | Sport", "### 24/7 ###"), TidyLogic.toHide(cats, setOf("FR", ""), hideEmpty = true))
        assertEquals(listOf("FR | Sport"), TidyLogic.toHide(cats, setOf("FR", ""), hideEmpty = false))
    }

    @Test fun whatWasDoneIsKeptForUndo() {
        val d = TidyLogic.Done(listOf("FR | Sport"), setOf(TidyLogic.Step.DUPLICATES))
        val back = TidyLogic.decode(TidyLogic.encode(d))!!
        assertEquals(d.hidden, back.hidden)
        assertEquals(d.switches, back.switches)
        assertNull(TidyLogic.decode(""))
        assertNull(TidyLogic.decode(TidyLogic.encode(TidyLogic.Done(emptyList(), emptySet()))))
    }
}
