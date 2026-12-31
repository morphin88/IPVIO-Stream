package com.ipvio.stream

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import java.util.Locale

/** UI language. "" in the settings = device language (not supported → English). */
object Lang {
    @Volatile private var loaded = false
    /** How long loading all dictionaries took (ms, 0 = not yet), for the start-up timing in Settings > Diagnostics. */
    @Volatile var loadMs = 0L
        private set

    /** Parsing time of the language in use, done in the background at the start (ms, 0 = not yet), see [prewarm]. */
    @Volatile var prewarmMs = 0L
        private set

    private fun ensureLoaded() {
        if (loaded) return
        // T-047: also called from the start-up thread of [prewarm]; the flag is set only when everything is registered
        synchronized(this) { if (!loaded) register() }
    }

    private fun register() {
        val t0 = android.os.SystemClock.elapsedRealtime()
        registerDictionaries()
        loadMs = android.os.SystemClock.elapsedRealtime() - t0
        loaded = true
    }

    /** Every dictionary the app has, without Android, so JVM tests see the same texts as the app (T-477). */
    internal fun registerDictionaries() {
        I18nCore.load(DictW, DictA, DictB, DictC, DictD, DictE, DictF, DictG, DictH, DictI, DictJ, DictK, DictL, DictM, DictN, DictO, DictP, DictEn1, DictEn2, DictEn3, DictEn4, DictPm, DictT051, DictT055, DictSport, DictT031, DictAudio, DictPhone, DictT070, DictT071, DictT078, DictT079, DictTrailer, DictT080, DictT081, DictT082, DictT083, DictT084, DictRel153, DictT106, DictT109, DictT160, DictLastMod, DictT153, DictT180, DictMdbList, DictT234, DictT275)
        // UI loop texts (DictUi.kt): settings search, home block, live row, sidebar, player and settings names
        loadUiTexts()
        loadT151Texts()
        loadT169Texts()
        loadT181Texts()
        loadT168Texts()
        loadT208Texts()
        loadT210Texts()
        loadT212Texts()
        loadT222Texts()
        loadT224eTexts()
        loadT224fTexts()
        loadT224gTexts()
        loadT224jTexts()
        loadT224kTexts()
        loadT224lTexts()
        loadT238Texts()
        loadT247Texts()   // T-247 (issue #284): rows for texts that showed German in the English UI
        loadT258Texts()   // T-258: end-time texts on the picture, control bar and settings
        loadT262Texts()   // T-262b: Sports Hub Overview texts
        loadT262fTexts()  // T-262f: Sports Hub Favorites and Channels texts
        loadT262gTexts()  // T-262g: Sports Hub Archive texts
        loadT262hTexts()  // T-262h: Sports Hub quick settings texts
        loadT363Texts()  // T-363: portal look-up note next to the search hit count
        loadT365Texts()  // T-365: progress of the portal's own search
        loadT385Texts()  // T-385: slow title index of a Stalker portal
        loadT321Texts()  // T-321a: Sports Hub Live tab texts
        loadT369Texts()  // T-369: category quick settings texts
        loadT361Texts()  // T-361: Watch Next switch
        loadT343Texts()  // T-343: Choose content texts (last, wins over the English-only rows of DictPhone)
        loadT382Texts()  // T-382: phone remote texts
        loadT506Texts()  // T-506: colour key player actions
        loadT532Texts()  // T-532: own fallback channels
        loadT612Texts()  // T-612: recordings that broke off
        loadT617Texts()  // T-617: working memory label (the storage page is called "Storage" again)
        loadT527aTexts()  // T-527a/b: rewind time and buffer place
        loadT527cTexts()  // T-527c: rewind bar of the live player
        loadT371Texts()  // T-371: content type switch texts
        loadT375Texts()  // T-375: quick menu hints of the Categories screen
        loadT376Texts()  // T-376: backup and restore flow texts
        loadT377Texts()  // T-377: guided Discover flow texts
        loadT379Texts()  // T-379b: honest 403 texts of the player
        loadT387Texts(); loadT388Texts(); loadT389Texts(); loadT390Texts(); loadT391Texts(); loadT392Texts(); loadT393Texts(); loadT394Texts(); loadT396Texts(); loadT397Texts(); loadT400Texts(); loadT402Texts(); loadT430Texts(); loadT403Texts()  // T-387: shared quick settings panel
        loadT405Texts()
        loadT404Texts(); loadT473Texts(); loadT476Texts(); loadT477Texts()
        loadT481Texts()  // T-481: help QR codes and Settings > Help
        loadT483Texts()  // T-483: series label of the search
        loadT492Texts()  // T-492: settings pages Downloads and Updates, deleting one API key
        loadT493Texts()  // T-493: autostart guide, Google Drive note
        loadT490Texts()  // T-490: channel window of the Sports Hub
        loadT497Texts()  // T-497: complete ready-made designs
        loadT502Texts()  // T-502: phone as keyboard for input fields on the TV
        loadT489Texts()  // T-489: ways out when the player is stuck for good
        loadT624Texts()  // T-624: notification while a recording is copied to Google Drive
        loadT534Texts()  // T-534: kept places under one minute
        loadT533Texts()  // T-533: original language first
        loadT633Texts()  // T-633: start page without channels, language list
        loadT637Texts()  // T-637: title sort per category
        loadT648Texts()  // T-648: waiting page of the phone
        loadT649Texts()  // T-649: filters of the channel search
        loadT652Texts()  // T-652: hide prefixes before titles
        loadT656Texts()  // T-656: settings tabs, trailer hint
        loadT668Texts()  // T-668: password of a backup with playlists
        loadT690Texts()  // T-690: further areas of the live sync
        loadT688Texts()  // T-688: Kids profile
        loadT684Texts()  // T-684: retry broken channels
        loadT674Texts()  // T-674: connection possibly used by another device
        loadT686Texts()  // T-686: preload the next episode
        loadT676Texts()  // T-676: last picture when changing channels
        loadT738Texts()  // T-738: empty serial number and device IDs of a portal
        loadT740Texts()  // T-740: app icon to choose from
        loadT731Texts()  // T-731: what the content choice hides
        loadT735Texts()  // T-735: VPN at the start
        loadT736Texts()  // T-736: VPN dropped or server silent
        loadT713Texts()  // T-713: automatic reminders, own servers, football field
        loadT714Texts()  // T-714: technical window by key, button position, colour designs
        loadT715Texts()  // T-715, T-716: keys of the TV remote, buttons in the live view
        loadT717Texts()  // T-717: layouts of the series page
        loadT727Texts()  // T-718, T-727, T-728: qualities of all categories, "Still watching?", guide time offset
        loadT722Texts()  // T-722, T-724: remote keys, "Recently watched" of the player
        loadT719Texts()  // T-719: larger read-ahead for movies
        loadT720Texts()  // T-720, T-721: incognito mode, profile pictures
        loadT712Texts()  // T-712: open channel data
        loadT711Texts()  // T-711: playing field
        loadT710Texts()  // T-710: network folder
        loadT709Texts()  // T-709: Jellyfin
        loadT707Texts()  // T-707: planned recordings
        loadT706Texts()  // T-706: picture-in-picture
        loadT705Texts()  // T-705: clean-up
        loadT704Texts()  // T-704: public guides
        loadT703Texts()  // T-703: channel logos
        loadT702Texts()  // T-702: time zone of the guide
        loadT701Texts()  // T-701: watchlist
        loadT700Texts()  // T-700: events in channel names
        loadT682Texts()  // T-682: card style of the Live TV channel cards
        loadT632Texts()  // T-632: new channels category
        loadT631Texts()  // T-631: hide the episode pictures of a series
        loadT630Texts()  // T-630: TV guide without data
        loadT628Texts()  // T-628: own identifier per playlist
        loadT362Texts()  // T-362: "Always show playback options" switch
        loadT276Texts()  // T-276d: smart categories
        loadT479Texts()  // T-479: settings search words for what came from dev
        loadT737Texts()  // T-737: VPN kill switch
        loadT647Texts()  // T-647: sports of the extra sources
        // 1.4.5: only registered here; I18nCore parses a language the first time it is used (German: never)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictNl1, DictNl2, DictNl3, DictNl4, DictNl5, DictNl6, DictEnNl, DictNlW, DictT051Nl, DictT055Nl, DictT070Nl, DictT071Nl, DictT078Nl, DictT079Nl, DictTrailerNl, DictT080Nl, DictT081Nl, DictT106Nl, DictT109Nl, DictLastModNl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictAr1, DictAr2, DictAr3, DictAr4, DictAr5, DictAr6, DictEnAr, DictT051Ar, DictT055Ar, DictT070Ar, DictT071Ar, DictT078Ar, DictT079Ar, DictTrailerAr, DictT080Ar, DictT081Ar, DictT106Ar, DictT109Ar, DictLastModAr)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictPlW, DictPl1, DictPl2, DictPl3, DictPl4, DictPl5, DictPl6, DictPl7, DictPl8, DictEnPl, DictT051Pl, DictT055Pl, DictPl9, DictT070Pl, DictT071Pl, DictT078Pl, DictT079Pl, DictTrailerPl, DictT080Pl, DictT081Pl, DictT106Pl, DictT109Pl, DictLastModPl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictZh, DictT070Zh, DictT106Zh, DictT109Zh, DictLastModZh)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictSportNl, DictT081Nl, DictNlAudio)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictSportAr, DictT081Ar)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictSportPl, DictT081Pl, DictPlAudio)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictSportZh)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictSportPt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictPt1, DictPt2, DictPt3, DictPt4, DictPt5, DictPt6, DictPt7, DictT070Pt, DictT106Pt, DictT109Pt, DictLastModPt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictHe1, DictHe2, DictHe3, DictHe4, DictHe5, DictHe6, DictHe7, DictHe8, DictHe9, DictT109He, DictLastModHe)
        // Ukrainian (uk) is the last language: translations, the rest falls back to English
        I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictUk1, DictUk2, DictUk3, DictUk4, DictUk5, DictUk6, DictUk7)
        // T-160: phone remote tabs and colour keys (DictT160.kt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT160Nl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT160Ar)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT160Pl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT160Zh)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT160Pt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT160He)
        // T-153 (own TV guide) columns for the other languages; T-151 columns are loaded by loadT151Texts()
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT153Nl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT153Ar)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT153Pl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT153Zh)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT153Pt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT153He)
        // T-180 (issue #204): installer could not be opened
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT180Nl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT180Ar)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT180Pl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT180Zh)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT180Pt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT180He)
        // T-211 (MDBList ratings, DictMdbList.kt) columns for the other languages
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictMdbListNl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictMdbListAr)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictMdbListPl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictMdbListZh)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictMdbListPt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictMdbListHe)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictMdbListUk)
        // T-234: Settings > Diagnostics "Screen" line with the density value (DictT234.kt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT234Nl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT234Ar)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT234Pl)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT234Zh)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT234Pt)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT234He)
        I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT234Uk)
        // T-275d: Settings > Discover and the explanations of a suggestion (DictT275.kt)
        for ((code, block) in listOf("nl" to DictT275Nl, "ar" to DictT275Ar, "pl" to DictT275Pl, "zh" to DictT275Zh, "pt" to DictT275Pt, "he" to DictT275He, "uk" to DictT275Uk))
            I18nCore.loadColumn(I18nCore.CODES.indexOf(code), block)
        // 1.5.3: real translations of the texts added after 1.5.2 (the T-082 to T-084 rows only repeated the English text)
        for ((code, block) in listOf("tr" to DictRel153Tr, "bs" to DictRel153Bs, "hr" to DictRel153Hr, "sr" to DictRel153Sr, "es" to DictRel153Es, "fr" to DictRel153Fr,
            "it" to DictRel153It, "nl" to DictRel153Nl, "ar" to DictRel153Ar, "pl" to DictRel153Pl, "zh" to DictRel153Zh, "pt" to DictRel153Pt))
            I18nCore.loadColumn(I18nCore.CODES.indexOf(code), block)
        // T-223: last, so these translations win over older columns for the same German key (applyColumns: later blocks win)
        loadT223Texts()
    }

    /**
     * T-047: parses the dictionary of the language in use on a background thread while the main thread builds the first screen.
     * Without it the first text of the first frame does this on the main thread (German needs nothing). Safe to call
     * early: [I18nCore] parses under a lock, so a text asked for meanwhile just waits for the same result.
     */
    fun prewarm() {
        val t0 = android.os.SystemClock.elapsedRealtime()
        val i = index
        if (i > 0) { I18nCore.prepare(i); prewarmMs = android.os.SystemClock.elapsedRealtime() - t0 }
    }

    /** Index in I18nCore.CODES. Reads the state so texts are redrawn on switching. */
    val index: Int
        get() {
            ensureLoaded()
            val c = General.lang
            return if (c.isBlank()) I18nCore.indexForSystem(Locale.getDefault().language) else I18nCore.CODES.indexOf(c).coerceAtLeast(0)
        }

    fun code(): String = I18nCore.CODES[index]

    fun locale(): Locale = when (code()) {
        "bs" -> Locale.Builder().setLanguage("bs").setRegion("BA").build()
        "hr" -> Locale.Builder().setLanguage("hr").setRegion("HR").build()
        "sr" -> Locale.Builder().setLanguage("sr").setScript("Latn").setRegion("RS").build()
        "zh" -> Locale.SIMPLIFIED_CHINESE
        "pt" -> Locale.Builder().setLanguage("pt").setRegion("BR").build()
        else -> Locale.forLanguageTag(code())
    }

    /** Language code for TMDB requests, e.g. "de-DE". */
    fun tmdb(): String = when (code()) {
        "en" -> "en-US"; "tr" -> "tr-TR"; "bs" -> "bs-BA"; "hr" -> "hr-HR"; "sr" -> "sr-RS"
        "es" -> "es-ES"; "fr" -> "fr-FR"; "it" -> "it-IT"; "nl" -> "nl-NL"; "ar" -> "ar-SA"; "pl" -> "pl-PL"; "zh" -> "zh-CN"; "pt" -> "pt-BR"; "he" -> "he-IL"; "uk" -> "uk-UA"; else -> "de-DE"
    }

    fun tr(s: String): String {
        val i = index
        return if (i == 0) s else I18nCore.translate(s, i)
    }
}

/**
 * Text for the whole app (replaces material3.Text, so the library is no longer needed):
 * translates UI texts into the chosen language and applies the chosen font.
 * [raw] = true for content (movie titles, channel names, descriptions, TV guide): these are never translated –
 * otherwise e.g. the series "Familie" would become "Family" in the English UI, and every new title would cost dictionary lookups.
 */
@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = TextStyle.Default,
    raw: Boolean = false
) {
    val merged = style.merge(
        TextStyle(
            color = onFocusInk(if (color != Color.Unspecified) color else if (style.color != Color.Unspecified) style.color else Color.Black),
            fontSize = fontSize, fontWeight = fontWeight, fontStyle = fontStyle,
            fontFamily = fontFamily ?: (if (style.fontFamily == null) General.fontFamily() else null),
            letterSpacing = letterSpacing, textDecoration = textDecoration,
            textAlign = textAlign ?: TextAlign.Unspecified, lineHeight = lineHeight
        )
    )
    BasicText(
        text = if (raw) text else Lang.tr(text), modifier = modifier, style = merged,
        onTextLayout = onTextLayout, overflow = overflow, softWrap = softWrap, maxLines = maxLines, minLines = minLines
    )
}
