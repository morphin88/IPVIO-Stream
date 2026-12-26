package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Genre as G

/**
 * T-276a: the smart collections ("Slasher", "Heists", ...) and the categories of the Anime and Kids hubs as data.
 * Pure logic, no Android imports, covered by `CollectionRulesTest`. Loaded by [SmartCatFetch], matched by [SmartCatTitles].
 *
 * A collection is a TMDB keyword list with a genre condition, or a genre condition alone. The movie rules were tested on a
 * public TMDB extract (plan T-276, section 4). The series rules and the current data are **unverified** until the quality
 * gate of T-276c; a rule that fails there is removed. Raise [Coll.version] when a rule changes, so its list is loaded again.
 */
object CollectionRules {

    /** Where a collection is shown: next to the genres of Movies and Series, or only inside one hub. */
    enum class Area { GENERAL, ANIME, KIDS }

    /**
     * [keywords]: the title has at least one of them (empty = no keyword needed, decided on the device).
     * [any]: at least one of these genres; [all]: every one of them; [not]: none of them. A rule uses [any] or [all], not both.
     */
    data class Rule(
        val keywords: List<Int> = emptyList(), val any: Set<Int> = emptySet(), val all: Set<Int> = emptySet(),
        val not: Set<Int> = emptySet()
    )

    /**
     * [key] is stored (never rename it). [movie] / [tv]: the rule per type, null = the collection has no titles of that type.
     * [list]: key of the collection whose TMDB list is used, so a hub category can share the list of a general one.
     * [animeOnly]: only titles that are anime as well.
     */
    data class Coll(
        val key: String, val area: Area, val movie: Rule?, val tv: Rule?, val list: String = key,
        val animeOnly: Boolean = false, val version: Int = 1
    ) {
        fun rule(isTv: Boolean): Rule? = if (isTv) tv else movie
        /** Decided on the device from the genres alone, no TMDB list. */
        val local: Boolean get() = (movie ?: tv)?.keywords.orEmpty().isEmpty()
    }

    private val MOVIE_TO_TV = mapOf(
        G.ACTION to G.TV_ACTION_ADVENTURE, G.ADVENTURE to G.TV_ACTION_ADVENTURE, G.SCIENCE_FICTION to G.TV_SCI_FI_FANTASY,
        G.FANTASY to G.TV_SCI_FI_FANTASY, G.WAR to G.TV_WAR_POLITICS
    )
    /** Genres TMDB does not have for series. */
    private val MOVIE_ONLY = setOf(G.HORROR, G.THRILLER, G.ROMANCE, G.HISTORY, G.MUSIC)

    /**
     * The series form of a movie rule: genres with another id are replaced, genres that do not exist for series are dropped
     * from [Rule.any]. Null when nothing of the condition is left or a genre of [Rule.all] is missing: without its genre
     * condition a keyword is too broad.
     */
    fun tvOf(r: Rule): Rule? {
        fun map(s: Set<Int>) = s.filter { it !in MOVIE_ONLY }.map { MOVIE_TO_TV[it] ?: it }.toSet()
        if (r.all.any { it in MOVIE_ONLY }) return null
        val any = map(r.any)
        if (r.any.isNotEmpty() && any.isEmpty()) return null
        val not = map(r.not).let { if (G.FAMILY in it) it + G.TV_KIDS else it }
        return Rule(r.keywords, any, map(r.all), not)
    }

    private fun general(key: String, movie: Rule, tv: Rule? = tvOf(movie)) = Coll(key, Area.GENERAL, movie, tv)

    /** Series condition of the horror collections: TMDB has no Horror genre for series. */
    private fun horrorTv(vararg keywords: Int) = Rule(
        keywords.toList(), any = setOf(G.DRAMA, G.MYSTERY, G.TV_SCI_FI_FANTASY), not = setOf(G.TV_KIDS, G.FAMILY, G.ANIMATION, G.COMEDY)
    )

    /** The general collections, in the order of the plan. */
    val GENERAL: List<Coll> = listOf(
        // Horror
        general("slasher", Rule(listOf(12339), any = setOf(G.HORROR)), horrorTv(12339)),
        general("zombies", Rule(listOf(12377), any = setOf(G.HORROR, G.ACTION, G.COMEDY), not = setOf(G.ANIMATION)), horrorTv(12377)),
        general("vampires", Rule(listOf(3133, 12564), any = setOf(G.HORROR, G.FANTASY, G.ACTION), not = setOf(G.FAMILY)), horrorTv(3133, 12564)),
        general("ghosts", Rule(listOf(3358, 162846), any = setOf(G.HORROR)), horrorTv(3358, 162846)),
        general("possession", Rule(listOf(2626, 9712, 15001), any = setOf(G.HORROR)), horrorTv(2626, 9712)),
        general("foundfootage", Rule(listOf(163053), any = setOf(G.HORROR, G.THRILLER, G.SCIENCE_FICTION)), null),
        general("creatures", Rule(listOf(1299, 13031, 11100, 15097), any = setOf(G.HORROR)), null),
        general("horrorcomedy", Rule(all = setOf(G.HORROR, G.COMEDY))),
        general("scifihorror", Rule(all = setOf(G.HORROR, G.SCIENCE_FICTION))),
        // Crime and thriller
        general("psychothriller", Rule(listOf(12565))),
        general("serialkiller", Rule(listOf(10714), any = setOf(G.THRILLER, G.CRIME, G.HORROR))),
        general("heist", Rule(listOf(10051, 191845, 15363), any = setOf(G.CRIME, G.THRILLER, G.ACTION))),
        general("mafia", Rule(listOf(10391, 3149, 10291), any = setOf(G.CRIME))),
        general("prison", Rule(listOf(378), any = setOf(G.DRAMA, G.CRIME, G.THRILLER), not = setOf(G.ANIMATION))),
        general("spies", Rule(listOf(470, 4289), any = setOf(G.ACTION, G.THRILLER), not = setOf(G.FAMILY))),
        general("hitmen", Rule(listOf(2708, 782), any = setOf(G.ACTION, G.THRILLER), not = setOf(G.FAMILY))),
        general("courtroom", Rule(listOf(33519), any = setOf(G.DRAMA, G.THRILLER))),
        general("filmnoir", Rule(listOf(9807, 207268))),
        // Science fiction and fantasy
        general("timetravel", Rule(listOf(4379, 10854))),
        general("dystopia", Rule(listOf(4565), any = setOf(G.SCIENCE_FICTION))),
        general("apocalypse", Rule(listOf(4458))),
        general("robots", Rule(listOf(310, 14544), any = setOf(G.SCIENCE_FICTION))),
        general("space", Rule(listOf(9882, 3801), any = setOf(G.SCIENCE_FICTION))),
        general("aliens", Rule(listOf(9951, 14909), any = setOf(G.SCIENCE_FICTION))),
        general("cyberpunk", Rule(listOf(12190, 4563), any = setOf(G.SCIENCE_FICTION))),
        general("superheroes", Rule(listOf(9715))),
        general("dragons", Rule(listOf(12554), any = setOf(G.FANTASY, G.ADVENTURE))),
        general("magic", Rule(listOf(2343, 616), any = setOf(G.FANTASY))),
        general("fairytales", Rule(listOf(3205))),
        general("dinosaurs", Rule(listOf(12616))),
        // Action, sport, history
        general("martialarts", Rule(listOf(779, 780, 10278), any = setOf(G.ACTION), not = setOf(G.FAMILY))),
        general("carracing", Rule(listOf(830, 9666), any = setOf(G.ACTION, G.DRAMA), not = setOf(G.FAMILY, G.SCIENCE_FICTION))),
        general("sport", Rule(listOf(6075), any = setOf(G.DRAMA))),
        general("ww2", Rule(listOf(1956), any = setOf(G.WAR, G.DRAMA, G.HISTORY), not = setOf(G.SCIENCE_FICTION))),
        general("vietnam", Rule(listOf(2957), any = setOf(G.WAR, G.DRAMA))),
        general("ancientrome", Rule(listOf(5049, 1394))),
        general("pirates", Rule(listOf(12988), any = setOf(G.ADVENTURE))),
        general("disaster", Rule(listOf(10617), any = setOf(G.ACTION, G.THRILLER, G.DRAMA))),
        general("actioncomedy", Rule(all = setOf(G.ACTION, G.COMEDY), not = setOf(G.ANIMATION, G.FAMILY))),
        // True and adapted
        general("truestory", Rule(listOf(9672))),
        general("biography", Rule(listOf(5565))),
        general("videogame", Rule(listOf(41645))),
        general("youngadult", Rule(listOf(246466))),
        // Comedy and feeling
        general("romcom", Rule(all = setOf(G.ROMANCE, G.COMEDY), not = setOf(G.ANIMATION))),
        general("darkcomedy", Rule(listOf(10123))),
        general("parody", Rule(listOf(9755, 11931), any = setOf(G.COMEDY))),
        general("highschool", Rule(listOf(6270), any = setOf(G.COMEDY))),
        general("comingofage", Rule(listOf(10683), any = setOf(G.DRAMA, G.COMEDY))),
        general("roadtrip", Rule(listOf(7312))),
        general("christmas", Rule(listOf(207317), any = setOf(G.COMEDY, G.FAMILY, G.ROMANCE))),
        general("musicals", Rule(listOf(4344))),
        general("dance", Rule(listOf(1691), not = setOf(G.ANIMATION))),
        general("lgbtq", Rule(listOf(158718))),
    )

    private fun both(key: String, area: Area, r: Rule) = Coll(key, area, r, tvOf(r))

    /** Categories of the Anime hub. The hub decides what is anime, so these rules only sort its titles. */
    val ANIME: List<Coll> = listOf(
        both("a_shounen", Area.ANIME, Rule(listOf(207826))),
        both("a_seinen", Area.ANIME, Rule(listOf(195668))),
        both("a_isekai", Area.ANIME, Rule(listOf(237451))),
        both("a_mecha", Area.ANIME, Rule(listOf(10046))),
        both("a_shoujo", Area.ANIME, Rule(listOf(206437), any = setOf(G.ANIMATION))),
        both("a_slice", Area.ANIME, Rule(listOf(9914), any = setOf(G.ANIMATION))),
        both("a_school", Area.ANIME, Rule(listOf(190116), any = setOf(G.ANIMATION))),
        Coll("a_movies", Area.ANIME, Rule(), null),
        both("a_action", Area.ANIME, Rule(any = setOf(G.ACTION, G.ADVENTURE))),
        both("a_fantasy", Area.ANIME, Rule(any = setOf(G.FANTASY, G.SCIENCE_FICTION))),
        both("a_comedy", Area.ANIME, Rule(any = setOf(G.COMEDY))),
        both("a_drama", Area.ANIME, Rule(any = setOf(G.DRAMA))),
        both("a_mystery", Area.ANIME, Rule(any = setOf(G.MYSTERY))),
        Coll("a_family", Area.ANIME, Rule(any = setOf(G.FAMILY)), Rule(any = setOf(G.FAMILY, G.TV_KIDS))),
    )

    private fun kidsFrom(key: String, general: String): Coll =
        GENERAL.first { it.key == general }.let { Coll(key, Area.KIDS, it.movie, it.tv, list = general) }

    /** Categories of the Kids hub. The hub decides what fits children, so these rules only sort its titles. */
    val KIDS: List<Coll> = listOf(
        Coll("k_animmovies", Area.KIDS, Rule(any = setOf(G.ANIMATION)), null),
        Coll("k_animseries", Area.KIDS, null, Rule(any = setOf(G.ANIMATION))),
        Coll("k_family", Area.KIDS, Rule(any = setOf(G.FAMILY)), null),
        both("k_animals", Area.KIDS, Rule(listOf(11477))),
        both("k_princess", Area.KIDS, Rule(listOf(7376, 3205))),
        kidsFrom("k_dragons", "dragons"),
        kidsFrom("k_dinosaurs", "dinosaurs"),
        kidsFrom("k_superheroes", "superheroes"),
        kidsFrom("k_christmas", "christmas"),
        Coll("k_music", Area.KIDS, Rule(any = setOf(G.MUSIC)), null),
        Coll("k_anime", Area.KIDS, Rule(), Rule(), animeOnly = true),
    )

    /** Key of the TMDB list "anime" (input of [SmartCatLogic.isAnime]) and "adult animation" (input of [SmartCatLogic.isKids]). */
    const val ANIME_LIST = "x_anime"
    const val ADULT_ANIMATION_LIST = "x_adultanimation"
    private val HELPERS: List<Coll> = listOf(
        both(ANIME_LIST, Area.ANIME, Rule(listOf(210024), any = setOf(G.ANIMATION))),
        both(ADULT_ANIMATION_LIST, Area.KIDS, Rule(listOf(161919))),
    )

    val ALL: List<Coll> = GENERAL + ANIME + KIDS

    /** Everything that needs a list from TMDB, each list once. */
    val LISTS: List<Coll> = (ALL + HELPERS).filter { !it.local && it.list == it.key }

    /** Do the genres of a title fit the rule? The keyword is not checked here: the TMDB list stands for it. */
    fun genresFit(r: Rule, genres: Collection<Int>): Boolean =
        (r.any.isEmpty() || genres.any { it in r.any }) && genres.containsAll(r.all) && genres.none { it in r.not }

    /**
     * TMDB address (path and query, without host and key) of one page of a keyword list, best-known titles first. Excluded
     * genres are not sent: the caller drops such titles with [genresFit] from the genres in the answer.
     * Null when the rule needs no list.
     */
    fun discoverPath(r: Rule, isTv: Boolean, page: Int): String? {
        if (r.keywords.isEmpty() || page < 1) return null
        val genres = if (r.all.isNotEmpty()) r.all.joinToString("%2C") else r.any.joinToString("%7C")
        return "/3/discover/" + (if (isTv) "tv" else "movie") + "?with_keywords=" + r.keywords.joinToString("%7C") +
            (if (genres.isEmpty()) "" else "&with_genres=$genres") + "&include_adult=false&sort_by=vote_count.desc&page=$page"
    }
}
