package com.ipvio.stream

// Translations for the texts added in the UI loop (settings search labels, home layout block, live row, sidebar, player
// and settings names). Format as in DictA–J: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it. Other languages in the columns below.
// Written by the assistant; not yet checked by native speakers (queue D3 / maintainer review).

/**
 * Registers the rows above and the columns for the other languages. Called once at app start (see Lang.kt); loading is additive.
 */
fun loadUiTexts() {
    I18nCore.load(DictUi)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictNlUi)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictArUi)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictPlUi)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictZhUi)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictPtUi)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictHeUi)
}

val DictUi = """
Startseite (Starttab, Autostart)¦Home screen (start tab, autostart)¦Ana ekran (başlangıç sekmesi, otomatik başlatma)¦Početni ekran (početna kartica, automatsko pokretanje)¦Početni zaslon (početna kartica, automatsko pokretanje)¦Početni ekran (početna kartica, automatsko pokretanje)¦Pantalla de inicio (pestaña inicial, inicio automático)¦Écran d'accueil (onglet de départ, démarrage automatique)¦Schermata iniziale (scheda iniziale, avvio automatico)
Letzten Film oder Serie beim Start fortsetzen¦Continue the last movie or series at start¦Başlangıçta son film veya diziye devam et¦Nastavi zadnji film ili seriju pri pokretanju¦Nastavi zadnji film ili seriju pri pokretanju¦Nastavi poslednji film ili seriju pri pokretanju¦Seguir la última película o serie al iniciar¦Reprendre le dernier film ou la dernière série au démarrage¦Riprendi l'ultimo film o serie all'avvio
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦Pictures for movies and series (cover or scene)¦Film ve dizilerde görseller (kapak veya sahne)¦Slike za filmove i serije (naslovna ili scena)¦Slike za filmove i serije (naslovna ili scena)¦Slike za filmove i serije (naslovna ili scena)¦Imágenes de películas y series (portada o escena)¦Images des films et séries (jaquette ou scène)¦Immagini per film e serie (copertina o scena)
Seitenleiste (links, rechts, oben)¦Sidebar (left, right, top)¦Kenar çubuğu (sol, sağ, üst)¦Bočna traka (lijevo, desno, gore)¦Bočna traka (lijevo, desno, gore)¦Bočna traka (levo, desno, gore)¦Barra lateral (izquierda, derecha, arriba)¦Barre latérale (gauche, droite, haut)¦Barra laterale (sinistra, destra, in alto)
Schriftgröße der ganzen App¦Text size (whole app)¦Yazı boyutu (tüm uygulama)¦Veličina teksta (cijela aplikacija)¦Veličina teksta (cijela aplikacija)¦Veličina teksta (cela aplikacija)¦Tamaño de texto (toda la app)¦Taille du texte (toute l'application)¦Dimensione del testo (intera app)
Bildschirmrand einstellen (Kalibrierung)¦Adjust screen edges (calibration)¦Ekran kenarlarını ayarla (kalibrasyon)¦Podešavanje ivica ekrana (kalibracija)¦Podešavanje rubova zaslona (kalibracija)¦Podešavanje ivica ekrana (kalibracija)¦Ajustar bordes de pantalla (calibración)¦Régler les bords de l'écran (calibrage)¦Regola i bordi dello schermo (calibrazione)
Reihenfolge des Menüs¦Menu order¦Menü sırası¦Redoslijed menija¦Redoslijed izbornika¦Redosled menija¦Orden del menú¦Ordre du menu¦Ordine del menu
Sprung links und rechts (Spulen)¦Skip left and right (seeking)¦Sola ve sağa atlama (ileri/geri sarma)¦Preskok lijevo i desno (premotavanje)¦Preskok lijevo i desno (premotavanje)¦Preskok levo i desno (premotavanje)¦Salto izquierda y derecha (avance/retroceso)¦Saut gauche et droite (avance/retour)¦Salto sinistra e destra (avanti/indietro)
Steuerleiste ausblenden¦Hide control bar¦Kontrol çubuğunu gizle¦Sakrij traku s upravljanjem¦Sakrij traku s upravljanjem¦Sakrij traku sa upravljanjem¦Ocultar barra de control¦Masquer la barre de commandes¦Nascondi barra dei comandi
Uhrzeit im Bild (Player)¦Clock in picture (player)¦Görüntüde saat (oynatıcı)¦Sat na slici (plejer)¦Sat na slici (player)¦Sat na slici (plejer)¦Reloj en la imagen (reproductor)¦Horloge à l'image (lecteur)¦Orologio nell'immagine (lettore)
Puffer bei langsamem Internet¦Buffer on slow internet¦Yavaş internette tampon¦Bafer kod sporog interneta¦Spremnik kod sporog interneta¦Bafer kod sporog interneta¦Búfer con internet lento¦Tampon en cas de connexion lente¦Buffer con connessione lenta
Ton und Sprachen der Spur¦Audio and track languages¦Ses ve iz dilleri¦Zvuk i jezici zapisa¦Zvuk i jezici zapisa¦Zvuk i jezici zapisa¦Audio e idiomas de la pista¦Audio et langues de piste¦Audio e lingue della traccia
Playlists verwalten¦Manage playlists¦Listeleri yönet¦Upravljanje listama¦Upravljanje popisima¦Upravljanje listama¦Gestionar listas¦Gérer les listes¦Gestisci le playlist
Playlists automatisch aktualisieren¦Update playlists automatically¦Listeleri otomatik güncelle¦Automatski ažuriraj liste¦Automatski ažuriraj popise¦Automatski ažuriraj liste¦Actualizar listas automáticamente¦Mettre à jour les listes automatiquement¦Aggiorna le playlist automaticamente
TMDB-Schlüssel¦TMDB key¦TMDB anahtarı¦TMDB ključ¦TMDB ključ¦TMDB ključ¦Clave de TMDB¦Clé TMDB¦Chiave TMDB
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Inhalte ab 18¦Content 18+¦18+ içerik¦Sadržaj 18+¦Sadržaj 18+¦Sadržaj 18+¦Contenido +18¦Contenu 18+¦Contenuti 18+
Cache und Speicher¦Cache and storage¦Önbellek ve depolama¦Keš i pohrana¦Predmemorija i pohrana¦Keš i skladište¦Caché y almacenamiento¦Cache et stockage¦Cache e archiviazione
Diagnose und Bericht¦Diagnostics and report¦Tanılama ve rapor¦Dijagnostika i izvještaj¦Dijagnostika i izvješće¦Dijagnostika i izveštaj¦Diagnóstico e informe¦Diagnostic et rapport¦Diagnostica e report
Import von Letterboxd, Trakt, MyAnimeList¦Import from Letterboxd, Trakt, MyAnimeList¦Letterboxd, Trakt, MyAnimeList'ten içe aktar¦Uvoz iz Letterboxd, Trakt, MyAnimeList¦Uvoz iz Letterboxd, Trakt, MyAnimeList¦Uvoz iz Letterboxd, Trakt, MyAnimeList¦Importar de Letterboxd, Trakt, MyAnimeList¦Importer depuis Letterboxd, Trakt, MyAnimeList¦Importa da Letterboxd, Trakt, MyAnimeList
Startseite anpassen (Reihen und Widgets)¦Customise home screen (rows and widgets)¦Ana ekranı özelleştir (sıralar ve bileşenler)¦Prilagodi početni ekran (redovi i widgeti)¦Prilagodi početni zaslon (retci i widgeti)¦Prilagodi početni ekran (redovi i vidžeti)¦Personalizar inicio (filas y widgets)¦Personnaliser l'accueil (rangées et widgets)¦Personalizza la home (righe e widget)
Update-Prüfung¦Update check¦Güncelleme kontrolü¦Provjera ažuriranja¦Provjera ažuriranja¦Provera ažuriranja¦Comprobar actualizaciones¦Vérification des mises à jour¦Controllo aggiornamenti
Die zuletzt gesehenen Sender mit aktuellem Programm¦The recently watched channels with the current programme¦Son izlenen kanallar ve güncel program¦Nedavno gledani kanali s trenutnim programom¦Nedavno gledani kanali s trenutnim programom¦Nedavno gledani kanali sa trenutnim programom¦Los canales vistos recientemente con la programación actual¦Les chaînes vues récemment avec le programme en cours¦I canali visti di recente con il programma attuale
"""

val DictNlUi = """
Startseite (Starttab, Autostart)¦Startscherm (starttab, automatisch starten)
Letzten Film oder Serie beim Start fortsetzen¦Laatste film of serie bij start hervatten
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦Afbeeldingen bij films en series (cover of scène)
Seitenleiste (links, rechts, oben)¦Zijbalk (links, rechts, boven)
Schriftgröße der ganzen App¦Tekstgrootte (hele app)
Bildschirmrand einstellen (Kalibrierung)¦Schermrand instellen (kalibratie)
Reihenfolge des Menüs¦Volgorde van het menu
Sprung links und rechts (Spulen)¦Sprong links en rechts (spoelen)
Steuerleiste ausblenden¦Bedieningsbalk verbergen
Uhrzeit im Bild (Player)¦Klok in beeld (speler)
Puffer bei langsamem Internet¦Buffer bij traag internet
Ton und Sprachen der Spur¦Geluid en tracktalen
Playlists verwalten¦Playlists beheren
Playlists automatisch aktualisieren¦Playlists automatisch bijwerken
TMDB-Schlüssel¦TMDB-sleutel
Inhalte ab 18¦Inhoud 18+
Cache und Speicher¦Cache en opslag
Diagnose und Bericht¦Diagnose en rapport
Import von Letterboxd, Trakt, MyAnimeList¦Importeren van Letterboxd, Trakt, MyAnimeList
Startseite anpassen (Reihen und Widgets)¦Startscherm aanpassen (rijen en widgets)
Update-Prüfung¦Updatecontrole
Die zuletzt gesehenen Sender mit aktuellem Programm¦De recent bekeken zenders met het huidige programma
"""

val DictArUi = """
Startseite (Starttab, Autostart)¦الشاشة الرئيسية (تبويب البداية، التشغيل التلقائي)
Letzten Film oder Serie beim Start fortsetzen¦متابعة آخر فيلم أو مسلسل عند التشغيل
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦الصور للأفلام والمسلسلات (الغلاف أو المشهد)
Seitenleiste (links, rechts, oben)¦الشريط الجانبي (يسار، يمين، أعلى)
Schriftgröße der ganzen App¦حجم الخط (التطبيق كله)
Bildschirmrand einstellen (Kalibrierung)¦ضبط حواف الشاشة (المعايرة)
Reihenfolge des Menüs¦ترتيب القائمة
Sprung links und rechts (Spulen)¦القفز يساراً ويميناً (التقديم والترجيع)
Steuerleiste ausblenden¦إخفاء شريط التحكم
Uhrzeit im Bild (Player)¦الساعة على الصورة (المشغل)
Puffer bei langsamem Internet¦المخزن المؤقت عند الإنترنت البطيء
Ton und Sprachen der Spur¦الصوت ولغات المسار
Playlists verwalten¦إدارة قوائم التشغيل
Playlists automatisch aktualisieren¦تحديث قوائم التشغيل تلقائياً
TMDB-Schlüssel¦مفتاح TMDB
Inhalte ab 18¦محتوى 18+
Cache und Speicher¦ذاكرة التخزين المؤقت والتخزين
Diagnose und Bericht¦التشخيص والتقرير
Import von Letterboxd, Trakt, MyAnimeList¦استيراد من Letterboxd وTrakt وMyAnimeList
Startseite anpassen (Reihen und Widgets)¦تخصيص الشاشة الرئيسية (الصفوف والأدوات)
Update-Prüfung¦التحقق من التحديثات
Die zuletzt gesehenen Sender mit aktuellem Programm¦القنوات التي شوهدت مؤخراً مع البرنامج الحالي
"""

val DictPlUi = """
Startseite (Starttab, Autostart)¦Ekran główny (karta startowa, autostart)
Letzten Film oder Serie beim Start fortsetzen¦Wznów ostatni film lub serial po uruchomieniu
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦Obrazy filmów i seriali (okładka lub scena)
Seitenleiste (links, rechts, oben)¦Pasek boczny (lewo, prawo, góra)
Schriftgröße der ganzen App¦Rozmiar tekstu (cała aplikacja)
Bildschirmrand einstellen (Kalibrierung)¦Dopasuj krawędzie ekranu (kalibracja)
Reihenfolge des Menüs¦Kolejność menu
Sprung links und rechts (Spulen)¦Skok w lewo i w prawo (przewijanie)
Steuerleiste ausblenden¦Ukryj pasek sterowania
Uhrzeit im Bild (Player)¦Zegar na obrazie (odtwarzacz)
Puffer bei langsamem Internet¦Bufor przy wolnym internecie
Ton und Sprachen der Spur¦Dźwięk i języki ścieżek
Playlists verwalten¦Zarządzaj playlistami
Playlists automatisch aktualisieren¦Aktualizuj playlisty automatycznie
TMDB-Schlüssel¦Klucz TMDB
Inhalte ab 18¦Treści 18+
Cache und Speicher¦Pamięć podręczna i pamięć
Diagnose und Bericht¦Diagnostyka i raport
Import von Letterboxd, Trakt, MyAnimeList¦Import z Letterboxd, Trakt, MyAnimeList
Startseite anpassen (Reihen und Widgets)¦Dostosuj ekran główny (rzędy i widżety)
Update-Prüfung¦Sprawdzanie aktualizacji
Die zuletzt gesehenen Sender mit aktuellem Programm¦Ostatnio oglądane kanały z aktualnym programem
"""

val DictZhUi = """
Startseite (Starttab, Autostart)¦主屏幕（起始标签，自动启动）
Letzten Film oder Serie beim Start fortsetzen¦启动时继续上次的电影或剧集
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦电影和剧集的图片（封面或场景）
Seitenleiste (links, rechts, oben)¦侧边栏（左、右、上）
Schriftgröße der ganzen App¦文字大小（整个应用）
Bildschirmrand einstellen (Kalibrierung)¦调整屏幕边缘（校准）
Reihenfolge des Menüs¦菜单顺序
Sprung links und rechts (Spulen)¦左右跳转（快进/快退）
Steuerleiste ausblenden¦隐藏控制栏
Uhrzeit im Bild (Player)¦画面中的时钟（播放器）
Puffer bei langsamem Internet¦网络慢时的缓冲
Ton und Sprachen der Spur¦音轨与语言
Playlists verwalten¦管理播放列表
Playlists automatisch aktualisieren¦自动更新播放列表
TMDB-Schlüssel¦TMDB 密钥
Inhalte ab 18¦18+ 内容
Cache und Speicher¦缓存与存储
Diagnose und Bericht¦诊断与报告
Import von Letterboxd, Trakt, MyAnimeList¦从 Letterboxd、Trakt、MyAnimeList 导入
Startseite anpassen (Reihen und Widgets)¦自定义主屏幕（行和小部件）
Update-Prüfung¦检查更新
Die zuletzt gesehenen Sender mit aktuellem Programm¦最近观看的频道及当前节目
"""

val DictPtUi = """
Startseite (Starttab, Autostart)¦Ecrã inicial (separador inicial, arranque automático)
Letzten Film oder Serie beim Start fortsetzen¦Retomar o último filme ou série ao iniciar
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦Imagens de filmes e séries (capa ou cena)
Seitenleiste (links, rechts, oben)¦Barra lateral (esquerda, direita, topo)
Schriftgröße der ganzen App¦Tamanho do texto (toda a app)
Bildschirmrand einstellen (Kalibrierung)¦Ajustar as margens do ecrã (calibração)
Reihenfolge des Menüs¦Ordem do menu
Sprung links und rechts (Spulen)¦Salto para a esquerda e direita (avançar/recuar)
Steuerleiste ausblenden¦Ocultar barra de controlo
Uhrzeit im Bild (Player)¦Relógio na imagem (leitor)
Puffer bei langsamem Internet¦Memória temporária com internet lenta
Ton und Sprachen der Spur¦Áudio e idiomas da faixa
Playlists verwalten¦Gerir playlists
Playlists automatisch aktualisieren¦Atualizar playlists automaticamente
TMDB-Schlüssel¦Chave TMDB
Inhalte ab 18¦Conteúdo 18+
Cache und Speicher¦Cache e armazenamento
Diagnose und Bericht¦Diagnóstico e relatório
Import von Letterboxd, Trakt, MyAnimeList¦Importar do Letterboxd, Trakt, MyAnimeList
Startseite anpassen (Reihen und Widgets)¦Personalizar o ecrã inicial (linhas e widgets)
Update-Prüfung¦Verificar atualizações
Die zuletzt gesehenen Sender mit aktuellem Programm¦Os canais vistos recentemente com a programação atual
"""

val DictHeUi = """
Startseite (Starttab, Autostart)¦מסך הבית (לשונית התחלה, הפעלה אוטומטית)
Letzten Film oder Serie beim Start fortsetzen¦המשך הסרט או הסדרה האחרונים בהפעלה
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦תמונות לסרטים ולסדרות (כריכה או סצנה)
Seitenleiste (links, rechts, oben)¦סרגל צד (שמאל, ימין, למעלה)
Schriftgröße der ganzen App¦גודל טקסט (כל האפליקציה)
Bildschirmrand einstellen (Kalibrierung)¦כוונון שולי המסך (כיול)
Reihenfolge des Menüs¦סדר התפריט
Sprung links und rechts (Spulen)¦קפיצה שמאלה וימינה (הרצה קדימה/אחורה)
Steuerleiste ausblenden¦הסתרת סרגל הבקרה
Uhrzeit im Bild (Player)¦שעון על התמונה (נגן)
Puffer bei langsamem Internet¦מאגר בחיבור איטי
Ton und Sprachen der Spur¦שמע ושפות הרצועה
Playlists verwalten¦ניהול רשימות השמעה
Playlists automatisch aktualisieren¦עדכון אוטומטי של רשימות השמעה
TMDB-Schlüssel¦מפתח TMDB
Inhalte ab 18¦תוכן 18+
Cache und Speicher¦מטמון ואחסון
Diagnose und Bericht¦אבחון ודוח
Import von Letterboxd, Trakt, MyAnimeList¦ייבוא מ-Letterboxd, Trakt, MyAnimeList
Startseite anpassen (Reihen und Widgets)¦התאמה אישית של המסך הראשי (שורות וווידג'טים)
Update-Prüfung¦בדיקת עדכונים
Die zuletzt gesehenen Sender mit aktuellem Programm¦ערוצים שנצפו לאחרונה עם לוח השידורים הנוכחי
"""
