package com.ipvio.stream

// T-275d: IPVIO Discover, Settings > Discover and the explanations of a suggestion (DiscoverSettingsLogic.kt).
// T-275e: the no-key and off states of the Discover screen (DiscoverMenuLogic.kt), the five rows after the explanations.
// T-275f: the picker and the results of the Discover screen (DiscoverScreenLogic.kt), 26 rows after the T-275e rows.
// T-275g: the first-run intro and setup step of Discover (DiscoverIntroLogic.kt), the last 7 rows of each block.
// "Discover" and "MoodPicker" are names and stay the same in every language. "Automatisch aktualisieren" reuses the older row.
// Format: key¦English¦Turkish¦Bosnian¦Croatian¦Serbian¦Spanish¦French¦Italian. Dutch, Arabic, Polish, Chinese, Portuguese, Hebrew and Ukrainian: own columns below.
val DictT275 = """
Discover verwenden¦Use Discover¦Discover'ı kullan¦Koristi Discover¦Koristi Discover¦Koristi Discover¦Usar Discover¦Utiliser Discover¦Usa Discover
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦Five suggestions from your playlist that fit your mood and time. Off: nothing runs in the background, and your data is kept.¦Playlistinizden ruh halinize ve zamanınıza uygun beş öneri. Kapalı: Arka planda hiçbir şey çalışmaz, verileriniz korunur.¦Pet prijedloga iz vaše playliste, prema raspoloženju i vremenu. Isključeno: ništa ne radi u pozadini, vaši podaci ostaju sačuvani.¦Pet prijedloga s vaše playliste, prema raspoloženju i vremenu. Isključeno: ništa ne radi u pozadini, vaši podaci ostaju sačuvani.¦Pet predloga iz vaše plejliste, prema raspoloženju i vremenu. Isključeno: ništa ne radi u pozadini, vaši podaci ostaju sačuvani.¦Cinco sugerencias de tu lista según tu estado de ánimo y tu tiempo. Desactivado: no se ejecuta nada en segundo plano y tus datos se conservan.¦Cinq suggestions de votre playlist selon votre humeur et votre temps. Désactivé : rien ne tourne en arrière-plan, vos données sont conservées.¦Cinque suggerimenti dalla tua playlist in base all’umore e al tempo. Disattivato: niente gira in background, i tuoi dati restano salvati.
Menüeintrag zeigen, wenn Discover aus ist¦Show the menu entry when Discover is off¦Discover kapalıyken menü girişini göster¦Prikaži stavku menija kada je Discover isključen¦Prikaži stavku izbornika kada je Discover isključen¦Prikaži stavku menija kada je Discover isključen¦Mostrar la entrada del menú cuando Discover está desactivado¦Afficher l’entrée du menu quand Discover est désactivé¦Mostra la voce di menu quando Discover è disattivato
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦The entry is then shown dimmed. Off: the entry is hidden.¦Giriş bu durumda soluk görünür. Kapalı: Giriş gizlenir.¦Stavka se tada prikazuje zatamnjeno. Isključeno: stavka je skrivena.¦Stavka se tada prikazuje zatamnjeno. Isključeno: stavka je skrivena.¦Stavka se tada prikazuje zatamnjeno. Isključeno: stavka je skrivena.¦La entrada se muestra atenuada. Desactivado: la entrada se oculta.¦L’entrée apparaît alors grisée. Désactivé : l’entrée est masquée.¦La voce appare attenuata. Disattivato: la voce è nascosta.
Stimmungsauswahl (MoodPicker)¦Mood choice (MoodPicker)¦Ruh hali seçimi (MoodPicker)¦Izbor raspoloženja (MoodPicker)¦Odabir raspoloženja (MoodPicker)¦Izbor raspoloženja (MoodPicker)¦Elegir estado de ánimo (MoodPicker)¦Choix de l’humeur (MoodPicker)¦Scelta dell’umore (MoodPicker)
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦Choose mood, time and type before the suggestions.¦Önerilerden önce ruh hali, süre ve türü seçin.¦Prije prijedloga odaberite raspoloženje, vrijeme i vrstu.¦Prije prijedloga odaberite raspoloženje, vrijeme i vrstu.¦Pre predloga izaberite raspoloženje, vreme i vrstu.¦Elige estado de ánimo, tiempo y tipo antes de las sugerencias.¦Choisissez l’humeur, le temps et le type avant les suggestions.¦Scegli umore, tempo e tipo prima dei suggerimenti.
Persönliche Vorschläge¦Personal suggestions¦Kişisel öneriler¦Lični prijedlozi¦Osobni prijedlozi¦Lični predlozi¦Sugerencias personales¦Suggestions personnelles¦Suggerimenti personali
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦What you liked helps decide the order.¦Beğendikleriniz sıralamayı da belirler.¦Ono što vam se svidjelo utiče na redoslijed.¦Ono što vam se svidjelo utječe na redoslijed.¦Ono što vam se dopalo utiče na redosled.¦Lo que te gustó influye en el orden.¦Ce que vous avez aimé influence l’ordre.¦Ciò che ti è piaciuto influisce sull’ordine.
Aus meinen Reaktionen lernen¦Learn from my reactions¦Tepkilerimden öğren¦Uči iz mojih reakcija¦Uči iz mojih reakcija¦Uči iz mojih reakcija¦Aprender de mis reacciones¦Apprendre de mes réactions¦Impara dalle mie reazioni
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦Stores in this profile what you like, what you are not interested in and which moods you pick. Off: nothing is stored.¦Bu profilde neyi beğendiğinizi, neyle ilgilenmediğinizi ve hangi ruh hallerini seçtiğinizi kaydeder. Kapalı: Hiçbir şey kaydedilmez.¦U ovom profilu sprema šta vam se sviđa, šta vas ne zanima i koja raspoloženja birate. Isključeno: ništa se ne sprema.¦U ovom profilu sprema što vam se sviđa, što vas ne zanima i koja raspoloženja birate. Isključeno: ništa se ne sprema.¦U ovom profilu čuva šta vam se dopada, šta vas ne zanima i koja raspoloženja birate. Isključeno: ništa se ne čuva.¦Guarda en este perfil lo que te gusta, lo que no te interesa y qué estados de ánimo eliges. Desactivado: no se guarda nada.¦Enregistre dans ce profil ce que vous aimez, ce qui ne vous intéresse pas et les humeurs que vous choisissez. Désactivé : rien n’est enregistré.¦Salva in questo profilo cosa ti piace, cosa non ti interessa e quali umori scegli. Disattivato: non viene salvato nulla.
Erklärungen anzeigen¦Show explanations¦Açıklamaları göster¦Prikaži objašnjenja¦Prikaži objašnjenja¦Prikaži objašnjenja¦Mostrar explicaciones¦Afficher les explications¦Mostra spiegazioni
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦A short line on why a title is suggested.¦Bir başlığın neden önerildiğini anlatan kısa bir cümle.¦Kratka rečenica zašto je naslov predložen.¦Kratka rečenica zašto je naslov predložen.¦Kratka rečenica zašto je naslov predložen.¦Una frase corta sobre por qué se sugiere un título.¦Une courte phrase expliquant pourquoi un titre est suggéré.¦Una breve frase sul perché viene suggerito un titolo.
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦Prepares the suggestions again in the background after a playlist update. Off: only when you open Discover.¦Playlist güncellemesinden sonra önerileri arka planda yeniden hazırlar. Kapalı: yalnızca Discover açıldığında.¦Nakon ažuriranja playliste ponovo priprema prijedloge u pozadini. Isključeno: tek kada otvorite Discover.¦Nakon ažuriranja playliste ponovno priprema prijedloge u pozadini. Isključeno: tek kada otvorite Discover.¦Posle ažuriranja plejliste ponovo priprema predloge u pozadini. Isključeno: tek kada otvorite Discover.¦Vuelve a preparar las sugerencias en segundo plano tras actualizar la lista. Desactivado: solo al abrir Discover.¦Prépare à nouveau les suggestions en arrière-plan après une mise à jour de la playlist. Désactivé : seulement à l’ouverture de Discover.¦Prepara di nuovo i suggerimenti in background dopo un aggiornamento della playlist. Disattivato: solo quando apri Discover.
Verlauf und Fortschritt nutzen¦Use history and progress¦Geçmişi ve ilerlemeyi kullan¦Koristi historiju i napredak¦Koristi povijest i napredak¦Koristi istoriju i napredak¦Usar historial y progreso¦Utiliser l’historique et la progression¦Usa cronologia e avanzamento
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦Titles you have already watched are not suggested, and your history shapes the suggestions.¦Daha önce izlenen başlıklar önerilmez, geçmişiniz önerilere yansır.¦Već pogledani naslovi se ne predlažu, a vaša historija utiče na prijedloge.¦Već pogledani naslovi ne predlažu se, a vaša povijest utječe na prijedloge.¦Već gledani naslovi se ne predlažu, a vaša istorija utiče na predloge.¦Los títulos ya vistos no se sugieren y tu historial influye en las sugerencias.¦Les titres déjà vus ne sont pas suggérés et votre historique influence les suggestions.¦I titoli già visti non vengono suggeriti e la tua cronologia influisce sui suggerimenti.
Empfehlungsprofil zurücksetzen¦Reset recommendation profile¦Öneri profilini sıfırla¦Resetuj profil preporuka¦Poništi profil preporuka¦Resetuj profil preporuka¦Restablecer perfil de recomendaciones¦Réinitialiser le profil de recommandations¦Reimposta profilo consigli
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦Deletes what Discover has learned about your taste. Settings and recommendation history stay.¦Discover'ın zevkiniz hakkında öğrendiklerini siler. Ayarlar ve öneri geçmişi kalır.¦Briše ono što je Discover naučio o vašem ukusu. Postavke i historija preporuka ostaju.¦Briše ono što je Discover naučio o vašem ukusu. Postavke i povijest preporuka ostaju.¦Briše ono što je Discover naučio o vašem ukusu. Podešavanja i istorija preporuka ostaju.¦Borra lo que Discover ha aprendido sobre tus gustos. Los ajustes y el historial de recomendaciones se mantienen.¦Supprime ce que Discover a appris sur vos goûts. Les réglages et l’historique des recommandations sont conservés.¦Cancella ciò che Discover ha imparato sui tuoi gusti. Impostazioni e cronologia dei consigli restano.
Empfehlungsprofil wurde zurückgesetzt.¦Recommendation profile reset.¦Öneri profili sıfırlandı.¦Profil preporuka je resetovan.¦Profil preporuka je poništen.¦Profil preporuka je resetovan.¦Perfil de recomendaciones restablecido.¦Profil de recommandations réinitialisé.¦Profilo consigli reimpostato.
Empfehlungsverlauf löschen¦Clear recommendation history¦Öneri geçmişini temizle¦Obriši historiju preporuka¦Izbriši povijest preporuka¦Obriši istoriju preporuka¦Borrar historial de recomendaciones¦Effacer l’historique des recommandations¦Cancella cronologia consigli
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦Deletes the list of recently shown suggestions. Settings and taste stay.¦Son gösterilen önerilerin listesini siler. Ayarlar ve zevk bilgisi kalır.¦Briše listu nedavno prikazanih prijedloga. Postavke i ukus ostaju.¦Briše popis nedavno prikazanih prijedloga. Postavke i ukus ostaju.¦Briše listu nedavno prikazanih predloga. Podešavanja i ukus ostaju.¦Borra la lista de sugerencias mostradas recientemente. Los ajustes y los gustos se mantienen.¦Supprime la liste des suggestions affichées récemment. Les réglages et les goûts sont conservés.¦Cancella l’elenco dei suggerimenti mostrati di recente. Impostazioni e gusti restano.
Empfehlungsverlauf wurde gelöscht.¦Recommendation history cleared.¦Öneri geçmişi temizlendi.¦Historija preporuka je obrisana.¦Povijest preporuka je izbrisana.¦Istorija preporuka je obrisana.¦Historial de recomendaciones borrado.¦Historique des recommandations effacé.¦Cronologia consigli cancellata.
Daten in diesem Profil¦Data in this profile¦Bu profildeki veriler¦Podaci u ovom profilu¦Podaci u ovom profilu¦Podaci u ovom profilu¦Datos de este perfil¦Données de ce profil¦Dati in questo profilo
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦Discover needs a TMDB key (Settings > API keys).¦Discover için bir TMDB anahtarı gerekir (Ayarlar > API anahtarları).¦Discover treba TMDB ključ (Postavke > API ključevi).¦Discover treba TMDB ključ (Postavke > API ključevi).¦Discover treba TMDB ključ (Podešavanja > API ključevi).¦Discover necesita una clave de TMDB (Ajustes > Claves API).¦Discover a besoin d’une clé TMDB (Réglages > Clés API).¦Discover richiede una chiave TMDB (Impostazioni > Chiavi API).
Vorschläge nach Stimmung und Zeit¦Suggestions by mood and time¦Ruh haline ve zamana göre öneriler¦Prijedlozi prema raspoloženju i vremenu¦Prijedlozi prema raspoloženju i vremenu¦Predlozi prema raspoloženju i vremenu¦Sugerencias según ánimo y tiempo¦Suggestions selon l’humeur et le temps¦Suggerimenti per umore e tempo
Weil dir Ähnliches gefallen hat¦Because you liked similar titles¦Benzerlerini beğendiğiniz için¦Jer vam se svidjelo nešto slično¦Jer vam se svidjelo nešto slično¦Jer vam se dopalo nešto slično¦Porque te gustaron títulos parecidos¦Parce que vous avez aimé des titres similaires¦Perché ti sono piaciuti titoli simili
Passt zu deinem Geschmack¦Matches your taste¦Zevkinize uygun¦Odgovara vašem ukusu¦Odgovara vašem ukusu¦Odgovara vašem ukusu¦Encaja con tus gustos¦Correspond à vos goûts¦Adatto ai tuoi gusti
Passt zu deiner Stimmung¦Fits your mood¦Ruh halinize uygun¦Odgovara vašem raspoloženju¦Odgovara vašem raspoloženju¦Odgovara vašem raspoloženju¦Encaja con tu estado de ánimo¦Correspond à votre humeur¦Adatto al tuo umore
Passt in deine Zeit¦Fits your time¦Zamanınıza uygun¦Uklapa se u vaše vrijeme¦Uklapa se u vaše vrijeme¦Uklapa se u vaše vreme¦Cabe en tu tiempo¦Tient dans votre temps¦Rientra nel tuo tempo
Sehr gut bewertet¦Highly rated¦Çok yüksek puanlı¦Vrlo dobro ocijenjeno¦Vrlo dobro ocijenjeno¦Veoma dobro ocenjeno¦Muy bien valorado¦Très bien noté¦Molto apprezzato
Eine Überraschung für dich¦A surprise for you¦Sizin için bir sürpriz¦Iznenađenje za vas¦Iznenađenje za vas¦Iznenađenje za vas¦Una sorpresa para ti¦Une surprise pour vous¦Una sorpresa per te
Kein TMDB-Schlüssel¦No TMDB key¦TMDB anahtarı yok¦Nema TMDB ključa¦Nema TMDB ključa¦Nema TMDB ključa¦Sin clave de TMDB¦Aucune clé TMDB¦Nessuna chiave TMDB
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦With a TMDB key, Discover suggests movies and series from your playlist. Without a key, Discover sends no requests.¦TMDB anahtarıyla Discover, playlistinizden film ve dizi önerir. Anahtar olmadan Discover hiçbir istek göndermez.¦Uz TMDB ključ Discover predlaže filmove i serije iz vaše playliste. Bez ključa Discover ne šalje nikakve zahtjeve.¦Uz TMDB ključ Discover predlaže filmove i serije s vaše playliste. Bez ključa Discover ne šalje nikakve zahtjeve.¦Uz TMDB ključ Discover predlaže filmove i serije iz vaše plejliste. Bez ključa Discover ne šalje nikakve zahteve.¦Con una clave de TMDB, Discover sugiere películas y series de tu lista. Sin clave, Discover no envía ninguna solicitud.¦Avec une clé TMDB, Discover suggère des films et des séries de votre playlist. Sans clé, Discover n’envoie aucune requête.¦Con una chiave TMDB, Discover suggerisce film e serie dalla tua playlist. Senza chiave, Discover non invia richieste.
TMDB-Schlüssel hinzufügen¦Add a TMDB key¦TMDB anahtarı ekle¦Dodaj TMDB ključ¦Dodaj TMDB ključ¦Dodaj TMDB ključ¦Añadir una clave de TMDB¦Ajouter une clé TMDB¦Aggiungi una chiave TMDB
Discover ist aus¦Discover is off¦Discover kapalı¦Discover je isključen¦Discover je isključen¦Discover je isključen¦Discover está desactivado¦Discover est désactivé¦Discover è disattivato
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦When on, Discover suggests titles from your playlist that fit your mood and time. What Discover has learned is kept.¦Açıkken Discover, playlistinizden ruh halinize ve zamanınıza uygun başlıklar önerir. Discover'ın öğrendikleri korunur.¦Kada je uključen, Discover predlaže naslove iz vaše playliste prema raspoloženju i vremenu. Ono što je Discover naučio ostaje sačuvano.¦Kad je uključen, Discover predlaže naslove s vaše playliste prema raspoloženju i vremenu. Ono što je Discover naučio ostaje sačuvano.¦Kada je uključen, Discover predlaže naslove iz vaše plejliste prema raspoloženju i vremenu. Ono što je Discover naučio ostaje sačuvano.¦Activado, Discover sugiere títulos de tu lista según tu estado de ánimo y tu tiempo. Lo que Discover ha aprendido se conserva.¦Activé, Discover suggère des titres de votre playlist selon votre humeur et votre temps. Ce que Discover a appris est conservé.¦Se attivo, Discover suggerisce titoli dalla tua playlist in base all’umore e al tempo. Ciò che Discover ha imparato resta salvato.
Lustig¦Funny¦Komik¦Smiješno¦Smiješno¦Smešno¦Divertido¦Drôle¦Divertente
Gute Laune¦Feel-good¦Keyifli¦Dobro raspoloženje¦Dobro raspoloženje¦Dobro raspoloženje¦Buen rollo¦Bonne humeur¦Buonumore
Romantisch¦Romantic¦Romantik¦Romantično¦Romantično¦Romantično¦Romántico¦Romantique¦Romantico
Spannend¦Exciting¦Heyecanlı¦Napeto¦Napeto¦Napeto¦Emocionante¦Palpitant¦Avvincente
Gruselig¦Scary¦Ürkütücü¦Strašno¦Strašno¦Strašno¦De miedo¦Effrayant¦Pauroso
Kopfkino¦Mind-bending¦Kafa karıştırıcı¦Zbunjujuće¦Zbunjujuće¦Zbunjujuće¦Alucinante¦Déroutant¦Spiazzante
Nachdenklich¦Thoughtful¦Düşündürücü¦Za razmišljanje¦Za razmišljanje¦Za razmišljanje¦Reflexivo¦Réfléchi¦Riflessivo
Unter 30 Min.¦Under 30 min¦30 dk altı¦Ispod 30 min¦Ispod 30 min¦Ispod 30 min¦Menos de 30 min¦Moins de 30 min¦Meno di 30 min
30–60 Min.¦30–60 min¦30–60 dk¦30–60 min¦30–60 min¦30–60 min¦30–60 min¦30–60 min¦30–60 min
60–90 Min.¦60–90 min¦60–90 dk¦60–90 min¦60–90 min¦60–90 min¦60–90 min¦60–90 min¦60–90 min
90–120 Min.¦90–120 min¦90–120 dk¦90–120 min¦90–120 min¦90–120 min¦90–120 min¦90–120 min¦90–120 min
Über 2 Std.¦Over 2 h¦2 saatten uzun¦Preko 2 h¦Više od 2 h¦Preko 2 h¦Más de 2 h¦Plus de 2 h¦Oltre 2 ore
Filme und Serien¦Movies and series¦Filmler ve diziler¦Filmovi i serije¦Filmovi i serije¦Filmovi i serije¦Películas y series¦Films et séries¦Film e serie
Stimmung¦Mood¦Ruh hali¦Raspoloženje¦Raspoloženje¦Raspoloženje¦Estado de ánimo¦Humeur¦Umore
Zeit¦Time¦Süre¦Vrijeme¦Vrijeme¦Vreme¦Tiempo¦Temps¦Tempo
Mehr davon¦More like this¦Benzerleri¦Više ovakvog¦Više ovakvog¦Više ovakvog¦Más como este¦Plus comme ça¦Altri simili
Kein Interesse¦Not interested¦İlgilenmiyorum¦Ne zanima me¦Ne zanima me¦Ne zanima me¦No me interesa¦Pas intéressé¦Non mi interessa
Noch keine Vorschläge¦No suggestions yet¦Henüz öneri yok¦Još nema prijedloga¦Još nema prijedloga¦Još nema predloga¦Aún no hay sugerencias¦Pas encore de suggestions¦Ancora nessun suggerimento
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦Discover needs movies and series with TMDB data. The genre detection collects it in the background; try again later.¦Discover, TMDB verisi olan film ve dizilere ihtiyaç duyar. Tür algılama bunları arka planda toplar; daha sonra tekrar deneyin.¦Discover treba filmove i serije s TMDB podacima. Prepoznavanje žanrova ih prikuplja u pozadini; pokušajte ponovo kasnije.¦Discover treba filmove i serije s TMDB podacima. Prepoznavanje žanrova prikuplja ih u pozadini; pokušajte ponovno kasnije.¦Discover treba filmove i serije sa TMDB podacima. Prepoznavanje žanrova ih prikuplja u pozadini; pokušajte ponovo kasnije.¦Discover necesita películas y series con datos de TMDB. La detección de géneros los reúne en segundo plano; inténtalo más tarde.¦Discover a besoin de films et de séries avec des données TMDB. La détection des genres les collecte en arrière-plan ; réessayez plus tard.¦Discover ha bisogno di film e serie con dati TMDB. Il rilevamento dei generi li raccoglie in background; riprova più tardi.
Nichts Passendes gefunden¦Nothing found¦Uygun bir şey bulunamadı¦Ništa odgovarajuće nije pronađeno¦Ništa odgovarajuće nije pronađeno¦Ništa odgovarajuće nije pronađeno¦No se encontró nada¦Rien trouvé¦Nessun risultato
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦Your playlist has no titles for this choice.¦Playlistinizde bu seçime uygun başlık yok.¦Vaša playlista nema naslova za ovaj izbor.¦Vaša playlista nema naslova za ovaj odabir.¦Vaša plejlista nema naslova za ovaj izbor.¦Tu lista no tiene títulos para esta elección.¦Votre playlist n’a aucun titre pour ce choix.¦La tua playlist non ha titoli per questa scelta.
Jede Länge zeigen¦Show any length¦Her süreyi göster¦Prikaži bilo koju dužinu¦Prikaži bilo koju duljinu¦Prikaži bilo koju dužinu¦Mostrar cualquier duración¦Afficher toutes les durées¦Mostra qualsiasi durata
Genre¦Genre¦Tür¦Žanr¦Žanr¦Žanr¦Género¦Genre¦Genere
Alle Genres zeigen¦Show all genres¦Tüm türleri göster¦Prikaži sve žanrove¦Prikaži sve žanrove¦Prikaži sve žanrove¦Mostrar todos los géneros¦Afficher tous les genres¦Mostra tutti i generi
Die Aktionen gelten für den großen Titel oben.¦The actions apply to the large title above.¦İşlemler yukarıdaki büyük başlık için geçerlidir.¦Radnje se odnose na veliki naslov iznad.¦Radnje se odnose na veliki naslov iznad.¦Radnje se odnose na veliki naslov iznad.¦Las acciones se aplican al título grande de arriba.¦Les actions s’appliquent au grand titre ci-dessus.¦Le azioni valgono per il titolo grande sopra.
Mein Profil¦My profile¦Profilim¦Moj profil¦Moj profil¦Moj profil¦Mi perfil¦Mon profil¦Il mio profilo
Gefällt mir¦Liked¦Beğenilen¦Sviđa mi se¦Sviđa mi se¦Sviđa mi se¦Me gusta¦Aimé¦Mi piace
Gesehene Titel¦Titles watched¦İzlenen başlıklar¦Pogledani naslovi¦Pogledani naslovi¦Pogledani naslovi¦Títulos vistos¦Titres vus¦Titoli visti
Punkte nach Genre¦Points by genre¦Türe göre puanlar¦Bodovi po žanru¦Bodovi po žanru¦Bodovi po žanru¦Puntos por género¦Points par genre¦Punti per genere
Gewählte Stimmungen¦Moods picked¦Seçilen ruh halleri¦Odabrana raspoloženja¦Odabrana raspoloženja¦Odabrana raspoloženja¦Estados de ánimo elegidos¦Humeurs choisies¦Umori scelti
Rückgängig¦Undo¦Geri al¦Poništi¦Poništi¦Poništi¦Deshacer¦Annuler¦Annulla
Es werden höchstens so viele Einträge gespeichert:¦At most this many entries are kept:¦En fazla bu kadar kayıt tutulur:¦Čuva se najviše ovoliko stavki:¦Čuva se najviše ovoliko stavki:¦Čuva se najviše ovoliko stavki:¦Se guardan como máximo estas entradas:¦Au maximum ce nombre d’entrées est conservé :¦Vengono conservate al massimo queste voci:
Noch nichts.¦Nothing yet.¦Henüz bir şey yok.¦Još ništa.¦Još ništa.¦Još ništa.¦Todavía nada.¦Rien pour l’instant.¦Ancora niente.
Mehr anzeigen¦Show more¦Daha fazla göster¦Prikaži više¦Prikaži više¦Prikaži više¦Mostrar más¦Afficher plus¦Mostra altro
Filme und Serien zeigen¦Show movies and series¦Film ve dizileri göster¦Prikaži filmove i serije¦Prikaži filmove i serije¦Prikaži filmove i serije¦Mostrar películas y series¦Afficher films et séries¦Mostra film e serie
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦Only a few of your movies and series have TMDB data so far. The suggestions come only from these titles.¦Film ve dizilerinizin şimdilik yalnızca azında TMDB verisi var. Öneriler yalnızca bu başlıklardan gelir.¦Tek nekoliko vaših filmova i serija ima TMDB podatke. Prijedlozi dolaze samo iz tih naslova.¦Tek nekoliko vaših filmova i serija ima TMDB podatke. Prijedlozi dolaze samo iz tih naslova.¦Tek nekoliko vaših filmova i serija ima TMDB podatke. Predlozi dolaze samo iz tih naslova.¦Por ahora, pocas de tus películas y series tienen datos de TMDB. Las sugerencias solo vienen de esos títulos.¦Pour l’instant, peu de vos films et séries ont des données TMDB. Les suggestions viennent uniquement de ces titres.¦Finora pochi dei tuoi film e serie hanno dati TMDB. I suggerimenti arrivano solo da questi titoli.
Titel mit TMDB-Daten¦Titles with TMDB data¦TMDB verisi olan başlıklar¦Naslovi s TMDB podacima¦Naslovi s TMDB podacima¦Naslovi sa TMDB podacima¦Títulos con datos de TMDB¦Titres avec données TMDB¦Titoli con dati TMDB
Keine ähnlichen Titel in deiner Playlist¦No similar titles in your playlist¦Playlistinizde benzer başlık yok¦Nema sličnih naslova u vašoj playlisti¦Nema sličnih naslova na vašoj playlisti¦Nema sličnih naslova u vašoj plejlisti¦No hay títulos parecidos en tu lista¦Aucun titre similaire dans votre playlist¦Nessun titolo simile nella tua playlist
Nicht sicher, was du schauen willst?¦Not sure what to watch?¦Ne izleyeceğinizden emin değil misiniz?¦Niste sigurni šta gledati?¦Niste sigurni što gledati?¦Niste sigurni šta da gledate?¦¿No sabes qué ver?¦Vous ne savez pas quoi regarder ?¦Non sai cosa guardare?
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦Discover suggests five titles from your playlist that fit your mood and your time.¦Discover, playlistinizden ruh halinize ve zamanınıza uygun beş başlık önerir.¦Discover predlaže pet naslova iz vaše playliste, prema vašem raspoloženju i vremenu.¦Discover predlaže pet naslova s vaše playliste, prema vašem raspoloženju i vremenu.¦Discover predlaže pet naslova iz vaše plejliste, prema vašem raspoloženju i vremenu.¦Discover sugiere cinco títulos de tu lista según tu estado de ánimo y tu tiempo.¦Discover suggère cinq titres de votre playlist selon votre humeur et votre temps.¦Discover suggerisce cinque titoli dalla tua playlist in base al tuo umore e al tuo tempo.
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦It learns from your reactions and your history, only in this profile.¦Tepkilerinizden ve geçmişinizden öğrenir, yalnızca bu profilde.¦Uči iz vaših reakcija i vaše historije, samo u ovom profilu.¦Uči iz vaših reakcija i vaše povijesti, samo u ovom profilu.¦Uči iz vaših reakcija i vaše istorije, samo u ovom profilu.¦Aprende de tus reacciones y tu historial, solo en este perfil.¦Il apprend de vos réactions et de votre historique, uniquement dans ce profil.¦Impara dalle tue reazioni e dalla tua cronologia, solo in questo profilo.
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦Discover is optional. You can change this any time in Settings > Discover.¦Discover isteğe bağlıdır. Bunu istediğiniz zaman Ayarlar > Discover bölümünden değiştirebilirsiniz.¦Discover je neobavezan. Ovo možete promijeniti bilo kada u Postavke > Discover.¦Discover nije obavezan. To možete promijeniti bilo kada u Postavke > Discover.¦Discover nije obavezan. Ovo možete promeniti bilo kada u Podešavanja > Discover.¦Discover es opcional. Puedes cambiarlo cuando quieras en Ajustes > Discover.¦Discover est facultatif. Vous pouvez changer cela à tout moment dans Réglages > Discover.¦Discover è facoltativo. Puoi cambiarlo in qualsiasi momento in Impostazioni > Discover.
Discover einschalten¦Turn on Discover¦Discover'ı aç¦Uključi Discover¦Uključi Discover¦Uključi Discover¦Activar Discover¦Activer Discover¦Attiva Discover
Anpassen¦Customize¦Özelleştir¦Prilagodi¦Prilagodi¦Prilagodi¦Personalizar¦Personnaliser¦Personalizza
Vorerst überspringen¦Skip for now¦Şimdilik atla¦Preskoči za sada¦Preskoči za sada¦Preskoči za sada¦Omitir por ahora¦Passer pour l’instant¦Salta per ora
"""

val DictT275Nl = """
Discover verwenden¦Discover gebruiken
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦Vijf suggesties uit je playlist die passen bij je stemming en tijd. Uit: er draait niets op de achtergrond, je gegevens blijven bewaard.
Menüeintrag zeigen, wenn Discover aus ist¦Menu-item tonen als Discover uit staat
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦Het item wordt dan gedimd getoond. Uit: het item is verborgen.
Stimmungsauswahl (MoodPicker)¦Stemming kiezen (MoodPicker)
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦Kies stemming, tijd en soort vóór de suggesties.
Persönliche Vorschläge¦Persoonlijke suggesties
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦Wat je leuk vond, bepaalt mee de volgorde.
Aus meinen Reaktionen lernen¦Leren van mijn reacties
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦Slaat in dit profiel op wat je leuk vindt, wat je niet interesseert en welke stemmingen je kiest. Uit: er wordt niets opgeslagen.
Erklärungen anzeigen¦Uitleg tonen
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦Een korte zin waarom een titel wordt voorgesteld.
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦Bereidt de suggesties na een playlist-update op de achtergrond opnieuw voor. Uit: pas bij het openen van Discover.
Verlauf und Fortschritt nutzen¦Geschiedenis en voortgang gebruiken
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦Al bekeken titels worden niet voorgesteld, je geschiedenis telt mee in de suggesties.
Empfehlungsprofil zurücksetzen¦Aanbevelingsprofiel resetten
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦Wist wat Discover over je smaak heeft geleerd. Instellingen en aanbevelingsgeschiedenis blijven.
Empfehlungsprofil wurde zurückgesetzt.¦Aanbevelingsprofiel is gereset.
Empfehlungsverlauf löschen¦Aanbevelingsgeschiedenis wissen
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦Wist de lijst met onlangs getoonde suggesties. Instellingen en smaak blijven.
Empfehlungsverlauf wurde gelöscht.¦Aanbevelingsgeschiedenis is gewist.
Daten in diesem Profil¦Gegevens in dit profiel
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦Discover heeft een TMDB-sleutel nodig (Instellingen > API-sleutel).
Vorschläge nach Stimmung und Zeit¦Suggesties op stemming en tijd
Weil dir Ähnliches gefallen hat¦Omdat je iets vergelijkbaars leuk vond
Passt zu deinem Geschmack¦Past bij je smaak
Passt zu deiner Stimmung¦Past bij je stemming
Passt in deine Zeit¦Past in je tijd
Sehr gut bewertet¦Zeer goed beoordeeld
Eine Überraschung für dich¦Een verrassing voor jou
Kein TMDB-Schlüssel¦Geen TMDB-sleutel
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦Met een TMDB-sleutel stelt Discover films en series uit je playlist voor. Zonder sleutel verstuurt Discover geen verzoeken.
TMDB-Schlüssel hinzufügen¦TMDB-sleutel toevoegen
Discover ist aus¦Discover staat uit
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦Als Discover aanstaat, stelt het titels uit je playlist voor die passen bij je stemming en tijd. Wat Discover heeft geleerd, blijft bewaard.
Lustig¦Grappig
Gute Laune¦Vrolijk
Romantisch¦Romantiek
Spannend¦Spanning
Gruselig¦Eng
Kopfkino¦Hersenkraker
Nachdenklich¦Bedachtzaam
Unter 30 Min.¦Onder 30 min.
30–60 Min.¦30–60 min.
60–90 Min.¦60–90 min.
90–120 Min.¦90–120 min.
Über 2 Std.¦Meer dan 2 uur
Filme und Serien¦Films en series
Stimmung¦Stemming
Zeit¦Tijd
Mehr davon¦Meer zoals dit
Kein Interesse¦Geen interesse
Noch keine Vorschläge¦Nog geen suggesties
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦Discover heeft films en series met TMDB-gegevens nodig. De genreherkenning verzamelt ze op de achtergrond; probeer het later opnieuw.
Nichts Passendes gefunden¦Niets passends gevonden
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦Je playlist heeft geen titels voor deze keuze.
Jede Länge zeigen¦Elke lengte tonen
Genre¦Genre
Alle Genres zeigen¦Alle genres tonen
Die Aktionen gelten für den großen Titel oben.¦De acties gelden voor de grote titel hierboven.
Mein Profil¦Mijn profiel
Gefällt mir¦Geliked
Gesehene Titel¦Bekeken titels
Punkte nach Genre¦Punten per genre
Gewählte Stimmungen¦Gekozen stemmingen
Rückgängig¦Ongedaan maken
Es werden höchstens so viele Einträge gespeichert:¦Er worden maximaal zoveel items bewaard:
Noch nichts.¦Nog niets.
Mehr anzeigen¦Meer tonen
Filme und Serien zeigen¦Films en series tonen
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦Nog maar weinig van je films en series hebben TMDB-gegevens. De suggesties komen alleen uit deze titels.
Titel mit TMDB-Daten¦Titels met TMDB-gegevens
Keine ähnlichen Titel in deiner Playlist¦Geen vergelijkbare titels in je playlist
Nicht sicher, was du schauen willst?¦Weet je niet wat je wilt kijken?
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦Discover stelt vijf titels uit je playlist voor die passen bij je stemming en je tijd.
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦Het leert van je reacties en je geschiedenis, alleen in dit profiel.
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦Discover is optioneel. Je kunt dit altijd wijzigen via Instellingen > Discover.
Discover einschalten¦Discover inschakelen
Anpassen¦Aanpassen
Vorerst überspringen¦Nu overslaan
"""

val DictT275Ar = """
Discover verwenden¦استخدام Discover
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦خمسة اقتراحات من قائمة التشغيل لديك تناسب مزاجك ووقتك. عند الإيقاف: لا يعمل شيء في الخلفية وتبقى بياناتك محفوظة.
Menüeintrag zeigen, wenn Discover aus ist¦إظهار عنصر القائمة عند إيقاف Discover
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦يظهر العنصر عندها باهتًا. عند الإيقاف: يكون العنصر مخفيًا.
Stimmungsauswahl (MoodPicker)¦اختيار المزاج (MoodPicker)
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦اختر المزاج والوقت والنوع قبل الاقتراحات.
Persönliche Vorschläge¦اقتراحات شخصية
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦ما أعجبك يساهم في تحديد الترتيب.
Aus meinen Reaktionen lernen¦التعلّم من تفاعلاتي
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦يحفظ في هذا الملف الشخصي ما يعجبك وما لا يهمك والحالات المزاجية التي تختارها. عند الإيقاف: لا يُحفظ أي شيء.
Erklärungen anzeigen¦إظهار التوضيحات
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦جملة قصيرة توضح سبب اقتراح العنوان.
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦يعيد تجهيز الاقتراحات في الخلفية بعد تحديث قائمة التشغيل. عند الإيقاف: فقط عند فتح Discover.
Verlauf und Fortschritt nutzen¦استخدام السجل والتقدّم
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦لا تُقترح العناوين التي شاهدتها، ويؤثر سجلّك في الاقتراحات.
Empfehlungsprofil zurücksetzen¦إعادة تعيين ملف التوصيات
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦يحذف ما تعلّمه Discover عن ذوقك. تبقى الإعدادات وسجل التوصيات.
Empfehlungsprofil wurde zurückgesetzt.¦تمت إعادة تعيين ملف التوصيات.
Empfehlungsverlauf löschen¦مسح سجل التوصيات
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦يحذف قائمة الاقتراحات المعروضة مؤخرًا. تبقى الإعدادات والذوق.
Empfehlungsverlauf wurde gelöscht.¦تم مسح سجل التوصيات.
Daten in diesem Profil¦البيانات في هذا الملف الشخصي
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦يحتاج Discover إلى مفتاح TMDB (الإعدادات > مفاتيح API).
Vorschläge nach Stimmung und Zeit¦اقتراحات حسب المزاج والوقت
Weil dir Ähnliches gefallen hat¦لأنك أحببت عناوين مشابهة
Passt zu deinem Geschmack¦يناسب ذوقك
Passt zu deiner Stimmung¦يناسب مزاجك
Passt in deine Zeit¦يناسب وقتك
Sehr gut bewertet¦تقييم عالٍ جدًا
Eine Überraschung für dich¦مفاجأة لك
Kein TMDB-Schlüssel¦لا يوجد مفتاح TMDB
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦مع مفتاح TMDB يقترح Discover أفلامًا ومسلسلات من قائمة التشغيل لديك. بدون مفتاح لا يرسل Discover أي طلبات.
TMDB-Schlüssel hinzufügen¦أضف مفتاح TMDB
Discover ist aus¦Discover متوقف
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦عند التشغيل يقترح Discover عناوين من قائمة التشغيل لديك تناسب مزاجك ووقتك. ما تعلّمه Discover يبقى محفوظًا.
Lustig¦مضحك
Gute Laune¦مزاج جيد
Romantisch¦رومانسي
Spannend¦مشوّق
Gruselig¦مخيف
Kopfkino¦يحيّر العقل
Nachdenklich¦للتأمل
Unter 30 Min.¦أقل من 30 دقيقة
30–60 Min.¦30–60 دقيقة
60–90 Min.¦60–90 دقيقة
90–120 Min.¦90–120 دقيقة
Über 2 Std.¦أكثر من ساعتين
Filme und Serien¦أفلام ومسلسلات
Stimmung¦المزاج
Zeit¦الوقت
Mehr davon¦المزيد مثل هذا
Kein Interesse¦غير مهتم
Noch keine Vorschläge¦لا توجد اقتراحات بعد
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦يحتاج Discover إلى أفلام ومسلسلات ببيانات من TMDB. يجمعها التعرّف على الأنواع في الخلفية؛ حاول مرة أخرى لاحقًا.
Nichts Passendes gefunden¦لم يُعثر على شيء مناسب
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦لا تحتوي قائمتك على عناوين لهذا الاختيار.
Jede Länge zeigen¦عرض أي مدة
Genre¦النوع
Alle Genres zeigen¦عرض كل الأنواع
Die Aktionen gelten für den großen Titel oben.¦تنطبق الإجراءات على العنوان الكبير أعلاه.
Mein Profil¦ملفي
Gefällt mir¦أعجبني
Gesehene Titel¦العناوين المشاهدة
Punkte nach Genre¦النقاط حسب النوع
Gewählte Stimmungen¦المزاجات المختارة
Rückgängig¦تراجع
Es werden höchstens so viele Einträge gespeichert:¦يتم حفظ هذا العدد كحد أقصى:
Noch nichts.¦لا شيء بعد.
Mehr anzeigen¦عرض المزيد
Filme und Serien zeigen¦عرض الأفلام والمسلسلات
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦قليل فقط من أفلامك ومسلسلاتك لديه بيانات من TMDB حتى الآن. تأتي الاقتراحات من هذه العناوين فقط.
Titel mit TMDB-Daten¦عناوين ببيانات TMDB
Keine ähnlichen Titel in deiner Playlist¦لا توجد عناوين مشابهة في قائمتك
Nicht sicher, was du schauen willst?¦لست متأكدًا مما تشاهده؟
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦يقترح Discover خمسة عناوين من قائمة التشغيل لديك تناسب مزاجك ووقتك.
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦يتعلّم من تفاعلاتك وسجلّك، في هذا الملف الشخصي فقط.
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦Discover اختياري. يمكنك تغيير ذلك في أي وقت من الإعدادات > Discover.
Discover einschalten¦تشغيل Discover
Anpassen¦تخصيص
Vorerst überspringen¦تخطَّ الآن
"""

val DictT275Pl = """
Discover verwenden¦Używaj Discover
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦Pięć propozycji z Twojej playlisty, dopasowanych do nastroju i czasu. Wyłączone: nic nie działa w tle, Twoje dane zostają zachowane.
Menüeintrag zeigen, wenn Discover aus ist¦Pokazuj pozycję menu, gdy Discover jest wyłączony
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦Pozycja jest wtedy przyciemniona. Wyłączone: pozycja jest ukryta.
Stimmungsauswahl (MoodPicker)¦Wybór nastroju (MoodPicker)
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦Przed propozycjami wybierz nastrój, czas i rodzaj.
Persönliche Vorschläge¦Osobiste propozycje
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦To, co Ci się podobało, wpływa na kolejność.
Aus meinen Reaktionen lernen¦Ucz się z moich reakcji
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦Zapisuje w tym profilu, co Ci się podoba, co Cię nie interesuje i jakie nastroje wybierasz. Wyłączone: nic nie jest zapisywane.
Erklärungen anzeigen¦Pokazuj wyjaśnienia
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦Krótkie zdanie, dlaczego tytuł jest proponowany.
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦Po aktualizacji playlisty ponownie przygotowuje propozycje w tle. Wyłączone: dopiero po otwarciu Discover.
Verlauf und Fortschritt nutzen¦Korzystaj z historii i postępu
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦Obejrzane tytuły nie są proponowane, a Twoja historia wpływa na propozycje.
Empfehlungsprofil zurücksetzen¦Resetuj profil rekomendacji
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦Usuwa to, czego Discover nauczył się o Twoim guście. Ustawienia i historia rekomendacji pozostają.
Empfehlungsprofil wurde zurückgesetzt.¦Profil rekomendacji został zresetowany.
Empfehlungsverlauf löschen¦Wyczyść historię rekomendacji
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦Usuwa listę ostatnio pokazanych propozycji. Ustawienia i gust pozostają.
Empfehlungsverlauf wurde gelöscht.¦Historia rekomendacji została wyczyszczona.
Daten in diesem Profil¦Dane w tym profilu
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦Discover wymaga klucza TMDB (Ustawienia > Klucze API).
Vorschläge nach Stimmung und Zeit¦Propozycje według nastroju i czasu
Weil dir Ähnliches gefallen hat¦Bo podobały Ci się podobne tytuły
Passt zu deinem Geschmack¦Pasuje do Twojego gustu
Passt zu deiner Stimmung¦Pasuje do Twojego nastroju
Passt in deine Zeit¦Mieści się w Twoim czasie
Sehr gut bewertet¦Bardzo dobrze oceniany
Eine Überraschung für dich¦Niespodzianka dla Ciebie
Kein TMDB-Schlüssel¦Brak klucza TMDB
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦Z kluczem TMDB Discover proponuje filmy i seriale z Twojej playlisty. Bez klucza Discover nie wysyła żadnych zapytań.
TMDB-Schlüssel hinzufügen¦Dodaj klucz TMDB
Discover ist aus¦Discover jest wyłączony
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦Po włączeniu Discover proponuje tytuły z Twojej playlisty dopasowane do nastroju i czasu. To, czego Discover się nauczył, zostaje zachowane.
Lustig¦Zabawny
Gute Laune¦Na dobry humor
Romantisch¦Romantyczny
Spannend¦Trzymający w napięciu
Gruselig¦Straszny
Kopfkino¦Zakręcony
Nachdenklich¦Skłaniający do refleksji
Unter 30 Min.¦Poniżej 30 min
30–60 Min.¦30–60 min.
60–90 Min.¦60–90 min.
90–120 Min.¦90–120 min.
Über 2 Std.¦Ponad 2 godz.
Filme und Serien¦Filmy i seriale
Stimmung¦Nastrój
Zeit¦Czas
Mehr davon¦Więcej takich
Kein Interesse¦Nie interesuje mnie
Noch keine Vorschläge¦Brak propozycji
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦Discover potrzebuje filmów i seriali z danymi z TMDB. Rozpoznawanie gatunków zbiera je w tle; spróbuj ponownie później.
Nichts Passendes gefunden¦Nic nie znaleziono
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦Twoja playlista nie ma tytułów dla tego wyboru.
Jede Länge zeigen¦Pokaż dowolną długość
Genre¦Gatunek
Alle Genres zeigen¦Pokaż wszystkie gatunki
Die Aktionen gelten für den großen Titel oben.¦Akcje dotyczą dużego tytułu powyżej.
Mein Profil¦Mój profil
Gefällt mir¦Polubione
Gesehene Titel¦Obejrzane tytuły
Punkte nach Genre¦Punkty według gatunku
Gewählte Stimmungen¦Wybrane nastroje
Rückgängig¦Cofnij
Es werden höchstens so viele Einträge gespeichert:¦Zapisywanych jest najwyżej tyle pozycji:
Noch nichts.¦Na razie nic.
Mehr anzeigen¦Pokaż więcej
Filme und Serien zeigen¦Pokaż filmy i seriale
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦Na razie tylko niewiele twoich filmów i seriali ma dane z TMDB. Propozycje pochodzą tylko z tych tytułów.
Titel mit TMDB-Daten¦Tytuły z danymi TMDB
Keine ähnlichen Titel in deiner Playlist¦Brak podobnych tytułów na twojej playliście
Nicht sicher, was du schauen willst?¦Nie wiesz, co obejrzeć?
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦Discover proponuje pięć tytułów z Twojej playlisty, dopasowanych do nastroju i czasu.
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦Uczy się na podstawie Twoich reakcji i historii, tylko w tym profilu.
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦Discover jest opcjonalny. Możesz to zmienić w dowolnej chwili w Ustawienia > Discover.
Discover einschalten¦Włącz Discover
Anpassen¦Dostosuj
Vorerst überspringen¦Pomiń na razie
"""

val DictT275Zh = """
Discover verwenden¦使用 Discover
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦从你的播放列表中挑选五个符合心情和时间的推荐。关闭后：后台不运行任何任务，你的数据会保留。
Menüeintrag zeigen, wenn Discover aus ist¦Discover 关闭时显示菜单项
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦菜单项会以灰显方式显示。关闭：菜单项隐藏。
Stimmungsauswahl (MoodPicker)¦心情选择（MoodPicker）
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦在推荐之前选择心情、时间和类型。
Persönliche Vorschläge¦个性化推荐
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦你喜欢过的内容会影响排序。
Aus meinen Reaktionen lernen¦从我的反馈中学习
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦在此配置文件中保存你喜欢的、不感兴趣的内容以及你选择的心情。关闭：不保存任何内容。
Erklärungen anzeigen¦显示推荐理由
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦用一句话说明为什么推荐这个标题。
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦播放列表更新后在后台重新准备推荐。关闭：仅在打开 Discover 时准备。
Verlauf und Fortschritt nutzen¦使用观看记录和进度
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦已看过的标题不会被推荐，你的观看记录会影响推荐。
Empfehlungsprofil zurücksetzen¦重置推荐档案
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦删除 Discover 学到的你的口味。设置和推荐记录保留。
Empfehlungsprofil wurde zurückgesetzt.¦推荐档案已重置。
Empfehlungsverlauf löschen¦清除推荐记录
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦删除最近显示的推荐列表。设置和口味保留。
Empfehlungsverlauf wurde gelöscht.¦推荐记录已清除。
Daten in diesem Profil¦此配置文件中的数据
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦Discover 需要 TMDB 密钥（设置 > API 密钥）。
Vorschläge nach Stimmung und Zeit¦按心情和时间推荐
Weil dir Ähnliches gefallen hat¦因为你喜欢过类似的标题
Passt zu deinem Geschmack¦符合你的口味
Passt zu deiner Stimmung¦符合你的心情
Passt in deine Zeit¦适合你的时间
Sehr gut bewertet¦评分很高
Eine Überraschung für dich¦给你的惊喜
Kein TMDB-Schlüssel¦没有 TMDB 密钥
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦有了 TMDB 密钥，Discover 会从你的播放列表中推荐电影和剧集。没有密钥时，Discover 不会发送任何请求。
TMDB-Schlüssel hinzufügen¦添加 TMDB 密钥
Discover ist aus¦Discover 已关闭
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦开启后，Discover 会从你的播放列表中推荐符合你心情和时间的标题。Discover 已学到的内容会保留。
Lustig¦搞笑
Gute Laune¦轻松愉快
Romantisch¦浪漫
Spannend¦紧张刺激
Gruselig¦恐怖
Kopfkino¦烧脑
Nachdenklich¦引人深思
Unter 30 Min.¦30 分钟以内
30–60 Min.¦30–60 分钟
60–90 Min.¦60–90 分钟
90–120 Min.¦90–120 分钟
Über 2 Std.¦2 小时以上
Filme und Serien¦电影和剧集
Stimmung¦心情
Zeit¦时长
Mehr davon¦更多类似
Kein Interesse¦不感兴趣
Noch keine Vorschläge¦暂无推荐
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦Discover 需要带有 TMDB 数据的电影和剧集。类型识别会在后台收集这些数据，请稍后再试。
Nichts Passendes gefunden¦未找到合适的内容
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦你的播放列表中没有符合此选择的标题。
Jede Länge zeigen¦显示任意时长
Genre¦类型
Alle Genres zeigen¦显示所有类型
Die Aktionen gelten für den großen Titel oben.¦这些操作针对上方的大标题。
Mein Profil¦我的资料
Gefällt mir¦喜欢
Gesehene Titel¦已观看的标题
Punkte nach Genre¦按类型的分数
Gewählte Stimmungen¦所选情绪
Rückgängig¦撤销
Es werden höchstens so viele Einträge gespeichert:¦最多保存这么多条记录:
Noch nichts.¦暂无。
Mehr anzeigen¦显示更多
Filme und Serien zeigen¦显示电影和剧集
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦目前只有少数电影和剧集有 TMDB 数据。推荐只来自这些标题。
Titel mit TMDB-Daten¦有 TMDB 数据的标题
Keine ähnlichen Titel in deiner Playlist¦你的播放列表中没有类似的标题
Nicht sicher, was du schauen willst?¦不知道看什么？
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦Discover 从你的播放列表中推荐五个符合你心情和时间的影片。
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦它会根据你的反应和观看记录学习，仅限当前用户档案。
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦Discover 是可选的。你可以随时在 设置 > Discover 中更改。
Discover einschalten¦开启 Discover
Anpassen¦自定义
Vorerst überspringen¦暂时跳过
"""

val DictT275Pt = """
Discover verwenden¦Usar o Discover
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦Cinco sugestões da sua lista, de acordo com seu humor e seu tempo. Desligado: nada roda em segundo plano e seus dados são mantidos.
Menüeintrag zeigen, wenn Discover aus ist¦Mostrar o item do menu quando o Discover estiver desligado
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦O item aparece esmaecido. Desligado: o item fica oculto.
Stimmungsauswahl (MoodPicker)¦Escolha de humor (MoodPicker)
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦Escolha humor, tempo e tipo antes das sugestões.
Persönliche Vorschläge¦Sugestões pessoais
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦O que você curtiu ajuda a definir a ordem.
Aus meinen Reaktionen lernen¦Aprender com minhas reações
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦Salva neste perfil o que você curte, o que não te interessa e quais humores você escolhe. Desligado: nada é salvo.
Erklärungen anzeigen¦Mostrar explicações
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦Uma frase curta sobre por que um título foi sugerido.
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦Prepara as sugestões de novo em segundo plano após uma atualização da lista. Desligado: só ao abrir o Discover.
Verlauf und Fortschritt nutzen¦Usar histórico e progresso
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦Títulos já assistidos não são sugeridos e seu histórico influencia as sugestões.
Empfehlungsprofil zurücksetzen¦Redefinir perfil de recomendações
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦Apaga o que o Discover aprendeu sobre seu gosto. Configurações e histórico de recomendações permanecem.
Empfehlungsprofil wurde zurückgesetzt.¦Perfil de recomendações redefinido.
Empfehlungsverlauf löschen¦Limpar histórico de recomendações
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦Apaga a lista de sugestões mostradas recentemente. Configurações e gosto permanecem.
Empfehlungsverlauf wurde gelöscht.¦Histórico de recomendações limpo.
Daten in diesem Profil¦Dados deste perfil
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦O Discover precisa de uma chave do TMDB (Configurações > Chaves de API).
Vorschläge nach Stimmung und Zeit¦Sugestões por humor e tempo
Weil dir Ähnliches gefallen hat¦Porque você curtiu títulos parecidos
Passt zu deinem Geschmack¦Combina com seu gosto
Passt zu deiner Stimmung¦Combina com seu humor
Passt in deine Zeit¦Cabe no seu tempo
Sehr gut bewertet¦Muito bem avaliado
Eine Überraschung für dich¦Uma surpresa para você
Kein TMDB-Schlüssel¦Sem chave TMDB
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦Com uma chave TMDB, o Discover sugere filmes e séries da sua playlist. Sem chave, o Discover não envia nenhum pedido.
TMDB-Schlüssel hinzufügen¦Adicionar uma chave TMDB
Discover ist aus¦O Discover está desligado
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦Ligado, o Discover sugere títulos da sua playlist de acordo com o seu humor e o seu tempo. O que o Discover aprendeu é mantido.
Lustig¦Divertido
Gute Laune¦Bom humor
Romantisch¦Romântico
Spannend¦Emocionante
Gruselig¦Assustador
Kopfkino¦Alucinante
Nachdenklich¦Reflexivo
Unter 30 Min.¦Menos de 30 min
30–60 Min.¦30–60 min.
60–90 Min.¦60–90 min.
90–120 Min.¦90–120 min.
Über 2 Std.¦Mais de 2 h
Filme und Serien¦Filmes e séries
Stimmung¦Humor
Zeit¦Tempo
Mehr davon¦Mais como este
Kein Interesse¦Não tenho interesse
Noch keine Vorschläge¦Ainda não há sugestões
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦O Discover precisa de filmes e séries com dados do TMDB. A deteção de géneros recolhe-os em segundo plano; tenta novamente mais tarde.
Nichts Passendes gefunden¦Nada encontrado
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦A tua playlist não tem títulos para esta escolha.
Jede Länge zeigen¦Mostrar qualquer duração
Genre¦Gênero
Alle Genres zeigen¦Mostrar todos os gêneros
Die Aktionen gelten für den großen Titel oben.¦As ações valem para o título grande acima.
Mein Profil¦Meu perfil
Gefällt mir¦Curtidos
Gesehene Titel¦Títulos assistidos
Punkte nach Genre¦Pontos por gênero
Gewählte Stimmungen¦Humores escolhidos
Rückgängig¦Desfazer
Es werden höchstens so viele Einträge gespeichert:¦No máximo, são guardados estes registros:
Noch nichts.¦Ainda nada.
Mehr anzeigen¦Mostrar mais
Filme und Serien zeigen¦Mostrar filmes e séries
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦Por enquanto, poucos dos teus filmes e séries têm dados do TMDB. As sugestões vêm apenas destes títulos.
Titel mit TMDB-Daten¦Títulos com dados do TMDB
Keine ähnlichen Titel in deiner Playlist¦Não há títulos semelhantes na tua playlist
Nicht sicher, was du schauen willst?¦Não sabe o que assistir?
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦O Discover sugere cinco títulos da sua playlist de acordo com seu humor e seu tempo.
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦Ele aprende com suas reações e seu histórico, apenas neste perfil.
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦O Discover é opcional. Você pode mudar isso a qualquer momento em Configurações > Discover.
Discover einschalten¦Ativar o Discover
Anpassen¦Personalizar
Vorerst überspringen¦Pular por enquanto
"""

val DictT275He = """
Discover verwenden¦שימוש ב-Discover
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦חמש הצעות מהפלייליסט שלך שמתאימות למצב הרוח ולזמן שלך. כבוי: שום דבר לא פועל ברקע, והנתונים שלך נשמרים.
Menüeintrag zeigen, wenn Discover aus ist¦הצג את פריט התפריט כאשר Discover כבוי
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦הפריט יוצג אז מעומעם. כבוי: הפריט מוסתר.
Stimmungsauswahl (MoodPicker)¦בחירת מצב רוח (MoodPicker)
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦בחר מצב רוח, זמן וסוג לפני ההצעות.
Persönliche Vorschläge¦הצעות אישיות
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦מה שאהבת משפיע על הסדר.
Aus meinen Reaktionen lernen¦ללמוד מהתגובות שלי
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦שומר בפרופיל זה מה אהבת, מה לא מעניין אותך ואילו מצבי רוח בחרת. כבוי: שום דבר לא נשמר.
Erklärungen anzeigen¦הצג הסברים
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦משפט קצר שמסביר למה הכותר מוצע.
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦מכין מחדש את ההצעות ברקע לאחר עדכון פלייליסט. כבוי: רק בעת פתיחת Discover.
Verlauf und Fortschritt nutzen¦שימוש בהיסטוריה ובהתקדמות
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦כותרים שכבר צפית בהם לא יוצעו, וההיסטוריה שלך משפיעה על ההצעות.
Empfehlungsprofil zurücksetzen¦איפוס פרופיל ההמלצות
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦מוחק את מה ש-Discover למד על הטעם שלך. ההגדרות והיסטוריית ההמלצות נשארות.
Empfehlungsprofil wurde zurückgesetzt.¦פרופיל ההמלצות אופס.
Empfehlungsverlauf löschen¦ניקוי היסטוריית ההמלצות
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦מוחק את רשימת ההצעות שהוצגו לאחרונה. ההגדרות והטעם נשארים.
Empfehlungsverlauf wurde gelöscht.¦היסטוריית ההמלצות נוקתה.
Daten in diesem Profil¦נתונים בפרופיל זה
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦Discover צריך מפתח TMDB (הגדרות > מפתחות API).
Vorschläge nach Stimmung und Zeit¦הצעות לפי מצב רוח וזמן
Weil dir Ähnliches gefallen hat¦כי אהבת כותרים דומים
Passt zu deinem Geschmack¦מתאים לטעם שלך
Passt zu deiner Stimmung¦מתאים למצב הרוח שלך
Passt in deine Zeit¦מתאים לזמן שלך
Sehr gut bewertet¦מדורג גבוה מאוד
Eine Überraschung für dich¦הפתעה בשבילך
Kein TMDB-Schlüssel¦אין מפתח TMDB
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦עם מפתח TMDB, Discover מציע סרטים וסדרות מרשימת ההשמעה שלך. בלי מפתח Discover לא שולח בקשות.
TMDB-Schlüssel hinzufügen¦הוסף מפתח TMDB
Discover ist aus¦Discover כבוי
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦כשהוא פועל, Discover מציע כותרים מרשימת ההשמעה שלך לפי מצב הרוח והזמן. מה ש-Discover למד נשמר.
Lustig¦מצחיק
Gute Laune¦מצב רוח טוב
Romantisch¦רומנטי
Spannend¦מותח
Gruselig¦מפחיד
Kopfkino¦מסובב את הראש
Nachdenklich¦מעורר מחשבה
Unter 30 Min.¦פחות מ־30 דק׳
30–60 Min.¦30–60 דק׳
60–90 Min.¦60–90 דק׳
90–120 Min.¦90–120 דק׳
Über 2 Std.¦יותר משעתיים
Filme und Serien¦סרטים וסדרות
Stimmung¦מצב רוח
Zeit¦זמן
Mehr davon¦עוד כמו זה
Kein Interesse¦לא מעניין אותי
Noch keine Vorschläge¦אין עדיין הצעות
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦Discover צריך סרטים וסדרות עם נתוני TMDB. זיהוי הז׳אנרים אוסף אותם ברקע; נסה שוב מאוחר יותר.
Nichts Passendes gefunden¦לא נמצא דבר מתאים
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦ברשימת ההשמעה שלך אין כותרים לבחירה הזו.
Jede Länge zeigen¦הצג כל אורך
Genre¦ז'אנר
Alle Genres zeigen¦הצג את כל הז'אנרים
Die Aktionen gelten für den großen Titel oben.¦הפעולות מתייחסות לכותרת הגדולה שמעל.
Mein Profil¦הפרופיל שלי
Gefällt mir¦אהבתי
Gesehene Titel¦כותרות שנצפו
Punkte nach Genre¦נקודות לפי ז'אנר
Gewählte Stimmungen¦מצבי רוח שנבחרו
Rückgängig¦בטל
Es werden höchstens so viele Einträge gespeichert:¦נשמרים לכל היותר כך הרבה פריטים:
Noch nichts.¦עדיין כלום.
Mehr anzeigen¦הצג עוד
Filme und Serien zeigen¦הצג סרטים וסדרות
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦לעת עתה רק למעט מהסרטים והסדרות שלך יש נתוני TMDB. ההצעות מגיעות רק מהכותרים האלה.
Titel mit TMDB-Daten¦כותרים עם נתוני TMDB
Keine ähnlichen Titel in deiner Playlist¦אין כותרים דומים ברשימת ההשמעה שלך
Nicht sicher, was du schauen willst?¦לא בטוח מה לראות?
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦Discover מציע חמישה כותרים מרשימת ההשמעה שלך, לפי מצב הרוח והזמן שלך.
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦הוא לומד מהתגובות ומההיסטוריה שלך, רק בפרופיל הזה.
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦Discover הוא אופציונלי. אפשר לשנות זאת בכל עת בהגדרות > Discover.
Discover einschalten¦הפעלת Discover
Anpassen¦התאמה אישית
Vorerst überspringen¦דילוג בינתיים
"""

val DictT275Uk = """
Discover verwenden¦Використовувати Discover
Fünf Vorschläge aus deiner Playlist, passend zu Stimmung und Zeit. Aus: Es läuft nichts im Hintergrund, deine Daten bleiben erhalten.¦П’ять пропозицій із вашого плейлиста відповідно до настрою та часу. Вимкнено: у фоні нічого не працює, ваші дані зберігаються.
Menüeintrag zeigen, wenn Discover aus ist¦Показувати пункт меню, коли Discover вимкнено
Der Eintrag erscheint dann abgeblendet. Aus: Der Eintrag ist ausgeblendet.¦Тоді пункт показується приглушеним. Вимкнено: пункт приховано.
Stimmungsauswahl (MoodPicker)¦Вибір настрою (MoodPicker)
Vor den Vorschlägen Stimmung, Zeit und Art wählen.¦Перед пропозиціями оберіть настрій, час і тип.
Persönliche Vorschläge¦Персональні пропозиції
Was dir gefallen hat, bestimmt die Reihenfolge mit.¦Те, що вам сподобалося, впливає на порядок.
Aus meinen Reaktionen lernen¦Навчатися з моїх реакцій
Speichert in diesem Profil, was dir gefällt, was dich nicht interessiert und welche Stimmungen du wählst. Aus: Es wird nichts gespeichert.¦Зберігає в цьому профілі, що вам подобається, що вас не цікавить і які настрої ви обираєте. Вимкнено: нічого не зберігається.
Erklärungen anzeigen¦Показувати пояснення
Ein kurzer Satz, warum ein Titel vorgeschlagen wird.¦Коротке речення про те, чому пропонується назва.
Bereitet die Vorschläge nach einem Playlist-Update im Hintergrund neu vor. Aus: erst beim Öffnen von Discover.¦Після оновлення плейлиста знову готує пропозиції у фоні. Вимкнено: лише під час відкриття Discover.
Verlauf und Fortschritt nutzen¦Використовувати історію та прогрес
Bereits gesehene Titel werden nicht vorgeschlagen, dein Verlauf fließt in die Vorschläge ein.¦Уже переглянуті назви не пропонуються, а ваша історія впливає на пропозиції.
Empfehlungsprofil zurücksetzen¦Скинути профіль рекомендацій
Löscht, was Discover über deinen Geschmack gelernt hat. Einstellungen und Empfehlungsverlauf bleiben.¦Видаляє те, що Discover дізнався про ваші вподобання. Налаштування та історія рекомендацій залишаються.
Empfehlungsprofil wurde zurückgesetzt.¦Профіль рекомендацій скинуто.
Empfehlungsverlauf löschen¦Очистити історію рекомендацій
Löscht die Liste der zuletzt gezeigten Vorschläge. Einstellungen und Geschmack bleiben.¦Видаляє список нещодавно показаних пропозицій. Налаштування та вподобання залишаються.
Empfehlungsverlauf wurde gelöscht.¦Історію рекомендацій очищено.
Daten in diesem Profil¦Дані в цьому профілі
Discover braucht einen TMDB-Schlüssel (Einstellungen > API-Schlüssel).¦Discover потребує ключа TMDB (Налаштування > API-ключі).
Vorschläge nach Stimmung und Zeit¦Пропозиції за настроєм і часом
Weil dir Ähnliches gefallen hat¦Бо вам сподобалося щось схоже
Passt zu deinem Geschmack¦Відповідає вашим уподобанням
Passt zu deiner Stimmung¦Відповідає вашому настрою
Passt in deine Zeit¦Вкладається у ваш час
Sehr gut bewertet¦Дуже високо оцінено
Eine Überraschung für dich¦Сюрприз для вас
Kein TMDB-Schlüssel¦Немає ключа TMDB
Mit einem TMDB-Schlüssel schlägt Discover Filme und Serien aus deiner Playlist vor. Ohne Schlüssel sendet Discover keine Anfragen.¦З ключем TMDB Discover пропонує фільми й серіали з вашого плейлиста. Без ключа Discover не надсилає жодних запитів.
TMDB-Schlüssel hinzufügen¦Додати ключ TMDB
Discover ist aus¦Discover вимкнено
Eingeschaltet schlägt Discover Titel aus deiner Playlist vor, passend zu Stimmung und Zeit. Was Discover gelernt hat, ist erhalten geblieben.¦Коли Discover увімкнено, він пропонує назви з вашого плейлиста відповідно до настрою та часу. Те, чого Discover навчився, зберігається.
Lustig¦Смішне
Gute Laune¦Для гарного настрою
Romantisch¦Романтичне
Spannend¦Захопливе
Gruselig¦Страшне
Kopfkino¦Заплутане
Nachdenklich¦Для роздумів
Unter 30 Min.¦До 30 хв
30–60 Min.¦30–60 хв
60–90 Min.¦60–90 хв
90–120 Min.¦90–120 хв
Über 2 Std.¦Понад 2 год
Filme und Serien¦Фільми й серіали
Stimmung¦Настрій
Zeit¦Час
Mehr davon¦Більше схожого
Kein Interesse¦Не цікаво
Noch keine Vorschläge¦Ще немає пропозицій
Discover braucht Filme und Serien mit Daten von TMDB. Die Genre-Erkennung sammelt sie im Hintergrund; versuche es später noch einmal.¦Discover потрібні фільми й серіали з даними TMDB. Розпізнавання жанрів збирає їх у фоні; спробуйте пізніше.
Nichts Passendes gefunden¦Нічого не знайдено
Für diese Auswahl gibt es in deiner Playlist keine passenden Titel.¦У вашому плейлисті немає назв для цього вибору.
Jede Länge zeigen¦Показати будь-яку тривалість
Genre¦Жанр
Alle Genres zeigen¦Показати всі жанри
Die Aktionen gelten für den großen Titel oben.¦Дії стосуються великої назви вгорі.
Mein Profil¦Мій профіль
Gefällt mir¦Сподобалось
Gesehene Titel¦Переглянуті назви
Punkte nach Genre¦Бали за жанром
Gewählte Stimmungen¦Обрані настрої
Rückgängig¦Скасувати
Es werden höchstens so viele Einträge gespeichert:¦Зберігається не більше такої кількості записів:
Noch nichts.¦Поки що нічого.
Mehr anzeigen¦Показати більше
Filme und Serien zeigen¦Показати фільми й серіали
Erst wenige deiner Filme und Serien haben Daten von TMDB. Die Vorschläge kommen nur aus diesen Titeln.¦Поки що лише небагато ваших фільмів і серіалів мають дані TMDB. Пропозиції надходять лише з цих назв.
Titel mit TMDB-Daten¦Назви з даними TMDB
Keine ähnlichen Titel in deiner Playlist¦У вашому плейлисті немає схожих назв
Nicht sicher, was du schauen willst?¦Не знаєте, що подивитися?
Discover schlägt fünf Titel aus deiner Playlist vor, passend zu deiner Stimmung und deiner Zeit.¦Discover пропонує п’ять назв із вашого плейлиста відповідно до настрою та часу.
Es lernt aus deinen Reaktionen und deinem Verlauf, nur in diesem Profil.¦Він вчиться на ваших реакціях та історії, лише в цьому профілі.
Discover ist freiwillig. Du kannst das jederzeit unter Einstellungen > Discover ändern.¦Discover необов’язковий. Це можна змінити будь-коли в Налаштування > Discover.
Discover einschalten¦Увімкнути Discover
Anpassen¦Налаштувати
Vorerst überspringen¦Поки пропустити
"""
