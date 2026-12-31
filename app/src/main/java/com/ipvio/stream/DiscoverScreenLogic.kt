package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.ContentType
import com.ipvio.stream.DiscoverLogic.GenreChoice
import com.ipvio.stream.DiscoverLogic.Mood
import com.ipvio.stream.DiscoverLogic.Scored
import com.ipvio.stream.DiscoverLogic.TimeSlot

/**
 * T-275f: the picker and the results of the Discover screen, pure part (no Android imports, JVM-testable).
 * `DiscoverScreen.kt` draws what these functions decide; the engine itself is [DiscoverLogic].
 *
 * Every text here is a German dictionary key (`DictT275.kt`), translated where it is drawn.
 */
object DiscoverScreenLogic {

    // ---- The choice (mood, time, type) ----

    /** [genre] null = any genre (T-275i). */
    data class Choice(val mood: Mood, val time: TimeSlot, val type: ContentType, val genre: GenreChoice? = null)

    /** First visit without a stored choice: "Surprise me", any length, movies and series. */
    val DEFAULT = Choice(Mood.SURPRISE, TimeSlot.ANY, ContentType.BOTH)

    /** Stored form of the last choice (`ipvio_discover`, key `last`): the three stable keys, e.g. `funny,u90,movies`. */
    fun encodeChoice(c: Choice): String = c.mood.key + "," + c.time.key + "," + c.type.key + (c.genre?.let { "," + it.key } ?: "")

    /** Reads [encodeChoice]; a missing or broken value gives null. */
    fun decodeChoice(s: String?): Choice? {
        val p = s?.split(',') ?: return null
        if (p.size != 3 && p.size != 4) return null
        val mood = Mood.of(p[0]) ?: return null
        val time = TimeSlot.of(p[1]) ?: return null
        val type = ContentType.of(p[2]) ?: return null
        // T-275i: the fourth part (genre) is optional; a choice stored before it existed has no genre
        val genre = if (p.size == 4) GenreChoice.of(p[3]) ?: return null else null
        return Choice(mood, time, type, genre)
    }

    /**
     * Preselected choice when the screen opens: the stored last choice; without one the most picked mood (ties: order of
     * [Mood]) with any length and both types; without mood counts [DEFAULT].
     */
    fun initialChoice(stored: String?, moodCounts: Map<String, Int>): Choice {
        decodeChoice(stored)?.let { return it }
        val top = Mood.values().filter { (moodCounts[it.key] ?: 0) > 0 }.maxByOrNull { moodCounts[it.key] ?: 0 }
        return if (top != null) DEFAULT.copy(mood = top) else DEFAULT
    }

    // ---- Picker flow (plan T-275, section 4: OK marks and goes to the next row, Up goes back, Back leaves) ----

    /** Number of picker rows: mood, time, type. */
    const val STEPS = 4

    /** The row after [step], or null after the last row (then the results are computed). */
    fun nextStep(step: Int): Int? = if (step + 1 < STEPS) step + 1 else null

    /** T-377: [WELCOME] is the short screen before the first question (DiscoverFlowLogic). */
    enum class Stage { WELCOME, PICKER, RESULTS }

    /**
     * With the picker switched off ("Mood choice (MoodPicker)" off) the screen opens on the results of the last choice.
     * T-377: with the picker on it opens on the welcome screen (before: straight on the first question).
     */
    fun startStage(picker: Boolean): Stage = if (picker) Stage.WELCOME else Stage.RESULTS

    // ---- Fewer than five hits: one pill that widens the choice ----

    /** The wider choice and its button text: first any length, then movies and series; null when nothing is left to widen. */
    fun widen(c: Choice): Pair<Choice, String>? = when {
        c.time != TimeSlot.ANY -> c.copy(time = TimeSlot.ANY) to WIDEN_TIME
        c.type != ContentType.BOTH -> c.copy(type = ContentType.BOTH) to WIDEN_TYPE
        c.genre != null -> c.copy(genre = null) to WIDEN_GENRE
        else -> null
    }

    // ---- Coverage of the TMDB data (plan T-275, sections 2a and 4) ----

    /** Below this share of movies and series with TMDB data the screen says that the suggestions come from few titles. */
    const val LOW_COVERAGE_PERCENT = 20

    /** Share of titles with TMDB data in percent (0 to 100), or null when nothing is known. */
    fun coveragePercent(withMeta: Int, total: Int): Int? {
        if (total <= 0 || withMeta < 0) return null
        return ((withMeta.toLong() * 100) / total).toInt().coerceIn(0, 100)
    }

    fun lowCoverage(percent: Int?): Boolean = percent != null && percent < LOW_COVERAGE_PERCENT

    // ---- Filters per request (the pool is built without them, DiscoverPool) ----

    /**
     * Private categories as on Home ([PrivateLogic.isPrivate] for one title without building an `Item`): the category is
     * marked private, or the parental flag of private categories is on and the title looks adult.
     */
    fun restricted(isTv: Boolean, group: String, title: String, privateKeys: Set<String>, privateParental: Boolean): Boolean =
        (privateKeys.isNotEmpty() && PrivateLogic.key(if (isTv) Kind.SERIES else Kind.MOVIE, group) in privateKeys) ||
            (privateParental && ParentalLogic.isAdult(group, title))

    /**
     * What a request leaves out. Watched titles ([history]) only with "Use history and progress" on; "Not interested" of
     * the profile ([disliked] TMDB keys) only with "Personal suggestions" on (off = the profile is not read, plan section 3.5).
     * [sessionIds] / [sessionKeys]: titles dropped on this screen since it opened ("Next", "Not interested"), always.
     */
    fun exclusions(
        history: Collection<String>, useHistory: Boolean,
        disliked: Collection<String>, personal: Boolean,
        sessionIds: Set<String>, sessionKeys: Set<String>,
        adultOff: Boolean
    ): DiscoverLogic.Exclusions = DiscoverLogic.Exclusions(
        itemIds = (if (useHistory) history.toHashSet() else HashSet()) + sessionIds,
        tmdbKeys = (if (personal) disliked.toHashSet() else HashSet()) + sessionKeys,
        adultOff = adultOff
    )

    /** Number of watched titles whose genres feed the taste ("Use history and progress"). */
    const val HISTORY_TASTE = 50

    /** Number of watched titles whose genres count as "seen lately" for "Surprise me". */
    const val HISTORY_RECENT = 10

    /**
     * The taste for a request. With [personal] off nothing of the profile is read. [watched] = genre lists of watched titles,
     * newest first (empty when history use is off). [similar] = item ids found as TMDB "similar" titles of liked titles or of
     * "More like this".
     */
    fun taste(
        personal: Boolean,
        profile: DiscoverPrefsLogic.Profile,
        watched: List<List<Int>>,
        similar: Set<String>
    ): DiscoverLogic.Taste {
        if (!personal) return DiscoverLogic.Taste(personal = false)
        return DiscoverLogic.Taste(
            personal = true,
            genreAffinity = DiscoverLogic.genreAffinity(profile.liked.map { it.genreIds }, profile.disliked.map { it.genreIds }, watched.take(HISTORY_TASTE)),
            similarToLiked = similar,
            likedGenres = profile.liked.map { it.genreIds },
            recentGenres = watched.take(HISTORY_RECENT).flatten().toSet()
        )
    }

    /** Liked titles whose TMDB "similar" titles are looked up for a request (the most recent ones, as "Because you watched"). */
    const val SIMILAR_SOURCES = 3

    // ---- "Next" and "Not interested": replace one card ----

    /**
     * The title that takes the place of card [index] in [cards]: the best of [ranked] that is not on screen and not in
     * [skip] (titles already dropped), keeping at most [DiscoverLogic.MAX_PER_MAIN_GENRE] per main genre among the other
     * cards when possible. Null when the ranking has nothing left. [fresh]: a further condition; T-585: asked last and only for a
     * title that would be taken, so its cost does not grow with the ranking.
     */
    fun replacement(ranked: List<Scored>, cards: List<Scored>, index: Int, skip: Set<String>, fresh: (Scored) -> Boolean = { true }): Scored? {
        val onScreen = cards.mapTo(HashSet()) { it.candidate.itemId }
        val perGenre = HashMap<Int, Int>()
        cards.forEachIndexed { i, s -> if (i != index) perGenre.merge(s.candidate.mainGenre, 1, Int::plus) }
        var first: Scored? = null
        for (s in ranked) {
            val room = (perGenre[s.candidate.mainGenre] ?: 0) < DiscoverLogic.MAX_PER_MAIN_GENRE
            if (!room && first != null) continue
            if (s.candidate.itemId in onScreen || s.candidate.itemId in skip || !fresh(s)) continue
            if (room) return s
            first = s
        }
        return first
    }

    /** [cards] with card [index] replaced by [next], or without it when [next] is null. */
    fun <T> replaceAt(cards: List<T>, index: Int, next: T?): List<T> {
        if (index !in cards.indices) return cards
        val out = cards.toMutableList()
        if (next == null) out.removeAt(index) else out[index] = next
        return out
    }

    /**
     * T-275i: "More like this" without TMDB "similar" titles (they exist for few titles): titles of the same kind (movie or
     * series) that share a genre with [seed], the most shared genres first, at most [NEIGHBOUR_LIMIT].
     */
    fun genreNeighbours(seed: DiscoverLogic.Candidate, pool: List<DiscoverLogic.Candidate>): Set<String> {
        if (seed.genreIds.isEmpty()) return emptySet()
        val own = seed.genreIds.toHashSet()
        return pool.asSequence()
            .filter { it.itemId != seed.itemId && it.tmdbKey != seed.tmdbKey && it.isTv == seed.isTv }
            .map { it to it.genreIds.count { g -> g in own } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(NEIGHBOUR_LIMIT)
            .mapTo(HashSet()) { it.first.itemId }
    }

    const val NEIGHBOUR_LIMIT = 40

    /** The label of a genre in the picker: "Egal" for any genre. Each label is an existing dictionary row. */
    fun genreText(g: GenreChoice?): String = when (g) {
        null -> "Egal"
        GenreChoice.COMEDY -> "Komödie"
        GenreChoice.DRAMA -> "Drama"
        GenreChoice.ACTION -> "Action"
        GenreChoice.ADVENTURE -> "Abenteuer"
        GenreChoice.CRIME -> "Krimi"
        GenreChoice.THRILLER -> "Thriller"
        GenreChoice.HORROR -> "Horror"
        GenreChoice.ROMANCE -> "Romantik"
        GenreChoice.FAMILY -> "Familie"
        GenreChoice.ANIMATION -> "Animation"
        GenreChoice.DOCUMENTARY -> "Dokumentation"
    }

    /** Genre labels of the picker (existing rows in the other dictionaries). */
    val GENRE_LABELS = listOf("Komödie", "Drama", "Action", "Abenteuer", "Krimi", "Thriller", "Horror", "Romantik", "Familie", "Animation", "Dokumentation")

    // ---- T-275i: "My profile" (read only) ----

    /** The picker label of a TMDB movie genre id, or null for a genre the picker does not offer. */
    fun genreName(id: Int): String? = DiscoverLogic.GenreChoice.values().firstOrNull { it.movie == id }?.let { genreText(it) }

    /** Points by genre in percent (sign shown by the screen), largest magnitude first; genres the picker does not offer are left out. */
    fun genreRows(affinity: Map<Int, Double>): List<Pair<String, Int>> =
        affinity.mapNotNull { (id, v) -> genreName(id)?.let { it to kotlin.math.round(v * 100).toInt() } }
            .sortedByDescending { kotlin.math.abs(it.second) }

    /** Picked moods with their counts, most picked first. */
    fun moodRows(moods: Map<String, Int>): List<Pair<String, Int>> =
        moods.mapNotNull { (k, n) -> Mood.of(k)?.let { moodText(it) to n } }.sortedByDescending { it.second }

    // ---- T-275i: the genre row shows a short list; "Mehr anzeigen" shows all ----

    /** Genres shown before "Show more" (plus "Any" = 9 pills in the row, with the "Show more" pill 10). */
    const val GENRE_SHOWN = 8

    /**
     * The genre pills of the row and whether "Show more" is offered. Expanded or with a hidden genre chosen, all pills show
     * and no "Show more" pill. Null (any genre) comes first.
     */
    fun genreRow(expanded: Boolean, selected: GenreChoice?): Pair<List<GenreChoice?>, Boolean> {
        val all = listOf<GenreChoice?>(null) + GenreChoice.values().toList()
        val hidden = selected != null && GenreChoice.values().indexOf(selected) >= GENRE_SHOWN
        return if (expanded || hidden) all to false else all.take(GENRE_SHOWN + 1) to true
    }

    // ---- Texts (German dictionary keys) ----

    fun moodText(m: Mood): String = when (m) {
        Mood.FUNNY -> "Lustig"
        Mood.FEEL_GOOD -> "Gute Laune"
        Mood.ROMANTIC -> "Romantisch"
        Mood.EXCITING -> "Spannend"
        Mood.ACTION -> "Action"
        Mood.SCARY -> "Gruselig"
        Mood.MIND_BENDING -> "Kopfkino"
        Mood.THOUGHTFUL -> "Nachdenklich"
        Mood.FAMILY -> "Familie"
        Mood.SURPRISE -> "Überrasch mich"
    }

    fun timeText(t: TimeSlot): String = when (t) {
        TimeSlot.UNDER_30 -> "Unter 30 Min."
        TimeSlot.UP_TO_60 -> "30–60 Min."
        TimeSlot.UP_TO_90 -> "60–90 Min."
        TimeSlot.UP_TO_120 -> "90–120 Min."
        TimeSlot.OVER_120 -> "Über 2 Std."
        TimeSlot.ANY -> "Egal"
    }

    fun typeText(t: ContentType): String = when (t) {
        ContentType.MOVIES -> "Filme"
        ContentType.SERIES -> "Serien"
        ContentType.BOTH -> "Filme und Serien"
    }

    /** Step titles of the picker rows (mood, time, type); the type row reuses an existing dictionary row. */
    val STEP_TITLES = listOf("Genre", "Stimmung", "Zeit", "Typ")

    // Actions under the billboard. Play, My list, In my list and Next reuse existing dictionary rows.
    const val PLAY = "Abspielen"
    /** T-739: thumbs up ("more like this") and thumbs down ("not interested"), the two main keys of the results. */
    const val LIKE = "Mag ich"
    const val DISLIKE = "Mag ich nicht"
    const val MY_LIST = "Meine Liste"
    const val IN_LIST = "In Meiner Liste"
    const val NEXT = "Weiter"

    const val NO_POOL_TITLE = "Noch keine Vorschläge"
    const val NO_POOL_TEXT = "Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal."
    const val NONE_TITLE = "Nichts Passendes gefunden"
    const val NONE_TEXT = "Für diese Auswahl gibt es in deiner Playlist keine passenden Titel."
    const val WIDEN_TIME = "Jede Länge zeigen"
    const val WIDEN_TYPE = "Filme und Serien zeigen"
    /** T-275i: drops the genre filter. */
    const val WIDEN_GENRE = "Alle Genres zeigen"
    const val COVERAGE_LOW = "Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln."
    const val COVERAGE_LABEL = "Titel mit TMDB-Daten"
    const val NO_SIMILAR = "Keine ähnlichen Titel in deiner Playlist"
    /** T-275i: says which title the actions under the billboard act on. */
    const val ACTION_HINT = "Die Aktionen gelten für den großen Titel oben."
    /** T-275i: "My profile" info (read only): button and labels. DISLIKE is reused for the count. */
    const val PROFILE_BUTTON = "Mein Profil"
    const val PROFILE_LIKED = "Gefällt mir"
    const val PROFILE_HISTORY = "Gesehene Titel"
    const val PROFILE_GENRES = "Punkte nach Genre"
    const val PROFILE_MOODS = "Gewählte Stimmungen"
    /** T-275i: "Undo" of a title in the profile, the note on the stored limit, and the empty list. */
    const val UNDO = "Rückgängig"
    /** T-275i: opens all genres of the picker row. */
    const val MORE_SHOW = "Mehr anzeigen"
    const val PROFILE_LIMIT = "Es werden höchstens so viele Einträge gespeichert:"
    const val PROFILE_EMPTY = "Noch nichts."

    /** Existing dictionary rows this screen reuses (not part of `DictT275.kt`). */
    val REUSED = setOf("Action", "Familie", "Überrasch mich", "Egal", "Filme", "Serien", "Typ", PLAY, MY_LIST, IN_LIST, NEXT)

    /** Every text of the picker and the results. */
    fun allTexts(): List<String> =
        Mood.values().map { moodText(it) } + TimeSlot.values().map { timeText(it) } + ContentType.values().map { typeText(it) } +
            STEP_TITLES + listOf(PLAY, LIKE, DISLIKE, MY_LIST, IN_LIST, NEXT) +
            listOf(NO_POOL_TITLE, NO_POOL_TEXT, NONE_TITLE, NONE_TEXT, WIDEN_TIME, WIDEN_TYPE, COVERAGE_LOW, COVERAGE_LABEL, NO_SIMILAR, WIDEN_GENRE, ACTION_HINT, PROFILE_BUTTON, PROFILE_LIKED, PROFILE_HISTORY, PROFILE_GENRES, PROFILE_MOODS, UNDO, PROFILE_LIMIT, PROFILE_EMPTY, MORE_SHOW)

    /** The new texts of this step: each needs a row in `DictT275.kt` (test). */
    fun newTexts(): List<String> = allTexts().filter { it !in REUSED }.distinct()
}
