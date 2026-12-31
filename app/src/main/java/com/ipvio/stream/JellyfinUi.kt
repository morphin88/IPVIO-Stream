package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

/** What the window shows: kept while a title plays, so closing the player returns to the same list. */
private object JellyfinPlace {
    var type by mutableStateOf<String?>(null)
    var series by mutableStateOf<JellyfinLogic.Entry?>(null)
    var list by mutableStateOf<List<JellyfinLogic.Entry>?>(null)
    var more by mutableStateOf(false)
}

/** T-709: the window of the Jellyfin library. */
@Composable
internal fun JellyfinHost() {
    if (!Jellyfin.open) return
    val ctx = LocalContext.current
    var account by remember { mutableStateOf(Jellyfin.account(ctx)) }
    fun close() { Jellyfin.open = false }
    fun back() {
        when {
            JellyfinPlace.series != null -> { JellyfinPlace.series = null; JellyfinPlace.list = null }
            JellyfinPlace.type != null -> { JellyfinPlace.type = null; JellyfinPlace.list = null }
            else -> close()
        }
    }
    PageWindow({ back() }) {
        Box(Modifier.fillMaxSize().background(DS.Scrim), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 760.dp).fillMaxWidth(0.92f).touchCard().windowSurface().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WindowTitle("Jellyfin")
                val a = account
                if (a == null) SignInForm(ctx, { close() }) { account = Jellyfin.account(ctx) }
                else Library(ctx, a, { back() }, { close() }) {
                    Jellyfin.signOut(ctx)
                    JellyfinPlace.type = null; JellyfinPlace.series = null; JellyfinPlace.list = null
                    account = null
                }
            }
        }
    }
}

@Composable
private fun SignInForm(ctx: Context, onCancel: () -> Unit, onDone: () -> Unit) {
    var address by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val first = remember { FocusRequester() }
    fun signIn() {
        if (busy) return
        busy = true
        scope.launch {
            val result = Jellyfin.signIn(ctx, address, name, password)
            busy = false
            if (result == Jellyfin.SignIn.OK) onDone()
            else AppToast.show(ctx, Lang.tr(when (result) {
                Jellyfin.SignIn.BAD_ADDRESS -> "Bitte eine gültige Serveradresse eingeben"
                Jellyfin.SignIn.REFUSED -> "Anmeldung abgelehnt"
                Jellyfin.SignIn.NO_KEYSTORE -> "Anmelden ist auf diesem Gerät nicht möglich: kein sicherer Schlüsselspeicher"
                else -> "Server nicht erreichbar"
            }))
        }
    }
    LaunchedEffect(Unit) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { first.requestFocus() }.getOrDefault(false) } }
    Hint("Dein eigener Jellyfin-Server. Das Passwort wird nicht gespeichert, der Zugangsschlüssel nur verschlüsselt auf diesem Gerät.")
    Field(address, { address = it }, "Serveradresse, z. B. 192.168.1.10:8096", phone = PhoneKeyboardLogic.Mode.SHARED)
    Field(name, { name = it }, "Benutzername", phone = PhoneKeyboardLogic.Mode.SHARED)
    Field(password, { password = it }, "Passwort", password = true)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(if (busy) "Wird angemeldet …" else "Anmelden", Modifier.focusRequester(first), light = true) { signIn() }
        PillButton("Abbrechen") { onCancel() }
    }
}

@Composable
private fun Library(ctx: Context, a: Jellyfin.Account, onBack: () -> Unit, onClose: () -> Unit, onSignOut: () -> Unit) {
    val scope = rememberCoroutineScope()
    val first = remember { FocusRequester() }
    var failed by remember { mutableStateOf(false) }
    val type = JellyfinPlace.type
    val series = JellyfinPlace.series
    fun load(start: Int) {
        failed = false
        scope.launch {
            val path = if (series != null) JellyfinLogic.episodesPath(a.userId, series.id) else JellyfinLogic.listPath(a.userId, type ?: return@launch, start)
            val got = Jellyfin.get(ctx, a, path)
            if (got == null) failed = true
            else {
                JellyfinPlace.list = if (start == 0) got else JellyfinPlace.list.orEmpty() + got
                JellyfinPlace.more = series == null && got.size == JellyfinLogic.PAGE
            }
        }
    }
    LaunchedEffect(type, series) { if (type != null && JellyfinPlace.list == null) load(0) }
    LaunchedEffect(type, series, JellyfinPlace.list == null) {
        focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { first.requestFocus() }.getOrDefault(false) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        PillButton(if (type == null) "Schließen" else "Zurück", Modifier.focusRequester(first), light = true) { onBack() }
        if (type == null) {
            PillButton("Filme") { JellyfinPlace.type = "Movie" }
            PillButton("Serien") { JellyfinPlace.type = "Series" }
            PillButton("Abmelden") { onSignOut() }
        } else PillButton("Schließen") { onClose() }
    }
    if (type == null) return
    if (series != null) Text(raw = true, text = series.name, color = Muted)
    val list = JellyfinPlace.list
    when {
        failed -> Hint("Server nicht erreichbar")
        list == null -> Hint("Wird geladen …")
        list.isEmpty() -> Hint("Nichts gefunden.")
        else -> LazyColumn(Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(list, key = { it.id }) { e ->
                PillRow(Alignment.CenterVertically) {
                    AsyncImage(JellyfinLogic.posterUrl(a.base, e.id), null, Modifier.size(32.dp, 46.dp), contentScale = ContentScale.Crop)
                    PillButton(JellyfinLogic.label(e) + if (e.played) " ✓" else "", raw = true) {
                        if (e.type == "Series") { JellyfinPlace.list = null; JellyfinPlace.series = e }
                        else Jellyfin.choose(a, e, JellyfinLogic.label(e))
                    }
                }
            }
            if (JellyfinPlace.more) item { SmallPill("Mehr laden") { load(list.size) } }
        }
    }
}
