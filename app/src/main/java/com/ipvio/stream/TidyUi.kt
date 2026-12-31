package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** T-705 (#620): applies and undoes the clean-up with the existing settings, per profile. */
internal object Tidy {
    private fun prefs(c: Context) = Profiles.sp(c, "ipvio_tour")

    fun done(c: Context): TidyLogic.Done? = TidyLogic.decode(prefs(c).getString("done", ""))

    /** Reads what the Live TV list holds. Main thread for the settings, the counting in the background. */
    suspend fun look(c: Context): TidyLogic.Found {
        HiddenCats.init(c)
        EventNames.init(c)
        ChannelLogos.init(c)
        AppSettings.init(c)
        val hidden = HiddenCats.list.toHashSet()
        val channels = PlaylistStore.channels
        val bundleOn = General.bundleLive
        val prefixesHidden = AppSettings.hidePrefixes
        val eventsOn = EventNames.on
        val logosOn = ChannelLogos.mode != LogoLogic.OFF
        return withContext(Dispatchers.Default) {
            val live = channels.filter { it.kind == Kind.LIVE && it.group !in hidden }
            val categories = live.groupBy { it.group }.map { (name, list) ->
                TidyLogic.Category(name, CountryTagLogic.keyOf(name, list.first().lang), list.size, list.count { TidyLogic.isDivider(it.title) })
            }
            val now = System.currentTimeMillis() / 1000
            val zone = EventNameLogic.zoneFor(EventNames.zoneChoice, General.zone())
            TidyLogic.Found(
                categories,
                duplicates = live.size - LiveBundleLogic.bundle(live).list.size,
                prefixed = live.count { CountryTagLogic.ofTitle(it.title) != null },
                events = live.count { EventNameLogic.parse(it.title, now, zone) != null },
                noLogo = live.count { it.logo.isNullOrBlank() },
                bundleOn = bundleOn, prefixesHidden = prefixesHidden, eventsOn = eventsOn, logosOn = logosOn
            )
        }
    }

    fun apply(c: Context, hide: List<String>, switches: Set<TidyLogic.Step>) {
        val before = done(c)
        hide.forEach { HiddenCats.hide(c, it) }
        for (s in switches) turn(c, s, true)
        val all = TidyLogic.Done((before?.hidden.orEmpty() + hide).distinct(), before?.switches.orEmpty() + switches)
        prefs(c).edit().putString("done", TidyLogic.encode(all)).apply()
    }

    fun undo(c: Context) {
        val d = done(c) ?: return
        HiddenCats.init(c)
        d.hidden.forEach { HiddenCats.show(c, it) }
        for (s in d.switches) turn(c, s, false)
        prefs(c).edit().remove("done").apply()
    }

    private fun turn(c: Context, step: TidyLogic.Step, on: Boolean) {
        when (step) {
            TidyLogic.Step.NAMES -> AppSettings.setHidePrefixes(c, on)
            TidyLogic.Step.DUPLICATES -> General.setBundleLive(c, on)
            TidyLogic.Step.EVENTS -> EventNames.setOn(c, on)
            TidyLogic.Step.LOGOS -> ChannelLogos.setMode(c, if (on) LogoLogic.MISSING else LogoLogic.OFF)
            TidyLogic.Step.COUNTRIES, TidyLogic.Step.EMPTY -> {}
        }
    }
}

/** The guided clean-up: one page per step that applies, then the summary. Nothing changes before "Apply". */
@Composable
internal fun TidyDialog(ctx: Context, onClose: () -> Unit) {
    val found by produceState<TidyLogic.Found?>(null) { value = Tidy.look(ctx) }
    var page by remember { mutableIntStateOf(0) }
    var leftOut by remember { mutableStateOf(emptySet<String>()) }
    var hideEmpty by remember { mutableStateOf(true) }
    var switches by remember { mutableStateOf(emptySet<TidyLogic.Step>()) }
    val forward = remember { FocusRequester() }
    PageWindow(onClose) {
        Box(Modifier.fillMaxSize().background(DS.Scrim).touchScrim(onClose), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 640.dp).fillMaxWidth(0.92f).touchCard().windowSurface().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WindowTitle("Playlist aufräumen")
                val f = found
                val steps = f?.let { TidyLogic.steps(it) }.orEmpty()
                LaunchedEffect(page, f == null) { focusSoon(FocusSwapLogic.waitMs(600)) { runCatching { forward.requestFocus() }.getOrDefault(false) } }
                val step = steps.getOrNull(page)
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when {
                        f == null -> Hint("Die Playlist wird angesehen …")
                        steps.isEmpty() -> Hint("Hier gibt es nichts aufzuräumen.")
                        step == TidyLogic.Step.COUNTRIES -> {
                            Hint("Welche Länder willst du behalten? Kategorien ohne erkennbares Land bleiben immer.")
                            TidyLogic.countries(f.categories).forEach { (key, count) ->
                                ToggleRow(countryRowName(key), "$count Kategorien", key !in leftOut) { keep -> leftOut = if (keep) leftOut - key else leftOut + key }
                            }
                        }
                        step == TidyLogic.Step.EMPTY -> {
                            Hint("Kategorien, die nur Trennzeilen enthalten.")
                            ToggleRow("Ausblenden", TidyLogic.empty(f.categories).take(5).joinToString(", ") { it.name }, hideEmpty) { hideEmpty = it }
                        }
                        step != null -> {
                            val (title, text) = when (step) {
                                TidyLogic.Step.NAMES -> "Lesbare Sendernamen" to "Blendet Länder- und Anbieterkürzel vor den Namen aus."
                                TidyLogic.Step.DUPLICATES -> "Doppelte Sender zusammenfassen" to "Qualitäten desselben Senders stehen in einer Zeile. Die anderen bleiben als Ersatz."
                                TidyLogic.Step.EVENTS -> "Uhrzeiten aus Sendernamen lesen" to "Event-Sender zeigen ihr Spiel als Sendung."
                                else -> "Fehlende Senderlogos ergänzen" to "Lädt Logos aus der Sammlung iptv-org. Sie sieht dabei die IP-Adresse deines Geräts."
                            }
                            ToggleRow(title, text, step in switches) { on -> switches = if (on) switches + step else switches - step }
                        }
                        else -> {
                            val hide = TidyLogic.toHide(f.categories, leftOut, hideEmpty)
                            val channels = f.categories.filter { it.name in hide }.sumOf { it.channels }
                            Hint("Ausgeblendete Kategorien: ${hide.size}")
                            Hint("Ausgeblendete Sender: $channels")
                            Hint("Du kannst das jederzeit rückgängig machen: Einstellungen > Playlists > „Aufräumen rückgängig machen“.")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val last = f != null && page >= steps.size
                    PillButton(
                        if (steps.isEmpty() && f != null) "Schließen" else if (last) "Anwenden" else "Weiter",
                        Modifier.focusRequester(forward), light = true
                    ) {
                        if (f == null) return@PillButton
                        if (steps.isEmpty()) onClose()
                        else if (last) {
                            Tidy.apply(ctx, TidyLogic.toHide(f.categories, leftOut, hideEmpty), switches)
                            onClose()
                        } else page++
                    }
                    if (page > 0) PillButton("Zurück") { page-- }
                    PillButton("Abbrechen") { onClose() }
                }
            }
        }
    }
}
