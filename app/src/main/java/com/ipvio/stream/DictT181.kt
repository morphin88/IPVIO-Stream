package com.ipvio.stream

// T-181 (issue #284): the two labels of the playback options button on the movie and series detail page. Format as in DictUi: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it.
// Written by the assistant; not yet checked by native speakers (queue D3 / maintainer review).

/** Registers the rows of T-181 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT181Texts() {
    I18nCore.load(DictT181)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT181Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT181Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT181Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT181Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT181Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT181He)
}

val DictT181 = """
Wiedergabe-Optionen¦Playback options¦Oynatma seçenekleri¦Opcije reprodukcije¦Opcije reprodukcije¦Opcije reprodukcije¦Opciones de reproducción¦Options de lecture¦Opzioni di riproduzione
Optionen ausblenden¦Hide options¦Seçenekleri gizle¦Sakrij opcije¦Sakrij opcije¦Sakrij opcije¦Ocultar opciones¦Masquer les options¦Nascondi le opzioni
"""

val DictT181Nl = """
Wiedergabe-Optionen¦Weergaveopties
Optionen ausblenden¦Opties verbergen
"""

val DictT181Ar = """
Wiedergabe-Optionen¦خيارات التشغيل
Optionen ausblenden¦إخفاء الخيارات
"""

val DictT181Pl = """
Wiedergabe-Optionen¦Opcje odtwarzania
Optionen ausblenden¦Ukryj opcje
"""

val DictT181Zh = """
Wiedergabe-Optionen¦播放选项
Optionen ausblenden¦隐藏选项
"""

val DictT181Pt = """
Wiedergabe-Optionen¦Opções de reprodução
Optionen ausblenden¦Ocultar opções
"""

val DictT181He = """
Wiedergabe-Optionen¦אפשרויות ניגון
Optionen ausblenden¦הסתר אפשרויות
"""
