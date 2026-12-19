package com.ipvio.stream

// T-262b/T-262c/T-262e: texts of the new Sports Hub (Overview, Live). Format as in DictT222: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it. Other languages show
// the English text until they are added (TRANSLATION-QUEUE, T-262). Written by the assistant; not yet checked by native speakers.

/** Registers the rows of T-262b and T-262c. Called once at app start (see Lang.kt). */
fun loadT262Texts() {
    I18nCore.load(DictT262)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT262Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT262Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT262Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT262Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT262Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT262He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT262Uk)
}

val DictT262 = """
Deine Ligen¦Your leagues¦Liglerin¦Tvoje lige¦Tvoje lige¦Tvoje lige¦Tus ligas¦Tes ligues¦I tuoi campionati
{0} live · {1} heute¦{0} live · {1} today¦{0} canlı · {1} bugün¦{0} uživo · {1} danas¦{0} uživo · {1} danas¦{0} uživo · {1} danas¦{0} en vivo · {1} hoy¦{0} en direct · {1} aujourd’hui¦{0} live · {1} oggi
Kein Sender¦No channel¦Kanal yok¦Nema kanala¦Nema kanala¦Нема канала¦Sin canal¦Aucune chaîne¦Nessun canale
Weitere Wettbewerbe¦Other competitions¦Diğer yarışmalar¦Ostala takmičenja¦Ostala natjecanja¦Остала такмичења¦Otras competiciones¦Autres compétitions¦Altre competizioni
"""

val DictT262Nl = """
Deine Ligen¦Jouw competities
{0} live · {1} heute¦{0} live · {1} vandaag
Kein Sender¦Geen zender
Weitere Wettbewerbe¦Andere competities
"""

val DictT262Ar = """
Deine Ligen¦دورياتك
{0} live · {1} heute¦{0} مباشر · {1} اليوم
Kein Sender¦لا توجد قناة
Weitere Wettbewerbe¦مسابقات أخرى
"""

val DictT262Pl = """
Deine Ligen¦Twoje ligi
{0} live · {1} heute¦{0} na żywo · {1} dziś
Kein Sender¦Brak kanału
Weitere Wettbewerbe¦Pozostałe rozgrywki
"""

val DictT262Zh = """
Deine Ligen¦你的联赛
{0} live · {1} heute¦{0} 直播 · {1} 今日
Kein Sender¦无频道
Weitere Wettbewerbe¦其他赛事
"""

val DictT262Pt = """
Deine Ligen¦Suas ligas
{0} live · {1} heute¦{0} ao vivo · {1} hoje
Kein Sender¦Sem canal
Weitere Wettbewerbe¦Outras competições
"""

val DictT262He = """
Deine Ligen¦הליגות שלך
{0} live · {1} heute¦{0} בשידור חי · {1} היום
Kein Sender¦אין ערוץ
Weitere Wettbewerbe¦תחרויות נוספות
"""

val DictT262Uk = """
Deine Ligen¦Твої ліги
{0} live · {1} heute¦{0} наживо · {1} сьогодні
Kein Sender¦Немає каналу
Weitere Wettbewerbe¦Інші змагання
"""
