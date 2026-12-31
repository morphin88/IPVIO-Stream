package com.ipvio.stream

// T-711: the playing field of a live football game (#624).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT711. Called once at app start (see Lang.kt). */
fun loadT711Texts() {
    I18nCore.load(DictT711)
}

val DictT711 = """
Spielfeld¦Playing field¦Oyun sahası¦Igralište¦Igralište¦Игралиште¦Terreno de juego¦Terrain¦Campo di gioco¦Speelveld¦الملعب¦Boisko¦球场¦Campo¦מגרש¦Ігрове поле
Das Spielfeld folgt etwas später, damit es dem Bild nicht voraus ist.¦The field follows a little later, so it is not ahead of the picture.¦Saha, görüntünün önüne geçmemesi için biraz gecikmeli gelir.¦Igralište kasni malo da ne bi bilo ispred slike.¦Igralište kasni malo da ne bi bilo ispred slike.¦Игралиште касни мало да не би било испред слике.¦El terreno aparece un poco después para no adelantarse a la imagen.¦Le terrain s’affiche un peu plus tard pour ne pas devancer l’image.¦Il campo arriva un po’ dopo per non anticipare l’immagine.¦Het veld volgt iets later, zodat het niet voorloopt op het beeld.¦يظهر الملعب بعد قليل حتى لا يسبق الصورة.¦Boisko pojawia się chwilę później, by nie wyprzedzać obrazu.¦球场稍后显示，以免快于画面。¦O campo aparece um pouco depois para não passar à frente da imagem.¦המגרש מוצג מעט מאוחר יותר כדי לא להקדים את התמונה.¦Поле з’являється трохи згодом, щоб не випереджати зображення.
"""
