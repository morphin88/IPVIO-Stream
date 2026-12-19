package com.ipvio.stream

// T-224k: touch wording of the goal / kick-off alert ("Tap" instead of "OK"). Format as in DictT224g:
// de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in their own blocks (German key ¦ text). Written by the assistant;
// not yet checked by native speakers.

/** Registers the row of T-224k and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT224kTexts() {
    I18nCore.load(DictT224k)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT224kNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT224kAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT224kPl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT224kZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT224kPt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT224kHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT224kUk)
}

val DictT224k = """
Tippen: zum Spiel¦Tap: to the game¦Dokun: maça git¦Dodirni: idi na utakmicu¦Dodirni: idi na utakmicu¦Dodirni: idi na utakmicu¦Toca: ir al partido¦Touchez : aller au match¦Tocca: vai alla partita
"""

val DictT224kNl = """
Tippen: zum Spiel¦Tik: naar de wedstrijd
"""

val DictT224kAr = """
Tippen: zum Spiel¦المس: انتقل إلى المباراة
"""

val DictT224kPl = """
Tippen: zum Spiel¦Dotknij: do meczu
"""

val DictT224kZh = """
Tippen: zum Spiel¦点按：前往比赛
"""

val DictT224kPt = """
Tippen: zum Spiel¦Toque: ir para o jogo
"""

val DictT224kHe = """
Tippen: zum Spiel¦הקש: עבור למשחק
"""

val DictT224kUk = """
Tippen: zum Spiel¦Торкнись: до матчу
"""
