package com.ipvio.stream

/** T-551: the filter of a title list (rating, year, genre, country, language). No Android imports. */
object BrowseFilterLogic {
    /**
     * The test for one title. [yearKey] = "from-to" (0 = no limit), [minRating] 0 = off, null = off. Filters that are off cost
     * nothing: the metadata ([meta]) is only looked up when a filter needs it, once per title, and the year range is read once.
     */
    fun keep(minRating: Double, yearKey: String, genre: String?, country: String?, lang: String?, meta: (Item) -> Meta?): (Item) -> Boolean {
        val from = yearKey.substringBefore('-').toIntOrNull() ?: 0
        val to = yearKey.substringAfter('-').toIntOrNull() ?: 0
        val rated = minRating > 0.0
        val dated = from != 0 || to != 0
        if (!rated && !dated && genre == null && country == null) return { i -> lang == null || i.lang == lang }
        return keep@{ i ->
            if (lang != null && i.lang != lang) return@keep false
            val m = meta(i)
            (!rated || (m?.score() ?: 0.0) >= minRating) &&
                (!dated || FilterRangeLogic.inRange(from, to, m?.year?.toIntOrNull() ?: i.year ?: 0)) &&
                (genre == null || (m != null && Genres.categoriesOf(m).contains(genre))) &&
                (country == null || (m != null && m.countries.contains(country)))
        }
    }
}
