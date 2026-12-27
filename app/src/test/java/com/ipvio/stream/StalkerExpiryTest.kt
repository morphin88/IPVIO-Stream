package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StalkerExpiryTest {
    @Test fun blockedProfileWithPastDateGivesTheReason() {
        assertEquals("subscription expired 2024-02-01", StalkerLogic.expiredNote(1, "2024-02-01", "2026-12-27"))
    }

    @Test fun dateWithTimeIsCutToTheDay() {
        assertEquals("subscription expired 2024-02-01", StalkerLogic.expiredNote(1, "2024-02-01 23:59:59", "2026-12-27"))
    }

    @Test fun activeProfileGivesNoReason() {
        assertNull(StalkerLogic.expiredNote(0, "2024-02-01", "2026-12-27"))
    }

    @Test fun futureOrMissingDateGivesNoReason() {
        assertNull(StalkerLogic.expiredNote(1, "2027-01-01", "2026-12-27"))
        assertNull(StalkerLogic.expiredNote(1, "", "2026-12-27"))
        assertNull(StalkerLogic.expiredNote(1, "0000-00-00 00:00:00", "2026-12-27"))
        assertNull(StalkerLogic.expiredNote(1, "never", "2026-12-27"))
    }

    @Test fun reasonFitsTheTranslatedPortalMessage() {
        val reason = StalkerLogic.expiredNote(1, "2024-02-01", "2026-12-27")!!
        val de = "Das Portal hat keine Sender geliefert ($reason). MAC-Adresse und Abo beim Anbieter prüfen."
        Lang.registerDictionaries()
        val en = I18nCore.translate(de, I18nCore.CODES.indexOf("en"))
        assertEquals("The portal returned no channels (subscription expired 2024-02-01). Check the MAC address and subscription with your provider.", en)
    }
}
