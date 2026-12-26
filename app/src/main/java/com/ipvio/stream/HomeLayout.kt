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
    /** T-276d: false = the block belongs to a feature that is off; the page does not list it. */
    open fun available(c: Context, id: String): Boolean = true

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
        order = BlockOrderLogic.move(order, id, delta, if (fixedId != null) 1 else 0) { available(c, it) } ?: return
        save(c)
    }

    /** T-388: order and hidden blocks at once (moving in the shown order, undo). Unknown ids are dropped, missing ones appended. */
    fun set(c: Context, order: List<String>, hidden: Set<String> = this.hidden) { this.order = normalize(order); this.hidden = hidden; save(c) }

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
    LayoutBlock("mg", "Filme nach Genre", "Reihen für die häufigsten Film-Genres"),
    LayoutBlock(HomeLayout.COLLECTIONS, SmartCatTexts.HOME_BLOCK, SmartCatTexts.HOME_BLOCK_SUB)   // T-276d
)

/** Home screen: new blocks are hidden by default so it looks as before until someone switches them on. */
object HomeLayout : BlockLayout("ipvio_homelayout", HOME_BLOCKS, setOf("favch", "hist")) {
    /** T-276d: the rows of the smart categories. New at the end of every stored order, but listed only while they are on. */
    const val COLLECTIONS = "coll"
    override fun available(c: Context, id: String): Boolean =
        id != COLLECTIONS || SmartCatSettings.settings(c).active(MetaRepo.enabled())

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
    LayoutBlock("ch", "Fernsehen", "Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)"),
    LayoutBlock("resume", "Weiterschauen", "Filme und Serien dort fortsetzen, wo es aufgehört hat"),
    LayoutBlock("vod", "Filme und Serien", "Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel."),
    LayoutBlock("wl", "Meine Liste", "Titel aus der Merkliste"),
    LayoutBlock("hist", "Zuletzt geschaut", "Was zuletzt gestartet wurde"),
    LayoutBlock("newm", "Neue Filme", "Zuletzt hinzugefügte Filme"),
    LayoutBlock("news", "Neue Serien", "Zuletzt hinzugefügte Serien")
)

/**
 * Boomer mode: which areas the simple home screen shows and in which order. T-389: three areas are left ([BoomerLogic.AREAS]); the other ids
 * stay known, so a stored layout is still read ([BoomerLogic.OLD_FILM_ROWS]) and nothing in it is dropped. Ask [BoomerLogic.shown], not [shown].
 */
object BoomerLayout : BlockLayout("ipvio_boomerlayout", BOOMER_BLOCKS, setOf("wl", "hist", "newm", "news"))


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
        java.text.SimpleDateFormat(if (h24) "HH:mm" else "h:mm a", Lang.locale()).also { it.timeZone = General.zone() }
    }
    val df = remember { java.text.DateFormat.getDateInstance(java.text.DateFormat.FULL, Lang.locale()).also { it.timeZone = General.zone() } }
    Row(
        modifier,
        verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(dpx(24))
    ) {
        Text(tf.format(java.util.Date(now)), color = Color.White, fontSize = spx(timeSp), fontWeight = FontWeight.ExtraBold, maxLines = 1, raw = true)
        Text(df.format(java.util.Date(now)), color = Tok.TextLow, fontSize = spx(dateSp), maxLines = 1, raw = true, modifier = Modifier.padding(bottom = dpx(10)))
    }
}
