package com.ipvio.stream

// T-388: texts of the Appearance studio. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks
// (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-388 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT388Texts() {
    I18nCore.load(DictT388)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT388Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT388Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT388Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT388Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT388Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT388He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT388Uk)
}

val DictT388 = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦Applies to the grid and the categories. The home screen and cinema show the info at the top.¦Izgara ve kategoriler için geçerlidir. Ana ekran ve sinema bilgileri üstte gösterir.¦Važi za mrežu i kategorije. Početni ekran i kino prikazuju informacije na vrhu.¦Vrijedi za mrežu i kategorije. Početni zaslon i kino prikazuju informacije na vrhu.¦Važi za mrežu i kategorije. Početni ekran i bioskop prikazuju informacije na vrhu.¦Se aplica a la cuadrícula y las categorías. El inicio y el cine muestran la información arriba.¦S'applique à la grille et aux catégories. L'accueil et le cinéma affichent les infos en haut.¦Vale per la griglia e le categorie. La schermata iniziale e il cinema mostrano le informazioni in alto.
Reihen und Widgets¦Rows and widgets¦Satırlar ve bileşenler¦Redovi i widgeti¦Redovi i widgeti¦Redovi i vidžeti¦Filas y widgets¦Rangées et widgets¦Righe e widget
Listen¦Lists¦Listeler¦Liste¦Popisi¦Liste¦Listas¦Listes¦Elenchi
Beim Laden¦While loading¦Yüklenirken¦Tokom učitavanja¦Tijekom učitavanja¦Tokom učitavanja¦Durante la carga¦Pendant le chargement¦Durante il caricamento
Farben¦Colours¦Renkler¦Boje¦Boje¦Boje¦Colores¦Couleurs¦Colori
Schrift und Größe¦Font and size¦Yazı tipi ve boyut¦Font i veličina¦Font i veličina¦Font i veličina¦Fuente y tamaño¦Police et taille¦Carattere e dimensioni
Farbe wählen¦Choose a colour¦Renk seç¦Odaberi boju¦Odaberi boju¦Izaberi boju¦Elegir color¦Choisir une couleur¦Scegli un colore
Immer sichtbar¦Always visible¦Her zaman görünür¦Uvijek vidljivo¦Uvijek vidljivo¦Uvek vidljivo¦Siempre visible¦Toujours visible¦Sempre visibile
Ansicht der Kategorien¦Category view¦Kategori görünümü¦Prikaz kategorija¦Prikaz kategorija¦Prikaz kategorija¦Vista de categorías¦Affichage des catégories¦Vista delle categorie
Spalten der Platzhalter¦Placeholder columns¦Yer tutucu sütunları¦Kolone privremenih polja¦Stupci privremenih polja¦Kolone privremenih polja¦Columnas provisionales¦Colonnes provisoires¦Colonne segnaposto
Zeilen der Platzhalter¦Placeholder rows¦Yer tutucu satırları¦Redovi privremenih polja¦Retci privremenih polja¦Redovi privremenih polja¦Filas provisionales¦Lignes provisoires¦Righe segnaposto
Raster oder Kino, Sortierung, Kategorien¦Grid or cinema, sorting, categories¦Izgara veya sinema, sıralama, kategoriler¦Mreža ili kino, sortiranje, kategorije¦Mreža ili kino, razvrstavanje, kategorije¦Mreža ili bioskop, sortiranje, kategorije¦Cuadrícula o cine, orden, categorías¦Grille ou cinéma, tri, catégories¦Griglia o cinema, ordinamento, categorie
Position, Reihenfolge und Einträge¦Position, order and entries¦Konum, sıra ve öğeler¦Položaj, redoslijed i stavke¦Položaj, redoslijed i stavke¦Položaj, redosled i stavke¦Posición, orden y entradas¦Position, ordre et entrées¦Posizione, ordine e voci
Reihenfolge und Einträge¦Order and entries¦Sıra ve öğeler¦Redoslijed i stavke¦Redoslijed i stavke¦Redosled i stavke¦Orden y entradas¦Ordre et entrées¦Ordine e voci
Reihen, Karten und Banner¦Rows, cards and banner¦Satırlar, kartlar ve afiş¦Redovi, kartice i baner¦Redovi, kartice i baner¦Redovi, kartice i baner¦Filas, tarjetas y banner¦Rangées, cartes et bannière¦Righe, schede e banner
Links und Rechts ändern den Wert, OK öffnet die Liste.¦Left and Right change the value, OK opens the list.¦Sol ve Sağ değeri değiştirir, OK listeyi açar.¦Lijevo i desno mijenjaju vrijednost, OK otvara listu.¦Lijevo i desno mijenjaju vrijednost, OK otvara popis.¦Levo i desno menjaju vrednost, OK otvara listu.¦Izquierda y Derecha cambian el valor, OK abre la lista.¦Gauche et Droite changent la valeur, OK ouvre la liste.¦Sinistra e Destra cambiano il valore, OK apre l'elenco.
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK picks the row up, then Up and Down move it. The eye to the right shows or hides it.¦OK satırı alır, ardından Yukarı ve Aşağı onu taşır. Sağdaki göz onu gösterir veya gizler.¦OK podiže red, zatim ga gore i dolje pomjeraju. Oko desno ga prikazuje ili skriva.¦OK podiže redak, zatim ga gore i dolje pomiču. Oko desno ga prikazuje ili skriva.¦OK podiže red, zatim ga gore i dole pomeraju. Oko desno ga prikazuje ili sakriva.¦OK coge la fila; luego Arriba y Abajo la mueven. El ojo de la derecha la muestra u oculta.¦OK saisit la ligne, puis Haut et Bas la déplacent. L'œil à droite l'affiche ou la masque.¦OK prende la riga, poi Su e Giù la spostano. L'occhio a destra la mostra o la nasconde.
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦Up and Down move the row, OK or Back drops it.¦Yukarı ve Aşağı satırı taşır, OK veya Geri onu bırakır.¦Gore i dolje pomjeraju red, OK ili Nazad ga spušta.¦Gore i dolje pomiču redak, OK ili Natrag ga spušta.¦Gore i dole pomeraju red, OK ili Nazad ga spušta.¦Arriba y Abajo mueven la fila, OK o Atrás la suelta.¦Haut et Bas déplacent la ligne, OK ou Retour la dépose.¦Su e Giù spostano la riga, OK o Indietro la rilascia.
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦Tap a row to pick it up, the arrows move it. The eye shows or hides it.¦Satıra dokununca alınır, oklar onu taşır. Göz onu gösterir veya gizler.¦Dodir podiže red, strelice ga pomjeraju. Oko ga prikazuje ili skriva.¦Dodir podiže redak, strelice ga pomiču. Oko ga prikazuje ili skriva.¦Dodir podiže red, strelice ga pomeraju. Oko ga prikazuje ili sakriva.¦Toca una fila para cogerla; las flechas la mueven. El ojo la muestra u oculta.¦Touchez une ligne pour la saisir, les flèches la déplacent. L'œil l'affiche ou la masque.¦Tocca una riga per prenderla, le frecce la spostano. L'occhio la mostra o la nasconde.
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦Switched on, but empty right now: it appears as soon as there is something to show.¦Açık, ama şu an boş: gösterilecek bir şey olunca görünür.¦Uključeno, ali trenutno prazno: pojavljuje se čim ima šta prikazati.¦Uključeno, ali trenutačno prazno: pojavljuje se čim ima što prikazati.¦Uključeno, ali trenutno prazno: pojavljuje se čim ima šta da se prikaže.¦Activada, pero vacía ahora: aparece en cuanto haya algo que mostrar.¦Activé, mais vide pour l'instant : apparaît dès qu'il y a quelque chose à afficher.¦Attivo, ma al momento vuoto: compare appena c'è qualcosa da mostrare.
Wie oft das große Bild oben zum nächsten Titel wechselt.¦How often the big picture at the top changes to the next title.¦Üstteki büyük resmin sonraki başlığa ne sıklıkla geçeceği.¦Koliko često velika slika na vrhu prelazi na sljedeći naslov.¦Koliko često velika slika na vrhu prelazi na sljedeći naslov.¦Koliko često velika slika na vrhu prelazi na sledeći naslov.¦Con qué frecuencia la imagen grande de arriba pasa al siguiente título.¦À quelle fréquence la grande image du haut passe au titre suivant.¦Ogni quanto la grande immagine in alto passa al titolo successivo.
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦Only works while "Big slideshow" is shown.¦Yalnızca “Büyük slayt gösterisi” gösterilirken etkilidir.¦Djeluje samo dok je prikazan „Veliki slideshow“.¦Djeluje samo dok je prikazan „Veliki slideshow“.¦Deluje samo dok je prikazan „Veliki slajdšou“.¦Solo funciona mientras se muestra «Presentación grande».¦Agit seulement tant que « Grand diaporama » est affiché.¦Ha effetto solo mentre è mostrata «Grande presentazione».
Gilt für alle Reihen und Listen.¦Applies to all rows and lists.¦Tüm satırlar ve listeler için geçerlidir.¦Važi za sve redove i liste.¦Vrijedi za sve redove i popise.¦Važi za sve redove i liste.¦Se aplica a todas las filas y listas.¦S'applique à toutes les rangées et listes.¦Vale per tutte le righe e gli elenchi.
„Top 10 heute“ zeigt immer Cover.¦"Top 10 today" always shows covers.¦“Bugünün ilk 10'u” her zaman kapakları gösterir.¦„Top 10 danas“ uvijek prikazuje omote.¦„Top 10 danas“ uvijek prikazuje omote.¦„Top 10 danas“ uvek prikazuje omote.¦«Top 10 de hoy» siempre muestra carátulas.¦« Top 10 du jour » affiche toujours les affiches.¦«Top 10 di oggi» mostra sempre le copertine.
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦With "Big preview", the covers on the home screen are equally wide in "Normal" and "Large"; the difference shows in the lists.¦“Büyük önizleme” ile ana ekrandaki kapaklar “Normal” ve “Büyük” seçeneklerinde aynı genişliktedir; fark listelerde görülür.¦Uz „Veliki pregled“ omoti na početnom ekranu jednako su široki u „Normalno“ i „Veliko“; razlika se vidi u listama.¦Uz „Veliki pregled“ omoti na početnom zaslonu jednako su široki u „Normalno“ i „Veliko“; razlika se vidi u popisima.¦Uz „Veliki pregled“ omoti na početnom ekranu jednako su široki u „Normalno“ i „Veliko“; razlika se vidi u listama.¦Con «Vista previa grande», las carátulas de la pantalla de inicio tienen el mismo ancho en «Normal» y «Grande»; la diferencia se ve en las listas.¦Avec « Grand aperçu », les affiches de l'accueil ont la même largeur en « Normal » et « Grand » ; la différence se voit dans les listes.¦Con «Anteprima grande» le copertine della schermata iniziale hanno la stessa larghezza in «Normale» e «Grande»; la differenza si vede negli elenchi.
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦What a card shows when it stays highlighted for a moment.¦Bir kart kısa süre vurgulu kaldığında bunu gösterir.¦Ovo prikazuje kartica kada kratko ostane označena.¦Ovo prikazuje kartica kada kratko ostane označena.¦Ovo prikazuje kartica kada kratko ostane označena.¦Lo que muestra una tarjeta cuando permanece marcada un momento.¦Ce qu'affiche une carte lorsqu'elle reste sélectionnée un instant.¦Ciò che mostra una scheda quando resta evidenziata per un momento.
Raster und Kino merken sich je einen eigenen Wert.¦Grid and cinema each keep their own value.¦Izgara ve sinema kendi değerlerini ayrı saklar.¦Mreža i kino pamte svako svoju vrijednost.¦Mreža i kino pamte svaki svoju vrijednost.¦Mreža i bioskop pamte svako svoju vrednost.¦Cuadrícula y cine guardan cada uno su propio valor.¦Grille et cinéma gardent chacun leur propre valeur.¦Griglia e cinema mantengono ciascuno il proprio valore.
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦Only for the grey placeholders that show briefly while a list loads.¦Yalnızca bir liste yüklenirken kısa süre görünen gri yer tutucular için.¦Samo za siva privremena polja koja se kratko vide dok se lista učitava.¦Samo za siva privremena polja koja se kratko vide dok se popis učitava.¦Samo za siva privremena polja koja se kratko vide dok se lista učitava.¦Solo para los recuadros grises que se ven un momento mientras carga una lista.¦Uniquement pour les cases grises visibles brièvement pendant le chargement d'une liste.¦Solo per i segnaposto grigi visibili brevemente mentre un elenco si carica.
Stellt Farbthema und Hintergrund passend zueinander ein.¦Sets a colour theme and background that go together.¦Birbirine uyan renk teması ve arka planı ayarlar.¦Postavlja temu boja i pozadinu koje se slažu.¦Postavlja temu boja i pozadinu koje se slažu.¦Postavlja temu boja i pozadinu koje se slažu.¦Ajusta un tema de color y un fondo que combinan.¦Règle un thème de couleurs et un arrière-plan assortis.¦Imposta un tema colore e uno sfondo abbinati.
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦The colour of buttons, bars and highlights.¦Düğmelerin, çubukların ve vurguların rengi.¦Boja dugmadi, traka i isticanja.¦Boja gumba, traka i isticanja.¦Boja dugmadi, traka i isticanja.¦El color de botones, barras y resaltados.¦La couleur des boutons, barres et mises en évidence.¦Il colore di pulsanti, barre ed evidenziazioni.
Die Farbe der Seite und der Flächen darauf.¦The colour of the page and the surfaces on it.¦Sayfanın ve üzerindeki yüzeylerin rengi.¦Boja stranice i površina na njoj.¦Boja stranice i površina na njoj.¦Boja stranice i površina na njoj.¦El color de la página y de sus superficies.¦La couleur de la page et de ses surfaces.¦Il colore della pagina e delle superfici.
Wirkt zusätzlich zur Anzeigegröße.¦Works on top of the display size.¦Görüntü boyutuna ek olarak etkilidir.¦Djeluje uz veličinu prikaza.¦Djeluje uz veličinu prikaza.¦Deluje uz veličinu prikaza.¦Se suma al tamaño de pantalla.¦S'ajoute à la taille d'affichage.¦Si aggiunge alla dimensione dello schermo.
Uhrzeit und Datum oben neben der Glocke.¦Time and date at the top next to the bell.¦Üstte zilin yanında saat ve tarih.¦Vrijeme i datum gore pored zvona.¦Vrijeme i datum gore pokraj zvona.¦Vreme i datum gore pored zvona.¦Hora y fecha arriba, junto a la campana.¦L'heure et la date en haut, à côté de la cloche.¦Ora e data in alto accanto alla campanella.
Noch nichts geändert, seit diese Seite offen ist.¦Nothing changed since this page was opened.¦Bu sayfa açıldığından beri hiçbir şey değişmedi.¦Ništa nije promijenjeno otkako je stranica otvorena.¦Ništa nije promijenjeno otkako je stranica otvorena.¦Ništa nije promenjeno otkad je stranica otvorena.¦No se ha cambiado nada desde que se abrió esta página.¦Rien n'a changé depuis l'ouverture de cette page.¦Nessuna modifica da quando questa pagina è aperta.
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦Takes back the last change. Press again to go back further, step by step.¦Son değişikliği geri alır. Tekrar basınca adım adım daha geriye gider.¦Poništava zadnju izmjenu. Ponovni pritisak ide korak po korak dalje unazad.¦Poništava zadnju izmjenu. Ponovni pritisak ide korak po korak dalje unatrag.¦Poništava poslednju izmenu. Ponovni pritisak ide korak po korak dalje unazad.¦Deshace el último cambio. Pulsa de nuevo para retroceder paso a paso.¦Annule la dernière modification. Appuyez encore pour revenir pas à pas.¦Annulla l'ultima modifica. Premi ancora per tornare indietro passo dopo passo.
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦Sets everything on this page to the default. "Undo" brings your settings back.¦Bu sayfadaki tüm ayarları varsayılana döndürür. “Geri al” ayarlarınızı geri getirir.¦Vraća sve postavke ove stranice na početno. „Poništi“ vraća tvoje postavke.¦Vraća sve postavke ove stranice na zadano. „Poništi“ vraća tvoje postavke.¦Vraća sva podešavanja ove stranice na podrazumevano. „Poništi“ vraća tvoja podešavanja.¦Restablece todos los ajustes de esta página. «Deshacer» recupera tus ajustes.¦Rétablit tous les réglages de cette page par défaut. « Annuler » restaure vos réglages.¦Riporta tutte le impostazioni di questa pagina ai valori predefiniti. «Annulla» ripristina le tue.
"""

val DictT388Nl = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦Geldt voor het raster en de categorieën. Startscherm en bioscoop tonen de info bovenaan.
Reihen und Widgets¦Rijen en widgets
Listen¦Lijsten
Beim Laden¦Tijdens het laden
Farben¦Kleuren
Schrift und Größe¦Lettertype en grootte
Farbe wählen¦Kleur kiezen
Immer sichtbar¦Altijd zichtbaar
Ansicht der Kategorien¦Weergave van categorieën
Spalten der Platzhalter¦Kolommen van plaatshouders
Zeilen der Platzhalter¦Rijen van plaatshouders
Raster oder Kino, Sortierung, Kategorien¦Raster of bioscoop, sortering, categorieën
Position, Reihenfolge und Einträge¦Positie, volgorde en items
Reihenfolge und Einträge¦Volgorde en items
Reihen, Karten und Banner¦Rijen, kaarten en banner
Links und Rechts ändern den Wert, OK öffnet die Liste.¦Links en Rechts wijzigen de waarde, OK opent de lijst.
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK pakt de rij op, daarna verplaatsen Omhoog en Omlaag die. Het oog rechts toont of verbergt de rij.
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦Omhoog en Omlaag verplaatsen de rij, OK of Terug zet die neer.
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦Tik op een rij om die op te pakken, de pijlen verplaatsen die. Het oog toont of verbergt de rij.
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦Ingeschakeld, maar nu leeg: verschijnt zodra er iets te tonen is.
Wie oft das große Bild oben zum nächsten Titel wechselt.¦Hoe vaak de grote afbeelding bovenaan naar de volgende titel wisselt.
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦Werkt alleen zolang ‘Grote diavoorstelling’ wordt getoond.
Gilt für alle Reihen und Listen.¦Geldt voor alle rijen en lijsten.
„Top 10 heute“ zeigt immer Cover.¦‘Top 10 vandaag’ toont altijd covers.
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦Bij ‘Groot voorbeeld’ zijn de covers op het startscherm bij ‘Normaal’ en ‘Groot’ even breed; het verschil zie je in de lijsten.
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦Dit toont een kaart als die even gemarkeerd blijft.
Raster und Kino merken sich je einen eigenen Wert.¦Raster en bioscoop onthouden elk een eigen waarde.
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦Alleen voor de grijze plaatshouders die kort te zien zijn terwijl een lijst laadt.
Stellt Farbthema und Hintergrund passend zueinander ein.¦Stelt een bij elkaar passend kleurthema en achtergrond in.
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦De kleur van knoppen, balken en markeringen.
Die Farbe der Seite und der Flächen darauf.¦De kleur van de pagina en de vlakken erop.
Wirkt zusätzlich zur Anzeigegröße.¦Werkt boven op de weergavegrootte.
Uhrzeit und Datum oben neben der Glocke.¦Tijd en datum bovenaan naast de bel.
Noch nichts geändert, seit diese Seite offen ist.¦Nog niets gewijzigd sinds deze pagina open is.
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦Maakt de laatste wijziging ongedaan. Nog eens drukken gaat stap voor stap verder terug.
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦Zet alle instellingen van deze pagina terug naar de standaard. ‘Ongedaan maken’ haalt je instellingen terug.
"""

val DictT388Ar = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦ينطبق على الشبكة والفئات. تعرض الشاشة الرئيسية والسينما المعلومات في الأعلى.
Reihen und Widgets¦الصفوف والأدوات
Listen¦القوائم
Beim Laden¦أثناء التحميل
Farben¦الألوان
Schrift und Größe¦الخط والحجم
Farbe wählen¦اختيار اللون
Immer sichtbar¦ظاهر دائمًا
Ansicht der Kategorien¦عرض الفئات
Spalten der Platzhalter¦أعمدة العناصر المؤقتة
Zeilen der Platzhalter¦صفوف العناصر المؤقتة
Raster oder Kino, Sortierung, Kategorien¦شبكة أو سينما، الترتيب، الفئات
Position, Reihenfolge und Einträge¦الموضع والترتيب والعناصر
Reihenfolge und Einträge¦الترتيب والعناصر
Reihen, Karten und Banner¦الصفوف والبطاقات واللافتة
Links und Rechts ändern den Wert, OK öffnet die Liste.¦اليسار واليمين يغيّران القيمة، وOK يفتح القائمة.
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK يلتقط الصف، ثم ينقله الأعلى والأسفل. العين إلى جانبه تُظهره أو تُخفيه.
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦الأعلى والأسفل ينقلان الصف، وOK أو الرجوع يضعه.
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦المس صفًا لالتقاطه، والأسهم تنقله. العين تُظهره أو تُخفيه.
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦مُفعّل، لكنه فارغ الآن: يظهر فور وجود ما يمكن عرضه.
Wie oft das große Bild oben zum nächsten Titel wechselt.¦عدد مرات انتقال الصورة الكبيرة في الأعلى إلى العنوان التالي.
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦يعمل فقط أثناء عرض «عرض شرائح كبير».
Gilt für alle Reihen und Listen.¦ينطبق على كل الصفوف والقوائم.
„Top 10 heute“ zeigt immer Cover.¦«أفضل 10 اليوم» يعرض الأغلفة دائمًا.
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦مع «معاينة كبيرة» يكون عرض الأغلفة في الشاشة الرئيسية متساويًا بين «عادي» و«كبير»، ويظهر الفرق في القوائم.
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦ما تعرضه البطاقة عندما تبقى محددة للحظة.
Raster und Kino merken sich je einen eigenen Wert.¦تحتفظ الشبكة والسينما بقيمة خاصة لكل منهما.
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦فقط للعناصر الرمادية المؤقتة التي تظهر قليلًا أثناء تحميل القائمة.
Stellt Farbthema und Hintergrund passend zueinander ein.¦يضبط سمة ألوان وخلفية متناسقتين.
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦لون الأزرار والأشرطة والتمييز.
Die Farbe der Seite und der Flächen darauf.¦لون الصفحة والأسطح التي عليها.
Wirkt zusätzlich zur Anzeigegröße.¦يعمل إضافةً إلى حجم العرض.
Uhrzeit und Datum oben neben der Glocke.¦الوقت والتاريخ في الأعلى بجانب الجرس.
Noch nichts geändert, seit diese Seite offen ist.¦لم يتغير شيء منذ فتح هذه الصفحة.
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦يتراجع عن آخر تغيير. اضغط مجددًا للرجوع خطوة بخطوة.
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦يعيد كل إعدادات هذه الصفحة إلى الافتراضي. «تراجع» يستعيد إعداداتك.
"""

val DictT388Pl = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦Dotyczy siatki i kategorii. Ekran główny i kino pokazują informacje u góry.
Reihen und Widgets¦Wiersze i widżety
Listen¦Listy
Beim Laden¦Podczas ładowania
Farben¦Kolory
Schrift und Größe¦Czcionka i rozmiar
Farbe wählen¦Wybierz kolor
Immer sichtbar¦Zawsze widoczne
Ansicht der Kategorien¦Widok kategorii
Spalten der Platzhalter¦Kolumny pól zastępczych
Zeilen der Platzhalter¦Wiersze pól zastępczych
Raster oder Kino, Sortierung, Kategorien¦Siatka lub kino, sortowanie, kategorie
Position, Reihenfolge und Einträge¦Położenie, kolejność i pozycje
Reihenfolge und Einträge¦Kolejność i pozycje
Reihen, Karten und Banner¦Wiersze, karty i baner
Links und Rechts ändern den Wert, OK öffnet die Liste.¦Lewo i prawo zmieniają wartość, OK otwiera listę.
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK podnosi wiersz, potem góra i dół go przesuwają. Oko po prawej pokazuje go lub ukrywa.
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦Góra i dół przesuwają wiersz, OK lub Wstecz go odkłada.
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦Dotknij wiersza, aby go podnieść; strzałki go przesuwają. Oko pokazuje go lub ukrywa.
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦Włączone, ale teraz puste: pojawi się, gdy będzie co pokazać.
Wie oft das große Bild oben zum nächsten Titel wechselt.¦Jak często duży obraz u góry przechodzi do następnego tytułu.
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦Działa tylko, gdy widoczny jest „Duży pokaz slajdów”.
Gilt für alle Reihen und Listen.¦Dotyczy wszystkich wierszy i list.
„Top 10 heute“ zeigt immer Cover.¦„Top 10 dzisiaj” zawsze pokazuje okładki.
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦Przy „Duży podgląd” okładki na ekranie głównym są tak samo szerokie w „Normalne” i „Duży”; różnicę widać na listach.
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦To pokazuje karta, gdy przez chwilę pozostaje zaznaczona.
Raster und Kino merken sich je einen eigenen Wert.¦Siatka i kino zapamiętują osobne wartości.
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦Tylko dla szarych pól zastępczych widocznych przez chwilę podczas ładowania listy.
Stellt Farbthema und Hintergrund passend zueinander ein.¦Ustawia pasujące do siebie motyw kolorów i tło.
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦Kolor przycisków, pasków i wyróżnień.
Die Farbe der Seite und der Flächen darauf.¦Kolor strony i znajdujących się na niej powierzchni.
Wirkt zusätzlich zur Anzeigegröße.¦Działa dodatkowo do rozmiaru wyświetlania.
Uhrzeit und Datum oben neben der Glocke.¦Godzina i data u góry obok dzwonka.
Noch nichts geändert, seit diese Seite offen ist.¦Nic nie zmieniono od otwarcia tej strony.
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦Cofa ostatnią zmianę. Kolejne naciśnięcia cofają dalej krok po kroku.
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦Przywraca domyślne ustawienia tej strony. „Cofnij” przywraca twoje ustawienia.
"""

val DictT388Zh = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦适用于网格和分类。主页和影院在顶部显示信息。
Reihen und Widgets¦行与小组件
Listen¦列表
Beim Laden¦加载时
Farben¦颜色
Schrift und Größe¦字体与大小
Farbe wählen¦选择颜色
Immer sichtbar¦始终显示
Ansicht der Kategorien¦分类视图
Spalten der Platzhalter¦占位图列数
Zeilen der Platzhalter¦占位图行数
Raster oder Kino, Sortierung, Kategorien¦网格或影院、排序、分类
Position, Reihenfolge und Einträge¦位置、顺序和条目
Reihenfolge und Einträge¦顺序和条目
Reihen, Karten und Banner¦行、卡片和横幅
Links und Rechts ändern den Wert, OK öffnet die Liste.¦左右键更改数值，OK 打开列表。
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK 拿起该行，再用上下键移动。右侧的眼睛用于显示或隐藏。
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦上下键移动该行，OK 或返回键放下。
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦点按某行即可拿起，用箭头移动。眼睛用于显示或隐藏。
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦已开启，但目前为空：有内容时会自动出现。
Wie oft das große Bild oben zum nächsten Titel wechselt.¦顶部大图切换到下一个影片的频率。
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦仅在显示“大图轮播”时有效。
Gilt für alle Reihen und Listen.¦适用于所有行和列表。
„Top 10 heute“ zeigt immer Cover.¦“今日前十”始终显示封面。
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦使用“大预览”时，主页封面在“正常”和“大”下宽度相同；差别体现在列表中。
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦卡片短暂停留高亮时显示的内容。
Raster und Kino merken sich je einen eigenen Wert.¦网格和影院各自保存自己的数值。
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦仅用于列表加载时短暂显示的灰色占位图。
Stellt Farbthema und Hintergrund passend zueinander ein.¦设置相互搭配的颜色主题和背景。
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦按钮、进度条和高亮的颜色。
Die Farbe der Seite und der Flächen darauf.¦页面及其上各区域的颜色。
Wirkt zusätzlich zur Anzeigegröße.¦在显示大小的基础上生效。
Uhrzeit und Datum oben neben der Glocke.¦顶部铃铛旁显示时间和日期。
Noch nichts geändert, seit diese Seite offen ist.¦打开此页面后尚无更改。
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦撤销上一次更改。再次按下可逐步继续撤销。
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦将此页面的所有设置恢复为默认值。“撤销”可找回你的设置。
"""

val DictT388Pt = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦Vale para a grade e as categorias. A tela inicial e o cinema mostram as informações no topo.
Reihen und Widgets¦Fileiras e widgets
Listen¦Listas
Beim Laden¦Durante o carregamento
Farben¦Cores
Schrift und Größe¦Fonte e tamanho
Farbe wählen¦Escolher a cor
Immer sichtbar¦Sempre visível
Ansicht der Kategorien¦Visualização das categorias
Spalten der Platzhalter¦Colunas provisórias
Zeilen der Platzhalter¦Linhas provisórias
Raster oder Kino, Sortierung, Kategorien¦Grade ou cinema, ordenação, categorias
Position, Reihenfolge und Einträge¦Posição, ordem e itens
Reihenfolge und Einträge¦Ordem e itens
Reihen, Karten und Banner¦Fileiras, cartões e banner
Links und Rechts ändern den Wert, OK öffnet die Liste.¦Esquerda e Direita mudam o valor, OK abre a lista.
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK pega a linha; depois Cima e Baixo a movem. O olho à direita mostra ou oculta a linha.
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦Cima e Baixo movem a linha, OK ou Voltar a solta.
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦Toque numa linha para pegá-la; as setas a movem. O olho mostra ou oculta a linha.
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦Ativado, mas vazio agora: aparece assim que houver algo para mostrar.
Wie oft das große Bild oben zum nächsten Titel wechselt.¦Com que frequência a imagem grande no topo passa para o próximo título.
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦Só funciona enquanto “Slideshow grande” é exibido.
Gilt für alle Reihen und Listen.¦Vale para todas as fileiras e listas.
„Top 10 heute“ zeigt immer Cover.¦“Top 10 hoje” sempre mostra capas.
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦Com “Pré-visualização grande”, as capas da tela inicial têm a mesma largura em “Normal” e “Grande”; a diferença aparece nas listas.
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦O que um cartão mostra quando fica destacado por um momento.
Raster und Kino merken sich je einen eigenen Wert.¦Grade e cinema guardam cada um o seu próprio valor.
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦Apenas para os blocos cinza que aparecem por instantes enquanto uma lista carrega.
Stellt Farbthema und Hintergrund passend zueinander ein.¦Define um tema de cores e um fundo que combinam.
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦A cor de botões, barras e destaques.
Die Farbe der Seite und der Flächen darauf.¦A cor da página e das superfícies sobre ela.
Wirkt zusätzlich zur Anzeigegröße.¦Soma-se ao tamanho de exibição.
Uhrzeit und Datum oben neben der Glocke.¦Hora e data no topo, ao lado do sino.
Noch nichts geändert, seit diese Seite offen ist.¦Nada foi alterado desde que esta página foi aberta.
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦Desfaz a última alteração. Pressione de novo para voltar passo a passo.
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦Volta todas as configurações desta página ao padrão. “Desfazer” recupera as suas.
"""

val DictT388He = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦חל על הרשת והקטגוריות. מסך הבית והקולנוע מציגים את המידע למעלה.
Reihen und Widgets¦שורות ווידג'טים
Listen¦רשימות
Beim Laden¦בזמן הטעינה
Farben¦צבעים
Schrift und Größe¦גופן וגודל
Farbe wählen¦בחירת צבע
Immer sichtbar¦תמיד גלוי
Ansicht der Kategorien¦תצוגת הקטגוריות
Spalten der Platzhalter¦עמודות זמניות
Zeilen der Platzhalter¦שורות זמניות
Raster oder Kino, Sortierung, Kategorien¦רשת או קולנוע, מיון, קטגוריות
Position, Reihenfolge und Einträge¦מיקום, סדר ופריטים
Reihenfolge und Einträge¦סדר ופריטים
Reihen, Karten und Banner¦שורות, כרטיסים ובאנר
Links und Rechts ändern den Wert, OK öffnet die Liste.¦שמאלה וימינה משנים את הערך, OK פותח את הרשימה.
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK מרים את השורה, ואז למעלה ולמטה מזיזים אותה. העין שלצידה מציגה או מסתירה אותה.
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦למעלה ולמטה מזיזים את השורה, OK או חזרה מניחים אותה.
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦נגיעה מרימה שורה, החצים מזיזים אותה. העין מציגה או מסתירה אותה.
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦פעיל, אך ריק כרגע: יופיע ברגע שיהיה מה להציג.
Wie oft das große Bild oben zum nächsten Titel wechselt.¦באיזו תדירות התמונה הגדולה למעלה עוברת לכותר הבא.
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦פועל רק כל עוד "מצגת גדולה" מוצגת.
Gilt für alle Reihen und Listen.¦חל על כל השורות והרשימות.
„Top 10 heute“ zeigt immer Cover.¦"טופ 10 היום" מציג תמיד עטיפות.
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦עם "תצוגה מקדימה גדולה" העטיפות במסך הבית ברוחב זהה ב"רגיל" וב"גדול"; ההבדל נראה ברשימות.
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦מה כרטיס מציג כשהוא נשאר מסומן לרגע.
Raster und Kino merken sich je einen eigenen Wert.¦רשת וקולנוע שומרים כל אחד ערך משלו.
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦רק עבור המקומות האפורים שנראים לרגע בזמן טעינת רשימה.
Stellt Farbthema und Hintergrund passend zueinander ein.¦מגדיר ערכת צבעים ורקע תואמים.
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦צבע הכפתורים, הפסים וההדגשות.
Die Farbe der Seite und der Flächen darauf.¦צבע הדף והמשטחים שעליו.
Wirkt zusätzlich zur Anzeigegröße.¦פועל בנוסף לגודל התצוגה.
Uhrzeit und Datum oben neben der Glocke.¦שעה ותאריך למעלה ליד הפעמון.
Noch nichts geändert, seit diese Seite offen ist.¦לא השתנה דבר מאז שהדף נפתח.
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦מבטל את השינוי האחרון. לחיצה נוספת חוזרת עוד צעד אחר צעד.
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦מחזיר את כל הגדרות הדף לברירת המחדל. "בטל" משחזר את ההגדרות שלך.
"""

val DictT388Uk = """
Gilt für das Raster und die Kategorien. Startseite und Kino zeigen die Infos oben.¦Діє для сітки й категорій. Головний екран і кіно показують інформацію вгорі.
Reihen und Widgets¦Рядки й віджети
Listen¦Списки
Beim Laden¦Під час завантаження
Farben¦Кольори
Schrift und Größe¦Шрифт і розмір
Farbe wählen¦Вибрати колір
Immer sichtbar¦Завжди видно
Ansicht der Kategorien¦Вигляд категорій
Spalten der Platzhalter¦Стовпці заповнювачів
Zeilen der Platzhalter¦Рядки заповнювачів
Raster oder Kino, Sortierung, Kategorien¦Сітка або кіно, сортування, категорії
Position, Reihenfolge und Einträge¦Розташування, порядок і пункти
Reihenfolge und Einträge¦Порядок і пункти
Reihen, Karten und Banner¦Рядки, картки й банер
Links und Rechts ändern den Wert, OK öffnet die Liste.¦Вліво і вправо змінюють значення, OK відкриває список.
OK nimmt die Zeile auf, dann verschieben Hoch und Runter sie. Rechts liegt das Auge zum Zeigen und Verstecken.¦OK бере рядок, потім вгору і вниз пересувають його. Око праворуч показує або ховає його.
Hoch und Runter verschieben die Zeile, OK oder Zurück legt sie ab.¦Вгору і вниз пересувають рядок, OK або Назад кладе його.
Tippen nimmt eine Zeile auf, die Pfeile verschieben sie. Das Auge zeigt oder versteckt sie.¦Торкніться рядка, щоб узяти його; стрілки пересувають його. Око показує або ховає його.
Eingeschaltet, aber gerade leer: Erscheint, sobald es etwas zu zeigen gibt.¦Увімкнено, але зараз порожньо: з'явиться, щойно буде що показати.
Wie oft das große Bild oben zum nächsten Titel wechselt.¦Як часто велике зображення вгорі переходить до наступної назви.
Wirkt nur, solange „Große Slideshow“ gezeigt wird.¦Діє лише, поки показано «Велика слайд-шоу».
Gilt für alle Reihen und Listen.¦Діє для всіх рядків і списків.
„Top 10 heute“ zeigt immer Cover.¦«Топ-10 сьогодні» завжди показує обкладинки.
Bei „Große Vorschau“ sind die Cover der Startseite in „Normal“ und „Groß“ gleich breit; der Unterschied zeigt sich in den Listen.¦З «Великий попередній перегляд» обкладинки на головному екрані однаково широкі у «Звичайно» та «Великий»; різницю видно у списках.
Das zeigt eine Karte, wenn sie kurz markiert bleibt.¦Що показує картка, коли на мить залишається виділеною.
Raster und Kino merken sich je einen eigenen Wert.¦Сітка й кіно зберігають кожен власне значення.
Nur für die grauen Platzhalter, die kurz zu sehen sind, während eine Liste lädt.¦Лише для сірих заповнювачів, які коротко видно під час завантаження списку.
Stellt Farbthema und Hintergrund passend zueinander ein.¦Встановлює колірну тему й тло, що пасують одне до одного.
Die Farbe für Knöpfe, Balken und Hervorhebungen.¦Колір кнопок, смуг і виділень.
Die Farbe der Seite und der Flächen darauf.¦Колір сторінки та поверхонь на ній.
Wirkt zusätzlich zur Anzeigegröße.¦Діє додатково до розміру відображення.
Uhrzeit und Datum oben neben der Glocke.¦Час і дата вгорі біля дзвіночка.
Noch nichts geändert, seit diese Seite offen ist.¦Від відкриття цієї сторінки нічого не змінено.
Nimmt die letzte Änderung zurück. Mehrmals drücken geht Schritt für Schritt weiter zurück.¦Скасовує останню зміну. Натисніть ще раз, щоб повертатися крок за кроком.
Stellt alle Einstellungen dieser Seite auf den Standard. „Rückgängig“ holt deine Einstellungen zurück.¦Повертає всі налаштування цієї сторінки до стандартних. «Скасувати» відновлює ваші.
"""
