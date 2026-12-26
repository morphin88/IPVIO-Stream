package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ipvio.stream.SmartCatPrefsLogic as L
import com.ipvio.stream.SmartCatTexts as T

/**
 * T-276h: "Categories" on the page of a movie or series: adds it to or removes it from the hubs and the collections by hand. A
 * press steps through automatic, added and removed; a mark wins over the rule. [button] draws the button of the page.
 */
@Composable
internal fun SmartCatMarks(ctx: Context, item: Item, button: @Composable (label: String, onClick: () -> Unit) -> Unit) {
    if (item.kind == Kind.LIVE) return
    val s = remember(SmartCatSettings.version, Profiles.active) { SmartCatSettings.settings(ctx) }
    val works = remember { MetaRepo.enabled() }
    if (!s.mayLoad(works)) return
    var open by remember(item.id) { mutableStateOf(false) }
    var pinFor by remember { mutableStateOf<(() -> Unit)?>(null) }
    button(T.MARKS) { open = true }
    if (open) {
        val marks = remember(SmartCatSettings.version) { SmartCatSettings.marks(ctx) }
        val targets = remember(s) {
            buildList {
                if (s.animeHub(works)) add(L.T_ANIME to T.ANIME_HUB)
                if (s.kidsHub(works)) add(L.T_KIDS to T.KIDS_HUB)
                val isTv = item.kind == Kind.SERIES
                CollectionRules.GENERAL.filter { s.collOn(it.key) && it.rule(isTv) != null }.forEach { add(it.key to T.name(it.key)) }
            }
        }
        val state = targets.map { marks[L.MarkKey(it.first, item.mk)] ?: SmartCatLogic.Mark.AUTO }
        val labels = targets.indices.map { i ->
            val name = Lang.tr(targets[i].second)
            when (state[i]) {
                SmartCatLogic.Mark.AUTO -> name
                SmartCatLogic.Mark.IN -> name + " · " + Lang.tr(T.MARKS_ADDED)
                SmartCatLogic.Mark.OUT -> name + " · " + Lang.tr(T.MARKS_REMOVED)
            }
        }
        val icons = state.map { when (it) { SmartCatLogic.Mark.IN -> AIcon.Plus; SmartCatLogic.Mark.OUT -> AIcon.Close; else -> null } }
        OptionPopup(labels, -1, { open = false }, icons) { i ->
            val target = targets[i].first
            val next = L.nextMark(state[i])
            val change = { SmartCatSettings.setMark(ctx, target, item.mk, next); Unit }
            if (L.markNeedsPin(target, next) && Parental.hasPinFor(ctx, Profiles.active)) { open = false; pinFor = change }
            else change()
        }
    }
    pinFor?.let { change -> SmartCatPin(ctx, T.MARKS_PIN_HINT, { pinFor = null }) { pinFor = null; change(); open = true } }
}
