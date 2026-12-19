package com.ipvio.stream

/**
 * T-324: pure logic of the phone page for the content choice (plan docs/tasks/T-324-phone-content-choice.md).
 * The TV sends the categories as a numbered list; the phone sends back the numbers it keeps. Numbers, not names, go
 * over the wire: a name with odd characters cannot break the form, and only numbers of the list are accepted.
 * No Android, testable on the JVM.
 */
object PhoneContentLogic {

    /**
     * Keep set from the phone's form value "0,3,7". Only numbers inside 0 until [n] count; duplicates and junk are
     * dropped. An empty value keeps nothing.
     */
    fun parseKeep(value: String?, n: Int): Set<Int> {
        if (value.isNullOrBlank()) return emptySet()
        val out = HashSet<Int>()
        for (part in value.split(',')) {
            val k = part.trim().toIntOrNull() ?: continue
            if (k in 0 until n) out.add(k)
        }
        return out
    }

    /** The categories the phone currently keeps, given the TV's excluded set (what the TV has so far). */
    fun keepFromExcluded(names: List<String>, excluded: Set<String>): Set<Int> =
        names.indices.filter { names[it] !in excluded }.toHashSet()

    /** Back to the TV's form: the excluded names for the given keep set. */
    fun excludedFromKeep(names: List<String>, keep: Set<Int>): Set<String> =
        names.indices.filter { it !in keep }.mapTo(HashSet()) { names[it] }

    /**
     * Quick filter "DE": categories whose name holds the code as a whole word ("DE | Kinder", "EU - DE", "de:"), not
     * a part of another word ("DEUTSCH" does not match "DE"; use "DEUTSCH" for that). Matching ignores case and accents.
     */
    fun matchesCode(name: String, code: String): Boolean {
        val c = ContentChoiceLogic.searchKey(code)
        if (c.isEmpty()) return false
        val key = ContentChoiceLogic.searchKey(name)
        val word = Regex("(^|[^a-z0-9])" + Regex.escape(c) + "($|[^a-z0-9])")
        return word.containsMatchIn(key)
    }

    /**
     * Indices (in list order) of the categories that the search [query] and the optional [code] filter show. Both
     * conditions must hold. An empty query and no code show everything.
     */
    fun visible(names: List<String>, query: String, code: String?): List<Int> =
        names.indices.filter { i ->
            ContentChoiceLogic.matches(names[i], query) && (code.isNullOrBlank() || matchesCode(names[i], code))
        }

    /**
     * "Select all" on the phone: keep every shown category (the ones the filter shows), leave the rest as they are.
     * [none] drops the shown ones instead.
     */
    fun setShown(keep: Set<Int>, shown: List<Int>, none: Boolean = false): Set<Int> =
        if (none) keep - shown.toSet() else keep + shown

}
