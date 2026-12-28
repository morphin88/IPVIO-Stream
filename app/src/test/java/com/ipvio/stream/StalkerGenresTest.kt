package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Test

class StalkerGenresTest {
    @Test fun listsOnlyGenresWithoutChannels() {
        assertEquals(listOf("7", "9"), StalkerLogic.genresWithoutChannels(listOf("*", "1", "7", "", "9"), setOf("1", "2")))
    }

    @Test fun nothingMissingGivesEmptyList() {
        assertEquals(emptyList<String>(), StalkerLogic.genresWithoutChannels(listOf("1", "2"), setOf("1", "2")))
    }
}
