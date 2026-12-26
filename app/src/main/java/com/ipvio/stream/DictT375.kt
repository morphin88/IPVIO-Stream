package com.ipvio.stream

// T-375: hint texts of the Categories screen about the quick menu of a title (T-366). Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT375. Called once at app start (see Lang.kt). */
fun loadT375Texts() {
    I18nCore.load(DictT375)
}

val DictT375 = """
Menütaste oder OK halten auf einem Titel = Schnellmenü¦Menu key or hold OK on a title = quick menu¦Bir başlıkta Menü tuşu veya OK basılı tut = hızlı menü¦Tipka Menu ili drži OK na naslovu = brzi meni¦Tipka Menu ili drži OK na naslovu = brzi izbornik¦Taster Menu ili drži OK na naslovu = brzi meni¦Tecla Menú o mantener OK en un título = menú rápido¦Touche Menu ou OK maintenu sur un titre = menu rapide¦Tasto Menu o tieni premuto OK su un titolo = menu rapido¦Menutoets of OK ingedrukt houden op een titel = snelmenu¦زر القائمة أو الضغط مطولاً على OK على عنوان = القائمة السريعة¦Przycisk Menu lub przytrzymaj OK na tytule = szybkie menu¦在标题上按菜单键或长按 OK = 快捷菜单¦Tecla Menu ou manter OK num título = menu rápido¦מקש תפריט או החזק OK על כותרת = תפריט מהיר¦Кнопка Меню або утримуйте OK на назві = швидке меню
Titel lange berühren = Schnellmenü¦Long press a title = quick menu¦Bir başlığa uzun bas = hızlı menü¦Dugo pritisni naslov = brzi meni¦Dugo pritisni naslov = brzi izbornik¦Dugo pritisni naslov = brzi meni¦Mantén pulsado un título = menú rápido¦Appui long sur un titre = menu rapide¦Tieni premuto un titolo = menu rapido¦Houd een titel lang ingedrukt = snelmenu¦اضغط مطولاً على عنوان = القائمة السريعة¦Przytrzymaj tytuł = szybkie menu¦长按标题 = 快捷菜单¦Mantenha premido um título = menu rápido¦לחץ לחיצה ארוכה על כותרת = תפריט מהיר¦Утримуйте назву = швидке меню
"""
