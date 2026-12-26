package com.ipvio.stream

// T-404: texts of "Customize Sports Hub". de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks (German key ¦
// text). Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-404 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT404Texts() {
    I18nCore.load(DictT404)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT404Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT404Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT404Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT404Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT404Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT404He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT404Uk)
}

val DictT404 = """
Sports Hub anpassen¦Customize Sports Hub¦Sports Hub’ı özelleştir¦Prilagodi Sports Hub¦Prilagodi Sports Hub¦Prilagodi Sports Hub¦Personalizar Sports Hub¦Personnaliser le Sports Hub¦Personalizza Sports Hub
Reiter¦Tabs¦Sekmeler¦Kartice¦Kartice¦Kartice¦Pestañas¦Onglets¦Schede
Abschnitte der Übersicht¦Overview sections¦Genel bakış bölümleri¦Odjeljci pregleda¦Odjeljci pregleda¦Odeljci pregleda¦Secciones del resumen¦Sections de l’aperçu¦Sezioni della panoramica
Topspiel¦Featured game¦Öne çıkan maç¦Istaknuta utakmica¦Istaknuta utakmica¦Istaknuta utakmica¦Partido destacado¦Match à la une¦Partita in evidenza
„Heute für dich“¦"Today for you"¦“Bugün senin için”¦„Danas za tebe“¦„Danas za tebe“¦„Danas za tebe“¦«Hoy para ti»¦« Aujourd’hui pour toi »¦«Oggi per te»
Dichte¦Density¦Yoğunluk¦Gustoća¦Gustoća¦Gustina¦Densidad¦Densité¦Densità
Wappen¦Crests¦Armalar¦Grbovi¦Grbovi¦Grbovi¦Escudos¦Écussons¦Stemmi
Sendername¦Channel name¦Kanal adı¦Naziv kanala¦Naziv programa¦Naziv kanala¦Nombre del canal¦Nom de la chaîne¦Nome del canale
Die Übersicht ist leer¦The overview is empty¦Genel bakış boş¦Pregled je prazan¦Pregled je prazan¦Pregled je prazan¦El resumen está vacío¦L’aperçu est vide¦La panoramica è vuota
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦Your sections are switched off or empty right now.¦Bölümlerin kapalı ya da şu anda boş.¦Tvoji odjeljci su isključeni ili trenutno prazni.¦Tvoji odjeljci su isključeni ili trenutačno prazni.¦Tvoji odeljci su isključeni ili trenutno prazni.¦Tus secciones están desactivadas o vacías ahora mismo.¦Tes sections sont désactivées ou vides pour le moment.¦Le tue sezioni sono disattivate o vuote al momento.
Die Vorschau zeigt Beispielspiele.¦The preview shows sample games.¦Önizleme örnek maçlar gösterir.¦Pregled prikazuje primjere utakmica.¦Pregled prikazuje primjere utakmica.¦Pregled prikazuje primere utakmica.¦La vista previa muestra partidos de ejemplo.¦L’aperçu montre des matchs d’exemple.¦L’anteprima mostra partite di esempio.
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦A tab at the top of the Sports Hub. Hiding it takes it out of the bar.¦Sports Hub’ın üstündeki sekme. Gizlenince çubuktan kalkar.¦Kartica na vrhu Sports Huba. Skrivanjem nestaje iz trake.¦Kartica na vrhu Sports Huba. Skrivanjem nestaje iz trake.¦Kartica na vrhu Sports Huba. Sakrivanjem nestaje iz trake.¦Pestaña en la parte superior del Sports Hub. Al ocultarla sale de la barra.¦Onglet en haut du Sports Hub. Le masquer le retire de la barre.¦Scheda in alto nel Sports Hub. Nascondendola sparisce dalla barra.
Versteckt: Der Reiter steht nicht in der Leiste.¦Hidden: this tab is not in the bar.¦Gizli: bu sekme çubukta yok.¦Skriveno: kartica nije u traci.¦Skriveno: kartica nije u traci.¦Sakriveno: kartica nije u traci.¦Oculta: la pestaña no está en la barra.¦Masqué : l’onglet n’est pas dans la barre.¦Nascosta: la scheda non è nella barra.
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦The Sports Hub opens on this tab.¦Sports Hub bu sekmeyle açılır.¦Sports Hub se otvara na ovoj kartici.¦Sports Hub se otvara na ovoj kartici.¦Sports Hub se otvara na ovoj kartici.¦El Sports Hub se abre en esta pestaña.¦Le Sports Hub s’ouvre sur cet onglet.¦Sports Hub si apre su questa scheda.
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦A section of the overview. It appears when there is something for it.¦Genel bakışın bir bölümü. İçerik olduğunda görünür.¦Odjeljak pregleda. Pojavljuje se kad ima sadržaja.¦Odjeljak pregleda. Pojavljuje se kad ima sadržaja.¦Odeljak pregleda. Pojavljuje se kad ima sadržaja.¦Sección del resumen. Aparece cuando hay algo que mostrar.¦Section de l’aperçu. Elle apparaît quand elle a du contenu.¦Sezione della panoramica. Appare quando c’è qualcosa da mostrare.
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦The "Overview" tab is hidden, so this section cannot be seen.¦“Genel bakış” sekmesi gizli, bu yüzden bu bölüm görünmez.¦Kartica „Pregled“ je skrivena, zato se ovaj odjeljak ne vidi.¦Kartica „Pregled“ je skrivena, zato se ovaj odjeljak ne vidi.¦Kartica „Pregled“ je sakrivena, zato se ovaj odeljak ne vidi.¦La pestaña «Resumen» está oculta, así que esta sección no se ve.¦L’onglet « Aperçu » est masqué, cette section n’est donc pas visible.¦La scheda «Panoramica» è nascosta, quindi questa sezione non si vede.
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦Your teams’ games beside the featured game. Off: the featured game takes the full width.¦Takımlarının maçları öne çıkan maçın yanında. Kapalıyken öne çıkan maç tüm genişliği kaplar.¦Utakmice tvojih timova pored istaknute utakmice. Isključeno: istaknuta utakmica zauzima cijelu širinu.¦Utakmice tvojih timova pored istaknute utakmice. Isključeno: istaknuta utakmica zauzima cijelu širinu.¦Utakmice tvojih timova pored istaknute utakmice. Isključeno: istaknuta utakmica zauzima celu širinu.¦Los partidos de tus equipos junto al destacado. Desactivado: el destacado ocupa todo el ancho.¦Les matchs de tes équipes à côté du match à la une. Désactivé : celui-ci prend toute la largeur.¦Le partite delle tue squadre accanto a quella in evidenza. Off: quella in evidenza usa tutta la larghezza.
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦Size of tabs, game lines and text in the Sports Hub. "Compact" shows the most at a glance.¦Sports Hub’daki sekme, maç satırı ve yazı boyutu. “Kompakt” bir bakışta en çoğunu gösterir.¦Veličina kartica, redova utakmica i slova u Sports Hubu. „Kompaktno“ prikazuje najviše odjednom.¦Veličina kartica, redaka utakmica i slova u Sports Hubu. „Kompaktno“ prikazuje najviše odjednom.¦Veličina kartica, redova utakmica i slova u Sports Hubu. „Kompaktno“ prikazuje najviše odjednom.¦Tamaño de pestañas, líneas de partidos y texto en el Sports Hub. «Compacto» muestra más de un vistazo.¦Taille des onglets, des lignes de match et du texte dans le Sports Hub. « Compact » en montre le plus d’un coup d’œil.¦Dimensione di schede, righe delle partite e testo nel Sports Hub. «Compatto» mostra di più a colpo d’occhio.
Was in einer Spielzeile steht.¦What a game line shows.¦Maç satırında gösterilenler.¦Šta stoji u redu utakmice.¦Što stoji u retku utakmice.¦Šta stoji u redu utakmice.¦Lo que muestra cada línea de partido.¦Ce qu’affiche une ligne de match.¦Cosa mostra una riga di partita.
"""

val DictT404Nl = """
Sports Hub anpassen¦Sports Hub aanpassen
Reiter¦Tabbladen
Abschnitte der Übersicht¦Onderdelen van het overzicht
Topspiel¦Topwedstrijd
„Heute für dich“¦„Vandaag voor jou”
Dichte¦Dichtheid
Wappen¦Clublogo’s
Sendername¦Zendernaam
Die Übersicht ist leer¦Het overzicht is leeg
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦Je onderdelen staan uit of zijn nu leeg.
Die Vorschau zeigt Beispielspiele.¦Het voorbeeld toont voorbeeldwedstrijden.
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦Tabblad bovenaan in de Sports Hub. Verbergen haalt het uit de balk.
Versteckt: Der Reiter steht nicht in der Leiste.¦Verborgen: dit tabblad staat niet in de balk.
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦De Sports Hub opent op dit tabblad.
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦Onderdeel van het overzicht. Het verschijnt als er iets voor is.
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦Het tabblad „Overzicht” is verborgen, daarom is dit onderdeel niet te zien.
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦De wedstrijden van je teams naast de topwedstrijd. Uit: de topwedstrijd gebruikt de hele breedte.
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦Grootte van tabbladen, wedstrijdregels en tekst in de Sports Hub. „Compact” toont het meest in één oogopslag.
Was in einer Spielzeile steht.¦Wat in een wedstrijdregel staat.
"""

val DictT404Ar = """
Sports Hub anpassen¦تخصيص Sports Hub
Reiter¦علامات التبويب
Abschnitte der Übersicht¦أقسام النظرة العامة
Topspiel¦مباراة القمة
„Heute für dich“¦«اليوم لك»
Dichte¦الكثافة
Wappen¦الشعارات
Sendername¦اسم القناة
Die Übersicht ist leer¦النظرة العامة فارغة
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦أقسامك متوقفة أو فارغة الآن.
Die Vorschau zeigt Beispielspiele.¦تعرض المعاينة مباريات تجريبية.
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦علامة تبويب أعلى Sports Hub. إخفاؤها يزيلها من الشريط.
Versteckt: Der Reiter steht nicht in der Leiste.¦مخفية: علامة التبويب ليست في الشريط.
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦يفتح Sports Hub على علامة التبويب هذه.
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦قسم من النظرة العامة. يظهر عندما يوجد ما يعرضه.
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦علامة التبويب «نظرة عامة» مخفية، لذا لا يظهر هذا القسم.
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦مباريات فرقك بجانب مباراة القمة. عند الإيقاف تشغل مباراة القمة العرض كله.
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦حجم علامات التبويب وأسطر المباريات والنص في Sports Hub. «مضغوط» يعرض أكبر قدر في لمحة.
Was in einer Spielzeile steht.¦ما يظهر في سطر المباراة.
"""

val DictT404Pl = """
Sports Hub anpassen¦Dostosuj Sports Hub
Reiter¦Karty
Abschnitte der Übersicht¦Sekcje przeglądu
Topspiel¦Mecz dnia
„Heute für dich“¦„Dziś dla ciebie”
Dichte¦Gęstość
Wappen¦Herby
Sendername¦Nazwa kanału
Die Übersicht ist leer¦Przegląd jest pusty
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦Twoje sekcje są wyłączone lub teraz puste.
Die Vorschau zeigt Beispielspiele.¦Podgląd pokazuje przykładowe mecze.
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦Karta u góry Sports Hub. Ukrycie usuwa ją z paska.
Versteckt: Der Reiter steht nicht in der Leiste.¦Ukryta: tej karty nie ma na pasku.
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦Sports Hub otwiera się na tej karcie.
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦Sekcja przeglądu. Pojawia się, gdy jest co pokazać.
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦Karta „Przegląd” jest ukryta, więc ta sekcja nie jest widoczna.
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦Mecze twoich drużyn obok meczu dnia. Wyłączone: mecz dnia zajmuje całą szerokość.
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦Wielkość kart, wierszy meczów i tekstu w Sports Hub. „Kompaktowy” pokazuje najwięcej naraz.
Was in einer Spielzeile steht.¦Co pokazuje wiersz meczu.
"""

val DictT404Zh = """
Sports Hub anpassen¦自定义 Sports Hub
Reiter¦标签页
Abschnitte der Übersicht¦概览分区
Topspiel¦焦点赛事
„Heute für dich“¦“今日为你”
Dichte¦显示密度
Wappen¦队徽
Sendername¦频道名称
Die Übersicht ist leer¦概览为空
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦你的分区已关闭或目前没有内容。
Die Vorschau zeigt Beispielspiele.¦预览显示示例比赛。
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦Sports Hub 顶部的标签页。隐藏后会从栏中移除。
Versteckt: Der Reiter steht nicht in der Leiste.¦已隐藏：该标签页不在栏中。
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦打开 Sports Hub 时显示此标签页。
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦概览中的一个分区。有内容时显示。
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦“概览”标签页已隐藏，因此看不到此分区。
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦在焦点赛事旁显示你球队的比赛。关闭后焦点赛事占满整行。
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦Sports Hub 中标签页、比赛行和文字的大小。“紧凑”一眼看到的内容最多。
Was in einer Spielzeile steht.¦比赛行中显示的内容。
"""

val DictT404Pt = """
Sports Hub anpassen¦Personalizar o Sports Hub
Reiter¦Abas
Abschnitte der Übersicht¦Secções do resumo
Topspiel¦Jogo em destaque
„Heute für dich“¦“Hoje para ti”
Dichte¦Densidade
Wappen¦Emblemas
Sendername¦Nome do canal
Die Übersicht ist leer¦O resumo está vazio
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦As tuas secções estão desativadas ou vazias neste momento.
Die Vorschau zeigt Beispielspiele.¦A pré-visualização mostra jogos de exemplo.
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦Aba no topo do Sports Hub. Ao ocultar, sai da barra.
Versteckt: Der Reiter steht nicht in der Leiste.¦Oculta: a aba não está na barra.
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦O Sports Hub abre nesta aba.
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦Secção do resumo. Aparece quando há algo para mostrar.
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦A aba “Resumo” está oculta, por isso esta secção não se vê.
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦Os jogos das tuas equipas ao lado do destaque. Desativado: o destaque ocupa toda a largura.
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦Tamanho das abas, linhas de jogos e texto no Sports Hub. “Compacto” mostra mais de uma vez.
Was in einer Spielzeile steht.¦O que aparece numa linha de jogo.
"""

val DictT404He = """
Sports Hub anpassen¦התאמת Sports Hub
Reiter¦לשוניות
Abschnitte der Übersicht¦מקטעי הסקירה
Topspiel¦המשחק המרכזי
„Heute für dich“¦„היום בשבילך“
Dichte¦צפיפות
Wappen¦סמלים
Sendername¦שם הערוץ
Die Übersicht ist leer¦הסקירה ריקה
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦המקטעים שלך כבויים או ריקים כרגע.
Die Vorschau zeigt Beispielspiele.¦התצוגה המקדימה מציגה משחקים לדוגמה.
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦לשונית בראש Sports Hub. הסתרה מסירה אותה מהסרגל.
Versteckt: Der Reiter steht nicht in der Leiste.¦מוסתרת: הלשונית לא בסרגל.
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦Sports Hub נפתח בלשונית הזו.
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦מקטע בסקירה. הוא מופיע כשיש מה להציג.
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦הלשונית „סקירה“ מוסתרת, ולכן המקטע הזה לא נראה.
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦המשחקים של הקבוצות שלך לצד המשחק המרכזי. כבוי: המשחק המרכזי תופס את כל הרוחב.
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦גודל הלשוניות, שורות המשחקים והטקסט ב-Sports Hub. „קומפקטי“ מציג הכי הרבה במבט אחד.
Was in einer Spielzeile steht.¦מה מוצג בשורת משחק.
"""

val DictT404Uk = """
Sports Hub anpassen¦Налаштувати Sports Hub
Reiter¦Вкладки
Abschnitte der Übersicht¦Розділи огляду
Topspiel¦Головний матч
„Heute für dich“¦«Сьогодні для тебе»
Dichte¦Щільність
Wappen¦Емблеми
Sendername¦Назва каналу
Die Übersicht ist leer¦Огляд порожній
Deine ausgewählten Abschnitte sind ausgeschaltet oder gerade leer.¦Твої розділи вимкнені або зараз порожні.
Die Vorschau zeigt Beispielspiele.¦Попередній перегляд показує приклади матчів.
Reiter oben im Sports Hub. Ausblenden nimmt ihn aus der Leiste.¦Вкладка вгорі Sports Hub. Приховування прибирає її з панелі.
Versteckt: Der Reiter steht nicht in der Leiste.¦Приховано: вкладки немає на панелі.
Diesen Reiter zeigt der Sports Hub beim Öffnen.¦Sports Hub відкривається на цій вкладці.
Abschnitt der Übersicht. Er erscheint, wenn es dafür etwas gibt.¦Розділ огляду. З’являється, коли є що показати.
Der Reiter „Übersicht“ ist ausgeblendet. Deshalb ist dieser Abschnitt nicht zu sehen.¦Вкладку «Огляд» приховано, тому цей розділ не видно.
Die Spiele deiner Teams neben dem Topspiel. Aus: Das Topspiel nutzt die ganze Breite.¦Матчі твоїх команд поруч із головним. Вимкнено: головний матч займає всю ширину.
Größe von Reitern, Spielzeilen und Schrift im Sports Hub. „Kompakt“ zeigt am meisten auf einen Blick.¦Розмір вкладок, рядків матчів і тексту в Sports Hub. «Компактно» показує найбільше за один погляд.
Was in einer Spielzeile steht.¦Що показує рядок матчу.
"""
