package com.ipvio.stream

import kotlin.math.max
import kotlin.math.min

/**
 * T-275a: the recommendation engine of IPVIO Discover (MoodPicker). Pure logic, no Android imports, JVM-testable.
 * Not called anywhere yet; the candidate pool (T-275c) and the screen (T-275f) use it later.
 *
 * Input is a list of [Candidate]s that are already playlist items. The output is [Pick]s that carry only the item id of
 * the playlist: TMDB ids are inputs for matching and scoring, never a play id (plan T-275, section 5).
 */
object DiscoverLogic {

    // ---- Score weights (plan T-275, section 5). The six parts add up to 100. ----
    const val W_GENRE = 25.0
    const val W_MOOD = 25.0
    const val W_PERSONAL = 20.0
    const val W_SIMILAR = 15.0
    const val W_RUNTIME = 10.0
    const val W_RATING = 5.0

    /** "Surprise me" only: random part, so the same request does not always give the same five titles. */
    const val W_SURPRISE_JITTER = 5.0

    /** Number of results per request. */
    const val RESULTS = 5

    /** At most this many results may share one main genre (the first TMDB genre of a title). */
    const val MAX_PER_MAIN_GENRE = 2

    /** Weighted rating: votes needed before the title's own rating counts as much as the prior. */
    const val VOTE_PRIOR = 200

    /** Weighted rating: the rating assumed for a title with few or no votes. */
    const val RATING_PRIOR = 6.5

    /** Neutral share (0.0 to 1.0) for a part that cannot be judged, e.g. an unknown runtime. */
    const val NEUTRAL = 0.5

    /** Similarity by genre overlap alone counts at most this share of [W_SIMILAR]; a real TMDB "similar" hit counts fully. */
    const val GENRE_SIMILARITY_SHARE = 0.5

    /** [Reason.HIGHLY_RATED] is only given from this weighted rating share on (7.5 of 10). */
    const val HIGH_RATING_SHARE = 0.75

    /** Main genre key of a title without genres. */
    const val NO_GENRE = 0

    // ---- TMDB genre ids (https://developer.themoviedb.org/reference/genre-movie-list and genre-tv-list) ----
    object Genre {
        const val ACTION = 28
        const val ADVENTURE = 12
        const val ANIMATION = 16
        const val COMEDY = 35
        const val CRIME = 80
        const val DOCUMENTARY = 99
        const val DRAMA = 18
        const val FAMILY = 10751
        const val FANTASY = 14
        const val HISTORY = 36
        const val HORROR = 27
        const val MUSIC = 10402
        const val MYSTERY = 9648
        const val ROMANCE = 10749
        const val SCIENCE_FICTION = 878
        const val THRILLER = 53
        const val WAR = 10752
        const val WESTERN = 37

        // TV only
        const val TV_ACTION_ADVENTURE = 10759
        const val TV_KIDS = 10762
        const val TV_REALITY = 10764
        const val TV_SCI_FI_FANTASY = 10765
        const val TV_WAR_POLITICS = 10768
    }

    /**
     * T-275i: the genres of the picker, each with its TMDB id for movies and for series. Series use other ids where TMDB has
     * them (Action and Adventure: 10759, Sci-Fi and Fantasy: 10765, War: 10768). Where TMDB has no series id (Romance,
     * Horror, Thriller) the movie id is used, so such a genre finds no series. Stored by [key] in `ipvio_discover`.
     */
    enum class GenreChoice(val key: String, val movie: Int, val tv: Int) {
        COMEDY("comedy", Genre.COMEDY, Genre.COMEDY),
        DRAMA("drama", Genre.DRAMA, Genre.DRAMA),
        ACTION("action", Genre.ACTION, Genre.TV_ACTION_ADVENTURE),
        ADVENTURE("adventure", Genre.ADVENTURE, Genre.TV_ACTION_ADVENTURE),
        CRIME("crime", Genre.CRIME, Genre.CRIME),
        THRILLER("thriller", Genre.THRILLER, Genre.THRILLER),
        HORROR("horror", Genre.HORROR, Genre.HORROR),
        ROMANCE("romance", Genre.ROMANCE, Genre.ROMANCE),
        FAMILY("family", Genre.FAMILY, Genre.FAMILY),
        ANIMATION("animation", Genre.ANIMATION, Genre.ANIMATION),
        DOCUMENTARY("documentary", Genre.DOCUMENTARY, Genre.DOCUMENTARY);

        companion object {
            fun of(key: String?): GenreChoice? = values().firstOrNull { it.key == key }
        }
    }

    /** Genres of one mood for one type: [core] is what the mood is about, [fit] supports it, [avoid] contradicts it. */
    data class MoodGenres(val core: Set<Int>, val fit: Set<Int> = emptySet(), val avoid: Set<Int> = emptySet())

    /**
     * The ten moods of the picker. [key] is stable: it is stored in the profile (mood counts) and must not change.
     * [movie] and [tv] are separate because TMDB uses other genre ids for series (e.g. Action & Adventure 10759).
     */
    enum class Mood(val key: String, val movie: MoodGenres, val tv: MoodGenres) {
        FUNNY("funny",
            MoodGenres(setOf(Genre.COMEDY), setOf(Genre.ANIMATION, Genre.FAMILY), setOf(Genre.HORROR, Genre.WAR)),
            MoodGenres(setOf(Genre.COMEDY), setOf(Genre.ANIMATION, Genre.FAMILY), setOf(Genre.TV_WAR_POLITICS))),
        FEEL_GOOD("feelgood",
            MoodGenres(setOf(Genre.COMEDY, Genre.FAMILY, Genre.ROMANCE), setOf(Genre.MUSIC, Genre.ANIMATION, Genre.ADVENTURE),
                setOf(Genre.HORROR, Genre.WAR, Genre.THRILLER, Genre.CRIME)),
            MoodGenres(setOf(Genre.COMEDY, Genre.FAMILY), setOf(Genre.ANIMATION, Genre.TV_REALITY),
                setOf(Genre.CRIME, Genre.TV_WAR_POLITICS))),
        ROMANTIC("romantic",
            MoodGenres(setOf(Genre.ROMANCE), setOf(Genre.COMEDY, Genre.DRAMA, Genre.MUSIC), setOf(Genre.HORROR, Genre.WAR)),
            MoodGenres(setOf(Genre.DRAMA), setOf(Genre.COMEDY), setOf(Genre.TV_WAR_POLITICS, Genre.TV_KIDS))),
        EXCITING("exciting",
            MoodGenres(setOf(Genre.THRILLER, Genre.MYSTERY), setOf(Genre.CRIME, Genre.ACTION), setOf(Genre.FAMILY, Genre.ANIMATION)),
            MoodGenres(setOf(Genre.MYSTERY, Genre.CRIME), setOf(Genre.TV_ACTION_ADVENTURE, Genre.DRAMA), setOf(Genre.TV_KIDS, Genre.FAMILY))),
        ACTION("action",
            MoodGenres(setOf(Genre.ACTION), setOf(Genre.ADVENTURE, Genre.THRILLER, Genre.SCIENCE_FICTION), setOf(Genre.ROMANCE, Genre.DOCUMENTARY)),
            MoodGenres(setOf(Genre.TV_ACTION_ADVENTURE), setOf(Genre.TV_SCI_FI_FANTASY, Genre.CRIME), setOf(Genre.DOCUMENTARY, Genre.TV_REALITY))),
        SCARY("scary",
            MoodGenres(setOf(Genre.HORROR), setOf(Genre.THRILLER, Genre.MYSTERY), setOf(Genre.FAMILY, Genre.COMEDY, Genre.ANIMATION)),
            MoodGenres(setOf(Genre.MYSTERY), setOf(Genre.TV_SCI_FI_FANTASY, Genre.CRIME), setOf(Genre.FAMILY, Genre.TV_KIDS, Genre.COMEDY))),
        MIND_BENDING("mindbending",
            MoodGenres(setOf(Genre.SCIENCE_FICTION, Genre.MYSTERY), setOf(Genre.THRILLER, Genre.FANTASY), setOf(Genre.FAMILY)),
            MoodGenres(setOf(Genre.TV_SCI_FI_FANTASY, Genre.MYSTERY), setOf(Genre.DRAMA), setOf(Genre.TV_KIDS, Genre.TV_REALITY))),
        THOUGHTFUL("thoughtful",
            MoodGenres(setOf(Genre.DRAMA, Genre.DOCUMENTARY), setOf(Genre.HISTORY, Genre.WAR), setOf(Genre.ANIMATION, Genre.FAMILY)),
            MoodGenres(setOf(Genre.DRAMA, Genre.DOCUMENTARY), setOf(Genre.TV_WAR_POLITICS), setOf(Genre.TV_KIDS, Genre.TV_REALITY))),
        FAMILY("family",
            MoodGenres(setOf(Genre.FAMILY, Genre.ANIMATION), setOf(Genre.ADVENTURE, Genre.COMEDY, Genre.FANTASY),
                setOf(Genre.HORROR, Genre.THRILLER, Genre.CRIME, Genre.WAR)),
            MoodGenres(setOf(Genre.FAMILY, Genre.TV_KIDS, Genre.ANIMATION), setOf(Genre.COMEDY),
                setOf(Genre.CRIME, Genre.TV_WAR_POLITICS))),
        /** No genre weight; the genre and mood parts reward rating and genres the user has not seen lately instead. */
        SURPRISE("surprise", MoodGenres(emptySet()), MoodGenres(emptySet()));

        fun genres(isTv: Boolean): MoodGenres = if (isTv) tv else movie

        companion object {
            fun of(key: String?): Mood? = values().firstOrNull { it.key == key }
        }
    }

    /** The time the user has. [minMinutes] and [maxMinutes] are inclusive; null = open. Keys are stable (stored as last pick). */
    enum class TimeSlot(val key: String, val minMinutes: Int?, val maxMinutes: Int?) {
        UNDER_30("u30", null, 30),
        UP_TO_60("u60", 30, 60),
        UP_TO_90("u90", 60, 90),
        UP_TO_120("u120", 90, 120),
        OVER_120("o120", 120, null),
        ANY("any", null, null);

        companion object {
            fun of(key: String?): TimeSlot? = values().firstOrNull { it.key == key }
        }
    }

    /** Movies, series or both. Keys are stable (stored as last pick). */
    enum class ContentType(val key: String) {
        MOVIES("movies"), SERIES("series"), BOTH("both");

        fun accepts(isTv: Boolean): Boolean = when (this) { MOVIES -> !isTv; SERIES -> isTv; BOTH -> true }

        companion object {
            fun of(key: String?): ContentType? = values().firstOrNull { it.key == key }
        }
    }

    /**
     * Why a title was picked. [key] is the stable text key; T-275d maps it to a dictionary row, nothing in the app shows
     * it yet. Order = priority when two parts are equally strong.
     */
    enum class Reason(val key: String) {
        LIKED_SIMILAR("discover.reason.likedSimilar"),
        PERSONAL_TASTE("discover.reason.personalTaste"),
        FITS_MOOD("discover.reason.fitsMood"),
        FITS_TIME("discover.reason.fitsTime"),
        HIGHLY_RATED("discover.reason.highlyRated"),
        SURPRISE("discover.reason.surprise")
    }

    /**
     * One playlist title with its TMDB data. [itemId] is the playlist `Item.id` (the only id that may reach the player).
     * [tmdbKey] identifies the title across playlists and languages ("m:603" for a movie, "t:1399" for a series).
     * [runtime] in minutes (series: episode runtime), null when unknown. [restricted]: hidden by the caller's filters
     * (private or hidden category, language filter); the caller sets it because those filters need Android.
     */
    data class Candidate(
        val itemId: String,
        val tmdbKey: String,
        val isTv: Boolean,
        val genreIds: List<Int>,
        val runtime: Int? = null,
        val rating: Double? = null,
        val votes: Int = 0,
        val group: String = "",
        val title: String = "",
        val restricted: Boolean = false
    ) {
        /** The first TMDB genre, or [NO_GENRE]. */
        val mainGenre: Int get() = genreIds.firstOrNull() ?: NO_GENRE
    }

    /** What the user picked. [seed] changes per request ("Surprise me" and ties). */
    data class Request(val mood: Mood, val time: TimeSlot, val type: ContentType, val seed: Long = 0L, val genre: GenreChoice? = null)

    /**
     * What the engine knows about the user. All of it is ignored when [personal] is false.
     * [genreAffinity]: TMDB genre id to a value from -1.0 (disliked) to 1.0 (liked), see [genreAffinity].
     * [similarToLiked]: item ids found as TMDB "similar" titles of liked titles (T-275f, same path as "Because you watched").
     * [likedGenres]: the genre lists of liked titles. [recentGenres]: genres of titles seen lately ("Surprise me" avoids them).
     */
    data class Taste(
        val personal: Boolean = true,
        val genreAffinity: Map<Int, Double> = emptyMap(),
        val similarToLiked: Set<String> = emptySet(),
        val likedGenres: List<List<Int>> = emptyList(),
        val recentGenres: Set<Int> = emptySet()
    )

    /** Titles that must not appear: watched or "Not interested", by playlist item id or by TMDB key. */
    data class Exclusions(
        val itemIds: Set<String> = emptySet(),
        val tmdbKeys: Set<String> = emptySet(),
        /** Parental control: drop titles that [ParentalLogic.isAdult] detects. */
        val adultOff: Boolean = false
    )

    /** The six parts of a score, each already multiplied by its weight. */
    data class Parts(
        val genre: Double,
        val mood: Double,
        val personal: Double,
        val similar: Double,
        val runtime: Double,
        val rating: Double,
        val jitter: Double = 0.0
    ) {
        val total: Double get() = genre + mood + personal + similar + runtime + rating + jitter
    }

    data class Scored(val candidate: Candidate, val parts: Parts) {
        val score: Double get() = parts.total
    }

    /** One result: the playlist item id and the text key of the explanation. No TMDB id on purpose. */
    data class Pick(val itemId: String, val reason: Reason)

    // ---- Filters ----

    /** True when [c] may be offered: right type, not restricted, not excluded, not adult with parental control on. */
    fun passes(c: Candidate, type: ContentType, ex: Exclusions): Boolean =
        type.accepts(c.isTv) &&
            !c.restricted &&
            c.itemId !in ex.itemIds &&
            c.tmdbKey !in ex.tmdbKeys &&
            !(ex.adultOff && ParentalLogic.isAdult(c.group, c.title))

    fun filter(all: List<Candidate>, type: ContentType, ex: Exclusions): List<Candidate> = all.filter { passes(it, type, ex) }

    /** T-275i: true when [g] is not chosen (any genre) or the title has the genre's TMDB id for its kind (movie or series). */
    fun genreMatches(c: Candidate, g: GenreChoice?): Boolean = g == null || (if (c.isTv) g.tv else g.movie) in c.genreIds

    // ---- Score parts (each returns a share from 0.0 to 1.0) ----

    /** 1.0 when a core genre of the mood is present, half for only a supporting genre, else 0. */
    fun genreShare(c: Candidate, mood: Mood): Double {
        val g = mood.genres(c.isTv)
        return when {
            c.genreIds.any { it in g.core } -> 1.0
            c.genreIds.any { it in g.fit } -> 0.5
            else -> 0.0
        }
    }

    /** How much of the title is about the mood: matching genres over all genres; 0 when a genre contradicts the mood. */
    fun moodShare(c: Candidate, mood: Mood): Double {
        if (c.genreIds.isEmpty()) return 0.0
        val g = mood.genres(c.isTv)
        if (c.genreIds.any { it in g.avoid }) return 0.0
        val hits = c.genreIds.count { it in g.core || it in g.fit }
        return hits.toDouble() / c.genreIds.size
    }

    /** Average affinity of the title's genres, mapped from -1..1 to 0..1. Neutral when nothing is known. */
    fun personalShare(c: Candidate, taste: Taste): Double {
        val known = c.genreIds.mapNotNull { taste.genreAffinity[it] }
        if (known.isEmpty()) return NEUTRAL
        return ((known.average().coerceIn(-1.0, 1.0)) + 1.0) / 2.0
    }

    /** 1.0 for a TMDB "similar" hit of a liked title; else the best genre overlap with a liked title, at most [GENRE_SIMILARITY_SHARE]. */
    fun similarShare(c: Candidate, taste: Taste): Double {
        if (c.itemId in taste.similarToLiked) return 1.0
        if (c.genreIds.isEmpty()) return 0.0
        val best = taste.likedGenres.maxOfOrNull { jaccard(c.genreIds, it) } ?: 0.0
        return best * GENRE_SIMILARITY_SHARE
    }

    /**
     * 1.0 inside the slot. Outside it falls off linearly and reaches 0 at a distance of the slot's own width (30 minutes for
     * the open slots). Unknown runtime and [TimeSlot.ANY] count as [NEUTRAL] (plan T-275, section 3.3).
     */
    fun runtimeShare(runtime: Int?, slot: TimeSlot): Double {
        if (runtime == null || runtime <= 0 || slot == TimeSlot.ANY) return NEUTRAL
        val lo = slot.minMinutes ?: 0
        val hi = slot.maxMinutes ?: Int.MAX_VALUE
        if (runtime in lo..hi) return 1.0
        val width = if (slot.minMinutes != null && slot.maxMinutes != null) (hi - lo).toDouble() else 30.0
        val dist = if (runtime < lo) (lo - runtime).toDouble() else (runtime - hi).toDouble()
        return max(0.0, 1.0 - dist / width)
    }

    /** Rating weighted by vote count (Bayesian average), from 0 to 1: 3 votes of 10/10 do not beat 5,000 votes of 8/10. */
    fun ratingShare(rating: Double?, votes: Int): Double {
        val v = max(0, votes).toDouble()
        val r = (rating ?: RATING_PRIOR).coerceIn(0.0, 10.0)
        val weighted = (v / (v + VOTE_PRIOR)) * r + (VOTE_PRIOR / (v + VOTE_PRIOR)) * RATING_PRIOR
        return weighted / 10.0
    }

    /** "Surprise me": share of the title's genres the user has not seen lately (1.0 = all new). */
    fun noveltyShare(c: Candidate, taste: Taste): Double {
        if (c.genreIds.isEmpty()) return NEUTRAL
        return c.genreIds.count { it !in taste.recentGenres }.toDouble() / c.genreIds.size
    }

    /** A stable value from 0 to 1 per seed and item, independent of the order of the candidates. */
    fun jitter(seed: Long, itemId: String): Double {
        var h = seed xor itemId.hashCode().toLong() * -0x61c8864680b583ebL
        h = (h xor (h ushr 33)) * -0xae502812aa7333L
        h = h xor (h ushr 33)
        return (h ushr 11).toDouble() / (1L shl 53).toDouble()
    }

    fun score(c: Candidate, req: Request, taste: Taste): Scored {
        val p = taste.personal
        val surprise = req.mood == Mood.SURPRISE
        val parts = Parts(
            genre = W_GENRE * (if (surprise) (if (p) noveltyShare(c, taste) else NEUTRAL) else genreShare(c, req.mood)),
            mood = W_MOOD * (if (surprise) ratingShare(c.rating, c.votes) else moodShare(c, req.mood)),
            personal = if (p) W_PERSONAL * personalShare(c, taste) else 0.0,
            similar = if (p) W_SIMILAR * similarShare(c, taste) else 0.0,
            runtime = W_RUNTIME * runtimeShare(c.runtime, req.time),
            rating = W_RATING * ratingShare(c.rating, c.votes),
            jitter = if (surprise) W_SURPRISE_JITTER * jitter(req.seed, c.itemId) else 0.0
        )
        return Scored(c, parts)
    }

    /**
     * Filters, scores and sorts. One entry per [Candidate.tmdbKey] (the best one), so a title in several languages gives
     * one card. Ties are broken by the seed, then by item id, so the order is stable for one request.
     */
    fun rank(all: List<Candidate>, req: Request, taste: Taste, ex: Exclusions): List<Scored> =
        filter(all, req.type, ex).filter { genreMatches(it, req.genre) }
            .map { score(it, req, taste) }
            .sortedWith(compareByDescending<Scored> { it.score }
                .thenByDescending { jitter(req.seed, it.candidate.itemId) }
                .thenBy { it.candidate.itemId })
            .distinctBy { it.candidate.tmdbKey }

    /**
     * Takes the best [n] from [ranked] with at most [MAX_PER_MAIN_GENRE] per main genre, counting [shown] (titles already
     * on screen, e.g. for "Next"). Titles in [shown] are skipped. Returns fewer than [n] when the pool has no more variety;
     * the screen then offers to widen the choice (plan T-275, section 4).
     */
    fun diverse(ranked: List<Scored>, n: Int = RESULTS, shown: List<Scored> = emptyList()): List<Scored> {
        val perGenre = HashMap<Int, Int>()
        shown.forEach { perGenre.merge(it.candidate.mainGenre, 1, Int::plus) }
        val shownIds = shown.mapTo(HashSet()) { it.candidate.itemId }
        val out = ArrayList<Scored>(n)
        for (s in ranked) {
            if (out.size >= n) break
            if (s.candidate.itemId in shownIds) continue
            val g = s.candidate.mainGenre
            if ((perGenre[g] ?: 0) >= MAX_PER_MAIN_GENRE) continue
            perGenre[g] = (perGenre[g] ?: 0) + 1
            out += s
        }
        return out
    }

    /**
     * The explanation: the part that reached the largest share of its own weight. Parts that say nothing (neutral runtime,
     * no personal data, a rating under [HIGH_RATING_SHARE]) are not used. "Surprise me" without a stronger reason says [Reason.SURPRISE].
     */
    fun reason(s: Scored, req: Request, taste: Taste): Reason {
        val c = s.candidate
        val options = ArrayList<Pair<Reason, Double>>()
        if (taste.personal) {
            options += Reason.LIKED_SIMILAR to s.parts.similar / W_SIMILAR
            if (c.genreIds.any { it in taste.genreAffinity }) options += Reason.PERSONAL_TASTE to s.parts.personal / W_PERSONAL
        }
        if (req.mood != Mood.SURPRISE) options += Reason.FITS_MOOD to (s.parts.genre / W_GENRE + s.parts.mood / W_MOOD) / 2.0
        if (req.time != TimeSlot.ANY && c.runtime != null && c.runtime > 0) options += Reason.FITS_TIME to s.parts.runtime / W_RUNTIME
        val rated = s.parts.rating / W_RATING
        if (rated >= HIGH_RATING_SHARE) options += Reason.HIGHLY_RATED to rated
        val best = options.filter { it.second > NEUTRAL }.maxWithOrNull(
            compareBy<Pair<Reason, Double>> { it.second }.thenByDescending { it.first.ordinal })
        return best?.first ?: if (req.mood == Mood.SURPRISE) Reason.SURPRISE else Reason.FITS_MOOD
    }

    /** The whole request: rank, take five with variety, explain. Only item ids leave this function. */
    fun recommend(
        all: List<Candidate>,
        req: Request,
        taste: Taste = Taste(),
        ex: Exclusions = Exclusions(),
        n: Int = RESULTS
    ): List<Pick> = diverse(rank(all, req, taste, ex), n).map { Pick(it.candidate.itemId, reason(it, req, taste)) }

    /**
     * Genre affinity from the profile: +1 for each liked title's genre, -1 for each disliked one, +[historyWeight] for each
     * watched title's genre; the sum per genre is divided by the largest absolute sum, so values run from -1.0 to 1.0.
     */
    fun genreAffinity(
        liked: List<List<Int>>,
        disliked: List<List<Int>>,
        watched: List<List<Int>> = emptyList(),
        historyWeight: Double = 0.5
    ): Map<Int, Double> {
        val sum = HashMap<Int, Double>()
        liked.forEach { g -> g.distinct().forEach { sum.merge(it, 1.0, Double::plus) } }
        disliked.forEach { g -> g.distinct().forEach { sum.merge(it, -1.0, Double::plus) } }
        watched.forEach { g -> g.distinct().forEach { sum.merge(it, historyWeight, Double::plus) } }
        val top = sum.values.maxOfOrNull { kotlin.math.abs(it) } ?: return emptyMap()
        if (top == 0.0) return emptyMap()
        return sum.mapValues { it.value / top }
    }

    /** TMDB key of a title: "m:<id>" for movies, "t:<id>" for series. */
    fun tmdbKey(tmdbId: Int, isTv: Boolean): String = (if (isTv) "t:" else "m:") + tmdbId

    private fun jaccard(a: List<Int>, b: List<Int>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val sa = a.toSet()
        val sb = b.toSet()
        val inter = sa.count { it in sb }
        val union = sa.size + sb.size - inter
        return if (union == 0) 0.0 else min(1.0, inter.toDouble() / union)
    }
}
