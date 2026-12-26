package com.ipvio.stream

/**
 * Sports (round 20): detects sports channels by category or channel name and sports shows by title in the TV guide.
 * Without Android, testable. No data from outside – everything comes from your playlist and its TV program.
 */
object SportLogic {
    // Word boundaries prevent hits like "Transport"; brands without a word boundary (Eurosport, DAZN …) stand alone.
    // T-378: a number may follow the word ("SPORT1", "Sport1+", "Sportdigital1+"); more brands written as one word
    // ("MagentaSport", "SportTV1", "Sportitalia", "Sportsnet")
    private val CHANNEL = Regex(
        """\b(sports?|spor|sportklub|sportdigital|deportes?|esportes?|sportivo)(?=\d|\b)|eurosport|dazn|espn|bein\s?sports?|sky\s?sports?|supersport|""" +
            """magenta\s?sport|\bsport\s?tv|\bsportitalia|\bsportsnet|\bmotorvision|""" +
            """ziggo\s?sport|setanta|\btsn\d?\b|arena\s?sport|nova\s?sport|polsat\s?sport|eleven\s?sports?|\bfox\s?sports?\b|""" +
            """laliga|bundesliga|premier\s?league|champions\s?league|\b(nba|nfl|nhl|mlb|ufc|wwe|f1|motogp|ppv)\b|formula\s?1|formel\s?1|""" +
            """\b(tennis|golf|rugby|cricket|racing|fight|fußball|fussball|football|soccer|futbol|calcio|darts|snooker)\b""",
        RegexOption.IGNORE_CASE
    )
    // Show titles that are almost always sports (for shows on general channels)
    private val EVENT = Regex(
        """\b(bundesliga|champions\s?league|europa\s?league|conference\s?league|premier\s?league|la\s?liga|serie\s?a|ligue\s?1|""" +
            """dfb[-\s]?pokal|fa\s?cup|em\s?20\d\d|wm\s?20\d\d|world\s?cup|euro\s?20\d\d|olymp\w*|formel\s?1|formula\s?1|grand\s?prix|""" +
            """motogp|nba|nfl|nhl|mlb|ufc|wwe|boxen|boxing|tennis|wimbledon|roland\s?garros|us\s?open|australian\s?open|""" +
            """handball|basketball|volleyball|eishockey|ice\s?hockey|biathlon|ski\s?alpin|skispringen|tour\s?de\s?france|radsport|""" +
            """darts|snooker|golf|rugby|cricket|sportschau|sportstudio|live:\s|fußball|fussball|football|soccer)\b""",
        RegexOption.IGNORE_CASE
    )

    /** The sports pattern on one category or channel name. */
    fun isSportName(name: String): Boolean = CHANNEL.containsMatchIn(name)

    fun isSportChannel(i: Item): Boolean = i.kind == Kind.LIVE && (isSportName(i.group) || isSportName(i.title))

    /** T-336: the sports channels of [list], same result and order as `list.filter { isSportChannel(it) }`, the group regex once per group. */
    fun sportChannels(list: List<Item>): List<Item> =
        SportOverviewLogic.filterByGroup(list, { it.kind == Kind.LIVE }, { it.group }, { it.title }) { CHANNEL.containsMatchIn(it) }

    fun isSportEvent(title: String): Boolean = EVENT.containsMatchIn(title)

    /** A show in the sports area: channel, show, running now? */
    class Slot(val ch: Item, val prog: EpgEntry, val live: Boolean) {
        // T-322 step E: "title desc" folded for team matching (SportMatchLogic.norm), computed once per show and kept when
        // [current] makes a new Slot for a changed live flag; the guide scan fills it in the background
        @Volatile private var folded: String? = null
        fun folded(): String = folded ?: SportMatchLogic.norm(prog.title + " " + prog.desc).also { folded = it }
        /** T-490: [folded] computed once per guide entry: several channels (quality variants) carry the very same entries. */
        internal fun fold(shared: java.util.IdentityHashMap<EpgEntry, String>) {
            if (folded == null) folded = shared[prog] ?: folded().also { shared[prog] = it }
        }
        internal fun copyFolded(from: Slot): Slot { folded = from.folded; return this }
    }

    /**
     * What is running now and soon (up to [horizonSec]) on sports channels, plus sports shows on all other channels.
     * [progs] delivers the program of a channel (from the loaded TV guide). For display: sorted and at most [limit] each.
     */
    fun slots(channels: List<Item>, progs: (Item) -> List<EpgEntry>, nowSec: Long, horizonSec: Long = 3 * 3600, limit: Int = 200): Pair<List<Slot>, List<Slot>> =
        display(current(collect(channels, progs, nowSec), nowSec, horizonSec), limit)

    /**
     * T-101: every sports show of the guide that has not ended at [nowSec], over ALL channels. Before, collecting stopped after
     * 1,200 shows in playlist order, so with many sports channels only the first few dozen channels were compared with the
     * games of the Sports Hub, and games on later channels never found their channel. Call it when the guide or the channel
     * list changes (it reads every program), and [current] once a minute.
     */
    fun collect(channels: List<Item>, progs: (Item) -> List<EpgEntry>, nowSec: Long): List<Slot> {
        val out = ArrayList<Slot>()
        val seen = HashSet<String>()
        // T-490: the same title stands on many channels; the pattern runs once per title
        val event = HashMap<String, Boolean>()
        for (ch in channels) {
            val list = progs(ch)
            if (list.isEmpty()) continue
            val sportCh = isSportChannel(ch)
            val name = ch.title.lowercase()
            for (e in list) {
                if (e.end <= nowSec) continue
                if (!sportCh && !event.getOrPut(e.title) { isSportEvent(e.title) }) continue
                // Same show on the same channel only once (duplicates from several sources)
                if (!seen.add(name + "|" + e.start + "|" + e.title)) continue
                out.add(Slot(ch, e, e.start <= nowSec))
            }
        }
        return out
    }

    /** T-101: the collected shows that run now or start within [horizonSec], with "now" set for [nowSec]. All of them. */
    fun current(all: List<Slot>, nowSec: Long, horizonSec: Long): List<Slot> =
        all.filter { it.prog.end > nowSec && it.prog.start <= nowSec + horizonSec }.map { if (it.live == (it.prog.start <= nowSec)) it else Slot(it.ch, it.prog, it.prog.start <= nowSec).copyFolded(it) }

    /** Display lists: now (sports events first, then by channel name) and soon (by start), at most [limit] each. */
    fun display(slots: List<Slot>, limit: Int): Pair<List<Slot>, List<Slot>> {
        val now = slots.filter { it.live }
        val soon = slots.filter { !it.live }
        // Now: ending-soon first is confusing – by channel name; Soon: by start
        // T-490: both keys once per show, not in every comparison (this runs while the screen is composed)
        val keyed = now.map { Triple(!isSportEvent(it.prog.title), it.ch.title.lowercase(), it) }
        return keyed.sortedWith(compareBy({ it.first }, { it.second })).take(limit).map { it.third } to
            soon.sortedBy { it.prog.start }.take(limit)
    }

    // ───────── Round 22: sports and time windows for filtering ─────────

    class Cat(val name: String, val re: Regex)

    private fun rx(p: String) = Regex(p, RegexOption.IGNORE_CASE)

    /** Order matters: "American Football" before "Football", because both contain "football". */
    val CATS: List<Cat> = listOf(
        Cat("American Football", rx("""\b(nfl|american\s?football|super\s?bowl|ncaa\s?football|college\s?football|ncaaf)\b""")),
        Cat("Basketball", rx("""\b(nba|wnba|basketball|euroleague|bbl|ncaa\s?basketball|acb)\b""")),
        Cat("Eishockey", rx("""\b(nhl|eishockey|ice\s?hockey|khl|del2?)\b""")),
        Cat("Fußball", rx("""\b(fußball|fussball|football|soccer|futbol|fútbol|calcio|fudbal|nogomet|bundesliga|champions\s?league|europa\s?league|conference\s?league|premier\s?league|la\s?liga|laliga|serie\s?a|ligue\s?1|eredivisie|s[üu]per\s?lig|dfb[-\s]?pokal|fa\s?cup|copa|em\s?20\d\d|wm\s?20\d\d|world\s?cup|euro\s?20\d\d|mls)\b""")),
        Cat("Tennis", rx("""\b(tennis|wimbledon|roland\s?garros|us\s?open|australian\s?open|atp|wta)\b""")),
        Cat("Motorsport", rx("""\b(formel\s?1|formula\s?1|f1|motogp|moto2|moto3|grand\s?prix|nascar|indycar|dtm|rallye|rally|wrc|motorsport|superbike)\b""")),
        Cat("Kampfsport", rx("""\b(ufc|boxen|boxing|wwe|mma|wrestling|kickbox\w*|fight\w*|ppv)\b""")),
        Cat("Golf", rx("""\b(golf|pga|masters)\b""")),
        Cat("Handball & Volleyball", rx("""\b(handball|volleyball|rukomet|odbojka)\b""")),
        Cat("Rugby & Cricket", rx("""\b(rugby|cricket)\b""")),
        Cat("Radsport", rx("""\b(tour\s?de\s?france|radsport|giro|vuelta|cycling|ciclismo)\b""")),
        Cat("Wintersport", rx("""\b(biathlon|ski\w*|skispringen|rodeln|bob|langlauf|wintersport|snowboard)\b""")),
        Cat("Darts & Snooker", rx("""\b(darts|snooker)\b""")),
        Cat("Baseball", rx("""\b(mlb|baseball)\b"""))
    )
    val OTHER: Int get() = CATS.size
    fun catName(i: Int): String = CATS.getOrNull(i)?.name ?: "Sonstige"

    /** Sport: first the show title, then channel name and category of the channel; otherwise "Other". */
    fun categoryOf(title: String, chText: String): Int {
        for ((i, c) in CATS.withIndex()) if (c.re.containsMatchIn(title)) return i
        for ((i, c) in CATS.withIndex()) if (c.re.containsMatchIn(chText)) return i
        return OTHER
    }

    /** Time window: 0 = next 3 hours, 1 = today, 2 = tomorrow (by local time of the chosen time zone). */
    fun startsIn(win: Int, start: Long, nowSec: Long, tz: java.util.TimeZone): Boolean {
        val cal = java.util.Calendar.getInstance(tz)
        cal.timeInMillis = nowSec * 1000
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0); cal.set(java.util.Calendar.MINUTE, 0)
        cal.set(java.util.Calendar.SECOND, 0); cal.set(java.util.Calendar.MILLISECOND, 0)
        cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
        val tomorrow = cal.timeInMillis / 1000
        val dayAfter = tomorrow + 86400
        return when (win) {
            0 -> start <= nowSec + 3 * 3600
            1 -> start < tomorrow
            else -> start in tomorrow until dayAfter
        }
    }
}
