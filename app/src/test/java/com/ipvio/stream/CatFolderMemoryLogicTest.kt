package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatFolderMemoryLogicTest {
    private val page = "Movies · Categories"
    private val key = CatFolderMemoryLogic.listTitle(page, "EN")

    @Test fun opensRememberedSubgroupAfterTitleWasOpenedFromIt() {
        assertEquals("EN", CatFolderMemoryLogic.folderToRestore(page, "EN", mapOf(key to true), listOf("DE", "EN")))
    }

    @Test fun opensParentGroupWhenNoTitleWasOpened() {
        assertNull(CatFolderMemoryLogic.folderToRestore(page, "EN", emptyMap(), listOf("EN")))
    }

    @Test fun opensParentGroupWhenNothingRemembered() {
        assertNull(CatFolderMemoryLogic.folderToRestore(page, null, mapOf(key to true), listOf("EN")))
    }

    @Test fun ignoresRememberedSubgroupThatNoLongerExists() {
        assertNull(CatFolderMemoryLogic.folderToRestore(page, "EN", mapOf(key to true), listOf("DE")))
    }

    // T-360 (#433): a subgroup opened as a list brings Back into the same folder
    @Test fun opensRememberedSubgroupAfterItsListWasOpened() {
        assertEquals("EN", CatFolderMemoryLogic.folderToRestore(page, "EN", emptyMap(), listOf("DE", "EN"), picked = true))
    }

    @Test fun pickedFlagStillNeedsARememberedFolderThatExists() {
        assertNull(CatFolderMemoryLogic.folderToRestore(page, null, emptyMap(), listOf("EN"), picked = true))
        assertNull(CatFolderMemoryLogic.folderToRestore(page, "EN", emptyMap(), listOf("DE"), picked = true))
    }

    @Test fun followsTheLastOpenedSubgroup() {
        val restore = mapOf(CatFolderMemoryLogic.listTitle(page, "DE") to true)
        assertEquals("DE", CatFolderMemoryLogic.folderToRestore(page, "DE", restore, listOf("DE", "EN")))
        assertNull(CatFolderMemoryLogic.folderToRestore(page, "EN", restore, listOf("DE", "EN")))
    }
}
