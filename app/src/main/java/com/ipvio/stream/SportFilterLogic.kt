package com.ipvio.stream

/**
 * T-262a: logic of the sport bar of the Sports Hub (sport choice and "Favorites only"). Pure, no Android imports,
 * covered by JVM tests. The choice lives in memory for the session only, nothing is stored (plan decision D2).
 */
object SportFilterLogic {
    /**
     * Tabs (stored indices, see [SportHubLogic]) that show the sport bar. Grows as the plan steps wire a tab in:
     * step 1 Live (1) and Schedule (2), step 2 Overview (0), step 5 Leagues (3) and Teams (4), step 6 Favorites (5) and Channels (6), step 7 Archive (7).
     */
    val BAR_TABS: Set<Int> = setOf(0, 1, 2, 3, 4, 5, 6, 7)

    fun usesBar(tab: Int): Boolean = tab in BAR_TABS

    /** Items of the chosen sport ([sport] null = all) and, when [favOnly] is on, only favourites. Order is kept. */
    fun <T> filter(items: List<T>, sport: String?, favOnly: Boolean, sportOf: (T) -> String, isFav: (T) -> Boolean): List<T> =
        items.filter { (sport == null || sportOf(it) == sport) && (!favOnly || isFav(it)) }

    /** Number of items per sport key (the chosen sport is not applied, so every chip shows its own number). */
    fun <T> counts(items: List<T>, favOnly: Boolean, sportOf: (T) -> String, isFav: (T) -> Boolean): Map<String, Int> =
        items.filter { !favOnly || isFav(it) }.groupingBy(sportOf).eachCount()

    /** Sport keys that get a chip: the ones with games, in the order of [order], plus the chosen one even without games. */
    fun chips(order: List<String>, counts: Map<String, Int>, sel: String?): List<String> =
        order.filter { (counts[it] ?: 0) > 0 || it == sel }

    /**
     * T-262b "Your games today": the user's own games ([isFav]), live ones first, then the next kick-offs by start time,
     * then finished games with the latest first. [stateOf] is 0 upcoming, 1 live, 2 final (as `SportData.Game.state`).
     */
    fun <T> yourGames(items: List<T>, stateOf: (T) -> Int, startOf: (T) -> Long, isFav: (T) -> Boolean, limit: Int = 3): List<T> {
        val mine = items.filter(isFav)
        val live = mine.filter { stateOf(it) == 1 }
        val up = mine.filter { stateOf(it) == 0 }.sortedBy(startOf)
        val fin = mine.filter { stateOf(it) == 2 }.sortedByDescending(startOf)
        return (live + up + fin).take(limit)
    }

    /** Live and total games of one league, for the line "N live · N today" of the Overview. */
    class LeagueCount(val live: Int, val total: Int)

    /** Counts per league key (games of every state; live ones counted extra). Leagues without games are absent. */
    fun <T> leagueCounts(items: List<T>, leagueOf: (T) -> String, stateOf: (T) -> Int): Map<String, LeagueCount> =
        items.groupBy(leagueOf).mapValues { (_, l) -> LeagueCount(l.count { stateOf(it) == 1 }, l.size) }

    /**
     * Leagues of the "Your leagues" row: the favourite ones in their order when there are any, otherwise the popular
     * ones as before. [favs] and [popular] are league keys; unknown keys are kept for the caller to drop.
     */
    fun yourLeagues(favs: List<String>, popular: List<String>): List<String> = if (favs.isNotEmpty()) favs.distinct() else popular.distinct()

    /** Splits [items] into rows of [per] cards for the compact grids (at least 1 per row). */
    fun <T> rows(items: List<T>, per: Int): List<List<T>> = items.chunked(maxOf(1, per))

    /**
     * T-262c Live list order: favourites first, then popularity (lower is more popular), then competition name, then start.
     * Same order as the grouped list before (plan decision D4); the list is flat, so the competition sits in each row.
     */
    fun <T> liveOrder(items: List<T>, isFav: (T) -> Boolean, popularityOf: (T) -> Int, groupOf: (T) -> String, startOf: (T) -> Long): List<T> =
        items.sortedWith(compareBy({ if (isFav(it)) 0 else 1 }, popularityOf, groupOf, startOf))

    /** Competition names of [items] for the dropdown: each name once, the most popular first (unknown ones last). */
    fun <T> competitions(items: List<T>, groupOf: (T) -> String, popularityOf: (T) -> Int): List<String> =
        items.map(groupOf).distinct().sortedBy { n -> items.firstOrNull { groupOf(it) == n }?.let(popularityOf) ?: 99 }

    /** T-262d: the days the Schedule can show, as offsets to today (7 days back, 14 ahead). */
    val SCHEDULE_RANGE: IntRange = -7..14

    /**
     * T-262d day chips of the Schedule: yesterday, today, tomorrow and four more days (offsets -1..5); the chosen day is
     * added in its place when it is further away, so it always has a chip. Sorted, each day once, kept inside [range].
     */
    fun scheduleChips(day: Int, range: IntRange = SCHEDULE_RANGE): List<Int> =
        ((-1..5) + day.coerceIn(range)).filter { it in range }.distinct().sorted()

    /** Which text a day chip shows: -1 yesterday, 0 today, 1 tomorrow, otherwise the weekday and date. */
    fun dayChipKind(offset: Int): Int = when (offset) { -1 -> -1; 0 -> 0; 1 -> 1; else -> 2 }

    /** Schedule order: by kick-off time, then popularity of the competition (lower first), then competition name. */
    fun <T> scheduleOrder(items: List<T>, startOf: (T) -> Long, popularityOf: (T) -> Int, groupOf: (T) -> String): List<T> =
        items.sortedWith(compareBy(startOf, popularityOf, groupOf))

    /** T-262e: how many top leagues a sport without popular leagues shows in the grid (the rest become chips). */
    const val TOP_FALLBACK = 8

    /**
     * T-262e Leagues grid: the top leagues of [items] (names in [popular], in that order) and the other competitions.
     * A sport without any popular league shows its first [TOP_FALLBACK] leagues as top. Nothing is lost: top + other = items.
     */
    fun <T> splitLeagues(items: List<T>, nameOf: (T) -> String, popular: List<String>): Pair<List<T>, List<T>> {
        val pop = popular.mapNotNull { n -> items.firstOrNull { nameOf(it) == n } }
        val top = if (pop.isNotEmpty()) pop else items.take(TOP_FALLBACK)
        return top to items.filter { it !in top }
    }

    /**
     * T-262e league of the standings: the [chosen] key while it is still in [keys], otherwise the first key (null without any).
     * Leagues of other sports drop out when the sport bar changes, so the choice must fall back.
     */
    fun chosenLeague(keys: List<String>, chosen: String?): String? = chosen?.takeIf { it in keys } ?: keys.firstOrNull()

    /** T-262e Teams grid: teams whose name or abbreviation contains [query] (case-insensitive, blank = all), favourites first, then by name. */
    fun <T> teamsView(items: List<T>, query: String, nameOf: (T) -> String, abbrOf: (T) -> String, isFav: (T) -> Boolean): List<T> {
        val q = query.trim().lowercase()
        return items.filter { q.isEmpty() || nameOf(it).lowercase().contains(q) || abbrOf(it).lowercase().contains(q) }
            .sortedWith(compareBy({ if (isFav(it)) 0 else 1 }, { nameOf(it).lowercase() }))
    }

    // ───────── T-262f: Favorites and Channels ─────────

    /** Outcome of a finished game for one side: 1 win, 0 draw, -1 loss; null when a score is missing. */
    fun outcome(own: Int?, other: Int?): Int? = if (own == null || other == null) null else if (own > other) 1 else if (own < other) -1 else 0

    /** Score text of the feed ("2") as a number, null for anything else (shoot-out notes, empty). */
    fun scoreNumber(s: String?): Int? = s?.trim()?.toIntOrNull()

    /** Form of a team: outcomes of its latest [n] finished games (those without an outcome are skipped), oldest first, newest last. */
    fun <T> form(games: List<T>, startOf: (T) -> Long, outcomeOf: (T) -> Int?, n: Int = 5): List<Int> =
        games.sortedByDescending(startOf).mapNotNull(outcomeOf).take(n).reversed()

    /** Same team: both ids known and equal, or (an id missing) the same name ignoring case. Blank names never match. */
    fun sameTeam(idA: String, nameA: String, idB: String, nameB: String): Boolean =
        if (idA.isNotBlank() && idB.isNotBlank()) idA == idB else nameA.isNotBlank() && nameA.trim().equals(nameB.trim(), ignoreCase = true)

    /** A team or item of an unknown sport ([itemSport] null) stays visible for every sport choice, so old favourites are never hidden. */
    fun matchesSport(chosen: String?, itemSport: String?): Boolean = chosen == null || itemSport == null || itemSport == chosen

    /** Sport key (as in `SportData.SPORTS`) of a sport of the TV guide categories (`SportLogic.CATS` names); "other" when the bar has no chip for it. */
    fun sportKeyOfCat(catName: String): String = when (catName) {
        "Fußball" -> "soccer"; "Basketball" -> "basketball"; "American Football" -> "nfl"; "Eishockey" -> "nhl"; "Tennis" -> "tennis"
        "Motorsport" -> "f1"; "Kampfsport" -> "ufc"; "Golf" -> "golf"; "Baseball" -> "mlb"; "Rugby & Cricket" -> "cricket"
        else -> "other"
    }

    /** True when [text] names one of [names] (case-insensitive; names shorter than 3 characters are ignored). Used for "Favorites only" on TV guide shows. */
    fun mentionsAny(text: String, names: List<String>): Boolean {
        val t = text.lowercase()
        return names.any { it.trim().length >= 3 && t.contains(it.trim().lowercase()) }
    }

    /** Progress of a show 0..1 at [now] (seconds); 0 before the start, 1 after the end, 0 for an empty or reversed span. */
    fun progress(start: Long, end: Long, now: Long): Float =
        if (end <= start) 0f else ((now - start).toFloat() / (end - start).toFloat()).coerceIn(0f, 1f)

    // ───────── T-262f (D5): "Hide results" ─────────

    /** Shown instead of the score of a finished game while "Hide results" is on. */
    const val HIDDEN_SCORE = "– : –"

    /** True when the score of a game in [state] (0 upcoming, 1 live, 2 final) is hidden: only finished games, never a running game. */
    fun hidesScore(hideResults: Boolean, state: Int): Boolean = hideResults && state == 2

    /**
     * T-321b: the number shown after the name on a sport chip ("Football 28"), null when there is none (0 or less), so the chip
     * shows the name only. Plain digits, no grouping, as before the rebuild.
     */
    fun chipCount(n: Int): String? = if (n > 0) n.toString() else null

    // ───────── T-321a: Live row ─────────

    /** A score of more than this many characters (cricket: "277/5 (63.4 ov)") does not fit the narrow score column of a Live row. */
    const val LONG_SCORE = 6

    /** A status of more than this many characters does not fit the minute badge of a Live row. */
    const val BADGE_MAX = 6

    /**
     * True when the Live row shows the score of each team on a second line under the team name instead of "2 : 0" in the middle
     * (before: the long score wrapped to 2 or 3 lines in a 75 dp column and the row height jumped). Only the longer of the two scores counts.
     */
    fun longScore(home: String?, away: String?): Boolean = maxOf(home?.length ?: 0, away?.length ?: 0) > LONG_SCORE

    /** Text of the minute badge: a short status ("41'", "Q3", "HT") as it is, a longer one as "LIVE". */
    fun liveBadge(status: String): String = status.trim().let { if (it.length > BADGE_MAX) "LIVE" else it }

    /** The status that did not fit the badge, shown small under the competition name; null when the badge shows it all. */
    fun liveNote(status: String): String? = status.trim().takeIf { it.length > BADGE_MAX }

    // ───────── T-321c: Schedule row ─────────

    /** A status of more than this many characters does not fit the first column of a Schedule row as a badge. */
    const val LEAD_MAX = 8

    /** First column of a Schedule row: [badge] is the short text in the outlined badge, [note] the full status shown small under the competition name (or null). */
    class Lead(val badge: String, val note: String?)

    /**
     * T-321c: one rule for the first column of a Schedule row (before: the LIVE badge with a cut status next to plain text like "Kuwait won by").
     * [kind] as in `statusKind`: 1 live (same badge as the Live tab), 2 final, 3 postponed, 4 cancelled. A status that is too long for the badge
     * shows a short code ("FT", "PPD", "CANC") and the full text moves to [Lead.note]. Upcoming games (0) show the time, not a badge: null.
     */
    fun scheduleLead(kind: Int, status: String): Lead? {
        val s = status.trim()
        return when (kind) {
            1 -> Lead(liveBadge(s), liveNote(s))
            2, 3, 4 -> if (s.length <= LEAD_MAX) Lead(s, null) else Lead(when (kind) { 2 -> "FT"; 3 -> "PPD"; else -> "CANC" }, s)
            else -> null
        }
    }

    /** Heading of the day: yesterday, today and tomorrow get their name in front ("Today – Saturday, 19 April"), other days only the date. */
    fun dayHeading(chipKind: Int, rel: String, date: String): String = if (chipKind in -1..1 && rel.isNotBlank()) "$rel – $date" else date

    // ───────── T-321d: Overview ─────────

    /**
     * Score on a compact card of the Overview ("Live now"): a long cricket score ("240/4 (86 ov)") loses the part in brackets (the overs),
     * which the Live tab and the Match Center still show. A short score and a score without brackets stay as they are.
     */
    fun cardScore(score: String?): String {
        val s = score?.trim().orEmpty()
        if (s.length <= LONG_SCORE) return s
        val cut = s.indexOf(" (")
        return if (cut > 0) s.substring(0, cut).trim() else s
    }

    /**
     * T-321f: width in dp of one standings column on the Leagues tab. Providers send up to six columns (played, won, drawn, lost, goal
     * difference, points); with five or more they get 34 dp so the team name keeps about 100 dp on half a 960 dp screen, otherwise 39 dp (draft).
     */
    fun standingsColDp(cols: Int): Int = if (cols <= 4) 39 else 34

    /** T-321f: text size in sp of the standings header and cells: 15 sp, 14 sp with five or more columns. */
    fun standingsFontSp(cols: Int): Float = if (cols <= 4) 15f else 14f

    /** T-321f: the group name of a standings table is shown only when there are several groups (conferences); one group is the season title. */
    fun showGroupName(groupCount: Int, name: String): Boolean = groupCount > 1 && name.isNotBlank()

    /**
     * Initials for the round league mark while the logo loads ("Premier League" gives "PL", "Champions League" "CL"); a one-word
     * name gives its first three letters ("Bundesliga" gives "BUN"). Never more than three characters.
     */
    fun leagueAbbr(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() && it[0].isLetterOrDigit() }
        if (words.isEmpty()) return ""
        return (if (words.size > 1) words.map { it[0] }.joinToString("") else words[0]).take(3).uppercase()
    }

    /**
     * Splits the line of a league tile ("2 live · 9 today", already translated) at the first " · ": the first part is drawn in the live
     * colour when a game runs, the rest muted. No separator: the whole line is the second part.
     */
    fun splitLeagueLine(line: String): Pair<String, String> {
        val cut = line.indexOf(" · ")
        return if (cut < 0) "" to line else line.substring(0, cut) to line.substring(cut)
    }

    // ───────── T-321e: Archive row ─────────

    /**
     * Score column of an Archive row. With "Hide results" on, a finished game shows [HIDDEN_SCORE]; a game without any score shows it too
     * (draft: "– : –"). Otherwise "2 – 1" (the same separator as `scoreLine`).
     */
    fun archiveScore(hideResults: Boolean, state: Int, home: String?, away: String?): String =
        if (hidesScore(hideResults, state) || (home == null && away == null)) HIDDEN_SCORE else (home ?: "–") + " – " + (away ?: "–")

    /**
     * True when an Archive row puts the team scores under the team names (cricket: "277/5 (63.4 ov)"). Never while "Hide results" hides the
     * score: that layout would show the result the viewer asked not to see.
     */
    fun archiveScoreBelow(hideResults: Boolean, state: Int, home: String?, away: String?): Boolean =
        !hidesScore(hideResults, state) && longScore(home, away)

    /** The "Archive" badge in capitals (draft: `ARCHIVE`); [text] is already in the user's language. */
    fun archiveBadge(text: String): String = text.trim().uppercase()

    // ───────── T-321g: Favorites and Channels ─────────

    /** Badge of a favourite team card (draft: "LIVE 34'"): the minute after "LIVE"; a status too long for a badge is just "LIVE". */
    fun favLiveBadge(status: String): String = liveBadge(status).let { if (it == "LIVE") it else "LIVE $it" }

    /**
     * Day and time of a game in the favourites lists (draft: "Today 21:00", "Tue 22 · 21:00"). [rel] is the word for today in the user's
     * language, [day] the day label; [dot] puts a "·" between day and time (list rows), the cards leave it out ("Tue 21:00").
     */
    fun favWhen(today: Boolean, rel: String, day: String, time: String, dot: Boolean): String = when {
        today -> "$rel $time"
        dot -> "$day · $time"
        else -> "$day $time"
    }

    /** Line after the heading "My teams" (draft: "3 of 5 · Right: more"): null while every team is on screen ([total] at most [visible]). */
    fun favSub(visible: Int, total: Int, ofText: String, moreText: String): String? =
        if (total <= visible) null else ofText.replace("{0}", visible.toString()).replace("{1}", total.toString()) + " · " + moreText

    /** Width of one team card of the favourites row: three cards, the "Add" tile and the gaps share [total] (all in dp). Never below 120. */
    fun favCardWidth(total: Float, addWidth: Float, gap: Float): Float = maxOf(120f, (total - addWidth - gap * 3f) / 3f)

    // ───────── T-321i: Team Center ─────────

    /**
     * Result of one finished game for the team [teamId]: 'W' win, 'D' draw, 'L' loss, null when it cannot be told (missing or
     * non-numeric score such as cricket "180/5", or the team is on neither side). Scores are compared as whole numbers.
     */
    fun teamResult(teamId: String, homeId: String, awayId: String, homeScore: String?, awayScore: String?): Char? {
        val h = homeScore?.trim()?.toIntOrNull() ?: return null
        val a = awayScore?.trim()?.toIntOrNull() ?: return null
        val mine = when (teamId) { homeId -> h - a; awayId -> a - h; else -> return null }
        return if (mine > 0) 'W' else if (mine < 0) 'L' else 'D'
    }

    /** The "Last 5 games" strip (draft: oldest on the left, "newest on the right"): [newestFirst] results, unknown ones dropped, at most [limit]. */
    fun formStrip(newestFirst: List<Char?>, limit: Int = 5): List<Char> = newestFirst.filterNotNull().take(limit).reversed()

    /** Numbers of the record text "15 W · 6 D · 9 L" (leading digits of each part, parts without a number are dropped). */
    fun recordNumbers(wld: String): List<Int> =
        wld.split("·").mapNotNull { p -> p.trim().takeWhile { it.isDigit() }.toIntOrNull() }

    /** Parts of the line under the team name (draft: "Bundesliga | 4th | Signal Iduna Park"): competition, rank, venue; blanks dropped. */
    fun teamHeaderParts(league: String, standing: String, venue: String): List<String> {
        val rank = standing.trim().let { s -> val k = s.lastIndexOf(" in "); if (k > 0) s.substring(0, k) else s }
        return listOf(league, rank, venue).map { it.trim() }.filter { it.isNotEmpty() }
    }

    /** Label of the record box (draft: "Record W · D · L"): [title] and the letters in the user's language; only as many letters as there are [count] numbers. */
    fun recordLabel(title: String, letters: List<String>, count: Int): String =
        if (count <= 0) title else title + " " + letters.take(count).joinToString(" · ")
}
