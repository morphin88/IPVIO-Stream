package com.ipvio.stream

// T-476: why a download failed or waits. de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it, the other languages in their own blocks
// (German key ¦ text). Written by the assistant; not yet checked by native speakers. The German text is the translation key.

/** Registers the rows of T-476 and the columns for the other languages. Called once at app start (see Lang.kt). */
fun loadT476Texts() {
    I18nCore.load(DictT476)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("nl"), DictT476Nl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("ar"), DictT476Ar)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pl"), DictT476Pl)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("zh"), DictT476Zh)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("pt"), DictT476Pt)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("he"), DictT476He)
    I18nCore.loadColumn(I18nCore.CODES.indexOf("uk"), DictT476Uk)
}

val DictT476 = """
Download fehlgeschlagen: {0}¦Download failed: {0}¦İndirme başarısız: {0}¦Preuzimanje nije uspjelo: {0}¦Preuzimanje nije uspjelo: {0}¦Преузимање није успело: {0}¦Error en la descarga: {0}¦Échec du téléchargement : {0}¦Download non riuscito: {0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦The provider refuses the download (error {0}).¦Sağlayıcı indirmeyi reddediyor (hata {0}).¦Pružalac odbija preuzimanje (greška {0}).¦Davatelj odbija preuzimanje (pogreška {0}).¦Провајдер одбија преузимање (грешка {0}).¦El proveedor rechaza la descarga (error {0}).¦Le fournisseur refuse le téléchargement (erreur {0}).¦Il fornitore rifiuta il download (errore {0}).
Die Datei ließ sich nicht laden.¦The file could not be loaded.¦Dosya yüklenemedi.¦Datoteku nije bilo moguće učitati.¦Datoteku nije bilo moguće učitati.¦Датотеку није било могуће учитати.¦No se pudo cargar el archivo.¦Impossible de charger le fichier.¦Impossibile caricare il file.
Der Download konnte nicht gestartet werden.¦The download could not be started.¦İndirme başlatılamadı.¦Preuzimanje nije moguće pokrenuti.¦Preuzimanje nije moguće pokrenuti.¦Преузимање није могуће покренути.¦No se pudo iniciar la descarga.¦Impossible de démarrer le téléchargement.¦Impossibile avviare il download.
Wartet auf WLAN¦Waiting for Wi-Fi¦Wi-Fi bekleniyor¦Čeka na Wi-Fi¦Čeka na Wi-Fi¦Чека на Wi-Fi¦Esperando Wi-Fi¦En attente du Wi-Fi¦In attesa del Wi-Fi
Wartet auf das Netzwerk¦Waiting for the network¦Ağ bekleniyor¦Čeka na mrežu¦Čeka na mrežu¦Чека на мрежу¦Esperando la red¦En attente du réseau¦In attesa della rete
"""

val DictT476Nl = """
Download fehlgeschlagen: {0}¦Downloaden mislukt: {0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦De aanbieder weigert de download (fout {0}).
Die Datei ließ sich nicht laden.¦Het bestand kon niet worden geladen.
Der Download konnte nicht gestartet werden.¦De download kon niet worden gestart.
Wartet auf WLAN¦Wacht op wifi
Wartet auf das Netzwerk¦Wacht op het netwerk
"""

val DictT476Ar = """
Download fehlgeschlagen: {0}¦فشل التنزيل: {0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦المزوّد يرفض التنزيل (خطأ {0}).
Die Datei ließ sich nicht laden.¦تعذّر تحميل الملف.
Der Download konnte nicht gestartet werden.¦تعذّر بدء التنزيل.
Wartet auf WLAN¦في انتظار Wi-Fi
Wartet auf das Netzwerk¦في انتظار الشبكة
"""

val DictT476Pl = """
Download fehlgeschlagen: {0}¦Pobieranie nie powiodło się: {0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦Dostawca odrzuca pobieranie (błąd {0}).
Die Datei ließ sich nicht laden.¦Nie udało się wczytać pliku.
Der Download konnte nicht gestartet werden.¦Nie udało się rozpocząć pobierania.
Wartet auf WLAN¦Czeka na Wi-Fi
Wartet auf das Netzwerk¦Czeka na sieć
"""

val DictT476Zh = """
Download fehlgeschlagen: {0}¦下载失败：{0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦服务商拒绝下载（错误 {0}）。
Die Datei ließ sich nicht laden.¦无法加载文件。
Der Download konnte nicht gestartet werden.¦无法开始下载。
Wartet auf WLAN¦正在等待 Wi-Fi
Wartet auf das Netzwerk¦正在等待网络
"""

val DictT476Pt = """
Download fehlgeschlagen: {0}¦Falha na transferência: {0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦O fornecedor recusa a transferência (erro {0}).
Die Datei ließ sich nicht laden.¦Não foi possível carregar o ficheiro.
Der Download konnte nicht gestartet werden.¦Não foi possível iniciar a transferência.
Wartet auf WLAN¦A aguardar Wi-Fi
Wartet auf das Netzwerk¦A aguardar a rede
"""

val DictT476He = """
Download fehlgeschlagen: {0}¦ההורדה נכשלה: {0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦הספק דוחה את ההורדה (שגיאה {0}).
Die Datei ließ sich nicht laden.¦לא ניתן היה לטעון את הקובץ.
Der Download konnte nicht gestartet werden.¦לא ניתן היה להתחיל את ההורדה.
Wartet auf WLAN¦ממתין ל-Wi-Fi
Wartet auf das Netzwerk¦ממתין לרשת
"""

val DictT476Uk = """
Download fehlgeschlagen: {0}¦Не вдалося завантажити: {0}
Der Anbieter lehnt den Download ab (Fehler {0}).¦Провайдер відхиляє завантаження (помилка {0}).
Die Datei ließ sich nicht laden.¦Не вдалося завантажити файл.
Der Download konnte nicht gestartet werden.¦Не вдалося почати завантаження.
Wartet auf WLAN¦Очікує Wi-Fi
Wartet auf das Netzwerk¦Очікує мережу
"""
