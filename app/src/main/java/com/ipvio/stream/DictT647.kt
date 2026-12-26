package com.ipvio.stream

// T-647: sports of the extra sources, the settings hint and the "final score" alert.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk. Written by the assistant; not checked by native speakers.

/** Registers the rows of DictT647. Called once at app start (see Lang.kt). */
fun loadT647Texts() {
    I18nCore.load(DictT647)
}

val DictT647 = """
Endstand¦Final score¦Maç sonucu¦Konačan rezultat¦Konačni rezultat¦Konačan rezultat¦Resultado final¦Score final¦Risultato finale¦Eindstand¦النتيجة النهائية¦Wynik końcowy¦最终比分¦Placar final¦תוצאה סופית¦Кінцевий рахунок
Boxen¦Boxing¦Boks¦Boks¦Boks¦Boks¦Boxeo¦Boxe¦Pugilato¦Boksen¦الملاكمة¦Boks¦拳击¦Boxe¦אגרוף¦Бокс
Wrestling¦Wrestling¦Güreş¦Wrestling¦Wrestling¦Rvanje¦Wrestling¦Catch¦Wrestling¦Worstelen¦المصارعة¦Wrestling¦摔角¦Wrestling¦היאבקות¦Реслінг
Rugby¦Rugby¦Ragbi¦Ragbi¦Ragbi¦Ragbi¦Rugby¦Rugby¦Rugby¦Rugby¦الرغبي¦Rugby¦橄榄球¦Rugby¦רוגבי¦Регбі
MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP¦MotoGP
Darts¦Darts¦Dart¦Pikado¦Pikado¦Pikado¦Dardos¦Fléchettes¦Freccette¦Darts¦رمي السهام¦Dart¦飞镖¦Dardos¦חצים¦Дартс
Weitere Wettbewerbe kommen von TheSportsDB und der CFL und sind zunächst aus. TheSportsDB liefert keine Live-Minute und lädt bei vielen Ligen langsam.¦More competitions come from TheSportsDB and the CFL and start switched off. TheSportsDB has no live minute and loads slowly with many leagues.¦Daha fazla turnuva TheSportsDB ve CFL'den gelir ve başlangıçta kapalıdır. TheSportsDB canlı dakika vermez ve çok sayıda ligde yavaş yüklenir.¦Više takmičenja dolazi od TheSportsDB i CFL i u početku je isključeno. TheSportsDB nema minutu uživo i sporo se učitava uz mnogo liga.¦Više natjecanja dolazi od TheSportsDB i CFL i u početku je isključeno. TheSportsDB nema minutu uživo i sporo se učitava uz mnogo liga.¦Više takmičenja dolazi od TheSportsDB i CFL i u početku je isključeno. TheSportsDB nema minut uživo i sporo se učitava uz mnogo liga.¦Más competiciones vienen de TheSportsDB y la CFL y empiezan desactivadas. TheSportsDB no da el minuto en directo y carga despacio con muchas ligas.¦D'autres compétitions viennent de TheSportsDB et de la CFL et sont désactivées au départ. TheSportsDB ne donne pas la minute en direct et charge lentement avec beaucoup de ligues.¦Altre competizioni arrivano da TheSportsDB e dalla CFL e sono inizialmente disattivate. TheSportsDB non ha il minuto in diretta e con molti campionati carica lentamente.¦Meer competities komen van TheSportsDB en de CFL en staan eerst uit. TheSportsDB heeft geen live minuut en laadt traag bij veel competities.¦تأتي بطولات إضافية من TheSportsDB وCFL وتكون متوقفة في البداية. لا يوفر TheSportsDB الدقيقة المباشرة ويحمّل ببطء عند كثرة الدوريات.¦Więcej rozgrywek pochodzi z TheSportsDB i CFL i na początku są wyłączone. TheSportsDB nie podaje minuty na żywo i przy wielu ligach ładuje się powoli.¦更多赛事来自 TheSportsDB 和 CFL，默认关闭。TheSportsDB 不提供实时分钟，开启很多联赛时加载较慢。¦Mais competições vêm da TheSportsDB e da CFL e começam desativadas. A TheSportsDB não informa o minuto ao vivo e carrega devagar com muitas ligas.¦תחרויות נוספות מגיעות מ-TheSportsDB ומ-CFL ומתחילות כבויות. ל-TheSportsDB אין דקה בשידור חי והטעינה איטית עם ליגות רבות.¦Більше змагань надходить із TheSportsDB та CFL і спочатку вимкнені. TheSportsDB не показує хвилину наживо й повільно вантажиться з багатьма лігами.
"""
