package com.ipvio.stream

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Settings sections from round 10 (own file so SettingsHub.kt does not keep growing).
 * Uses the building blocks from SettingsHub.kt (SelectRow, ToggleRow, Hint, SectionTitle, ConfirmPill).
 */

/** Sound & subtitles: first and second audio language, when subtitles appear, language, CC. */
@Composable
fun AudioTrackSection(ctx: Context) {
    val ai = Langs.AUDIO.indexOfFirst { it.first == AppSettings.audioLang }.coerceAtLeast(0)
    val a2 = Langs.AUDIO2.indexOfFirst { it.first == AppSettings.audioLang2 }.coerceAtLeast(0)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectRow("Tonspur", Langs.AUDIO[ai].second, Langs.AUDIO.map { it.second }, ai) {
            AppSettings.setLangs(ctx, Langs.AUDIO[it].first, AppSettings.subLang)
        }
        if (AppSettings.audioLang.isNotEmpty()) SelectRow("Zweite Tonspur", Langs.AUDIO2[a2].second, Langs.AUDIO2.map { it.second }, a2) {
            AppSettings.setTrackExtra(ctx, Langs.AUDIO2[it].first, AppSettings.subMode, AppSettings.ccPref)
        }
        // T-533: the original language of a movie before the audio language
        ToggleRow("Originalsprache zuerst", ORIGINAL_FIRST_HELP, AppSettings.originalFirst) { AppSettings.setOriginalFirst(ctx, it) }
        // T-362: choose the language version, quality or source on every title page without opening the options first
        ToggleRow(
            "Wiedergabe-Optionen immer zeigen",
            "Titelseiten zeigen Sprache, Qualität und Quelle gleich an, wenn ein Titel mehrere hat. So wählst du vor jedem Abspielen.",
            AppSettings.playOptsOpen
        ) { AppSettings.setPlayOptsOpen(ctx, it) }
    }
}

/** T-656: the subtitle half of [AudioTrackSection], on a tab of its own. */
@Composable
fun SubtitleTrackSection(ctx: Context) {
    // T-238: every language of the subtitle services, named in the app language, apart from the app language itself
    val named = remember(Lang.code()) { SubLangLogic.named(Lang.locale()) }
    val subs = listOf("" to Lang.tr("Wie die App-Sprache")) + named
    val none = listOf("" to Lang.tr("Keine"))
    val si = subs.indexOfFirst { it.first == AppSettings.subLang }.coerceAtLeast(0)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectRow("Untertitel", Langs.SUB_MODES[AppSettings.subMode], Langs.SUB_MODES, AppSettings.subMode, help = listOf("„Nur bei fremder Tonspur“: Läuft ein Titel in einer Sprache, die du nicht eingestellt hast (z. B. Japanisch), " +
            "erscheinen Untertitel automatisch; bei deiner Sprache bleiben sie aus. Wählst du im Player unter Audio & Untertitel " +
            "von Hand, merkt sich die App das für diese Serie bzw. diesen Film – die nächste Folge startet gleich richtig.")) {
            AppSettings.setTrackExtra(ctx, AppSettings.audioLang2, it, AppSettings.ccPref)
        }
        // T-238: languages are shown also with subtitles off: the subtitle search in the player uses them
        SelectRow("Sprache der Untertitel", subs[si].second, subs.map { it.second }, si) {
            AppSettings.setLangs(ctx, AppSettings.audioLang, subs[it].first)
        }
        for (slot in 0 until SubLangLogic.MAX_EXTRA) {
            if (slot > AppSettings.subLangsExtra.size) break
            val opts = none + named.filter { it.first != AppSettings.subLang }
            val cur = AppSettings.subLangsExtra.getOrNull(slot) ?: ""
            val ci = opts.indexOfFirst { it.first == cur }.coerceAtLeast(0)
            SelectRow(if (slot == 0) "Zweite Untertitelsprache" else "Dritte Untertitelsprache", opts[ci].second, opts.map { it.second }, ci) {
                AppSettings.setSubExtra(ctx, slot, opts[it].first)
            }
        }
        ToggleRow(
            "Nur meine Untertitelsprachen suchen",
            "Die Untertitel-Suche fragt nur nach den gewählten Sprachen, nicht zusätzlich nach der App-Sprache und Englisch. Die Sprache der App bleibt, wie sie ist.",
            AppSettings.subOnlyChosen
        ) { AppSettings.setSubOnlyChosen(ctx, it) }
        if (AppSettings.subMode != TrackLogic.SUB_OFF) {
            ToggleRow(
                "Untertitel für Hörgeschädigte (CC)",
                "Bevorzugt Untertitel mit Geräuschen und Sprecherangaben ([Musik], [Tür knallt]), wenn der Stream welche hat.",
                AppSettings.ccPref
            ) { AppSettings.setTrackExtra(ctx, AppSettings.audioLang2, AppSettings.subMode, it) }
        }
    }
}

/** Player: which source the app takes when there are several qualities, and falling back on stutter/errors. */
@Composable
fun SourceSettingsSection(ctx: Context) {
    PlaybackPrefs.init(ctx)
    DeviceCaps.init(ctx)
    SectionTitle("Quelle & Qualität")
    val opts = listOf("Automatisch (passend zum Gerät)", "Immer die höchste", "Höchstens Full HD", "Höchstens HD (spart Daten)")
    SelectRow("Bei mehreren Quellen", opts[PlaybackPrefs.quality], opts, PlaybackPrefs.quality, help = listOf("Viele Anbieter haben denselben Film mehrfach (4K, FHD, HD). „Automatisch“ nimmt die beste Quelle, die dein Gerät flüssig " +
            "schafft: 4K nur mit 4K-Bildschirm und passendem Decoder. Eine feste Wahl auf der Detailseite hat immer Vorrang.", "Dieses Gerät: " + DeviceCaps.summary())) { PlaybackPrefs.setQuality(ctx, it) }
    ToggleRow(
        "Bei Störung automatisch wechseln",
        "Ruckelt ein Titel mehrmals oder lässt er sich nicht abspielen, nimmt die App eine andere (kleinere) Quelle desselben Titels – an derselben Stelle.",
        PlaybackPrefs.autoFallback
    ) { PlaybackPrefs.setFallback(ctx, it) }
    // T-222: live channels switch to another quality only when the viewer turns this on (off = reconnect, as before)
    if (PlaybackPrefs.autoFallback) ToggleRow(
        "Live TV: bei Ruckeln andere Qualität",
        "Ruckelt oder hängt ein Sender oder startet er nicht, wechselt der Player auf einen eigenen Fallback-Sender (Menü am Sender) oder eine andere Qualität. Zurück geht es erst mit einem Senderwechsel. Aus: der Player verbindet nur neu.",
        PlaybackPrefs.liveFallback
    ) { PlaybackPrefs.setLiveFallback(ctx, it) }
    ToggleRow(
        "Technische Infos auf der Detailseite",
        "Liest beim Öffnen eines Titels den Anfang der Datei und zeigt Auflösung, HDR, Tonspuren und Untertitel. Das belegt kurz eine Verbindung zum Anbieter – bei Zugängen mit nur einer Verbindung ausschalten, wenn gleichzeitig etwas anderes läuft.",
        PlaybackPrefs.probe
    ) { PlaybackPrefs.setProbe(ctx, it) }
    ToggleRow(
        "Letztes Bild beim Senderwechsel",
        "Beim Umschalten bleibt das letzte Bild des alten Senders stehen, bis der neue sein erstes Bild zeigt, höchstens 8 Sekunden. Mit Tunneling-Wiedergabe oder wenn das Gerät das Bild nicht auslesen kann, bleibt der Bildschirm wie bisher schwarz. Aus: immer schwarz.",
        PlaybackPrefs.keepFrame
    ) { PlaybackPrefs.setKeepFrame(ctx, it) }
    // T-706: only on devices that have Android's picture-in-picture
    if (Pip.supported(ctx)) ToggleRow(
        "Bild-in-Bild beim Drücken von Home",
        "Läuft ein Video und du drückst Home, läuft es in einem kleinen Fenster weiter. Nicht im Kinderprofil und nicht bei Inhalten für Erwachsene oder privaten Kategorien.",
        PlaybackPrefs.pipHome
    ) { PlaybackPrefs.setPipHome(ctx, it) }
    ToggleRow(
        "Tunneling-Wiedergabe (Live TV)",
        "Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.",
        PlaybackPrefs.tunneling
    ) { PlaybackPrefs.setTunneling(ctx, it) }
    // T-379c: the sound mode is read when a player is built, so it applies from the next channel
    val soundNames = listOf("Automatisch", "Immer in der App dekodieren")
    SelectRow("Tonausgabe", soundNames[PlaybackPrefs.soundMode], soundNames, PlaybackPrefs.soundMode, help = listOf("Automatisch: Das Gerät entscheidet, ob Ton wie AC-3 oder DTS unverändert an Fernseher oder Receiver weitergegeben wird. „Immer in der App dekodieren“ wandelt den Ton in der App um und schaltet diese Weitergabe aus. Das hilft, wenn Sender ohne Ton laufen. Surround-Ton über HDMI oder ARC geht dabei verloren, wenn dein Receiver sonst Dolby oder DTS bekäme. Gilt ab dem nächsten gestarteten Sender.")) { PlaybackPrefs.setSoundMode(ctx, it) }
    if (PlaybackPrefs.learnedCap in 1..3) PillRow {   // T-224j (P4)
        Text("Gelernt: 4K ruckelte hier mehrmals – Automatik nimmt höchstens Full HD.", color = DS.Warning, fontSize = 15.sp)
        SmallPill("Zurücksetzen") { PlaybackPrefs.resetLearned(ctx) }
    }
}

/** Player: links that no longer worked during playback. */
@Composable
fun DeadLinksSection(ctx: Context) {
    DeadLinks.init(ctx)
    SectionTitle("Defekte Links")
    Text(
        if (DeadLinks.count == 0) "Keine gestörten Titel bekannt." else "${DeadLinks.count} Titel als gestört gemerkt",
        color = if (DeadLinks.count == 0) Muted else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
    )
    ToggleRow(
        "Gestörte Titel ausblenden",
        "Blendet Filme und Sender aus, die beim Abspielen „nicht mehr vorhanden“ meldeten oder mehrmals scheiterten. Sonst tragen sie ein Warnsymbol.",
        DeadLinks.hide,
        more = "Die App prüft nicht von sich aus Tausende Links – das würde dein Anbieter als Missbrauch werten. Sie merkt sich nur, " +
            "was beim Abspielen schiefging. Ohne Internet, bei Zugangs- oder Serverproblemen wird nichts gemerkt. Spielt ein Titel wieder, " +
            "ist er sofort freigegeben."
    ) { DeadLinks.setHide(ctx, it) }
    ToggleRow(
        "Gestörte Sender erneut prüfen",
        "Prüft als gestört gemerkte Sender einmal pro Woche einzeln und höchstens 20 am Tag, nur wenn die App offen ist und hier nichts läuft. Antwortet ein Sender, ist er wieder freigegeben. Jede Prüfung belegt kurz eine Verbindung zum Anbieter: Bei Zugängen mit nur einer Verbindung kann das ein anderes Gerät stören.",
        DeadLinks.retry
    ) { DeadLinks.setRetry(ctx, it) }
    if (DeadLinks.count > 0) ConfirmPill("Liste leeren") { DeadLinks.clear(ctx) }
}

/** Live TV: own channel lists (overview, operation). */
@Composable
fun ChannelListsSection(ctx: Context) {
    ChannelLists.init(ctx)
    SectionTitle("Eigene Senderlisten")
    val ls = ChannelLists.lists
    SettingBox {
        Text(if (ls.isEmpty()) "Noch keine eigenen Listen." else ls.joinToString("  ·  ") { it.name + " (" + it.ids.size + ")" }, color = if (ls.isEmpty()) Muted else Color.White, fontSize = 16.sp, raw = ls.isNotEmpty())
        Hint(SettingsTouchLogic.hint(isTouch(), SettingsTouchLogic.LISTS_TV))
    }
}

/** Live TV: reminders for shows (lead time, upcoming reminders). */
@Composable
fun ReminderSettingsSection(ctx: Context) {
    Reminders.init(ctx)
    val leads = ReminderLogic.LEADS
    val li = leads.indexOf(Reminders.leadMin).coerceAtLeast(0)
    SelectRow("Erinnern", if (Reminders.leadMin == 0) "Zum Beginn" else "${Reminders.leadMin} Min vorher",
        leads.map { if (it == 0) "Zum Beginn" else "$it Min vorher" }, li, help = listOf("Im TV-Guide auf einer späteren Sendung OK drücken > „Erinnern“. Ist die App offen, erscheint eine Karte mit „Umschalten“ " +
            "(auch während du etwas anderes schaust). Ist sie geschlossen, kommt eine Benachrichtigung – antippen öffnet den Sender. " +
            "Das Gerät muss dafür eingeschaltet sein (Standby reicht meist); manche Geräte zeigen Benachrichtigungen nur in ihrer Mitteilungsliste.")) { Reminders.setLead(ctx, leads[it]) }
    val list = Reminders.list.toList()
    if (list.isEmpty()) Text("Keine Erinnerungen gesetzt.", color = Muted, fontSize = 16.sp)
    else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        list.forEach { r ->
            PillRow(androidx.compose.ui.Alignment.CenterVertically) {   // T-224j (P4)
                Text(raw = true, text = dayLabel(r.start) + " " + hhmm(r.start) + "  " + r.title + "  ·  " + r.chTitle, color = Color.White, fontSize = 16.sp, maxLines = 1)
                SmallPill("Löschen") { Reminders.toggle(ctx, r) }
            }
        }
    }
    WatchListSection(ctx)
}

/** T-713: saves [name] as an automatic reminder and says what happened. */
internal fun addAutoReminder(ctx: Context, name: String) {
    val added = WatchList.add(ctx, name)
    if (added) Reminders.askPermission(ctx as? android.app.Activity)
    AppToast.show(ctx, Lang.tr(if (added) "Automatische Erinnerung gespeichert" else "Nicht gespeichert: Den Namen gibt es schon, er ist zu kurz oder die Liste ist voll."))
}

/** T-701 (#614): names that set reminders by themselves. */
@Composable
private fun WatchListSection(ctx: Context) {
    WatchList.init(ctx)
    var adding by remember { mutableStateOf(false) }
    SectionTitle("Automatische Erinnerungen")
    Hint(
        "Trage einen Namen ein, zum Beispiel eine Sendung, eine Mannschaft oder eine Liga. Steht er im TV-Guide im Titel einer " +
            "Sendung, erinnert dich die App von selbst daran, höchstens 5 offene Erinnerungen je Name. Gesucht wird, solange die App " +
            "offen ist, und nur im geladenen TV-Guide. Eine gelöschte Erinnerung kommt nicht wieder."
    )
    WatchList.words.toList().forEach { w ->
        PillRow(androidx.compose.ui.Alignment.CenterVertically) {
            Text(raw = true, text = w, color = Color.White, fontSize = 16.sp, maxLines = 1)
            SmallPill("Löschen") { WatchList.remove(ctx, w) }
        }
    }
    PillRow { SmallPill("Name hinzufügen", icon = AIcon.Plus) { adding = true } }
    if (adding) NameDialog("Name hinzufügen", "", { adding = false }, maxLength = WatchListLogic.MAX_LENGTH) {
        adding = false
        addAutoReminder(ctx, it)
    }
    if (WatchList.words.isNotEmpty()) {
        val hours = WatchListLogic.HOURS
        val labels = hours.map { "$it h" }
        val i = hours.indexOf(WatchList.hours).coerceAtLeast(0)
        SelectRow("Vorausschau", labels[i], labels, i, help = listOf("So weit im Voraus werden Erinnerungen gesetzt.")) { WatchList.setHours(ctx, hours[it]) }
        ToggleRow("Auch in Beschreibungen suchen", "Findet mehr, aber auch Sendungen, die den Namen nur erwähnen.", WatchList.inDesc) { WatchList.setInDesc(ctx, it) }
    }
}

/** Live TV: archive (catchup) – how many channels offer it and how to use it. */
@Composable
fun CatchupSection() {
    SectionTitle("Archiv (Catchup)")
    val n = Catchup.count
    SettingBox {
        IconLabel(
            AIcon.Catchup,
            if (n == 0) "Deine Playlist meldet keine Sender mit Archiv." else "$n Sender mit Archiv",
            if (n == 0) Muted else Color.White, 16.sp, FontWeight.SemiBold, iconSize = 18.dp, iconTint = if (n == 0) Muted else Accent2
        )
        Hint(
            "Sender mit Archiv tragen das Archiv-Symbol. Im TV-Guide lassen sich vergangene Sendungen dieser Sender mit OK abspielen " +
                "(Spulen-Tasten = einen Tag zurück/vor). Im Player: „Von Anfang an“ startet die laufende Sendung neu, „Archiv“ listet " +
                "die verpassten Sendungen. Am Ende einer Sendung geht es mit der nächsten weiter, Zurück führt zum Live-Bild. " +
                "Welche Sender ein Archiv haben und wie viele Tage es reicht, bestimmt dein Anbieter."
        )
    }
}

/** Sound levelling (T-028): presets plus the three controls of "Custom". Changes apply at once, also during playback. */
@Composable
fun AudioLevelSettingsSection(ctx: Context) {
    val modes = listOf("Aus", "Standard", "Klare Sprache", "Nachtmodus", "Eigene Einstellung")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectRow("Ton angleichen", modes[AudioLevel.mode], modes, AudioLevel.mode, active = AudioLevel.mode != AudioLevelLogic.MODE_OFF, help = listOf("Viele Sender sind leiser gemischt als YouTube oder Netflix (Fernsehnorm −23 LUFS statt etwa −16). „Standard“ hebt leise " +
            "Sender automatisch an, gleicht laute und leise Stellen an und macht Dialoge etwas deutlicher – ohne Übersteuern.", "„Klare Sprache“ hebt Stimmen stärker hervor. „Nachtmodus“ dämpft laute Stellen stark – gut zum leisen Hören. Wird der Ton " +
            "unverändert an einen Receiver durchgeleitet (Dolby, DTS), bleibt er unbearbeitet.")) {
            AudioLevel.setMode(ctx, it)
        }
        if (AudioLevel.mode == AudioLevelLogic.MODE_CUSTOM) {
            val boosts = AudioLevelLogic.BOOST_DB.map { if (it == 0) "Aus" else "+$it dB" }
            SelectRow("Maximale Anhebung", boosts[AudioLevel.boost], boosts, AudioLevel.boost) { AudioLevel.setCustom(ctx, boostIdx = it) }
            val levels = listOf("Aus", "Leicht", "Mittel", "Stark")
            SelectRow("Dynamik angleichen", levels[AudioLevel.level], levels, AudioLevel.level) { AudioLevel.setCustom(ctx, levelIdx = it) }
            val speech = AudioLevelLogic.SPEECH_DB.map { if (it == 0) "Aus" else "+$it dB" }
            SelectRow("Dialoge hervorheben", speech[AudioLevel.speech], speech, AudioLevel.speech) { AudioLevel.setCustom(ctx, speechIdx = it) }
            SmallPill("Zurücksetzen") { AudioLevel.reset(ctx) }
        }
    }
}
