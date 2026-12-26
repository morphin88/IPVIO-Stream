package com.ipvio.stream

/**
 * T-067: matching playlist channels with the channels of an XMLTV guide when the tvg-id is missing or not exactly the
 * guide's ID. Before, only an exact tvg-id gave a channel its program; a list without tvg-ids got nothing from XMLTV at all,
 * and an ID like "DasErste.de" next to the guide's "daserste.de@HD" stayed empty.
 *
 * Order: exact tvg-id (unchanged) → the same tvg-id after [normId] → the channel name after [normName] against the guide's
 * display names. A name used by several guide channels is only taken when the guide ID's country ending fits the channel's
 * language; otherwise the channel gets no program (better none than a wrong one).
 *
 * T-378: when the strict forms find nothing that fits the channel's country, a looser form is tried ([looseName], [looseId]):
 * bare or unusual language tags ("DE • DAZN 1", "DAZN 1 DE"), more technical words ("50FPS", "BACKUP"), leading zeros
 * ("Sky Sport 01"), country words ("Eurosport 1 Deutschland") and quality endings in IDs ("SkySport1HD.de"). Among several
 * guide channels the country of the channel's tag wins ("UK: …" → ".uk"), then its language; a guide channel whose country
 * speaks another language than the channel is never taken ("UK: Sky Sports" never gets a Korean "skySports.kr").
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
    const val RULES = 3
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
        c in '\u02B0'..'\u02E4' || c in '\u1D2C'..'\u1D6A' || c in '\u1D78'..'\u1DBF' || c in '\u2070'..'\u209F' || c in '\uFF01'..'\uFF5E'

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
        // T-378: "uk" is the language Ukrainian and the guide country United Kingdom
        if (country == lang) return lang != "uk"
        return when (lang) {
            "en" -> country in setOf("uk", "us", "gb", "ie", "ca", "au")
            "de" -> country in setOf("at", "ch")
            "pt" -> country == "br"
            "es" -> country == "mx"
            "he" -> country == "il"
            "uk" -> country == "ua"
            else -> false
        }
    }


    // ---- T-378: countries, loose forms and the choice among several guide channels

    /** Guide ID countries with one clear language (for [conflicts]). Countries with several languages (ch, be, ca, qa …) are left out. */
    private val COUNTRY_LANG = mapOf(
        "de" to "de", "at" to "de", "uk" to "en", "gb" to "en", "us" to "en", "ie" to "en", "au" to "en", "nz" to "en",
        "fr" to "fr", "es" to "es", "mx" to "es", "ar" to "es", "co" to "es", "cl" to "es", "pe" to "es", "it" to "it",
        "nl" to "nl", "pl" to "pl", "pt" to "pt", "br" to "pt", "tr" to "tr", "ru" to "ru", "jp" to "ja", "kr" to "ko",
        "cn" to "zh", "tw" to "zh", "gr" to "el", "ro" to "ro", "hu" to "hu", "cz" to "cs", "sk" to "cs", "se" to "sv",
        "dk" to "da", "no" to "nb", "fi" to "fi", "il" to "he", "ua" to "uk", "bg" to "bg", "hr" to "yu", "rs" to "yu",
        "ba" to "yu", "si" to "yu", "mk" to "yu", "al" to "sq", "ir" to "fa", "pk" to "ur", "vn" to "vi", "th" to "th",
        "ph" to "tl", "sa" to "ar", "ae" to "ar", "eg" to "ar"
    )

    /** Country codes of a channel's tag → guide ID country ("UK" → "uk", "GER" → "de"). Language-only codes (EN, AR, HIN …) are not here. */
    private val TAG_COUNTRY = mapOf(
        "DE" to "de", "GER" to "de", "DEU" to "de", "AT" to "at", "CH" to "ch", "UK" to "uk", "GB" to "uk", "US" to "us",
        "USA" to "us", "TR" to "tr", "TUR" to "tr", "FR" to "fr", "FRA" to "fr", "ES" to "es", "ESP" to "es", "MX" to "mx",
        "IT" to "it", "ITA" to "it", "NL" to "nl", "NED" to "nl", "PL" to "pl", "POL" to "pl", "PT" to "pt", "POR" to "pt",
        "BR" to "br", "RU" to "ru", "RUS" to "ru", "JP" to "jp", "KR" to "kr", "CN" to "cn", "GR" to "gr", "RO" to "ro",
        "HU" to "hu", "CZ" to "cz", "SK" to "sk", "DK" to "dk", "FI" to "fi", "IL" to "il", "UA" to "ua", "BG" to "bg",
        "HR" to "hr", "RS" to "rs", "BA" to "ba", "SI" to "si", "MK" to "mk", "SWE" to "se", "NOR" to "no", "PK" to "pk",
        "VN" to "vn", "TH" to "th", "PH" to "ph", "IR" to "ir"
    )

    /** Main country of a language, preferred among several fitting guide channels ("en" → ".uk" before ".us" and ".ie"). */
    private val MAIN_COUNTRY = mapOf(
        "en" to "uk", "he" to "il", "uk" to "ua", "ja" to "jp", "ko" to "kr", "zh" to "cn", "el" to "gr", "cs" to "cz",
        "sv" to "se", "da" to "dk", "nb" to "no", "fa" to "ir", "ur" to "pk", "vi" to "vn", "sq" to "al", "tl" to "ph"
    )

    private fun sameCountry(a: String?, b: String?): Boolean =
        a != null && b != null && (a == b || (a == "uk" && b == "gb") || (a == "gb" && b == "uk"))

    /** A guide channel of a country that speaks another language than the channel: never taken. */
    internal fun conflicts(country: String?, lang: String?): Boolean {
        if (country == null || lang == null) return false
        val cl = COUNTRY_LANG[country] ?: return false
        return cl != lang && !countryFits(country, lang)
    }

    // A tag at the start with any separator ("DE • ", "DE ➾ ", "DE » ") or a bare one ("DE DAZN 1"), checked against the codes
    private val LEAD_ANY = Regex("""^\W*([A-Za-z]{2,4})(?:\s*[^\p{L}\p{N}\s+]+\s*|\s+)(?=\S)""")
    private val TAG_FIRST = Regex("""^\W*([A-Za-z]{2,4})\b""")
    private val TAG_LAST = Regex("""\b([A-Za-z]{2,4})\W*$""")
    private val TOKENS = Regex("""[^\p{L}\p{N}]+""")
    // Technical words of the loose form (the strict [TECH] words and more)
    private val LOOSE_TECH = setOf(
        "uhd", "fhd", "hd", "sd", "hevc", "h264", "h265", "1080", "1080p", "1080i", "720", "720p", "2160p", "50fps", "60fps",
        "25fps", "30fps", "fps", "50p", "60p", "hdr", "raw", "backup", "bkp", "vip", "multi", "hq", "lq"
    )
    private val ID_QUALITY_END = Regex("""(?:uhd|fhd|hd|sd|hevc|raw)$""")

    /** Lead tag code of [name] when it is a known language or country code ("DE • DAZN" → "DE"), else null. */
    private fun leadCode(name: String): String? {
        val m = LEAD_ANY.find(name) ?: return null
        val code = m.groupValues[1]
        // a bare tag (only spaces after it) counts only in upper case: "DE DAZN 1" yes, "De Kampioenen" no
        val bare = m.value.substring(m.value.indexOf(code) + code.length).isBlank()
        if (bare && code != code.uppercase()) return null
        return if (LangTagLogic.detect(code) != null || code.uppercase() in TAG_COUNTRY) code else null
    }

    /**
     * T-378: looser comparison form, used only when the strict form finds nothing that fits: any tag at the start (also
     * "DE • ", "DE DAZN 1"), language and country codes at the end ("DAZN 1 DE"), language and country words anywhere
     * ("Eurosport 1 Deutschland", "beIN Sports 1 Turk"), more technical words ("50FPS", "BACKUP", "HEVC"), leading zeros in
     * numbers ("Sky Sport 01"); "+" is read as "plus" ("Sport1+" = guide ID "Sport1Plus").
     * [ends] = how many codes at the end are cut (0 for the guide's display names: "Sky Sports USA" is not "Sky Sports"; the
     * guide ID already carries the country). [words] = language and country words stay ("Real Madrid TV English" is another
     * channel than "Real Madrid TV"): the index holds both forms and a channel tries the closer forms first.
     */
    fun looseName(name: String?, ends: Int = 2, words: Boolean = false): String {
        if (name.isNullOrBlank()) return ""
        var t = name.trim()
        LEAD.find(t)?.let { m -> if (LangTagLogic.detect(m.value) != null && m.range.last + 1 < t.length) t = t.substring(m.range.last + 1) }
        if (leadCode(t) != null) LEAD_ANY.find(t)?.let { m -> t = t.substring(m.range.last + 1) }
        t = java.text.Normalizer.normalize(foldDecorative(t).lowercase(), java.text.Normalizer.Form.NFD).replace(MARKS, "")
            .replace("&", " and ").replace("ß", "ss").replace("+", " plus ")
        val w = t.split(TOKENS).filter { it.isNotEmpty() && it !in LOOSE_TECH }.toMutableList()
        // codes at the end ("dazn 1 de", "sky sport 1 hd de"), at most two, never the whole name
        repeat(ends) { if (w.size > 1 && LangTagLogic.detect(w.last()) != null && w.last().length in 2..4) w.removeAt(w.size - 1) }
        // language and country words anywhere ("eurosport 1 deutschland"), never the whole name
        if (!words && w.size > 1) w.filter { !LangTagLogic.isLangWord(it) }.let { if (it.isNotEmpty()) { w.clear(); w.addAll(it) } }
        return w.joinToString("") { dropZeros(it) }
    }

    /** "01" → "1", "007" → "7"; other words unchanged. */
    private fun dropZeros(word: String): String =
        if (word.length > 1 && word[0] == '0' && word.all { it.isDigit() }) word.trimStart('0').ifEmpty { "0" } else word

    /** T-378: looser form of a tvg-id or guide ID: [normId] with leading zeros removed and quality endings cut ("SkySport1HD.de" → "skysport1"). */
    fun looseId(id: String?): String {
        if (id.isNullOrBlank()) return ""
        val t = id.trim().lowercase()
        val cut = t.replace(ID_END, "").ifEmpty { t }.replace("+", "plus")
        var k = cut.split(TOKENS).filter { it.isNotEmpty() }.joinToString("") { dropZeros(it) }
        while (true) {
            val m = ID_QUALITY_END.find(k) ?: break
            if (m.range.first < 2) break
            k = k.substring(0, m.range.first)
        }
        return k
    }

    /** T-378: guide ID country named by a channel: tvg-id ending, then a tag at the start or end of the name ("UK: …" → "uk"). */
    internal fun countryHint(name: String, tvgId: String?): String? {
        tvgId?.let { idCountry(it) }?.takeIf { it in COUNTRY_LANG || it == "ch" }?.let { return it }
        val first = TAG_FIRST.find(name)?.groupValues?.get(1)?.uppercase()
        if (first != null && leadCode(name) != null) TAG_COUNTRY[first]?.let { return it }
        // a tag at the end: "(DE)", "| UK", or a bare upper case code ("DAZN 1 DE")
        val last = TAG_LAST.find(name.trimEnd())?.groupValues?.get(1)
        if (last != null && last == last.uppercase() && name.trim().length > last.length + 1) TAG_COUNTRY[last.uppercase()]?.let { return it }
        return null
    }

    /** What the choice among several guide channels knows about a channel. */
    private class Fit(val hint: String?, val lang: String?) {
        /** The guide channel is of exactly the channel's country (its tag, else the main country of its language). */
        fun exact(id: String): Boolean {
            val c = idCountry(id) ?: return false
            return if (hint != null) sameCountry(c, hint) else lang != null && sameCountry(c, MAIN_COUNTRY[lang] ?: lang)
        }
        fun ok(id: String): Boolean {
            val c = idCountry(id) ?: return true
            if (hint == null && lang == null) return true
            return sameCountry(c, hint) || (lang != null && countryFits(c, lang))
        }
    }

    /** Variants of one guide channel ("dazn1.de@hd", "dazn1.de@sd") count as one: the one without a variant, else the first. */
    private fun collapse(cands: Collection<String>): List<String> {
        if (cands.size < 2) return cands.toList()
        val byBase = LinkedHashMap<String, String>()
        for (c in cands.sorted()) {
            val base = c.substringBefore('@')
            val old = byBase[base]
            if (old == null || (old.contains('@') && !c.contains('@'))) byBase[base] = c
        }
        return byBase.values.toList()
    }

    /**
     * One guide channel out of [cands] for a channel, or null when none fits or several fit equally. [keepOnly] = a single
     * candidate is taken whatever its country (as before T-378): international channels carry the broadcaster's country
     * ("Euronews German" = "euronewsgerman.fr"). [key] = the form that found the candidates: among several of the right
     * country the one whose guide ID has this form wins ("tlc.us" before "tlcbalkan.us", whose display name is "TLC" too).
     */
    private fun choose(cands: Set<String>?, f: Fit, key: String, keepOnly: Boolean = false): String? {
        if (cands.isNullOrEmpty()) return null
        val all = collapse(cands)
        if (keepOnly && all.size == 1) return all[0]
        val c = all.filter { !conflicts(idCountry(it), f.lang) }
        if (c.size <= 1) return c.firstOrNull()
        // the first rule that leaves any candidate decides: one of them, or none (never a channel of a less fitting country)
        val rules = ArrayList<(String) -> Boolean>(3)
        f.hint?.let { h -> rules.add { sameCountry(idCountry(it), h) } }
        f.lang?.let { l -> val main = MAIN_COUNTRY[l] ?: l; rules.add { sameCountry(idCountry(it), main) }; rules.add { countryFits(idCountry(it), l) } }
        for (r in rules) {
            val hit = c.filter(r)
            if (hit.isEmpty()) continue
            return hit.singleOrNull() ?: hit.filter { looseId(it) == key || normId(it) == key }.singleOrNull()
        }
        return null
    }

    /** Most common language of the channels that have one (at least 60 % of them and 10 channels), else null. */
    internal fun mainLanguage(channels: List<Channel>): String? {
        val counts = HashMap<String, Int>()
        var known = 0
        for (ch in channels) { val l = knownLang(ch.lang) ?: continue; known++; counts[l] = (counts[l] ?: 0) + 1 }
        if (known < 10) return null
        val top = counts.maxByOrNull { it.value } ?: return null
        return if (top.value * 10 >= known * 6) top.key else null
    }

    private fun hasLangWord(name: String): Boolean = name.split(TOKENS).any { it.length > 3 && LangTagLogic.isLangWord(it) }

    private fun knownLang(l: String?): String? = l?.takeIf { it.isNotEmpty() && it != LangTagLogic.UNKNOWN && it != LangTagLogic.ADULT }

    /** A live channel of the playlist as far as matching needs it. */
    class Channel(val id: String, val name: String, val tvgId: String?, val lang: String?)

    /**
     * Result: [redirect] = tvg-id (lower case) that is not in the guide → guide ID to use for it;
     * [byItem] = channel ID without tvg-id → guide ID. Guide IDs in lower case.
     * T-378: [weak] = keys of both maps found only by the loose form or the playlist's main language; a later guide file may
     * replace them with a strict match ([merge]).
     */
    class Result(val redirect: Map<String, String>, val byItem: Map<String, String>, val weak: Set<String> = emptySet()) {
        val targets: Set<String> get() = redirect.values.toSet() + byItem.values
    }

    /**
     * [guide] = guide ID → display names, as read from the `<channel>` elements of one XMLTV file.
     * [done] = tvg-ids (lower case) and channel IDs already resolved by an earlier guide file: left alone.
     */
    fun match(channels: List<Channel>, guide: Map<String, List<String>>, done: Set<String> = emptySet()): Result {
        if (guide.isEmpty()) return Result(emptyMap(), emptyMap())
        // T-315 (PR #376): exact IDs need no index; the fallback indexes are built only when a channel needs them
        val ids = guide.keys.mapTo(HashSet(guide.size * 2)) { it.lowercase() }
        val byNormId = lazy(LazyThreadSafetyMode.NONE) {
            val index = HashMap<String, MutableSet<String>>()
            for (id in ids) normId(id).takeIf { it.isNotEmpty() }?.let { index.getOrPut(it) { HashSet() }.add(id) }
            index
        }
        val byName = lazy(LazyThreadSafetyMode.NONE) {
            val index = HashMap<String, MutableSet<String>>()
            for ((g, names) in guide) {
                val gl = g.lowercase()
                for (n in names) normName(n).takeIf { it.isNotEmpty() }?.let { index.getOrPut(it) { HashSet() }.add(gl) }
            }
            index
        }
        // T-378: loose forms of the display names and of the guide IDs themselves, in one index (all three are passed on as
        // Lazy, so an index is built only when a channel reaches it)
        val byLoose = lazy(LazyThreadSafetyMode.NONE) {
            val index = LooseIndex(guide.size * 3)
            for ((g, names) in guide) {
                val gl = g.lowercase()
                looseId(gl).takeIf { it.length >= 2 && it.any { c -> c.isLetter() } }?.let { index.add(it, gl) }
                for (n in names) {
                    val full = looseName(n, ends = 0, words = true)
                    if (full.isNotEmpty()) index.add(full, gl)
                    looseName(n, ends = 0).takeIf { it.isNotEmpty() && it != full }?.let { index.add(it, gl) }
                }
            }
            index
        }
        val mainLang by lazy(LazyThreadSafetyMode.NONE) { mainLanguage(channels) }
        val redirect = HashMap<String, String>()
        val byItem = HashMap<String, String>()
        val weak = HashSet<String>()
        for (ch in channels) {
            val tid = ch.tvgId?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            val key = tid ?: ch.id
            if (tid != null && (tid in ids || tid in redirect)) continue
            if (key in done) continue
            val hit = find(ch, tid, byNormId, byName, byLoose) { mainLang } ?: continue
            if (tid != null) redirect[tid] = hit.first else byItem[ch.id] = hit.first
            if (hit.second) weak.add(key)
        }
        return Result(redirect, byItem, weak)
    }

    /**
     * T-378: the guide channel of one channel and whether it is weak. Strict forms first (as before T-378); their hit is
     * kept when it is of the channel's own country, or fits and no loose hit of the own country exists. Otherwise the loose
     * forms, whose hit must fit; then the strict hit that does not fit (as before); last, for a channel without any
     * language, the choice by the playlist's main language.
     */
    private fun find(
        ch: Channel, tid: String?, normIds: Lazy<Map<String, Set<String>>>, names: Lazy<Map<String, Set<String>>>, looseIdx: Lazy<LooseIndex>,
        mainLang: () -> String?
    ): Pair<String, Boolean>? {
        val byNormId by normIds
        val byName by names
        val byLoose by looseIdx
        val hint = countryHint(ch.name, tid)
        // a channel without a language but with a country tag speaks that country's language ("UK: …" → English)
        val fit = Fit(hint, knownLang(ch.lang) ?: hint?.let { COUNTRY_LANG[it] })
        val name = normName(ch.name)
        // a single strict candidate of a foreign country is dropped only when the channel has a country tag ("UK: Sky Sports"
        // never gets "skysports.kr") and its name names no language or country itself ("DE: Euronews German" keeps ".fr")
        val keep = hint == null || hasLangWord(ch.name)
        val strict = (if (tid != null) choose(byNormId[normId(tid)], fit, normId(tid), keep) ?: choose(byName[normName(tid)], fit, normName(tid), keep) else null)
            ?: choose(byName[name], fit, name, keep)
        // own country, or nothing known about the channel (no loose hit could fit better): the strict hit stays
        if (strict != null && (fit.exact(strict) || (fit.hint == null && fit.lang == null))) return strict to false
        // the loose forms from the closest to the loosest: with language words and end codes, without the codes, without both
        val loose = (if (tid != null) looseIn(byLoose, looseId(tid), fit) ?: looseIn(byLoose, looseName(tid, ends = 0, words = true), fit) else null)
            ?: looseIn(byLoose, looseName(ch.name, ends = 0, words = true), fit) ?: looseIn(byLoose, looseName(ch.name, ends = 1, words = true), fit)
            ?: looseIn(byLoose, looseName(ch.name, words = true), fit) ?: looseIn(byLoose, looseName(ch.name), fit)
        // a neighbour country's channel ("servustv.at" for a German channel) gives way to one of the channel's own country
        // that only the loose form finds ("ServusTV Deutschland")
        if (strict != null && fit.ok(strict) && !(loose != null && loose != strict && fit.exact(loose))) return strict to false
        if (loose != null && fit.ok(loose)) return loose to true
        // a strict hit that does not fit is kept as before T-378; a loose one is never taken without a fitting country
        if (strict != null) return strict to false
        // no language at all and several guide channels: the playlist's main language decides
        if (fit.lang != null || fit.hint != null) return null
        val ml = mainLang() ?: return null
        val byLang = Fit(null, ml)
        val s2 = (if (tid != null) choose(byNormId[normId(tid)], byLang, normId(tid)) else null) ?: choose(byName[name], byLang, name)
            ?: looseIn(byLoose, looseName(ch.name), byLang)
        return s2?.takeIf { byLang.ok(it) }?.let { it to true }
    }

    /** A loose hit for [key] that fits the channel (the loose forms never take a channel of another country). */
    private fun looseIn(byLoose: LooseIndex, key: String, fit: Fit): String? =
        if (key.isEmpty()) null else choose(byLoose[key], fit, key)?.takeIf { fit.ok(it) }

    /**
     * T-378: loose form → guide IDs, compact: most forms name one guide channel, so a form holds the ID itself and only a
     * shared form a set (a large guide has tens of thousands of channels; this runs on weak TV sticks too).
     */
    private class LooseIndex(capacity: Int) {
        private val map = HashMap<String, Any>(capacity)
        fun add(key: String, id: String) {
            when (val old = map[key]) {
                null -> map[key] = id
                is String -> if (old != id) map[key] = hashSetOf(old, id)
                else -> @Suppress("UNCHECKED_CAST") (old as MutableSet<String>).add(id)
            }
        }
        @Suppress("UNCHECKED_CAST")
        operator fun get(key: String): Set<String>? = when (val v = map[key]) { null -> null; is String -> setOf(v); else -> v as Set<String> }
    }

    /**
     * T-378: adds the result of one guide file to the maps of the earlier files. A key matched strictly stays; a weak key
     * ([Result.weak]) is replaced by a strict match of a later file. [weak] is kept up to date.
     */
    fun merge(m: Result, red: MutableMap<String, String>, bi: MutableMap<String, String>, weak: MutableSet<String>) {
        for ((k, v) in m.redirect) if (k !in red || (k in weak && k !in m.weak)) { red[k] = v; if (k in m.weak) weak.add(k) else weak.remove(k) }
        for ((k, v) in m.byItem) if (k !in bi || (k in weak && k !in m.weak)) { bi[k] = v; if (k in m.weak) weak.add(k) else weak.remove(k) }
    }

    /** T-378: keys an earlier guide file has already matched for good (strictly): a later file leaves them alone. */
    fun settled(red: Map<String, String>, bi: Map<String, String>, weak: Set<String>): Set<String> =
        if (weak.isEmpty()) red.keys + bi.keys else (red.keys + bi.keys).filterTo(HashSet()) { it !in weak }

    /**
     * T-378: lines for Settings > Diagnostics about the sports channels without a program (the Sports Hub reads only the
     * guide): a count, then the names (quality variants of one channel once, each line within the log's 160 characters,
     * at most [maxLines] lines of names). Empty when every sports channel has a program. Names only, never an address.
     */
    fun missingNotes(all: List<String>, missing: List<String>, maxLines: Int = 4): List<String> {
        fun distinct(l: List<String>) = l.distinctBy { normName(it).ifEmpty { it.trim().lowercase() } }
        val miss = distinct(missing).map { n -> n.trim().let { if (it.length > 40) it.take(39) + "…" else it } }
        if (miss.isEmpty()) return emptyList()
        // names packed into lines of at most 150 characters (room for "+N more" in a 160-character log line)
        val head = "Guide, no program: "
        val lines = ArrayList<MutableList<String>>()
        for (n in miss) {
            val cur = lines.lastOrNull()
            if (cur != null && head.length + cur.sumOf { it.length + 3 } + n.length <= 150) cur.add(n) else lines.add(arrayListOf(n))
        }
        val kept = lines.take(maxLines)
        val rest = miss.size - kept.sumOf { it.size }
        val out = arrayListOf("Guide: ${miss.size} of ${distinct(all).size} sports channels have no program (Sports Hub)")
        kept.forEachIndexed { i, l -> out.add(head + l.joinToString(" · ") + if (i == kept.size - 1 && rest > 0) " · +$rest more" else "") }
        return out
    }
}
