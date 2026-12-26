package com.ipvio.stream

// T-391: texts of the search, the TV guide, the windows and the PIN pad. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their
// own blocks (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the translation key (CLAUDE.md section 5).

/** Registers the rows of T-391 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT391Texts() {
    I18nCore.load(DictT391)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT391Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT391Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT391Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT391Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT391Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT391He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT391Uk)
}

val DictT391 = """
Letzte Ziffer löschen¦Delete last digit¦Son rakamı sil¦Obriši zadnju cifru¦Izbriši zadnju znamenku¦Obriši poslednju cifru¦Borrar la última cifra¦Effacer le dernier chiffre¦Elimina l'ultima cifra
Letztes Zeichen löschen¦Delete last character¦Son karakteri sil¦Obriši zadnji znak¦Izbriši zadnji znak¦Obriši poslednji znak¦Borrar el último carácter¦Effacer le dernier caractère¦Elimina l'ultimo carattere
Sprachsuche¦Voice search¦Sesli arama¦Glasovna pretraga¦Glasovno pretraživanje¦Glasovna pretraga¦Búsqueda por voz¦Recherche vocale¦Ricerca vocale
{0} von 4 Ziffern eingegeben¦{0} of 4 digits entered¦4 rakamdan {0} tanesi girildi¦Uneseno {0} od 4 cifre¦Uneseno {0} od 4 znamenke¦Uneto {0} od 4 cifre¦{0} de 4 cifras introducidas¦{0} chiffres sur 4 saisis¦{0} cifre su 4 inserite
Liste löschen?¦Delete list?¦Liste silinsin mi?¦Obrisati listu?¦Izbrisati popis?¦Obrisati listu?¦¿Eliminar la lista?¦Supprimer la liste ?¦Eliminare la lista?
Hinweis zu Downloads¦About downloads¦İndirmeler hakkında¦O preuzimanjima¦O preuzimanjima¦O preuzimanjima¦Sobre las descargas¦À propos des téléchargements¦Informazioni sui download
Noch keine Downloads¦No downloads yet¦Henüz indirme yok¦Još nema preuzimanja¦Još nema preuzimanja¦Još nema preuzimanja¦Aún no hay descargas¦Aucun téléchargement¦Ancora nessun download
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦Open a movie or a series and choose "Download" there. The titles then appear here and also play without internet.¦Bir film veya dizi aç ve orada “İndir” seçeneğini seç. İçerikler burada görünür ve internet olmadan da oynar.¦Otvori film ili seriju i tamo odaberi „Preuzmi“. Naslovi su onda ovdje i rade i bez interneta.¦Otvori film ili seriju i ondje odaberi „Preuzmi“. Naslovi su tada ovdje i rade i bez interneta.¦Otvori film ili seriju i tamo izaberi „Preuzmi“. Naslovi su onda ovde i rade i bez interneta.¦Abre una película o una serie y elige allí «Descargar». Los títulos aparecen aquí y también funcionan sin internet.¦Ouvre un film ou une série et choisis « Télécharger ». Les titres apparaissent ensuite ici et se lisent aussi sans internet.¦Apri un film o una serie e scegli "Scarica". I titoli appariranno qui e si potranno guardare anche senza internet.
Keine Treffer zu „{0}“¦No results for "{0}"¦“{0}” için sonuç yok¦Nema rezultata za „{0}“¦Nema rezultata za „{0}“¦Nema rezultata za „{0}“¦No hay resultados para «{0}»¦Aucun résultat pour « {0} »¦Nessun risultato per "{0}"
Neue Suche¦New search¦Yeni arama¦Nova pretraga¦Novo pretraživanje¦Nova pretraga¦Nueva búsqueda¦Nouvelle recherche¦Nuova ricerca
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦Check the spelling or enter only part of the name. The search covers channel names and the loaded TV guide.¦Yazımı kontrol et veya adın yalnızca bir bölümünü gir. Kanal adlarında ve yüklü TV rehberinde aranır.¦Provjeri pravopis ili unesi samo dio naziva. Pretražuju se nazivi kanala i učitani TV vodič.¦Provjeri pravopis ili unesi samo dio naziva. Pretražuju se nazivi programa i učitani TV vodič.¦Proveri pravopis ili unesi samo deo naziva. Pretražuju se nazivi kanala i učitani TV vodič.¦Comprueba la ortografía o escribe solo una parte del nombre. Se busca en los nombres de los canales y en la guía de TV cargada.¦Vérifie l’orthographe ou saisis seulement une partie du nom. La recherche porte sur les noms des chaînes et le guide TV chargé.¦Controlla l'ortografia o inserisci solo una parte del nome. La ricerca riguarda i nomi dei canali e la guida TV caricata.
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦Your provider has no guide for past days on this channel. Choose another channel on the left.¦Sağlayıcın bu kanal için geçmiş günlerin programını sunmuyor. Soldan başka bir kanal seç.¦Tvoj provajder za ovaj kanal ne nudi program za protekle dane. Lijevo odaberi drugi kanal.¦Tvoj davatelj za ovaj program ne nudi raspored za protekle dane. Lijevo odaberi drugi program.¦Tvoj provajder za ovaj kanal ne nudi program za protekle dane. Levo izaberi drugi kanal.¦Tu proveedor no ofrece la programación de días pasados para este canal. Elige otro canal a la izquierda.¦Ton fournisseur ne propose pas le programme des jours passés pour cette chaîne. Choisis une autre chaîne à gauche.¦Il tuo fornitore non offre il programma dei giorni passati per questo canale. Scegli un altro canale a sinistra.
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦The details could not be loaded. Check the internet connection and open the page again.¦Bilgiler yüklenemedi. İnternet bağlantısını kontrol et ve sayfayı yeniden aç.¦Podaci se nisu mogli učitati. Provjeri internetsku vezu i ponovo otvori stranicu.¦Podaci se nisu mogli učitati. Provjeri internetsku vezu i ponovno otvori stranicu.¦Podaci nisu mogli da se učitaju. Proveri internet vezu i ponovo otvori stranicu.¦No se pudo cargar la información. Comprueba la conexión a internet y vuelve a abrir la página.¦Impossible de charger les informations. Vérifie la connexion internet et rouvre la page.¦Impossibile caricare le informazioni. Controlla la connessione a internet e riapri la pagina.
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦There is no channel in this category. Choose another one on the left.¦Bu kategoride kanal yok. Soldan başka bir kategori seç.¦U ovoj kategoriji nema kanala. Lijevo odaberi drugu.¦U ovoj kategoriji nema programa. Lijevo odaberi drugu.¦U ovoj kategoriji nema kanala. Levo izaberi drugu.¦No hay ningún canal en esta categoría. Elige otra a la izquierda.¦Il n’y a aucune chaîne dans cette catégorie. Choisis-en une autre à gauche.¦In questa categoria non c'è nessun canale. Scegline un'altra a sinistra.
"""

val DictT391Nl = """
Letzte Ziffer löschen¦Laatste cijfer wissen
Letztes Zeichen löschen¦Laatste teken wissen
Sprachsuche¦Spraakgestuurd zoeken
{0} von 4 Ziffern eingegeben¦{0} van 4 cijfers ingevoerd
Liste löschen?¦Lijst verwijderen?
Hinweis zu Downloads¦Over downloads
Noch keine Downloads¦Nog geen downloads
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦Open een film of serie en kies daar “Downloaden”. De titels staan dan hier en spelen ook zonder internet.
Keine Treffer zu „{0}“¦Geen resultaten voor “{0}”
Neue Suche¦Nieuwe zoekopdracht
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦Controleer de spelling of voer maar een deel van de naam in. Er wordt gezocht in de zendernamen en de geladen tv-gids.
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦Je aanbieder heeft voor deze zender geen programma van voorbije dagen. Kies links een andere zender.
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦De informatie kon niet worden geladen. Controleer de internetverbinding en open de pagina opnieuw.
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦In deze categorie staat geen zender. Kies links een andere.
"""

val DictT391Ar = """
Letzte Ziffer löschen¦حذف آخر رقم
Letztes Zeichen löschen¦حذف آخر حرف
Sprachsuche¦البحث الصوتي
{0} von 4 Ziffern eingegeben¦تم إدخال {0} من 4 أرقام
Liste löschen?¦حذف القائمة؟
Hinweis zu Downloads¦حول التنزيلات
Noch keine Downloads¦لا توجد تنزيلات بعد
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦افتح فيلمًا أو مسلسلًا واختر هناك «تنزيل». ستظهر العناوين هنا وتعمل أيضًا دون إنترنت.
Keine Treffer zu „{0}“¦لا توجد نتائج عن «{0}»
Neue Suche¦بحث جديد
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦تحقق من الكتابة أو أدخل جزءًا من الاسم فقط. يشمل البحث أسماء القنوات ودليل التلفاز المحمّل.
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦لا يقدّم مزوّدك برنامج الأيام الماضية لهذه القناة. اختر قناة أخرى من القائمة.
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦تعذّر تحميل المعلومات. تحقق من الاتصال بالإنترنت وافتح الصفحة مرة أخرى.
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦لا توجد قناة في هذه الفئة. اختر فئة أخرى من القائمة.
"""

val DictT391Pl = """
Letzte Ziffer löschen¦Usuń ostatnią cyfrę
Letztes Zeichen löschen¦Usuń ostatni znak
Sprachsuche¦Wyszukiwanie głosowe
{0} von 4 Ziffern eingegeben¦Wpisano {0} z 4 cyfr
Liste löschen?¦Usunąć listę?
Hinweis zu Downloads¦O pobieraniu
Noch keine Downloads¦Brak pobranych tytułów
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦Otwórz film lub serial i wybierz tam „Pobierz”. Tytuły pojawią się tutaj i będą działać także bez internetu.
Keine Treffer zu „{0}“¦Brak wyników dla „{0}”
Neue Suche¦Nowe wyszukiwanie
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦Sprawdź pisownię lub wpisz tylko część nazwy. Przeszukiwane są nazwy kanałów i wczytany program TV.
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦Twój dostawca nie podaje programu z minionych dni dla tego kanału. Wybierz inny kanał po lewej.
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦Nie udało się wczytać informacji. Sprawdź połączenie z internetem i otwórz stronę ponownie.
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦W tej kategorii nie ma kanału. Wybierz inną po lewej.
"""

val DictT391Zh = """
Letzte Ziffer löschen¦删除最后一位数字
Letztes Zeichen löschen¦删除最后一个字符
Sprachsuche¦语音搜索
{0} von 4 Ziffern eingegeben¦已输入 {0}/4 位数字
Liste löschen?¦删除列表？
Hinweis zu Downloads¦关于下载
Noch keine Downloads¦暂无下载
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦打开一部电影或剧集，然后选择“下载”。下载的内容会显示在这里，没有网络也能播放。
Keine Treffer zu „{0}“¦没有找到“{0}”的结果
Neue Suche¦新搜索
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦请检查拼写，或只输入名称的一部分。搜索范围为频道名称和已加载的电视指南。
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦你的提供商没有此频道往日的节目单。请在左侧选择其他频道。
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦无法加载信息。请检查网络连接，然后重新打开此页面。
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦此分类中没有频道。请在左侧选择其他分类。
"""

val DictT391Pt = """
Letzte Ziffer löschen¦Apagar o último dígito
Letztes Zeichen löschen¦Apagar o último caractere
Sprachsuche¦Pesquisa por voz
{0} von 4 Ziffern eingegeben¦{0} de 4 dígitos inseridos
Liste löschen?¦Excluir a lista?
Hinweis zu Downloads¦Sobre os downloads
Noch keine Downloads¦Ainda não há downloads
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦Abra um filme ou uma série e escolha “Baixar”. Os títulos aparecem aqui e também funcionam sem internet.
Keine Treffer zu „{0}“¦Nenhum resultado para “{0}”
Neue Suche¦Nova pesquisa
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦Verifique a ortografia ou digite só uma parte do nome. A pesquisa inclui os nomes dos canais e o guia de TV carregado.
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦Seu provedor não oferece a programação de dias passados para este canal. Escolha outro canal à esquerda.
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦Não foi possível carregar as informações. Verifique a conexão com a internet e abra a página novamente.
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦Não há nenhum canal nesta categoria. Escolha outra à esquerda.
"""

val DictT391He = """
Letzte Ziffer löschen¦מחיקת הספרה האחרונה
Letztes Zeichen löschen¦מחיקת התו האחרון
Sprachsuche¦חיפוש קולי
{0} von 4 Ziffern eingegeben¦הוזנו {0} מתוך 4 ספרות
Liste löschen?¦למחוק את הרשימה?
Hinweis zu Downloads¦על ההורדות
Noch keine Downloads¦עדיין אין הורדות
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦פותחים סרט או סדרה ובוחרים שם "הורדה". הכותרים יופיעו כאן ויפעלו גם בלי אינטרנט.
Keine Treffer zu „{0}“¦אין תוצאות עבור "{0}"
Neue Suche¦חיפוש חדש
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦כדאי לבדוק את האיות או להזין רק חלק מהשם. החיפוש כולל את שמות הערוצים ואת לוח השידורים הטעון.
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦הספק שלך לא מציע לוח שידורים של ימים קודמים לערוץ הזה. אפשר לבחור ערוץ אחר ברשימה.
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦לא ניתן לטעון את המידע. כדאי לבדוק את החיבור לאינטרנט ולפתוח את הדף שוב.
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦אין ערוץ בקטגוריה הזו. אפשר לבחור קטגוריה אחרת ברשימה.
"""

val DictT391Uk = """
Letzte Ziffer löschen¦Видалити останню цифру
Letztes Zeichen löschen¦Видалити останній символ
Sprachsuche¦Голосовий пошук
{0} von 4 Ziffern eingegeben¦Введено {0} з 4 цифр
Liste löschen?¦Видалити список?
Hinweis zu Downloads¦Про завантаження
Noch keine Downloads¦Завантажень ще немає
Öffne einen Film oder eine Serie und wähle dort „Herunterladen“. Die Titel stehen dann hier und laufen auch ohne Internet.¦Відкрий фільм або серіал і вибери там «Завантажити». Назви з’являться тут і працюватимуть також без інтернету.
Keine Treffer zu „{0}“¦Немає результатів для «{0}»
Neue Suche¦Новий пошук
Prüfe die Schreibweise oder gib nur einen Teil des Namens ein. Gesucht wird in den Sendernamen und im geladenen TV-Guide.¦Перевір правопис або введи лише частину назви. Пошук охоплює назви каналів і завантажену телепрограму.
Für diesen Sender liefert dein Anbieter kein Programm für vergangene Tage. Wähle links einen anderen Sender.¦Твій провайдер не надає програму минулих днів для цього каналу. Вибери інший канал ліворуч.
Infos konnten nicht geladen werden. Prüfe die Internetverbindung und öffne die Seite noch einmal.¦Не вдалося завантажити інформацію. Перевір з’єднання з інтернетом і відкрий сторінку ще раз.
In dieser Kategorie ist kein Sender. Wähle links eine andere.¦У цій категорії немає каналу. Вибери іншу ліворуч.
"""
