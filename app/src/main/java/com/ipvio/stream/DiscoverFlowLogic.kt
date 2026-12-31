package com.ipvio.stream

import com.ipvio.stream.DiscoverLogic.Candidate
import com.ipvio.stream.DiscoverLogic.Scored
import com.ipvio.stream.DiscoverScreenLogic.Choice
import com.ipvio.stream.DiscoverScreenLogic.Stage

/**
 * T-377: the guided Discover flow, pure part (no Android imports, JVM-testable). `DiscoverScreen.kt` and `DiscoverFlow.kt`
 * draw what these functions decide.
 *
 * The flow is: a short welcome screen, then one question per screen (genre, mood, time, type), then the results. Back walks
 * the same way backwards. A title shown once in a Discover visit is not shown again in that visit ("Next", "More like this"
 * and a new choice), so the screen never cycles between the same two titles.
 *
 * Every text here is a German dictionary key (`DictT377.kt`), translated where it is drawn.
 */
object DiscoverFlowLogic {

    // ---- Back ----

    /** Where Back goes: a stage and the question shown there. */
    data class Target(val stage: Stage, val step: Int)

    /**
     * Back from [stage] on question [step]. Results go back to the last question (the answers stay), a question to the one
     * before it, the first question to the welcome screen. Null = Back leaves Discover ([SidePageBackLogic], T-614): on the
     * welcome screen, and on the results when the picker is switched off ("Mood choice (MoodPicker)").
     */
    fun back(stage: Stage, step: Int, picker: Boolean): Target? = when (stage) {
        Stage.RESULTS -> if (picker) Target(Stage.PICKER, DiscoverScreenLogic.STEPS - 1) else null
        Stage.PICKER -> if (step > 0) Target(Stage.PICKER, step - 1) else Target(Stage.WELCOME, 0)
        Stage.WELCOME -> null
    }

    // ---- The step rail above each question ----

    /** The question of each step, in the order of [DiscoverScreenLogic.STEP_TITLES]. */
    val QUESTIONS = listOf(Q_GENRE, Q_MOOD, Q_TIME, Q_TYPE)

    enum class RailState { DONE, CURRENT, NEXT }

    fun railState(step: Int, current: Int): RailState = when {
        step < current -> RailState.DONE
        step == current -> RailState.CURRENT
        else -> RailState.NEXT
    }

    /** Label under a rail node: the answer of a step already answered, otherwise the step title. A German key. */
    fun railLabel(step: Int, current: Int, c: Choice): String =
        if (step >= current) DiscoverScreenLogic.STEP_TITLES[step] else answerText(step, c)

    /** The answer of [step] in [c] as a German key. */
    fun answerText(step: Int, c: Choice): String = when (step) {
        0 -> DiscoverScreenLogic.genreText(c.genre)
        1 -> DiscoverScreenLogic.moodText(c.mood)
        2 -> DiscoverScreenLogic.timeText(c.time)
        else -> DiscoverScreenLogic.typeText(c.type)
    }

    /** The four answers of [c] in step order (German keys), e.g. for the "Same as last time" line. */
    fun summary(c: Choice): List<String> = List(DiscoverScreenLogic.STEPS) { answerText(it, c) }

    // ---- Never twice in one visit ----

    /**
     * A comparable form of a playlist title: lower case, without parts in brackets, without a leading language or country
     * tag ("DE - ", "EN | ", "[4K]") and without punctuation. Two language versions of one title give the same key, so they
     * are not both shown when their TMDB matches differ.
     */
    fun titleKey(title: String): String {
        // The tag is read in capitals ("DE - "), so a title that starts with a short word ("It: Chapter Two") keeps it
        val t = title.replace(LANG_PREFIX, "").lowercase().replace(BRACKETS, " ")
        return t.filter { it.isLetterOrDigit() }
    }

    private val BRACKETS = Regex("""[\[({][^\])}]*[\])}]""")
    private val LANG_PREFIX = Regex("""^\s*[A-Z]{2,3}\s*[-|:]\s+""")

    /**
     * [ranked] without a title whose [titleKey] (and kind) came earlier in the list or is in [shownTitles]. An empty key
     * never counts as a duplicate.
     */
    fun distinctTitles(ranked: List<Scored>, shownTitles: Set<String> = emptySet()): List<Scored> {
        val seen = HashSet<String>(shownTitles)
        return ranked.filter { s ->
            val k = titleKey(s.candidate.title)
            k.isEmpty() || seen.add(kindKey(s.candidate.isTv, k))
        }
    }

    /**
     * T-585: is [s] left over by [distinctTitles] with [shownTitles]? For a ranking that is the result of [distinctTitles] itself:
     * no title is in it twice, so the shown titles alone decide and only the titles asked for need a key ("Next").
     */
    fun notShown(s: Scored, shownTitles: Set<String>): Boolean {
        val k = titleKey(s.candidate.title)
        return k.isEmpty() || kindKey(s.candidate.isTv, k) !in shownTitles
    }

    /** [titleKey] with the kind, so a movie and a series of the same name are two titles. */
    fun kindKey(isTv: Boolean, key: String): String = (if (isTv) "t:" else "m:") + key

    /** The title keys of [cards], for [distinctTitles] and the session's shown set. Empty keys are left out. */
    fun shownTitleKeys(cards: List<Candidate>): Set<String> =
        cards.mapNotNull { c -> titleKey(c.title).takeIf { it.isNotEmpty() }?.let { kindKey(c.isTv, it) } }.toSet()

    /**
     * A new choice (not "More like this") found nothing because every fitting title was already shown in this visit: start the
     * round again (forget the shown titles, keep "Not interested") instead of showing "Nothing found". "More like this" never
     * starts over: it says "No similar titles" and keeps the cards, which is what stops the old two-title loop.
     */
    fun startOver(found: Int, shownCount: Int, moreLikeThis: Boolean): Boolean = found == 0 && shownCount > 0 && !moreLikeThis

    // ---- Welcome screen posters ----

    /** Posters on the welcome screen. */
    const val WELCOME_POSTERS = 7

    /**
     * Posters for the welcome screen: well known, well rated titles of the playlist ([pool], already filtered for private
     * categories and adult titles by the caller), at most one per main genre first, so the strip looks varied. Stable for the
     * same pool, so the strip does not change while the screen is open.
     */
    fun welcomePicks(pool: List<Candidate>, n: Int = WELCOME_POSTERS): List<String> {
        val known = pool.filter { it.rating != null && it.votes > 0 }
            .sortedWith(compareByDescending<Candidate> { it.votes }.thenBy { it.itemId })
            .take(n * 8)
            .sortedWith(compareByDescending<Candidate> { it.rating ?: 0.0 }.thenBy { it.itemId })
        val out = ArrayList<Candidate>(n)
        val genres = HashSet<Int>()
        val titles = HashSet<String>()
        for (c in known) {
            val k = titleKey(c.title)
            if (out.size < n && c.mainGenre !in genres && k !in titles) { out += c; genres += c.mainGenre; titles += k }
        }
        for (c in known) {
            val k = titleKey(c.title)
            if (out.size < n && c !in out && k !in titles) { out += c; titles += k }
        }
        return out.map { it.itemId }
    }

    /**
     * Which pick goes into strip place [slot] of [count]: the best pick in the middle, the next ones alternating left and
     * right, so the strongest posters are the brightest. -1 never happens for a slot inside the strip.
     */
    fun pickForSlot(slot: Int, count: Int): Int {
        val mid = (count - 1) / 2
        val order = (0 until count).sortedWith(compareBy<Int> { kotlin.math.abs(it - mid) }.thenBy { it })
        return order.indexOf(slot)
    }

    /** Alpha of the welcome poster at [index] of [count]: full in the middle, fading to the edges. */
    fun posterAlpha(index: Int, count: Int): Float {
        if (count <= 1) return 1f
        val mid = (count - 1) / 2f
        val d = kotlin.math.abs(index - mid) / mid
        return (1f - d * 0.72f).coerceIn(0.28f, 1f)
    }

    // ---- Results layout ----

    /** Height of the title block on the results in design pixels: the text sits at its bottom, so the buttons never move. */
    const val HERO_HEIGHT = 224

    /** Width of a poster in the row under the actions, in design pixels. */
    const val POSTER_WIDTH = 148

    /** Description length on the results (two centred lines since T-739, the second row of keys needs the space). */
    const val DESC_CHARS = 170

    /** T-739: height and least width of the two rating keys, and the line for status and loading sign, in design pixels. */
    const val RATE_HEIGHT = 58
    const val RATE_WIDTH = 300
    const val STATUS_HEIGHT = 28

    /**
     * Shade over the picture of the results, top to bottom (position, alpha of the page background): darker behind the
     * header, lighter where the picture shows, darker again behind the centred text, almost solid behind the posters.
     * Calculated for white text on a bright picture (picture dimmed by 0.2): at least 4.5:1 behind the description.
     */
    val RESULT_SHADE = listOf(0f to 0.62f, 0.2f to 0.32f, 0.42f to 0.58f, 0.68f to 0.82f, 1f to 0.97f)

    // ---- Texts (German dictionary keys, DictT377.kt) ----

    const val WELCOME_TITLE = "Was schauen wir heute?"
    const val WELCOME_TEXT = "Vier kurze Fragen, dann sucht Discover dir fünf passende Titel aus deiner Playlist."
    const val WELCOME_LEARN = "Füttere dein Profil: Je mehr Titel du magst, merkst oder ablehnst, desto besser passen die Vorschläge zu dir."
    const val START = "Los geht's"
    const val LAST_AGAIN = "Wie zuletzt"
    const val Q_GENRE = "Welches Genre darf es sein?"
    const val Q_MOOD = "Wie ist deine Stimmung?"
    const val Q_TIME = "Wie viel Zeit hast du?"
    const val Q_TYPE = "Film oder Serie?"
    const val HINT_BACK = "Zurück: vorherige Frage"
    const val CHANGE = "Neu wählen"
    const val STARTED_OVER = "Alle passenden Titel wurden schon gezeigt. Die Vorschläge beginnen von vorn."

    /** Existing dictionary row reused by the results ("Trailer", DictA / DictE). */
    const val TRAILER = "Trailer"

    /** The new texts of T-377: each needs a row with all languages in `DictT377.kt` (test). */
    fun newTexts(): List<String> = listOf(
        WELCOME_TITLE, WELCOME_TEXT, WELCOME_LEARN, START, LAST_AGAIN,
        Q_GENRE, Q_MOOD, Q_TIME, Q_TYPE, HINT_BACK, CHANGE, STARTED_OVER
    )
}
