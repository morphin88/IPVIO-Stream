package com.ipvio.stream

// T-321a / T-321c / T-321d / T-321e / T-321f / T-321g / T-321h / T-321i: texts of the rebuilt Sports Hub Live, Schedule and Overview (headings, key hints, "+N channels", archive link). Format as in DictT262f: main block
// de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks (German key ¦ text). Written by the assistant;
// not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5). "Match Center" uses the existing translations of that term (bs, hr and sr keep the English name, as in DictJ).

/** Registers the rows of T-321a and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT321Texts() {
    I18nCore.load(DictT321)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT321Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT321Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT321Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT321Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT321Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT321He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT321Uk)
}

val DictT321 = """
Live-Spiele¦Live games¦Canlı maçlar¦Utakmice uživo¦Utakmice uživo¦Утакмице уживо¦Partidos en directo¦Matchs en direct¦Partite in diretta
OK: Sender starten¦OK: start channel¦OK: Kanalı başlat¦OK: pokreni kanal¦OK: pokreni kanal¦OK: покрени канал¦OK: abrir canal¦OK : lancer la chaîne¦OK: avvia canale
Lang OK: Match Center¦Long OK: Match Center¦Uzun OK: Maç Merkezi¦Dugi OK: Match Center¦Dugi OK: Match Center¦Дуги OK: Match Center¦OK largo: Centro del partido¦OK long : Centre du match¦OK lungo: Centro partita
OK: Match Center¦OK: Match Center¦OK: Maç Merkezi¦OK: Match Center¦OK: Match Center¦OK: Match Center¦OK: Centro del partido¦OK : Centre du match¦OK: Centro partita
Menü: Erinnern¦Menu: Remind me¦Menü: Hatırlat¦Meni: Podsjeti me¦Meni: Podsjeti me¦Мени: Подсети ме¦Menú: Recordarme¦Menu : Me rappeler¦Menu: Ricordami
+{0} Sender¦+{0} channels¦+{0} kanal¦+{0} kanala¦+{0} kanala¦+{0} канала¦+{0} canales¦+{0} chaînes¦+{0} canali
Im Archiv ansehen¦Watch in the archive¦Arşivde izle¦Gledaj u arhivi¦Gledaj u arhivi¦Гледај у архиви¦Ver en el archivo¦Voir dans les archives¦Guarda nell'archivio
OK: von Anfang abspielen¦OK: play from the start¦OK: Baştan oynat¦OK: reproduciraj od početka¦OK: reproduciraj od početka¦OK: пусти од почетка¦OK: reproducir desde el principio¦OK : lire depuis le début¦OK: riproduci dall'inizio
Nur Spiele auf Sendern mit Archiv¦Only games on channels with an archive¦Yalnızca arşivi olan kanallardaki maçlar¦Samo utakmice na kanalima s arhivom¦Samo utakmice na kanalima s arhivom¦Само утакмице на каналима са архивом¦Solo partidos en canales con archivo¦Uniquement les matchs sur des chaînes avec archive¦Solo partite sui canali con archivio
Team suchen … (Handy-Tastatur funktioniert)¦Search team … (phone keyboard works)¦Takım ara … (telefon klavyesi çalışır)¦Traži tim … (tastatura telefona radi)¦Traži tim … (tipkovnica telefona radi)¦Тражи тим … (тастатура телефона ради)¦Buscar equipo … (el teclado del móvil funciona)¦Rechercher une équipe … (le clavier du téléphone fonctionne)¦Cerca squadra … (la tastiera del telefono funziona)
{0} von {1}¦{0} of {1}¦{0} / {1}¦{0} od {1}¦{0} od {1}¦{0} од {1}¦{0} de {1}¦{0} sur {1}¦{0} di {1}
Rechts: mehr¦Right: more¦Sağ: daha fazla¦Desno: više¦Desno: više¦Десно: више¦Derecha: más¦Droite : plus¦Destra: altro
Hinweis später, passend zum Stream¦Alert later, in step with the stream¦Uyarı daha geç, yayınla uyumlu¦Obavijest kasnije, usklađeno sa streamom¦Obavijest kasnije, usklađeno sa streamom¦Обавештење касније, усклађено са стримом¦Aviso más tarde, al ritmo del stream¦Alerte plus tard, en phase avec le flux¦Avviso più tardi, in linea con lo stream
Position auf dem Bildschirm¦Position on screen¦Ekrandaki konum¦Položaj na ekranu¦Položaj na zaslonu¦Положај на екрану¦Posición en pantalla¦Position à l’écran¦Posizione sullo schermo
Bereich beim Öffnen¦Tab on opening¦Açılışta sekme¦Kartica pri otvaranju¦Kartica pri otvaranju¦Картица при отварању¦Pestaña al abrir¦Onglet à l’ouverture¦Scheda all’apertura
Bilanz¦Record¦Karne¦Bilans¦Bilanca¦Биланс¦Balance¦Bilan¦Bilancio
Letzte 5 Spiele¦Last 5 games¦Son 5 maç¦Posljednjih 5 utakmica¦Posljednjih 5 utakmica¦Последњих 5 утакмица¦Últimos 5 partidos¦5 derniers matchs¦Ultime 5 partite
neuestes rechts¦newest on the right¦en yeni sağda¦najnovija desno¦najnovija desno¦најновија десно¦el más reciente a la derecha¦le plus récent à droite¦il più recente a destra
Neueste Ergebnisse¦Latest results¦Son sonuçlar¦Najnoviji rezultati¦Najnoviji rezultati¦Најновији резултати¦Últimos resultados¦Derniers résultats¦Ultimi risultati
"""

val DictT321Nl = """
Live-Spiele¦Live wedstrijden
OK: Sender starten¦OK: zender starten
Lang OK: Match Center¦Lang OK: Wedstrijdcentrum
OK: Match Center¦OK: Wedstrijdcentrum
Menü: Erinnern¦Menu: Herinneren
+{0} Sender¦+{0} zenders
Im Archiv ansehen¦Bekijk in het archief
OK: von Anfang abspielen¦OK: vanaf het begin afspelen
Nur Spiele auf Sendern mit Archiv¦Alleen wedstrijden op zenders met archief
Team suchen … (Handy-Tastatur funktioniert)¦Team zoeken … (telefoontoetsenbord werkt)
{0} von {1}¦{0} van {1}
Rechts: mehr¦Rechts: meer
Hinweis später, passend zum Stream¦Melding later, in de pas met de stream
Position auf dem Bildschirm¦Positie op het scherm
Bereich beim Öffnen¦Tabblad bij openen
Bilanz¦Balans
Letzte 5 Spiele¦Laatste 5 wedstrijden
neuestes rechts¦nieuwste rechts
Neueste Ergebnisse¦Laatste uitslagen
"""

val DictT321Ar = """
Live-Spiele¦المباريات المباشرة
OK: Sender starten¦موافق: تشغيل القناة
Lang OK: Match Center¦موافق مطوّلًا: مركز المباراة
OK: Match Center¦موافق: مركز المباراة
Menü: Erinnern¦القائمة: تذكير
+{0} Sender¦+{0} قناة
Im Archiv ansehen¦شاهد في الأرشيف
OK: von Anfang abspielen¦OK: التشغيل من البداية
Nur Spiele auf Sendern mit Archiv¦المباريات على القنوات ذات الأرشيف فقط
Team suchen … (Handy-Tastatur funktioniert)¦ابحث عن فريق … (لوحة مفاتيح الهاتف تعمل)
{0} von {1}¦{0} من {1}
Rechts: mehr¦يمين: المزيد
Hinweis später, passend zum Stream¦تنبيه لاحقاً، بما يتوافق مع البث
Position auf dem Bildschirm¦الموضع على الشاشة
Bereich beim Öffnen¦التبويب عند الفتح
Bilanz¦السجل
Letzte 5 Spiele¦آخر 5 مباريات
neuestes rechts¦الأحدث على اليمين
Neueste Ergebnisse¦أحدث النتائج
"""

val DictT321Pl = """
Live-Spiele¦Mecze na żywo
OK: Sender starten¦OK: uruchom kanał
Lang OK: Match Center¦Długie OK: Centrum meczu
OK: Match Center¦OK: Centrum meczu
Menü: Erinnern¦Menu: Przypomnij mi
+{0} Sender¦+{0} kanałów
Im Archiv ansehen¦Obejrzyj w archiwum
OK: von Anfang abspielen¦OK: odtwórz od początku
Nur Spiele auf Sendern mit Archiv¦Tylko mecze na kanałach z archiwum
Team suchen … (Handy-Tastatur funktioniert)¦Szukaj drużyny … (klawiatura telefonu działa)
{0} von {1}¦{0} z {1}
Rechts: mehr¦W prawo: więcej
Hinweis später, passend zum Stream¦Powiadomienie później, zgodnie ze streamem
Position auf dem Bildschirm¦Pozycja na ekranie
Bereich beim Öffnen¦Karta przy otwarciu
Bilanz¦Bilans
Letzte 5 Spiele¦Ostatnie 5 meczów
neuestes rechts¦najnowszy po prawej
Neueste Ergebnisse¦Najnowsze wyniki
"""

val DictT321Zh = """
Live-Spiele¦直播比赛
OK: Sender starten¦确定：播放频道
Lang OK: Match Center¦长按确定：比赛中心
OK: Match Center¦确定：比赛中心
Menü: Erinnern¦菜单：提醒我
+{0} Sender¦+{0} 个频道
Im Archiv ansehen¦在存档中观看
OK: von Anfang abspielen¦OK:从头播放
Nur Spiele auf Sendern mit Archiv¦仅显示有回看的频道上的比赛
Team suchen … (Handy-Tastatur funktioniert)¦搜索球队 …（手机键盘可用）
{0} von {1}¦{0}/{1}
Rechts: mehr¦向右：更多
Hinweis später, passend zum Stream¦稍后提示，与直播同步
Position auf dem Bildschirm¦屏幕上的位置
Bereich beim Öffnen¦打开时的标签页
Bilanz¦战绩
Letzte 5 Spiele¦最近5场比赛
neuestes rechts¦最新的在右侧
Neueste Ergebnisse¦最新结果
"""

val DictT321Pt = """
Live-Spiele¦Jogos ao vivo
OK: Sender starten¦OK: iniciar canal
Lang OK: Match Center¦OK longo: Match Center
OK: Match Center¦OK: Match Center
Menü: Erinnern¦Menu: Lembrar
+{0} Sender¦+{0} canais
Im Archiv ansehen¦Ver no arquivo
OK: von Anfang abspielen¦OK: reproduzir desde o início
Nur Spiele auf Sendern mit Archiv¦Apenas jogos em canais com arquivo
Team suchen … (Handy-Tastatur funktioniert)¦Pesquisar time … (o teclado do celular funciona)
{0} von {1}¦{0} de {1}
Rechts: mehr¦Direita: mais
Hinweis später, passend zum Stream¦Aviso mais tarde, em sintonia com a transmissão
Position auf dem Bildschirm¦Posição no ecrã
Bereich beim Öffnen¦Separador ao abrir
Bilanz¦Balanço
Letzte 5 Spiele¦Últimos 5 jogos
neuestes rechts¦o mais recente à direita
Neueste Ergebnisse¦Últimos resultados
"""

val DictT321He = """
Live-Spiele¦משחקים בשידור חי
OK: Sender starten¦אישור: הפעל ערוץ
Lang OK: Match Center¦אישור ארוך: מרכז המשחק
OK: Match Center¦אישור: מרכז המשחק
Menü: Erinnern¦תפריט: הזכר לי
+{0} Sender¦+{0} ערוצים
Im Archiv ansehen¦צפה בארכיון
OK: von Anfang abspielen¦OK: הפעלה מההתחלה
Nur Spiele auf Sendern mit Archiv¦רק משחקים בערוצים עם ארכיון
Team suchen … (Handy-Tastatur funktioniert)¦חיפוש קבוצה … (מקלדת הטלפון עובדת)
{0} von {1}¦{0} מתוך {1}
Rechts: mehr¦ימינה: עוד
Hinweis später, passend zum Stream¦התראה מאוחר יותר, בהתאם לשידור
Position auf dem Bildschirm¦מיקום על המסך
Bereich beim Öffnen¦לשונית בפתיחה
Bilanz¦מאזן
Letzte 5 Spiele¦5 משחקים אחרונים
neuestes rechts¦החדש ביותר מימין
Neueste Ergebnisse¦תוצאות אחרונות
"""

val DictT321Uk = """
Live-Spiele¦Матчі наживо
OK: Sender starten¦OK: запустити канал
Lang OK: Match Center¦Довге OK: Центр матчів
OK: Match Center¦OK: Центр матчів
Menü: Erinnern¦Меню: Нагадати
+{0} Sender¦+{0} каналів
Im Archiv ansehen¦Дивитися в архіві
OK: von Anfang abspielen¦OK: відтворити з початку
Nur Spiele auf Sendern mit Archiv¦Лише матчі на каналах з архівом
Team suchen … (Handy-Tastatur funktioniert)¦Шукати команду … (клавіатура телефона працює)
{0} von {1}¦{0} з {1}
Rechts: mehr¦Праворуч: більше
Hinweis später, passend zum Stream¦Підказка пізніше, відповідно до трансляції
Position auf dem Bildschirm¦Розташування на екрані
Bereich beim Öffnen¦Вкладка під час відкриття
Bilanz¦Баланс
Letzte 5 Spiele¦Останні 5 ігор
neuestes rechts¦найновіша праворуч
Neueste Ergebnisse¦Останні результати
"""
