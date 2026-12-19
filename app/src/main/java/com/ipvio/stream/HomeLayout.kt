package com.ipvio.stream

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A block in the block builder (row or widget). [fixed] = always stays in first place, can only be switched on and off. */
class LayoutBlock(val id: String, val title: String, val sub: String, val fixed: Boolean = false)

/**
 * Block builder for the home screen and Boomer mode: every row and every widget is a block that can be switched on and off and moved to a
 * different place. Stored per profile under [prefName].
 */
open class BlockLayout(private val prefName: String, val blocks: List<LayoutBlock>, private val defaultHidden: Set<String>) {
    private val fixedId: String? = blocks.firstOrNull { it.fixed }?.id

    var order by mutableStateOf(blocks.map { it.id })
        private set
    var hidden by mutableStateOf(defaultHidden)
        private set

    private fun prefs(c: Context) = Profiles.sp(c, prefName)

    fun block(id: String): LayoutBlock? = blocks.firstOrNull { it.id == id }
    open fun shown(id: String): Boolean = id !in hidden

    /** Remove unknown entries, append missing ones (new blocks) at the end, the fixed block always first. */
    private fun normalize(l: List<String>): List<String> {
        val out = ArrayList<String>()
        for (id in l) if (id != fixedId && block(id) != null && id !in out) out.add(id)
        for (b in blocks) if (b.id != fixedId && b.id !in out) out.add(b.id)
        if (fixedId != null) out.add(0, fixedId)
        return out
    }

    fun init(c: Context) {
        val p = prefs(c)
        order = normalize((p.getString("order", "") ?: "").split(",").filter { it.isNotBlank() })
        hidden = if (p.contains("hidden")) (p.getString("hidden", "") ?: "").split(",").filter { it.isNotBlank() }.toSet() else defaultHidden
        // The fixed block (the big slideshow) always stays first, but it can be hidden like any other block
    }

    private fun save(c: Context) {
        prefs(c).edit().putString("order", order.joinToString(",")).putString("hidden", hidden.joinToString(",")).apply()
    }

    open fun setShown(c: Context, id: String, on: Boolean) { hidden = if (on) hidden - id else hidden + id; save(c) }

    fun move(c: Context, id: String, delta: Int) {
        val i = order.indexOf(id)
        val j = i + delta
        val min = if (fixedId != null) 1 else 0
        if (i < min || j < min || j >= order.size) return
        val l = order.toMutableList()
        l.removeAt(i); l.add(j, id)
        order = l; save(c)
    }

    open fun reset(c: Context) { order = blocks.map { it.id }; hidden = defaultHidden; save(c) }

    /** The blocks in the order the screen really shows them (the live miniature uses this). */
    open fun displayOrder(): List<String> = order
}

private val HOME_BLOCKS = listOf(
    LayoutBlock("hero", "Große Slideshow", "Großes Bild oben mit aktuellen Filmen und Serien", fixed = true),
    LayoutBlock("tiles", "Kacheln", "Live TV, Filme, Serien, Favoriten und Meine Liste"),
    LayoutBlock("resume", "Weiterschauen", "Dort weitermachen, wo du aufgehört hast"),
    LayoutBlock("favch", "Meine Sender", "Deine Live-Favoriten als Reihe"),
    LayoutBlock("chnow", "Live TV gerade", "Was jetzt auf deinen Sendern läuft"),
    LayoutBlock("trend", "Top 10 heute", "Die beliebtesten Titel des Tages"),
    LayoutBlock("because", "Weil du etwas geschaut hast", "Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie"),
    LayoutBlock("wl", "Meine Liste", "Titel, die du dir gemerkt hast"),
    LayoutBlock("histlive", "Zuletzt geschaut · Live TV", "Die zuletzt gesehenen Sender mit aktuellem Programm"),
    LayoutBlock("hist", "Zuletzt geschaut", "Alles, was du zuletzt gestartet hast"),
    LayoutBlock("newm", "Neue Filme", "Zuletzt hinzugefügte Filme"),
    LayoutBlock("topm", "Beste Filme", "Die am besten bewerteten Filme"),
    LayoutBlock("news", "Neue Serien", "Zuletzt hinzugefügte Serien"),
    LayoutBlock("tops", "Beste Serien", "Die am besten bewerteten Serien"),
    LayoutBlock("sg", "Serien nach Genre", "Reihen für die häufigsten Serien-Genres"),
    LayoutBlock("mg", "Filme nach Genre", "Reihen für die häufigsten Film-Genres")
)

/** Home screen: new blocks are hidden by default so it looks as before until someone switches them on. */
object HomeLayout : BlockLayout("ipvio_homelayout", HOME_BLOCKS, setOf("favch", "hist")) {
    /**
     * T-163: the tile row exists on the classic home. On the new home it is an own switch (default off), so that the new home looks
     * as before until someone switches the tiles on; the layout's own "hidden" list keeps serving the classic home.
     */
    private fun newHomeTiles(id: String) = id == "tiles" && !General.homeClassic
    override fun shown(id: String): Boolean = if (newHomeTiles(id)) General.homeTiles else super.shown(id)
    override fun setShown(c: Context, id: String, on: Boolean) { if (newHomeTiles(id)) General.setHomeTiles(c, on) else super.setShown(c, id, on) }
    override fun reset(c: Context) { General.setHomeTiles(c, false); super.reset(c) }
    override fun displayOrder(): List<String> = BillboardLogic.homeOrder(order, General.homeClassic, General.homeTiles)
}

private val BOOMER_BLOCKS = listOf(
    LayoutBlock("clock", "Große Uhr", "Uhrzeit und Datum, gut lesbar"),
    LayoutBlock("ch", "Meine Sender", "Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)"),
    LayoutBlock("resume", "Weiterschauen", "Filme und Serien dort fortsetzen, wo es aufgehört hat"),
    LayoutBlock("vod", "Meine Filme und Serien", "Die Filme und Serien, die du ausgewählt hast"),
    LayoutBlock("wl", "Meine Liste", "Titel aus der Merkliste"),
    LayoutBlock("hist", "Zuletzt geschaut", "Was zuletzt gestartet wurde"),
    LayoutBlock("newm", "Neue Filme", "Zuletzt hinzugefügte Filme"),
    LayoutBlock("news", "Neue Serien", "Zuletzt hinzugefügte Serien")
)

/** Boomer mode: which rows the simple home screen shows and in which order. */
object BoomerLayout : BlockLayout("ipvio_boomerlayout", BOOMER_BLOCKS, setOf("wl", "hist", "newm", "news"))

/**
 * Settings page for a block builder (T-162): one row per block, OK picks a row up, Up/Down moves it, OK drops it. The right-hand
 * side is a live miniature of the screen. [intro] is the page specific hint above the list.
 */
@Composable
internal fun BlockLayoutPage(ctx: Context, layout: BlockLayout, intro: String) {
    Hint(intro)
    val mobile = MobilePrefs.isMobile(ctx)
    // T-224l: on a phone or tablet (the "Up" / "Down" pills exist) the hint names taps, not OK
    Hint(RestTouchLogic.layoutHintKey(mobile, "OK: Reihe greifen und ablegen. Hoch und Runter verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“."))
    var grabbed by remember { mutableStateOf<String?>(null) }
    var focused by remember { mutableStateOf<String?>(null) }
    // Back drops a picked-up row first; only then the page is left
    BackHandler(enabled = grabbed != null) { grabbed = null }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
        Column(Modifier.weight(1f).widthIn(max = 760.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            layout.order.forEachIndexed { i, id ->
                val b = layout.block(id) ?: return@forEachIndexed
                key(id) {
                    BlockRow(
                        number = i + 1, title = b.title, on = layout.shown(id), grabbed = grabbed == id, mobile = mobile,
                        canGrab = !b.fixed, canHide = true, note = if (b.fixed) "Immer oben" else null,
                        onFocus = { if (it) focused = id else if (focused == id) focused = null },
                        onGrab = { if (b.fixed) layout.setShown(ctx, id, !layout.shown(id)) else grabbed = if (grabbed == id) null else id },
                        onMove = { layout.move(ctx, id, it) },
                        onToggle = { layout.setShown(ctx, id, !layout.shown(id)) }
                    )
                }
            }
        }
        // T-224l (P14): no miniature on a phone, the rows get the whole width
        if (RestTouchLogic.layoutPreviewShown(mobile)) BlockPreview(layout, grabbed ?: focused, Modifier.width(300.dp))
    }
    ConfirmPill("Auf Standard zurücksetzen") { grabbed = null; layout.reset(ctx) }
}

/** One row of the editor. The row itself is the grab handle; the pill at the right shows and switches visibility. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun BlockRow(
    number: Int, title: String, on: Boolean, grabbed: Boolean, mobile: Boolean, canGrab: Boolean, canHide: Boolean, note: String?,
    onFocus: (Boolean) -> Unit, onGrab: () -> Unit, onMove: (Int) -> Unit, onToggle: () -> Unit
) {
    var f by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(DS.RadiusField)
    // T-168: a picked-up row stays in view while it moves: the page scrolls with it (after the new position is laid out)
    val follow = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    LaunchedEffect(number, grabbed) { if (grabbed) { androidx.compose.runtime.withFrameNanos { }; follow.bringIntoView() } }
    // Picked up = accent fill; plain focus = white fill (DESIGN.md 3)
    val bg = if (grabbed) Accent1 else if (f) DS.FocusFill else if (on) DS.Overlay1 else Color.Transparent
    val ink = if (grabbed || f) DS.FocusInk else if (on) Color.White else Muted
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            Modifier.weight(1f).height(46.dp).bringIntoViewRequester(follow).clip(shape).background(bg)
                .border(DS.Line, if (grabbed) Accent1 else if (f) DS.FocusFill else DS.Hairline, shape)
                .onFocusChanged { f = it.isFocused; onFocus(it.isFocused) }
                // While a row is picked up, Up and Down move it and nothing else (the page does not scroll to another control)
                .onPreviewKeyEvent { e ->
                    if (!grabbed) false
                    else if (e.type == KeyEventType.KeyDown) when (e.key) {
                        Key.DirectionUp -> { onMove(-1); true }
                        Key.DirectionDown -> { onMove(1); true }
                        Key.DirectionLeft, Key.DirectionRight -> true
                        else -> false
                    } else e.key == Key.DirectionUp || e.key == Key.DirectionDown
                }
                .clickable(onClick = onGrab)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("$number", color = ink.copy(alpha = 0.7f), fontSize = 15.sp, raw = true, modifier = Modifier.width(22.dp))
            Text(title, color = ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
            if (note != null) Text(note, color = ink.copy(alpha = 0.7f), fontSize = DS.TextHint)
            else if (grabbed) AppIcon(AIcon.Sliders, ink, size = 20.dp)
        }
        if (mobile && canGrab) {
            SmallPill("Hoch", icon = AIcon.Up) { onMove(-1) }
            SmallPill("Runter", icon = AIcon.Down) { onMove(1) }
        }
        if (canHide) SmallPill(if (on) "Gezeigt" else "Versteckt", icon = if (on) AIcon.Eye else AIcon.EyeOff, onClick = onToggle)
    }
}

/**
 * Live miniature of the screen: the shown blocks in the chosen order, as simple shapes (slideshow, tiles, clock, rows of posters).
 * The block that has the focus or is picked up is outlined and named below. No real titles are loaded here.
 */
@Composable
private fun BlockPreview(layout: BlockLayout, activeId: String?, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(DS.RadiusCard)
    val shown = layout.displayOrder().filter { layout.shown(it) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(shape).background(DS.Overlay1).border(DS.Line, DS.Hairline, shape).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (shown.isEmpty()) Text("Nichts gezeigt", color = Muted, fontSize = 15.sp)
            shown.forEach { id ->
                val on = id == activeId
                val outline = Modifier.clip(RoundedCornerShape(DS.RadiusBadge)).border(if (on) 2.dp else 0.dp, if (on) AccentMark else Color.Transparent, RoundedCornerShape(DS.RadiusBadge)).padding(2.dp)
                Row(Modifier.fillMaxWidth().then(outline), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    when (id) {
                        "hero" -> Box(Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(DS.RadiusBadge)).background(DS.Overlay3))
                        "clock" -> Box(Modifier.width(90.dp).height(22.dp).clip(RoundedCornerShape(DS.RadiusBadge)).background(DS.Overlay3))
                        "tiles" -> repeat(5) { Box(Modifier.weight(1f).height(22.dp).clip(RoundedCornerShape(DS.RadiusBadge)).background(DS.Overlay3)) }
                        else -> repeat(7) { Box(Modifier.weight(1f).height(30.dp).clip(RoundedCornerShape(DS.RadiusBadge)).background(DS.Overlay2)) }
                    }
                }
            }
        }
        val a = activeId?.let { layout.block(it) }
        if (a != null) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(a.title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(a.sub, color = Muted, fontSize = DS.TextHint)
            }
        }
    }
}

/** Settings page „Startseite anpassen“. */
@Composable
internal fun HomeLayoutPage(ctx: Context) {
    BlockLayoutPage(
        ctx, HomeLayout,
        "Schalte Reihen und Widgets der Startseite ein oder aus und lege ihre Reihenfolge fest. Die Änderung gilt sofort."
    )
}

/** "Clock and date" widget for the home screen. */
@Composable
fun ClockWidget(
    modifier: Modifier = Modifier.fillMaxWidth().padding(start = RowPadX + dpx(2), end = RowPadX, top = dpx(18)),
    timeSp: Int = 64, dateSp: Int = 24
) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(60_000L - now % 60_000L + 50L)
        }
    }
    val h24 = when (General.timeFmt) { 1 -> true; 2 -> false; else -> General.sys24 }
    val tf = remember(h24) {
        java.text.SimpleDateFormat(if (h24) "HH:mm" else "h:mm a", java.util.Locale.getDefault()).also { it.timeZone = General.zone() }
    }
    val df = remember { java.text.DateFormat.getDateInstance(java.text.DateFormat.FULL, java.util.Locale.getDefault()).also { it.timeZone = General.zone() } }
    Row(
        modifier,
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(dpx(24))
    ) {
        Text(tf.format(java.util.Date(now)), color = Color.White, fontSize = spx(timeSp), fontWeight = FontWeight.ExtraBold, maxLines = 1, raw = true)
        Text(df.format(java.util.Date(now)), color = Tok.TextLow, fontSize = spx(dateSp), maxLines = 1, raw = true, modifier = Modifier.padding(bottom = dpx(10)))
    }
}
