package com.ipvio.stream

/**
 * T-652: hides provider prefixes in front of a title ("DE | ", "NF - ", "DE-DV - ") for the screen only; the stored title,
 * ids, search and favorites keep the full one. Pure logic, no Android.
 *
 * A prefix is one to four tags in capital letters and a separator. Before a bar ("|", "┃", "▎") any tag counts; before ":",
 * " - " or a closing bracket only known tags do, so "CSI: Miami" or "WALL - E" stay.
 */
object TitlePrefixLogic {
    private val KNOWN = setOf(
        // countries and languages
        "DE", "AT", "CH", "EN", "US", "UK", "FR", "IT", "ES", "TR", "AR", "NL", "BE", "PL", "PT", "BR", "RU", "UA", "GR", "RO",
        "RS", "HR", "BA", "AL", "BG", "HU", "CZ", "SK", "SI", "MK", "SE", "NO", "DK", "FI", "IN", "IR", "KU", "EX", "YU",
        "LAT", "GER", "ENG", "FRA", "ITA", "ESP", "TUR", "MULTI", "SUB", "DUB", "SUBBED", "DUBBED", "DL",
        // picture and sound
        "4K", "8K", "UHD", "FHD", "HD", "SD", "HDR", "DV", "HEVC", "H265", "RAW", "VIP", "3D", "CAM",
        // services and collections
        "NF", "NFLX", "NETFLIX", "AMZ", "AMZN", "PRIME", "DSNP", "D+", "ATVP", "ATV+", "APPLE+", "HBO", "MAX", "PRMT", "PMTP",
        "P+", "SKY", "HULU", "PCOK", "TOP"
    )

    /** Alone before a dash these are as likely the start of a real title ("IT - Welcome to Derry"), so they stay. */
    private val WORDS = setOf("IT", "US", "AT", "NO", "IN", "MAX", "TOP", "SKY", "PRIME", "CAM")

    private const val TAG = "[A-Z0-9]{1,8}\\+?"
    private val PREFIX = Regex("^\\s*[|┃▎\\[(]?\\s*($TAG(?:[-+/_ ]$TAG){0,3})\\s*([|┃▎▌\\])]\\s*[-:]?|:|\\s[-–]\\s|-\\s)\\s*")
    private val JOINERS = Regex("[-/_ ]")

    /** Splits the text of the settings field: prefixes separated by commas. */
    fun own(text: String): List<String> = text.split(',', '\n').map { it.trim() }.filter { it.isNotEmpty() }.sortedByDescending { it.length }

    fun strip(title: String, own: List<String> = emptyList()): String {
        var t = title
        repeat(3) {
            val next = stripOwn(t, own) ?: stripKnown(t) ?: return t
            t = next
        }
        return t
    }

    /** The rest after a prefix the user typed; "DE" does not cut "Dexter". null = none fits. */
    private fun stripOwn(t: String, own: List<String>): String? {
        for (p in own) {
            if (!t.startsWith(p, ignoreCase = true)) continue
            if (p.last().isLetterOrDigit() && t.getOrNull(p.length)?.isLetterOrDigit() == true) continue
            val rest = t.substring(p.length).trimStart(' ', '|', '┃', '▎', ':', '-', '–')
            if (rest.any { it.isLetterOrDigit() }) return rest
        }
        return null
    }

    private fun stripKnown(t: String): String? {
        val m = PREFIX.find(t) ?: return null
        val rest = t.substring(m.range.last + 1).trim()
        if (rest.none { it.isLetterOrDigit() }) return null
        val tags = m.groupValues[1]
        val sep = m.groupValues[2].trim()
        if (sep.firstOrNull() in listOf('|', '┃', '▎', '▌')) {
            // any provider tag before a bar, but not a number alone ("21 | 22")
            return rest.takeIf { tags.any { it.isLetter() } }
        }
        val parts = tags.split(JOINERS).filter { it.isNotEmpty() }
        if (parts.any { it !in KNOWN }) return null
        val dash = sep == "-" || sep == "–"
        if (dash && parts.size == 1 && parts[0] in WORDS) return null
        return rest
    }
}
