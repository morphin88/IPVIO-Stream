package com.ipvio.stream

// T-387: texts of the shared quick settings panel. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks
// (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-387 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT387Texts() {
    I18nCore.load(DictT387)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT387Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT387Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT387Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT387Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT387Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT387He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT387Uk)
}

val DictT387 = """
Sortierung der Kategorien¦Category order¦Kategori sırası¦Redoslijed kategorija¦Redoslijed kategorija¦Редослед категорија¦Orden de las categorías¦Ordre des catégories¦Ordine delle categorie
Alle Live-TV-Einstellungen¦All Live TV settings¦Tüm canlı TV ayarları¦Sve postavke za Live TV¦Sve postavke za Live TV¦Сва подешавања за Live TV¦Todos los ajustes de TV en directo¦Tous les réglages TV en direct¦Tutte le impostazioni TV in diretta
"""

val DictT387Nl = """
Sortierung der Kategorien¦Volgorde van categorieën
Alle Live-TV-Einstellungen¦Alle live-tv-instellingen
"""

val DictT387Ar = """
Sortierung der Kategorien¦ترتيب الفئات
Alle Live-TV-Einstellungen¦كل إعدادات البث المباشر
"""

val DictT387Pl = """
Sortierung der Kategorien¦Kolejność kategorii
Alle Live-TV-Einstellungen¦Wszystkie ustawienia TV na żywo
"""

val DictT387Zh = """
Sortierung der Kategorien¦分类顺序
Alle Live-TV-Einstellungen¦全部电视直播设置
"""

val DictT387Pt = """
Sortierung der Kategorien¦Ordem das categorias
Alle Live-TV-Einstellungen¦Todas as definições de TV ao Vivo
"""

val DictT387He = """
Sortierung der Kategorien¦סדר הקטגוריות
Alle Live-TV-Einstellungen¦כל הגדרות השידור החי
"""

val DictT387Uk = """
Sortierung der Kategorien¦Порядок категорій
Alle Live-TV-Einstellungen¦Усі налаштування ТБ наживо
"""
