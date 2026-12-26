package com.ipvio.stream

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DownloadMoveTreeTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun file(root: File, path: String, text: String) =
        File(root, path).apply { parentFile?.mkdirs(); writeText(text) }

    @Test fun mediaInSubFoldersIsFoundAndCopied() {
        val from = tmp.newFolder("from")
        val to = tmp.newFolder("to")
        file(from, "index.exi", "index")
        file(from, "3/clip.exo", "media")
        val files = DownloadMoveLogic.filesOf(from)
        assertEquals(2, files.size)
        val copies = mutableListOf<File>()
        DownloadMoveLogic.copyTree(from, to, files, copies)
        assertEquals("media", File(to, "3/clip.exo").readText())
        assertEquals("index", File(to, "index.exi").readText())
        assertEquals(2, copies.size)
    }

    @Test fun aMissingFolderHasNoFiles() {
        assertEquals(emptyList<File>(), DownloadMoveLogic.filesOf(File(tmp.root, "nothing")))
    }
}
