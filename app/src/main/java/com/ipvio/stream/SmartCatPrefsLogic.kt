package com.ipvio.stream

import com.ipvio.stream.SmartCatLogic.Mark

/**
 * T-276b: what the user chose for the smart categories: keys, defaults and formats of the preferences file `ipvio_smartcat`,
 * one per profile. Pure logic, no Android imports, covered by `SmartCatPrefsLogicTest`. [SmartCatSettings] reads and writes it.
 */
object SmartCatPrefsLogic {

    /** Name of the preferences file, opened per profile through `Profiles.sp`. New name, nothing renamed. */
    const val FILE = "ipvio_smartcat"

    // ---- Keys in FILE. Stored data: do not rename (CLAUDE.md section 5). ----
    const val K_ON = "on"
    const val K_CONSENT = "consent"
    const val K_ANIME = "anime"
    const val K_KIDS = "kids"
    const val K_HIDE_ANIME = "hideAnime"
    const val K_HIDE_KIDS = "hideKids"
    const val K_KIDS_UNRATED = "kidsUnrated"
    const val K_KIDS_AGE = "kidsAge"
    const val K_OFF = "off"
    const val K_MARKS = "marks"
    /** T-276f: the user agreed to the higher number of requests with the lists of the Anime hub. */
    const val K_CONSENT_ANIME = "consentAnime"

    /** T-276g: the user agreed to the lists and age ratings of the Kids hub. */
    const val K_CONSENT_KIDS = "consentKids"

    /** T-276h: the consent stays on the device: never in a backup, a restore keeps the local value. */
    val CONSENT_KEYS = setOf(K_CONSENT, K_CONSENT_ANIME, K_CONSENT_KIDS)

    /** Keys of the switches. */
    val FLAGS = setOf(K_ON, K_CONSENT, K_CONSENT_ANIME, K_CONSENT_KIDS, K_ANIME, K_KIDS, K_HIDE_ANIME, K_HIDE_KIDS, K_KIDS_UNRATED)

    /**
     * [on] = main switch. [consent] = the user agreed to the TMDB requests; without it nothing is loaded. [off] = collections
     * the user switched off (all others are on, also new ones). The hub switches keep their value while [on] is off.
     */
    data class Settings(
        val on: Boolean = false, val consent: Boolean = false, val anime: Boolean = true, val kids: Boolean = true,
        val hideAnime: Boolean = false, val hideKids: Boolean = false, val kidsUnrated: Boolean = false,
        val kidsAge: Int = SmartCatLogic.AGE_DEFAULT, val off: Set<String> = emptySet(), val consentAnime: Boolean = false,
        val consentKids: Boolean = false
    ) {
        /** [keyWorks]: a TMDB key is there (`MetaRepo.enabled`). */
        fun active(keyWorks: Boolean): Boolean = on && keyWorks
        /** T-276f: the Anime entry and page: only after the user agreed to its lists ([consentAnime]). */
        fun animeHub(keyWorks: Boolean): Boolean = mayLoad(keyWorks) && anime && consentAnime
        /** T-276g: the Kids entry and page: only after the user agreed to its lists and age ratings ([consentKids]). */
        fun kidsHub(keyWorks: Boolean): Boolean = mayLoad(keyWorks) && kids && consentKids
        fun mayLoad(keyWorks: Boolean): Boolean = active(keyWorks) && consent
        /** T-276i: titles of a hub are left out elsewhere only while that hub is on, so they can always be found there. */
        fun hidesAnime(keyWorks: Boolean): Boolean = hideAnime && animeHub(keyWorks)
        fun hidesKids(keyWorks: Boolean): Boolean = hideKids && kidsHub(keyWorks)
        fun collOn(key: String): Boolean = key !in off

        /**
         * The TMDB lists these settings need, so nothing is requested for what is switched off. The anime and adult animation
         * lists belong to the rules of the hubs ([SmartCatLogic.isAnime], [SmartCatLogic.isKids]), also when a hub only hides its titles.
         * The lists of a hub count only with [animeLists] / [kidsLists]: the user has to agree to them.
         */
        fun lists(animeLists: Boolean = consentAnime, kidsLists: Boolean = consentKids): List<CollectionRules.Coll> {
            val keys = HashSet<String>()
            for (c in CollectionRules.ALL) {
                val area = when (c.area) {
                    CollectionRules.Area.GENERAL -> true
                    CollectionRules.Area.ANIME -> animeLists && anime
                    CollectionRules.Area.KIDS -> kidsLists && kids
                }
                if (area && collOn(c.key) && !c.local) keys += c.list
            }
            if ((animeLists && (anime || hideAnime)) || (kidsLists && kids)) keys += CollectionRules.ANIME_LIST
            if (kidsLists && (kids || hideKids)) keys += CollectionRules.ADULT_ANIMATION_LIST
            return CollectionRules.LISTS.filter { it.key in keys }
        }
    }

    /** T-276h: the marks of [target]: title keys that are [mark]. */
    fun marked(marks: Map<MarkKey, Mark>, target: String, mark: Mark): Set<String> =
        marks.entries.filter { it.key.target == target && it.value == mark }.mapTo(HashSet()) { it.key.mk }

    /** T-276h: does this change of a mark open the Kids hub? Then a profile with a PIN asks for it first. */
    fun markNeedsPin(target: String, after: Mark): Boolean = target == T_KIDS && after != Mark.OUT

    /** T-276h: the next state when a mark is pressed on the title page. */
    fun nextMark(mark: Mark): Mark = when (mark) { Mark.AUTO -> Mark.IN; Mark.IN -> Mark.OUT; Mark.OUT -> Mark.AUTO }

    /**
     * T-276h: the marks after a restore on a profile with a PIN: the restored ones, but the restore adds no title to the Kids
     * hub and gives back none that was removed on this device.
     */
    fun marksAfterRestore(local: Map<MarkKey, Mark>, restored: Map<MarkKey, Mark>): Map<MarkKey, Mark> {
        val out = LinkedHashMap(restored.filter { (k, v) -> !(k.target == T_KIDS && v == Mark.IN && local[k] != Mark.IN) })
        for ((k, v) in local) if (k.target == T_KIDS && v == Mark.OUT) out[k] = v
        return out
    }

    /** A stored age that is no step counts as the next lower step, never as a higher one. */
    fun age(stored: Int): Int = SmartCatLogic.AGE_STEPS.lastOrNull { it <= stored } ?: SmartCatLogic.AGE_STEPS.first()

    fun decodeOff(raw: String?): Set<String> = raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    fun encodeOff(off: Set<String>): String = off.sorted().joinToString(",")

    /** Does the change open the Kids hub for more titles? Then a profile with a PIN asks for it first. */
    fun loosensKids(before: Settings, after: Settings): Boolean =
        after.kidsAge > before.kidsAge || (after.kidsUnrated && !before.kidsUnrated)

    /**
     * The age after "Reset this page". With a profile PIN a reset never raises the age (that needs the PIN, see
     * [loosensKids]); without one it goes back to the default.
     */
    fun ageAfterReset(current: Int, pinSet: Boolean): Int =
        if (pinSet) minOf(current, SmartCatLogic.AGE_DEFAULT) else SmartCatLogic.AGE_DEFAULT

    // ---- Marks by hand ----

    /** Targets of the hubs; every other target is the key of a collection. */
    const val T_ANIME = "anime"
    const val T_KIDS = "kids"

    /** Upper bound of the marks of one profile. A new mark beyond it is refused; no older one is dropped silently. */
    const val MARKS_MAX = 5_000

    /** One mark: hub or collection and the title key `Item.mk` (it stays the same after a playlist refresh). */
    data class MarkKey(val target: String, val mk: String)

    /** One line per mark: target, code, title key, separated by tabs. Broken lines and unknown codes are skipped. */
    fun decodeMarks(raw: String?): Map<MarkKey, Mark> {
        val out = LinkedHashMap<MarkKey, Mark>()
        for (line in raw.orEmpty().split('\n')) {
            val p = line.split('\t', limit = 3)
            if (p.size != 3 || p[0].isEmpty() || p[2].isEmpty()) continue
            val m = p[1].toIntOrNull()?.let(Mark::of) ?: continue
            if (m != Mark.AUTO) out[MarkKey(p[0], p[2])] = m
        }
        return out
    }

    fun encodeMarks(m: Map<MarkKey, Mark>): String =
        m.entries.joinToString("\n") { it.key.target + "\t" + it.value.code + "\t" + it.key.mk }

    /**
     * The marks after setting [key] to [mark] ([Mark.AUTO] removes it), or null when it cannot be stored: the list is full or
     * the key holds a line break or, in the target, a tab.
     */
    fun setMark(marks: Map<MarkKey, Mark>, key: MarkKey, mark: Mark): Map<MarkKey, Mark>? {
        if (mark == Mark.AUTO) return marks - key
        if (key.target.isEmpty() || key.mk.isEmpty() || key.target.any { it == '\t' || it == '\n' } || '\n' in key.mk) return null
        if (key !in marks && marks.size >= MARKS_MAX) return null
        return marks + (key to mark)
    }
}
