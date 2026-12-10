package com.ipvio.stream

// T-208: translations of the texts added in the issue pass of 10 Dec 2026 (T-198 start channel, T-201 subscription end, T-204 aspect mode,
// T-205 and T-206 Google Drive). Format as in DictUi: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it; the other languages in their own blocks.
// Written by the assistant; not yet checked by native speakers (queue D3 / maintainer review).

/** Registers the rows of T-208 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT208Texts() {
    I18nCore.load(DictT208)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT208Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT208Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT208Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT208Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT208Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT208He)
}

val DictT208 = """
Als Startsender festlegen¦Set as start channel¦Başlangıç kanalı olarak ayarla¦Postavi kao početni kanal¦Postavi kao početni kanal¦Postavi kao početni kanal¦Establecer como canal de inicio¦Définir comme chaîne de démarrage¦Imposta come canale di avvio
Startsender entfernen¦Remove start channel¦Başlangıç kanalını kaldır¦Ukloni početni kanal¦Ukloni početni kanal¦Ukloni početni kanal¦Quitar canal de inicio¦Retirer la chaîne de démarrage¦Rimuovi canale di avvio
Startsender: {0}¦Start channel: {0}¦Başlangıç kanalı: {0}¦Početni kanal: {0}¦Početni kanal: {0}¦Početni kanal: {0}¦Canal de inicio: {0}¦Chaîne de démarrage : {0}¦Canale di avvio: {0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦It always plays at start, even if you watched something else last.¦Başlangıçta her zaman oynatılır, en son başka bir şey izlemiş olsan bile.¦Uvijek se pokreće pri startu, čak i ako si zadnje gledao nešto drugo.¦Uvijek se pokreće pri pokretanju, čak i ako si zadnje gledao nešto drugo.¦Uvek se pokreće pri startu, čak i ako si poslednje gledao nešto drugo.¦Se reproduce siempre al iniciar, aunque hayas visto otra cosa por última vez.¦Elle démarre toujours au lancement, même si tu as regardé autre chose en dernier.¦Parte sempre all'avvio, anche se hai guardato altro per ultimo.
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦You choose a fixed start channel with the menu key (or hold OK) on a channel: "Set as start channel".¦Sabit bir başlangıç kanalını, bir kanalda menü tuşuyla (veya OK'ye basılı tutarak) seçersin: "Başlangıç kanalı olarak ayarla".¦Stalni početni kanal biraš tipkom menija (ili držanjem OK) na kanalu: "Postavi kao početni kanal".¦Stalni početni kanal biraš tipkom izbornika (ili držanjem OK) na kanalu: „Postavi kao početni kanal”.¦Stalni početni kanal biraš tasterom menija (ili držanjem OK) na kanalu: „Postavi kao početni kanal“.¦Eliges un canal de inicio fijo con la tecla de menú (o manteniendo OK) en un canal: «Establecer como canal de inicio».¦Tu choisis une chaîne de démarrage fixe avec la touche menu (ou en maintenant OK) sur une chaîne : « Définir comme chaîne de démarrage ».¦Scegli un canale di avvio fisso con il tasto menu (o tenendo premuto OK) su un canale: «Imposta come canale di avvio».
Abo bis {0} (noch {1} Tage)¦Subscription until {0} ({1} days left)¦Abonelik bitişi: {0} ({1} gün kaldı)¦Pretplata do {0} (još {1} dana)¦Pretplata do {0} (još {1} dana)¦Pretplata do {0} (još {1} dana)¦Suscripción hasta el {0} (quedan {1} días)¦Abonnement jusqu'au {0} ({1} jours restants)¦Abbonamento fino al {0} ({1} giorni rimasti)
Abo abgelaufen¦Subscription expired¦Abonelik sona erdi¦Pretplata je istekla¦Pretplata je istekla¦Pretplata je istekla¦Suscripción caducada¦Abonnement expiré¦Abbonamento scaduto
Abo ohne Ablaufdatum¦Subscription without an end date¦Bitiş tarihi olmayan abonelik¦Pretplata bez datuma isteka¦Pretplata bez datuma isteka¦Pretplata bez datuma isteka¦Suscripción sin fecha de caducidad¦Abonnement sans date d'expiration¦Abbonamento senza data di scadenza
Originalgröße¦Original size¦Orijinal boyut¦Originalna veličina¦Originalna veličina¦Originalna veličina¦Tamaño original¦Taille d'origine¦Dimensione originale
Täglich automatisch sichern¦Back up automatically every day¦Her gün otomatik yedekle¦Sigurnosna kopija automatski svaki dan¦Automatska sigurnosna kopija svaki dan¦Automatska rezervna kopija svaki dan¦Copia de seguridad automática diaria¦Sauvegarde automatique quotidienne¦Backup automatico giornaliero
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦Backs up to Google Drive once a day in the background, only on Wi-Fi or LAN, not on mobile data. With a sync password, playlists are backed up too. The sync password is stored on this device for this.¦Günde bir kez arka planda Google Drive'a yedekler; yalnızca Wi-Fi veya LAN üzerinden, mobil veriyle değil. Eşitleme parolası varsa listeler de yedeklenir. Bunun için eşitleme parolası bu cihazda saklanır.¦Jednom dnevno u pozadini pravi sigurnosnu kopiju na Google Drive, samo preko WiFi-ja ili LAN-a, ne preko mobilnih podataka. Uz lozinku za sinhronizaciju sigurnosno se kopiraju i playliste. Lozinka za sinhronizaciju se u tu svrhu čuva na ovom uređaju.¦Jednom dnevno u pozadini sprema sigurnosnu kopiju na Google Drive, samo preko Wi-Fi-ja ili LAN-a, ne preko mobilnih podataka. Uz lozinku za sinkronizaciju sigurnosno se kopiraju i playliste. Lozinka za sinkronizaciju u tu se svrhu sprema na ovom uređaju.¦Jednom dnevno u pozadini pravi rezervnu kopiju na Google Drive, samo preko Wi-Fi-ja ili LAN-a, ne preko mobilnih podataka. Uz lozinku za sinhronizaciju rezervno se kopiraju i plejliste. Lozinka za sinhronizaciju se u tu svrhu čuva na ovom uređaju.¦Hace una copia de seguridad en Google Drive una vez al día en segundo plano, solo con Wi-Fi o LAN, no con datos móviles. Con una contraseña de sincronización también se copian las listas. La contraseña de sincronización se guarda para ello en este dispositivo.¦Sauvegarde une fois par jour en arrière-plan sur Google Drive, uniquement en Wi-Fi ou LAN, pas en données mobiles. Avec un mot de passe de synchronisation, les playlists sont aussi sauvegardées. Le mot de passe de synchronisation est enregistré pour cela sur cet appareil.¦Esegue un backup su Google Drive una volta al giorno in background, solo con Wi-Fi o LAN, non con i dati mobili. Con una password di sincronizzazione vengono salvate anche le playlist. La password di sincronizzazione viene memorizzata a questo scopo su questo dispositivo.
Aufnahmen in Google Drive kopieren¦Copy recordings to Google Drive¦Kayıtları Google Drive'a kopyala¦Kopiraj snimke na Google Drive¦Kopiraj snimke na Google Drive¦Kopiraj snimke na Google Drive¦Copiar grabaciones a Google Drive¦Copier les enregistrements vers Google Drive¦Copia le registrazioni su Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦Every finished recording is also uploaded to your Google Drive folder "IPVIO Stream Sync", only on Wi-Fi or LAN. The recording stays on the device; it is never deleted automatically. Recordings are large and need space in your Drive.¦Biten her kayıt ayrıca Google Drive'ındaki "IPVIO Stream Sync" klasörüne yüklenir; yalnızca Wi-Fi veya LAN üzerinden. Kayıt cihazda kalır; asla otomatik silinmez. Kayıtlar büyüktür ve Drive'ında yer kaplar.¦Svaka završena snimka se dodatno učitava u tvoj Google Drive folder „IPVIO Stream Sync“, samo preko WiFi-ja ili LAN-a. Snimka ostaje na uređaju; nikada se ne briše automatski. Snimke su velike i zauzimaju prostor na tvom Driveu.¦Svaka dovršena snimka dodatno se učitava u tvoju mapu Google Drivea „IPVIO Stream Sync”, samo preko Wi-Fi-ja ili LAN-a. Snimka ostaje na uređaju; nikad se ne briše automatski. Snimke su velike i zauzimaju prostor na tvom Driveu.¦Svaka završena snimka se dodatno otprema u tvoj Google Drive folder „IPVIO Stream Sync“, samo preko Wi-Fi-ja ili LAN-a. Snimak ostaje na uređaju; nikada se ne briše automatski. Snimci su veliki i zauzimaju prostor na tvom Drive-u.¦Cada grabación terminada se sube además a tu carpeta de Google Drive «IPVIO Stream Sync», solo con Wi-Fi o LAN. La grabación permanece en el dispositivo; nunca se borra automáticamente. Las grabaciones son grandes y ocupan espacio en tu Drive.¦Chaque enregistrement terminé est aussi envoyé dans ton dossier Google Drive « IPVIO Stream Sync », uniquement en Wi-Fi ou LAN. L'enregistrement reste sur l'appareil ; il n'est jamais supprimé automatiquement. Les enregistrements sont volumineux et prennent de la place sur ton Drive.¦Ogni registrazione terminata viene caricata anche nella tua cartella Google Drive «IPVIO Stream Sync», solo con Wi-Fi o LAN. La registrazione resta sul dispositivo; non viene mai eliminata automaticamente. Le registrazioni sono grandi e occupano spazio sul tuo Drive.
In Drive kopieren¦Copy to Drive¦Drive'a kopyala¦Kopiraj na Drive¦Kopiraj na Drive¦Kopiraj na Drive¦Copiar a Drive¦Copier vers Drive¦Copia su Drive
In Drive¦In Drive¦Drive'da¦Na Driveu¦Na Driveu¦Na Drive-u¦En Drive¦Dans Drive¦Su Drive
"""

val DictT208Nl = """
Als Startsender festlegen¦Instellen als startzender
Startsender entfernen¦Startzender verwijderen
Startsender: {0}¦Startzender: {0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦Hij start altijd bij het opstarten, ook als je als laatste iets anders keek.
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦Een vaste startzender kies je met de menutoets (of OK ingedrukt houden) op een zender: ‘Instellen als startzender’.
Abo bis {0} (noch {1} Tage)¦Abonnement tot {0} (nog {1} dagen)
Abo abgelaufen¦Abonnement verlopen
Abo ohne Ablaufdatum¦Abonnement zonder einddatum
Originalgröße¦Originele grootte
Täglich automatisch sichern¦Dagelijks automatisch back-uppen
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦Maakt één keer per dag op de achtergrond een back-up naar Google Drive, alleen via wifi of lan, niet via mobiele data. Met een synchronisatiewachtwoord worden ook playlists geback-upt. Het synchronisatiewachtwoord wordt hiervoor op dit apparaat opgeslagen.
Aufnahmen in Google Drive kopieren¦Opnames kopiëren naar Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦Elke voltooide opname wordt ook geüpload naar je Google Drive-map ‘IPVIO Stream Sync’, alleen via wifi of lan. De opname blijft op het apparaat; ze wordt nooit automatisch verwijderd. Opnames zijn groot en nemen ruimte in op je Drive.
In Drive kopieren¦Kopiëren naar Drive
In Drive¦In Drive
"""

val DictT208Ar = """
Als Startsender festlegen¦تعيين كقناة بدء التشغيل
Startsender entfernen¦إزالة قناة بدء التشغيل
Startsender: {0}¦قناة البدء: {0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦يعمل دائمًا عند بدء التشغيل، حتى لو شاهدت شيئًا آخر في المرة الأخيرة.
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦تختار قناة بدء ثابتة بمفتاح القائمة (أو بالضغط مع الاستمرار على OK) على قناة: «تعيين كقناة بدء التشغيل».
Abo bis {0} (noch {1} Tage)¦الاشتراك حتى {0} (متبقي {1} يومًا)
Abo abgelaufen¦انتهى الاشتراك
Abo ohne Ablaufdatum¦اشتراك بلا تاريخ انتهاء
Originalgröße¦الحجم الأصلي
Täglich automatisch sichern¦نسخ احتياطي تلقائي يوميًا
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦ينشئ نسخة احتياطية على Google Drive مرة واحدة يوميًا في الخلفية، عبر Wi-Fi أو الشبكة المحلية فقط وليس عبر بيانات الجوال. مع كلمة مرور المزامنة تُحفظ قوائم التشغيل أيضًا. تُحفظ كلمة مرور المزامنة على هذا الجهاز لهذا الغرض.
Aufnahmen in Google Drive kopieren¦نسخ التسجيلات إلى Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦يُرفع كل تسجيل منتهٍ أيضًا إلى مجلد Google Drive الخاص بك «IPVIO Stream Sync»، عبر Wi-Fi أو الشبكة المحلية فقط. يبقى التسجيل على الجهاز ولا يُحذف تلقائيًا أبدًا. التسجيلات كبيرة وتحتاج إلى مساحة في Drive الخاص بك.
In Drive kopieren¦نسخ إلى Drive
In Drive¦في Drive
"""

val DictT208Pl = """
Als Startsender festlegen¦Ustaw jako kanał startowy
Startsender entfernen¦Usuń kanał startowy
Startsender: {0}¦Kanał startowy: {0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦Uruchamia się zawsze przy starcie, nawet jeśli ostatnio oglądałeś coś innego.
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦Stały kanał startowy wybierasz klawiszem menu (lub przytrzymując OK) na kanale: „Ustaw jako kanał startowy”.
Abo bis {0} (noch {1} Tage)¦Subskrypcja do {0} (pozostało dni: {1})
Abo abgelaufen¦Subskrypcja wygasła
Abo ohne Ablaufdatum¦Subskrypcja bez daty wygaśnięcia
Originalgröße¦Rozmiar oryginalny
Täglich automatisch sichern¦Codzienna automatyczna kopia zapasowa
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦Raz dziennie w tle tworzy kopię zapasową w Google Drive, tylko przez Wi-Fi lub LAN, nie przez dane mobilne. Z hasłem synchronizacji kopiowane są też playlisty. Hasło synchronizacji jest w tym celu zapisywane na tym urządzeniu.
Aufnahmen in Google Drive kopieren¦Kopiuj nagrania do Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦Każde ukończone nagranie jest dodatkowo wysyłane do Twojego folderu Google Drive „IPVIO Stream Sync”, tylko przez Wi-Fi lub LAN. Nagranie zostaje na urządzeniu; nigdy nie jest usuwane automatycznie. Nagrania są duże i zajmują miejsce w Twoim Drive.
In Drive kopieren¦Kopiuj do Drive
In Drive¦W Drive
"""

val DictT208Zh = """
Als Startsender festlegen¦设为启动频道
Startsender entfernen¦移除启动频道
Startsender: {0}¦启动频道：{0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦启动时总会播放它，即使你上次看的是别的内容。
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦在某个频道上按菜单键（或长按 OK）即可选择固定的启动频道：“设为启动频道”。
Abo bis {0} (noch {1} Tage)¦订阅有效期至 {0}（还剩 {1} 天）
Abo abgelaufen¦订阅已过期
Abo ohne Ablaufdatum¦订阅无到期日期
Originalgröße¦原始大小
Täglich automatisch sichern¦每天自动备份
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦每天在后台将备份保存到 Google Drive 一次，仅限 Wi-Fi 或局域网，不使用移动数据。设置了同步密码时，播放列表也会一并备份。为此，同步密码会保存在本设备上。
Aufnahmen in Google Drive kopieren¦将录制内容复制到 Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦每个录制完成的节目还会上传到你的 Google Drive 文件夹“IPVIO Stream Sync”，仅限 Wi-Fi 或局域网。录制内容会保留在设备上，绝不会被自动删除。录制文件较大，会占用你的 Drive 空间。
In Drive kopieren¦复制到 Drive
In Drive¦已在 Drive
"""

val DictT208Pt = """
Als Startsender festlegen¦Definir como canal de início
Startsender entfernen¦Remover canal de início
Startsender: {0}¦Canal de início: {0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦Toca sempre ao iniciar, mesmo que tenhas visto outra coisa por último.
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦Escolhes um canal de início fixo com a tecla de menu (ou mantendo OK premido) num canal: «Definir como canal de início».
Abo bis {0} (noch {1} Tage)¦Subscrição até {0} (faltam {1} dias)
Abo abgelaufen¦Subscrição expirada
Abo ohne Ablaufdatum¦Subscrição sem data de validade
Originalgröße¦Tamanho original
Täglich automatisch sichern¦Cópia de segurança automática diária
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦Faz uma cópia de segurança no Google Drive uma vez por dia em segundo plano, apenas por Wi-Fi ou LAN, não por dados móveis. Com uma palavra-passe de sincronização, as playlists também são guardadas. A palavra-passe de sincronização é guardada neste dispositivo para isso.
Aufnahmen in Google Drive kopieren¦Copiar gravações para o Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦Cada gravação terminada é também enviada para a tua pasta do Google Drive «IPVIO Stream Sync», apenas por Wi-Fi ou LAN. A gravação fica no dispositivo; nunca é apagada automaticamente. As gravações são grandes e ocupam espaço no teu Drive.
In Drive kopieren¦Copiar para o Drive
In Drive¦No Drive
"""

val DictT208He = """
Als Startsender festlegen¦הגדר כערוץ פתיחה
Startsender entfernen¦הסר ערוץ פתיחה
Startsender: {0}¦ערוץ פתיחה: {0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦הוא תמיד מתנגן בהפעלה, גם אם צפית בדבר אחר לאחרונה.
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦ערוץ פתיחה קבוע בוחרים עם מקש התפריט (או לחיצה ארוכה על OK) על ערוץ: ״הגדר כערוץ פתיחה״.
Abo bis {0} (noch {1} Tage)¦המנוי בתוקף עד {0} (נותרו {1} ימים)
Abo abgelaufen¦המנוי פג
Abo ohne Ablaufdatum¦מנוי ללא תאריך תפוגה
Originalgröße¦גודל מקורי
Täglich automatisch sichern¦גיבוי אוטומטי יומי
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦מגבה ל-Google Drive פעם ביום ברקע, רק ב-Wi-Fi או ברשת מקומית ולא בנתונים ניידים. עם סיסמת סנכרון מגובות גם רשימות ההשמעה. סיסמת הסנכרון נשמרת לשם כך במכשיר זה.
Aufnahmen in Google Drive kopieren¦העתק הקלטות ל-Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦כל הקלטה שהסתיימה מועלית בנוסף לתיקיית Google Drive שלך ״IPVIO Stream Sync״, רק ב-Wi-Fi או ברשת מקומית. ההקלטה נשארת במכשיר ולעולם לא נמחקת אוטומטית. הקלטות גדולות ותופסות מקום ב-Drive שלך.
In Drive kopieren¦העתק ל-Drive
In Drive¦ב-Drive
"""
