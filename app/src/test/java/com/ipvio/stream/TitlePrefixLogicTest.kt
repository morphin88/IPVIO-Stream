package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

/** T-652: which prefixes "Clean up titles" hides. */
class TitlePrefixLogicTest {
    private fun s(t: String, own: String = "") = TitlePrefixLogic.strip(t, TitlePrefixLogic.own(own))

    @Test fun providerPrefixes() {
        for (p in listOf("DE | ", "NF - ", "DE-DV - ", "DE: ", "|DE| ", "[DE] ", "4K-DE - ", "DE ┃ ", "DE ▎", "VIP| ", "DE | NF - ", "AT: "))
            assertEquals(p, "The Godfather", s(p + "The Godfather"))
    }

    @Test fun realTitlesStay() {
        for (t in listOf("CSI: Miami", "IT - Welcome to Derry", "US - Us", "It: Chapter Two", "WALL-E", "WALL - E", "F1 - The Movie",
            "Mission: Impossible", "9-1-1", "21 | 22", "DE | ", "Up", "Dune (2021)"))
            assertEquals(t, s(t))
    }

    @Test fun ownPrefixes() {
        assertEquals("The Godfather", s("Kino* The Godfather", "Kino*"))
        assertEquals("The Godfather", s("ABC - The Godfather", "VIP, abc -"))
        assertEquals("Dexter", s("Dexter", "DE"))
        assertEquals("Kino*", s("Kino*", "Kino*"))
    }
}
