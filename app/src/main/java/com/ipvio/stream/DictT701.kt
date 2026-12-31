package com.ipvio.stream

// T-701: reminders set by words (#614).
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT701. Called once at app start (see Lang.kt). */
fun loadT701Texts() {
    I18nCore.load(DictT701)
}

val DictT701 = """
Vorausschau¦Look ahead¦İleriye bakış¦Gledanje unaprijed¦Gledanje unaprijed¦Гледање унапред¦Antelación¦Période à l’avance¦Anticipo¦Vooruitkijken¦مدى البحث القادم¦Zakres w przód¦提前搜索范围¦Antecedência¦טווח קדימה¦Період наперед
So weit im Voraus werden Erinnerungen gesetzt.¦Reminders are set this far ahead.¦Hatırlatmalar bu kadar önceden kurulur.¦Podsjetnici se postavljaju ovoliko unaprijed.¦Podsjetnici se postavljaju ovoliko unaprijed.¦Подсетници се постављају оволико унапред.¦Los recordatorios se ponen con esta antelación.¦Les rappels sont créés jusqu’à cette échéance.¦I promemoria vengono impostati con questo anticipo.¦Herinneringen worden zo ver vooruit ingesteld.¦تُضبط التذكيرات بهذا المدى مسبقًا.¦Przypomnienia są ustawiane z takim wyprzedzeniem.¦提前这么长时间设置提醒。¦Os lembretes são criados com essa antecedência.¦התזכורות מוגדרות עד טווח זה.¦Нагадування ставляться на такий час наперед.
Auch in Beschreibungen suchen¦Also search descriptions¦Açıklamalarda da ara¦Traži i u opisima¦Traži i u opisima¦Тражи и у описима¦Buscar también en las descripciones¦Chercher aussi dans les descriptions¦Cerca anche nelle descrizioni¦Ook in beschrijvingen zoeken¦البحث في الأوصاف أيضًا¦Szukaj też w opisach¦同时搜索简介¦Buscar também nas descrições¦חיפוש גם בתיאורים¦Шукати також в описах
"""
