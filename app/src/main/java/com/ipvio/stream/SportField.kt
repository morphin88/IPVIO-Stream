package com.ipvio.stream

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * T-711 (#624): the field of a running football game, from the data the hub loads anyway. Behind by the delay of the score
 * window, so it is not ahead of the picture.
 */
@Composable
internal fun HubFieldPanel(g: SportData.Game, modifier: Modifier = Modifier) {
    var history by remember(g.key) { mutableStateOf(emptyList<Pair<Long, PlayingFieldLogic.Situation?>>()) }
    var now by remember(g.key) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(g.key, g.situation) { history = PlayingFieldLogic.seen(history, g.situation, System.currentTimeMillis()) }
    LaunchedEffect(g.key) { while (true) { delay(5_000); now = System.currentTimeMillis() } }
    val s = PlayingFieldLogic.delayed(history, maxOf(now, System.currentTimeMillis()), SportAlerts.delaySec * 1000L)
    HubPanel(modifier) {
        Text("Spielfeld", color = Tok.TextHi, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (s == null) {
            Text("Das Spielfeld folgt etwas später, damit es dem Bild nicht voraus ist.", color = Tok.TextLow, fontSize = 12.5.sp)
            return@HubPanel
        }
        val pos = PlayingFieldLogic.position(s.spot, g.home.abbr, g.away.abbr)
        val homeHas = s.possession == g.home.id
        val gain = if (pos != null && s.possession.isNotEmpty()) PlayingFieldLogic.toGain(pos, s.distance, homeHas) else null
        val turf = Surf2
        val zone = Surf
        val line = Tok.TextLow
        val ball = DS.Warning
        val first = Accent2
        Canvas(Modifier.fillMaxWidth().height(64.dp)) {
            // two end zones of 10 yards around the 100 yards of play
            val yard = size.width / 120f
            fun x(p: Int) = (10 + p) * yard
            drawRect(zone, size = size)
            drawRect(turf, topLeft = Offset(x(0), 0f), size = Size(100 * yard, size.height))
            for (p in 0..100 step 10) drawLine(line, Offset(x(p), 0f), Offset(x(p), size.height), strokeWidth = if (p == 50) 3f else 1.5f)
            if (gain != null) drawLine(first, Offset(x(gain), 0f), Offset(x(gain), size.height), strokeWidth = 5f)
            if (pos != null) {
                drawLine(ball, Offset(x(pos), 0f), Offset(x(pos), size.height), strokeWidth = 3f)
                drawCircle(ball, radius = size.height / 9f, center = Offset(x(pos), size.height / 2f))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(raw = true, text = g.home.abbr + if (s.possession == g.home.id) " ●" else "", color = Tok.TextMid, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
            Text(raw = true, text = s.downText, color = Tok.TextHi, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text(raw = true, text = (if (s.possession == g.away.id) "● " else "") + g.away.abbr, color = Tok.TextMid, fontSize = 12.5.sp,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End)
        }
        if (s.lastPlay.isNotBlank()) Text(raw = true, text = s.lastPlay, color = Tok.TextLow, fontSize = 12.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
