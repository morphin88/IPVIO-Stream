package com.ipvio.stream

// T-403: texts of the eight tabs of the Sports Hub and of "All sports channels". de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other
// languages in their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the
// translation key (CLAUDE.md section 5).

/** Registers the rows of T-403 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT403Texts() {
    I18nCore.load(DictT403)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT403Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT403Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT403Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT403Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT403Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT403He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT403Uk)
}

val DictT403 = """
Reiter des Sports Hub¦Sports Hub tabs¦Sports Hub sekmeleri¦Kartice Sports Huba¦Kartice Sports Huba¦Kartice Sports Huba¦Pestañas del Sports Hub¦Onglets du Sports Hub¦Schede di Sports Hub
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦Hide the tabs you do not need. At least one tab always stays.¦İhtiyacın olmayan sekmeleri gizle. En az bir sekme her zaman kalır.¦Sakrij kartice koje ti ne trebaju. Barem jedna kartica uvijek ostaje.¦Sakrij kartice koje ti ne trebaju. Barem jedna kartica uvijek ostaje.¦Sakrij kartice koje ti ne trebaju. Bar jedna kartica uvek ostaje.¦Oculta las pestañas que no necesites. Siempre queda al menos una.¦Masque les onglets dont tu n’as pas besoin. Au moins un onglet reste toujours.¦Nascondi le schede che non ti servono. Ne resta sempre almeno una.
Start-Reiter¦Start tab¦Başlangıç sekmesi¦Početna kartica¦Početna kartica¦Početna kartica¦Pestaña inicial¦Onglet de départ¦Scheda iniziale
Reiter beim Öffnen¦Tab when opening¦Açılışta sekme¦Kartica pri otvaranju¦Kartica pri otvaranju¦Kartica pri otvaranju¦Pestaña al abrir¦Onglet à l’ouverture¦Scheda all’apertura
Kein Sender mit deinen Teams¦No channel with your teams¦Takımlarının olduğu kanal yok¦Nema kanala s tvojim timovima¦Nema programa s tvojim timovima¦Nema kanala sa tvojim timovima¦Ningún canal con tus equipos¦Aucune chaîne avec tes équipes¦Nessun canale con le tue squadre
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦Channels whose guide names one of your teams in the next 48 hours are listed here.¦Rehberinde önümüzdeki 48 saatte takımlarından biri geçen kanallar burada listelenir.¦Ovdje su kanali čiji program u narednih 48 sati spominje neki od tvojih timova.¦Ovdje su programi čiji raspored u sljedećih 48 sati spominje neki od tvojih timova.¦Ovde su kanali čiji program u narednih 48 sati pominje neki od tvojih timova.¦Aquí aparecen los canales cuya guía menciona uno de tus equipos en las próximas 48 horas.¦Ici figurent les chaînes dont le programme cite une de tes équipes dans les 48 prochaines heures.¦Qui trovi i canali la cui guida nomina una delle tue squadre nelle prossime 48 ore.
"""

val DictT403Nl = """
Reiter des Sports Hub¦Tabbladen van de Sports Hub
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦Verberg de tabbladen die je niet nodig hebt. Er blijft altijd minstens één tabblad over.
Start-Reiter¦Starttabblad
Reiter beim Öffnen¦Tabblad bij openen
Kein Sender mit deinen Teams¦Geen zender met je teams
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦Hier staan zenders waarvan de gids in de komende 48 uur een van je teams noemt.
"""

val DictT403Ar = """
Reiter des Sports Hub¦علامات تبويب Sports Hub
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦أخفِ علامات التبويب التي لا تحتاجها. تبقى علامة تبويب واحدة على الأقل دائمًا.
Start-Reiter¦علامة التبويب عند البدء
Reiter beim Öffnen¦علامة التبويب عند الفتح
Kein Sender mit deinen Teams¦لا توجد قناة تعرض فرقك
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦تظهر هنا القنوات التي يذكر دليلها أحد فرقك خلال الساعات الـ48 القادمة.
"""

val DictT403Pl = """
Reiter des Sports Hub¦Karty Sports Hub
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦Ukryj karty, których nie potrzebujesz. Co najmniej jedna karta zawsze zostaje.
Start-Reiter¦Karta startowa
Reiter beim Öffnen¦Karta po otwarciu
Kein Sender mit deinen Teams¦Brak kanału z twoimi drużynami
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦Tutaj są kanały, których program w ciągu najbliższych 48 godzin wymienia jedną z twoich drużyn.
"""

val DictT403Zh = """
Reiter des Sports Hub¦Sports Hub 标签页
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦隐藏不需要的标签页。至少保留一个标签页。
Start-Reiter¦起始标签页
Reiter beim Öffnen¦打开时的标签页
Kein Sender mit deinen Teams¦没有播出你球队的频道
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦这里列出节目单在未来 48 小时内提到你任一球队的频道。
"""

val DictT403Pt = """
Reiter des Sports Hub¦Separadores do Sports Hub
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦Oculta os separadores de que não precisas. Fica sempre pelo menos um.
Start-Reiter¦Separador inicial
Reiter beim Öffnen¦Separador ao abrir
Kein Sender mit deinen Teams¦Nenhum canal com as tuas equipas
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦Aqui aparecem os canais cujo guia menciona uma das tuas equipas nas próximas 48 horas.
"""

val DictT403He = """
Reiter des Sports Hub¦הלשוניות של Sports Hub
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦הסתר לשוניות שאינך צריך. לשונית אחת לפחות תמיד נשארת.
Start-Reiter¦לשונית פתיחה
Reiter beim Öffnen¦לשונית בעת הפתיחה
Kein Sender mit deinen Teams¦אין ערוץ עם הקבוצות שלך
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦כאן מופיעים ערוצים שלוח השידורים שלהם מזכיר אחת מהקבוצות שלך ב־48 השעות הקרובות.
"""

val DictT403Uk = """
Reiter des Sports Hub¦Вкладки Sports Hub
Blende Reiter aus, die du nicht brauchst. Mindestens ein Reiter bleibt immer.¦Приховайте вкладки, які вам не потрібні. Принаймні одна вкладка залишається завжди.
Start-Reiter¦Початкова вкладка
Reiter beim Öffnen¦Вкладка під час відкриття
Kein Sender mit deinen Teams¦Немає каналу з вашими командами
Hier stehen Sender, deren Programm in den nächsten 48 Stunden eines deiner Teams nennt.¦Тут канали, у програмі яких протягом наступних 48 годин згадується одна з ваших команд.
"""
