package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-736 (B-1148): texts of the VPN warning. */
class DictT736Test {
    private val rows = DictT736.lineSequence().filter { it.isNotBlank() }.map { it.split("¦") }.toList()

    @Test fun everyRowHasAllLanguages() {
        rows.forEach { r ->
            assertEquals("row: " + r[0], I18nCore.CODES.size, r.size)
            assertTrue("empty text in row: " + r[0], r.all { it.isNotBlank() })
        }
    }

    @Test fun theKeysOfTheCodeHaveTheirRows() = assertEquals(
        listOf(VPN_GONE_TITLE, VPN_GONE_TEXT, VPN_SILENT_TITLE, VPN_SILENT_TEXT, VPN_RECONNECT, VPN_NO_SERVER_NAME),
        rows.map { it[0] }
    )
}
