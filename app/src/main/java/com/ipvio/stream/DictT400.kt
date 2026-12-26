package com.ipvio.stream

// T-400: the year filter window, one row per text in the order of I18nCore.CODES
// (de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk). Written by the assistant; not yet checked by native speakers.
// The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-400. Called once at app start (see Lang.kt). */
fun loadT400Texts() = I18nCore.load(DictT400)

val DictT400 = """
Links und Rechts ändern das Jahr, OK tippt es ein¦Left and Right change the year, OK types it¦Sol ve Sağ yılı değiştirir, OK ile yazılır¦Lijevo i desno mijenjaju godinu, OK za upis¦Lijevo i desno mijenjaju godinu, OK za upis¦Levo i desno menjaju godinu, OK za upis¦Izquierda y derecha cambian el año, OK para escribirlo¦Gauche et droite changent l’année, OK pour la saisir¦Sinistra e destra cambiano l’anno, OK per digitarlo¦Links en rechts wijzigen het jaar, OK om te typen¦يمين ويسار لتغيير السنة، وOK لكتابتها¦W lewo i w prawo zmienia rok, OK pozwala go wpisać¦左右键更改年份，确认键输入¦Esquerda e direita mudam o ano, OK para digitar¦ימינה ושמאלה משנים את השנה, OK להקלדה¦Вліво і вправо змінюють рік, OK – ввести
"""
