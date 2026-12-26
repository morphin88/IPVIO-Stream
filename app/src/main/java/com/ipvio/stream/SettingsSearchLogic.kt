package com.ipvio.stream

/** Search of the settings overview (T-475, B-597): what Back does, and what is kept while a studio page is open. */
internal object SettingsSearchLogic {
    enum class Back {
        /** A sub page is open: back to the overview, which still shows the hits. */
        TO_OVERVIEW,
        /** The overview shows hits: empty the search, the cursor goes to the search field. */
        CLEAR_SEARCH,
        /** Nothing to do here: the app handles Back. */
        NOT_HANDLED
    }

    fun back(page: Int, query: String): Back = when {
        page >= 0 -> Back.TO_OVERVIEW
        query.isNotEmpty() -> Back.CLEAR_SEARCH
        else -> Back.NOT_HANDLED
    }

    /** [hit] = index of the opened single setting, -1 = none (a tile was opened). */
    data class Search(val query: String = "", val hit: Int = -1)

    /**
     * Back from a studio page the hub is new: the search is restored only if the app came back to it from the studio
     * ([fromStudio]). After leaving the settings in any other way the search is empty.
     */
    fun restore(kept: Search?, fromStudio: Boolean): Search = kept?.takeIf { fromStudio } ?: Search()

    /** One thing that can be found: the German name and the German words (both are dictionary keys). */
    class Source(val name: String, val words: String = "")

    private val RX_SIGNS = Regex("[^\\p{L}\\p{M}\\p{N}]+")

    /**
     * How texts are compared (T-477): no case, no accents or vowel marks, ß = ss, Turkish ı/İ = i, other signs = space.
     * Every script is kept. Same folding as the search of "Choose content" ([ContentChoiceLogic.searchKey]).
     */
    fun plain(s: String): String =
        ContentChoiceLogic.searchKey(s.replace("ß", "ss").replace("ẞ", "ss").replace(RX_SIGNS, " ")).replace('ı', 'i')

    /** Second spelling with German ae/oe/ue folded ([SportShowGroupLogic.fold]), so "groesse" finds "Größe". */
    private fun folded(s: String): String = plain(SportShowGroupLogic.fold(s))

    /** Text to search in: every given text in both spellings, one per line, so a word cannot run from one text into the next. */
    private fun keys(texts: List<String>): String = texts.distinct().flatMap { listOf(plain(it), folded(it)) }.distinct().joinToString("\n")

    /**
     * The search of one language (B-605): build once per language, then [find] for every input. [li] = language shown;
     * [tr] = dictionary lookup. German and English are searched in every language.
     */
    class Index(sources: List<Source>, li: Int, tr: (String, Int) -> String) {
        private val langs = listOf(li, 0, 1).distinct()
        private val names = sources.map { s -> keys(langs.map { tr(s.name, it) }) }
        private val words = sources.map { s -> if (s.words.isEmpty()) "" else keys(langs.map { tr(s.words, it) }) }

        /**
         * Positions in the sources that contain every word of [query] (parts of words count, any order): first those
         * found by their name alone, then those that need the words.
         */
        fun find(query: String): List<Int> {
            val parts = plain(query).split(' ').filter { it.isNotEmpty() }.map { it to folded(it) }
            if (parts.isEmpty()) return emptyList()
            fun has(i: Int, withWords: Boolean) = parts.all { (p, f) ->
                names[i].contains(p) || names[i].contains(f) || (withWords && (words[i].contains(p) || words[i].contains(f)))
            }
            val byName = names.indices.filter { has(it, false) }
            val rest = names.indices.filter { it !in byName && has(it, true) }
            return byName + rest
        }
    }
}
