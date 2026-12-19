package com.ipvio.stream

// T-262g: texts of the Sports Hub Archive tab. Format as in DictT262f: main block de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other
// languages in their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is
// the translation key (CLAUDE.md section 5). The tab name and the badge reuse the existing key "Archiv".

/** Registers the rows of T-262g and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT262gTexts() {
    I18nCore.load(DictT262g)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT262gNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT262gAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT262gPl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT262gZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT262gPt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT262gHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT262gUk)
}

val DictT262g = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK: play from the start · Only games on channels with an archive¦OK: Baştan oynat · Yalnızca arşivi olan kanallardaki maçlar¦OK: reproduciraj od početka · Samo utakmice na kanalima s arhivom¦OK: reproduciraj od početka · Samo utakmice na kanalima s arhivom¦OK: пусти од почетка · Само утакмице на каналима са архивом¦OK: reproducir desde el principio · Solo partidos en canales con archivo¦OK : lire depuis le début · Uniquement les matchs sur des chaînes avec archive¦OK: riproduci dall'inizio · Solo partite sui canali con archivio
Keine Spiele im Archiv¦No games in the archive¦Arşivde maç yok¦Nema utakmica u arhivi¦Nema utakmica u arhivi¦Нема утакмица у архиви¦No hay partidos en el archivo¦Aucun match dans l'archive¦Nessuna partita in archivio
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦Finished games appear here when their broadcast is listed in the TV guide of a channel with an archive. Whether there is an archive and how far back it goes is decided by your provider.¦Biten maçlar, yayınları arşivi olan bir kanalın TV rehberinde yer aldığında burada görünür. Arşivin olup olmadığını ve ne kadar geriye gittiğini sağlayıcın belirler.¦Završene utakmice se pojavljuju ovdje kada je njihov prijenos naveden u TV vodiču kanala s arhivom. Postoji li arhiva i koliko unazad seže, određuje tvoj pružatelj usluge.¦Završene utakmice pojavljuju se ovdje kada je njihov prijenos naveden u TV vodiču kanala s arhivom. Postoji li arhiva i koliko unatrag seže, određuje tvoj pružatelj usluge.¦Завршене утакмице се појављују овде када је њихов пренос наведен у ТВ водичу канала са архивом. Да ли постоји архива и колико уназад сеже, одређује твој провајдер.¦Los partidos terminados aparecen aquí cuando su emisión figura en la guía de TV de un canal con archivo. Tu proveedor decide si hay archivo y hasta cuándo llega.¦Les matchs terminés apparaissent ici lorsque leur diffusion figure dans le guide TV d'une chaîne avec archive. C'est ton fournisseur qui décide s'il y a une archive et jusqu'où elle remonte.¦Le partite finite compaiono qui quando la loro trasmissione è nella guida TV di un canale con archivio. Se esiste un archivio e quanto indietro arriva lo decide il tuo fornitore.
Suche im Archiv …¦Searching the archive …¦Arşivde aranıyor …¦Pretraga arhive …¦Pretraživanje arhive …¦Претрага архиве …¦Buscando en el archivo …¦Recherche dans l'archive …¦Ricerca nell'archivio …
"""

val DictT262gNl = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK: vanaf het begin afspelen · Alleen wedstrijden op zenders met archief
Keine Spiele im Archiv¦Geen wedstrijden in het archief
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦Afgelopen wedstrijden verschijnen hier als hun uitzending in de tv-gids van een zender met archief staat. Of er een archief is en hoe ver het teruggaat, bepaalt je aanbieder.
Suche im Archiv …¦Zoeken in het archief …
"""

val DictT262gAr = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK: التشغيل من البداية · المباريات على القنوات ذات الأرشيف فقط
Keine Spiele im Archiv¦لا توجد مباريات في الأرشيف
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦تظهر المباريات المنتهية هنا عندما يكون بثها مدرجًا في دليل التلفزيون لقناة ذات أرشيف. مزوّد الخدمة هو من يحدد وجود الأرشيف ومدى رجوعه إلى الوراء.
Suche im Archiv …¦جارٍ البحث في الأرشيف …
"""

val DictT262gPl = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK: odtwórz od początku · Tylko mecze na kanałach z archiwum
Keine Spiele im Archiv¦Brak meczów w archiwum
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦Zakończone mecze pojawiają się tutaj, gdy ich transmisja jest w programie TV kanału z archiwum. To, czy archiwum istnieje i jak daleko sięga wstecz, określa Twój dostawca.
Suche im Archiv …¦Szukanie w archiwum …
"""

val DictT262gZh = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK:从头播放 · 仅显示有回看的频道上的比赛
Keine Spiele im Archiv¦回看中没有比赛
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦当比赛的转播出现在带回看的频道的电视节目表中时,已结束的比赛会显示在这里。是否有回看以及可回看多久由你的服务商决定。
Suche im Archiv …¦正在回看中搜索 …
"""

val DictT262gPt = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK: reproduzir desde o início · Apenas jogos em canais com arquivo
Keine Spiele im Archiv¦Nenhum jogo no arquivo
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦Os jogos terminados aparecem aqui quando a transmissão consta do guia de TV de um canal com arquivo. O teu fornecedor decide se há arquivo e até onde recua.
Suche im Archiv …¦A pesquisar no arquivo …
"""

val DictT262gHe = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK: הפעלה מההתחלה · רק משחקים בערוצים עם ארכיון
Keine Spiele im Archiv¦אין משחקים בארכיון
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦משחקים שהסתיימו מופיעים כאן כשהשידור שלהם מופיע במדריך הטלוויזיה של ערוץ עם ארכיון. הספק שלך קובע אם יש ארכיון ועד כמה הוא חוזר אחורה.
Suche im Archiv …¦מחפש בארכיון …
"""

val DictT262gUk = """
OK: von Anfang abspielen · Nur Spiele auf Sendern mit Archiv¦OK: відтворити з початку · Лише матчі на каналах з архівом
Keine Spiele im Archiv¦Немає матчів в архіві
Beendete Spiele erscheinen hier, wenn ihre Sendung im TV-Programm eines Senders mit Archiv steht. Ob es ein Archiv gibt und wie weit es zurückreicht, bestimmt dein Anbieter.¦Завершені матчі з'являються тут, коли їхня трансляція є в телепрограмі каналу з архівом. Чи є архів і наскільки далеко він сягає, визначає твій провайдер.
Suche im Archiv …¦Пошук в архіві …
"""
