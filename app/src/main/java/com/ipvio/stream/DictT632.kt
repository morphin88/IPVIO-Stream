package com.ipvio.stream

// T-632: the Live TV category with the channels the provider added.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT632. Called once at app start (see Lang.kt). */
fun loadT632Texts() {
    I18nCore.load(DictT632)
}

val DictT632 = """
Neu dabei¦New¦Yeni¦Novo¦Novo¦Novo¦Nuevos¦Nouveautés¦Novità¦Nieuw¦الجديدة¦Nowe¦新增¦Novos¦חדשים¦Нові
"""
