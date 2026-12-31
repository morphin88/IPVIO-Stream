package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-735 (B-1147): texts of "Connect when the app starts". */
class DictT735Test {
    private val rows = DictT735.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theKeysOfTheCodeHaveTheirRows() =
        assertEquals(listOf(VPN_AUTO_TITLE, VPN_AUTO_DESC, VPN_START_FAILED), rows.map { it[0] })
}
