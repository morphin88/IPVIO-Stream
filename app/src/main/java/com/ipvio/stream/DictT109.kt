package com.ipvio.stream

// T-109c: choose languages and categories before a playlist is loaded (Settings > Playlists, and the question when a playlist is added).
// Format: key¦English¦Turkish¦Bosnian¦Croatian¦Serbian¦Spanish¦French¦Italian (Croatian and Serbian empty = same as Bosnian).
// Dutch, Arabic, Polish, Chinese and Portuguese: own columns below.
// Drafted by the assistant, not reviewed by native speakers.
val DictT109 = """
Welche Sprachen schaust du?¦Which languages do you watch?¦Hangi dillerde izliyorsun?¦Koje jezike gledaš?¦¦¦¿En qué idiomas ves contenido?¦Dans quelles langues regardes-tu ?¦In quali lingue guardi i contenuti?
Die App hat {#0} Kategorien in {#1} Sprachen gefunden. Nur die gewählten Sprachen werden geladen. Das geht schneller und braucht weniger Speicher.¦The app found {#0} categories in {#1} languages. Only the chosen languages are loaded. This is faster and needs less memory.¦Uygulama {#1} dilde {#0} kategori buldu. Yalnızca seçilen diller yüklenir. Bu daha hızlıdır ve daha az bellek kullanır.¦Aplikacija je pronašla {#0} kategorija na {#1} jezika. Učitavaju se samo odabrani jezici. Tako je brže i treba manje memorije.¦¦¦La app encontró {#0} categorías en {#1} idiomas. Solo se cargan los idiomas elegidos. Es más rápido y necesita menos memoria.¦L'appli a trouvé {#0} catégories dans {#1} langues. Seules les langues choisies sont chargées. C'est plus rapide et demande moins de mémoire.¦L'app ha trovato {#0} categorie in {#1} lingue. Vengono caricate solo le lingue scelte. È più veloce e richiede meno memoria.
Weiter¦Next¦İleri¦Dalje¦¦¦Siguiente¦Suivant¦Avanti
Alle auswählen¦Select all¦Tümünü seç¦Odaberi sve¦¦¦Seleccionar todo¦Tout sélectionner¦Seleziona tutto
Keine auswählen¦Select none¦Hiçbirini seçme¦Ne odaberi ništa¦¦¦No seleccionar nada¦Tout désélectionner¦Deseleziona tutto
{#0} Kategorien¦{#0} categories¦{#0} kategori¦{#0} kategorija¦¦¦{#0} categorías¦{#0} catégories¦{#0} categorie
{#0} Einträge¦{#0} entries¦{#0} öğe¦{#0} stavki¦¦¦{#0} entradas¦{#0} entrées¦{#0} voci
Bitte mindestens eine Kategorie wählen.¦Please choose at least one category.¦Lütfen en az bir kategori seç.¦Odaberi najmanje jednu kategoriju.¦¦¦Elige al menos una categoría.¦Choisis au moins une catégorie.¦Scegli almeno una categoria.
{#0} von {#1} Kategorien gewählt¦{#0} of {#1} categories selected¦{#1} kategoriden {#0} tanesi seçili¦Odabrano {#0} od {#1} kategorija¦¦¦{#0} de {#1} categorías seleccionadas¦{#0} catégories sur {#1} sélectionnées¦{#0} categorie su {#1} selezionate
Keine Kategorie gefunden¦No category found¦Kategori bulunamadı¦Nije pronađena nijedna kategorija¦¦¦No se encontró ninguna categoría¦Aucune catégorie trouvée¦Nessuna categoria trovata
Inhalte vor dem Laden wählen¦Choose content before loading¦İçeriği yüklemeden önce seç¦Odaberi sadržaj prije učitavanja¦¦¦Elegir contenido antes de cargar¦Choisir le contenu avant le chargement¦Scegli i contenuti prima del caricamento
Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.¦On: when you add a playlist, the app asks which languages and categories to load. Large playlists load much faster and need less memory this way. Off: the whole playlist is loaded.¦Açık: Bir oynatma listesi eklerken uygulama hangi dillerin ve kategorilerin yükleneceğini sorar. Büyük listeler böylece çok daha hızlı yüklenir ve daha az bellek kullanır. Kapalı: liste tamamen yüklenir.¦Uključeno: pri dodavanju playliste aplikacija pita koji se jezici i kategorije učitavaju. Velike playliste se tako učitavaju znatno brže i trebaju manje memorije. Isključeno: playlista se učitava u cijelosti.¦¦¦Activado: al añadir una lista, la app pregunta qué idiomas y categorías cargar. Así las listas grandes cargan mucho más rápido y necesitan menos memoria. Desactivado: la lista se carga completa.¦Activé : à l'ajout d'une liste, l'appli demande quelles langues et catégories charger. Les grandes listes se chargent ainsi bien plus vite et demandent moins de mémoire. Désactivé : la liste est chargée en entier.¦Attivo: quando aggiungi una playlist, l'app chiede quali lingue e categorie caricare. Le playlist grandi si caricano molto più in fretta e richiedono meno memoria. Disattivo: la playlist viene caricata per intero.
Kategorien werden gelesen …¦Reading categories …¦Kategoriler okunuyor …¦Čitanje kategorija …¦¦¦Leyendo categorías …¦Lecture des catégories …¦Lettura delle categorie …
Inhalte auswählen¦Choose content¦İçerik seç¦Odaberi sadržaj¦¦¦Elegir contenido¦Choisir le contenu¦Scegli i contenuti
Kategorien auswählen¦Select categories¦Kategorileri seç¦Odaberi kategorije¦¦¦Elegir categorías¦Choisir les catégories¦Scegli le categorie
Das sind alle Kategorien der Playlist. Gib Zeichen oder Präfixe ein, zum Beispiel „DE |“ oder „24/7“, und wähle die gefundenen Kategorien mit „Alle auswählen“ oder „Keine auswählen“. Mit OK wählst du eine Kategorie ab. Einen Ordner öffnest du mit OK, mit OK gehalten wählst du ihn ganz an oder ab. Die größten stehen zuerst.¦These are all categories of the playlist. Type characters or prefixes, for example “DE |” or “24/7”, and choose the categories found with “Select all” or “Select none”. OK unchecks a category. OK opens a folder, OK held checks or unchecks all of it. The biggest come first.¦Bunlar oynatma listesinin tüm kategorileridir. Karakterler veya önekler yaz, örneğin “DE |” veya “24/7”, ve bulunan kategorileri “Tümünü seç” ya da “Hiçbirini seçme” ile seç. Tamam bir kategorinin seçimini kaldırır. Tamam bir klasörü açar, basılı tutulursa hepsini seçer veya kaldırır. En büyükler önce gelir.¦Ovo su sve kategorije playliste. Upiši znakove ili prefikse, na primjer „DE |“ ili „24/7“, i pronađene kategorije odaberi pomoću „Odaberi sve“ ili „Ne odaberi ništa“. OK poništava odabir kategorije. OK otvara mapu, dugi OK odabire ili poništava cijelu mapu. Najveće su prve.¦¦¦Estas son todas las categorías de la lista. Escribe caracteres o prefijos, por ejemplo «DE |» o «24/7», y elige las categorías encontradas con «Seleccionar todo» o «No seleccionar nada». OK desmarca una categoría. OK abre una carpeta, OK mantenido la marca o desmarca entera. Las más grandes van primero.¦Voici toutes les catégories de la liste. Saisis des caractères ou des préfixes, par exemple « DE | » ou « 24/7 », puis choisis les catégories trouvées avec « Tout sélectionner » ou « Tout désélectionner ». OK décoche une catégorie. OK ouvre un dossier, OK maintenu le coche ou le décoche en entier. Les plus grandes viennent d'abord.¦Queste sono tutte le categorie della playlist. Digita caratteri o prefissi, ad esempio «DE |» o «24/7», e scegli le categorie trovate con «Seleziona tutto» o «Deseleziona tutto». OK deseleziona una categoria. OK apre una cartella, OK tenuto premuto la seleziona o deseleziona tutta. Le più grandi vengono prima.
Neue Kategorien¦New categories¦Yeni kategoriler¦Nove kategorije¦¦¦Categorías nuevas¦Nouvelles catégories¦Nuove categorie
{#0} neue Kategorien seit deiner letzten Auswahl. Sie bleiben gewählt, bis du sie abwählst.¦{#0} new categories since your last choice. They stay selected until you uncheck them.¦Son seçiminden bu yana {#0} yeni kategori var. Sen kaldırana kadar seçili kalırlar.¦{#0} novih kategorija od tvog posljednjeg odabira. Ostaju odabrane dok ih ne poništiš.¦¦¦{#0} categorías nuevas desde tu última elección. Quedan seleccionadas hasta que las desmarques.¦{#0} nouvelles catégories depuis ton dernier choix. Elles restent sélectionnées jusqu'à ce que tu les décoches.¦{#0} nuove categorie dalla tua ultima scelta. Restano selezionate finché non le deselezioni.
Inhalte wählen¦Choose content¦İçerik seç¦Odaberi sadržaj¦¦¦Elegir contenido¦Choisir le contenu¦Scegli i contenuti
Die komplette Liste ist nicht gespeichert. Bitte lade die Playlist einmal neu.¦The complete list is not stored. Please reload the playlist once.¦Tam liste kayıtlı değil. Lütfen oynatma listesini bir kez yeniden yükle.¦Cijela lista nije pohranjena. Učitaj playlistu još jednom.¦¦¦La lista completa no está guardada. Vuelve a cargar la lista una vez.¦La liste complète n'est pas enregistrée. Recharge la liste une fois.¦L'elenco completo non è salvato. Ricarica la playlist una volta.
Es läuft gerade ein Ladevorgang.¦A load is running right now.¦Şu anda bir yükleme sürüyor.¦Trenutno je u toku učitavanje.¦¦¦Hay una carga en curso.¦Un chargement est en cours.¦È in corso un caricamento.
Diese Playlist hat nur eine Kategorie.¦This playlist has only one category.¦Bu oynatma listesinde yalnızca bir kategori var.¦Ova playlista ima samo jednu kategoriju.¦¦¦Esta lista tiene una sola categoría.¦Cette liste n'a qu'une seule catégorie.¦Questa playlist ha una sola categoria.
Nur gewählte Kategorien herunterladen¦Download only the chosen categories¦Yalnızca seçilen kategorileri indir¦Preuzmi samo odabrane kategorije¦¦¦Descargar solo las categorías elegidas¦Télécharger uniquement les catégories choisies¦Scarica solo le categorie scelte
Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.¦On (Xtream only): the question comes right after “Add”, and the download takes only the chosen categories through the provider's interface. This is smaller and faster. Series load their episodes only when opened. Off: the whole list loads while you choose.¦Açık (yalnızca Xtream): Soru “Ekle”den hemen sonra gelir ve indirme, sağlayıcının arayüzü üzerinden yalnızca seçilen kategorileri alır. Bu daha küçük ve daha hızlıdır. Diziler bölümlerini yalnızca açıldığında yükler. Kapalı: sen seçerken tüm liste yüklenir.¦Uključeno (samo Xtream): pitanje dolazi odmah nakon „Dodaj“, a preuzimanje putem sučelja pružatelja uzima samo odabrane kategorije. To je manje i brže. Serije učitavaju epizode tek kad ih otvoriš. Isključeno: cijela lista se učitava dok biraš.¦¦¦Activado (solo Xtream): la pregunta aparece justo después de «Añadir» y la descarga toma solo las categorías elegidas a través de la interfaz del proveedor. Es más pequeño y rápido. Las series cargan sus episodios solo al abrirlas. Desactivado: la lista completa se carga mientras eliges.¦Activé (Xtream uniquement) : la question vient juste après « Ajouter » et le téléchargement ne prend que les catégories choisies via l'interface du fournisseur. C'est plus petit et plus rapide. Les séries chargent leurs épisodes seulement à l'ouverture. Désactivé : la liste complète se charge pendant que tu choisis.¦Attivo (solo Xtream): la domanda arriva subito dopo «Aggiungi» e il download prende solo le categorie scelte tramite l'interfaccia del fornitore. È più piccolo e veloce. Le serie caricano gli episodi solo all'apertura. Disattivo: l'elenco completo viene caricato mentre scegli.
Der Anbieter hat seine Kategorien nicht geliefert.¦The provider did not deliver its categories.¦Sağlayıcı kategorilerini göndermedi.¦Pružatelj nije isporučio svoje kategorije.¦¦¦El proveedor no entregó sus categorías.¦Le fournisseur n'a pas fourni ses catégories.¦Il fornitore non ha consegnato le sue categorie.
"""

val DictT109Nl = """
Welche Sprachen schaust du?¦Welke talen kijk je?
Die App hat {#0} Kategorien in {#1} Sprachen gefunden. Nur die gewählten Sprachen werden geladen. Das geht schneller und braucht weniger Speicher.¦De app vond {#0} categorieën in {#1} talen. Alleen de gekozen talen worden geladen. Dat gaat sneller en kost minder geheugen.
Weiter¦Volgende
Alle auswählen¦Alles selecteren
Keine auswählen¦Niets selecteren
{#0} Kategorien¦{#0} categorieën
{#0} Einträge¦{#0} items
Bitte mindestens eine Kategorie wählen.¦Kies minstens één categorie.
{#0} von {#1} Kategorien gewählt¦{#0} van {#1} categorieën gekozen
Keine Kategorie gefunden¦Geen categorie gevonden
Inhalte vor dem Laden wählen¦Inhoud kiezen vóór het laden
Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.¦Aan: bij het toevoegen van een afspeellijst vraagt de app welke talen en categorieën worden geladen. Grote lijsten laden zo veel sneller en gebruiken minder geheugen. Uit: de hele lijst wordt geladen.
Kategorien werden gelesen …¦Categorieën worden gelezen …
Inhalte auswählen¦Inhoud kiezen
Kategorien auswählen¦Categorieën kiezen
Das sind alle Kategorien der Playlist. Gib Zeichen oder Präfixe ein, zum Beispiel „DE |“ oder „24/7“, und wähle die gefundenen Kategorien mit „Alle auswählen“ oder „Keine auswählen“. Mit OK wählst du eine Kategorie ab. Einen Ordner öffnest du mit OK, mit OK gehalten wählst du ihn ganz an oder ab. Die größten stehen zuerst.¦Dit zijn alle categorieën van de afspeellijst. Typ tekens of voorvoegsels, bijvoorbeeld “DE |” of “24/7”, en kies de gevonden categorieën met “Alles selecteren” of “Niets selecteren”. OK vinkt een categorie uit. OK opent een map, OK ingedrukt houden vinkt de hele map aan of uit. De grootste staan eerst.
Neue Kategorien¦Nieuwe categorieën
{#0} neue Kategorien seit deiner letzten Auswahl. Sie bleiben gewählt, bis du sie abwählst.¦{#0} nieuwe categorieën sinds je laatste keuze. Ze blijven gekozen totdat je ze uitvinkt.
Inhalte wählen¦Inhoud kiezen
Die komplette Liste ist nicht gespeichert. Bitte lade die Playlist einmal neu.¦De volledige lijst is niet opgeslagen. Laad de afspeellijst één keer opnieuw.
Es läuft gerade ein Ladevorgang.¦Er loopt al een laadproces.
Diese Playlist hat nur eine Kategorie.¦Deze afspeellijst heeft maar één categorie.
Nur gewählte Kategorien herunterladen¦Alleen gekozen categorieën downloaden
Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.¦Aan (alleen Xtream): de vraag komt direct na “Toevoegen” en de download haalt via de interface van de aanbieder alleen de gekozen categorieën op. Dat is kleiner en sneller. Series laden hun afleveringen pas bij het openen. Uit: de hele lijst wordt geladen terwijl je kiest.
Der Anbieter hat seine Kategorien nicht geliefert.¦De aanbieder heeft zijn categorieën niet geleverd.
"""

val DictT109Ar = """
Welche Sprachen schaust du?¦ما اللغات التي تشاهدها؟
Die App hat {#0} Kategorien in {#1} Sprachen gefunden. Nur die gewählten Sprachen werden geladen. Das geht schneller und braucht weniger Speicher.¦وجد التطبيق {#0} فئة بـ{#1} لغة. يتم تحميل اللغات المختارة فقط. هذا أسرع ويحتاج إلى ذاكرة أقل.
Weiter¦التالي
Alle auswählen¦تحديد الكل
Keine auswählen¦إلغاء تحديد الكل
{#0} Kategorien¦{#0} فئة
{#0} Einträge¦{#0} عنصرًا
Bitte mindestens eine Kategorie wählen.¦يرجى اختيار فئة واحدة على الأقل.
{#0} von {#1} Kategorien gewählt¦تم تحديد {#0} من {#1} فئة
Keine Kategorie gefunden¦لم يتم العثور على أي فئة
Inhalte vor dem Laden wählen¦اختيار المحتوى قبل التحميل
Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.¦تشغيل: عند إضافة قائمة تشغيل يسأل التطبيق عن اللغات والفئات المراد تحميلها. بهذا تُحمَّل القوائم الكبيرة أسرع بكثير وتحتاج إلى ذاكرة أقل. إيقاف: تُحمَّل القائمة كاملة.
Kategorien werden gelesen …¦جارٍ قراءة الفئات …
Inhalte auswählen¦اختيار المحتوى
Kategorien auswählen¦اختيار الفئات
Das sind alle Kategorien der Playlist. Gib Zeichen oder Präfixe ein, zum Beispiel „DE |“ oder „24/7“, und wähle die gefundenen Kategorien mit „Alle auswählen“ oder „Keine auswählen“. Mit OK wählst du eine Kategorie ab. Einen Ordner öffnest du mit OK, mit OK gehalten wählst du ihn ganz an oder ab. Die größten stehen zuerst.¦هذه كل فئات قائمة التشغيل. اكتب رموزًا أو بادئات، مثل «DE |» أو «24/7»، ثم حدّد الفئات التي تظهر بـ«تحديد الكل» أو «إلغاء تحديد الكل». زر OK يلغي تحديد فئة. OK يفتح مجلدًا، وضغط OK مطولًا يحدّده أو يلغي تحديده بالكامل. الأكبر أولًا.
Neue Kategorien¦فئات جديدة
{#0} neue Kategorien seit deiner letzten Auswahl. Sie bleiben gewählt, bis du sie abwählst.¦{#0} فئة جديدة منذ آخر اختيار لك. تبقى محددة حتى تلغي تحديدها.
Inhalte wählen¦اختيار المحتوى
Die komplette Liste ist nicht gespeichert. Bitte lade die Playlist einmal neu.¦القائمة الكاملة غير محفوظة. يرجى إعادة تحميل قائمة التشغيل مرة واحدة.
Es läuft gerade ein Ladevorgang.¦هناك عملية تحميل جارية الآن.
Diese Playlist hat nur eine Kategorie.¦تحتوي قائمة التشغيل هذه على فئة واحدة فقط.
Nur gewählte Kategorien herunterladen¦تنزيل الفئات المختارة فقط
Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.¦تشغيل (Xtream فقط): يظهر السؤال مباشرة بعد «إضافة»، ويجلب التنزيل الفئات المختارة فقط عبر واجهة المزوّد. هذا أصغر وأسرع. تحمّل المسلسلات حلقاتها عند فتحها فقط. إيقاف: تُحمَّل القائمة كاملة أثناء اختيارك.
Der Anbieter hat seine Kategorien nicht geliefert.¦لم يرسل المزوّد فئاته.
"""

val DictT109Pl = """
Welche Sprachen schaust du?¦Jakie języki oglądasz?
Die App hat {#0} Kategorien in {#1} Sprachen gefunden. Nur die gewählten Sprachen werden geladen. Das geht schneller und braucht weniger Speicher.¦Aplikacja znalazła {#0} kategorii w {#1} językach. Wczytywane są tylko wybrane języki. Jest to szybsze i zajmuje mniej pamięci.
Weiter¦Dalej
Alle auswählen¦Zaznacz wszystko
Keine auswählen¦Odznacz wszystko
{#0} Kategorien¦{#0} kategorii
{#0} Einträge¦{#0} pozycji
Bitte mindestens eine Kategorie wählen.¦Wybierz co najmniej jedną kategorię.
{#0} von {#1} Kategorien gewählt¦Wybrano {#0} z {#1} kategorii
Keine Kategorie gefunden¦Nie znaleziono kategorii
Inhalte vor dem Laden wählen¦Wybierz zawartość przed wczytaniem
Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.¦Wł.: po dodaniu playlisty aplikacja pyta, które języki i kategorie wczytać. Duże playlisty wczytują się dzięki temu znacznie szybciej i zajmują mniej pamięci. Wył.: playlista jest wczytywana w całości.
Kategorien werden gelesen …¦Odczytywanie kategorii …
Inhalte auswählen¦Wybierz zawartość
Kategorien auswählen¦Wybierz kategorie
Das sind alle Kategorien der Playlist. Gib Zeichen oder Präfixe ein, zum Beispiel „DE |“ oder „24/7“, und wähle die gefundenen Kategorien mit „Alle auswählen“ oder „Keine auswählen“. Mit OK wählst du eine Kategorie ab. Einen Ordner öffnest du mit OK, mit OK gehalten wählst du ihn ganz an oder ab. Die größten stehen zuerst.¦To wszystkie kategorie playlisty. Wpisz znaki lub prefiksy, na przykład „DE |” lub „24/7”, i wybierz znalezione kategorie przyciskiem „Zaznacz wszystko” lub „Odznacz wszystko”. OK odznacza kategorię. OK otwiera folder, przytrzymane OK zaznacza lub odznacza go w całości. Największe są pierwsze.
Neue Kategorien¦Nowe kategorie
{#0} neue Kategorien seit deiner letzten Auswahl. Sie bleiben gewählt, bis du sie abwählst.¦{#0} nowych kategorii od ostatniego wyboru. Pozostają zaznaczone, dopóki ich nie odznaczysz.
Inhalte wählen¦Wybierz zawartość
Die komplette Liste ist nicht gespeichert. Bitte lade die Playlist einmal neu.¦Pełna lista nie jest zapisana. Wczytaj playlistę jeszcze raz.
Es läuft gerade ein Ladevorgang.¦Trwa wczytywanie.
Diese Playlist hat nur eine Kategorie.¦Ta playlista ma tylko jedną kategorię.
Nur gewählte Kategorien herunterladen¦Pobieraj tylko wybrane kategorie
Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.¦Wł. (tylko Xtream): pytanie pojawia się zaraz po „Dodaj”, a pobieranie przez interfejs dostawcy obejmuje tylko wybrane kategorie. Jest mniejsze i szybsze. Seriale wczytują odcinki dopiero po otwarciu. Wył.: cała lista wczytuje się, gdy wybierasz.
Der Anbieter hat seine Kategorien nicht geliefert.¦Dostawca nie dostarczył swoich kategorii.
"""

val DictT109Zh = """
Welche Sprachen schaust du?¦你看哪些语言的内容？
Die App hat {#0} Kategorien in {#1} Sprachen gefunden. Nur die gewählten Sprachen werden geladen. Das geht schneller und braucht weniger Speicher.¦应用发现了 {#1} 种语言的 {#0} 个分类。只会加载所选语言。这样更快，占用内存更少。
Weiter¦下一步
Alle auswählen¦全选
Keine auswählen¦全不选
{#0} Kategorien¦{#0} 个分类
{#0} Einträge¦{#0} 项
Bitte mindestens eine Kategorie wählen.¦请至少选择一个分类。
{#0} von {#1} Kategorien gewählt¦已选择 {#0} / {#1} 个分类
Keine Kategorie gefunden¦未找到分类
Inhalte vor dem Laden wählen¦加载前选择内容
Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.¦开：添加播放列表时，应用会询问要加载哪些语言和分类。这样大型播放列表加载快得多，占用内存也更少。关：完整加载播放列表。
Kategorien werden gelesen …¦正在读取分类 …
Inhalte auswählen¦选择内容
Kategorien auswählen¦选择分类
Das sind alle Kategorien der Playlist. Gib Zeichen oder Präfixe ein, zum Beispiel „DE |“ oder „24/7“, und wähle die gefundenen Kategorien mit „Alle auswählen“ oder „Keine auswählen“. Mit OK wählst du eine Kategorie ab. Einen Ordner öffnest du mit OK, mit OK gehalten wählst du ihn ganz an oder ab. Die größten stehen zuerst.¦这里是播放列表的所有分类。输入字符或前缀，例如“DE |”或“24/7”，然后用“全选”或“全不选”处理找到的分类。按确定键取消勾选一个分类。按确定键打开文件夹，长按确定键可全选或全不选。最大的排在最前。
Neue Kategorien¦新分类
{#0} neue Kategorien seit deiner letzten Auswahl. Sie bleiben gewählt, bis du sie abwählst.¦自上次选择以来有 {#0} 个新分类。在你取消勾选之前它们保持选中。
Inhalte wählen¦选择内容
Die komplette Liste ist nicht gespeichert. Bitte lade die Playlist einmal neu.¦完整列表未保存。请重新加载一次播放列表。
Es läuft gerade ein Ladevorgang.¦当前正在加载。
Diese Playlist hat nur eine Kategorie.¦此播放列表只有一个分类。
Nur gewählte Kategorien herunterladen¦仅下载所选分类
Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.¦开（仅 Xtream）：点击“添加”后立即显示问题，下载只通过服务商的接口获取所选分类。这样更小更快。剧集只在打开时加载分集。关：你选择时加载完整列表。
Der Anbieter hat seine Kategorien nicht geliefert.¦服务商没有提供其分类。
"""

val DictT109Pt = """
Welche Sprachen schaust du?¦Quais idiomas você assiste?
Die App hat {#0} Kategorien in {#1} Sprachen gefunden. Nur die gewählten Sprachen werden geladen. Das geht schneller und braucht weniger Speicher.¦O app encontrou {#0} categorias em {#1} idiomas. Somente os idiomas escolhidos são carregados. Isso é mais rápido e usa menos memória.
Weiter¦Avançar
Alle auswählen¦Selecionar tudo
Keine auswählen¦Desmarcar tudo
{#0} Kategorien¦{#0} categorias
{#0} Einträge¦{#0} itens
Bitte mindestens eine Kategorie wählen.¦Escolha pelo menos uma categoria.
{#0} von {#1} Kategorien gewählt¦{#0} de {#1} categorias selecionadas
Keine Kategorie gefunden¦Nenhuma categoria encontrada
Inhalte vor dem Laden wählen¦Escolher o conteúdo antes de carregar
Ein: Beim Hinzufügen einer Playlist fragt die App, welche Sprachen und Kategorien geladen werden. Große Playlists laden so deutlich schneller und brauchen weniger Speicher. Aus: die Playlist wird komplett geladen.¦Ativado: ao adicionar uma playlist, o app pergunta quais idiomas e categorias carregar. Assim, playlists grandes carregam bem mais rápido e usam menos memória. Desativado: a playlist é carregada por completo.
Kategorien werden gelesen …¦Lendo as categorias …
Inhalte auswählen¦Escolher conteúdo
Kategorien auswählen¦Escolher categorias
Das sind alle Kategorien der Playlist. Gib Zeichen oder Präfixe ein, zum Beispiel „DE |“ oder „24/7“, und wähle die gefundenen Kategorien mit „Alle auswählen“ oder „Keine auswählen“. Mit OK wählst du eine Kategorie ab. Einen Ordner öffnest du mit OK, mit OK gehalten wählst du ihn ganz an oder ab. Die größten stehen zuerst.¦Estas são todas as categorias da playlist. Digite caracteres ou prefixos, por exemplo “DE |” ou “24/7”, e escolha as categorias encontradas com “Selecionar tudo” ou “Desmarcar tudo”. OK desmarca uma categoria. OK abre uma pasta, OK mantido marca ou desmarca tudo. As maiores vêm primeiro.
Neue Kategorien¦Novas categorias
{#0} neue Kategorien seit deiner letzten Auswahl. Sie bleiben gewählt, bis du sie abwählst.¦{#0} categorias novas desde a sua última escolha. Elas continuam selecionadas até você desmarcar.
Inhalte wählen¦Escolher conteúdo
Die komplette Liste ist nicht gespeichert. Bitte lade die Playlist einmal neu.¦A lista completa não está salva. Recarregue a playlist uma vez.
Es läuft gerade ein Ladevorgang.¦Há um carregamento em andamento.
Diese Playlist hat nur eine Kategorie.¦Esta playlist tem apenas uma categoria.
Nur gewählte Kategorien herunterladen¦Baixar somente as categorias escolhidas
Ein (nur Xtream): Die Frage kommt sofort nach „Hinzufügen“, und der Download holt über die Schnittstelle des Anbieters nur die gewählten Kategorien. Das ist kleiner und schneller. Serien laden ihre Episoden erst beim Öffnen. Aus: die komplette Liste wird geladen, während du auswählst.¦Ativado (somente Xtream): a pergunta aparece logo após “Adicionar” e o download pega só as categorias escolhidas pela interface do provedor. Fica menor e mais rápido. As séries carregam os episódios só ao abrir. Desativado: a lista completa é carregada enquanto você escolhe.
Der Anbieter hat seine Kategorien nicht geliefert.¦O provedor não entregou suas categorias.
"""
