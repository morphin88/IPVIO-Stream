package com.ipvio.stream

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import com.ipvio.stream.SmartCatTexts as T
import kotlinx.coroutines.withContext

/**
 * T-276d: Settings > Genres & categories > Smart categories. Main switch, state of the loading, "Update now" and one chip per
 * collection. The first time the switch goes on a dialog shows the number of TMDB requests; without a yes it stays off.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SmartCatSettingsBlock(ctx: Context) {
    val keyWorks = remember { MetaRepo.enabled() }
    val s = remember(SmartCatSettings.version, Profiles.active) { SmartCatSettings.settings(ctx) }
    // T-276h: after a restore the consent is missing on this device: the switch shows off and asks again
    val on = s.mayLoad(keyWorks)
    var ask by remember { mutableStateOf(false) }
    var askAnime by remember { mutableStateOf(false) }
    var askKids by remember { mutableStateOf(false) }
    // T-276g: a change that opens the Kids hub for more titles waits for the PIN of the profile
    var pinFor by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun guarded(after: SmartCatPrefsLogic.Settings, change: () -> Unit) {
        if (SmartCatPrefsLogic.loosensKids(s, after) && Parental.hasPinFor(ctx, Profiles.active)) pinFor = change else change()
    }

    ToggleRow(T.MAIN, T.MAIN_DESC, on) { v ->
        if (!keyWorks) return@ToggleRow
        if (v && !s.consent) ask = true
        else { SmartCatSettings.setFlag(ctx, SmartCatPrefsLogic.K_ON, v); SmartCatFetch.restart(ctx) }
    }
    if (!keyWorks) SettingBox { Hint(T.NO_KEY) }
    if (on) {
        // T-276f: the Anime hub asks again, because its lists raise the number of requests
        ToggleRow(T.ANIME_HUB, T.ANIME_HUB_DESC, s.animeHub(keyWorks)) { v ->
            if (v && !s.consentAnime) askAnime = true
            else { SmartCatSettings.setFlag(ctx, SmartCatPrefsLogic.K_ANIME, v); SmartCatFetch.restart(ctx) }
        }
        if (s.animeHub(keyWorks)) ToggleRow(T.HIDE_ANIME, T.HIDE_DESC, s.hideAnime) { v ->
            SmartCatSettings.setFlag(ctx, SmartCatPrefsLogic.K_HIDE_ANIME, v)
        }
        // T-276g: the Kids hub has its own consent: its lists and one request per title for the age rating
        ToggleRow(T.KIDS_HUB, T.KIDS_HUB_DESC, s.kidsHub(keyWorks)) { v ->
            if (v && !s.consentKids) askKids = true
            else { SmartCatSettings.setFlag(ctx, SmartCatPrefsLogic.K_KIDS, v); SmartCatFetch.restart(ctx) }
        }
        if (s.kidsHub(keyWorks)) {
            val country = SmartCatFetch.country()
            val steps = SmartCatLogic.AGE_STEPS
            val names = steps.map { Lang.tr(T.ageName(it, country)) }
            val selected = steps.indexOf(s.kidsAge).coerceAtLeast(0)
            SelectRow(T.AGE_LABEL, names[selected], names, selected) { i ->
                val age = steps[i]
                guarded(s.copy(kidsAge = age)) { SmartCatSettings.setKidsAge(ctx, age) }
            }
            ToggleRow(T.UNRATED, T.UNRATED_DESC, s.kidsUnrated) { v ->
                guarded(s.copy(kidsUnrated = v)) { SmartCatSettings.setFlag(ctx, SmartCatPrefsLogic.K_KIDS_UNRATED, v) }
            }
            if (SmartCatFetch.agesAll > 0) SettingBox { Hint(T.ages(SmartCatFetch.agesDone, SmartCatFetch.agesAll)) }
            ToggleRow(T.HIDE_KIDS, T.HIDE_DESC, s.hideKids) { v -> SmartCatSettings.setFlag(ctx, SmartCatPrefsLogic.K_HIDE_KIDS, v) }
        }
        if (s.kids) SettingBox {
            Hint(T.NOT_A_LOCK)
            PillRow { PillButton(T.OPEN_PROFILES) { SettingsNav.openPage = SettingsNav.PROFILES } }
        }
        val lists = remember(s) { s.lists() }
        val progress by produceState<Pair<Int, Int>?>(null, s, SmartCatFetch.running, SmartCatFetch.pages / 5) {
            if (s.consent) value = withContext(BgWork.io) { runCatching { SmartCatLogic.progress(SmartCatStore.get(ctx).states(), lists) }.getOrNull() } ?: value
        }
        // T-479: state and collections each in one box, as on the other settings pages (B-595)
        SettingBox {
            progress?.let { (ready, all) -> Hint(if (SmartCatFetch.running) T.loading(ready, all) else T.loaded(ready, all)) }
            SmartCatTitles.coverage?.let { (withId, all) -> Hint(T.coverage(withId, all)) }
            PillRow { PillButton(T.UPDATE) { SmartCatFetch.restart(ctx, refresh = true) } }
            Hint(T.minHint(SmartCatLogic.MIN_TITLES))
        }
        T.GROUPS.forEach { (heading, colls) ->
            SectionTitle(heading)
            SettingBox {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    colls.forEach { (key, name) ->
                        ChoiceChip(name, s.collOn(key)) { SmartCatSettings.setCollection(ctx, key, !s.collOn(key)); SmartCatFetch.restart(ctx) }
                    }
                }
            }
        }
    }
    if (ask) ConsentDialog(T.askText(SmartCatLogic.maxRequests(s.lists())), onCancel = { ask = false }) {
        ask = false
        SmartCatSettings.agree(ctx)
        SmartCatFetch.restart(ctx)
    }
    if (askAnime) ConsentDialog(T.askText(SmartCatLogic.maxRequests(s.copy(anime = true).lists(animeLists = true))), onCancel = { askAnime = false }) {
        askAnime = false
        SmartCatSettings.agreeAnime(ctx)
        SmartCatFetch.restart(ctx)
    }
    if (askKids) {
        // The number depends on the titles of the playlist, so it is counted first
        val requests by produceState<Int?>(null) {
            value = withContext(BgWork.io) { runCatching { SmartCatFetch.kidsRequests(ctx, s) }.getOrNull() }
        }
        val n = requests
        if (n == null) SettingBox { Hint(T.COUNTING) }
        else ConsentDialog(T.askKidsText(n), onCancel = { askKids = false }) {
            askKids = false
            SmartCatSettings.agreeKids(ctx)
            SmartCatFetch.restart(ctx)
        }
    }
    pinFor?.let { change -> SmartCatPin(ctx, T.PIN_HINT, { pinFor = null }) { pinFor = null; change() } }
}

/** The question before the first request. The shared question window puts the focus on "Cancel", so a stray OK agrees to nothing. */
@Composable
private fun ConsentDialog(text: String, onCancel: () -> Unit, onAgree: () -> Unit) =
    AskDialog(T.ASK_TITLE, text, yes = T.AGREE, onNo = onCancel, no = T.CANCEL, danger = false, onYes = onAgree)

/** T-276g/h: a change that lets more titles into the Kids hub asks for the PIN of the profile; [onOk] runs only after the right one. */
@Composable
internal fun SmartCatPin(ctx: Context, hint: String, onClose: () -> Unit, onOk: () -> Unit) {
    var err by remember { mutableStateOf<String?>(null) }
    AppDialog(onClose) {
        WindowCard(420.dp, scroll = true) {
            PinPad(T.PIN_TITLE, hint, err, { if (Parental.verify(ctx, it)) onOk() else err = Parental.pinError() }, onClose)
        }
    }
}
