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

/** The TV app's background-work helpers; the shared Stalker code only needs the error guard. */
object BgWork {
    val guard = kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> }
}

/** The TV app's diagnostics log; on the desktop the notes are dropped. */
object Diag {
    fun note(msg: String) { }
}

/** Single profile on the desktop: the TV app's profile switch restarts the Android process, which does not apply here. */
object Profiles {
    val active: Int = 0
    fun scopedName(name: String, id: Int = 0) = name
    fun sp(c: android.content.Context, name: String): android.content.SharedPreferences = c.getSharedPreferences(name, android.content.Context.MODE_PRIVATE)
}

/** Class referenced by name by [General]'s boot receiver; never started on the desktop. */
class MainActivity

/** Reminders of the TV app (alarms and notifications); the desktop list is empty until they are ported. */
object Reminders {
    val list: List<Reminder> = emptyList()
}
