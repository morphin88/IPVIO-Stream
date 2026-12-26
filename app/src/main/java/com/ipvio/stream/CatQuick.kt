package com.ipvio.stream

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/**
 * T-369 (#430), T-387: quick settings of the Categories screen (Movies and Series) in the shared panel ([QuickPanel]). Rows: sort of the titles
 * in the categories (the default, key `cat_sort`, see [CatSortLogic]), source, order of the categories, view and columns; which ones show: [QuickPanelLogic].
 * [onAll] opens Settings > View.
 */
@Composable
internal fun CatQuickSettings(
    series: Boolean, area: String?, provider: Boolean, az: Boolean, onAz: (Boolean) -> Unit,
    mode: Int, onSource: (Int) -> Unit, onClose: () -> Unit, onAll: () -> Unit,
    /** T-276f: false = the page has one source only (Anime hub). */
    source: Boolean = true
) {
    val ctx = LocalContext.current
    val rows = QuickPanelLogic.categories(CatPrefs.listView)
    val entries = rows.mapNotNull { row ->
        when (row) {
            QuickPanelLogic.Row.TITLE_SORT -> titleSortChoices(series).let { t ->
                QuickEntry.Choice(row.title, t.options, t.selected) { i -> t.pick(ctx, i) }
            }
            QuickPanelLogic.Row.SOURCE -> if (!source) null else
                QuickEntry.Choice(row.title, listOf("Anbieter-Kategorien", "Auto-Genres").map { Lang.tr(it) }, if (mode == 0) 1 else 0) { onSource(it) }
            QuickPanelLogic.Row.CAT_ORDER -> {
                val orders = listOf("Standard", "A–Z", "Eigene Reihenfolge").map { Lang.tr(it) }
                if (provider && area != null) QuickEntry.Choice(row.title, orders, CatOrder.mode(area).coerceIn(0, 2)) { CatOrder.setMode(ctx, area, it) }
                else QuickEntry.Choice(row.title, orders.take(2), if (az) 1 else 0) { onAz(it == 1) }
            }
            QuickPanelLogic.Row.VIEW ->
                QuickEntry.Choice(row.title, listOf("Liste", "Kacheln").map { Lang.tr(it) }, if (CatPrefs.listView) 0 else 1) { CatPrefs.set(ctx, it == 0) }
            QuickPanelLogic.Row.COLUMNS -> {
                val per = listOf(0, 4, 5, 6, 7)
                QuickEntry.Choice(row.title, per.map { if (it == 0) "Auto (5)" else "$it" }, QuickPanelLogic.index(per, General.perRow)) { General.setPerRow(ctx, per[it]) }
            }
            else -> null
        }
    }
    QuickPanel("Kategorien", entries, rows.last().title, onClose, onAll)
}

/**
 * T-507: the choices of a title sort. [options] and [current] (the sort that applies now) are translated.
 * T-637: the quick settings set the default of all categories, the pill above the posters the sort of one category.
 */
internal class TitleSortChoices(private val ids: List<Int>, val options: List<String>, val selected: Int, val current: String,
    private val store: (Context, Int?) -> Unit) {
    /** Stores the option at [position]: 0 = the first entry ([options]), which follows the level above. */
    fun pick(c: Context, position: Int) = store(c, if (position == 0) null else ids[position - 1])
}

/** The sorts of the lists (series only: "last modified"). */
private fun sortIds(series: Boolean) = SORTS.indices.filter { it != CatSortLogic.LAST_MODIFIED || series }

/** Default of all categories (key `cat_sort`): "Same as default sort" first. */
internal fun titleSortChoices(series: Boolean): TitleSortChoices {
    val ids = sortIds(series)
    val cur = CatSortLogic.effective(CatPrefs.titleSort, AppSettings.browseSort, SORTS.size, series)
    val sel = if (CatPrefs.titleSort == CatSortLogic.FOLLOW) 0 else QuickPanelLogic.index(ids, cur) + 1
    return TitleSortChoices(ids, listOf(Lang.tr("Wie die Standardsortierung")) + ids.map { Lang.tr(SORTS[it]) }, sel, Lang.tr(SORTS[cur])) { c, v ->
        CatPrefs.setTitleSort(c, v ?: CatSortLogic.FOLLOW)
    }
}

/** T-637: the sort of the category [name] only: "Like everywhere" (no own choice) first. */
internal fun ownSortChoices(scope: String, name: String, series: Boolean): TitleSortChoices {
    val ids = sortIds(series)
    val cur = CatPrefs.sortOf(scope, name)
    val sel = if (CatPrefs.ownSort(scope, name) == null) 0 else QuickPanelLogic.index(ids, cur) + 1
    return TitleSortChoices(ids, listOf(Lang.tr("Wie überall")) + ids.map { Lang.tr(SORTS[it]) }, sel, Lang.tr(SORTS[cur])) { c, v ->
        CatPrefs.setOwnSort(c, scope, name, v)
    }
}
