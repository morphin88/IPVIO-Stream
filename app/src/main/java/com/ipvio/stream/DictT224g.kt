package com.ipvio.stream

// T-224g: touch wording of the episode hint on the detail page ("touch and hold" instead of "hold OK"). Format as in DictT224f:
// de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in their own blocks (German key ¦ text). Written by the assistant;
// not yet checked by native speakers.

/** Registers the row of T-224g and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT224gTexts() {
    I18nCore.load(DictT224g)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT224gNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT224gAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT224gPl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT224gZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT224gPt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT224gHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT224gUk)
}

val DictT224g = """
Folge lange berühren = gesehen oder Download¦Touch and hold an episode = watched or download¦Bir bölüme basılı tutun = izlendi veya indir¦Dugo dodirni epizodu = gledano ili preuzmi¦Dugo dodirni epizodu = gledano ili preuzmi¦Dugo dodirni epizodu = gledano ili preuzmi¦Mantén pulsado un episodio = visto o descarga¦Appui long sur un épisode = vu ou téléchargement¦Tieni premuto su un episodio = visto o download
"""

val DictT224gNl = """
Folge lange berühren = gesehen oder Download¦Aflevering lang indrukken = gezien of download
"""

val DictT224gAr = """
Folge lange berühren = gesehen oder Download¦المس الحلقة مطولًا = تمت المشاهدة أو تنزيل
"""

val DictT224gPl = """
Folge lange berühren = gesehen oder Download¦Przytrzymaj odcinek = obejrzany lub pobierz
"""

val DictT224gZh = """
Folge lange berühren = gesehen oder Download¦长按剧集 = 标记已看或下载
"""

val DictT224gPt = """
Folge lange berühren = gesehen oder Download¦Mantenha um episódio pressionado = visto ou download
"""

val DictT224gHe = """
Folge lange berühren = gesehen oder Download¦לחיצה ארוכה על פרק = נצפה או הורדה
"""

val DictT224gUk = """
Folge lange berühren = gesehen oder Download¦Утримай серію натиснутою = переглянуто або завантаження
"""
