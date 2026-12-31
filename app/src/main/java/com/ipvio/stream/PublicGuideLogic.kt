package com.ipvio.stream

/** T-704 (#618): free public guides that fill gaps of the TV guide. Pure logic. */
object PublicGuideLogic {
    /** The only source; its folder lists one or more files per country. */
    const val BASE = "https://epgshare01.online/epgshare01/"
    const val HOST = "epgshare01.online"
    const val MAX_COUNTRIES = 3
    private val FILE = Regex("""epg_ripper_([A-Z]{2})(\d*)\.xml\.gz""")

    /** Country code (as the source writes it, "UK" for Britain) → its file names, from the folder listing. */
    fun parseListing(html: String): Map<String, List<String>> =
        FILE.findAll(html).map { it.groupValues[1] to it.value }.distinct()
            .groupBy({ it.first }, { it.second }).toSortedMap()

    fun urls(listing: Map<String, List<String>>, countries: List<String>): List<String> =
        countries.flatMap { c -> listing[c].orEmpty().map { BASE + it } }

    /** ISO country code of the source's code. */
    fun iso(code: String): String = if (code == "UK") "GB" else code

    /** [code] added or removed; at most [MAX_COUNTRIES], a further one changes nothing. */
    fun toggle(chosen: List<String>, code: String): List<String> = when {
        code in chosen -> chosen - code
        chosen.size >= MAX_COUNTRIES -> chosen
        else -> chosen + code
    }

    fun split(s: String?): List<String> = s.orEmpty().split(' ').filter { it.isNotBlank() }

    /**
     * May the public file add programmes under the guide ID [key]? Only when neither the ID itself nor the ID it was matched
     * to has programmes from the provider's or the user's own guide ([fromPublic] = keys a public file filled itself).
     */
    fun mayFill(key: String, have: Map<String, List<Any>>, redirect: Map<String, String>, fromPublic: Set<String>): Boolean {
        if (key in fromPublic) return true
        if (!have[key].isNullOrEmpty()) return false
        val to = redirect[key] ?: return true
        return have[to].isNullOrEmpty() || to in fromPublic
    }
}
