package com.ipvio.stream

// T-493: autostart guide and the note about Google Drive. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in
// their own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers.

/** Registers the rows of T-493. Called once at app start (see Lang.kt). */
fun loadT493Texts() {
    I18nCore.load(DictT493)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT493Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT493Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT493Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT493Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT493Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT493He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT493Uk)
}

val DictT493 = """
Anleitung¦Instructions¦Yönergeler¦Upute¦Upute¦Uputstvo¦Instrucciones¦Mode d’emploi¦Istruzioni
Berechtigung selbst erteilen¦Grant the permission yourself¦İzni kendin ver¦Sam dodijeli dozvolu¦Sam dodijeli dopuštenje¦Sam dodeli dozvolu¦Conceder el permiso a mano¦Accorder l’autorisation soi-même¦Concedi l’autorizzazione a mano
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦If the page for it does not open by itself, this is how you allow autostart:¦İlgili sayfa kendiliğinden açılmıyorsa otomatik başlatmaya şöyle izin verirsin:¦Ako se stranica za to sama ne otvori, automatsko pokretanje dozvoljavaš ovako:¦Ako se stranica za to sama ne otvori, automatsko pokretanje dopuštaš ovako:¦Ako se stranica za to sama ne otvori, automatsko pokretanje dozvoljavaš ovako:¦Si la página no se abre sola, permite así el inicio automático:¦Si la page ne s’ouvre pas d’elle-même, voici comment autoriser le lancement automatique :¦Se la pagina non si apre da sola, consenti così l’avvio automatico:
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. Open the device settings.\n2. Apps > Special app access > Display over other apps\n3. Allow IPVIO Stream.¦1. Cihazın ayarlarını aç.\n2. Uygulamalar > Özel uygulama erişimi > Diğer uygulamaların üzerinde göster\n3. IPVIO Stream’e izin ver.¦1. Otvori postavke uređaja.\n2. Aplikacije > Poseban pristup aplikacija > Prikaz preko drugih aplikacija\n3. Dozvoli IPVIO Stream.¦1. Otvori postavke uređaja.\n2. Aplikacije > Poseban pristup aplikacija > Prikaz preko drugih aplikacija\n3. Dopusti IPVIO Stream.¦1. Otvori podešavanja uređaja.\n2. Aplikacije > Poseban pristup aplikacija > Prikaz preko drugih aplikacija\n3. Dozvoli IPVIO Stream.¦1. Abre los ajustes del dispositivo.\n2. Aplicaciones > Acceso especial de aplicaciones > Mostrar sobre otras aplicaciones\n3. Permite IPVIO Stream.¦1. Ouvre les paramètres de l’appareil.\n2. Applications > Accès spéciaux des applications > Superposition aux autres applis\n3. Autorise IPVIO Stream.¦1. Apri le impostazioni del dispositivo.\n2. App > Accesso speciale app > Mostra sopra altre app\n3. Consenti IPVIO Stream.
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦If there is no such entry (often on Fire TV and TV boxes), use this adb command from a computer:¦Bu seçenek yoksa (Fire TV ve TV kutularında sık görülür), bir bilgisayardan şu adb komutunu kullan:¦Ako te stavke nema (često na Fire TV i TV boxovima), iskoristi s računara ovu adb komandu:¦Ako te stavke nema (često na Fire TV i TV boxovima), upotrijebi s računala ovu adb naredbu:¦Ako te stavke nema (često na Fire TV i TV boxovima), iskoristi sa računara ovu adb komandu:¦Si no existe esa opción (frecuente en Fire TV y TV box), usa este comando adb desde un ordenador:¦Si cette entrée n’existe pas (souvent sur Fire TV et les box), utilise cette commande adb depuis un ordinateur :¦Se la voce non c’è (spesso su Fire TV e TV box), usa questo comando adb da un computer:
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦As soon as you are back, the app checks the permission by itself.¦Geri döndüğünde uygulama izni kendisi denetler.¦Čim se vratiš, aplikacija sama provjeri dozvolu.¦Čim se vratiš, aplikacija sama provjeri dopuštenje.¦Čim se vratiš, aplikacija sama proverava dozvolu.¦Al volver, la app comprueba el permiso por sí sola.¦À ton retour, l’appli vérifie elle-même l’autorisation.¦Al tuo ritorno l’app controlla da sola l’autorizzazione.
Einstellungen des Geräts öffnen¦Open device settings¦Cihaz ayarlarını aç¦Otvori postavke uređaja¦Otvori postavke uređaja¦Otvori podešavanja uređaja¦Abrir ajustes del dispositivo¦Ouvrir les paramètres de l’appareil¦Apri impostazioni del dispositivo
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦Google Drive is not set up in this build. Use "Phone (Wi-Fi)" or "File" instead.¦Google Drive bu sürümde ayarlanmamış. Bunun yerine “Telefon (Wi-Fi)” veya “Dosya” kullan.¦Google Drive nije podešen u ovoj verziji aplikacije. Umjesto toga koristi „Telefon (Wi-Fi)“ ili „Datoteka“.¦Google Drive nije postavljen u ovoj verziji aplikacije. Umjesto toga koristi „Telefon (Wi-Fi)“ ili „Datoteka“.¦Google Drive nije podešen u ovoj verziji aplikacije. Umesto toga koristi „Telefon (Wi-Fi)“ ili „Datoteka“.¦Google Drive no está configurado en esta compilación. Usa «Móvil (Wi-Fi)» o «Archivo».¦Google Drive n’est pas configuré dans cette version. Utilise « Téléphone (Wi-Fi) » ou « Fichier ».¦Google Drive non è configurato in questa versione. Usa «Telefono (Wi-Fi)» o «File».
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦Google Drive is not set up in this build. Use the transfer over Wi-Fi instead.¦Google Drive bu sürümde ayarlanmamış. Bunun yerine Wi-Fi ile aktarımı kullan.¦Google Drive nije podešen u ovoj verziji aplikacije. Umjesto toga koristi prijenos preko WLAN-a.¦Google Drive nije postavljen u ovoj verziji aplikacije. Umjesto toga koristi prijenos preko WLAN-a.¦Google Drive nije podešen u ovoj verziji aplikacije. Umesto toga koristi prenos preko WLAN-a.¦Google Drive no está configurado en esta compilación. Usa la transferencia por Wi-Fi.¦Google Drive n’est pas configuré dans cette version. Utilise le transfert par Wi-Fi.¦Google Drive non è configurato in questa versione. Usa il trasferimento via Wi-Fi.
"""

val DictT493Nl = """
Anleitung¦Uitleg
Berechtigung selbst erteilen¦Toestemming zelf geven
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦Opent de pagina hiervoor niet vanzelf, dan sta je automatisch starten zo toe:
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. Open de instellingen van het apparaat.\n2. Apps > Speciale app-toegang > Weergeven vóór andere apps\n3. Sta IPVIO Stream toe.
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦Ontbreekt die optie (vaak bij Fire TV en tv-boxen), gebruik dan vanaf een computer deze adb-opdracht:
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦Zodra je terug bent, controleert de app de toestemming zelf.
Einstellungen des Geräts öffnen¦Apparaatinstellingen openen
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦Google Drive is in deze build niet ingesteld. Gebruik in plaats daarvan "Telefoon (wifi)" of "Bestand".
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦Google Drive is in deze build niet ingesteld. Gebruik in plaats daarvan de overdracht via wifi.
"""

val DictT493Ar = """
Anleitung¦الإرشادات
Berechtigung selbst erteilen¦امنح الإذن بنفسك
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦إذا لم تُفتح الصفحة المطلوبة من تلقاء نفسها، فاسمح بالتشغيل التلقائي هكذا:
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. افتح إعدادات الجهاز.\n2. التطبيقات > أذونات الوصول الخاصة > الظهور فوق التطبيقات الأخرى\n3. اسمح لتطبيق IPVIO Stream.
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦إذا لم يوجد هذا الخيار (كثيرًا في Fire TV وأجهزة التلفاز)، فاستخدم أمر adb هذا من حاسوب:
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦عند عودتك يتحقق التطبيق من الإذن بنفسه.
Einstellungen des Geräts öffnen¦فتح إعدادات الجهاز
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦لم يتم إعداد Google Drive في هذه النسخة. استخدم «الهاتف (Wi-Fi)» أو «ملف» بدلًا من ذلك.
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦لم يتم إعداد Google Drive في هذه النسخة. استخدم النقل عبر Wi-Fi بدلًا من ذلك.
"""

val DictT493Pl = """
Anleitung¦Instrukcja
Berechtigung selbst erteilen¦Przyznaj uprawnienie samodzielnie
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦Jeśli ta strona nie otworzy się sama, zezwól na autostart tak:
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. Otwórz ustawienia urządzenia.\n2. Aplikacje > Specjalny dostęp aplikacji > Wyświetlanie nad innymi aplikacjami\n3. Zezwól IPVIO Stream.
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦Jeśli tej pozycji nie ma (częste w Fire TV i przystawkach), użyj z komputera tego polecenia adb:
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦Po powrocie aplikacja sama sprawdzi uprawnienie.
Einstellungen des Geräts öffnen¦Otwórz ustawienia urządzenia
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦Dysk Google nie jest skonfigurowany w tej wersji. Użyj zamiast niego „Telefon (Wi-Fi)” lub „Plik”.
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦Dysk Google nie jest skonfigurowany w tej wersji. Użyj zamiast niego przesyłania przez Wi-Fi.
"""

val DictT493Zh = """
Anleitung¦操作说明
Berechtigung selbst erteilen¦手动授予权限
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦如果相应页面没有自动打开，请按以下步骤允许自动启动：
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. 打开设备的设置。\n2. 应用 > 特殊应用权限 > 显示在其他应用的上层\n3. 允许 IPVIO Stream。
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦如果没有这一项（Fire TV 和电视盒子上常见），请在电脑上使用以下 adb 命令：
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦返回后，应用会自动检查权限。
Einstellungen des Geräts öffnen¦打开设备设置
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦此版本未配置 Google Drive。请改用“手机（Wi-Fi）”或“文件”。
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦此版本未配置 Google Drive。请改用 Wi-Fi 传输。
"""

val DictT493Pt = """
Anleitung¦Instruções
Berechtigung selbst erteilen¦Conceder a permissão manualmente
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦Se a página não abrir sozinha, permita o início automático assim:
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. Abra as configurações do aparelho.\n2. Apps > Acesso especial a apps > Sobrepor a outros apps\n3. Permita o IPVIO Stream.
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦Se não houver essa opção (comum no Fire TV e em TV boxes), use este comando adb em um computador:
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦Quando você voltar, o app verifica a permissão sozinho.
Einstellungen des Geräts öffnen¦Abrir configurações do aparelho
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦O Google Drive não está configurado nesta versão. Use "Celular (Wi-Fi)" ou "Arquivo".
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦O Google Drive não está configurado nesta versão. Use a transferência por Wi-Fi.
"""

val DictT493He = """
Anleitung¦הוראות
Berechtigung selbst erteilen¦מתן ההרשאה ידנית
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦אם הדף לא נפתח מעצמו, כך מאשרים הפעלה אוטומטית:
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. פותחים את הגדרות המכשיר.\n2. אפליקציות > גישה מיוחדת לאפליקציות > הצגה מעל אפליקציות אחרות\n3. מאשרים את IPVIO Stream.
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦אם האפשרות לא קיימת (נפוץ ב-Fire TV ובסטרימרים), משתמשים במחשב בפקודת ה-adb הזו:
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦כשחוזרים, האפליקציה בודקת את ההרשאה בעצמה.
Einstellungen des Geräts öffnen¦פתיחת הגדרות המכשיר
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦Google Drive לא מוגדר בגרסה זו. אפשר להשתמש ב„טלפון (Wi-Fi)” או ב„קובץ”.
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦Google Drive לא מוגדר בגרסה זו. אפשר להשתמש בהעברה דרך Wi-Fi.
"""

val DictT493Uk = """
Anleitung¦Інструкція
Berechtigung selbst erteilen¦Надайте дозвіл самостійно
Öffnet sich die Seite dafür nicht von selbst, erlaubst du den Autostart so:¦Якщо потрібна сторінка не відкривається сама, дозвольте автозапуск так:
1. Öffne die Einstellungen des Geräts.\n2. Apps > Besonderer App-Zugriff > Über anderen Apps einblenden\n3. IPVIO Stream erlauben.¦1. Відкрийте налаштування пристрою.\n2. Додатки > Спеціальний доступ > Показ поверх інших додатків\n3. Дозвольте IPVIO Stream.
Gibt es den Punkt nicht (oft bei Fire TV und TV-Boxen), geht es von einem Computer aus mit diesem adb-Befehl:¦Якщо такого пункту немає (часто на Fire TV і TV-приставках), виконайте з комп’ютера цю команду adb:
Sobald du zurück bist, prüft die App die Berechtigung selbst.¦Щойно ви повернетеся, додаток сам перевірить дозвіл.
Einstellungen des Geräts öffnen¦Відкрити налаштування пристрою
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen „Handy (WLAN)“ oder „Datei“.¦Google Drive не налаштовано в цій збірці. Скористайтеся «Телефон (Wi-Fi)» або «Файл».
Google Drive ist in diesem Build nicht eingerichtet. Nutze stattdessen die Übertragung per WLAN.¦Google Drive не налаштовано в цій збірці. Скористайтеся передаванням через Wi-Fi.
"""
