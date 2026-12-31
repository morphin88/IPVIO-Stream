package com.ipvio.stream

import android.content.Context
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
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
import kotlinx.coroutines.launch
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

/** T-700 (#613): events written in channel names, for channels without a guide. */
@Composable
internal fun EventNamesSection(ctx: Context) {
    EventNames.init(ctx)
    ToggleRow(
        "Uhrzeiten aus Sendernamen lesen",
        "Für Event-Sender ohne TV-Guide: Steht im Sendernamen ein Spiel mit Uhrzeit, zeigt die App es als Sendung und sammelt es in der Kategorie „Events nach Uhrzeit“. Ein echter Guide-Eintrag gewinnt immer. Die Sendernamen bleiben unverändert.",
        EventNames.on
    ) { EventNames.setOn(ctx, it) }
    if (EventNames.on) {
        val zones = listOf("App-Zeitzone", "USA Ostküste", "USA Zentral", "USA Gebirge", "USA Westküste", "Großbritannien", "Mitteleuropa", "UTC")
        val zone = EventNames.zoneChoice.coerceIn(0, zones.lastIndex)
        SelectRow("Zeitzone der Sendernamen", zones[zone], zones, zone, help = listOf("Gilt für Namen ohne eigene Zeitzone. „App-Zeitzone“ ist die Zeitzone, die in der App eingestellt ist.")) { EventNames.setZone(ctx, it) }
    }
}

/** T-702 (#615): the automatic time-zone correction of the provider's guide. */
@Composable
internal fun GuideShiftSection(ctx: Context) {
    Xmltv.loadSettings(ctx)
    ToggleRow(
        "Zeitzone des TV-Guides automatisch korrigieren",
        "Manche Anbieter liefern den TV-Guide um Stunden verschoben. Die App vergleicht ihn mit dem Kurzprogramm einiger Sender deines Anbieters und verschiebt ihn, wenn mindestens zwei Sender dieselbe Abweichung zeigen. Gilt nicht für einen eigenen TV-Guide.",
        EpgShift.on
    ) { EpgShift.setOn(ctx, it); Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true) }
    if (EpgShift.on) for ((_, seconds) in EpgShift.shifts) Text(raw = true, text = Lang.tr("Erkannte Korrektur") + ": " + EpgShiftLogic.label(seconds), color = Muted, fontSize = 15.sp)
}

/** T-703 (#619): the dialog of "Own logo" in the channel menu. */
@Composable
internal fun OwnLogoHost() {
    val targets = ChannelLogos.asking ?: return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    NameDialog("Eigenes Logo", ChannelLogos.ownFor(targets.first()).orEmpty(), { ChannelLogos.asking = null }, maxLength = 500, label = "https://…") { text ->
        val url = text.trim()
        if (url.isNotEmpty() && !LogoLogic.isAddress(url)) AppToast.show(ctx, Lang.tr("Bitte eine Adresse mit http eingeben"))
        else {
            ChannelLogos.asking = null
            ChannelLogos.setOwn(ctx, targets, url)
        }
    }
}

/** T-703 (#619): logos of the open collection for channels of the playlist. */
@Composable
internal fun ChannelLogosSection(ctx: Context) {
    ChannelLogos.init(ctx)
    val modes = listOf("Aus", "Nur fehlende", "Alle bekannten Sender")
    val mode = ChannelLogos.mode.coerceIn(0, modes.lastIndex)
    SelectRow("Senderlogos ergänzen", modes[mode], modes, mode, help = listOf(
        "Lädt Logos aus der offenen Sammlung iptv-org, zugeordnet über die TV-Guide-Kennung oder den Sendernamen mit Land. Im Zweifel bleibt es ohne Logo. Die Sammlung und die Server der Bilder sehen dabei die IP-Adresse deines Geräts. Ein eigenes Logo für einen Sender: Sender gedrückt halten > „Eigenes Logo“."
    )) { ChannelLogos.setMode(ctx, it) }
}

/** T-712: genres and adult marks of the open collection, on the Live TV and the parental control page. */
@Composable
internal fun ChannelDataRow(ctx: Context) {
    ChannelData.init(ctx)
    ToggleRow(
        "Freie Senderdaten nutzen",
        "Ergänzt die Genre-Kategorien in Live TV und die Erkennung von Sendern für Erwachsene mit der offenen Sammlung iptv-org, zugeordnet über die TV-Guide-Kennung oder den Sendernamen. Die eigene Erkennung der App bleibt. Nicht jeder Sender ist in der Sammlung. Sie sieht die IP-Adresse deines Geräts.",
        ChannelData.on
    ) { v ->
        if (!ChannelData.setOn(ctx, v)) AppToast.show(ctx, Lang.tr("Mit PIN geschützt: bitte unter Jugendschutz ausschalten"))
    }
}

/** T-704 (#618): countries of the public guides. */
@Composable
internal fun PublicGuideSection(ctx: Context) {
    Xmltv.loadSettings(ctx)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var listing by remember { mutableStateOf<Map<String, List<String>>?>(null) }
    var loading by remember { mutableStateOf(false) }
    fun name(code: String) = java.util.Locale("", PublicGuideLogic.iso(code)).getDisplayCountry(Lang.locale()).ifBlank { code }
    fun reload() = Xmltv.start(ctx, PlaylistStore.epgUrls, PlaylistStore.channels, force = true)
    SectionTitle("Freie TV-Guides")
    Hint(
        "Füllt Sender ohne Programm aus der freien Sammlung epgshare01.online, höchstens 3 Länder. Der TV-Guide des Anbieters und dein eigener gehen immer vor. " +
            "Die Sammlung sieht dabei die IP-Adresse deines Geräts. Sie kann jederzeit verschwinden."
    )
    val chosen = PublicGuides.countries
    androidx.compose.foundation.layout.Box {
        PillRow {
            SmallPill("Land wählen") {
                if (!loading) {
                    loading = true
                    scope.launch {
                        val found = PublicGuides.listing()
                        loading = false
                        if (found == null) AppToast.show(ctx, Lang.tr("Die Sammlung ist nicht erreichbar"))
                        else listing = found
                    }
                }
            }
            if (chosen.isNotEmpty()) SmallPill("Ausschalten") { PublicGuides.clear(ctx); reload() }
        }
        listing?.let { found ->
            val codes = found.keys.sortedBy { name(it) }
            OptionPopup(codes.map { name(it) }, -1, { listing = null }, codes.map { if (it in PublicGuides.countries) AIcon.Check else null }) { i ->
                listing = null
                val next = PublicGuideLogic.toggle(PublicGuides.countries, codes[i])
                if (next == PublicGuides.countries) AppToast.show(ctx, Lang.tr("Höchstens 3 Länder"))
                else { PublicGuides.choose(ctx, next, found); reload() }
            }
        }
    }
    if (chosen.isNotEmpty()) Text(raw = true, text = chosen.joinToString(", ") { name(it) }, color = Muted, fontSize = 15.sp)
}

/** T-707 (#616): the planned recordings, each can be cancelled. */
@Composable
private fun PlannedList(ctx: Context) {
    PlannedRecordings.init(ctx)
    val list = PlannedRecordings.list.toList()
    if (list.isEmpty()) return
    SectionTitle("Geplante Aufnahmen")
    for (e in list) {
        val state = when (e.state) {
            PlannedRecLogic.State.PLANNED -> "Geplant"
            PlannedRecLogic.State.STARTED -> "Läuft"
            PlannedRecLogic.State.FAILED -> "Fehlgeschlagen"
            PlannedRecLogic.State.MISSED -> "Verpasst"
        }
        PillRow(Alignment.CenterVertically) {
            Text(raw = true, text = Lang.tr(state) + " · " + dayLabel(e.start) + " " + hhmm(e.start) + "  " + e.title + "  ·  " + e.channel, color = Color.White, fontSize = 16.sp, maxLines = 1)
            SmallPill("Löschen") { PlannedRecordings.cancel(ctx, e) }
        }
    }
}

/** T-707: opened by holding OK on a show of the TV guide. */
@Composable
internal fun PlanRecordingHost() {
    val (ch, show) = PlannedRecordings.asking ?: return
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LiveSettings.init(ctx)
    PlannedRecordings.init(ctx)
    val minutes = PlannedRecLogic.MINUTES
    var before by remember(show) { mutableIntStateOf(2) }
    var after by remember(show) { mutableIntStateOf(LiveSettings.recPad) }
    var confirmed by remember(show) { mutableStateOf(false) }
    var choosing by remember(show) { mutableStateOf(false) }
    var naming by remember(show) { mutableStateOf(false) }
    val first = remember { androidx.compose.ui.focus.FocusRequester() }
    fun close() { PlannedRecordings.asking = null }
    val planned = PlannedRecordings.list.firstOrNull { it.chId == ch.id && it.start == show.start }
    val canPlan = planned == null && PlannedRecLogic.canPlan(show.start, System.currentTimeMillis() / 1000)
    fun next(v: Int) = minutes[(minutes.indexOf(v).coerceAtLeast(0) + 1) % minutes.size]
    if (naming) {
        NameDialog("Name hinzufügen", "", { naming = false }, maxLength = WatchListLogic.MAX_LENGTH) { addAutoReminder(ctx, it); close() }
        return
    }
    PageWindow({ close() }) {
        androidx.compose.foundation.layout.Box(
            Modifier.fillMaxSize().background(DS.Scrim).touchScrim { close() }, contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier.widthIn(max = 620.dp).fillMaxWidth(0.92f).touchCard().windowSurface().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WindowTitle(show.title)
                LaunchedEffect(show) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
                Hint(ch.title + " · " + dayLabel(show.start) + " " + hhmm(show.start))
                if (canPlan) {
                    val overlap = PlannedRecLogic.overlapping(
                        PlannedRecordings.list.toList(), PlannedRecLogic.Entry(ch.id, ch.title, show.title, show.start, show.end, before, after, "")
                    )
                    if (overlap.isNotEmpty()) Hint("Zur selben Zeit ist eine weitere Aufnahme geplant. Dein Anbieter erlaubt vielleicht nur eine Verbindung.")
                    PillRow {
                        SmallPill(Lang.tr("Vorlauf") + ": $before min") { before = next(before) }
                        SmallPill(Lang.tr("Nachlauf") + ": $after min") { after = next(after) }
                    }
                } else if (planned != null) Hint("Für diese Sendung ist eine Aufnahme geplant.")
                PillRow {
                    if (canPlan) PillButton(if (confirmed) "Trotzdem aufnehmen" else "Aufnehmen", Modifier.focusRequester(first), light = true) {
                        val entry = PlannedRecLogic.Entry(ch.id, ch.title, show.title, show.start, show.end, before, after, "")
                        if (!confirmed && PlannedRecLogic.overlapping(PlannedRecordings.list.toList(), entry).isNotEmpty()) confirmed = true
                        else {
                            val ok = PlannedRecordings.plan(ctx, ch, show, before, after)
                            if (ok) Reminders.askPermission(ctx as? android.app.Activity)
                            AppToast.show(ctx, Lang.tr(if (ok) "Aufnahme geplant" else "Aufnahme kann auf diesem Gerät nicht geplant werden"))
                            close()
                        }
                    }
                    if (planned != null) PillButton("Aufnahme abbrechen", Modifier.focusRequester(first), light = true) { PlannedRecordings.cancel(ctx, planned); close() }
                    // T-713: the name of the programme, or an own one
                    androidx.compose.foundation.layout.Box {
                        PillButton("Automatisch erinnern …", if (!canPlan && planned == null) Modifier.focusRequester(first) else Modifier) { choosing = true }
                        if (choosing) OptionPopup(
                            listOf(Lang.tr("Immer bei „{0}“").replace("{0}", WatchListLogic.short(show.title)), Lang.tr("Eigenen Namen eingeben …")),
                            -1, { choosing = false }, listOf(AIcon.Bell, AIcon.Edit)
                        ) { i ->
                            choosing = false
                            if (i == 0) { addAutoReminder(ctx, show.title); close() } else naming = true
                        }
                    }
                    PillButton("Abbrechen") { close() }
                }
            }
        }
    }
}

/** T-710 (#623): the WebDAV folder recordings are copied to. */
@Composable
internal fun NetworkFolderSection(ctx: Context) {
    var open by remember { mutableStateOf(false) }
    var folder by remember { mutableStateOf(WebDav.folder(ctx)) }
    var auto by remember(SettingsReset.count) { mutableStateOf(WebDav.auto(ctx)) }
    SectionTitle("Netzwerkfreigabe (WebDAV)")
    Hint("Fertige Aufnahmen auf dein eigenes NAS oder deinen PC kopieren. Die Aufnahme bleibt auf dem Gerät. Ohne https gehen Login und Aufnahme unverschlüsselt durch dein Netzwerk.")
    if (folder.isNotEmpty()) Text(raw = true, text = folder, color = Muted, fontSize = 15.sp)
    PillRow {
        SmallPill(if (folder.isEmpty()) "Ordner einrichten" else "Ordner ändern") { open = true }
        if (folder.isNotEmpty()) SmallPill("Entfernen") { WebDav.clear(ctx); folder = ""; auto = false }
    }
    if (folder.isNotEmpty()) ToggleRow("Aufnahmen automatisch kopieren", "Jede fertige Aufnahme, nur im WLAN oder LAN.", auto) { auto = it; WebDav.setAuto(ctx, it) }
    if (WebDav.lastError.value.isNotEmpty()) Text(raw = true, text = Lang.tr("Letzter Fehler") + ": " + Lang.tr(WebDav.lastError.value), color = Muted, fontSize = 15.sp)
    if (open) NetworkFolderDialog(ctx, { open = false }) { open = false; folder = WebDav.folder(ctx) }
}

@Composable
private fun NetworkFolderDialog(ctx: Context, onClose: () -> Unit, onSaved: () -> Unit) {
    var address by remember { mutableStateOf(WebDav.folder(ctx)) }
    var user by remember { mutableStateOf(WebDav.user(ctx)) }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val save = remember { androidx.compose.ui.focus.FocusRequester() }
    PageWindow(onClose) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(DS.Scrim).touchScrim(onClose), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth(0.92f).touchCard().windowSurface().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WindowTitle("Netzwerkfreigabe (WebDAV)")
                LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { save.requestFocus() }.getOrDefault(false) } }
                Field(address, { address = it }, "Ordneradresse, z. B. http://192.168.1.10/webdav/aufnahmen", phone = PhoneKeyboardLogic.Mode.SHARED)
                Field(user, { user = it }, "Benutzername", phone = PhoneKeyboardLogic.Mode.SHARED)
                Field(password, { password = it }, "Passwort", password = true)
                PillRow {
                    PillButton(if (busy) "Wird geprüft …" else "Prüfen und speichern", Modifier.focusRequester(save), light = true) {
                        if (!busy) {
                            busy = true
                            scope.launch {
                                val result = WebDav.save(ctx, address, user.trim(), password)
                                busy = false
                                if (result == WebDav.Saved.OK) onSaved()
                                else AppToast.show(ctx, Lang.tr(when (result) {
                                    WebDav.Saved.BAD_ADDRESS -> "Bitte eine Adresse mit http eingeben"
                                    WebDav.Saved.REFUSED -> "Anmeldung abgelehnt"
                                    WebDav.Saved.NO_KEYSTORE -> "Anmelden ist auf diesem Gerät nicht möglich: kein sicherer Schlüsselspeicher"
                                    else -> "Server nicht erreichbar"
                                }))
                            }
                        }
                    }
                    PillButton("Abbrechen") { onClose() }
                }
            }
        }
    }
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
    NetworkFolderSection(ctx)
    PlannedList(ctx)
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
                // T-710: state of the copy on the network folder
                val sent = WebDav.progress[f.file.path]
                if (sent != null) Text("Wird kopiert …", color = Accent2, fontSize = 15.sp)
                else if (!f.running && WebDav.folder(ctx).isNotEmpty()) {
                    if (WebDav.isCopied(ctx, f.file)) Text("Auf der Freigabe", color = Accent2, fontSize = 15.sp)
                    else SmallPill("Auf Freigabe kopieren") { WebDav.enqueue(ctx, f.file); tick++ }
                }
                if (f.running) SmallPill("Stoppen") { Recorder.active.firstOrNull { it.file == f.file }?.let { Recorder.stop(ctx, it) }; tick++ }
                SmallPill("Löschen") { Recorder.delete(ctx, f); tick++ }
            }
        }
    }
    Hint("Abspielen: Live TV > „Aufnahmen“.")
}
