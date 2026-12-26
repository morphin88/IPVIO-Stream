package com.ipvio.stream

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/*
 * Round 17b – Live TV in "Cinematic" style (design image 3): on the right, large, what is on now (LIVE, title, description,
 * timeline) and what comes next (T-472: one row each). T-635: the page has the plain background; the full-screen tint and faint
 * logo of the highlighted channel were removed because they were redrawn on every frame of a fade while stepping through channels.
 * T-638: no cross-fade either, the next channel simply stands there; the coming shows follow [UpcomingLogic.LIST_DELAY_MS] later.
 */

/** What is on the highlighted channel: large, with timeline and the next shows. */
@Composable
fun LiveNowPanel(ch: Item?, clock: LiveClock, modifier: Modifier = Modifier, compact: Boolean = false) {
    val c = ch ?: return
    // null = still loading (cached data is shown right away); T-568: read again when the show ends or the guide arrives.
    // T-638: a state of its own per channel, so the shows of the channel before never stand under the new name
    val shows by key(c.id) { liveShows(c, clock) }
    // T-638: the coming shows are built only when the cursor has stayed a moment; false again at once for another channel
    var listDue by remember(c.id) { mutableStateOf(false) }
    if (!compact) LaunchedEffect(c.id) { delay(UpcomingLogic.LIST_DELAY_MS); listDue = true }
    val loaded = shows.list
    val epg = loaded ?: emptyList()
    val nowE = Epg.current(epg)
    // T-472: the panel takes the whole height it is given, so the list of coming shows knows how many rows fit
    Column(if (compact) modifier.fillMaxWidth() else modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(dpx(if (compact) 8 else 18))) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(14))) {
            LiveBadge()
            Text(raw = true, text = c.shownTitle + (nowE?.let { "  ·  " + hhmm(it.start) + " – " + hhmm(it.end) } ?: ""),
                color = Tok.TextMid, fontSize = spx(if (compact) 16 else 20), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // Compact (channel search): smaller title and a short description so the input field above the keyboard has room
        Text(raw = true, text = nowE?.title ?: c.shownTitle, color = Tok.TextHi,
            fontSize = spx(if (compact) 34 else 48), lineHeight = spx(if (compact) 36 else 52),
            fontWeight = FontWeight.ExtraBold, letterSpacing = (if (compact) -0.5 else -1.2).sp,
            maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis)
        nowE?.desc?.takeIf { it.isNotBlank() }?.let {
            Text(raw = true, text = it, color = Tok.TextMid, fontSize = spx(if (compact) 16 else 21), lineHeight = spx(if (compact) 22 else 30),
                maxLines = if (compact) 2 else 3, overflow = TextOverflow.Ellipsis)
        }
        if (nowE != null) {
            val frac = ((System.currentTimeMillis() / 1000 - nowE.start).toFloat() / (nowE.end - nowE.start).coerceAtLeast(1)).coerceIn(0f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(16))) {
                Text(raw = true, text = hhmm(nowE.start), color = Muted, fontSize = spx(17))
                // T-114 (DESIGN.md 4.2): 3 dp line, no track
                KeyProgress(frac, false, Modifier.weight(1f))
                Text(raw = true, text = hhmm(nowE.end), color = Muted, fontSize = spx(17))
            }
        }
        // T-472: only from the data already loaded, never a request of its own. Nothing stands below, so nothing moves when it appears
        if (listDue) UpcomingList(epg, nowE, Modifier.weight(1f).fillMaxWidth().padding(top = dpx(8), bottom = dpx(24)))
        if (loaded != null && nowE == null && epg.isEmpty()) Text("Für diesen Sender gibt es kein Programm.", color = Muted, fontSize = spx(18))
    }
}

/** One coming show, with its texts already formatted. [day] is set on the first show of another day. */
private class UpcomingRow(val time: String, val title: String, val day: String?)

/**
 * T-472: the coming shows as flat rows one below the other, the start time on the left, the first marked "Danach". Only as
 * many rows as fit completely are placed, so no row is ever cut off. Not focusable, like the two cards before.
 */
@Composable
private fun UpcomingList(epg: List<EpgEntry>, nowE: EpgEntry?, modifier: Modifier) {
    val rows = remember(epg, nowE, General.timeFmt, General.sys24, General.tzId) {
        val now = System.currentTimeMillis() / 1000
        val shows = UpcomingLogic.shows(epg, nowE, now)
        val days = UpcomingLogic.dayHeads(dayLabel(now), shows.map { dayLabel(it.start) })
        shows.mapIndexed { i, e -> UpcomingRow(hhmm(e.start), e.title, days[i]) }
    }
    if (rows.isEmpty()) return
    // One width for all start times, so the titles stand below each other (12-hour clock and large text included)
    val timeStyle = TextStyle(fontSize = spx(17), fontWeight = FontWeight.Bold, fontFamily = General.fontFamily(), fontFeatureSettings = "tnum")
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val timeWidth = remember(rows, timeStyle, density) { with(density) { rows.maxOf { measurer.measure(it.time, timeStyle, maxLines = 1).size.width }.toDp() } }
    FittingColumn(modifier, dpx(6)) {
        rows.forEachIndexed { i, r ->
            Column {
                if (r.day != null) Text(raw = true, text = r.day, color = Muted, fontSize = spx(14), fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.padding(start = dpx(18), top = dpx(4), bottom = dpx(4)))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(DS.RadiusKey)).background(Surf).padding(horizontal = dpx(18), vertical = dpx(11)),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(dpx(18))
                ) {
                    Text(raw = true, text = r.time, color = if (i == 0) Accent2 else Muted, fontSize = spx(17), fontWeight = FontWeight.Bold,
                        style = TNUM, maxLines = 1, softWrap = false, modifier = Modifier.width(timeWidth))
                    Text(raw = true, text = r.title, color = Tok.TextHi, fontSize = spx(20), fontWeight = if (i == 0) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    if (i == 0) Text("Danach", color = Accent2, fontSize = spx(15), fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
    }
}

/** A column that places its children from the top only as long as each one fits completely. */
@Composable
private fun FittingColumn(modifier: Modifier, gap: Dp, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val space = gap.roundToPx()
        val free = constraints.copy(minWidth = constraints.maxWidth, minHeight = 0, maxHeight = Constraints.Infinity)
        val placed = measurables.map { it.measure(free) }
        val count = UpcomingLogic.fit(placed.map { it.height }, space, constraints.maxHeight)
        layout(constraints.maxWidth, constraints.maxHeight) {
            var y = 0
            for (i in 0 until count) { placed[i].placeRelative(0, y); y += placed[i].height + space }
        }
    }
}

/** "LIVE" with a pulsing dot (calm without animations). T-114 (DESIGN.md 4.2): outline badge in the live red instead of a red block. */
@Composable
fun LiveBadge() {
    KeySign("LIVE", fill = DS.SignLive, ink = Color.White)   // still, nothing redraws
}
