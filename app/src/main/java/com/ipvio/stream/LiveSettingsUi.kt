package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Settings > Live TV: the Up and Down keys of the player. */
@Composable
internal fun ChannelKeysSection(ctx: Context) {
    LiveSettings.init(ctx)
    SectionTitle("Kanaltasten")
    ToggleRow(
        "Hoch führt zum nächsten Sender",
        "Aus: Hoch = voriger Sender, Runter = nächster Sender. An: Hoch = nächster Sender, Runter = voriger Sender. Gilt im Live-TV-Player.",
        LiveSettings.upIsNext
    ) { LiveSettings.setUpIsNext(ctx, it) }
}

/** Settings > Live TV: rewind (buffer on the device) and recordings. */
@Composable
internal fun LiveBufferSection(ctx: Context) {
    LiveSettings.init(ctx)
    ToggleRow(
        "Live TV zurückspulen",
        "Speichert den laufenden Sender auf dem Gerät. Dann kannst du pausieren, ohne etwas zu verpassen, mit den Spultasten zurückspringen und mit „Zurück zu Live“ wieder aufholen. Gilt für normale Live-Streams (nicht HLS).",
        LiveSettings.timeshift
    ) { LiveSettings.setTimeshift(ctx, it) }
    // T-527a: rewind time, only with rewinding on; the size row only belongs to "by size"
    if (LiveSettings.timeshift) {
        val times = TapLogic.REWIND_MIN
        val timeLabels = times.map { if (it == 0) "Nach Puffergröße" else if (it >= 60) "${it / 60} h" else "$it min" }
        val time = times.indexOf(LiveSettings.rewindMin).coerceAtLeast(0)
        SelectRow("Rückspulzeit", timeLabels[time], timeLabels, time, help = listOf("Eine Stunde braucht je nach Sender etwa 2 bis 7 GB. Wie weit du wirklich zurückkommst, hängt vom freien Speicher ab. Der Puffer wird beim Senderwechsel und beim Schließen des Players gelöscht.")) {
            LiveSettings.setRewindMin(ctx, times[it])
        }
    }
    if (TapLogic.effectiveRewindMin(LiveSettings.timeshift, LiveSettings.rewindMin) == 0) {
        val mbs = LiveSettings.BUFFER_MB
        val mbLabels = mbs.map { if (it >= 1024) "${it / 1024} GB" else "$it MB" }
        SelectRow("Puffergröße", mbLabels[mbs.indexOf(LiveSettings.bufferMb).coerceAtLeast(0)], mbLabels, mbs.indexOf(LiveSettings.bufferMb).coerceAtLeast(0), help = listOf("Ungefähr: 512 MB reichen für 10–20 Minuten in HD. Der Puffer wird beim Schließen des Players gelöscht.")) {
            LiveSettings.setBufferMb(ctx, mbs[it])
        }
    }
    // T-527b: only when there is a USB stick or SD card
    val places = remember { LiveTaps.places(ctx) }
    if (places.size > 1) {
        val placeLabels = places.mapIndexed { i, f -> Recorder.dirLabel(ctx, i, f) }
        val place = TapLogic.pickDir(LiveSettings.bufferDir, places.size) { true }
        SelectRow("Speicherort für den Puffer", placeLabels[place], placeLabels, place, help = listOf("Ist der Stick oder die Karte nicht da, nutzt die App den internen Speicher.")) {
            LiveSettings.setBufferDir(ctx, it)
        }
    }
    val dirs = remember { Recorder.dirs(ctx) }
    val labels = dirs.mapIndexed { i, f -> Recorder.dirLabel(ctx, i, f) }
    SelectRow("Speicherort für Aufnahmen", labels.getOrElse(LiveSettings.recDir) { labels.first() }, labels, LiveSettings.recDir.coerceIn(0, labels.lastIndex), help = listOf("Aufnehmen: im Player bei einem Sender auf den roten Knopf. Die laufende Sendung wird bis zu ihrem Ende laut TV-Guide aufgenommen, beginnt sie schon im Puffer, auch von ihrem Anfang an. Schaust du währenddessen einen anderen Sender, braucht das eine zweite Verbindung zu deinem Anbieter. Aufnahmen liegen im App-Ordner und werden beim Deinstallieren der App gelöscht.")) {
        LiveSettings.setRecDir(ctx, it)
    }
    // T-612 (S7-03): index 0 is the internal storage, every other one a stick or card, which may use FAT32
    if (LiveSettings.recDir in 1..dirs.lastIndex) Hint("Auf einem Stick oder einer Karte mit FAT32 endet eine Aufnahme bei 4 GB.")
    val pads = listOf(0, 2, 3, 5, 10, 15)
    SelectRow("Nachlauf nach Sendungsende", "${LiveSettings.recPad} min", pads.map { "$it min" }, pads.indexOf(LiveSettings.recPad).coerceAtLeast(0)) {
        LiveSettings.setRecPad(ctx, pads[it])
    }
    // #280: copies of the finished recordings in Google Drive (only when Drive is connected)
    if (DriveSync.available() && DriveSync.connected) {
        var recAuto by remember(SettingsReset.count) { mutableStateOf(DriveSync.autoRecordings(ctx)) }
        ToggleRow(
            "Aufnahmen in Google Drive kopieren",
            "Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.",
            recAuto
        ) { recAuto = it; DriveSync.setAutoRecordings(ctx, it) }
        if (DriveRecUpload.lastError.isNotEmpty()) Text(raw = true, text = Lang.tr("Letzter Fehler") + ": " + DriveRecUpload.lastError, color = Muted, fontSize = 15.sp)
    }
    RecordingsList(ctx)
}

/** T-568: last read recordings (session only), shown while the folder is read again in the background. */
private object RecFilesCache {
    @Volatile var files: List<Recorder.RecFile>? = null
}

@Composable
private fun RecordingsList(ctx: Context) {
    var tick by remember { mutableIntStateOf(0) }
    val running = Recorder.active.size
    // T-568: folder and info files (also USB) are read in the background. Not read yet: nothing is shown instead of a wrong "0"
    val files by produceState(RecFilesCache.files, tick, running) {
        value = withContext(Dispatchers.IO) { Recorder.list(ctx) }
        RecFilesCache.files = value
    }
    val list = files ?: return
    SectionTitle("Aufnahmen (${list.size})")
    if (list.isEmpty()) { Hint("Noch keine Aufnahmen."); return }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (f in list.take(40)) {
            Row(
                Modifier.fillMaxWidth().settingsPanel().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text((if (f.running) "● " else "") + f.title, color = if (f.running) DS.Error else Color.White, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, raw = true)
                    Text(
                        listOf(f.channel, dayLabel(f.startMs / 1000) + " " + hhmm(f.startMs / 1000), (f.bytes / (1024 * 1024)).toString() + " MB").filter { it.isNotBlank() }.joinToString("  ·  "),
                        color = Muted, fontSize = 15.sp, maxLines = 1, raw = true
                    )
                    // T-612 (S7-13): a recording that broke off does not look complete
                    f.broken?.let { Text(Lang.tr("Abgebrochen") + ": " + Lang.tr(RecordLogic.reasonText(it)), color = DS.Error, fontSize = 15.sp, maxLines = 2, raw = true) }
                }
                // #280: state of the copy in Google Drive
                val pct = DriveRecUpload.progress[f.file.path]
                if (pct != null) Text("$pct %", color = Accent2, fontSize = 15.sp)
                else if (f.uploaded) Text("In Drive", color = Accent2, fontSize = 15.sp)
                else if (!f.running && DriveSync.available() && DriveSync.connected) SmallPill("In Drive kopieren") { DriveRecUpload.enqueue(ctx, f.file); tick++ }
                if (f.running) SmallPill("Stoppen") { Recorder.active.firstOrNull { it.file == f.file }?.let { Recorder.stop(ctx, it) }; tick++ }
                SmallPill("Löschen") { Recorder.delete(ctx, f); tick++ }
            }
        }
    }
    Hint("Abspielen: Live TV > „Aufnahmen“.")
}
