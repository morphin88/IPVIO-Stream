package com.ipvio.stream

/**
 * T-160c: the red, green, yellow and blue keys as shortcuts, pure parts without Android. Each key has one binding on a
 * short press and one on hold (8 slots). All keys start empty; the user assigns them in Settings or on the phone.
 * A binding is an [Action] and, for some actions, an argument: a channel id ([Action.CHANNEL]), the kind of a
 * categories page ([Action.CATEGORIES], "m" or "s") or a category ([Action.CATEGORY], "l|name", "m|name", "s|name").
 * Stored as one string, one slot per line ("id" or "id:argument"); a missing, unknown or damaged slot is empty.
 * Used by the TV remote (MainActivity) and the phone page (RemoteHub), so both run the same binding.
 */
object ColourKeyLogic {
    /** Actions a colour key can run. [id] is stored, so it never changes. [de] is the German text (translation key). */
    enum class Action(val id: String, val de: String, val needsArg: Boolean = false, val player: Boolean = false) {
        NONE("none", "Keine"),
        LAST_CHANNEL("last", "Letzter Sender"),
        CONTINUE("cont", "Weiterschauen"),
        FAVORITES("favs", "Favoriten"),
        MY_LIST("mylist", "Meine Liste"),
        HISTORY("hist", "Verlauf"),
        GUIDE("guide", "TV-Programm"),
        LIVE("live", "Live TV"),
        MOVIES("movies", "Filme"),
        SERIES("series", "Serien"),
        HOME("home", "Startseite"),
        SPORTS("sport", "Sport"),
        MUTE("mute", "Ton aus"),
        PHONE("phone", "Handy-Fernbedienung"),
        SURPRISE("surprise", "Überrasch mich"),
        /** T-720: incognito mode on or off. */
        INCOGNITO("incognito", "Inkognito-Modus ein/aus"),
        /** Starts one live channel (argument: channel id). */
        CHANNEL("ch", "Ein Sender …", true),
        /** Opens the categories page of movies or series (argument: "m" or "s"). */
        CATEGORIES("cats", "Kategorien", true),
        /** Opens one category (argument: kind "l", "m" or "s", then "|" and the category name). */
        CATEGORY("cat", "Eine Kategorie …", true),
        // T-506: actions for the running player; without a player they do nothing
        PLAYER_INFO("pinfo", "Technische Infos (Popup)", player = true),
        /** T-714: the same window, but it stays until the key is pressed again. */
        PLAYER_INFO_STAY("pinfostay", "Technische Infos (bleiben an)", player = true),
        PLAYER_END_TIME("pend", "Endzeit ein/aus", player = true),
        PLAYER_SUBS("psubs", "Untertitel ein/aus", player = true),
        PLAYER_SUB_SEARCH("psubsearch", "Untertitel online suchen", player = true),
        PLAYER_AUDIO("paudio", "Nächste Tonspur", player = true),
        PLAYER_ASPECT("paspect", "Bildformat wechseln", player = true),
        PLAYER_SLEEP("psleep", "Sleep-Timer weiterschalten", player = true),
        PLAYER_SCORE("pscore", "Score-Overlay einstellen", player = true),
        PLAYER_CHANNELS("pchannels", "Senderliste im Player", player = true),
        PLAYER_GUIDE("pguide", "TV-Programm im Player", player = true),
        PLAYER_FAV("pfav", "Sender als Favorit ein/aus", player = true);

        companion object {
            fun of(id: String?): Action? = entries.firstOrNull { it.id == id }
        }
    }

    /** One slot: an action and its argument ("" for actions without one). */
    data class Binding(val action: Action, val arg: String = "") {
        val wire: String get() = if (action.needsArg) action.id + ":" + arg else action.id
        val empty: Boolean get() = action == Action.NONE
    }

    val NONE = Binding(Action.NONE)

    /** Key names in slot order: red, green, yellow, blue. */
    val COLOURS = listOf("red", "green", "yellow", "blue")

    const val SLOTS = 8

    /** A press at least this long counts as "hold". */
    const val HOLD_MS = 600L

    /** Longest stored argument (channel ids and category names are much shorter). */
    const val MAX_ARG = 300

    /** All keys start empty (maintainer decision, 8 Dec 2026). */
    val DEFAULTS: List<Binding> = List(SLOTS) { NONE }

    fun slot(colour: Int, hold: Boolean): Int = colour * 2 + if (hold) 1 else 0

    /** Category kinds: "l" Live TV, "m" movies, "s" series. */
    val KINDS = listOf("l", "m", "s")

    /**
     * One slot from its stored or sent form ("last", "ch:abc", "cats:m", "cat:s|Drama"); null when it is not valid.
     * Line breaks are never valid (one slot per line in the stored string).
     */
    fun parseSlot(v: String?): Binding? {
        val s = v?.trim() ?: return null
        if (s.isEmpty() || s.contains('\n') || s.contains('\r')) return null
        val id = s.substringBefore(':')
        val a = Action.of(id) ?: return null
        if (!a.needsArg) return if (s == id) Binding(a) else null
        val arg = s.substringAfter(':', "")
        if (arg.isBlank() || arg.length > MAX_ARG) return null
        return when (a) {
            Action.CATEGORIES -> if (arg == "m" || arg == "s") Binding(a, arg) else null
            Action.CATEGORY -> {
                val k = arg.substringBefore('|', "")
                val name = arg.substringAfter('|', "")
                if (k in KINDS && name.isNotBlank()) Binding(a, arg) else null
            }
            else -> Binding(a, arg)
        }
    }

    /** The 8 bindings from the stored string; every unreadable slot is empty. */
    fun parse(stored: String?): List<Binding> {
        val parts = stored?.split('\n').orEmpty()
        return List(SLOTS) { i -> parseSlot(parts.getOrNull(i)) ?: NONE }
    }

    fun write(bindings: List<Binding>): String = List(SLOTS) { i -> (bindings.getOrNull(i) ?: NONE).wire }.joinToString("\n")

    /** [bindings] with slot [slot] set to [b]. */
    fun with(bindings: List<Binding>, slot: Int, b: Binding): List<Binding> =
        List(SLOTS) { i -> if (i == slot) b else bindings.getOrNull(i) ?: NONE }

    /** Kind and category name of a [Action.CATEGORY] binding, null for every other binding. */
    fun category(b: Binding): Pair<String, String>? =
        if (b.action == Action.CATEGORY) b.arg.substringBefore('|') to b.arg.substringAfter('|') else null

    /** Menu area ([MenuLogic] id) an action opens, or null for actions that are not an area. */
    fun tabOf(a: Action): Int? = when (a) {
        Action.HOME -> MenuLogic.HOME
        Action.MOVIES -> 1
        Action.SERIES -> 2
        Action.LIVE -> 3
        Action.FAVORITES -> MenuLogic.FAVS
        Action.MY_LIST -> MenuLogic.MYLIST
        Action.HISTORY -> MenuLogic.VERLAUF
        Action.SPORTS -> MenuLogic.SPORT
        else -> null
    }

    /** Menu area of a category kind ("l" Live TV, "m" movies, "s" series). */
    fun tabOfKind(k: String): Int = when (k) { "m" -> 1; "s" -> 2; else -> 3 }

    /** T-714: how long the popup window of [Action.PLAYER_INFO] stays. */
    const val INFO_POPUP_MS = 8_000L

    /**
     * A group of the choice list (T-714): [de] and [en] are its name, [entries] are bindings as sent by the phone. An action
     * that still needs an argument stands as "ch:" or "cat:"; the phone then asks for the channel or category.
     */
    class Group(val de: String, val en: String, val entries: List<String>)

    private fun group(de: String, en: String, vararg entries: Any) = Group(de, en, entries.map { if (it is Action) it.id else it as String })

    /** The choice list of the phone, sorted by topic. "None" stands above the groups and belongs to none. */
    val GROUPS: List<Group> = listOf(
        group("Player", "Player",
            Action.PLAYER_INFO, Action.PLAYER_INFO_STAY, Action.PLAYER_SUBS, Action.PLAYER_SUB_SEARCH, Action.PLAYER_AUDIO, Action.PLAYER_ASPECT,
            Action.PLAYER_SCORE, Action.PLAYER_CHANNELS, Action.PLAYER_GUIDE, Action.PLAYER_FAV, Action.PLAYER_END_TIME, Action.PLAYER_SLEEP, Action.MUTE),
        group("Live TV", "Live TV", Action.LIVE, Action.LAST_CHANNEL, Action.GUIDE, "ch:"),
        group("Filme und Serien", "Movies and series", Action.MOVIES, Action.SERIES, Action.CONTINUE, Action.SURPRISE, "cats:m", "cats:s"),
        group("Allgemein", "General", Action.HOME, Action.FAVORITES, Action.MY_LIST, Action.HISTORY, Action.SPORTS, Action.PHONE, Action.INCOGNITO, "cat:")
    )

    /** T-722: the group (tab) an entry stands in; the first one for "none". */
    fun groupOf(entry: String): Int = GROUPS.indexOfFirst { entry in it.entries }.coerceAtLeast(0)

    /** Every action without an argument, "None" first, then in the order of [GROUPS]. */
    val SIMPLE: List<Action> = listOf(Action.NONE) + GROUPS.flatMap { g -> g.entries.mapNotNull { Action.of(it) } }

    /**
     * Press or hold of one colour key on the TV remote. Remotes either repeat a held key (key down with a repeat count)
     * or send nothing until the key comes up, so both are handled: a hold fires as soon as a repeat arrives after
     * [HOLD_MS]; otherwise the key-up decides by the time held. Press and hold never both fire.
     */
    class Tracker {
        private var colour = -1
        private var downAt = 0L
        private var fired = false

        /** Key down of [c] (0..3); returns true (hold) when the hold fires now, null otherwise. */
        fun down(c: Int, repeatCount: Int, now: Long, long: Boolean = false): Boolean? {
            if (repeatCount == 0 || colour != c) { colour = c; downAt = now; fired = false; return null }
            if (!fired && (long || now - downAt >= HOLD_MS)) { fired = true; return true }
            return null
        }

        /** Key up of [c]; returns false (press) or true (hold) when an action fires now, null when the hold already ran. */
        fun up(c: Int, now: Long): Boolean? {
            if (colour != c) return false
            val r = if (fired) null else now - downAt >= HOLD_MS
            colour = -1; fired = false
            return r
        }
    }
}
