package com.ipvio.stream

// T-473: texts of the grouped Channels tab of the Sports Hub and its search. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other
// languages in their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the
// translation key (CLAUDE.md section 5).

/** Registers the rows of T-473 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT473Texts() {
    I18nCore.load(DictT473)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT473Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT473Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT473Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT473Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT473Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT473He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT473Uk)
}

val DictT473 = """
{0} Sender¦{0} channels¦{0} kanal¦{0} kanala¦{0} programa¦{0} kanala¦{0} canales¦{0} chaînes¦{0} canali
Spiel, Team, Liga oder Sender suchen …¦Search game, team, league or channel …¦Maç, takım, lig veya kanal ara …¦Traži utakmicu, tim, ligu ili kanal …¦Traži utakmicu, tim, ligu ili program …¦Тражи утакмицу, тим, лигу или канал …¦Buscar partido, equipo, liga o canal …¦Rechercher un match, une équipe, une ligue ou une chaîne …¦Cerca partita, squadra, lega o canale …
Suche löschen¦Clear search¦Aramayı temizle¦Obriši pretragu¦Obriši pretraživanje¦Обриши претрагу¦Borrar búsqueda¦Effacer la recherche¦Cancella ricerca
Sender wählen¦Choose a channel¦Kanal seç¦Odaberi kanal¦Odaberi program¦Изабери канал¦Elegir canal¦Choisir une chaîne¦Scegli un canale
Für welchen Sender erinnern?¦Remind for which channel?¦Hangi kanal için hatırlatılsın?¦Za koji kanal da podsjetim?¦Za koji program da podsjetim?¦За који канал да подсетим?¦¿Recordar en qué canal?¦Rappel pour quelle chaîne ?¦Promemoria per quale canale?
Spiele und Sendungen¦Games and shows¦Maçlar ve programlar¦Utakmice i emisije¦Utakmice i emisije¦Утакмице и емисије¦Partidos y programas¦Matchs et émissions¦Partite e programmi
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦There is no show and no sports channel for this in the next 48 hours.¦Önümüzdeki 48 saatte buna uyan program veya spor kanalı yok.¦U narednih 48 sati nema emisije ni sportskog kanala za ovo.¦U sljedećih 48 sati nema emisije ni sportskog programa za ovo.¦У наредних 48 сати нема емисије ни спортског канала за ово.¦En las próximas 48 horas no hay ningún programa ni canal deportivo para esto.¦Aucune émission ni chaîne sportive ne correspond dans les 48 prochaines heures.¦Nelle prossime 48 ore non ci sono programmi né canali sportivi per questo.
"""

val DictT473Nl = """
{0} Sender¦{0} zenders
Spiel, Team, Liga oder Sender suchen …¦Wedstrijd, team, competitie of zender zoeken …
Suche löschen¦Zoekopdracht wissen
Sender wählen¦Zender kiezen
Für welchen Sender erinnern?¦Voor welke zender herinneren?
Spiele und Sendungen¦Wedstrijden en programma’s
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦Hiervoor is er de komende 48 uur geen programma en geen sportzender.
"""

val DictT473Ar = """
{0} Sender¦القنوات: {0}
Spiel, Team, Liga oder Sender suchen …¦ابحث عن مباراة أو فريق أو دوري أو قناة …
Suche löschen¦مسح البحث
Sender wählen¦اختر قناة
Für welchen Sender erinnern?¦التذكير لأي قناة؟
Spiele und Sendungen¦المباريات والبرامج
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦لا يوجد برنامج ولا قناة رياضية لذلك خلال الـ48 ساعة القادمة.
"""

val DictT473Pl = """
{0} Sender¦Kanały: {0}
Spiel, Team, Liga oder Sender suchen …¦Szukaj meczu, drużyny, ligi lub kanału …
Suche löschen¦Wyczyść wyszukiwanie
Sender wählen¦Wybierz kanał
Für welchen Sender erinnern?¦Dla którego kanału przypomnieć?
Spiele und Sendungen¦Mecze i programy
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦W ciągu najbliższych 48 godzin nie ma takiego programu ani kanału sportowego.
"""

val DictT473Zh = """
{0} Sender¦{0} 个频道
Spiel, Team, Liga oder Sender suchen …¦搜索比赛、球队、联赛或频道 …
Suche löschen¦清除搜索
Sender wählen¦选择频道
Für welchen Sender erinnern?¦提醒哪个频道？
Spiele und Sendungen¦比赛和节目
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦未来 48 小时内没有相关节目或体育频道。
"""

val DictT473Pt = """
{0} Sender¦{0} canais
Spiel, Team, Liga oder Sender suchen …¦Pesquisar jogo, time, liga ou canal …
Suche löschen¦Limpar pesquisa
Sender wählen¦Escolher canal
Für welchen Sender erinnern?¦Lembrar em qual canal?
Spiele und Sendungen¦Jogos e programas
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦Não há programa nem canal de esportes para isso nas próximas 48 horas.
"""

val DictT473He = """
{0} Sender¦{0} ערוצים
Spiel, Team, Liga oder Sender suchen …¦חיפוש משחק, קבוצה, ליגה או ערוץ …
Suche löschen¦ניקוי החיפוש
Sender wählen¦בחרו ערוץ
Für welchen Sender erinnern?¦לאיזה ערוץ להזכיר?
Spiele und Sendungen¦משחקים ותוכניות
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦אין תוכנית או ערוץ ספורט כזה ב-48 השעות הקרובות.
"""

val DictT473Uk = """
{0} Sender¦Каналів: {0}
Spiel, Team, Liga oder Sender suchen …¦Шукати матч, команду, лігу чи канал …
Suche löschen¦Очистити пошук
Sender wählen¦Виберіть канал
Für welchen Sender erinnern?¦Для якого каналу нагадати?
Spiele und Sendungen¦Матчі та передачі
Dazu gibt es in den nächsten 48 Stunden keine Sendung und keinen Sportsender.¦У найближчі 48 годин немає такої передачі чи спортивного каналу.
"""
