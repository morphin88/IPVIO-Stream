package com.ipvio.stream

// T-224l: touch wording (donation link, layout editor hints) and the "no app for the link" message. Format as in DictT224k:
// de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in their own blocks (German key ¦ text). Written by the assistant;
// not yet checked by native speakers.

/** Registers the rows of T-224l and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT224lTexts() {
    I18nCore.load(DictT224l)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT224lNl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT224lAr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT224lPl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT224lZh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT224lPt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT224lHe)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT224lUk)
}

val DictT224l = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦Tap a link below to open it in the browser. The QR code is the PayPal link and can be scanned with another device.¦Tarayıcıda açmak için aşağıdaki bir bağlantıya dokun. QR kodu PayPal bağlantısıdır ve başka bir cihazla taranabilir.¦Dodirni link ispod da ga otvoriš u pregledniku. QR kod je PayPal link i može se skenirati drugim uređajem.¦Dodirni poveznicu ispod da je otvoriš u pregledniku. QR kod je PayPal poveznica i može se skenirati drugim uređajem.¦Dodirni link ispod da ga otvoriš u pregledaču. QR kod je PayPal link i može se skenirati drugim uređajem.¦Toca un enlace de abajo para abrirlo en el navegador. El código QR es el enlace de PayPal y se puede escanear con otro dispositivo.¦Touche un lien ci-dessous pour l’ouvrir dans le navigateur. Le code QR est le lien PayPal et peut être scanné avec un autre appareil.¦Tocca un link qui sotto per aprirlo nel browser. Il codice QR è il link PayPal e può essere scansionato con un altro dispositivo.
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Tap: pick up or drop the row. "Up" and "Down" move it. The right side chooses "Shown" or "Hidden".¦Dokun: satırı al veya bırak. "Yukarı" ve "Aşağı" onu taşır. Sağ taraf "Gösterilen" veya "Gizli" seçer.¦Dodirni: uhvati ili spusti red. "Gore" i "Dolje" ga pomjeraju. Desno biraš "Prikazano" ili "Skriveno".¦Dodirni: uhvati ili spusti redak. "Gore" i "Dolje" ga pomiču. Desno biraš "Prikazano" ili "Skriveno".¦Dodirni: uhvati ili spusti red. "Gore" i "Dole" ga pomeraju. Desno biraš "Prikazano" ili "Sakriveno".¦Toca: coge o suelta la fila. "Arriba" y "Abajo" la mueven. A la derecha eliges "Mostrado" u "Oculto".¦Touche : saisir ou déposer la ligne. « Haut » et « Bas » la déplacent. À droite, choisis « Affiché » ou « Masqué ».¦Tocca: prendi o rilascia la riga. "Su" e "Giù" la spostano. A destra scegli "Mostrato" o "Nascosto".
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Tap: pick up or drop the entry. "Up" and "Down" move it. The right side chooses "Shown" or "Hidden".¦Dokun: öğeyi al veya bırak. "Yukarı" ve "Aşağı" onu taşır. Sağ taraf "Gösterilen" veya "Gizli" seçer.¦Dodirni: uhvati ili spusti stavku. "Gore" i "Dolje" je pomjeraju. Desno biraš "Prikazano" ili "Skriveno".¦Dodirni: uhvati ili spusti stavku. "Gore" i "Dolje" je pomiču. Desno biraš "Prikazano" ili "Skriveno".¦Dodirni: uhvati ili spusti stavku. "Gore" i "Dole" je pomeraju. Desno biraš "Prikazano" ili "Sakriveno".¦Toca: coge o suelta la entrada. "Arriba" y "Abajo" la mueven. A la derecha eliges "Mostrado" u "Oculto".¦Touche : saisir ou déposer l’entrée. « Haut » et « Bas » la déplacent. À droite, choisis « Affiché » ou « Masqué ».¦Tocca: prendi o rilascia la voce. "Su" e "Giù" la spostano. A destra scegli "Mostrato" o "Nascosto".
Keine App zum Öffnen des Links gefunden¦No app found to open the link¦Bağlantıyı açacak uygulama bulunamadı¦Nije pronađena aplikacija za otvaranje linka¦Nije pronađena aplikacija za otvaranje poveznice¦Nije pronađena aplikacija za otvaranje linka¦No se encontró ninguna app para abrir el enlace¦Aucune application pour ouvrir le lien¦Nessuna app trovata per aprire il link
"""

val DictT224lNl = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦Tik hieronder op een link om hem in de browser te openen. De QR-code is de PayPal-link en kan met een ander apparaat worden gescand.
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Tik: pak de rij op of laat hem los. "Omhoog" en "Omlaag" verplaatsen hem. Rechts kies je "Getoond" of "Verborgen".
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Tik: pak het item op of laat het los. "Omhoog" en "Omlaag" verplaatsen het. Rechts kies je "Getoond" of "Verborgen".
Keine App zum Öffnen des Links gefunden¦Geen app gevonden om de link te openen
"""

val DictT224lAr = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦المس أحد الروابط أدناه لفتحه في المتصفح. رمز QR هو رابط PayPal ويمكن مسحه بجهاز آخر.
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦المس: التقط الصف أو أفلته. «أعلى» و«أسفل» ينقلانه. على اليمين تختار «معروض» أو «مخفي».
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦المس: التقط العنصر أو أفلته. «أعلى» و«أسفل» ينقلانه. على اليمين تختار «معروض» أو «مخفي».
Keine App zum Öffnen des Links gefunden¦لم يتم العثور على تطبيق لفتح الرابط
"""

val DictT224lPl = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦Dotknij linku poniżej, aby otworzyć go w przeglądarce. Kod QR to link PayPal i można go zeskanować innym urządzeniem.
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Dotknij: chwyć lub upuść wiersz. „W górę” i „W dół” przesuwają go. Po prawej wybierasz „Pokazane” lub „Ukryte”.
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Dotknij: chwyć lub upuść pozycję. „W górę” i „W dół” przesuwają ją. Po prawej wybierasz „Pokazane” lub „Ukryte”.
Keine App zum Öffnen des Links gefunden¦Nie znaleziono aplikacji do otwarcia linku
"""

val DictT224lZh = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦点按下方的链接，即可在浏览器中打开。二维码是 PayPal 链接，可用另一台设备扫描。
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦点按：拿起或放下该行。“上移”和“下移”可移动它。右侧可选择“显示”或“隐藏”。
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦点按：拿起或放下该项。“上移”和“下移”可移动它。右侧可选择“显示”或“隐藏”。
Keine App zum Öffnen des Links gefunden¦未找到可打开链接的应用
"""

val DictT224lPt = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦Toque num link abaixo para abri-lo no navegador. O QR Code é o link do PayPal e pode ser escaneado com outro aparelho.
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Toque: pegue ou solte a linha. "Cima" e "Baixo" a movem. À direita você escolhe "Mostrado" ou "Oculto".
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Toque: pegue ou solte o item. "Cima" e "Baixo" o movem. À direita você escolhe "Mostrado" ou "Oculto".
Keine App zum Öffnen des Links gefunden¦Nenhum aplicativo encontrado para abrir o link
"""

val DictT224lHe = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦הקש על קישור למטה כדי לפתוח אותו בדפדפן. קוד ה-QR הוא קישור ה-PayPal וניתן לסרוק אותו במכשיר אחר.
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦הקש: אחוז או שחרר את השורה. "למעלה" ו"למטה" מזיזים אותה. מימין בוחרים "מוצג" או "מוסתר".
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦הקש: אחוז או שחרר את הפריט. "למעלה" ו"למטה" מזיזים אותו. מימין בוחרים "מוצג" או "מוסתר".
Keine App zum Öffnen des Links gefunden¦לא נמצאה אפליקציה לפתיחת הקישור
"""

val DictT224lUk = """
Tippe unten auf einen Link, um ihn im Browser zu öffnen. Der QR-Code ist der PayPal-Link und lässt sich mit einem anderen Gerät scannen.¦Торкнись посилання нижче, щоб відкрити його в браузері. QR-код — це посилання PayPal, його можна відсканувати іншим пристроєм.
Tippen: Reihe greifen oder ablegen. „Hoch“ und „Runter“ verschieben sie. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Торкнись: підхопи або відпусти рядок. «Вгору» і «Вниз» переміщують його. Праворуч обираєш «Показано» або «Приховано».
Tippen: Eintrag greifen oder ablegen. „Hoch“ und „Runter“ verschieben ihn. Rechts wählt „Gezeigt“ oder „Versteckt“.¦Торкнись: підхопи або відпусти пункт. «Вгору» і «Вниз» переміщують його. Праворуч обираєш «Показано» або «Приховано».
Keine App zum Öffnen des Links gefunden¦Не знайдено застосунку для відкриття посилання
"""
