package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-737 (B-1149): texts of the VPN kill switch. */
class DictT737Test {
    private val rows = DictT737.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theKeysOfTheCodeHaveTheirRows() = assertEquals(
        listOf(VPN_HINT, VPN_KILL_TITLE, VPN_KILL_DESC, VPN_BLOCKED_TITLE, VPN_BLOCKED_TEXT, VPN_CONTINUE, VPN_PARTIAL),
        rows.map { it[0] }
    )
}
