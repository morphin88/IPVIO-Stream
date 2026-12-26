package com.ipvio.stream

import org.junit.Assert.*
import org.junit.Test

class MetaFileLogicTest {
    @Test fun metadataOfAnotherTitleWithTheSameHashIsNotUsed() {
        assertEquals("Aa".hashCode(), "BB".hashCode())
        assertFalse(MetaFileLogic.belongs("Aa", "BB"))
        assertTrue(MetaFileLogic.belongs("BB", "BB"))
    }

    @Test fun olderFilesWithoutATitleAreStillUsed() {
        assertTrue(MetaFileLogic.belongs(null, "BB"))
    }
}
