package com.ipvio.stream

// T-153: own TV guide (several XMLTV addresses, guide first or as fallback, guide logos, own guide channel per channel).
// Main block format: German key ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it. Column blocks: German key ¦ translation (nl, ar, pl, zh, pt, he).
// Drafted by the assistant; not yet checked by native speakers (queue D3 / maintainer review).

val DictT153 = """
TV-Guide wählen …¦Choose TV guide …¦TV rehberi seç …¦Odaberi TV vodič …¦Odaberi TV vodič …¦Izaberi TV vodič …¦Elegir guía de TV …¦Choisir un guide TV …¦Scegli guida TV …
TV-Guide wählen (eigene Wahl) …¦Choose TV guide (own choice) …¦TV rehberi seç (kendi seçimin) …¦Odaberi TV vodič (vlastiti izbor) …¦Odaberi TV vodič (vlastiti izbor) …¦Izaberi TV vodič (sopstveni izbor) …¦Elegir guía de TV (elección propia) …¦Choisir un guide TV (choix personnel) …¦Scegli guida TV (scelta personale) …
TV-Guide wählen¦Choose TV guide¦TV rehberi seç¦Odaberi TV vodič¦Odaberi TV vodič¦Izaberi TV vodič¦Elegir guía de TV¦Choisir un guide TV¦Scegli guida TV
TV-Guide gespeichert, wird neu geladen …¦TV guide saved, loading again …¦TV rehberi kaydedildi, yeniden yükleniyor …¦TV vodič je spremljen, ponovo se učitava …¦TV vodič je spremljen, ponovno se učitava …¦TV vodič je sačuvan, ponovo se učitava …¦Guía de TV guardada, se vuelve a cargar …¦Guide TV enregistré, rechargement en cours …¦Guida TV salvata, ricaricamento in corso …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦Choose the channel of your TV guide whose program and logo this channel should show. The name may be different.¦TV rehberinden, programını ve logosunu bu kanalın göstermesini istediğin kanalı seç. Ad farklı olabilir.¦Odaberi kanal iz svog TV vodiča čiji program i logo ovaj kanal treba prikazivati. Naziv može biti drugačiji.¦Odaberi kanal iz svog TV vodiča čiji program i logotip ovaj kanal treba prikazivati. Naziv može biti drugačiji.¦Izaberi kanal iz svog TV vodiča čiji program i logo ovaj kanal treba da prikazuje. Naziv može biti drugačiji.¦Elige el canal de tu guía de TV cuya programación y logo debe mostrar este canal. El nombre puede ser distinto.¦Choisissez la chaîne de votre guide TV dont le programme et le logo doivent s'afficher pour cette chaîne. Le nom peut être différent.¦Scegli il canale della tua guida TV di cui questo canale deve mostrare programma e logo. Il nome può essere diverso.
Sender im TV-Guide suchen¦Search channels in the TV guide¦TV rehberinde kanal ara¦Traži kanale u TV vodiču¦Traži kanale u TV vodiču¦Traži kanale u TV vodiču¦Buscar canales en la guía de TV¦Rechercher des chaînes dans le guide TV¦Cerca canali nella guida TV
tvg-id oder Name, wie bisher¦tvg-id or name, as before¦tvg-id veya ad, eskisi gibi¦tvg-id ili naziv, kao i do sada¦tvg-id ili naziv, kao dosad¦tvg-id ili naziv, kao do sada¦tvg-id o nombre, como hasta ahora¦tvg-id ou nom, comme avant¦tvg-id o nome, come finora
Kein TV-Guide¦No TV guide¦TV rehberi yok¦Bez TV vodiča¦Bez TV vodiča¦Bez TV vodiča¦Sin guía de TV¦Aucun guide TV¦Nessuna guida TV
Nur das Programm des Anbieters¦Only the provider's program¦Yalnızca sağlayıcının programı¦Samo program pružatelja usluge¦Samo program davatelja usluge¦Samo program provajdera¦Solo la programación del proveedor¦Uniquement le programme du fournisseur¦Solo il programma del fornitore
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦No channel list yet: reload the TV guide once under Settings > Live TV.¦Henüz kanal listesi yok: TV rehberini Ayarlar > Canlı TV altında bir kez yeniden yükle.¦Još nema popisa kanala: jednom ponovo učitaj TV vodič u Postavke > Live TV.¦Još nema popisa kanala: jednom ponovno učitaj TV vodič u Postavke > Live TV.¦Još nema spiska kanala: jednom ponovo učitaj TV vodič u Podešavanja > Live TV.¦Aún no hay lista de canales: vuelve a cargar la guía de TV una vez en Ajustes > TV en directo.¦Pas encore de liste de chaînes : rechargez une fois le guide TV dans Réglages > TV en direct.¦Ancora nessun elenco canali: ricarica una volta la guida TV in Impostazioni > TV in diretta.
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦Several own XMLTV addresses: separate them with spaces.¦Birden fazla kendi XMLTV adresi: boşlukla ayır.¦Više vlastitih XMLTV adresa: odvoji ih razmakom.¦Više vlastitih XMLTV adresa: odvoji ih razmakom.¦Više sopstvenih XMLTV adresa: razdvoj ih razmakom.¦Varias direcciones XMLTV propias: sepáralas con espacios.¦Plusieurs adresses XMLTV personnelles : séparez-les par des espaces.¦Più indirizzi XMLTV personali: separali con uno spazio.
Eigenen TV-Guide zuerst verwenden¦Use my own TV guide first¦Önce kendi TV rehberimi kullan¦Prvo koristi moj TV vodič¦Prvo koristi moj TV vodič¦Prvo koristi moj TV vodič¦Usar primero mi propia guía de TV¦Utiliser d'abord mon propre guide TV¦Usa prima la mia guida TV
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦Off: the provider's program first, your TV guide only fills the gaps. On: your TV guide first.¦Kapalı: önce sağlayıcının programı, TV rehberin yalnızca boşlukları doldurur. Açık: önce TV rehberin.¦Isključeno: prvo program pružatelja usluge, tvoj TV vodič samo popunjava praznine. Uključeno: prvo tvoj TV vodič.¦Isključeno: prvo program davatelja usluge, tvoj TV vodič samo popunjava praznine. Uključeno: prvo tvoj TV vodič.¦Isključeno: prvo program provajdera, tvoj TV vodič samo popunjava praznine. Uključeno: prvo tvoj TV vodič.¦Desactivado: primero la programación del proveedor, tu guía de TV solo rellena los huecos. Activado: primero tu guía de TV.¦Désactivé : d'abord le programme du fournisseur, votre guide TV ne comble que les lacunes. Activé : d'abord votre guide TV.¦Disattivato: prima il programma del fornitore, la tua guida TV riempie solo i vuoti. Attivato: prima la tua guida TV.
Logos aus dem TV-Guide bevorzugen¦Prefer logos from the TV guide¦TV rehberindeki logoları tercih et¦Preferiraj logotipe iz TV vodiča¦Preferiraj logotipe iz TV vodiča¦Daj prednost logotipima iz TV vodiča¦Preferir los logos de la guía de TV¦Privilégier les logos du guide TV¦Preferisci i loghi della guida TV
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦Off: logos from the TV guide only for channels without their own logo. On: always the logo from the TV guide when there is one.¦Kapalı: TV rehberindeki logolar yalnızca kendi logosu olmayan kanallar için. Açık: varsa her zaman TV rehberindeki logo.¦Isključeno: logotipi iz TV vodiča samo za kanale bez vlastitog logotipa. Uključeno: uvijek logotip iz TV vodiča, ako postoji.¦Isključeno: logotipi iz TV vodiča samo za kanale bez vlastitog logotipa. Uključeno: uvijek logotip iz TV vodiča, ako postoji.¦Isključeno: logotipi iz TV vodiča samo za kanale bez sopstvenog logotipa. Uključeno: uvek logotip iz TV vodiča, ako postoji.¦Desactivado: logos de la guía de TV solo para canales sin logo propio. Activado: siempre el logo de la guía de TV, si existe.¦Désactivé : logos du guide TV uniquement pour les chaînes sans logo propre. Activé : toujours le logo du guide TV, s'il y en a un.¦Disattivato: loghi della guida TV solo per i canali senza logo proprio. Attivato: sempre il logo della guida TV, se presente.
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦Wrong or missing program? Hold OK on the channel > "Choose TV guide …" and pick the matching channel of the TV guide, even if its name is different.¦Yanlış veya eksik program mı? Kanalda OK tuşunu basılı tut > "TV rehberi seç …" ve adı farklı olsa bile TV rehberinden uygun kanalı seç.¦Pogrešan ili nedostaje program? Na kanalu drži pritisnut OK > "Odaberi TV vodič …" i odaberi odgovarajući kanal iz TV vodiča, čak i ako je naziv drugačiji.¦Pogrešan program ili ga nema? Na kanalu drži pritisnut OK > "Odaberi TV vodič …" i odaberi odgovarajući kanal iz TV vodiča, čak i ako je naziv drugačiji.¦Pogrešan program ili ga nema? Na kanalu drži pritisnut OK > "Izaberi TV vodič …" i izaberi odgovarajući kanal iz TV vodiča, čak i ako je naziv drugačiji.¦¿Programación incorrecta o ausente? Mantén pulsado OK en el canal > "Elegir guía de TV …" y elige el canal correspondiente de la guía de TV, aunque el nombre sea distinto.¦Programme erroné ou manquant ? Maintenez OK sur la chaîne > « Choisir un guide TV … » et choisissez la chaîne correspondante du guide TV, même si le nom est différent.¦Programma sbagliato o mancante? Tieni premuto OK sul canale > "Scegli guida TV …" e scegli il canale corrispondente della guida TV, anche se il nome è diverso.
"""

val DictT153Nl = """
TV-Guide wählen …¦TV-gids kiezen …
TV-Guide wählen (eigene Wahl) …¦TV-gids kiezen (eigen keuze) …
TV-Guide wählen¦TV-gids kiezen
TV-Guide gespeichert, wird neu geladen …¦TV-gids opgeslagen, wordt opnieuw geladen …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦Kies de zender uit je TV-gids waarvan het programma en logo bij deze zender moeten worden getoond. De naam mag anders zijn.
Sender im TV-Guide suchen¦Zenders zoeken in de TV-gids
tvg-id oder Name, wie bisher¦tvg-id of naam, zoals voorheen
Kein TV-Guide¦Geen TV-gids
Nur das Programm des Anbieters¦Alleen het programma van de aanbieder
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦Nog geen zenderlijst: laad de TV-gids één keer opnieuw via Instellingen > Live-tv.
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦Meerdere eigen XMLTV-adressen: scheid ze met spaties.
Eigenen TV-Guide zuerst verwenden¦Eerst mijn eigen TV-gids gebruiken
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦Uit: eerst het programma van de aanbieder, je TV-gids vult alleen de gaten. Aan: eerst je TV-gids.
Logos aus dem TV-Guide bevorzugen¦Logo's uit de TV-gids verkiezen
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦Uit: logo's uit de TV-gids alleen voor zenders zonder eigen logo. Aan: altijd het logo uit de TV-gids, als er een is.
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦Verkeerd of ontbrekend programma? Houd OK ingedrukt op de zender > "TV-gids kiezen …" en kies de bijpassende zender uit de TV-gids, ook als de naam anders is.
"""

val DictT153Ar = """
TV-Guide wählen …¦اختيار دليل التلفاز …
TV-Guide wählen (eigene Wahl) …¦اختيار دليل التلفاز (اختيار خاص) …
TV-Guide wählen¦اختيار دليل التلفاز
TV-Guide gespeichert, wird neu geladen …¦تم حفظ دليل التلفاز، جارٍ إعادة التحميل …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦اختر القناة من دليل التلفاز التي يجب أن تعرض هذه القناة برنامجها وشعارها. يمكن أن يكون الاسم مختلفًا.
Sender im TV-Guide suchen¦البحث عن القنوات في دليل التلفاز
tvg-id oder Name, wie bisher¦tvg-id أو الاسم، كما كان سابقًا
Kein TV-Guide¦بدون دليل تلفاز
Nur das Programm des Anbieters¦برنامج المزوّد فقط
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦لا توجد قائمة قنوات بعد: أعد تحميل دليل التلفاز مرة واحدة من الإعدادات > البث المباشر.
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦عدة عناوين XMLTV خاصة: افصل بينها بمسافات.
Eigenen TV-Guide zuerst verwenden¦استخدام دليل التلفاز الخاص بي أولًا
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦متوقف: برنامج المزوّد أولًا، ودليل التلفاز الخاص بك يملأ الفراغات فقط. مفعّل: دليل التلفاز الخاص بك أولًا.
Logos aus dem TV-Guide bevorzugen¦تفضيل الشعارات من دليل التلفاز
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦متوقف: شعارات دليل التلفاز فقط للقنوات التي لا تملك شعارًا خاصًا. مفعّل: دائمًا شعار دليل التلفاز إن وُجد.
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦برنامج خاطئ أو مفقود؟ اضغط مطوّلًا على OK على القناة > «اختيار دليل التلفاز …» واختر القناة المناسبة من دليل التلفاز، حتى لو كان الاسم مختلفًا.
"""

val DictT153Pl = """
TV-Guide wählen …¦Wybierz program TV …
TV-Guide wählen (eigene Wahl) …¦Wybierz program TV (własny wybór) …
TV-Guide wählen¦Wybierz program TV
TV-Guide gespeichert, wird neu geladen …¦Program TV zapisany, trwa ponowne wczytywanie …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦Wybierz kanał ze swojego programu TV, którego program i logo ma pokazywać ten kanał. Nazwa może być inna.
Sender im TV-Guide suchen¦Szukaj kanałów w programie TV
tvg-id oder Name, wie bisher¦tvg-id lub nazwa, jak dotychczas
Kein TV-Guide¦Brak programu TV
Nur das Programm des Anbieters¦Tylko program dostawcy
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦Nie ma jeszcze listy kanałów: wczytaj program TV ponownie w Ustawienia > TV na żywo.
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦Kilka własnych adresów XMLTV: oddziel je spacjami.
Eigenen TV-Guide zuerst verwenden¦Najpierw używaj mojego programu TV
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦Wyłączone: najpierw program dostawcy, Twój program TV tylko uzupełnia luki. Włączone: najpierw Twój program TV.
Logos aus dem TV-Guide bevorzugen¦Preferuj logo z programu TV
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦Wyłączone: logo z programu TV tylko dla kanałów bez własnego logo. Włączone: zawsze logo z programu TV, jeśli jest dostępne.
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦Zły lub brakujący program? Przytrzymaj OK na kanale > „Wybierz program TV …” i wybierz odpowiedni kanał z programu TV, nawet jeśli nazwa jest inna.
"""

val DictT153Zh = """
TV-Guide wählen …¦选择节目单 …
TV-Guide wählen (eigene Wahl) …¦选择节目单（自行选择）…
TV-Guide wählen¦选择节目单
TV-Guide gespeichert, wird neu geladen …¦节目单已保存，正在重新加载 …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦从你的节目单中选择应让此频道显示其节目和台标的频道。名称可以不同。
Sender im TV-Guide suchen¦在节目单中搜索频道
tvg-id oder Name, wie bisher¦tvg-id 或名称，与以前相同
Kein TV-Guide¦无节目单
Nur das Programm des Anbieters¦仅使用提供商的节目
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦还没有频道列表：请在 设置 > 直播电视 中重新加载一次节目单。
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦多个自定义 XMLTV 地址：用空格分隔。
Eigenen TV-Guide zuerst verwenden¦优先使用我自己的节目单
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦关：优先使用提供商的节目，你的节目单只补充空缺。开：优先使用你的节目单。
Logos aus dem TV-Guide bevorzugen¦优先使用节目单中的台标
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦关：仅为没有自带台标的频道使用节目单中的台标。开：只要有，就始终使用节目单中的台标。
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦节目错误或缺失？在频道上长按 OK > “选择节目单 …”，然后从节目单中选择匹配的频道，即使名称不同也可以。
"""

val DictT153Pt = """
TV-Guide wählen …¦Escolher guia de TV …
TV-Guide wählen (eigene Wahl) …¦Escolher guia de TV (escolha própria) …
TV-Guide wählen¦Escolher guia de TV
TV-Guide gespeichert, wird neu geladen …¦Guia de TV salvo, recarregando …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦Escolha o canal do seu guia de TV cuja programação e logotipo este canal deve mostrar. O nome pode ser diferente.
Sender im TV-Guide suchen¦Pesquisar canais no guia de TV
tvg-id oder Name, wie bisher¦tvg-id ou nome, como antes
Kein TV-Guide¦Sem guia de TV
Nur das Programm des Anbieters¦Somente a programação do provedor
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦Ainda não há lista de canais: recarregue o guia de TV uma vez em Configurações > TV ao Vivo.
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦Vários endereços XMLTV próprios: separe-os com espaços.
Eigenen TV-Guide zuerst verwenden¦Usar primeiro meu próprio guia de TV
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦Desligado: primeiro a programação do provedor, seu guia de TV apenas preenche as lacunas. Ligado: primeiro seu guia de TV.
Logos aus dem TV-Guide bevorzugen¦Preferir os logotipos do guia de TV
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦Desligado: logotipos do guia de TV apenas para canais sem logotipo próprio. Ligado: sempre o logotipo do guia de TV, se houver.
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦Programação errada ou ausente? Mantenha OK pressionado no canal > "Escolher guia de TV …" e escolha o canal correspondente do guia de TV, mesmo que o nome seja diferente.
"""

val DictT153He = """
TV-Guide wählen …¦בחירת מדריך שידורים …
TV-Guide wählen (eigene Wahl) …¦בחירת מדריך שידורים (בחירה עצמית) …
TV-Guide wählen¦בחירת מדריך שידורים
TV-Guide gespeichert, wird neu geladen …¦מדריך השידורים נשמר, נטען מחדש …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦בחר את הערוץ ממדריך השידורים שלך שהתוכניות והלוגו שלו יוצגו בערוץ הזה. השם יכול להיות שונה.
Sender im TV-Guide suchen¦חיפוש ערוצים במדריך השידורים
tvg-id oder Name, wie bisher¦tvg-id או שם, כמו עד עכשיו
Kein TV-Guide¦ללא מדריך שידורים
Nur das Programm des Anbieters¦רק תוכניות הספק
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦אין עדיין רשימת ערוצים: טען מחדש את מדריך השידורים פעם אחת ב"הגדרות > שידור חי".
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦כמה כתובות XMLTV משלך: הפרד ביניהן ברווחים.
Eigenen TV-Guide zuerst verwenden¦להשתמש קודם במדריך השידורים שלי
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦כבוי: קודם תוכניות הספק, מדריך השידורים שלך ממלא רק את החסרים. פועל: קודם מדריך השידורים שלך.
Logos aus dem TV-Guide bevorzugen¦להעדיף לוגואים ממדריך השידורים
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦כבוי: לוגואים ממדריך השידורים רק לערוצים ללא לוגו משלהם. פועל: תמיד הלוגו ממדריך השידורים, אם יש.
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦תוכנית שגויה או חסרה? החזק OK על הערוץ > "בחירת מדריך שידורים …" ובחר את הערוץ המתאים ממדריך השידורים, גם אם השם שונה.
"""
