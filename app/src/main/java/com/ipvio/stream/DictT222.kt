package com.ipvio.stream

// T-222: translations of the texts added by the player optimisation (playback tuning settings, retry messages with a variable
// limit). Format as in DictUi: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in their own blocks.
// Written by the assistant; not yet checked by native speakers (TRANSLATION-QUEUE, T-222).

/** Registers the rows of T-222 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT222Texts() {
    I18nCore.load(DictT222)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT222Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT222Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT222Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT222Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT222Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT222He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT222Uk)
}

val DictT222 = """
Automatische Neuversuche¦Automatic retries¦Otomatik yeniden denemeler¦Automatski ponovni pokušaji¦Automatski ponovni pokušaji¦Automatski ponovni pokušaji¦Reintentos automáticos¦Nouvelles tentatives automatiques¦Tentativi automatici
Weniger – schneller aufgeben¦Fewer – give up sooner¦Daha az – daha erken vazgeç¦Manje – brže odustani¦Manje – brže odustani¦Manje – brže odustani¦Menos – rendirse antes¦Moins – abandonner plus tôt¦Meno – rinuncia prima
Mehr – länger versuchen¦More – keep trying longer¦Daha fazla – daha uzun dene¦Više – pokušavaj duže¦Više – pokušavaj dulje¦Više – pokušavaj duže¦Más – seguir intentando más tiempo¦Plus – essayer plus longtemps¦Di più – riprova più a lungo
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦How often the player retries by itself after a connection error before it shows a message or takes another source: movies and series 1, 3 or 6 times, Live TV 20, 50 or 100 times. "More" helps with providers that often drop for a moment; "Fewer" shows an error sooner.¦Oynatıcının bir bağlantı hatasından sonra, mesaj göstermeden veya başka bir kaynağa geçmeden önce kendi kendine kaç kez yeniden denediği: filmler ve diziler 1, 3 veya 6 kez, Canlı TV 20, 50 veya 100 kez. "Daha fazla", sık sık kısa kesintiler yaşayan sağlayıcılarda işe yarar; "Daha az" hatayı daha erken gösterir.¦Koliko puta plejer sam ponovo pokušava nakon greške veze prije nego što prikaže poruku ili uzme drugi izvor: filmovi i serije 1, 3 ili 6 puta, TV uživo 20, 50 ili 100 puta. "Više" pomaže kod provajdera koji često nakratko prekidaju; "Manje" brže prikazuje grešku.¦Koliko puta player sam ponovno pokušava nakon pogreške veze prije nego što prikaže poruku ili uzme drugi izvor: filmovi i serije 1, 3 ili 6 puta, TV uživo 20, 50 ili 100 puta. „Više” pomaže kod pružatelja koji često nakratko prekidaju; „Manje” brže prikazuje pogrešku.¦Koliko puta plejer sam ponovo pokušava posle greške veze pre nego što prikaže poruku ili uzme drugi izvor: filmovi i serije 1, 3 ili 6 puta, TV uživo 20, 50 ili 100 puta. „Više“ pomaže kod provajdera koji često nakratko prekidaju; „Manje“ brže prikazuje grešku.¦Cuántas veces el reproductor reintenta por sí solo tras un error de conexión antes de mostrar un mensaje o usar otra fuente: películas y series 1, 3 o 6 veces, TV en directo 20, 50 o 100 veces. «Más» ayuda con proveedores que se cortan a menudo un momento; «Menos» muestra un error antes.¦Combien de fois le lecteur réessaie de lui-même après une erreur de connexion avant d'afficher un message ou de prendre une autre source : films et séries 1, 3 ou 6 fois, TV en direct 20, 50 ou 100 fois. « Plus » aide avec les fournisseurs qui coupent souvent un instant ; « Moins » affiche une erreur plus tôt.¦Quante volte il lettore riprova da solo dopo un errore di connessione prima di mostrare un messaggio o usare un'altra fonte: film e serie 1, 3 o 6 volte, TV in diretta 20, 50 o 100 volte. «Di più» aiuta con i provider che si interrompono spesso per un attimo; «Meno» mostra un errore prima.
Live-Vorschau auf der Startseite¦Live preview on the home screen¦Ana ekranda canlı önizleme¦Pregled uživo na početnom ekranu¦Pregled uživo na početnom zaslonu¦Pregled uživo na početnom ekranu¦Vista previa en directo en la pantalla de inicio¦Aperçu en direct sur l'écran d'accueil¦Anteprima in diretta nella schermata iniziale
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦Plays a highlighted channel without sound in the big picture of the home screen. This needs a second connection to your provider and some memory. Off: only the last still picture or the logo.¦Ana ekranda seçili bir kanalı büyük resimde sessiz oynatır. Bunun için sağlayıcına ikinci bir bağlantı ve biraz bellek gerekir. Kapalı: yalnızca son durağan görüntü veya logo.¦Reproducira označeni kanal bez zvuka u velikoj slici početnog ekrana. Za to je potrebna druga veza s provajderom i nešto memorije. Isključeno: samo posljednja statična slika ili logo.¦Reproducira označeni kanal bez zvuka u velikoj slici početnog zaslona. Za to je potrebna druga veza s pružateljem i nešto memorije. Isključeno: samo posljednja statična slika ili logotip.¦Reprodukuje označeni kanal bez zvuka u velikoj slici početnog ekrana. Za to je potrebna druga veza sa provajderom i nešto memorije. Isključeno: samo poslednja statična slika ili logo.¦Reproduce sin sonido el canal resaltado en la imagen grande de la pantalla de inicio. Necesita una segunda conexión con tu proveedor y algo de memoria. Desactivado: solo la última imagen fija o el logotipo.¦Lit sans le son la chaîne sélectionnée dans la grande image de l'écran d'accueil. Cela demande une deuxième connexion à ton fournisseur et un peu de mémoire. Désactivé : seulement la dernière image fixe ou le logo.¦Riproduce senza audio il canale evidenziato nell'immagine grande della schermata iniziale. Richiede una seconda connessione al provider e un po' di memoria. Disattivato: solo l'ultima immagine fissa o il logo.
Live TV: bei Ruckeln andere Qualität¦Live TV: other quality on stutter¦Canlı TV: takılmada başka kalite¦TV uživo: druga kvaliteta pri zastajkivanju¦TV uživo: druga kvaliteta pri zastajkivanju¦TV uživo: drugi kvalitet pri zastajkivanju¦TV en directo: otra calidad si se entrecorta¦TV en direct : autre qualité en cas de saccades¦TV in diretta: altra qualità se scatta
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦If a channel stutters several times and it exists in several qualities (e.g. Full HD and HD), the player switches to the next one. The better quality returns only after you switch channels. Off: the player only reconnects, as before.¦Bir kanal birkaç kez takılırsa ve birden fazla kalitede varsa (ör. Full HD ve HD), oynatıcı bir sonrakine geçer. Daha iyi kalite ancak kanal değiştirdikten sonra geri gelir. Kapalı: oynatıcı eskisi gibi yalnızca yeniden bağlanır.¦Ako kanal zastajkuje više puta i postoji u više kvaliteta (npr. Full HD i HD), plejer prelazi na sljedeću. Bolja kvaliteta se vraća tek nakon promjene kanala. Isključeno: plejer se samo ponovo povezuje, kao do sada.¦Ako kanal zastajkuje više puta i postoji u više kvaliteta (npr. Full HD i HD), player prelazi na sljedeću. Bolja kvaliteta vraća se tek nakon promjene kanala. Isključeno: player se samo ponovno povezuje, kao dosad.¦Ako kanal zastajkuje više puta i postoji u više kvaliteta (npr. Full HD i HD), plejer prelazi na sledeći. Bolji kvalitet se vraća tek posle promene kanala. Isključeno: plejer se samo ponovo povezuje, kao do sada.¦Si un canal se entrecorta varias veces y existe en varias calidades (p. ej. Full HD y HD), el reproductor cambia a la siguiente. La mejor calidad solo vuelve al cambiar de canal. Desactivado: el reproductor solo vuelve a conectar, como hasta ahora.¦Si une chaîne saccade plusieurs fois et existe en plusieurs qualités (p. ex. Full HD et HD), le lecteur passe à la suivante. La meilleure qualité ne revient qu'après un changement de chaîne. Désactivé : le lecteur se reconnecte seulement, comme avant.¦Se un canale scatta più volte ed esiste in più qualità (ad es. Full HD e HD), il lettore passa alla successiva. La qualità migliore torna solo dopo un cambio di canale. Disattivato: il lettore si riconnette soltanto, come prima.
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦Connection lost – retrying ({#0}/{#1})¦Bağlantı kesildi – yeniden deneniyor ({#0}/{#1})¦Veza prekinuta – ponovni pokušaj ({#0}/{#1})¦Veza prekinuta – ponovni pokušaj ({#0}/{#1})¦Veza prekinuta – ponovni pokušaj ({#0}/{#1})¦Conexión perdida – reintentando ({#0}/{#1})¦Connexion perdue – nouvelle tentative ({#0}/{#1})¦Connessione persa – nuovo tentativo ({#0}/{#1})
Verbindung hängt – neuer Versuch ({#0}/{#1})¦Connection stalled – trying again ({#0}/{#1})¦Bağlantı takıldı – yeniden deneniyor ({#0}/{#1})¦Veza zastaje – novi pokušaj ({#0}/{#1})¦Veza zastaje – novi pokušaj ({#0}/{#1})¦Veza zastaje – novi pokušaj ({#0}/{#1})¦La conexión se ha colgado – nuevo intento ({#0}/{#1})¦Connexion bloquée – nouvel essai ({#0}/{#1})¦Connessione bloccata – nuovo tentativo ({#0}/{#1})
"""

val DictT222Nl = """
Automatische Neuversuche¦Automatische nieuwe pogingen
Weniger – schneller aufgeben¦Minder – sneller opgeven
Mehr – länger versuchen¦Meer – langer blijven proberen
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦Hoe vaak de speler na een verbindingsfout zelf opnieuw probeert voordat hij een melding toont of een andere bron neemt: films en series 1, 3 of 6 keer, live-tv 20, 50 of 100 keer. ‘Meer’ helpt bij aanbieders die vaak even wegvallen; ‘Minder’ toont een fout sneller.
Live-Vorschau auf der Startseite¦Livevoorbeeld op het startscherm
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦Speelt een gemarkeerde zender zonder geluid af in het grote beeld van het startscherm. Dit vraagt een tweede verbinding met je aanbieder en wat geheugen. Uit: alleen het laatste stilstaande beeld of het logo.
Live TV: bei Ruckeln andere Qualität¦Live-tv: andere kwaliteit bij haperen
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦Hapert een zender meerdere keren en bestaat hij in meerdere kwaliteiten (bijv. Full HD en HD), dan schakelt de speler naar de volgende. De betere kwaliteit komt pas terug na een zenderwissel. Uit: de speler maakt alleen opnieuw verbinding, zoals voorheen.
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦Verbinding verbroken – nieuwe poging ({#0}/{#1})
Verbindung hängt – neuer Versuch ({#0}/{#1})¦Verbinding hangt – nieuwe poging ({#0}/{#1})
"""

val DictT222Ar = """
Automatische Neuversuche¦إعادة المحاولة التلقائية
Weniger – schneller aufgeben¦أقل – التوقف أسرع
Mehr – länger versuchen¦أكثر – المحاولة لمدة أطول
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦عدد المرات التي يعيد فيها المشغل المحاولة من تلقاء نفسه بعد خطأ في الاتصال قبل أن يعرض رسالة أو يأخذ مصدرًا آخر: الأفلام والمسلسلات 1 أو 3 أو 6 مرات، والبث المباشر 20 أو 50 أو 100 مرة. «أكثر» يفيد مع المزودين الذين ينقطعون كثيرًا للحظات؛ «أقل» يعرض الخطأ أسرع.
Live-Vorschau auf der Startseite¦معاينة مباشرة على الشاشة الرئيسية
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦يعرض القناة المحددة بدون صوت في الصورة الكبيرة على الشاشة الرئيسية. يحتاج ذلك إلى اتصال ثانٍ بمزودك وبعض الذاكرة. إيقاف: آخر صورة ثابتة أو الشعار فقط.
Live TV: bei Ruckeln andere Qualität¦البث المباشر: جودة أخرى عند التقطع
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦إذا تقطعت قناة عدة مرات وكانت متوفرة بعدة جودات (مثل Full HD وHD)، ينتقل المشغل إلى الجودة التالية. تعود الجودة الأفضل فقط بعد تغيير القناة. إيقاف: يعيد المشغل الاتصال فقط كما كان من قبل.
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦انقطع الاتصال — محاولة جديدة ({#0}/{#1})
Verbindung hängt – neuer Versuch ({#0}/{#1})¦الاتصال متوقف – محاولة جديدة ({#0}/{#1})
"""

val DictT222Pl = """
Automatische Neuversuche¦Automatyczne ponowne próby
Weniger – schneller aufgeben¦Mniej – szybciej się poddawaj
Mehr – länger versuchen¦Więcej – próbuj dłużej
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦Ile razy odtwarzacz sam ponawia próbę po błędzie połączenia, zanim pokaże komunikat lub weźmie inne źródło: filmy i seriale 1, 3 lub 6 razy, telewizja na żywo 20, 50 lub 100 razy. „Więcej” pomaga u dostawców, którzy często na chwilę zrywają połączenie; „Mniej” szybciej pokazuje błąd.
Live-Vorschau auf der Startseite¦Podgląd na żywo na ekranie głównym
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦Odtwarza zaznaczony kanał bez dźwięku w dużym obrazie ekranu głównego. Wymaga to drugiego połączenia z dostawcą i trochę pamięci. Wyłączone: tylko ostatnia klatka lub logo.
Live TV: bei Ruckeln andere Qualität¦TV na żywo: inna jakość przy zacinaniu
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦Jeśli kanał kilka razy się zacina i jest dostępny w kilku jakościach (np. Full HD i HD), odtwarzacz przełącza się na następną. Lepsza jakość wraca dopiero po zmianie kanału. Wyłączone: odtwarzacz tylko łączy się ponownie, jak dotąd.
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦Utracono połączenie – ponawianie ({#0}/{#1})
Verbindung hängt – neuer Versuch ({#0}/{#1})¦Połączenie zawiesiło się – ponowna próba ({#0}/{#1})
"""

val DictT222Zh = """
Automatische Neuversuche¦自动重试
Weniger – schneller aufgeben¦较少 – 更早放弃
Mehr – länger versuchen¦较多 – 坚持更久
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦连接出错后，播放器在显示提示或换用其他片源之前自动重试的次数：电影和剧集 1、3 或 6 次，直播电视 20、50 或 100 次。“较多”适合经常短暂断线的提供商；“较少”会更早显示错误。
Live-Vorschau auf der Startseite¦主屏幕直播预览
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦在主屏幕的大图中静音播放选中的频道。这需要与提供商建立第二个连接，并占用一些内存。关闭：只显示最后一张静止画面或台标。
Live TV: bei Ruckeln andere Qualität¦直播电视：卡顿时换画质
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦如果某个频道多次卡顿且有多种画质（例如全高清和高清），播放器会切换到下一种画质。只有切换频道后才会恢复更好的画质。关闭：播放器像以前一样只重新连接。
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦连接中断 —— 正在重试（{#0}/{#1}）
Verbindung hängt – neuer Versuch ({#0}/{#1})¦连接停滞 —— 正在重试（{#0}/{#1}）
"""

val DictT222Pt = """
Automatische Neuversuche¦Novas tentativas automáticas
Weniger – schneller aufgeben¦Menos – desistir mais cedo
Mehr – länger versuchen¦Mais – tentar por mais tempo
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦Quantas vezes o player tenta de novo sozinho após um erro de conexão antes de mostrar uma mensagem ou usar outra fonte: filmes e séries 1, 3 ou 6 vezes, TV ao vivo 20, 50 ou 100 vezes. "Mais" ajuda com provedores que caem com frequência por um instante; "Menos" mostra um erro mais cedo.
Live-Vorschau auf der Startseite¦Prévia ao vivo na tela inicial
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦Reproduz sem som o canal destacado na imagem grande da tela inicial. Isso precisa de uma segunda conexão com o provedor e de um pouco de memória. Desligado: só a última imagem parada ou o logotipo.
Live TV: bei Ruckeln andere Qualität¦TV ao vivo: outra qualidade ao travar
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦Se um canal travar várias vezes e existir em várias qualidades (por ex. Full HD e HD), o player muda para a próxima. A melhor qualidade só volta depois de mudar de canal. Desligado: o player apenas reconecta, como antes.
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦Conexão interrompida – nova tentativa ({#0}/{#1})
Verbindung hängt – neuer Versuch ({#0}/{#1})¦Conexão instável – tentando novamente ({#0}/{#1})
"""

val DictT222He = """
Automatische Neuversuche¦ניסיונות חוזרים אוטומטיים
Weniger – schneller aufgeben¦פחות – לוותר מהר יותר
Mehr – länger versuchen¦יותר – לנסות זמן רב יותר
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦כמה פעמים הנגן מנסה שוב בעצמו אחרי שגיאת חיבור לפני שהוא מציג הודעה או עובר למקור אחר: סרטים וסדרות 1, 3 או 6 פעמים, טלוויזיה חיה 20, 50 או 100 פעמים. "יותר" עוזר אצל ספקים שמתנתקים לעיתים קרובות לרגע; "פחות" מציג שגיאה מהר יותר.
Live-Vorschau auf der Startseite¦תצוגה מקדימה חיה במסך הבית
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦מנגן ללא קול את הערוץ המסומן בתמונה הגדולה של מסך הבית. הדבר דורש חיבור שני לספק ומעט זיכרון. כבוי: רק התמונה הקפואה האחרונה או הלוגו.
Live TV: bei Ruckeln andere Qualität¦טלוויזיה חיה: איכות אחרת כשיש גמגום
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦אם ערוץ מגמגם כמה פעמים והוא קיים בכמה איכויות (למשל Full HD ו-HD), הנגן עובר לאיכות הבאה. האיכות הטובה יותר חוזרת רק אחרי החלפת ערוץ. כבוי: הנגן רק מתחבר מחדש, כמו קודם.
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦החיבור נותק – מנסה שוב ({#0}/{#1})
Verbindung hängt – neuer Versuch ({#0}/{#1})¦החיבור נתקע – מנסה שוב ({#0}/{#1})
"""

val DictT222Uk = """
Automatische Neuversuche¦Автоматичні повторні спроби
Weniger – schneller aufgeben¦Менше – здатися швидше
Mehr – länger versuchen¦Більше – пробувати довше
Wie oft der Player nach einem Verbindungsfehler selbst neu startet, bevor er eine Meldung zeigt oder eine andere Quelle nimmt: Filme und Serien 1, 3 oder 6 Mal, Live TV 20, 50 oder 100 Mal. „Mehr“ hilft bei Anbietern, die oft kurz abbrechen; „Weniger“ zeigt einen Fehler schneller.¦Скільки разів програвач сам перезапускається після помилки з’єднання, перш ніж показати повідомлення або взяти інше джерело: фільми й серіали 1, 3 або 6 разів, Live TV 20, 50 або 100 разів. «Більше» допомагає з провайдерами, які часто ненадовго обриваються; «Менше» швидше показує помилку.
Live-Vorschau auf der Startseite¦Живий перегляд на головному екрані
Spielt einen markierten Sender auf der Startseite ohne Ton im großen Bild. Das braucht eine zweite Verbindung zum Anbieter und etwas Arbeitsspeicher. Aus: nur das letzte Standbild oder das Logo.¦Відтворює вибраний канал без звуку у великому зображенні на головному екрані. Для цього потрібне друге з’єднання з провайдером і трохи пам’яті. Вимкнено: лише останній стоп-кадр або логотип.
Live TV: bei Ruckeln andere Qualität¦Live TV: інша якість при підвисанні
Ruckelt ein Sender mehrmals und gibt es ihn in mehreren Qualitäten (z. B. Full HD und HD), wechselt der Player auf die nächste. Die bessere Qualität kommt erst nach einem Senderwechsel zurück. Aus: der Player verbindet nur neu, wie bisher.¦Якщо канал кілька разів підвисає і має кілька якостей (напр. Full HD і HD), програвач переходить на наступну. Краща якість повертається лише після зміни каналу. Вимкнено: програвач лише перепідключається, як раніше.
Verbindung unterbrochen – neuer Versuch ({#0}/{#1})¦З’єднання перервано – нова спроба ({#0}/{#1})
Verbindung hängt – neuer Versuch ({#0}/{#1})¦З’єднання зависло – нова спроба ({#0}/{#1})
"""
