package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.font.FontFamily

/**
 * Desktop stand-ins for TV-app singletons that the shared UI files read. They are replaced by the real files, one by
 * one, as the settings and library layers are ported (T-079 stage 2). Not Android code.
 */
object DevicePerf {
    /** The TV app lowers visual effects on weak boxes; a PC needs none. */
    val reduceVisuals: Boolean = false
}

object General {
    /** Language code of the UI; empty means "follow the system". */
    var lang by mutableStateOf("")
    fun fontFamily(): FontFamily? = null
}

/** The TV app's background-work helpers; the shared Stalker code only needs the error guard. */
object BgWork {
    val guard = kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> }
}

/** The TV app's diagnostics log; on the desktop the notes are dropped. */
object Diag {
    fun note(msg: String) { }
}

/** Sidebar settings read by the shared layout code; the real object arrives with Sidebar.kt in stage 2. */
object SidebarPrefs {
    var labels by mutableStateOf(false)
}
