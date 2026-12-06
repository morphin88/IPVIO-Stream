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
