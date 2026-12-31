package com.ipvio.stream

/**
 * T-730: is a list from an Xtream API (channels, movies or series) complete? A provider can answer with a valid but much too short
 * list (reported: 6 of 37,192 movies). Before, only an empty list counted as missing. Pure Kotlin, no Android imports.
 *
 * A short list alone proves nothing: many providers name categories that are empty for the login. So a few of the missing
 * categories are asked for on their own first ([fill]); only when one of them has entries is the list really short.
 */
object XtreamShortLogic {
    /** So many missing categories are asked for before "they are simply empty" is believed. */
    const val PROBES = 3
    /** Most single requests for one kind. */
    const val MAX_ASK = 200
    /** So many requests without an answer end the attempt. */
    const val MAX_FAILS = 3

    enum class Verdict {
        /** Nothing is missing (any more). */
        COMPLETE,
        /** Missing categories have entries that did not arrive. */
        SHORT,
        /** Most categories are missing and the provider did not answer when asked for them. */
        UNKNOWN
    }

    /**
     * The [wanted] categories (ids) without a single entry in the list ([seen] = category ids of the entries), or empty when the list
     * looks complete. Same rule as [LoadLogic.missingCategories]: at least 5 categories, and less than half of them arrived.
     */
    fun missing(wanted: Set<String>, seen: Set<String>): List<String> {
        if (wanted.size < 5) return emptyList()
        val out = wanted.filter { it !in seen }
        return if ((wanted.size - out.size) * 2 < wanted.size) out else emptyList()
    }

    /** The first, middle and last category first: empty ones often stand together. */
    fun order(missing: List<String>): List<String> {
        if (missing.size <= PROBES) return missing
        val first = listOf(missing.first(), missing[missing.size / 2], missing.last())
        return first + missing.filter { it !in first }
    }

    /**
     * Asks for the [missing] categories one by one. [ask] returns the number of entries of a category, null = no usable answer.
     * [probeOnly]: stop as soon as the list is known to be short (the caller fetches it again as a whole).
     */
    fun fill(missing: List<String>, probeOnly: Boolean, ask: (String) -> Int?): Verdict {
        if (missing.isEmpty()) return Verdict.COMPLETE
        var asked = 0
        var found = 0
        var failed = 0
        for (id in order(missing)) {
            if (failed >= MAX_FAILS || asked >= MAX_ASK || (found == 0 && asked >= PROBES)) break
            asked++
            val n = ask(id)
            if (n == null) failed++ else if (n > 0) found++
            if (probeOnly && found > 0) return Verdict.SHORT
        }
        return when {
            found == 0 -> if (failed == 0) Verdict.COMPLETE else Verdict.UNKNOWN
            failed == 0 && asked == missing.size -> Verdict.COMPLETE
            else -> Verdict.SHORT
        }
    }

    /** Diagnostics line (numbers only). [kind] = "channels", "movies" or "series". */
    fun note(kind: String, wanted: Int, missing: Int, asked: Int, verdict: Verdict): String =
        "Xtream: $kind of ${wanted - missing} of $wanted categories arrived, $asked missing categories asked for one by one: " + when (verdict) {
            Verdict.COMPLETE -> "nothing is missing"
            Verdict.SHORT -> "the list is too short"
            Verdict.UNKNOWN -> "no answer"
        }
}
