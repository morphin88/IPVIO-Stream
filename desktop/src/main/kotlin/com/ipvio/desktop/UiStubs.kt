package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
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

/** Boot-time and update scheduling of the TV app (WorkManager); not used on the desktop. */
object Updater {
    fun apply(c: android.content.Context) { }
}

/** Streams marked dead by playback errors; the desktop player does not record them yet. */
object DeadLinks {
    fun isDead(url: String?): Boolean = false
}

/** Update of the Android app; the desktop app updates by a new installer. */
data class UpdateInfo(val code: Long, val name: String, val apkUrl: String, val notes: String)

object AppUpdate {
    var available: UpdateInfo? by mutableStateOf(null)
    @Suppress("UNUSED_PARAMETER")
    suspend fun downloadAndInstall(c: android.content.Context, u: UpdateInfo, status: (String) -> Unit) { }
}

/** New-episode notices of favourite series (the TV app builds them in the background). */
object NewEpisodes {
    val list = androidx.compose.runtime.mutableStateListOf<NewEpisodeLogic.Notice>()
}

/** Phone-remote state of the TV app; there is no phone remote on the desktop. */
object RemoteHub { val active: Boolean = false }
object RemoteUi { var show by mutableStateOf(false) }

/** Sort choices of the TV app's list screens (the German text is the translation key). */
internal val SORTS = listOf("Neu hinzugefügt", "Beliebtheit", "Rating: beste zuerst", "Rating: schwächste zuerst", "Jahr: neueste zuerst", "Jahr: älteste zuerst", "A–Z", "Z–A", "Playlist")

private fun fmt(p: String) = java.text.SimpleDateFormat(p, java.util.Locale.getDefault()).also { it.timeZone = General.zone() }
fun hhmm(sec: Long): String = fmt(SettingsLogic.timePattern(General.timeFmt, General.sys24)).format(java.util.Date(sec * 1000))
fun dayLabel(sec: Long): String = fmt("EE dd.MM.").format(java.util.Date(sec * 1000))

/** Poster and logo images need Coil on the desktop (a new dependency, needs approval); until then a quiet placeholder. */
@androidx.compose.runtime.Composable
fun ArtImage(
    model: String?,
    contentDescription: String?,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    contentScale: androidx.compose.ui.layout.ContentScale = androidx.compose.ui.layout.ContentScale.Fit,
    alignment: androidx.compose.ui.Alignment = androidx.compose.ui.Alignment.Center
) {
    androidx.compose.foundation.layout.Box(modifier)
}

/** Plain version of the TV app's hero button (the real one lives in HomeParts.kt, which needs Coil). */
@androidx.compose.runtime.Composable
fun HeroButton(text: String, icon: AIcon, primary: Boolean, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, h: Int = 50, onClick: () -> Unit) {
    androidx.compose.foundation.text.BasicText(text, modifier.clickable(onClick = onClick))
}
