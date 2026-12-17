package com.ipvio.stream

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StalkerProfileTest {
    private val src = StalkerLogic.Source("http://portal.example/stalker_portal/c/", "00:1A:79:00:00:01")

    @Test fun profileWithRandomCarriesMetricsAndHashes() {
        val q = StalkerLogic.profileExtra(src, "abc123")
        assertTrue(q.contains("&metrics="))
        assertTrue(q.contains("%22random%22%3A%22abc123%22"))
        assertTrue(q.contains("&hw_version_2="))
        assertTrue(q.contains("&prehash="))
        assertTrue(q.contains("&api_signature=263"))
        // Hashes are lower-case hex, 40 characters
        assertTrue(Regex("&prehash=[0-9a-f]{40}").containsMatchIn(q))
        assertTrue(Regex("&hw_version_2=[0-9a-f]{40}").containsMatchIn(q))
    }

    @Test fun profileWithoutRandomStaysTheOldForm() {
        val q = StalkerLogic.profileExtra(src)
        assertFalse(q.contains("metrics"))
        assertTrue(q.contains("&api_signature=262"))
    }

    @Test fun deviceIdIsStillTheUpperCaseSha256OfTheMac() {
        val q = StalkerLogic.profileExtra(src, "r")
        assertTrue(Regex("&device_id=[0-9A-F]{64}&device_id2=[0-9A-F]{64}").containsMatchIn(q))
    }
}
