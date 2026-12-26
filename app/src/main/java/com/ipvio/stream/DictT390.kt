package com.ipvio.stream

// T-390: texts of the four areas of the Sports Hub. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks
// (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-390 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT390Texts() {
    I18nCore.load(DictT390)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT390Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT390Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT390Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT390Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT390Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT390He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT390Uk)
}

val DictT390 = """
Liga¦League¦Lig¦Liga¦Liga¦Liga¦Liga¦Ligue¦Lega
Datum¦Date¦Tarih¦Datum¦Datum¦Datum¦Fecha¦Date¦Data
Meine Teams & Ligen¦My teams & leagues¦Takımlarım ve liglerim¦Moji timovi i lige¦Moji timovi i lige¦Moji timovi i lige¦Mis equipos y ligas¦Mes équipes et ligues¦Le mie squadre e leghe
Zum Spiel¦Go to game¦Maça git¦Na utakmicu¦Na utakmicu¦Na utakmicu¦Ir al partido¦Voir le match¦Vai alla partita
Sender einschalten¦Switch to channel¦Kanala geç¦Uključi kanal¦Uključi program¦Uključi kanal¦Poner el canal¦Mettre la chaîne¦Vai al canale
Von Anfang an ansehen¦Watch from the start¦Baştan izle¦Gledaj od početka¦Gledaj od početka¦Gledaj od početka¦Ver desde el principio¦Regarder depuis le début¦Guarda dall'inizio
Sender wird gesucht¦Looking for a channel¦Kanal aranıyor¦Traži se kanal¦Traži se program¦Traži se kanal¦Buscando canal¦Recherche de la chaîne¦Ricerca del canale
Sender für dieses Spiel¦Channels for this game¦Bu maçın kanalları¦Kanali za ovu utakmicu¦Programi za ovu utakmicu¦Kanali za ovu utakmicu¦Canales para este partido¦Chaînes pour ce match¦Canali per questa partita
Kein passender Sender in deiner Playlist¦No matching channel in your playlist¦Oynatma listende uygun kanal yok¦Nema odgovarajućeg kanala na tvojoj listi¦Nema odgovarajućeg programa na tvojoj listi¦Nema odgovarajućeg kanala na tvojoj listi¦No hay ningún canal adecuado en tu lista¦Aucune chaîne correspondante dans ta liste¦Nessun canale adatto nella tua playlist
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦The app searches your TV guide and your channel names. You can also assign the channel yourself; the app remembers it for this game.¦Uygulama TV rehberinde ve kanal adlarında arar. Kanalı kendin de atayabilirsin; uygulama bunu bu maç için hatırlar.¦Aplikacija traži u TV vodiču i nazivima tvojih kanala. Kanal možeš dodijeliti i sam; aplikacija to pamti za ovu utakmicu.¦Aplikacija traži u TV vodiču i nazivima tvojih programa. Program možeš dodijeliti i sam; aplikacija to pamti za ovu utakmicu.¦Aplikacija traži u TV vodiču i nazivima tvojih kanala. Kanal možeš da dodeliš i ručno; aplikacija to pamti za ovu utakmicu.¦La app busca en tu guía de TV y en los nombres de tus canales. También puedes asignar el canal tú mismo; la app lo recuerda para este partido.¦L’application cherche dans ton guide TV et dans les noms de tes chaînes. Tu peux aussi associer la chaîne toi-même ; l’application s’en souvient pour ce match.¦L'app cerca nella tua guida TV e nei nomi dei tuoi canali. Puoi anche assegnare il canale tu; l'app lo ricorda per questa partita.
Sport im TV-Programm¦Sports on TV¦TV'de spor¦Sport na TV-u¦Sport na TV-u¦Sport na TV-u¦Deporte en la TV¦Sport à la télé¦Sport in TV
Gerade läuft keine passende Sendung.¦No matching show is on right now.¦Şu anda uygun bir yayın yok.¦Trenutno nema odgovarajuće emisije.¦Trenutačno nema odgovarajuće emisije.¦Trenutno nema odgovarajuće emisije.¦Ahora no hay ningún programa adecuado.¦Aucune émission correspondante en ce moment.¦Al momento non c'è nessun programma adatto.
Teams suchen¦Find teams¦Takım ara¦Traži timove¦Traži timove¦Traži timove¦Buscar equipos¦Chercher des équipes¦Cerca squadre
Teams auswählen¦Choose teams¦Takım seç¦Odaberi timove¦Odaberi timove¦Izaberi timove¦Elegir equipos¦Choisir des équipes¦Scegli squadre
Wettbewerbe auswählen¦Choose competitions¦Turnuva seç¦Odaberi takmičenja¦Odaberi natjecanja¦Izaberi takmičenja¦Elegir competiciones¦Choisir des compétitions¦Scegli competizioni
Noch keine Teams gemerkt¦No teams saved yet¦Henüz kayıtlı takım yok¦Još nema sačuvanih timova¦Još nema spremljenih timova¦Još nema sačuvanih timova¦Aún no hay equipos guardados¦Aucune équipe enregistrée¦Nessuna squadra salvata
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦Save your teams. Their next games and results then appear here, and you get alerts for kick-off and goals.¦Takımlarını kaydet. Sonraki maçları ve sonuçları burada görünür; başlama ve gol bildirimleri alırsın.¦Sačuvaj svoje timove. Tada su ovdje njihove sljedeće utakmice i rezultati, a dobijaš i obavijesti o početku i golovima.¦Spremi svoje timove. Tada su ovdje njihove sljedeće utakmice i rezultati, a dobivaš i obavijesti o početku i golovima.¦Sačuvaj svoje timove. Tada su ovde njihove sledeće utakmice i rezultati, a dobijaš i obaveštenja o početku i golovima.¦Guarda tus equipos. Aquí aparecerán sus próximos partidos y resultados, y recibirás avisos de inicio y de goles.¦Enregistre tes équipes. Leurs prochains matchs et résultats s’affichent ici, et tu reçois des alertes au coup d’envoi et aux buts.¦Salva le tue squadre. Qui appariranno le prossime partite e i risultati, e riceverai avvisi per inizio e gol.
Ganze Tabelle¦Full table¦Tüm tablo¦Cijela tabela¦Cijela tablica¦Cela tabela¦Tabla completa¦Classement complet¦Classifica completa
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦All competitions are switched off. Switch on the ones you want to follow in the settings.¦Tüm turnuvalar kapalı. Takip etmek istediklerini ayarlardan aç.¦Sva takmičenja su isključena. U postavkama uključi ona koja želiš pratiti.¦Sva su natjecanja isključena. U postavkama uključi ona koja želiš pratiti.¦Sva takmičenja su isključena. U podešavanjima uključi ona koja želiš da pratiš.¦Todas las competiciones están desactivadas. Activa en los ajustes las que quieras seguir.¦Toutes les compétitions sont désactivées. Active dans les réglages celles que tu veux suivre.¦Tutte le competizioni sono disattivate. Attiva nelle impostazioni quelle che vuoi seguire.
Den Filter findest du oben rechts.¦The filter is at the top right.¦Filtre sağ üsttedir.¦Filter je gore desno.¦Filtar je gore desno.¦Filter je gore desno.¦El filtro está arriba a la derecha.¦Le filtre se trouve en haut à droite.¦Il filtro è in alto a destra.
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦No team in this league has that name. Choose another league at the top.¦Bu ligde bu adda bir takım yok. Yukarıdan başka bir lig seç.¦Nijedan tim u ovoj ligi se tako ne zove. Gore odaberi drugu ligu.¦Nijedan tim u ovoj ligi ne zove se tako. Gore odaberi drugu ligu.¦Nijedan tim u ovoj ligi se tako ne zove. Gore izaberi drugu ligu.¦Ningún equipo de esta liga se llama así. Elige otra liga arriba.¦Aucune équipe de cette ligue ne porte ce nom. Choisis une autre ligue en haut.¦Nessuna squadra di questa lega si chiama così. Scegli un'altra lega in alto.
Der Ergebnisdienst antwortet gerade nicht.¦The results service is not responding right now.¦Sonuç servisi şu anda yanıt vermiyor.¦Servis za rezultate trenutno ne odgovara.¦Servis za rezultate trenutačno ne odgovara.¦Servis za rezultate trenutno ne odgovara.¦El servicio de resultados no responde en este momento.¦Le service de résultats ne répond pas pour le moment.¦Il servizio dei risultati al momento non risponde.
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦As of {0}. The results service is not responding right now.¦Son durum {0}. Sonuç servisi şu anda yanıt vermiyor.¦Stanje u {0}. Servis za rezultate trenutno ne odgovara.¦Stanje u {0}. Servis za rezultate trenutačno ne odgovara.¦Stanje u {0}. Servis za rezultate trenutno ne odgovara.¦Datos de las {0}. El servicio de resultados no responde en este momento.¦Données de {0}. Le service de résultats ne répond pas pour le moment.¦Dati delle {0}. Il servizio dei risultati al momento non risponde.
Prüfe die Internetverbindung oder versuche es später noch einmal.¦Check your internet connection or try again later.¦İnternet bağlantını kontrol et veya daha sonra tekrar dene.¦Provjeri internetsku vezu ili pokušaj ponovo kasnije.¦Provjeri internetsku vezu ili pokušaj ponovno kasnije.¦Proveri internet vezu ili pokušaj ponovo kasnije.¦Comprueba la conexión a internet o inténtalo más tarde.¦Vérifie ta connexion internet ou réessaie plus tard.¦Controlla la connessione a internet o riprova più tardi.
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦For this sport the results service only shows the current tournaments and weekends.¦Sonuç servisi burada yalnızca devam eden turnuvaları ve hafta sonlarını gösterir.¦Servis za rezultate ovdje prikazuje samo tekuće turnire i vikende.¦Servis za rezultate ovdje prikazuje samo tekuće turnire i vikende.¦Servis za rezultate ovde prikazuje samo tekuće turnire i vikende.¦El servicio de resultados solo muestra aquí los torneos y fines de semana en curso.¦Le service de résultats n’affiche ici que les tournois et week-ends en cours.¦Il servizio dei risultati mostra qui solo i tornei e i weekend in corso.
Für diese Sportart gibt es keinen Kalender.¦There is no calendar for this sport.¦Bu spor dalı için takvim yok.¦Za ovaj sport nema kalendara.¦Za ovaj sport nema kalendara.¦Za ovaj sport nema kalendara.¦No hay calendario para este deporte.¦Il n’y a pas de calendrier pour ce sport.¦Per questo sport non c'è un calendario.
Keine Spiele an diesem Tag¦No games on this day¦Bu gün maç yok¦Nema utakmica tog dana¦Nema utakmica toga dana¦Nema utakmica tog dana¦No hay partidos ese día¦Aucun match ce jour-là¦Nessuna partita in questo giorno
Heute keine Spiele in deinen Ligen.¦No games in your leagues today.¦Bugün liglerinde maç yok.¦Danas nema utakmica u tvojim ligama.¦Danas nema utakmica u tvojim ligama.¦Danas nema utakmica u tvojim ligama.¦Hoy no hay partidos en tus ligas.¦Aucun match dans tes ligues aujourd’hui.¦Oggi non ci sono partite nelle tue leghe.
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦Below are the next games of your teams and sports from the TV guide.¦Aşağıda takımlarının sonraki maçları ve TV programındaki spor yayınları var.¦Ispod su sljedeće utakmice tvojih timova i sport iz TV programa.¦Ispod su sljedeće utakmice tvojih timova i sport iz TV programa.¦Ispod su sledeće utakmice tvojih timova i sport iz TV programa.¦Debajo están los próximos partidos de tus equipos y el deporte de la guía de TV.¦Tu trouves ci-dessous les prochains matchs de tes équipes et le sport du guide TV.¦Sotto trovi le prossime partite delle tue squadre e lo sport della guida TV.
Nur im Archiv¦In the archive only¦Yalnızca arşivde¦Samo u arhivi¦Samo u arhivi¦Samo u arhivi¦Solo en el archivo¦Seulement dans l’archive¦Solo nell'archivio
Erinnerung entfernen¦Remove reminder¦Hatırlatıcıyı kaldır¦Ukloni podsjetnik¦Ukloni podsjetnik¦Ukloni podsetnik¦Quitar recordatorio¦Supprimer le rappel¦Rimuovi promemoria
Menü oder OK lang: Ansehen und Erinnern¦Menu or hold OK: Watch and remind me¦Menü veya OK'e basılı tut: İzle ve hatırlat¦Meni ili dugo OK: Gledaj i podsjeti me¦Izbornik ili dugo OK: Gledaj i podsjeti me¦Meni ili dugo OK: Gledaj i podseti me¦Menú o mantener OK: Ver y recordar¦Menu ou OK long : Regarder et rappeler¦Menu o OK lungo: Guarda e ricorda
"""

val DictT390Nl = """
Liga¦Competitie
Datum¦Datum
Meine Teams & Ligen¦Mijn teams en competities
Zum Spiel¦Naar de wedstrijd
Sender einschalten¦Zender aanzetten
Von Anfang an ansehen¦Vanaf het begin kijken
Sender wird gesucht¦Zender wordt gezocht
Sender für dieses Spiel¦Zenders voor deze wedstrijd
Kein passender Sender in deiner Playlist¦Geen passende zender in je playlist
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦De app zoekt in je tv-gids en in je zendernamen. Je kunt de zender ook zelf toewijzen; de app onthoudt dat voor deze wedstrijd.
Sport im TV-Programm¦Sport op tv
Gerade läuft keine passende Sendung.¦Er is nu geen passende uitzending.
Teams suchen¦Teams zoeken
Teams auswählen¦Teams kiezen
Wettbewerbe auswählen¦Competities kiezen
Noch keine Teams gemerkt¦Nog geen teams bewaard
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦Bewaar je teams. Dan staan hier hun volgende wedstrijden en uitslagen en krijg je meldingen bij de aftrap en doelpunten.
Ganze Tabelle¦Volledige stand
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦Alle competities zijn uitgeschakeld. Zet in de instellingen aan welke je wilt volgen.
Den Filter findest du oben rechts.¦Het filter staat rechtsboven.
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦Geen team in deze competitie heet zo. Kies bovenaan een andere competitie.
Der Ergebnisdienst antwortet gerade nicht.¦De uitslagendienst reageert nu niet.
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦Stand van {0}. De uitslagendienst reageert nu niet.
Prüfe die Internetverbindung oder versuche es später noch einmal.¦Controleer de internetverbinding of probeer het later opnieuw.
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦De uitslagendienst toont hier alleen de lopende toernooien en weekenden.
Für diese Sportart gibt es keinen Kalender.¦Voor deze sport is er geen kalender.
Keine Spiele an diesem Tag¦Geen wedstrijden op deze dag
Heute keine Spiele in deinen Ligen.¦Vandaag geen wedstrijden in je competities.
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦Hieronder staan de volgende wedstrijden van je teams en sport uit de tv-gids.
Nur im Archiv¦Alleen in het archief
Erinnerung entfernen¦Herinnering verwijderen
Menü oder OK lang: Ansehen und Erinnern¦Menu of OK ingedrukt houden: Kijken en herinneren
"""

val DictT390Ar = """
Liga¦الدوري
Datum¦التاريخ
Meine Teams & Ligen¦فرقي ودورياتي
Zum Spiel¦إلى المباراة
Sender einschalten¦تشغيل القناة
Von Anfang an ansehen¦المشاهدة من البداية
Sender wird gesucht¦جارٍ البحث عن القناة
Sender für dieses Spiel¦قنوات هذه المباراة
Kein passender Sender in deiner Playlist¦لا توجد قناة مناسبة في قائمتك
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦يبحث التطبيق في دليل التلفاز وفي أسماء قنواتك. يمكنك أيضًا تعيين القناة بنفسك، وسيتذكرها التطبيق لهذه المباراة.
Sport im TV-Programm¦الرياضة على التلفاز
Gerade läuft keine passende Sendung.¦لا يوجد برنامج مناسب الآن.
Teams suchen¦البحث عن فرق
Teams auswählen¦اختيار الفرق
Wettbewerbe auswählen¦اختيار البطولات
Noch keine Teams gemerkt¦لا توجد فرق محفوظة بعد
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦احفظ فرقك. ستظهر هنا مبارياتها القادمة ونتائجها، وستصلك تنبيهات عند البداية والأهداف.
Ganze Tabelle¦الترتيب الكامل
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦جميع البطولات متوقفة. فعّل في الإعدادات ما تريد متابعته.
Den Filter findest du oben rechts.¦تجد عامل التصفية في الأعلى.
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦لا يوجد فريق بهذا الاسم في هذا الدوري. اختر دوريًا آخر في الأعلى.
Der Ergebnisdienst antwortet gerade nicht.¦خدمة النتائج لا تستجيب الآن.
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦آخر تحديث {0}. خدمة النتائج لا تستجيب الآن.
Prüfe die Internetverbindung oder versuche es später noch einmal.¦تحقق من اتصال الإنترنت أو حاول مرة أخرى لاحقًا.
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦تعرض خدمة النتائج هنا البطولات وعطلات نهاية الأسبوع الجارية فقط.
Für diese Sportart gibt es keinen Kalender.¦لا يوجد تقويم لهذه الرياضة.
Keine Spiele an diesem Tag¦لا توجد مباريات في هذا اليوم
Heute keine Spiele in deinen Ligen.¦لا توجد مباريات اليوم في دورياتك.
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦في الأسفل المباريات القادمة لفرقك والرياضة من دليل التلفاز.
Nur im Archiv¦في الأرشيف فقط
Erinnerung entfernen¦إزالة التذكير
Menü oder OK lang: Ansehen und Erinnern¦القائمة أو ضغط OK مطولًا: المشاهدة والتذكير
"""

val DictT390Pl = """
Liga¦Liga
Datum¦Data
Meine Teams & Ligen¦Moje drużyny i ligi
Zum Spiel¦Do meczu
Sender einschalten¦Włącz kanał
Von Anfang an ansehen¦Oglądaj od początku
Sender wird gesucht¦Szukanie kanału
Sender für dieses Spiel¦Kanały dla tego meczu
Kein passender Sender in deiner Playlist¦Brak pasującego kanału na twojej playliście
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦Aplikacja szuka w przewodniku TV i w nazwach twoich kanałów. Kanał możesz też przypisać samodzielnie; aplikacja zapamięta go dla tego meczu.
Sport im TV-Programm¦Sport w TV
Gerade läuft keine passende Sendung.¦Teraz nie ma pasującego programu.
Teams suchen¦Szukaj drużyn
Teams auswählen¦Wybierz drużyny
Wettbewerbe auswählen¦Wybierz rozgrywki
Noch keine Teams gemerkt¦Brak zapisanych drużyn
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦Zapisz swoje drużyny. Tutaj pojawią się ich najbliższe mecze i wyniki, a ty dostaniesz powiadomienia o rozpoczęciu i golach.
Ganze Tabelle¦Cała tabela
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦Wszystkie rozgrywki są wyłączone. Włącz w ustawieniach te, które chcesz śledzić.
Den Filter findest du oben rechts.¦Filtr znajduje się w prawym górnym rogu.
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦Żadna drużyna w tej lidze tak się nie nazywa. Wybierz u góry inną ligę.
Der Ergebnisdienst antwortet gerade nicht.¦Serwis wyników teraz nie odpowiada.
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦Stan z {0}. Serwis wyników teraz nie odpowiada.
Prüfe die Internetverbindung oder versuche es später noch einmal.¦Sprawdź połączenie z internetem lub spróbuj później.
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦Serwis wyników pokazuje tu tylko trwające turnieje i weekendy.
Für diese Sportart gibt es keinen Kalender.¦Dla tego sportu nie ma kalendarza.
Keine Spiele an diesem Tag¦Brak meczów tego dnia
Heute keine Spiele in deinen Ligen.¦Dziś brak meczów w twoich ligach.
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦Poniżej są najbliższe mecze twoich drużyn i sport z programu TV.
Nur im Archiv¦Tylko w archiwum
Erinnerung entfernen¦Usuń przypomnienie
Menü oder OK lang: Ansehen und Erinnern¦Menu lub przytrzymaj OK: Oglądaj i przypomnij
"""

val DictT390Zh = """
Liga¦联赛
Datum¦日期
Meine Teams & Ligen¦我的球队和联赛
Zum Spiel¦前往比赛
Sender einschalten¦切换到频道
Von Anfang an ansehen¦从头观看
Sender wird gesucht¦正在查找频道
Sender für dieses Spiel¦本场比赛的频道
Kein passender Sender in deiner Playlist¦播放列表中没有匹配的频道
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦应用会在电视指南和频道名称中查找。你也可以自己指定频道，应用会为本场比赛记住它。
Sport im TV-Programm¦电视体育节目
Gerade läuft keine passende Sendung.¦目前没有匹配的节目。
Teams suchen¦查找球队
Teams auswählen¦选择球队
Wettbewerbe auswählen¦选择赛事
Noch keine Teams gemerkt¦还没有收藏球队
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦收藏你的球队。这里会显示它们接下来的比赛和结果，开赛和进球时你会收到提醒。
Ganze Tabelle¦完整积分榜
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦所有赛事都已关闭。请在设置中开启你想关注的赛事。
Den Filter findest du oben rechts.¦筛选按钮在右上角。
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦该联赛中没有这个名称的球队。请在上方选择其他联赛。
Der Ergebnisdienst antwortet gerade nicht.¦比分服务目前没有响应。
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦数据截至 {0}。比分服务目前没有响应。
Prüfe die Internetverbindung oder versuche es später noch einmal.¦请检查网络连接，或稍后再试。
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦比分服务在这里只显示正在进行的赛事和比赛周末。
Für diese Sportart gibt es keinen Kalender.¦该运动没有赛程日历。
Keine Spiele an diesem Tag¦当天没有比赛
Heute keine Spiele in deinen Ligen.¦你的联赛今天没有比赛。
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦下面是你的球队接下来的比赛和电视节目中的体育内容。
Nur im Archiv¦仅限回看
Erinnerung entfernen¦移除提醒
Menü oder OK lang: Ansehen und Erinnern¦菜单键或长按 OK：观看和提醒
"""

val DictT390Pt = """
Liga¦Liga
Datum¦Data
Meine Teams & Ligen¦As minhas equipas e ligas
Zum Spiel¦Ir para o jogo
Sender einschalten¦Ligar o canal
Von Anfang an ansehen¦Ver desde o início
Sender wird gesucht¦A procurar canal
Sender für dieses Spiel¦Canais para este jogo
Kein passender Sender in deiner Playlist¦Nenhum canal adequado na tua lista
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦A app procura no teu guia de TV e nos nomes dos teus canais. Também podes atribuir o canal; a app memoriza-o para este jogo.
Sport im TV-Programm¦Desporto na TV
Gerade läuft keine passende Sendung.¦De momento não há nenhum programa adequado.
Teams suchen¦Procurar equipas
Teams auswählen¦Escolher equipas
Wettbewerbe auswählen¦Escolher competições
Noch keine Teams gemerkt¦Ainda não há equipas guardadas
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦Guarda as tuas equipas. Os próximos jogos e resultados aparecem aqui e recebes avisos de início e de golos.
Ganze Tabelle¦Classificação completa
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦Todas as competições estão desligadas. Liga nas definições as que queres seguir.
Den Filter findest du oben rechts.¦O filtro está em cima à direita.
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦Nenhuma equipa desta liga tem esse nome. Escolhe outra liga em cima.
Der Ergebnisdienst antwortet gerade nicht.¦O serviço de resultados não responde de momento.
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦Dados das {0}. O serviço de resultados não responde de momento.
Prüfe die Internetverbindung oder versuche es später noch einmal.¦Verifica a ligação à internet ou tenta mais tarde.
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦O serviço de resultados mostra aqui apenas os torneios e fins de semana em curso.
Für diese Sportart gibt es keinen Kalender.¦Não há calendário para este desporto.
Keine Spiele an diesem Tag¦Sem jogos neste dia
Heute keine Spiele in deinen Ligen.¦Hoje não há jogos nas tuas ligas.
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦Em baixo estão os próximos jogos das tuas equipas e o desporto do guia de TV.
Nur im Archiv¦Só no arquivo
Erinnerung entfernen¦Remover lembrete
Menü oder OK lang: Ansehen und Erinnern¦Menu ou manter OK: Ver e lembrar
"""

val DictT390He = """
Liga¦ליגה
Datum¦תאריך
Meine Teams & Ligen¦הקבוצות והליגות שלי
Zum Spiel¦למשחק
Sender einschalten¦מעבר לערוץ
Von Anfang an ansehen¦צפייה מההתחלה
Sender wird gesucht¦מחפש ערוץ
Sender für dieses Spiel¦ערוצים למשחק הזה
Kein passender Sender in deiner Playlist¦אין ערוץ מתאים ברשימה שלך
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦האפליקציה מחפשת במדריך השידורים ובשמות הערוצים שלך. אפשר גם לשייך ערוץ ידנית, והאפליקציה תזכור אותו למשחק הזה.
Sport im TV-Programm¦ספורט בטלוויזיה
Gerade läuft keine passende Sendung.¦אין כרגע תוכנית מתאימה.
Teams suchen¦חיפוש קבוצות
Teams auswählen¦בחירת קבוצות
Wettbewerbe auswählen¦בחירת תחרויות
Noch keine Teams gemerkt¦עדיין לא נשמרו קבוצות
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦שמרו את הקבוצות שלכם. כאן יופיעו המשחקים הבאים והתוצאות שלהן, ותקבלו התראות על פתיחה ועל שערים.
Ganze Tabelle¦הטבלה המלאה
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦כל התחרויות כבויות. הפעילו בהגדרות את אלה שתרצו לעקוב אחריהן.
Den Filter findest du oben rechts.¦המסנן נמצא למעלה.
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦אין בליגה הזאת קבוצה בשם הזה. בחרו ליגה אחרת למעלה.
Der Ergebnisdienst antwortet gerade nicht.¦שירות התוצאות אינו מגיב כרגע.
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦נכון ל-{0}. שירות התוצאות אינו מגיב כרגע.
Prüfe die Internetverbindung oder versuche es später noch einmal.¦בדקו את החיבור לאינטרנט או נסו שוב מאוחר יותר.
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦שירות התוצאות מציג כאן רק טורנירים וסופי שבוע שמתקיימים עכשיו.
Für diese Sportart gibt es keinen Kalender.¦אין לוח משחקים לענף הזה.
Keine Spiele an diesem Tag¦אין משחקים ביום הזה
Heute keine Spiele in deinen Ligen.¦אין היום משחקים בליגות שלך.
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦למטה המשחקים הבאים של הקבוצות שלך וספורט ממדריך השידורים.
Nur im Archiv¦רק בארכיון
Erinnerung entfernen¦הסרת התזכורת
Menü oder OK lang: Ansehen und Erinnern¦תפריט או לחיצה ארוכה על OK: צפייה ותזכורת
"""

val DictT390Uk = """
Liga¦Ліга
Datum¦Дата
Meine Teams & Ligen¦Мої команди та ліги
Zum Spiel¦До матчу
Sender einschalten¦Увімкнути канал
Von Anfang an ansehen¦Дивитися з початку
Sender wird gesucht¦Пошук каналу
Sender für dieses Spiel¦Канали для цього матчу
Kein passender Sender in deiner Playlist¦У твоєму списку немає відповідного каналу
Gesucht wird in deinem TV-Guide und in deinen Sendernamen. Du kannst den Sender auch selbst zuordnen; die App merkt sich das für dieses Spiel.¦Застосунок шукає в телепрограмі та в назвах твоїх каналів. Канал можна призначити й самостійно; застосунок запам’ятає його для цього матчу.
Sport im TV-Programm¦Спорт у телепрограмі
Gerade läuft keine passende Sendung.¦Зараз немає відповідної передачі.
Teams suchen¦Пошук команд
Teams auswählen¦Вибрати команди
Wettbewerbe auswählen¦Вибрати змагання
Noch keine Teams gemerkt¦Ще немає збережених команд
Merke dir deine Teams. Dann stehen hier ihre nächsten Spiele und Ergebnisse, und du bekommst Hinweise zu Anstoß und Toren.¦Збережи свої команди. Тут з’являться їхні наступні матчі та результати, а ти отримуватимеш сповіщення про початок і голи.
Ganze Tabelle¦Уся таблиця
Alle Wettbewerbe sind ausgeschaltet. Schalte in den Einstellungen die ein, die du verfolgen willst.¦Усі змагання вимкнено. Увімкни в налаштуваннях ті, за якими хочеш стежити.
Den Filter findest du oben rechts.¦Фільтр розташований угорі праворуч.
In dieser Liga heißt kein Team so. Wähle oben eine andere Liga.¦У цій лізі немає команди з такою назвою. Вибери вгорі іншу лігу.
Der Ergebnisdienst antwortet gerade nicht.¦Служба результатів зараз не відповідає.
Stand {0}. Der Ergebnisdienst antwortet gerade nicht.¦Станом на {0}. Служба результатів зараз не відповідає.
Prüfe die Internetverbindung oder versuche es später noch einmal.¦Перевір підключення до інтернету або спробуй пізніше.
Der Ergebnisdienst zeigt hier nur die laufenden Turniere und Wochenenden.¦Служба результатів показує тут лише поточні турніри та вікенди.
Für diese Sportart gibt es keinen Kalender.¦Для цього виду спорту немає календаря.
Keine Spiele an diesem Tag¦Цього дня матчів немає
Heute keine Spiele in deinen Ligen.¦Сьогодні у твоїх лігах немає матчів.
Darunter stehen die nächsten Spiele deiner Teams und Sport aus dem TV-Programm.¦Нижче наступні матчі твоїх команд і спорт із телепрограми.
Nur im Archiv¦Лише в архіві
Erinnerung entfernen¦Видалити нагадування
Menü oder OK lang: Ansehen und Erinnern¦Меню або довге OK: Дивитися й нагадати
"""
