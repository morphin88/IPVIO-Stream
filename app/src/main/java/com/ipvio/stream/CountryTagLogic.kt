package com.ipvio.stream

/**
 * T-392: the country of a category, read from its name (docs/redesign/FUNCTIONAL_PROPOSALS.md section 4). No Android, testable on the JVM.
 * No source of the app has a country field, so this is a reading of names and may be wrong: a name that is not clear stays "without a country",
 * and the content choice shows the categories of every row. [LangTagLogic] (languages) is not changed; it fills in where only a language is known.
 */
object CountryTagLogic {
    /** Key of the row "no country found". */
    const val NONE = ""
    /** Prefix of a language area ("*ar": Arabic, not one country) and of a collection of countries ("#EU"). */
    const val AREA = '*'
    const val COLLECTION = '#'

    /** Rows that belong together under "German-speaking". */
    val GERMAN = listOf("DE", "AT", "CH", "*de")

    /** One row of the choice: its key (ISO country code, "*xx", "#XX" or [NONE]), the categories in list order and their entries (0 = not known yet). */
    data class Row(val key: String, val names: List<String>, val entries: Int)

    private class Country(val code: String, val tags: List<String>, val langs: Set<String>, val words: List<String>)

    // code | tags (with a separator behind them) | languages | words, without accents
    private val COUNTRIES = """
DE|DE,GER,DEU|de|germany,deutschland,allemagne,almanya
AT|AT,AUT|de|austria,osterreich
CH|CH,SUI|de,fr,it|switzerland,schweiz,suisse
UK|UK,GB,GBR|en|united kingdom,england,britain
US|US,USA|en|united states
CA|CA,CAN|en,fr|canada
IE|IE,IRL|en|ireland
AU|AU,AUS|en|australia
NZ|NZ|en|new zealand
TR|TR,TUR|tr|turkey,turkiye,turkei
FR|FR,FRA|fr|france,frankreich
BE|BE,BEL|nl,fr|belgium,belgie,belgique
NL|NL,NED|nl|netherlands,nederland,holland
LU|LUX|fr,de|luxembourg
ES|ES,ESP|es|spain,espana
PT|PT,POR|pt|portugal
BR|BR,BRA|pt|brazil,brasil
MX|MX,MEX|es|mexico
AR|ARG|es|argentina
CL|CHL|es|chile
CO|COL|es|colombia
PE||es|peru
IT|IT,ITA|it|italy,italia,italien
PL|PL,POL|pl|poland,polska,polen
CZ|CZ,CZE|cs|czech,cesko
SK|SK,SVK|cs|slovakia,slovensko
HU|HU,HUN|hu|hungary,magyarorszag
RO|RO,ROU,ROM|ro|romania
BG|BG,BGR,BUL|bg|bulgaria
GR|GR,GRE,GRC|el|greece,griechenland
AL|AL,ALB|sq|albania,shqiperia
XK|XK,KOS|sq|kosovo
HR|HR,CRO,HRV|yu|croatia,hrvatska
RS|RS,SRB|yu|serbia,srbija
BA|BA,BIH|yu|bosnia,bosna
SI|SI,SLO,SVN|yu|slovenia,slovenija
MK|MK,MKD|yu|macedonia,makedonija
ME|ME,MNE|yu|montenegro
SE|SE,SWE|sv|sweden,sverige,schweden
NO|NO,NOR|nb|norway,norge,norwegen
DK|DK,DNK|da|denmark,danmark
FI|FI,FIN|fi|finland,suomi
RU|RU,RUS|ru|russia
UA|UA,UKR|uk|ukraine
IL|IL,ISR|he|israel
IR|IR,IRN|fa|iran
AF|AFG|fa|afghanistan
PK|PK,PAK|ur|pakistan
IN|IN,IND|hi,ta,te,kn,gu,mr,pa|india
JP|JP,JPN|ja|japan
KR|KR,KOR|ko|korea
CN|CN,CHN|zh|china
VN|VN,VNM|vi|vietnam
TH|TH,THA|th|thailand
PH|PH,PHL|tl|philippines
MY|MY,MYS||malaysia
EG|EGY|ar|egypt
MA|MAR|ar,fr|morocco,maroc
DZ|DZ,DZA|ar,fr|algeria,algerie
TN|TN,TUN|ar,fr|tunisia,tunisie
SA|KSA|ar|saudi arabia
AE|UAE|ar|emirates
LB|LBN|ar|lebanon
SY|SYR|ar|syria
IQ|IRQ|ar|iraq
""".lineSequence().filter { it.isNotBlank() }.map { l ->
        val p = l.split('|')
        Country(p[0], p[1].split(',').filter { it.isNotEmpty() }, p[2].split(',').filter { it.isNotEmpty() }.toSet(), p[3].split(','))
    }.toList()

    private val BY_TAG = HashMap<String, Country>().apply { COUNTRIES.forEach { c -> c.tags.forEach { put(it, c) } } }
    private val BY_CODE = COUNTRIES.associateBy { it.code }
    private val BY_WORD = COUNTRIES.flatMap { c -> c.words.map { it to c } }

    /** Tags that are also words ("IT", "US", "NO", "BE" ...): only with a clear separator (bar, colon, bracket), never with a bare hyphen. */
    private val WORDLIKE = setOf("IT", "US", "IN", "AL", "NO", "CA", "SE", "BE", "MY", "AT", "ME", "SI", "FIN", "CAN", "KOS", "COL")

    private val COLLECTIONS = mapOf("EU" to "#EU", "EUROPE" to "#EU", "EUROPA" to "#EU", "NORDIC" to "#NORDIC", "NORDICS" to "#NORDIC",
        "SCANDINAVIA" to "#NORDIC", "SKANDINAVIEN" to "#NORDIC", "LAT" to "#LATAM", "LATAM" to "#LATAM", "LATINO" to "#LATAM")
    private val COLLECTION_LANGS = mapOf("#EU" to emptySet(), "#NORDIC" to setOf("sv", "da", "nb", "fi"), "#LATAM" to setOf("es", "pt"))

    private val PART = Regex("""^[\s|\[(]*([\p{L}0-9/]{2,12})\s*([|:\])]|[-–](?=\s))""")
    private val END = Regex("""[\[(|]\s*(\p{L}{2,3})\s*[\])]?\s*$""")

    /** Row of a category [name]. [lang] is the language the parser found ([ContentChoiceLogic.Category.lang]); it decides when no country is named. */
    fun keyOf(name: String, lang: String): String {
        if (lang == LangTagLogic.ADULT) return AREA + lang   // adult categories stay together, whatever the country
        var rest = name
        var collection: String? = null
        // The first two parts: "DE | Films", "EU | PL | Sport", "4K | DE | Films"
        repeat(2) {
            val m = PART.find(rest) ?: return@repeat
            val tag = m.groupValues[1].uppercase()
            val strong = m.groupValues[2].let { it != "-" && it != "–" }
            BY_TAG[tag]?.let { c -> if (strong || tag !in WORDLIKE) return c.code }
            if (collection == null) collection = COLLECTIONS[tag]
            rest = rest.substring(m.range.last + 1)
        }
        END.find(name)?.let { m -> BY_TAG[m.groupValues[1].uppercase()]?.let { return it.code } }
        // "DE Kino": a tag in capitals without a separator, only when it is no word
        name.trim().substringBefore(' ').let { w -> if (w.length in 2..3 && w == w.uppercase() && w !in WORDLIKE) BY_TAG[w]?.let { return it.code } }
        val plain = " " + ContentChoiceLogic.searchKey(name).split(NO_WORD).filter { it.isNotEmpty() }.joinToString(" ") + " "
        BY_WORD.filter { (w, _) -> plain.contains(" $w ") }.minByOrNull { (w, _) -> plain.indexOf(" $w ") }?.let { return it.second.code }
        collection?.let { return it }
        return if (lang == LangTagLogic.UNKNOWN || lang.isEmpty()) NONE else AREA + lang
    }

    /**
     * T-535: ISO code of the country a channel [title] names in a tag ("US: ESPN", "|UK| Sky", "ESPN (CA)"), or null. Only tags,
     * never words inside the name ("Canada's Best" is no country tag).
     */
    fun ofTitle(title: String): String? {
        PART.find(title)?.let { m ->
            val tag = m.groupValues[1].uppercase()
            val strong = m.groupValues[2].let { it != "-" && it != "–" }
            BY_TAG[tag]?.let { c -> if (strong || tag !in WORDLIKE) return c.code }
        }
        return END.find(title)?.let { m -> BY_TAG[m.groupValues[1].uppercase()]?.code }
    }

    private val NO_WORD = Regex("""[^\p{L}0-9]+""")

    /** Languages of a row; empty when they are not known (no country, "Europe"). */
    fun langs(key: String): Set<String> = when {
        key.isEmpty() -> emptySet()
        key[0] == AREA -> setOf(key.substring(1))
        key[0] == COLLECTION -> COLLECTION_LANGS[key].orEmpty()
        else -> BY_CODE[key]?.langs.orEmpty()
    }

    /** ISO code for the name of the country in the language of the app, or null for a row that is no country. */
    fun iso(key: String): String? = if (key.isEmpty() || key[0] == AREA || key[0] == COLLECTION) null else if (key == "UK") "GB" else key

    /** The rows of a list: "no country" first, then the languages of the user, then the largest. */
    fun rows(cats: List<ContentChoiceLogic.Category>, appLang: String): List<Row> {
        val wanted = wanted(appLang)
        return cats.groupBy { keyOf(it.name, it.lang) }.map { (k, c) -> Row(k, c.map { it.name }, c.sumOf { it.count }) }
            .sortedWith(compareBy<Row>({ it.key != NONE }, { langs(it.key).none { l -> l in wanted } }, { -it.entries }, { -it.names.size }, { it.key }))
    }

    /**
     * The categories left out at the start: rows whose languages are known and are neither the language of the device nor English. A row without
     * a known language stays in, and when no row fits at all, everything stays in: nothing disappears without a reason the user can see.
     */
    fun startExcluded(rows: List<Row>, appLang: String): Set<String> {
        val wanted = wanted(appLang)
        fun fits(r: Row) = langs(r.key).any { it in wanted }
        if (rows.none { fits(it) }) return emptySet()
        return rows.filter { langs(it.key).isNotEmpty() && !fits(it) }.flatMapTo(HashSet()) { it.names }
    }

    private fun wanted(appLang: String): Set<String> = setOf("en", when (appLang) { "hr", "bs", "sr", "sl", "mk" -> "yu"; "sk" -> "cs"; "no", "nn" -> "nb"; "iw" -> "he"; else -> appLang })

    /** State of the categories [names] for the check mark of a row. */
    fun state(names: List<String>, excluded: Set<String>): ContentChoiceLogic.State = ContentChoiceLogic.folderState(names) { it !in excluded }

    /** OK on a row: something is chosen = drop all of it, otherwise take all of it. */
    fun toggle(names: List<String>, excluded: Set<String>): Set<String> =
        ContentChoiceLogic.setKept(excluded, names, keep = state(names, excluded) == ContentChoiceLogic.State.NONE)

    /** Categories of the collective row "German-speaking", or empty when fewer than two of its rows are there. */
    fun germanNames(rows: List<Row>): List<String> = rows.filter { it.key in GERMAN }.let { r -> if (r.size < 2) emptyList() else r.flatMap { it.names } }
}
