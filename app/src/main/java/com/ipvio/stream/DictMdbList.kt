package com.ipvio.stream

// T-211 (MDBList): key row (phase A) and lists (phase B) on the API keys page (Settings > API keys).
// Format: key¦English¦Turkish¦Bosnian¦Croatian¦Serbian¦Spanish¦French¦Italian. Dutch, Arabic, Polish, Chinese, Portuguese,
// Hebrew and Ukrainian: own columns below. Drafted by the assistant, not reviewed by native speakers.
val DictMdbList = """
MDBList (weitere Wertungen)¦MDBList (more ratings)¦MDBList (daha fazla puan)¦MDBList (više ocjena)¦MDBList (više ocjena)¦MDBList (više ocena)¦MDBList (más valoraciones)¦MDBList (plus de notes)¦MDBList (altre valutazioni)
MDBList API-Schlüssel¦MDBList API key¦MDBList API anahtarı¦MDBList API ključ¦MDBList API ključ¦MDBList API ključ¦Clave API de MDBList¦Clé API MDBList¦Chiave API MDBList
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦Free at mdblist.com: sign in, then create a key under Preferences > API. The detail page then also shows ratings from Metacritic, Letterboxd and Trakt. The key is stored encrypted on this device only and is not included in backups.¦mdblist.com adresinde ücretsiz: giriş yap, ardından Tercihler > API altında bir anahtar oluştur. Ayrıntı sayfası bunun ardından Metacritic, Letterboxd ve Trakt puanlarını da gösterir. Anahtar yalnızca bu cihazda şifreli olarak saklanır ve yedeğe dahil edilmez.¦Besplatno na mdblist.com: prijavi se, zatim pod Postavke > API napravi ključ. Stranica s detaljima tada prikazuje i ocjene s Metacritica, Letterboxda i Trakta. Ključ se čuva šifrovan samo na ovom uređaju i ne ulazi u sigurnosnu kopiju.¦Besplatno na mdblist.com: prijavi se, zatim pod Postavke > API izradi ključ. Stranica s detaljima tada prikazuje i ocjene s Metacritica, Letterboxda i Trakta. Ključ se sprema šifriran samo na ovom uređaju i ne ulazi u sigurnosnu kopiju.¦Besplatno na mdblist.com: prijavi se, zatim pod Podešavanja > API napravi ključ. Stranica sa detaljima tada prikazuje i ocene sa Metacritica, Letterboxda i Trakta. Ključ se čuva šifrovan samo na ovom uređaju i ne ulazi u rezervnu kopiju.¦Gratis en mdblist.com: inicia sesión y crea una clave en Preferencias > API. La página de detalles mostrará también valoraciones de Metacritic, Letterboxd y Trakt. La clave se guarda cifrada solo en este dispositivo y no se incluye en las copias de seguridad.¦Gratuit sur mdblist.com : connecte-toi, puis crée une clé sous Préférences > API. La page de détails affiche alors aussi les notes de Metacritic, Letterboxd et Trakt. La clé est enregistrée chiffrée uniquement sur cet appareil et n'est pas incluse dans les sauvegardes.¦Gratis su mdblist.com: accedi, poi crea una chiave in Preferenze > API. La pagina dei dettagli mostrerà anche le valutazioni di Metacritic, Letterboxd e Trakt. La chiave viene salvata cifrata solo su questo dispositivo e non è inclusa nei backup.
Ein MDBList-Schlüssel ist gespeichert.¦An MDBList key is saved.¦Bir MDBList anahtarı kayıtlı.¦MDBList ključ je sačuvan.¦MDBList ključ je spremljen.¦MDBList ključ je sačuvan.¦Hay una clave de MDBList guardada.¦Une clé MDBList est enregistrée.¦È salvata una chiave MDBList.
MDBList-Schlüssel speichern¦Save MDBList key¦MDBList anahtarını kaydet¦Sačuvaj MDBList ključ¦Spremi MDBList ključ¦Sačuvaj MDBList ključ¦Guardar clave de MDBList¦Enregistrer la clé MDBList¦Salva chiave MDBList
MDBList-Schlüssel entfernen¦Remove MDBList key¦MDBList anahtarını kaldır¦Ukloni MDBList ključ¦Ukloni MDBList ključ¦Ukloni MDBList ključ¦Quitar clave de MDBList¦Supprimer la clé MDBList¦Rimuovi chiave MDBList
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦This device cannot store the key securely. It was not saved.¦Bu cihaz anahtarı güvenli şekilde saklayamıyor. Anahtar kaydedilmedi.¦Ovaj uređaj ne može sigurno sačuvati ključ. Ključ nije sačuvan.¦Ovaj uređaj ne može sigurno spremiti ključ. Ključ nije spremljen.¦Ovaj uređaj ne može bezbedno da sačuva ključ. Ključ nije sačuvan.¦Este dispositivo no puede guardar la clave de forma segura. No se ha guardado.¦Cet appareil ne peut pas enregistrer la clé de façon sécurisée. Elle n'a pas été enregistrée.¦Questo dispositivo non può salvare la chiave in modo sicuro. Non è stata salvata.
MDBList-Listen¦MDBList lists¦MDBList listeleri¦MDBList liste¦MDBList popisi¦MDBList liste¦Listas de MDBList¦Listes MDBList¦Liste MDBList
Listenadresse oder Listen-ID¦List address or list ID¦Liste adresi veya liste kimliği¦Adresa liste ili ID liste¦Adresa popisa ili ID popisa¦Adresa liste ili ID liste¦Dirección o ID de la lista¦Adresse ou ID de la liste¦Indirizzo o ID della lista
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦Address of a public list on mdblist.com (e.g. mdblist.com/lists/name/list) or its number. Each list appears in Movies and Series as a category “MDBList · Name” with the titles that are in your playlist. Up to 10 lists, refreshed once a day.¦mdblist.com'daki herkese açık bir listenin adresi (ör. mdblist.com/lists/ad/liste) veya numarası. Her liste Filmler ve Diziler altında, oynatma listende bulunan başlıklarla “MDBList · Ad” kategorisi olarak görünür. En fazla 10 liste, günde bir kez güncellenir.¦Adresa javne liste na mdblist.com (npr. mdblist.com/lists/ime/lista) ili njen broj. Svaka lista se pojavljuje u Filmovima i Serijama kao kategorija „MDBList · Ime“ s naslovima koji su u tvojoj listi. Do 10 lista, osvježavanje jednom dnevno.¦Adresa javnog popisa na mdblist.com (npr. mdblist.com/lists/ime/popis) ili njegov broj. Svaki popis pojavljuje se u Filmovima i Serijama kao kategorija „MDBList · Ime“ s naslovima koji su u tvojem popisu za reprodukciju. Do 10 popisa, osvježavanje jednom dnevno.¦Adresa javne liste na mdblist.com (npr. mdblist.com/lists/ime/lista) ili njen broj. Svaka lista se pojavljuje u Filmovima i Serijama kao kategorija „MDBList · Ime“ sa naslovima koji su u tvojoj listi. Do 10 lista, osvežavanje jednom dnevno.¦Dirección de una lista pública de mdblist.com (p. ej. mdblist.com/lists/nombre/lista) o su número. Cada lista aparece en Películas y Series como categoría «MDBList · Nombre» con los títulos que están en tu lista de reproducción. Hasta 10 listas, se actualizan una vez al día.¦Adresse d'une liste publique de mdblist.com (p. ex. mdblist.com/lists/nom/liste) ou son numéro. Chaque liste apparaît dans Films et Séries comme catégorie « MDBList · Nom » avec les titres présents dans ta playlist. Jusqu'à 10 listes, mises à jour une fois par jour.¦Indirizzo di una lista pubblica su mdblist.com (es. mdblist.com/lists/nome/lista) o il suo numero. Ogni lista compare in Film e Serie come categoria «MDBList · Nome» con i titoli presenti nella tua playlist. Fino a 10 liste, aggiornate una volta al giorno.
Liste entfernen¦Remove list¦Listeyi kaldır¦Ukloni listu¦Ukloni popis¦Ukloni listu¦Quitar lista¦Supprimer la liste¦Rimuovi lista
Liste hinzufügen¦Add list¦Liste ekle¦Dodaj listu¦Dodaj popis¦Dodaj listu¦Añadir lista¦Ajouter une liste¦Aggiungi lista
Listen jetzt aktualisieren¦Refresh lists now¦Listeleri şimdi güncelle¦Osvježi liste sada¦Osvježi popise sada¦Osveži liste sada¦Actualizar listas ahora¦Mettre à jour les listes¦Aggiorna le liste ora
Liste hinzugefügt¦List added¦Liste eklendi¦Lista dodana¦Popis dodan¦Lista dodata¦Lista añadida¦Liste ajoutée¦Lista aggiunta
Listen aktualisiert¦Lists updated¦Listeler güncellendi¦Liste osvježene¦Popisi osvježeni¦Liste osvežene¦Listas actualizadas¦Listes mises à jour¦Liste aggiornate
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦MDBList cannot be reached right now. Try again later.¦MDBList şu anda erişilemiyor. Daha sonra tekrar dene.¦MDBList trenutno nije dostupan. Pokušaj kasnije.¦MDBList trenutačno nije dostupan. Pokušaj kasnije.¦MDBList trenutno nije dostupan. Pokušaj kasnije.¦MDBList no está disponible ahora. Inténtalo más tarde.¦MDBList est injoignable pour le moment. Réessaie plus tard.¦MDBList non è raggiungibile al momento. Riprova più tardi.
Diese Adresse ist keine MDBList-Liste.¦This is not an MDBList list address.¦Bu bir MDBList liste adresi değil.¦Ovo nije adresa MDBList liste.¦Ovo nije adresa MDBList popisa.¦Ovo nije adresa MDBList liste.¦Esta no es la dirección de una lista de MDBList.¦Ce n'est pas l'adresse d'une liste MDBList.¦Questo non è l'indirizzo di una lista MDBList.
Diese Liste ist schon hinzugefügt.¦This list has already been added.¦Bu liste zaten eklendi.¦Ova lista je već dodana.¦Ovaj popis je već dodan.¦Ova lista je već dodata.¦Esta lista ya está añadida.¦Cette liste est déjà ajoutée.¦Questa lista è già stata aggiunta.
Höchstens 10 Listen.¦At most 10 lists.¦En fazla 10 liste.¦Najviše 10 lista.¦Najviše 10 popisa.¦Najviše 10 lista.¦Como máximo 10 listas.¦10 listes au maximum.¦Al massimo 10 liste.
Die Liste wurde nicht gefunden.¦The list was not found.¦Liste bulunamadı.¦Lista nije pronađena.¦Popis nije pronađen.¦Lista nije pronađena.¦No se ha encontrado la lista.¦La liste est introuvable.¦Lista non trovata.
"""

val DictMdbListNl = """
MDBList (weitere Wertungen)¦MDBList (meer beoordelingen)
MDBList API-Schlüssel¦MDBList API-sleutel
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦Gratis op mdblist.com: meld je aan en maak een sleutel aan onder Voorkeuren > API. De detailpagina toont dan ook beoordelingen van Metacritic, Letterboxd en Trakt. De sleutel wordt versleuteld alleen op dit apparaat opgeslagen en zit niet in back-ups.
Ein MDBList-Schlüssel ist gespeichert.¦Er is een MDBList-sleutel opgeslagen.
MDBList-Schlüssel speichern¦MDBList-sleutel opslaan
MDBList-Schlüssel entfernen¦MDBList-sleutel verwijderen
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦Dit apparaat kan de sleutel niet veilig opslaan. Hij is niet opgeslagen.
MDBList-Listen¦MDBList-lijsten
Listenadresse oder Listen-ID¦Lijstadres of lijst-ID
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦Adres van een openbare lijst op mdblist.com (bijv. mdblist.com/lists/naam/lijst) of het nummer ervan. Elke lijst verschijnt onder Films en Series als categorie ‘MDBList · Naam’ met de titels die in je playlist staan. Maximaal 10 lijsten, één keer per dag bijgewerkt.
Liste entfernen¦Lijst verwijderen
Liste hinzufügen¦Lijst toevoegen
Listen jetzt aktualisieren¦Lijsten nu bijwerken
Liste hinzugefügt¦Lijst toegevoegd
Listen aktualisiert¦Lijsten bijgewerkt
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦MDBList is nu niet bereikbaar. Probeer het later opnieuw.
Diese Adresse ist keine MDBList-Liste.¦Dit is geen adres van een MDBList-lijst.
Diese Liste ist schon hinzugefügt.¦Deze lijst is al toegevoegd.
Höchstens 10 Listen.¦Maximaal 10 lijsten.
Die Liste wurde nicht gefunden.¦De lijst is niet gevonden.
"""

val DictMdbListAr = """
MDBList (weitere Wertungen)¦MDBList (تقييمات إضافية)
MDBList API-Schlüssel¦مفتاح API لـ MDBList
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦مجانًا على mdblist.com: سجّل الدخول ثم أنشئ مفتاحًا من التفضيلات > API. ستعرض صفحة التفاصيل عندها أيضًا تقييمات Metacritic وLetterboxd وTrakt. يُحفظ المفتاح مشفّرًا على هذا الجهاز فقط ولا يُضمَّن في النسخ الاحتياطية.
Ein MDBList-Schlüssel ist gespeichert.¦تم حفظ مفتاح MDBList.
MDBList-Schlüssel speichern¦حفظ مفتاح MDBList
MDBList-Schlüssel entfernen¦إزالة مفتاح MDBList
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦لا يستطيع هذا الجهاز حفظ المفتاح بأمان. لم يتم حفظه.
MDBList-Listen¦قوائم MDBList
Listenadresse oder Listen-ID¦عنوان القائمة أو معرّفها
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦عنوان قائمة عامة على mdblist.com (مثل mdblist.com/lists/name/list) أو رقمها. تظهر كل قائمة في الأفلام والمسلسلات كفئة «MDBList · الاسم» مع العناوين الموجودة في قائمة التشغيل لديك. حتى 10 قوائم، تُحدَّث مرة يوميًا.
Liste entfernen¦إزالة القائمة
Liste hinzufügen¦إضافة قائمة
Listen jetzt aktualisieren¦تحديث القوائم الآن
Liste hinzugefügt¦تمت إضافة القائمة
Listen aktualisiert¦تم تحديث القوائم
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦لا يمكن الوصول إلى MDBList حاليًا. حاول لاحقًا.
Diese Adresse ist keine MDBList-Liste.¦هذا ليس عنوان قائمة MDBList.
Diese Liste ist schon hinzugefügt.¦هذه القائمة مضافة بالفعل.
Höchstens 10 Listen.¦10 قوائم كحد أقصى.
Die Liste wurde nicht gefunden.¦لم يتم العثور على القائمة.
"""

val DictMdbListPl = """
MDBList (weitere Wertungen)¦MDBList (więcej ocen)
MDBList API-Schlüssel¦Klucz API MDBList
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦Za darmo na mdblist.com: zaloguj się, a następnie utwórz klucz w Preferencje > API. Strona szczegółów pokaże wtedy także oceny z Metacritic, Letterboxd i Trakt. Klucz jest zapisywany w postaci zaszyfrowanej tylko na tym urządzeniu i nie trafia do kopii zapasowej.
Ein MDBList-Schlüssel ist gespeichert.¦Klucz MDBList jest zapisany.
MDBList-Schlüssel speichern¦Zapisz klucz MDBList
MDBList-Schlüssel entfernen¦Usuń klucz MDBList
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦To urządzenie nie może bezpiecznie zapisać klucza. Klucz nie został zapisany.
MDBList-Listen¦Listy MDBList
Listenadresse oder Listen-ID¦Adres listy lub ID listy
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦Adres publicznej listy z mdblist.com (np. mdblist.com/lists/nazwa/lista) lub jej numer. Każda lista pojawia się w Filmach i Serialach jako kategoria „MDBList · Nazwa” z tytułami, które są na twojej playliście. Do 10 list, odświeżanie raz dziennie.
Liste entfernen¦Usuń listę
Liste hinzufügen¦Dodaj listę
Listen jetzt aktualisieren¦Odśwież listy teraz
Liste hinzugefügt¦Lista dodana
Listen aktualisiert¦Listy odświeżone
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦MDBList jest teraz niedostępny. Spróbuj później.
Diese Adresse ist keine MDBList-Liste.¦To nie jest adres listy MDBList.
Diese Liste ist schon hinzugefügt.¦Ta lista jest już dodana.
Höchstens 10 Listen.¦Najwyżej 10 list.
Die Liste wurde nicht gefunden.¦Nie znaleziono listy.
"""

val DictMdbListZh = """
MDBList (weitere Wertungen)¦MDBList（更多评分）
MDBList API-Schlüssel¦MDBList API 密钥
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦在 mdblist.com 免费获取：登录后在“偏好设置 > API”中创建密钥。详情页随后还会显示 Metacritic、Letterboxd 和 Trakt 的评分。密钥仅加密保存在本设备上，不会包含在备份中。
Ein MDBList-Schlüssel ist gespeichert.¦已保存 MDBList 密钥。
MDBList-Schlüssel speichern¦保存 MDBList 密钥
MDBList-Schlüssel entfernen¦移除 MDBList 密钥
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦此设备无法安全保存密钥，密钥未保存。
MDBList-Listen¦MDBList 列表
Listenadresse oder Listen-ID¦列表地址或列表 ID
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦mdblist.com 上公开列表的地址（例如 mdblist.com/lists/name/list）或其编号。每个列表会在“电影”和“剧集”中显示为“MDBList · 名称”分类，包含你播放列表中已有的影片。最多 10 个列表，每天更新一次。
Liste entfernen¦移除列表
Liste hinzufügen¦添加列表
Listen jetzt aktualisieren¦立即更新列表
Liste hinzugefügt¦已添加列表
Listen aktualisiert¦列表已更新
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦目前无法连接 MDBList，请稍后再试。
Diese Adresse ist keine MDBList-Liste.¦这不是 MDBList 列表地址。
Diese Liste ist schon hinzugefügt.¦此列表已添加。
Höchstens 10 Listen.¦最多 10 个列表。
Die Liste wurde nicht gefunden.¦未找到该列表。
"""

val DictMdbListPt = """
MDBList (weitere Wertungen)¦MDBList (mais avaliações)
MDBList API-Schlüssel¦Chave de API do MDBList
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦Grátis em mdblist.com: inicia sessão e cria uma chave em Preferências > API. A página de detalhes passa a mostrar também avaliações do Metacritic, Letterboxd e Trakt. A chave é guardada encriptada apenas neste dispositivo e não entra nas cópias de segurança.
Ein MDBList-Schlüssel ist gespeichert.¦Está guardada uma chave do MDBList.
MDBList-Schlüssel speichern¦Guardar chave do MDBList
MDBList-Schlüssel entfernen¦Remover chave do MDBList
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦Este dispositivo não consegue guardar a chave de forma segura. A chave não foi guardada.
MDBList-Listen¦Listas do MDBList
Listenadresse oder Listen-ID¦Endereço ou ID da lista
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦Endereço de uma lista pública do mdblist.com (p. ex. mdblist.com/lists/nome/lista) ou o seu número. Cada lista aparece em Filmes e Séries como categoria «MDBList · Nome» com os títulos que estão na tua playlist. Até 10 listas, atualizadas uma vez por dia.
Liste entfernen¦Remover lista
Liste hinzufügen¦Adicionar lista
Listen jetzt aktualisieren¦Atualizar listas agora
Liste hinzugefügt¦Lista adicionada
Listen aktualisiert¦Listas atualizadas
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦O MDBList não está acessível agora. Tenta mais tarde.
Diese Adresse ist keine MDBList-Liste.¦Este não é o endereço de uma lista do MDBList.
Diese Liste ist schon hinzugefügt.¦Esta lista já foi adicionada.
Höchstens 10 Listen.¦No máximo 10 listas.
Die Liste wurde nicht gefunden.¦A lista não foi encontrada.
"""

val DictMdbListHe = """
MDBList (weitere Wertungen)¦MDBList (דירוגים נוספים)
MDBList API-Schlüssel¦מפתח API של MDBList
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦בחינם ב-mdblist.com: יש להתחבר ואז ליצור מפתח תחת העדפות > API. דף הפרטים יציג אז גם דירוגים מ-Metacritic, Letterboxd ו-Trakt. המפתח נשמר מוצפן במכשיר זה בלבד ואינו נכלל בגיבויים.
Ein MDBList-Schlüssel ist gespeichert.¦מפתח MDBList שמור.
MDBList-Schlüssel speichern¦שמירת מפתח MDBList
MDBList-Schlüssel entfernen¦הסרת מפתח MDBList
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦המכשיר הזה לא יכול לשמור את המפתח בצורה מאובטחת. המפתח לא נשמר.
MDBList-Listen¦רשימות MDBList
Listenadresse oder Listen-ID¦כתובת הרשימה או מזהה הרשימה
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦כתובת של רשימה ציבורית ב-mdblist.com (למשל mdblist.com/lists/name/list) או המספר שלה. כל רשימה מופיעה בסרטים ובסדרות כקטגוריה ‏„MDBList · שם“ עם הכותרים שנמצאים ברשימת ההשמעה שלך. עד 10 רשימות, עדכון פעם ביום.
Liste entfernen¦הסרת רשימה
Liste hinzufügen¦הוספת רשימה
Listen jetzt aktualisieren¦עדכון הרשימות עכשיו
Liste hinzugefügt¦הרשימה נוספה
Listen aktualisiert¦הרשימות עודכנו
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦אין כרגע גישה ל-MDBList. נסו שוב מאוחר יותר.
Diese Adresse ist keine MDBList-Liste.¦זו לא כתובת של רשימת MDBList.
Diese Liste ist schon hinzugefügt.¦הרשימה הזו כבר נוספה.
Höchstens 10 Listen.¦עד 10 רשימות.
Die Liste wurde nicht gefunden.¦הרשימה לא נמצאה.
"""

val DictMdbListUk = """
MDBList (weitere Wertungen)¦MDBList (більше оцінок)
MDBList API-Schlüssel¦API-ключ MDBList
Kostenlos unter mdblist.com: anmelden, dann unter Einstellungen > API einen Schlüssel erzeugen. Die Detailseite zeigt damit zusätzlich Wertungen von Metacritic, Letterboxd und Trakt. Der Schlüssel wird verschlüsselt nur auf diesem Gerät gespeichert und nicht gesichert.¦Безкоштовно на mdblist.com: увійдіть, потім створіть ключ у розділі Налаштування > API. Тоді сторінка з подробицями також показуватиме оцінки Metacritic, Letterboxd і Trakt. Ключ зберігається в зашифрованому вигляді лише на цьому пристрої й не потрапляє до резервних копій.
Ein MDBList-Schlüssel ist gespeichert.¦Ключ MDBList збережено.
MDBList-Schlüssel speichern¦Зберегти ключ MDBList
MDBList-Schlüssel entfernen¦Видалити ключ MDBList
Dieses Gerät kann den Schlüssel nicht sicher speichern. Er wurde nicht gespeichert.¦Цей пристрій не може безпечно зберегти ключ. Ключ не збережено.
MDBList-Listen¦Списки MDBList
Listenadresse oder Listen-ID¦Адреса або ID списку
Adresse einer öffentlichen Liste von mdblist.com (z. B. mdblist.com/lists/name/liste) oder ihre Nummer. Jede Liste erscheint unter Filme und Serien als Kategorie „MDBList · Name“ mit den Titeln, die in deiner Playlist sind. Bis zu 10 Listen, Aktualisierung einmal am Tag.¦Адреса публічного списку на mdblist.com (напр. mdblist.com/lists/name/list) або його номер. Кожен список з’являється у Фільмах і Серіалах як категорія «MDBList · Назва» з тими назвами, що є у вашому плейлисті. До 10 списків, оновлення раз на день.
Liste entfernen¦Видалити список
Liste hinzufügen¦Додати список
Listen jetzt aktualisieren¦Оновити списки зараз
Liste hinzugefügt¦Список додано
Listen aktualisiert¦Списки оновлено
MDBList ist gerade nicht erreichbar. Später erneut versuchen.¦MDBList зараз недоступний. Спробуйте пізніше.
Diese Adresse ist keine MDBList-Liste.¦Це не адреса списку MDBList.
Diese Liste ist schon hinzugefügt.¦Цей список уже додано.
Höchstens 10 Listen.¦Не більше 10 списків.
Die Liste wurde nicht gefunden.¦Список не знайдено.
"""
