package com.ipvio.stream

// T-224f: touch wording of two hints in the Movies / Series lists: the cinema hint pill (a button on touch) and the category hint
// ("touch and hold" instead of "hold OK"). Format as in DictT224e: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in
// their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers.

/** Registers the rows of T-224f and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT224fTexts() {
    I18nCore.load(DictT224f)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT224fNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT224fAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT224fPl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT224fZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT224fPt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT224fHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT224fUk)
}

val DictT224f = """
Tippen für Details und Abspielen¦Tap for details and play¦Ayrıntılar ve oynatma için dokunun¦Dodirni za detalje i reprodukciju¦Dodirni za detalje i reprodukciju¦Dodirni za detalje i reprodukciju¦Toca para ver los detalles y reproducir¦Touche pour les détails et la lecture¦Tocca per i dettagli e la riproduzione
Kategorie lange berühren = Favorit¦Touch and hold a category = favorite¦Bir kategoriye basılı tutun = favori¦Dugo dodirni kategoriju = favorit¦Dugo dodirni kategoriju = favorit¦Dugo dodirni kategoriju = omiljeno¦Mantén pulsada una categoría = favorita¦Appui long sur une catégorie = favori¦Tieni premuto su una categoria = preferita
"""

val DictT224fNl = """
Tippen für Details und Abspielen¦Tik voor details en afspelen
Kategorie lange berühren = Favorit¦Categorie lang indrukken = favoriet
"""

val DictT224fAr = """
Tippen für Details und Abspielen¦المس للتفاصيل والتشغيل
Kategorie lange berühren = Favorit¦المس فئة مطولًا = مفضلة
"""

val DictT224fPl = """
Tippen für Details und Abspielen¦Dotknij, aby zobaczyć szczegóły i odtworzyć
Kategorie lange berühren = Favorit¦Przytrzymaj kategorię = ulubiona
"""

val DictT224fZh = """
Tippen für Details und Abspielen¦点按查看详情并播放
Kategorie lange berühren = Favorit¦长按分类 = 收藏
"""

val DictT224fPt = """
Tippen für Details und Abspielen¦Toque para ver detalhes e reproduzir
Kategorie lange berühren = Favorit¦Mantenha uma categoria pressionada = favorita
"""

val DictT224fHe = """
Tippen für Details und Abspielen¦הקש לפרטים והפעלה
Kategorie lange berühren = Favorit¦לחיצה ארוכה על קטגוריה = מועדפת
"""

val DictT224fUk = """
Tippen für Details und Abspielen¦Торкнись для подробиць і відтворення
Kategorie lange berühren = Favorit¦Утримай категорію натиснутою = улюблене
"""
