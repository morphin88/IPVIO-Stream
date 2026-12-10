package com.ipvio.stream

// T-160: texts of the phone remote (three tabs, keys, browsing) and of the colour keys in Settings.
// Format as in DictUi: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it. Other languages in the column blocks below.
// Written by the assistant; not yet checked by native speakers (ar, he and zh in particular).

val DictT160 = """
Fernbedienung¦Remote¦Kumanda¦Daljinski¦Daljinski¦Daljinski¦Mando¦Télécommande¦Telecomando
Einrichtung¦Setup¦Kurulum¦Postavke¦Postavke¦Podešavanje¦Configuración¦Configuration¦Configurazione
Ton aus¦Mute¦Sessiz¦Bez zvuka¦Bez zvuka¦Bez zvuka¦Silenciar¦Couper le son¦Muto
Die App ist auf dem Fernseher nicht geöffnet.¦The app is not open on the TV.¦Uygulama televizyonda açık değil.¦Aplikacija nije otvorena na televizoru.¦Aplikacija nije otvorena na televizoru.¦Aplikacija nije otvorena na televizoru.¦La app no está abierta en el televisor.¦L'application n'est pas ouverte sur le téléviseur.¦L'app non è aperta sul televisore.
Zu viele Tastendrücke. Kurz warten.¦Too many key presses. Wait a moment.¦Çok fazla tuşa basıldı. Biraz bekleyin.¦Previše pritisaka tipki. Sačekajte trenutak.¦Previše pritisaka tipki. Pričekajte trenutak.¦Previše pritisaka tastera. Sačekajte trenutak.¦Demasiadas pulsaciones. Espera un momento.¦Trop d'appuis sur les touches. Patientez un instant.¦Troppe pressioni dei tasti. Attendi un momento.
Mehr laden¦Load more¦Daha fazla yükle¦Učitaj više¦Učitaj više¦Učitaj još¦Cargar más¦Charger plus¦Carica altri
Auf dem Fernseher abspielen¦Play on TV¦Televizyonda oynat¦Pusti na televizoru¦Pokreni na televizoru¦Pusti na televizoru¦Reproducir en el televisor¦Lire sur le téléviseur¦Riproduci sul televisore
Keine Beschreibung vorhanden.¦No description available.¦Açıklama yok.¦Nema opisa.¦Nema opisa.¦Nema opisa.¦No hay descripción.¦Aucune description disponible.¦Nessuna descrizione disponibile.
Halten¦Hold¦Basılı tut¦Drži¦Drži¦Drži¦Mantener¦Maintenir¦Tieni premuto
Stalker-Portal und mehr¦Stalker portal and more¦Stalker portalı ve dahası¦Stalker portal i više¦Stalker portal i više¦Stalker portal i više¦Portal Stalker y más¦Portail Stalker et plus¦Portale Stalker e altro
Nächster Sender¦Next channel¦Sonraki kanal¦Sljedeći kanal¦Sljedeći kanal¦Sledeći kanal¦Canal siguiente¦Chaîne suivante¦Canale successivo
Voriger Sender¦Previous channel¦Önceki kanal¦Prethodni kanal¦Prethodni kanal¦Prethodni kanal¦Canal anterior¦Chaîne précédente¦Canale precedente
Letzter Sender¦Last channel¦Son kanal¦Zadnji kanal¦Zadnji kanal¦Poslednji kanal¦Último canal¦Dernière chaîne¦Ultimo canale
Handy-Fernbedienung¦Phone remote¦Telefon kumandası¦Telefon kao daljinski¦Mobitel kao daljinski¦Telefon kao daljinski¦Mando en el móvil¦Télécommande sur le téléphone¦Telecomando sul telefono
Überrasch mich¦Surprise me¦Beni şaşırt¦Iznenadi me¦Iznenadi me¦Iznenadi me¦Sorpréndeme¦Surprends-moi¦Sorprendimi
Farbtasten¦Color keys¦Renkli tuşlar¦Tipke u boji¦Tipke u boji¦Tasteri u boji¦Teclas de colores¦Touches de couleur¦Tasti colorati
Rote Taste drücken¦Red key: press¦Kırmızı tuş: bas¦Crvena tipka: pritisni¦Crvena tipka: pritisni¦Crveni taster: pritisni¦Tecla roja: pulsar¦Touche rouge : appui¦Tasto rosso: premi
Rote Taste halten¦Red key: hold¦Kırmızı tuş: basılı tut¦Crvena tipka: drži¦Crvena tipka: drži¦Crveni taster: drži¦Tecla roja: mantener¦Touche rouge : maintien¦Tasto rosso: tieni premuto
Grüne Taste drücken¦Green key: press¦Yeşil tuş: bas¦Zelena tipka: pritisni¦Zelena tipka: pritisni¦Zeleni taster: pritisni¦Tecla verde: pulsar¦Touche verte : appui¦Tasto verde: premi
Grüne Taste halten¦Green key: hold¦Yeşil tuş: basılı tut¦Zelena tipka: drži¦Zelena tipka: drži¦Zeleni taster: drži¦Tecla verde: mantener¦Touche verte : maintien¦Tasto verde: tieni premuto
Gelbe Taste drücken¦Yellow key: press¦Sarı tuş: bas¦Žuta tipka: pritisni¦Žuta tipka: pritisni¦Žuti taster: pritisni¦Tecla amarilla: pulsar¦Touche jaune : appui¦Tasto giallo: premi
Gelbe Taste halten¦Yellow key: hold¦Sarı tuş: basılı tut¦Žuta tipka: drži¦Žuta tipka: drži¦Žuti taster: drži¦Tecla amarilla: mantener¦Touche jaune : maintien¦Tasto giallo: tieni premuto
Blaue Taste drücken¦Blue key: press¦Mavi tuş: bas¦Plava tipka: pritisni¦Plava tipka: pritisni¦Plavi taster: pritisni¦Tecla azul: pulsar¦Touche bleue : appui¦Tasto blu: premi
Blaue Taste halten¦Blue key: hold¦Mavi tuş: basılı tut¦Plava tipka: drži¦Plava tipka: drži¦Plavi taster: drži¦Tecla azul: mantener¦Touche bleue : maintien¦Tasto blu: tieni premuto
Nicht belegt¦Not set¦Atanmadı¦Nije dodijeljeno¦Nije dodijeljeno¦Nije dodeljeno¦Sin asignar¦Non attribuée¦Non assegnato
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦This key has no function yet. You can assign one now.¦Bu tuşun henüz bir işlevi yok. Şimdi bir işlev atayabilirsiniz.¦Ova tipka još nema funkciju. Sada joj možete dodijeliti jednu.¦Ova tipka još nema funkciju. Sada joj možete dodijeliti jednu.¦Ovaj taster još nema funkciju. Sada mu možete dodeliti jednu.¦Esta tecla aún no tiene ninguna función. Puedes asignarle una ahora.¦Cette touche n'a pas encore de fonction. Vous pouvez lui en attribuer une maintenant.¦Questo tasto non ha ancora una funzione. Puoi assegnarne una ora.
Jetzt zuweisen¦Assign now¦Şimdi ata¦Dodijeli sada¦Dodijeli sada¦Dodeli sada¦Asignar ahora¦Attribuer maintenant¦Assegna ora
Drücken¦Press¦Bas¦Pritisni¦Pritisni¦Pritisni¦Pulsar¦Appui¦Premi
Ein Sender …¦A channel …¦Bir kanal …¦Jedan kanal …¦Jedan kanal …¦Jedan kanal …¦Un canal …¦Une chaîne …¦Un canale …
Eine Kategorie …¦A category …¦Bir kategori …¦Jedna kategorija …¦Jedna kategorija …¦Jedna kategorija …¦Una categoría …¦Une catégorie …¦Una categoria …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦Each key can do one thing on press and another on hold. This also applies to remotes with color keys.¦Her tuş basıldığında ve basılı tutulduğunda farklı bir şey yapabilir. Bu, renkli tuşları olan kumandalar için de geçerlidir.¦Svaka tipka može raditi jedno pri pritisku, a drugo pri držanju. Vrijedi i za daljinske s tipkama u boji.¦Svaka tipka može raditi jedno pri pritisku, a drugo pri držanju. Vrijedi i za daljinske s tipkama u boji.¦Svaki taster može da radi jedno pri pritisku, a drugo pri držanju. Važi i za daljinske sa tasterima u boji.¦Cada tecla puede hacer una cosa al pulsarla y otra al mantenerla. También vale para mandos con teclas de colores.¦Chaque touche peut faire une chose à l'appui et une autre en maintien. Cela vaut aussi pour les télécommandes à touches de couleur.¦Ogni tasto può fare una cosa alla pressione e un'altra tenendolo premuto. Vale anche per i telecomandi con tasti colorati.
Sender und Kategorien¦Channels and categories¦Kanallar ve kategoriler¦Kanali i kategorije¦Kanali i kategorije¦Kanali i kategorije¦Canales y categorías¦Chaînes et catégories¦Canali e categorie
Film-Kategorien¦Movie categories¦Film kategorileri¦Kategorije filmova¦Kategorije filmova¦Kategorije filmova¦Categorías de películas¦Catégories de films¦Categorie di film
Serien-Kategorien¦Series categories¦Dizi kategorileri¦Kategorije serija¦Kategorije serija¦Kategorije serija¦Categorías de series¦Catégories de séries¦Categorie di serie
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦Red, green, yellow and blue on the remote and on the phone remote. They have no function at first. Hold means: press for longer than half a second. You assign a channel or a category on the phone (Phone remote > Setup > Color keys). Many Fire TV remotes have no color keys; then they work only from the phone.¦Kumandada ve telefon kumandasında kırmızı, yeşil, sarı ve mavi. Başlangıçta hiçbir işlevleri yoktur. Basılı tutmak: yarım saniyeden uzun basmak demektir. Bir kanal veya kategoriyi telefondan atarsınız (Telefon kumandası > Kurulum > Renkli tuşlar). Birçok Fire TV kumandasında renkli tuş yoktur; o zaman yalnızca telefondan çalışırlar.¦Crvena, zelena, žuta i plava na daljinskom i na telefonu kao daljinskom. Na početku nemaju funkciju. Držanje znači: pritisnuti duže od pola sekunde. Kanal ili kategoriju dodjeljujete na telefonu (Telefon kao daljinski > Postavke > Tipke u boji). Mnogi Fire TV daljinski nemaju tipke u boji; tada rade samo preko telefona.¦Crvena, zelena, žuta i plava na daljinskom i na mobitelu kao daljinskom. Na početku nemaju funkciju. Držanje znači: pritisnuti dulje od pola sekunde. Kanal ili kategoriju dodjeljujete na mobitelu (Mobitel kao daljinski > Postavke > Tipke u boji). Mnogi Fire TV daljinski nemaju tipke u boji; tada rade samo preko mobitela.¦Crvena, zelena, žuta i plava na daljinskom i na telefonu kao daljinskom. Na početku nemaju funkciju. Držanje znači: pritisnuti duže od pola sekunde. Kanal ili kategoriju dodeljujete na telefonu (Telefon kao daljinski > Podešavanje > Tasteri u boji). Mnogi Fire TV daljinski nemaju tastere u boji; tada rade samo preko telefona.¦Rojo, verde, amarillo y azul en el mando y en el mando del móvil. Al principio no tienen ninguna función. Mantener significa pulsar más de medio segundo. Un canal o una categoría se asignan en el móvil (Mando en el móvil > Configuración > Teclas de colores). Muchos mandos de Fire TV no tienen teclas de colores; entonces solo funcionan desde el móvil.¦Rouge, vert, jaune et bleu sur la télécommande et sur la télécommande du téléphone. Au départ, elles n'ont aucune fonction. Maintenir signifie appuyer plus d'une demi-seconde. Une chaîne ou une catégorie s'attribue sur le téléphone (Télécommande sur le téléphone > Configuration > Touches de couleur). Beaucoup de télécommandes Fire TV n'ont pas de touches de couleur ; elles ne fonctionnent alors que depuis le téléphone.¦Rosso, verde, giallo e blu sul telecomando e sul telecomando del telefono. All'inizio non hanno alcuna funzione. Tenere premuto significa premere per più di mezzo secondo. Un canale o una categoria si assegnano sul telefono (Telecomando sul telefono > Configurazione > Tasti colorati). Molti telecomandi Fire TV non hanno tasti colorati; in quel caso funzionano solo dal telefono.
"""

val DictT160Nl = """
Fernbedienung¦Afstandsbediening
Einrichtung¦Instellen
Ton aus¦Geluid uit
Die App ist auf dem Fernseher nicht geöffnet.¦De app is niet geopend op de tv.
Zu viele Tastendrücke. Kurz warten.¦Te veel toetsaanslagen. Wacht even.
Mehr laden¦Meer laden
Auf dem Fernseher abspielen¦Afspelen op tv
Keine Beschreibung vorhanden.¦Geen beschrijving beschikbaar.
Halten¦Vasthouden
Stalker-Portal und mehr¦Stalker-portaal en meer
Nächster Sender¦Volgende zender
Voriger Sender¦Vorige zender
Letzter Sender¦Laatste zender
Handy-Fernbedienung¦Telefoon als afstandsbediening
Überrasch mich¦Verras me
Farbtasten¦Kleurtoetsen
Rote Taste drücken¦Rode toets: indrukken
Rote Taste halten¦Rode toets: vasthouden
Grüne Taste drücken¦Groene toets: indrukken
Grüne Taste halten¦Groene toets: vasthouden
Gelbe Taste drücken¦Gele toets: indrukken
Gelbe Taste halten¦Gele toets: vasthouden
Blaue Taste drücken¦Blauwe toets: indrukken
Blaue Taste halten¦Blauwe toets: vasthouden
Nicht belegt¦Niet ingesteld
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦Deze toets heeft nog geen functie. Je kunt er nu een toewijzen.
Jetzt zuweisen¦Nu toewijzen
Drücken¦Indrukken
Ein Sender …¦Een zender …
Eine Kategorie …¦Een categorie …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦Elke toets kan bij indrukken iets anders doen dan bij vasthouden. Dit geldt ook voor afstandsbedieningen met kleurtoetsen.
Sender und Kategorien¦Zenders en categorieën
Film-Kategorien¦Filmcategorieën
Serien-Kategorien¦Seriecategorieën
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦Rood, groen, geel en blauw op de afstandsbediening en op de telefoon. In het begin hebben ze geen functie. Vasthouden betekent: langer dan een halve seconde indrukken. Een zender of categorie wijs je toe op de telefoon (Telefoon als afstandsbediening > Instellen > Kleurtoetsen). Veel Fire TV-afstandsbedieningen hebben geen kleurtoetsen; dan werken ze alleen via de telefoon.
"""

val DictT160Ar = """
Fernbedienung¦جهاز التحكم
Einrichtung¦الإعداد
Ton aus¦كتم الصوت
Die App ist auf dem Fernseher nicht geöffnet.¦التطبيق غير مفتوح على التلفاز.
Zu viele Tastendrücke. Kurz warten.¦ضغطات كثيرة جدًا. انتظر لحظة.
Mehr laden¦تحميل المزيد
Auf dem Fernseher abspielen¦تشغيل على التلفاز
Keine Beschreibung vorhanden.¦لا يوجد وصف.
Halten¦ضغط مطوّل
Stalker-Portal und mehr¦بوابة Stalker والمزيد
Nächster Sender¦القناة التالية
Voriger Sender¦القناة السابقة
Letzter Sender¦آخر قناة
Handy-Fernbedienung¦الهاتف كجهاز تحكم
Überrasch mich¦فاجئني
Farbtasten¦الأزرار الملونة
Rote Taste drücken¦الزر الأحمر: ضغط
Rote Taste halten¦الزر الأحمر: ضغط مطوّل
Grüne Taste drücken¦الزر الأخضر: ضغط
Grüne Taste halten¦الزر الأخضر: ضغط مطوّل
Gelbe Taste drücken¦الزر الأصفر: ضغط
Gelbe Taste halten¦الزر الأصفر: ضغط مطوّل
Blaue Taste drücken¦الزر الأزرق: ضغط
Blaue Taste halten¦الزر الأزرق: ضغط مطوّل
Nicht belegt¦غير معيّن
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦هذا الزر ليس له وظيفة بعد. يمكنك تعيين وظيفة له الآن.
Jetzt zuweisen¦تعيين الآن
Drücken¦ضغط
Ein Sender …¦قناة …
Eine Kategorie …¦فئة …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦يمكن لكل زر أن يؤدي وظيفة عند الضغط وأخرى عند الضغط المطوّل. ينطبق هذا أيضًا على أجهزة التحكم ذات الأزرار الملونة.
Sender und Kategorien¦القنوات والفئات
Film-Kategorien¦فئات الأفلام
Serien-Kategorien¦فئات المسلسلات
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦الأحمر والأخضر والأصفر والأزرق على جهاز التحكم وعلى الهاتف. في البداية لا توجد لها أي وظيفة. الضغط المطوّل يعني الضغط لأكثر من نصف ثانية. تعيّن القناة أو الفئة من الهاتف (الهاتف كجهاز تحكم > الإعداد > الأزرار الملونة). كثير من أجهزة تحكم Fire TV لا تحتوي على أزرار ملونة؛ عندها تعمل من الهاتف فقط.
"""

val DictT160Pl = """
Fernbedienung¦Pilot
Einrichtung¦Konfiguracja
Ton aus¦Wycisz
Die App ist auf dem Fernseher nicht geöffnet.¦Aplikacja nie jest otwarta na telewizorze.
Zu viele Tastendrücke. Kurz warten.¦Zbyt wiele naciśnięć. Poczekaj chwilę.
Mehr laden¦Wczytaj więcej
Auf dem Fernseher abspielen¦Odtwórz na telewizorze
Keine Beschreibung vorhanden.¦Brak opisu.
Halten¦Przytrzymaj
Stalker-Portal und mehr¦Portal Stalker i więcej
Nächster Sender¦Następny kanał
Voriger Sender¦Poprzedni kanał
Letzter Sender¦Ostatni kanał
Handy-Fernbedienung¦Telefon jako pilot
Überrasch mich¦Zaskocz mnie
Farbtasten¦Kolorowe przyciski
Rote Taste drücken¦Czerwony przycisk: naciśnij
Rote Taste halten¦Czerwony przycisk: przytrzymaj
Grüne Taste drücken¦Zielony przycisk: naciśnij
Grüne Taste halten¦Zielony przycisk: przytrzymaj
Gelbe Taste drücken¦Żółty przycisk: naciśnij
Gelbe Taste halten¦Żółty przycisk: przytrzymaj
Blaue Taste drücken¦Niebieski przycisk: naciśnij
Blaue Taste halten¦Niebieski przycisk: przytrzymaj
Nicht belegt¦Nieprzypisany
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦Ten przycisk nie ma jeszcze funkcji. Możesz ją teraz przypisać.
Jetzt zuweisen¦Przypisz teraz
Drücken¦Naciśnij
Ein Sender …¦Kanał …
Eine Kategorie …¦Kategoria …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦Każdy przycisk może robić co innego po naciśnięciu i po przytrzymaniu. Dotyczy to też pilotów z kolorowymi przyciskami.
Sender und Kategorien¦Kanały i kategorie
Film-Kategorien¦Kategorie filmów
Serien-Kategorien¦Kategorie seriali
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦Czerwony, zielony, żółty i niebieski na pilocie i na telefonie. Na początku nie mają żadnej funkcji. Przytrzymanie oznacza naciśnięcie dłuższe niż pół sekundy. Kanał lub kategorię przypisujesz na telefonie (Telefon jako pilot > Konfiguracja > Kolorowe przyciski). Wiele pilotów Fire TV nie ma kolorowych przycisków; wtedy działają tylko z telefonu.
"""

val DictT160Zh = """
Fernbedienung¦遥控器
Einrichtung¦设置
Ton aus¦静音
Die App ist auf dem Fernseher nicht geöffnet.¦电视上没有打开应用。
Zu viele Tastendrücke. Kurz warten.¦按键过于频繁，请稍候。
Mehr laden¦加载更多
Auf dem Fernseher abspielen¦在电视上播放
Keine Beschreibung vorhanden.¦暂无简介。
Halten¦长按
Stalker-Portal und mehr¦Stalker 门户及更多
Nächster Sender¦下一个频道
Voriger Sender¦上一个频道
Letzter Sender¦上次观看的频道
Handy-Fernbedienung¦手机遥控器
Überrasch mich¦随便看看
Farbtasten¦彩色按键
Rote Taste drücken¦红色键：按下
Rote Taste halten¦红色键：长按
Grüne Taste drücken¦绿色键：按下
Grüne Taste halten¦绿色键：长按
Gelbe Taste drücken¦黄色键：按下
Gelbe Taste halten¦黄色键：长按
Blaue Taste drücken¦蓝色键：按下
Blaue Taste halten¦蓝色键：长按
Nicht belegt¦未设置
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦此按键尚未设置功能。你现在可以为它指定一个。
Jetzt zuweisen¦立即设置
Drücken¦按下
Ein Sender …¦一个频道 …
Eine Kategorie …¦一个分类 …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦每个按键按下和长按时可以执行不同的功能。这也适用于带彩色按键的遥控器。
Sender und Kategorien¦频道和分类
Film-Kategorien¦电影分类
Serien-Kategorien¦剧集分类
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦遥控器和手机遥控器上的红、绿、黄、蓝键。默认没有任何功能。长按指按住超过半秒。频道或分类在手机上设置（手机遥控器 > 设置 > 彩色按键）。许多 Fire TV 遥控器没有彩色按键，这时只能通过手机使用。
"""

val DictT160Pt = """
Fernbedienung¦Controle remoto
Einrichtung¦Configuração
Ton aus¦Sem som
Die App ist auf dem Fernseher nicht geöffnet.¦O app não está aberto na TV.
Zu viele Tastendrücke. Kurz warten.¦Muitos toques nas teclas. Aguarde um momento.
Mehr laden¦Carregar mais
Auf dem Fernseher abspielen¦Reproduzir na TV
Keine Beschreibung vorhanden.¦Sem descrição disponível.
Halten¦Segurar
Stalker-Portal und mehr¦Portal Stalker e mais
Nächster Sender¦Próximo canal
Voriger Sender¦Canal anterior
Letzter Sender¦Último canal
Handy-Fernbedienung¦Celular como controle
Überrasch mich¦Me surpreenda
Farbtasten¦Teclas coloridas
Rote Taste drücken¦Tecla vermelha: pressionar
Rote Taste halten¦Tecla vermelha: segurar
Grüne Taste drücken¦Tecla verde: pressionar
Grüne Taste halten¦Tecla verde: segurar
Gelbe Taste drücken¦Tecla amarela: pressionar
Gelbe Taste halten¦Tecla amarela: segurar
Blaue Taste drücken¦Tecla azul: pressionar
Blaue Taste halten¦Tecla azul: segurar
Nicht belegt¦Não definido
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦Esta tecla ainda não tem função. Você pode atribuir uma agora.
Jetzt zuweisen¦Atribuir agora
Drücken¦Pressionar
Ein Sender …¦Um canal …
Eine Kategorie …¦Uma categoria …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦Cada tecla pode fazer uma coisa ao pressionar e outra ao segurar. Isso também vale para controles com teclas coloridas.
Sender und Kategorien¦Canais e categorias
Film-Kategorien¦Categorias de filmes
Serien-Kategorien¦Categorias de séries
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦Vermelho, verde, amarelo e azul no controle remoto e no celular. No início não têm nenhuma função. Segurar significa pressionar por mais de meio segundo. Um canal ou uma categoria você atribui no celular (Celular como controle > Configuração > Teclas coloridas). Muitos controles do Fire TV não têm teclas coloridas; nesse caso elas funcionam só pelo celular.
"""

val DictT160He = """
Fernbedienung¦שלט
Einrichtung¦הגדרה
Ton aus¦השתקה
Die App ist auf dem Fernseher nicht geöffnet.¦האפליקציה לא פתוחה בטלוויזיה.
Zu viele Tastendrücke. Kurz warten.¦יותר מדי לחיצות. המתינו רגע.
Mehr laden¦טען עוד
Auf dem Fernseher abspielen¦הפעלה בטלוויזיה
Keine Beschreibung vorhanden.¦אין תיאור.
Halten¦לחיצה ארוכה
Stalker-Portal und mehr¦פורטל Stalker ועוד
Nächster Sender¦הערוץ הבא
Voriger Sender¦הערוץ הקודם
Letzter Sender¦הערוץ האחרון
Handy-Fernbedienung¦הטלפון כשלט
Überrasch mich¦תפתיעו אותי
Farbtasten¦מקשים צבעוניים
Rote Taste drücken¦מקש אדום: לחיצה
Rote Taste halten¦מקש אדום: לחיצה ארוכה
Grüne Taste drücken¦מקש ירוק: לחיצה
Grüne Taste halten¦מקש ירוק: לחיצה ארוכה
Gelbe Taste drücken¦מקש צהוב: לחיצה
Gelbe Taste halten¦מקש צהוב: לחיצה ארוכה
Blaue Taste drücken¦מקש כחול: לחיצה
Blaue Taste halten¦מקש כחול: לחיצה ארוכה
Nicht belegt¦לא מוגדר
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦למקש הזה עדיין אין פעולה. אפשר להקצות לו אחת עכשיו.
Jetzt zuweisen¦הקצה עכשיו
Drücken¦לחיצה
Ein Sender …¦ערוץ …
Eine Kategorie …¦קטגוריה …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦כל מקש יכול לעשות דבר אחד בלחיצה ודבר אחר בלחיצה ארוכה. זה חל גם על שלטים עם מקשים צבעוניים.
Sender und Kategorien¦ערוצים וקטגוריות
Film-Kategorien¦קטגוריות סרטים
Serien-Kategorien¦קטגוריות סדרות
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦אדום, ירוק, צהוב וכחול בשלט ובטלפון. בהתחלה אין להם שום פעולה. לחיצה ארוכה פירושה לחיצה של יותר מחצי שנייה. ערוץ או קטגוריה מקצים בטלפון (הטלפון כשלט > הגדרה > מקשים צבעוניים). בשלטים רבים של Fire TV אין מקשים צבעוניים; אז הם פועלים רק מהטלפון.
"""
