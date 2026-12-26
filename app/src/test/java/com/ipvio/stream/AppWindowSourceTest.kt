package com.ipvio.stream

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-391: a dialog or menu of its own starts with the density and text direction of the system. [AppDialog] and [AppPopup] take over the app's, so nothing else opens a window. */
class AppWindowSourceTest {
    @Test fun onlyAppWindowOpensDialogsAndPopups() {
        val dir = listOf("src/main/java/com/ipvio/stream", "app/src/main/java/com/ipvio/stream").map(::File).first { it.isDirectory }
        val files = dir.listFiles { f -> f.extension == "kt" }!!
        assertTrue(files.size > 100)
        val call = Regex("""(?<![\w])(Dialog|Popup)\((onDismissRequest|popupPositionProvider|alignment)""")
        assertEquals(listOf("AppWindow.kt"), files.filter { call.containsMatchIn(it.readText()) }.map { it.name })
    }
}
