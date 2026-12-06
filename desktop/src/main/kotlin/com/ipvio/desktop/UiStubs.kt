package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.font.FontFamily

/**
 * Desktop stand-ins for TV-app singletons that the shared UI files read. They are replaced by the real files, one by
 * one, as the settings and library layers are ported (T-079 stage 2). Not Android code.
 */
object DevicePerf {
    /** Desktop PCs are treated as a normal device (no reduced visuals); the profile comes from the shared logic. */
    val profile = DevicePerfLogic.profile(DevicePerfLogic.AUTO, 1)
    val reduceVisuals: Boolean get() = profile.reduceVisuals
}

/** The TV app's background-work helpers; the shared Stalker code only needs the error guard. */
object BgWork {
    val guard = kotlinx.coroutines.CoroutineExceptionHandler { _, _ -> }
    val io = kotlinx.coroutines.Dispatchers.IO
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
    fun schedule(c: android.content.Context) { }
}

/** Build fields of the Android app; the desktop app has no API keys of its own (the user adds them in the settings). */
object BuildConfig {
    const val TMDB_KEY = ""
    const val OMDB_KEY = ""
    const val VERSION_NAME = "desktop"
}

/** Subtitle service checks of the TV app (Media3 based); not available on the desktop yet. */
object SubSearch {
    suspend fun checkOs(key: String): String? = null
    suspend fun checkSd(key: String): String? = null
}
object ProviderInfo { suspend fun fetch(ctx: android.content.Context, i: Item): Meta? = null }
object Mem { fun heapTight(limit: Double = 0.75): Boolean { val r = Runtime.getRuntime(); return (r.totalMemory() - r.freeMemory()).toDouble() / r.maxMemory() > limit } }
object Boomer { fun isOn(c: android.content.Context): Boolean = false }
object DownloadStore { fun hasAny(c: android.content.Context): Boolean = false }
object PlaybackPrefs { fun cap(c: android.content.Context): Int = Int.MAX_VALUE }
object LazySeries { fun full(i: Item): Item = i }

/** State of the TV app's "View" settings page; the page itself is not ported yet. */
object ViewLive {
    var active by mutableStateOf(false)
    var tab by androidx.compose.runtime.mutableIntStateOf(0)
    var atTop by mutableStateOf(false)
    var demoId by mutableStateOf<String?>(null)
}

/** Playlist pill of the TV app's section header; empty until the playlist switcher is ported. */
@androidx.compose.runtime.Composable
fun SectionPlaylistPill(tab: Int) { }

// Android's key repeat data is not part of the desktop key event (`nativeKeyEvent` is typed as Any there);
// the desktop never sees a held-key long press.
internal val Any.repeatCount: Int get() = 0
internal val Any.isLongPress: Boolean get() = false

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

// ---- stage 4 stand-ins: Home screen pieces that need Android (trailers, live preview, TV guide) ----

/** TV guide data of the TV app (XMLTV and Xtream queries); the desktop app has none yet, so every channel shows no programme. */
object Epg {
    suspend fun now(item: Item): List<EpgEntry> = emptyList()
    fun current(list: List<EpgEntry>): EpgEntry? {
        val n = System.currentTimeMillis() / 1000
        return list.firstOrNull { n >= it.start && n < it.end }
    }
}

/** Last pictures of live channels (stills grabbed by the TV app's player); none on the desktop. */
object LiveStills {
    val version: Int = 0
    @Suppress("UNUSED_PARAMETER")
    fun model(c: android.content.Context, item: Item): Any? = null
}

/** Muted live preview behind the home picture (TV: Media3); not on the desktop. */
@androidx.compose.runtime.Composable
fun LivePreview(item: Item, active: Boolean, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier) { }

/** Trailer behind the home picture (TV: YouTube in a web view); not on the desktop. */
@androidx.compose.runtime.Composable
fun TrailerPreview(key: String?, active: Boolean, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, trailerLang: String? = null) { }

/** Place of a playing trailer; there is none, so backgrounds are plain. */
object TrailerHole { var rect by mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
fun androidx.compose.ui.Modifier.holeBackground(color: androidx.compose.ui.graphics.Color): androidx.compose.ui.Modifier = this.background(color)

/** Scroll feel of the TV app (focus kept in the middle). Plain Compose scrolling is used on the desktop. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
val SmoothSpec: androidx.compose.foundation.gestures.BringIntoViewSpec = object : androidx.compose.foundation.gestures.BringIntoViewSpec {
    override val scrollAnimationSpec get() = androidx.compose.animation.core.tween<Float>(250)
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
        FocusCenterLogic.stockDistance(offset, size, containerSize)
}
