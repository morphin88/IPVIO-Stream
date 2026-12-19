package com.ipvio.stream

/**
 * T-067: matching playlist channels with the channels of an XMLTV guide when the tvg-id is missing or not exactly the
 * guide's ID. Before, only an exact tvg-id gave a channel its program; a list without tvg-ids got nothing from XMLTV at all,
 * and an ID like "DasErste.de" next to the guide's "daserste.de@HD" stayed empty.
 *
 * Order: exact tvg-id (unchanged) → the same tvg-id after [normId] → the channel name after [normName] against the guide's
 * display names. A name used by several guide channels is only taken when the guide ID's country ending fits the channel's
 * language; otherwise the channel gets no program (better none than a wrong one).
 * Pure logic, no Android, testable.
 */
object EpgMatchLogic {
    private val MARKS = Regex("""\p{Mn}+""")
    // Language or country tag at the start: "DE: ", "DE | ", "[DE] ", "|DE| ", "DE - "
    private val LEAD = Regex("""^\W*[A-Za-z]{2,4}\s*(?:[\])|:]|\s[-–])\s*""")
    // Quality and technical words that are not part of the channel name
    private val TECH = Regex("""\b(?:uhd|fhd|hd|sd|4k|8k|hevc|h\.?26[45]|1080[pi]?|720p?|2160p?|50fps|60fps|raw|backup|vip|multi)\b""")
    private val NON_ALNUM = Regex("""[^\p{L}\p{N}+]+""")
    // T-237: country or language tag at the end: "(DE)", "[DE]", "| DE", "- DE" (the bar form may stand without a space before it)
    private val TRAIL = Regex("""\s*(?:\(\s*([A-Za-z]{2,8})\s*\)|\[\s*([A-Za-z]{2,8})\s*]|\|\s*([A-Za-z]{2,8})|\s[-–]\s+([A-Za-z]{2,8}))\s*$""")
    // Abbreviations that are also English words: after a dash they are part of the name ("Studio - IT"), as in LangTagLogic
    private val WORDLIKE_DASH = setOf("IT", "US", "AT")
    /** Change when the rules of [normName] change: [EpgCacheLogic.channelSig] mixes it in, so a stored guide is matched again once. */
    const val RULES = 2
    // Ending of a guide ID: country ".de", ".uk", a variant "@HD", or both
    private val ID_END = Regex("""(?:@[^.]*)?(?:\.[a-z]{2,3})?(?:@[^.]*)?$""")

    /** Comparison form of a channel name: no language tag, no quality words, no accents, no punctuation ("+1" stays). */
    fun normName(name: String?): String {
        if (name.isNullOrBlank()) return ""
        var t = name.trim()
        val m = LEAD.find(t)
        if (m != null && LangTagLogic.detect(m.value) != null && m.range.last + 1 < t.length) t = t.substring(m.range.last + 1)
        t = java.text.Normalizer.normalize(foldDecorative(t).lowercase(), java.text.Normalizer.Form.NFD).replace(MARKS, "")
            .replace("&", " and ").replace("ß", "ss")
        t = stripTrailingTag(t.replace(TECH, " "))
        return t.replace(NON_ALNUM, "").trim()
    }

    /**
     * T-237: "DAZN 1 ᴴᴰ", "Sky Sport ᵁᴴᴰ" or fullwidth letters become plain letters. Only the blocks of modifier and superscript letters
     * and the fullwidth forms are folded (compatibility form NFKD); a full NFKD would also turn "™" or "½" into letters and digits.
     */
    internal fun foldDecorative(s: String): String {
        var plain = true
        for (c in s) if (isDecorative(c)) { plain = false; break }
        if (plain) return s
        val b = StringBuilder(s.length)
        for (c in s) if (isDecorative(c)) b.append(java.text.Normalizer.normalize(c.toString(), java.text.Normalizer.Form.NFKD)) else b.append(c)
        return b.toString()
    }

    private fun isDecorative(c: Char): Boolean =
        c in '\u1D2C'..'\u1D6A' || c in '\u1D78'..'\u1DBF' || c in '\u2070'..'\u209F' || c in '\uFF01'..'\uFF5E'

    /** T-237: removes one trailing country or language tag when [LangTagLogic] knows it and a name is left ("dazn 1 (de)" → "dazn 1"). */
    private fun stripTrailingTag(t: String): String {
        val m = TRAIL.find(t) ?: return t
        if (m.range.first <= 0 || t.substring(0, m.range.first).isBlank()) return t
        val dash = m.groups[4] != null
        val tag = (m.groups[1] ?: m.groups[2] ?: m.groups[3] ?: m.groups[4])!!.value
        if (dash && tag.uppercase() in WORDLIKE_DASH) return t
        return if (LangTagLogic.detect(tag) != null) t.substring(0, m.range.first) else t
    }

    /** Comparison form of a tvg-id or guide ID: lower case, without country ending and variant ("DasErste.de@HD" → "daserste"). */
    fun normId(id: String?): String {
        if (id.isNullOrBlank()) return ""
        val t = id.trim().lowercase()
        val cut = t.replace(ID_END, "").ifEmpty { t }
        return cut.replace(NON_ALNUM, "")
    }

    /** Country ending of a guide ID ("ard.de" → "de", "bbcone.uk" → "uk"), null = none. */
    fun idCountry(id: String): String? {
        val t = id.lowercase().substringBefore('@')
        val dot = t.lastIndexOf('.')
        if (dot < 0 || dot == t.length - 1) return null
        val c = t.substring(dot + 1)
        return if (c.length in 2..3 && c.all { it in 'a'..'z' }) c else null
    }

    /** Does a guide ID's country fit the channel language from [LangTagLogic] ("uk"/"us"/"gb" for English)? */
    fun countryFits(country: String?, lang: String?): Boolean {
        if (country == null || lang == null) return false
        if (country == lang) return true
        return when (lang) {
            "en" -> country in setOf("uk", "us", "gb", "ie", "ca", "au")
            "de" -> country in setOf("at", "ch")
            "pt" -> country == "br"
            "es" -> country == "mx"
            "he" -> country == "il"
            else -> false
        }
    }

    /** A live channel of the playlist as far as matching needs it. */
    class Channel(val id: String, val name: String, val tvgId: String?, val lang: String?)

    /**
     * Result: [redirect] = tvg-id (lower case) that is not in the guide → guide ID to use for it;
     * [byItem] = channel ID without tvg-id → guide ID. Guide IDs in lower case.
     */
    class Result(val redirect: Map<String, String>, val byItem: Map<String, String>) {
        val targets: Set<String> get() = redirect.values.toSet() + byItem.values
    }

    /**
     * [guide] = guide ID → display names, as read from the `<channel>` elements of one XMLTV file.
     * [done] = tvg-ids (lower case) and channel IDs already resolved by an earlier guide file: left alone.
     */
    fun match(channels: List<Channel>, guide: Map<String, List<String>>, done: Set<String> = emptySet()): Result {
        if (guide.isEmpty()) return Result(emptyMap(), emptyMap())
        // T-315 (PR #376): exact IDs need no index; the two fallback indexes are built only when a channel needs them
        val ids = guide.keys.mapTo(HashSet(guide.size * 2)) { it.lowercase() }
        val byNormId by lazy(LazyThreadSafetyMode.NONE) {
            val index = HashMap<String, MutableSet<String>>()
            for (id in ids) normId(id).takeIf { it.isNotEmpty() }?.let { index.getOrPut(it) { HashSet() }.add(id) }
            index
        }
        val byName by lazy(LazyThreadSafetyMode.NONE) {
            val index = HashMap<String, MutableSet<String>>()
            for ((g, names) in guide) {
                val gl = g.lowercase()
                for (n in names) normName(n).takeIf { it.isNotEmpty() }?.let { index.getOrPut(it) { HashSet() }.add(gl) }
            }
            index
        }
        fun pick(cands: Set<String>?, lang: String?): String? = when {
            cands.isNullOrEmpty() -> null
            cands.size == 1 -> cands.first()
            else -> cands.filter { countryFits(idCountry(it), lang) }.singleOrNull()
        }
        val redirect = HashMap<String, String>()
        val byItem = HashMap<String, String>()
        for (ch in channels) {
            val tid = ch.tvgId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            if (tid != null) {
                if (tid in ids || tid in done || tid in redirect) continue
                val hit = pick(byNormId[normId(tid)], ch.lang) ?: pick(byName[normName(ch.name)], ch.lang) ?: continue
                redirect[tid] = hit
            } else {
                if (ch.id in done) continue
                val hit = pick(byName[normName(ch.name)], ch.lang) ?: continue
                byItem[ch.id] = hit
            }
        }
        return Result(redirect, byItem)
    }
}
