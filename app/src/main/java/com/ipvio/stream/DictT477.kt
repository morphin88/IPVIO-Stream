package com.ipvio.stream

// T-477 (B-605): the words that find a single setting in the settings search (SETTING_HITS in SettingsHub.kt), translated.
// They are searched, never shown. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it (hr empty = bs), the other languages in their own
// blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the translation key
// (CLAUDE.md section 5): a changed word list in SETTING_HITS needs the same change here (SettingsSearchIndexTest).

/** Registers the rows of T-477 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT477Texts() {
    I18nCore.load(DictT477)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT477Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT477Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT477Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT477Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT477Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT477He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT477Uk)
}

val DictT477 = """
start tab beim start¦launch startup opening page¦açılış başlangıç sayfası¦pokretanje početna stranica¦¦покретање почетна страница¦inicio arranque pestaña¦démarrage lancement onglet¦avvio apertura scheda
autostart live sender¦autostart launch TV station¦otomatik başlatma canlı yayın¦automatsko pokretanje uživo program¦¦аутоматско покретање уживо канал¦inicio automático directo emisora¦démarrage automatique direct télé¦avvio automatico diretta emittente
weiterschauen resume¦resume continue watching¦devam et kaldığın yerden¦nastavi gledanje¦¦настави гледање¦reanudar seguir viendo¦reprendre continuer¦riprendi continua a guardare
kategorien menü¦categories menu groups¦kategoriler menü gruplar¦kategorije meni grupe¦¦категорије мени групе¦categorías menú grupos¦catégories menu groupes¦categorie menu gruppi
suche tastatur keyboard¦search keyboard typing¦arama klavye yazma¦pretraga tastatura kucanje¦¦претрага тастатура куцање¦buscar teclado escribir¦recherche clavier saisie¦cerca tastiera digitazione
zurück beenden exit¦back quit exit close¦geri çıkış kapat¦nazad izlaz zatvaranje¦¦назад излаз затварање¦atrás salir cerrar¦retour quitter fermer¦indietro esci chiudi
bildschirmschoner ruhezustand¦screensaver sleep standby¦ekran koruyucu uyku¦čuvar ekrana mirovanje¦¦чувар екрана мировање¦salvapantallas reposo suspensión¦économiseur veille¦salvaschermo sospensione
performance schwaches gerät¦performance slow weak device speed¦performans yavaş cihaz hız¦performanse spor slab uređaj brzina¦¦перформансе спор слаб уређај брзина¦rendimiento lento velocidad¦performances lent vitesse¦prestazioni lento velocità
trailer detail¦trailer preview detail page¦fragman ayrıntı sayfası¦trejler stranica s detaljima¦¦трејлер страница са детаљима¦tráiler ficha¦bande-annonce fiche¦trailer scheda
trailer startseite¦trailer home screen¦fragman ana sayfa¦trejler početna¦¦трејлер почетна¦tráiler pantalla de inicio¦bande-annonce accueil¦trailer schermata iniziale
handy querformat landscape¦phone rotate landscape¦telefon döndürme yatay¦mobitel okretanje vodoravno¦¦мобилни окретање водоравно¦móvil girar horizontal¦téléphone rotation paysage¦telefono rotazione orizzontale
language deutsch englisch¦language German English translation¦dil Almanca İngilizce çeviri¦jezik njemački engleski prijevod¦¦језик немачки енглески превод¦idioma alemán inglés traducción¦langue allemand anglais traduction¦lingua tedesco inglese traduzione
uhr 24 stunden 12¦clock 24 hours 12¦saat 24 12¦sat 24 sata 12¦¦сат 24 сата 12¦reloj 24 horas 12¦horloge 24 heures 12¦orologio 24 ore 12
uhr zone region¦clock zone region¦saat bölge¦sat zona regija¦¦сат зона регија¦reloj huso región¦horloge fuseau région¦orologio fuso regione
karten poster grid ansicht¦cards posters grid view¦kartlar afişler ızgara görünüm¦kartice plakati mreža prikaz¦¦картице плакати мрежа приказ¦tarjetas carteles cuadrícula vista¦cartes affiches grille vue¦schede locandine griglia vista
cover szenenbild ansicht¦cover poster scene artwork view¦kapak afiş sahne görünüm¦omot plakat scena prikaz¦¦омот плакат сцена приказ¦portada cartel escena vista¦jaquette affiche scène vue¦copertina locandina scena vista
preview vorschau¦preview¦önizleme¦pregled¦¦преглед¦vista previa¦aperçu¦anteprima
banner slideshow startseite¦banner slideshow home¦afiş slayt gösterisi ana sayfa¦baner slajdovi početna¦¦банер слајдови почетна¦banner carrusel inicio¦bannière diaporama accueil¦banner presentazione home
raster kino liste grid cinema¦grid cinema list layout¦ızgara sinema liste düzen¦mreža kino lista raspored¦¦мрежа биоскоп листа распоред¦cuadrícula cine lista diseño¦grille cinéma liste disposition¦griglia cinema elenco disposizione
raster spalten kino grid columns¦grid columns cinema¦ızgara sütun sinema¦mreža stupci kino¦¦мрежа колоне биоскоп¦cuadrícula columnas cine¦grille colonnes cinéma¦griglia colonne cinema
sortierung sort¦sort order¦sıralama düzeni¦sortiranje redoslijed¦¦сортирање редослед¦ordenar orden¦tri ordre¦ordinamento ordine
kategorien kacheln liste¦categories tiles list¦kategoriler karolar liste¦kategorije pločice lista¦¦категорије плочице листа¦categorías mosaicos lista¦catégories tuiles liste¦categorie riquadri elenco
sidebar menü¦sidebar menu navigation¦kenar çubuğu menü gezinme¦bočna traka meni navigacija¦¦бочна трака мени навигација¦barra lateral menú navegación¦barre latérale menu navigation¦barra laterale menu navigazione
text schrift font¦text font letters¦metin yazı tipi harf¦tekst font slova¦¦текст фонт слова¦texto fuente letra¦texte police caractères¦testo carattere font
theme farbe color design¦theme color colour design dark¦tema renk tasarım koyu¦tema boja dizajn tamno¦¦тема боја дизајн тамно¦tema color diseño oscuro¦thème couleur design sombre¦tema colore design scuro
farbe color¦color colour accent¦renk vurgu¦boja naglasak¦¦боја нагласак¦color acento¦couleur accent¦colore accento
größe skalierung scale size¦size scale zoom¦boyut ölçek yakınlaştırma¦veličina skaliranje uvećanje¦¦величина скалирање увећање¦tamaño escala zoom¦taille échelle zoom¦dimensione scala zoom
bewegung motion¦motion movement effects¦hareket efektler¦kretanje pokreti efekti¦¦кретање покрети ефекти¦movimiento efectos¦mouvement effets¦movimento effetti
fokus focus markierung weiß akzent umrandung rahmen¦focus highlight white accent outline frame¦odak vurgu beyaz çerçeve¦fokus isticanje bijelo okvir¦¦фокус истицање бело оквир¦foco resaltado blanco borde marco¦focus surbrillance blanc contour cadre¦focus evidenziazione bianco bordo cornice
kalibrieren overscan rand¦calibrate overscan edge border¦kalibrasyon taşma kenar¦kalibracija rub ivica¦¦калибрација руб ивица¦calibrar sobrebarrido borde¦calibrer surbalayage bord¦calibrare overscan bordo
uhr clock¦clock time¦saat zaman¦sat vrijeme¦¦сат време¦reloj hora¦horloge heure¦orologio ora
menü reihenfolge sidebar¦menu order sort sidebar¦menü sıra kenar çubuğu¦meni redoslijed bočna traka¦¦мени редослед бочна трака¦menú orden barra lateral¦menu ordre barre latérale¦menu ordine barra laterale
player spulen seek¦player seek forward rewind¦oynatıcı ileri geri sarma¦plejer premotavanje¦¦плејер премотавање¦reproductor avanzar rebobinar¦lecteur avancer reculer¦lettore avanti indietro
player format aspect¦player aspect ratio picture format¦oynatıcı en boy oranı görüntü¦plejer omjer slike format¦¦плејер однос слике формат¦reproductor relación de aspecto formato¦lecteur format d’image¦lettore proporzioni formato
player controls¦player controls buttons¦oynatıcı kontroller düğmeler¦plejer kontrole dugmad¦¦плејер контроле дугмад¦reproductor controles botones¦lecteur commandes boutons¦lettore comandi pulsanti
player info technik¦player info technical details resolution¦oynatıcı bilgi teknik çözünürlük¦plejer info tehnički podaci rezolucija¦¦плејер инфо технички подаци резолуција¦reproductor información técnica resolución¦lecteur infos techniques résolution¦lettore informazioni tecniche risoluzione
serie intro¦series intro opening¦dizi giriş jeneriği¦serija uvod špica¦¦серија увод шпица¦serie intro cabecera¦série générique¦serie sigla
serie autoplay folge¦series autoplay episode¦dizi otomatik oynatma bölüm¦serija automatska reprodukcija epizoda¦¦серија аутоматска репродукција епизода¦serie reproducción automática episodio¦série lecture automatique épisode¦serie riproduzione automatica episodio
player clock¦player clock time¦oynatıcı saat¦plejer sat¦¦плејер сат¦reproductor reloj hora¦lecteur horloge heure¦lettore orologio ora
buffer netz¦buffering network lag stutter¦tampon ağ takılma donma¦međuspremnik mreža zastajkivanje¦¦бафер мрежа застајкивање¦búfer red cortes¦tampon réseau saccades¦buffer rete scatti
untertitel subtitles cc¦subtitles captions cc¦altyazı cc¦titlovi cc¦¦титлови cc¦subtítulos cc¦sous-titres cc¦sottotitoli cc
audio ton sprache¦audio sound language track¦ses dil parça¦zvuk audio jezik¦¦звук аудио језик¦audio sonido idioma pista¦audio son langue piste¦audio suono lingua traccia
genre kategorien¦genre categories¦tür kategoriler¦žanr kategorije¦¦жанр категорије¦género categorías¦genre catégories¦genere categorie
live guide programm epg¦TV guide programme schedule EPG listings¦yayın akışı rehber EPG¦TV vodič raspored programa EPG¦¦ТВ водич распоред програма EPG¦guía de televisión programación EPG¦guide TV programme EPG¦guida TV programmazione EPG
live tv kategorie¦live TV category genre¦canlı TV kategori tür¦TV uživo kategorija žanr¦¦ТВ уживо категорија жанр¦TV en directo categoría género¦TV en direct catégorie genre¦TV in diretta categoria genere
live sender zeilen¦live channels rows list size¦canlı kanal satırları liste¦uživo kanali redovi lista¦¦уживо канали редови листа¦directo canales filas lista¦direct chaînes lignes liste¦diretta canali righe elenco
player tasten knöpfe buttons live score overlay reihenfolge¦player keys buttons live score overlay order¦oynatıcı tuşlar düğmeler canlı skor sıra¦plejer tipke dugmad rezultat uživo redoslijed¦¦плејер тастери дугмад резултат уживо редослед¦reproductor teclas botones marcador en directo orden¦lecteur touches boutons score en direct ordre¦lettore tasti pulsanti punteggio dal vivo ordine
playlist liste¦playlist list m3u xtream¦oynatma listesi m3u xtream¦playlista lista m3u xtream¦¦плејлиста листа m3u xtream¦lista de reproducción m3u xtream¦liste de lecture m3u xtream¦elenco playlist m3u xtream
serien staffel¦series seasons¦diziler sezon¦serije sezone¦¦серије сезоне¦series temporadas¦séries saisons¦serie stagioni
refresh update aktualisieren¦refresh update reload automatic¦yenileme güncelleme otomatik¦osvježavanje ažuriranje automatski¦¦освежавање ажурирање аутоматски¦actualizar recargar automático¦actualiser recharger automatique¦aggiornare ricaricare automatico
sprache inhalte filter¦language content filter¦dil içerik filtre¦jezik sadržaj filter¦¦језик садржај филтер¦idioma contenido filtro¦langue contenu filtre¦lingua contenuti filtro
profil konto¦profile account user¦profil hesap kullanıcı¦profil račun korisnik¦¦профил налог корисник¦perfil cuenta usuario¦profil compte utilisateur¦profilo account utente
profil start¦profile startup¦profil açılış¦profil pokretanje¦¦профил покретање¦perfil inicio¦profil démarrage¦profilo avvio
api key tmdb schlüssel¦API key TMDB¦API anahtarı TMDB¦API ključ TMDB¦¦API кључ TMDB¦clave API TMDB¦clé API TMDB¦chiave API TMDB
pin passwort jugendschutz¦PIN password parental control child lock¦PIN şifre ebeveyn çocuk kilidi¦PIN lozinka roditeljska kontrola djeca¦¦PIN лозинка родитељска контрола деца¦PIN contraseña control parental niños¦PIN mot de passe contrôle parental enfants¦PIN password controllo genitori bambini
adult erwachsene jugendschutz¦adult parental control¦yetişkin ebeveyn kontrolü¦odrasli roditeljska kontrola¦¦одрасли родитељска контрола¦adultos control parental¦adultes contrôle parental¦adulti controllo genitori
cache speicher storage¦cache storage memory space¦önbellek depolama bellek alan¦predmemorija pohrana memorija prostor¦¦кеш складиште меморија простор¦caché almacenamiento memoria espacio¦cache stockage mémoire espace¦cache archiviazione memoria spazio
backup sicherung¦backup save¦yedek kaydetme¦sigurnosna kopija¦¦резервна копија¦copia de seguridad¦sauvegarde¦backup salvataggio
backup restore einspielen¦backup restore import¦yedek geri yükleme içe aktarma¦sigurnosna kopija vraćanje uvoz¦¦резервна копија враћање увоз¦copia restaurar importar¦sauvegarde restaurer importer¦backup ripristino importa
transfer handy wlan wifi¦transfer phone wifi send¦aktarma telefon Wi-Fi gönderme¦prijenos mobitel Wi-Fi slanje¦¦пренос мобилни Wi-Fi слање¦transferir móvil wifi enviar¦transfert téléphone wifi envoyer¦trasferimento telefono wifi inviare
log bericht fehler status¦log report error crash status¦günlük rapor hata çökme durum¦zapisnik izvještaj greška pad status¦¦дневник извештај грешка пад статус¦registro informe error fallo estado¦journal rapport erreur plantage état¦registro rapporto errore crash stato
home startseite reihen¦home screen rows¦ana ekran sıralar¦početna redovi¦¦почетна редови¦inicio filas¦accueil rangées¦home righe
boomer senioren eltern großeltern große kacheln¦boomer seniors parents grandparents big tiles easy¦yaşlılar anne baba büyük karolar kolay¦stariji roditelji bake djedovi velike pločice¦¦старији родитељи баке деке велике плочице¦mayores padres abuelos mosaicos grandes fácil¦seniors parents grands-parents grandes tuiles facile¦anziani genitori nonni riquadri grandi facile
sport liga¦sport league football¦spor lig futbol¦sport liga fudbal¦¦спорт лига фудбал¦deporte liga fútbol¦sport ligue football¦sport campionato calcio
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦sport tabs sections density order overview start tab customize¦spor sekmeler bölümler yoğunluk sıra genel bakış özelleştirme¦sport kartice odjeljci gustoća redoslijed pregled prilagodi¦¦спорт картице одељци густина редослед преглед прилагоди¦deporte pestañas secciones densidad orden resumen personalizar¦sport onglets sections densité ordre aperçu personnaliser¦sport schede sezioni densità ordine panoramica personalizza
update version¦update version new release¦güncelleme sürüm yeni¦ažuriranje verzija nova¦¦ажурирање верзија нова¦actualización versión nueva¦mise à jour version nouvelle¦aggiornamento versione nuova
reset standard¦reset default factory¦sıfırlama varsayılan fabrika¦resetovanje zadano tvorničko¦¦ресетовање подразумевано фабричко¦restablecer predeterminado fábrica¦réinitialiser défaut usine¦ripristina predefinito fabbrica
empfehlung vorschlag stimmung mood picker¦recommendation suggestion mood what to watch¦öneri ruh hali ne izlesem¦preporuka prijedlog raspoloženje šta gledati¦¦препорука предлог расположење шта гледати¦recomendación sugerencia estado de ánimo qué ver¦recommandation suggestion humeur quoi regarder¦consiglio suggerimento umore cosa guardare
"""

val DictT477Nl = """
start tab beim start¦opstarten beginpagina
autostart live sender¦automatisch starten live televisie
weiterschauen resume¦hervatten verder kijken
kategorien menü¦categorieën menu groepen
suche tastatur keyboard¦zoeken toetsenbord typen
zurück beenden exit¦terug afsluiten sluiten
bildschirmschoner ruhezustand¦schermbeveiliging slaapstand
performance schwaches gerät¦prestaties traag snelheid
trailer detail¦trailer detailpagina
trailer startseite¦trailer startscherm
handy querformat landscape¦telefoon draaien liggend
language deutsch englisch¦taal Duits Engels vertaling
uhr 24 stunden 12¦klok 24 uur 12
uhr zone region¦klok zone regio
karten poster grid ansicht¦kaarten posters raster weergave
cover szenenbild ansicht¦hoes poster scène weergave
preview vorschau¦voorbeeld
banner slideshow startseite¦banner diavoorstelling start
raster kino liste grid cinema¦raster bioscoop lijst indeling
raster spalten kino grid columns¦raster kolommen bioscoop
sortierung sort¦sorteren volgorde
kategorien kacheln liste¦categorieën tegels lijst
sidebar menü¦zijbalk menu navigatie
text schrift font¦tekst lettertype letters
theme farbe color design¦thema kleur ontwerp donker
farbe color¦kleur accent
größe skalierung scale size¦grootte schaal zoom
bewegung motion¦beweging effecten
fokus focus markierung weiß akzent umrandung rahmen¦focus markering wit rand kader
kalibrieren overscan rand¦kalibreren overscan rand
uhr clock¦klok tijd
menü reihenfolge sidebar¦menu volgorde zijbalk
player spulen seek¦speler vooruit terugspoelen
player format aspect¦speler beeldverhouding formaat
player controls¦speler bediening knoppen
player info technik¦speler info techniek resolutie
serie intro¦serie intro
serie autoplay folge¦serie automatisch afspelen aflevering
player clock¦speler klok tijd
buffer netz¦buffer netwerk haperen
untertitel subtitles cc¦ondertitels cc
audio ton sprache¦audio geluid taal spoor
genre kategorien¦genre categorieën
live guide programm epg¦tv-gids programma EPG
live tv kategorie¦live tv categorie genre
live sender zeilen¦live zenders regels lijst
player tasten knöpfe buttons live score overlay reihenfolge¦speler toetsen knoppen live score volgorde
playlist liste¦afspeellijst m3u xtream
serien staffel¦series seizoenen
refresh update aktualisieren¦vernieuwen bijwerken automatisch
sprache inhalte filter¦taal inhoud filter
profil konto¦profiel account gebruiker
profil start¦profiel opstarten
api key tmdb schlüssel¦API-sleutel TMDB
pin passwort jugendschutz¦pincode wachtwoord ouderlijk toezicht kinderslot
adult erwachsene jugendschutz¦volwassenen ouderlijk toezicht
cache speicher storage¦cache opslag geheugen ruimte
backup sicherung¦back-up reservekopie
backup restore einspielen¦back-up herstellen importeren
transfer handy wlan wifi¦overzetten telefoon wifi verzenden
log bericht fehler status¦logboek rapport fout crash status
home startseite reihen¦startscherm rijen
boomer senioren eltern großeltern große kacheln¦senioren ouders grootouders grote tegels eenvoudig
sport liga¦sport competitie voetbal
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦sport tabbladen secties dichtheid volgorde overzicht aanpassen
update version¦update versie nieuw
reset standard¦herstellen standaard fabriek
empfehlung vorschlag stimmung mood picker¦aanbeveling suggestie stemming wat kijken
"""

val DictT477Ar = """
start tab beim start¦بدء التشغيل صفحة البداية
autostart live sender¦تشغيل تلقائي بث مباشر
weiterschauen resume¦استئناف متابعة المشاهدة
kategorien menü¦فئات قائمة مجموعات
suche tastatur keyboard¦بحث لوحة المفاتيح كتابة
zurück beenden exit¦رجوع خروج إغلاق
bildschirmschoner ruhezustand¦شاشة التوقف السكون
performance schwaches gerät¦أداء بطيء جهاز ضعيف سرعة
trailer detail¦إعلان دعائي صفحة التفاصيل
trailer startseite¦إعلان دعائي الشاشة الرئيسية
handy querformat landscape¦هاتف تدوير أفقي
language deutsch englisch¦لغة الألمانية الإنجليزية ترجمة
uhr 24 stunden 12¦ساعة 24 12
uhr zone region¦ساعة منطقة
karten poster grid ansicht¦بطاقات ملصقات شبكة عرض
cover szenenbild ansicht¦غلاف ملصق مشهد عرض
preview vorschau¦معاينة
banner slideshow startseite¦لافتة عرض شرائح الرئيسية
raster kino liste grid cinema¦شبكة سينما قائمة تخطيط
raster spalten kino grid columns¦شبكة أعمدة سينما
sortierung sort¦فرز ترتيب
kategorien kacheln liste¦فئات مربعات قائمة
sidebar menü¦شريط جانبي قائمة تنقل
text schrift font¦نص خط حروف
theme farbe color design¦سمة لون تصميم داكن
farbe color¦لون تمييز
größe skalierung scale size¦حجم مقياس تكبير
bewegung motion¦حركة مؤثرات
fokus focus markierung weiß akzent umrandung rahmen¦تركيز تحديد أبيض إطار
kalibrieren overscan rand¦معايرة حواف الشاشة
uhr clock¦ساعة وقت
menü reihenfolge sidebar¦قائمة ترتيب شريط جانبي
player spulen seek¦مشغل تقديم ترجيع
player format aspect¦مشغل نسبة العرض تنسيق
player controls¦مشغل أزرار التحكم
player info technik¦مشغل معلومات تقنية الدقة
serie intro¦مسلسل مقدمة
serie autoplay folge¦مسلسل تشغيل تلقائي حلقة
player clock¦مشغل ساعة وقت
buffer netz¦تخزين مؤقت شبكة تقطيع
untertitel subtitles cc¦ترجمة نصية cc
audio ton sprache¦صوت لغة مسار
genre kategorien¦نوع فئات
live guide programm epg¦دليل البرامج التلفزيونية EPG
live tv kategorie¦تلفزيون مباشر فئة نوع
live sender zeilen¦مباشر قنوات صفوف قائمة
player tasten knöpfe buttons live score overlay reihenfolge¦مشغل أزرار النتيجة المباشرة ترتيب
playlist liste¦قائمة تشغيل m3u xtream
serien staffel¦مسلسلات مواسم
refresh update aktualisieren¦تحديث إعادة تحميل تلقائي
sprache inhalte filter¦لغة محتوى تصفية
profil konto¦ملف شخصي حساب مستخدم
profil start¦ملف شخصي بدء التشغيل
api key tmdb schlüssel¦مفتاح API TMDB
pin passwort jugendschutz¦رمز PIN كلمة المرور الرقابة الأبوية أطفال
adult erwachsene jugendschutz¦بالغين الرقابة الأبوية
cache speicher storage¦ذاكرة مؤقتة تخزين مساحة
backup sicherung¦نسخة احتياطية
backup restore einspielen¦نسخة احتياطية استعادة استيراد
transfer handy wlan wifi¦نقل هاتف واي فاي إرسال
log bericht fehler status¦سجل تقرير خطأ تعطل الحالة
home startseite reihen¦الشاشة الرئيسية صفوف
boomer senioren eltern großeltern große kacheln¦كبار السن الوالدين الأجداد مربعات كبيرة سهل
sport liga¦رياضة دوري كرة القدم
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦رياضة علامات تبويب أقسام كثافة ترتيب نظرة عامة تخصيص
update version¦تحديث إصدار جديد
reset standard¦إعادة ضبط افتراضي المصنع
empfehlung vorschlag stimmung mood picker¦توصية اقتراح مزاج ماذا أشاهد
"""

val DictT477Pl = """
start tab beim start¦uruchamianie strona startowa
autostart live sender¦autostart na żywo stacja
weiterschauen resume¦wznów oglądaj dalej
kategorien menü¦kategorie menu grupy
suche tastatur keyboard¦szukanie klawiatura pisanie
zurück beenden exit¦wstecz wyjście zamknij
bildschirmschoner ruhezustand¦wygaszacz uśpienie
performance schwaches gerät¦wydajność wolny słabe urządzenie
trailer detail¦zwiastun strona szczegółów
trailer startseite¦zwiastun ekran główny
handy querformat landscape¦telefon obrót poziomo
language deutsch englisch¦język niemiecki angielski tłumaczenie
uhr 24 stunden 12¦zegar 24 godziny 12
uhr zone region¦zegar strefa region
karten poster grid ansicht¦karty plakaty siatka widok
cover szenenbild ansicht¦okładka plakat kadr widok
preview vorschau¦podgląd
banner slideshow startseite¦baner pokaz slajdów ekran główny
raster kino liste grid cinema¦siatka kino lista układ
raster spalten kino grid columns¦siatka kolumny kino
sortierung sort¦sortowanie kolejność
kategorien kacheln liste¦kategorie kafelki lista
sidebar menü¦pasek boczny menu nawigacja
text schrift font¦tekst czcionka litery
theme farbe color design¦motyw kolor wygląd ciemny
farbe color¦kolor akcent
größe skalierung scale size¦rozmiar skala powiększenie
bewegung motion¦ruch efekty
fokus focus markierung weiß akzent umrandung rahmen¦fokus podświetlenie biały obramowanie ramka
kalibrieren overscan rand¦kalibracja krawędź obraz ucięty
uhr clock¦zegar godzina
menü reihenfolge sidebar¦menu kolejność pasek boczny
player spulen seek¦odtwarzacz przewijanie
player format aspect¦odtwarzacz proporcje obrazu format
player controls¦odtwarzacz sterowanie przyciski
player info technik¦odtwarzacz informacje techniczne rozdzielczość
serie intro¦serial czołówka
serie autoplay folge¦serial autoodtwarzanie odcinek
player clock¦odtwarzacz zegar godzina
buffer netz¦bufor sieć zacinanie
untertitel subtitles cc¦napisy cc
audio ton sprache¦dźwięk język ścieżka
genre kategorien¦gatunek kategorie
live guide programm epg¦przewodnik program telewizyjny EPG
live tv kategorie¦telewizja na żywo kategoria gatunek
live sender zeilen¦na żywo kanały wiersze lista
player tasten knöpfe buttons live score overlay reihenfolge¦odtwarzacz klawisze przyciski wynik na żywo kolejność
playlist liste¦lista odtwarzania m3u xtream
serien staffel¦seriale sezony
refresh update aktualisieren¦odświeżanie aktualizacja automatycznie
sprache inhalte filter¦język treści filtr
profil konto¦profil konto użytkownik
profil start¦profil uruchamianie
api key tmdb schlüssel¦klucz API TMDB
pin passwort jugendschutz¦PIN hasło kontrola rodzicielska dzieci
adult erwachsene jugendschutz¦dla dorosłych kontrola rodzicielska
cache speicher storage¦pamięć podręczna miejsce
backup sicherung¦kopia zapasowa
backup restore einspielen¦kopia przywracanie import
transfer handy wlan wifi¦przenoszenie telefon Wi-Fi wysyłanie
log bericht fehler status¦dziennik raport błąd awaria stan
home startseite reihen¦ekran główny rzędy
boomer senioren eltern großeltern große kacheln¦seniorzy rodzice dziadkowie duże kafelki łatwy
sport liga¦sport liga piłka nożna
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦sport karty sekcje gęstość kolejność przegląd dostosuj
update version¦aktualizacja wersja nowa
reset standard¦reset domyślne fabryczne
empfehlung vorschlag stimmung mood picker¦polecane propozycja nastrój co obejrzeć
"""

val DictT477Zh = """
start tab beim start¦开机 启动页
autostart live sender¦自动启动 直播 电视台
weiterschauen resume¦继续播放 续播
kategorien menü¦分类 菜单 分组
suche tastatur keyboard¦搜索 键盘 输入
zurück beenden exit¦返回 退出 关闭
bildschirmschoner ruhezustand¦屏保 休眠 待机
performance schwaches gerät¦性能 卡顿 低配 速度
trailer detail¦预告片 详情页
trailer startseite¦预告片 首页
handy querformat landscape¦手机 旋转 横屏
language deutsch englisch¦语言 德语 英语 翻译
uhr 24 stunden 12¦时钟 24小时 12小时
uhr zone region¦时钟 时区 地区
karten poster grid ansicht¦卡片 海报 网格 视图
cover szenenbild ansicht¦封面 海报 剧照 视图
preview vorschau¦预览
banner slideshow startseite¦横幅 轮播 首页
raster kino liste grid cinema¦网格 影院 列表 布局
raster spalten kino grid columns¦网格 列数 影院
sortierung sort¦排序 顺序
kategorien kacheln liste¦分类 磁贴 列表
sidebar menü¦侧边栏 菜单 导航
text schrift font¦文字 字体 字号
theme farbe color design¦主题 颜色 外观 深色
farbe color¦颜色 强调色
größe skalierung scale size¦大小 缩放
bewegung motion¦动画 动效
fokus focus markierung weiß akzent umrandung rahmen¦焦点 高亮 白色 边框
kalibrieren overscan rand¦校准 过扫描 边缘
uhr clock¦时钟 时间
menü reihenfolge sidebar¦菜单 顺序 侧边栏
player spulen seek¦播放器 快进 快退
player format aspect¦播放器 画面比例 格式
player controls¦播放器 控制栏 按钮
player info technik¦播放器 信息 分辨率
serie intro¦剧集 片头
serie autoplay folge¦剧集 连播 下一集
player clock¦播放器 时钟 时间
buffer netz¦缓冲 网络 卡顿
untertitel subtitles cc¦字幕 cc
audio ton sprache¦音频 声音 语言 音轨
genre kategorien¦类型 分类
live guide programm epg¦节目单 节目指南 EPG
live tv kategorie¦直播电视 分类 类型
live sender zeilen¦直播 频道 行 列表
player tasten knöpfe buttons live score overlay reihenfolge¦播放器 按键 按钮 实时比分 顺序
playlist liste¦播放列表 m3u xtream
serien staffel¦剧集 季
refresh update aktualisieren¦刷新 更新 自动
sprache inhalte filter¦语言 内容 筛选
profil konto¦个人资料 账户 用户
profil start¦个人资料 启动
api key tmdb schlüssel¦API 密钥 TMDB
pin passwort jugendschutz¦PIN 密码 家长控制 儿童锁
adult erwachsene jugendschutz¦成人内容 家长控制
cache speicher storage¦缓存 存储 内存 空间
backup sicherung¦备份
backup restore einspielen¦备份 恢复 导入
transfer handy wlan wifi¦传输 手机 WiFi 发送
log bericht fehler status¦日志 报告 错误 崩溃 状态
home startseite reihen¦首页 行
boomer senioren eltern großeltern große kacheln¦长辈 父母 祖父母 大图标 简易
sport liga¦体育 联赛 足球
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦体育 标签页 版块 密度 顺序 概览 自定义
update version¦更新 版本 升级
reset standard¦重置 默认 恢复出厂
empfehlung vorschlag stimmung mood picker¦推荐 建议 心情 看什么
"""

val DictT477Pt = """
start tab beim start¦inicialização abertura aba
autostart live sender¦início automático ao vivo emissora
weiterschauen resume¦retomar continuar assistindo
kategorien menü¦categorias menu grupos
suche tastatur keyboard¦busca teclado digitar
zurück beenden exit¦voltar sair fechar
bildschirmschoner ruhezustand¦proteção de tela suspensão
performance schwaches gerät¦desempenho lento velocidade
trailer detail¦trailer detalhes
trailer startseite¦trailer tela inicial
handy querformat landscape¦celular girar paisagem
language deutsch englisch¦idioma alemão inglês tradução
uhr 24 stunden 12¦relógio 24 horas 12
uhr zone region¦relógio fuso região
karten poster grid ansicht¦cartões pôsteres grade visualização
cover szenenbild ansicht¦capa pôster cena visualização
preview vorschau¦prévia
banner slideshow startseite¦banner carrossel início
raster kino liste grid cinema¦grade cinema lista layout
raster spalten kino grid columns¦grade colunas cinema
sortierung sort¦ordenar ordem
kategorien kacheln liste¦categorias blocos lista
sidebar menü¦barra lateral menu navegação
text schrift font¦texto fonte letra
theme farbe color design¦tema cor design escuro
farbe color¦cor destaque
größe skalierung scale size¦tamanho escala zoom
bewegung motion¦movimento efeitos
fokus focus markierung weiß akzent umrandung rahmen¦foco realce branco contorno moldura
kalibrieren overscan rand¦calibrar overscan borda
uhr clock¦relógio hora
menü reihenfolge sidebar¦menu ordem barra lateral
player spulen seek¦player avançar voltar
player format aspect¦player proporção formato
player controls¦player controles botões
player info technik¦player informações técnicas resolução
serie intro¦série abertura
serie autoplay folge¦série reprodução automática episódio
player clock¦player relógio hora
buffer netz¦buffer rede travamento
untertitel subtitles cc¦legendas cc
audio ton sprache¦áudio som idioma faixa
genre kategorien¦gênero categorias
live guide programm epg¦guia de TV programação EPG
live tv kategorie¦TV ao vivo categoria gênero
live sender zeilen¦ao vivo canais linhas lista
player tasten knöpfe buttons live score overlay reihenfolge¦player teclas botões placar ao vivo ordem
playlist liste¦lista de reprodução m3u xtream
serien staffel¦séries temporadas
refresh update aktualisieren¦atualizar recarregar automático
sprache inhalte filter¦idioma conteúdo filtro
profil konto¦perfil conta usuário
profil start¦perfil inicialização
api key tmdb schlüssel¦chave API TMDB
pin passwort jugendschutz¦PIN senha controle parental crianças
adult erwachsene jugendschutz¦adultos controle parental
cache speicher storage¦cache armazenamento memória espaço
backup sicherung¦backup cópia de segurança
backup restore einspielen¦backup restaurar importar
transfer handy wlan wifi¦transferir celular wifi enviar
log bericht fehler status¦registro relatório erro falha status
home startseite reihen¦tela inicial fileiras
boomer senioren eltern großeltern große kacheln¦idosos pais avós blocos grandes fácil
sport liga¦esporte liga futebol
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦esporte abas seções densidade ordem visão geral personalizar
update version¦atualização versão nova
reset standard¦redefinir padrão fábrica
empfehlung vorschlag stimmung mood picker¦recomendação sugestão humor o que assistir
"""

val DictT477He = """
start tab beim start¦הפעלה דף פתיחה
autostart live sender¦הפעלה אוטומטית שידור חי
weiterschauen resume¦המשך צפייה
kategorien menü¦קטגוריות תפריט קבוצות
suche tastatur keyboard¦חיפוש מקלדת הקלדה
zurück beenden exit¦חזרה יציאה סגירה
bildschirmschoner ruhezustand¦שומר מסך שינה
performance schwaches gerät¦ביצועים איטי מכשיר חלש
trailer detail¦טריילר דף פרטים
trailer startseite¦טריילר מסך הבית
handy querformat landscape¦טלפון סיבוב לרוחב
language deutsch englisch¦שפה גרמנית אנגלית תרגום
uhr 24 stunden 12¦שעון 24 שעות 12
uhr zone region¦שעון אזור
karten poster grid ansicht¦כרטיסים פוסטרים רשת תצוגה
cover szenenbild ansicht¦עטיפה פוסטר סצנה תצוגה
preview vorschau¦תצוגה מקדימה
banner slideshow startseite¦באנר מצגת בית
raster kino liste grid cinema¦רשת קולנוע רשימה פריסה
raster spalten kino grid columns¦רשת עמודות קולנוע
sortierung sort¦מיון סדר
kategorien kacheln liste¦קטגוריות אריחים רשימה
sidebar menü¦סרגל צד תפריט ניווט
text schrift font¦טקסט גופן אותיות
theme farbe color design¦ערכת נושא צבע עיצוב כהה
farbe color¦צבע הדגשה
größe skalierung scale size¦גודל קנה מידה זום
bewegung motion¦תנועה אפקטים
fokus focus markierung weiß akzent umrandung rahmen¦מיקוד הדגשה לבן מסגרת
kalibrieren overscan rand¦כיול שוליים
uhr clock¦שעון שעה
menü reihenfolge sidebar¦תפריט סדר סרגל צד
player spulen seek¦נגן הרצה קדימה אחורה
player format aspect¦נגן יחס תצוגה פורמט
player controls¦נגן פקדים כפתורים
player info technik¦נגן מידע טכני רזולוציה
serie intro¦סדרה פתיח
serie autoplay folge¦סדרה ניגון אוטומטי פרק
player clock¦נגן שעון
buffer netz¦חציצה רשת תקיעות
untertitel subtitles cc¦כתוביות cc
audio ton sprache¦שמע קול שפה רצועה
genre kategorien¦ז׳אנר קטגוריות
live guide programm epg¦לוח שידורים EPG
live tv kategorie¦טלוויזיה חיה קטגוריה
live sender zeilen¦שידור חי ערוצים שורות רשימה
player tasten knöpfe buttons live score overlay reihenfolge¦נגן מקשים כפתורים תוצאה חיה סדר
playlist liste¦רשימת השמעה m3u xtream
serien staffel¦סדרות עונות
refresh update aktualisieren¦רענון עדכון אוטומטי
sprache inhalte filter¦שפה תוכן סינון
profil konto¦פרופיל חשבון משתמש
profil start¦פרופיל הפעלה
api key tmdb schlüssel¦מפתח API TMDB
pin passwort jugendschutz¦PIN סיסמה בקרת הורים ילדים
adult erwachsene jugendschutz¦מבוגרים בקרת הורים
cache speicher storage¦מטמון אחסון זיכרון מקום
backup sicherung¦גיבוי
backup restore einspielen¦גיבוי שחזור ייבוא
transfer handy wlan wifi¦העברה טלפון Wi-Fi שליחה
log bericht fehler status¦יומן דוח שגיאה קריסה מצב
home startseite reihen¦מסך הבית שורות
boomer senioren eltern großeltern große kacheln¦מבוגרים הורים סבים אריחים גדולים קל
sport liga¦ספורט ליגה כדורגל
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦ספורט לשוניות אזורים צפיפות סדר סקירה התאמה
update version¦עדכון גרסה חדשה
reset standard¦איפוס ברירת מחדל
empfehlung vorschlag stimmung mood picker¦המלצה הצעה מצב רוח מה לראות
"""

val DictT477Uk = """
start tab beim start¦запуск стартова сторінка
autostart live sender¦автозапуск наживо телеканал
weiterschauen resume¦продовжити перегляд
kategorien menü¦категорії меню групи
suche tastatur keyboard¦пошук клавіатура введення
zurück beenden exit¦назад вихід закрити
bildschirmschoner ruhezustand¦заставка режим сну
performance schwaches gerät¦продуктивність повільний слабкий пристрій
trailer detail¦трейлер сторінка деталей
trailer startseite¦трейлер головний екран
handy querformat landscape¦телефон поворот альбомна орієнтація
language deutsch englisch¦мова німецька англійська переклад
uhr 24 stunden 12¦годинник 24 години 12
uhr zone region¦годинник пояс регіон
karten poster grid ansicht¦картки постери сітка вигляд
cover szenenbild ansicht¦обкладинка постер кадр вигляд
preview vorschau¦попередній перегляд
banner slideshow startseite¦банер слайдшоу головна
raster kino liste grid cinema¦сітка кіно список макет
raster spalten kino grid columns¦сітка стовпці кіно
sortierung sort¦сортування порядок
kategorien kacheln liste¦категорії плитки список
sidebar menü¦бічна панель меню навігація
text schrift font¦текст шрифт літери
theme farbe color design¦тема колір дизайн темна
farbe color¦колір акцент
größe skalierung scale size¦розмір масштаб збільшення
bewegung motion¦рух ефекти
fokus focus markierung weiß akzent umrandung rahmen¦фокус виділення білий контур рамка
kalibrieren overscan rand¦калібрування краї екрана
uhr clock¦годинник час
menü reihenfolge sidebar¦меню порядок бічна панель
player spulen seek¦плеєр перемотування
player format aspect¦плеєр співвідношення сторін формат
player controls¦плеєр керування кнопки
player info technik¦плеєр технічна інформація роздільність
serie intro¦серіал заставка
serie autoplay folge¦серіал автовідтворення серія
player clock¦плеєр годинник
buffer netz¦буфер мережа гальмування
untertitel subtitles cc¦субтитри cc
audio ton sprache¦аудіо звук мова доріжка
genre kategorien¦жанр категорії
live guide programm epg¦телепрограма розклад EPG
live tv kategorie¦телебачення наживо категорія жанр
live sender zeilen¦наживо канали рядки список
player tasten knöpfe buttons live score overlay reihenfolge¦плеєр клавіші кнопки рахунок наживо порядок
playlist liste¦список відтворення m3u xtream
serien staffel¦серіали сезони
refresh update aktualisieren¦оновлення перезавантаження автоматично
sprache inhalte filter¦мова вміст фільтр
profil konto¦профіль обліковий запис користувач
profil start¦профіль запуск
api key tmdb schlüssel¦ключ API TMDB
pin passwort jugendschutz¦PIN пароль батьківський контроль діти
adult erwachsene jugendschutz¦для дорослих батьківський контроль
cache speicher storage¦кеш сховище пам’ять місце
backup sicherung¦резервна копія
backup restore einspielen¦копія відновлення імпорт
transfer handy wlan wifi¦перенесення телефон Wi-Fi надсилання
log bericht fehler status¦журнал звіт помилка збій стан
home startseite reihen¦головний екран ряди
boomer senioren eltern großeltern große kacheln¦літні батьки дідусі великі плитки простий
sport liga¦спорт ліга футбол
sport reiter abschnitte dichte reihenfolge übersicht start-reiter anpassen¦спорт вкладки розділи щільність порядок огляд налаштувати
update version¦оновлення версія нова
reset standard¦скидання за замовчуванням заводські
empfehlung vorschlag stimmung mood picker¦рекомендація пропозиція настрій що подивитися
"""
