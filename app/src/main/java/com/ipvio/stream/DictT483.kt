package com.ipvio.stream

// T-483: label of a series in the search, apart from the streak of the sports tables.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT483. Called once at app start (see Lang.kt). */
fun loadT483Texts() {
    I18nCore.load(DictT483)
}

val DictT483 = """
TV-Serie¦Series¦Dizi¦Serija¦Serija¦Serija¦Serie¦Série¦Serie TV¦Serie¦مسلسل¦Serial¦剧集¦Série¦סדרה¦Серіал
"""
