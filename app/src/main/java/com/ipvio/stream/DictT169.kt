package com.ipvio.stream

// T-169 (issue #226): texts of the login file setting in the playlist edit window. Format as in DictUi: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it.
// Written by the assistant; not yet checked by native speakers (queue D3 / maintainer review).

/** Registers the rows of T-169 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT169Texts() {
    I18nCore.load(DictT169)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT169Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT169Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT169Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT169Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT169Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT169He)
}

val DictT169 = """
Zugangsdaten-Adresse (JSON, optional)¦Login file address (JSON, optional)¦Giriş bilgileri adresi (JSON, isteğe bağlı)¦Adresa datoteke s pristupnim podacima (JSON, opcionalno)¦Adresa datoteke s pristupnim podacima (JSON, neobavezno)¦Adresa datoteke sa pristupnim podacima (JSON, opciono)¦Dirección del archivo de acceso (JSON, opcional)¦Adresse du fichier d'identifiants (JSON, facultatif)¦Indirizzo del file delle credenziali (JSON, facoltativo)
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦The app reads server, username and password from this file at start and at every refresh. It is read over https:// only; in the home network http:// works too, if you allow it below.¦Uygulama sunucu, kullanıcı adı ve parolayı başlangıçta ve her yenilemede bu dosyadan okur. Yalnızca https:// ile okunur; ev ağında, aşağıdan izin verirseniz http:// de çalışır.¦Aplikacija čita server, korisničko ime i lozinku iz ove datoteke pri pokretanju i svakom osvježavanju. Čita se samo preko https://; u kućnoj mreži radi i http:// ako to dolje dozvolite.¦Aplikacija čita poslužitelj, korisničko ime i lozinku iz ove datoteke pri pokretanju i pri svakom osvježavanju. Čita se samo preko https://; u kućnoj mreži radi i http:// ako to dolje dopustite.¦Aplikacija čita server, korisničko ime i lozinku iz ove datoteke pri pokretanju i pri svakom osvežavanju. Čita se samo preko https://; u kućnoj mreži radi i http:// ako to dole dozvolite.¦La app lee el servidor, el usuario y la contraseña de este archivo al iniciar y en cada actualización. Solo se lee por https://; en la red doméstica también funciona http:// si lo permites abajo.¦L'app lit le serveur, le nom d'utilisateur et le mot de passe dans ce fichier au démarrage et à chaque actualisation. Il n'est lu qu'en https://; sur le réseau local, http:// fonctionne aussi si vous l'autorisez ci-dessous.¦L'app legge server, nome utente e password da questo file all'avvio e a ogni aggiornamento. Viene letto solo tramite https://; nella rete domestica funziona anche http:// se lo consenti qui sotto.
Unverschlüsselt im Heimnetz erlauben¦Allow unencrypted in the home network¦Ev ağında şifrelenmemiş bağlantıya izin ver¦Dozvoli nešifriranu vezu u kućnoj mreži¦Dopusti nešifriranu vezu u kućnoj mreži¦Dozvoli nešifrovanu vezu u kućnoj mreži¦Permitir conexión sin cifrar en la red doméstica¦Autoriser la connexion non chiffrée sur le réseau local¦Consenti connessione non cifrata nella rete domestica
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦The address must start with https://. http:// works only in the home network and with your permission.¦Adres https:// ile başlamalıdır. http:// yalnızca ev ağında ve izninizle çalışır.¦Adresa mora počinjati sa https://. http:// radi samo u kućnoj mreži i uz vašu dozvolu.¦Adresa mora počinjati s https://. http:// radi samo u kućnoj mreži i uz vaše dopuštenje.¦Adresa mora počinjati sa https://. http:// radi samo u kućnoj mreži i uz vašu dozvolu.¦La dirección debe empezar por https://. http:// solo funciona en la red doméstica y con tu permiso.¦L'adresse doit commencer par https://. http:// ne fonctionne que sur le réseau local et avec votre autorisation.¦L'indirizzo deve iniziare con https://. http:// funziona solo nella rete domestica e con il tuo permesso.
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦The login file could not be read. The playlist stays unchanged.¦Giriş dosyası okunamadı. Playlist değişmeden kalır.¦Datoteka s pristupnim podacima nije mogla biti pročitana. Playlista ostaje nepromijenjena.¦Datoteka s pristupnim podacima nije se mogla pročitati. Playlista ostaje nepromijenjena.¦Datoteka sa pristupnim podacima nije mogla da se pročita. Plejlista ostaje nepromenjena.¦No se pudo leer el archivo de acceso. La lista queda sin cambios.¦Le fichier d'identifiants n'a pas pu être lu. La playlist reste inchangée.¦Impossibile leggere il file delle credenziali. La playlist resta invariata.
"""

val DictT169Nl = """
Zugangsdaten-Adresse (JSON, optional)¦Adres van het inlogbestand (JSON, optioneel)
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦De app leest server, gebruikersnaam en wachtwoord uit dit bestand bij het starten en bij elke vernieuwing. Het wordt alleen via https:// gelezen; in het thuisnetwerk werkt ook http:// als je dat hieronder toestaat.
Unverschlüsselt im Heimnetz erlauben¦Onversleuteld toestaan in het thuisnetwerk
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦Het adres moet met https:// beginnen. http:// werkt alleen in het thuisnetwerk en met jouw toestemming.
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦Het inlogbestand kon niet worden gelezen. De playlist blijft ongewijzigd.
"""

val DictT169Ar = """
Zugangsdaten-Adresse (JSON, optional)¦عنوان ملف بيانات الدخول (JSON، اختياري)
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦يقرأ التطبيق الخادم واسم المستخدم وكلمة المرور من هذا الملف عند التشغيل وعند كل تحديث. يُقرأ عبر https:// فقط؛ وفي الشبكة المنزلية يعمل http:// أيضًا إذا سمحت بذلك أدناه.
Unverschlüsselt im Heimnetz erlauben¦السماح بالاتصال غير المشفّر في الشبكة المنزلية
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦يجب أن يبدأ العنوان بـ https://. يعمل http:// فقط في الشبكة المنزلية وبإذنك.
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦تعذّرت قراءة ملف بيانات الدخول. تبقى قائمة التشغيل دون تغيير.
"""

val DictT169Pl = """
Zugangsdaten-Adresse (JSON, optional)¦Adres pliku z danymi logowania (JSON, opcjonalnie)
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦Aplikacja odczytuje serwer, nazwę użytkownika i hasło z tego pliku przy uruchomieniu i przy każdym odświeżeniu. Plik jest odczytywany tylko przez https://; w sieci domowej działa też http://, jeśli zezwolisz na to poniżej.
Unverschlüsselt im Heimnetz erlauben¦Zezwól na połączenie bez szyfrowania w sieci domowej
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦Adres musi zaczynać się od https://. http:// działa tylko w sieci domowej i za Twoją zgodą.
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦Nie udało się odczytać pliku z danymi logowania. Playlista pozostaje bez zmian.
"""

val DictT169Zh = """
Zugangsdaten-Adresse (JSON, optional)¦登录信息文件地址（JSON，可选）
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦应用会在启动和每次刷新时从此文件读取服务器、用户名和密码。仅通过 https:// 读取；在家庭网络中，如果你在下方允许，也可使用 http://。
Unverschlüsselt im Heimnetz erlauben¦允许在家庭网络中使用未加密连接
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦地址必须以 https:// 开头。http:// 仅在家庭网络中且经你允许后可用。
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦无法读取登录信息文件。播放列表保持不变。
"""

val DictT169Pt = """
Zugangsdaten-Adresse (JSON, optional)¦Endereço do ficheiro de acesso (JSON, opcional)
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦A app lê o servidor, o utilizador e a palavra-passe deste ficheiro ao iniciar e em cada atualização. Só é lido por https://; na rede doméstica também funciona http:// se o permitir abaixo.
Unverschlüsselt im Heimnetz erlauben¦Permitir ligação não cifrada na rede doméstica
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦O endereço tem de começar por https://. http:// só funciona na rede doméstica e com a sua permissão.
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦Não foi possível ler o ficheiro de acesso. A lista fica inalterada.
"""

val DictT169He = """
Zugangsdaten-Adresse (JSON, optional)¦כתובת קובץ פרטי ההתחברות (JSON, אופציונלי)
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦האפליקציה קוראת את השרת, שם המשתמש והסיסמה מהקובץ הזה בהפעלה ובכל רענון. הקריאה היא רק דרך https://; ברשת הביתית אפשר גם http:// אם תאפשר זאת למטה.
Unverschlüsselt im Heimnetz erlauben¦אפשר חיבור לא מוצפן ברשת הביתית
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦הכתובת חייבת להתחיל ב-https://. http:// עובד רק ברשת הביתית ובאישורך.
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦לא ניתן היה לקרוא את קובץ פרטי ההתחברות. הפלייליסט נשאר ללא שינוי.
"""
