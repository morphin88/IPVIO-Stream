package com.ipvio.stream

// T-389: texts of the simple mode. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks (German key ¦ text).
// Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).
// The English name is "Simple Mode" since T-493 (the old name is no longer shown anywhere).

/** Registers the rows of T-389 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT389Texts() {
    I18nCore.load(DictT389)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT389Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT389Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT389Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT389Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT389Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT389He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT389Uk)
}

val DictT389 = """
Einfacher Modus¦Simple Mode¦Basit mod¦Jednostavni način¦Jednostavni način¦Jednostavan režim¦Modo sencillo¦Mode simple¦Modalità semplice
Einfachen Modus beenden¦Exit Simple Mode¦Basit moddan çık¦Izađi iz jednostavnog načina¦Izađi iz jednostavnog načina¦Izađi iz jednostavnog režima¦Salir del modo sencillo¦Quitter le mode simple¦Esci dalla modalità semplice
Einfachen Modus starten¦Start Simple Mode¦Basit modu başlat¦Pokreni jednostavni način¦Pokreni jednostavni način¦Pokreni jednostavan režim¦Iniciar el modo sencillo¦Démarrer le mode simple¦Avvia la modalità semplice
Möchtest du den Einfachen Modus beenden?¦Do you want to exit Simple Mode?¦Basit moddan çıkmak istiyor musun?¦Želiš li izaći iz jednostavnog načina?¦Želiš li izaći iz jednostavnog načina?¦Želiš li da izađeš iz jednostavnog režima?¦¿Quieres salir del modo sencillo?¦Veux-tu quitter le mode simple ?¦Vuoi uscire dalla modalità semplice?
Danach erscheint wieder die normale App mit allen Menüs.¦After that you see the normal app with all its menus again.¦Ardından tüm menüleriyle normal uygulama yeniden görünür.¦Nakon toga se opet vidi obična aplikacija sa svim menijima.¦Nakon toga se opet vidi obična aplikacija sa svim izbornicima.¦Posle toga se ponovo vidi obična aplikacija sa svim menijima.¦Después vuelve a aparecer la app normal con todos sus menús.¦Ensuite, l’application normale réapparaît avec tous ses menus.¦Dopo ricompare l'app normale con tutti i menu.
Nein, hier bleiben¦No, stay here¦Hayır, burada kal¦Ne, ostani ovdje¦Ne, ostani ovdje¦Ne, ostani ovde¦No, quedarme aquí¦Non, rester ici¦No, resta qui
Ja, beenden¦Yes, exit¦Evet, çık¦Da, izađi¦Da, izađi¦Da, izađi¦Sí, salir¦Oui, quitter¦Sì, esci
PIN vergessen?¦Forgot the PIN?¦PIN’i mi unuttun?¦Zaboravljen PIN?¦Zaboravljen PIN?¦Zaboravljen PIN?¦¿Has olvidado el PIN?¦PIN oublié ?¦PIN dimenticato?
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦Press and hold the button below for 10 seconds. Simple Mode then ends without the PIN. Your PIN and the parental controls stay as they are.¦Aşağıdaki düğmeyi 10 saniye basılı tut. Basit mod o zaman PIN olmadan kapanır. PIN’in ve ebeveyn kontrolü olduğu gibi kalır.¦Drži dugme ispod pritisnuto 10 sekundi. Jednostavni način tada završava bez PIN-a. Tvoj PIN i roditeljska zaštita ostaju.¦Drži gumb ispod pritisnut 10 sekundi. Jednostavni način tada završava bez PIN-a. Tvoj PIN i roditeljski nadzor ostaju.¦Drži dugme ispod pritisnuto 10 sekundi. Jednostavan režim se tada završava bez PIN-a. Tvoj PIN i roditeljska zaštita ostaju.¦Mantén pulsado el botón de abajo durante 10 segundos. El modo sencillo termina entonces sin PIN. Tu PIN y el control parental se mantienen.¦Maintiens le bouton ci-dessous enfoncé pendant 10 secondes. Le mode simple se termine alors sans PIN. Ton PIN et le contrôle parental restent en place.¦Tieni premuto il pulsante qui sotto per 10 secondi. La modalità semplice termina senza PIN. Il tuo PIN e il controllo genitori restano attivi.
Hier gedrückt halten¦Press and hold here¦Burada basılı tut¦Drži pritisnuto ovdje¦Drži pritisnuto ovdje¦Drži pritisnuto ovde¦Mantén pulsado aquí¦Maintenir appuyé ici¦Tieni premuto qui
Noch {0} Sekunden¦{0} seconds to go¦{0} saniye kaldı¦Još {0} sekundi¦Još {0} sekundi¦Još {0} sekundi¦Quedan {0} segundos¦Encore {0} secondes¦Ancora {0} secondi
Jetzt loslassen¦Let go now¦Şimdi bırak¦Sada pusti¦Sada pusti¦Sada pusti¦Suelta ahora¦Relâche maintenant¦Ora rilascia
Fernsehen¦TV¦Televizyon¦Televizija¦Televizija¦Televizija¦Televisión¦Télévision¦TV
Die Sender konnten nicht geladen werden¦The channels could not be loaded¦Kanallar yüklenemedi¦Kanali se nisu mogli učitati¦Kanali se nisu mogli učitati¦Kanali nisu mogli da se učitaju¦No se han podido cargar los canales¦Les chaînes n’ont pas pu être chargées¦Impossibile caricare i canali
Noch einmal versuchen¦Try again¦Yeniden dene¦Pokušaj ponovo¦Pokušaj ponovno¦Pokušaj ponovo¦Intentar de nuevo¦Réessayer¦Riprova
Die Folgen konnten nicht geladen werden¦The episodes could not be loaded¦Bölümler yüklenemedi¦Epizode se nisu mogle učitati¦Epizode se nisu mogle učitati¦Epizode nisu mogle da se učitaju¦No se han podido cargar los episodios¦Les épisodes n’ont pas pu être chargés¦Impossibile caricare gli episodi
Weiter ansehen¦Continue watching¦İzlemeye devam et¦Nastavi gledati¦Nastavi gledati¦Nastavi gledanje¦Seguir viendo¦Continuer¦Continua a guardare
Das lässt sich gerade nicht abspielen¦This cannot be played right now¦Bu şu anda oynatılamıyor¦Ovo se trenutno ne može pustiti¦Ovo se trenutno ne može reproducirati¦Ovo trenutno ne može da se pusti¦Ahora mismo no se puede reproducir¦Lecture impossible pour le moment¦Al momento non è possibile riprodurlo
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦Left and Right change the channel. Back returns to the selection.¦Sol ve Sağ kanalı değiştirir. Geri, seçime döndürür.¦Lijevo i desno mijenjaju kanal. Nazad vodi na izbor.¦Lijevo i desno mijenjaju kanal. Natrag vodi na izbor.¦Levo i desno menjaju kanal. Nazad vodi na izbor.¦Izquierda y derecha cambian de canal. Atrás vuelve a la selección.¦Gauche et droite changent de chaîne. Retour ramène au choix.¦Sinistra e destra cambiano canale. Indietro torna alla scelta.
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦OK plays on. Left and Right jump. Back returns to the selection.¦OK oynatmaya devam eder. Sol ve Sağ atlar. Geri, seçime döndürür.¦OK nastavlja. Lijevo i desno preskaču. Nazad vodi na izbor.¦OK nastavlja. Lijevo i desno preskaču. Natrag vodi na izbor.¦OK nastavlja. Levo i desno preskaču. Nazad vodi na izbor.¦OK continúa. Izquierda y derecha saltan. Atrás vuelve a la selección.¦OK reprend la lecture. Gauche et droite avancent ou reculent. Retour ramène au choix.¦OK riprende. Sinistra e destra saltano. Indietro torna alla scelta.
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦OK pauses. Left and Right jump. Back returns to the selection.¦OK duraklatır. Sol ve Sağ atlar. Geri, seçime döndürür.¦OK pauzira. Lijevo i desno preskaču. Nazad vodi na izbor.¦OK pauzira. Lijevo i desno preskaču. Natrag vodi na izbor.¦OK pauzira. Levo i desno preskaču. Nazad vodi na izbor.¦OK pausa. Izquierda y derecha saltan. Atrás vuelve a la selección.¦OK met en pause. Gauche et droite avancent ou reculent. Retour ramène au choix.¦OK mette in pausa. Sinistra e destra saltano. Indietro torna alla scelta.
Vorheriger Sender¦Previous channel¦Önceki kanal¦Prethodni kanal¦Prethodni kanal¦Prethodni kanal¦Canal anterior¦Chaîne précédente¦Canale precedente
Zurückspringen¦Jump back¦Geri atla¦Skoči nazad¦Skoči natrag¦Skoči nazad¦Retroceder¦Reculer¦Salta indietro
Vorspringen¦Jump ahead¦İleri atla¦Skoči naprijed¦Skoči naprijed¦Skoči napred¦Avanzar¦Avancer¦Salta avanti
1. Was ist zu sehen?¦1. What is shown?¦1. Neler görünsün?¦1. Šta se vidi?¦1. Što se vidi?¦1. Šta se vidi?¦1. ¿Qué se ve?¦1. Qu’est-ce qui s’affiche ?¦1. Che cosa si vede?
2. Wie groß?¦2. How large?¦2. Ne kadar büyük?¦2. Koliko veliko?¦2. Koliko veliko?¦2. Koliko veliko?¦2. ¿Qué tamaño?¦2. Quelle taille ?¦2. Quanto grande?
3. Schutz und Start¦3. Protection and start¦3. Koruma ve başlatma¦3. Zaštita i pokretanje¦3. Zaštita i pokretanje¦3. Zaštita i pokretanje¦3. Protección e inicio¦3. Protection et démarrage¦3. Protezione e avvio
Größe von Kacheln und Schrift¦Size of tiles and text¦Kutucuk ve yazı boyutu¦Veličina pločica i teksta¦Veličina pločica i teksta¦Veličina pločica i teksta¦Tamaño de los mosaicos y del texto¦Taille des vignettes et du texte¦Dimensione di riquadri e testo
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦"Large" shows three tiles next to each other, "Very large" two.¦“Büyük” yan yana üç, “Çok büyük” iki kutucuk gösterir.¦„Veliko“ prikazuje tri pločice jednu do druge, „Vrlo veliko“ dvije.¦„Veliko“ prikazuje tri pločice jednu do druge, „Vrlo veliko“ dvije.¦„Veliko“ prikazuje tri pločice jednu do druge, „Vrlo veliko“ dve.¦«Grande» muestra tres mosaicos en fila; «Muy grande», dos.¦« Grand » affiche trois vignettes côte à côte, « Très grand » deux.¦«Grande» mostra tre riquadri affiancati, «Molto grande» due.
PIN beim Beenden¦PIN when leaving¦Çıkarken PIN¦PIN pri izlasku¦PIN pri izlasku¦PIN pri izlasku¦PIN al salir¦PIN pour quitter¦PIN per uscire
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦On: leaving needs the PIN of the parental controls. Off: a simple question is enough.¦Açık: Çıkmak için ebeveyn kontrolünün PIN’i gerekir. Kapalı: Basit bir soru yeterlidir.¦Uključeno: za izlazak treba PIN roditeljske zaštite. Isključeno: dovoljno je jednostavno pitanje.¦Uključeno: za izlazak treba PIN roditeljskog nadzora. Isključeno: dovoljno je jednostavno pitanje.¦Uključeno: za izlazak treba PIN roditeljske zaštite. Isključeno: dovoljno je jednostavno pitanje.¦Activado: para salir hace falta el PIN del control parental. Desactivado: basta con una simple pregunta.¦Activé : il faut le PIN du contrôle parental pour quitter. Désactivé : une simple question suffit.¦Attivo: per uscire serve il PIN del controllo genitori. Disattivo: basta una semplice domanda.
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦IPVIO Stream opens by itself when the TV is switched on. Some devices (e.g. certain Fire TV models) block this anyway.¦Televizyon açıldığında IPVIO Stream kendiliğinden açılır. Bazı cihazlar (ör. bazı Fire TV modelleri) bunu yine de engeller.¦Kad se TV uključi, IPVIO Stream se sam otvara. Neki uređaji (npr. pojedini Fire TV modeli) to ipak blokiraju.¦Kad se TV uključi, IPVIO Stream se sam otvara. Neki uređaji (npr. pojedini Fire TV modeli) to ipak blokiraju.¦Kad se TV uključi, IPVIO Stream se sam otvara. Neki uređaji (npr. pojedini Fire TV modeli) to ipak blokiraju.¦Al encender la tele, IPVIO Stream se abre solo. Algunos dispositivos (p. ej. algunos modelos de Fire TV) lo bloquean de todos modos.¦À l’allumage du téléviseur, IPVIO Stream s’ouvre tout seul. Certains appareils (p. ex. certains modèles Fire TV) le bloquent malgré tout.¦All'accensione della TV, IPVIO Stream si apre da solo. Alcuni dispositivi (ad es. alcuni modelli Fire TV) lo bloccano comunque.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦Back to the normal app: choose "Exit Simple Mode" at the very bottom, or hold the Back key for 10 seconds.¦Normal uygulamaya dönüş: en alttaki “Basit moddan çık” seçeneğini seç veya Geri tuşunu 10 saniye basılı tut.¦Nazad na običnu aplikaciju: izaberi „Izađi iz jednostavnog načina“ sasvim dolje ili drži tipku Nazad 10 sekundi.¦Natrag na običnu aplikaciju: odaberi „Izađi iz jednostavnog načina“ sasvim dolje ili drži tipku Natrag 10 sekundi.¦Nazad na običnu aplikaciju: izaberi „Izađi iz jednostavnog režima“ sasvim dole ili drži taster Nazad 10 sekundi.¦Volver a la app normal: elige «Salir del modo sencillo» abajo del todo o mantén pulsada la tecla Atrás 10 segundos.¦Retour à l’application normale : choisis « Quitter le mode simple » tout en bas ou maintiens la touche Retour 10 secondes.¦Per tornare all'app normale: scegli «Esci dalla modalità semplice» in fondo o tieni premuto Indietro per 10 secondi.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦Back to the normal app: choose "Exit Simple Mode" at the very bottom, or touch and hold the title.¦Normal uygulamaya dönüş: en alttaki “Basit moddan çık” seçeneğini seç veya başlığa uzun dokun.¦Nazad na običnu aplikaciju: izaberi „Izađi iz jednostavnog načina“ sasvim dolje ili dugo dodirni naslov.¦Natrag na običnu aplikaciju: odaberi „Izađi iz jednostavnog načina“ sasvim dolje ili dugo dodirni naslov.¦Nazad na običnu aplikaciju: izaberi „Izađi iz jednostavnog režima“ sasvim dole ili dugo dodirni naslov.¦Volver a la app normal: elige «Salir del modo sencillo» abajo del todo o mantén pulsado el título.¦Retour à l’application normale : choisis « Quitter le mode simple » tout en bas ou appuie longuement sur le titre.¦Per tornare all'app normale: scegli «Esci dalla modalità semplice» in fondo o tieni premuto il titolo.
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦Your selection. Without one: favorites and My list, otherwise the newest titles.¦Senin seçimin. Seçim yoksa: favoriler ve Listem, yoksa en yeni içerikler.¦Tvoj izbor. Bez izbora: favoriti i Moja lista, inače najnoviji naslovi.¦Tvoj izbor. Bez izbora: favoriti i Moj popis, inače najnoviji naslovi.¦Tvoj izbor. Bez izbora: favoriti i Moja lista, inače najnoviji naslovi.¦Tu selección. Sin selección: favoritos y Mi lista; si no hay, los títulos más nuevos.¦Ta sélection. Sans sélection : favoris et Ma liste, sinon les titres les plus récents.¦La tua selezione. Senza selezione: preferiti e La mia lista, altrimenti i titoli più recenti.
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦Without a selection Simple Mode shows your favorites.¦Seçim yoksa basit mod favorilerini gösterir.¦Bez izbora jednostavni način prikazuje tvoje favorite.¦Bez izbora jednostavni način prikazuje tvoje favorite.¦Bez izbora jednostavan režim prikazuje tvoje favorite.¦Sin selección, el modo sencillo muestra tus favoritos.¦Sans sélection, le mode simple affiche tes favoris.¦Senza selezione, la modalità semplice mostra i tuoi preferiti.
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦Choose a 4-digit PIN. It also protects the parental controls.¦4 haneli bir PIN belirle. Ebeveyn kontrolünü de korur.¦Odredi 4-cifreni PIN. Štiti i roditeljsku zaštitu.¦Odredi 4-znamenkasti PIN. Štiti i roditeljski nadzor.¦Odredi 4-cifreni PIN. Štiti i roditeljsku zaštitu.¦Elige un PIN de 4 dígitos. También protege el control parental.¦Choisis un PIN à 4 chiffres. Il protège aussi le contrôle parental.¦Scegli un PIN di 4 cifre. Protegge anche il controllo genitori.
Gib die PIN ein, um den Einfachen Modus einzurichten.¦Enter the PIN to set up Simple Mode.¦Basit modu ayarlamak için PIN’i gir.¦Unesi PIN da podesiš jednostavni način.¦Unesi PIN za postavljanje jednostavnog načina.¦Unesi PIN da podesiš jednostavan režim.¦Introduce el PIN para configurar el modo sencillo.¦Saisis le PIN pour configurer le mode simple.¦Inserisci il PIN per configurare la modalità semplice.
"""

val DictT389Nl = """
Einfacher Modus¦Eenvoudige modus
Einfachen Modus beenden¦Eenvoudige modus afsluiten
Einfachen Modus starten¦Eenvoudige modus starten
Möchtest du den Einfachen Modus beenden?¦Wil je de eenvoudige modus afsluiten?
Danach erscheint wieder die normale App mit allen Menüs.¦Daarna zie je weer de gewone app met alle menu's.
Nein, hier bleiben¦Nee, hier blijven
Ja, beenden¦Ja, afsluiten
PIN vergessen?¦Pincode vergeten?
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦Houd de knop hieronder 10 seconden ingedrukt. De eenvoudige modus stopt dan zonder pincode. Je pincode en het ouderlijk toezicht blijven bestaan.
Hier gedrückt halten¦Hier ingedrukt houden
Noch {0} Sekunden¦Nog {0} seconden
Jetzt loslassen¦Nu loslaten
Fernsehen¦Tv kijken
Die Sender konnten nicht geladen werden¦De zenders konden niet worden geladen
Noch einmal versuchen¦Opnieuw proberen
Die Folgen konnten nicht geladen werden¦De afleveringen konden niet worden geladen
Weiter ansehen¦Verder kijken
Das lässt sich gerade nicht abspielen¦Dit kan nu niet worden afgespeeld
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦Links en rechts wisselen van zender. Terug gaat naar de keuze.
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦OK speelt verder. Links en rechts springen. Terug gaat naar de keuze.
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦OK pauzeert. Links en rechts springen. Terug gaat naar de keuze.
Vorheriger Sender¦Vorige zender
Zurückspringen¦Terugspringen
Vorspringen¦Vooruitspringen
1. Was ist zu sehen?¦1. Wat is er te zien?
2. Wie groß?¦2. Hoe groot?
3. Schutz und Start¦3. Beveiliging en start
Größe von Kacheln und Schrift¦Grootte van tegels en tekst
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦„Groot“ toont drie tegels naast elkaar, „Zeer groot“ twee.
PIN beim Beenden¦Pincode bij afsluiten
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦Aan: voor afsluiten is de pincode van het ouderlijk toezicht nodig. Uit: een eenvoudige vraag is genoeg.
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦Na het inschakelen van de tv opent IPVIO Stream vanzelf. Sommige apparaten (bijv. enkele Fire TV-modellen) blokkeren dat toch.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦Terug naar de gewone app: kies helemaal onderaan „Eenvoudige modus afsluiten“ of houd de Terug-toets 10 seconden ingedrukt.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦Terug naar de gewone app: kies helemaal onderaan „Eenvoudige modus afsluiten“ of houd de titel lang vast.
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦Jouw keuze. Zonder keuze: favorieten en Mijn lijst, anders de nieuwste titels.
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦Zonder keuze toont de eenvoudige modus je favorieten.
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦Kies een pincode van 4 cijfers. Die beschermt ook het ouderlijk toezicht.
Gib die PIN ein, um den Einfachen Modus einzurichten.¦Voer de pincode in om de eenvoudige modus in te stellen.
"""

val DictT389Ar = """
Einfacher Modus¦الوضع البسيط
Einfachen Modus beenden¦إنهاء الوضع البسيط
Einfachen Modus starten¦بدء الوضع البسيط
Möchtest du den Einfachen Modus beenden?¦هل تريد إنهاء الوضع البسيط؟
Danach erscheint wieder die normale App mit allen Menüs.¦بعد ذلك يظهر التطبيق العادي مع كل قوائمه من جديد.
Nein, hier bleiben¦لا، البقاء هنا
Ja, beenden¦نعم، إنهاء
PIN vergessen?¦هل نسيت رمز PIN؟
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦اضغط مطولًا على الزر أدناه لمدة 10 ثوانٍ. ينتهي الوضع البسيط عندها من دون رمز PIN. يبقى رمز PIN والرقابة الأبوية كما هما.
Hier gedrückt halten¦اضغط مطولًا هنا
Noch {0} Sekunden¦بقي {0} ثوانٍ
Jetzt loslassen¦اترك الزر الآن
Fernsehen¦التلفاز
Die Sender konnten nicht geladen werden¦تعذّر تحميل القنوات
Noch einmal versuchen¦حاول مرة أخرى
Die Folgen konnten nicht geladen werden¦تعذّر تحميل الحلقات
Weiter ansehen¦متابعة المشاهدة
Das lässt sich gerade nicht abspielen¦لا يمكن تشغيل هذا الآن
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦اليسار واليمين يغيّران القناة. زر الرجوع يعيدك إلى الاختيار.
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦زر OK يتابع التشغيل. اليسار واليمين للتقديم والترجيع. زر الرجوع يعيدك إلى الاختيار.
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦زر OK يوقف مؤقتًا. اليسار واليمين للتقديم والترجيع. زر الرجوع يعيدك إلى الاختيار.
Vorheriger Sender¦القناة السابقة
Zurückspringen¦ترجيع
Vorspringen¦تقديم
1. Was ist zu sehen?¦1. ماذا يظهر؟
2. Wie groß?¦2. ما الحجم؟
3. Schutz und Start¦3. الحماية والبدء
Größe von Kacheln und Schrift¦حجم المربعات والنص
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦«كبير» يعرض ثلاثة مربعات متجاورة، و«كبير جدًا» مربعين.
PIN beim Beenden¦رمز PIN عند الإنهاء
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦مفعّل: يتطلب الإنهاء رمز PIN الخاص بالرقابة الأبوية. معطّل: يكفي سؤال بسيط.
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦عند تشغيل التلفاز يفتح IPVIO Stream من تلقاء نفسه. بعض الأجهزة (مثل بعض طرازات Fire TV) تمنع ذلك رغم ذلك.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦للعودة إلى التطبيق العادي: اختر «إنهاء الوضع البسيط» في الأسفل، أو اضغط مطولًا على زر الرجوع 10 ثوانٍ.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦للعودة إلى التطبيق العادي: اختر «إنهاء الوضع البسيط» في الأسفل، أو المس العنوان مطولًا.
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦اختيارك. من دون اختيار: المفضلة وقائمتي، وإلا فأحدث العناوين.
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦من دون اختيار يعرض الوضع البسيط مفضلاتك.
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦اختر رمز PIN من 4 أرقام. وهو يحمي الرقابة الأبوية أيضًا.
Gib die PIN ein, um den Einfachen Modus einzurichten.¦أدخل رمز PIN لإعداد الوضع البسيط.
"""

val DictT389Pl = """
Einfacher Modus¦Tryb prosty
Einfachen Modus beenden¦Zakończ tryb prosty
Einfachen Modus starten¦Uruchom tryb prosty
Möchtest du den Einfachen Modus beenden?¦Czy chcesz zakończyć tryb prosty?
Danach erscheint wieder die normale App mit allen Menüs.¦Potem znowu pojawi się zwykła aplikacja ze wszystkimi menu.
Nein, hier bleiben¦Nie, zostań tutaj
Ja, beenden¦Tak, zakończ
PIN vergessen?¦Nie pamiętasz PIN-u?
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦Przytrzymaj przycisk poniżej przez 10 sekund. Tryb prosty zakończy się wtedy bez PIN-u. Twój PIN i kontrola rodzicielska pozostaną bez zmian.
Hier gedrückt halten¦Przytrzymaj tutaj
Noch {0} Sekunden¦Jeszcze {0} s
Jetzt loslassen¦Teraz puść
Fernsehen¦Telewizja
Die Sender konnten nicht geladen werden¦Nie udało się wczytać kanałów
Noch einmal versuchen¦Spróbuj ponownie
Die Folgen konnten nicht geladen werden¦Nie udało się wczytać odcinków
Weiter ansehen¦Oglądaj dalej
Das lässt sich gerade nicht abspielen¦Tego nie można teraz odtworzyć
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦Lewo i prawo zmieniają kanał. Wstecz wraca do wyboru.
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦OK wznawia. Lewo i prawo przewijają. Wstecz wraca do wyboru.
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦OK wstrzymuje. Lewo i prawo przewijają. Wstecz wraca do wyboru.
Vorheriger Sender¦Poprzedni kanał
Zurückspringen¦Cofnij
Vorspringen¦Przewiń dalej
1. Was ist zu sehen?¦1. Co ma być widoczne?
2. Wie groß?¦2. Jak duże?
3. Schutz und Start¦3. Ochrona i start
Größe von Kacheln und Schrift¦Rozmiar kafelków i tekstu
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦„Duży” pokazuje trzy kafelki obok siebie, „Bardzo duży” dwa.
PIN beim Beenden¦PIN przy wyjściu
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦Włączone: do wyjścia potrzebny jest PIN kontroli rodzicielskiej. Wyłączone: wystarczy proste pytanie.
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦Po włączeniu telewizora IPVIO Stream otwiera się sam. Niektóre urządzenia (np. część modeli Fire TV) mimo to to blokują.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦Powrót do zwykłej aplikacji: wybierz „Zakończ tryb prosty” na samym dole albo przytrzymaj przycisk Wstecz przez 10 sekund.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦Powrót do zwykłej aplikacji: wybierz „Zakończ tryb prosty” na samym dole albo przytrzymaj tytuł.
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦Twój wybór. Bez wyboru: ulubione i Moja lista, a jeśli ich brak – najnowsze tytuły.
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦Bez wyboru tryb prosty pokazuje twoje ulubione.
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦Ustaw 4-cyfrowy PIN. Chroni on też kontrolę rodzicielską.
Gib die PIN ein, um den Einfachen Modus einzurichten.¦Wpisz PIN, aby skonfigurować tryb prosty.
"""

val DictT389Zh = """
Einfacher Modus¦简易模式
Einfachen Modus beenden¦退出简易模式
Einfachen Modus starten¦启动简易模式
Möchtest du den Einfachen Modus beenden?¦要退出简易模式吗？
Danach erscheint wieder die normale App mit allen Menüs.¦之后会重新显示带有全部菜单的普通界面。
Nein, hier bleiben¦不，留在这里
Ja, beenden¦是，退出
PIN vergessen?¦忘记 PIN 码？
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦按住下面的按钮 10 秒，简易模式即可在不输入 PIN 码的情况下结束。你的 PIN 码和家长控制保持不变。
Hier gedrückt halten¦按住这里
Noch {0} Sekunden¦还剩 {0} 秒
Jetzt loslassen¦现在松开
Fernsehen¦看电视
Die Sender konnten nicht geladen werden¦无法加载频道
Noch einmal versuchen¦重试
Die Folgen konnten nicht geladen werden¦无法加载剧集
Weiter ansehen¦继续观看
Das lässt sich gerade nicht abspielen¦暂时无法播放
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦左右键换台，返回键回到选择界面。
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦OK 键继续播放，左右键快退快进，返回键回到选择界面。
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦OK 键暂停，左右键快退快进，返回键回到选择界面。
Vorheriger Sender¦上一个频道
Zurückspringen¦后退
Vorspringen¦前进
1. Was ist zu sehen?¦1. 显示什么？
2. Wie groß?¦2. 多大？
3. Schutz und Start¦3. 保护与启动
Größe von Kacheln und Schrift¦磁贴和文字大小
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦“大”并排显示三个磁贴，“超大”显示两个。
PIN beim Beenden¦退出时需要 PIN 码
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦开：退出时需要家长控制的 PIN 码。关：只需回答一个简单的确认问题。
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦电视开机后，IPVIO Stream 会自动打开。部分设备（如某些 Fire TV 型号）仍会阻止。
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦回到普通界面：选择最下方的“退出简易模式”，或按住返回键 10 秒。
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦回到普通界面：选择最下方的“退出简易模式”，或长按标题。
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦你的选择。未选择时：收藏和我的列表，否则显示最新内容。
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦未选择时，简易模式显示你的收藏。
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦设置 4 位数字 PIN 码，它同时保护家长控制。
Gib die PIN ein, um den Einfachen Modus einzurichten.¦输入 PIN 码以设置简易模式。
"""

val DictT389Pt = """
Einfacher Modus¦Modo simples
Einfachen Modus beenden¦Sair do modo simples
Einfachen Modus starten¦Iniciar o modo simples
Möchtest du den Einfachen Modus beenden?¦Quer sair do modo simples?
Danach erscheint wieder die normale App mit allen Menüs.¦Depois aparece de novo o app normal com todos os menus.
Nein, hier bleiben¦Não, ficar aqui
Ja, beenden¦Sim, sair
PIN vergessen?¦Esqueceu o PIN?
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦Mantenha o botão abaixo pressionado por 10 segundos. O modo simples termina então sem PIN. Seu PIN e o controle parental continuam valendo.
Hier gedrückt halten¦Mantenha pressionado aqui
Noch {0} Sekunden¦Faltam {0} segundos
Jetzt loslassen¦Solte agora
Fernsehen¦Televisão
Die Sender konnten nicht geladen werden¦Não foi possível carregar os canais
Noch einmal versuchen¦Tentar de novo
Die Folgen konnten nicht geladen werden¦Não foi possível carregar os episódios
Weiter ansehen¦Continuar assistindo
Das lässt sich gerade nicht abspielen¦Não é possível reproduzir agora
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦Esquerda e direita trocam de canal. Voltar leva à seleção.
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦OK continua. Esquerda e direita pulam. Voltar leva à seleção.
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦OK pausa. Esquerda e direita pulam. Voltar leva à seleção.
Vorheriger Sender¦Canal anterior
Zurückspringen¦Retroceder
Vorspringen¦Avançar
1. Was ist zu sehen?¦1. O que aparece?
2. Wie groß?¦2. Que tamanho?
3. Schutz und Start¦3. Proteção e início
Größe von Kacheln und Schrift¦Tamanho dos blocos e do texto
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦“Grande” mostra três blocos lado a lado, “Muito grande” dois.
PIN beim Beenden¦PIN ao sair
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦Ligado: para sair é preciso o PIN do controle parental. Desligado: basta uma pergunta simples.
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦Ao ligar a TV, o IPVIO Stream abre sozinho. Alguns aparelhos (ex.: alguns modelos Fire TV) bloqueiam isso mesmo assim.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦Voltar ao app normal: escolha “Sair do modo simples” bem embaixo ou mantenha a tecla Voltar pressionada por 10 segundos.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦Voltar ao app normal: escolha “Sair do modo simples” bem embaixo ou toque e segure o título.
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦Sua seleção. Sem seleção: favoritos e Minha lista; senão, os títulos mais novos.
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦Sem seleção, o modo simples mostra seus favoritos.
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦Defina um PIN de 4 dígitos. Ele também protege o controle parental.
Gib die PIN ein, um den Einfachen Modus einzurichten.¦Digite o PIN para configurar o modo simples.
"""

val DictT389He = """
Einfacher Modus¦מצב פשוט
Einfachen Modus beenden¦יציאה מהמצב הפשוט
Einfachen Modus starten¦הפעלת המצב הפשוט
Möchtest du den Einfachen Modus beenden?¦לצאת מהמצב הפשוט?
Danach erscheint wieder die normale App mit allen Menüs.¦לאחר מכן תופיע שוב האפליקציה הרגילה עם כל התפריטים.
Nein, hier bleiben¦לא, להישאר כאן
Ja, beenden¦כן, לצאת
PIN vergessen?¦שכחת את קוד ה-PIN?
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦לחצו לחיצה ארוכה של 10 שניות על הכפתור שלמטה. המצב הפשוט יסתיים ללא קוד PIN. קוד ה-PIN ובקרת ההורים יישארו כפי שהם.
Hier gedrückt halten¦לחיצה ארוכה כאן
Noch {0} Sekunden¦עוד {0} שניות
Jetzt loslassen¦אפשר לשחרר עכשיו
Fernsehen¦טלוויזיה
Die Sender konnten nicht geladen werden¦לא ניתן היה לטעון את הערוצים
Noch einmal versuchen¦ניסיון נוסף
Die Folgen konnten nicht geladen werden¦לא ניתן היה לטעון את הפרקים
Weiter ansehen¦המשך צפייה
Das lässt sich gerade nicht abspielen¦אי אפשר להפעיל את זה כרגע
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦שמאלה וימינה מחליפים ערוץ. חזרה מובילה לבחירה.
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦OK ממשיך. שמאלה וימינה מדלגים. חזרה מובילה לבחירה.
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦OK משהה. שמאלה וימינה מדלגים. חזרה מובילה לבחירה.
Vorheriger Sender¦הערוץ הקודם
Zurückspringen¦דילוג אחורה
Vorspringen¦דילוג קדימה
1. Was ist zu sehen?¦1. מה מוצג?
2. Wie groß?¦2. באיזה גודל?
3. Schutz und Start¦3. הגנה והפעלה
Größe von Kacheln und Schrift¦גודל האריחים והטקסט
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦"גדול" מציג שלושה אריחים זה לצד זה, "גדול מאוד" שניים.
PIN beim Beenden¦קוד PIN ביציאה
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦פועל: ליציאה נדרש קוד ה-PIN של בקרת ההורים. כבוי: מספיקה שאלה פשוטה.
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦עם הדלקת הטלוויזיה, IPVIO Stream נפתחת מעצמה. מכשירים מסוימים (למשל דגמי Fire TV מסוימים) חוסמים זאת בכל זאת.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦חזרה לאפליקציה הרגילה: בחרו "יציאה מהמצב הפשוט" בתחתית, או לחצו לחיצה ארוכה של 10 שניות על מקש החזרה.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦חזרה לאפליקציה הרגילה: בחרו "יציאה מהמצב הפשוט" בתחתית, או געו בכותרת נגיעה ארוכה.
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦הבחירה שלך. ללא בחירה: מועדפים והרשימה שלי, ואם אין – הכותרים החדשים ביותר.
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦ללא בחירה, המצב הפשוט מציג את המועדפים שלך.
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦קבעו קוד PIN בן 4 ספרות. הוא מגן גם על בקרת ההורים.
Gib die PIN ein, um den Einfachen Modus einzurichten.¦הזינו את קוד ה-PIN כדי להגדיר את המצב הפשוט.
"""

val DictT389Uk = """
Einfacher Modus¦Простий режим
Einfachen Modus beenden¦Вийти з простого режиму
Einfachen Modus starten¦Запустити простий режим
Möchtest du den Einfachen Modus beenden?¦Вийти з простого режиму?
Danach erscheint wieder die normale App mit allen Menüs.¦Після цього знову з’явиться звичайний застосунок з усіма меню.
Nein, hier bleiben¦Ні, залишитися тут
Ja, beenden¦Так, вийти
PIN vergessen?¦Забули PIN-код?
Halte die Taste unten 10 Sekunden lang gedrückt. Dann endet der Einfache Modus ohne PIN. Deine PIN und die Kindersicherung bleiben bestehen.¦Утримуйте кнопку нижче 10 секунд. Простий режим завершиться без PIN-коду. Ваш PIN-код і батьківський контроль залишаться.
Hier gedrückt halten¦Утримуйте тут
Noch {0} Sekunden¦Ще {0} с
Jetzt loslassen¦Тепер відпустіть
Fernsehen¦Телебачення
Die Sender konnten nicht geladen werden¦Не вдалося завантажити канали
Noch einmal versuchen¦Спробувати ще раз
Die Folgen konnten nicht geladen werden¦Не вдалося завантажити серії
Weiter ansehen¦Продовжити перегляд
Das lässt sich gerade nicht abspielen¦Зараз це не можна відтворити
Links und Rechts wechseln den Sender. Zurück führt zur Auswahl.¦Ліворуч і праворуч перемикають канал. Назад повертає до вибору.
OK spielt weiter. Links und Rechts springen. Zurück führt zur Auswahl.¦OK продовжує. Ліворуч і праворуч перемотують. Назад повертає до вибору.
OK hält an. Links und Rechts springen. Zurück führt zur Auswahl.¦OK ставить на паузу. Ліворуч і праворуч перемотують. Назад повертає до вибору.
Vorheriger Sender¦Попередній канал
Zurückspringen¦Назад на кілька секунд
Vorspringen¦Вперед на кілька секунд
1. Was ist zu sehen?¦1. Що показувати?
2. Wie groß?¦2. Якого розміру?
3. Schutz und Start¦3. Захист і запуск
Größe von Kacheln und Schrift¦Розмір плиток і тексту
„Groß“ zeigt drei Kacheln nebeneinander, „Sehr groß“ zwei.¦«Великий» показує три плитки поруч, «Дуже великий» – дві.
PIN beim Beenden¦PIN-код для виходу
An: Zum Beenden braucht man die PIN der Kindersicherung. Aus: Eine einfache Rückfrage genügt.¦Увімкнено: для виходу потрібен PIN-код батьківського контролю. Вимкнено: достатньо простого запитання.
Nach dem Einschalten des Fernsehers öffnet sich IPVIO Stream von selbst. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦Після ввімкнення телевізора IPVIO Stream відкривається сам. Деякі пристрої (напр. окремі моделі Fire TV) усе одно це блокують.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Zurück-Taste 10 Sekunden halten.¦Назад до звичайного застосунку: виберіть «Вийти з простого режиму» в самому низу або утримуйте клавішу «Назад» 10 секунд.
Zurück zur normalen App: ganz unten „Einfachen Modus beenden“ wählen oder die Überschrift lange berühren.¦Назад до звичайного застосунку: виберіть «Вийти з простого режиму» в самому низу або довго торкайтеся заголовка.
Deine Auswahl. Ohne Auswahl: Favoriten und Meine Liste, sonst die neuesten Titel.¦Ваш вибір. Без вибору: вибране й Мій список, інакше найновіші назви.
Ohne Auswahl zeigt der Einfache Modus deine Favoriten.¦Без вибору простий режим показує ваше вибране.
Lege eine 4-stellige PIN fest. Sie schützt auch die Kindersicherung.¦Встановіть 4-значний PIN-код. Він також захищає батьківський контроль.
Gib die PIN ein, um den Einfachen Modus einzurichten.¦Введіть PIN-код, щоб налаштувати простий режим.
"""
