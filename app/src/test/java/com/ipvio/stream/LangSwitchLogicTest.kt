package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-590 (S13-16): the language changes only after its dictionary was read, and the last choice wins. */
class LangSwitchLogicTest {
    private val back = ArrayDeque<() -> Unit>()
    private val main = ArrayDeque<() -> Unit>()
    private val log = ArrayList<String>()
    private val switch = LangSwitchLogic({ back.addLast(it) }, { main.addLast(it) })

    private fun choose(code: String) = switch.start(code, { log.add("read $code") }) { log.add("show $code") }

    @Test fun readsInTheBackgroundThenShows() {
        choose("tr")
        assertEquals(emptyList<String>(), log)
        assertEquals("tr", switch.waiting)
        back.removeFirst()()
        assertEquals(listOf("read tr"), log)
        assertEquals("tr", switch.waiting)
        main.removeFirst()()
        assertEquals(listOf("read tr", "show tr"), log)
        assertNull(switch.waiting)
    }

    @Test fun theLastChoiceWinsInAnyOrder() {
        choose("tr"); choose("fr")
        back.removeLast()(); back.removeFirst()()   // the second dictionary is ready first
        while (main.isNotEmpty()) main.removeFirst()()
        assertEquals(listOf("show fr"), log.filter { it.startsWith("show") })
        assertNull(switch.waiting)
    }

    @Test fun aResetInBetweenKeepsItsLanguage() {
        choose("tr")
        switch.cancel()
        back.removeFirst()(); main.removeFirst()()
        assertEquals(listOf("read tr"), log)
        assertNull(switch.waiting)
    }

    @Test fun aFailedReadStillChangesTheLanguage() {
        switch.start("tr", { throw IllegalStateException("test") }) { log.add("show tr") }
        back.removeFirst()(); main.removeFirst()()
        assertEquals(listOf("show tr"), log)
    }
}
