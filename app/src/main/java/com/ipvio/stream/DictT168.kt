package com.ipvio.stream

// T-168 (issue #221): texts of the TV guide preview setting. Format as in DictUi: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it.
// Written by the assistant; not yet checked by native speakers (queue D3 / maintainer review).

/** Registers the rows of T-168 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT168Texts() {
    I18nCore.load(DictT168)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT168Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT168Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT168Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT168Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT168Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT168He)
}

val DictT168 = """
Vorschau im TV-Guide¦Preview in the TV guide¦TV rehberinde önizleme¦Pregled u TV vodiču¦Pregled u TV vodiču¦Pregled u TV vodiču¦Vista previa en la guía de TV¦Aperçu dans le guide TV¦Anteprima nella guida TV
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦OK on a channel in the TV guide first shows it in a small window without sound, and the guide stays open. A second OK opens the channel full screen. Needs a second connection of your provider and is off on weak devices. Default: off.¦TV rehberinde bir kanalda OK, kanalı önce sessiz küçük bir pencerede gösterir, rehber açık kalır. İkinci OK kanalı tam ekranda açar. Sağlayıcınızdan ikinci bir bağlantı gerektirir ve zayıf cihazlarda kapalıdır. Varsayılan: kapalı.¦OK na kanalu u TV vodiču prvo ga prikazuje u malom prozoru bez zvuka, a vodič ostaje otvoren. Drugi OK otvara kanal preko cijelog ekrana. Treba drugu vezu vašeg pružatelja i isključeno je na slabim uređajima. Zadano: isključeno.¦OK na kanalu u TV vodiču najprije ga prikazuje u malom prozoru bez zvuka, a vodič ostaje otvoren. Drugi OK otvara kanal preko cijelog zaslona. Treba drugu vezu vašeg pružatelja i isključeno je na slabim uređajima. Zadano: isključeno.¦OK na kanalu u TV vodiču prvo ga prikazuje u malom prozoru bez zvuka, a vodič ostaje otvoren. Drugi OK otvara kanal preko celog ekrana. Treba drugu vezu vašeg provajdera i isključeno je na slabim uređajima. Podrazumevano: isključeno.¦OK en un canal de la guía de TV lo muestra primero en una ventana pequeña sin sonido y la guía sigue abierta. Un segundo OK abre el canal a pantalla completa. Necesita una segunda conexión de tu proveedor y está desactivado en dispositivos lentos. Por defecto: desactivado.¦OK sur une chaîne du guide TV l'affiche d'abord dans une petite fenêtre sans son, le guide reste ouvert. Un second OK ouvre la chaîne en plein écran. Nécessite une seconde connexion de votre fournisseur et reste désactivé sur les appareils peu puissants. Par défaut : désactivé.¦OK su un canale nella guida TV lo mostra prima in una piccola finestra senza audio, la guida resta aperta. Un secondo OK apre il canale a schermo intero. Richiede una seconda connessione del tuo fornitore ed è disattivato sui dispositivi poco potenti. Predefinito: disattivato.
"""

val DictT168Nl = """
Vorschau im TV-Guide¦Voorbeeld in de tv-gids
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦OK op een zender in de tv-gids toont de zender eerst in een klein venster zonder geluid, de gids blijft open. Een tweede OK opent de zender op volledig scherm. Heeft een tweede verbinding van je aanbieder nodig en staat uit op zwakke apparaten. Standaard: uit.
"""

val DictT168Ar = """
Vorschau im TV-Guide¦معاينة في دليل التلفزيون
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦يعرض الضغط على OK على قناة في دليل التلفزيون القناة أولًا في نافذة صغيرة بدون صوت ويبقى الدليل مفتوحًا. الضغطة الثانية على OK تفتح القناة بملء الشاشة. يحتاج اتصالًا ثانيًا من مزوّدك ومعطّل على الأجهزة الضعيفة. الافتراضي: معطّل.
"""

val DictT168Pl = """
Vorschau im TV-Guide¦Podgląd w przewodniku TV
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦OK na kanale w przewodniku TV pokazuje go najpierw w małym oknie bez dźwięku, a przewodnik pozostaje otwarty. Drugie OK otwiera kanał na pełnym ekranie. Wymaga drugiego połączenia u dostawcy i jest wyłączone na słabych urządzeniach. Domyślnie: wyłączone.
"""

val DictT168Zh = """
Vorschau im TV-Guide¦电视指南中的预览
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦在电视指南中对频道按确定键，会先在无声的小窗口中显示该频道，指南保持打开。再按一次确定键会全屏打开该频道。需要运营商提供第二个连接，在性能较弱的设备上关闭。默认：关闭。
"""

val DictT168Pt = """
Vorschau im TV-Guide¦Pré-visualização no guia de TV
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦OK num canal do guia de TV mostra-o primeiro numa janela pequena sem som e o guia fica aberto. Um segundo OK abre o canal em ecrã inteiro. Precisa de uma segunda ligação do seu fornecedor e está desligado em dispositivos fracos. Predefinição: desligado.
"""

val DictT168He = """
Vorschau im TV-Guide¦תצוגה מקדימה במדריך הטלוויזיה
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦לחיצה על OK על ערוץ במדריך הטלוויזיה מציגה אותו קודם בחלון קטן ללא קול והמדריך נשאר פתוח. לחיצה שנייה על OK פותחת את הערוץ במסך מלא. דורש חיבור שני מהספק ומושבת במכשירים חלשים. ברירת מחדל: כבוי.
"""
