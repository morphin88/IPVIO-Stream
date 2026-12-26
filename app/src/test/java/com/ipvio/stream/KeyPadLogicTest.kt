package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** T-391: number pad for a PIN or a year. */
class KeyPadLogicTest {
    @Test fun keysStandAsOnARemote() {
        val text = KeyPadLogic.ROWS.joinToString("|") { r ->
            r.joinToString("") { when (it) { is KeyPadLogic.Key.Digit -> it.d.toString(); KeyPadLogic.Key.Delete -> "<"; KeyPadLogic.Key.Cancel -> "x" } }
        }
        assertEquals("123|456|789|<0x", text)
    }

    @Test fun takesFourDigitsAndNothingElse() {
        assertEquals("1234", "123456".fold("") { t, d -> KeyPadLogic.add(t, d) })
        assertEquals("1", KeyPadLogic.add("1", 'a'))
    }

    @Test fun numberKeysOfTheRemoteAndTheNumberBlock() {
        assertEquals("0123456789", (7..16).map { KeyPadLogic.digitOf(it) }.joinToString(""))
        assertEquals("0123456789", (144..153).map { KeyPadLogic.digitOf(it) }.joinToString(""))
        for (k in listOf(4, 6, 17, 23, 143, 154)) assertNull("key $k", KeyPadLogic.digitOf(k))
    }
}
