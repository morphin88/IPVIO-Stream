package com.ipvio.stream

import androidx.compose.foundation.border
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * T-048a: all settings of one playlist in one window (opened with "Edit" on the playlist row).
 * Name, content mode, "shown additionally" and backup servers are a draft: they are stored only with "Apply" (Cancel and Back drop them).
 * "Make main list" and "Delete" are actions, not settings: they run at once.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun PlaylistEditDialog(ctx: Context, index: Int, scope: CoroutineScope, onAdd: () -> Unit, onClose: () -> Unit) {
    val pl = PlaylistStore.lists.getOrNull(index) ?: return
    val url = pl.url
    val isActive = index == PlaylistStore.active
    val xtream = XtreamLogic.fromUrl(url) != null
    val orig = remember(url) {
        PlaylistManageLogic.Draft(pl.name, PlaylistMode.get(ctx, url), PlaylistStore.isShown(index) && !isActive, PlaylistStore.backups(ctx, url), PlaylistRefresh.get(ctx, url))
    }
    var name by remember(url) { mutableStateOf(orig.name) }
    // T-082: the main server (address, Xtream login) can be changed; the settings move to the new address
    var address by remember(url) { mutableStateOf(url) }
    // T-170 (#227): an Xtream login is edited in three fields (server, user name, password); the address is built from them
    val acct = remember(url) { XtreamLogic.fromUrl(url) }
    var xHost by remember(url) { mutableStateOf(acct?.base.orEmpty()) }
    var xUser by remember(url) { mutableStateOf(acct?.user.orEmpty()) }
    var xPass by remember(url) { mutableStateOf(acct?.pass.orEmpty()) }
    var xShowPass by remember(url) { mutableStateOf(false) }
    // T-169 (#226): optional address of a JSON file with the login (read before each refresh)
    val rcOrig = remember(url) { RemoteConfig.get(ctx, url) }
    var rcAddress by remember(url) { mutableStateOf(rcOrig?.address.orEmpty()) }
    var rcHttp by remember(url) { mutableStateOf(rcOrig?.allowHttp ?: false) }
    var rcErr by remember { mutableStateOf<String?>(null) }
    var addressErr by remember { mutableStateOf<String?>(null) }
    // T-083: a Stalker portal is edited with its own fields; the stored address is built from them
    val stalker = remember(url) { StalkerLogic.parse(url) }
    var portal by remember(url) { mutableStateOf(stalker?.portal.orEmpty()) }
    var mac by remember(url) { mutableStateOf(stalker?.mac.orEmpty()) }
    var sn by remember(url) { mutableStateOf(stalker?.sn.orEmpty()) }
    var id1 by remember(url) { mutableStateOf(stalker?.id1.orEmpty()) }
    var id2 by remember(url) { mutableStateOf(stalker?.id2.orEmpty()) }
    var mode by remember(url) { mutableStateOf(orig.mode) }
    var shown by remember(url) { mutableStateOf(orig.shown) }
    var refresh by remember(url) { mutableStateOf(orig.refresh) }
    // T-210: end date, kept beside the draft above (own state, own "Apply" check)
    val expiryOrig = remember(url) { PlaylistExpiry.get(ctx, url) }
    var expiry by remember(url) { mutableStateOf(expiryOrig) }
    // The provider's end date is only offered (never stored by itself); it is known once the playlist page has read it
    val providerDay = remember(url) { if (xtream) XtreamExpiryLogic.Cache.get(url)?.untilSec?.let { it / 86_400L } else null }
    val backups = remember(url) { backupList(orig.backups) }
    var backupErr by remember { mutableStateOf<String?>(null) }
    val first = remember { FocusRequester() }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Focus into the window at once: without it the remote could not reach the fields (OK and D-pad did nothing)
        LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(50)) { runCatching { first.requestFocus() }.getOrDefault(false) } }   // T-230 (C2): as soon as it can take the focus
        // Never taller than the screen: the middle part scrolls, title and the "Apply" / "Cancel" row always stay visible
        // (on a phone in landscape and on a 1080p TV a fixed 420 dp middle part pushed the buttons off the screen)
        val maxH = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 24).coerceAtLeast(240).dp
        Column(
            Modifier.width(760.dp).heightIn(max = maxH).clip(RoundedCornerShape(DS.RadiusPanel)).background(Tok.GlassStrong).border(DS.Line, DS.Hairline, RoundedCornerShape(DS.RadiusPanel)).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(Lang.tr("Playlist bearbeiten"), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(PlaylistStore.hostOf(url), color = Muted, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // Scroll without the app-wide soft scrolling: with it the list trailed slowly behind the focus (same fix as the add screen)
            CompositionLocalProvider(LocalBringIntoViewSpec provides InstantSpec) {
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Field(name, { name = it }, "Name der Playlist", inner = Modifier.focusRequester(first))
                if (stalker == null && acct != null) {
                    Field(xHost, { xHost = it; addressErr = null }, "Server (z. B. http://server.tld:8080)")
                    Field(xUser, { xUser = it; addressErr = null }, "Benutzername")
                    Field(xPass, { xPass = it; addressErr = null }, "Passwort", password = !xShowPass, trailing = { EyeToggle(xShowPass) { xShowPass = !xShowPass } })
                    Field(rcAddress, { rcAddress = it; rcErr = null }, "Zugangsdaten-Adresse (JSON, optional)")
                    if (rcAddress.isNotBlank()) Hint(RC_HINT)
                    if (rcAddress.trim().startsWith("http://", true)) {
                        SelectRow("Unverschlüsselt im Heimnetz erlauben", if (rcHttp) "An" else "Aus", listOf("An", "Aus"), if (rcHttp) 0 else 1) { rcHttp = it == 0 }
                    }
                    StatusLine(rcErr, color = DS.Error, fontSize = 15.sp)
                } else if (stalker == null) Field(address, { address = it; addressErr = null }, "Adresse der Playlist")
                else {
                    Field(portal, { portal = it; addressErr = null }, "Portal-Adresse (z. B. http://portal.tld:8080/c/)")
                    Field(mac, { mac = it; addressErr = null }, "MAC-Adresse")
                    Field(sn, { sn = it; addressErr = null }, "Seriennummer (optional)")
                    Field(id1, { id1 = it; addressErr = null }, "Device ID (optional)")
                    Field(id2, { id2 = it; addressErr = null }, "Device ID 2 (optional)")
                }
                StatusLine(addressErr, color = DS.Error, fontSize = 15.sp)
                SelectRow("Inhalt der Playlist", PlaylistMode.labels[mode], PlaylistMode.labels, mode, active = mode != PlaylistMode.ALL) { mode = it }
                // T-051 (23 Nov 2026): can be switched on again; the section menus load playlists the same way
                if (!isActive) {
                    SelectRow("Zusätzlich angezeigt", if (shown) "An" else "Aus", listOf("An", "Aus"), if (shown) 0 else 1) { shown = it == 0 }
                }
                RefreshEditor(ctx, url, refresh) { refresh = it }
                ExpiryEditor(expiry, providerDay) { expiry = it }
                if (xtream) {
                    XtreamLogic.fromUrl(url)?.base?.let { main ->
                        Text("Hauptserver: $main", color = Color.White, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        HostHealthLine(main)
                    }
                    BackupFields(backups)
                    PillButton("+ Backup-Server") { backups.add("") }
                    Hint(BACKUP_HINT)
                    StatusLine(backupErr, color = DS.Error, fontSize = 15.sp)
                }
                // Actions (not part of the draft)
                if (!isActive) PillButton("Zur Hauptliste machen", modifier = Modifier.fillMaxWidth(), light = true) {
                    PlaylistStore.switchAsync(ctx, index); onClose()
                }
                ConfirmPill("Löschen") {
                    onClose()
                    PlaylistStore.remove(ctx, index)
                    if (PlaylistStore.lists.isEmpty()) onAdd()
                    else if (isActive) {
                        val u = PlaylistStore.lists[PlaylistStore.active].url
                        scope.launch { PlaylistStore.load(ctx, u, false) }
                    }
                }
            }
            }
            Hint("Änderungen gelten erst, wenn du „Übernehmen“ wählst.")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton("Übernehmen", light = true) {
                    val now = PlaylistManageLogic.Draft(name, mode, shown, backups.toList(), refresh)
                    val ch = PlaylistManageLogic.changes(orig, now)
                    if (ch.backups && !backupsValid(backups)) { backupErr = BACKUP_INVALID; return@PillButton }
                    // T-169 (#226): the login file address must be https, or http inside the home network after the permission
                    val rcNow = rcAddress.trim()
                    if (acct != null && rcNow.isNotEmpty() && !RemoteConfigLogic.mayRead(rcNow, rcHttp)) { rcErr = RC_ADDRESS_INVALID; return@PillButton }
                    val rcChanged = acct != null && (rcNow != (rcOrig?.address ?: "") || (rcNow.isNotEmpty() && rcHttp != (rcOrig?.allowHttp ?: false)))
                    if (rcChanged) {
                        RemoteConfig.set(ctx, url, if (rcNow.isEmpty()) null else RemoteConfigLogic.Setting(rcNow, rcHttp && rcNow.startsWith("http://", true)))
                        if (rcNow.isNotEmpty()) scope.launch { PlaylistStore.load(ctx, url, false) }
                    }
                    val newAddress = if (stalker != null) StalkerLogic.source(portal, mac, sn, id1, id2, stalker.model)?.encode()
                        else if (acct != null && xHost.trim().trimEnd('/') == acct.base && xUser == acct.user && xPass == acct.pass) PlaylistLogic.normalizeUrl(url)   // login not touched: the address stays byte for byte
                        else if (acct != null) XtreamLogic.withLogin(url, xHost, xUser, xPass)?.let { PlaylistLogic.normalizeUrl(it) }
                        else PlaylistLogic.normalizeUrl(address)
                    if (newAddress == null) { addressErr = if (stalker != null) STALKER_INVALID else PhoneEditLogic.ADDRESS_INVALID; return@PillButton }
                    val addressChanged = newAddress != PlaylistLogic.normalizeUrl(url)
                    if (ch.rename) PlaylistStore.rename(ctx, index, name)
                    if (ch.backups) PlaylistStore.setBackups(ctx, url, backups.toList())
                    if (ch.mode) PlaylistMode.set(ctx, url, mode)
                    if (ch.refresh) { PlaylistRefresh.set(ctx, url, refresh); Updater.apply(ctx) }
                    if (expiry != expiryOrig) { PlaylistExpiry.set(ctx, url, expiry); PlaylistExpiry.apply(ctx) }   // T-210
                    if (ch.shown && !shown) PlaylistStore.setShown(ctx, index, false)
                    // Main list: the mode is applied while parsing the stored list again (no download); retried while a
                    // load runs, in a scope that outlives this window
                    val mainMode = ch.mode && index == PlaylistStore.active
                    if (mainMode) PlaylistStore.modeChanged(ctx)
                    if ((ch.mode && !mainMode) || (ch.shown && !shown)) scope.launch {
                        // The mode is applied while parsing the stored list again (no download); then the extra lists are rebuilt
                        if (ch.mode && !mainMode && !PlaylistStore.reapplyLanguages(ctx)) PlaylistStore.applyMode(ctx)
                        if (ch.shown) PlaylistStore.applyMulti(ctx)
                    }
                    // Switched on: loaded in a scope that outlives this window (stored copy first, otherwise the server)
                    if (ch.shown && shown) PlaylistStore.showAsync(ctx, listOf(index))
                    // T-082: new main server: checked and loaded in the background, the settings above move with it
                    if (addressChanged) PlaylistStore.replaceAddressAsync(ctx, index, newAddress)
                    onClose()
                }
                PillButton("Abbrechen", light = false) { onClose() }
            }
        }
    }
}

/**
 * T-210: end date of a playlist (draft). Quick steps from the later of today and the set date, so an ended playlist
 * is extended from today. No calendar picker: the app has no date picker without material3.
 */
@Composable
private fun ExpiryEditor(day: Long?, providerDay: Long?, onChange: (Long?) -> Unit) {
    val today = PlaylistExpiry.today()
    val base = if (day == null || day < today) today else day
    Text(Lang.tr("Ablaufdatum"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    val info = when {
        day == null -> Lang.tr("Kein Ablaufdatum gesetzt")
        day < today -> Lang.tr("Abgelaufen am {0}").replace("{0}", PlaylistExpiry.format(day))
        else -> Lang.tr("Läuft am {0} ab (noch {1} Tage)").replace("{0}", PlaylistExpiry.format(day)).replace("{1}", (day - today).toString())
    }
    Text(info, color = Muted, fontSize = 15.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(Lang.tr("+1 Woche"), light = true) { onChange(PlaylistExpiryLogic.addDays(base, 7)) }
        PillButton(Lang.tr("+1 Monat"), light = true) { onChange(PlaylistExpiryLogic.addMonths(base, 1)) }
        PillButton(Lang.tr("+1 Jahr"), light = true) { onChange(PlaylistExpiryLogic.addMonths(base, 12)) }
        if (day != null) PillButton(Lang.tr("Kein Datum"), light = false) { onChange(null) }
    }
    if (providerDay != null && providerDay != day && PlaylistExpiryLogic.valid(providerDay)) {
        PillButton(Lang.tr("Datum vom Anbieter übernehmen ({0})").replace("{0}", PlaylistExpiry.format(providerDay)), modifier = Modifier.fillMaxWidth(), light = true) {
            onChange(providerDay)
        }
    }
    Hint(Lang.tr("Erinnerung 7 Tage, 1 Tag und am Tag vor dem Ablauf, als Benachrichtigung. Nach „Übernehmen“ gilt das Datum."))
}

/** T-083: shown when a Stalker portal or MAC address is not valid (German key, see DictT082). */
private const val STALKER_INVALID = "Portal-Adresse oder MAC-Adresse ungültig."

/** T-048b: refresh plan of one playlist (draft). Same choices as the general setting, plus "General setting". */
@Composable
private fun RefreshEditor(ctx: Context, url: String, spec: PlaylistRefreshLogic.Spec, onChange: (PlaylistRefreshLogic.Spec) -> Unit) {
    val modes = listOf("Allgemeine Einstellung", "Bei jedem Start", "Alle paar Stunden", "Täglich", "Wöchentlich", "Nur von Hand")
    SelectRow("Playlist aktualisieren", modes[spec.mode + 1], modes, spec.mode + 1, active = spec.mode != PlaylistRefreshLogic.GENERAL) {
        onChange(spec.copy(mode = it - 1))
    }
    if (spec.mode == 1) {
        val ivs = listOf(3, 6, 12, 24, 48)
        SelectRow("Abstand", "alle ${spec.intervalH} Stunden", ivs.map { "alle $it Stunden" }, ivs.indexOf(spec.intervalH).coerceAtLeast(0)) { onChange(spec.copy(intervalH = ivs[it])) }
    }
    if (spec.mode == 2 || spec.mode == 3) {
        if (spec.mode == 3) {
            val names = java.text.DateFormatSymbols(Lang.locale()).weekdays
            val dows = listOf(java.util.Calendar.MONDAY, java.util.Calendar.TUESDAY, java.util.Calendar.WEDNESDAY, java.util.Calendar.THURSDAY,
                java.util.Calendar.FRIDAY, java.util.Calendar.SATURDAY, java.util.Calendar.SUNDAY)
            SelectRow("Wochentag", names[spec.dow], dows.map { names[it] }, dows.indexOf(spec.dow).coerceAtLeast(0)) { onChange(spec.copy(dow = dows[it])) }
        }
        val hours = (0..23).map { String.format("%02d", it) }
        SelectRow("Stunde", hours[spec.hour], hours, spec.hour) { onChange(spec.copy(hour = it)) }
        val mins = listOf(0, 15, 30, 45)
        SelectRow("Minute", String.format("%02d", spec.minute), mins.map { String.format("%02d", it) }, mins.indexOf(spec.minute).coerceAtLeast(0)) { onChange(spec.copy(minute = mins[it])) }
    }
    if (spec.mode == PlaylistRefreshLogic.GENERAL) {
        Hint("Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.")
    } else {
        // Shown for the stored state of this list; a changed draft is calculated from the last refresh
        val plan = PlaylistRefreshLogic.plan(spec, General.plan())
        val last = PlaylistRefresh.lastFor(ctx, url)
        Text("Zuletzt aktualisiert: " + (if (last > 0) dayLabel(last / 1000) + " " + hhmm(last / 1000) else "noch nie"), color = Muted, fontSize = 15.sp)
        SettingsLogic.nextDue(plan, last, System.currentTimeMillis(), General.zone())?.let {
            Text("Nächste Aktualisierung: " + dayLabel(it / 1000) + " " + hhmm(it / 1000), color = Accent2, fontSize = 15.sp)
        }
    }
}

/** T-169 (#226): texts (German keys, see DictT169). */
private const val RC_HINT = "Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst."
private const val RC_ADDRESS_INVALID = "Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis."
