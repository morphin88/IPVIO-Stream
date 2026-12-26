package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemotePageCodeTest {
    @Test fun oneRequestChecksTheCodeAndARefusedOneLeavesTheAddress() {
        for (li in listOf(0, 1, 9)) {
            val p = RemoteLogic.page(li)
            assertTrue("$li", p.contains("if(chk)return chk.then(go);"))
            assertTrue("$li", p.contains("if(code&&code===badCode){dropCode();return ask(true).then(go)}"))
            assertTrue("$li", p.contains("s.delete('code')"))
            assertFalse("$li", p.contains("kbBad"))
            // Every quiet or automatic call goes through req(); only actions of the user use fetch themselves
            assertFalse("$li", p.contains("fetch('/api/input"))
        }
    }

    @Test fun onlyCallsOfTheUserCloseTheQrCard() {
        for (n in listOf("state", "input", "quick")) assertFalse(n, RemoteLogic.closesCard(n))
        for (n in listOf("ckeys", "search", "browse", "play", "key", "pls")) assertTrue(n, RemoteLogic.closesCard(n))
    }

    @Test fun movingInsideAPartOfTheListLosesTheOwnOrderOfTheRest() {
        // S15-04: why the phone must move inside the whole list of the database
        val all = listOf("A", "B", "C", "D")
        val inMemory = listOf("A", "C")
        val before = CatOrderLogic.apply(all, CatOrderLogic.OWN, CatOrderLogic.move(inMemory, "C", -1))
        val now = CatOrderLogic.apply(all, CatOrderLogic.OWN, CatOrderLogic.move(all, "C", -1))
        assertEquals(listOf("C", "A", "B", "D"), before)
        assertEquals(listOf("A", "C", "B", "D"), now)
    }
}
