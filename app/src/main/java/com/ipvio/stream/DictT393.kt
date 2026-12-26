package com.ipvio.stream

// T-393: texts of the player menu, one row per text in the order of I18nCore.CODES
// (de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk). Written by the assistant; not yet checked by native speakers.
// The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-393. Called once at app start (see Lang.kt). */
fun loadT393Texts() = I18nCore.load(DictT393)

val DictT393 = """
Zusatzbild ausschalten¦Turn off extra picture¦Ek görüntüyü kapat¦Isključi dodatnu sliku¦Isključi dodatnu sliku¦Isključi dodatnu sliku¦Quitar la imagen adicional¦Désactiver l'image supplémentaire¦Disattiva l'immagine aggiuntiva¦Extra beeld uitzetten¦إيقاف الصورة الإضافية¦Wyłącz dodatkowy obraz¦关闭附加画面¦Desligar a tela adicional¦כיבוי התמונה הנוספת¦Вимкнути додаткове зображення
"""
