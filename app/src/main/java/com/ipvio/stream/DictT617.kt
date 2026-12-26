package com.ipvio.stream

// T-617: the diagnostics line about working memory (RAM) has its own key, "Speicher" is the storage page. Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT617. Called once at app start (see Lang.kt). */
fun loadT617Texts() {
    I18nCore.load(DictT617)
}

val DictT617 = """
Arbeitsspeicher¦Memory¦Bellek¦Memorija¦Memorija¦Memorija¦Memoria¦Mémoire¦Memoria¦Geheugen¦الذاكرة¦Pamięć RAM¦内存¦Memória¦זיכרון¦Оперативна пам’ять
"""
