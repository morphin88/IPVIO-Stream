package com.ipvio.stream

// T-490: the channel window of the Sports Hub. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own
// blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers.

/** Registers the rows of T-490. Called once at app start (see Lang.kt). */
fun loadT490Texts() {
    I18nCore.load(DictT490)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT490Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT490Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT490Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT490Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT490Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT490He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT490Uk)
}

val DictT490 = """
Sender oder Kategorie suchen …¦Search channel or category …¦Kanal veya kategori ara …¦Traži kanal ili kategoriju …¦Traži kanal ili kategoriju …¦Traži kanal ili kategoriju …¦Buscar canal o categoría …¦Rechercher une chaîne ou une catégorie …¦Cerca canale o categoria …
Zugeordnet¦Assigned¦Atandı¦Dodijeljeno¦Dodijeljeno¦Dodeljeno¦Asignado¦Associée¦Assegnato
{0} zugeordnet¦{0} assigned¦{0} atandı¦Dodijeljeno: {0}¦Dodijeljeno: {0}¦Dodeljeno: {0}¦Asignados: {0}¦Associées : {0}¦Assegnati: {0}
Zuordnung entfernen¦Remove assignment¦Atamayı kaldır¦Ukloni dodjelu¦Ukloni dodjelu¦Ukloni dodelu¦Quitar asignación¦Retirer l’association¦Rimuovi assegnazione
"""

val DictT490Nl = """
Sender oder Kategorie suchen …¦Zender of categorie zoeken …
Zugeordnet¦Toegewezen
{0} zugeordnet¦{0} toegewezen
Zuordnung entfernen¦Toewijzing verwijderen
"""

val DictT490Ar = """
Sender oder Kategorie suchen …¦ابحث عن قناة أو فئة …
Zugeordnet¦مرتبطة
{0} zugeordnet¦المرتبطة: {0}
Zuordnung entfernen¦إزالة الربط
"""

val DictT490Pl = """
Sender oder Kategorie suchen …¦Szukaj kanału lub kategorii …
Zugeordnet¦Przypisany
{0} zugeordnet¦Przypisane: {0}
Zuordnung entfernen¦Usuń przypisanie
"""

val DictT490Zh = """
Sender oder Kategorie suchen …¦搜索频道或分类 …
Zugeordnet¦已指定
{0} zugeordnet¦已指定 {0} 个
Zuordnung entfernen¦取消指定
"""

val DictT490Pt = """
Sender oder Kategorie suchen …¦Pesquisar canal ou categoria …
Zugeordnet¦Atribuído
{0} zugeordnet¦Atribuídos: {0}
Zuordnung entfernen¦Remover atribuição
"""

val DictT490He = """
Sender oder Kategorie suchen …¦חיפוש ערוץ או קטגוריה …
Zugeordnet¦משויך
{0} zugeordnet¦משויכים: {0}
Zuordnung entfernen¦הסר שיוך
"""

val DictT490Uk = """
Sender oder Kategorie suchen …¦Пошук каналу або категорії …
Zugeordnet¦Призначено
{0} zugeordnet¦Призначено: {0}
Zuordnung entfernen¦Прибрати призначення
"""
