package com.ipvio.stream

// T-630: TV guide without data.
// Format: de ¦ en ¦ tr ¦ bs ¦ hr ¦ sr ¦ es ¦ fr ¦ it ¦ nl ¦ ar ¦ pl ¦ zh ¦ pt ¦ he ¦ uk.
// Written by the assistant; not yet checked by native speakers.

/** Registers the rows of DictT630. Called once at app start (see Lang.kt). */
fun loadT630Texts() {
    I18nCore.load(DictT630)
}

val DictT630 = """
Kein TV-Programm für diese Sender¦No guide data for these channels¦Bu kanallar için yayın akışı yok¦Nema TV programa za ove kanale¦Nema TV programa za ove kanale¦Nema TV programa za ove kanale¦No hay programación para estos canales¦Aucun programme TV pour ces chaînes¦Nessuna guida TV per questi canali¦Geen tv-gids voor deze zenders¦لا يوجد دليل برامج لهذه القنوات¦Brak programu TV dla tych kanałów¦这些频道没有节目单数据¦Sem guia de programação para estes canais¦אין לוח שידורים לערוצים האלה¦Немає телепрограми для цих каналів
Die Sender kannst du trotzdem öffnen. Prüfe die EPG-Adresse in den Einstellungen.¦You can still open the channels. Check the EPG address in the settings.¦Kanalları yine de açabilirsin. Ayarlardan EPG adresini kontrol et.¦Kanale i dalje možeš otvoriti. Provjeri EPG adresu u postavkama.¦Kanale i dalje možeš otvoriti. Provjeri EPG adresu u postavkama.¦Kanale i dalje možeš da otvoriš. Proveri EPG adresu u podešavanjima.¦Aun así puedes abrir los canales. Comprueba la dirección EPG en los ajustes.¦Tu peux quand même ouvrir les chaînes. Vérifie l’adresse EPG dans les réglages.¦Puoi comunque aprire i canali. Controlla l’indirizzo EPG nelle impostazioni.¦Je kunt de zenders gewoon openen. Controleer het EPG-adres in de instellingen.¦لا يزال بإمكانك فتح القنوات. تحقق من عنوان EPG في الإعدادات.¦Kanały nadal można otworzyć. Sprawdź adres EPG w ustawieniach.¦仍可打开这些频道。请在设置中检查 EPG 地址。¦Ainda podes abrir os canais. Verifica o endereço EPG nas definições.¦עדיין אפשר לפתוח את הערוצים. בדקו את כתובת ה‑EPG בהגדרות.¦Канали все одно можна відкрити. Перевірте адресу EPG у налаштуваннях.
TV-Guide einrichten¦Set up guide¦TV rehberini kur¦Podesi TV vodič¦Postavi TV vodič¦Podesi TV vodič¦Configurar guía¦Configurer le guide¦Configura la guida¦Tv-gids instellen¦إعداد دليل البرامج¦Skonfiguruj program TV¦设置节目单¦Configurar guia¦הגדרת לוח השידורים¦Налаштувати телепрограму
Trage unten eine EPG-Adresse ein.¦Add an EPG address below.¦Aşağıya bir EPG adresi ekle.¦Unesi EPG adresu ispod.¦Unesi EPG adresu ispod.¦Unesi EPG adresu ispod.¦Añade una dirección EPG abajo.¦Ajoute une adresse EPG ci-dessous.¦Aggiungi un indirizzo EPG qui sotto.¦Voeg hieronder een EPG-adres toe.¦أضف عنوان EPG في الأسفل.¦Dodaj poniżej adres EPG.¦请在下方添加 EPG 地址。¦Adiciona um endereço EPG abaixo.¦הוסיפו כתובת EPG למטה.¦Додайте адресу EPG нижче.
"""
