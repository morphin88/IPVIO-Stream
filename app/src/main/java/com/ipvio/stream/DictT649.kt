package com.ipvio.stream

// T-649: the filters of "Search channels" in Live TV.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT649. Called once at app start (see Lang.kt). */
fun loadT649Texts() {
    I18nCore.load(DictT649)
}

val DictT649 = """
Nur Kategorien¦Categories only¦Yalnızca kategoriler¦Samo kategorije¦Samo kategorije¦Samo kategorije¦Solo categorías¦Catégories seulement¦Solo categorie¦Alleen categorieën¦الفئات فقط¦Tylko kategorie¦仅分类¦Só categorias¦קטגוריות בלבד¦Лише категорії
Nur Catch-up¦Catch-up only¦Yalnızca arşivli¦Samo catch-up¦Samo catch-up¦Samo catch-up¦Solo catch-up¦Catch-up seulement¦Solo catch-up¦Alleen catch-up¦التسجيلات فقط¦Tylko catch-up¦仅回看¦Só catch-up¦Catch-up בלבד¦Лише архів
Gesucht wird nur in den Kategorienamen.¦Only category names are searched.¦Yalnızca kategori adlarında aranır.¦Pretražuju se samo nazivi kategorija.¦Pretražuju se samo nazivi kategorija.¦Pretražuju se samo nazivi kategorija.¦Solo se busca en los nombres de las categorías.¦La recherche porte uniquement sur les noms des catégories.¦Si cerca solo nei nomi delle categorie.¦Er wordt alleen in de categorienamen gezocht.¦يتم البحث في أسماء الفئات فقط.¦Wyszukiwane są tylko nazwy kategorii.¦仅搜索分类名称。¦A busca é feita apenas nos nomes das categorias.¦החיפוש הוא בשמות הקטגוריות בלבד.¦Пошук лише в назвах категорій.
Gezeigt werden nur Sender mit Catch-up.¦Only channels with catch-up are shown.¦Yalnızca arşivli kanallar gösterilir.¦Prikazuju se samo kanali s catch-upom.¦Prikazuju se samo kanali s catch-upom.¦Prikazuju se samo kanali sa catch-upom.¦Solo se muestran los canales con catch-up.¦Seules les chaînes avec catch-up sont affichées.¦Sono mostrati solo i canali con catch-up.¦Alleen zenders met catch-up worden getoond.¦تظهر القنوات التي تدعم التسجيلات فقط.¦Pokazywane są tylko kanały z catch-up.¦仅显示支持回看的频道。¦Só aparecem os canais com catch-up.¦מוצגים רק ערוצים עם Catch-up.¦Показано лише канали з архівом.
"""
