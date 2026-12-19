package com.ipvio.stream

// T-262f: texts of the Sports Hub Favorites and Channels tabs (and the T-262f reminder and "Hide results" rows). Format as in DictT247: main block
// de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks (German key ¦ text). Written by the assistant;
// not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-262f and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT262fTexts() {
    I18nCore.load(DictT262f)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT262fNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT262fAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT262fPl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT262fZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT262fPt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT262fHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT262fUk)
}

val DictT262f = """
Nächste Spiele deiner Teams und Ligen¦Next games of your teams and leagues¦Takımlarının ve liglerinin sonraki maçları¦Sljedeće utakmice tvojih timova i liga¦Sljedeće utakmice tvojih momčadi i liga¦Следеће утакмице твојих тимова и лига¦Próximos partidos de tus equipos y ligas¦Prochains matchs de tes équipes et ligues¦Prossime partite delle tue squadre e dei tuoi campionati
Sportsender jetzt¦Sports channels now¦Şu an spor kanalları¦Sportski kanali sada¦Sportski kanali sada¦Спортски канали сада¦Canales deportivos ahora¦Chaînes de sport en ce moment¦Canali sportivi ora
Alle Sportsender¦All sports channels¦Tüm spor kanalları¦Svi sportski kanali¦Svi sportski kanali¦Сви спортски канали¦Todos los canales deportivos¦Toutes les chaînes de sport¦Tutti i canali sportivi
Kommende Sendungen¦Upcoming broadcasts¦Yaklaşan yayınlar¦Nadolazeći prijenosi¦Nadolazeći prijenosi¦Предстојећи преноси¦Próximas emisiones¦Prochaines diffusions¦Prossime trasmissioni
1 Sender¦1 channel¦1 kanal¦1 kanal¦1 kanal¦1 канал¦1 canal¦1 chaîne¦1 canale
{#0} Sender¦{#0} channels¦{#0} kanal¦{#0} kanala¦{#0} kanala¦{#0} канала¦{#0} canales¦{#0} chaînes¦{#0} canali
gegen¦vs¦vs.¦protiv¦protiv¦против¦contra¦contre¦contro
bei¦at¦deplasman:¦kod¦kod¦код¦en casa de¦chez¦a
Keine Teams für diese Sportart¦No teams for this sport¦Bu spor için takım yok¦Nema timova za ovaj sport¦Nema momčadi za ovaj sport¦Нема тимова за овај спорт¦No hay equipos de este deporte¦Aucune équipe pour ce sport¦Nessuna squadra per questo sport
Erinnerung¦Reminder¦Hatırlatma¦Podsjetnik¦Podsjetnik¦Подсетник¦Recordatorio¦Rappel¦Promemoria
Erinnerung gesetzt¦Reminder set¦Hatırlatma ayarlandı¦Podsjetnik postavljen¦Podsjetnik postavljen¦Подсетник постављен¦Recordatorio activado¦Rappel activé¦Promemoria impostato
Erinnerung entfernt¦Reminder removed¦Hatırlatma kaldırıldı¦Podsjetnik uklonjen¦Podsjetnik uklonjen¦Подсетник уклоњен¦Recordatorio eliminado¦Rappel supprimé¦Promemoria rimosso
Ergebnisse verbergen¦Hide results¦Sonuçları gizle¦Sakrij rezultate¦Sakrij rezultate¦Сакриј резултате¦Ocultar resultados¦Masquer les résultats¦Nascondi i risultati
Zeigt – : – statt der Ergebnisse beendeter Spiele¦Shows – : – instead of the scores of finished games¦Biten maçların skorları yerine – : – gösterir¦Prikazuje – : – umjesto rezultata završenih utakmica¦Prikazuje – : – umjesto rezultata završenih utakmica¦Приказује – : – уместо резултата завршених утакмица¦Muestra – : – en lugar del resultado de los partidos terminados¦Affiche – : – au lieu du score des matchs terminés¦Mostra – : – al posto del risultato delle partite finite
OK: Spiel öffnen · Menü: Erinnern¦OK: open game · Menu: remind me¦OK: Maçı aç · Menü: Hatırlat¦OK: otvori utakmicu · Izbornik: podsjeti me¦OK: otvori utakmicu · Izbornik: podsjeti me¦OK: отвори утакмицу · Мени: подсети ме¦OK: abrir partido · Menú: recordar¦OK : ouvrir le match · Menu : rappel¦OK: apri partita · Menu: promemoria
"""

val DictT262fNl = """
Nächste Spiele deiner Teams und Ligen¦Volgende wedstrijden van je teams en competities
Sportsender jetzt¦Sportzenders nu
Alle Sportsender¦Alle sportzenders
Kommende Sendungen¦Komende uitzendingen
1 Sender¦1 zender
{#0} Sender¦{#0} zenders
gegen¦tegen
bei¦bij
Keine Teams für diese Sportart¦Geen teams voor deze sport
Erinnerung¦Herinnering
Erinnerung gesetzt¦Herinnering ingesteld
Erinnerung entfernt¦Herinnering verwijderd
Ergebnisse verbergen¦Uitslagen verbergen
Zeigt – : – statt der Ergebnisse beendeter Spiele¦Toont – : – in plaats van de uitslag van afgelopen wedstrijden
OK: Spiel öffnen · Menü: Erinnern¦OK: wedstrijd openen · Menu: herinner mij
"""

val DictT262fAr = """
Nächste Spiele deiner Teams und Ligen¦المباريات القادمة لفرقك ودورياتك
Sportsender jetzt¦القنوات الرياضية الآن
Alle Sportsender¦كل القنوات الرياضية
Kommende Sendungen¦البث القادم
1 Sender¦قناة واحدة
{#0} Sender¦{#0} قنوات
gegen¦ضد
bei¦عند
Keine Teams für diese Sportart¦لا توجد فرق لهذه الرياضة
Erinnerung¦تذكير
Erinnerung gesetzt¦تم ضبط التذكير
Erinnerung entfernt¦تمت إزالة التذكير
Ergebnisse verbergen¦إخفاء النتائج
Zeigt – : – statt der Ergebnisse beendeter Spiele¦يعرض – : – بدل نتائج المباريات المنتهية
OK: Spiel öffnen · Menü: Erinnern¦موافق: فتح المباراة · القائمة: ذكّرني
"""

val DictT262fPl = """
Nächste Spiele deiner Teams und Ligen¦Następne mecze twoich drużyn i lig
Sportsender jetzt¦Kanały sportowe teraz
Alle Sportsender¦Wszystkie kanały sportowe
Kommende Sendungen¦Nadchodzące transmisje
1 Sender¦1 kanał
{#0} Sender¦{#0} kanały
gegen¦z
bei¦u
Keine Teams für diese Sportart¦Brak drużyn dla tej dyscypliny
Erinnerung¦Przypomnienie
Erinnerung gesetzt¦Przypomnienie ustawione
Erinnerung entfernt¦Przypomnienie usunięte
Ergebnisse verbergen¦Ukryj wyniki
Zeigt – : – statt der Ergebnisse beendeter Spiele¦Pokazuje – : – zamiast wyników zakończonych meczów
OK: Spiel öffnen · Menü: Erinnern¦OK: otwórz mecz · Menu: przypomnij
"""

val DictT262fZh = """
Nächste Spiele deiner Teams und Ligen¦你的球队和联赛的下一场比赛
Sportsender jetzt¦当前体育频道
Alle Sportsender¦所有体育频道
Kommende Sendungen¦即将播出
1 Sender¦1 个频道
{#0} Sender¦{#0} 个频道
gegen¦对
bei¦客场
Keine Teams für diese Sportart¦此运动没有球队
Erinnerung¦提醒
Erinnerung gesetzt¦已设置提醒
Erinnerung entfernt¦已移除提醒
Ergebnisse verbergen¦隐藏比分
Zeigt – : – statt der Ergebnisse beendeter Spiele¦已结束的比赛显示 – : – 而不是比分
OK: Spiel öffnen · Menü: Erinnern¦确定：打开比赛 · 菜单：提醒我
"""

val DictT262fPt = """
Nächste Spiele deiner Teams und Ligen¦Próximos jogos dos seus times e ligas
Sportsender jetzt¦Canais esportivos agora
Alle Sportsender¦Todos os canais esportivos
Kommende Sendungen¦Próximas transmissões
1 Sender¦1 canal
{#0} Sender¦{#0} canais
gegen¦contra
bei¦na casa do
Keine Teams für diese Sportart¦Nenhum time para este esporte
Erinnerung¦Lembrete
Erinnerung gesetzt¦Lembrete definido
Erinnerung entfernt¦Lembrete removido
Ergebnisse verbergen¦Ocultar resultados
Zeigt – : – statt der Ergebnisse beendeter Spiele¦Mostra – : – em vez do resultado dos jogos encerrados
OK: Spiel öffnen · Menü: Erinnern¦OK: abrir jogo · Menu: lembrar
"""

val DictT262fHe = """
Nächste Spiele deiner Teams und Ligen¦המשחקים הבאים של הקבוצות והליגות שלך
Sportsender jetzt¦ערוצי ספורט עכשיו
Alle Sportsender¦כל ערוצי הספורט
Kommende Sendungen¦שידורים קרובים
1 Sender¦ערוץ אחד
{#0} Sender¦{#0} ערוצים
gegen¦נגד
bei¦אצל
Keine Teams für diese Sportart¦אין קבוצות לענף זה
Erinnerung¦תזכורת
Erinnerung gesetzt¦התזכורת נקבעה
Erinnerung entfernt¦התזכורת הוסרה
Ergebnisse verbergen¦הסתר תוצאות
Zeigt – : – statt der Ergebnisse beendeter Spiele¦מציג – : – במקום תוצאות של משחקים שהסתיימו
OK: Spiel öffnen · Menü: Erinnern¦אישור: פתח משחק · תפריט: הזכר לי
"""

val DictT262fUk = """
Nächste Spiele deiner Teams und Ligen¦Наступні матчі твоїх команд і ліг
Sportsender jetzt¦Спортивні канали зараз
Alle Sportsender¦Усі спортивні канали
Kommende Sendungen¦Найближчі трансляції
1 Sender¦1 канал
{#0} Sender¦{#0} каналів
gegen¦проти
bei¦у
Keine Teams für diese Sportart¦Немає команд для цього виду спорту
Erinnerung¦Нагадування
Erinnerung gesetzt¦Нагадування встановлено
Erinnerung entfernt¦Нагадування видалено
Ergebnisse verbergen¦Приховати результати
Zeigt – : – statt der Ergebnisse beendeter Spiele¦Показує – : – замість результатів завершених матчів
OK: Spiel öffnen · Menü: Erinnern¦OK: відкрити матч · Меню: нагадати
"""
