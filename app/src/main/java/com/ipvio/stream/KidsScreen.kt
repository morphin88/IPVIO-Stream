package com.ipvio.stream

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private enum class KidsTab(val label: String) { RESUME("Weiterschauen"), MOVIES("Filme"), SERIES("Serien"), LIVE("Live TV"), SEARCH("Suche") }

/** What the Kids profile may show: everything on screen comes from these lists. */
private class KidsTitles(val movies: List<Item>, val series: List<Item>, val live: List<Item>, val hub: SmartCatTitles.Hub?) {
    val all: List<Item> get() = movies + series + live
}

private val KIDS_SE = Regex("""S(\d+)E(\d+)""")

/**
 * T-688: the whole app of a Kids profile: kids movies and series up to the chosen age, the channels the parent picked, a search
 * in these titles and the way out with the PIN of the main profile. No menu, no settings, no detail page, no phone remote.
 */
@Composable
internal fun KidsRoot() {
    val ctx = LocalContext.current
    val touch = isTouch()
    remember {
        AppSettings.init(ctx); Parental.init(ctx); LangFilter.init(ctx); WatchStore.init(ctx); History.init(ctx); Library.init(ctx)
        QualityStore.init(ctx); PrivateCats.init(ctx); PlaybackPrefs.init(ctx); PlayerSync.init(ctx); loadWishboxTexts()
        DeadLinks.init(ctx); ChannelLists.init(ctx)
        0
    }
    KidsLoad(ctx)

    var playing by remember { mutableStateOf<PlayReq?>(null) }
    var series by remember { mutableStateOf<Item?>(null) }
    var leaving by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf<KidsTab?>(null) }
    var query by remember { mutableStateOf("") }
    var lastId by remember { mutableStateOf<String?>(null) }
    val liveIds = remember { Kids.liveIds(ctx, Profiles.active) }
    val allowed = remember { Kids.ratingsAllowed(ctx, Profiles.active) }

    val all = PlaylistStore.channels
    val titles by produceState<KidsTitles?>(
        null, all, SmartCatFetch.version, SmartCatFetch.ageVersion, Classifier.version, MetaRepo.indexReady, PrivateCats.version, ChannelData.version
    ) {
        value = withContext(BgWork.io) {
            runCatching {
                val shown = PrivateCats.filter(all)
                val hub = SmartCatTitles.hub(
                    ctx, MenuLogic.KIDS, all, shown.filter { it.kind == Kind.MOVIE }, shown.filter { it.kind == Kind.SERIES }, true
                )
                val index = ChannelIndexes.of(all.filter { it.kind == Kind.LIVE })
                val live = liveIds.mapNotNull { index.find(it) }.filterNot { ParentalLogic.isAdult(it) }
                KidsTitles(LangVersions.merge(hub?.movies.orEmpty()), LangVersions.merge(hub?.series.orEmpty()), live, hub)
            }.getOrNull()
        }
    }

    // ---- Playback: the player only ever gets the picked channels ----

    fun start(item: Item, title: String, url: String, startMs: Long) {
        if (url.isBlank() || XtreamLogic.isPlaceholderUrl(url)) {
            AppToast.show(ctx, Lang.tr("Die Folgen konnten nicht geladen werden. Verbindung oder Zugang prüfen."))
            return
        }
        lastId = item.id
        val live = item.kind == Kind.LIVE
        if (live) LastFocus.channel = item.id else History.add(ctx, item)
        ZapContext.list = if (live) titles?.live.orEmpty() else emptyList()
        ZapContext.key = null
        val sm = KIDS_SE.find(title)
        playing = PlayReq(
            title, url, item.id, live, startMs, MetaRepo.cached(item)?.tmdbId?.takeIf { it > 0 } ?: 0,
            sm?.groupValues?.get(1)?.toIntOrNull() ?: 0, sm?.groupValues?.get(2)?.toIntOrNull() ?: 0
        )
    }

    fun open(item: Item) {
        lastId = item.id
        when (item.kind) {
            Kind.LIVE -> start(item, item.title, item.url, 0L)
            Kind.SERIES -> series = item
            Kind.MOVIE -> {
                val entry = WatchStore.entries.firstOrNull { it.itemId == item.id && !it.next }
                if (entry == null) start(item, item.title, item.url, 0L)
                else WatchStore.target(ctx, item, entry).let { start(item, it.first, it.second, entry.pos) }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Bg)) {
        // The design scale, as the normal app sets it (MainActivity)
        val screen = with(LocalDensity.current) { DpSize(constraints.maxWidth.toDp(), constraints.maxHeight.toDp()) }
        val dk = TouchLayoutLogic.scale(screen.width.value, screen.height.value, touch)
        val slim = TouchLayoutLogic.narrow(screen.width.value, touch)
        val minSp = TouchLayoutLogic.minText(touch, LocalUiFactor.current)
        SideEffect { if (Design.k != dk) Design.k = dk; Design.narrow = slim; Design.minSp = minSp }

        val p = playing
        val s = series
        val t = titles
        when {
            p != null -> {
                val live = t?.live.orEmpty()
                val seriesItem by produceState<Item?>(null, p.itemId) {
                    value = t?.series?.firstOrNull { it.id == p.itemId }?.let { LazySeries.load(ctx, it) }
                }
                androidx.compose.runtime.key(p) { PlayerScreen(p, if (p.live) live else emptyList(), live, seriesItem) { playing = null } }
            }
            s != null -> BoomerSeries(s, onPlay = { title, url, pos -> start(s, title, url, pos) }) { series = null }
            leaving -> KidsLeave(ctx) { leaving = false }
            else -> {
                val resume = remember(t, WatchStore.entries.toList()) {
                    val byId = t?.all.orEmpty().associateBy { it.id }
                    WatchStore.entries.mapNotNull { byId[it.itemId]?.takeIf { i -> i.kind != Kind.LIVE } }.distinctBy { it.id }.take(30)
                }
                val tabs = KidsTab.values().filter {
                    when (it) {
                        KidsTab.RESUME -> resume.isNotEmpty()
                        KidsTab.LIVE -> t?.live.orEmpty().isNotEmpty()
                        else -> true
                    }
                }
                val shownTab = tab?.takeIf { it in tabs } ?: tabs.first()
                val list = when (shownTab) {
                    KidsTab.RESUME -> resume
                    KidsTab.MOVIES -> t?.movies.orEmpty()
                    KidsTab.SERIES -> t?.series.orEmpty()
                    KidsTab.LIVE -> t?.live.orEmpty()
                    KidsTab.SEARCH -> remember(t, query) { KidsLogic.search(t?.all.orEmpty(), query, { it.title }) }
                }
                KidsHome(
                    tabs, shownTab, list, query, lastId, busy = t == null || PlaylistStore.loading, allowed = allowed,
                    hasPlaylist = PlaylistStore.savedUrl(ctx) != null,
                    onTab = { tab = it; lastId = null }, onQuery = { query = it }, onOpen = { open(it) }, onLeave = {
                        if (Kids.mainHasPin(ctx)) leaving = true else Profiles.switchTo(ctx, 0)
                    }
                )
            }
        }
    }
}

/** The loading the normal app does for the lists: playlist, stored TMDB data, genres and age ratings. */
@Composable
private fun KidsLoad(ctx: Context) {
    LaunchedEffect(Unit) {
        // Cards on the TV home screen belong to the profile before
        WatchNext.publish(ctx)
        PreviewRow.publish(ctx)
        runCatching { MetaRepo.loadIndex(ctx.applicationContext) }
    }
    LaunchedEffect(Unit) {
        val url = PlaylistStore.savedUrl(ctx) ?: return@LaunchedEffect
        if (PlaylistStore.channels.isNotEmpty()) return@LaunchedEffect
        val startedAt = System.currentTimeMillis()
        val skip = !SettingsLogic.refreshDue(PlaylistRefresh.effective(ctx, url), PlaylistRefresh.lastFor(ctx, url), startedAt, General.zone())
        val ok = try {
            PlaylistStore.load(ctx, url, false, skip, startup = true)
        } finally { PlaylistStore.dropHomeSnap() }
        if (StartupLogic.shouldMarkRefreshed(ok, skip, PlaylistStore.refreshError)) PlaylistRefresh.markFor(ctx, url)
    }
    val all = PlaylistStore.channels
    LaunchedEffect(all) {
        if (all.isEmpty()) return@LaunchedEffect
        PrivateCats.reload(all)
        delay(DevicePerf.profile.genreDelayMs)
        while (PlaylistStore.loading) delay(500)
        Classifier.restart(ctx, all)
        SmartCatFetch.restart(ctx)
    }
}

@Composable
private fun KidsHome(
    tabs: List<KidsTab>, tab: KidsTab, list: List<Item>, query: String, lastId: String?, busy: Boolean, allowed: Boolean, hasPlaylist: Boolean,
    onTab: (KidsTab) -> Unit, onQuery: (String) -> Unit, onOpen: (Item) -> Unit, onLeave: () -> Unit
) {
    val touch = isTouch()
    val first = remember { FocusRequester() }
    val tabFocus = remember { FocusRequester() }
    val grid = rememberLazyGridState()
    // Back goes to the tabs first, then out of the app; never out of the profile
    var inList by remember { mutableStateOf(false) }
    BackHandler(inList) { runCatching { tabFocus.requestFocus() }; inList = false }
    // The cursor starts on the title watched last, else on the first title, else on the tabs
    val target = list.indexOfFirst { it.id == lastId }.coerceAtLeast(0)
    var focused by remember { mutableIntStateOf(0) }
    LaunchedEffect(tab, list.isEmpty()) {
        if (touch || focused == tab.ordinal + 1) return@LaunchedEffect
        if (list.isEmpty()) { focusSoon(1500) { runCatching { tabFocus.requestFocus() }.getOrDefault(false) }; return@LaunchedEffect }
        focused = tab.ordinal + 1
        if (tab != KidsTab.SEARCH) {
            runCatching { grid.scrollToItem(target) }
            focusSoon(3000) { runCatching { first.requestFocus() }.getOrDefault(false) }
        }
    }
    Column(Modifier.fillMaxSize().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        KeyGroup { group ->
            Row(
                group.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(Profiles.activeName(), raw = true, color = Color.White, fontSize = DS.TextSection, fontWeight = FontWeight.Bold, maxLines = 1)
                tabs.forEach { t ->
                    ChoiceChip(t.label, t == tab, modifier = if (t == tab) Modifier.focusRequester(tabFocus) else Modifier, check = false) { onTab(t) }
                }
                PillButton("Kinderprofil verlassen", icon = AIcon.Lock) { onLeave() }
            }
        }
        if (tab == KidsTab.SEARCH) Box(Modifier.padding(horizontal = 32.dp)) {
            Field(query, onQuery, "Titel suchen", Modifier.fillMaxWidth())
        }
        val message = when {
            !hasPlaylist -> "Noch keine Playlist eingerichtet. Frag deine Eltern."
            !allowed -> "Frag deine Eltern: Im Hauptprofil unter Einstellungen > Profile die Altersfreigaben erlauben."
            !MetaRepo.enabled() -> "Frag deine Eltern: Für die Altersfreigaben fehlt ein TMDB-Schlüssel."
            list.isNotEmpty() -> null
            busy -> "Die Inhalte werden geladen …"
            tab == KidsTab.SEARCH -> if (query.isBlank()) null else "Nichts gefunden."
            else -> "Hier gibt es noch nichts. Die Altersfreigaben werden vielleicht noch geladen."
        }
        if (message != null) Text(message, color = Tok.TextMid, fontSize = DS.TextLead, modifier = Modifier.padding(horizontal = 32.dp))
        KeyGroup { group ->
            LazyVerticalGrid(
                GridCells.Adaptive(if (tab == KidsTab.LIVE) 190.dp else 130.dp), group.fillMaxWidth().weight(1f).onFocusChanged { inList = it.hasFocus }, grid,
                contentPadding = PaddingValues(start = 32.dp, end = 32.dp, top = 8.dp, bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // The index in the key: a playlist can hold an id twice
                itemsIndexed(list, key = { i, it -> it.id + "#" + i }) { i, item ->
                    val mod = if (i == target) Modifier.focusRequester(first) else Modifier
                    // LiveCard: no favorite by long press here
                    if (item.kind == Kind.LIVE) LiveCard(item, { onOpen(item) }, mod, onLong = {})
                    else PosterCard(item, { onOpen(item) }, mod)
                }
            }
        }
    }
}

/** The way out: the PIN of the main profile. There is no other one (no hold gesture, no "forgot PIN"). */
@Composable
private fun KidsLeave(ctx: Context, onCancel: () -> Unit) {
    var err by remember { mutableStateOf<String?>(null) }
    Box(Modifier.fillMaxSize().background(Bg), contentAlignment = Alignment.Center) {
        Box(Modifier.padding(24.dp)) {
            WindowCard(420.dp, scroll = true) {
                PinPad(
                    "PIN eingeben", "Zum Verlassen des Kinderprofils die PIN des Hauptprofils eingeben.", err,
                    { if (Parental.verifyFor(ctx, 0, it)) Profiles.switchTo(ctx, 0) else err = Parental.pinError() }, onCancel
                )
            }
        }
    }
}
