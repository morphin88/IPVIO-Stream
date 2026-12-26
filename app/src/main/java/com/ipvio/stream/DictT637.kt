package com.ipvio.stream

// T-637: the sort button of one category above the titles.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT637. Called once at app start (see Lang.kt). */
fun loadT637Texts() {
    I18nCore.load(DictT637)
}

val DictT637 = """
Diese Kategorie¦This category¦Bu kategori¦Ova kategorija¦Ova kategorija¦Ova kategorija¦Esta categoría¦Cette catégorie¦Questa categoria¦Deze categorie¦هذه الفئة¦Ta kategoria¦此分类¦Esta categoria¦קטגוריה זו¦Ця категорія
Wie überall¦Like everywhere¦Her yerdeki gibi¦Kao svuda¦Kao svugdje¦Kao svuda¦Como en el resto¦Comme partout¦Come ovunque¦Zoals overal¦كما في كل مكان¦Jak wszędzie¦与其他分类一致¦Como nas outras¦כמו בכל מקום¦Як скрізь
"""
