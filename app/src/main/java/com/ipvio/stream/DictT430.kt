package com.ipvio.stream

// T-430: texts of the styles of the Appearance studio. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks
// (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-430 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT430Texts() {
    I18nCore.load(DictT430)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT430Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT430Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT430Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT430Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT430Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT430He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT430Uk)
}

val DictT430 = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦A style sets corners, card size, header, menu, home screen and background. Your colour theme stays. You can change everything one by one afterwards.¦Bir stil köşeleri, kart boyutunu, üst çubuğu, menüyü, ana ekranı ve arka planı belirler. Renk teman kalır. Sonra her şeyi tek tek değiştirebilirsin.¦Stil određuje uglove, veličinu kartica, zaglavlje, meni, početni ekran i pozadinu. Tvoja tema boja ostaje. Poslije možeš sve mijenjati pojedinačno.¦Stil određuje kutove, veličinu kartica, zaglavlje, izbornik, početni zaslon i pozadinu. Tvoja tema boja ostaje. Poslije možeš sve mijenjati pojedinačno.¦Stil određuje uglove, veličinu kartica, zaglavlje, meni, početni ekran i pozadinu. Tvoja tema boja ostaje. Posle možeš sve da menjaš pojedinačno.¦Un estilo define esquinas, tamaño de tarjetas, cabecera, menú, inicio y fondo. Tu tema de color se mantiene. Después puedes cambiar todo por separado.¦Un style définit les coins, la taille des cartes, l'en-tête, le menu, l'accueil et le fond. Ton thème de couleur reste. Ensuite, tu peux tout modifier séparément.¦Uno stile definisce angoli, dimensione delle schede, intestazione, menu, schermata iniziale e sfondo. Il tema colore resta. Poi puoi cambiare tutto singolarmente.
Weich¦Soft¦Yumuşak¦Mekano¦Mekano¦Mekano¦Suave¦Doux¦Morbido
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦Calm: almost square, classic home without motion and trailers, search as a magnifier, graphite.¦Sakin: neredeyse köşeli, hareketsiz ve fragmansız klasik ana ekran, büyüteçle arama, grafit.¦Mirno: skoro uglasto, klasični početni ekran bez pokreta i trailera, pretraga kao lupa, grafit.¦Mirno: gotovo uglasto, klasični početni zaslon bez pokreta i trailera, pretraga kao povećalo, grafit.¦Mirno: skoro uglasto, klasični početni ekran bez pokreta i trejlera, pretraga kao lupa, grafit.¦Tranquilo: casi cuadrado, inicio clásico sin movimiento ni tráileres, búsqueda como lupa, grafito.¦Calme : presque carré, accueil classique sans mouvement ni bandes-annonces, recherche en loupe, graphite.¦Calmo: quasi squadrato, schermata classica senza movimento né trailer, ricerca come lente, grafite.
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦Rounded corners, menu on top, still images, wide preview, OLED black.¦Yuvarlak köşeler, üstte menü, sahne görselleri, geniş önizleme, OLED siyahı.¦Zaobljeni uglovi, meni gore, slike scena, širok pregled, OLED crna.¦Zaobljeni kutovi, izbornik gore, slike scena, širok pregled, OLED crna.¦Zaobljeni uglovi, meni gore, slike scena, širok pregled, OLED crna.¦Esquinas redondeadas, menú arriba, imágenes de escena, vista previa ancha, negro OLED.¦Coins arrondis, menu en haut, images de scène, aperçu large, noir OLED.¦Angoli arrotondati, menu in alto, immagini di scena, anteprima ampia, nero OLED.
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦Like a cinema: large still images, round buttons, search as a magnifier, warm brown.¦Sinema gibi: büyük sahne görselleri, yuvarlak düğmeler, büyüteçle arama, sıcak kahverengi.¦Kao u kinu: velike slike scena, okrugla dugmad, pretraga kao lupa, topla smeđa.¦Kao u kinu: velike slike scena, okrugli gumbi, pretraga kao povećalo, topla smeđa.¦Kao u bioskopu: velike slike scena, okrugla dugmad, pretraga kao lupa, topla braon.¦Como en el cine: grandes imágenes de escena, botones redondos, búsqueda como lupa, marrón cálido.¦Comme au cinéma : grandes images de scène, boutons ronds, recherche en loupe, brun chaud.¦Come al cinema: grandi immagini di scena, pulsanti rotondi, ricerca come lente, marrone caldo.
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦Lots at once: small cards, menu on top, classic home, slate blue.¦Tek bakışta çok şey: küçük kartlar, üstte menü, klasik ana ekran, arduvaz mavisi.¦Mnogo odjednom: male kartice, meni gore, klasični početni ekran, škriljasto plava.¦Puno odjednom: male kartice, izbornik gore, klasični početni zaslon, škriljasto plava.¦Mnogo odjednom: male kartice, meni gore, klasični početni ekran, škriljasto plava.¦Mucho a la vez: tarjetas pequeñas, menú arriba, inicio clásico, azul pizarra.¦Beaucoup d'un coup : petites cartes, menu en haut, accueil classique, bleu ardoise.¦Molto a colpo d'occhio: schede piccole, menu in alto, schermata classica, blu ardesia.
Sehr runde Ecken, Menü mit Text, Violettgrau.¦Very round corners, menu with text, purple grey.¦Çok yuvarlak köşeler, yazılı menü, mor gri.¦Vrlo zaobljeni uglovi, meni s tekstom, ljubičasto siva.¦Vrlo zaobljeni kutovi, izbornik s tekstom, ljubičasto siva.¦Veoma zaobljeni uglovi, meni s tekstom, ljubičasto siva.¦Esquinas muy redondas, menú con texto, gris violeta.¦Coins très arrondis, menu avec texte, gris violet.¦Angoli molto arrotondati, menu con testo, grigio viola.
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦For weak devices: square and flat, large cards, no motion, no trailers, OLED black.¦Zayıf cihazlar için: köşeli ve düz, büyük kartlar, hareket yok, fragman yok, OLED siyahı.¦Za slabe uređaje: uglasto i ravno, velike kartice, bez pokreta, bez trailera, OLED crna.¦Za slabe uređaje: uglato i ravno, velike kartice, bez pokreta, bez trailera, OLED crna.¦Za slabe uređaje: uglasto i ravno, velike kartice, bez pokreta, bez trejlera, OLED crna.¦Para equipos lentos: cuadrado y plano, tarjetas grandes, sin movimiento ni tráileres, negro OLED.¦Pour les appareils peu puissants : carré et plat, grandes cartes, ni mouvement ni bandes-annonces, noir OLED.¦Per dispositivi lenti: squadrato e piatto, schede grandi, nessun movimento né trailer, nero OLED.
""".trim()

val DictT430Nl = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦Een stijl bepaalt hoeken, kaartgrootte, kopbalk, menu, startscherm en achtergrond. Je kleurthema blijft. Daarna kun je alles apart aanpassen.
Weich¦Zacht
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦Rustig: bijna hoekig, klassiek startscherm zonder beweging en trailers, zoeken als vergrootglas, grafiet.
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦Ronde hoeken, menu boven, scènebeelden, brede voorvertoning, OLED-zwart.
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦Als in de bioscoop: grote scènebeelden, ronde knoppen, zoeken als vergrootglas, warm bruin.
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦Veel tegelijk: kleine kaarten, menu boven, klassiek startscherm, leiblauw.
Sehr runde Ecken, Menü mit Text, Violettgrau.¦Zeer ronde hoeken, menu met tekst, paarsgrijs.
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦Voor zwakke apparaten: hoekig en vlak, grote kaarten, geen beweging, geen trailers, OLED-zwart.
""".trim()

val DictT430Ar = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦يحدد النمط الزوايا وحجم البطاقات والشريط العلوي والقائمة والشاشة الرئيسية والخلفية. تبقى سمة ألوانك. ويمكنك بعد ذلك تغيير كل شيء على حدة.
Weich¦ناعم
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦هادئ: زوايا شبه حادة، شاشة رئيسية كلاسيكية بلا حركة ولا مقاطع دعائية، البحث كعدسة، رمادي غرافيتي.
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦زوايا دائرية، القائمة في الأعلى، صور المشاهد، معاينة عريضة، أسود OLED.
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦كما في السينما: صور مشاهد كبيرة، أزرار دائرية، البحث كعدسة، بني دافئ.
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦الكثير دفعة واحدة: بطاقات صغيرة، القائمة في الأعلى، شاشة رئيسية كلاسيكية، أزرق أردوازي.
Sehr runde Ecken, Menü mit Text, Violettgrau.¦زوايا دائرية جدًا، قائمة مع نص، رمادي بنفسجي.
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦للأجهزة الضعيفة: زوايا حادة ومسطح، بطاقات كبيرة، بلا حركة ولا مقاطع دعائية، أسود OLED.
""".trim()

val DictT430Pl = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦Styl ustala rogi, rozmiar kart, nagłówek, menu, ekran główny i tło. Motyw kolorów zostaje. Potem możesz zmienić wszystko osobno.
Weich¦Miękki
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦Spokojny: prawie kanciasty, klasyczny ekran główny bez ruchu i zwiastunów, wyszukiwanie jako lupa, grafit.
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦Zaokrąglone rogi, menu u góry, kadry ze scen, szeroki podgląd, czerń OLED.
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦Jak w kinie: duże kadry ze scen, okrągłe przyciski, wyszukiwanie jako lupa, ciepły brąz.
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦Dużo naraz: małe karty, menu u góry, klasyczny ekran główny, łupkowy błękit.
Sehr runde Ecken, Menü mit Text, Violettgrau.¦Bardzo okrągłe rogi, menu z tekstem, fioletowa szarość.
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦Dla słabych urządzeń: kanciasty i płaski, duże karty, bez ruchu i zwiastunów, czerń OLED.
""".trim()

val DictT430Zh = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦样式决定圆角、卡片大小、顶部栏、菜单、主屏幕和背景。颜色主题保持不变。之后仍可逐项修改。
Weich¦柔和
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦安静：接近直角，经典主屏幕，无动画和预告片，搜索显示为放大镜，石墨色。
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦圆角，菜单在顶部，剧照，宽幅预览，OLED 纯黑。
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦影院风格：大幅剧照，圆形按钮，搜索显示为放大镜，暖棕色。
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦一屏看得多：小卡片，菜单在顶部，经典主屏幕，石板蓝。
Sehr runde Ecken, Menü mit Text, Violettgrau.¦超大圆角，菜单带文字，紫灰色。
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦适合低性能设备：直角扁平，大卡片，无动画，无预告片，OLED 纯黑。
""".trim()

val DictT430Pt = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦Um estilo define cantos, tamanho dos cards, cabeçalho, menu, tela inicial e fundo. Seu tema de cor permanece. Depois você pode mudar tudo separadamente.
Weich¦Suave
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦Calmo: quase quadrado, tela inicial clássica sem movimento nem trailers, busca como lupa, grafite.
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦Cantos arredondados, menu no topo, imagens de cena, prévia larga, preto OLED.
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦Como no cinema: imagens de cena grandes, botões redondos, busca como lupa, marrom quente.
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦Muito de uma vez: cards pequenos, menu no topo, tela inicial clássica, azul ardósia.
Sehr runde Ecken, Menü mit Text, Violettgrau.¦Cantos muito arredondados, menu com texto, cinza arroxeado.
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦Para aparelhos fracos: quadrado e plano, cards grandes, sem movimento nem trailers, preto OLED.
""".trim()

val DictT430He = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦סגנון קובע את הפינות, גודל הכרטיסים, הסרגל העליון, התפריט, מסך הבית והרקע. ערכת הצבעים שלך נשארת. אחר כך אפשר לשנות כל דבר בנפרד.
Weich¦רך
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦רגוע: כמעט מרובע, מסך בית קלאסי בלי תנועה וטריילרים, חיפוש כזכוכית מגדלת, גרפיט.
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦פינות מעוגלות, תפריט למעלה, תמונות מסצנות, תצוגה מקדימה רחבה, שחור OLED.
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦כמו בקולנוע: תמונות סצנה גדולות, כפתורים עגולים, חיפוש כזכוכית מגדלת, חום חמים.
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦הרבה בבת אחת: כרטיסים קטנים, תפריט למעלה, מסך בית קלאסי, כחול צפחה.
Sehr runde Ecken, Menü mit Text, Violettgrau.¦פינות עגולות מאוד, תפריט עם טקסט, אפור סגלגל.
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦למכשירים חלשים: מרובע ושטוח, כרטיסים גדולים, בלי תנועה ובלי טריילרים, שחור OLED.
""".trim()

val DictT430Uk = """
Ein Stil bestimmt Ecken, Kartengröße, Kopfzeile, Menü, Startseite und Hintergrund. Dein Farbthema bleibt. Danach kannst du alles einzeln ändern.¦Стиль визначає кути, розмір карток, верхню панель, меню, головний екран і тло. Колірна тема залишається. Потім усе можна змінити окремо.
Weich¦М'який
Ruhig: fast eckig, klassische Startseite ohne Bewegung und Trailer, Suche als Lupe, Graphit.¦Спокійний: майже прямі кути, класичний головний екран без руху й трейлерів, пошук як лупа, графіт.
Runde Ecken, Menü oben, Szenenbilder, breite Vorschau, OLED-Schwarz.¦Заокруглені кути, меню вгорі, кадри зі сцен, широкий перегляд, чорний OLED.
Wie im Kino: große Szenenbilder, runde Knöpfe, Suche als Lupe, warmes Braun.¦Як у кіно: великі кадри зі сцен, круглі кнопки, пошук як лупа, теплий коричневий.
Viel auf einmal: kleine Karten, Menü oben, klassische Startseite, Schieferblau.¦Багато одразу: малі картки, меню вгорі, класичний головний екран, сланцево-синій.
Sehr runde Ecken, Menü mit Text, Violettgrau.¦Дуже круглі кути, меню з текстом, фіолетово-сірий.
Für schwache Geräte: eckig und flach, große Karten, keine Bewegung, keine Trailer, OLED-Schwarz.¦Для слабких пристроїв: прямі кути й пласко, великі картки, без руху й трейлерів, чорний OLED.
""".trim()
