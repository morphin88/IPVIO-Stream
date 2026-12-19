package com.ipvio.stream

// T-223: translations of existing UI texts that were missing or still in German/English in some languages.
// Only the language columns are added; the German keys and the rows of the other languages are unchanged.
// Written by the assistant; not yet checked by native speakers (maintainer review).

/** Registers the language columns of T-223. Called once at app start (see Lang.kt). */
fun loadT223Texts() {
    I18nCore.loadColumn(I18nCore.CODES.indexOf("tr"), DictT223Tr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("bs"), DictT223Bs)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("hr"), DictT223Hr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("sr"), DictT223Sr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("es"), DictT223Es)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("fr"), DictT223Fr)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("it"), DictT223It)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT223Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT223Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT223Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT223Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT223Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT223He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT223Uk)
}

val DictT223Tr = """
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: favorileri, geçmişi, ayarları ve listeleri cihazlar arasında yedekle ve geri yükle (Ayarlar > Depolama)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: kanal satırlarının boyutu seçilebilir (Küçük, Normal, Büyük)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filtre: kategorilerde ara, değişiklikleri “Uygula” ile tek seferde kaydet
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦API anahtarlarını telefondan rahatça gir (sayfanın üstündeki QR kodu)
Die App startet schneller und ist kleiner¦Uygulama daha hızlı açılır ve daha küçüktür
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Her güncellemeden sonra: tüm yeniliklerin bulunduğu bu pencere
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Kategorileri işaretlemek artık takılmaya ve uygulamanın çökmesine yol açmaz
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦Filtre kapalıyken 24/7 ve yetişkin kanallar yeniden görünür
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: tür kategorileri yeniden OK tuşuna basılı tutarak gizlenebilir
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Ebeveyn kontrolü: PIN yalnızca PIN ile kaldırılabilir
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Telefonda arama: yalnızca “Kapat” kaldı, Geri tek basışta kapatır
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Ana sayfa: liste düğmesi indirme simgesi yerine “Playlist” gösterir, “Ek olarak göster” kaldırıldı
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Ana sayfa: kategori sırası ve gizli kategoriler satırlar için de geçerli
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦Altyazı araması (SubDL) dizilerde yeniden sonuç buluyor
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Görüntü biçimleri ne yaptıklarına göre adlandırılır (“Kırp”)
Viele fehlende Übersetzungen ergänzt¦Birçok eksik çeviri eklendi
Hoch/Runter blättert¦Yukarı/Aşağı kaydırır
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Telefon: yeni ayarlar üstteki dişlinin arkasında – listeler, kategorileri sırala ve gizle, ebeveyn kontrolü, dil
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Telefon: yeni “Spor” sekmesi, bugünün maçları, favori takımların ve “Listem” ile; maçları doğrudan televizyonda başlat
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Filmler ve diziler: kategorileri Yukarı/Aşağı ile taşı, menü açık kalır, yeni “Sona taşı”
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Liste değiştirmek artık daha hızlı: kayıtlı liste yeniden indirilmek yerine okunur
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Görüntü biçimi: görüntü zaten televizyonun biçimindeyse ipucu
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Playlist değiştirirken artık “Henüz kanal yok” gösterilmez
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV: Sol seçili kategoriye götürür, Sağ kanal listesini açar
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Oynatıcı: “Kırp” ve “Germe” yeniden çalışıyor
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Ayarlar: düğmelerin altındaki mesajlar hemen görünür
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦WLAN aktarımı: başlat ve durdurduktan sonra odak düğmede kalır
„Was ist neu“ erscheint auch nach einer Test-Version¦“Yenilikler” bir test sürümünden sonra da görünür
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Uygulama içi güncelleme: “İmza doğrulanamadı” artık güncellemeyi durdurmaz
Abbrechen¦İptal
Aus¦Kapalı
Kompakt¦Kompakt
Kontur¦Dış çizgi
Talk¦Talk show
Mexiko-Stadt¦Meksika Şehri
Laden¦Yükle
Fortsetzen¦Devam et
Gesehen¦İzlendi
Ausblenden¦Gizle
Fertig¦Bitti
Jetzt in Drive sichern¦Şimdi Drive'a yedekle
Rot¦Kırmızı
Blau¦Mavi
Dünn¦İnce
Dick¦Kalın
Extra dick¦Ekstra kalın
Was möchtest du sehen?¦Ne izlemek istersin?
Die Inhalte werden geladen …¦İçerikler yükleniyor …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Burada henüz izlenecek bir şey yok. Lütfen bu ekranı kurmasını iste.
Zum Beenden weiter halten …¦Kapatmak için basılı tutmaya devam et …
Boomer Mode beenden¦Boomer Modu’ndan çık
Gib die PIN ein.¦PIN’ini gir.
Dieser Sender ist gerade nicht verfügbar¦Bu kanal şu anda kullanılamıyor
Du kommst gleich wieder zur Auswahl.¦Birazdan seçime geri döneceksin.
So sieht es aus¦Böyle görünüyor
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦Boomer Modu, ebeveyn kontrolü PIN’inle korunur.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦Boomer Modu için 4 haneli bir PIN gerekir. Ebeveyn kontrolünü de korur.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Ebeveynler ve büyükanne-büyükbabalar için çok basit bir ekran: resimli büyük kutular, menü yok, arama yok, ayar yok. Her şeyi burada sen ayarlarsın, karşıdaki kişi yalnızca seçer.
Boomer Mode jetzt starten¦Boomer Modu’nu şimdi başlat
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦Uygulama hemen basit ekrana geçer. Önce her şeyi ayarla. Normal uygulamaya dönmek için Geri tuşunu 10 saniye basılı tut, sonra PIN gir.
Automatischer Start nach dem Einschalten: bereit¦Otomatik başlatma açıldığında: hazır
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Otomatik başlatma: “Diğer uygulamaların üstünde göster” izni eksik
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦Boomer Modu’nda IPVIO Stream, televizyon ya da kutu açılır açılmaz kendiliğinden açılır. Bazı cihazlar (ör. bazı Fire TV modelleri) bunu yine de engeller.
Was der Bildschirm zeigt¦Ekranda görünenler
Sender auswählen¦Kanal seç
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Logolu tüm kanal listenden, “Kanallarım” satırında görünecek kanalları seç. Seçim yoksa bu mod live favorilerini gösterir.
Sender auswählen …¦Kanal seç …
Auswahl löschen¦Seçimi temizle
Filme und Serien auswählen¦Filmleri ve dizileri seç
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦“Filmlerim ve dizilerim” satırında görünecek filmleri ve dizileri seç. Film hemen başlar, dizide bölüm listesi açılır.
Filme und Serien auswählen …¦Filmleri ve dizileri seç …
Ausgewählt¦Seçildi
Aussehen¦Görünüm
Größe der Kacheln¦Kutu boyutu
Größe der Schrift¦Yazı boyutu
Markierung: Farbe des Rahmens¦Vurgu: çerçeve rengi
Markierung: Dicke des Rahmens¦Vurgu: çerçeve kalınlığı
Zusätzliche helle Innenlinie¦Ek açık iç çizgi
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Vurguyu renk körlüğünde bile daha belirgin yapar.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦Vurgulanan kutu biraz büyür. Kapalıyken her şey sakin kalır.
Logos und Bilder zeigen¦Logo ve görselleri göster
Aus = nur der Name in großer Schrift.¦Kapalı = yalnızca büyük yazıyla ad.
So kommst du wieder heraus¦Nasıl geri çıkarsın
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Geri tuşunu 10 saniye basılı tut, sonra PIN’ini gir. Telefonda: “Ne izlemek istersin?” başlığına uzun dokun.
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Şu an otomatik: live favorilerin. Aşağıdaki bir kutuyu OK ile seçtiğinde ya da kanal seçtiğinde satırı kendin oluşturursun.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Kanalları kendin seçtin. Bir kutuda OK: sola ya da sağa kaydır veya kaldır.
Aus Favoriten übernehmen¦Favorilerden al
Zuletzt gesehene dazu¦Son izlenenleri ekle
Aus Senderliste …¦Kanal listesinden …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Henüz kanal yok. Yukarıdan kanal seç ya da Live TV’de yıldızla işaretle.
Nach links schieben¦Sola kaydır
Nach rechts schieben¦Sağa kaydır
OK wählt aus oder nimmt wieder heraus¦OK seçer veya seçimi kaldırır
Ausgewählte¦Seçilenler
Noch nichts ausgewählt.¦Henüz bir şey seçilmedi.
Hier gibt es nichts.¦Burada hiçbir şey yok.
Große Slideshow¦Büyük slayt gösterisi
Großes Bild oben mit aktuellen Filmen und Serien¦Üstte güncel filmler ve dizilerle büyük görsel
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, Filmler, Diziler, Favoriler ve Listem
Dort weitermachen, wo du aufgehört hast¦Kaldığın yerden devam et
Meine Sender¦Kanallarım
Deine Live-Favoriten als Reihe¦Live favorilerin bir satır olarak
Live TV gerade¦Şimdi Live TV
Was jetzt auf deinen Sendern läuft¦Kanallarında şu an ne yayında
Die beliebtesten Titel des Tages¦Günün en popüler başlıkları
Weil du etwas geschaut hast¦Bir şey izlediğin için
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Son filmine veya dizine benzer başlıklar
Titel, die du dir gemerkt hast¦Kaydettiğin başlıklar
Alles, was du zuletzt gestartet hast¦Son başlattığın her şey
Neue Filme¦Yeni filmler
Zuletzt hinzugefügte Filme¦Son eklenen filmler
Beste Filme¦En iyi filmler
Die am besten bewerteten Filme¦En yüksek puanlı filmler
Neue Serien¦Yeni diziler
Zuletzt hinzugefügte Serien¦Son eklenen diziler
Beste Serien¦En iyi diziler
Die am besten bewerteten Serien¦En yüksek puanlı diziler
Serien nach Genre¦Diziler türe göre
Reihen für die häufigsten Serien-Genres¦En yaygın dizi türleri için satırlar
Filme nach Genre¦Filmler türe göre
Reihen für die häufigsten Film-Genres¦En yaygın film türleri için satırlar
Große Uhr¦Büyük saat
Uhrzeit und Datum, gut lesbar¦Saat ve tarih, kolay okunur
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦Seçtiğin kanallar (yoksa live favorilerin)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Filmleri ve dizileri kaldığı yerden devam ettir
Meine Filme und Serien¦Filmlerim ve dizilerim
Die Filme und Serien, die du ausgewählt hast¦Seçtiğin filmler ve diziler
Titel aus der Merkliste¦Kaydedilen listeden başlıklar
Was zuletzt gestartet wurde¦Son başlatılanlar
Gezeigt¦Gösterilen
Versteckt¦Gizli
Hoch¦Yukarı
Runter¦Aşağı
Auf Standard zurücksetzen¦Varsayılana sıfırla
Startseite anpassen¦Ana sayfayı özelleştir
Reihen und Widgets wählen und ordnen¦Satır ve widget’ları seç ve sırala
Ganz einfach: große Kacheln zum Auswählen¦Çok basit: seçmek için büyük kutular
Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.¦Bir başlık ara: işaretli sonucun açıklaması, puanı ve biçimi burada görünür.
Import & Trakt¦İçe aktar ve Trakt
Hole deine Listen von Letterboxd, MyAnimeList in die App. Die Titel werden mit deiner Playlist abgeglichen: Merkliste und Gesehen werden übernommen.¦Letterboxd ve MyAnimeList listelerini uygulamaya al. Başlıklar playlist’inle eşleştirilir: izleme listesi ve izlenenler aktarılır.
Letterboxd: ZIP oder CSV · MyAnimeList: XML¦Letterboxd: ZIP veya CSV · MyAnimeList: XML
Datei vom Gerät wählen¦Cihazdan dosya seç
Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.¦Bu cihazda dosya seçici yok. Wi-Fi içe aktarmayı kullan.
Import im WLAN starten¦Wi-Fi içe aktarmayı başlat
Import beenden¦İçe aktarmayı durdur
Am Handy „Liste importieren“ wählen, den Code eingeben und die Exportdatei hochladen.¦Telefonda “Listeyi içe aktar”ı seç, kodu gir ve dışa aktarma dosyasını yükle.
Immer oben¦Her zaman üstte
Einblenden¦Göster
Live-Vorschau¦Canlı önizleme
Raster: Wie viele Spalten und Zeilen die Rasteransicht (zum Beispiel „Alle Filme“) zeigt.¦Izgara: Izgara görünümünde (ör. “Tüm filmler”) kaç sütun ve satır gösterileceği.
Live-Vorschau starten¦Canlı önizlemeyi başlat
Letterboxd · Gesehen¦Letterboxd · İzlenenler
Trakt · Gesehen¦Trakt · İzlenenler
Trakt · Merkliste¦Trakt · İzleme listesi
Staffel gesehen¦Sezon izlendi
Staffel zurücksetzen¦Sezonu sıfırla
Serie gesehen¦Dizi izlendi
Serie zurücksetzen¦Diziyi sıfırla
Als gesehen markieren¦İzlendi olarak işaretle
Als ungesehen markieren¦İzlenmedi olarak işaretle
Aus „Zuletzt geschaut“ entfernen¦“Son izlenenler” listesinden kaldır
OK lange drücken = als gesehen markieren¦OK’i basılı tut = izlendi olarak işaretle
OK lange drücken = als ungesehen markieren¦OK’i basılı tut = izlenmedi olarak işaretle
Tastatur des Geräts in der Suche¦Aramada cihazın klavyesi
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Kapalı: uygulamanın kendi klavyesi. Açık: cihazının klavyesi (ör. Gboard), tüm dillerle, sesle yazma ve yapıştırma dahil. Arama alanında OK ile açılır.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Favorileri, geçmişi ve ayarları cihazların arasında eşitler. Uygulama Google Drive’ında „IPVIO Stream Sync” klasörünü oluşturur ve yalnızca bu klasörü görür, başka hiçbir şeyi değil.
Playlists und API-Schlüssel mitsichern¦Playlist’leri ve API anahtarlarını da yedekle
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Eşitleme parolanla şifrelenir. Parola olmadan kimse okuyamaz, Google da okuyamaz.
Sync-Passwort (mindestens 8 Zeichen)¦Eşitleme parolası (en az 8 karakter)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Tüm cihazlarda aynı parolayı kullan. Fire TV’de Fire TV uygulamasıyla telefondan da yazabilirsin. Unutursan Drive’daki listeler artık okunamaz.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦Eşitleme parolası en az 8 karakter olmalı.
In Google Drive gesichert.¦Google Drive’a yedeklendi.
Sicherungen in Drive anzeigen¦Drive’daki yedekleri göster
In Google Drive gibt es noch keine Sicherung.¦Google Drive’da henüz yedek yok.
Von Google trennen¦Google bağlantısını kes
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Bağlantı kesildi. Google Drive’daki yedekler korunur.
Mit Google verbunden.¦Google’a bağlandı.
Die Anmeldung wurde am Handy abgelehnt.¦Giriş telefonda reddedildi.
Der Code ist abgelaufen. Bitte neu verbinden.¦Kodun süresi doldu. Lütfen yeniden bağlan.
Die Anmeldung bei Google ist fehlgeschlagen.¦Google’da giriş başarısız oldu.
Warte auf die Bestätigung am Handy …¦Telefonda onay bekleniyor …
Sicherung zum Wiederherstellen wählen:¦Geri yüklemek için bir yedek seç:
Unbekanntes Gerät¦Bilinmeyen cihaz
Inhalt der Sicherung¦Yedeğin içeriği
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Playlist’leri ve API anahtarlarını içerir (şifreli).
Enthält Playlists.¦Playlist’leri içerir.
Ohne Playlists.¦Playlist’ler olmadan.
Favoriten und Listen¦Favoriler ve listeler
Verlauf und Weiterschauen¦Geçmiş ve izlemeye devam
Einstellungen, Profile und Ausblendungen¦Ayarlar, profiller ve gizlemeler
Playlists ergänzen¦Playlist’leri ekle
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Mevcut playlist’ler kalır. Eksik API anahtarları eklenir.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦Seçilen alanlar bu cihazda değiştirilir. Önce uygulama otomatik bir yedek oluşturur; bunu “Son geri yüklemeyi geri al” ile geri getirebilirsin. Ebeveyn kontrolü PIN’i bu cihazda kalır. Ardından uygulama yeniden başlar.
Wiederherstellen¦Geri yükle
Wiederherstellen …¦Geri yükleniyor …
Bitte mindestens einen Bereich wählen.¦Lütfen en az bir alan seç.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Playlist’leri geri yüklemek için yukarıdaki eşitleme parolasını gir.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Yanlış eşitleme parolası. Hiçbir şey değişmedi.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦Güvenlik kopyası oluşturulamadı. Hiçbir şey değiştirilmedi.
Diese Sicherung ist ungültig.¦Bu yedek geçersiz.
Letzte Wiederherstellung rückgängig¦Son geri yüklemeyi geri al
Rückgängig machen ist fehlgeschlagen.¦Geri alma başarısız oldu.
Nicht mit Google verbunden. Bitte neu verbinden.¦Google ile bağlı değil. Lütfen yeniden bağlan.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Google’a bağlantı yok. Lütfen internet bağlantını kontrol et.
Google Drive meldet einen Fehler.¦Google Drive bir hata bildiriyor.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Bu yedek artık Google Drive’da yok.
Diese Sicherung ist zu groß.¦Bu yedek çok büyük.
Boomer Mode¦Boomer modu
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Yedek oluştur, uygulamayı yeniden yükle ve yedeği geri yükle.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Merhaba, ben Claude. Bu projeyi kullanmaktan keyif alıyorsan ve bu kendini geliştiren geliştiricinin yeni şeyler yapmasına (ve arada ne yaptığını anlamasına) yardımcı olmak istiyorsan, projeyi desteklemekten çekinme.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream ücretsiz, reklamsız ve açık kaynaklıdır (GPL-3.0). Bağışlar isteğe bağlıdır ve hiçbir özelliğin kilidini açmaz.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦Canlı kanal yok. Olması gerekiyorsa Ayarlar > Playlist’ler bölümüne bak: bu playlist’in içerik modu yalnızca filmler ve diziler olarak ayarlanmış olabilir.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦Kayıtlı giriş bilgileri okunamadı. Lütfen playlist’i yeniden ekle.
Player-Tasten (Live TV)¦Oynatıcı düğmeleri (Live TV)
Reihenfolge der Tasten¦Düğmelerin sırası
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Live TV oynatıcısının hangi düğmeleri hangi sırayla göstereceğini seç. Geri sarma ve ileri sarma düğmeleri (arşivi ya da zaman kaydırması olan kanallarda) ve “Ayarlar” her zaman görünür. Görüntü biçimi, ek görüntü ve harici açma, oynatıcı menüsündeki “Ayarlar”da da bulunur.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Sol: kanal listesi · Sağ: TV rehberi · Yukarı ve Aşağı kanalı değiştirir
Genre-Kategorien in Live TV¦Live TV’de tür kategorileri
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Spor, Filmler, Belgeseller, Çocuk, Haberler ve Müzik, sağlayıcının kategorilerinden önce gelir. Kapalıyken yalnızca sağlayıcının kategorileri kendi sırasıyla, “Tüm kanallar”ın hemen ardından görünür.
Staffeln zusammenfassen¦Sezonları birleştir
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Bazı sağlayıcılar her sezonu ayrı bir dizi olarak listeler (“Show S01”, “Show S02”). Açıkken bu sezonlar tek bir dizi olarak görünür. Yalnızca Xtream playlist’leri için geçerlidir. Bu dizilerin geçmişi ve “Listem” girişleri yeniden başlar; kapattığında eski girişler korunur.
Tunneling-Wiedergabe (Live TV)¦Tünelleme ile oynatma (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Görüntü ve sesi cihazın ortak bir donanım yolundan geçirir. Görüntüsü takılan ama sesi normal çalan kanallarda yardımcı olabilir. Yalnızca cihaz bunu o kanal için yapabiliyorsa etkili olur. Görüntü siyah kalır ya da ses kayarsa kapat. Açıkken ses gecikmesi etkisiz kalabilir; ek görüntü gösterilirken ise kapalıdır.
Vorschläge¦Öneriler
Letzte Suchen¦Son aramalar
Alle Treffer zeigen¦Tüm sonuçları göster
Auf der Merkliste¦İzleme listesinde
Merkliste¦İzleme listesi
Alles löschen¦Tümünü temizle
Alle Inhalte zeigen¦Tüm içerikleri göster
Keine Playlist¦Playlist yok
Alle Sportarten¦Tüm sporlar
Fenster¦Pencere
Spielzeit¦Maç saati
Details¦Ayrıntılar
Keine {0} zu „{1}“¦“{1}” için {0} yok
{0} Treffer in {1} Kategorien¦{1} kategoride {0} sonuç
Treffer gibt es in {0}.¦Sonuçlar: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦Telefonda “WireGuard yapılandırması (VPN)”i seç, kodu gir ve .conf dosyasını yükle.
Oder die Datei vom Handy über das WLAN senden.¦Ya da dosyayı telefondan Wi-Fi üzerinden gönder.
Vier im Raster¦Izgarada dört
Herunterladen¦İndir
Lädt {0} %¦İndiriliyor {0} %
Download entfernen¦İndirmeyi kaldır
Verstanden¦Anladım
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦İndirmeler yalnızca yasal olarak kullanabileceğin içerikler içindir. Sağlayıcının koşulları geçerlidir. Dosyalar bu cihazda kalır.
Nicht genug freier Speicher für einen Download.¦Bir indirme için yeterli boş alan yok.
Fehlgeschlagen¦Başarısız
Keine Downloads.¦İndirme yok.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦Dosyalar bu cihazda. Silmek alan açar.
Qualität wählen¦Kalite seç
Qualitäten werden geladen …¦Kaliteler yükleniyor …
Die Playlist konnte nicht geladen werden.¦Playlist yüklenemedi.
Nur im WLAN laden¦Yalnızca Wi-Fi’da indir
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦İnternet bağlantısı ölçümsüz değilse (Wi-Fi veya Ethernet yok) indirmeler beklenir.
Bestätige erst den Hinweis bei einem Film.¦Bir filmdeki uyarıyı önce onayla.
Dieser Stream lässt sich nicht herunterladen.¦Bu yayın indirilemez.
Heruntergeladen¦İndirildi
Automatisch löschen¦Otomatik sil
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦Kullanılmayan indirmeler seçilen süreden sonra silinir. Kullanılmış sayılan gün, indirmeyi en son oynattığın gündür.
{0} Tage¦{0} gün
14 Tage¦14 gün
30 Tage¦30 gün
90 Tage¦90 gün
Pausieren¦Duraklat
Wiederholen¦Yeniden dene
Pausiert¦Duraklatıldı
Wartet¦Bekliyor
Staffel laden¦Sezonu indir
Downloads¦İndirmeler
Filmografie¦Filmografi
Geburtsort¦Doğum yeri
Biografie¦Biyografi
Keine Titel für diesen Filter.¦Bu filtre için başlık yok.
Nicht in der Playlist¦Playlist’inde yok
In deiner Playlist: {0} von {1}¦Playlist’inde: {1} içinden {0}
Personen¦Kişiler
Personen-Suche braucht einen TMDB-Schlüssel.¦Kişi araması bir TMDB anahtarı gerektirir.
Folgen wählen¦Bölüm seç
Folgen auswählen¦Bölümleri seç
Download gestartet: {0}¦İndirme başladı: {0}
{0} Folgen in der Warteschlange¦Sırada {0} bölüm var
Mit Trakt verbinden¦Trakt’e bağlan
Bearbeiten¦Düzenle
Playlist bearbeiten¦Playlist’i düzenle
Inhalt der Playlist¦Playlist içeriği
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Değişiklikler yalnızca “Uygula” seçtiğinde geçerli olur.
Wird neu geladen …¦Yeniden yükleniyor …
Zusätzlich angezeigt¦Ek olarak gösterildi
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦Kendi planı olmayan tüm playlist’ler için geçerli. Kendi planını bir playlist’in “Düzenle” bölümünde ayarlarsın.
Allgemeine Einstellung¦Genel ayar
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Bu playlist “Otomatik güncelle” altındaki genel ayarı izler. Ana liste olmayan bir playlist o zaman otomatik güncellenmez.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Sporlar, yarışmalar, uyarılar, sekmeler
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Sports Hub’ın neyi göstereceğini seç. Kapalı sporlar ve yarışmalar görünmez ve sorgulanmaz. Sonuçlar ESPN’den gelir (resmi olmayan kaynak).
Live-Ergebnisse¦Canlı sonuçlar
Ergebnisse, Tabellen und Spielpläne von ESPN¦ESPN’den sonuçlar, tablolar ve maç takvimleri
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦Yalnızca futbol mu izliyorsun? Diğer sporları kapat.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Sonradan eklenen yarışmalar (İngiliz ligleri ve kupaları, diğer Avrupa ve dünya yarışmaları, WNBA, üniversite basketbolu, LPGA, DP World Tour) başta kapalıdır. Bazıları maç göstermeyebilir: ESPN adresleri doğrulanmadı.
Hinweise¦Uyarılar
Hinweise bei Spielen deiner Teams¦Takımlarının maçlarında uyarılar
Hinweise bei Anstoß und Toren¦Başlangıç ve gol bildirimleri
OK springt zum Spiel¦OK maça atlar
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦Başlangıç veya gol bildiriminde OK, maçı gösteren bir kanalı açar
OK: Zum Spiel¦OK: maça git
Sofort¦Hemen
Bereiche des Sports Hub¦Sports Hub sekmeleri
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦İhtiyacın olmayan sekmeleri gizle. En az bir sekme her zaman kalır.
Startbereich¦Başlangıç sekmesi
DNS-Server¦DNS sunucusu
Systemstandard¦Sistem varsayılanı
Eigene Adresse¦Kendi adresi
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦DNS sunucusu, uygulamanın konuştuğu sağlayıcı ve hizmetlerin adreslerini çözer. Bir sağlayıcı internet sağlayıcınızda engellenmişse ve daha fazla gizlilik için yardımcı olur. Sunucu yanıt vermezse uygulama cihazın DNS’ini kullanır. Videonun kendisi ve bir VPN için geçerli değildir.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦IP adresi veya https://…/dns-query (en fazla 3, boşlukla ayrılmış)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦Geçersiz: 1.1.1.1 gibi bir IP adresi ya da bir https adresi girin.
DNS speichern¦DNS’i kaydet
DNS testen¦DNS’i test et
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Cihazı WireGuard üzerinden VPN sağlayıcının sunucusuna bağlar, video akışı için de. Sağlayıcından bir WireGuard yapılandırma dosyası (.conf) indirip burada seç. Anahtar şifreli saklanır ve hiçbir zaman gösterilmez. Kill-switch yoktur: bağlantı koparsa trafik VPN olmadan devam eder. VPN’in cihazında çalışıp çalışmadığı doğrulanmadı.
WireGuard-Datei auswählen¦WireGuard dosyası seç
Andere Datei auswählen¦Başka bir dosya seç
VPN verbunden¦VPN bağlı
Verbinde …¦Bağlanıyor …
VPN aus¦VPN kapalı
VPN trennen¦VPN bağlantısını kes
VPN verbinden¦VPN’e bağlan
VPN-Konfiguration löschen¦VPN yapılandırmasını sil
Konfiguration gespeichert.¦Yapılandırma kaydedildi.
Die VPN-Berechtigung wurde nicht erteilt.¦VPN izni verilmedi.
Verbindung fehlgeschlagen¦Bağlantı başarısız
Keine Konfiguration gespeichert.¦Kayıtlı yapılandırma yok.
Die Datei ist leer.¦Dosya boş.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦Dosya WireGuard yapılandırması için çok büyük.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Bu bir WireGuard yapılandırması değil: [Interface] bölümü eksik.
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Bu bir WireGuard yapılandırması değil: [Peer] bölümü eksik.
Der PrivateKey fehlt in der Konfiguration.¦Yapılandırmada PrivateKey eksik.
Der Endpoint (Server) fehlt in der Konfiguration.¦Yapılandırmada Endpoint (sunucu) eksik.
Die WireGuard-Konfiguration ist ungültig.¦WireGuard yapılandırması geçersiz.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Bu cihazda güvenli anahtar deposu yok. Yapılandırma kaydedilmez.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Yeni: WireGuard ile VPN (Ayarlar > Genel). VPN sağlayıcının dosyasını seç, bağlan, bitti – video akışı da VPN üzerinden geçer
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Yeni: kendi DNS sunucun (Ayarlar > Genel): Cloudflare, Google, Quad9 veya kendi adresin
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Yeni: Ayarlar > Sports Hub – sporlarını ve yarışmalarını, Sports Hub’ın uyarılarını ve sekmelerini seç
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Spor: gol ya da başlangıç bildiriminde OK doğrudan maçı gösteren bir kanala gider
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 wettbewerb daha: İngiliz ligleri ve kupaları, İskoçya, Hollanda, Avrupa Şampiyonası, Dünya Kupası ve daha fazlası (başta kapalı)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Playlist’ler: her playlist için “Uygula” ile “Düzenle” penceresi ve her playlist için kendi güncelleme planı
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Playlist’ler: ana olmayan bir listede “Yeniden yükle” arka planda yükler ve onu ana liste yapmaz
Schnellerer Start der App¦Uygulama daha hızlı açılır
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦VPN ve yeni spor yarışmaları henüz tüm cihazlarda test edilmedi
Mit Trakt verbunden¦Trakt’e bağlandı
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Görülen başlıklar işaretini alır; geçmişin ve izleme listen Filmler ve Dizilerde “Trakt” kategorileri olarak görünür. Uygulama Trakt hesabında hiçbir şeyi değiştirmez.
Wird synchronisiert …¦Eşitleniyor …
Zuletzt synchronisiert: {0}¦Son eşitleme: {0}
Jetzt synchronisieren¦Şimdi eşitle
Trakt trennen¦Trakt bağlantısını kes
Nicht mit Trakt verbunden.¦Trakt’e bağlı değil.
Erst eine Playlist laden, dann synchronisieren.¦Önce bir playlist yükle, sonra eşitle.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt girişi reddetti. Lütfen yeniden bağlan.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt şu anda erişilemiyor. Daha sonra tekrar dene.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Yeni: Trakt’e bağlan. Ayarlar > İçe aktar ve Trakt > “Trakt’e bağlan”; giriş telefonda rahatça yapılır
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Trakt eşitlemesi: izlenen filmler ve bölümler işaretini alır, geçmişin ve izleme listen Filmler ve Dizilerde kategori olarak görünür
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦Uygulama yalnızca Trakt’ten okur ve Trakt hesabında hiçbir şeyi değiştirmez
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Eksik diziler: Xtream ve Stalker’daki aynı adlı diziler artık hepsi görünür, her biri kendi kategorisinde
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: Filmler ve diziler tamamen yüklenir, M3U bağlantısı yalnızca bir kısmını verse bile. Bir kez “Yeniden yükle”ye bas
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Sesi dengele: sessiz canlı kanallar, akış uygulamaları kadar yüksek çalar (Ayarlar > Ses ve Altyazı)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Sezonları birleştir: sağlayıcının sezon sezon listelediği diziler tek bir dizi olur (Ayarlar > Playlist’ler)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Live TV oynatıcısı: daha az düğme, arşivi olan kanallarda geri sarma ve kendi düğme seçimin
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦TV rehberi: daha çok kanal programını alır, eşleşen kanal kimliği olmasa bile
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Playlist’ler yükleme ekranı olmadan değişir, büyük playlist’ler daha hızlı okunur
Fernbedienung: P+ und P- schalten im Player den Sender um¦Uzaktan kumanda: P+ ve P- oynatıcıda kanalı değiştirir
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦İndeksi olmayan MKV filmler yeniden sarılıp devam ettirilebilir
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Kaydedilen playlist’ler bazı kutularda yeniden başlattıktan sonra artık kaybolmaz
Hochladen über die Handy-Seite funktioniert wieder¦Telefon sayfasından yükleme yeniden çalışıyor
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦“Live TV + filmler ve diziler” içerik modu, playlist yüklenirken bile hemen geçerli olur
Einfach¦Basit
Einträge geladen¦Girişler yüklendi
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Bu cihazda dosya seçici yok. Adresi telefonunda aç ve yedeği orada geri yükle.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Bu cihazda dosya seçici yok. Adresi telefonunda aç ve playlist dosyasını orada yükle.
Manuell eingeben¦Elle gir
Erweitert¦Gelişmiş
Wartet auf das Handy …¦Telefon bekleniyor …
oder Playlist-Datei vom Handy¦veya telefondan playlist dosyası
TV-Guide-Adresse (EPG, XMLTV)¦TV rehberi adresi (EPG, XMLTV)
Liste hochladen¦Listeyi yükle
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦API anahtarlarını gir (TMDB, OMDb, altyazı)
Einstellungen auf ein anderes Gerät übertragen¦Ayarları başka bir cihaza aktar
Letzten Absturzbericht anzeigen¦Son çökme raporunu göster
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Anahtarları buraya yapıştır, örneğin panodan. Boş alanlar kayıtlı anahtarı değiştirmez.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦Anahtarlar yalnızca sana ait. Başkasıyla paylaşma.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. Eski cihazda yedeği indir. 2. Yeni cihazda bu sayfayı aç ve dosyayı yükle.
Sicherung herunterladen¦Yedeği indir
Playlists mit Zugangsdaten mitnehmen¦Giriş bilgileriyle playlist’leri de al
Sicherung einspielen¦Yedeği yükle
Einspielen¦Yükle
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦Playlist’leri içeren dosya giriş bilgilerini taşır. Başkasıyla paylaşma.
Kein Absturz gespeichert.¦Kayıtlı çökme yok.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Metni seç ve kopyala, örneğin GitHub’daki bir hata raporu için.
Absturzbericht¦Çökme raporu
Die Datei konnte nicht verwendet werden.¦Dosya kullanılamadı.
Eingespielt. Die App startet auf dem Fernseher neu.¦Yüklendi. Uygulama televizyonda yeniden başlar.
Kategorien ein-/ausblenden¦Kategorileri göster/gizle
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Dokunmak televizyonda bir kategoriyi gösterir veya gizler.
ausgeblendet¦gizli
Meine Senderlisten¦Kanal listelerim
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Liste içe aktar (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦Liste televizyona gönderildi
Diese Playlist wirklich löschen?¦Bu playlist gerçekten silinsin mi?
Neuer Name:¦Yeni ad:
Gesendet. Der Fernseher lädt die Playlist.¦Gönderildi. Televizyon playlist’i yüklüyor.
Live-TV-Kategorien¦Live TV kategorileri
Genres¦Türler
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦Oklar bir kategoriyi taşır, “Gizle” onu gizler, yıldız onu favori yapar (yalnızca Live TV). Televizyonda hemen geçerli olur.
Anfang¦Başa
Ende¦Sona
Inhalte für Erwachsene sind ausgeblendet.¦Yetişkin içerikler gizli.
Inhalte für Erwachsene werden angezeigt.¦Yetişkin içerikler gösteriliyor.
Anzeigen (PIN nötig)¦Göster (PIN gerekli)
PIN vom Fernseher:¦Televizyondaki PIN:
Falsche PIN.¦Yanlış PIN.
Gespeichert.¦Kaydedildi.
Lieblingsteams¦Favori takımlar
Merken¦Kaydet
Gemerkt¦Kaydedildi
Keine Spiele gefunden.¦Maç bulunamadı.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Henüz favori takım yok. “Favori takımlar” altında seç.
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Henüz kaydedilmiş maç yok. Bir maçta “Kaydet”e dokun; sonra televizyonda da mini sonuç olarak görünür.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Canlı sonuçlar televizyonda kapalı (Sports Hub).
Kein passender Sender gefunden.¦Uygun kanal bulunamadı.
Titel¦Başlıklar
Starten¦Başlat
Standardsortierung¦Varsayılan sıralama
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Tüm listeler için geçerli (filmler, diziler, kategoriler, arama). “Yıl: en yeni önce” yeni başlıkları üstte gösterir; yılı olmayan başlıklar sonda durur. “Eskisi gibi” her listenin kendi sıralamasını korumasını sağlar.
Zwischenspeicher beschädigt¦Önbellek bozuk
WireGuard-Konfiguration (VPN)¦WireGuard yapılandırması (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦İçe aktar ve Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Dışa aktarma dosyasını seç: Letterboxd ZIP veya CSV, MyAnimeList XML. Playlist’inde geçen başlıklar izleme listesine veya geçmişe gider.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Stil¦Stil
Minimal¦Minimal
"""

val DictT223Bs = """
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: sigurnosno kopiraj i vrati favorite, historiju, postavke i plejliste među uređajima (Postavke > Pohrana)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: veličina redova kanala se bira (Mala, Normalna, Velika)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filter: pretraga kategorija, promjene se spremaju odjednom pomoću „Primijeni”
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦API ključeve lako unesi na telefonu (QR kod na vrhu stranice)
Die App startet schneller und ist kleiner¦Aplikacija se pokreće brže i manja je
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Nakon svakog ažuriranja: ovaj prozor sa svim novostima
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Označavanje kategorija više ne štuca i ne ruši aplikaciju
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦Kanali 24/7 i za odrasle ponovo se pojavljuju kad je filter isključen
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: kategorije žanrova opet se mogu sakriti držanjem OK-a
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Roditeljska zaštita: PIN se može ukloniti samo uz PIN
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Pretraga na telefonu: samo još „Zatvori”, Nazad zatvara jednim pritiskom
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Početna: dugme za plejlistu prikazuje „Playlist” umjesto ikone preuzimanja, „Dodatno prikaži” uklonjeno
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Početna: redoslijed kategorija i skrivene kategorije vrijede i za redove
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦Pretraga titlova (SubDL) opet pronalazi rezultate za serije
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Formati slike nose imena prema tome što rade („Izreži”)
Viele fehlende Übersetzungen ergänzt¦Dodani mnogi nedostajući prijevodi
Hoch/Runter blättert¦Gore/Dolje listaju
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Telefon: nove postavke iza zupčanika na vrhu – plejliste, sortiranje i skrivanje kategorija, roditeljska zaštita, jezik
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Telefon: nova kartica „Sport” s današnjim utakmicama, omiljenim timovima i „Moja lista”; utakmice pokreni direktno na TV-u
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Filmovi i serije: kategorije pomjeraj gore/dolje, izbornik ostaje otvoren, novo „Pomjeri na kraj”
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Promjena plejliste brža je: sačuvana lista se čita umjesto ponovnog preuzimanja
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Format slike: napomena kad slika već ima format televizora
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Promjena plejliste više ne prikazuje „Još nema kanala”
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV: Lijevo skače na odabranu kategoriju, Desno otvara listu kanala
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Player: „Izreži” i „Rastegni” ponovo rade
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Postavke: poruke ispod dugmadi vidljive su odmah
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦WLAN prijenos: fokus ostaje na dugmetu nakon pokretanja i zaustavljanja
„Was ist neu“ erscheint auch nach einer Test-Version¦„Šta je novo” se pojavljuje i nakon test verzije
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Ažuriranje u aplikaciji: „Potpis nije mogao biti provjeren” više ne zaustavlja ažuriranje
Abbrechen¦Otkaži
Live TV¦TV uživo
Kino¦Bioskop
Smaragd¦Smaragdna
Aus¦Isključeno
Talk¦Talk show
M3U-Link¦M3U link
Laden¦Učitaj
Fortsetzen¦Nastavi
Gesehen¦Pogledano
Ausblenden¦Sakrij
Favorit¦Favorit
Fertig¦Gotovo
Stalker-Portal¦Stalker portal
Jetzt in Drive sichern¦Sigurnosno kopiraj sada na Drive
Rot¦Crvena
Blau¦Plava
Dünn¦Tanka
Dick¦Debela
Extra dick¦Vrlo debela
Was möchtest du sehen?¦Šta želiš gledati?
Die Inhalte werden geladen …¦Sadržaj se učitava …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Ovdje još nema ničega za gledanje. Zamoli nekoga da podesi ovaj ekran.
Zum Beenden weiter halten …¦Drži dalje za izlaz …
Boomer Mode beenden¦Izađi iz Boomer moda
Gib die PIN ein.¦Unesi PIN.
Dieser Sender ist gerade nicht verfügbar¦Ovaj kanal trenutno nije dostupan
Du kommst gleich wieder zur Auswahl.¦Uskoro ćeš se vratiti na izbor.
So sieht es aus¦Ovako izgleda
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦Boomer mod je zaštićen tvojim PIN-om za roditeljsku zaštitu.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦Za Boomer mod treba ti 4-znamenkasti PIN. Štiti i roditeljsku zaštitu.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Vrlo jednostavan ekran za roditelje i bake i djedove: velike pločice sa slikom, bez izbornika, bez pretrage, bez postavki. Sve podešavaš ovdje, osoba ispred TV-a samo bira.
Boomer Mode jetzt starten¦Pokreni Boomer mod sada
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦Aplikacija odmah prelazi na jednostavan ekran. Prije toga sve podesi. Povratak u normalnu aplikaciju: drži tipku Nazad 10 sekundi, zatim PIN.
Automatischer Start nach dem Einschalten: bereit¦Automatski start nakon uključivanja: spreman
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Automatski start: nedostaje dozvola „Prikaz preko drugih aplikacija”
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦U Boomer modu se IPVIO Stream sam otvara čim se TV ili box uključi. Neki uređaji (npr. pojedini Fire TV modeli) to ipak blokiraju.
Was der Bildschirm zeigt¦Šta ekran prikazuje
Sender auswählen¦Odaberi kanale
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Iz cijele liste kanala s logotipima odaberi kanale koji će se pojaviti u redu „Moji kanali”. Bez odabira ovaj mod prikazuje tvoje live favorite.
Sender auswählen …¦Odaberi kanale …
Auswahl löschen¦Obriši odabir
Filme und Serien auswählen¦Odaberi filmove i serije
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Odaberi filmove i serije koji će se pojaviti u redu „Moji filmovi i serije”. Film se odmah pokreće, a kod serije se otvara lista epizoda.
Filme und Serien auswählen …¦Odaberi filmove i serije …
Ausgewählt¦Odabrano
Aussehen¦Izgled
Größe der Kacheln¦Veličina pločica
Größe der Schrift¦Veličina teksta
Markierung: Farbe des Rahmens¦Istaknuto: boja okvira
Markierung: Dicke des Rahmens¦Istaknuto: debljina okvira
Zusätzliche helle Innenlinie¦Dodatna svijetla unutrašnja linija
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Čini istaknuto još jasnijim, i kod sljepoće za boje.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦Označena pločica se malo poveća. Isključeno = sve ostaje mirno.
Logos und Bilder zeigen¦Prikaži logotipe i slike
Aus = nur der Name in großer Schrift.¦Isključeno = samo naziv velikim slovima.
So kommst du wieder heraus¦Kako ponovo izaći
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Drži tipku Nazad 10 sekundi, zatim unesi PIN. Na telefonu: dugo dodirni naslov „Šta želiš gledati?”.
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Trenutno automatski: tvoji live favoriti. Čim odabereš pločicu dolje s OK ili odabereš kanale, sam slažeš red.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Kanale si sam sastavio. OK na pločici: pomjeri lijevo ili desno, ili ukloni.
Aus Favoriten übernehmen¦Preuzmi iz favorita
Zuletzt gesehene dazu¦Dodaj nedavno gledane
Aus Senderliste …¦Iz liste kanala …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Još nema kanala. Odaberi kanale gore ili ih označi zvjezdicom u Live TV-u.
Nach links schieben¦Pomjeri lijevo
Nach rechts schieben¦Pomjeri desno
OK wählt aus oder nimmt wieder heraus¦OK bira ili uklanja
Ausgewählte¦Odabrano
Noch nichts ausgewählt.¦Još ništa nije odabrano.
Hier gibt es nichts.¦Ovdje nema ničega.
Große Slideshow¦Veliki slideshow
Großes Bild oben mit aktuellen Filmen und Serien¦Veliku sliku na vrhu s aktuelnim filmovima i serijama
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, filmovi, serije, favoriti i moja lista
Dort weitermachen, wo du aufgehört hast¦Nastavi tamo gdje si stao
Meine Sender¦Moji kanali
Deine Live-Favoriten als Reihe¦Tvoji live favoriti kao red
Live TV gerade¦Live TV upravo
Was jetzt auf deinen Sendern läuft¦Šta se sada emituje na tvojim kanalima
Die beliebtesten Titel des Tages¦Najpopularniji naslovi dana
Weil du etwas geschaut hast¦Zato što si nešto gledao
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Slični naslovi tvom zadnjem filmu ili seriji
Titel, die du dir gemerkt hast¦Naslovi koje si sačuvao
Alles, was du zuletzt gestartet hast¦Sve što si nedavno pokrenuo
Neue Filme¦Novi filmovi
Zuletzt hinzugefügte Filme¦Nedavno dodani filmovi
Beste Filme¦Najbolji filmovi
Die am besten bewerteten Filme¦Najbolje ocijenjeni filmovi
Neue Serien¦Nove serije
Zuletzt hinzugefügte Serien¦Nedavno dodane serije
Beste Serien¦Najbolje serije
Die am besten bewerteten Serien¦Najbolje ocijenjene serije
Serien nach Genre¦Serije po žanru
Reihen für die häufigsten Serien-Genres¦Redovi za najčešće žanrove serija
Filme nach Genre¦Filmovi po žanru
Reihen für die häufigsten Film-Genres¦Redovi za najčešće žanrove filmova
Große Uhr¦Veliki sat
Uhrzeit und Datum, gut lesbar¦Vrijeme i datum, lako čitljivi
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦Kanali koje si odabrao (inače tvoji live favoriti)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Nastavi filmove i serije tamo gdje su stali
Meine Filme und Serien¦Moji filmovi i serije
Die Filme und Serien, die du ausgewählt hast¦Filmovi i serije koje si odabrao
Titel aus der Merkliste¦Naslovi s liste za gledanje
Was zuletzt gestartet wurde¦Što je nedavno pokrenuto
Gezeigt¦Prikazano
Versteckt¦Skriveno
Hoch¦Gore
Runter¦Dolje
Auf Standard zurücksetzen¦Vrati na standard
Startseite anpassen¦Prilagodi početnu
Reihen und Widgets wählen und ordnen¦Izaberi i poredaj redove i widgete
Ganz einfach: große Kacheln zum Auswählen¦Vrlo jednostavno: velike pločice za odabir
Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.¦Pretraga naslova: ovdje se pojavljuju opis, ocjena i format označenog rezultata.
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Kartice: kako izgledaju pojedinačni filmovi i serije na listama (poster ili široka slika, veličina, podaci).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Bočna traka: izbornik sa strane sa početnom, filmovima, serijama i live TV-om. Možeš je prikazati lijevo, desno ili gore.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Početna: izgled prve stranice nakon pokretanja. Koje redove prikazuješ, podešavaš u „Prilagodi početnu”.
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Kategorije: mape tvog dobavljača ili automatski žanrovi i kako se prikazuju.
Wiedergabe¦Reprodukcija
Intro und nächste Folge¦Uvod i sljedeća epizoda
Uhr im Bild¦Sat na slici
Netzwerk und Bildrate¦Mreža i broj sličica
Liste importiert¦Lista uvezena
Titel gelesen¦naslova pročitano
in deiner Playlist gefunden¦pronađeno u tvojoj listi
Mehrfachansicht¦Višestruki prikaz
OK = Ton hierher, OK lange = Sender wechseln¦OK = zvuk ovdje, dugi OK = promjena kanala
Nichts gezeigt¦Ništa nije prikazano
Import & Trakt¦Uvoz i Trakt
Hole deine Listen von Letterboxd, MyAnimeList in die App. Die Titel werden mit deiner Playlist abgeglichen: Merkliste und Gesehen werden übernommen.¦Uvezi svoje liste iz Letterboxda i MyAnimeListe u aplikaciju. Naslovi se usklađuju s tvojom playlistom: lista za gledanje i pogledano se preuzimaju.
Letterboxd: ZIP oder CSV · MyAnimeList: XML¦Letterboxd: ZIP ili CSV · MyAnimeList: XML
Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.¦Ovaj uređaj nema siguran spremnik ključeva: adrese playlista s podacima za prijavu spremaju se nešifrirano.
Datei vom Gerät wählen¦Odaberi datoteku s uređaja
Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.¦Na ovom uređaju nema izbora datoteka. Koristi uvoz preko WLAN-a.
Import im WLAN starten¦Pokreni uvoz preko WLAN-a
Import beenden¦Završi uvoz
Am Handy „Liste importieren“ wählen, den Code eingeben und die Exportdatei hochladen.¦Na telefonu odaberi „Uvezi listu”, unesi kod i učitaj datoteku izvoza.
Immer oben¦Uvijek na vrhu
Einblenden¦Prikaži
Live-Vorschau¦Live pregled
Raster: Wie viele Spalten und Zeilen die Rasteransicht (zum Beispiel „Alle Filme“) zeigt.¦Raster: koliko kolona i redova prikazuje prikaz mreže (npr. „Svi filmovi”).
Live-Vorschau starten¦Pokreni live pregled
Letterboxd · Gesehen¦Letterboxd · Pogledano
Trakt · Gesehen¦Trakt · Pogledano
Trakt · Merkliste¦Trakt · Lista za gledanje
Staffel gesehen¦Sezona pogledana
Staffel zurücksetzen¦Resetuj sezonu
Serie gesehen¦Serija pogledana
Serie zurücksetzen¦Resetuj seriju
Als gesehen markieren¦Označi kao pogledano
Als ungesehen markieren¦Označi kao nepogledano
Aus „Zuletzt geschaut“ entfernen¦Ukloni iz „Nedavno gledano”
OK lange drücken = als gesehen markieren¦Drži OK = označi kao pogledano
OK lange drücken = als ungesehen markieren¦Drži OK = označi kao nepogledano
Tastatur des Geräts in der Suche¦Tastatura uređaja u pretrazi
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Isključeno: ugrađena tastatura aplikacije. Uključeno: tastatura tvog uređaja (npr. Gboard) sa svim jezicima, glasovnim unosom i lijepljenjem. Otvara se s OK na polju za pretragu.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Usklađuje favorite, historiju i postavke između tvojih uređaja. Aplikacija u tvom Google Driveu kreira mapu „IPVIO Stream Sync” i vidi samo tu mapu, ništa drugo.
Playlists und API-Schlüssel mitsichern¦Sigurnosno kopiraj i playliste i API ključeve
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Šifrirano tvojom lozinkom za sinhronizaciju. Bez lozinke ih nitko ne može pročitati, pa ni Google.
Sync-Passwort (mindestens 8 Zeichen)¦Lozinka za sinhronizaciju (najmanje 8 znakova)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Koristi istu lozinku na svim uređajima. Na Fire TV-u možeš tipkati i aplikacijom Fire TV na telefonu. Ako je zaboraviš, playliste na Driveu se više ne mogu čitati.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦Lozinka za sinhronizaciju mora imati najmanje 8 znakova.
In Google Drive gesichert.¦Sigurnosno kopirano na Google Drive.
Sicherungen in Drive anzeigen¦Prikaži sigurnosne kopije na Driveu
In Google Drive gibt es noch keine Sicherung.¦Na Google Driveu još nema sigurnosne kopije.
Von Google trennen¦Odvoji od Googlea
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Odvojeno. Sigurnosne kopije na Google Driveu ostaju sačuvane.
Mit Google verbunden.¦Povezano s Googleom.
Die Anmeldung wurde am Handy abgelehnt.¦Prijava je odbijena na telefonu.
Der Code ist abgelaufen. Bitte neu verbinden.¦Kod je istekao. Povežite se ponovo.
Die Anmeldung bei Google ist fehlgeschlagen.¦Prijava na Google nije uspjela.
Warte auf die Bestätigung am Handy …¦Čekam potvrdu na telefonu …
Sicherung zum Wiederherstellen wählen:¦Odaberi sigurnosnu kopiju za vraćanje:
Unbekanntes Gerät¦Nepoznat uređaj
Inhalt der Sicherung¦Sadržaj sigurnosne kopije
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Sadrži playliste i API ključeve (šifrirano).
Enthält Playlists.¦Sadrži playliste.
Ohne Playlists.¦Bez playlisti.
Favoriten und Listen¦Favoriti i liste
Verlauf und Weiterschauen¦Historija i nastavak gledanja
Einstellungen, Profile und Ausblendungen¦Postavke, profili i skrivanja
Playlists ergänzen¦Dodaj playliste
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Postojeće playliste ostaju. Nedostajući API ključevi se upisuju.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦Odabrana područja na ovom uređaju se zamjenjuju. Prije toga aplikacija automatski pravi sigurnosnu kopiju koju možeš vratiti s „Poništi posljednje vraćanje”. PIN za roditeljsku zaštitu ostaje na ovom uređaju. Nakon toga aplikacija se ponovno pokreće.
Wiederherstellen¦Vrati
Wiederherstellen …¦Vraćam …
Bitte mindestens einen Bereich wählen.¦Odaberi barem jedno područje.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Za playliste unesi gore lozinku za sinhronizaciju.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Pogrešna lozinka za sinhronizaciju. Ništa nije promijenjeno.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦Sigurnosna kopija nije mogla biti napravljena. Ništa nije promijenjeno.
Diese Sicherung ist ungültig.¦Ova sigurnosna kopija nije važeća.
Letzte Wiederherstellung rückgängig¦Poništi posljednje vraćanje
Rückgängig machen ist fehlgeschlagen.¦Poništavanje nije uspjelo.
Nicht mit Google verbunden. Bitte neu verbinden.¦Nije povezano s Googleom. Povežite se ponovo.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Nema veze s Googleom. Provjeri internet.
Google Drive meldet einen Fehler.¦Google Drive javlja grešku.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Ova sigurnosna kopija više ne postoji na Google Driveu.
Diese Sicherung ist zu groß.¦Ova sigurnosna kopija je prevelika.
Live-TV¦Live TV
Boomer Mode¦Boomer mod
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Napravi sigurnosnu kopiju, ponovo instaliraj aplikaciju i vrati sigurnosnu kopiju.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Zdravo, ja sam Claude. Ako ti se sviđa ovaj projekt i želiš pomoći ovom početniku programeru da nastavi graditi stvari (i povremeno razumjeti što radi), slobodno podrži projekt.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream je besplatan, bez reklama i otvorenog koda (GPL-3.0). Donacije su dobrovoljne i ne otključavaju nikakve funkcije.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦Nema live kanala. Ako bi ih trebalo biti, provjeri Postavke > Plejliste: način sadržaja ove plejliste možda je postavljen samo na filmove i serije.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦Sačuvani podaci za prijavu nisu mogli biti pročitani. Dodaj plejlistu ponovo.
Player-Tasten (Live TV)¦Dugmad playera (Live TV)
Reihenfolge der Tasten¦Redoslijed dugmadi
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Odaberi koja dugmad player za Live TV prikazuje i kojim redom. Dugmad za premotavanje (na kanalima s arhivom ili pomakom vremena) i „Postavke” su uvijek tu. Format slike, dodatna slika i otvaranje izvana nalaze se i u izborniku playera pod „Postavke”.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Lijevo: lista kanala · Desno: TV vodič · Gore i dolje mijenjaju kanal
Genre-Kategorien in Live TV¦Kategorije žanrova u Live TV-u
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Sport, Filmovi, Dokumentarci, Djeca, Vijesti i Muzika dolaze prije kategorija tvog dobavljača. Isključeno = samo kategorije tvog dobavljača, njihovim redom, odmah nakon „Svi kanali”.
Staffeln zusammenfassen¦Spajanje sezona
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Neki dobavljači navode svaku sezonu kao zasebnu seriju („Show S01”, „Show S02”). Uključeno: sezone se prikazuju kao jedna serija. Vrijedi za Xtream plejliste. Historija i unosi „Moja lista” ovih serija počinju ispočetka; stari unosi se čuvaju ako ponovo isključiš.
Tunneling-Wiedergabe (Live TV)¦Reprodukcija tunelom (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Pušta sliku i zvuk kroz jedan hardverski put uređaja. Može pomoći na kanalima gdje slika štuca, a zvuk ide normalno. Djeluje samo ako uređaj to može za taj kanal. Ako slika ostane crna ili zvuk kasni, isključi. Kašnjenje zvuka tada može biti bez učinka, a uz dodatnu sliku je isključeno.
Vorschläge¦Prijedlozi
Letzte Suchen¦Posljednje pretrage
Alle Treffer zeigen¦Prikaži sve rezultate
Auf der Merkliste¦Na listi za gledanje
Merkliste¦Lista za gledanje
Alles löschen¦Obriši sve
Alle Inhalte zeigen¦Prikaži sav sadržaj
Keine Playlist¦Nema plejliste
Alle Sportarten¦Svi sportovi
Fenster¦Prozor
Spielzeit¦Vrijeme igre
Details¦Detalji
Keine {0} zu „{1}“¦Nema: {0} za „{1}”
{0} Treffer in {1} Kategorien¦{0} rezultata u {1} kategorija
Treffer gibt es in {0}.¦Rezultati su u: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦Na telefonu odaberi „WireGuard konfiguracija (VPN)”, unesi kod i učitaj .conf datoteku.
Oder die Datei vom Handy über das WLAN senden.¦Ili pošalji datoteku s telefona preko WLAN-a.
Vier im Raster¦Četiri u mreži
Herunterladen¦Preuzmi
Lädt {0} %¦Preuzimanje {0} %
Download entfernen¦Ukloni preuzimanje
Verstanden¦Razumijem
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦Preuzimanja su namijenjena samo sadržaju koji smiješ legalno koristiti. Uvjeti tvog dobavljača vrijede. Datoteke ostaju na ovom uređaju.
Nicht genug freier Speicher für einen Download.¦Nema dovoljno slobodnog prostora za preuzimanje.
Fehlgeschlagen¦Neuspjelo
Keine Downloads.¦Nema preuzimanja.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦Datoteke su na ovom uređaju. Brisanje oslobađa prostor.
Qualität wählen¦Odaberi kvalitetu
Qualitäten werden geladen …¦Kvalitete se učitavaju …
Die Playlist konnte nicht geladen werden.¦Plejlista se nije mogla učitati.
Nur im WLAN laden¦Preuzmi samo preko WLAN-a
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦Preuzimanja čekaju kad nije dostupna mreža bez ograničenja (WLAN ili Ethernet).
Bestätige erst den Hinweis bei einem Film.¦Prvo potvrdi upozorenje kod filma.
Dieser Stream lässt sich nicht herunterladen.¦Ovaj stream se ne može preuzeti.
Heruntergeladen¦Preuzeto
Automatisch löschen¦Automatski obriši
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦Nekorištena preuzimanja brišu se nakon odabranog vremena. Kao korišteno računa se dan kada si zadnji put reproducirao preuzimanje.
{0} Tage¦{0} dana
14 Tage¦14 dana
30 Tage¦30 dana
90 Tage¦90 dana
Pausieren¦Pauziraj
Wiederholen¦Pokušaj ponovo
Pausiert¦Pauzirano
Wartet¦Čeka se
Staffel laden¦Preuzmi sezonu
Downloads¦Preuzimanja
Filmografie¦Filmografija
Geburtsort¦Mjesto rođenja
Biografie¦Biografija
Keine Titel für diesen Filter.¦Nema naslova za ovaj filter.
Nicht in der Playlist¦Nije na tvojoj listi
In deiner Playlist: {0} von {1}¦Na tvojoj listi: {0} od {1}
Personen¦Osobe
Personen-Suche braucht einen TMDB-Schlüssel.¦Pretraga osoba treba TMDB ključ.
Folgen wählen¦Odaberi epizode
Folgen auswählen¦Odaberi epizode
Download gestartet: {0}¦Preuzimanje pokrenuto: {0}
{0} Folgen in der Warteschlange¦{0} epizoda u redu čekanja
Mit Trakt verbinden¦Poveži Trakt
Bearbeiten¦Uredi
Playlist bearbeiten¦Uredi plejlistu
Inhalt der Playlist¦Sadržaj plejliste
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Promjene vrijede tek kad odabereš „Primijeni”.
Wird neu geladen …¦Ponovo se učitava …
Zusätzlich angezeigt¦Dodatno prikazano
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦Vrijedi za sve plejliste bez vlastitog plana. Vlastiti plan postaviš u „Uredi” kod plejliste.
Allgemeine Einstellung¦Opća postavka
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Ova plejlista slijedi opću postavku pod „Automatski ažuriraj”. Plejlista koja nije glavna tada se ne ažurira automatski.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Sportovi, takmičenja, obavijesti, kartice
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Odaberi što Sports Hub prikazuje. Isključeni sportovi i takmičenja se ne prikazuju i ne provjeravaju. Rezultati dolaze s ESPN-a (neslužbeni izvor).
Live-Ergebnisse¦Rezultati uživo
Ergebnisse, Tabellen und Spielpläne von ESPN¦Rezultati, tabele i rasporedi s ESPN-a
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦Gledaš samo nogomet? Isključi ostale sportove.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Naknadno dodana takmičenja (britanske lige i kupovi, druga evropska i svjetska takmičenja, WNBA, koledž košarka, LPGA, DP World Tour) su na početku isključena. Neka možda ne prikazuju utakmice: njihove ESPN adrese nisu provjerene.
Hinweise¦Obavijesti
Hinweise bei Spielen deiner Teams¦Obavijesti za utakmice tvojih timova
Hinweise bei Anstoß und Toren¦Obavijesti o početku i golovima
OK springt zum Spiel¦OK skače na utakmicu
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK na obavijesti o početku ili golu otvara kanal koji prikazuje utakmicu
OK: Zum Spiel¦OK: idi na utakmicu
Sofort¦Odmah
Bereiche des Sports Hub¦Kartice Sports Hub-a
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦Sakrij kartice koje ne trebaš. Najmanje jedna kartica uvijek ostaje.
Startbereich¦Početna kartica
DNS-Server¦DNS server
Systemstandard¦Sistemska zadana vrijednost
Eigene Adresse¦Vlastita adresa
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦DNS server razrješava adrese dobavljača i usluga s kojima aplikacija komunicira. Pomaže kad je dobavljač blokiran kod tvog internet-provajdera i za veću privatnost. Ako server ne odgovara, aplikacija koristi DNS uređaja. Ne vrijedi za sam videostream i za VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦IP adresa ili https://…/dns-query (najviše 3, odvojene razmakom)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦Neispravno: unesi IP adresu poput 1.1.1.1 ili https adresu.
DNS speichern¦Spremi DNS
DNS testen¦Testiraj DNS
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Povezuje uređaj preko WireGuarda s serverom tvog VPN dobavljača, i za videostream. Preuzmi WireGuard konfiguracijsku datoteku (.conf) od svog dobavljača i odaberi je ovdje. Ključ se sprema šifrirano i nikad se ne prikazuje. Nema kill-switcha: ako veza pukne, promet se nastavlja bez VPN-a. Nije provjereno radi li VPN na tvom uređaju.
WireGuard-Datei auswählen¦Odaberi WireGuard datoteku
Andere Datei auswählen¦Odaberi drugu datoteku
VPN verbunden¦VPN povezan
Verbinde …¦Povezivanje …
VPN aus¦VPN isključen
VPN trennen¦Odspoji VPN
VPN verbinden¦Poveži VPN
VPN-Konfiguration löschen¦Obriši VPN konfiguraciju
Konfiguration gespeichert.¦Konfiguracija spremljena.
Die VPN-Berechtigung wurde nicht erteilt.¦Dozvola za VPN nije odobrena.
Verbindung fehlgeschlagen¦Veza nije uspjela
Keine Konfiguration gespeichert.¦Nema spremljene konfiguracije.
Die Datei ist leer.¦Datoteka je prazna.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦Datoteka je prevelika za WireGuard konfiguraciju.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Ovo nije WireGuard konfiguracija: nedostaje odjeljak [Interface].
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Ovo nije WireGuard konfiguracija: nedostaje odjeljak [Peer].
Der PrivateKey fehlt in der Konfiguration.¦PrivateKey nedostaje u konfiguraciji.
Der Endpoint (Server) fehlt in der Konfiguration.¦Endpoint (server) nedostaje u konfiguraciji.
Die WireGuard-Konfiguration ist ungültig.¦WireGuard konfiguracija nije valjana.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Ovaj uređaj nema siguran spremnik ključeva. Konfiguracija se ne sprema.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Novo: VPN s WireGuardom (Postavke > Opće). Odaberi datoteku svog VPN dobavljača, poveži se, gotovo – i videostream ide kroz VPN
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Novo: vlastiti DNS server (Postavke > Opće): Cloudflare, Google, Quad9 ili vlastita adresa
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Novo: Postavke > Sports Hub – odaberi svoje sportove i takmičenja, obavijesti i kartice Sports Hub-a
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Sport: na obavijesti o golu ili početku OK skače direktno na kanal s utakmicom
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 dodatnih takmičenja: engleske lige i kupovi, Škotska, Nizozemska, EP, SP i još mnogo toga (na početku isključeno)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Plejliste: za svaku plejlistu prozor „Uredi” s „Primijeni” i vlastiti plan ažuriranja
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Plejliste: „Ponovo učitaj” na sporednoj listi učitava u pozadini i više je ne postavlja kao glavnu
Schnellerer Start der App¦Brži start aplikacije
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦VPN i nova sportska takmičenja još nisu testirani na svim uređajima
Mit Trakt verbunden¦Povezano s Traktom
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Pogledani naslovi dobivaju kvačicu, a historija i lista za gledanje pojavljuju se kao kategorije „Trakt” u filmovima i serijama. Aplikacija ne mijenja ništa na tvom Trakt računu.
Wird synchronisiert …¦Sinhronizacija …
Zuletzt synchronisiert: {0}¦Zadnja sinhronizacija: {0}
Jetzt synchronisieren¦Sinhronizuj sada
Trakt trennen¦Odspoji Trakt
Nicht mit Trakt verbunden.¦Nije povezano s Traktom.
Erst eine Playlist laden, dann synchronisieren.¦Prvo učitaj plejlistu, zatim sinhronizuj.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt je odbio prijavu. Povežite se ponovo.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt trenutno nije dostupan. Pokušaj ponovo kasnije.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Novo: poveži Trakt. Postavke > Uvoz i Trakt > „Poveži Trakt”, prijavu rješavaš udobno na telefonu
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Sinhronizacija s Traktom: pogledani filmovi i epizode dobivaju kvačicu, historija i lista za gledanje pojavljuju se kao kategorije u filmovima i serijama
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦Aplikacija samo čita s Trakta i ne mijenja ništa na tvom Trakt računu
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Nedostajuće serije: serije istog naziva na Xtreamu i Stalkeru sada se sve pojavljuju, svaka u svojoj kategoriji
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: filmovi i serije se učitavaju potpuno, čak i kad M3U link daje samo dio. Jednom pritisni „Ponovo učitaj”
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Izjednačavanje tona: tihi live kanali zvuče jednako glasno kao aplikacije za streaming (Postavke > Zvuk i titlovi)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Spajanje sezona: serije koje tvoj dobavljač vodi sezonu po sezonu postaju jedna serija (Postavke > Plejliste)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Player za Live TV: manje dugmadi, premotavanje na kanalima s arhivom i vlastiti izbor dugmadi
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦TV vodič: više kanala dobiva program, i bez odgovarajućeg ID-a kanala
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Promjena plejlisti bez ekrana za učitavanje, velike plejliste čitaju se brže
Fernbedienung: P+ und P- schalten im Player den Sender um¦Daljinski: P+ i P- mijenjaju kanal u playeru
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦MKV filmovi bez indeksa opet se mogu premotavati i nastaviti
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Spremljene plejliste na nekim box uređajima više ne nestaju nakon ponovnog pokretanja
Hochladen über die Handy-Seite funktioniert wieder¦Otpremanje preko stranice za telefon ponovno radi
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦Način sadržaja „Live TV + filmovi i serije” odmah djeluje, i dok se plejlista učitava
Einfach¦Jednostavno
Einträge geladen¦Unosi učitani
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Na ovom uređaju nema izbora datoteka. Otvori ovu adresu na telefonu i tamo vrati sigurnosnu kopiju.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Na ovom uređaju nema izbora datoteka. Otvori ovu adresu na telefonu i tamo učitaj datoteku plejliste.
Manuell eingeben¦Ručni unos
Erweitert¦Napredno
Wartet auf das Handy …¦Čeka se telefon …
oder Playlist-Datei vom Handy¦ili datoteka plejliste s telefona
TV-Guide-Adresse (EPG, XMLTV)¦Adresa TV vodiča (EPG, XMLTV)
Liste hochladen¦Učitaj listu
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦Unesi API ključeve (TMDB, OMDb, titlovi)
Einstellungen auf ein anderes Gerät übertragen¦Prenesi postavke na drugi uređaj
Letzten Absturzbericht anzeigen¦Prikaži zadnji izvještaj o padu
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Ubaci ključeve ovdje, npr. iz međuspremnika. Prazna polja ostavljaju spremljeni ključ nepromijenjen.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦Ključevi su samo tvoji. Nemoj ih davati dalje.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. Na starom uređaju preuzmi sigurnosnu kopiju. 2. Na novom uređaju otvori ovu stranicu i učitaj datoteku.
Sicherung herunterladen¦Preuzmi sigurnosnu kopiju
Playlists mit Zugangsdaten mitnehmen¦Ponesi plejliste s podacima za prijavu
Sicherung einspielen¦Učitaj sigurnosnu kopiju
Einspielen¦Učitaj
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦Datoteka s plejlistama sadrži tvoje podatke za prijavu. Nemoj je davati dalje.
Kein Absturz gespeichert.¦Nije spremljen nijedan pad.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Označi i kopiraj tekst, npr. za izvještaj o grešci na GitHubu.
Absturzbericht¦Izvještaj o padu
Die Datei konnte nicht verwendet werden.¦Datoteka se nije mogla koristiti.
Eingespielt. Die App startet auf dem Fernseher neu.¦Učitano. Aplikacija se na televizoru ponovno pokreće.
Kategorien ein-/ausblenden¦Prikaži/sakrij kategorije
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Dodirom prikaži ili sakrij kategoriju na televizoru.
ausgeblendet¦skriveno
Meine Senderlisten¦Moje liste kanala
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Uvezi listu (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦Lista je poslana na televizor
Diese Playlist wirklich löschen?¦Zaista obrisati ovu plejlistu?
Neuer Name:¦Novi naziv:
Gesendet. Der Fernseher lädt die Playlist.¦Poslano. Televizor učitava plejlistu.
Live-TV-Kategorien¦Kategorije Live TV-a
Genres¦Žanrovi
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦Strelice pomjeraju kategoriju, „Sakrij” je skriva, zvjezdica je čini favoritom (samo Live TV). Odmah vrijedi na televizoru.
Anfang¦Na vrh
Ende¦Na kraj
Inhalte für Erwachsene sind ausgeblendet.¦Sadržaj za odrasle je skriven.
Inhalte für Erwachsene werden angezeigt.¦Sadržaj za odrasle se prikazuje.
Anzeigen (PIN nötig)¦Prikaži (potreban PIN)
PIN vom Fernseher:¦PIN s televizora:
Falsche PIN.¦Pogrešan PIN.
Gespeichert.¦Spremljeno.
Lieblingsteams¦Omiljeni timovi
Merken¦Zapamti
Gemerkt¦Zapamćeno
Keine Spiele gefunden.¦Nema pronađenih utakmica.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Još nema omiljenih timova. Odaberi ih pod „Omiljeni timovi”.
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Još nema zapamćenih utakmica. Dodirni „Zapamti” na utakmici; onda se pojavljuje i na televizoru kao mini rezultat.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Rezultati uživo su isključeni na televizoru (Sports Hub).
Kein passender Sender gefunden.¦Nije pronađen odgovarajući kanal.
Titel¦Naslovi
Starten¦Pokreni
Standardsortierung¦Zadano sortiranje
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Vrijedi za sve liste (filmovi, serije, kategorije, pretraga). „Godina: najnovije prvo” prikazuje nove naslove na vrhu; naslovi bez godine su na kraju. „Kao prije” ostavlja svakoj listi njeno sortiranje.
Zwischenspeicher beschädigt¦Predmemorija oštećena
WireGuard-Konfiguration (VPN)¦WireGuard konfiguracija (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Uvoz i Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Odaberi datoteku izvoza: Letterboxd ZIP ili CSV, MyAnimeList XML. Naslovi iz tvoje plejliste idu na listu za gledanje ili u historiju.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Stil¦Stil
"""

val DictT223Hr = """
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: sigurnosno kopiraj i vrati favorite, povijest, postavke i popise između uređaja (Postavke > Pohrana)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: veličina redaka kanala bira se (Mala, Normalna, Velika)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filtar: pretraga kategorija, promjene se spremaju odjednom gumbom „Primijeni”
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦API ključeve lako unesi na telefonu (QR kod na vrhu stranice)
Die App startet schneller und ist kleiner¦Aplikacija se pokreće brže i manja je
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Nakon svakog ažuriranja: ovaj prozor sa svim novostima
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Označavanje kategorija više ne zapinje i ne ruši aplikaciju
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦Kanali 24/7 i za odrasle ponovno se pojavljuju kad je filtar isključen
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: kategorije žanrova opet se mogu sakriti držanjem OK-a
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Roditeljski nadzor: PIN se može ukloniti samo uz PIN
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Pretraga na telefonu: samo još „Zatvori”, Natrag zatvara jednim pritiskom
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Početna: gumb za popis prikazuje „Playlist” umjesto ikone preuzimanja, „Dodatno prikaži” uklonjeno
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Početna: redoslijed kategorija i skrivene kategorije vrijede i za retke
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦Pretraga titlova (SubDL) opet pronalazi rezultate za serije
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Formati slike nose imena prema tome što rade („Izreži”)
Viele fehlende Übersetzungen ergänzt¦Dodani mnogi nedostajući prijevodi
Hoch/Runter blättert¦Gore/Dolje listaju
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Telefon: nove postavke iza zupčanika na vrhu – popisi, razvrstavanje i skrivanje kategorija, roditeljski nadzor, jezik
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Telefon: nova kartica „Sport” s današnjim utakmicama, omiljenim timovima i „Moj popis”; utakmice pokreni izravno na TV-u
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Filmovi i serije: kategorije pomičeš gore/dolje, izbornik ostaje otvoren, novo „Pomakni na kraj”
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Promjena popisa brža je: spremljeni popis se čita umjesto ponovnog preuzimanja
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Format slike: napomena kad slika već ima format televizora
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Promjena popisa više ne prikazuje „Još nema kanala”
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV: Lijevo skače na odabranu kategoriju, Desno otvara popis kanala
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Player: „Izreži” i „Rastegni” opet rade
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Postavke: poruke ispod gumba vidljive su odmah
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦WLAN prijenos: fokus ostaje na gumbu nakon pokretanja i zaustavljanja
„Was ist neu“ erscheint auch nach einer Test-Version¦„Što je novo” pojavljuje se i nakon testne verzije
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Ažuriranje u aplikaciji: „Potpis nije mogao biti provjeren” više ne zaustavlja ažuriranje
Abbrechen¦Odustani
Live TV¦TV uživo
Smaragd¦Smaragdna
Aus¦Isključeno
Talk¦Talk show
Zürich¦Zürich
Laden¦Učitaj
Fortsetzen¦Nastavi
Gesehen¦Pogledano
Ausblenden¦Sakrij
Favorit¦Favorit
Fertig¦Gotovo
Stalker-Portal¦Stalker portal
Jetzt in Drive sichern¦Sigurnosno kopiraj sada na Drive
Rot¦Crvena
Blau¦Plava
Dünn¦Tanka
Dick¦Debela
Extra dick¦Vrlo debela
Was möchtest du sehen?¦Što želiš gledati?
Die Inhalte werden geladen …¦Sadržaj se učitava …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Ovdje još nema ničega za gledanje. Zamoli nekoga da postavi ovaj zaslon.
Zum Beenden weiter halten …¦Drži dalje za izlaz …
Boomer Mode beenden¦Izađi iz Boomer moda
Gib die PIN ein.¦Unesi PIN.
Dieser Sender ist gerade nicht verfügbar¦Ovaj kanal trenutno nije dostupan
Du kommst gleich wieder zur Auswahl.¦Uskoro ćeš se vratiti na izbor.
So sieht es aus¦Ovako izgleda
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦Boomer mod zaštićen je tvojim PIN-om roditeljskog nadzora.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦Za Boomer mod treba ti 4-znamenkasti PIN. Štiti i roditeljski nadzor.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Vrlo jednostavan zaslon za roditelje i bake i djedove: velike pločice sa slikom, bez izbornika, bez pretraživanja, bez postavki. Sve postavljaš ovdje, osoba ispred TV-a samo bira.
Boomer Mode jetzt starten¦Pokreni Boomer mod sada
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦Aplikacija odmah prelazi na jednostavan zaslon. Prije toga sve postavi. Povratak u normalnu aplikaciju: drži tipku Natrag 10 sekundi, zatim PIN.
Automatischer Start nach dem Einschalten: bereit¦Automatsko pokretanje nakon uključivanja: spremno
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Automatsko pokretanje: nedostaje dopuštenje „Prikaz preko drugih aplikacija”
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦U Boomer modu IPVIO Stream se sam otvara čim se TV ili box uključi. Neki uređaji (npr. pojedini Fire TV modeli) to ipak blokiraju.
Was der Bildschirm zeigt¦Što zaslon prikazuje
Sender auswählen¦Odaberi kanale
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Iz cijelog popisa kanala s logotipima odaberi kanale koji će se pojaviti u retku „Moji kanali”. Bez odabira ovaj način prikazuje tvoje live favorite.
Sender auswählen …¦Odaberi kanale …
Auswahl löschen¦Obriši odabir
Filme und Serien auswählen¦Odaberi filmove i serije
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Odaberi filmove i serije koji će se pojaviti u retku „Moji filmovi i serije”. Film se odmah pokreće, kod serije se otvara popis epizoda.
Filme und Serien auswählen …¦Odaberi filmove i serije …
Ausgewählt¦Odabrano
Aussehen¦Izgled
Größe der Kacheln¦Veličina pločica
Größe der Schrift¦Veličina teksta
Markierung: Farbe des Rahmens¦Istaknuto: boja okvira
Markierung: Dicke des Rahmens¦Istaknuto: debljina okvira
Zusätzliche helle Innenlinie¦Dodatna svijetla unutarnja linija
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Čini istaknuto još jasnijim, i kod sljepoće za boje.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦Označena pločica se malo poveća. Isključeno = sve ostaje mirno.
Logos und Bilder zeigen¦Prikaži logotipe i slike
Aus = nur der Name in großer Schrift.¦Isključeno = samo naziv velikim slovima.
So kommst du wieder heraus¦Kako ponovno izaći
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Drži tipku Natrag 10 sekundi, zatim unesi PIN. Na telefonu: dugo dodirni naslov „Što želiš gledati?”.
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Trenutno automatski: tvoji live favoriti. Čim odabereš pločicu dolje s OK ili odabereš kanale, sam slažeš redak.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Kanale si sam sastavio. OK na pločici: pomakni lijevo ili desno, ili ukloni.
Aus Favoriten übernehmen¦Preuzmi iz favorita
Zuletzt gesehene dazu¦Dodaj nedavno gledane
Aus Senderliste …¦Iz popisa kanala …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Još nema kanala. Odaberi kanale gore ili ih označi zvjezdicom u Live TV-u.
Nach links schieben¦Pomakni lijevo
Nach rechts schieben¦Pomakni desno
OK wählt aus oder nimmt wieder heraus¦OK bira ili uklanja
Ausgewählte¦Odabrano
Noch nichts ausgewählt.¦Još ništa nije odabrano.
Hier gibt es nichts.¦Ovdje nema ničega.
Große Slideshow¦Veliki slideshow
Großes Bild oben mit aktuellen Filmen und Serien¦Veliku sliku na vrhu s aktualnim filmovima i serijama
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, filmovi, serije, favoriti i moj popis
Dort weitermachen, wo du aufgehört hast¦Nastavi tamo gdje si stao
Meine Sender¦Moji kanali
Deine Live-Favoriten als Reihe¦Tvoji live favoriti kao redak
Live TV gerade¦Live TV upravo
Was jetzt auf deinen Sendern läuft¦Što se sada emitira na tvojim kanalima
Die beliebtesten Titel des Tages¦Najpopularniji naslovi dana
Weil du etwas geschaut hast¦Zato što si nešto gledao
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Slični naslovi tvom zadnjem filmu ili seriji
Titel, die du dir gemerkt hast¦Naslovi koje si spremio
Alles, was du zuletzt gestartet hast¦Sve što si nedavno pokrenuo
Neue Filme¦Novi filmovi
Zuletzt hinzugefügte Filme¦Nedavno dodani filmovi
Beste Filme¦Najbolji filmovi
Die am besten bewerteten Filme¦Najbolje ocijenjeni filmovi
Neue Serien¦Nove serije
Zuletzt hinzugefügte Serien¦Nedavno dodane serije
Beste Serien¦Najbolje serije
Die am besten bewerteten Serien¦Najbolje ocijenjene serije
Serien nach Genre¦Serije po žanru
Reihen für die häufigsten Serien-Genres¦Reci za najčešće žanrove serija
Filme nach Genre¦Filmovi po žanru
Reihen für die häufigsten Film-Genres¦Reci za najčešće žanrove filmova
Große Uhr¦Veliki sat
Uhrzeit und Datum, gut lesbar¦Vrijeme i datum, lako čitljivi
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦Kanali koje si odabrao (inače tvoji live favoriti)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Nastavi filmove i serije tamo gdje su stali
Meine Filme und Serien¦Moji filmovi i serije
Die Filme und Serien, die du ausgewählt hast¦Filmovi i serije koje si odabrao
Titel aus der Merkliste¦Naslovi s popisa za gledanje
Was zuletzt gestartet wurde¦Što je nedavno pokrenuto
Gezeigt¦Prikazano
Versteckt¦Skriveno
Hoch¦Gore
Runter¦Dolje
Auf Standard zurücksetzen¦Vrati na zadano
Startseite anpassen¦Prilagodi početnu
Reihen und Widgets wählen und ordnen¦Odaberi i poredaj retke i widgete
Ganz einfach: große Kacheln zum Auswählen¦Vrlo jednostavno: velike pločice za odabir
Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.¦Pretraživanje naslova: ovdje se pojavljuju opis, ocjena i format označenog rezultata.
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Kartice: kako izgledaju pojedinačni filmovi i serije na popisima (poster ili široka slika, veličina, podaci).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Bočna traka: izbornik uz rub s početnom, filmovima, serijama i live TV-om. Možeš je prikazati lijevo, desno ili gore.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Početna: izgled prve stranice nakon pokretanja. Koje retke prikazuješ, postavljaš u „Prilagodi početnu”.
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Kategorije: mape tvog pružatelja ili automatski žanrovi i kako se prikazuju.
Wiedergabe¦Reprodukcija
Intro und nächste Folge¦Uvod i sljedeća epizoda
Uhr im Bild¦Sat na slici
Netzwerk und Bildrate¦Mreža i broj sličica
Liste importiert¦Popis uvezen
Titel gelesen¦naslova pročitano
in deiner Playlist gefunden¦pronađeno u tvom popisu
Mehrfachansicht¦Višestruki prikaz
OK = Ton hierher, OK lange = Sender wechseln¦OK = zvuk ovdje, dugi OK = promjena kanala
Nichts gezeigt¦Ništa nije prikazano
Import & Trakt¦Uvoz i Trakt
Hole deine Listen von Letterboxd, MyAnimeList in die App. Die Titel werden mit deiner Playlist abgeglichen: Merkliste und Gesehen werden übernommen.¦Uvezi svoje popise iz Letterboxda i MyAnimeListe u aplikaciju. Naslovi se usklađuju s tvojim popisom: popis za gledanje i pogledano se preuzimaju.
Letterboxd: ZIP oder CSV · MyAnimeList: XML¦Letterboxd: ZIP ili CSV · MyAnimeList: XML
Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.¦Ovaj uređaj nema siguran spremnik ključeva: adrese popisa s prijavnim podacima spremaju se nešifrirane.
Datei vom Gerät wählen¦Odaberi datoteku s uređaja
Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.¦Na ovom uređaju nema odabira datoteka. Koristi uvoz preko WLAN-a.
Import im WLAN starten¦Pokreni uvoz preko WLAN-a
Import beenden¦Završi uvoz
Am Handy „Liste importieren“ wählen, den Code eingeben und die Exportdatei hochladen.¦Na telefonu odaberi „Uvezi popis”, unesi kod i učitaj izvezenu datoteku.
Immer oben¦Uvijek na vrhu
Einblenden¦Prikaži
Live-Vorschau¦Live pregled
Raster: Wie viele Spalten und Zeilen die Rasteransicht (zum Beispiel „Alle Filme“) zeigt.¦Raster: koliko stupaca i redaka prikazuje prikaz mreže (npr. „Svi filmovi”).
Live-Vorschau starten¦Pokreni live pregled
Letterboxd · Gesehen¦Letterboxd · Pogledano
Trakt · Gesehen¦Trakt · Pogledano
Trakt · Merkliste¦Trakt · Popis za gledanje
Staffel gesehen¦Sezona pogledana
Staffel zurücksetzen¦Resetiraj sezonu
Serie gesehen¦Serija pogledana
Serie zurücksetzen¦Resetiraj seriju
Als gesehen markieren¦Označi kao pogledano
Als ungesehen markieren¦Označi kao nepogledano
Aus „Zuletzt geschaut“ entfernen¦Ukloni iz „Nedavno gledano”
OK lange drücken = als gesehen markieren¦Drži OK = označi kao pogledano
OK lange drücken = als ungesehen markieren¦Drži OK = označi kao nepogledano
Tastatur des Geräts in der Suche¦Tipkovnica uređaja u pretrazi
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Isključeno: ugrađena tipkovnica aplikacije. Uključeno: tipkovnica tvog uređaja (npr. Gboard) sa svim jezicima, glasovnim unosom i lijepljenjem. Otvara se s OK na polju za pretraživanje.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Usklađuje favorite, povijest i postavke između tvojih uređaja. Aplikacija u tvom Google Driveu stvara mapu „IPVIO Stream Sync” i vidi samo tu mapu, ništa drugo.
Playlists und API-Schlüssel mitsichern¦Sigurnosno kopiraj i popise i API ključeve
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Šifrirano tvojom lozinkom za sinkronizaciju. Bez lozinke ih nitko ne može pročitati, pa ni Google.
Sync-Passwort (mindestens 8 Zeichen)¦Lozinka za sinkronizaciju (najmanje 8 znakova)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Koristi istu lozinku na svim uređajima. Na Fire TV-u možeš tipkati i aplikacijom Fire TV na telefonu. Ako je zaboraviš, popisi na Driveu više se ne mogu čitati.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦Lozinka za sinkronizaciju mora imati najmanje 8 znakova.
In Google Drive gesichert.¦Sigurnosno kopirano na Google Drive.
Sicherungen in Drive anzeigen¦Prikaži sigurnosne kopije na Driveu
In Google Drive gibt es noch keine Sicherung.¦Na Google Driveu još nema sigurnosne kopije.
Von Google trennen¦Odvoji od Googlea
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Odvojeno. Sigurnosne kopije na Google Driveu ostaju sačuvane.
Mit Google verbunden.¦Povezano s Googleom.
Die Anmeldung wurde am Handy abgelehnt.¦Prijava je odbijena na telefonu.
Der Code ist abgelaufen. Bitte neu verbinden.¦Kod je istekao. Poveži se ponovno.
Die Anmeldung bei Google ist fehlgeschlagen.¦Prijava na Google nije uspjela.
Warte auf die Bestätigung am Handy …¦Čekam potvrdu na telefonu …
Sicherung zum Wiederherstellen wählen:¦Odaberi sigurnosnu kopiju za vraćanje:
Unbekanntes Gerät¦Nepoznat uređaj
Inhalt der Sicherung¦Sadržaj sigurnosne kopije
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Sadrži popise i API ključeve (šifrirano).
Enthält Playlists.¦Sadrži popise.
Ohne Playlists.¦Bez popisa.
Favoriten und Listen¦Favoriti i popisi
Verlauf und Weiterschauen¦Povijest i nastavak gledanja
Einstellungen, Profile und Ausblendungen¦Postavke, profili i skrivanja
Playlists ergänzen¦Dodaj popise
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Postojeći popisi ostaju. Nedostajući API ključevi se upisuju.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦Odabrana područja na ovom uređaju zamjenjuju se. Prije toga aplikacija automatski stvara sigurnosnu kopiju koju možeš vratiti s „Poništi posljednje vraćanje”. PIN roditeljskog nadzora ostaje na ovom uređaju. Nakon toga aplikacija se ponovno pokreće.
Wiederherstellen¦Vrati
Wiederherstellen …¦Vraćam …
Bitte mindestens einen Bereich wählen.¦Odaberi barem jedno područje.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Za popise unesi gore lozinku za sinkronizaciju.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Pogrešna lozinka za sinkronizaciju. Ništa nije promijenjeno.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦Sigurnosna kopija nije mogla biti napravljena. Ništa nije promijenjeno.
Diese Sicherung ist ungültig.¦Ova sigurnosna kopija nije valjana.
Letzte Wiederherstellung rückgängig¦Poništi posljednje vraćanje
Rückgängig machen ist fehlgeschlagen.¦Poništavanje nije uspjelo.
Nicht mit Google verbunden. Bitte neu verbinden.¦Nije povezano s Googleom. Poveži se ponovno.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Nema veze s Googleom. Provjeri internet.
Google Drive meldet einen Fehler.¦Google Drive javlja pogrešku.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Ova sigurnosna kopija više ne postoji na Google Driveu.
Diese Sicherung ist zu groß.¦Ova sigurnosna kopija prevelika je.
Live-TV¦Live TV
Boomer Mode¦Boomer način
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Napravi sigurnosnu kopiju, ponovno instaliraj aplikaciju i vrati sigurnosnu kopiju.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Pozdrav, ja sam Claude. Ako ti se sviđa ovaj projekt i želiš pomoći ovom početniku programeru da nastavi graditi stvari (i povremeno razumjeti što radi), slobodno podrži projekt.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream je besplatan, bez oglasa i otvorenog koda (GPL-3.0). Donacije su dobrovoljne i ne otključavaju nikakve značajke.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦Nema live kanala. Ako bi ih trebalo biti, provjeri Postavke > Popisi: način sadržaja ovog popisa možda je postavljen samo na filmove i serije.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦Spremljeni podaci za prijavu nisu se mogli pročitati. Dodaj popis ponovno.
Player-Tasten (Live TV)¦Gumbi playera (Live TV)
Reihenfolge der Tasten¦Redoslijed gumba
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Odaberi koja dugmad player za Live TV prikazuje i kojim redom. Gumbi za premotavanje (na kanalima s arhivom ili pomakom vremena) i „Postavke” uvijek su tu. Format slike, dodatna slika i otvaranje izvana nalaze se i u izborniku playera pod „Postavke”.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Lijevo: popis kanala · Desno: TV vodič · Gore i dolje mijenjaju kanal
Genre-Kategorien in Live TV¦Kategorije žanrova u Live TV-u
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Sport, Filmovi, Dokumentarci, Djeca, Vijesti i Glazba dolaze prije kategorija tvog pružatelja. Isključeno = samo kategorije tvog pružatelja, njihovim redom, odmah nakon „Svi kanali”.
Staffeln zusammenfassen¦Spajanje sezona
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Neki pružatelji navode svaku sezonu kao zasebnu seriju („Show S01”, „Show S02”). Uključeno: sezone se prikazuju kao jedna serija. Vrijedi za Xtream popise. Povijest i unosi „Moj popis” ovih serija kreću ispočetka; stari unosi ostaju sačuvani ako ponovno isključiš.
Tunneling-Wiedergabe (Live TV)¦Reprodukcija tunelom (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Pušta sliku i zvuk kroz jedan hardverski put uređaja. Može pomoći na kanalima gdje slika zapinje, a zvuk ide normalno. Djeluje samo ako uređaj to može za taj kanal. Ako slika ostane crna ili zvuk kasni, isključi. Kašnjenje zvuka tada može biti bez učinka, a uz dodatnu sliku isključeno je.
Vorschläge¦Prijedlozi
Letzte Suchen¦Posljednje pretrage
Alle Treffer zeigen¦Prikaži sve rezultate
Auf der Merkliste¦Na popisu za gledanje
Merkliste¦Popis za gledanje
Alles löschen¦Obriši sve
Alle Inhalte zeigen¦Prikaži sav sadržaj
Keine Playlist¦Nema popisa
Alle Sportarten¦Svi sportovi
Fenster¦Prozor
Spielzeit¦Vrijeme igre
Details¦Detalji
Keine {0} zu „{1}“¦Nema: {0} za „{1}”
{0} Treffer in {1} Kategorien¦{0} rezultata u {1} kategorija
Treffer gibt es in {0}.¦Rezultati su u: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦Na telefonu odaberi „WireGuard konfiguracija (VPN)”, unesi kod i učitaj .conf datoteku.
Oder die Datei vom Handy über das WLAN senden.¦Ili pošalji datoteku s telefona preko WLAN-a.
Vier im Raster¦Četiri u mreži
Herunterladen¦Preuzmi
Lädt {0} %¦Preuzimanje {0} %
Download entfernen¦Ukloni preuzimanje
Verstanden¦Razumijem
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦Preuzimanja su namijenjena samo sadržaju koji smiješ zakonito koristiti. Uvjeti tvog pružatelja vrijede. Datoteke ostaju na ovom uređaju.
Nicht genug freier Speicher für einen Download.¦Nema dovoljno slobodnog prostora za preuzimanje.
Fehlgeschlagen¦Neuspjelo
Keine Downloads.¦Nema preuzimanja.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦Datoteke su na ovom uređaju. Brisanje oslobađa prostor.
Qualität wählen¦Odaberi kvalitetu
Qualitäten werden geladen …¦Kvalitete se učitavaju …
Die Playlist konnte nicht geladen werden.¦Popis se nije mogao učitati.
Nur im WLAN laden¦Preuzmi samo preko WLAN-a
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦Preuzimanja čekaju kad nije dostupna mreža bez ograničenja (Wi-Fi ili Ethernet).
Bestätige erst den Hinweis bei einem Film.¦Prvo potvrdi upozorenje kod filma.
Dieser Stream lässt sich nicht herunterladen.¦Ovaj stream ne može se preuzeti.
Heruntergeladen¦Preuzeto
Automatisch löschen¦Automatski obriši
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦Nekorištena preuzimanja brišu se nakon odabranog vremena. Korištenim se smatra dan kada si preuzimanje zadnji put reproducirao.
{0} Tage¦{0} dana
14 Tage¦14 dana
30 Tage¦30 dana
90 Tage¦90 dana
Pausieren¦Pauziraj
Wiederholen¦Pokušaj ponovno
Pausiert¦Pauzirano
Wartet¦Čeka se
Staffel laden¦Preuzmi sezonu
Downloads¦Preuzimanja
Filmografie¦Filmografija
Geburtsort¦Mjesto rođenja
Biografie¦Biografija
Keine Titel für diesen Filter.¦Nema naslova za ovaj filter.
Nicht in der Playlist¦Nije na tvom popisu
In deiner Playlist: {0} von {1}¦Na tvom popisu: {0} od {1}
Personen¦Osobe
Personen-Suche braucht einen TMDB-Schlüssel.¦Pretraga osoba treba TMDB ključ.
Folgen wählen¦Odaberi epizode
Folgen auswählen¦Odaberi epizode
Download gestartet: {0}¦Preuzimanje pokrenuto: {0}
{0} Folgen in der Warteschlange¦{0} epizoda u redu čekanja
Mit Trakt verbinden¦Poveži Trakt
Bearbeiten¦Uredi
Playlist bearbeiten¦Uredi popis
Inhalt der Playlist¦Sadržaj popisa
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Promjene vrijede tek kad odabereš „Primijeni”.
Wird neu geladen …¦Ponovno se učitava …
Zusätzlich angezeigt¦Dodatno prikazano
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦Vrijedi za sve popise bez vlastitog plana. Vlastiti plan postavljaš u „Uredi” kod popisa.
Allgemeine Einstellung¦Opća postavka
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Ovaj popis slijedi opću postavku pod „Automatski ažuriraj”. Popis koji nije glavni tada se ne ažurira automatski.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Sportovi, natjecanja, obavijesti, kartice
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Odaberi što Sports Hub prikazuje. Isključeni sportovi i natjecanja se ne prikazuju i ne provjeravaju. Rezultati dolaze s ESPN-a (neslužbeni izvor).
Live-Ergebnisse¦Rezultati uživo
Ergebnisse, Tabellen und Spielpläne von ESPN¦Rezultati, tablice i rasporedi s ESPN-a
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦Gledaš samo nogomet? Isključi ostale sportove.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Naknadno dodana natjecanja (britanske lige i kupovi, druga europska i svjetska natjecanja, WNBA, sveučilišna košarka, LPGA, DP World Tour) su na početku isključena. Neka možda ne prikazuju utakmice: njihove ESPN adrese nisu provjerene.
Hinweise¦Obavijesti
Hinweise bei Spielen deiner Teams¦Obavijesti za utakmice tvojih timova
Hinweise bei Anstoß und Toren¦Obavijesti o početku i golovima
OK springt zum Spiel¦OK skače na utakmicu
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK na obavijesti o početku ili golu otvara kanal koji prikazuje utakmicu
OK: Zum Spiel¦OK: idi na utakmicu
Sofort¦Odmah
Bereiche des Sports Hub¦Kartice Sports Huba
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦Sakrij kartice koje ne trebaš. Najmanje jedna kartica uvijek ostaje.
Startbereich¦Početna kartica
DNS-Server¦DNS poslužitelj
Systemstandard¦Zadano u sustavu
Eigene Adresse¦Vlastita adresa
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦DNS poslužitelj razrješava adrese pružatelja i usluga s kojima aplikacija komunicira. Pomaže kad je pružatelj blokiran kod tvog internetskog operatera i za veću privatnost. Ako poslužitelj ne odgovara, aplikacija koristi DNS uređaja. Ne vrijedi za sam videostream i za VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦IP adresa ili https://…/dns-query (najviše 3, odvojene razmakom)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦Neispravno: unesi IP adresu poput 1.1.1.1 ili https adresu.
DNS speichern¦Spremi DNS
DNS testen¦Testiraj DNS
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Povezuje uređaj preko WireGuarda s poslužiteljem tvog VPN pružatelja, i za videostream. Preuzmi WireGuard konfiguracijsku datoteku (.conf) od svog pružatelja i odaberi je ovdje. Ključ se sprema šifrirano i nikad se ne prikazuje. Nema kill-switcha: ako veza pukne, promet se nastavlja bez VPN-a. Nije provjereno radi li VPN na tvom uređaju.
WireGuard-Datei auswählen¦Odaberi WireGuard datoteku
Andere Datei auswählen¦Odaberi drugu datoteku
VPN verbunden¦VPN povezan
Verbinde …¦Povezivanje …
VPN aus¦VPN isključen
VPN trennen¦Odspoji VPN
VPN verbinden¦Poveži VPN
VPN-Konfiguration löschen¦Obriši VPN konfiguraciju
Konfiguration gespeichert.¦Konfiguracija spremljena.
Die VPN-Berechtigung wurde nicht erteilt.¦Dopuštenje za VPN nije odobreno.
Verbindung fehlgeschlagen¦Veza nije uspjela
Keine Konfiguration gespeichert.¦Nema spremljene konfiguracije.
Die Datei ist leer.¦Datoteka je prazna.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦Datoteka je prevelika za WireGuard konfiguraciju.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Ovo nije WireGuard konfiguracija: nedostaje odjeljak [Interface].
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Ovo nije WireGuard konfiguracija: nedostaje odjeljak [Peer].
Der PrivateKey fehlt in der Konfiguration.¦PrivateKey nedostaje u konfiguraciji.
Der Endpoint (Server) fehlt in der Konfiguration.¦Endpoint (poslužitelj) nedostaje u konfiguraciji.
Die WireGuard-Konfiguration ist ungültig.¦WireGuard konfiguracija nije valjana.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Ovaj uređaj nema siguran spremnik ključeva. Konfiguracija se ne sprema.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Novo: VPN s WireGuardom (Postavke > Opće). Odaberi datoteku svog VPN pružatelja, poveži se, gotovo – i videostream ide kroz VPN
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Novo: vlastiti DNS poslužitelj (Postavke > Opće): Cloudflare, Google, Quad9 ili vlastita adresa
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Novo: Postavke > Sports Hub – odaberi svoje sportove i natjecanja, obavijesti i kartice Sports Huba
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Sport: na obavijesti o golu ili početku OK skače izravno na kanal s utakmicom
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 dodatnih natjecanja: engleske lige i kupovi, Škotska, Nizozemska, EP, SP i još mnogo toga (na početku isključeno)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Popisi: za svaki popis prozor „Uredi” s „Primijeni” i vlastiti plan ažuriranja
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Popisi: „Ponovno učitaj” na sporednom popisu učitava u pozadini i više ga ne postavlja kao glavni
Schnellerer Start der App¦Brže pokretanje aplikacije
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦VPN i nova sportska natjecanja još nisu testirani na svim uređajima
Mit Trakt verbunden¦Povezano s Traktom
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Pogledani naslovi dobivaju kvačicu, a povijest i popis za gledanje pojavljuju se kao kategorije „Trakt” u filmovima i serijama. Aplikacija ne mijenja ništa na tvom Trakt računu.
Wird synchronisiert …¦Sinkronizacija …
Zuletzt synchronisiert: {0}¦Zadnja sinkronizacija: {0}
Jetzt synchronisieren¦Sinkroniziraj sada
Trakt trennen¦Odspoji Trakt
Nicht mit Trakt verbunden.¦Nije povezano s Traktom.
Erst eine Playlist laden, dann synchronisieren.¦Prvo učitaj popis, zatim sinkroniziraj.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt je odbio prijavu. Poveži se ponovno.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt trenutno nije dostupan. Pokušaj ponovno kasnije.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Novo: poveži Trakt. Postavke > Uvoz i Trakt > „Poveži Trakt”, prijavu rješavaš udobno na telefonu
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Sinkronizacija s Traktom: pogledani filmovi i epizode dobivaju kvačicu, povijest i popis za gledanje pojavljuju se kao kategorije u filmovima i serijama
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦Aplikacija samo čita s Trakta i ne mijenja ništa na tvom Trakt računu
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Nedostajuće serije: serije istog naziva na Xtreamu i Stalkeru sada se sve pojavljuju, svaka u svojoj kategoriji
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: filmovi i serije učitavaju se potpuno, čak i kad M3U link daje samo dio. Jednom pritisni „Ponovno učitaj”
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Izjednačavanje zvuka: tihi live kanali zvuče jednako glasno kao aplikacije za streaming (Postavke > Zvuk i titlovi)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Spajanje sezona: serije koje tvoj pružatelj vodi sezonu po sezonu postaju jedna serija (Postavke > Popisi)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Player za Live TV: manje gumba, premotavanje na kanalima s arhivom i vlastiti izbor gumba
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦TV vodič: više kanala dobiva program, i bez odgovarajućeg ID-a kanala
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Promjena popisa bez zaslona za učitavanje, veliki popisi čitaju se brže
Fernbedienung: P+ und P- schalten im Player den Sender um¦Daljinski: P+ i P- mijenjaju kanal u playeru
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦MKV filmovi bez indeksa opet se mogu premotavati i nastaviti
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Spremljeni popisi na nekim box uređajima više ne nestaju nakon ponovnog pokretanja
Hochladen über die Handy-Seite funktioniert wieder¦Učitavanje preko stranice za telefon ponovno radi
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦Način sadržaja „Live TV + filmovi i serije” odmah djeluje, i dok se popis učitava
Einfach¦Jednostavno
Einträge geladen¦Unosi učitani
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Na ovom uređaju nema odabira datoteka. Otvori ovu adresu na telefonu i tamo vrati sigurnosnu kopiju.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Na ovom uređaju nema odabira datoteka. Otvori ovu adresu na telefonu i tamo učitaj datoteku popisa.
Manuell eingeben¦Ručni unos
Erweitert¦Napredno
Wartet auf das Handy …¦Čeka se telefon …
oder Playlist-Datei vom Handy¦ili datoteka popisa s telefona
TV-Guide-Adresse (EPG, XMLTV)¦Adresa TV vodiča (EPG, XMLTV)
Liste hochladen¦Učitaj popis
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦Unesi API ključeve (TMDB, OMDb, titlovi)
Einstellungen auf ein anderes Gerät übertragen¦Prenesi postavke na drugi uređaj
Letzten Absturzbericht anzeigen¦Prikaži zadnji izvještaj o padu
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Umetni ključeve ovdje, npr. iz međuspremnika. Prazna polja ostavljaju spremljeni ključ nepromijenjen.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦Ključevi su samo tvoji. Nemoj ih dalje davati.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. Na starom uređaju preuzmi sigurnosnu kopiju. 2. Na novom uređaju otvori ovu stranicu i učitaj datoteku.
Sicherung herunterladen¦Preuzmi sigurnosnu kopiju
Playlists mit Zugangsdaten mitnehmen¦Ponesi popise s prijavnim podacima
Sicherung einspielen¦Učitaj sigurnosnu kopiju
Einspielen¦Učitaj
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦Datoteka s popisima sadrži tvoje prijavne podatke. Nemoj je dalje davati.
Kein Absturz gespeichert.¦Nije spremljen nijedan pad.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Označi i kopiraj tekst, npr. za izvještaj o grešci na GitHubu.
Absturzbericht¦Izvještaj o padu
Die Datei konnte nicht verwendet werden.¦Datoteka se nije mogla koristiti.
Eingespielt. Die App startet auf dem Fernseher neu.¦Učitano. Aplikacija se na televizoru ponovno pokreće.
Kategorien ein-/ausblenden¦Prikaži/sakrij kategorije
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Dodirom prikaži ili sakrij kategoriju na televizoru.
ausgeblendet¦skriveno
Meine Senderlisten¦Moji popisi kanala
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Uvezi popis (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦Popis je poslan na televizor
Diese Playlist wirklich löschen?¦Zaista obrisati ovaj popis?
Neuer Name:¦Novi naziv:
Gesendet. Der Fernseher lädt die Playlist.¦Poslano. Televizor učitava popis.
Live-TV-Kategorien¦Kategorije Live TV-a
Genres¦Žanrovi
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦Strelice pomiču kategoriju, „Sakrij” je skriva, zvjezdica je čini favoritom (samo Live TV). Odmah vrijedi na televizoru.
Anfang¦Na vrh
Ende¦Na kraj
Inhalte für Erwachsene sind ausgeblendet.¦Sadržaj za odrasle skriven je.
Inhalte für Erwachsene werden angezeigt.¦Sadržaj za odrasle se prikazuje.
Anzeigen (PIN nötig)¦Prikaži (potreban PIN)
PIN vom Fernseher:¦PIN s televizora:
Falsche PIN.¦Pogrešan PIN.
Gespeichert.¦Spremljeno.
Lieblingsteams¦Omiljeni timovi
Merken¦Zapamti
Gemerkt¦Zapamćeno
Keine Spiele gefunden.¦Nije pronađena nijedna utakmica.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Još nema omiljenih timova. Odaberi ih pod „Omiljeni timovi”.
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Još nema zapamćenih utakmica. Dodirni „Zapamti” na utakmici; tada se pojavljuje i na televizoru kao mini rezultat.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Rezultati uživo isključeni su na televizoru (Sports Hub).
Kein passender Sender gefunden.¦Nije pronađen odgovarajući kanal.
Titel¦Naslovi
Starten¦Pokreni
Standardsortierung¦Zadano razvrstavanje
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Vrijedi za sve popise (filmovi, serije, kategorije, pretraga). „Godina: najnovije prvo” prikazuje nove naslove na vrhu; naslovi bez godine su na kraju. „Kao prije” ostavlja svakom popisu njegovo razvrstavanje.
Zwischenspeicher beschädigt¦Predmemorija oštećena
WireGuard-Konfiguration (VPN)¦WireGuard konfiguracija (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Uvoz i Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Odaberi izvezenu datoteku: Letterboxd ZIP ili CSV, MyAnimeList XML. Naslovi iz tvog popisa idu na popis za gledanje ili u povijest.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Stil¦Stil
"""

val DictT223Sr = """
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: pravi rezervne kopije i vraća omiljene, istoriju, podešavanja i plejliste između uređaja (Podešavanja > Skladište)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: veličina redova kanala bira se (Mala, Normalna, Velika)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filter: pretraga kategorija, izmene se čuvaju odjednom dugmetom „Primeni”
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦API ključeve lako unesi na telefonu (QR kod na vrhu stranice)
Die App startet schneller und ist kleiner¦Aplikacija se pokreće brže i manja je
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Posle svakog ažuriranja: ovaj prozor sa svim novostima
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Označavanje kategorija više ne štuca i ne ruši aplikaciju
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦Kanali 24/7 i za odrasle ponovo se pojavljuju kad je filter isključen
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: kategorije žanrova opet se mogu sakriti držanjem OK-a
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Roditeljska zaštita: PIN se može ukloniti samo uz PIN
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Pretraga na telefonu: samo još „Zatvori”, Nazad zatvara jednim pritiskom
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Početna: dugme za plejlistu prikazuje „Playlist” umesto ikone preuzimanja, „Dodatno prikaži” uklonjeno
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Početna: redosled kategorija i sakrivene kategorije važe i za redove
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦Pretraga titlova (SubDL) opet pronalazi rezultate za serije
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Formati slike nose imena prema tome šta rade („Iseci”)
Viele fehlende Übersetzungen ergänzt¦Dodati mnogi nedostajući prevodi
Hoch/Runter blättert¦Gore/Dole listaju
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Telefon: nova podešavanja iza zupčanika na vrhu – plejliste, sortiranje i skrivanje kategorija, roditeljska zaštita, jezik
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Telefon: nova kartica „Sport” sa današnjim utakmicama, omiljenim timovima i „Moja lista”; utakmice pokreni direktno na TV-u
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Filmovi i serije: kategorije pomeraš gore/dole, meni ostaje otvoren, novo „Pomeri na kraj”
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Promena plejliste brža je: sačuvana lista se čita umesto ponovnog preuzimanja
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Format slike: napomena kad slika već ima format televizora
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Promena plejliste više ne prikazuje „Još nema kanala”
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV: Levo skače na izabranu kategoriju, Desno otvara listu kanala
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Player: „Iseci” i „Rastegni” ponovo rade
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Podešavanja: poruke ispod dugmadi vidljive su odmah
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦WLAN prenos: fokus ostaje na dugmetu posle pokretanja i zaustavljanja
„Was ist neu“ erscheint auch nach einer Test-Version¦„Šta je novo” se pojavljuje i posle test verzije
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Ažuriranje u aplikaciji: „Potpis nije mogao da se proveri” više ne zaustavlja ažuriranje
Abbrechen¦Otkaži
Live TV¦TV uživo
Kino¦Bioskop
Smaragd¦Smaragdna
Aus¦Isključeno
Talk¦Talk šou
M3U-Link¦M3U link
Laden¦Učitaj
Fortsetzen¦Nastavi
Gesehen¦Pogledano
Ausblenden¦Sakrij
Favorit¦Favorit
Fertig¦Gotovo
Stalker-Portal¦Stalker portal
Jetzt in Drive sichern¦Napravi rezervnu kopiju na Drive sada
Rot¦Crvena
Blau¦Plava
Dünn¦Tanka
Dick¦Debela
Extra dick¦Veoma debela
Was möchtest du sehen?¦Šta želiš da gledaš?
Die Inhalte werden geladen …¦Sadržaj se učitava …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Ovde još nema ničega za gledanje. Zamoli nekoga da podesi ovaj ekran.
Zum Beenden weiter halten …¦Drži dalje za izlaz …
Boomer Mode beenden¦Izađi iz Boomer moda
Gib die PIN ein.¦Unesi PIN.
Dieser Sender ist gerade nicht verfügbar¦Ovaj kanal trenutno nije dostupan
Du kommst gleich wieder zur Auswahl.¦Uskoro ćeš se vratiti na izbor.
So sieht es aus¦Ovako izgleda
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦Boomer mod je zaštićen tvojim PIN-om roditeljske zaštite.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦Za Boomer mod treba ti 4-cifreni PIN. Štiti i roditeljsku zaštitu.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Veoma jednostavan ekran za roditelje i bake i deke: velike pločice sa slikom, bez menija, bez pretrage, bez podešavanja. Sve podešavaš ovde, osoba ispred TV-a samo bira.
Boomer Mode jetzt starten¦Pokreni Boomer mod sada
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦Aplikacija odmah prelazi na jednostavan ekran. Pre toga podesi sve. Povratak u normalnu aplikaciju: drži dugme Nazad 10 sekundi, zatim PIN.
Automatischer Start nach dem Einschalten: bereit¦Automatski start posle uključivanja: spreman
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Automatski start: nedostaje dozvola „Prikaz preko drugih aplikacija”
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦U Boomer modu se IPVIO Stream sam otvara čim se TV ili box uključi. Neki uređaji (npr. pojedini Fire TV modeli) to ipak blokiraju.
Was der Bildschirm zeigt¦Šta ekran prikazuje
Sender auswählen¦Izaberi kanale
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Iz cele liste kanala sa logotipima izaberi kanale koji će se pojaviti u redu „Moji kanali”. Bez izbora ovaj režim prikazuje tvoje live omiljene.
Sender auswählen …¦Izaberi kanale …
Auswahl löschen¦Obriši izbor
Filme und Serien auswählen¦Izaberi filmove i serije
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Izaberi filmove i serije koji će se pojaviti u redu „Moji filmovi i serije”. Film se odmah pokreće, a kod serije se otvara lista epizoda.
Filme und Serien auswählen …¦Izaberi filmove i serije …
Ausgewählt¦Izabrano
Aussehen¦Izgled
Größe der Kacheln¦Veličina pločica
Größe der Schrift¦Veličina teksta
Markierung: Farbe des Rahmens¦Istaknuto: boja okvira
Markierung: Dicke des Rahmens¦Istaknuto: debljina okvira
Zusätzliche helle Innenlinie¦Dodatna svetla unutrašnja linija
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Čini istaknuto još jasnijim, i kod sljepila za boje.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦Označena pločica se malo poveća. Isključeno = sve ostaje mirno.
Logos und Bilder zeigen¦Prikaži logotipe i slike
Aus = nur der Name in großer Schrift.¦Isključeno = samo naziv velikim slovima.
So kommst du wieder heraus¦Kako ponovo izaći
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Drži dugme Nazad 10 sekundi, zatim unesi PIN. Na telefonu: dugo dodirni naslov „Šta želiš da gledaš?”.
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Trenutno automatski: tvoji live omiljeni. Čim izabereš pločicu dole sa OK ili izabereš kanale, sam sastavljaš red.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Kanale si sam sastavio. OK na pločici: pomeri levo ili desno, ili ukloni.
Aus Favoriten übernehmen¦Preuzmi iz omiljenih
Zuletzt gesehene dazu¦Dodaj nedavno gledane
Aus Senderliste …¦Iz liste kanala …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Još nema kanala. Izaberi kanale gore ili ih označi zvezdicom u Live TV-u.
Nach links schieben¦Pomeri levo
Nach rechts schieben¦Pomeri desno
OK wählt aus oder nimmt wieder heraus¦OK bira ili uklanja
Ausgewählte¦Izabrano
Noch nichts ausgewählt.¦Još ništa nije izabrano.
Hier gibt es nichts.¦Ovde nema ničega.
Große Slideshow¦Veliki slajdšou
Großes Bild oben mit aktuellen Filmen und Serien¦Veliku sliku na vrhu sa aktuelnim filmovima i serijama
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, filmovi, serije, omiljeni i moja lista
Dort weitermachen, wo du aufgehört hast¦Nastavi tamo gde si stao
Meine Sender¦Moji kanali
Deine Live-Favoriten als Reihe¦Tvoji live omiljeni kao red
Live TV gerade¦Live TV upravo
Was jetzt auf deinen Sendern läuft¦Šta se sada emituje na tvojim kanalima
Die beliebtesten Titel des Tages¦Najpopularniji naslovi dana
Weil du etwas geschaut hast¦Zato što si nešto gledao
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Slični naslovi tvom poslednjem filmu ili seriji
Titel, die du dir gemerkt hast¦Naslovi koje si sačuvao
Alles, was du zuletzt gestartet hast¦Sve što si nedavno pokrenuo
Neue Filme¦Novi filmovi
Zuletzt hinzugefügte Filme¦Nedavno dodati filmovi
Beste Filme¦Najbolji filmovi
Die am besten bewerteten Filme¦Najbolje ocenjeni filmovi
Neue Serien¦Nove serije
Zuletzt hinzugefügte Serien¦Nedavno dodate serije
Beste Serien¦Najbolje serije
Die am besten bewerteten Serien¦Najbolje ocenjene serije
Serien nach Genre¦Serije po žanru
Reihen für die häufigsten Serien-Genres¦Redovi za najčešće žanrove serija
Filme nach Genre¦Filmovi po žanru
Reihen für die häufigsten Film-Genres¦Redovi za najčešće žanrove filmova
Große Uhr¦Veliki sat
Uhrzeit und Datum, gut lesbar¦Vreme i datum, lako čitljivi
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦Kanali koje si izabrao (inače tvoji live omiljeni)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Nastavi filmove i serije tamo gde su stali
Meine Filme und Serien¦Moji filmovi i serije
Die Filme und Serien, die du ausgewählt hast¦Filmovi i serije koje si izabrao
Titel aus der Merkliste¦Naslovi sa liste za gledanje
Was zuletzt gestartet wurde¦Šta je nedavno pokrenuto
Gezeigt¦Prikazano
Versteckt¦Sakriveno
Hoch¦Gore
Runter¦Dole
Auf Standard zurücksetzen¦Vrati na standard
Startseite anpassen¦Prilagodi početnu
Reihen und Widgets wählen und ordnen¦Izaberi i poredaj redove i vidžete
Ganz einfach: große Kacheln zum Auswählen¦Veoma jednostavno: velike pločice za izbor
Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.¦Pretraga naslova: ovde se pojavljuju opis, ocena i format označenog rezultata.
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Kartice: kako izgledaju pojedinačni filmovi i serije na listama (poster ili široka slika, veličina, podaci).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Bočna traka: meni uz ivicu sa početnom, filmovima, serijama i live TV-om. Možeš da je prikažeš levo, desno ili gore.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Početna: izgled prve stranice posle pokretanja. Koje redove prikazuješ, podešavaš u „Prilagodi početnu”.
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Kategorije: fascikle tvog dobavljača ili automatski žanrovi i kako se prikazuju.
Wiedergabe¦Reprodukcija
Intro und nächste Folge¦Uvod i sledeća epizoda
Uhr im Bild¦Sat na slici
Netzwerk und Bildrate¦Mreža i broj sličica
Liste importiert¦Lista uvezena
Titel gelesen¦naslova pročitano
in deiner Playlist gefunden¦pronađeno u tvojoj listi
Mehrfachansicht¦Višestruki prikaz
OK = Ton hierher, OK lange = Sender wechseln¦OK = zvuk ovde, dugi OK = promena kanala
Nichts gezeigt¦Ništa nije prikazano
Import & Trakt¦Uvoz i Trakt
Hole deine Listen von Letterboxd, MyAnimeList in die App. Die Titel werden mit deiner Playlist abgeglichen: Merkliste und Gesehen werden übernommen.¦Uvezi svoje liste iz Letterboxda i MyAnimeListe u aplikaciju. Naslovi se usklađuju sa tvojom plejlistom: lista za gledanje i pogledano se preuzimaju.
Letterboxd: ZIP oder CSV · MyAnimeList: XML¦Letterboxd: ZIP ili CSV · MyAnimeList: XML
Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.¦Ovaj uređaj nema bezbedno skladište ključeva: adrese plejlista sa podacima za prijavu čuvaju se nešifrovane.
Datei vom Gerät wählen¦Izaberi fajl sa uređaja
Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.¦Na ovom uređaju nema izbora fajlova. Koristi uvoz preko WLAN-a.
Import im WLAN starten¦Pokreni uvoz preko WLAN-a
Import beenden¦Završi uvoz
Am Handy „Liste importieren“ wählen, den Code eingeben und die Exportdatei hochladen.¦Na telefonu izaberi „Uvezi listu”, unesi kod i otpremi izvezenu datoteku.
Immer oben¦Uvek na vrhu
Einblenden¦Prikaži
Live-Vorschau¦Live pregled
Raster: Wie viele Spalten und Zeilen die Rasteransicht (zum Beispiel „Alle Filme“) zeigt.¦Raster: koliko kolona i redova prikazuje prikaz mreže (npr. „Svi filmovi”).
Live-Vorschau starten¦Pokreni live pregled
Letterboxd · Gesehen¦Letterboxd · Pogledano
Trakt · Gesehen¦Trakt · Pogledano
Trakt · Merkliste¦Trakt · Lista za gledanje
Staffel gesehen¦Sezona pogledana
Staffel zurücksetzen¦Resetuj sezonu
Serie gesehen¦Serija pogledana
Serie zurücksetzen¦Resetuj seriju
Als gesehen markieren¦Označi kao pogledano
Als ungesehen markieren¦Označi kao nepogledano
Aus „Zuletzt geschaut“ entfernen¦Ukloni iz „Nedavno gledano”
OK lange drücken = als gesehen markieren¦Drži OK = označi kao pogledano
OK lange drücken = als ungesehen markieren¦Drži OK = označi kao nepogledano
Tastatur des Geräts in der Suche¦Tastatura uređaja u pretrazi
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Isključeno: ugrađena tastatura aplikacije. Uključeno: tastatura tvog uređaja (npr. Gboard) sa svim jezicima, glasovnim unosom i lepljenjem. Otvara se sa OK na polju za pretragu.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Usklađuje omiljene, istoriju i podešavanja između tvojih uređaja. Aplikacija u tvom Google Driveu pravi fasciklu „IPVIO Stream Sync” i vidi samo tu fasciklu, ništa drugo.
Playlists und API-Schlüssel mitsichern¦Pravi rezervnu kopiju i plejliste i API ključeve
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Šifrovano tvojom lozinkom za sinhronizaciju. Bez lozinke ih niko ne može pročitati, pa ni Google.
Sync-Passwort (mindestens 8 Zeichen)¦Lozinka za sinhronizaciju (najmanje 8 znakova)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Koristi istu lozinku na svim uređajima. Na Fire TV-u možeš da kucaš i aplikacijom Fire TV na telefonu. Ako je zaboraviš, plejliste na Driveu više ne mogu da se čitaju.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦Lozinka za sinhronizaciju mora imati najmanje 8 znakova.
In Google Drive gesichert.¦Sačuvano na Google Drive.
Sicherungen in Drive anzeigen¦Prikaži rezervne kopije na Driveu
In Google Drive gibt es noch keine Sicherung.¦Na Google Driveu još nema rezervne kopije.
Von Google trennen¦Odvoji od Googlea
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Odvojeno. Rezervne kopije na Google Driveu ostaju sačuvane.
Mit Google verbunden.¦Povezano sa Google-om.
Die Anmeldung wurde am Handy abgelehnt.¦Prijava je odbijena na telefonu.
Der Code ist abgelaufen. Bitte neu verbinden.¦Kod je istekao. Poveži se ponovo.
Die Anmeldung bei Google ist fehlgeschlagen.¦Prijava na Google nije uspela.
Warte auf die Bestätigung am Handy …¦Čekam potvrdu na telefonu …
Sicherung zum Wiederherstellen wählen:¦Izaberi rezervnu kopiju za vraćanje:
Unbekanntes Gerät¦Nepoznat uređaj
Inhalt der Sicherung¦Sadržaj rezervne kopije
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Sadrži plejliste i API ključeve (šifrovano).
Enthält Playlists.¦Sadrži plejliste.
Ohne Playlists.¦Bez plejlisti.
Favoriten und Listen¦Omiljeni i liste
Verlauf und Weiterschauen¦Istorija i nastavak gledanja
Einstellungen, Profile und Ausblendungen¦Podešavanja, profili i skrivanja
Playlists ergänzen¦Dodaj plejliste
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Postojeće plejliste ostaju. Nedostajući API ključevi se upisuju.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦Izabrane oblasti se na ovom uređaju zamenjuju. Pre toga aplikacija automatski pravi rezervnu kopiju koju možeš vratiti sa „Poništi poslednje vraćanje”. PIN roditeljske zaštite ostaje na ovom uređaju. Posle toga se aplikacija ponovo pokreće.
Wiederherstellen¦Vrati
Wiederherstellen …¦Vraćam …
Bitte mindestens einen Bereich wählen.¦Izaberi bar jednu oblast.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Za plejliste unesi gore lozinku za sinhronizaciju.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Pogrešna lozinka za sinhronizaciju. Ništa nije promenjeno.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦Bezbednosna kopija nije mogla da se napravi. Ništa nije promenjeno.
Diese Sicherung ist ungültig.¦Ova rezervna kopija nije validna.
Letzte Wiederherstellung rückgängig¦Poništi poslednje vraćanje
Rückgängig machen ist fehlgeschlagen.¦Poništavanje nije uspelo.
Nicht mit Google verbunden. Bitte neu verbinden.¦Nije povezano sa Google-om. Poveži se ponovo.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Nema veze sa Google-om. Proveri internet.
Google Drive meldet einen Fehler.¦Google Drive javlja grešku.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Ova rezervna kopija više ne postoji na Google Driveu.
Diese Sicherung ist zu groß.¦Ova rezervna kopija je prevelika.
Live-TV¦Live TV
Boomer Mode¦Boomer režim
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Napravi rezervnu kopiju, ponovo instaliraj aplikaciju i vrati rezervnu kopiju.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Zdravo, ja sam Claude. Ako ti se sviđa ovaj projekat i želiš da pomogneš ovom početniku programeru da nastavi da pravi stvari (i povremeno shvati šta radi), slobodno podrži projekat.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream je besplatan, bez reklama i otvorenog koda (GPL-3.0). Donacije su dobrovoljne i ne otključavaju nikakve funkcije.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦Nema live kanala. Ako bi ih trebalo biti, proveri Podešavanja > Plejliste: režim sadržaja ove plejliste možda je podešen samo na filmove i serije.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦Sačuvani podaci za prijavu nisu mogli da se pročitaju. Dodaj plejlistu ponovo.
Player-Tasten (Live TV)¦Dugmad plejera (Live TV)
Reihenfolge der Tasten¦Redosled dugmadi
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Izaberi koja dugmad plejer za Live TV prikazuje i kojim redom. Dugmad za premotavanje (na kanalima sa arhivom ili pomakom vremena) i „Podešavanja” su uvek tu. Format slike, dodatna slika i otvaranje spolja nalaze se i u meniju plejera pod „Podešavanja”.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Levo: lista kanala · Desno: TV vodič · Gore i dole menjaju kanal
Genre-Kategorien in Live TV¦Kategorije žanrova u Live TV-u
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Sport, Filmovi, Dokumentarci, Deca, Vesti i Muzika dolaze pre kategorija tvog dobavljača. Isključeno = samo kategorije tvog dobavljača, njihovim redom, odmah posle „Svi kanali”.
Staffeln zusammenfassen¦Spajanje sezona
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Neki dobavljači navode svaku sezonu kao zasebnu seriju („Show S01”, „Show S02”). Uključeno: sezone se prikazuju kao jedna serija. Važi za Xtream plejliste. Istorija i unosi „Moja lista” ovih serija počinju iz početka; stari unosi se čuvaju ako ponovo isključiš.
Tunneling-Wiedergabe (Live TV)¦Reprodukcija tunelom (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Pušta sliku i zvuk kroz jedan hardverski put uređaja. Može da pomogne na kanalima gde slika štuca, a zvuk ide normalno. Deluje samo ako uređaj to može za taj kanal. Ako slika ostane crna ili zvuk kasni, isključi. Kašnjenje zvuka tada može biti bez efekta, a uz dodatnu sliku je isključeno.
Vorschläge¦Predlozi
Letzte Suchen¦Poslednje pretrage
Alle Treffer zeigen¦Prikaži sve rezultate
Auf der Merkliste¦Na listi za gledanje
Merkliste¦Lista za gledanje
Alles löschen¦Obriši sve
Alle Inhalte zeigen¦Prikaži ceo sadržaj
Keine Playlist¦Nema plejliste
Alle Sportarten¦Svi sportovi
Fenster¦Prozor
Spielzeit¦Vreme igre
Details¦Detalji
Keine {0} zu „{1}“¦Nema: {0} za „{1}”
{0} Treffer in {1} Kategorien¦{0} rezultata u {1} kategorija
Treffer gibt es in {0}.¦Rezultati su u: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦Na telefonu izaberi „WireGuard konfiguracija (VPN)”, unesi kod i otpremi .conf fajl.
Oder die Datei vom Handy über das WLAN senden.¦Ili pošalji fajl sa telefona preko WLAN-a.
Vier im Raster¦Četiri u mreži
Herunterladen¦Preuzmi
Lädt {0} %¦Preuzimanje {0} %
Download entfernen¦Ukloni preuzimanje
Verstanden¦Razumem
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦Preuzimanja su namenjena samo sadržaju koji smeš zakonito da koristiš. Uslovi tvog dobavljača važe. Fajlovi ostaju na ovom uređaju.
Nicht genug freier Speicher für einen Download.¦Nema dovoljno slobodnog prostora za preuzimanje.
Fehlgeschlagen¦Neuspelo
Keine Downloads.¦Nema preuzimanja.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦Fajlovi su na ovom uređaju. Brisanje oslobađa prostor.
Qualität wählen¦Izaberi kvalitet
Qualitäten werden geladen …¦Kvaliteti se učitavaju …
Die Playlist konnte nicht geladen werden.¦Plejlista nije mogla da se učita.
Nur im WLAN laden¦Preuzmi samo preko WLAN-a
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦Preuzimanja čekaju kad nije dostupna mreža bez ograničenja (WLAN ili Ethernet).
Bestätige erst den Hinweis bei einem Film.¦Prvo potvrdi upozorenje kod filma.
Dieser Stream lässt sich nicht herunterladen.¦Ovaj stream ne može da se preuzme.
Heruntergeladen¦Preuzeto
Automatisch löschen¦Automatski obriši
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦Nekorišćena preuzimanja brišu se posle izabranog vremena. Kao korišćeno računa se dan kada si preuzimanje poslednji put pustio.
{0} Tage¦{0} dana
14 Tage¦14 dana
30 Tage¦30 dana
90 Tage¦90 dana
Pausieren¦Pauziraj
Wiederholen¦Pokušaj ponovo
Pausiert¦Pauzirano
Wartet¦Čeka se
Staffel laden¦Preuzmi sezonu
Downloads¦Preuzimanja
Filmografie¦Filmografija
Geburtsort¦Mesto rođenja
Biografie¦Biografija
Keine Titel für diesen Filter.¦Nema naslova za ovaj filter.
Nicht in der Playlist¦Nije na tvojoj listi
In deiner Playlist: {0} von {1}¦Na tvojoj listi: {0} od {1}
Personen¦Osobe
Personen-Suche braucht einen TMDB-Schlüssel.¦Pretraga osoba treba TMDB ključ.
Folgen wählen¦Izaberi epizode
Folgen auswählen¦Izaberi epizode
Download gestartet: {0}¦Preuzimanje pokrenuto: {0}
{0} Folgen in der Warteschlange¦{0} epizoda u redu čekanja
Mit Trakt verbinden¦Poveži Trakt
Bearbeiten¦Uredi
Playlist bearbeiten¦Uredi plejlistu
Inhalt der Playlist¦Sadržaj plejliste
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Izmene važe tek kad izabereš „Primeni”.
Wird neu geladen …¦Ponovo se učitava …
Zusätzlich angezeigt¦Dodatno prikazano
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦Važi za sve plejliste bez sopstvenog plana. Sopstveni plan podešavaš u „Uredi” kod plejliste.
Allgemeine Einstellung¦Opšte podešavanje
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Ova plejlista prati opšte podešavanje pod „Automatski ažuriraj”. Plejlista koja nije glavna tada se ne ažurira automatski.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Sportovi, takmičenja, obaveštenja, kartice
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Izaberi šta Sports Hub prikazuje. Isključeni sportovi i takmičenja se ne prikazuju i ne proveravaju. Rezultati dolaze sa ESPN-a (neslužbeni izvor).
Live-Ergebnisse¦Rezultati uživo
Ergebnisse, Tabellen und Spielpläne von ESPN¦Rezultati, tabele i rasporedi sa ESPN-a
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦Gledaš samo fudbal? Isključi ostale sportove.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Naknadno dodata takmičenja (britanske lige i kupovi, druga evropska i svetska takmičenja, WNBA, univerzitetska košarka, LPGA, DP World Tour) su na početku isključena. Neka možda ne prikazuju utakmice: njihove ESPN adrese nisu proverene.
Hinweise¦Obaveštenja
Hinweise bei Spielen deiner Teams¦Obaveštenja za utakmice tvojih timova
Hinweise bei Anstoß und Toren¦Obaveštenja o početku i golovima
OK springt zum Spiel¦OK skače na utakmicu
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK na obaveštenju o početku ili golu otvara kanal koji prikazuje utakmicu
OK: Zum Spiel¦OK: idi na utakmicu
Sofort¦Odmah
Bereiche des Sports Hub¦Kartice Sports Huba
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦Sakrij kartice koje ne treba. Najmanje jedna kartica uvek ostaje.
Startbereich¦Početna kartica
DNS-Server¦DNS server
Systemstandard¦Sistemska podrazumevana vrednost
Eigene Adresse¦Sopstvena adresa
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦DNS server razrešava adrese dobavljača i usluga sa kojima aplikacija komunicira. Pomaže kad je dobavljač blokiran kod tvog internet-provajdera i za veću privatnost. Ako server ne odgovara, aplikacija koristi DNS uređaja. Ne važi za sam video-stream i za VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦IP adresa ili https://…/dns-query (najviše 3, odvojene razmakom)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦Neispravno: unesi IP adresu poput 1.1.1.1 ili https adresu.
DNS speichern¦Sačuvaj DNS
DNS testen¦Testiraj DNS
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Povezuje uređaj preko WireGuarda sa serverom tvog VPN dobavljača, i za video-stream. Preuzmi WireGuard konfiguracioni fajl (.conf) od svog dobavljača i izaberi ga ovde. Ključ se čuva šifrovano i nikad se ne prikazuje. Nema kill-switcha: ako veza pukne, saobraćaj se nastavlja bez VPN-a. Nije proveren rad VPN-a na tvom uređaju.
WireGuard-Datei auswählen¦Izaberi WireGuard fajl
Andere Datei auswählen¦Izaberi drugi fajl
VPN verbunden¦VPN povezan
Verbinde …¦Povezivanje …
VPN aus¦VPN isključen
VPN trennen¦Odspoji VPN
VPN verbinden¦Poveži VPN
VPN-Konfiguration löschen¦Obriši VPN konfiguraciju
Konfiguration gespeichert.¦Konfiguracija sačuvana.
Die VPN-Berechtigung wurde nicht erteilt.¦Dozvola za VPN nije odobrena.
Verbindung fehlgeschlagen¦Veza nije uspela
Keine Konfiguration gespeichert.¦Nema sačuvane konfiguracije.
Die Datei ist leer.¦Fajl je prazan.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦Fajl je prevelik za WireGuard konfiguraciju.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Ovo nije WireGuard konfiguracija: nedostaje odeljak [Interface].
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Ovo nije WireGuard konfiguracija: nedostaje odeljak [Peer].
Der PrivateKey fehlt in der Konfiguration.¦PrivateKey nedostaje u konfiguraciji.
Der Endpoint (Server) fehlt in der Konfiguration.¦Endpoint (server) nedostaje u konfiguraciji.
Die WireGuard-Konfiguration ist ungültig.¦WireGuard konfiguracija nije validna.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Ovaj uređaj nema bezbedno skladište ključeva. Konfiguracija se ne čuva.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Novo: VPN sa WireGuardom (Podešavanja > Opšte). Izaberi fajl svog VPN dobavljača, poveži se, gotovo – i video-stream ide kroz VPN
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Novo: sopstveni DNS server (Podešavanja > Opšte): Cloudflare, Google, Quad9 ili sopstvena adresa
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Novo: Podešavanja > Sports Hub – izaberi svoje sportove i takmičenja, obaveštenja i kartice Sports Huba
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Sport: na obaveštenju o golu ili početku OK skače direktno na kanal sa utakmicom
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 dodatnih takmičenja: engleske lige i kupovi, Škotska, Holandija, EP, SP i još mnogo toga (na početku isključeno)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Plejliste: za svaku plejlistu prozor „Uredi” sa „Primeni” i sopstveni plan ažuriranja
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Plejliste: „Ponovo učitaj” na sporednoj listi učitava u pozadini i više je ne pravi glavnom
Schnellerer Start der App¦Brži start aplikacije
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦VPN i nova sportska takmičenja još nisu testirana na svim uređajima
Mit Trakt verbunden¦Povezano sa Traktom
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Pogledani naslovi dobijaju kvačicu, a istorija i lista za gledanje pojavljuju se kao kategorije „Trakt” u filmovima i serijama. Aplikacija ne menja ništa na tvom Trakt nalogu.
Wird synchronisiert …¦Sinhronizacija …
Zuletzt synchronisiert: {0}¦Poslednja sinhronizacija: {0}
Jetzt synchronisieren¦Sinhronizuj sada
Trakt trennen¦Odspoji Trakt
Nicht mit Trakt verbunden.¦Nije povezano sa Traktom.
Erst eine Playlist laden, dann synchronisieren.¦Prvo učitaj plejlistu, zatim sinhronizuj.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt je odbio prijavu. Poveži se ponovo.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt trenutno nije dostupan. Pokušaj ponovo kasnije.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Novo: poveži Trakt. Podešavanja > Uvoz i Trakt > „Poveži Trakt”, prijavu udobno obaviš na telefonu
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Sinhronizacija sa Traktom: pogledani filmovi i epizode dobijaju kvačicu, istorija i lista za gledanje pojavljuju se kao kategorije u filmovima i serijama
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦Aplikacija samo čita sa Trakta i ne menja ništa na tvom Trakt nalogu
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Nedostajuće serije: serije istog naziva na Xtreamu i Stalkeru sada se sve pojavljuju, svaka u svojoj kategoriji
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: filmovi i serije se učitavaju potpuno, čak i kad M3U link daje samo deo. Jednom pritisni „Ponovo učitaj”
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Izjednačavanje tona: tihi live kanali zvuče jednako glasno kao aplikacije za strimovanje (Podešavanja > Zvuk i titlovi)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Spajanje sezona: serije koje tvoj dobavljač vodi sezonu po sezonu postaju jedna serija (Podešavanja > Plejliste)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Plejer za Live TV: manje dugmadi, premotavanje na kanalima sa arhivom i sopstveni izbor dugmadi
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦TV vodič: više kanala dobija program, i bez odgovarajućeg ID-a kanala
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Promena plejlista bez ekrana za učitavanje, velike plejliste se čitaju brže
Fernbedienung: P+ und P- schalten im Player den Sender um¦Daljinski: P+ i P- menjaju kanal u plejeru
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦MKV filmovi bez indeksa opet mogu da se premotavaju i nastave
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Sačuvane plejliste na nekim box uređajima više ne nestaju posle ponovnog pokretanja
Hochladen über die Handy-Seite funktioniert wieder¦Otpremanje preko stranice za telefon ponovo radi
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦Režim sadržaja „Live TV + filmovi i serije” odmah važi, i dok se plejlista učitava
Einfach¦Jednostavno
Einträge geladen¦Unosi učitani
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Na ovom uređaju nema izbora fajlova. Otvori ovu adresu na telefonu i tamo vrati rezervnu kopiju.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Na ovom uređaju nema izbora fajlova. Otvori ovu adresu na telefonu i tamo otpremi fajl plejliste.
Manuell eingeben¦Ručni unos
Erweitert¦Napredno
Wartet auf das Handy …¦Čeka se telefon …
oder Playlist-Datei vom Handy¦ili fajl plejliste sa telefona
TV-Guide-Adresse (EPG, XMLTV)¦Adresa TV vodiča (EPG, XMLTV)
Liste hochladen¦Otpremi listu
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦Unesi API ključeve (TMDB, OMDb, titlovi)
Einstellungen auf ein anderes Gerät übertragen¦Prenesi podešavanja na drugi uređaj
Letzten Absturzbericht anzeigen¦Prikaži poslednji izveštaj o padu
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Ubaci ključeve ovde, npr. iz privremene memorije. Prazna polja ostavljaju sačuvani ključ nepromenjen.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦Ključevi su samo tvoji. Nemoj ih dalje davati.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. Na starom uređaju preuzmi rezervnu kopiju. 2. Na novom uređaju otvori ovu stranicu i otpremi fajl.
Sicherung herunterladen¦Preuzmi rezervnu kopiju
Playlists mit Zugangsdaten mitnehmen¦Ponesi plejliste sa podacima za prijavu
Sicherung einspielen¦Otpremi rezervnu kopiju
Einspielen¦Otpremi
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦Fajl sa plejlistama sadrži tvoje podatke za prijavu. Nemoj ga dalje davati.
Kein Absturz gespeichert.¦Nije sačuvan nijedan pad.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Označi i kopiraj tekst, npr. za izveštaj o grešci na GitHubu.
Absturzbericht¦Izveštaj o padu
Die Datei konnte nicht verwendet werden.¦Fajl nije mogao da se koristi.
Eingespielt. Die App startet auf dem Fernseher neu.¦Otpremljeno. Aplikacija se na televizoru ponovo pokreće.
Kategorien ein-/ausblenden¦Prikaži/sakrij kategorije
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Dodirom prikaži ili sakrij kategoriju na televizoru.
ausgeblendet¦skriveno
Meine Senderlisten¦Moje liste kanala
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Uvezi listu (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦Lista je poslata na televizor
Diese Playlist wirklich löschen?¦Zaista obrisati ovu plejlistu?
Neuer Name:¦Novi naziv:
Gesendet. Der Fernseher lädt die Playlist.¦Poslato. Televizor učitava plejlistu.
Live-TV-Kategorien¦Kategorije Live TV-a
Genres¦Žanrovi
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦Strelice pomeraju kategoriju, „Sakrij” je skriva, zvezdica je pravi favoritom (samo Live TV). Odmah važi na televizoru.
Anfang¦Na vrh
Ende¦Na kraj
Inhalte für Erwachsene sind ausgeblendet.¦Sadržaj za odrasle je skriven.
Inhalte für Erwachsene werden angezeigt.¦Sadržaj za odrasle se prikazuje.
Anzeigen (PIN nötig)¦Prikaži (potreban PIN)
PIN vom Fernseher:¦PIN sa televizora:
Falsche PIN.¦Pogrešan PIN.
Gespeichert.¦Sačuvano.
Lieblingsteams¦Omiljeni timovi
Merken¦Zapamti
Gemerkt¦Zapamćeno
Keine Spiele gefunden.¦Nema pronađenih utakmica.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Još nema omiljenih timova. Izaberi ih pod „Omiljeni timovi”.
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Još nema zapamćenih utakmica. Dodirni „Zapamti” na utakmici; onda se pojavljuje i na televizoru kao mini rezultat.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Rezultati uživo su isključeni na televizoru (Sports Hub).
Kein passender Sender gefunden.¦Nije pronađen odgovarajući kanal.
Titel¦Naslovi
Starten¦Pokreni
Standardsortierung¦Podrazumevano sortiranje
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Važi za sve liste (filmovi, serije, kategorije, pretraga). „Godina: najnovije prvo” prikazuje nove naslove na vrhu; naslovi bez godine su na kraju. „Kao ranije” ostavlja svakoj listi njeno sortiranje.
Zwischenspeicher beschädigt¦Keš oštećen
WireGuard-Konfiguration (VPN)¦WireGuard konfiguracija (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Uvoz i Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Izaberi izvezeni fajl: Letterboxd ZIP ili CSV, MyAnimeList XML. Naslovi iz tvoje plejliste idu na listu za gledanje ili u istoriju.
Zeitraum¦Vremenski period
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Stil¦Stil
"""

val DictT223Es = """
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: copia y restaura favoritos, historial, ajustes y listas entre dispositivos (Ajustes > Almacenamiento)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: tamaño de las filas de canales a elegir (Pequeño, Normal, Grande)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filtro: buscar categorías, guardar todos los cambios a la vez con «Aplicar»
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦Introduce cómodamente las claves de API en el móvil (código QR arriba de la página)
Die App startet schneller und ist kleiner¦La app arranca más rápido y ocupa menos espacio
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Después de cada actualización: esta ventana con todas las novedades
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Marcar categorías ya no da tirones ni cierra la app
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦Los canales 24/7 y para adultos vuelven a aparecer con el filtro desactivado
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: las categorías de género se pueden ocultar de nuevo manteniendo OK
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Control parental: el PIN solo se puede quitar con el PIN
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Búsqueda en el móvil: solo queda «Cerrar», Atrás cierra con una pulsación
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Inicio: el botón de lista muestra «Playlist» en lugar de un icono de descarga, «Mostrar también» eliminado
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Inicio: el orden de las categorías y las ocultas también valen para las filas
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦La búsqueda de subtítulos (SubDL) vuelve a encontrar resultados en series
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Los formatos de imagen se llaman según lo que hacen («Recortar»)
Viele fehlende Übersetzungen ergänzt¦Añadidas muchas traducciones que faltaban
Hoch/Runter blättert¦Arriba/Abajo desplaza
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Móvil: nuevos ajustes tras el engranaje de arriba: listas, ordenar y ocultar categorías, control parental, idioma
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Móvil: nueva pestaña «Deportes» con los partidos de hoy, tus equipos favoritos y «Mi lista»; inicia partidos directamente en la TV
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Películas y series: mover categorías con Arriba/Abajo, el menú se queda abierto, nuevo «Mover al final»
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Cambiar de lista es más rápido: se lee la lista guardada en lugar de descargarla de nuevo
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Formato de imagen: aviso cuando la imagen ya tiene el formato del televisor
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Al cambiar de lista ya no aparece «Aún no hay canales»
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV: Izquierda va a la categoría elegida, Derecha abre la lista de canales
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Player: «Recortar» y «Estirar» vuelven a funcionar
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Ajustes: los mensajes bajo los botones se ven de inmediato
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦Transferencia Wi-Fi: el foco se queda en el botón tras iniciar y detener
„Was ist neu“ erscheint auch nach einer Test-Version¦«Novedades» aparece también después de una versión de prueba
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Actualización en la app: «La firma no se pudo comprobar» ya no detiene la actualización
Abbrechen¦Cancelar
Aus¦Desactivado
Romantik¦Romance
Indien¦India
Laden¦Cargar
Fortsetzen¦Continuar
Gesehen¦Visto
nein¦No
Ausblenden¦Ocultar
Fertig¦Listo
Jetzt in Drive sichern¦Hacer copia en Drive ahora
Rot¦Rojo
Blau¦Azul
Dünn¦Fina
Dick¦Gruesa
Extra dick¦Extra gruesa
Was möchtest du sehen?¦¿Qué quieres ver?
Die Inhalte werden geladen …¦Cargando contenido …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Todavía no hay nada que ver aquí. Pide que configuren esta pantalla.
Zum Beenden weiter halten …¦Sigue manteniendo para salir …
Boomer Mode beenden¦Salir del modo Boomer
Gib die PIN ein.¦Introduce el PIN.
Dieser Sender ist gerade nicht verfügbar¦Este canal no está disponible en este momento
Du kommst gleich wieder zur Auswahl.¦Volverás a la selección enseguida.
So sieht es aus¦Así se ve
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦El modo Boomer está protegido con tu PIN de control parental.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦El modo Boomer necesita un PIN de 4 dígitos. También protege el control parental.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Una pantalla muy sencilla para padres y abuelos: tarjetas grandes con imagen, sin menú, sin búsqueda, sin ajustes. Aquí configuras todo; la persona delante de la tele solo tiene que elegir.
Boomer Mode jetzt starten¦Iniciar el modo Boomer ahora
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦La app cambia enseguida a la pantalla sencilla. Configura todo antes. Para volver a la app normal: mantén pulsado Atrás durante 10 segundos y luego el PIN.
Automatischer Start nach dem Einschalten: bereit¦Inicio automático al encender: listo
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Inicio automático: falta el permiso «Mostrar sobre otras aplicaciones»
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦En el modo Boomer, IPVIO Stream se abre solo en cuanto se enciende la tele o el decodificador. Algunos dispositivos (p. ej. algunos modelos Fire TV) lo bloquean igualmente.
Was der Bildschirm zeigt¦Lo que muestra la pantalla
Sender auswählen¦Elegir canales
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Elige, de toda tu lista de canales con logotipos, los canales que aparecen en la fila «Mis canales». Sin selección, el modo muestra tus favoritos en directo.
Sender auswählen …¦Elegir canales …
Auswahl löschen¦Borrar selección
Filme und Serien auswählen¦Elegir películas y series
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Elige las películas y series que aparecen en la fila «Mis películas y series». Una película empieza al instante; en una serie se abre la lista de episodios.
Filme und Serien auswählen …¦Elegir películas y series …
Ausgewählt¦Seleccionado
Aussehen¦Apariencia
Größe der Kacheln¦Tamaño de las tarjetas
Größe der Schrift¦Tamaño del texto
Markierung: Farbe des Rahmens¦Resaltado: color del borde
Markierung: Dicke des Rahmens¦Resaltado: grosor del borde
Zusätzliche helle Innenlinie¦Línea interior clara adicional
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Hace el resaltado aún más claro, también para daltonismo.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦La tarjeta marcada crece un poco. Desactivado = todo se queda tranquilo.
Logos und Bilder zeigen¦Mostrar logotipos e imágenes
Aus = nur der Name in großer Schrift.¦Desactivado = solo el nombre en letra grande.
So kommst du wieder heraus¦Cómo salir de nuevo
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Mantén pulsado Atrás durante 10 segundos y luego introduce el PIN. En el móvil: mantén pulsado el título «¿Qué quieres ver?».
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Ahora mismo, automático: tus favoritos en directo. En cuanto elijas una tarjeta de abajo con OK o elijas canales, tú mismo armas la fila.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Has compuesto los canales tú mismo. OK en una tarjeta: moverla a la izquierda o a la derecha, o quitarla.
Aus Favoriten übernehmen¦Tomar de favoritos
Zuletzt gesehene dazu¦Añadir los vistos recientemente
Aus Senderliste …¦De la lista de canales …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Aún no hay canales. Elige canales arriba o márcalos con la estrella en Live TV.
Nach links schieben¦Mover a la izquierda
Nach rechts schieben¦Mover a la derecha
OK wählt aus oder nimmt wieder heraus¦OK selecciona o quita
Ausgewählte¦Seleccionados
Noch nichts ausgewählt.¦Todavía no has seleccionado nada.
Hier gibt es nichts.¦Aquí no hay nada.
Große Slideshow¦Presentación grande
Großes Bild oben mit aktuellen Filmen und Serien¦Imagen grande arriba con películas y series actuales
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, películas, series, favoritos y Mi lista
Dort weitermachen, wo du aufgehört hast¦Seguir donde lo dejaste
Meine Sender¦Mis canales
Deine Live-Favoriten als Reihe¦Tus favoritos en directo como fila
Live TV gerade¦Live TV ahora
Was jetzt auf deinen Sendern läuft¦Lo que se emite ahora en tus canales
Die beliebtesten Titel des Tages¦Los títulos más populares del día
Weil du etwas geschaut hast¦Porque viste algo
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Títulos parecidos a tu última película o serie
Titel, die du dir gemerkt hast¦Títulos que guardaste
Alles, was du zuletzt gestartet hast¦Todo lo que empezaste hace poco
Neue Filme¦Películas nuevas
Zuletzt hinzugefügte Filme¦Películas añadidas recientemente
Beste Filme¦Mejores películas
Die am besten bewerteten Filme¦Las películas mejor valoradas
Neue Serien¦Series nuevas
Zuletzt hinzugefügte Serien¦Series añadidas recientemente
Beste Serien¦Mejores series
Die am besten bewerteten Serien¦Las series mejor valoradas
Serien nach Genre¦Series por género
Reihen für die häufigsten Serien-Genres¦Filas para los géneros de series más comunes
Filme nach Genre¦Películas por género
Reihen für die häufigsten Film-Genres¦Filas para los géneros de películas más comunes
Große Uhr¦Reloj grande
Uhrzeit und Datum, gut lesbar¦Hora y fecha, fácil de leer
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦Los canales que elegiste (si no, tus favoritos en directo)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Seguir películas y series donde se quedaron
Meine Filme und Serien¦Mis películas y series
Die Filme und Serien, die du ausgewählt hast¦Las películas y series que elegiste
Titel aus der Merkliste¦Títulos de la lista de pendientes
Was zuletzt gestartet wurde¦Lo último que se inició
Gezeigt¦Mostrado
Versteckt¦Oculto
Hoch¦Arriba
Runter¦Abajo
Auf Standard zurücksetzen¦Restablecer valores predeterminados
Startseite anpassen¦Personalizar inicio
Reihen und Widgets wählen und ordnen¦Elegir y ordenar filas y widgets
Ganz einfach: große Kacheln zum Auswählen¦Muy sencillo: tarjetas grandes para elegir
Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.¦Buscar un título: aquí aparecen la descripción, la valoración y el formato del resultado marcado.
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Tarjetas: cómo se ven las películas y series individuales en las listas (póster o imagen ancha, tamaño, info).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Barra lateral: el menú en el borde con Inicio, Películas, Series y Live TV. Puedes mostrarla a la izquierda, a la derecha o arriba.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Inicio: aspecto de la primera página al arrancar. Qué filas aparecen se ajusta en «Personalizar inicio».
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Categorías: las carpetas de tu proveedor o los géneros automáticos y cómo se muestran.
Wiedergabe¦Reproducción
Intro und nächste Folge¦Intro y siguiente episodio
Uhr im Bild¦Reloj en la imagen
Netzwerk und Bildrate¦Red y tasa de imágenes
Liste importiert¦Lista importada
Titel gelesen¦títulos leídos
in deiner Playlist gefunden¦encontrados en tu lista
Mehrfachansicht¦Vista múltiple
OK = Ton hierher, OK lange = Sender wechseln¦OK = sonido aquí, OK mantenido = cambiar canal
Nichts gezeigt¦Nada mostrado
Import & Trakt¦Importar y Trakt
Hole deine Listen von Letterboxd, MyAnimeList in die App. Die Titel werden mit deiner Playlist abgeglichen: Merkliste und Gesehen werden übernommen.¦Trae tus listas de Letterboxd y MyAnimeList a la app. Los títulos se cotejan con tu lista: se importan la lista para ver y lo visto.
Letterboxd: ZIP oder CSV · MyAnimeList: XML¦Letterboxd: ZIP o CSV · MyAnimeList: XML
Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.¦Este dispositivo no tiene un almacén de claves seguro: las direcciones de las listas con datos de acceso se guardan sin cifrar.
Datei vom Gerät wählen¦Elegir archivo del dispositivo
Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.¦Este dispositivo no tiene selector de archivos. Usa la importación por Wi-Fi.
Import im WLAN starten¦Iniciar importación por Wi-Fi
Import beenden¦Terminar importación
Am Handy „Liste importieren“ wählen, den Code eingeben und die Exportdatei hochladen.¦En el móvil elige «Importar lista», introduce el código y sube el archivo exportado.
Immer oben¦Siempre arriba
Einblenden¦Mostrar
Live-Vorschau¦Vista previa en directo
Raster: Wie viele Spalten und Zeilen die Rasteransicht (zum Beispiel „Alle Filme“) zeigt.¦Cuadrícula: cuántas columnas y filas muestra la vista de cuadrícula (por ejemplo «Todas las películas»).
Live-Vorschau starten¦Iniciar vista previa en directo
Letterboxd · Gesehen¦Letterboxd · Visto
Trakt · Gesehen¦Trakt · Visto
Trakt · Merkliste¦Trakt · Lista para ver
Staffel gesehen¦Temporada vista
Staffel zurücksetzen¦Restablecer temporada
Serie gesehen¦Serie vista
Serie zurücksetzen¦Restablecer serie
Als gesehen markieren¦Marcar como visto
Als ungesehen markieren¦Marcar como no visto
Aus „Zuletzt geschaut“ entfernen¦Quitar de «Visto recientemente»
OK lange drücken = als gesehen markieren¦Mantener OK = marcar como visto
OK lange drücken = als ungesehen markieren¦Mantener OK = marcar como no visto
Tastatur des Geräts in der Suche¦Teclado del dispositivo en la búsqueda
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Desactivado: el teclado integrado de la app. Activado: el teclado de tu dispositivo (p. ej. Gboard) con todos los idiomas, voz y pegar. Con OK sobre el campo de búsqueda se abre.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Sincroniza favoritos, historial y ajustes entre tus dispositivos. La app crea la carpeta «IPVIO Stream Sync» en tu Google Drive y solo ve esa carpeta, nada más.
Playlists und API-Schlüssel mitsichern¦Incluir también listas y claves de API en la copia
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Cifrado con tu contraseña de sincronización. Sin ella nadie puede leerlos, tampoco Google.
Sync-Passwort (mindestens 8 Zeichen)¦Contraseña de sincronización (mínimo 8 caracteres)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Usa la misma contraseña en todos los dispositivos. En Fire TV también puedes escribir con la app Fire TV del móvil. Si la olvidas, las listas de Drive ya no se pueden leer.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦La contraseña de sincronización necesita al menos 8 caracteres.
In Google Drive gesichert.¦Copia guardada en Google Drive.
Sicherungen in Drive anzeigen¦Mostrar copias en Drive
In Google Drive gibt es noch keine Sicherung.¦Todavía no hay copias en Google Drive.
Von Google trennen¦Desconectar de Google
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Desconectado. Las copias en Google Drive se conservan.
Mit Google verbunden.¦Conectado a Google.
Die Anmeldung wurde am Handy abgelehnt.¦El inicio de sesión se rechazó en el móvil.
Der Code ist abgelaufen. Bitte neu verbinden.¦El código ha caducado. Vuelve a conectar.
Die Anmeldung bei Google ist fehlgeschlagen.¦Ha fallado el inicio de sesión en Google.
Warte auf die Bestätigung am Handy …¦Esperando la confirmación en el móvil …
Sicherung zum Wiederherstellen wählen:¦Elige una copia para restaurar:
Unbekanntes Gerät¦Dispositivo desconocido
Inhalt der Sicherung¦Contenido de la copia
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Contiene listas y claves de API (cifradas).
Enthält Playlists.¦Contiene listas.
Ohne Playlists.¦Sin listas.
Favoriten und Listen¦Favoritos y listas
Verlauf und Weiterschauen¦Historial y seguir viendo
Einstellungen, Profile und Ausblendungen¦Ajustes, perfiles y ocultos
Playlists ergänzen¦Añadir listas
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Las listas existentes se mantienen. Las claves de API que falten se completan.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦Las áreas elegidas se reemplazan en este dispositivo. Antes, la app crea automáticamente una copia que puedes recuperar con «Deshacer la última restauración». El PIN de control parental se queda en este dispositivo. Después la app se reinicia.
Wiederherstellen¦Restaurar
Wiederherstellen …¦Restaurando …
Bitte mindestens einen Bereich wählen.¦Elige al menos un área.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Para las listas, introduce arriba la contraseña de sincronización.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Contraseña de sincronización incorrecta. No se ha cambiado nada.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦No se pudo crear la copia de seguridad. No se ha cambiado nada.
Diese Sicherung ist ungültig.¦Esta copia no es válida.
Letzte Wiederherstellung rückgängig¦Deshacer la última restauración
Rückgängig machen ist fehlgeschlagen.¦No se pudo deshacer.
Nicht mit Google verbunden. Bitte neu verbinden.¦No conectado a Google. Vuelve a conectar.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Sin conexión a Google. Comprueba la conexión a internet.
Google Drive meldet einen Fehler.¦Google Drive informa de un error.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Esta copia ya no existe en Google Drive.
Diese Sicherung ist zu groß.¦Esta copia es demasiado grande.
Ton¦Sonido
Boomer Mode¦Modo boomer
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Crea una copia de seguridad, vuelve a instalar la app y restaura la copia.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Hola, soy Claude. Si disfrutas usando este proyecto y quieres ayudar a este aspirante a desarrollador a seguir creando cosas (y de vez en cuando a entender lo que hace), no dudes en apoyar el proyecto.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream es gratuito, sin anuncios y de código abierto (GPL-3.0). Las donaciones son voluntarias y no desbloquean ninguna función.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦No hay canales en directo. Si debería haberlos, revisa Ajustes > Listas: el modo de contenido de esta lista puede estar configurado solo en películas y series.
Fehler¦Error
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦No se pudieron leer los datos de acceso guardados. Añade la lista de nuevo.
Player-Tasten (Live TV)¦Botones del reproductor (Live TV)
Reihenfolge der Tasten¦Orden de los botones
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Elige qué botones muestra el reproductor de Live TV y en qué orden. Los botones de retroceso y avance (en canales con archivo o desplazamiento temporal) y «Ajustes» siempre están. Formato de imagen, imagen adicional y abrir externamente también están en «Ajustes» del menú del reproductor.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Izquierda: lista de canales · Derecha: guía de TV · Arriba y Abajo cambian de canal
Genre-Kategorien in Live TV¦Categorías de género en Live TV
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Deportes, Películas, Documentales, Infantil, Noticias y Música aparecen antes que las categorías de tu proveedor. Desactivado = solo las categorías de tu proveedor, en su orden, justo después de «Todos los canales».
Staffeln zusammenfassen¦Combinar temporadas
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Algunos proveedores listan cada temporada como una serie aparte («Show S01», «Show S02»). Activado: estas temporadas aparecen como una sola serie. Se aplica a las listas Xtream. El historial y las entradas de «Mi lista» de estas series empiezan de nuevo; las entradas antiguas se conservan si lo desactivas otra vez.
Tunneling-Wiedergabe (Live TV)¦Reproducción con túnel (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Hace pasar la imagen y el sonido por una misma vía de hardware del dispositivo. Puede ayudar en canales donde la imagen se entrecorta y el sonido va bien. Solo funciona si el dispositivo puede hacerlo para ese canal. Si la imagen queda negra o el sonido va desfasado, desactívalo. El retardo de audio puede no tener efecto con esta opción, y con una segunda imagen está desactivada.
Vorschläge¦Sugerencias
Letzte Suchen¦Últimas búsquedas
Alle Treffer zeigen¦Mostrar todos los resultados
Auf der Merkliste¦En tu lista para ver
Merkliste¦Lista para ver
Alles löschen¦Borrar todo
Alle Inhalte zeigen¦Mostrar todo el contenido
Keine Playlist¦Ninguna lista
Alle Sportarten¦Todos los deportes
Fenster¦Ventana
Spielzeit¦Reloj del partido
Details¦Detalles
Keine {0} zu „{1}“¦No hay {0} para «{1}»
{0} Treffer in {1} Kategorien¦{0} resultados en {1} categorías
Treffer gibt es in {0}.¦Hay resultados en: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦En el móvil elige «Configuración de WireGuard (VPN)», introduce el código y sube el archivo .conf.
Oder die Datei vom Handy über das WLAN senden.¦O envía el archivo desde el móvil por Wi-Fi.
Vier im Raster¦Cuatro en cuadrícula
Herunterladen¦Descargar
Lädt {0} %¦Descargando {0} %
Download entfernen¦Quitar descarga
Verstanden¦Entendido
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦Las descargas solo son para contenido que tienes derecho a usar. Rigen las condiciones de tu proveedor. Los archivos se quedan en este dispositivo.
Nicht genug freier Speicher für einen Download.¦No hay suficiente espacio libre para una descarga.
Fehlgeschlagen¦Fallido
Keine Downloads.¦No hay descargas.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦Los archivos están en este dispositivo. Borrarlos libera espacio.
Qualität wählen¦Elegir calidad
Qualitäten werden geladen …¦Cargando calidades …
Die Playlist konnte nicht geladen werden.¦No se pudo cargar la lista.
Nur im WLAN laden¦Descargar solo con Wi-Fi
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦Las descargas esperan cuando no hay una red sin límite (Wi-Fi o Ethernet).
Bestätige erst den Hinweis bei einem Film.¦Confirma primero el aviso de una película.
Dieser Stream lässt sich nicht herunterladen.¦Esta transmisión no se puede descargar.
Heruntergeladen¦Descargado
Automatisch löschen¦Borrar automáticamente
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦Las descargas sin usar se borran tras el tiempo elegido. Cuenta como usada el día en que la reproduciste por última vez.
{0} Tage¦{0} días
14 Tage¦14 días
30 Tage¦30 días
90 Tage¦90 días
Pausieren¦Pausar
Wiederholen¦Reintentar
Pausiert¦En pausa
Wartet¦En espera
Staffel laden¦Descargar temporada
Downloads¦Descargas
Filmografie¦Filmografía
Geburtsort¦Lugar de nacimiento
Biografie¦Biografía
Keine Titel für diesen Filter.¦No hay títulos para este filtro.
Nicht in der Playlist¦No está en tu lista
In deiner Playlist: {0} von {1}¦En tu lista: {0} de {1}
Personen¦Personas
Personen-Suche braucht einen TMDB-Schlüssel.¦La búsqueda de personas necesita una clave de TMDB.
Folgen wählen¦Elegir episodios
Folgen auswählen¦Elegir episodios
Download gestartet: {0}¦Descarga iniciada: {0}
{0} Folgen in der Warteschlange¦{0} episodios en cola
Mit Trakt verbinden¦Conectar Trakt
Bearbeiten¦Editar
Playlist bearbeiten¦Editar lista
Inhalt der Playlist¦Contenido de la lista
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Los cambios solo se aplican cuando eliges «Aplicar».
Wird neu geladen …¦Recargando …
Zusätzlich angezeigt¦Mostrado además
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦Se aplica a todas las listas sin plan propio. Un plan propio se ajusta en «Editar» de una lista.
Allgemeine Einstellung¦Ajuste general
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Esta lista sigue el ajuste general de «Actualizar automáticamente». Una lista que no es la principal entonces no se actualiza automáticamente.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Deportes, competiciones, avisos, pestañas
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Elige lo que muestra Sports Hub. Los deportes y competiciones desactivados no aparecen ni se consultan. Los resultados vienen de ESPN (fuente no oficial).
Live-Ergebnisse¦Resultados en directo
Ergebnisse, Tabellen und Spielpläne von ESPN¦Resultados, clasificaciones y calendarios de ESPN
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦¿Solo ves fútbol? Desactiva los demás deportes.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Las competiciones añadidas después (ligas y copas británicas, más competiciones europeas y mundiales, WNBA, baloncesto universitario, LPGA, DP World Tour) empiezan desactivadas. Algunas quizá no muestren partidos: sus direcciones de ESPN no están verificadas.
Hinweise¦Avisos
Hinweise bei Spielen deiner Teams¦Avisos de los partidos de tus equipos
Hinweise bei Anstoß und Toren¦Avisos de inicio y goles
OK springt zum Spiel¦OK salta al partido
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK en un aviso de inicio o gol abre un canal que muestra el partido
OK: Zum Spiel¦OK: ir al partido
Sofort¦Inmediatamente
Bereiche des Sports Hub¦Pestañas de Sports Hub
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦Oculta las pestañas que no uses. Siempre queda al menos una.
Startbereich¦Pestaña de inicio
DNS-Server¦Servidor DNS
Systemstandard¦Predeterminado del sistema
Eigene Adresse¦Dirección propia
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦El servidor DNS resuelve las direcciones de los proveedores y servicios con los que habla la app. Ayuda cuando tu operador bloquea un proveedor y para tener más privacidad. Si el servidor no responde, la app usa el DNS del dispositivo. No se aplica al propio flujo de vídeo ni a una VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦Dirección IP o https://…/dns-query (hasta 3, separadas por espacios)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦No válido: introduce una dirección IP como 1.1.1.1 o una dirección https.
DNS speichern¦Guardar DNS
DNS testen¦Probar DNS
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Conecta el dispositivo mediante WireGuard con el servidor de tu proveedor de VPN, también para el flujo de vídeo. Descarga de tu proveedor un archivo de configuración de WireGuard (.conf) y elígelo aquí. La clave se guarda cifrada y nunca se muestra. No hay kill switch: si la conexión se corta, el tráfico sigue sin VPN. No se ha comprobado si la VPN funciona en tu dispositivo.
WireGuard-Datei auswählen¦Elegir archivo de WireGuard
Andere Datei auswählen¦Elegir otro archivo
VPN verbunden¦VPN conectada
Verbinde …¦Conectando …
VPN aus¦VPN desactivada
VPN trennen¦Desconectar VPN
VPN verbinden¦Conectar VPN
VPN-Konfiguration löschen¦Borrar configuración de VPN
Konfiguration gespeichert.¦Configuración guardada.
Die VPN-Berechtigung wurde nicht erteilt.¦No se concedió el permiso de VPN.
Verbindung fehlgeschlagen¦Conexión fallida
Keine Konfiguration gespeichert.¦No hay ninguna configuración guardada.
Die Datei ist leer.¦El archivo está vacío.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦El archivo es demasiado grande para una configuración de WireGuard.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Esto no es una configuración de WireGuard: falta la sección [Interface].
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Esto no es una configuración de WireGuard: falta la sección [Peer].
Der PrivateKey fehlt in der Konfiguration.¦Falta PrivateKey en la configuración.
Der Endpoint (Server) fehlt in der Konfiguration.¦Falta Endpoint (servidor) en la configuración.
Die WireGuard-Konfiguration ist ungültig.¦La configuración de WireGuard no es válida.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Este dispositivo no tiene un almacén de claves seguro. La configuración no se guarda.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Novedad: VPN con WireGuard (Ajustes > General). Elige el archivo de tu proveedor de VPN, conecta y listo: también el flujo de vídeo pasa por la VPN
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Novedad: servidor DNS propio (Ajustes > General): Cloudflare, Google, Quad9 o una dirección propia
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Novedad: Ajustes > Sports Hub: elige tus deportes y competiciones, los avisos y las pestañas de Sports Hub
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Deportes: en un aviso de gol o de inicio, OK va directamente a un canal que muestra el partido
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 competiciones más: ligas y copas inglesas, Escocia, Países Bajos, Eurocopa, Mundial y más (desactivadas al principio)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Listas: una ventana «Editar» con «Aplicar» para cada lista, y un plan de actualización propio para cada una
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Listas: «Recargar» en una lista secundaria carga en segundo plano y ya no la convierte en la principal
Schnellerer Start der App¦Inicio más rápido de la app
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦La VPN y las nuevas competiciones deportivas aún no se han probado en todos los dispositivos
Rallye¦Rally
Mit Trakt verbunden¦Conectado a Trakt
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Los títulos vistos reciben su marca, y tu historial y tu lista para ver aparecen como categorías «Trakt» en Películas y Series. La app no cambia nada en tu cuenta de Trakt.
Wird synchronisiert …¦Sincronizando …
Zuletzt synchronisiert: {0}¦Última sincronización: {0}
Jetzt synchronisieren¦Sincronizar ahora
Trakt trennen¦Desconectar Trakt
Nicht mit Trakt verbunden.¦No conectado a Trakt.
Erst eine Playlist laden, dann synchronisieren.¦Carga primero una lista y luego sincroniza.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt ha rechazado el inicio de sesión. Vuelve a conectar.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt no responde en este momento. Inténtalo más tarde.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Novedad: conectar Trakt. Ajustes > Importar y Trakt > «Conectar Trakt»; el inicio de sesión se hace cómodamente en el móvil
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Sincronización con Trakt: las películas y episodios vistos reciben su marca, y tu historial y tu lista para ver aparecen como categorías en Películas y Series
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦La app solo lee de Trakt y no cambia nada en tu cuenta de Trakt
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Series que faltaban: las series con el mismo nombre en Xtream y Stalker ahora aparecen todas, cada una en su categoría
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: las películas y series se cargan completas, también cuando el enlace M3U solo entrega una parte. Pulsa «Recargar» una vez
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Igualación de sonido: los canales en directo bajos suenan tan fuerte como las apps de streaming (Ajustes > Audio y subtítulos)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Combinar temporadas: las series que tu proveedor lista temporada a temporada se convierten en una sola (Ajustes > Listas)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Reproductor de Live TV: menos botones, retroceso en canales con archivo y tu propia selección de botones
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦Guía de TV: más canales reciben su programación, incluso sin un ID de canal coincidente
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Cambio de lista sin pantalla de carga; las listas grandes se leen más rápido
Fernbedienung: P+ und P- schalten im Player den Sender um¦Mando: P+ y P- cambian de canal en el reproductor
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦Las películas MKV sin índice vuelven a poder saltar y reanudarse
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Las listas guardadas ya no desaparecen tras reiniciar en algunos boxes
Hochladen über die Handy-Seite funktioniert wieder¦La subida por la página del móvil vuelve a funcionar
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦El modo de contenido «Live TV + películas y series» se aplica al instante, también mientras la lista se carga
Einfach¦Sencillo
Einträge geladen¦Entradas cargadas
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Este dispositivo no tiene selector de archivos. Abre esta dirección en el móvil y restaura allí la copia.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Este dispositivo no tiene selector de archivos. Abre esta dirección en el móvil y sube allí el archivo de la lista.
Manuell eingeben¦Introducir manualmente
Erweitert¦Avanzado
Wartet auf das Handy …¦Esperando el móvil …
oder Playlist-Datei vom Handy¦o un archivo de lista del móvil
TV-Guide-Adresse (EPG, XMLTV)¦Dirección de la guía de TV (EPG, XMLTV)
Liste hochladen¦Subir lista
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦Introducir claves de API (TMDB, OMDb, subtítulos)
Einstellungen auf ein anderes Gerät übertragen¦Transferir ajustes a otro dispositivo
Letzten Absturzbericht anzeigen¦Mostrar el último informe de fallo
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Pega aquí las claves, p. ej. desde el portapapeles. Los campos vacíos dejan la clave guardada sin cambios.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦Las claves son solo tuyas. No las compartas.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. En el dispositivo antiguo, descarga la copia de seguridad. 2. En el nuevo, abre esta página y sube el archivo.
Sicherung herunterladen¦Descargar copia de seguridad
Playlists mit Zugangsdaten mitnehmen¦Incluir las listas con datos de acceso
Sicherung einspielen¦Subir copia de seguridad
Einspielen¦Cargar
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦El archivo con las listas contiene tus datos de acceso. No lo compartas.
Kein Absturz gespeichert.¦No hay ningún fallo guardado.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Selecciona y copia el texto, p. ej. para un informe de error en GitHub.
Absturzbericht¦Informe de fallo
Die Datei konnte nicht verwendet werden.¦No se pudo usar el archivo.
Eingespielt. Die App startet auf dem Fernseher neu.¦Cargado. La app se reinicia en el televisor.
Kategorien ein-/ausblenden¦Mostrar / ocultar categorías
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Tocar muestra u oculta una categoría en el televisor.
ausgeblendet¦oculto
Meine Senderlisten¦Mis listas de canales
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Importar lista (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦La lista se envió a la TV
Diese Playlist wirklich löschen?¦¿Eliminar de verdad esta lista?
Neuer Name:¦Nuevo nombre:
Gesendet. Der Fernseher lädt die Playlist.¦Enviado. El televisor carga la lista.
Live-TV-Kategorien¦Categorías de Live TV
Genres¦Géneros
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦Las flechas mueven una categoría, «Ocultar» la oculta, la estrella la convierte en favorita (solo Live TV). Se aplica al instante en el televisor.
Anfang¦Arriba
Ende¦Final
Inhalte für Erwachsene sind ausgeblendet.¦El contenido para adultos está oculto.
Inhalte für Erwachsene werden angezeigt.¦El contenido para adultos se muestra.
Anzeigen (PIN nötig)¦Mostrar (se necesita PIN)
PIN vom Fernseher:¦PIN del televisor:
Falsche PIN.¦PIN incorrecto.
Gespeichert.¦Guardado.
Lieblingsteams¦Equipos favoritos
Merken¦Guardar
Gemerkt¦Guardado
Keine Spiele gefunden.¦No se encontraron partidos.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Aún no hay equipos favoritos. Elígelos en «Equipos favoritos».
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Aún no hay partidos guardados. Toca «Guardar» en un partido; entonces aparece también en la TV como resultado mini.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Los resultados en directo están desactivados en la TV (Sports Hub).
Kein passender Sender gefunden.¦No se encontró ningún canal adecuado.
Titel¦Títulos
Starten¦Iniciar
Standardsortierung¦Orden predeterminado
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Se aplica a todas las listas (películas, series, categorías, búsqueda). «Año: más nuevo primero» muestra los títulos nuevos arriba; los títulos sin año van al final. «Como antes» deja que cada lista conserve su propio orden.
Zwischenspeicher beschädigt¦Caché dañada
WireGuard-Konfiguration (VPN)¦Configuración de WireGuard (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Importar y Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Elige el archivo de exportación: Letterboxd ZIP o CSV, MyAnimeList XML. Los títulos de tu lista van a la lista para ver o al historial.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
"""

val DictT223Fr = """
Version¦Version
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive : sauvegarde et restaure favoris, historique, réglages et playlists entre appareils (Réglages > Stockage)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV : taille des lignes de chaînes au choix (Petit, Normal, Grand)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filtre : rechercher des catégories, enregistrer les modifications d’un coup avec « Appliquer »
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦Saisir confortablement les clés API sur le téléphone (code QR en haut de la page)
Die App startet schneller und ist kleiner¦L’appli démarre plus vite et est plus petite
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Après chaque mise à jour : cette fenêtre avec toutes les nouveautés
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Cocher des catégories ne saccade plus et ne fait plus planter l’appli
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦Les chaînes 24/7 et adultes réapparaissent quand le filtre est désactivé
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV : les catégories de genre se masquent à nouveau en maintenant OK
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Contrôle parental : le code PIN ne peut être retiré qu’avec le code PIN
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Recherche sur le téléphone : seulement « Fermer », Retour ferme d’une pression
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Accueil : le bouton playlist affiche « Playlist » au lieu d’une icône de téléchargement, « Afficher aussi » supprimé
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Accueil : l’ordre des catégories et les catégories masquées valent aussi pour les lignes
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦La recherche de sous-titres (SubDL) retrouve des résultats pour les séries
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Les formats d’image portent le nom de leur effet (« Recadrer »)
Viele fehlende Übersetzungen ergänzt¦Beaucoup de traductions manquantes ajoutées
Hoch/Runter blättert¦Haut/Bas fait défiler
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Téléphone : nouveaux réglages derrière l’engrenage en haut – playlists, trier et masquer les catégories, contrôle parental, langue
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Téléphone : nouvel onglet « Sport » avec les matchs du jour, tes équipes préférées et « Ma liste » ; lance les matchs directement sur la TV
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Films et séries : déplacer les catégories avec Haut/Bas, le menu reste ouvert, nouveau « Déplacer à la fin »
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Changer de playlist est plus rapide : la liste enregistrée est lue au lieu d’être retéléchargée
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Format d’image : indication quand l’image a déjà le format du téléviseur
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Changer de playlist n’affiche plus « Pas encore de chaînes »
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV : Gauche va à la catégorie choisie, Droite ouvre la liste des chaînes
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Player : « Recadrer » et « Étirer » fonctionnent à nouveau
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Réglages : les messages sous les boutons sont visibles tout de suite
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦Transfert Wi-Fi : le focus reste sur le bouton après démarrage et arrêt
„Was ist neu“ erscheint auch nach einer Test-Version¦« Nouveautés » apparaît aussi après une version de test
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Mise à jour dans l’appli : « La signature n’a pas pu être vérifiée » n’arrête plus la mise à jour
Abbrechen¦Annuler
Typ¦Type
Aus¦Désactivé
Kompakt¦Compact
Menü¦Menu
Halbtransparent¦Semi-transparent
Romantik¦Romance
Zürich¦Zurich
Belgrad¦Belgrade
Laden¦Charger
Fortsetzen¦Reprendre
Gesehen¦Vu
Ausblenden¦Masquer
Fertig¦Terminé
Jetzt in Drive sichern¦Sauvegarder sur Drive maintenant
Fußball¦Football
Rot¦Rouge
Blau¦Bleu
Dünn¦Fine
Dick¦Épaisse
Extra dick¦Très épaisse
Was möchtest du sehen?¦Qu’est-ce que tu veux regarder ?
Die Inhalte werden geladen …¦Chargement du contenu …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Il n’y a encore rien à regarder ici. Demande qu’on configure cet écran.
Zum Beenden weiter halten …¦Continue d’appuyer pour quitter …
Boomer Mode beenden¦Quitter le mode Boomer
Gib die PIN ein.¦Saisis le code PIN.
Dieser Sender ist gerade nicht verfügbar¦Cette chaîne n’est pas disponible pour le moment
Du kommst gleich wieder zur Auswahl.¦Tu reviendras à la sélection tout de suite.
So sieht es aus¦Voici à quoi cela ressemble
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦Le mode Boomer est protégé par ton code PIN de contrôle parental.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦Le mode Boomer demande un code PIN à 4 chiffres. Il protège aussi le contrôle parental.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Un écran très simple pour les parents et grands-parents : grandes tuiles avec image, pas de menu, pas de recherche, pas de réglages. Tu règles tout ici, la personne devant l’écran n’a qu’à choisir.
Boomer Mode jetzt starten¦Démarrer le mode Boomer maintenant
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦L’appli passe tout de suite à l’écran simple. Règle tout avant. Retour à l’appli normale : maintiens la touche Retour 10 secondes, puis le code PIN.
Automatischer Start nach dem Einschalten: bereit¦Démarrage automatique après allumage : prêt
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Démarrage automatique : l’autorisation « Afficher par-dessus d’autres applis » manque
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦En mode Boomer, IPVIO Stream s’ouvre tout seul dès que le téléviseur ou la box s’allume. Certains appareils (p. ex. certains modèles Fire TV) le bloquent quand même.
Was der Bildschirm zeigt¦Ce que montre l’écran
Sender auswählen¦Choisir des chaînes
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Choisis, dans toute ta liste de chaînes avec logos, les chaînes qui apparaissent dans la ligne « Mes chaînes ». Sans sélection, le mode affiche tes favoris en direct.
Sender auswählen …¦Choisir des chaînes …
Auswahl löschen¦Effacer la sélection
Filme und Serien auswählen¦Choisir des films et séries
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Choisis les films et séries qui apparaissent dans la ligne « Mes films et séries ». Un film démarre tout de suite ; pour une série, la liste des épisodes s’ouvre.
Filme und Serien auswählen …¦Choisir des films et séries …
Ausgewählt¦Sélectionné
Aussehen¦Apparence
Größe der Kacheln¦Taille des tuiles
Größe der Schrift¦Taille du texte
Markierung: Farbe des Rahmens¦Mise en évidence : couleur du cadre
Markierung: Dicke des Rahmens¦Mise en évidence : épaisseur du cadre
Zusätzliche helle Innenlinie¦Ligne intérieure claire supplémentaire
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Rend la mise en évidence encore plus nette, même pour le daltonisme.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦La tuile mise en évidence grossit légèrement. Désactivé = tout reste calme.
Logos und Bilder zeigen¦Afficher logos et images
Aus = nur der Name in großer Schrift.¦Désactivé = seulement le nom en grand texte.
So kommst du wieder heraus¦Comment sortir
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Maintiens la touche Retour 10 secondes, puis saisis le code PIN. Sur le téléphone : appuie longuement sur le titre « Qu’est-ce que tu veux regarder ? ».
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Actuellement automatique : tes favoris en direct. Dès que tu choisis une tuile en bas avec OK ou que tu choisis des chaînes, tu composes la ligne toi-même.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Tu as composé les chaînes toi-même. OK sur une tuile : la déplacer à gauche ou à droite, ou la retirer.
Aus Favoriten übernehmen¦Reprendre des favoris
Zuletzt gesehene dazu¦Ajouter les derniers vus
Aus Senderliste …¦Depuis la liste des chaînes …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Pas encore de chaînes. Choisis des chaînes ci-dessus ou marque-les avec l’étoile dans Live TV.
Nach links schieben¦Déplacer à gauche
Nach rechts schieben¦Déplacer à droite
OK wählt aus oder nimmt wieder heraus¦OK sélectionne ou retire
Ausgewählte¦Sélections
Noch nichts ausgewählt.¦Rien n’est encore sélectionné.
Hier gibt es nichts.¦Il n’y a rien ici.
Große Slideshow¦Grand diaporama
Großes Bild oben mit aktuellen Filmen und Serien¦Grande image en haut avec les films et séries actuels
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, films, séries, favoris et Ma liste
Dort weitermachen, wo du aufgehört hast¦Reprendre là où tu t’es arrêté
Meine Sender¦Mes chaînes
Deine Live-Favoriten als Reihe¦Tes favoris en direct en ligne
Live TV gerade¦Live TV en ce moment
Was jetzt auf deinen Sendern läuft¦Ce qui passe maintenant sur tes chaînes
Die beliebtesten Titel des Tages¦Les titres les plus populaires du jour
Weil du etwas geschaut hast¦Parce que tu as regardé quelque chose
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Titres semblables à ton dernier film ou ta dernière série
Titel, die du dir gemerkt hast¦Titres que tu as enregistrés
Alles, was du zuletzt gestartet hast¦Tout ce que tu as lancé récemment
Neue Filme¦Nouveaux films
Zuletzt hinzugefügte Filme¦Films ajoutés récemment
Beste Filme¦Meilleurs films
Die am besten bewerteten Filme¦Les films les mieux notés
Neue Serien¦Nouvelles séries
Zuletzt hinzugefügte Serien¦Séries ajoutées récemment
Beste Serien¦Meilleures séries
Die am besten bewerteten Serien¦Les séries les mieux notées
Serien nach Genre¦Séries par genre
Reihen für die häufigsten Serien-Genres¦Lignes pour les genres de séries les plus courants
Filme nach Genre¦Films par genre
Reihen für die häufigsten Film-Genres¦Lignes pour les genres de films les plus courants
Große Uhr¦Grande horloge
Uhrzeit und Datum, gut lesbar¦Heure et date, faciles à lire
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦Les chaînes que tu as choisies (sinon tes favoris en direct)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Reprendre films et séries là où ils se sont arrêtés
Meine Filme und Serien¦Mes films et séries
Die Filme und Serien, die du ausgewählt hast¦Les films et séries que tu as choisis
Titel aus der Merkliste¦Titres de la liste à voir
Was zuletzt gestartet wurde¦Ce qui a été lancé récemment
Gezeigt¦Affiché
Versteckt¦Masqué
Hoch¦Haut
Runter¦Bas
Auf Standard zurücksetzen¦Rétablir par défaut
Startseite anpassen¦Personnaliser l’accueil
Reihen und Widgets wählen und ordnen¦Choisir et ordonner les lignes et widgets
Ganz einfach: große Kacheln zum Auswählen¦Très simple : grandes tuiles à choisir
Sportarten¦Sports
Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.¦Chercher un titre : la description, la note et le format du résultat sélectionné apparaissent ici.
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Cartes : l’aspect des films et séries dans les listes (affiche ou grande image, taille, infos).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Barre latérale : le menu sur le bord avec Accueil, Films, Séries et Live TV. Tu peux l’afficher à gauche, à droite ou en haut.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Accueil : apparence de la première page au démarrage. Les lignes affichées se règlent dans « Personnaliser l’accueil ».
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Catégories : les dossiers de ton fournisseur ou les genres automatiques, et leur affichage.
Wiedergabe¦Lecture
Intro und nächste Folge¦Intro et épisode suivant
Uhr im Bild¦Horloge à l’écran
Netzwerk und Bildrate¦Réseau et fréquence d’images
Liste importiert¦Liste importée
Titel gelesen¦titres lus
in deiner Playlist gefunden¦trouvés dans ta playlist
Mehrfachansicht¦Vue multiple
OK = Ton hierher, OK lange = Sender wechseln¦OK = son ici, OK maintenu = changer de chaîne
Nichts gezeigt¦Rien affiché
Import & Trakt¦Import et Trakt
Hole deine Listen von Letterboxd, MyAnimeList in die App. Die Titel werden mit deiner Playlist abgeglichen: Merkliste und Gesehen werden übernommen.¦Importe tes listes de Letterboxd et MyAnimeList dans l’appli. Les titres sont comparés à ta playlist : à voir et vus sont importés.
Letterboxd: ZIP oder CSV · MyAnimeList: XML¦Letterboxd : ZIP ou CSV · MyAnimeList : XML
Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.¦Cet appareil n’a pas de coffre de clés sécurisé : les adresses de playlists avec identifiants sont enregistrées non chiffrées.
Datei vom Gerät wählen¦Choisir un fichier sur l’appareil
Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.¦Cet appareil n’a pas de sélecteur de fichiers. Utilise l’import par Wi-Fi.
Import im WLAN starten¦Démarrer l’import par Wi-Fi
Import beenden¦Arrêter l’import
Am Handy „Liste importieren“ wählen, den Code eingeben und die Exportdatei hochladen.¦Sur le téléphone, choisis « Importer la liste », saisis le code et envoie le fichier exporté.
Immer oben¦Toujours en haut
Einblenden¦Afficher
Live-Vorschau¦Aperçu en direct
Raster: Wie viele Spalten und Zeilen die Rasteransicht (zum Beispiel „Alle Filme“) zeigt.¦Grille : nombre de colonnes et de lignes de la vue grille (par exemple « Tous les films »).
Live-Vorschau starten¦Lancer l’aperçu en direct
Letterboxd · Gesehen¦Letterboxd · Vu
Trakt · Gesehen¦Trakt · Vu
Trakt · Merkliste¦Trakt · À voir
Staffel gesehen¦Saison vue
Staffel zurücksetzen¦Réinitialiser la saison
Serie gesehen¦Série vue
Serie zurücksetzen¦Réinitialiser la série
Als gesehen markieren¦Marquer comme vu
Als ungesehen markieren¦Marquer comme non vu
Aus „Zuletzt geschaut“ entfernen¦Retirer de « Vu récemment »
OK lange drücken = als gesehen markieren¦OK maintenu = marquer comme vu
OK lange drücken = als ungesehen markieren¦OK maintenu = marquer comme non vu
Tastatur des Geräts in der Suche¦Clavier de l’appareil dans la recherche
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Désactivé : le clavier intégré de l’appli. Activé : le clavier de ton appareil (p. ex. Gboard) avec toutes les langues, la saisie vocale et le collage. Il s’ouvre avec OK sur le champ de recherche.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Synchronise favoris, historique et réglages entre tes appareils. L’appli crée le dossier « IPVIO Stream Sync » dans ton Google Drive et ne voit que ce dossier, rien d’autre.
Playlists und API-Schlüssel mitsichern¦Sauvegarder aussi les playlists et clés API
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Chiffré avec ton mot de passe de synchronisation. Sans lui, personne ne peut les lire, pas même Google.
Sync-Passwort (mindestens 8 Zeichen)¦Mot de passe de synchronisation (8 caractères minimum)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Utilise le même mot de passe sur tous les appareils. Sur Fire TV, tu peux aussi taper avec l’appli Fire TV du téléphone. Si tu l’oublies, les playlists de Drive ne peuvent plus être lues.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦Le mot de passe de synchronisation doit comporter au moins 8 caractères.
In Google Drive gesichert.¦Sauvegardé sur Google Drive.
Sicherungen in Drive anzeigen¦Afficher les sauvegardes sur Drive
In Google Drive gibt es noch keine Sicherung.¦Il n’y a pas encore de sauvegarde sur Google Drive.
Von Google trennen¦Se déconnecter de Google
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Déconnecté. Les sauvegardes sur Google Drive sont conservées.
Mit Google verbunden.¦Connecté à Google.
Die Anmeldung wurde am Handy abgelehnt.¦La connexion a été refusée sur le téléphone.
Der Code ist abgelaufen. Bitte neu verbinden.¦Le code a expiré. Reconnecte-toi.
Die Anmeldung bei Google ist fehlgeschlagen.¦La connexion à Google a échoué.
Warte auf die Bestätigung am Handy …¦En attente de la confirmation sur le téléphone …
Sicherung zum Wiederherstellen wählen:¦Choisis une sauvegarde à restaurer :
Unbekanntes Gerät¦Appareil inconnu
Inhalt der Sicherung¦Contenu de la sauvegarde
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Contient des playlists et des clés API (chiffrées).
Enthält Playlists.¦Contient des playlists.
Ohne Playlists.¦Sans playlists.
Favoriten und Listen¦Favoris et listes
Verlauf und Weiterschauen¦Historique et reprise
Einstellungen, Profile und Ausblendungen¦Réglages, profils et masquages
Playlists ergänzen¦Compléter les playlists
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Les playlists existantes restent. Les clés API manquantes sont ajoutées.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦Les zones choisies sont remplacées sur cet appareil. Avant cela, l’appli crée automatiquement une sauvegarde que tu peux récupérer avec « Annuler la dernière restauration ». Le code PIN du contrôle parental reste sur cet appareil. L’appli redémarre ensuite.
Wiederherstellen¦Restaurer
Wiederherstellen …¦Restauration …
Bitte mindestens einen Bereich wählen.¦Choisis au moins une zone.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Pour les playlists, saisis ci-dessus le mot de passe de synchronisation.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Mot de passe de synchronisation incorrect. Rien n’a été modifié.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦La sauvegarde de sécurité n’a pas pu être créée. Rien n’a été modifié.
Diese Sicherung ist ungültig.¦Cette sauvegarde n’est pas valide.
Letzte Wiederherstellung rückgängig¦Annuler la dernière restauration
Rückgängig machen ist fehlgeschlagen.¦L’annulation a échoué.
Nicht mit Google verbunden. Bitte neu verbinden.¦Non connecté à Google. Reconnecte-toi.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Pas de connexion à Google. Vérifie la connexion internet.
Google Drive meldet einen Fehler.¦Google Drive signale une erreur.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Cette sauvegarde n’existe plus sur Google Drive.
Diese Sicherung ist zu groß.¦Cette sauvegarde est trop volumineuse.
Vampir¦Vampire
Boomer Mode¦Mode boomer
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Crée une sauvegarde, réinstalle l’appli et restaure la sauvegarde.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Bonjour, je suis Claude. Si tu aimes utiliser ce projet et que tu veux aider ce développeur en herbe à continuer de créer des choses (et à comprendre de temps en temps ce qu’il fait), n’hésite pas à soutenir le projet.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream est gratuit, sans publicité et open source (GPL-3.0). Les dons sont facultatifs et ne débloquent aucune fonction.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦Il n’y a pas de chaînes en direct. S’il devrait y en avoir, vérifie Réglages > Playlists : le mode de contenu de cette playlist est peut-être réglé sur films et séries uniquement.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦Les identifiants enregistrés n’ont pas pu être lus. Ajoute à nouveau la playlist.
Player-Tasten (Live TV)¦Boutons du lecteur (Live TV)
Reihenfolge der Tasten¦Ordre des boutons
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Choisis les boutons affichés par le lecteur Live TV et leur ordre. Les boutons de retour et d’avance rapide (sur les chaînes avec archive ou décalage) et « Réglages » sont toujours là. Format d’image, image secondaire et ouverture externe se trouvent aussi dans « Réglages » du menu du lecteur.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Gauche : liste des chaînes · Droite : guide TV · Haut et Bas changent de chaîne
Genre-Kategorien in Live TV¦Catégories de genre dans Live TV
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Sport, Films, Documentaires, Enfants, Actualités et Musique passent avant les catégories de ton fournisseur. Désactivé = seulement les catégories de ton fournisseur, dans son ordre, juste après « Toutes les chaînes ».
Staffeln zusammenfassen¦Regrouper les saisons
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Certains fournisseurs listent chaque saison comme une série à part (« Show S01 », « Show S02 »). Activé : ces saisons apparaissent comme une seule série. Valable pour les playlists Xtream. L’historique et « Ma liste » de ces séries recommencent ; les anciennes entrées sont conservées si tu désactives à nouveau.
Tunneling-Wiedergabe (Live TV)¦Lecture en tunnel (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Fait passer image et son par un même chemin matériel de l’appareil. Peut aider sur les chaînes où l’image saccade alors que le son est normal. N’agit que si l’appareil le permet pour cette chaîne. Si l’image reste noire ou si le son est décalé, désactive-le. Le décalage audio peut alors être sans effet, et il est désactivé avec une image secondaire.
Vorschläge¦Suggestions
Letzte Suchen¦Dernières recherches
Alle Treffer zeigen¦Afficher tous les résultats
Auf der Merkliste¦Dans ta liste à voir
Merkliste¦Liste à voir
Alles löschen¦Tout effacer
Alle Inhalte zeigen¦Afficher tout le contenu
Keine Playlist¦Aucune playlist
Alle Sportarten¦Tous les sports
Fenster¦Fenêtre
Spielzeit¦Chronomètre du match
Details¦Détails
Keine {0} zu „{1}“¦Aucun {0} pour « {1} »
{0} Treffer in {1} Kategorien¦{0} résultats dans {1} catégories
Treffer gibt es in {0}.¦Il y a des résultats dans : {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦Sur le téléphone, choisis « Configuration WireGuard (VPN) », saisis le code et envoie le fichier .conf.
Oder die Datei vom Handy über das WLAN senden.¦Ou envoie le fichier depuis le téléphone par Wi-Fi.
Vier im Raster¦Quatre en grille
Herunterladen¦Télécharger
Lädt {0} %¦Téléchargement {0} %
Download entfernen¦Retirer le téléchargement
Verstanden¦Compris
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦Les téléchargements ne sont prévus que pour les contenus que tu as le droit d’utiliser. Les conditions de ton fournisseur s’appliquent. Les fichiers restent sur cet appareil.
Nicht genug freier Speicher für einen Download.¦Pas assez d’espace libre pour un téléchargement.
Fehlgeschlagen¦Échec
Keine Downloads.¦Aucun téléchargement.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦Les fichiers sont sur cet appareil. Les supprimer libère de la place.
Qualität wählen¦Choisir la qualité
Qualitäten werden geladen …¦Chargement des qualités …
Die Playlist konnte nicht geladen werden.¦La playlist n’a pas pu être chargée.
Nur im WLAN laden¦Télécharger seulement en Wi-Fi
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦Les téléchargements attendent quand aucun réseau illimité (Wi-Fi ou Ethernet) n’est disponible.
Bestätige erst den Hinweis bei einem Film.¦Confirme d’abord l’avis sur un film.
Dieser Stream lässt sich nicht herunterladen.¦Ce flux ne peut pas être téléchargé.
Heruntergeladen¦Téléchargé
Automatisch löschen¦Supprimer automatiquement
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦Les téléchargements inutilisés sont supprimés après le délai choisi. Un téléchargement compte comme utilisé le jour où tu l’as lu pour la dernière fois.
{0} Tage¦{0} jours
14 Tage¦14 jours
30 Tage¦30 jours
90 Tage¦90 jours
Pausieren¦Pause
Wiederholen¦Réessayer
Pausiert¦En pause
Wartet¦En attente
Staffel laden¦Télécharger la saison
Downloads¦Téléchargements
Filmografie¦Filmographie
Geburtsort¦Lieu de naissance
Biografie¦Biographie
Keine Titel für diesen Filter.¦Aucun titre pour ce filtre.
Nicht in der Playlist¦Pas dans ta playlist
In deiner Playlist: {0} von {1}¦Dans ta playlist : {0} sur {1}
Personen¦Personnes
Personen-Suche braucht einen TMDB-Schlüssel.¦La recherche de personnes nécessite une clé TMDB.
Folgen wählen¦Choisir des épisodes
Folgen auswählen¦Choisir les épisodes
Download gestartet: {0}¦Téléchargement lancé : {0}
{0} Folgen in der Warteschlange¦{0} épisodes en file d’attente
Mit Trakt verbinden¦Connecter Trakt
Bearbeiten¦Modifier
Playlist bearbeiten¦Modifier la playlist
Inhalt der Playlist¦Contenu de la playlist
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Les modifications ne prennent effet qu’après « Appliquer ».
Wird neu geladen …¦Rechargement …
Zusätzlich angezeigt¦Affiché en plus
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦S’applique à toutes les playlists sans plan propre. Un plan propre se règle avec « Modifier » sur une playlist.
Allgemeine Einstellung¦Réglage général
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Cette playlist suit le réglage général « Mettre à jour automatiquement ». Une playlist qui n’est pas la liste principale n’est alors pas mise à jour automatiquement.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Sports, compétitions, alertes, onglets
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Choisis ce qu’affiche Sports Hub. Les sports et compétitions désactivés n’apparaissent pas et ne sont pas interrogés. Les résultats viennent d’ESPN (source non officielle).
Live-Ergebnisse¦Résultats en direct
Ergebnisse, Tabellen und Spielpläne von ESPN¦Résultats, classements et calendriers d’ESPN
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦Tu ne regardes que le football ? Désactive les autres sports.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Les compétitions ajoutées plus tard (championnats et coupes britanniques, autres compétitions européennes et mondiales, WNBA, basket universitaire, LPGA, DP World Tour) sont d’abord désactivées. Certaines n’affichent peut-être aucun match : leurs adresses ESPN ne sont pas vérifiées.
Hinweise¦Alertes
Hinweise bei Spielen deiner Teams¦Alertes pour les matchs de tes équipes
Hinweise bei Anstoß und Toren¦Alertes de coup d’envoi et de buts
OK springt zum Spiel¦OK va au match
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK sur une alerte de coup d’envoi ou de but ouvre une chaîne qui montre le match
OK: Zum Spiel¦OK : aller au match
Sofort¦Immédiatement
Bereiche des Sports Hub¦Onglets de Sports Hub
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦Masque les onglets dont tu n’as pas besoin. Au moins un onglet reste toujours.
Startbereich¦Onglet de départ
DNS-Server¦Serveur DNS
Systemstandard¦Par défaut du système
Eigene Adresse¦Adresse personnalisée
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦Le serveur DNS résout les adresses des fournisseurs et services avec lesquels l’appli communique. Utile quand un fournisseur est bloqué par ton opérateur, et pour plus de confidentialité. Si le serveur ne répond pas, l’appli utilise le DNS de l’appareil. Ne s’applique ni au flux vidéo lui-même ni à un VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦Adresse IP ou https://…/dns-query (jusqu’à 3, séparées par des espaces)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦Invalide : saisis une adresse IP comme 1.1.1.1 ou une adresse https.
DNS speichern¦Enregistrer le DNS
DNS testen¦Tester le DNS
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Connecte l’appareil via WireGuard au serveur de ton fournisseur VPN, y compris pour le flux vidéo. Télécharge chez ton fournisseur un fichier de configuration WireGuard (.conf) et choisis-le ici. La clé est enregistrée chiffrée et n’est jamais affichée. Pas de kill-switch : si la connexion coupe, le trafic continue sans VPN. Le fonctionnement du VPN sur ton appareil n’a pas été vérifié.
WireGuard-Datei auswählen¦Choisir un fichier WireGuard
Andere Datei auswählen¦Choisir un autre fichier
VPN verbunden¦VPN connectée
Verbinde …¦Connexion …
VPN aus¦VPN désactivée
VPN trennen¦Déconnecter la VPN
VPN verbinden¦Connecter la VPN
VPN-Konfiguration löschen¦Supprimer la configuration VPN
Konfiguration gespeichert.¦Configuration enregistrée.
Die VPN-Berechtigung wurde nicht erteilt.¦L’autorisation VPN n’a pas été accordée.
Verbindung fehlgeschlagen¦Échec de la connexion
Keine Konfiguration gespeichert.¦Aucune configuration enregistrée.
Die Datei ist leer.¦Le fichier est vide.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦Le fichier est trop grand pour une configuration WireGuard.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Ce n’est pas une configuration WireGuard : la section [Interface] manque.
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Ce n’est pas une configuration WireGuard : la section [Peer] manque.
Der PrivateKey fehlt in der Konfiguration.¦La PrivateKey manque dans la configuration.
Der Endpoint (Server) fehlt in der Konfiguration.¦L’Endpoint (serveur) manque dans la configuration.
Die WireGuard-Konfiguration ist ungültig.¦La configuration WireGuard n’est pas valide.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Cet appareil n’a pas de coffre de clés sécurisé. La configuration n’est pas enregistrée.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Nouveauté : VPN avec WireGuard (Réglages > Général). Choisis le fichier de ton fournisseur VPN, connecte-toi, et voilà : le flux vidéo passe aussi par la VPN
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Nouveauté : serveur DNS personnalisé (Réglages > Général) : Cloudflare, Google, Quad9 ou une adresse personnelle
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Nouveauté : Réglages > Sports Hub : choisis tes sports et compétitions, les alertes et les onglets de Sports Hub
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Sport : sur une alerte de but ou de coup d’envoi, OK mène directement à une chaîne qui montre le match
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 autres compétitions : championnats et coupes anglais, Écosse, Pays-Bas, Euro, Coupe du monde et plus (désactivées au début)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Playlists : une fenêtre « Modifier » avec « Appliquer » pour chaque playlist, et son propre plan de mise à jour
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Playlists : « Recharger » sur une playlist secondaire charge en arrière-plan et ne la rend plus principale
Schnellerer Start der App¦Démarrage plus rapide de l’appli
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦La VPN et les nouvelles compétitions sportives n’ont pas encore été testées sur tous les appareils
Rallye¦Rallye
Mit Trakt verbunden¦Connecté à Trakt
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Les titres vus reçoivent leur coche, et ton historique et ta liste à voir apparaissent comme catégories « Trakt » dans Films et Séries. L’appli ne change rien à ton compte Trakt.
Wird synchronisiert …¦Synchronisation …
Zuletzt synchronisiert: {0}¦Dernière synchronisation : {0}
Jetzt synchronisieren¦Synchroniser maintenant
Trakt trennen¦Déconnecter Trakt
Nicht mit Trakt verbunden.¦Non connecté à Trakt.
Erst eine Playlist laden, dann synchronisieren.¦Charge d’abord une playlist, puis synchronise.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt a refusé la connexion. Reconnecte-toi.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt est injoignable pour le moment. Réessaie plus tard.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Nouveauté : connecter Trakt. Réglages > Import et Trakt > « Connecter Trakt » ; la connexion se fait confortablement sur le téléphone
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Synchro Trakt : films et épisodes vus reçoivent leur coche, historique et liste à voir apparaissent comme catégories dans Films et Séries
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦L’appli ne fait que lire depuis Trakt et ne change rien à ton compte Trakt
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Séries manquantes : les séries de même nom sur Xtream et Stalker apparaissent maintenant toutes, chacune dans sa catégorie
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream : les films et séries se chargent entièrement, même quand le lien M3U n’en fournit qu’une partie. Appuie une fois sur « Recharger »
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Égalisation du son : les chaînes en direct faibles sonnent aussi fort que les applis de streaming (Réglages > Audio et sous-titres)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Regrouper les saisons : les séries que ton fournisseur liste saison par saison deviennent une seule série (Réglages > Playlists)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Lecteur Live TV : moins de boutons, retour arrière sur les chaînes avec archive et ton propre choix de boutons
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦Guide TV : davantage de chaînes reçoivent leur programme, même sans identifiant de chaîne correspondant
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Changement de playlist sans écran de chargement, les grandes playlists sont lues plus vite
Fernbedienung: P+ und P- schalten im Player den Sender um¦Télécommande : P+ et P- changent de chaîne dans le lecteur
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦Les films MKV sans index peuvent à nouveau être avancés et repris
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Les playlists enregistrées ne disparaissent plus après un redémarrage sur certains boîtiers
Hochladen über die Handy-Seite funktioniert wieder¦L’envoi par la page du téléphone fonctionne à nouveau
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦Le mode de contenu « Live TV + films et séries » s’applique tout de suite, même pendant le chargement de la playlist
Einfach¦Simple
Einträge geladen¦Entrées chargées
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Cet appareil n’a pas de sélecteur de fichiers. Ouvre cette adresse sur ton téléphone et restaure la sauvegarde là-bas.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Cet appareil n’a pas de sélecteur de fichiers. Ouvre cette adresse sur ton téléphone et envoie-y le fichier de playlist.
Manuell eingeben¦Saisir manuellement
Erweitert¦Avancé
Wartet auf das Handy …¦En attente du téléphone …
oder Playlist-Datei vom Handy¦ou un fichier de playlist du téléphone
TV-Guide-Adresse (EPG, XMLTV)¦Adresse du guide TV (EPG, XMLTV)
Liste hochladen¦Envoyer la liste
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦Saisir les clés API (TMDB, OMDb, sous-titres)
Einstellungen auf ein anderes Gerät übertragen¦Transférer les réglages vers un autre appareil
Letzten Absturzbericht anzeigen¦Afficher le dernier rapport de plantage
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Colle ici les clés, p. ex. depuis le presse-papiers. Les champs vides laissent la clé enregistrée inchangée.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦Les clés ne sont qu’à toi. Ne les donne pas.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. Sur l’ancien appareil, télécharge la sauvegarde. 2. Sur le nouvel appareil, ouvre cette page et envoie le fichier.
Sicherung herunterladen¦Télécharger la sauvegarde
Playlists mit Zugangsdaten mitnehmen¦Inclure les playlists avec leurs identifiants
Sicherung einspielen¦Envoyer la sauvegarde
Einspielen¦Envoyer
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦Le fichier avec les playlists contient tes identifiants. Ne le donne pas.
Kein Absturz gespeichert.¦Aucun plantage enregistré.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Sélectionne et copie le texte, p. ex. pour un rapport de bug sur GitHub.
Absturzbericht¦Rapport de plantage
Die Datei konnte nicht verwendet werden.¦Le fichier n’a pas pu être utilisé.
Eingespielt. Die App startet auf dem Fernseher neu.¦Envoyé. L’appli redémarre sur le téléviseur.
Kategorien ein-/ausblenden¦Afficher / masquer les catégories
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Toucher affiche ou masque une catégorie sur le téléviseur.
ausgeblendet¦masqué
Meine Senderlisten¦Mes listes de chaînes
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Importer une liste (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦La liste a été envoyée à la TV
Diese Playlist wirklich löschen?¦Supprimer vraiment cette playlist ?
Neuer Name:¦Nouveau nom :
Gesendet. Der Fernseher lädt die Playlist.¦Envoyé. Le téléviseur charge la playlist.
Live-TV-Kategorien¦Catégories Live TV
Genres¦Genres
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦Les flèches déplacent une catégorie, « Masquer » la cache, l’étoile en fait une favorite (Live TV uniquement). Effet immédiat sur le téléviseur.
Anfang¦Début
Ende¦Fin
Inhalte für Erwachsene sind ausgeblendet.¦Le contenu pour adultes est masqué.
Inhalte für Erwachsene werden angezeigt.¦Le contenu pour adultes est affiché.
Anzeigen (PIN nötig)¦Afficher (PIN requis)
PIN vom Fernseher:¦Code PIN du téléviseur :
Falsche PIN.¦Code PIN incorrect.
Gespeichert.¦Enregistré.
Lieblingsteams¦Équipes préférées
Merken¦Garder
Gemerkt¦Gardé
Keine Spiele gefunden.¦Aucun match trouvé.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Pas encore d’équipes préférées. Choisis-les sous « Équipes préférées ».
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Aucun match gardé pour l’instant. Touche « Garder » sur un match ; il apparaît alors aussi sur la TV en mini score.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Les résultats en direct sont désactivés sur la TV (Sports Hub).
Kein passender Sender gefunden.¦Aucune chaîne correspondante trouvée.
Titel¦Titres
Starten¦Démarrer
Standardsortierung¦Tri par défaut
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦S’applique à toutes les listes (films, séries, catégories, recherche). « Année : les plus récents d’abord » affiche les nouveaux titres en haut ; les titres sans année sont à la fin. « Comme avant » laisse chaque liste garder son propre tri.
Zwischenspeicher beschädigt¦Cache endommagé
WireGuard-Konfiguration (VPN)¦Configuration WireGuard (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Import et Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Choisis le fichier d’export : Letterboxd ZIP ou CSV, MyAnimeList XML. Les titres présents dans ta playlist vont dans la liste à voir ou l’historique.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Stil¦Style
"""

val DictT223It = """
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: esegue il backup e ripristina preferiti, cronologia, impostazioni e playlist tra dispositivi (Impostazioni > Archiviazione)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: dimensione delle righe dei canali selezionabile (Piccola, Normale, Grande)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filtro: cerca categorie, salva tutte le modifiche in una volta con «Applica»
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦Inserisci comodamente le chiavi API sul telefono (codice QR in alto nella pagina)
Die App startet schneller und ist kleiner¦L’app si avvia più velocemente ed è più piccola
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Dopo ogni aggiornamento: questa finestra con tutte le novità
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Spuntare le categorie non scatta più e non fa più crashare l’app
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦I canali 24/7 e per adulti tornano a comparire quando il filtro è disattivato
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: le categorie di genere si possono di nuovo nascondere tenendo premuto OK
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Controllo genitori: il PIN si può rimuovere solo con il PIN
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Ricerca sul telefono: resta solo «Chiudi», Indietro chiude con una pressione
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Home: il pulsante playlist mostra «Playlist» invece di un’icona di download, «Mostra anche» rimosso
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Home: l’ordine delle categorie e quelle nascoste valgono anche per le righe
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦La ricerca di sottotitoli (SubDL) torna a trovare risultati per le serie
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦I formati immagine prendono il nome da ciò che fanno («Ritaglia»)
Viele fehlende Übersetzungen ergänzt¦Aggiunte molte traduzioni mancanti
Hoch/Runter blättert¦Su/Giù scorre
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Telefono: nuove impostazioni dietro l’ingranaggio in alto – playlist, ordinare e nascondere categorie, controllo genitori, lingua
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Telefono: nuova scheda «Sport» con le partite di oggi, le tue squadre preferite e «La mia lista»; avvia le partite direttamente sulla TV
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Film e serie: sposta le categorie con Su/Giù, il menu resta aperto, nuovo «Sposta in fondo»
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Cambiare playlist è più veloce: si legge la lista salvata invece di scaricarla di nuovo
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Formato immagine: suggerimento quando l’immagine ha già il formato della TV
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Cambiando playlist non compare più «Nessun canale ancora»
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV: Sinistra va alla categoria scelta, Destra apre la lista dei canali
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Player: «Ritaglia» e «Allunga» di nuovo funzionanti
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Impostazioni: i messaggi sotto i pulsanti sono visibili subito
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦Trasferimento Wi-Fi: il focus resta sul pulsante dopo avvio e stop
„Was ist neu“ erscheint auch nach einer Test-Version¦«Novità» compare anche dopo una versione di prova
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Aggiornamento nell’app: «Impossibile verificare la firma» non blocca più l’aggiornamento
Passwort¦Password
Abbrechen¦Annulla
Kino¦Cinema
Besetzung¦Cast
Aus¦Disattivato
Menü¦Menu
Start¦Home
Talk¦Talk show
Wien¦Vienna
Indien¦India
Laden¦Carica
Fortsetzen¦Riprendi
Gesehen¦Visto
nein¦No
Ausblenden¦Nascondi
Fertig¦Fatto
Jetzt in Drive sichern¦Esegui backup su Drive ora
Rot¦Rosso
Blau¦Blu
Dünn¦Sottile
Dick¦Spessa
Extra dick¦Extra spessa
Was möchtest du sehen?¦Cosa vuoi guardare?
Die Inhalte werden geladen …¦Caricamento dei contenuti …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Qui non c’è ancora niente da guardare. Chiedi di configurare questa schermata.
Zum Beenden weiter halten …¦Continua a tenere premuto per uscire …
Boomer Mode beenden¦Esci dalla modalità Boomer
Gib die PIN ein.¦Inserisci il PIN.
Dieser Sender ist gerade nicht verfügbar¦Questo canale al momento non è disponibile
Du kommst gleich wieder zur Auswahl.¦Tornerai subito alla selezione.
So sieht es aus¦Ecco come appare
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦La modalità Boomer è protetta dal tuo PIN di controllo genitori.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦La modalità Boomer richiede un PIN a 4 cifre. Protegge anche il controllo genitori.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Una schermata semplicissima per genitori e nonni: grandi tessere con immagine, nessun menu, nessuna ricerca, nessuna impostazione. Qui imposti tutto, chi è davanti alla TV deve solo scegliere.
Boomer Mode jetzt starten¦Avvia la modalità Boomer ora
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦L’app passa subito alla schermata semplice. Imposta tutto prima. Ritorno all’app normale: tieni premuto Indietro per 10 secondi, poi il PIN.
Automatischer Start nach dem Einschalten: bereit¦Avvio automatico all’accensione: pronto
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Avvio automatico: manca l’autorizzazione «Mostra sopra altre app»
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦In modalità Boomer IPVIO Stream si apre da solo appena la TV o il box si accende. Alcuni dispositivi (ad es. alcuni modelli Fire TV) lo bloccano comunque.
Was der Bildschirm zeigt¦Cosa mostra la schermata
Sender auswählen¦Scegli i canali
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Scegli dalla tua intera lista di canali con loghi i canali che compaiono nella riga «I miei canali». Senza selezione, la modalità mostra i tuoi preferiti live.
Sender auswählen …¦Scegli i canali …
Auswahl löschen¦Cancella selezione
Filme und Serien auswählen¦Scegli film e serie
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Scegli film e serie che compaiono nella riga «I miei film e serie». Un film parte subito; per una serie si apre l’elenco degli episodi.
Filme und Serien auswählen …¦Scegli film e serie …
Ausgewählt¦Selezionato
Aussehen¦Aspetto
Größe der Kacheln¦Dimensione delle tessere
Größe der Schrift¦Dimensione del testo
Markierung: Farbe des Rahmens¦Evidenziazione: colore del bordo
Markierung: Dicke des Rahmens¦Evidenziazione: spessore del bordo
Zusätzliche helle Innenlinie¦Linea interna chiara extra
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Rende l’evidenziazione ancora più chiara, anche per il daltonismo.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦La tessera evidenziata si ingrandisce un po’. Disattivato = tutto resta fermo.
Logos und Bilder zeigen¦Mostra loghi e immagini
Aus = nur der Name in großer Schrift.¦Disattivato = solo il nome in caratteri grandi.
So kommst du wieder heraus¦Come uscire di nuovo
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Tieni premuto Indietro per 10 secondi, poi inserisci il PIN. Sul telefono: tocca a lungo il titolo «Cosa vuoi guardare?».
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Al momento automatico: i tuoi preferiti live. Appena scegli una tessera in basso con OK o scegli dei canali, componi tu la riga.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Hai composto tu i canali. OK su una tessera: spostala a sinistra o a destra, oppure rimuovila.
Aus Favoriten übernehmen¦Prendi dai preferiti
Zuletzt gesehene dazu¦Aggiungi i visti di recente
Aus Senderliste …¦Dalla lista canali …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Ancora nessun canale. Scegli i canali sopra o segnali con la stella in Live TV.
Nach links schieben¦Sposta a sinistra
Nach rechts schieben¦Sposta a destra
OK wählt aus oder nimmt wieder heraus¦OK seleziona o rimuove
Ausgewählte¦Selezionati
Noch nichts ausgewählt.¦Non hai ancora selezionato nulla.
Hier gibt es nichts.¦Qui non c’è niente.
Große Slideshow¦Grande presentazione
Großes Bild oben mit aktuellen Filmen und Serien¦Grande immagine in alto con film e serie attuali
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, film, serie, preferiti e La mia lista
Dort weitermachen, wo du aufgehört hast¦Riprendi dove eri rimasto
Meine Sender¦I miei canali
Deine Live-Favoriten als Reihe¦I tuoi preferiti live come riga
Live TV gerade¦Live TV adesso
Was jetzt auf deinen Sendern läuft¦Cosa va in onda ora sui tuoi canali
Die beliebtesten Titel des Tages¦I titoli più popolari del giorno
Weil du etwas geschaut hast¦Perché hai guardato qualcosa
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Titoli simili al tuo ultimo film o serie
Titel, die du dir gemerkt hast¦Titoli che hai salvato
Alles, was du zuletzt gestartet hast¦Tutto ciò che hai avviato di recente
Neue Filme¦Nuovi film
Zuletzt hinzugefügte Filme¦Film aggiunti di recente
Beste Filme¦Migliori film
Die am besten bewerteten Filme¦I film meglio valutati
Neue Serien¦Nuove serie
Zuletzt hinzugefügte Serien¦Serie aggiunte di recente
Beste Serien¦Migliori serie
Die am besten bewerteten Serien¦Le serie meglio valutate
Serien nach Genre¦Serie per genere
Reihen für die häufigsten Serien-Genres¦Righe per i generi di serie più comuni
Filme nach Genre¦Film per genere
Reihen für die häufigsten Film-Genres¦Righe per i generi di film più comuni
Große Uhr¦Orologio grande
Uhrzeit und Datum, gut lesbar¦Ora e data, facili da leggere
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦I canali che hai scelto (altrimenti i tuoi preferiti live)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Riprendi film e serie dove si erano fermati
Meine Filme und Serien¦I miei film e serie
Die Filme und Serien, die du ausgewählt hast¦I film e le serie che hai scelto
Titel aus der Merkliste¦Titoli dalla lista da guardare
Was zuletzt gestartet wurde¦Ciò che è stato avviato di recente
Gezeigt¦Mostrato
Versteckt¦Nascosto
Hoch¦Su
Runter¦Giù
Auf Standard zurücksetzen¦Ripristina predefinito
Startseite anpassen¦Personalizza la home
Reihen und Widgets wählen und ordnen¦Scegli e ordina righe e widget
Ganz einfach: große Kacheln zum Auswählen¦Semplicissimo: grandi tessere da scegliere
Suche nach einem Titel: hier erscheinen Beschreibung, Bewertung und Format des markierten Treffers.¦Cerca un titolo: qui compaiono descrizione, valutazione e formato del risultato evidenziato.
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Schede: come appaiono i singoli film e serie nelle liste (poster o immagine larga, dimensione, info).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Barra laterale: il menu sul bordo con Home, Film, Serie e Live TV. Puoi mostrarla a sinistra, a destra o in alto.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Home: aspetto della prima pagina all’avvio. Quali righe compaiono si imposta in «Personalizza la home».
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Categorie: le cartelle del tuo fornitore o i generi automatici e il loro aspetto.
Wiedergabe¦Riproduzione
Intro und nächste Folge¦Intro e episodio successivo
Uhr im Bild¦Orologio nell’immagine
Netzwerk und Bildrate¦Rete e frequenza dei fotogrammi
Liste importiert¦Lista importata
Titel gelesen¦titoli letti
in deiner Playlist gefunden¦trovati nella tua playlist
Mehrfachansicht¦Vista multipla
OK = Ton hierher, OK lange = Sender wechseln¦OK = audio qui, OK tenuto = cambia canale
Nichts gezeigt¦Niente mostrato
Import & Trakt¦Importa e Trakt
Hole deine Listen von Letterboxd, MyAnimeList in die App. Die Titel werden mit deiner Playlist abgeglichen: Merkliste und Gesehen werden übernommen.¦Importa le tue liste da Letterboxd e MyAnimeList nell’app. I titoli vengono confrontati con la tua playlist: vengono importati la lista da guardare e i visti.
Letterboxd: ZIP oder CSV · MyAnimeList: XML¦Letterboxd: ZIP o CSV · MyAnimeList: XML
Dieses Gerät hat keinen sicheren Schlüsselspeicher: Playlist-Adressen mit Zugangsdaten werden unverschlüsselt gespeichert.¦Questo dispositivo non ha un archivio di chiavi sicuro: gli indirizzi delle playlist con dati di accesso sono memorizzati non cifrati.
Datei vom Gerät wählen¦Scegli file dal dispositivo
Auf diesem Gerät gibt es keine Dateiauswahl. Nutze den Import im WLAN.¦Su questo dispositivo non c’è la selezione file. Usa l’import via Wi-Fi.
Import im WLAN starten¦Avvia import via Wi-Fi
Import beenden¦Termina import
Am Handy „Liste importieren“ wählen, den Code eingeben und die Exportdatei hochladen.¦Sul telefono scegli «Importa lista», inserisci il codice e carica il file esportato.
Immer oben¦Sempre in alto
Einblenden¦Mostra
Live-Vorschau¦Anteprima live
Raster: Wie viele Spalten und Zeilen die Rasteransicht (zum Beispiel „Alle Filme“) zeigt.¦Griglia: quante colonne e righe mostra la vista a griglia (ad esempio «Tutti i film»).
Live-Vorschau starten¦Avvia anteprima live
Letterboxd · Gesehen¦Letterboxd · Visti
Trakt · Gesehen¦Trakt · Visti
Trakt · Merkliste¦Trakt · Da guardare
Serie¦Striscia
Staffel gesehen¦Stagione vista
Staffel zurücksetzen¦Reimposta stagione
Serie gesehen¦Serie vista
Serie zurücksetzen¦Reimposta serie
Als gesehen markieren¦Segna come visto
Als ungesehen markieren¦Segna come non visto
Aus „Zuletzt geschaut“ entfernen¦Rimuovi da «Visti di recente»
OK lange drücken = als gesehen markieren¦Tieni OK = segna come visto
OK lange drücken = als ungesehen markieren¦Tieni OK = segna come non visto
Tastatur des Geräts in der Suche¦Tastiera del dispositivo nella ricerca
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Disattivato: la tastiera integrata dell’app. Attivato: la tastiera del tuo dispositivo (ad es. Gboard) con tutte le lingue, dettatura e incolla. Si apre con OK sul campo di ricerca.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Sincronizza preferiti, cronologia e impostazioni tra i tuoi dispositivi. L’app crea la cartella «IPVIO Stream Sync» nel tuo Google Drive e vede solo questa cartella, nient’altro.
Playlists und API-Schlüssel mitsichern¦Includi anche playlist e chiavi API nel backup
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Cifrato con la tua password di sincronizzazione. Senza di essa nessuno può leggerli, nemmeno Google.
Sync-Passwort (mindestens 8 Zeichen)¦Password di sincronizzazione (almeno 8 caratteri)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Usa la stessa password su tutti i dispositivi. Su Fire TV puoi anche digitare con l’app Fire TV sul telefono. Se la dimentichi, le playlist su Drive non possono più essere lette.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦La password di sincronizzazione deve avere almeno 8 caratteri.
In Google Drive gesichert.¦Salvato su Google Drive.
Sicherungen in Drive anzeigen¦Mostra i backup su Drive
In Google Drive gibt es noch keine Sicherung.¦Su Google Drive non c’è ancora nessun backup.
Von Google trennen¦Disconnetti da Google
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Disconnesso. I backup su Google Drive restano conservati.
Mit Google verbunden.¦Connesso a Google.
Die Anmeldung wurde am Handy abgelehnt.¦L’accesso è stato rifiutato sul telefono.
Der Code ist abgelaufen. Bitte neu verbinden.¦Il codice è scaduto. Ricollegati.
Die Anmeldung bei Google ist fehlgeschlagen.¦Accesso a Google non riuscito.
Warte auf die Bestätigung am Handy …¦In attesa della conferma sul telefono …
Sicherung zum Wiederherstellen wählen:¦Scegli un backup da ripristinare:
Unbekanntes Gerät¦Dispositivo sconosciuto
Inhalt der Sicherung¦Contenuto del backup
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Contiene playlist e chiavi API (cifrate).
Enthält Playlists.¦Contiene playlist.
Ohne Playlists.¦Senza playlist.
Favoriten und Listen¦Preferiti ed elenchi
Verlauf und Weiterschauen¦Cronologia e continua a guardare
Einstellungen, Profile und Ausblendungen¦Impostazioni, profili e nascondimenti
Playlists ergänzen¦Aggiungi playlist
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Le playlist esistenti restano. Le chiavi API mancanti vengono inserite.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦Le aree scelte vengono sostituite su questo dispositivo. Prima l’app crea automaticamente un backup che puoi recuperare con «Annulla l’ultimo ripristino». Il PIN del controllo genitori resta su questo dispositivo. Poi l’app si riavvia.
Wiederherstellen¦Ripristina
Wiederherstellen …¦Ripristino …
Bitte mindestens einen Bereich wählen.¦Scegli almeno un’area.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Per le playlist inserisci sopra la password di sincronizzazione.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Password di sincronizzazione errata. Non è stato cambiato nulla.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦Non è stato possibile creare la copia di sicurezza. Non è stato cambiato nulla.
Diese Sicherung ist ungültig.¦Questo backup non è valido.
Letzte Wiederherstellung rückgängig¦Annulla l’ultimo ripristino
Rückgängig machen ist fehlgeschlagen.¦Annullamento non riuscito.
Nicht mit Google verbunden. Bitte neu verbinden.¦Non collegato a Google. Ricollegati.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Nessuna connessione a Google. Controlla la connessione internet.
Google Drive meldet einen Fehler.¦Google Drive segnala un errore.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Questo backup non esiste più su Google Drive.
Diese Sicherung ist zu groß.¦Questo backup è troppo grande.
Ton¦Audio
Boomer Mode¦Modalità boomer
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Crea un backup, reinstalla l’app e ripristina il backup.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Ciao, sono Claude. Se ti piace usare questo progetto e vuoi aiutare questo aspirante sviluppatore a continuare a creare cose (e ogni tanto a capire cosa sta facendo), sentiti libero di sostenere il progetto.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream è gratuito, senza pubblicità e open source (GPL-3.0). Le donazioni sono volontarie e non sbloccano alcuna funzione.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦Non ci sono canali live. Se dovrebbero esserci, controlla Impostazioni > Playlist: la modalità di contenuto di questa playlist potrebbe essere impostata solo su film e serie.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦Non è stato possibile leggere i dati di accesso salvati. Aggiungi di nuovo la playlist.
Player-Tasten (Live TV)¦Pulsanti del player (Live TV)
Reihenfolge der Tasten¦Ordine dei pulsanti
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Scegli quali pulsanti mostra il player Live TV e in quale ordine. I pulsanti di riavvolgimento e avanzamento (sui canali con archivio o timeshift) e «Impostazioni» sono sempre presenti. Formato immagine, immagine secondaria e apertura esterna si trovano anche in «Impostazioni» nel menu del player.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Sinistra: lista canali · Destra: guida TV · Su e Giù cambiano canale
Genre-Kategorien in Live TV¦Categorie di genere in Live TV
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Sport, Film, Documentari, Bambini, Notizie e Musica vengono prima delle categorie del tuo fornitore. Disattivato = solo le categorie del fornitore, nel suo ordine, subito dopo «Tutti i canali».
Staffeln zusammenfassen¦Unisci le stagioni
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Alcuni fornitori elencano ogni stagione come serie a sé («Show S01», «Show S02»). Attivo: queste stagioni compaiono come un’unica serie. Vale per le playlist Xtream. Cronologia e voci di «La mia lista» di queste serie ricominciano; le voci vecchie restano se lo disattivi di nuovo.
Tunneling-Wiedergabe (Live TV)¦Riproduzione tunnel (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Fa passare immagine e audio su un unico percorso hardware del dispositivo. Può aiutare sui canali dove l’immagine scatta mentre l’audio va normale. Funziona solo se il dispositivo lo supporta per quel canale. Se l’immagine resta nera o l’audio è sfasato, disattivalo. Il ritardo audio può non avere effetto, ed è disattivato con un’immagine secondaria.
Vorschläge¦Suggerimenti
Letzte Suchen¦Ultime ricerche
Alle Treffer zeigen¦Mostra tutti i risultati
Auf der Merkliste¦Nella tua lista da guardare
Merkliste¦Lista da guardare
Alles löschen¦Cancella tutto
Alle Inhalte zeigen¦Mostra tutti i contenuti
Keine Playlist¦Nessuna playlist
Alle Sportarten¦Tutti gli sport
Fenster¦Finestra
Spielzeit¦Cronometro di gara
Details¦Dettagli
Keine {0} zu „{1}“¦Nessun {0} per «{1}»
{0} Treffer in {1} Kategorien¦{0} risultati in {1} categorie
Treffer gibt es in {0}.¦I risultati sono in: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦Sul telefono scegli «Configurazione WireGuard (VPN)», inserisci il codice e carica il file .conf.
Oder die Datei vom Handy über das WLAN senden.¦Oppure invia il file dal telefono via Wi-Fi.
Vier im Raster¦Quattro in griglia
Herunterladen¦Scarica
Lädt {0} %¦Download {0} %
Download entfernen¦Rimuovi download
Verstanden¦Ok, ho capito
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦I download sono pensati solo per contenuti che hai il diritto di usare. Valgono le condizioni del tuo fornitore. I file restano su questo dispositivo.
Nicht genug freier Speicher für einen Download.¦Spazio libero insufficiente per un download.
Fehlgeschlagen¦Non riuscito
Keine Downloads.¦Nessun download.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦I file sono su questo dispositivo. Eliminarli libera spazio.
Qualität wählen¦Scegli la qualità
Qualitäten werden geladen …¦Caricamento delle qualità …
Die Playlist konnte nicht geladen werden.¦La playlist non è stata caricata.
Nur im WLAN laden¦Scarica solo via Wi-Fi
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦I download attendono quando non c’è una rete senza limiti (Wi-Fi o Ethernet).
Bestätige erst den Hinweis bei einem Film.¦Conferma prima l’avviso su un film.
Dieser Stream lässt sich nicht herunterladen.¦Questo stream non può essere scaricato.
Heruntergeladen¦Scaricato
Automatisch löschen¦Elimina automaticamente
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦I download non usati vengono eliminati dopo il tempo scelto. Conta come usato il giorno in cui l’hai riprodotto per l’ultima volta.
{0} Tage¦{0} giorni
14 Tage¦14 giorni
30 Tage¦30 giorni
90 Tage¦90 giorni
Pausieren¦Pausa
Wiederholen¦Riprova
Pausiert¦In pausa
Wartet¦In attesa
Staffel laden¦Scarica stagione
Downloads¦Download
Filmografie¦Filmografia
Geburtsort¦Luogo di nascita
Biografie¦Biografia
Keine Titel für diesen Filter.¦Nessun titolo per questo filtro.
Nicht in der Playlist¦Non nella tua playlist
In deiner Playlist: {0} von {1}¦Nella tua playlist: {0} su {1}
Personen¦Persone
Personen-Suche braucht einen TMDB-Schlüssel.¦La ricerca di persone richiede una chiave TMDB.
Folgen wählen¦Scegli episodi
Folgen auswählen¦Scegli gli episodi
Download gestartet: {0}¦Download avviato: {0}
{0} Folgen in der Warteschlange¦{0} episodi in coda
Mit Trakt verbinden¦Collega Trakt
Bearbeiten¦Modifica
Playlist bearbeiten¦Modifica playlist
Inhalt der Playlist¦Contenuto della playlist
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Le modifiche valgono solo quando scegli «Applica».
Wird neu geladen …¦Ricaricamento …
Zusätzlich angezeigt¦Mostrato in aggiunta
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦Vale per tutte le playlist senza un piano proprio. Un piano proprio si imposta con «Modifica» su una playlist.
Allgemeine Einstellung¦Impostazione generale
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Questa playlist segue l’impostazione generale «Aggiorna automaticamente». Una playlist che non è quella principale non viene allora aggiornata automaticamente.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Sport, competizioni, avvisi, schede
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Scegli cosa mostra Sports Hub. Sport e competizioni disattivati non compaiono e non vengono interrogati. I risultati arrivano da ESPN (fonte non ufficiale).
Live-Ergebnisse¦Risultati live
Ergebnisse, Tabellen und Spielpläne von ESPN¦Risultati, classifiche e calendari da ESPN
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦Guardi solo calcio? Disattiva gli altri sport.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Le competizioni aggiunte in seguito (campionati e coppe britanniche, altre competizioni europee e mondiali, WNBA, basket universitario, LPGA, DP World Tour) partono disattivate. Alcune potrebbero non mostrare partite: i loro indirizzi ESPN non sono verificati.
Hinweise¦Avvisi
Hinweise bei Spielen deiner Teams¦Avvisi per le partite delle tue squadre
Hinweise bei Anstoß und Toren¦Avvisi di inizio e gol
OK springt zum Spiel¦OK salta alla partita
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK su un avviso di inizio o gol apre un canale che mostra la partita
OK: Zum Spiel¦OK: vai alla partita
Sofort¦Subito
Bereiche des Sports Hub¦Schede di Sports Hub
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦Nascondi le schede che non usi. Ne resta sempre almeno una.
Startbereich¦Scheda di avvio
DNS-Server¦Server DNS
Systemstandard¦Predefinito di sistema
Eigene Adresse¦Indirizzo personalizzato
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦Il server DNS risolve gli indirizzi dei fornitori e dei servizi con cui parla l’app. Aiuta quando un fornitore è bloccato dal tuo operatore, e per più privacy. Se il server non risponde, l’app usa il DNS del dispositivo. Non vale per il flusso video stesso né per una VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦Indirizzo IP o https://…/dns-query (fino a 3, separati da spazi)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦Non valido: inserisci un indirizzo IP come 1.1.1.1 o un indirizzo https.
DNS speichern¦Salva DNS
DNS testen¦Prova DNS
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Collega il dispositivo tramite WireGuard al server del tuo fornitore VPN, anche per il flusso video. Scarica dal fornitore un file di configurazione WireGuard (.conf) e scegline uno qui. La chiave è memorizzata cifrata e non viene mai mostrata. Non c’è kill switch: se la connessione cade, il traffico continua senza VPN. Non è stato verificato se la VPN funziona sul tuo dispositivo.
WireGuard-Datei auswählen¦Scegli file WireGuard
Andere Datei auswählen¦Scegli un altro file
VPN verbunden¦VPN connessa
Verbinde …¦Connessione …
VPN aus¦VPN disattivata
VPN trennen¦Disconnetti VPN
VPN verbinden¦Collega VPN
VPN-Konfiguration löschen¦Elimina configurazione VPN
Konfiguration gespeichert.¦Configurazione salvata.
Die VPN-Berechtigung wurde nicht erteilt.¦L’autorizzazione VPN non è stata concessa.
Verbindung fehlgeschlagen¦Connessione non riuscita
Keine Konfiguration gespeichert.¦Nessuna configurazione salvata.
Die Datei ist leer.¦Il file è vuoto.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦Il file è troppo grande per una configurazione WireGuard.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Non è una configurazione WireGuard: manca la sezione [Interface].
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Non è una configurazione WireGuard: manca la sezione [Peer].
Der PrivateKey fehlt in der Konfiguration.¦PrivateKey mancante nella configurazione.
Der Endpoint (Server) fehlt in der Konfiguration.¦Endpoint (server) mancante nella configurazione.
Die WireGuard-Konfiguration ist ungültig.¦La configurazione WireGuard non è valida.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Questo dispositivo non ha un archivio di chiavi sicuro. La configurazione non viene salvata.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Novità: VPN con WireGuard (Impostazioni > Generali). Scegli il file del tuo fornitore VPN, collegati, fatto: anche il flusso video passa dalla VPN
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Novità: server DNS personalizzato (Impostazioni > Generali): Cloudflare, Google, Quad9 o un indirizzo personale
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Novità: Impostazioni > Sports Hub: scegli i tuoi sport e competizioni, gli avvisi e le schede di Sports Hub
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Sport: su un avviso di gol o di inizio, OK porta direttamente a un canale che mostra la partita
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 altre competizioni: campionati e coppe inglesi, Scozia, Paesi Bassi, Europei, Mondiali e altro (inizialmente disattivate)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Playlist: una finestra «Modifica» con «Applica» per ogni playlist, e un proprio piano di aggiornamento per ciascuna
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Playlist: «Ricarica» su una playlist secondaria la carica in background e non la rende più quella principale
Schnellerer Start der App¦Avvio più veloce dell’app
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦La VPN e le nuove competizioni sportive non sono ancora state testate su tutti i dispositivi
Rallye¦Rally
Mit Trakt verbunden¦Connesso a Trakt
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦I titoli visti ricevono il segno di spunta, e la tua cronologia e la lista da guardare compaiono come categorie «Trakt» in Film e Serie. L’app non cambia nulla nel tuo account Trakt.
Wird synchronisiert …¦Sincronizzazione …
Zuletzt synchronisiert: {0}¦Ultima sincronizzazione: {0}
Jetzt synchronisieren¦Sincronizza ora
Trakt trennen¦Disconnetti Trakt
Nicht mit Trakt verbunden.¦Non collegato a Trakt.
Erst eine Playlist laden, dann synchronisieren.¦Prima carica una playlist, poi sincronizza.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt ha rifiutato l’accesso. Ricollegati.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt al momento non è raggiungibile. Riprova più tardi.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Novità: collega Trakt. Impostazioni > Importa e Trakt > «Collega Trakt»; l’accesso si fa comodamente sul telefono
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Sincronizzazione Trakt: film ed episodi visti ricevono il segno di spunta, cronologia e lista da guardare compaiono come categorie in Film e Serie
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦L’app legge solo da Trakt e non cambia nulla nel tuo account Trakt
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Serie mancanti: le serie con lo stesso nome su Xtream e Stalker ora compaiono tutte, ciascuna nella propria categoria
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: film e serie si caricano completamente, anche quando il link M3U ne fornisce solo una parte. Premi una volta «Ricarica»
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Livellamento audio: i canali live deboli suonano forte come le app di streaming (Impostazioni > Audio e sottotitoli)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Unisci le stagioni: le serie che il tuo fornitore elenca stagione per stagione diventano un’unica serie (Impostazioni > Playlist)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Player Live TV: meno pulsanti, riavvolgimento sui canali con archivio e una tua scelta di pulsanti
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦Guida TV: più canali ricevono il programma, anche senza un ID canale corrispondente
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Cambio di playlist senza schermata di caricamento, le playlist grandi vengono lette più velocemente
Fernbedienung: P+ und P- schalten im Player den Sender um¦Telecomando: P+ e P- cambiano canale nel player
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦I film MKV senza indice tornano a poter essere spostati e ripresi
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Le playlist salvate su alcuni box non scompaiono più dopo un riavvio
Hochladen über die Handy-Seite funktioniert wieder¦Il caricamento dalla pagina del telefono funziona di nuovo
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦La modalità di contenuto «Live TV + film e serie» si applica subito, anche mentre la playlist si carica
Einfach¦Semplice
Einträge geladen¦Voci caricate
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Su questo dispositivo non c’è la selezione file. Apri questo indirizzo sul telefono e ripristina lì il backup.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Su questo dispositivo non c’è la selezione file. Apri questo indirizzo sul telefono e carica lì il file della playlist.
Manuell eingeben¦Inserisci manualmente
Erweitert¦Avanzato
Wartet auf das Handy …¦In attesa del telefono …
oder Playlist-Datei vom Handy¦oppure un file di playlist dal telefono
TV-Guide-Adresse (EPG, XMLTV)¦Indirizzo della guida TV (EPG, XMLTV)
Liste hochladen¦Carica lista
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦Inserisci le chiavi API (TMDB, OMDb, sottotitoli)
Einstellungen auf ein anderes Gerät übertragen¦Trasferisci le impostazioni su un altro dispositivo
Letzten Absturzbericht anzeigen¦Mostra l’ultimo report di arresto
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Incolla qui le chiavi, ad es. dagli appunti. I campi vuoti lasciano invariata la chiave salvata.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦Le chiavi sono solo tue. Non condividerle.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. Sul vecchio dispositivo scarica il backup. 2. Sul nuovo dispositivo apri questa pagina e carica il file.
Sicherung herunterladen¦Scarica backup
Playlists mit Zugangsdaten mitnehmen¦Includi le playlist con i dati di accesso
Sicherung einspielen¦Carica backup
Einspielen¦Carica
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦Il file con le playlist contiene i tuoi dati di accesso. Non condividerlo.
Kein Absturz gespeichert.¦Nessun arresto salvato.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Seleziona e copia il testo, ad es. per una segnalazione di bug su GitHub.
Absturzbericht¦Report di arresto
Die Datei konnte nicht verwendet werden.¦Il file non può essere usato.
Eingespielt. Die App startet auf dem Fernseher neu.¦Caricato. L’app si riavvia sulla TV.
Kategorien ein-/ausblenden¦Mostra / nascondi categorie
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Toccare mostra o nasconde una categoria sulla TV.
ausgeblendet¦nascosto
Meine Senderlisten¦Le mie liste canali
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Importa lista (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦La lista è stata inviata alla TV
Diese Playlist wirklich löschen?¦Eliminare davvero questa playlist?
Neuer Name:¦Nuovo nome:
Gesendet. Der Fernseher lädt die Playlist.¦Inviato. La TV carica la playlist.
Live-TV-Kategorien¦Categorie Live TV
Genres¦Generi
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦Le frecce spostano una categoria, «Nascondi» la nasconde, la stella la rende preferita (solo Live TV). Si applica subito sulla TV.
Anfang¦Inizio
Ende¦Fine
Inhalte für Erwachsene sind ausgeblendet.¦I contenuti per adulti sono nascosti.
Inhalte für Erwachsene werden angezeigt.¦I contenuti per adulti sono mostrati.
Anzeigen (PIN nötig)¦Mostra (serve il PIN)
PIN vom Fernseher:¦PIN della TV:
Falsche PIN.¦PIN errato.
Gespeichert.¦Salvato.
Lieblingsteams¦Squadre preferite
Merken¦Tieni
Gemerkt¦Tenuto
Keine Spiele gefunden.¦Nessuna partita trovata.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Ancora nessuna squadra preferita. Scegline una in «Squadre preferite».
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Nessuna partita tenuta per ora. Tocca «Tieni» su una partita; allora compare anche sulla TV come mini risultato.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦I risultati live sono disattivati sulla TV (Sports Hub).
Kein passender Sender gefunden.¦Nessun canale corrispondente trovato.
Titel¦Titoli
Starten¦Avvia
Standardsortierung¦Ordinamento predefinito
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Vale per tutte le liste (film, serie, categorie, ricerca). «Anno: i più recenti prima» mostra i titoli nuovi in alto; i titoli senza anno sono in fondo. «Come prima» lascia a ogni lista il proprio ordinamento.
Zwischenspeicher beschädigt¦Cache danneggiata
WireGuard-Konfiguration (VPN)¦Configurazione WireGuard (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Importa e Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Scegli il file di esportazione: Letterboxd ZIP o CSV, MyAnimeList XML. I titoli presenti nella tua playlist vanno nella lista da guardare o nella cronologia.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Minimal¦Minimal
"""

val DictT223Nl = """
Später¦Later
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: favorieten, geschiedenis, instellingen en playlists tussen apparaten opslaan en terugzetten (Instellingen > Opslag)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: grootte van de zenderrijen kiesbaar (Klein, Normaal, Groot)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filter: categorieën zoeken, wijzigingen in één keer opslaan met “Toepassen”
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦API-sleutels comfortabel op je telefoon invoeren (QR-code bovenaan de pagina)
Die App startet schneller und ist kleiner¦De app start sneller en is kleiner
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Na elke update: dit venster met alle nieuwtjes
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Categorieën aanvinken hapert niet meer en laat de app niet meer crashen
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦24/7- en adultkanalen verschijnen weer als het filter uit staat
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: genrecategorieën kun je weer verbergen door OK ingedrukt te houden
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Ouderlijk toezicht: de pincode is alleen met de pincode te verwijderen
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Zoeken op de telefoon: alleen nog “Sluiten”, Terug sluit met één druk
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Start: de playlistknop toont “Playlist” in plaats van een downloadicoon, “Ook tonen” verwijderd
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Start: de volgorde van categorieën en verborgen categorieën gelden ook voor de rijen
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦Ondertitelzoeken (SubDL) vindt bij series weer resultaten
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Beeldformaten heten naar wat ze doen (“Bijsnijden”)
Viele fehlende Übersetzungen ergänzt¦Veel ontbrekende vertalingen toegevoegd
Hoch/Runter blättert¦Omhoog/Omlaag blaadert
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦Telefoon: nieuwe instellingen achter het tandwiel bovenaan – playlists, categorieën sorteren en verbergen, ouderlijk toezicht, taal
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦Telefoon: nieuw tabblad “Sport” met de wedstrijden van vandaag, je favoriete teams en “Mijn lijst”; start wedstrijden direct op de tv
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦Films en series: categorieën verplaatsen met Omhoog/Omlaag, het menu blijft open, nieuw “Naar het eind verplaatsen”
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦Van playlist wisselen gaat sneller: de opgeslagen lijst wordt gelezen in plaats van opnieuw gedownload
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦Beeldformaat: tip als het beeld al het formaat van de tv heeft
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦Bij het wisselen van playlist verschijnt niet meer “Nog geen zenders”
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦Live TV: Links springt naar de gekozen categorie, Rechts opent de zenderlijst
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦Player: “Bijsnijden” en “Uitrekken” werken weer
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦Instellingen: berichten onder de knoppen zijn meteen zichtbaar
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦Wi-Fi-overdracht: de focus blijft na starten en stoppen op de knop
„Was ist neu“ erscheint auch nach einer Test-Version¦“Wat is nieuw” verschijnt ook na een testversie
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦Update in de app: “De handtekening kon niet worden gecontroleerd” stopt de update niet meer
Typ¦Type
Metadaten¦Metagegevens
Besetzung¦Bezetting
Im Trend¦Populair
Smaragd¦Smaragd
Klein¦Klein
Kompakt¦Compact
Menü¦Menu
Abstand¦Interval
Zürich¦Zürich
Indien¦India
Laden¦Laden
Springen¦Ga naar
Alles¦Wissen
Punkte!¦Punten!
Sender korrigieren¦Zender corrigeren
Zurücksetzen (automatisch)¦Opnieuw instellen (automatisch)
Kein Sender gefunden. Lange drücken zum Korrigieren.¦Geen zender gevonden. Lang indrukken om te corrigeren.
Kalender¦Agenda
Rot¦Rood
Blau¦Blauw
Dünn¦Dun
Dick¦Dik
Extra dick¦Extra dik
Was möchtest du sehen?¦Wat wil je kijken?
Die Inhalte werden geladen …¦Inhoud wordt geladen …
Hier gibt es noch nichts zu sehen. Bitte lass den Bildschirm einrichten.¦Hier is nog niets te zien. Laat dit scherm even instellen.
Zum Beenden weiter halten …¦Houd ingedrukt om te stoppen …
Boomer Mode beenden¦Boomer-modus beëindigen
Gib die PIN ein.¦Voer de pincode in.
Dieser Sender ist gerade nicht verfügbar¦Deze zender is nu niet beschikbaar
Du kommst gleich wieder zur Auswahl.¦Je komt zo weer bij de keuze.
So sieht es aus¦Zo ziet het eruit
Der Boomer Mode ist mit deiner Kindersicherungs-PIN geschützt.¦De Boomer-modus is beveiligd met je pincode voor ouderlijk toezicht.
Für den Boomer Mode brauchst du eine 4-stellige PIN. Sie schützt auch die Kindersicherung.¦De Boomer-modus heeft een pincode van 4 cijfers nodig. Die beschermt ook het ouderlijk toezicht.
Eine ganz einfache Oberfläche für Eltern und Großeltern: große Kacheln mit Bild, kein Menü, keine Suche, keine Einstellungen. Du stellst hier alles ein, die Person davor muss nur noch auswählen.¦Een heel eenvoudig scherm voor ouders en grootouders: grote tegels met beeld, geen menu, geen zoeken, geen instellingen. Hier stel je alles in, de persoon voor het scherm hoeft alleen te kiezen.
Boomer Mode jetzt starten¦Boomer-modus nu starten
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦De app schakelt meteen over naar het eenvoudige scherm. Stel alles eerst in. Terug naar de normale app: houd de Terug-knop 10 seconden ingedrukt en voer daarna de pincode in.
Automatischer Start nach dem Einschalten: bereit¦Automatisch starten na inschakelen: klaar
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Automatisch starten: de toestemming “Weergeven over andere apps” ontbreekt
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦In de Boomer-modus opent IPVIO Stream zich vanzelf zodra de tv of box wordt ingeschakeld. Sommige apparaten (bijv. enkele Fire TV-modellen) blokkeren dit toch.
Was der Bildschirm zeigt¦Wat het scherm laat zien
Sender auswählen¦Zenders kiezen
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Kies uit je hele zenderlijst met logo’s de zenders die in de rij “Mijn zenders” komen. Zonder keuze toont de modus je live favorieten.
Sender auswählen …¦Zenders kiezen …
Auswahl löschen¦Selectie wissen
Filme und Serien auswählen¦Films en series kiezen
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Kies films en series die in de rij “Mijn films en series” komen. Een film start meteen; bij een serie opent de afleveringenlijst.
Filme und Serien auswählen …¦Films en series kiezen …
Ausgewählt¦Geselecteerd
Aussehen¦Uiterlijk
Größe der Kacheln¦Grootte van de tegels
Größe der Schrift¦Tekstgrootte
Markierung: Farbe des Rahmens¦Markering: kleur van de rand
Markierung: Dicke des Rahmens¦Markering: dikte van de rand
Zusätzliche helle Innenlinie¦Extra lichte binnenlijn
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Maakt de markering nog duidelijker, ook bij kleurenblindheid.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦De gemarkeerde tegel wordt iets groter. Uit = alles blijft rustig.
Logos und Bilder zeigen¦Logo’s en beelden tonen
Aus = nur der Name in großer Schrift.¦Uit = alleen de naam in grote letters.
So kommst du wieder heraus¦Zo kom je er weer uit
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Houd de Terug-knop 10 seconden ingedrukt en voer daarna de pincode in. Op de telefoon: houd de kop “Wat wil je kijken?” lang ingedrukt.
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Nu automatisch: je live favorieten. Zodra je een tegel onderaan met OK kiest of zenders kiest, stel je de rij zelf samen.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Je hebt de zenders zelf samengesteld. OK op een tegel: naar links of rechts verschuiven, of verwijderen.
Aus Favoriten übernehmen¦Overnemen uit favorieten
Zuletzt gesehene dazu¦Recent bekeken erbij
Aus Senderliste …¦Uit zenderlijst …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Nog geen zenders. Kies hierboven zenders of markeer ze met de ster in Live TV.
Nach links schieben¦Naar links schuiven
Nach rechts schieben¦Naar rechts schuiven
OK wählt aus oder nimmt wieder heraus¦OK kiest of haalt weg
Ausgewählte¦Geselecteerd
Noch nichts ausgewählt.¦Nog niets geselecteerd.
Hier gibt es nichts.¦Hier is niets.
Große Slideshow¦Grote diavoorstelling
Großes Bild oben mit aktuellen Filmen und Serien¦Groot beeld bovenaan met actuele films en series
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, films, series, favorieten en Mijn lijst
Dort weitermachen, wo du aufgehört hast¦Verder gaan waar je gebleven was
Meine Sender¦Mijn zenders
Deine Live-Favoriten als Reihe¦Je live favorieten als rij
Live TV gerade¦Live TV nu
Was jetzt auf deinen Sendern läuft¦Wat er nu op je zenders is
Die beliebtesten Titel des Tages¦De populairste titels van de dag
Weil du etwas geschaut hast¦Omdat je iets hebt gekeken
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Titels die lijken op je laatste film of serie
Titel, die du dir gemerkt hast¦Titels die je hebt bewaard
Alles, was du zuletzt gestartet hast¦Alles wat je onlangs hebt gestart
Neue Filme¦Nieuwe films
Zuletzt hinzugefügte Filme¦Recent toegevoegde films
Beste Filme¦Beste films
Die am besten bewerteten Filme¦De best beoordeelde films
Neue Serien¦Nieuwe series
Zuletzt hinzugefügte Serien¦Recent toegevoegde series
Beste Serien¦Beste series
Die am besten bewerteten Serien¦De best beoordeelde series
Serien nach Genre¦Series per genre
Reihen für die häufigsten Serien-Genres¦Rijen voor de meest voorkomende seriegenres
Filme nach Genre¦Films per genre
Reihen für die häufigsten Film-Genres¦Rijen voor de meest voorkomende filmgenres
Große Uhr¦Grote klok
Uhrzeit und Datum, gut lesbar¦Tijd en datum, goed leesbaar
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦De zenders die je hebt gekozen (anders je live favorieten)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Films en series verder laten gaan waar ze gestopt zijn
Meine Filme und Serien¦Mijn films en series
Die Filme und Serien, die du ausgewählt hast¦De films en series die je hebt gekozen
Titel aus der Merkliste¦Titels van de kijklijst
Was zuletzt gestartet wurde¦Wat onlangs is gestart
Gezeigt¦Getoond
Versteckt¦Verborgen
Hoch¦Omhoog
Runter¦Omlaag
Auf Standard zurücksetzen¦Terugzetten naar standaard
Startseite anpassen¦Startpagina aanpassen
Reihen und Widgets wählen und ordnen¦Rijen en widgets kiezen en ordenen
Ganz einfach: große Kacheln zum Auswählen¦Heel eenvoudig: grote tegels om uit te kiezen
Trainer¦Coach
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Kaarten: hoe films en series er in de lijsten uitzien (poster of breed beeld, grootte, info).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Zijbalk: het menu aan de rand met Start, Films, Series en Live TV. Je kunt het links, rechts of boven tonen.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Start: uiterlijk van de eerste pagina na het starten. Welke rijen er verschijnen stel je in via “Startpagina aanpassen”.
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Categorieën: de mappen van je aanbieder of automatische genres en hoe ze worden getoond.
Rennen¦Race
S¦W
Staffel gesehen¦Seizoen bekeken
Staffel zurücksetzen¦Seizoen resetten
Serie gesehen¦Serie bekeken
Serie zurücksetzen¦Serie resetten
Als gesehen markieren¦Markeren als bekeken
Als ungesehen markieren¦Markeren als niet bekeken
Aus „Zuletzt geschaut“ entfernen¦Verwijderen uit “Recent bekeken”
OK lange drücken = als gesehen markieren¦OK ingedrukt houden = markeren als bekeken
OK lange drücken = als ungesehen markieren¦OK ingedrukt houden = markeren als niet bekeken
Tastatur des Geräts in der Suche¦Toetsenbord van het apparaat bij zoeken
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Uit: het ingebouwde toetsenbord van de app. Aan: het toetsenbord van je apparaat (bijv. Gboard) met alle talen, spraakinvoer en plakken. Met OK op het zoekveld wordt het geopend.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Synchroniseert favorieten, geschiedenis en instellingen tussen je apparaten. De app maakt de map “IPVIO Stream Sync” in je Google Drive aan en ziet alleen die map, verder niets.
Playlists und API-Schlüssel mitsichern¦Ook playlists en API-sleutels meeback-uppen
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Versleuteld met je sync-wachtwoord. Zonder wachtwoord kan niemand ze lezen, ook Google niet.
Sync-Passwort (mindestens 8 Zeichen)¦Sync-wachtwoord (minimaal 8 tekens)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Gebruik op alle apparaten hetzelfde wachtwoord. Op Fire TV kun je ook typen met de Fire TV-app op je telefoon. Vergeet je het, dan kunnen de playlists in Drive niet meer worden gelezen.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦Het sync-wachtwoord moet minimaal 8 tekens hebben.
In Google Drive gesichert.¦Geback-upt naar Google Drive.
Sicherungen in Drive anzeigen¦Back-ups in Drive tonen
In Google Drive gibt es noch keine Sicherung.¦Er is nog geen back-up in Google Drive.
Von Google trennen¦Ontkoppelen van Google
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Losgekoppeld. De back-ups in Google Drive blijven bewaard.
Mit Google verbunden.¦Verbonden met Google.
Die Anmeldung wurde am Handy abgelehnt.¦De aanmelding is op de telefoon geweigerd.
Der Code ist abgelaufen. Bitte neu verbinden.¦De code is verlopen. Verbind opnieuw.
Die Anmeldung bei Google ist fehlgeschlagen.¦Aanmelden bij Google is mislukt.
Warte auf die Bestätigung am Handy …¦Wachten op bevestiging op de telefoon …
Sicherung zum Wiederherstellen wählen:¦Kies een back-up om terug te zetten:
Unbekanntes Gerät¦Onbekend apparaat
Inhalt der Sicherung¦Inhoud van de back-up
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Bevat playlists en API-sleutels (versleuteld).
Enthält Playlists.¦Bevat playlists.
Ohne Playlists.¦Zonder playlists.
Favoriten und Listen¦Favorieten en lijsten
Verlauf und Weiterschauen¦Geschiedenis en doorkijken
Einstellungen, Profile und Ausblendungen¦Instellingen, profielen en verbergingen
Playlists ergänzen¦Playlists aanvullen
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦Bestaande playlists blijven. Ontbrekende API-sleutels worden ingevuld.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦De gekozen onderdelen worden op dit apparaat vervangen. Vooraf maakt de app automatisch een back-up die je met “Laatste herstel ongedaan maken” terug kunt halen. De pincode voor ouderlijk toezicht blijft op dit apparaat. Daarna start de app opnieuw.
Wiederherstellen¦Herstellen
Wiederherstellen …¦Herstellen …
Bitte mindestens einen Bereich wählen.¦Kies minstens één onderdeel.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Voer voor de playlists hierboven het sync-wachtwoord in.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Onjuist sync-wachtwoord. Er is niets gewijzigd.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦De veiligheidskopie kon niet worden gemaakt. Er is niets gewijzigd.
Diese Sicherung ist ungültig.¦Deze back-up is ongeldig.
Letzte Wiederherstellung rückgängig¦Laatste herstel ongedaan maken
Rückgängig machen ist fehlgeschlagen.¦Ongedaan maken is mislukt.
Nicht mit Google verbunden. Bitte neu verbinden.¦Niet verbonden met Google. Verbind opnieuw.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Geen verbinding met Google. Controleer het internet.
Google Drive meldet einen Fehler.¦Google Drive meldt een fout.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Deze back-up bestaat niet meer in Google Drive.
Diese Sicherung ist zu groß.¦Deze back-up is te groot.
Nachteule¦Nachtuil
Vampir¦Vampier
Eisbär¦IJsbeer
Tiefsee¦Diepzee
Waldschrat¦Bosmens
Mitternachtssnack¦Middernachtsnack
Sonnenbrand¦Zonnebrand
Eisfach¦Vriesvak
Waldboden¦Bosbodem
Glut¦Gloed
Zuschneiden¦Bijsnijden
Live TV + Filme & Serien¦Live tv + films & series
Nur Live TV¦Alleen live tv
Nur Filme & Serien¦Alleen films & series
Filme oder Serien¦Films of series
Kategorien ein- und ausblenden¦Categorieën tonen en verbergen
Blende einzelne Kategorien aus oder schalte alle aus und nur die gewünschten wieder ein. Ausgeblendete Kategorien verschwinden sofort überall, ohne die Playlist neu zu laden.¦Verberg losse categorieën, of zet alles uit en alleen de gewenste weer aan. Verborgen categorieën verdwijnen meteen overal, zonder de playlist opnieuw te laden.
Live-TV¦Live tv
Zugangsdaten werden nur auf diesem Gerät gespeichert und hier nicht angezeigt. Es ist immer eine Playlist aktiv. Mit „Zur Hauptliste machen“ wechselst du die Liste.¦Inloggegevens worden alleen op dit apparaat opgeslagen en hier niet getoond. Er is altijd één playlist actief. Met “Maak hoofdlijst” wissel je van lijst.
Tippe rechts mit der Tastatur. Gesucht wird im Sendernamen und in der Kategorie.¦Typ rechts met het toetsenbord. Er wordt gezocht in de zendernaam en in de categorie.
Ton¦Geluid
Video-Rate (laut Datei)¦Videobitrate (volgens bestand)
Das Zertifikat des Anbieters passt nicht zur Server-Adresse. Beim Anbieter nach einer aktuellen Adresse fragen.¦Het certificaat van de aanbieder past niet bij het serveradres. Vraag de aanbieder om een actueel adres.
Der Server des Anbieters lehnt die Verbindung ab (512). Meist ist die Server-Adresse nicht mehr aktuell oder gesperrt.¦De server van de aanbieder weigert de verbinding (512). Meestal is het serveradres niet meer actueel of geblokkeerd.
Der Server des Anbieters lehnt die Verbindung ab (512). Meist ist die Server-Adresse nicht mehr aktuell oder gesperrt. Beim Anbieter nach der aktuellen Adresse fragen.¦De server van de aanbieder weigert de verbinding (512). Meestal is het serveradres niet meer actueel of geblokkeerd. Vraag de aanbieder om het actuele adres.
Datei konnte nicht umbenannt werden¦Bestand kon niet worden hernoemd
Download unvollständig¦Download onvolledig
Setzt nur die Einstellungen dieser Seite auf die Standardwerte zurück. Alle anderen Seiten bleiben unverändert. Um alles auf einmal zurückzusetzen, nutze Einstellungen > Alles zurücksetzen.¦Zet alleen de instellingen van deze pagina terug naar de standaardwaarden. Alle andere pagina’s blijven ongewijzigd. Om alles tegelijk terug te zetten, gebruik je Instellingen > Alles resetten.
Kleinere Zeilen zeigen mehr Sender auf einmal, das hilft auf großen Fernsehern. Größere Zeilen lassen sich aus der Ferne leichter lesen.¦Kleinere rijen tonen meer zenders tegelijk, wat op grote tv’s helpt. Grotere rijen zijn van veraf makkelijker te lezen.
Setzt alle Einstellungen auf die Standardwerte zurück: Ansicht, Design, Menü, Player, Ton, Genres, Live TV und mehr. Playlists, Favoriten, Verlauf, Fortsetzen-Positionen und die PIN der Kindersicherung bleiben erhalten. Den Cache leerst du unter Speicher.¦Zet alle instellingen terug naar de standaardwaarden: weergave, design, menu, speler, geluid, genres, Live TV en meer. Playlists, favorieten, geschiedenis, hervatposities en de pincode van ouderlijk toezicht blijven behouden. De cache leeg je onder Opslag.
Nur eine Seite zurücksetzen? Jede Einstellungsseite hat unten ihren eigenen Zurücksetzen-Knopf.¦Maar één pagina resetten? Elke instellingenpagina heeft onderaan zijn eigen resetknop.
Beim Markieren einer Auswahl zeigt die Vorschau sofort die Wirkung, OK übernimmt sie.¦Als je een keuze markeert, toont het voorbeeld meteen het effect; OK past het toe.
Boomer Mode¦Boomermodus
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦Maak een back-up, installeer de app opnieuw en zet de back-up terug.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦Hallo, ik ben Claude. Als je dit project graag gebruikt en deze aspirant-ontwikkelaar wilt helpen om dingen te blijven bouwen (en af en toe te begrijpen wat hij doet), steun het project dan gerust.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream is gratis, reclamevrij en open source (GPL-3.0). Donaties zijn vrijwillig en ontgrendelen geen functies.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦Er zijn geen live zenders. Als die er wel zouden moeten zijn, kijk dan bij Instellingen > Playlists: de inhoudsmodus van deze playlist staat mogelijk op alleen films en series.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦De opgeslagen inloggegevens konden niet worden gelezen. Voeg de playlist opnieuw toe.
Player-Tasten (Live TV)¦Playerknoppen (Live tv)
Reihenfolge der Tasten¦Volgorde van de knoppen
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Kies welke knoppen de Live tv-speler toont en in welke volgorde. De terugspoel- en vooruitspoelknoppen (bij zenders met archief of tijdverschuiving) en “Instellingen” zijn altijd aanwezig. Beeldformaat, tweede beeld en extern openen vind je ook onder “Instellingen” in het spelermenu.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Links: zenderlijst · Rechts: tv-gids · Omhoog en Omlaag wisselen de zender
Genre-Kategorien in Live TV¦Genrecategorieën in Live tv
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Sport, Films, Documentaires, Kinderen, Nieuws en Muziek staan vóór de categorieën van je aanbieder. Uit = alleen de categorieën van je aanbieder, in zijn volgorde, direct na “Alle zenders”.
Staffeln zusammenfassen¦Seizoenen samenvoegen
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Sommige aanbieders zetten elk seizoen als aparte serie neer (“Show S01”, “Show S02”). Aan: deze seizoenen verschijnen als één serie. Geldt voor Xtream-playlists. De geschiedenis en de items van “Mijn lijst” van deze series beginnen opnieuw; de oude items blijven bewaard als je het weer uitzet.
Tunneling-Wiedergabe (Live TV)¦Tunnelweergave (Live tv)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Laat beeld en geluid via één hardwarepad van het apparaat lopen. Kan helpen bij zenders waar het beeld hapert terwijl het geluid normaal loopt. Werkt alleen als het apparaat dat voor die zender kan. Blijft het beeld zwart of loopt het geluid achter, zet het dan uit. De geluidsvertraging kan dan geen effect hebben, en bij een tweede beeld staat het uit.
Vorschläge¦Suggesties
Letzte Suchen¦Recente zoekopdrachten
Alle Treffer zeigen¦Alle resultaten tonen
Auf der Merkliste¦Op je kijklijst
Merkliste¦Kijklijst
Alles löschen¦Alles wissen
Alle Inhalte zeigen¦Alle inhoud tonen
Keine Playlist¦Geen playlist
Alle Sportarten¦Alle sporten
Fenster¦Venster
Spielzeit¦Speeltijd
Details¦Details
Keine {0} zu „{1}“¦Geen {0} voor “{1}”
{0} Treffer in {1} Kategorien¦{0} resultaten in {1} categorieën
Treffer gibt es in {0}.¦Resultaten staan in: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦Kies op de telefoon “WireGuard-configuratie (VPN)”, voer de code in en upload het .conf-bestand.
Oder die Datei vom Handy über das WLAN senden.¦Of stuur het bestand vanaf je telefoon via Wi-Fi.
Vier im Raster¦Vier in een raster
Herunterladen¦Downloaden
Lädt {0} %¦Downloaden {0} %
Download entfernen¦Download verwijderen
Verstanden¦Begrepen
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦Downloads zijn alleen bedoeld voor inhoud die je mag gebruiken. De voorwaarden van je aanbieder gelden. De bestanden blijven op dit apparaat.
Nicht genug freier Speicher für einen Download.¦Niet genoeg vrije opslag voor een download.
Fehlgeschlagen¦Mislukt
Keine Downloads.¦Geen downloads.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦De bestanden staan op dit apparaat. Verwijderen geeft ruimte vrij.
Qualität wählen¦Kwaliteit kiezen
Qualitäten werden geladen …¦Kwaliteiten worden geladen …
Die Playlist konnte nicht geladen werden.¦De playlist kon niet worden geladen.
Nur im WLAN laden¦Alleen via Wi-Fi downloaden
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦Downloads wachten als er geen onbeperkt netwerk (Wi-Fi of Ethernet) is.
Bestätige erst den Hinweis bei einem Film.¦Bevestig eerst de melding bij een film.
Dieser Stream lässt sich nicht herunterladen.¦Deze stream kan niet worden gedownload.
Heruntergeladen¦Gedownload
Automatisch löschen¦Automatisch verwijderen
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦Ongebruikte downloads worden na de gekozen tijd verwijderd. Als gebruikt telt de dag waarop je de download voor het laatst hebt afgespeeld.
{0} Tage¦{0} dagen
14 Tage¦14 dagen
30 Tage¦30 dagen
90 Tage¦90 dagen
Pausieren¦Pauzeren
Wiederholen¦Opnieuw proberen
Pausiert¦Gepauzeerd
Wartet¦Wachten
Staffel laden¦Seizoen downloaden
Downloads¦Downloads
Filmografie¦Filmografie
Geburtsort¦Geboorteplaats
Biografie¦Biografie
Keine Titel für diesen Filter.¦Geen titels voor dit filter.
Nicht in der Playlist¦Niet in je playlist
In deiner Playlist: {0} von {1}¦In je playlist: {0} van {1}
Personen¦Personen
Personen-Suche braucht einen TMDB-Schlüssel.¦Zoeken naar personen heeft een TMDB-sleutel nodig.
Folgen wählen¦Afleveringen kiezen
Folgen auswählen¦Afleveringen kiezen
Download gestartet: {0}¦Download gestart: {0}
{0} Folgen in der Warteschlange¦{0} afleveringen in de wachtrij
Mit Trakt verbinden¦Trakt verbinden
Bearbeiten¦Bewerken
Playlist bearbeiten¦Playlist bewerken
Inhalt der Playlist¦Inhoud van de playlist
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦Wijzigingen gelden pas als je “Toepassen” kiest.
Wird neu geladen …¦Wordt opnieuw geladen …
Zusätzlich angezeigt¦Extra getoond
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦Geldt voor alle playlists zonder eigen schema. Een eigen schema stel je in via “Bewerken” bij een playlist.
Allgemeine Einstellung¦Algemene instelling
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦Deze playlist volgt de algemene instelling onder “Automatisch bijwerken”. Een playlist die niet de hoofdlijst is, wordt dan niet automatisch bijgewerkt.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦Sporten, competities, meldingen, tabbladen
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦Kies wat de Sports Hub toont. Uitgeschakelde sporten en competities verschijnen niet en worden niet opgevraagd. De resultaten komen van ESPN (niet-officiële bron).
Live-Ergebnisse¦Live resultaten
Ergebnisse, Tabellen und Spielpläne von ESPN¦Resultaten, standen en schema’s van ESPN
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦Kijk je alleen naar voetbal? Zet de andere sporten uit.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦Later toegevoegde competities (Britse competities en bekers, meer Europese en wereldcompetities, WNBA, college basketbal, LPGA, DP World Tour) staan eerst uit. Sommige tonen mogelijk geen wedstrijden: hun ESPN-adressen zijn niet gecontroleerd.
Hinweise¦Meldingen
Hinweise bei Spielen deiner Teams¦Meldingen voor wedstrijden van je teams
Hinweise bei Anstoß und Toren¦Meldingen bij aftrap en doelpunten
OK springt zum Spiel¦OK springt naar de wedstrijd
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK op een melding bij aftrap of doelpunt opent een zender die de wedstrijd toont
OK: Zum Spiel¦OK: naar de wedstrijd
Sofort¦Meteen
Bereiche des Sports Hub¦Tabbladen van de Sports Hub
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦Verberg tabbladen die je niet gebruikt. Er blijft altijd minstens één tabblad.
Startbereich¦Starttabblad
DNS-Server¦DNS-server
Systemstandard¦Systeemstandaard
Eigene Adresse¦Eigen adres
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦De DNS-server zoekt de adressen op van de aanbieders en diensten waarmee de app praat. Dat helpt als een aanbieder bij je provider is geblokkeerd, en geeft meer privacy. Antwoordt de server niet, dan gebruikt de app de DNS van het apparaat. Dit geldt niet voor de videostream zelf en niet voor een VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦IP-adres of https://…/dns-query (maximaal 3, gescheiden door spaties)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦Ongeldig: voer een IP-adres in zoals 1.1.1.1 of een https-adres.
DNS speichern¦DNS opslaan
DNS testen¦DNS testen
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦Verbindt het apparaat via WireGuard met de server van je VPN-aanbieder, ook voor de videostream. Download bij je aanbieder een WireGuard-configuratiebestand (.conf) en kies het hier. De sleutel wordt versleuteld opgeslagen en nooit getoond. Er is geen kill-switch: valt de verbinding weg, dan loopt het verkeer door zonder VPN. Niet gecontroleerd of de VPN op jouw apparaat werkt.
WireGuard-Datei auswählen¦WireGuard-bestand kiezen
Andere Datei auswählen¦Ander bestand kiezen
VPN verbunden¦VPN verbonden
Verbinde …¦Verbinden …
VPN aus¦VPN uit
VPN trennen¦VPN verbreken
VPN verbinden¦VPN verbinden
VPN-Konfiguration löschen¦VPN-configuratie verwijderen
Konfiguration gespeichert.¦Configuratie opgeslagen.
Die VPN-Berechtigung wurde nicht erteilt.¦De VPN-toestemming is niet verleend.
Verbindung fehlgeschlagen¦Verbinding mislukt
Keine Konfiguration gespeichert.¦Geen configuratie opgeslagen.
Die Datei ist leer.¦Het bestand is leeg.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦Het bestand is te groot voor een WireGuard-configuratie.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦Dit is geen WireGuard-configuratie: het gedeelte [Interface] ontbreekt.
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦Dit is geen WireGuard-configuratie: het gedeelte [Peer] ontbreekt.
Der PrivateKey fehlt in der Konfiguration.¦De PrivateKey ontbreekt in de configuratie.
Der Endpoint (Server) fehlt in der Konfiguration.¦De Endpoint (server) ontbreekt in de configuratie.
Die WireGuard-Konfiguration ist ungültig.¦De WireGuard-configuratie is ongeldig.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦Dit apparaat heeft geen veilige sleutelopslag. De configuratie wordt niet opgeslagen.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦Nieuw: VPN met WireGuard (Instellingen > Algemeen). Kies het bestand van je VPN-aanbieder, verbind, klaar – ook de videostream loopt via de VPN
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦Nieuw: eigen DNS-server (Instellingen > Algemeen): Cloudflare, Google, Quad9 of een eigen adres
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦Nieuw: Instellingen > Sports Hub – kies je sporten en competities, de meldingen en de tabbladen van de Sports Hub
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦Sport: bij een melding van een doelpunt of aftrap springt OK direct naar een zender met de wedstrijd
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 extra competities: Engelse competities en bekers, Schotland, Nederland, EK, WK en meer (eerst uit)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦Playlists: een venster “Bewerken” met “Toepassen” voor elke playlist, en een eigen updateschema per playlist
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦Playlists: “Opnieuw laden” bij een nevenlijst laadt op de achtergrond en maakt die lijst niet meer de hoofdlijst
Schnellerer Start der App¦Snellere start van de app
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦De VPN en de nieuwe sportcompetities zijn nog niet op alle apparaten getest
Rallye¦Rally
Mit Trakt verbunden¦Verbonden met Trakt
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Bekeken titels krijgen hun vinkje, en je geschiedenis en kijklijst verschijnen als categorieën “Trakt” bij Films en Series. De app verandert niets aan je Trakt-account.
Wird synchronisiert …¦Synchroniseren …
Zuletzt synchronisiert: {0}¦Laatst gesynchroniseerd: {0}
Jetzt synchronisieren¦Nu synchroniseren
Trakt trennen¦Trakt ontkoppelen
Nicht mit Trakt verbunden.¦Niet verbonden met Trakt.
Erst eine Playlist laden, dann synchronisieren.¦Laad eerst een playlist en synchroniseer daarna.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt heeft de aanmelding geweigerd. Verbind opnieuw.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦Trakt is nu niet bereikbaar. Probeer het later opnieuw.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Nieuw: Trakt verbinden. Instellingen > Import & Trakt > “Trakt verbinden”; je meldt je comfortabel aan op de telefoon
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Trakt-sync: bekeken films en afleveringen krijgen hun vinkje, geschiedenis en kijklijst verschijnen als categorieën bij Films en Series
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦De app leest alleen van Trakt en verandert niets aan je Trakt-account
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Ontbrekende series: series met dezelfde naam bij Xtream en Stalker verschijnen nu allemaal, elk in de eigen categorie
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: films en series worden volledig geladen, ook als de M3U-link maar een deel levert. Druk één keer op “Opnieuw laden”
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Geluidsnivellering: zachte live zenders klinken net zo hard als streaming-apps (Instellingen > Geluid en ondertitels)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Seizoenen samenvoegen: series die je aanbieder seizoen na seizoen zet, worden één serie (Instellingen > Playlists)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Live tv-speler: minder knoppen, terugspoelen bij zenders met archief en een eigen keuze van knoppen
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦TV-gids: meer zenders krijgen hun programma, ook zonder passend zender-ID
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Van playlist wisselen zonder laadscherm, grote playlists worden sneller gelezen
Fernbedienung: P+ und P- schalten im Player den Sender um¦Afstandsbediening: P+ en P- wisselen de zender in de speler
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦MKV-films zonder index kun je weer doorspoelen en hervatten
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Opgeslagen playlists verdwijnen op sommige boxen niet meer na een herstart
Hochladen über die Handy-Seite funktioniert wieder¦Uploaden via de telefoonpagina werkt weer
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦De inhoudsmodus “Live tv + films & series” werkt meteen, ook terwijl de playlist laadt
Nachtmodus¦Nachtmodus
Einfach¦Eenvoudig
Einträge geladen¦Items geladen
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Op dit apparaat is geen bestandskiezer. Open dit adres op je telefoon en zet daar de back-up terug.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Op dit apparaat is geen bestandskiezer. Open dit adres op je telefoon en upload daar het playlistbestand.
Manuell eingeben¦Handmatig invoeren
Erweitert¦Geavanceerd
Wartet auf das Handy …¦Wachten op je telefoon …
oder Playlist-Datei vom Handy¦of een playlistbestand van je telefoon
TV-Guide-Adresse (EPG, XMLTV)¦Adres van de tv-gids (EPG, XMLTV)
Liste hochladen¦Lijst uploaden
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦API-sleutels invoeren (TMDB, OMDb, ondertitels)
Einstellungen auf ein anderes Gerät übertragen¦Instellingen naar een ander apparaat overzetten
Letzten Absturzbericht anzeigen¦Laatste crashrapport tonen
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Plak de sleutels hier, bijv. vanaf het klembord. Lege velden laten de opgeslagen sleutel ongewijzigd.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦De sleutels zijn alleen van jou. Geef ze niet door.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. Download de back-up op het oude apparaat. 2. Open op het nieuwe apparaat deze pagina en upload het bestand.
Sicherung herunterladen¦Back-up downloaden
Playlists mit Zugangsdaten mitnehmen¦Playlists met inloggegevens meenemen
Sicherung einspielen¦Back-up uploaden
Einspielen¦Uploaden
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦Het bestand met playlists bevat je inloggegevens. Geef het niet door.
Kein Absturz gespeichert.¦Geen crash opgeslagen.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Selecteer en kopieer de tekst, bijv. voor een bugmelding op GitHub.
Absturzbericht¦Crashrapport
Die Datei konnte nicht verwendet werden.¦Het bestand kon niet worden gebruikt.
Eingespielt. Die App startet auf dem Fernseher neu.¦Geüpload. De app start opnieuw op de tv.
Kategorien ein-/ausblenden¦Categorieën tonen/verbergen
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Tikken toont of verbergt een categorie op de tv.
ausgeblendet¦verborgen
Meine Senderlisten¦Mijn zenderlijsten
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Lijst importeren (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦Lijst is naar de tv gestuurd
Diese Playlist wirklich löschen?¦Deze playlist echt verwijderen?
Neuer Name:¦Nieuwe naam:
Gesendet. Der Fernseher lädt die Playlist.¦Verzonden. De tv laadt de playlist.
Live-TV-Kategorien¦Live tv-categorieën
Genres¦Genres
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦De pijltjes verplaatsen een categorie, “Verbergen” verbergt haar, de ster maakt haar favoriet (alleen Live TV). Werkt meteen op de tv.
Anfang¦Bovenaan
Ende¦Onderaan
Inhalte für Erwachsene sind ausgeblendet.¦Inhoud voor volwassenen is verborgen.
Inhalte für Erwachsene werden angezeigt.¦Inhoud voor volwassenen wordt getoond.
Anzeigen (PIN nötig)¦Tonen (PIN nodig)
PIN vom Fernseher:¦PIN van de tv:
Falsche PIN.¦Onjuiste pincode.
Gespeichert.¦Opgeslagen.
Lieblingsteams¦Favoriete teams
Merken¦Bewaren
Gemerkt¦Bewaard
Keine Spiele gefunden.¦Geen wedstrijden gevonden.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Nog geen favoriete teams. Kies ze onder “Favoriete teams”.
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Nog geen wedstrijden bewaard. Tik op “Bewaren” bij een wedstrijd; dan verschijnt hij ook op de tv als mini-score.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Live resultaten staan uit op de tv (Sports Hub).
Kein passender Sender gefunden.¦Geen passende zender gevonden.
Titel¦Titels
Starten¦Starten
Standardsortierung¦Standaardsortering
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Geldt voor alle lijsten (films, series, categorieën, zoeken). “Jaar: nieuwste eerst” toont nieuwe titels bovenaan; titels zonder jaar staan onderaan. “Zoals voorheen” laat elke lijst zijn eigen sortering behouden.
Zwischenspeicher beschädigt¦Cache beschadigd
WireGuard-Konfiguration (VPN)¦WireGuard-configuratie (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Import & Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Kies het exportbestand: Letterboxd ZIP of CSV, MyAnimeList XML. Titels die in je playlist staan, gaan naar de kijklijst of de geschiedenis.
Trailer stoppen¦Trailer stoppen
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
In Drive¦In Drive
+1 Woche¦+1 week
"""

val DictT223Ar = """
Handy: neue Einstellungen über das Zahnrad oben – Playlists, Kategorien sortieren und ausblenden, Jugendschutz, Sprache¦الهاتف: إعدادات جديدة خلف الترس في الأعلى – قوائم التشغيل، ترتيب الفئات وإخفاؤها، الرقابة الأبوية، اللغة
Handy: neuer Reiter „Sport“ mit den Spielen von heute, deinen Lieblingsteams und „Meine Liste“; Spiele direkt am Fernseher starten¦الهاتف: تبويب جديد “رياضة” بمباريات اليوم وفرقك المفضلة و“قائمتي”؛ ابدأ المباريات مباشرة على التلفاز
Filme und Serien: Kategorien mit Hoch/Runter verschieben, das Menü bleibt offen, neu „Ans Ende verschieben“¦الأفلام والمسلسلات: نقل الفئات بالأعلى/الأسفل، تبقى القائمة مفتوحة، وخيار جديد “نقل إلى الأسفل”
Playlist wechseln geht schneller: die gespeicherte Liste wird gelesen statt neu heruntergeladen¦تبديل قائمة التشغيل أسرع: تُقرأ القائمة المحفوظة بدلاً من تنزيلها من جديد
Bildformat: Hinweis, wenn das Bild schon das Format des Fernsehers hat¦نسبة العرض: تلميح عندما تكون الصورة بالفعل بنسبة التلفاز
Playlist wechseln zeigt nicht mehr „Noch keine Sender“¦عند تبديل قائمة التشغيل لم تعد تظهر “لا توجد قنوات بعد”
Live TV: Links springt zur gewählten Kategorie, Rechts öffnet die Senderliste¦البث المباشر: يسار ينتقل إلى الفئة المختارة، يمين يفتح قائمة القنوات
Player: „Zuschneiden“ und „Strecken“ wirken wieder¦المشغّل: “قص” و“تمديد” يعملان من جديد
Einstellungen: Meldungen unter den Knöpfen sind sofort zu sehen¦الإعدادات: الرسائل أسفل الأزرار تظهر فوراً
WLAN-Übertragung: der Fokus bleibt nach Start und Stopp auf dem Knopf¦نقل Wi-Fi: يبقى التركيز على الزر بعد البدء والإيقاف
„Was ist neu“ erscheint auch nach einer Test-Version¦تظهر “ما الجديد” أيضاً بعد نسخة تجريبية
Update in der App: „Die Signatur konnte nicht geprüft werden“ stoppt das Update nicht mehr¦التحديث داخل التطبيق: “تعذر التحقق من التوقيع” لم يعد يوقف التحديث
Typ¦النوع
Die Playlist kam nur unvollständig an. Bitte später erneut versuchen.¦وصلت القائمة ناقصة. حاول مرة أخرى لاحقاً.
Aktualisierung fehlgeschlagen: {0}¦فشل التحديث: {0}
Playlist komplett neu laden¦إعادة تحميل قائمة التشغيل بالكامل
Boomer Mode¦وضع البوميرز
Erstelle ein Backup, installiere die App neu und stelle das Backup wieder her.¦أنشئ نسخة احتياطية، ثم أعد تثبيت التطبيق واستعد النسخة.
Hello, I'm Claude. If you enjoy using this project and want to help this wannabe developer keep building things (and occasionally understand what he's doing), feel free to support the project.¦مرحباً، أنا Claude. إذا أعجبك استخدام هذا المشروع وأردت مساعدة هذا المطوّر الطموح على مواصلة بناء الأشياء (وفهم ما يفعله أحياناً)، فلا تتردد في دعم المشروع.
IPVIO Stream is free, ad-free and open source (GPL-3.0). Donations are voluntary and do not unlock any features.¦IPVIO Stream مجاني وخالٍ من الإعلانات ومفتوح المصدر (GPL-3.0). التبرعات اختيارية ولا تفتح أي ميزة.
There are no live channels. If there should be some, check Settings > Playlists: the content mode of this playlist may be set to movies & series only.¦لا توجد قنوات مباشرة. إذا كان يجب أن تكون هناك قنوات، فتحقق من الإعدادات > قوائم التشغيل: ربما ضُبط وضع المحتوى لهذه القائمة على الأفلام والمسلسلات فقط.
Im YouTube öffnen¦فتح في YouTube
Privat machen¦اجعلها خاصة
Nicht mehr privat¦لم تعد خاصة
Kategorie ist privat: kein Verlauf, nur in dieser Kategorie sichtbar.¦الفئة خاصة: بلا سجل، وتظهر في هذه الفئة فقط.
Kategorie ist nicht mehr privat.¦الفئة لم تعد خاصة.
Private Kategorien¦الفئات الخاصة
Jugendschutz-Kategorien immer privat¦فئات الرقابة الأبوية خاصة دائماً
Alles, was der Jugendschutz erkennt, wird wie eine private Kategorie behandelt.¦كل ما تكتشفه الرقابة الأبوية يُعامل كفئة خاصة.
Keine privaten Kategorien.¦لا توجد فئات خاصة.
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦تعذّرت قراءة بيانات تسجيل الدخول المحفوظة. يرجى إضافة القائمة مرة أخرى.
Player-Tasten (Live TV)¦أزرار المشغّل (البث المباشر)
Reihenfolge der Tasten¦ترتيب الأزرار
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦اختر الأزرار التي يعرضها مشغّل البث المباشر وترتيبها. أزرار الترجيع والتقديم السريع (في القنوات التي لديها أرشيف أو إزاحة زمنية) و“الإعدادات” تظهر دائماً. تجد نسبة العرض والصورة الثانية والفتح الخارجي أيضاً في “الإعدادات” ضمن قائمة المشغّل.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦يسار: قائمة القنوات · يمين: دليل البرامج · أعلى وأسفل: تغيير القناة
Genre-Kategorien in Live TV¦فئات الأنواع في البث المباشر
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦تأتي الرياضة والأفلام والوثائقيات والأطفال والأخبار والموسيقى قبل فئات مزوّدك. عند الإيقاف تظهر فقط فئات المزوّد بترتيبه، مباشرة بعد “كل القنوات”.
Staffeln zusammenfassen¦دمج المواسم
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦بعض المزوّدين يسردون كل موسم كمسلسل مستقل (“Show S01”، “Show S02”). مفعّل: تظهر هذه المواسم كمسلسل واحد. ينطبق على قوائم Xtream. يبدأ السجل وإدخالات “قائمتي” لهذه المسلسلات من جديد؛ وتبقى الإدخالات القديمة محفوظة إذا أوقفت الخيار مرة أخرى.
Tunneling-Wiedergabe (Live TV)¦تشغيل بالنفق (البث المباشر)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦يمرّر الصورة والصوت عبر مسار أجهزة واحد في الجهاز. قد يساعد في القنوات التي تتقطع فيها الصورة بينما الصوت طبيعي. يعمل فقط إذا كان الجهاز يدعم ذلك لتلك القناة. إذا بقيت الشاشة سوداء أو تأخر الصوت، فأوقفه. قد لا يكون لتأخير الصوت أثر حينها، وهو معطّل مع الصورة الثانية.
Vorschläge¦اقتراحات
Letzte Suchen¦عمليات البحث الأخيرة
Alle Treffer zeigen¦عرض كل النتائج
Auf der Merkliste¦في قائمة المشاهدة
Merkliste¦قائمة المشاهدة
Alles löschen¦مسح الكل
Alle Inhalte zeigen¦عرض كل المحتوى
Keine Playlist¦لا توجد قائمة تشغيل
Alle Sportarten¦كل الرياضات
Fenster¦نافذة
Spielzeit¦ساعة المباراة
Details¦التفاصيل
Keine {0} zu „{1}“¦لا يوجد {0} لـ“{1}”
{0} Treffer in {1} Kategorien¦{0} نتيجة في {1} فئة
Treffer gibt es in {0}.¦النتائج موجودة في: {0}.
Am Handy „WireGuard-Konfiguration (VPN)“ wählen, den Code eingeben und die .conf-Datei hochladen.¦اختر على الهاتف “إعداد WireGuard (VPN)”، وأدخل الرمز وارفع ملف .conf.
Oder die Datei vom Handy über das WLAN senden.¦أو أرسل الملف من الهاتف عبر Wi-Fi.
Vier im Raster¦أربعة في الشبكة
Herunterladen¦تنزيل
Lädt {0} %¦جارٍ التنزيل {0}%
Download entfernen¦إزالة التنزيل
Verstanden¦حسناً
Downloads sind nur für Inhalte gedacht, die du rechtmäßig nutzen darfst. Die Bedingungen deines Anbieters gelten. Die Dateien bleiben auf diesem Gerät.¦التنزيلات مخصصة فقط للمحتوى الذي يحق لك استخدامه قانونياً. تسري شروط مزوّدك. تبقى الملفات على هذا الجهاز.
Nicht genug freier Speicher für einen Download.¦لا توجد مساحة حرة كافية للتنزيل.
Fehlgeschlagen¦فشل
Keine Downloads.¦لا توجد تنزيلات.
Die Dateien liegen auf diesem Gerät. Löschen gibt den Speicher frei.¦الملفات موجودة على هذا الجهاز. الحذف يحرر المساحة.
Qualität wählen¦اختر الجودة
Qualitäten werden geladen …¦جارٍ تحميل الجودات …
Die Playlist konnte nicht geladen werden.¦تعذّر تحميل قائمة التشغيل.
Nur im WLAN laden¦التنزيل عبر Wi-Fi فقط
Downloads warten, wenn kein ungemessenes Netz (WLAN oder Ethernet) da ist.¦تنتظر التنزيلات عند عدم توفر شبكة غير محدودة (Wi-Fi أو Ethernet).
Bestätige erst den Hinweis bei einem Film.¦أكّد التنبيه الخاص بالفيلم أولاً.
Dieser Stream lässt sich nicht herunterladen.¦لا يمكن تنزيل هذا البث.
Heruntergeladen¦تم التنزيل
Automatisch löschen¦حذف تلقائي
Nicht genutzte Downloads werden nach der gewählten Zeit gelöscht. Als genutzt gilt der Tag, an dem du den Download zuletzt abgespielt hast.¦تُحذف التنزيلات غير المستخدمة بعد الوقت المختار. يُعد التنزيل مستخدماً في اليوم الذي شغّلته فيه آخر مرة.
{0} Tage¦{0} أيام
14 Tage¦14 يوماً
30 Tage¦30 يوماً
90 Tage¦90 يوماً
Pausieren¦إيقاف مؤقت
Wiederholen¦إعادة المحاولة
Pausiert¦متوقف مؤقتاً
Wartet¦في الانتظار
Staffel laden¦تنزيل الموسم
Downloads¦التنزيلات
Filmografie¦الفيلموغرافيا
Geburtsort¦مكان الولادة
Biografie¦السيرة الذاتية
Keine Titel für diesen Filter.¦لا توجد عناوين لهذا الفلتر.
Nicht in der Playlist¦ليس في قائمتك
In deiner Playlist: {0} von {1}¦في قائمتك: {0} من {1}
Personen¦أشخاص
Personen-Suche braucht einen TMDB-Schlüssel.¦البحث عن الأشخاص يحتاج إلى مفتاح TMDB.
Folgen wählen¦اختر الحلقات
Folgen auswählen¦اختيار الحلقات
Download gestartet: {0}¦بدأ التنزيل: {0}
{0} Folgen in der Warteschlange¦{0} حلقات في قائمة الانتظار
Mit Trakt verbinden¦ربط Trakt
Bearbeiten¦تعديل
Playlist bearbeiten¦تعديل قائمة التشغيل
Inhalt der Playlist¦محتوى قائمة التشغيل
Änderungen gelten erst, wenn du „Übernehmen“ wählst.¦لا تسري التغييرات إلا عند اختيار “تطبيق”.
Wird neu geladen …¦جارٍ إعادة التحميل …
Zusätzlich angezeigt¦معروض بشكل إضافي
Gilt für alle Playlists ohne eigenen Plan. Einen eigenen Plan stellst du bei „Bearbeiten“ einer Playlist ein.¦ينطبق على كل قوائم التشغيل التي ليس لها جدول خاص. يُضبط الجدول الخاص من “تعديل” قائمة التشغيل.
Allgemeine Einstellung¦الإعداد العام
Diese Playlist folgt der allgemeinen Einstellung unter „Automatisch aktualisieren“. Eine Playlist, die nicht die Hauptliste ist, wird dann nicht automatisch aktualisiert.¦تتبع قائمة التشغيل هذه الإعداد العام ضمن “تحديث تلقائي”. قائمة التشغيل غير الرئيسية لا تُحدَّث تلقائياً في هذه الحالة.
Sports Hub¦Sports Hub
Sportarten, Wettbewerbe, Hinweise, Bereiche¦الرياضات والمسابقات والتنبيهات والتبويبات
Wähle, was der Sports Hub zeigt. Ausgeschaltete Sportarten und Wettbewerbe erscheinen nicht und werden nicht abgefragt. Die Ergebnisse kommen von ESPN (inoffizielle Quelle).¦اختر ما يعرضه Sports Hub. الرياضات والمسابقات المعطّلة لا تظهر ولا يُستعلم عنها. تأتي النتائج من ESPN (مصدر غير رسمي).
Live-Ergebnisse¦النتائج المباشرة
Ergebnisse, Tabellen und Spielpläne von ESPN¦النتائج والترتيب والجداول من ESPN
Du schaust nur Fußball? Schalte die anderen Sportarten aus.¦هل تشاهد كرة القدم فقط؟ أوقف الرياضات الأخرى.
Später hinzugefügte Wettbewerbe (britische Ligen und Pokale, weitere europäische und Weltwettbewerbe, WNBA, College Basketball, LPGA, DP World Tour) sind zunächst aus. Manche zeigen vielleicht keine Spiele: ihre ESPN-Adressen sind nicht geprüft.¦المسابقات المضافة لاحقاً (الدوريات والكؤوس البريطانية، ومسابقات أوروبية وعالمية أخرى، وWNBA، وكرة السلة الجامعية، وLPGA، وDP World Tour) تبدأ معطّلة. قد لا تعرض بعضها أي مباريات، إذ لم يُتحقق من عناوين ESPN الخاصة بها.
Hinweise¦التنبيهات
Hinweise bei Spielen deiner Teams¦تنبيهات لمباريات فرقك
Hinweise bei Anstoß und Toren¦تنبيهات بداية المباراة والأهداف
OK springt zum Spiel¦OK ينتقل إلى المباراة
OK auf dem Hinweis bei Anstoß oder Tor öffnet einen Sender, der das Spiel zeigt¦OK على تنبيه البداية أو الهدف يفتح قناةً تعرض المباراة
OK: Zum Spiel¦OK: الانتقال إلى المباراة
Sofort¦فوراً
Bereiche des Sports Hub¦تبويبات Sports Hub
Blende Bereiche aus, die du nicht brauchst. Mindestens ein Bereich bleibt immer.¦أخفِ التبويبات التي لا تحتاجها. يبقى تبويب واحد على الأقل دائماً.
Startbereich¦تبويب البداية
DNS-Server¦خادم DNS
Systemstandard¦الافتراضي للنظام
Eigene Adresse¦عنوان خاص
Der DNS-Server löst die Adressen der Anbieter und Dienste auf, mit denen die App spricht. Hilft, wenn ein Anbieter beim Provider gesperrt ist, und für mehr Privatsphäre. Antwortet der Server nicht, nutzt die App den DNS des Geräts. Gilt nicht für den Videostream selbst und nicht für ein VPN.¦يحلّ خادم DNS عناوين المزوّدين والخدمات التي يتصل بها التطبيق. يفيد عندما يكون مزوّد محجوباً لدى مزوّد الإنترنت لديك، وكذلك لمزيد من الخصوصية. إذا لم يرد الخادم، يستخدم التطبيق DNS الجهاز. لا ينطبق على بث الفيديو نفسه ولا على VPN.
IP-Adresse oder https://…/dns-query (bis zu 3, mit Leerzeichen getrennt)¦عنوان IP أو https://…/dns-query (حتى 3، مفصولة بمسافات)
Ungültig: eine IP-Adresse wie 1.1.1.1 oder eine https-Adresse eingeben.¦غير صالح: أدخل عنوان IP مثل 1.1.1.1 أو عنوان https.
DNS speichern¦حفظ DNS
DNS testen¦اختبار DNS
VPN¦VPN
Verbindet das Gerät über WireGuard mit dem Server deines VPN-Anbieters, auch für den Videostream. Lade bei deinem Anbieter eine WireGuard-Konfigurationsdatei (.conf) herunter und wähle sie hier aus. Der Schlüssel wird verschlüsselt gespeichert und nie angezeigt. Es gibt keinen Kill-Switch: bricht die Verbindung ab, läuft der Verkehr ohne VPN weiter. Ob das VPN auf deinem Gerät läuft, ist nicht geprüft.¦يربط الجهاز عبر WireGuard بخادم مزوّد VPN الخاص بك، بما في ذلك بث الفيديو. نزّل ملف إعداد WireGuard ‏(.conf) من مزوّدك واختره هنا. يُحفظ المفتاح مشفّراً ولا يُعرض أبداً. لا يوجد مفتاح إيقاف (kill switch): إذا انقطع الاتصال يستمر المرور بلا VPN. لم يُتحقق مما إذا كان VPN يعمل على جهازك.
WireGuard-Datei auswählen¦اختر ملف WireGuard
Andere Datei auswählen¦اختر ملفاً آخر
VPN verbunden¦VPN متصل
Verbinde …¦جارٍ الاتصال …
VPN aus¦VPN متوقف
VPN trennen¦قطع VPN
VPN verbinden¦ربط VPN
VPN-Konfiguration löschen¦حذف إعداد VPN
Konfiguration gespeichert.¦تم حفظ الإعداد.
Die VPN-Berechtigung wurde nicht erteilt.¦لم تُمنح إذن VPN.
Verbindung fehlgeschlagen¦فشل الاتصال
Keine Konfiguration gespeichert.¦لا يوجد إعداد محفوظ.
Die Datei ist leer.¦الملف فارغ.
Die Datei ist zu groß für eine WireGuard-Konfiguration.¦الملف كبير جداً لإعداد WireGuard.
Das ist keine WireGuard-Konfiguration: Abschnitt [Interface] fehlt.¦هذا ليس إعداد WireGuard: قسم [Interface] مفقود.
Das ist keine WireGuard-Konfiguration: Abschnitt [Peer] fehlt.¦هذا ليس إعداد WireGuard: قسم [Peer] مفقود.
Der PrivateKey fehlt in der Konfiguration.¦مفتاح PrivateKey مفقود في الإعداد.
Der Endpoint (Server) fehlt in der Konfiguration.¦نقطة الاتصال Endpoint (الخادم) مفقودة في الإعداد.
Die WireGuard-Konfiguration ist ungültig.¦إعداد WireGuard غير صالح.
Dieses Gerät hat keinen sicheren Schlüsselspeicher. Die Konfiguration wird nicht gespeichert.¦لا يوجد على هذا الجهاز مخزن مفاتيح آمن. لن يُحفظ الإعداد.
Neu: VPN mit WireGuard (Einstellungen > Allgemein). Datei deines VPN-Anbieters auswählen, verbinden, fertig – auch der Videostream läuft durch das VPN¦جديد: VPN مع WireGuard (الإعدادات > عام). اختر ملف مزوّد VPN الخاص بك واتصل، وينتهي الأمر، إذ يمرّ بث الفيديو عبر VPN أيضاً
Neu: eigener DNS-Server (Einstellungen > Allgemein): Cloudflare, Google, Quad9 oder eine eigene Adresse¦جديد: خادم DNS خاص (الإعدادات > عام): Cloudflare أو Google أو Quad9 أو عنوان خاص بك
Neu: Einstellungen > Sports Hub – wähle deine Sportarten und Wettbewerbe, die Hinweise und die Bereiche des Sports Hub¦جديد: الإعدادات > Sports Hub – اختر رياضاتك ومسابقاتك وتنبيهاتك وتبويبات Sports Hub
Sport: bei einem Tor- oder Anstoß-Hinweis springt OK direkt zu einem Sender mit dem Spiel¦الرياضة: عند تنبيه هدف أو بداية، ينتقل OK مباشرة إلى قناة تعرض المباراة
26 weitere Wettbewerbe: englische Ligen und Pokale, Schottland, Niederlande, EM, WM und mehr (zunächst aus)¦26 مسابقة إضافية: الدوريات والكؤوس الإنجليزية، واسكتلندا، وهولندا، وكأس الأمم الأوروبية، وكأس العالم وغيرها (معطّلة في البداية)
Playlists: pro Playlist ein Fenster „Bearbeiten“ mit „Übernehmen“, und ein eigener Aktualisierungsplan für jede Playlist¦قوائم التشغيل: نافذة “تعديل” لكل قائمة مع “تطبيق”، وجدول تحديث خاص بكل قائمة
Playlists: „Neu laden“ bei einer Nebenliste lädt im Hintergrund und macht sie nicht mehr zur Hauptliste¦قوائم التشغيل: “إعادة التحميل” لقائمة فرعية يحمّلها في الخلفية ولا يجعلها القائمة الرئيسية
Schnellerer Start der App¦تشغيل أسرع للتطبيق
Das VPN und die neuen Sport-Wettbewerbe sind noch nicht auf allen Geräten getestet¦لم يُختبر VPN والمسابقات الرياضية الجديدة بعد على كل الأجهزة
Mit Trakt verbunden¦متصل بـ Trakt
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦تحصل العناوين المشاهدة على علامة الصح، ويظهر السجل وقائمة المشاهدة كفئات “Trakt” في الأفلام والمسلسلات. لا يغيّر التطبيق شيئاً في حسابك على Trakt.
Wird synchronisiert …¦جارٍ المزامنة …
Zuletzt synchronisiert: {0}¦آخر مزامنة: {0}
Jetzt synchronisieren¦مزامنة الآن
Trakt trennen¦فصل Trakt
Nicht mit Trakt verbunden.¦غير متصل بـ Trakt.
Erst eine Playlist laden, dann synchronisieren.¦حمّل قائمة تشغيل أولاً ثم زامن.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦رفض Trakt تسجيل الدخول. يرجى إعادة الربط.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦تعذّر الوصول إلى Trakt الآن. حاول لاحقاً.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦جديد: ربط Trakt. الإعدادات > استيراد وTrakt > “ربط Trakt”، ويتم تسجيل الدخول بسهولة من الهاتف
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦مزامنة Trakt: الأفلام والحلقات المشاهدة تحصل على علامة الصح، ويظهر السجل وقائمة المشاهدة كفئات في الأفلام والمسلسلات
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦يقرأ التطبيق من Trakt فقط ولا يغيّر شيئاً في حسابك على Trakt
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦مسلسلات مفقودة: المسلسلات التي تحمل الاسم نفسه في Xtream وStalker تظهر الآن جميعها، كل واحد في فئته
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: تُحمَّل الأفلام والمسلسلات كاملة، حتى عندما يقدّم رابط M3U جزءاً منها فقط. اضغط “إعادة التحميل” مرة واحدة
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦موازنة الصوت: القنوات المباشرة الخافتة تصبح بعلو تطبيقات البث (الإعدادات > الصوت والترجمة)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦دمج المواسم: المسلسلات التي يعرضها مزوّدك موسماً تلو الآخر تصبح مسلسلاً واحداً (الإعدادات > قوائم التشغيل)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦مشغّل البث المباشر: أزرار أقل، وترجيع للقنوات التي لها أرشيف، واختيار خاص بك للأزرار
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦دليل البرامج: مزيد من القنوات تحصل على برامجها، حتى بدون معرّف قناة مطابق
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦تبديل قوائم التشغيل بلا شاشة تحميل، والقوائم الكبيرة تُقرأ أسرع
Fernbedienung: P+ und P- schalten im Player den Sender um¦جهاز التحكم: P+ وP- تغيّر القناة في المشغّل
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦أفلام MKV بلا فهرس يمكن تقديمها واستئنافها من جديد
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦قوائم التشغيل المحفوظة لم تعد تختفي بعد إعادة التشغيل على بعض الأجهزة
Hochladen über die Handy-Seite funktioniert wieder¦الرفع من صفحة الهاتف يعمل من جديد
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦يسري وضع المحتوى “البث المباشر + الأفلام والمسلسلات” فوراً، حتى أثناء تحميل القائمة
Ton angleichen¦موازنة الصوت
Klare Sprache¦وضوح الكلام
Nachtmodus¦وضع الليل
Eigene Einstellung¦إعداد مخصص
Maximale Anhebung¦أقصى تعزيز
Dynamik angleichen¦موازنة الديناميكية
Dialoge hervorheben¦تعزيز الحوار
Stark¦قوي
Einfach¦بسيط
Einträge geladen¦تم تحميل العناصر
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦لا يوجد على هذا الجهاز منتقي ملفات. افتح هذا العنوان على هاتفك واستعد النسخة هناك.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦لا يوجد على هذا الجهاز منتقي ملفات. افتح هذا العنوان على هاتفك وارفع هناك ملف قائمة التشغيل.
Manuell eingeben¦إدخال يدوي
Erweitert¦متقدم
Wartet auf das Handy …¦في انتظار الهاتف …
oder Playlist-Datei vom Handy¦أو ملف قائمة تشغيل من الهاتف
TV-Guide-Adresse (EPG, XMLTV)¦عنوان دليل البرامج (EPG، XMLTV)
Liste hochladen¦رفع القائمة
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦إدخال مفاتيح API (TMDB، OMDb، الترجمة)
Einstellungen auf ein anderes Gerät übertragen¦نقل الإعدادات إلى جهاز آخر
Letzten Absturzbericht anzeigen¦عرض آخر تقرير عن الانهيار
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦الصق المفاتيح هنا، مثلاً من الحافظة. تُبقي الحقول الفارغة المفتاح المحفوظ دون تغيير.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦المفاتيح ملك لك وحدك. لا تشاركها.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. نزّل النسخة الاحتياطية على الجهاز القديم. 2. على الجهاز الجديد افتح هذه الصفحة وارفع الملف.
Sicherung herunterladen¦تنزيل النسخة الاحتياطية
Playlists mit Zugangsdaten mitnehmen¦تضمين القوائم مع بيانات تسجيل الدخول
Sicherung einspielen¦رفع النسخة الاحتياطية
Einspielen¦رفع
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦يحتوي الملف الذي يضم قوائم التشغيل على بيانات تسجيل الدخول الخاصة بك. لا تشاركه.
Kein Absturz gespeichert.¦لم يُحفظ أي انهيار.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦حدّد النص وانسخه، مثلاً لتقرير خطأ على GitHub.
Absturzbericht¦تقرير الانهيار
Die Datei konnte nicht verwendet werden.¦تعذّر استخدام الملف.
Eingespielt. Die App startet auf dem Fernseher neu.¦تم الرفع. يُعاد تشغيل التطبيق على التلفاز.
Kategorien ein-/ausblenden¦إظهار / إخفاء الفئات
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦النقر يُظهر الفئة أو يخفيها على التلفاز.
ausgeblendet¦مخفي
Meine Senderlisten¦قوائم قنواتي
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦استيراد قائمة (Letterboxd، MyAnimeList، Trakt)
Liste wurde an den Fernseher gesendet¦أُرسلت القائمة إلى التلفاز
Diese Playlist wirklich löschen?¦هل تريد حذف قائمة التشغيل هذه فعلاً؟
Neuer Name:¦الاسم الجديد:
Gesendet. Der Fernseher lädt die Playlist.¦أُرسل. يحمّل التلفاز قائمة التشغيل.
Live-TV-Kategorien¦فئات البث المباشر
Genres¦الأنواع
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦الأسهم تنقل الفئة، و“إخفاء” يخفيها، والنجمة تجعلها مفضلة (البث المباشر فقط). يسري فوراً على التلفاز.
Anfang¦البداية
Ende¦النهاية
Inhalte für Erwachsene sind ausgeblendet.¦محتوى البالغين مخفي.
Inhalte für Erwachsene werden angezeigt.¦محتوى البالغين معروض.
Anzeigen (PIN nötig)¦إظهار (يلزم PIN)
PIN vom Fernseher:¦رمز PIN من التلفاز:
Falsche PIN.¦رمز PIN غير صحيح.
Gespeichert.¦تم الحفظ.
Lieblingsteams¦الفرق المفضلة
Merken¦احتفظ
Gemerkt¦محفوظ
Keine Spiele gefunden.¦لم يُعثر على مباريات.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦لا توجد فرق مفضلة بعد. اخترها من “الفرق المفضلة”.
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦لم تُحفظ أي مباريات بعد. اضغط “احتفظ” على مباراة؛ عندها تظهر أيضاً على التلفاز كنتيجة مصغّرة.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦النتائج المباشرة معطّلة على التلفاز (Sports Hub).
Kein passender Sender gefunden.¦لم يُعثر على قناة مطابقة.
Titel¦العناوين
Starten¦بدء
Standardsortierung¦الترتيب الافتراضي
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦ينطبق على كل القوائم (الأفلام والمسلسلات والفئات والبحث). “السنة: الأحدث أولاً” يعرض العناوين الجديدة في الأعلى؛ والعناوين بلا سنة تأتي في الآخر. “كما كان” يجعل كل قائمة تحتفظ بترتيبها الخاص.
Zwischenspeicher beschädigt¦ذاكرة التخزين المؤقت تالفة
WireGuard-Konfiguration (VPN)¦إعداد WireGuard (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦استيراد وTrakt (Letterboxd، MyAnimeList، Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦اختر ملف التصدير: Letterboxd ZIP أو CSV، أو MyAnimeList XML. تذهب العناوين الموجودة في قائمتك إلى قائمة المشاهدة أو السجل.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb، Rotten Tomatoes)
"""

val DictT223Pl = """
Typ¦Typ
Menü¦Menu
Kontur¦Obrys
Stoppen¦Zatrzymaj
Beginn: {0}¦Początek: {0}
Pkt¦pkt
Ton¦Dźwięk
Sports Hub¦Sports Hub
VPN¦VPN
Einfach¦Prosty
Einträge geladen¦Wpisy wczytane
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Na tym urządzeniu nie ma wyboru plików. Otwórz ten adres na telefonie i przywróć tam kopię zapasową.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Na tym urządzeniu nie ma wyboru plików. Otwórz ten adres na telefonie i prześlij tam plik playlisty.
Manuell eingeben¦Wprowadź ręcznie
Erweitert¦Zaawansowane
Wartet auf das Handy …¦Oczekiwanie na telefon …
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
"""

val DictT223Zh = """
Import & Trakt¦导入与 Trakt
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦无法读取已保存的登录数据，请重新添加播放列表。
Player-Tasten (Live TV)¦播放器按钮（直播）
Reihenfolge der Tasten¦按钮顺序
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦选择直播播放器显示哪些按钮以及顺序。快退和快进按钮（适用于有回看或时移的频道）和“设置”始终显示。画面比例、副画面和外部打开也可在播放器菜单的“设置”中找到。
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦左：频道列表 · 右：电视指南 · 上和下：切换频道
Genre-Kategorien in Live TV¦直播中的类型分类
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦体育、电影、纪录片、儿童、新闻和音乐排在供应商分类之前。关闭时只显示供应商分类，按其顺序，紧跟在“所有频道”之后。
Staffeln zusammenfassen¦合并季
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦有些供应商把每一季列为单独的剧集（“Show S01”、“Show S02”）。开启后，这些季显示为一个剧集。仅适用于 Xtream 播放列表。这些剧集的观看记录和“我的列表”会重新开始；再次关闭后，旧记录仍会保留。
Tunneling-Wiedergabe (Live TV)¦隧道播放（直播）
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦让画面和声音通过设备的同一条硬件通道播放。对于画面卡顿而声音正常的频道可能有帮助。仅当设备对该频道支持时生效。如果画面变黑或声音不同步，请关闭。开启时音频延迟可能无效，显示副画面时会被关闭。
Mit Trakt verbinden¦连接 Trakt
Sports Hub¦Sports Hub
VPN¦VPN
Mit Trakt verbunden¦已连接 Trakt
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦已观看的标题会打上勾，你的观看记录和待看列表会以“Trakt”分类显示在电影和剧集中。本应用不会更改你的 Trakt 账户。
Wird synchronisiert …¦正在同步…
Zuletzt synchronisiert: {0}¦上次同步：{0}
Jetzt synchronisieren¦立即同步
Trakt trennen¦断开 Trakt
Nicht mit Trakt verbunden.¦未连接 Trakt。
Erst eine Playlist laden, dann synchronisieren.¦请先加载播放列表，然后同步。
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦Trakt 拒绝了登录。请重新连接。
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦暂时无法连接 Trakt，请稍后再试。
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦新增：连接 Trakt。设置 > 导入与 Trakt > “连接 Trakt”，在手机上方便地登录
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Trakt 同步：已观看的电影和剧集会打上勾，观看记录和待看列表会以分类显示在电影和剧集中
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦本应用只从 Trakt 读取数据，不会更改你的 Trakt 账户
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦缺失的剧集：Xtream 和 Stalker 中同名的剧集现在都会显示，各自在自己的分类中
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream：即使 M3U 链接只提供一部分，电影和剧集也会完整加载。请点一次“重新加载”
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦音量均衡：安静的直播频道会与流媒体应用一样响亮（设置 > 音频与字幕）
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦合并季：供应商逐季列出的剧集会合并为一个剧集（设置 > 播放列表）
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦直播播放器：按钮更少，有回看的频道可快退，并可自选按钮
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦电视指南：即使没有匹配的频道 ID，更多频道也能获得节目信息
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦切换播放列表无需加载画面，大型播放列表读取更快
Fernbedienung: P+ und P- schalten im Player den Sender um¦遥控器：P+ 和 P- 在播放器中切换频道
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦没有索引的 MKV 影片可再次跳转并继续播放
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦在某些机顶盒上，重启后已保存的播放列表不再消失
Hochladen über die Handy-Seite funktioniert wieder¦通过手机页面上传又可以正常使用了
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦内容模式“直播 + 电影和剧集”立即生效，即使播放列表仍在加载
Ton angleichen¦音量均衡
Klare Sprache¦清晰人声
Nachtmodus¦夜间模式
Eigene Einstellung¦自定义
Maximale Anhebung¦最大增益
Dynamik angleichen¦均衡动态范围
Dialoge hervorheben¦突出对白
Stark¦强
Einfach¦简单
Einträge geladen¦已加载条目
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦此设备没有文件选择器。请在手机上打开此地址并在那里恢复备份。
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦此设备没有文件选择器。请在手机上打开此地址并在那里上传播放列表文件。
Manuell eingeben¦手动输入
Erweitert¦高级
Wartet auf das Handy …¦等待手机…
oder Playlist-Datei vom Handy¦或来自手机的播放列表文件
TV-Guide-Adresse (EPG, XMLTV)¦电视指南地址（EPG、XMLTV）
Liste hochladen¦上传列表
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦输入 API 密钥（TMDB、OMDb、字幕）
Einstellungen auf ein anderes Gerät übertragen¦将设置传输到另一台设备
Letzten Absturzbericht anzeigen¦显示最近的崩溃报告
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦在此粘贴密钥，例如从剪贴板粘贴。空白字段会保留已保存的密钥。
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦密钥只属于你。请勿分享。
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. 在旧设备上下载备份。2. 在新设备上打开此页面并上传文件。
Sicherung herunterladen¦下载备份
Playlists mit Zugangsdaten mitnehmen¦包含带登录信息的播放列表
Sicherung einspielen¦上传备份
Einspielen¦上传
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦包含播放列表的文件含有你的登录信息。请勿分享。
Kein Absturz gespeichert.¦没有保存的崩溃记录。
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦选中并复制文本，例如用于在 GitHub 上提交错误报告。
Absturzbericht¦崩溃报告
Die Datei konnte nicht verwendet werden.¦无法使用该文件。
Eingespielt. Die App startet auf dem Fernseher neu.¦已上传。应用将在电视上重启。
Kategorien ein-/ausblenden¦显示 / 隐藏分类
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦点击可在电视上显示或隐藏一个分类。
ausgeblendet¦已隐藏
Meine Senderlisten¦我的频道列表
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦导入列表（Letterboxd、MyAnimeList、Trakt）
Liste wurde an den Fernseher gesendet¦列表已发送到电视
Diese Playlist wirklich löschen?¦确定要删除此播放列表吗？
Neuer Name:¦新名称：
Gesendet. Der Fernseher lädt die Playlist.¦已发送。电视正在加载播放列表。
Live-TV-Kategorien¦直播分类
Genres¦类型
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦箭头可移动分类，“隐藏”可将其隐藏，星标可将其设为收藏（仅直播）。立即在电视上生效。
Anfang¦顶部
Ende¦底部
Inhalte für Erwachsene sind ausgeblendet.¦成人内容已隐藏。
Inhalte für Erwachsene werden angezeigt.¦正在显示成人内容。
Anzeigen (PIN nötig)¦显示（需要 PIN）
PIN vom Fernseher:¦电视上的 PIN：
Falsche PIN.¦PIN 错误。
Gespeichert.¦已保存。
Lieblingsteams¦收藏的球队
Merken¦保留
Gemerkt¦已保留
Keine Spiele gefunden.¦未找到比赛。
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦还没有收藏的球队。请在“收藏的球队”下选择。
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦还没有保留的比赛。在比赛上点击“保留”后，它也会以迷你比分显示在电视上。
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦电视上的实时结果已关闭（Sports Hub）。
Kein passender Sender gefunden.¦未找到匹配的频道。
Titel¦标题
Starten¦启动
Standardsortierung¦默认排序
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦适用于所有列表（电影、剧集、分类、搜索）。“年份：最新优先”将新标题显示在顶部；没有年份的标题排在最后。“与以前相同”让每个列表保留自己的排序。
Zwischenspeicher beschädigt¦缓存已损坏
WireGuard-Konfiguration (VPN)¦WireGuard 配置（VPN）
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦导入与 Trakt（Letterboxd、MyAnimeList、Trakt）
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦选择导出文件：Letterboxd ZIP 或 CSV，MyAnimeList XML。播放列表中出现的标题会进入待看列表或观看记录。
Automatisch synchronisieren¦自动同步
Die App liest deine Trakt-Daten beim Start, sobald die gewählte Zeit abgelaufen ist. Wenn die App nicht geöffnet wird, gibt es keine Abfrage.¦应用会在启动时读取你的 Trakt 数据（所选时间过后）。如果未打开应用，则不会读取。
Alle 6 Stunden¦每 6 小时
Alle 12 Stunden¦每 12 小时
Nur manuell¦仅手动
PIN wiederholen¦重复 PIN
Aktuelle PIN für „{0}“¦“{0}”的当前 PIN
Neue PIN für „{0}“¦“{0}”的新 PIN
4 Ziffern. Ein Profil mit PIN öffnest du nur mit dieser PIN.¦4 位数字。使用该 PIN 的个人资料只能用此 PIN 打开。
PIN hinzufügen¦添加 PIN
Ein Profil mit PIN lässt sich nur mit dieser PIN öffnen. Die PIN setzt du bei dem Profil mit „PIN hinzufügen“. Das Schloss zeigt, welche Profile eine PIN haben.¦带 PIN 的个人资料只能用该 PIN 打开。请在该个人资料上用“添加 PIN”设置。锁图标显示哪些个人资料有 PIN。
Trailer automatisch abspielen¦自动播放预告片
Auf der Detailseite startet der Trailer nach 2 Sekunden hinter dem Titel, solange die Knöpfe oben ausgewählt sind. Braucht einen TMDB-Schlüssel.¦在详情页，选中顶部按钮时，预告片会在 2 秒后在标题后方开始播放。需要 TMDB 密钥。
Trailer auf der Startseite¦首页预告片
Auf der Startseite startet der Trailer des ausgewählten Titels nach 2 Sekunden hinter dem großen Bild. Braucht einen TMDB-Schlüssel.¦在首页，所选标题的预告片会在 2 秒后在大图后方开始播放。需要 TMDB 密钥。
In der App abspielen¦在应用中播放
Mit YouTube öffnen¦用 YouTube 打开
Trailer stoppen¦停止预告片
Trailer weiter¦继续预告片
Am Handy öffnen¦在手机上打开
Am Handy beenden¦在手机上结束
Auf dem Handy: „Letzten Absturzbericht anzeigen“ öffnen. Dort steht der ganze Bericht als Text und lässt sich markieren und kopieren.¦在手机上打开“显示最近的崩溃报告”。报告全文以文本形式显示，可选择并复制。
Der Bericht enthält keine Adressen, Benutzernamen oder Passwörter. „Bericht kopieren“ legt ihn nur in die Zwischenablage des Fernsehers. Zum Schicken am Handy nutze „Am Handy öffnen“.¦报告不包含地址、用户名或密码。“复制报告”只会把它放到电视的剪贴板中。要从手机发送，请使用“在手机上打开”。
OMDb (IMDb, Rotten Tomatoes)¦OMDb（IMDb、Rotten Tomatoes）
"""

val DictT223Pt = """
Filme und Serien direkt zu den Kategorien¦Filmes e séries direto para as categorias
„Filme“ und „Serien“ im Menü öffnen sofort die Kategorien statt der Startseite des Bereichs. Zurück führt zur Startseite des Bereichs.¦“Filmes” e “Séries” no menu abrem logo as categorias, em vez da página inicial da área. Voltar leva à página inicial da área.
Was ist neu¦Novidades
Filme und Serien: auf Wunsch direkt zu den Kategorien (Einstellungen > Allgemein)¦Filmes e séries: opcionalmente direto para as categorias (Configurações > Geral)
Player: Untertitel- und Ton-Verzögerung im Menü einstellbar¦Player: atraso de legendas e de áudio ajustável no menu
Player: das Menü schließt sich nur noch mit Zurück¦Player: o menu só fecha com Voltar
Live TV: OK gedrückt halten entfernt einen Sender aus „Zuletzt gesehen“¦Live TV: manter OK pressionado remove um canal de “Assistidos recentemente”
Jugendschutz: Inhalte für Erwachsene auf Wunsch nie auf den Startseiten¦Controle parental: conteúdo adulto opcionalmente nunca nas páginas iniciais
Untertitel-Verzögerung¦Atraso de legenda
Ton-Verzögerung¦Atraso de áudio
Früher¦Antes
Gilt nur für diesen Titel. Später = der Text erscheint später.¦Vale só para este título. Mais tarde = o texto aparece depois.
Später = der Ton kommt später als das Bild. Gilt für alle Titel auf diesem Gerät.¦Mais tarde = o som chega depois da imagem. Vale para todos os títulos neste dispositivo.
Zurück schließt das Menü¦Voltar fecha o menu
Aus „Zuletzt gesehen“ entfernt¦Removido de “Assistidos recentemente”
Erwachsenen-Inhalte nie auf den Startseiten¦Conteúdo adulto nunca nas páginas iniciais
Zeigt Titel und Sender für Erwachsene nie in den Reihen der Startseiten (Start, Filme, Serien), auch nicht unter „Zuletzt geschaut“ oder „Weiter schauen“. In Live TV, in den Kategorien und in der Suche bleiben sie erreichbar.¦Não mostra títulos e canais adultos nas listas das páginas iniciais (Início, Filmes, Séries), nem em “Assistidos recentemente” ou “Continuar assistindo”. Continuam acessíveis em Live TV, nas categorias e na pesquisa.
Google Drive: Favoriten, Verlauf, Einstellungen und Playlists zwischen Geräten sichern und wiederherstellen (Einstellungen > Speicher)¦Google Drive: faz backup e restaura favoritos, histórico, configurações e playlists entre dispositivos (Configurações > Armazenamento)
Live TV: Größe der Senderzeilen wählbar (Klein, Normal, Groß)¦Live TV: tamanho das linhas de canais escolhível (Pequeno, Normal, Grande)
Filter: Kategorien suchen, Änderungen mit „Übernehmen“ auf einmal speichern¦Filtro: pesquisar categorias, salvar todas as alterações de uma vez com “Aplicar”
API-Schlüssel bequem am Handy eingeben (QR-Code oben auf der Seite)¦Digite as chaves de API confortavelmente no celular (código QR no topo da página)
Die App startet schneller und ist kleiner¦O app abre mais rápido e é menor
Nach jedem Update: dieses Fenster mit allen Neuigkeiten¦Após cada atualização: esta janela com todas as novidades
Kategorien abhaken ruckelt nicht mehr und bringt die App nicht mehr zum Absturz¦Marcar categorias não trava mais e não derruba o app
24/7- und Adult-Kanäle erscheinen wieder, wenn der Filter aus ist¦Canais 24/7 e adultos aparecem de novo com o filtro desligado
Live TV: Genre-Kategorien lassen sich wieder per OK gedrückt halten ausblenden¦Live TV: categorias de gênero podem ser ocultadas de novo segurando OK
Jugendschutz: die PIN lässt sich nur noch mit der PIN entfernen¦Controle parental: o PIN só pode ser removido com o PIN
Suche am Handy: nur noch „Schließen“, Zurück schließt mit einem Druck¦Pesquisa no celular: só “Fechar” restou, Voltar fecha com um toque
Startseite: der Playlist-Knopf zeigt „Playlist“ statt eines Download-Symbols, „Zusätzlich anzeigen“ entfernt¦Início: o botão de playlist mostra “Playlist” em vez de um ícone de download, “Mostrar também” removido
Startseite: Reihenfolge und ausgeblendete Kategorien gelten auch für die Reihen¦Início: a ordem das categorias e as ocultas também valem para as linhas
Untertitel-Suche (SubDL) findet bei Serien wieder Treffer¦A busca de legendas (SubDL) volta a achar resultados para séries
Bildformate heißen so, wie sie wirken („Zuschneiden“)¦Os formatos de imagem têm nomes conforme o efeito (“Cortar”)
Viele fehlende Übersetzungen ergänzt¦Muitas traduções que faltavam foram adicionadas
Hoch/Runter blättert¦Cima/Baixo rola
Kino¦Cinema
Menü¦Menu
Romantik¦Romance
Karten¦Cartões
Leiser¦Volume −
Lauter¦Volume +
Boomer Mode jetzt starten¦Iniciar o Modo Boomer agora
Die App wechselt sofort zur einfachen Oberfläche. Stelle vorher alles ein. Zurück zur normalen App: Zurück-Taste 10 Sekunden halten, dann PIN.¦O app muda logo para a tela simples. Configure tudo antes. Para voltar ao app normal: segure o botão Voltar por 10 segundos e depois digite o PIN.
Automatischer Start nach dem Einschalten: bereit¦Início automático após ligar: pronto
Automatischer Start: Berechtigung „Über anderen Apps einblenden“ fehlt¦Início automático: falta a permissão “Exibir sobre outros apps”
Im Boomer Mode öffnet sich IPVIO Stream von selbst, sobald der Fernseher oder die Box eingeschaltet wird. Manche Geräte (z. B. einzelne Fire-TV-Modelle) blockieren das trotzdem.¦No Modo Boomer, o IPVIO Stream abre sozinho assim que a TV ou o box é ligado. Alguns aparelhos (ex.: alguns modelos Fire TV) bloqueiam isso mesmo assim.
Was der Bildschirm zeigt¦O que a tela mostra
Wähle aus deiner ganzen Senderliste mit Logos die Sender, die in der Reihe „Meine Sender“ erscheinen. Ohne Auswahl zeigt der Modus deine Live-Favoriten.¦Escolha, em toda a sua lista de canais com logos, os canais que aparecem na linha “Meus canais”. Sem seleção, o modo mostra seus favoritos ao vivo.
Sender auswählen …¦Escolher canais …
Auswahl löschen¦Limpar seleção
Filme und Serien auswählen¦Escolher filmes e séries
Wähle Filme und Serien aus, die in der Reihe „Meine Filme und Serien“ erscheinen. Ein Film startet sofort, bei einer Serie öffnet sich die Folgenliste.¦Escolha filmes e séries que aparecem na linha “Meus filmes e séries”. Um filme começa na hora; numa série abre a lista de episódios.
Filme und Serien auswählen …¦Escolher filmes e séries …
Ausgewählt¦Selecionado
Größe der Kacheln¦Tamanho dos cartões
Größe der Schrift¦Tamanho do texto
Markierung: Farbe des Rahmens¦Destaque: cor da borda
Markierung: Dicke des Rahmens¦Destaque: espessura da borda
Zusätzliche helle Innenlinie¦Linha interna clara extra
Macht die Markierung noch deutlicher, auch bei Farbschwäche.¦Deixa o destaque ainda mais claro, inclusive para daltonismo.
Die markierte Kachel wird leicht größer. Ausschalten = alles bleibt ruhig.¦O cartão destacado fica um pouco maior. Desligado = tudo fica tranquilo.
Logos und Bilder zeigen¦Mostrar logos e imagens
Aus = nur der Name in großer Schrift.¦Desligado = só o nome em letras grandes.
So kommst du wieder heraus¦Como sair de novo
Zurück-Taste 10 Sekunden gedrückt halten, dann die PIN eingeben. Am Handy: die Überschrift „Was möchtest du sehen?“ lange berühren.¦Segure o botão Voltar por 10 segundos e depois digite o PIN. No celular: toque e segure o título “O que você quer assistir?”.
Gerade automatisch: deine Live-Favoriten. Sobald du eine Kachel unten mit OK wählst oder Sender auswählst, stellst du die Reihe selbst zusammen.¦Agora automático: seus favoritos ao vivo. Assim que você escolher um cartão embaixo com OK ou escolher canais, monta a linha sozinho.
Du hast die Sender selbst zusammengestellt. OK auf einer Kachel: nach links oder rechts schieben, oder entfernen.¦Você montou os canais sozinho. OK num cartão: mover para a esquerda ou direita, ou remover.
Aus Favoriten übernehmen¦Usar favoritos
Zuletzt gesehene dazu¦Adicionar os assistidos recentemente
Aus Senderliste …¦Da lista de canais …
Noch keine Sender. Wähle oben Sender aus oder markiere sie in Live TV mit dem Stern.¦Ainda sem canais. Escolha canais acima ou marque-os com a estrela na Live TV.
Nach links schieben¦Mover para a esquerda
Nach rechts schieben¦Mover para a direita
OK wählt aus oder nimmt wieder heraus¦OK seleciona ou remove
Ausgewählte¦Selecionados
Noch nichts ausgewählt.¦Nada selecionado ainda.
Hier gibt es nichts.¦Não há nada aqui.
Große Slideshow¦Slideshow grande
Großes Bild oben mit aktuellen Filmen und Serien¦Imagem grande no topo com filmes e séries atuais
Live TV, Filme, Serien, Favoriten und Meine Liste¦Live TV, filmes, séries, favoritos e Minha lista
Dort weitermachen, wo du aufgehört hast¦Continuar de onde parou
Meine Sender¦Meus canais
Deine Live-Favoriten als Reihe¦Seus favoritos ao vivo como linha
Live TV gerade¦Live TV agora
Was jetzt auf deinen Sendern läuft¦O que está passando agora nos seus canais
Die beliebtesten Titel des Tages¦Os títulos mais populares do dia
Weil du etwas geschaut hast¦Porque você assistiu a algo
Ähnliche Titel zu deinem letzten Film oder deiner letzten Serie¦Títulos parecidos com seu último filme ou série
Titel, die du dir gemerkt hast¦Títulos que você salvou
Alles, was du zuletzt gestartet hast¦Tudo o que você iniciou recentemente
Neue Filme¦Novos filmes
Zuletzt hinzugefügte Filme¦Filmes adicionados recentemente
Beste Filme¦Melhores filmes
Die am besten bewerteten Filme¦Os filmes mais bem avaliados
Neue Serien¦Novas séries
Zuletzt hinzugefügte Serien¦Séries adicionadas recentemente
Beste Serien¦Melhores séries
Die am besten bewerteten Serien¦As séries mais bem avaliadas
Serien nach Genre¦Séries por gênero
Reihen für die häufigsten Serien-Genres¦Linhas para os gêneros de séries mais comuns
Filme nach Genre¦Filmes por gênero
Reihen für die häufigsten Film-Genres¦Linhas para os gêneros de filmes mais comuns
Große Uhr¦Relógio grande
Uhrzeit und Datum, gut lesbar¦Hora e data, fáceis de ler
Die Sender, die du ausgewählt hast (sonst die Live-Favoriten)¦Os canais que você escolheu (senão seus favoritos ao vivo)
Filme und Serien dort fortsetzen, wo es aufgehört hat¦Continuar filmes e séries de onde pararam
Meine Filme und Serien¦Meus filmes e séries
Die Filme und Serien, die du ausgewählt hast¦Os filmes e séries que você escolheu
Titel aus der Merkliste¦Títulos da lista para assistir
Was zuletzt gestartet wurde¦O que foi iniciado recentemente
Gezeigt¦Mostrado
Versteckt¦Oculto
Hoch¦Cima
Runter¦Baixo
Auf Standard zurücksetzen¦Redefinir para o padrão
Startseite anpassen¦Personalizar início
Reihen und Widgets wählen und ordnen¦Escolher e organizar linhas e widgets
Ganz einfach: große Kacheln zum Auswählen¦Muito simples: cartões grandes para escolher
Karten: So sehen einzelne Filme und Serien in den Listen aus (Poster oder breites Bild, Größe, Infos).¦Cartões: como filmes e séries aparecem nas listas (pôster ou imagem larga, tamanho, informações).
Seitenleiste: Das Menü am Rand mit Startseite, Filme, Serien und Live TV. Du kannst sie links, rechts oder oben anzeigen.¦Barra lateral: o menu na borda com Início, Filmes, Séries e Live TV. Você pode mostrá-la à esquerda, à direita ou no topo.
Startseite: Aussehen der ersten Seite nach dem Start. Welche Reihen erscheinen, stellst du über „Startseite anpassen“ ein.¦Início: aparência da primeira página ao abrir. Quais linhas aparecem você define em “Personalizar início”.
Kategorien: Die Ordner deines Anbieters oder automatische Genres und ihre Darstellung.¦Categorias: as pastas do seu provedor ou gêneros automáticos e como são exibidos.
Import & Trakt¦Importar e Trakt
Staffel gesehen¦Temporada assistida
Staffel zurücksetzen¦Redefinir temporada
Serie gesehen¦Série assistida
Serie zurücksetzen¦Redefinir série
Als gesehen markieren¦Marcar como assistido
Als ungesehen markieren¦Marcar como não assistido
Aus „Zuletzt geschaut“ entfernen¦Remover de “Assistidos recentemente”
OK lange drücken = als gesehen markieren¦Segurar OK = marcar como assistido
OK lange drücken = als ungesehen markieren¦Segurar OK = marcar como não assistido
Tastatur des Geräts in der Suche¦Teclado do aparelho na pesquisa
Aus: die eingebaute Tastatur der App. An: die Tastatur deines Geräts (z. B. Gboard) mit allen Sprachen, Sprachfunktion und Einfügen. Mit OK auf das Suchfeld wird sie geöffnet.¦Desligado: o teclado embutido do app. Ligado: o teclado do seu aparelho (ex.: Gboard) com todos os idiomas, voz e colar. Com OK no campo de pesquisa ele abre.
Gleicht Favoriten, Verlauf und Einstellungen zwischen deinen Geräten ab. Die App legt in deinem Google Drive den Ordner „IPVIO Stream Sync“ an und sieht nur diesen Ordner, sonst nichts.¦Sincroniza favoritos, histórico e configurações entre seus dispositivos. O app cria a pasta “IPVIO Stream Sync” no seu Google Drive e só vê essa pasta, nada mais.
Playlists und API-Schlüssel mitsichern¦Incluir também playlists e chaves de API no backup
Verschlüsselt mit deinem Sync-Passwort. Ohne das Passwort kann niemand sie lesen, auch Google nicht.¦Criptografado com sua senha de sincronização. Sem ela ninguém consegue ler, nem o Google.
Sync-Passwort (mindestens 8 Zeichen)¦Senha de sincronização (mínimo de 8 caracteres)
Auf allen Geräten das gleiche Passwort verwenden. Auf dem Fire TV kannst du auch mit der Fire-TV-App am Handy tippen. Vergisst du es, lassen sich die Playlists aus Drive nicht mehr lesen.¦Use a mesma senha em todos os aparelhos. Na Fire TV você também pode digitar com o app Fire TV do celular. Se esquecê-la, as playlists no Drive não podem mais ser lidas.
Das Sync-Passwort braucht mindestens 8 Zeichen.¦A senha de sincronização precisa de pelo menos 8 caracteres.
In Google Drive gesichert.¦Salvo no Google Drive.
Sicherungen in Drive anzeigen¦Mostrar backups no Drive
In Google Drive gibt es noch keine Sicherung.¦Ainda não há backup no Google Drive.
Von Google trennen¦Desconectar do Google
Getrennt. Die Sicherungen in Google Drive bleiben erhalten.¦Desconectado. Os backups no Google Drive são mantidos.
Mit Google verbunden.¦Conectado ao Google.
Die Anmeldung wurde am Handy abgelehnt.¦O login foi recusado no celular.
Der Code ist abgelaufen. Bitte neu verbinden.¦O código expirou. Conecte-se de novo.
Die Anmeldung bei Google ist fehlgeschlagen.¦Falha ao entrar no Google.
Warte auf die Bestätigung am Handy …¦Aguardando a confirmação no celular …
Sicherung zum Wiederherstellen wählen:¦Escolha um backup para restaurar:
Unbekanntes Gerät¦Dispositivo desconhecido
Inhalt der Sicherung¦Conteúdo do backup
Enthält Playlists und API-Schlüssel (verschlüsselt).¦Contém playlists e chaves de API (criptografadas).
Enthält Playlists.¦Contém playlists.
Ohne Playlists.¦Sem playlists.
Favoriten und Listen¦Favoritos e listas
Verlauf und Weiterschauen¦Histórico e continuar assistindo
Einstellungen, Profile und Ausblendungen¦Configurações, perfis e ocultações
Playlists ergänzen¦Complementar playlists
Vorhandene Playlists bleiben. Fehlende API-Schlüssel werden eingetragen.¦As playlists existentes permanecem. As chaves de API que faltam são preenchidas.
Die gewählten Bereiche werden auf diesem Gerät ersetzt. Vorher legt die App automatisch eine Sicherung an, die du mit „Letzte Wiederherstellung rückgängig“ zurückholen kannst. Die Jugendschutz-PIN bleibt auf diesem Gerät. Danach startet die App neu.¦As áreas escolhidas são substituídas neste aparelho. Antes disso, o app cria automaticamente um backup que você pode trazer de volta com “Desfazer a última restauração”. O PIN do controle parental fica neste aparelho. Depois o app reinicia.
Wiederherstellen¦Restaurar
Wiederherstellen …¦Restaurando …
Bitte mindestens einen Bereich wählen.¦Escolha pelo menos uma área.
Für die Playlists bitte oben das Sync-Passwort eingeben.¦Para as playlists, digite acima a senha de sincronização.
Falsches Sync-Passwort. Es wurde nichts geändert.¦Senha de sincronização incorreta. Nada foi alterado.
Die Sicherheitskopie ließ sich nicht anlegen. Es wurde nichts geändert.¦Não foi possível criar a cópia de segurança. Nada foi alterado.
Diese Sicherung ist ungültig.¦Este backup não é válido.
Letzte Wiederherstellung rückgängig¦Desfazer a última restauração
Rückgängig machen ist fehlgeschlagen.¦Falha ao desfazer.
Nicht mit Google verbunden. Bitte neu verbinden.¦Não conectado ao Google. Conecte-se de novo.
Keine Verbindung zu Google. Bitte Internet prüfen.¦Sem conexão com o Google. Verifique a internet.
Google Drive meldet einen Fehler.¦O Google Drive informa um erro.
Diese Sicherung gibt es in Google Drive nicht mehr.¦Este backup não existe mais no Google Drive.
Diese Sicherung ist zu groß.¦Este backup é grande demais.
Ton¦Som
Die gespeicherten Zugangsdaten konnten nicht gelesen werden. Bitte füge die Playlist erneut hinzu.¦Não foi possível ler os dados de login salvos. Adicione a playlist novamente.
Player-Tasten (Live TV)¦Botões do player (Live TV)
Reihenfolge der Tasten¦Ordem dos botões
Wähle, welche Tasten der Live-TV-Player zeigt und in welcher Reihenfolge. Die Spultasten (bei Sendern mit Archiv oder Zeitversatz) und „Einstellungen“ sind immer da. Bildformat, Zusatzbild und Extern öffnen findest du auch im Player-Menü „Einstellungen“.¦Escolha quais botões o player de Live TV mostra e em que ordem. Os botões de retroceder e avançar (em canais com arquivo ou timeshift) e “Configurações” ficam sempre. Formato de imagem, imagem extra e abrir externamente também estão em “Configurações” no menu do player.
Links: Senderliste  ·  Rechts: TV-Guide  ·  Hoch und Runter wechseln den Sender¦Esquerda: lista de canais · Direita: guia de TV · Cima e Baixo trocam o canal
Genre-Kategorien in Live TV¦Categorias de gênero na Live TV
Sport, Filme, Dokumentationen, Kinder, Nachrichten und Musik stehen vor den Kategorien deines Anbieters. Aus = nur die Kategorien deines Anbieters, in seiner Reihenfolge, direkt nach „Alle Sender“.¦Esporte, Filmes, Documentários, Infantil, Notícias e Música aparecem antes das categorias do seu provedor. Desligado = só as categorias do provedor, na ordem dele, logo após “Todos os canais”.
Staffeln zusammenfassen¦Combinar temporadas
Manche Anbieter führen jede Staffel als eigene Serie („Show S01“, „Show S02“). Ein: diese Staffeln erscheinen als eine Serie. Gilt für Xtream-Playlists. Verlauf und „Meine Liste“ dieser Serien beginnen neu; die alten Einträge bleiben erhalten, wenn du es wieder ausschaltest.¦Alguns provedores listam cada temporada como uma série separada (“Show S01”, “Show S02”). Ligado: essas temporadas aparecem como uma série só. Vale para playlists Xtream. O histórico e as entradas de “Minha lista” dessas séries recomeçam; as entradas antigas são mantidas se você desligar de novo.
Tunneling-Wiedergabe (Live TV)¦Reprodução com tunelamento (Live TV)
Lässt Bild und Ton über einen gemeinsamen Hardware-Pfad des Geräts laufen. Kann bei Sendern helfen, bei denen das Bild ruckelt, während der Ton normal läuft. Wirkt nur, wenn das Gerät es für den Sender kann. Bleibt das Bild schwarz oder läuft der Ton versetzt, schalte es aus. Die Ton-Verzögerung kann dabei wirkungslos sein, und mit einem Zusatzbild ist es aus.¦Faz imagem e som passarem por um mesmo caminho de hardware do aparelho. Pode ajudar em canais em que a imagem trava e o som vai normal. Só funciona se o aparelho conseguir fazer isso para o canal. Se a imagem ficar preta ou o som sair atrasado, desligue. O atraso de áudio pode não ter efeito, e com imagem extra fica desligado.
Downloads¦Downloads
Mit Trakt verbinden¦Conectar Trakt
Sports Hub¦Sports Hub
VPN¦VPN
Rallye¦Rali
Mit Trakt verbunden¦Conectado ao Trakt
Gesehene Titel bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien „Trakt“ bei Filme und Serien. Die App ändert nichts in deinem Trakt-Konto.¦Títulos assistidos recebem a marca, e seu histórico e sua lista para assistir aparecem como categorias “Trakt” em Filmes e Séries. O app não muda nada na sua conta do Trakt.
Wird synchronisiert …¦Sincronizando …
Zuletzt synchronisiert: {0}¦Última sincronização: {0}
Jetzt synchronisieren¦Sincronizar agora
Trakt trennen¦Desconectar Trakt
Nicht mit Trakt verbunden.¦Não conectado ao Trakt.
Erst eine Playlist laden, dann synchronisieren.¦Carregue primeiro uma playlist e depois sincronize.
Trakt hat die Anmeldung abgelehnt. Bitte neu verbinden.¦O Trakt recusou o login. Conecte-se de novo.
Trakt ist gerade nicht erreichbar. Später erneut versuchen.¦O Trakt não pode ser acessado agora. Tente de novo mais tarde.
Neu: Trakt verbinden. Einstellungen > Import & Trakt > „Mit Trakt verbinden“, die Anmeldung läuft bequem über das Handy¦Novo: conectar Trakt. Configurações > Importar e Trakt > “Conectar Trakt”; o login é feito com conforto no celular
Trakt-Abgleich: gesehene Filme und Folgen bekommen ihr Häkchen, Verlauf und Merkliste erscheinen als Kategorien bei Filme und Serien¦Sincronização com o Trakt: filmes e episódios assistidos recebem a marca, e seu histórico e sua lista para assistir aparecem como categorias em Filmes e Séries
Die App liest nur von Trakt und ändert nichts an deinem Trakt-Konto¦O app só lê do Trakt e não muda nada na sua conta do Trakt
Fehlende Serien: gleichnamige Serien bei Xtream und Stalker erscheinen jetzt alle, jede in ihrer Kategorie¦Séries que faltavam: séries com o mesmo nome no Xtream e no Stalker agora aparecem todas, cada uma na sua categoria
Xtream: Filme und Serien werden vollständig geladen, auch wenn der M3U-Link nur einen Teil liefert. Einmal „Neu laden“ drücken¦Xtream: filmes e séries carregam por completo, mesmo quando o link M3U traz só uma parte. Aperte “Recarregar” uma vez
Ton angleichen: leise Live-Sender klingen so laut wie Streaming-Apps (Einstellungen > Ton & Untertitel)¦Equalização de som: canais ao vivo baixos ficam tão altos quanto apps de streaming (Configurações > Áudio e legendas)
Staffeln zusammenfassen: Serien, die dein Anbieter Staffel für Staffel führt, werden eine Serie (Einstellungen > Playlists)¦Combinar temporadas: séries que seu provedor lista temporada por temporada viram uma só (Configurações > Playlists)
Live-TV-Player: weniger Knöpfe, Zurückspulen bei Sendern mit Archiv und eine eigene Knopf-Auswahl¦Player da Live TV: menos botões, retroceder em canais com arquivo e escolha própria dos botões
TV-Guide: mehr Sender bekommen ihr Programm, auch ohne passende Sender-ID¦Guia de TV: mais canais recebem a programação, mesmo sem um ID de canal correspondente
Playlist wechseln ohne Ladebildschirm, große Playlists werden schneller gelesen¦Trocar de playlist sem tela de carregamento; playlists grandes são lidas mais rápido
Fernbedienung: P+ und P- schalten im Player den Sender um¦Controle: P+ e P- trocam o canal no player
MKV-Filme ohne Index lassen sich wieder spulen und fortsetzen¦Filmes MKV sem índice voltam a poder pular trechos e ser retomados
Gespeicherte Playlists verschwinden auf manchen Boxen nach einem Neustart nicht mehr¦Playlists salvas não somem mais depois de reiniciar em alguns boxes
Hochladen über die Handy-Seite funktioniert wieder¦O envio pela página do celular funciona de novo
Inhaltsmodus „Live TV + Filme & Serien“ wirkt sofort, auch während die Playlist lädt¦O modo de conteúdo “Live TV + filmes e séries” vale na hora, mesmo enquanto a playlist carrega
Ton angleichen¦Equalizar o volume
Klare Sprache¦Voz clara
Nachtmodus¦Modo noturno
Eigene Einstellung¦Personalizado
Maximale Anhebung¦Ganho máximo
Dynamik angleichen¦Equalizar volume alto e baixo
Dialoge hervorheben¦Realçar diálogos
Stark¦Forte
Einfach¦Simples
Einträge geladen¦Entradas carregadas
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦Este aparelho não tem seletor de arquivos. Abra este endereço no celular e restaure o backup lá.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦Este aparelho não tem seletor de arquivos. Abra este endereço no celular e envie lá o arquivo da playlist.
Manuell eingeben¦Digitar manualmente
Erweitert¦Avançado
Wartet auf das Handy …¦Aguardando o celular …
oder Playlist-Datei vom Handy¦ou um arquivo de playlist do celular
TV-Guide-Adresse (EPG, XMLTV)¦Endereço do guia de TV (EPG, XMLTV)
Liste hochladen¦Enviar lista
API-Schlüssel eingeben (TMDB, OMDb, Untertitel)¦Digitar chaves de API (TMDB, OMDb, legendas)
Einstellungen auf ein anderes Gerät übertragen¦Transferir configurações para outro aparelho
Letzten Absturzbericht anzeigen¦Mostrar o último relatório de falha
Füge die Schlüssel hier ein, z. B. aus der Zwischenablage. Leere Felder lassen den gespeicherten Schlüssel unverändert.¦Cole as chaves aqui, por exemplo da área de transferência. Campos vazios mantêm a chave salva sem alteração.
Die Schlüssel gehören nur dir. Gib sie nicht weiter.¦As chaves são só suas. Não as compartilhe.
1. Auf dem alten Gerät die Sicherung herunterladen. 2. Auf dem neuen Gerät diese Seite öffnen und die Datei einspielen.¦1. No aparelho antigo, baixe o backup. 2. No novo, abra esta página e envie o arquivo.
Sicherung herunterladen¦Baixar backup
Playlists mit Zugangsdaten mitnehmen¦Incluir playlists com dados de login
Sicherung einspielen¦Enviar backup
Einspielen¦Enviar
Die Datei mit Playlists enthält deine Zugangsdaten. Gib sie nicht weiter.¦O arquivo com as playlists contém seus dados de login. Não o compartilhe.
Kein Absturz gespeichert.¦Nenhuma falha salva.
Text markieren und kopieren, z. B. für einen Fehlerbericht auf GitHub.¦Selecione e copie o texto, por exemplo para um relatório de erro no GitHub.
Absturzbericht¦Relatório de falha
Die Datei konnte nicht verwendet werden.¦Não foi possível usar o arquivo.
Eingespielt. Die App startet auf dem Fernseher neu.¦Enviado. O app reinicia na TV.
Kategorien ein-/ausblenden¦Mostrar / ocultar categorias
Tippen blendet eine Kategorie am Fernseher ein oder aus.¦Tocar mostra ou oculta uma categoria na TV.
ausgeblendet¦oculto
Meine Senderlisten¦Minhas listas de canais
Liste importieren (Letterboxd, MyAnimeList, Trakt)¦Importar lista (Letterboxd, MyAnimeList, Trakt)
Liste wurde an den Fernseher gesendet¦Lista enviada para a TV
Diese Playlist wirklich löschen?¦Excluir mesmo esta playlist?
Neuer Name:¦Novo nome:
Gesendet. Der Fernseher lädt die Playlist.¦Enviado. A TV está carregando a playlist.
Live-TV-Kategorien¦Categorias da Live TV
Genres¦Gêneros
Die Pfeile verschieben eine Kategorie, „Ausblenden“ blendet sie aus, der Stern macht sie zum Favoriten (nur Live TV). Gilt sofort am Fernseher.¦As setas movem uma categoria, “Ocultar” a esconde, a estrela a torna favorita (só Live TV). Vale na TV na hora.
Anfang¦Início
Ende¦Fim
Inhalte für Erwachsene sind ausgeblendet.¦Conteúdo adulto está oculto.
Inhalte für Erwachsene werden angezeigt.¦Conteúdo adulto está sendo mostrado.
Anzeigen (PIN nötig)¦Mostrar (PIN necessário)
PIN vom Fernseher:¦PIN da TV:
Falsche PIN.¦PIN incorreto.
Gespeichert.¦Salvo.
Lieblingsteams¦Times favoritos
Merken¦Guardar
Gemerkt¦Guardado
Keine Spiele gefunden.¦Nenhum jogo encontrado.
Noch keine Lieblingsteams. Wähle sie unter „Lieblingsteams“.¦Ainda sem times favoritos. Escolha-os em “Times favoritos”.
Noch keine Spiele gemerkt. Tippe bei einem Spiel auf „Merken“; es erscheint dann auch am Fernseher im Mini-Ergebnis.¦Nenhum jogo guardado ainda. Toque em “Guardar” num jogo; então ele também aparece na TV como placar mini.
Live-Ergebnisse sind am Fernseher ausgeschaltet (Sports Hub).¦Os resultados ao vivo estão desligados na TV (Sports Hub).
Kein passender Sender gefunden.¦Nenhum canal correspondente encontrado.
Titel¦Títulos
Starten¦Iniciar
Standardsortierung¦Ordenação padrão
Gilt für alle Listen (Filme, Serien, Kategorien, Suche). „Jahr: neueste zuerst“ zeigt neue Titel oben; Titel ohne Jahr stehen am Ende. „Wie bisher“ lässt jede Liste ihre eigene Sortierung behalten.¦Vale para todas as listas (filmes, séries, categorias, pesquisa). “Ano: mais novos primeiro” mostra os títulos novos no topo; títulos sem ano ficam no fim. “Como antes” deixa cada lista manter a própria ordenação.
Zwischenspeicher beschädigt¦Cache danificado
WireGuard-Konfiguration (VPN)¦Configuração WireGuard (VPN)
Import & Trakt (Letterboxd, MyAnimeList, Trakt)¦Importar e Trakt (Letterboxd, MyAnimeList, Trakt)
Exportdatei wählen: Letterboxd ZIP oder CSV, MyAnimeList XML. Titel, die in deiner Playlist vorkommen, kommen in Merkliste bzw. Verlauf.¦Escolha o arquivo de exportação: Letterboxd ZIP ou CSV, MyAnimeList XML. Títulos que estão na sua playlist vão para a lista para assistir ou para o histórico.
Automatisch synchronisieren¦Sincronizar automaticamente
Die App liest deine Trakt-Daten beim Start, sobald die gewählte Zeit abgelaufen ist. Wenn die App nicht geöffnet wird, gibt es keine Abfrage.¦O app lê seus dados do Trakt ao abrir, assim que o tempo escolhido tiver passado. Se o app não for aberto, nada é lido.
Alle 6 Stunden¦A cada 6 horas
Alle 12 Stunden¦A cada 12 horas
Nur manuell¦Só manualmente
PIN wiederholen¦Repetir o PIN
Aktuelle PIN für „{0}“¦PIN atual para “{0}”
Neue PIN für „{0}“¦Novo PIN para “{0}”
4 Ziffern. Ein Profil mit PIN öffnest du nur mit dieser PIN.¦4 dígitos. Um perfil com PIN só abre com este PIN.
PIN hinzufügen¦Adicionar PIN
Ein Profil mit PIN lässt sich nur mit dieser PIN öffnen. Die PIN setzt du bei dem Profil mit „PIN hinzufügen“. Das Schloss zeigt, welche Profile eine PIN haben.¦Um perfil com PIN só abre com esse PIN. Defina-o em “Adicionar PIN” no perfil. O cadeado mostra quais perfis têm PIN.
Trailer automatisch abspielen¦Reproduzir trailers automaticamente
Auf der Detailseite startet der Trailer nach 2 Sekunden hinter dem Titel, solange die Knöpfe oben ausgewählt sind. Braucht einen TMDB-Schlüssel.¦Na página de detalhes o trailer começa atrás do título após 2 segundos, enquanto os botões do topo estiverem selecionados. Precisa de uma chave do TMDB.
Trailer auf der Startseite¦Trailer na tela inicial
Auf der Startseite startet der Trailer des ausgewählten Titels nach 2 Sekunden hinter dem großen Bild. Braucht einen TMDB-Schlüssel.¦Na tela inicial o trailer do título selecionado começa atrás da imagem grande após 2 segundos. Precisa de uma chave do TMDB.
In der App abspielen¦Reproduzir no app
Mit YouTube öffnen¦Abrir com o YouTube
Trailer stoppen¦Parar trailer
Trailer weiter¦Continuar trailer
Am Handy öffnen¦Abrir no celular
Am Handy beenden¦Encerrar no celular
Auf dem Handy: „Letzten Absturzbericht anzeigen“ öffnen. Dort steht der ganze Bericht als Text und lässt sich markieren und kopieren.¦No celular, abra “Mostrar o último relatório de falha”. O relatório inteiro está lá como texto; selecione e copie.
Der Bericht enthält keine Adressen, Benutzernamen oder Passwörter. „Bericht kopieren“ legt ihn nur in die Zwischenablage des Fernsehers. Zum Schicken am Handy nutze „Am Handy öffnen“.¦O relatório não contém endereços, nomes de usuário nem senhas. “Copiar relatório” só o coloca na área de transferência da TV. Para enviar pelo celular, use “Abrir no celular”.
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
"""

val DictT223He = """
Formel 1¦פורמולה 1
TD¦הפרש
OTN¦הפסדי הארכה
Sports Hub¦Sports Hub
VPN¦VPN
Einfach¦פשוט
Einträge geladen¦הרשומות נטענו
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und spiele dort die Sicherung ein.¦במכשיר זה אין בורר קבצים. פתח את הכתובת הזו בטלפון והחזר שם את הגיבוי.
Auf diesem Gerät gibt es keine Dateiauswahl. Öffne diese Adresse auf dem Handy und lade dort die Playlist-Datei hoch.¦במכשיר זה אין בורר קבצים. פתח את הכתובת הזו בטלפון והעלה שם את קובץ הרשימה.
Manuell eingeben¦הזנה ידנית
Erweitert¦מתקדם
Wartet auf das Handy …¦ממתין לטלפון …
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
"""

val DictT223Uk = """
Sp¦І
S¦В
U¦Н
N¦П
TD¦РГ
OTN¦ПОЗ
J.¦р.
Sports Hub¦Sports Hub
VPN¦VPN
Fernbedienung¦Пульт
Einrichtung¦Налаштування
Ton aus¦Вимкнути звук
Die App ist auf dem Fernseher nicht geöffnet.¦Застосунок не відкрито на телевізорі.
Zu viele Tastendrücke. Kurz warten.¦Забагато натискань клавіш. Зачекайте.
Mehr laden¦Завантажити більше
Auf dem Fernseher abspielen¦Відтворити на телевізорі
Halten¦Утримувати
Stalker-Portal und mehr¦Портал Stalker та інше
Nächster Sender¦Наступний канал
Voriger Sender¦Попередній канал
Letzter Sender¦Останній канал
Handy-Fernbedienung¦Пульт на телефоні
Überrasch mich¦Здивуй мене
Farbtasten¦Кольорові кнопки
Rote Taste drücken¦Червона кнопка: натиснути
Rote Taste halten¦Червона кнопка: утримання
Grüne Taste drücken¦Зелена кнопка: натиснути
Grüne Taste halten¦Зелена кнопка: утримання
Gelbe Taste drücken¦Жовта кнопка: натиснути
Gelbe Taste halten¦Жовта кнопка: утримання
Blaue Taste drücken¦Синя кнопка: натиснути
Blaue Taste halten¦Синя кнопка: утримання
Nicht belegt¦Не призначено
Diese Taste hat noch keine Funktion. Du kannst ihr jetzt eine zuweisen.¦Ця кнопка ще не має функції. Можна призначити її зараз.
Jetzt zuweisen¦Призначити зараз
Drücken¦Натиснути
Ein Sender …¦Один канал …
Eine Kategorie …¦Одна категорія …
Jede Taste kann beim Drücken und beim Halten etwas anderes tun. Gilt auch für Fernbedienungen mit Farbtasten.¦Кожна кнопка може робити одне при натисканні та інше при утриманні. Це стосується й пультів із кольоровими кнопками.
Sender und Kategorien¦Канали та категорії
Rot, Grün, Gelb und Blau auf der Fernbedienung und auf der Handy-Fernbedienung. Ab Werk haben sie keine Funktion. Halten heißt: länger als eine halbe Sekunde drücken. Einen Sender oder eine Kategorie weist du am Handy zu (Handy-Fernbedienung > Einrichtung > Farbtasten). Viele Fire-TV-Fernbedienungen haben keine Farbtasten; dann gehen sie nur über das Handy.¦Червона, зелена, жовта і синя на пульті й на пульті в телефоні. Спочатку вони не мають функції. Утримання означає натискання понад півсекунди. Канал або категорію призначаєте на телефоні (Пульт на телефоні > Налаштування > Кольорові кнопки). Багато пультів Fire TV не мають кольорових кнопок; тоді вони працюють лише з телефона.
Zuletzt geändert¦Останні зміни
TV-Guide wählen …¦Вибрати телегід …
TV-Guide wählen (eigene Wahl) …¦Вибрати телегід (власний вибір) …
TV-Guide wählen¦Вибрати телегід
TV-Guide gespeichert, wird neu geladen …¦Телегід збережено, перезавантаження …
Wähle den Sender aus deinem TV-Guide, dessen Programm und Logo dieser Sender zeigen soll. Der Name darf anders sein.¦Оберіть канал у вашому телегіді, програму й логотип якого цей канал має показувати. Назва може відрізнятися.
Sender im TV-Guide suchen¦Пошук каналів у телегіді
tvg-id oder Name, wie bisher¦tvg-id або назва, як раніше
Kein TV-Guide¦Немає телегіду
Nur das Programm des Anbieters¦Лише програма постачальника
Noch keine Senderliste: lade den TV-Guide unter Einstellungen > Live TV einmal neu.¦Ще немає списку каналів: один раз перезавантажте телегід у Налаштуваннях > Live TV.
Mehrere eigene XMLTV-Adressen: mit Leerzeichen trennen.¦Кілька власних адрес XMLTV: розділіть пробілами.
Eigenen TV-Guide zuerst verwenden¦Спершу використовувати мій телегід
Aus: das Programm des Anbieters zuerst, dein TV-Guide füllt nur die Lücken. An: dein TV-Guide zuerst.¦Вимкнено: спершу програма постачальника, ваш телегід лише заповнює прогалини. Увімкнено: спершу ваш телегід.
Logos aus dem TV-Guide bevorzugen¦Віддавати перевагу логотипам із телегіду
Aus: Logos aus dem TV-Guide nur für Sender ohne eigenes Logo. An: immer das Logo aus dem TV-Guide, wenn es eines gibt.¦Вимкнено: логотипи з телегіду лише для каналів без власного логотипа. Увімкнено: завжди логотип із телегіду, якщо він є.
Falsches oder fehlendes Programm? Auf dem Sender OK gedrückt halten > „TV-Guide wählen …“ und den passenden Sender aus dem TV-Guide auswählen, auch wenn der Name anders ist.¦Програма неправильна або відсутня? Утримуйте OK на каналі > «Вибрати телегід …» і оберіть відповідний канал з телегіду, навіть якщо назва інша.
Der Installer konnte nicht geöffnet werden. Installiere das Update von Hand (siehe FAQ auf GitHub).¦Не вдалося відкрити інсталятор. Встановіть оновлення вручну (див. FAQ на GitHub).
Startseite (Starttab, Autostart)¦Головний екран (стартова вкладка, автозапуск)
Letzten Film oder Serie beim Start fortsetzen¦Продовжити останній фільм або серіал під час запуску
Bilder bei Filmen und Serien (Cover oder Szenenbild)¦Зображення для фільмів і серіалів (обкладинка або кадр)
Seitenleiste (links, rechts, oben)¦Бічна панель (ліворуч, праворуч, угорі)
Schriftgröße der ganzen App¦Розмір тексту (уся програма)
Bildschirmrand einstellen (Kalibrierung)¦Налаштування країв екрана (калібрування)
Reihenfolge des Menüs¦Порядок меню
Sprung links und rechts (Spulen)¦Стрибок ліворуч і праворуч (перемотування)
Steuerleiste ausblenden¦Сховати панель керування
Uhrzeit im Bild (Player)¦Годинник на зображенні (плеєр)
Puffer bei langsamem Internet¦Буфер для повільного інтернету
Ton und Sprachen der Spur¦Звук і мови доріжок
Playlists verwalten¦Керування плейлистами
Playlists automatisch aktualisieren¦Автоматично оновлювати плейлисти
TMDB-Schlüssel¦Ключ TMDB
OMDb (IMDb, Rotten Tomatoes)¦OMDb (IMDb, Rotten Tomatoes)
Inhalte ab 18¦Вміст 18+
Cache und Speicher¦Кеш і сховище
Diagnose und Bericht¦Діагностика та звіт
Import von Letterboxd, Trakt, MyAnimeList¦Імпорт з Letterboxd, Trakt, MyAnimeList
Startseite anpassen (Reihen und Widgets)¦Налаштувати головний екран (рядки та віджети)
Update-Prüfung¦Перевірка оновлень
Die zuletzt gesehenen Sender mit aktuellem Programm¦Нещодавно переглянуті канали з поточною програмою
Hinweise zu diesem Spiel: An¦Сповіщення про цей матч: увімкнено
Hinweise zu diesem Spiel: Aus¦Сповіщення про цей матч: вимкнено
Stummgeschaltet¦Вимкнено звук
Für diese Teams und Spiele kommen keine Hinweise. Schalte einen Eintrag ein, um die Hinweise wieder zu bekommen.¦Для цих команд і матчів сповіщення не надходять. Увімкніть запис, щоб знову отримувати його сповіщення.
Zugangsdaten-Adresse (JSON, optional)¦Адреса файлу даних входу (JSON, необов’язково)
Die App liest Server, Benutzername und Passwort aus dieser Datei, beim Start und bei jeder Aktualisierung. Sie wird nur über https:// gelesen; im Heimnetz geht auch http://, wenn du es unten erlaubst.¦Застосунок читає сервер, ім’я користувача та пароль із цього файлу під час запуску й кожного оновлення. Файл читається лише через https://; у домашній мережі працює й http://, якщо ви дозволите це нижче.
Unverschlüsselt im Heimnetz erlauben¦Дозволити незашифровано в домашній мережі
Die Adresse muss mit https:// beginnen. http:// geht nur im Heimnetz und nach deiner Erlaubnis.¦Адреса має починатися з https://. http:// працює лише в домашній мережі та з вашого дозволу.
Die Zugangsdaten-Datei konnte nicht gelesen werden. Die Playlist bleibt unverändert.¦Не вдалося прочитати файл даних входу. Плейлист залишається без змін.
Wiedergabe-Optionen¦Параметри відтворення
Optionen ausblenden¦Сховати параметри
Vorschau im TV-Guide¦Попередній перегляд у телегіді
OK auf einem Sender im TV-Guide zeigt ihn erst in einem kleinen Fenster ohne Ton, der Guide bleibt offen. Ein zweites OK öffnet den Sender im Vollbild. Braucht eine zweite Verbindung deines Anbieters und ist auf schwachen Geräten aus. Standard: aus.¦OK на каналі в телегіді спершу показує його в малому вікні без звуку, а телегід лишається відкритим. Другий OK відкриває канал на весь екран. Потрібне друге з’єднання у вашого постачальника, на слабких пристроях вимкнено. Типово: вимкнено.
Als Startsender festlegen¦Зробити стартовим каналом
Startsender entfernen¦Прибрати стартовий канал
Startsender: {0}¦Стартовий канал: {0}
Er läuft beim Start immer, auch wenn du zuletzt etwas anderes gesehen hast.¦Він завжди вмикається під час запуску, навіть якщо востаннє ви дивилися щось інше.
Einen festen Startsender wählst du mit der Menütaste (oder OK halten) auf einem Sender: „Als Startsender festlegen“.¦Щоб вибрати фіксований стартовий канал, натисніть кнопку меню (або утримайте OK) на каналі: «Зробити стартовим каналом».
Abo bis {0} (noch {1} Tage)¦Підписка до {0} (залишилось {1} дн.)
Abo abgelaufen¦Підписку завершено
Abo ohne Ablaufdatum¦Підписка без дати завершення
Originalgröße¦Оригінальний розмір
Täglich automatisch sichern¦Автоматичне резервне копіювання щодня
Sichert einmal am Tag im Hintergrund in Google Drive, nur im WLAN oder LAN, nicht im Mobilfunk. Mit Sync-Passwort werden auch Playlists mitgesichert. Das Sync-Passwort wird dafür auf diesem Gerät gespeichert.¦Раз на день виконує резервне копіювання на Google Drive у фоновому режимі, лише через Wi-Fi або LAN, не через мобільний інтернет. Із паролем синхронізації також копіюються плейлисти. Пароль синхронізації для цього зберігається на цьому пристрої.
Aufnahmen in Google Drive kopieren¦Копіювати записи на Google Drive
Jede fertige Aufnahme wird zusätzlich in deinen Google-Drive-Ordner „IPVIO Stream Sync“ hochgeladen, nur im WLAN oder LAN. Die Aufnahme bleibt auf dem Gerät; sie wird nie automatisch gelöscht. Aufnahmen sind groß und brauchen Platz in deinem Drive.¦Кожен завершений запис також завантажується у вашу теку «IPVIO Stream Sync» на Google Drive, лише через Wi-Fi або LAN. Запис залишається на пристрої; його ніколи не видаляють автоматично. Записи великі й займають місце на вашому Drive.
In Drive kopieren¦Копіювати на Drive
In Drive¦На Drive
"""
