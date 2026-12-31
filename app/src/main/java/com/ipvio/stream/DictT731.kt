package com.ipvio.stream

// T-731: what the content choice of a playlist hides (Settings > Playlists).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

internal const val CUT_ENTRIES = "{#0} Einträge sind durch deine Auswahl ausgeblendet. Ändern mit „Inhalte wählen“."
internal const val CUT_CATEGORIES = "{#0} Kategorien sind durch deine Auswahl ausgeblendet. Ändern mit „Inhalte wählen“."

/** Registers the rows of DictT731. Called once at app start (see Lang.kt). */
fun loadT731Texts() {
    I18nCore.load(DictT731)
}

val DictT731 = """
{#0} Einträge sind durch deine Auswahl ausgeblendet. Ändern mit „Inhalte wählen“.¦{#0} entries are hidden by your choice. Change it with “Choose content”.¦Seçimin nedeniyle {#0} öğe gizli. “İçerik seç” ile değiştir.¦Tvoj izbor skriva stavke: {#0}. Promijeni pomoću „Odaberi sadržaj“.¦Tvoj odabir skriva stavke: {#0}. Promijeni pomoću „Odaberi sadržaj“.¦Твој избор сакрива ставке: {#0}. Промени помоћу „Одабери садржај“.¦Tu selección oculta {#0} entradas. Cámbiala con «Elegir contenido».¦Ta sélection masque {#0} entrées. Modifie-la avec « Choisir le contenu ».¦La tua scelta nasconde {#0} voci. Modificala con “Scegli i contenuti”.¦Je keuze verbergt {#0} items. Wijzig dit met ‘Inhoud kiezen’.¦يُخفي اختيارك {#0} من العناصر. غيّره عبر «اختيار المحتوى».¦Twój wybór ukrywa pozycje: {#0}. Zmień to przez „Wybierz zawartość”.¦你的选择隐藏了 {#0} 个条目。可通过“选择内容”更改。¦A tua escolha oculta {#0} entradas. Altera-a com “Escolher conteúdo”.¦הבחירה שלך מסתירה {#0} פריטים. אפשר לשנות דרך „בחירת תוכן”.¦Твій вибір приховує записи: {#0}. Змінити: «Вибрати вміст».
{#0} Kategorien sind durch deine Auswahl ausgeblendet. Ändern mit „Inhalte wählen“.¦{#0} categories are hidden by your choice. Change it with “Choose content”.¦Seçimin nedeniyle {#0} kategori gizli. “İçerik seç” ile değiştir.¦Tvoj izbor skriva kategorije: {#0}. Promijeni pomoću „Odaberi sadržaj“.¦Tvoj odabir skriva kategorije: {#0}. Promijeni pomoću „Odaberi sadržaj“.¦Твој избор сакрива категорије: {#0}. Промени помоћу „Одабери садржај“.¦Tu selección oculta {#0} categorías. Cámbiala con «Elegir contenido».¦Ta sélection masque {#0} catégories. Modifie-la avec « Choisir le contenu ».¦La tua scelta nasconde {#0} categorie. Modificala con “Scegli i contenuti”.¦Je keuze verbergt {#0} categorieën. Wijzig dit met ‘Inhoud kiezen’.¦يُخفي اختيارك {#0} من الفئات. غيّره عبر «اختيار المحتوى».¦Twój wybór ukrywa kategorie: {#0}. Zmień to przez „Wybierz zawartość”.¦你的选择隐藏了 {#0} 个分类。可通过“选择内容”更改。¦A tua escolha oculta {#0} categorias. Altera-a com “Escolher conteúdo”.¦הבחירה שלך מסתירה {#0} קטגוריות. אפשר לשנות דרך „בחירת תוכן”.¦Твій вибір приховує категорії: {#0}. Змінити: «Вибрати вміст».
"""
